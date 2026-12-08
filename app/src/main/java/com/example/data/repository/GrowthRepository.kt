package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.CategoryDao
import com.example.data.local.CountdownDao
import com.example.data.local.GoalDao
import com.example.data.local.GoalMilestoneDao
import com.example.data.local.GoalProgressLogDao
import com.example.data.local.HabitDao
import com.example.data.local.LittleDaysDatabase
import com.example.data.local.MoodEnergyDao
import com.example.data.local.RoutineDao
import com.example.data.local.RoutineSessionDao
import com.example.data.local.RoutineStepDao
import com.example.data.local.TaskDao
import com.example.data.local.TimerSessionDao
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.CountdownEntity
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.GoalMilestoneEntity
import com.example.data.local.entity.GoalProgressLogEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.MoodEnergyEntryEntity
import com.example.data.local.entity.RoutineEntity
import com.example.data.local.entity.RoutineSessionEntity
import com.example.data.local.entity.RoutineStepEntity
import com.example.data.local.entity.TaskEntity
import com.example.domain.model.GoalStatus
import com.example.domain.model.GoalType
import com.example.domain.model.MoodCheckInLabel
import com.example.domain.model.RoutineTemplateKind
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Singleton
class GrowthRepository
@Inject
constructor(
  private val database: LittleDaysDatabase,
  private val goalDao: GoalDao,
  private val goalMilestoneDao: GoalMilestoneDao,
  private val goalProgressLogDao: GoalProgressLogDao,
  private val taskDao: TaskDao,
  private val habitDao: HabitDao,
  private val timerSessionDao: TimerSessionDao,
  private val countdownDao: CountdownDao,
  private val moodEnergyDao: MoodEnergyDao,
  private val routineDao: RoutineDao,
  private val routineStepDao: RoutineStepDao,
  private val routineSessionDao: RoutineSessionDao,
  private val categoryDao: CategoryDao,
  private val json: Json,
) {

  // Goals (F8)
  fun observeActiveGoals(): Flow<List<GoalEntity>> = goalDao.observeActive()

  fun observeAllGoals(): Flow<List<GoalEntity>> = goalDao.observeAll()

  fun observeAllMilestones(): Flow<List<GoalMilestoneEntity>> = goalMilestoneDao.observeAll()

  fun observeAllGoalLogs(): Flow<List<GoalProgressLogEntity>> = goalProgressLogDao.observeAll()

  fun observeActiveTasks(): Flow<List<TaskEntity>> = taskDao.observeActiveTasks()

  fun observeActiveHabits(): Flow<List<HabitEntity>> = habitDao.observeActive()

  fun observeCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()

  suspend fun createGoal(
    title: String,
    description: String,
    goalType: GoalType,
    targetValue: Double,
    unitLabel: String,
    deadlineEpochDay: Long?,
    categoryId: Long,
    categoryNameSnapshot: String,
    colorHex: String,
    iconKey: String,
    milestoneTitles: List<String> = emptyList(),
  ): Long {
    val cleanTarget =
      if (goalType == GoalType.MILESTONE) {
        milestoneTitles.count { it.isNotBlank() }.coerceAtLeast(1).toDouble()
      } else {
        targetValue.coerceAtLeast(1.0)
      }
    return database.withTransaction {
      val goalId =
        goalDao.insert(
          GoalEntity(
            title = title.trim(),
            description = description.trim(),
            goalType = goalType,
            targetValue = cleanTarget,
            currentValue = 0.0,
            unitLabel = if (goalType == GoalType.MILESTONE) "milestones" else unitLabel.ifBlank { "units" },
            deadlineEpochDay = deadlineEpochDay,
            categoryId = categoryId,
            categoryNameSnapshot = categoryNameSnapshot,
            colorHex = colorHex,
            iconKey = iconKey,
          )
        )
      if (goalType == GoalType.MILESTONE) {
        milestoneTitles.map { it.trim() }.filter { it.isNotBlank() }.forEachIndexed { idx, mTitle ->
          goalMilestoneDao.insert(
            GoalMilestoneEntity(
              goalId = goalId,
              title = mTitle,
              isCompleted = false,
              sortOrder = idx,
            )
          )
        }
      }
      goalId
    }
  }

  suspend fun editGoalTargetPreserveHistory(
    goalId: Long,
    title: String,
    description: String,
    newTargetValue: Double,
    unitLabel: String,
    deadlineEpochDay: Long?,
    colorHex: String,
    iconKey: String,
  ) {
    val existing = goalDao.getById(goalId) ?: return
    val safeTarget = newTargetValue.coerceAtLeast(1.0)
    val nextStatus =
      when {
        existing.status == GoalStatus.ARCHIVED -> GoalStatus.ARCHIVED
        existing.currentValue >= safeTarget -> GoalStatus.COMPLETED
        else -> GoalStatus.ACTIVE
      }
    goalDao.update(
      existing.copy(
        title = title.trim(),
        description = description.trim(),
        targetValue = safeTarget,
        unitLabel = unitLabel.ifBlank { existing.unitLabel },
        deadlineEpochDay = deadlineEpochDay,
        colorHex = colorHex,
        iconKey = iconKey,
        status = nextStatus,
        updatedAtMillis = System.currentTimeMillis(),
      )
    )
  }

  suspend fun updateNumericProgress(goalId: Long, delta: Double, note: String = "") {
    database.withTransaction {
      val goal = goalDao.getById(goalId) ?: return@withTransaction
      val nextValue = (goal.currentValue + delta).coerceAtLeast(0.0)
      val nextStatus =
        when {
          goal.status == GoalStatus.ARCHIVED -> GoalStatus.ARCHIVED
          nextValue >= goal.targetValue -> GoalStatus.COMPLETED
          else -> GoalStatus.ACTIVE
        }
      goalDao.update(
        goal.copy(
          currentValue = nextValue,
          status = nextStatus,
          updatedAtMillis = System.currentTimeMillis(),
        )
      )
      goalProgressLogDao.insert(
        GoalProgressLogEntity(
          goalId = goalId,
          dateEpochDay = LocalDate.now().toEpochDay(),
          deltaValue = delta,
          resultingValue = nextValue,
          note = note.trim(),
        )
      )
    }
  }

  suspend fun addMilestone(goalId: Long, title: String) {
    val trimmed = title.trim()
    if (trimmed.isBlank()) return
    database.withTransaction {
      val goal = goalDao.getById(goalId) ?: return@withTransaction
      val existing = goalMilestoneDao.getForGoal(goalId)
      goalMilestoneDao.insert(
        GoalMilestoneEntity(
          goalId = goalId,
          title = trimmed,
          isCompleted = false,
          sortOrder = existing.size,
        )
      )
      recalcMilestoneGoalLocked(goal)
    }
  }

  suspend fun toggleMilestone(milestone: GoalMilestoneEntity) {
    database.withTransaction {
      val now = System.currentTimeMillis()
      val updated =
        milestone.copy(
          isCompleted = !milestone.isCompleted,
          completedAtMillis = if (!milestone.isCompleted) now else null,
        )
      goalMilestoneDao.update(updated)
      val goal = goalDao.getById(milestone.goalId) ?: return@withTransaction
      recalcMilestoneGoalLocked(goal)
      goalProgressLogDao.insert(
        GoalProgressLogEntity(
          goalId = milestone.goalId,
          dateEpochDay = LocalDate.now().toEpochDay(),
          deltaValue = if (updated.isCompleted) 1.0 else -1.0,
          resultingValue = goalMilestoneDao.getForGoal(goal.id).count { it.isCompleted }.toDouble(),
          note = "${if (updated.isCompleted) "Completed" else "Reopened"}: ${milestone.title}",
        )
      )
    }
  }

  private suspend fun recalcMilestoneGoalLocked(goal: GoalEntity) {
    val all = goalMilestoneDao.getForGoal(goal.id)
    val completed = all.count { it.isCompleted }.toDouble()
    val target = all.size.coerceAtLeast(1).toDouble()
    val nextStatus =
      when {
        goal.status == GoalStatus.ARCHIVED -> GoalStatus.ARCHIVED
        all.isNotEmpty() && completed >= target -> GoalStatus.COMPLETED
        else -> GoalStatus.ACTIVE
      }
    goalDao.update(
      goal.copy(
        currentValue = completed,
        targetValue = target,
        status = nextStatus,
        updatedAtMillis = System.currentTimeMillis(),
      )
    )
  }

  suspend fun archiveGoal(goalId: Long, archived: Boolean) {
    val existing = goalDao.getById(goalId) ?: return
    val restoredStatus =
      if (archived) GoalStatus.ARCHIVED
      else if (existing.currentValue >= existing.targetValue) GoalStatus.COMPLETED else GoalStatus.ACTIVE
    goalDao.update(
      existing.copy(status = restoredStatus, updatedAtMillis = System.currentTimeMillis())
    )
  }

  /**
   * Unlinks linked tasks, habits, and timer sessions without deleting them!
   */
  suspend fun deleteGoalSafely(goalId: Long) {
    database.withTransaction {
      taskDao.unlinkGoal(goalId)
      habitDao.unlinkGoal(goalId)
      timerSessionDao.unlinkGoal(goalId)
      goalMilestoneDao.deleteForGoal(goalId)
      goalProgressLogDao.deleteForGoal(goalId)
      goalDao.deleteById(goalId)
    }
  }

  // Routines (F16)
  fun observeActiveRoutines(): Flow<List<RoutineEntity>> = routineDao.observeActive()

  fun observeAllRoutineSteps(): Flow<List<RoutineStepEntity>> = routineStepDao.observeAll()

  fun observeRoutineSessions(): Flow<List<RoutineSessionEntity>> = routineSessionDao.observeAll()

  suspend fun ensureRoutinesSeeded() {
    if (routineDao.count() > 0) return
    database.withTransaction {
      if (routineDao.count() > 0) return@withTransaction
      val morningId =
        routineDao.insert(
          RoutineEntity(
            title = "Morning Reset",
            description = "Gentle grounding ritual to begin the day",
            templateKind = RoutineTemplateKind.MORNING,
            colorHex = "#F3D49B",
            iconKey = "sun",
            isStarterTemplate = true,
            sortOrder = 0,
          )
        )
      listOf(
          RoutineStepEntity(routineId = morningId, title = "Hydrate & stretch gently", durationMinutes = 5, sortOrder = 0),
          RoutineStepEntity(routineId = morningId, title = "Review Today's 3 priorities", durationMinutes = 5, sortOrder = 1),
          RoutineStepEntity(routineId = morningId, title = "Quiet breath or journaling", durationMinutes = 5, sortOrder = 2),
        )
        .forEach { routineStepDao.insert(it) }

      val eveningId =
        routineDao.insert(
          RoutineEntity(
            title = "Evening Wind-Down",
            description = "Close open loops and rest peacefully",
            templateKind = RoutineTemplateKind.EVENING,
            colorHex = "#BDA8E8",
            iconKey = "moon",
            isStarterTemplate = true,
            sortOrder = 1,
          )
        )
      listOf(
          RoutineStepEntity(routineId = eveningId, title = "Clear desk & tomorrow's shortlist", durationMinutes = 5, sortOrder = 0),
          RoutineStepEntity(routineId = eveningId, title = "One calm gratitude line", durationMinutes = 5, sortOrder = 1),
          RoutineStepEntity(routineId = eveningId, title = "Screen-free wind-down", durationMinutes = 10, sortOrder = 2, isOptional = true),
        )
        .forEach { routineStepDao.insert(it) }
    }
  }

  suspend fun saveRoutineWithSteps(
    routineId: Long?,
    title: String,
    description: String,
    templateKind: RoutineTemplateKind,
    colorHex: String,
    iconKey: String,
    reminderMinutesFromMidnight: Int?,
    steps: List<Pair<String, Int>>,
  ): Long {
    return database.withTransaction {
      val id =
        if (routineId == null || routineId <= 0L) {
          routineDao.insert(
            RoutineEntity(
              title = title.trim(),
              description = description.trim(),
              templateKind = templateKind,
              colorHex = colorHex,
              iconKey = iconKey,
              reminderMinutesFromMidnight = reminderMinutesFromMidnight,
              isStarterTemplate = false,
            )
          )
        } else {
          val existing = routineDao.getById(routineId)
          routineDao.insert(
            (existing ?: RoutineEntity(title = title.trim())).copy(
              id = routineId,
              title = title.trim(),
              description = description.trim(),
              templateKind = templateKind,
              colorHex = colorHex,
              iconKey = iconKey,
              reminderMinutesFromMidnight = reminderMinutesFromMidnight,
            )
          )
          routineStepDao.deleteForRoutine(routineId)
          routineId
        }
      steps
        .filter { it.first.isNotBlank() }
        .forEachIndexed { idx, (stepTitle, mins) ->
          routineStepDao.insert(
            RoutineStepEntity(
              routineId = id,
              title = stepTitle.trim(),
              durationMinutes = mins.coerceIn(1, 180),
              sortOrder = idx,
            )
          )
        }
      id
    }
  }

  suspend fun duplicateRoutine(sourceRoutineId: Long, customSuffix: String = " (Copy)"): Long {
    return database.withTransaction {
      val source = routineDao.getById(sourceRoutineId) ?: return@withTransaction -1L
      val steps = routineStepDao.getForRoutine(sourceRoutineId)
      val newId =
        routineDao.insert(
          source.copy(
            id = 0,
            title = source.title + customSuffix,
            isStarterTemplate = false,
            createdAtMillis = System.currentTimeMillis(),
          )
        )
      steps.forEachIndexed { idx, step ->
        routineStepDao.insert(
          step.copy(id = 0, routineId = newId, sortOrder = idx)
        )
      }
      newId
    }
  }

  suspend fun deleteRoutine(routineId: Long) {
    database.withTransaction {
      routineStepDao.deleteForRoutine(routineId)
      routineDao.deleteById(routineId)
    }
  }

  suspend fun recordRoutineCompletion(
    routine: RoutineEntity,
    completedStepTitles: List<String>,
    totalStepsCount: Int,
    totalActiveSeconds: Long,
    startedAtMillis: Long,
  ): Long {
    val snapshotJson = json.encodeToString(completedStepTitles)
    return routineSessionDao.insert(
      RoutineSessionEntity(
        routineId = routine.id,
        routineTitleSnapshot = routine.title,
        dateEpochDay = LocalDate.now().toEpochDay(),
        completedStepsCount = completedStepTitles.size,
        totalStepsCount = totalStepsCount,
        completedStepTitlesJson = snapshotJson,
        totalActiveSeconds = totalActiveSeconds.coerceAtLeast(0L),
        startedAtMillis = startedAtMillis,
        finishedAtMillis = System.currentTimeMillis(),
      )
    )
  }

  // Countdowns (F9)
  fun observeActiveCountdowns(): Flow<List<CountdownEntity>> = countdownDao.observeActive()

  fun observeAllCountdowns(): Flow<List<CountdownEntity>> = countdownDao.observeAll()

  suspend fun saveCountdown(countdown: CountdownEntity): Long {
    return countdownDao.insert(countdown.copy(title = countdown.title.trim(), subtitle = countdown.subtitle.trim()))
  }

  suspend fun toggleCountdownPin(countdown: CountdownEntity) {
    countdownDao.update(countdown.copy(isPinnedOnHome = !countdown.isPinnedOnHome))
  }

  suspend fun archiveCountdown(countdown: CountdownEntity, archived: Boolean) {
    countdownDao.update(countdown.copy(isArchived = archived))
  }

  suspend fun deleteCountdown(id: Long) {
    countdownDao.deleteById(id)
  }

  // Mood & Energy (F13)
  fun observeMoodEntries(): Flow<List<MoodEnergyEntryEntity>> = moodEnergyDao.observeAll()

  fun observeMoodEntriesForDate(epochDay: Long): Flow<List<MoodEnergyEntryEntity>> =
    moodEnergyDao.observeForDate(epochDay)

  suspend fun addMoodEntry(
    moodScore: Int,
    energyScore: Int,
    moodLabel: MoodCheckInLabel,
    note: String,
    contextTag: String,
    dateEpochDay: Long = LocalDate.now().toEpochDay(),
  ): Long {
    return moodEnergyDao.insert(
      MoodEnergyEntryEntity(
        dateEpochDay = dateEpochDay,
        moodScore = moodScore.coerceIn(1, 5),
        energyScore = energyScore.coerceIn(1, 5),
        moodLabel = moodLabel,
        note = note.trim(),
        contextTag = contextTag.trim(),
      )
    )
  }

  suspend fun deleteMoodEntry(id: Long) {
    moodEnergyDao.deleteById(id)
  }
}
