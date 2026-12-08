package com.example.ui.planner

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.HabitEntity
import com.example.domain.model.HabitCheckInStatus
import com.example.domain.model.HabitScheduleType
import com.example.domain.model.HabitType
import com.example.domain.model.PastelSwatches
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.LocalLittleDaysAccents
import java.time.DayOfWeek

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitsTab(
  onShowSnackbar: (String) -> Unit,
  viewModel: HabitsViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val tokens = LocalDesignTokens.current
  val accents = LocalLittleDaysAccents.current

  var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
  var showEditor by remember { mutableStateOf(false) }
  var deleteTarget by remember { mutableStateOf<HabitEntity?>(null) }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        is HabitsEvent.Message -> onShowSnackbar(event.text)
      }
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 124.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilterChip(
          selected = state.showArchived,
          onClick = { viewModel.toggleShowArchived() },
          label = { Text("Show Archived") },
        )
        Button(
          onClick = {
            editingHabit = null
            showEditor = true
          },
          shape = RoundedCornerShape(tokens.buttonCornerRadius),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = tokens.buttonPrimaryBg,
              contentColor = tokens.buttonPrimaryFg,
            ),
          modifier = Modifier.testTag("add_habit_button"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("New Habit")
        }
      }
    }

    if (state.items.isEmpty()) {
      item {
        PastelCard(tintColor = accents.powderBlue) {
          Text("Build gentle rhythms", style = MaterialTheme.typography.titleMedium)
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Track build or quit habits daily, on chosen weekdays, or X times per week—with skip days that never punish your streak.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    } else {
      items(state.items, key = { it.habit.id }) { item ->
        val h = item.habit
        val tint = PastelSwatches.parseColor(h.colorHex)
        val countToday =
          if (item.todayCheckIn?.status == HabitCheckInStatus.COMPLETED) item.todayCheckIn.completedCount else 0
        val isDoneToday =
          item.todayCheckIn?.status == HabitCheckInStatus.COMPLETED &&
            (h.habitType == HabitType.QUIT || countToday >= h.dailyTargetCount)
        val isSkippedToday = item.todayCheckIn?.status == HabitCheckInStatus.SKIPPED

        PastelCard(tintColor = tint, modifier = Modifier.testTag("habit_card_${h.id}")) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = { viewModel.checkIn(h, increment = 1) },
              modifier = Modifier.size(48.dp).testTag("habit_checkin_${h.id}"),
            ) {
              Icon(
                imageVector =
                  if (isDoneToday) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircleOutline,
                contentDescription = "Check in habit",
                tint = if (isDoneToday) tokens.accent else MaterialTheme.colorScheme.onSurface,
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(h.title, style = MaterialTheme.typography.titleMedium)
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                PastelPillBadge(text = h.habitType.label, color = tint)
                PastelPillBadge(
                  text = "Streak ${item.stats.currentStreak} (Best ${item.stats.longestStreak})",
                  color = accents.butter,
                )
                if (h.habitType == HabitType.BUILD && h.dailyTargetCount > 1) {
                  PastelPillBadge(text = "$countToday/${h.dailyTargetCount} today", color = accents.powderBlue)
                }
                if (isSkippedToday) {
                  PastelPillBadge(text = "Skipped gently", color = MaterialTheme.colorScheme.surfaceVariant)
                }
              }
            }
            IconButton(onClick = { viewModel.skipToday(h) }) {
              Icon(Icons.Outlined.SkipNext, contentDescription = "Skip today without losing streak", modifier = Modifier.size(18.dp))
            }
            IconButton(
              onClick = {
                editingHabit = h
                showEditor = true
              }
            ) {
              Icon(Icons.Outlined.Edit, contentDescription = "Edit habit", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { viewModel.toggleArchive(h) }) {
              Icon(Icons.Outlined.Archive, contentDescription = "Archive habit", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { deleteTarget = h }) {
              Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete habit", modifier = Modifier.size(18.dp))
            }
          }

          Spacer(modifier = Modifier.height(8.dp))
          // 7-day strip + rate
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              item.recentSevenDays.forEach { (date, status) ->
                val bg =
                  when (status) {
                    HabitCheckInStatus.COMPLETED -> tokens.accent
                    HabitCheckInStatus.SKIPPED -> accents.butter
                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                  }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(bg))
                  Text(
                    text = date.dayOfWeek.name.take(1),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
            Text(
              text = "${item.stats.completedThisWeek}/${item.stats.targetThisWeek} wk • ${item.stats.completionRatePercent}%",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }

  if (showEditor) {
    HabitEditorDialog(
      existing = editingHabit,
      goals = state.goals,
      onDismiss = { showEditor = false },
      onSave = { title, desc, hType, sType, mask, timesWk, dailyCnt, hex, goalId, rem ->
        viewModel.saveHabit(editingHabit, title, desc, hType, sType, mask, timesWk, dailyCnt, hex, goalId, rem)
        showEditor = false
      },
    )
  }

  deleteTarget?.let { h ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("Delete \"${h.title}\"?") },
      text = { Text("This deletes the habit and all its check-in history.") },
      confirmButton = {
        Button(
          onClick = {
            viewModel.deleteHabit(h)
            deleteTarget = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { Text("Delete") }
      },
      dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HabitEditorDialog(
  existing: HabitEntity?,
  goals: List<GoalEntity>,
  onDismiss: () -> Unit,
  onSave: (String, String, HabitType, HabitScheduleType, Int, Int, Int, String, Long?, Int?) -> Unit,
) {
  var title by remember { mutableStateOf(existing?.title ?: "") }
  var description by remember { mutableStateOf(existing?.description ?: "") }
  var habitType by remember { mutableStateOf(existing?.habitType ?: HabitType.BUILD) }
  var scheduleType by remember { mutableStateOf(existing?.scheduleType ?: HabitScheduleType.DAILY) }
  var weekdaysMask by remember { mutableIntStateOf(existing?.weekdaysMask ?: 0b1111111) }
  var timesPerWeek by remember { mutableIntStateOf(existing?.targetTimesPerWeek ?: 3) }
  var dailyCount by remember { mutableIntStateOf(existing?.dailyTargetCount ?: 1) }
  var colorHex by remember { mutableStateOf(existing?.colorHex ?: PastelSwatches.all.first().hex) }
  var linkedGoalId by remember { mutableStateOf(existing?.linkedGoalId) }
  var reminderMins by remember { mutableStateOf(existing?.reminderMinutesFromMidnight) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "New Habit" else "Edit Habit") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Habit name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("habit_title_input"),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Why this matters (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          HabitType.entries.forEach { t ->
            FilterChip(selected = habitType == t, onClick = { habitType = t }, label = { Text(t.label) })
          }
        }
        Text("Schedule", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          HabitScheduleType.entries.forEach { s ->
            FilterChip(selected = scheduleType == s, onClick = { scheduleType = s }, label = { Text(s.label) })
          }
        }
        if (scheduleType == HabitScheduleType.SPECIFIC_DAYS) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            DayOfWeek.entries.forEach { d ->
              val bit = 1 shl (d.value - 1)
              FilterChip(
                selected = (weekdaysMask and bit) != 0,
                onClick = {
                  val next = weekdaysMask xor bit
                  weekdaysMask = if (next == 0) bit else next
                },
                label = { Text(d.name.take(2)) },
              )
            }
          }
        } else if (scheduleType == HabitScheduleType.TIMES_PER_WEEK) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(2, 3, 4, 5, 6).forEach { n ->
              FilterChip(selected = timesPerWeek == n, onClick = { timesPerWeek = n }, label = { Text("${n}x/wk") })
            }
          }
        }
        if (habitType == HabitType.BUILD) {
          Text("Daily count target", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1, 2, 3, 5, 8).forEach { c ->
              FilterChip(selected = dailyCount == c, onClick = { dailyCount = c }, label = { Text("${c}x") })
            }
          }
        }
        Text("Reminder", style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FilterChip(selected = reminderMins == null, onClick = { reminderMins = null }, label = { Text("Off") })
          listOf(8 * 60, 12 * 60, 19 * 60, 21 * 60).forEach { m ->
            val hr = m / 60
            val lbl = if (hr < 12) "${hr}AM" else "${hr - 12}PM"
            FilterChip(selected = reminderMins == m, onClick = { reminderMins = m }, label = { Text(lbl) })
          }
        }
        if (goals.isNotEmpty()) {
          Text("Link to Goal", style = MaterialTheme.typography.labelLarge)
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            FilterChip(selected = linkedGoalId == null, onClick = { linkedGoalId = null }, label = { Text("None") })
            goals.forEach { g ->
              FilterChip(selected = linkedGoalId == g.id, onClick = { linkedGoalId = g.id }, label = { Text(g.title) })
            }
          }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          PastelSwatches.all.take(6).forEach { s ->
            val sel = colorHex == s.hex
            Box(
              modifier =
                Modifier.size(28.dp)
                  .clip(CircleShape)
                  .background(s.color)
                  .border(
                    if (sel) 2.dp else 1.dp,
                    if (sel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                    CircleShape,
                  )
                  .clickable { colorHex = s.hex }
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(title, description, habitType, scheduleType, weekdaysMask, timesPerWeek, dailyCount, colorHex, linkedGoalId, reminderMins)
        },
        enabled = title.isNotBlank(),
        modifier = Modifier.testTag("save_habit_button"),
      ) { Text("Save") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
