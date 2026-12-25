package de.entencenter.core.network.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class NtlmKerberosAuth private constructor(
    private val context: Context,
    private val keystore: KeyStore
) {

    private const val KEYSTORE_ALIAS = "de_entencenter_nas_credentials"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEY_ALGORITHM = KeyProperties.KEY_ALGORITHM_AES
    private const val KEY_SIZE = 256

    companion object {
        @Volatile
        private var INSTANCE: NtlmKerberosAuth? = null

        fun getInstance(context: Context): NtlmKerberosAuth {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: NtlmKerberosAuth(context.applicationContext, initKeystore(context)).also {
                    INSTANCE = it
                }
            }
        }

        private fun initKeystore(context: Context): KeyStore {
            return KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        }

        private fun ensureKey(context: Context) {
            val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            if (!ks.containsAlias(KEYSTORE_ALIAS)) {
                val spec = KeyGenParameterSpec.Builder(
                    KEYSTORE_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                ).apply {
                    setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    setKeySize(KEY_SIZE)
                    setUserAuthenticationRequired(false)
                    setIsStrongBoxBacked(false)
                }.build()
                KeyGenerator.getInstance(KEY_ALGORITHM, "AndroidKeyStore")
                    .init(spec)
                    .generateKey()
            }
        }
    }

    init {
        ensureKey(context)
    }

    fun saveCredentials(username: String, password: String, domain: String? = null) {
        val payload = buildString {
            append(username)
            append("\u0000")
            append(password)
            append("\u0000")
            append(domain.orEmpty())
        }
        val encrypted = encrypt(payload.toByteArray(Charsets.UTF_8))
        context.getSharedPreferences("ntlm_kerberos_creds", Context.MODE_PRIVATE)
            .edit()
            .putString("creds", Base64.getEncoder().encodeToString(encrypted))
            .apply()
    }

    fun loadCredentials(): NtlmCredentials? {
        val encoded = context.getSharedPreferences("ntlm_kerberos_creds", Context.MODE_PRIVATE)
            .getString("creds", null) ?: return null
        val encrypted = Base64.getDecoder().decode(encoded)
        val decrypted = decrypt(encrypted)
        val text = String(decrypted, Charsets.UTF_8)
        val parts = text.split("\u0000".toRegex(), limit = 3)
        return if (parts.size >= 2) {
            NtlmCredentials(parts[0], parts[1], if (parts.size > 2) parts[2] else null)
        } else null
    }

    fun clearCredentials() {
        context.getSharedPreferences("ntlm_kerberos_creds", Context.MODE_PRIVATE)
            .edit()
            .remove("creds")
            .apply()
    }

    fun createNtlmType1(domain: String? = null, workstation: String? = null): String {
        val nonce = ByteArray(8)
        SecureRandom().nextBytes(nonce)

        val domainBytes = (domain.orEmpty()).toByteArray(Charsets.UTF_8)
        val workstationBytes = (workstation.orEmpty()).toByteArray(Charsets.UTF_8)

        val signature = "NTLMSSP\0".toByteArray(Charsets.US_ASCII)
        val payload = domainBytes + workstationBytes
        val buffer = ByteArray(40 + payload.size)

        System.arraycopy(signature, 0, buffer, 0, 8)
        System.arraycopy(intToByteArrayLE(1), 0, buffer, 8, 4)
        System.arraycopy(shortToByteArrayLE(domainBytes.size
