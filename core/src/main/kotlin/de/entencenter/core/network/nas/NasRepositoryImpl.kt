package de.entencenter.core.network.nas

import de.entencenter.core.data.repository.NasRepository
import de.entencenter.core.network.NasClient
import de.entencenter.core.network.discovery.NasDiscovery
import de.entencenter.core.network.model.NetworkInfo
import de.entencenter.core.network.nas.wal.WalManager
import de.entencenter.core.security.CredentialStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.InputStream

class NasRepositoryImpl(
    private val nasClient: NasClient,
    private val credentialStore: CredentialStore,
    private val discovery: NasDiscovery = NasDiscovery(),
    private val healthChecker: NasHealthChecker = NasHealthChecker(),
    override val connectionManager: NasConnectionManager = NasConnectionManager(),
    override val walManager: WalManager = WalManager()
) : NasRepository {

    override suspend fun connect(config: NasConfig): NasResult<NasConnection> =
        withContext(Dispatchers.IO) {
            if (config.protocol == NasProtocol.SMB && config.smbVersion == SmbVersion.V1) {
                NasResult.Failure(
                    NasException(
                        NasErrorCode.UNSUPPORTED_PROTOCOL,
                        "SMB 1 ist aus Sicherheitsgründen deaktiviert"
                    )
                )
            } else {
                nasClient.openConnection(config).also { result ->
                    if (result is NasResult.Success) {
                        // Verbindung wird durch NasClient hergestellt und verwaltet
                    }
                }
            }
        }

    override suspend fun disconnect(connection: NasConnection): NasResult<Unit> =
        withContext(Dispatchers.IO) {
            val result = nasClient.close(connection)
            if (result is NasResult.Success) {
                connectionManager.close(connection)
                NasResult.Success(Unit)
            } else {
                result
            }
        }

    override suspend fun testConnection(config: NasConfig): NasResult<Boolean> =
        withContext(Dispatchers.IO) {
            healthChecker.testConnection(config, credentialStore)
        }

    override suspend fun listFolder(connection: NasConnection, path: String): NasResult<List<NasFile>> =
        withContext(Dispatchers.IO) {
            nasClient.listFolder(connection, path).also { result ->
                if (result is NasResult.Success) {
                    walManager.logRead(connection.config.nasId, path, result.data.size)
                }
            }
        }

    override suspend fun getFile(connection: NasConnection, path: String): NasResult<NasFile> =
        withContext(Dispatchers.IO) {
            nasClient.getFile(connection, path)
        }

    override suspend fun openInputStream(connection: NasConnection, path: String): NasResult<InputStream> =
        withContext(Dispatchers.IO) {
            nasClient.openInputStream(connection, path)
        }

    override suspend fun createFolder(connection: NasConnection, path: String): NasResult<NasFolder> =
        withContext(Dispatchers.IO) {
            nasClient.createFolder(connection, path).also { result ->
                if (result is NasResult.Success) {
                    walManager.logWrite(connection.config.nasId, path, "MKDIR")
                }
            }
        }

    override suspend fun delete(connection: NasConnection, path: String): NasResult<Unit> =
        withContext(Dispatchers.IO) {
            nasClient.delete(connection, path).also { result ->
                if (result is NasResult.Success) {
                    walManager.logWrite(connection.config.nasId, path, "DELETE")
                }
            }
        }

    override suspend fun exists(connection: NasConnection, path: String): NasResult<Boolean> =
        withContext(Dispatchers.IO) {
            nasClient.exists(connection, path)
        }

    override fun discoverDevices(): Flow<List<NasDevice>> =
        discovery.discoverDevices().flowOn(Dispatchers.IO)

    override suspend fun healthCheck(config: NasConfig): NasResult<NetworkInfo> =
        withContext(Dispatchers.IO) {
            healthChecker.checkHealth(config, credentialStore)
        }

    override suspend fun refreshConnection(connection: NasConnection): NasResult<NasConnection> =
        withContext(Dispatchers.IO) {
            nasClient.openConnection(connection.config).also { result ->
                if (result is NasResult.Success) {
                    nasClient.close(connection)
                    connectionManager.close(connection)
                }
            }
        }
}
