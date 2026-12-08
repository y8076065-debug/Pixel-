package com.example.ui.inspiration

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.theme.LocalDesignTokens

@Composable
fun InspirationScreen(
  onBack: () -> Unit,
  onShowSnackbar: (String) -> Unit,
  viewModel: InspirationViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val tokens = LocalDesignTokens.current
  var showAdd by remember { mutableStateOf(false) }

  Scaffold(
    containerColor = Color.Transparent,
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showAdd = true },
        containerColor = tokens.buttonPrimaryBg,
        contentColor = tokens.buttonPrimaryFg,
        modifier = Modifier.testTag("inspiration_add_fab"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = "Add quote")
      }
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("inspiration_back_button")) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column {
              Text("Daily Inspiration", style = MaterialTheme.typography.headlineMedium)
              Text(
                "Calm words & personal affirmations",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          FilterChip(
            selected = uiState.favoritesOnly,
            onClick = viewModel::toggleFavoritesFilter,
            label = { Text("Favorites") },
          )
        }
      }

      uiState.dailyQuote?.let { featured ->
        item {
          PastelCard(tintColor = tokens.tertiaryAccent, modifier = Modifier.fillMaxWidth()) {
            Text(
              if (uiState.pinnedQuoteId == featured.id) "Pinned on Today" else "Today's Featured Reflection",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              "\"${featured.text}\"",
              style = MaterialTheme.typography.titleLarge,
              fontStyle = FontStyle.Italic,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text("— ${featured.author}", style = MaterialTheme.typography.labelLarge)
          }
        }
      }

      items(uiState.quotes, key = { it.id }) { quote ->
        val isPinned = uiState.pinnedQuoteId == quote.id
        PastelCard(modifier = Modifier.fillMaxWidth()) {
          Text(
            "\"${quote.text}\"",
            style = MaterialTheme.typography.bodyLarge,
            fontStyle = FontStyle.Italic,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
              Text("— ${quote.author}", style = MaterialTheme.typography.labelMedium)
              PastelPillBadge(text = quote.category, color = tokens.accent)
            }
            Row {
              IconButton(onClick = { viewModel.toggleFavorite(quote) }) {
                Icon(
                  imageVector = if (quote.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                  contentDescription = "Favorite quote",
                )
              }
              IconButton(onClick = {
                viewModel.togglePinToHome(quote.id)
                onShowSnackbar(if (!isPinned) "Pinned quote to Today" else "Unpinned from Today")
              }) {
                Icon(
                  imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                  contentDescription = "Pin quote to Today",
                )
              }
              if (quote.isCustom) {
                IconButton(onClick = { viewModel.deleteQuote(quote) }) {
                  Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete custom quote")
                }
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(80.dp)) }
    }
  }

  if (showAdd) {
    var text by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Personal") }
    AlertDialog(
      onDismissRequest = { showAdd = false },
      containerColor = tokens.cardFill.copy(alpha = 0.98f),
      shape = RoundedCornerShape(tokens.cardCornerRadius),
      title = { Text("Add Custom Quote or Mantra") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text("Quote or affirmation") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = author,
            onValueChange = { author = it },
            label = { Text("Author (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = category,
            onValueChange = { category = it },
            label = { Text("Category") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          enabled = text.isNotBlank(),
          onClick = {
            viewModel.addCustomQuote(text, author, category)
            showAdd = false
            onShowSnackbar("Added to Inspiration deck")
          },
        ) {
          Text("Save")
        }
      },
      dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
    )
  }
}
