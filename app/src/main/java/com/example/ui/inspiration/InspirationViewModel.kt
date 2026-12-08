package com.example.ui.inspiration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.QuoteEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.MemoriesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class InspirationUiState(
  val quotes: List<QuoteEntity> = emptyList(),
  val dailyQuote: QuoteEntity? = null,
  val pinnedQuoteId: Long? = null,
  val favoritesOnly: Boolean = false,
)

@HiltViewModel
class InspirationViewModel
@Inject
constructor(
  private val repository: MemoriesRepository,
  private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  private val favoritesOnly = MutableStateFlow(false)

  init {
    viewModelScope.launch { repository.ensureQuotesSeeded() }
  }

  val uiState: StateFlow<InspirationUiState> =
    combine(repository.observeQuotes(), preferencesRepository.preferences, favoritesOnly) {
        quotes,
        prefs,
        favOnly ->
        val pinnedId = prefs.featurePreferences.pinnedQuoteId
        val daily = repository.pickDailyQuote(quotes, pinnedId)
        val filtered = if (favOnly) quotes.filter { it.isFavorite } else quotes
        InspirationUiState(
          quotes = filtered,
          dailyQuote = daily,
          pinnedQuoteId = pinnedId,
          favoritesOnly = favOnly,
        )
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), InspirationUiState())

  fun toggleFavoritesFilter() {
    favoritesOnly.value = !favoritesOnly.value
  }

  fun toggleFavorite(quote: QuoteEntity) {
    viewModelScope.launch { repository.toggleQuoteFavorite(quote) }
  }

  fun togglePinToHome(quoteId: Long) {
    viewModelScope.launch {
      val prefs = preferencesRepository.preferences.first()
      val nextPinned = if (prefs.featurePreferences.pinnedQuoteId == quoteId) null else quoteId
      preferencesRepository.updateFeaturePreferences(
        prefs.featurePreferences.copy(pinnedQuoteId = nextPinned)
      )
    }
  }

  fun addCustomQuote(text: String, author: String, category: String) {
    if (text.isBlank()) return
    viewModelScope.launch { repository.addCustomQuote(text, author, category) }
  }

  fun deleteQuote(quote: QuoteEntity) {
    viewModelScope.launch { repository.deleteQuote(quote) }
  }
}
