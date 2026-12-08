package com.example.ui.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.GoalEntity
import com.example.domain.model.GoalType
import com.example.domain.model.PastelSwatches
import com.example.ui.theme.LocalDesignTokens
import java.time.LocalDate

@Composable
fun GoalEditorDialog(
  existingGoal: GoalEntity?,
  categories: List<CategoryEntity>,
  onDismiss: () -> Unit,
  onSaveNew: (
    title: String,
    description: String,
    type: GoalType,
    targetValue: Double,
    unitLabel: String,
    deadlineEpochDay: Long?,
    category: CategoryEntity?,
    colorHex: String,
    milestoneTitles: List<String>,
  ) -> Unit,
  onSaveEdit: (
    goalId: Long,
    title: String,
    description: String,
    targetValue: Double,
    unitLabel: String,
    deadlineEpochDay: Long?,
    colorHex: String,
  ) -> Unit,
) {
  val tokens = LocalDesignTokens.current
  var title by remember { mutableStateOf(existingGoal?.title ?: "") }
  var description by remember { mutableStateOf(existingGoal?.description ?: "") }
  var goalType by remember { mutableStateOf(existingGoal?.goalType ?: GoalType.NUMERIC) }
  var targetStr by remember { mutableStateOf(existingGoal?.targetValue?.toInt()?.toString() ?: "10") }
  var unitLabel by remember { mutableStateOf(existingGoal?.unitLabel ?: "sessions") }
  var selectedDaysOffset by remember {
    mutableStateOf(
      existingGoal?.deadlineEpochDay?.let { (it - LocalDate.now().toEpochDay()).toInt() }
    )
  }
  var selectedCategory by remember {
    mutableStateOf(categories.firstOrNull { it.id == existingGoal?.categoryId } ?: categories.firstOrNull())
  }
  var colorHex by remember { mutableStateOf(existingGoal?.colorHex ?: PastelSwatches.all.first().hex) }
  var milestonesRaw by remember { mutableStateOf("Outline plan\nFirst checkpoint\nCelebrate finish") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = tokens.cardFill.copy(alpha = 0.97f),
    shape = RoundedCornerShape(tokens.cardCornerRadius),
    title = { Text(if (existingGoal == null) "New Goal" else "Edit Goal Target") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Goal title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Why this matters (optional)") },
          modifier = Modifier.fillMaxWidth(),
        )
        if (existingGoal == null) {
          Text("Goal style", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GoalType.entries.forEach { t ->
              FilterChip(
                selected = goalType == t,
                onClick = { goalType = t },
                label = { Text(t.label) },
              )
            }
          }
        }
        if (goalType == GoalType.NUMERIC || existingGoal?.goalType == GoalType.NUMERIC) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = targetStr,
              onValueChange = { targetStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
              label = { Text("Target") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = unitLabel,
              onValueChange = { unitLabel = it },
              label = { Text("Unit") },
              singleLine = true,
              modifier = Modifier.weight(1.2f),
            )
          }
        } else if (existingGoal == null) {
          OutlinedTextField(
            value = milestonesRaw,
            onValueChange = { milestonesRaw = it },
            label = { Text("Milestones (one per line)") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
          )
        }

        Text("Deadline", style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf(null to "None", 7 to "7d", 30 to "30d", 90 to "90d").forEach { (days, label) ->
            FilterChip(
              selected = selectedDaysOffset == days,
              onClick = { selectedDaysOffset = days },
              label = { Text(label) },
            )
          }
        }

        if (existingGoal == null && categories.isNotEmpty()) {
          Text("Category", style = MaterialTheme.typography.labelLarge)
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
        }

        Text("Accent tint", style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PastelSwatches.all.take(6).forEach { swatch ->
            val selected = colorHex.equals(swatch.hex, ignoreCase = true)
            Box(
              modifier =
                Modifier.size(32.dp)
                  .clip(CircleShape)
                  .background(swatch.color)
                  .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                    shape = CircleShape,
                  )
                  .clickable { colorHex = swatch.hex }
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        enabled = title.isNotBlank(),
        onClick = {
          val deadlineEpoch =
            selectedDaysOffset?.let { LocalDate.now().plusDays(it.toLong()).toEpochDay() }
          val targetVal = targetStr.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 10.0
          if (existingGoal == null) {
            val milestones = milestonesRaw.lines().map { it.trim() }.filter { it.isNotBlank() }
            onSaveNew(
              title,
              description,
              goalType,
              targetVal,
              unitLabel,
              deadlineEpoch,
              selectedCategory,
              colorHex,
              milestones,
            )
          } else {
            onSaveEdit(
              existingGoal.id,
              title,
              description,
              targetVal,
              unitLabel,
              deadlineEpoch,
              colorHex,
            )
          }
          onDismiss()
        },
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
fun GoalLogUpdateDialog(
  goal: GoalEntity,
  onDismiss: () -> Unit,
  onConfirm: (delta: Double, note: String) -> Unit,
) {
  var deltaStr by remember { mutableStateOf("1") }
  var note by remember { mutableStateOf("") }
  val tokens = LocalDesignTokens.current

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = tokens.cardFill.copy(alpha = 0.97f),
    shape = RoundedCornerShape(tokens.cardCornerRadius),
    title = { Text("Log Progress • ${goal.title}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "Current: ${goal.currentValue.toInt()} / ${goal.targetValue.toInt()} ${goal.unitLabel}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf("1", "5", "10").forEach { preset ->
            OutlinedButton(onClick = { deltaStr = preset }) { Text("+$preset") }
          }
        }
        OutlinedTextField(
          value = deltaStr,
          onValueChange = { deltaStr = it.filter { ch -> ch.isDigit() || ch == '.' || ch == '-' } },
          label = { Text("Change (${goal.unitLabel})") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("Optional reflection") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val delta = deltaStr.toDoubleOrNull() ?: 1.0
          onConfirm(delta, note)
          onDismiss()
        }
      ) {
        Text("Log")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
