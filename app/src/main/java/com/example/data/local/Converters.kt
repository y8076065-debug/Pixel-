package com.example.data.local

import androidx.room.TypeConverter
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
import com.example.domain.model.RecurrenceType
import com.example.domain.model.RoutineTemplateKind
import com.example.domain.model.SessionStatus
import com.example.domain.model.TaskPriority
import com.example.domain.model.TimelineSourceType
import com.example.domain.model.TimelineStatus
import com.example.domain.model.TimerMode

class Converters {
  @TypeConverter fun fromClassificationKind(v: ClassificationKind): String = v.name
  @TypeConverter fun toClassificationKind(v: String): ClassificationKind =
    runCatching { ClassificationKind.valueOf(v) }.getOrDefault(ClassificationKind.OTHER)

  @TypeConverter fun fromRecurrenceType(v: RecurrenceType): String = v.name
  @TypeConverter fun toRecurrenceType(v: String): RecurrenceType =
    runCatching { RecurrenceType.valueOf(v) }.getOrDefault(RecurrenceType.ONE_TIME)

  @TypeConverter fun fromTimerMode(v: TimerMode): String = v.name
  @TypeConverter fun toTimerMode(v: String): TimerMode =
    runCatching { TimerMode.valueOf(v) }.getOrDefault(TimerMode.COUNTDOWN)

  @TypeConverter fun fromSessionStatus(v: SessionStatus): String = v.name
  @TypeConverter fun toSessionStatus(v: String): SessionStatus =
    runCatching { SessionStatus.valueOf(v) }.getOrDefault(SessionStatus.COMPLETED)

  @TypeConverter fun fromMoodType(v: MoodType?): String? = v?.name
  @TypeConverter fun toMoodType(v: String?): MoodType? =
    v?.let { runCatching { MoodType.valueOf(it) }.getOrNull() }

  @TypeConverter fun fromTaskPriority(v: TaskPriority): String = v.name
  @TypeConverter fun toTaskPriority(v: String): TaskPriority =
    runCatching { TaskPriority.valueOf(v) }.getOrDefault(TaskPriority.MEDIUM)

  @TypeConverter fun fromTimelineStatus(v: TimelineStatus): String = v.name
  @TypeConverter fun toTimelineStatus(v: String): TimelineStatus =
    runCatching { TimelineStatus.valueOf(v) }.getOrDefault(TimelineStatus.PLANNED)

  @TypeConverter fun fromTimelineSourceType(v: TimelineSourceType): String = v.name
  @TypeConverter fun toTimelineSourceType(v: String): TimelineSourceType =
    runCatching { TimelineSourceType.valueOf(v) }.getOrDefault(TimelineSourceType.MANUAL)

  @TypeConverter fun fromHabitType(v: HabitType): String = v.name
  @TypeConverter fun toHabitType(v: String): HabitType =
    runCatching { HabitType.valueOf(v) }.getOrDefault(HabitType.BUILD)

  @TypeConverter fun fromHabitScheduleType(v: HabitScheduleType): String = v.name
  @TypeConverter fun toHabitScheduleType(v: String): HabitScheduleType =
    runCatching { HabitScheduleType.valueOf(v) }.getOrDefault(HabitScheduleType.DAILY)

  @TypeConverter fun fromHabitCheckInStatus(v: HabitCheckInStatus): String = v.name
  @TypeConverter fun toHabitCheckInStatus(v: String): HabitCheckInStatus =
    runCatching { HabitCheckInStatus.valueOf(v) }.getOrDefault(HabitCheckInStatus.COMPLETED)

  @TypeConverter fun fromCaptureType(v: CaptureType): String = v.name
  @TypeConverter fun toCaptureType(v: String): CaptureType =
    runCatching { CaptureType.valueOf(v) }.getOrDefault(CaptureType.NOTE)

  @TypeConverter fun fromCaptureStatus(v: CaptureStatus): String = v.name
  @TypeConverter fun toCaptureStatus(v: String): CaptureStatus =
    runCatching { CaptureStatus.valueOf(v) }.getOrDefault(CaptureStatus.INBOX)

  @TypeConverter fun fromEventRecurrenceType(v: EventRecurrenceType): String = v.name
  @TypeConverter fun toEventRecurrenceType(v: String): EventRecurrenceType =
    runCatching { EventRecurrenceType.valueOf(v) }.getOrDefault(EventRecurrenceType.NONE)

  @TypeConverter fun fromGoalType(v: GoalType): String = v.name
  @TypeConverter fun toGoalType(v: String): GoalType =
    runCatching { GoalType.valueOf(v) }.getOrDefault(GoalType.NUMERIC)

  @TypeConverter fun fromGoalStatus(v: GoalStatus): String = v.name
  @TypeConverter fun toGoalStatus(v: String): GoalStatus =
    runCatching { GoalStatus.valueOf(v) }.getOrDefault(GoalStatus.ACTIVE)

  @TypeConverter fun fromRoutineTemplateKind(v: RoutineTemplateKind): String = v.name
  @TypeConverter fun toRoutineTemplateKind(v: String): RoutineTemplateKind =
    runCatching { RoutineTemplateKind.valueOf(v) }.getOrDefault(RoutineTemplateKind.CUSTOM)

  @TypeConverter fun fromBreakKind(v: BreakKind): String = v.name
  @TypeConverter fun toBreakKind(v: String): BreakKind =
    runCatching { BreakKind.valueOf(v) }.getOrDefault(BreakKind.SHORT_BREAK)

  @TypeConverter fun fromBreakStatus(v: BreakStatus): String = v.name
  @TypeConverter fun toBreakStatus(v: String): BreakStatus =
    runCatching { BreakStatus.valueOf(v) }.getOrDefault(BreakStatus.COMPLETED)

  @TypeConverter fun fromMemoryType(v: MemoryType): String = v.name
  @TypeConverter fun toMemoryType(v: String): MemoryType =
    runCatching { MemoryType.valueOf(v) }.getOrDefault(MemoryType.MANUAL)

  @TypeConverter fun fromMoodCheckInLabel(v: MoodCheckInLabel): String = v.name
  @TypeConverter fun toMoodCheckInLabel(v: String): MoodCheckInLabel =
    runCatching { MoodCheckInLabel.valueOf(v) }.getOrDefault(MoodCheckInLabel.CALM)
}
