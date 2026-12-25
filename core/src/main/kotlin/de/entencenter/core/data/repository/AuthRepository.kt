package de.entencenter.core.data.repository

import de.entencenter.core.security.CredentialStore
import de.entencenter.core.security.KeystoreHelper
import de.entencenter.core.security.PasswordHasher
import de.entencenter.core.security.PasswordHash
import de.entencenter.core.security.SecurityException
import de.entencenter.core.data.model.LoginSession
import de.entencenter.core.data.model.NasCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.util.Base64
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private const val KEY_AUTH_TOKEN = "auth_token"
private const val KEY_AUTH_EXPIRES_AT = "auth_expires_at"
private const val KEY_AUTH_USER_ID = "auth_user_id"
private const val KEY_AUTH_NAS_ID = "auth_nas_id"
private const val KEY_AUTH_TOKENLESS = "auth_tokenless"
private const val KEY_NAS_CREDENTIAL_PREFIX = "nas_credential_"
private const val KEY_NAS_PASSWORD_HASH_PREFIX = "nas_password_hash_"
private const val KEY_NAS_SALT_PREFIX = "nas_salt_"

@Singleton
class AuthRepository @Inject constructor(
    private val credentialStore: CredentialStore,
    private val keystoreHelper: KeystoreHelper,
    private val passwordHasher: PasswordHasher
) {

    private val json = Json { ignoreUnknownKeys = true }

    private val _session = MutableStateFlow<LoginSession?>(null)
    val session: Flow<LoginSession?> = _session.asStateFlow()

    /**
     * Lädt die zuletzt gespeicherte Sitzung aus dem sicheren Speicher.
     */
    suspend fun loadSession() = withContext(Dispatchers.IO) {
        val token = credentialStore.getString(KEY_AUTH_TOKEN) ?: return@withContext
        val expiresAt = credentialStore.getString(KEY_AUTH_EXPIRES_AT)?.toLongOrNull() ?: 0L
        if (expiresAt <= System.currentTimeMillis()) {
            clearAuthTokenInternal()
            _session.value = null
            return@withContext
        }
        val userId = credentialStore.getString(KEY_AUTH_USER_ID) ?: ""
        val rawNasId = credentialStore.getString(KEY_AUTH_NAS_ID)
        val nasId = rawNasId?.takeIf { it.isNotEmpty() }
        val isTokenless = credentialStore.getString(KEY_AUTH_TOKENLESS)?.toBoolean() ?: false

        _session.value = LoginSession(
            token = token,
            expiresAt = expiresAt,
            userId = userId,
            nasId = nasId,
            isTokenless = isTokenless
        )
    }

    /**
     * Anmeldung mit Benutzername und Passwort. Erstellt eine Sitzung und speichert
     * das Token verschlüsselt im CredentialStore. Bestehende NAS-Passworthashs werden
     * zur Verifizierung herangezogen, neue Hashs werden bei Bedarf angelegt.
     * NAS-Konfigurationsdaten bleiben bei Abmeldung erhalten.
     */
    suspend fun login(username: String, password: String, nasId: String? = null): LoginSession = withContext(Dispatchers.IO) {
        nasId?.let { nas ->
            val storedHash = credentialStore.getString("$KEY_NAS_PASSWORD_HASH_PREFIX$nas")
            val storedSalt = credentialStore.getString("$KEY_NAS_SALT_PREFIX$nas")
            if (storedHash != null && storedSalt != null) {
                val salt = Base64.getDecoder().decode(storedSalt)
                val passwordHash = PasswordHash.fromEncodedString(storedHash)
                if (!passwordHasher.verifyPassword(password, passwordHash)) {
                    throw SecurityException("Ungültiger Benutzername oder Passwort")
                }
            } else {
                val salt = passwordHasher.generateSalt()
                val hash = passwordHasher.hashPassword(password, salt)
                credentialStore.storeString("$KEY_NAS_PASSWORD_HASH_PREFIX$nas", hash.toEncodedString())
                credentialStore.storeString("$KEY_NAS_SALT_PREFIX$nas", Base64.getEncoder().encodeToString(salt))
            }
        }

        val token = UUID.randomUUID().toString() + UUID.randomUUID().toString()
        val expiresAt = System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000

        val session = LoginSession(
            token = token,
            expiresAt = expiresAt,
            userId = username,
            nasId = nasId,
            isTokenless = false
        )

        credentialStore.storeString(KEY_AUTH_TOKEN, token)
        credentialStore.storeString(KEY_AUTH_EXPIRES_AT, expiresAt.toString())
        credentialStore.storeString(KEY_AUTH_USER_ID, username)
        credentialStore.storeString(KEY_AUTH_NAS_ID, nasId ?: "")
        credentialStore.storeString(KEY_AUTH_TOKENLESS, "false")

        _session.value = session
        session
    }

    /**
     * Tokenlose Anmeldung im Heimnetz (falls vom NAS/Admin erlaubt).
     */
    suspend fun loginTokenless(nasId: String): LoginSession = withContext(Dispatchers.IO) {
        val token = "tokenless_${UUID.randomUUID()}"
        val expiresAt = System.currentTimeMillis() + 24L * 60 * 60 * 1000

        val session = LoginSession(
            token = token,
            expiresAt = expiresAt,
            userId = "guest",
            nasId = nasId,
            isTokenless = true
        )

        credentialStore.storeString(KEY_AUTH_TOKEN, token)
        credentialStore.storeString(KEY_AUTH_EXPIRES_AT, expiresAt.toString())
        credentialStore.storeString(KEY_AUTH_USER_ID, "guest")
        credentialStore.storeString(KEY_AUTH_NAS_ID, nasId)
        credentialStore.storeString(KEY_AUTH_TOKENLESS, "true")

        _session.value = session
        session
    }

    /**
     * Gibt die aktuelle Sitzung zurück, falls vorhanden.
     */
    fun getCurrentSession(): LoginSession? = _session.value

    /**
     * Prüft, ob eine gültige, nicht abgelaufene Sitzung vorliegt.
     */
    fun isAuthenticated(): Boolean {
        val session = _session.value
        return session != null && session.expiresAt > System.currentTimeMillis()
    }

    /**
     * Meldet den Benutzer ab und entfernt nur die Authentifizierungssitzung.
     * Gespeicherte NAS-Anmeldeinformationen bleiben erhalten.
     */
    suspend fun logout() = withContext(Dispatchers.IO) {
        clearAuthTokenInternal()
        _session.value = null
    }

    /**
     * Speichert ein Authentifizierungs-Token mit Ablaufzeit.
     */
    suspend fun storeAuthToken(token: String, expiresAt: Long) = withContext(Dispatchers.IO) {
        credentialStore.storeString(KEY_AUTH_TOKEN, token)
        credentialStore.storeString(KEY_AUTH_EXPIRES_AT, expiresAt.toString())
        _session.update { current ->
            current?.copy(token = token, expiresAt = expiresAt)
        }
    }

    /**
     * Liefert das gespeicherte Token, sofern es noch gültig ist.
     */
    suspend fun getAuthToken(): String? = withContext(Dispatchers.IO) {
        val token = credentialStore.getString(KEY_AUTH_TOKEN)
        val expiresAt = credentialStore.getString(KEY_AUTH_EXPIRES_AT)?.toLongOrNull() ?: 0L
        if (token != null && expiresAt > System.currentTimeMillis()) token else null
    }

    /**
     * Entfernt das gespeicherte Token.
     */
    suspend fun clearAuthToken() = withContext(Dispatchers.IO) {
        clearAuthTokenInternal()
    }

    private suspend fun clearAuthTokenInternal() = withContext(Dispatchers.IO) {
        credentialStore.removeString(KEY_AUTH_TOKEN)
        credentialStore.removeString(KEY_AUTH_EXPIRES_AT)
        credentialStore.removeString(KEY_AUTH_USER_ID)
        credentialStore.removeString(KEY_AUTH_NAS_ID)
        credentialStore.removeString(KEY_AUTH_TOKENLESS)
    }

    /**
     * Speichert verschlüsselte NAS-Anmeldeinformationen für eine NAS-ID.
     */
    suspend fun storeNasCredential(nasId: String, credential: NasCredential) = withContext(Dispatchers.IO) {
        val key = "$KEY_NAS_CREDENTIAL_PREFIX$nasId"
        val jsonString = json.encodeToString(NasCredential.serializer(), credential)
        credentialStore.storeString(key, jsonString)
    }

    /**
     * Liefert die gespeicherten NAS-Anmeldeinformationen für eine NAS-ID.
     */
    suspend fun getNasCredential(nasId: String): NasCredential? = withContext(Dispatchers.IO) {
        val key = "$KEY_NAS_CREDENTIAL_PREFIX$nasId"
        val jsonString = credentialStore.getString(key) ?: return@withContext null
        return@withContext try {
            json.decodeFromString(NasCredential.serializer(), jsonString)
        } catch (e: Exception) {
            throw SecurityException("Fehler beim Dekodieren der NAS-Anmeldeinformationen", e)
        }
    }

    /**
     * Entfernt die gespeicherten NAS-Anmeldeinformationen für eine NAS-ID.
     */
    suspend fun removeNasCredential(nasId: String) = withContext(Dispatchers.IO) {
        credentialStore.removeString("$KEY_NAS_CREDENTIAL_PREFIX$nasId")
        credentialStore.removeString("$KEY_NAS_PASSWORD_HASH_PREFIX$nasId")
        credentialStore.removeString("$KEY_NAS_SALT_PREFIX$nasId")
    }

    /**
     * Hasht ein Passwort mit salted scrypt über den Hasher und liefert den
     * kodierten Hash als String zurück.
     */
    suspend fun hashPassword(password: String, salt: ByteArray): String = withContext(Dispatchers.IO) {
        passwordHasher.hashPassword(password, salt).toEncodedString()
    }

    /**
     * Verifiziert ein Passwort gegen einen gespeicherten, kodierten Hash.
     */
    suspend fun verifyPassword(password: String, hash: String): Boolean = withContext(Dispatchers.IO) {
        passwordHasher.verifyPassword(password, PasswordHash.fromEncodedString(hash))
    }

    /**
     * Wirft eine [SecurityException], falls keine gültige Sitzung vorliegt.
     */
    suspend fun requireAuthenticated() = withContext(Dispatchers.IO) {
        if (!isAuthenticated()) {
            throw SecurityException("Keine gültige Authentifizierungssitzung vorhanden")
        }
    }
}
