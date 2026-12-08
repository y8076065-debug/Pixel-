package com.example.ui.planner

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TimelineEntryEntity
import com.example.domain.model.PastelSwatches
import com.example.domain.model.TimelineStatus
import com.example.domain.planner.TimelineRenderBlock
import com.example.ui.components.Formatters
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.LocalLittleDaysAccents
import java.time.LocalDate

@Composable
fun TimelineTab(
  onShowSnackbar: (String) -> Unit,
  viewModel: TimelineViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val tokens = LocalDesignTokens.current
  val accents = LocalLittleDaysAccents.current

  var showBlockDialog by remember { mutableStateOf(false) }
  var editingEntry by remember { mutableStateOf<TimelineEntryEntity?>(null) }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        is TimelineEvent.Message -> onShowSnackbar(event.text)
      }
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 124.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      PastelCard(tintColor = accents.warmCream) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = { viewModel.stepDay(-1) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day")
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = Formatters.formatFullDate(state.selectedDate),
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "${state.layout.timedBlocks.size} timed • ${state.layout.allDayBlocks.size} all-day",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(onClick = { viewModel.stepDay(1) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day")
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(
          onClick = {
            editingEntry = null
            showBlockDialog = true
          },
          modifier = Modifier.fillMaxWidth().testTag("add_timeline_block_button"),
          shape = RoundedCornerShape(tokens.buttonCornerRadius),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = tokens.buttonPrimaryBg,
              contentColor = tokens.buttonPrimaryFg,
            ),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Add Time Block")
        }
      }
    }

    if (state.layout.allDayBlocks.isNotEmpty()) {
      item {
        Text("All Day", style = MaterialTheme.typography.titleSmall)
      }
      items(state.layout.allDayBlocks, key = { it.stableKey }) { block ->
        TimelineBlockCard(
          block = block,
          onCycleStatus = {
            block.entryId?.let { id -> viewModel.cycleStatus(id, block.status) }
          },
          onEdit = {
            block.entryId?.let { id ->
              editingEntry = state.rawManualEntries.firstOrNull { it.id == id }
              if (editingEntry != null) showBlockDialog = true
            }
          },
          onDelete = { block.entryId?.let { viewModel.deleteBlock(it) } },
        )
      }
    }

    if (state.layout.timedBlocks.isEmpty()) {
      item {
        PastelCard {
          Text("Open day timeline", style = MaterialTheme.typography.titleMedium)
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Scheduled tasks, calendar events, focus sessions, and manual time blocks appear here in chronological order.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    } else {
      items(state.layout.timedBlocks, key = { it.stableKey }) { block ->
        TimelineBlockCard(
          block = block,
          onCycleStatus = {
            block.entryId?.let { id -> viewModel.cycleStatus(id, block.status) }
          },
          onEdit = {
            block.entryId?.let { id ->
              editingEntry = state.rawManualEntries.firstOrNull { it.id == id }
              if (editingEntry != null) showBlockDialog = true
            }
          },
          onDelete = { block.entryId?.let { viewModel.deleteBlock(it) } },
        )
      }
    }
  }

  if (showBlockDialog) {
    TimelineBlockEditorDialog(
      existing = editingEntry,
      categories = state.categories,
      selectedDate = state.selectedDate,
      onDismiss = { showBlockDialog = false },
      onSave = { title, desc, startMins, durMins, allDay, cat, hex ->
        viewModel.saveBlock(editingEntry, title, desc, startMins, durMins, allDay, cat, hex, state.selectedDate)
        showBlockDialog = false
      },
    )
  }
}

