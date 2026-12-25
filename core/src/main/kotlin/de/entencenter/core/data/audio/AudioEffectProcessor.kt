package de.entencenter.core.data.audio

import android.content.Context
import android.media.AudioManager
import android.media.audiofx.Equalizer
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Log
import androidx.media3.exoplayer.ExoPlayer
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.cos
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

data class AudioEffectSettings(
    val enabled: Boolean,
    val bandLevels: List<Float>
)

data class ReplayGainSettings(
    val trackGainDb: Float,
    val albumGainDb: Float,
    val peak: Float,
    val useAlbumGain: Boolean
)

class AudioEffectProcessor private constructor(
    private val context: Context,
    private val audioManager: AudioManager
) {

    private companion object {
        const val TAG = "AudioEffectProcessor"
        const val CROSSFADE_STEP_MS = 50L
    }

    private val equalizerThread = HandlerThread("AudioEffectProcessor-Equalizer", android.os.Process.THREAD_PRIORITY_AUDIO).apply {
        start()
    }
    private val equalizerHandler = Handler(equalizerThread.looper)
    private val crossfadeThread = HandlerThread("AudioEffectProcessor-Crossfade", android.os.Process.THREAD_PRIORITY_AUDIO).apply {
        start()
    }
    private val crossfadeHandler = Handler(crossfadeThread.looper)
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var equalizer: Equalizer? = null
    private var currentAudioSessionId: Int = 0

    private var crossfadeFrom: ExoPlayer? = null
    private var crossfadeTo: ExoPlayer? = null
    private var crossfadeStartTime: Long = 0L
    private var crossfadeDurationMs: Long = 0L
    @Volatile
    private var crossfadeRunning = false
    private var crossfadeStopRequested = false
    private var released = false

    private val volumeChangeListeners = CopyOnWriteArrayList<(Float) -> Unit>()

    companion object {
        fun create(context: Context): AudioEffectProcessor {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            return AudioEffectProcessor(context.applicationContext, audioManager)
        }
    }

    fun addVolumeChangeListener(listener: (Float) -> Unit) {
        volumeChangeListeners.add(listener)
    }

    fun removeVolumeChangeListener(listener: (Float) -> Unit) {
        volumeChangeListeners.remove(listener)
    }

    private fun notifyVolumeChange(volume: Float) {
        mainHandler.post {
            for (listener in volumeChangeListeners) {
                try {
                    listener(volume)
                } catch (e: Exception) {
                    Log.w(TAG, "Volume change listener failed", e)
                }
            }
        }
    }

    /**
     * Wendet die 7-Band-Equalizer-Einstellungen auf die angegebene Audio-Session an.
     * Falls die Session-ID wechselt, wird der bestehende Equalizer freigegeben und neu erstellt.
     */
    fun applyEqualizerSettings(settings: AudioEffectSettings, audioSessionId: Int) {
        equalizerHandler.post {
            if (released) return@post

            if (currentAudioSessionId != audioSessionId) {
                releaseEqualizerInternal()
                currentAudioSessionId = audioSessionId
            } else {
                releaseEqualizerInternal()
            }

            if (audioSessionId <= 0) {
                return@post
            }

            try {
                val eq = Equalizer(0, audioSessionId).apply {
                    setEnabled(if (settings.enabled) 1 else 0)
                }

                if (settings.enabled) {
                    val availableBands = eq.numberOfBands
                    val bandRange = eq.bandLevelRange
                    val minGain = bandRange[0].toInt()
                    val maxGain = bandRange[1].toInt()
                    val bandsToApply = settings.bandLevels.take(availableBands)
                    for ((index, gainDb) in bandsToApply.withIndex()) {
                        val millibel = (gainDb * 100).toShort()
                        val clampedGain = millibel.coerceIn(minGain.toShort(), maxGain.toShort())
                        eq.setBandLevel(index.toShort(), clampedGain)
                    }
                }

                equalizer = eq
            } catch (e: Exception) {
                Log.w(TAG, "Failed to apply equalizer settings", e)
                equalizer = null
            }
        }
    }

    /**
     * Wendet Equalizer-Einstellungen auf die zuletzt verwendete Audio-Session an.
     */
    fun applyEqualizer(settings: AudioEffectSettings) {
        equalizerHandler.post {
            if (released) return@post
            if (currentAudioSessionId <= 0) return@post
            applyEqualizerSettings(settings, currentAudioSessionId)
        }
    }

    fun disableEqualizer() {
        equalizerHandler.post {
            if (!released) {
                equalizer?.let { eq -> eq.setEnabled(0) }
                equalizer = null
                currentAudioSessionId = 0
            }
        }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        equalizerHandler.post {
            if (!released) {
                equalizer?.setEnabled(if (enabled) 1 else 0)
            }
        }
    }

    fun getEqualizer(): Equalizer? {
        return equalizer
    }

    /**
     * Berechnet den linearen Lautstärkefaktor für ReplayGain.
     * trackGainDb / albumGainDb in dB relativ zur 89 dB-Referenzlautstärke.
     */
    fun calculateReplayGainFactor(
        trackGainDb: Float,
        albumGainDb: Float,
        peak: Float,
        useAlbumGain: Boolean
    ): Float {
        val gainDb = if (useAlbumGain) albumGainDb else trackGainDb
        var factor = (10.0.pow(gainDb / 20.0)).toFloat()
        if (peak > 0f) {
            val maxSafeFactor = 1.0f / peak
            factor = factor.coerceAtMost(maxSafeFactor)
        }
        return factor.coerceIn(0.0f, 4.0f)
    }

    /**
     * Wendet ReplayGain auf den angegebenen Player an, indem die Lautstärke angepasst wird.
     */
    fun applyReplayGain(
        player: ExoPlayer,
        trackGainDb: Float,
        albumGainDb: Float,
        peak: Float,
        useAlbumGain: Boolean
    ) {
        val factor = calculateReplayGainFactor(trackGainDb, albumGainDb, peak, useAlbumGain)
        player.setVolume(factor)
        notifyVolumeChange(factor)
    }

    /**
     * Wendet ReplayGain basierend auf [settings] auf den angegebenen Player an.
     */
    fun applyReplayGain(player: ExoPlayer, settings: ReplayGainSettings) {
        val factor = calculateReplayGainFactor(settings.trackGainDb, settings.albumGainDb, settings.peak, settings.useAlbumGain)
        player.setVolume(factor)
        notifyVolumeChange(factor)
    }

    /**
     * Startet einen Crossfade von [fromPlayer] zu [toPlayer] über [durationMs] Millisekunden.
     * Dabei wird die Lautstärke von [fromPlayer] auf 0 und die von [toPlayer] auf 1 gefahren
     * (Equal-Power-Kurve).
     */
    fun startCrossfade(fromPlayer: ExoPlayer, toPlayer: ExoPlayer, durationMs: Long) {
        crossfadeHandler.post {
            if (released) return@post

            stopCrossfadeInternal()
            crossfadeFrom = fromPlayer
            crossfadeTo = toPlayer
            crossfadeStartTime = System.currentTimeMillis()
            crossfadeDurationMs = durationMs.coerceAtLeast(1)
            crossfadeRunning = true
            crossfadeStopRequested = false

            fromPlayer.setVolume(1.0f)
            toPlayer.setVolume(0.0f)

            runCrossfadeStep()
        }
    }

    /**
     * Aktiviert oder deaktiviert den Crossfade-Modus.
     */
    fun setCrossfade(enabled: Boolean, durationMs: Long) {
        crossfadeHandler.post {
            if (!enabled) {
                stopCrossfadeInternal()
            } else {
                crossfadeDurationMs = durationMs.coerceAtLeast(1)
            }
        }
    }

    private fun runCrossfadeStep() {
        if (released || !crossfadeRunning || crossfadeStopRequested) {
            finishCrossfadeInternal()
            return
        }

        val now = System.currentTimeMillis()
        val elapsed = now - crossfadeStartTime
        val progress = if (crossfadeDurationMs <= 0) 1f else (elapsed / crossfadeDurationMs.toFloat()).coerceIn(0f, 1f)

        val angle = progress * (PI / 2)
        val fromVolume = cos(angle).toFloat()
        val toVolume = sin(angle).toFloat()

        crossfadeFrom?.setVolume(fromVolume)
        crossfadeTo?.setVolume(toVolume)
        notifyVolumeChange(toVolume)

        if (progress >= 1f) {
            finishCrossfadeInternal()
        } else {
            crossfadeHandler.postDelayed({ runCrossfadeStep() }, CROSSFADE_STEP_MS)
        }
    }

    fun stopCrossfade() {
        crossfadeHandler.post {
            crossfadeStopRequested = true
        }
    }

    private fun stopCrossfadeInternal() {
        crossfadeRunning = false
        crossfadeStopRequested = true
        crossfadeHandler.removeCallbacksAndMessages(null)
    }

    private fun finishCrossfadeInternal() {
        crossfadeRunning = false
        crossfadeStopRequested = false
        crossfadeFrom?.setVolume(0.0f)
        crossfadeTo?.setVolume(1.0f)
        notifyVolumeChange(1.0f)
        crossfadeFrom = null
        crossfadeTo = null
    }

    fun isCrossfadeRunning(): Boolean {
        return crossfadeRunning
    }

    /**
     * Gibt alle Ressourcen (Equalizer, Crossfade-Threads) frei.
     * Muss aufgerufen werden, wenn der Prozessor nicht mehr benötigt wird.
     */
    fun release() {
        if (released) return
        released = true

        stopCrossfade()

        equalizerHandler.post {
            releaseEqualizerInternal()
        }

        try {
            equalizerThread.quitSafely()
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Equalizer thread already quit", e)
        }

        try {
            crossfadeThread.quitSafely()
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Crossfade thread already quit", e)
        }

        volumeChangeListeners.clear()
    }

    private fun releaseEqualizerInternal() {
        equalizer?.let { eq ->
            try {
                eq.release()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to release equalizer", e)
            }
        }
        equalizer = null
        currentAudioSessionId = 0
    }
}
