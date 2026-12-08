package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AnimationConfig
import com.example.domain.model.ClockConfig
import com.example.domain.model.ColorCustomization
import com.example.domain.model.CustomSavedTheme
import com.example.domain.model.DashboardWidgetConfig
import com.example.domain.model.DefaultDashboardWidgets
import com.example.domain.model.DesignMode
import com.example.domain.model.HomeLayoutConfig
import com.example.domain.model.LifeOsFeaturePreferences
import com.example.domain.model.PastelPaletteTheme
import com.example.domain.model.ReminderPreferences
import com.example.domain.model.ThemeMode
import com.example.domain.model.TimerMode
import com.example.domain.model.TypographyConfig
import com.example.domain.model.UserPreferences
import com.example.domain.model.WeekStartDay
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "little_days_prefs")

@Singleton
class UserPreferencesRepository
@Inject
constructor(@ApplicationContext private val context: Context) {
  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val DESIGN_MODE = stringPreferencesKey("design_mode")
    val PALETTE_THEME = stringPreferencesKey("palette_theme")
    val COLOR_CUSTOM_JSON = stringPreferencesKey("color_custom_json")
    val TYPOGRAPHY_JSON = stringPreferencesKey("typography_json")
    val CLOCK_CONFIG_JSON = stringPreferencesKey("clock_config_json")
    val HOME_LAYOUT_JSON = stringPreferencesKey("home_layout_json")
    val ANIMATION_JSON = stringPreferencesKey("animation_json")
    val SAVED_THEMES_JSON = stringPreferencesKey("saved_themes_json")
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val TIMER_SOUND = booleanPreferencesKey("timer_sound")
    val TIMER_VIBRATION = booleanPreferencesKey("timer_vibration")
    val DEFAULT_TIMER_MODE = stringPreferencesKey("default_timer_mode")
    val DEFAULT_TASK_DURATION = intPreferencesKey("default_task_duration")
    val DEFAULT_BREAK_MINUTES = intPreferencesKey("default_break_minutes")
    val WEEK_START_DAY = stringPreferencesKey("week_start_day")
    val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
    val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
    val HAS_SEEN_NOTIF_PROMPT = booleanPreferencesKey("has_seen_notif_prompt")
    val DASHBOARD_WIDGETS_JSON = stringPreferencesKey("dashboard_widgets_json")
    val REMINDER_PREFS_JSON = stringPreferencesKey("reminder_prefs_json")
    val FEATURE_PREFS_JSON = stringPreferencesKey("feature_prefs_json")
  }

  // Live customization preview override (when non-null, UI immediately previews draft!)
  private val _draftPreview = MutableStateFlow<UserPreferences?>(null)
  val draftPreview: StateFlow<UserPreferences?> = _draftPreview.asStateFlow()

  val persistedPreferences: Flow<UserPreferences> =
    context.dataStore.data.map { prefs ->
      UserPreferences(
        themeMode =
          prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM,
        designMode =
          prefs[Keys.DESIGN_MODE]?.let { runCatching { DesignMode.valueOf(it) }.getOrNull() }
            ?: DesignMode.COZY_PASTEL,
        paletteTheme =
          prefs[Keys.PALETTE_THEME]?.let {
            runCatching { PastelPaletteTheme.valueOf(it) }.getOrNull()
          } ?: PastelPaletteTheme.COZY_PASTEL,
        colorCustomization =
          prefs[Keys.COLOR_CUSTOM_JSON]?.let {
            runCatching { json.decodeFromString<ColorCustomization>(it) }.getOrNull()
          } ?: ColorCustomization(),
        typographyConfig =
          prefs[Keys.TYPOGRAPHY_JSON]?.let {
            runCatching { json.decodeFromString<TypographyConfig>(it) }.getOrNull()
          } ?: TypographyConfig(),
        clockConfig =
          prefs[Keys.CLOCK_CONFIG_JSON]?.let {
            runCatching { json.decodeFromString<ClockConfig>(it) }.getOrNull()
          } ?: ClockConfig(),
        homeLayoutConfig =
          prefs[Keys.HOME_LAYOUT_JSON]?.let {
            runCatching { json.decodeFromString<HomeLayoutConfig>(it) }.getOrNull()
          } ?: HomeLayoutConfig(),
        animationConfig =
          prefs[Keys.ANIMATION_JSON]?.let {
            runCatching { json.decodeFromString<AnimationConfig>(it) }.getOrNull()
          } ?: AnimationConfig(),
        notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
        timerCompletionSound = prefs[Keys.TIMER_SOUND] ?: true,
        timerVibration = prefs[Keys.TIMER_VIBRATION] ?: true,
        defaultTimerMode =
          prefs[Keys.DEFAULT_TIMER_MODE]?.let {
            runCatching { TimerMode.valueOf(it) }.getOrNull()
          } ?: TimerMode.COUNTDOWN,
        defaultTaskDurationMinutes = prefs[Keys.DEFAULT_TASK_DURATION] ?: 25,
        defaultBreakMinutes = prefs[Keys.DEFAULT_BREAK_MINUTES] ?: 5,
        weekStartDay =
          prefs[Keys.WEEK_START_DAY]?.let {
            runCatching { WeekStartDay.valueOf(it) }.getOrNull()
          } ?: WeekStartDay.MONDAY,
        use24HourFormat = prefs[Keys.USE_24_HOUR] ?: false,
        hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
        hasSeenNotificationPrompt = prefs[Keys.HAS_SEEN_NOTIF_PROMPT] ?: false,
        dashboardWidgets =
          prefs[Keys.DASHBOARD_WIDGETS_JSON]?.let { raw ->
            runCatching { json.decodeFromString<List<DashboardWidgetConfig>>(raw) }.getOrNull()
          }?.takeIf { it.isNotEmpty() } ?: DefaultDashboardWidgets.defaults,
        reminderPreferences =
          prefs[Keys.REMINDER_PREFS_JSON]?.let { raw ->
            runCatching { json.decodeFromString<ReminderPreferences>(raw) }.getOrNull()
          } ?: ReminderPreferences(),
        featurePreferences =
          prefs[Keys.FEATURE_PREFS_JSON]?.let { raw ->
            runCatching { json.decodeFromString<LifeOsFeaturePreferences>(raw) }.getOrNull()
          } ?: LifeOsFeaturePreferences(),
      )
    }

  val preferences: Flow<UserPreferences> =
    combine(persistedPreferences, _draftPreview) { persisted, draft -> draft ?: persisted }

  val savedThemes: Flow<List<CustomSavedTheme>> =
    context.dataStore.data.map { prefs ->
      prefs[Keys.SAVED_THEMES_JSON]?.let { raw ->
        runCatching { json.decodeFromString<List<CustomSavedTheme>>(raw) }.getOrNull()
      } ?: defaultStarterStudioThemes()
    }

  fun setDraftPreview(draft: UserPreferences?) {
    _draftPreview.value = draft
  }

  suspend fun applyDraftPreview() {
    val draft = _draftPreview.value ?: return
    restorePreferences(draft)
    _draftPreview.value = null
  }

  fun discardDraftPreview() {
    _draftPreview.value = null
  }

  suspend fun updateThemeMode(mode: ThemeMode) {
    context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun updateDesignMode(mode: DesignMode) {
    context.dataStore.edit { it[Keys.DESIGN_MODE] = mode.name }
  }

  suspend fun updatePaletteTheme(theme: PastelPaletteTheme) {
    context.dataStore.edit { it[Keys.PALETTE_THEME] = theme.name }
  }

  suspend fun updateColorCustomization(config: ColorCustomization) {
    context.dataStore.edit { it[Keys.COLOR_CUSTOM_JSON] = json.encodeToString(config) }
  }

  suspend fun updateTypographyConfig(config: TypographyConfig) {
    context.dataStore.edit { it[Keys.TYPOGRAPHY_JSON] = json.encodeToString(config) }
  }

  suspend fun updateClockConfig(config: ClockConfig) {
    context.dataStore.edit { it[Keys.CLOCK_CONFIG_JSON] = json.encodeToString(config) }
  }

  suspend fun updateHomeLayoutConfig(config: HomeLayoutConfig) {
    context.dataStore.edit { it[Keys.HOME_LAYOUT_JSON] = json.encodeToString(config) }
  }

  suspend fun updateAnimationConfig(config: AnimationConfig) {
    context.dataStore.edit { it[Keys.ANIMATION_JSON] = json.encodeToString(config) }
  }

  suspend fun saveCustomThemes(themes: List<CustomSavedTheme>) {
    context.dataStore.edit { it[Keys.SAVED_THEMES_JSON] = json.encodeToString(themes) }
  }

  suspend fun resetAppearanceDefaults() {
    _draftPreview.value = null
    context.dataStore.edit {
      it[Keys.THEME_MODE] = ThemeMode.SYSTEM.name
      it[Keys.DESIGN_MODE] = DesignMode.COZY_PASTEL.name
      it[Keys.PALETTE_THEME] = PastelPaletteTheme.COZY_PASTEL.name
      it[Keys.COLOR_CUSTOM_JSON] = json.encodeToString(ColorCustomization())
      it[Keys.TYPOGRAPHY_JSON] = json.encodeToString(TypographyConfig())
      it[Keys.CLOCK_CONFIG_JSON] = json.encodeToString(ClockConfig())
      it[Keys.HOME_LAYOUT_JSON] = json.encodeToString(HomeLayoutConfig())
      it[Keys.ANIMATION_JSON] = json.encodeToString(AnimationConfig())
    }
  }

  suspend fun updateNotificationsEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
  }

  suspend fun updateTimerCompletionSound(enabled: Boolean) {
    context.dataStore.edit { it[Keys.TIMER_SOUND] = enabled }
  }

  suspend fun updateTimerVibration(enabled: Boolean) {
    context.dataStore.edit { it[Keys.TIMER_VIBRATION] = enabled }
  }

  suspend fun updateDefaultTimerMode(mode: TimerMode) {
    context.dataStore.edit { it[Keys.DEFAULT_TIMER_MODE] = mode.name }
  }

  suspend fun updateDefaultTaskDuration(minutes: Int) {
    context.dataStore.edit { it[Keys.DEFAULT_TASK_DURATION] = minutes.coerceIn(5, 300) }
  }

  suspend fun updateDefaultBreakMinutes(minutes: Int) {
    context.dataStore.edit { it[Keys.DEFAULT_BREAK_MINUTES] = minutes.coerceIn(1, 60) }
  }

  suspend fun updateWeekStartDay(day: WeekStartDay) {
    context.dataStore.edit { it[Keys.WEEK_START_DAY] = day.name }
  }

  suspend fun updateUse24HourFormat(use24: Boolean) {
    context.dataStore.edit { it[Keys.USE_24_HOUR] = use24 }
  }

  suspend fun setOnboardingCompleted(completed: Boolean) {
    context.dataStore.edit { it[Keys.HAS_COMPLETED_ONBOARDING] = completed }
  }

  suspend fun setNotificationPromptSeen(seen: Boolean) {
    context.dataStore.edit { it[Keys.HAS_SEEN_NOTIF_PROMPT] = seen }
  }

  suspend fun updateDashboardWidgets(widgets: List<DashboardWidgetConfig>) {
    context.dataStore.edit { it[Keys.DASHBOARD_WIDGETS_JSON] = json.encodeToString(widgets) }
  }

  suspend fun updateReminderPreferences(prefs: ReminderPreferences) {
    context.dataStore.edit { it[Keys.REMINDER_PREFS_JSON] = json.encodeToString(prefs) }
  }

  suspend fun updateFeaturePreferences(prefs: LifeOsFeaturePreferences) {
    context.dataStore.edit { it[Keys.FEATURE_PREFS_JSON] = json.encodeToString(prefs) }
  }

  suspend fun restorePreferences(prefs: UserPreferences) {
    context.dataStore.edit {
      it[Keys.THEME_MODE] = prefs.themeMode.name
      it[Keys.DESIGN_MODE] = prefs.designMode.name
      it[Keys.PALETTE_THEME] = prefs.paletteTheme.name
      it[Keys.COLOR_CUSTOM_JSON] = json.encodeToString(prefs.colorCustomization)
      it[Keys.TYPOGRAPHY_JSON] = json.encodeToString(prefs.typographyConfig)
      it[Keys.CLOCK_CONFIG_JSON] = json.encodeToString(prefs.clockConfig)
      it[Keys.HOME_LAYOUT_JSON] = json.encodeToString(prefs.homeLayoutConfig)
      it[Keys.ANIMATION_JSON] = json.encodeToString(prefs.animationConfig)
      it[Keys.NOTIFICATIONS_ENABLED] = prefs.notificationsEnabled
      it[Keys.TIMER_SOUND] = prefs.timerCompletionSound
      it[Keys.TIMER_VIBRATION] = prefs.timerVibration
      it[Keys.DEFAULT_TIMER_MODE] = prefs.defaultTimerMode.name
      it[Keys.DEFAULT_TASK_DURATION] = prefs.defaultTaskDurationMinutes
      it[Keys.DEFAULT_BREAK_MINUTES] = prefs.defaultBreakMinutes
      it[Keys.WEEK_START_DAY] = prefs.weekStartDay.name
      it[Keys.USE_24_HOUR] = prefs.use24HourFormat
      it[Keys.DASHBOARD_WIDGETS_JSON] = json.encodeToString(prefs.dashboardWidgets)
      it[Keys.REMINDER_PREFS_JSON] = json.encodeToString(prefs.reminderPreferences)
      it[Keys.FEATURE_PREFS_JSON] = json.encodeToString(prefs.featurePreferences)
    }
  }

  suspend fun resetAll() {
    _draftPreview.value = null
    context.dataStore.edit { it.clear() }
  }

  private fun defaultStarterStudioThemes(): List<CustomSavedTheme> =
    listOf(
      CustomSavedTheme(
        id = "starter_liquid_lavender",
        name = "Liquid Glass + Lavender",
        designMode = DesignMode.LIQUID_GLASS,
        themeMode = ThemeMode.LIGHT,
        paletteTheme = PastelPaletteTheme.COZY_PASTEL,
        colorCustomization = ColorCustomization(useGradientBackground = true),
        typographyConfig =
          TypographyConfig(fontPersonality = com.example.domain.model.FontPersonality.MODERN_SANS),
      ),
      CustomSavedTheme(
        id = "starter_soft_ivory",
        name = "Soft Minimal + Ivory",
        designMode = DesignMode.SOFT_MINIMAL,
        themeMode = ThemeMode.LIGHT,
        paletteTheme = PastelPaletteTheme.IVORY_MINIMAL,
        colorCustomization = ColorCustomization(),
        typographyConfig =
          TypographyConfig(fontPersonality = com.example.domain.model.FontPersonality.MINIMAL),
      ),
      CustomSavedTheme(
        id = "starter_midnight_blue",
        name = "Midnight + Electric Blue",
        designMode = DesignMode.MIDNIGHT,
        themeMode = ThemeMode.DARK,
        paletteTheme = PastelPaletteTheme.MIDNIGHT_ELECTRIC,
        colorCustomization = ColorCustomization(customAccentHex = 0xFF7DA8F5L),
        typographyConfig =
          TypographyConfig(fontPersonality = com.example.domain.model.FontPersonality.MODERN_SANS),
      ),
      CustomSavedTheme(
        id = "starter_paper_beige",
        name = "Paper Journal + Warm Beige",
        designMode = DesignMode.PAPER_JOURNAL,
        themeMode = ThemeMode.LIGHT,
        paletteTheme = PastelPaletteTheme.PAPER_BEIGE,
        colorCustomization = ColorCustomization(),
        typographyConfig =
          TypographyConfig(fontPersonality = com.example.domain.model.FontPersonality.HANDWRITTEN),
      ),
      CustomSavedTheme(
        id = "starter_pastel_peach",
        name = "Cozy Pastel + Peach",
        designMode = DesignMode.COZY_PASTEL,
        themeMode = ThemeMode.LIGHT,
        paletteTheme = PastelPaletteTheme.PEACH_BLOSSOM,
        colorCustomization = ColorCustomization(),
        typographyConfig =
          TypographyConfig(fontPersonality = com.example.domain.model.FontPersonality.EDITORIAL),
      ),
    )
}
