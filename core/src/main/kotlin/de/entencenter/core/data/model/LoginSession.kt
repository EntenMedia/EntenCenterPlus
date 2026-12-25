package de.entencenter.core.data.model

import java.util.UUID

/**
 * Authentifizierungsmethode für eine NAS- oder Dienstsitzung.
 */
enum class AuthMethod {
    USERNAME_PASSWORD,
    GUEST,
    TOKENLESS,
    API_KEY,
    TOTP,
    SSH_KEY,
    CERTIFICATE,
    NTLM,
    KERBEROS,
    VPN,
    MYFRITZ,
    QUICKCONNECT
}

/**
 * Sitzungsmodell für optionale Anmeldung und tokenlose Heimnetz-Anmeldung.
 *
 * Eine Sitzung repräsentiert den angemeldeten Zustand gegenüber einem NAS oder Dienst.
 * Tokenlose Sitzungen werden im Heimnetz ohne Passwort verwendet, authentifizierte
 * Sitzungen speichern Token und Ablaufzeiten. Sensible Werte (Passwörter, Tokens)
 * werden nicht im Klartext in diesem Modell gehalten, sondern nur Referenzen oder
 * bereits verschlüsselte Repräsentationen.
 */
data class LoginSession(
    /** Eindeutige Sitzungs-ID. */
    val sessionId: String,
    /** ID des zugehörigen Benutzerprofils (null bei tokenloser Gast-Sitzung). */
    val userId: String?,
    /** ID des NAS, gegen das sich die Sitzung bezieht (optional). */
    val nasId: String?,
    /** Verwendetes Protokoll (z. B. SMB, WEBDAV, FTP, SFTP, TOKENLESS). */
    val protocol: String,
    /** Hostname oder IP-Adresse des Ziels. */
    val host: String,
    /** Port des Ziels. */
    val port: Int,
    /** Benutzername (null bei Gast- oder tokenloser Anmeldung). */
    val username: String?,
    /** Art der Authentifizierung. */
    val authMethod: AuthMethod,
    /** Verschlüsselter Token oder Token-Referenz (null, wenn nicht vorhanden). */
    val token: String?,
    /** Verschlüsselter Refresh-Token oder Referenz (null, wenn nicht vorhanden). */
    val refreshToken: String?,
    /** Unix-Zeitstempel in Millisekunden, wann die Sitzung abläuft (null = kein Ablauf). */
    val expiresAt: Long?,
    /** Unix-Zeitstempel in Millisekunden, wann die Sitzung erstellt wurde. */
    val createdAt: Long,
    /** Unix-Zeitstempel in Millisekunden der letzten Nutzung. */
    val lastUsedAt: Long,
    /** Ob die Sitzung derzeit aktiv ist. */
    val isActive: Boolean,
    /** Ob es sich um eine tokenlose Heimnetz-Sitzung handelt. */
    val isTokenless: Boolean,
    /** Client-IP-Adresse zum Zeitpunkt der Anmeldung (optional). */
    val clientIp: String?,
    /** Eindeutige Geräte-ID. */
    val deviceId: String,
    /** User-Agent oder Gerätekennung (optional). */
    val userAgent: String?,
    /** Anzeigename des NAS (optional). */
    val nasName: String?,
    /** Referenz auf verschlüsselte NAS-Anmeldeinformationen im Keystore/Room (optional). */
    val credentialId: String?
) {

    companion object {

        /** Erstellt eine neue tokenlose Sitzung für das Heimnetz. */
        fun createTokenless(
            host: String,
            port: Int,
            deviceId: String,
            clientIp: String? = null,
            userAgent: String? = null,
            nasName: String? = null,
            nasId: String? = null
        ): LoginSession {
            val now = System.currentTimeMillis()
            return LoginSession(
                sessionId = UUID.randomUUID().toString(),
                userId = null,
                nasId = nasId,
                protocol = "TOKENLESS",
                host = host,
                port = port,
                username = null,
                authMethod = AuthMethod.TOKENLESS,
                token = null,
                refreshToken = null,
                expiresAt = null,
                createdAt = now,
                lastUsedAt = now,
                isActive = true,
                isTokenless = true,
                clientIp = clientIp,
                deviceId = deviceId,
                userAgent = userAgent,
                nasName = nasName,
                credentialId = null
            )
        }

        /** Erstellt eine neue authentifizierte Sitzung. */
        fun createAuthenticated(
            sessionId: String = UUID.randomUUID().toString(),
            userId: String,
            nasId: String? = null,
            protocol: String,
            host: String,
            port: Int,
            username: String,
            authMethod: AuthMethod,
            token: String? = null,
            refreshToken: String? = null,
            expiresAt: Long? = null,
            deviceId: String,
            clientIp: String? = null,
            userAgent: String? = null,
            nasName: String? = null,
            credentialId: String? = null
        ): LoginSession {
            val now = System.currentTimeMillis()
            return LoginSession(
                sessionId = sessionId,
                userId = userId,
                nasId = nasId,
                protocol = protocol,
                host = host,
                port = port,
                username = username,
                authMethod = authMethod,
                token = token,
                refreshToken = refreshToken,
                expiresAt = expiresAt,
                createdAt = now,
                lastUsedAt = now,
                isActive = true,
                isTokenless = false,
                clientIp = clientIp,
                deviceId = deviceId,
                userAgent = userAgent,
                nasName = nasName,
                credentialId = credentialId
            )
        }
    }

    /** Gibt true zurück, wenn die Sitzung ein Ablaufdatum hat und dieses überschritten ist. */
    fun isExpired(): Boolean = expiresAt != null && System.currentTimeMillis() > expiresAt

    /** Gibt true zurück, wenn die Sitzung aktiv und nicht abgelaufen ist. */
    fun isValid(): Boolean = isActive && !isExpired()

    /** Gibt eine Kopie mit aktualisiertem letzten Nutzungszeitpunkt zurück. */
    fun touch(): LoginSession = copy(lastUsedAt = System.currentTimeMillis())

    /** Gibt eine Kopie als deaktiviert zurück. */
    fun deactivate(): LoginSession = copy(isActive = false)

    /** Gibt eine lesbare Zusammenfassung für Logs zurück (ohne sensible Daten). */
    override fun toString(): String {
        return "LoginSession(sessionId=$sessionId, userId=$userId, nasId=$nasId, " +
                "protocol=$protocol, host=$host, port=$port, username=$username, " +
                "authMethod=$authMethod, isTokenless=$isTokenless, isActive=$isActive, " +
                "expiresAt=$expiresAt, createdAt=$createdAt, lastUsedAt=$lastUsedAt)"
    }
}
