package de.entencenter.core.domain.usecase

import de.entencenter.core.data.model.HiddenTitle
import de.entencenter.core.data.repository.HiddenContentRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class HideTitleUseCase @Inject constructor(
    private val hiddenContentRepository: HiddenContentRepository
) {

    /**
     * Blendet einen Titel für das angegebene Profil aus der eigenen Ansicht aus.
     * Gibt true zurück, wenn der Eintrag geschrieben wurde.
     */
    suspend fun hideTitle(profileId: String, mediaItemId: String, title: String? = null): Boolean {
        require(profileId.isNotBlank()) { "profileId darf nicht leer sein" }
        require(mediaItemId.isNotBlank()) { "mediaItemId darf nicht leer sein" }

        val hiddenTitle = HiddenTitle(
            id = "$profileId:$mediaItemId",
            profileId = profileId,
            mediaItemId = mediaItemId,
            title = title,
            hiddenAt = System.currentTimeMillis()
        )
        return hiddenContentRepository.hideTitle(hiddenTitle) > 0
    }

    /**
     * Hebt die Ausblendung eines Titels für das angegebene Profil auf.
     * Gibt true zurück, wenn ein Eintrag entfernt wurde.
     */
    suspend fun unhideTitle(profileId: String, mediaItemId: String): Boolean {
        require(profileId.isNotBlank()) { "profileId darf nicht leer sein" }
        require(mediaItemId.isNotBlank()) { "mediaItemId darf nicht leer sein" }
        return hiddenContentRepository.unhideTitle(profileId, mediaItemId) > 0
    }

    /**
     * Prüft, ob ein Titel für das angegebene Profil ausgeblendet ist.
     */
    suspend fun isHidden(profileId: String, mediaItemId: String): Boolean {
        require(profileId.isNotBlank()) { "profileId darf nicht leer sein" }
        require(mediaItemId.isNotBlank()) { "mediaItemId darf nicht leer sein" }
        return hiddenContentRepository.isHidden(profileId, mediaItemId)
    }

    /**
     * Gibt alle ausgeblendeten Titel eines Profils als Fluss zurück.
     */
    fun getHiddenTitles(profileId: String): Flow<List<HiddenTitle>> {
        require(profileId.isNotBlank()) { "profileId darf nicht leer sein" }
        return hiddenContentRepository.getHiddenTitles(profileId)
    }

    /**
     * Schaltet den Ausblend-Status um.
     * Gibt den neuen Status zurück (true = ausgeblendet, false = sichtbar).
     */
    suspend fun toggleHidden(profileId: String, mediaItemId: String, title: String? = null): Boolean {
        return if (isHidden(profileId, mediaItemId)) {
            unhideTitle(profileId, mediaItemId)
            false
        } else {
            hideTitle(profileId, mediaItemId, title)
            true
        }
    }
}
