package de.entencenter.core.domain.usecase

import de.entencenter.core.data.model.MediaItem

/**
 * Sortierfeld für Medienartikel der Mediathek.
 */
enum class SortField {
    TITLE,
    SORT_TITLE,
    RELEASE_DATE,
    DURATION,
    RATING,
    MY_RATING,
    PLAY_COUNT,
    LAST_PLAYED,
    CREATED_AT,
    UPDATED_AT,
    FILE_NAME,
    YEAR,
    TYPE
}

/**
 * Sortierrichtung.
 */
enum class SortDirection {
    ASC,
    DESC
}

/**
 * Kriterium für die Sortierung einer Medienliste.
 *
 * [field] definiert das zu sortierende Attribut, [direction] die Richtung und
 * [secondary] ein optionales sekundäres Kriterium für Unentschieden.
 */
data class SortCriteria(
    val field: SortField,
    val direction: SortDirection = SortDirection.ASC,
    val secondary: SortCriteria? = null
)

/**
 * UseCase zur Sortierung von [MediaItem]-Listen.
 *
 * Die Sortierung ist stabil, null-sicher und verändert die ursprüngliche Liste nicht.
 * String-Vergleiche erfolgen case-insensitive. Null-Werte werden ans Ende sortiert.
 */
class SortMediaUseCase {

    operator fun invoke(items: List<MediaItem>, criteria: SortCriteria): List<MediaItem> =
        execute(items, criteria)

    /**
     * Gibt eine neue, sortierte Kopie von [items] zurück.
     * Die ursprüngliche Liste bleibt unverändert.
     */
    fun execute(items: List<MediaItem>, criteria: SortCriteria): List<MediaItem> {
        if (items.isEmpty()) return emptyList()
        return items.sortedWith(buildComparator(criteria))
    }

    private fun buildComparator(criteria: SortCriteria): Comparator<MediaItem> {
        val primary = fieldComparator(criteria)
        return criteria.secondary?.let { secondary ->
            primary.then(buildComparator(secondary))
        } ?: primary
    }

    private fun fieldComparator(criteria: SortCriteria): Comparator<MediaItem> = Comparator { a, b ->
        val valueA = extractComparable(a, criteria.field)
        val valueB = extractComparable(b, criteria.field)
        compareValues(valueA, valueB, criteria.direction)
    }

    private fun compareValues(
        a: Comparable<*>?,
        b: Comparable<*>?,
        direction: SortDirection
    ): Int {
        if (a == null && b == null) return 0
        if (a == null) return 1 // null-Werte werden ans Ende sortiert
        if (b == null) return -1
        val result = (a as Comparable<Any?>).compareTo(b)
        return if (direction == SortDirection.ASC) result else -result
    }

    private fun extractComparable(item: MediaItem, field: SortField): Comparable<*>? {
        return when (field) {
            SortField.TITLE -> item.displayTitle.lowercase()
            SortField.SORT_TITLE -> (item.sortTitle ?: item.displayTitle).lowercase()
            SortField.RELEASE_DATE -> item.releaseDateEpochMs
            SortField.DURATION -> item.durationMs
            SortField.RATING -> item.rating
            SortField.MY_RATING -> item.myRating
            SortField.PLAY_COUNT -> item.totalPlayCount
            SortField.LAST_PLAYED -> item.lastPlayedEpochMs
            SortField.CREATED_AT -> item.createdAt
            SortField.UPDATED_AT -> item.updatedAt
            SortField.FILE_NAME -> item.fileName?.lowercase()
            SortField.YEAR -> item.year
            SortField.TYPE -> item.type.name.lowercase()
        }
    }
}
