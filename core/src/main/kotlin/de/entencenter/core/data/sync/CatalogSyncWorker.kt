package de.entencenter.core.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import de.entencenter.core.data.local.dao.SyncMetadataDao
import de.entencenter.core.data.model.SyncMetadata
import de.entencenter.core.data.model.SyncResult
import de.entencenter.core.data.repository.SyncRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@HiltWorker
class CatalogSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val syncRepository: SyncRepository,
    private val syncMetadataDao: SyncMetadataDao
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): ListenableWorker.Result {
        val nasId = inputData.getString(KEY_NAS_ID) ?: return ListenableWorker.Result.failure()
        val profileId = inputData.getString(KEY_PROFILE_ID) ?: return ListenableWorker.Result.failure()

        return try {
            val syncResult = withContext(Dispatchers.Default) {
                syncRepository.syncCatalog(nasId, profileId)
            }

            when (syncResult.status) {
                SyncResult.Status.SUCCESS -> {
                    persistSyncMetadata(nasId, profileId, syncResult.syncedItemCount, null)
                    ListenableWorker.Result.success()
                }
                SyncResult.Status.TRANSIENT_ERROR -> {
                    persistSyncMetadata(nasId, profileId, syncResult.syncedItemCount, syncResult.error?.message)
                    ListenableWorker.Result.retry()
                }
                SyncResult.Status.PERMANENT_ERROR -> {
                    persistSyncMetadata(nasId, profileId, syncResult.syncedItemCount, syncResult.error?.message)
                    ListenableWorker.Result.failure()
                }
                SyncResult.Status.CONFLICT -> {
                    persistSyncMetadata(nasId, profileId, syncResult.syncedItemCount, syncResult.error?.message)
                    ListenableWorker.Result.failure()
                }
            }
        } catch (e: Exception) {
            persistSyncMetadata(nasId, profileId, 0, e.message)
            ListenableWorker.Result.retry()
        }
    }

    private suspend fun persistSyncMetadata(
        nasId: String,
        profileId: String,
        itemCount: Int,
        errorMessage: String?
    ) {
        val metadata = SyncMetadata(
            nasId = nasId,
            profileId = profileId,
            lastSyncTimestamp = System.currentTimeMillis(),
            lastStatus = if (errorMessage == null) "SUCCESS" else "ERROR",
            syncedItemCount = itemCount,
            lastErrorMessage = errorMessage
        )
        syncMetadataDao.upsert(metadata)
    }

    companion object {
        private const val KEY_NAS_ID = "nas_id"
        private const val KEY_PROFILE_ID = "profile_id"
    }
}
