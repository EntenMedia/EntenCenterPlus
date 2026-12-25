package de.entencenter.core.data.model

import kotlinx.serialization.Serializable
import java.net.URI

@Serializable
sealed interface PlaybackItem {

    val id: String
    val nasId: String?
    val profileId: String?
    val title: String
    val description: String?
    val posterUrl: String?
    val backdropUrl: String?
    val durationMs: Long?
    val mediaType: MediaType
    val dateAddedMs: Long?
    val dateModifiedMs: Long?
    val stream: StreamReference
    val metadata: PlaybackMetadata?

    val requiresDrm: Boolean get() = stream.isDrm
    val isRecordable: Boolean get() = stream.isRecordable
    val isLive: Boolean get() = stream.isLive
}

@Serializable
data class StreamReference(
    val uri: String,
    val headers: Map<String, String> = emptyMap(),
    val mimeType: String? = null,
    val drmConfig: DrmConfig? = null,
    val isDrm: Boolean = false,
    val isRecordable: Boolean = true,
    val isLive: Boolean = false,
    val startTimeMs: Long? = null,
    val endTimeMs: Long? = null
) {
    fun toUri(): URI = URI(uri)
}

@Serializable
data class PlaybackMetadata(
    val genre: List<String> = emptyList(),
    val director: List<String> = emptyList(),
    val cast: List<String> = emptyList(),
    val year: Int? = null,
    val rating: Float? = null,
    val fskRating: FskRating? = null,
    val subtitles: List<SubtitleTrackInfo> = emptyList(),
    val audioTracks: List<AudioTrackInfo> = emptyList(),
    val chapters: List<Chapter> = emptyList(),
    val trailerUrl: String? = null
)

@Serializable
data class VideoItem(
    override val id: String,
    override val nasId: String?,
    override val profileId: String?,
    override val title: String,
    override val description: String?,
    override val posterUrl: String?,
    override val backdropUrl: String?,
    override val durationMs: Long?,
    override val mediaType: MediaType,
    override val dateAddedMs: Long?,
    override val dateModifiedMs: Long?,
    override val stream: StreamReference,
    override val metadata: PlaybackMetadata?,
    val resolutionWidth: Int? = null,
    val resolutionHeight: Int? = null,
    val videoCodec: String? = null,
    val hasHdr: Boolean = false,
    val is3d: Boolean = false
) : PlaybackItem

@Serializable
data class AudioItem(
    override val id: String,
    override val nasId: String?,
    override val profileId: String?,
    override val title: String,
    override val description: String?,
    override val posterUrl: String?,
    override val backdropUrl: String?,
    override val durationMs: Long?,
    override val mediaType: MediaType,
    override val dateAddedMs: Long?,
    override val dateModifiedMs: Long?,
    override val stream: StreamReference,
    override val metadata: PlaybackMetadata?,
    val album: String? = null,
    val artist: String? = null,
    val trackNumber: Int? = null,
    val discNumber: Int? = null,
    val audioCodec: String? = null,
    val bitrate: Int? = null,
    val sampleRate: Int? = null
) : PlaybackItem

@Serializable
data class PlaybackImageItem(
    override val id: String,
    override val nasId: String?,
    override val profileId: String?,
    override val title: String,
    override val description: String?,
    override val posterUrl: String?,
    override val backdropUrl: String?,
    override val durationMs: Long? = null,
    override val mediaType: MediaType,
    override val dateAddedMs: Long?,
    override val dateModifiedMs: Long?,
    override val stream: StreamReference,
    override val metadata: PlaybackMetadata? = null,
    val width: Int? = null,
    val height: Int? = null,
    val imageMimeType: String? = null
) : PlaybackItem

@Serializable
data class LiveStreamItem(
    override val id: String,
    override val nasId: String?,
    override val profileId: String?,
    override val title: String,
    override val description: String?,
    override val posterUrl: String?,
    override val backdropUrl: String?,
    override val durationMs: Long? = null,
    override val mediaType: MediaType,
    override val dateAddedMs: Long?,
    override val dateModifiedMs: Long?,
    override val stream: StreamReference,
    override val metadata: PlaybackMetadata?,
    val channelId: String? = null,
    val channelName: String? = null,
    val channelLogo: String? = null,
    val epgId: String? = null,
    val currentProgram: String? = null,
    val currentProgramEndMs: Long? = null,
    val nextProgram: String? = null,
    val nextProgramStartMs: Long? = null,
    val groupTitle: String? = null,
    val tvgId: String? = null,
    val tvgName: String? = null,
    val tvgLogo: String? = null
) : PlaybackItem

@Serializable
data class M3uEntryItem(
    override val id: String,
    override val nasId: String?,
    override val profileId: String?,
    override val title: String,
    override val description: String?,
    override val posterUrl: String?,
    override val backdropUrl: String?,
    override val durationMs: Long? = null,
    override val mediaType: MediaType,
    override val dateAddedMs: Long?,
    override val dateModifiedMs: Long?,
    override val stream: StreamReference,
    override val metadata: PlaybackMetadata?,
    val m3uEntry: M3uEntry,
    val playlistId: String? = null,
    val playlistName: String? = null
) : PlaybackItem

@Serializable
data class DocumentItem(
    override val id: String,
    override val nasId: String?,
    override val profileId: String?,
    override val title: String,
    override val description: String?,
    override val posterUrl: String?,
    override val backdropUrl: String?,
    override val durationMs: Long? = null,
    override val mediaType: MediaType,
    override val dateAddedMs: Long?,
    override val dateModifiedMs: Long?,
    override val stream: StreamReference,
    override val metadata: PlaybackMetadata? = null,
    val documentType: String? = null,
    val pageCount: Int? = null,
    val sizeBytes: Long? = null
) : PlaybackItem
