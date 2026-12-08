package com.example.domain.analytics

import com.example.data.local.entity.BreakRecordEntity
import com.example.data.local.entity.DailyPlanEntity
import com.example.data.local.entity.HabitCheckInEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.TimelineEntryEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.domain.model.BreakStatus
import com.example.domain.model.ClassificationKind
import com.example.domain.model.HabitCheckInStatus
import com.example.domain.model.SessionStatus
import com.example.domain.model.TimelineSourceType
import com.example.domain.model.TimelineStatus
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class CategoryBreakdownItem(
  val categoryName: String,
  val colorHex: String,
  val totalSeconds: Long,
  val percentage: Float,
)

data class DayBarPoint(
  val date: LocalDate,
  val label: String,
  val totalSeconds: Long,
  val productiveSeconds: Long,
  val leisureSeconds: Long,
  val plannedSeconds: Long,
)

data class DailyAnalyticsSummary(
  val date: LocalDate,
  val totalSeconds: Long,
  val productiveSeconds: Long,
  val leisureSeconds: Long,
  val exerciseSeconds: Long,
  val personalCareSeconds: Long,
  val otherSeconds: Long,
  val completedTasksCount: Int,
  val totalTasksCount: Int,
  val categoryBreakdown: List<CategoryBreakdownItem>,
)

data class WeeklyAnalyticsSummary(
  val startDate: LocalDate,
  val endDate: LocalDate,
  val totalSeconds: Long,
  val averageDailySeconds: Long,
  val productiveSeconds: Long,
  val leisureSeconds: Long,
  val plannedTotalSeconds: Long,
  val dailyPoints: List<DayBarPoint>,
  val topCategories: List<CategoryBreakdownItem>,
)

data class MonthlyAnalyticsSummary(
  val year: Int,
  val month: Int,
  val totalSeconds: Long,
  val previousMonthSeconds: Long,
  val activeDaysCount: Int,
  val daysInMonth: Int,
  val productiveSeconds: Long,
  val leisureSeconds: Long,
  val weeklyTrendPoints: List<DayBarPoint>,
  val categoryBreakdown: List<CategoryBreakdownItem>,
)

data class RangeRecordItem(
  val id: String,
  val title: String,
  val categoryName: String,
  val colorHex: String,
  val dateEpochDay: Long,
  val durationSeconds: Long,
  val sourceLabel: String,
)

data class HabitRangeSummary(
  val totalHabitsActive: Int,
  val completedCheckIns: Int,
  val skippedCheckIns: Int,
)

data class RangeAnalyticsSummary(
  val startDate: LocalDate,
  val endDate: LocalDate,
  val totalFocusSeconds: Long,
  val totalBreakSeconds: Long,
  val untrackedWindowSeconds: Long,
  val productiveSeconds: Long,
  val leisureSeconds: Long,
  val exerciseSeconds: Long,
  val personalCareSeconds: Long,
  val otherSeconds: Long,
  val previousPeriodFocusSeconds: Long,
  val hasSufficientPriorData: Boolean,
  val deltaVsPreviousSeconds: Long,
  val categoryBreakdown: List<CategoryBreakdownItem>,
  val dailyPoints: List<DayBarPoint>,
  val habitSummary: HabitRangeSummary,
  val records: List<RangeRecordItem>,
)

object AnalyticsCalculator {

  fun computeDaily(
    date: LocalDate,
    sessions: List<TimerSessionEntity>,
    plans: List<DailyPlanEntity>,
  ): DailyAnalyticsSummary {
    val epoch = date.toEpochDay()
    val daySessions = sessions.filter { it.dateEpochDay == epoch && it.status == SessionStatus.COMPLETED }
    val dayPlans = plans.filter { it.dateEpochDay == epoch && !it.isDismissedFromDate }

    val total = daySessions.sumOf { it.actualActiveSeconds }
    val productive =
      daySessions.filter { it.classificationKind == ClassificationKind.PRODUCTIVE }.sumOf { it.actualActiveSeconds }
    val leisure =
      daySessions.filter { it.classificationKind == ClassificationKind.LEISURE }.sumOf { it.actualActiveSeconds }
    val exercise =
      daySessions.filter { it.classificationKind == ClassificationKind.EXERCISE }.sumOf { it.actualActiveSeconds }
    val personal =
      daySessions.filter { it.classificationKind == ClassificationKind.PERSONAL_CARE }.sumOf { it.actualActiveSeconds }
    val other =
      daySessions.filter { it.classificationKind == ClassificationKind.OTHER }.sumOf { it.actualActiveSeconds }

    return DailyAnalyticsSummary(
      date = date,
      totalSeconds = total,
      productiveSeconds = productive,
      leisureSeconds = leisure,
      exerciseSeconds = exercise,
      personalCareSeconds = personal,
      otherSeconds = other,
      completedTasksCount = dayPlans.count { it.isCompleted },
      totalTasksCount = dayPlans.size,
      categoryBreakdown = computeCategoryBreakdown(daySessions),
    )
  }

