package de.entencenter.core.network.dns

import io.ktor.client.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.*
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.InetAddress
import java.time.Duration
import java.time.Instant
import java.util.regex.Regex

/**
 * Ergebnis einer DynDNS- oder MyFRITZ!-Adressauflösung.
 */
sealed class DynDnsResult {
    data class Success(val ipAddress: String, val ttlSeconds: Int = 300) : DynDnsResult()
    data class Failure(val exception: Throwable) : DynDnsResult()
}

/**
 * Unterstützte dynamische DNS-Anbieter für die Remote-Adressauflösung.
 */
enum class DynDnsProvider {
    MYFRITZ,
    DYNDNS_ORG,
    NO_IP,
    DUCK_DNS,
    GENERIC_HTTP
}

/**
 * Client zur Auflösung von DynDNS- und MyFRITZ!-Hostnamen auf IP-Adressen
 * für den Remote-Zugang auf entfernte NAS-Systeme.
 *
 * Der Client nutzt DNS-over-HTTPS (Cloudflare) als allgemeinen Resolver und
 * unterstützt provider-spezifische Hostnamen-Validierungen für klassische DynDNS-Dienste.
 * Ergebnisse werden kurzfristig im Speicher gecacht, wobei abgelaufene Einträge entfernt werden.
 *
 * Reine Namensauflösungen benötigen keine Authentifizierungsdaten. Zum Aktualisieren
 * einer IP-Adresse (DynDNS-Update) ist ein separater Update-Client erforderlich.
 */
