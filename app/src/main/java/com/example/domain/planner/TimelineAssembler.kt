package com.example.domain.planner

import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TimelineEntryEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.data.repository.ScheduleMatcher
import com.example.domain.model.SessionStatus
import com.example.domain.model.TimelineSourceType
import com.example.domain.model.TimelineStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class TimelineRenderBlock(
  val stableKey: String,
  val entryId: Long? = null,
  val sourceType: TimelineSourceType,
  val linkedSourceId: Long? = null,
  val title: String,
  val subtitle: String,
  val colorHex: String,
  val iconKey: String,
  val startMinutes: Int, // 0..1439 on this date
  val durationMinutes: Int, // clamped to fit within today (for display; spillover handled cleanly)
  val actualTotalMinutes: Int,
  val isMidnightContinuation: Boolean = false,
  val isAllDay: Boolean = false,
  val status: TimelineStatus = TimelineStatus.PLANNED,
  val laneIndex: Int = 0,
  val laneCount: Int = 1,
)

data class DayTimelineLayout(
  val allDayBlocks: List<TimelineRenderBlock>,
  val timedBlocks: List<TimelineRenderBlock>,
)

object TimelineAssembler {

  fun assembleForDate(
    date: LocalDate,
    manualEntries: List<TimelineEntryEntity>,
    allTasks: List<TaskEntity>,
    events: List<CalendarEventEntity>,
    completedSessions: List<TimerSessionEntity>,
    zoneId: ZoneId = ZoneId.systemDefault(),
  ): DayTimelineLayout {
    val epoch = date.toEpochDay()
    val prevEpoch = epoch - 1L

    val rawBlocks = mutableListOf<TimelineRenderBlock>()

    // 1. Direct timeline blocks for today + midnight-spillover blocks from yesterday
    manualEntries.forEach { entry ->
      if (entry.dateEpochDay == epoch) {
        if (entry.isAllDay) {
          rawBlocks.add(
            TimelineRenderBlock(
              stableKey = "entry_${entry.id}",
              entryId = entry.id,
              sourceType = entry.sourceType,
              linkedSourceId = entry.linkedSourceId,
              title = entry.title,
              subtitle = entry.categoryNameSnapshot,
              colorHex = entry.colorHex,
              iconKey = entry.iconKey,
              startMinutes = 0,
              durationMinutes = 60,
              actualTotalMinutes = entry.durationMinutes,
              isAllDay = true,
              status = entry.status,
            )
          )
        } else {
          val clampedDur = minOf(entry.durationMinutes.coerceAtLeast(15), 1440 - entry.startMinutesFromMidnight)
          if (clampedDur > 0) {
            rawBlocks.add(
              TimelineRenderBlock(
                stableKey = "entry_${entry.id}",
                entryId = entry.id,
                sourceType = entry.sourceType,
                linkedSourceId = entry.linkedSourceId,
                title = entry.title,
                subtitle = entry.categoryNameSnapshot,
                colorHex = entry.colorHex,
                iconKey = entry.iconKey,
                startMinutes = entry.startMinutesFromMidnight.coerceIn(0, 1425),
                durationMinutes = clampedDur,
                actualTotalMinutes = entry.durationMinutes,
                isAllDay = false,
                status = entry.status,
              )
            )
          }
        }
      } else if (entry.dateEpochDay == prevEpoch && !entry.isAllDay) {
        val endMin = entry.startMinutesFromMidnight + entry.durationMinutes
        if (endMin > 1440) {
          val contDur = (endMin - 1440).coerceIn(15, 720)
          rawBlocks.add(
            TimelineRenderBlock(
              stableKey = "entry_cont_${entry.id}",
              entryId = entry.id,
              sourceType = entry.sourceType,
              linkedSourceId = entry.linkedSourceId,
              title = "${entry.title} (cont.)",
              subtitle = entry.categoryNameSnapshot,
              colorHex = entry.colorHex,
              iconKey = entry.iconKey,
              startMinutes = 0,
              durationMinutes = contDur,
              actualTotalMinutes = entry.durationMinutes,
              isMidnightContinuation = true,
              isAllDay = false,
              status = entry.status,
            )
          )
        }
      }
    }

    val alreadyInTimelineTaskIds =
      manualEntries.filter { it.dateEpochDay == epoch && it.sourceType == TimelineSourceType.TASK }
        .mapNotNull { it.linkedSourceId }
        .toSet()

    // 2. Tasks scheduled with explicit clock time that match today
    allTasks
      .filter {
        !it.isArchived &&
          !it.isTemplate &&
          it.scheduledStartMinutes != null &&
          it.id !in alreadyInTimelineTaskIds &&
          ScheduleMatcher.matchesDate(it, date)
      }
      .forEach { task ->
        val start = task.scheduledStartMinutes!!.coerceIn(0, 1425)
        val dur = task.targetDurationMinutes.coerceAtLeast(15)
        rawBlocks.add(
          TimelineRenderBlock(
            stableKey = "task_${task.id}",
            entryId = null,
            sourceType = TimelineSourceType.TASK,
            linkedSourceId = task.id,
            title = task.title,
            subtitle = "Task • ${task.categoryNameSnapshot}",
            colorHex = task.colorHex,
            iconKey = task.iconKey,
            startMinutes = start,
            durationMinutes = minOf(dur, 1440 - start),
            actualTotalMinutes = dur,
            status = if (task.isCompleted) TimelineStatus.COMPLETED else TimelineStatus.PLANNED,
          )
        )
      }

    // 3. Calendar events on today
    val alreadyInTimelineEventIds =
      manualEntries.filter { it.dateEpochDay == epoch && it.sourceType == TimelineSourceType.EVENT }
        .mapNotNull { it.linkedSourceId }
        .toSet()
    CalendarEventRecurrence.eventsForDate(events, date)
      .filter { it.event.id !in alreadyInTimelineEventIds }
      .forEach { occ ->
        val ev = occ.event
        if (ev.isAllDay || ev.startMinutesFromMidnight == null) {
          rawBlocks.add(
            TimelineRenderBlock(
              stableKey = "event_${ev.id}",
              sourceType = TimelineSourceType.EVENT,
              linkedSourceId = ev.id,
              title = ev.title,
              subtitle = if (ev.location.isNotBlank()) ev.location else "All-day event",
              colorHex = ev.colorHex,
              iconKey = "sun",
              startMinutes = 0,
              durationMinutes = 60,
              actualTotalMinutes = ev.durationMinutes,
              isAllDay = true,
            )
          )
        } else {
          val start = ev.startMinutesFromMidnight.coerceIn(0, 1425)
          val dur = ev.durationMinutes.coerceAtLeast(15)
          rawBlocks.add(
            TimelineRenderBlock(
              stableKey = "event_${ev.id}",
              sourceType = TimelineSourceType.EVENT,
              linkedSourceId = ev.id,
              title = ev.title,
              subtitle = if (occ.hasConflict) "Overlap • ${ev.location.ifBlank { "Event" }}" else ev.location.ifBlank { "Event" },
              colorHex = ev.colorHex,
              iconKey = "sun",
              startMinutes = start,
              durationMinutes = minOf(dur, 1440 - start),
              actualTotalMinutes = dur,
            )
          )
        }
      }

    // 4. Completed focus sessions recorded on this date (for visual log on timeline)
    val alreadyLinkedSessionIds =
      manualEntries.filter { it.dateEpochDay == epoch && it.sourceType == TimelineSourceType.FOCUS }
        .mapNotNull { it.linkedSourceId }
        .toSet()
    completedSessions
      .filter { it.dateEpochDay == epoch && it.status == SessionStatus.COMPLETED && it.id !in alreadyLinkedSessionIds }
      .forEach { session ->
        val localTime = Instant.ofEpochMilli(session.startTimestampMillis).atZone(zoneId).toLocalTime()
        val start = localTime.hour * 60 + localTime.minute
        val mins = ((session.actualActiveSeconds / 60L).toInt()).coerceAtLeast(15)
        rawBlocks.add(
          TimelineRenderBlock(
            stableKey = "focus_${session.id}",
            sourceType = TimelineSourceType.FOCUS,
            linkedSourceId = session.id,
            title = session.activityNameSnapshot,
            subtitle = "Focus • ${session.categoryNameSnapshot}",
            colorHex = session.colorHex,
            iconKey = session.iconKey,
            startMinutes = start.coerceIn(0, 1425),
            durationMinutes = minOf(mins, 1440 - start.coerceIn(0, 1425)).coerceAtLeast(15),
            actualTotalMinutes = mins,
            status = TimelineStatus.COMPLETED,
          )
        )
      }

    val allDay = rawBlocks.filter { it.isAllDay }
    val timed = assignOverlapLanes(rawBlocks.filterNot { it.isAllDay })
    return DayTimelineLayout(allDayBlocks = allDay, timedBlocks = timed)
  }