  fun computeWeekly(
    startDate: LocalDate,
    sessions: List<TimerSessionEntity>,
    plans: List<DailyPlanEntity>,
  ): WeeklyAnalyticsSummary {
    val endDate = startDate.plusDays(6)
    val startEpoch = startDate.toEpochDay()
    val endEpoch = endDate.toEpochDay()

    val weekSessions =
      sessions.filter {
        it.dateEpochDay in startEpoch..endEpoch && it.status == SessionStatus.COMPLETED
      }
    val weekPlans = plans.filter { it.dateEpochDay in startEpoch..endEpoch && !it.isDismissedFromDate }

    val points =
      (0L..6L).map { offset ->
        val day = startDate.plusDays(offset)
        val dayEpoch = day.toEpochDay()
        val ds = weekSessions.filter { it.dateEpochDay == dayEpoch }
        val dp = weekPlans.filter { it.dateEpochDay == dayEpoch }
        DayBarPoint(
          date = day,
          label = day.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() },
          totalSeconds = ds.sumOf { it.actualActiveSeconds },
          productiveSeconds =
            ds.filter { it.classificationKind == ClassificationKind.PRODUCTIVE }.sumOf { it.actualActiveSeconds },
          leisureSeconds =
            ds.filter { it.classificationKind == ClassificationKind.LEISURE }.sumOf { it.actualActiveSeconds },
          plannedSeconds = dp.sumOf { it.targetDurationMinutes.toLong() * 60L },
        )
      }

    val total = weekSessions.sumOf { it.actualActiveSeconds }
    val productive =
      weekSessions.filter { it.classificationKind == ClassificationKind.PRODUCTIVE }.sumOf { it.actualActiveSeconds }
    val leisure =
      weekSessions.filter { it.classificationKind == ClassificationKind.LEISURE }.sumOf { it.actualActiveSeconds }
    val plannedTotal = weekPlans.sumOf { it.targetDurationMinutes.toLong() * 60L }

