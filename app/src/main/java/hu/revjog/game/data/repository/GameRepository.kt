package hu.revjog.game.data.repository

import hu.revjog.game.data.db.AchievementDao
import hu.revjog.game.data.db.AchievementEntity
import hu.revjog.game.data.db.MatchHistoryDao
import hu.revjog.game.data.db.MatchHistoryEntity
import hu.revjog.game.data.db.SavedGameDao
import hu.revjog.game.data.db.SavedGameEntity
import hu.revjog.game.engine.board.Board
import hu.revjog.game.engine.model.AiDifficulty
import hu.revjog.game.engine.model.GameMode
import hu.revjog.game.engine.model.MatchFormat
import hu.revjog.game.engine.model.PlayerColor
import hu.revjog.game.engine.model.Position
import hu.revjog.game.engine.model.Proposal
import hu.revjog.game.engine.model.RoundResult
import hu.revjog.game.engine.model.TurnPhase
import hu.revjog.game.engine.model.TurnRecord
import hu.revjog.game.engine.rules.MatchState
import hu.revjog.game.engine.rules.ScoringEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

data class ActiveMatchConfig(
    val gameMode: GameMode = GameMode.VS_AI,
    val matchFormat: MatchFormat = MatchFormat.SINGLE_ROUND,
    val lightPlayerName: String = "",
    val darkPlayerName: String = "",
    val humanColor: PlayerColor? = PlayerColor.LIGHT,
    val lightAiDifficulty: AiDifficulty? = null,
    val darkAiDifficulty: AiDifficulty? = AiDifficulty.MEDIUM,
    val startingProposerRound1: PlayerColor = PlayerColor.LIGHT,
    val turnTimerSeconds: Int = 0
)

data class RestoredGame(
    val config: ActiveMatchConfig,
    val state: MatchState,
    val elapsedDurationMs: Long
)

