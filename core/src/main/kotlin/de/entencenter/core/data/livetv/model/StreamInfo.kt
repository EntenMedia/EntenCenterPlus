package de.entencenter.core.data.livetv.model

import kotlinx.serialization.Serializable

/**
 * Ergebnis der Stream-Auflösung für einen Live-TV-Sender.
 *
 * Enthält die Adresse des Streams, den Medientyp, nötige HTTP-Header,
 * optionale DRM-Konfiguration sowie die Information, ob der Stream
 * aufgenommen werden darf.
 */
@Serializable
data class StreamInfo(
    /** Absolute URL oder Dateipfad des Streams. */
    val url: String,
    /** Art des Streams (HLS, DASH oder direkte Datei). */
    val type: StreamType,
    /** HTTP-Header, die bei der Anfrage mitgesendet werden müssen (z. B. User-Agent, Referer). */
    val httpHeaders: Map<String, String> = emptyMap(),
    /** Optionale DRM-Konfiguration. Ist null, wenn der Stream nicht DRM-geschützt ist. */
    val drmConfig: DrmConfig? = null,
    /** Gibt an, ob der Stream aufgenommen werden darf (true) oder DRM-geschützt ist (false). */
    val isRecordable: Boolean = true
)

/**
 * Konfiguration für DRM-geschützte Streams (z. B. Widevine).
 */
@Serializable
data class DrmConfig(
    /** DRM-Schema, z. B. "com.widevine.alpha". */
    val scheme: String,
    /** URL des DRM-Lizenzservers. */
    val licenseUrl: String,
    /** Zusätzliche Header für die Lizenzanfrage. */
    val licenseRequestHeaders: Map<String, String> = emptyMap(),
    /** Optionale Eigenschaften für die Schlüsselanfrage (z. B. Token). */
    val keyRequestProperties: Map<String, String> = emptyMap()
)
