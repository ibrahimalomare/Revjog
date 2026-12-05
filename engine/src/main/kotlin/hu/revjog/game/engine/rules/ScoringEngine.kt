package hu.revjog.game.engine.rules

import hu.revjog.game.engine.board.Board
import hu.revjog.game.engine.model.PlayerColor
import hu.revjog.game.engine.model.Position
import hu.revjog.game.engine.model.ScoreSummary
import hu.revjog.game.engine.model.ScoringSquare

/**
 * Implements Révjog's exact scoring rule: The Law of Rarity (A ritkaság törvénye).
 *
 * The 6x6 board contains exactly 25 overlapping 2x2 squares (top-left rows 0..4, cols 0..4).
 * Each completed 2x2 square is evaluated independently and counted exactly once:
 * - 1 Light + 3 Dark -> Light receives 1 point.
 * - 1 Dark + 3 Light -> Dark receives 1 point.
 * - 2 Light + 2 Dark -> 0 points.
 * - 4 of the same color -> 0 points.
 * - Incomplete (< 4 discs) -> 0 points.
 */
object ScoringEngine {

    /**
     * Evaluates all 25 overlapping 2x2 squares on [board] and returns the complete [ScoreSummary].
     */
    fun evaluate(board: Board): ScoreSummary {
        var lightScore = 0
        var darkScore = 0
        val squares = ArrayList<ScoringSquare>(Position.SCORING_SQUARE_COUNT)

        for (r in 0 until Position.BOARD_SIZE - 1) {
            for (c in 0 until Position.BOARD_SIZE - 1) {
                var lightCount = 0
                var darkCount = 0
                val cells = byteArrayOf(
                    board.getRaw(r, c),
                    board.getRaw(r, c + 1),
                    board.getRaw(r + 1, c),
                    board.getRaw(r + 1, c + 1)
                )
                for (cell in cells) {
                    if (cell == Board.LIGHT_BYTE) lightCount++
                    else if (cell == Board.DARK_BYTE) darkCount++
                }
                val isComplete = (lightCount + darkCount) == 4
                val winner: PlayerColor? = if (isComplete) {
                    when {
                        lightCount == 1 && darkCount == 3 -> {
                            lightScore++
                            PlayerColor.LIGHT
                        }
                        darkCount == 1 && lightCount == 3 -> {
                            darkScore++
                            PlayerColor.DARK
                        }
                        else -> null
                    }
                } else {
                    null
                }

                squares.add(
                    ScoringSquare(
                        topLeftRow = r,
                        topLeftCol = c,
                        lightCount = lightCount,
                        darkCount = darkCount,
                        isComplete = isComplete,
                        winner = winner
                    )
                )
            }
        }

        return ScoreSummary(
            lightScore = lightScore,
            darkScore = darkScore,
            squares = squares
        )
    }

    /**
     * Allocation-free fast score evaluation returning (lightScore - darkScore) on a raw 36-byte array.
     * Used inside high-frequency AI search loops.
     */
    fun fastScoreDiffLightMinusDark(cells: ByteArray): Int {
        var diff = 0
        for (r in 0 until 5) {
            val rowOffset = r * 6
            val nextRowOffset = rowOffset + 6
            for (c in 0 until 5) {
                val c0 = cells[rowOffset + c]
                if (c0 == Board.EMPTY) continue
                val c1 = cells[rowOffset + c + 1]
                if (c1 == Board.EMPTY) continue
                val c2 = cells[nextRowOffset + c]
                if (c2 == Board.EMPTY) continue
                val c3 = cells[nextRowOffset + c + 1]
                if (c3 == Board.EMPTY) continue

                // Since all 4 cells are non-empty, each is 1 (LIGHT) or 2 (DARK).
                // Sum of 4 values:
                // 4L -> 4, 3L+1D -> 5 (DARK +1), 2L+2D -> 6 (0), 1L+3D -> 7 (LIGHT +1), 4D -> 8
                val sum = c0 + c1 + c2 + c3
                if (sum == 7) diff++
                else if (sum == 5) diff--
            }
        }
        return diff
    }

    /**
     * Returns the number of 2x2 scoring squares that include [pos] (1 for corners, 2 for edges, 4 for interior).
     */
    fun overlapWeight(pos: Position): Int {
        val rMin = maxOf(0, pos.row - 1)
        val rMax = minOf(4, pos.row)
        val cMin = maxOf(0, pos.col - 1)
        val cMax = minOf(4, pos.col)
        return (rMax - rMin + 1) * (cMax - cMin + 1)
    }
}
