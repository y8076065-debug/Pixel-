package com.example.ui.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TimelineEntryEntity
import com.example.data.repository.LittleDaysRepository
import com.example.data.repository.PlannerRepository
import com.example.domain.model.ClassificationKind
import com.example.domain.model.TimelineSourceType
import com.example.domain.model.TimelineStatus
import com.example.domain.planner.DayTimelineLayout
import com.example.domain.planner.TimelineAssembler
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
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

data class TimelineUiState(
  val selectedDate: LocalDate = LocalDate.now(),
  val layout: DayTimelineLayout = DayTimelineLayout(emptyList(), emptyList()),
  val rawManualEntries: List<TimelineEntryEntity> = emptyList(),
  val categories: List<CategoryEntity> = emptyList(),
)

sealed class TimelineEvent {
  data class Message(val text: String) : TimelineEvent()
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TimelineViewModel
@Inject
constructor(
  private val plannerRepository: PlannerRepository,
  private val littleDaysRepository: LittleDaysRepository,
) : ViewModel() {

  private val selectedDateFlow = MutableStateFlow(LocalDate.now())
  private val _events = MutableSharedFlow<TimelineEvent>()
  val events = _events.asSharedFlow()

  val uiState: StateFlow<TimelineUiState> =
    selectedDateFlow
      .flatMapLatest { date ->
        combine(
          plannerRepository.observeTimelineInRange(date.minusDays(1), date),
          plannerRepository.observeAllNonTemplateTasks(),
          plannerRepository.observeAllEvents(),
          littleDaysRepository.observeCompletedSessionsForDate(date),
          littleDaysRepository.observeCategories(),
        ) { entries, tasks, events, sessions, cats ->
          val layout = TimelineAssembler.assembleForDate(date, entries, tasks, events, sessions)
          TimelineUiState(
            selectedDate = date,
            layout = layout,
            rawManualEntries = entries.filter { it.dateEpochDay == date.toEpochDay() },
            categories = cats,
          )
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TimelineUiState(),
      )

  fun selectDate(date: LocalDate) {
    selectedDateFlow.value = date
  }

  fun stepDay(deltaDays: Long) {
    selectedDateFlow.value = selectedDateFlow.value.plusDays(deltaDays)
  }

  fun saveBlock(
    existing: TimelineEntryEntity?,
    title: String,
    description: String,
    startMinutes: Int,
    durationMinutes: Int,
    isAllDay: Boolean,
    category: CategoryEntity?,
    colorHex: String,
    date: LocalDate,
  ) {
    val clean = title.trim()
    if (clean.isBlank()) return
    viewModelScope.launch {
      val entry =
        (existing ?: TimelineEntryEntity(dateEpochDay = date.toEpochDay(), title = clean, startMinutesFromMidnight = startMinutes, durationMinutes = durationMinutes))
          .copy(
            dateEpochDay = date.toEpochDay(),
            title = clean,
            description = description.trim(),
            categoryId = category?.id ?: existing?.categoryId ?: 0L,
            categoryNameSnapshot = category?.name ?: existing?.categoryNameSnapshot ?: "Personal",
            classificationKind = category?.defaultClassificationKind ?: existing?.classificationKind ?: ClassificationKind.OTHER,
            colorHex = colorHex,
            iconKey = category?.iconKey ?: existing?.iconKey ?: "timer",
            startMinutesFromMidnight = if (isAllDay) 0 else startMinutes.coerceIn(0, 1425),
            durationMinutes = durationMinutes.coerceIn(15, 720),
            isAllDay = isAllDay,
            sourceType = existing?.sourceType ?: TimelineSourceType.MANUAL,
          )
      plannerRepository.saveTimelineEntry(entry)
      _events.emit(TimelineEvent.Message("Saved timeline block \"$clean\""))
    }
  }

  fun cycleStatus(entryId: Long, currentStatus: TimelineStatus) {
    val entry = uiState.value.rawManualEntries.firstOrNull { it.id == entryId } ?: return
    val next =
      when (currentStatus) {
        TimelineStatus.PLANNED -> TimelineStatus.IN_PROGRESS
        TimelineStatus.IN_PROGRESS -> TimelineStatus.COMPLETED
        TimelineStatus.COMPLETED -> TimelineStatus.SKIPPED
        TimelineStatus.SKIPPED -> TimelineStatus.PLANNED
      }
    viewModelScope.launch {
      plannerRepository.updateTimelineStatus(entry, next)
    }
  }

  fun rescheduleEntry(entryId: Long, newDate: LocalDate, newStartMinutes: Int) {
    val entry = uiState.value.rawManualEntries.firstOrNull { it.id == entryId } ?: return
    viewModelScope.launch {
      plannerRepository.rescheduleTimelineEntry(entry, newDate, newStartMinutes)
      _events.emit(TimelineEvent.Message("Rescheduled \"${entry.title}\""))
    }
  }

  fun deleteBlock(entryId: Long) {
    viewModelScope.launch {
      plannerRepository.deleteTimelineEntry(entryId)
      _events.emit(TimelineEvent.Message("Removed timeline block"))
    }
  }
}
