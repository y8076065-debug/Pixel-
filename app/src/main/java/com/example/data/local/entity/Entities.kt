package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.ClassificationKind
import com.example.domain.model.MoodType
import com.example.domain.model.RecurrenceType
import com.example.domain.model.SessionStatus
import com.example.domain.model.TaskPriority
import com.example.domain.model.TimerMode
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "categories")
data class CategoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val colorHex: String,
  val iconKey: String,
  val defaultClassificationName: String,
  val defaultClassificationKind: ClassificationKind,
  val isDefault: Boolean = false,
  val sortOrder: Int = 0,
)

@Serializable
@Entity(tableName = "classifications")
data class ClassificationEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val kind: ClassificationKind,
  val isDefault: Boolean = false,
)

@Serializable
@Entity(tableName = "tasks")
data class TaskEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val description: String = "",
  val categoryId: Long,
  val categoryNameSnapshot: String,
  val classificationName: String,
  val classificationKind: ClassificationKind,
  val targetDurationMinutes: Int,
  val colorHex: String,
  val iconKey: String,
  val isOptional: Boolean = false,
  val recurrenceType: RecurrenceType = RecurrenceType.ONE_TIME,
  val scheduledDateEpochDay: Long? = null,
  val weekdaysMask: Int = 0,
  val customDatesCsv: String = "",
  val isTemplate: Boolean = false,
  val defaultTimerMode: TimerMode = TimerMode.COUNTDOWN,
  val sortOrder: Int = 0,
  val isArchived: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
  // Additive v2 Smart To-Do fields
  val priority: TaskPriority = TaskPriority.MEDIUM,
  val dueDateEpochDay: Long? = null,
  val startDateEpochDay: Long? = null,
  val tagsCsv: String = "",
  val notes: String = "",
  val isCompleted: Boolean = false,
  val completedAtMillis: Long? = null,
  val linkedGoalId: Long? = null,
  val isInboxOnly: Boolean = false,
  val reminderMinutesFromMidnight: Int? = null,
  val scheduledStartMinutes: Int? = null,
)

@Serializable
@Entity(tableName = "daily_plans")
data class DailyPlanEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dateEpochDay: Long,
  val taskId: Long? = null,
  val title: String,
  val description: String = "",
  val categoryId: Long = 0,
  val categoryName: String,
  val classificationName: String,
  val classificationKind: ClassificationKind,
  val targetDurationMinutes: Int,
  val colorHex: String,
  val iconKey: String,
  val isOptional: Boolean = false,
  val isCompleted: Boolean = false,
  val isDismissedFromDate: Boolean = false,
  val defaultTimerMode: TimerMode = TimerMode.COUNTDOWN,
  val sortOrder: Int = 0,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "timer_sessions")
data class TimerSessionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val taskId: Long? = null,
  val dailyPlanId: Long? = null,
  val dateEpochDay: Long,
  val activityNameSnapshot: String,
  val categoryNameSnapshot: String,
  val classificationName: String,
  val classificationKind: ClassificationKind,
  val colorHex: String,
  val iconKey: String,
  val timerMode: TimerMode,
  val targetDurationSeconds: Long,
  val actualActiveSeconds: Long = 0L,
  val startTimestampMillis: Long,
  val endTimestampMillis: Long? = null,
  val lastResumedWallMillis: Long? = null,
  val lastResumedElapsedRealtimeMillis: Long? = null,
  val accumulatedActiveMillisBeforeCurrentRun: Long = 0L,
  val pausedCount: Int = 0,
  val status: SessionStatus = SessionStatus.RUNNING,
  val targetReachedNotified: Boolean = false,
  val isQuickActivity: Boolean = false,
  val notes: String = "",
  val breakSecondsTotal: Long = 0L,
  // Additive v2 Focus/Goal/Routine link fields
  val linkedGoalId: Long? = null,
  val linkedRoutineSessionId: Long? = null,
)

@Serializable
@Entity(tableName = "daily_journals")
data class DailyJournalEntity(
  @PrimaryKey val dateEpochDay: Long,
  val accomplishedText: String = "",
  val learnedText: String = "",
  val feelingText: String = "",
  val tomorrowNotesText: String = "",
  val mood: MoodType? = null,
  val updatedAtMillis: Long = System.currentTimeMillis(),
)
