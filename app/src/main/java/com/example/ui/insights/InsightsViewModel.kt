package com.example.ui.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BreakRecordDao
import com.example.data.local.HabitCheckInDao
import com.example.data.local.HabitDao
import com.example.data.local.TimelineEntryDao
import com.example.data.local.entity.DailyJournalEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.LittleDaysRepository
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.DailyAnalyticsSummary
import com.example.domain.analytics.MonthlyAnalyticsSummary
import com.example.domain.analytics.RangeAnalyticsSummary
import com.example.domain.analytics.WeeklyAnalyticsSummary
import com.example.domain.model.WeekStartDay
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class InsightsPeriod(val label: String) {
  DAILY("Daily"),
  WEEKLY("Weekly"),
  MONTHLY("Monthly"),
  CUSTOM("Range"),
}

data class InsightsUiState(
  val period: InsightsPeriod = InsightsPeriod.DAILY,
  val anchorDate: LocalDate = LocalDate.now(),
  val customStartDate: LocalDate = LocalDate.now().minusDays(6),
  val customEndDate: LocalDate = LocalDate.now(),
  val availableCategories: List<String> = emptyList(),
  val excludedCategories: Set<String> = emptySet(),
  val dailySummary: DailyAnalyticsSummary =
    DailyAnalyticsSummary(LocalDate.now(), 0, 0, 0, 0, 0, 0, 0, 0, emptyList()),
  val weeklySummary: WeeklyAnalyticsSummary =
    WeeklyAnalyticsSummary(LocalDate.now(), LocalDate.now(), 0, 0, 0, 0, 0, emptyList(), emptyList()),
  val monthlySummary: MonthlyAnalyticsSummary =
    MonthlyAnalyticsSummary(LocalDate.now().year, LocalDate.now().monthValue, 0, 0, 0, 30, 0, 0, emptyList(), emptyList()),
  val rangeAnalytics: RangeAnalyticsSummary? = null,
  val recentJournals: List<DailyJournalEntity> = emptyList(),
)

