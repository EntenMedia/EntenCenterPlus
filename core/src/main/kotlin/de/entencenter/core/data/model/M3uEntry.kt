package de.entencenter.core.data.model

import kotlinx.serialization.Serializable

/**
 * Einzelner Eintrag einer M3U- oder M3U8-Playlist.
 *
 * Speichert die aus der Playlist extrahierten Metadaten sowie die Stream-Referenz.
 * [tvgId] dient der Zuordnung zu XMLTV-EPG-Daten.
 */
@Serializable
data class M3uEntry(
    /** Eindeutige Kennung des Eintrags innerhalb der Playlist */
    val id: String,
    /** tvg-id aus der #EXTINF-Zeile, zur EPG-Zuordnung über XMLTV */
    val tvgId: String?,
    /** tvg-name aus der #EXTINF-Zeile, Anzeigename des Senders oder Eintrags */
    val tvgName: String?,
    /** tvg-logo aus der #EXTINF-Zeile, URL zum Senderlogo */
    val tvgLogo: String?,
    /** group-title aus der #EXTINF-Zeile, Gruppenzugehörigkeit */
    val groupTitle: String?,
    /** Direkte Stream-URL oder lokaler Pfad zur Mediendatei */
    val url: String,
    /** Dauer in Sekunden, falls im #EXTINF-Header angegeben */
    val durationSeconds: Long? = null,
    /** Ob der Eintrag bei der Validierung als gültig eingestuft wurde */
    val isValid: Boolean = true,
    /** Zeitstempel des letzten erfolgreichen Ladens (Unix-Millisekunden) */
    val lastLoadedAt: Long? = null
) {
    /** Gibt den Anzeigenamen zurück: tvg-name, sonst tvg-id, sonst URL-Abschnitt */
    fun displayName(): String {
        return tvgName.takeIf { it.isNotBlank() }
            ?: tvgId.takeIf { it.isNotBlank() }
            ?: url.substringAfterLast("/").takeIf { it.isNotBlank() }
            ?: "Unbekannter Eintrag"
    }

    /** Gibt die Logo-URL zurück, falls vorhanden und nicht leer */
    fun logoUrl(): String? = tvgLogo.takeIf { it.isNotBlank() }

    /** Gibt den Gruppentitel zurück, falls vorhanden und nicht leer */
    fun group(): String? = groupTitle.takeIf { it.isNotBlank() }
}
