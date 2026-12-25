package de.entencenter.core.network.nas.smb

import de.entencenter.core.network.nas.NasClient
import de.entencenter.core.network.nas.*
import de.entencenter.core.network.model.NetworkInfo
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class SmbClient(
    private val smbFileSystem: SmbFileSystem,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : NasClient {

    override suspend fun connect(config: NasConfig): NasConnection {
        return withContext(ioDispatcher) {
            try {
                smbFileSystem.connect(config)
                SmbConnection(smbFileSystem, isConnected = true)
            } catch (e: UnknownHostException) {
                throw NasException("NAS-Host nicht gefunden: ${config.host}", e)
            } catch (e: ConnectException) {
                throw NasException("Verbindung zu ${config.host}:${config.port} wurde verweigert", e)
            } catch (e: SocketTimeoutException) {
                throw NasException("Zeitüberschreitung beim Verbinden mit ${config.host}", e)
            } catch (e: IOException) {
                throw NasException("SMB-I/O-Fehler beim Verbinden mit ${config.host}", e)
            } catch (e: Exception) {
                throw NasException("Unbekannter SMB-Fehler beim Verbinden mit ${config.host}", e)
            }
        }
    }

    override suspend fun disconnect(connection: NasConnection): NasResult<Unit> {
        return withContext(ioDispatcher) {
            val smbConnection = connection as? SmbConnection
                ?: return@withContext NasResult.Error(NasException("Ungültige SMB-Verbindung", null))
            try {
                smbConnection.isConnected = false
                smbFileSystem.disconnect()
                NasResult.Success(Unit)
            } catch (e: Exception) {
                NasResult.Error(NasException("SMB-Trennung fehlgeschlagen", e))
            }
        }
    }

    override suspend fun listFiles(connection: NasConnection, path: String): NasResult<List<NasFile>> {
        return withContext(ioDispatcher) {
            checkConnected(connection)
            try {
                val files = smbFileSystem.listFiles(normalizePath(path))
                NasResult.Success(files)
            } catch (e: Exception) {
                NasResult.Error(NasException("SMB-Dateiliste für '$path' konnte nicht abgerufen werden", e))
            }
        }
    }

    override suspend fun listFolders(connection: NasConnection, path: String): NasResult<List<NasFolder>> {
        return withContext(ioDispatcher) {
            checkConnected(connection)
            try {
                val folders = smbFileSystem.listFolders(normalizePath(path))
                NasResult.Success(folders)
            } catch (e: Exception) {
                NasResult.Error(NasException("SMB-Ordnerliste für '$path' konnte nicht abgerufen werden", e))
            }
        }
    }

    override suspend fun getFile(connection: NasConnection, path: String): NasResult<NasFile> {
        return withContext(ioDispatcher) {
            checkConnected(connection)
            try {
                val file = smbFileSystem.getFile(normalizePath(path))
                NasResult.Success(file)
            } catch (e: Exception) {
                NasResult.Error(NasException("SMB-Datei '$path' konnte nicht gefunden werden", e))
            }
        }
    }

    override suspend fun getFolder(connection: NasConnection, path: String): NasResult<NasFolder> {
        return withContext(ioDispatcher) {
            checkConnected(connection)
            try {
                val folder = smbFileSystem.getFolder(normalizePath(path))
                NasResult.Success(folder)
            } catch (e: Exception) {
                NasResult.Error(NasException("SMB-Ordner '$path' konnte nicht gefunden werden", e))
            }
        }
    }

    override suspend fun exists(connection: NasConnection, path: String): NasResult<Boolean> {
        return withContext(ioDispatcher) {
            checkConnected(connection)
            try {
                val exists = smbFileSystem.exists(normalizePath(path))
                NasResult.Success(exists)
            } catch (e: Exception) {
                NasResult.Error(NasException("SMB-Existenzprüfung für '$path' fehlgeschlagen", e))
            }
        }
    }

    override suspend fun download(
        connection: NasConnection,
        remotePath: String,
        localFile: File
    ): NasResult<Unit> {
        return withContext(ioDispatcher) {
            checkConnected(connection)
            try {
                smbFileSystem.download(normalizePath(remotePath), localFile)
                NasResult.Success(Unit)
            } catch (e: Exception) {
                NasResult.Error(NasException("SMB-Download von '$remotePath' fehlgeschlagen", e))
            }
        }
    }

    override suspend fun upload(
        connection: NasConnection,
        localFile: File,
        remotePath: String
    ): NasResult<Unit> {
        return withContext(ioDispatcher) {
            checkConnected(connection)
            try {
                smbFileSystem.upload(localFile, normalizePath(remotePath))
                NasResult.Success(Unit)
            } catch (e: Exception) {
                NasResult.Error(NasException("SMB-Upload nach '$remotePath' fehlgeschlagen", e))
            }
        }
    }

    override suspend fun delete(connection: NasConnection, path: String): NasResult<Unit> {
        return withContext(ioDispatcher) {
            checkConnected(connection)
            try {
                smbFileSystem.delete(normalizePath(path))
                NasResult.Success(Unit)
            } catch (e: Exception) {
                NasResult.Error(NasException("SMB-Löschen von '$path' fehlgeschlagen", e))
            }
        }
    }

    override suspend fun mkdir(connection: NasConnection, path: String): NasResult<Unit> {
        return withContext(ioDispatcher) {
            checkConnected(connection)
            try {
                smbFileSystem.mkdir(normalizePath(path))
                NasResult.Success(Unit)
            } catch (e: Exception) {
                NasResult.Error(NasException("SMB-Erstellen von Ordner '$path' fehlgeschlagen", e))
            }
        }
    }

    override suspend fun healthCheck(connection: NasConnection): NasResult<NetworkInfo> {
        return withContext(ioDispatcher) {
            checkConnected(connection)
            try {
                val reachable = smbFileSystem.exists("/")
                NasResult.Success(
                    NetworkInfo(
                        isAvailable = reachable,
                        latencyMs = null,
                        error = if (reachable) null else "NAS nicht erreichbar"
                    )
                )
            } catch (e: Exception) {
                NasResult.Error(NasException("SMB-Health-Check fehlgeschlagen", e))
            }
        }
    }

    private fun checkConnected(connection: NasConnection) {
        val smbConnection = connection as? SmbConnection
            ?: throw NasException("Ungültige SMB-Verbindung", null)
        if (!smbConnection.isConnected) {
            throw NasException("SMB-Verbindung ist nicht aktiv", null)
        }
    }

    private fun normalizePath(path: String): String {
        return if (path.isBlank()) "/" else path.trimEnd('/').takeIf { it.isNotEmpty() } ?: "/"
    }

    private class SmbConnection(
        val fs: SmbFileSystem,
        var isConnected: Boolean
    ) : NasConnection {
        override fun close() {
            isConnected = false
        }
    }
}
