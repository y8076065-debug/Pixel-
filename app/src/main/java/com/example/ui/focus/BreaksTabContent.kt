package com.example.ui.focus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.BreakKind
import com.example.domain.model.BreakStatus
import com.example.timer.formatDuration
import com.example.ui.components.Formatters
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.LocalLittleDaysAccents

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BreaksTabContent(
  state: FocusUiState,
  onStartBreak: (BreakKind, Int, String) -> Unit,
  onExtendBreak: (Int) -> Unit,
  onFinishBreak: (skipped: Boolean) -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val accents = LocalLittleDaysAccents.current
  var selectedKind by remember { mutableStateOf(BreakKind.SHORT_BREAK) }
  var selectedMinutes by remember { mutableIntStateOf(5) }
  var breakNote by remember { mutableStateOf("") }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 124.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    state.standaloneBreak?.let { active ->
      item {
        PastelCard(tintColor = accents.butter, modifier = Modifier.testTag("active_break_card")) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Outlined.Coffee, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(active.kind.label, style = MaterialTheme.typography.titleMedium)
            }
            Text(
              text = formatDuration(active.remainingSeconds),
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Bold,
              style = MaterialTheme.typography.headlineMedium,
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          val prog =
            if (active.totalPlannedSeconds > 0L)
              1f - (active.remainingSeconds.toFloat() / active.totalPlannedSeconds.toFloat()).coerceIn(0f, 1f)
            else 0f
          LinearProgressIndicator(
            progress = { prog },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)),
          )
          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = { onExtendBreak(5) },
              modifier = Modifier.weight(1f).testTag("standalone_break_extend_5"),
              shape = RoundedCornerShape(14.dp),
            ) { Text("+5m") }
            OutlinedButton(
              onClick = { onFinishBreak(true) },
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(14.dp),
            ) { Text("Skip") }
            Button(
              onClick = { onFinishBreak(false) },
              modifier = Modifier.weight(1f).testTag("standalone_break_done"),
              shape = RoundedCornerShape(14.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = tokens.buttonPrimaryBg,
                  contentColor = tokens.buttonPrimaryFg,
                ),
            ) { Text("Done") }
          }
        }
      }
    }

    if (state.standaloneBreak == null) {
      item {
        PastelCard(tintColor = accents.butter) {
          Text("Start a Restorative Break", style = MaterialTheme.typography.titleLarge)
          Text(
            text = "Breaks are tracked separately so your focus totals stay accurate.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(10.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            BreakKind.entries.forEach { k ->
              FilterChip(
                selected = selectedKind == k,
                onClick = {
                  selectedKind = k
                  selectedMinutes =
                    when (k) {
                      BreakKind.SHORT_BREAK -> 5
                      BreakKind.LONG_BREAK -> 15
                      BreakKind.MINDFUL_PAUSE -> 3
                    }
                },
                label = { Text(k.label) },
              )
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(3, 5, 10, 15, 20).forEach { mins ->
              FilterChip(
                selected = selectedMinutes == mins,
                onClick = { selectedMinutes = mins },
                label = { Text("${mins}m") },
              )
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = breakNote,
            onValueChange = { breakNote = it },
            label = { Text("Break idea (tea, stretch, walk...)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(12.dp))
          Button(
            onClick = {
              onStartBreak(selectedKind, selectedMinutes, breakNote)
              breakNote = ""
            },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("start_standalone_break_button"),
            shape = RoundedCornerShape(tokens.buttonCornerRadius),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = tokens.buttonPrimaryBg,
                contentColor = tokens.buttonPrimaryFg,
              ),
          ) {
            Text("Begin ${selectedMinutes}m ${selectedKind.label}")
          }
        }
      }
    }

    item {
      PastelCard(tintColor = accents.powderBlue) {
        Text("Today's Break Summary", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "${state.completedBreaksToday} completed • ${Formatters.formatHumanDuration(state.totalBreakSecondsToday)} total rest",
          style = MaterialTheme.typography.bodyMedium,
        )
      }
    }

    if (state.todayBreaks.isNotEmpty()) {
      item { Text("Break Log", style = MaterialTheme.typography.titleMedium) }
      items(state.todayBreaks, key = { it.id }) { b ->
        PastelCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(b.breakKind.label, style = MaterialTheme.typography.titleSmall)
              if (b.note.isNotBlank()) {
                Text(b.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
            PastelPillBadge(
              text = if (b.status == BreakStatus.SKIPPED) "Skipped" else Formatters.formatHumanDuration(b.actualSeconds),
              color = if (b.status == BreakStatus.SKIPPED) MaterialTheme.colorScheme.surfaceVariant else accents.butter,
            )
          }
        }
      }
    }
  }
}
