package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.DesignMode
import com.example.domain.model.FontPersonality
import com.example.domain.model.FontWeightBias
import com.example.domain.model.TypographyConfig

val FrauncesFontFamily = FontFamily(
  Font(R.font.fraunces, FontWeight.Normal),
  Font(R.font.fraunces, FontWeight.Medium),
  Font(R.font.fraunces, FontWeight.SemiBold),
  Font(R.font.fraunces, FontWeight.Bold),
)

val PlusJakartaFontFamily = FontFamily(
  Font(R.font.plus_jakarta_sans, FontWeight.Normal),
  Font(R.font.plus_jakarta_sans, FontWeight.Medium),
  Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
  Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val InterFontFamily = FontFamily(
  Font(R.font.inter, FontWeight.Normal),
  Font(R.font.inter, FontWeight.Medium),
  Font(R.font.inter, FontWeight.SemiBold),
  Font(R.font.inter, FontWeight.Bold),
)

val NunitoFontFamily = FontFamily(
  Font(R.font.nunito, FontWeight.Normal),
  Font(R.font.nunito, FontWeight.Medium),
  Font(R.font.nunito, FontWeight.SemiBold),
  Font(R.font.nunito, FontWeight.Bold),
)

val PlayfairDisplayFontFamily = FontFamily(
  Font(R.font.playfair_display, FontWeight.Normal),
  Font(R.font.playfair_display, FontWeight.Medium),
  Font(R.font.playfair_display, FontWeight.SemiBold),
  Font(R.font.playfair_display, FontWeight.Bold),
)

val CaveatFontFamily = FontFamily(
  Font(R.font.caveat, FontWeight.Normal),
  Font(R.font.caveat, FontWeight.Medium),
  Font(R.font.caveat, FontWeight.SemiBold),
  Font(R.font.caveat, FontWeight.Bold),
)

val JetBrainsMonoFontFamily = FontFamily(
  Font(R.font.jetbrains_mono, FontWeight.Normal),
  Font(R.font.jetbrains_mono, FontWeight.Medium),
  Font(R.font.jetbrains_mono, FontWeight.SemiBold),
  Font(R.font.jetbrains_mono, FontWeight.Bold),
)

fun fontFamiliesForPersonality(personality: FontPersonality): Pair<FontFamily, FontFamily> {
  return when (personality) {
    FontPersonality.EDITORIAL -> FrauncesFontFamily to PlusJakartaFontFamily
    FontPersonality.MODERN_SANS -> InterFontFamily to InterFontFamily
    FontPersonality.ROUNDED_SANS -> NunitoFontFamily to NunitoFontFamily
    FontPersonality.ELEGANT_SERIF -> PlayfairDisplayFontFamily to PlusJakartaFontFamily
    FontPersonality.MINIMAL -> PlusJakartaFontFamily to PlusJakartaFontFamily
    FontPersonality.HANDWRITTEN -> CaveatFontFamily to NunitoFontFamily
    FontPersonality.MONOSPACED -> JetBrainsMonoFontFamily to JetBrainsMonoFontFamily
  }
}

private fun shiftWeight(base: FontWeight, bias: FontWeightBias): FontWeight {
  val levels = listOf(FontWeight.Light, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)
  val baseIndex = levels.indexOfFirst { it.weight >= base.weight }.let { if (it < 0) 1 else it }
  val delta =
    when (bias) {
      FontWeightBias.LIGHT -> -1
      FontWeightBias.REGULAR -> 0
      FontWeightBias.MEDIUM -> 1
      FontWeightBias.SEMIBOLD -> 2
    }
  return levels[(baseIndex + delta).coerceIn(0, levels.lastIndex)]
}

fun buildLittleDaysTypography(
  config: TypographyConfig = TypographyConfig(),
  designMode: DesignMode = DesignMode.COZY_PASTEL,
): Typography {
  val (headingFamily, bodyFamily) = fontFamiliesForPersonality(config.fontPersonality)
  val hScale = config.headingScale.coerceIn(0.85f, 1.25f)
  val bScale = config.bodyScale.coerceIn(0.85f, 1.25f)
  val sScale = config.smallScale.coerceIn(0.85f, 1.25f)
  val lineMult = config.lineHeightMultiplier.coerceIn(0.88f, 1.35f)
  val modeHeadingBoost =
    when {
      config.fontPersonality == FontPersonality.HANDWRITTEN -> 1.10f
      designMode == DesignMode.NEO_MINIMAL -> 0.96f
      else -> 1.0f
    }
  val modeLetterDelta =
    when (designMode) {
      DesignMode.NEO_MINIMAL -> -0.01f
      DesignMode.CLASSIC_IOS -> -0.005f
      else -> 0f
    }

  fun style(
    family: FontFamily,
    baseWeight: FontWeight,
    baseSizeSp: Float,
    baseLineHeightSp: Float,
    scale: Float,
    baseTrackingSp: Float = 0f,
  ): TextStyle {
    val size = (baseSizeSp * scale).sp
    val lineHeight: TextUnit = (baseLineHeightSp * scale * lineMult).sp
    val tracking = (baseTrackingSp + (config.letterSpacingEm + modeLetterDelta) * baseSizeSp * scale).sp
    return TextStyle(
      fontFamily = family,
      fontWeight = shiftWeight(baseWeight, config.weightBias),
      fontSize = size,
      lineHeight = lineHeight,
      letterSpacing = tracking,
    )
  }

  return Typography(
    displayLarge = style(headingFamily, FontWeight.SemiBold, 36f, 42f, hScale * modeHeadingBoost, -0.5f),
    displayMedium = style(headingFamily, FontWeight.SemiBold, 30f, 36f, hScale * modeHeadingBoost, -0.25f),
    headlineLarge = style(headingFamily, FontWeight.SemiBold, 26f, 32f, hScale * modeHeadingBoost),
    headlineMedium = style(headingFamily, FontWeight.Medium, 22f, 28f, hScale * modeHeadingBoost),
    headlineSmall = style(headingFamily, FontWeight.Medium, 19f, 25f, hScale * modeHeadingBoost),
    titleLarge = style(bodyFamily, FontWeight.SemiBold, 18f, 24f, bScale),
    titleMedium = style(bodyFamily, FontWeight.SemiBold, 16f, 22f, bScale),
    titleSmall = style(bodyFamily, FontWeight.Medium, 14f, 20f, bScale),
    bodyLarge = style(bodyFamily, FontWeight.Normal, 16f, 23f, bScale),
    bodyMedium = style(bodyFamily, FontWeight.Normal, 14f, 20f, bScale),
    bodySmall = style(bodyFamily, FontWeight.Normal, 12f, 16f, sScale),
    labelLarge = style(bodyFamily, FontWeight.SemiBold, 14f, 20f, sScale),
    labelMedium = style(bodyFamily, FontWeight.Medium, 12f, 16f, sScale),
    labelSmall = style(bodyFamily, FontWeight.Medium, 11f, 14f, sScale),
  )
}

val LittleDaysTypography: Typography = buildLittleDaysTypography()
