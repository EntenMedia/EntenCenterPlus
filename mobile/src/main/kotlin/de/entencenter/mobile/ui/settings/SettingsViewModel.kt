package de.entencenter.mobile.ui.settings

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import de.entencenter.core.data.model.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.reflect.KType
import kotlin.reflect.full.declaredMemberProperties

interface AuthRepository {
    fun logout()
}

interface NasRepository {
    fun getStoredCredentials(): List<NasCredential>
    fun saveCredential(credential: NasCredential)
    fun deleteCredential(nasId: String)
    fun testConnection(nasId: String): NasConnectionResult
}

data class NasConnectionResult(val isSuccess: Boolean, val errorMessage: String? = null)

interface UserProfileRepository {
    fun getActiveProfile(): UserProfile?
    fun saveProfile(profile: UserProfile)
}

class EncryptedPreferencesDelegate(private val context: Context) {
    private val prefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            "entencenter_encrypted_prefs",
            MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build(),
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun getBoolean(key: String, default: Boolean): Boolean = prefs.getBoolean(key, default)
    fun putBoolean(key: String, value: Boolean) = prefs.edit().putBoolean(key, value).apply()
    fun getLong(key: String, default: Long): Long = prefs.getLong(key, default)
    fun putLong(key: String, value: Long) = prefs.edit().putLong(key, value).apply()
    fun getString(key: String, default: String?): String? = prefs.getString(key, default)
    fun putString(key: String, value: String) = prefs.edit().putString(key, value).apply()
    fun getInt(key: String, default: Int): Int = prefs.getInt(key, default)
    fun putInt(key: String, value: Int) = prefs.edit().putInt(key, value).apply()
    fun remove(key: String) = prefs.edit().remove(key).apply()
    fun contains(key: String): Boolean = prefs.contains(key)
}

class KeystoreHelper(private val context: Context) {
    private val prefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            "entencenter_keystore",
            MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build(),
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun storeString(key: String, value: String) = prefs.edit().putString(key, value).apply()
    fun deleteKey(key: String) = prefs.edit().remove(key).apply()
    fun containsKey(key: String): Boolean = prefs.contains(key)
    fun getString(key: String, default: String? = null): String? = prefs.getString(key, default)
}

class CredentialStore(private val context: Context) {
    private val prefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            "entencenter_credentials",
            MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build(),
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }
    private val cache = mutableMapOf<String, NasCredential>()

    init {
        reloadCache()
    }

    private fun reloadCache() {
        cache.clear()
        val nasIds = mutableSetOf<String>()
        for (key in prefs.all.keys) {
            if (key.startsWith("cred_")) {
                val remainder = key.removePrefix("cred_")
                val underscoreIndex = remainder.indexOf('_')
                if (underscoreIndex > 0) {
                    nasIds.add(remainder.substring(0, underscoreIndex))
                } else {
                    nasIds.add(remainder)
                }
            }
        }
        for (nasId in nasIds) {
            val credential = loadCredential(nasId)
            if (credential != null) {
                cache[nasId] = credential
            }
        }
    }

    private fun loadCredential(nasId: String): NasCredential? {
        val constructor = NasCredential::class.constructors.firstOrNull() ?: return null
        val parameters = constructor.parameters
        val values = mutableListOf<Any?>()
        for (parameter in parameters) {
            val paramName = parameter.name ?: return null
            val key = "cred_${nasId}_$paramName"
            val stringValue = prefs.getString(key, null) ?: return null
            val converted = convertValue(stringValue, parameter.type)
            if (converted == null) return null
            values.add(converted)
        }
        return try {
            constructor.call(*values.toTypedArray()) as NasCredential
        } catch (e: Exception) {
            null
        }
    }

    private fun convertValue(value: String, type: KType): Any? {
        val className = type.classifier?.qualifiedName
        return when (className) {
            "kotlin.Int" -> value.toIntOrNull()
            "kotlin.Long" -> value.toLongOrNull()
            "kotlin.Boolean" -> toBooleanOrNull(value)
            "kotlin.Double" -> value.toDoubleOrNull()
            "kotlin.Float" -> value.toFloatOrNull()
            "kotlin.String" -> value
            else -> null
        }
    }

    private fun toBooleanOrNull(value: String): Boolean? = when (value) {
        "true" -> true
        "false" -> false
        else -> null
    }

    fun storeCredential(credential: NasCredential) {
        val nasId = credential.nasId
        val props = NasCredential::class.declaredMemberProperties
        val editor = prefs.edit()
        for (prop in props) {
            val key = "cred_${nasId}_${prop.name}"
            val value = prop.getter.call(credential)
            when (value) {
                null -> editor.remove(key)
                is String -> editor.putString(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Float -> editor.putFloat(key, value)
                is Double -> editor.putString(key, value.toString())
                else -> editor.putString(key, value.toString())
            }
        }
        editor.apply()
        cache[nasId] = credential
    }

    fun getCredential(nasId: String): NasCredential? {
        return cache[nasId] ?: run {
            val credential = loadCredential(nasId)
            if (credential != null) {
                cache[nasId] = credential
            }
            credential
        }
    }

    fun deleteCredential(nasId: String) {
        val props = NasCredential::class.declaredMemberProperties
        val editor = prefs.edit()
        for (prop in props) {
            editor.remove("cred_${nasId}_${prop.name}")
        }
        editor.apply()
        cache.remove(nasId)
    }

    fun clearAll() {
        val editor = prefs.edit()
        for (key in prefs.all.keys) {
            if (key.startsWith("cred_")) {
                editor.remove(key)
            }
        }
        editor.apply()
        cache.clear()
    }

    fun getAllCredentials(): List<NasCredential> {
        return cache.values.toList()
    }
}

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val nasRepository: NasRepository = object : NasRepository {
        override fun getStoredCredentials(): List<NasCredential> = emptyList()
        override fun saveCredential(credential: NasCredential) {}
        override fun deleteCredential(nasId: String) {}
        override fun testConnection(nasId: String): NasConnectionResult = NasConnectionResult(true)
    }

    private val authRepository: AuthRepository = object : AuthRepository {
        override fun logout() {}
    }

    private val userProfileRepository: UserProfileRepository = object : UserProfileRepository {
        override fun getActiveProfile(): UserProfile? = null
        override fun saveProfile
