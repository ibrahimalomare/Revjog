package hu.revjog.game.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.revjogDataStore: DataStore<Preferences> by preferencesDataStore(name = "revjog_settings")

enum class AppLanguage(val tag: String) {
    SYSTEM("system"),
    HUNGARIAN("hu"),
    ENGLISH("en");

    companion object {
        fun fromTag(tag: String?): AppLanguage = entries.find { it.tag == tag } ?: SYSTEM
    }
}

enum class BoardThemeId {
    PEASANT,
    MERCHANT,
    NOBLE;

    companion object {
        fun fromName(name: String?): BoardThemeId =
            entries.find { it.name == name } ?: NOBLE
    }
}

enum class AnimationSpeed(val multiplier: Float) {
    SLOW(1.5f),
    NORMAL(1.0f),
    FAST(0.5f);

    companion object {
        fun fromName(name: String?): AnimationSpeed =
            entries.find { it.name == name } ?: NORMAL
    }
}

data class UserSettings(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val soundEffectsEnabled: Boolean = true,
    val musicEnabled: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    val boardTheme: BoardThemeId = BoardThemeId.NOBLE,
    val showScoringOverlay: Boolean = true,
    val highContrastMode: Boolean = false,
    val colorIndependentSymbols: Boolean = true
)

@Singleton
class SettingsRepository @Inject constructor(
    private val context: Context
) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val SOUND_EFFECTS = booleanPreferencesKey("sound_effects")
        val MUSIC = booleanPreferencesKey("music")
        val VIBRATION = booleanPreferencesKey("vibration")
        val ANIMATION_SPEED = stringPreferencesKey("animation_speed")
        val BOARD_THEME = stringPreferencesKey("board_theme")
        val SCORING_OVERLAY = booleanPreferencesKey("scoring_overlay")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val COLOR_SYMBOLS = booleanPreferencesKey("color_symbols")
    }

    val settingsFlow: Flow<UserSettings> = context.revjogDataStore.data.map { prefs ->
        UserSettings(
            language = AppLanguage.fromTag(prefs[Keys.LANGUAGE]),
            soundEffectsEnabled = prefs[Keys.SOUND_EFFECTS] ?: true,
            musicEnabled = prefs[Keys.MUSIC] ?: false,
            vibrationEnabled = prefs[Keys.VIBRATION] ?: true,
            animationSpeed = AnimationSpeed.fromName(prefs[Keys.ANIMATION_SPEED]),
            boardTheme = BoardThemeId.fromName(prefs[Keys.BOARD_THEME]),
            showScoringOverlay = prefs[Keys.SCORING_OVERLAY] ?: true,
            highContrastMode = prefs[Keys.HIGH_CONTRAST] ?: false,
            colorIndependentSymbols = prefs[Keys.COLOR_SYMBOLS] ?: true
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.revjogDataStore.edit { it[Keys.LANGUAGE] = language.tag }
    }

    suspend fun setSoundEffects(enabled: Boolean) {
        context.revjogDataStore.edit { it[Keys.SOUND_EFFECTS] = enabled }
    }

    suspend fun setMusic(enabled: Boolean) {
        context.revjogDataStore.edit { it[Keys.MUSIC] = enabled }
    }

    suspend fun setVibration(enabled: Boolean) {
        context.revjogDataStore.edit { it[Keys.VIBRATION] = enabled }
    }

    suspend fun setAnimationSpeed(speed: AnimationSpeed) {
        context.revjogDataStore.edit { it[Keys.ANIMATION_SPEED] = speed.name }
    }

    suspend fun setBoardTheme(theme: BoardThemeId) {
        context.revjogDataStore.edit { it[Keys.BOARD_THEME] = theme.name }
    }

    suspend fun setScoringOverlay(enabled: Boolean) {
        context.revjogDataStore.edit { it[Keys.SCORING_OVERLAY] = enabled }
    }

    suspend fun setHighContrast(enabled: Boolean) {
        context.revjogDataStore.edit { it[Keys.HIGH_CONTRAST] = enabled }
    }

    suspend fun setColorIndependentSymbols(enabled: Boolean) {
        context.revjogDataStore.edit { it[Keys.COLOR_SYMBOLS] = enabled }
    }
}
