package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

data class ExtendedColors(
  val isDark: Boolean,
  val heroStart: Color,
  val heroEnd: Color,
  val heroAccent: Color,
  val heroMuted: Color,
  val okBg: Color,
  val okFg: Color,
  val warnBg: Color,
  val warnFg: Color,
  val badBg: Color,
  val badFg: Color,
  val goldSoft: Color,
  val goldText: Color,
  val goldAccent: Color,
  val outlineSubtle: Color,
)

val LocalExtendedColors =
  staticCompositionLocalOf {
    ExtendedColors(
      isDark = false,
      heroStart = EmeraldHeroDeep,
      heroEnd = EmeraldHeroRich,
      heroAccent = GoldBright,
      heroMuted = HeroMuted,
      okBg = LightOkBg,
      okFg = LightOkFg,
      warnBg = LightWarnBg,
      warnFg = LightWarnFg,
      badBg = LightBadBg,
      badFg = LightBadFg,
      goldSoft = GoldSoftLight,
      goldText = GoldTextLight,
      goldAccent = GoldAccent,
      outlineSubtle = LightOutline,
    )
  }

private val LightColorScheme =
  lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = LightOkBg,
    onPrimaryContainer = EmeraldHeroDeep,
    secondary = GoldAccent,
    onSecondary = Color(0xFF1B1407),
    secondaryContainer = GoldSoftLight,
    onSecondaryContainer = GoldTextLight,
    tertiary = EmeraldHeroRich,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = Color(0xFFE7EDE9),
    onSurfaceVariant = LightMuted,
    outline = LightOutline,
    outlineVariant = LightOutline,
    error = LightBadFg,
    onError = Color.White,
    errorContainer = LightBadBg,
    onErrorContainer = LightBadFg,
  )

private val DarkColorScheme =
  darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkOkBg,
    onPrimaryContainer = DarkOkFg,
    secondary = DarkGoldAccent,
    onSecondary = Color(0xFF1B1407),
    secondaryContainer = DarkGoldSoft,
    onSecondaryContainer = DarkGoldText,
    tertiary = EmeraldHeroRich,
    onTertiary = Color.White,
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMuted,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = DarkBadFg,
    onError = Color(0xFF2B0705),
    errorContainer = DarkBadBg,
    onErrorContainer = DarkBadFg,
  )

val AppShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
  )

@Composable
fun RuangKursusTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  val isDark =
    when (themeMode) {
      ThemeMode.SYSTEM -> isSystemInDarkTheme()
      ThemeMode.DARK -> true
      ThemeMode.LIGHT -> false
    }

  val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
  val extended =
    if (isDark) {
      ExtendedColors(
        isDark = true,
        heroStart = DarkHeroDeep,
        heroEnd = Color(0xFF0E492B),
        heroAccent = GoldBright,
        heroMuted = Color(0xFF8FB09E),
        okBg = DarkOkBg,
        okFg = DarkOkFg,
        warnBg = DarkWarnBg,
        warnFg = DarkWarnFg,
        badBg = DarkBadBg,
        badFg = DarkBadFg,
        goldSoft = DarkGoldSoft,
        goldText = DarkGoldText,
        goldAccent = DarkGoldAccent,
        outlineSubtle = DarkOutline,
      )
    } else {
      ExtendedColors(
        isDark = false,
        heroStart = EmeraldHeroDeep,
        heroEnd = EmeraldHeroRich,
        heroAccent = GoldBright,
        heroMuted = HeroMuted,
        okBg = LightOkBg,
        okFg = LightOkFg,
        warnBg = LightWarnBg,
        warnFg = LightWarnFg,
        badBg = LightBadBg,
        badFg = LightBadFg,
        goldSoft = GoldSoftLight,
        goldText = GoldTextLight,
        goldAccent = GoldAccent,
        outlineSubtle = LightOutline,
      )
    }

  CompositionLocalProvider(LocalExtendedColors provides extended) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppTypography,
      shapes = AppShapes,
      content = content,
    )
  }
}
