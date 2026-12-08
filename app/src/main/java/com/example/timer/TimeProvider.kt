package com.example.timer

import android.os.SystemClock
import javax.inject.Inject
import javax.inject.Singleton

interface TimeProvider {
  fun wallTimeMillis(): Long
  fun elapsedRealtimeMillis(): Long
}

@Singleton
class SystemTimeProvider @Inject constructor() : TimeProvider {
  override fun wallTimeMillis(): Long = System.currentTimeMillis()
  override fun elapsedRealtimeMillis(): Long = SystemClock.elapsedRealtime()
}
