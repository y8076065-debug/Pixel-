package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable data object OnboardingRoute

@Serializable data object HomeRoute

@Serializable data object CalendarRoute

@Serializable data object InsightsRoute

@Serializable data object SettingsRoute

@Serializable data object TimerRoute

@Serializable
data class TaskEditorRoute(
  val taskId: Long = -1L,
  val targetEpochDay: Long = -1L,
  val asTemplate: Boolean = false,
)
