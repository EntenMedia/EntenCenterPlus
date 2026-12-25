package de.entencenter.core.data.livetv.repository

import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.CustomM3uPlaylist
import de.entencenter.core.data.livetv.model.Program
import de.entencenter.core.data.livetv.model.StreamInfo
import kotlinx.coroutines.flow.Flow

interface LiveTvRepository {

    // --- Kanäle ---

    /** Beobachtet alle Kanäle, optional gefiltert nach Anbieter und Sichtbarkeit. */
    fun observeChannels(providerId: String?, includeHidden: Boolean): Flow<List<Channel>>

    /** Lädt alle Kanäle einmalig. */
    suspend fun loadChannels(providerId: String?, includeHidden: Boolean): List<Channel>

    /** Gibt einen einzelnen Kanal zurück oder null. */
    suspend fun getChannel(channelId: String): Channel?

    /** Speichert oder aktualisiert eine Liste von Kanälen (z. B. nach Synchronisation). */
    suspend fun saveChannels(channels: List<Channel>)

    /** Blendet einen Kanal ein oder aus. */
    suspend fun toggleChannelHidden(channelId: String, hidden: Boolean)

    /** Legt die dauerhafte Sortierreihenfolge fest. */
    suspend fun reorderChannels(channelIds: List<String>)

    /** Gibt die aktuell sortierte, sichtbare Kanal-ID-Liste zurück. */
    suspend fun getOrderedChannelIds(providerId: String?): List<String>

    // --- EPG ---

    /** Beobachtet das Programm für einen Kanal. */
    fun observePrograms(channelId: String): Flow<List<Program>>

    /** Lädt das Programm für einen Kanal in einem Zeitfenster. */
    suspend fun loadPrograms(channelId: String, fromEpochMs: Long, toEpochMs: Long): List<Program>

    /** Gibt die aktuell laufende Sendung für einen Kanal zurück. */
    suspend fun getCurrentProgram(channelId: String): Program?

    // --- Stream-Auflösung ---

    /** Löst die Stream-Adresse für einen Kanal auf (inkl. Header und DRM). */
    suspend fun resolveStream(channelId: String): StreamInfo?

    // --- Benutzerdefinierte M3U-Playlisten ---

    /** Beobachtet alle benutzerdefinierten M3U-Playlisten. */
    fun observeCustomPlaylists(): Flow<List<CustomM3uPlaylist>>

    /** Lädt alle benutzerdefinierten M3U-Playlisten. */
    suspend fun loadCustomPlaylists(): List<CustomM3uPlaylist>

    /** Fügt eine neue benutzerdefinierte M3U-Playlist hinzu. */
    suspend fun addCustomPlaylist(playlist: CustomM3uPlaylist): String

    /** Aktualisiert eine bestehende benutzerdefinierte M3U-Playlist. */
    suspend fun updateCustomPlaylist(playlist: CustomM3uPlaylist)

    /** Löscht eine benutzerdefinierte M3U-Playlist. */
    suspend fun removeCustomPlaylist(playlistId: String)

    /** Löst eine benutzerdefinierte M3U-Playlist manuell neu aus dem Quell-URL oder der Datei. */
    suspend fun refreshCustomPlaylist(playlistId: String): List<Channel>

    /** Gibt die Kanäle einer bestimmten benutzerdefinierten Playlist zurück. */
    suspend fun loadChannelsForCustomPlaylist(playlistId: String): List<Channel>
}
