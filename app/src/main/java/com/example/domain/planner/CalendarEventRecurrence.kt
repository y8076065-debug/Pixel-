package com.example.domain.planner

import com.example.data.local.entity.CalendarEventEntity
import com.example.domain.model.EventRecurrenceType
import java.time.LocalDate

data class ExpandedEventOccurrence(
  val event: CalendarEventEntity,
  val occurrenceDate: LocalDate,
  val hasConflict: Boolean = false,
)

object CalendarEventRecurrence {

  fun occursOnDate(event: CalendarEventEntity, date: LocalDate): Boolean {
    if (event.isDeleted) return false
    val epoch = date.toEpochDay()
    if (epoch < event.dateEpochDay) return false
    val end = event.recurrenceEndEpochDay
    if (end != null && epoch > end) return false

    val startDate = LocalDate.ofEpochDay(event.dateEpochDay)
    return when (event.recurrenceType) {
      EventRecurrenceType.NONE -> epoch == event.dateEpochDay
      EventRecurrenceType.DAILY -> true
      EventRecurrenceType.WEEKLY -> date.dayOfWeek == startDate.dayOfWeek
      EventRecurrenceType.MONTHLY -> {
        val targetDom = startDate.dayOfMonth.coerceAtMost(date.lengthOfMonth())
        date.dayOfMonth == targetDom
      }
    }
  }

  fun eventsForDate(events: List<CalendarEventEntity>, date: LocalDate): List<ExpandedEventOccurrence> {
    val matching = events.filter { occursOnDate(it, date) }
    val timed = matching.filter { !it.isAllDay && it.startMinutesFromMidnight != null }
    val conflictIds = mutableSetOf<Long>()
    for (i in timed.indices) {
      for (j in i + 1 until timed.size) {
        val a = timed[i]
        val b = timed[j]
        val aStart = a.startMinutesFromMidnight ?: 0
        val aEnd = aStart + a.durationMinutes.coerceAtLeast(15)
        val bStart = b.startMinutesFromMidnight ?: 0
        val bEnd = bStart + b.durationMinutes.coerceAtLeast(15)
        if (aStart < bEnd && bStart < aEnd) {
          conflictIds.add(a.id)
          conflictIds.add(b.id)
        }
      }
    }
    return matching
      .sortedWith(
        compareBy<CalendarEventEntity> { !it.isAllDay }
          .thenBy { it.startMinutesFromMidnight ?: 0 }
          .thenBy { it.id }
      )
      .map { ev ->
        ExpandedEventOccurrence(
          event = ev,
          occurrenceDate = date,
          hasConflict = ev.id in conflictIds,
        )
      }
  }
}
