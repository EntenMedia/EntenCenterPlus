package de.entencenter.core.domain.usecase

import de.entencenter.core.data.model.GalleryFolder
import de.entencenter.core.data.model.GalleryPage
import de.entencenter.core.data.model.GalleryRefreshResult
import de.entencenter.core.data.model.ImageItem
import de.entencenter.core.data.repository.ImageRepository
import kotlinx.coroutines.flow.Flow

class LoadGalleryImagesUseCase(
    private val imageRepository: ImageRepository
) {

    /**
     * Lädt eine Seite von Bildern aus einem NAS-Galerieordner.
     */
    suspend fun execute(
        nasId: String,
        profileId: String,
        folderPath: String,
        page: Int = 0,
        pageSize: Int = 50
    ): GalleryPage {
        return imageRepository.loadImages(nasId, profileId, folderPath, page, pageSize)
    }

    /**
     * Beobachtet Bilder eines Ordners als Fluss für reaktive UI-Updates.
     */
    fun observeImages(
        nasId: String,
        profileId: String,
        folderPath: String
    ): Flow<List<ImageItem>> {
        return imageRepository.observeImages(nasId, profileId, folderPath)
    }

    /**
     * Lädt die Ordnerhierarchie der NAS-Galerie. parentPath = null liefert die Wurzelordner.
     */
    suspend fun loadFolders(
        nasId: String,
        profileId: String,
        parentPath: String? = null
    ): List<GalleryFolder> {
        return imageRepository.loadFolders(nasId, profileId, parentPath)
    }

    /**
     * Beobachtet Ordner als Fluss für reaktive UI-Updates.
     */
    fun observeFolders(
        nasId: String,
        profileId: String,
        parentPath: String? = null
    ): Flow<List<GalleryFolder>> {
        return imageRepository.observeFolders(nasId, profileId, parentPath)
    }

    /**
     * Sucht Bilder nach Dateinamen oder Metadaten innerhalb eines NAS-Profils.
     */
    suspend fun searchImages(
        nasId: String,
        profileId: String,
        query: String,
        page: Int = 0,
        pageSize: Int = 50
    ): GalleryPage {
        return imageRepository.searchImages(nasId, profileId, query, page, pageSize)
    }

    /**
     * Beobachtet Suchergebnisse als Fluss.
     */
    fun observeSearchResults(
        nasId: String,
        profileId: String,
        query: String
    ): Flow<List<ImageItem>> {
        return imageRepository.observeSearchResults(nasId, profileId, query)
    }

    /**
     * Aktualisiert den lokalen Cache für einen Ordner vom NAS.
     */
    suspend fun refreshGallery(
        nasId: String,
        profileId: String,
        folderPath: String
    ): GalleryRefreshResult {
        return imageRepository.refreshGallery(nasId, profileId, folderPath)
    }

    /**
     * Gibt ein einzelnes Bild anhand seiner ID zurück.
     */
    suspend fun getImageById(
        nasId: String,
        profileId: String,
        imageId: String
    ): ImageItem? {
        return imageRepository.getImageById(nasId, profileId, imageId)
    }
}
