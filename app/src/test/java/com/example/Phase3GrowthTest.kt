package com.example.test

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LittleDaysDatabase
import com.example.data.local.entity.CountdownEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.data.repository.GrowthRepository
import com.example.domain.model.ClassificationKind
import com.example.domain.model.GoalStatus
import com.example.domain.model.GoalType
import com.example.domain.model.MoodCheckInLabel
import com.example.domain.model.RoutineTemplateKind
import com.example.domain.model.SessionStatus
import com.example.domain.model.TimerMode
import com.example.ui.countdowns.CountdownFormatter
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Phase3GrowthTest {
  private lateinit var db: LittleDaysDatabase
  private lateinit var repo: GrowthRepository

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, LittleDaysDatabase::class.java).allowMainThreadQueries().build()
    repo =
      GrowthRepository(
        database = db,
        goalDao = db.goalDao(),
        goalMilestoneDao = db.goalMilestoneDao(),
        goalProgressLogDao = db.goalProgressLogDao(),
        taskDao = db.taskDao(),
        habitDao = db.habitDao(),
        timerSessionDao = db.timerSessionDao(),
        countdownDao = db.countdownDao(),
        moodEnergyDao = db.moodEnergyDao(),
        routineDao = db.routineDao(),
        routineStepDao = db.routineStepDao(),
        routineSessionDao = db.routineSessionDao(),
        categoryDao = db.categoryDao(),
        json = Json { ignoreUnknownKeys = true; encodeDefaults = true },
      )
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun deleteGoalSafelyUnlinksTasksHabitsAndSessionsWithoutDeletingThem() = runBlocking {
    val goalId =
      repo.createGoal(
        title = "Write 10 essays",
        description = "",
        goalType = GoalType.NUMERIC,
        targetValue = 10.0,
        unitLabel = "essays",
        deadlineEpochDay = null,
        categoryId = 0L,
        categoryNameSnapshot = "Writing",
        colorHex = "#BDA8E8",
        iconKey = "journal",
      )
    val taskId =
      db.taskDao().insert(
        TaskEntity(
          title = "Draft essay 1",
          categoryId = 0L,
          categoryNameSnapshot = "Writing",
          classificationName = "Productive",
          classificationKind = ClassificationKind.PRODUCTIVE,
          targetDurationMinutes = 25,
          colorHex = "#BDA8E8",
          iconKey = "journal",
          linkedGoalId = goalId,
        )
      )
    val habitId = db.habitDao().insert(HabitEntity(title = "Write daily", linkedGoalId = goalId))
    val sessId =
      db.timerSessionDao().insert(
        TimerSessionEntity(
          activityNameSnapshot = "Essay focus",
          categoryNameSnapshot = "Writing",
          classificationName = "Productive",
          classificationKind = ClassificationKind.PRODUCTIVE,
          colorHex = "#BDA8E8",
          iconKey = "journal",
          timerMode = TimerMode.COUNTDOWN,
          targetDurationSeconds = 1500L,
          actualActiveSeconds = 1200L,
          startTimestampMillis = 1000L,
          endTimestampMillis = 2000L,
          dateEpochDay = LocalDate.now().toEpochDay(),
          status = SessionStatus.COMPLETED,
          linkedGoalId = goalId,
        )
      )

    repo.deleteGoalSafely(goalId)

    assertNull(db.goalDao().getById(goalId))
    val taskAfter = db.taskDao().getById(taskId)
    val habitAfter = db.habitDao().getById(habitId)
    val sessAfter = db.timerSessionDao().getById(sessId)
    assertNotNull(taskAfter)
    assertNull(taskAfter?.linkedGoalId)
    assertNotNull(habitAfter)
    assertNull(habitAfter?.linkedGoalId)
    assertNotNull(sessAfter)
    assertNull(sessAfter?.linkedGoalId)
  }

  @Test
  fun editGoalTargetPreservesProgressLogsAndReevaluatesStatus() = runBlocking {
    val goalId =
      repo.createGoal(
        title = "Read books",
        description = "",
        goalType = GoalType.NUMERIC,
        targetValue = 5.0,
        unitLabel = "books",
        deadlineEpochDay = null,
        categoryId = 0L,
        categoryNameSnapshot = "Learning",
        colorHex = "#B6D2EF",
        iconKey = "book",
      )
    repo.updateNumericProgress(goalId, 5.0, "Finished 5!")
    assertEquals(GoalStatus.COMPLETED, db.goalDao().getById(goalId)?.status)

    repo.editGoalTargetPreserveHistory(
      goalId = goalId,
      title = "Read books",
      description = "Stretch target",
      newTargetValue = 10.0,
      unitLabel = "books",
      deadlineEpochDay = null,
      colorHex = "#B6D2EF",
      iconKey = "book",
    )
    val updated = db.goalDao().getById(goalId)
    assertEquals(GoalStatus.ACTIVE, updated?.status)
    assertEquals(5.0, updated?.currentValue ?: 0.0, 0.01)
    assertEquals(1, db.goalProgressLogDao().getAll().size)
  }

  @Test
  fun routineCompletionSnapshotRemainsIndependentOfLaterEdits() = runBlocking {
    val routineId =
      repo.saveRoutineWithSteps(
        routineId = null,
        title = "Morning Warmup",
        description = "",
        templateKind = RoutineTemplateKind.MORNING,
        colorHex = "#F3D49B",
        iconKey = "sun",
        reminderMinutesFromMidnight = null,
        steps = listOf("Stretch" to 5, "Tea" to 5),
      )
    val routine = db.routineDao().getById(routineId)!!
    repo.recordRoutineCompletion(
      routine = routine,
      completedStepTitles = listOf("Stretch", "Tea"),
      totalStepsCount = 2,
      totalActiveSeconds = 600L,
      startedAtMillis = 1000L,
    )

    // Edit routine title and steps after completion
    repo.saveRoutineWithSteps(
      routineId = routineId,
      title = "Renamed Routine",
      description = "",
      templateKind = RoutineTemplateKind.MORNING,
      colorHex = "#F3D49B",
      iconKey = "sun",
      reminderMinutesFromMidnight = null,
      steps = listOf("New Only Step" to 10),
    )

    val logs = repo.observeRoutineSessions().first()
    assertEquals(1, logs.size)
    assertEquals("Morning Warmup", logs.first().routineTitleSnapshot)
    assertTrue(logs.first().completedStepTitlesJson.contains("Stretch"))
    assertEquals(2, logs.first().completedStepsCount)
  }

  @Test
  fun countdownAllDayUsesLocalCalendarDaysWithoutTimezoneShiftOffByOne() {
    val zone = ZoneId.of("America/Los_Angeles")
    val now = ZonedDateTime.of(2026, 6, 10, 23, 30, 0, 0, zone)
    val targetDay = LocalDate.of(2026, 6, 12).toEpochDay()
    val entity =
      CountdownEntity(
        title = "Summer Trip",
        targetEpochDay = targetDay,
        isAllDay = true,
      )
    val display = CountdownFormatter.formatCountdown(entity, now)
    assertEquals(2L, display.daysDelta)
    assertEquals("2 days left", display.primaryLabel)
    assertFalse(display.isPast)
  }

  @Test
  fun moodAndEnergyLogPersistsAccurateScores() = runBlocking {
    repo.addMoodEntry(
      moodScore = 5,
      energyScore = 4,
      moodLabel = MoodCheckInLabel.FOCUSED,
      note = "Clear morning",
      contextTag = "Desk",
    )
    val all = repo.observeMoodEntries().first()
    assertEquals(1, all.size)
    assertEquals(5, all.first().moodScore)
    assertEquals(4, all.first().energyScore)
    assertEquals(MoodCheckInLabel.FOCUSED, all.first().moodLabel)
  }
}
