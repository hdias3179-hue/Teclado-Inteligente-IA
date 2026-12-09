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

private val AppDarkColorScheme = darkColorScheme(
  primary = ElectricCyan,
  onPrimary = Color(0xFF041826),
  primaryContainer = CyanContainerDark,
  onPrimaryContainer = Color(0xFFBAE6FD),
  secondary = EmeraldPulse,
  onSecondary = Color(0xFF022117),
  secondaryContainer = EmeraldContainerDark,
  onSecondaryContainer = Color(0xFFA7F3D0),
  tertiary = WarmGold,
  onTertiary = Color(0xFF231600),
  background = DeepSapphire,
  onBackground = Color(0xFFF1F5F9),
  surface = MidnightSlate,
  onSurface = Color(0xFFF1F5F9),
  surfaceVariant = SlateSurface,
  onSurfaceVariant = Color(0xFFCBD5E1),
  outline = Color(0xFF334155),
)

private val AppLightColorScheme = lightColorScheme(
  primary = BrandBlue,
  onPrimary = Color.White,
  primaryContainer = BrandBlueContainer,
  onPrimaryContainer = Color(0xFF0C4A6E),
  secondary = BrandEmerald,
  onSecondary = Color.White,
  secondaryContainer = BrandEmeraldContainer,
  onSecondaryContainer = Color(0xFF064E3B),
  tertiary = WarmGold,
  onTertiary = Color.White,
  background = LightBackground,
  onBackground = InkDark,
  surface = LightSurface,
  onSurface = InkDark,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = InkMuted,
  outline = Color(0xFFCBD5E1),
)

private val AppShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
)

@Composable
fun TecladoInteligenteTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) AppDarkColorScheme else AppLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
