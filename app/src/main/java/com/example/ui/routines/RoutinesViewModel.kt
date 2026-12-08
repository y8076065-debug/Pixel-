package com.example.ui.routines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.RoutineEntity
import com.example.data.local.entity.RoutineSessionEntity
import com.example.data.local.entity.RoutineStepEntity
import com.example.data.repository.GrowthRepository
import com.example.domain.model.RoutineTemplateKind
import com.example.timer.ReminderKind
import com.example.timer.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RoutineItemUi(
  val routine: RoutineEntity,
  val steps: List<RoutineStepEntity>,
  val totalMinutes: Int,
)

data class RoutineRunnerState(
  val routine: RoutineEntity,
  val steps: List<RoutineStepEntity>,
  val currentStepIndex: Int = 0,
  val completedStepIndices: Set<Int> = emptySet(),
  val startedAtMillis: Long = System.currentTimeMillis(),
  val elapsedSeconds: Long = 0L,
  val isRunning: Boolean = true,
) {
  val currentStep: RoutineStepEntity? get() = steps.getOrNull(currentStepIndex)
}

data class RoutinesUiState(
  val starterTemplates: List<RoutineItemUi> = emptyList(),
  val customRoutines: List<RoutineItemUi> = emptyList(),
  val recentSessions: List<RoutineSessionEntity> = emptyList(),
  val runner: RoutineRunnerState? = null,
)

@HiltViewModel
class RoutinesViewModel
@Inject
constructor(
  private val repository: GrowthRepository,
  private val reminderScheduler: ReminderScheduler,
) : ViewModel() {

  private val runnerState = MutableStateFlow<RoutineRunnerState?>(null)
  private var tickerJob: Job? = null

  init {
    viewModelScope.launch { repository.ensureRoutinesSeeded() }
  }

  val uiState: StateFlow<RoutinesUiState> =
    combine(
        repository.observeActiveRoutines(),
        repository.observeAllRoutineSteps(),
        repository.observeRoutineSessions(),
        runnerState,
      ) { routines, allSteps, sessions, runner ->
        val items =
          routines.map { r ->
            val steps = allSteps.filter { it.routineId == r.id }.sortedBy { it.sortOrder }
            RoutineItemUi(
              routine = r,
              steps = steps,
              totalMinutes = steps.sumOf { it.durationMinutes },
            )
          }
        RoutinesUiState(
          starterTemplates = items.filter { it.routine.isStarterTemplate },
          customRoutines = items.filter { !it.routine.isStarterTemplate },
          recentSessions = sessions.take(8),
          runner = runner,
        )
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RoutinesUiState())

  fun saveRoutine(
    routineId: Long?,
    title: String,
    description: String,
    kind: RoutineTemplateKind,
    colorHex: String,
    reminderMinutes: Int?,
    steps: List<Pair<String, Int>>,
  ) {
    if (title.isBlank() || steps.none { it.first.isNotBlank() }) return
    viewModelScope.launch {
      val savedId =
        repository.saveRoutineWithSteps(
          routineId = routineId,
          title = title,
          description = description,
          templateKind = kind,
          colorHex = colorHex,
          iconKey = if (kind == RoutineTemplateKind.EVENING) "moon" else "sun",
          reminderMinutesFromMidnight = reminderMinutes,
          steps = steps,
        )
      if (reminderMinutes != null) {
        reminderScheduler.scheduleReminder(
          kind = ReminderKind.ROUTINE,
          recordId = savedId,
          title = "Routine: $title",
          body = "Time for your gentle ${title.lowercase()} flow.",
          targetDate = LocalDate.now(),
          minutesFromMidnight = reminderMinutes,
        )
      } else {
        reminderScheduler.cancelReminder(ReminderKind.ROUTINE, savedId)
      }
    }
  }

  fun duplicateRoutine(routineId: Long) {
    viewModelScope.launch { repository.duplicateRoutine(routineId) }
  }

  fun cloneStarterTemplate(routineId: Long) {
    viewModelScope.launch { repository.duplicateRoutine(routineId, customSuffix = "") }
  }

  fun deleteRoutine(routineId: Long) {
    viewModelScope.launch {
      reminderScheduler.cancelReminder(ReminderKind.ROUTINE, routineId)
      repository.deleteRoutine(routineId)
    }
  }

  fun startRunner(item: RoutineItemUi) {
    if (item.steps.isEmpty()) return
    runnerState.value = RoutineRunnerState(routine = item.routine, steps = item.steps)
    startTicker()
  }

  private fun startTicker() {
    tickerJob?.cancel()
    tickerJob =
      viewModelScope.launch {
        while (runnerState.value != null) {
          delay(1000L)
          val cur = runnerState.value ?: break
          if (cur.isRunning) {
            runnerState.value = cur.copy(elapsedSeconds = cur.elapsedSeconds + 1L)
          }
        }
      }
  }

  fun toggleRunnerPause() {
    val cur = runnerState.value ?: return
    runnerState.value = cur.copy(isRunning = !cur.isRunning)
  }

  fun completeCurrentStepAndAdvance(skipped: Boolean = false) {
    val cur = runnerState.value ?: return
    val nextCompleted =
      if (skipped) cur.completedStepIndices else cur.completedStepIndices + cur.currentStepIndex
    val nextIndex = cur.currentStepIndex + 1
    if (nextIndex >= cur.steps.size) {
      finishRunner(cur.copy(completedStepIndices = nextCompleted))
    } else {
      runnerState.value =
        cur.copy(completedStepIndices = nextCompleted, currentStepIndex = nextIndex)
    }
  }

  fun cancelRunner() {
    tickerJob?.cancel()
    runnerState.value = null
  }

  fun finishCurrentRunner() {
    val cur = runnerState.value ?: return
    finishRunner(cur)
  }

  private fun finishRunner(state: RoutineRunnerState) {
    tickerJob?.cancel()
    runnerState.value = null
    val completedTitles =
      state.steps.mapIndexedNotNull { idx, step ->
        if (idx in state.completedStepIndices) step.title else null
      }
    viewModelScope.launch {
      repository.recordRoutineCompletion(
        routine = state.routine,
        completedStepTitles = completedTitles,
        totalStepsCount = state.steps.size,
        totalActiveSeconds = state.elapsedSeconds,
        startedAtMillis = state.startedAtMillis,
      )
    }
  }
}
