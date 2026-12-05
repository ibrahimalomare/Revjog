package hu.revjog.game.domain

import hu.revjog.game.data.db.AchievementEntity
import hu.revjog.game.data.db.MatchHistoryEntity
import hu.revjog.game.engine.model.AiDifficulty
import hu.revjog.game.engine.model.GameMode
import hu.revjog.game.engine.model.MatchFormat
import hu.revjog.game.engine.model.PlayerColor
import hu.revjog.game.engine.model.TurnRecord

enum class AchievementId(val target: Int) {
    FIRST_VICTORY(1),
    DANUBE_MASTER(1),
    ART_OF_RARITY(8),
    PERFECT_PROPOSAL(3),
    THE_STRATEGIST(1),
    MASTER_OF_CROSSING(1),
    NOBLE_TACTICIAN(4),
    HUNDRED_VICTORIES(100),
    CLEAN_SHEET(1),
    WINNING_STREAK(5)
}

/**
 * Evaluates objective strategic achievements based on real completed matches.
 * Achievements never alter competitive gameplay.
 */
object AchievementTracker {

    fun evaluateAll(
        matches: List<MatchHistoryEntity>,
        existing: Map<String, AchievementEntity>,
        decodeHistory: (String) -> List<TurnRecord>,
        nowMs: Long = System.currentTimeMillis()
    ): List<AchievementEntity> {
        val playableMatches = matches.filter {
            it.gameMode == GameMode.VS_AI.name || it.gameMode == GameMode.LOCAL_MULTIPLAYER.name
        }

        var totalWins = 0
        var wonVsHard = false
        var wonVsMaster = false
        var wonOfficialTwoRound = false
        var bestSingleRoundScore = 0
        var bestTurnGain = 0
        var bestWinMargin = 0
        var hasCleanSheet = false
        var currentStreak = 0
        var longestStreak = 0

        // Iterate chronologically for streak accuracy
        for (m in playableMatches.sortedBy { it.completedAtMs }) {
            val trackedColor = m.humanColor ?: PlayerColor.LIGHT.name
            val didWin = m.winnerColor == trackedColor

            if (didWin) {
                totalWins++
                currentStreak++
                if (currentStreak > longestStreak) longestStreak = currentStreak

                if (m.aiDifficulty == AiDifficulty.HARD.name) wonVsHard = true
                if (m.aiDifficulty == AiDifficulty.MASTER.name) wonVsMaster = true
                if (m.matchFormat == MatchFormat.OFFICIAL_TWO_ROUND.name) wonOfficialTwoRound = true
            } else {
                currentStreak = 0
            }

            // Evaluate per-round scores for tracked player
            val r1My = if (trackedColor == PlayerColor.LIGHT.name) m.round1LightScore else m.round1DarkScore
            val r1Opp = if (trackedColor == PlayerColor.LIGHT.name) m.round1DarkScore else m.round1LightScore
            bestSingleRoundScore = maxOf(bestSingleRoundScore, r1My)
            if (r1My > r1Opp) {
                bestWinMargin = maxOf(bestWinMargin, r1My - r1Opp)
                if (r1Opp == 0) hasCleanSheet = true
            }

            if (m.round2LightScore != null && m.round2DarkScore != null) {
                val r2My = if (trackedColor == PlayerColor.LIGHT.name) m.round2LightScore else m.round2DarkScore
                val r2Opp = if (trackedColor == PlayerColor.LIGHT.name) m.round2DarkScore else m.round2LightScore
                bestSingleRoundScore = maxOf(bestSingleRoundScore, r2My)
                if (r2My > r2Opp) {
                    bestWinMargin = maxOf(bestWinMargin, r2My - r2Opp)
                    if (r2Opp == 0) hasCleanSheet = true
                }
            }

            val turns = decodeHistory(m.historyJson)
            for (t in turns) {
                val gain = if (trackedColor == PlayerColor.LIGHT.name) t.newlyScoredLight else t.newlyScoredDark
                if (gain > bestTurnGain) bestTurnGain = gain
            }
        }

        fun build(id: AchievementId, progress: Int): AchievementEntity {
            val prev = existing[id.name]
            val unlocked = (prev?.isUnlocked == true) || progress >= id.target
            val unlockedAt = when {
                prev?.isUnlocked == true -> prev.unlockedAtMs
                unlocked -> nowMs
                else -> null
            }
            return AchievementEntity(
                achievementId = id.name,
                isUnlocked = unlocked,
                progressCurrent = progress.coerceAtMost(id.target),
                progressTarget = id.target,
                unlockedAtMs = unlockedAt
            )
        }

        return listOf(
            build(AchievementId.FIRST_VICTORY, if (totalWins >= 1) 1 else 0),
            build(AchievementId.DANUBE_MASTER, if (wonVsHard) 1 else 0),
            build(AchievementId.ART_OF_RARITY, bestSingleRoundScore),
            build(AchievementId.PERFECT_PROPOSAL, bestTurnGain),
            build(AchievementId.THE_STRATEGIST, if (wonOfficialTwoRound) 1 else 0),
            build(AchievementId.MASTER_OF_CROSSING, if (wonVsMaster) 1 else 0),
            build(AchievementId.NOBLE_TACTICIAN, bestWinMargin),
            build(AchievementId.HUNDRED_VICTORIES, totalWins),
            build(AchievementId.CLEAN_SHEET, if (hasCleanSheet) 1 else 0),
            build(AchievementId.WINNING_STREAK, longestStreak)
        )
    }
}
