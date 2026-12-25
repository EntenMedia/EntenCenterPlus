package de.entencenter.core.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import de.entencenter.core.data.local.LocalCacheManager
import de.entencenter.core.data.repository.DocumentRepository
import de.entencenter.core.data.repository.ImageRepository
import de.entencenter.core.data.repository.MediaRepository
import de.entencenter.core.domain.usecase.GenerateThumbnailUseCase
import de.entencenter.core.domain.usecase.LoadDocumentsUseCase
import de.entencenter.core.domain.usecase.LoadGalleryImagesUseCase
import de.entencenter.core.domain.usecase.OpenDocumentUseCase
import de.entencenter.core.domain.usecase.StartSlideshowUseCase
import de.entencenter.core.domain.usecase.ThumbnailImageSource

@Module
@InstallIn(SingletonComponent::class)
object PreviewModule {

    @Provides
    fun provideCoroutineDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @Provides
    @Singleton
    fun provideCoroutineScope(dispatcher: CoroutineDispatcher): CoroutineScope =
        CoroutineScope(dispatcher + SupervisorJob())

    @Provides
    fun provideLoadGalleryImagesUseCase(
        imageRepository: ImageRepository
    ): LoadGalleryImagesUseCase = LoadGalleryImagesUseCase(imageRepository)

    @Provides
    fun provideLoadDocumentsUseCase(
        documentRepository: DocumentRepository
    ): LoadDocumentsUseCase = LoadDocumentsUseCase(documentRepository)

    @Provides
    fun provideStartSlideshowUseCase(
        coroutineScope: CoroutineScope
    ): StartSlideshowUseCase = StartSlideshowUseCase(coroutineScope)

    @Provides
    fun provideOpenDocumentUseCase(
        mediaRepository: MediaRepository
    ): OpenDocumentUseCase = OpenDocumentUseCase(mediaRepository)

    @Provides
    fun provideGenerateThumbnailUseCase(
        localCacheManager: LocalCacheManager,
        thumbnailImageSource: ThumbnailImageSource,
        dispatcher: CoroutineDispatcher
    ): GenerateThumbnailUseCase = GenerateThumbnailUseCase(
        localCacheManager,
        thumbnailImageSource,
        dispatcher
    )
}
