package com.example.ui.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BreakRecordDao
import com.example.data.local.GoalDao
import com.example.data.local.entity.BreakRecordEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.data.repository.LittleDaysRepository
import com.example.data.repository.PlannerRepository
import com.example.domain.model.BreakKind
import com.example.domain.model.BreakStatus
import com.example.domain.model.ClassificationKind
import com.example.domain.model.TimerMode
import com.example.timer.ActiveTimerUiState
import com.example.timer.StandaloneBreakUiState
import com.example.timer.StartSessionResult
import com.example.timer.TimerEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FocusUiState(
  val activeTimer: ActiveTimerUiState? = null,
  val standaloneBreak: StandaloneBreakUiState? = null,
  val categories: List<CategoryEntity> = emptyList(),
  val activeTasks: List<TaskEntity> = emptyList(),
  val activeGoals: List<GoalEntity> = emptyList(),
  val recentSessions: List<TimerSessionEntity> = emptyList(),
  val todayBreaks: List<BreakRecordEntity> = emptyList(),
  val totalBreakSecondsToday: Long = 0L,
  val completedBreaksToday: Int = 0,
)

sealed class FocusEvent {
  data class Message(val text: String) : FocusEvent()
  data object OpenTimer : FocusEvent()
}

@HiltViewModel
class FocusViewModel
@Inject
constructor(
  private val timerEngine: TimerEngine,
  repository: LittleDaysRepository,
  plannerRepository: PlannerRepository,
  goalDao: GoalDao,
  breakRecordDao: BreakRecordDao,
) : ViewModel() {

  private val _events = MutableSharedFlow<FocusEvent>()
  val events = _events.asSharedFlow()

  private val listsFlow =
    combine(
      repository.observeCategories(),
      plannerRepository.observeAllNonTemplateTasks(),
      goalDao.observeActive(),
      repository.observeAllCompletedSessions(),
      breakRecordDao.observeForDate(LocalDate.now().toEpochDay()),
    ) { cats, tasks, goals, sessions, breaks ->
      FocusListsBundle(cats, tasks.filter { !it.isCompleted }, goals, sessions.take(6), breaks)
    }

  val uiState: StateFlow<FocusUiState> =
    combine(
      timerEngine.activeTimer,
      timerEngine.standaloneBreak,
      listsFlow,
    ) { active, stBreak, bundle ->
      FocusUiState(
        activeTimer = active,
        standaloneBreak = stBreak,
        categories = bundle.cats,
        activeTasks = bundle.tasks,
        activeGoals = bundle.goals,
        recentSessions = bundle.sessions,
        todayBreaks = bundle.breaks,
        totalBreakSecondsToday = bundle.breaks.filter { it.status == BreakStatus.COMPLETED }.sumOf { it.actualSeconds },
        completedBreaksToday = bundle.breaks.count { it.status == BreakStatus.COMPLETED },
      )
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FocusUiState(),
      )

  fun startFocus(
    title: String,
    category: CategoryEntity?,
    task: TaskEntity?,
    goalId: Long?,
    mode: TimerMode,
    minutes: Int,
  ) {
    val effectiveTitle = title.trim().ifBlank { task?.title ?: "Deep Focus" }
    viewModelScope.launch {
      val res =
        timerEngine.startFocusSession(
          taskId = task?.id,
          linkedGoalId = goalId ?: task?.linkedGoalId,
          title = effectiveTitle,
          categoryName = category?.name ?: task?.categoryNameSnapshot ?: "Focus",
          classificationName = category?.defaultClassificationName ?: task?.classificationName ?: "Productive",
          classificationKind = category?.defaultClassificationKind ?: task?.classificationKind ?: ClassificationKind.PRODUCTIVE,
          colorHex = category?.colorHex ?: task?.colorHex ?: "#BDA8E8",
          iconKey = category?.iconKey ?: task?.iconKey ?: "timer",
          timerMode = mode,
          targetMinutes = minutes,
        )
      when (res) {
        is StartSessionResult.Started -> _events.emit(FocusEvent.OpenTimer)
        is StartSessionResult.AlreadyActive ->
          _events.emit(FocusEvent.Message("\"${res.activeName}\" is already active."))
      }
    }
  }

  fun startStandaloneBreak(kind: BreakKind, minutes: Int, note: String = "") {
    viewModelScope.launch {
      timerEngine.startStandaloneBreak(kind, minutes, note)
      _events.emit(FocusEvent.Message("Started ${minutes}m ${kind.label}"))
    }
  }

  fun extendStandaloneBreak(minutes: Int) {
    viewModelScope.launch { timerEngine.extendStandaloneBreak(minutes) }
  }

  fun finishStandaloneBreak(skipped: Boolean) {
    viewModelScope.launch {
      timerEngine.finishStandaloneBreak(skipped = skipped)
      _events.emit(FocusEvent.Message(if (skipped) "Break skipped" else "Break completed & logged"))
    }
  }

  private data class FocusListsBundle(
    val cats: List<CategoryEntity>,
    val tasks: List<TaskEntity>,
    val goals: List<GoalEntity>,
    val sessions: List<TimerSessionEntity>,
    val breaks: List<BreakRecordEntity>,
  )
}
