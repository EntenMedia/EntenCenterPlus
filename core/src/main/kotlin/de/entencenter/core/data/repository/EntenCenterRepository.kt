package de.entencenter.core.data.repository

import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.Program
import de.entencenter.core.data.livetv.model.StreamReference
import de.entencenter.core.data.livetv.model.StreamType
import de.entencenter.core.data.livetv.parser.M3uParser
import de.entencenter.core.data.model.AppSettings
import de.entencenter.core.data.model.FskRating
import de.entencenter.core.data.model.LiveTvProviderInfo
import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.model.MediaStatus
import de.entencenter.core.data.model.MediaType
import de.entencenter.core.data.model.NasDevice
import de.entencenter.core.data.model.NasProtocol
import de.entencenter.core.data.model.RecordingItem
import de.entencenter.core.data.model.RecordingStatus
import de.entencenter.core.data.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

class EntenCenterRepository {

    val providers: List<LiveTvProviderInfo> = listOf(
        LiveTvProviderInfo("all", "Alle", "Alle verfügbaren Live-TV-Sender"),
        LiveTvProviderInfo("ard", "ARD", "Öffentlich-rechtliche Sender der ARD"),
        LiveTvProviderInfo("zdf", "ZDF", "ZDF, ZDFneo und ZDFinfo"),
        LiveTvProviderInfo("pluto_tv", "Pluto TV", "Kostenloses FAST-Streaming"),
        LiveTvProviderInfo("custom_m3u", "Eigene M3U", "Benutzerdefinierte M3U-Playlists")
    )

    private val _profiles = MutableStateFlow(defaultProfiles())
    val profiles: StateFlow<List<UserProfile>> = _profiles.asStateFlow()

    private val _activeProfileId = MutableStateFlow("profile_admin")
    val activeProfileId: StateFlow<String> = _activeProfileId.asStateFlow()

    private val _mediaItems = MutableStateFlow(defaultMediaItems())
    val mediaItems: StateFlow<List<MediaItem>> = _mediaItems.asStateFlow()

    private val _channels = MutableStateFlow(defaultChannels())
    val channels: StateFlow<List<Channel>> = _channels.asStateFlow()

    private val _programs = MutableStateFlow(defaultPrograms())
    val programs: StateFlow<List<Program>> = _programs.asStateFlow()

    private val _nasDevices = MutableStateFlow(defaultNasDevices())
    val nasDevices: StateFlow<List<NasDevice>> = _nasDevices.asStateFlow()

    private val _recordings = MutableStateFlow(defaultRecordings())
    val recordings: StateFlow<List<RecordingItem>> = _recordings.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun activeProfile(): UserProfile =
        _profiles.value.firstOrNull { it.id == _activeProfileId.value } ?: _profiles.value.first()

    fun selectProfile(profileId: String) {
        if (_profiles.value.any { it.id == profileId }) {
            _activeProfileId.value = profileId
        }
    }

