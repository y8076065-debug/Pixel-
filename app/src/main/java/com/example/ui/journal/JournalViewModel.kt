package com.example.ui.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.JournalEntryEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.MemoriesRepository
import com.example.domain.model.MoodType
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class JournalUiState(
  val selectedDate: LocalDate = LocalDate.now(),
  val entriesForDate: List<JournalEntryEntity> = emptyList(),
  val allEntries: List<JournalEntryEntity> = emptyList(),
  val prompts: List<String> = emptyList(),
  val hasPinConfigured: Boolean = false,
  val isPrivateUnlocked: Boolean = false,
  val use24Hour: Boolean = false,
)

@HiltViewModel
class JournalViewModel
@Inject
constructor(
  private val repository: MemoriesRepository,
  private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  private val selectedDate = MutableStateFlow(LocalDate.now())
  private val sessionPrivateUnlocked = MutableStateFlow(false)

  val uiState: StateFlow<JournalUiState> =
    combine(
        selectedDate,
        repository.observeAllJournalEntries(),
        preferencesRepository.preferences,
        sessionPrivateUnlocked,
      ) { date, all, prefs, unlocked ->
        val pinHash = prefs.featurePreferences.journalHidePinHash
        val canShowPrivate = pinHash.isNullOrBlank() || (!prefs.featurePreferences.isPrivateJournalHidden && unlocked) || unlocked
        val visibleAll = if (canShowPrivate) all else all.filter { !it.isPrivate }
        val epoch = date.toEpochDay()
        JournalUiState(
          selectedDate = date,
          entriesForDate = visibleAll.filter { it.dateEpochDay == epoch },
          allEntries = visibleAll,
          prompts = repository.reflectionPrompts,
          hasPinConfigured = !pinHash.isNullOrBlank(),
          isPrivateUnlocked = canShowPrivate,
          use24Hour = prefs.use24HourFormat,
        )
      }
      .stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        JournalUiState(prompts = repository.reflectionPrompts),
      )

  fun shiftDate(days: Long) {
    selectedDate.value = selectedDate.value.plusDays(days)
  }

  fun setDate(date: LocalDate) {
    selectedDate.value = date
  }

  suspend fun tryUnlockWithPin(pin: String): Boolean {
    val prefs = preferencesRepository.preferences.first()
    val valid = repository.verifyPin(pin, prefs.featurePreferences.journalHidePinHash)
    if (valid) sessionPrivateUnlocked.value = true
    return valid
  }

  fun lockPrivateEntries() {
    sessionPrivateUnlocked.value = false
  }

  fun configurePin(pin: String) {
    val trimmed = pin.trim()
    if (trimmed.length < 4) return
    viewModelScope.launch {
      val prefs = preferencesRepository.preferences.first()
      preferencesRepository.updateFeaturePreferences(
        prefs.featurePreferences.copy(
          journalHidePinHash = repository.hashPin(trimmed),
          isPrivateJournalHidden = true,
        )
      )
      sessionPrivateUnlocked.value = true
    }
  }

  fun saveEntry(
    id: Long = 0L,
    dateEpochDay: Long,
    title: String,
    bodyText: String,
    accomplishedText: String,
    learnedText: String,
    mood: MoodType?,
    tagsCsv: String,
    photoUri: String?,
    isPrivate: Boolean,
    promptUsed: String,
  ) {
    if (title.isBlank() && bodyText.isBlank() && accomplishedText.isBlank()) return
    viewModelScope.launch {
      repository.saveJournalEntry(
        JournalEntryEntity(
          id = id,
          dateEpochDay = dateEpochDay,
          title = title,
          bodyText = bodyText,
          accomplishedText = accomplishedText,
          learnedText = learnedText,
          mood = mood,
          tagsCsv = tagsCsv,
          photoUri = photoUri,
          isPrivate = isPrivate,
          promptUsed = promptUsed,
        )
      )
    }
  }

  fun deleteEntry(id: Long) {
    viewModelScope.launch { repository.deleteJournalEntry(id) }
  }
}
