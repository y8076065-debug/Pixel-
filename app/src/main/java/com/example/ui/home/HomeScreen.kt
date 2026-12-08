package com.example.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Reorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.domain.model.ActivityIcon
import com.example.domain.model.ClockPlacement
import com.example.domain.model.DashboardDensity
import com.example.domain.model.DashboardWidgetType
import com.example.domain.model.DefaultDashboardWidgets
import com.example.domain.model.PastelSwatches
import com.example.domain.model.SummaryStyle
import com.example.timer.formatDuration
import com.example.ui.components.Formatters
import com.example.ui.components.HomeClockWidget
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.components.StaggeredEntrance
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.LocalLittleDaysAccents
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  onNavigateToTaskEditor: (taskId: Long?, targetEpochDay: Long?, asTemplate: Boolean) -> Unit,
  onNavigateToTimer: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onShowSnackbar: (String) -> Unit,
  onOpenQuickCapture: () -> Unit = {},
  onOpenQuickInbox: () -> Unit = {},
  onOpenSearch: () -> Unit = {},
  onOpenWidgetsCustomize: () -> Unit = {},
  onOpenPlanner: () -> Unit = {},
  onOpenFocusRoom: () -> Unit = {},
  onOpenGoals: () -> Unit = {},
  onOpenCountdowns: () -> Unit = {},
  onOpenInspiration: () -> Unit = {},
  viewModel: HomeViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  var showQuickActivitySheet by remember { mutableStateOf(false) }
  var showTemplatesSheet by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    viewModel.refreshToday()
    viewModel.events.collect { event ->
      when (event) {
        is HomeEvent.ShowMessage -> onShowSnackbar(event.message)
        HomeEvent.OpenTimerScreen -> onNavigateToTimer()
        is HomeEvent.AskNotificationPermissionIfFirstTime -> onRequestNotificationPermission()
      }
    }
  }

  val tokens = LocalDesignTokens.current
  val accents = LocalLittleDaysAccents.current
  val layoutConfig = state.preferences.homeLayoutConfig
  val clockConfig = state.preferences.clockConfig
  val currentHour = remember { LocalTime.now().hour }
  val quickSessionsToday =
    remember(state.completedSessionsToday) {
      state.completedSessionsToday.filter { it.isQuickActivity }
    }

  val activeWidgets =
    remember(state.preferences.dashboardWidgets) {
      state.preferences.dashboardWidgets.ifEmpty { DefaultDashboardWidgets.defaults }.filter { it.isVisible }
    }

  var localSummaryExpanded by remember(layoutConfig.summaryExpanded) {
    mutableStateOf(layoutConfig.summaryExpanded)
  }

  val isCompact = layoutConfig.density == DashboardDensity.COMPACT
  val widgetTint = layoutConfig.widgetTintHex?.let { Color(it) } ?: accents.warmCream

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
      contentPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = if (isCompact) 8.dp else 12.dp,
        bottom = 124.dp,
      ),
      verticalArrangement = Arrangement.spacedBy(tokens.sectionSpacing),
    ) {
      // Ensure top header bar with Search, Quick Capture & Widget Customize is always accessible
      if (activeWidgets.none { it.type == DashboardWidgetType.CLOCK_DATE }) {
        item(key = "home_utility_header") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = layoutConfig.customGreeting.trim().ifBlank { Formatters.greetingForHour(currentHour) },
              style = MaterialTheme.typography.displayMedium,
              modifier = Modifier.testTag("home_greeting_text"),
            )
            Row {
              IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("home_search_button")) {
                Icon(Icons.Outlined.Search, contentDescription = "Search")
              }
              IconButton(onClick = onOpenWidgetsCustomize, modifier = Modifier.testTag("home_widgets_button")) {
                Icon(Icons.Outlined.DashboardCustomize, contentDescription = "Customize widgets")
              }
            }
          }
        }
      }

      activeWidgets.forEachIndexed { widgetIndex, widget ->
        when (widget.type) {
          DashboardWidgetType.CLOCK_DATE -> {
            item(key = "widget_${widget.id}") {
              StaggeredEntrance(index = widgetIndex) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                  verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp),
                ) {
                  val greeting =
                    layoutConfig.customGreeting.trim().ifBlank { Formatters.greetingForHour(currentHour) }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = greeting,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("home_greeting_text"),
                      )
                      Spacer(modifier = Modifier.height(2.dp))
                      Text(
                        text =
                          "${Formatters.formatDateWithStyle(state.today, clockConfig.dateFormatStyle)} • Your day, your pace",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                      IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("home_search_button")) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search Everything")
                      }
                      IconButton(onClick = onOpenWidgetsCustomize, modifier = Modifier.testTag("home_widgets_button")) {
                        Icon(Icons.Outlined.DashboardCustomize, contentDescription = "Customize Widgets")
                      }
                      if (clockConfig.showHomeClock && layoutConfig.clockPlacement == ClockPlacement.HEADER_INLINE) {
                        Spacer(modifier = Modifier.width(4.dp))
                        HomeClockWidget(
                          clockConfig = clockConfig,
                          use24HourFormat = state.preferences.use24HourFormat,
                          today = state.today,
                          compactInline = true,
                        )
                      }
                    }
                  }

                  if (clockConfig.showHomeClock && layoutConfig.clockPlacement == ClockPlacement.TOP_HERO) {
                    HomeClockWidget(
                      clockConfig = clockConfig,
                      use24HourFormat = state.preferences.use24HourFormat,
                      today = state.today,
                    )
                  }
                }
              }
            }
          }

          DashboardWidgetType.WEEKLY_PROGRESS -> {
            item(key = "widget_${widget.id}") {
              StaggeredEntrance(index = widgetIndex) {
                DailySummaryWidget(
                  totalTrackedSeconds = state.totalTrackedSecondsToday,
                  productiveSeconds = state.productiveSecondsToday,
                  leisureSeconds = state.leisureSecondsToday,
                  completedCount = state.completedActivitiesCount,
                  totalCount = state.totalActivitiesCount,
                  completionProgress = state.completionProgress,
                  summaryStyle = layoutConfig.summaryStyle,
                  expanded = localSummaryExpanded,
                  onToggleExpanded = { localSummaryExpanded = !localSummaryExpanded },
                  widgetTint = widgetTint,
                )
              }
            }
          }

          DashboardWidgetType.QUICK_CAPTURE -> {
            item(key = "widget_${widget.id}") {
              StaggeredEntrance(index = widgetIndex) {
                QuickCaptureDashboardWidget(
                  config = widget,
                  onOpenQuickCapture = onOpenQuickCapture,
                  onOpenInbox = onOpenQuickInbox,
                )
              }
            }
          }

          DashboardWidgetType.TODAYS_TASKS -> {
            item(key = "section_quick_actions") {
              StaggeredEntrance(index = widgetIndex) {
                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Button(
                    onClick = { viewModel.startNextSuggestedSession() },
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = tokens.buttonPrimaryBg,
                        contentColor = tokens.buttonPrimaryFg,
                      ),
                    shape = RoundedCornerShape(tokens.buttonCornerRadius),
                    modifier = Modifier.height(48.dp).testTag("home_start_session_button"),
                  ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (state.activeTimer != null) "Open Timer" else "Start Session")
                  }

                  FilledTonalButton(
                    onClick = { showQuickActivitySheet = true },
                    colors =
                      ButtonDefaults.filledTonalButtonColors(
                        containerColor = accents.peach.copy(alpha = 0.45f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                      ),
                    shape = RoundedCornerShape(tokens.buttonCornerRadius),
                    modifier = Modifier.height(48.dp).testTag("home_quick_activity_button"),
                  ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Quick Activity")
                  }

                  OutlinedButton(
                    onClick = { onNavigateToTaskEditor(null, state.today.toEpochDay(), false) },
                    shape = RoundedCornerShape(tokens.buttonCornerRadius),
                    border = BorderStroke(1.dp, tokens.cardBorder),
                    modifier = Modifier.height(48.dp).testTag("home_add_task_button"),
                  ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Task")
                  }

                  OutlinedButton(
                    onClick = { showTemplatesSheet = true },
                    shape = RoundedCornerShape(tokens.buttonCornerRadius),
                    border = BorderStroke(1.dp, tokens.cardBorder),
                    modifier = Modifier.height(48.dp).testTag("home_templates_button"),
                  ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Templates")
                  }
                }
              }
            }

            item(key = "section_checklist_header") {
              Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = widget.customTitle.ifBlank { "Today's Activities" },
                  style = MaterialTheme.typography.headlineSmall,
                )
                if (state.plans.size > 1) {
                  TextButton(
                    onClick = { viewModel.toggleReorderMode() },
                    modifier = Modifier.testTag("home_reorder_toggle"),
                  ) {
                    Icon(Icons.Outlined.Reorder, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (state.isReorderMode) "Done" else "Reorder")
                  }
                }
              }
            }

            if (!state.isLoading && state.plans.isEmpty()) {
              item(key = "section_checklist_empty") {
                PastelCard(tintColor = accents.butter) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Image(
                      painter = painterResource(id = R.drawable.img_empty_day),
                      contentDescription = "Empty day illustration",
                      contentScale = ContentScale.Crop,
                      modifier =
                        Modifier.fillMaxWidth()
                          .height(160.dp)
                          .clip(RoundedCornerShape(tokens.cardCornerRadius)),
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(text = "A calm, open page", style = MaterialTheme.typography.headlineSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                      text = "Add activities you'd like to make room for today, or tap Quick Activity whenever inspiration strikes.",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                      onClick = { onNavigateToTaskEditor(null, state.today.toEpochDay(), false) },
                      colors =
                        ButtonDefaults.buttonColors(
                          containerColor = tokens.buttonPrimaryBg,
                          contentColor = tokens.buttonPrimaryFg,
                        ),
                      shape = RoundedCornerShape(tokens.buttonCornerRadius),
                    ) {
                      Icon(Icons.Filled.Add, contentDescription = null)
                      Spacer(modifier = Modifier.width(6.dp))
                      Text("Plan First Activity")
                    }
                  }
                }
              }
            } else {
              itemsIndexed(state.plans, key = { _, item -> item.plan.id }) { index, item ->
                StaggeredEntrance(index = index) {
                  ActivityPlanCard(
                    item = item,
                    index = index,
                    totalCount = state.plans.size,
                    isReorderMode = state.isReorderMode,
                    isCompact = isCompact,
                    onToggleCompleted = { viewModel.togglePlanCompleted(item.plan) },
                    onStart = {
                      if (item.isCurrentlyActive) onNavigateToTimer()
                      else viewModel.startPlanSession(item.plan)
                    },
                    onEdit = {
                      if (item.plan.taskId != null) {
                        onNavigateToTaskEditor(item.plan.taskId, state.today.toEpochDay(), false)
                      } else {
                        onNavigateToTaskEditor(null, state.today.toEpochDay(), false)
                      }
                    },
                    onDuplicate = { viewModel.duplicatePlanTask(item.plan) },
                    onSaveTemplate = { viewModel.savePlanAsTemplate(item.plan) },
                    onRemoveFromToday = { viewModel.dismissPlanFromToday(item.plan) },
                    onMoveUp = { viewModel.movePlanUp(index) },
                    onMoveDown = { viewModel.movePlanDown(index) },
                  )
                }
              }
            }
          }

          DashboardWidgetType.HABIT_CHECKLIST -> {
            item(key = "widget_${widget.id}") {
              HabitsTodayDashboardWidget(
                config = widget,
                habits = state.habitsToday,
                onToggleHabit = { viewModel.toggleHabitToday(it.habit) },
                onOpenHabits = onOpenPlanner,
              )
            }
          }

          DashboardWidgetType.DAILY_TIMELINE -> {
            item(key = "widget_${widget.id}") {
              TimelineTodayDashboardWidget(
                config = widget,
                entries = state.timelineToday,
                onOpenPlanner = onOpenPlanner,
              )
            }
          }

          DashboardWidgetType.FOCUS_TIMER -> {
            item(key = "widget_${widget.id}") {
              FocusQuickWidget(
                config = widget,
                activeTimer = state.activeTimer,
                onOpenFocusRoom = onOpenFocusRoom,
                onOpenTimer = onNavigateToTimer,
              )
            }
          }

          DashboardWidgetType.GOAL_PROGRESS -> {
            item(key = "widget_${widget.id}") {
              GoalsDashboardWidget(
                config = widget,
                goals = state.activeGoals,
                onIncrementGoal = viewModel::incrementGoalQuick,
                onOpenGoals = onOpenGoals,
              )
            }
          }

          DashboardWidgetType.COUNTDOWN -> {
            item(key = "widget_${widget.id}") {
              CountdownDashboardWidget(
                config = widget,
                countdowns = state.countdowns,
                onOpenCountdowns = onOpenCountdowns,
              )
            }
          }

          DashboardWidgetType.DAILY_INSPIRATION -> {
            item(key = "widget_${widget.id}") {
              DailyInspirationDashboardWidget(
                config = widget,
                quote = state.dailyQuote,
                onOpenInspiration = onOpenInspiration,
              )
            }
          }
        }
      }

      if (quickSessionsToday.isNotEmpty()) {
        item(key = "section_quick_history_header") {
          Spacer(modifier = Modifier.height(4.dp))
          Text(text = "Spontaneous Quick Activities", style = MaterialTheme.typography.headlineSmall)
        }
        itemsIndexed(quickSessionsToday, key = { _, s -> "quick_${s.id}" }) { _, session ->
          QuickSessionHistoryCard(
            session = session,
            use24Hour = state.preferences.use24HourFormat,
            onSaveAsTemplate = { viewModel.saveQuickSessionAsTemplate(session) },
          )
        }
      }
    }
  }

  if (showQuickActivitySheet) {
    QuickActivitySheet(
      categories = state.categories,
      classifications = state.classifications,
      defaultDurationMinutes = state.preferences.defaultTaskDurationMinutes,
      defaultTimerMode = state.preferences.defaultTimerMode,
      onDismiss = { showQuickActivitySheet = false },
      onStart = { name, cat, cls, mode, mins ->
        showQuickActivitySheet = false
        viewModel.startQuickActivity(name, cat, cls, mode, mins)
      },
    )
  }

  if (showTemplatesSheet) {
    TemplatesPickerSheet(
      templates = state.templates,
      onDismiss = { showTemplatesSheet = false },
      onAddToToday = { tpl ->
        showTemplatesSheet = false
        viewModel.addTemplateToToday(tpl)
      },
      onCreateNewTemplate = {
        showTemplatesSheet = false
        onNavigateToTaskEditor(null, state.today.toEpochDay(), true)
      },
      onEditTemplate = { tpl ->
        showTemplatesSheet = false
        onNavigateToTaskEditor(tpl.id, state.today.toEpochDay(), true)
      },
    )
  }
}

