package com.example.di

import android.content.Context
import androidx.room.Room
import com.example.data.local.CategoryDao
import com.example.data.local.ClassificationDao
import com.example.data.local.DailyJournalDao
import com.example.data.local.DailyPlanDao
import com.example.data.local.LittleDaysDatabase
import com.example.data.local.TaskDao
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

  @Provides
  fun provideClassificationDao(db: LittleDaysDatabase): ClassificationDao = db.classificationDao()

  @Provides fun provideTaskDao(db: LittleDaysDatabase): TaskDao = db.taskDao()

  @Provides fun provideDailyPlanDao(db: LittleDaysDatabase): DailyPlanDao = db.dailyPlanDao()

  @Provides fun provideTimerSessionDao(db: LittleDaysDatabase): TimerSessionDao = db.timerSessionDao()

  @Provides fun provideDailyJournalDao(db: LittleDaysDatabase): DailyJournalDao = db.dailyJournalDao()

  @Provides
  @Singleton
  fun provideJson(): Json = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
    encodeDefaults = true
  }
}
