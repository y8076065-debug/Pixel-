package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.BreakRecordEntity
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.CapturedItemEntity
import com.example.data.local.entity.CountdownEntity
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
import com.example.data.local.entity.TimelineEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SubtaskDao {
  @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY sortOrder ASC, id ASC")
  fun observeForTask(taskId: Long): Flow<List<SubtaskEntity>>

  @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY sortOrder ASC, id ASC")
  suspend fun getForTask(taskId: Long): List<SubtaskEntity>

  @Query("SELECT * FROM subtasks ORDER BY taskId ASC, sortOrder ASC, id ASC")
  fun observeAll(): Flow<List<SubtaskEntity>>

  @Query("SELECT * FROM subtasks ORDER BY id ASC")
  suspend fun getAll(): List<SubtaskEntity>

  @Query("SELECT * FROM subtasks WHERE title LIKE '%' || :q || '%' ORDER BY id DESC LIMIT 50")
  suspend fun search(q: String): List<SubtaskEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(subtask: SubtaskEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(subtasks: List<SubtaskEntity>)

  @Update suspend fun update(subtask: SubtaskEntity)

  @Query("DELETE FROM subtasks WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM subtasks WHERE taskId = :taskId")
  suspend fun deleteByTaskId(taskId: Long)
}

@Dao
interface TimelineEntryDao {
  @Query("SELECT * FROM timeline_entries WHERE dateEpochDay = :epochDay ORDER BY isAllDay DESC, startMinutesFromMidnight ASC, id ASC")
  fun observeForDate(epochDay: Long): Flow<List<TimelineEntryEntity>>

  @Query("SELECT * FROM timeline_entries WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay ORDER BY dateEpochDay ASC, startMinutesFromMidnight ASC")
  fun observeInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<TimelineEntryEntity>>

  @Query("SELECT * FROM timeline_entries ORDER BY dateEpochDay DESC, startMinutesFromMidnight ASC")
  fun observeAll(): Flow<List<TimelineEntryEntity>>

  @Query("SELECT * FROM timeline_entries ORDER BY id ASC")
  suspend fun getAll(): List<TimelineEntryEntity>

  @Query("SELECT * FROM timeline_entries WHERE id = :id")
  suspend fun getById(id: Long): TimelineEntryEntity?

  @Query("SELECT * FROM timeline_entries WHERE title LIKE '%' || :q || '%' OR description LIKE '%' || :q || '%' ORDER BY dateEpochDay DESC LIMIT 50")
  suspend fun search(q: String): List<TimelineEntryEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entry: TimelineEntryEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(entries: List<TimelineEntryEntity>)

  @Update suspend fun update(entry: TimelineEntryEntity)

  @Query("DELETE FROM timeline_entries WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface HabitDao {
  @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY sortOrder ASC, id ASC")
  fun observeActive(): Flow<List<HabitEntity>>

  @Query("SELECT * FROM habits ORDER BY sortOrder ASC, id ASC")
  fun observeAll(): Flow<List<HabitEntity>>

  @Query("SELECT * FROM habits ORDER BY id ASC")
  suspend fun getAll(): List<HabitEntity>

  @Query("SELECT * FROM habits WHERE id = :id")
  suspend fun getById(id: Long): HabitEntity?

  @Query("UPDATE habits SET linkedGoalId = NULL WHERE linkedGoalId = :goalId")
  suspend fun unlinkGoal(goalId: Long)

  @Query("SELECT * FROM habits WHERE title LIKE '%' || :q || '%' OR description LIKE '%' || :q || '%' ORDER BY id DESC LIMIT 50")
  suspend fun search(q: String): List<HabitEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(habit: HabitEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(habits: List<HabitEntity>)

  @Update suspend fun update(habit: HabitEntity)

  @Query("DELETE FROM habits WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface HabitCheckInDao {
  @Query("SELECT * FROM habit_checkins ORDER BY dateEpochDay DESC, id DESC")
  fun observeAll(): Flow<List<HabitCheckInEntity>>

  @Query("SELECT * FROM habit_checkins WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
  fun observeInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<HabitCheckInEntity>>

  @Query("SELECT * FROM habit_checkins WHERE habitId = :habitId ORDER BY dateEpochDay DESC")
  fun observeForHabit(habitId: Long): Flow<List<HabitCheckInEntity>>

  @Query("SELECT * FROM habit_checkins WHERE habitId = :habitId AND dateEpochDay = :epochDay LIMIT 1")
  suspend fun getForHabitAndDate(habitId: Long, epochDay: Long): HabitCheckInEntity?

  @Query("SELECT * FROM habit_checkins ORDER BY id ASC")
  suspend fun getAll(): List<HabitCheckInEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(checkIn: HabitCheckInEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(checkIns: List<HabitCheckInEntity>)

  @Update suspend fun update(checkIn: HabitCheckInEntity)

  @Query("DELETE FROM habit_checkins WHERE habitId = :habitId")
  suspend fun deleteForHabit(habitId: Long)

  @Query("DELETE FROM habit_checkins WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface CalendarEventDao {
  @Query("SELECT * FROM calendar_events WHERE isDeleted = 0 ORDER BY dateEpochDay ASC, startMinutesFromMidnight ASC")
  fun observeAll(): Flow<List<CalendarEventEntity>>

  @Query("SELECT * FROM calendar_events ORDER BY id ASC")
  suspend fun getAll(): List<CalendarEventEntity>

  @Query("SELECT * FROM calendar_events WHERE id = :id")
  suspend fun getById(id: Long): CalendarEventEntity?

  @Query("SELECT * FROM calendar_events WHERE isDeleted = 0 AND (title LIKE '%' || :q || '%' OR description LIKE '%' || :q || '%' OR location LIKE '%' || :q || '%') ORDER BY dateEpochDay DESC LIMIT 50")
  suspend fun search(q: String): List<CalendarEventEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(event: CalendarEventEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(events: List<CalendarEventEntity>)

  @Update suspend fun update(event: CalendarEventEntity)

  @Query("DELETE FROM calendar_events WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM calendar_events WHERE seriesId = :seriesId")
  suspend fun deleteBySeriesId(seriesId: Long)
}

@Dao
interface CapturedItemDao {
  @Query("SELECT * FROM captured_items WHERE status = 'INBOX' ORDER BY isPinned DESC, createdAtMillis DESC")
  fun observeInbox(): Flow<List<CapturedItemEntity>>

  @Query("SELECT * FROM captured_items ORDER BY isPinned DESC, createdAtMillis DESC")
  fun observeAll(): Flow<List<CapturedItemEntity>>

  @Query("SELECT * FROM captured_items ORDER BY id ASC")
  suspend fun getAll(): List<CapturedItemEntity>

  @Query("SELECT * FROM captured_items WHERE id = :id")
  suspend fun getById(id: Long): CapturedItemEntity?

  @Query("SELECT * FROM captured_items WHERE content LIKE '%' || :q || '%' ORDER BY createdAtMillis DESC LIMIT 50")
  suspend fun search(q: String): List<CapturedItemEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(item: CapturedItemEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(items: List<CapturedItemEntity>)

  @Update suspend fun update(item: CapturedItemEntity)

  @Query("DELETE FROM captured_items WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface GoalDao {
  @Query("SELECT * FROM goals WHERE status != 'ARCHIVED' ORDER BY sortOrder ASC, id DESC")
  fun observeActive(): Flow<List<GoalEntity>>

  @Query("SELECT * FROM goals ORDER BY sortOrder ASC, id DESC")
  fun observeAll(): Flow<List<GoalEntity>>

  @Query("SELECT * FROM goals ORDER BY id ASC")
  suspend fun getAll(): List<GoalEntity>

  @Query("SELECT * FROM goals WHERE id = :id")
  suspend fun getById(id: Long): GoalEntity?

  @Query("SELECT * FROM goals WHERE title LIKE '%' || :q || '%' OR description LIKE '%' || :q || '%' ORDER BY updatedAtMillis DESC LIMIT 50")
  suspend fun search(q: String): List<GoalEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(goal: GoalEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(goals: List<GoalEntity>)

  @Update suspend fun update(goal: GoalEntity)

  @Query("DELETE FROM goals WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface GoalMilestoneDao {
  @Query("SELECT * FROM goal_milestones WHERE goalId = :goalId ORDER BY sortOrder ASC, id ASC")
  fun observeForGoal(goalId: Long): Flow<List<GoalMilestoneEntity>>

  @Query("SELECT * FROM goal_milestones ORDER BY goalId ASC, sortOrder ASC")
  fun observeAll(): Flow<List<GoalMilestoneEntity>>

  @Query("SELECT * FROM goal_milestones ORDER BY id ASC")
  suspend fun getAll(): List<GoalMilestoneEntity>

  @Query("SELECT * FROM goal_milestones WHERE goalId = :goalId ORDER BY sortOrder ASC")
  suspend fun getForGoal(goalId: Long): List<GoalMilestoneEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(milestone: GoalMilestoneEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(milestones: List<GoalMilestoneEntity>)

  @Update suspend fun update(milestone: GoalMilestoneEntity)

  @Query("DELETE FROM goal_milestones WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM goal_milestones WHERE goalId = :goalId")
  suspend fun deleteForGoal(goalId: Long)
}

@Dao
interface GoalProgressLogDao {
  @Query("SELECT * FROM goal_progress_logs WHERE goalId = :goalId ORDER BY createdAtMillis DESC")
  fun observeForGoal(goalId: Long): Flow<List<GoalProgressLogEntity>>

  @Query("SELECT * FROM goal_progress_logs ORDER BY createdAtMillis DESC")
  fun observeAll(): Flow<List<GoalProgressLogEntity>>

  @Query("SELECT * FROM goal_progress_logs ORDER BY id ASC")
  suspend fun getAll(): List<GoalProgressLogEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(log: GoalProgressLogEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(logs: List<GoalProgressLogEntity>)

  @Query("DELETE FROM goal_progress_logs WHERE goalId = :goalId")
  suspend fun deleteForGoal(goalId: Long)
}

@Dao
interface CountdownDao {
  @Query("SELECT * FROM countdowns WHERE isArchived = 0 ORDER BY targetEpochDay ASC, id ASC")
  fun observeActive(): Flow<List<CountdownEntity>>

  @Query("SELECT * FROM countdowns ORDER BY targetEpochDay ASC")
  fun observeAll(): Flow<List<CountdownEntity>>

  @Query("SELECT * FROM countdowns ORDER BY id ASC")
  suspend fun getAll(): List<CountdownEntity>

  @Query("SELECT * FROM countdowns WHERE id = :id")
  suspend fun getById(id: Long): CountdownEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(countdown: CountdownEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(countdowns: List<CountdownEntity>)

  @Update suspend fun update(countdown: CountdownEntity)

  @Query("DELETE FROM countdowns WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface JournalEntryDao {
  @Query("SELECT * FROM journal_entries WHERE dateEpochDay = :epochDay ORDER BY createdAtMillis DESC")
  fun observeForDate(epochDay: Long): Flow<List<JournalEntryEntity>>

  @Query("SELECT * FROM journal_entries ORDER BY dateEpochDay DESC, createdAtMillis DESC")
  fun observeAll(): Flow<List<JournalEntryEntity>>

  @Query("SELECT * FROM journal_entries WHERE isPrivate = 0 ORDER BY dateEpochDay DESC, createdAtMillis DESC")
  fun observePublic(): Flow<List<JournalEntryEntity>>

  @Query("SELECT * FROM journal_entries ORDER BY id ASC")
  suspend fun getAll(): List<JournalEntryEntity>

  @Query("SELECT * FROM journal_entries WHERE id = :id")
  suspend fun getById(id: Long): JournalEntryEntity?

  @Query("SELECT * FROM journal_entries WHERE title LIKE '%' || :q || '%' OR bodyText LIKE '%' || :q || '%' OR accomplishedText LIKE '%' || :q || '%' OR tagsCsv LIKE '%' || :q || '%' ORDER BY dateEpochDay DESC LIMIT 50")
  suspend fun search(q: String): List<JournalEntryEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entry: JournalEntryEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(entries: List<JournalEntryEntity>)

  @Update suspend fun update(entry: JournalEntryEntity)

  @Query("DELETE FROM journal_entries WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface ManualMemoryDao {
  @Query("SELECT * FROM manual_memories ORDER BY dateEpochDay DESC, createdAtMillis DESC")
  fun observeAll(): Flow<List<ManualMemoryEntity>>

  @Query("SELECT * FROM manual_memories ORDER BY id ASC")
  suspend fun getAll(): List<ManualMemoryEntity>

  @Query("SELECT * FROM manual_memories WHERE title LIKE '%' || :q || '%' OR caption LIKE '%' || :q || '%' OR tagsCsv LIKE '%' || :q || '%' ORDER BY dateEpochDay DESC LIMIT 50")
  suspend fun search(q: String): List<ManualMemoryEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(memory: ManualMemoryEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(memories: List<ManualMemoryEntity>)

  @Update suspend fun update(memory: ManualMemoryEntity)

  @Query("DELETE FROM manual_memories WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface MoodEnergyDao {
  @Query("SELECT * FROM mood_energy_entries ORDER BY timestampMillis DESC")
  fun observeAll(): Flow<List<MoodEnergyEntryEntity>>

  @Query("SELECT * FROM mood_energy_entries WHERE dateEpochDay = :epochDay ORDER BY timestampMillis DESC")
  fun observeForDate(epochDay: Long): Flow<List<MoodEnergyEntryEntity>>

  @Query("SELECT * FROM mood_energy_entries WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay ORDER BY timestampMillis ASC")
  fun observeInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<MoodEnergyEntryEntity>>

  @Query("SELECT * FROM mood_energy_entries ORDER BY id ASC")
  suspend fun getAll(): List<MoodEnergyEntryEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entry: MoodEnergyEntryEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(entries: List<MoodEnergyEntryEntity>)

  @Query("DELETE FROM mood_energy_entries WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface QuoteDao {
  @Query("SELECT * FROM quotes ORDER BY isFavorite DESC, id ASC")
  fun observeAll(): Flow<List<QuoteEntity>>

  @Query("SELECT * FROM quotes ORDER BY id ASC")
  suspend fun getAll(): List<QuoteEntity>

  @Query("SELECT COUNT(*) FROM quotes")
  suspend fun count(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(quote: QuoteEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(quotes: List<QuoteEntity>)

  @Update suspend fun update(quote: QuoteEntity)

  @Query("DELETE FROM quotes WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface RoutineDao {
  @Query("SELECT * FROM routines WHERE isArchived = 0 ORDER BY sortOrder ASC, id ASC")
  fun observeActive(): Flow<List<RoutineEntity>>

  @Query("SELECT * FROM routines ORDER BY id ASC")
  suspend fun getAll(): List<RoutineEntity>

  @Query("SELECT COUNT(*) FROM routines")
  suspend fun count(): Int

  @Query("SELECT * FROM routines WHERE id = :id")
  suspend fun getById(id: Long): RoutineEntity?

  @Query("SELECT * FROM routines WHERE title LIKE '%' || :q || '%' OR description LIKE '%' || :q || '%' ORDER BY id DESC LIMIT 50")
  suspend fun search(q: String): List<RoutineEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(routine: RoutineEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(routines: List<RoutineEntity>)

  @Update suspend fun update(routine: RoutineEntity)

  @Query("DELETE FROM routines WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface RoutineStepDao {
  @Query("SELECT * FROM routine_steps WHERE routineId = :routineId ORDER BY sortOrder ASC, id ASC")
  fun observeForRoutine(routineId: Long): Flow<List<RoutineStepEntity>>

  @Query("SELECT * FROM routine_steps ORDER BY routineId ASC, sortOrder ASC, id ASC")
  fun observeAll(): Flow<List<RoutineStepEntity>>

  @Query("SELECT * FROM routine_steps WHERE routineId = :routineId ORDER BY sortOrder ASC, id ASC")
  suspend fun getForRoutine(routineId: Long): List<RoutineStepEntity>

  @Query("SELECT * FROM routine_steps ORDER BY id ASC")
  suspend fun getAll(): List<RoutineStepEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(step: RoutineStepEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(steps: List<RoutineStepEntity>)

  @Update suspend fun update(step: RoutineStepEntity)

  @Query("DELETE FROM routine_steps WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM routine_steps WHERE routineId = :routineId")
  suspend fun deleteForRoutine(routineId: Long)
}

@Dao
interface RoutineSessionDao {
  @Query("SELECT * FROM routine_sessions ORDER BY startedAtMillis DESC")
  fun observeAll(): Flow<List<RoutineSessionEntity>>

  @Query("SELECT * FROM routine_sessions WHERE dateEpochDay = :epochDay ORDER BY startedAtMillis DESC")
  fun observeForDate(epochDay: Long): Flow<List<RoutineSessionEntity>>

  @Query("SELECT * FROM routine_sessions ORDER BY id ASC")
  suspend fun getAll(): List<RoutineSessionEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(session: RoutineSessionEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(sessions: List<RoutineSessionEntity>)
}

@Dao
interface BreakRecordDao {
  @Query("SELECT * FROM break_records ORDER BY startedAtMillis DESC")
  fun observeAll(): Flow<List<BreakRecordEntity>>

  @Query("SELECT * FROM break_records WHERE dateEpochDay = :epochDay ORDER BY startedAtMillis DESC")
  fun observeForDate(epochDay: Long): Flow<List<BreakRecordEntity>>

  @Query("SELECT * FROM break_records WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay ORDER BY startedAtMillis DESC")
  fun observeInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<BreakRecordEntity>>

  @Query("SELECT * FROM break_records ORDER BY id ASC")
  suspend fun getAll(): List<BreakRecordEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(record: BreakRecordEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(records: List<BreakRecordEntity>)

  @Query("DELETE FROM break_records WHERE id = :id")
  suspend fun deleteById(id: Long)
}
