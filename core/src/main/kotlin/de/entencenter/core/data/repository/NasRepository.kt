package de.entencenter.core.data.repository

import kotlinx.coroutines.flow.Flow
import java.io.File

// ============================================================================
// NAS-Protokolle und Authentifizierungsmethoden
// ============================================================================

enum class NasProtocol {
    SMB, WEBDAV, FTP, FTPS, SFTP, NFS, UPNP, DSM, QTS, TRUENAS, FRITZBOX
}

enum class AuthMethod {
    USERNAME_PASSWORD, GUEST, TOTP, API_KEY, SSH_KEY, CERTIFICATE,
    NTLM, KERBEROS, VPN, MYFRITZ, QUICKCONNECT, TOKENLESS
}

// ============================================================================
// NAS-Gerätemodell
// ============================================================================

data class NasDevice(
    val id: String,
    val name: String,
    val host: String,
    val port: Int,
    val protocol: NasProtocol,
    val authMethod: AuthMethod,
    val username: String?,
    val domain: String?,
    val useTls: Boolean,
    val verifyCertificate: Boolean,
    val lanAddress: String?,
    val remoteAddress: String?,
    val wakeOnLanMac: String?,
    val isRemoteAccessAllowed: Boolean,
    val isTokenlessAuthEnabled: Boolean,
    val lastConnected: Long?,
    val isOnline: Boolean,
    val createdAt: Long
)

// ============================================================================
// Anmeldeinformationen
// ============================================================================

data class NasCredentials(
    val deviceId: String,
    val username: String?,
    val password: String?,
    val totpCode: String?,
    val apiKey: String?,
    val sshPrivateKey: String?,
    val certificatePath: String?,
    val domain: String?
)

// ============================================================================
// Authentifizierungsergebnisse
// ============================================================================

sealed class AuthResult {
    data class Success(
        val sessionToken: String?,
        val expiresAt: Long?
    ) : AuthResult()

    data class TwoFactorRequired(
        val challengeId: String
    ) : AuthResult()

    data class Failure(
        val error: String,
        val isRetryable: Boolean
    ) : AuthResult()
}

// ============================================================================
// Verbindungstest
// ============================================================================

data class ConnectionTestResult(
    val deviceId: String,
    val isReachable: Boolean,
    val isAuthenticated: Boolean,
    val hasWriteAccess: Boolean,
    val supportedProtocols: List<NasProtocol>,
    val error: String?,
    val testedAt: Long
)

// ============================================================================
// Automatische NAS-Entdeckung
// ============================================================================

data class DiscoveredNas(
    val id: String,
    val name: String,
    val host: String,
    val protocol: NasProtocol,
    val port: Int,
    val manufacturer: String?,
    val model: String?,
    val isOnline: Boolean
)

// ============================================================================
// Datei- und Übertragungsmodelle
// ============================================================================

data class NasFile(
    val path: String,
    val name: String,
    val size: Long,
    val lastModified: Long,
    val isDirectory: Boolean,
    val isReadable: Boolean,
    val isWritable: Boolean
)

data class TransferProgress(
    val bytesTransferred: Long,
    val totalBytes: Long,
    val percentage: Float,
    val isComplete: Boolean
)

// ============================================================================
// Synchronisation
// ============================================================================

sealed class SyncResult {
    data class Success(
        val itemsSynced: Int,
        val syncedAt: Long
    ) : SyncResult()

    data class Conflict(
        val conflicts: List<SyncConflict>,
        val resolvedAutomatically: Int
    ) : SyncResult()

    data class Failure(
        val error: String
    ) : SyncResult()
}

data class SyncConflict(
    val entityType: String,
    val entityId: String,
    val localVersion: Long,
    val remoteVersion: Long,
    val localData: String?,
    val remoteData: String?
)

data class BackupResult(
    val backupId: String,
    val path: String,
    val size: Long,
    val createdAt: Long,
    val schemaVersion: Int
)

data class RestoreResult(
    val backupId: String,
    val itemsRestored: Int,
    val restoredAt: Long,
    val success: Boolean
)

// ============================================================================
// Schreibprotokoll (WAL)
// ============================================================================

data class WalEntry(
    val id: String,
    val deviceId: String,
    val operation: WalOperation,
    val entityType: String,
    val entityId: String,
    val payload: String?,
    val timestamp: Long,
    val sequenceNumber: Long
)

enum class WalOperation {
    CREATE, UPDATE, DELETE
}

data class WalReplayResult(
    val entriesReplayed: Int,
    val conflictsResolved: Int,
    val errors: List<String>,
    val completedAt: Long
)

// ============================================================================
// Aufnahmekontingente und Aufnahmen
// ============================================================================

