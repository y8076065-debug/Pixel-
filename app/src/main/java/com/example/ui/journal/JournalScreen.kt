package com.example.ui.journal

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.JournalEntryEntity
import com.example.domain.model.MoodType
import com.example.ui.components.Formatters
import com.example.ui.components.LocalPhotoPreview
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.components.copyPickedPhotoToInternalStorage
import com.example.ui.theme.LocalDesignTokens
import kotlinx.coroutines.launch

@Composable
fun JournalScreen(
  onBack: () -> Unit,
  onShowSnackbar: (String) -> Unit,
  viewModel: JournalViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val tokens = LocalDesignTokens.current
  val scope = rememberCoroutineScope()
  var showEditor by remember { mutableStateOf(false) }
  var editingEntry by remember { mutableStateOf<JournalEntryEntity?>(null) }
  var showPinDialog by remember { mutableStateOf(false) }
  var pinInput by remember { mutableStateOf("") }
  var pinError by remember { mutableStateOf<String?>(null) }

  Scaffold(
    containerColor = Color.Transparent,
    floatingActionButton = {
      FloatingActionButton(
        onClick = {
          editingEntry = null
          showEditor = true
        },
        containerColor = tokens.buttonPrimaryBg,
        contentColor = tokens.buttonPrimaryFg,
        modifier = Modifier.testTag("journal_add_fab"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = "Add journal entry")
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
            IconButton(onClick = onBack, modifier = Modifier.testTag("journal_back_button")) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column {
              Text("Daily Journal", style = MaterialTheme.typography.headlineMedium)
              Text(
                "Multi-entry reflections, photos & prompts",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          IconButton(
            onClick = {
              if (uiState.hasPinConfigured && uiState.isPrivateUnlocked) {
                viewModel.lockPrivateEntries()
                onShowSnackbar("Private entries hidden")
              } else {
                pinInput = ""
                pinError = null
                showPinDialog = true
              }
            },
            modifier = Modifier.testTag("journal_pin_button"),
          ) {
            Icon(
              imageVector = if (uiState.isPrivateUnlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
              contentDescription = "Private journal lock",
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
            IconButton(onClick = { viewModel.shiftDate(-1) }) {
              Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous day")
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                Formatters.formatFullDate(uiState.selectedDate),
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                "${uiState.entriesForDate.size} entries on this day",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(onClick = { viewModel.shiftDate(1) }) {
              Icon(Icons.Filled.ChevronRight, contentDescription = "Next day")
            }
          }
        }
      }

      if (uiState.entriesForDate.isEmpty()) {
        item {
          PastelCard(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Outlined.MenuBook, contentDescription = null, tint = tokens.accent)
              Text("Quiet page for this day", style = MaterialTheme.typography.titleMedium)
              Text(
                "Write one calm reflection or attach a snapshot from today.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Button(onClick = { showEditor = true }) { Text("Write Entry") }
            }
          }
        }
      }

      items(uiState.entriesForDate, key = { it.id }) { entry ->
        JournalEntryCard(
          entry = entry,
          use24Hour = uiState.use24Hour,
          onEdit = {
            editingEntry = entry
            showEditor = true
          },
          onDelete = {
            viewModel.deleteEntry(entry.id)
            onShowSnackbar("Journal entry deleted")
          },
        )
      }

      if (uiState.allEntries.size > uiState.entriesForDate.size) {
        item { Text("Recent Entries", style = MaterialTheme.typography.titleMedium) }
        val others = uiState.allEntries.filter { it.dateEpochDay != uiState.selectedDate.toEpochDay() }.take(10)
        items(others, key = { "recent_${it.id}" }) { entry ->
          JournalEntryCard(
            entry = entry,
            use24Hour = uiState.use24Hour,
            onEdit = {
              editingEntry = entry
              showEditor = true
            },
            onDelete = {
              viewModel.deleteEntry(entry.id)
              onShowSnackbar("Journal entry deleted")
            },
          )
        }
      }

      item { Spacer(modifier = Modifier.height(80.dp)) }
    }
  }

  if (showEditor) {
    JournalEditorDialog(
      existing = editingEntry,
      dateEpochDay = editingEntry?.dateEpochDay ?: uiState.selectedDate.toEpochDay(),
      prompts = uiState.prompts,
      onDismiss = {
        showEditor = false
        editingEntry = null
      },
      onSave = { title, body, acc, learned, mood, tags, photo, isPrivate, prompt ->
        viewModel.saveEntry(
          id = editingEntry?.id ?: 0L,
          dateEpochDay = editingEntry?.dateEpochDay ?: uiState.selectedDate.toEpochDay(),
          title = title,
          bodyText = body,
          accomplishedText = acc,
          learnedText = learned,
          mood = mood,
          tagsCsv = tags,
          photoUri = photo,
          isPrivate = isPrivate,
          promptUsed = prompt,
        )
        onShowSnackbar("Journal saved")
      },
    )
  }

  if (showPinDialog) {
    AlertDialog(
      onDismissRequest = { showPinDialog = false },
      containerColor = tokens.cardFill.copy(alpha = 0.97f),
      shape = RoundedCornerShape(tokens.cardCornerRadius),
      title = {
        Text(
          if (uiState.hasPinConfigured) "Unlock Hidden Entries"
          else "Set Private Journal PIN",
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            if (uiState.hasPinConfigured)
              "Enter your local privacy PIN to reveal hidden journal entries."
            else
              "Choose a 4+ digit PIN to hide private entries from the main journal list.",
            style = MaterialTheme.typography.bodySmall,
          )
          OutlinedTextField(
            value = pinInput,
            onValueChange = { pinInput = it.filter { ch -> ch.isDigit() }.take(8) },
            label = { Text("4+ digit PIN") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("journal_pin_input"),
          )
          pinError?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
          }
        }
      },
      confirmButton = {
        Button(
          enabled = pinInput.length >= 4,
          onClick = {
            if (uiState.hasPinConfigured) {
              scope.launch {
                if (viewModel.tryUnlockWithPin(pinInput)) {
                  showPinDialog = false
                  onShowSnackbar("Private entries unlocked")
                } else {
                  pinError = "PIN didn't match"
                }
              }
            } else {
              viewModel.configurePin(pinInput)
              showPinDialog = false
              onShowSnackbar("Privacy PIN saved")
            }
          },
        ) {
          Text(if (uiState.hasPinConfigured) "Unlock" else "Save PIN")
        }
      },
      dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel") } },
    )
  }
}

@Composable
private fun JournalEntryCard(
  entry: JournalEntryEntity,
  use24Hour: Boolean,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  PastelCard(tintColor = tokens.secondaryAccent, modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          entry.title.ifBlank { "Reflection • ${Formatters.formatShortDate(java.time.LocalDate.ofEpochDay(entry.dateEpochDay))}" },
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          "${Formatters.formatShortDate(java.time.LocalDate.ofEpochDay(entry.dateEpochDay))} • ${Formatters.formatTimestamp(entry.createdAtMillis, use24Hour)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Row {
        IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
        IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete") }
      }
    }
    if (entry.promptUsed.isNotBlank()) {
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        "Prompt: ${entry.promptUsed}",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    if (entry.bodyText.isNotBlank()) {
      Spacer(modifier = Modifier.height(6.dp))
      Text(entry.bodyText, style = MaterialTheme.typography.bodyMedium)
    }
    if (entry.accomplishedText.isNotBlank()) {
      Spacer(modifier = Modifier.height(4.dp))
      Text("Appreciated / Done: ${entry.accomplishedText}", style = MaterialTheme.typography.bodySmall)
    }
    if (!entry.photoUri.isNullOrBlank()) {
      Spacer(modifier = Modifier.height(8.dp))
      LocalPhotoPreview(photoPath = entry.photoUri, contentDescription = "Journal photo")
    }
    Spacer(modifier = Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      entry.mood?.let { m -> PastelPillBadge(text = "${m.emoji} ${m.label}", color = tokens.accent) }
      if (entry.isPrivate) PastelPillBadge(text = "Private", color = tokens.tertiaryAccent)
      if (entry.tagsCsv.isNotBlank()) PastelPillBadge(text = entry.tagsCsv, color = tokens.secondaryAccent)
    }
  }
}

@Composable
private fun JournalEditorDialog(
  existing: JournalEntryEntity?,
  dateEpochDay: Long,
  prompts: List<String>,
  onDismiss: () -> Unit,
  onSave: (
    title: String,
    body: String,
    acc: String,
    learned: String,
    mood: MoodType?,
    tags: String,
    photoUri: String?,
    isPrivate: Boolean,
    prompt: String,
  ) -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val context = LocalContext.current
  var title by remember { mutableStateOf(existing?.title ?: "") }
  var promptUsed by remember { mutableStateOf(existing?.promptUsed ?: prompts.firstOrNull().orEmpty()) }
  var bodyText by remember { mutableStateOf(existing?.bodyText ?: "") }
  var accomplished by remember { mutableStateOf(existing?.accomplishedText ?: "") }
  var learned by remember { mutableStateOf(existing?.learnedText ?: "") }
  var mood by remember { mutableStateOf(existing?.mood) }
  var tagsCsv by remember { mutableStateOf(existing?.tagsCsv ?: "") }
  var photoPath by remember { mutableStateOf(existing?.photoUri) }
  var isPrivate by remember { mutableStateOf(existing?.isPrivate ?: false) }

  val pickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        photoPath = copyPickedPhotoToInternalStorage(context, uri)
      }
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = tokens.cardFill.copy(alpha = 0.98f),
    shape = RoundedCornerShape(tokens.cardCornerRadius),
    title = { Text(if (existing == null) "New Journal Entry" else "Edit Entry") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text("Reflection prompt", style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          prompts.forEachIndexed { idx, p ->
            FilterChip(
              selected = promptUsed == p,
              onClick = { promptUsed = p },
              label = { Text("Prompt ${idx + 1}") },
            )
          }
        }
        if (promptUsed.isNotBlank()) {
          Text(
            promptUsed,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Entry title (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = bodyText,
          onValueChange = { bodyText = it },
          label = { Text("Write freely...") },
          minLines = 3,
          modifier = Modifier.fillMaxWidth().testTag("journal_body_input"),
        )
        OutlinedTextField(
          value = accomplished,
          onValueChange = { accomplished = it },
          label = { Text("Small wins today") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = learned,
          onValueChange = { learned = it },
          label = { Text("What did you learn?") },
          modifier = Modifier.fillMaxWidth(),
        )
        Text("Mood", style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          MoodType.entries.forEach { m ->
            FilterChip(
              selected = mood == m,
              onClick = { mood = if (mood == m) null else m },
              label = { Text("${m.emoji} ${m.label}") },
            )
          }
        }
        OutlinedTextField(
          value = tagsCsv,
          onValueChange = { tagsCsv = it },
          label = { Text("Tags (comma separated)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(
          onClick = {
            pickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          }
        ) {
          Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (photoPath == null) "Attach Photo" else "Change Photo")
        }
        if (photoPath != null) {
          LocalPhotoPreview(photoPath = photoPath, contentDescription = "Selected preview")
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = isPrivate, onCheckedChange = { isPrivate = it })
          Text("Mark as Private (hide when PIN locked)")
        }
      }
    },
    confirmButton = {
      Button(
        enabled = title.isNotBlank() || bodyText.isNotBlank() || accomplished.isNotBlank(),
        onClick = {
          onSave(title, bodyText, accomplished, learned, mood, tagsCsv, photoPath, isPrivate, promptUsed)
          onDismiss()
        },
        modifier = Modifier.testTag("journal_editor_save"),
      ) {
        Text("Save")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
