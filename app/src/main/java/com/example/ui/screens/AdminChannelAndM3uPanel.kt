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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.VgoSeedData
import com.example.model.Channel
import com.example.ui.theme.VgoAzureAccent
import com.example.ui.theme.VgoCoralPrimary
import com.example.ui.theme.VgoCrimsonError
import com.example.ui.theme.VgoEmeraldLive
import com.example.ui.theme.VgoSurface
import com.example.ui.theme.VgoTextSecondary
import com.example.viewmodel.VgoDashboardData

@Composable
fun AdminChannelManagementPanel(
  data: VgoDashboardData,
  onSaveChannel: (Channel, String?) -> Unit,
  onRestoreUrl: (Channel, String) -> Unit,
  onDeleteChannel: (Channel) -> Unit,
  onTestStream: (Channel) -> Unit,
  onBulkAction: (List<String>, Boolean?, String?, Boolean) -> Unit,
) {
  var editingChannel by remember { mutableStateOf<Channel?>(null) }
  var isCreatingNew by remember { mutableStateOf(false) }
  var search by remember { mutableStateOf("") }
  val selectedIds = remember { mutableStateListOf<String>() }

  val filtered = remember(data.channels, search) {
    data.channels.filter {
      search.isBlank() ||
        it.name.contains(search, ignoreCase = true) ||
        it.channelNumber.toString().contains(search) ||
        it.categoryName.contains(search, ignoreCase = true)
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text("Individual Channel Management (${data.channels.size})", style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text("Each channel stores an independent M3U, M3U8, backup URLs & URL history.", style = MaterialTheme.typography.bodyMedium, color = VgoTextSecondary)
      }
      Button(
        onClick = {
          editingChannel = Channel(
            channelNumber = (data.channels.maxOfOrNull { it.channelNumber } ?: 100) + 1,
            m3u8Url = VgoSeedData.HLS_MUX_BBB,
            quality = "HD",
            sortOrder = data.channels.size + 1,
          )
          isCreatingNew = true
        },
        colors = ButtonDefaults.buttonColors(containerColor = VgoCoralPrimary),
        modifier = Modifier.testTag("admin_add_channel_button"),
      ) {
        Icon(Icons.Default.Add, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Add Channel")
      }
    }

    OutlinedTextField(
      value = search,
      onValueChange = { search = it },
      label = { Text("Filter channels by name, number, or category") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    if (selectedIds.isNotEmpty()) {
      Surface(color = Color(0xFF102238), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.padding(10.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("${selectedIds.size} selected", color = Color.White, style = MaterialTheme.typography.labelLarge)
          OutlinedButton(onClick = { onBulkAction(selectedIds.toList(), true, null, false); selectedIds.clear() }) { Text("Enable") }
          OutlinedButton(onClick = { onBulkAction(selectedIds.toList(), false, null, false); selectedIds.clear() }) { Text("Disable") }
          OutlinedButton(onClick = { onBulkAction(selectedIds.toList(), null, "Sports Channel", false); selectedIds.clear() }) { Text("-> Sports") }
          OutlinedButton(onClick = { onBulkAction(selectedIds.toList(), null, null, true); selectedIds.clear() }) {
            Text("Delete", color = VgoCrimsonError)
          }
        }
      }
    }

    filtered.forEach { ch ->
      val checked = ch.id in selectedIds
      Surface(
        color = VgoSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (ch.enabled) Color(0xFF213654) else VgoCrimsonError.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Checkbox(
                checked = checked,
                onCheckedChange = { if (it) selectedIds.add(ch.id) else selectedIds.remove(ch.id) },
              )
              Column {
                Text(
                  text = "${ch.channelNumber} • ${ch.name} [${ch.quality}]",
                  style = MaterialTheme.typography.titleMedium,
                  color = Color.White,
                )
                Text(
                  text = "${ch.categoryName} • ${ch.healthStatus} (${ch.lastLatencyMs}ms) • ${if (ch.enabled) "Active" else "Disabled"}",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (ch.healthStatus == "ONLINE") VgoEmeraldLive else VgoTextSecondary,
                )
              }
            }
            Row {
              IconButton(onClick = { onTestStream(ch) }) {
                Icon(Icons.Default.NetworkCheck, contentDescription = "Test Stream", tint = VgoAzureAccent)
              }
              IconButton(
                onClick = {
                  editingChannel = ch
                  isCreatingNew = false
                },
                modifier = Modifier.testTag("edit_channel_${ch.channelNumber}"),
              ) {
                Icon(Icons.Default.Edit, contentDescription = "Edit Channel", tint = Color.White)
              }
              IconButton(onClick = { onDeleteChannel(ch) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete Channel", tint = VgoCrimsonError)
              }
            }
          }
          Text(
            text = "M3U8: ${ch.m3u8Url}",
            style = MaterialTheme.typography.labelSmall,
            color = VgoTextSecondary,
            maxLines = 1,
          )
          if (ch.previousUrls.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("History:", style = MaterialTheme.typography.labelSmall, color = VgoTextSecondary)
              TextButton(onClick = { onRestoreUrl(ch, ch.previousUrls.first()) }) {
                Icon(Icons.Default.Restore, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Restore Previous URL")
              }
            }
          }
        }
      }
    }
  }

  editingChannel?.let { draft ->
    ChannelEditorDialog(
      initial = draft,
      isNew = isCreatingNew,
      categories = data.categories.map { it.name }.ifEmpty { listOf("Sports Channel", "Nepali Channel", "News Channel") },
      onDismiss = { editingChannel = null },
      onSave = { updated ->
        onSaveChannel(updated, if (isCreatingNew) null else draft.m3u8Url)
        editingChannel = null
      },
    )
  }
}

@Composable
private fun ChannelEditorDialog(
  initial: Channel,
  isNew: Boolean,
  categories: List<String>,
  onDismiss: () -> Unit,
  onSave: (Channel) -> Unit,
) {
  var name by remember { mutableStateOf(initial.name) }
  var numberStr by remember { mutableStateOf(initial.channelNumber.toString()) }
  var logoUrl by remember { mutableStateOf(initial.logoUrl) }
  var bannerUrl by remember { mutableStateOf(initial.bannerUrl) }
  var description by remember { mutableStateOf(initial.description) }
  var categoryName by remember { mutableStateOf(initial.categoryName) }
  var m3uUrl by remember { mutableStateOf(initial.m3uUrl) }
  var m3u8Url by remember { mutableStateOf(initial.m3u8Url) }
  var backupStr by remember { mutableStateOf(initial.backupUrls.joinToString(", ")) }
  var epgId by remember { mutableStateOf(initial.epgId) }
  var quality by remember { mutableStateOf(initial.quality) }
  var country by remember { mutableStateOf(initial.country) }
  var language by remember { mutableStateOf(initial.language) }
  var sortOrderStr by remember { mutableStateOf(initial.sortOrder.toString()) }
  var enabled by remember { mutableStateOf(initial.enabled) }
  var catchUp by remember { mutableStateOf(initial.catchUpEnabled) }
  var locked by remember { mutableStateOf(initial.locked) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (isNew) "Add Individual Channel" else "Edit ${initial.name}", color = Color.White) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Channel Name *") }, singleLine = true, modifier = Modifier.testTag("channel_name_input"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = numberStr, onValueChange = { numberStr = it }, label = { Text("Channel #") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = sortOrderStr, onValueChange = { sortOrderStr = it }, label = { Text("Sort Order") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = m3u8Url, onValueChange = { m3u8Url = it }, label = { Text("Individual M3U8 URL *") }, singleLine = true, modifier = Modifier.testTag("channel_m3u8_input"))
        OutlinedTextField(value = m3uUrl, onValueChange = { m3uUrl = it }, label = { Text("Individual M3U URL") }, singleLine = true)
        OutlinedTextField(value = backupStr, onValueChange = { backupStr = it }, label = { Text("Backup Stream URLs (comma-separated)") }, singleLine = true)
        OutlinedTextField(value = categoryName, onValueChange = { categoryName = it }, label = { Text("Category") }, singleLine = true)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(categories) { c ->
            FilterChip(selected = categoryName == c, onClick = { categoryName = c }, label = { Text(c) })
          }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(listOf("SD", "HD", "FHD", "4K")) { q ->
            FilterChip(selected = quality == q, onClick = { quality = q }, label = { Text(q) })
          }
        }
        OutlinedTextField(value = logoUrl, onValueChange = { logoUrl = it }, label = { Text("Channel Logo URL") }, singleLine = true)
        OutlinedTextField(value = bannerUrl, onValueChange = { bannerUrl = it }, label = { Text("Channel Banner URL") }, singleLine = true)
        OutlinedTextField(value = epgId, onValueChange = { epgId = it }, label = { Text("EPG ID") }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = language, onValueChange = { language = it }, label = { Text("Language") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, maxLines = 3)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Channel Enabled", color = Color.White)
          Switch(checked = enabled, onCheckedChange = { enabled = it })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Catch-Up Replay", color = Color.White)
          Switch(checked = catchUp, onCheckedChange = { catchUp = it })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Parental PIN Lock", color = Color.White)
          Switch(checked = locked, onCheckedChange = { locked = it })
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            initial.copy(
              name = name.trim(),
              channelNumber = numberStr.toIntOrNull() ?: initial.channelNumber,
              logoUrl = logoUrl.trim(),
              bannerUrl = bannerUrl.trim(),
              description = description.trim(),
              categoryName = categoryName.trim().ifBlank { "General" },
              m3uUrl = m3uUrl.trim(),
              m3u8Url = m3u8Url.trim(),
              backupUrls = backupStr.split(",").map { it.trim() }.filter { it.isNotBlank() },
              epgId = epgId.trim(),
              quality = quality,
              country = country.trim(),
              language = language.trim(),
              sortOrder = sortOrderStr.toIntOrNull() ?: initial.sortOrder,
              enabled = enabled,
              catchUpEnabled = catchUp,
              locked = locked,
            )
          )
        },
        modifier = Modifier.testTag("save_channel_confirm_button"),
      ) {
        Text("Save Channel")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
fun AdminM3uManagerPanel(
  data: VgoDashboardData,
  onImportM3u: (String, String, String, String) -> Unit,
  onExportM3u: () -> String,
) {
  var playlistName by remember { mutableStateOf("Custom IPTV Lineup") }
  var sourceUrl by remember { mutableStateOf("") }
  var rawM3uText by remember {
    mutableStateOf(
      """
      #EXTM3U
      #EXTINF:-1 tvg-id="epg_test1" tvg-chno="701" group-title="Documentary" catchup-days="2",VGO Nature 4K
      https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8
      #EXTINF:-1 tvg-id="epg_test2" tvg-chno="702" group-title="Cinema",VGO World Cinema HD
      https://bitdash-a.akamaihd.net/content/sintel/hls/playlist.m3u8
      """.trimIndent()
    )
  }
  var exportedPreview by remember { mutableStateOf<String?>(null) }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text("Bulk M3U Playlist Manager", style = MaterialTheme.typography.titleLarge, color = Color.White)
    Text(
      "Import remote M3U URLs or paste #EXTM3U playlists with automatic EXTINF metadata parsing & duplicate detection.",
      style = MaterialTheme.typography.bodyMedium,
      color = VgoTextSecondary,
    )

    OutlinedTextField(value = playlistName, onValueChange = { playlistName = it }, label = { Text("Playlist Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = sourceUrl, onValueChange = { sourceUrl = it }, label = { Text("Remote M3U URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = rawM3uText, onValueChange = { rawM3uText = it }, label = { Text("Or Paste M3U / #EXTINF Content") }, minLines = 5, modifier = Modifier.fillMaxWidth())

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Button(
        onClick = {
          val type = if (sourceUrl.isNotBlank() && rawM3uText.isBlank()) "URL" else "FILE"
          onImportM3u(playlistName, type, sourceUrl, rawM3uText)
        },
        colors = ButtonDefaults.buttonColors(containerColor = VgoCoralPrimary),
        modifier = Modifier.testTag("import_m3u_button"),
      ) {
        Icon(Icons.Default.PlaylistAdd, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Parse & Import M3U")
      }

      OutlinedButton(onClick = { exportedPreview = onExportM3u() }) {
        Text("Export Current M3U")
      }
    }

    if (!exportedPreview.isNullOrBlank()) {
      Surface(color = Color(0xFF0A1424), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Text(exportedPreview!!, style = MaterialTheme.typography.labelSmall, color = VgoEmeraldLive, modifier = Modifier.padding(12.dp))
      }
    }

    Text("Playlist Sync History", style = MaterialTheme.typography.titleMedium, color = Color.White)
    data.playlists.forEach { pl ->
      Surface(color = VgoSurface, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("${pl.name} [${pl.status}]", style = MaterialTheme.typography.titleMedium, color = Color.White)
          Text("Channels: ${pl.channelCount} • Duplicates Skipped: ${pl.duplicateCount} • Auto-sync: ${pl.syncIntervalHours}h", style = MaterialTheme.typography.labelSmall, color = VgoTextSecondary)
        }
      }
    }
  }
}
