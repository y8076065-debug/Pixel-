package com.example.ui.task

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.data.local.GoalDao
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ClassificationEntity
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.SubtaskEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.LittleDaysRepository
import com.example.data.repository.PlannerRepository
import com.example.data.repository.ScheduleMatcher
import com.example.domain.model.ClassificationKind
import com.example.domain.model.RecurrenceType
import com.example.domain.model.TaskPriority
import com.example.domain.model.TimerMode
import com.example.timer.ReminderKind
import com.example.timer.ReminderScheduler
import com.example.ui.navigation.TaskEditorRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TaskEditorUiState(
  val isLoaded: Boolean = false,
  val existingTaskId: Long? = null,
  val title: String = "",
  val description: String = "",
  val notes: String = "",
  val tagsCsv: String = "",
  val priority: TaskPriority = TaskPriority.MEDIUM,
  val targetDurationMinutes: Int = 25,
  val selectedCategoryId: Long = 0L,
  val selectedCategoryName: String = "Learning",
  val selectedClassificationName: String = "Productive",
  val selectedClassificationKind: ClassificationKind = ClassificationKind.PRODUCTIVE,
  val colorHex: String = "#BDA8E8",
  val iconKey: String = "code",
  val isOptional: Boolean = false,
  val isTemplate: Boolean = false,
  val isInboxOnly: Boolean = false,
  val isCompleted: Boolean = false,
  val isArchived: Boolean = false,
  val defaultTimerMode: TimerMode = TimerMode.COUNTDOWN,
  val recurrenceType: RecurrenceType = RecurrenceType.ONE_TIME,
  val scheduledDate: LocalDate = LocalDate.now(),
  val dueDateEpochDay: Long? = null,
  val startDateEpochDay: Long? = null,
  val scheduledStartMinutes: Int? = null,
  val reminderMinutesFromMidnight: Int? = null,
  val linkedGoalId: Long? = null,
  val weekdaysMask: Int = ScheduleMatcher.dayBit(DayOfWeek.MONDAY) or
    ScheduleMatcher.dayBit(DayOfWeek.WEDNESDAY) or
    ScheduleMatcher.dayBit(DayOfWeek.FRIDAY),
  val customDates: Set<Long> = emptySet(),
  val subtasks: List<SubtaskEntity> = emptyList(),
  val categories: List<CategoryEntity> = emptyList(),
  val classifications: List<ClassificationEntity> = emptyList(),
  val goals: List<GoalEntity> = emptyList(),
)

sealed class TaskEditorEvent {
  data class Saved(val message: String) : TaskEditorEvent()
  data object Deleted : TaskEditorEvent()
  data class Error(val message: String) : TaskEditorEvent()
}