@Singleton
class GameRepository @Inject constructor(
    private val savedGameDao: SavedGameDao,
    private val matchHistoryDao: MatchHistoryDao,
    private val achievementDao: AchievementDao
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun observeHasSavedGame(): Flow<SavedGameEntity?> = savedGameDao.observeSavedGame()

    fun observeMatchHistory(): Flow<List<MatchHistoryEntity>> = matchHistoryDao.observeAllMatches()

    fun observeAchievements(): Flow<List<AchievementEntity>> = achievementDao.observeAll()

    suspend fun saveActiveGame(
        config: ActiveMatchConfig,
        state: MatchState,
        elapsedDurationMs: Long
    ) {
        if (state.isMatchFinished) {
            savedGameDao.clearSavedGame()
            return
        }
        val entity = SavedGameEntity(
            id = 1,
            schemaVersion = 1,
            gameMode = config.gameMode.name,
            matchFormat = config.matchFormat.name,
            lightPlayerName = config.lightPlayerName,
            darkPlayerName = config.darkPlayerName,
            humanColor = config.humanColor?.name,
            lightAiDifficulty = config.lightAiDifficulty?.name,
            darkAiDifficulty = config.darkAiDifficulty?.name,
            startingProposerRound1 = config.startingProposerRound1.name,
            roundNumber = state.roundNumber,
            completedTurnsInRound = state.completedTurnsInRound,
            phase = state.phase.name,
            proposer = state.proposer.name,
            allocator = state.allocator.name,
            boardSerialized = state.board.serialize(),
            pendingProposalFirst = state.pendingProposal?.first?.index,
            pendingProposalSecond = state.pendingProposal?.second?.index,
            historyJson = json.encodeToString(state.history),
            round1ResultJson = state.round1Result?.let { json.encodeToString(it) },
            turnTimerSeconds = config.turnTimerSeconds,
            elapsedDurationMs = elapsedDurationMs,
            updatedAtMs = System.currentTimeMillis()
        )
        savedGameDao.upsertSavedGame(entity)
    }

    suspend fun restoreSavedGame(): RestoredGame? {
        val entity = savedGameDao.getSavedGame() ?: return null
        return runCatching {
            val board = Board.deserialize(entity.boardSerialized)
            val pending = if (entity.pendingProposalFirst != null && entity.pendingProposalSecond != null) {
                Proposal(
                    Position.fromIndex(entity.pendingProposalFirst),
                    Position.fromIndex(entity.pendingProposalSecond)
                )
            } else null
            val history: List<TurnRecord> = json.decodeFromString(entity.historyJson)
            val round1Result: RoundResult? = entity.round1ResultJson?.let { json.decodeFromString(it) }
            val matchFormat = MatchFormat.valueOf(entity.matchFormat)
            val isRoundFinished = entity.completedTurnsInRound >= Position.TOTAL_TURNS_PER_ROUND

            val config = ActiveMatchConfig(
                gameMode = GameMode.valueOf(entity.gameMode),
                matchFormat = matchFormat,
                lightPlayerName = entity.lightPlayerName,
                darkPlayerName = entity.darkPlayerName,
                humanColor = entity.humanColor?.let { PlayerColor.valueOf(it) },
                lightAiDifficulty = entity.lightAiDifficulty?.let { AiDifficulty.valueOf(it) },
                darkAiDifficulty = entity.darkAiDifficulty?.let { AiDifficulty.valueOf(it) },
                startingProposerRound1 = PlayerColor.valueOf(entity.startingProposerRound1),
                turnTimerSeconds = entity.turnTimerSeconds
            )
            val state = MatchState(
                board = board,
                phase = TurnPhase.valueOf(entity.phase),
                proposer = PlayerColor.valueOf(entity.proposer),
                allocator = PlayerColor.valueOf(entity.allocator),
                pendingProposal = pending,
                completedTurnsInRound = entity.completedTurnsInRound,
                roundNumber = entity.roundNumber,
                matchFormat = matchFormat,
                startingProposerRound1 = config.startingProposerRound1,
                scoreSummary = ScoringEngine.evaluate(board),
                history = history,
                round1Result = round1Result,
                round2Result = null,
                isRoundFinished = isRoundFinished,
                isMatchFinished = false
            )
            RestoredGame(config, state, entity.elapsedDurationMs)
        }.getOrNull()
    }

    suspend fun clearSavedGame() = savedGameDao.clearSavedGame()

    suspend fun recordCompletedMatch(
        config: ActiveMatchConfig,
        state: MatchState,
        durationMs: Long
    ): Long {
        val aiDiff = when (config.gameMode) {
            GameMode.VS_AI -> if (config.humanColor == PlayerColor.LIGHT) config.darkAiDifficulty else config.lightAiDifficulty
            else -> null
        }
        val r1Light = state.round1Result?.lightScore ?: state.scoreSummary.lightScore
        val r1Dark = state.round1Result?.darkScore ?: state.scoreSummary.darkScore
        val r2Light = state.round2Result?.lightScore
        val r2Dark = state.round2Result?.darkScore

        val entity = MatchHistoryEntity(
            schemaVersion = 1,
            gameMode = config.gameMode.name,
            matchFormat = config.matchFormat.name,
            lightPlayerName = config.lightPlayerName,
            darkPlayerName = config.darkPlayerName,
            humanColor = config.humanColor?.name,
            aiDifficulty = aiDiff?.name,
            startingProposerRound1 = config.startingProposerRound1.name,
            round1LightScore = r1Light,
            round1DarkScore = r1Dark,
            round2LightScore = r2Light,
            round2DarkScore = r2Dark,
            finalLightScore = state.combinedLightScore,
            finalDarkScore = state.combinedDarkScore,
            winnerColor = state.matchWinner?.name,
            durationMs = durationMs,
            finalBoardSerialized = state.board.serialize(),
            historyJson = json.encodeToString(state.history),
            completedAtMs = System.currentTimeMillis()
        )
        savedGameDao.clearSavedGame()
        return matchHistoryDao.insertMatch(entity)
    }

    suspend fun getMatchById(id: Long): MatchHistoryEntity? = matchHistoryDao.getMatchById(id)

    suspend fun getAllMatches(): List<MatchHistoryEntity> = matchHistoryDao.getAllMatches()

    fun decodeHistory(historyJson: String): List<TurnRecord> =
        runCatching { json.decodeFromString<List<TurnRecord>>(historyJson) }.getOrDefault(emptyList())

    suspend fun getAllAchievements(): List<AchievementEntity> = achievementDao.getAll()

    suspend fun saveAchievements(entities: List<AchievementEntity>) = achievementDao.upsertAll(entities)

    suspend fun resetAllStatistics() {
        matchHistoryDao.clearAllMatches()
        achievementDao.clearAll()
    }
}
