package de.entencenter.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import de.entencenter.core.data.model.MediaMetadata
import de.entencenter.core.data.model.MetadataSource
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaMetadataDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(metadata: MediaMetadata): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(metadata: List<MediaMetadata>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(metadata: MediaMetadata): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(metadata: List<MediaMetadata>): List<Long>

    @Update
    suspend fun update(metadata: MediaMetadata): Int

    @Delete
    suspend fun delete(metadata: MediaMetadata): Int

    @Query("DELETE FROM media_metadata WHERE mediaItemId = :mediaItemId")
    suspend fun deleteByMediaItemId(mediaItemId: String): Int

    @Query("DELETE FROM media_metadata WHERE mediaItemId = :mediaItemId AND source = :source")
    suspend fun deleteByMediaItemIdAndSource(mediaItemId: String, source: MetadataSource): Int

    @Query("SELECT * FROM media_metadata WHERE mediaItemId = :mediaItemId")
    suspend fun findByMediaItemId(mediaItemId: String): MediaMetadata?

    @Query("SELECT * FROM media_metadata WHERE mediaItemId = :mediaItemId AND source = :source")
    suspend fun findByMediaItemIdAndSource(mediaItemId: String, source: MetadataSource): MediaMetadata?

    @Query("SELECT * FROM media_metadata WHERE mediaItemId = :mediaItemId ORDER BY lastUpdatedEpochMs DESC")
    suspend fun findAllByMediaItemId(mediaItemId: String): List<MediaMetadata>

    @Query("SELECT * FROM media_metadata WHERE mediaItemId = :mediaItemId ORDER BY lastUpdatedEpochMs DESC")
    fun watchAllByMediaItemId(mediaItemId: String): Flow<List<MediaMetadata>>

    @Query("SELECT * FROM media_metadata WHERE mediaItemId = :mediaItemId ORDER BY lastUpdatedEpochMs DESC")
    fun findByMediaItemIdFlow(mediaItemId: String): Flow<List<MediaMetadata>>

    @Query("SELECT * FROM media_metadata ORDER BY lastUpdatedEpochMs DESC")
    fun watchAll(): Flow<List<MediaMetadata>>

    @Query("SELECT COUNT(*) FROM media_metadata WHERE mediaItemId = :mediaItemId")
    suspend fun existsByMediaItemId(mediaItemId: String): Boolean

    @Query("SELECT COUNT(*) FROM media_metadata WHERE mediaItemId = :mediaItemId AND source = :source")
    suspend fun existsByMediaItemIdAndSource(mediaItemId: String, source: MetadataSource): Boolean
}
