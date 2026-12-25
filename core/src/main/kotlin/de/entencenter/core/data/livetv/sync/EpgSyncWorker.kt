package de.entencenter.core.data.livetv.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Result
import androidx.work.Result.failure
import androidx.work.Result.success
import androidx.work.WorkerParameters
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.ChannelProvider
import de.entencenter.core.data.livetv.model.Program
import de.entencenter.core.data.livetv.model.ProviderRegistry
import de.entencenter.core.data.livetv.parser.XmltvParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.TimeUnit

interface EpgRepository {
    fun isProviderAuthenticated(providerId: String): Boolean
    fun savePrograms(channelId: String, programs: List<Program>): Int
    fun getConfiguredXmltvUrls(): List<String>
    fun recordEpgSyncRun(programCount: Int)
}

class EpgSyncWorker(
    context: Context,
    workerParams: WorkerParameters,
    private val epgRepository: EpgRepository,
    private val providerRegistry: ProviderRegistry,
    private val xmltvParser: XmltvParser
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        return withContext(Dispatchers.IO) {
            try {
                syncAllEpg()
                success()
            } catch (e: Exception) {
                failure()
            }
        }
    }

    private suspend fun syncAllEpg() {
        val providers = providerRegistry.allProviders
        var totalPrograms = 0

        val now = System.currentTimeMillis()
        val from = now
        val to = now + TimeUnit.DAYS.toMillis(7)

        for (provider in providers) {
            try {
                if (provider.requiresLogin && !epgRepository.isProviderAuthenticated(provider.id)) {
                    continue
                }

                val channels: List<Channel> = provider.loadChannels()
                for (channel in channels) {
                    if (channel.isHidden) {
                        continue
                    }

                    val programs: List<Program> = provider.loadEpg(channel.id, from, to)
                    if (programs.isNotEmpty()) {
                        totalPrograms += epgRepository.savePrograms(channel.id, programs)
                    }
                }
            } catch (e: Exception) {
                continue
            }
        }

        val xmltvUrls = epgRepository.getConfiguredXmltvUrls()
        for (xmltvUrl in xmltvUrls) {
            try {
                val programs: List<Program> = xmltvParser.parseString(xmltvUrl)
                val programsByChannel = programs.groupBy { it.channelId }
                for ((channelId, channelPrograms) in programsByChannel) {
                    if (channelPrograms.isNotEmpty()) {
                        totalPrograms += epgRepository.savePrograms(channelId, channelPrograms)
                    }
                }
            } catch (e: IOException) {
                continue
            } catch (e: Exception) {
                continue
            }
        }

        epgRepository.recordEpgSyncRun(totalPrograms)
    }
}
