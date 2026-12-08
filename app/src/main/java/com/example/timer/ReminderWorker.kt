package com.example.timer

import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.preferences.UserPreferencesRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

enum class ReminderKind {
  TASK,
  HABIT,
  EVENT,
  ROUTINE,
  COUNTDOWN,
}

@HiltWorker
class ReminderWorker
@AssistedInject
constructor(
  @Assisted private val context: Context,
  @Assisted params: WorkerParameters,
  private val preferencesRepository: UserPreferencesRepository,
  private val notificationHelper: TimerNotificationHelper,
) : CoroutineWorker(context, params) {

  override suspend fun doWork(): Result {
    val prefs = preferencesRepository.preferences.first()
    if (!prefs.notificationsEnabled) return Result.success()

    val kindName = inputData.getString(KEY_KIND) ?: return Result.success()
    val kind = runCatching { ReminderKind.valueOf(kindName) }.getOrNull() ?: return Result.success()
    val remPrefs = prefs.reminderPreferences
    val kindEnabled =
      when (kind) {
        ReminderKind.TASK -> remPrefs.taskRemindersEnabled
        ReminderKind.HABIT -> remPrefs.habitRemindersEnabled
        ReminderKind.EVENT -> remPrefs.eventRemindersEnabled
        ReminderKind.ROUTINE -> remPrefs.routineRemindersEnabled
        ReminderKind.COUNTDOWN -> remPrefs.countdownRemindersEnabled
      }
    if (!kindEnabled) return Result.success()

    if (!notificationHelper.hasPostNotificationPermission()) return Result.success()

    val title = inputData.getString(KEY_TITLE) ?: "Little Days Reminder"
    val body = inputData.getString(KEY_BODY) ?: "Gentle nudge for your planned rhythm."
    val notifId = inputData.getInt(KEY_NOTIF_ID, 2001)

    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val openPending =
      android.app.PendingIntent.getActivity(
        context,
        notifId,
        openIntent,
        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, TimerNotificationHelper.CHANNEL_REMINDERS)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(title)
        .setContentText(body)
        .setContentIntent(openPending)
        .setAutoCancel(true)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .build()

    NotificationManagerCompat.from(context).notify(notifId, notification)
    return Result.success()
  }

  companion object {
    const val KEY_KIND = "reminder_kind"
    const val KEY_TITLE = "reminder_title"
    const val KEY_BODY = "reminder_body"
    const val KEY_NOTIF_ID = "reminder_notif_id"
  }
}

@Singleton
class ReminderScheduler
@Inject
constructor(
  @ApplicationContext private val context: Context,
) {
  fun scheduleReminder(
    kind: ReminderKind,
    recordId: Long,
    title: String,
    body: String,
    targetDate: LocalDate,
    minutesFromMidnight: Int,
  ) {
    runCatching {
      val clampedMins = minutesFromMidnight.coerceIn(0, 1439)
      val targetDt =
        LocalDateTime.of(targetDate, LocalTime.of(clampedMins / 60, clampedMins % 60))
      val now = LocalDateTime.now()
      val delayMillis = Duration.between(now, targetDt).toMillis()
      if (delayMillis <= 5_000L) return

      val uniqueName = "ld_rem_${kind.name}_$recordId"
      val data =
        Data.Builder()
          .putString(ReminderWorker.KEY_KIND, kind.name)
          .putString(ReminderWorker.KEY_TITLE, title)
          .putString(ReminderWorker.KEY_BODY, body)
          .putInt(ReminderWorker.KEY_NOTIF_ID, (kind.ordinal + 1) * 10000 + (recordId % 9999).toInt())
          .build()

      val request =
        OneTimeWorkRequestBuilder<ReminderWorker>()
          .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
          .setInputData(data)
          .build()

      WorkManager.getInstance(context)
        .enqueueUniqueWork(uniqueName, ExistingWorkPolicy.REPLACE, request)
    }
  }

  fun cancelReminder(kind: ReminderKind, recordId: Long) {
    runCatching {
      WorkManager.getInstance(context).cancelUniqueWork("ld_rem_${kind.name}_$recordId")
    }
  }
}
