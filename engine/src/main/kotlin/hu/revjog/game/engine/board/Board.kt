package hu.revjog.game.engine.board

import hu.revjog.game.engine.model.PlayerColor
import hu.revjog.game.engine.model.Position

/**
 * Immutable 6x6 Révjog board backed by a compact 36-element byte array.
 * Cell encoding: 0 = empty, 1 = LIGHT, 2 = DARK.
 */
class Board private constructor(
    private val cells: ByteArray
) {
    val emptyCount: Int
    val lightCount: Int
    val darkCount: Int

    init {
        var e = 0
        var l = 0
        var d = 0
        for (i in 0 until Position.CELL_COUNT) {
            when (cells[i]) {
                EMPTY -> e++
                LIGHT_BYTE -> l++
                DARK_BYTE -> d++
            }
        }
        emptyCount = e
        lightCount = l
        darkCount = d
    }

    val isFull: Boolean get() = emptyCount == 0

    fun get(pos: Position): PlayerColor? = decode(cells[pos.index])

    fun get(row: Int, col: Int): PlayerColor? = decode(cells[row * Position.BOARD_SIZE + col])

    fun getRaw(row: Int, col: Int): Byte = cells[row * Position.BOARD_SIZE + col]

    fun getRawByIndex(index: Int): Byte = cells[index]

    fun isEmpty(pos: Position): Boolean = cells[pos.index] == EMPTY

    fun emptyPositions(): List<Position> {
        val result = ArrayList<Position>(emptyCount)
        for (i in 0 until Position.CELL_COUNT) {
            if (cells[i] == EMPTY) result.add(Position.fromIndex(i))
        }
        return result
    }

    fun emptyIndices(): IntArray {
        val result = IntArray(emptyCount)
        var k = 0
        for (i in 0 until Position.CELL_COUNT) {
            if (cells[i] == EMPTY) result[k++] = i
        }
        return result
    }

    /**
     * Returns a new Board with both discs permanently placed.
     * Enforces that both positions are distinct and currently empty.
     */
    fun withPairPlaced(
        pos1: Position,
        color1: PlayerColor,
        pos2: Position,
        color2: PlayerColor
    ): Board {
        require(pos1 != pos2) { "Cannot place two discs on the same position: $pos1" }
        require(isEmpty(pos1)) { "Position $pos1 is already occupied" }
        require(isEmpty(pos2)) { "Position $pos2 is already occupied" }
        val next = cells.copyOf()
        next[pos1.index] = encode(color1)
        next[pos2.index] = encode(color2)
        return Board(next)
    }

    /**
     * Returns a new Board with both positions cleared (used exclusively for Practice Mode undo).
     */
    fun withPairCleared(pos1: Position, pos2: Position): Board {
        val next = cells.copyOf()
        next[pos1.index] = EMPTY
        next[pos2.index] = EMPTY
        return Board(next)
    }

    /**
     * Returns a new Board rotated 90 degrees clockwise (for symmetry testing).
     */
    fun rotate90Clockwise(): Board {
        val next = ByteArray(Position.CELL_COUNT)
        for (r in 0 until Position.BOARD_SIZE) {
            for (c in 0 until Position.BOARD_SIZE) {
                val newR = c
                val newC = Position.BOARD_SIZE - 1 - r
                next[newR * Position.BOARD_SIZE + newC] = cells[r * Position.BOARD_SIZE + c]
            }
        }
        return Board(next)
    }

    /**
     * Returns a new Board reflected horizontally (left-right mirror).
     */
    fun reflectHorizontal(): Board {
        val next = ByteArray(Position.CELL_COUNT)
        for (r in 0 until Position.BOARD_SIZE) {
            for (c in 0 until Position.BOARD_SIZE) {
                val newC = Position.BOARD_SIZE - 1 - c
                next[r * Position.BOARD_SIZE + newC] = cells[r * Position.BOARD_SIZE + c]
            }
        }
        return Board(next)
    }

    /**
     * Returns a new Board with LIGHT and DARK discs swapped (for color symmetry verification).
     */
    fun swapColors(): Board {
        val next = ByteArray(Position.CELL_COUNT)
        for (i in 0 until Position.CELL_COUNT) {
            next[i] = when (cells[i]) {
                LIGHT_BYTE -> DARK_BYTE
                DARK_BYTE -> LIGHT_BYTE
                else -> EMPTY
            }
        }
        return Board(next)
    }

    /** Compact 36-character serialization: '.' = empty, 'L' = LIGHT, 'D' = DARK. */
    fun serialize(): String = buildString(Position.CELL_COUNT) {
        for (i in 0 until Position.CELL_COUNT) {
            append(
                when (cells[i]) {
                    LIGHT_BYTE -> 'L'
                    DARK_BYTE -> 'D'
                    else -> '.'
                }
            )
        }
    }

    fun copyRawCells(): ByteArray = cells.copyOf()

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Board) return false
        return cells.contentEquals(other.cells)
    }

    override fun hashCode(): Int = cells.contentHashCode()

    override fun toString(): String = buildString {
        appendLine("  A B C D E F")
        for (r in 0 until Position.BOARD_SIZE) {
            append("${r + 1} ")
            for (c in 0 until Position.BOARD_SIZE) {
                val ch = when (getRaw(r, c)) {
                    LIGHT_BYTE -> 'L'
                    DARK_BYTE -> 'D'
                    else -> '.'
                }
                append(ch)
                if (c < Position.BOARD_SIZE - 1) append(' ')
            }
            if (r < Position.BOARD_SIZE - 1) appendLine()
        }
    }

    companion object {
        const val EMPTY: Byte = 0
        const val LIGHT_BYTE: Byte = 1
        const val DARK_BYTE: Byte = 2

        fun empty(): Board = Board(ByteArray(Position.CELL_COUNT))

        fun fromRaw(cells: ByteArray): Board {
            require(cells.size == Position.CELL_COUNT) { "Expected 36 cells, got ${cells.size}" }
            return Board(cells.copyOf())
        }

        fun deserialize(serialized: String): Board {
            require(serialized.length == Position.CELL_COUNT) {
                "Serialized board must be 36 chars, got ${serialized.length}"
            }
            val arr = ByteArray(Position.CELL_COUNT)
            for (i in 0 until Position.CELL_COUNT) {
                arr[i] = when (serialized[i]) {
                    'L' -> LIGHT_BYTE
                    'D' -> DARK_BYTE
                    '.' -> EMPTY
                    else -> throw IllegalArgumentException("Invalid board char '${serialized[i]}' at $i")
                }
            }
            return Board(arr)
        }

        fun encode(color: PlayerColor): Byte = when (color) {
            PlayerColor.LIGHT -> LIGHT_BYTE
            PlayerColor.DARK -> DARK_BYTE
        }

        fun decode(raw: Byte): PlayerColor? = when (raw) {
            LIGHT_BYTE -> PlayerColor.LIGHT
            DARK_BYTE -> PlayerColor.DARK
            else -> null
        }
    }
}
