package de.entencenter.core.network.nas

import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Verfügbare Anmeldewege pro NAS.
 */
@Serializable
enum class NasAuthMethod(val displayName: String) {
    USERNAME_PASSWORD("Benutzername / Passwort"),
    GUEST("Gastzugang"),
    TOTP("Zwei-Faktor (TOTP)"),
    API_KEY("API-Schlüssel / Token"),
    SSH_KEY("SSH-Schlüssel"),
    CERTIFICATE("Zertifikat"),
    NTLM("Windows-Domäne (NTLM)"),
    KERBEROS("Windows-Domäne (Kerberos)"),
    VPN("VPN / eigene Adresse"),
    MYFRITZ("MyFRITZ!"),
    QUICKCONNECT("QuickConnect / myQNAPcloud"),
    TOKENLESS("Tokenlose Anmeldung im Heimnetz")
}

/**
 * Pufferverhalten je nach erkanntem Netzwerkumfeld.
 */
@Serializable
enum class BufferBehavior(val displayName: String) {
    AUTO("Automatisch"),
    WIFI_HOME("Heim-WLAN"),
    WIFI_REMOTE("Fremdes WLAN"),
    MOBILE("Mobilfunk"),
    VPN("VPN")
}

/**
 * Konfiguration pro NAS-Gerät.
 * Enthält LAN-/Remote-Adressen, aktivierte Protokolle, Anmeldewege,
 * Fernzugriffseinstellungen und Pufferverhalten.
 */
@Serializable
data class NasConfig(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val lanAddress: String?,
    val remoteAddress: String?,
    val lanPort: Int? = null,
    val remotePort: Int? = null,
    val enabledProtocols: Set<NasProtocol> = emptySet(),
    val enabledAuthMethods: Set<NasAuthMethod> = emptySet(),
    val remoteAccessAllowed: Boolean = false,
    val vpnRequiredForRemote: Boolean = true,
    val bufferBehavior: BufferBehavior = BufferBehavior.AUTO,
    val bufferSizeKb: Int = 4096,
    val cacheSizeKb: Int = 65536,
    val preloadMetadata: Boolean = true,
    val wakeOnLanEnabled: Boolean = false,
    val wakeOnLanMacAddress: String? = null,
    val fritzBoxUsername: String? = null,
    val myFritzAddress: String? = null,
    val quickConnectId: String? = null,
    val smbDomain: String? = null,
    val smbWorkgroup: String? = null,
    val minSmbVersion: Int = 2,
    val connectionTimeoutSeconds: Int = 10,
    val readTimeoutSeconds: Int = 30,
    val maxConcurrentSessions: Int = 5,
    val sessionLimitPerDevice: Int = 2,
    val isFavorite: Boolean = false,
    val notes: String? = null,
    val schemaVersion: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastConnectedAt: Long? = null
) {

    fun isProtocolEnabled(protocol: NasProtocol): Boolean = protocol in enabledProtocols

    fun isAuthMethodEnabled(method: NasAuthMethod): Boolean = method in enabledAuthMethods

    fun effectiveAddress(useRemote: Boolean): String? =
        if (useRemote && remoteAddress?.isNotBlank() == true) remoteAddress else lanAddress

    fun effectivePort(useRemote: Boolean, protocol: NasProtocol): Int? =
        if (useRemote) remotePort ?: protocol.defaultPort else lanPort ?: protocol.defaultPort

    fun requiresVpnForRemote(): Boolean = remoteAccessAllowed && vpnRequiredForRemote

    fun isValid(): Boolean =
        name.isNotBlank() && (lanAddress?.isNotBlank() == true || remoteAddress?.isNotBlank() == true)

    companion object {
        fun empty(name: String): NasConfig =
            NasConfig(
                name = name,
                lanAddress = null,
                remoteAddress = null,
                enabledProtocols = emptySet(),
                enabledAuthMethods = emptySet()
            )

        fun defaultSynology(name: String, lanAddress: String): NasConfig =
            NasConfig(
                name = name,
                lanAddress = lanAddress,
                enabledProtocols = setOf(NasProtocol.SMB, NasProtocol.DSM),
                enabledAuthMethods = setOf(NasAuthMethod.USERNAME_PASSWORD),
                remoteAccessAllowed = false,
                vpnRequiredForRemote = true,
                minSmbVersion = 3
            )
    }
}
