package com.example.data.export

import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.BreakRecordDao
import com.example.data.local.CalendarEventDao
import com.example.data.local.CapturedItemDao
import com.example.data.local.CategoryDao
import com.example.data.local.ClassificationDao
import com.example.data.local.CountdownDao
import com.example.data.local.DailyJournalDao
import com.example.data.local.DailyPlanDao
import com.example.data.local.GoalDao
import com.example.data.local.GoalMilestoneDao
import com.example.data.local.GoalProgressLogDao
import com.example.data.local.HabitCheckInDao
import com.example.data.local.HabitDao
import com.example.data.local.JournalEntryDao
import com.example.data.local.LittleDaysDatabase
import com.example.data.local.ManualMemoryDao
import com.example.data.local.MoodEnergyDao
import com.example.data.local.QuoteDao
import com.example.data.local.RoutineDao
import com.example.data.local.RoutineSessionDao
import com.example.data.local.RoutineStepDao
import com.example.data.local.SubtaskDao
import com.example.data.local.TaskDao
import com.example.data.local.TimelineEntryDao
import com.example.data.local.TimerSessionDao
import com.example.data.local.entity.BreakRecordEntity
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.CapturedItemEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ClassificationEntity
import com.example.data.local.entity.CountdownEntity
import com.example.data.local.entity.DailyJournalEntity
import com.example.data.local.entity.DailyPlanEntity
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.GoalMilestoneEntity
import com.example.data.local.entity.GoalProgressLogEntity
import com.example.data.local.entity.HabitCheckInEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.JournalEntryEntity
import com.example.data.local.entity.ManualMemoryEntity
import com.example.data.local.entity.MoodEnergyEntryEntity
import com.example.data.local.entity.QuoteEntity
import com.example.data.local.entity.RoutineEntity
import com.example.data.local.entity.RoutineSessionEntity
import com.example.data.local.entity.RoutineStepEntity
import com.example.data.local.entity.SubtaskEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TimelineEntryEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.DefaultSeedData
import com.example.domain.model.SessionStatus
import com.example.domain.model.UserPreferences
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class LittleDaysBackup(
  val schemaVersion: Int = 2,
  val appName: String = "Little Days",
  val exportedAtMillis: Long = System.currentTimeMillis(),
  val categories: List<CategoryEntity> = emptyList(),
  val classifications: List<ClassificationEntity> = emptyList(),
  val tasks: List<TaskEntity> = emptyList(),
  val subtasks: List<SubtaskEntity> = emptyList(),
  val dailyPlans: List<DailyPlanEntity> = emptyList(),
  val timerSessions: List<TimerSessionEntity> = emptyList(),
  val journals: List<DailyJournalEntity> = emptyList(),
  val timelineEntries: List<TimelineEntryEntity> = emptyList(),
  val habits: List<HabitEntity> = emptyList(),
  val habitCheckIns: List<HabitCheckInEntity> = emptyList(),
  val calendarEvents: List<CalendarEventEntity> = emptyList(),
  val capturedItems: List<CapturedItemEntity> = emptyList(),
  val goals: List<GoalEntity> = emptyList(),
  val goalMilestones: List<GoalMilestoneEntity> = emptyList(),
  val goalProgressLogs: List<GoalProgressLogEntity> = emptyList(),
  val countdowns: List<CountdownEntity> = emptyList(),
  val journalEntries: List<JournalEntryEntity> = emptyList(),
  val manualMemories: List<ManualMemoryEntity> = emptyList(),
  val moodEnergyEntries: List<MoodEnergyEntryEntity> = emptyList(),
  val quotes: List<QuoteEntity> = emptyList(),
  val routines: List<RoutineEntity> = emptyList(),
  val routineSteps: List<RoutineStepEntity> = emptyList(),
  val routineSessions: List<RoutineSessionEntity> = emptyList(),
  val breakRecords: List<BreakRecordEntity> = emptyList(),
  val preferences: UserPreferences? = null,
)

