package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage

private val MajedifyDarkColorScheme = darkColorScheme(
  primary = ElectricViolet,
  onPrimary = TextPrimary,
  primaryContainer = DeepViolet,
  onPrimaryContainer = TextPrimary,
  secondary = NeonBlue,
  onSecondary = TextPrimary,
  secondaryContainer = Color(0xFF172554),
  onSecondaryContainer = TextPrimary,
  tertiary = BrightCyan,
  onTertiary = ObsidianBlack,
  background = ObsidianBlack,
  onBackground = TextPrimary,
  surface = MidnightPurple,
  onSurface = TextPrimary,
  surfaceVariant = DeepPlum,
  onSurfaceVariant = TextSecondary,
  outline = GlassBorderSubtle,
  outlineVariant = Color(0x1FFFFFFF),
  error = DangerRed,
  onError = TextPrimary,
)

private fun Color(hex: Long) = androidx.compose.ui.graphics.Color(hex)

val MajedifyShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MajedifyTheme(
  language: AppLanguage = AppLanguage.EN,
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = MajedifyDarkColorScheme,
    typography = majedifyTypography(language),
    shapes = MajedifyShapes,
    content = content,
  )
}
