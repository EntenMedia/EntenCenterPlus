package de.entencenter.core.player

import android.content.Context
import androidx.media3.exoplayer.tracking.DefaultTrackSelector
import androidx.media3.exoplayer.tracking.TrackSelectionOverride
import androidx.media3.exoplayer.tracking.TrackSelectionParameters
import androidx.media3.exoplayer.tracking.TrackSelector

/**
 * Konfiguration für den [DefaultTrackSelector] zur Auswahl von Tonspuren und Untertiteln.
 *
 * Ermöglicht die Festlegung bevorzugter Sprachen, MIME-Typen, maximaler Videoauflösung
 * sowie ob mehrere Spuren desselben Typs gleichzeitig erlaubt sind.
 */
data class TrackSelectorConfig(
    /** Bevorzugte Audiosprache (ISO-639-2/3, z. B. "deu" oder "ger"). Null bedeutet Systemstandard. */
    val preferredAudioLanguage: String? = null,
    /** Bevorzugte Untertitelsprache (ISO-639-2/3). Null bedeutet keine automatische Auswahl. */
    val preferredSubtitleLanguage: String? = null,
    /** Ob Untertitel standardmäßig eingeblendet werden sollen. */
    val subtitlesEnabled: Boolean = false,
    /** Ob mehrere Audiospuren gleichzeitig erlaubt sind. */
    val allowMultipleAudioTracks: Boolean = false,
    /** Ob mehrere Untertitelspuren gleichzeitig erlaubt sind. */
    val allowMultipleTextTracks: Boolean = false,
    /** Maximale erlaubte Video-Breite in Pixeln. */
    val maxVideoWidth: Int = 3840,
    /** Maximale erlaubte Video-Höhe in Pixeln. */
    val maxVideoHeight: Int = 2160,
    /** Bevorzugte Audio-MIME-Typen (z. B. MimeTypes.AUDIO_MPEG). Leer bedeutet keine Einschränkung. */
    val preferredAudioMimeTypes: Set<String> = emptySet(),
    /** Bevorzugte Text-/Untertitel-MIME-Typen (z. B. MimeTypes.APPLICATION_SUBRIP). Leer bedeutet keine Einschränkung. */
    val preferredTextMimeTypes: Set<String> = emptySet(),
    /** Manuelle Track-Auswahl-Überschreibungen. */
    val trackSelectionOverrides: List<TrackSelectionOverride> = emptyList()
) {

    /**
     * Erstellt einen konfigurierten [DefaultTrackSelector] basierend auf dieser Konfiguration.
     */
    fun buildSelector(context: Context): DefaultTrackSelector {
        val builder = DefaultTrackSelector.Builder(context)
            .setAllowMultipleAudioTracks(allowMultipleAudioTracks)
            .setAllowMultipleTextTracks(allowMultipleTextTracks)
            .setMaxVideoSize(maxVideoWidth, maxVideoHeight)

        if (preferredAudioMimeTypes.isNotEmpty()) {
            builder.setPreferredAudioMimeTypes(*preferredAudioMimeTypes.toTypedArray())
        }
        if (preferredTextMimeTypes.isNotEmpty()) {
            builder.setPreferredTextMimeTypes(*preferredTextMimeTypes.toTypedArray())
        }

        val selector = builder.build()
        selector.parameters = selector.parameters.buildUpon()
            .setPreferredAudioLanguage(preferredAudioLanguage)
            .setPreferredTextLanguage(preferredSubtitleLanguage)
            .build()

        trackSelectionOverrides.forEach { selector.setTrackSelectionOverride(it) }
        return selector
    }

    /**
     * Gibt eine Kopie der übergebenen [TrackSelectionParameters] mit den Spracheinstellungen
     * dieser Konfiguration zurück.
     */
    fun applyToParameters(parameters: TrackSelectionParameters): TrackSelectionParameters {
        return parameters.buildUpon()
            .setPreferredAudioLanguage(preferredAudioLanguage)
            .setPreferredTextLanguage(preferredSubtitleLanguage)
            .build()
    }

    companion object {
        /** Standardeinstellung: keine bevorzugte Sprache, Untertitel aus, mehrere Spuren verboten. */
        val default: TrackSelectorConfig
            get() = TrackSelectorConfig()
    }
}
