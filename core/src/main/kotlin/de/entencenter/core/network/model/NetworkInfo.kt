package de.entencenter.core.network.model

import kotlinx.serialization.Serializable

/**
 * Art der aktuellen Netzwerkverbindung.
 */
@Serializable
enum class NetworkType {
    /** Bekannte Heim-WLAN-SSID (per Admin konfiguriert oder gelernt). */
    HOME_WIFI,
    /** Fremdes WLAN (Hotel, öffentliches WLAN, anderes Haushalt). */
    FOREIGN_WIFI,
    /** Mobilfunknetz (LTE/5G). */
    MOBILE_DATA,
    /** Kabelgebundenes Ethernet (z. B. Android TV über Adapter). */
    ETHERNET,
    /** Aktive VPN-Verbindung (unabhängig vom darunterliegenden Medium). */
    VPN,
    /** Netzwerk nicht erkannt oder nicht verfügbar. */
    UNKNOWN
}

/**
 * Empfohlenes Pufferprofil für Medienwiedergabe und Aufnahmen.
 */
@Serializable
enum class BufferProfile {
    /** Minimaler Puffer, geringe Vorbestückung (fremdes Netz, VPN, Mobilfunk). */
    LOW,
    /** Standardpuffer für heimisches WLAN. */
    NORMAL,
    /** Großer Puffer für schnelles heimisches WLAN / Ethernet. */
    HIGH,
    /** Maximaler Puffer für Gigabit-LAN. */
    MAXIMUM
}

/**
 * Empfohlene Wiedergabequalität basierend auf der Netzwerkumgebung.
 */
@Serializable
enum class QualityProfile {
    AUTO,
    SD_480P,
    HD_720P,
    FULL_HD_1080P,
    FOUR_K_2160P
}

/**
 * Modell der aktuellen Netzwerkumgebung.
 *
 * Wird verwendet, um Puffergrößen, Vorbestückung und maximale Qualität
 * an die Verbindung anzupassen (Heim-WLAN vs. fremdes Netz vs. VPN).
 */
@Serializable
data class NetworkInfo(
    /** Art der Verbindung. */
    val type: NetworkType,
    /** Name des WLANs (SSID), falls verfügbar. */
    val ssid: String?,
    /** BSSID des WLAN-Zugangspunkts, falls verfügbar. */
    val bssid: String?,
    /** Lokale IP-Adresse des Geräts. */
    val ipAddress: String?,
    /** Ob aktuell eine VPN-Verbindung aktiv ist. */
    val isVpnActive: Boolean,
    /** Ob das Netzwerk als kostenpflichtig / datenlimitiert markiert ist. */
    val isMetered: Boolean,
    /** Ob sich das Gerät im Roaming befindet. */
    val isRoaming: Boolean,
    /** Aktuelle Link-Geschwindigkeit in Mbit/s, falls bekannt. */
    val linkSpeedMbps: Int?,
    /** Zeitpunkt der letzten Aktualisierung (Unix-Millisekunden). */
    val timestampMs: Long,
    /** Empfohlenes Pufferprofil für diesen Netzwerkzustand. */
    val bufferProfile: BufferProfile,
    /** Empfohlene maximale Wiedergabequalität. */
    val qualityProfile: QualityProfile,
    /** Empfohlene Cache-Größe in Megabyte für Medienabschnitte. */
    val recommendedCacheSizeMb: Int,
    /** Maximale Anzahl gleichzeitiger Streams auf diesem Gerät. */
    val maxConcurrentStreams: Int
) {
    /** Gibt true zurück, wenn es sich um ein vertrauenswürdiges Heimnetz handelt. */
    fun isHomeNetwork(): Boolean =
        type == NetworkType.HOME_WIFI || type == NetworkType.ETHERNET

    /** Gibt true zurück, wenn die Verbindung über ein potenziell unsicheres oder fremdes Netz läuft. */
    fun isRemoteOrUntrusted(): Boolean =
        type == NetworkType.FOREIGN_WIFI ||
        type == NetworkType.MOBILE_DATA ||
        type == NetworkType.UNKNOWN ||
        isVpnActive ||
        isRoaming

    /**
     * Gibt true zurück, wenn SMB nur über einen VPN/Tunnel genutzt werden darf (kein direktes Internet-SMB).
     * Ein Tunnel wird bei unsicheren oder externen Netzwerken ohne bereits aktives VPN gefordert.
     */
    fun requiresTunnelForSmb(): Boolean =
        !isVpnActive && (type == NetworkType.FOREIGN_WIFI || type == NetworkType.MOBILE_DATA || type == NetworkType.UNKNOWN || isRoaming)

    /** Gibt eine menschenlesbare Beschreibung des Netzwerkzustands zurück. */
    fun summary(): String = when (type) {
        NetworkType.HOME_WIFI -> "Heim-WLAN${ssid?.let { " ($it)" } ?: ""}"
        NetworkType.FOREIGN_WIFI -> "Fremdes WLAN${ssid?.let { " ($it)" } ?: ""}"
        NetworkType.MOBILE_DATA -> "Mobilfunknetz"
        NetworkType.ETHERNET -> "Ethernet"
        NetworkType.VPN -> "VPN"
        NetworkType.UNKNOWN -> "Unbekanntes Netzwerk"
    }

    companion object {
        /** Erstellt ein konservatives Standard-Objekt für den Offline-/Unbekannten-Fall. */
        fun offline(): NetworkInfo = NetworkInfo(
            type = NetworkType.UNKNOWN,
            ssid = null,
            bssid = null,
            ipAddress = null,
            isVpnActive = false,
            isMetered = true,
            isRoaming = false,
            linkSpeedMbps = null,
            timestampMs = System.currentTimeMillis(),
            bufferProfile = BufferProfile.LOW,
            qualityProfile = QualityProfile.SD_480P,
            recommendedCacheSizeMb = 8,
            maxConcurrentStreams = 1
        )

        /** Erstellt ein typisches Profil für ein schnelles Heimnetzwerk. */
        fun homeWifi(ssid: String? = null): NetworkInfo = NetworkInfo(
            type = NetworkType.HOME_WIFI,
            ssid = ssid,
            bssid = null,
            ipAddress = null,
            isVpnActive = false,
            isMetered = false,
            isRoaming = false,
            linkSpeedMbps = null,
            timestampMs = System.currentTimeMillis(),
            bufferProfile = BufferProfile.HIGH,
            qualityProfile = QualityProfile.FULL_HD_1080P,
            recommendedCacheSizeMb = 64,
            maxConcurrentStreams = 3
        )
    }
}
