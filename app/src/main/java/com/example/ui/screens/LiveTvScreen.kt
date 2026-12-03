package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Channel
import com.example.ui.components.LiveChannelTile
import com.example.ui.components.ParentalPinDialog
import com.example.ui.theme.VgoAzureAccent
import com.example.ui.theme.VgoCoralPrimary
import com.example.ui.theme.VgoTextSecondary
import com.example.viewmodel.VgoDashboardData

@Composable
fun LiveTvScreen(
  data: VgoDashboardData,
  isKidsMode: Boolean,
  pinUnlocked: Boolean,
  onVerifyPin: (String) -> Boolean,
  onPlayChannel: (Channel) -> Unit,
  onToggleFavorite: (Channel) -> Unit,
) {
  var selectedCategory by remember { mutableStateOf("All") }
  var searchQuery by remember { mutableStateOf("") }
  var showFavoritesOnly by remember { mutableStateOf(false) }
  var pendingLockedChannel by remember { mutableStateOf<Channel?>(null) }

  val favIds = remember(data.favorites) { data.favorites.map { it.itemId }.toSet() }
  val visibleChannels = remember(data.channels, isKidsMode, searchQuery, showFavoritesOnly, favIds) {
    data.channels.filter { ch ->
      ch.enabled && ch.visible &&
        (!isKidsMode || ch.ageRating in listOf("ALL", "PG")) &&
        (!showFavoritesOnly || ch.id in favIds) &&
        (searchQuery.isBlank() ||
          ch.name.contains(searchQuery, ignoreCase = true) ||
          ch.channelNumber.toString().contains(searchQuery) ||
          ch.categoryName.contains(searchQuery, ignoreCase = true))
    }
  }

  val categories = remember(visibleChannels) {
    listOf("All") + visibleChannels.map { it.categoryName }.distinct()
  }

  val grouped = remember(visibleChannels, selectedCategory) {
    val base = if (selectedCategory == "All") visibleChannels else visibleChannels.filter { it.categoryName == selectedCategory }
    base.groupBy { it.categoryName }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.linearGradient(
          colors = listOf(Color(0xFF154E70), Color(0xFF193556), Color(0xFF4A2545))
        )
      ),
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(bottom = 32.dp, top = 8.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      item(key = "filter_bar") {
        Column(
          modifier = Modifier.padding(horizontal = 20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Live TV Channels (${visibleChannels.size})",
              style = MaterialTheme.typography.headlineMedium,
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
            FilterChip(
              selected = showFavoritesOnly,
              onClick = { showFavoritesOnly = !showFavoritesOnly },
              label = { Text("Favorites") },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = VgoCoralPrimary,
                selectedLabelColor = Color.White,
              ),
            )
          }

          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search channel name, number, or group...", color = VgoTextSecondary) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.White) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = Color(0x550B1120),
              unfocusedContainerColor = Color(0x440B1120),
              focusedBorderColor = VgoAzureAccent,
              unfocusedBorderColor = Color(0x44FFFFFF),
              focusedTextColor = Color.White,
              unfocusedTextColor = Color.White,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("live_tv_search_input"),
          )

          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { cat ->
              FilterChip(
                selected = selectedCategory == cat,
                onClick = { selectedCategory = cat },
                label = { Text(cat) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = VgoAzureAccent,
                  selectedLabelColor = Color.White,
                  containerColor = Color(0x440B1120),
                  labelColor = Color.White,
                ),
              )
            }
          }
        }
      }

      if (grouped.isEmpty()) {
        item(key = "empty") {
          Surface(
            color = Color(0x550B1120),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp),
          ) {
            Text(
              text = "No channels match your current filter. Add channels or import an M3U playlist in Admin.",
              style = MaterialTheme.typography.bodyLarge,
              color = Color.White,
              modifier = Modifier.padding(24.dp),
            )
          }
        }
      } else {
        grouped.forEach { (categoryName, channelsInCat) ->
          item(key = "cat_$categoryName") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = categoryName,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 20.dp),
              )
              LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                items(channelsInCat, key = { it.id }) { ch ->
                  val nowTitle = data.epgPrograms.firstOrNull {
                    it.channelEpgId == ch.epgId &&
                      System.currentTimeMillis() in it.startTimeMs..it.endTimeMs
                  }?.title
                  LiveChannelTile(
                    channel = ch,
                    nowPlayingTitle = nowTitle,
                    isFavorite = ch.id in favIds,
                    isLockedForKids = ch.locked && !pinUnlocked,
                    onClick = {
                      if (ch.locked && !pinUnlocked) {
                        pendingLockedChannel = ch
                      } else {
                        onPlayChannel(ch)
                      }
                    },
                    onToggleFavorite = { onToggleFavorite(ch) },
                    modifier = Modifier.testTag("channel_card_${ch.channelNumber}"),
                  )
                }
              }
            }
          }
        }
      }
    }

    pendingLockedChannel?.let { lockedCh ->
      ParentalPinDialog(
        title = "Unlock ${lockedCh.name}",
        onDismiss = { pendingLockedChannel = null },
        onSubmitPin = { pin ->
          if (onVerifyPin(pin)) {
            pendingLockedChannel = null
            onPlayChannel(lockedCh)
          }
        },
      )
    }
  }
}
