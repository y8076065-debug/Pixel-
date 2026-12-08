package com.example.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CountdownEntity
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.QuoteEntity
import com.example.data.local.entity.TimelineEntryEntity
import com.example.domain.model.DashboardWidgetConfig
import com.example.domain.model.DashboardWidgetSize
import com.example.domain.model.GoalType
import com.example.domain.model.PastelSwatches
import com.example.timer.ActiveTimerUiState
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.countdowns.CountdownFormatter
import com.example.ui.theme.LocalDesignTokens

@Composable
fun QuickCaptureDashboardWidget(
  config: DashboardWidgetConfig,
  onOpenQuickCapture: () -> Unit,
  onOpenInbox: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  PastelCard(
    tintColor = tokens.tertiaryAccent,
    onClick = onOpenQuickCapture,
    modifier = Modifier.fillMaxWidth().testTag("home_widget_quick_capture"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Icon(Icons.Filled.Bolt, contentDescription = null, tint = tokens.accent)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            config.customTitle.ifBlank { "Quick Capture" },
            style = MaterialTheme.typography.titleSmall,
          )
          Text(
            "Jot a thought, task, or idea in one tap",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      TextButton(onClick = onOpenInbox) { Text("Inbox") }
    }
  }
}

@Composable
fun HabitsTodayDashboardWidget(
  config: DashboardWidgetConfig,
  habits: List<HomeHabitUi>,
  onToggleHabit: (HomeHabitUi) -> Unit,
  onOpenHabits: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val maxRows = if (config.size == DashboardWidgetSize.COMPACT) 3 else 6
  PastelCard(tintColor = tokens.secondaryAccent, modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        config.customTitle.ifBlank { "Habits Today" },
        style = MaterialTheme.typography.titleMedium,
      )
      TextButton(onClick = onOpenHabits) { Text("All Habits") }
    }
    if (habits.isEmpty()) {
      Text(
        "No habits added yet — visit Planner > Habits to build gentle streaks.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      habits.take(maxRows).forEach { h ->
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clickable { onToggleHabit(h) }
              .padding(vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = if (h.completedToday) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
            contentDescription = null,
            tint = if (h.completedToday) tokens.accent else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            h.habit.title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          PastelPillBadge(
            text = if (h.completedToday) "Done" else h.habit.habitType.label,
            color = PastelSwatches.parseColor(h.habit.colorHex, tokens.accent),
          )
        }
      }
    }
  }
}

@Composable
fun TimelineTodayDashboardWidget(
  config: DashboardWidgetConfig,
  entries: List<TimelineEntryEntity>,
  onOpenPlanner: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val limit = if (config.size == DashboardWidgetSize.COMPACT) 3 else 6
  PastelCard(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        config.customTitle.ifBlank { "Today's Timeline" },
        style = MaterialTheme.typography.titleMedium,
      )
      TextButton(onClick = onOpenPlanner) { Text("Timeline") }
    }
    if (entries.isEmpty()) {
      Text(
        "Your flexible timeline is open — add time blocks when helpful.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      entries.take(limit).forEach { block ->
        val h = block.startMinutesFromMidnight / 60
        val m = block.startMinutesFromMidnight % 60
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            "%02d:%02d • %s".format(h, m, block.title),
            style = MaterialTheme.typography.bodyMedium,
          )
          Text(
            "${block.durationMinutes}m",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
fun FocusQuickWidget(
  config: DashboardWidgetConfig,
  activeTimer: ActiveTimerUiState?,
  onOpenFocusRoom: () -> Unit,
  onOpenTimer: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  PastelCard(tintColor = tokens.accent, modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Icon(Icons.Outlined.Timer, contentDescription = null, tint = tokens.accent)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            config.customTitle.ifBlank { "Focus & Break Room" },
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            if (activeTimer != null) "Running: ${activeTimer.activityName}" else "Start a focused block or restorative break",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      FilledTonalButton(onClick = if (activeTimer != null) onOpenTimer else onOpenFocusRoom) {
        Text(if (activeTimer != null) "Open" else "Focus")
      }
    }
  }
}

@Composable
fun GoalsDashboardWidget(
  config: DashboardWidgetConfig,
  goals: List<GoalEntity>,
  onIncrementGoal: (Long) -> Unit,
  onOpenGoals: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val shown =
    config.linkedRecordId?.let { linked -> goals.filter { it.id == linked } }?.takeIf { it.isNotEmpty() }
      ?: goals.take(if (config.size == DashboardWidgetSize.COMPACT) 2 else 4)
  PastelCard(tintColor = tokens.accent, modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(config.customTitle.ifBlank { "Active Goals" }, style = MaterialTheme.typography.titleMedium)
      TextButton(onClick = onOpenGoals) { Text("All Goals") }
    }
    if (shown.isEmpty()) {
      Text(
        "Set a goal in Library > Goals to track progress from Today.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      shown.forEach { goal ->
        val frac =
          if (goal.targetValue <= 0.0) 0f
          else (goal.currentValue / goal.targetValue).toFloat().coerceIn(0f, 1f)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(goal.title, style = MaterialTheme.typography.bodyMedium)
            Text(
              "${goal.currentValue.toInt()} / ${goal.targetValue.toInt()} ${goal.unitLabel}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (goal.goalType == GoalType.NUMERIC) {
            TextButton(onClick = { onIncrementGoal(goal.id) }) { Text("+1") }
          }
        }
        LinearProgressIndicator(
          progress = { frac },
          modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(5.dp)),
        )
      }
    }
  }
}

@Composable
fun CountdownDashboardWidget(
  config: DashboardWidgetConfig,
  countdowns: List<CountdownEntity>,
  onOpenCountdowns: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val target =
    config.linkedRecordId?.let { id -> countdowns.firstOrNull { it.id == id } }
      ?: countdowns.firstOrNull { it.isPinnedOnHome }
      ?: countdowns.firstOrNull()
  PastelCard(tintColor = tokens.tertiaryAccent, onClick = onOpenCountdowns, modifier = Modifier.fillMaxWidth()) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(Icons.Outlined.HourglassBottom, contentDescription = null, tint = tokens.accent)
      Spacer(modifier = Modifier.width(8.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          config.customTitle.ifBlank { target?.title ?: "Countdown Spotlight" },
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          if (target != null) CountdownFormatter.formatCountdown(target).primaryLabel
          else "Tap to add a countdown milestone",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      target?.let {
        PastelPillBadge(
          text = CountdownFormatter.formatCountdown(it).detailLabel,
          color = PastelSwatches.parseColor(it.colorHex, tokens.accent),
        )
      }
    }
  }
}

@Composable
fun DailyInspirationDashboardWidget(
  config: DashboardWidgetConfig,
  quote: QuoteEntity?,
  onOpenInspiration: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  PastelCard(tintColor = tokens.secondaryAccent, onClick = onOpenInspiration, modifier = Modifier.fillMaxWidth()) {
    Row(verticalAlignment = Alignment.Top) {
      Icon(Icons.Outlined.FormatQuote, contentDescription = null, tint = tokens.accent)
      Spacer(modifier = Modifier.width(8.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          config.customTitle.ifBlank { "Daily Inspiration" },
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          quote?.let { "\"${it.text}\"" } ?: "\"Your day, your pace.\"",
          style = MaterialTheme.typography.bodyMedium,
          fontStyle = FontStyle.Italic,
        )
        quote?.let {
          Spacer(modifier = Modifier.height(2.dp))
          Text("— ${it.author}", style = MaterialTheme.typography.labelSmall)
        }
      }
    }
  }
}
