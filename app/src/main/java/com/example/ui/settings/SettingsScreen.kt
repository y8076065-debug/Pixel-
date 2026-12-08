package com.example.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.entity.ClassificationEntity
import com.example.domain.model.ActivityIcon
import com.example.domain.model.AnimationSpeed
import com.example.domain.model.ClassificationKind
import com.example.domain.model.DesignMode
import com.example.domain.model.PastelPaletteTheme
import com.example.domain.model.PastelSwatches
import com.example.domain.model.ThemeMode
import com.example.domain.model.TimerMode
import com.example.domain.model.WeekStartDay
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.components.VectorHeartIcon
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.LocalLittleDaysAccents
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  onRequestNotificationPermission: () -> Unit,
  onShowSnackbar: (String) -> Unit,
  viewModel: SettingsViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val prefs = state.preferences
  val tokens = LocalDesignTokens.current
  val accents = LocalLittleDaysAccents.current

  var showThemeStudio by remember { mutableStateOf(false) }
  var showTypographySheet by remember { mutableStateOf(false) }
  var showColorsSheet by remember { mutableStateOf(false) }
  var showClockSheet by remember { mutableStateOf(false) }
  var showHomeLayoutSheet by remember { mutableStateOf(false) }
  var showClearConfirm by remember { mutableStateOf(false) }
  var showAboutDialog by remember { mutableStateOf(false) }
  var showManageTagsDialog by remember { mutableStateOf(false) }
  var showSelectiveExportDialog by remember { mutableStateOf(false) }
  var showJournalPinDialog by remember { mutableStateOf(false) }
  var pendingSelectiveFilter by remember { mutableStateOf<com.example.data.export.ExportFilterOptions?>(null) }

  val backupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      uri?.let { viewModel.exportJsonBackupToUri(it) }
    }
  val restoreLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      uri?.let { viewModel.inspectBackupFromUri(it) }
    }
  val csvLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
      uri?.let { viewModel.exportCsvToUri(it, pendingSelectiveFilter) }
      pendingSelectiveFilter = null
    }
  val selectiveJsonLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      val filter = pendingSelectiveFilter
      if (uri != null && filter != null) {
        viewModel.exportSelectiveJsonToUri(uri, filter)
      }
      pendingSelectiveFilter = null
    }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        is SettingsEvent.Message -> onShowSnackbar(event.text)
      }
    }
  }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
      verticalArrangement = Arrangement.spacedBy(tokens.sectionSpacing),
    ) {
      item {
        Text("Settings", style = MaterialTheme.typography.displayMedium)
        Text(
          text = "Craft your personal atmosphere—100% offline on your device.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // 1. APPEARANCE
      item {
        PastelCard(tintColor = accents.lavender) {
          SectionHeader(Icons.Outlined.Palette, "Appearance")
          Spacer(modifier = Modifier.height(10.dp))

          Text("Brightness mode", style = MaterialTheme.typography.labelLarge)
          Spacer(modifier = Modifier.height(6.dp))
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ThemeMode.entries.forEachIndexed { idx, mode ->
              SegmentedButton(
                selected = prefs.themeMode == mode,
                onClick = { viewModel.setThemeMode(mode) },
                shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size),
                modifier = Modifier.testTag("theme_mode_${mode.name}"),
              ) {
                Text(mode.label)
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          SettingsSwitchRow(
            title = "Live preview before applying",
            subtitle = "Try modes, colors, and fonts safely with Apply / Reset",
            checked = state.isLivePreviewMode,
            onCheckedChange = viewModel::toggleLivePreviewMode,
            modifier = Modifier.testTag("live_preview_switch"),
          )

          if (state.isLivePreviewMode && state.hasPendingDraft) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = { viewModel.resetLivePreview() },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(tokens.buttonCornerRadius),
              ) {
                Text("Reset Preview")
              }
              Button(
                onClick = { viewModel.applyLivePreview() },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(tokens.buttonCornerRadius),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = tokens.buttonPrimaryBg,
                    contentColor = tokens.buttonPrimaryFg,
                  ),
              ) {
                Text("Apply Changes")
              }
            }
          }
        }
      }

      // 2. THEMES (8 Design Modes Gallery + Theme Studio)
      item {
        PastelCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            SectionHeader(Icons.Outlined.AutoAwesome, "Themes & Design Modes")
            TextButton(
              onClick = { viewModel.restoreDefaultAppearance() },
              modifier = Modifier.testTag("restore_appearance_button"),
            ) {
              Text("Restore Default")
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            DesignMode.entries.forEach { mode ->
              DesignModePreviewCard(
                mode = mode,
                selected = prefs.designMode == mode,
                currentPrefs = prefs,
                onClick = { viewModel.setDesignMode(mode) },
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          OutlinedButton(
            onClick = { showThemeStudio = true },
            shape = RoundedCornerShape(tokens.buttonCornerRadius),
            border = BorderStroke(1.dp, tokens.cardBorder),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_theme_studio_button"),
          ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Open Theme Studio (${state.savedThemes.size} saved)")
          }
        }
      }

      // 3. TYPOGRAPHY
      item {
        PastelCard(onClick = { showTypographySheet = true }) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              SectionHeader(Icons.Outlined.TextFields, "Typography")
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text =
                  "${prefs.typographyConfig.fontPersonality.title} • Heading ${(prefs.typographyConfig.headingScale * 100).toInt()}% • ${prefs.typographyConfig.weightBias.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            OutlinedButton(
              onClick = { showTypographySheet = true },
              shape = RoundedCornerShape(tokens.buttonCornerRadius),
              modifier = Modifier.testTag("open_typography_button"),
            ) {
              Text("Customize")
            }
          }
        }
      }

      // 4. COLORS
      item {
        PastelCard(tintColor = accents.warmCream) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            SectionHeader(Icons.Outlined.ColorLens, "Colors")
            OutlinedButton(
              onClick = { showColorsSheet = true },
              shape = RoundedCornerShape(tokens.buttonCornerRadius),
              modifier = Modifier.testTag("open_colors_button"),
            ) {
              Text("Custom Colors")
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PastelPaletteTheme.entries.forEach { palette ->
              val selected = prefs.paletteTheme == palette && prefs.colorCustomization.customAccentHex == null
              Surface(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(tokens.buttonCornerRadius))
                    .clickable { viewModel.setPaletteTheme(palette) }
                    .testTag("palette_${palette.name}"),
                shape = RoundedCornerShape(tokens.buttonCornerRadius),
                color = tokens.cardFill,
                border =
                  BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color =
                      if (selected) MaterialTheme.colorScheme.onSurface
                      else tokens.cardBorder,
                  ),
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(palette.primaryHex, palette.secondaryHex, palette.tertiaryHex).forEach { hex ->
                      Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(Color(hex)))
                    }
                  }
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(palette.title, style = MaterialTheme.typography.titleSmall)
                    Text(
                      palette.subtitle,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  if (selected) {
                    PastelPillBadge(text = "Active", color = Color(palette.primaryHex))
                  }
                }
              }
            }
          }
        }
      }

      // 5. CLOCK & TIME
      item {
        PastelCard(tintColor = accents.powderBlue) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              SectionHeader(Icons.Outlined.Schedule, "Clock & Time")
              Text(
                text =
                  "${prefs.clockConfig.clockStyle.title} • ${if (prefs.use24HourFormat) "24h" else "12h"} • Week starts ${prefs.weekStartDay.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            OutlinedButton(
              onClick = { showClockSheet = true },
              shape = RoundedCornerShape(tokens.buttonCornerRadius),
              modifier = Modifier.testTag("open_clock_button"),
            ) {
              Text("Customize")
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          Text("Week starts on", style = MaterialTheme.typography.labelLarge)
          Spacer(modifier = Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WeekStartDay.entries.forEach { day ->
              FilterChip(
                selected = prefs.weekStartDay == day,
                onClick = { viewModel.setWeekStartDay(day) },
                label = { Text(day.label) },
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))
          Text("Default timer mode", style = MaterialTheme.typography.labelLarge)
          Spacer(modifier = Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TimerMode.entries.forEach { mode ->
              FilterChip(
                selected = prefs.defaultTimerMode == mode,
                onClick = { viewModel.setDefaultTimerMode(mode) },
                label = { Text(mode.label) },
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))
          Text("Default task duration", style = MaterialTheme.typography.labelLarge)
          Spacer(modifier = Modifier.height(6.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(15, 25, 30, 45, 60).forEach { mins ->
              FilterChip(
                selected = prefs.defaultTaskDurationMinutes == mins,
                onClick = { viewModel.setDefaultTaskDuration(mins) },
                label = { Text("${mins}m") },
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))
          Text("Default break duration", style = MaterialTheme.typography.labelLarge)
          Spacer(modifier = Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 10, 15).forEach { mins ->
              FilterChip(
                selected = prefs.defaultBreakMinutes == mins,
                onClick = { viewModel.setDefaultBreakMinutes(mins) },
                label = { Text("${mins}m") },
              )
            }
          }
        }
      }

      // 6. HOME SCREEN
      item {
        PastelCard(onClick = { showHomeLayoutSheet = true }) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              SectionHeader(Icons.Outlined.DashboardCustomize, "Home Screen")
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text =
                  "${prefs.homeLayoutConfig.layoutPreset.title} • ${prefs.homeLayoutConfig.density.label} • ${prefs.homeLayoutConfig.summaryStyle.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            OutlinedButton(
              onClick = { showHomeLayoutSheet = true },
              shape = RoundedCornerShape(tokens.buttonCornerRadius),
              modifier = Modifier.testTag("open_home_layout_button"),
            ) {
              Text("Edit Layout")
            }
          }
        }
      }

      // 7. ANIMATIONS
      item {
        PastelCard {
          SectionHeader(Icons.Outlined.Animation, "Animations")
          Spacer(modifier = Modifier.height(8.dp))
          Text("Motion personality", style = MaterialTheme.typography.labelLarge)
          Spacer(modifier = Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AnimationSpeed.entries.forEach { spd ->
              FilterChip(
                selected = prefs.animationConfig.speed == spd,
                onClick = {
                  viewModel.updateAnimationConfig(prefs.animationConfig.copy(speed = spd))
                },
                label = { Text(spd.label) },
              )
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
          SettingsSwitchRow(
            title = "Card entrance animations",
            subtitle = "Subtle fade & lift as sections appear",
            checked = prefs.animationConfig.cardEntranceAnimations,
            onCheckedChange = {
              viewModel.updateAnimationConfig(
                prefs.animationConfig.copy(cardEntranceAnimations = it)
              )
            },
          )
          SettingsSwitchRow(
            title = "Microinteractions",
            subtitle = "Gentle button press, progress & checkbox feedback",
            checked = prefs.animationConfig.microInteractions,
            onCheckedChange = {
              viewModel.updateAnimationConfig(prefs.animationConfig.copy(microInteractions = it))
            },
          )
          SettingsSwitchRow(
            title = "Respect system reduced motion",
            subtitle = "Follow Android accessibility animation scale",
            checked = prefs.animationConfig.respectSystemReducedMotion,
            onCheckedChange = {
              viewModel.updateAnimationConfig(
                prefs.animationConfig.copy(respectSystemReducedMotion = it)
              )
            },
          )
        }
      }

      // 8. NOTIFICATIONS & LABELS
      item {
        PastelCard(tintColor = accents.peach) {
          Text("Notifications", style = MaterialTheme.typography.titleLarge)
          Spacer(modifier = Modifier.height(8.dp))
          SettingsSwitchRow(
            title = "Timer notifications",
            subtitle = "Lock screen progress & completion chime",
            checked = prefs.notificationsEnabled,
            onCheckedChange = { enabled ->
              if (enabled) onRequestNotificationPermission()
              viewModel.setNotificationsEnabled(enabled)
            },
          )
          SettingsSwitchRow(
            title = "Completion alert sound",
            subtitle = "Gentle chime when target duration finishes",
            checked = prefs.timerCompletionSound,
            onCheckedChange = viewModel::setTimerSound,
          )
          SettingsSwitchRow(
            title = "Haptic vibration",
            subtitle = "Subtle vibration on completion",
            checked = prefs.timerVibration,
            onCheckedChange = viewModel::setTimerVibration,
          )

          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Categories & Classifications", style = MaterialTheme.typography.titleSmall)
              Text(
                text =
                  "${state.categories.size} categories • ${state.classifications.size} classifications",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            OutlinedButton(
              onClick = { showManageTagsDialog = true },
              shape = RoundedCornerShape(tokens.buttonCornerRadius),
            ) {
              Text("Manage")
            }
          }
        }
      }

      // 8b. LIFE OS REMINDERS & PRIVACY
      item {
        val rem = prefs.reminderPreferences
        val feat = prefs.featurePreferences
        PastelCard(tintColor = accents.lavender) {
          Text("Life OS Reminders & Features", style = MaterialTheme.typography.titleLarge)
          Spacer(modifier = Modifier.height(6.dp))
          SettingsSwitchRow(
            title = "Task due reminders",
            subtitle = "Gentle alerts for scheduled tasks",
            checked = rem.taskRemindersEnabled,
            onCheckedChange = { viewModel.updateReminderPreferences(rem.copy(taskRemindersEnabled = it)) },
          )
          SettingsSwitchRow(
            title = "Habit reminders",
            subtitle = "Daily gentle habit check-in nudges",
            checked = rem.habitRemindersEnabled,
            onCheckedChange = { viewModel.updateReminderPreferences(rem.copy(habitRemindersEnabled = it)) },
          )
          SettingsSwitchRow(
            title = "Calendar event alerts",
            subtitle = "Notify ahead of recurring & planned events",
            checked = rem.eventRemindersEnabled,
            onCheckedChange = { viewModel.updateReminderPreferences(rem.copy(eventRemindersEnabled = it)) },
          )
          SettingsSwitchRow(
            title = "Routine reminders",
            subtitle = "Morning & evening routine nudges",
            checked = rem.routineRemindersEnabled,
            onCheckedChange = { viewModel.updateReminderPreferences(rem.copy(routineRemindersEnabled = it)) },
          )
          SettingsSwitchRow(
            title = "Countdown alerts",
            subtitle = "Notify ahead of milestone countdowns",
            checked = rem.countdownRemindersEnabled,
            onCheckedChange = { viewModel.updateReminderPreferences(rem.copy(countdownRemindersEnabled = it)) },
          )
          SettingsSwitchRow(
            title = "Mood & Energy logging",
            subtitle = "Show mood/energy check-ins when turned on",
            checked = feat.moodLoggingEnabled,
            onCheckedChange = viewModel::setMoodLoggingEnabled,
          )
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedButton(
            onClick = { showJournalPinDialog = true },
            shape = RoundedCornerShape(tokens.buttonCornerRadius),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_journal_pin_button"),
          ) {
            Text(
              if (feat.journalHidePinHash.isNullOrBlank()) "Set Private Journal PIN"
              else "Update / Remove Private Journal PIN"
            )
          }
        }
      }

      // 9. DATA & BACKUP
      item {
        PastelCard(tintColor = accents.butter) {
          Text("Data & Backup", style = MaterialTheme.typography.titleLarge)
          Text(
            text = "100% offline. Your data never leaves your device unless you export it.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(12.dp))

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = { backupLauncher.launch("little-days-backup-${LocalDate.now()}.json") },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_json_button"),
              shape = RoundedCornerShape(tokens.buttonCornerRadius),
            ) {
              Icon(Icons.Outlined.Backup, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Export Full JSON Backup (v2)")
            }

            OutlinedButton(
              onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("restore_json_button"),
              shape = RoundedCornerShape(tokens.buttonCornerRadius),
            ) {
              Icon(Icons.Outlined.Restore, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Inspect & Restore Backup (v1 / v2)")
            }

            OutlinedButton(
              onClick = { showSelectiveExportDialog = true },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("selective_export_button"),
              shape = RoundedCornerShape(tokens.buttonCornerRadius),
            ) {
              Icon(Icons.Outlined.Download, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Selective Export (CSV / JSON)")
            }

            OutlinedButton(
              onClick = {
                pendingSelectiveFilter = null
                csvLauncher.launch("little-days-history-${LocalDate.now()}.csv")
              },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_csv_button"),
              shape = RoundedCornerShape(tokens.buttonCornerRadius),
            ) {
              Icon(Icons.Outlined.Download, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Quick Export Activity CSV")
            }

            OutlinedButton(
              onClick = { showClearConfirm = true },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("clear_data_button"),
              shape = RoundedCornerShape(tokens.buttonCornerRadius),
              colors =
                ButtonDefaults.outlinedButtonColors(
                  contentColor = MaterialTheme.colorScheme.error
                ),
            ) {
              Icon(Icons.Outlined.DeleteForever, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Clear Application Data")
            }
          }
        }
      }

      // 10. ABOUT LITTLE DAYS
      item {
        PastelCard(onClick = { showAboutDialog = true }) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Outlined.Info, contentDescription = null)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("About Little Days", style = MaterialTheme.typography.titleMedium)
              Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text("v1.1.0", style = MaterialTheme.typography.labelMedium)
          }
        }
      }

      // Personal Creator Signature at very bottom with vector-drawn heart (never an emoji)
      item {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .padding(top = 12.dp, bottom = 8.dp)
              .testTag("creator_signature"),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "Made by Om",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
          )
          VectorHeartIcon(
            color = tokens.accent.copy(alpha = 0.90f),
            size = 13.dp,
            modifier = Modifier.testTag("creator_signature_heart"),
          )
        }
      }
    }
  }

  if (showThemeStudio) {
    ThemeStudioSheet(
      currentPrefs = prefs,
      savedThemes = state.savedThemes,
      onApplyTheme = viewModel::applyCustomTheme,
      onSaveStudioTheme = viewModel::saveStudioTheme,
      onRenameTheme = viewModel::renameCustomTheme,
      onDeleteTheme = viewModel::deleteCustomTheme,
      onResetDefaults = viewModel::restoreDefaultAppearance,
      onDismiss = { showThemeStudio = false },
    )
  }

  if (showTypographySheet) {
    TypographyCustomizerSheet(
      initialConfig = prefs.typographyConfig,
      designMode = prefs.designMode,
      onApply = viewModel::updateTypographyConfig,
      onPreviewLive = { cfg ->
        viewModel.toggleLivePreviewMode(true)
        viewModel.updateTypographyConfig(cfg)
      },
      onDismiss = { showTypographySheet = false },
    )
  }

  if (showColorsSheet) {
    ColorCustomizerSheet(
      initialConfig = prefs.colorCustomization,
      onApply = viewModel::updateColorCustomization,
      onPreviewLive = { cfg ->
        viewModel.toggleLivePreviewMode(true)
        viewModel.updateColorCustomization(cfg)
      },
      onDismiss = { showColorsSheet = false },
    )
  }

  if (showClockSheet) {
    ClockCustomizerSheet(
      initialConfig = prefs.clockConfig,
      use24Hour = prefs.use24HourFormat,
      onToggle24Hour = viewModel::setUse24Hour,
      onUpdate = viewModel::updateClockConfig,
      onDismiss = { showClockSheet = false },
    )
  }

  if (showHomeLayoutSheet) {
    HomeLayoutCustomizerSheet(
      initialConfig = prefs.homeLayoutConfig,
      onSelectPreset = viewModel::applyHomeLayoutPreset,
      onUpdate = viewModel::updateHomeLayoutConfig,
      onDismiss = { showHomeLayoutSheet = false },
    )
  }

  if (showClearConfirm) {
    AlertDialog(
      onDismissRequest = { showClearConfirm = false },
      title = { Text("Clear all application data?") },
      text = {
        Text(
          "This permanently deletes all activities, templates, session history, and journal entries on this device. Consider exporting a JSON backup first."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showClearConfirm = false
            viewModel.clearAllData()
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
        ) {
          Text("Clear Everything")
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
      },
    )
  }

  if (showAboutDialog) {
    AlertDialog(
      onDismissRequest = { showAboutDialog = false },
      title = { Text("Little Days") },
      text = {
        Text(
          "Your day, your pace. Make room for everything.\n\n" +
            "Little Days is an offline-first personal time tracker and flexible daily journal designed without rigid timetables, guilt scores, or cloud accounts."
        )
      },
      confirmButton = {
        TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
      },
    )
  }

  if (showManageTagsDialog) {
    ManageCategoriesAndClassificationsDialog(
      categories = state.categories,
      classifications = state.classifications,
      onAddCategory = viewModel::addCustomCategory,
      onDeleteCategory = viewModel::deleteCategory,
      onAddClassification = viewModel::addCustomClassification,
      onDeleteClassification = viewModel::deleteClassification,
      onDismiss = { showManageTagsDialog = false },
    )
  }

  if (showSelectiveExportDialog) {
    SelectiveExportDialog(
      onDismiss = { showSelectiveExportDialog = false },
      onExportCsv = { filter ->
        pendingSelectiveFilter = filter
        csvLauncher.launch("little-days-export-${LocalDate.now()}.csv")
      },
      onExportJson = { filter ->
        pendingSelectiveFilter = filter
        selectiveJsonLauncher.launch("little-days-export-${LocalDate.now()}.json")
      },
    )
  }

  state.pendingRestorePreview?.let { preview ->
    RestorePreviewDialog(
      preview = preview,
      onDismiss = viewModel::dismissRestorePreview,
      onRestoreReplace = { viewModel.confirmRestore(com.example.data.export.RestoreMode.FULL_REPLACE) },
      onRestoreMerge = { viewModel.confirmRestore(com.example.data.export.RestoreMode.SAFE_MERGE) },
    )
  }

  if (showJournalPinDialog) {
    JournalPinSetupDialog(
      hasExistingPin = !prefs.featurePreferences.journalHidePinHash.isNullOrBlank(),
      onDismiss = { showJournalPinDialog = false },
      onSavePin = viewModel::setJournalPin,
      onClearPin = viewModel::clearJournalPin,
    )
  }
}

