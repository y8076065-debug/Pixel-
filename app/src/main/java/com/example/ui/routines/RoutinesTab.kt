package com.example.ui.routines

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.PastelSwatches
import com.example.ui.components.Formatters
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.theme.LocalDesignTokens

@Composable
fun RoutinesTab(
  onShowSnackbar: (String) -> Unit,
  viewModel: RoutinesViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val tokens = LocalDesignTokens.current
  var showCreate by remember { mutableStateOf(false) }
  var editingRoutine by remember { mutableStateOf<RoutineItemUi?>(null) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("Routine Builder", style = MaterialTheme.typography.titleLarge)
          Text(
            "Ordered steps with guided runner & logs",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Button(
          onClick = { showCreate = true },
          modifier = Modifier.testTag("routines_create_button"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null)
          Spacer(modifier = Modifier.width(4.dp))
          Text("New")
        }
      }
    }

    if (uiState.customRoutines.isNotEmpty()) {
      item { Text("Your Routines", style = MaterialTheme.typography.titleMedium) }
      items(uiState.customRoutines, key = { "custom_${it.routine.id}" }) { item ->
        RoutineCard(
          item = item,
          isStarter = false,
          onStart = { viewModel.startRunner(item) },
          onEdit = { editingRoutine = item },
          onDuplicate = {
            viewModel.duplicateRoutine(item.routine.id)
            onShowSnackbar("Routine duplicated")
          },
          onDelete = {
            viewModel.deleteRoutine(item.routine.id)
            onShowSnackbar("Routine removed")
          },
          accentFallback = tokens.accent,
        )
      }
    }

    if (uiState.starterTemplates.isNotEmpty()) {
      item { Text("Starter Templates", style = MaterialTheme.typography.titleMedium) }
      items(uiState.starterTemplates, key = { "starter_${it.routine.id}" }) { item ->
        RoutineCard(
          item = item,
          isStarter = true,
          onStart = { viewModel.startRunner(item) },
          onEdit = { editingRoutine = item },
          onDuplicate = {
            viewModel.cloneStarterTemplate(item.routine.id)
            onShowSnackbar("Added to Your Routines")
          },
          onDelete = {},
          accentFallback = tokens.accent,
        )
      }
    }

    if (uiState.recentSessions.isNotEmpty()) {
      item { Text("Recent Completions", style = MaterialTheme.typography.titleMedium) }
      items(uiState.recentSessions, key = { "rs_${it.id}" }) { session ->
        PastelCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(session.routineTitleSnapshot, style = MaterialTheme.typography.titleSmall)
              Text(
                "${session.completedStepsCount}/${session.totalStepsCount} steps • ${Formatters.formatHumanDuration(session.totalActiveSeconds)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            PastelPillBadge(
              text = Formatters.formatShortDate(java.time.LocalDate.ofEpochDay(session.dateEpochDay)),
              color = tokens.accent,
            )
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(80.dp)) }
  }

  if (showCreate) {
    RoutineEditorDialog(
      existing = null,
      onDismiss = { showCreate = false },
      onSave = { id, title, desc, kind, color, remMins, steps ->
        viewModel.saveRoutine(id, title, desc, kind, color, remMins, steps)
        onShowSnackbar("Routine saved")
      },
    )
  }

  editingRoutine?.let { existing ->
    RoutineEditorDialog(
      existing = existing,
      onDismiss = { editingRoutine = null },
      onSave = { id, title, desc, kind, color, remMins, steps ->
        viewModel.saveRoutine(id, title, desc, kind, color, remMins, steps)
        onShowSnackbar("Routine updated")
      },
    )
  }

  uiState.runner?.let { runnerState ->
    RoutineRunnerDialog(
      state = runnerState,
      onTogglePause = viewModel::toggleRunnerPause,
      onCompleteStep = { viewModel.completeCurrentStepAndAdvance(skipped = false) },
      onSkipStep = { viewModel.completeCurrentStepAndAdvance(skipped = true) },
      onFinishEarly = {
        viewModel.finishCurrentRunner()
        onShowSnackbar("Routine session saved")
      },
      onCancel = viewModel::cancelRunner,
    )
  }
}

@Composable
private fun RoutineCard(
  item: RoutineItemUi,
  isStarter: Boolean,
  onStart: () -> Unit,
  onEdit: () -> Unit,
  onDuplicate: () -> Unit,
  onDelete: () -> Unit,
  accentFallback: androidx.compose.ui.graphics.Color,
) {
  val tint = PastelSwatches.parseColor(item.routine.colorHex, accentFallback)
  PastelCard(tintColor = tint, modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(item.routine.title, style = MaterialTheme.typography.titleMedium)
        if (item.routine.description.isNotBlank()) {
          Text(
            item.routine.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      PastelPillBadge(text = "${item.steps.size} steps • ${item.totalMinutes}m", color = tint)
    }
    Spacer(modifier = Modifier.height(6.dp))
    item.steps.take(4).forEachIndexed { idx, step ->
      Text(
        "${idx + 1}. ${step.title} (${step.durationMinutes}m)",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    if (item.steps.size > 4) {
      Text(
        "+${item.steps.size - 4} more steps",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Spacer(modifier = Modifier.height(8.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FilledTonalButton(onClick = onStart) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null)
        Spacer(modifier = Modifier.width(4.dp))
        Text("Run Routine")
      }
      Row {
        IconButton(onClick = onDuplicate) {
          Icon(
            Icons.Outlined.ContentCopy,
            contentDescription = if (isStarter) "Use starter template" else "Duplicate routine",
          )
        }
        IconButton(onClick = onEdit) {
          Icon(Icons.Outlined.Edit, contentDescription = "Edit routine")
        }
        if (!isStarter) {
          IconButton(onClick = onDelete) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete routine")
          }
        }
      }
    }
  }
}
