package de.entencenter.core.network.nas

import kotlinx.serialization.Serializable

/**
 * Unterstützte NAS-Protokolle.
 *
 * SMB 1.0 ist bewusst nicht Teil dieses Enums und wird vom System explizit abgelehnt.
 * Nur SMB 2.0 und höher (bis 3.1.x) sind zulässig.
 */
@Serializable
enum class NasProtocol(
    val displayName: String,
    val defaultPort: Int,
    val supportsEncryption: Boolean,
    val supportsAuthentication: Boolean,
    val supportsBrowsing: Boolean,
    val supportsResume: Boolean,
    val requiresTls: Boolean = false,
    val minVersion: SmbVersion? = null
) {
    SMB(
        displayName = "SMB",
        defaultPort = 445,
        supportsEncryption = true,
        supportsAuthentication = true,
        supportsBrowsing = true,
        supportsResume = true,
        requiresTls = false,
        minVersion = SmbVersion(2, 0)
    ),
    WEBDAV(
        displayName = "WebDAV",
        defaultPort = 443,
        supportsEncryption = true,
        supportsAuthentication = true,
        supportsBrowsing = true,
        supportsResume = false,
        requiresTls = true
    ),
    FTP(
        displayName = "FTP",
        defaultPort = 21,
        supportsEncryption = false,
        supportsAuthentication = true,
        supportsBrowsing = true,
        supportsResume = false,
        requiresTls = false
    ),
    FTPS(
        displayName = "FTPS",
        defaultPort = 990,
        supportsEncryption = true,
        supportsAuthentication = true,
        supportsBrowsing = true,
        supportsResume = false,
        requiresTls = true
    ),
    SFTP(
        displayName = "SFTP",
        defaultPort = 22,
        supportsEncryption = true,
        supportsAuthentication = true,
        supportsBrowsing = true,
        supportsResume = true,
        requiresTls = false
    ),
    UPNP_DLNA(
        displayName = "UPnP/DLNA",
        defaultPort = 0,
        supportsEncryption = false,
        supportsAuthentication = false,
        supportsBrowsing = true,
        supportsResume = false,
        requiresTls = false
    ),
    NFS(
        displayName = "NFS",
        defaultPort = 2049,
        supportsEncryption = false,
        supportsAuthentication = false,
        supportsBrowsing = true,
        supportsResume = false,
        requiresTls = false
    ),
    FRITZBOX(
        displayName = "FRITZ!Box",
        defaultPort = 443,
        supportsEncryption = true,
        supportsAuthentication = true,
        supportsBrowsing = true,
        supportsResume = false,
        requiresTls = true
    ),
    DSM(
        displayName = "Synology DSM",
        defaultPort = 5001,
        supportsEncryption = true,
        supportsAuthentication = true,
        supportsBrowsing = true,
        supportsResume = false,
        requiresTls = true
    ),
    QTS(
        displayName = "QNAP QTS",
        defaultPort = 443,
        supportsEncryption = true,
        supportsAuthentication = true,
        supportsBrowsing = true,
        supportsResume = false,
        requiresTls = true
    ),
    TRUENAS(
        displayName = "TrueNAS",
        defaultPort = 443,
        supportsEncryption = true,
        supportsAuthentication = true,
        supportsBrowsing = true,
        supportsResume = false,
        requiresTls = true
    );

    /**
     * Gibt zurück, ob das Protokoll für den direkten Fernzugriff über das Internet empfohlen wird.
     * SMB ist hier aus Sicherheitsgründen ausgeschlossen (VPN, MyFRITZ! oder HTTPS-Server-Schnittstelle erforderlich).
     */
    fun isRecommendedForRemoteAccess(): Boolean = when (this) {
        WEBDAV, FTPS, SFTP, FRITZBOX, DSM, QTS, TRUENAS -> true
        SMB, FTP, UPNP_DLNA, NFS -> false
    }

    companion object {
        fun fromDisplayName(name: String): NasProtocol? =
            values().firstOrNull { it.displayName.equals(name, ignoreCase = true) }

        fun fromPort(port: Int): List<NasProtocol> =
            values().filter { it.defaultPort == port && it.defaultPort != 0 }.toList()
    }
}

/**
 * Repräsentiert eine SMB-Version (Haupt- und Nebenversion) und validiert sie gegen die
 * unterstützten Versionen. SMB 1.0 wird als nicht unterstützt markiert.
 */
data class SmbVersion(
    val major: Int,
    val minor: Int
) : Comparable<SmbVersion> {

    companion object {
        val MIN_SUPPORTED = SmbVersion(2, 0)
        val MAX_SUPPORTED = SmbVersion(3, 1)

        fun parse(version: String): SmbVersion {
            val cleaned = version.trim().uppercase()
            val prefixRemoved = if (cleaned.startsWith("SMB")) cleaned.substring(3).trim() else cleaned
            val parts = prefixRemoved.split(".").map { it.filter { it.isDigit() } }
            if (parts.size < 2 || parts.any { it.isEmpty() }) {
                throw IllegalArgumentException("Ungültige SMB-Version: $version")
            }
            val major = parts[0].toInt()
            val minor = parts[1].toInt()
            return SmbVersion(major, minor)
        }
    }

    init {
        require((major == 2 && minor in 0..1) || (major == 3 && minor in 0..1)) {
            "SMB-Version nicht unterstützt: $major.$minor (erlaubt: SMB 2.0 bis SMB 3.1)"
        }
        require(!isSmb1()) { "SMB 1.0 wird aus Sicherheitsgründen nicht unterstützt" }
    }

    fun isSupported(): Boolean = (major == 2 && minor in 0..1) || (major == 3 && minor in 0..1)

    fun isSmb1(): Boolean = major == 1 && minor == 0

    override fun compareTo(other: SmbVersion): Int =
        compareValuesBy(this, other, SmbVersion::major, SmbVersion::minor)

    override fun toString(): String = "SMB $major.$minor"
}

/**
 * Konfigurierbare Fähigkeiten und Einstellungen für ein NAS-Protokoll.
 */
data class NasProtocolCapabilities(
    val protocol: NasProtocol,
    val isEnabled: Boolean = true,
    val isRemoteAccessAllowed: Boolean = false,
    val customPort: Int? = null,
    val requiresCertificateConfirmation: Boolean = false
) {
    val effectivePort: Int
        get() = customPort ?: protocol.defaultPort

    fun isAvailableForLocalUse(): Boolean = isEnabled

    fun isAvailableForRemoteUse(): Boolean =
        isEnabled && protocol.isRecommendedForRemoteAccess() && isRemoteAccessAllowed

    fun isSmbProtocol(): Boolean = protocol == NasProtocol.SMB
}

/**
 * Wird geworfen, wenn der Versuch unternommen wird, SMB 1.0 zu verwenden.
 */
class Smb1RejectedException(
    message: String = "SMB 1.0 wird aus Sicherheitsgründen nicht unterstützt. Bitte verwenden Sie SMB 2.0 oder höher."
) : IllegalArgumentException(message)
