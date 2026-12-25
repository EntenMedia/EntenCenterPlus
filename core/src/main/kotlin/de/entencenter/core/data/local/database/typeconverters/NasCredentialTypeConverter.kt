package de.entencenter.core.data.local.database.typeconverters

import androidx.room.TypeConverter
import de.entencenter.core.data.model.NasCredential
import de.entencenter.core.security.CryptoUtils
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromString
import kotlinx.serialization.json.encodeToString
import kotlinx.serialization.serializer

class NasCredentialTypeConverter(private val cryptoUtils: CryptoUtils) {

    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromNasCredential(credential: NasCredential?): String? {
        return credential?.let {
            val encryptedCredential = it.copy(
                password = it.password?.let { cryptoUtils.encrypt(it) },
                token = it.token?.let { cryptoUtils.encrypt(it) }
            )
            json.encodeToString(NasCredential.serializer(), encryptedCredential)
        }
    }

    @TypeConverter
    fun toNasCredential(jsonString: String?): NasCredential? {
        return if (jsonString.isNullOrBlank()) null else {
            val credential = json.decodeFromString(NasCredential.serializer(), jsonString)
            credential.copy(
                password = credential.password?.let { cryptoUtils.decrypt(it) },
                token = credential.token?.let { cryptoUtils.decrypt(it) }
            )
        }
    }
}
