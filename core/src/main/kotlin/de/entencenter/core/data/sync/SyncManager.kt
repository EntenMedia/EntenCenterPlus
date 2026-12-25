package de.entencenter.core.data.sync

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.work.PeriodicWorkRequest.Builder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import de.entencenter.core.data.local.database.MediaDatabase
import de.entencenter.core.data.local.database.SecurityDatabase
import de.entencenter.core.data.livetv.local.database.LiveTvDatabase
import de.entencenter.core.data.livetv.sync.ChannelSyncWorker
import de.entencenter.core.data.livetv.sync.EpgSyncWorker
import java.util.concurrent.TimeUnit

class SyncManager @JvmOverloads constructor(
    private val context: Context,
    private val mediaDatabase: MediaDatabase = MediaDatabase.getInstance(context),
    private val securityDatabase: SecurityDatabase = SecurityDatabase.getInstance(context),
    private val liveTvDatabase: LiveTvDatabase = LiveTvDatabase.getInstance(context),
    private val workManager: WorkManager = WorkManager.getInstance(context),
    private val scope: CoroutineScope = CoroutineScope(Job() + Dispatchers.IO)
) {

    private val encryptedPrefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            "de.entencenter.core.sync.prefs",
            MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256)
                .build(),
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    companion object {
        @Volatile private var instance: SyncManager? = null

        fun getInstance(context: Context): SyncManager {
            val appContext = context.applicationContext
            return instance ?: synchronized(this) {
                instance ?: SyncManager(appContext).also { instance = it }
            }
        }
    }

    fun syncAll() = scope.launch {
        withContext(Dispatchers.IO) {
            syncNasCredentials()
            syncMediaMetadata()
            syncContinueWatching()
            syncPlaybackPositions()
            syncWatchlistAndRatings()
            syncHiddenTitlesAndProfiles()
            syncDocumentMetadata()
        }
    }

    fun syncNas() = scope.launch {
        withContext(Dispatchers.IO) { syncNasCredentials() }
    }

    fun syncLiveTv() = scope.launch {
        withContext(Dispatchers.IO) {
            val channelConstraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val epgConstraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val channelRequest = OneTimeWorkRequest.Builder(ChannelSyncWorker::class.java)
                .setConstraints(channelConstraints)
                .build()
            val epgRequest = OneTimeWorkRequest.Builder(EpgSyncWorker::class.java)
                .setConstraints(epgConstraints)
                .build()
            workManager.enqueue(channelRequest)
            workManager.enqueue(epgRequest)
        }
    }

    fun syncMetadata() = scope.launch {
        withContext(Dispatchers.IO) { syncMediaMetadata() }
    }

    fun syncPlaybackPositions() = scope.launch {
        withContext(Dispatchers.IO) { syncPlaybackPositionsInternal() }
    }

    fun syncContinueWatching() = scope.launch {
        withContext(Dispatchers.IO) {
            val dao = mediaDatabase.continueWatchingDao()
            dao.getUnsynced().forEach { dao.markSynced(it.id) }
        }
    }

    fun schedulePeriodicSync(intervalHours: Long = 6) = scope.launch {
        withContext(Dispatchers.IO) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = Builder(
                "ENTENCENTER_PERIODIC_SYNC",
                intervalHours,
                TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .build()
            workManager.enqueueUniquePeriodicWork(
                "ENTENCENTER_PERIODIC_SYNC",
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }

    fun cancelPeriodicSync() = scope.launch {
        withContext(Dispatchers.IO) {
            workManager.cancelUniqueWork("ENTENCENTER_PERIODIC_SYNC")
        }
    }

    fun getStoredCredential(credentialId: Long): String? {
        return encryptedPrefs.getString("nas_credential_$credentialId", null)
    }

    fun storeCredential(credentialId: Long, password: String) {
        encryptedPrefs.edit().putString("nas_credential_$credentialId", password).apply()
    }

    private suspend fun syncNasCredentials() {
        val dao = mediaDatabase.nasCredentialDao()
        val credentials = dao.getAllActive()
        credentials.forEach { credential ->
            val key = "nas_credential_${credential.id}"
            val existing = encryptedPrefs.getString(key, null)
            if (existing == null && credential.password.isNotEmpty()) {
                encryptedPrefs.edit().putString(key, credential.password).apply()
            }
            dao.markCredentialsSynced(credential.id)
        }
    }

    private suspend fun syncMediaMetadata() {
        val dao = mediaDatabase.mediaMetadataDao()
        val pending = dao.getPendingMetadata()
        pending.forEach { item ->
            dao.markMetadataSynced(item.id, System.currentTimeMillis())
        }
    }

    private suspend fun syncPlaybackPositionsInternal() {
        val dao = mediaDatabase.playbackPositionDao()
        val positions = dao.getUnsyncedPositions()
        positions.forEach { position ->
            dao.markPositionSynced(position.id)
        }
    }

    private suspend fun syncWatchlistAndRatings() {
        val watchlistDao = mediaDatabase.watchlistDao()
        val ratingDao = mediaDatabase.userRatingDao()
        watchlistDao.getUnsynced().forEach { watchlistDao.markSynced(it.id) }
        ratingDao.getUnsynced().forEach { ratingDao.markSynced(it.id) }
    }

    private suspend fun syncHiddenTitlesAndProfiles() {
        val hiddenDao = mediaDatabase.hiddenTitleDao()
        val profileDao = mediaDatabase.userProfileDao()
        hiddenDao.getUnsynced().forEach { hiddenDao.markSynced(it.id) }
        profileDao.getUnsynced().forEach { profileDao.markSynced(it.id) }
    }

    private suspend fun syncDocumentMetadata() {
        val dao = mediaDatabase.documentDao()
        val pending = dao.getUnsyncedDocuments()
        pending.forEach { document ->
            dao.markDocumentSynced(document.id)
        }
    }

    fun close() {
        scope.coroutineContext.cancel()
        mediaDatabase.close()
        securityDatabase.close()
        liveTvDatabase.close()
    }
}