@Composable
private fun DailySummaryWidget(
  totalTrackedSeconds: Long,
  productiveSeconds: Long,
  leisureSeconds: Long,
  completedCount: Int,
  totalCount: Int,
  completionProgress: Float,
  summaryStyle: SummaryStyle,
  expanded: Boolean,
  onToggleExpanded: () -> Unit,
  widgetTint: Color,
) {
  val tokens = LocalDesignTokens.current
  val accents = LocalLittleDaysAccents.current
  val animProgress by
    animateFloatAsState(
      targetValue = completionProgress,
      animationSpec = tween(durationMillis = (450 * tokens.effectiveAnimationScale).toInt()),
      label = "home_summary_progress",
    )

  PastelCard(
    tintColor = widgetTint,
    onClick = if (summaryStyle == SummaryStyle.FULL_CARDS) onToggleExpanded else null,
    modifier = Modifier.fillMaxWidth().testTag("home_summary_card"),
  ) {
    when (summaryStyle) {
      SummaryStyle.MINIMAL_LINE -> {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Today • ${Formatters.formatHumanDuration(totalTrackedSeconds)}",
            style = MaterialTheme.typography.titleMedium,
          )
          PastelPillBadge(text = "$completedCount / $totalCount done", color = accents.lavender)
        }
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
          progress = { animProgress },
          modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)),
          color = tokens.accent,
          trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
        )
      }

      SummaryStyle.COMPACT_PILLS -> {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          MiniStatChip("Total", Formatters.formatHumanDuration(totalTrackedSeconds), accents.lavender, Modifier.weight(1f))
          MiniStatChip("Productive", Formatters.formatHumanDuration(productiveSeconds), accents.powderBlue, Modifier.weight(1f))
          MiniStatChip("Leisure", Formatters.formatHumanDuration(leisureSeconds), accents.blush, Modifier.weight(1f))
        }
      }

      SummaryStyle.FULL_CARDS -> {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "Tracked today",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = Formatters.formatHumanDuration(totalTrackedSeconds),
              style = MaterialTheme.typography.headlineLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            PastelPillBadge(text = "$completedCount / $totalCount done", color = accents.lavender)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
              imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
              contentDescription = if (expanded) "Collapse summary" else "Expand summary",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
        }

        AnimatedVisibility(visible = expanded) {
          Column {
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              MiniStatChip("Productive", Formatters.formatHumanDuration(productiveSeconds), accents.powderBlue, Modifier.weight(1f))
              MiniStatChip("Leisure", Formatters.formatHumanDuration(leisureSeconds), accents.blush, Modifier.weight(1f))
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        LinearProgressIndicator(
          progress = { animProgress },
          modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)),
          color = tokens.accent,
          trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
        )
      }
    }
  }
}

