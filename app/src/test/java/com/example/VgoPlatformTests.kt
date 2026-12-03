package com.example

import com.example.data.M3uAndXmltvParser
import com.example.data.VgoSeedData
import com.example.model.Channel
import com.example.model.PlayerTarget
import com.example.ui.theme.VgoAzureAccent
import com.example.ui.theme.parseHexColorOrDefault
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VgoPlatformTests {

  @Test
  fun m3uParserExtractsMetadataAndDetectsDuplicates() {
    val raw = """
      #EXTM3U
      #EXTINF:-1 tvg-id="epg_sp1" tvg-chno="505" tvg-logo="https://example.com/sp1.png" group-title="Sports" catchup-days="3",VGO Sports 1
      https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8
      #EXTINF:-1 tvg-id="epg_sp2" tvg-chno="506" group-title="Sports",Duplicate Stream
      https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8
      #EXTINF:-1 tvg-id="epg_news" tvg-chno="107" group-title="News",VGO World News
      https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8
    """.trimIndent()

    val entries = M3uAndXmltvParser.parseM3u(raw, existingUrls = emptySet())
    val nonDup = entries.filter { !it.isDuplicate }
    val dups = entries.count { it.isDuplicate }

    assertEquals(2, nonDup.size)
    assertEquals(1, dups)
    assertEquals(505, nonDup[0].channelNumber)
    assertEquals("Sports", nonDup[0].groupTitle)
    assertEquals(72, nonDup[0].catchUpHours)
  }

  @Test
  fun m3uExportRoundTripPreservesIndividualChannelUrls() {
    val ch1 = Channel(id = "c1", name = "Alpha TV", channelNumber = 10, categoryName = "News", m3u8Url = "https://cdn1.example/a.m3u8", epgId = "alpha")
    val ch2 = Channel(id = "c2", name = "Beta TV", channelNumber = 11, categoryName = "Sports", m3u8Url = "https://cdn2.example/b.m3u8", epgId = "beta")
    val exported = M3uAndXmltvParser.exportChannelsToM3u(listOf(ch1, ch2))

    assertTrue(exported.startsWith("#EXTM3U"))
    val reparsed = M3uAndXmltvParser.parseM3u(exported).filter { !it.isDuplicate }
    assertEquals(2, reparsed.size)
    assertEquals("https://cdn1.example/a.m3u8", reparsed[0].streamUrl)
    assertEquals("https://cdn2.example/b.m3u8", reparsed[1].streamUrl)
  }

  @Test
  fun xmltvParserExtractsPrograms() {
    val xml = """
      <tv>
        <programme start="20261203190000 +0545" stop="20261203210000 +0545" channel="epg_505">
          <title>Champions Match</title>
          <desc>Live coverage</desc>
          <category>Sports</category>
        </programme>
      </tv>
    """.trimIndent()
    val programs = M3uAndXmltvParser.parseXmltv(xml)
    assertEquals(1, programs.size)
    assertEquals("epg_505", programs[0].channelEpgId)
    assertEquals("Champions Match", programs[0].title)
    assertTrue(programs[0].endTimeMs > programs[0].startTimeMs)
  }

  @Test
  fun seedCatalogHasValidIndependentChannelsAndPackages() {
    val channels = VgoSeedData.channels()
    assertTrue(channels.size >= 8)
    assertEquals(channels.size, channels.map { it.first }.distinct().size)
    assertTrue(channels.all { (_, ch) -> ch.m3u8Url.isNotBlank() && ch.name.isNotBlank() })

    val packages = VgoSeedData.packages().map { it.second }
    assertTrue(packages.any { it.planCode == "TRIAL" })
    assertTrue(packages.any { it.planCode == "MONTHLY" })
    assertTrue(packages.any { it.planCode == "YEARLY" })
    assertFalse(VgoSeedData.vodItems().isEmpty())
  }

  @Test
  fun playerTargetAndThemeParsingAreSafe() {
    val target = PlayerTarget(
      id = "ch_505",
      title = "505 Sports",
      subtitle = "Sports • 4K",
      primaryUrl = "https://primary.example/live.m3u8",
      backupUrls = listOf("https://backup1.example/live.m3u8"),
    )
    assertEquals(1, target.backupUrls.size)
    assertEquals(VgoAzureAccent, parseHexColorOrDefault("invalid_hex", VgoAzureAccent))
  }
}
