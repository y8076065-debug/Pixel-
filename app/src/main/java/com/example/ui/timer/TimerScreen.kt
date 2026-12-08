package com.example.ui.timer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.TimerSessionEntity
import com.example.domain.model.PastelSwatches
import com.example.domain.model.SessionStatus
import com.example.domain.model.TimerMode
import com.example.timer.formatDuration
import com.example.ui.components.Formatters
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLittleDaysAccents

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerScreen(
  onNavigateBack: () -> Unit,
  onShowMessage: (String) -> Unit,
  viewModel: TimerViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val active = state.activeTimer
  val accents = LocalLittleDaysAccents.current

  var markCompleted by remember { mutableStateOf(true) }
  var showDiscardConfirm by remember { mutableStateOf(false) }
  var finishedQuickPrompt by remember { mutableStateOf<TimerSessionEntity?>(null) }
  var notesDraft by remember(active?.sessionId) { mutableStateOf(active?.notes ?: "") }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        is TimerScreenEvent.SessionFinished -> {
          val finished = event.session
          if (finished != null && finished.isQuickActivity) {
            finishedQuickPrompt = finished
          } else {
            onShowMessage(
              finished?.let {
                "Logged ${Formatters.formatHumanDuration(it.actualActiveSeconds)} for ${it.activityNameSnapshot}"
              } ?: "Session finished"
            )
            onNavigateBack()
          }
        }
        TimerScreenEvent.SessionDiscarded -> {
          onShowMessage("Session discarded")
          onNavigateBack()
        }
        is TimerScreenEvent.Message -> onShowMessage(event.text)
      }
    }
  }

  val accentColor =
    active?.let { PastelSwatches.parseColor(it.colorHex) } ?: MaterialTheme.colorScheme.primary

  val tokens = com.example.ui.theme.LocalDesignTokens.current

  com.example.ui.components.LittleDaysBackdrop {
    Scaffold(
      topBar = {
        TopAppBar(
          title = { Text("Active Session", style = MaterialTheme.typography.titleLarge) },
          navigationIcon = {
            IconButton(onClick = onNavigateBack) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Minimize timer")
            }
          },
          actions = {
            if (active != null) {
              IconButton(onClick = { showDiscardConfirm = true }) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Discard session")
              }
            }
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = androidx.compose.ui.graphics.Color.Transparent
            ),
        )
      },
      containerColor = androidx.compose.ui.graphics.Color.Transparent,
    ) { innerPadding ->
      Box(
        modifier =
          Modifier.fillMaxSize()
            .padding(innerPadding)
            .background(
              Brush.radialGradient(
                colors =
                  listOf(
                    accentColor.copy(alpha = if (tokens.isDark) 0.16f else 0.22f),
                    androidx.compose.ui.graphics.Color.Transparent,
                  ),
                center = Offset(500f, 350f),
                radius = 900f,
              )
            ),
        contentAlignment = Alignment.TopCenter,
      ) {
      if (active == null) {
        Column(
          modifier = Modifier.fillMaxSize().padding(32.dp),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text("No active session", style = MaterialTheme.typography.headlineMedium)
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "Pick any activity on Today or start a Quick Activity whenever you're ready.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(20.dp))
          Button(onClick = onNavigateBack) { Text("Back to Today") }
        }
      } else {
        val isRunning = active.status == SessionStatus.RUNNING
        val animatedProgress by
          animateFloatAsState(
            targetValue = active.progressFraction,
            animationSpec = tween(durationMillis = (450 * tokens.effectiveAnimationScale).toInt()),
            label = "timer_ring",
          )
        val primaryTimeText =
          if (active.timerMode == TimerMode.COUNTDOWN && !active.targetReached) {
            formatDuration(active.remainingSeconds)
          } else {
            formatDuration(active.elapsedSeconds)
          }

        Column(
          modifier =
            Modifier.fillMaxSize()
              .widthIn(max = 600.dp)
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 20.dp, vertical = 12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
          // Activity Title & Category
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PastelPillBadge(text = active.categoryName, color = accentColor)
            PastelPillBadge(
              text = active.timerMode.label,
              color = MaterialTheme.colorScheme.surfaceVariant,
            )
          }
          Text(
            text = active.activityName,
            style = MaterialTheme.typography.displayMedium,
            textAlign = TextAlign.Center,
          )

          // Circular Progress Ring + Large Timer Readout
          Box(
            modifier = Modifier.size(256.dp),
            contentAlignment = Alignment.Center,
          ) {
            val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
            Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
              val strokeWidth = 14.dp.toPx()
              val diameter = size.minDimension - strokeWidth
              val topLeft =
                Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
              val arcSize = Size(diameter, diameter)
              drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
              )
              drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
              )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text =
                  when {
                    active.isBreakRunning -> "On a break"
                    !isRunning -> "Paused"
                    active.timerMode == TimerMode.COUNTDOWN && active.targetReached -> "Target reached!"
                    active.timerMode == TimerMode.COUNTDOWN -> "Remaining"
                    else -> "Elapsed"
                  },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = primaryTimeText,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 46.sp,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.testTag("timer_primary_readout"),
              )
              Spacer(modifier = Modifier.height(4.dp))
              if (active.timerMode == TimerMode.COUNTDOWN) {
                Text(
                  text =
                    "Elapsed ${formatDuration(active.elapsedSeconds)} / ${formatDuration(active.targetDurationSeconds)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          // Primary Controls: Pause/Resume & Finish
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Button(
              onClick = { viewModel.togglePauseResume() },
              modifier = Modifier.weight(1f).height(56.dp).testTag("timer_pause_resume_button"),
              shape = RoundedCornerShape(18.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = accentColor,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
              Icon(
                imageVector = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = null,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (isRunning) "Pause" else "Resume",
                style = MaterialTheme.typography.titleMedium,
              )
            }

            FilledTonalButton(
              onClick = { viewModel.finish(markPlanCompleted = markCompleted) },
              modifier = Modifier.weight(1f).height(56.dp).testTag("timer_finish_button"),
              shape = RoundedCornerShape(18.dp),
            ) {
              Icon(Icons.Filled.Check, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Finish", style = MaterialTheme.typography.titleMedium)
            }
          }

          // Mark completed toggle for planned activities
          if (active.dailyPlanId != null) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Checkbox(checked = markCompleted, onCheckedChange = { markCompleted = it })
              Text(
                text = "Mark activity completed when finished",
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }

          // Extend Controls (for Countdown)
          if (active.timerMode == TimerMode.COUNTDOWN) {
            PastelCard(tintColor = accentColor) {
              Text("Extend target", style = MaterialTheme.typography.titleSmall)
              Spacer(modifier = Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                listOf(5, 10, 15).forEach { mins ->
                  OutlinedButton(
                    onClick = { viewModel.extend(mins) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("timer_extend_$mins"),
                    shape = RoundedCornerShape(14.dp),
                  ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("${mins}m")
                  }
                }
              }
            }
          }

          // Optional Break Timer
          PastelCard(tintColor = accents.butter) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Coffee, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Optional Break Timer", style = MaterialTheme.typography.titleSmall)
              }
              if (active.isBreakRunning) {
                Text(
                  text = formatDuration(active.breakRemainingSeconds),
                  fontFamily = JetBrainsMonoFontFamily,
                  fontWeight = FontWeight.Bold,
                  style = MaterialTheme.typography.titleMedium,
                )
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (active.isBreakRunning) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = { viewModel.extendBreak(5) },
                  modifier = Modifier.weight(1f).height(48.dp).testTag("break_extend_5"),
                  shape = RoundedCornerShape(14.dp),
                ) {
                  Text("+5m Break")
                }
                OutlinedButton(
                  onClick = { viewModel.stopBreak() },
                  modifier = Modifier.weight(1f).height(48.dp),
                  shape = RoundedCornerShape(14.dp),
                ) {
                  Text("End Break")
                }
              }
            } else {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                listOf(5, 10, 15).forEach { mins ->
                  OutlinedButton(
                    onClick = { viewModel.startBreak(mins) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("break_start_$mins"),
                    shape = RoundedCornerShape(14.dp),
                  ) {
                    Text("${mins}m break")
                  }
                }
              }
            }
          }

          // Session Notes
          OutlinedTextField(
            value = notesDraft,
            onValueChange = {
              notesDraft = it
              viewModel.updateNotes(it)
            },
            label = { Text("Session notes") },
            placeholder = { Text("Jot down thoughts or progress...") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
          )

          Spacer(modifier = Modifier.height(20.dp))
        }
      }
    }
    }
  }

  if (showDiscardConfirm) {
    AlertDialog(
      onDismissRequest = { showDiscardConfirm = false },
      title = { Text("Discard this session?") },
      text = { Text("Time from this active session will not be saved to your history.") },
      confirmButton = {
        Button(
          onClick = {
            showDiscardConfirm = false
            viewModel.discard()
          }
        ) {
          Text("Discard")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDiscardConfirm = false }) { Text("Keep Tracking") }
      },
    )
  }

  finishedQuickPrompt?.let { session ->
    AlertDialog(
      onDismissRequest = {
        finishedQuickPrompt = null
        onNavigateBack()
      },
      title = { Text("Quick Activity Logged") },
      text = {
        Text(
          "Saved ${Formatters.formatHumanDuration(session.actualActiveSeconds)} for \"${session.activityNameSnapshot}\". Would you like to save it as a reusable template?"
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.saveQuickSessionAsTemplate(session)
            finishedQuickPrompt = null
            onNavigateBack()
          }
        ) {
          Text("Save Template")
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            finishedQuickPrompt = null
            onNavigateBack()
          }
        ) {
          Text("Done")
        }
      },
    )
  }
}
