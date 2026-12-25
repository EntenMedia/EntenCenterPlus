package de.entencenter.core.network.nas

/**
 * Einheitliches Ergebnis aller NAS-Operationen.
 *
 * Jede NAS-Operation gibt ein [NasResult] zurück, sodass Aufrufer
 * explizit mit Erfolg und Fehler umgehen müssen.
 */
sealed class NasResult<out T> {

    /**
     * Erfolgreiches Ergebnis mit optionalen Metadaten.
     */
    data class Success<out T>(
        val data: T,
        val metadata: NasResultMetadata = NasResultMetadata()
    ) : NasResult<T>()

    /**
     * Fehlgeschlagenes Ergebnis.
     */
    sealed class Failure : NasResult<Nothing>() {

        /**
         * Allgemeiner Fehler, der durch eine [NasException] beschrieben wird.
         */
        data class Error(
            val exception: NasException,
            val retryable: Boolean = false
        ) : Failure()

        /**
         * Das NAS ist unter der angegebenen Adresse nicht erreichbar.
         */
        data class NetworkUnreachable(
            val host: String,
            val port: Int,
            val underlying: Exception? = null
        ) : Failure()

        /**
         * Die Authentifizierung am NAS ist fehlgeschlagen.
         */
        data class AuthenticationFailed(
            val nasId: String,
            val username: String?,
            val underlying: NasException? = null
        ) : Failure()

        /**
         * Der angemeldete Benutzer hat keine Berechtigung für die angeforderte Operation.
         */
        data class PermissionDenied(
            val path: String,
            val operation: String
        ) : Failure()

        /**
         * Das angeforderte Protokoll wird nicht unterstützt oder ist für dieses NAS deaktiviert.
         */
        data class ProtocolNotSupported(
            val protocol: String,
            val detail: String? = null
        ) : Failure()

        /**
         * Die angeforderte Datei oder der Ordner wurde nicht gefunden.
         */
        data class NotFound(
            val path: String
        ) : Failure()

        /**
         * Die Operation ist vor Ablauf des Timeouts nicht abgeschlossen worden.
         */
        data class Timeout(
            val operation: String,
            val timeoutMs: Long
        ) : Failure()

        /**
         * Ein Konflikt wurde erkannt (z. B. gleichzeitige Änderung durch ein anderes Gerät).
         */
        data class Conflict(
            val message: String,
            val currentVersion: Long?
        ) : Failure()

        /**
         * Die Operation wurde abgebrochen.
         */
        data class Canceled(
            val reason: String? = null
        ) : Failure()

        /**
         * Ein lokaler Speicherfehler ist aufgetreten (z. B. Cache oder WAL).
         */
        data class StorageError(
            val message: String,
            val underlying: Exception? = null
        ) : Failure()

        /**
         * Ein DRM-bezogener Fehler bei der Medienwiedergabe oder Aufnahme.
         */
        data class DrmError(
            val message: String
        ) : Failure()
    }

    companion object {

        /**
         * Erstellt ein erfolgreiches Ergebnis.
         */
        fun <T> success(data: T, metadata: NasResultMetadata = NasResultMetadata()): NasResult<T> =
            Success(data, metadata)

        /**
         * Erstellt ein Fehlerergebnis aus einer [NasException].
         */
        fun failure(exception: NasException, retryable: Boolean = false): NasResult<Nothing> =
            Failure.Error(exception, retryable)

        /**
         * Erstellt ein Netzwerk-nicht-erreichbar-Ergebnis.
         */
        fun networkUnreachable(host: String, port: Int, underlying: Exception? = null): NasResult<Nothing> =
            Failure.NetworkUnreachable(host, port, underlying)

        /**
         * Erstellt ein Authentifizierungsfehler-Ergebnis.
         */
        fun authenticationFailed(
            nasId: String,
            username: String?,
            underlying: NasException? = null
        ): NasResult<Nothing> =
            Failure.AuthenticationFailed(nasId, username, underlying)

        /**
         * Erstellt ein Berechtigungsfehler-Ergebnis.
         */
        fun permissionDenied(path: String, operation: String): NasResult<Nothing> =
            Failure.PermissionDenied(path, operation)

        /**
         * Erstellt ein Protokoll-nicht-unterstützt-Ergebnis.
         */
        fun protocolNotSupported(protocol: String, detail: String? = null): NasResult<Nothing> =
            Failure.ProtocolNotSupported(protocol, detail)

        /**
         * Erstellt ein nicht-gefunden-Ergebnis.
         */
        fun notFound(path: String): NasResult<Nothing> =
            Failure.NotFound(path)

        /**
         * Erstellt ein Timeout-Ergebnis.
         */
        fun timeout(operation: String, timeoutMs: Long): NasResult<Nothing> =
            Failure.Timeout(operation, timeoutMs)

        /**
         * Erstellt ein Konflikt-Ergebnis.
         */
        fun conflict(message: String, currentVersion: Long? = null): NasResult<Nothing> =
            Failure.Conflict(message, currentVersion)

        /**
         * Erstellt ein abgebrochenes Ergebnis.
         */
        fun canceled(reason: String? = null): NasResult<Nothing> =
            Failure.Canceled(reason)

        /**
         * Erstellt einen Speicherfehler.
         */
        fun storageError(message: String, underlying: Exception? = null): NasResult<Nothing> =
            Failure.StorageError(message, underlying)

        /**
         * Erstellt einen DRM-Fehler.
         */
        fun drmError(message: String): NasResult<Nothing> =
            Failure.DrmError(message)
    }