class DynDnsClient private constructor(
    private val client: HttpClient,
    private val cache: MutableMap<String, CachedEntry> = mutableMapOf(),
    private val cacheMutex: Mutex = Mutex()
) {

    private data class CachedEntry(val ip: String, val ttlSeconds: Int, val expiry: Instant)

    companion object {
        private const val DEFAULT_TIMEOUT_MILLIS = 10_000L
        private const val DEFAULT_CACHE_TTL_SECONDS = 300L

        /**
         * Erzeugt eine Standard-Instanz mit einem eigenen OkHttp-basierten Ktor-Client.
         */
        fun create(): DynDnsClient = DynDnsClient(
            HttpClient(OkHttp) {
                install(HttpTimeout) {
                    connectTimeoutMillis = DEFAULT_TIMEOUT_MILLIS
                    requestTimeoutMillis = DEFAULT_TIMEOUT_MILLIS
                }
            }
        )
    }

    /**
     * Löst einen beliebigen Hostnamen auf eine IPv4-Adresse auf.
     *
     * Der Vorgang bereinigt zuerst abgelaufene Cache-Einträge, prüft dann den internen Cache
     * und fragt danach einen öffentlichen DNS-over-HTTPS-Resolver ab.
     */
    suspend fun resolve(hostname: String): DynDnsResult {
        val normalized = hostname.trim().lowercase()
        if (normalized.isEmpty()) {
            return DynDnsResult.Failure(IllegalArgumentException("Hostname darf nicht leer sein"))
        }

        val now = Instant.now()
        cacheMutex.withLock {
            cache.removeAll { _, entry -> !entry.expiry.isAfter(now) }
        }

        val cached = cacheMutex.withLock {
            val entry = cache[normalized]
            if (entry != null && entry.expiry.isAfter(now)) {
                entry
            } else {
                null
            }
        }
        if (cached != null) {
            return DynDnsResult.Success(cached.ip, cached.ttlSeconds)
        }

        return try {
            val (ip, ttl) = doHResolveA(normalized)
            val ttlSeconds = if (ttl > 0) ttl else DEFAULT_CACHE_TTL_SECONDS
            val expiry = now.plus(Duration.ofSeconds(ttlSeconds.toLong()))
            cacheMutex.withLock {
                cache[normalized] = CachedEntry(ip, ttlSeconds, expiry)
            }
            DynDnsResult.Success(ip, ttlSeconds)
        } catch (e: Exception) {
            DynDnsResult.Failure(e)
        }
    }

    /**
     * Löst einen MyFRITZ!-Hostnamen (z. B. `xxxx.myfritz.net` oder `xxxx.fritz.box`) auf.
     *
     * MyFRITZ!-Namen unter `.myfritz.net` werden über DNS-over-HTTPS aufgelöst.
     * Lokale `.fritz.box`-Hostnamen werden über die System-DNS-Auflösung aufgelöst,
     * da öffentliche DoH-Resolver lokale Domains nicht auflösen können.
     */
    suspend fun resolveMyFritz(fqdn: String): DynDnsResult {
        val normalized = fqdn.trim().lowercase()
        if (!normalized.endsWith(".myfritz.net") && !normalized.endsWith(".fritz.box")) {
            return DynDnsResult.Failure(
                IllegalArgumentException("Kein MyFRITZ!-Hostname: $fqdn")
            )
        }

        return if (normalized.endsWith(".fritz.box")) {
            resolveLocalHostname(normalized)
        } else {
            resolve(normalized)
        }
    }

    private suspend fun resolveLocalHostname(hostname: String): DynDnsResult {
        return withContext(Dispatchers.IO) {
            try {
                val address = InetAddress.getByName(hostname)
                val ip = address.hostAddress
                if (!isValidIpv4(ip)) {
                    DynDnsResult.Failure(IllegalStateException("Lokale Auflösung lieferte keine IPv4-Adresse: $ip"))
                } else {
                    DynDnsResult.Success(ip, DEFAULT_CACHE_TTL_SECONDS)
                }
            } catch (e: Exception) {
                DynDnsResult.Failure(e)
            }
        }
    }

    /**
     * Löst einen Hostnamen bei einem konkreten DynDNS-Anbieter auf.
     *
     * Die reine Auflösung erfolgt für alle Anbieter über DNS-over-HTTPS bzw. lokale System-DNS.
     * Authentifizierungsdaten werden für reine Abfragen nicht benötigt und werden daher nicht unterstützt.
     * Zum Aktualisieren einer IP-Adresse (DynDNS-Update) muss ein separater Update-Client verwendet werden.
     *
     * @param hostname Der zu auflösende Hostname.
     * @param provider Der DynDNS-Anbieter.
     */
    suspend fun resolveProvider(
        hostname: String,
        provider: DynDnsProvider
    ): DynDnsResult {
        val normalized = hostname.trim().lowercase()
        return when (provider) {
            DynDnsProvider.MYFRITZ -> resolveMyFritz(normalized)
            DynDnsProvider.DYNDNS_ORG -> if (hasSuffix(normalized, ".dyndns.org")) resolve(normalized) else DynDnsResult.Failure(IllegalArgumentException("Kein DynDNS.org-Hostname: $hostname"))
            DynDnsProvider.NO_IP -> if (hasSuffix(normalized, ".no-ip.org", ".ddns.net")) resolve(normalized) else DynDnsResult.Failure(IllegalArgumentException("Kein No-IP-Hostname: $hostname"))
            DynDnsProvider.DUCK_DNS -> if (hasSuffix(normalized, ".duckdns.org")) resolve(normalized) else DynDnsResult.Failure(IllegalArgumentException("Kein DuckDNS-Hostname: $hostname"))
            DynDnsProvider.GENERIC_HTTP -> resolve(normalized)
        }
    }

    private fun hasSuffix(hostname: String, vararg suffixes: String): Boolean {
        return suffixes.any { hostname.endsWith(it) }
    }

    private suspend fun doHResolveA(hostname: String): Pair<String, Int> {
        val response = client.get("https://cloudflare-dns.com/dns-query") {
            header("accept", "application/dns-json")
            parameter("name", hostname)
            parameter("type", "A")
        }

        if (!response.status.isSuccess()) {
            val body = response.bodyAsText()
            throw IOException("DoH-Anfrage fehlgeschlagen mit HTTP ${response.status}: $body")
        }

        val json = response.bodyAsText()
        return extractARecordFromDohJson(json)
    }

    private fun extractARecordFromDohJson(json: String): Pair<String, Int> {
        val dohResponse = Json.decodeFromString<DohResponse>(json)
        val answer = dohResponse.answer
        if (answer == null || answer.isEmpty()) {
            throw IllegalStateException("Keine Answer-Sektion in der DoH-Antwort: $json")
        }

        for (record in answer) {
            if (record.type == 1 && isValidIpv4(record.data)) {
                return Pair(record.data, record.ttl)
            }
        }

        throw IllegalStateException("Kein gültiger A-Record (type 1) mit IPv4-Adresse in der DoH-Antwort gefunden: $json")
    }

    private fun isValidIpv4(candidate: String): Boolean {
        return Regex("""^(?:(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\.){3}(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$""").matches(candidate)
    }

    /**
     * Leert den internen Auflösungscache.
     */
    suspend fun clearCache() {
        cacheMutex.withLock {
            cache.clear()
        }
    }

    /**
     * Gibt alle nicht abgelaufenen zwischengespeicherten Einträge zurück (primär für Diagnosezwecke).
     */
    suspend fun snapshot(): Map<String, String> {
        val now = Instant.now()
        return cacheMutex.withLock {
            cache.filter { _, entry -> entry.expiry.isAfter(now) }
                .mapValues { it.value.ip }
                .toMap()
        }
    }

    /**
     * Schließt den internen HTTP-Client und gibt Ressourcen frei.
     */
    suspend fun close() {
        client.close()
    }

    @Serializable
    private data class DohResponse(
        @SerialName("Status") val status: Int = 0,
        @SerialName("Question") val question: List<DohRecord>? = null,
        @SerialName("Answer") val answer: List<DohRecord>? = null
    )

    @Serializable
    private data class DohRecord(
        @SerialName("name") val name: String = "",
        @SerialName("type") val type: Int = 0,
        @SerialName("TTL") val ttl: Int = 0,
        @SerialName("data") val data: String = ""
    )
}