@HiltViewModel
class InsightsViewModel
@Inject
constructor(
  repository: LittleDaysRepository,
  timelineEntryDao: TimelineEntryDao,
  breakRecordDao: BreakRecordDao,
  habitDao: HabitDao,
  habitCheckInDao: HabitCheckInDao,
  preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  private val periodFlow = MutableStateFlow(InsightsPeriod.DAILY)
  private val anchorDateFlow = MutableStateFlow(LocalDate.now())
  private val customStartFlow = MutableStateFlow(LocalDate.now().minusDays(6))
  private val customEndFlow = MutableStateFlow(LocalDate.now())
  private val excludedCatsFlow = MutableStateFlow<Set<String>>(emptySet())

  private val filterControlsFlow =
    combine(
      periodFlow,
      anchorDateFlow,
      customStartFlow,
      customEndFlow,
      excludedCatsFlow,
    ) { p, a, cs, ce, exc -> FilterParams(p, a, cs, ce, exc) }

  private val lifeOsStreamsFlow =
    combine(
      timelineEntryDao.observeAll(),
      breakRecordDao.observeAll(),
      habitDao.observeAll(),
      habitCheckInDao.observeAll(),
      repository.observeCategories(),
    ) { timelines, breaks, habits, checkIns, cats ->
      LifeOsDataBundle(timelines, breaks, habits, checkIns, cats.map { it.name })
    }

  val uiState: StateFlow<InsightsUiState> =
    combine(
      filterControlsFlow,
      repository.observeAllCompletedSessions(),
      repository.observePlansInRange(LocalDate.now().minusMonths(2), LocalDate.now().plusMonths(1)),
      repository.observeAllJournals(),
      preferencesRepository.preferences,
      lifeOsStreamsFlow,
    ) { values ->
      val f = values[0] as FilterParams
      @Suppress("UNCHECKED_CAST")
      val sessions = values[1] as List<com.example.data.local.entity.TimerSessionEntity>
      @Suppress("UNCHECKED_CAST")
      val plans = values[2] as List<com.example.data.local.entity.DailyPlanEntity>
      @Suppress("UNCHECKED_CAST")
      val journals = values[3] as List<DailyJournalEntity>
      val prefs = values[4] as com.example.domain.model.UserPreferences
      val bundle = values[5] as LifeOsDataBundle

      val filteredSessions =
        if (f.excludedCategories.isEmpty()) sessions
        else sessions.filterNot { it.categoryNameSnapshot in f.excludedCategories }

      val firstDow =
        if (prefs.weekStartDay == WeekStartDay.SUNDAY) DayOfWeek.SUNDAY else DayOfWeek.MONDAY
      val weekStart = f.anchorDate.with(TemporalAdjusters.previousOrSame(firstDow))

      val daily = AnalyticsCalculator.computeDaily(f.anchorDate, filteredSessions, plans)
      val weekly = AnalyticsCalculator.computeWeekly(weekStart, filteredSessions, plans)
      val monthly = AnalyticsCalculator.computeMonthly(f.anchorDate.year, f.anchorDate.monthValue, filteredSessions)

      val (rStart, rEnd) =
        when (f.period) {
          InsightsPeriod.DAILY -> f.anchorDate to f.anchorDate
          InsightsPeriod.WEEKLY -> weekStart to weekStart.plusDays(6)
          InsightsPeriod.MONTHLY -> {
            val ym = YearMonth.from(f.anchorDate)
            ym.atDay(1) to ym.atEndOfMonth()
          }
          InsightsPeriod.CUSTOM -> f.customStartDate to f.customEndDate
        }

      val rangeSummary =
        AnalyticsCalculator.computeRangeAnalytics(
          startDate = rStart,
          endDate = rEnd,
          sessions = sessions,
          timelineEntries = bundle.timelines,
          breakRecords = bundle.breaks,
          habits = bundle.habits,
          habitCheckIns = bundle.checkIns,
          excludedCategories = f.excludedCategories,
        )

      InsightsUiState(
        period = f.period,
        anchorDate = f.anchorDate,
        customStartDate = f.customStartDate,
        customEndDate = f.customEndDate,
        availableCategories = (bundle.categoryNames + sessions.map { it.categoryNameSnapshot }).distinct().sorted(),
        excludedCategories = f.excludedCategories,
        dailySummary = daily,
        weeklySummary = weekly,
        monthlySummary = monthly,
        rangeAnalytics = rangeSummary,
        recentJournals =
          journals
            .filter {
              it.accomplishedText.isNotBlank() || it.learnedText.isNotBlank() || it.mood != null
            }
            .take(3),
      )
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = InsightsUiState(),
      )

  fun selectPeriod(period: InsightsPeriod) {
    periodFlow.value = period
  }

  fun setCustomRange(start: LocalDate, end: LocalDate) {
    customStartFlow.value = minOf(start, end)
    customEndFlow.value = maxOf(start, end)
  }

  fun toggleCategoryFilter(categoryName: String) {
    val cur = excludedCatsFlow.value
    excludedCatsFlow.value = if (categoryName in cur) cur - categoryName else cur + categoryName
  }

  fun clearCategoryFilters() {
    excludedCatsFlow.value = emptySet()
  }

  fun stepBackward() {
    anchorDateFlow.value =
      when (periodFlow.value) {
        InsightsPeriod.DAILY -> anchorDateFlow.value.minusDays(1)
        InsightsPeriod.WEEKLY -> anchorDateFlow.value.minusWeeks(1)
        InsightsPeriod.MONTHLY -> YearMonth.from(anchorDateFlow.value).minusMonths(1).atDay(1)
        InsightsPeriod.CUSTOM -> {
          val span = (java.time.temporal.ChronoUnit.DAYS.between(customStartFlow.value, customEndFlow.value) + 1L).coerceAtLeast(1L)
          customStartFlow.value = customStartFlow.value.minusDays(span)
          customEndFlow.value = customEndFlow.value.minusDays(span)
          anchorDateFlow.value
        }
      }
  }

  fun stepForward() {
    anchorDateFlow.value =
      when (periodFlow.value) {
        InsightsPeriod.DAILY -> anchorDateFlow.value.plusDays(1)
        InsightsPeriod.WEEKLY -> anchorDateFlow.value.plusWeeks(1)
        InsightsPeriod.MONTHLY -> YearMonth.from(anchorDateFlow.value).plusMonths(1).atDay(1)
        InsightsPeriod.CUSTOM -> {
          val span = (java.time.temporal.ChronoUnit.DAYS.between(customStartFlow.value, customEndFlow.value) + 1L).coerceAtLeast(1L)
          customStartFlow.value = customStartFlow.value.plusDays(span)
          customEndFlow.value = customEndFlow.value.plusDays(span)
          anchorDateFlow.value
        }
      }
  }

  private data class FilterParams(
    val period: InsightsPeriod,
    val anchorDate: LocalDate,
    val customStartDate: LocalDate,
    val customEndDate: LocalDate,
    val excludedCategories: Set<String>,
  )

  private data class LifeOsDataBundle(
    val timelines: List<com.example.data.local.entity.TimelineEntryEntity>,
    val breaks: List<com.example.data.local.entity.BreakRecordEntity>,
    val habits: List<com.example.data.local.entity.HabitEntity>,
    val checkIns: List<com.example.data.local.entity.HabitCheckInEntity>,
    val categoryNames: List<String>,
  )
}
