package com.example.data.repository

import com.example.data.local.entity.TaskEntity
import com.example.domain.model.RecurrenceType
import java.time.DayOfWeek
import java.time.LocalDate

object ScheduleMatcher {
  fun dayBit(dayOfWeek: DayOfWeek): Int = 1 shl (dayOfWeek.value - 1)

  fun isDaySelected(mask: Int, dayOfWeek: DayOfWeek): Boolean = (mask and dayBit(dayOfWeek)) != 0

  fun parseCustomDates(csv: String): Set<Long> {
    if (csv.isBlank()) return emptySet()
    return csv.split(",").mapNotNull { it.trim().toLongOrNull() }.toSet()
  }

  fun formatCustomDates(dates: Collection<Long>): String {
    return dates.distinct().sorted().joinToString(",")
  }

  fun matchesDate(task: TaskEntity, date: LocalDate): Boolean {
    if (task.isArchived || task.isTemplate) return false
    val targetEpoch = date.toEpochDay()
    return when (task.recurrenceType) {
      RecurrenceType.ONE_TIME -> task.scheduledDateEpochDay == targetEpoch
      RecurrenceType.DAILY -> {
        val startEpoch = task.scheduledDateEpochDay ?: Long.MIN_VALUE
        targetEpoch >= startEpoch
      }
      RecurrenceType.WEEKDAYS -> {
        val startEpoch = task.scheduledDateEpochDay ?: Long.MIN_VALUE
        targetEpoch >= startEpoch && isDaySelected(task.weekdaysMask, date.dayOfWeek)
      }
      RecurrenceType.CUSTOM_DATES -> {
        targetEpoch in parseCustomDates(task.customDatesCsv)
      }
    }
  }
}
