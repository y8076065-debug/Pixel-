package com.example.ui.planner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.PastelSwatches
import com.example.domain.model.TaskPriority
import com.example.ui.components.Formatters
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.LocalLittleDaysAccents
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun TodoTab(
  onAddTask: () -> Unit,
  onEditTask: (Long) -> Unit,
  onShowSnackbar: (String) -> Unit,
  viewModel: TodoViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val tokens = LocalDesignTokens.current
  val accents = LocalLittleDaysAccents.current

  var showSortMenu by remember { mutableStateOf(false) }
  var moveDateTask by remember { mutableStateOf<TaskWithSubtasks?>(null) }
  var deleteTarget by remember { mutableStateOf<TaskWithSubtasks?>(null) }
  var confirmBulkDelete by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        is TodoEvent.Message -> onShowSnackbar(event.text)
      }
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    if (state.isSelectionMode) {
      Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = accents.lavender.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, tokens.cardBorder),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { viewModel.clearSelection() }) {
              Icon(Icons.Filled.Close, contentDescription = "Cancel selection")
            }
            Text("${state.selectedTaskIds.size} selected", style = MaterialTheme.typography.titleSmall)
          }
          Row {
            IconButton(onClick = { viewModel.bulkArchiveSelected() }) {
              Icon(Icons.Outlined.Archive, contentDescription = "Bulk archive")
            }
            IconButton(onClick = { confirmBulkDelete = true }) {
              Icon(Icons.Outlined.DeleteOutline, contentDescription = "Bulk delete")
            }
          }
        }
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 124.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // View switcher & Add button
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            TodoViewFilter.entries.forEach { vf ->
              FilterChip(
                selected = state.viewFilter == vf,
                onClick = { viewModel.setViewFilter(vf) },
                label = { Text(vf.label) },
                modifier = Modifier.testTag("todo_view_${vf.name}"),
              )
            }
          }
          Spacer(modifier = Modifier.width(6.dp))
          IconButton(onClick = onAddTask, modifier = Modifier.testTag("todo_add_button")) {
            Icon(Icons.Filled.Add, contentDescription = "Add task")
          }
        }
      }

      // Priority / Overdue / Sort row
      item {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TaskPriority.entries.forEach { p ->
            FilterChip(
              selected = state.priorityFilter == p,
              onClick = { viewModel.setPriorityFilter(p) },
              label = { Text(p.label) },
            )
          }
          FilterChip(
            selected = state.onlyOverdue,
            onClick = { viewModel.toggleOnlyOverdue() },
            label = { Text("Overdue") },
          )
          state.categoriesAvailable.forEach { cat ->
            FilterChip(
              selected = state.categoryFilter == cat,
              onClick = { viewModel.setCategoryFilter(cat) },
              label = { Text(cat) },
            )
          }
          Surface(
            onClick = { showSortMenu = true },
            shape = RoundedCornerShape(12.dp),
            color = tokens.cardFill,
            border = BorderStroke(1.dp, tokens.cardBorder),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Outlined.Sort, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(state.sortOrder.label, style = MaterialTheme.typography.labelMedium)
            }
            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
              TodoSortOrder.entries.forEach { ord ->
                DropdownMenuItem(
                  text = { Text(ord.label) },
                  onClick = {
                    viewModel.setSortOrder(ord)
                    showSortMenu = false
                  },
                )
              }
            }
          }
        }
      }

      if (state.items.isEmpty()) {
        item {
          PastelCard(tintColor = accents.butter) {
            Text(
              text = "No tasks in ${state.viewFilter.label.lowercase()}",
              style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Add a gentle task with subtasks, due date, and priority when ready.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(onClick = onAddTask, shape = RoundedCornerShape(tokens.buttonCornerRadius)) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("New Task")
            }
          }
        }
      } else {
        items(state.items, key = { it.task.id }) { item ->
          val t = item.task
          val tint = PastelSwatches.parseColor(t.colorHex)
          val selected = t.id in state.selectedTaskIds
          PastelCard(
            tintColor = tint,
            modifier =
              Modifier.fillMaxWidth()
                .combinedClickable(
                  onClick = {
                    if (state.isSelectionMode) viewModel.toggleSelection(t.id)
                    else onEditTask(t.id)
                  },
                  onLongClick = { viewModel.toggleSelection(t.id) },
                )
                .testTag("todo_card_${t.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                onClick = { viewModel.toggleTaskCompleted(t) },
                modifier = Modifier.size(44.dp).testTag("todo_toggle_${t.id}"),
              ) {
                Icon(
                  imageVector =
                    if (t.isCompleted) Icons.Filled.CheckCircle
                    else Icons.Outlined.CheckCircleOutline,
                  contentDescription = "Toggle completed",
                  tint = if (t.isCompleted) tokens.accent else MaterialTheme.colorScheme.onSurface,
                )
              }

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = t.title,
                  style = MaterialTheme.typography.titleMedium,
                  textDecoration = if (t.isCompleted) TextDecoration.LineThrough else null,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  PastelPillBadge(text = t.priority.label, color = tint)
                  PastelPillBadge(text = t.categoryNameSnapshot, color = MaterialTheme.colorScheme.surfaceVariant)
                  if (item.isOverdue) {
                    PastelPillBadge(text = "Overdue", color = MaterialTheme.colorScheme.errorContainer)
                  } else if (t.dueDateEpochDay != null) {
                    PastelPillBadge(
                      text = "Due ${Formatters.formatShortDate(LocalDate.ofEpochDay(t.dueDateEpochDay))}",
                      color = accents.powderBlue,
                    )
                  }
                  if (selected) {
                    PastelPillBadge(text = "Selected", color = tokens.accent)
                  }
                }
              }

              IconButton(onClick = { moveDateTask = item }) {
                Icon(Icons.Outlined.CalendarToday, contentDescription = "Move date", modifier = Modifier.size(18.dp))
              }
              IconButton(onClick = { onEditTask(t.id) }) {
                Icon(Icons.Outlined.Edit, contentDescription = "Edit task", modifier = Modifier.size(18.dp))
              }
              IconButton(onClick = { viewModel.archiveTask(t, !t.isArchived) }) {
                Icon(
                  imageVector = if (t.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                  contentDescription = if (t.isArchived) "Unarchive" else "Archive",
                  modifier = Modifier.size(18.dp),
                )
              }
              IconButton(onClick = { deleteTarget = item }) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete task", modifier = Modifier.size(18.dp))
              }
            }

            if (item.subtasks.isNotEmpty()) {
              Spacer(modifier = Modifier.height(6.dp))
              Column(modifier = Modifier.padding(start = 36.dp)) {
                Text(
                  text = "Subtasks ${item.subtasks.count { it.isCompleted }}/${item.subtasks.size}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                item.subtasks.take(4).forEach { sub ->
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                      checked = sub.isCompleted,
                      onCheckedChange = { viewModel.toggleSubtaskCompleted(sub) },
                    )
                    Text(
                      text = sub.title,
                      style = MaterialTheme.typography.bodySmall,
                      textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else null,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  moveDateTask?.let { item ->
    val pickerState =
      rememberDatePickerState(
        initialSelectedDateMillis =
          (item.task.scheduledDateEpochDay ?: LocalDate.now().toEpochDay())
            .let { LocalDate.ofEpochDay(it) }
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
      )
    DatePickerDialog(
      onDismissRequest = { moveDateTask = null },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
              viewModel.moveTaskToDate(item.task, picked)
            }
            moveDateTask = null
          }
        ) { Text("Move") }
      },
      dismissButton = { TextButton(onClick = { moveDateTask = null }) { Text("Cancel") } },
    ) { DatePicker(state = pickerState) }
  }

  deleteTarget?.let { item ->
    val hasSubs = item.subtasks.isNotEmpty()
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("Delete \"${item.task.title}\"?") },
      text = {
        Text(
          if (hasSubs) "Keep its ${item.subtasks.size} subtask(s) as standalone tasks or delete everything?"
          else "This will permanently remove this task."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.deleteTask(item.task, preserveSubtasks = false)
            deleteTarget = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { Text(if (hasSubs) "Delete All" else "Delete") }
      },
      dismissButton = {
        Row {
          if (hasSubs) {
            TextButton(
              onClick = {
                viewModel.deleteTask(item.task, preserveSubtasks = true)
                deleteTarget = null
              }
            ) { Text("Keep Subtasks") }
          }
          TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
        }
      },
    )
  }

  if (confirmBulkDelete) {
    AlertDialog(
      onDismissRequest = { confirmBulkDelete = false },
      title = { Text("Delete ${state.selectedTaskIds.size} selected task(s)?") },
      text = { Text("This cannot be undone.") },
      confirmButton = {
        Button(
          onClick = {
            confirmBulkDelete = false
            viewModel.bulkDeleteSelected()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { Text("Delete") }
      },
      dismissButton = { TextButton(onClick = { confirmBulkDelete = false }) { Text("Cancel") } },
    )
  }
}
