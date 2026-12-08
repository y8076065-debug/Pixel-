package com.example.data.export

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
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.DefaultSeedData
import com.example.domain.model.SessionStatus
import com.example.domain.model.UserPreferences
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class LittleDaysBackup(
  val schemaVersion: Int = 1,
  val appName: String = "Little Days",
  val exportedAtMillis: Long = System.currentTimeMillis(),
  val categories: List<CategoryEntity> = emptyList(),
  val classifications: List<ClassificationEntity> = emptyList(),
  val tasks: List<TaskEntity> = emptyList(),
  val dailyPlans: List<DailyPlanEntity> = emptyList(),
  val timerSessions: List<TimerSessionEntity> = emptyList(),
  val journals: List<DailyJournalEntity> = emptyList(),
  val preferences: UserPreferences? = null,
)

sealed class RestoreResult {
  data class Success(
    val tasksCount: Int,
    val sessionsCount: Int,
    val journalsCount: Int,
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
) {
  suspend fun createJsonBackup(): String {
    val backup =
      LittleDaysBackup(
        schemaVersion = 1,
        exportedAtMillis = System.currentTimeMillis(),
        categories = categoryDao.getAll(),
        classifications = classificationDao.getAll(),
        tasks = taskDao.getAllTasks(),
        dailyPlans = dailyPlanDao.getAllPlans(),
        timerSessions = timerSessionDao.getAllSessions(),
        journals = dailyJournalDao.getAll(),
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
      require(parsed.schemaVersion in 1..1) {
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

  suspend fun restoreFromJson(rawJson: String): RestoreResult {
    val parsed =
      validateBackupJson(rawJson).getOrElse { err ->
        return RestoreResult.InvalidBackup(err.message ?: "Could not parse backup file.")
      }

    database.withTransaction {
      database.clearAllTables()
      val cats = parsed.categories.ifEmpty { DefaultSeedData.defaultCategories }
      val classes = parsed.classifications.ifEmpty { DefaultSeedData.defaultClassifications }
      classificationDao.insertAll(classes)
      categoryDao.insertAll(cats)
      if (parsed.tasks.isNotEmpty()) taskDao.insertAll(parsed.tasks)
      if (parsed.dailyPlans.isNotEmpty()) dailyPlanDao.insertAll(parsed.dailyPlans)
      if (parsed.timerSessions.isNotEmpty()) timerSessionDao.insertAll(parsed.timerSessions)
      if (parsed.journals.isNotEmpty()) dailyJournalDao.insertAll(parsed.journals)
    }

    parsed.preferences?.let { preferencesRepository.restorePreferences(it) }

    return RestoreResult.Success(
      tasksCount = parsed.tasks.size,
      sessionsCount = parsed.timerSessions.size,
      journalsCount = parsed.journals.size,
    )
  }

  suspend fun createCsvExport(): String {
    val sessions =
      timerSessionDao.getAllSessions().filter { it.status == SessionStatus.COMPLETED }
    val timeFormatter = DateTimeFormatter.ISO_LOCAL_TIME
    val zone = ZoneId.systemDefault()
    val header =
      "Session ID,Date,Activity,Category,Classification,Mode,Target Minutes,Tracked Minutes,Tracked Seconds,Start Time,End Time,Quick Activity,Notes"
    val rows =
      sessions.map { s ->
        val dateStr = LocalDate.ofEpochDay(s.dateEpochDay).toString()
        val startStr =
          Instant.ofEpochMilli(s.startTimestampMillis).atZone(zone).toLocalTime().format(timeFormatter)
        val endStr =
          s.endTimestampMillis?.let {
            Instant.ofEpochMilli(it).atZone(zone).toLocalTime().format(timeFormatter)
          } ?: ""
        val targetMin = s.targetDurationSeconds / 60.0
        val trackedMin = String.format("%.2f", s.actualActiveSeconds / 60.0)
        listOf(
            s.id.toString(),
            csvEscape(dateStr),
            csvEscape(s.activityNameSnapshot),
            csvEscape(s.categoryNameSnapshot),
            csvEscape(s.classificationName),
            s.timerMode.name,
            String.format("%.1f", targetMin),
            trackedMin,
            s.actualActiveSeconds.toString(),
            csvEscape(startStr),
            csvEscape(endStr),
            s.isQuickActivity.toString(),
            csvEscape(s.notes),
          )
          .joinToString(",")
      }
    return (listOf(header) + rows).joinToString("\n")
  }

  private fun csvEscape(value: String): String {
    val clean = value.replace("\"", "\"\"")
    return "\"$clean\""
  }
}
