package de.entencenter.core.domain.usecase

import de.entencenter.core.data.model.Bookmark
import de.entencenter.core.data.repository.PlayerRepository

class AddBookmarkUseCase(private val playerRepository: PlayerRepository) {

    suspend fun execute(
        mediaItemId: String,
        profileId: String,
        nasId: String,
        positionMs: Long,
        note: String? = null
    ): Bookmark {
        val bookmark = Bookmark(
            id = null,
            mediaItemId = mediaItemId,
            profileId = profileId,
            nasId = nasId,
            positionMs = positionMs,
            note = note,
            createdAt = System.currentTimeMillis()
        )
        val id = playerRepository.addBookmark(bookmark)
        return bookmark.copy(id = id)
    }
}
