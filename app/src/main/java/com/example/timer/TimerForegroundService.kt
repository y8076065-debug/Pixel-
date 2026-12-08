package com.example.timer

import android.app.Service
import android.content.Intent
import android.os.IBinder
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

@AndroidEntryPoint
class TimerForegroundService : Service() {

  @Inject lateinit var timerEngine: TimerEngine
  @Inject lateinit var notificationHelper: TimerNotificationHelper

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  companion object {
    const val ACTION_START_OR_SYNC = "com.example.timer.START_OR_SYNC"
    const val ACTION_PAUSE = "com.example.timer.PAUSE"
    const val ACTION_RESUME = "com.example.timer.RESUME"
    const val ACTION_FINISH = "com.example.timer.FINISH"
    const val ACTION_EXTEND_5M = "com.example.timer.EXTEND_5M"
  }

  override fun onCreate() {
    super.onCreate()
    notificationHelper.createChannels()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    val currentState = timerEngine.activeTimer.value ?: ActiveTimerUiState(activityName = "Activity")
    startForeground(
      TimerNotificationHelper.NOTIF_ID_ONGOING,
      notificationHelper.buildOngoingNotification(currentState),
    )

    serviceScope.launch {
      when (intent?.action) {
        ACTION_PAUSE -> timerEngine.pause()
        ACTION_RESUME -> timerEngine.resume()
        ACTION_FINISH -> {
          timerEngine.finishSession()
          stopSelf()
        }
        ACTION_EXTEND_5M -> {
          timerEngine.extendSession(5)
          timerEngine.tickOnce()
        }
        else -> {
          if (timerEngine.activeTimer.value == null) {
            timerEngine.recoverActiveSession()
          }
          if (timerEngine.activeTimer.value == null) {
            stopSelf()
          }
        }
      }
    }

    return START_STICKY
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onDestroy() {
    serviceScope.cancel()
    super.onDestroy()
  }
}
