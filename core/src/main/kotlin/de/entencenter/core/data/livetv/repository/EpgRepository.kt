package de.entencenter.core.data.livetv.repository

import de.entencenter.core.data.livetv.model.Program
import kotlinx.coroutines.flow.Flow

/**
 * Repository-Schnittstelle für EPG-Daten und den Abruf von Sendungsinformationen pro Sender.
 *
 * Implementierungen kapseln den Zugriff auf lokale Room-Datenbanken, XMLTV-Quellen
 * und Anbieter-spezifische EPG-Schnittstellen.
 */
interface EpgRepository {

    /**
     * Beobachtet die EPG-Einträge für einen Sender.
     *
     * @param channelId die eindeutige ID des Senders
     * @return ein Fluss mit der sortierten Liste der Sendungen für den Sender
     */
    fun observeProgramsForChannel(channelId: String): Flow<List<Program>>

    /**
     * Liefert das aktuell laufende Programm für einen Sender.
     *
     * @param channelId die eindeutige ID des Senders
     * @return das aktuelle [Program] oder null, wenn keine Daten vorliegen
     */
    suspend fun getCurrentProgram(channelId: String): Program?

    /**
     * Liefert das nächste Programm für einen Sender nach einem bestimmten Zeitpunkt.
     *
     * @param channelId die eindeutige ID des Senders
     * @param after Unix-Zeitstempel in Millisekunden, nach dem gesucht wird
     * @return das nächste [Program] oder null
     */
    suspend fun getNextProgram(channelId: String, after: Long): Program?

    /**
     * Liefert alle EPG-Einträge für einen Sender innerhalb eines Zeitfensters.
     *
     * @param channelId die eindeutige ID des Senders
     * @param from Beginn des Fensters (Unix-Zeitstempel in Millisekunden)
     * @param to Ende des Fensters (Unix-Zeitstempel in Millisekunden)
     * @return Liste der Sendungen im Zeitraum, sortiert nach Startzeit
     */
    suspend fun getProgramsInRange(channelId: String, from: Long, to: Long): List<Program>

    /**
     * Aktualisiert die EPG-Daten für einen Anbieter oder alle Anbieter.
     *
     * @param providerId optional die ID des Anbieters; null aktualisiert alle registrierten Anbieter
     * @return die Anzahl der aktualisierten EPG-Einträge
     */
    suspend fun refreshEpg(providerId: String? = null): Int

    /**
     * Aktualisiert die EPG-Daten für eine benutzerdefinierte M3U-Playlist über deren XMLTV-URL.
     *
     * @param playlistId die ID der benutzerdefinierten M3U-Playlist
     * @return die Anzahl der aktualisierten EPG-Einträge
     */
    suspend fun refreshEpgForPlaylist(playlistId: String): Int

    /**
     * Prüft, ob für einen Sender EPG-Daten verfügbar sind.
     *
     * @param channelId die eindeutige ID des Senders
     * @return true, wenn EPG-Daten vorhanden sind
     */
    suspend fun hasEpgData(channelId: String): Boolean

    /**
     * Liefert den Zeitstempel der letzten erfolgreichen EPG-Aktualisierung für einen Anbieter.
     *
     * @param providerId die ID des Anbieters
     * @return Unix-Zeitstempel in Millisekunden oder null
     */
    suspend fun getLastEpgUpdate(providerId: String): Long?

    /**
     * Löscht alle EPG-Daten für einen Anbieter.
     *
     * @param providerId die ID des Anbieters
     * @return die Anzahl der gelöschten Einträge
     */
    suspend fun clearEpgForProvider(providerId: String): Int

    /**
     * Löscht alle EPG-Daten für eine benutzerdefinierte Playlist.
     *
     * @param playlistId die ID der benutzerdefinierten M3U-Playlist
     * @return die Anzahl der gelöschten Einträge
     */
    suspend fun clearEpgForPlaylist(playlistId: String): Int
}
