package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.CalendarEventDao
import com.example.data.local.CapturedItemDao
import com.example.data.local.DailyPlanDao
import com.example.data.local.HabitCheckInDao
import com.example.data.local.HabitDao
import com.example.data.local.JournalEntryDao
import com.example.data.local.LittleDaysDatabase
import com.example.data.local.SubtaskDao
import com.example.data.local.TaskDao
import com.example.data.local.TimelineEntryDao
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.CapturedItemEntity
import com.example.data.local.entity.HabitCheckInEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.JournalEntryEntity
import com.example.data.local.entity.SubtaskEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TimelineEntryEntity
import com.example.domain.model.CaptureStatus
import com.example.domain.model.CaptureType
import com.example.domain.model.ClassificationKind
import com.example.domain.model.EventRecurrenceType
import com.example.domain.model.HabitCheckInStatus
import com.example.domain.model.HabitType
import com.example.domain.model.RecurrenceType
import com.example.domain.model.TaskPriority
import com.example.domain.model.TimelineSourceType
import com.example.domain.model.TimelineStatus
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class PlannerRepository
@Inject
constructor(
  private val database: LittleDaysDatabase,
  private val littleDaysRepository: LittleDaysRepository,
  private val taskDao: TaskDao,
  private val dailyPlanDao: DailyPlanDao,
  private val subtaskDao: SubtaskDao,
  private val timelineEntryDao: TimelineEntryDao,
  private val habitDao: HabitDao,
  private val habitCheckInDao: HabitCheckInDao,
  private val calendarEventDao: CalendarEventDao,
  private val capturedItemDao: CapturedItemDao,
  private val journalEntryDao: JournalEntryDao,
) {
  // -------- Smart To-Do + Subtasks --------
  fun observeAllNonTemplateTasks(): Flow<List<TaskEntity>> = taskDao.observeAllTasks()
  fun observeArchivedTasks(): Flow<List<TaskEntity>> = taskDao.observeArchivedTasks()
  fun observeAllSubtasks(): Flow<List<SubtaskEntity>> = subtaskDao.observeAll()
  fun observeSubtasksForTask(taskId: Long): Flow<List<SubtaskEntity>> = subtaskDao.observeForTask(taskId)

  suspend fun getTaskById(taskId: Long): TaskEntity? = taskDao.getById(taskId)
  suspend fun getSubtasksForTask(taskId: Long): List<SubtaskEntity> = subtaskDao.getForTask(taskId)

  suspend fun saveTaskWithSubtasks(
    task: TaskEntity,
    subtasks: List<SubtaskEntity>,
    targetDate: LocalDate = LocalDate.now(),
  ): Long {
    val savedId = littleDaysRepository.saveTask(task, targetDate)
    subtaskDao.deleteByTaskId(savedId)
    if (subtasks.isNotEmpty()) {
      subtaskDao.insertAll(
        subtasks.mapIndexed { idx, sub ->
          sub.copy(id = 0L, taskId = savedId, sortOrder = idx)
        }
      )
    }
    return savedId
  }

  suspend fun toggleTaskCompleted(task: TaskEntity) {
    val now = System.currentTimeMillis()
    val nextCompleted = !task.isCompleted
    taskDao.update(
      task.copy(
        isCompleted = nextCompleted,
        completedAtMillis = if (nextCompleted) now else null,
        updatedAtMillis = now,
      )
    )
  }

  suspend fun toggleSubtaskCompleted(subtask: SubtaskEntity) {
    subtaskDao.update(subtask.copy(isCompleted = !subtask.isCompleted))
  }

  suspend fun addSubtask(taskId: Long, title: String) {
    val clean = title.trim()
    if (clean.isBlank()) return
    val existing = subtaskDao.getForTask(taskId)
    subtaskDao.insert(
      SubtaskEntity(
        taskId = taskId,
        title = clean,
        sortOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1,
      )
    )
  }

  suspend fun moveTaskToDate(task: TaskEntity, newDate: LocalDate) {
    val updated =
      task.copy(
        isInboxOnly = false,
        dueDateEpochDay = newDate.toEpochDay(),
        scheduledDateEpochDay = newDate.toEpochDay(),
        updatedAtMillis = System.currentTimeMillis(),
      )
    littleDaysRepository.saveTask(updated, newDate)
  }

  suspend fun archiveTask(task: TaskEntity, archived: Boolean = true) {
    taskDao.update(task.copy(isArchived = archived, updatedAtMillis = System.currentTimeMillis()))
  }

  /**
   * Deletes [task]. If [preserveSubtasksAsStandalone] is true, any subtasks are promoted to standalone tasks
   * before deleting the parent task; otherwise subtasks are also deleted cleanly without orphans.
   */
  suspend fun deleteTaskWithSubtaskHandling(
    task: TaskEntity,
    preserveSubtasksAsStandalone: Boolean,
  ) {
    database.withTransaction {
      val children = subtaskDao.getForTask(task.id)
      if (preserveSubtasksAsStandalone && children.isNotEmpty()) {
        val now = System.currentTimeMillis()
        children.forEachIndexed { idx, sub ->
          taskDao.insert(
            TaskEntity(
              title = sub.title,
              categoryId = task.categoryId,
              categoryNameSnapshot = task.categoryNameSnapshot,
              classificationName = task.classificationName,
              classificationKind = task.classificationKind,
              targetDurationMinutes = 15,
              colorHex = task.colorHex,
              iconKey = task.iconKey,
              priority = task.priority,
              scheduledDateEpochDay = task.scheduledDateEpochDay,
              dueDateEpochDay = task.dueDateEpochDay,
              isCompleted = sub.isCompleted,
              completedAtMillis = if (sub.isCompleted) now else null,
              isInboxOnly = task.isInboxOnly,
              sortOrder = idx,
            )
          )
        }
      }
      subtaskDao.deleteByTaskId(task.id)
      dailyPlanDao.deleteFutureUncompletedForTask(task.id, LocalDate.now().toEpochDay())
      taskDao.deleteById(task.id)
    }
  }

  suspend fun bulkArchiveTasks(ids: List<Long>) {
    if (ids.isEmpty()) return
    taskDao.archiveByIds(ids)
  }

  suspend fun bulkDeleteTasks(ids: List<Long>) {
    if (ids.isEmpty()) return
    database.withTransaction {
      ids.forEach { id ->
        subtaskDao.deleteByTaskId(id)
        dailyPlanDao.deleteFutureUncompletedForTask(id, LocalDate.now().toEpochDay())
      }
      taskDao.deleteByIds(ids)
    }
  }

  // -------- Daily Timeline --------
  fun observeTimelineInRange(start: LocalDate, end: LocalDate): Flow<List<TimelineEntryEntity>> =
    timelineEntryDao.observeInRange(start.toEpochDay(), end.toEpochDay())

  fun observeAllTimelineEntries(): Flow<List<TimelineEntryEntity>> = timelineEntryDao.observeAll()

  suspend fun saveTimelineEntry(entry: TimelineEntryEntity): Long {
    val now = System.currentTimeMillis()
    return timelineEntryDao.insert(
      entry.copy(
        createdAtMillis = if (entry.id == 0L) now else entry.createdAtMillis,
        updatedAtMillis = now,
      )
    )
  }

  suspend fun updateTimelineStatus(entry: TimelineEntryEntity, status: TimelineStatus) {
    timelineEntryDao.update(
      entry.copy(
        status = status,
        completedAtMillis = if (status == TimelineStatus.COMPLETED) System.currentTimeMillis() else null,
        updatedAtMillis = System.currentTimeMillis(),
      )
    )
  }

  suspend fun rescheduleTimelineEntry(
    entry: TimelineEntryEntity,
    newDate: LocalDate,
    newStartMinutes: Int,
    newDurationMinutes: Int = entry.durationMinutes,
  ) {
    timelineEntryDao.update(
      entry.copy(
        dateEpochDay = newDate.toEpochDay(),
        startMinutesFromMidnight = newStartMinutes.coerceIn(0, 1425),
        durationMinutes = newDurationMinutes.coerceIn(15, 720),
        updatedAtMillis = System.currentTimeMillis(),
      )
    )
  }

  suspend fun deleteTimelineEntry(entryId: Long) {
    timelineEntryDao.deleteById(entryId)
  }

  // -------- Habits --------
  fun observeActiveHabits(): Flow<List<HabitEntity>> = habitDao.observeActive()
  fun observeAllHabits(): Flow<List<HabitEntity>> = habitDao.observeAll()
  fun observeAllHabitCheckIns(): Flow<List<HabitCheckInEntity>> = habitCheckInDao.observeAll()

  suspend fun saveHabit(habit: HabitEntity): Long = habitDao.insert(habit)

  suspend fun toggleHabitArchive(habit: HabitEntity, archived: Boolean) {
    habitDao.update(habit.copy(isArchived = archived))
  }

  suspend fun deleteHabit(habitId: Long) {
    database.withTransaction {
      habitCheckInDao.deleteForHabit(habitId)
      habitDao.deleteById(habitId)
    }
  }

  suspend fun checkInHabit(
    habit: HabitEntity,
    date: LocalDate,
    increment: Int = 1,
    statusOverride: HabitCheckInStatus? = null,
    note: String = "",
  ) {
    val epoch = date.toEpochDay()
    val existing = habitCheckInDao.getForHabitAndDate(habit.id, epoch)
    if (statusOverride == HabitCheckInStatus.SKIPPED) {
      habitCheckInDao.insert(
        (existing ?: HabitCheckInEntity(habitId = habit.id, dateEpochDay = epoch)).copy(
          status = HabitCheckInStatus.SKIPPED,
          completedCount = 0,
          note = note,
          updatedAtMillis = System.currentTimeMillis(),
        )
      )
      return
    }
    if (statusOverride == HabitCheckInStatus.MISSED) {
      habitCheckInDao.insert(
        (existing ?: HabitCheckInEntity(habitId = habit.id, dateEpochDay = epoch)).copy(
          status = HabitCheckInStatus.MISSED,
          completedCount = 0,
          note = note,
          updatedAtMillis = System.currentTimeMillis(),
        )
      )
      return
    }
    if (habit.habitType == HabitType.QUIT || habit.dailyTargetCount <= 1) {
      if (existing != null && existing.status == HabitCheckInStatus.COMPLETED && increment > 0) {
        habitCheckInDao.deleteById(existing.id)
      } else {
        habitCheckInDao.insert(
          (existing ?: HabitCheckInEntity(habitId = habit.id, dateEpochDay = epoch)).copy(
            status = HabitCheckInStatus.COMPLETED,
            completedCount = 1,
            note = note,
            updatedAtMillis = System.currentTimeMillis(),
          )
        )
      }
    } else {
      val current = if (existing?.status == HabitCheckInStatus.COMPLETED) existing.completedCount else 0
      val next = (current + increment).coerceIn(0, habit.dailyTargetCount)
      if (next == 0 && existing != null) {
        habitCheckInDao.deleteById(existing.id)
      } else if (next > 0) {
        habitCheckInDao.insert(
          (existing ?: HabitCheckInEntity(habitId = habit.id, dateEpochDay = epoch)).copy(
            status = HabitCheckInStatus.COMPLETED,
            completedCount = next,
            note = note,
            updatedAtMillis = System.currentTimeMillis(),
          )
        )
      }
    }
  }

  // -------- Calendar Events --------
  fun observeAllEvents(): Flow<List<CalendarEventEntity>> = calendarEventDao.observeAll()

  suspend fun saveEvent(event: CalendarEventEntity): Long {
    val savedId = calendarEventDao.insert(event)
    if (event.recurrenceType != EventRecurrenceType.NONE && event.seriesId == null) {
      calendarEventDao.update(event.copy(id = savedId, seriesId = savedId))
    }
    return savedId
  }

  suspend fun deleteEvent(event: CalendarEventEntity, wholeSeries: Boolean) {
    if (wholeSeries && event.seriesId != null) {
      calendarEventDao.deleteBySeriesId(event.seriesId)
    } else {
      calendarEventDao.deleteById(event.id)
    }
  }

  suspend fun splitRecurringEventOccurrence(
    seriesEvent: CalendarEventEntity,
    occurrenceDate: LocalDate,
    updatedTitle: String,
    updatedStartMinutes: Int?,
    updatedDurationMinutes: Int,
    updatedIsAllDay: Boolean,
    updatedLocation: String,
    updatedDescription: String,
  ): Long {
    // Cap series right before occurrenceDate if recurring from earlier, or insert a standalone override event
    val occEpoch = occurrenceDate.toEpochDay()
    if (occEpoch == seriesEvent.dateEpochDay && seriesEvent.recurrenceType == EventRecurrenceType.NONE) {
      return calendarEventDao.insert(
        seriesEvent.copy(
          title = updatedTitle.trim(),
          startMinutesFromMidnight = updatedStartMinutes,
          durationMinutes = updatedDurationMinutes,
          isAllDay = updatedIsAllDay,
          location = updatedLocation.trim(),
          description = updatedDescription.trim(),
        )
      )
    }
    // Create standalone single occurrence and advance or preserve series
    if (occEpoch == seriesEvent.dateEpochDay) {
      calendarEventDao.update(
        seriesEvent.copy(dateEpochDay = occEpoch + 1L)
      )
    } else {
      calendarEventDao.update(
        seriesEvent.copy(recurrenceEndEpochDay = occEpoch - 1L)
      )
    }
    return calendarEventDao.insert(
      seriesEvent.copy(
        id = 0L,
        dateEpochDay = occEpoch,
        title = updatedTitle.trim(),
        startMinutesFromMidnight = updatedStartMinutes,
        durationMinutes = updatedDurationMinutes,
        isAllDay = updatedIsAllDay,
        location = updatedLocation.trim(),
        description = updatedDescription.trim(),
        recurrenceType = EventRecurrenceType.NONE,
        seriesId = null,
      )
    )
  }

  // -------- Quick Capture Inbox --------
  fun observeInboxCaptures(): Flow<List<CapturedItemEntity>> = capturedItemDao.observeInbox()
  fun observeAllCaptures(): Flow<List<CapturedItemEntity>> = capturedItemDao.observeAll()

  suspend fun addCapture(content: String, type: CaptureType): Long {
    val clean = content.trim()
    if (clean.isBlank()) return 0L
    val hex =
      when (type) {
        CaptureType.TASK -> "#BDA8E8"
        CaptureType.NOTE -> "#F3D49B"
        CaptureType.IDEA -> "#F0BFD2"
        CaptureType.REMINDER -> "#B6D2EF"
      }
    return capturedItemDao.insert(
      CapturedItemEntity(
        content = clean,
        captureType = type,
        status = CaptureStatus.INBOX,
        colorHex = hex,
      )
    )
  }

  suspend fun updateCapture(item: CapturedItemEntity) {
    capturedItemDao.update(item.copy(updatedAtMillis = System.currentTimeMillis()))
  }

  suspend fun deleteCapture(id: Long) {
    capturedItemDao.deleteById(id)
  }

  suspend fun convertCaptureToTask(
    item: CapturedItemEntity,
    scheduledDate: LocalDate? = LocalDate.now(),
    inboxOnly: Boolean = false,
  ): Long {
    val taskId =
      littleDaysRepository.saveTask(
        TaskEntity(
          title = item.content.take(120),
          notes = if (item.content.length > 120) item.content else "",
          categoryId = 1L,
          categoryNameSnapshot = "Personal",
          classificationName = "Personal care",
          classificationKind = ClassificationKind.PERSONAL_CARE,
          targetDurationMinutes = 25,
          colorHex = item.colorHex,
          iconKey = "mindful",
          priority = TaskPriority.MEDIUM,
          recurrenceType = RecurrenceType.ONE_TIME,
          scheduledDateEpochDay = if (inboxOnly) null else scheduledDate?.toEpochDay(),
          dueDateEpochDay = if (inboxOnly) null else scheduledDate?.toEpochDay(),
          isInboxOnly = inboxOnly,
        ),
        targetDate = scheduledDate ?: LocalDate.now(),
      )
    capturedItemDao.update(
      item.copy(
        status = CaptureStatus.CONVERTED,
        convertedTargetType = "TASK",
        convertedTargetId = taskId,
        updatedAtMillis = System.currentTimeMillis(),
      )
    )
    return taskId
  }

  suspend fun convertCaptureToTimelineBlock(
    item: CapturedItemEntity,
    date: LocalDate = LocalDate.now(),
    startMinutes: Int = 9 * 60,
    durationMinutes: Int = 30,
  ): Long {
    val entryId =
      timelineEntryDao.insert(
        TimelineEntryEntity(
          dateEpochDay = date.toEpochDay(),
          title = item.content.take(120),
          description = item.content,
          categoryNameSnapshot = "Personal",
          colorHex = item.colorHex,
          iconKey = "timer",
          startMinutesFromMidnight = startMinutes,
          durationMinutes = durationMinutes,
          sourceType = TimelineSourceType.MANUAL,
        )
      )
    capturedItemDao.update(
      item.copy(
        status = CaptureStatus.CONVERTED,
        convertedTargetType = "TIMELINE",
        convertedTargetId = entryId,
        updatedAtMillis = System.currentTimeMillis(),
      )
    )
    return entryId
  }

  suspend fun convertCaptureToHabit(item: CapturedItemEntity): Long {
    val habitId =
      habitDao.insert(
        HabitEntity(
          title = item.content.take(100),
          description = if (item.content.length > 100) item.content else "",
          colorHex = item.colorHex,
        )
      )
    capturedItemDao.update(
      item.copy(
        status = CaptureStatus.CONVERTED,
        convertedTargetType = "HABIT",
        convertedTargetId = habitId,
        updatedAtMillis = System.currentTimeMillis(),
      )
    )
    return habitId
  }

  suspend fun convertCaptureToEvent(
    item: CapturedItemEntity,
    date: LocalDate = LocalDate.now(),
    startMinutes: Int? = 10 * 60,
  ): Long {
    val eventId =
      calendarEventDao.insert(
        CalendarEventEntity(
          title = item.content.take(100),
          description = item.content,
          dateEpochDay = date.toEpochDay(),
          startMinutesFromMidnight = startMinutes,
          durationMinutes = 60,
          isAllDay = startMinutes == null,
          colorHex = item.colorHex,
        )
      )
    capturedItemDao.update(
      item.copy(
        status = CaptureStatus.CONVERTED,
        convertedTargetType = "EVENT",
        convertedTargetId = eventId,
        updatedAtMillis = System.currentTimeMillis(),
      )
    )
    return eventId
  }

  suspend fun convertCaptureToJournal(item: CapturedItemEntity, date: LocalDate = LocalDate.now()): Long {
    val entryId =
      journalEntryDao.insert(
        JournalEntryEntity(
          dateEpochDay = date.toEpochDay(),
          title = "Captured Thought",
          bodyText = item.content,
        )
      )
    capturedItemDao.update(
      item.copy(
        status = CaptureStatus.CONVERTED,
        convertedTargetType = "JOURNAL",
        convertedTargetId = entryId,
        updatedAtMillis = System.currentTimeMillis(),
      )
    )
    return entryId
  }
}
