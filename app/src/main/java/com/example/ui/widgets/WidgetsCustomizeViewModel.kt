package com.example.ui.widgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.CountdownEntity
import com.example.data.local.entity.GoalEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.GrowthRepository
import com.example.domain.model.DashboardWidgetConfig
import com.example.domain.model.DashboardWidgetSize
import com.example.domain.model.DefaultDashboardWidgets
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class WidgetsCustomizeUiState(
  val widgets: List<DashboardWidgetConfig> = DefaultDashboardWidgets.defaults,
  val goals: List<GoalEntity> = emptyList(),
  val countdowns: List<CountdownEntity> = emptyList(),
)

@HiltViewModel
class WidgetsCustomizeViewModel
@Inject
constructor(
  private val preferencesRepository: UserPreferencesRepository,
  growthRepository: GrowthRepository,
) : ViewModel() {

  private val mutationMutex = Mutex()

  val uiState: StateFlow<WidgetsCustomizeUiState> =
    combine(
        preferencesRepository.preferences,
        growthRepository.observeActiveGoals(),
        growthRepository.observeActiveCountdowns(),
      ) { prefs, goals, countdowns ->
        WidgetsCustomizeUiState(
          widgets = prefs.dashboardWidgets.ifEmpty { DefaultDashboardWidgets.defaults },
          goals = goals,
          countdowns = countdowns,
        )
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WidgetsCustomizeUiState())

  private fun mutateWidgets(transform: (List<DashboardWidgetConfig>) -> List<DashboardWidgetConfig>) {
    viewModelScope.launch {
      mutationMutex.withLock {
        val current =
          preferencesRepository.persistedPreferences
            .first()
            .dashboardWidgets
            .ifEmpty { DefaultDashboardWidgets.defaults }
        val next = transform(current)
        preferencesRepository.updateDashboardWidgets(next)
      }
    }
  }

  fun toggleVisibility(id: String) {
    mutateWidgets { list ->
      list.map { w -> if (w.id == id) w.copy(isVisible = !w.isVisible) else w }
    }
  }

  fun toggleSize(id: String) {
    mutateWidgets { list ->
      list.map { w ->
        if (w.id == id) {
          val nextSize =
            if (w.size == DashboardWidgetSize.COMPACT) DashboardWidgetSize.EXPANDED
            else DashboardWidgetSize.COMPACT
          w.copy(size = nextSize)
        } else w
      }
    }
  }

  fun moveUp(index: Int) {
    mutateWidgets { current ->
      val list = current.toMutableList()
      if (index !in 1 until list.size) return@mutateWidgets current
      val item = list.removeAt(index)
      list.add(index - 1, item)
      list
    }
  }

  fun moveDown(index: Int) {
    mutateWidgets { current ->
      val list = current.toMutableList()
      if (index !in 0 until list.lastIndex) return@mutateWidgets current
      val item = list.removeAt(index)
      list.add(index + 1, item)
      list
    }
  }

  fun updateTitleAndLink(id: String, customTitle: String, linkedRecordId: Long?) {
    mutateWidgets { list ->
      list.map { w ->
        if (w.id == id) w.copy(customTitle = customTitle.trim(), linkedRecordId = linkedRecordId)
        else w
      }
    }
  }

  fun resetDefaults() {
    mutateWidgets { DefaultDashboardWidgets.defaults }
  }
}
