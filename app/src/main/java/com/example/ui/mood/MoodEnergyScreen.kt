package com.example.ui.mood

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.MoodEnergyEntryEntity
import com.example.domain.model.MoodCheckInLabel
import com.example.ui.components.Formatters
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.theme.LocalDesignTokens
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun MoodEnergyScreen(
  onBack: () -> Unit,
  onShowSnackbar: (String) -> Unit,
  viewModel: MoodEnergyViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val tokens = LocalDesignTokens.current
  var moodScore by remember { mutableFloatStateOf(4f) }
  var energyScore by remember { mutableFloatStateOf(3f) }
  var selectedLabel by remember { mutableStateOf(MoodCheckInLabel.CALM) }
  var contextTag by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }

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
          IconButton(onClick = onBack, modifier = Modifier.testTag("mood_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
          Column {
            Text("Mood & Energy", style = MaterialTheme.typography.headlineMedium)
            Text(
              "Gentle check-ins to notice your rhythm",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Switch(
          checked = uiState.isEnabled,
          onCheckedChange = viewModel::setMoodLoggingEnabled,
        )
      }
    }

    if (!uiState.isEnabled) {
      item {
        PastelCard(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, tint = tokens.accent)
            Text("Mood & Energy logging is paused", style = MaterialTheme.typography.titleMedium)
            Text(
              "Past check-ins remain safely stored. Re-enable anytime to log new entries.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = { viewModel.setMoodLoggingEnabled(true) }) {
              Text("Enable Check-Ins")
            }
          }
        }
      }
    } else {
      item {
        PastelCard(tintColor = tokens.secondaryAccent, modifier = Modifier.fillMaxWidth()) {
          Text("How does this moment feel?", style = MaterialTheme.typography.titleMedium)
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            MoodCheckInLabel.entries.forEach { label ->
              FilterChip(
                selected = selectedLabel == label,
                onClick = { selectedLabel = label },
                label = { Text("${label.emoji} ${label.label}") },
              )
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          Text("Mood: ${moodScore.roundToInt()} / 5", style = MaterialTheme.typography.labelLarge)
          Slider(
            value = moodScore,
            onValueChange = { moodScore = it },
            valueRange = 1f..5f,
            steps = 3,
          )
          Text("Energy: ${energyScore.roundToInt()} / 5", style = MaterialTheme.typography.labelLarge)
          Slider(
            value = energyScore,
            onValueChange = { energyScore = it },
            valueRange = 1f..5f,
            steps = 3,
          )
          OutlinedTextField(
            value = contextTag,
            onValueChange = { contextTag = it },
            label = { Text("Context (e.g. Morning walk, Deep work)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(6.dp))
          OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Quick reflection (optional)") },
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(10.dp))
          Button(
            onClick = {
              viewModel.logMoodAndEnergy(
                moodScore = moodScore.roundToInt(),
                energyScore = energyScore.roundToInt(),
                moodLabel = selectedLabel,
                note = note,
                contextTag = contextTag,
              )
              note = ""
              contextTag = ""
              onShowSnackbar("Mood & energy check-in saved")
            },
            modifier = Modifier.fillMaxWidth().testTag("mood_save_button"),
          ) {
            Text("Save Check-In")
          }
        }
      }
    }

    if (uiState.entries.size >= 2) {
      item {
        MoodTrendChartCard(
          entries = uiState.entries.take(12).reversed(),
          avgMood = uiState.averageMood,
          avgEnergy = uiState.averageEnergy,
        )
      }
    }

    item {
      Text(
        "Check-In History (${uiState.entries.size})",
        style = MaterialTheme.typography.titleMedium,
      )
    }

    items(uiState.entries, key = { it.id }) { entry ->
      PastelCard(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              PastelPillBadge(
                text = "${entry.moodLabel.emoji} ${entry.moodLabel.label}",
                color = tokens.accent,
              )
              PastelPillBadge(
                text = "Mood ${entry.moodScore}/5 • Energy ${entry.energyScore}/5",
                color = tokens.secondaryAccent,
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              "${Formatters.formatShortDate(LocalDate.ofEpochDay(entry.dateEpochDay))} • ${Formatters.formatTimestamp(entry.timestampMillis, uiState.use24Hour)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (entry.contextTag.isNotBlank()) {
              Text("Context: ${entry.contextTag}", style = MaterialTheme.typography.bodySmall)
            }
            if (entry.note.isNotBlank()) {
              Text(entry.note, style = MaterialTheme.typography.bodyMedium)
            }
          }
          IconButton(onClick = { viewModel.deleteEntry(entry.id) }) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete mood entry")
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(60.dp)) }
  }
}

@Composable
private fun MoodTrendChartCard(
  entries: List<MoodEnergyEntryEntity>,
  avgMood: Float,
  avgEnergy: Float,
) {
  val tokens = LocalDesignTokens.current
  val moodColor = tokens.accent
  val energyColor = tokens.tertiaryAccent

  PastelCard(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text("Recent Trend", style = MaterialTheme.typography.titleMedium)
      Text(
        "Avg Mood %.1f • Energy %.1f".format(avgMood, avgEnergy),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Spacer(modifier = Modifier.height(10.dp))
    Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
      val stepX = if (entries.size <= 1) size.width else size.width / (entries.size - 1).toFloat()
      fun yForScore(score: Int): Float {
        val norm = ((score - 1).coerceIn(0, 4)) / 4f
        return size.height - 16f - norm * (size.height - 32f)
      }

      val moodPath = Path()
      val energyPath = Path()
      entries.forEachIndexed { idx, e ->
        val x = idx * stepX
        val ym = yForScore(e.moodScore)
        val ye = yForScore(e.energyScore)
        if (idx == 0) {
          moodPath.moveTo(x, ym)
          energyPath.moveTo(x, ye)
        } else {
          moodPath.lineTo(x, ym)
          energyPath.lineTo(x, ye)
        }
        drawCircle(color = moodColor, radius = 6f, center = Offset(x, ym))
        drawCircle(color = energyColor, radius = 5f, center = Offset(x, ye))
      }
      drawPath(moodPath, color = moodColor, style = Stroke(width = 4f, cap = StrokeCap.Round))
      drawPath(energyPath, color = energyColor, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
    }
  }
}
