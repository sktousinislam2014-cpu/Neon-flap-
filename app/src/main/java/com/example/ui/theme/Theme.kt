package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NeonDarkColorScheme = darkColorScheme(
  primary = NeonCyan,
  onPrimary = VoidBlack,
  primaryContainer = ColorTokens.CyanContainer,
  onPrimaryContainer = NeonCyanSoft,
  secondary = NeonMagenta,
  onSecondary = VoidBlack,
  secondaryContainer = ColorTokens.MagentaContainer,
  onSecondaryContainer = NeonWhite,
  tertiary = NeonAmber,
  onTertiary = VoidBlack,
  background = VoidBlack,
  onBackground = NeonWhite,
  surface = NightSurface,
  onSurface = NeonWhite,
  surfaceVariant = NightSurfaceElevated,
  onSurfaceVariant = NeonMuted,
  outline = GlassBorder,
  error = NeonCoral,
  onError = VoidBlack,
)

private object ColorTokens {
  val CyanContainer = androidx.compose.ui.graphics.Color(0xFF00323B)
  val MagentaContainer = androidx.compose.ui.graphics.Color(0xFF420D2A)
}

private val NeonShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
)

@Composable
fun NeonFlapTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = NeonDarkColorScheme,
    typography = NeonTypography,
    shapes = NeonShapes,
    content = content,
  )
}
