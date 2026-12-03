package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.EpisodeItem
import com.example.model.VodItem
import com.example.ui.components.ParentalPinDialog
import com.example.ui.components.VodPosterCard
import com.example.ui.theme.VgoAzureAccent
import com.example.ui.theme.VgoCoralPrimary
import com.example.ui.theme.VgoTealDeep
import com.example.ui.theme.VgoTextSecondary
import com.example.viewmodel.VgoDashboardData

@Composable
fun VodScreen(
  data: VgoDashboardData,
  seriesOnly: Boolean,
  isKidsMode: Boolean,
  pinUnlocked: Boolean,
  onVerifyPin: (String) -> Boolean,
  onPlayVod: (VodItem) -> Unit,
  onPlayTrailer: (VodItem) -> Unit,
  onPlayEpisode: (VodItem, EpisodeItem) -> Unit,
  onToggleFavorite: (VodItem) -> Unit,
) {
  val collections = listOf("All", "VGO Cinema", "Nepali PPV Movies", "VGO Originals", "Top 10", "Trending", "Favorites")
  var selectedCollection by remember(seriesOnly) { mutableStateOf("All") }
  var inspectedVod by remember { mutableStateOf<VodItem?>(null) }
  var lockedVod by remember { mutableStateOf<VodItem?>(null) }

  val favIds = remember(data.favorites) { data.favorites.map { it.itemId }.toSet() }
  val filteredVod = remember(data.vodItems, seriesOnly, selectedCollection, isKidsMode, favIds) {
    data.vodItems.filter { v ->
      v.published &&
        (!seriesOnly || v.type == "SERIES" || v.type == "SHOW") &&
        (!isKidsMode || v.ageRating in listOf("ALL", "PG")) &&
        when (selectedCollection) {
          "All" -> true
          "Top 10" -> v.topTenRank > 0
          "Trending" -> v.trending
          "Favorites" -> v.id in favIds
          else -> v.collectionName.equals(selectedCollection, ignoreCase = true)
        }
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val showSideMenu = maxWidth >= 600.dp
    if (showSideMenu) {
      // Signature Screenshot 1 Layout: Vivid Coral Sidebar + Deep Ocean Teal Poster Grid
      Row(modifier = Modifier.fillMaxSize()) {
        Column(
          modifier = Modifier
            .width(215.dp)
            .fillMaxHeight()
            .background(VgoCoralPrimary)
            .padding(vertical = 24.dp, horizontal = 18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = if (seriesOnly) "TV Series" else "Collections",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(6.dp))
          collections.forEach { col ->
            val selected = selectedCollection == col
            Text(
              text = col,
              style = MaterialTheme.typography.titleMedium,
              color = if (selected) Color.White else Color.White.copy(alpha = 0.7f),
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) Color.Black.copy(alpha = 0.16f) else Color.Transparent)
                .clickable { selectedCollection = col }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            )
          }
        }

        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .background(VgoTealDeep)
            .padding(20.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (seriesOnly) "TV Series" else "Movies",
              style = MaterialTheme.typography.displaySmall,
              color = Color.White,
            )
            Text(
              text = "${filteredVod.size} titles",
              style = MaterialTheme.typography.labelLarge,
              color = Color.White.copy(alpha = 0.8f),
            )
          }
          Spacer(modifier = Modifier.height(16.dp))
          VodGridContent(
            items = filteredVod,
            onSelect = { vod ->
              if (vod.locked && !pinUnlocked) lockedVod = vod else inspectedVod = vod
            },
          )
        }
      }
    } else {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .background(VgoTealDeep)
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = if (seriesOnly) "TV Series" else "Movies",
          style = MaterialTheme.typography.headlineMedium,
          color = Color.White,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(collections) { col ->
            FilterChip(
              selected = selectedCollection == col,
              onClick = { selectedCollection = col },
              label = { Text(col) },
            )
          }
        }
        VodGridContent(
          items = filteredVod,
          onSelect = { vod ->
            if (vod.locked && !pinUnlocked) lockedVod = vod else inspectedVod = vod
          },
        )
      }
    }
  }

  inspectedVod?.let { vod ->
    VodDetailDialog(
      vod = vod,
      episodes = data.episodes.filter { it.seriesId == vod.id },
      isFavorite = vod.id in favIds,
      onDismiss = { inspectedVod = null },
      onPlay = {
        inspectedVod = null
        onPlayVod(vod)
      },
      onPlayTrailer = {
        inspectedVod = null
        onPlayTrailer(vod)
      },
      onPlayEpisode = { ep ->
        inspectedVod = null
        onPlayEpisode(vod, ep)
      },
      onToggleFavorite = { onToggleFavorite(vod) },
    )
  }

  lockedVod?.let { vod ->
    ParentalPinDialog(
      title = "Unlock ${vod.title}",
      onDismiss = { lockedVod = null },
      onSubmitPin = { pin ->
        if (onVerifyPin(pin)) {
          lockedVod = null
          inspectedVod = vod
        }
      },
    )
  }
}

