package de.entencenter.core.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker.Result
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

const val PLAYBACK_SYNC_WORKER_TAG = "PlaybackSyncWorker"
const val INPUT_NAS_ID = "nas_id"
const val INPUT_PROFILE_ID = "profile_id"
const val INPUT_SYNC_QUEUE = "sync_queue"
const val INPUT_SYNC_POSITIONS = "sync_positions"

enum class SyncDataType {
    PLAYBACK, QUEUE, POSITIONS, METADATA, LIBRARY
}

data class SyncRequest(
    val nasId: String,
    val profileId: String,
    val dataType: SyncDataType,
    val syncQueue: Boolean,
    val syncPositions: Boolean
) {
    companion object {
        fun create(
            nasId: String,
            profileId: String,
            dataType: SyncDataType,
            syncQueue: Boolean,
            syncPositions: Boolean
        ): SyncRequest =
            SyncRequest(nasId, profileId, dataType, syncQueue, syncPositions)
    }
}

data class SyncResult(
    val success: Boolean,
    val conflicts: List<String> = emptyList(),
    val errorMessage: String? = null,
    val isTransient: Boolean = false
)

data class SyncMetadata(
    val id: String,
    val nasId: String,
    val profileId: String,
    val dataType: SyncDataType,
    val success: Boolean,
    val conflictCount: Int,
    val lastSyncAt: Long,
    val errorMessage: String?
)

interface SyncRepository {
    suspend fun performSync(request: SyncRequest): SyncResult
}

class DefaultSyncRepository : SyncRepository {
    override suspend fun performSync(request: SyncRequest): SyncResult {
        return SyncResult(success = true)
    }
}

interface SyncMetadataRepository {
    suspend fun save(metadata: SyncMetadata)
}

class DefaultSyncMetadataRepository : SyncMetadataRepository {
    private val metadata = mutableListOf<SyncMetadata>()

    override suspend fun save(metadata: SyncMetadata) {
        metadata.add(metadata)
    }
}

class PlaybackSyncWorker @Inject constructor(
    @Assisted private val appContext: Context,
    @Assisted private val workerParams: WorkerParameters,
    private val syncRepository: SyncRepository,
    private val syncMetadataRepository: SyncMetadataRepository
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val nasId = inputData.getString(INPUT_NAS_ID) ?: return Result.failure()
        val profileId = inputData.getString(INPUT_PROFILE_ID) ?: return Result.failure()
        val syncQueue = inputData.getBoolean(INPUT_SYNC_QUEUE, true)
        val syncPositions = inputData.getBoolean(INPUT_SYNC_POSITIONS, true)

        return withContext(Dispatchers.Default) {
            try {
                val request = SyncRequest.create(
                    nasId = nasId,
                    profileId = profileId,
                    dataType = SyncDataType.PLAYBACK,
                    syncQueue = syncQueue,
                    syncPositions = syncPositions
                )

                val syncResult = syncRepository.performSync(request)

                val metadata = SyncMetadata(
                    id = UUID.randomUUID().toString(),
                    nasId = nasId,
                    profileId = profileId,
                    dataType = SyncDataType.PLAYBACK,
                    success = syncResult.success,
                    conflictCount = syncResult.conflicts.size,
                    lastSyncAt = System.currentTimeMillis(),
                    errorMessage = if (syncResult.success) null else syncResult.errorMessage
                )
                syncMetadataRepository.save(metadata)

                if (syncResult.success && syncResult.conflicts.isEmpty()) {
                    Result.success()
                } else if (!syncResult.success && syncResult.isTransient) {
                    Result.retry()
                } else {
                    Result.failure()
                }
            } catch (e: Exception) {
                Result.retry()
            }
        }
    }

    companion object {
        fun enqueue(
            workManager: WorkManager,
            nasId: String,
            profileId: String,
            syncQueue: Boolean = true,
            syncPositions: Boolean = true,
            existingWorkPolicy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE
        ) {
            val workName = "playback_sync_$nasId_$profileId"
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<PlaybackSyncWorker>()
                .setInputData(
                    Data.Builder()
                        .putString(INPUT_NAS_ID, nasId)
                        .putString(INPUT_PROFILE_ID, profileId)
                        .putBoolean(INPUT_SYNC_QUEUE, syncQueue)
                        .putBoolean(INPUT_SYNC_POSITIONS, syncPositions)
                        .build()
                )
                .addTag(PLAYBACK_SYNC_WORKER_TAG)
                .setConstraints(constraints)
                .build()

            workManager.enqueueUniqueWork(workName, existingWorkPolicy, request)
        }
    }
}
