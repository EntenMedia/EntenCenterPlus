package de.entencenter.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.KeyStoreException
import java.security.NoSuchAlgorithmException
import java.security.UnrecoverableKeyException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class KeystoreHelper private constructor() {

    private val keyStore: KeyStore
    private val lock = Any()

    companion object {
        @Volatile
        private var instance: KeystoreHelper? = null

        const val CREDENTIAL_KEY_ALIAS = "de.entencenter.core.security.credentials"
        const val TOKEN_KEY_ALIAS = "de.entencenter.core.security.tokens"

        fun getInstance(): KeystoreHelper {
            return instance ?: synchronized(this) {
                instance ?: KeystoreHelper().also { instance = it }
            }
        }
    }

    init {
        keyStore = KeyStore.getInstance("AndroidKeyStore")
        try {
            keyStore.load(null)
        } catch (e: Exception) {
            throw SecurityException("Keystore konnte nicht initialisiert werden", e)
        }
    }

    fun keyExists(alias: String): Boolean {
        synchronized(lock) {
            return keyStore.containsAlias(alias)
        }
    }

    fun generateKey(alias: String): Boolean {
        synchronized(lock) {
            if (keyExists(alias)) {
                return true
            }
            try {
                val spec = KeyGenParameterSpec.Builder(
                    alias,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(true)
                    .setUserAuthenticationRequired(false)
                    .setInvalidatedByBiometricEnrollment(false)
                    .build()

                val generator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES,
                    "AndroidKeyStore"
                )
                generator.init(spec)
                generator.generateKey()
                return true
            } catch (e: Exception) {
                throw SecurityException("AES-256-Schlüssel '$alias' konnte nicht generiert werden", e)
            }
        }
    }

    fun getSecretKey(alias: String): SecretKey {
        synchronized(lock) {
            if (!keyExists(alias)) {
                throw SecurityException("Schlüssel '$alias' existiert nicht im Keystore")
            }
            return try {
                val entry = keyStore.getEntry(alias, null) as? KeyStore.SecretKeyEntry
                    ?: throw SecurityException("Kein SecretKeyEntry für '$alias' gefunden")
                entry.secretKey
            } catch (e: UnrecoverableKeyException) {
                throw SecurityException("Schlüssel '$alias' ist nicht wiederherstellbar", e)
            } catch (e: KeyStoreException) {
                throw SecurityException("Keystore-Fehler beim Abruf von '$alias'", e)
            } catch (e: NoSuchAlgorithmException) {
                throw SecurityException("Algorithmus für '$alias' nicht verfügbar", e)
            }
        }
    }

    fun deleteKey(alias: String): Boolean {
        synchronized(lock) {
            if (!keyExists(alias)) {
                return false
            }
            return try {
                keyStore.deleteEntry(alias)
                true
            } catch (e: KeyStoreException) {
                throw SecurityException("Schlüssel '$alias' konnte nicht gelöscht werden", e)
            }
        }
    }

    fun getOrCreateKey(alias: String): SecretKey {
        generateKey(alias)
        return getSecretKey(alias)
    }

    fun deleteKey(context: Context, alias: String): Boolean {
        return deleteKey(alias)
    }

    fun getOrGenerateCredentialKey(): SecretKey {
        generateKey(CREDENTIAL_KEY_ALIAS)
        return getSecretKey(CREDENTIAL_KEY_ALIAS)
    }

    fun getOrGenerateTokenKey(): SecretKey {
        generateKey(TOKEN_KEY_ALIAS)
        return getSecretKey(TOKEN_KEY_ALIAS)
    }

    fun clearAllKeys(): Boolean {
        synchronized(lock) {
            val aliasesToDelete = mutableListOf<String>()
            val aliases = keyStore.aliases()
            while (aliases.hasMoreElements()) {
                val alias = aliases.nextElement() as String
                if (alias.startsWith("de.entencenter.core.security.")) {
                    aliasesToDelete.add(alias)
                }
            }
            var success = true
            for (alias in aliasesToDelete) {
                if (!deleteKey(alias)) {
                    success = false
                }
            }
            return success
        }
    }
}
