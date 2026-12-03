package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.Channel
import com.example.model.UserProfile
import com.example.model.VodItem
import com.example.ui.theme.VgoAmberWarn
import com.example.ui.theme.VgoAzureAccent
import com.example.ui.theme.VgoAzureBright
import com.example.ui.theme.VgoCoralPrimary
import com.example.ui.theme.VgoCrimsonError
import com.example.ui.theme.VgoEmeraldLive
import com.example.ui.theme.VgoSurface
import com.example.ui.theme.VgoSurfaceElevated
import com.example.ui.theme.VgoTextSecondary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun Modifier.vgoTvFocusable(
  onClick: () -> Unit,
  focusColor: Color = VgoAzureBright,
): Modifier = composed {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(if (isFocused) 1.04f else 1f, label = "tvScale")
  val borderColor by animateColorAsState(
    if (isFocused) focusColor else Color.Transparent,
    label = "tvBorder",
  )
  this
    .scale(scale)
    .onFocusChanged { isFocused = it.isFocused }
    .focusable()
    .border(
      width = if (isFocused) 2.5.dp else 0.dp,
      color = borderColor,
      shape = RoundedCornerShape(14.dp),
    )
    .clickable(onClick = onClick)
}

@Composable
fun VgoTopStatusHeader(
  titleText: String,
  activeProfile: UserProfile?,
  unreadNotifs: Int,
  currentLang: String,
  onProfileClick: () -> Unit,
  onNotificationsClick: () -> Unit,
  onCycleLanguage: () -> Unit,
) {
  var clockText by remember { mutableStateOf(currentTimeFormatted()) }
  LaunchedEffect(Unit) {
    while (true) {
      clockText = currentTimeFormatted()
      delay(30_000L)
    }
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 12.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(
        text = titleText,
        style = MaterialTheme.typography.headlineSmall,
        color = Color.White,
        fontWeight = FontWeight.Bold,
      )
      if (activeProfile != null) {
        Surface(
          color = if (activeProfile.kidsProfile) VgoEmeraldLive.copy(alpha = 0.2f) else VgoSurfaceElevated,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, if (activeProfile.kidsProfile) VgoEmeraldLive else Color(0xFF284166)),
          modifier = Modifier.clickable(onClick = onProfileClick),
        ) {
          Text(
            text = if (activeProfile.kidsProfile) "${activeProfile.name} (Kids)" else activeProfile.name,
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
          )
        }
      }
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Surface(
        color = VgoSurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.clickable(onClick = onCycleLanguage),
      ) {
        Text(
          text = currentLang.uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = VgoAzureBright,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }

      IconButton(
        onClick = onNotificationsClick,
        modifier = Modifier.size(48.dp),
      ) {
        BadgedBox(
          badge = {
            if (unreadNotifs > 0) {
              Badge(containerColor = VgoCoralPrimary) {
                Text(unreadNotifs.toString(), color = Color.White)
              }
            }
          }
        ) {
          Icon(
            imageVector = Icons.Default.Notifications,
            contentDescription = "Notifications",
            tint = Color.White,
          )
        }
      }

      Icon(
        imageVector = Icons.Default.Wifi,
        contentDescription = "Network Connected",
        tint = VgoEmeraldLive,
        modifier = Modifier.size(20.dp),
      )

      Text(
        text = clockText,
        style = MaterialTheme.typography.titleMedium,
        color = Color.White,
        fontWeight = FontWeight.Medium,
      )
    }
  }
}

private fun currentTimeFormatted(): String =
  SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

