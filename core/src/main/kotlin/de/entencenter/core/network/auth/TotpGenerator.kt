package de.entencenter.core.network.auth

import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * TOTP-Implementierung gemäß RFC 6238 (basierend auf HOTP, RFC 4226).
 * Erzeugt und verifiziert zeitbasierte Einmalpasswörter (6-stellig, 30-Sekunden-Intervall)
 * für die Zwei-Faktor-Authentifizierung bei Hersteller-NAS-Schnittstellen.
 */
class TotpGenerator {

    private const val TIME_STEP_SECONDS: Long = 30
    private const val CODE_DIGITS: Int = 6
    private val BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    private val secureRandom = SecureRandom()

    /**
     * Generiert einen 6-stelligen TOTP-Code für das gegebene Base32-Secret.
     *
     * @param secretBase32 Base32-kodierter Geheimschlüssel
     * @param timeMillis   Aktuelle Zeit in Millisekunden (Standard: System.currentTimeMillis())
     * @return Sechsstelliger numerischer Code mit führenden Nullen
     * @throws TotpException wenn das Secret ungültig ist
     */
    fun generate(secretBase32: String, timeMillis: Long = System.currentTimeMillis()): String {
        val secret = decodeBase32(secretBase32)
        return generateCode(secret, timeMillis)
    }

    /**
     * Generiert einen TOTP-Code aus Base32-Secret (Kompatibilitätsmethode).
     *
     * @param secretBase32 Base32-kodierter Geheimschlüssel
     * @param timeMillis   Aktuelle Zeit in Millisekunden
     * @return Sechsstelliger numerischer Code mit führenden Nullen
     * @throws TotpException wenn das Secret ungültig ist
     */
    fun generateCode(secretBase32: String, timeMillis: Long = System.currentTimeMillis()): String {
        val secret = decodeBase32(secretBase32)
        return generateCode(secret, timeMillis)
    }

    private fun generateCode(secret: ByteArray, timeMillis: Long): String {
        val timeCounter = timeMillis / 1000 / TIME_STEP_SECONDS
        val timeBytes = longToBigEndianBytes(timeCounter)
        val hash = hmacSha1(secret, timeBytes)
        return truncateToCode(hash, CODE_DIGITS)
    }

    /**
     * Verifiziert einen TOTP-Code mit einem Zeitfenster zur Toleranz von Uhrzeit-Abweichungen.
     * Der Vergleich erfolgt zeitkonstant mittels MessageDigest.isEqual.
     *
     * @param secretBase32 Base32-kodierter Geheimschlüssel
     * @param code         Zu prüfender Code (6-stellig)
     * @param timeMillis   Aktuelle Zeit in Millisekunden
     * @param window       Anzahl der Zeitintervalle vor und nach der aktuellen Zeit, die geprüft werden (Standard: 1)
     * @return true, wenn der Code in einem der geprüften Intervalle gültig ist
     * @throws TotpException wenn das Secret ungültig ist
     */
    fun verify(
        secretBase32: String,
        code: String,
        timeMillis: Long = System.currentTimeMillis(),
        window: Int = 1
    ): Boolean {
        if (!code.matches(Regex("^\\d{${CODE_DIGITS}}$"))) return false
        val secret = decodeBase32(secretBase32)
        val currentCounter = timeMillis / 1000 / TIME_STEP_SECONDS
        for (offset in -window..window) {
            val counter = currentCounter + offset
            val timeBytes = longToBigEndianBytes(counter)
            val hash = hmacSha1(secret, timeBytes)
            val validCode = truncateToCode(hash, CODE_DIGITS)
            if (
                MessageDigest.isEqual(
                    code.toByteArray(StandardCharsets.UTF_8),
                    validCode.toByteArray(StandardCharsets.UTF_8)
                )
            ) {
                return true
            }
        }
        return false
    }

    /**
     * Verifiziert einen TOTP-Code (Alias für verify mit Standardparametern).
     */
    fun verifyCode(
        secretBase32: String,
        code: String,
        timeMillis: Long = System.currentTimeMillis(),
        window: Int = 1
    ): Boolean = verify(secretBase32, code, timeMillis, window)

    /**
     * Erzeugt einen zufälligen Base32-Geheimschlüssel (160 Bit / 20 Byte).
     */
    fun generateRandomSecret(): String {
        val bytes = ByteArray(20)
        secureRandom.nextBytes(bytes)
        return encodeBase32(bytes)
    }

