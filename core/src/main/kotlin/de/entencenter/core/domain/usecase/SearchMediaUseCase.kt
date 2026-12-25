package de.entencenter.core.domain.usecase

import de.entencenter.core.data.model.FilterCriteria
import de.entencenter.core.data.model.MediaCategory
import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.model.SearchResult
import de.entencenter.core.data.repository.MediaLibraryRepository
import javax.inject.Inject

/**
 * UseCase für die Suche in der Mediathek über alle Rubriken hinweg.
 *
 * Die Suche wird an das [MediaLibraryRepository] delegiert. Zusätzlich wird
 * clientseitig eine Textfilterung über Titel, Originaltitel, Beschreibung,
 * Studios, Künstler, Album, Genres und Tags angewendet, sodass auch
 * Repository-Implementierungen ohne eigene Volltextsuche brauchbare
 * Ergebnisse liefern. Die Ergebnisse werden nach den übergebenen
 * [FilterCriteria] sortiert und seitenweise zurückgegeben.
 */
class SearchMediaUseCase @Inject constructor(
    private val repository: MediaLibraryRepository
) {

    /**
     * Führt eine Mediathek-Suche durch.
     *
     * @param query Der vom Nutzer eingegebene Suchbegriff. Leer oder nur Leerzeichen
     *              liefert eine gefilterte Auflistung ohne Texteinengung.
     * @param criteria Filter- und Sortierkriterien (Genre, Anfangsbuchstabe, Sortierung usw.).
     * @param category Optional eine Medienkategorie, auf die die Suche eingeschränkt werden soll.
     * @param page Die nullbasierte Seite für die Paginierung.
     * @param pageSize Anzahl der Ergebnisse pro Seite. Bei 0 oder kleiner wird nicht paginiert.
     * @return Ein [SearchResult] mit den gefundenen [MediaItem]s und Metadaten zur Paginierung.
     */
    suspend fun execute(
        query: String,
        criteria: FilterCriteria = FilterCriteria(),
        category: MediaCategory? = null,
        page: Int = 0,
        pageSize: Int = 20
    ): SearchResult {
        val normalizedQuery = query.trim().lowercase()
        // Alle Elemente vom Repository abrufen, um clientseitig filtern, sortieren und paginieren zu können.
        val result = repository.searchMedia(
            query = normalizedQuery,
            criteria = criteria,
            category = category,
            page = 0,
            pageSize = 0
        )

        val items = if (normalizedQuery.isBlank()) {
            result.items
        } else {
            result.items.filter { it -> matchesQuery(it, normalizedQuery) }
        }

        val sorted = items.sortedWith(compareBy(
            { it.sortTitle.takeIf { it.isNotBlank() } ?: it.displayTitle },
            { it.title }
        ))

        val paged = paginate(sorted, page, pageSize)
        val hasMore = pageSize > 0 && (page + 1) * pageSize < sorted.size

        return result.copy(
            items = paged,
            totalCount = sorted.size,
            page = page,
            pageSize = pageSize,
            hasMore = hasMore
        )
    }

    /**
     * Prüft, ob ein [MediaItem] den Suchbegriff in Titel, Originaltitel, Beschreibung,
     * Studio, Künstler, Album, Genre oder Tag enthält.
     */
    private fun matchesQuery(item: MediaItem, query: String): Boolean {
        return item.displayTitle.contains(query, ignoreCase = true) ||
            item.originalTitle?.contains(query, ignoreCase = true) == true ||
            item.overview?.contains(query, ignoreCase = true) == true ||
            item.studios.any { it.contains(query, ignoreCase = true) } ||
            item.artist?.contains(query, ignoreCase = true) == true ||
            item.album?.contains(query, ignoreCase = true) == true ||
            item.genres.any { it.contains(query, ignoreCase = true) } ||
            item.tags.any { it.contains(query, ignoreCase = true) }
    }

    private fun paginate(items: List<MediaItem>, page: Int, pageSize: Int): List<MediaItem> {
        if (pageSize <= 0) return items
        val from = page * pageSize
        if (from >= items.size) return emptyList()
        val to = (from + pageSize).coerceAtMost(items.size)
        return items.subList(from, to)
    }
}
