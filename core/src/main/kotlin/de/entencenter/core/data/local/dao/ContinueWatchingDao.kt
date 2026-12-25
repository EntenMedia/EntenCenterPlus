package de.entencenter.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import de.entencenter.core.data.model.ContinueWatchingEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface ContinueWatchingDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: ContinueWatchingEntry): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<ContinueWatchingEntry>): List<Long>

    @Update
    suspend fun update(entry: ContinueWatchingEntry): Int

    @Delete
    suspend fun delete(entry: ContinueWatchingEntry): Int

    @Query("DELETE FROM continue_watching_entries WHERE id = :id")
    suspend fun deleteById(id: String): Int

    @Query("DELETE FROM continue_watching_entries WHERE profileId = :profileId AND mediaItemId = :mediaItemId")
    suspend fun deleteByProfileAndMedia(profileId: String, mediaItemId: String): Int

    @Query("SELECT * FROM continue_watching_entries WHERE id = :id")
    suspend fun findById(id: String): ContinueWatchingEntry?

    @Query("SELECT * FROM continue_watching_entries WHERE profileId = :profileId AND mediaItemId = :mediaItemId")
    suspend fun findByProfileAndMedia(profileId: String, mediaItemId: String): ContinueWatchingEntry?

    @Query("SELECT * FROM continue_watching_entries WHERE profileId = :profileId ORDER BY updatedAt DESC")
    fun findAllByProfile(profileId: String): Flow<List<ContinueWatchingEntry>>

    @Query("SELECT * FROM continue_watching_entries ORDER BY updatedAt DESC")
    fun findAll(): Flow<List<ContinueWatchingEntry>>

    @Query("DELETE FROM continue_watching_entries WHERE profileId = :profileId")
    suspend fun deleteAllByProfile(profileId: String): Int

    @Query("DELETE FROM continue_watching_entries")
    suspend fun deleteAll(): Int
}
