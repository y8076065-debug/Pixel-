package com.example.ui.countdowns

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.CountdownEntity
import com.example.data.repository.GrowthRepository
import com.example.timer.ReminderKind
import com.example.timer.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CountdownDisplay(
  val entity: CountdownEntity,
  val primaryLabel: String,
  val detailLabel: String,
  val isPast: Boolean,
  val daysDelta: Long,
)

object CountdownFormatter {
  fun formatCountdown(
    entity: CountdownEntity,
    now: ZonedDateTime = ZonedDateTime.now(),
  ): CountdownDisplay {
    val today = now.toLocalDate()
    val targetDate = LocalDate.ofEpochDay(entity.targetEpochDay)
    val daysDelta = ChronoUnit.DAYS.between(today, targetDate)

    if (entity.isAllDay) {
      val primary =
        when {
          daysDelta == 0L -> "Today"
          daysDelta == 1L -> "1 day left"
          daysDelta > 1L -> "$daysDelta days left"
          daysDelta == -1L -> "1 day ago"
          else -> "${-daysDelta} days ago"
        }
      return CountdownDisplay(
        entity = entity,
        primaryLabel = primary,
        detailLabel = targetDate.toString(),
        isPast = daysDelta < 0L,
        daysDelta = daysDelta,
      )
    }

    val mins = (entity.targetMinutesFromMidnight ?: 9 * 60).coerceIn(0, 1439)
    val targetZdt =
      ZonedDateTime.of(targetDate, LocalTime.of(mins / 60, mins % 60), now.zone)
    val duration = Duration.between(now, targetZdt)
    val totalMinutes = duration.toMinutes()
    val isPast = totalMinutes < 0L
    val absMins = kotlin.math.abs(totalMinutes)
    val d = absMins / (60 * 24)
    val h = (absMins % (60 * 24)) / 60
    val m = absMins % 60
    val primary =
      when {
        absMins < 60L && !isPast -> "${m}m left"
        d > 0L && !isPast -> "${d}d ${h}h left"
        !isPast -> "${h}h ${m}m left"
        d > 0L -> "${d}d ago"
        else -> "${h}h ${m}m ago"
      }
    return CountdownDisplay(
      entity = entity,
      primaryLabel = primary,
      detailLabel = "$targetDate • %02d:%02d".format(mins / 60, mins % 60),
      isPast = isPast,
      daysDelta = daysDelta,
    )
  }
}

data class CountdownsUiState(
  val items: List<CountdownDisplay> = emptyList(),
  val showArchived: Boolean = false,
)

@HiltViewModel
class CountdownsViewModel
@Inject
constructor(
  private val repository: GrowthRepository,
  private val reminderScheduler: ReminderScheduler,
) : ViewModel() {

  private val showArchived = MutableStateFlow(false)

  val uiState: StateFlow<CountdownsUiState> =
    combine(repository.observeAllCountdowns(), showArchived) { all, includeArchived ->
        val filtered = if (includeArchived) all else all.filter { !it.isArchived }
        val formatted =
          filtered
            .sortedWith(compareBy<CountdownEntity> { it.targetEpochDay < LocalDate.now().toEpochDay() }.thenBy { it.targetEpochDay })
            .map { CountdownFormatter.formatCountdown(it) }
        CountdownsUiState(items = formatted, showArchived = includeArchived)
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CountdownsUiState())

  fun toggleShowArchived() {
    showArchived.value = !showArchived.value
  }

  fun saveCountdown(
    id: Long = 0L,
    title: String,
    subtitle: String,
    targetEpochDay: Long,
    isAllDay: Boolean,
    targetMinutes: Int?,
    colorHex: String,
    isPinned: Boolean,
    reminderDaysBefore: Int?,
  ) {
    if (title.isBlank()) return
    viewModelScope.launch {
      val savedId =
        repository.saveCountdown(
          CountdownEntity(
            id = id,
            title = title,
            subtitle = subtitle,
            targetEpochDay = targetEpochDay,
            isAllDay = isAllDay,
            targetMinutesFromMidnight = if (isAllDay) null else targetMinutes,
            colorHex = colorHex,
            isPinnedOnHome = isPinned,
            reminderDaysBefore = reminderDaysBefore,
          )
        )
      if (reminderDaysBefore != null) {
        val triggerDate = LocalDate.ofEpochDay(targetEpochDay).minusDays(reminderDaysBefore.toLong())
        reminderScheduler.scheduleReminder(
          kind = ReminderKind.COUNTDOWN,
          recordId = savedId,
          title = "Countdown: $title",
          body = if (reminderDaysBefore == 0) "$title is today!" else "$reminderDaysBefore day(s) until $title",
          targetDate = triggerDate,
          minutesFromMidnight = 9 * 60,
        )
      } else {
        reminderScheduler.cancelReminder(ReminderKind.COUNTDOWN, savedId)
      }
    }
  }

  fun togglePin(item: CountdownEntity) {
    viewModelScope.launch { repository.toggleCountdownPin(item) }
  }

  fun archive(item: CountdownEntity) {
    viewModelScope.launch { repository.archiveCountdown(item, !item.isArchived) }
  }

  fun delete(id: Long) {
    viewModelScope.launch {
      reminderScheduler.cancelReminder(ReminderKind.COUNTDOWN, id)
      repository.deleteCountdown(id)
    }
  }
}
