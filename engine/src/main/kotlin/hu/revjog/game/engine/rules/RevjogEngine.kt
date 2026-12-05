package hu.revjog.game.engine.rules

import hu.revjog.game.engine.board.Board
import hu.revjog.game.engine.model.AllocationChoice
import hu.revjog.game.engine.model.MatchFormat
import hu.revjog.game.engine.model.PlayerColor
import hu.revjog.game.engine.model.Position
import hu.revjog.game.engine.model.Proposal
import hu.revjog.game.engine.model.RevjogRuleException
import hu.revjog.game.engine.model.RoundResult
import hu.revjog.game.engine.model.RuleViolation
import hu.revjog.game.engine.model.ScoreSummary
import hu.revjog.game.engine.model.TurnPhase
import hu.revjog.game.engine.model.TurnRecord

/**
 * Complete immutable state of an ongoing or finished Révjog match.
 */
data class MatchState(
    val board: Board,
    val phase: TurnPhase,
    val proposer: PlayerColor,
    val allocator: PlayerColor,
    val pendingProposal: Proposal?,
    val completedTurnsInRound: Int,
    val roundNumber: Int,
    val matchFormat: MatchFormat,
    val startingProposerRound1: PlayerColor,
    val scoreSummary: ScoreSummary,
    val history: List<TurnRecord>,
    val round1Result: RoundResult?,
    val round2Result: RoundResult?,
    val isRoundFinished: Boolean,
    val isMatchFinished: Boolean
) {
    /** 1-indexed current turn number (1..18) while active, or 18 when completed. */
    val currentTurnNumber: Int
        get() = if (isRoundFinished) Position.TOTAL_TURNS_PER_ROUND else completedTurnsInRound + 1

    /** Player whose action is currently required. */
    val activePlayer: PlayerColor
        get() = if (phase == TurnPhase.PROPOSAL) proposer else allocator

    /** Combined Light score across completed and current rounds. */
    val combinedLightScore: Int
        get() = when {
            roundNumber == 1 -> scoreSummary.lightScore
            else -> (round1Result?.lightScore ?: 0) + scoreSummary.lightScore
        }

    /** Combined Dark score across completed and current rounds. */
    val combinedDarkScore: Int
        get() = when {
            roundNumber == 1 -> scoreSummary.darkScore
            else -> (round1Result?.darkScore ?: 0) + scoreSummary.darkScore
        }

    /** Overall match winner once [isMatchFinished] is true, or null for a draw. */
    val matchWinner: PlayerColor?
        get() {
            if (!isMatchFinished) return null
            val lightTotal = combinedLightScore
            val darkTotal = combinedDarkScore
            return when {
                lightTotal > darkTotal -> PlayerColor.LIGHT
                darkTotal > lightTotal -> PlayerColor.DARK
                else -> null
            }
        }

    val lastTurn: TurnRecord? get() = history.lastOrNull()
}

/**
 * Pure, deterministic state machine enforcing every official rule of Révjog.
 */
object RevjogEngine {

    /**
     * Creates a fresh match starting at Round 1, Turn 1, Phase A (Proposal) on an empty 6x6 board.
     */
    fun createNewMatch(
        matchFormat: MatchFormat = MatchFormat.SINGLE_ROUND,
        startingProposer: PlayerColor = PlayerColor.LIGHT
    ): MatchState {
        val emptyBoard = Board.empty()
        return MatchState(
            board = emptyBoard,
            phase = TurnPhase.PROPOSAL,
            proposer = startingProposer,
            allocator = startingProposer.opponent(),
            pendingProposal = null,
            completedTurnsInRound = 0,
            roundNumber = 1,
            matchFormat = matchFormat,
            startingProposerRound1 = startingProposer,
            scoreSummary = ScoringEngine.evaluate(emptyBoard),
            history = emptyList(),
            round1Result = null,
            round2Result = null,
            isRoundFinished = false,
            isMatchFinished = false
        )
    }

