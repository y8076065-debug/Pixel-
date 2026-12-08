package com.example.ui.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.GoalDao
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.HabitCheckInEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.repository.PlannerRepository
import com.example.domain.model.HabitCheckInStatus
import com.example.domain.model.HabitScheduleType
import com.example.domain.model.HabitType
import com.example.domain.planner.HabitStats
import com.example.domain.planner.HabitStreakCalculator
import com.example.timer.ReminderKind
import com.example.timer.ReminderScheduler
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

data class HabitWithStats(
  val habit: HabitEntity,
  val stats: HabitStats,
  val todayCheckIn: HabitCheckInEntity?,
  val recentSevenDays: List<Pair<LocalDate, HabitCheckInStatus?>>,
)

data class HabitsUiState(
  val items: List<HabitWithStats> = emptyList(),
  val showArchived: Boolean = false,
  val goals: List<GoalEntity> = emptyList(),
)

sealed class HabitsEvent {
  data class Message(val text: String) : HabitsEvent()
}

@HiltViewModel
class HabitsViewModel
@Inject
constructor(
  private val plannerRepository: PlannerRepository,
  private val goalDao: GoalDao,
  private val reminderScheduler: ReminderScheduler,
) : ViewModel() {

  private val showArchivedFlow = MutableStateFlow(false)
  private val _events = MutableSharedFlow<HabitsEvent>()
  val events = _events.asSharedFlow()

  val uiState: StateFlow<HabitsUiState> =
    combine(
      plannerRepository.observeAllHabits(),
      plannerRepository.observeAllHabitCheckIns(),
      goalDao.observeActive(),
      showArchivedFlow,
    ) { habits, checkIns, goals, showArchived ->
      val today = LocalDate.now()
      val filtered = habits.filter { if (showArchived) true else !it.isArchived }
      val mapped =
        filtered.map { h ->
          val habitCheckIns = checkIns.filter { it.habitId == h.id }
          val byEpoch = habitCheckIns.associateBy { it.dateEpochDay }
          val last7 =
            (6L downTo 0L).map { off ->
              val d = today.minusDays(off)
              d to byEpoch[d.toEpochDay()]?.status
            }
          HabitWithStats(
            habit = h,
            stats = HabitStreakCalculator.computeStats(h, habitCheckIns, today),
            todayCheckIn = byEpoch[today.toEpochDay()],
            recentSevenDays = last7,
          )
        }
      HabitsUiState(items = mapped, showArchived = showArchived, goals = goals)
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HabitsUiState(),
      )

  fun toggleShowArchived() {
    showArchivedFlow.value = !showArchivedFlow.value
  }

  fun checkIn(habit: HabitEntity, increment: Int = 1) {
    viewModelScope.launch { plannerRepository.checkInHabit(habit, LocalDate.now(), increment = increment) }
  }

  fun skipToday(habit: HabitEntity) {
    viewModelScope.launch {
      plannerRepository.checkInHabit(habit, LocalDate.now(), statusOverride = HabitCheckInStatus.SKIPPED)
      _events.emit(HabitsEvent.Message("Skipped today gently—streak preserved"))
    }
  }

  fun saveHabit(
    existing: HabitEntity?,
    title: String,
    description: String,
    habitType: HabitType,
    scheduleType: HabitScheduleType,
    weekdaysMask: Int,
    targetTimesPerWeek: Int,
    dailyTargetCount: Int,
    colorHex: String,
    linkedGoalId: Long?,
    reminderMinutes: Int?,
  ) {
    val clean = title.trim()
    if (clean.isBlank()) return
    viewModelScope.launch {
      val entity =
        (existing ?: HabitEntity(title = clean)).copy(
          title = clean,
          description = description.trim(),
          habitType = habitType,
          scheduleType = scheduleType,
          weekdaysMask = if (weekdaysMask == 0) 0b1111111 else weekdaysMask,
          targetTimesPerWeek = targetTimesPerWeek.coerceIn(1, 7),
          dailyTargetCount = dailyTargetCount.coerceIn(1, 20),
          colorHex = colorHex,
          linkedGoalId = linkedGoalId,
          reminderMinutesFromMidnight = reminderMinutes,
        )
      val id = plannerRepository.saveHabit(entity)
      if (reminderMinutes != null) {
        reminderScheduler.scheduleReminder(
          kind = ReminderKind.HABIT,
          recordId = id,
          title = clean,
          body = "Habit check-in: $clean",
          targetDate = LocalDate.now(),
          minutesFromMidnight = reminderMinutes,
        )
      } else {
        reminderScheduler.cancelReminder(ReminderKind.HABIT, id)
      }
      _events.emit(HabitsEvent.Message("Saved habit \"$clean\""))
    }
  }

  fun toggleArchive(habit: HabitEntity) {
    viewModelScope.launch {
      val next = !habit.isArchived
      plannerRepository.toggleHabitArchive(habit, next)
      if (next) reminderScheduler.cancelReminder(ReminderKind.HABIT, habit.id)
      _events.emit(HabitsEvent.Message(if (next) "Archived \"${habit.title}\"" else "Restored \"${habit.title}\""))
    }
  }

  fun deleteHabit(habit: HabitEntity) {
    viewModelScope.launch {
      plannerRepository.deleteHabit(habit.id)
      reminderScheduler.cancelReminder(ReminderKind.HABIT, habit.id)
      _events.emit(HabitsEvent.Message("Deleted habit \"${habit.title}\""))
    }
  }
}
