package de.entencenter.core.data.livetv.provider

import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.ChannelProvider
import de.entencenter.core.data.livetv.model.Program
import de.entencenter.core.data.livetv.model.StreamInfo
import de.entencenter.core.data.livetv.model.StreamReference
import de.entencenter.core.data.livetv.model.StreamType
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.util.regex.Pattern

/**
 * ZDF-Client für ZDF, ZDFneo, ZDFinfo, 3sat, phoenix, KiKA, arte und die ZDF Channels.
 *
 * Die offenen HLS-Live-Streams werden direkt aus den ZDF-Webseiten aufgelöst. Eine eigene
 * öffentliche Live-EPG-Schnittstelle für ZDF existiert nicht; EPG-Daten werden zentral über
 * XMLTV (siehe XmltvParser / EpgRepositoryImpl) geladen und über tvg-id mit den Kanälen
 * verknüpft.
 */
public class ZdfChannelProvider : ChannelProvider, Closeable {

    override val providerId: String = "zdf"
    override val displayName: String = "ZDF"
    override val requiresLogin: Boolean = false

    private val client = HttpClient(OkHttp) {
        followRedirects = true
        connectTimeout = 10_000
        socketTimeout = 15_000
    }

    private val m3u8Pattern = Pattern.compile(
        "https?://[^\"'<>\\s]+\\.m3u8[^\"'<>\\s]*",
        Pattern.CASE_INSENSITIVE
    )

    override suspend fun loadChannels(): List<Channel> {
        return withContext(Dispatchers.IO) {
            listOf(
                Channel(
                    id = "zdf_main",
                    providerId = providerId,
                    name = "ZDF",
                    logoUrl = "https://www.zdf.de/assets/zdf-logo.svg",
                    group = "Öffentlich-rechtlich",
                    position = 1,
                    isHidden = false,
                    epgId = "zdf.de",
                    streamReference = StreamReference(uri = "zdf_live")
                ),
                Channel(
                    id = "zdf_neo",
                    providerId = providerId,
                    name = "ZDFneo",
                    logoUrl = "https://www.zdf.de/assets/zdfneo-logo.svg",
                    group = "Öffentlich-rechtlich",
                    position = 2,
                    isHidden = false,
                    epgId = "zdfneo.de",
                    streamReference = StreamReference(uri = "zdfneo_live")
                ),
                Channel(
                    id = "zdf_info",
                    providerId = providerId,
                    name = "ZDFinfo",
                    logoUrl = "https://www.zdf.de/assets/zdfinfo-logo.svg",
                    group = "Öffentlich-rechtlich",
                    position = 3,
                    isHidden = false,
                    epgId = "zdfinfo.de",
                    streamReference = StreamReference(uri = "zdfinfo_live")
                ),
                Channel(
                    id = "zdf_3sat",
                    providerId = providerId,
                    name = "3sat",
                    logoUrl = "https://www.zdf.de/assets/3sat-logo.svg",
                    group = "Öffentlich-rechtlich",
                    position = 4,
                    isHidden = false,
                    epgId = "3sat.de",
                    streamReference = StreamReference(uri = "3sat_live")
                ),
                Channel(
                    id = "zdf_phoenix",
                    providerId = providerId,
                    name = "phoenix",
                    logoUrl = "https://www.zdf.de/assets/phoenix-logo.svg",
                    group = "Öffentlich-rechtlich",
                    position = 5,
                    isHidden = false,
                    epgId = "phoenix.de",
                    streamReference = StreamReference(uri = "phoenix_live")
                ),
                Channel(
                    id = "zdf_kika",
                    providerId = providerId,
                    name = "KiKA",
                    logoUrl = "https://www.zdf.de/assets/kika-logo.svg",
                    group = "Kinder",
                    position = 6,
                    isHidden = false,
                    epgId = "kika.de",
                    streamReference = StreamReference(uri = "kika_live")
                ),
                Channel(
                    id = "zdf_arte",
                    providerId = providerId,
                    name = "arte",
                    logoUrl = "https://www.zdf.de/assets/arte-logo.svg",
                    group = "Kultur",
                    position = 7,
                    isHidden = false,
                    epgId = "arte.de",
                    streamReference = StreamReference(uri = "arte_live")
                ),
                Channel(
                    id = "zdf_channel_bares_fuer_rares",
                    providerId = providerId,
                    name = "ZDF Channels: Bares für Rares",
                    logoUrl = null,
                    group = "ZDF Channels",
                    position = 100,
                    isHidden = false,
                    epgId = null,
                    streamReference = StreamReference(uri = "zdf_channel_bares_fuer_rares")
                ),
                Channel(
                    id = "zdf_channel_terra_x",
                    providerId = providerId,
                    name = "ZDF Channels: Terra X",
                    logoUrl = null,
                    group = "ZDF Channels",
                    position = 101,
                    isHidden = false,
                    epgId = null,
                    streamReference = StreamReference(uri = "zdf_channel_terra_x")
                ),
                Channel(
                    id = "zdf_channel_krimis",
                    providerId = providerId,
                    name = "ZDF Channels: Krimis",
                    logoUrl = null,
                    group = "ZDF Channels",
                    position = 102,
                    isHidden = false,
                    epgId = null,
                    streamReference = StreamReference(uri = "zdf_channel_krimis")
                ),
                Channel(
                    id = "zdf_channel_wahre_verbrechen",
                    providerId = providerId,
                    name = "ZDF Channels: Wahre Verbrechen",
                    logoUrl = null,
                    group = "ZDF Channels",
                    position = 103,
                    isHidden = false,
                    epgId = null,
                    streamReference = StreamReference(uri = "zdf_channel_wahre_verbrechen")
                ),
                Channel(
                    id = "zdf_channel_comedy_satire",
                    providerId = providerId,
                    name = "ZDF Channels: Comedy und Satire",
                    logoUrl = null,
                    group = "ZDF Channels",
                    position = 104,
                    isHidden = false,
                    epgId = null,
                    streamReference = StreamReference(uri = "zdf_channel_comedy_satire")
                ),
                Channel(
                    id = "zdf_channel_filme_fuer_das_herz",
                    providerId = providerId,
                    name = "ZDF Channels: Filme fürs Herz",
                    logoUrl = null,
                    group = "ZDF Channels",
                    position = 105,
                    isHidden = false,
                    epgId = null,
                    streamReference = StreamReference(uri = "zdf_channel_filme_fuer_das_herz")
                )
            )
        }
    }

