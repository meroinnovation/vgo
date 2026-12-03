package com.example.ui.screens

import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.model.Channel
import com.example.model.PlayerTarget
import com.example.ui.theme.VgoAzureAccent
import com.example.ui.theme.VgoCoralPrimary
import com.example.ui.theme.VgoEmeraldLive
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(UnstableApi::class)
@Composable
fun VgoPlayerScreen(
  target: PlayerTarget,
  liveChannels: List<Channel>,
  onSwitchChannel: (Channel) -> Unit,
  onSaveProgress: (positionMs: Long, durationMs: Long) -> Unit,
  onClose: () -> Unit,
) {
  BackHandler { onClose() }

  val context = LocalContext.current
  val allSources = remember(target) {
    (listOf(target.primaryUrl) + target.backupUrls).filter { it.isNotBlank() }.distinct()
  }
  var activeSourceIndex by remember(target.id) { mutableIntStateOf(0) }
  var retryCount by remember(target.id) { mutableIntStateOf(0) }
  var isBuffering by remember { mutableStateOf(true) }
  var isPlaying by remember { mutableStateOf(true) }
  var errorBanner by remember { mutableStateOf<String?>(null) }
  var showControls by remember { mutableStateOf(true) }
  var resizeModeIndex by remember { mutableIntStateOf(0) }
  var captionsEnabled by remember { mutableStateOf(true) }
  var currentPositionMs by remember { mutableLongStateOf(target.resumePositionMs) }
  var durationMs by remember { mutableLongStateOf(0L) }

  val resizeModes = listOf(
    AspectRatioFrameLayout.RESIZE_MODE_FIT to "Fit",
    AspectRatioFrameLayout.RESIZE_MODE_FILL to "Stretch",
    AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Zoom 16:9",
  )

  val exoPlayer = remember(context) {
    ExoPlayer.Builder(context).build().apply {
      playWhenReady = true
    }
  }

  DisposableEffect(exoPlayer) {
    val listener = object : Player.Listener {
      override fun onPlaybackStateChanged(playbackState: Int) {
        isBuffering = playbackState == Player.STATE_BUFFERING
        if (playbackState == Player.STATE_READY) {
          errorBanner = null
          durationMs = exoPlayer.duration.coerceAtLeast(0L)
        }
      }

      override fun onIsPlayingChanged(playing: Boolean) {
        isPlaying = playing
      }

      override fun onPlayerError(error: PlaybackException) {
        if (activeSourceIndex + 1 < allSources.size) {
          activeSourceIndex += 1
          errorBanner = "Primary stream interrupted — switched to Backup Stream ${activeSourceIndex + 1}"
        } else if (retryCount < 2) {
          retryCount += 1
          errorBanner = "Reconnecting stream (attempt $retryCount/2)..."
          exoPlayer.prepare()
          exoPlayer.play()
        } else {
          errorBanner = "Stream playback error: ${error.errorCodeName}"
        }
      }
    }
    exoPlayer.addListener(listener)
    onDispose {
      onSaveProgress(exoPlayer.currentPosition.coerceAtLeast(0L), exoPlayer.duration.coerceAtLeast(0L))
      exoPlayer.removeListener(listener)
      exoPlayer.release()
    }
  }

  LaunchedEffect(target.id, activeSourceIndex) {
    val url = allSources.getOrNull(activeSourceIndex) ?: target.primaryUrl
    val builder = MediaItem.Builder().setUri(url)
    if (url.contains(".m3u8", ignoreCase = true) || url.contains(".m3u", ignoreCase = true)) {
      builder.setMimeType(MimeTypes.APPLICATION_M3U8)
    }
    exoPlayer.setMediaItem(builder.build())
    if (target.resumePositionMs > 0L && target.contentType != "LIVE") {
      exoPlayer.seekTo(target.resumePositionMs)
    }
    exoPlayer.prepare()
    exoPlayer.play()
  }

  LaunchedEffect(exoPlayer, target.id) {
    while (true) {
      currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
      durationMs = exoPlayer.duration.coerceAtLeast(0L)
      delay(1000L)
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black),
  ) {
    AndroidView(
      factory = { ctx ->
        PlayerView(ctx).apply {
          useController = false
          player = exoPlayer
          resizeMode = resizeModes[resizeModeIndex].first
        }
      },
      update = { view ->
        view.resizeMode = resizeModes[resizeModeIndex].first
      },
      modifier = Modifier
        .fillMaxSize()
        .testTag("exo_player_view"),
    )

    // Tap layer to toggle HUD
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          if (showControls) {
            Brush.verticalGradient(
              listOf(
                Color.Black.copy(alpha = 0.72f),
                Color.Transparent,
                Color.Black.copy(alpha = 0.85f),
              )
            )
          } else {
            Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
          }
        )
        .let { m ->
          m
        }
    )

    if (isBuffering) {
      CircularProgressIndicator(
        color = VgoCoralPrimary,
        modifier = Modifier.align(Alignment.Center),
      )
    }

    // Error / Backup Failover Banner
    if (!errorBanner.isNullOrBlank()) {
      Surface(
        color = Color(0xCC7F1D1D),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .align(Alignment.TopCenter)
          .safeDrawingPadding()
          .padding(top = 64.dp),
      ) {
        Text(
          text = errorBanner!!,
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
      }
    }

    if (showControls) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .safeDrawingPadding()
          .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        // Top Bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IconButton(onClick = onClose, modifier = Modifier.testTag("player_back_button")) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit Player", tint = Color.White)
            }
            Column {
              Text(target.title, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
              Text(target.subtitle, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFCBD5E1))
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
              color = if (target.contentType == "LIVE") VgoCoralPrimary else VgoAzureAccent,
              shape = RoundedCornerShape(999.dp),
            ) {
              Text(
                text = if (target.isCatchUp) "CATCH-UP" else if (target.contentType == "LIVE") "LIVE • ${target.qualityLabel}" else target.qualityLabel,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
            Surface(
              color = Color.Black.copy(alpha = 0.6f),
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(1.dp, VgoEmeraldLive.copy(alpha = 0.5f)),
            ) {
              Text(
                text = "SRC ${activeSourceIndex + 1}/${allSources.size.coerceAtLeast(1)}",
                style = MaterialTheme.typography.labelSmall,
                color = VgoEmeraldLive,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }

        // Bottom Controls
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (target.contentType != "LIVE" && durationMs > 0L) {
            Slider(
              value = currentPositionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
              onValueChange = { exoPlayer.seekTo(it.toLong()) },
              valueRange = 0f..durationMs.toFloat(),
              colors = SliderDefaults.colors(
                thumbColor = VgoCoralPrimary,
                activeTrackColor = VgoCoralPrimary,
              ),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(formatMillis(currentPositionMs), style = MaterialTheme.typography.labelSmall, color = Color.White)
              Text(formatMillis(durationMs), style = MaterialTheme.typography.labelSmall, color = Color.White)
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              if (target.contentType != "LIVE") {
                IconButton(onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)) }) {
                  Icon(Icons.Default.Replay10, contentDescription = "Rewind 10s", tint = Color.White)
                }
              }
              IconButton(
                onClick = {
                  if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                },
                modifier = Modifier.testTag("player_play_pause_button"),
              ) {
                Icon(
                  imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                  contentDescription = "Play/Pause",
                  tint = Color.White,
                  modifier = Modifier.size(34.dp),
                )
              }
              if (target.contentType != "LIVE") {
                IconButton(onClick = { exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L) }) {
                  Icon(Icons.Default.Forward10, contentDescription = "Forward 10s", tint = Color.White)
                }
              }

              if (target.contentType == "LIVE" && liveChannels.size > 1) {
                val idx = liveChannels.indexOfFirst { it.id == target.id }.coerceAtLeast(0)
                IconButton(onClick = {
                  val prev = liveChannels[(idx - 1 + liveChannels.size) % liveChannels.size]
                  onSwitchChannel(prev)
                }) {
                  Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Previous Channel", tint = Color.White)
                }
                IconButton(onClick = {
                  val next = liveChannels[(idx + 1) % liveChannels.size]
                  onSwitchChannel(next)
                }) {
                  Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Next Channel", tint = Color.White)
                }
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              if (allSources.size > 1) {
                TextButton(onClick = {
                  activeSourceIndex = (activeSourceIndex + 1) % allSources.size
                  errorBanner = "Switched to Source ${activeSourceIndex + 1}"
                }) {
                  Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Backup", color = Color.White)
                }
              }

              TextButton(onClick = {
                resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size
              }) {
                Icon(Icons.Default.AspectRatio, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(resizeModes[resizeModeIndex].second, color = Color.White)
              }

              IconButton(onClick = {
                captionsEnabled = !captionsEnabled
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                  .buildUpon()
                  .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !captionsEnabled)
                  .build()
              }) {
                Icon(
                  Icons.Default.Subtitles,
                  contentDescription = "Toggle Subtitles",
                  tint = if (captionsEnabled) VgoAzureAccent else Color.White,
                )
              }

              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                IconButton(onClick = {
                  context.findActivity()?.enterPictureInPictureMode(
                    PictureInPictureParams.Builder()
                      .setAspectRatio(Rational(16, 9))
                      .build()
                  )
                }) {
                  Icon(Icons.Default.PictureInPictureAlt, contentDescription = "Picture in Picture", tint = Color.White)
                }
              }
            }
          }
        }
      }
    }
  }
}

private fun Context.findActivity(): ComponentActivity? {
  var ctx = this
  while (ctx is ContextWrapper) {
    if (ctx is ComponentActivity) return ctx
    ctx = ctx.baseContext
  }
  return null
}

private fun formatMillis(ms: Long): String {
  val totalSec = (ms / 1000L).coerceAtLeast(0L)
  val h = totalSec / 3600
  val m = (totalSec % 3600) / 60
  val s = totalSec % 60
  return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
  else String.format(Locale.US, "%02d:%02d", m, s)
}