@HiltViewModel
class TaskEditorViewModel
@Inject
constructor(
  savedStateHandle: SavedStateHandle,
  private val repository: LittleDaysRepository,
  private val plannerRepository: PlannerRepository,
  private val goalDao: GoalDao,
  private val preferencesRepository: UserPreferencesRepository,
  private val reminderScheduler: ReminderScheduler,
) : ViewModel() {

  private val route = savedStateHandle.toRoute<TaskEditorRoute>()
  private val targetDateInitial =
    if (route.targetEpochDay > 0L) LocalDate.ofEpochDay(route.targetEpochDay) else LocalDate.now()

  private val _state =
    MutableStateFlow(
      TaskEditorUiState(
        scheduledDate = targetDateInitial,
        isTemplate = route.asTemplate,
      )
    )
  val uiState: StateFlow<TaskEditorUiState> = _state.asStateFlow()

  private val _events = MutableSharedFlow<TaskEditorEvent>()
  val events = _events.asSharedFlow()

  init {
    viewModelScope.launch {
      repository.ensureSeeded()
      val prefs = preferencesRepository.preferences.first()
      val cats = repository.observeCategories().first()
      val classes = repository.observeClassifications().first()
      val goals = goalDao.observeActive().first()

      if (route.taskId > 0L) {
        val task = plannerRepository.getTaskById(route.taskId)
        val subs = if (task != null) plannerRepository.getSubtasksForTask(task.id) else emptyList()
        if (task != null) {
          _state.update {
            it.copy(
              isLoaded = true,
              existingTaskId = task.id,
              title = task.title,
              description = task.description,
              notes = task.notes,
              tagsCsv = task.tagsCsv,
              priority = task.priority,
              targetDurationMinutes = task.targetDurationMinutes,
              selectedCategoryId = task.categoryId,
              selectedCategoryName = task.categoryNameSnapshot,
              selectedClassificationName = task.classificationName,
              selectedClassificationKind = task.classificationKind,
              colorHex = task.colorHex,
              iconKey = task.iconKey,
              isOptional = task.isOptional,
              isTemplate = task.isTemplate,
              isInboxOnly = task.isInboxOnly,
              isCompleted = task.isCompleted,
              isArchived = task.isArchived,
              defaultTimerMode = task.defaultTimerMode,
              recurrenceType = task.recurrenceType,
              scheduledDate =
                task.scheduledDateEpochDay?.let { d -> LocalDate.ofEpochDay(d) }
                  ?: targetDateInitial,
              dueDateEpochDay = task.dueDateEpochDay,
              startDateEpochDay = task.startDateEpochDay,
              scheduledStartMinutes = task.scheduledStartMinutes,
              reminderMinutesFromMidnight = task.reminderMinutesFromMidnight,
              linkedGoalId = task.linkedGoalId,
              weekdaysMask =
                if (task.weekdaysMask != 0) task.weekdaysMask
                else it.weekdaysMask,
              customDates = ScheduleMatcher.parseCustomDates(task.customDatesCsv),
              subtasks = subs,
              categories = cats,
              classifications = classes,
              goals = goals,
            )
          }
        }
      } else {
        val defaultCat = cats.firstOrNull()
        _state.update {
          it.copy(
            isLoaded = true,
            targetDurationMinutes = prefs.defaultTaskDurationMinutes,
            defaultTimerMode = prefs.defaultTimerMode,
            selectedCategoryId = defaultCat?.id ?: 0L,
            selectedCategoryName = defaultCat?.name ?: "Learning",
            selectedClassificationName = defaultCat?.defaultClassificationName ?: "Productive",
            selectedClassificationKind =
              defaultCat?.defaultClassificationKind ?: ClassificationKind.PRODUCTIVE,
            colorHex = defaultCat?.colorHex ?: "#BDA8E8",
            iconKey = defaultCat?.iconKey ?: "code",
            categories = cats,
            classifications = classes,
            goals = goals,
            customDates = setOf(targetDateInitial.toEpochDay()),
          )
        }
      }

      combine(
        repository.observeCategories(),
        repository.observeClassifications(),
        goalDao.observeActive(),
      ) { c, cl, g -> Triple(c, cl, g) }
        .collect { (c, cl, g) ->
          _state.update { it.copy(categories = c, classifications = cl, goals = g) }
        }
    }
  }

  fun updateTitle(v: String) = _state.update { it.copy(title = v) }
  fun updateDescription(v: String) = _state.update { it.copy(description = v) }
  fun updateNotes(v: String) = _state.update { it.copy(notes = v) }
  fun updateTagsCsv(v: String) = _state.update { it.copy(tagsCsv = v) }
  fun selectPriority(p: TaskPriority) = _state.update { it.copy(priority = p) }
  fun updateDuration(mins: Int) =
    _state.update { it.copy(targetDurationMinutes = mins.coerceIn(5, 480)) }

  fun selectCategory(cat: CategoryEntity) {
    _state.update {
      it.copy(
        selectedCategoryId = cat.id,
        selectedCategoryName = cat.name,
        selectedClassificationName = cat.defaultClassificationName,
        selectedClassificationKind = cat.defaultClassificationKind,
        colorHex = cat.colorHex,
        iconKey = cat.iconKey,
      )
    }
  }

  fun selectClassification(cls: ClassificationEntity) {
    _state.update {
      it.copy(
        selectedClassificationName = cls.name,
        selectedClassificationKind = cls.kind,
      )
    }
  }

  fun selectColor(hex: String) = _state.update { it.copy(colorHex = hex) }
  fun selectIcon(key: String) = _state.update { it.copy(iconKey = key) }
  fun toggleOptional(v: Boolean) = _state.update { it.copy(isOptional = v) }
  fun toggleTemplate(v: Boolean) = _state.update { it.copy(isTemplate = v) }
  fun toggleInboxOnly(v: Boolean) = _state.update { it.copy(isInboxOnly = v) }
  fun selectTimerMode(mode: TimerMode) = _state.update { it.copy(defaultTimerMode = mode) }
  fun selectRecurrence(type: RecurrenceType) = _state.update { it.copy(recurrenceType = type) }
  fun selectScheduledDate(date: LocalDate) = _state.update { it.copy(scheduledDate = date) }
  fun selectDueDate(epochDay: Long?) = _state.update { it.copy(dueDateEpochDay = epochDay) }
  fun selectStartDate(epochDay: Long?) = _state.update { it.copy(startDateEpochDay = epochDay) }
  fun selectScheduledStartMinutes(mins: Int?) = _state.update { it.copy(scheduledStartMinutes = mins) }
  fun selectReminderMinutes(mins: Int?) = _state.update { it.copy(reminderMinutesFromMidnight = mins) }
  fun selectLinkedGoal(goalId: Long?) = _state.update { it.copy(linkedGoalId = goalId) }

  fun addSubtaskDraft(title: String) {
    val clean = title.trim()
    if (clean.isBlank()) return
    _state.update { s ->
      s.copy(
        subtasks =
          s.subtasks +
            SubtaskEntity(
              taskId = s.existingTaskId ?: 0L,
              title = clean,
              sortOrder = s.subtasks.size,
            )
      )
    }
  }

  fun toggleSubtaskDraft(index: Int) {
    _state.update { s ->
      s.copy(
        subtasks =
          s.subtasks.mapIndexed { i, sub ->
            if (i == index) sub.copy(isCompleted = !sub.isCompleted) else sub
          }
      )
    }
  }

  fun removeSubtaskDraft(index: Int) {
    _state.update { s ->
      s.copy(subtasks = s.subtasks.filterIndexed { i, _ -> i != index })
    }
  }

  fun toggleWeekday(day: DayOfWeek) {
    _state.update { s ->
      val bit = ScheduleMatcher.dayBit(day)
      val next = s.weekdaysMask xor bit
      s.copy(weekdaysMask = if (next == 0) bit else next)
    }
  }

  fun toggleCustomDate(date: LocalDate) {
    _state.update { s ->
      val epoch = date.toEpochDay()
      val next = if (epoch in s.customDates) s.customDates - epoch else s.customDates + epoch
      s.copy(customDates = next)
    }
  }

  fun createCustomCategory(
    name: String,
    colorHex: String,
    iconKey: String,
    classification: ClassificationEntity,
  ) {
    if (name.isBlank()) return
    viewModelScope.launch {
      val cat =
        CategoryEntity(
          name = name.trim(),
          colorHex = colorHex,
          iconKey = iconKey,
          defaultClassificationName = classification.name,
          defaultClassificationKind = classification.kind,
          isDefault = false,
          sortOrder = _state.value.categories.size,
        )
      val newId = repository.saveCategory(cat)
      _state.update {
        it.copy(
          selectedCategoryId = newId,
          selectedCategoryName = cat.name,
          selectedClassificationName = cat.defaultClassificationName,
          selectedClassificationKind = cat.defaultClassificationKind,
          colorHex = cat.colorHex,
          iconKey = cat.iconKey,
        )
      }
    }
  }

  fun createCustomClassification(name: String, kind: ClassificationKind) {
    if (name.isBlank()) return
    viewModelScope.launch {
      repository.saveClassification(name.trim(), kind)
      _state.update {
        it.copy(
          selectedClassificationName = name.trim(),
          selectedClassificationKind = kind,
        )
      }
    }
  }

  fun save() {
    val s = _state.value
    if (s.title.isBlank()) {
      viewModelScope.launch { _events.emit(TaskEditorEvent.Error("Please enter an activity name.")) }
      return
    }
    viewModelScope.launch {
      val task =
        TaskEntity(
          id = s.existingTaskId ?: 0L,
          title = s.title.trim(),
          description = s.description.trim(),
          categoryId = s.selectedCategoryId,
          categoryNameSnapshot = s.selectedCategoryName,
          classificationName = s.selectedClassificationName,
          classificationKind = s.selectedClassificationKind,
          targetDurationMinutes = s.targetDurationMinutes,
          colorHex = s.colorHex,
          iconKey = s.iconKey,
          isOptional = s.isOptional,
          recurrenceType = s.recurrenceType,
          scheduledDateEpochDay = if (s.isInboxOnly) null else s.scheduledDate.toEpochDay(),
          weekdaysMask = s.weekdaysMask,
          customDatesCsv =
            ScheduleMatcher.formatCustomDates(
              s.customDates.ifEmpty { setOf(s.scheduledDate.toEpochDay()) }
            ),
          isTemplate = s.isTemplate,
          defaultTimerMode = s.defaultTimerMode,
          priority = s.priority,
          dueDateEpochDay = s.dueDateEpochDay,
          startDateEpochDay = s.startDateEpochDay,
          tagsCsv = s.tagsCsv.trim(),
          notes = s.notes.trim(),
          isCompleted = s.isCompleted,
          isArchived = s.isArchived,
          linkedGoalId = s.linkedGoalId,
          isInboxOnly = s.isInboxOnly,
          reminderMinutesFromMidnight = s.reminderMinutesFromMidnight,
          scheduledStartMinutes = s.scheduledStartMinutes,
        )
      val savedId = plannerRepository.saveTaskWithSubtasks(task, s.subtasks, s.scheduledDate)
      if (!s.isTemplate && s.reminderMinutesFromMidnight != null) {
        reminderScheduler.scheduleReminder(
          kind = ReminderKind.TASK,
          recordId = savedId,
          title = task.title,
          body = "Gentle reminder for \"${task.title}\"",
          targetDate = s.dueDateEpochDay?.let { LocalDate.ofEpochDay(it) } ?: s.scheduledDate,
          minutesFromMidnight = s.reminderMinutesFromMidnight,
        )
      } else {
        reminderScheduler.cancelReminder(ReminderKind.TASK, savedId)
      }
      _events.emit(
        TaskEditorEvent.Saved(
          if (s.isTemplate) "Saved template \"${task.title}\"" else "Saved \"${task.title}\""
        )
      )
    }
  }

  fun duplicate() {
    val s = _state.value
    if (s.title.isBlank()) return
    viewModelScope.launch {
      val task =
        TaskEntity(
          id = 0L,
          title = "${s.title.trim()} (Copy)",
          description = s.description.trim(),
          notes = s.notes.trim(),
          tagsCsv = s.tagsCsv.trim(),
          priority = s.priority,
          categoryId = s.selectedCategoryId,
          categoryNameSnapshot = s.selectedCategoryName,
          classificationName = s.selectedClassificationName,
          classificationKind = s.selectedClassificationKind,
          targetDurationMinutes = s.targetDurationMinutes,
          colorHex = s.colorHex,
          iconKey = s.iconKey,
          isOptional = s.isOptional,
          recurrenceType = s.recurrenceType,
          scheduledDateEpochDay = s.scheduledDate.toEpochDay(),
          dueDateEpochDay = s.dueDateEpochDay,
          weekdaysMask = s.weekdaysMask,
          customDatesCsv = ScheduleMatcher.formatCustomDates(s.customDates),
          isTemplate = s.isTemplate,
          defaultTimerMode = s.defaultTimerMode,
          linkedGoalId = s.linkedGoalId,
          scheduledStartMinutes = s.scheduledStartMinutes,
        )
      plannerRepository.saveTaskWithSubtasks(task, s.subtasks, s.scheduledDate)
      _events.emit(TaskEditorEvent.Saved("Duplicated \"${s.title.trim()}\""))
    }
  }

  fun archiveTask() {
    val id = _state.value.existingTaskId ?: return
    viewModelScope.launch {
      val existing = plannerRepository.getTaskById(id) ?: return@launch
      plannerRepository.archiveTask(existing, true)
      reminderScheduler.cancelReminder(ReminderKind.TASK, id)
      _events.emit(TaskEditorEvent.Saved("Archived \"${existing.title}\""))
    }
  }

  fun deleteTask(preserveSubtasksAsStandalone: Boolean = false) {
    val id = _state.value.existingTaskId ?: return
    viewModelScope.launch {
      val existing = plannerRepository.getTaskById(id) ?: return@launch
      plannerRepository.deleteTaskWithSubtaskHandling(existing, preserveSubtasksAsStandalone)
      reminderScheduler.cancelReminder(ReminderKind.TASK, id)
      _events.emit(TaskEditorEvent.Deleted)
    }
  }
}
