package com.example.ui.widgets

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.DashboardWidgetConfig
import com.example.domain.model.DashboardWidgetType
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.theme.LocalDesignTokens

@Composable
fun WidgetsCustomizeScreen(
  onBack: () -> Unit,
  onShowSnackbar: (String) -> Unit,
  viewModel: WidgetsCustomizeViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val tokens = LocalDesignTokens.current
  var editingWidget by remember { mutableStateOf<DashboardWidgetConfig?>(null) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("widgets_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
          Column {
            Text("Dashboard Widgets", style = MaterialTheme.typography.headlineMedium)
            Text(
              "Customize your in-app Today dashboard layout",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        TextButton(
          onClick = {
            viewModel.resetDefaults()
            onShowSnackbar("Widgets reset to default")
          },
          modifier = Modifier.testTag("widgets_reset_button"),
        ) {
          Text("Reset")
        }
      }
    }

    itemsIndexed(uiState.widgets, key = { _, w -> w.id }) { idx, widget ->
      PastelCard(
        tintColor = if (widget.isVisible) tokens.accent else null,
        modifier = Modifier.fillMaxWidth().testTag("widget_row_${widget.id}"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              widget.customTitle.ifBlank { widget.type.title },
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              widget.type.description,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = widget.isVisible,
            onCheckedChange = { viewModel.toggleVisibility(widget.id) },
            modifier = Modifier.testTag("widget_toggle_${widget.id}"),
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { viewModel.toggleSize(widget.id) }) {
              Text("Size: ${widget.size.label}")
            }
            if (widget.customTitle.isNotBlank()) {
              PastelPillBadge(text = "Renamed", color = tokens.secondaryAccent)
            }
          }
          Row {
            IconButton(onClick = { editingWidget = widget }) {
              Icon(Icons.Outlined.Edit, contentDescription = "Edit widget")
            }
            IconButton(onClick = { viewModel.moveUp(idx) }, enabled = idx > 0) {
              Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up")
            }
            IconButton(onClick = { viewModel.moveDown(idx) }, enabled = idx < uiState.widgets.lastIndex) {
              Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down")
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(60.dp)) }
  }

  editingWidget?.let { target ->
    var customTitle by remember(target.id) { mutableStateOf(target.customTitle) }
    var linkedId by remember(target.id) { mutableStateOf(target.linkedRecordId) }
    AlertDialog(
      onDismissRequest = { editingWidget = null },
      containerColor = tokens.cardFill.copy(alpha = 0.98f),
      shape = RoundedCornerShape(tokens.cardCornerRadius),
      title = { Text("Configure ${target.type.title}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = customTitle,
            onValueChange = { customTitle = it },
            label = { Text("Custom widget title (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          if (target.type == DashboardWidgetType.GOAL_PROGRESS && uiState.goals.isNotEmpty()) {
            Text("Focus goal", style = MaterialTheme.typography.labelLarge)
            uiState.goals.take(4).forEach { g ->
              FilterChip(
                selected = linkedId == g.id,
                onClick = { linkedId = if (linkedId == g.id) null else g.id },
                label = { Text(g.title) },
              )
            }
          }
          if (target.type == DashboardWidgetType.COUNTDOWN && uiState.countdowns.isNotEmpty()) {
            Text("Spotlight countdown", style = MaterialTheme.typography.labelLarge)
            uiState.countdowns.take(4).forEach { c ->
              FilterChip(
                selected = linkedId == c.id,
                onClick = { linkedId = if (linkedId == c.id) null else c.id },
                label = { Text(c.title) },
              )
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.updateTitleAndLink(target.id, customTitle, linkedId)
            editingWidget = null
            onShowSnackbar("Widget updated")
          }
        ) {
          Text("Save")
        }
      },
      dismissButton = { TextButton(onClick = { editingWidget = null }) { Text("Cancel") } },
    )
  }
}
