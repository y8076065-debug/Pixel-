package com.example.domain.analytics

import com.example.data.local.entity.DailyPlanEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.domain.model.ClassificationKind
import com.example.domain.model.SessionStatus
import java.time.LocalDate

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

    // 4-5 weekly buckets across the month for trend visualization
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
}
