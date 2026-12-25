package de.entencenter.core.domain.usecase

import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.ProviderRegistry
import de.entencenter.core.data.livetv.model.StreamInfo
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * UseCase zur Auflösung einer Stream-Adresse inklusive HTTP-Header und DRM-Konfiguration
 * für den Media3-Player.
 *
 * Der UseCase delegiert an den zuständigen [ChannelProvider], der über das
 * [ProviderRegistry] ermittelt wird. Damit bleibt die Oberfläche unabhängig von
 * konkreten Live-TV-Anbietern.
 */
class ResolveStreamUseCase @Inject constructor(
    private val providerRegistry: ProviderRegistry,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    /**
     * Löst den Stream für die übergebene Kanal-ID auf.
     *
     * @param channelId eindeutige ID des Kanals (inklusive Anbieter-Präfix)
     * @return [StreamInfo] mit Adresse, Typ, Headern, optionaler DRM-Konfiguration und Aufnahmefreigabe
     * @throws IllegalStateException wenn kein registrierter Anbieter für den Kanal gefunden wird
     * @throws IllegalStateException wenn der Anbieter den Stream nicht auflösen kann (z. B. nicht angemeldet)
     */
    suspend operator fun invoke(channelId: String): StreamInfo {
        return withContext(ioDispatcher) {
            val provider = providerRegistry.getProviderForChannel(channelId)
                ?: throw IllegalStateException(
                    "Kein registrierter ChannelProvider für Kanal-ID '$channelId' gefunden."
                )
            provider.resolveStream(channelId)
        }
    }

    /**
     * Löst den Stream für das übergebene [Channel]-Modell auf.
     */
    suspend operator fun invoke(channel: Channel): StreamInfo = invoke(channel.id)
}
