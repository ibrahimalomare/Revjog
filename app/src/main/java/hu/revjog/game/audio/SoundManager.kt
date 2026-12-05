package hu.revjog.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import hu.revjog.game.R
import hu.revjog.game.data.preferences.UserSettings
import javax.inject.Inject
import javax.inject.Singleton

enum class SoundEffect {
    SELECT,
    PROPOSE,
    PLACE_DISC,
    SCORE_SQUARE,
    WIN,
    LOSE,
    DRAW
}

@Singleton
class SoundManager @Inject constructor(
    private val context: Context
) {
    private val soundPool: SoundPool
    private val soundIds = mutableMapOf<SoundEffect, Int>()
    private var musicPlayer: MediaPlayer? = null
    private var settings: UserSettings = UserSettings()

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()

        soundIds[SoundEffect.SELECT] = soundPool.load(context, R.raw.sfx_select, 1)
        soundIds[SoundEffect.PROPOSE] = soundPool.load(context, R.raw.sfx_propose, 1)
        soundIds[SoundEffect.PLACE_DISC] = soundPool.load(context, R.raw.sfx_place, 1)
        soundIds[SoundEffect.SCORE_SQUARE] = soundPool.load(context, R.raw.sfx_score, 1)
        soundIds[SoundEffect.WIN] = soundPool.load(context, R.raw.sfx_win, 1)
        soundIds[SoundEffect.LOSE] = soundPool.load(context, R.raw.sfx_lose, 1)
        soundIds[SoundEffect.DRAW] = soundPool.load(context, R.raw.sfx_draw, 1)
    }

    fun updateSettings(newSettings: UserSettings) {
        val musicChanged = newSettings.musicEnabled != settings.musicEnabled
        settings = newSettings
        if (musicChanged) {
            if (newSettings.musicEnabled) startMusic() else stopMusic()
        }
    }

    fun play(effect: SoundEffect) {
        if (settings.soundEffectsEnabled) {
            soundIds[effect]?.let { id ->
                soundPool.play(id, 0.85f, 0.85f, 1, 0, 1.0f)
            }
        }
        if (settings.vibrationEnabled) {
            val ms = when (effect) {
                SoundEffect.SELECT -> 12L
                SoundEffect.PROPOSE -> 22L
                SoundEffect.PLACE_DISC -> 28L
                SoundEffect.SCORE_SQUARE -> 40L
                SoundEffect.WIN, SoundEffect.LOSE, SoundEffect.DRAW -> 60L
            }
            vibrate(ms)
        }
    }

    fun startMusic() {
        if (!settings.musicEnabled) return
        if (musicPlayer == null) {
            musicPlayer = MediaPlayer.create(context, R.raw.music_danube_1526)?.apply {
                isLooping = true
                setVolume(0.32f, 0.32f)
            }
        }
        runCatching {
            if (musicPlayer?.isPlaying == false) {
                musicPlayer?.start()
            }
        }
    }

    fun pauseMusic() {
        runCatching {
            if (musicPlayer?.isPlaying == true) {
                musicPlayer?.pause()
            }
        }
    }

    fun stopMusic() {
        runCatching {
            musicPlayer?.stop()
            musicPlayer?.release()
        }
        musicPlayer = null
    }

    private fun vibrate(durationMs: Long) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(
                VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        }
    }
}
