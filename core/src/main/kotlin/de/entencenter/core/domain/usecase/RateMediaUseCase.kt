package de.entencenter.core.domain.usecase

import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.model.UserRating
import de.entencenter.core.data.repository.RatingRepository
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

class RateMediaUseCase @Inject constructor(
    private val ratingRepository: RatingRepository
) {

    /**
     * Speichert eine Sternebewertung für ein Medium.
     *
     * Eine Bewertung ist nur zulässig, wenn das Medium bereits als gesehen markiert ist
     * ([MediaItem.isSeen] == true). Der Bewertungsbereich liegt zwischen 0,5 und 5,0 Sternen
     * in 0,5er-Schritten.
     *
     * Gibt ein [RateResult] zurück, das entweder die gespeicherte [UserRating] oder einen
     * [RejectionReason] enthält.
     */
    suspend fun rate(mediaItem: MediaItem, rating: Double): RateResult {
        if (!mediaItem.isSeen) {
            return RateResult.Rejected(RejectionReason.MEDIA_NOT_SEEN)
        }

        val normalized = normalizeRating(rating) ?: return RateResult.Rejected(RejectionReason.INVALID_RATING)

        val now = System.currentTimeMillis()
        val userRating = UserRating(
            mediaItemId = mediaItem.id,
            rating = normalized,
            ratedAt = now
        )

        ratingRepository.saveRating(userRating)

        return RateResult.Success(userRating)
    }

    /**
     * Gibt die gespeicherte Bewertung für ein Medium zurück oder null, falls nicht bewertet.
     */
    suspend fun getRating(mediaItemId: String): UserRating? =
        ratingRepository.getRating(mediaItemId)

    /**
     * Beobachtet die Bewertung für ein Medium als Flow.
     */
    fun observeRating(mediaItemId: String): Flow<UserRating?> =
        ratingRepository.observeRatings().map { ratings ->
            ratings.firstOrNull { it.mediaItemId == mediaItemId }
        }

    private fun normalizeRating(rating: Double): Double? {
        val clamped = rating.coerceIn(0.5, 5.0)
        val rounded = (clamped * 2).roundToInt() / 2.0
        return if (rounded >= 0.5 && rounded <= 5.0) rounded else null
    }

    sealed class RateResult {
        data class Success(val rating: UserRating) : RateResult()
        data class Rejected(val reason: RejectionReason) : RateResult()
    }

    enum class RejectionReason {
        MEDIA_NOT_SEEN,
        INVALID_RATING
    }
}