    /**
     * Erzeugt eine otpauth://-Provisioning-URI für Authenticator-Apps (z. B. Google Authenticator).
     * Leerzeichen werden als %20 (nicht als +) kodiert.
     *
     * @param accountName   Kontoname (z. B. E-Mail oder NAS-Benutzer)
     * @param issuer        Herausgeber (z. B. "EntenCenter+")
     * @param secretBase32  Base32-Geheimschlüssel
     * @return Vollständige otpauth-URI
     */
    fun generateProvisioningUri(
        accountName: String,
        issuer: String,
        secretBase32: String
    ): String {
        val encodedAccount = URLEncoder.encode(accountName, "UTF-8").replace("+", "%20")
        val encodedIssuer = URLEncoder.encode(issuer, "UTF-8").replace("+", "%20")
        return "otpauth://totp/${encodedIssuer}:${encodedAccount}?secret=${secretBase32}&issuer=${encodedIssuer}&algorithm=SHA1&digits=${CODE_DIGITS}&period=${TIME_STEP_SECONDS}"
    }

    // -------------------------------------------------------------------------
    // Kryptografische Hilfsfunktionen
    // -------------------------------------------------------------------------

    private fun hmacSha1(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(key, "HmacSHA1"))
        return mac.doFinal(data)
    }

    private fun longToBigEndianBytes(value: Long): ByteArray {
        val bytes = ByteArray(8)
        var remaining = value
        for (i in 7 downTo 0) {
            bytes[i] = (remaining and 0xFF).toByte()
            remaining = remaining ushr 8
        }
        return bytes
    }

    private fun truncateToCode(hash: ByteArray, digits: Int): String {
        val offset = (hash[hash.size - 1].toInt() and 0x0F).toInt()
        var binary = ((hash[offset].toInt() and 0x7F).toInt() shl 24) or
                ((hash[offset + 1].toInt() and 0xFF).toInt() shl 16) or
                ((hash[offset + 2].toInt() and 0xFF).toInt() shl 8) or
                (hash[offset + 3].toInt() and 0xFF).toInt()

        val modulus = Math.pow(10.0, digits.toDouble()).toLong()
        val code = binary % modulus
        return String.format(Locale.ROOT, "%0${digits}d", code)
    }

    // -------------------------------------------------------------------------
    // Base32 (RFC 4648)
    // -------------------------------------------------------------------------

    private fun decodeBase32(input: String): ByteArray {
        val cleaned = input.trim().uppercase().replace("=", "").replace(" ", "")
        if (cleaned.isEmpty()) throw TotpException("Secret darf nicht leer sein")

        var bitBuffer = 0
        var bitsInBuffer = 0
        val out = mutableListOf<Byte>()

        for (ch in cleaned) {
            val value = BASE32_ALPHABET.indexOf(ch)
            if (value == -1) throw TotpException("Ungültiges Base32-Zeichen: '$ch'")
            bitBuffer = (bitBuffer shl 5) or value
            bitsInBuffer += 5
            if (bitsInBuffer >= 8) {
                bitsInBuffer -= 8
                out.add(((bitBuffer ushr bitsInBuffer) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }

    private fun encodeBase32(input: ByteArray): String {
        val sb = StringBuilder()
        var bitBuffer = 0
        var bitsInBuffer = 0

        for (byte in input) {
            bitBuffer = (bitBuffer shl 8) or (byte.toInt() and 0xFF)
            bitsInBuffer += 8
            while (bitsInBuffer >= 5) {
                bitsInBuffer -= 5
                val index = (bitBuffer ushr bitsInBuffer) and 0x1F
                sb.append(BASE32_ALPHABET[index])
            }
        }

        if (bitsInBuffer > 0) {
            bitBuffer = bitBuffer shl (5 - bitsInBuffer)
            sb.append(BASE32_ALPHABET[bitBuffer and 0x1F])
        }

        while (sb.length % 8 != 0) {
            sb.append('=')
        }

        return sb.toString()
    }

    /**
     * Fehler bei TOTP-Operationen (ungültiges Secret, Base32-Fehler etc.).
     */
    class TotpException(message: String, cause: Throwable? = null) : Exception(message, cause)
}
