package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ClassificationEntity
import com.example.data.local.entity.DailyJournalEntity
import com.example.data.local.entity.DailyPlanEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TimerSessionEntity

@Database(
  entities =
    [
      CategoryEntity::class,
      ClassificationEntity::class,
      TaskEntity::class,
      DailyPlanEntity::class,
      TimerSessionEntity::class,
      DailyJournalEntity::class,
    ],
  version = 1,
  exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class LittleDaysDatabase : RoomDatabase() {
  abstract fun categoryDao(): CategoryDao
  abstract fun classificationDao(): ClassificationDao
  abstract fun taskDao(): TaskDao
  abstract fun dailyPlanDao(): DailyPlanDao
  abstract fun timerSessionDao(): TimerSessionDao
  abstract fun dailyJournalDao(): DailyJournalDao

  companion object {
    const val DATABASE_NAME = "little_days.db"

    // Non-destructive migration registry for schema evolution across releases
    val MIGRATIONS: Array<Migration> =
      arrayOf(
        object : Migration(1, 2) {
          override fun migrate(db: SupportSQLiteDatabase) {
            // Reserved for future additive schema changes without data loss
          }
        }
      )
  }
}
