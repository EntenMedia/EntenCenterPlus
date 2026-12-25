package de.entencenter.core.data.repository

import de.entencenter.core.data.model.ContinueWatchingEntry
import kotlinx.coroutines.flow.Flow

/**
 * Interface für den Zugriff auf Weiterschauen-Einträge.
 *
 * Ein Eintrag speichert die letzte Wiedergabeposition eines Medienartikels für ein
 * bestimmtes Profil, sodass die Wiedergabe geräteübergreifend fortgesetzt werden kann.
 */
interface ContinueWatchingRepository {

    /**
     * Gibt alle Weiterschauen-Einträge aller Profile als Fluss zurück.
     */
    fun getAllEntries(): Flow<List<ContinueWatchingEntry>>

    /**
     * Gibt die Weiterschauen-Einträge für das angegebene [profileId] zurück,
     * sortiert nach der letzten Aktualisierung absteigend.
     */
    fun getEntriesForProfile(profileId: String): Flow<List<ContinueWatchingEntry>>

    /**
     * Sucht einen Eintrag anhand seiner eindeutigen [id].
     */
    suspend fun findById(id: String): ContinueWatchingEntry?

    /**
     * Sucht einen Eintrag anhand von [profileId] und [mediaItemId].
     */
    suspend fun findByProfileAndMedia(profileId: String, mediaItemId: String): ContinueWatchingEntry?

    /**
     * Fügt einen neuen Eintrag hinzu oder aktualisiert einen bestehenden Eintrag.
     * Gibt die Datenbank-ID des Eintrags zurück.
     */
    suspend fun upsert(entry: ContinueWatchingEntry): Long

    /**
     * Löscht den angegebenen [entry].
     * Gibt die Anzahl der betroffenen Zeilen zurück.
     */
    suspend fun delete(entry: ContinueWatchingEntry): Int

    /**
     * Löscht den Eintrag mit der angegebenen [id].
     * Gibt die Anzahl der betroffenen Zeilen zurück.
     */
    suspend fun deleteById(id: String): Int

    /**
     * Löscht alle Weiterschauen-Einträge für das angegebene [profileId].
     * Gibt die Anzahl der betroffenen Zeilen zurück.
     */
    suspend fun deleteAllForProfile(profileId: String): Int

    /**
     * Löscht alle Weiterschauen-Einträge.
     * Gibt die Anzahl der betroffenen Zeilen zurück.
     */
    suspend fun deleteAll(): Int

    /**
     * Markiert den Medienartikel mit [mediaItemId] für das Profil [profileId] als abgeschlossen
     * und entfernt den entsprechenden Weiterschauen-Eintrag.
     * Gibt die Anzahl der betroffenen Zeilen zurück.
     */
    suspend fun markCompleted(mediaItemId: String, profileId: String): Int
}
