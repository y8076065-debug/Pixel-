package com.example.timer

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.local.BreakRecordDao
import com.example.data.local.DailyPlanDao
import com.example.data.local.TimerSessionDao
import com.example.data.local.entity.BreakRecordEntity
import com.example.data.local.entity.DailyPlanEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.model.BreakKind
import com.example.domain.model.BreakStatus
import com.example.domain.model.ClassificationKind
import com.example.domain.model.SessionStatus
import com.example.domain.model.TimerMode
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class ActiveTimerUiState(
  val sessionId: Long = 0L,
  val taskId: Long? = null,
  val dailyPlanId: Long? = null,
  val linkedGoalId: Long? = null,
  val linkedRoutineSessionId: Long? = null,
  val activityName: String = "",
  val categoryName: String = "",
  val classificationName: String = "",
  val classificationKind: ClassificationKind = ClassificationKind.PRODUCTIVE,
  val colorHex: String = "#BDA8E8",
  val iconKey: String = "timer",
  val timerMode: TimerMode = TimerMode.COUNTDOWN,
  val status: SessionStatus = SessionStatus.RUNNING,
  val targetDurationSeconds: Long = 0L,
  val elapsedSeconds: Long = 0L,
  val remainingSeconds: Long = 0L,
  val targetReached: Boolean = false,
  val isQuickActivity: Boolean = false,
  val notes: String = "",
  val isBreakRunning: Boolean = false,
  val breakRemainingSeconds: Long = 0L,
  val breakSecondsTotal: Long = 0L,
) {
  val progressFraction: Float
    get() =
      if (timerMode == TimerMode.COUNTDOWN && targetDurationSeconds > 0L) {
        (elapsedSeconds.toFloat() / targetDurationSeconds.toFloat()).coerceIn(0f, 1f)
      } else {
        ((elapsedSeconds % 3600L).toFloat() / 3600f).coerceIn(0f, 1f)
      }
}

data class StandaloneBreakUiState(
  val kind: BreakKind = BreakKind.SHORT_BREAK,
  val plannedMinutes: Int = 5,
  val remainingSeconds: Long = 300L,
  val totalPlannedSeconds: Long = 300L,
  val startedAtMillis: Long = 0L,
  val note: String = "",
)

sealed class StartSessionResult {
  data class Started(val sessionId: Long) : StartSessionResult()
  data class AlreadyActive(val activeName: String) : StartSessionResult()
}

