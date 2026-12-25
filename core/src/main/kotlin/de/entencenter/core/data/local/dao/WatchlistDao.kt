package de.entencenter.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import de.entencenter.core.data.model.WatchlistItem
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchlistDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: WatchlistItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<WatchlistItem>): List<Long>

    @Update
    suspend fun update(item: WatchlistItem): Int

    @Delete
    suspend fun delete(item: WatchlistItem): Int

    @Query("DELETE FROM watchlist_items WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM watchlist_items WHERE userId = :userId AND mediaId = :mediaId")
    suspend fun deleteByUserAndMedia(userId: String, mediaId: String): Int

    @Query("DELETE FROM watchlist_items WHERE userId = :userId")
    suspend fun deleteAllByUser(userId: String): Int

    @Query("SELECT * FROM watchlist_items WHERE id = :id")
    suspend fun findById(id: Long): WatchlistItem?

    @Query("SELECT * FROM watchlist_items WHERE userId = :userId AND mediaId = :mediaId")
    suspend fun findByUserAndMedia(userId: String, mediaId: String): WatchlistItem?

    @Query("SELECT * FROM watchlist_items WHERE userId = :userId ORDER BY addedAt DESC")
    fun findAllByUser(userId: String): Flow<List<WatchlistItem>>

    @Query("SELECT * FROM watchlist_items WHERE userId = :userId AND mediaType = :mediaType ORDER BY addedAt DESC")
    fun findAllByUserAndType(userId: String, mediaType: String): Flow<List<WatchlistItem>>

    @Query("SELECT COUNT(*) FROM watchlist_items WHERE userId = :userId AND mediaId = :mediaId")
    suspend fun exists(userId: String, mediaId: String): Boolean
}
