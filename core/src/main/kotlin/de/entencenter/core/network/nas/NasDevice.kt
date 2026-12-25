package de.entencenter.core.network.nas

import kotlinx.serialization.Serializable

/**
 * Quelle, über die ein NAS-Gerät entdeckt wurde.
 */
@Serializable
enum class DiscoverySource {
    MDNS,
    SSDP,
    PORT_SCAN,
    UPNP,
    MANUAL
}

/**
 * Datenmodell für ein entdecktes oder konfiguriertes NAS-Gerät.
 *
 * Enthält alle Informationen, die für die Verbindung, Authentifizierung und
 * Darstellung eines NAS in der App notwendig sind.
 */
@Serializable
data class NasDevice(
    /** Eindeutige, generierte Kennung des NAS innerhalb der App. */
    val id: String,
    /** Anzeigename des NAS (z. B. "Synology DS220+"). */
    val name: String,
    /** Hersteller des NAS (z. B. "Synology", "QNAP", "AVM", "FRITZ!Box"). */
    val manufacturer: String,
    /** Modellbezeichnung, falls ermittelbar. */
    val model: String?,
    /** Primäre IP-Adresse oder Hostname im lokalen Netzwerk. */
    val host: String,
    /** Zugewiesene Ports pro Protokoll (z. B. SMB -> 445). */
    val ports: Map<NasProtocol, Int>,
    /** Vom Gerät unterstützte Protokolle. */
    val supportedProtocols: Set<NasProtocol>,
    /** Vom Gerät unterstützte Anmeldewege. */
    val supportedAuthMethods: Set<NasAuthMethod>,
    /** MAC-Adresse für Wake-on-LAN, falls bekannt. */
    val wolMacAddress: String?,
    /** Zeitstempel der letzten erfolgreichen Entdeckung oder Verbindung (Millisekunden). */
    val lastSeen: Long?,
    /** Ob das Gerät zuletzt erreichbar war. */
    val isReachable: Boolean,
    /** Quelle, über die das Gerät entdeckt wurde. */
    val discoverySource: DiscoverySource,
    /** Optionale Adresse für den Fernzugriff (DynDNS, MyFRITZ!, feste IP). */
    val remoteAddress: String?,
    /** Port für den Fernzugriff. */
    val remotePort: Int?,
    /** Ob der Fernzugriff für dieses NAS erlaubt ist. */
    val remoteAccessAllowed: Boolean,
    /** Ob eine VPN-Verbindung für den Zugriff empfohlen oder erforderlich ist. */
    val vpnRecommended: Boolean,
    /** Ob selbstsignierte Zertifikate bereits vom Nutzer bestätigt wurden. */
    val selfSignedCertAccepted: Boolean,
    /** Zusätzliche, herstellerspezifische Metadaten (Schlüssel-Wert-Paare). */
    val extraInfo: Map<String, String> = emptyMap()
) {
    /** Gibt den konfigurierten Port für ein Protokoll zurück oder null. */
    fun portFor(protocol: NasProtocol): Int? = ports[protocol]

    /** Prüft, ob ein Protokoll unterstützt wird. */
    fun supportsProtocol(protocol: NasProtocol): Boolean = supportedProtocols.contains(protocol)

    /** Prüft, ob ein Anmeldeweg unterstützt wird. */
    fun supportsAuthMethod(method: NasAuthMethod): Boolean = supportedAuthMethods.contains(method)

    /** Gibt die bevorzugte Anzeigeadresse zurück (Remote, falls konfiguriert, sonst lokaler Host). */
    fun displayAddress(): String = remoteAddress?.takeIf { it.isNotEmpty() } ?: host
}
