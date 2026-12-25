package de.entencenter.core.network.auth

import android.content.Context
import android.content.SharedPreferences
import java.net.InetSocketAddress
import java.security.MessageDigest
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.util.Date
import javax.net.ssl.SSLSession
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

class CertificateValidator private constructor(
    private val preferences: SharedPreferences
) {

    companion object {
        private const val PREF_NAME = "entencenter_certificate_trust"
        private const val KEY_TRUSTED_FINGERPRINTS = "trusted_self_signed_fingerprints"

        @Volatile
        private var instance: CertificateValidator? = null

        fun getInstance(context: Context): CertificateValidator {
            return instance ?: synchronized(this) {
                instance ?: CertificateValidator(context).also { instance = it }
            }
        }
    }

    private constructor(context: Context) : this(
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    )

    /**
     * Berechnet den SHA-256-Fingerabdruck eines Zertifikats als doppelpunktgetrennte
     * Hexadezimalzeichenfolge (z. B. "AB:CD:EF:...").
     */
    fun sha256Fingerprint(certificate: X509Certificate): String {
        val der = certificate.encoded ?: throw CertificateException("Zertifikat kann nicht encodiert werden")
        val digest = MessageDigest.getInstance("SHA-256").digest(der)
        return digest.joinToString(separator = ":") { "%02X".format(it) }
    }

    /**
     * Normalisiert einen Fingerabdruck: Großbuchstaben, Bindestriche und Leerzeichen
     * werden zu Doppelpunkten konvertiert.
     */
    private fun normalizeFingerprint(fingerprint: String): String {
        return fingerprint.uppercase().replace("-", ":").replace(" ", ":")
    }

    /**
     * Prüft, ob ein Zertifikat selbstsigniert ist. Neben dem Vergleich von Aussteller
     * und Subjekt wird die Signatur kryptografisch mit dem eigenen öffentlichen Schlüssel
     * verifiziert.
     */
    fun isSelfSigned(certificate: X509Certificate): Boolean {
        if (certificate.issuerX500Principal != certificate.subjectX500Principal) {
            return false
        }
        return try {
            certificate.verify(certificate.publicKey)
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Gibt zurück, ob ein selbstsigniertes Zertifikat mit dem angegebenen Fingerabdruck
     * bereits durch explizite Nutzerbestätigung als vertrauenswürdig markiert wurde.
     */
    fun isSelfSignedTrusted(fingerprint: String): Boolean {
        val normalized = normalizeFingerprint(fingerprint)
        synchronized(this) {
            val trusted = preferences.getStringSet(KEY_TRUSTED_FINGERPRINTS, emptySet())
            return trusted?.contains(normalized) == true
        }
    }

    /**
     * Markiert ein selbstsigniertes Zertifikat nach expliziter Nutzerbestätigung als
     * vertrauenswürdig. Der Fingerabdruck wird dauerhaft im privaten SharedPreferences
     * des Core-Moduls gespeichert.
     */
    fun markSelfSignedAsTrusted(fingerprint: String) {
        val normalized = normalizeFingerprint(fingerprint)
        synchronized(this) {
            val trusted = (preferences.getStringSet(KEY_TRUSTED_FINGERPRINTS, emptySet()) ?: emptySet()).toMutableSet()
            trusted.add(normalized)
            preferences.edit().putStringSet(KEY_TRUSTED_FINGERPRINTS, trusted).apply()
        }
    }

    /**
     * Hebt das explizite Vertrauen in ein selbstsigniertes Zertifikat auf.
     */
    fun revokeSelfSignedTrust(fingerprint: String) {
        val normalized = normalizeFingerprint(fingerprint)
        synchronized(this) {
            val trusted = (preferences.getStringSet(KEY_TRUSTED_FINGERPRINTS, emptySet()) ?: emptySet()).toMutableSet()
            trusted.remove(normalized)
            preferences.edit().putStringSet(KEY_TRUSTED_FINGERPRINTS, trusted).apply()
        }
    }

    /**
     * Gibt alle derzeit als vertrauenswürdig markierten selbstsignierten Fingerabdrücke zurück.
     */
    fun getTrustedSelfSignedFingerprints(): Set<String> {
        synchronized(this) {
            return (preferences.getStringSet(KEY_TRUSTED_FINGERPRINTS, emptySet()) ?: emptySet()).toSet()
        }
    }

    /**
     * Validiert eine serverseitige Zertifikatskette.
     *
     * - Leere Ketten werden abgelehnt.
     * - Abgelaufene oder noch nicht gültige Zertifikate werden abgelehnt.
     * - Selbstsignierte End-Entity-Zertifikate erfordern eine vorherige explizite
     *   Nutzerbestätigung ([markSelfSignedAsTrusted]).
     * - Nicht-selbstsignierte Ketten müssen vom systemeigenen Android-TrustStore
     *   akzeptiert werden, andernfalls wird eine [CertificateException] geworfen.
     *
     * @param host Der Zielhost (zur Dokumentation; die Hostname-Prüfung obliegt dem TLS-Stack).
     * @param chain Die Zertifikatskette, End-Entity zuerst.
     * @param authType Der Schlüsselaustausch-Algorithmus (z. B. "RSA").
     * @return true, wenn die Kette vertrauenswürdig ist.
     * @throws CertificateException wenn die Kette ungültig ist oder nicht vertraut werden darf.
     */
    fun validateChain(host: String, chain: List<X509Certificate>, authType: String): Boolean {
        if (chain.isEmpty()) {
            throw CertificateException("Zertifikatskette ist leer für Host $host")
        }

        val now = Date()
        for ((index, certificate) in chain.withIndex()) {
            try {
                certificate.checkValidity(now)
            } catch (e: CertificateException) {
                throw CertificateException(
                    "Zertifikat an Position $index ist abgelaufen oder noch nicht gültig: " +
                            "${certificate.subjectX500Principal.name}", e
                )
            }
        }

        val endEntity = chain.first()

        // Selbstsignierte Zertifikate benötigen explizites Nutzer-Vertrauen
        if (isSelfSigned(endEntity)) {
            val fingerprint = sha256Fingerprint(endEntity)
            if (!isSelfSignedTrusted(fingerprint)) {
                throw CertificateException(
                    "Selbstsigniertes Zertifikat nicht vertrauenswürdig. " +
                            "Fingerabdruck (SHA-256): $fingerprint"
                )
            }
            return true
        }

        // Nicht-selbstsignierte Ketten müssen vollständig vom System-TrustStore akzeptiert werden.
        if (isChainTrustedBySystemStore(chain.toTypedArray(), authType)) {
            return true
        }

        throw CertificateException(
            "Zertifikatskette für Host $host wird vom System-TrustStore nicht akzeptiert " +
                    "und ist nicht explizit als vertrauenswürdig markiert."
        )
    }

    /**
     * Validiert eine [SSLSession] nach einem TLS-Handshake. Die Peer-Zertifikate der
     * Sitzung werden über [validateChain] geprüft.
     */
    fun validate(session: SSLSession): Boolean {
        return try {
            val host = session.peerHost ?: ""
            val chain = session.peerCertificates?.filterIsInstance<X509Certificate>() ?: emptyList()
            if (chain.isEmpty()) {
                false
            } else {
                validateChain(host, chain, session.cipherSuite ?: "RSA")
                true
            }
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Führt einen TLS-Handshake gegen den angegebenen Host und Port durch und validiert
     * anschließend die präsentierte Zertifikatskette. Gibt bei Erfolg true zurück,
     * andernfalls false.
     */
    fun validate(host: String, port: Int): Boolean {
        val socket = SSLSocketFactory.getDefault().createSocket()
        return try {
            socket.connect(InetSocketAddress(host, port), 5000)
            socket.soTimeout = 5000
            socket.startHandshake()
            val session = socket.session ?: return false
            validate(session)
        } catch (e: Exception) {
            false
        } finally {
            try {
                socket.close()
            } catch (_: Exception) {
                // Ignore
            }
        }
    }

    /**
     * Prüft, ob eine komplette Zertifikatskette vom systemeigenen Android-TrustStore
     * akzeptiert wird.
     */
    private fun isChainTrustedBySystemStore(chain: Array<X509Certificate>, authType: String): Boolean {
        return try {
            val factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
            factory.init(null)
            for (manager in factory.trustManagers) {
                if (manager is X509TrustManager) {
                    try {
                        manager.checkServerTrusted(chain, authType)
                        return true
                    } catch (_: CertificateException) {
                        // Nächsten TrustManager prüfen
                    }
                }
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Erzeugt einen [X509TrustManager], der selbstsignierte NAS-Zertifikate nach
     * expliziter Nutzerbestätigung akzeptiert. Geeignet für die Konfiguration von OkHttp
     * oder Ktor TLS-Clients.
     */
    fun createTrustManager(): X509TrustManager {
        return object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {
                throw CertificateException("Client-Zertifikate werden von EntenCenter+ nicht unterstützt")
            }

            override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {
                if (chain.isEmpty()) {
                    throw CertificateException("Server hat keine Zertifikatskette gesendet")
                }
                if (!validateChain("", chain.toList(), authType)) {
                    throw CertificateException(
                        "Zertifikatskette wird nicht als vertrauenswürdig akzeptiert."
                    )
                }
            }

            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
    }
}
