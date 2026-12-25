package de.entencenter.core.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.entencenter.core.data.local.LocalCacheManager
import de.entencenter.core.data.local.dao.CachedMediaItemDao
import de.entencenter.core.data.local.dao.NasCredentialDao
import de.entencenter.core.data.local.dao.PlaybackPositionDao
import de.entencenter.core.data.local.dao.PlayQueueDao
import de.entencenter.core.data.local.dao.SyncMetadataDao
import de.entencenter.core.data.local.dao.UserProfileDao
import de.entencenter.core.data.local.dao.UserRatingDao
import de.entencenter.core.data.local.database.MediaDatabase
import de.entencenter.core.data.repository.AuthRepository
import de.entencenter.core.data.repository.CachedMediaRepository
import de.entencenter.core.data.repository.PlayQueueRepository
import de.entencenter.core.data.repository.PlaybackStateRepository
import de.entencenter.core.data.repository.RatingRepository
import de.entencenter.core.data.repository.SyncRepository
import de.entencenter.core.data.repository.UserProfileRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideMediaDatabase(@ApplicationContext context: Context): MediaDatabase {
        return MediaDatabase.getInstance(context)
    }

    @Provides
    @Singleton
    fun provideCachedMediaItemDao(database: MediaDatabase): CachedMediaItemDao =
        database.cachedMediaItemDao()

    @Provides
    @Singleton
    fun provideNasCredentialDao(database: MediaDatabase): NasCredentialDao =
        database.nasCredentialDao()

    @Provides
    @Singleton
    fun provideUserProfileDao(database: MediaDatabase): UserProfileDao =
        database.userProfileDao()

    @Provides
    @Singleton
    fun provideUserRatingDao(database: MediaDatabase): UserRatingDao =
        database.userRatingDao()

    @Provides
    @Singleton
    fun providePlayQueueDao(database: MediaDatabase): PlayQueueDao =
        database.playQueueDao()

    @Provides
    @Singleton
    fun providePlaybackPositionDao(database: MediaDatabase): PlaybackPositionDao =
        database.playbackPositionDao()

    @Provides
    @Singleton
    fun provideSyncMetadataDao(database: MediaDatabase): SyncMetadataDao =
        database.syncMetadataDao()

    @Provides
    @Singleton
    fun provideCachedMediaRepository(dao: CachedMediaItemDao): CachedMediaRepository {
        return CachedMediaRepository(dao)
    }

    @Provides
    @Singleton
    fun provideRatingRepository(dao: UserRatingDao): RatingRepository {
        return RatingRepository(dao)
    }

    @Provides
    @Singleton
    fun providePlayQueueRepository(dao: PlayQueueDao): PlayQueueRepository {
        return PlayQueueRepository(dao)
    }

    @Provides
    @Singleton
    fun providePlaybackStateRepository(dao: PlaybackPositionDao): PlaybackStateRepository {
        return PlaybackStateRepository(dao)
    }

    @Provides
    @Singleton
    fun provideSyncRepository(syncMetadataDao: SyncMetadataDao): SyncRepository {
        return SyncRepository(syncMetadataDao)
    }

    @Provides
    @Singleton
    fun provideAuthRepository(nasCredentialDao: NasCredentialDao): AuthRepository {
        return AuthRepository(nasCredentialDao)
    }

    @Provides
    @Singleton
    fun provideUserProfileRepository(userProfileDao: UserProfileDao): UserProfileRepository {
        return UserProfileRepository(userProfileDao)
    }

    @Provides
    @Singleton
    fun provideLocalCacheManager(
        @ApplicationContext context: Context,
        cachedMediaItemDao: CachedMediaItemDao,
        mediaDatabase: MediaDatabase
    ): LocalCacheManager {
        return LocalCacheManager.getInstance(context, cachedMediaItemDao, mediaDatabase)
    }
}
