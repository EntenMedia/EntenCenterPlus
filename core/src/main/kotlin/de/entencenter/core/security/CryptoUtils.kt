package de.entencenter.core.security

import android.content.Context
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import java.nio.charset.StandardCharsets
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CryptoUtils @Inject constructor(
    @ApplicationContext private val context: Context
) {

    companion object {
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_SIZE_BYTES = 12
        private const val TAG_SIZE_BITS = 128
    }

    /**
     * Verschlüsselt einen Klartext-String mit AES-256-GCM.
     * Das Ergebnis ist ein Base64-kodierter String, der den IV (12 Bytes) vorangestellt enthält.
     */
    fun encrypt(plaintext: String): String {
        val key = KeystoreHelper.getInstance().getOrGenerateCredentialKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)

        val iv = cipher.iv
        val plaintextBytes = plaintext.toByteArray(StandardCharsets.UTF_8)
        val ciphertext = cipher.doFinal(plaintextBytes)

        val combined = ByteArray(IV_SIZE_BYTES + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, IV_SIZE_BYTES)
        System.arraycopy(ciphertext, 0, combined, IV_SIZE_BYTES, ciphertext.size)

        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    /**
     * Entschlüsselt einen zuvor mit [encrypt] erstellten Base64-String.
     */
    fun decrypt(ciphertext: String): String {
        val combined = Base64.decode(ciphertext, Base64.NO_WRAP)
        if (combined.size <= IV_SIZE_BYTES) {
            throw IllegalArgumentException("Verschlüsselte Daten sind zu kurz oder ungültig")
        }

        val iv = combined.copyOfRange(0, IV_SIZE_BYTES)
        val actualCiphertext = combined.copyOfRange(IV_SIZE_BYTES, combined.size)

        val key = KeystoreHelper.getInstance().getOrGenerateCredentialKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val spec = GCMParameterSpec(TAG_SIZE_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, key, spec)

        val decrypted = cipher.doFinal(actualCiphertext)
        return String(decrypted, StandardCharsets.UTF_8)
    }

    /**
     * Verschlüsselt ein rohes Byte-Array und gibt IV + Ciphertext zurück.
     */
    fun encryptBytes(data: ByteArray): ByteArray {
        val key = KeystoreHelper.getInstance().getOrGenerateCredentialKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)

        val iv = cipher.iv
        val ciphertext = cipher.doFinal(data)

        val combined = ByteArray(IV_SIZE_BYTES + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, IV_SIZE_BYTES)
        System.arraycopy(ciphertext, 0, combined, IV_SIZE_BYTES, ciphertext.size)
        return combined
    }

    /**
     * Entschlüsselt ein Byte-Array im Format IV + Ciphertext.
     */
    fun decryptBytes(data: ByteArray): ByteArray {
        if (data.size <= IV_SIZE_BYTES) {
            throw IllegalArgumentException("Verschlüsselte Daten sind zu kurz oder ungültig")
        }

        val iv = data.copyOfRange(0, IV_SIZE_BYTES)
        val actualCiphertext = data.copyOfRange(IV_SIZE_BYTES, data.size)

        val key = KeystoreHelper.getInstance().getOrGenerateCredentialKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val spec = GCMParameterSpec(TAG_SIZE_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, key, spec)

        return cipher.doFinal(actualCiphertext)
    }

    /**
     * Löscht den Schlüssel aus dem Keystore. Bestehende verschlüsselte Daten sind dann nicht mehr lesbar.
     */
    fun deleteKey(): Boolean {
        return KeystoreHelper.getInstance().deleteKey(KeystoreHelper.CREDENTIAL_KEY_ALIAS)
    }
}
