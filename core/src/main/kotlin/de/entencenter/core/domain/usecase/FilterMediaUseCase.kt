package de.entencenter.core.domain.usecase

import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.model.MediaType

/**
 * UseCase für das Filtern der Mediathek nach Genre und Anfangsbuchstaben.
 *
 * Die Filterung arbeitet rein auf einer übergebenen Liste von [MediaItem] und ist
 * unabhängig vom Persistenz-Layer. Das Repository liefert die Rohdaten, dieses
 * UseCase wendet die Auswahlkriterien an und gibt eine sortierte Teilmenge zurück.
 */
class FilterMediaUseCase {

    /**
     * Filtert eine Liste von Medien nach den angegebenen Kriterien.
     *
     * @param items Die zu filternden Medien.
     * @param genres Gewählte Genre-Namen. Ist die Liste leer, wird kein Genre-Filter angewendet.
     * @param initialLetter Gewünschter Anfangsbuchstabe des Titels. Ist null oder leer, wird kein Buchstaben-Filter angewendet.
     * @param mediaType Optionaler Medientyp-Filter. Ist null, werden alle Typen berücksichtigt.
     * @return Gefilterte und nach Titel aufsteigend sortierte Liste.
     */
    fun execute(
        items: List<MediaItem>,
        genres: List<String> = emptyList(),
        initialLetter: String? = null,
        mediaType: MediaType? = null
    ): List<MediaItem> {
        val normalizedGenres = genres.map { it.lowercase() }.toSet()
        val normalizedLetter = initialLetter?.trim()?.takeIf { it.isNotEmpty() }?.take(1)?.uppercase()

        return items.asSequence()
            .filter { item ->
                val genreMatches = normalizedGenres.isEmpty() ||
                    item.genres.any { genre -> normalizedGenres.contains(genre.lowercase()) }

                val letterMatches = normalizedLetter == null ||
                    item.displayTitle.firstOrNull()?.uppercase() == normalizedLetter

                val typeMatches = mediaType == null || item.type == mediaType

                genreMatches && letterMatches && typeMatches
            }
            .sortedBy { item -> item.displayTitle.lowercase() }
            .toList()
    }

    /**
     * Gibt alle eindeutigen Genre-Namen zurück, die in der übergebenen Medienliste vorkommen,
     * aufsteigend sortiert. Wird verwendet, um die Filter-Chips dynamisch zu befüllen.
     */
    fun availableGenres(items: List<MediaItem>): List<String> {
        return items
            .flatMap { it.genres }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
    }

    /**
     * Gibt alle eindeutigen Anfangsbuchstaben zurück, die in der übergebenen Medienliste vorkommen,
     * aufsteigend sortiert. Wird verwendet, um die Buchstaben-Filter zu befüllen.
     */
    fun availableInitialLetters(items: List<MediaItem>): List<String> {
        return items
            .mapNotNull { item -> item.displayTitle.firstOrNull()?.uppercase() }
            .distinct()
            .sorted()
    }
}
