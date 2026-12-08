package com.example.ui.task

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ClassificationEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.LittleDaysRepository
import com.example.data.repository.ScheduleMatcher
import com.example.domain.model.ClassificationKind
import com.example.domain.model.RecurrenceType
import com.example.domain.model.TimerMode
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
  val targetDurationMinutes: Int = 25,
  val selectedCategoryId: Long = 0L,
  val selectedCategoryName: String = "Learning",
  val selectedClassificationName: String = "Productive",
  val selectedClassificationKind: ClassificationKind = ClassificationKind.PRODUCTIVE,
  val colorHex: String = "#BDA8E8",
  val iconKey: String = "code",
  val isOptional: Boolean = false,
  val isTemplate: Boolean = false,
  val defaultTimerMode: TimerMode = TimerMode.COUNTDOWN,
  val recurrenceType: RecurrenceType = RecurrenceType.ONE_TIME,
  val scheduledDate: LocalDate = LocalDate.now(),
  val weekdaysMask: Int = ScheduleMatcher.dayBit(DayOfWeek.MONDAY) or
    ScheduleMatcher.dayBit(DayOfWeek.WEDNESDAY) or
    ScheduleMatcher.dayBit(DayOfWeek.FRIDAY),
  val customDates: Set<Long> = emptySet(),
  val categories: List<CategoryEntity> = emptyList(),
  val classifications: List<ClassificationEntity> = emptyList(),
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
  private val preferencesRepository: UserPreferencesRepository,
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

      if (route.taskId > 0L) {
        val task = repository.observeActiveTasks().first().firstOrNull { it.id == route.taskId }
          ?: repository.observeTemplates().first().firstOrNull { it.id == route.taskId }
        if (task != null) {
          _state.update {
            it.copy(
              isLoaded = true,
              existingTaskId = task.id,
              title = task.title,
              description = task.description,
              targetDurationMinutes = task.targetDurationMinutes,
              selectedCategoryId = task.categoryId,
              selectedCategoryName = task.categoryNameSnapshot,
              selectedClassificationName = task.classificationName,
              selectedClassificationKind = task.classificationKind,
              colorHex = task.colorHex,
              iconKey = task.iconKey,
              isOptional = task.isOptional,
              isTemplate = task.isTemplate,
              defaultTimerMode = task.defaultTimerMode,
              recurrenceType = task.recurrenceType,
              scheduledDate =
                task.scheduledDateEpochDay?.let { d -> LocalDate.ofEpochDay(d) }
                  ?: targetDateInitial,
              weekdaysMask =
                if (task.weekdaysMask != 0) task.weekdaysMask
                else it.weekdaysMask,
              customDates = ScheduleMatcher.parseCustomDates(task.customDatesCsv),
              categories = cats,
              classifications = classes,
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
            customDates = setOf(targetDateInitial.toEpochDay()),
          )
        }
      }

      // Keep categories & classifications reactive as user adds custom ones
      combine(repository.observeCategories(), repository.observeClassifications()) { c, cl -> c to cl }
        .collect { (c, cl) ->
          _state.update { it.copy(categories = c, classifications = cl) }
        }
    }
  }

  fun updateTitle(v: String) = _state.update { it.copy(title = v) }
  fun updateDescription(v: String) = _state.update { it.copy(description = v) }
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
  fun selectTimerMode(mode: TimerMode) = _state.update { it.copy(defaultTimerMode = mode) }
  fun selectRecurrence(type: RecurrenceType) = _state.update { it.copy(recurrenceType = type) }
  fun selectScheduledDate(date: LocalDate) = _state.update { it.copy(scheduledDate = date) }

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
          scheduledDateEpochDay = s.scheduledDate.toEpochDay(),
          weekdaysMask = s.weekdaysMask,
          customDatesCsv =
            ScheduleMatcher.formatCustomDates(
              s.customDates.ifEmpty { setOf(s.scheduledDate.toEpochDay()) }
            ),
          isTemplate = s.isTemplate,
          defaultTimerMode = s.defaultTimerMode,
        )
      repository.saveTask(task, s.scheduledDate)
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
          weekdaysMask = s.weekdaysMask,
          customDatesCsv = ScheduleMatcher.formatCustomDates(s.customDates),
          isTemplate = s.isTemplate,
          defaultTimerMode = s.defaultTimerMode,
        )
      repository.saveTask(task, s.scheduledDate)
      _events.emit(TaskEditorEvent.Saved("Duplicated \"${s.title.trim()}\""))
    }
  }

  fun deleteTask() {
    val id = _state.value.existingTaskId ?: return
    viewModelScope.launch {
      repository.deleteTask(
        TaskEntity(
          id = id,
          title = _state.value.title,
          categoryId = _state.value.selectedCategoryId,
          categoryNameSnapshot = _state.value.selectedCategoryName,
          classificationName = _state.value.selectedClassificationName,
          classificationKind = _state.value.selectedClassificationKind,
          targetDurationMinutes = _state.value.targetDurationMinutes,
          colorHex = _state.value.colorHex,
          iconKey = _state.value.iconKey,
        )
      )
      _events.emit(TaskEditorEvent.Deleted)
    }
  }
}
