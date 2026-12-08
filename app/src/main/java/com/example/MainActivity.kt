package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.model.DesignMode
import com.example.domain.model.SessionStatus
import com.example.domain.model.UserPreferences
import com.example.timer.TimerEngine
import com.example.timer.TimerNotificationHelper
import com.example.ui.calendar.CalendarScreen
import com.example.ui.capture.QuickCaptureSheet
import com.example.ui.capture.QuickCaptureViewModel
import com.example.ui.capture.QuickInboxScreen
import com.example.ui.components.ActiveSessionMiniBar
import com.example.ui.components.LittleDaysBackdrop
import com.example.ui.components.NotificationRationaleDialog
import com.example.ui.countdowns.CountdownsScreen
import com.example.ui.focus.FocusScreen
import com.example.ui.goals.GoalsScreen
import com.example.ui.home.HomeScreen
import com.example.ui.insights.InsightsScreen
import com.example.ui.inspiration.InspirationScreen
import com.example.ui.journal.JournalScreen
import com.example.ui.library.LibraryScreen
import com.example.ui.memories.MemoryLaneScreen
import com.example.ui.mood.MoodEnergyScreen
import com.example.ui.navigation.CalendarRoute
import com.example.ui.navigation.CountdownsRoute
import com.example.ui.navigation.FocusRoute
import com.example.ui.navigation.GoalsRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.InsightsRoute
import com.example.ui.navigation.InspirationRoute
import com.example.ui.navigation.JournalRoute
import com.example.ui.navigation.LibraryRoute
import com.example.ui.navigation.MemoryLaneRoute
import com.example.ui.navigation.MoodEnergyRoute
import com.example.ui.navigation.OnboardingRoute
import com.example.ui.navigation.PlannerRoute
import com.example.ui.navigation.QuickInboxRoute
import com.example.ui.navigation.SearchRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.TaskEditorRoute
import com.example.ui.navigation.TimerRoute
import com.example.ui.navigation.WidgetsCustomizeRoute
import com.example.ui.navigation.WrappedRoute
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.planner.PlannerScreen
import com.example.ui.search.SearchResultType
import com.example.ui.search.SearchScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.task.TaskEditorScreen
import com.example.ui.theme.LittleDaysTheme
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.timer.TimerScreen
import com.example.ui.widgets.WidgetsCustomizeScreen
import com.example.ui.wrapped.WrappedScreen
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

  @Inject lateinit var preferencesRepository: UserPreferencesRepository
  @Inject lateinit var timerEngine: TimerEngine

  private var openTimerFromNotification by mutableStateOf(false)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    if (intent?.action == TimerNotificationHelper.ACTION_OPEN_TIMER) {
      openTimerFromNotification = true
    }

    setContent {
      val prefs by
        preferencesRepository.preferences.collectAsStateWithLifecycle(
          initialValue = UserPreferences()
        )
      val draftPreview by preferencesRepository.draftPreview.collectAsStateWithLifecycle()

      LittleDaysTheme(preferences = prefs) {
        LittleDaysRoot(
          prefs = prefs,
          isDraftPreviewActive = draftPreview != null,
          preferencesRepository = preferencesRepository,
          timerEngine = timerEngine,
          openTimerRequested = openTimerFromNotification,
          onConsumedOpenTimerRequest = { openTimerFromNotification = false },
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    if (intent.action == TimerNotificationHelper.ACTION_OPEN_TIMER) {
      openTimerFromNotification = true
    }
  }
}

private data class BottomNavItem(
  val labelRes: Int,
  val route: Any,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val tag: String,
)

@Composable
fun LittleDaysRoot(
  prefs: UserPreferences,
  isDraftPreviewActive: Boolean = false,
  preferencesRepository: UserPreferencesRepository,
  timerEngine: TimerEngine,
  openTimerRequested: Boolean,
  onConsumedOpenTimerRequest: () -> Unit,
  quickCaptureViewModel: QuickCaptureViewModel = hiltViewModel(),
) {
  val navController = rememberNavController()
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }
  val activeTimer by timerEngine.activeTimer.collectAsStateWithLifecycle()
  val quickCaptureState by quickCaptureViewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val tokens = LocalDesignTokens.current

  var showNotifRationale by remember { mutableStateOf(false) }
  var showQuickCaptureSheet by remember { mutableStateOf(false) }

  val notifPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      scope.launch {
        preferencesRepository.setNotificationPromptSeen(true)
        if (!granted) {
          snackbarHostState.showSnackbar("Notifications stayed off—timers will still run in-app.")
        }
      }
    }

  fun requestNotificationPermissionWithRationale() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (!granted) {
        showNotifRationale = true
      }
    } else {
      scope.launch { preferencesRepository.setNotificationPromptSeen(true) }
    }
  }

  fun navigateTopLevel(route: Any) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  val navItems =
    listOf(
      BottomNavItem(R.string.nav_home, HomeRoute, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
      BottomNavItem(
        R.string.nav_planner,
        PlannerRoute,
        Icons.Filled.CalendarToday,
        Icons.Outlined.CalendarToday,
        "nav_planner",
      ),
      BottomNavItem(
        R.string.nav_focus,
        FocusRoute,
        Icons.Filled.Timer,
        Icons.Outlined.Timer,
        "nav_focus",
      ),
      BottomNavItem(
        R.string.nav_insights,
        InsightsRoute,
        Icons.Filled.Insights,
        Icons.Outlined.Insights,
        "nav_insights",
      ),
      BottomNavItem(
        R.string.nav_library,
        LibraryRoute,
        Icons.Filled.CollectionsBookmark,
        Icons.Outlined.CollectionsBookmark,
        "nav_library",
      ),
    )

  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentDest = backStackEntry?.destination
  val isTopLevelScreen =
    currentDest != null &&
      (currentDest.hasRoute<HomeRoute>() ||
        currentDest.hasRoute<PlannerRoute>() ||
        currentDest.hasRoute<FocusRoute>() ||
        currentDest.hasRoute<InsightsRoute>() ||
        currentDest.hasRoute<LibraryRoute>())

  LaunchedEffect(openTimerRequested) {
    if (openTimerRequested) {
      onConsumedOpenTimerRequest()
      navController.navigate(TimerRoute) { launchSingleTop = true }
    }
  }

  val startDest: Any = if (prefs.hasCompletedOnboarding) HomeRoute else OnboardingRoute
  val transitionDur = (240 * tokens.effectiveAnimationScale).toInt().coerceAtLeast(0)

  LittleDaysBackdrop {
    Scaffold(
      snackbarHost = { SnackbarHost(snackbarHostState) },
      containerColor = Color.Transparent,
      bottomBar = {
        if (isTopLevelScreen) {
          Column {
            AnimatedVisibility(visible = isDraftPreviewActive) {
              DraftPreviewFloatingBar(
                onApply = {
                  scope.launch {
                    preferencesRepository.applyDraftPreview()
                    snackbarHostState.showSnackbar("Customization applied")
                  }
                },
                onReset = {
                  preferencesRepository.discardDraftPreview()
                },
              )
            }
            ActiveSessionMiniBar(
              state = activeTimer,
              onOpenTimer = { navController.navigate(TimerRoute) { launchSingleTop = true } },
              onTogglePauseResume = {
                scope.launch {
                  val cur = activeTimer ?: return@launch
                  if (cur.status == SessionStatus.RUNNING) timerEngine.pause()
                  else timerEngine.resume()
                }
              },
              onFinish = { scope.launch { timerEngine.finishSession() } },
            )

            if (tokens.isFloatingNavBar) {
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
              ) {
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(28.dp),
                  color = tokens.navBarContainerColor,
                  border = BorderStroke(1.dp, tokens.navBarBorderColor),
                  shadowElevation = if (tokens.designMode == DesignMode.NEO_MINIMAL) 0.dp else 10.dp,
                ) {
                  NavigationBar(
                    containerColor = Color.Transparent,
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets(0, 0, 0, 0),
                  ) {
                    navItems.forEach { item ->
                      val selected =
                        when (item.route) {
                          HomeRoute -> currentDest.hasRoute<HomeRoute>()
                          PlannerRoute -> currentDest.hasRoute<PlannerRoute>()
                          FocusRoute -> currentDest.hasRoute<FocusRoute>()
                          InsightsRoute -> currentDest.hasRoute<InsightsRoute>()
                          LibraryRoute -> currentDest.hasRoute<LibraryRoute>()
                          else -> false
                        }
                      NavigationBarItem(
                        selected = selected,
                        onClick = { navigateTopLevel(item.route) },
                        icon = {
                          Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = stringResource(item.labelRes),
                          )
                        },
                        label = {
                          Text(
                            text = stringResource(item.labelRes),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        },
                        colors =
                          NavigationBarItemDefaults.colors(
                            indicatorColor = tokens.navIndicatorColor,
                            selectedIconColor = MaterialTheme.colorScheme.onSurface,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                          ),
                        modifier = Modifier.testTag(item.tag),
                      )
                    }
                  }
                }
              }
            } else {
              Surface(
                color = tokens.navBarContainerColor,
                border = BorderStroke(0.75.dp, tokens.navBarBorderColor),
              ) {
                NavigationBar(
                  windowInsets = WindowInsets.navigationBars,
                  containerColor = Color.Transparent,
                  tonalElevation = 0.dp,
                ) {
                  navItems.forEach { item ->
                    val selected =
                      when (item.route) {
                        HomeRoute -> currentDest.hasRoute<HomeRoute>()
                        PlannerRoute -> currentDest.hasRoute<PlannerRoute>()
                        FocusRoute -> currentDest.hasRoute<FocusRoute>()
                        InsightsRoute -> currentDest.hasRoute<InsightsRoute>()
                        LibraryRoute -> currentDest.hasRoute<LibraryRoute>()
                        else -> false
                      }
                    NavigationBarItem(
                      selected = selected,
                      onClick = { navigateTopLevel(item.route) },
                      icon = {
                        Icon(
                          imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                          contentDescription = stringResource(item.labelRes),
                        )
                      },
                      label = {
                        Text(
                          text = stringResource(item.labelRes),
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      },
                      colors =
                        NavigationBarItemDefaults.colors(
                          indicatorColor = tokens.navIndicatorColor,
                        ),
                      modifier = Modifier.testTag(item.tag),
                    )
                  }
                }
              }
            }
          }
        }
      },
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        NavHost(
          navController = navController,
          startDestination = startDest,
          enterTransition = { fadeIn(tween(transitionDur)) },
          exitTransition = { fadeOut(tween(transitionDur)) },
          popEnterTransition = { fadeIn(tween(transitionDur)) },
          popExitTransition = { fadeOut(tween(transitionDur)) },
        ) {
          composable<OnboardingRoute> {
            OnboardingScreen(
              onFinishOnboarding = {
                scope.launch {
                  preferencesRepository.setOnboardingCompleted(true)
                  navController.navigate(HomeRoute) {
                    popUpTo<OnboardingRoute> { inclusive = true }
                  }
                }
              }
            )
          }

          composable<HomeRoute> {
            HomeScreen(
              onNavigateToTaskEditor = { taskId, epochDay, asTemplate ->
                navController.navigate(
                  TaskEditorRoute(
                    taskId = taskId ?: -1L,
                    targetEpochDay = epochDay ?: -1L,
                    asTemplate = asTemplate,
                  )
                )
              },
              onNavigateToTimer = {
                navController.navigate(TimerRoute) { launchSingleTop = true }
              },
              onRequestNotificationPermission = { requestNotificationPermissionWithRationale() },
              onShowSnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
              onOpenQuickCapture = { showQuickCaptureSheet = true },
              onOpenQuickInbox = { navController.navigate(QuickInboxRoute) },
              onOpenSearch = { navController.navigate(SearchRoute) },
              onOpenWidgetsCustomize = { navController.navigate(WidgetsCustomizeRoute) },
              onOpenPlanner = { navigateTopLevel(PlannerRoute) },
              onOpenFocusRoom = { navigateTopLevel(FocusRoute) },
              onOpenGoals = { navController.navigate(GoalsRoute) },
              onOpenCountdowns = { navController.navigate(CountdownsRoute) },
              onOpenInspiration = { navController.navigate(InspirationRoute) },
            )
          }

          composable<PlannerRoute> {
            PlannerScreen(
              onAddTaskForDate = { epochDay ->
                navController.navigate(TaskEditorRoute(targetEpochDay = epochDay))
              },
              onEditTask = { taskId ->
                navController.navigate(TaskEditorRoute(taskId = taskId))
              },
              onOpenQuickCapture = { showQuickCaptureSheet = true },
              onOpenQuickInbox = { navController.navigate(QuickInboxRoute) },
              onShowSnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }

          composable<FocusRoute> {
            FocusScreen(
              onOpenTimer = {
                navController.navigate(TimerRoute) { launchSingleTop = true }
              },
              onShowSnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }

          composable<InsightsRoute> { InsightsScreen() }

          composable<LibraryRoute> {
            LibraryScreen(
              onOpenGoals = { navController.navigate(GoalsRoute) },
              onOpenCountdowns = { navController.navigate(CountdownsRoute) },
              onOpenJournal = { navController.navigate(JournalRoute) },
              onOpenMemoryLane = { navController.navigate(MemoryLaneRoute) },
              onOpenMoodEnergy = { navController.navigate(MoodEnergyRoute) },
              onOpenWrapped = { navController.navigate(WrappedRoute) },
              onOpenInspiration = { navController.navigate(InspirationRoute) },
              onOpenQuickInbox = { navController.navigate(QuickInboxRoute) },
              onOpenSearch = { navController.navigate(SearchRoute) },
              onOpenWidgetsCustomize = { navController.navigate(WidgetsCustomizeRoute) },
              onOpenSettings = { navController.navigate(SettingsRoute) },
            )
          }

          composable<CalendarRoute> {
            CalendarScreen(
              onAddTaskForDate = { epochDay ->
                navController.navigate(TaskEditorRoute(targetEpochDay = epochDay))
              },
              onShowSnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }

          composable<SettingsRoute> {
            SettingsScreen(
              onRequestNotificationPermission = { requestNotificationPermissionWithRationale() },
              onShowSnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }

          composable<TimerRoute>(
            enterTransition = {
              slideInHorizontally(tween(transitionDur)) { it / 4 } + fadeIn(tween(transitionDur))
            },
            popExitTransition = {
              slideOutHorizontally(tween(transitionDur)) { it / 4 } + fadeOut(tween(transitionDur))
            },
          ) {
            TimerScreen(
              onNavigateBack = { navController.popBackStack() },
              onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }

          composable<TaskEditorRoute>(
            enterTransition = {
              slideInHorizontally(tween(transitionDur)) { it / 4 } + fadeIn(tween(transitionDur))
            },
            popExitTransition = {
              slideOutHorizontally(tween(transitionDur)) { it / 4 } + fadeOut(tween(transitionDur))
            },
          ) {
            TaskEditorScreen(
              onNavigateBack = { navController.popBackStack() },
              onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }

          composable<GoalsRoute> {
            GoalsScreen(
              onBack = { navController.popBackStack() },
              onShowSnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }

          composable<CountdownsRoute> {
            CountdownsScreen(
              onBack = { navController.popBackStack() },
              onShowSnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }

          composable<JournalRoute> {
            JournalScreen(
              onBack = { navController.popBackStack() },
              onShowSnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }

          composable<MemoryLaneRoute> {
            MemoryLaneScreen(
              onBack = { navController.popBackStack() },
              onShowSnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }

          composable<MoodEnergyRoute> {
            MoodEnergyScreen(
              onBack = { navController.popBackStack() },
              onShowSnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }

          composable<WrappedRoute> {
            WrappedScreen(
              onBack = { navController.popBackStack() },
              onShowSnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }

          composable<InspirationRoute> {
            InspirationScreen(
              onBack = { navController.popBackStack() },
              onShowSnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }

          composable<QuickInboxRoute> {
            QuickInboxScreen(
              onNavigateBack = { navController.popBackStack() },
              onShowSnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }

          composable<SearchRoute> {
            SearchScreen(
              onBack = { navController.popBackStack() },
              onNavigateToResult = { result ->
                when (result.type) {
                  SearchResultType.TASK ->
                    navController.navigate(TaskEditorRoute(taskId = result.recordId))
                  SearchResultType.SUBTASK,
                  SearchResultType.HABIT,
                  SearchResultType.TIMELINE,
                  SearchResultType.EVENT,
                  SearchResultType.ROUTINE -> navigateTopLevel(PlannerRoute)
                  SearchResultType.GOAL -> navController.navigate(GoalsRoute)
                  SearchResultType.JOURNAL -> navController.navigate(JournalRoute)
                  SearchResultType.MEMORY -> navController.navigate(MemoryLaneRoute)
                  SearchResultType.CAPTURE -> navController.navigate(QuickInboxRoute)
                  SearchResultType.SESSION -> navController.navigate(CalendarRoute)
                }
              },
            )
          }

          composable<WidgetsCustomizeRoute> {
            WidgetsCustomizeScreen(
              onBack = { navController.popBackStack() },
              onShowSnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }
        }
      }
    }

    if (showQuickCaptureSheet) {
      QuickCaptureSheet(
        inboxCount = quickCaptureState.inboxCount,
        onDismiss = { showQuickCaptureSheet = false },
        onSaveCapture = { text, type ->
          quickCaptureViewModel.addCapture(text, type)
          scope.launch { snackbarHostState.showSnackbar("Saved to Quick Inbox") }
        },
        onOpenInbox = {
          showQuickCaptureSheet = false
          navController.navigate(QuickInboxRoute)
        },
      )
    }

    if (showNotifRationale) {
      NotificationRationaleDialog(
        onAllow = {
          showNotifRationale = false
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
          }
        },
        onDismiss = {
          showNotifRationale = false
          scope.launch { preferencesRepository.setNotificationPromptSeen(true) }
        },
      )
    }
  }
}

@Composable
private fun DraftPreviewFloatingBar(
  onApply: () -> Unit,
  onReset: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 6.dp)
        .testTag("live_preview_banner"),
    shape = RoundedCornerShape(tokens.cardCornerRadius),
    color = tokens.cardFill.copy(alpha = 0.94f),
    border = BorderStroke(1.2.dp, tokens.accent),
    shadowElevation = 6.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Live Preview Active", style = MaterialTheme.typography.labelLarge)
        Text(
          "Test any screen, then apply or reset",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onReset, modifier = Modifier.testTag("preview_reset_button")) {
          Text("Reset")
        }
        Spacer(modifier = Modifier.width(4.dp))
        Button(
          onClick = onApply,
          shape = RoundedCornerShape(tokens.buttonCornerRadius),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = tokens.buttonPrimaryBg,
              contentColor = tokens.buttonPrimaryFg,
            ),
          modifier = Modifier.testTag("preview_apply_button"),
        ) {
          Text("Apply")
        }
      }
    }
  }
}
