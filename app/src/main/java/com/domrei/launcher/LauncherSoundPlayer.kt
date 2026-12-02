package com.domrei.launcher

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.staticCompositionLocalOf
import kotlin.concurrent.thread

/**
 * Low-latency sound pool for soft water-bobble click feedback across interactive UI elements.
 * Initializes [SoundPool] and decodes the click sample off the main thread so startup never stutters.
 */
class LauncherSoundPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val lock = Any()

    @Volatile
    private var soundPool: SoundPool? = null

    @Volatile
    private var bobbleSoundId: Int = 0

    @Volatile
    private var isLoaded: Boolean = false

    @Volatile
    private var isReleased: Boolean = false

    init {
        thread(name = "Domrei-SoundPool-Init", isDaemon = true) {
            runCatching {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val pool = SoundPool.Builder()
                    .setMaxStreams(4)
                    .setAudioAttributes(attrs)
                    .build()
                var sampleId = 0
                pool.setOnLoadCompleteListener { _, loadedId, status ->
                    if (status == 0 && loadedId == sampleId && !isReleased) {
                        isLoaded = true
                    }
                }
                sampleId = pool.load(appContext, R.raw.ui_bobble, 1)
                synchronized(lock) {
                    if (isReleased) {
                        runCatching { pool.release() }
                    } else {
                        bobbleSoundId = sampleId
                        soundPool = pool
                    }
                }
            }
        }
    }

    /** Plays the short bobble click pop if loaded and active. */
    fun playBobble() {
        val pool = soundPool ?: return
        val soundId = bobbleSoundId
        if (!isLoaded || isReleased || soundId == 0) return
        runCatching {
            pool.play(soundId, 0.72f, 0.72f, 1, 0, 1.0f)
        }
    }

    /** Releases native SoundPool resources when leaving the launcher root composition. */
    fun release() {
        val toRelease: SoundPool?
        synchronized(lock) {
            if (isReleased) return
            isReleased = true
            isLoaded = false
            toRelease = soundPool
            soundPool = null
            bobbleSoundId = 0
        }
        runCatching {
            toRelease?.release()
        }
    }
}

val LocalLauncherSoundPlayer = staticCompositionLocalOf<LauncherSoundPlayer?> { null }
