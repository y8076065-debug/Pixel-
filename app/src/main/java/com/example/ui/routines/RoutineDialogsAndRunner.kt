package com.example.ui.routines

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.domain.model.PastelSwatches
import com.example.domain.model.RoutineTemplateKind
import com.example.timer.formatDuration
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDesignTokens

private data class StepDraft(val title: String, val minutes: Int)

@Composable
fun RoutineEditorDialog(
  existing: RoutineItemUi?,
  onDismiss: () -> Unit,
  onSave: (
    routineId: Long?,
    title: String,
    description: String,
    kind: RoutineTemplateKind,
    colorHex: String,
    reminderMinutes: Int?,
    steps: List<Pair<String, Int>>,
  ) -> Unit,
) {
  val tokens = LocalDesignTokens.current
  var title by remember { mutableStateOf(existing?.routine?.title ?: "") }
  var description by remember { mutableStateOf(existing?.routine?.description ?: "") }
  var kind by remember { mutableStateOf(existing?.routine?.templateKind ?: RoutineTemplateKind.CUSTOM) }
  var colorHex by remember { mutableStateOf(existing?.routine?.colorHex ?: PastelSwatches.all.first().hex) }
  var reminderHour by remember {
    mutableStateOf(existing?.routine?.reminderMinutesFromMidnight?.let { it / 60 })
  }
  val steps = remember {
    mutableStateListOf<StepDraft>().apply {
      if (existing != null && existing.steps.isNotEmpty()) {
        existing.steps.forEach { add(StepDraft(it.title, it.durationMinutes)) }
      } else {
        add(StepDraft("Deep breath & settle", 3))
        add(StepDraft("Primary step", 10))
      }
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = tokens.cardFill.copy(alpha = 0.97f),
    shape = RoundedCornerShape(tokens.cardCornerRadius),
    title = { Text(if (existing == null) "New Routine" else "Edit Routine") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Routine title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Description") },
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          RoutineTemplateKind.entries.forEach { k ->
            FilterChip(
              selected = kind == k,
              onClick = { kind = k },
              label = { Text(k.label) },
            )
          }
        }
        Text("Daily reminder", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(null to "Off", 7 to "7:00", 9 to "9:00", 21 to "21:00").forEach { (hr, lbl) ->
            FilterChip(
              selected = reminderHour == hr,
              onClick = { reminderHour = hr },
              label = { Text(lbl) },
            )
          }
        }

        Text("Steps (ordered)", style = MaterialTheme.typography.labelLarge)
        steps.forEachIndexed { idx, draft ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            OutlinedTextField(
              value = draft.title,
              onValueChange = { steps[idx] = draft.copy(title = it) },
              label = { Text("Step ${idx + 1}") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = draft.minutes.toString(),
              onValueChange = { raw ->
                val m = raw.filter { it.isDigit() }.toIntOrNull() ?: 5
                steps[idx] = draft.copy(minutes = m.coerceIn(1, 180))
              },
              label = { Text("m") },
              singleLine = true,
              modifier = Modifier.width(58.dp),
            )
            IconButton(
              enabled = idx > 0,
              onClick = {
                val item = steps.removeAt(idx)
                steps.add(idx - 1, item)
              },
            ) {
              Icon(Icons.Filled.ArrowUpward, contentDescription = "Move step up")
            }
            IconButton(
              enabled = idx < steps.lastIndex,
              onClick = {
                val item = steps.removeAt(idx)
                steps.add(idx + 1, item)
              },
            ) {
              Icon(Icons.Filled.ArrowDownward, contentDescription = "Move step down")
            }
            IconButton(
              enabled = steps.size > 1,
              onClick = { steps.removeAt(idx) },
            ) {
              Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove step")
            }
          }
        }
        TextButton(onClick = { steps.add(StepDraft("", 5)) }) {
          Icon(Icons.Filled.Add, contentDescription = null)
          Spacer(modifier = Modifier.width(4.dp))
          Text("Add Step")
        }
      }
    },
    confirmButton = {
      Button(
        enabled = title.isNotBlank() && steps.any { it.title.isNotBlank() },
        onClick = {
          onSave(
            existing?.routine?.id,
            title,
            description,
            kind,
            colorHex,
            reminderHour?.times(60),
            steps.map { it.title to it.minutes },
          )
          onDismiss()
        },
      ) {
        Text("Save Routine")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
fun RoutineRunnerDialog(
  state: RoutineRunnerState,
  onTogglePause: () -> Unit,
  onCompleteStep: () -> Unit,
  onSkipStep: () -> Unit,
  onFinishEarly: () -> Unit,
  onCancel: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val step = state.currentStep
  val fraction =
    if (state.steps.isEmpty()) 0f
    else (state.currentStepIndex.toFloat() / state.steps.size.toFloat()).coerceIn(0f, 1f)

  AlertDialog(
    onDismissRequest = onCancel,
    containerColor = tokens.cardFill.copy(alpha = 0.98f),
    shape = RoundedCornerShape(tokens.cardCornerRadius),
    title = {
      Column {
        Text(state.routine.title, style = MaterialTheme.typography.titleLarge)
        Text(
          "Step ${state.currentStepIndex + 1} of ${state.steps.size}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LinearProgressIndicator(
          progress = { fraction },
          modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)),
        )
        Text(
          text = step?.title ?: "Routine ready",
          style = MaterialTheme.typography.headlineSmall,
        )
        if (step != null) {
          Text(
            "Suggested pace: ${step.durationMinutes} min",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = formatDuration(state.elapsedSeconds),
          fontFamily = JetBrainsMonoFontFamily,
          style = MaterialTheme.typography.headlineMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = onTogglePause) {
            Text(if (state.isRunning) "Pause" else "Resume")
          }
          TextButton(onClick = onSkipStep) { Text("Skip Step") }
          TextButton(onClick = onFinishEarly) { Text("Save & End") }
        }
      }
    },
    confirmButton = {
      Button(onClick = onCompleteStep) {
        Icon(Icons.Filled.Check, contentDescription = null)
        Spacer(modifier = Modifier.width(4.dp))
        Text(if (state.currentStepIndex == state.steps.lastIndex) "Complete Routine" else "Next Step")
      }
    },
    dismissButton = { TextButton(onClick = onCancel) { Text("Discard") } },
  )
}
