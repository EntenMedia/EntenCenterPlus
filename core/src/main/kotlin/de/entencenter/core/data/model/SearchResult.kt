package de.entencenter.core.data.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

/**
 * Ein Suchergebnis über alle Mediathek-Rubriken (Filme, Serien, Musik, Bilder, Dokumente, Sonstiges).
 *
 * Die Suche liefert eine flache Liste von [SearchResultItem] sowie eine Zusammenfassung
 * pro Kategorie in [categories]. Alle Felder sind serialisierbar, damit das Ergebnis
 * über NAS und Geräte hinweg synchronisiert werden kann.
 */
@Serializable
data class SearchResult(
    @SerialName("query") val query: String,
    @SerialName("total_count") val totalCount: Int,
    @SerialName("results") val results: List<SearchResultItem>,
    @SerialName("searched_at") val searchedAt: Long = System.currentTimeMillis(),
    @SerialName("categories") val categories: List<SearchCategoryResult> = emptyList()
) {

    /** Gibt true zurück, wenn die Suche keine Treffer lieferte. */
    val isEmpty: Boolean get() = totalCount == 0 || results.isEmpty()

    /** Gibt die Treffer für eine bestimmte Kategorie zurück. */
    fun itemsForCategory(category: MediaCategory): List<SearchResultItem> =
        results.filter { it.category == category }

    fun toJson(): String = Json.encodeToString(this)

    companion object {
        fun fromJson(json: String): SearchResult = Json.decodeFromString(json)
    }
}

/**
 * Ein einzelner Suchtreffer mit Verweis auf das [MediaItem], der Kategorie, in der es
 * gefunden wurde, sowie optionalen Bewertungs- und Treffergrund-Informationen.
 */
@Serializable
data class SearchResultItem(
    @SerialName("media_item") val mediaItem: MediaItem,
    @SerialName("category") val category: MediaCategory,
    @SerialName("score") val score: Float = 1.0f,
    @SerialName("match_reason") val matchReason: String? = null
) {

    /** Der Anzeigetitel des gefundenen Mediums. */
    val title: String get() = mediaItem.displayTitle
}

/**
 * Zusammenfassung der Suchtreffer für eine einzelne Kategorie.
 */
@Serializable
data class SearchCategoryResult(
    @SerialName("category") val category: MediaCategory,
    @SerialName("count") val count: Int,
    @SerialName("items") val items: List<MediaItem> = emptyList()
)
