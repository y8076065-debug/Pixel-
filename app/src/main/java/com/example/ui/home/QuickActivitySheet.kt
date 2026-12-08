package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ClassificationEntity
import com.example.domain.model.ActivityIcon
import com.example.domain.model.PastelSwatches
import com.example.domain.model.TimerMode
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickActivitySheet(
  categories: List<CategoryEntity>,
  classifications: List<ClassificationEntity>,
  defaultDurationMinutes: Int,
  defaultTimerMode: TimerMode,
  onDismiss: () -> Unit,
  onStart: (
    name: String,
    category: CategoryEntity,
    classification: ClassificationEntity?,
    mode: TimerMode,
    targetMinutes: Int,
  ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var name by remember { mutableStateOf("") }
  var selectedCategory by remember(categories) {
    mutableStateOf(categories.firstOrNull())
  }
  var selectedClassification by remember(classifications, selectedCategory) {
    mutableStateOf(
      classifications.firstOrNull {
        it.name == selectedCategory?.defaultClassificationName
      } ?: classifications.firstOrNull()
    )
  }
  var timerMode by remember { mutableStateOf(defaultTimerMode) }
  var targetMinutes by remember { mutableIntStateOf(defaultDurationMinutes.coerceIn(5, 180)) }

  val tokens = com.example.ui.theme.LocalDesignTokens.current
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = tokens.cardFill.copy(alpha = if (tokens.isDark) 0.94f else 0.96f),
    shape = RoundedCornerShape(topStart = tokens.cardCornerRadius, topEnd = tokens.cardCornerRadius),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Filled.Bolt,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Quick Activity",
          style = MaterialTheme.typography.headlineSmall,
        )
      }
      Text(
        text = "Track anything spontaneous right now—planned or not.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("What are you doing?") },
        placeholder = { Text("e.g., Video editing, Evening walk, Sketching") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("quick_activity_name_input"),
        shape = RoundedCornerShape(tokens.buttonCornerRadius),
      )

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Category", style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          categories.forEach { cat ->
            val isSelected = selectedCategory?.id == cat.id
            val color = PastelSwatches.parseColor(cat.colorHex)
            Surface(
              modifier =
                Modifier.clip(RoundedCornerShape(tokens.pillCornerRadius))
                  .clickable {
                    selectedCategory = cat
                    selectedClassification =
                      classifications.firstOrNull { it.name == cat.defaultClassificationName }
                        ?: selectedClassification
                  }
                  .testTag("quick_category_${cat.name}"),
              shape = RoundedCornerShape(tokens.pillCornerRadius),
              color = if (isSelected) color else MaterialTheme.colorScheme.surfaceVariant,
              border =
                if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface)
                else null,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(10.dp).clip(CircleShape).background(color)
                )
                Icon(
                  imageVector = ActivityIcon.fromKey(cat.iconKey).icon,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Text(cat.name, style = MaterialTheme.typography.labelLarge)
              }
            }
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Timer mode", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          TimerMode.entries.forEach { mode ->
            FilterChip(
              selected = timerMode == mode,
              onClick = { timerMode = mode },
              label = { Text(mode.label) },
              modifier = Modifier.testTag("quick_mode_${mode.name}"),
            )
          }
        }
      }

      if (timerMode == TimerMode.COUNTDOWN) {
        Column {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Target duration", style = MaterialTheme.typography.labelLarge)
            Text("${targetMinutes} min", style = MaterialTheme.typography.titleSmall)
          }
          Slider(
            value = targetMinutes.toFloat(),
            onValueChange = { targetMinutes = ((it / 5f).roundToInt() * 5).coerceIn(5, 180) },
            valueRange = 5f..180f,
          )
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(15, 25, 45, 60, 90).forEach { preset ->
              FilterChip(
                selected = targetMinutes == preset,
                onClick = { targetMinutes = preset },
                label = { Text("${preset}m") },
              )
            }
          }
        }
      }

      Button(
        onClick = {
          val cat = selectedCategory ?: return@Button
          onStart(name.trim(), cat, selectedClassification, timerMode, targetMinutes)
        },
        enabled = name.isNotBlank() && selectedCategory != null,
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("quick_activity_start_button"),
        shape = RoundedCornerShape(tokens.buttonCornerRadius),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = tokens.buttonPrimaryBg,
            contentColor = tokens.buttonPrimaryFg,
          ),
      ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Start Tracking", style = MaterialTheme.typography.titleMedium)
      }
    }
  }
}