@Composable
private fun MiniStatChip(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
  val tokens = LocalDesignTokens.current
  val bg =
    lerp(tokens.cardFill.copy(alpha = 1f), color, if (tokens.isDark) 0.25f else 0.35f)
      .let { if (tokens.effectiveCardStyle == com.example.domain.model.CardStyleOption.GLASS_PANEL) it.copy(alpha = 0.72f) else it }
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(tokens.buttonCornerRadius),
    color = bg,
    border = BorderStroke(0.75.dp, tokens.cardBorder.copy(alpha = 0.6f)),
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
      Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
    }
  }
}

@Composable
private fun ActivityPlanCard(
  item: PlanWithTrackedTime,
  index: Int,
  totalCount: Int,
  isReorderMode: Boolean,
  isCompact: Boolean,
  onToggleCompleted: () -> Unit,
  onStart: () -> Unit,
  onEdit: () -> Unit,
  onDuplicate: () -> Unit,
  onSaveTemplate: () -> Unit,
  onRemoveFromToday: () -> Unit,
  onMoveUp: () -> Unit,
  onMoveDown: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val plan = item.plan
  val cardTint = PastelSwatches.parseColor(plan.colorHex)
  val targetSeconds = (plan.targetDurationMinutes.toLong() * 60L).coerceAtLeast(1L)
  val rawProgress = (item.trackedSeconds.toFloat() / targetSeconds.toFloat()).coerceIn(0f, 1f)
  val animatedProgress by
    animateFloatAsState(
      targetValue = rawProgress,
      animationSpec = tween(durationMillis = (400 * tokens.effectiveAnimationScale).toInt()),
      label = "plan_progress_${plan.id}",
    )
  val checkScale by
    animateFloatAsState(
      targetValue = if (plan.isCompleted && tokens.enableMicroInteractions) 1.12f else 1f,
      animationSpec = tween(durationMillis = (200 * tokens.effectiveAnimationScale).toInt()),
      label = "check_scale_${plan.id}",
    )
  val checkColor by
    animateColorAsState(
      targetValue = if (plan.isCompleted) tokens.accent else MaterialTheme.colorScheme.onSurface,
      animationSpec = tween(durationMillis = (220 * tokens.effectiveAnimationScale).toInt()),
      label = "check_color_${plan.id}",
    )
  var menuExpanded by remember { mutableStateOf(false) }

  PastelCard(tintColor = cardTint, modifier = Modifier.fillMaxWidth().testTag("activity_card_${plan.id}")) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      IconButton(onClick = onToggleCompleted, modifier = Modifier.size(48.dp).testTag("toggle_complete_${plan.id}")) {
        Icon(
          imageVector = if (plan.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircleOutline,
          contentDescription = if (plan.isCompleted) "Mark incomplete" else "Mark completed",
          tint = checkColor,
          modifier = Modifier.graphicsLayer { scaleX = checkScale; scaleY = checkScale },
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(ActivityIcon.fromKey(plan.iconKey).icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(
            text = plan.title,
            style = MaterialTheme.typography.titleMedium,
            textDecoration = if (plan.isCompleted) TextDecoration.LineThrough else null,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          PastelPillBadge(text = plan.categoryName, color = cardTint)
          if (plan.isOptional) PastelPillBadge(text = "Optional", color = MaterialTheme.colorScheme.surfaceVariant)
        }
      }

      AnimatedVisibility(visible = isReorderMode) {
        Row {
          IconButton(onClick = onMoveUp, enabled = index > 0, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up")
          }
          IconButton(onClick = onMoveDown, enabled = index < totalCount - 1, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down")
          }
        }
      }

      if (!isReorderMode) {
        FilledTonalButton(
          onClick = onStart,
          shape = RoundedCornerShape(tokens.buttonCornerRadius),
          colors =
            ButtonDefaults.filledTonalButtonColors(
              containerColor = if (item.isCurrentlyActive) MaterialTheme.colorScheme.onSurface else cardTint.copy(alpha = 0.7f),
              contentColor = if (item.isCurrentlyActive) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface,
            ),
          modifier = Modifier.height(48.dp).testTag("start_activity_${plan.id}"),
        ) {
          Icon(
            imageVector = if (item.isCurrentlyActive) Icons.Outlined.Timer else Icons.Filled.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(if (item.isCurrentlyActive) "Active" else "Start")
        }

        Box {
          IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Filled.MoreVert, contentDescription = "Activity options")
          }
          DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            DropdownMenuItem(text = { Text("Edit") }, leadingIcon = { Icon(Icons.Outlined.Edit, null) }, onClick = { menuExpanded = false; onEdit() })
            DropdownMenuItem(text = { Text("Duplicate") }, leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) }, onClick = { menuExpanded = false; onDuplicate() })
            DropdownMenuItem(text = { Text("Save as Template") }, leadingIcon = { Icon(Icons.Outlined.BookmarkAdd, null) }, onClick = { menuExpanded = false; onSaveTemplate() })
            DropdownMenuItem(text = { Text("Remove from today") }, leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null) }, onClick = { menuExpanded = false; onRemoveFromToday() })
          }
        }
      }
    }

    if (!isCompact && plan.description.isNotBlank()) {
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = plan.description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 48.dp),
      )
    }

    Spacer(modifier = Modifier.height(if (isCompact) 6.dp else 10.dp))
    Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Text("Tracked ${Formatters.formatHumanDuration(item.trackedSeconds)}", style = MaterialTheme.typography.labelMedium)
      Text("Goal ${Formatters.formatMinutesLabel(plan.targetDurationMinutes)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Spacer(modifier = Modifier.height(6.dp))
    LinearProgressIndicator(
      progress = { animatedProgress },
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(6.dp).clip(RoundedCornerShape(6.dp)),
      color = MaterialTheme.colorScheme.onSurface,
      trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
    )
  }
}

