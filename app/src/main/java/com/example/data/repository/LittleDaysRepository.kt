package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.CategoryDao
import com.example.data.local.ClassificationDao
import com.example.data.local.DailyJournalDao
import com.example.data.local.DailyPlanDao
import com.example.data.local.LittleDaysDatabase
import com.example.data.local.TaskDao
import com.example.data.local.TimerSessionDao
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ClassificationEntity
import com.example.data.local.entity.DailyJournalEntity
import com.example.data.local.entity.DailyPlanEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.domain.model.ClassificationKind
import com.example.domain.model.RecurrenceType
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class LittleDaysRepository
@Inject
constructor(
  private val database: LittleDaysDatabase,
  private val categoryDao: CategoryDao,
  private val classificationDao: ClassificationDao,
  private val taskDao: TaskDao,
  private val dailyPlanDao: DailyPlanDao,
  private val timerSessionDao: TimerSessionDao,
  private val dailyJournalDao: DailyJournalDao,
) {
  private val syncMutex = Mutex()

  suspend fun ensureSeeded() {
    syncMutex.withLock {
      if (classificationDao.count() == 0) {
        classificationDao.insertAll(DefaultSeedData.defaultClassifications)
      }
      if (categoryDao.count() == 0) {
        categoryDao.insertAll(DefaultSeedData.defaultCategories)
      }
    }
  }

  fun observeCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()

  fun observeClassifications(): Flow<List<ClassificationEntity>> = classificationDao.observeAll()

  fun observeActiveTasks(): Flow<List<TaskEntity>> = taskDao.observeActiveTasks()

  fun observeTemplates(): Flow<List<TaskEntity>> = taskDao.observeTemplates()

  fun observeDailyPlans(date: LocalDate): Flow<List<DailyPlanEntity>> =
    dailyPlanDao.observeForDate(date.toEpochDay())

  fun observePlansInRange(start: LocalDate, end: LocalDate): Flow<List<DailyPlanEntity>> =
    dailyPlanDao.observeInRange(start.toEpochDay(), end.toEpochDay())

  fun observeActiveSession(): Flow<TimerSessionEntity?> = timerSessionDao.observeActiveSession()

  fun observeCompletedSessionsForDate(date: LocalDate): Flow<List<TimerSessionEntity>> =
    timerSessionDao.observeCompletedForDate(date.toEpochDay())

  fun observeCompletedSessionsInRange(start: LocalDate, end: LocalDate): Flow<List<TimerSessionEntity>> =
    timerSessionDao.observeCompletedInRange(start.toEpochDay(), end.toEpochDay())

  fun observeAllCompletedSessions(): Flow<List<TimerSessionEntity>> =
    timerSessionDao.observeAllCompleted()

  fun observeJournalForDate(date: LocalDate): Flow<DailyJournalEntity?> =
    dailyJournalDao.observeForDate(date.toEpochDay())

  fun observeAllJournals(): Flow<List<DailyJournalEntity>> = dailyJournalDao.observeAll()

  /**
   * Ensures recurring and scheduled Task definitions for [date] are materialized into
   * DailyPlanEntity rows if not already present (respecting dismissed occurrences).
   */
  suspend fun syncDateChecklist(date: LocalDate) {
    ensureSeeded()
    syncMutex.withLock {
      val epochDay = date.toEpochDay()
      val activeTasks = taskDao.getActiveTasks()
      val existingForDate = dailyPlanDao.getAllIncludingDismissedForDate(epochDay)
      val existingTaskIds = existingForDate.mapNotNull { it.taskId }.toSet()
      var nextSortOrder = (existingForDate.maxOfOrNull { it.sortOrder } ?: -1) + 1

      val toInsert = mutableListOf<DailyPlanEntity>()
      for (task in activeTasks) {
        if (ScheduleMatcher.matchesDate(task, date) && task.id !in existingTaskIds) {
          toInsert.add(
            DailyPlanEntity(
              dateEpochDay = epochDay,
              taskId = task.id,
              title = task.title,
              description = task.description,
              categoryId = task.categoryId,
              categoryName = task.categoryNameSnapshot,
              classificationName = task.classificationName,
              classificationKind = task.classificationKind,
              targetDurationMinutes = task.targetDurationMinutes,
              colorHex = task.colorHex,
              iconKey = task.iconKey,
              isOptional = task.isOptional,
              isCompleted = false,
              isDismissedFromDate = false,
              defaultTimerMode = task.defaultTimerMode,
              sortOrder = nextSortOrder++,
            )
          )
        }
      }
      if (toInsert.isNotEmpty()) {
        dailyPlanDao.insertAll(toInsert)
      }
    }
  }

  suspend fun saveTask(task: TaskEntity, targetDate: LocalDate = LocalDate.now()): Long {
    val isNew = task.id == 0L
    val now = System.currentTimeMillis()
    val toSave =
      task.copy(
        createdAtMillis = if (isNew) now else task.createdAtMillis,
        updatedAtMillis = now,
      )
    val savedId = taskDao.insert(toSave)

    if (!toSave.isTemplate && !toSave.isArchived) {
      val savedTask = toSave.copy(id = savedId)
      // Update uncompleted future/today plans linked to this task or materialize on targetDate
      val todayEpoch = LocalDate.now().toEpochDay()
      if (!isNew) {
        dailyPlanDao.deleteFutureUncompletedForTask(savedId, todayEpoch)
      }
      if (ScheduleMatcher.matchesDate(savedTask, targetDate)) {
        syncDateChecklist(targetDate)
      }
      if (savedTask.recurrenceType == RecurrenceType.ONE_TIME && savedTask.scheduledDateEpochDay != null) {
        syncDateChecklist(LocalDate.ofEpochDay(savedTask.scheduledDateEpochDay))
      }
    }
    return savedId
  }

  suspend fun duplicateTask(task: TaskEntity, targetDate: LocalDate = LocalDate.now()): Long {
    val copy =
      task.copy(
        id = 0L,
        title = "${task.title} (Copy)",
        isTemplate = false,
        createdAtMillis = System.currentTimeMillis(),
        updatedAtMillis = System.currentTimeMillis(),
      )
    return saveTask(copy, targetDate)
  }

  suspend fun saveAsTemplate(task: TaskEntity): Long {
    return taskDao.insert(
      task.copy(
        id = 0L,
        isTemplate = true,
        recurrenceType = RecurrenceType.ONE_TIME,
        scheduledDateEpochDay = null,
        customDatesCsv = "",
        weekdaysMask = 0,
        createdAtMillis = System.currentTimeMillis(),
        updatedAtMillis = System.currentTimeMillis(),
      )
    )
  }

  suspend fun createTaskFromTemplate(template: TaskEntity, targetDate: LocalDate): Long {
    val task =
      template.copy(
        id = 0L,
        isTemplate = false,
        recurrenceType = RecurrenceType.ONE_TIME,
        scheduledDateEpochDay = targetDate.toEpochDay(),
        createdAtMillis = System.currentTimeMillis(),
        updatedAtMillis = System.currentTimeMillis(),
      )
    return saveTask(task, targetDate)
  }

  suspend fun saveQuickActivityAsTemplate(session: TimerSessionEntity): Long {
    val categories = categoryDao.getAll()
    val cat = categories.firstOrNull { it.name.equals(session.categoryNameSnapshot, ignoreCase = true) }
    val minutes = ((session.targetDurationSeconds.takeIf { it > 0 } ?: session.actualActiveSeconds) / 60L)
      .toInt()
      .coerceAtLeast(5)
    return taskDao.insert(
      TaskEntity(
        title = session.activityNameSnapshot,
        description = session.notes,
        categoryId = cat?.id ?: 0L,
        categoryNameSnapshot = session.categoryNameSnapshot,
        classificationName = session.classificationName,
        classificationKind = session.classificationKind,
        targetDurationMinutes = minutes,
        colorHex = session.colorHex,
        iconKey = session.iconKey,
        isTemplate = true,
        defaultTimerMode = session.timerMode,
      )
    )
  }

  suspend fun deleteTask(task: TaskEntity) {
    val todayEpoch = LocalDate.now().toEpochDay()
    dailyPlanDao.deleteFutureUncompletedForTask(task.id, todayEpoch)
    taskDao.deleteById(task.id)
  }

  suspend fun toggleDailyPlanCompleted(plan: DailyPlanEntity) {
    dailyPlanDao.update(plan.copy(isCompleted = !plan.isCompleted))
  }

  suspend fun dismissPlanFromDate(plan: DailyPlanEntity) {
    if (plan.taskId != null) {
      dailyPlanDao.update(plan.copy(isDismissedFromDate = true))
    } else {
      dailyPlanDao.deleteById(plan.id)
    }
  }

  suspend fun movePlanOrder(plans: List<DailyPlanEntity>, fromIndex: Int, toIndex: Int) {
    if (fromIndex !in plans.indices || toIndex !in plans.indices || fromIndex == toIndex) return
    val mutable = plans.toMutableList()
    val moved = mutable.removeAt(fromIndex)
    mutable.add(toIndex, moved)
    val updated = mutable.mapIndexed { index, plan -> plan.copy(sortOrder = index) }
    dailyPlanDao.updateAll(updated)
  }

  suspend fun addAdHocPlanToDate(plan: DailyPlanEntity): Long {
    val existing = dailyPlanDao.getVisibleForDate(plan.dateEpochDay)
    val nextSort = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
    return dailyPlanDao.insert(plan.copy(sortOrder = nextSort))
  }

  suspend fun copyDayChecklist(sourceDate: LocalDate, targetDate: LocalDate): Int {
    syncDateChecklist(sourceDate)
    val sourcePlans = dailyPlanDao.getVisibleForDate(sourceDate.toEpochDay())
    if (sourcePlans.isEmpty()) return 0
    val targetEpoch = targetDate.toEpochDay()
    val existingTarget = dailyPlanDao.getVisibleForDate(targetEpoch)
    var nextSort = (existingTarget.maxOfOrNull { it.sortOrder } ?: -1) + 1
    val existingTitles = existingTarget.map { it.title.lowercase() }.toSet()

    val newPlans =
      sourcePlans
        .filter { it.title.lowercase() !in existingTitles }
        .map { src ->
          src.copy(
            id = 0L,
            dateEpochDay = targetEpoch,
            taskId = null, // Independent copy on target date
            isCompleted = false,
            isDismissedFromDate = false,
            sortOrder = nextSort++,
            createdAtMillis = System.currentTimeMillis(),
          )
        }
    if (newPlans.isNotEmpty()) {
      dailyPlanDao.insertAll(newPlans)
    }
    return newPlans.size
  }

  suspend fun updateCompletedSession(session: TimerSessionEntity) {
    timerSessionDao.update(session)
  }

  suspend fun deleteCompletedSession(sessionId: Long) {
    timerSessionDao.deleteById(sessionId)
  }

  suspend fun saveCategory(category: CategoryEntity): Long = categoryDao.insert(category)

  suspend fun deleteCategory(category: CategoryEntity) {
    if (!category.isDefault) {
      categoryDao.delete(category)
    }
  }

  suspend fun saveClassification(name: String, kind: ClassificationKind): Long {
    return classificationDao.insert(
      ClassificationEntity(name = name.trim(), kind = kind, isDefault = false)
    )
  }

  suspend fun updateClassification(entity: ClassificationEntity) {
    classificationDao.update(entity)
  }

  suspend fun deleteClassification(entity: ClassificationEntity) {
    if (!entity.isDefault) {
      classificationDao.delete(entity)
    }
  }

  suspend fun saveJournal(journal: DailyJournalEntity) {
    dailyJournalDao.upsert(journal.copy(updatedAtMillis = System.currentTimeMillis()))
  }

  suspend fun clearAllUserData() {
    withContext(Dispatchers.IO) {
      database.clearAllTables()
    }
    ensureSeeded()
  }
}
