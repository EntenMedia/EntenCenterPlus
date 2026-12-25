package de.entencenter.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import de.entencenter.core.data.model.HiddenTitle
import kotlinx.coroutines.flow.Flow

@Dao
interface HiddenTitleDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(hiddenTitle: HiddenTitle): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(vararg hiddenTitles: HiddenTitle): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(hiddenTitles: List<HiddenTitle>): List<Long>

    @Update
    suspend fun update(hiddenTitle: HiddenTitle): Int

    @Delete
    suspend fun delete(hiddenTitle: HiddenTitle): Int

    @Query("DELETE FROM hidden_titles WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM hidden_titles WHERE profileId = :profileId AND mediaItemId = :mediaId")
    suspend fun deleteByProfileAndMedia(profileId: String, mediaId: String): Int

    @Query("DELETE FROM hidden_titles WHERE profileId = :profileId")
    suspend fun deleteAllByProfile(profileId: String): Int

    @Query("SELECT * FROM hidden_titles WHERE id = :id")
    suspend fun findById(id: Long): HiddenTitle?

    @Query("SELECT * FROM hidden_titles WHERE profileId = :profileId AND mediaItemId = :mediaId")
    suspend fun findByProfileAndMedia(profileId: String, mediaId: String): HiddenTitle?

    @Query("SELECT * FROM hidden_titles WHERE profileId = :profileId ORDER BY hiddenAt DESC")
    fun findAllByProfile(profileId: String): Flow<List<HiddenTitle>>

    @Query("SELECT COUNT(*) FROM hidden_titles WHERE profileId = :profileId AND mediaItemId = :mediaId")
    suspend fun existsByProfileAndMedia(profileId: String, mediaId: String): Boolean

    @Query("SELECT COUNT(*) FROM hidden_titles WHERE profileId = :profileId")
    suspend fun countByProfile(profileId: String): Long
}
