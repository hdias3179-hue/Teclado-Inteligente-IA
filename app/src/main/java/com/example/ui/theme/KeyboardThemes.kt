package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.data.KeyboardThemeId

data class KeyboardThemePalette(
  val id: KeyboardThemeId,
  val boardBackground: Color,
  val boardGradient: Brush,
  val toolbarBackground: Color,
  val toolbarDivider: Color,
  val keyBackground: Color,
  val keyBottomShadow: Color,
  val keyPressedBackground: Color,
  val specialKeyBackground: Color,
  val specialKeyPressedBackground: Color,
  val keyText: Color,
  val keyHintText: Color,
  val keyBorder: Color,
  val accentColor: Color,
  val onAccentColor: Color,
  val suggestionChipBg: Color,
  val suggestionHighlightBg: Color,
  val grammarBannerBg: Color,
  val grammarAccent: Color,
  val popupBackground: Color,
  val isDark: Boolean,
  val previewSwatchPrimary: Color,
  val previewSwatchSecondary: Color,
)

object KeyboardThemes {

  val CarbonPro = KeyboardThemePalette(
    id = KeyboardThemeId.CARBON_PRO,
    boardBackground = Color(0xFF13161C),
    boardGradient = Brush.verticalGradient(
      colors = listOf(Color(0xFF171B22), Color(0xFF111419))
    ),
    toolbarBackground = Color(0xFF1A1F28),
    toolbarDivider = Color(0xFF282F3C),
    keyBackground = Color(0xFF262C37),
    keyBottomShadow = Color(0xFF0B0D11),
    keyPressedBackground = Color(0xFF394253),
    specialKeyBackground = Color(0xFF1C212A),
    specialKeyPressedBackground = Color(0xFF2D3544),
    keyText = Color(0xFFF3F6FA),
    keyHintText = Color(0xFF94A3B8),
    keyBorder = Color(0xFF333B4A),
    accentColor = Color(0xFF3B82F6),
    onAccentColor = Color(0xFFFFFFFF),
    suggestionChipBg = Color(0xFF242A35),
    suggestionHighlightBg = Color(0x333B82F6),
    grammarBannerBg = Color(0xFF1E293B),
    grammarAccent = Color(0xFF38BDF8),
    popupBackground = Color(0xFF1E242E),
    isDark = true,
    previewSwatchPrimary = Color(0xFF171B22),
    previewSwatchSecondary = Color(0xFF3B82F6),
  )

  val StudioLight = KeyboardThemePalette(
    id = KeyboardThemeId.STUDIO_LIGHT,
    boardBackground = Color(0xFFECEFF4),
    boardGradient = Brush.verticalGradient(
      colors = listOf(Color(0xFFF1F4F8), Color(0xFFE5E9F0))
    ),
    toolbarBackground = Color(0xFFF7F9FC),
    toolbarDivider = Color(0xFFD5DCE6),
    keyBackground = Color(0xFFFFFFFF),
    keyBottomShadow = Color(0xFFB8C2D1),
    keyPressedBackground = Color(0xFFDCE4EF),
    specialKeyBackground = Color(0xFFD8E0EB),
    specialKeyPressedBackground = Color(0xFFC3CEE0),
    keyText = Color(0xFF0F172A),
    keyHintText = Color(0xFF64748B),
    keyBorder = Color(0xFFD6DDE8),
    accentColor = Color(0xFF2563EB),
    onAccentColor = Color(0xFFFFFFFF),
    suggestionChipBg = Color(0xFFE7ECF3),
    suggestionHighlightBg = Color(0x242563EB),
    grammarBannerBg = Color(0xFFE0ECFF),
    grammarAccent = Color(0xFF1D4ED8),
    popupBackground = Color(0xFFFFFFFF),
    isDark = false,
    previewSwatchPrimary = Color(0xFFF1F4F8),
    previewSwatchSecondary = Color(0xFF2563EB),
  )

  val AmoledObsidian = KeyboardThemePalette(
    id = KeyboardThemeId.AMOLED_OBSIDIAN,
    boardBackground = Color(0xFF000000),
    boardGradient = Brush.verticalGradient(
      colors = listOf(Color(0xFF050506), Color(0xFF000000))
    ),
    toolbarBackground = Color(0xFF090B0E),
    toolbarDivider = Color(0xFF1A1F24),
    keyBackground = Color(0xFF171A20),
    keyBottomShadow = Color(0xFF050608),
    keyPressedBackground = Color(0xFF282E38),
    specialKeyBackground = Color(0xFF101216),
    specialKeyPressedBackground = Color(0xFF1F242C),
    keyText = Color(0xFFF8FAFC),
    keyHintText = Color(0xFF7D8999),
    keyBorder = Color(0xFF232831),
    accentColor = Color(0xFF10B981),
    onAccentColor = Color(0xFF031A12),
    suggestionChipBg = Color(0xFF14181E),
    suggestionHighlightBg = Color(0x2E10B981),
    grammarBannerBg = Color(0xFF0A211B),
    grammarAccent = Color(0xFF34D399),
    popupBackground = Color(0xFF12151B),
    isDark = true,
    previewSwatchPrimary = Color(0xFF050506),
    previewSwatchSecondary = Color(0xFF10B981),
  )

