package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ClassificationEntity
import com.example.data.local.entity.CountdownEntity
import com.example.data.local.entity.DailyPlanEntity
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.HabitCheckInEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.QuoteEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TimelineEntryEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.GrowthRepository
import com.example.data.repository.LittleDaysRepository
import com.example.data.repository.MemoriesRepository
import com.example.data.repository.PlannerRepository
import com.example.domain.model.ClassificationKind
import com.example.domain.model.HabitCheckInStatus
import com.example.domain.model.TimerMode
import com.example.domain.model.UserPreferences
import com.example.timer.ActiveTimerUiState
import com.example.timer.StartSessionResult
import com.example.timer.TimerEngine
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

data class PlanWithTrackedTime(
  val plan: DailyPlanEntity,
  val trackedSeconds: Long,
  val isCurrentlyActive: Boolean,
)

data class HomeHabitUi(
  val habit: HabitEntity,
  val completedToday: Boolean,
)

data class HomeUiState(
  val isLoading: Boolean = true,
  val today: LocalDate = LocalDate.now(),
  val plans: List<PlanWithTrackedTime> = emptyList(),
  val completedSessionsToday: List<TimerSessionEntity> = emptyList(),
  val templates: List<TaskEntity> = emptyList(),
  val categories: List<CategoryEntity> = emptyList(),
  val classifications: List<ClassificationEntity> = emptyList(),
  val activeTimer: ActiveTimerUiState? = null,
  val totalTrackedSecondsToday: Long = 0L,
  val productiveSecondsToday: Long = 0L,
  val leisureSecondsToday: Long = 0L,
  val completedActivitiesCount: Int = 0,
  val totalActivitiesCount: Int = 0,
  val preferences: UserPreferences = UserPreferences(),
  val isReorderMode: Boolean = false,
  val habitsToday: List<HomeHabitUi> = emptyList(),
  val timelineToday: List<TimelineEntryEntity> = emptyList(),
  val activeGoals: List<GoalEntity> = emptyList(),
  val countdowns: List<CountdownEntity> = emptyList(),
  val dailyQuote: QuoteEntity? = null,
) {
  val completionProgress: Float
    get() =
      if (totalActivitiesCount == 0) 0f
      else (completedActivitiesCount.toFloat() / totalActivitiesCount.toFloat()).coerceIn(0f, 1f)
}

sealed class HomeEvent {
  data class ShowMessage(val message: String) : HomeEvent()
  data object OpenTimerScreen : HomeEvent()
  data class AskNotificationPermissionIfFirstTime(val reason: String) : HomeEvent()
}

