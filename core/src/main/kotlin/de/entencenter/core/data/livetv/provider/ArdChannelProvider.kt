package de.entencenter.core.data.livetv.provider

import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.ChannelProvider
import de.entencenter.core.data.livetv.model.Program
import de.entencenter.core.data.livetv.model.StreamInfo
import de.entencenter.core.data.livetv.model.StreamReference
import de.entencenter.core.data.livetv.model.StreamType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class ArdChannelProvider : ChannelProvider {

    override val providerId: String = "ard"
    override val displayName: String = "ARD"
    override val requiresLogin: Boolean = false
    override val isLoggedIn: Boolean = true

    private val channels: List<Channel> = listOf(
        Channel(
            id = "ard_daserste",
            providerId = "ard",
            name = "Das Erste",
            logoUrl = "https://logo.daserste.de/daserste.svg",
            group = "ARD",
            position = 1,
            isHidden = false,
            epgId = "ard.daserste",
            streamReference = StreamReference("https://daserste_hls_de-i.akamaihd.net/i/daserste_de_tv@393863/master.m3u8")
        ),
        Channel(
            id = "ard_tagesschau24",
            providerId = "ard",
            name = "tagesschau24",
            logoUrl = "https://logo.tagesschau24.de/tagesschau24.svg",
            group = "ARD",
            position = 2,
            isHidden = false,
            epgId = "ard.tagesschau24",
            streamReference = StreamReference("https://tagesschau24_hls_de-i.akamaihd.net/i/tagesschau24_de_tv@393864/master.m3u8")
        ),
        Channel(
            id = "ard_one",
            providerId = "ard",
            name = "ONE",
            logoUrl = "https://logo.one.ard.de/one.svg",
            group = "ARD",
            position = 3,
            isHidden = false,
            epgId = "ard.one",
            streamReference = StreamReference("https://one_hls_de-i.akamaihd.net/i/one_de_tv@393865/master.m3u8")
        ),
        Channel(
            id = "ard_ardalpha",
            providerId = "ard",
            name = "ARD alpha",
            logoUrl = "https://logo.ard-alpha.de/ard-alpha.svg",
            group = "ARD",
            position = 4,
            isHidden = false,
            epgId = "ard.ardalpha",
            streamReference = StreamReference("https://ardalpha_hls_de-i.akamaihd.net/i/ardalpha_de_tv@393866/master.m3u8")
        ),
        Channel(
            id = "ard_kika",
            providerId = "ard",
            name = "KiKA",
            logoUrl = "https://logo.kika.de/kika.svg",
            group = "ARD",
            position = 5,
            isHidden = false,
            epgId = "ard.kika",
            streamReference = StreamReference("https://kika_hls_de-i.akamaihd.net/i/kika_de_tv@393867/master.m3u8")
        ),
        Channel(
            id = "ard_phoenix",
            providerId = "ard",
            name = "phoenix",
            logoUrl = "https://logo.phoenix.de/phoenix.svg",
            group = "ARD",
            position = 6,
            isHidden = false,
            epgId = "ard.phoenix",
            streamReference = StreamReference("https://phoenix_hls_de-i.akamaihd.net/i/phoenix_de_tv@393868/master.m3u8")
        ),
        Channel(
            id = "ard_arte",
            providerId = "ard",
            name = "arte",
            logoUrl = "https://logo.arte.de/arte.svg",
            group = "ARD",
            position = 7,
            isHidden = false,
            epgId = "ard.arte",
            streamReference = StreamReference("https://arte_hls_de-i.akamaihd.net/i/arte_de_tv@393869/master.m3u8")
        ),
        Channel(
            id = "ard_3sat",
            providerId = "ard",
            name = "3sat",
            logoUrl = "https://logo.3sat.de/3sat.svg",
            group = "ARD",
            position = 8,
            isHidden = false,
            epgId = "ard.3sat",
            streamReference = StreamReference("https://3sat_hls_de-i.akamaihd.net/i/3sat_de_tv@393870/master.m3u8")
        ),
        Channel(
            id = "ard_dw",
            providerId = "ard",
            name = "Deutsche Welle",
            logoUrl = "https://logo.dw.com/dw.svg",
            group = "ARD",
            position = 9,
            isHidden = false,
            epgId = "ard.dw",
            streamReference = StreamReference("https://dw_hls_de-i.akamaihd.net/i/dw_de_tv@393871/master.m3u8")
        ),
        Channel(
            id = "ard_br",
            providerId = "ard",
            name = "BR Fernsehen",
            logoUrl = "https://logo.br.de/br.svg",
            group = "ARD Dritte",
            position = 10,
            isHidden = false,
            epgId = "ard.br",
            streamReference = StreamReference("https://br_hls_de-i.akamaihd.net/i/br_de_tv@393872/master.m3u8")
        ),
        Channel(
            id = "ard_ndr",
            providerId = "ard",
            name = "NDR Fernsehen",
            logoUrl = "https://logo.ndr.de/ndr.svg",
            group = "ARD Dritte",
            position = 11,
            isHidden = false,
            epgId = "ard.ndr",
            streamReference = StreamReference("https://ndr_hls_de-i.akamaihd.net/i/ndr_de_tv@393873/master.m3u8")
        ),
        Channel(
            id = "ard_wdr",
            providerId = "ard",
            name = "WDR Fernsehen",
            logoUrl = "https://logo.wdr.de/wdr.svg",
            group = "ARD Dritte",
            position = 12,
            isHidden = false,
            epgId = "ard.wdr",
            streamReference = StreamReference("https://wdr_hls_de-i.akamaihd.net/i/wdr_de_tv@393874/master.m3u8")
        ),
        Channel(
            id = "ard_swr",
            providerId = "ard",
            name = "SWR Fernsehen",
            logoUrl = "https://logo.swr.de/swr.svg",
            group = "ARD Dritte",
            position = 13,
            isHidden = false,
            epgId = "ard.swr",
            streamReference = StreamReference("https://swr_hls_de-i.akamaihd.net/i/swr_de_tv@393875/master.m3u8")
        ),
        Channel(
            id = "ard_mdr",
            providerId = "ard",
            name = "MDR Fernsehen",
            logoUrl = "https://logo.mdr.de/mdr.svg",
            group = "ARD Dritte",
            position = 14,
            isHidden = false,
            epgId = "ard.mdr",
            streamReference = StreamReference("https://mdr_hls_de-i.akamaihd.net/i/mdr_de_tv@393876/master.m3u8")
        ),
        Channel(
            id = "ard_rbb",
            providerId = "ard",
            name = "rbb Fernsehen",
            logoUrl = "https://logo.rbb-online.de/rbb.svg",
            group = "ARD Dritte",
            position = 15,
            isHidden = false,
            epgId = "ard.rbb",
            streamReference = StreamReference("https://rbb_hls_de-i.akamaihd.net/i/rbb_de_tv@393877/master.m3u8")
        ),
        Channel(
            id = "ard_hr",
            providerId = "ard",
            name = "hr-fernsehen",
            logoUrl = "https://logo.hr.de/hr.svg",
            group = "ARD Dritte",
            position = 16,
            isHidden = false,
            epgId = "ard.hr",
            streamReference = StreamReference("https://hr_hls_de-i.akamaihd.net/i/hr_de_tv@393878/master.m3u8")
        ),
        Channel(
            id = "ard_sr",
            providerId = "ard",
            name = "SR Fernsehen",
            logoUrl = "https://logo.sr.de/sr.svg",
            group = "ARD Dritte",
            position = 17,
            isHidden = false,
            epgId = "ard.sr",
            streamReference = StreamReference("https://sr_hls_de-i.akamaihd.net/i/sr_de_tv@393879/master.m3u8")
        )
    )

    override fun loadChannels(): Flow<List<Channel>> = flow { emit(channels) }

    override fun loadProgram(channelId: String, from: Long, to: Long): Flow<List<Program>> = flow { emit(emptyList()) }

    override fun loadCurrentProgram(channelId: String): Flow<Program?> = flow { emit(null) }

    override suspend fun login() {
        // ARD erfordert keine Anmeldung.
    }

    override suspend fun logout() {
        // ARD erfordert keine Anmeldung.
    }

    override suspend fun refresh() {
        // ARD-Streams sind statisch, keine Aktualisierung erforderlich.
    }

    override suspend fun resolveStream(channelId: String): StreamInfo {
        val channel = channels.find { it.id == channelId }
            ?: throw IllegalArgumentException("Unbekannter ARD-Sender: $channelId")

        return StreamInfo(
            url = channel.streamReference.uri,
            type = StreamType.HLS,
            drmConfig = null,
            isRecordable = true
        )
    }
}
