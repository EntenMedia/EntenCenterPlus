package de.entencenter.core.data.livetv.sync

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Result
import androidx.work.WorkerParameters
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.ChannelProvider
import de.entencenter.core.data.livetv.model.ProviderRegistry
import de.entencenter.core.data.livetv.repository.LiveTvRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltWorker
class ChannelSyncWorker @Inject constructor(
    context: Context,
    workerParams: WorkerParameters,
    private val providerRegistry: ProviderRegistry,
    private val liveTvRepository: LiveTvRepository
) : CoroutineWorker(context, workerParams) {

    private companion object {
        const val TAG = "ChannelSyncWorker"
    }

    override suspend fun doWork(): Result {
        return try {
            val providers = providerRegistry.getProviders()
            if (providers.isEmpty()) {
                Log.i(TAG, "Keine Live-TV-Anbieter registriert. Synchronisation übersprungen.")
                return Result.success()
            }

            var totalSynced = 0
            val failedProviders = mutableListOf<String>()

            for (provider in providers) {
                if (isCancelled) {
                    Log.w(TAG, "Synchronisation durch Abbruch beendet.")
                    return Result.failure()
                }

                try {
                    Log.d(TAG, "Starte Kanalsynchronisation für Anbieter: ${provider.displayName} (${provider.id})")

                    val channels: List<Channel> = withContext(Dispatchers.IO) {
                        provider.loadChannels()
                    }

                    withContext(Dispatchers.IO) {
                        liveTvRepository.saveChannels(channels)
                    }

                    totalSynced += channels.size
                    Log.i(TAG, "${channels.size} Kanäle von ${provider.displayName} synchronisiert.")
                } catch (e: Exception) {
                    val errorMessage = "${provider.displayName}: ${e.message ?: e.javaClass.simpleName}"
                    Log.e(TAG, "Fehler beim Synchronisieren von ${provider.displayName}", e)
                    failedProviders.add(errorMessage)
                }
            }

            if (isCancelled) {
                return Result.failure()
            }

            if (failedProviders.isEmpty()) {
                Log.i(TAG, "Kanalsynchronisation erfolgreich abgeschlossen. Insgesamt $totalSynced Kanäle.")
                return Result.success()
            } else {
                Log.w(TAG, "Kanalsynchronisation mit Fehlern abgeschlossen. $totalSynced Kanäle synchronisiert, ${failedProviders.size} Anbieter fehlgeschlagen.")
                return Result.success()
            }
        } catch (e: CancellationException) {
            Log.w(TAG, "Synchronisation abgebrochen.", e)
            return Result.failure()
        } catch (e: Exception) {
            Log.e(TAG, "Unerwarteter Fehler bei der Kanalsynchronisation.", e)
            return Result.failure()
        }
    }
}
