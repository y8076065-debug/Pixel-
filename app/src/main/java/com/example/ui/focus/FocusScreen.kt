package com.example.ui.focus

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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TaskEntity
import com.example.domain.model.PastelSwatches
import com.example.domain.model.TimerMode
import com.example.ui.components.Formatters
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.LocalLittleDaysAccents

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusScreen(
  onOpenTimer: () -> Unit,
  onShowSnackbar: (String) -> Unit,
  viewModel: FocusViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val tokens = LocalDesignTokens.current
  val accents = LocalLittleDaysAccents.current

  var selectedSubTab by rememberSaveable { mutableIntStateOf(0) } // 0=Focus Room, 1=Breaks
  var sessionTitle by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf<CategoryEntity?>(null) }
  var selectedTask by remember { mutableStateOf<TaskEntity?>(null) }
  var selectedGoalId by remember { mutableStateOf<Long?>(null) }
  var selectedMode by remember { mutableStateOf(TimerMode.COUNTDOWN) }
  var targetMinutes by remember { mutableIntStateOf(25) }

  LaunchedEffect(state.categories) {
    if (selectedCategory == null && state.categories.isNotEmpty()) {
      selectedCategory = state.categories.first()
    }
  }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        is FocusEvent.Message -> onShowSnackbar(event.text)
        FocusEvent.OpenTimer -> onOpenTimer()
      }
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
      Text("Focus Room", style = MaterialTheme.typography.displayMedium)
      Text(
        text = "Dedicated deep work, gentle timers, and mindful breaks",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(10.dp))
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        listOf("Focus Session", "Breaks").forEachIndexed { idx, label ->
          SegmentedButton(
            selected = selectedSubTab == idx,
            onClick = { selectedSubTab = idx },
            shape = SegmentedButtonDefaults.itemShape(idx, 2),
            modifier = Modifier.testTag("focus_subtab_$idx"),
          ) { Text(label) }
        }
      }
    }

    if (selectedSubTab == 1) {
      BreaksTabContent(
        state = state,
        onStartBreak = viewModel::startStandaloneBreak,
        onExtendBreak = viewModel::extendStandaloneBreak,
        onFinishBreak = viewModel::finishStandaloneBreak,
      )
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        state.activeTimer?.let { active ->
          item {
            PastelCard(tintColor = PastelSwatches.parseColor(active.colorHex)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Session In Progress", style = MaterialTheme.typography.labelMedium)
                  Text(active.activityName, style = MaterialTheme.typography.titleLarge)
                }
                Button(onClick = onOpenTimer, shape = RoundedCornerShape(tokens.buttonCornerRadius)) {
                  Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Open Timer")
                }
              }
            }
          }
        }

        // Preset Focus Launcher
        item {
          PastelCard(tintColor = accents.lavender) {
            Text("Launch a Focus Session", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
              value = sessionTitle,
              onValueChange = { sessionTitle = it },
              label = { Text("What are you focusing on?") },
              placeholder = { Text("e.g., Deep Work, Study Chapter 4, Writing") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("focus_title_input"),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text("Preset", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf("Pomodoro 25m" to 25, "Deep Work 50m" to 50, "Sprint 15m" to 15, "Hour 60m" to 60).forEach { (lbl, mins) ->
                FilterChip(
                  selected = selectedMode == TimerMode.COUNTDOWN && targetMinutes == mins,
                  onClick = {
                    selectedMode = TimerMode.COUNTDOWN
                    targetMinutes = mins
                  },
                  label = { Text(lbl) },
                )
              }
              FilterChip(
                selected = selectedMode == TimerMode.STOPWATCH,
                onClick = { selectedMode = TimerMode.STOPWATCH },
                label = { Text("Open Stopwatch") },
              )
            }

            if (state.activeTasks.isNotEmpty()) {
              Spacer(modifier = Modifier.height(10.dp))
              Text("Attach Task (optional)", style = MaterialTheme.typography.labelLarge)
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                FilterChip(selected = selectedTask == null, onClick = { selectedTask = null }, label = { Text("None") })
                state.activeTasks.take(10).forEach { t ->
                  FilterChip(
                    selected = selectedTask?.id == t.id,
                    onClick = {
                      selectedTask = t
                      if (sessionTitle.isBlank()) sessionTitle = t.title
                    },
                    label = { Text(t.title) },
                  )
                }
              }
            }

            if (state.activeGoals.isNotEmpty()) {
              Spacer(modifier = Modifier.height(8.dp))
              Text("Link Goal (optional)", style = MaterialTheme.typography.labelLarge)
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                FilterChip(selected = selectedGoalId == null, onClick = { selectedGoalId = null }, label = { Text("None") })
                state.activeGoals.forEach { g ->
                  FilterChip(
                    selected = selectedGoalId == g.id,
                    onClick = { selectedGoalId = g.id },
                    label = { Text(g.title) },
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("Category", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              state.categories.forEach { cat ->
                FilterChip(
                  selected = selectedCategory?.id == cat.id,
                  onClick = { selectedCategory = cat },
                  label = { Text(cat.name) },
                )
              }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
              onClick = {
                viewModel.startFocus(
                  title = sessionTitle,
                  category = selectedCategory,
                  task = selectedTask,
                  goalId = selectedGoalId,
                  mode = selectedMode,
                  minutes = targetMinutes,
                )
              },
              modifier = Modifier.fillMaxWidth().height(52.dp).testTag("focus_start_button"),
              shape = RoundedCornerShape(tokens.buttonCornerRadius),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = tokens.buttonPrimaryBg,
                  contentColor = tokens.buttonPrimaryFg,
                ),
            ) {
              Icon(Icons.Filled.PlayArrow, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                if (selectedMode == TimerMode.COUNTDOWN) "Start ${targetMinutes}m Focus"
                else "Start Stopwatch Focus"
              )
            }
          }
        }

        if (state.recentSessions.isNotEmpty()) {
          item { Text("Recent Focus Sessions", style = MaterialTheme.typography.titleLarge) }
          items(state.recentSessions, key = { it.id }) { s ->
            PastelCard(tintColor = PastelSwatches.parseColor(s.colorHex)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(s.activityNameSnapshot, style = MaterialTheme.typography.titleMedium)
                  Text(
                    s.categoryNameSnapshot,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                PastelPillBadge(
                  text = Formatters.formatHumanDuration(s.actualActiveSeconds),
                  color = PastelSwatches.parseColor(s.colorHex),
                )
              }
            }
          }
        }
      }
    }
  }
}
