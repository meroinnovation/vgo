package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.VgoSeedData
import com.example.model.AdminRole
import com.example.model.Channel
import com.example.model.ChannelCategory
import com.example.model.CouponCode
import com.example.model.EpisodeItem
import com.example.model.EpgProgram
import com.example.model.HomepageSection
import com.example.model.MediaServer
import com.example.model.ResellerCustomer
import com.example.model.SubscriptionPackage
import com.example.model.VodItem
import com.example.ui.theme.VgoAmberWarn
import com.example.ui.theme.VgoAzureAccent
import com.example.ui.theme.VgoCoralPrimary
import com.example.ui.theme.VgoCrimsonError
import com.example.ui.theme.VgoEmeraldLive
import com.example.ui.theme.VgoSurface
import com.example.ui.theme.VgoTextSecondary
import com.example.viewmodel.VgoDashboardData
import java.util.Locale

@Composable
fun AdminVodAndSeriesPanel(
  data: VgoDashboardData,
  onSaveVod: (VodItem) -> Unit,
  onDeleteVod: (VodItem) -> Unit,
  onSaveEpisode: (EpisodeItem) -> Unit,
) {
  var editingVod by remember { mutableStateOf<VodItem?>(null) }
  var addEpisodeForSeries by remember { mutableStateOf<VodItem?>(null) }
  var filterType by remember { mutableStateOf("ALL") }

  val filtered = remember(data.vodItems, filterType) {
    data.vodItems.filter { filterType == "ALL" || it.type == filterType }
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text("VOD Movies & TV Series (${data.vodItems.size})", style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text("Manage movies, posters, trailers, subtitles, seasons & episode streams.", style = MaterialTheme.typography.bodyMedium, color = VgoTextSecondary)
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = {
            editingVod = VodItem(
              type = "MOVIE",
              streamUrl = VgoSeedData.MP4_SINTEL,
              trailerUrl = VgoSeedData.HLS_MUX_BBB,
              collectionName = "VGO Cinema",
              featured = true,
            )
          },
          colors = ButtonDefaults.buttonColors(containerColor = VgoCoralPrimary),
          modifier = Modifier.testTag("admin_add_movie_button"),
        ) {
          Icon(Icons.Default.Add, contentDescription = null)
          Spacer(modifier = Modifier.width(4.dp))
          Text("Add Movie")
        }
        OutlinedButton(
          onClick = {
            editingVod = VodItem(
              type = "SERIES",
              streamUrl = VgoSeedData.HLS_APPLE_BIPBOP,
              collectionName = "VGO Originals",
              seasonCount = 1,
            )
          },
        ) {
          Text("+ Series")
        }
      }
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      items(listOf("ALL", "MOVIE", "SERIES")) { t ->
        FilterChip(selected = filterType == t, onClick = { filterType = t }, label = { Text(t) })
      }
    }

    filtered.forEach { vod ->
      val epCount = data.episodes.count { it.seriesId == vod.id }
      Surface(
        color = VgoSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(0xFF213654)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("${vod.title} [${vod.type}]", style = MaterialTheme.typography.titleMedium, color = Color.White)
              Text(
                "${vod.genre} • ${vod.releaseYear} • ${vod.durationMinutes}m • ${vod.collectionName}" +
                  if (vod.type == "SERIES") " • $epCount episodes" else "",
                style = MaterialTheme.typography.labelSmall,
                color = VgoTextSecondary,
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (vod.type == "SERIES") {
                TextButton(onClick = { addEpisodeForSeries = vod }) { Text("+ Episode") }
              }
              IconButton(onClick = { editingVod = vod }) {
                Icon(Icons.Default.Edit, contentDescription = "Edit VOD", tint = Color.White)
              }
              IconButton(onClick = { onDeleteVod(vod) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete VOD", tint = VgoCrimsonError)
              }
            }
          }
          Text("Stream: ${vod.streamUrl}", style = MaterialTheme.typography.labelSmall, color = VgoTextSecondary, maxLines = 1)
        }
      }
    }
  }

  editingVod?.let { draft ->
    VodEditorDialog(
      initial = draft,
      onDismiss = { editingVod = null },
      onSave = { updated ->
        onSaveVod(updated)
        editingVod = null
      },
    )
  }

  addEpisodeForSeries?.let { series ->
    EpisodeEditorDialog(
      series = series,
      nextEpisodeNumber = data.episodes.count { it.seriesId == series.id } + 1,
      onDismiss = { addEpisodeForSeries = null },
      onSave = { ep ->
        onSaveEpisode(ep)
        addEpisodeForSeries = null
      },
    )
  }
}

