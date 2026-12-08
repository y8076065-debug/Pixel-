package com.example.test

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LittleDaysDatabase
import com.example.data.local.entity.JournalEntryEntity
import com.example.data.local.entity.TimelineEntryEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.data.repository.MemoriesRepository
import com.example.domain.model.ClassificationKind
import com.example.domain.model.MemoryType
import com.example.domain.model.MoodType
import com.example.domain.model.SessionStatus
import com.example.domain.model.TimelineSourceType
import com.example.domain.model.TimelineStatus
import com.example.domain.model.TimerMode
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Phase4MemoriesTest {
  private lateinit var db: LittleDaysDatabase
  private lateinit var repo: MemoriesRepository

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, LittleDaysDatabase::class.java).allowMainThreadQueries().build()
    repo =
      MemoriesRepository(
        journalEntryDao = db.journalEntryDao(),
        legacyJournalDao = db.dailyJournalDao(),
        manualMemoryDao = db.manualMemoryDao(),
        taskDao = db.taskDao(),
        habitDao = db.habitDao(),
        habitCheckInDao = db.habitCheckInDao(),
        timerSessionDao = db.timerSessionDao(),
        timelineEntryDao = db.timelineEntryDao(),
        breakRecordDao = db.breakRecordDao(),
        moodEnergyDao = db.moodEnergyDao(),
        quoteDao = db.quoteDao(),
      )
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun multiEntryJournalPerDayAndPinVerification() = runBlocking {
    val today = LocalDate.now().toEpochDay()
    repo.saveJournalEntry(
      JournalEntryEntity(
        dateEpochDay = today,
        title = "Morning tea",
        bodyText = "Started slowly",
        mood = MoodType.CALM,
        isPrivate = false,
      )
    )
    repo.saveJournalEntry(
      JournalEntryEntity(
        dateEpochDay = today,
        title = "Evening secret",
        bodyText = "Honest feelings",
        mood = MoodType.GRATEFUL,
        isPrivate = true,
      )
    )

    val dayEntries = repo.observeJournalEntriesForDate(today).first()
    assertEquals(2, dayEntries.size)

    val hash = repo.hashPin("2468")
    assertTrue(repo.verifyPin("2468", hash))
    assertFalse(repo.verifyPin("1111", hash))
  }

  @Test
  fun memoryLaneMatchesOnThisDayInEarlierYearsOnly() = runBlocking {
    val today = LocalDate.of(2026, 7, 15)
    val lastYearSameDay = LocalDate.of(2025, 7, 15).toEpochDay()
    val thisYearDay = today.toEpochDay()

    repo.addManualMemory(lastYearSameDay, "Beach sunset 2025", "Warm sky", null, false, "summer", "#F0BFD2")
    repo.addManualMemory(thisYearDay, "Today's walk", "Fresh breeze", null, false, "walk", "#BDA8E8")

    val all = repo.observeUnifiedMemories(includePrivate = true).first()
    val onThisDay = repo.filterOnThisDay(all, today = today)
    assertEquals(1, onThisDay.size)
    assertEquals("Beach sunset 2025", onThisDay.first().title)
    assertEquals(MemoryType.MANUAL, onThisDay.first().memoryType)
  }

  @Test
  fun wrappedSummaryAvoidsDoubleCountingFocusLinkedTimelineBlocks() = runBlocking {
    val date = LocalDate.of(2026, 8, 5)
    val epoch = date.toEpochDay()
    val sessId =
      db.timerSessionDao().insert(
        TimerSessionEntity(
          activityNameSnapshot = "Deep Writing",
          categoryNameSnapshot = "Writing",
          classificationName = "Productive",
          classificationKind = ClassificationKind.PRODUCTIVE,
          colorHex = "#BDA8E8",
          iconKey = "journal",
          timerMode = TimerMode.COUNTDOWN,
          targetDurationSeconds = 1800L,
          actualActiveSeconds = 1800L,
          startTimestampMillis = 1000L,
          endTimestampMillis = 2000L,
          dateEpochDay = epoch,
          status = SessionStatus.COMPLETED,
        )
      )
    // Linked timeline entry referencing focus session must NOT double count
    db.timelineEntryDao().insert(
      TimelineEntryEntity(
        dateEpochDay = epoch,
        title = "Deep Writing",
        categoryNameSnapshot = "Writing",
        startMinutesFromMidnight = 600,
        durationMinutes = 30,
        status = TimelineStatus.COMPLETED,
        sourceType = TimelineSourceType.FOCUS,
        linkedSourceId = sessId,
      )
    )

    val wrapped = repo.computeWrapped(2026, 8)
    assertEquals(1800L, wrapped.totalFocusSeconds)
    assertEquals("Writing", wrapped.topCategory)
  }

  @Test
  fun quotesSeedingPopulatesDeckAndDailyPickIsStable() = runBlocking {
    repo.ensureQuotesSeeded()
    val quotes = repo.observeQuotes().first()
    assertTrue(quotes.size >= 10)
    val picked = repo.pickDailyQuote(quotes, pinnedId = null, today = LocalDate.of(2026, 9, 1))
    assertNotNull(picked)
  }
}