    fun addProfile(name: String, fskRating: FskRating, isAdmin: Boolean = false) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val newProfile = UserProfile(
            id = "profile_${UUID.randomUUID().toString().take(8)}",
            nasId = _nasDevices.value.firstOrNull()?.id ?: "nas_1",
            name = trimmed,
            fskRating = fskRating,
            isAdmin = isAdmin
        )
        _profiles.update { it + newProfile }
        _activeProfileId.value = newProfile.id
    }

    fun toggleWatchlist(itemId: String) {
        _mediaItems.update { list ->
            list.map { if (it.id == itemId) it.toggleWatchlist() else it }
        }
    }

    fun toggleFavorite(itemId: String) {
        _mediaItems.update { list ->
            list.map { if (it.id == itemId) it.toggleFavorite() else it }
        }
    }

    fun toggleSeen(itemId: String) {
        _mediaItems.update { list ->
            list.map { if (it.id == itemId) it.markSeen(!it.isSeen) else it }
        }
    }

    fun updatePlaybackPosition(itemId: String, positionMs: Long) {
        _mediaItems.update { list ->
            list.map { if (it.id == itemId) it.withPlayPosition(positionMs) else it }
        }
    }

    fun toggleChannelHidden(channelId: String) {
        _channels.update { list ->
            list.map { if (it.id == channelId) it.withHidden(!it.isHidden) else it }
        }
    }

    fun importM3uPlaylist(rawContent: String): Int {
        val parsed = M3uParser.parse(rawContent, "custom_m3u")
        if (parsed.isNotEmpty()) {
            _channels.update { current ->
                val basePosition = current.size
                current + parsed.mapIndexed { idx, ch -> ch.withPosition(basePosition + idx) }
            }
        }
        return parsed.size
    }

    fun addNasDevice(
        name: String,
        host: String,
        port: Int,
        protocol: NasProtocol,
        sharePath: String,
        username: String
    ) {
        if (name.isBlank() || host.isBlank()) return
        val device = NasDevice(
            id = "nas_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            host = host.trim(),
            port = port,
            protocol = protocol,
            sharePath = sharePath.trim().ifBlank { "/Medien" },
            username = username.trim(),
            isConnected = false,
            isOnline = true,
            usedSpaceGb = 0L,
            totalSpaceGb = 4000L
        )
        _nasDevices.update { it + device }
    }

    fun connectNas(deviceId: String) {
        _nasDevices.update { list ->
            list.map {
                it.copy(
                    isConnected = it.id == deviceId,
                    isOnline = if (it.id == deviceId) true else it.isOnline,
                    lastSyncMs = if (it.id == deviceId) System.currentTimeMillis() else it.lastSyncMs
                )
            }
        }
    }

    fun removeNasDevice(deviceId: String) {
        _nasDevices.update { list -> list.filterNot { it.id == deviceId } }
    }

    fun scheduleRecording(channelName: String, title: String, durationMinutes: Int, quality: String) {
        val item = RecordingItem(
            id = "rec_${UUID.randomUUID().toString().take(8)}",
            channelName = channelName,
            title = title.trim().ifBlank { "Aufnahme $channelName" },
            startTimeMs = System.currentTimeMillis() + 3_600_000L,
            durationMinutes = durationMinutes.coerceIn(5, 360),
            quality = quality,
            sizeMb = 0,
            status = RecordingStatus.SCHEDULED
        )
        _recordings.update { listOf(item) + it }
    }

    fun deleteRecording(recordingId: String) {
        _recordings.update { list -> list.filterNot { it.id == recordingId } }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _settings.update(transform)
    }

    fun clearCache() {
        _settings.update { it.copy(cacheSizeMb = 0) }
    }

    fun currentProgramFor(channelId: String): Program? {
        val now = System.currentTimeMillis()
        return _programs.value.firstOrNull { it.channelId == channelId && now in it.startTimeMs..it.endTimeMs }
            ?: _programs.value.firstOrNull { it.channelId == channelId }
    }

    private fun defaultProfiles(): List<UserProfile> = listOf(
        UserProfile.createAdmin(
            id = "profile_admin",
            nasId = "nas_synology",
            name = "Hauptprofil (Admin)",
            fskRating = FskRating.FSK_18
        ),
        UserProfile.createStandard(
            id = "profile_kids",
            nasId = "nas_synology",
            name = "Kinder",
            fskRating = FskRating.FSK_6
        ),
        UserProfile.createStandard(
            id = "profile_guest",
            nasId = "nas_synology",
            name = "Gast",
            fskRating = FskRating.FSK_12
        )
    )

    private fun defaultMediaItems(): List<MediaItem> = listOf(
        MediaItem(
            id = "movie_1",
            nasId = "nas_synology",
            title = "Big Buck Bunny",
            overview = "Ein gutmütiger Hase wird von drei frechen Nagetieren geärgert und schmiedet einen witzigen Plan. Beispiel-Film aus der NAS-Mediathek.",
            type = MediaType.MOVIE,
            status = MediaStatus.AVAILABLE,
            genres = listOf("Animation", "Komödie"),
            year = 2008,
            durationMinutes = 10,
            rating = 8.4,
            playPositionMs = 210_000L,
            isWatchlisted = true,
            isFavorite = true,
            resolution = "1080p Full HD",
            codec = "H.264",
            parentalControlFsk = 0,
            externalUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"
        ),
        MediaItem(
            id = "movie_2",
            nasId = "nas_synology",
            title = "Sintel",
            overview = "Eine junge Kriegerin macht sich auf eine gefahrvolle Reise durch verschneite Berge, um ihren verlorenen Drachenfreund zu finden.",
            type = MediaType.MOVIE,
            status = MediaStatus.AVAILABLE,
            genres = listOf("Fantasy", "Abenteuer"),
            year = 2010,
            durationMinutes = 15,
            rating = 8.7,
            playPositionMs = 420_000L,
            isWatchlisted = true,
            resolution = "1080p Full HD",
            codec = "H.264",
            parentalControlFsk = 12,
            externalUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4"
        ),
        MediaItem(
            id = "movie_3",
            nasId = "nas_synology",
            title = "Tears of Steel",
            overview = "Sci-Fi-Kurzfilm aus Amsterdam: Eine Gruppe Wissenschaftler und Soldaten versucht, die Zukunft der Menschheit zu retten.",
            type = MediaType.MOVIE,
            status = MediaStatus.AVAILABLE,
            genres = listOf("Sci-Fi", "Action"),
            year = 2012,
            durationMinutes = 12,
            rating = 7.9,
            resolution = "4K UHD",
            codec = "HEVC",
            parentalControlFsk = 16,
            externalUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4"
        ),
        MediaItem(
            id = "series_1",
            nasId = "nas_synology",
            title = "Nordlichter – S01E03",
            overview = "Dritte Folge der Natur-Dokumentarserie über Polarlichter, Fjorde und die Wildnis Skandinaviens.",
            type = MediaType.SERIES,
            status = MediaStatus.OFFLINE,
            genres = listOf("Dokumentation", "Natur"),
            year = 2024,
            durationMinutes = 45,
            rating = 9.1,
            seasonNumber = 1,
            episodeNumber = 3,
            seriesTitle = "Nordlichter",
            playPositionMs = 1_140_000L,
            resolution = "1080p",
            parentalControlFsk = 0
        ),
        MediaItem(
            id = "music_1",
            nasId = "nas_synology",
            title = "Abendklänge (FLAC Album)",
            overview = "Ruhige Akustik- und Ambient-Stücke für entspannte Stunden – verlustfrei vom Heim-NAS.",
            type = MediaType.MUSIC,
            status = MediaStatus.AVAILABLE,
            artist = "Enten Ensemble",
            album = "Abendklänge",
            genres = listOf("Ambient", "Akustik"),
            year = 2025,
            durationMinutes = 42,
            rating = 8.2,
            codec = "FLAC",
            parentalControlFsk = 0
        ),
        MediaItem(
            id = "image_1",
            nasId = "nas_synology",
            title = "Sommerurlaub Ostsee 2025",
            overview = "148 hochauflösende Fotos vom Familienurlaub an der Ostseeküste.",
            type = MediaType.IMAGE,
            status = MediaStatus.AVAILABLE,
            genres = listOf("Reise", "Familie"),
            year = 2025,
            durationMinutes = 0,
            resolution = "6000×4000",
            parentalControlFsk = 0
        ),
        MediaItem(
            id = "doc_1",
            nasId = "nas_synology",
            title = "NAS-Einrichtungshandbuch.pdf",
            overview = "Anleitung für SMB 3, WebDAV mit TLS, VPN-Fernzugriff und automatische Backups.",
            type = MediaType.DOCUMENT,
            status = MediaStatus.OFFLINE,
            genres = listOf("Handbuch", "Technik"),
            year = 2026,
            durationMinutes = 0,
            parentalControlFsk = 0
        )
    )

    private fun defaultChannels(): List<Channel> = listOf(
        Channel(
            id = "ard_das_erste",
            providerId = "ard",
            name = "Das Erste HD",
            group = "Öffentlich-rechtlich",
            position = 0,
            epgId = "ard.de",
            streamReference = StreamReference("https://daserste-live.ard-mcdn.de/daserste/live/hls/de/master.m3u8", StreamType.HLS)
        ),
        Channel(
            id = "ard_tagesschau24",
            providerId = "ard",
            name = "tagesschau24 HD",
            group = "Nachrichten",
            position = 1,
            epgId = "tagesschau24.de",
            streamReference = StreamReference("https://tagesschau.akamaized.net/hls/live/2020115/tagesschau/tagesschau_1/master.m3u8", StreamType.HLS)
        ),
        Channel(
            id = "ard_arte",
            providerId = "ard",
            name = "ARTE HD",
            group = "Kultur",
            position = 2,
            epgId = "arte.de",
            streamReference = StreamReference("https://artesimulcast.akamaized.net/hls/live/2031003/artelive_de/master.m3u8", StreamType.HLS)
        ),
        Channel(
            id = "zdf_main",
            providerId = "zdf",
            name = "ZDF HD",
            group = "Öffentlich-rechtlich",
            position = 3,
            epgId = "zdf.de",
            streamReference = StreamReference("https://zdf-hls-15.akamaized.net/hls/live/2016498/de/high/master.m3u8", StreamType.HLS)
        ),
        Channel(
            id = "zdf_neo",
            providerId = "zdf",
            name = "ZDFneo HD",
            group = "Unterhaltung",
            position = 4,
            epgId = "zdfneo.de",
            streamReference = StreamReference("https://zdf-hls-16.akamaized.net/hls/live/2016499/de/high/master.m3u8", StreamType.HLS)
        ),
        Channel(
            id = "zdf_info",
            providerId = "zdf",
            name = "ZDFinfo HD",
            group = "Dokumentation",
            position = 5,
            epgId = "zdfinfo.de",
            streamReference = StreamReference("https://zdf-hls-17.akamaized.net/hls/live/2016500/de/high/master.m3u8", StreamType.HLS)
        ),
        Channel(
            id = "pluto_nature",
            providerId = "pluto_tv",
            name = "Pluto TV Natur",
            group = "FAST Streaming",
            position = 6,
            epgId = "pluto_nature",
            streamReference = StreamReference("https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4", StreamType.HTTP)
        )
    )

    private fun defaultPrograms(): List<Program> {
        val now = System.currentTimeMillis()
        val halfHour = 30 * 60_000L
        return listOf(
            Program("p1", "ard_das_erste", "ard.de", "Tagesschau", "Nachrichten aus Deutschland und der Welt.", now - 12 * 60_000L, now + halfHour, "Nachrichten", 35),
            Program("p2", "ard_tagesschau24", "tagesschau24.de", "tagesschau24 Live", "Aktuelle Berichterstattung rund um die Uhr.", now - 20 * 60_000L, now + 40 * 60_000L, "Nachrichten", 50),
            Program("p3", "ard_arte", "arte.de", "Geheimnisse der Tiefsee", "Expedition in unerforschte Ozeangräben.", now - 25 * 60_000L, now + 35 * 60_000L, "Dokumentation", 42),
            Program("p4", "zdf_main", "zdf.de", "heute – Nachrichten", "Das aktuelle Nachrichtenmagazin im ZDF.", now - 10 * 60_000L, now + 20 * 60_000L, "Nachrichten", 33),
            Program("p5", "zdf_neo", "zdfneo.de", "neo Magazin Klassiker", "Unterhaltung und Satire am Abend.", now - 15 * 60_000L, now + 45 * 60_000L, "Unterhaltung", 25),
            Program("p6", "zdf_info", "zdfinfo.de", "Weltgeschichte kompakt", "Spannende Rückblicke auf historische Wendepunkte.", now - 30 * 60_000L, now + 30 * 60_000L, "Doku", 55),
            Program("p7", "pluto_nature", "pluto_nature", "Wildes Europa", "Beeindruckende Tieraufnahmen von den Alpen bis zur Nordsee.", now - 10 * 60_000L, now + 50 * 60_000L, "Natur", 18)
        )
    }

    private fun defaultNasDevices(): List<NasDevice> = listOf(
        NasDevice(
            id = "nas_synology",
            name = "Synology DiskStation",
            host = "192.168.178.20",
            port = 445,
            protocol = NasProtocol.SMB,
            sharePath = "/video",
            username = "familie",
            isConnected = true,
            isOnline = true,
            usedSpaceGb = 2480L,
            totalSpaceGb = 8000L
        ),
        NasDevice(
            id = "nas_fritzbox",
            name = "FRITZ!Box Mediaserver",
            host = "192.168.178.1",
            port = 8200,
            protocol = NasProtocol.UPNP,
            sharePath = "/FRITZ.NAS",
            isConnected = false,
            isOnline = true,
            usedSpaceGb = 320L,
            totalSpaceGb = 1000L
        ),
        NasDevice(
            id = "nas_webdav",
            name = "Cloud WebDAV (TLS)",
            host = "nas.mein-heimnetz.de",
            port = 443,
            protocol = NasProtocol.WEBDAV,
            sharePath = "/medien",
            username = "admin",
            isConnected = false,
            isOnline = false,
            usedSpaceGb = 640L,
            totalSpaceGb = 2000L
        )
    )

    private fun defaultRecordings(): List<RecordingItem> {
        val now = System.currentTimeMillis()
        return listOf(
            RecordingItem(
                id = "rec_1",
                channelName = "ARTE HD",
                title = "Geheimnisse der Tiefsee",
                startTimeMs = now - 86_400_000L,
                durationMinutes = 60,
                quality = "Full HD 1080p",
                sizeMb = 1840,
                status = RecordingStatus.COMPLETED
            ),
            RecordingItem(
                id = "rec_2",
                channelName = "Das Erste HD",
                title = "Tagesschau 20:00",
                startTimeMs = now + 7_200_000L,
                durationMinutes = 15,
                quality = "Full HD 1080p",
                sizeMb = 0,
                status = RecordingStatus.SCHEDULED
            ),
            RecordingItem(
                id = "rec_3",
                channelName = "ZDFinfo HD",
                title = "Weltgeschichte kompakt",
                startTimeMs = now - 600_000L,
                durationMinutes = 45,
                quality = "HD 720p",
                sizeMb = 420,
                status = RecordingStatus.RECORDING
            )
        )
    }
}
