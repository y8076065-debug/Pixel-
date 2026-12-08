package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.AnimationSpeed
import com.example.domain.model.CardStyleOption
import com.example.domain.model.ClockConfig
import com.example.domain.model.DashboardDensity
import com.example.domain.model.DesignMode
import com.example.domain.model.HomeLayoutConfig
import com.example.domain.model.ThemeMode
import com.example.domain.model.TypographyConfig
import com.example.domain.model.UserPreferences

@Immutable
data class LittleDaysDesignTokens(
  val designMode: DesignMode,
  val isDark: Boolean,
  val effectiveCardStyle: CardStyleOption,
  val density: DashboardDensity,
  val cardCornerRadius: Dp,
  val buttonCornerRadius: Dp,
  val pillCornerRadius: Dp,
  val cardPadding: Dp,
  val sectionSpacing: Dp,
  val backgroundStart: Color,
  val backgroundEnd: Color,
  val useGradientBackground: Boolean,
  val auroraOrb1: Color,
  val auroraOrb2: Color,
  val auroraOrb3: Color,
  val cardFill: Color,
  val cardBorder: Color,
  val glassHighlightTopLeft: Color,
  val glassHighlightBottomRight: Color,
  val cardShadowElevation: Dp,
  val cardBorderWidth: Dp,
  val navBarContainerColor: Color,
  val navBarBorderColor: Color,
  val isFloatingNavBar: Boolean,
  val navIndicatorColor: Color,
  val buttonPrimaryBg: Color,
  val buttonPrimaryFg: Color,
  val buttonTonalBg: Color,
  val accent: Color,
  val secondaryAccent: Color,
  val tertiaryAccent: Color,
  val primaryText: Color,
  val secondaryText: Color,
  val paperMarginLineColor: Color,
  val paperRuledLineColor: Color,
  val animationSpeed: AnimationSpeed,
  val effectiveAnimationScale: Float,
  val enableCardEntrance: Boolean,
  val enableMicroInteractions: Boolean,
  val headingFontFamily: FontFamily,
  val bodyFontFamily: FontFamily,
  val clockConfig: ClockConfig,
  val use24HourFormat: Boolean,
  val homeLayoutConfig: HomeLayoutConfig,
  val typographyConfig: TypographyConfig,
)

val LocalDesignTokens =
  staticCompositionLocalOf {
    resolveDesignTokens(
      prefs = UserPreferences(),
      systemIsDark = false,
      systemAnimatorScale = 1f,
    )
  }

