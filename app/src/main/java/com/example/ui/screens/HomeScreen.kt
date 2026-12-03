package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.Channel
import com.example.model.VodItem
import com.example.model.WatchHistoryItem
import com.example.ui.components.LiveChannelTile
import com.example.ui.components.VodPosterCard
import com.example.ui.components.vgoTvFocusable
import com.example.ui.theme.VgoAzureAccent
import com.example.ui.theme.VgoCoralPrimary
import com.example.ui.theme.VgoObsidian
import com.example.ui.theme.VgoTextSecondary
import com.example.viewmodel.LocalizedLabels
import com.example.viewmodel.VgoDashboardData

@Composable
fun HomeScreen(
  data: VgoDashboardData,
  labels: LocalizedLabels,
  isKidsMode: Boolean,
  onNavigateTab: (String) -> Unit,
  onPlayChannel: (Channel) -> Unit,
  onPlayVod: (VodItem, Long) -> Unit,
  onToggleFavoriteChannel: (Channel) -> Unit,
  onResumeHistory: (WatchHistoryItem) -> Unit,
) {
  val visibleChannels = data.channels.filter { ch ->
    ch.enabled && ch.visible && (!isKidsMode || ch.ageRating in listOf("ALL", "PG"))
  }
  val visibleVod = data.vodItems.filter { v ->
    v.published && (!isKidsMode || v.ageRating in listOf("ALL", "PG"))
  }
  val heroItem = visibleVod.firstOrNull { it.featured } ?: visibleVod.firstOrNull()
  val enabledSections = data.homepageSections.filter { it.enabled }.sortedBy { it.sortOrder }
  val favChannelIds = data.favorites.map { it.itemId }.toSet()

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          listOf(Color(0xFF0E2A47), Color(0xFF0A172B), VgoObsidian)
        )
      ),
    contentPadding = PaddingValues(bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(22.dp),
  ) {
    if (enabledSections.any { it.sectionType == "HERO" } && heroItem != null) {
      item(key = "hero") {
        HeroSpotlightBanner(
          vod = heroItem,
          watchNowLabel = labels.watchNow,
          onWatchClick = { onPlayVod(heroItem, 0L) },
          onBrowseMoviesClick = { onNavigateTab("movies") },
        )
      }
    }

    if (enabledSections.any { it.sectionType == "APPS" }) {
      item(key = "apps") {
        AppsLauncherRow(onNavigateTab = onNavigateTab)
      }
    }

    enabledSections.forEach { section ->
      when (section.sectionType) {
        "CONTINUE_WATCHING" -> {
          if (data.watchHistory.isNotEmpty()) {
            item(key = "sec_${section.id}") {
              SectionHeader(title = section.title)
              LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                items(data.watchHistory.take(10), key = { it.id }) { hist ->
                  ContinueWatchingCard(item = hist, onClick = { onResumeHistory(hist) })
                }
              }
            }
          }
        }
        "VOD_MOVIES" -> {
          val filtered = if (section.categoryFilter.isNotBlank()) {
            visibleVod.filter { it.collectionName.equals(section.categoryFilter, ignoreCase = true) || it.genre.equals(section.categoryFilter, ignoreCase = true) }
          } else {
            visibleVod.filter { it.type != "SERIES" }
          }
          val listToShow = filtered.ifEmpty { visibleVod }
          if (listToShow.isNotEmpty()) {
            item(key = "sec_${section.id}") {
              SectionHeader(title = section.title, actionLabel = "See All", onAction = { onNavigateTab("movies") })
              LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                items(listToShow, key = { it.id }) { vod ->
                  VodPosterCard(vod = vod, onClick = { onPlayVod(vod, 0L) })
                }
              }
            }
          }
        }
        "LIVE_CHANNELS" -> {
          if (visibleChannels.isNotEmpty()) {
            item(key = "sec_${section.id}") {
              SectionHeader(title = section.title, actionLabel = "All Channels", onAction = { onNavigateTab("live") })
              LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                items(visibleChannels, key = { it.id }) { ch ->
                  val nowTitle = data.epgPrograms.firstOrNull {
                    it.channelEpgId == ch.epgId &&
                      System.currentTimeMillis() in it.startTimeMs..it.endTimeMs
                  }?.title
                  LiveChannelTile(
                    channel = ch,
                    nowPlayingTitle = nowTitle,
                    isFavorite = ch.id in favChannelIds,
                    isLockedForKids = isKidsMode && ch.locked,
                    onClick = { onPlayChannel(ch) },
                    onToggleFavorite = { onToggleFavoriteChannel(ch) },
                  )
                }
              }
            }
          }
        }
        "VOD_SERIES" -> {
          val series = visibleVod.filter { it.type == "SERIES" || it.type == "SHOW" }
          if (series.isNotEmpty()) {
            item(key = "sec_${section.id}") {
              SectionHeader(title = section.title, actionLabel = "TV Shows", onAction = { onNavigateTab("series") })
              LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                items(series, key = { it.id }) { item ->
                  VodPosterCard(vod = item, onClick = { onPlayVod(item, 0L) })
                }
              }
            }
          }
        }
        "PROMO_BANNER" -> {
          item(key = "sec_${section.id}") {
            Surface(
              color = VgoCoralPrimary.copy(alpha = 0.16f),
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clickable { onNavigateTab("account") },
            ) {
              Row(
                modifier = Modifier.padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(section.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                  Text(section.campaignSchedule, style = MaterialTheme.typography.bodyMedium, color = VgoTextSecondary)
                }
                Surface(color = VgoCoralPrimary, shape = RoundedCornerShape(999.dp)) {
                  Text("Explore", color = Color.White, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HeroSpotlightBanner(
  vod: VodItem,
  watchNowLabel: String,
  onWatchClick: () -> Unit,
  onBrowseMoviesClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(270.dp)
      .padding(horizontal = 20.dp)
      .clip(RoundedCornerShape(22.dp))
      .background(Color(0xFF143658)),
  ) {
    val artUrl = vod.backdropUrl.ifBlank { vod.posterUrl }
    if (artUrl.isNotBlank()) {
      AsyncImage(
        model = artUrl,
        contentDescription = vod.title,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }

    // Signature left ocean-teal gradient fade matching reference home screen
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.horizontalGradient(
            listOf(
              Color(0xF519466E),
              Color(0xD81B4970),
              Color(0x6619466E),
              Color.Transparent,
            )
          )
        ),
    )

    Column(
      modifier = Modifier
        .align(Alignment.CenterStart)
        .padding(24.dp)
        .fillMaxWidth(0.68f),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(color = VgoCoralPrimary, shape = RoundedCornerShape(999.dp)) {
          Text(
            text = vod.collectionName.ifBlank { "FEATURED" },
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
        Surface(color = Color.Black.copy(alpha = 0.45f), shape = RoundedCornerShape(999.dp)) {
          Text(
            text = "${vod.releaseYear} • ${vod.ageRating}",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Text(
        text = vod.title,
        style = MaterialTheme.typography.displaySmall,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      Text(
        text = vod.description,
        style = MaterialTheme.typography.bodyMedium,
        color = Color(0xFFE2E8F0),
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
      )

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
          onClick = onWatchClick,
          shape = RoundedCornerShape(999.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF3A444F),
            contentColor = Color.White,
          ),
          modifier = Modifier.testTag("hero_watch_now_button"),
        ) {
          Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(watchNowLabel, fontWeight = FontWeight.SemiBold)
        }

        OutlinedButton(
          onClick = onBrowseMoviesClick,
          shape = RoundedCornerShape(999.dp),
        ) {
          Text("Catalog", color = Color.White)
        }
      }
    }
  }
}

private data class AppTileSpec(
  val title: String,
  val route: String,
  val color: Color,
  val icon: ImageVector,
)

@Composable
private fun AppsLauncherRow(onNavigateTab: (String) -> Unit) {
  val tiles = listOf(
    AppTileSpec("LIVE TV", "live", Color(0xFF1D8FE1), Icons.Default.LiveTv),
    AppTileSpec("MOVIES", "movies", Color(0xFF3B6FD8), Icons.Default.Movie),
    AppTileSpec("TV SHOWS", "series", Color(0xFF28968C), Icons.Default.Tv),
    AppTileSpec("EPG GUIDE", "epg", Color(0xFFEA580C), Icons.Default.Schedule),
    AppTileSpec("SEARCH", "search", Color(0xFFDC2626), Icons.Default.Search),
    AppTileSpec("ACCOUNT", "account", Color(0xFF7C3AED), Icons.Default.Person),
    AppTileSpec("ADMIN CMS", "admin", Color(0xFFD97706), Icons.Default.AdminPanelSettings),
  )

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    SectionHeader(title = "Apps")
    LazyRow(
      contentPadding = PaddingValues(horizontal = 20.dp),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      items(tiles, key = { it.route }) { tile ->
        Surface(
          color = tile.color,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .width(142.dp)
            .height(84.dp)
            .vgoTvFocusable(onClick = { onNavigateTab(tile.route) }, focusColor = Color.White)
            .testTag("app_tile_${tile.route}"),
        ) {
          Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(tile.icon, contentDescription = tile.title, tint = Color.White, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = tile.title,
              style = MaterialTheme.typography.labelLarge,
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ContinueWatchingCard(
  item: WatchHistoryItem,
  onClick: () -> Unit,
) {
  Surface(
    color = Color(0xFF102238),
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier
      .width(210.dp)
      .vgoTvFocusable(onClick = onClick),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = VgoCoralPrimary)
        Column(modifier = Modifier.weight(1f)) {
          Text(item.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
          Text(item.subtitle.ifBlank { item.contentType }, style = MaterialTheme.typography.labelSmall, color = VgoTextSecondary, maxLines = 1)
        }
      }
      val progress = if (item.durationMs > 0L) (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0.05f, 1f) else 0.4f
      LinearProgressIndicator(
        progress = { progress },
        color = VgoCoralPrimary,
        trackColor = Color(0xFF1E3250),
        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
      )
    }
  }
}

@Composable
fun SectionHeader(
  title: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      color = Color.White,
      fontWeight = FontWeight.SemiBold,
    )
    if (!actionLabel.isNullOrBlank() && onAction != null) {
      Text(
        text = actionLabel,
        style = MaterialTheme.typography.labelLarge,
        color = VgoAzureAccent,
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .clickable(onClick = onAction)
          .padding(horizontal = 8.dp, vertical = 4.dp),
      )
    }
  }
}
