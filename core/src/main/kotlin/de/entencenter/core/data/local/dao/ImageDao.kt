package de.entencenter.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import de.entencenter.core.data.model.ImageItem
import kotlinx.coroutines.flow.Flow

@Dao
interface ImageDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(image: ImageItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(images: List<ImageItem>): List<Long>

    @Update
    suspend fun update(image: ImageItem): Int

    @Delete
    suspend fun delete(image: ImageItem): Int

    @Query("DELETE FROM image_item WHERE id = :id")
    suspend fun deleteById(id: String): Int

    @Query("DELETE FROM image_item WHERE path = :path")
    suspend fun deleteByPath(path: String): Int

    @Query("DELETE FROM image_item WHERE nas_id = :nasId AND profile_id = :profileId")
    suspend fun deleteByNasAndProfile(nasId: String, profileId: String): Int

    @Query("DELETE FROM image_item")
    suspend fun deleteAll(): Int

    @Query("SELECT * FROM image_item WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): ImageItem?

    @Query("SELECT * FROM image_item WHERE path = :path LIMIT 1")
    suspend fun findByPath(path: String): ImageItem?

    @Query("""
        SELECT * FROM image_item
        WHERE nas_id = :nasId AND profile_id = :profileId
        ORDER BY date_added DESC, file_name COLLATE NOCASE ASC
    """)
    fun getAllByNasAndProfile(nasId: String, profileId: String): Flow<List<ImageItem>>

    @Query("""
        SELECT * FROM image_item
        WHERE nas_id = :nasId AND profile_id = :profileId AND is_favorite = 1
        ORDER BY file_name COLLATE NOCASE ASC
    """)
    fun getFavoritesByNasAndProfile(nasId: String, profileId: String): Flow<List<ImageItem>>

    @Query("""
        SELECT * FROM image_item
        WHERE nas_id = :nasId AND profile_id = :profileId
          AND file_name LIKE :query ESCAPE '\'
        ORDER BY date_added DESC, file_name COLLATE NOCASE ASC
    """)
    fun searchByFileName(nasId: String, profileId: String, query: String): Flow<List<ImageItem>>

    @Query("""
        SELECT * FROM image_item
        WHERE nas_id = :nasId AND profile_id = :profileId
        ORDER BY date_taken DESC, date_added DESC
        LIMIT :limit
    """)
    fun getRecentByNasAndProfile(nasId: String, profileId: String, limit: Int): Flow<List<ImageItem>>

    @Query("SELECT COUNT(*) FROM image_item WHERE nas_id = :nasId AND profile_id = :profileId")
    suspend fun countByNasAndProfile(nasId: String, profileId: String): Int

    @Query("SELECT COUNT(*) FROM image_item")
    suspend fun countAll(): Int

    @Transaction
    suspend fun refreshGallery(images: List<ImageItem>, nasId: String, profileId: String) {
        deleteByNasAndProfile(nasId, profileId)
        insertAll(images)
    }

    @Query("UPDATE image_item SET is_favorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: String, isFavorite: Boolean): Int

    @Query("UPDATE image_item SET thumbnail_path = :thumbnailPath WHERE id = :id")
    suspend fun updateThumbnailPath(id: String, thumbnailPath: String?): Int
}
