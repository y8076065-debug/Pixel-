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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
import com.example.ui.components.ActiveSessionMiniBar
import com.example.ui.components.LittleDaysBackdrop
import com.example.ui.components.NotificationRationaleDialog
import com.example.ui.home.HomeScreen
import com.example.ui.insights.InsightsScreen
import com.example.ui.navigation.CalendarRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.InsightsRoute
import com.example.ui.navigation.OnboardingRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.TaskEditorRoute
import com.example.ui.navigation.TimerRoute
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.task.TaskEditorScreen
import com.example.ui.theme.LittleDaysTheme
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.timer.TimerScreen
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
) {
  val navController = rememberNavController()
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }
  val activeTimer by timerEngine.activeTimer.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val tokens = LocalDesignTokens.current

  var showNotifRationale by remember { mutableStateOf(false) }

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

  val navItems =
    listOf(
      BottomNavItem(R.string.nav_home, HomeRoute, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
      BottomNavItem(
        R.string.nav_calendar,
        CalendarRoute,
        Icons.Filled.CalendarMonth,
        Icons.Outlined.CalendarMonth,
        "nav_calendar",
      ),
      BottomNavItem(
        R.string.nav_insights,
        InsightsRoute,
        Icons.Filled.Insights,
        Icons.Outlined.Insights,
        "nav_insights",
      ),
      BottomNavItem(
        R.string.nav_settings,
        SettingsRoute,
        Icons.Filled.Settings,
        Icons.Outlined.Settings,
        "nav_settings",
      ),
    )

  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentDest = backStackEntry?.destination
  val isTopLevelScreen =
    currentDest != null &&
      (currentDest.hasRoute<HomeRoute>() ||
        currentDest.hasRoute<CalendarRoute>() ||
        currentDest.hasRoute<InsightsRoute>() ||
        currentDest.hasRoute<SettingsRoute>())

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
                          CalendarRoute -> currentDest.hasRoute<CalendarRoute>()
                          InsightsRoute -> currentDest.hasRoute<InsightsRoute>()
                          SettingsRoute -> currentDest.hasRoute<SettingsRoute>()
                          else -> false
                        }
                      NavigationBarItem(
                        selected = selected,
                        onClick = {
                          navController.navigate(item.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                              saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                          }
                        },
                        icon = {
                          Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = stringResource(item.labelRes),
                          )
                        },
                        label = { Text(stringResource(item.labelRes)) },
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
                        CalendarRoute -> currentDest.hasRoute<CalendarRoute>()
                        InsightsRoute -> currentDest.hasRoute<InsightsRoute>()
                        SettingsRoute -> currentDest.hasRoute<SettingsRoute>()
                        else -> false
                      }
                    NavigationBarItem(
                      selected = selected,
                      onClick = {
                        navController.navigate(item.route) {
                          popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                          }
                          launchSingleTop = true
                          restoreState = true
                        }
                      },
                      icon = {
                        Icon(
                          imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                          contentDescription = stringResource(item.labelRes),
                        )
                      },
                      label = { Text(stringResource(item.labelRes)) },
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

          composable<InsightsRoute> { InsightsScreen() }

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
        }
      }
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
