package hu.revjog.game.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import hu.revjog.game.audio.SoundManager
import hu.revjog.game.data.db.AchievementDao
import hu.revjog.game.data.db.MatchHistoryDao
import hu.revjog.game.data.db.RevjogDatabase
import hu.revjog.game.data.db.SavedGameDao
import hu.revjog.game.data.preferences.SettingsRepository
import hu.revjog.game.engine.ai.AiEngine
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): RevjogDatabase =
        Room.databaseBuilder(context, RevjogDatabase::class.java, "revjog_db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideSavedGameDao(db: RevjogDatabase): SavedGameDao = db.savedGameDao()

    @Provides
    fun provideMatchHistoryDao(db: RevjogDatabase): MatchHistoryDao = db.matchHistoryDao()

    @Provides
    fun provideAchievementDao(db: RevjogDatabase): AchievementDao = db.achievementDao()

    @Provides
    @Singleton
    fun provideSettingsRepository(@ApplicationContext context: Context): SettingsRepository =
        SettingsRepository(context)

    @Provides
    @Singleton
    fun provideSoundManager(@ApplicationContext context: Context): SoundManager =
        SoundManager(context)

    @Provides
    @Singleton
    fun provideAiEngine(): AiEngine = AiEngine()
}
