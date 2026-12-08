package com.example.ui.memories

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AutoAwesome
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.MemoryType
import com.example.domain.model.PastelSwatches
import com.example.ui.components.Formatters
import com.example.ui.components.LocalPhotoPreview
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.components.copyPickedPhotoToInternalStorage
import com.example.ui.theme.LocalDesignTokens
import java.time.LocalDate

@Composable
fun MemoryLaneScreen(
  onBack: () -> Unit,
  onShowSnackbar: (String) -> Unit,
  viewModel: MemoryLaneViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val tokens = LocalDesignTokens.current
  var showAddDialog by remember { mutableStateOf(false) }

  Scaffold(
    containerColor = Color.Transparent,
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showAddDialog = true },
        containerColor = tokens.buttonPrimaryBg,
        contentColor = tokens.buttonPrimaryFg,
        modifier = Modifier.testTag("memory_add_fab"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = "Save memory")
      }
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("memory_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
          Column {
            Text("Memory Lane", style = MaterialTheme.typography.headlineMedium)
            Text(
              "A quiet timeline of moments, reflections & milestones",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (uiState.onThisDay.isNotEmpty()) {
        item {
          PastelCard(tintColor = tokens.tertiaryAccent, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = tokens.accent)
              Spacer(modifier = Modifier.width(8.dp))
              Text("On This Day", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(6.dp))
            uiState.onThisDay.take(3).forEach { m ->
              Text(
                "• ${Formatters.formatShortDate(LocalDate.ofEpochDay(m.dateEpochDay))}: ${m.title}",
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
        }
      }

      item {
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FilterChip(
            selected = uiState.selectedType == null,
            onClick = { viewModel.selectType(null) },
            label = { Text("All") },
          )
          MemoryType.entries.forEach { t ->
            FilterChip(
              selected = uiState.selectedType == t,
              onClick = { viewModel.selectType(t) },
              label = { Text(t.label) },
            )
          }
        }
      }

      if (uiState.allMemories.isEmpty()) {
        item {
          PastelCard(modifier = Modifier.fillMaxWidth()) {
            Text("No memories in this filter yet", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              "Save a photo highlight, write a journal entry, or finish a long focus session to grow your Memory Lane.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      items(uiState.allMemories, key = { it.uniqueId }) { item ->
        val tint = PastelSwatches.parseColor(item.colorHex, tokens.accent)
        PastelCard(tintColor = tint, modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            PastelPillBadge(text = item.memoryType.label, color = tint)
            Text(
              Formatters.formatShortDate(LocalDate.ofEpochDay(item.dateEpochDay)),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(item.title, style = MaterialTheme.typography.titleMedium)
          if (item.subtitle.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(item.subtitle, style = MaterialTheme.typography.bodySmall)
          }
          if (!item.photoUri.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            LocalPhotoPreview(photoPath = item.photoUri, contentDescription = item.title)
          }
        }
      }

      item { Spacer(modifier = Modifier.height(80.dp)) }
    }
  }

  if (showAddDialog) {
    AddManualMemoryDialog(
      onDismiss = { showAddDialog = false },
      onSave = { title, caption, photoUri, isPrivate, tags ->
        viewModel.addManualMemory(
          title = title,
          caption = caption,
          photoUri = photoUri,
          isPrivate = isPrivate,
          tagsCsv = tags,
          colorHex = PastelSwatches.all[1].hex,
        )
        onShowSnackbar("Memory saved")
      },
    )
  }
}

@Composable
private fun AddManualMemoryDialog(
  onDismiss: () -> Unit,
  onSave: (title: String, caption: String, photoUri: String?, isPrivate: Boolean, tags: String) -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val context = LocalContext.current
  var title by remember { mutableStateOf("") }
  var caption by remember { mutableStateOf("") }
  var tags by remember { mutableStateOf("") }
  var photoPath by remember { mutableStateOf<String?>(null) }
  var isPrivate by remember { mutableStateOf(false) }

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
    title = { Text("Save a Memory") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = caption,
          onValueChange = { caption = it },
          label = { Text("What happened?") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = tags,
          onValueChange = { tags = it },
          label = { Text("Tags") },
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
          Text(if (photoPath == null) "Attach Photo" else "Photo Ready")
        }
        photoPath?.let {
          LocalPhotoPreview(photoPath = it, contentDescription = "Selected memory photo")
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = isPrivate, onCheckedChange = { isPrivate = it })
          Text("Private memory")
        }
      }
    },
    confirmButton = {
      Button(
        enabled = title.isNotBlank(),
        onClick = {
          onSave(title, caption, photoPath, isPrivate, tags)
          onDismiss()
        },
      ) {
        Text("Save")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
