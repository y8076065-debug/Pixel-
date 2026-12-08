package com.example.ui.search

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.Formatters
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.theme.LocalDesignTokens
import java.time.LocalDate

@Composable
fun SearchScreen(
  onBack: () -> Unit,
  onNavigateToResult: (UniversalSearchResult) -> Unit,
  viewModel: SearchViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val tokens = LocalDesignTokens.current

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("search_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Column {
          Text("Search Everything", style = MaterialTheme.typography.headlineMedium)
          Text(
            "Tasks, habits, journals, goals, events & sessions",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    item {
      OutlinedTextField(
        value = uiState.query,
        onValueChange = viewModel::updateQuery,
        label = { Text("Search across your Life OS") },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        trailingIcon = {
          if (uiState.query.isNotEmpty()) {
            IconButton(onClick = { viewModel.updateQuery("") }) {
              Icon(Icons.Filled.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("search_input_field"),
      )
    }

    item {
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        SearchSortMode.entries.forEach { s ->
          FilterChip(
            selected = uiState.sortMode == s,
            onClick = { viewModel.setSortMode(s) },
            label = { Text("Sort: ${s.label}") },
          )
        }
        FilterChip(
          selected = uiState.selectedType == null,
          onClick = { viewModel.selectType(null) },
          label = { Text("All") },
        )
        SearchResultType.entries.forEach { t ->
          FilterChip(
            selected = uiState.selectedType == t,
            onClick = { viewModel.selectType(t) },
            label = { Text(t.label) },
          )
        }
      }
    }

    if (uiState.query.trim().length < 2) {
      if (uiState.recentQueries.isNotEmpty()) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Recent Searches", style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = viewModel::clearRecentQueries) { Text("Clear") }
          }
        }
        item {
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            uiState.recentQueries.forEach { q ->
              FilterChip(
                selected = false,
                onClick = { viewModel.updateQuery(q) },
                label = { Text(q) },
              )
            }
          }
        }
      } else {
        item {
          PastelCard(modifier = Modifier.fillMaxWidth()) {
            Text(
              "Type at least 2 characters to search across all your offline data.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else if (uiState.results.isEmpty()) {
      item {
        PastelCard(modifier = Modifier.fillMaxWidth()) {
          Text("No matches for \"${uiState.query}\"", style = MaterialTheme.typography.titleMedium)
          Text(
            "Try another word or clear the module filter.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    } else {
      items(uiState.results, key = { it.id }) { res ->
        PastelCard(
          onClick = {
            viewModel.commitRecentQuery(uiState.query)
            onNavigateToResult(res)
          },
          modifier = Modifier.fillMaxWidth().testTag("search_result_${res.id}"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            PastelPillBadge(text = res.type.label, color = tokens.accent)
            res.dateEpochDay?.let { epoch ->
              Text(
                Formatters.formatShortDate(LocalDate.ofEpochDay(epoch)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = highlightMatch(res.title, uiState.query, tokens.accent),
            style = MaterialTheme.typography.titleMedium,
          )
          if (res.snippet.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = highlightMatch(res.snippet, uiState.query, tokens.accent),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
            )
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(60.dp)) }
  }
}

private fun highlightMatch(
  text: String,
  query: String,
  highlightColor: androidx.compose.ui.graphics.Color,
) = buildAnnotatedString {
  val clean = query.trim()
  if (clean.isEmpty()) {
    append(text)
    return@buildAnnotatedString
  }
  val idx = text.indexOf(clean, ignoreCase = true)
  if (idx < 0) {
    append(text)
  } else {
    append(text.substring(0, idx))
    withStyle(SpanStyle(fontWeight = FontWeight.Bold, background = highlightColor.copy(alpha = 0.28f))) {
      append(text.substring(idx, idx + clean.length))
    }
    append(text.substring(idx + clean.length))
  }
}
