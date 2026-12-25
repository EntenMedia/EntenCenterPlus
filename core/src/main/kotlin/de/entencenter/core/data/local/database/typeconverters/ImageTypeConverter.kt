package de.entencenter.core.data.local.database.typeconverters

import androidx.room.TypeConverter

/**
 * Room-[TypeConverter] für bildspezifische Typen der EntenCenter-Plus-Datenbank.
 *
 * Wandelt zwischen den von Room unterstützten Spaltentypen (String, Int) und den
 * domänenspezifischen Bild-Typen um:
 * - [ImageOrientation] <-> [String]
 * - [ImageFormat] <-> [String]
 * - [ImageDimensions] <-> [String] (Format "BreitexHöhe", z. B. "1920x1080")
 * - [ExifOrientation] <-> [Int] (EXIF-Orientierungs-Tag 1–8)
 */
class ImageTypeConverter {

    // ------------------------------------------------------------------
    // ImageOrientation
    // ------------------------------------------------------------------

    @TypeConverter
    fun fromImageOrientation(orientation: ImageOrientation?): String? = orientation?.name

    @TypeConverter
    fun toImageOrientation(value: String?): ImageOrientation? =
        value?.let { ImageOrientation.valueOf(it) }

    // ------------------------------------------------------------------
    // ImageFormat
    // ------------------------------------------------------------------

    @TypeConverter
    fun fromImageFormat(format: ImageFormat?): String? = format?.name

    @TypeConverter
    fun toImageFormat(value: String?): ImageFormat? =
        value?.let { ImageFormat.valueOf(it) }

    // ------------------------------------------------------------------
    // ImageDimensions
    // ------------------------------------------------------------------

    @TypeConverter
    fun fromImageDimensions(dimensions: ImageDimensions?): String? =
        dimensions?.let { "${it.width}x${it.height}" }

    @TypeConverter
    fun toImageDimensions(value: String?): ImageDimensions? {
        return value?.let {
            val parts = it.split("x").map { it.trim().toIntOrNull() }
            if (parts.size == 2 && parts.all { it != null }) {
                ImageDimensions(parts[0]!!, parts[1]!!)
            } else {
                null
            }
        }
    }

    // ------------------------------------------------------------------
    // ExifOrientation
    // ------------------------------------------------------------------

    @TypeConverter
    fun fromExifOrientation(orientation: ExifOrientation?): Int? = orientation?.value

    @TypeConverter
    fun toExifOrientation(value: Int?): ExifOrientation? =
        value?.let { ExifOrientation.fromValue(it) }

    // ------------------------------------------------------------------
    // Domänen-Typen
    // ------------------------------------------------------------------

    /**
     * Orientierung eines Bildes gemäß EXIF/Orientierungs-Tag.
     */
    enum class ImageOrientation(val label: String) {
        ROTATE_0("Normal"),
        ROTATE_90("Um 90° im Uhrzeigersinn gedreht"),
        ROTATE_180("Um 180° gedreht"),
        ROTATE_270("Um 270° im Uhrzeigersinn gedreht"),
        FLIP_HORIZONTAL("Horizontal gespiegelt"),
        FLIP_VERTICAL("Vertikal gespiegelt"),
        TRANSPOSE("Transponiert"),
        TRANSVERSE("Quer transponiert")
    }

    /**
     * Bildformat mit zugehörigem MIME-Typ.
     */
    enum class ImageFormat(val mimeType: String) {
        JPEG("image/jpeg"),
        PNG("image/png"),
        WEBP("image/webp"),
        HEIF("image/heif"),
        HEIC("image/heic"),
        BMP("image/bmp"),
        GIF("image/gif"),
        RAW("image/x-raw"),
        UNKNOWN("application/octet-stream")
    }

    /**
     * Pixelmaße eines Bildes.
     */
    data class ImageDimensions(val width: Int, val height: Int) {
        val aspectRatio: Float
            get() = if (height > 0) width.toFloat() / height else 0f
        val isLandscape: Boolean get() = width > height
        val isPortrait: Boolean get() = height > width
        val isSquare: Boolean get() = width == height

        override fun toString(): String = "$width × $height"
    }

    /**
     * EXIF-Orientierungs-Tag (Werte 1–8).
     */
    enum class ExifOrientation(private val value: Int) {
        NORMAL(1),
        FLIP_HORIZONTAL(2),
        ROTATE_180(3),
        FLIP_VERTICAL(4),
        TRANSPOSE(5),
        ROTATE_270(6),
        TRANSVERSE(7),
        ROTATE_90(8);

        companion object {
            fun fromValue(value: Int): ExifOrientation? =
                values().firstOrNull { it.value == value }
        }
    }
}