@Serializable
data class SelectiveExportPayload(
  val appName: String = "Little Days",
  val exportedAtMillis: Long = System.currentTimeMillis(),
  val tasks: List<TaskEntity> = emptyList(),
  val sessions: List<TimerSessionEntity> = emptyList(),
  val timelineEntries: List<TimelineEntryEntity> = emptyList(),
  val habits: List<HabitEntity> = emptyList(),
  val goals: List<GoalEntity> = emptyList(),
  val calendarEvents: List<CalendarEventEntity> = emptyList(),
  val countdowns: List<CountdownEntity> = emptyList(),
  val journals: List<JournalEntryEntity> = emptyList(),
  val moodEnergyEntries: List<MoodEnergyEntryEntity> = emptyList(),
)

data class ExportFilterOptions(
  val includeTasks: Boolean = true,
  val includeSessions: Boolean = true,
  val includeTimeline: Boolean = true,
  val includeHabits: Boolean = true,
  val includeGoals: Boolean = true,
  val includeEvents: Boolean = true,
  val includeCountdowns: Boolean = false,
  val includeSensitiveJournals: Boolean = false,
  val includeSensitiveMoodEnergy: Boolean = false,
  val startEpochDay: Long? = null,
  val endEpochDay: Long? = null,
)

data class BackupInspectionPreview(
  val schemaVersion: Int,
  val exportedAtMillis: Long,
  val tasksCount: Int,
  val sessionsCount: Int,
  val habitsCount: Int,
  val timelineCount: Int,
  val eventsCount: Int,
  val goalsCount: Int,
  val journalsCount: Int,
  val routinesCount: Int,
  val countdownsCount: Int,
  val moodCount: Int,
  val memoriesCount: Int,
)

enum class RestoreMode {
  FULL_REPLACE,
  SAFE_MERGE,
}

sealed class RestoreResult {
  data class Success(
    val tasksCount: Int,
    val sessionsCount: Int,
    val journalsCount: Int,
    val safetySnapshotPath: String? = null,
  ) : RestoreResult()

  data class InvalidBackup(val reason: String) : RestoreResult()
}

