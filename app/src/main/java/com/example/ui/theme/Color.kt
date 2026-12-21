package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Core Obsidian & Deep Midnight Purple Surfaces
val ObsidianBlack = Color(0xFF05030A)
val MidnightPurple = Color(0xFF0D0818)
val DeepPlum = Color(0xFF140D24)
val GlassCardFill = Color(0xCC1A1230)
val GlassCardHighlight = Color(0x33A78BFA)
val GlassBorderSubtle = Color(0x2E8B5CF6)
val GlassBorderStrong = Color(0x6660A5FA)

// Electric Purple & Blue Gradient Accents
val ElectricViolet = Color(0xFF8B5CF6)
val DeepViolet = Color(0xFF6D28D9)
val NeonBlue = Color(0xFF3B82F6)
val BrightCyan = Color(0xFF22D3EE)
val SoftLavender = Color(0xFFC4B5FD)

// Semantic Status & Highlights
val TextPrimary = Color(0xFFF5F3FF)
val TextSecondary = Color(0xFFB4A9D4)
val TextMuted = Color(0xFF7D71A1)
val FavouriteRose = Color(0xFFF43F5E)
val TrendingAmber = Color(0xFFF59E0B)
val SuccessEmerald = Color(0xFF10B981)
val DangerRed = Color(0xFFEF4444)

// Gradient Brushes
object MajedifyGradients {
  val background: Brush = Brush.verticalGradient(
    colors = listOf(
      Color(0xFF0A0516),
      ObsidianBlack,
      Color(0xFF0E0720),
    ),
  )

  val primaryAccent: Brush = Brush.linearGradient(
    colors = listOf(ElectricViolet, NeonBlue),
  )

  val xmlButton: Brush = Brush.linearGradient(
    colors = listOf(Color(0xFF7C3AED), Color(0xFF2563EB)),
  )

  val alightMotionButton: Brush = Brush.linearGradient(
    colors = listOf(Color(0xFF0EA5E9), Color(0xFF22D3EE)),
  )

  val cardBorder: Brush = Brush.linearGradient(
    colors = listOf(
      Color(0x558B5CF6),
      Color(0x333B82F6),
      Color(0x18FFFFFF),
    ),
  )

  val featuredGlow: Brush = Brush.linearGradient(
    colors = listOf(
      Color(0x887C3AED),
      Color(0x662563EB),
      Color(0x220D0818),
    ),
  )

  val categoryAccents: List<Pair<Color, Color>> = listOf(
    Color(0xFF8B5CF6) to Color(0xFFEC4899), // Shake Effect
    Color(0xFF3B82F6) to Color(0xFF22D3EE), // Velocity
    Color(0xFFA855F7) to Color(0xFF6366F1), // Lyrics
    Color(0xFFF59E0B) to Color(0xFFEF4444), // Trending
    Color(0xFF10B981) to Color(0xFF3B82F6), // Presets
    Color(0xFF6366F1) to Color(0xFF22D3EE), // Transitions
    Color(0xFF8B5CF6) to Color(0xFF475569), // Other Effects
  )
}
