package com.example.domain.analytics

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.entity.BreakRecordEntity
import com.example.data.local.entity.HabitCheckInEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.MoodEnergyEntryEntity
import com.example.data.local.entity.TimelineEntryEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.domain.model.SessionStatus
import com.example.ui.components.Formatters
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

data class WrappedPeriodSummary(
  val periodLabel: String,
  val year: Int,
  val monthOrNull: Int?,
  val totalFocusSeconds: Long,
  val totalBreakSeconds: Long,
  val sessionsCount: Int,
  val activeDaysCount: Int,
  val topCategory: String?,
  val topMoodLabel: String?,
  val topHabitTitle: String?,
  val longestSessionMinutes: Int,
  val longestSessionTitle: String?,
  val previousPeriodSeconds: Long,
  val hasPriorData: Boolean,
  val deltaSeconds: Long,
)

object WrappedCalculator {

  fun computeMonthlyWrapped(
    year: Int,
    month: Int,
    sessions: List<TimerSessionEntity>,
    timelineEntries: List<TimelineEntryEntity>,
    breakRecords: List<BreakRecordEntity>,
    habits: List<HabitEntity>,
    habitCheckIns: List<HabitCheckInEntity>,
    moods: List<MoodEnergyEntryEntity>,
  ): WrappedPeriodSummary {
    val start = LocalDate.of(year, month, 1)
    val end = start.withDayOfMonth(start.lengthOfMonth())
    val monthTitle = "${Month.of(month).getDisplayName(TextStyle.FULL, Locale.getDefault())} $year"
    return buildSummary(
      label = monthTitle,
      year = year,
      monthOrNull = month,
      start = start,
      end = end,
      sessions = sessions,
      timelineEntries = timelineEntries,
      breakRecords = breakRecords,
      habits = habits,
      habitCheckIns = habitCheckIns,
      moods = moods,
    )
  }

  fun computeYearlyWrapped(
    year: Int,
    sessions: List<TimerSessionEntity>,
    timelineEntries: List<TimelineEntryEntity>,
    breakRecords: List<BreakRecordEntity>,
    habits: List<HabitEntity>,
    habitCheckIns: List<HabitCheckInEntity>,
    moods: List<MoodEnergyEntryEntity>,
  ): WrappedPeriodSummary {
    val start = LocalDate.of(year, 1, 1)
    val end = LocalDate.of(year, 12, 31)
    return buildSummary(
      label = "$year in Little Days",
      year = year,
      monthOrNull = null,
      start = start,
      end = end,
      sessions = sessions,
      timelineEntries = timelineEntries,
      breakRecords = breakRecords,
      habits = habits,
      habitCheckIns = habitCheckIns,
      moods = moods,
    )
  }

