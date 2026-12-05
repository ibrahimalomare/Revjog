package hu.revjog.game.engine.model

import kotlinx.serialization.Serializable

/**
 * The two disc colors in Révjog.
 * Each player receives exactly 18 discs per round.
 */
@Serializable
enum class PlayerColor {
    LIGHT,
    DARK;

    fun opponent(): PlayerColor = if (this == LIGHT) DARK else LIGHT
}

/**
 * The two phases within every single turn of Révjog.
 * Phase A (PROPOSAL): Proposer selects two distinct empty squares.
 * Phase B (ALLOCATION): Allocator chooses which square gets their disc and which gets the proposer's disc.
 */
@Serializable
enum class TurnPhase {
    PROPOSAL,
    ALLOCATION
}

/**
 * Playable modes in the Révjog application.
 */
@Serializable
enum class GameMode {
    LOCAL_MULTIPLAYER,
    VS_AI,
    AI_VS_AI,
    PRACTICE
}

/**
 * Official competitive matches consist of two rounds with reversed starting roles.
 * Casual matches consist of a single 18-turn round.
 */
@Serializable
enum class MatchFormat {
    SINGLE_ROUND,
    OFFICIAL_TWO_ROUND
}

/**
 * Five AI difficulty levels from Beginner to Master.
 */
@Serializable
enum class AiDifficulty {
    BEGINNER,
    EASY,
    MEDIUM,
    HARD,
    MASTER
}

/**
 * A coordinate on the 6x6 Révjog board.
 * Columns are labeled A–F (col 0..5).
 * Rows are labeled 1–6 (row 0..5).
 */
@Serializable
data class Position(val row: Int, val col: Int) {
    init {
        require(row in 0 until BOARD_SIZE) { "Row out of bounds: $row" }
        require(col in 0 until BOARD_SIZE) { "Column out of bounds: $col" }
    }

    val index: Int get() = row * BOARD_SIZE + col

    /** Human-readable coordinate label such as "A1" through "F6". */
    val label: String get() = "${COL_LABELS[col]}${row + 1}"

    companion object {
        const val BOARD_SIZE = 6
        const val CELL_COUNT = BOARD_SIZE * BOARD_SIZE
        const val TOTAL_TURNS_PER_ROUND = 18
        const val SCORING_SQUARE_COUNT = 25
        private const val COL_LABELS = "ABCDEF"

        fun fromIndex(index: Int): Position {
            require(index in 0 until CELL_COUNT) { "Index out of bounds: $index" }
            return Position(index / BOARD_SIZE, index % BOARD_SIZE)
        }

        fun fromLabel(label: String): Position {
            require(label.length == 2) { "Invalid coordinate label: $label" }
            val col = COL_LABELS.indexOf(label[0].uppercaseChar())
            val row = label[1].digitToIntOrNull()?.minus(1) ?: -1
            require(col in 0 until BOARD_SIZE && row in 0 until BOARD_SIZE) {
                "Invalid coordinate label: $label"
            }
            return Position(row, col)
        }

        val ALL: List<Position> = List(CELL_COUNT) { fromIndex(it) }
    }
}

/**
 * Phase A output: two distinct empty positions proposed by the proposing player.
 */
@Serializable
data class Proposal(
    val first: Position,
    val second: Position
) {
    init {
        require(first != second) { "Proposal positions must be distinct: $first" }
    }

    fun contains(position: Position): Boolean = position == first || position == second

    fun other(position: Position): Position = when (position) {
        first -> second
        second -> first
        else -> throw IllegalArgumentException("Position $position is not part of proposal $this")
    }
}

/**
 * Phase B output: specifies which proposed position receives the allocator's disc
 * and which receives the proposer's disc.
 */
@Serializable
data class AllocationChoice(
    val allocatorPosition: Position,
    val proposerPosition: Position
) {
    init {
        require(allocatorPosition != proposerPosition) {
            "Allocation positions must be distinct"
        }
    }
}

/**
 * Immutable record of one completed turn (Proposal + Allocation).
 */
@Serializable
data class TurnRecord(
    val turnNumber: Int,
    val roundNumber: Int,
    val proposer: PlayerColor,
    val allocator: PlayerColor,
    val proposal: Proposal,
    val allocation: AllocationChoice,
    val scoreAfterLight: Int,
    val scoreAfterDark: Int,
    val newlyScoredLight: Int = 0,
    val newlyScoredDark: Int = 0,
    val timestampMs: Long = 0L
)

/**
 * Represents one of the 25 overlapping 2x2 scoring squares on the 6x6 board.
 * Top-left coordinates range from (0,0) to (4,4).
 */
@Serializable
data class ScoringSquare(
    val topLeftRow: Int,
    val topLeftCol: Int,
    val lightCount: Int,
    val darkCount: Int,
    val isComplete: Boolean,
    val winner: PlayerColor?
) {
    val cells: List<Position>
        get() = listOf(
            Position(topLeftRow, topLeftCol),
            Position(topLeftRow, topLeftCol + 1),
            Position(topLeftRow + 1, topLeftCol),
            Position(topLeftRow + 1, topLeftCol + 1)
        )
}

/**
 * Aggregate score evaluation under the Law of Rarity.
 */
@Serializable
data class ScoreSummary(
    val lightScore: Int,
    val darkScore: Int,
    val squares: List<ScoringSquare>
) {
    val completedScoringSquares: List<ScoringSquare>
        get() = squares.filter { it.isComplete && it.winner != null }

    fun scoreFor(color: PlayerColor): Int = if (color == PlayerColor.LIGHT) lightScore else darkScore
}

/**
 * Final outcome of a single completed 18-turn round.
 */
@Serializable
data class RoundResult(
    val roundNumber: Int,
    val startingProposer: PlayerColor,
    val lightScore: Int,
    val darkScore: Int,
    val winner: PlayerColor?,
    val totalTurns: Int,
    val durationMs: Long
)

/**
 * Strategic hint returned in Practice Mode.
 */
data class StrategicHint(
    val phase: TurnPhase,
    val recommendedProposal: Proposal? = null,
    val recommendedAllocation: Position? = null,
    val expectedScoreDelta: Double = 0.0,
    val reasonKey: HintReason = HintReason.BALANCED_CONTROL
)

enum class HintReason {
    IMMEDIATE_RARITY_POINT,
    BLOCK_OPPONENT_RARITY,
    CREATE_RARITY_TRAP,
    INTERIOR_OVERLAP_CONTROL,
    BALANCED_CONTROL
}

/**
 * Structured error codes for strict rule enforcement.
 */
enum class RuleViolation {
    GAME_ALREADY_FINISHED,
    ROUND_ALREADY_FINISHED,
    WRONG_PHASE,
    POSITION_OCCUPIED,
    DUPLICATE_PROPOSAL_POSITION,
    INVALID_ALLOCATION_POSITION,
    UNDO_NOT_ALLOWED,
    NOTHING_TO_UNDO,
    NEXT_ROUND_NOT_AVAILABLE
}

class RevjogRuleException(
    val violation: RuleViolation,
    override val message: String
) : IllegalStateException(message)
