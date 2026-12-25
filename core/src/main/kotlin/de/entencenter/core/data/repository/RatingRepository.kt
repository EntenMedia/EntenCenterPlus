package de.entencenter.core.data.repository

import de.entencenter.core.data.local.dao.UserRatingDao
import de.entencenter.core.data.model.UserRating
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class RatingRepository @Inject constructor(
    private val userRatingDao: UserRatingDao
) {

    /**
     * Gibt die Bewertung für ein Medium und ein Profil zurück, falls vorhanden.
     */
    suspend fun getRating(profileId: String, mediaId: String): UserRating? =
        userRatingDao.getByProfileAndMedia(profileId, mediaId)

    /**
     * Gibt alle Bewertungen eines Profils als Fluss zurück.
     */
    fun getAllRatings(profileId: String): Flow<List<UserRating>> =
        userRatingDao.getAllByProfile(profileId)

    /**
     * Gibt alle als Favorit markierten Einträge eines Profils zurück.
     */
    fun getFavorites(profileId: String): Flow<List<UserRating>> =
        userRatingDao.getFavoritesByProfile(profileId)

    /**
     * Gibt alle als gesehen markierten Einträge eines Profils zurück.
     */
    fun getSeen(profileId: String): Flow<List<UserRating>> =
        userRatingDao.getSeenByProfile(profileId)

    /**
     * Gibt alle mit Sternebewertung versehenen Einträge eines Profils zurück.
     */
    fun getRated(profileId: String): Flow<List<UserRating>> =
        userRatingDao.getRatedByProfile(profileId)

    /**
     * Speichert oder aktualisiert eine Sternebewertung.
     */
    suspend fun saveRating(
        profileId: String,
        mediaId: String,
        rating: Int?,
        ratingAt: Long?
    ) {
        val now = System.currentTimeMillis()
        val existing = userRatingDao.getByProfileAndMedia(profileId, mediaId)
        val entry = if (existing == null) {
            UserRating(
                id = 0L,
                profileId = profileId,
                mediaId = mediaId,
                rating = rating,
                isFavorite = false,
                isSeen = false,
                seenAt = null,
                ratingAt = ratingAt,
                updatedAt = now
            )
        } else {
            existing.copy(
                rating = rating,
                ratingAt = ratingAt,
                updatedAt = now
            )
        }
        userRatingDao.upsert(entry)
    }

    /**
     * Schaltet den Favoriten-Status für ein Medium um und gibt den neuen Status zurück.
     */
    suspend fun toggleFavorite(profileId: String, mediaId: String): Boolean =
        userRatingDao.toggleFavorite(profileId, mediaId)

    /**
     * Markiert ein Medium als gesehen oder ungesehen.
     */
    suspend fun markSeen(profileId: String, mediaId: String, seen: Boolean): Boolean =
        userRatingDao.markSeen(profileId, mediaId, seen)

    /**
     * Setzt den Favoriten-Status explizit.
     */
    suspend fun setFavorite(
        profileId: String,
        mediaId: String,
        isFavorite: Boolean
    ) {
        val now = System.currentTimeMillis()
        userRatingDao.setFavorite(profileId, mediaId, isFavorite, now)
    }

    /**
     * Setzt den Gesehen-Status explizit.
     */
    suspend fun setSeen(
        profileId: String,
        mediaId: String,
        isSeen: Boolean,
        seenAt: Long?
    ) {
        val now = System.currentTimeMillis()
        userRatingDao.setSeen(profileId, mediaId, isSeen, seenAt, now)
    }

    /**
     * Löscht die Bewertung für ein Medium und ein Profil.
     */
    suspend fun deleteRating(profileId: String, mediaId: String) {
        userRatingDao.deleteByProfileAndMedia(profileId, mediaId)
    }

    /**
     * Löscht alle Bewertungen eines Profils.
     */
    suspend fun deleteAllRatingsForProfile(profileId: String) {
        userRatingDao.deleteAllByProfile(profileId)
    }

    /**
     * Löscht alle Bewertungen für ein Medium (alle Profile).
     */
    suspend fun deleteAllRatingsForMedia(mediaId: String) {
        userRatingDao.deleteAllByMedia(mediaId)
    }

    /**
     * Speichert oder aktualisiert ein bestehendes [UserRating]-Objekt.
     */
    suspend fun upsertRating(rating: UserRating) {
        userRatingDao.upsert(rating)
    }

    /**
     * Speichert oder aktualisiert mehrere [UserRating]-Objekte.
     */
    suspend fun upsertAllRatings(ratings: List<UserRating>) {
        userRatingDao.upsertAll(ratings)
    }
}
