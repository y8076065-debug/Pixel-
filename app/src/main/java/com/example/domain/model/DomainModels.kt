package com.example.domain.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Hiking
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

@Serializable
enum class ClassificationKind(val displayName: String) {
  PRODUCTIVE("Productive"),
  LEISURE("Leisure"),
  EXERCISE("Exercise"),
  PERSONAL_CARE("Personal care"),
  OTHER("Other"),
}

@Serializable
enum class RecurrenceType(val label: String) {
  ONE_TIME("One-time"),
  DAILY("Daily"),
  WEEKDAYS("Weekdays"),
  CUSTOM_DATES("Custom dates"),
}

@Serializable
enum class TimerMode(val label: String) {
  COUNTDOWN("Countdown"),
  STOPWATCH("Stopwatch"),
}

@Serializable
enum class SessionStatus {
  RUNNING,
  PAUSED,
  COMPLETED,
  CANCELLED,
}

@Serializable
enum class MoodType(val label: String, val emoji: String) {
  CALM("Calm", "☁️"),
  HAPPY("Happy", "☀️"),
  FOCUSED("Focused", "✨"),
  GRATEFUL("Grateful", "🌸"),
  TIRED("Tired", "🌙"),
  UNHURRIED("Unhurried", "🍵"),
}

@Serializable
enum class ThemeMode(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark"),
}

@Serializable
enum class DesignMode(
  val title: String,
  val tagline: String,
  val forcesDark: Boolean = false,
  val cornerRadiusDp: Int = 22,
) {
  COZY_PASTEL(
    title = "Cozy Pastel",
    tagline = "Warm ivory, gentle pastel cards",
    cornerRadiusDp = 24,
  ),
  LIQUID_GLASS(
    title = "Liquid Glass",
    tagline = "Translucent iOS glass & refraction",
    cornerRadiusDp = 26,
  ),
  SOFT_MINIMAL(
    title = "Soft Minimal",
    tagline = "Clean, airy & spacious calm",
    cornerRadiusDp = 20,
  ),
  MIDNIGHT(
    title = "Midnight",
    tagline = "Deep charcoal & luminous accents",
    forcesDark = true,
    cornerRadiusDp = 22,
  ),
  PAPER_JOURNAL(
    title = "Paper & Journal",
    tagline = "Warm notebook paper & ink",
    cornerRadiusDp = 16,
  ),
  AURORA(
    title = "Aurora",
    tagline = "Atmospheric gradients & soft glow",
    cornerRadiusDp = 24,
  ),
  NEO_MINIMAL(
    title = "Neo Minimal",
    tagline = "Crisp monochromatic geometry",
    cornerRadiusDp = 14,
  ),
  CLASSIC_IOS(
    title = "Classic iOS",
    tagline = "Grouped inset cards & clarity",
    cornerRadiusDp = 18,
  ),
}