@Composable
private fun VodEditorDialog(
  initial: VodItem,
  onDismiss: () -> Unit,
  onSave: (VodItem) -> Unit,
) {
  var title by remember { mutableStateOf(initial.title) }
  var type by remember { mutableStateOf(initial.type) }
  var genre by remember { mutableStateOf(initial.genre) }
  var collectionName by remember { mutableStateOf(initial.collectionName) }
  var yearStr by remember { mutableStateOf(initial.releaseYear.toString()) }
  var durationStr by remember { mutableStateOf(initial.durationMinutes.toString()) }
  var posterUrl by remember { mutableStateOf(initial.posterUrl) }
  var backdropUrl by remember { mutableStateOf(initial.backdropUrl) }
  var streamUrl by remember { mutableStateOf(initial.streamUrl) }
  var trailerUrl by remember { mutableStateOf(initial.trailerUrl) }
  var subtitleUrl by remember { mutableStateOf(initial.subtitleUrl) }
  var audioLang by remember { mutableStateOf(initial.audioLanguages.joinToString(", ")) }
  var description by remember { mutableStateOf(initial.description) }
  var featured by remember { mutableStateOf(initial.featured) }
  var trending by remember { mutableStateOf(initial.trending) }
  var topTenRankStr by remember { mutableStateOf(initial.topTenRank.toString()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial.id.isBlank()) "Add VOD Content" else "Edit ${initial.title}", color = Color.White) },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("MOVIE", "SERIES").forEach { t ->
            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { Text("Genre") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = collectionName, onValueChange = { collectionName = it }, label = { Text("Collection") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = yearStr, onValueChange = { yearStr = it }, label = { Text("Year") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = durationStr, onValueChange = { durationStr = it }, label = { Text("Min") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = topTenRankStr, onValueChange = { topTenRankStr = it }, label = { Text("Top10 #") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = streamUrl, onValueChange = { streamUrl = it }, label = { Text("Video Stream URL (HLS/MP4) *") }, singleLine = true)
        OutlinedTextField(value = trailerUrl, onValueChange = { trailerUrl = it }, label = { Text("Trailer URL") }, singleLine = true)
        OutlinedTextField(value = subtitleUrl, onValueChange = { subtitleUrl = it }, label = { Text("Subtitle VTT/SRT URL") }, singleLine = true)
        OutlinedTextField(value = posterUrl, onValueChange = { posterUrl = it }, label = { Text("Poster Image URL") }, singleLine = true)
        OutlinedTextField(value = backdropUrl, onValueChange = { backdropUrl = it }, label = { Text("Backdrop Banner URL") }, singleLine = true)
        OutlinedTextField(value = audioLang, onValueChange = { audioLang = it }, label = { Text("Audio Languages") }, singleLine = true)
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, maxLines = 3)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Featured Spotlight", color = Color.White)
          Switch(checked = featured, onCheckedChange = { featured = it })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Trending Row", color = Color.White)
          Switch(checked = trending, onCheckedChange = { trending = it })
        }
      }
    },
    confirmButton = {
      Button(onClick = {
        if (title.isNotBlank() && streamUrl.isNotBlank()) {
          onSave(
            initial.copy(
              title = title.trim(),
              type = type,
              genre = genre.trim().ifBlank { "Drama" },
              collectionName = collectionName.trim().ifBlank { "VGO Cinema" },
              releaseYear = yearStr.toIntOrNull() ?: 2025,
              durationMinutes = durationStr.toIntOrNull() ?: 110,
              topTenRank = topTenRankStr.toIntOrNull() ?: 0,
              streamUrl = streamUrl.trim(),
              trailerUrl = trailerUrl.trim(),
              subtitleUrl = subtitleUrl.trim(),
              posterUrl = posterUrl.trim(),
              backdropUrl = backdropUrl.trim(),
              audioLanguages = audioLang.split(",").map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf("English") },
              description = description.trim(),
              featured = featured,
              trending = trending,
            )
          )
        }
      }) { Text("Save VOD") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun EpisodeEditorDialog(
  series: VodItem,
  nextEpisodeNumber: Int,
  onDismiss: () -> Unit,
  onSave: (EpisodeItem) -> Unit,
) {
  var seasonStr by remember { mutableStateOf("1") }
  var epNumStr by remember { mutableStateOf(nextEpisodeNumber.toString()) }
  var title by remember { mutableStateOf("Episode $nextEpisodeNumber") }
  var streamUrl by remember { mutableStateOf(VgoSeedData.HLS_APPLE_BIPBOP) }
  var thumbUrl by remember { mutableStateOf(series.posterUrl) }
  var desc by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Add Episode to ${series.title}", color = Color.White) },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = seasonStr, onValueChange = { seasonStr = it }, label = { Text("Season #") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = epNumStr, onValueChange = { epNumStr = it }, label = { Text("Episode #") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Episode Title") }, singleLine = true)
        OutlinedTextField(value = streamUrl, onValueChange = { streamUrl = it }, label = { Text("Episode Stream URL") }, singleLine = true)
        OutlinedTextField(value = thumbUrl, onValueChange = { thumbUrl = it }, label = { Text("Episode Thumbnail URL") }, singleLine = true)
        OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, maxLines = 2)
      }
    },
    confirmButton = {
      Button(onClick = {
        if (title.isNotBlank() && streamUrl.isNotBlank()) {
          onSave(
            EpisodeItem(
              seriesId = series.id,
              seasonNumber = seasonStr.toIntOrNull() ?: 1,
              episodeNumber = epNumStr.toIntOrNull() ?: nextEpisodeNumber,
              title = title.trim(),
              streamUrl = streamUrl.trim(),
              thumbnailUrl = thumbUrl.trim(),
              description = desc.trim(),
            )
          )
        }
      }) { Text("Save Episode") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
fun AdminCategoriesAndEpgPanel(
  data: VgoDashboardData,
  onSaveCategory: (ChannelCategory) -> Unit,
  onDeleteCategory: (String) -> Unit,
  onSaveEpgProgram: (EpgProgram) -> Unit,
) {
  var catName by remember { mutableStateOf("") }
  var catOrder by remember { mutableStateOf((data.categories.size + 1).toString()) }
  var epgChannelId by remember { mutableStateOf(data.channels.firstOrNull()?.epgId ?: "epg_505") }
  var epgTitle by remember { mutableStateOf("") }
  var epgDesc by remember { mutableStateOf("") }

  Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    Surface(color = VgoSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Channel Categories (${data.categories.size})", style = MaterialTheme.typography.titleLarge, color = Color.White)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(value = catName, onValueChange = { catName = it }, label = { Text("Category Name") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = catOrder, onValueChange = { catOrder = it }, label = { Text("Order") }, singleLine = true, modifier = Modifier.width(84.dp))
          Button(onClick = {
            if (catName.isNotBlank()) {
              onSaveCategory(ChannelCategory(name = catName.trim(), sortOrder = catOrder.toIntOrNull() ?: 1))
              catName = ""
            }
          }) { Text("Add") }
        }
        data.categories.forEach { c ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(Color(0xFF0A1424), RoundedCornerShape(10.dp))
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("#${c.sortOrder} ${c.name} [${c.type}]", color = Color.White, style = MaterialTheme.typography.bodyLarge)
            IconButton(onClick = { onDeleteCategory(c.id) }) {
              Icon(Icons.Default.Delete, contentDescription = "Delete Category", tint = VgoCrimsonError)
            }
          }
        }
      }
    }

    Surface(color = VgoSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("EPG Manager — Add Program Slot", style = MaterialTheme.typography.titleLarge, color = Color.White)
        OutlinedTextField(value = epgChannelId, onValueChange = { epgChannelId = it }, label = { Text("Channel EPG ID (e.g. epg_505)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = epgTitle, onValueChange = { epgTitle = it }, label = { Text("Program Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = epgDesc, onValueChange = { epgDesc = it }, label = { Text("Program Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(
          onClick = {
            if (epgTitle.isNotBlank()) {
              val now = System.currentTimeMillis()
              val matchedCh = data.channels.firstOrNull { it.epgId == epgChannelId }
              onSaveEpgProgram(
                EpgProgram(
                  channelEpgId = epgChannelId.trim(),
                  channelName = matchedCh?.name ?: epgChannelId,
                  title = epgTitle.trim(),
                  description = epgDesc.trim().ifBlank { "Scheduled broadcast" },
                  category = matchedCh?.categoryName ?: "Live",
                  startTimeMs = now,
                  endTimeMs = now + 7_200_000L,
                  catchUpAvailable = true,
                )
              )
              epgTitle = ""
              epgDesc = ""
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = VgoAzureAccent),
        ) {
          Text("Publish Live EPG Slot")
        }
      }
    }
  }
}

@Composable
fun AdminHomepageAndWhiteLabelPanel(
  data: VgoDashboardData,
  onSaveSection: (HomepageSection) -> Unit,
  onSaveWhiteLabel: (appName: String, accentHex: String, maintenance: Boolean) -> Unit,
) {
  var brandName by remember(data.account?.whiteLabelAppName) { mutableStateOf(data.account?.whiteLabelAppName ?: "VGO") }
  var accentHex by remember(data.account?.whiteLabelAccentHex) { mutableStateOf(data.account?.whiteLabelAccentHex ?: "#F25430") }
  var maintenance by remember(data.account?.maintenanceMode) { mutableStateOf(data.account?.maintenanceMode ?: false) }

  Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    Surface(color = VgoSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("White-Label & App Settings", style = MaterialTheme.typography.titleLarge, color = Color.White)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = brandName, onValueChange = { brandName = it }, label = { Text("Brand Title") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = accentHex, onValueChange = { accentHex = it }, label = { Text("Accent Hex") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Global Maintenance Mode", color = Color.White)
          Switch(checked = maintenance, onCheckedChange = { maintenance = it })
        }
        Button(onClick = { onSaveWhiteLabel(brandName.trim().ifBlank { "VGO" }, accentHex.trim(), maintenance) }) {
          Text("Apply White-Label Settings")
        }
      }
    }

    Surface(color = VgoSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Dynamic TV Homepage Sections", style = MaterialTheme.typography.titleLarge, color = Color.White)
        data.homepageSections.forEach { sec ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(Color(0xFF0A1424), RoundedCornerShape(10.dp))
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("#${sec.sortOrder} ${sec.title}", style = MaterialTheme.typography.titleMedium, color = Color.White)
              Text("${sec.sectionType} • ${sec.campaignSchedule}", style = MaterialTheme.typography.labelSmall, color = VgoTextSecondary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(onClick = { onSaveSection(sec.copy(sortOrder = (sec.sortOrder - 1).coerceAtLeast(1))) }) {
                Text("↑", color = Color.White, fontWeight = FontWeight.Bold)
              }
              IconButton(onClick = { onSaveSection(sec.copy(sortOrder = sec.sortOrder + 1)) }) {
                Text("↓", color = Color.White, fontWeight = FontWeight.Bold)
              }
              Switch(checked = sec.enabled, onCheckedChange = { onSaveSection(sec.copy(enabled = it)) })
            }
          }
        }
      }
    }
  }
}

