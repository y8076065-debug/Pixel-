package com.example.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.DailyJournalEntity
import com.example.data.local.entity.DailyPlanEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.LittleDaysRepository
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.CategoryBreakdownItem
import com.example.domain.model.MoodType
import com.example.domain.model.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CalendarDayMarker(
  val epochDay: Long,
  val indicatorColors: List<String>,
  val hasJournal: Boolean,
)

data class CalendarUiState(
  val currentMonth: YearMonth = YearMonth.now(),
  val selectedDate: LocalDate = LocalDate.now(),
  val dayMarkers: Map<Long, CalendarDayMarker> = emptyMap(),
  val selectedDatePlans: List<DailyPlanEntity> = emptyList(),
  val selectedDateSessions: List<TimerSessionEntity> = emptyList(),
  val selectedDateTotalSeconds: Long = 0L,
  val selectedDateCategoryBreakdown: List<CategoryBreakdownItem> = emptyList(),
  val selectedDateJournal: DailyJournalEntity? = null,
  val categories: List<CategoryEntity> = emptyList(),
  val preferences: UserPreferences = UserPreferences(),
)

sealed class CalendarEvent {
  data class Message(val text: String) : CalendarEvent()
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CalendarViewModel
@Inject
constructor(
  private val repository: LittleDaysRepository,
  preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  private val currentMonthFlow = MutableStateFlow(YearMonth.now())
  private val selectedDateFlow = MutableStateFlow(LocalDate.now())

  private val _events = MutableSharedFlow<CalendarEvent>()
  val events = _events.asSharedFlow()

  init {
    viewModelScope.launch { repository.syncDateChecklist(LocalDate.now()) }
  }

  private val monthDataFlow =
    currentMonthFlow.flatMapLatest { ym ->
      val start = ym.atDay(1)
      val end = ym.atEndOfMonth()
      combine(
        repository.observeCompletedSessionsInRange(start, end),
        repository.observePlansInRange(start, end),
        repository.observeAllJournals(),
      ) { sessions, plans, journals ->
        val markers = mutableMapOf<Long, CalendarDayMarker>()
        val journalEpochs =
          journals
            .filter {
              it.accomplishedText.isNotBlank() ||
                it.learnedText.isNotBlank() ||
                it.feelingText.isNotBlank() ||
                it.tomorrowNotesText.isNotBlank() ||
                it.mood != null
            }
            .map { it.dateEpochDay }
            .toSet()

        val allEpochs =
          (sessions.map { it.dateEpochDay } +
              plans.filter { it.isCompleted }.map { it.dateEpochDay } +
              journalEpochs)
            .distinct()

        for (epoch in allEpochs) {
          val sColors = sessions.filter { it.dateEpochDay == epoch }.map { it.colorHex }
          val pColors =
            plans.filter { it.dateEpochDay == epoch && it.isCompleted }.map { it.colorHex }
          markers[epoch] =
            CalendarDayMarker(
              epochDay = epoch,
              indicatorColors = (sColors + pColors).distinct().take(3),
              hasJournal = epoch in journalEpochs,
            )
        }
        markers
      }
    }

  private val selectedDayFlow =
    selectedDateFlow.flatMapLatest { date ->
      combine(
        repository.observeDailyPlans(date),
        repository.observeCompletedSessionsForDate(date),
        repository.observeJournalForDate(date),
      ) { plans, sessions, journal ->
        Triple(plans, sessions, journal)
      }
    }

  val uiState: StateFlow<CalendarUiState> =
    combine(
      currentMonthFlow,
      selectedDateFlow,
      monthDataFlow,
      selectedDayFlow,
      repository.observeCategories(),
      preferencesRepository.preferences,
    ) { values ->
      @Suppress("UNCHECKED_CAST")
      val month = values[0] as YearMonth
      val selected = values[1] as LocalDate
      @Suppress("UNCHECKED_CAST")
      val markers = values[2] as Map<Long, CalendarDayMarker>
      @Suppress("UNCHECKED_CAST")
      val dayTriple = values[3] as Triple<List<DailyPlanEntity>, List<TimerSessionEntity>, DailyJournalEntity?>
      @Suppress("UNCHECKED_CAST")
      val categories = values[4] as List<CategoryEntity>
      val prefs = values[5] as UserPreferences

      val (plans, sessions, journal) = dayTriple
      CalendarUiState(
        currentMonth = month,
        selectedDate = selected,
        dayMarkers = markers,
        selectedDatePlans = plans,
        selectedDateSessions = sessions,
        selectedDateTotalSeconds = sessions.sumOf { it.actualActiveSeconds },
        selectedDateCategoryBreakdown = AnalyticsCalculator.computeCategoryBreakdown(sessions),
        selectedDateJournal = journal,
        categories = categories,
        preferences = prefs,
      )
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalendarUiState(),
      )

  fun previousMonth() {
    currentMonthFlow.value = currentMonthFlow.value.minusMonths(1)
  }

  fun nextMonth() {
    currentMonthFlow.value = currentMonthFlow.value.plusMonths(1)
  }

  fun jumpToToday() {
    val today = LocalDate.now()
    currentMonthFlow.value = YearMonth.from(today)
    selectDate(today)
  }

  fun selectDate(date: LocalDate) {
    selectedDateFlow.value = date
    viewModelScope.launch { repository.syncDateChecklist(date) }
  }

  fun togglePlanCompleted(plan: DailyPlanEntity) {
    viewModelScope.launch { repository.toggleDailyPlanCompleted(plan) }
  }

  fun updateHistoricalSession(
    session: TimerSessionEntity,
    newName: String,
    newDurationMinutes: Int,
    newCategory: CategoryEntity?,
    newNotes: String,
  ) {
    viewModelScope.launch {
      val updated =
        session.copy(
          activityNameSnapshot = newName.trim().ifBlank { session.activityNameSnapshot },
          actualActiveSeconds = (newDurationMinutes.coerceAtLeast(1) * 60L),
          categoryNameSnapshot = newCategory?.name ?: session.categoryNameSnapshot,
          classificationName = newCategory?.defaultClassificationName ?: session.classificationName,
          classificationKind = newCategory?.defaultClassificationKind ?: session.classificationKind,
          colorHex = newCategory?.colorHex ?: session.colorHex,
          iconKey = newCategory?.iconKey ?: session.iconKey,
          notes = newNotes.trim(),
        )
      repository.updateCompletedSession(updated)
      _events.emit(CalendarEvent.Message("Updated record for \"${updated.activityNameSnapshot}\""))
    }
  }

  fun deleteHistoricalSession(session: TimerSessionEntity) {
    viewModelScope.launch {
      repository.deleteCompletedSession(session.id)
      _events.emit(CalendarEvent.Message("Deleted session \"${session.activityNameSnapshot}\""))
    }
  }

  fun copySelectedDayChecklistTo(targetDate: LocalDate) {
    val source = selectedDateFlow.value
    if (source == targetDate) {
      viewModelScope.launch { _events.emit(CalendarEvent.Message("Choose a different target date.")) }
      return
    }
    viewModelScope.launch {
      val copied = repository.copyDayChecklist(source, targetDate)
      _events.emit(
        CalendarEvent.Message(
          if (copied > 0) "Copied $copied activity(s) to $targetDate"
          else "No new activities to copy to $targetDate"
        )
      )
    }
  }

  fun saveJournal(
    accomplished: String,
    learned: String,
    feeling: String,
    tomorrow: String,
    mood: MoodType?,
  ) {
    val epoch = selectedDateFlow.value.toEpochDay()
    viewModelScope.launch {
      repository.saveJournal(
        DailyJournalEntity(
          dateEpochDay = epoch,
          accomplishedText = accomplished.trim(),
          learnedText = learned.trim(),
          feelingText = feeling.trim(),
          tomorrowNotesText = tomorrow.trim(),
          mood = mood,
        )
      )
      _events.emit(CalendarEvent.Message("Journal saved locally"))
    }
  }
}