data class RecordingQuota(
    val nasId: String,
    val userId: String,
    val maxBytes: Long,
    val usedBytes: Long,
    val maxRecordings: Int,
    val usedRecordings: Int,
    val retentionDays: Int?,
    val allowedQuality: List<String>,
    val updatedAt: Long
)

data class Recording(
    val id: String,
    val nasId: String,
    val userId: String,
    val channelId: String,
    val channelName: String,
    val title: String,
    val description: String?,
    val startTime: Long,
    val endTime: Long?,
    val actualStartTime: Long?,
    val actualEndTime: Long?,
    val status: RecordingStatus,
    val filePath: String?,
    val fileSize: Long?,
    val durationSeconds: Long?,
    val quality: String?,
    val isDrmProtected: Boolean,
    val isRecordable: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

enum class RecordingStatus {
    SCHEDULED, RECORDING, COMPLETED, FAILED, CANCELLED, EXPIRED
}

// ============================================================================
// Repository-Schnittstelle: NAS-Zugriff, Synchronisation, Aufnahmekontingente
// ============================================================================

interface NasRepository {

    // ------------------------------------------------------------------------
    // NAS-Geräteverwaltung
    // ------------------------------------------------------------------------

    fun getNasDevices(): Flow<List<NasDevice>>

    fun getNasDevice(deviceId: String): Flow<NasDevice?>

    fun addNasDevice(device: NasDevice): NasDevice

    fun updateNasDevice(device: NasDevice): NasDevice

    fun deleteNasDevice(deviceId: String): Boolean

    fun testConnection(deviceId: String): Flow<ConnectionTestResult>

    fun discoverNasDevices(timeoutSeconds: Int = 5): Flow<List<DiscoveredNas>>

    fun sendWakeOnLan(deviceId: String): Boolean

    // ------------------------------------------------------------------------
    // Authentifizierung
    // ------------------------------------------------------------------------

    fun authenticate(deviceId: String, credentials: NasCredentials): Flow<AuthResult>

    fun logout(deviceId: String): Boolean

    fun isAuthenticated(deviceId: String): Boolean

    fun getStoredCredentials(deviceId: String): NasCredentials?

    // ------------------------------------------------------------------------
    // Dateizugriff über NAS-Protokolle
    // ------------------------------------------------------------------------

    fun listFiles(deviceId: String, path: String): Flow<List<NasFile>>

    fun downloadFile(
        deviceId: String,
        remotePath: String,
        localDestination: File
    ): Flow<TransferProgress>

    fun uploadFile(
        deviceId: String,
        localSource: File,
        remotePath: String
    ): Flow<TransferProgress>

    fun deleteFile(deviceId: String, path: String): Boolean

    fun exists(deviceId: String, path: String): Flow<Boolean>

    // ------------------------------------------------------------------------
    // Synchronisation zwischen Geräten und NAS
    // ------------------------------------------------------------------------

    fun syncProfiles(deviceId: String): Flow<SyncResult>

    fun syncMediaCatalog(deviceId: String): Flow<SyncResult>

    fun syncRecordingQuotas(deviceId: String): Flow<SyncResult>

    fun createBackup(deviceId: String): Flow<BackupResult>

    fun restoreBackup(deviceId: String, backupId: String): Flow<RestoreResult>

    fun listBackups(deviceId: String): Flow<List<BackupResult>>

    // ------------------------------------------------------------------------
    // Schreibprotokoll (WAL) für gleichzeitigen Mehrgerätezugriff
    // ------------------------------------------------------------------------

    fun writeWalEntry(deviceId: String, entry: WalEntry): Boolean

    fun getPendingWalEntries(deviceId: String): Flow<List<WalEntry>>

    fun replayWal(deviceId: String): Flow<WalReplayResult>

    fun markWalEntryProcessed(entryId: String): Boolean

    // ------------------------------------------------------------------------
    // Aufnahmekontingente pro NAS und Nutzer
    // ------------------------------------------------------------------------

    fun getRecordingQuota(nasId: String, userId: String): Flow<RecordingQuota>

    fun setRecordingQuota(
        nasId: String,
        userId: String,
        quota: RecordingQuota
    ): RecordingQuota

    fun getRecordings(nasId: String, userId: String): Flow<List<Recording>>

    fun getRecording(
        nasId: String,
        userId: String,
        recordingId: String
    ): Flow<Recording?>

    fun startRecording(
        nasId: String,
        userId: String,
        channelId: String,
        startTime: Long,
        endTime: Long,
        quality: String
    ): Recording

    fun stopRecording(recordingId: String): Boolean

    fun deleteRecording(recordingId: String): Boolean

    fun getAvailableRecordingSpace(nasId: String): Flow<Long>

    fun canRecord(
        nasId: String,
        userId: String,
        estimatedBytes: Long
    ): Flow<Boolean>
}
