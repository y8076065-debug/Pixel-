package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ClassificationEntity
import com.example.data.local.entity.DailyJournalEntity
import com.example.data.local.entity.DailyPlanEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.domain.model.SessionStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
  @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
  fun observeAll(): Flow<List<CategoryEntity>>

  @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
  suspend fun getAll(): List<CategoryEntity>

  @Query("SELECT COUNT(*) FROM categories")
  suspend fun count(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(category: CategoryEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(categories: List<CategoryEntity>)

  @Update suspend fun update(category: CategoryEntity)

  @Delete suspend fun delete(category: CategoryEntity)
}

@Dao
interface ClassificationDao {
  @Query("SELECT * FROM classifications ORDER BY id ASC")
  fun observeAll(): Flow<List<ClassificationEntity>>

  @Query("SELECT * FROM classifications ORDER BY id ASC")
  suspend fun getAll(): List<ClassificationEntity>

  @Query("SELECT COUNT(*) FROM classifications")
  suspend fun count(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(classification: ClassificationEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(classifications: List<ClassificationEntity>)

  @Update suspend fun update(classification: ClassificationEntity)

  @Delete suspend fun delete(classification: ClassificationEntity)
}

@Dao
interface TaskDao {
  @Query("SELECT * FROM tasks WHERE isArchived = 0 AND isTemplate = 0 ORDER BY sortOrder ASC, id ASC")
  fun observeActiveTasks(): Flow<List<TaskEntity>>

  @Query("SELECT * FROM tasks WHERE isTemplate = 0 ORDER BY sortOrder ASC, id ASC")
  fun observeAllTasks(): Flow<List<TaskEntity>>

  @Query("SELECT * FROM tasks WHERE isArchived = 1 AND isTemplate = 0 ORDER BY updatedAtMillis DESC")
  fun observeArchivedTasks(): Flow<List<TaskEntity>>

  @Query("SELECT * FROM tasks WHERE isArchived = 0 AND isTemplate = 1 ORDER BY sortOrder ASC, id ASC")
  fun observeTemplates(): Flow<List<TaskEntity>>

  @Query("SELECT * FROM tasks WHERE isArchived = 0 AND isTemplate = 0 ORDER BY sortOrder ASC, id ASC")
  suspend fun getActiveTasks(): List<TaskEntity>

  @Query("SELECT * FROM tasks ORDER BY id ASC")
  suspend fun getAllTasks(): List<TaskEntity>

  @Query("SELECT * FROM tasks WHERE id = :id")
  suspend fun getById(id: Long): TaskEntity?

  @Query("SELECT * FROM tasks WHERE linkedGoalId = :goalId")
  fun observeByGoal(goalId: Long): Flow<List<TaskEntity>>

  @Query("UPDATE tasks SET linkedGoalId = NULL WHERE linkedGoalId = :goalId")
  suspend fun unlinkGoal(goalId: Long)

  @Query("DELETE FROM tasks WHERE id IN (:ids)")
  suspend fun deleteByIds(ids: List<Long>)

  @Query("UPDATE tasks SET isArchived = 1, updatedAtMillis = :nowMillis WHERE id IN (:ids)")
  suspend fun archiveByIds(ids: List<Long>, nowMillis: Long = System.currentTimeMillis())

  @Query("SELECT * FROM tasks WHERE isTemplate = 0 AND (title LIKE '%' || :q || '%' OR description LIKE '%' || :q || '%' OR notes LIKE '%' || :q || '%' OR tagsCsv LIKE '%' || :q || '%') ORDER BY updatedAtMillis DESC LIMIT 50")
  suspend fun searchTasks(q: String): List<TaskEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(task: TaskEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(tasks: List<TaskEntity>)

  @Update suspend fun update(task: TaskEntity)

  @Query("DELETE FROM tasks WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface DailyPlanDao {
  @Query(
    "SELECT * FROM daily_plans WHERE dateEpochDay = :dateEpochDay AND isDismissedFromDate = 0 ORDER BY sortOrder ASC, id ASC"
  )
  fun observeForDate(dateEpochDay: Long): Flow<List<DailyPlanEntity>>

  @Query("SELECT * FROM daily_plans WHERE dateEpochDay = :dateEpochDay ORDER BY sortOrder ASC, id ASC")
  suspend fun getAllIncludingDismissedForDate(dateEpochDay: Long): List<DailyPlanEntity>

  @Query(
    "SELECT * FROM daily_plans WHERE dateEpochDay = :dateEpochDay AND isDismissedFromDate = 0 ORDER BY sortOrder ASC, id ASC"
  )
  suspend fun getVisibleForDate(dateEpochDay: Long): List<DailyPlanEntity>

  @Query("SELECT * FROM daily_plans WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay AND isDismissedFromDate = 0")
  fun observeInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<DailyPlanEntity>>

  @Query("SELECT * FROM daily_plans ORDER BY dateEpochDay ASC, sortOrder ASC")
  suspend fun getAllPlans(): List<DailyPlanEntity>

  @Query("SELECT * FROM daily_plans WHERE id = :id")
  suspend fun getById(id: Long): DailyPlanEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(plan: DailyPlanEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(plans: List<DailyPlanEntity>)

  @Update suspend fun update(plan: DailyPlanEntity)

  @Update suspend fun updateAll(plans: List<DailyPlanEntity>)

  @Query("DELETE FROM daily_plans WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM daily_plans WHERE taskId = :taskId AND dateEpochDay >= :fromEpochDay AND isCompleted = 0")
  suspend fun deleteFutureUncompletedForTask(taskId: Long, fromEpochDay: Long)
}

@Dao
interface TimerSessionDao {
  @Query("SELECT * FROM timer_sessions WHERE status IN ('RUNNING', 'PAUSED') ORDER BY id DESC LIMIT 1")
  fun observeActiveSession(): Flow<TimerSessionEntity?>

  @Query("SELECT * FROM timer_sessions WHERE status IN ('RUNNING', 'PAUSED') ORDER BY id DESC LIMIT 1")
  suspend fun getActiveSession(): TimerSessionEntity?

  @Query("SELECT * FROM timer_sessions WHERE status IN ('RUNNING', 'PAUSED')")
  suspend fun getAllActiveSessions(): List<TimerSessionEntity>

  @Query(
    "SELECT * FROM timer_sessions WHERE dateEpochDay = :dateEpochDay AND status = 'COMPLETED' ORDER BY startTimestampMillis DESC"
  )
  fun observeCompletedForDate(dateEpochDay: Long): Flow<List<TimerSessionEntity>>

  @Query(
    "SELECT * FROM timer_sessions WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay AND status = 'COMPLETED' ORDER BY startTimestampMillis DESC"
  )
  fun observeCompletedInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<TimerSessionEntity>>

  @Query("SELECT * FROM timer_sessions WHERE status = 'COMPLETED' ORDER BY startTimestampMillis DESC")
  fun observeAllCompleted(): Flow<List<TimerSessionEntity>>

  @Query("SELECT * FROM timer_sessions WHERE status IN ('COMPLETED', 'CANCELLED') ORDER BY startTimestampMillis DESC LIMIT :limit")
  fun observeRecentFinished(limit: Int = 50): Flow<List<TimerSessionEntity>>

  @Query("SELECT * FROM timer_sessions WHERE status = 'COMPLETED' AND (activityNameSnapshot LIKE '%' || :q || '%' OR notes LIKE '%' || :q || '%' OR categoryNameSnapshot LIKE '%' || :q || '%') ORDER BY startTimestampMillis DESC LIMIT 50")
  suspend fun searchCompletedSessions(q: String): List<TimerSessionEntity>

  @Query("UPDATE timer_sessions SET linkedGoalId = NULL WHERE linkedGoalId = :goalId")
  suspend fun unlinkGoal(goalId: Long)

  @Query("SELECT * FROM timer_sessions ORDER BY startTimestampMillis DESC")
  suspend fun getAllSessions(): List<TimerSessionEntity>

  @Query("SELECT * FROM timer_sessions WHERE id = :id")
  suspend fun getById(id: Long): TimerSessionEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(session: TimerSessionEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(sessions: List<TimerSessionEntity>)

  @Update suspend fun update(session: TimerSessionEntity)

  @Query("DELETE FROM timer_sessions WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Transaction
  suspend fun startSingleActiveSession(session: TimerSessionEntity): Long {
    val existing = getAllActiveSessions()
    if (existing.isNotEmpty()) {
      return existing.first().id
    }
    return insert(session)
  }

  @Transaction
  suspend fun finalizeSession(
    sessionId: Long,
    actualActiveSeconds: Long,
    endTimestampMillis: Long,
    notes: String,
    breakSecondsTotal: Long,
    status: SessionStatus,
  ) {
    val current = getById(sessionId) ?: return
    if (current.status == SessionStatus.COMPLETED || current.status == SessionStatus.CANCELLED) {
      return
    }
    update(
      current.copy(
        actualActiveSeconds = actualActiveSeconds,
        endTimestampMillis = endTimestampMillis,
        lastResumedWallMillis = null,
        lastResumedElapsedRealtimeMillis = null,
        status = status,
        notes = notes,
        breakSecondsTotal = breakSecondsTotal,
      )
    )
  }
}

@Dao
interface DailyJournalDao {
  @Query("SELECT * FROM daily_journals WHERE dateEpochDay = :dateEpochDay")
  fun observeForDate(dateEpochDay: Long): Flow<DailyJournalEntity?>

  @Query("SELECT * FROM daily_journals WHERE dateEpochDay = :dateEpochDay")
  suspend fun getForDate(dateEpochDay: Long): DailyJournalEntity?

  @Query("SELECT * FROM daily_journals ORDER BY dateEpochDay DESC")
  fun observeAll(): Flow<List<DailyJournalEntity>>

  @Query("SELECT * FROM daily_journals ORDER BY dateEpochDay DESC")
  suspend fun getAll(): List<DailyJournalEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(journal: DailyJournalEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(journals: List<DailyJournalEntity>)
}
