package de.entencenter.core.network.nas

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.annotation.WorkerThread
import de.entencenter.core.R
import de.entencenter.core.data.model.NasCredential
import de.entencenter.core.network.nas.wal.WalManager
import de.entencenter.core.security.CredentialStore
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.net.InetAddress
import java.net.Socket
import java.net.UnknownHostException

sealed class NasHealthCheckResult {
    object Healthy : NasHealthCheckResult()
    data class Unhealthy(
        val exception: NasException,
        val userMessage: String,
        val step: HealthCheckStep
    ) : NasHealthCheckResult()
    data class Warning(
        val message: String,
        val step: HealthCheckStep
    ) : NasHealthCheckResult()
}

enum class HealthCheckStep {
    REACHABILITY,
    AUTHENTICATION,
    READ_PERMISSION,
    WRITE_PERMISSION,
    COMPLETED
}

class NasHealthChecker @Inject constructor(
    private val context: Context,
    private val connectionManager: NasConnectionManager,
    private val credentialStore: CredentialStore,
    private val walManager: WalManager? = null
) {

    private val connectTimeoutMs = 5000L
    private val operationTimeoutMs = 10000L

    @WorkerThread
    suspend fun checkHealth(config: NasConfig): NasHealthCheckResult =
        withContext(Dispatchers.IO) {
            val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val activeNetwork = connectivity.activeNetwork
            if (activeNetwork == null) {
                return@withContext NasHealthCheckResult.Unhealthy(
                    NasException(NasErrorCode.NETWORK, "Keine aktive Netzwerkverbindung"),
                    context.getString(R.string.error_no_internet),
                    HealthCheckStep.REACHABILITY
                )
            }
            val capabilities = connectivity.getNetworkCapabilities(activeNetwork)
            if (capabilities == null) {
                return@withContext NasHealthCheckResult.Unhealthy(
                    NasException(NasErrorCode.NETWORK, "Keine Netzwerkfähigkeiten verfügbar"),
                    context.getString(R.string.error_no_internet),
                    HealthCheckStep.REACHABILITY
                )
            }

            val isLocal = isLocalAddress(config)
            if (!isLocal && !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                return@withContext NasHealthCheckResult.Unhealthy(
                    NasException(NasErrorCode.NETWORK, "Keine Internetverbindung für Remote-NAS verfügbar"),
                    context.getString(R.string.error_no_internet),
                    HealthCheckStep.REACHABILITY
                )
            }

            val reachability = checkReachability(config)
            if (reachability != null) return@withContext reachability

            val authentication = checkAuthentication(config)
            if (authentication != null) return@withContext authentication

            val readPermission = checkReadPermission(config)
            if (readPermission != null) return@withContext readPermission

            val writePermission = checkWritePermission(config)
            if (writePermission != null) return@withContext writePermission

            NasHealthCheckResult.Healthy
        }

    @WorkerThread
    suspend fun testConnection(config: NasConfig): NasHealthCheckResult = checkHealth(config)

    @WorkerThread
    suspend fun testConnection(config: NasConfig, credentialStore: CredentialStore): NasHealthCheckResult = checkHealth(config)

    private suspend fun checkReachability(config: NasConfig): NasHealthCheckResult.Unhealthy? {
        val useRemote = config.useRemote
        val host = config.effectiveAddress(useRemote) ?: return NasHealthCheckResult.Unhealthy(
            NasException(NasErrorCode.NETWORK, "Keine NAS-Adresse konfiguriert"),
            context.getString(R.string.error_nas_unreachable),
            HealthCheckStep.REACHABILITY
        )
        val port = config.effectivePort(useRemote, config.protocol)

        val address: InetAddress? = withTimeoutOrNull(connectTimeoutMs) {
            try {
                InetAddress.getByName(host)
            } catch (e: UnknownHostException) {
                null
            }
        }

        if (address == null) {
            return NasHealthCheckResult.Unhealthy(
                NasException(NasErrorCode.NETWORK, "Host nicht auflösbar: $host"),
                context.getString(R.string.error_nas_unreachable),
                HealthCheckStep.REACHABILITY
            )
        }

        val reachable = withTimeoutOrNull(connectTimeoutMs) {
            try {
                address.isReachable(connectTimeoutMs.toInt())
            } catch (e: IOException) {
                false
            }
        } ?: false

        if (!reachable) {
            val portOpen = withTimeoutOrNull(connectTimeoutMs) {
                Socket().use { socket ->
                    socket.connect(java.net.InetSocketAddress(address, port), connectTimeoutMs.toInt())
                    true
                }
            } ?: false

            if (!portOpen) {
                return NasHealthCheckResult.Unhealthy(
                    NasException(NasErrorCode.NETWORK, "NAS nicht erreichbar: $host:$port"),
                    context.getString(R.string.error_nas_unreachable),
                    HealthCheckStep.REACHABILITY
                )
            }
        }

        return null
    }

    private suspend fun checkAuthentication(config: NasConfig): NasHealthCheckResult? {
        val credentials = getCredentials(config) ?: return NasHealthCheckResult.Unhealthy(
            NasException(NasErrorCode.AUTH, "Keine Zugangsdaten hinterlegt"),
            context.getString(R.string.error_nas_auth),
            HealthCheckStep.AUTHENTICATION
        )

        val connection: NasConnection = acquireConnectionSafe(config) ?: return NasHealthCheckResult.Unhealthy(
            NasException(NasErrorCode.TIMEOUT, "Verbindungsaufbau zum NAS hat zu lange gedauert"),
            context.getString(R.string.error_nas_auth),
            HealthCheckStep.AUTHENTICATION
        )

        return try {
            connection.authenticate(credentials.username, credentials.password)
            null
        } catch (e: NasException) {
            NasHealthCheckResult.Unhealthy(
                e,
                context.getString(R.string.error_nas_auth),
                HealthCheckStep.AUTHENTICATION
            )
        } catch (e: Exception) {
            NasHealthCheckResult.Unhealthy(
                NasException(NasErrorCode.AUTH, e.message ?: "Unbekannter Authentifizierungsfehler", e),
                context.getString(R.string.error_nas_auth),
                HealthCheckStep.AUTHENTICATION
            )
        } finally {
            connectionManager.releaseConnection(config.id, connection)
        }
    }

    private suspend fun checkReadPermission(config: NasConfig): NasHealthCheckResult? {
        val credentials = getCredentials(config) ?: return NasHealthCheckResult.Unhealthy(
            NasException(NasErrorCode.PERMISSION, "Keine Zugangsdaten hinterlegt"),
            context.getString(R.string.error_nas_permission),
            HealthCheckStep.READ_PERMISSION
        )

        val connection: NasConnection = acquireConnectionSafe(config) ?: return NasHealthCheckResult.Unhealthy(
            NasException(NasErrorCode.TIMEOUT, "Verbindungsaufbau zum NAS hat zu lange gedauert"),
            context.getString(R.string.error_nas_permission),
            HealthCheckStep.READ_PERMISSION
        )

        return try {
            connection.authenticate(credentials.username, credentials.password)
            connection.listRoot()
            null
        } catch (e: NasException) {
            NasHealthCheckResult.Unhealthy(
                e,
                context.getString(R.string.error_nas_permission),
                HealthCheckStep.READ_PERMISSION
            )
        } catch (e: Exception) {
            NasHealthCheckResult.Unhealthy(
                NasException(NasErrorCode.PERMISSION, e.message ?: "Lesezugriff verweigert", e),
                context.getString(R.string.error_nas_permission),
                HealthCheckStep.READ_PERMISSION
            )
        } finally {
            connectionManager.releaseConnection(config.id, connection)
        }
    }

    private suspend fun checkWritePermission(config: NasConfig): NasHealthCheckResult? {
        val credentials = getCredentials(config) ?: return NasHealthCheckResult.Unhealthy(
            NasException(NasErrorCode.PERMISSION, "Keine Zugangsdaten hinterlegt"),
            context.getString(R.string.error_nas_permission),
            HealthCheckStep.WRITE_PERMISSION
        )

        val connection: NasConnection = acquireConnectionSafe(config) ?: return NasHealthCheckResult.Unhealthy(
            NasException(NasErrorCode.TIMEOUT, "Verbindungsaufbau zum NAS hat zu lange gedauert"),
            context.getString(R.string.error_nas_permission),
            HealthCheckStep.WRITE_PERMISSION
        )

        val testPath = "/.entencenter_health_check_${System.currentTimeMillis()}"

        return try {
            connection.authenticate(credentials.username, credentials.password)
            connection.createFolder(testPath)
            connection.delete(testPath)
            null
        } catch (e: NasException) {
            NasHealthCheckResult.Warning(
                context.getString(R.string.error_nas_permission),
                HealthCheckStep.WRITE_PERMISSION
            )
        } catch (e: Exception) {
            NasHealthCheckResult.Warning(
                context.getString(R.string.error_nas_permission),
                HealthCheckStep.WRITE_PERMISSION
            )
        } finally {
            connectionManager.releaseConnection(config.id, connection)
        }
    }

    private suspend fun acquireConnectionSafe(config: NasConfig): NasConnection? {
        return withTimeoutOrNull(operationTimeoutMs) {
            connectionManager.acquireConnection(config.id)
        }?.let { result ->
            when (result) {
                is NasResult.Success<*> -> result.data as NasConnection
                is NasResult.Failure<*> -> null
            }
        }
    }

    private fun getCredentials(config: NasConfig): NasCredential? {
        return credentialStore.getCredential(config.id)
    }

    private fun isLocalAddress(config: NasConfig): Boolean {
        if (!config.useRemote) return true
        val address = config.effectiveAddress(false) ?: return false
        return isLocalAddressString(address)
    }

    private fun isLocalAddressString(address: String): Boolean {
        return address == "127.0.0.1" ||
            address == "::1" ||
            address.startsWith("10.") ||
            address.startsWith("192.168.") ||
            (address.startsWith("172.") && isInRange172(address)) ||
            address.startsWith("fe80:")
    }

    private fun isInRange172(address: String): Boolean {
        val parts = address.split(".")
        if (parts.size < 2) return false
        return parts[1].toIntOrNull()?.let { it in 16..31 } ?: false
    }
}
