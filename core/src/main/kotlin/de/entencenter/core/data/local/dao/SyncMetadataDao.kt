package de.entencenter.core.data.local.dao

import androidx.room.*
import de.entencenter.core.data.model.SyncMetadata
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncMetadataDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(syncMetadata: SyncMetadata): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(vararg syncMetadata: SyncMetadata): LongArray

    @Update
    suspend fun update(syncMetadata: SyncMetadata): Int

    @Delete
    suspend fun delete(syncMetadata: SyncMetadata): Int

    @Query("DELETE FROM sync_metadata")
    suspend fun deleteAll(): Int

    @Query("""
        SELECT * FROM sync_metadata
        WHERE nas_id = :nasId AND profile_id = :profileId
        ORDER BY data_type
    """)
    fun getByNasAndProfile(nasId: String, profileId: String): Flow<List<SyncMetadata>>

    @Query("""
        SELECT * FROM sync_metadata
        WHERE nas_id = :nasId AND profile_id = :profileId AND data_type = :dataType
    """)
    fun getByNasProfileAndType(nasId: String, profileId: String, dataType: String): Flow<SyncMetadata?>

    @Query("""
        SELECT * FROM sync_metadata
        ORDER BY last_sync_timestamp DESC
    """)
    fun getAll(): Flow<List<SyncMetadata>>

    @Query("""
        SELECT * FROM sync_metadata
        WHERE status = 'PENDING'
           OR last_sync_timestamp < :olderThan
        ORDER BY last_sync_timestamp ASC
    """)
    fun getDueForSync(olderThan: Long): Flow<List<SyncMetadata>>

    @Query("""
        UPDATE sync_metadata
        SET status = :status,
            last_sync_timestamp = :lastSyncTimestamp,
            version = :version,
            checksum = :checksum,
            item_count = :itemCount,
            error_message = :errorMessage,
            last_successful_sync_timestamp = CASE WHEN :status = 'SUCCESS' THEN :lastSyncTimestamp ELSE last_successful_sync_timestamp END
        WHERE nas_id = :nasId
          AND profile_id = :profileId
          AND data_type = :dataType
    """)
    suspend fun updateSyncStatus(
        nasId: String,
        profileId: String,
        dataType: String,
        status: String,
        lastSyncTimestamp: Long,
        version: Long,
        checksum: String?,
        itemCount: Int,
        errorMessage: String?
    ): Int

    @Query("""
        DELETE FROM sync_metadata
        WHERE nas_id = :nasId AND profile_id = :profileId
    """)
    suspend fun deleteByNasAndProfile(nasId: String, profileId: String): Int
}
