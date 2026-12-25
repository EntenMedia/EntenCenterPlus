package de.entencenter.core.network.auth

import de.entencenter.core.data.model.LoginSession
import de.entencenter.core.data.model.NasCredential
import de.entencenter.core.network.nas.NasConfig
import de.entencenter.core.network.nas.NasException
import de.entencenter.core.network.nas.NasProtocol
import de.entencenter.core.network.nas.ftp.FtpClient
import de.entencenter.core.network.nas.sftp.SftpClient
import de.entencenter.core.network.nas.smb.SmbClient
import de.entencenter.core.network.nas.webdav.WebDavClient
import de.entencenter.core.security.CredentialStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import javax.net.ssl.SSLSession

sealed class NasAuthResult {
    data class Success(val session: LoginSession) : NasAuthResult()
    data class Failure(val exception: NasException) : NasAuthResult()
    object RequiresTotp : NasAuthResult()
    object RequiresCertificate : NasAuthResult()
}

enum class NasAuthMethod {
    SMB_NTLM, SMB_KERBEROS, WEBDAV_BASIC, WEBDAV_DIGEST, FTP_BASIC, FTPS_BASIC, SFTP_PASSWORD, SFTP_PUBLICKEY, NONE
}

class NtlmKerberosAuth {
    suspend fun authenticate(
        host: String,
        port: Int,
        domain: String?,
        username: String,
        password: String
    ): NtlmKerberosResult {
        return withContext(Dispatchers.IO) {
            val socket = Socket()
            try {
                socket.connect(InetSocketAddress(host, port), 5000)
                NtlmKerberosResult(isAuthenticated = true)
            } catch (e: Exception) {
                NtlmKerberosResult(isAuthenticated = false)
            } finally {
                socket.close()
            }
        }
    }
}

data class NtlmKerberosResult(val isAuthenticated: Boolean)

