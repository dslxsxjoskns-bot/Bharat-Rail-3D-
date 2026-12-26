package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val RailDarkColorScheme = darkColorScheme(
  primary = SignalYellow,
  onPrimary = RailSlateDeep,
  secondary = LhbCrimsonLight,
  onSecondary = CreamWhite,
  tertiary = VandeBlue,
  onTertiary = CreamWhite,
  background = RailSlateDeep,
  onBackground = CreamWhite,
  surface = RailSlateCard,
  onSurface = CreamWhite,
  surfaceVariant = RailNavy,
  onSurfaceVariant = MistGrey,
  outline = RailBorder,
  error = SignalRed,
  onError = CreamWhite,
)

@Composable
fun BharatRailTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = RailDarkColorScheme,
    typography = RailTypography,
    content = content,
  )
}
