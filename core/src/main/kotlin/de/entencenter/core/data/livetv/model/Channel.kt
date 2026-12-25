package de.entencenter.core.data.livetv.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

/**
 * Einheitliches Kanal-Datenmodell für alle Live-TV-Quellen.
 *
 * Jeder Kanal gehört zu einem [providerId] (z. B. "ard", "zdf", "pluto", "joyn",
 * "zattoo", "xiaomi" oder eine benutzerdefinierte M3U-Playlist) und besitzt eine
 * eindeutige [id] innerhalb dieses Anbieters.
 */
@Serializable
data class Channel(
    /** Eindeutige ID des Kanals innerhalb des Anbieters. */
    val id: String,
    /** ID des Live-TV-Anbieters (z. B. "ard", "m3u_playlist_1"). */
    val providerId: String,
    /** Anzeigename des Senders. */
    val name: String,
    /** URL zum Senderlogo, falls vorhanden. */
    val logoUrl: String? = null,
    /** Gruppe, in der der Sender eingeordnet ist (z. B. "Öffentlich-rechtlich"). */
    val group: String? = null,
    /** Sortierposition innerhalb der Senderliste. Niedrigere Werte stehen vorne. */
    val position: Int = 0,
    /** Ob der Sender in der Senderübersicht ausgeblendet ist. */
    val isHidden: Boolean = false,
    /** EPG-ID zur Zuordnung zu XMLTV- oder Anbieter-EPG-Daten (z. B. tvg-id). */
    val epgId: String? = null,
    /** Verweis auf den Stream, der für die Wiedergabe aufgelöst werden muss. */
    val streamReference: StreamReference = StreamReference(uri = "")
) {
    /** Gibt eine Kopie dieses Kanals mit aktualisierter Sortierposition zurück. */
    fun withPosition(newPosition: Int): Channel = copy(position = newPosition)

    /** Gibt eine Kopie dieses Kanals mit geändertem Ausblend-Status zurück. */
    fun withHidden(newHidden: Boolean): Channel = copy(isHidden = newHidden)
}

/**
 * Verweis auf einen Stream eines [Channel].
 *
 * Die tatsächliche Adresse sowie optionale HTTP-Header und DRM-Konfiguration
 * werden durch den zuständigen [ChannelProvider] bei der Stream-Auflösung
 * geliefert. Dieses Modell speichert nur den bekannten Verweis, der aus der
 * Kanalliste oder einer M3U-Playlist stammt.
 */
@Serializable
data class StreamReference(
    /** URI oder URL des Streams. */
    val uri: String,
    /** Erwarteter Stream-Typ. */
    val type: StreamType = StreamType.HLS,
    /** Optionale HTTP-Header, die bei der Anfrage gesendet werden sollen. */
    val httpHeaders: Map<String, String> = emptyMap(),
    /** Ob der Stream aufgenommen werden darf (offen) oder nicht (z. B. DRM-geschützt). */
    val isRecordable: Boolean = true
)

/**
 * Mögliche Stream-Typen für Live-TV-Streams.
 *
 * Wird verwendet, um den Player auf das entsprechende Protokoll bzw. Format
 * vorzubereiten, bevor die tatsächliche URL aufgelöst wird.
 */
@Serializable
enum class StreamType {
    /** HTTP Live Streaming (M3U8). */
    @SerialName("hls") HLS,
    /** Dynamic Adaptive Streaming over HTTP (MPD). */
    @SerialName("dash") DASH,
    /** Progressiver HTTP-Download (z. B. MP4, MKV). */
    @SerialName("http") HTTP,
    /** Real-Time Messaging Protocol. */
    @SerialName("rtmp") RTMP,
    /** Real-Time Streaming Protocol. */
    @SerialName("rtsp") RTSP,
    /** Unbekannter oder generischer Stream-Typ. */
    @SerialName("unknown") UNKNOWN
}
