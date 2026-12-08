package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.export.BackupAndExportManager
import com.example.data.export.ExportFilterOptions
import com.example.data.export.LittleDaysBackup
import com.example.data.export.RestoreMode
import com.example.data.export.RestoreResult
import com.example.data.local.LittleDaysDatabase
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.JournalEntryEntity
import com.example.data.local.entity.MoodEnergyEntryEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.DefaultSeedData
import com.example.domain.model.ClassificationKind
import com.example.domain.model.DashboardWidgetSize
import com.example.domain.model.DefaultDashboardWidgets
import com.example.domain.model.GoalType
import com.example.domain.model.MoodCheckInLabel
import com.example.domain.model.MoodType
import com.example.domain.model.SessionStatus
import com.example.ui.search.SearchResultType
import com.example.ui.search.SearchSortMode
import com.example.ui.search.SearchViewModel
import com.example.ui.widgets.WidgetsCustomizeViewModel
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase5SearchBackupWidgetsTest {

  private lateinit var context: Context
  private lateinit var db: LittleDaysDatabase
  private lateinit var prefs: UserPreferencesRepository
  private lateinit var backupManager: BackupAndExportManager
  private val json = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  @Before
  fun setUp() {
    Dispatchers.setMain(StandardTestDispatcher())
    context = ApplicationProvider.getApplicationContext()
    db =
      Room.inMemoryDatabaseBuilder(context, LittleDaysDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    prefs = UserPreferencesRepository(context)
    backupManager =
      BackupAndExportManager(
        database = db,
        categoryDao = db.categoryDao(),
        classificationDao = db.classificationDao(),
        taskDao = db.taskDao(),
        dailyPlanDao = db.dailyPlanDao(),
        timerSessionDao = db.timerSessionDao(),
        dailyJournalDao = db.dailyJournalDao(),
        preferencesRepository = prefs,
        json = json,
      )
  }

  @After
  fun tearDown() {
    File(context.filesDir, "backups").deleteRecursively()
    db.close()
    Dispatchers.resetMain()
  }

  @Test
  fun `v2 backup inspect restore safety snapshot and v1 backward compatibility work`() = runTest {
    db.classificationDao().insertAll(DefaultSeedData.defaultClassifications)
    db.categoryDao().insertAll(DefaultSeedData.defaultCategories)

    val day1 = LocalDate.of(2026, 12, 5).toEpochDay()
    db.taskDao().insert(
      TaskEntity(
        title = "Original Deep Work",
        categoryId = 1L,
        categoryNameSnapshot = "Work",
        classificationName = "Productive",
        classificationKind = ClassificationKind.PRODUCTIVE,
        targetDurationMinutes = 45,
        colorHex = "#D8D2F2",
        iconKey = "work",
        scheduledDateEpochDay = day1,
      )
    )
    db.goalDao().insert(
      GoalEntity(
        title = "Ship Feature",
        goalType = GoalType.NUMERIC,
        targetValue = 10.0,
        currentValue = 5.0,
        unitLabel = "tasks",
        colorHex = "#B6D2EF",
      )
    )
    db.journalEntryDao().insert(
      JournalEntryEntity(
        dateEpochDay = day1,
        title = "Quiet Reflection",
        bodyText = "Stayed steady",
        isPrivate = true,
      )
    )

    val v2Json = backupManager.createJsonBackup()
    val preview = backupManager.inspectBackup(v2Json).getOrThrow()
    assertEquals(2, preview.schemaVersion)
    assertEquals(1, preview.tasksCount)
    assertEquals(1, preview.goalsCount)
    assertEquals(1, preview.journalsCount)

    // Add an extra item before SAFE_MERGE restore of a v1 backup
    val day2 = day1 + 1
    val v1Backup =
      json.encodeToString(
        LittleDaysBackup.serializer(),
        LittleDaysBackup(
          schemaVersion = 1,
          tasks =
            listOf(
              TaskEntity(
                title = "Imported v1 Task",
                categoryId = 1L,
                categoryNameSnapshot = "Work",
                classificationName = "Productive",
                classificationKind = ClassificationKind.PRODUCTIVE,
                targetDurationMinutes = 30,
                colorHex = "#D8D2F2",
                iconKey = "work",
                scheduledDateEpochDay = day2,
              )
            ),
        ),
      )

    val mergeResult = backupManager.restoreFromJsonWithMode(v1Backup, RestoreMode.SAFE_MERGE, context)
    assertTrue(mergeResult is RestoreResult.Success)
    val snapshotPath = (mergeResult as RestoreResult.Success).safetySnapshotPath
    assertNotNull(snapshotPath)
    assertTrue(File(snapshotPath!!).exists())

    val mergedTitles = db.taskDao().getAllTasks().map { it.title }.toSet()
    assertTrue("Original Deep Work" in mergedTitles)
    assertTrue("Imported v1 Task" in mergedTitles)

    // FULL_REPLACE restores exact v2 snapshot cleanly
    val replaceResult = backupManager.restoreFromJsonWithMode(v2Json, RestoreMode.FULL_REPLACE, context)
    assertTrue(replaceResult is RestoreResult.Success)
    val replacedTitles = db.taskDao().getAllTasks().map { it.title }
    assertEquals(listOf("Original Deep Work"), replacedTitles)
  }

  @Test
  fun `selective csv and json export respect filters and exclude sensitive data by default`() = runTest {
    val dayInRange = LocalDate.of(2026, 12, 4).toEpochDay()
    val dayOutOfRange = LocalDate.of(2026, 11, 20).toEpochDay()

    db.taskDao().insert(
      TaskEntity(
        title = "In Range Task",
        categoryId = 1L,
        categoryNameSnapshot = "Personal",
        classificationName = "Personal care",
        classificationKind = ClassificationKind.PERSONAL_CARE,
        targetDurationMinutes = 25,
        colorHex = "#F3D49B",
        iconKey = "leaf",
        scheduledDateEpochDay = dayInRange,
      )
    )
    db.taskDao().insert(
      TaskEntity(
        title = "Old Task",
        categoryId = 1L,
        categoryNameSnapshot = "Personal",
        classificationName = "Personal care",
        classificationKind = ClassificationKind.PERSONAL_CARE,
        targetDurationMinutes = 25,
        colorHex = "#F3D49B",
        iconKey = "leaf",
        scheduledDateEpochDay = dayOutOfRange,
      )
    )
    db.timerSessionDao().insert(
      TimerSessionEntity(
        activityNameSnapshot = "Reading Sprint",
        categoryNameSnapshot = "Personal",
        classificationName = "Leisure",
        classificationKind = ClassificationKind.LEISURE,
        colorHex = "#F7C8D0",
        iconKey = "book",
        timerMode = com.example.domain.model.TimerMode.COUNTDOWN,
        targetDurationSeconds = 600L,
        startTimestampMillis = 1_000_000L,
        endTimestampMillis = 1_600_000L,
        actualActiveSeconds = 600L,
        status = SessionStatus.COMPLETED,
        dateEpochDay = dayInRange,
      )
    )
    db.journalEntryDao().insert(
      JournalEntryEntity(
        dateEpochDay = dayInRange,
        title = "Private Secret Thought",
        bodyText = "Confidential body",
        isPrivate = true,
      )
    )
    db.moodEnergyDao().insert(
      MoodEnergyEntryEntity(
        dateEpochDay = dayInRange,
        moodScore = 4,
        energyScore = 3,
        moodLabel = MoodCheckInLabel.CALM,
        note = "Sensitive mood check-in",
      )
    )

    val safeCsv =
      backupManager.createSelectiveCsvExport(
        ExportFilterOptions(
          includeTasks = true,
          includeSessions = true,
          includeSensitiveJournals = false,
          includeSensitiveMoodEnergy = false,
          startEpochDay = dayInRange,
          endEpochDay = dayInRange,
        )
      )
    assertTrue(safeCsv.contains("In Range Task"))
    assertTrue(safeCsv.contains("Reading Sprint"))
    assertFalse(safeCsv.contains("Old Task"))
    assertFalse(safeCsv.contains("Private Secret Thought"))
    assertFalse(safeCsv.contains("Sensitive mood check-in"))

    val optedInJson =
      backupManager.createSelectiveJsonExport(
        ExportFilterOptions(
          includeTasks = false,
          includeSessions = false,
          includeTimeline = false,
          includeHabits = false,
          includeGoals = false,
          includeEvents = false,
          includeSensitiveJournals = true,
          includeSensitiveMoodEnergy = true,
        )
      )
    assertTrue(optedInJson.contains("Private Secret Thought"))
    assertTrue(optedInJson.contains("Sensitive mood check-in"))
  }

  @Test
  fun `widgets customize viewmodel toggles resizes reorders and resets widgets`() = runTest {
    val growthRepo =
      com.example.data.repository.GrowthRepository(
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
        json = json,
      )
    prefs.resetAll()
    val vm = WidgetsCustomizeViewModel(prefs, growthRepo)
    advanceUntilIdle()

    val initial = DefaultDashboardWidgets.defaults
    assertEquals(initial.size, vm.uiState.value.widgets.size)

    val targetId = initial.first().id
    vm.toggleVisibility(targetId)
    vm.toggleSize(targetId)
    vm.updateTitleAndLink(targetId, "Morning Focus", 42L)
    vm.moveDown(0)

    val updatedList =
      prefs.preferences
        .first { list -> list.dashboardWidgets.getOrNull(1)?.id == targetId && list.dashboardWidgets.getOrNull(1)?.customTitle == "Morning Focus" }
        .dashboardWidgets
    val moved = updatedList[1]
    assertEquals(targetId, moved.id)
    assertEquals(!initial.first().isVisible, moved.isVisible)
    assertEquals(DashboardWidgetSize.COMPACT, moved.size)
    assertEquals("Morning Focus", moved.customTitle)
    assertEquals(42L, moved.linkedRecordId)

    vm.resetDefaults()
    val resetList =
      prefs.preferences
        .first { it.dashboardWidgets == DefaultDashboardWidgets.defaults }
        .dashboardWidgets
    assertEquals(DefaultDashboardWidgets.defaults, resetList)
  }

  @Test
  fun `universal search queries across modules and ranks exact prefix matches highest`() = runTest {
    val day = LocalDate.of(2026, 12, 7).toEpochDay()
    db.taskDao().insert(
      TaskEntity(
        title = "Studio Sketching",
        categoryId = 1L,
        categoryNameSnapshot = "Creative",
        classificationName = "Personal care",
        classificationKind = ClassificationKind.PERSONAL_CARE,
        targetDurationMinutes = 30,
        colorHex = "#F3D49B",
        iconKey = "brush",
        scheduledDateEpochDay = day,
        updatedAtMillis = 100L,
      )
    )
    db.goalDao().insert(
      GoalEntity(
        title = "Daily Sketchbook",
        description = "Practice line art",
        goalType = GoalType.NUMERIC,
        targetValue = 30.0,
        currentValue = 5.0,
        unitLabel = "pages",
        colorHex = "#D8D2F2",
        updatedAtMillis = 500L,
      )
    )
    db.calendarEventDao().insert(
      CalendarEventEntity(
        title = "Art Gallery Visit",
        description = "Sketch exhibition",
        dateEpochDay = day,
        colorHex = "#B6D2EF",
        createdAtMillis = 900L,
      )
    )
    db.habitDao().insert(
      HabitEntity(
        title = "Sketch",
        description = "15 mins daily",
        colorHex = "#FCE2B8",
        createdAtMillis = 50L,
      )
    )

    val searchVm =
      SearchViewModel(
        taskDao = db.taskDao(),
        subtaskDao = db.subtaskDao(),
        habitDao = db.habitDao(),
        timelineEntryDao = db.timelineEntryDao(),
        calendarEventDao = db.calendarEventDao(),
        goalDao = db.goalDao(),
        journalEntryDao = db.journalEntryDao(),
        manualMemoryDao = db.manualMemoryDao(),
        capturedItemDao = db.capturedItemDao(),
        routineDao = db.routineDao(),
        timerSessionDao = db.timerSessionDao(),
        preferencesRepository = prefs,
      )

    val byRelevance = searchVm.executeSearch("Sketch", null, SearchSortMode.RELEVANCE)
    assertEquals(4, byRelevance.size)
    // Exact title match "Sketch" scores 100
    assertEquals(SearchResultType.HABIT, byRelevance.first().type)

    val onlyEvents = searchVm.executeSearch("Sketch", SearchResultType.EVENT, SearchSortMode.RELEVANCE)
    assertEquals(1, onlyEvents.size)
    assertEquals("Art Gallery Visit", onlyEvents.first().title)

    val byRecent = searchVm.executeSearch("Sketch", null, SearchSortMode.RECENT)
    assertEquals(SearchResultType.EVENT, byRecent.first().type)
  }
}
