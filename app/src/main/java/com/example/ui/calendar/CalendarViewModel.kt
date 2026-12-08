package com.example.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.DailyJournalEntity
import com.example.data.local.entity.DailyPlanEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.LittleDaysRepository
import com.example.data.repository.PlannerRepository
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.CategoryBreakdownItem
import com.example.domain.model.CalendarViewMode
import com.example.domain.model.EventRecurrenceType
import com.example.domain.model.MoodType
import com.example.domain.model.UserPreferences
import com.example.domain.planner.CalendarEventRecurrence
import com.example.domain.planner.ExpandedEventOccurrence
import com.example.timer.ReminderKind
import com.example.timer.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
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
  val hasEvent: Boolean = false,
)

data class CalendarUiState(
  val viewMode: CalendarViewMode = CalendarViewMode.MONTH,
  val currentMonth: YearMonth = YearMonth.now(),
  val selectedDate: LocalDate = LocalDate.now(),
  val dayMarkers: Map<Long, CalendarDayMarker> = emptyMap(),
  val selectedDateEvents: List<ExpandedEventOccurrence> = emptyList(),
  val weekEventsByDate: List<Pair<LocalDate, List<ExpandedEventOccurrence>>> = emptyList(),
  val agendaEvents: List<ExpandedEventOccurrence> = emptyList(),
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
  private val plannerRepository: PlannerRepository,
  private val reminderScheduler: ReminderScheduler,
  preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  private val viewModeFlow = MutableStateFlow(CalendarViewMode.MONTH)
  private val currentMonthFlow = MutableStateFlow(YearMonth.now())
  private val selectedDateFlow = MutableStateFlow(LocalDate.now())

  private val _events = MutableSharedFlow<CalendarEvent>()
  val events = _events.asSharedFlow()

  init {
    viewModelScope.launch { repository.syncDateChecklist(LocalDate.now()) }
  }

  private val monthDataFlow =
    combine(currentMonthFlow, plannerRepository.observeAllEvents()) { ym, allEvents ->
      ym to allEvents
    }.flatMapLatest { (ym, allEvents) ->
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

        val monthDays = (1..ym.lengthOfMonth()).map { ym.atDay(it) }
        val eventMap =
          monthDays.associate { d ->
            d.toEpochDay() to CalendarEventRecurrence.eventsForDate(allEvents, d)
          }
        val eventEpochs = eventMap.filterValues { it.isNotEmpty() }.keys

        val allEpochs =
          (sessions.map { it.dateEpochDay } +
              plans.filter { it.isCompleted }.map { it.dateEpochDay } +
              journalEpochs +
              eventEpochs)
            .distinct()

        for (epoch in allEpochs) {
          val sColors = sessions.filter { it.dateEpochDay == epoch }.map { it.colorHex }
          val pColors =
            plans.filter { it.dateEpochDay == epoch && it.isCompleted }.map { it.colorHex }
          val eColors = eventMap[epoch]?.map { it.event.colorHex }.orEmpty()
          markers[epoch] =
            CalendarDayMarker(
              epochDay = epoch,
              indicatorColors = (eColors + sColors + pColors).distinct().take(3),
              hasJournal = epoch in journalEpochs,
              hasEvent = epoch in eventEpochs,
            )
        }
        markers
      }
    }

  private val selectedDayFlow =
    combine(selectedDateFlow, plannerRepository.observeAllEvents(), preferencesRepository.preferences) { date, allEvents, prefs ->
      Triple(date, allEvents, prefs)
    }.flatMapLatest { (date, allEvents, prefs) ->
        combine(
          repository.observeDailyPlans(date),
          repository.observeCompletedSessionsForDate(date),
          repository.observeJournalForDate(date),
        ) { plans, sessions, journal ->
          val firstDow =
            if (prefs.weekStartDay.name == "SUNDAY") DayOfWeek.SUNDAY else DayOfWeek.MONDAY
          val weekStart = date.with(TemporalAdjusters.previousOrSame(firstDow))
          val weekEvents =
            (0L..6L).map { off ->
              val d = weekStart.plusDays(off)
              d to CalendarEventRecurrence.eventsForDate(allEvents, d)
            }
          val agenda =
            (0L..29L).flatMap { off ->
              val d = LocalDate.now().plusDays(off)
              CalendarEventRecurrence.eventsForDate(allEvents, d)
            }
          DayBundle(
            plans = plans,
            sessions = sessions,
            journal = journal,
            dayEvents = CalendarEventRecurrence.eventsForDate(allEvents, date),
            weekEvents = weekEvents,
            agendaEvents = agenda,
          )
        }
      }

  val uiState: StateFlow<CalendarUiState> =
    combine(
      viewModeFlow,
      currentMonthFlow,
      selectedDateFlow,
      monthDataFlow,
      selectedDayFlow,
      repository.observeCategories(),
      preferencesRepository.preferences,
    ) { values ->
      val viewMode = values[0] as CalendarViewMode
      val month = values[1] as YearMonth
      val selected = values[2] as LocalDate
      @Suppress("UNCHECKED_CAST")
      val markers = values[3] as Map<Long, CalendarDayMarker>
      val bundle = values[4] as DayBundle
      @Suppress("UNCHECKED_CAST")
      val categories = values[5] as List<CategoryEntity>
      val prefs = values[6] as UserPreferences

      CalendarUiState(
        viewMode = viewMode,
        currentMonth = month,
        selectedDate = selected,
        dayMarkers = markers,
        selectedDateEvents = bundle.dayEvents,
        weekEventsByDate = bundle.weekEvents,
        agendaEvents = bundle.agendaEvents,
        selectedDatePlans = bundle.plans,
        selectedDateSessions = bundle.sessions,
        selectedDateTotalSeconds = bundle.sessions.sumOf { it.actualActiveSeconds },
        selectedDateCategoryBreakdown = AnalyticsCalculator.computeCategoryBreakdown(bundle.sessions),
        selectedDateJournal = bundle.journal,
        categories = categories,
        preferences = prefs,
      )
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalendarUiState(),
      )

  fun selectViewMode(mode: CalendarViewMode) {
    viewModeFlow.value = mode
  }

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

  fun saveCalendarEvent(
    existing: CalendarEventEntity?,
    occurrenceDate: LocalDate,
    editSingleOccurrenceOnly: Boolean,
    title: String,
    description: String,
    location: String,
    isAllDay: Boolean,
    startMinutes: Int?,
    durationMinutes: Int,
    colorHex: String,
    recurrenceType: EventRecurrenceType,
    reminderMinutesBefore: Int?,
  ) {
    val clean = title.trim()
    if (clean.isBlank()) return
    viewModelScope.launch {
      if (existing != null && editSingleOccurrenceOnly && existing.recurrenceType != EventRecurrenceType.NONE) {
        plannerRepository.splitRecurringEventOccurrence(
          seriesEvent = existing,
          occurrenceDate = occurrenceDate,
          updatedTitle = clean,
          updatedStartMinutes = if (isAllDay) null else startMinutes,
          updatedDurationMinutes = durationMinutes,
          updatedIsAllDay = isAllDay,
          updatedLocation = location,
          updatedDescription = description,
        )
        _events.emit(CalendarEvent.Message("Updated single occurrence \"$clean\""))
        return@launch
      }

      val entity =
        (existing ?: CalendarEventEntity(title = clean, dateEpochDay = occurrenceDate.toEpochDay()))
          .copy(
            title = clean,
            description = description.trim(),
            location = location.trim(),
            dateEpochDay = existing?.dateEpochDay ?: occurrenceDate.toEpochDay(),
            isAllDay = isAllDay,
            startMinutesFromMidnight = if (isAllDay) null else (startMinutes ?: 9 * 60),
            durationMinutes = durationMinutes.coerceIn(15, 720),
            colorHex = colorHex,
            recurrenceType = recurrenceType,
            reminderMinutesBefore = reminderMinutesBefore,
          )
      val savedId = plannerRepository.saveEvent(entity)
      if (!isAllDay && startMinutes != null && reminderMinutesBefore != null) {
        reminderScheduler.scheduleReminder(
          kind = ReminderKind.EVENT,
          recordId = savedId,
          title = clean,
          body = if (location.isNotBlank()) "Event at $location" else "Upcoming calendar event",
          targetDate = LocalDate.ofEpochDay(entity.dateEpochDay),
          minutesFromMidnight = (startMinutes - reminderMinutesBefore).coerceAtLeast(0),
        )
      } else {
        reminderScheduler.cancelReminder(ReminderKind.EVENT, savedId)
      }
      _events.emit(CalendarEvent.Message("Saved event \"$clean\""))
    }
  }

  fun deleteCalendarEvent(event: CalendarEventEntity, wholeSeries: Boolean) {
    viewModelScope.launch {
      plannerRepository.deleteEvent(event, wholeSeries)
      reminderScheduler.cancelReminder(ReminderKind.EVENT, event.id)
      _events.emit(CalendarEvent.Message("Deleted event \"${event.title}\""))
    }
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

  private data class DayBundle(
    val plans: List<DailyPlanEntity>,
    val sessions: List<TimerSessionEntity>,
    val journal: DailyJournalEntity?,
    val dayEvents: List<ExpandedEventOccurrence>,
    val weekEvents: List<Pair<LocalDate, List<ExpandedEventOccurrence>>>,
    val agendaEvents: List<ExpandedEventOccurrence>,
  )
}
