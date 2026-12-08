package com.example.timer

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.SessionStatus
import com.example.domain.model.TimerMode
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TimerNotificationHelper
@Inject
constructor(@ApplicationContext private val context: Context) {

  companion object {
    const val CHANNEL_ONGOING = "little_days_timer_ongoing"
    const val CHANNEL_ALERTS = "little_days_timer_alerts"
    const val CHANNEL_REMINDERS = "little_days_reminders"

    const val NOTIF_ID_ONGOING = 1001
    const val NOTIF_ID_COMPLETION = 1002
    const val NOTIF_ID_BREAK = 1003

    const val ACTION_OPEN_TIMER = "com.example.ACTION_OPEN_TIMER"
  }

  fun createChannels() {
    val manager = context.getSystemService(NotificationManager::class.java) ?: return

    val ongoingChannel =
      NotificationChannel(
        CHANNEL_ONGOING,
        context.getString(R.string.notif_channel_timer_ongoing_name),
        NotificationManager.IMPORTANCE_LOW,
      )
        .apply {
          description = context.getString(R.string.notif_channel_timer_ongoing_desc)
          setShowBadge(false)
        }

    val alertChannel =
      NotificationChannel(
        CHANNEL_ALERTS,
        context.getString(R.string.notif_channel_timer_alerts_name),
        NotificationManager.IMPORTANCE_HIGH,
      )
        .apply {
          description = context.getString(R.string.notif_channel_timer_alerts_desc)
          enableVibration(true)
        }

    val reminderChannel =
      NotificationChannel(
        CHANNEL_REMINDERS,
        context.getString(R.string.notif_channel_reminders_name),
        NotificationManager.IMPORTANCE_DEFAULT,
      )
        .apply { description = context.getString(R.string.notif_channel_reminders_desc) }

    manager.createNotificationChannels(listOf(ongoingChannel, alertChannel, reminderChannel))
  }

  fun hasPostNotificationPermission(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun buildOngoingNotification(state: ActiveTimerUiState): Notification {
    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        action = ACTION_OPEN_TIMER
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val openPending =
      PendingIntent.getActivity(
        context,
        10,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val isRunning = state.status == SessionStatus.RUNNING
    val toggleActionIntent =
      Intent(context, TimerForegroundService::class.java).apply {
        action =
          if (isRunning) TimerForegroundService.ACTION_PAUSE
          else TimerForegroundService.ACTION_RESUME
      }
    val togglePending =
      PendingIntent.getService(
        context,
        11,
        toggleActionIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val finishIntent =
      Intent(context, TimerForegroundService::class.java).apply {
        action = TimerForegroundService.ACTION_FINISH
      }
    val finishPending =
      PendingIntent.getService(
        context,
        12,
        finishIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val timeDisplay =
      if (state.timerMode == TimerMode.COUNTDOWN) {
        if (state.remainingSeconds > 0L) {
          "${formatDuration(state.remainingSeconds)} left • ${formatDuration(state.elapsedSeconds)} elapsed"
        } else {
          "Target reached • ${formatDuration(state.elapsedSeconds)} elapsed"
        }
      } else {
        "Stopwatch • ${formatDuration(state.elapsedSeconds)}"
      }

    val statusPrefix = if (isRunning) "Tracking" else "Paused"
    val breakSuffix =
      if (state.isBreakRunning) " • Break ${formatDuration(state.breakRemainingSeconds)}" else ""

    return NotificationCompat.Builder(context, CHANNEL_ONGOING)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("$statusPrefix: ${state.activityName}")
      .setContentText("$timeDisplay$breakSuffix")
      .setContentIntent(openPending)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setSilent(true)
      .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .addAction(
        0,
        if (isRunning) "Pause" else "Resume",
        togglePending,
      )
      .addAction(0, "Finish", finishPending)
      .build()
  }

  fun showTargetReachedNotification(activityName: String, targetMinutes: Int) {
    if (!hasPostNotificationPermission()) return
    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        action = ACTION_OPEN_TIMER
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val openPending =
      PendingIntent.getActivity(
        context,
        20,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val extendIntent =
      Intent(context, TimerForegroundService::class.java).apply {
        action = TimerForegroundService.ACTION_EXTEND_5M
      }
    val extendPending =
      PendingIntent.getService(
        context,
        21,
        extendIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val finishIntent =
      Intent(context, TimerForegroundService::class.java).apply {
        action = TimerForegroundService.ACTION_FINISH
      }
    val finishPending =
      PendingIntent.getService(
        context,
        22,
        finishIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ALERTS)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle("Target reached: $activityName")
        .setContentText("You completed your ${targetMinutes}m goal. Finish or extend your pace.")
        .setContentIntent(openPending)
        .setAutoCancel(true)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .addAction(0, "+5m Extend", extendPending)
        .addAction(0, "Finish", finishPending)
        .build()

    NotificationManagerCompat.from(context).notify(NOTIF_ID_COMPLETION, notification)
  }

  fun showBreakCompletedNotification() {
    if (!hasPostNotificationPermission()) return
    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        action = ACTION_OPEN_TIMER
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val openPending =
      PendingIntent.getActivity(
        context,
        30,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ALERTS)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle("Break complete")
        .setContentText("Ready when you are to resume your activity.")
        .setContentIntent(openPending)
        .setAutoCancel(true)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .build()

    NotificationManagerCompat.from(context).notify(NOTIF_ID_BREAK, notification)
  }

  fun updateOngoingNotification(state: ActiveTimerUiState) {
    if (!hasPostNotificationPermission()) return
    NotificationManagerCompat.from(context)
      .notify(NOTIF_ID_ONGOING, buildOngoingNotification(state))
  }

  fun cancelAllTimerNotifications() {
    val nm = NotificationManagerCompat.from(context)
    nm.cancel(NOTIF_ID_ONGOING)
    nm.cancel(NOTIF_ID_COMPLETION)
    nm.cancel(NOTIF_ID_BREAK)
  }
}

fun formatDuration(totalSeconds: Long): String {
  val safe = totalSeconds.coerceAtLeast(0L)
  val hours = safe / 3600L
  val minutes = (safe % 3600L) / 60L
  val seconds = safe % 60L
  return if (hours > 0L) {
    String.format("%d:%02d:%02d", hours, minutes, seconds)
  } else {
    String.format("%02d:%02d", minutes, seconds)
  }
}
