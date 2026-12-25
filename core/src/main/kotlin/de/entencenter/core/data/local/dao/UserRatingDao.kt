package de.entencenter.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import de.entencenter.core.data.model.UserRating
import kotlinx.coroutines.flow.Flow

@Dao
interface UserRatingDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rating: UserRating)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(ratings: List<UserRating>)

    @Delete
    suspend fun delete(rating: UserRating)

    @Query("DELETE FROM user_ratings WHERE profile_id = :profileId AND media_id = :mediaId")
    suspend fun deleteByProfileAndMedia(profileId: String, mediaId: String)

    @Query("DELETE FROM user_ratings WHERE profile_id = :profileId")
    suspend fun deleteAllByProfile(profileId: String)

    @Query("DELETE FROM user_ratings WHERE media_id = :mediaId")
    suspend fun deleteAllByMedia(mediaId: String)

    @Query("SELECT * FROM user_ratings WHERE profile_id = :profileId AND media_id = :mediaId")
    suspend fun getByProfileAndMedia(profileId: String, mediaId: String): UserRating?

    @Query("SELECT * FROM user_ratings WHERE profile_id = :profileId ORDER BY updated_at DESC")
    fun getAllByProfile(profileId: String): Flow<List<UserRating>>

    @Query("SELECT * FROM user_ratings WHERE profile_id = :profileId AND is_favorite = 1 ORDER BY updated_at DESC")
    fun getFavoritesByProfile(profileId: String): Flow<List<UserRating>>

    @Query("SELECT * FROM user_ratings WHERE profile_id = :profileId AND is_seen = 1 ORDER BY seen_at DESC")
    fun getSeenByProfile(profileId: String): Flow<List<UserRating>>

    @Query("SELECT * FROM user_ratings WHERE profile_id = :profileId AND rating IS NOT NULL ORDER BY updated_at DESC")
    fun getRatedByProfile(profileId: String): Flow<List<UserRating>>

    @Query("UPDATE user_ratings SET rating = :rating, updated_at = :updatedAt WHERE profile_id = :profileId AND media_id = :mediaId")
    suspend fun updateRating(
        profileId: String,
        mediaId: String,
        rating: Int?,
        updatedAt: Long
    )

    @Query("UPDATE user_ratings SET is_favorite = :isFavorite, favorite_at = :favoriteAt, updated_at = :updatedAt WHERE profile_id = :profileId AND media_id = :mediaId")
    suspend fun setFavorite(
        profileId: String,
        mediaId: String,
        isFavorite: Boolean,
        favoriteAt: Long?,
        updatedAt: Long
    )

    @Query("UPDATE user_ratings SET is_seen = :isSeen, seen_at = :seenAt, updated_at = :updatedAt WHERE profile_id = :profileId AND media_id = :mediaId")
    suspend fun setSeen(
        profileId: String,
        mediaId: String,
        isSeen: Boolean,
        seenAt: Long?,
        updatedAt: Long
    )

    @Transaction
    suspend fun toggleFavorite(profileId: String, mediaId: String, nasId: String): Boolean {
        val existing = getByProfileAndMedia(profileId, mediaId)
        val now = System.currentTimeMillis()
        return if (existing == null) {
            upsert(
                UserRating(
                    profileId = profileId,
                    mediaId = mediaId,
                    nasId = nasId,
                    rating = null,
                    isFavorite = true,
                    isSeen = false,
                    seenAt = null,
                    favoriteAt = now,
                    updatedAt = now
                )
            )
            true
        } else {
            setFavorite(profileId, mediaId, !existing.isFavorite, if (!existing.isFavorite) now else null, now)
            !existing.isFavorite
        }
    }

    @Transaction
    suspend fun markSeen(profileId: String, mediaId: String, nasId: String, seen: Boolean): Boolean {
        val existing = getByProfileAndMedia(profileId, mediaId)
        val now = System.currentTimeMillis()
        val seenAt = if (seen) now else null
        return if (existing == null) {
            upsert(
                UserRating(
                    profileId = profileId,
                    mediaId = mediaId,
                    nasId = nasId,
                    rating = null,
                    isFavorite = false,
                    isSeen = seen,
                    seenAt = seenAt,
                    favoriteAt = null,
                    updatedAt = now
                )
            )
            true
        } else {
            setSeen(profileId, mediaId, seen, seenAt, now)
            true
        }
    }
}
