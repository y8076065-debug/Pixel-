package com.example.ui.countdowns

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.CountdownEntity
import com.example.domain.model.PastelSwatches
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.theme.LocalDesignTokens
import java.time.LocalDate

@Composable
fun CountdownsScreen(
  onBack: () -> Unit,
  onShowSnackbar: (String) -> Unit,
  viewModel: CountdownsViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val tokens = LocalDesignTokens.current
  var showDialog by remember { mutableStateOf(false) }
  var editing by remember { mutableStateOf<CountdownEntity?>(null) }

  Scaffold(
    containerColor = Color.Transparent,
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showDialog = true },
        containerColor = tokens.buttonPrimaryBg,
        contentColor = tokens.buttonPrimaryFg,
        modifier = Modifier.testTag("countdown_add_fab"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = "Add countdown")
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
            IconButton(onClick = onBack, modifier = Modifier.testTag("countdown_back_button")) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column {
              Text("Countdowns", style = MaterialTheme.typography.headlineMedium)
              Text(
                "Track joyful milestones, trips & launches",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          TextButton(onClick = viewModel::toggleShowArchived) {
            Text(if (uiState.showArchived) "Hide Archived" else "Archived")
          }
        }
      }

      if (uiState.items.isEmpty()) {
        item {
          PastelCard(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Outlined.HourglassBottom, contentDescription = null, tint = tokens.accent)
              Text("No countdowns yet", style = MaterialTheme.typography.titleMedium)
              Text(
                "Pin a countdown to see it right on your Today dashboard.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Button(onClick = { showDialog = true }) { Text("Add Countdown") }
            }
          }
        }
      }

      items(uiState.items, key = { it.entity.id }) { display ->
        val item = display.entity
        val tint = PastelSwatches.parseColor(item.colorHex, tokens.accent)
        PastelCard(tintColor = tint, modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(item.title, style = MaterialTheme.typography.titleLarge)
              if (item.subtitle.isNotBlank()) {
                Text(
                  item.subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PastelPillBadge(
                  text = display.primaryLabel,
                  color = if (display.isPast) MaterialTheme.colorScheme.outline else tint,
                )
                PastelPillBadge(text = display.detailLabel, color = tint)
              }
            }
            Row {
              IconButton(onClick = {
                viewModel.togglePin(item)
                onShowSnackbar(if (!item.isPinnedOnHome) "Pinned on Today" else "Unpinned from Today")
              }) {
                Icon(
                  imageVector = if (item.isPinnedOnHome) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                  contentDescription = "Pin countdown to Today",
                )
              }
              IconButton(onClick = { editing = item }) {
                Icon(Icons.Outlined.Edit, contentDescription = "Edit countdown")
              }
              IconButton(onClick = { viewModel.archive(item) }) {
                Icon(Icons.Outlined.Archive, contentDescription = "Archive countdown")
              }
              IconButton(onClick = {
                viewModel.delete(item.id)
                onShowSnackbar("Countdown deleted")
              }) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete countdown")
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(80.dp)) }
    }
  }

  if (showDialog || editing != null) {
    CountdownEditorDialog(
      existing = editing,
      onDismiss = {
        showDialog = false
        editing = null
      },
      onSave = { title, sub, epochDay, isAllDay, mins, color, pinned, remDays ->
        viewModel.saveCountdown(
          id = editing?.id ?: 0L,
          title = title,
          subtitle = sub,
          targetEpochDay = epochDay,
          isAllDay = isAllDay,
          targetMinutes = mins,
          colorHex = color,
          isPinned = pinned,
          reminderDaysBefore = remDays,
        )
        onShowSnackbar("Countdown saved")
      },
    )
  }
}

@Composable
private fun CountdownEditorDialog(
  existing: CountdownEntity?,
  onDismiss: () -> Unit,
  onSave: (
    title: String,
    subtitle: String,
    epochDay: Long,
    isAllDay: Boolean,
    minutes: Int?,
    colorHex: String,
    isPinned: Boolean,
    reminderDaysBefore: Int?,
  ) -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val todayEpoch = remember { LocalDate.now().toEpochDay() }
  var title by remember { mutableStateOf(existing?.title ?: "") }
  var subtitle by remember { mutableStateOf(existing?.subtitle ?: "") }
  var daysAheadStr by remember {
    mutableStateOf(
      existing?.let { (it.targetEpochDay - todayEpoch).toString() } ?: "14"
    )
  }
  var isAllDay by remember { mutableStateOf(existing?.isAllDay ?: true) }
  var hour by remember { mutableStateOf(existing?.targetMinutesFromMidnight?.div(60) ?: 9) }
  var isPinned by remember { mutableStateOf(existing?.isPinnedOnHome ?: true) }
  var reminderDaysBefore by remember { mutableStateOf(existing?.reminderDaysBefore) }
  var colorHex by remember { mutableStateOf(existing?.colorHex ?: PastelSwatches.all[3].hex) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = tokens.cardFill.copy(alpha = 0.97f),
    shape = RoundedCornerShape(tokens.cardCornerRadius),
    title = { Text(if (existing == null) "New Countdown" else "Edit Countdown") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Event / Milestone title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = subtitle,
          onValueChange = { subtitle = it },
          label = { Text("Note (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf("3", "7", "14", "30", "100").forEach { d ->
            FilterChip(
              selected = daysAheadStr == d,
              onClick = { daysAheadStr = d },
              label = { Text("+${d}d") },
            )
          }
        }
        OutlinedTextField(
          value = daysAheadStr,
          onValueChange = { daysAheadStr = it.filter { ch -> ch.isDigit() || ch == '-' } },
          label = { Text("Days from today (e.g. 14)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = isAllDay, onCheckedChange = { isAllDay = it })
          Text("All-day milestone")
          Spacer(modifier = Modifier.weight(1f))
          Checkbox(checked = isPinned, onCheckedChange = { isPinned = it })
          Text("Pin Today")
        }
        if (!isAllDay) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(9, 12, 18, 20).forEach { h ->
              FilterChip(
                selected = hour == h,
                onClick = { hour = h },
                label = { Text("%02d:00".format(h)) },
              )
            }
          }
        }
        Text("Reminder", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(null to "Off", 0 to "Day-of", 1 to "1d prior", 3 to "3d prior").forEach { (d, lbl) ->
            FilterChip(
              selected = reminderDaysBefore == d,
              onClick = { reminderDaysBefore = d },
              label = { Text(lbl) },
            )
          }
        }
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PastelSwatches.all.take(6).forEach { sw ->
            val sel = colorHex.equals(sw.hex, ignoreCase = true)
            Box(
              modifier =
                Modifier.size(30.dp)
                  .clip(CircleShape)
                  .background(sw.color)
                  .border(
                    if (sel) 2.dp else 0.5.dp,
                    if (sel) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                    CircleShape,
                  )
                  .clickable { colorHex = sw.hex }
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        enabled = title.isNotBlank(),
        onClick = {
          val offsetDays = daysAheadStr.toLongOrNull() ?: 7L
          onSave(
            title,
            subtitle,
            todayEpoch + offsetDays,
            isAllDay,
            if (isAllDay) null else hour * 60,
            colorHex,
            isPinned,
            reminderDaysBefore,
          )
          onDismiss()
        },
      ) {
        Text("Save")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