@Singleton
class TimerEngine
@Inject
constructor(
  @ApplicationContext private val context: Context,
  private val timerSessionDao: TimerSessionDao,
  private val dailyPlanDao: DailyPlanDao,
  private val preferencesRepository: UserPreferencesRepository,
  private val notificationHelper: TimerNotificationHelper,
  private val timeProvider: TimeProvider,
  private val breakRecordDao: BreakRecordDao? = null,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val mutex = Mutex()

  private val _activeTimer = MutableStateFlow<ActiveTimerUiState?>(null)
  val activeTimer: StateFlow<ActiveTimerUiState?> = _activeTimer.asStateFlow()

  private val _standaloneBreak = MutableStateFlow<StandaloneBreakUiState?>(null)
  val standaloneBreak: StateFlow<StandaloneBreakUiState?> = _standaloneBreak.asStateFlow()

  private var tickJob: Job? = null
  private var standaloneBreakJob: Job? = null

  private var breakEndElapsedMillis: Long? = null
  private var breakAccumulatedSeconds: Long = 0L
  private var breakLastTickElapsedMillis: Long? = null
  private var activeBreakStartWallMillis: Long? = null
  private var activeBreakPlannedMinutes: Int = 0
  private var activeBreakKind: BreakKind = BreakKind.SHORT_BREAK
  private var activeBreakSegmentSeconds: Long = 0L

  private var standaloneBreakEndElapsedMillis: Long? = null

  companion object {
    private const val RECOVERY_WORK_NAME = "little_days_timer_recovery"
  }

  suspend fun recoverActiveSession() {
    mutex.withLock {
      val existing = timerSessionDao.getActiveSession() ?: run {
        _activeTimer.value = null
        return
      }
      val recovered = recalculateSessionForRecovery(existing)
      if (recovered != existing) {
        timerSessionDao.update(recovered)
      }
      emitFromEntity(recovered)
      if (recovered.status == SessionStatus.RUNNING) {
        startTickLoopLocked()
        startForegroundServiceSafe()
        scheduleRecoveryCheck(recovered)
      }
    }
  }

  private fun recalculateSessionForRecovery(session: TimerSessionEntity): TimerSessionEntity {
    if (session.status != SessionStatus.RUNNING) return session
    val nowElapsed = timeProvider.elapsedRealtimeMillis()
    val lastElapsed = session.lastResumedElapsedRealtimeMillis ?: nowElapsed
    if (nowElapsed < lastElapsed) {
      val nowWall = timeProvider.wallTimeMillis()
      val lastWall = session.lastResumedWallMillis ?: nowWall
      val wallDelta = (nowWall - lastWall).coerceAtLeast(0L).coerceAtMost(12 * 3600 * 1000L)
      return session.copy(
        accumulatedActiveMillisBeforeCurrentRun =
          session.accumulatedActiveMillisBeforeCurrentRun + wallDelta,
        lastResumedElapsedRealtimeMillis = nowElapsed,
        lastResumedWallMillis = nowWall,
      )
    }
    return session
  }

  suspend fun startFromDailyPlan(
    plan: DailyPlanEntity,
    mode: TimerMode = plan.defaultTimerMode,
    linkedGoalId: Long? = null,
  ): StartSessionResult {
    return startSessionInternal(
      taskId = plan.taskId,
      dailyPlanId = plan.id,
      linkedGoalId = linkedGoalId,
      linkedRoutineSessionId = null,
      dateEpochDay = plan.dateEpochDay,
      activityName = plan.title,
      categoryName = plan.categoryName,
      classificationName = plan.classificationName,
      classificationKind = plan.classificationKind,
      colorHex = plan.colorHex,
      iconKey = plan.iconKey,
      timerMode = mode,
      targetDurationSeconds = plan.targetDurationMinutes.toLong() * 60L,
      isQuickActivity = false,
      notes = plan.description,
    )
  }

  suspend fun startQuickActivity(
    name: String,
    categoryName: String,
    classificationName: String,
    classificationKind: ClassificationKind,
    colorHex: String,
    iconKey: String,
    timerMode: TimerMode,
    targetMinutes: Int,
    notes: String = "",
    date: LocalDate = LocalDate.now(),
    linkedGoalId: Long? = null,
  ): StartSessionResult {
    return startSessionInternal(
      taskId = null,
      dailyPlanId = null,
      linkedGoalId = linkedGoalId,
      linkedRoutineSessionId = null,
      dateEpochDay = date.toEpochDay(),
      activityName = name.trim(),
      categoryName = categoryName,
      classificationName = classificationName,
      classificationKind = classificationKind,
      colorHex = colorHex,
      iconKey = iconKey,
      timerMode = timerMode,
      targetDurationSeconds = if (timerMode == TimerMode.COUNTDOWN) targetMinutes.toLong() * 60L else 0L,
      isQuickActivity = true,
      notes = notes,
    )
  }

  suspend fun startFocusSession(
    taskId: Long? = null,
    dailyPlanId: Long? = null,
    linkedGoalId: Long? = null,
    title: String,
    categoryName: String,
    classificationName: String,
    classificationKind: ClassificationKind,
    colorHex: String,
    iconKey: String,
    timerMode: TimerMode,
    targetMinutes: Int,
    notes: String = "",
    date: LocalDate = LocalDate.now(),
  ): StartSessionResult {
    return startSessionInternal(
      taskId = taskId,
      dailyPlanId = dailyPlanId,
      linkedGoalId = linkedGoalId,
      linkedRoutineSessionId = null,
      dateEpochDay = date.toEpochDay(),
      activityName = title.trim(),
      categoryName = categoryName,
      classificationName = classificationName,
      classificationKind = classificationKind,
      colorHex = colorHex,
      iconKey = iconKey,
      timerMode = timerMode,
      targetDurationSeconds = if (timerMode == TimerMode.COUNTDOWN) targetMinutes.coerceAtLeast(1).toLong() * 60L else 0L,
      isQuickActivity = taskId == null && dailyPlanId == null,
      notes = notes,
    )
  }

  private suspend fun startSessionInternal(
    taskId: Long?,
    dailyPlanId: Long?,
    linkedGoalId: Long?,
    linkedRoutineSessionId: Long?,
    dateEpochDay: Long,
    activityName: String,
    categoryName: String,
    classificationName: String,
    classificationKind: ClassificationKind,
    colorHex: String,
    iconKey: String,
    timerMode: TimerMode,
    targetDurationSeconds: Long,
    isQuickActivity: Boolean,
    notes: String,
  ): StartSessionResult {
    return mutex.withLock {
      val currentActive = timerSessionDao.getActiveSession()
      if (currentActive != null) {
        return@withLock StartSessionResult.AlreadyActive(currentActive.activityNameSnapshot)
      }

      // Stop any standalone break cleanly before starting focus
      standaloneBreakJob?.cancel()
      standaloneBreakJob = null
      standaloneBreakEndElapsedMillis = null
      _standaloneBreak.value = null

      val nowWall = timeProvider.wallTimeMillis()
      val nowElapsed = timeProvider.elapsedRealtimeMillis()
      val newSession =
        TimerSessionEntity(
          taskId = taskId,
          dailyPlanId = dailyPlanId,
          linkedGoalId = linkedGoalId,
          linkedRoutineSessionId = linkedRoutineSessionId,
          dateEpochDay = dateEpochDay,
          activityNameSnapshot = activityName,
          categoryNameSnapshot = categoryName,
          classificationName = classificationName,
          classificationKind = classificationKind,
          colorHex = colorHex,
          iconKey = iconKey,
          timerMode = timerMode,
          targetDurationSeconds = targetDurationSeconds,
          actualActiveSeconds = 0L,
          startTimestampMillis = nowWall,
          endTimestampMillis = null,
          lastResumedWallMillis = nowWall,
          lastResumedElapsedRealtimeMillis = nowElapsed,
          accumulatedActiveMillisBeforeCurrentRun = 0L,
          pausedCount = 0,
          status = SessionStatus.RUNNING,
          targetReachedNotified = false,
          isQuickActivity = isQuickActivity,
          notes = notes,
          breakSecondsTotal = 0L,
        )

      val id = timerSessionDao.startSingleActiveSession(newSession)
      val persisted = timerSessionDao.getById(id) ?: newSession.copy(id = id)
      breakEndElapsedMillis = null
      breakAccumulatedSeconds = 0L
      breakLastTickElapsedMillis = null
      activeBreakStartWallMillis = null
      activeBreakSegmentSeconds = 0L
      emitFromEntity(persisted)
      startTickLoopLocked()
      startForegroundServiceSafe()
      scheduleRecoveryCheck(persisted)
      StartSessionResult.Started(id)
    }
  }

  suspend fun pause() {
    mutex.withLock {
      val current = timerSessionDao.getActiveSession() ?: return
      if (current.status != SessionStatus.RUNNING) return

      val activeMillis = computeActiveMillis(current)
      val updated =
        current.copy(
          accumulatedActiveMillisBeforeCurrentRun = activeMillis,
          actualActiveSeconds = activeMillis / 1000L,
          lastResumedWallMillis = null,
          lastResumedElapsedRealtimeMillis = null,
          pausedCount = current.pausedCount + 1,
          status = SessionStatus.PAUSED,
        )
      timerSessionDao.update(updated)
      emitFromEntity(updated)
      notificationHelper.updateOngoingNotification(_activeTimer.value ?: return)
    }
  }

  suspend fun resume() {
    mutex.withLock {
      val current = timerSessionDao.getActiveSession() ?: return
      if (current.status != SessionStatus.PAUSED) return

      stopBreakLocked(timerSessionId = current.id, dateEpochDay = current.dateEpochDay, status = BreakStatus.COMPLETED)

      val nowWall = timeProvider.wallTimeMillis()
      val nowElapsed = timeProvider.elapsedRealtimeMillis()
      val updated =
        current.copy(
          lastResumedWallMillis = nowWall,
          lastResumedElapsedRealtimeMillis = nowElapsed,
          status = SessionStatus.RUNNING,
          breakSecondsTotal = breakAccumulatedSeconds,
        )
      timerSessionDao.update(updated)
      emitFromEntity(updated)
      startTickLoopLocked()
      startForegroundServiceSafe()
      scheduleRecoveryCheck(updated)
    }
  }

  suspend fun extendSession(extraMinutes: Int) {
    mutex.withLock {
      val current = timerSessionDao.getActiveSession() ?: return
      val extraSeconds = extraMinutes.toLong() * 60L
      val updated =
        current.copy(
          targetDurationSeconds = (current.targetDurationSeconds + extraSeconds).coerceAtLeast(60L),
          targetReachedNotified = false,
        )
      timerSessionDao.update(updated)
      emitFromEntity(updated)
      scheduleRecoveryCheck(updated)
    }
  }

  suspend fun extendBreak(extraMinutes: Int) {
    mutex.withLock {
      val bEnd = breakEndElapsedMillis
      if (bEnd != null) {
        val extraMillis = extraMinutes.coerceAtLeast(1).toLong() * 60_000L
        breakEndElapsedMillis = bEnd + extraMillis
        activeBreakPlannedMinutes += extraMinutes.coerceAtLeast(1)
        val current = timerSessionDao.getActiveSession() ?: return
        emitFromEntity(current)
      }
    }
  }

  suspend fun updateSessionNotes(notes: String) {
    mutex.withLock {
      val current = timerSessionDao.getActiveSession() ?: return
      val updated = current.copy(notes = notes)
      timerSessionDao.update(updated)
      emitFromEntity(updated)
    }
  }

  suspend fun startBreak(minutes: Int, kind: BreakKind = if (minutes >= 15) BreakKind.LONG_BREAK else BreakKind.SHORT_BREAK) {
    mutex.withLock {
      val current = timerSessionDao.getActiveSession() ?: return
      if (current.status == SessionStatus.RUNNING) {
        val activeMillis = computeActiveMillis(current)
        val paused =
          current.copy(
            accumulatedActiveMillisBeforeCurrentRun = activeMillis,
            actualActiveSeconds = activeMillis / 1000L,
            lastResumedWallMillis = null,
            lastResumedElapsedRealtimeMillis = null,
            pausedCount = current.pausedCount + 1,
            status = SessionStatus.PAUSED,
          )
        timerSessionDao.update(paused)
      }
      val nowElapsed = timeProvider.elapsedRealtimeMillis()
      breakEndElapsedMillis = nowElapsed + minutes.toLong() * 60_000L
      breakLastTickElapsedMillis = nowElapsed
      activeBreakStartWallMillis = timeProvider.wallTimeMillis()
      activeBreakPlannedMinutes = minutes
      activeBreakKind = kind
      activeBreakSegmentSeconds = 0L
      val refreshed = timerSessionDao.getActiveSession() ?: return
      emitFromEntity(refreshed)
      startTickLoopLocked()
    }
  }

  suspend fun stopBreak(skipped: Boolean = false) {
    mutex.withLock {
      val current = timerSessionDao.getActiveSession() ?: return
      stopBreakLocked(
        timerSessionId = current.id,
        dateEpochDay = current.dateEpochDay,
        status = if (skipped) BreakStatus.SKIPPED else BreakStatus.COMPLETED,
      )
      val updated = current.copy(breakSecondsTotal = breakAccumulatedSeconds)
      timerSessionDao.update(updated)
      emitFromEntity(updated)
    }
  }

  private suspend fun stopBreakLocked(
    timerSessionId: Long?,
    dateEpochDay: Long,
    status: BreakStatus,
  ) {
    val last = breakLastTickElapsedMillis
    if (last != null) {
      val now = timeProvider.elapsedRealtimeMillis()
      val segDelta = ((now - last).coerceAtLeast(0L) / 1000L)
      breakAccumulatedSeconds += segDelta
      activeBreakSegmentSeconds += segDelta
    }
    val startedAt = activeBreakStartWallMillis
    if (startedAt != null && breakRecordDao != null && (activeBreakSegmentSeconds > 0L || status == BreakStatus.SKIPPED)) {
      val nowWall = timeProvider.wallTimeMillis()
      breakRecordDao.insert(
        BreakRecordEntity(
          dateEpochDay = dateEpochDay,
          timerSessionId = timerSessionId,
          breakKind = activeBreakKind,
          plannedMinutes = activeBreakPlannedMinutes,
          actualSeconds = activeBreakSegmentSeconds,
          status = status,
          startedAtMillis = startedAt,
          endedAtMillis = nowWall,
        )
      )
    }
    breakEndElapsedMillis = null
    breakLastTickElapsedMillis = null
    activeBreakStartWallMillis = null
    activeBreakSegmentSeconds = 0L
  }

  // -------- Standalone Break Manager --------

  suspend fun startStandaloneBreak(
    kind: BreakKind,
    minutes: Int,
    note: String = "",
  ) {
    mutex.withLock {
      val safeMins = minutes.coerceIn(1, 60)
      val totalSec = safeMins.toLong() * 60L
      val nowElapsed = timeProvider.elapsedRealtimeMillis()
      val nowWall = timeProvider.wallTimeMillis()
      standaloneBreakEndElapsedMillis = nowElapsed + totalSec * 1000L
      _standaloneBreak.value =
        StandaloneBreakUiState(
          kind = kind,
          plannedMinutes = safeMins,
          remainingSeconds = totalSec,
          totalPlannedSeconds = totalSec,
          startedAtMillis = nowWall,
          note = note.trim(),
        )
      standaloneBreakJob?.cancel()
      standaloneBreakJob =
        scope.launch {
          while (isActive) {
            delay(1000L)
            tickStandaloneBreak()
            if (_standaloneBreak.value == null) break
          }
        }
    }
  }

  suspend fun extendStandaloneBreak(extraMinutes: Int) {
    mutex.withLock {
      val cur = _standaloneBreak.value ?: return
      val end = standaloneBreakEndElapsedMillis ?: return
      val extraSec = extraMinutes.coerceAtLeast(1).toLong() * 60L
      standaloneBreakEndElapsedMillis = end + extraSec * 1000L
      val rem = ((standaloneBreakEndElapsedMillis!! - timeProvider.elapsedRealtimeMillis()) / 1000L).coerceAtLeast(0L)
      _standaloneBreak.value =
        cur.copy(
          plannedMinutes = cur.plannedMinutes + extraMinutes.coerceAtLeast(1),
          remainingSeconds = rem,
          totalPlannedSeconds = cur.totalPlannedSeconds + extraSec,
        )
    }
  }

  suspend fun finishStandaloneBreak(skipped: Boolean = false) {
    mutex.withLock {
      val cur = _standaloneBreak.value ?: return
      val nowWall = timeProvider.wallTimeMillis()
      val actualSec = ((nowWall - cur.startedAtMillis).coerceAtLeast(0L) / 1000L)
      breakRecordDao?.insert(
        BreakRecordEntity(
          dateEpochDay = LocalDate.now().toEpochDay(),
          timerSessionId = null,
          breakKind = cur.kind,
          plannedMinutes = cur.plannedMinutes,
          actualSeconds = actualSec,
          status = if (skipped) BreakStatus.SKIPPED else BreakStatus.COMPLETED,
          startedAtMillis = cur.startedAtMillis,
          endedAtMillis = nowWall,
          note = cur.note,
        )
      )
      standaloneBreakJob?.cancel()
      standaloneBreakJob = null
      standaloneBreakEndElapsedMillis = null
      _standaloneBreak.value = null
    }
  }

  private suspend fun tickStandaloneBreak() {
    var completed = false
    mutex.withLock {
      val cur = _standaloneBreak.value ?: return
      val end = standaloneBreakEndElapsedMillis ?: return
      val rem = ((end - timeProvider.elapsedRealtimeMillis()) / 1000L).coerceAtLeast(0L)
      if (rem <= 0L) {
        completed = true
      } else {
        _standaloneBreak.value = cur.copy(remainingSeconds = rem)
      }
    }
    if (completed) {
      val prefs = preferencesRepository.preferences.first()
      if (prefs.notificationsEnabled) {
        notificationHelper.showBreakCompletedNotification()
      }
      finishStandaloneBreak(skipped = false)
    }
  }

  suspend fun finishSession(markPlanCompleted: Boolean = true): TimerSessionEntity? {
    return mutex.withLock {
      val current = timerSessionDao.getActiveSession() ?: return@withLock null
      stopBreakLocked(timerSessionId = current.id, dateEpochDay = current.dateEpochDay, status = BreakStatus.COMPLETED)
      val finalActiveMillis = computeActiveMillis(current)
      val finalActiveSeconds = (finalActiveMillis / 1000L).coerceAtLeast(1L)
      val nowWall = timeProvider.wallTimeMillis()

      timerSessionDao.finalizeSession(
        sessionId = current.id,
        actualActiveSeconds = finalActiveSeconds,
        endTimestampMillis = nowWall,
        notes = current.notes,
        breakSecondsTotal = breakAccumulatedSeconds,
        status = SessionStatus.COMPLETED,
      )

      if (markPlanCompleted && current.dailyPlanId != null) {
        val plan = dailyPlanDao.getById(current.dailyPlanId)
        if (plan != null && !plan.isCompleted) {
          dailyPlanDao.update(plan.copy(isCompleted = true))
        }
      }

      tickJob?.cancel()
      tickJob = null
      breakAccumulatedSeconds = 0L
      _activeTimer.value = null
      stopForegroundServiceSafe()
      cancelRecoveryCheck()
      notificationHelper.cancelAllTimerNotifications()

      timerSessionDao.getById(current.id)
    }
  }

  suspend fun discardActiveSession() {
    mutex.withLock {
      val current = timerSessionDao.getActiveSession() ?: return
      timerSessionDao.finalizeSession(
        sessionId = current.id,
        actualActiveSeconds = 0L,
        endTimestampMillis = timeProvider.wallTimeMillis(),
        notes = current.notes,
        breakSecondsTotal = 0L,
        status = SessionStatus.CANCELLED,
      )
      tickJob?.cancel()
      tickJob = null
      breakEndElapsedMillis = null
      breakLastTickElapsedMillis = null
      breakAccumulatedSeconds = 0L
      activeBreakStartWallMillis = null
      activeBreakSegmentSeconds = 0L
      _activeTimer.value = null
      stopForegroundServiceSafe()
      cancelRecoveryCheck()
      notificationHelper.cancelAllTimerNotifications()
    }
  }

  suspend fun tickOnce() {
    mutex.withLock {
      val current = timerSessionDao.getActiveSession()
      if (current == null) {
        tickJob?.cancel()
        tickJob = null
        _activeTimer.value = null
        return
      }

      val nowElapsed = timeProvider.elapsedRealtimeMillis()

      val bEnd = breakEndElapsedMillis
      if (bEnd != null) {
        val last = breakLastTickElapsedMillis ?: nowElapsed
        val segDelta = ((nowElapsed - last).coerceAtLeast(0L) / 1000L)
        breakAccumulatedSeconds += segDelta
        activeBreakSegmentSeconds += segDelta
        breakLastTickElapsedMillis = nowElapsed
        if (nowElapsed >= bEnd) {
          stopBreakLocked(timerSessionId = current.id, dateEpochDay = current.dateEpochDay, status = BreakStatus.COMPLETED)
          val prefs = preferencesRepository.preferences.first()
          if (prefs.notificationsEnabled) {
            notificationHelper.showBreakCompletedNotification()
          }
        }
      }

      val activeMillis = computeActiveMillis(current)
      val activeSeconds = activeMillis / 1000L
      var updated = current

      if (
        current.status == SessionStatus.RUNNING &&
          current.timerMode == TimerMode.COUNTDOWN &&
          current.targetDurationSeconds > 0L &&
          activeSeconds >= current.targetDurationSeconds &&
          !current.targetReachedNotified
      ) {
        updated = current.copy(targetReachedNotified = true, actualActiveSeconds = activeSeconds)
        timerSessionDao.update(updated)
        val prefs = preferencesRepository.preferences.first()
        if (prefs.notificationsEnabled) {
          notificationHelper.showTargetReachedNotification(
            activityName = current.activityNameSnapshot,
            targetMinutes = (current.targetDurationSeconds / 60L).toInt().coerceAtLeast(1),
          )
        }
      } else if (current.status == SessionStatus.RUNNING && activeSeconds % 10L == 0L) {
        updated = current.copy(actualActiveSeconds = activeSeconds)
        timerSessionDao.update(updated)
      }

      emitFromEntity(updated)
      if (updated.status == SessionStatus.RUNNING || breakEndElapsedMillis != null) {
        notificationHelper.updateOngoingNotification(_activeTimer.value ?: return)
      }
    }
  }

  private fun startTickLoopLocked() {
    if (tickJob?.isActive == true) return
    tickJob =
      scope.launch {
        while (isActive) {
          delay(1000L)
          tickOnce()
          val state = _activeTimer.value
          if (state == null || (state.status != SessionStatus.RUNNING && !state.isBreakRunning)) {
            break
          }
        }
      }
  }

  fun computeActiveMillis(session: TimerSessionEntity): Long {
    val base = session.accumulatedActiveMillisBeforeCurrentRun
    if (session.status != SessionStatus.RUNNING) return base
    val lastElapsed = session.lastResumedElapsedRealtimeMillis ?: return base
    val nowElapsed = timeProvider.elapsedRealtimeMillis()
    val delta = (nowElapsed - lastElapsed).coerceAtLeast(0L)
    return base + delta
  }

  private fun emitFromEntity(session: TimerSessionEntity) {
    val activeSeconds = computeActiveMillis(session) / 1000L
    val remaining =
      if (session.timerMode == TimerMode.COUNTDOWN) {
        (session.targetDurationSeconds - activeSeconds).coerceAtLeast(0L)
      } else {
        0L
      }
    val bEnd = breakEndElapsedMillis
    val bRem =
      if (bEnd != null) {
        ((bEnd - timeProvider.elapsedRealtimeMillis()) / 1000L).coerceAtLeast(0L)
      } else {
        0L
      }

    _activeTimer.value =
      ActiveTimerUiState(
        sessionId = session.id,
        taskId = session.taskId,
        dailyPlanId = session.dailyPlanId,
        linkedGoalId = session.linkedGoalId,
        linkedRoutineSessionId = session.linkedRoutineSessionId,
        activityName = session.activityNameSnapshot,
        categoryName = session.categoryNameSnapshot,
        classificationName = session.classificationName,
        classificationKind = session.classificationKind,
        colorHex = session.colorHex,
        iconKey = session.iconKey,
        timerMode = session.timerMode,
        status = session.status,
        targetDurationSeconds = session.targetDurationSeconds,
        elapsedSeconds = activeSeconds,
        remainingSeconds = remaining,
        targetReached =
          session.timerMode == TimerMode.COUNTDOWN &&
            session.targetDurationSeconds > 0L &&
            activeSeconds >= session.targetDurationSeconds,
        isQuickActivity = session.isQuickActivity,
        notes = session.notes,
        isBreakRunning = bEnd != null,
        breakRemainingSeconds = bRem,
        breakSecondsTotal = breakAccumulatedSeconds,
      )
  }

  private fun startForegroundServiceSafe() {
    runCatching {
      val intent =
        Intent(context, TimerForegroundService::class.java).apply {
          action = TimerForegroundService.ACTION_START_OR_SYNC
        }
      ContextCompat.startForegroundService(context, intent)
    }
  }

  private fun stopForegroundServiceSafe() {
    runCatching {
      val intent = Intent(context, TimerForegroundService::class.java)
      context.stopService(intent)
    }
  }

  private fun scheduleRecoveryCheck(session: TimerSessionEntity) {
    runCatching {
      val delaySeconds =
        if (session.timerMode == TimerMode.COUNTDOWN && session.targetDurationSeconds > 0L) {
          val elapsed = computeActiveMillis(session) / 1000L
          (session.targetDurationSeconds - elapsed).coerceAtLeast(15L)
        } else {
          300L
        }
      val request =
        OneTimeWorkRequestBuilder<TimerRecoveryWorker>()
          .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
          .build()
      WorkManager.getInstance(context)
        .enqueueUniqueWork(RECOVERY_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }
  }

  private fun cancelRecoveryCheck() {
    runCatching { WorkManager.getInstance(context).cancelUniqueWork(RECOVERY_WORK_NAME) }
  }
}
