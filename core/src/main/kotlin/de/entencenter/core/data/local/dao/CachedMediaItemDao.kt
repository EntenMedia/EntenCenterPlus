package de.entencenter.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import de.entencenter.core.data.model.CachedMediaItem
import kotlinx.coroutines.flow.Flow

@Dao
interface CachedMediaItemDao {

    @Query("SELECT * FROM cached_media_item ORDER BY title COLLATE NOCASE ASC, id ASC")
    fun getAll(): Flow<List<CachedMediaItem>>

    @Query("SELECT * FROM cached_media_item WHERE id = :id LIMIT 1")
    fun getById(id: Long): Flow<CachedMediaItem?>

    @Query("SELECT * FROM cached_media_item WHERE media_type = :mediaType ORDER BY title COLLATE NOCASE ASC, id ASC")
    fun getByCategory(mediaType: String): Flow<List<CachedMediaItem>>

    @Query("""
        SELECT * FROM cached_media_item
        WHERE title LIKE :query ESCAPE '\\'
           OR original_title LIKE :query ESCAPE '\\'
           OR overview LIKE :query ESCAPE '\\'
        ORDER BY title COLLATE NOCASE ASC, id ASC
    """)
    fun search(query: String): Flow<List<CachedMediaItem>>

    @Query("SELECT * FROM cached_media_item WHERE is_favorite = 1 ORDER BY title COLLATE NOCASE ASC, id ASC")
    fun getFavorites(): Flow<List<CachedMediaItem>>

    @Query("SELECT * FROM cached_media_item WHERE is_watched = 1 ORDER BY watched_at DESC, title COLLATE NOCASE ASC")
    fun getWatched(): Flow<List<CachedMediaItem>>

    @Query("SELECT * FROM cached_media_item WHERE nas_id = :nasId AND profile_id = :profileId ORDER BY title COLLATE NOCASE ASC, id ASC")
    fun getByNasAndProfile(nasId: String, profileId: String): Flow<List<CachedMediaItem>>

    @Query("SELECT * FROM cached_media_item WHERE genre = :genre ORDER BY title COLLATE NOCASE ASC, id ASC")
    fun getByGenre(genre: String): Flow<List<CachedMediaItem>>

    @Query("SELECT COUNT(*) FROM cached_media_item")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM cached_media_item WHERE nas_id = :nasId AND profile_id = :profileId")
    suspend fun countByNasAndProfile(nasId: String, profileId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CachedMediaItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CachedMediaItem>): List<Long>

    @Update
    suspend fun update(item: CachedMediaItem): Int

    @Delete
    suspend fun delete(item: CachedMediaItem): Int

    @Query("DELETE FROM cached_media_item WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM cached_media_item WHERE nas_id = :nasId AND profile_id = :profileId")
    suspend fun deleteByNasAndProfile(nasId: String, profileId: String): Int

    @Query("DELETE FROM cached_media_item")
    suspend fun deleteAll(): Int

    @Transaction
    suspend fun refreshCatalog(items: List<CachedMediaItem>, nasId: String, profileId: String) {
        deleteByNasAndProfile(nasId, profileId)
        insertAll(items)
    }

    @Query("SELECT MAX(updated_at) FROM cached_media_item WHERE nas_id = :nasId AND profile_id = :profileId")
    suspend fun getLastUpdated(nasId: String, profileId: String): Long?
}
