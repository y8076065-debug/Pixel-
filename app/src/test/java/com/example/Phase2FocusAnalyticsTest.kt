package com.example

import com.example.data.local.entity.BreakRecordEntity
import com.example.data.local.entity.HabitCheckInEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.TimelineEntryEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.model.BreakKind
import com.example.domain.model.BreakStatus
import com.example.domain.model.ClassificationKind
import com.example.domain.model.HabitCheckInStatus
import com.example.domain.model.SessionStatus
import com.example.domain.model.TimelineSourceType
import com.example.domain.model.TimelineStatus
import com.example.domain.model.TimerMode
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase2FocusAnalyticsTest {

  @Test
  fun `range analytics avoids double counting focus linked timeline blocks and separates breaks`() {
    val today = LocalDate.of(2026, 12, 7)
    val epoch = today.toEpochDay()

    val focusSession =
      TimerSessionEntity(
        id = 1L,
        dateEpochDay = epoch,
        activityNameSnapshot = "Deep Coding",
        categoryNameSnapshot = "Work",
        classificationName = "Productive",
        classificationKind = ClassificationKind.PRODUCTIVE,
        colorHex = "#BDA8E8",
        iconKey = "laptop",
        timerMode = TimerMode.COUNTDOWN,
        targetDurationSeconds = 1800,
        actualActiveSeconds = 1800, // 30m
        startTimestampMillis = 1000L,
        status = SessionStatus.COMPLETED,
        breakSecondsTotal = 300L, // 5m break
      )

    val linkedTimelineBlock =
      TimelineEntryEntity(
        id = 10L,
        dateEpochDay = epoch,
        title = "Deep Coding",
        categoryNameSnapshot = "Work",
        classificationKind = ClassificationKind.PRODUCTIVE,
        startMinutesFromMidnight = 9 * 60,
        durationMinutes = 30,
        status = TimelineStatus.COMPLETED,
        sourceType = TimelineSourceType.FOCUS, // MUST NOT double count
        linkedSourceId = 1L,
      )

    val standaloneCompletedBlock =
      TimelineEntryEntity(
        id = 11L,
        dateEpochDay = epoch,
        title = "Guitar Practice",
        categoryNameSnapshot = "Creative",
        classificationKind = ClassificationKind.LEISURE,
        startMinutesFromMidnight = 18 * 60,
        durationMinutes = 20, // +1200s
        status = TimelineStatus.COMPLETED,
        sourceType = TimelineSourceType.MANUAL,
      )

    val standaloneBreak =
      BreakRecordEntity(
        id = 1L,
        dateEpochDay = epoch,
        timerSessionId = null,
        breakKind = BreakKind.MINDFUL_PAUSE,
        plannedMinutes = 3,
        actualSeconds = 180L,
        status = BreakStatus.COMPLETED,
        startedAtMillis = 5000L,
        endedAtMillis = 185000L,
      )

    val summary =
      AnalyticsCalculator.computeRangeAnalytics(
        startDate = today,
        endDate = today,
        sessions = listOf(focusSession),
        timelineEntries = listOf(linkedTimelineBlock, standaloneCompletedBlock),
        breakRecords = listOf(standaloneBreak),
        habits = listOf(HabitEntity(id = 1L, title = "Read")),
        habitCheckIns = listOf(HabitCheckInEntity(habitId = 1L, dateEpochDay = epoch, status = HabitCheckInStatus.COMPLETED)),
      )

    assertEquals(3000L, summary.totalFocusSeconds) // 1800 + 1200 ONLY
    assertEquals(480L, summary.totalBreakSeconds) // 300 + 180
    assertEquals(1800L, summary.productiveSeconds)
    assertEquals(1200L, summary.leisureSeconds)
    assertFalse(summary.hasSufficientPriorData)
    assertEquals(1, summary.habitSummary.completedCheckIns)
    assertEquals(2, summary.records.size)

    // Prior period comparison when prior data exists
    val yesterdaySession = focusSession.copy(id = 2L, dateEpochDay = epoch - 1L, actualActiveSeconds = 600L)
    val withPrior =
      AnalyticsCalculator.computeRangeAnalytics(
        startDate = today,
        endDate = today,
        sessions = listOf(focusSession, yesterdaySession),
        timelineEntries = listOf(standaloneCompletedBlock),
        breakRecords = emptyList(),
        habits = emptyList(),
        habitCheckIns = emptyList(),
      )
    assertTrue(withPrior.hasSufficientPriorData)
    assertEquals(600L, withPrior.previousPeriodFocusSeconds)
    assertEquals(2400L, withPrior.deltaVsPreviousSeconds)
  }
}