@Composable
fun LiveChannelTile(
  channel: Channel,
  nowPlayingTitle: String?,
  isFavorite: Boolean,
  isLockedForKids: Boolean,
  onClick: () -> Unit,
  onToggleFavorite: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .width(172.dp)
      .clip(RoundedCornerShape(14.dp))
      .vgoTvFocusable(onClick = onClick)
      .padding(4.dp),
  ) {
    Surface(
      color = Color(0xFFF8FAFC),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier
        .fillMaxWidth()
        .height(104.dp),
    ) {
      Box(modifier = Modifier.fillMaxSize()) {
        if (channel.logoUrl.isNotBlank()) {
          AsyncImage(
            model = channel.logoUrl,
            contentDescription = channel.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier
              .fillMaxSize()
              .padding(14.dp),
          )
        } else {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.linearGradient(
                  listOf(Color(0xFFFFFFFF), Color(0xFFE2E8F0))
                )
              ),
            contentAlignment = Alignment.Center,
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(
                imageVector = Icons.Default.Tv,
                contentDescription = null,
                tint = Color(0xFF0E294B),
                modifier = Modifier.size(26.dp),
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = channel.name.split(" ").take(2).joinToString(" "),
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFF0B1120),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        // Top-left health dot + quality
        Row(
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          val healthColor = when (channel.healthStatus) {
            "ONLINE" -> VgoEmeraldLive
            "DEGRADED" -> VgoAmberWarn
            "OFFLINE" -> VgoCrimsonError
            else -> VgoTextSecondary
          }
          Box(
            modifier = Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(healthColor),
          )
          Surface(
            color = Color(0xFF0B1120).copy(alpha = 0.85f),
            shape = RoundedCornerShape(6.dp),
          ) {
            Text(
              text = channel.quality,
              style = MaterialTheme.typography.labelSmall,
              color = if (channel.quality == "4K") VgoCoralPrimary else Color.White,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }

        // Top-right favorite / lock
        Row(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (isLockedForKids || channel.locked) {
            Icon(
              imageVector = Icons.Default.Lock,
              contentDescription = "Locked",
              tint = VgoCoralPrimary,
              modifier = Modifier.size(18.dp),
            )
          }
          IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.size(32.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Favorite,
              contentDescription = "Favorite Channel",
              tint = if (isFavorite) VgoCoralPrimary else Color(0xFF94A3B8),
              modifier = Modifier.size(16.dp),
            )
          }
        }

        if (channel.catchUpEnabled) {
          Surface(
            color = VgoAzureAccent,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(6.dp),
          ) {
            Text(
              text = "CATCH-UP",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = "${channel.channelNumber} ${channel.name}",
      style = MaterialTheme.typography.bodyMedium,
      color = Color.White,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    if (!nowPlayingTitle.isNullOrBlank()) {
      Text(
        text = nowPlayingTitle,
        style = MaterialTheme.typography.labelSmall,
        color = Color(0xFFCBD5E1),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun VodPosterCard(
  vod: VodItem,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .width(146.dp)
      .clip(RoundedCornerShape(14.dp))
      .vgoTvFocusable(onClick = onClick, focusColor = VgoCoralPrimary)
      .padding(3.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(0.68f)
        .clip(RoundedCornerShape(12.dp))
        .background(
          Brush.verticalGradient(
            listOf(Color(0xFF193656), Color(0xFF0A1628))
          )
        ),
    ) {
      if (vod.posterUrl.isNotBlank()) {
        AsyncImage(
          model = vod.posterUrl,
          contentDescription = vod.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)),
              startY = 160f,
            )
          ),
      )

      if (vod.topTenRank > 0) {
        Surface(
          color = VgoCoralPrimary,
          shape = RoundedCornerShape(bottomEnd = 10.dp),
          modifier = Modifier.align(Alignment.TopStart),
        ) {
          Text(
            text = "TOP ${vod.topTenRank}",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
          )
        }
      }

      Surface(
        color = Color.Black.copy(alpha = 0.7f),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(6.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Default.Star, contentDescription = null, tint = VgoAmberWarn, modifier = Modifier.size(12.dp))
          Spacer(modifier = Modifier.width(3.dp))
          Text(
            text = String.format(Locale.US, "%.1f", vod.rating),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
          )
        }
      }

      Column(
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(8.dp),
      ) {
        Text(
          text = vod.title,
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White,
          fontWeight = FontWeight.Bold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${vod.releaseYear} • ${vod.ageRating}",
          style = MaterialTheme.typography.labelSmall,
          color = Color(0xFFCBD5E1),
        )
      }
    }
  }
}

@Composable
fun StatPillCard(
  label: String,
  value: String,
  accent: Color = VgoAzureAccent,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = VgoSurface,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(label, style = MaterialTheme.typography.labelLarge, color = VgoTextSecondary)
      Text(value, style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
fun ParentalPinDialog(
  title: String,
  onDismiss: () -> Unit,
  onSubmitPin: (String) -> Unit,
) {
  var pin by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, color = Color.White) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Enter 4-digit Parental Control PIN (default: 1234).",
          style = MaterialTheme.typography.bodyMedium,
          color = VgoTextSecondary,
        )
        OutlinedTextField(
          value = pin,
          onValueChange = { if (it.length <= 6) pin = it },
          label = { Text("Parental PIN") },
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          singleLine = true,
        )
      }
    },
    confirmButton = {
      Button(onClick = { onSubmitPin(pin) }) {
        Text("Unlock")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}
