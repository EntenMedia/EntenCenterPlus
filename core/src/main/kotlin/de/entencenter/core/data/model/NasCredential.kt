package de.entencenter.core.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
enum class NasProtocol {
    SMB, WEBDAV, FTP, FTPS, SFTP, NFS, UPNP, FRITZBOX, DSM, QTS, TRUENAS
}

@Serializable
enum class NasAuthMethod {
    USERNAME_PASSWORD, GUEST, TOTP, API_KEY, SSH_KEY, CERTIFICATE, NTLM, KERBEROS, VPN, MYFRITZ, QUICKCONNECT, TOKENLESS
}

@Serializable
@Entity(tableName = "nas_credentials")
data class NasCredential(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val nasId: String,

    val username: String? = null,

    val protocol: NasProtocol,

    val host: String,

    val port: Int,

    val domain: String? = null,

    val authMethod: NasAuthMethod = NasAuthMethod.USERNAME_PASSWORD,

    val useSsl: Boolean = false,

    val verifySsl: Boolean = true,

    val remoteHost: String? = null,

    val remotePort: Int? = null,

    /** Alias des im Android Keystore (AES-256) hinterlegten Passworts. Null, wenn kein Passwort verwendet wird. */
    val passwordKeyAlias: String? = null,

    /** Alias des im Android Keystore (AES-256) hinterlegten Tokens. Null, wenn kein Token verwendet wird. */
    val tokenKeyAlias: String? = null,

    val isActive: Boolean = true,

    val createdAt: Long = System.currentTimeMillis(),

    val updatedAt: Long = System.currentTimeMillis()
) {
    fun effectiveHost(useRemote: Boolean): String = if (useRemote && !remoteHost.isNullOrBlank()) remoteHost else host

    fun effectivePort(useRemote: Boolean): Int = if (useRemote && remotePort != null) remotePort else port
}
