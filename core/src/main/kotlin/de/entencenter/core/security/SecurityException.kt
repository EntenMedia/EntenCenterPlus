package de.entencenter.core.security

/**
 * Basisklasse für alle sicherheitsrelevanten Fehler im EntenCenter+ Core-Modul.
 * Wird für Keystore-, Verschlüsselungs- und Authentifizierungsfehler verwendet.
 */
open class SecurityException(message: String?, cause: Throwable? = null) : Exception(message, cause) {

    constructor(message: String) : this(message, null)

    constructor(cause: Throwable?) : this(null, cause)
}

/**
 * Fehler beim Zugriff auf den Android Keystore (z. B. Schlüssel nicht gefunden,
 * Keystore nicht initialisiert, Zugriff verweigert).
 */
open class KeystoreException(message: String?, cause: Throwable? = null) : SecurityException(message, cause) {

    constructor(message: String) : this(message, null)

    constructor(cause: Throwable?) : this(null, cause)
}

/**
 * Fehler bei der Verschlüsselung oder Entschlüsselung sensibler Daten (AES-256-GCM).
 */
open class EncryptionException(message: String?, cause: Throwable? = null) : SecurityException(message, cause) {

    constructor(message: String) : this(message, null)

    constructor(cause: Throwable?) : this(null, cause)
}

/**
 * Fehler bei der Authentifizierung (z. B. ungültige Anmeldeinformationen,
 * fehlende Sitzung, abgelaufener Token).
 */
open class AuthenticationException(message: String?, cause: Throwable? = null) : SecurityException(message, cause) {

    constructor(message: String) : this(message, null)

    constructor(cause: Throwable?) : this(null, cause)
}

/**
 * Anmeldeinformationen wurden im sicheren Speicher nicht gefunden.
 */
class CredentialNotFoundException(message: String, cause: Throwable? = null) : SecurityException(message, cause)

/**
 * Die bereitgestellten Anmeldeinformationen sind ungültig.
 */
class InvalidCredentialException(message: String, cause: Throwable? = null) : SecurityException(message, cause)

/**
 * Der sichere Speicher ist nicht verfügbar oder gesperrt.
 */
class KeystoreUnavailableException(message: String, cause: Throwable? = null) : KeystoreException(message, cause)
