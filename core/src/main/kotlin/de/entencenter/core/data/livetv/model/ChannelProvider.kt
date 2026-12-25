package de.entencenter.core.data.livetv.model

import kotlinx.coroutines.flow.Flow

/**
 * Einheitliche Schnittstelle für alle Live-TV-Anbieter.
 *
 * Jeder Anbieter (ARD, ZDF, Pluto TV, Joyn, Zattoo, Xiaomi TV+, eigene M3U-Playlisten usw.)
 * implementiert diese Schnittstelle und wird einmalig in [ProviderRegistry] registriert.
 * Oberfläche, gemeinsamer Player und Datenbank sind von der konkreten Implementierung
 * entkoppelt. Ein neuer Anbieter erfordert lediglich eine neue Klasse und die Registrierung,
 * ohne Änderungen an UI, Player oder Datenmodell.
 */
interface ChannelProvider {

    /** Eindeutige, unveränderliche Kennung des Anbieters (z. B. "ard", "zdf", "pluto_tv", "custom_m3u"). */
    val providerId: String

    /** Anzeigename für die Benutzeroberfläche (z. B. "ARD", "ZDF", "Pluto TV"). */
    val displayName: String

    /** Gibt an, ob eine Anmeldung erforderlich ist, bevor Kanäle oder Streams abgerufen werden können. */
    val requiresLogin: Boolean

    /** Gibt an, ob der Anbieter derzeit angemeldet ist. Nur relevant, wenn [requiresLogin] true ist. */
    val isLoggedIn: Boolean

    /**
     * Lädt die vollständige Kanalliste dieses Anbieters.
     * Der Fluss emittiert die geladenen [Channel]-Objekte. Fehlerhafte Anbieterantworten
     * werden als leere Liste emittiert; Ausnahmen werden im Repository abgefangen und protokolliert.
     */
    fun loadChannels(): Flow<List<Channel>>

    /**
     * Lädt das EPG für einen bestimmten Kanal innerhalb eines Zeitraums.
     *
     * @param channelId Die ID des Kanals ([Channel.id]).
     * @param from      Beginn des Zeitraums als Unix-Millisekunden.
     * @param to        Ende des Zeitraums als Unix-Millisekunden.
     */
    fun loadProgram(channelId: String, from: Long, to: Long): Flow<List<Program>>

    /**
     * Lädt das aktuelle und kurzfristig kommende EPG für einen Kanal.
     * Der Standardzeitraum wird vom Anbieter festgelegt (in der Regel die nächsten 24 Stunden).
     */
    fun loadCurrentProgram(channelId: String): Flow<List<Program>>

    /**
     * Löst die Stream-Adresse für einen Kanal auf.
     *
     * @param channelId Die ID des Kanals ([Channel.id]).
     * @return Ein Fluss mit [StreamInfo], der Adresse, Typ (HLS, DASH oder direkte Datei),
     *         nötige HTTP-Header, optionale DRM-Konfiguration und die Aufnahmefreigabe enthält.
     */
    fun resolveStream(channelId: String): Flow<StreamInfo>

    /**
     * Führt eine Anmeldung beim Anbieter durch.
     *
     * @param credentials Anmeldedaten als Schlüssel-Wert-Paare (z. B. "username", "password",
     *                    "token", "totp"). Die genauen Schlüssel hängen vom Anbieter ab.
     * @return Das Ergebnis des Anmeldeversuchs.
     */
    suspend fun login(credentials: Map<String, String>): ProviderLoginResult

    /**
     * Meldet den Benutzer beim Anbieter ab und ungültig macht vorhandene Sitzungsdaten.
     */
    suspend fun logout(): Unit

    /**
     * Aktualisiert interne Anbieterdaten (z. B. Token erneuern, Kanalliste vorsorgen).
     * Wird vor [loadChannels] oder [resolveStream] aufgerufen, wenn der Anbieter dies benötigt.
     */
    suspend fun refresh(): Unit
}

/**
 * Ergebnis eines Anmeldeversuchs bei einem Live-TV-Anbieter.
 */
sealed class ProviderLoginResult {
    /** Die Anmeldung war erfolgreich. */
    object Success : ProviderLoginResult()

    /** Die Anmeldung ist fehlgeschlagen. */
    data class Failure(
        val errorMessage: String,
        val throwable: Throwable? = null
    ) : ProviderLoginResult()

    /** Eine Zwei-Faktor-Authentifizierung ist erforderlich. */
    data class RequiresTwoFactor(
        val pendingSessionId: String
    ) : ProviderLoginResult()
}
