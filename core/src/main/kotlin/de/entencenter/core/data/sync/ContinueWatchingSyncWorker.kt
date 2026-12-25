package de.entencenter.core.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker.Result
import androidx.work.WorkerParameters
import de.entencenter.core.data.local.dao.ContinueWatchingDao
import de.entencenter.core.data.local.dao.NasCredentialDao
import de.entencenter.core.data.model.ContinueWatchingEntry
import de.entencenter.core.data.model.NasCredential
import de.entencenter.core.data.repository.ContinueWatchingRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Assisted
import javax.inject.Inject

@HiltWorker
class ContinueWatchingSyncWorker @Inject constructor(
    @Assisted @ApplicationContext applicationContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val continueWatchingDao: ContinueWatchingDao,
    private val nasCredentialDao: NasCredentialDao,
    private val continueWatchingRepository: ContinueWatchingRepository
) : CoroutineWorker(applicationContext, workerParams) {

    override suspend fun doWork(): Result {
        return withContext(Dispatchers.IO) {
            val credentials = nasCredentialDao.findAll().first()
            val activeCredentials = credentials.filter { it.isActive }
            if (activeCredentials.isEmpty()) {
                Result.success()
            } else {
                var allSuccessful = true
                for (credential in activeCredentials) {
                    try {
                        synchronize(credential)
                    } catch (e: Exception) {
                        allSuccessful = false
                    }
                }
                if (allSuccessful) Result.success() else Result.failure()
            }
        }
    }

    private suspend fun synchronize(credential: NasCredential) {
        val nasId = credential.nasId
        val localEntries = continueWatchingDao.getAll()
        val remoteEntries = continueWatchingRepository.downloadEntries(nasId)
        val merged = mergeEntries(localEntries, remoteEntries)
        continueWatchingRepository.uploadEntries(nasId, merged)
        continueWatchingDao.insertAll(merged)
    }

    private suspend fun mergeEntries(
        local: List<ContinueWatchingEntry>,
        remote: List<ContinueWatchingEntry>
    ): List<ContinueWatchingEntry> {
        val byId = mutableMapOf<String, ContinueWatchingEntry>()
        for (entry in local) {
            byId[entry.id] = entry
        }
        for (entry in remote) {
            val existing = byId[entry.id]
            if (existing == null || entry.updatedAt > existing.updatedAt) {
                byId[entry.id] = entry
            }
        }
        return byId.values.toList()
    }
}