@HiltViewModel
class HomeViewModel
@Inject
constructor(
  private val repository: LittleDaysRepository,
  private val plannerRepository: PlannerRepository,
  private val growthRepository: GrowthRepository,
  private val memoriesRepository: MemoriesRepository,
  private val timerEngine: TimerEngine,
  private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  private val todayFlow = MutableStateFlow(LocalDate.now())
  private val reorderModeFlow = MutableStateFlow(false)

  private val _events = MutableSharedFlow<HomeEvent>()
  val events = _events.asSharedFlow()

  init {
    refreshToday()
    viewModelScope.launch { memoriesRepository.ensureQuotesSeeded() }
  }

  fun refreshToday() {
    val nowDate = LocalDate.now()
    todayFlow.value = nowDate
    viewModelScope.launch { repository.syncDateChecklist(nowDate) }
  }

  private val coreDataFlow =
    combine(
      repository.observeDailyPlans(LocalDate.now()),
      repository.observeCompletedSessionsForDate(LocalDate.now()),
      repository.observeActiveTasks(),
      repository.observeTemplates(),
      timerEngine.activeTimer,
    ) { plans, sessions, _, templates, activeTimer ->
      Tuple5(plans, sessions, Unit, templates, activeTimer)
    }

  private val lifeOsWidgetsFlow =
    combine(
      plannerRepository.observeActiveHabits(),
      plannerRepository.observeAllHabitCheckIns(),
      plannerRepository.observeTimelineInRange(LocalDate.now(), LocalDate.now()),
      growthRepository.observeActiveGoals(),
      growthRepository.observeActiveCountdowns(),
    ) { habits, checkIns, timeline, goals, countdowns ->
      Tuple5(habits, checkIns, timeline, goals, countdowns)
    }

  private val settingsAndQuotesFlow =
    combine(
      repository.observeCategories(),
      repository.observeClassifications(),
      preferencesRepository.preferences,
      reorderModeFlow,
      memoriesRepository.observeQuotes(),
    ) { cats, classes, prefs, isReorder, quotes ->
      Tuple5(cats, classes, prefs, isReorder, quotes)
    }

  val uiState: StateFlow<HomeUiState> =
    combine(coreDataFlow, lifeOsWidgetsFlow, settingsAndQuotesFlow) { core, lifeOs, meta ->
      val (plans, sessions, _, templates, activeTimer) = core
      val (habits, checkIns, timeline, goals, countdowns) = lifeOs
      val (categories, classifications, prefs, isReorder, quotes) = meta
      val today = todayFlow.value
      val todayEpoch = today.toEpochDay()

      val completedSecondsTotal = sessions.sumOf { it.actualActiveSeconds }
      val activeElapsed = activeTimer?.elapsedSeconds ?: 0L

      val productive =
        sessions
          .filter { it.classificationKind == ClassificationKind.PRODUCTIVE }
          .sumOf { it.actualActiveSeconds } +
          if (activeTimer?.classificationKind == ClassificationKind.PRODUCTIVE) activeElapsed else 0L

      val leisure =
        sessions
          .filter { it.classificationKind == ClassificationKind.LEISURE }
          .sumOf { it.actualActiveSeconds } +
          if (activeTimer?.classificationKind == ClassificationKind.LEISURE) activeElapsed else 0L

      val plansWithTime =
        plans.map { plan ->
          val sessionSum =
            sessions
              .filter {
                (it.dailyPlanId != null && it.dailyPlanId == plan.id) ||
                  (plan.taskId != null && it.taskId == plan.taskId)
              }
              .sumOf { it.actualActiveSeconds }
          val isThisActive =
            activeTimer != null &&
              ((activeTimer.dailyPlanId != null && activeTimer.dailyPlanId == plan.id) ||
                (plan.taskId != null && activeTimer.taskId == plan.taskId))
          val extra = if (isThisActive) activeElapsed else 0L
          PlanWithTrackedTime(
            plan = plan,
            trackedSeconds = sessionSum + extra,
            isCurrentlyActive = isThisActive,
          )
        }

      val todayCheckMap =
        checkIns.filter { it.dateEpochDay == todayEpoch }.associateBy { it.habitId }
      val habitsToday =
        habits.map { h ->
          HomeHabitUi(
            habit = h,
            completedToday = todayCheckMap[h.id]?.status == HabitCheckInStatus.COMPLETED,
          )
        }

      HomeUiState(
        isLoading = false,
        today = today,
        plans = plansWithTime,
        completedSessionsToday = sessions,
        templates = templates,
        categories = categories,
        classifications = classifications,
        activeTimer = activeTimer,
        totalTrackedSecondsToday = completedSecondsTotal + activeElapsed,
        productiveSecondsToday = productive,
        leisureSecondsToday = leisure,
        completedActivitiesCount = plans.count { it.isCompleted },
        totalActivitiesCount = plans.size,
        preferences = prefs,
        isReorderMode = isReorder,
        habitsToday = habitsToday,
        timelineToday = timeline,
        activeGoals = goals,
        countdowns = countdowns,
        dailyQuote =
          memoriesRepository.pickDailyQuote(
            quotes = quotes,
            pinnedId = prefs.featurePreferences.pinnedQuoteId,
            today = today,
          ),
      )
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(isLoading = true),
      )

  fun toggleHabitToday(habit: HabitEntity) {
    viewModelScope.launch { plannerRepository.checkInHabit(habit, uiState.value.today) }
  }

  fun incrementGoalQuick(goalId: Long) {
    viewModelScope.launch { growthRepository.updateNumericProgress(goalId, 1.0, "Home widget +1") }
  }

  fun toggleReorderMode() {
    reorderModeFlow.value = !reorderModeFlow.value
  }

  fun togglePlanCompleted(plan: DailyPlanEntity) {
    viewModelScope.launch { repository.toggleDailyPlanCompleted(plan) }
  }

  fun movePlanUp(index: Int) {
    val currentPlans = uiState.value.plans.map { it.plan }
    if (index > 0) {
      viewModelScope.launch { repository.movePlanOrder(currentPlans, index, index - 1) }
    }
  }

  fun movePlanDown(index: Int) {
    val currentPlans = uiState.value.plans.map { it.plan }
    if (index in 0 until currentPlans.lastIndex) {
      viewModelScope.launch { repository.movePlanOrder(currentPlans, index, index + 1) }
    }
  }

  fun startPlanSession(plan: DailyPlanEntity, mode: TimerMode = plan.defaultTimerMode) {
    viewModelScope.launch {
      if (!uiState.value.preferences.hasSeenNotificationPrompt) {
        _events.emit(HomeEvent.AskNotificationPermissionIfFirstTime("timer"))
      }
      when (val res = timerEngine.startFromDailyPlan(plan, mode)) {
        is StartSessionResult.Started -> _events.emit(HomeEvent.OpenTimerScreen)
        is StartSessionResult.AlreadyActive ->
          _events.emit(
            HomeEvent.ShowMessage("Finish or pause \"${res.activeName}\" before starting another.")
          )
      }
    }
  }

  fun startNextSuggestedSession() {
    val active = uiState.value.activeTimer
    if (active != null) {
      viewModelScope.launch { _events.emit(HomeEvent.OpenTimerScreen) }
      return
    }
    val nextPlan = uiState.value.plans.firstOrNull { !it.plan.isCompleted }?.plan
    if (nextPlan != null) {
      startPlanSession(nextPlan)
    } else {
      viewModelScope.launch {
        _events.emit(HomeEvent.ShowMessage("Add an activity or tap Quick Activity to begin."))
      }
    }
  }

  fun startQuickActivity(
    name: String,
    category: CategoryEntity,
    classification: ClassificationEntity?,
    mode: TimerMode,
    targetMinutes: Int,
  ) {
    if (name.isBlank()) return
    viewModelScope.launch {
      if (!uiState.value.preferences.hasSeenNotificationPrompt) {
        _events.emit(HomeEvent.AskNotificationPermissionIfFirstTime("timer"))
      }
      when (
        val res =
          timerEngine.startQuickActivity(
            name = name,
            categoryName = category.name,
            classificationName = classification?.name ?: category.defaultClassificationName,
            classificationKind = classification?.kind ?: category.defaultClassificationKind,
            colorHex = category.colorHex,
            iconKey = category.iconKey,
            timerMode = mode,
            targetMinutes = targetMinutes,
            date = uiState.value.today,
          )
      ) {
        is StartSessionResult.Started -> _events.emit(HomeEvent.OpenTimerScreen)
        is StartSessionResult.AlreadyActive ->
          _events.emit(
            HomeEvent.ShowMessage("Finish or pause \"${res.activeName}\" before starting another.")
          )
      }
    }
  }

  fun dismissPlanFromToday(plan: DailyPlanEntity) {
    viewModelScope.launch {
      repository.dismissPlanFromDate(plan)
      _events.emit(HomeEvent.ShowMessage("Removed \"${plan.title}\" from today"))
    }
  }

  fun duplicatePlanTask(plan: DailyPlanEntity) {
    viewModelScope.launch {
      val newPlan =
        plan.copy(
          id = 0L,
          taskId = null,
          title = "${plan.title} (Copy)",
          isCompleted = false,
          createdAtMillis = System.currentTimeMillis(),
        )
      repository.addAdHocPlanToDate(newPlan)
      _events.emit(HomeEvent.ShowMessage("Duplicated \"${plan.title}\""))
    }
  }

  fun savePlanAsTemplate(plan: DailyPlanEntity) {
    viewModelScope.launch {
      val task =
        TaskEntity(
          title = plan.title,
          description = plan.description,
          categoryId = plan.categoryId,
          categoryNameSnapshot = plan.categoryName,
          classificationName = plan.classificationName,
          classificationKind = plan.classificationKind,
          targetDurationMinutes = plan.targetDurationMinutes,
          colorHex = plan.colorHex,
          iconKey = plan.iconKey,
          isOptional = plan.isOptional,
          isTemplate = true,
          defaultTimerMode = plan.defaultTimerMode,
        )
      repository.saveAsTemplate(task)
      _events.emit(HomeEvent.ShowMessage("Saved \"${plan.title}\" as a template"))
    }
  }

  fun addTemplateToToday(template: TaskEntity) {
    viewModelScope.launch {
      repository.createTaskFromTemplate(template, uiState.value.today)
      _events.emit(HomeEvent.ShowMessage("Added \"${template.title}\" to today"))
    }
  }

  fun saveQuickSessionAsTemplate(session: TimerSessionEntity) {
    viewModelScope.launch {
      repository.saveQuickActivityAsTemplate(session)
      _events.emit(HomeEvent.ShowMessage("Saved \"${session.activityNameSnapshot}\" as reusable template"))
    }
  }

  fun markNotificationPromptSeen() {
    viewModelScope.launch { preferencesRepository.setNotificationPromptSeen(true) }
  }
}

private data class Tuple5<A, B, C, D, E>(
  val first: A,
  val second: B,
  val third: C,
  val fourth: D,
  val fifth: E,
)
