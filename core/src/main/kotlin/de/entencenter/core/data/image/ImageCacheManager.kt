package de.entencenter.core.data.image

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.LruCache
import androidx.annotation.VisibleForTesting

/**
 * Zentraler, threadsicherer Bild-Cache mit größenbegrenztem Speicher.
 *
 * Auf Android TV / Google TV wird ein kleineres Limit verwendet, um den RAM-Verbrauch
 * gering zu halten. Der Cache speichert [android.graphics.Bitmap]-Objekte und ist
 * sowohl für Haupt- als auch Hintergrund-Threads geeignet.
 */
class ImageCacheManager private constructor(
    context: Context,
    maxSizeBytes: Long
) {

    private val applicationContext = context.applicationContext

    init {
        require(maxSizeBytes > 0) { "maxSizeBytes muss größer als 0 sein" }
    }

    private val maxSize: Int = (maxSizeBytes.coerceAtMost(Int.MAX_VALUE.toLong())).toInt()

    private val cache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(maxSize) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.byteCount.toInt().coerceAtLeast(1)
        }
    }

    companion object {

        @Volatile
        private var INSTANCE: ImageCacheManager? = null

        /**
         * Gibt die Singleton-Instanz zurück. Erzeugt sie bei erstem Aufruf mit einem
         * geräteabhängigen Limit (kleiner auf TV / Low-RAM-Geräten).
         */
        @JvmStatic
        fun getInstance(context: Context): ImageCacheManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: createDefault(context).also { INSTANCE = it }
            }
        }

        /**
         * Erzeugt eine neue Instanz mit einem expliziten Limit in Bytes.
         */
        @JvmStatic
        @VisibleForTesting
        fun create(context: Context, maxSizeBytes: Long): ImageCacheManager {
            return ImageCacheManager(context, maxSizeBytes)
        }

        private fun createDefault(context: Context): ImageCacheManager {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memoryClassBytes = activityManager.memoryClass.toLong() * 1024L * 1024L
            val isTv = context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
            val isLowRam = activityManager.isLowRamDevice

            val maxSizeBytes = if (isTv || isLowRam) {
                // TV / Low-RAM: maximal 1/8 des Heaps, zwischen 16 und 64 MB
                (memoryClassBytes / 8)
                    .coerceAtLeast(16L * 1024 * 1024)
                    .coerceAtMost(64L * 1024 * 1024)
            } else {
                // Handy / Tablet: maximal 1/4 des Heaps, zwischen 32 und 256 MB
                (memoryClassBytes / 4)
                    .coerceAtLeast(32L * 1024 * 1024)
                    .coerceAtMost(256L * 1024 * 1024)
            }
            return ImageCacheManager(context, maxSizeBytes)
        }
    }

    /**
     * Gibt das gecachte Bitmap zum [key] zurück oder null, falls nicht vorhanden.
     */
    fun get(key: String): Bitmap? = cache.get(key)

    /**
     * Speichert [bitmap] unter [key] im Cache.
     *
     * @return true, wenn das Bitmap gespeichert wurde; false, wenn es das Cache-Limit überschreitet.
     */
    fun put(key: String, bitmap: Bitmap): Boolean {
        val size = bitmap.byteCount.toInt().coerceAtLeast(1)
        if (size > maxSize) return false
        cache.put(key, bitmap)
        return true
    }

    /**
     * Entfernt den Eintrag zum [key] aus dem Cache.
     */
    fun remove(key: String) {
        cache.remove(key)
    }

    /**
     * Leert den gesamten Cache und gibt alle referenzierten Bitmaps frei.
     */
    fun evictAll() {
        cache.evictAll()
    }

    /**
     * Gibt die aktuell verwendete Cache-Größe in Bytes zurück.
     */
    fun size(): Long = cache.size().toLong()

    /**
     * Gibt das maximale Cache-Limit in Bytes zurück.
     */
    fun maxSize(): Long = maxSize.toLong()

    /**
     * Gibt die Anzahl der aktuell gecachten Bitmaps zurück.
     */
    fun count(): Int = cache.snapshot().size

    /**
     * Entfernt Einträge, bis die Cache-Größe unter [maxSize] liegt.
     */
    fun trimToSize(maxSize: Int) {
        cache.trimToSize(maxSize.coerceAtLeast(0).coerceAtMost(this.maxSize))
    }

    /**
     * Gibt true zurück, wenn das aktuelle Gerät ein Android TV / Google TV ist.
     */
    fun isTvDevice(): Boolean = applicationContext.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)

    /**
     * Gibt true zurück, wenn das Gerät als Low-RAM-Gerät eingestuft ist.
     */
    fun isLowRamDevice(): Boolean {
        val activityManager = applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        return activityManager.isLowRamDevice
    }

    /**
     * Schließt den Cache und gibt alle Ressourcen frei.
     */
    fun close() {
        evictAll()
    }
}
