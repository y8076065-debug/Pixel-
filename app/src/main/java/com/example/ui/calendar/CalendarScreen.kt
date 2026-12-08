package com.example.ui.calendar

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.DailyJournalEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.domain.model.CalendarViewMode
import com.example.domain.model.EventRecurrenceType
import com.example.domain.model.MoodType
import com.example.domain.model.PastelSwatches
import com.example.domain.model.WeekStartDay
import com.example.domain.planner.ExpandedEventOccurrence
import com.example.timer.formatDuration
import com.example.ui.components.Formatters
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.planner.formatMinutesClock
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLittleDaysAccents
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
  onAddTaskForDate: (epochDay: Long) -> Unit,
  onShowSnackbar: (String) -> Unit,
  embeddedInPlanner: Boolean = false,
  viewModel: CalendarViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  var showCopyDatePicker by remember { mutableStateOf(false) }
  var editingSession by remember { mutableStateOf<TimerSessionEntity?>(null) }
  var showJournalDialog by remember { mutableStateOf(false) }
  var showEventEditor by remember { mutableStateOf(false) }
  var editingEventOcc by remember { mutableStateOf<ExpandedEventOccurrence?>(null) }
  var deletingEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        is CalendarEvent.Message -> onShowSnackbar(event.text)
      }
    }
  }

  val tokens = com.example.ui.theme.LocalDesignTokens.current
  val accents = LocalLittleDaysAccents.current
  val today = remember { LocalDate.now() }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
      contentPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = if (embeddedInPlanner) 8.dp else 12.dp,
        bottom = 124.dp,
      ),
      verticalArrangement = Arrangement.spacedBy(tokens.sectionSpacing),
    ) {
      if (!embeddedInPlanner) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Calendar & History",
              style = MaterialTheme.typography.displayMedium,
            )
            TextButton(onClick = { viewModel.jumpToToday() }) {
              Text("Today")
            }
          }
        }
      }

      // View mode switcher: Month / Week / Day / Agenda
      item {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          CalendarViewMode.entries.forEachIndexed { idx, mode ->
            SegmentedButton(
              selected = state.viewMode == mode,
              onClick = { viewModel.selectViewMode(mode) },
              shape = SegmentedButtonDefaults.itemShape(idx, CalendarViewMode.entries.size),
              modifier = Modifier.testTag("calendar_mode_${mode.name}"),
            ) {
              Text(mode.label)
            }
          }
        }
      }

      when (state.viewMode) {
        CalendarViewMode.MONTH -> {
          item {
            PastelCard(tintColor = accents.warmCream) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                IconButton(
                  onClick = { viewModel.previousMonth() },
                  modifier = Modifier.size(48.dp).testTag("calendar_prev_month"),
                ) {
                  Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                }
                Text(
                  text = state.currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                  style = MaterialTheme.typography.headlineSmall,
                )
                IconButton(
                  onClick = { viewModel.nextMonth() },
                  modifier = Modifier.size(48.dp).testTag("calendar_next_month"),
                ) {
                  Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                }
              }

              Spacer(modifier = Modifier.height(8.dp))

              val weekDays =
                if (state.preferences.weekStartDay == WeekStartDay.SUNDAY) {
                  listOf(
                    DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
                    DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY,
                  )
                } else {
                  listOf(
                    DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                    DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY,
                  )
                }

              Row(modifier = Modifier.fillMaxWidth()) {
                weekDays.forEach { d ->
                  Text(
                    text = d.name.take(2),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              Spacer(modifier = Modifier.height(6.dp))
              MonthGrid(
                month = state.currentMonth,
                firstDayOfWeek = weekDays.first(),
                selectedDate = state.selectedDate,
                today = today,
                markers = state.dayMarkers,
                onSelectDate = viewModel::selectDate,
              )
            }
          }
        }

        CalendarViewMode.WEEK -> {
          items(state.weekEventsByDate, key = { "wk_${it.first.toEpochDay()}" }) { (day, events) ->
            val selected = day == state.selectedDate
            PastelCard(
              tintColor = if (selected) accents.lavender else null,
              onClick = { viewModel.selectDate(day) },
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(Formatters.formatFullDate(day), style = MaterialTheme.typography.titleSmall)
                Text("${events.size} event(s)", style = MaterialTheme.typography.labelMedium)
              }
              events.forEach { occ ->
                Spacer(modifier = Modifier.height(4.dp))
                CalendarEventMiniRow(
                  occ = occ,
                  onEdit = {
                    editingEventOcc = occ
                    showEventEditor = true
                  },
                )
              }
            }
          }
        }

        CalendarViewMode.DAY -> {
          // Day view header falls through directly into Selected Day Overview & Events below
        }

        CalendarViewMode.AGENDA -> {
          item { Text("Upcoming 30-Day Agenda", style = MaterialTheme.typography.titleLarge) }
          if (state.agendaEvents.isEmpty()) {
            item {
              PastelCard {
                Text("No upcoming events in the next 30 days.", style = MaterialTheme.typography.bodyMedium)
              }
            }
          } else {
            items(state.agendaEvents, key = { "ag_${it.event.id}_${it.occurrenceDate.toEpochDay()}" }) { occ ->
              CalendarEventCard(
                occ = occ,
                showDate = true,
                onEdit = {
                  editingEventOcc = occ
                  showEventEditor = true
                },
                onDelete = { deletingEvent = occ.event },
              )
            }
          }
        }
      }

      // Selected Day Overview Header + Actions
      item {
        PastelCard(tintColor = accents.lavender) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = Formatters.formatDateWithStyle(state.selectedDate, state.preferences.clockConfig.dateFormatStyle),
                style = MaterialTheme.typography.headlineSmall,
              )
              Text(
                text =
                  if (state.selectedDateTotalSeconds > 0L)
                    "Tracked ${Formatters.formatHumanDuration(state.selectedDateTotalSeconds)}"
                  else "No tracked sessions recorded",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          if (state.selectedDateCategoryBreakdown.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(10.dp)),
              horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              state.selectedDateCategoryBreakdown.forEach { item ->
                Box(
                  modifier =
                    Modifier.weight(item.percentage.coerceAtLeast(0.04f))
                      .height(10.dp)
                      .background(PastelSwatches.parseColor(item.colorHex))
                )
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              state.selectedDateCategoryBreakdown.forEach { cat ->
                PastelPillBadge(
                  text = "${cat.categoryName} • ${Formatters.formatHumanDuration(cat.totalSeconds)}",
                  color = PastelSwatches.parseColor(cat.colorHex),
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                editingEventOcc = null
                showEventEditor = true
              },
              shape = RoundedCornerShape(tokens.buttonCornerRadius),
              border = BorderStroke(1.dp, tokens.cardBorder),
              modifier = Modifier.height(48.dp).testTag("add_event_button"),
            ) {
              Icon(Icons.Outlined.Event, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Add Event")
            }

            OutlinedButton(
              onClick = { onAddTaskForDate(state.selectedDate.toEpochDay()) },
              shape = RoundedCornerShape(tokens.buttonCornerRadius),
              border = BorderStroke(1.dp, tokens.cardBorder),
              modifier = Modifier.height(48.dp),
            ) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Add Activity")
            }

            if (state.selectedDatePlans.isNotEmpty()) {
              OutlinedButton(
                onClick = { showCopyDatePicker = true },
                shape = RoundedCornerShape(tokens.buttonCornerRadius),
                border = BorderStroke(1.dp, tokens.cardBorder),
                modifier = Modifier.height(48.dp).testTag("copy_day_checklist_button"),
              ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy Checklist")
              }
            }

            OutlinedButton(
              onClick = { showJournalDialog = true },
              shape = RoundedCornerShape(tokens.buttonCornerRadius),
              border = BorderStroke(1.dp, tokens.cardBorder),
              modifier = Modifier.height(48.dp).testTag("open_journal_button"),
            ) {
              Icon(Icons.Outlined.Book, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(if (state.selectedDateJournal != null) "Edit Journal" else "Daily Journal")
            }
          }
        }
      }

      // Events on Selected Date
      if (state.selectedDateEvents.isNotEmpty()) {
        item {
          Text("Events (${state.selectedDateEvents.size})", style = MaterialTheme.typography.titleLarge)
        }
        items(state.selectedDateEvents, key = { "ev_${it.event.id}_${it.occurrenceDate.toEpochDay()}" }) { occ ->
          CalendarEventCard(
            occ = occ,
            showDate = false,
            onEdit = {
              editingEventOcc = occ
              showEventEditor = true
            },
            onDelete = { deletingEvent = occ.event },
          )
        }
      }

      // Daily Journal Preview if present
      state.selectedDateJournal?.let { journal ->
        item {
          PastelCard(tintColor = accents.blush, onClick = { showJournalDialog = true }) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Daily Reflection", style = MaterialTheme.typography.titleMedium)
              journal.mood?.let { m ->
                PastelPillBadge(text = "${m.emoji} ${m.label}", color = accents.blush)
              }
            }
            if (journal.accomplishedText.isNotBlank()) {
              Spacer(modifier = Modifier.height(6.dp))
              Text("Accomplished: ${journal.accomplishedText}", style = MaterialTheme.typography.bodyMedium)
            }
            if (journal.learnedText.isNotBlank()) {
              Spacer(modifier = Modifier.height(4.dp))
              Text("Learned: ${journal.learnedText}", style = MaterialTheme.typography.bodySmall)
            }
            if (journal.feelingText.isNotBlank()) {
              Spacer(modifier = Modifier.height(4.dp))
              Text("Felt: ${journal.feelingText}", style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }

      // Checklist for selected date
      item {
        Text(
          text = "Checklist (${state.selectedDatePlans.count { it.isCompleted }}/${state.selectedDatePlans.size})",
          style = MaterialTheme.typography.titleLarge,
        )
      }

      if (state.selectedDatePlans.isEmpty()) {
        item {
          PastelCard {
            Text(
              text = "No planned activities for this day.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        items(state.selectedDatePlans, key = { "cal_plan_${it.id}" }) { plan ->
          val tint = PastelSwatches.parseColor(plan.colorHex)
          PastelCard(tintColor = tint) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = { viewModel.togglePlanCompleted(plan) },
                modifier = Modifier.size(48.dp),
              ) {
                Icon(
                  imageVector =
                    if (plan.isCompleted) Icons.Filled.CheckCircle
                    else Icons.Outlined.CheckCircleOutline,
                  contentDescription = "Toggle completion",
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = plan.title,
                  style = MaterialTheme.typography.titleMedium,
                  textDecoration = if (plan.isCompleted) TextDecoration.LineThrough else null,
                )
                Text(
                  text = "${plan.categoryName} • Goal ${Formatters.formatMinutesLabel(plan.targetDurationMinutes)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // Recorded Activity History for selected date
      item {
        Text(
          text = "Recorded Sessions (${state.selectedDateSessions.size})",
          style = MaterialTheme.typography.titleLarge,
        )
      }

      if (state.selectedDateSessions.isEmpty()) {
        item {
          PastelCard {
            Text(
              text = "No tracked sessions on this date.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        items(state.selectedDateSessions, key = { "cal_sess_${it.id}" }) { session ->
          val tint = PastelSwatches.parseColor(session.colorHex)
          PastelCard(tintColor = tint) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(session.activityNameSnapshot, style = MaterialTheme.typography.titleMedium)
                Text(
                  text =
                    "${session.categoryNameSnapshot} • ${Formatters.formatTimestamp(session.startTimestampMillis, state.preferences.use24HourFormat)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (session.notes.isNotBlank()) {
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = session.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
              Text(
                text = formatDuration(session.actualActiveSeconds),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.titleSmall,
              )
              IconButton(onClick = { editingSession = session }) {
                Icon(Icons.Outlined.Edit, contentDescription = "Edit session record")
              }
            }
          }
        }
      }
    }
  }

  if (showEventEditor) {
    CalendarEventEditorDialog(
      existingOcc = editingEventOcc,
      defaultDate = state.selectedDate,
      onDismiss = { showEventEditor = false },
      onSave = { editSingleOnly, title, desc, loc, allDay, startMins, durMins, hex, rec, rem ->
        viewModel.saveCalendarEvent(
          existing = editingEventOcc?.event,
          occurrenceDate = editingEventOcc?.occurrenceDate ?: state.selectedDate,
          editSingleOccurrenceOnly = editSingleOnly,
          title = title,
          description = desc,
          location = loc,
          isAllDay = allDay,
          startMinutes = startMins,
          durationMinutes = durMins,
          colorHex = hex,
          recurrenceType = rec,
          reminderMinutesBefore = rem,
        )
        showEventEditor = false
      },
    )
  }

  deletingEvent?.let { ev ->
    val isRecurring = ev.recurrenceType != EventRecurrenceType.NONE
    AlertDialog(
      onDismissRequest = { deletingEvent = null },
      title = { Text("Delete \"${ev.title}\"?") },
      text = {
        Text(
          if (isRecurring) "Delete just this event rule or the whole recurring series?"
          else "This will permanently remove this calendar event."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.deleteCalendarEvent(ev, wholeSeries = isRecurring)
            deletingEvent = null
          }
        ) { Text(if (isRecurring) "Delete Series" else "Delete") }
      },
      dismissButton = { TextButton(onClick = { deletingEvent = null }) { Text("Cancel") } },
    )
  }

  if (showCopyDatePicker) {
    val pickerState = rememberDatePickerState()
    DatePickerDialog(
      onDismissRequest = { showCopyDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              val target = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
              viewModel.copySelectedDayChecklistTo(target)
            }
            showCopyDatePicker = false
          }
        ) {
          Text("Copy Here")
        }
      },
      dismissButton = {
        TextButton(onClick = { showCopyDatePicker = false }) { Text("Cancel") }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }

  editingSession?.let { session ->
    EditSessionRecordDialog(
      session = session,
      categories = state.categories,
      onDismiss = { editingSession = null },
      onSave = { name, mins, cat, notes ->
        viewModel.updateHistoricalSession(session, name, mins, cat, notes)
        editingSession = null
      },
      onDelete = {
        viewModel.deleteHistoricalSession(session)
        editingSession = null
      },
    )
  }

  if (showJournalDialog) {
    DailyJournalDialog(
      date = state.selectedDate,
      existing = state.selectedDateJournal,
      onDismiss = { showJournalDialog = false },
      onSave = { acc, lrn, feel, tom, mood ->
        viewModel.saveJournal(acc, lrn, feel, tom, mood)
        showJournalDialog = false
      },
    )
  }
}

@Composable
private fun CalendarEventMiniRow(
  occ: ExpandedEventOccurrence,
  onEdit: () -> Unit,
) {
  val ev = occ.event
  val timeStr =
    if (ev.isAllDay || ev.startMinutesFromMidnight == null) "All day"
    else formatMinutesClock(ev.startMinutesFromMidnight)
  Row(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onEdit),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(
      modifier = Modifier.size(8.dp).clip(CircleShape).background(PastelSwatches.parseColor(ev.colorHex))
    )
    Text(text = "$timeStr • ${ev.title}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    if (occ.hasConflict) {
      Icon(Icons.Outlined.WarningAmber, contentDescription = "Overlap", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.error)
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarEventCard(
  occ: ExpandedEventOccurrence,
  showDate: Boolean,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val ev = occ.event
  val tint = PastelSwatches.parseColor(ev.colorHex)
  val timeStr =
    if (ev.isAllDay || ev.startMinutesFromMidnight == null) "All day"
    else "${formatMinutesClock(ev.startMinutesFromMidnight)} (${ev.durationMinutes}m)"

  PastelCard(tintColor = tint) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      Column(modifier = Modifier.weight(1f)) {
        if (showDate) {
          Text(Formatters.formatShortDate(occ.occurrenceDate), style = MaterialTheme.typography.labelSmall)
        }
        Text(ev.title, style = MaterialTheme.typography.titleMedium)
        Text(
          text = if (ev.location.isNotBlank()) "$timeStr • ${ev.location}" else timeStr,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          if (ev.recurrenceType != EventRecurrenceType.NONE) {
            PastelPillBadge(text = ev.recurrenceType.label, color = tint)
          }
          if (occ.hasConflict) {
            PastelPillBadge(text = "Time overlap", color = MaterialTheme.colorScheme.errorContainer)
          }
        }
      }
      IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, contentDescription = "Edit event", modifier = Modifier.size(18.dp)) }
      IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete event", modifier = Modifier.size(18.dp)) }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarEventEditorDialog(
  existingOcc: ExpandedEventOccurrence?,
  defaultDate: LocalDate,
  onDismiss: () -> Unit,
  onSave: (Boolean, String, String, String, Boolean, Int?, Int, String, EventRecurrenceType, Int?) -> Unit,
) {
  val existing = existingOcc?.event
  var title by remember { mutableStateOf(existing?.title ?: "") }
  var description by remember { mutableStateOf(existing?.description ?: "") }
  var location by remember { mutableStateOf(existing?.location ?: "") }
  var isAllDay by remember { mutableStateOf(existing?.isAllDay ?: false) }
  var startMinutes by remember { mutableIntStateOf(existing?.startMinutesFromMidnight ?: 10 * 60) }
  var durationMinutes by remember { mutableIntStateOf(existing?.durationMinutes ?: 60) }
  var colorHex by remember { mutableStateOf(existing?.colorHex ?: "#B6D2EF") }
  var recurrence by remember { mutableStateOf(existing?.recurrenceType ?: EventRecurrenceType.NONE) }
  var reminderBefore by remember { mutableStateOf(existing?.reminderMinutesBefore) }
  var editSingleOnly by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "New Calendar Event" else "Edit Event") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(Formatters.formatShortDate(existingOcc?.occurrenceDate ?: defaultDate), style = MaterialTheme.typography.labelMedium)
        if (existing != null && existing.recurrenceType != EventRecurrenceType.NONE) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Edit only this occurrence", style = MaterialTheme.typography.bodySmall)
            Switch(checked = editSingleOnly, onCheckedChange = { editSingleOnly = it })
          }
        }
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Event title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("event_title_input"),
        )
        OutlinedTextField(
          value = location,
          onValueChange = { location = it },
          label = { Text("Location (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Notes (optional)") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("All day event", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = isAllDay, onCheckedChange = { isAllDay = it })
        }
        if (!isAllDay) {
          Text("Start: ${formatMinutesClock(startMinutes)}", style = MaterialTheme.typography.labelLarge)
          Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(8, 9, 10, 11, 13, 15, 17, 19).forEach { hr ->
              val m = hr * 60
              FilterChip(selected = startMinutes == m, onClick = { startMinutes = m }, label = { Text(formatMinutesClock(m)) })
            }
          }
          Text("Duration: ${durationMinutes}m", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(30, 60, 90, 120).forEach { d ->
              FilterChip(selected = durationMinutes == d, onClick = { durationMinutes = d }, label = { Text("${d}m") })
            }
          }
        }
        Text("Repeats", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          EventRecurrenceType.entries.forEach { r ->
            FilterChip(selected = recurrence == r, onClick = { recurrence = r }, label = { Text(r.label) })
          }
        }
        if (!isAllDay) {
          Text("Reminder", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = reminderBefore == null, onClick = { reminderBefore = null }, label = { Text("Off") })
            listOf(10, 30, 60).forEach { m ->
              FilterChip(selected = reminderBefore == m, onClick = { reminderBefore = m }, label = { Text("${m}m before") })
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(editSingleOnly, title, description, location, isAllDay, if (isAllDay) null else startMinutes, durationMinutes, colorHex, recurrence, reminderBefore)
        },
        enabled = title.isNotBlank(),
        modifier = Modifier.testTag("save_event_button"),
      ) { Text("Save") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun MonthGrid(
  month: YearMonth,
  firstDayOfWeek: DayOfWeek,
  selectedDate: LocalDate,
  today: LocalDate,
  markers: Map<Long, CalendarDayMarker>,
  onSelectDate: (LocalDate) -> Unit,
) {
  val firstOfMonth = month.atDay(1)
  val offset = ((firstOfMonth.dayOfWeek.value - firstDayOfWeek.value) + 7) % 7
  val daysInMonth = month.lengthOfMonth()
  val totalCells = offset + daysInMonth
  val rows = (totalCells + 6) / 7

  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    for (row in 0 until rows) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (col in 0 until 7) {
          val cellIndex = row * 7 + col
          val dayNum = cellIndex - offset + 1
          if (dayNum in 1..daysInMonth) {
            val date = month.atDay(dayNum)
            val epoch = date.toEpochDay()
            val isSelected = date == selectedDate
            val isToday = date == today
            val marker = markers[epoch]

            Box(
              modifier =
                Modifier.weight(1f)
                  .aspectRatio(1f)
                  .clip(RoundedCornerShape(14.dp))
                  .background(
                    when {
                      isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                      isToday -> MaterialTheme.colorScheme.surfaceVariant
                      else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.01f)
                    }
                  )
                  .then(
                    if (isSelected)
                      Modifier.border(
                        1.5.dp,
                        MaterialTheme.colorScheme.onSurface,
                        RoundedCornerShape(14.dp),
                      )
                    else Modifier
                  )
                  .clickable { onSelectDate(date) }
                  .testTag("calendar_day_$dayNum"),
              contentAlignment = Alignment.Center,
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = dayNum.toString(),
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                  marker?.indicatorColors?.forEach { hex ->
                    Box(
                      modifier =
                        Modifier.size(5.dp)
                          .clip(CircleShape)
                          .background(PastelSwatches.parseColor(hex))
                    )
                  }
                  if (marker?.hasJournal == true && marker.indicatorColors.isEmpty()) {
                    Box(
                      modifier =
                        Modifier.size(5.dp)
                          .clip(CircleShape)
                          .background(MaterialTheme.colorScheme.secondary)
                    )
                  }
                }
              }
            }
          } else {
            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
          }
        }
      }
    }
  }
}

