package de.entencenter.core.data.livetv.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import de.entencenter.core.data.livetv.local.model.CustomPlaylistEntity
import de.entencenter.core.data.livetv.local.model.CustomPlaylistEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomPlaylistDao {

    // --- Benutzerdefinierte Playlisten ---

    @Query("SELECT * FROM custom_m3u_playlist ORDER BY name COLLATE NOCASE ASC, id ASC")
    fun getAllPlaylists(): Flow<List<CustomPlaylistEntity>>

    @Query("SELECT * FROM custom_m3u_playlist WHERE id = :playlistId")
    suspend fun getPlaylistById(playlistId: Long): CustomPlaylistEntity?

    @Query("SELECT * FROM custom_m3u_playlist WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findByName(name: String): CustomPlaylistEntity?

    @Query("SELECT * FROM custom_m3u_playlist WHERE is_active = 1 ORDER BY name COLLATE NOCASE ASC, id ASC")
    fun getActivePlaylists(): Flow<List<CustomPlaylistEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM custom_m3u_playlist WHERE name = :name COLLATE NOCASE AND id != :excludeId)")
    suspend fun playlistNameExists(name: String, excludeId: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: CustomPlaylistEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllPlaylists(vararg playlists: CustomPlaylistEntity): LongArray

    @Update
    suspend fun updatePlaylist(playlist: CustomPlaylistEntity): Int

    @Delete
    suspend fun deletePlaylist(playlist: CustomPlaylistEntity): Int

    @Query("DELETE FROM custom_m3u_playlist WHERE id = :playlistId")
    suspend fun deletePlaylistById(playlistId: Long): Int

    @Query("""
        UPDATE custom_m3u_playlist
        SET is_active = :isActive,
            updated_at = :updatedAt
        WHERE id = :playlistId
    """)
    suspend fun setPlaylistActive(playlistId: Long, isActive: Boolean, updatedAt: Long): Int

    @Query("""
        UPDATE custom_m3u_playlist
        SET name = :name,
            url = :url,
            local_file_path = :localFilePath,
            epg_url = :epgUrl,
            reload_interval_minutes = :reloadIntervalMinutes,
            updated_at = :updatedAt
        WHERE id = :playlistId
    """)
    suspend fun updatePlaylistMetadata(
        playlistId: Long,
        name: String,
        url: String?,
        localFilePath: String?,
        epgUrl: String?,
        reloadIntervalMinutes: Int?,
        updatedAt: Long
    ): Int

    @Query("DELETE FROM custom_m3u_playlist")
    suspend fun deleteAllPlaylists(): Int

    // --- Playlist-Einträge ---

    @Query("SELECT * FROM custom_playlist_entry WHERE playlist_id = :playlistId ORDER BY position ASC, id ASC")
    fun getEntriesForPlaylist(playlistId: Long): Flow<List<CustomPlaylistEntryEntity>>

    @Query("SELECT * FROM custom_playlist_entry WHERE playlist_id = :playlistId ORDER BY position ASC, id ASC")
    suspend fun loadEntriesForPlaylist(playlistId: Long): List<CustomPlaylistEntryEntity>

    @Query("SELECT * FROM custom_playlist_entry WHERE id = :entryId")
    suspend fun getEntryById(entryId: Long): CustomPlaylistEntryEntity?

    @Query("SELECT * FROM custom_playlist_entry WHERE playlist_id = :playlistId AND stream_url = :streamUrl LIMIT 1")
    suspend fun getEntryByStreamUrl(playlistId: Long, streamUrl: String): CustomPlaylistEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: CustomPlaylistEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllEntries(vararg entries: CustomPlaylistEntryEntity): LongArray

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllEntriesForPlaylist(playlistId: Long, entries: List<CustomPlaylistEntryEntity>): List<Long>

    @Update
    suspend fun updateEntry(entry: CustomPlaylistEntryEntity): Int

    @Delete
    suspend fun deleteEntry(entry: CustomPlaylistEntryEntity): Int

    @Query("DELETE FROM custom_playlist_entry WHERE id = :entryId")
    suspend fun deleteEntryById(entryId: Long): Int

    @Query("DELETE FROM custom_playlist_entry WHERE playlist_id = :playlistId")
    suspend fun deleteAllEntriesForPlaylist(playlistId: Long): Int

    @Transaction
    suspend fun replaceEntriesForPlaylist(playlistId: Long, entries: List<CustomPlaylistEntryEntity>) {
        deleteAllEntriesForPlaylist(playlistId)
        insertAllEntriesForPlaylist(playlistId, entries)
    }

    @Query("DELETE FROM custom_playlist_entry")
    suspend fun deleteAllEntries(): Int

    @Query("SELECT COUNT(*) FROM custom_playlist_entry WHERE playlist_id = :playlistId")
    suspend fun countEntriesForPlaylist(playlistId: Long): Int
}
