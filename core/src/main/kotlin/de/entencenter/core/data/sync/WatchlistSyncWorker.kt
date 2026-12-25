package de.entencenter.core.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.Result
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import de.entencenter.core.data.local.dao.NasCredentialDao
import de.entencenter.core.data.local.dao.WatchlistDao
import de.entencenter.core.data.model.NasCredential
import de.entencenter.core.data.model.WatchlistItem
import de.entencenter.core.data.repository.NasRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.text.Charsets
import java.util.concurrent.TimeUnit

class WatchlistSyncWorker @Inject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val watchlistDao: WatchlistDao,
    private val nasCredentialDao: NasCredentialDao,
    private val nasRepository: NasRepository
) : CoroutineWorker(context, workerParams) {

    companion object {
        const val WORKER_NAME = "WatchlistSyncWorker"
        const val KEY_PROFILE_ID = "profile_id"
        const val KEY_NAS_ID = "nas_id"
        const val SYNC_INTERVAL_MINUTES = 15L

        fun createRequest(profileId: String, nasId: String): OneTimeWorkRequest {
            return OneTimeWorkRequestBuilder<WatchlistSyncWorker>()
                .setInputData(
                    Data.Builder()
                        .putString(KEY_PROFILE_ID, profileId)
                        .putString(KEY_NAS_ID, nasId)
                        .build()
                )
                .build()
        }

        fun createPeriodicRequest(profileId: String, nasId: String): PeriodicWorkRequest {
            return PeriodicWorkRequestBuilder<WatchlistSyncWorker>(
                SYNC_INTERVAL_MINUTES,
                TimeUnit.MINUTES
            )
                .setInputData(
                    Data.Builder()
                        .putString(KEY_PROFILE_ID, profileId)
                        .putString(KEY_NAS_ID, nasId)
                        .build()
                )
                .build()
        }
    }

    override suspend fun doWork(): Result {
        val profileId = inputData.getString(KEY_PROFILE_ID) ?: return Result.failure()
        val nasId = inputData.getString(KEY_NAS_ID) ?: return Result.failure()

        return withContext(Dispatchers.Default) {
            try {
                syncWatchlist(profileId, nasId)
                Result.success()
            } catch (e: Exception) {
                Result.failure()
            }
        }
    }

    private suspend fun syncWatchlist(profileId: String, nasId: String) {
        val credential: NasCredential? = nasCredentialDao.findByUserAndNas(profileId, nasId)
            ?: nasCredentialDao.findAllByNas(nasId).firstOrNull()

        if (credential == null) {
            throw IllegalStateException("Keine NAS-Anmeldeinformationen für NAS $nasId gefunden")
        }

        val localItems = watchlistDao.getAllByProfile(profileId)

        val remotePath = "watchlist/watchlist_$profileId.json"
        val remoteBytes = nasRepository.downloadFile(nasId, remotePath)
        val remoteItems = if (remoteBytes.isNullOrEmpty()) {
            emptyList<WatchlistItem>()
        } else {
            val json = String(remoteBytes, Charsets.UTF_8)
            Json.decodeFromString<List<WatchlistItem>>(json)
        }

        val merged = mergeWatchlists(localItems, remoteItems)

        watchlistDao.deleteAllByProfile(profileId)
        watchlistDao.insertAll(merged)

        val mergedJson = Json.encodeToString(merged)
        nasRepository.uploadFile(nasId, remotePath, mergedJson.toByteArray(Charsets.UTF_8))
    }

    private fun mergeWatchlists(local: List<WatchlistItem>, remote: List<WatchlistItem>): List<WatchlistItem> {
        val byId = mutableMapOf<String, WatchlistItem>()
        for (item in local) {
            byId[item.id] = item
        }
        for (item in remote) {
            val existing = byId[item.id]
            if (existing == null || item.updatedAt >= existing.updatedAt) {
                byId[item.id] = item
            }
        }
        return byId.values.sortedByDescending { it.updatedAt }
    }
}
