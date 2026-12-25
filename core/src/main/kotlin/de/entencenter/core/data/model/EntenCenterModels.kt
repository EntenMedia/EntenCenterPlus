package de.entencenter.core.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class NasProtocol(val displayName: String, val defaultPort: Int, val secure: Boolean) {
    SMB("SMB", 445, true),
    WEBDAV("WebDAV", 443, true),
    FTP("FTP", 21, false),
    FTPS("FTPS", 990, true),
    SFTP("SFTP", 22, true),
    UPNP("UPnP/DLNA", 8200, false),
    FRITZBOX("FRITZ!Box", 443, true)
}

@Serializable
data class NasDevice(
    val id: String,
    val name: String,
    val host: String,
    val port: Int,
    val protocol: NasProtocol,
    val sharePath: String = "/Medien",
    val username: String = "",
    val isConnected: Boolean = false,
    val isOnline: Boolean = true,
    val usedSpaceGb: Long = 0L,
    val totalSpaceGb: Long = 4000L,
    val lastSyncMs: Long = System.currentTimeMillis()
) {
    val usageFraction: Float
        get() = if (totalSpaceGb <= 0L) 0f else (usedSpaceGb.toFloat() / totalSpaceGb.toFloat()).coerceIn(0f, 1f)
}

@Serializable
enum class RecordingStatus(val label: String) {
    SCHEDULED("Geplant"),
    RECORDING("Läuft"),
    COMPLETED("Fertig"),
    FAILED("Fehler")
}

@Serializable
data class RecordingItem(
    val id: String,
    val channelName: String,
    val title: String,
    val startTimeMs: Long,
    val durationMinutes: Int,
    val quality: String = "Full HD 1080p",
    val sizeMb: Int = 0,
    val status: RecordingStatus = RecordingStatus.SCHEDULED,
    val retentionDays: Int = 30
)

@Serializable
data class LiveTvProviderInfo(
    val id: String,
    val name: String,
    val description: String,
    val requiresLogin: Boolean = false
)

@Serializable
data class AppSettings(
    val darkMode: Boolean = true,
    val dataSaver: Boolean = false,
    val upscalingEnabled: Boolean = false,
    val equalizerEnabled: Boolean = false,
    val crossfadeEnabled: Boolean = false,
    val replayGainEnabled: Boolean = true,
    val sleepTimerMinutes: Int = 0,
    val bufferSizeMb: Int = 64,
    val autoSync: Boolean = true,
    val cacheSizeMb: Int = 248,
    val showHiddenChannels: Boolean = false
)
