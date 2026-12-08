package com.example.ui.wrapped

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.Formatters
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDesignTokens
import kotlinx.coroutines.launch

@Composable
fun WrappedScreen(
  onBack: () -> Unit,
  onShowSnackbar: (String) -> Unit,
  viewModel: WrappedViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val tokens = LocalDesignTokens.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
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
          IconButton(onClick = onBack, modifier = Modifier.testTag("wrapped_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
          Column {
            Text("Little Days Wrapped", style = MaterialTheme.typography.headlineMedium)
            Text(
              "Your gentle year & month in review",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = tokens.accent)
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        WrappedMode.entries.forEach { m ->
          FilterChip(
            selected = uiState.mode == m,
            onClick = { viewModel.setMode(m) },
            label = { Text(m.label) },
          )
        }
      }
    }

    item {
      PastelCard(tintColor = tokens.accent, modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = { viewModel.shiftPeriod(-1) }) {
            Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous period")
          }
          Text(
            text = uiState.summary?.periodLabel ?: "${uiState.year}",
            style = MaterialTheme.typography.titleLarge,
          )
          IconButton(onClick = { viewModel.shiftPeriod(1) }) {
            Icon(Icons.Filled.ChevronRight, contentDescription = "Next period")
          }
        }
      }
    }

    val summary = uiState.summary
    if (uiState.isLoading || summary == null) {
      item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
          CircularProgressIndicator()
        }
      }
    } else {
      item {
        PastelCard(tintColor = tokens.secondaryAccent, modifier = Modifier.fillMaxWidth()) {
          Text("Total Focus Rhythms", style = MaterialTheme.typography.labelLarge)
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = Formatters.formatHumanDuration(summary.totalFocusSeconds),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.displaySmall,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            "${summary.sessionsCount} logs across ${summary.activeDaysCount} active days • ${Formatters.formatHumanDuration(summary.totalBreakSeconds)} restorative breaks",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(8.dp))
          PastelPillBadge(
            text =
              if (summary.hasPriorData) {
                val sign = if (summary.deltaSeconds >= 0) "+" else "-"
                "$sign${Formatters.formatHumanDuration(kotlin.math.abs(summary.deltaSeconds))} vs previous period"
              } else {
                "First tracked period in this window"
              },
            color = tokens.accent,
          )
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PastelCard(tintColor = tokens.accent, modifier = Modifier.weight(1f)) {
            Text("Top Category", style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              summary.topCategory ?: "Not tracked yet",
              style = MaterialTheme.typography.titleMedium,
            )
          }
          PastelCard(tintColor = tokens.tertiaryAccent, modifier = Modifier.weight(1f)) {
            Text("Most Felt Mood", style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              summary.topMoodLabel ?: "No mood logs",
              style = MaterialTheme.typography.titleMedium,
            )
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PastelCard(tintColor = tokens.secondaryAccent, modifier = Modifier.weight(1f)) {
            Text("Steadiest Habit", style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              summary.topHabitTitle ?: "No check-ins",
              style = MaterialTheme.typography.titleMedium,
            )
          }
          PastelCard(tintColor = tokens.accent, modifier = Modifier.weight(1f)) {
            Text("Deepest Session", style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              if (summary.longestSessionMinutes > 0)
                "${summary.longestSessionTitle ?: "Focus"} (${summary.longestSessionMinutes}m)"
              else "No sessions",
              style = MaterialTheme.typography.titleMedium,
            )
          }
        }
      }

      item {
        Button(
          onClick = {
            scope.launch {
              val uri = viewModel.generateSharePngUri(context)
              if (uri != null) {
                val share =
                  Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                  }
                context.startActivity(Intent.createChooser(share, "Share Little Days Wrapped"))
              } else {
                onShowSnackbar("Could not render summary image")
              }
            }
          },
          modifier = Modifier.fillMaxWidth().testTag("wrapped_share_button"),
        ) {
          Icon(Icons.Outlined.Share, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text("Share Summary Image")
        }
      }
    }

    item { Spacer(modifier = Modifier.height(60.dp)) }
  }
}
