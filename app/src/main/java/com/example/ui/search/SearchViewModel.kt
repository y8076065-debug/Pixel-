package com.example.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CalendarEventDao
import com.example.data.local.CapturedItemDao
import com.example.data.local.GoalDao
import com.example.data.local.HabitDao
import com.example.data.local.JournalEntryDao
import com.example.data.local.ManualMemoryDao
import com.example.data.local.RoutineDao
import com.example.data.local.SubtaskDao
import com.example.data.local.TaskDao
import com.example.data.local.TimelineEntryDao
import com.example.data.local.TimerSessionDao
import com.example.data.preferences.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SearchResultType(val label: String) {
  TASK("Task"),
  SUBTASK("Subtask"),
  HABIT("Habit"),
  TIMELINE("Timeline"),
  EVENT("Event"),
  GOAL("Goal"),
  JOURNAL("Journal"),
  MEMORY("Memory"),
  CAPTURE("Capture"),
  ROUTINE("Routine"),
  SESSION("Session"),
}

enum class SearchSortMode(val label: String) {
  RELEVANCE("Relevance"),
  RECENT("Recent"),
}

data class UniversalSearchResult(
  val id: String,
  val recordId: Long,
  val type: SearchResultType,
  val title: String,
  val snippet: String,
  val dateEpochDay: Long?,
  val relevanceScore: Int,
  val timestampMillis: Long,
)

data class SearchUiState(
  val query: String = "",
  val selectedType: SearchResultType? = null,
  val sortMode: SearchSortMode = SearchSortMode.RELEVANCE,
  val results: List<UniversalSearchResult> = emptyList(),
  val recentQueries: List<String> = emptyList(),
)

