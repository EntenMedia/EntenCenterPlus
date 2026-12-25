package de.entencenter.core.security

import android.util.Base64
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.text.Charsets

data class PasswordHash(
    val algorithm: String,
    val version: Int,
    val n: Int,
    val r: Int,
    val p: Int,
    val salt: ByteArray,
    val hash: ByteArray
) {
    fun toEncodedString(): String {
        val baos = ByteArrayOutputStream()
        baos.write(intToBytes(version))
        val algoBytes = algorithm.toByteArray(Charsets.UTF_8)
        baos.write(intToBytes(algoBytes.size))
        baos.write(algoBytes)
        baos.write(intToBytes(n))
        baos.write(intToBytes(r))
        baos.write(intToBytes(p))
        baos.write(intToBytes(salt.size))
        baos.write(salt)
        baos.write(intToBytes(hash.size))
        baos.write(hash)
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }

    companion object {
        fun fromEncodedString(encoded: String): PasswordHash {
            val data = Base64.decode(encoded, Base64.NO_WRAP)
            var offset = 0
            val version = bytesToInt(data, offset); offset += 4
            val algoLen = bytesToInt(data, offset); offset += 4
            val algorithm = String(data.copyOfRange(offset, offset + algoLen), Charsets.UTF_8)
            offset += algoLen
            val n = bytesToInt(data, offset); offset += 4
            val r = bytesToInt(data, offset); offset += 4
            val p = bytesToInt(data, offset); offset += 4
            val saltLen = bytesToInt(data, offset); offset += 4
            val salt = data.copyOfRange(offset, offset + saltLen); offset += saltLen
            val hashLen = bytesToInt(data, offset); offset += 4
            val hash = data.copyOfRange(offset, offset + hashLen)
            return PasswordHash(algorithm, version, n, r, p, salt, hash)
        }

        private fun intToBytes(value: Int): ByteArray =
            byteArrayOf(
                (value shr 24).toByte(),
                (value shr 16).toByte(),
                (value shr 8).toByte(),
                value.toByte()
            )

        private fun bytesToInt(data: ByteArray, offset: Int): Int =
            (data[offset].toInt() and 0xFF) shl 24 or
                (data[offset + 1].toInt() and 0xFF) shl 16 or
                (data[offset + 2].toInt() and 0xFF) shl 8 or
                (data[offset + 3].toInt() and 0xFF)
    }
}
