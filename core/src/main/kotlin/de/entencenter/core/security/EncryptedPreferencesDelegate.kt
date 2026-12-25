package de.entencenter.core.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty
import java.util.concurrent.ConcurrentHashMap

/**
 * Delegierte Eigenschaft für verschlüsselte Einstellungen (z. B. Zugangsdaten, Tokens).
 *
 * Die Werte werden in [EncryptedSharedPreferences] gespeichert, deren Schlüssel durch den
 * Android Keystore (AES-256-GCM) geschützt sind. Pro Preferences-Datei wird ein eigener
 * Master-Key verwendet und wiederverwendet.
 */
class EncryptedPreferencesDelegate private constructor(
    private val context: Context,
    private val preferencesName: String,
    private val masterKey: MasterKey
) : ReadWriteProperty<Any?, String> {

    private val preferences: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            context,
            preferencesName,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    override fun getValue(thisRef: Any?, property: KProperty<*>): String {
        return getString(property.name, "")
    }

    override fun setValue(thisRef: Any?, property: KProperty<*>, value: String) {
        putString(property.name, value)
    }

    fun getString(key: String, defaultValue: String = ""): String {
        return preferences.getString(key, defaultValue) ?: defaultValue
    }

    fun putString(key: String, value: String) {
        preferences.edit().putString(key, value).apply()
    }

    fun getBoolean(key: String, defaultValue: Boolean = false): Boolean {
        return preferences.getBoolean(key, defaultValue)
    }

    fun putBoolean(key: String, value: Boolean) {
        preferences.edit().putBoolean(key, value).apply()
    }

    fun getInt(key: String, defaultValue: Int = 0): Int {
        return preferences.getInt(key, defaultValue)
    }

    fun putInt(key: String, value: Int) {
        preferences.edit().putInt(key, value).apply()
    }

    fun getLong(key: String, defaultValue: Long = 0L): Long {
        return preferences.getLong(key, defaultValue)
    }

    fun putLong(key: String, value: Long) {
        preferences.edit().putLong(key, value).apply()
    }

    fun getFloat(key: String, defaultValue: Float = 0f): Float {
        return preferences.getFloat(key, defaultValue)
    }

    fun putFloat(key: String, value: Float) {
        preferences.edit().putFloat(key, value).apply()
    }

    fun remove(key: String) {
        preferences.edit().remove(key).apply()
    }

    fun contains(key: String): Boolean {
        return preferences.contains(key)
    }

    fun clear() {
        preferences.edit().clear().apply()
    }

    companion object {
        private val instances: ConcurrentHashMap<String, EncryptedPreferencesDelegate> = ConcurrentHashMap()

        fun getInstance(
            context: Context,
            preferencesName: String = "entencenter_encrypted_prefs"
        ): EncryptedPreferencesDelegate {
            val appContext = context.applicationContext
            return instances.getOrPut(preferencesName) {
                try {
                    val masterKey = MasterKey.Builder(appContext)
                        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                        .build()
                    EncryptedPreferencesDelegate(appContext, preferencesName, masterKey)
                } catch (e: Exception) {
                    throw SecurityException(
                        "Verschlüsselte Preferences konnten nicht initialisiert werden: ${e.message}",
                        e
                    )
                }
            }
        }
    }
}
