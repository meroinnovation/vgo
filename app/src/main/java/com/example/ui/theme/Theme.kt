package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

fun parseHexColorOrDefault(hex: String?, fallback: Color): Color {
  if (hex.isNullOrBlank()) return fallback
  return try {
    val clean = hex.trim().removePrefix("#")
    val parsed = clean.toLong(16)
    when (clean.length) {
      6 -> Color(0xFF000000L or parsed)
      8 -> Color(parsed)
      else -> fallback
    }
  } catch (_: Exception) {
    fallback
  }
}

@Composable
fun VgoTheme(
  accentHex: String? = null,
  content: @Composable () -> Unit,
) {
  val primaryAccent = parseHexColorOrDefault(accentHex, VgoAzureAccent)
  val colorScheme = darkColorScheme(
    primary = primaryAccent,
    onPrimary = Color.White,
    secondary = VgoCoralPrimary,
    onSecondary = Color.White,
    tertiary = VgoAzureBright,
    background = VgoObsidian,
    onBackground = VgoTextPrimary,
    surface = VgoSurface,
    onSurface = VgoTextPrimary,
    surfaceVariant = VgoSurfaceElevated,
    onSurfaceVariant = VgoTextSecondary,
    outline = VgoBorderSubtle,
    error = VgoCrimsonError,
  )

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    content = content,
  )
}
