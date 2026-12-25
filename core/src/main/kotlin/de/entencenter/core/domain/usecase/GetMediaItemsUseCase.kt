package de.entencenter.core.domain.usecase

import de.entencenter.core.data.model.FilterCriteria
import de.entencenter.core.data.model.MediaCategory
import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.repository.MediaLibraryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject

data class GetMediaItemsParams(
    val category: MediaCategory,
    val criteria: FilterCriteria = FilterCriteria()
)

class GetMediaItemsUseCase @Inject constructor(
    private val mediaLibraryRepository: MediaLibraryRepository
) {

    suspend fun invoke(params: GetMediaItemsParams): List<MediaItem> =
        mediaLibraryRepository.getMediaItems(params.category, params.criteria).first()

    fun observe(params: GetMediaItemsParams): Flow<List<MediaItem>> =
        mediaLibraryRepository.getMediaItems(params.category, params.criteria)

    suspend fun getAll(category: MediaCategory): List<MediaItem> =
        invoke(GetMediaItemsParams(category = category))

    fun observeAll(category: MediaCategory): Flow<List<MediaItem>> =
        observe(GetMediaItemsParams(category = category))
}
