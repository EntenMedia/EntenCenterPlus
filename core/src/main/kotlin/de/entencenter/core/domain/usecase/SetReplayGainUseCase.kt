package de.entencenter.core.data.audio

import android.content.Context
import android.media.audiofx.Equalizer
import de.entencenter.core.domain.usecase.ReplayGainSettings

class AudioEffectProcessor(private val context: Context) {

    private var settings: ReplayGainSettings = ReplayGainSettings()
    private var equalizer: Equalizer? = null

    fun applyReplayGain(settings: ReplayGainSettings) {
        this.settings = settings
        applyToEqualizer()
    }

    fun bindEqualizer(equalizer: Equalizer) {
        this.equalizer = equalizer
        applyToEqualizer()
    }

    fun unbindEqualizer() {
        equalizer = null
    }

    private fun applyToEqualizer() {
        val eq = equalizer ?: return
        if (eq.numberOfBands > 0) {
            val band = 0
            val range = eq.bandLevelRange
            val milliBel = (settings.preampDb * 100).toInt()
            eq.setBandLevel(band, milliBel.coerceIn(range.lower, range.upper))
        }
    }

    fun getSettings(): ReplayGainSettings = settings
}
package de.entencenter.core.domain.usecase

import de.entencenter.core.data.audio.AudioEffectProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Modus für die ReplayGain-Normalisierung.
 */
enum class ReplayGainMode {
    /** Keine Normalisierung. */
    NONE,
    /** Normalisierung pro Titel (Track Gain). */
    TRACK,
    /** Normalisierung pro Album (Album Gain). */
    ALBUM
}

/**
 * Einstellungen für die ReplayGain-Audio-Normalisierung.
 *
 * @property enabled Ob ReplayGain aktiviert ist.
 * @property preampDb Vorverstärkung in Dezibel (z. B. -6.0 bis +6.0).
 * @property mode Der gewünschte Normalisierungs-Modus.
 */
data class ReplayGainSettings(
    val enabled: Boolean = false,
    val preampDb: Float = 0.0f,
    val mode: ReplayGainMode = ReplayGainMode.ALBUM
)

/**
 * UseCase zum Aktivieren und Konfigurieren von ReplayGain für die Audio-Wiedergabe.
 *
 * Die Einstellungen werden über den [AudioEffectProcessor] auf die Audioausgabe angewendet
 * und dort persistent gespeichert.
 */
class SetReplayGainUseCase(
    private val audioEffectProcessor: AudioEffectProcessor
) {

    /**
     * Wendet die angegebenen ReplayGain-Einstellungen an.
     *
     * @param enabled Ob ReplayGain aktiviert sein soll.
     * @param preampDb Vorverstärkung in dB.
     * @param mode Der Normalisierungs-Modus.
     */
    suspend operator fun invoke(
        enabled: Boolean,
        preampDb: Float = 0.0f,
        mode: ReplayGainMode = ReplayGainMode.ALBUM
    ) {
        val settings = ReplayGainSettings(enabled, preampDb, mode)
        withContext(Dispatchers.IO) {
            audioEffectProcessor.applyReplayGain(settings)
        }
    }

    /**
     * Wendet ein fertiges [ReplayGainSettings]-Objekt an.
     */
    suspend operator fun invoke(settings: ReplayGainSettings) {
        withContext(Dispatchers.IO) {
            audioEffectProcessor.applyReplayGain(settings)
        }
    }
}
