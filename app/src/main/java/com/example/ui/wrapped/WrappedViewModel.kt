package com.example.ui.wrapped

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.MemoriesRepository
import com.example.domain.analytics.WrappedCalculator
import com.example.domain.analytics.WrappedPeriodSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class WrappedMode(val label: String) {
  MONTHLY("This Month"),
  YEARLY("Full Year"),
}

data class WrappedUiState(
  val mode: WrappedMode = WrappedMode.MONTHLY,
  val year: Int = LocalDate.now().year,
  val month: Int = LocalDate.now().monthValue,
  val summary: WrappedPeriodSummary? = null,
  val isLoading: Boolean = true,
)

@HiltViewModel
class WrappedViewModel
@Inject
constructor(
  private val repository: MemoriesRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(WrappedUiState())
  val uiState: StateFlow<WrappedUiState> = _uiState.asStateFlow()

  init {
    refresh()
  }

  fun setMode(mode: WrappedMode) {
    _uiState.value = _uiState.value.copy(mode = mode)
    refresh()
  }

  fun shiftPeriod(delta: Int) {
    val cur = _uiState.value
    if (cur.mode == WrappedMode.YEARLY) {
      _uiState.value = cur.copy(year = (cur.year + delta).coerceIn(2020, 2040))
    } else {
      val date = LocalDate.of(cur.year, cur.month, 1).plusMonths(delta.toLong())
      _uiState.value = cur.copy(year = date.year, month = date.monthValue)
    }
    refresh()
  }

  fun refresh() {
    val cur = _uiState.value
    viewModelScope.launch {
      _uiState.value = cur.copy(isLoading = true)
      val summary =
        repository.computeWrapped(
          year = cur.year,
          monthOrNull = if (cur.mode == WrappedMode.MONTHLY) cur.month else null,
        )
      _uiState.value = _uiState.value.copy(summary = summary, isLoading = false)
    }
  }

  suspend fun generateSharePngUri(context: Context): Uri? {
    val summary = _uiState.value.summary ?: return null
    return withContext(Dispatchers.IO) { WrappedCalculator.exportWrappedBitmapPng(context, summary) }
  }
}
