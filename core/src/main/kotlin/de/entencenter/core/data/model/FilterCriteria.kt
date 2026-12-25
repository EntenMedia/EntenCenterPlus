package de.entencenter.core.data.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

/**
 * Sortierfelder für die Mediathek.
 */
@Serializable
enum class SortField(
    @SerialName("title") val label: String
) {
    @SerialName("title") TITLE("Titel"),
    @SerialName("release_date") RELEASE_DATE("Erscheinungsdatum"),
    @SerialName("duration") DURATION("Dauer"),
    @SerialName("rating") RATING("Bewertung (TMDB)"),
    @SerialName("my_rating") MY_RATING("Eigene Bewertung"),
    @SerialName("created_at") CREATED_AT("Hinzugefügt am"),
    @SerialName("updated_at") UPDATED_AT("Zuletzt aktualisiert"),
    @SerialName("play_count") PLAY_COUNT("Wiedergabeanzahl");

    override fun toString(): String = label
}

/**
 * Sortierrichtung.
 */
@Serializable
enum class SortOrder(
    @SerialName("asc") val label: String
) {
    @SerialName("asc") ASCENDING("Aufsteigend"),
    @SerialName("desc") DESCENDING("Absteigend");

    override fun toString(): String = label
}

/**
 * Filter- und Sortierkriterien für die Mediathek.
 *
 * Wird verwendet, um Medienlisten in der UI zu filtern, zu sortieren und zu paginieren.
 * Alle Felder haben sinnvolle Standardwerte, sodass ein leeres [FilterCriteria] alle
 * sichtbaren Medien zurückgibt.
 */
@Serializable
data class FilterCriteria(
    /** Freitextsuche über Titel, Originaltitel, Übersicht und Künstler. */
    @SerialName("query") val query: String = "",

    /** Medienkategorie (Filme, Serien, Musik, Bilder, Dokumente, Sonstiges). */
    @SerialName("category") val category: MediaCategory? = null,

    /** Spezifischer Medientyp (z. B. nur Filme oder nur Alben). */
    @SerialName("media_type") val mediaType: MediaType? = null,

    /** Genre-Namen, nach denen gefiltert wird (ODER-Verknüpfung). */
    @SerialName("genres") val genres: List<String> = emptyList(),

    /** Anfangsbuchstabe des Titels (A-Z, 0-9 oder andere). */
    @SerialName("letter") val letter: Char? = null,

    /** Maximale FSK-Altersfreigabe. Nur Inhalte mit gleich oder niedrigerer Freigabe werden angezeigt. */
    @SerialName("fsk_rating") val fskRating: FskRating? = null,

    /** Gesehene Inhalte einbeziehen. */
    @SerialName("include_seen") val includeSeen: Boolean = true,

    /** Ungesehene Inhalte einbeziehen. */
    @SerialName("include_unseen") val includeUnseen: Boolean = true,

    /** Nur Favoriten anzeigen. */
    @SerialName("favorites_only") val favoritesOnly: Boolean = false,

    /** Nur Watchlist-Einträge anzeigen. */
    @SerialName("watchlist_only") val watchlistOnly: Boolean = false,

    /** Ausgeblendete Titel ausschließen. */
    @SerialName("exclude_hidden") val excludeHidden: Boolean = true,

    /** Nur ausgeblendete Titel anzeigen (überschreibt [excludeHidden]). */
    @SerialName("hidden_only") val hiddenOnly: Boolean = false,

    /** Feld, nach dem sortiert wird. */
    @SerialName("sort_by") val sortBy: SortField = SortField.TITLE,

    /** Sortierrichtung. */
    @SerialName("sort_order") val sortOrder: SortOrder = SortOrder.ASCENDING,

    /** Nullbasierte Seite für Pagination. */
    @SerialName("page") val page: Int = 0,

    /** Anzahl der Ergebnisse pro Seite. */
    @SerialName("page_size") val pageSize: Int = 50
) {

    /** Gibt true zurück, wenn kein aktiver Filter gesetzt ist. */
    fun isEmpty(): Boolean =
        query.isBlank() &&
        category == null &&
        mediaType == null &&
        genres.isEmpty() &&
        letter == null &&
        fskRating == null &&
        includeSeen &&
        includeUnseen &&
        !favoritesOnly &&
        !watchlistOnly &&
        excludeHidden &&
        !hiddenOnly &&
        sortBy == SortField.TITLE &&
        sortOrder == SortOrder.ASCENDING &&
        page == 0 &&
        pageSize == 50

    /** Gibt die Offset-Position für die Datenbankabfrage zurück. */
    fun offset(): Int = page * pageSize

    companion object {
        /** Leere Kriterien ohne Einschränkungen. */
        fun empty(): FilterCriteria = FilterCriteria()

        /** Standardkriterien für die erste Seite. */
        fun default(): FilterCriteria = FilterCriteria()
    }
}
