package de.entencenter.core.network.nas.smb

import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.SmbConfig
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.connection.Connection
import com.hierynomus.smbj.session.Session
import com.hierynomus.smbj.share.DiskShare
import com.hierynomus.smbj.share.File
import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.msfscc.FileAllInformation
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2CreateOptions
import com.hierynomus.mssmb2.SMB2ShareAccess
import de.entencenter.core.network.nas.NasConfig
import de.entencenter.core.network.nas.NasConnection
import de.entencenter.core.network.nas.NasException
import de.entencenter.core.network.nas.NasFile
import de.entencenter.core.network.nas.NasProtocol
import de.entencenter.core.network.nas.NasResult
import de.entencenter.core.network.nas.wal.WalManager
import de.entencenter.core.security.CredentialStore
import java.io.InputStream
import java.io.OutputStream
import java.util.EnumSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SmbFileSystem private constructor(
    private val config: NasConfig,
    private val credentialStore: CredentialStore?,
    private val walManager: WalManager?,
    private val smbClient: SMBClient
) : NasConnection, AutoCloseable {

    private var connection: Connection? = null
    private var session: Session? = null
    private var share: DiskShare? = null

    constructor(
        config: NasConfig,
        credentialStore: CredentialStore?,
        walManager: WalManager?
    ) : this(
        config,
        credentialStore,
        walManager,
        SMBClient(
            SmbConfig.builder()
                .withDfsEnabled(true)
                .build()
        )
    )

    override suspend fun connect(): NasResult<Unit> = withContext(Dispatchers.IO) {
        val password = resolvePassword()
        if (!isConnected()) {
            try {
                connection = smbClient.connect(config.host, config.port)

                val authCtx = AuthenticationContext(
                    config.username ?: "",
                    password.toCharArray(),
                    config.domain ?: ""
                )
                session = connection!!.authenticate(authCtx)

                val shareName = config.shareName ?: "IPC$"
                share = session!!.connectShare(shareName)

                NasResult.Success(Unit)
            } catch (e: Exception) {
                disconnectInternal()
                NasResult.Failure(toNasException(e))
            }
        } else {
            NasResult.Success(Unit)
        }
    }

    private suspend fun resolvePassword(): String {
        return if (config.password.isNullOrBlank()) {
            credentialStore?.getPassword(config.id) ?: ""
        } else {
            config.password!!
        }
    }

    override suspend fun disconnect() = withContext(Dispatchers.IO) {
        disconnectInternal()
    }

    private fun disconnectInternal() {
        try { share?.close() } catch (_: Exception) {}
        try { session?.close() } catch (_: Exception) {}
        try { connection?.close() } catch (_: Exception) {}
        share = null
        session = null
        connection = null
    }

    override suspend fun isConnected(): Boolean = connection != null && session != null && share != null

    override suspend fun stat(path: String): NasResult<NasFile> = withContext(Dispatchers.IO) {
        if (!isConnected()) {
            return@withContext NasResult.Failure(NasException(NasException.Code.NOT_CONNECTED, "Nicht mit NAS verbunden"))
        }
        try {
            val smbFile = share!!.openFile(
                path,
                AccessMask.GENERIC_READ,
                EnumSet.noneOf(FileAttributes::class.java),
                EnumSet.of(SMB2ShareAccess.SMB2_SHARE_ACCESS_READ),
                SMB2CreateDisposition.FILE_OPEN,
                EnumSet.noneOf(SMB2CreateOptions::class.java)
            )
            try {
                val info: FileAllInformation = smbFile.getFileInformation(FileAllInformation::class.java)
                val name = path.substringAfterLast("/").substringAfterLast("\\")
                NasResult.Success(
                    NasFile(
                        path = path,
                        name = name,
                        length = smbFile.getEndOfFile(),
                        lastModified = info.basicInformation.lastWriteTime.toMillis(),
                        isDirectory = smbFile.isDirectory,
                        isReadable = smbFile.canRead(),
                        isWritable = smbFile.canWrite(),
                        protocol = NasProtocol.SMB
                    )
                )
            } finally {
                smbFile.close()
            }
        } catch (e: Exception) {
            NasResult.Failure(toNasException(e))
        }
    }

    override suspend fun list(path: String): NasResult<List<NasFile>> = withContext(Dispatchers.IO) {
        if (!isConnected()) {
            return@withContext NasResult.Failure(NasException(NasException.Code.NOT_CONNECTED, "Nicht mit NAS verbunden"))
        }
        try {
            val entries = share!!.list(path)
            val normalizedPath = if (path.isBlank() || path == "/" || path == "\\") "" else path.trimEnd('/').trimEnd('\\')
            val result = entries
                .filter { it.fileName != "." && it.fileName != ".." }
                .map { entry ->
                    val name = entry.fileName
                    val isDirectory = entry.basicInformation.isDirectory
                    NasFile(
                        path = if (normalizedPath.isBlank()) name else "$normalizedPath/$name",
                        name = name,
                        length = entry.endOfFile,
                        lastModified = entry.basicInformation.lastWriteTime.toMillis(),
                        isDirectory = isDirectory,
                        isReadable = true,
                        isWritable = !entry.basicInformation.isReadOnly,
                        protocol = NasProtocol.SMB
                    )
                }
            NasResult.Success(result)
        } catch (e: Exception) {
            NasResult.Failure(toNasException(e))
        }
    }

    override suspend fun openRead(path: String): NasResult<InputStream> = withContext(Dispatchers.IO) {
        if (!isConnected()) {
            return@withContext NasResult.Failure(NasException(NasException.Code.NOT_CONNECTED, "Nicht mit NAS verbunden"))
        }
        try {
            val smbFile = share!!.openFile(
                path,
                AccessMask.GENERIC_READ,
                EnumSet.noneOf(FileAttributes::class.java),
                EnumSet.of(SMB2ShareAccess.SMB2_SHARE_ACCESS_READ),
                SMB2CreateDisposition.FILE_OPEN,
                EnumSet.noneOf(SMB2CreateOptions::class.java)
            )
            if (smbFile.isDirectory) {
                smbFile.close()
                return@withContext NasResult.Failure(NasException(NasException.Code.INVALID_FORMAT, "Pfad ist ein Verzeichnis: $path"))
            }
            NasResult.Success(smbFile.getInputStream())
        } catch (e: Exception) {
            NasResult.Failure(toNasException(e))
        }
    }

    override suspend fun openWrite(path: String, append: Boolean = false): NasResult<OutputStream> = withContext(Dispatchers.IO) {
        if (!isConnected()) {
            return@withContext NasResult.Failure(NasException(NasException.Code.NOT_CONNECTED, "Nicht mit NAS verbunden"))
        }
        try {
            val disposition = if (append) {
                SMB2CreateDisposition.FILE_OPEN_IF
            } else {
                SMB2CreateDisposition.FILE_OVERWRITE_IF
            }
            val smbFile = share!!.openFile(
                path,
                AccessMask.GENERIC_WRITE or AccessMask.GENERIC_READ,
                EnumSet.noneOf(FileAttributes::class.java),
                EnumSet.of(SMB2ShareAccess.SMB2_SHARE_ACCESS_WRITE),
                disposition,
                EnumSet.noneOf(SMB2CreateOptions::class.java)
            )
            NasResult.Success(smbFile.getOutputStream())
        } catch (e: Exception) {
            NasResult.Failure(toNasException(e))
        }
    }

    override suspend fun delete(path: String): NasResult<Boolean> = withContext(Dispatchers.IO) {
        if (!isConnected()) {
            return@withContext NasResult.Failure(NasException(NasException.Code.NOT_CONNECTED, "Nicht mit NAS verbunden"))
        }
        try {
            val statResult = stat(path)
            if (statResult is NasResult.Failure) {
                return@withContext NasResult.Success(false)
            }
            val nasFile = statResult.data
            if (nasFile.isDirectory) {
                deleteRecursive(path)
            } else {
                share!!.deleteFile(path)
            }
            NasResult.Success(true)
        } catch (e: Exception) {
            NasResult.Failure(toNasException(e))
        }
    }

    private suspend fun deleteRecursive(path: String) {
        val listResult = list(path)
        if (listResult is NasResult.Success) {
            for (entry in listResult.data) {
                if (entry.isDirectory) {
                    deleteRecursive(entry.path)
                } else {
                    share!!.deleteFile(entry.path)
                }
            }
        }
        share!!.rmdir(path)
    }

    override suspend fun mkdirs(path: String): NasResult<Boolean> = withContext(Dispatchers.IO) {
        if (!isConnected()) {
            return@withContext NasResult.Failure(NasException(NasException.Code.NOT_CONNECTED, "Nicht mit NAS verbunden"))
        }
        try {
            val normalized = path.trimEnd('/').trimEnd('\\')
            val segments = normalized.split("/").filter { it.isNotEmpty() }
            var current = ""
            for (segment in segments) {
                current = if (current.isEmpty()) segment else "$current/$segment"
                if (!share!!.fileExists(current)) {
                    share!!.mkdir(current)
                }
            }
            NasResult.Success(true)
        } catch (e: Exception) {
            NasResult.Failure(toNasException(e))
        }
    }

    override suspend fun exists(path: String): NasResult<Boolean> = withContext(Dispatchers.IO) {
        if (!isConnected()) {
            return@withContext NasResult.Failure(NasException(NasException.Code.NOT_CONNECTED, "Nicht mit NAS verbunden"))
        }
        try {
            NasResult.Success(share!!.fileExists(path))
        } catch (e: Exception) {
            NasResult.Failure(toNasException(e))
        }
    }

    override fun close() {
        disconnectInternal()
    }

    private fun toNasException(e: Exception): NasException {
        val code = when {
            e is java.io.IOException -> NasException.Code.IO_ERROR
            e is java.security.GeneralSecurityException -> NasException.Code.AUTH_FAILED
            else -> NasException.Code.UNKNOWN
        }
        return NasException(code, e.message ?: e.javaClass.simpleName)
    }
}
