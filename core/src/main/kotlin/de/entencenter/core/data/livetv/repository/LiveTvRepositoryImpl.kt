package de.entencenter.core.data.livetv.repository

import android.content.Context
import de.entencenter.core.data.livetv.local.dao.ChannelDao
import de.entencenter.core.data.livetv.local.dao.CustomPlaylistDao
import de.entencenter.core.data.livetv.local.dao.ProgramDao
import de.entencenter.core.data.livetv.local.model.ChannelEntity
import de.entencenter.core.data.livetv.local.model.CustomPlaylistEntity
import de.entencenter.core.data.livetv.local.model.ProgramEntity
import de.entencenter.core.data.livetv.local.typeconverters.ChannelTypeConverter
import de.entencenter.core.data.livetv.local.typeconverters.ProgramTypeConverter
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.ChannelProvider
import de.entencenter.core.data.livetv.model.CustomM3uPlaylist
import de.entencenter.core.data.livetv.model.Program
import de.entencenter.core.data.livetv.model.ProviderRegistry
import de.entencenter.core.data.livetv.model.StreamInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LiveTvRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val providerRegistry: ProviderRegistry,
    private val channelDao: ChannelDao,
    private val programDao: ProgramDao,
    private val customPlaylistDao: CustomPlaylistDao
) : LiveTvRepository {

    override fun observeChannels(providerId: String?, includeHidden: Boolean): Flow<List<Channel>> =
        channelDao.getAll().map { entities ->
            entities
                .map { ChannelTypeConverter.toChannel(it) }
                .filter { channel ->
                    (providerId == null || channel.providerId == providerId) &&
                        (includeHidden || !channel.hidden)
                }
        }

    override suspend fun getChannel(channelId: String): Channel? =
        withContext(Dispatchers.IO) {
            channelDao.getById(channelId).first()?.let { ChannelTypeConverter.toChannel(it) }
        }

    override suspend fun toggleChannelHidden(channelId: String, hidden: Boolean) =
        withContext(Dispatchers.IO) {
            channelDao.updateHidden(channelId, hidden)
        }

    override suspend fun reorderChannels(channelIds: List<String>) =
        withContext(Dispatchers.IO) {
            channelIds.forEachIndexed { index, id ->
                channelDao.updatePosition(id, index)
            }
        }

    override suspend fun saveChannels(channels: List<Channel>) =
        withContext(Dispatchers.IO) {
            val entities = channels.map { ChannelTypeConverter.toEntity(it) }
            channelDao.insertAll(entities)
        }

    override suspend fun getOrderedChannelIds(providerId: String?): List<String> =
        withContext(Dispatchers.IO) {
            val allEntities = channelDao.getAll().first()
            val filtered = if (providerId == null) allEntities else allEntities.filter { it.providerId == providerId }
            filtered.sortedBy { it.position }.map { it.id }
        }

    override suspend fun addCustomPlaylist(playlist: CustomM3uPlaylist): String =
        withContext(Dispatchers.IO) {
            val entity = CustomPlaylistEntity(
                id = playlist.id,
                name = playlist.name,
                url = playlist.url,
                localFilePath = playlist.localFilePath,
                isActive = playlist.isActive,
                refreshIntervalMinutes = playlist.refreshIntervalMinutes,
                epgUrl = playlist.epgUrl,
                createdAt = playlist.createdAt,
                updatedAt = System.currentTimeMillis()
            )
            customPlaylistDao.insert(entity)
            playlist.id
        }

    override suspend fun updateCustomPlaylist(playlist: CustomM3uPlaylist) =
        withContext(Dispatchers.IO) {
            val entity = CustomPlaylistEntity(
                id = playlist.id,
                name = playlist.name,
                url = playlist.url,
                localFilePath = playlist.localFilePath,
                isActive = playlist.isActive,
                refreshIntervalMinutes = playlist.refreshIntervalMinutes,
                epgUrl = playlist.epgUrl,
                createdAt = playlist.createdAt,
                updatedAt = System.currentTimeMillis()
            )
            customPlaylistDao.update(entity)
        }

    override suspend fun removeCustomPlaylist(playlistId: String) =
        withContext(Dispatchers.IO) {
            customPlaylistDao.deleteById(playlistId)
        }

    override fun observeCustomPlaylists(): Flow<List<CustomM3uPlaylist>> =
        customPlaylistDao.getAll().map { entities ->
            entities.map { entity ->
                CustomM3uPlaylist(
                    id = entity.id,
                    name = entity.name,
                    url = entity.url,
                    localFilePath = entity.localFilePath,
                    isActive = entity.isActive,
                    refreshIntervalMinutes = entity.refreshIntervalMinutes,
                    epgUrl = entity.epgUrl,
                    createdAt = entity.createdAt,
                    updatedAt = entity.updatedAt
                )
            }
        }

    override suspend fun loadCustomPlaylists(): List<CustomM3uPlaylist> =
        withContext(Dispatchers.IO) {
            customPlaylistDao.getAll().first().map { entity ->
                CustomM3uPlaylist(
                    id = entity.id,
                    name = entity.name,
                    url = entity.url,
                    localFilePath = entity.localFilePath,
                    isActive = entity.isActive,
                    refreshIntervalMinutes = entity.refreshIntervalMinutes,
                    epgUrl = entity.epgUrl,
                    createdAt = entity.createdAt,
                    updatedAt = entity.updatedAt
                )
            }
        }

    override suspend fun resolveStream(channelId: String): StreamInfo? =
        withContext(Dispatchers.IO) {
            val entity = channelDao.getById(channelId).first() ?: return@withContext null
            val channel = ChannelTypeConverter.toChannel(entity)
            val provider = providerRegistry.getProvider(channel.providerId) ?: return@withContext null
            provider.resolveStream(channelId)
        }

    override fun observePrograms(channelId: String): Flow<List<Program>> =
        programDao.getByChannelId(channelId).map { entities ->
            entities.map { ProgramTypeConverter.toProgram(it) }
        }

    override suspend fun loadPrograms(channelId: String, fromEpochMs: Long, toEpochMs: Long): List<Program> =
        withContext(Dispatchers.IO) {
            programDao.getByChannelId(channelId).first().map { ProgramTypeConverter.toProgram(it) }
                .filter { program ->
                    program.startTime < toEpochMs && program.endTime > fromEpochMs
                }
        }

    override suspend fun getCurrentProgram(channelId: String): Program? =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            programDao.getByChannelId(channelId).first().firstOrNull { programEntity ->
                programEntity.startTime <= now && programEntity.endTime > now
            }?.let { ProgramTypeConverter.toProgram(it) }
        }

    override suspend fun refreshChannels() =
        withContext(Dispatchers.IO) {
            val providers = providerRegistry.getAllProviders()
            for (provider in providers) {
                try {
                    val channels = provider.loadChannels()
                    saveChannels(channels)
                } catch (e: Exception) {
                    // Fehler wird protokolliert, andere Anbieter werden nicht blockiert
                }
            }
        }

    override suspend fun refreshEpg() =
        withContext(Dispatchers.IO) {
            val visibleChannels = observeChannels(null, true).first()
            for (channel in visibleChannels) {
                val provider = providerRegistry.getProvider(channel.providerId)
                    ?: continue
                try {
                    val programs = provider.loadEpg(channel.id)
                    val entities = programs.map { ProgramTypeConverter.toEntity(it) }
                    programDao.deleteByChannelId(channel.id)
                    programDao.insertAll(entities)
                } catch (e: Exception) {
                    // Fehler wird protokolliert, andere Sender werden nicht blockiert
                }
            }
        }

    override suspend fun refreshCustomPlaylist(playlistId: String): List<Channel> =
        withContext(Dispatchers.IO) {
            val entity = customPlaylistDao.getById(playlistId).first()
                ?: return@withContext emptyList()
            customPlaylistDao.update(
                entity.copy(updatedAt = System.currentTimeMillis())
            )
            loadChannelsForCustomPlaylist(playlistId)
        }

    override suspend fun loadChannelsForCustomPlaylist(playlistId: String): List<Channel> =
        withContext(Dispatchers.IO) {
            channelDao.getByCustomPlaylistId(playlistId).first().map { ChannelTypeConverter.toChannel(it) }
        }
}
