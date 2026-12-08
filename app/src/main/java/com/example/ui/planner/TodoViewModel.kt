package com.example.ui.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.SubtaskEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.repository.PlannerRepository
import com.example.data.repository.ScheduleMatcher
import com.example.domain.model.TaskPriority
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

enum class TodoViewFilter(val label: String) {
  TODAY("Today"),
  UPCOMING("Upcoming"),
  INBOX("Inbox"),
  COMPLETED("Completed"),
  ARCHIVED("Archived"),
}

enum class TodoSortOrder(val label: String) {
  PRIORITY("Priority"),
  DUE_DATE("Due Date"),
  DURATION("Duration"),
}

data class TaskWithSubtasks(
  val task: TaskEntity,
  val subtasks: List<SubtaskEntity>,
  val isOverdue: Boolean,
)

data class TodoUiState(
  val viewFilter: TodoViewFilter = TodoViewFilter.TODAY,
  val priorityFilter: TaskPriority? = null,
  val categoryFilter: String? = null,
  val onlyOverdue: Boolean = false,
  val sortOrder: TodoSortOrder = TodoSortOrder.PRIORITY,
  val items: List<TaskWithSubtasks> = emptyList(),
  val categoriesAvailable: List<String> = emptyList(),
  val selectedTaskIds: Set<Long> = emptySet(),
  val isSelectionMode: Boolean = false,
)

sealed class TodoEvent {
  data class Message(val text: String) : TodoEvent()
}

