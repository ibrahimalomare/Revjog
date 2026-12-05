package hu.revjog.game.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedGameDao {
    @Query("SELECT * FROM saved_game WHERE id = 1 LIMIT 1")
    fun observeSavedGame(): Flow<SavedGameEntity?>

    @Query("SELECT * FROM saved_game WHERE id = 1 LIMIT 1")
    suspend fun getSavedGame(): SavedGameEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedGame(entity: SavedGameEntity)

    @Query("DELETE FROM saved_game")
    suspend fun clearSavedGame()
}

@Dao
interface MatchHistoryDao {
    @Query("SELECT * FROM match_history ORDER BY completedAtMs DESC")
    fun observeAllMatches(): Flow<List<MatchHistoryEntity>>

    @Query("SELECT * FROM match_history ORDER BY completedAtMs DESC")
    suspend fun getAllMatches(): List<MatchHistoryEntity>

    @Query("SELECT * FROM match_history WHERE id = :matchId LIMIT 1")
    suspend fun getMatchById(matchId: Long): MatchHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatch(entity: MatchHistoryEntity): Long

    @Query("DELETE FROM match_history")
    suspend fun clearAllMatches()
}

@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievements")
    fun observeAll(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements")
    suspend fun getAll(): List<AchievementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AchievementEntity>)

    @Query("DELETE FROM achievements")
    suspend fun clearAll()
}
