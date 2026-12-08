package com.example.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class TaskPriority(val label: String, val sortWeight: Int) {
  HIGH("High", 0),
  MEDIUM("Medium", 1),
  LOW("Low", 2),
}

@Serializable
enum class TimelineStatus(val label: String) {
  PLANNED("Planned"),
  IN_PROGRESS("In Progress"),
  COMPLETED("Completed"),
  SKIPPED("Skipped"),
}

@Serializable
enum class TimelineSourceType(val label: String) {
  MANUAL("Timeline Block"),
  TASK("Task"),
  HABIT("Habit"),
  EVENT("Event"),
  ROUTINE("Routine"),
  FOCUS("Focus Session"),
}

@Serializable
enum class HabitType(val label: String) {
  BUILD("Build"),
  QUIT("Quit"),
}

@Serializable
enum class HabitScheduleType(val label: String) {
  DAILY("Daily"),
  SPECIFIC_DAYS("Specific Days"),
  TIMES_PER_WEEK("Times / Week"),
}

@Serializable
enum class HabitCheckInStatus(val label: String) {
  COMPLETED("Completed"),
  SKIPPED("Skipped"),
  MISSED("Missed"),
}

@Serializable
enum class CaptureType(val label: String) {
  NOTE("Note"),
  TASK("Task"),
  IDEA("Idea"),
  REMINDER("Reminder"),
}

@Serializable
enum class CaptureStatus {
  INBOX,
  CONVERTED,
  ARCHIVED,
}

@Serializable
enum class CalendarViewMode(val label: String) {
  MONTH("Month"),
  WEEK("Week"),
  DAY("Day"),
  AGENDA("Agenda"),
}

@Serializable
enum class EventRecurrenceType(val label: String) {
  NONE("Once"),
  DAILY("Daily"),
  WEEKLY("Weekly"),
  MONTHLY("Monthly"),
}

@Serializable
enum class GoalType(val label: String) {
  NUMERIC("Numeric Target"),
  MILESTONE("Milestone Checklist"),
}

@Serializable
enum class GoalStatus(val label: String) {
  ACTIVE("Active"),
  COMPLETED("Completed"),
  ARCHIVED("Archived"),
}

@Serializable
enum class RoutineTemplateKind(val label: String) {
  MORNING("Morning"),
  EVENING("Evening"),
  CUSTOM("Custom"),
}

@Serializable
enum class BreakKind(val label: String) {
  SHORT_BREAK("Short Break"),
  LONG_BREAK("Long Break"),
  MINDFUL_PAUSE("Mindful Pause"),
}

@Serializable
enum class BreakStatus {
  COMPLETED,
  SKIPPED,
}

@Serializable
enum class MemoryType(val label: String) {
  JOURNAL("Journal"),
  TASK("Completed Task"),
  HABIT("Habit Milestone"),
  FOCUS("Focus Session"),
  TIMELINE("Timeline Highlight"),
  MANUAL("Manual Memory"),
}

@Serializable
enum class MoodCheckInLabel(val label: String, val emoji: String) {
  CALM("Calm", "☁️"),
  HAPPY("Happy", "☀️"),
  FOCUSED("Focused", "✨"),
  GRATEFUL("Grateful", "🌸"),
  TIRED("Tired", "🌙"),
  ENERGIZED("Energized", "⚡"),
  OVERWHELMED("Stretched", "🌊"),
}

@Serializable
enum class DashboardWidgetType(val title: String, val description: String) {
  CLOCK_DATE("Clock & Greeting", "Your personalized time, date & welcome"),
  QUICK_CAPTURE("Quick Capture", "Capture a thought or task in one tap"),
  TODAYS_TASKS("Today's Tasks", "Active checklist & next scheduled activities"),
  HABIT_CHECKLIST("Habits Today", "Gentle daily habit check-ins & streaks"),
  FOCUS_TIMER("Focus & Break", "Active timer status or 1-tap focus start"),
  COUNTDOWN("Countdown Spotlight", "Track days remaining to a key milestone"),
  DAILY_TIMELINE("Today's Timeline", "Upcoming blocks on your flexible day"),
  WEEKLY_PROGRESS("Daily Summary", "Today's tracked focus, balance & progress"),
  GOAL_PROGRESS("Active Goals", "Progress bars & quick numeric updates"),
  DAILY_INSPIRATION("Daily Inspiration", "Pinned or rotating calm reflection quote"),
}

