package de.entencenter.core.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.entencenter.core.data.local.dao.MediaMetadataDao
import de.entencenter.core.data.local.database.MediaDatabase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object MetadataModule {

    @Provides
    @Singleton
    fun provideMediaMetadataDao(database: MediaDatabase): MediaMetadataDao {
        return database.mediaMetadataDao()
    }
}
