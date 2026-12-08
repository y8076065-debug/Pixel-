package com.example.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.export.BackupAndExportManager
import com.example.data.export.BackupInspectionPreview
import com.example.data.export.ExportFilterOptions
import com.example.data.export.RestoreMode
import com.example.data.export.RestoreResult
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ClassificationEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.LittleDaysRepository
import com.example.data.repository.MemoriesRepository
import com.example.domain.model.AnimationConfig
import com.example.domain.model.CardStyleOption
import com.example.domain.model.ClassificationKind
import com.example.domain.model.ClockConfig
import com.example.domain.model.ClockPlacement
import com.example.domain.model.ColorCustomization
import com.example.domain.model.CustomSavedTheme
import com.example.domain.model.DashboardDensity
import com.example.domain.model.DesignMode
import com.example.domain.model.HomeLayoutConfig
import com.example.domain.model.HomeLayoutPreset
import com.example.domain.model.HomeSection
import com.example.domain.model.PastelPaletteTheme
import com.example.domain.model.ReminderPreferences
import com.example.domain.model.SummaryStyle
import com.example.domain.model.ThemeMode
import com.example.domain.model.TimerMode
import com.example.domain.model.TypographyConfig
import com.example.domain.model.UserPreferences
import com.example.domain.model.WeekStartDay
import com.example.timer.TimerEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
  val preferences: UserPreferences = UserPreferences(),
  val savedThemes: List<CustomSavedTheme> = emptyList(),
  val categories: List<CategoryEntity> = emptyList(),
  val classifications: List<ClassificationEntity> = emptyList(),
  val isLivePreviewMode: Boolean = false,
  val hasPendingDraft: Boolean = false,
  val pendingRestorePreview: BackupInspectionPreview? = null,
)

sealed class SettingsEvent {
  data class Message(val text: String) : SettingsEvent()
}

