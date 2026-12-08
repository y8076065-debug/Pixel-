package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.entity.BreakRecordEntity
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.CapturedItemEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ClassificationEntity
import com.example.data.local.entity.CountdownEntity
import com.example.data.local.entity.DailyJournalEntity
import com.example.data.local.entity.DailyPlanEntity
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.GoalMilestoneEntity
import com.example.data.local.entity.GoalProgressLogEntity
import com.example.data.local.entity.HabitCheckInEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.JournalEntryEntity
import com.example.data.local.entity.ManualMemoryEntity
import com.example.data.local.entity.MoodEnergyEntryEntity
import com.example.data.local.entity.QuoteEntity
import com.example.data.local.entity.RoutineEntity
import com.example.data.local.entity.RoutineSessionEntity
import com.example.data.local.entity.RoutineStepEntity
import com.example.data.local.entity.SubtaskEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TimelineEntryEntity
import com.example.data.local.entity.TimerSessionEntity

@Database(
  entities =
    [
      CategoryEntity::class,
      ClassificationEntity::class,
      TaskEntity::class,
      DailyPlanEntity::class,
      TimerSessionEntity::class,
      DailyJournalEntity::class,
      SubtaskEntity::class,
      TimelineEntryEntity::class,
      HabitEntity::class,
      HabitCheckInEntity::class,
      CalendarEventEntity::class,
      CapturedItemEntity::class,
      GoalEntity::class,
      GoalMilestoneEntity::class,
      GoalProgressLogEntity::class,
      CountdownEntity::class,
      JournalEntryEntity::class,
      ManualMemoryEntity::class,
      MoodEnergyEntryEntity::class,
      QuoteEntity::class,
      RoutineEntity::class,
      RoutineStepEntity::class,
      RoutineSessionEntity::class,
      BreakRecordEntity::class,
    ],
  version = 2,
  exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class LittleDaysDatabase : RoomDatabase() {
  abstract fun categoryDao(): CategoryDao
  abstract fun classificationDao(): ClassificationDao
  abstract fun taskDao(): TaskDao
  abstract fun dailyPlanDao(): DailyPlanDao
  abstract fun timerSessionDao(): TimerSessionDao
  abstract fun dailyJournalDao(): DailyJournalDao

  abstract fun subtaskDao(): SubtaskDao
  abstract fun timelineEntryDao(): TimelineEntryDao
  abstract fun habitDao(): HabitDao
  abstract fun habitCheckInDao(): HabitCheckInDao
  abstract fun calendarEventDao(): CalendarEventDao
  abstract fun capturedItemDao(): CapturedItemDao
  abstract fun goalDao(): GoalDao
  abstract fun goalMilestoneDao(): GoalMilestoneDao
  abstract fun goalProgressLogDao(): GoalProgressLogDao
  abstract fun countdownDao(): CountdownDao
  abstract fun journalEntryDao(): JournalEntryDao
  abstract fun manualMemoryDao(): ManualMemoryDao
  abstract fun moodEnergyDao(): MoodEnergyDao
  abstract fun quoteDao(): QuoteDao
  abstract fun routineDao(): RoutineDao
  abstract fun routineStepDao(): RoutineStepDao
  abstract fun routineSessionDao(): RoutineSessionDao
  abstract fun breakRecordDao(): BreakRecordDao

  companion object {
    const val DATABASE_NAME = "little_days.db"

    // Non-destructive migration registry for schema evolution across releases
    val MIGRATIONS: Array<Migration> =
      arrayOf(
        object : Migration(1, 2) {
          override fun migrate(db: SupportSQLiteDatabase) {
            // Additive columns on tasks
            db.execSQL("ALTER TABLE tasks ADD COLUMN priority TEXT NOT NULL DEFAULT 'MEDIUM'")
            db.execSQL("ALTER TABLE tasks ADD COLUMN dueDateEpochDay INTEGER")
            db.execSQL("ALTER TABLE tasks ADD COLUMN startDateEpochDay INTEGER")
            db.execSQL("ALTER TABLE tasks ADD COLUMN tagsCsv TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE tasks ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE tasks ADD COLUMN isCompleted INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE tasks ADD COLUMN completedAtMillis INTEGER")
            db.execSQL("ALTER TABLE tasks ADD COLUMN linkedGoalId INTEGER")
            db.execSQL("ALTER TABLE tasks ADD COLUMN isInboxOnly INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE tasks ADD COLUMN reminderMinutesFromMidnight INTEGER")
            db.execSQL("ALTER TABLE tasks ADD COLUMN scheduledStartMinutes INTEGER")

            // Additive columns on timer_sessions
            db.execSQL("ALTER TABLE timer_sessions ADD COLUMN linkedGoalId INTEGER")
            db.execSQL("ALTER TABLE timer_sessions ADD COLUMN linkedRoutineSessionId INTEGER")

            // New tables
            db.execSQL(
              """
              CREATE TABLE IF NOT EXISTS subtasks (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                taskId INTEGER NOT NULL,
                title TEXT NOT NULL,
                isCompleted INTEGER NOT NULL DEFAULT 0,
                sortOrder INTEGER NOT NULL DEFAULT 0,
                createdAtMillis INTEGER NOT NULL DEFAULT 0
              )
              """.trimIndent()
            )
            db.execSQL(
              """
              CREATE TABLE IF NOT EXISTS timeline_entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                dateEpochDay INTEGER NOT NULL,
                title TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                categoryId INTEGER NOT NULL DEFAULT 0,
                categoryNameSnapshot TEXT NOT NULL DEFAULT 'Personal',
                classificationKind TEXT NOT NULL DEFAULT 'OTHER',
                colorHex TEXT NOT NULL DEFAULT '#BDA8E8',
                iconKey TEXT NOT NULL DEFAULT 'timer',
                startMinutesFromMidnight INTEGER NOT NULL,
                durationMinutes INTEGER NOT NULL,
                isAllDay INTEGER NOT NULL DEFAULT 0,
                status TEXT NOT NULL DEFAULT 'PLANNED',
                sourceType TEXT NOT NULL DEFAULT 'MANUAL',
                linkedSourceId INTEGER,
                completedAtMillis INTEGER,
                createdAtMillis INTEGER NOT NULL DEFAULT 0,
                updatedAtMillis INTEGER NOT NULL DEFAULT 0
              )
              """.trimIndent()
            )
            db.execSQL(
              """
              CREATE TABLE IF NOT EXISTS habits (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                habitType TEXT NOT NULL DEFAULT 'BUILD',
                scheduleType TEXT NOT NULL DEFAULT 'DAILY',
                weekdaysMask INTEGER NOT NULL DEFAULT 127,
                targetTimesPerWeek INTEGER NOT NULL DEFAULT 3,
                dailyTargetCount INTEGER NOT NULL DEFAULT 1,
                colorHex TEXT NOT NULL DEFAULT '#BDA8E8',
                iconKey TEXT NOT NULL DEFAULT 'mindful',
                reminderMinutesFromMidnight INTEGER,
                linkedGoalId INTEGER,
                isArchived INTEGER NOT NULL DEFAULT 0,
                sortOrder INTEGER NOT NULL DEFAULT 0,
                createdAtMillis INTEGER NOT NULL DEFAULT 0
              )
              """.trimIndent()
            )
            db.execSQL(
              """
              CREATE TABLE IF NOT EXISTS habit_checkins (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                habitId INTEGER NOT NULL,
                dateEpochDay INTEGER NOT NULL,
                completedCount INTEGER NOT NULL DEFAULT 1,
                status TEXT NOT NULL DEFAULT 'COMPLETED',
                note TEXT NOT NULL DEFAULT '',
                updatedAtMillis INTEGER NOT NULL DEFAULT 0
              )
              """.trimIndent()
            )
            db.execSQL(
              """
              CREATE TABLE IF NOT EXISTS calendar_events (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                dateEpochDay INTEGER NOT NULL,
                startMinutesFromMidnight INTEGER,
                durationMinutes INTEGER NOT NULL DEFAULT 60,
                isAllDay INTEGER NOT NULL DEFAULT 0,
                location TEXT NOT NULL DEFAULT '',
                colorHex TEXT NOT NULL DEFAULT '#B6D2EF',
                recurrenceType TEXT NOT NULL DEFAULT 'NONE',
                recurrenceEndEpochDay INTEGER,
                reminderMinutesBefore INTEGER,
                seriesId INTEGER,
                isDeleted INTEGER NOT NULL DEFAULT 0,
                createdAtMillis INTEGER NOT NULL DEFAULT 0
              )
              """.trimIndent()
            )
            db.execSQL(
              """
              CREATE TABLE IF NOT EXISTS captured_items (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                content TEXT NOT NULL,
                captureType TEXT NOT NULL DEFAULT 'NOTE',
                status TEXT NOT NULL DEFAULT 'INBOX',
                isPinned INTEGER NOT NULL DEFAULT 0,
                colorHex TEXT NOT NULL DEFAULT '#F3D49B',
                convertedTargetType TEXT,
                convertedTargetId INTEGER,
                createdAtMillis INTEGER NOT NULL DEFAULT 0,
                updatedAtMillis INTEGER NOT NULL DEFAULT 0
              )
              """.trimIndent()
            )
            db.execSQL(
              """
              CREATE TABLE IF NOT EXISTS goals (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                goalType TEXT NOT NULL DEFAULT 'NUMERIC',
                targetValue REAL NOT NULL DEFAULT 10.0,
                currentValue REAL NOT NULL DEFAULT 0.0,
                unitLabel TEXT NOT NULL DEFAULT 'sessions',
                deadlineEpochDay INTEGER,
                categoryId INTEGER NOT NULL DEFAULT 0,
                categoryNameSnapshot TEXT NOT NULL DEFAULT 'Personal',
                colorHex TEXT NOT NULL DEFAULT '#BDA8E8',
                iconKey TEXT NOT NULL DEFAULT 'sun',
                status TEXT NOT NULL DEFAULT 'ACTIVE',
                sortOrder INTEGER NOT NULL DEFAULT 0,
                createdAtMillis INTEGER NOT NULL DEFAULT 0,
                updatedAtMillis INTEGER NOT NULL DEFAULT 0
              )
              """.trimIndent()
            )
            db.execSQL(
              """
              CREATE TABLE IF NOT EXISTS goal_milestones (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                goalId INTEGER NOT NULL,
                title TEXT NOT NULL,
                isCompleted INTEGER NOT NULL DEFAULT 0,
                sortOrder INTEGER NOT NULL DEFAULT 0,
                completedAtMillis INTEGER
              )
              """.trimIndent()
            )
            db.execSQL(
              """
              CREATE TABLE IF NOT EXISTS goal_progress_logs (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                goalId INTEGER NOT NULL,
                dateEpochDay INTEGER NOT NULL,
                deltaValue REAL NOT NULL,
                resultingValue REAL NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                createdAtMillis INTEGER NOT NULL DEFAULT 0
              )
              """.trimIndent()
            )
            db.execSQL(
              """
              CREATE TABLE IF NOT EXISTS countdowns (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                subtitle TEXT NOT NULL DEFAULT '',
                targetEpochDay INTEGER NOT NULL,
                targetMinutesFromMidnight INTEGER,
                isAllDay INTEGER NOT NULL DEFAULT 1,
                colorHex TEXT NOT NULL DEFAULT '#F2B99E',
                iconKey TEXT NOT NULL DEFAULT 'sun',
                isPinnedOnHome INTEGER NOT NULL DEFAULT 0,
                reminderDaysBefore INTEGER,
                isArchived INTEGER NOT NULL DEFAULT 0,
                createdAtMillis INTEGER NOT NULL DEFAULT 0
              )
              """.trimIndent()
            )
            db.execSQL(
              """
              CREATE TABLE IF NOT EXISTS journal_entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                dateEpochDay INTEGER NOT NULL,
                title TEXT NOT NULL DEFAULT '',
                bodyText TEXT NOT NULL DEFAULT '',
                accomplishedText TEXT NOT NULL DEFAULT '',
                learnedText TEXT NOT NULL DEFAULT '',
                feelingText TEXT NOT NULL DEFAULT '',
                tomorrowNotesText TEXT NOT NULL DEFAULT '',
                mood TEXT,
                tagsCsv TEXT NOT NULL DEFAULT '',
                photoUri TEXT,
                isPrivate INTEGER NOT NULL DEFAULT 0,
                promptUsed TEXT NOT NULL DEFAULT '',
                createdAtMillis INTEGER NOT NULL DEFAULT 0,
                updatedAtMillis INTEGER NOT NULL DEFAULT 0
              )
              """.trimIndent()
            )
            db.execSQL(
              """
              CREATE TABLE IF NOT EXISTS manual_memories (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                dateEpochDay INTEGER NOT NULL,
                title TEXT NOT NULL,
                caption TEXT NOT NULL DEFAULT '',
                memoryType TEXT NOT NULL DEFAULT 'MANUAL',
                photoUri TEXT,
                isPrivate INTEGER NOT NULL DEFAULT 0,
                tagsCsv TEXT NOT NULL DEFAULT '',
                colorHex TEXT NOT NULL DEFAULT '#F0BFD2',
                createdAtMillis INTEGER NOT NULL DEFAULT 0
              )
              """.trimIndent()
            )
            db.execSQL(
              """
              CREATE TABLE IF NOT EXISTS mood_energy_entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                dateEpochDay INTEGER NOT NULL,
                timestampMillis INTEGER NOT NULL DEFAULT 0,
                moodScore INTEGER NOT NULL,
                energyScore INTEGER NOT NULL,
                moodLabel TEXT NOT NULL DEFAULT 'CALM',
                note TEXT NOT NULL DEFAULT '',
                contextTag TEXT NOT NULL DEFAULT ''
              )
              """.trimIndent()
            )
            db.execSQL(
              """
              CREATE TABLE IF NOT EXISTS quotes (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                text TEXT NOT NULL,
                author TEXT NOT NULL DEFAULT 'Little Days',
                category TEXT NOT NULL DEFAULT 'Calm',
                isFavorite INTEGER NOT NULL DEFAULT 0,
                isCustom INTEGER NOT NULL DEFAULT 0,
                createdAtMillis INTEGER NOT NULL DEFAULT 0
              )
              """.trimIndent()
            )
            db.execSQL(
              """
              CREATE TABLE IF NOT EXISTS routines (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                templateKind TEXT NOT NULL DEFAULT 'CUSTOM',
                colorHex TEXT NOT NULL DEFAULT '#BDA8E8',
                iconKey TEXT NOT NULL DEFAULT 'sun',
                reminderMinutesFromMidnight INTEGER,
                isStarterTemplate INTEGER NOT NULL DEFAULT 0,
                isArchived INTEGER NOT NULL DEFAULT 0,
                sortOrder INTEGER NOT NULL DEFAULT 0,
                createdAtMillis INTEGER NOT NULL DEFAULT 0
              )
              """.trimIndent()
            )
            db.execSQL(
              """
              CREATE TABLE IF NOT EXISTS routine_steps (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                routineId INTEGER NOT NULL,
                title TEXT NOT NULL,
                durationMinutes INTEGER NOT NULL DEFAULT 5,
                sortOrder INTEGER NOT NULL DEFAULT 0,
                isOptional INTEGER NOT NULL DEFAULT 0
              )
              """.trimIndent()
            )
            db.execSQL(
              """
              CREATE TABLE IF NOT EXISTS routine_sessions (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                routineId INTEGER NOT NULL,
                routineTitleSnapshot TEXT NOT NULL,
                dateEpochDay INTEGER NOT NULL,
                completedStepsCount INTEGER NOT NULL,
                totalStepsCount INTEGER NOT NULL,
                completedStepTitlesJson TEXT NOT NULL DEFAULT '[]',
                totalActiveSeconds INTEGER NOT NULL DEFAULT 0,
                startedAtMillis INTEGER NOT NULL DEFAULT 0,
                finishedAtMillis INTEGER
              )
              """.trimIndent()
            )
            db.execSQL(
              """
              CREATE TABLE IF NOT EXISTS break_records (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                dateEpochDay INTEGER NOT NULL,
                timerSessionId INTEGER,
                breakKind TEXT NOT NULL DEFAULT 'SHORT_BREAK',
                plannedMinutes INTEGER NOT NULL DEFAULT 5,
                actualSeconds INTEGER NOT NULL DEFAULT 0,
                status TEXT NOT NULL DEFAULT 'COMPLETED',
                startedAtMillis INTEGER NOT NULL DEFAULT 0,
                endedAtMillis INTEGER NOT NULL DEFAULT 0,
                note TEXT NOT NULL DEFAULT ''
              )
              """.trimIndent()
            )

            // Non-destructively copy v1 daily_journals into journal_entries
            db.execSQL(
              """
              INSERT INTO journal_entries (
                dateEpochDay, title, bodyText, accomplishedText, learnedText, feelingText, tomorrowNotesText, mood, createdAtMillis, updatedAtMillis
              )
              SELECT
                dateEpochDay,
                'Daily Reflection',
                '',
                accomplishedText,
                learnedText,
                feelingText,
                tomorrowNotesText,
                mood,
                updatedAtMillis,
                updatedAtMillis
              FROM daily_journals
              """.trimIndent()
            )
          }
        }
      )
  }
}
