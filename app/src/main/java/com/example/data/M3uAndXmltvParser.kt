package com.example.data

import com.example.model.Channel
import com.example.model.EpgProgram
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

data class ParsedM3uEntry(
  val name: String,
  val streamUrl: String,
  val logoUrl: String,
  val groupTitle: String,
  val epgId: String,
  val channelNumber: Int,
  val catchUpHours: Int,
  val quality: String,
  val isDuplicate: Boolean = false,
)

object M3uAndXmltvParser {

  private val attrRegex = Regex("""([a-zA-Z0-9\-]+)="([^"]*)"""")

  fun parseM3u(rawText: String, existingUrls: Set<String> = emptySet(), startNumber: Int = 100): List<ParsedM3uEntry> {
    val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
    val results = mutableListOf<ParsedM3uEntry>()
    val seenUrls = existingUrls.map { it.lowercase() }.toMutableSet()
    var pendingMeta: Map<String, String>? = null
    var pendingName = ""
    var nextChannelNumber = startNumber

    for (line in lines) {
      if (line.startsWith("#EXTINF", ignoreCase = true)) {
        val attrs = mutableMapOf<String, String>()
        attrRegex.findAll(line).forEach { match ->
          attrs[match.groupValues[1].lowercase()] = match.groupValues[2]
        }
        val commaIndex = line.lastIndexOf(',')
        pendingName = if (commaIndex >= 0 && commaIndex < line.length - 1) {
          line.substring(commaIndex + 1).trim()
        } else {
          attrs["tvg-name"].orEmpty().ifBlank { "Channel $nextChannelNumber" }
        }
        pendingMeta = attrs
      } else if (!line.startsWith("#")) {
        if (line.startsWith("http://", ignoreCase = true) || line.startsWith("https://", ignoreCase = true)) {
          val meta = pendingMeta.orEmpty()
          val chNo = meta["tvg-chno"]?.toIntOrNull() ?: nextChannelNumber++
          val title = pendingName.ifBlank { "Stream $chNo" }
          val quality = when {
            title.contains("4K", ignoreCase = true) || title.contains("UHD", ignoreCase = true) -> "4K"
            title.contains("FHD", ignoreCase = true) || title.contains("1080", ignoreCase = true) -> "FHD"
            title.contains("HD", ignoreCase = true) -> "HD"
            else -> "SD"
          }
          val isDup = !seenUrls.add(line.lowercase())
          results += ParsedM3uEntry(
            name = title,
            streamUrl = line,
            logoUrl = meta["tvg-logo"].orEmpty(),
            groupTitle = meta["group-title"].orEmpty().ifBlank { "Imported Channels" },
            epgId = meta["tvg-id"].orEmpty().ifBlank { "epg_$chNo" },
            channelNumber = chNo,
            catchUpHours = (meta["catchup-days"]?.toIntOrNull() ?: 0) * 24,
            quality = quality,
            isDuplicate = isDup,
          )
        }
        pendingMeta = null
        pendingName = ""
      }
    }
    return results
  }

  fun exportChannelsToM3u(channels: List<Channel>): String = buildString {
    appendLine("#EXTM3U")
    channels.sortedBy { it.sortOrder }.forEach { ch ->
      val url = ch.m3u8Url.ifBlank { ch.m3uUrl }
      if (url.isNotBlank()) {
        append("#EXTINF:-1 ")
        append("tvg-id=\"${ch.epgId}\" ")
        append("tvg-name=\"${ch.name}\" ")
        append("tvg-chno=\"${ch.channelNumber}\" ")
        append("tvg-logo=\"${ch.logoUrl}\" ")
        append("group-title=\"${ch.categoryName}\"")
        if (ch.catchUpEnabled && ch.catchUpHours > 0) {
          append(" catchup=\"default\" catchup-days=\"${(ch.catchUpHours / 24).coerceAtLeast(1)}\"")
        }
        appendLine(",${ch.name}")
        appendLine(url)
      }
    }
  }

  fun parseXmltv(xmlContent: String): List<EpgProgram> {
    val programs = mutableListOf<EpgProgram>()
    val doc = DocumentBuilderFactory.newInstance()
      .newDocumentBuilder()
      .parse(InputSource(StringReader(xmlContent)))
    val nodes = doc.getElementsByTagName("programme")
    for (i in 0 until nodes.length) {
      val el = nodes.item(i) as? Element ?: continue
      val channelId = el.getAttribute("channel").orEmpty()
      val start = parseXmltvTime(el.getAttribute("start"))
      val stop = parseXmltvTime(el.getAttribute("stop"))
      val title = el.getElementsByTagName("title").item(0)?.textContent?.trim().orEmpty()
      val desc = el.getElementsByTagName("desc").item(0)?.textContent?.trim().orEmpty()
      val cat = el.getElementsByTagName("category").item(0)?.textContent?.trim().orEmpty().ifBlank { "General" }
      if (channelId.isNotBlank() && title.isNotBlank()) {
        programs += EpgProgram(
          channelEpgId = channelId,
          channelName = channelId,
          title = title,
          description = desc,
          category = cat,
          startTimeMs = start,
          endTimeMs = stop.coerceAtLeast(start + 1800_000L),
          catchUpAvailable = true,
          sourceName = "XMLTV-Import",
        )
      }
    }
    return programs
  }

  private fun parseXmltvTime(raw: String?): Long {
    if (raw.isNullOrBlank()) return System.currentTimeMillis()
    val cleaned = raw.trim()
    val formats = listOf("yyyyMMddHHmmss Z", "yyyyMMddHHmmss", "yyyy-MM-dd'T'HH:mm:ss'Z'")
    for (fmt in formats) {
      try {
        val sdf = SimpleDateFormat(fmt, Locale.US)
        val date = sdf.parse(cleaned)
        if (date != null) return date.time
      } catch (_: Exception) {
      }
    }
    return System.currentTimeMillis()
  }
}
