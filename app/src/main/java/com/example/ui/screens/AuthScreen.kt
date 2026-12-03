package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.GoogleSignInButton
import com.example.auth.attemptAutoSignIn
import com.example.ui.theme.VgoAzureAccent
import com.example.ui.theme.VgoCoralPrimary
import com.example.ui.theme.VgoObsidian
import com.example.ui.theme.VgoSurface
import com.example.ui.theme.VgoTextSecondary

@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = onAuthSuccess,
      onUnauthenticated = {},
      scope = scope,
    )
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.radialGradient(
          colors = listOf(
            Color(0xFF10243E),
            VgoObsidian,
            Color(0xFF04070E),
          )
        )
      )
      .safeDrawingPadding()
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().widthIn(max = 980.dp)) {
      val isWide = maxWidth >= 680.dp
      if (isWide) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(40.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1.1f)) {
            AuthHeroCopy()
          }
          Column(modifier = Modifier.weight(0.9f)) {
            AuthActionPanel(
              errorMessage = errorMessage,
              onAuthSuccess = onAuthSuccess,
              onAuthError = { errorMessage = it },
            )
          }
        }
      } else {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(24.dp),
          horizontalAlignment = Alignment.Start,
        ) {
          AuthHeroCopy()
          AuthActionPanel(
            errorMessage = errorMessage,
            onAuthSuccess = onAuthSuccess,
            onAuthError = { errorMessage = it },
          )
        }
      }
    }
  }
}

@Composable
private fun AuthHeroCopy() {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Image(
      painter = painterResource(id = R.drawable.vgo_logo),
      contentDescription = "VGO Platform Logo",
      contentScale = ContentScale.Fit,
      modifier = Modifier
        .height(68.dp)
        .clip(RoundedCornerShape(14.dp)),
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = "Welcome!\nSign In - To Enjoy",
      style = MaterialTheme.typography.displaySmall,
      color = Color.White,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = "Watch your favorite Live TV channels, Catch-Up replays, and unlimited on-demand movies & series across Android TV, mobile, and web.",
      style = MaterialTheme.typography.bodyLarge,
      color = VgoTextSecondary,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      FeatureBadge(icon = Icons.Default.Tv, text = "4K & HLS Streaming")
      FeatureBadge(icon = Icons.Default.Security, text = "Multi-Profile & PIN")
    }
  }
}

@Composable
private fun FeatureBadge(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
  Surface(
    color = Color(0xFF112136),
    shape = RoundedCornerShape(999.dp),
    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF233B5B)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(icon, contentDescription = null, tint = VgoCoralPrimary, modifier = Modifier.size(15.dp))
      Spacer(modifier = Modifier.width(6.dp))
      Text(text, style = MaterialTheme.typography.labelLarge, color = Color.White)
    }
  }
}

@Composable
private fun AuthActionPanel(
  errorMessage: String?,
  onAuthSuccess: () -> Unit,
  onAuthError: (String) -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = VgoSurface.copy(alpha = 0.94f)),
    shape = RoundedCornerShape(20.dp),
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, Color(0xFF1F3554), RoundedCornerShape(20.dp)),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(
        text = "Google Account Sign-In",
        style = MaterialTheme.typography.headlineSmall,
        color = Color.White,
      )
      Text(
        text = "No ISP login required. Sign in with Google to sync your channels, M3U playlists, watch history, profiles, and subscription.",
        style = MaterialTheme.typography.bodyMedium,
        color = VgoTextSecondary,
      )

      GoogleSignInButton(
        onAuthSuccess = onAuthSuccess,
        onAuthError = onAuthError,
        modifier = Modifier.fillMaxWidth(),
      )

      Surface(
        color = Color(0xFF0A1424),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, VgoAzureAccent.copy(alpha = 0.35f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "Smart TV Activation Ready",
            style = MaterialTheme.typography.labelLarge,
            color = Color(0xFF38BDF8),
          )
          Text(
            text = "Once signed in, pair additional Android TV or Google TV devices in Account > Device Pairing.",
            style = MaterialTheme.typography.bodyMedium,
            color = VgoTextSecondary,
          )
        }
      }

      if (!errorMessage.isNullOrBlank()) {
        Surface(
          color = Color(0xFF3B1219),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFFCA5A5),
            modifier = Modifier.padding(12.dp),
          )
        }
      }
    }
  }
}
