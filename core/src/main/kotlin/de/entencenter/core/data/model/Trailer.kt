package de.entencenter.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Offizieller Trailer eines Films oder einer Serie, abgerufen über TMDB.
 *
 * Enthält alle Informationen, die zum Anzeigen und Abspielen des Trailers
 * im internen Player benötigt werden.
 */
@Serializable
data class Trailer(
    @SerialName("id") val id: String,
    @SerialName("key") val key: String,
    @SerialName("name") val name: String,
    @SerialName("site") val site: String,
    @SerialName("size") val size: Int? = null,
    @SerialName("type") val type: String? = null,
    @SerialName("official") val official: Boolean = false,
    @SerialName("published_at") val publishedAt: String? = null
) {

    /** Gibt true zurück, wenn der Trailer auf YouTube gehostet wird. */
    val isYouTube: Boolean get() = site.equals("YouTube", ignoreCase = true)

    /** Gibt die direkte YouTube-Wiedergabe-URL zurück, falls verfügbar. */
    val youtubeUrl: String?
        get() = if (isYouTube && key.isNotBlank()) "https://www.youtube.com/watch?v=$key" else null

    /** Gibt die YouTube-Einbettungs-URL zurück, falls verfügbar. */
    val youtubeEmbedUrl: String?
        get() = if (isYouTube && key.isNotBlank()) "https://www.youtube.com/embed/$key" else null

    /** Gibt eine lesbare Beschreibung des Trailers zurück. */
    val displayLabel: String
        get() = buildString {
            append(name)
            if (!type.isNullOrBlank()) {
                append(" ($type)")
            }
            if (size != null) {
                append(" • ${size}p")
            }
        }

    override fun toString(): String = "Trailer(id=$id, name=$name, site=$site, key=$key)"
}
