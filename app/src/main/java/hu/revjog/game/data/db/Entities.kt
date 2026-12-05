package hu.revjog.game.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Versioned persistence entity for the currently active / resumable match.
 * Always stored under id = 1 so "Continue Game" restores the exact board,
 * pending proposal, turn phase, round state, and match configuration.
 */
@Entity(tableName = "saved_game")
data class SavedGameEntity(
    @PrimaryKey val id: Int = 1,
    val schemaVersion: Int = 1,
    val gameMode: String,
    val matchFormat: String,
    val lightPlayerName: String,
    val darkPlayerName: String,
    val humanColor: String?,
    val lightAiDifficulty: String?,
    val darkAiDifficulty: String?,
    val startingProposerRound1: String,
    val roundNumber: Int,
    val completedTurnsInRound: Int,
    val phase: String,
    val proposer: String,
    val allocator: String,
    val boardSerialized: String,
    val pendingProposalFirst: Int?,
    val pendingProposalSecond: Int?,
    val historyJson: String,
    val round1ResultJson: String?,
    val turnTimerSeconds: Int,
    val elapsedDurationMs: Long,
    val updatedAtMs: Long
)

/**
 * Permanent record of a completed Révjog match, including complete move history
 * for step-by-step replay and full statistics calculation.
 */
@Entity(tableName = "match_history")
data class MatchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schemaVersion: Int = 1,
    val gameMode: String,
    val matchFormat: String,
    val lightPlayerName: String,
    val darkPlayerName: String,
    val humanColor: String?,
    val aiDifficulty: String?,
    val startingProposerRound1: String,
    val round1LightScore: Int,
    val round1DarkScore: Int,
    val round2LightScore: Int?,
    val round2DarkScore: Int?,
    val finalLightScore: Int,
    val finalDarkScore: Int,
    val winnerColor: String?, // "LIGHT", "DARK", or null for draw
    val durationMs: Long,
    val finalBoardSerialized: String,
    val historyJson: String,
    val completedAtMs: Long
)

/**
 * Achievement unlock record stored locally in Room.
 */
@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val achievementId: String,
    val isUnlocked: Boolean,
    val progressCurrent: Int,
    val progressTarget: Int,
    val unlockedAtMs: Long?
)
