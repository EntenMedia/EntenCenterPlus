package de.entencenter.core.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.entencenter.core.data.local.dao.ContinueWatchingDao
import de.entencenter.core.data.local.dao.HiddenTitleDao
import de.entencenter.core.data.local.dao.WatchlistDao
import de.entencenter.core.data.local.database.MediaDatabase
import de.entencenter.core.data.local.database.typeconverters.DocumentTypeConverter
import de.entencenter.core.data.local.database.typeconverters.FskRatingTypeConverter
import de.entencenter.core.data.local.database.typeconverters.GenreTypeConverter
import de.entencenter.core.data.local.database.typeconverters.ImageTypeConverter
import de.entencenter.core.data.local.database.typeconverters.MediaMetadataTypeConverter
import de.entencenter.core.data.local.database.typeconverters.NasCredentialTypeConverter
import de.entencenter.core.data.image.CoverLoader
import de.entencenter.core.data.image.ImageCacheManager
import de.entencenter.core.data.repository.ContinueWatchingRepository
import de.entencenter.core.data.repository.ContinueWatchingRepositoryImpl
import de.entencenter.core.data.repository.HiddenContentRepository
import de.entencenter.core.data.repository.HiddenContentRepositoryImpl
import de.entencenter.core.data.repository.MediaLibraryRepository
import de.entencenter.core.data.repository.MediaLibraryRepositoryImpl
import de.entencenter.core.data.repository.RatingRepository
import de.entencenter.core.data.repository.RatingRepositoryImpl
import de.entencenter.core.data.repository.WatchlistRepository
import de.entencenter.core.data.repository.WatchlistRepositoryImpl
import de.entencenter.core.domain.usecase.AddToWatchlistUseCase
import de.entencenter.core.domain.usecase.FilterMediaUseCase
import de.entencenter.core.domain.usecase.GetMediaItemsUseCase
import de.entencenter.core.domain.usecase.HideTitleUseCase
import de.entencenter.core.domain.usecase.MarkSeenUseCase
import de.entencenter.core.domain.usecase.RateMediaUseCase
import de.entencenter.core.domain.usecase.SearchMediaUseCase
import de.entencenter.core.domain.usecase.SortMediaUseCase
import de.entencenter.core.domain.usecase.UpdateContinueWatchingUseCase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class MediaRepositoryModule {

    @Binds
    abstract fun bindMediaLibraryRepository(implementation: MediaLibraryRepositoryImpl): MediaLibraryRepository

    @Binds
    abstract fun bindWatchlistRepository(implementation: WatchlistRepositoryImpl): WatchlistRepository

    @Binds
    abstract fun bindHiddenContentRepository(implementation: HiddenContentRepositoryImpl): HiddenContentRepository

    @Binds
    abstract fun bindContinueWatchingRepository(implementation: ContinueWatchingRepositoryImpl): ContinueWatchingRepository

    @Binds
    abstract fun bindRatingRepository(implementation: RatingRepositoryImpl): RatingRepository
}

@Module
@InstallIn(SingletonComponent::class)
object MediaModule {

    @Provides
    @Singleton
    fun provideMediaDatabase(@ApplicationContext context: Context): MediaDatabase {
        return Room.databaseBuilder(
            context,
            MediaDatabase::class.java,
            "entencenter_media.db"
        )
        .addTypeConverter(GenreTypeConverter())
        .addTypeConverter(MediaMetadataTypeConverter())
        .addTypeConverter(DocumentTypeConverter())
        .addTypeConverter(FskRatingTypeConverter())
        .addTypeConverter(ImageTypeConverter())
        .addTypeConverter(NasCredentialTypeConverter())
        .setJournalMode(RoomDatabase.JournalMode.WAL)
        .build()
    }

    @Provides
    @Singleton
    fun provideWatchlistDao(database: MediaDatabase): WatchlistDao =
        database.watchlistDao()

    @Provides
    @Singleton
    fun provideHiddenTitleDao(database: MediaDatabase): HiddenTitleDao =
        database.hiddenTitleDao()

    @Provides
    @Singleton
    fun provideContinueWatchingDao(database: MediaDatabase): ContinueWatchingDao =
        database.continueWatchingDao()

    @Provides
    @Singleton
    fun provideCoverLoader(@ApplicationContext context: Context): CoverLoader =
        CoverLoader(context)

    @Provides
    @Singleton
    fun provideImageCacheManager(@ApplicationContext context: Context): ImageCacheManager =
        ImageCacheManager(context)

    @Provides
    @Singleton
    fun provideGetMediaItemsUseCase(repository: MediaLibraryRepository): GetMediaItemsUseCase =
        GetMediaItemsUseCase(repository)

    @Provides
    @Singleton
    fun provideSearchMediaUseCase(repository: MediaLibraryRepository): SearchMediaUseCase =
        SearchMediaUseCase(repository)

    @Provides
    @Singleton
    fun provideFilterMediaUseCase(): FilterMediaUseCase =
        FilterMediaUseCase()

    @Provides
    @Singleton
    fun provideSortMediaUseCase(): SortMediaUseCase =
        SortMediaUseCase()

    @Provides
    @Singleton
    fun provideMarkSeenUseCase(
        mediaLibraryRepository: MediaLibraryRepository,
        continueWatchingRepository: ContinueWatchingRepository
    ): MarkSeenUseCase =
        MarkSeenUseCase(mediaLibraryRepository, continueWatchingRepository)

    @Provides
    @Singleton
    fun provideRateMediaUseCase(ratingRepository: RatingRepository): RateMediaUseCase =
        RateMediaUseCase(ratingRepository)

    @Provides
    @Singleton
    fun provideAddToWatchlistUseCase(repository: WatchlistRepository): AddToWatchlistUseCase =
        AddToWatchlistUseCase(repository)

    @Provides
    @Singleton
    fun provideHideTitleUseCase(repository: HiddenContentRepository): HideTitleUseCase =
        HideTitleUseCase(repository)

    @Provides
    @Singleton
    fun provideUpdateContinueWatchingUseCase(
        repository: ContinueWatchingRepository
    ): UpdateContinueWatchingUseCase =
        UpdateContinueWatchingUseCase(repository)
}
