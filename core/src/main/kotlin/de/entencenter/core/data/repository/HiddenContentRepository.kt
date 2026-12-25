package de.entencenter.core.data.repository

import de.entencenter.core.data.model.HiddenTitle
import kotlinx.coroutines.flow.Flow

interface HiddenContentRepository {

    /**
     * Fügt einen Titel zur Ausblendeliste hinzu oder aktualisiert den Eintrag, falls er bereits existiert.
     * Gibt die Zeilen-ID des eingefügten oder aktualisierten Eintrags zurück.
     */
    suspend fun addHiddenTitle(hiddenTitle: HiddenTitle): Long

    /**
     * Entfernt einen Titel aus der Ausblendeliste anhand von Profil-ID und Medien-ID.
     * Gibt die Anzahl der betroffenen Zeilen zurück.
     */
    suspend fun removeHiddenTitle(profileId: String, mediaId: String): Int

    /**
     * Entfernt einen Eintrag aus der Ausblendeliste anhand der internen Datenbank-ID.
     * Gibt die Anzahl der betroffenen Zeilen zurück.
     */
    suspend fun removeHiddenTitleById(id: Long): Int

    /**
     * Prüft, ob der angegebene Titel für das angegebene Profil ausgeblendet ist.
     */
    suspend fun isTitleHidden(profileId: String, mediaId: String): Boolean

    /**
     * Gibt alle ausgeblendeten Titel für das angegebene Profil zurück.
     */
    suspend fun getHiddenTitles(profileId: String): List<HiddenTitle>

    /**
     * Beobachtet alle ausgeblendeten Titel für das angegebene Profil reaktiv.
     */
    fun observeHiddenTitles(profileId: String): Flow<List<HiddenTitle>>

    /**
     * Löscht alle Ausblend-Einträge für ein Profil (z. B. beim Löschen des Profils).
     * Gibt die Anzahl der gelöschten Zeilen zurück.
     */
    suspend fun clearHiddenTitlesForProfile(profileId: String): Int

    /**
     * Löscht alle Ausblend-Einträge für ein NAS (z. B. beim Entfernen des NAS).
     * Gibt die Anzahl der gelöschten Zeilen zurück.
     */
    suspend fun clearHiddenTitlesForNas(nasId: String): Int
}
