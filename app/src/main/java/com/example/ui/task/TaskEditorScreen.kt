package com.example.ui.task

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.ClassificationEntity
import com.example.data.repository.ScheduleMatcher
import com.example.domain.model.ActivityIcon
import com.example.domain.model.ClassificationKind
import com.example.domain.model.PastelSwatches
import com.example.domain.model.RecurrenceType
import com.example.domain.model.TaskPriority
import com.example.domain.model.TimerMode
import com.example.ui.components.Formatters
import com.example.ui.components.LittleDaysBackdrop
import com.example.ui.components.PastelCard
import com.example.ui.theme.LocalDesignTokens
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorScreen(
  onNavigateBack: () -> Unit,
  onShowMessage: (String) -> Unit,
  viewModel: TaskEditorViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  var showDatePicker by remember { mutableStateOf(false) }
  var showDueDatePicker by remember { mutableStateOf(false) }
  var showCustomDatePicker by remember { mutableStateOf(false) }
  var showNewCategoryDialog by remember { mutableStateOf(false) }
  var showNewClassificationDialog by remember { mutableStateOf(false) }
  var showDeletePrompt by remember { mutableStateOf(false) }
  var subtaskInput by remember { mutableStateOf("") }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        is TaskEditorEvent.Saved -> {
          onShowMessage(event.message)
          onNavigateBack()
        }
        TaskEditorEvent.Deleted -> {
          onShowMessage("Activity deleted")
          onNavigateBack()
        }
        is TaskEditorEvent.Error -> onShowMessage(event.message)
      }
    }
  }

  val tokens = LocalDesignTokens.current

  LittleDaysBackdrop {
    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Text(
              text =
                when {
                  state.existingTaskId != null && state.isTemplate -> "Edit Template"
                  state.existingTaskId != null -> "Edit Activity"
                  state.isTemplate -> "New Template"
                  else -> "New Activity"
                },
              style = MaterialTheme.typography.headlineSmall,
            )
          },
          navigationIcon = {
            IconButton(onClick = onNavigateBack) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
          },
          actions = {
            if (state.existingTaskId != null) {
              if (!state.isTemplate && !state.isArchived) {
                IconButton(onClick = { viewModel.archiveTask() }) {
                  Icon(Icons.Outlined.Archive, contentDescription = "Archive activity")
                }
              }
              IconButton(onClick = { viewModel.duplicate() }) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate activity")
              }
              IconButton(onClick = { showDeletePrompt = true }) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete activity")
              }
            }
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = androidx.compose.ui.graphics.Color.Transparent
            ),
        )
      },
      containerColor = androidx.compose.ui.graphics.Color.Transparent,
    ) { innerPadding ->
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.TopCenter,
      ) {
        Column(
          modifier =
            Modifier.fillMaxSize()
              .widthIn(max = 680.dp)
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 16.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          OutlinedTextField(
            value = state.title,
            onValueChange = viewModel::updateTitle,
            label = { Text("Activity or task name") },
            placeholder = { Text("e.g., Read 20 pages, Deep work, Morning stretch") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("task_title_input"),
            shape = RoundedCornerShape(16.dp),
          )

          OutlinedTextField(
            value = state.description,
            onValueChange = viewModel::updateDescription,
            label = { Text("Notes or intention (optional)") },
            placeholder = { Text("Keep it gentle and flexible...") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth().testTag("task_description_input"),
            shape = RoundedCornerShape(16.dp),
          )

          // Priority, Tags & Due Date
          PastelCard {
            Text("Priority & Tags", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              TaskPriority.entries.forEach { p ->
                FilterChip(
                  selected = state.priority == p,
                  onClick = { viewModel.selectPriority(p) },
                  leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(16.dp)) },
                  label = { Text(p.label) },
                  modifier = Modifier.testTag("priority_${p.name}"),
                )
              }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
              value = state.tagsCsv,
              onValueChange = viewModel::updateTagsCsv,
              label = { Text("Tags (comma separated)") },
              placeholder = { Text("e.g., focus, errand, study") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedButton(
                onClick = { showDueDatePicker = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  state.dueDateEpochDay?.let { "Due: ${Formatters.formatShortDate(LocalDate.ofEpochDay(it))}" }
                    ?: "Set Due Date"
                )
              }
              if (state.dueDateEpochDay != null) {
                TextButton(onClick = { viewModel.selectDueDate(null) }) { Text("Clear") }
              }
            }
          }

          // Subtasks Checklist
          PastelCard {
            Text("Subtasks (${state.subtasks.count { it.isCompleted }}/${state.subtasks.size})", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            state.subtasks.forEachIndexed { idx, sub ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Checkbox(
                  checked = sub.isCompleted,
                  onCheckedChange = { viewModel.toggleSubtaskDraft(idx) },
                )
                Text(
                  text = sub.title,
                  style = MaterialTheme.typography.bodyMedium,
                  textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else null,
                  modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { viewModel.removeSubtaskDraft(idx) }) {
                  Icon(Icons.Filled.Close, contentDescription = "Remove subtask", modifier = Modifier.size(18.dp))
                }
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = subtaskInput,
                onValueChange = { subtaskInput = it },
                label = { Text("Add a subtask step") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("subtask_input"),
                shape = RoundedCornerShape(14.dp),
              )
              Button(
                onClick = {
                  viewModel.addSubtaskDraft(subtaskInput)
                  subtaskInput = ""
                },
                enabled = subtaskInput.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(48.dp).testTag("add_subtask_button"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = "Add subtask")
              }
            }
          }

          // Target Duration & Default Timer Mode
          PastelCard(tintColor = PastelSwatches.parseColor(state.colorHex)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Target duration", style = MaterialTheme.typography.titleMedium)
              Text(
                text = Formatters.formatMinutesLabel(state.targetDurationMinutes),
                style = MaterialTheme.typography.titleLarge,
              )
            }
            Slider(
              value = state.targetDurationMinutes.toFloat(),
              onValueChange = { viewModel.updateDuration(((it / 5f).roundToInt() * 5).coerceIn(5, 240)) },
              valueRange = 5f..240f,
            )
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(10, 15, 25, 45, 60, 90, 120).forEach { mins ->
                FilterChip(
                  selected = state.targetDurationMinutes == mins,
                  onClick = { viewModel.updateDuration(mins) },
                  label = { Text(Formatters.formatMinutesLabel(mins)) },
                )
              }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text("Preferred timer mode", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              TimerMode.entries.forEach { mode ->
                FilterChip(
                  selected = state.defaultTimerMode == mode,
                  onClick = { viewModel.selectTimerMode(mode) },
                  label = { Text(mode.label) },
                )
              }
            }
          }

          // Category & Classification
          PastelCard {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Category", style = MaterialTheme.typography.titleMedium)
              TextButton(
                onClick = { showNewCategoryDialog = true },
                modifier = Modifier.testTag("add_custom_category_button"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Custom Category")
              }
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              state.categories.forEach { cat ->
                val selected = state.selectedCategoryName == cat.name
                val swatch = PastelSwatches.parseColor(cat.colorHex)
                Surface(
                  modifier =
                    Modifier.clip(RoundedCornerShape(50))
                      .clickable { viewModel.selectCategory(cat) }
                      .testTag("task_category_${cat.name}"),
                  shape = RoundedCornerShape(50),
                  color = if (selected) swatch else MaterialTheme.colorScheme.surfaceVariant,
                  border =
                    if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface)
                    else null,
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector = ActivityIcon.fromKey(cat.iconKey).icon,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(cat.name, style = MaterialTheme.typography.labelLarge)
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Classification", style = MaterialTheme.typography.titleMedium)
              TextButton(onClick = { showNewClassificationDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Custom")
              }
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              state.classifications.forEach { cls ->
                FilterChip(
                  selected = state.selectedClassificationName == cls.name,
                  onClick = { viewModel.selectClassification(cls) },
                  label = { Text(cls.name) },
                )
              }
            }
          }

          // Linked Goal & Timeline Start Time & Reminder
          if (!state.isTemplate) {
            PastelCard {
              if (state.goals.isNotEmpty()) {
                Text("Link to a Goal (optional)", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                  modifier = Modifier.horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  FilterChip(
                    selected = state.linkedGoalId == null,
                    onClick = { viewModel.selectLinkedGoal(null) },
                    label = { Text("None") },
                  )
                  state.goals.forEach { goal ->
                    FilterChip(
                      selected = state.linkedGoalId == goal.id,
                      onClick = { viewModel.selectLinkedGoal(goal.id) },
                      label = { Text(goal.title) },
                    )
                  }
                }
                Spacer(modifier = Modifier.height(12.dp))
              }

              Text("Optional Timeline Clock Slot", style = MaterialTheme.typography.titleMedium)
              Text(
                text = "Leave flexible or pin an optional time block on your Daily Timeline.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FilterChip(
                  selected = state.scheduledStartMinutes == null,
                  onClick = { viewModel.selectScheduledStartMinutes(null) },
                  label = { Text("Flexible") },
                )
                listOf(8 * 60, 9 * 60, 11 * 60, 14 * 60, 16 * 60, 19 * 60, 21 * 60).forEach { mins ->
                  val hr = mins / 60
                  val lbl = if (hr < 12) "${hr}:00 AM" else if (hr == 12) "12:00 PM" else "${hr - 12}:00 PM"
                  FilterChip(
                    selected = state.scheduledStartMinutes == mins,
                    onClick = { viewModel.selectScheduledStartMinutes(mins) },
                    leadingIcon = { Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(lbl) },
                  )
                }
              }

              Spacer(modifier = Modifier.height(12.dp))
              Text("Gentle Reminder", style = MaterialTheme.typography.titleMedium)
              Spacer(modifier = Modifier.height(6.dp))
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FilterChip(
                  selected = state.reminderMinutesFromMidnight == null,
                  onClick = { viewModel.selectReminderMinutes(null) },
                  label = { Text("Off") },
                )
                listOf(9 * 60, 12 * 60, 15 * 60, 18 * 60, 20 * 60).forEach { mins ->
                  val hr = mins / 60
                  val lbl = if (hr < 12) "${hr} AM" else if (hr == 12) "12 PM" else "${hr - 12} PM"
                  FilterChip(
                    selected = state.reminderMinutesFromMidnight == mins,
                    onClick = { viewModel.selectReminderMinutes(mins) },
                    leadingIcon = { Icon(Icons.Outlined.Notifications, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(lbl) },
                  )
                }
              }
            }
          }

          // Color & Icon Picker
          PastelCard {
            Text("Card color", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              PastelSwatches.all.forEach { swatch ->
                val selected = state.colorHex.equals(swatch.hex, ignoreCase = true)
                Box(
                  modifier =
                    Modifier.size(40.dp)
                      .clip(CircleShape)
                      .background(swatch.color)
                      .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color =
                          if (selected) MaterialTheme.colorScheme.onSurface
                          else MaterialTheme.colorScheme.outline,
                        shape = CircleShape,
                      )
                      .clickable { viewModel.selectColor(swatch.hex) },
                  contentAlignment = Alignment.Center,
                ) {
                  if (selected) {
                    Icon(
                      Icons.Filled.Check,
                      contentDescription = swatch.name,
                      modifier = Modifier.size(18.dp),
                      tint = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("Icon", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ActivityIcon.entries.forEach { iconOption ->
                val selected = state.iconKey == iconOption.key
                Surface(
                  modifier =
                    Modifier.size(48.dp)
                      .clip(RoundedCornerShape(14.dp))
                      .clickable { viewModel.selectIcon(iconOption.key) },
                  shape = RoundedCornerShape(14.dp),
                  color =
                    if (selected) PastelSwatches.parseColor(state.colorHex)
                    else MaterialTheme.colorScheme.surfaceVariant,
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = iconOption.icon,
                      contentDescription = iconOption.label,
                      modifier = Modifier.size(22.dp),
                    )
                  }
                }
              }
            }
          }

          // Scheduling (Days & Recurrence)
          if (!state.isTemplate) {
            PastelCard {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Keep in Inbox only", style = MaterialTheme.typography.titleSmall)
                  Text(
                    text = "Unscheduled task ready to assign later",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(checked = state.isInboxOnly, onCheckedChange = viewModel::toggleInboxOnly)
              }

              if (!state.isInboxOnly) {
                Spacer(modifier = Modifier.height(12.dp))
                Text("Which days should this appear?", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  RecurrenceType.entries.forEach { type ->
                    FilterChip(
                      selected = state.recurrenceType == type,
                      onClick = { viewModel.selectRecurrence(type) },
                      label = { Text(type.label) },
                      modifier = Modifier.testTag("recurrence_${type.name}"),
                    )
                  }
                }

                Spacer(modifier = Modifier.height(10.dp))
                when (state.recurrenceType) {
                  RecurrenceType.ONE_TIME -> {
                    OutlinedButton(
                      onClick = { showDatePicker = true },
                      shape = RoundedCornerShape(14.dp),
                    ) {
                      Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(modifier = Modifier.width(8.dp))
                      Text("Date: ${Formatters.formatShortDate(state.scheduledDate)}")
                    }
                  }
                  RecurrenceType.DAILY -> {
                    OutlinedButton(
                      onClick = { showDatePicker = true },
                      shape = RoundedCornerShape(14.dp),
                    ) {
                      Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(modifier = Modifier.width(8.dp))
                      Text("Starting from ${Formatters.formatShortDate(state.scheduledDate)}")
                    }
                  }
                  RecurrenceType.WEEKDAYS -> {
                    Text("Select weekdays", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      DayOfWeek.entries.forEach { day ->
                        val selected = ScheduleMatcher.isDaySelected(state.weekdaysMask, day)
                        FilterChip(
                          selected = selected,
                          onClick = { viewModel.toggleWeekday(day) },
                          label = { Text(day.name.take(3)) },
                        )
                      }
                    }
                  }
                  RecurrenceType.CUSTOM_DATES -> {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "${state.customDates.size} date(s) selected",
                        style = MaterialTheme.typography.bodyMedium,
                      )
                      TextButton(onClick = { showCustomDatePicker = true }) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pick Date")
                      }
                    }
                    FlowRow(
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      state.customDates.sorted().forEach { epoch ->
                        val d = LocalDate.ofEpochDay(epoch)
                        FilterChip(
                          selected = true,
                          onClick = { viewModel.toggleCustomDate(d) },
                          label = { Text("${Formatters.formatShortDate(d)} ×") },
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          // Optional & Template Toggles
          PastelCard {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Mark as optional", style = MaterialTheme.typography.titleSmall)
                Text(
                  text = "A gentle bonus activity—no pressure if skipped",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(checked = state.isOptional, onCheckedChange = viewModel::toggleOptional)
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Save as reusable template", style = MaterialTheme.typography.titleSmall)
                Text(
                  text = "Keep in your template library for one-tap reuse",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(checked = state.isTemplate, onCheckedChange = viewModel::toggleTemplate)
            }
          }

          Button(
            onClick = { viewModel.save() },
            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("save_task_button"),
            shape = RoundedCornerShape(tokens.buttonCornerRadius),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = tokens.buttonPrimaryBg,
                contentColor = tokens.buttonPrimaryFg,
              ),
          ) {
            Text(
              text = if (state.isTemplate) "Save Template" else "Save Activity",
              style = MaterialTheme.typography.titleMedium,
            )
          }

          Spacer(modifier = Modifier.height(24.dp))
        }
      }
    }
  }

  if (showDatePicker) {
    val pickerState =
      rememberDatePickerState(
        initialSelectedDateMillis =
          state.scheduledDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
      )
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
              viewModel.selectScheduledDate(picked)
            }
            showDatePicker = false
          }
        ) { Text("OK") }
      },
      dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
    ) { DatePicker(state = pickerState) }
  }

  if (showDueDatePicker) {
    val pickerState =
      rememberDatePickerState(
        initialSelectedDateMillis =
          (state.dueDateEpochDay?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now())
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
      )
    DatePickerDialog(
      onDismissRequest = { showDueDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
              viewModel.selectDueDate(picked.toEpochDay())
            }
            showDueDatePicker = false
          }
        ) { Text("Set Due") }
      },
      dismissButton = { TextButton(onClick = { showDueDatePicker = false }) { Text("Cancel") } },
    ) { DatePicker(state = pickerState) }
  }

  if (showCustomDatePicker) {
    val pickerState = rememberDatePickerState()
    DatePickerDialog(
      onDismissRequest = { showCustomDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
              viewModel.toggleCustomDate(picked)
            }
            showCustomDatePicker = false
          }
        ) { Text("Add") }
      },
      dismissButton = { TextButton(onClick = { showCustomDatePicker = false }) { Text("Cancel") } },
    ) { DatePicker(state = pickerState) }
  }

  if (showDeletePrompt) {
    val hasSubtasks = state.subtasks.isNotEmpty()
    AlertDialog(
      onDismissRequest = { showDeletePrompt = false },
      title = { Text("Delete this activity?") },
      text = {
        Text(
          if (hasSubtasks)
            "This task has ${state.subtasks.size} subtask(s). Would you like to delete them together or promote them into standalone tasks?"
          else "This will permanently delete this activity."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showDeletePrompt = false
            viewModel.deleteTask(preserveSubtasksAsStandalone = false)
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text(if (hasSubtasks) "Delete All" else "Delete")
        }
      },
      dismissButton = {
        Row {
          if (hasSubtasks) {
            TextButton(
              onClick = {
                showDeletePrompt = false
                viewModel.deleteTask(preserveSubtasksAsStandalone = true)
              }
            ) {
              Text("Keep Subtasks")
            }
          }
          TextButton(onClick = { showDeletePrompt = false }) { Text("Cancel") }
        }
      },
    )
  }

  if (showNewCategoryDialog) {
    NewCategoryDialog(
      classifications = state.classifications,
      onDismiss = { showNewCategoryDialog = false },
      onCreate = { name, hex, iconKey, cls ->
        showNewCategoryDialog = false
        viewModel.createCustomCategory(name, hex, iconKey, cls)
      },
    )
  }

  if (showNewClassificationDialog) {
    NewClassificationDialog(
      onDismiss = { showNewClassificationDialog = false },
      onCreate = { name, kind ->
        showNewClassificationDialog = false
        viewModel.createCustomClassification(name, kind)
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewCategoryDialog(
  classifications: List<ClassificationEntity>,
  onDismiss: () -> Unit,
  onCreate: (String, String, String, ClassificationEntity) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var selectedHex by remember { mutableStateOf(PastelSwatches.all.first().hex) }
  var selectedIcon by remember { mutableStateOf(ActivityIcon.PALETTE.key) }
  var selectedCls by remember { mutableStateOf(classifications.firstOrNull()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("New Custom Category") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Category name") },
          singleLine = true,
        )
        Text("Default classification", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          classifications.forEach { cls ->
            FilterChip(
              selected = selectedCls?.id == cls.id,
              onClick = { selectedCls = cls },
              label = { Text(cls.name) },
            )
          }
        }
        Text("Color", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PastelSwatches.all.take(6).forEach { swatch ->
            val sel = selectedHex == swatch.hex
            Box(
              modifier =
                Modifier.size(32.dp)
                  .clip(CircleShape)
                  .background(swatch.color)
                  .border(
                    if (sel) 2.dp else 1.dp,
                    if (sel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                    CircleShape,
                  )
                  .clickable { selectedHex = swatch.hex }
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val cls = selectedCls ?: return@Button
          onCreate(name, selectedHex, selectedIcon, cls)
        },
        enabled = name.isNotBlank() && selectedCls != null,
      ) { Text("Create") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewClassificationDialog(
  onDismiss: () -> Unit,
  onCreate: (String, ClassificationKind) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var kind by remember { mutableStateOf(ClassificationKind.PRODUCTIVE) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Custom Classification") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Classification label") },
          placeholder = { Text("e.g., Creative, Study, Rest") },
          singleLine = true,
        )
        Text("Counts in Insights as", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ClassificationKind.entries.forEach { k ->
            FilterChip(
              selected = kind == k,
              onClick = { kind = k },
              label = { Text(k.displayName) },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(onClick = { onCreate(name, kind) }, enabled = name.isNotBlank()) { Text("Save") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