@Composable
private fun VodGridContent(
  items: List<VodItem>,
  onSelect: (VodItem) -> Unit,
) {
  if (items.isEmpty()) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Text("No VOD titles in this category yet.", color = Color.White)
    }
  } else {
    LazyVerticalGrid(
      columns = GridCells.Adaptive(minSize = 138.dp),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
      contentPadding = PaddingValues(bottom = 24.dp),
      modifier = Modifier.fillMaxSize(),
    ) {
      items(items, key = { it.id }) { vod ->
        VodPosterCard(
          vod = vod,
          onClick = { onSelect(vod) },
          modifier = Modifier.fillMaxWidth().testTag("vod_card_${vod.id}"),
        )
      }
    }
  }
}

@Composable
private fun VodDetailDialog(
  vod: VodItem,
  episodes: List<EpisodeItem>,
  isFavorite: Boolean,
  onDismiss: () -> Unit,
  onPlay: () -> Unit,
  onPlayTrailer: () -> Unit,
  onPlayEpisode: (EpisodeItem) -> Unit,
  onToggleFavorite: () -> Unit,
) {
  var selectedSeason by remember { mutableIntStateOf(1) }
  val seasons = episodes.map { it.seasonNumber }.distinct().sorted().ifEmpty { listOf(1) }
  val seasonEpisodes = episodes.filter { it.seasonNumber == selectedSeason }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(vod.title, style = MaterialTheme.typography.headlineSmall, color = Color.White, modifier = Modifier.weight(1f))
        if (vod.locked) {
          Icon(Icons.Default.Lock, contentDescription = "Age Restricted", tint = VgoCoralPrimary)
        }
      }
    },
    text = {
      LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        item {
          if (vod.backdropUrl.isNotBlank() || vod.posterUrl.isNotBlank()) {
            AsyncImage(
              model = vod.backdropUrl.ifBlank { vod.posterUrl },
              contentDescription = vod.title,
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
                .clip(RoundedCornerShape(12.dp)),
            )
          }
        }
        item {
          Text(
            text = "${vod.releaseYear} • ${vod.genre} • ${vod.durationMinutes}m • Rated ${vod.ageRating}",
            style = MaterialTheme.typography.labelLarge,
            color = VgoAzureAccent,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(vod.description, style = MaterialTheme.typography.bodyMedium, color = Color.White)
          if (vod.cast.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Cast: ${vod.cast}", style = MaterialTheme.typography.labelSmall, color = VgoTextSecondary)
          }
          if (vod.director.isNotBlank()) {
            Text("Director: ${vod.director}", style = MaterialTheme.typography.labelSmall, color = VgoTextSecondary)
          }
          Text(
            "Audio: ${vod.audioLanguages.joinToString()} | Subtitles: ${vod.subtitleLanguages.joinToString()}",
            style = MaterialTheme.typography.labelSmall,
            color = VgoTextSecondary,
          )
        }
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = onPlay,
              colors = ButtonDefaults.buttonColors(containerColor = VgoCoralPrimary),
              modifier = Modifier.testTag("vod_detail_play_button"),
            ) {
              Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Play")
            }
            if (vod.trailerUrl.isNotBlank()) {
              OutlinedButton(onClick = onPlayTrailer) {
                Icon(Icons.Default.Theaters, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Trailer")
              }
            }
            OutlinedButton(onClick = onToggleFavorite) {
              Icon(
                Icons.Default.Favorite,
                contentDescription = null,
                tint = if (isFavorite) VgoCoralPrimary else Color.White,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
        if (vod.type == "SERIES" && episodes.isNotEmpty()) {
          item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              seasons.forEach { s ->
                FilterChip(
                  selected = selectedSeason == s,
                  onClick = { selectedSeason = s },
                  label = { Text("Season $s") },
                )
              }
            }
          }
          items(seasonEpisodes, key = { it.id }) { ep ->
            Surface(
              color = Color(0xFF102136),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onPlayEpisode(ep) },
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    "E${ep.episodeNumber}. ${ep.title}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(ep.description, style = MaterialTheme.typography.bodyMedium, color = VgoTextSecondary, maxLines = 2)
                }
                Icon(Icons.Default.PlayArrow, contentDescription = "Play Episode", tint = VgoCoralPrimary)
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}
