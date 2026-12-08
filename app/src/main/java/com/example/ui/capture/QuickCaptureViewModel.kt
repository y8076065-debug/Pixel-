package com.example.ui.capture

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.CapturedItemEntity
import com.example.data.repository.PlannerRepository
import com.example.domain.model.CaptureStatus
import com.example.domain.model.CaptureType
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class InboxStatusFilter(val label: String) {
  INBOX("Inbox"),
  ALL("All"),
  CONVERTED("Converted"),
}

data class QuickCaptureUiState(
  val inboxItems: List<CapturedItemEntity> = emptyList(),
  val allItems: List<CapturedItemEntity> = emptyList(),
  val inboxCount: Int = 0,
  val typeFilter: CaptureType? = null,
  val statusFilter: InboxStatusFilter = InboxStatusFilter.INBOX,
) {
  val filteredItems: List<CapturedItemEntity>
    get() =
      allItems.filter { item ->
        val matchesStatus =
          when (statusFilter) {
            InboxStatusFilter.INBOX -> item.status == CaptureStatus.INBOX
            InboxStatusFilter.CONVERTED -> item.status == CaptureStatus.CONVERTED
            InboxStatusFilter.ALL -> true
          }
        val matchesType = typeFilter == null || item.captureType == typeFilter
        matchesStatus && matchesType
      }
}

sealed class QuickCaptureEvent {
  data class Message(val text: String) : QuickCaptureEvent()
}

@HiltViewModel
class QuickCaptureViewModel
@Inject
constructor(
  private val plannerRepository: PlannerRepository,
) : ViewModel() {

  private val typeFilterFlow = MutableStateFlow<CaptureType?>(null)
  private val statusFilterFlow = MutableStateFlow(InboxStatusFilter.INBOX)

  val uiState: StateFlow<QuickCaptureUiState> =
    combine(
      plannerRepository.observeInboxCaptures(),
      plannerRepository.observeAllCaptures(),
      typeFilterFlow,
      statusFilterFlow,
    ) { inbox, all, typeFilter, statusFilter ->
      QuickCaptureUiState(
        inboxItems = inbox,
        allItems = all,
        inboxCount = inbox.size,
        typeFilter = typeFilter,
        statusFilter = statusFilter,
      )
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = QuickCaptureUiState(),
      )

  private val _events = MutableSharedFlow<QuickCaptureEvent>()
  val events = _events.asSharedFlow()

  fun setTypeFilter(type: CaptureType?) {
    typeFilterFlow.value = type
  }

  fun setStatusFilter(filter: InboxStatusFilter) {
    statusFilterFlow.value = filter
  }

  fun addCapture(content: String, type: CaptureType) {
    if (content.isBlank()) return
    viewModelScope.launch {
      plannerRepository.addCapture(content, type)
      _events.emit(QuickCaptureEvent.Message("Saved to Quick Inbox"))
    }
  }

  fun updateCaptureText(item: CapturedItemEntity, newContent: String, newType: CaptureType) {
    val clean = newContent.trim()
    if (clean.isBlank()) return
    viewModelScope.launch {
      plannerRepository.updateCapture(item.copy(content = clean, captureType = newType))
      _events.emit(QuickCaptureEvent.Message("Updated capture"))
    }
  }

  fun togglePin(item: CapturedItemEntity) {
    viewModelScope.launch {
      plannerRepository.updateCapture(item.copy(isPinned = !item.isPinned))
    }
  }

  fun deleteCapture(id: Long) {
    viewModelScope.launch {
      plannerRepository.deleteCapture(id)
      _events.emit(QuickCaptureEvent.Message("Deleted captured item"))
    }
  }

  fun convertToTask(item: CapturedItemEntity, scheduleToday: Boolean = true) {
    viewModelScope.launch {
      plannerRepository.convertCaptureToTask(
        item = item,
        scheduledDate = if (scheduleToday) LocalDate.now() else null,
        inboxOnly = !scheduleToday,
      )
      _events.emit(QuickCaptureEvent.Message("Converted to Task"))
    }
  }

  fun convertToTimeline(item: CapturedItemEntity, startMinutes: Int = 9 * 60) {
    viewModelScope.launch {
      plannerRepository.convertCaptureToTimelineBlock(item, LocalDate.now(), startMinutes, 30)
      _events.emit(QuickCaptureEvent.Message("Added to Today's Timeline"))
    }
  }

  fun convertToHabit(item: CapturedItemEntity) {
    viewModelScope.launch {
      plannerRepository.convertCaptureToHabit(item)
      _events.emit(QuickCaptureEvent.Message("Created Habit from thought"))
    }
  }

  fun convertToEvent(item: CapturedItemEntity) {
    viewModelScope.launch {
      plannerRepository.convertCaptureToEvent(item, LocalDate.now(), 10 * 60)
      _events.emit(QuickCaptureEvent.Message("Added to Calendar Events"))
    }
  }

  fun convertToJournal(item: CapturedItemEntity) {
    viewModelScope.launch {
      plannerRepository.convertCaptureToJournal(item, LocalDate.now())
      _events.emit(QuickCaptureEvent.Message("Added to Daily Journal"))
    }
  }
}
