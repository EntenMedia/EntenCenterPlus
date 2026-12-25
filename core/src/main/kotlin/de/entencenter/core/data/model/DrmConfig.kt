package de.entencenter.core.data.model

import kotlinx.serialization.Serializable

/**
 * Konfiguration für DRM-geschützte Medienwiedergabe im internen Media3-Player.
 *
 * Unterstützt Widevine (kommerzielle Streams), ClearKey (Test- und M3U-Streams)
 * sowie ein generisches Custom-Schema für zukünftige Anbieter.
 */
@Serializable
sealed class DrmConfig {

    /**
     * Kein DRM (offener Stream).
     */
    @Serializable
    object None : DrmConfig()

    /**
     * Widevine DRM (L1/L3). Wird von Joyn, Zattoo und vielen kommerziellen Anbietern verwendet.
     *
     * @param licenseUrl URL des Lizenzservers
     * @param headers Zusätzliche HTTP-Header für die Lizenzanfrage (z. B. Authorization, User-Agent)
     * @param optionalKeySet Optionale feste Schlüssel (nur für Testzwecke / ClearKey-kompatibel)
     */
    @Serializable
    data class Widevine(
        val licenseUrl: String,
        val headers: Map<String, String> = emptyMap(),
        val optionalKeySet: Map<String, String> = emptyMap()
    ) : DrmConfig()

    /**
     * ClearKey DRM. Einfache Verschlüsselung mit bekannten Schlüsseln, häufig in M3U-Playlisten.
     *
     * @param keySet Zuordnung von Key-IDs (hex) zu Schlüsseln (hex)
     * @param licenseUrl Optionale URL, falls der Server Schlüssel dynamisch ausliefert
     * @param headers Zusätzliche HTTP-Header
     */
    @Serializable
    data class ClearKey(
        val keySet: Map<String, String>,
        val licenseUrl: String? = null,
        val headers: Map<String, String> = emptyMap()
    ) : DrmConfig()

    /**
     * Generisches DRM-Schema für Anbieter, die weder Widevine noch ClearKey verwenden.
     *
     * @param drmScheme DRM-System-ID (z. B. "com.example.drm")
     * @param licenseUrl URL des Lizenzservers
     * @param headers Zusätzliche HTTP-Header für die Lizenzanfrage
     * @param extraData Anbieter-spezifische Zusatzdaten (Token, Device-ID, etc.)
     */
    @Serializable
    data class Custom(
        val drmScheme: String,
        val licenseUrl: String,
        val headers: Map<String, String> = emptyMap(),
        val extraData: Map<String, String> = emptyMap()
    ) : DrmConfig()
}
