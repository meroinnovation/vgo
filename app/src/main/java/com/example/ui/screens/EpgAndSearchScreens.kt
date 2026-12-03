package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.example.model.Channel
import com.example.model.EpgProgram
import com.example.model.VodItem
import com.example.ui.components.LiveChannelTile
import com.example.ui.components.VodPosterCard
import com.example.ui.theme.VgoAzureAccent
import com.example.ui.theme.VgoCoralPrimary
import com.example.ui.theme.VgoEmeraldLive
import com.example.ui.theme.VgoObsidian
import com.example.ui.theme.VgoSurface
import com.example.ui.theme.VgoTextSecondary
import com.example.viewmodel.VgoDashboardData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EpgScreen(
  data: VgoDashboardData,
  onPlayCatchUp: (EpgProgram, Channel?) -> Unit,
  onImportXmltv: (String) -> Unit,
) {
  var showXmlDialog by remember { mutableStateOf(false) }
  var timezone by remember { mutableStateOf("+05:45 NPT") }
  val now = System.currentTimeMillis()
  val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(VgoObsidian),
    contentPadding = PaddingValues(20.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item(key = "header") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("EPG Program Guide & Catch-Up", style = MaterialTheme.typography.headlineMedium, color = Color.White)
          Text("Timezone: $timezone • Replay enabled shows", style = MaterialTheme.typography.bodyMedium, color = VgoTextSecondary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = {
            timezone = if (timezone.startsWith("+05:45")) "UTC +00:00" else "+05:45 NPT"
          }) {
            Icon(Icons.Default.Schedule, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(timezone)
          }
          Button(onClick = { showXmlDialog = true }) {
            Icon(Icons.Default.UploadFile, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("XMLTV Import")
          }
        }
      }
    }

    items(data.epgPrograms, key = { it.id }) { prog ->
      val isLive = now in prog.startTimeMs..prog.endTimeMs
      val linkedChannel = data.channels.firstOrNull { it.epgId == prog.channelEpgId }
      val progress = if (isLive && prog.endTimeMs > prog.startTimeMs) {
        ((now - prog.startTimeMs).toFloat() / (prog.endTimeMs - prog.startTimeMs).toFloat()).coerceIn(0f, 1f)
      } else 0f

      Surface(
        color = VgoSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (isLive) VgoEmeraldLive.copy(alpha = 0.5f) else Color(0xFF1F3554)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                  color = if (isLive) VgoEmeraldLive else VgoAzureAccent,
                  shape = RoundedCornerShape(6.dp),
                ) {
                  Text(
                    text = if (isLive) "NOW PLAYING" else "UP NEXT",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
                Text(
                  text = "${prog.channelName.ifBlank { prog.channelEpgId }} • ${timeFmt.format(Date(prog.startTimeMs))} - ${timeFmt.format(Date(prog.endTimeMs))}",
                  style = MaterialTheme.typography.labelSmall,
                  color = VgoTextSecondary,
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(prog.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
              Text(prog.description, style = MaterialTheme.typography.bodyMedium, color = VgoTextSecondary)
            }

            if (prog.catchUpAvailable) {
              Button(
                onClick = { onPlayCatchUp(prog, linkedChannel) },
                colors = ButtonDefaults.buttonColors(containerColor = VgoCoralPrimary),
              ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isLive) "Watch" else "Replay")
              }
            }
          }
          if (isLive) {
            LinearProgressIndicator(
              progress = { progress },
              color = VgoEmeraldLive,
              trackColor = Color(0xFF1E3250),
              modifier = Modifier.fillMaxWidth().height(4.dp),
            )
          }
        }
      }
    }
  }

  if (showXmlDialog) {
    var xmlText by remember {
      mutableStateOf(
        """
        <tv>
          <programme start="20261203190000 +0545" stop="20261203210000 +0545" channel="epg_505">
            <title>Himalayan Cup Finals</title>
            <desc>Live stadium feed with multi-angle replays.</desc>
            <category>Sports</category>
          </programme>
        </tv>
        """.trimIndent()
      )
    }
    AlertDialog(
      onDismissRequest = { showXmlDialog = false },
      title = { Text("Import XMLTV Schedule", color = Color.White) },
      text = {
        OutlinedTextField(
          value = xmlText,
          onValueChange = { xmlText = it },
          label = { Text("XMLTV Payload") },
          minLines = 6,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(onClick = {
          onImportXmltv(xmlText)
          showXmlDialog = false
        }) {
          Text("Parse & Sync")
        }
      },
      dismissButton = {
        TextButton(onClick = { showXmlDialog = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
fun SearchScreen(
  data: VgoDashboardData,
  recentSearches: List<String>,
  onAddRecentSearch: (String) -> Unit,
  onPlayChannel: (Channel) -> Unit,
  onPlayVod: (VodItem) -> Unit,
  onToggleFavoriteChannel: (Channel) -> Unit,
) {
  var query by remember { mutableStateOf("") }
  var selectedGenre by remember { mutableStateOf("All") }
  var selectedLanguage by remember { mutableStateOf("All") }

  val genres = remember(data.vodItems, data.channels) {
    listOf("All") + (data.vodItems.map { it.genre } + data.channels.map { it.categoryName }).distinct()
  }
  val languages = remember(data.vodItems, data.channels) {
    listOf("All") + (data.channels.map { it.language } + data.vodItems.flatMap { it.audioLanguages }).filter { it.isNotBlank() }.distinct()
  }

  val matchedChannels = remember(data.channels, query, selectedGenre, selectedLanguage) {
    data.channels.filter { ch ->
      ch.enabled &&
        (selectedGenre == "All" || ch.categoryName.equals(selectedGenre, ignoreCase = true)) &&
        (selectedLanguage == "All" || ch.language.equals(selectedLanguage, ignoreCase = true)) &&
        (query.isBlank() ||
          ch.name.contains(query, ignoreCase = true) ||
          ch.country.contains(query, ignoreCase = true) ||
          ch.language.contains(query, ignoreCase = true) ||
          ch.categoryName.contains(query, ignoreCase = true))
    }
  }

  val matchedVod = remember(data.vodItems, query, selectedGenre, selectedLanguage) {
    data.vodItems.filter { v ->
      v.published &&
        (selectedGenre == "All" || v.genre.equals(selectedGenre, ignoreCase = true)) &&
        (selectedLanguage == "All" || v.audioLanguages.any { it.equals(selectedLanguage, ignoreCase = true) }) &&
        (query.isBlank() ||
          v.title.contains(query, ignoreCase = true) ||
          v.cast.contains(query, ignoreCase = true) ||
          v.director.contains(query, ignoreCase = true) ||
          v.genre.contains(query, ignoreCase = true) ||
          v.releaseYear.toString().contains(query))
    }
  }
  val favIds = remember(data.favorites) { data.favorites.map { it.itemId }.toSet() }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(VgoObsidian),
    contentPadding = PaddingValues(20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item(key = "search_box") {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Global Search", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        OutlinedTextField(
          value = query,
          onValueChange = {
            query = it
            if (it.length >= 3) onAddRecentSearch(it)
          },
          placeholder = { Text("Search channels, movies, actors, directors, year, country...", color = VgoTextSecondary) },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("global_search_input"),
        )

        if (recentSearches.isNotEmpty()) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(recentSearches) { recent ->
              Surface(
                color = VgoSurface,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.clickable { query = recent },
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Default.History, contentDescription = null, tint = VgoTextSecondary, modifier = Modifier.padding(end = 4.dp))
                  Text(recent, style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
              }
            }
          }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(genres) { g ->
            FilterChip(
              selected = selectedGenre == g,
              onClick = { selectedGenre = g },
              label = { Text(g) },
            )
          }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(languages) { lang ->
            FilterChip(
              selected = selectedLanguage == lang,
              onClick = { selectedLanguage = lang },
              label = { Text("Lang: $lang") },
            )
          }
        }
      }
    }

    if (matchedChannels.isNotEmpty()) {
      item(key = "res_ch") {
        Text("Channels (${matchedChannels.size})", style = MaterialTheme.typography.titleLarge, color = Color.White)
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
          items(matchedChannels, key = { it.id }) { ch ->
            LiveChannelTile(
              channel = ch,
              nowPlayingTitle = ch.language,
              isFavorite = ch.id in favIds,
              isLockedForKids = false,
              onClick = { onPlayChannel(ch) },
              onToggleFavorite = { onToggleFavoriteChannel(ch) },
            )
          }
        }
      }
    }

    if (matchedVod.isNotEmpty()) {
      item(key = "res_vod") {
        Text("Movies & Series (${matchedVod.size})", style = MaterialTheme.typography.titleLarge, color = Color.White)
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
          items(matchedVod, key = { it.id }) { vod ->
            VodPosterCard(vod = vod, onClick = { onPlayVod(vod) })
          }
        }
      }
    }
  }
}
