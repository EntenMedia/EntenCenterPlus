package de.entencenter.core.network.nas

import de.entencenter.core.network.NasClient
import de.entencenter.core.network.NasConfig
import de.entencenter.core.network.NasConnection
import de.entencenter.core.network.NasResult
import de.entencenter.core.network.nas.NasErrorCode
import de.entencenter.core.network.nas.NasException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

/**
 * Verwaltet aktive NAS-Verbindungen, Sitzungslimits und den gleichzeitigen Zugriff mehrerer Geräte.
 *
 * Jede erworbene Verbindung wird referenzgezählt. Wird das Sitzungslimit aus [NasConfig.maxConcurrentSessions]
 * erreicht, liefert [acquireConnection] ein [NasResult.Failure] mit [NasErrorCode.SESSION_LIMIT].
 * Alle Operationen sind threadsicher und pro NAS-ID gesperrt.
 */
class NasConnectionManager @Inject constructor(
    private val nasClient: NasClient,
) {

    companion object {
        private const val DEFAULT_MAX_SESSIONS = 10
        private const val STALE_CONNECTION_TIMEOUT_MINUTES = 30L
    }

    private val connections = ConcurrentHashMap<String, MutableList<ActiveConnection>>()
    private val mutexes = ConcurrentHashMap<String, Mutex>()
    private val maxSessionsCache = ConcurrentHashMap<String, Int>()

    /**
     * Gibt eine offene Verbindung für das angegebene NAS zurück oder eröffnet eine neue,
     * sofern das Sitzungslimit nicht erreicht ist.
     */
    suspend fun acquireConnection(nasId: String): NasResult<NasConnection> =
        withContext(Dispatchers.IO) {
            val mutex = mutexFor(nasId)
            mutex.withLock {
                val config = nasClient.getConfig(nasId) ?: return@withLock failure(NasErrorCode.NOT_FOUND, "Keine Konfiguration für NAS $nasId vorhanden")

                val maxSessions = maxSessionsCache.getOrPut(nasId) {
                    config.maxConcurrentSessions.coerceAtLeast(1)
                }

                val active = connections.getOrPut(nasId) { mutableListOf() }
                purgeClosed(active)

                val reusable = active.firstOrNull { it.connection.isOpen && !it.connection.isClosed }
                if (reusable != null) {
                    reusable.referenceCount++
                    reusable.lastUsed = System.currentTimeMillis()
                    success(reusable.connection)
                } else if (active.count { it.connection.isOpen && !it.connection.isClosed } >= maxSessions) {
                    failure(
                        NasErrorCode.SESSION_LIMIT,
                        "Sitzungslimit ($maxSessions) für NAS $nasId erreicht"
                    )
                } else {
                    val openResult = nasClient.openConnection(config)
                    when (openResult) {
                        is NasResult.Success -> {
                            val connection = openResult.data
                            active.add(ActiveConnection(connection, 1, System.currentTimeMillis()))
                            success(connection)
                        }
                        is NasResult.Failure.Error -> {
                            failure(
                                openResult.exception.code,
                                openResult.exception.message ?: "Verbindung konnte nicht geöffnet werden"
                            )
                        }
                    }
                }
            }
        }

    /**
     * Gibt eine Verbindung frei. Sinkt die Referenzzahl auf 0, wird die Verbindung geschlossen.
     */
    suspend fun releaseConnection(nasId: String, connection: NasConnection): NasResult<Unit> =
        withContext(Dispatchers.IO) {
            val mutex = mutexFor(nasId)
            mutex.withLock {
                val active = connections.getOrPut(nasId) { mutableListOf() }
                val entry = active.firstOrNull { it.connection === connection }
                if (entry == null) {
                    success(Unit)
                } else {
                    entry.referenceCount--
                    if (entry.referenceCount <= 0) {
                        active.remove(entry)
                        connection.close()
                    }
                    success(Unit)
                }
            }
        }

    /**
     * Schließt alle aktiven Verbindungen für ein NAS und entfernt sie aus der Verwaltung.
     */
    suspend fun closeAllConnections(nasId: String): NasResult<Unit> =
        withContext(Dispatchers.IO) {
            val mutex = mutexFor(nasId)
            mutex.withLock {
                val active = connections.getOrPut(nasId) { mutableListOf() }
                active.forEach { it.connection.close() }
                active.clear()
                success(Unit)
            }
        }

    /**
     * Gibt die Anzahl aktuell offener Sitzungen für ein NAS zurück.
     */
    fun getActiveSessionCount(nasId: String): Int {
        val active = connections[nasId]
        return active?.count { it.connection.isOpen && !it.connection.isClosed } ?: 0
    }

    /**
     * Gibt das konfigurierte Sitzungslimit für ein NAS zurück.
     */
    fun getMaxSessions(nasId: String): Int {
        return maxSessionsCache[nasId] ?: DEFAULT_MAX_SESSIONS
    }

    /**
     * Prüft, ob das Sitzungslimit für ein NAS erreicht ist.
     */
    fun isSessionLimitReached(nasId: String): Boolean {
        return getActiveSessionCount(nasId) >= getMaxSessions(nasId)
    }

    /**
     * Prüft Erreichbarkeit und Anmeldung für eine [NasConfig].
     */
    suspend fun testReachability(config: NasConfig): NasResult<Boolean> =
        withContext(Dispatchers.IO) {
            nasClient.testConnection(config)
        }

    /**
     * Bereinigt Verbindungen, die länger als [STALE_CONNECTION_TIMEOUT_MINUTES] Minuten nicht verwendet wurden
     * und keine aktiven Referenzen mehr haben. Gibt die Anzahl bereinigter Verbindungen zurück.
     */
    suspend fun cleanupStaleConnections(): NasResult<Int> =
        withContext(Dispatchers.IO) {
            var cleaned = 0
            val cutoff = System.currentTimeMillis() - (STALE_CONNECTION_TIMEOUT_MINUTES * 60 * 1000)
            for ((nasId, active) in connections.toList()) {
                val mutex = mutexFor(nasId)
                mutex.withLock {
                    val stale = active.filter { it.referenceCount <= 0 && it.lastUsed < cutoff }
                    stale.forEach { it.connection.close() }
                    active.removeAll(stale)
                    cleaned += stale.size
                }
            }
            success(cleaned)
        }

    /**
     * Gibt detaillierte Verbindungsinformationen für ein NAS zurück.
     * Der Zugriff auf die Verbindungsliste ist mutex-geschützt; es werden keine neuen Einträge angelegt.
     */
    suspend fun getConnectionInfo(nasId: String): ConnectionInfo =
        withContext(Dispatchers.IO) {
            val mutex = mutexFor(nasId)
            mutex.withLock {
                val active = connections[nasId] ?: emptyList()
                val open = active.filter { it.connection.isOpen && !it.connection.isClosed }
                ConnectionInfo(
                    nasId = nasId,
                    activeSessions = open.size,
                    maxSessions = getMaxSessions(nasId),
                    isLimitReached = open.size >= getMaxSessions(nasId),
                    connections = active.map { it.toDetail() }
                )
            }
        }

    /**
     * Schließt alle verwalteten Verbindungen (z. B. beim Beenden der App).
     */
    suspend fun shutdown(): NasResult<Unit> =
        withContext(Dispatchers.IO) {
            for (nasId in connections.keys.toList()) {
                closeAllConnections(nasId)
            }
            connections.clear()
            mutexes.clear()
            maxSessionsCache.clear()
            success(Unit)
        }

    private fun mutexFor(nasId: String): Mutex =
        mutexes.getOrPut(nasId) { Mutex() }

    private fun purgeClosed(active: MutableList<ActiveConnection>) {
        active.removeIf { it.connection.isClosed }
    }

    private fun <T> success(data: T): NasResult<T> = NasResult.Success(data)

    private fun <T> failure(errorCode: NasErrorCode, message: String): NasResult<T> =
        NasResult.Failure.Error(NasException(message, null, errorCode, null))

    /**
     * Interne Nachverfolgung einer aktiven Verbindung inklusive Referenzzählung.
     */
    private data class ActiveConnection(
        val connection: NasConnection,
        var referenceCount: Int,
        var lastUsed: Long
    ) {
        fun toDetail(): ConnectionInfo.ConnectionDetail =
            ConnectionInfo.ConnectionDetail(
                protocol = connection.protocol.name,
                isOpen = connection.isOpen,
                referenceCount = referenceCount,
                lastUsed = lastUsed
            )
    }

    /**
     * Verbindungsinformationen für ein NAS.
     */
    data class ConnectionInfo(
        val nasId: String,
        val activeSessions: Int,
        val maxSessions: Int,
        val isLimitReached: Boolean,
        val connections: List<ConnectionInfo.ConnectionDetail>
    ) {
        data class ConnectionDetail(
            val protocol: String,
            val isOpen: Boolean,
            val referenceCount: Int,
            val lastUsed: Long
        )
    }
}
