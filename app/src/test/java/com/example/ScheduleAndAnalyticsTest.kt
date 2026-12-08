package com.example

import com.example.data.local.entity.DailyPlanEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.data.repository.ScheduleMatcher
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.model.ClassificationKind
import com.example.domain.model.RecurrenceType
import com.example.domain.model.SessionStatus
import com.example.domain.model.TimerMode
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleAndAnalyticsTest {

  private fun sampleTask(
    recurrenceType: RecurrenceType,
    scheduledDate: LocalDate? = null,
    weekdaysMask: Int = 0,
    customDatesCsv: String = "",
  ) =
    TaskEntity(
      id = 1L,
      title = "Study",
      categoryId = 1L,
      categoryNameSnapshot = "Learning",
      classificationName = "Productive",
      classificationKind = ClassificationKind.PRODUCTIVE,
      targetDurationMinutes = 30,
      colorHex = "#BDA8E8",
      iconKey = "code",
      recurrenceType = recurrenceType,
      scheduledDateEpochDay = scheduledDate?.toEpochDay(),
      weekdaysMask = weekdaysMask,
      customDatesCsv = customDatesCsv,
    )

  @Test
  fun `one time task matches only scheduled date`() {
    val d = LocalDate.of(2026, 12, 7)
    val task = sampleTask(RecurrenceType.ONE_TIME, scheduledDate = d)
    assertTrue(ScheduleMatcher.matchesDate(task, d))
    assertFalse(ScheduleMatcher.matchesDate(task, d.plusDays(1)))
    assertFalse(ScheduleMatcher.matchesDate(task, d.minusDays(1)))
  }

  @Test
  fun `daily task matches start date and future dates`() {
    val start = LocalDate.of(2026, 12, 7)
    val task = sampleTask(RecurrenceType.DAILY, scheduledDate = start)
    assertFalse(ScheduleMatcher.matchesDate(task, start.minusDays(1)))
    assertTrue(ScheduleMatcher.matchesDate(task, start))
    assertTrue(ScheduleMatcher.matchesDate(task, start.plusDays(15)))
  }

  @Test
  fun `weekday task matches only selected days`() {
    val start = LocalDate.of(2026, 12, 7) // Monday
    val mask =
      ScheduleMatcher.dayBit(DayOfWeek.MONDAY) or ScheduleMatcher.dayBit(DayOfWeek.WEDNESDAY)
    val task = sampleTask(RecurrenceType.WEEKDAYS, scheduledDate = start, weekdaysMask = mask)
    assertTrue(ScheduleMatcher.matchesDate(task, start)) // Mon
    assertFalse(ScheduleMatcher.matchesDate(task, start.plusDays(1))) // Tue
    assertTrue(ScheduleMatcher.matchesDate(task, start.plusDays(2))) // Wed
  }

  @Test
  fun `custom dates task matches listed dates`() {
    val d1 = LocalDate.of(2026, 12, 10)
    val d2 = LocalDate.of(2026, 12, 20)
    val csv = ScheduleMatcher.formatCustomDates(listOf(d1.toEpochDay(), d2.toEpochDay()))
    val task = sampleTask(RecurrenceType.CUSTOM_DATES, customDatesCsv = csv)
    assertTrue(ScheduleMatcher.matchesDate(task, d1))
    assertTrue(ScheduleMatcher.matchesDate(task, d2))
    assertFalse(ScheduleMatcher.matchesDate(task, d1.plusDays(1)))
  }

  @Test
  fun `analytics distinguishes productive leisure and exercise accurately`() {
    val today = LocalDate.of(2026, 12, 7)
    val epoch = today.toEpochDay()
    val sessions =
      listOf(
        TimerSessionEntity(
          id = 1,
          dateEpochDay = epoch,
          activityNameSnapshot = "Coding",
          categoryNameSnapshot = "Learning",
          classificationName = "Productive",
          classificationKind = ClassificationKind.PRODUCTIVE,
          colorHex = "#BDA8E8",
          iconKey = "code",
          timerMode = TimerMode.COUNTDOWN,
          targetDurationSeconds = 1800,
          actualActiveSeconds = 1800,
          startTimestampMillis = 1000L,
          status = SessionStatus.COMPLETED,
        ),
        TimerSessionEntity(
          id = 2,
          dateEpochDay = epoch,
          activityNameSnapshot = "Gaming",
          categoryNameSnapshot = "Gaming",
          classificationName = "Leisure",
          classificationKind = ClassificationKind.LEISURE,
          colorHex = "#F0BFD2",
          iconKey = "gaming",
          timerMode = TimerMode.STOPWATCH,
          targetDurationSeconds = 0,
          actualActiveSeconds = 900,
          startTimestampMillis = 2000L,
          status = SessionStatus.COMPLETED,
        ),
        TimerSessionEntity(
          id = 3,
          dateEpochDay = epoch,
          activityNameSnapshot = "Jog",
          categoryNameSnapshot = "Fitness",
          classificationName = "Exercise",
          classificationKind = ClassificationKind.EXERCISE,
          colorHex = "#F2B99E",
          iconKey = "fitness",
          timerMode = TimerMode.COUNTDOWN,
          targetDurationSeconds = 1200,
          actualActiveSeconds = 1200,
          startTimestampMillis = 3000L,
          status = SessionStatus.COMPLETED,
        ),
      )

    val plans =
      listOf(
        DailyPlanEntity(
          id = 1,
          dateEpochDay = epoch,
          title = "Coding",
          categoryName = "Learning",
          classificationName = "Productive",
          classificationKind = ClassificationKind.PRODUCTIVE,
          targetDurationMinutes = 30,
          colorHex = "#BDA8E8",
          iconKey = "code",
          isCompleted = true,
        )
      )

    val daily = AnalyticsCalculator.computeDaily(today, sessions, plans)
    assertEquals(3900L, daily.totalSeconds)
    assertEquals(1800L, daily.productiveSeconds)
    assertEquals(900L, daily.leisureSeconds)
    assertEquals(1200L, daily.exerciseSeconds)
    assertEquals(1, daily.completedTasksCount)
    assertEquals(3, daily.categoryBreakdown.size)

    val weekly = AnalyticsCalculator.computeWeekly(today, sessions, plans)
    assertEquals(3900L, weekly.totalSeconds)
    assertEquals(1800L, weekly.plannedTotalSeconds)

    val monthly = AnalyticsCalculator.computeMonthly(2026, 12, sessions)
    assertEquals(3900L, monthly.totalSeconds)
    assertEquals(1, monthly.activeDaysCount)
  }
}