@Composable
private fun TimelineBlockCard(
  block: TimelineRenderBlock,
  onCycleStatus: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val tint = PastelSwatches.parseColor(block.colorHex)
  val startLabel = formatMinutesClock(block.startMinutes)
  val endLabel = formatMinutesClock((block.startMinutes + block.durationMinutes).coerceAtMost(1440))

  PastelCard(tintColor = tint, modifier = Modifier.fillMaxWidth().testTag("timeline_block_${block.stableKey}")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (block.isAllDay) "All day" else "$startLabel – $endLabel (${block.actualTotalMinutes}m)",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(block.title, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          PastelPillBadge(text = block.sourceType.label, color = tint)
          if (block.laneCount > 1) {
            PastelPillBadge(
              text = "Overlap lane ${block.laneIndex + 1}/${block.laneCount}",
              color = MaterialTheme.colorScheme.surfaceVariant,
            )
          }
          if (block.entryId != null) {
            PastelPillBadge(text = block.status.label, color = MaterialTheme.colorScheme.secondaryContainer)
          }
        }
      }

      if (block.entryId != null && !block.isMidnightContinuation) {
        Row {
          OutlinedButton(
            onClick = onCycleStatus,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Text(
              text =
                when (block.status) {
                  TimelineStatus.PLANNED -> "Start"
                  TimelineStatus.IN_PROGRESS -> "Done"
                  TimelineStatus.COMPLETED -> "Skip"
                  TimelineStatus.SKIPPED -> "Reset"
                },
              style = MaterialTheme.typography.labelSmall,
            )
          }
          IconButton(onClick = onEdit) {
            Icon(Icons.Outlined.Edit, contentDescription = "Edit block", modifier = Modifier.size(18.dp))
          }
          IconButton(onClick = onDelete) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete block", modifier = Modifier.size(18.dp))
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimelineBlockEditorDialog(
  existing: TimelineEntryEntity?,
  categories: List<CategoryEntity>,
  selectedDate: LocalDate,
  onDismiss: () -> Unit,
  onSave: (String, String, Int, Int, Boolean, CategoryEntity?, String) -> Unit,
) {
  var title by remember { mutableStateOf(existing?.title ?: "") }
  var description by remember { mutableStateOf(existing?.description ?: "") }
  var isAllDay by remember { mutableStateOf(existing?.isAllDay ?: false) }
  var startMinutes by remember { mutableIntStateOf(existing?.startMinutesFromMidnight ?: 9 * 60) }
  var durationMinutes by remember { mutableIntStateOf(existing?.durationMinutes ?: 60) }
  var selectedCat by remember {
    mutableStateOf(categories.firstOrNull { it.name == existing?.categoryNameSnapshot } ?: categories.firstOrNull())
  }
  var colorHex by remember { mutableStateOf(existing?.colorHex ?: selectedCat?.colorHex ?: PastelSwatches.all.first().hex) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "New Time Block" else "Edit Time Block") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = Formatters.formatShortDate(selectedDate),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Block title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("timeline_title_input"),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Notes (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("All-day block", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = isAllDay, onCheckedChange = { isAllDay = it })
        }
        if (!isAllDay) {
          Text("Start Time: ${formatMinutesClock(startMinutes)}", style = MaterialTheme.typography.labelLarge)
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf(7, 8, 9, 10, 12, 14, 16, 18, 20, 22).forEach { hr ->
              val m = hr * 60
              FilterChip(
                selected = startMinutes == m,
                onClick = { startMinutes = m },
                label = { Text(formatMinutesClock(m)) },
              )
            }
          }
          Text("Duration: ${durationMinutes}m", style = MaterialTheme.typography.labelLarge)
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf(15, 30, 45, 60, 90, 120, 180).forEach { d ->
              FilterChip(
                selected = durationMinutes == d,
                onClick = { durationMinutes = d },
                label = { Text("${d}m") },
              )
            }
          }
        }
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          categories.forEach { cat ->
            FilterChip(
              selected = selectedCat?.id == cat.id,
              onClick = {
                selectedCat = cat
                colorHex = cat.colorHex
              },
              label = { Text(cat.name) },
            )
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
        onClick = { onSave(title, description, startMinutes, durationMinutes, isAllDay, selectedCat, colorHex) },
        enabled = title.isNotBlank(),
        modifier = Modifier.testTag("save_timeline_button"),
      ) { Text("Save") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

fun formatMinutesClock(totalMinutes: Int): String {
  val safe = totalMinutes.coerceIn(0, 1440)
  val h24 = (safe / 60) % 24
  val m = safe % 60
  val suffix = if (h24 < 12) "AM" else "PM"
  val h12 = when {
    h24 == 0 -> 12
    h24 > 12 -> h24 - 12
    else -> h24
  }
  return String.format("%d:%02d %s", h12, m, suffix)
}