  private fun buildSummary(
    label: String,
    year: Int,
    monthOrNull: Int?,
    start: LocalDate,
    end: LocalDate,
    sessions: List<TimerSessionEntity>,
    timelineEntries: List<TimelineEntryEntity>,
    breakRecords: List<BreakRecordEntity>,
    habits: List<HabitEntity>,
    habitCheckIns: List<HabitCheckInEntity>,
    moods: List<MoodEnergyEntryEntity>,
  ): WrappedPeriodSummary {
    val range =
      AnalyticsCalculator.computeRangeAnalytics(
        startDate = start,
        endDate = end,
        sessions = sessions,
        timelineEntries = timelineEntries,
        breakRecords = breakRecords,
        habits = habits,
        habitCheckIns = habitCheckIns,
      )
    val startEpoch = start.toEpochDay()
    val endEpoch = end.toEpochDay()
    val completedSessions =
      sessions.filter { it.status == SessionStatus.COMPLETED && it.dateEpochDay in startEpoch..endEpoch }
    val longestSession = completedSessions.maxByOrNull { it.actualActiveSeconds }
    val topHabitId =
      habitCheckIns
        .filter { it.dateEpochDay in startEpoch..endEpoch }
        .groupingBy { it.habitId }
        .eachCount()
        .maxByOrNull { it.value }
        ?.key
    val topHabitTitle = habits.firstOrNull { it.id == topHabitId }?.title
    val topMood =
      moods
        .filter { it.dateEpochDay in startEpoch..endEpoch }
        .groupingBy { it.moodLabel.label }
        .eachCount()
        .maxByOrNull { it.value }
        ?.key
    val activeDays = range.records.map { it.dateEpochDay }.distinct().size

    return WrappedPeriodSummary(
      periodLabel = label,
      year = year,
      monthOrNull = monthOrNull,
      totalFocusSeconds = range.totalFocusSeconds,
      totalBreakSeconds = range.totalBreakSeconds,
      sessionsCount = range.records.size,
      activeDaysCount = activeDays,
      topCategory = range.categoryBreakdown.firstOrNull()?.categoryName,
      topMoodLabel = topMood,
      topHabitTitle = topHabitTitle,
      longestSessionMinutes = ((longestSession?.actualActiveSeconds ?: 0L) / 60L).toInt(),
      longestSessionTitle = longestSession?.activityNameSnapshot,
      previousPeriodSeconds = range.previousPeriodFocusSeconds,
      hasPriorData = range.hasSufficientPriorData,
      deltaSeconds = range.deltaVsPreviousSeconds,
    )
  }

  fun exportWrappedBitmapPng(context: Context, summary: WrappedPeriodSummary): Uri? {
    return runCatching {
      val width = 1080
      val height = 1350
      val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bitmap)

      val bgPaint =
        Paint().apply {
          shader =
            LinearGradient(
              0f,
              0f,
              width.toFloat(),
              height.toFloat(),
              intArrayOf(
                Color.parseColor("#FFF8F0"),
                Color.parseColor("#F4EAF9"),
                Color.parseColor("#FCE6EE"),
              ),
              null,
              Shader.TileMode.CLAMP,
            )
        }
      canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

      val cardPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CCFFFFFF") }
      canvas.drawRoundRect(RectF(72f, 96f, width - 72f, height - 96f), 48f, 48f, cardPaint)

      val titlePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#2B2335")
          textSize = 60f
          isFakeBoldText = true
        }
      val subPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#6B5F7A")
          textSize = 36f
        }
      val heroPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#5A4284")
          textSize = 96f
          isFakeBoldText = true
        }
      val linePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#352D40")
          textSize = 40f
        }

      canvas.drawText("Little Days Wrapped", 128f, 210f, subPaint)
      canvas.drawText(summary.periodLabel, 128f, 285f, titlePaint)
      canvas.drawText(Formatters.formatHumanDuration(summary.totalFocusSeconds), 128f, 430f, heroPaint)
      canvas.drawText(
        "Tracked focus across ${summary.sessionsCount} logs • ${summary.activeDaysCount} active days",
        128f,
        495f,
        subPaint,
      )

      var y = 620f
      val rows =
        listOfNotNull(
          summary.topCategory?.let { "Top category: $it" },
          summary.topHabitTitle?.let { "Steadiest habit: $it" },
          summary.topMoodLabel?.let { "Most felt mood: $it" },
          if (summary.longestSessionMinutes > 0)
            "Deepest dive: ${summary.longestSessionTitle ?: "Focus"} (${summary.longestSessionMinutes}m)"
          else null,
          "Rest & breaks logged: ${Formatters.formatHumanDuration(summary.totalBreakSeconds)}",
        )
      rows.forEach { row ->
        canvas.drawText("•  $row", 128f, y, linePaint)
        y += 84f
      }

      canvas.drawText("Your day, your pace.", 128f, height - 160f, subPaint)

      val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
      val file = File(exportsDir, "little-days-wrapped-${System.currentTimeMillis()}.png")
      FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 95, out) }
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()
  }
}
