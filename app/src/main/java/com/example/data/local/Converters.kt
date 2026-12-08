package com.example.data.local

import androidx.room.TypeConverter
import com.example.domain.model.ClassificationKind
import com.example.domain.model.MoodType
import com.example.domain.model.RecurrenceType
import com.example.domain.model.SessionStatus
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
}
