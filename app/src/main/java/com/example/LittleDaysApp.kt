package com.example

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.example.data.repository.LittleDaysRepository
import com.example.timer.TimerEngine
import com.example.timer.TimerNotificationHelper
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class LittleDaysApp : Application(), Configuration.Provider {

  @Inject lateinit var workerFactory: HiltWorkerFactory
  @Inject lateinit var repository: LittleDaysRepository
  @Inject lateinit var timerEngine: TimerEngine
  @Inject lateinit var notificationHelper: TimerNotificationHelper

  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  override val workManagerConfiguration: Configuration
    get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

  override fun onCreate() {
    super.onCreate()
    notificationHelper.createChannels()
    appScope.launch {
      repository.ensureSeeded()
      timerEngine.recoverActiveSession()
    }
  }
}