    /**
     * Phase A — Proposal.
     * The proposing player selects two distinct empty positions on the board.
     */
    fun propose(state: MatchState, first: Position, second: Position): Result<MatchState> {
        if (state.isMatchFinished) {
            return Result.failure(
                RevjogRuleException(RuleViolation.GAME_ALREADY_FINISHED, "Match is already finished.")
            )
        }
        if (state.isRoundFinished) {
            return Result.failure(
                RevjogRuleException(RuleViolation.ROUND_ALREADY_FINISHED, "Current round is already finished.")
            )
        }
        if (state.phase != TurnPhase.PROPOSAL) {
            return Result.failure(
                RevjogRuleException(RuleViolation.WRONG_PHASE, "Expected ALLOCATION phase, not PROPOSAL.")
            )
        }
        if (first == second) {
            return Result.failure(
                RevjogRuleException(
                    RuleViolation.DUPLICATE_PROPOSAL_POSITION,
                    "Cannot propose the same position twice: ${first.label}"
                )
            )
        }
        if (!state.board.isEmpty(first) || !state.board.isEmpty(second)) {
            return Result.failure(
                RevjogRuleException(
                    RuleViolation.POSITION_OCCUPIED,
                    "Both proposed positions must be empty: ${first.label}, ${second.label}"
                )
            )
        }

        val proposal = Proposal(first, second)
        return Result.success(
            state.copy(
                phase = TurnPhase.ALLOCATION,
                pendingProposal = proposal
            )
        )
    }

    /**
     * Phase B — Allocation.
     * The allocating player chooses [allocatorPosition] from the two proposed positions
     * to receive their own disc. The other proposed position automatically receives
     * the proposing player's disc. Both discs are placed permanently and roles alternate.
     */
    fun allocate(
        state: MatchState,
        allocatorPosition: Position,
        timestampMs: Long = 0L,
        roundDurationMs: Long = 0L
    ): Result<MatchState> {
        if (state.isMatchFinished) {
            return Result.failure(
                RevjogRuleException(RuleViolation.GAME_ALREADY_FINISHED, "Match is already finished.")
            )
        }
        if (state.isRoundFinished) {
            return Result.failure(
                RevjogRuleException(RuleViolation.ROUND_ALREADY_FINISHED, "Current round is already finished.")
            )
        }
        if (state.phase != TurnPhase.ALLOCATION || state.pendingProposal == null) {
            return Result.failure(
                RevjogRuleException(RuleViolation.WRONG_PHASE, "Expected PROPOSAL phase before ALLOCATION.")
            )
        }
        val proposal = state.pendingProposal
        if (!proposal.contains(allocatorPosition)) {
            return Result.failure(
                RevjogRuleException(
                    RuleViolation.INVALID_ALLOCATION_POSITION,
                    "Allocation position ${allocatorPosition.label} is not in proposal (${proposal.first.label}, ${proposal.second.label})."
                )
            )
        }

        val proposerPosition = proposal.other(allocatorPosition)
        val nextBoard = state.board.withPairPlaced(
            pos1 = allocatorPosition,
            color1 = state.allocator,
            pos2 = proposerPosition,
            color2 = state.proposer
        )
        val nextScore = ScoringEngine.evaluate(nextBoard)
        val newlyLight = nextScore.lightScore - state.scoreSummary.lightScore
        val newlyDark = nextScore.darkScore - state.scoreSummary.darkScore
        val nextCompletedTurns = state.completedTurnsInRound + 1

        val turnRecord = TurnRecord(
            turnNumber = nextCompletedTurns,
            roundNumber = state.roundNumber,
            proposer = state.proposer,
            allocator = state.allocator,
            proposal = proposal,
            allocation = AllocationChoice(
                allocatorPosition = allocatorPosition,
                proposerPosition = proposerPosition
            ),
            scoreAfterLight = nextScore.lightScore,
            scoreAfterDark = nextScore.darkScore,
            newlyScoredLight = newlyLight,
            newlyScoredDark = newlyDark,
            timestampMs = timestampMs
        )

        val roundEnded = nextCompletedTurns == Position.TOTAL_TURNS_PER_ROUND || nextBoard.isFull
        val roundWinner = when {
            nextScore.lightScore > nextScore.darkScore -> PlayerColor.LIGHT
            nextScore.darkScore > nextScore.lightScore -> PlayerColor.DARK
            else -> null
        }

        var r1Result = state.round1Result
        var r2Result = state.round2Result
        var matchEnded = false

        if (roundEnded) {
            val startingProposerThisRound = if (state.roundNumber == 1) {
                state.startingProposerRound1
            } else {
                state.startingProposerRound1.opponent()
            }
            val result = RoundResult(
                roundNumber = state.roundNumber,
                startingProposer = startingProposerThisRound,
                lightScore = nextScore.lightScore,
                darkScore = nextScore.darkScore,
                winner = roundWinner,
                totalTurns = nextCompletedTurns,
                durationMs = roundDurationMs
            )
            if (state.roundNumber == 1) {
                r1Result = result
                matchEnded = (state.matchFormat == MatchFormat.SINGLE_ROUND)
            } else {
                r2Result = result
                matchEnded = true
            }
        }

        // Exchange roles for next turn
        val nextProposer = state.allocator
        val nextAllocator = state.proposer

        return Result.success(
            state.copy(
                board = nextBoard,
                phase = TurnPhase.PROPOSAL,
                proposer = nextProposer,
                allocator = nextAllocator,
                pendingProposal = null,
                completedTurnsInRound = nextCompletedTurns,
                scoreSummary = nextScore,
                history = state.history + turnRecord,
                round1Result = r1Result,
                round2Result = r2Result,
                isRoundFinished = roundEnded,
                isMatchFinished = matchEnded
            )
        )
    }