@Composable
private fun EditSessionRecordDialog(
  session: TimerSessionEntity,
  categories: List<CategoryEntity>,
  onDismiss: () -> Unit,
  onSave: (String, Int, CategoryEntity?, String) -> Unit,
  onDelete: () -> Unit,
) {
  var name by remember { mutableStateOf(session.activityNameSnapshot) }
  var minutesText by remember {
    mutableStateOf(((session.actualActiveSeconds / 60L).coerceAtLeast(1L)).toString())
  }
  var selectedCategory by remember {
    mutableStateOf(categories.firstOrNull { it.name == session.categoryNameSnapshot })
  }
  var notes by remember { mutableStateOf(session.notes) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Edit Session Record") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Activity name") },
          singleLine = true,
        )
        OutlinedTextField(
          value = minutesText,
          onValueChange = { minutesText = it.filter { ch -> ch.isDigit() } },
          label = { Text("Tracked minutes") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
        )
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          categories.forEach { cat ->
            FilterChip(
              selected = selectedCategory?.id == cat.id,
              onClick = { selectedCategory = cat },
              label = { Text(cat.name) },
            )
          }
        }
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Session notes") },
          minLines = 2,
        )
        TextButton(onClick = onDelete) {
          Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
          Spacer(modifier = Modifier.width(4.dp))
          Text("Delete this session")
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(name, minutesText.toIntOrNull() ?: 1, selectedCategory, notes)
        }
      ) {
        Text("Save")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyJournalDialog(
  date: LocalDate,
  existing: DailyJournalEntity?,
  onDismiss: () -> Unit,
  onSave: (String, String, String, String, MoodType?) -> Unit,
) {
  var accomplished by remember { mutableStateOf(existing?.accomplishedText ?: "") }
  var learned by remember { mutableStateOf(existing?.learnedText ?: "") }
  var feeling by remember { mutableStateOf(existing?.feelingText ?: "") }
  var tomorrow by remember { mutableStateOf(existing?.tomorrowNotesText ?: "") }
  var mood by remember { mutableStateOf(existing?.mood) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Column {
        Text("Daily Journal")
        Text(
          text = Formatters.formatFullDate(date),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("How did today feel? (optional)", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          MoodType.entries.forEach { m ->
            FilterChip(
              selected = mood == m,
              onClick = { mood = if (mood == m) null else m },
              label = { Text("${m.emoji} ${m.label}") },
            )
          }
        }
        OutlinedTextField(
          value = accomplished,
          onValueChange = { accomplished = it },
          label = { Text("What I accomplished") },
          minLines = 2,
        )
        OutlinedTextField(
          value = learned,
          onValueChange = { learned = it },
          label = { Text("What I learned") },
          minLines = 2,
        )
        OutlinedTextField(
          value = feeling,
          onValueChange = { feeling = it },
          label = { Text("How my day felt") },
          minLines = 2,
        )
        OutlinedTextField(
          value = tomorrow,
          onValueChange = { tomorrow = it },
          label = { Text("Notes for tomorrow") },
          minLines = 2,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(accomplished, learned, feeling, tomorrow, mood) },
        modifier = Modifier.testTag("save_journal_button"),
      ) {
        Text("Save Journal")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
  )
}
