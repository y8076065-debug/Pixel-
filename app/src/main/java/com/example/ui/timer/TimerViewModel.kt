package com.example.ui.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.TimerSessionEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.LittleDaysRepository
import com.example.timer.ActiveTimerUiState
import com.example.timer.TimerEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TimerScreenUiState(
  val activeTimer: ActiveTimerUiState? = null,
  val defaultBreakMinutes: Int = 5,
)

sealed class TimerScreenEvent {
  data class SessionFinished(val session: TimerSessionEntity?) : TimerScreenEvent()
  data object SessionDiscarded : TimerScreenEvent()
  data class Message(val text: String) : TimerScreenEvent()
}

@HiltViewModel
class TimerViewModel
@Inject
constructor(
  private val timerEngine: TimerEngine,
  private val repository: LittleDaysRepository,
  preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  val uiState: StateFlow<TimerScreenUiState> =
    combine(timerEngine.activeTimer, preferencesRepository.preferences) { active, prefs ->
        TimerScreenUiState(
          activeTimer = active,
          defaultBreakMinutes = prefs.defaultBreakMinutes,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TimerScreenUiState(),
      )

  private val _events = MutableSharedFlow<TimerScreenEvent>()
  val events = _events.asSharedFlow()

  fun togglePauseResume() {
    val active = uiState.value.activeTimer ?: return
    viewModelScope.launch {
      if (active.status.name == "RUNNING") timerEngine.pause() else timerEngine.resume()
    }
  }

  fun extend(minutes: Int) {
    viewModelScope.launch { timerEngine.extendSession(minutes) }
  }

  fun startBreak(minutes: Int) {
    viewModelScope.launch { timerEngine.startBreak(minutes) }
  }

  fun extendBreak(minutes: Int) {
    viewModelScope.launch { timerEngine.extendBreak(minutes) }
  }

  fun stopBreak(skipped: Boolean = false) {
    viewModelScope.launch { timerEngine.stopBreak(skipped = skipped) }
  }

  fun updateNotes(notes: String) {
    viewModelScope.launch { timerEngine.updateSessionNotes(notes) }
  }

  fun finish(markPlanCompleted: Boolean) {
    viewModelScope.launch {
      val finished = timerEngine.finishSession(markPlanCompleted = markPlanCompleted)
      _events.emit(TimerScreenEvent.SessionFinished(finished))
    }
  }

  fun saveQuickSessionAsTemplate(session: TimerSessionEntity) {
    viewModelScope.launch {
      repository.saveQuickActivityAsTemplate(session)
      _events.emit(
        TimerScreenEvent.Message("Saved \"${session.activityNameSnapshot}\" as a reusable template")
      )
    }
  }

  fun discard() {
    viewModelScope.launch {
      timerEngine.discardActiveSession()
      _events.emit(TimerScreenEvent.SessionDiscarded)
    }
  }
}
