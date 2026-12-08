package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.BreakKind
import com.example.domain.model.BreakStatus
import com.example.domain.model.CaptureStatus
import com.example.domain.model.CaptureType
import com.example.domain.model.ClassificationKind
import com.example.domain.model.EventRecurrenceType
import com.example.domain.model.GoalStatus
import com.example.domain.model.GoalType
import com.example.domain.model.HabitCheckInStatus
import com.example.domain.model.HabitScheduleType
import com.example.domain.model.HabitType
import com.example.domain.model.MemoryType
import com.example.domain.model.MoodCheckInLabel
import com.example.domain.model.MoodType
import com.example.domain.model.RoutineTemplateKind
import com.example.domain.model.TimelineSourceType
import com.example.domain.model.TimelineStatus
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "subtasks")
data class SubtaskEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val taskId: Long,
  val title: String,
  val isCompleted: Boolean = false,
  val sortOrder: Int = 0,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "timeline_entries")
data class TimelineEntryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dateEpochDay: Long,
  val title: String,
  val description: String = "",
  val categoryId: Long = 0,
  val categoryNameSnapshot: String = "Personal",
  val classificationKind: ClassificationKind = ClassificationKind.OTHER,
  val colorHex: String = "#BDA8E8",
  val iconKey: String = "timer",
  val startMinutesFromMidnight: Int, // 0..1439
  val durationMinutes: Int, // may cross midnight (>1440 end)
  val isAllDay: Boolean = false,
  val status: TimelineStatus = TimelineStatus.PLANNED,
  val sourceType: TimelineSourceType = TimelineSourceType.MANUAL,
  val linkedSourceId: Long? = null,
  val completedAtMillis: Long? = null,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "habits")
data class HabitEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val description: String = "",
  val habitType: HabitType = HabitType.BUILD,
  val scheduleType: HabitScheduleType = HabitScheduleType.DAILY,
  val weekdaysMask: Int = 0b1111111, // bit 0=Mon .. bit 6=Sun
  val targetTimesPerWeek: Int = 3,
  val dailyTargetCount: Int = 1,
  val colorHex: String = "#BDA8E8",
  val iconKey: String = "mindful",
  val reminderMinutesFromMidnight: Int? = null,
  val linkedGoalId: Long? = null,
  val isArchived: Boolean = false,
  val sortOrder: Int = 0,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "habit_checkins")
data class HabitCheckInEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val habitId: Long,
  val dateEpochDay: Long,
  val completedCount: Int = 1,
  val status: HabitCheckInStatus = HabitCheckInStatus.COMPLETED,
  val note: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "calendar_events")
data class CalendarEventEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val description: String = "",
  val dateEpochDay: Long,
  val startMinutesFromMidnight: Int? = null,
  val durationMinutes: Int = 60,
  val isAllDay: Boolean = false,
  val location: String = "",
  val colorHex: String = "#B6D2EF",
  val recurrenceType: EventRecurrenceType = EventRecurrenceType.NONE,
  val recurrenceEndEpochDay: Long? = null,
  val reminderMinutesBefore: Int? = null,
  val seriesId: Long? = null,
  val isDeleted: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "captured_items")
data class CapturedItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val content: String,
  val captureType: CaptureType = CaptureType.NOTE,
  val status: CaptureStatus = CaptureStatus.INBOX,
  val isPinned: Boolean = false,
  val colorHex: String = "#F3D49B",
  val convertedTargetType: String? = null,
  val convertedTargetId: Long? = null,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "goals")
data class GoalEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val description: String = "",
  val goalType: GoalType = GoalType.NUMERIC,
  val targetValue: Double = 10.0,
  val currentValue: Double = 0.0,
  val unitLabel: String = "sessions",
  val deadlineEpochDay: Long? = null,
  val categoryId: Long = 0,
  val categoryNameSnapshot: String = "Personal",
  val colorHex: String = "#BDA8E8",
  val iconKey: String = "sun",
  val status: GoalStatus = GoalStatus.ACTIVE,
  val sortOrder: Int = 0,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "goal_milestones")
data class GoalMilestoneEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val goalId: Long,
  val title: String,
  val isCompleted: Boolean = false,
  val sortOrder: Int = 0,
  val completedAtMillis: Long? = null,
)

@Serializable
@Entity(tableName = "goal_progress_logs")
data class GoalProgressLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val goalId: Long,
  val dateEpochDay: Long,
  val deltaValue: Double,
  val resultingValue: Double,
  val note: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "countdowns")
data class CountdownEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val subtitle: String = "",
  val targetEpochDay: Long,
  val targetMinutesFromMidnight: Int? = null,
  val isAllDay: Boolean = true,
  val colorHex: String = "#F2B99E",
  val iconKey: String = "sun",
  val isPinnedOnHome: Boolean = false,
  val reminderDaysBefore: Int? = null,
  val isArchived: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dateEpochDay: Long,
  val title: String = "",
  val bodyText: String = "",
  val accomplishedText: String = "",
  val learnedText: String = "",
  val feelingText: String = "",
  val tomorrowNotesText: String = "",
  val mood: MoodType? = null,
  val tagsCsv: String = "",
  val photoUri: String? = null,
  val isPrivate: Boolean = false,
  val promptUsed: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "manual_memories")
data class ManualMemoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dateEpochDay: Long,
  val title: String,
  val caption: String = "",
  val memoryType: MemoryType = MemoryType.MANUAL,
  val photoUri: String? = null,
  val isPrivate: Boolean = false,
  val tagsCsv: String = "",
  val colorHex: String = "#F0BFD2",
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "mood_energy_entries")
data class MoodEnergyEntryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dateEpochDay: Long,
  val timestampMillis: Long = System.currentTimeMillis(),
  val moodScore: Int, // 1..5
  val energyScore: Int, // 1..5
  val moodLabel: MoodCheckInLabel = MoodCheckInLabel.CALM,
  val note: String = "",
  val contextTag: String = "",
)

@Serializable
@Entity(tableName = "quotes")
data class QuoteEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val text: String,
  val author: String = "Little Days",
  val category: String = "Calm",
  val isFavorite: Boolean = false,
  val isCustom: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "routines")
data class RoutineEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val description: String = "",
  val templateKind: RoutineTemplateKind = RoutineTemplateKind.CUSTOM,
  val colorHex: String = "#BDA8E8",
  val iconKey: String = "sun",
  val reminderMinutesFromMidnight: Int? = null,
  val isStarterTemplate: Boolean = false,
  val isArchived: Boolean = false,
  val sortOrder: Int = 0,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "routine_steps")
data class RoutineStepEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val routineId: Long,
  val title: String,
  val durationMinutes: Int = 5,
  val sortOrder: Int = 0,
  val isOptional: Boolean = false,
)

@Serializable
@Entity(tableName = "routine_sessions")
data class RoutineSessionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val routineId: Long,
  val routineTitleSnapshot: String,
  val dateEpochDay: Long,
  val completedStepsCount: Int,
  val totalStepsCount: Int,
  val completedStepTitlesJson: String = "[]",
  val totalActiveSeconds: Long = 0L,
  val startedAtMillis: Long,
  val finishedAtMillis: Long? = null,
)

@Serializable
@Entity(tableName = "break_records")
data class BreakRecordEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dateEpochDay: Long,
  val timerSessionId: Long? = null,
  val breakKind: BreakKind = BreakKind.SHORT_BREAK,
  val plannedMinutes: Int = 5,
  val actualSeconds: Long = 0L,
  val status: BreakStatus = BreakStatus.COMPLETED,
  val startedAtMillis: Long,
  val endedAtMillis: Long,
  val note: String = "",
)
