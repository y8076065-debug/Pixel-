package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LittleDaysDatabase
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.HabitCheckInEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.SubtaskEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TimelineEntryEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.data.repository.LittleDaysRepository
import com.example.data.repository.PlannerRepository
import com.example.domain.model.CaptureType
import com.example.domain.model.ClassificationKind
import com.example.domain.model.EventRecurrenceType
import com.example.domain.model.HabitCheckInStatus
import com.example.domain.model.HabitScheduleType
import com.example.domain.model.HabitType
import com.example.domain.model.SessionStatus
import com.example.domain.model.TimelineSourceType
import com.example.domain.model.TimerMode
import com.example.domain.planner.CalendarEventRecurrence
import com.example.domain.planner.HabitStreakCalculator
import com.example.domain.planner.TimelineAssembler
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase1LifeOsTest {

  private lateinit var context: Context
  private lateinit var db: LittleDaysDatabase
  private lateinit var baseRepo: LittleDaysRepository
  private lateinit var plannerRepo: PlannerRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db =
      Room.inMemoryDatabaseBuilder(context, LittleDaysDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    baseRepo =
      LittleDaysRepository(
        database = db,
        categoryDao = db.categoryDao(),
        classificationDao = db.classificationDao(),
        taskDao = db.taskDao(),
        dailyPlanDao = db.dailyPlanDao(),
        timerSessionDao = db.timerSessionDao(),
        dailyJournalDao = db.dailyJournalDao(),
      )
    plannerRepo =
      PlannerRepository(
        database = db,
        littleDaysRepository = baseRepo,
        taskDao = db.taskDao(),
        dailyPlanDao = db.dailyPlanDao(),
        subtaskDao = db.subtaskDao(),
        timelineEntryDao = db.timelineEntryDao(),
        habitDao = db.habitDao(),
        habitCheckInDao = db.habitCheckInDao(),
        calendarEventDao = db.calendarEventDao(),
        capturedItemDao = db.capturedItemDao(),
        journalEntryDao = db.journalEntryDao(),
      )
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `migration 1 to 2 preserves v1 tasks sessions journals and creates new tables`() = runTest {
    val dbName = "migration_test_v1_v2.db"
    context.deleteDatabase(dbName)

    val helperFactory = FrameworkSQLiteOpenHelperFactory()
    val v1Helper =
      helperFactory.create(
        SupportSQLiteOpenHelper.Configuration.builder(context)
          .name(dbName)
          .callback(
            object : SupportSQLiteOpenHelper.Callback(1) {
              override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS categories (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, colorHex TEXT NOT NULL, iconKey TEXT NOT NULL, defaultClassificationName TEXT NOT NULL, defaultClassificationKind TEXT NOT NULL, isDefault INTEGER NOT NULL, sortOrder INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS classifications (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, kind TEXT NOT NULL, isDefault INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS tasks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, description TEXT NOT NULL, categoryId INTEGER NOT NULL, categoryNameSnapshot TEXT NOT NULL, classificationName TEXT NOT NULL, classificationKind TEXT NOT NULL, targetDurationMinutes INTEGER NOT NULL, colorHex TEXT NOT NULL, iconKey TEXT NOT NULL, isOptional INTEGER NOT NULL, recurrenceType TEXT NOT NULL, scheduledDateEpochDay INTEGER, weekdaysMask INTEGER NOT NULL, customDatesCsv TEXT NOT NULL, isTemplate INTEGER NOT NULL, isArchived INTEGER NOT NULL, defaultTimerMode TEXT NOT NULL, sortOrder INTEGER NOT NULL, createdAtMillis INTEGER NOT NULL, updatedAtMillis INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS daily_plans (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, dateEpochDay INTEGER NOT NULL, taskId INTEGER, title TEXT NOT NULL, description TEXT NOT NULL, categoryId INTEGER NOT NULL, categoryName TEXT NOT NULL, classificationName TEXT NOT NULL, classificationKind TEXT NOT NULL, targetDurationMinutes INTEGER NOT NULL, colorHex TEXT NOT NULL, iconKey TEXT NOT NULL, isOptional INTEGER NOT NULL, isCompleted INTEGER NOT NULL, isDismissedFromDate INTEGER NOT NULL, defaultTimerMode TEXT NOT NULL, sortOrder INTEGER NOT NULL, createdAtMillis INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS timer_sessions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, taskId INTEGER, dailyPlanId INTEGER, dateEpochDay INTEGER NOT NULL, activityNameSnapshot TEXT NOT NULL, categoryNameSnapshot TEXT NOT NULL, classificationName TEXT NOT NULL, classificationKind TEXT NOT NULL, colorHex TEXT NOT NULL, iconKey TEXT NOT NULL, timerMode TEXT NOT NULL, targetDurationSeconds INTEGER NOT NULL, actualActiveSeconds INTEGER NOT NULL, startTimestampMillis INTEGER NOT NULL, endTimestampMillis INTEGER, lastResumedWallMillis INTEGER, lastResumedElapsedRealtimeMillis INTEGER, accumulatedActiveMillisBeforeCurrentRun INTEGER NOT NULL, pausedCount INTEGER NOT NULL, status TEXT NOT NULL, targetReachedNotified INTEGER NOT NULL, isQuickActivity INTEGER NOT NULL, notes TEXT NOT NULL, breakSecondsTotal INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS daily_journals (dateEpochDay INTEGER PRIMARY KEY NOT NULL, accomplishedText TEXT NOT NULL, learnedText TEXT NOT NULL, feelingText TEXT NOT NULL, tomorrowNotesText TEXT NOT NULL, mood TEXT, updatedAtMillis INTEGER NOT NULL)")
              }

              override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            }
          )
          .build()
      )

    v1Helper.writableDatabase.apply {
      execSQL("INSERT INTO tasks (id, title, description, categoryId, categoryNameSnapshot, classificationName, classificationKind, targetDurationMinutes, colorHex, iconKey, isOptional, recurrenceType, scheduledDateEpochDay, weekdaysMask, customDatesCsv, isTemplate, isArchived, defaultTimerMode, sortOrder, createdAtMillis, updatedAtMillis) VALUES (1, 'Legacy V1 Task', 'desc', 1, 'Work', 'Productive', 'PRODUCTIVE', 30, '#BDA8E8', 'laptop', 0, 'ONE_TIME', 20000, 0, '', 0, 0, 'COUNTDOWN', 0, 1000, 1000)")
      execSQL("INSERT INTO daily_journals (dateEpochDay, accomplishedText, learnedText, feelingText, tomorrowNotesText, mood, updatedAtMillis) VALUES (20000, 'Built v1', 'Room SQL', 'Great', 'Test v2', 'HAPPY', 5000)")
      close()
    }
    v1Helper.close()

    val migratedDb =
      Room.databaseBuilder(context, LittleDaysDatabase::class.java, dbName)
        .addMigrations(*LittleDaysDatabase.MIGRATIONS)
        .allowMainThreadQueries()
        .build()

    val tasks = migratedDb.taskDao().getAllTasks()
    assertEquals(1, tasks.size)
    assertEquals("Legacy V1 Task", tasks.first().title)

    val journalEntries = migratedDb.journalEntryDao().getAll()
    assertEquals(1, journalEntries.size)
    assertEquals("Built v1", journalEntries.first().accomplishedText)

    migratedDb.close()
    context.deleteDatabase(dbName)
  }

  @Test
  fun `habit streak calculator handles daily specific days times per week and gentle skips`() {
    val today = LocalDate.of(2026, 12, 7) // Monday
    val dailyHabit = HabitEntity(id = 1L, title = "Hydrate", habitType = HabitType.BUILD, scheduleType = HabitScheduleType.DAILY, dailyTargetCount = 2)
    val checkIns =
      listOf(
        HabitCheckInEntity(habitId = 1L, dateEpochDay = today.toEpochDay(), completedCount = 2, status = HabitCheckInStatus.COMPLETED),
        HabitCheckInEntity(habitId = 1L, dateEpochDay = today.minusDays(1).toEpochDay(), completedCount = 0, status = HabitCheckInStatus.SKIPPED),
        HabitCheckInEntity(habitId = 1L, dateEpochDay = today.minusDays(2).toEpochDay(), completedCount = 2, status = HabitCheckInStatus.COMPLETED),
      )
    val stats = HabitStreakCalculator.computeStats(dailyHabit, checkIns, today)
    assertEquals(2, stats.currentStreak)

    val specificMask = (1 shl (DayOfWeek.MONDAY.value - 1)) or (1 shl (DayOfWeek.FRIDAY.value - 1))
    val specificHabit = HabitEntity(id = 2L, title = "Gym", scheduleType = HabitScheduleType.SPECIFIC_DAYS, weekdaysMask = specificMask)
    assertTrue(HabitStreakCalculator.isScheduledForDate(specificHabit, today)) // Mon
    assertFalse(HabitStreakCalculator.isScheduledForDate(specificHabit, today.plusDays(1))) // Tue

    val weeklyHabit = HabitEntity(id = 3L, title = "Run", scheduleType = HabitScheduleType.TIMES_PER_WEEK, targetTimesPerWeek = 3)
    val wStats =
      HabitStreakCalculator.computeStats(
        weeklyHabit,
        listOf(
          HabitCheckInEntity(habitId = 3L, dateEpochDay = today.toEpochDay(), status = HabitCheckInStatus.COMPLETED),
          HabitCheckInEntity(habitId = 3L, dateEpochDay = today.plusDays(1).toEpochDay(), status = HabitCheckInStatus.COMPLETED),
          HabitCheckInEntity(habitId = 3L, dateEpochDay = today.plusDays(2).toEpochDay(), status = HabitCheckInStatus.COMPLETED),
        ),
        today,
      )
    assertEquals(1, wStats.currentStreak)
  }

  @Test
  fun `timeline assembler resolves overlapping lanes and midnight spillover`() {
    val today = LocalDate.of(2026, 12, 7)
    val yesterday = today.minusDays(1)
    val entries =
      listOf(
        TimelineEntryEntity(
          id = 1L,
          dateEpochDay = yesterday.toEpochDay(),
          title = "Late Night Coding",
          startMinutesFromMidnight = 23 * 60 + 30,
          durationMinutes = 90, // spills 60m into today 00:00..01:00
        ),
        TimelineEntryEntity(
          id = 2L,
          dateEpochDay = today.toEpochDay(),
          title = "Deep Work",
          startMinutesFromMidnight = 9 * 60,
          durationMinutes = 120,
        ),
      )
    val events =
      listOf(
        CalendarEventEntity(
          id = 10L,
          title = "Team Sync",
          dateEpochDay = today.toEpochDay(),
          startMinutesFromMidnight = 9 * 60 + 30,
          durationMinutes = 60,
          recurrenceType = EventRecurrenceType.WEEKLY,
        )
      )
    val session =
      TimerSessionEntity(
        id = 99L,
        dateEpochDay = today.toEpochDay(),
        activityNameSnapshot = "Reading",
        categoryNameSnapshot = "Reading",
        classificationName = "Leisure",
        classificationKind = ClassificationKind.LEISURE,
        colorHex = "#D6C5F0",
        iconKey = "book",
        timerMode = TimerMode.COUNTDOWN,
        targetDurationSeconds = 1800,
        actualActiveSeconds = 1800,
        startTimestampMillis = today.atTime(14, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
        status = SessionStatus.COMPLETED,
      )

    val layout = TimelineAssembler.assembleForDate(today, entries, emptyList(), events, listOf(session))
    val cont = layout.timedBlocks.firstOrNull { it.isMidnightContinuation }
    assertTrue(cont != null && cont.startMinutes == 0 && cont.durationMinutes == 60)

    val overlappingPair = layout.timedBlocks.filter { it.startMinutes in (9 * 60)..(10 * 60) }
    assertEquals(2, overlappingPair.size)
    assertTrue(overlappingPair.all { it.laneCount == 2 })
    assertEquals(setOf(0, 1), overlappingPair.map { it.laneIndex }.toSet())
    assertTrue(layout.timedBlocks.any { it.sourceType == TimelineSourceType.FOCUS && it.title == "Reading" })
  }

  @Test
  fun `capture conversions and parent task deletion preserve subtasks when requested`() = runTest {
    baseRepo.ensureSeeded()
    val captureId = plannerRepo.addCapture("Prepare slides", CaptureType.TASK)
    val captured = db.capturedItemDao().getById(captureId)!!
    val convertedTaskId = plannerRepo.convertCaptureToTask(captured, LocalDate.now())
    assertTrue(convertedTaskId > 0L)

    plannerRepo.addSubtask(convertedTaskId, "Gather charts")
    plannerRepo.addSubtask(convertedTaskId, "Write summary")
    val parent = plannerRepo.getTaskById(convertedTaskId)!!
    assertEquals(2, plannerRepo.getSubtasksForTask(parent.id).size)

    plannerRepo.deleteTaskWithSubtaskHandling(parent, preserveSubtasksAsStandalone = true)
    val allTasks = plannerRepo.observeAllNonTemplateTasks().first()
    assertTrue(allTasks.any { it.title == "Gather charts" })
    assertTrue(allTasks.any { it.title == "Write summary" })
    assertFalse(allTasks.any { it.id == parent.id })
  }
}