    /**
     * Advances an Official Two-Round Match from finished Round 1 to Round 2.
     * Resets the board and reverses the starting proposer.
     */
    fun startNextRound(state: MatchState): Result<MatchState> {
        if (state.matchFormat != MatchFormat.OFFICIAL_TWO_ROUND ||
            state.roundNumber != 1 ||
            !state.isRoundFinished ||
            state.isMatchFinished
        ) {
            return Result.failure(
                RevjogRuleException(
                    RuleViolation.NEXT_ROUND_NOT_AVAILABLE,
                    "Cannot start Round 2 in the current state."
                )
            )
        }

        val round2Starter = state.startingProposerRound1.opponent()
        val emptyBoard = Board.empty()
        return Result.success(
            state.copy(
                board = emptyBoard,
                phase = TurnPhase.PROPOSAL,
                proposer = round2Starter,
                allocator = round2Starter.opponent(),
                pendingProposal = null,
                completedTurnsInRound = 0,
                roundNumber = 2,
                scoreSummary = ScoringEngine.evaluate(emptyBoard),
                isRoundFinished = false,
                isMatchFinished = false
            )
        )
    }

    /**
     * Previews the exact [ScoreSummary] that would result if the allocator chooses [allocatorPosition].
     * Does not mutate or advance game state.
     */
    fun previewAllocation(state: MatchState, allocatorPosition: Position): ScoreSummary? {
        val proposal = state.pendingProposal ?: return null
        if (state.phase != TurnPhase.ALLOCATION || !proposal.contains(allocatorPosition)) return null
        val proposerPosition = proposal.other(allocatorPosition)
        val previewBoard = state.board.withPairPlaced(
            pos1 = allocatorPosition,
            color1 = state.allocator,
            pos2 = proposerPosition,
            color2 = state.proposer
        )
        return ScoringEngine.evaluate(previewBoard)
    }

    /**
     * Undoes the pending proposal or the most recent completed turn within the current round.
     * Strictly disabled unless [allowUndo] is true (Practice Mode only).
     */
    fun undo(state: MatchState, allowUndo: Boolean): Result<MatchState> {
        if (!allowUndo) {
            return Result.failure(
                RevjogRuleException(
                    RuleViolation.UNDO_NOT_ALLOWED,
                    "Undo is prohibited in official competitive matches."
                )
            )
        }

        // If currently in ALLOCATION phase, cancel pending proposal back to PROPOSAL phase
        if (state.phase == TurnPhase.ALLOCATION && state.pendingProposal != null) {
            return Result.success(
                state.copy(
                    phase = TurnPhase.PROPOSAL,
                    pendingProposal = null
                )
            )
        }

        // Otherwise undo the last completed turn in the current round
        val last = state.history.lastOrNull { it.roundNumber == state.roundNumber }
            ?: return Result.failure(
                RevjogRuleException(RuleViolation.NOTHING_TO_UNDO, "No turns to undo in this round.")
            )

        val restoredBoard = state.board.withPairCleared(
            last.allocation.allocatorPosition,
            last.allocation.proposerPosition
        )
        val restoredScore = ScoringEngine.evaluate(restoredBoard)
        val updatedHistory = state.history.dropLast(1)

        return Result.success(
            state.copy(
                board = restoredBoard,
                phase = TurnPhase.PROPOSAL,
                proposer = last.proposer,
                allocator = last.allocator,
                pendingProposal = null,
                completedTurnsInRound = (state.completedTurnsInRound - 1).coerceAtLeast(0),
                scoreSummary = restoredScore,
                history = updatedHistory,
                round1Result = if (state.roundNumber == 1) null else state.round1Result,
                round2Result = if (state.roundNumber == 2) null else state.round2Result,
                isRoundFinished = false,
                isMatchFinished = false
            )
        )
    }
}
