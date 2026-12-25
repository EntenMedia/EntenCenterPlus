package de.entencenter.core.data.document

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Bitmap.Config
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.ZipFile

data class DocumentItem(
    val fileName: String?,
    val mimeType: String?,
    val uri: String?,
    val size: Long = 0,
    val lastModified: Long = 0
)

data class DocumentPage(
    val pageNumber: Int,
    val text: String,
    val bitmap: Bitmap?,
    val width: Int,
    val height: Int
)

class OfficeDocumentRenderer constructor(
    private val context: Context,
    private val documentLoader: DocumentLoader
) {

    private const val PREVIEW_WIDTH = 600
    private const val PREVIEW_HEIGHT = 800

    suspend fun renderDocument(documentItem: DocumentItem): List<DocumentPage> {
        return withContext(Dispatchers.Default) {
            val mime = documentItem.mimeType?.lowercase() ?: ""
            val name = documentItem.fileName?.lowercase() ?: ""
            val input = documentLoader.openDocument(documentItem).buffered()
            val tempFile = copyToTempFile(input)
            input.close()
            val pages = try {
                ZipFile(tempFile).use { zip ->
                    when {
                        mime.contains("wordprocessingml.document") || name.endsWith(".docx") ->
                            parseDocx(zip, mime)
                        mime.contains("spreadsheetml.sheet") || name.endsWith(".xlsx") ->
                            parseXlsx(zip, mime)
                        mime.contains("presentationml.presentation") || name.endsWith(".pptx") ->
                            parsePptx(zip, mime)
                        else -> emptyList()
                    }
                }
            } finally {
                tempFile.delete()
            }
            pages
        }
    }

    private suspend fun copyToTempFile(input: InputStream): File {
        return withContext(Dispatchers.IO) {
            val tempFile = File.createTempFile("entencenter_office_", null, context.cacheDir)
            FileOutputStream(tempFile).use { output ->
                input.use { inputStream ->
                    inputStream.copyTo(output)
                }
            }
            tempFile
        }
    }

    private fun parseDocx(zip: ZipFile, mimeType: String): List<DocumentPage> {
        val entry = zip.getEntry("word/document.xml") ?: return emptyList()
        return zip.getInputStream(entry).use { input ->
            val parser = Xml.newPullParser()
            parser.input = input
            val pages = mutableListOf<String>()
            val current = StringBuilder()
            var inText = false
            var pendingPageBreak = false
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        when (parser.name) {
                            "w:t" -> inText = true
                            "w:br" -> {
                                val type = parser.getAttributeValue(
                                    "http://schemas.openxmlformats.org/wordprocessingml/2006/main",
                                    "type"
                                )
                                if (type == "page") {
                                    pendingPageBreak = true
                                }
                            }
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (inText) {
                            current.append(parser.text)
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        when (parser.name) {
                            "w:t" -> inText = false
                            "w:p" -> {
                                if (pendingPageBreak || current.isNotEmpty()) {
                                    pages.add(current.toString())
                                    current.setLength(0)
                                    pendingPageBreak = false
                                }
                            }
                            "w:br" -> current.append("\n")
                        }
                    }
                }
                eventType = parser.next()
            }
            if (current.isNotEmpty()) {
                pages.add(current.toString())
            }
            buildPages(pages, mimeType)
        }
    }

    private fun parseXlsx(zip: ZipFile, mimeType: String): List<DocumentPage> {
        val sharedStrings = mutableListOf<String>()
        val sharedEntry = zip.getEntry("xl/sharedStrings.xml")
        if (sharedEntry != null) {
            zip.getInputStream(sharedEntry).use { stream ->
                parseSharedStrings(stream, sharedStrings)
            }
        }

        val sheets = mutableListOf<String>()
        val entries = zip.entries
        while (entries.hasMoreElements()) {
            val entry = entries.nextElement()
            val name = entry.name
            if (name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml")) {
                zip.getInputStream(entry).use { stream ->
                    sheets.add(parseSheet(stream, sharedStrings))
                }
            }
        }
        return buildPages(sheets, mimeType)
    }

    private fun parseSharedStrings(stream: InputStream, target: MutableList<String>) {
        val parser = Xml.newPullParser()
        parser.input = stream
        var inT = false
        val current = StringBuilder()
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    if (parser.name == "t") inT = true
                }
                XmlPullParser.TEXT -> {
                    if (inT) current.append(parser.text)
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "t") {
                        target.add(current.toString())
                        current.setLength(0)
                        inT = false
                    }
                }
            }
            eventType = parser.next()
        }
    }

    private fun parseSheet(stream: InputStream, sharedStrings: List<String>): String {
        val parser = Xml.newPullParser()
        parser.input = stream
        val output = StringBuilder()
        var inV = false
        var cellType: String? = null
        val current = StringBuilder()
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "v" -> inV = true
                        "c" -> cellType = parser.getAttributeValue(null, "t")
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inV) current.append(parser.text)
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "v") {
                        inV = false
                        val raw = current.toString()
                        current.setLength(0)
                        val value = if (cellType == "s") {
                            val idx = raw.toIntOrNull() ?: -1
                            if (idx in sharedStrings.indices) sharedStrings[idx] else raw
                        } else {
                            raw
                        }
                        output.append(value)
                        output.append(" | ")
                        cellType = null
                    }
                }
            }
            eventType = parser.next()
        }
        return output.toString()
    }

    private fun parsePptx(zip: ZipFile, mimeType: String): List<DocumentPage> {
        val slides = mutableListOf<String>()
        val entries = zip.entries
        while (entries.hasMoreElements()) {
            val entry = entries.nextElement()
            val name = entry.name
            if (name.startsWith("ppt/slides/slide") && name.endsWith(".xml")) {
                zip.getInputStream(entry).use { stream ->
                    slides.add(parseSlide(stream))
                }
            }
        }
        return buildPages(slides, mimeType)
    }

    private fun parseSlide(stream: InputStream): String {
        val parser = Xml.newPullParser()
        parser.input = stream
        val output = StringBuilder()
        var inT = false
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    if (parser.name == "a:t") inT = true
                }
                XmlPullParser.TEXT -> {
                    if (inT) output.append(parser.text)
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "a:t") {
                        inT = false
                    }
                }
            }
            eventType = parser.next()
        }
        return output.toString()
    }

    private fun buildPages(contents: List<String>, mimeType: String): List<DocumentPage> {
        return contents.mapIndexed { index, content ->
            val bitmap = renderTextToBitmap(content)
            DocumentPage(
                pageNumber = index + 1,
                text = content,
                bitmap = bitmap,
                width = PREVIEW_WIDTH,
                height = PREVIEW_HEIGHT
            )
        }
    }

    private fun renderTextToBitmap(text: String): Bitmap {
        val bitmap = Bitmap.createBitmap(PREVIEW_WIDTH, PREVIEW_HEIGHT, Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 24f
        }
        val rect = Rect()
        if (text.isNotEmpty()) {
            paint.getTextBounds(text, 0, text.length, rect)
        }
        val x = (PREVIEW_WIDTH - rect.width()) / 2
        val y = (PREVIEW_HEIGHT + rect.height()) / 2
        canvas.drawText(text, x.toFloat(), y.toFloat(), paint)
        return bitmap
    }
}