@Composable
fun AdminServersAndHealthPanel(
  data: VgoDashboardData,
  onSaveServer: (MediaServer) -> Unit,
  onProbeChannel: (Channel) -> Unit,
) {
  var srvName by remember { mutableStateOf("") }
  var srvUrl by remember { mutableStateOf("https://edge2.vgo-cdn.example") }
  var srvRegion by remember { mutableStateOf("Singapore") }

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Surface(color = VgoSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Multi-Server Origin & CDN Nodes", style = MaterialTheme.typography.titleLarge, color = Color.White)
          OutlinedButton(onClick = { data.channels.take(5).forEach { onProbeChannel(it) } }) {
            Icon(Icons.Default.NetworkCheck, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Probe Top 5 Streams")
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = srvName, onValueChange = { srvName = it }, label = { Text("Server Name") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = srvRegion, onValueChange = { srvRegion = it }, label = { Text("Region") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(value = srvUrl, onValueChange = { srvUrl = it }, label = { Text("Base Origin URL") }, singleLine = true, modifier = Modifier.weight(1f))
          Button(onClick = {
            if (srvName.isNotBlank() && srvUrl.isNotBlank()) {
              onSaveServer(
                MediaServer(
                  name = srvName.trim(),
                  baseUrl = srvUrl.trim(),
                  region = srvRegion.trim(),
                  priority = data.servers.size + 1,
                )
              )
              srvName = ""
            }
          }) { Text("Add Node") }
        }

        data.servers.forEach { s ->
          Surface(color = Color(0xFF0A1424), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.padding(12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("${s.name} (${s.region}) • P${s.priority}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(
                  "${s.status} • Latency ${s.latencyMs}ms • Uptime ${s.uptimePercent}% • Streams ${s.activeStreams}/${s.maxStreams}",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (s.maintenance) VgoAmberWarn else VgoEmeraldLive,
                )
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Maint", style = MaterialTheme.typography.labelSmall, color = VgoTextSecondary)
                Spacer(modifier = Modifier.width(6.dp))
                Switch(
                  checked = s.maintenance,
                  onCheckedChange = {
                    onSaveServer(s.copy(maintenance = it, status = if (it) "MAINTENANCE" else "ONLINE"))
                  },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun AdminBillingAndResellerPanel(
  data: VgoDashboardData,
  onSavePackage: (SubscriptionPackage) -> Unit,
  onSaveCoupon: (CouponCode) -> Unit,
  onSaveResellerCustomer: (ResellerCustomer) -> Unit,
) {
  var pkgName by remember { mutableStateOf("") }
  var pkgPrice by remember { mutableStateOf("14.99") }
  var pkgDays by remember { mutableStateOf("30") }

  var couponCode by remember { mutableStateOf("") }
  var couponDiscount by remember { mutableStateOf("25") }

  var custName by remember { mutableStateOf("") }
  var custEmail by remember { mutableStateOf("") }
  var custPhone by remember { mutableStateOf("") }

  Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    // Packages
    Surface(color = VgoSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Subscription Packages (${data.packages.size})", style = MaterialTheme.typography.titleLarge, color = Color.White)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(value = pkgName, onValueChange = { pkgName = it }, label = { Text("Package Name") }, singleLine = true, modifier = Modifier.weight(1.4f))
          OutlinedTextField(value = pkgPrice, onValueChange = { pkgPrice = it }, label = { Text("USD") }, singleLine = true, modifier = Modifier.weight(0.8f))
          OutlinedTextField(value = pkgDays, onValueChange = { pkgDays = it }, label = { Text("Days") }, singleLine = true, modifier = Modifier.weight(0.7f))
          Button(onClick = {
            if (pkgName.isNotBlank()) {
              onSavePackage(
                SubscriptionPackage(
                  name = pkgName.trim(),
                  priceUsd = pkgPrice.toDoubleOrNull() ?: 9.99,
                  durationDays = pkgDays.toIntOrNull() ?: 30,
                  planCode = pkgName.trim().uppercase().replace(" ", "_"),
                  description = "Custom OTT package",
                )
              )
              pkgName = ""
            }
          }) { Text("Save") }
        }
      }
    }

    // Coupons
    Surface(color = VgoSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Promo Coupons (${data.coupons.size})", style = MaterialTheme.typography.titleLarge, color = Color.White)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(value = couponCode, onValueChange = { couponCode = it.uppercase() }, label = { Text("Coupon Code") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = couponDiscount, onValueChange = { couponDiscount = it }, label = { Text("% Off") }, singleLine = true, modifier = Modifier.width(100.dp))
          Button(onClick = {
            if (couponCode.isNotBlank()) {
              onSaveCoupon(
                CouponCode(
                  code = couponCode.trim().uppercase(),
                  discountType = "PERCENT",
                  discountValue = couponDiscount.toDoubleOrNull() ?: 15.0,
                  campaignName = "Admin Promo",
                )
              )
              couponCode = ""
            }
          }) { Text("Create") }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(data.coupons, key = { it.id }) { c ->
            Surface(color = Color(0xFF0A1424), shape = RoundedCornerShape(10.dp)) {
              Text(
                text = "${c.code}: ${c.discountValue.toInt()}% (${c.usedCount}/${c.maxUses})",
                color = VgoEmeraldLive,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              )
            }
          }
        }
      }
    }

    // Reseller CRM
    Surface(color = VgoSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val totalCommission = data.resellerCustomers.sumOf { it.commissionUsd }
        Text(
          "Reseller CRM & Commission ($${String.format(Locale.US, "%.2f", totalCommission)})",
          style = MaterialTheme.typography.titleLarge,
          color = Color.White,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = custName, onValueChange = { custName = it }, label = { Text("Customer Name") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = custEmail, onValueChange = { custEmail = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(value = custPhone, onValueChange = { custPhone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.weight(1f))
          Button(
            onClick = {
              if (custName.isNotBlank() && custEmail.isNotBlank()) {
                onSaveResellerCustomer(
                  ResellerCustomer(
                    fullName = custName.trim(),
                    email = custEmail.trim(),
                    phone = custPhone.trim(),
                    packageName = data.packages.firstOrNull()?.name ?: "Premium Monthly",
                    saleAmountUsd = 9.99,
                    commissionUsd = 2.50,
                    expiresAtMs = System.currentTimeMillis() + 30L * 86_400_000L,
                  )
                )
                custName = ""; custEmail = ""; custPhone = ""
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = VgoCoralPrimary),
          ) { Text("Create Subscriber") }
        }

        data.resellerCustomers.forEach { rc ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(Color(0xFF0A1424), RoundedCornerShape(10.dp))
              .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("${rc.fullName} (${rc.email})", color = Color.White, style = MaterialTheme.typography.titleMedium)
              Text("${rc.packageName} • ${rc.status} • Comm $${String.format(Locale.US, "%.2f", rc.commissionUsd)}", color = VgoTextSecondary, style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(onClick = {
              val nextStatus = if (rc.status == "ACTIVE") "BLOCKED" else "ACTIVE"
              onSaveResellerCustomer(rc.copy(status = nextStatus))
            }) {
              Text(if (rc.status == "ACTIVE") "Block" else "Unblock")
            }
          }
        }
      }
    }

    // RBAC Matrix
    Surface(color = VgoSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Enterprise RBAC Roles Matrix", style = MaterialTheme.typography.titleLarge, color = Color.White)
        AdminRole.entries.forEach { r ->
          Text(
            text = "${r.label}: ${r.permissions.joinToString(", ")}",
            style = MaterialTheme.typography.bodyMedium,
            color = VgoTextSecondary,
          )
        }
      }
    }
  }
}

@Composable
fun AdminCommsAndBackendPanel(
  data: VgoDashboardData,
  onBroadcastNotification: (String, String, String, String) -> Unit,
  onReplyTicket: (String, String, String) -> Unit,
  onSaveBackendUrl: (String) -> Unit,
  onSyncBackend: (String) -> Unit,
) {
  var notifTitle by remember { mutableStateOf("") }
  var notifBody by remember { mutableStateOf("") }
  var targetGroup by remember { mutableStateOf("ALL") }
  var backendUrl by remember(data.account?.backendApiUrl) {
    mutableStateOf(data.account?.backendApiUrl?.ifBlank { "http://10.0.2.2:3001/" } ?: "http://10.0.2.2:3001/")
  }
  var replyDrafts by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

  Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    Surface(color = VgoSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.CloudSync, contentDescription = null, tint = VgoAzureAccent)
          Text("NestJS + PostgreSQL Backend Bridge", style = MaterialTheme.typography.titleLarge, color = Color.White)
        }
        Text(
          "Connect this Android TV app directly to your deployed NestJS + PostgreSQL + Redis backend to pull live channels & VOD.",
          style = MaterialTheme.typography.bodyMedium,
          color = VgoTextSecondary,
        )
        OutlinedTextField(value = backendUrl, onValueChange = { backendUrl = it }, label = { Text("Backend API Base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedButton(onClick = { onSaveBackendUrl(backendUrl.trim()) }) { Text("Save Endpoint") }
          Button(onClick = { onSyncBackend(backendUrl.trim()) }) { Text("Sync Backend Catalog") }
        }
      }
    }

    Surface(color = VgoSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = VgoCoralPrimary)
          Text("Push Notification Center", style = MaterialTheme.typography.titleLarge, color = Color.White)
        }
        OutlinedTextField(value = notifTitle, onValueChange = { notifTitle = it }, label = { Text("Announcement Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = notifBody, onValueChange = { notifBody = it }, label = { Text("Message Body") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(listOf("ALL", "PREMIUM", "EXPIRING_SOON", "RESELLERS")) { grp ->
            FilterChip(selected = targetGroup == grp, onClick = { targetGroup = grp }, label = { Text(grp) })
          }
        }
        Button(
          onClick = {
            if (notifTitle.isNotBlank() && notifBody.isNotBlank()) {
              onBroadcastNotification(notifTitle.trim(), notifBody.trim(), "BROADCAST", targetGroup)
              notifTitle = ""; notifBody = ""
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = VgoCoralPrimary),
        ) {
          Icon(Icons.Default.Send, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text("Send Broadcast")
        }
      }
    }

    Surface(color = VgoSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Support Tickets Desk (${data.tickets.size})", style = MaterialTheme.typography.titleLarge, color = Color.White)
        data.tickets.forEach { t ->
          val draft = replyDrafts[t.id] ?: t.adminReply
          Surface(color = Color(0xFF0A1424), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("${t.subject} [${t.status}] • ${t.priority}", style = MaterialTheme.typography.titleMedium, color = Color.White)
              Text(t.message, style = MaterialTheme.typography.bodyMedium, color = VgoTextSecondary)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                  value = draft,
                  onValueChange = { replyDrafts = replyDrafts + (t.id to it) },
                  label = { Text("Reply") },
                  singleLine = true,
                  modifier = Modifier.weight(1f),
                )
                Button(onClick = { onReplyTicket(t.id, "RESOLVED", draft) }) {
                  Text("Resolve")
                }
              }
            }
          }
        }
      }
    }
  }
}