    return WeeklyAnalyticsSummary(
      startDate = startDate,
      endDate = endDate,
      totalSeconds = total,
      averageDailySeconds = total / 7L,
      productiveSeconds = productive,
      leisureSeconds = leisure,
      plannedTotalSeconds = plannedTotal,
      dailyPoints = points,
      topCategories = computeCategoryBreakdown(weekSessions),
    )
  }

  fun computeMonthly(
    year: Int,
    month: Int,
    allCompletedSessions: List<TimerSessionEntity>,
  ): MonthlyAnalyticsSummary {
    val firstDay = LocalDate.of(year, month, 1)
    val daysInMonth = firstDay.lengthOfMonth()
    val lastDay = firstDay.withDayOfMonth(daysInMonth)

    val prevFirst = firstDay.minusMonths(1)
    val prevLast = prevFirst.withDayOfMonth(prevFirst.lengthOfMonth())

    val monthSessions =
      allCompletedSessions.filter {
        it.dateEpochDay in firstDay.toEpochDay()..lastDay.toEpochDay() &&
          it.status == SessionStatus.COMPLETED
      }
    val prevMonthSessions =
      allCompletedSessions.filter {
        it.dateEpochDay in prevFirst.toEpochDay()..prevLast.toEpochDay() &&
          it.status == SessionStatus.COMPLETED
      }

    val activeDays = monthSessions.filter { it.actualActiveSeconds > 0 }.map { it.dateEpochDay }.distinct().size
    val total = monthSessions.sumOf { it.actualActiveSeconds }
    val prevTotal = prevMonthSessions.sumOf { it.actualActiveSeconds }
    val productive =
      monthSessions.filter { it.classificationKind == ClassificationKind.PRODUCTIVE }.sumOf { it.actualActiveSeconds }
    val leisure =
      monthSessions.filter { it.classificationKind == ClassificationKind.LEISURE }.sumOf { it.actualActiveSeconds }

    val weeklyTrend = mutableListOf<DayBarPoint>()
    var cursor = firstDay
    var weekIndex = 1
    while (!cursor.isAfter(lastDay)) {
      val bucketEnd = minOf(cursor.plusDays(6), lastDay)
      val bucketSessions =
        monthSessions.filter { it.dateEpochDay in cursor.toEpochDay()..bucketEnd.toEpochDay() }
      weeklyTrend.add(
        DayBarPoint(
          date = cursor,
          label = "W$weekIndex",
          totalSeconds = bucketSessions.sumOf { it.actualActiveSeconds },
          productiveSeconds =
            bucketSessions
              .filter { it.classificationKind == ClassificationKind.PRODUCTIVE }
              .sumOf { it.actualActiveSeconds },
          leisureSeconds =
            bucketSessions
              .filter { it.classificationKind == ClassificationKind.LEISURE }
              .sumOf { it.actualActiveSeconds },
          plannedSeconds = 0L,
        )
      )
      cursor = bucketEnd.plusDays(1)
      weekIndex++
    }

    return MonthlyAnalyticsSummary(
      year = year,
      month = month,
      totalSeconds = total,
      previousMonthSeconds = prevTotal,
      activeDaysCount = activeDays,
      daysInMonth = daysInMonth,
      productiveSeconds = productive,
      leisureSeconds = leisure,
      weeklyTrendPoints = weeklyTrend,
      categoryBreakdown = computeCategoryBreakdown(monthSessions),
    )
  }

  fun computeCategoryBreakdown(sessions: List<TimerSessionEntity>): List<CategoryBreakdownItem> {
    val total = sessions.sumOf { it.actualActiveSeconds }.coerceAtLeast(1L)
    return sessions
      .groupBy { it.categoryNameSnapshot }
      .map { (name, items) ->
        val sum = items.sumOf { it.actualActiveSeconds }
        CategoryBreakdownItem(
          categoryName = name,
          colorHex = items.firstOrNull()?.colorHex ?: "#BDA8E8",
          totalSeconds = sum,
          percentage = sum.toFloat() / total.toFloat(),
        )
      }
      .filter { it.totalSeconds > 0L }
      .sortedByDescending { it.totalSeconds }
  }

  /**
   * Computes Life OS cross-module analytics without double-counting:
   * - Includes COMPLETED TimerSessionEntity rows
   * - Includes standalone MANUAL COMPLETED !isAllDay TimelineEntryEntity rows only (never FOCUS/TASK-linked entries)
   * - Separates break time from focus totals
   */
  fun computeRangeAnalytics(
    startDate: LocalDate,
    endDate: LocalDate,
    sessions: List<TimerSessionEntity>,
    timelineEntries: List<TimelineEntryEntity>,
    breakRecords: List<BreakRecordEntity>,
    habits: List<HabitEntity>,
    habitCheckIns: List<HabitCheckInEntity>,
    includedCategories: Set<String>? = null,
    excludedCategories: Set<String> = emptySet(),
  ): RangeAnalyticsSummary {
    val safeStart = minOf(startDate, endDate)
    val safeEnd = maxOf(startDate, endDate)
    val startEpoch = safeStart.toEpochDay()
    val endEpoch = safeEnd.toEpochDay()
    val spanDays = (ChronoUnit.DAYS.between(safeStart, safeEnd) + 1L).coerceAtLeast(1L)

    val prevEndEpoch = startEpoch - 1L
    val prevStartEpoch = prevEndEpoch - (spanDays - 1L)

    fun categoryAllowed(cat: String): Boolean {
      if (cat in excludedCategories) return false
      return includedCategories == null || includedCategories.isEmpty() || cat in includedCategories
    }

    val rangeSessions =
      sessions.filter {
        it.status == SessionStatus.COMPLETED &&
          it.dateEpochDay in startEpoch..endEpoch &&
          categoryAllowed(it.categoryNameSnapshot)
      }
    val standaloneTimeline =
      timelineEntries.filter {
        it.sourceType == TimelineSourceType.MANUAL &&
          it.status == TimelineStatus.COMPLETED &&
          !it.isAllDay &&
          it.dateEpochDay in startEpoch..endEpoch &&
          categoryAllowed(it.categoryNameSnapshot)
      }

    val prevSessions =
      sessions.filter {
        it.status == SessionStatus.COMPLETED &&
          it.dateEpochDay in prevStartEpoch..prevEndEpoch &&
          categoryAllowed(it.categoryNameSnapshot)
      }
    val prevTimeline =
      timelineEntries.filter {
        it.sourceType == TimelineSourceType.MANUAL &&
          it.status == TimelineStatus.COMPLETED &&
          !it.isAllDay &&
          it.dateEpochDay in prevStartEpoch..prevEndEpoch &&
          categoryAllowed(it.categoryNameSnapshot)
      }

    data class Slice(
      val id: String,
      val title: String,
      val category: String,
      val kind: ClassificationKind,
      val colorHex: String,
      val epochDay: Long,
      val seconds: Long,
      val sourceLabel: String,
    )

    val currentSlices =
      rangeSessions.map {
        Slice(
          id = "sess_${it.id}",
          title = it.activityNameSnapshot,
          category = it.categoryNameSnapshot,
          kind = it.classificationKind,
          colorHex = it.colorHex,
          epochDay = it.dateEpochDay,
          seconds = it.actualActiveSeconds,
          sourceLabel = "Focus Session",
        )
      } +
        standaloneTimeline.map {
          Slice(
            id = "tl_${it.id}",
            title = it.title,
            category = it.categoryNameSnapshot,
            kind = it.classificationKind,
            colorHex = it.colorHex,
            epochDay = it.dateEpochDay,
            seconds = it.durationMinutes.toLong() * 60L,
            sourceLabel = "Timeline Block",
          )
        }

    val prevFocusSeconds =
      prevSessions.sumOf { it.actualActiveSeconds } +
        prevTimeline.sumOf { it.durationMinutes.toLong() * 60L }

    val focusTotal = currentSlices.sumOf { it.seconds }
    val sessionBreaks = rangeSessions.sumOf { it.breakSecondsTotal }
    val recordedBreaks =
      breakRecords
        .filter { it.dateEpochDay in startEpoch..endEpoch && it.timerSessionId == null && it.status == BreakStatus.COMPLETED }
        .sumOf { it.actualSeconds }
    val totalBreakSeconds = sessionBreaks + recordedBreaks

    val totalWindowSeconds = spanDays * 86_400L
    val untracked = (totalWindowSeconds - focusTotal - totalBreakSeconds).coerceAtLeast(0L)

    val catSum = currentSlices.sumOf { it.seconds }.coerceAtLeast(1L)
    val categories =
      currentSlices
        .groupBy { it.category }
        .map { (name, items) ->
          val s = items.sumOf { it.seconds }
          CategoryBreakdownItem(
            categoryName = name,
            colorHex = items.firstOrNull()?.colorHex ?: "#BDA8E8",
            totalSeconds = s,
            percentage = s.toFloat() / catSum.toFloat(),
          )
        }
        .filter { it.totalSeconds > 0L }
        .sortedByDescending { it.totalSeconds }

    val dailyPoints = mutableListOf<DayBarPoint>()
    val step = if (spanDays > 14L) (spanDays / 7L).coerceAtLeast(2L) else 1L
    var curDay = safeStart
    while (!curDay.isAfter(safeEnd)) {
      val bucketEnd = minOf(curDay.plusDays(step - 1L), safeEnd)
      val slices = currentSlices.filter { it.epochDay in curDay.toEpochDay()..bucketEnd.toEpochDay() }
      dailyPoints.add(
        DayBarPoint(
          date = curDay,
          label = if (step == 1L) curDay.dayOfWeek.name.take(3) else "${curDay.monthValue}/${curDay.dayOfMonth}",
          totalSeconds = slices.sumOf { it.seconds },
          productiveSeconds = slices.filter { it.kind == ClassificationKind.PRODUCTIVE }.sumOf { it.seconds },
          leisureSeconds = slices.filter { it.kind == ClassificationKind.LEISURE }.sumOf { it.seconds },
          plannedSeconds = 0L,
        )
      )
      curDay = bucketEnd.plusDays(1)
    }

    val rangeChecks = habitCheckIns.filter { it.dateEpochDay in startEpoch..endEpoch }
    val habitSummary =
      HabitRangeSummary(
        totalHabitsActive = habits.count { !it.isArchived },
        completedCheckIns = rangeChecks.count { it.status == HabitCheckInStatus.COMPLETED },
        skippedCheckIns = rangeChecks.count { it.status == HabitCheckInStatus.SKIPPED },
      )

    return RangeAnalyticsSummary(
      startDate = safeStart,
      endDate = safeEnd,
      totalFocusSeconds = focusTotal,
      totalBreakSeconds = totalBreakSeconds,
      untrackedWindowSeconds = untracked,
      productiveSeconds = currentSlices.filter { it.kind == ClassificationKind.PRODUCTIVE }.sumOf { it.seconds },
      leisureSeconds = currentSlices.filter { it.kind == ClassificationKind.LEISURE }.sumOf { it.seconds },
      exerciseSeconds = currentSlices.filter { it.kind == ClassificationKind.EXERCISE }.sumOf { it.seconds },
      personalCareSeconds = currentSlices.filter { it.kind == ClassificationKind.PERSONAL_CARE }.sumOf { it.seconds },
      otherSeconds = currentSlices.filter { it.kind == ClassificationKind.OTHER }.sumOf { it.seconds },
      previousPeriodFocusSeconds = prevFocusSeconds,
      hasSufficientPriorData = prevFocusSeconds > 0L,
      deltaVsPreviousSeconds = focusTotal - prevFocusSeconds,
      categoryBreakdown = categories,
      dailyPoints = dailyPoints,
      habitSummary = habitSummary,
      records =
        currentSlices
          .sortedByDescending { it.epochDay }
          .map {
            RangeRecordItem(
              id = it.id,
              title = it.title,
              categoryName = it.category,
              colorHex = it.colorHex,
              dateEpochDay = it.epochDay,
              durationSeconds = it.seconds,
              sourceLabel = it.sourceLabel,
            )
          },
    )
  }
}
