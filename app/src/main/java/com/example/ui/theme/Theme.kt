package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MasalaLightColorScheme = lightColorScheme(
  primary = DeepGreen,
  onPrimary = Color.White,
  primaryContainer = SoftMint,
  onPrimaryContainer = DeepGreenDark,
  secondary = SaffronOrange,
  onSecondary = Color.White,
  secondaryContainer = WarmSaffronWash,
  onSecondaryContainer = Color(0xFF7C2D12),
  tertiary = TurmericGold,
  onTertiary = Color.White,
  tertiaryContainer = TurmericGoldLight,
  onTertiaryContainer = Color(0xFF78350F),
  background = WarmIvory,
  onBackground = CharcoalInk,
  surface = CardWhite,
  onSurface = CharcoalInk,
  surfaceVariant = WarmSand,
  onSurfaceVariant = MutedStone,
  outline = SubtleOutline,
  error = CrimsonAlert,
  onError = Color.White,
  errorContainer = CrimsonWash,
  onErrorContainer = Color(0xFF7F1D1D)
)

private val MasalaDarkColorScheme = darkColorScheme(
  primary = Color(0xFF4ADE80),
  onPrimary = Color(0xFF052E16),
  primaryContainer = ForestAccent,
  onPrimaryContainer = SoftMint,
  secondary = SaffronBright,
  onSecondary = Color(0xFF431407),
  secondaryContainer = Color(0xFF7C2D12),
  onSecondaryContainer = WarmSaffronWash,
  tertiary = Color(0xFFFBBF24),
  onTertiary = Color(0xFF451A03),
  background = DarkForestBg,
  onBackground = DarkTextPrimary,
  surface = DarkForestSurface,
  onSurface = DarkTextPrimary,
  surfaceVariant = DarkForestElevated,
  onSurfaceVariant = DarkTextSecondary,
  outline = Color(0xFF2B4C38),
  error = Color(0xFFF87171),
  onError = Color(0xFF450A0A)
)

val MasalaShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MasalaStoreTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit
) {
  val colorScheme = if (darkTheme) MasalaDarkColorScheme else MasalaLightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = MasalaTypography,
    shapes = MasalaShapes,
    content = content
  )
}
