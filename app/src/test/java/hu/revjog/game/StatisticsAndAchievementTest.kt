package hu.revjog.game

import hu.revjog.game.data.db.MatchHistoryEntity
import hu.revjog.game.domain.AchievementId
import hu.revjog.game.domain.AchievementTracker
import hu.revjog.game.domain.StatisticsCalculator
import hu.revjog.game.engine.model.AiDifficulty
import hu.revjog.game.engine.model.GameMode
import hu.revjog.game.engine.model.MatchFormat
import hu.revjog.game.engine.model.PlayerColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StatisticsAndAchievementTest {

    private fun sampleMatch(
        id: Long,
        lightScore: Int,
        darkScore: Int,
        winner: String?,
        aiDiff: String? = AiDifficulty.HARD.name,
        format: String = MatchFormat.OFFICIAL_TWO_ROUND.name,
        completedAt: Long = id * 1000L
    ) = MatchHistoryEntity(
        id = id,
        gameMode = GameMode.VS_AI.name,
        matchFormat = format,
        lightPlayerName = "Player 1",
        darkPlayerName = "AI",
        humanColor = PlayerColor.LIGHT.name,
        aiDifficulty = aiDiff,
        startingProposerRound1 = PlayerColor.LIGHT.name,
        round1LightScore = lightScore,
        round1DarkScore = darkScore,
        round2LightScore = null,
        round2DarkScore = null,
        finalLightScore = lightScore,
        finalDarkScore = darkScore,
        winnerColor = winner,
        durationMs = 120_000L,
        finalBoardSerialized = ".".repeat(36),
        historyJson = "[]",
        completedAtMs = completedAt
    )

    @Test
    fun statisticsCalculatorComputesWinRateStreakAndAiBreakdown() {
        val matches = listOf(
            sampleMatch(1, 9, 4, PlayerColor.LIGHT.name),
            sampleMatch(2, 7, 3, PlayerColor.LIGHT.name),
            sampleMatch(3, 5, 5, null),
            sampleMatch(4, 4, 8, PlayerColor.DARK.name)
        )
        val stats = StatisticsCalculator.calculate(matches)
        assertEquals(4, stats.totalGames)
        assertEquals(2, stats.wins)
        assertEquals(1, stats.losses)
        assertEquals(1, stats.draws)
        assertEquals(50.0, stats.winPercentage, 0.01)
        assertEquals(9, stats.highestScore)
        assertEquals(2, stats.longestWinStreak)
        assertEquals(2, stats.byAiDifficulty[AiDifficulty.HARD]?.wins)
    }

    @Test
    fun achievementTrackerUnlocksObjectiveStrategicMilestones() {
        val matches = listOf(
            sampleMatch(1, 9, 0, PlayerColor.LIGHT.name, aiDiff = AiDifficulty.HARD.name)
        )
        val results = AchievementTracker.evaluateAll(
            matches = matches,
            existing = emptyMap(),
            decodeHistory = { emptyList() },
            nowMs = 999L
        ).associateBy { it.achievementId }

        assertTrue(results[AchievementId.FIRST_VICTORY.name]!!.isUnlocked)
        assertTrue(results[AchievementId.DANUBE_MASTER.name]!!.isUnlocked)
        assertTrue(results[AchievementId.ART_OF_RARITY.name]!!.isUnlocked)
        assertTrue(results[AchievementId.THE_STRATEGIST.name]!!.isUnlocked)
        assertTrue(results[AchievementId.NOBLE_TACTICIAN.name]!!.isUnlocked)
        assertTrue(results[AchievementId.CLEAN_SHEET.name]!!.isUnlocked)
    }
}