fun resolveDesignTokens(
  prefs: UserPreferences,
  systemIsDark: Boolean,
  systemAnimatorScale: Float = 1f,
): LittleDaysDesignTokens {
  val mode = prefs.designMode
  val palette = prefs.paletteTheme
  val custom = prefs.colorCustomization
  val layout = prefs.homeLayoutConfig
  val anim = prefs.animationConfig

  val isDark =
    when {
      mode.forcesDark -> true
      prefs.themeMode == ThemeMode.DARK -> true
      prefs.themeMode == ThemeMode.LIGHT -> false
      else -> systemIsDark
    }

  val baseAccent =
    custom.customAccentHex?.let { Color(it) }
      ?: when (mode) {
        DesignMode.MIDNIGHT -> Color(0xFF7DA8F5)
        DesignMode.NEO_MINIMAL -> if (isDark) Color(0xFFD6D6DE) else Color(0xFF3E3E48)
        DesignMode.CLASSIC_IOS -> Color(0xFF6B8AE8)
        DesignMode.PAPER_JOURNAL -> Color(palette.primaryHex).let { lerp(it, Color(0xFFD9AE8E), 0.35f) }
        else -> Color(palette.primaryHex)
      }

  val secondaryAccent =
    when (mode) {
      DesignMode.NEO_MINIMAL -> if (isDark) Color(0xFF8C8C98) else Color(0xFF7A7A86)
      DesignMode.MIDNIGHT -> Color(0xFFB8A6F0)
      else -> Color(palette.secondaryHex)
    }

  val tertiaryAccent =
    when (mode) {
      DesignMode.NEO_MINIMAL -> if (isDark) Color(0xFF62626E) else Color(0xFFA8A8B2)
      DesignMode.MIDNIGHT -> Color(0xFF9ACCF2)
      else -> Color(palette.tertiaryHex)
    }

  val defaultBg =
    if (isDark) {
      when (mode) {
        DesignMode.MIDNIGHT -> Color(0xFF0E121B)
        DesignMode.LIQUID_GLASS -> Color(0xFF151824)
        DesignMode.AURORA -> Color(0xFF131629)
        DesignMode.NEO_MINIMAL -> Color(0xFF121215)
        DesignMode.CLASSIC_IOS -> Color(0xFF0F1014)
        DesignMode.PAPER_JOURNAL -> Color(0xFF1F1A15)
        else -> Color(palette.backgroundDarkHex)
      }
    } else {
      when (mode) {
        DesignMode.LIQUID_GLASS -> Color(0xFFF3F4FA)
        DesignMode.SOFT_MINIMAL -> Color(0xFFFCFBF8)
        DesignMode.PAPER_JOURNAL -> Color(0xFFFAF3E6)
        DesignMode.AURORA -> Color(0xFFF4F2FA)
        DesignMode.NEO_MINIMAL -> Color(0xFFF6F6F7)
        DesignMode.CLASSIC_IOS -> Color(0xFFF2F2F7)
        else -> Color(palette.backgroundLightHex)
      }
    }

  val backgroundStart = custom.customBackgroundHex?.let { Color(it) } ?: defaultBg
  val isBgActuallyDark = backgroundStart.luminance() < 0.35f

  val defaultBgEnd =
    when {
      custom.customGradientEndHex != null -> Color(custom.customGradientEndHex)
      mode == DesignMode.AURORA ->
        if (isBgActuallyDark) lerp(backgroundStart, baseAccent, 0.22f)
        else lerp(backgroundStart, secondaryAccent, 0.24f)
      mode == DesignMode.LIQUID_GLASS ->
        if (isBgActuallyDark) lerp(backgroundStart, tertiaryAccent, 0.16f)
        else lerp(backgroundStart, baseAccent, 0.14f)
      else ->
        if (isBgActuallyDark) lerp(backgroundStart, baseAccent, 0.14f)
        else lerp(backgroundStart, secondaryAccent, 0.18f)
    }

  val useGradient = custom.useGradientBackground || mode == DesignMode.AURORA || mode == DesignMode.LIQUID_GLASS

  val defaultCardFill =
    if (isBgActuallyDark) {
      when (mode) {
        DesignMode.LIQUID_GLASS -> Color(0xFF262B3D).copy(alpha = 0.60f)
        DesignMode.AURORA -> Color(0xFF21263B).copy(alpha = 0.72f)
        DesignMode.MIDNIGHT -> Color(0xFF191F2E)
        DesignMode.NEO_MINIMAL -> Color(0xFF1B1B20)
        DesignMode.CLASSIC_IOS -> Color(0xFF1C1E26)
        DesignMode.PAPER_JOURNAL -> Color(0xFF2A241D)
        else -> Color(palette.surfaceDarkHex)
      }
    } else {
      when (mode) {
        DesignMode.LIQUID_GLASS -> Color.White.copy(alpha = 0.66f)
        DesignMode.AURORA -> Color.White.copy(alpha = 0.76f)
        DesignMode.SOFT_MINIMAL -> Color(0xFFFFFFFF)
        DesignMode.PAPER_JOURNAL -> Color(0xFFFFFCF3)
        DesignMode.NEO_MINIMAL -> Color(0xFFFFFFFF)
        DesignMode.CLASSIC_IOS -> Color(0xFFFFFFFF)
        else -> WarmPaper
      }
    }

  val cardFill =
    custom.customCardHex?.let { c ->
      val col = Color(c)
      if (mode == DesignMode.LIQUID_GLASS) col.copy(alpha = 0.68f) else col
    } ?: defaultCardFill

  val defaultPrimaryText =
    if (isBgActuallyDark) Color(0xFFF5F3F7)
    else when (mode) {
      DesignMode.NEO_MINIMAL, DesignMode.CLASSIC_IOS -> Color(0xFF1B1C22)
      DesignMode.PAPER_JOURNAL -> Color(0xFF332922)
      else -> DeepPlum
    }

  val defaultSecondaryText =
    if (isBgActuallyDark) Color(0xFFB4B2C4)
    else when (mode) {
      DesignMode.NEO_MINIMAL, DesignMode.CLASSIC_IOS -> Color(0xFF60626E)
      DesignMode.PAPER_JOURNAL -> Color(0xFF726255)
      else -> MutedPlum
    }

  val primaryText = custom.customPrimaryTextHex?.let { Color(it) } ?: defaultPrimaryText
  val secondaryText = custom.customSecondaryTextHex?.let { Color(it) } ?: defaultSecondaryText

  val effectiveCardStyle =
    if (layout.cardStyle != CardStyleOption.AUTO) layout.cardStyle
    else when (mode) {
      DesignMode.LIQUID_GLASS, DesignMode.AURORA -> CardStyleOption.GLASS_PANEL
      DesignMode.NEO_MINIMAL -> CardStyleOption.OUTLINED
      DesignMode.PAPER_JOURNAL -> CardStyleOption.ELEVATED_PAPER
      else -> CardStyleOption.SOFT_FILLED
    }

  val radiusDp =
    when (mode) {
      DesignMode.LIQUID_GLASS -> 26.dp
      DesignMode.COZY_PASTEL -> 24.dp
      DesignMode.AURORA -> 24.dp
      DesignMode.MIDNIGHT -> 22.dp
      DesignMode.SOFT_MINIMAL -> 20.dp
      DesignMode.CLASSIC_IOS -> 18.dp
      DesignMode.PAPER_JOURNAL -> 16.dp
      DesignMode.NEO_MINIMAL -> 14.dp
    }

  val cardBorder =
    when {
      effectiveCardStyle == CardStyleOption.GLASS_PANEL ->
        if (isBgActuallyDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.72f)
      mode == DesignMode.NEO_MINIMAL ->
        if (isBgActuallyDark) Color(0xFF33333D) else Color(0xFFD5D5DC)
      mode == DesignMode.PAPER_JOURNAL ->
        if (isBgActuallyDark) Color(0xFF473C32) else Color(0xFFE4D8C5)
      isBgActuallyDark -> SoftBorderDark
      else -> SoftBorderLight
    }

  val isFloatingNav =
    mode == DesignMode.LIQUID_GLASS || mode == DesignMode.AURORA || mode == DesignMode.SOFT_MINIMAL

  val navBg =
    when {
      mode == DesignMode.LIQUID_GLASS ->
        if (isBgActuallyDark) Color(0xFF222739).copy(alpha = 0.78f) else Color.White.copy(alpha = 0.76f)
      mode == DesignMode.AURORA ->
        if (isBgActuallyDark) Color(0xFF1C2136).copy(alpha = 0.86f) else Color.White.copy(alpha = 0.84f)
      mode == DesignMode.CLASSIC_IOS ->
        if (isBgActuallyDark) Color(0xFF17181E).copy(alpha = 0.94f) else Color(0xFFFBFBFD).copy(alpha = 0.94f)
      else -> cardFill.copy(alpha = if (cardFill.alpha < 0.95f) 0.94f else 1f)
    }

  val effectiveAnimScale =
    if (anim.respectSystemReducedMotion && systemAnimatorScale <= 0.01f) {
      0f
    } else {
      anim.speed.durationScale
    }

  val buttonFg =
    if (baseAccent.luminance() < 0.35f) Color.White else DeepPlum

  val (headingFont, bodyFont) = fontFamiliesForPersonality(prefs.typographyConfig.fontPersonality)
  val isCompact = layout.density == DashboardDensity.COMPACT

  return LittleDaysDesignTokens(
    designMode = mode,
    isDark = isBgActuallyDark,
    effectiveCardStyle = effectiveCardStyle,
    density = layout.density,
    cardCornerRadius = radiusDp,
    buttonCornerRadius = (radiusDp.value - 6f).coerceIn(10f, 22f).dp,
    pillCornerRadius = if (mode == DesignMode.NEO_MINIMAL) 10.dp else 50.dp,
    cardPadding = if (isCompact) 12.dp else 16.dp,
    sectionSpacing = if (isCompact) 10.dp else 14.dp,
    backgroundStart = backgroundStart,
    backgroundEnd = defaultBgEnd,
    useGradientBackground = useGradient,
    auroraOrb1 = baseAccent.copy(alpha = if (isBgActuallyDark) 0.24f else 0.34f),
    auroraOrb2 = secondaryAccent.copy(alpha = if (isBgActuallyDark) 0.20f else 0.30f),
    auroraOrb3 = tertiaryAccent.copy(alpha = if (isBgActuallyDark) 0.16f else 0.26f),
    cardFill = cardFill,
    cardBorder = cardBorder,
    glassHighlightTopLeft =
      if (isBgActuallyDark) Color.White.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.88f),
    glassHighlightBottomRight =
      if (isBgActuallyDark) baseAccent.copy(alpha = 0.14f) else baseAccent.copy(alpha = 0.22f),
    cardShadowElevation =
      when {
        mode == DesignMode.NEO_MINIMAL -> 0.dp
        effectiveCardStyle == CardStyleOption.GLASS_PANEL -> 6.dp
        effectiveCardStyle == CardStyleOption.ELEVATED_PAPER -> 3.dp
        isBgActuallyDark -> 0.dp
        else -> 1.dp
      },
    cardBorderWidth =
      when (effectiveCardStyle) {
        CardStyleOption.OUTLINED -> 1.25.dp
        CardStyleOption.GLASS_PANEL -> 1.dp
        else -> 1.dp
      },
    navBarContainerColor = navBg,
    navBarBorderColor =
      if (mode == DesignMode.LIQUID_GLASS || mode == DesignMode.AURORA) cardBorder else cardBorder.copy(alpha = 0.55f),
    isFloatingNavBar = isFloatingNav,
    navIndicatorColor = baseAccent.copy(alpha = if (isBgActuallyDark) 0.32f else 0.36f),
    buttonPrimaryBg = baseAccent,
    buttonPrimaryFg = buttonFg,
    buttonTonalBg = baseAccent.copy(alpha = if (isBgActuallyDark) 0.24f else 0.22f),
    accent = baseAccent,
    secondaryAccent = secondaryAccent,
    tertiaryAccent = tertiaryAccent,
    primaryText = primaryText,
    secondaryText = secondaryText,
    paperMarginLineColor = secondaryAccent.copy(alpha = if (isBgActuallyDark) 0.14f else 0.28f),
    paperRuledLineColor = secondaryText.copy(alpha = if (isBgActuallyDark) 0.08f else 0.07f),
    animationSpeed = anim.speed,
    effectiveAnimationScale = effectiveAnimScale,
    enableCardEntrance = anim.cardEntranceAnimations && effectiveAnimScale > 0f,
    enableMicroInteractions = anim.microInteractions && effectiveAnimScale > 0f,
    headingFontFamily = headingFont,
    bodyFontFamily = bodyFont,
    clockConfig = prefs.clockConfig,
    use24HourFormat = prefs.use24HourFormat,
    homeLayoutConfig = layout,
    typographyConfig = prefs.typographyConfig,
  )
}
