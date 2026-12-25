package de.entencenter.core.data.livetv.parser

import android.util.Xml
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.Program
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import java.io.IOException
import java.io.InputStream
import java.util.Locale
import java.util.TimeZone

data class XmltvFeed(
    val channels: List<Channel>,
    val programs: List<Program>
)

object XmltvParser {

    private const val TAG_TV = "tv"
    private const val TAG_CHANNEL = "channel"
    private const val TAG_PROGRAMME = "programme"
    private const val TAG_DISPLAY_NAME = "display-name"
    private const val TAG_ICON = "icon"
    private const val TAG_TITLE = "title"
    private const val TAG_DESC = "desc"
    private const val TAG_CATEGORY = "category"
    private const val TAG_LANGUAGE = "language"

    @Throws(XmlPullParserException::class, IOException::class)
    fun parse(inputStream: InputStream): XmltvFeed {
        val parser: XmlPullParser = Xml.newPullParser()
        parser.setInput(inputStream, null)

        val channels = mutableListOf<Channel>()
        val programs = mutableListOf<Program>()

        var channelId: String? = null
        var channelName: String? = null
        var channelIcon: String? = null

        var programmeChannel: String? = null
        var programmeStart: Long = 0
        var programmeStop: Long = 0
        var programmeTitle: String? = null
        var programmeDesc: String? = null
        var programmeCategory: String? = null
        var programmeIcon: String? = null
        var programmeLanguage: String? = null

        var textBuilder: StringBuilder? = null

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    textBuilder = StringBuilder()
                    when (parser.name) {
                        TAG_CHANNEL -> channelId = parser.getAttributeValue(null, "id")
                        TAG_PROGRAMME -> {
                            programmeChannel = parser.getAttributeValue(null, "channel")
                            programmeStart = parseXmltvTime(parser.getAttributeValue(null, "start")) ?: 0
                            programmeStop = parseXmltvTime(parser.getAttributeValue(null, "stop")) ?: 0
                        }
                        TAG_ICON -> {
                            val src = parser.getAttributeValue(null, "src")
                            if (programmeChannel != null) {
                                programmeIcon = src
                            } else if (channelId != null) {
                                channelIcon = src
                            }
                        }
                    }
                }
                XmlPullParser.TEXT -> textBuilder?.append(parser.text)
                XmlPullParser.END_TAG -> {
                    val tag = parser.name
                    val text = textBuilder?.toString().trimOrEmpty()
                    textBuilder = null

                    when (tag) {
                        TAG_DISPLAY_NAME -> if (channelId != null) channelName = text
                        TAG_TITLE -> if (programmeChannel != null) programmeTitle = text
                        TAG_DESC -> if (programmeChannel != null) programmeDesc = text
                        TAG_CATEGORY -> if (programmeChannel != null) programmeCategory = text
                        TAG_LANGUAGE -> if (programmeChannel != null) programmeLanguage = text

                        TAG_CHANNEL -> {
                            channelId?.let { id ->
                                channels.add(
                                    Channel(
                                        id = id,
                                        name = channelName?.takeIf { it.isNotEmpty() } ?: id,
                                        logoUrl = channelIcon
                                    )
                                )
                            }
                            channelId = null
                            channelName = null
                            channelIcon = null
                        }
                        TAG_PROGRAMME -> {
                            programmeChannel?.let { ch ->
                                programs.add(
                                    Program(
                                        channelId = ch,
                                        startTime = programmeStart,
                                        endTime = programmeStop,
                                        title = programmeTitle?.takeIf { it.isNotEmpty() } ?: "Ohne Titel",
                                        description = programmeDesc.takeIf { it.isNotEmpty() },
                                        category = programmeCategory.takeIf { it.isNotEmpty() },
                                        iconUrl = programmeIcon,
                                        language = programmeLanguage.takeIf { it.isNotEmpty() }
                                    )
                                )
                            }
                            programmeChannel = null
                            programmeStart = 0
                            programmeStop = 0
                            programmeTitle = null
                            programmeDesc = null
                            programmeCategory = null
                            programmeIcon = null
                            programmeLanguage = null
                        }
                    }
                }
            }
            eventType = parser.next()
        }

        return XmltvFeed(channels.toList(), programs.toList())
    }

    fun parseString(xml: String): XmltvFeed = parse(xml.byteInputStream())

    private fun parseXmltvTime(value: String?): Long? {
        if (value.isNullOrBlank()) return null
        val s = value.trim()
        val formats = listOf(
            "yyyyMMddHHmmss Z",
            "yyyyMMddHHmmss",
            "yyyy-MM-dd'T'HH:mm:ssZ",
            "yyyy-MM-dd HH:mm:ss"
        )
        for (fmt in formats) {
            try {
                val df = java.text.SimpleDateFormat(fmt, Locale.ROOT)
                df.timeZone = TimeZone.getTimeZone("UTC")
                val result = df.parse(s)?.time
                if (result != null) return result
            } catch (_: Exception) {
                // try next format
            }
        }
        return null
    }
}
