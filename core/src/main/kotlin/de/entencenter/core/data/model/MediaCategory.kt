package de.entencenter.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Medienkategorien für die Mediathek.
 *
 * Jede Kategorie repräsentiert eine Rubrik in der Oberfläche (Filme, Serien, Musik,
 * Bilder, Dokumente, Sonstiges). Die Werte sind abwärtskompatibel zu EntenCenter2
 * und dürfen nur durch Hinzufügen neuer Einträge am Ende erweitert werden.
 */
@Serializable
enum class MediaCategory(
    val key: String,
    val displayName: String,
    val sortOrder: Int
) {

    @SerialName("movies")
    MOVIES("movies", "Filme", 1),

    @SerialName("series")
    SERIES("series", "Serien", 2),

    @SerialName("music")
    MUSIC("music", "Musik", 3),

    @SerialName("images")
    IMAGES("images", "Bilder", 4),

    @SerialName("documents")
    DOCUMENTS("documents", "Dokumente", 5),

    @SerialName("other")
    OTHER("other", "Sonstiges", 6);

    companion object {

        /**
         * Gibt alle Kategorien sortiert nach [sortOrder] zurück.
         */
        fun allSorted(): List<MediaCategory> = values().sortedBy { it.sortOrder }

        /**
         * Ermittelt die Kategorie zu einem [key] oder null, falls unbekannt.
         */
        fun fromKey(key: String): MediaCategory? =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
    }
}
