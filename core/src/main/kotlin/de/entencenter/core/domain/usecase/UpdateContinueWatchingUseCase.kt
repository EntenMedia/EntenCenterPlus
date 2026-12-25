package de.entencenter.core.domain.usecase

import de.entencenter.core.data.model.ContinueWatchingEntry
import de.entencenter.core.data.repository.ContinueWatchingRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/**
 * Use-Case zum Aktualisieren und Verwalten von Weiterschauen-Einträgen.
 *
 * Ein Eintrag speichert die letzte Wiedergabeposition eines Medienobjekts für ein
 * bestimmtes Benutzerprofil, damit die Wiedergabe geräteübergreifend fortgesetzt
 * werden kann.
 */
class UpdateContinueWatchingUseCase @Inject constructor(
    private val repository: ContinueWatchingRepository
) {

    /**
     * Speichert oder aktualisiert einen Weiterschauen-Eintrag.
     *
     * @param entry Der Eintrag mit Medien-ID, Profil-ID, Position und optionalen Metadaten.
     * @return Die Datenbank-ID des gespeicherten Eintrags.
     */
    suspend fun execute(entry: ContinueWatchingEntry): Long {
        require(entry.mediaItemId.isNotBlank()) { "mediaItemId darf nicht leer sein" }
        require(entry.profileId.isNotBlank()) { "profileId darf nicht leer sein" }
        require(entry.positionMs >= 0) { "positionMs darf nicht negativ sein" }
        return repository.upsertEntry(entry)
    }

    /**
     * Gibt den Live-Stream aller Weiterschauen-Einträge für ein Profil zurück.
     */
    fun streamForProfile(profileId: String): Flow<List<ContinueWatchingEntry>> {
        require(profileId.isNotBlank()) { "profileId darf nicht leer sein" }
        return repository.getEntriesForProfile(profileId)
    }

    /**
     * Entfernt einen Weiterschauen-Eintrag.
     */
    suspend fun remove(entry: ContinueWatchingEntry): Int {
        return repository.deleteEntry(entry)
    }
}
