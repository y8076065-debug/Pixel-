package com.example.ui.theme

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.domain.model.PastelPaletteTheme
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserPreferences

@Immutable
data class LittleDaysAccents(
  val lavender: Color,
  val blush: Color,
  val butter: Color,
  val peach: Color,
  val powderBlue: Color,
  val warmCream: Color,
  val cardBorder: Color,
  val isDark: Boolean,
)

val LocalLittleDaysAccents =
  staticCompositionLocalOf {
    LittleDaysAccents(
      lavender = LavenderPastel,
      blush = BlushPinkPastel,
      butter = ButterYellowPastel,
      peach = PeachPastel,
      powderBlue = PowderBluePastel,
      warmCream = WarmCream,
      cardBorder = SoftBorderLight,
      isDark = false,
    )
  }

val LittleDaysShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Composable
fun LittleDaysTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  paletteTheme: PastelPaletteTheme = PastelPaletteTheme.COZY_PASTEL,
  preferences: UserPreferences? = null,
  content: @Composable () -> Unit,
) {
  val effectivePrefs =
    preferences ?: UserPreferences(themeMode = themeMode, paletteTheme = paletteTheme)
  val systemDark = isSystemInDarkTheme()
  val context = LocalContext.current
  val systemAnimScale =
    remember(context) {
      runCatching {
        Settings.Global.getFloat(
          context.contentResolver,
          Settings.Global.ANIMATOR_DURATION_SCALE,
          1f,
        )
      }
        .getOrDefault(1f)
    }

  val rawTokens =
    remember(effectivePrefs, systemDark, systemAnimScale) {
      resolveDesignTokens(effectivePrefs, systemDark, systemAnimScale)
    }

  val animDurationMs = (280 * rawTokens.effectiveAnimationScale).toInt().coerceAtLeast(0)
  val animBgStart by animateColorAsState(rawTokens.backgroundStart, tween(animDurationMs), label = "bgStart")
  val animBgEnd by animateColorAsState(rawTokens.backgroundEnd, tween(animDurationMs), label = "bgEnd")
  val animAccent by animateColorAsState(rawTokens.accent, tween(animDurationMs), label = "accent")
  val animCardFill by animateColorAsState(rawTokens.cardFill, tween(animDurationMs), label = "cardFill")
  val animPrimaryText by animateColorAsState(rawTokens.primaryText, tween(animDurationMs), label = "primaryText")

  val tokens =
    rawTokens.copy(
      backgroundStart = animBgStart,
      backgroundEnd = animBgEnd,
      accent = animAccent,
      cardFill = animCardFill,
      primaryText = animPrimaryText,
    )

  val isDark = tokens.isDark
  val colorScheme =
    if (isDark) {
      darkColorScheme(
        primary = tokens.accent,
        onPrimary = tokens.buttonPrimaryFg,
        primaryContainer = lerp(tokens.accent, tokens.cardFill.copy(alpha = 1f), 0.65f),
        onPrimaryContainer = tokens.primaryText,
        secondary = tokens.secondaryAccent,
        onSecondary = DeepPlum,
        secondaryContainer = lerp(tokens.secondaryAccent, tokens.cardFill.copy(alpha = 1f), 0.65f),
        onSecondaryContainer = tokens.primaryText,
        tertiary = tokens.tertiaryAccent,
        onTertiary = DeepPlum,
        tertiaryContainer = lerp(tokens.tertiaryAccent, tokens.cardFill.copy(alpha = 1f), 0.65f),
        onTertiaryContainer = tokens.primaryText,
        background = tokens.backgroundStart,
        onBackground = tokens.primaryText,
        surface = tokens.cardFill,
        onSurface = tokens.primaryText,
        surfaceVariant = lerp(tokens.cardFill.copy(alpha = 1f), Color.White, 0.08f),
        onSurfaceVariant = tokens.secondaryText,
        outline = tokens.cardBorder,
        outlineVariant = tokens.cardBorder.copy(alpha = 0.6f),
        error = ErrorRoseDark,
        onError = DeepPlum,
      )
    } else {
      lightColorScheme(
        primary = tokens.accent,
        onPrimary = tokens.buttonPrimaryFg,
        primaryContainer = lerp(tokens.accent, Color.White, 0.55f),
        onPrimaryContainer = tokens.primaryText,
        secondary = tokens.secondaryAccent,
        onSecondary = DeepPlum,
        secondaryContainer = lerp(tokens.secondaryAccent, Color.White, 0.55f),
        onSecondaryContainer = tokens.primaryText,
        tertiary = tokens.tertiaryAccent,
        onTertiary = DeepPlum,
        tertiaryContainer = lerp(tokens.tertiaryAccent, Color.White, 0.55f),
        onTertiaryContainer = tokens.primaryText,
        background = tokens.backgroundStart,
        onBackground = tokens.primaryText,
        surface = tokens.cardFill,
        onSurface = tokens.primaryText,
        surfaceVariant = lerp(tokens.backgroundStart, tokens.accent, 0.09f),
        onSurfaceVariant = tokens.secondaryText,
        outline = tokens.cardBorder,
        outlineVariant = tokens.cardBorder.copy(alpha = 0.7f),
        error = ErrorRoseLight,
        onError = WarmPaper,
      )
    }

  val accents =
    if (isDark) {
      LittleDaysAccents(
        lavender = tokens.accent,
        blush = tokens.secondaryAccent,
        butter = MutedButterDark,
        peach = MutedPeachDark,
        powderBlue = tokens.tertiaryAccent,
        warmCream = tokens.cardFill.copy(alpha = 1f),
        cardBorder = tokens.cardBorder,
        isDark = true,
      )
    } else {
      LittleDaysAccents(
        lavender = tokens.accent,
        blush = tokens.secondaryAccent,
        butter = ButterYellowPastel,
        peach = PeachPastel,
        powderBlue = tokens.tertiaryAccent,
        warmCream = lerp(tokens.backgroundStart, WarmCream, 0.45f),
        cardBorder = tokens.cardBorder,
        isDark = false,
      )
    }

  val dynamicShapes =
    Shapes(
      small = RoundedCornerShape((tokens.cardCornerRadius.value * 0.5f).dp),
      medium = RoundedCornerShape((tokens.cardCornerRadius.value * 0.75f).dp),
      large = RoundedCornerShape(tokens.cardCornerRadius),
      extraLarge = RoundedCornerShape((tokens.cardCornerRadius.value + 6f).dp),
    )

  val dynamicTypography =
    remember(effectivePrefs.typographyConfig, effectivePrefs.designMode) {
      buildLittleDaysTypography(effectivePrefs.typographyConfig, effectivePrefs.designMode)
    }

  CompositionLocalProvider(
    LocalDesignTokens provides tokens,
    LocalLittleDaysAccents provides accents,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = dynamicTypography,
      shapes = dynamicShapes,
      content = content,
    )
  }
}
