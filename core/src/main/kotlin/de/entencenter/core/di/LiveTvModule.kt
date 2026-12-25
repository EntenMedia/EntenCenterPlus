package de.entencenter.core.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.entencenter.core.data.livetv.local.dao.ChannelDao
import de.entencenter.core.data.livetv.local.dao.CustomPlaylistDao
import de.entencenter.core.data.livetv.local.dao.ProgramDao
import de.entencenter.core.data.livetv.local.database.LiveTvDatabase
import de.entencenter.core.data.livetv.local.database.LiveTvMigrationHelper
import de.entencenter.core.data.livetv.model.ProviderRegistry
import de.entencenter.core.data.livetv.parser.M3uLiveParser
import de.entencenter.core.data.livetv.parser.XmltvParser
import de.entencenter.core.data.livetv.provider.ArdChannelProvider
import de.entencenter.core.data.livetv.provider.JoynChannelProvider
import de.entencenter.core.data.livetv.provider.M3uChannelProvider
import de.entencenter.core.data.livetv.provider.PlutoTvChannelProvider
import de.entencenter.core.data.livetv.provider.XiaomiTvPlusChannelProvider
import de.entencenter.core.data.livetv.provider.ZattooChannelProvider
import de.entencenter.core.data.livetv.provider.ZdfChannelProvider
import de.entencenter.core.data.livetv.repository.EpgRepository
import de.entencenter.core.data.livetv.repository.EpgRepositoryImpl
import de.entencenter.core.data.livetv.repository.LiveTvRepository
import de.entencenter.core.data.livetv.repository.LiveTvRepositoryImpl
import de.entencenter.core.domain.usecase.AddCustomPlaylistUseCase
import de.entencenter.core.domain.usecase.LoadChannelsUseCase
import de.entencenter.core.domain.usecase.LoadProgramUseCase
import de.entencenter.core.domain.usecase.ReorderChannelsUseCase
import de.entencenter.core.domain.usecase.RemoveCustomPlaylistUseCase
import de.entencenter.core.domain.usecase.ResolveStreamUseCase
import de.entencenter.core.domain.usecase.ToggleChannelHiddenUseCase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LiveTvModule {

    @Provides
    @Singleton
    fun provideLiveTvDatabase(
        @ApplicationContext context: Context
    ): LiveTvDatabase {
        return Room.databaseBuilder(
            context.applicationContext,
            LiveTvDatabase::class.java,
            "entencenter_livetv.db"
        )
        .addMigrations(*LiveTvMigrationHelper.MIGRATIONS)
        .setJournalMode(RoomDatabase.JournalMode.WAL)
        .fallbackToDestructiveMigrationOnDowngrade()
        .build()
    }

    @Provides
    @Singleton
    fun provideChannelDao(database: LiveTvDatabase): ChannelDao = database.channelDao()

    @Provides
    @Singleton
    fun provideProgramDao(database: LiveTvDatabase): ProgramDao = database.programDao()

    @Provides
    @Singleton
    fun provideCustomPlaylistDao(database: LiveTvDatabase): CustomPlaylistDao =
        database.customPlaylistDao()

    @Provides
    @Singleton
    fun provideXmltvParser(): XmltvParser = XmltvParser()

    @Provides
    @Singleton
    fun provideM3uLiveParser(): M3uLiveParser = M3uLiveParser()

    @Provides
    @Singleton
    fun provideLiveTvRepository(
        channelDao: ChannelDao,
        programDao: ProgramDao,
        customPlaylistDao: CustomPlaylistDao,
        registry: ProviderRegistry,
        xmltvParser: XmltvParser,
        m3uLiveParser: M3uLiveParser
    ): LiveTvRepository {
        return LiveTvRepositoryImpl(
            channelDao = channelDao,
            programDao = programDao,
            customPlaylistDao = customPlaylistDao,
            providerRegistry = registry,
            xmltvParser = xmltvParser,
            m3uLiveParser = m3uLiveParser
        )
    }

    @Provides
    @Singleton
    fun provideEpgRepository(
        channelDao: ChannelDao,
        programDao: ProgramDao,
        registry: ProviderRegistry,
        xmltvParser: XmltvParser
    ): EpgRepository {
        return EpgRepositoryImpl(
            channelDao = channelDao,
            programDao = programDao,
            providerRegistry = registry,
            xmltvParser = xmltvParser
        )
    }

    @Provides
    @Singleton
    fun provideLoadChannelsUseCase(repository: LiveTvRepository): LoadChannelsUseCase =
        LoadChannelsUseCase(repository)

    @Provides
    @Singleton
    fun provideLoadProgramUseCase(repository: EpgRepository): LoadProgramUseCase =
        LoadProgramUseCase(repository)

    @Provides
    @Singleton
    fun provideResolveStreamUseCase(repository: LiveTvRepository): ResolveStreamUseCase =
        ResolveStreamUseCase(repository)

    @Provides
    @Singleton
    fun provideAddCustomPlaylistUseCase(customPlaylistDao: CustomPlaylistDao): AddCustomPlaylistUseCase =
        AddCustomPlaylistUseCase(customPlaylistDao)

    @Provides
    @Singleton
    fun provideRemoveCustomPlaylistUseCase(repository: LiveTvRepository): RemoveCustomPlaylistUseCase =
        RemoveCustomPlaylistUseCase(repository)

    @Provides
    @Singleton
    fun provideToggleChannelHiddenUseCase(repository: LiveTvRepository): ToggleChannelHiddenUseCase =
        ToggleChannelHiddenUseCase(repository)

    @Provides
    @Singleton
    fun provideReorderChannelsUseCase(repository: LiveTvRepository): ReorderChannelsUseCase =
        ReorderChannelsUseCase(repository)
}
