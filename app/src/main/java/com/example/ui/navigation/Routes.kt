package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable data object OnboardingRoute

@Serializable data object HomeRoute

@Serializable data object PlannerRoute

@Serializable data object FocusRoute

@Serializable data object CalendarRoute

@Serializable data object InsightsRoute

@Serializable data object LibraryRoute

@Serializable data object SettingsRoute

@Serializable data object TimerRoute

@Serializable
data class TaskEditorRoute(
  val taskId: Long = -1L,
  val targetEpochDay: Long = -1L,
  val asTemplate: Boolean = false,
)

@Serializable data object GoalsRoute

@Serializable data object CountdownsRoute

@Serializable data object JournalRoute

@Serializable data object MemoryLaneRoute

@Serializable data object MoodEnergyRoute

@Serializable data object WrappedRoute

@Serializable data object InspirationRoute

@Serializable data object QuickInboxRoute

@Serializable data object SearchRoute

@Serializable data object WidgetsCustomizeRoute
