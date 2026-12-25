package de.entencenter.core.data.model

import kotlinx.serialization.Serializable

/**
 * Genre-Modell mit eindeutiger ID und Anzeigename.
 *
 * Wird für die Kategorisierung und Filterung von Medieninhalten in der Mediathek verwendet.
 * Die ID kann beispielsweise von TMDB, TVMaze oder einer internen Quelle stammen.
 */
@Serializable
data class Genre(
    /** Eindeutige Kennung des Genres (z. B. TMDB-Genre-ID als String). */
    val id: String,
    /** Anzeigename des Genres, z. B. "Action", "Komödie", "Dokumentation". */
    val name: String
) {

    companion object {
        /** Erstellt ein neues Genre mit der angegebenen [id] und dem [name]. */
        fun create(id: String, name: String): Genre = Genre(id, name)
    }
}