@Serializable
enum class PastelPaletteTheme(
  val title: String,
  val subtitle: String,
  val primaryHex: Long,
  val secondaryHex: Long,
  val tertiaryHex: Long,
  val backgroundLightHex: Long,
  val surfaceLightHex: Long,
  val backgroundDarkHex: Long,
  val surfaceDarkHex: Long,
) {
  COZY_PASTEL(
    title = "Lavender & Cream",
    subtitle = "Warm ivory, lavender & blush",
    primaryHex = 0xFFBDA8E8,
    secondaryHex = 0xFFF0BFD2,
    tertiaryHex = 0xFFF3D49B,
    backgroundLightHex = 0xFFFFF8F0,
    surfaceLightHex = 0xFFFFF3E4,
    backgroundDarkHex = 0xFF1F1A26,
    surfaceDarkHex = 0xFF2B2434,
  ),
  PEACH_BLOSSOM(
    title = "Peach Blossom",
    subtitle = "Soft peach, rosewater & butter",
    primaryHex = 0xFFF2B99E,
    secondaryHex = 0xFFF0BFD2,
    tertiaryHex = 0xFFF3D49B,
    backgroundLightHex = 0xFFFFF9F4,
    surfaceLightHex = 0xFFFFF0E5,
    backgroundDarkHex = 0xFF241B1E,
    surfaceDarkHex = 0xFF32252A,
  ),
  POWDER_SKY(
    title = "Powder Sky",
    subtitle = "Calm sky blue, lavender & cream",
    primaryHex = 0xFFB6D2EF,
    secondaryHex = 0xFFBDA8E8,
    tertiaryHex = 0xFFF2B99E,
    backgroundLightHex = 0xFFFBF9F5,
    surfaceLightHex = 0xFFF3F6FA,
    backgroundDarkHex = 0xFF1A1F28,
    surfaceDarkHex = 0xFF252B37,
  ),
  BUTTER_NOTEBOOK(
    title = "Butter Notebook",
    subtitle = "Honey butter, peach & soft lilac",
    primaryHex = 0xFFF3D49B,
    secondaryHex = 0xFFF2B99E,
    tertiaryHex = 0xFFBDA8E8,
    backgroundLightHex = 0xFFFFFAF0,
    surfaceLightHex = 0xFFFFF3E4,
    backgroundDarkHex = 0xFF221D1A,
    surfaceDarkHex = 0xFF2F2823,
  ),
  MIDNIGHT_ELECTRIC(
    title = "Midnight Electric",
    subtitle = "Deep slate with crisp periwinkle",
    primaryHex = 0xFF7DA8F5,
    secondaryHex = 0xFFB8A6F0,
    tertiaryHex = 0xFF9ACCF2,
    backgroundLightHex = 0xFFF4F7FC,
    surfaceLightHex = 0xFFFFFFFF,
    backgroundDarkHex = 0xFF111520,
    surfaceDarkHex = 0xFF1B2132,
  ),
  PAPER_BEIGE(
    title = "Warm Beige Journal",
    subtitle = "Parchment, sepia blush & honey",
    primaryHex = 0xFFD9AE8E,
    secondaryHex = 0xFFE5C4B5,
    tertiaryHex = 0xFFEAD29C,
    backgroundLightHex = 0xFFFAF4E8,
    surfaceLightHex = 0xFFFFFBF2,
    backgroundDarkHex = 0xFF211C17,
    surfaceDarkHex = 0xFF2D2620,
  ),
  IVORY_MINIMAL(
    title = "Pure Ivory",
    subtitle = "Soft ivory & quiet slate",
    primaryHex = 0xFFB8B3C4,
    secondaryHex = 0xFFD8D2DF,
    tertiaryHex = 0xFFE8DCCB,
    backgroundLightHex = 0xFFFCFBF8,
    surfaceLightHex = 0xFFFFFFFF,
    backgroundDarkHex = 0xFF18181B,
    surfaceDarkHex = 0xFF232328,
  ),
}

@Serializable
enum class FontPersonality(val title: String, val subtitle: String) {
  EDITORIAL("Editorial", "Warm Fraunces headings + Jakarta body"),
  MODERN_SANS("Modern Sans", "Clean geometric Inter throughout"),
  ROUNDED_SANS("Rounded Sans", "Friendly & approachable Nunito"),
  ELEGANT_SERIF("Elegant Serif", "Refined Playfair Display + soft sans"),
  MINIMAL("Minimal", "Crisp Plus Jakarta Sans clarity"),
  HANDWRITTEN("Handwritten / Journal", "Expressive Caveat titles + warm sans"),
  MONOSPACED("Monospaced", "Precise JetBrains Mono craft"),
}

@Serializable
enum class FontWeightBias(val label: String) {
  LIGHT("Light"),
  REGULAR("Regular"),
  MEDIUM("Medium"),
  SEMIBOLD("Bold"),
}

@Serializable
enum class ClockStyle(val title: String) {
  MINIMAL_DIGITAL("Minimal Digital"),
  LARGE_EDITORIAL("Large Editorial"),
  ELEGANT_SERIF("Elegant Serif"),
  COMPACT("Compact"),
  FLIP_INSPIRED("Flip Clock"),
  ANALOG_WIDGET("Analog Face"),
  DATE_TIME_COMBO("Date & Time Pill"),
}

@Serializable
enum class DateFormatStyle(val title: String, val pattern: String) {
  FULL_DAY_MONTH("Monday, December 7", "EEEE, MMMM d"),
  SHORT_MONTH_DAY("Dec 7, 2026", "MMM d, yyyy"),
  WEEKDAY_SHORT("Mon • Dec 7", "EEE • MMM d"),
  NUMERIC_ISO("2026-12-07", "yyyy-MM-dd"),
}

@Serializable
enum class HomeLayoutPreset(val title: String, val subtitle: String) {
  BALANCED("Balanced Journal", "Clock, summary, actions & checklist"),
  FOCUS_FIRST("Focus First", "Actions & checklist on top, summary below"),
  JOURNAL_COZY("Cozy Editorial", "Spacious hero clock & relaxed pacing"),
  COMPACT_LIST("Compact Flow", "Dense checklist with minimal summary"),
}

