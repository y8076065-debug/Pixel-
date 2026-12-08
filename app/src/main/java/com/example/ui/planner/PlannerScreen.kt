package com.example.ui.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.calendar.CalendarScreen
import com.example.ui.routines.RoutinesTab

enum class PlannerTabSection(val label: String) {
  TIMELINE("Timeline"),
  TODO("To-Do"),
  HABITS("Habits"),
  CALENDAR("Calendar"),
  ROUTINES("Routines"),
}

@Composable
fun PlannerScreen(
  onAddTaskForDate: (epochDay: Long) -> Unit,
  onEditTask: (taskId: Long) -> Unit,
  onOpenQuickCapture: () -> Unit,
  onOpenQuickInbox: () -> Unit,
  onShowSnackbar: (String) -> Unit,
) {
  var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
  val tabs = PlannerTabSection.entries

  Column(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text("Planner", style = MaterialTheme.typography.displayMedium)
        Text(
          text = "Timeline, tasks, habits, calendar & routines",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onOpenQuickCapture,
          modifier = Modifier.testTag("planner_quick_capture_button"),
        ) {
          Icon(Icons.Filled.Bolt, contentDescription = "Quick capture")
        }
        Spacer(modifier = Modifier.width(2.dp))
        IconButton(
          onClick = onOpenQuickInbox,
          modifier = Modifier.testTag("planner_inbox_button"),
        ) {
          Icon(Icons.Outlined.Inbox, contentDescription = "Quick Inbox")
        }
      }
    }

    ScrollableTabRow(
      selectedTabIndex = selectedIndex,
      containerColor = Color.Transparent,
      edgePadding = 16.dp,
    ) {
      tabs.forEachIndexed { idx, tab ->
        Tab(
          selected = selectedIndex == idx,
          onClick = { selectedIndex = idx },
          text = { Text(tab.label) },
          modifier = Modifier.testTag("planner_tab_${tab.name}"),
        )
      }
    }

    when (tabs[selectedIndex]) {
      PlannerTabSection.TIMELINE -> TimelineTab(onShowSnackbar = onShowSnackbar)
      PlannerTabSection.TODO ->
        TodoTab(
          onAddTask = { onAddTaskForDate(-1L) },
          onEditTask = onEditTask,
          onShowSnackbar = onShowSnackbar,
        )
      PlannerTabSection.HABITS -> HabitsTab(onShowSnackbar = onShowSnackbar)
      PlannerTabSection.CALENDAR ->
        CalendarScreen(
          onAddTaskForDate = onAddTaskForDate,
          onShowSnackbar = onShowSnackbar,
          embeddedInPlanner = true,
        )
      PlannerTabSection.ROUTINES -> RoutinesTab(onShowSnackbar = onShowSnackbar)
    }
  }
}
