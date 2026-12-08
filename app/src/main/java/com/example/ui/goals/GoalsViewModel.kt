package com.example.ui.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.GoalMilestoneEntity
import com.example.data.local.entity.GoalProgressLogEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.repository.GrowthRepository
import com.example.domain.model.GoalStatus
import com.example.domain.model.GoalType
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GoalItemUi(
  val goal: GoalEntity,
  val milestones: List<GoalMilestoneEntity>,
  val logs: List<GoalProgressLogEntity>,
  val linkedTasks: List<TaskEntity>,
  val linkedHabits: List<HabitEntity>,
) {
  val progressFraction: Float
    get() =
      if (goal.targetValue <= 0.0) 0f
      else (goal.currentValue / goal.targetValue).toFloat().coerceIn(0f, 1f)
}

data class GoalsUiState(
  val goals: List<GoalItemUi> = emptyList(),
  val categories: List<CategoryEntity> = emptyList(),
  val showArchived: Boolean = false,
)

@HiltViewModel
class GoalsViewModel
@Inject
constructor(
  private val repository: GrowthRepository,
) : ViewModel() {

  private val showArchived = MutableStateFlow(false)

  val uiState: StateFlow<GoalsUiState> =
    combine(
        repository.observeAllGoals(),
        repository.observeAllMilestones(),
        repository.observeAllGoalLogs(),
        repository.observeActiveTasks(),
        repository.observeActiveHabits(),
      ) { goals, milestones, logs, tasks, habits ->
        goals.map { g ->
          GoalItemUi(
            goal = g,
            milestones = milestones.filter { it.goalId == g.id },
            logs = logs.filter { it.goalId == g.id },
            linkedTasks = tasks.filter { it.linkedGoalId == g.id },
            linkedHabits = habits.filter { it.linkedGoalId == g.id },
          )
        }
      }
      .combine(repository.observeCategories()) { items, cats -> items to cats }
      .combine(showArchived) { (items, cats), includeArchived ->
        val filtered =
          if (includeArchived) items
          else items.filter { it.goal.status != GoalStatus.ARCHIVED }
        GoalsUiState(goals = filtered, categories = cats, showArchived = includeArchived)
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GoalsUiState())

  fun toggleShowArchived() {
    showArchived.value = !showArchived.value
  }

  fun createGoal(
    title: String,
    description: String,
    goalType: GoalType,
    targetValue: Double,
    unitLabel: String,
    deadlineEpochDay: Long?,
    category: CategoryEntity?,
    colorHex: String,
    iconKey: String,
    milestoneTitles: List<String>,
  ) {
    if (title.isBlank()) return
    viewModelScope.launch {
      repository.createGoal(
        title = title,
        description = description,
        goalType = goalType,
        targetValue = targetValue,
        unitLabel = unitLabel,
        deadlineEpochDay = deadlineEpochDay,
        categoryId = category?.id ?: 0L,
        categoryNameSnapshot = category?.name ?: "Personal",
        colorHex = colorHex,
        iconKey = iconKey,
        milestoneTitles = milestoneTitles,
      )
    }
  }

  fun editGoalTarget(
    goalId: Long,
    title: String,
    description: String,
    targetValue: Double,
    unitLabel: String,
    deadlineEpochDay: Long?,
    colorHex: String,
    iconKey: String,
  ) {
    if (title.isBlank()) return
    viewModelScope.launch {
      repository.editGoalTargetPreserveHistory(
        goalId = goalId,
        title = title,
        description = description,
        newTargetValue = targetValue,
        unitLabel = unitLabel,
        deadlineEpochDay = deadlineEpochDay,
        colorHex = colorHex,
        iconKey = iconKey,
      )
    }
  }

  fun incrementProgress(goalId: Long, delta: Double, note: String = "") {
    viewModelScope.launch { repository.updateNumericProgress(goalId, delta, note) }
  }

  fun toggleMilestone(milestone: GoalMilestoneEntity) {
    viewModelScope.launch { repository.toggleMilestone(milestone) }
  }

  fun addMilestone(goalId: Long, title: String) {
    viewModelScope.launch { repository.addMilestone(goalId, title) }
  }

  fun archiveGoal(goalId: Long, archived: Boolean) {
    viewModelScope.launch { repository.archiveGoal(goalId, archived) }
  }

  fun deleteGoalSafely(goalId: Long) {
    viewModelScope.launch { repository.deleteGoalSafely(goalId) }
  }
}