@Serializable
enum class DashboardDensity(val label: String) {
  SPACIOUS("Spacious"),
  COMPACT("Compact"),
}

@Serializable
enum class CardStyleOption(val label: String) {
  AUTO("Match Mode"),
  SOFT_FILLED("Soft Filled"),
  GLASS_PANEL("Translucent Glass"),
  OUTLINED("Crisp Outlined"),
  ELEVATED_PAPER("Elevated Paper"),
}

@Serializable
enum class ClockPlacement(val label: String) {
  TOP_HERO("Top Hero"),
  HEADER_INLINE("Header Inline"),
  HIDDEN("Hidden"),
}

@Serializable
enum class SummaryStyle(val label: String) {
  FULL_CARDS("Full Cards"),
  COMPACT_PILLS("Compact Pills"),
  MINIMAL_LINE("Minimal Line"),
}

@Serializable
enum class HomeSection(val label: String) {
  CLOCK_GREETING("Clock & Greeting"),
  SUMMARY("Daily Summary"),
  QUICK_ACTIONS("Quick Actions"),
  CHECKLIST("Today's Checklist"),
  QUICK_HISTORY("Quick Activities"),
}

@Serializable
enum class AnimationSpeed(val label: String, val durationScale: Float) {
  GENTLE("Gentle", 1.0f),
  SNAPPY("Snappy", 0.65f),
  REDUCED("Minimal", 0.15f),
}

@Serializable
data class ColorCustomization(
  val customAccentHex: Long? = null,
  val customBackgroundHex: Long? = null,
  val customCardHex: Long? = null,
  val customPrimaryTextHex: Long? = null,
  val customSecondaryTextHex: Long? = null,
  val useGradientBackground: Boolean = false,
  val customGradientEndHex: Long? = null,
)

@Serializable
data class TypographyConfig(
  val fontPersonality: FontPersonality = FontPersonality.EDITORIAL,
  val headingScale: Float = 1.0f,
  val bodyScale: Float = 1.0f,
  val smallScale: Float = 1.0f,
  val weightBias: FontWeightBias = FontWeightBias.REGULAR,
  val letterSpacingEm: Float = 0.0f,
  val lineHeightMultiplier: Float = 1.0f,
)

@Serializable
data class ClockConfig(
  val clockStyle: ClockStyle = ClockStyle.MINIMAL_DIGITAL,
  val showSeconds: Boolean = false,
  val showDate: Boolean = true,
  val dateFormatStyle: DateFormatStyle = DateFormatStyle.FULL_DAY_MONTH,
  val showHomeClock: Boolean = true,
)

@Serializable
data class HomeLayoutConfig(
  val layoutPreset: HomeLayoutPreset = HomeLayoutPreset.BALANCED,
  val density: DashboardDensity = DashboardDensity.SPACIOUS,
  val cardStyle: CardStyleOption = CardStyleOption.AUTO,
  val clockPlacement: ClockPlacement = ClockPlacement.TOP_HERO,
  val customGreeting: String = "",
  val summaryStyle: SummaryStyle = SummaryStyle.FULL_CARDS,
  val summaryExpanded: Boolean = true,
  val widgetTintHex: Long? = null,
  val sectionOrder: List<HomeSection> = HomeSection.entries.toList(),
  val hiddenSections: Set<HomeSection> = emptySet(),
)

@Serializable
data class AnimationConfig(
  val speed: AnimationSpeed = AnimationSpeed.GENTLE,
  val cardEntranceAnimations: Boolean = true,
  val microInteractions: Boolean = true,
  val respectSystemReducedMotion: Boolean = true,
)

