package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.export.BackupAndExportManager
import com.example.data.export.RestoreResult
import com.example.data.local.LittleDaysDatabase
import com.example.data.local.entity.DailyJournalEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.LittleDaysRepository
import com.example.domain.model.ClassificationKind
import com.example.domain.model.MoodType
import com.example.domain.model.RecurrenceType
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RepositoryAndBackupTest {

  private lateinit var context: Context
  private lateinit var db: LittleDaysDatabase
  private lateinit var repository: LittleDaysRepository
  private lateinit var backupManager: BackupAndExportManager

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db =
      Room.inMemoryDatabaseBuilder(context, LittleDaysDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    val prefs = UserPreferencesRepository(context)
    repository =
      LittleDaysRepository(
        database = db,
        categoryDao = db.categoryDao(),
        classificationDao = db.classificationDao(),
        taskDao = db.taskDao(),
        dailyPlanDao = db.dailyPlanDao(),
        timerSessionDao = db.timerSessionDao(),
        dailyJournalDao = db.dailyJournalDao(),
      )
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
        json = Json {
          prettyPrint = true
          ignoreUnknownKeys = true
          encodeDefaults = true
        },
      )
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `task recurrence materialization copy checklist and json backup restore roundtrip`() = runTest {
    repository.ensureSeeded()
    val today = LocalDate.of(2026, 12, 7)
    val tomorrow = today.plusDays(1)

    val task =
      TaskEntity(
        title = "Morning Sketch",
        categoryId = 1L,
        categoryNameSnapshot = "Personal",
        classificationName = "Personal care",
        classificationKind = ClassificationKind.PERSONAL_CARE,
        targetDurationMinutes = 20,
        colorHex = "#F3D49B",
        iconKey = "brush",
        recurrenceType = RecurrenceType.ONE_TIME,
        scheduledDateEpochDay = today.toEpochDay(),
      )
    repository.saveTask(task, today)
    val todayPlans = repository.observeDailyPlans(today).first()
    assertEquals(1, todayPlans.size)
    assertEquals("Morning Sketch", todayPlans.first().title)

    // Copy checklist to tomorrow
    val copiedCount = repository.copyDayChecklist(today, tomorrow)
    assertEquals(1, copiedCount)
    val tomorrowPlans = repository.observeDailyPlans(tomorrow).first()
    assertEquals(1, tomorrowPlans.size)

    // Save Journal
    repository.saveJournal(
      DailyJournalEntity(
        dateEpochDay = today.toEpochDay(),
        accomplishedText = "Sketched for 20 minutes",
        mood = MoodType.CALM,
      )
    )

    // Export JSON Backup
    val jsonBackup = backupManager.createJsonBackup()
    assertTrue(jsonBackup.contains("Morning Sketch"))

    // Reject invalid backup
    val badResult = backupManager.restoreFromJson("{\"appName\": \"OtherApp\"}")
    assertTrue(badResult is RestoreResult.InvalidBackup)

    // Clear and restore valid backup
    repository.clearAllUserData()
    assertEquals(0, repository.observeDailyPlans(today).first().size)

    val restoreRes = backupManager.restoreFromJson(jsonBackup)
    assertTrue(restoreRes is RestoreResult.Success)
    assertEquals(1, repository.observeDailyPlans(today).first().size)
    assertEquals(
      MoodType.CALM,
      repository.observeJournalForDate(today).first()?.mood,
    )
  }
}