@Serializable
enum class DashboardWidgetSize(val label: String) {
  COMPACT("Compact"),
  EXPANDED("Expanded"),
}

@Serializable
data class DashboardWidgetConfig(
  val id: String,
  val type: DashboardWidgetType,
  val isVisible: Boolean = true,
  val size: DashboardWidgetSize = DashboardWidgetSize.EXPANDED,
  val customTitle: String = "",
  val linkedRecordId: Long? = null,
)

@Serializable
data class ReminderPreferences(
  val taskRemindersEnabled: Boolean = true,
  val habitRemindersEnabled: Boolean = true,
  val eventRemindersEnabled: Boolean = true,
  val routineRemindersEnabled: Boolean = true,
  val countdownRemindersEnabled: Boolean = true,
  val quietHoursStartMinutes: Int? = 22 * 60,
  val quietHoursEndMinutes: Int? = 7 * 60,
)

@Serializable
data class LifeOsFeaturePreferences(
  val moodLoggingEnabled: Boolean = true,
  val pinnedQuoteId: Long? = null,
  val journalHidePinHash: String? = null,
  val isPrivateJournalHidden: Boolean = false,
  val recentSearchQueries: List<String> = emptyList(),
  val defaultBreakShortMinutes: Int = 5,
  val defaultBreakLongMinutes: Int = 15,
  val includeLeisureInFocusTotals: Boolean = false,
)

object DefaultDashboardWidgets {
  val defaults: List<DashboardWidgetConfig> =
    listOf(
      DashboardWidgetConfig(
        id = "widget_clock",
        type = DashboardWidgetType.CLOCK_DATE,
        isVisible = true,
        size = DashboardWidgetSize.EXPANDED,
      ),
      DashboardWidgetConfig(
        id = "widget_summary",
        type = DashboardWidgetType.WEEKLY_PROGRESS,
        isVisible = true,
        size = DashboardWidgetSize.EXPANDED,
      ),
      DashboardWidgetConfig(
        id = "widget_quick_capture",
        type = DashboardWidgetType.QUICK_CAPTURE,
        isVisible = true,
        size = DashboardWidgetSize.COMPACT,
      ),
      DashboardWidgetConfig(
        id = "widget_todays_tasks",
        type = DashboardWidgetType.TODAYS_TASKS,
        isVisible = true,
        size = DashboardWidgetSize.EXPANDED,
      ),
      DashboardWidgetConfig(
        id = "widget_habits",
        type = DashboardWidgetType.HABIT_CHECKLIST,
        isVisible = true,
        size = DashboardWidgetSize.COMPACT,
      ),
      DashboardWidgetConfig(
        id = "widget_timeline",
        type = DashboardWidgetType.DAILY_TIMELINE,
        isVisible = true,
        size = DashboardWidgetSize.COMPACT,
      ),
      DashboardWidgetConfig(
        id = "widget_focus",
        type = DashboardWidgetType.FOCUS_TIMER,
        isVisible = false,
        size = DashboardWidgetSize.COMPACT,
      ),
      DashboardWidgetConfig(
        id = "widget_goals",
        type = DashboardWidgetType.GOAL_PROGRESS,
        isVisible = false,
        size = DashboardWidgetSize.COMPACT,
      ),
      DashboardWidgetConfig(
        id = "widget_countdown",
        type = DashboardWidgetType.COUNTDOWN,
        isVisible = false,
        size = DashboardWidgetSize.COMPACT,
      ),
      DashboardWidgetConfig(
        id = "widget_inspiration",
        type = DashboardWidgetType.DAILY_INSPIRATION,
        isVisible = true,
        size = DashboardWidgetSize.COMPACT,
      ),
    )
}