  val MidnightCobalt = KeyboardThemePalette(
    id = KeyboardThemeId.MIDNIGHT_COBALT,
    boardBackground = Color(0xFF0E172A),
    boardGradient = Brush.verticalGradient(
      colors = listOf(Color(0xFF121D35), Color(0xFF0B1222))
    ),
    toolbarBackground = Color(0xFF15223D),
    toolbarDivider = Color(0xFF25375D),
    keyBackground = Color(0xFF1E2D4C),
    keyBottomShadow = Color(0xFF080E1C),
    keyPressedBackground = Color(0xFF2C406B),
    specialKeyBackground = Color(0xFF16223B),
    specialKeyPressedBackground = Color(0xFF233457),
    keyText = Color(0xFFF1F5F9),
    keyHintText = Color(0xFF93B0D8),
    keyBorder = Color(0xFF2D4168),
    accentColor = Color(0xFF6366F1),
    onAccentColor = Color(0xFFFFFFFF),
    suggestionChipBg = Color(0xFF1B2945),
    suggestionHighlightBg = Color(0x386366F1),
    grammarBannerBg = Color(0xFF1A254B),
    grammarAccent = Color(0xFFA5B4FC),
    popupBackground = Color(0xFF1A2742),
    isDark = true,
    previewSwatchPrimary = Color(0xFF121D35),
    previewSwatchSecondary = Color(0xFF6366F1),
  )

  val WarmEspresso = KeyboardThemePalette(
    id = KeyboardThemeId.WARM_ESPRESSO,
    boardBackground = Color(0xFF1A1614),
    boardGradient = Brush.verticalGradient(
      colors = listOf(Color(0xFF211C19), Color(0xFF161311))
    ),
    toolbarBackground = Color(0xFF241F1C),
    toolbarDivider = Color(0xFF39302B),
    keyBackground = Color(0xFF302925),
    keyBottomShadow = Color(0xFF0F0C0A),
    keyPressedBackground = Color(0xFF473D37),
    specialKeyBackground = Color(0xFF231E1B),
    specialKeyPressedBackground = Color(0xFF352D28),
    keyText = Color(0xFFFAF5F0),
    keyHintText = Color(0xFFB8A99E),
    keyBorder = Color(0xFF423832),
    accentColor = Color(0xFFF59E0B),
    onAccentColor = Color(0xFF1C1302),
    suggestionChipBg = Color(0xFF2C2521),
    suggestionHighlightBg = Color(0x33F59E0B),
    grammarBannerBg = Color(0xFF2D2318),
    grammarAccent = Color(0xFFFBBF24),
    popupBackground = Color(0xFF2A231F),
    isDark = true,
    previewSwatchPrimary = Color(0xFF211C19),
    previewSwatchSecondary = Color(0xFFF59E0B),
  )

  val SoftRose = KeyboardThemePalette(
    id = KeyboardThemeId.SOFT_ROSE,
    boardBackground = Color(0xFFF6EEF2),
    boardGradient = Brush.verticalGradient(
      colors = listOf(Color(0xFFFAF3F6), Color(0xFFF0E4EA))
    ),
    toolbarBackground = Color(0xFFFDF9FB),
    toolbarDivider = Color(0xFFE5D2DC),
    keyBackground = Color(0xFFFFFFFF),
    keyBottomShadow = Color(0xFFD4BAC7),
    keyPressedBackground = Color(0xFFF2DCE6),
    specialKeyBackground = Color(0xFFEAD7E0),
    specialKeyPressedBackground = Color(0xFFD8BECC),
    keyText = Color(0xFF2A1420),
    keyHintText = Color(0xFF8C6378),
    keyBorder = Color(0xFFE8D5DF),
    accentColor = Color(0xFFE11D48),
    onAccentColor = Color(0xFFFFFFFF),
    suggestionChipBg = Color(0xFFF3E6EC),
    suggestionHighlightBg = Color(0x21E11D48),
    grammarBannerBg = Color(0xFFFCE7F3),
    grammarAccent = Color(0xFFBE123C),
    popupBackground = Color(0xFFFFFFFF),
    isDark = false,
    previewSwatchPrimary = Color(0xFFFAF3F6),
    previewSwatchSecondary = Color(0xFFE11D48),
  )

  fun paletteFor(id: KeyboardThemeId): KeyboardThemePalette = when (id) {
    KeyboardThemeId.CARBON_PRO -> CarbonPro
    KeyboardThemeId.STUDIO_LIGHT -> StudioLight
    KeyboardThemeId.AMOLED_OBSIDIAN -> AmoledObsidian
    KeyboardThemeId.MIDNIGHT_COBALT -> MidnightCobalt
    KeyboardThemeId.WARM_ESPRESSO -> WarmEspresso
    KeyboardThemeId.SOFT_ROSE -> SoftRose
  }

  fun paletteForSurface(id: KeyboardThemeId, hasMediaBackground: Boolean): KeyboardThemePalette {
    val base = paletteFor(id)
    if (!hasMediaBackground) return base
    // Over custom photos or videos, use crisp translucent dark/light keycaps for legibility
    return base.copy(
      boardBackground = Color.Transparent,
      boardGradient = Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)),
      toolbarBackground = if (base.isDark) Color(0x9912161E) else Color(0xBAFFFFFF),
      toolbarDivider = Color.White.copy(alpha = 0.14f),
      keyBackground = if (base.isDark) Color(0xC21F2530) else Color(0xD8FFFFFF),
      keyBottomShadow = if (base.isDark) Color(0xCC090B0F) else Color(0xB394A3B8),
      keyPressedBackground = if (base.isDark) Color(0xE0364052) else Color(0xF0DCE4EF),
      specialKeyBackground = if (base.isDark) Color(0xB3151922) else Color(0xCCE2E8F0),
      specialKeyPressedBackground = if (base.isDark) Color(0xD9272F3F) else Color(0xE8CBD5E1),
      keyBorder = if (base.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.10f),
      suggestionChipBg = if (base.isDark) Color(0x991E242E) else Color(0xCCFFFFFF),
      grammarBannerBg = if (base.isDark) Color(0xCC161E2C) else Color(0xE6F1F5F9),
    )
  }
}
