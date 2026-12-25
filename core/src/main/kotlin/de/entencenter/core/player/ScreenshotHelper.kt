package de.entencenter.core.player

import android.content.Context
import android.graphics.Bitmap
import android.view.TextureView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Erstellt Screenshots aus dem aktuellen Player-Frame, ohne die Wiedergabe zu unterbrechen.
 * Die Erfassung erfolgt über die angeschlossene [TextureView], auf der Media3 das Video rendert.
 */
class ScreenshotHelper(private val context: Context) {

    private var textureView: TextureView? = null

    /**
     * Bindet die [TextureView], die vom Player für die Videoausgabe verwendet wird.
     */
    fun bindTextureView(textureView: TextureView) {
        this.textureView = textureView
    }

    /**
     * Löst die Bindung zur TextureView auf.
     */
    fun unbind() {
        textureView = null
    }

    /**
     * Erstellt einen Screenshot des aktuellen Frames und speichert ihn im App-Cache.
     * Gibt die [File] zurück oder `null`, wenn kein Frame verfügbar ist.
     * Dieser Aufruf muss aus einer Coroutine erfolgen.
     */
    suspend fun captureScreenshot(): File? {
        return withContext(Dispatchers.Main) {
            val view = textureView ?: return@withContext null
            if (!view.isAvailable || view.width <= 0 || view.height <= 0) {
                return@withContext null
            }

            val bitmap = view.getBitmap()
            if (bitmap == null) {
                return@withContext null
            }

            val file = saveBitmapToCache(bitmap)
            bitmap.recycle()
            file
        }
    }

    private fun saveBitmapToCache(bitmap: Bitmap): File? {
        val screenshotDir = File(context.cacheDir, "screenshots")
        if (!screenshotDir.exists() && !screenshotDir.mkdirs()) {
            return null
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmssSSS", Locale.GERMANY).format(Date())
        val file = File(screenshotDir, "screenshot_$timestamp.jpg")

        return try {
            FileOutputStream(file).use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, outputStream)
            }
            file
        } catch (e: Exception) {
            null
        }
    }
}