    override suspend fun loadEpg(channelId: String, from: Long, to: Long): List<Program> {
        // ZDF stellt keine öffentliche Live-EPG-Schnittstelle bereit. EPG-Daten werden zentral
        // über XMLTV geladen und über tvg-id mit den Kanälen verknüpft (siehe EpgRepositoryImpl).
        return emptyList()
    }

    override suspend fun resolveStream(channelId: String): StreamInfo {
        return withContext(Dispatchers.IO) {
            val streamUrl = resolveHlsUrl(channelId)
            StreamInfo(
                url = streamUrl,
                type = StreamType.HLS,
                httpHeaders = mapOf(
                    "User-Agent" to "Mozilla/5.0 (Linux; Android 10) EntenCenterPlus/1.0",
                    "Referer" to "https://www.zdf.de/"
                ),
                isRecordable = true
            )
        }
    }

    private suspend fun resolveHlsUrl(channelId: String): String {
        val targetUrl = when (channelId) {
            "zdf_main" -> "https://www.zdf.de/live-tv"
            "zdf_neo" -> "https://www.zdf.de/live-tv/zdfneo"
            "zdf_info" -> "https://www.zdf.de/live-tv/zdfinfo"
            "zdf_3sat" -> "https://www.3sat.de/live-tv"
            "zdf_phoenix" -> "https://www.phoenix.de/live-tv"
            "zdf_kika" -> "https://www.kika.de/live-tv"
            "zdf_arte" -> "https://www.arte.de/live-tv"
            "zdf_channel_bares_fuer_rares" -> "https://www.zdf.de/live-tv/zdf-channels/bares-fuer-rares"
            "zdf_channel_terra_x" -> "https://www.zdf.de/live-tv/zdf-channels/terra-x"
            "zdf_channel_krimis" -> "https://www.zdf.de/live-tv/zdf-channels/krimis"
            "zdf_channel_wahre_verbrechen" -> "https://www.zdf.de/live-tv/zdf-channels/wahre-verbrechen"
            "zdf_channel_comedy_satire" -> "https://www.zdf.de/live-tv/zdf-channels/comedy-und-satire"
            "zdf_channel_filme_fuer_das_herz" -> "https://www.zdf.de/live-tv/zdf-channels/filme-fuer-das-herz"
            else -> throw ZdfStreamNotFoundException("Unbekannter ZDF-Kanal: $channelId")
        }

        val html = client.get<String>(targetUrl)

        val matcher = m3u8Pattern.matcher(html)
        if (matcher.find()) {
            return matcher.group(0)
        }

        val jsonUrls = extractJsonStreamUrls(html)
        if (jsonUrls.isNotEmpty()) {
            return jsonUrls.first()
        }

        throw ZdfStreamNotFoundException("Keine HLS-Stream-URL für Kanal $channelId auf $targetUrl gefunden")
    }

    private suspend fun extractJsonStreamUrls(html: String): List<String> {
        val urls = mutableListOf<String>()
        val patterns = listOf(
            Pattern.compile("\"url\"\\s*:\\s*\"([^\"]+\\.m3u8[^\"]*)\"", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\"stream\"\\s*:\\s*\"([^\"]+\\.m3u8[^\"]*)\"", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\"hls\"\\s*:\\s*\"([^\"]+\\.m3u8[^\"]*)\"", Pattern.CASE_INSENSITIVE)
        )
        for (pattern in patterns) {
            val matcher = pattern.matcher(html)
            while (matcher.find()) {
                val url = matcher.group(1)
                if (url.isNotEmpty()) {
                    urls.add(url)
                }
            }
        }
        return urls
    }

    override fun close() {
        shutdown()
    }

    fun shutdown() {
        client.close()
    }
}

class ZdfStreamNotFoundException(message: String) : Exception(message)
