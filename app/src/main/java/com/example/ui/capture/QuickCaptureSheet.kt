package com.example.ui.capture

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.CaptureType
import com.example.ui.theme.LocalDesignTokens

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickCaptureSheet(
  inboxCount: Int,
  onDismiss: () -> Unit,
  onSaveCapture: (String, CaptureType) -> Unit,
  onOpenInbox: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var content by remember { mutableStateOf("") }
  var selectedType by remember { mutableStateOf(CaptureType.NOTE) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = tokens.cardFill.copy(alpha = if (tokens.isDark) 0.95f else 0.97f),
    shape = RoundedCornerShape(topStart = tokens.cardCornerRadius, topEnd = tokens.cardCornerRadius),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Quick Capture", style = MaterialTheme.typography.headlineSmall)
        }
        TextButton(
          onClick = {
            onDismiss()
            onOpenInbox()
          },
          modifier = Modifier.testTag("open_inbox_from_sheet"),
        ) {
          Icon(Icons.Outlined.Inbox, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Inbox ($inboxCount)")
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CaptureType.entries.forEach { type ->
          FilterChip(
            selected = selectedType == type,
            onClick = { selectedType = type },
            label = { Text(type.label) },
            modifier = Modifier.testTag("capture_type_${type.name}"),
          )
        }
      }

      OutlinedTextField(
        value = content,
        onValueChange = { content = it },
        label = { Text("Capture a thought, task, or reminder...") },
        placeholder = { Text("Jot it down fast—organize whenever you're ready") },
        minLines = 3,
        maxLines = 5,
        modifier = Modifier.fillMaxWidth().testTag("quick_capture_input"),
        shape = RoundedCornerShape(16.dp),
      )

      Button(
        onClick = {
          if (content.isNotBlank()) {
            onSaveCapture(content, selectedType)
            content = ""
            onDismiss()
          }
        },
        enabled = content.isNotBlank(),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_quick_capture_button"),
        shape = RoundedCornerShape(tokens.buttonCornerRadius),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = tokens.buttonPrimaryBg,
            contentColor = tokens.buttonPrimaryFg,
          ),
      ) {
        Text("Save to Inbox", style = MaterialTheme.typography.titleMedium)
      }
    }
  }
}
