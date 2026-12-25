package de.entencenter.core.data.livetv.model

import java.util.Date

/**
 * Quellart einer benutzerdefinierten M3U-Playlist.
 */
enum class SourceType {
    URL,
    FILE
}

/**
 * Modell für eine benutzerdefinierte M3U-Playlist.
 *
 * Eine Playlist kann entweder über eine URL oder eine lokale Datei bezogen werden.
 * Sie kann ein- oder ausgeschaltet sein, optional in einem Intervall neu geladen werden
 * und besitzt eine optionale XMLTV-EPG-Adresse, die über tvg-id mit den Einträgen verknüpft wird.
 */
data class CustomM3uPlaylist(
    val id: String,
    val name: String,
    val sourceType: SourceType,
    val url: String?,
    val localFilePath: String?,
    val isActive: Boolean,
    val refreshIntervalMinutes: Int?,
    val epgUrl: String?,
    val lastRefreshedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long
) {

    /**
     * Gibt an, ob die Playlist automatisch neu geladen werden soll.
     */
    val isAutoRefreshEnabled: Boolean
        get() = refreshIntervalMinutes != null && refreshIntervalMinutes > 0

    /**
     * Gibt die effektive Quellenadresse zurück (URL oder lokaler Pfad).
     */
    val source: String?
        get() = when (sourceType) {
            SourceType.URL -> url
            SourceType.FILE -> localFilePath
        }

    companion object {
        fun createUrlPlaylist(
            id: String,
            name: String,
            url: String,
            isActive: Boolean = true,
            refreshIntervalMinutes: Int? = null,
            epgUrl: String? = null,
            now: Long = System.currentTimeMillis()
        ): CustomM3uPlaylist = CustomM3uPlaylist(
            id = id,
            name = name,
            sourceType = SourceType.URL,
            url = url,
            localFilePath = null,
            isActive = isActive,
            refreshIntervalMinutes = refreshIntervalMinutes,
            epgUrl = epgUrl,
            lastRefreshedAt = null,
            createdAt = now,
            updatedAt = now
        )

        fun createFilePlaylist(
            id: String,
            name: String,
            localFilePath: String,
            isActive: Boolean = true,
            refreshIntervalMinutes: Int? = null,
            epgUrl: String? = null,
            now: Long = System.currentTimeMillis()
        ): CustomM3uPlaylist = CustomM3uPlaylist(
            id = id,
            name = name,
            sourceType = SourceType.FILE,
            url = null,
            localFilePath = localFilePath,
            isActive = isActive,
            refreshIntervalMinutes = refreshIntervalMinutes,
            epgUrl = epgUrl,
            lastRefreshedAt = null,
            createdAt = now,
            updatedAt = now
        )
    }
}
