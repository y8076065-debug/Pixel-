package com.example.ui.settings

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.export.BackupInspectionPreview
import com.example.data.export.ExportFilterOptions
import com.example.data.export.RestoreMode
import com.example.ui.theme.LocalDesignTokens

@Composable
fun SelectiveExportDialog(
  onDismiss: () -> Unit,
  onExportCsv: (ExportFilterOptions) -> Unit,
  onExportJson: (ExportFilterOptions) -> Unit,
) {
  val tokens = LocalDesignTokens.current
  var filter by remember { mutableStateOf(ExportFilterOptions()) }
  var datePreset by remember { mutableStateOf(0) } // 0=All time, 1=Last 30d, 2=Last 7d

  fun resolveFilter(): ExportFilterOptions {
    val today = java.time.LocalDate.now().toEpochDay()
    val start =
      when (datePreset) {
        1 -> today - 29L
        2 -> today - 6L
        else -> null
      }
    return filter.copy(startEpochDay = start, endEpochDay = if (start != null) today else null)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = tokens.cardFill.copy(alpha = 0.98f),
    shape = RoundedCornerShape(tokens.cardCornerRadius),
    title = { Text("Selective Data Export") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text("Date window", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(0 to "All Time", 1 to "30 Days", 2 to "7 Days").forEach { (idx, lbl) ->
            FilterChip(selected = datePreset == idx, onClick = { datePreset = idx }, label = { Text(lbl) })
          }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text("Categories to include", style = MaterialTheme.typography.labelLarge)
        ExportToggleRow("Focus Sessions", filter.includeSessions) { filter = filter.copy(includeSessions = it) }
        ExportToggleRow("Tasks", filter.includeTasks) { filter = filter.copy(includeTasks = it) }
        ExportToggleRow("Timeline Blocks", filter.includeTimeline) { filter = filter.copy(includeTimeline = it) }
        ExportToggleRow("Habits", filter.includeHabits) { filter = filter.copy(includeHabits = it) }
        ExportToggleRow("Goals", filter.includeGoals) { filter = filter.copy(includeGoals = it) }
        ExportToggleRow("Calendar Events", filter.includeEvents) { filter = filter.copy(includeEvents = it) }
        ExportToggleRow("Countdowns", filter.includeCountdowns) { filter = filter.copy(includeCountdowns = it) }
        Spacer(modifier = Modifier.height(6.dp))
        Text("Sensitive data (explicit opt-in)", style = MaterialTheme.typography.labelLarge)
        ExportToggleRow("Private & Daily Journals", filter.includeSensitiveJournals) {
          filter = filter.copy(includeSensitiveJournals = it)
        }
        ExportToggleRow("Mood & Energy Logs", filter.includeSensitiveMoodEnergy) {
          filter = filter.copy(includeSensitiveMoodEnergy = it)
        }
      }
    },
    confirmButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(onClick = { onExportJson(resolveFilter()); onDismiss() }) { Text("JSON") }
        Button(
          onClick = { onExportCsv(resolveFilter()); onDismiss() },
          modifier = Modifier.testTag("selective_export_csv_confirm"),
        ) {
          Text("CSV")
        }
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun ExportToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
  Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Checkbox(checked = checked, onCheckedChange = onChange)
    Text(label, style = MaterialTheme.typography.bodyMedium)
  }
}

@Composable
fun RestorePreviewDialog(
  preview: BackupInspectionPreview,
  onDismiss: () -> Unit,
  onRestoreReplace: () -> Unit,
  onRestoreMerge: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = tokens.cardFill.copy(alpha = 0.98f),
    shape = RoundedCornerShape(tokens.cardCornerRadius),
    title = { Text("Inspect Backup (Schema v${preview.schemaVersion})") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          "An automatic safety snapshot of your current data will be saved locally before restoring.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text("• Tasks: ${preview.tasksCount}", style = MaterialTheme.typography.bodyMedium)
        Text("• Focus Sessions: ${preview.sessionsCount}", style = MaterialTheme.typography.bodyMedium)
        Text("• Habits: ${preview.habitsCount}", style = MaterialTheme.typography.bodyMedium)
        Text("• Timeline Blocks: ${preview.timelineCount}", style = MaterialTheme.typography.bodyMedium)
        Text("• Calendar Events: ${preview.eventsCount}", style = MaterialTheme.typography.bodyMedium)
        Text("• Goals: ${preview.goalsCount}", style = MaterialTheme.typography.bodyMedium)
        Text("• Journals: ${preview.journalsCount}", style = MaterialTheme.typography.bodyMedium)
        Text("• Routines: ${preview.routinesCount} • Countdowns: ${preview.countdownsCount}", style = MaterialTheme.typography.bodyMedium)
      }
    },
    confirmButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onRestoreMerge) { Text("Safe Merge") }
        Button(onClick = onRestoreReplace) { Text("Full Replace") }
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
fun JournalPinSetupDialog(
  hasExistingPin: Boolean,
  onDismiss: () -> Unit,
  onSavePin: (String) -> Unit,
  onClearPin: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  var pin by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = tokens.cardFill.copy(alpha = 0.98f),
    shape = RoundedCornerShape(tokens.cardCornerRadius),
    title = { Text(if (hasExistingPin) "Update Private Journal PIN" else "Set Private Journal PIN") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "Private entries are hidden behind this local PIN in Journal and Memory Lane.",
          style = MaterialTheme.typography.bodySmall,
        )
        OutlinedTextField(
          value = pin,
          onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(8) },
          label = { Text("4+ digit PIN") },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (hasExistingPin) {
          TextButton(onClick = { onClearPin(); onDismiss() }) { Text("Remove PIN Protection") }
        }
      }
    },
    confirmButton = {
      Button(enabled = pin.length >= 4, onClick = { onSavePin(pin); onDismiss() }) {
        Text("Save PIN")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
