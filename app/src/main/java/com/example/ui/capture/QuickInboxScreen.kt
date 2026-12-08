package com.example.ui.capture

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.ViewTimeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.CapturedItemEntity
import com.example.domain.model.CaptureStatus
import com.example.domain.model.CaptureType
import com.example.domain.model.PastelSwatches
import com.example.ui.components.Formatters
import com.example.ui.components.LittleDaysBackdrop
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.LocalLittleDaysAccents

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickInboxScreen(
  onNavigateBack: () -> Unit,
  onShowSnackbar: (String) -> Unit,
  viewModel: QuickCaptureViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val tokens = LocalDesignTokens.current
  val accents = LocalLittleDaysAccents.current

  var quickDraft by remember { mutableStateOf("") }
  var quickType by remember { mutableStateOf(CaptureType.NOTE) }
  var editingItem by remember { mutableStateOf<CapturedItemEntity?>(null) }
  var deletingItem by remember { mutableStateOf<CapturedItemEntity?>(null) }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        is QuickCaptureEvent.Message -> onShowSnackbar(event.text)
      }
    }
  }

  LittleDaysBackdrop {
    Scaffold(
      topBar = {
        TopAppBar(
          title = { Text("Quick Capture Inbox (${state.inboxCount})") },
          navigationIcon = {
            IconButton(onClick = onNavigateBack) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
      },
      containerColor = Color.Transparent,
    ) { innerPadding ->
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.TopCenter,
      ) {
        LazyColumn(
          modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // Fast capture bar
          item {
            PastelCard(tintColor = accents.warmCream) {
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                CaptureType.entries.forEach { t ->
                  FilterChip(
                    selected = quickType == t,
                    onClick = { quickType = t },
                    label = { Text(t.label) },
                  )
                }
              }
              Spacer(modifier = Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                OutlinedTextField(
                  value = quickDraft,
                  onValueChange = { quickDraft = it },
                  label = { Text("Add thought to inbox") },
                  singleLine = true,
                  modifier = Modifier.weight(1f).testTag("inbox_quick_input"),
                  shape = RoundedCornerShape(14.dp),
                )
                Button(
                  onClick = {
                    viewModel.addCapture(quickDraft, quickType)
                    quickDraft = ""
                  },
                  enabled = quickDraft.isNotBlank(),
                  modifier = Modifier.height(48.dp).testTag("inbox_quick_add_button"),
                  shape = RoundedCornerShape(tokens.buttonCornerRadius),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = tokens.buttonPrimaryBg,
                      contentColor = tokens.buttonPrimaryFg,
                    ),
                ) {
                  Icon(Icons.Filled.Add, contentDescription = "Capture")
                }
              }
            }
          }

          // Filters
          item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                InboxStatusFilter.entries.forEach { sf ->
                  FilterChip(
                    selected = state.statusFilter == sf,
                    onClick = { viewModel.setStatusFilter(sf) },
                    label = { Text(sf.label) },
                  )
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FilterChip(
                  selected = state.typeFilter == null,
                  onClick = { viewModel.setTypeFilter(null) },
                  label = { Text("All Types") },
                )
                CaptureType.entries.forEach { t ->
                  FilterChip(
                    selected = state.typeFilter == t,
                    onClick = { viewModel.setTypeFilter(if (state.typeFilter == t) null else t) },
                    label = { Text(t.label) },
                  )
                }
              }
            }
          }

          if (state.filteredItems.isEmpty()) {
            item {
              PastelCard {
                Text(
                  text = "Your inbox is clear. Capture ideas anytime without losing your flow.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          } else {
            items(state.filteredItems, key = { it.id }) { item ->
              val tint = PastelSwatches.parseColor(item.colorHex)
              PastelCard(tintColor = tint, modifier = Modifier.testTag("capture_card_${item.id}")) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PastelPillBadge(text = item.captureType.label, color = tint)
                    if (item.status == CaptureStatus.CONVERTED) {
                      PastelPillBadge(
                        text = "Converted -> ${item.convertedTargetType ?: "Item"}",
                        color = accents.powderBlue,
                      )
                    }
                  }
                  Row {
                    IconButton(
                      onClick = { viewModel.togglePin(item) },
                      modifier = Modifier.size(40.dp),
                    ) {
                      Icon(
                        imageVector = if (item.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (item.isPinned) "Unpin" else "Pin",
                        modifier = Modifier.size(18.dp),
                      )
                    }
                    IconButton(
                      onClick = { editingItem = item },
                      modifier = Modifier.size(40.dp),
                    ) {
                      Icon(Icons.Outlined.Edit, contentDescription = "Edit capture", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                      onClick = { deletingItem = item },
                      modifier = Modifier.size(40.dp),
                    ) {
                      Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete capture", modifier = Modifier.size(18.dp))
                    }
                  }
                }

                Text(text = item.content, style = MaterialTheme.typography.bodyLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Captured ${Formatters.formatTimestamp(item.createdAtMillis, false)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (item.status == CaptureStatus.INBOX) {
                  Spacer(modifier = Modifier.height(10.dp))
                  Text(
                    "Convert into:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    OutlinedButton(
                      onClick = { viewModel.convertToTask(item, scheduleToday = true) },
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier.testTag("convert_task_${item.id}"),
                    ) {
                      Icon(Icons.Outlined.CheckBox, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Task")
                    }
                    OutlinedButton(
                      onClick = { viewModel.convertToTimeline(item) },
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier.testTag("convert_timeline_${item.id}"),
                    ) {
                      Icon(Icons.Outlined.ViewTimeline, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Timeline")
                    }
                    OutlinedButton(
                      onClick = { viewModel.convertToHabit(item) },
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier.testTag("convert_habit_${item.id}"),
                    ) {
                      Icon(Icons.Outlined.Repeat, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Habit")
                    }
                    OutlinedButton(
                      onClick = { viewModel.convertToEvent(item) },
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier.testTag("convert_event_${item.id}"),
                    ) {
                      Icon(Icons.Outlined.Event, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Event")
                    }
                    OutlinedButton(
                      onClick = { viewModel.convertToJournal(item) },
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier.testTag("convert_journal_${item.id}"),
                    ) {
                      Icon(Icons.Outlined.Book, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Journal")
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  editingItem?.let { current ->
    var draft by remember(current.id) { mutableStateOf(current.content) }
    var draftType by remember(current.id) { mutableStateOf(current.captureType) }
    AlertDialog(
      onDismissRequest = { editingItem = null },
      title = { Text("Edit Capture") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            CaptureType.entries.forEach { t ->
              FilterChip(selected = draftType == t, onClick = { draftType = t }, label = { Text(t.label) })
            }
          }
          OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.updateCaptureText(current, draft, draftType)
            editingItem = null
          },
          enabled = draft.isNotBlank(),
        ) { Text("Save") }
      },
      dismissButton = { TextButton(onClick = { editingItem = null }) { Text("Cancel") } },
    )
  }

  deletingItem?.let { current ->
    AlertDialog(
      onDismissRequest = { deletingItem = null },
      title = { Text("Delete captured thought?") },
      text = { Text("\"${current.content.take(80)}\" will be removed permanently.") },
      confirmButton = {
        Button(
          onClick = {
            viewModel.deleteCapture(current.id)
            deletingItem = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { Text("Delete") }
      },
      dismissButton = { TextButton(onClick = { deletingItem = null }) { Text("Cancel") } },
    )
  }
}
