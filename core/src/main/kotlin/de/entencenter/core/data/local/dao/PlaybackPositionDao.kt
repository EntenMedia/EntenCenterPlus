package de.entencenter.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import de.entencenter.core.data.model.PlaybackPosition
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaybackPositionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(playbackPosition: PlaybackPosition): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(vararg playbackPositions: PlaybackPosition): LongArray

    @Update
    suspend fun update(playbackPosition: PlaybackPosition): Int

    @Delete
    suspend fun delete(playbackPosition: PlaybackPosition): Int

    @Query("DELETE FROM playback_position WHERE profile_id = :profileId")
    suspend fun deleteAllForProfile(profileId: String): Int

    @Query("DELETE FROM playback_position WHERE media_item_id = :mediaItemId")
    suspend fun deleteAllForMedia(mediaItemId: String): Int

    @Query("DELETE FROM playback_position")
    suspend fun deleteAll(): Int

    @Query("""
        SELECT * FROM playback_position
        WHERE profile_id = :profileId AND media_item_id = :mediaItemId
        LIMIT 1
    """)
    suspend fun getPlaybackPosition(profileId: String, mediaItemId: String): PlaybackPosition?

    @Query("""
        SELECT * FROM playback_position
        WHERE profile_id = :profileId
        ORDER BY last_played_at DESC
    """)
    fun getAllForProfile(profileId: String): Flow<List<PlaybackPosition>>

    @Query("""
        SELECT * FROM playback_position
        WHERE profile_id = :profileId AND is_completed = 0
        ORDER BY last_played_at DESC
    """)
    fun getIncompleteForProfile(profileId: String): Flow<List<PlaybackPosition>>

    @Query("""
        SELECT * FROM playback_position
        WHERE media_item_id = :mediaItemId
        ORDER BY last_played_at DESC
    """)
    suspend fun getAllForMedia(mediaItemId: String): List<PlaybackPosition>

    @Query("""
        SELECT * FROM playback_position
        WHERE profile_id = :profileId AND nas_id = :nasId
        ORDER BY last_played_at DESC
    """)
    fun getAllForProfileAndNas(profileId: String, nasId: String): Flow<List<PlaybackPosition>>
}
