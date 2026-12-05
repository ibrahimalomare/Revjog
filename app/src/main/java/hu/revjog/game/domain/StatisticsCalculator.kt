package hu.revjog.game.domain

import hu.revjog.game.data.db.MatchHistoryEntity
import hu.revjog.game.engine.model.AiDifficulty
import hu.revjog.game.engine.model.GameMode
import hu.revjog.game.engine.model.PlayerColor

data class RecordTriple(
    val wins: Int = 0,
    val losses: Int = 0,
    val draws: Int = 0
) {
    val total: Int get() = wins + losses + draws
}

data class PlayerStatistics(
    val totalGames: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    val draws: Int = 0,
    val winPercentage: Double = 0.0,
    val averageScore: Double = 0.0,
    val highestScore: Int = 0,
    val longestWinStreak: Int = 0,
    val averageDurationMs: Long = 0L,
    val byAiDifficulty: Map<AiDifficulty, RecordTriple> = emptyMap(),
    val startingAsProposer: RecordTriple = RecordTriple(),
    val startingAsAllocator: RecordTriple = RecordTriple()
)

object StatisticsCalculator {

    fun calculate(matches: List<MatchHistoryEntity>): PlayerStatistics {
        val relevant = matches.filter { it.gameMode != GameMode.AI_VS_AI.name }
        if (relevant.isEmpty()) return PlayerStatistics()

        var wins = 0
        var losses = 0
        var draws = 0
        var sumScore = 0
        var highest = 0
        var sumDuration = 0L
        var streak = 0
        var longestStreak = 0

        val aiMap = mutableMapOf<AiDifficulty, RecordTriple>()
        var propW = 0; var propL = 0; var propD = 0
        var allocW = 0; var allocL = 0; var allocD = 0

        for (m in relevant.sortedBy { it.completedAtMs }) {
            val trackedColor = m.humanColor ?: PlayerColor.LIGHT.name
            val myScore = if (trackedColor == PlayerColor.LIGHT.name) m.finalLightScore else m.finalDarkScore
            sumScore += myScore
            if (myScore > highest) highest = myScore
            sumDuration += m.durationMs

            val outcome = when {
                m.winnerColor == null -> 0
                m.winnerColor == trackedColor -> 1
                else -> -1
            }

            when (outcome) {
                1 -> {
                    wins++
                    streak++
                    if (streak > longestStreak) longestStreak = streak
                }
                -1 -> {
                    losses++
                    streak = 0
                }
                else -> {
                    draws++
                    streak = 0
                }
            }

            if (m.gameMode == GameMode.VS_AI.name && m.aiDifficulty != null) {
                val diff = runCatching { AiDifficulty.valueOf(m.aiDifficulty) }.getOrNull()
                if (diff != null) {
                    val prev = aiMap[diff] ?: RecordTriple()
                    aiMap[diff] = when (outcome) {
                        1 -> prev.copy(wins = prev.wins + 1)
                        -1 -> prev.copy(losses = prev.losses + 1)
                        else -> prev.copy(draws = prev.draws + 1)
                    }
                }
            }

            val startedAsProposer = m.startingProposerRound1 == trackedColor
            if (startedAsProposer) {
                when (outcome) {
                    1 -> propW++
                    -1 -> propL++
                    else -> propD++
                }
            } else {
                when (outcome) {
                    1 -> allocW++
                    -1 -> allocL++
                    else -> allocD++
                }
            }
        }

        val total = relevant.size
        return PlayerStatistics(
            totalGames = total,
            wins = wins,
            losses = losses,
            draws = draws,
            winPercentage = (wins.toDouble() / total) * 100.0,
            averageScore = sumScore.toDouble() / total,
            highestScore = highest,
            longestWinStreak = longestStreak,
            averageDurationMs = sumDuration / total,
            byAiDifficulty = aiMap,
            startingAsProposer = RecordTriple(propW, propL, propD),
            startingAsAllocator = RecordTriple(allocW, allocL, allocD)
        )
    }

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return "%d:%02d".format(minutes, seconds)
    }
}
