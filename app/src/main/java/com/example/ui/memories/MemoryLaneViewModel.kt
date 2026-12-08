package com.example.ui.memories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.MemoriesRepository
import com.example.data.repository.UnifiedMemoryItem
import com.example.domain.model.MemoryType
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

data class MemoryLaneUiState(
  val allMemories: List<UnifiedMemoryItem> = emptyList(),
  val onThisDay: List<UnifiedMemoryItem> = emptyList(),
  val selectedType: MemoryType? = null,
  val hasPinConfigured: Boolean = false,
  val isPrivateUnlocked: Boolean = false,
)

@HiltViewModel
class MemoryLaneViewModel
@Inject
constructor(
  private val repository: MemoriesRepository,
  private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  private val selectedType = MutableStateFlow<MemoryType?>(null)
  private val privateUnlocked = MutableStateFlow(false)

  val uiState: StateFlow<MemoryLaneUiState> =
    combine(
        repository.observeUnifiedMemories(includePrivate = true),
        preferencesRepository.preferences,
        selectedType,
        privateUnlocked,
      ) { rawItems, prefs, typeFilter, unlocked ->
        val pinHash = prefs.featurePreferences.journalHidePinHash
        val canSeePrivate = pinHash.isNullOrBlank() || (!prefs.featurePreferences.isPrivateJournalHidden) || unlocked
        val visible = if (canSeePrivate) rawItems else rawItems.filter { !it.isPrivate }
        val filtered = if (typeFilter == null) visible else visible.filter { it.memoryType == typeFilter }
        MemoryLaneUiState(
          allMemories = filtered,
          onThisDay = repository.filterOnThisDay(visible),
          selectedType = typeFilter,
          hasPinConfigured = !pinHash.isNullOrBlank(),
          isPrivateUnlocked = canSeePrivate,
        )
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MemoryLaneUiState())

  fun selectType(type: MemoryType?) {
    selectedType.value = if (selectedType.value == type) null else type
  }

  suspend fun unlockPrivate(pin: String): Boolean {
    val prefs = preferencesRepository.preferences.first()
    val ok = repository.verifyPin(pin, prefs.featurePreferences.journalHidePinHash)
    if (ok) privateUnlocked.value = true
    return ok
  }

  fun lockPrivate() {
    privateUnlocked.value = false
  }

  fun addManualMemory(
    title: String,
    caption: String,
    photoUri: String?,
    isPrivate: Boolean,
    tagsCsv: String,
    colorHex: String,
  ) {
    if (title.isBlank()) return
    viewModelScope.launch {
      repository.addManualMemory(
        dateEpochDay = LocalDate.now().toEpochDay(),
        title = title,
        caption = caption,
        photoUri = photoUri,
        isPrivate = isPrivate,
        tagsCsv = tagsCsv,
        colorHex = colorHex,
      )
    }
  }
}
