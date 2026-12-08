package com.example.domain.planner

import com.example.data.local.entity.HabitCheckInEntity
import com.example.data.local.entity.HabitEntity
import com.example.domain.model.HabitCheckInStatus
import com.example.domain.model.HabitScheduleType
import com.example.domain.model.HabitType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class HabitStats(
  val currentStreak: Int,
  val longestStreak: Int,
  val completionRatePercent: Int,
  val completedThisWeek: Int,
  val targetThisWeek: Int,
  val isDueToday: Boolean,
)

object HabitStreakCalculator {

  fun isScheduledForDate(habit: HabitEntity, date: LocalDate): Boolean {
    val startEpoch = java.time.Instant.ofEpochMilli(habit.createdAtMillis)
      .atZone(java.time.ZoneId.systemDefault())
      .toLocalDate()
      .toEpochDay()
    if (date.toEpochDay() < startEpoch - 3650L) return false
    return when (habit.scheduleType) {
      HabitScheduleType.DAILY -> true
      HabitScheduleType.SPECIFIC_DAYS -> {
        val bit = 1 shl (date.dayOfWeek.value - 1)
        (habit.weekdaysMask and bit) != 0
      }
      HabitScheduleType.TIMES_PER_WEEK -> true
    }
  }

  fun computeStats(
    habit: HabitEntity,
    checkIns: List<HabitCheckInEntity>,
    today: LocalDate = LocalDate.now(),
  ): HabitStats {
    val byEpoch = checkIns.filter { it.habitId == habit.id }.associateBy { it.dateEpochDay }
    val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val completedThisWeek =
      (0L..6L).count { offset ->
        val c = byEpoch[weekStart.plusDays(offset).toEpochDay()]
        isSuccessful(habit, c)
      }

    if (habit.scheduleType == HabitScheduleType.TIMES_PER_WEEK) {
      val target = habit.targetTimesPerWeek.coerceIn(1, 7)
      // Weekly streaks
      var curWeekStart = weekStart
      var curStreak = 0
      val curDone =
        (0L..6L).count { off -> isSuccessful(habit, byEpoch[curWeekStart.plusDays(off).toEpochDay()]) }
      if (curDone >= target) {
        curStreak = 1
      }
      var prevWeek = curWeekStart.minusWeeks(1)
      var guard = 0
      while (guard < 104) {
        val cnt =
          (0L..6L).count { off -> isSuccessful(habit, byEpoch[prevWeek.plusDays(off).toEpochDay()]) }
        if (cnt >= target) {
          curStreak++
          prevWeek = prevWeek.minusWeeks(1)
          guard++
        } else {
          break
        }
      }

      var longest = curStreak
      var running = 0
      for (w in 25 downTo 0) {
        val ws = weekStart.minusWeeks(w.toLong())
        val cnt = (0L..6L).count { off -> isSuccessful(habit, byEpoch[ws.plusDays(off).toEpochDay()]) }
        if (cnt >= target) {
          running++
          if (running > longest) longest = running
        } else {
          running = 0
        }
      }

      val rate = ((completedThisWeek.toFloat() / target.toFloat()) * 100f).toInt().coerceIn(0, 100)
      return HabitStats(
        currentStreak = curStreak,
        longestStreak = longest,
        completionRatePercent = rate,
        completedThisWeek = completedThisWeek,
        targetThisWeek = target,
        isDueToday = completedThisWeek < target || byEpoch[today.toEpochDay()] != null,
      )
    }

    // DAILY or SPECIFIC_DAYS
    var currentStreak = 0
    val todayEpoch = today.toEpochDay()
    val todayEntry = byEpoch[todayEpoch]
    var cursor =
      if (isSuccessful(habit, todayEntry) || todayEntry?.status == HabitCheckInStatus.SKIPPED) {
        today
      } else {
        today.minusDays(1)
      }

    var steps = 0
    while (steps < 365) {
      if (!isScheduledForDate(habit, cursor)) {
        cursor = cursor.minusDays(1)
        steps++
        continue
      }
      val entry = byEpoch[cursor.toEpochDay()]
      if (isSuccessful(habit, entry)) {
        currentStreak++
        cursor = cursor.minusDays(1)
      } else if (entry?.status == HabitCheckInStatus.SKIPPED) {
        // Skipped keeps streak intact without incrementing
        cursor = cursor.minusDays(1)
      } else {
        break
      }
      steps++
    }

    // Longest streak over last 180 days
    var longest = currentStreak
    var run = 0
    var scheduledTotal = 0
    var completedTotal = 0
    for (offset in 89 downTo 0) {
      val d = today.minusDays(offset.toLong())
      if (!isScheduledForDate(habit, d)) continue
      val e = byEpoch[d.toEpochDay()]
      if (e?.status != HabitCheckInStatus.SKIPPED) {
        scheduledTotal++
      }
      if (isSuccessful(habit, e)) {
        run++
        completedTotal++
        if (run > longest) longest = run
      } else if (e?.status != HabitCheckInStatus.SKIPPED) {
        run = 0
      }
    }

    val rate =
      if (scheduledTotal == 0) 0
      else ((completedTotal.toFloat() / scheduledTotal.toFloat()) * 100f).toInt().coerceIn(0, 100)

    val dueDaysInWeek =
      (0L..6L).count { offset -> isScheduledForDate(habit, weekStart.plusDays(offset)) }.coerceAtLeast(1)

    return HabitStats(
      currentStreak = currentStreak,
      longestStreak = longest,
      completionRatePercent = rate,
      completedThisWeek = completedThisWeek,
      targetThisWeek = dueDaysInWeek,
      isDueToday = isScheduledForDate(habit, today),
    )
  }

  private fun isSuccessful(habit: HabitEntity, entry: HabitCheckInEntity?): Boolean {
    if (entry == null) return false
    if (entry.status != HabitCheckInStatus.COMPLETED) return false
    return if (habit.habitType == HabitType.QUIT) true
    else entry.completedCount >= habit.dailyTargetCount.coerceAtLeast(1)
  }
}