@Composable
private fun SectionHeader(
  icon: ImageVector,
  title: String,
) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
    Spacer(modifier = Modifier.width(8.dp))
    Text(title, style = MaterialTheme.typography.titleLarge)
  }
}

@Composable
private fun SettingsSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.titleSmall)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManageCategoriesAndClassificationsDialog(
  categories: List<com.example.data.local.entity.CategoryEntity>,
  classifications: List<ClassificationEntity>,
  onAddCategory: (String, String, String, ClassificationEntity) -> Unit,
  onDeleteCategory: (com.example.data.local.entity.CategoryEntity) -> Unit,
  onAddClassification: (String, ClassificationKind) -> Unit,
  onDeleteClassification: (ClassificationEntity) -> Unit,
  onDismiss: () -> Unit,
) {
  var newCatName by remember { mutableStateOf("") }
  var newCatHex by remember { mutableStateOf(PastelSwatches.all.first().hex) }
  var newClsName by remember { mutableStateOf("") }
  var newClsKind by remember { mutableStateOf(ClassificationKind.PRODUCTIVE) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Manage Categories & Labels") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Categories", style = MaterialTheme.typography.titleSmall)
        categories.forEach { cat ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.size(12.dp)
                  .clip(CircleShape)
                  .background(PastelSwatches.parseColor(cat.colorHex))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(cat.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            if (!cat.isDefault) {
              IconButton(onClick = { onDeleteCategory(cat) }) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete category")
              }
            }
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(
            value = newCatName,
            onValueChange = { newCatName = it },
            label = { Text("New category") },
            modifier = Modifier.weight(1f),
            singleLine = true,
          )
          IconButton(
            onClick = {
              val cls = classifications.firstOrNull() ?: return@IconButton
              onAddCategory(newCatName, newCatHex, ActivityIcon.PALETTE.key, cls)
              newCatName = ""
            },
            enabled = newCatName.isNotBlank(),
          ) {
            Icon(Icons.Filled.Add, contentDescription = "Add category")
          }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          PastelSwatches.all.take(6).forEach { s ->
            Box(
              modifier =
                Modifier.size(22.dp)
                  .clip(CircleShape)
                  .background(s.color)
                  .border(
                    if (newCatHex == s.hex) 2.dp else 0.dp,
                    MaterialTheme.colorScheme.onSurface,
                    CircleShape,
                  )
                  .clickable { newCatHex = s.hex }
            )
          }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text("Classifications", style = MaterialTheme.typography.titleSmall)
        classifications.forEach { cls ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              "${cls.name} (${cls.kind.displayName})",
              modifier = Modifier.weight(1f),
              style = MaterialTheme.typography.bodySmall,
            )
            if (!cls.isDefault) {
              IconButton(onClick = { onDeleteClassification(cls) }) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete classification")
              }
            }
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(
            value = newClsName,
            onValueChange = { newClsName = it },
            label = { Text("New classification") },
            modifier = Modifier.weight(1f),
            singleLine = true,
          )
          IconButton(
            onClick = {
              onAddClassification(newClsName, newClsKind)
              newClsName = ""
            },
            enabled = newClsName.isNotBlank(),
          ) {
            Icon(Icons.Filled.Add, contentDescription = "Add classification")
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Done") }
    },
  )
}
