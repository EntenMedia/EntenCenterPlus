package de.entencenter.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import de.entencenter.core.data.model.FskRating
import de.entencenter.core.data.model.UserProfile
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {

    @Query("SELECT * FROM user_profiles ORDER BY created_at ASC, name COLLATE NOCASE ASC")
    fun getAllProfiles(): Flow<List<UserProfile>>

    @Query("SELECT * FROM user_profiles WHERE id = :profileId")
    suspend fun getProfileById(profileId: Long): UserProfile?

    @Query("SELECT * FROM user_profiles WHERE is_admin = 1 LIMIT 1")
    suspend fun getAdminProfile(): UserProfile?

    @Query("SELECT EXISTS(SELECT 1 FROM user_profiles WHERE name = :name COLLATE NOCASE AND id != :excludeId)")
    suspend fun profileNameExists(name: String, excludeId: Long): Boolean

    @Query("SELECT * FROM user_profiles WHERE fsk_rating = :fskRating ORDER BY name COLLATE NOCASE ASC")
    fun getProfilesByFskRating(fskRating: FskRating): Flow<List<UserProfile>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: UserProfile): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfiles(vararg profiles: UserProfile): List<Long>

    @Update
    suspend fun updateProfile(profile: UserProfile): Int

    @Delete
    suspend fun deleteProfile(profile: UserProfile): Int

    @Query("DELETE FROM user_profiles WHERE id = :profileId")
    suspend fun deleteProfileById(profileId: Long): Int

    @Query(
        "UPDATE user_profiles SET name = :newName, updated_at = :updatedAt " +
            "WHERE id = :profileId"
    )
    suspend fun renameProfile(profileId: Long, newName: String, updatedAt: Long): Int

    @Query("DELETE FROM user_profiles")
    suspend fun deleteAllProfiles(): Int
}
