package hu.revjog.game.engine

import hu.revjog.game.engine.ai.AiEngine
import hu.revjog.game.engine.board.Board
import hu.revjog.game.engine.model.AiDifficulty
import hu.revjog.game.engine.model.MatchFormat
import hu.revjog.game.engine.model.PlayerColor
import hu.revjog.game.engine.model.Position
import hu.revjog.game.engine.model.RevjogRuleException
import hu.revjog.game.engine.model.RuleViolation
import hu.revjog.game.engine.model.TurnPhase
import hu.revjog.game.engine.rules.RevjogEngine
import hu.revjog.game.engine.rules.ScoringEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RevjogEngineTest {

    @Test
    fun all16Completed2x2PatternsScoreAccordingToLawOfRarity() {
        for (mask in 0 until 16) {
            val cells = ByteArray(36)
            var lightCount = 0
            var darkCount = 0
            val positions = listOf(0, 1, 6, 7) // Top-left 2x2 square (A1, B1, A2, B2)
            for (bit in 0 until 4) {
                val isLight = ((mask shr bit) and 1) == 1
                cells[positions[bit]] = if (isLight) Board.LIGHT_BYTE else Board.DARK_BYTE
                if (isLight) lightCount++ else darkCount++
            }
            val board = Board.fromRaw(cells)
            val summary = ScoringEngine.evaluate(board)
            val expectedLight = if (lightCount == 1 && darkCount == 3) 1 else 0
            val expectedDark = if (darkCount == 1 && lightCount == 3) 1 else 0
            assertEquals("Mask $mask light score mismatch", expectedLight, summary.lightScore)
            assertEquals("Mask $mask dark score mismatch", expectedDark, summary.darkScore)
        }
    }

    @Test
    fun all25ScoringSquarePositionsAreEvaluatedIndependently() {
        var tested = 0
        for (r in 0..4) {
            for (c in 0..4) {
                val cells = ByteArray(36)
                cells[r * 6 + c] = Board.LIGHT_BYTE
                cells[r * 6 + (c + 1)] = Board.DARK_BYTE
                cells[(r + 1) * 6 + c] = Board.DARK_BYTE
                cells[(r + 1) * 6 + (c + 1)] = Board.DARK_BYTE
                val summary = ScoringEngine.evaluate(Board.fromRaw(cells))
                assertEquals("Square ($r,$c) should award 1 to Light", 1, summary.lightScore)
                assertEquals("Square ($r,$c) should award 0 to Dark", 0, summary.darkScore)
                tested++
            }
        }
        assertEquals(25, tested)
    }

    @Test
    fun overlappingScoringSquaresCountSharedDiscMultipleTimes() {
        // Place a 3x3 block of Dark discs with a single Light disc in the center (B2 = row 1, col 1).
        // The center Light disc participates in 4 overlapping 2x2 squares, each having 1 Light + 3 Dark -> Light gets 4 points!
        val cells = ByteArray(36)
        for (r in 0..2) {
            for (c in 0..2) {
                cells[r * 6 + c] = if (r == 1 && c == 1) Board.LIGHT_BYTE else Board.DARK_BYTE
            }
        }
        val summary = ScoringEngine.evaluate(Board.fromRaw(cells))
        assertEquals(4, summary.lightScore)
        assertEquals(0, summary.darkScore)
        assertEquals(4, summary.completedScoringSquares.size)
    }

    @Test
    fun incompleteSquaresScoreZeroPoints() {
        val cells = ByteArray(36)
        cells[0] = Board.LIGHT_BYTE
        cells[1] = Board.DARK_BYTE
        cells[6] = Board.DARK_BYTE
        // (1,1) left empty -> incomplete 2x2
        val summary = ScoringEngine.evaluate(Board.fromRaw(cells))
        assertEquals(0, summary.lightScore)
        assertEquals(0, summary.darkScore)
        assertTrue(summary.completedScoringSquares.isEmpty())
    }

    @Test
    fun illegalDuplicateAndOccupiedProposalsAreRejected() {
        val initial = RevjogEngine.createNewMatch()
        val dupResult = RevjogEngine.propose(initial, Position(0, 0), Position(0, 0))
        assertTrue(dupResult.isFailure)
        assertEquals(
            RuleViolation.DUPLICATE_PROPOSAL_POSITION,
            (dupResult.exceptionOrNull() as RevjogRuleException).violation
        )

        val proposed = RevjogEngine.propose(initial, Position(0, 0), Position(0, 1)).getOrThrow()
        val allocated = RevjogEngine.allocate(proposed, Position(0, 0)).getOrThrow()

        val occupiedResult = RevjogEngine.propose(allocated, Position(0, 0), Position(2, 2))
        assertTrue(occupiedResult.isFailure)
        assertEquals(
            RuleViolation.POSITION_OCCUPIED,
            (occupiedResult.exceptionOrNull() as RevjogRuleException).violation
        )
    }

    @Test
    fun allocationPlacesCorrectColorsAndAlternatesRoles() {
        val s0 = RevjogEngine.createNewMatch(startingProposer = PlayerColor.LIGHT)
        assertEquals(PlayerColor.LIGHT, s0.proposer)
        assertEquals(PlayerColor.DARK, s0.allocator)
        assertEquals(TurnPhase.PROPOSAL, s0.phase)

        val p1 = Position.fromLabel("A1")
        val p2 = Position.fromLabel("F6")
        val s1 = RevjogEngine.propose(s0, p1, p2).getOrThrow()
        assertEquals(TurnPhase.ALLOCATION, s1.phase)

        // Illegal allocation outside proposal
        val badAlloc = RevjogEngine.allocate(s1, Position.fromLabel("C3"))
        assertTrue(badAlloc.isFailure)
        assertEquals(
            RuleViolation.INVALID_ALLOCATION_POSITION,
            (badAlloc.exceptionOrNull() as RevjogRuleException).violation
        )

        // Dark chooses F6 -> Dark on F6, Light on A1; next turn Dark proposes, Light allocates
        val s2 = RevjogEngine.allocate(s1, p2).getOrThrow()
        assertEquals(PlayerColor.DARK, s2.board.get(p2))
        assertEquals(PlayerColor.LIGHT, s2.board.get(p1))
        assertEquals(PlayerColor.DARK, s2.proposer)
        assertEquals(PlayerColor.LIGHT, s2.allocator)
        assertEquals(TurnPhase.PROPOSAL, s2.phase)
        assertEquals(1, s2.completedTurnsInRound)
    }

    @Test
    fun fullRoundCompletesInExactly18TurnsWith18DiscsEach() {
        val ai = AiEngine(Random(42))
        var state = RevjogEngine.createNewMatch()
        var turns = 0
        while (!state.isRoundFinished) {
            val proposal = ai.chooseProposal(state, AiDifficulty.BEGINNER)
            state = RevjogEngine.propose(state, proposal.first, proposal.second).getOrThrow()
            val alloc = ai.chooseAllocation(state, AiDifficulty.BEGINNER)
            state = RevjogEngine.allocate(state, alloc).getOrThrow()
            turns++
        }
        assertEquals(18, turns)
        assertEquals(18, state.completedTurnsInRound)
        assertEquals(18, state.board.lightCount)
        assertEquals(18, state.board.darkCount)
        assertEquals(0, state.board.emptyCount)
        assertTrue(state.isRoundFinished)
        assertTrue(state.isMatchFinished)
    }

    @Test
    fun officialTwoRoundMatchReversesStartingRoleAndSumsScores() {
        val ai = AiEngine(Random(1526))
        var state = RevjogEngine.createNewMatch(
            matchFormat = MatchFormat.OFFICIAL_TWO_ROUND,
            startingProposer = PlayerColor.LIGHT
        )
        while (!state.isRoundFinished) {
            val prop = ai.chooseProposal(state, AiDifficulty.EASY)
            state = RevjogEngine.propose(state, prop.first, prop.second).getOrThrow()
            val alloc = ai.chooseAllocation(state, AiDifficulty.EASY)
            state = RevjogEngine.allocate(state, alloc).getOrThrow()
        }
        assertTrue(state.isRoundFinished)
        assertFalse(state.isMatchFinished)
        val r1 = state.round1Result
        assertNotNull(r1)
        assertEquals(PlayerColor.LIGHT, r1!!.startingProposer)

        state = RevjogEngine.startNextRound(state).getOrThrow()
        assertEquals(2, state.roundNumber)
        assertEquals(PlayerColor.DARK, state.proposer)
        assertEquals(36, state.board.emptyCount)

        while (!state.isRoundFinished) {
            val prop = ai.chooseProposal(state, AiDifficulty.EASY)
            state = RevjogEngine.propose(state, prop.first, prop.second).getOrThrow()
            val alloc = ai.chooseAllocation(state, AiDifficulty.EASY)
            state = RevjogEngine.allocate(state, alloc).getOrThrow()
        }
        assertTrue(state.isMatchFinished)
        val r2 = state.round2Result!!
        assertEquals(PlayerColor.DARK, r2.startingProposer)
        assertEquals(r1.lightScore + r2.lightScore, state.combinedLightScore)
        assertEquals(r1.darkScore + r2.darkScore, state.combinedDarkScore)
    }

    @Test
    fun boardColorRotationAndReflectionSymmetryPreserveScores() {
        val rng = Random(999)
        repeat(100) {
            val raw = ByteArray(36) {
                when (rng.nextInt(3)) {
                    0 -> Board.EMPTY
                    1 -> Board.LIGHT_BYTE
                    else -> Board.DARK_BYTE
                }
            }
            val board = Board.fromRaw(raw)
            val base = ScoringEngine.evaluate(board)

            val rot = ScoringEngine.evaluate(board.rotate90Clockwise())
            assertEquals(base.lightScore, rot.lightScore)
            assertEquals(base.darkScore, rot.darkScore)

            val ref = ScoringEngine.evaluate(board.reflectHorizontal())
            assertEquals(base.lightScore, ref.lightScore)
            assertEquals(base.darkScore, ref.darkScore)

            val swapped = ScoringEngine.evaluate(board.swapColors())
            assertEquals(base.lightScore, swapped.darkScore)
            assertEquals(base.darkScore, swapped.lightScore)
        }
    }

    @Test
    fun boardSerializationRestoresExactState() {
        val ai = AiEngine(Random(77))
        var state = RevjogEngine.createNewMatch()
        repeat(9) {
            val p = ai.chooseProposal(state, AiDifficulty.BEGINNER)
            state = RevjogEngine.propose(state, p.first, p.second).getOrThrow()
            val a = ai.chooseAllocation(state, AiDifficulty.BEGINNER)
            state = RevjogEngine.allocate(state, a).getOrThrow()
        }
        val serialized = state.board.serialize()
        val restored = Board.deserialize(serialized)
        assertEquals(state.board, restored)
        assertEquals(ScoringEngine.evaluate(state.board), ScoringEngine.evaluate(restored))
    }

    @Test
    fun practiceUndoAllowedOnlyWhenPermitted() {
        val s0 = RevjogEngine.createNewMatch()
        val s1 = RevjogEngine.propose(s0, Position(0, 0), Position(1, 1)).getOrThrow()
        val s2 = RevjogEngine.allocate(s1, Position(0, 0)).getOrThrow()

        // Official mode prohibits undo
        val forbidden = RevjogEngine.undo(s2, allowUndo = false)
        assertTrue(forbidden.isFailure)
        assertEquals(
            RuleViolation.UNDO_NOT_ALLOWED,
            (forbidden.exceptionOrNull() as RevjogRuleException).violation
        )

        // Practice mode allows undo
        val undone = RevjogEngine.undo(s2, allowUndo = true).getOrThrow()
        assertEquals(s0.board, undone.board)
        assertEquals(0, undone.completedTurnsInRound)
        assertEquals(PlayerColor.LIGHT, undone.proposer)
        assertNull(undone.pendingProposal)
    }

    @Test
    fun allFiveAiDifficultiesProduceLegalMoves() {
        val ai = AiEngine(Random(2026))
        for (diff in AiDifficulty.entries) {
            var state = RevjogEngine.createNewMatch()
            while (!state.isRoundFinished) {
                val prop = ai.chooseProposal(state, diff)
                state = RevjogEngine.propose(state, prop.first, prop.second).getOrThrow()
                val alloc = ai.chooseAllocation(state, diff)
                state = RevjogEngine.allocate(state, alloc).getOrThrow()
            }
            assertEquals(18, state.completedTurnsInRound)
        }
    }
}
