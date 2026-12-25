package de.entencenter.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import de.entencenter.core.data.model.PlayQueueEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayQueueDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: PlayQueueEntry): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<PlayQueueEntry>): List<Long>

    @Update
    suspend fun update(entry: PlayQueueEntry): Int

    @Update
    suspend fun updateAll(entries: List<PlayQueueEntry>): Int

    @Delete
    suspend fun delete(entry: PlayQueueEntry): Int

    @Delete
    suspend fun deleteAll(entries: List<PlayQueueEntry>): Int

    @Query("DELETE FROM play_queue_entries")
    suspend fun deleteAll(): Int

    @Query("DELETE FROM play_queue_entries WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM play_queue_entries WHERE profile_id = :profileId AND nas_id = :nasId")
    suspend fun deleteAllForProfile(profileId: String, nasId: String): Int

    @Query("SELECT * FROM play_queue_entries WHERE profile_id = :profileId AND nas_id = :nasId ORDER BY position ASC, added_at ASC")
    fun getAllForProfile(profileId: String, nasId: String): Flow<List<PlayQueueEntry>>

    @Query("SELECT * FROM play_queue_entries WHERE profile_id = :profileId AND nas_id = :nasId ORDER BY position ASC, added_at ASC")
    suspend fun loadAllForProfile(profileId: String, nasId: String): List<PlayQueueEntry>

    @Query("SELECT * FROM play_queue_entries WHERE id = :id")
    suspend fun getById(id: Long): PlayQueueEntry?

    @Query("SELECT * FROM play_queue_entries WHERE profile_id = :profileId AND nas_id = :nasId AND media_item_id = :mediaItemId")
    suspend fun getByMediaItem(profileId: String, nasId: String, mediaItemId: String): PlayQueueEntry?

    @Query("UPDATE play_queue_entries SET position = :newPosition WHERE id = :id")
    suspend fun updatePosition(id: Long, newPosition: Int): Int

    @Transaction
    suspend fun reorderQueue(profileId: String, nasId: String, orderedIds: List<Long>) {
        val current = loadAllForProfile(profileId, nasId)
        val byId = current.associateBy { it.id }
        for ((index, id) in orderedIds.withIndex()) {
            val entry = byId[id] ?: continue
            update(entry.copy(position = index))
        }
    }

    @Query("SELECT COUNT(*) FROM play_queue_entries WHERE profile_id = :profileId AND nas_id = :nasId")
    suspend fun countForProfile(profileId: String, nasId: String): Int
}
