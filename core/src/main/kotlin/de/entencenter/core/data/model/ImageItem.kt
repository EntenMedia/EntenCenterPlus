package de.entencenter.core.data.model

import kotlinx.serialization.Serializable

@Serializable
data class ImageItem(
    val id: String,
    val nasId: String,
    val profileId: String?,
    val path: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val orientation: Int = 1,
    val dateTaken: Long?,
    val dateModified: Long,
    val thumbnailPath: String?,
    val thumbnailUrl: String?,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val tags: List<String> = emptyList(),
    val album: String?,
    val cameraMake: String?,
    val cameraModel: String?,
    val gpsLatitude: Double?,
    val gpsLongitude: Double?,
    val checksum: String?
) {

    val aspectRatio: Float
        get() = if (height == 0) 1f else width.toFloat() / height

    val isPortrait: Boolean
        get() = height > width

    val isLandscape: Boolean
        get() = width > height

    fun copyWithThumbnail(thumbnailPath: String?, thumbnailUrl: String?): ImageItem =
        copy(thumbnailPath = thumbnailPath, thumbnailUrl = thumbnailUrl)

    fun copyWithMetadata(
        width: Int = this.width,
        height: Int = this.height,
        orientation: Int = this.orientation,
        dateTaken: Long? = this.dateTaken,
        cameraMake: String? = this.cameraMake,
        cameraModel: String? = this.cameraModel,
        gpsLatitude: Double? = this.gpsLatitude,
        gpsLongitude: Double? = this.gpsLongitude
    ): ImageItem =
        copy(
            width = width,
            height = height,
            orientation = orientation,
            dateTaken = dateTaken,
            cameraMake = cameraMake,
            cameraModel = cameraModel,
            gpsLatitude = gpsLatitude,
            gpsLongitude = gpsLongitude
        )
}
