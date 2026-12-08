package com.example.ui.goals

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.GoalEntity
import com.example.domain.model.GoalStatus
import com.example.domain.model.GoalType
import com.example.domain.model.PastelSwatches
import com.example.ui.components.Formatters
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.theme.LocalDesignTokens
import java.time.LocalDate

@Composable
fun GoalsScreen(
  onBack: () -> Unit,
  onShowSnackbar: (String) -> Unit,
  viewModel: GoalsViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val tokens = LocalDesignTokens.current
  var showCreateDialog by remember { mutableStateOf(false) }
  var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }
  var logTargetGoal by remember { mutableStateOf<GoalEntity?>(null) }
  var addingMilestoneGoalId by remember { mutableStateOf<Long?>(null) }
  var newMilestoneTitle by remember { mutableStateOf("") }

  Scaffold(
    containerColor = Color.Transparent,
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showCreateDialog = true },
        containerColor = tokens.buttonPrimaryBg,
        contentColor = tokens.buttonPrimaryFg,
        modifier = Modifier.testTag("goals_add_fab"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = "Create goal")
      }
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("goals_back_button")) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column {
              Text("Goals & Milestones", style = MaterialTheme.typography.headlineMedium)
              Text(
                "Long-term intentions connected to daily steps",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          TextButton(onClick = viewModel::toggleShowArchived) {
            Text(if (uiState.showArchived) "Hide Archived" else "Show Archived")
          }
        }
      }

      if (uiState.goals.isEmpty()) {
        item {
          PastelCard(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Outlined.Flag, contentDescription = null, tint = tokens.accent)
              Text("No goals yet", style = MaterialTheme.typography.titleMedium)
              Text(
                "Create a numeric or milestone goal to tie tasks, habits, and focus sessions together.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Button(onClick = { showCreateDialog = true }) { Text("Create First Goal") }
            }
          }
        }
      }

      items(uiState.goals, key = { it.goal.id }) { item ->
        val goal = item.goal
        val tint = PastelSwatches.parseColor(goal.colorHex, tokens.accent)
        PastelCard(
          tintColor = tint,
          modifier = Modifier.fillMaxWidth().testTag("goal_card_${goal.id}"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(goal.title, style = MaterialTheme.typography.titleLarge)
              if (goal.description.isNotBlank()) {
                Text(
                  goal.description,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              PastelPillBadge(text = goal.status.label, color = tint)
              IconButton(onClick = { editingGoal = goal }) {
                Icon(Icons.Outlined.Edit, contentDescription = "Edit goal")
              }
              IconButton(
                onClick = {
                  viewModel.archiveGoal(goal.id, goal.status != GoalStatus.ARCHIVED)
                  onShowSnackbar(
                    if (goal.status == GoalStatus.ARCHIVED) "Goal restored" else "Goal archived"
                  )
                }
              ) {
                Icon(Icons.Outlined.Archive, contentDescription = "Archive goal")
              }
              IconButton(
                onClick = {
                  viewModel.deleteGoalSafely(goal.id)
                  onShowSnackbar("Goal deleted (linked tasks & sessions kept)")
                }
              ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete goal")
              }
            }
          }

          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              "${goal.currentValue.toInt()} / ${goal.targetValue.toInt()} ${goal.unitLabel}",
              style = MaterialTheme.typography.titleSmall,
            )
            goal.deadlineEpochDay?.let { epoch ->
              val daysLeft = epoch - LocalDate.now().toEpochDay()
              Text(
                text =
                  if (daysLeft >= 0) "$daysLeft d left (${Formatters.formatShortDate(LocalDate.ofEpochDay(epoch))})"
                  else "Past target (${Formatters.formatShortDate(LocalDate.ofEpochDay(epoch))})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Spacer(modifier = Modifier.height(6.dp))
          LinearProgressIndicator(
            progress = { item.progressFraction },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)),
            color = tint,
            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
          )

          Spacer(modifier = Modifier.height(10.dp))
          if (goal.goalType == GoalType.NUMERIC) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilledTonalButton(
                onClick = { viewModel.incrementProgress(goal.id, 1.0, "Quick +1") },
                modifier = Modifier.testTag("goal_plus_one_${goal.id}"),
              ) {
                Text("+1 ${goal.unitLabel}")
              }
              OutlinedButton(onClick = { logTargetGoal = goal }) {
                Text("Custom Log")
              }
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              item.milestones.forEach { m ->
                Row(
                  modifier = Modifier.fillMaxWidth().clickable { viewModel.toggleMilestone(m) }.padding(vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = if (m.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                    contentDescription = null,
                    tint = if (m.isCompleted) tint else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(m.title, style = MaterialTheme.typography.bodyMedium)
                }
              }
              if (addingMilestoneGoalId == goal.id) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  OutlinedTextField(
                    value = newMilestoneTitle,
                    onValueChange = { newMilestoneTitle = it },
                    label = { Text("New milestone") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                  )
                  Button(
                    onClick = {
                      viewModel.addMilestone(goal.id, newMilestoneTitle)
                      newMilestoneTitle = ""
                      addingMilestoneGoalId = null
                    }
                  ) {
                    Text("Add")
                  }
                }
              } else {
                TextButton(onClick = { addingMilestoneGoalId = goal.id }) {
                  Text("+ Add milestone")
                }
              }
            }
          }

          if (item.linkedTasks.isNotEmpty() || item.linkedHabits.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              "Linked: ${item.linkedTasks.size} tasks • ${item.linkedHabits.size} habits",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          if (item.logs.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            val latest = item.logs.first()
            Text(
              "Latest log: ${if (latest.deltaValue >= 0) "+" else ""}${latest.deltaValue.toInt()} (${latest.note.ifBlank { "Progress update" }})",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      item { Spacer(modifier = Modifier.height(80.dp)) }
    }
  }

  if (showCreateDialog) {
    GoalEditorDialog(
      existingGoal = null,
      categories = uiState.categories,
      onDismiss = { showCreateDialog = false },
      onSaveNew = { title, desc, type, target, unit, deadline, cat, color, milestones ->
        viewModel.createGoal(title, desc, type, target, unit, deadline, cat, color, "flag", milestones)
        onShowSnackbar("Goal created")
      },
      onSaveEdit = { _, _, _, _, _, _, _ -> },
    )
  }

  editingGoal?.let { target ->
    GoalEditorDialog(
      existingGoal = target,
      categories = uiState.categories,
      onDismiss = { editingGoal = null },
      onSaveNew = { _, _, _, _, _, _, _, _, _ -> },
      onSaveEdit = { id, title, desc, valTarget, unit, deadline, color ->
        viewModel.editGoalTarget(id, title, desc, valTarget, unit, deadline, color, target.iconKey)
        onShowSnackbar("Goal updated (history preserved)")
      },
    )
  }

  logTargetGoal?.let { target ->
    GoalLogUpdateDialog(
      goal = target,
      onDismiss = { logTargetGoal = null },
      onConfirm = { delta, note ->
        viewModel.incrementProgress(target.id, delta, note)
        onShowSnackbar("Progress logged")
      },
    )
  }
}
