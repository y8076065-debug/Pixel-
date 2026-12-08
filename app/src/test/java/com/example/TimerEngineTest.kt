package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LittleDaysDatabase
import com.example.data.local.entity.DailyPlanEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.model.ClassificationKind
import com.example.domain.model.SessionStatus
import com.example.domain.model.TimerMode
import com.example.timer.StartSessionResult
import com.example.timer.TimeProvider
import com.example.timer.TimerEngine
import com.example.timer.TimerNotificationHelper
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TimerEngineTest {

  private class FakeTimeProvider(
    var wallMillis: Long = 1_700_000_000_000L,
    var elapsedMillis: Long = 100_000L,
  ) : TimeProvider {
    override fun wallTimeMillis(): Long = wallMillis
    override fun elapsedRealtimeMillis(): Long = elapsedMillis

    fun advanceBoth(seconds: Long) {
      wallMillis += seconds * 1000L
      elapsedMillis += seconds * 1000L
    }
  }

  private lateinit var context: Context
  private lateinit var db: LittleDaysDatabase
  private lateinit var timeProvider: FakeTimeProvider
  private lateinit var prefsRepo: UserPreferencesRepository
  private lateinit var notifHelper: TimerNotificationHelper
  private lateinit var engine: TimerEngine

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db =
      Room.inMemoryDatabaseBuilder(context, LittleDaysDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    timeProvider = FakeTimeProvider()
    prefsRepo = UserPreferencesRepository(context)
    notifHelper = TimerNotificationHelper(context)
    engine =
      TimerEngine(
        context = context,
        timerSessionDao = db.timerSessionDao(),
        dailyPlanDao = db.dailyPlanDao(),
        preferencesRepository = prefsRepo,
        notificationHelper = notifHelper,
        timeProvider = timeProvider,
      )
  }

  @After
  fun tearDown() {
    db.close()
  }

  private suspend fun insertSamplePlan(): DailyPlanEntity {
    val plan =
      DailyPlanEntity(
        dateEpochDay = LocalDate.now().toEpochDay(),
        title = "Deep Reading",
        categoryName = "Reading",
        classificationName = "Leisure",
        classificationKind = ClassificationKind.LEISURE,
        targetDurationMinutes = 10,
        colorHex = "#D6C5F0",
        iconKey = "book",
      )
    val id = db.dailyPlanDao().insert(plan)
    return plan.copy(id = id)
  }

  @Test
  fun `countdown tracks elapsed and remaining excluding paused duration`() = runTest {
    val plan = insertSamplePlan()
    val startRes = engine.startFromDailyPlan(plan, TimerMode.COUNTDOWN)
    assertTrue(startRes is StartSessionResult.Started)

    // Run for 120 seconds
    timeProvider.advanceBoth(120)
    engine.tickOnce()
    var state = engine.activeTimer.value!!
    assertEquals(120L, state.elapsedSeconds)
    assertEquals(480L, state.remainingSeconds)

    // Pause for 300 seconds — paused time must NOT count!
    engine.pause()
    timeProvider.advanceBoth(300)
    engine.tickOnce()
    state = engine.activeTimer.value!!
    assertEquals(SessionStatus.PAUSED, state.status)
    assertEquals(120L, state.elapsedSeconds)
    assertEquals(480L, state.remainingSeconds)

    // Resume for 60 more seconds
    engine.resume()
    timeProvider.advanceBoth(60)
    engine.tickOnce()
    state = engine.activeTimer.value!!
    assertEquals(180L, state.elapsedSeconds)
    assertEquals(420L, state.remainingSeconds)

    // Extend by 5 minutes
    engine.extendSession(5)
    state = engine.activeTimer.value!!
    assertEquals(720L, state.remainingSeconds)

    val finished = engine.finishSession(markPlanCompleted = true)
    assertNotNull(finished)
    assertEquals(180L, finished!!.actualActiveSeconds)
    assertEquals(SessionStatus.COMPLETED, finished.status)
    assertNull(engine.activeTimer.value)
    assertTrue(db.dailyPlanDao().getById(plan.id)!!.isCompleted)
  }

  @Test
  fun `stopwatch counts upward and ignores device wall clock jumps`() = runTest {
    val res =
      engine.startQuickActivity(
        name = "Video Editing",
        categoryName = "Learning",
        classificationName = "Productive",
        classificationKind = ClassificationKind.PRODUCTIVE,
        colorHex = "#BDA8E8",
        iconKey = "code",
        timerMode = TimerMode.STOPWATCH,
        targetMinutes = 0,
      )
    assertTrue(res is StartSessionResult.Started)

    // User manually changes device wall clock backward/forward by 2 hours; monotonic elapsed moves 45s
    timeProvider.wallMillis += 7_200_000L
    timeProvider.elapsedMillis += 45_000L
    engine.tickOnce()

    val state = engine.activeTimer.value!!
    assertEquals(45L, state.elapsedSeconds)

    val completed = engine.finishSession()
    assertEquals(45L, completed!!.actualActiveSeconds)
    assertTrue(completed.isQuickActivity)
  }

  @Test
  fun `prevents duplicate active sessions and recovers after process restart`() = runTest {
    val plan = insertSamplePlan()
    val first = engine.startFromDailyPlan(plan, TimerMode.COUNTDOWN)
    assertTrue(first is StartSessionResult.Started)

    // Attempting second session must be blocked
    val second =
      engine.startQuickActivity(
        name = "Another Task",
        categoryName = "Work",
        classificationName = "Productive",
        classificationKind = ClassificationKind.PRODUCTIVE,
        colorHex = "#B6D2EF",
        iconKey = "laptop",
        timerMode = TimerMode.STOPWATCH,
        targetMinutes = 0,
      )
    assertTrue(second is StartSessionResult.AlreadyActive)

    // Simulate process kill & new TimerEngine instance after 90 seconds
    timeProvider.advanceBoth(90)
    val recoveredEngine =
      TimerEngine(
        context = context,
        timerSessionDao = db.timerSessionDao(),
        dailyPlanDao = db.dailyPlanDao(),
        preferencesRepository = prefsRepo,
        notificationHelper = notifHelper,
        timeProvider = timeProvider,
      )
    recoveredEngine.recoverActiveSession()

    val recoveredState = recoveredEngine.activeTimer.value
    assertNotNull(recoveredState)
    assertEquals("Deep Reading", recoveredState!!.activityName)
    assertEquals(90L, recoveredState.elapsedSeconds)
    assertEquals(1, db.timerSessionDao().getAllActiveSessions().size)
  }
}