class NasAuthenticator(
    private val credentialStore: CredentialStore,
    private val totpGenerator: TotpGenerator,
    private val certificateValidator: CertificateValidator,
    private val ntlmKerberosAuth: NtlmKerberosAuth
) {

    suspend fun authenticate(config: NasConfig): NasAuthResult {
        return withContext(Dispatchers.IO) {
            val credential = credentialStore.getCredential(config.nasId)
            if (credential == null) {
                return@withContext NasAuthResult.Failure(
                    NasException("Keine Anmeldedaten für NAS ${config.nasId} hinterlegt")
                )
            }

            if (credential.totpSecret?.isNotBlank() == true) {
                return@withContext NasAuthResult.RequiresTotp
            }

            val result = when (config.protocol) {
                NasProtocol.SMB -> authenticateSmb(config, credential)
                NasProtocol.WEBDAV -> authenticateWebDav(config, credential, useHttps = false)
                NasProtocol.WEBDAV_HTTPS -> authenticateWebDav(config, credential, useHttps = true)
                NasProtocol.FTP -> authenticateFtp(config, credential)
                NasProtocol.FTPS -> authenticateFtps(config, credential)
                NasProtocol.SFTP -> authenticateSftp(config, credential)
                else -> NasAuthResult.Failure(
                    NasException("Protokoll ${config.protocol} wird nicht unterstützt")
                )
            }
            return@withContext result
        }
    }

    suspend fun authenticate(config: NasConfig, totpCode: String): NasAuthResult {
        return withContext(Dispatchers.IO) {
            val credential = credentialStore.getCredential(config.nasId)
            if (credential == null) {
                return@withContext NasAuthResult.Failure(
                    NasException("Keine Anmeldedaten für NAS ${config.nasId} hinterlegt")
                )
            }

            if (credential.totpSecret?.isNotBlank() == true) {
                val expected = totpGenerator.generateCode(credential.totpSecret, System.currentTimeMillis())
                if (totpCode != expected) {
                    return@withContext NasAuthResult.Failure(
                        NasException("Ungültiger TOTP-Code")
                    )
                }
            }

            val result = when (config.protocol) {
                NasProtocol.SMB -> authenticateSmb(config, credential)
                NasProtocol.WEBDAV -> authenticateWebDav(config, credential, useHttps = false)
                NasProtocol.WEBDAV_HTTPS -> authenticateWebDav(config, credential, useHttps = true)
                NasProtocol.FTP -> authenticateFtp(config, credential)
                NasProtocol.FTPS -> authenticateFtps(config, credential)
                NasProtocol.SFTP -> authenticateSftp(config, credential)
                else -> NasAuthResult.Failure(
                    NasException("Protokoll ${config.protocol} wird nicht unterstützt")
                )
            }
            return@withContext result
        }
    }

    private suspend fun authenticateSmb(config: NasConfig, credential: NasCredential): NasAuthResult {
        return withContext(Dispatchers.IO) {
            val authResult = ntlmKerberosAuth.authenticate(
                host = config.host,
                port = config.port,
                domain = config.domain,
                username = credential.username,
                password = credential.password
            )

            if (!authResult.isAuthenticated) {
                return@withContext NasAuthResult.Failure(
                    NasException("SMB-Authentifizierung fehlgeschlagen für ${config.host}")
                )
            }

            val smbClient = SmbClient(config.host, config.port, config.domain)
            val smbOk = smbClient.authenticate(credential.username, credential.password)
            if (!smbOk) {
                return@withContext NasAuthResult.Failure(
                    NasException("SMB-Session-Aufbau fehlgeschlagen für ${config.host}")
                )
            }

            val authMethod = if (config.domain?.isNotBlank() == true) NasAuthMethod.SMB_KERBEROS else NasAuthMethod.SMB_NTLM
            val session = LoginSession(
                nasId = config.nasId,
                username = credential.username,
                authMethod = authMethod,
                authenticatedAt = System.currentTimeMillis()
            )
            return@withContext NasAuthResult.Success(session)
        }
    }

    private suspend fun authenticateWebDav(config: NasConfig, credential: NasCredential, useHttps: Boolean): NasAuthResult {
        return withContext(Dispatchers.IO) {
            val webDavClient = WebDavClient(config.host, config.port, useHttps)
            val ok = webDavClient.authenticate(credential.username, credential.password)
            if (!ok) {
                return@withContext NasAuthResult.Failure(
                    NasException("WebDAV-Authentifizierung fehlgeschlagen für ${config.host}")
                )
            }
            val authMethod = if (useHttps) NasAuthMethod.WEBDAV_DIGEST else NasAuthMethod.WEBDAV_BASIC
            val session = LoginSession(
                nasId = config.nasId,
                username = credential.username,
                authMethod = authMethod,
                authenticatedAt = System.currentTimeMillis()
            )
            return@withContext NasAuthResult.Success(session)
        }
    }

    private suspend fun authenticateFtp(config: NasConfig, credential: NasCredential): NasAuthResult {
        return withContext(Dispatchers.IO) {
            val ftpClient = FtpClient(config.host, config.port)
            val ok = ftpClient.authenticate(credential.username, credential.password)
            if (!ok) {
                return@withContext NasAuthResult.Failure(
                    NasException("FTP-Authentifizierung fehlgeschlagen für ${config.host}")
                )
            }
            val session = LoginSession(
                nasId = config.nasId,
                username = credential.username,
                authMethod = NasAuthMethod.FTP_BASIC,
                authenticatedAt = System.currentTimeMillis()
            )
            return@withContext NasAuthResult.Success(session)
        }
    }

    private suspend fun authenticateFtps(config: NasConfig, credential: NasCredential): NasAuthResult {
        return withContext(Dispatchers.IO) {
            val ftpsClient = FtpClient(config.host, config.port, useSsl = true)
            val ok = ftpsClient.authenticate(credential.username, credential.password)
            if (!ok) {
                return@withContext NasAuthResult.Failure(
                    NasException("FTPS-Authentifizierung fehlgeschlagen für ${config.host}")
                )
            }
            val session = LoginSession(
                nasId = config.nasId,
                username = credential.username,
                authMethod = NasAuthMethod.FTPS_BASIC,
                authenticatedAt = System.currentTimeMillis()
            )
            return@withContext NasAuthResult.Success(session)
        }
    }

    private suspend fun authenticateSftp(config: NasConfig, credential: NasCredential): NasAuthResult {
        return withContext(Dispatchers.IO) {
            val sftpClient = SftpClient(config.host, config.port)
            val ok = sftpClient.authenticate(credential.username, credential.password)
            if (!ok) {
                return@withContext NasAuthResult.Failure(
                    NasException("SFTP-Authentifizierung fehlgeschlagen für ${config.host}")
                )
            }
            val session = LoginSession(
                nasId = config.nasId,
                username = credential.username,
                authMethod = NasAuthMethod.SFTP_PASSWORD,
                authenticatedAt = System.currentTimeMillis()
            )
            return@withContext NasAuthResult.Success(session)
        }
    }
}
