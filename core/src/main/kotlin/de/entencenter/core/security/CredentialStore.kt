package de.entencenter.core.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Speichert Zugangsdaten verschlüsselt (AES-256-GCM) im Android Keystore.
 *
 * Der Master-Key wird durch [MasterKey.Builder] im Android Keystore erzeugt und verwaltet.
 * Die Werte liegen in einer verschlüsselten SharedPreferences-Datei vor, sodass
 * Passwörter, Token und weitere Anmeldeinformationen niemals im Klartext auf dem
 * Gerät gespeichert werden.
 */
class CredentialStore private constructor(
    private val context: Context,
    private val preferences: SharedPreferences
) {

    companion object {
        @Volatile
        private var instance: CredentialStore? = null

        fun getInstance(context: Context): CredentialStore {
            return instance ?: synchronized(this) {
                instance ?: create(context.applicationContext).also { instance = it }
            }
        }

        private fun create(context: Context): CredentialStore {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            val prefs = EncryptedSharedPreferences.create(
                context,
                "entencenter_credentials",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
            return CredentialStore(context, prefs)
        }
    }

    data class Credential(
        val username: String? = null,
        val password: String? = null,
        val token: String? = null,
        val extra: Map<String, String> = emptyMap()
    )

    private fun serverKey(serverId: String) = "credential_${sanitizeKey(serverId)}"

    private fun extraKeysKey(serverId: String) = "${serverKey(serverId)}_extra_keys"

    private fun extraKey(serverId: String, key: String) = "${serverKey(serverId)}_extra_${sanitizeKey(key)}"

    private fun sanitizeKey(value: String): String = value.replace(Regex("[^a-zA-Z0-9_.-]"), "_")

    fun saveCredential(
        serverId: String,
        username: String? = null,
        password: String? = null,
        token: String? = null,
        extra: Map<String, String> = emptyMap()
    ) {
        val edit = preferences.edit()

        username?.let { edit.putString("${serverKey(serverId)}_username", it) }
            ?: edit.remove("${serverKey(serverId)}_username")
        password?.let { edit.putString("${serverKey(serverId)}_password", it) }
            ?: edit.remove("${serverKey(serverId)}_password")
        token?.let { edit.putString("${serverKey(serverId)}_token", it) }
            ?: edit.remove("${serverKey(serverId)}_token")

        val oldExtraKeys = (preferences.getString(extraKeysKey(serverId), "") ?: "")
            .split("|")
            .filter { it.isNotEmpty() }
        oldExtraKeys.forEach { edit.remove(extraKey(serverId, it)) }

        val newExtraKeys = extra.keys.joinToString("|")
        edit.putString(extraKeysKey(serverId), newExtraKeys)
        extra.forEach { (key, value) ->
            edit.putString(extraKey(serverId, key), value)
        }

        edit.apply()
    }

    fun getCredential(serverId: String): Credential? {
        val username = preferences.getString("${serverKey(serverId)}_username", null)
        val password = preferences.getString("${serverKey(serverId)}_password", null)
        val token = preferences.getString("${serverKey(serverId)}_token", null)

        val extraKeysRaw = preferences.getString(extraKeysKey(serverId), null) ?: ""
        val extra = if (extraKeysRaw.isBlank()) {
            emptyMap()
        } else {
            extraKeysRaw.split("|")
                .filter { it.isNotEmpty() }
                .associate { key ->
                    key to (preferences.getString(extraKey(serverId, key), "") ?: "")
                }
        }

        if (username == null && password == null && token == null && extra.isEmpty()) {
            return null
        }

        return Credential(username, password, token, extra)
    }

    fun removeCredential(serverId: String) {
        val edit = preferences.edit()

        edit.remove("${serverKey(serverId)}_username")
        edit.remove("${serverKey(serverId)}_password")
        edit.remove("${serverKey(serverId)}_token")

        val extraKeysRaw = preferences.getString(extraKeysKey(serverId), "") ?: ""
        extraKeysRaw.split("|").filter { it.isNotEmpty() }.forEach {
            edit.remove(extraKey(serverId, it))
        }
        edit.remove(extraKeysKey(serverId))

        edit.apply()
    }

    fun credentialExists(serverId: String): Boolean {
        return preferences.contains("${serverKey(serverId)}_username") ||
            preferences.contains("${serverKey(serverId)}_password") ||
            preferences.contains("${serverKey(serverId)}_token") ||
            preferences.contains(extraKeysKey(serverId))
    }

    fun clearAllCredentials() {
        preferences.edit().clear().apply()
    }
}
