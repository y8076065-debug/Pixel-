package com.example.ui.mood

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.MoodEnergyEntryEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.GrowthRepository
import com.example.domain.model.MoodCheckInLabel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MoodEnergyUiState(
  val isEnabled: Boolean = true,
  val entries: List<MoodEnergyEntryEntity> = emptyList(),
  val averageMood: Float = 0f,
  val averageEnergy: Float = 0f,
  val use24Hour: Boolean = false,
)

@HiltViewModel
class MoodEnergyViewModel
@Inject
constructor(
  private val repository: GrowthRepository,
  private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  val uiState: StateFlow<MoodEnergyUiState> =
    combine(repository.observeMoodEntries(), preferencesRepository.preferences) { entries, prefs ->
        val avgMood = if (entries.isEmpty()) 0f else entries.map { it.moodScore }.average().toFloat()
        val avgEnergy = if (entries.isEmpty()) 0f else entries.map { it.energyScore }.average().toFloat()
        MoodEnergyUiState(
          isEnabled = prefs.featurePreferences.moodLoggingEnabled,
          entries = entries,
          averageMood = avgMood,
          averageEnergy = avgEnergy,
          use24Hour = prefs.use24HourFormat,
        )
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MoodEnergyUiState())

  fun setMoodLoggingEnabled(enabled: Boolean) {
    viewModelScope.launch {
      val current = preferencesRepository.preferences.first()
      preferencesRepository.updateFeaturePreferences(
        current.featurePreferences.copy(moodLoggingEnabled = enabled)
      )
    }
  }

  fun logMoodAndEnergy(
    moodScore: Int,
    energyScore: Int,
    moodLabel: MoodCheckInLabel,
    note: String,
    contextTag: String,
  ) {
    viewModelScope.launch {
      repository.addMoodEntry(
        moodScore = moodScore,
        energyScore = energyScore,
        moodLabel = moodLabel,
        note = note,
        contextTag = contextTag,
      )
    }
  }

  fun deleteEntry(id: Long) {
    viewModelScope.launch { repository.deleteMoodEntry(id) }
  }
}
