package com.example.di

import android.content.Context
import androidx.room.Room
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
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.serialization.json.Json

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

  @Provides
  @Singleton
  fun provideDatabase(@ApplicationContext context: Context): LittleDaysDatabase {
    return Room.databaseBuilder(
        context,
        LittleDaysDatabase::class.java,
        LittleDaysDatabase.DATABASE_NAME,
      )
      .addMigrations(*LittleDaysDatabase.MIGRATIONS)
      .build()
  }

  @Provides fun provideCategoryDao(db: LittleDaysDatabase): CategoryDao = db.categoryDao()
  @Provides fun provideClassificationDao(db: LittleDaysDatabase): ClassificationDao = db.classificationDao()
  @Provides fun provideTaskDao(db: LittleDaysDatabase): TaskDao = db.taskDao()
  @Provides fun provideDailyPlanDao(db: LittleDaysDatabase): DailyPlanDao = db.dailyPlanDao()
  @Provides fun provideTimerSessionDao(db: LittleDaysDatabase): TimerSessionDao = db.timerSessionDao()
  @Provides fun provideDailyJournalDao(db: LittleDaysDatabase): DailyJournalDao = db.dailyJournalDao()

  @Provides fun provideSubtaskDao(db: LittleDaysDatabase): SubtaskDao = db.subtaskDao()
  @Provides fun provideTimelineEntryDao(db: LittleDaysDatabase): TimelineEntryDao = db.timelineEntryDao()
  @Provides fun provideHabitDao(db: LittleDaysDatabase): HabitDao = db.habitDao()
  @Provides fun provideHabitCheckInDao(db: LittleDaysDatabase): HabitCheckInDao = db.habitCheckInDao()
  @Provides fun provideCalendarEventDao(db: LittleDaysDatabase): CalendarEventDao = db.calendarEventDao()
  @Provides fun provideCapturedItemDao(db: LittleDaysDatabase): CapturedItemDao = db.capturedItemDao()
  @Provides fun provideGoalDao(db: LittleDaysDatabase): GoalDao = db.goalDao()
  @Provides fun provideGoalMilestoneDao(db: LittleDaysDatabase): GoalMilestoneDao = db.goalMilestoneDao()
  @Provides fun provideGoalProgressLogDao(db: LittleDaysDatabase): GoalProgressLogDao = db.goalProgressLogDao()
  @Provides fun provideCountdownDao(db: LittleDaysDatabase): CountdownDao = db.countdownDao()
  @Provides fun provideJournalEntryDao(db: LittleDaysDatabase): JournalEntryDao = db.journalEntryDao()
  @Provides fun provideManualMemoryDao(db: LittleDaysDatabase): ManualMemoryDao = db.manualMemoryDao()
  @Provides fun provideMoodEnergyDao(db: LittleDaysDatabase): MoodEnergyDao = db.moodEnergyDao()
  @Provides fun provideQuoteDao(db: LittleDaysDatabase): QuoteDao = db.quoteDao()
  @Provides fun provideRoutineDao(db: LittleDaysDatabase): RoutineDao = db.routineDao()
  @Provides fun provideRoutineStepDao(db: LittleDaysDatabase): RoutineStepDao = db.routineStepDao()
  @Provides fun provideRoutineSessionDao(db: LittleDaysDatabase): RoutineSessionDao = db.routineSessionDao()
  @Provides fun provideBreakRecordDao(db: LittleDaysDatabase): BreakRecordDao = db.breakRecordDao()

  @Provides
  @Singleton
  fun provideJson(): Json = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
    encodeDefaults = true
  }
}
