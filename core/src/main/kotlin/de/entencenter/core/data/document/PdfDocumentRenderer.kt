package de.entencenter.core.data.document

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileNotFoundException

/**
 * Rendert PDF-Seiten zur Anzeige in der Dokumentvorschau.
 *
 * Nutzt [android.graphics.pdf.PdfRenderer] (ab API 21) und liefert speicherschonend
 * Bitmap-Renderings einzelner Seiten. Die PDF-Datei wird nicht vollständig in den
 * Arbeitsspeicher geladen; pro Seite wird nur das angeforderte Rendering erzeugt.
 */
class PdfDocumentRenderer private constructor(
    private val pdfFile: File
) : AutoCloseable {

    private var pfd: ParcelFileDescriptor? = null
    private var renderer: PdfRenderer? = null
    private var isOpened = false

    /**
     * Öffnet die PDF-Datei und bereitet den Renderer vor.
     * Muss vor [pageCount], [pageSize] oder [renderPage] aufgerufen werden.
     */
    fun open() {
        if (isOpened) return
        if (!pdfFile.exists()) {
            throw FileNotFoundException("PDF-Datei nicht gefunden: ${pdfFile.absolutePath}")
        }
        pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
        renderer = PdfRenderer(pfd!!)
        isOpened = true
    }

    /**
     * Gibt die Gesamtzahl der Seiten zurück.
     */
    val pageCount: Int
        get() {
            ensureOpened()
            return renderer!!.pageCount
        }

    /**
     * Natürliche Größe einer PDF-Seite in Pixeln (wie im Dokument definiert).
     */
    data class PdfPageSize(val width: Int, val height: Int)

    /**
     * Gibt die natürliche Größe der angegebenen Seite zurück.
     */
    fun pageSize(pageIndex: Int): PdfPageSize {
        ensureOpened()
        validatePageIndex(pageIndex)
        return renderer!!.openPage(pageIndex).use { page ->
            PdfPageSize(page.width, page.height)
        }
    }

    /**
     * Rendert die angegebene Seite in ein neues Bitmap mit der gewünschten Zielgröße.
     * Das Bitmap ist vom Aufrufer nach Gebrauch zu recyceln, um Speicher freizugeben.
     */
    fun renderPage(pageIndex: Int, targetWidth: Int, targetHeight: Int): Bitmap {
        ensureOpened()
        validatePageIndex(pageIndex)
        validateTargetSize(targetWidth, targetHeight)
        return renderer!!.openPage(pageIndex).use { page ->
            Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888).also { bitmap ->
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            }
        }
    }

    /**
     * Rendert die angegebene Seite in ein bereits existierendes Bitmap.
     * Nützlich für die Wiederverwendung von Bitmaps (z. B. in einem Seiten-Cache).
     */
    fun renderPageInto(pageIndex: Int, targetBitmap: Bitmap) {
        ensureOpened()
        validatePageIndex(pageIndex)
        renderer!!.openPage(pageIndex).use { page ->
            page.render(targetBitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        }
    }

    /**
     * Prüft, ob die Datei ein lesbares PDF ist, ohne den Renderer dauerhaft offen zu halten.
     */
    fun isValidPdf(): Boolean {
        return try {
            open()
            true
        } catch (e: Exception) {
            false
        } finally {
            close()
        }
    }

    override fun close() {
        renderer?.close()
        renderer = null
        pfd?.close()
        pfd = null
        isOpened = false
    }

    private fun ensureOpened() {
        if (!isOpened) {
            throw IllegalStateException("PdfDocumentRenderer wurde nicht geöffnet. open() aufrufen.")
        }
    }

    private fun validatePageIndex(pageIndex: Int) {
        val count = pageCount
        if (pageIndex < 0 || pageIndex >= count) {
            throw IndexOutOfBoundsException("Seitenindex $pageIndex ist außerhalb des Bereichs 0..${count - 1}")
        }
    }

    private fun validateTargetSize(width: Int, height: Int) {
        if (width <= 0 || height <= 0) {
            throw IllegalArgumentException("Zielgröße muss größer als 0 sein: $width x $height")
        }
    }

    companion object {
        /**
         * Erzeugt eine Instanz für die angegebene Datei. Die Datei wird erst bei
         * [open()] tatsächlich geöffnet.
         */
        fun forFile(pdfFile: File): PdfDocumentRenderer {
            return PdfDocumentRenderer(pdfFile)
        }
    }
}