@HiltViewModel
class SettingsViewModel
@Inject
constructor(
  @ApplicationContext private val context: Context,
  private val preferencesRepository: UserPreferencesRepository,
  private val repository: LittleDaysRepository,
  private val memoriesRepository: MemoriesRepository,
  private val backupManager: BackupAndExportManager,
  private val timerEngine: TimerEngine,
) : ViewModel() {

  private val _livePreviewMode = MutableStateFlow(false)
  val livePreviewMode: StateFlow<Boolean> = _livePreviewMode.asStateFlow()
  private val pendingRestoreRaw = MutableStateFlow<String?>(null)
  private val pendingRestorePreview = MutableStateFlow<BackupInspectionPreview?>(null)

  val uiState: StateFlow<SettingsUiState> =
    combine(
      preferencesRepository.preferences,
      preferencesRepository.savedThemes,
      preferencesRepository.draftPreview,
      repository.observeCategories(),
      repository.observeClassifications(),
    ) { prefs, themes, draft, cats, classes ->
      SettingsUiState(
        preferences = prefs,
        savedThemes = themes,
        categories = cats,
        classifications = classes,
        isLivePreviewMode = _livePreviewMode.value,
        hasPendingDraft = draft != null,
      )
    }
      .combine(pendingRestorePreview) { state, preview ->
        state.copy(pendingRestorePreview = preview)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState(),
      )

  private val _events = MutableSharedFlow<SettingsEvent>()
  val events = _events.asSharedFlow()

  fun toggleLivePreviewMode(enabled: Boolean) {
    _livePreviewMode.value = enabled
    if (!enabled) {
      preferencesRepository.discardDraftPreview()
    } else {
      preferencesRepository.setDraftPreview(uiState.value.preferences)
    }
  }

  fun applyLivePreview() {
    viewModelScope.launch {
      preferencesRepository.applyDraftPreview()
      _livePreviewMode.value = false
      _events.emit(SettingsEvent.Message("Customization applied"))
    }
  }

  fun resetLivePreview() {
    preferencesRepository.discardDraftPreview()
    _livePreviewMode.value = false
    viewModelScope.launch {
      _events.emit(SettingsEvent.Message("Reverted preview changes"))
    }
  }

  private inline fun mutatePrefs(
    crossinline transform: (UserPreferences) -> UserPreferences,
    crossinline persist: suspend (UserPreferences) -> Unit,
  ) {
    val current = uiState.value.preferences
    val updated = transform(current)
    if (_livePreviewMode.value) {
      preferencesRepository.setDraftPreview(updated)
    } else {
      viewModelScope.launch { persist(updated) }
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    mutatePrefs({ it.copy(themeMode = mode) }) { preferencesRepository.updateThemeMode(mode) }
  }

  fun setDesignMode(mode: DesignMode) {
    mutatePrefs({ it.copy(designMode = mode) }) { preferencesRepository.updateDesignMode(mode) }
  }

  fun setPaletteTheme(theme: PastelPaletteTheme) {
    mutatePrefs({
      it.copy(
        paletteTheme = theme,
        colorCustomization = it.colorCustomization.copy(
          customAccentHex = null,
          customBackgroundHex = null,
          customCardHex = null,
        ),
      )
    }) { updated ->
      preferencesRepository.updatePaletteTheme(theme)
      preferencesRepository.updateColorCustomization(updated.colorCustomization)
    }
  }

  fun updateColorCustomization(config: ColorCustomization) {
    mutatePrefs({ it.copy(colorCustomization = config) }) {
      preferencesRepository.updateColorCustomization(config)
    }
  }

  fun updateTypographyConfig(config: TypographyConfig) {
    mutatePrefs({ it.copy(typographyConfig = config) }) {
      preferencesRepository.updateTypographyConfig(config)
    }
  }

  fun updateClockConfig(config: ClockConfig) {
    mutatePrefs({ it.copy(clockConfig = config) }) {
      preferencesRepository.updateClockConfig(config)
    }
  }

  fun updateHomeLayoutConfig(config: HomeLayoutConfig) {
    mutatePrefs({ it.copy(homeLayoutConfig = config) }) {
      preferencesRepository.updateHomeLayoutConfig(config)
    }
  }

  fun applyHomeLayoutPreset(preset: HomeLayoutPreset) {
    val current = uiState.value.preferences.homeLayoutConfig
    val next =
      when (preset) {
        HomeLayoutPreset.BALANCED ->
          current.copy(
            layoutPreset = preset,
            density = DashboardDensity.SPACIOUS,
            summaryStyle = SummaryStyle.FULL_CARDS,
            summaryExpanded = true,
            clockPlacement = ClockPlacement.TOP_HERO,
            sectionOrder = HomeSection.entries.toList(),
            hiddenSections = emptySet(),
          )
        HomeLayoutPreset.FOCUS_FIRST ->
          current.copy(
            layoutPreset = preset,
            density = DashboardDensity.SPACIOUS,
            summaryStyle = SummaryStyle.COMPACT_PILLS,
            clockPlacement = ClockPlacement.HEADER_INLINE,
            sectionOrder =
              listOf(
                HomeSection.CLOCK_GREETING,
                HomeSection.QUICK_ACTIONS,
                HomeSection.CHECKLIST,
                HomeSection.SUMMARY,
                HomeSection.QUICK_HISTORY,
              ),
            hiddenSections = emptySet(),
          )
        HomeLayoutPreset.JOURNAL_COZY ->
          current.copy(
            layoutPreset = preset,
            density = DashboardDensity.SPACIOUS,
            summaryStyle = SummaryStyle.FULL_CARDS,
            summaryExpanded = true,
            clockPlacement = ClockPlacement.TOP_HERO,
            cardStyle = CardStyleOption.ELEVATED_PAPER,
            sectionOrder = HomeSection.entries.toList(),
            hiddenSections = emptySet(),
          )
        HomeLayoutPreset.COMPACT_LIST ->
          current.copy(
            layoutPreset = preset,
            density = DashboardDensity.COMPACT,
            summaryStyle = SummaryStyle.MINIMAL_LINE,
            summaryExpanded = false,
            clockPlacement = ClockPlacement.HEADER_INLINE,
            sectionOrder =
              listOf(
                HomeSection.CLOCK_GREETING,
                HomeSection.SUMMARY,
                HomeSection.CHECKLIST,
                HomeSection.QUICK_ACTIONS,
                HomeSection.QUICK_HISTORY,
              ),
            hiddenSections = emptySet(),
          )
      }
    updateHomeLayoutConfig(next)
  }

  fun updateAnimationConfig(config: AnimationConfig) {
    mutatePrefs({ it.copy(animationConfig = config) }) {
      preferencesRepository.updateAnimationConfig(config)
    }
  }

  fun restoreDefaultAppearance() {
    viewModelScope.launch {
      _livePreviewMode.value = false
      preferencesRepository.resetAppearanceDefaults()
      _events.emit(SettingsEvent.Message("Restored default Little Days appearance"))
    }
  }

  // Theme Studio CRUD
  fun saveCurrentAsCustomTheme(name: String) {
    val cleanName = name.trim()
    if (cleanName.isBlank()) return
    val p = uiState.value.preferences
    val newTheme =
      CustomSavedTheme(
        id = UUID.randomUUID().toString(),
        name = cleanName,
        designMode = p.designMode,
        themeMode = p.themeMode,
        paletteTheme = p.paletteTheme,
        colorCustomization = p.colorCustomization,
        typographyConfig = p.typographyConfig,
        cardStyle = p.homeLayoutConfig.cardStyle,
      )
    viewModelScope.launch {
      val updated = listOf(newTheme) + uiState.value.savedThemes
      preferencesRepository.saveCustomThemes(updated)
      _events.emit(SettingsEvent.Message("Saved theme \"$cleanName\""))
    }
  }

  fun saveStudioTheme(theme: CustomSavedTheme) {
    viewModelScope.launch {
      val existing = uiState.value.savedThemes
      val updated =
        if (existing.any { it.id == theme.id }) {
          existing.map { if (it.id == theme.id) theme else it }
        } else {
          listOf(theme) + existing
        }
      preferencesRepository.saveCustomThemes(updated)
      _events.emit(SettingsEvent.Message("Saved \"${theme.name}\" to Theme Studio"))
    }
  }

  fun renameCustomTheme(themeId: String, newName: String) {
    val clean = newName.trim()
    if (clean.isBlank()) return
    viewModelScope.launch {
      val updated =
        uiState.value.savedThemes.map { if (it.id == themeId) it.copy(name = clean) else it }
      preferencesRepository.saveCustomThemes(updated)
      _events.emit(SettingsEvent.Message("Renamed theme to \"$clean\""))
    }
  }

  fun deleteCustomTheme(themeId: String) {
    viewModelScope.launch {
      val updated = uiState.value.savedThemes.filterNot { it.id == themeId }
      preferencesRepository.saveCustomThemes(updated)
      _events.emit(SettingsEvent.Message("Removed custom theme"))
    }
  }

  fun applyCustomTheme(theme: CustomSavedTheme, previewOnly: Boolean = false) {
    val nextPrefs =
      uiState.value.preferences.copy(
        designMode = theme.designMode,
        themeMode = theme.themeMode,
        paletteTheme = theme.paletteTheme,
        colorCustomization = theme.colorCustomization,
        typographyConfig = theme.typographyConfig,
        homeLayoutConfig =
          uiState.value.preferences.homeLayoutConfig.copy(cardStyle = theme.cardStyle),
      )
    if (previewOnly || _livePreviewMode.value) {
      _livePreviewMode.value = true
      preferencesRepository.setDraftPreview(nextPrefs)
    } else {
      viewModelScope.launch {
        preferencesRepository.restorePreferences(nextPrefs)
        _events.emit(SettingsEvent.Message("Applied \"${theme.name}\""))
      }
    }
  }

  fun setNotificationsEnabled(enabled: Boolean) {
    viewModelScope.launch { preferencesRepository.updateNotificationsEnabled(enabled) }
  }

  fun setTimerSound(enabled: Boolean) {
    viewModelScope.launch { preferencesRepository.updateTimerCompletionSound(enabled) }
  }

  fun setTimerVibration(enabled: Boolean) {
    viewModelScope.launch { preferencesRepository.updateTimerVibration(enabled) }
  }

  fun setDefaultTimerMode(mode: TimerMode) {
    viewModelScope.launch { preferencesRepository.updateDefaultTimerMode(mode) }
  }

  fun setDefaultTaskDuration(minutes: Int) {
    viewModelScope.launch { preferencesRepository.updateDefaultTaskDuration(minutes) }
  }

  fun setDefaultBreakMinutes(minutes: Int) {
    viewModelScope.launch { preferencesRepository.updateDefaultBreakMinutes(minutes) }
  }

  fun setWeekStartDay(day: WeekStartDay) {
    viewModelScope.launch { preferencesRepository.updateWeekStartDay(day) }
  }

  fun setUse24Hour(use24: Boolean) {
    viewModelScope.launch { preferencesRepository.updateUse24HourFormat(use24) }
  }

  fun addCustomCategory(
    name: String,
    colorHex: String,
    iconKey: String,
    classification: ClassificationEntity,
  ) {
    if (name.isBlank()) return
    viewModelScope.launch {
      repository.saveCategory(
        CategoryEntity(
          name = name.trim(),
          colorHex = colorHex,
          iconKey = iconKey,
          defaultClassificationName = classification.name,
          defaultClassificationKind = classification.kind,
          isDefault = false,
          sortOrder = uiState.value.categories.size,
        )
      )
      _events.emit(SettingsEvent.Message("Added category \"${name.trim()}\""))
    }
  }

  fun deleteCategory(category: CategoryEntity) {
    viewModelScope.launch {
      repository.deleteCategory(category)
      _events.emit(SettingsEvent.Message("Deleted category \"${category.name}\""))
    }
  }

  fun addCustomClassification(name: String, kind: ClassificationKind) {
    if (name.isBlank()) return
    viewModelScope.launch {
      repository.saveClassification(name.trim(), kind)
      _events.emit(SettingsEvent.Message("Added classification \"${name.trim()}\""))
    }
  }

  fun deleteClassification(cls: ClassificationEntity) {
    viewModelScope.launch {
      repository.deleteClassification(cls)
      _events.emit(SettingsEvent.Message("Deleted classification \"${cls.name}\""))
    }
  }

  fun exportJsonBackupToUri(uri: Uri) {
    viewModelScope.launch {
      val result =
        withContext(Dispatchers.IO) {
          runCatching {
            val jsonString = backupManager.createJsonBackup()
            context.contentResolver.openOutputStream(uri)?.use { out ->
              out.write(jsonString.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open destination file")
          }
        }
      result.fold(
        onSuccess = { _events.emit(SettingsEvent.Message("Backup exported successfully")) },
        onFailure = {
          _events.emit(SettingsEvent.Message("Backup export failed: ${it.message}"))
        },
      )
    }
  }

  fun inspectBackupFromUri(uri: Uri) {
    viewModelScope.launch {
      val contentResult =
        withContext(Dispatchers.IO) {
          runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
              input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Unable to read selected file")
          }
        }
      val raw =
        contentResult.getOrElse {
          _events.emit(SettingsEvent.Message("Could not read file: ${it.message}"))
          return@launch
        }

      backupManager.inspectBackup(raw).fold(
        onSuccess = { preview ->
          pendingRestoreRaw.value = raw
          pendingRestorePreview.value = preview
        },
        onFailure = { err ->
          _events.emit(SettingsEvent.Message("Invalid backup: ${err.message}"))
        },
      )
    }
  }

  fun dismissRestorePreview() {
    pendingRestoreRaw.value = null
    pendingRestorePreview.value = null
  }

  fun confirmRestore(mode: RestoreMode) {
    val raw = pendingRestoreRaw.value ?: return
    pendingRestoreRaw.value = null
    pendingRestorePreview.value = null
    viewModelScope.launch {
      when (val res = backupManager.restoreFromJsonWithMode(raw, mode, context)) {
        is RestoreResult.Success -> {
          timerEngine.recoverActiveSession()
          _events.emit(
            SettingsEvent.Message(
              "Restored ${res.tasksCount} tasks, ${res.sessionsCount} sessions & ${res.journalsCount} journals (safety snapshot saved)"
            )
          )
        }
        is RestoreResult.InvalidBackup -> {
          _events.emit(SettingsEvent.Message("Invalid backup: ${res.reason}"))
        }
      }
    }
  }

  fun restoreBackupFromUri(uri: Uri) = inspectBackupFromUri(uri)

  fun exportCsvToUri(uri: Uri, filter: ExportFilterOptions? = null) {
    viewModelScope.launch {
      val result =
        withContext(Dispatchers.IO) {
          runCatching {
            val csv =
              if (filter != null) backupManager.createSelectiveCsvExport(filter)
              else backupManager.createCsvExport()
            context.contentResolver.openOutputStream(uri)?.use { out ->
              out.write(csv.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open destination file")
          }
        }
      result.fold(
        onSuccess = { _events.emit(SettingsEvent.Message("CSV export saved")) },
        onFailure = {
          _events.emit(SettingsEvent.Message("CSV export failed: ${it.message}"))
        },
      )
    }
  }

  fun exportSelectiveJsonToUri(uri: Uri, filter: ExportFilterOptions) {
    viewModelScope.launch {
      val result =
        withContext(Dispatchers.IO) {
          runCatching {
            val raw = backupManager.createSelectiveJsonExport(filter)
            context.contentResolver.openOutputStream(uri)?.use { out ->
              out.write(raw.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open destination file")
          }
        }
      result.fold(
        onSuccess = { _events.emit(SettingsEvent.Message("Selective JSON export saved")) },
        onFailure = {
          _events.emit(SettingsEvent.Message("Export failed: ${it.message}"))
        },
      )
    }
  }

  fun updateReminderPreferences(updated: ReminderPreferences) {
    viewModelScope.launch { preferencesRepository.updateReminderPreferences(updated) }
  }

  fun setMoodLoggingEnabled(enabled: Boolean) {
    viewModelScope.launch {
      val current = preferencesRepository.preferences.first()
      preferencesRepository.updateFeaturePreferences(
        current.featurePreferences.copy(moodLoggingEnabled = enabled)
      )
    }
  }

  fun setJournalPin(pin: String) {
    val clean = pin.trim()
    if (clean.length < 4) return
    viewModelScope.launch {
      val current = preferencesRepository.preferences.first()
      preferencesRepository.updateFeaturePreferences(
        current.featurePreferences.copy(
          journalHidePinHash = memoriesRepository.hashPin(clean),
          isPrivateJournalHidden = true,
        )
      )
      _events.emit(SettingsEvent.Message("Private journal PIN updated"))
    }
  }

  fun clearJournalPin() {
    viewModelScope.launch {
      val current = preferencesRepository.preferences.first()
      preferencesRepository.updateFeaturePreferences(
        current.featurePreferences.copy(
          journalHidePinHash = null,
          isPrivateJournalHidden = false,
        )
      )
      _events.emit(SettingsEvent.Message("Private journal PIN removed"))
    }
  }

  fun clearAllData() {
    viewModelScope.launch {
      timerEngine.discardActiveSession()
      repository.clearAllUserData()
      _events.emit(SettingsEvent.Message("All local activity data cleared"))
    }
  }
}
