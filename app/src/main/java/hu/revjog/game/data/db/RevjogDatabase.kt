package hu.revjog.game.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        SavedGameEntity::class,
        MatchHistoryEntity::class,
        AchievementEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RevjogDatabase : RoomDatabase() {
    abstract fun savedGameDao(): SavedGameDao
    abstract fun matchHistoryDao(): MatchHistoryDao
    abstract fun achievementDao(): AchievementDao
}
