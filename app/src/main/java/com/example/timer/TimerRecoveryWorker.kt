package com.example.timer

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class TimerRecoveryWorker
@AssistedInject
constructor(
  @Assisted appContext: Context,
  @Assisted workerParams: WorkerParameters,
  private val timerEngine: TimerEngine,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    timerEngine.recoverActiveSession()
    timerEngine.tickOnce()
    return Result.success()
  }
}