@HiltViewModel
class TodoViewModel
@Inject
constructor(
  private val plannerRepository: PlannerRepository,
) : ViewModel() {

  private val viewFilterFlow = MutableStateFlow(TodoViewFilter.TODAY)
  private val priorityFilterFlow = MutableStateFlow<TaskPriority?>(null)
  private val categoryFilterFlow = MutableStateFlow<String?>(null)
  private val onlyOverdueFlow = MutableStateFlow(false)
  private val sortOrderFlow = MutableStateFlow(TodoSortOrder.PRIORITY)
  private val selectedIdsFlow = MutableStateFlow<Set<Long>>(emptySet())

  private val _events = MutableSharedFlow<TodoEvent>()
  val events = _events.asSharedFlow()

  val uiState: StateFlow<TodoUiState> =
    combine(
      plannerRepository.observeAllNonTemplateTasks(),
      plannerRepository.observeArchivedTasks(),
      plannerRepository.observeAllSubtasks(),
      combine(
        viewFilterFlow,
        priorityFilterFlow,
        categoryFilterFlow,
        onlyOverdueFlow,
        sortOrderFlow,
      ) { vf, pf, cf, oo, so ->
        FilterParams(vf, pf, cf, oo, so)
      },
      selectedIdsFlow,
    ) { activeTasks, archivedTasks, allSubtasks, filters, selectedIds ->
      val today = LocalDate.now()
      val todayEpoch = today.toEpochDay()
      val subtasksByTask = allSubtasks.groupBy { it.taskId }

      val basePool =
        when (filters.viewFilter) {
          TodoViewFilter.ARCHIVED -> archivedTasks
          TodoViewFilter.COMPLETED -> activeTasks.filter { it.isCompleted }
          TodoViewFilter.INBOX -> activeTasks.filter { !it.isCompleted && it.isInboxOnly }
          TodoViewFilter.TODAY ->
            activeTasks.filter { t ->
              !t.isCompleted &&
                !t.isInboxOnly &&
                (ScheduleMatcher.matchesDate(t, today) || (t.dueDateEpochDay != null && t.dueDateEpochDay <= todayEpoch))
            }
          TodoViewFilter.UPCOMING ->
            activeTasks.filter { t ->
              !t.isCompleted &&
                !t.isInboxOnly &&
                ((t.scheduledDateEpochDay != null && t.scheduledDateEpochDay > todayEpoch) ||
                  (t.dueDateEpochDay != null && t.dueDateEpochDay > todayEpoch))
            }
        }

      val wrapped =
        basePool
          .map { task ->
            val overdue = !task.isCompleted && task.dueDateEpochDay != null && task.dueDateEpochDay < todayEpoch
            TaskWithSubtasks(
              task = task,
              subtasks = subtasksByTask[task.id].orEmpty(),
              isOverdue = overdue,
            )
          }
          .filter { item ->
            val pOk = filters.priorityFilter == null || item.task.priority == filters.priorityFilter
            val cOk = filters.categoryFilter == null || item.task.categoryNameSnapshot == filters.categoryFilter
            val oOk = !filters.onlyOverdue || item.isOverdue
            pOk && cOk && oOk
          }
          .let { list ->
            when (filters.sortOrder) {
              TodoSortOrder.PRIORITY ->
                list.sortedWith(
                  compareBy<TaskWithSubtasks> { it.task.priority.sortWeight }
                    .thenBy { it.task.dueDateEpochDay ?: Long.MAX_VALUE }
                    .thenBy { it.task.id }
                )
              TodoSortOrder.DUE_DATE ->
                list.sortedWith(
                  compareBy<TaskWithSubtasks> { it.task.dueDateEpochDay ?: Long.MAX_VALUE }
                    .thenBy { it.task.priority.sortWeight }
                )
              TodoSortOrder.DURATION ->
                list.sortedWith(
                  compareByDescending<TaskWithSubtasks> { it.task.targetDurationMinutes }
                    .thenBy { it.task.priority.sortWeight }
                )
            }
          }

      TodoUiState(
        viewFilter = filters.viewFilter,
        priorityFilter = filters.priorityFilter,
        categoryFilter = filters.categoryFilter,
        onlyOverdue = filters.onlyOverdue,
        sortOrder = filters.sortOrder,
        items = wrapped,
        categoriesAvailable = activeTasks.map { it.categoryNameSnapshot }.distinct().sorted(),
        selectedTaskIds = selectedIds,
        isSelectionMode = selectedIds.isNotEmpty(),
      )
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TodoUiState(),
      )

  fun setViewFilter(filter: TodoViewFilter) {
    viewFilterFlow.value = filter
    selectedIdsFlow.value = emptySet()
  }

  fun setPriorityFilter(priority: TaskPriority?) {
    priorityFilterFlow.value = if (priorityFilterFlow.value == priority) null else priority
  }

  fun setCategoryFilter(category: String?) {
    categoryFilterFlow.value = if (categoryFilterFlow.value == category) null else category
  }

  fun toggleOnlyOverdue() {
    onlyOverdueFlow.value = !onlyOverdueFlow.value
  }

  fun setSortOrder(order: TodoSortOrder) {
    sortOrderFlow.value = order
  }

  fun toggleSelection(taskId: Long) {
    val cur = selectedIdsFlow.value
    selectedIdsFlow.value = if (taskId in cur) cur - taskId else cur + taskId
  }

  fun clearSelection() {
    selectedIdsFlow.value = emptySet()
  }

  fun toggleTaskCompleted(task: TaskEntity) {
    viewModelScope.launch { plannerRepository.toggleTaskCompleted(task) }
  }

  fun toggleSubtaskCompleted(subtask: SubtaskEntity) {
    viewModelScope.launch { plannerRepository.toggleSubtaskCompleted(subtask) }
  }

  fun moveTaskToDate(task: TaskEntity, newDate: LocalDate) {
    viewModelScope.launch {
      plannerRepository.moveTaskToDate(task, newDate)
      _events.emit(TodoEvent.Message("Moved \"${task.title}\" to $newDate"))
    }
  }

  fun archiveTask(task: TaskEntity, archived: Boolean) {
    viewModelScope.launch {
      plannerRepository.archiveTask(task, archived)
      _events.emit(TodoEvent.Message(if (archived) "Archived \"${task.title}\"" else "Unarchived \"${task.title}\""))
    }
  }

  fun deleteTask(task: TaskEntity, preserveSubtasks: Boolean) {
    viewModelScope.launch {
      plannerRepository.deleteTaskWithSubtaskHandling(task, preserveSubtasks)
      _events.emit(
        TodoEvent.Message(
          if (preserveSubtasks) "Deleted parent task and kept subtasks" else "Deleted \"${task.title}\""
        )
      )
    }
  }

  fun bulkArchiveSelected() {
    val ids = selectedIdsFlow.value.toList()
    if (ids.isEmpty()) return
    viewModelScope.launch {
      plannerRepository.bulkArchiveTasks(ids)
      selectedIdsFlow.value = emptySet()
      _events.emit(TodoEvent.Message("Archived ${ids.size} task(s)"))
    }
  }

  fun bulkDeleteSelected() {
    val ids = selectedIdsFlow.value.toList()
    if (ids.isEmpty()) return
    viewModelScope.launch {
      plannerRepository.bulkDeleteTasks(ids)
      selectedIdsFlow.value = emptySet()
      _events.emit(TodoEvent.Message("Deleted ${ids.size} task(s)"))
    }
  }

  private data class FilterParams(
    val viewFilter: TodoViewFilter,
    val priorityFilter: TaskPriority?,
    val categoryFilter: String?,
    val onlyOverdue: Boolean,
    val sortOrder: TodoSortOrder,
  )
}