@Serializable
data class CustomSavedTheme(
  val id: String,
  val name: String,
  val designMode: DesignMode,
  val themeMode: ThemeMode,
  val paletteTheme: PastelPaletteTheme,
  val colorCustomization: ColorCustomization,
  val typographyConfig: TypographyConfig,
  val cardStyle: CardStyleOption = CardStyleOption.AUTO,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
enum class WeekStartDay(val label: String) {
  MONDAY("Monday"),
  SUNDAY("Sunday"),
}

data class PastelSwatch(val name: String, val hex: String, val color: Color)

object PastelSwatches {
  val all =
    listOf(
      PastelSwatch("Lavender", "#BDA8E8", Color(0xFFBDA8E8)),
      PastelSwatch("Blush Pink", "#F0BFD2", Color(0xFFF0BFD2)),
      PastelSwatch("Butter Yellow", "#F3D49B", Color(0xFFF3D49B)),
      PastelSwatch("Peach", "#F2B99E", Color(0xFFF2B99E)),
      PastelSwatch("Powder Blue", "#B6D2EF", Color(0xFFB6D2EF)),
      PastelSwatch("Warm Cream", "#F6E2C8", Color(0xFFF6E2C8)),
      PastelSwatch("Soft Lilac", "#D6C5F0", Color(0xFFD6C5F0)),
      PastelSwatch("Rosewater", "#F5CCD9", Color(0xFFF5CCD9)),
      PastelSwatch("Apricot", "#F7C8B0", Color(0xFFF7C8B0)),
      PastelSwatch("Sky Mist", "#C7DDF4", Color(0xFFC7DDF4)),
    )

  val customColorOptions =
    listOf(
      0xFFBDA8E8L,
      0xFFF0BFD2L,
      0xFFF3D49BL,
      0xFFF2B99EL,
      0xFFB6D2EFL,
      0xFF7DA8F5L,
      0xFFD9AE8EL,
      0xFFFFF8F0L,
      0xFFFAF4E8L,
      0xFFFFFFFFL,
      0xFF1F1A26L,
      0xFF111520L,
      0xFF352D40L,
      0xFF6B5F7AL,
      0xFFF6EFE6L,
    )

  fun parseColor(hex: String, fallback: Color = Color(0xFFBDA8E8)): Color {
    return try {
      val clean = hex.removePrefix("#")
      val value = clean.toLong(16)
      if (clean.length == 6) {
        Color(0xFF000000L or value)
      } else {
        Color(value)
      }
    } catch (_: Exception) {
      fallback
    }
  }
}

enum class ActivityIcon(val key: String, val label: String, val icon: ImageVector) {
  BOOK("book", "Reading", Icons.Outlined.AutoStories),
  LAPTOP("laptop", "Work", Icons.Outlined.LaptopMac),
  CODE("code", "Learning", Icons.Outlined.Code),
  FITNESS("fitness", "Fitness", Icons.Outlined.FitnessCenter),
  GAMING("gaming", "Gaming", Icons.Outlined.SportsEsports),
  MINDFUL("mindful", "Personal", Icons.Outlined.SelfImprovement),
  CAFE("cafe", "Leisure", Icons.Outlined.LocalCafe),
  PALETTE("palette", "Creative", Icons.Outlined.Palette),
  MUSIC("music", "Music", Icons.Outlined.MusicNote),
  JOURNAL("journal", "Writing", Icons.Outlined.EditNote),
  SUN("sun", "Morning", Icons.Outlined.WbSunny),
  MOON("moon", "Evening", Icons.Outlined.Bedtime),
  HIKE("hike", "Walk", Icons.Outlined.Hiking),
  COOK("cook", "Meals", Icons.Outlined.Restaurant),
  SHOP("shop", "Errands", Icons.Outlined.ShoppingBag),
  BRUSH("brush", "Art", Icons.Outlined.Brush),
  CAMERA("camera", "Photo", Icons.Outlined.CameraAlt),
  TIMER("timer", "Focus", Icons.Outlined.Timer);

  companion object {
    fun fromKey(key: String): ActivityIcon {
      return entries.firstOrNull { it.key == key } ?: TIMER
    }
  }
}

@Serializable
data class UserPreferences(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val designMode: DesignMode = DesignMode.COZY_PASTEL,
  val paletteTheme: PastelPaletteTheme = PastelPaletteTheme.COZY_PASTEL,
  val colorCustomization: ColorCustomization = ColorCustomization(),
  val typographyConfig: TypographyConfig = TypographyConfig(),
  val clockConfig: ClockConfig = ClockConfig(),
  val homeLayoutConfig: HomeLayoutConfig = HomeLayoutConfig(),
  val animationConfig: AnimationConfig = AnimationConfig(),
  val notificationsEnabled: Boolean = true,
  val timerCompletionSound: Boolean = true,
  val timerVibration: Boolean = true,
  val defaultTimerMode: TimerMode = TimerMode.COUNTDOWN,
  val defaultTaskDurationMinutes: Int = 25,
  val defaultBreakMinutes: Int = 5,
  val weekStartDay: WeekStartDay = WeekStartDay.MONDAY,
  val use24HourFormat: Boolean = false,
  val hasCompletedOnboarding: Boolean = false,
  val hasSeenNotificationPrompt: Boolean = false,
  val dashboardWidgets: List<DashboardWidgetConfig> = DefaultDashboardWidgets.defaults,
  val reminderPreferences: ReminderPreferences = ReminderPreferences(),
  val featurePreferences: LifeOsFeaturePreferences = LifeOsFeaturePreferences(),
)