  /**
   * Assigns non-overlapping columns (lanes) to overlapping intervals so side-by-side layout never collides.
   */
  fun assignOverlapLanes(blocks: List<TimelineRenderBlock>): List<TimelineRenderBlock> {
    if (blocks.isEmpty()) return emptyList()
    val sorted = blocks.sortedWith(compareBy<TimelineRenderBlock> { it.startMinutes }.thenByDescending { it.durationMinutes })

    // Partition into connected overlap clusters
    val clusters = mutableListOf<MutableList<TimelineRenderBlock>>()
    var currentCluster = mutableListOf<TimelineRenderBlock>()
    var clusterEnd = -1
    for (block in sorted) {
      val bEnd = block.startMinutes + block.durationMinutes
      if (currentCluster.isEmpty() || block.startMinutes < clusterEnd) {
        currentCluster.add(block)
        clusterEnd = maxOf(clusterEnd, bEnd)
      } else {
        clusters.add(currentCluster)
        currentCluster = mutableListOf(block)
        clusterEnd = bEnd
      }
    }
    if (currentCluster.isNotEmpty()) clusters.add(currentCluster)

    val result = mutableListOf<TimelineRenderBlock>()
    for (cluster in clusters) {
      val laneEndTimes = mutableListOf<Int>()
      val assigned = mutableListOf<Pair<TimelineRenderBlock, Int>>()
      for (item in cluster) {
        val itemEnd = item.startMinutes + item.durationMinutes
        var placedLane = -1
        for (i in laneEndTimes.indices) {
          if (laneEndTimes[i] <= item.startMinutes) {
            placedLane = i
            laneEndTimes[i] = itemEnd
            break
          }
        }
        if (placedLane == -1) {
          placedLane = laneEndTimes.size
          laneEndTimes.add(itemEnd)
        }
        assigned.add(item to placedLane)
      }
      val totalLanes = laneEndTimes.size.coerceAtLeast(1)
      assigned.forEach { (item, lane) ->
        result.add(item.copy(laneIndex = lane, laneCount = totalLanes))
      }
    }
    return result
  }
}
