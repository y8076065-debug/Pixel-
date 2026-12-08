package com.example.ui.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.DailyJournalEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.LittleDaysRepository
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.DailyAnalyticsSummary
import com.example.domain.analytics.MonthlyAnalyticsSummary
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
}

data class InsightsUiState(
  val period: InsightsPeriod = InsightsPeriod.DAILY,
  val anchorDate: LocalDate = LocalDate.now(),
  val dailySummary: DailyAnalyticsSummary =
    DailyAnalyticsSummary(LocalDate.now(), 0, 0, 0, 0, 0, 0, 0, 0, emptyList()),
  val weeklySummary: WeeklyAnalyticsSummary =
    WeeklyAnalyticsSummary(LocalDate.now(), LocalDate.now(), 0, 0, 0, 0, 0, emptyList(), emptyList()),
  val monthlySummary: MonthlyAnalyticsSummary =
    MonthlyAnalyticsSummary(LocalDate.now().year, LocalDate.now().monthValue, 0, 0, 0, 30, 0, 0, emptyList(), emptyList()),
  val recentJournals: List<DailyJournalEntity> = emptyList(),
)

@HiltViewModel
class InsightsViewModel
@Inject
constructor(
  repository: LittleDaysRepository,
  preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  private val periodFlow = MutableStateFlow(InsightsPeriod.DAILY)
  private val anchorDateFlow = MutableStateFlow(LocalDate.now())

  val uiState: StateFlow<InsightsUiState> =
    combine(
      periodFlow,
      anchorDateFlow,
      repository.observeAllCompletedSessions(),
      repository.observePlansInRange(LocalDate.now().minusMonths(2), LocalDate.now().plusMonths(1)),
      repository.observeAllJournals(),
      preferencesRepository.preferences,
    ) { values ->
      val period = values[0] as InsightsPeriod
      val anchor = values[1] as LocalDate
      @Suppress("UNCHECKED_CAST")
      val sessions = values[2] as List<com.example.data.local.entity.TimerSessionEntity>
      @Suppress("UNCHECKED_CAST")
      val plans = values[3] as List<com.example.data.local.entity.DailyPlanEntity>
      @Suppress("UNCHECKED_CAST")
      val journals = values[4] as List<DailyJournalEntity>
      val prefs = values[5] as com.example.domain.model.UserPreferences

      val firstDow =
        if (prefs.weekStartDay == WeekStartDay.SUNDAY) DayOfWeek.SUNDAY else DayOfWeek.MONDAY
      val weekStart = anchor.with(TemporalAdjusters.previousOrSame(firstDow))

      val daily = AnalyticsCalculator.computeDaily(anchor, sessions, plans)
      val weekly = AnalyticsCalculator.computeWeekly(weekStart, sessions, plans)
      val monthly = AnalyticsCalculator.computeMonthly(anchor.year, anchor.monthValue, sessions)

      InsightsUiState(
        period = period,
        anchorDate = anchor,
        dailySummary = daily,
        weeklySummary = weekly,
        monthlySummary = monthly,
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

  fun stepBackward() {
    anchorDateFlow.value =
      when (periodFlow.value) {
        InsightsPeriod.DAILY -> anchorDateFlow.value.minusDays(1)
        InsightsPeriod.WEEKLY -> anchorDateFlow.value.minusWeeks(1)
        InsightsPeriod.MONTHLY -> YearMonth.from(anchorDateFlow.value).minusMonths(1).atDay(1)
      }
  }

  fun stepForward() {
    anchorDateFlow.value =
      when (periodFlow.value) {
        InsightsPeriod.DAILY -> anchorDateFlow.value.plusDays(1)
        InsightsPeriod.WEEKLY -> anchorDateFlow.value.plusWeeks(1)
        InsightsPeriod.MONTHLY -> YearMonth.from(anchorDateFlow.value).plusMonths(1).atDay(1)
      }
  }
}