@Singleton
class BackupAndExportManager
@Inject
constructor(
  private val database: LittleDaysDatabase,
  private val categoryDao: CategoryDao,
  private val classificationDao: ClassificationDao,
  private val taskDao: TaskDao,
  private val dailyPlanDao: DailyPlanDao,
  private val timerSessionDao: TimerSessionDao,
  private val dailyJournalDao: DailyJournalDao,
  private val preferencesRepository: UserPreferencesRepository,
  private val json: Json,
  private val subtaskDao: SubtaskDao = database.subtaskDao(),
  private val timelineEntryDao: TimelineEntryDao = database.timelineEntryDao(),
  private val habitDao: HabitDao = database.habitDao(),
  private val habitCheckInDao: HabitCheckInDao = database.habitCheckInDao(),
  private val calendarEventDao: CalendarEventDao = database.calendarEventDao(),
  private val capturedItemDao: CapturedItemDao = database.capturedItemDao(),
  private val goalDao: GoalDao = database.goalDao(),
  private val goalMilestoneDao: GoalMilestoneDao = database.goalMilestoneDao(),
  private val goalProgressLogDao: GoalProgressLogDao = database.goalProgressLogDao(),
  private val countdownDao: CountdownDao = database.countdownDao(),
  private val journalEntryDao: JournalEntryDao = database.journalEntryDao(),
  private val manualMemoryDao: ManualMemoryDao = database.manualMemoryDao(),
  private val moodEnergyDao: MoodEnergyDao = database.moodEnergyDao(),
  private val quoteDao: QuoteDao = database.quoteDao(),
  private val routineDao: RoutineDao = database.routineDao(),
  private val routineStepDao: RoutineStepDao = database.routineStepDao(),
  private val routineSessionDao: RoutineSessionDao = database.routineSessionDao(),
  private val breakRecordDao: BreakRecordDao = database.breakRecordDao(),
) {
  suspend fun createJsonBackup(): String {
    val backup =
      LittleDaysBackup(
        schemaVersion = 2,
        exportedAtMillis = System.currentTimeMillis(),
        categories = categoryDao.getAll(),
        classifications = classificationDao.getAll(),
        tasks = taskDao.getAllTasks(),
        subtasks = subtaskDao.getAll(),
        dailyPlans = dailyPlanDao.getAllPlans(),
        timerSessions = timerSessionDao.getAllSessions(),
        journals = dailyJournalDao.getAll(),
        timelineEntries = timelineEntryDao.getAll(),
        habits = habitDao.getAll(),
        habitCheckIns = habitCheckInDao.getAll(),
        calendarEvents = calendarEventDao.getAll(),
        capturedItems = capturedItemDao.getAll(),
        goals = goalDao.getAll(),
        goalMilestones = goalMilestoneDao.getAll(),
        goalProgressLogs = goalProgressLogDao.getAll(),
        countdowns = countdownDao.getAll(),
        journalEntries = journalEntryDao.getAll(),
        manualMemories = manualMemoryDao.getAll(),
        moodEnergyEntries = moodEnergyDao.getAll(),
        quotes = quoteDao.getAll(),
        routines = routineDao.getAll(),
        routineSteps = routineStepDao.getAll(),
        routineSessions = routineSessionDao.getAll(),
        breakRecords = breakRecordDao.getAll(),
        preferences = preferencesRepository.preferences.first(),
      )
    return json.encodeToString(LittleDaysBackup.serializer(), backup)
  }

  fun validateBackupJson(rawJson: String): Result<LittleDaysBackup> {
    if (rawJson.isBlank()) {
      return Result.failure(IllegalArgumentException("Backup file is empty."))
    }
    return runCatching {
      val parsed = json.decodeFromString(LittleDaysBackup.serializer(), rawJson)
      require(parsed.appName == "Little Days") {
        "This file is not a valid Little Days backup."
      }
      require(parsed.schemaVersion in 1..2) {
        "Unsupported backup schema version: ${parsed.schemaVersion}"
      }
      require(parsed.tasks.all { it.title.isNotBlank() && it.targetDurationMinutes > 0 }) {
        "Backup contains invalid task records."
      }
      require(parsed.timerSessions.all { it.activityNameSnapshot.isNotBlank() && it.actualActiveSeconds >= 0 }) {
        "Backup contains invalid session records."
      }
      parsed
    }
  }

  fun inspectBackup(rawJson: String): Result<BackupInspectionPreview> {
    return validateBackupJson(rawJson).map { parsed ->
      BackupInspectionPreview(
        schemaVersion = parsed.schemaVersion,
        exportedAtMillis = parsed.exportedAtMillis,
        tasksCount = parsed.tasks.size,
        sessionsCount = parsed.timerSessions.size,
        habitsCount = parsed.habits.size,
        timelineCount = parsed.timelineEntries.size,
        eventsCount = parsed.calendarEvents.size,
        goalsCount = parsed.goals.size,
        journalsCount = parsed.journals.size + parsed.journalEntries.size,
        routinesCount = parsed.routines.size,
        countdownsCount = parsed.countdowns.size,
        moodCount = parsed.moodEnergyEntries.size,
        memoriesCount = parsed.manualMemories.size,
      )
    }
  }

  suspend fun restoreFromJson(rawJson: String): RestoreResult =
    restoreFromJsonWithMode(rawJson = rawJson, mode = RestoreMode.FULL_REPLACE, context = null)

  suspend fun restoreFromJsonWithMode(
    rawJson: String,
    mode: RestoreMode,
    context: Context? = null,
  ): RestoreResult {
    val parsed =
      validateBackupJson(rawJson).getOrElse { err ->
        return RestoreResult.InvalidBackup(err.message ?: "Could not parse backup file.")
      }

    // Automatic pre-restore safety snapshot
    val snapshotPath =
      context?.let { ctx ->
        runCatching {
          val dir = File(ctx.filesDir, "backups").apply { mkdirs() }
          val file = File(dir, "pre-restore-${System.currentTimeMillis()}.json")
          file.writeText(createJsonBackup())
          file.absolutePath
        }.getOrNull()
      }

    when (mode) {
      RestoreMode.FULL_REPLACE -> {
        withContext(Dispatchers.IO) {
          database.clearAllTables()
        }
        database.withTransaction {
          val cats = parsed.categories.ifEmpty { DefaultSeedData.defaultCategories }
          val classes = parsed.classifications.ifEmpty { DefaultSeedData.defaultClassifications }
          classificationDao.insertAll(classes)
          categoryDao.insertAll(cats)
          if (parsed.tasks.isNotEmpty()) taskDao.insertAll(parsed.tasks)
          if (parsed.subtasks.isNotEmpty()) subtaskDao.insertAll(parsed.subtasks)
          if (parsed.dailyPlans.isNotEmpty()) dailyPlanDao.insertAll(parsed.dailyPlans)
          if (parsed.timerSessions.isNotEmpty()) timerSessionDao.insertAll(parsed.timerSessions)
          if (parsed.journals.isNotEmpty()) dailyJournalDao.insertAll(parsed.journals)
          if (parsed.timelineEntries.isNotEmpty()) timelineEntryDao.insertAll(parsed.timelineEntries)
          if (parsed.habits.isNotEmpty()) habitDao.insertAll(parsed.habits)
          if (parsed.habitCheckIns.isNotEmpty()) habitCheckInDao.insertAll(parsed.habitCheckIns)
          if (parsed.calendarEvents.isNotEmpty()) calendarEventDao.insertAll(parsed.calendarEvents)
          if (parsed.capturedItems.isNotEmpty()) capturedItemDao.insertAll(parsed.capturedItems)
          if (parsed.goals.isNotEmpty()) goalDao.insertAll(parsed.goals)
          if (parsed.goalMilestones.isNotEmpty()) goalMilestoneDao.insertAll(parsed.goalMilestones)
          if (parsed.goalProgressLogs.isNotEmpty()) goalProgressLogDao.insertAll(parsed.goalProgressLogs)
          if (parsed.countdowns.isNotEmpty()) countdownDao.insertAll(parsed.countdowns)
          if (parsed.journalEntries.isNotEmpty()) journalEntryDao.insertAll(parsed.journalEntries)
          if (parsed.manualMemories.isNotEmpty()) manualMemoryDao.insertAll(parsed.manualMemories)
          if (parsed.moodEnergyEntries.isNotEmpty()) moodEnergyDao.insertAll(parsed.moodEnergyEntries)
          if (parsed.quotes.isNotEmpty()) quoteDao.insertAll(parsed.quotes)
          if (parsed.routines.isNotEmpty()) routineDao.insertAll(parsed.routines)
          if (parsed.routineSteps.isNotEmpty()) routineStepDao.insertAll(parsed.routineSteps)
          if (parsed.routineSessions.isNotEmpty()) routineSessionDao.insertAll(parsed.routineSessions)
          if (parsed.breakRecords.isNotEmpty()) breakRecordDao.insertAll(parsed.breakRecords)
        }
        parsed.preferences?.let { preferencesRepository.restorePreferences(it) }
      }

      RestoreMode.SAFE_MERGE -> {
        database.withTransaction {
          if (parsed.categories.isNotEmpty()) {
            val existingCatNames = categoryDao.getAll().map { it.name.lowercase() }.toSet()
            parsed.categories.filter { it.name.lowercase() !in existingCatNames }.forEach {
              categoryDao.insert(it.copy(id = 0))
            }
          }
          val existingTaskKeys =
            taskDao.getAllTasks().map { "${it.title.lowercase()}|${it.scheduledDateEpochDay}" }.toSet()
          parsed.tasks
            .filter { "${it.title.lowercase()}|${it.scheduledDateEpochDay}" !in existingTaskKeys }
            .forEach { taskDao.insert(it.copy(id = 0)) }

          val existingPlanKeys =
            dailyPlanDao.getAllPlans().map { "${it.title.lowercase()}|${it.dateEpochDay}" }.toSet()
          parsed.dailyPlans
            .filter { "${it.title.lowercase()}|${it.dateEpochDay}" !in existingPlanKeys }
            .forEach { dailyPlanDao.insert(it.copy(id = 0)) }

          val existingSessionStarts = timerSessionDao.getAllSessions().map { it.startTimestampMillis }.toSet()
          parsed.timerSessions
            .filter { it.startTimestampMillis !in existingSessionStarts }
            .forEach { timerSessionDao.insert(it.copy(id = 0)) }

          val existingJournalDays = dailyJournalDao.getAll().map { it.dateEpochDay }.toSet()
          parsed.journals
            .filter { it.dateEpochDay !in existingJournalDays }
            .forEach { dailyJournalDao.upsert(it) }

          val existingHabitTitles = habitDao.getAll().map { it.title.lowercase() }.toSet()
          parsed.habits
            .filter { it.title.lowercase() !in existingHabitTitles }
            .forEach { habitDao.insert(it.copy(id = 0)) }

          val existingTimelineKeys =
            timelineEntryDao.getAll().map { "${it.dateEpochDay}|${it.startMinutesFromMidnight}|${it.title.lowercase()}" }.toSet()
          parsed.timelineEntries
            .filter { "${it.dateEpochDay}|${it.startMinutesFromMidnight}|${it.title.lowercase()}" !in existingTimelineKeys }
            .forEach { timelineEntryDao.insert(it.copy(id = 0)) }

          val existingGoalTitles = goalDao.getAll().map { it.title.lowercase() }.toSet()
          parsed.goals
            .filter { it.title.lowercase() !in existingGoalTitles }
            .forEach { goalDao.insert(it.copy(id = 0)) }

          val existingEventKeys =
            calendarEventDao.getAll().map { "${it.dateEpochDay}|${it.title.lowercase()}" }.toSet()
          parsed.calendarEvents
            .filter { "${it.dateEpochDay}|${it.title.lowercase()}" !in existingEventKeys }
            .forEach { calendarEventDao.insert(it.copy(id = 0)) }

          val existingCountdownKeys =
            countdownDao.getAll().map { "${it.targetEpochDay}|${it.title.lowercase()}" }.toSet()
          parsed.countdowns
            .filter { "${it.targetEpochDay}|${it.title.lowercase()}" !in existingCountdownKeys }
            .forEach { countdownDao.insert(it.copy(id = 0)) }

          val existingJournalEntryCreated = journalEntryDao.getAll().map { it.createdAtMillis }.toSet()
          parsed.journalEntries
            .filter { it.createdAtMillis !in existingJournalEntryCreated }
            .forEach { journalEntryDao.insert(it.copy(id = 0)) }

          val existingMoodTimes = moodEnergyDao.getAll().map { it.timestampMillis }.toSet()
          parsed.moodEnergyEntries
            .filter { it.timestampMillis !in existingMoodTimes }
            .forEach { moodEnergyDao.insert(it.copy(id = 0)) }
        }
      }
    }

    return RestoreResult.Success(
      tasksCount = parsed.tasks.size,
      sessionsCount = parsed.timerSessions.size,
      journalsCount = parsed.journals.size + parsed.journalEntries.size,
      safetySnapshotPath = snapshotPath,
    )
  }

  suspend fun createCsvExport(): String =
    createSelectiveCsvExport(
      ExportFilterOptions(
        includeTasks = false,
        includeSessions = true,
        includeTimeline = false,
        includeHabits = false,
        includeGoals = false,
        includeEvents = false,
        includeCountdowns = false,
        includeSensitiveJournals = false,
        includeSensitiveMoodEnergy = false,
      )
    )

  suspend fun createSelectiveJsonExport(filter: ExportFilterOptions): String {
    fun inRange(epochDay: Long?): Boolean {
      if (epochDay == null) return true
      val afterStart = filter.startEpochDay == null || epochDay >= filter.startEpochDay
      val beforeEnd = filter.endEpochDay == null || epochDay <= filter.endEpochDay
      return afterStart && beforeEnd
    }

    val payload =
      SelectiveExportPayload(
        tasks = if (filter.includeTasks) taskDao.getAllTasks().filter { inRange(it.scheduledDateEpochDay) } else emptyList(),
        sessions = if (filter.includeSessions) timerSessionDao.getAllSessions().filter { it.status == SessionStatus.COMPLETED && inRange(it.dateEpochDay) } else emptyList(),
        timelineEntries = if (filter.includeTimeline) timelineEntryDao.getAll().filter { inRange(it.dateEpochDay) } else emptyList(),
        habits = if (filter.includeHabits) habitDao.getAll() else emptyList(),
        goals = if (filter.includeGoals) goalDao.getAll() else emptyList(),
        calendarEvents = if (filter.includeEvents) calendarEventDao.getAll().filter { !it.isDeleted && inRange(it.dateEpochDay) } else emptyList(),
        countdowns = if (filter.includeCountdowns) countdownDao.getAll().filter { inRange(it.targetEpochDay) } else emptyList(),
        journals = if (filter.includeSensitiveJournals) journalEntryDao.getAll().filter { inRange(it.dateEpochDay) } else emptyList(),
        moodEnergyEntries = if (filter.includeSensitiveMoodEnergy) moodEnergyDao.getAll().filter { inRange(it.dateEpochDay) } else emptyList(),
      )
    return json.encodeToString(SelectiveExportPayload.serializer(), payload)
  }

  suspend fun createSelectiveCsvExport(filter: ExportFilterOptions): String {
    fun inRange(epochDay: Long?): Boolean {
      if (epochDay == null) return true
      val afterStart = filter.startEpochDay == null || epochDay >= filter.startEpochDay
      val beforeEnd = filter.endEpochDay == null || epochDay <= filter.endEpochDay
      return afterStart && beforeEnd
    }

    val timeFormatter = DateTimeFormatter.ISO_LOCAL_TIME
    val zone = ZoneId.systemDefault()
    val rows = mutableListOf<String>()
    rows.add("Module,Record ID,Date,Title,Category,Details,MinutesOrValue,Status")

    if (filter.includeSessions) {
      timerSessionDao.getAllSessions()
        .filter { it.status == SessionStatus.COMPLETED && inRange(it.dateEpochDay) }
        .forEach { s ->
          val startStr = Instant.ofEpochMilli(s.startTimestampMillis).atZone(zone).toLocalTime().format(timeFormatter)
          rows.add(
            listOf(
              "Session",
              s.id.toString(),
              LocalDate.ofEpochDay(s.dateEpochDay).toString(),
              csvEscape(s.activityNameSnapshot),
              csvEscape(s.categoryNameSnapshot),
              csvEscape("${s.classificationName} ($startStr) ${s.notes}".trim()),
              String.format("%.2f", s.actualActiveSeconds / 60.0),
              s.status.name,
            ).joinToString(",")
          )
        }
    }

    if (filter.includeTasks) {
      taskDao.getAllTasks()
        .filter { !it.isTemplate && inRange(it.scheduledDateEpochDay) }
        .forEach { t ->
          rows.add(
            listOf(
              "Task",
              t.id.toString(),
              t.scheduledDateEpochDay?.let { LocalDate.ofEpochDay(it).toString() } ?: "",
              csvEscape(t.title),
              csvEscape(t.categoryNameSnapshot),
              csvEscape(t.notes.ifBlank { t.description }),
              t.targetDurationMinutes.toString(),
              if (t.isCompleted) "COMPLETED" else "OPEN",
            ).joinToString(",")
          )
        }
    }

    if (filter.includeTimeline) {
      timelineEntryDao.getAll().filter { inRange(it.dateEpochDay) }.forEach { tl ->
        rows.add(
          listOf(
            "Timeline",
            tl.id.toString(),
            LocalDate.ofEpochDay(tl.dateEpochDay).toString(),
            csvEscape(tl.title),
            csvEscape(tl.categoryNameSnapshot),
            csvEscape(tl.description),
            tl.durationMinutes.toString(),
            tl.status.name,
          ).joinToString(",")
        )
      }
    }

    if (filter.includeHabits) {
      habitDao.getAll().forEach { h ->
        rows.add(
          listOf(
            "Habit",
            h.id.toString(),
            "",
            csvEscape(h.title),
            csvEscape(h.habitType.label),
            csvEscape(h.scheduleType.label),
            h.dailyTargetCount.toString(),
            if (h.isArchived) "ARCHIVED" else "ACTIVE",
          ).joinToString(",")
        )
      }
    }

    if (filter.includeGoals) {
      goalDao.getAll().forEach { g ->
        rows.add(
          listOf(
            "Goal",
            g.id.toString(),
            g.deadlineEpochDay?.let { LocalDate.ofEpochDay(it).toString() } ?: "",
            csvEscape(g.title),
            csvEscape(g.categoryNameSnapshot),
            csvEscape("${g.currentValue}/${g.targetValue} ${g.unitLabel}"),
            g.currentValue.toString(),
            g.status.name,
          ).joinToString(",")
        )
      }
    }

    if (filter.includeEvents) {
      calendarEventDao.getAll().filter { !it.isDeleted && inRange(it.dateEpochDay) }.forEach { ev ->
        rows.add(
          listOf(
            "Event",
            ev.id.toString(),
            LocalDate.ofEpochDay(ev.dateEpochDay).toString(),
            csvEscape(ev.title),
            "Calendar",
            csvEscape(ev.location),
            ev.durationMinutes.toString(),
            ev.recurrenceType.name,
          ).joinToString(",")
        )
      }
    }

    if (filter.includeSensitiveJournals) {
      journalEntryDao.getAll().filter { inRange(it.dateEpochDay) }.forEach { j ->
        rows.add(
          listOf(
            "Journal",
            j.id.toString(),
            LocalDate.ofEpochDay(j.dateEpochDay).toString(),
            csvEscape(j.title.ifBlank { "Reflection" }),
            csvEscape(j.mood?.label ?: "Journal"),
            csvEscape(j.bodyText.ifBlank { j.accomplishedText }),
            if (j.isPrivate) "PRIVATE" else "PUBLIC",
            "SAVED",
          ).joinToString(",")
        )
      }
    }

    if (filter.includeSensitiveMoodEnergy) {
      moodEnergyDao.getAll().filter { inRange(it.dateEpochDay) }.forEach { m ->
        rows.add(
          listOf(
            "MoodEnergy",
            m.id.toString(),
            LocalDate.ofEpochDay(m.dateEpochDay).toString(),
            csvEscape(m.moodLabel.label),
            "Mood ${m.moodScore}/5",
            csvEscape(m.note),
            m.energyScore.toString(),
            csvEscape(m.contextTag),
          ).joinToString(",")
        )
      }
    }

    return rows.joinToString("\n")
  }

  private fun csvEscape(value: String): String {
    val clean = value.replace("\"", "\"\"")
    return "\"$clean\""
  }
}
