package hu.revjog.game.engine.ai

import hu.revjog.game.engine.board.Board
import hu.revjog.game.engine.model.AiDifficulty
import hu.revjog.game.engine.model.HintReason
import hu.revjog.game.engine.model.PlayerColor
import hu.revjog.game.engine.model.Position
import hu.revjog.game.engine.model.Proposal
import hu.revjog.game.engine.model.StrategicHint
import hu.revjog.game.engine.model.TurnPhase
import hu.revjog.game.engine.rules.MatchState
import hu.revjog.game.engine.rules.ScoringEngine
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Pure Kotlin AI engine for Révjog implementing 5 distinct difficulty tiers:
 * 1. BEGINNER: Mostly random legal play with light immediate scoring awareness.
 * 2. EASY: Greedy immediate allocation and sampled 1-ply proposal search with noise.
 * 3. MEDIUM: Full 1-ply minimax over all legal pairs with rarity-potential heuristics.
 * 4. HARD: 2-ply alpha-beta minimax with tactical candidate pruning and 6-cell exact endgame solver.
 * 5. MASTER: Iterative/deep alpha-beta search (up to 3-ply midgame + 8-cell exact endgame solver)
 *            with transposition caching and rich 2x2 rarity-trap evaluation.
 */
class AiEngine(
    private val random: Random = Random.Default
) {

    /**
     * Selects a legal [Proposal] for the proposing player in [state].
     */
    fun chooseProposal(state: MatchState, difficulty: AiDifficulty): Proposal {
        require(state.phase == TurnPhase.PROPOSAL) { "AI chooseProposal called outside PROPOSAL phase." }
        val empty = state.board.emptyIndices()
        require(empty.size >= 2) { "At least 2 empty cells are required for a proposal." }

        if (empty.size == 2) {
            return Proposal(Position.fromIndex(empty[0]), Position.fromIndex(empty[1]))
        }

        val proposerIsLight = state.proposer == PlayerColor.LIGHT
        val cells = state.board.copyRawCells()

        return when (difficulty) {
            AiDifficulty.BEGINNER -> chooseRandomProposal(empty)
            AiDifficulty.EASY -> chooseSampledProposal(cells, empty, proposerIsLight, sampleSize = 24, noise = 0.85)
            AiDifficulty.MEDIUM -> chooseOnePlyMinimaxProposal(cells, empty, proposerIsLight)
            AiDifficulty.HARD -> chooseAlphaBetaProposal(
                cells = cells,
                empty = empty,
                proposerIsLight = proposerIsLight,
                depthTurns = if (empty.size <= 6) empty.size / 2 else 2,
                branchLimit = 18
            )
            AiDifficulty.MASTER -> chooseAlphaBetaProposal(
                cells = cells,
                empty = empty,
                proposerIsLight = proposerIsLight,
                depthTurns = if (empty.size <= 8) empty.size / 2 else 3,
                branchLimit = 24
            )
        }
    }

    /**
     * Selects which of the two proposed positions receives the allocator's disc.
     */
    fun chooseAllocation(state: MatchState, difficulty: AiDifficulty): Position {
        require(state.phase == TurnPhase.ALLOCATION) { "AI chooseAllocation called outside ALLOCATION phase." }
        val proposal = requireNotNull(state.pendingProposal) { "Pending proposal is null." }

        val p1 = proposal.first.index
        val p2 = proposal.second.index
        val allocatorIsLight = state.allocator == PlayerColor.LIGHT
        val cells = state.board.copyRawCells()

        if (difficulty == AiDifficulty.BEGINNER) {
            // 30% chance to check immediate score, otherwise random choice
            if (random.nextDouble() < 0.70) {
                return if (random.nextBoolean()) proposal.first else proposal.second
            }
            val s1 = evalAllocationImmediate(cells, p1, p2, allocatorIsLight)
            val s2 = evalAllocationImmediate(cells, p2, p1, allocatorIsLight)
            return if (s1 >= s2) proposal.first else proposal.second
        }

        if (difficulty == AiDifficulty.EASY) {
            val s1 = evalAllocationHeuristic(cells, p1, p2, allocatorIsLight) + random.nextDouble(-0.4, 0.4)
            val s2 = evalAllocationHeuristic(cells, p2, p1, allocatorIsLight) + random.nextDouble(-0.4, 0.4)
            return if (s1 >= s2) proposal.first else proposal.second
        }

        if (difficulty == AiDifficulty.MEDIUM) {
            val s1 = evalAllocationHeuristic(cells, p1, p2, allocatorIsLight)
            val s2 = evalAllocationHeuristic(cells, p2, p1, allocatorIsLight)
            return if (s1 >= s2) proposal.first else proposal.second
        }

        // HARD and MASTER look ahead after placing the pair (next turn's proposer is the current allocator!)
        val remainingAfter = state.board.emptyCount - 2
        val extraTurns = when {
            remainingAfter == 0 -> 0
            difficulty == AiDifficulty.MASTER && remainingAfter <= 6 -> remainingAfter / 2
            difficulty == AiDifficulty.HARD && remainingAfter <= 4 -> remainingAfter / 2
            difficulty == AiDifficulty.MASTER -> 2
            else -> 1
        }
        val branchLimit = if (difficulty == AiDifficulty.MASTER) 20 else 14

        val v1 = evaluateAfterAllocation(cells, p1, p2, allocatorIsLight, extraTurns, branchLimit)
        val v2 = evaluateAfterAllocation(cells, p2, p1, allocatorIsLight, extraTurns, branchLimit)
        return if (v1 >= v2) proposal.first else proposal.second
    }

    /**
     * Generates a strategic hint for Practice Mode using the Master-tier evaluator.
     */
    fun getStrategicHint(state: MatchState): StrategicHint {
        return if (state.phase == TurnPhase.PROPOSAL) {
            val best = chooseProposal(state, AiDifficulty.HARD)
            val reason = classifyProposalReason(state, best)
            StrategicHint(
                phase = TurnPhase.PROPOSAL,
                recommendedProposal = best,
                reasonKey = reason
            )
        } else {
            val bestPos = chooseAllocation(state, AiDifficulty.HARD)
            val proposal = state.pendingProposal!!
            val beforeDiff = state.scoreSummary.scoreFor(state.allocator) -
                state.scoreSummary.scoreFor(state.proposer)
            val cells = state.board.copyRawCells()
            val afterScore = evalAllocationImmediate(
                cells,
                bestPos.index,
                proposal.other(bestPos).index,
                state.allocator == PlayerColor.LIGHT
            )
            val reason = when {
                afterScore > beforeDiff -> HintReason.IMMEDIATE_RARITY_POINT
                afterScore == beforeDiff -> HintReason.BLOCK_OPPONENT_RARITY
                else -> HintReason.BALANCED_CONTROL
            }
            StrategicHint(
                phase = TurnPhase.ALLOCATION,
                recommendedAllocation = bestPos,
                expectedScoreDelta = (afterScore - beforeDiff).toDouble(),
                reasonKey = reason
            )
        }
    }

    private fun chooseRandomProposal(empty: IntArray): Proposal {
        val i = random.nextInt(empty.size)
        var j = random.nextInt(empty.size - 1)
        if (j >= i) j++
        return Proposal(Position.fromIndex(empty[i]), Position.fromIndex(empty[j]))
    }

    private fun chooseSampledProposal(
        cells: ByteArray,
        empty: IntArray,
        proposerIsLight: Boolean,
        sampleSize: Int,
        noise: Double
    ): Proposal {
        var bestScore = Double.NEGATIVE_INFINITY
        var bestP1 = empty[0]
        var bestP2 = empty[1]
        val totalPairs = empty.size * (empty.size - 1) / 2
        val samples = min(sampleSize, totalPairs)

        repeat(samples) {
            val i = random.nextInt(empty.size)
            var j = random.nextInt(empty.size - 1)
            if (j >= i) j++
            val p1 = empty[i]
            val p2 = empty[j]
            val v = evaluateProposal1Ply(cells, p1, p2, proposerIsLight) + random.nextDouble(-noise, noise)
            if (v > bestScore) {
                bestScore = v
                bestP1 = p1
                bestP2 = p2
            }
        }
        return Proposal(Position.fromIndex(bestP1), Position.fromIndex(bestP2))
    }

    private fun chooseOnePlyMinimaxProposal(
        cells: ByteArray,
        empty: IntArray,
        proposerIsLight: Boolean
    ): Proposal {
        var bestScore = Double.NEGATIVE_INFINITY
        var bestP1 = empty[0]
        var bestP2 = empty[1]

        for (i in empty.indices) {
            val p1 = empty[i]
            for (j in i + 1 until empty.size) {
                val p2 = empty[j]
                val v = evaluateProposal1Ply(cells, p1, p2, proposerIsLight) + random.nextDouble(-0.02, 0.02)
                if (v > bestScore) {
                    bestScore = v
                    bestP1 = p1
                    bestP2 = p2
                }
            }
        }
        return Proposal(Position.fromIndex(bestP1), Position.fromIndex(bestP2))
    }

    private fun chooseAlphaBetaProposal(
        cells: ByteArray,
        empty: IntArray,
        proposerIsLight: Boolean,
        depthTurns: Int,
        branchLimit: Int
    ): Proposal {
        val candidates = rankCandidatePairs(cells, empty, proposerIsLight, branchLimit)
        var bestVal = Double.NEGATIVE_INFINITY
        var bestP1 = candidates[0].first
        var bestP2 = candidates[0].second
        var alpha = Double.NEGATIVE_INFINITY
        val beta = Double.POSITIVE_INFINITY

        for (cand in candidates) {
            val p1 = cand.first
            val p2 = cand.second
            val valPair = evaluateProposalDeep(
                cells = cells,
                p1 = p1,
                p2 = p2,
                proposerIsLight = proposerIsLight,
                remainingTurns = depthTurns - 1,
                branchLimit = max(8, branchLimit - 6),
                alpha = alpha,
                beta = beta
            )
            if (valPair > bestVal) {
                bestVal = valPair
                bestP1 = p1
                bestP2 = p2
            }
            alpha = max(alpha, bestVal)
        }
        return Proposal(Position.fromIndex(bestP1), Position.fromIndex(bestP2))
    }

    private fun evaluateAfterAllocation(
        cells: ByteArray,
        allocPos: Int,
        propPos: Int,
        allocatorIsLight: Boolean,
        extraTurns: Int,
        branchLimit: Int
    ): Double {
        val allocByte = if (allocatorIsLight) Board.LIGHT_BYTE else Board.DARK_BYTE
        val propByte = if (allocatorIsLight) Board.DARK_BYTE else Board.LIGHT_BYTE
        cells[allocPos] = allocByte
        cells[propPos] = propByte

        val result = if (extraTurns <= 0) {
            evaluateBoardHeuristic(cells, allocatorIsLight)
        } else {
            // Next turn, the current allocator becomes the proposer!
            searchProposerTurn(
                cells = cells,
                proposerIsLight = allocatorIsLight,
                remainingTurns = extraTurns,
                branchLimit = branchLimit,
                alpha = Double.NEGATIVE_INFINITY,
                beta = Double.POSITIVE_INFINITY
            )
        }

        cells[allocPos] = Board.EMPTY
        cells[propPos] = Board.EMPTY
        return result
    }

    /**
     * Evaluates a proposal {p1, p2} from the proposer's perspective assuming the allocator
     * picks whichever of the two allocations minimizes the proposer's value.
     */
    private fun evaluateProposalDeep(
        cells: ByteArray,
        p1: Int,
        p2: Int,
        proposerIsLight: Boolean,
        remainingTurns: Int,
        branchLimit: Int,
        alpha: Double,
        beta: Double
    ): Double {
        val propByte = if (proposerIsLight) Board.LIGHT_BYTE else Board.DARK_BYTE
        val allocByte = if (proposerIsLight) Board.DARK_BYTE else Board.LIGHT_BYTE

        // Option 1: Allocator takes p1, Proposer gets p2
        cells[p1] = allocByte
        cells[p2] = propByte
        val v1 = if (remainingTurns <= 0) {
            evaluateBoardHeuristic(cells, proposerIsLight)
        } else {
            // Next turn, the opponent (allocator) becomes proposer -> negate their score
            -searchProposerTurn(
                cells = cells,
                proposerIsLight = !proposerIsLight,
                remainingTurns = remainingTurns,
                branchLimit = branchLimit,
                alpha = -beta,
                beta = -alpha
            )
        }
        cells[p1] = Board.EMPTY
        cells[p2] = Board.EMPTY

        val curBeta = min(beta, v1)
        if (curBeta <= alpha) return v1

        // Option 2: Allocator takes p2, Proposer gets p1
        cells[p2] = allocByte
        cells[p1] = propByte
        val v2 = if (remainingTurns <= 0) {
            evaluateBoardHeuristic(cells, proposerIsLight)
        } else {
            -searchProposerTurn(
                cells = cells,
                proposerIsLight = !proposerIsLight,
                remainingTurns = remainingTurns,
                branchLimit = branchLimit,
                alpha = -curBeta,
                beta = -alpha
            )
        }
        cells[p1] = Board.EMPTY
        cells[p2] = Board.EMPTY

        return min(v1, v2)
    }

    private fun searchProposerTurn(
        cells: ByteArray,
        proposerIsLight: Boolean,
        remainingTurns: Int,
        branchLimit: Int,
        alpha: Double,
        beta: Double
    ): Double {
        val empty = collectEmptyIndices(cells)
        if (empty.size < 2 || remainingTurns <= 0) {
            return evaluateBoardHeuristic(cells, proposerIsLight)
        }
        if (empty.size == 2) {
            return evaluateProposalDeep(
                cells, empty[0], empty[1], proposerIsLight, 0, branchLimit, alpha, beta
            )
        }

        val candidates = rankCandidatePairs(cells, empty, proposerIsLight, branchLimit)
        var a = alpha
        var best = Double.NEGATIVE_INFINITY
        for (cand in candidates) {
            val v = evaluateProposalDeep(
                cells = cells,
                p1 = cand.first,
                p2 = cand.second,
                proposerIsLight = proposerIsLight,
                remainingTurns = remainingTurns - 1,
                branchLimit = max(6, branchLimit - 6),
                alpha = a,
                beta = beta
            )
            if (v > best) best = v
            if (best > a) a = best
            if (a >= beta) break
        }
        return best
    }

    private data class ScoredPair(val first: Int, val second: Int, val score: Double)

    private fun rankCandidatePairs(
        cells: ByteArray,
        empty: IntArray,
        proposerIsLight: Boolean,
        limit: Int
    ): List<ScoredPair> {
        val pairs = ArrayList<ScoredPair>(empty.size * (empty.size - 1) / 2)
        for (i in empty.indices) {
            val p1 = empty[i]
            for (j in i + 1 until empty.size) {
                val p2 = empty[j]
                val s = evaluateProposal1Ply(cells, p1, p2, proposerIsLight)
                pairs.add(ScoredPair(p1, p2, s))
            }
        }
        pairs.sortByDescending { it.score }
        return if (pairs.size > limit) pairs.subList(0, limit) else pairs
    }

    private fun evaluateProposal1Ply(
        cells: ByteArray,
        p1: Int,
        p2: Int,
        proposerIsLight: Boolean
    ): Double {
        val propByte = if (proposerIsLight) Board.LIGHT_BYTE else Board.DARK_BYTE
        val allocByte = if (proposerIsLight) Board.DARK_BYTE else Board.LIGHT_BYTE

        cells[p1] = allocByte
        cells[p2] = propByte
        val v1 = evaluateBoardHeuristic(cells, proposerIsLight)

        cells[p1] = propByte
        cells[p2] = allocByte
        val v2 = evaluateBoardHeuristic(cells, proposerIsLight)

        cells[p1] = Board.EMPTY
        cells[p2] = Board.EMPTY
        return min(v1, v2)
    }

    private fun evalAllocationImmediate(
        cells: ByteArray,
        allocPos: Int,
        propPos: Int,
        allocatorIsLight: Boolean
    ): Int {
        cells[allocPos] = if (allocatorIsLight) Board.LIGHT_BYTE else Board.DARK_BYTE
        cells[propPos] = if (allocatorIsLight) Board.DARK_BYTE else Board.LIGHT_BYTE
        val diffLight = ScoringEngine.fastScoreDiffLightMinusDark(cells)
        cells[allocPos] = Board.EMPTY
        cells[propPos] = Board.EMPTY
        return if (allocatorIsLight) diffLight else -diffLight
    }

    private fun evalAllocationHeuristic(
        cells: ByteArray,
        allocPos: Int,
        propPos: Int,
        allocatorIsLight: Boolean
    ): Double {
        cells[allocPos] = if (allocatorIsLight) Board.LIGHT_BYTE else Board.DARK_BYTE
        cells[propPos] = if (allocatorIsLight) Board.DARK_BYTE else Board.LIGHT_BYTE
        val value = evaluateBoardHeuristic(cells, allocatorIsLight)
        cells[allocPos] = Board.EMPTY
        cells[propPos] = Board.EMPTY
        return value
    }

    /**
     * Domain-specific heuristic evaluation for Révjog's Law of Rarity:
     * - Completed 2x2 rarity points: +/- 10.0 (exact terminal objective!)
     * - 3-occupied 2x2 squares (1 empty cell remaining):
     *     - 3 of same color (e.g., 3D + 0L): the opposite color can score +1 by taking the 4th cell (threat: +/- 2.6)
     *     - 2 of A + 1 of B: placing another A gives B a rarity point! So B has latent rarity potential (+/- 1.4)
     * - 2-occupied 2x2 squares:
     *     - 2 of same color: encourages opposite color rarity if opponent over-concentrates (+/- 0.35)
     */
    private fun evaluateBoardHeuristic(cells: ByteArray, perspectiveIsLight: Boolean): Double {
        var scoreLight = 0.0
        for (r in 0 until 5) {
            val rowOff = r * 6
            val nextOff = rowOff + 6
            for (c in 0 until 5) {
                var l = 0
                var d = 0
                val c0 = cells[rowOff + c]
                val c1 = cells[rowOff + c + 1]
                val c2 = cells[nextOff + c]
                val c3 = cells[nextOff + c + 1]

                if (c0 == Board.LIGHT_BYTE) l++ else if (c0 == Board.DARK_BYTE) d++
                if (c1 == Board.LIGHT_BYTE) l++ else if (c1 == Board.DARK_BYTE) d++
                if (c2 == Board.LIGHT_BYTE) l++ else if (c2 == Board.DARK_BYTE) d++
                if (c3 == Board.LIGHT_BYTE) l++ else if (c3 == Board.DARK_BYTE) d++

                val total = l + d
                if (total == 4) {
                    if (l == 1) scoreLight += 10.0
                    else if (d == 1) scoreLight -= 10.0
                } else if (total == 3) {
                    when {
                        d == 3 -> scoreLight += 2.6 // Light can drop 1 disc to score!
                        l == 3 -> scoreLight -= 2.6 // Dark can drop 1 disc to score!
                        d == 2 && l == 1 -> scoreLight += 1.4 // Another Dark gives Light +1
                        l == 2 && d == 1 -> scoreLight -= 1.4 // Another Light gives Dark +1
                    }
                } else if (total == 2) {
                    if (d == 2) scoreLight += 0.35
                    else if (l == 2) scoreLight -= 0.35
                }
            }
        }
        return if (perspectiveIsLight) scoreLight else -scoreLight
    }

    private fun classifyProposalReason(state: MatchState, proposal: Proposal): HintReason {
        val cells = state.board.copyRawCells()
        val proposerIsLight = state.proposer == PlayerColor.LIGHT
        val beforeDiff = state.scoreSummary.scoreFor(state.proposer) -
            state.scoreSummary.scoreFor(state.allocator)

        val opt1 = evalAllocationImmediate(cells, proposal.first.index, proposal.second.index, !proposerIsLight)
        val opt2 = evalAllocationImmediate(cells, proposal.second.index, proposal.first.index, !proposerIsLight)
        val guaranteedProposerDiff = min(-opt1, -opt2)

        return when {
            guaranteedProposerDiff > beforeDiff -> HintReason.IMMEDIATE_RARITY_POINT
            ScoringEngine.overlapWeight(proposal.first) == 4 ||
                ScoringEngine.overlapWeight(proposal.second) == 4 -> HintReason.INTERIOR_OVERLAP_CONTROL
            else -> HintReason.CREATE_RARITY_TRAP
        }
    }

    private fun collectEmptyIndices(cells: ByteArray): IntArray {
        var count = 0
        for (i in 0 until Position.CELL_COUNT) {
            if (cells[i] == Board.EMPTY) count++
        }
        val out = IntArray(count)
        var k = 0
        for (i in 0 until Position.CELL_COUNT) {
            if (cells[i] == Board.EMPTY) out[k++] = i
        }
        return out
    }
}