@OptIn(FlowPreview::class)
@HiltViewModel
class SearchViewModel
@Inject
constructor(
  private val taskDao: TaskDao,
  private val subtaskDao: SubtaskDao,
  private val habitDao: HabitDao,
  private val timelineEntryDao: TimelineEntryDao,
  private val calendarEventDao: CalendarEventDao,
  private val goalDao: GoalDao,
  private val journalEntryDao: JournalEntryDao,
  private val manualMemoryDao: ManualMemoryDao,
  private val capturedItemDao: CapturedItemDao,
  private val routineDao: RoutineDao,
  private val timerSessionDao: TimerSessionDao,
  private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  private val rawQuery = MutableStateFlow("")
  private val selectedType = MutableStateFlow<SearchResultType?>(null)
  private val sortMode = MutableStateFlow(SearchSortMode.RELEVANCE)

  val uiState: StateFlow<SearchUiState> =
    combine(
        rawQuery.debounce(180),
        rawQuery,
        selectedType,
        sortMode,
        preferencesRepository.preferences,
      ) { debounced, liveQ, typeFilter, sort, prefs ->
        val results =
          if (debounced.trim().length < 2) emptyList()
          else executeSearch(debounced.trim(), typeFilter, sort)
        SearchUiState(
          query = liveQ,
          selectedType = typeFilter,
          sortMode = sort,
          results = results,
          recentQueries = prefs.featurePreferences.recentSearchQueries,
        )
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SearchUiState())

  fun updateQuery(q: String) {
    rawQuery.value = q
  }

  fun selectType(type: SearchResultType?) {
    selectedType.value = if (selectedType.value == type) null else type
  }

  fun setSortMode(mode: SearchSortMode) {
    sortMode.value = mode
  }

  fun commitRecentQuery(q: String) {
    val clean = q.trim()
    if (clean.length < 2) return
    viewModelScope.launch {
      val prefs = preferencesRepository.preferences.first()
      val updated = (listOf(clean) + prefs.featurePreferences.recentSearchQueries.filterNot { it.equals(clean, true) }).take(8)
      preferencesRepository.updateFeaturePreferences(
        prefs.featurePreferences.copy(recentSearchQueries = updated)
      )
    }
  }

  fun clearRecentQueries() {
    viewModelScope.launch {
      val prefs = preferencesRepository.preferences.first()
      preferencesRepository.updateFeaturePreferences(
        prefs.featurePreferences.copy(recentSearchQueries = emptyList())
      )
    }
  }

  suspend fun executeSearch(
    q: String,
    typeFilter: SearchResultType?,
    sort: SearchSortMode,
  ): List<UniversalSearchResult> =
    withContext(Dispatchers.IO) {
      val lower = q.lowercase()
      fun score(title: String, body: String): Int {
        val tl = title.lowercase()
        return when {
          tl == lower -> 100
          tl.startsWith(lower) -> 80
          tl.contains(lower) -> 60
          body.lowercase().contains(lower) -> 35
          else -> 10
        }
      }

      val out = mutableListOf<UniversalSearchResult>()

      if (typeFilter == null || typeFilter == SearchResultType.TASK) {
        taskDao.searchTasks(q).forEach {
          out.add(
            UniversalSearchResult(
              id = "task_${it.id}",
              recordId = it.id,
              type = SearchResultType.TASK,
              title = it.title,
              snippet = it.notes.ifBlank { it.description.ifBlank { it.categoryNameSnapshot } },
              dateEpochDay = it.scheduledDateEpochDay,
              relevanceScore = score(it.title, "${it.description} ${it.notes}"),
              timestampMillis = it.updatedAtMillis,
            )
          )
        }
      }
      if (typeFilter == null || typeFilter == SearchResultType.SUBTASK) {
        subtaskDao.search(q).forEach {
          out.add(
            UniversalSearchResult(
              id = "sub_${it.id}",
              recordId = it.taskId,
              type = SearchResultType.SUBTASK,
              title = it.title,
              snippet = if (it.isCompleted) "Completed subtask" else "Active subtask",
              dateEpochDay = null,
              relevanceScore = score(it.title, ""),
              timestampMillis = it.createdAtMillis,
            )
          )
        }
      }
      if (typeFilter == null || typeFilter == SearchResultType.HABIT) {
        habitDao.search(q).forEach {
          out.add(
            UniversalSearchResult(
              id = "hab_${it.id}",
              recordId = it.id,
              type = SearchResultType.HABIT,
              title = it.title,
              snippet = it.description.ifBlank { "${it.habitType.label} • ${it.scheduleType.label}" },
              dateEpochDay = null,
              relevanceScore = score(it.title, it.description),
              timestampMillis = it.createdAtMillis,
            )
          )
        }
      }
      if (typeFilter == null || typeFilter == SearchResultType.TIMELINE) {
        timelineEntryDao.search(q).forEach {
          out.add(
            UniversalSearchResult(
              id = "tl_${it.id}",
              recordId = it.id,
              type = SearchResultType.TIMELINE,
              title = it.title,
              snippet = it.description.ifBlank { it.categoryNameSnapshot },
              dateEpochDay = it.dateEpochDay,
              relevanceScore = score(it.title, it.description),
              timestampMillis = it.updatedAtMillis,
            )
          )
        }
      }
      if (typeFilter == null || typeFilter == SearchResultType.EVENT) {
        calendarEventDao.search(q).forEach {
          out.add(
            UniversalSearchResult(
              id = "ev_${it.id}",
              recordId = it.id,
              type = SearchResultType.EVENT,
              title = it.title,
              snippet = listOf(it.location, it.description).filter { s -> s.isNotBlank() }.joinToString(" • "),
              dateEpochDay = it.dateEpochDay,
              relevanceScore = score(it.title, "${it.location} ${it.description}"),
              timestampMillis = it.createdAtMillis,
            )
          )
        }
      }
      if (typeFilter == null || typeFilter == SearchResultType.GOAL) {
        goalDao.search(q).forEach {
          out.add(
            UniversalSearchResult(
              id = "goal_${it.id}",
              recordId = it.id,
              type = SearchResultType.GOAL,
              title = it.title,
              snippet = "${it.currentValue.toInt()} / ${it.targetValue.toInt()} ${it.unitLabel}",
              dateEpochDay = it.deadlineEpochDay,
              relevanceScore = score(it.title, it.description),
              timestampMillis = it.updatedAtMillis,
            )
          )
        }
      }
      if (typeFilter == null || typeFilter == SearchResultType.JOURNAL) {
        journalEntryDao.search(q).forEach {
          out.add(
            UniversalSearchResult(
              id = "jr_${it.id}",
              recordId = it.id,
              type = SearchResultType.JOURNAL,
              title = it.title.ifBlank { "Journal Entry (${LocalDate.ofEpochDay(it.dateEpochDay)})" },
              snippet = it.bodyText.ifBlank { it.accomplishedText },
              dateEpochDay = it.dateEpochDay,
              relevanceScore = score(it.title, "${it.bodyText} ${it.accomplishedText}"),
              timestampMillis = it.updatedAtMillis,
            )
          )
        }
      }
      if (typeFilter == null || typeFilter == SearchResultType.MEMORY) {
        manualMemoryDao.search(q).forEach {
          out.add(
            UniversalSearchResult(
              id = "mem_${it.id}",
              recordId = it.id,
              type = SearchResultType.MEMORY,
              title = it.title,
              snippet = it.caption,
              dateEpochDay = it.dateEpochDay,
              relevanceScore = score(it.title, it.caption),
              timestampMillis = it.createdAtMillis,
            )
          )
        }
      }
      if (typeFilter == null || typeFilter == SearchResultType.CAPTURE) {
        capturedItemDao.search(q).forEach {
          out.add(
            UniversalSearchResult(
              id = "cap_${it.id}",
              recordId = it.id,
              type = SearchResultType.CAPTURE,
              title = it.content.lineSequence().firstOrNull().orEmpty(),
              snippet = "${it.captureType.label} • ${it.status.name.lowercase()}",
              dateEpochDay = null,
              relevanceScore = score(it.content, ""),
              timestampMillis = it.updatedAtMillis,
            )
          )
        }
      }
      if (typeFilter == null || typeFilter == SearchResultType.ROUTINE) {
        routineDao.search(q).forEach {
          out.add(
            UniversalSearchResult(
              id = "rt_${it.id}",
              recordId = it.id,
              type = SearchResultType.ROUTINE,
              title = it.title,
              snippet = it.description,
              dateEpochDay = null,
              relevanceScore = score(it.title, it.description),
              timestampMillis = it.createdAtMillis,
            )
          )
        }
      }
      if (typeFilter == null || typeFilter == SearchResultType.SESSION) {
        timerSessionDao.searchCompletedSessions(q).forEach {
          out.add(
            UniversalSearchResult(
              id = "ses_${it.id}",
              recordId = it.id,
              type = SearchResultType.SESSION,
              title = it.activityNameSnapshot,
              snippet = it.notes.ifBlank { "${it.actualActiveSeconds / 60}m • ${it.categoryNameSnapshot}" },
              dateEpochDay = it.dateEpochDay,
              relevanceScore = score(it.activityNameSnapshot, "${it.notes} ${it.categoryNameSnapshot}"),
              timestampMillis = it.startTimestampMillis,
            )
          )
        }
      }

      when (sort) {
        SearchSortMode.RELEVANCE ->
          out.sortedWith(compareByDescending<UniversalSearchResult> { it.relevanceScore }.thenByDescending { it.timestampMillis })
        SearchSortMode.RECENT -> out.sortedByDescending { it.timestampMillis }
      }
    }
}