@Composable
private fun QuickSessionHistoryCard(session: TimerSessionEntity, use24Hour: Boolean, onSaveAsTemplate: () -> Unit) {
  val tint = PastelSwatches.parseColor(session.colorHex)
  PastelCard(tintColor = tint) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      Box(modifier = Modifier.size(38.dp).clip(CircleShape).background(tint.copy(alpha = 0.65f)), contentAlignment = Alignment.Center) {
        Icon(ActivityIcon.fromKey(session.iconKey).icon, contentDescription = null, modifier = Modifier.size(20.dp))
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(session.activityNameSnapshot, style = MaterialTheme.typography.titleMedium)
        Text("${session.categoryNameSnapshot} • ${Formatters.formatTimestamp(session.startTimestampMillis, use24Hour)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(formatDuration(session.actualActiveSeconds), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
        TextButton(onClick = onSaveAsTemplate) { Text("Save Template", style = MaterialTheme.typography.labelSmall) }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TemplatesPickerSheet(
  templates: List<TaskEntity>,
  onDismiss: () -> Unit,
  onAddToToday: (TaskEntity) -> Unit,
  onCreateNewTemplate: () -> Unit,
  onEditTemplate: (TaskEntity) -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = tokens.cardFill.copy(alpha = if (tokens.isDark) 0.94f else 0.96f),
    shape = RoundedCornerShape(topStart = tokens.cardCornerRadius, topEnd = tokens.cardCornerRadius),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Reusable Templates", style = MaterialTheme.typography.headlineSmall)
        TextButton(onClick = onCreateNewTemplate) {
          Icon(Icons.Filled.Add, contentDescription = null)
          Spacer(modifier = Modifier.width(4.dp))
          Text("New Template")
        }
      }
      if (templates.isEmpty()) {
        Text(
          "Save any activity or quick session as a template to add it to future days in a single tap.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 12.dp),
        )
      } else {
        templates.forEach { tpl ->
          val tint = PastelSwatches.parseColor(tpl.colorHex)
          Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(tokens.cardCornerRadius), color = tint.copy(alpha = 0.25f), border = BorderStroke(1.dp, tokens.cardBorder)) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(ActivityIcon.fromKey(tpl.iconKey).icon, contentDescription = null, modifier = Modifier.size(22.dp))
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f).clickable { onEditTemplate(tpl) }) {
                Text(tpl.title, style = MaterialTheme.typography.titleMedium)
                Text("${tpl.categoryNameSnapshot} • ${Formatters.formatMinutesLabel(tpl.targetDurationMinutes)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              FilledTonalButton(onClick = { onAddToToday(tpl) }, shape = RoundedCornerShape(tokens.buttonCornerRadius)) {
                Text("Add Today")
              }
            }
          }
        }
      }
    }
  }
}