    // ------------------------------------------------------------------
    // Hilfseigenschaften
    // ------------------------------------------------------------------

    /** Gibt `true` zurück, wenn dieses Ergebnis ein [Success] ist. */
    val isSuccess: Boolean get() = this is Success<*>

    /** Gibt `true` zurück, wenn dieses Ergebnis ein [Failure] ist. */
    val isFailure: Boolean get() = this is Failure

    /** Gibt die enthaltene [NasException] zurück, falls dies ein [Failure.Error] ist, andernfalls `null`. */
    val exceptionOrNull: NasException? get() {
        return when (this) {
            is Failure.Error -> exception
            else -> null
        }
    }

    // ------------------------------------------------------------------
    // Transformationen
    // ------------------------------------------------------------------

    /**
     * Transformiert den Erfolgswert mit [transform] und lässt Fehler unverändert.
     */
    fun <R> map(transform: (T) -> R): NasResult<R> {
        return when (this) {
            is Success -> Success(transform(data), metadata)
            is Failure -> this
        }
    }

    /**
     * Transformiert den Erfolgswert mit [transform], die selbst ein [NasResult] zurückgibt.
     * Fehler werden kurzgeschlossen.
     */
    fun <R> flatMap(transform: (T) -> NasResult<R>): NasResult<R> {
        return when (this) {
            is Success -> transform(data)
            is Failure -> this
        }
    }

    /**
     * Gibt den Erfolgswert zurück oder [default], falls dies ein Fehler ist.
     */
    fun getOrDefault(default: () -> T): T {
        return when (this) {
            is Success -> data
            is Failure -> default()
        }
    }

    /**
     * Gibt den Erfolgswert zurück oder wirft die enthaltene Ausnahme.
     */
    fun getOrThrow(): T {
        return when (this) {
            is Success -> data
            is Failure.Error -> throw exception
            is Failure.NetworkUnreachable -> throw NasException(
                NasException.Code.NETWORK,
                "Netzwerk nicht erreichbar: $host:$port",
                underlying
            )
            is Failure.AuthenticationFailed -> throw underlying ?: NasException(
                NasException.Code.AUTH,
                "Authentifizierung fehlgeschlagen für NAS $nasId (Benutzer: $username)"
            )
            is Failure.PermissionDenied -> throw NasException(
                NasException.Code.PERMISSION,
                "Keine Berechtigung für $operation auf $path"
            )
            is Failure.ProtocolNotSupported -> throw NasException(
                NasException.Code.UNSUPPORTED_PROTOCOL,
                "Protokoll nicht unterstützt: $protocol${detail?.let { " ($it)" } ?: ""}"
            )
            is Failure.NotFound -> throw NasException(
                NasException.Code.STORAGE,
                "Nicht gefunden: $path"
            )
            is Failure.Timeout -> throw NasException(
                NasException.Code.STORAGE,
                "Timeout bei $operation nach $timeoutMs ms"
            )
            is Failure.Conflict -> throw NasException(
                NasException.Code.CONFLICT,
                message
            )
            is Failure.Canceled -> throw NasException(
                NasException.Code.CANCELED,
                reason ?: "Operation abgebrochen"
            )
            is Failure.StorageError -> throw NasException(
                NasException.Code.STORAGE,
                message,
                underlying
            )
            is Failure.DrmError -> throw NasException(
                NasException.Code.DRM,
                message
            )
        }
    }

    /**
     * Führt [action] aus, wenn dieses Ergebnis ein [Success] ist.
     */
    fun onSuccess(action: (T) -> Unit) {
        if (this is Success) {
            action(data)
        }
    }

    /**
     * Führt [action] aus, wenn dieses Ergebnis ein [Failure] ist.
     */
    fun onFailure(action: (Failure) -> Unit) {
        if (this is Failure) {
            action(this)
        }
    }
}

/**
 * Metadaten zu einem erfolgreichen NAS-Ergebnis.
 */
data class NasResultMetadata(
    /** Zeitstempel des Ergebnisses in Millisekunden seit der Epoche. */
    val timestampMs: Long = System.currentTimeMillis(),
    /** Quelle des Ergebnisses (z. B. Protokollname oder NAS-ID). */
    val source: String? = null,
    /** Ob die Daten aus dem lokalen Cache stammen. */
    val fromCache: Boolean = false,
    /** Zusätzliche, protokollspezifische Informationen. */
    val extra: Map<String, String> = emptyMap()
)
