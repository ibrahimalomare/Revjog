package hu.revjog.game

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import hu.revjog.game.audio.SoundManager
import hu.revjog.game.data.preferences.SettingsRepository
import hu.revjog.game.data.preferences.UserSettings
import hu.revjog.game.ui.navigation.RevjogNavHost
import hu.revjog.game.ui.theme.RevjogTheme
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var soundManager: SoundManager

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        setContent {
            val settings by settingsRepository.settingsFlow.collectAsStateWithLifecycle(
                initialValue = UserSettings()
            )
            RevjogTheme(highContrast = settings.highContrastMode) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    RevjogNavHost()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        soundManager.startMusic()
    }

    override fun onPause() {
        super.onPause()
        soundManager.pauseMusic()
    }
}
