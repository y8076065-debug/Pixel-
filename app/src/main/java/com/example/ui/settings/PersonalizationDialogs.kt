package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.CardStyleOption
import com.example.domain.model.ClockConfig
import com.example.domain.model.ClockPlacement
import com.example.domain.model.ClockStyle
import com.example.domain.model.ColorCustomization
import com.example.domain.model.DashboardDensity
import com.example.domain.model.DateFormatStyle
import com.example.domain.model.DesignMode
import com.example.domain.model.FontPersonality
import com.example.domain.model.FontWeightBias
import com.example.domain.model.HomeLayoutConfig
import com.example.domain.model.HomeLayoutPreset
import com.example.domain.model.HomeSection
import com.example.domain.model.PastelSwatches
import com.example.domain.model.SummaryStyle
import com.example.domain.model.TypographyConfig
import com.example.ui.components.HomeClockWidget
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.buildLittleDaysTypography
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TypographyCustomizerSheet(
  initialConfig: TypographyConfig,
  designMode: DesignMode,
  onApply: (TypographyConfig) -> Unit,
  onPreviewLive: (TypographyConfig) -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var draft by remember { mutableStateOf(initialConfig) }
  val previewTypography = remember(draft, designMode) { buildLittleDaysTypography(draft, designMode) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = tokens.cardFill.copy(alpha = if (tokens.isDark) 0.96f else 0.98f),
    shape = RoundedCornerShape(topStart = tokens.cardCornerRadius, topEnd = tokens.cardCornerRadius),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Typography Studio", style = MaterialTheme.typography.headlineSmall)
        TextButton(onClick = { draft = TypographyConfig() }) { Text("Reset") }
      }

      // Live Typography Preview Box
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        color = tokens.cardFill,
        border = BorderStroke(1.dp, tokens.accent.copy(alpha = 0.6f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "Your day, your pace",
            style = previewTypography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Gentle progress on creative focus, movement, and quiet reading.",
            style = previewTypography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "TRACKED 45M • GOAL 1H",
            style = previewTypography.labelSmall,
            color = tokens.accent,
          )
        }
      }

      Text("Font personality", style = MaterialTheme.typography.labelLarge)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        FontPersonality.entries.forEach { fp ->
          FilterChip(
            selected = draft.fontPersonality == fp,
            onClick = { draft = draft.copy(fontPersonality = fp) },
            label = { Text(fp.title) },
            modifier = Modifier.testTag("font_personality_${fp.name}"),
          )
        }
      }

      Text("Font weight bias", style = MaterialTheme.typography.labelLarge)
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FontWeightBias.entries.forEach { wb ->
          FilterChip(
            selected = draft.weightBias == wb,
            onClick = { draft = draft.copy(weightBias = wb) },
            label = { Text(wb.label) },
          )
        }
      }

      LabeledSlider(
        label = "Heading size (${(draft.headingScale * 100).roundToInt()}%)",
        value = draft.headingScale,
        range = 0.85f..1.25f,
        onValueChange = { draft = draft.copy(headingScale = it) },
      )
      LabeledSlider(
        label = "Body size (${(draft.bodyScale * 100).roundToInt()}%)",
        value = draft.bodyScale,
        range = 0.85f..1.25f,
        onValueChange = { draft = draft.copy(bodyScale = it) },
      )
      LabeledSlider(
        label = "Small text size (${(draft.smallScale * 100).roundToInt()}%)",
        value = draft.smallScale,
        range = 0.85f..1.25f,
        onValueChange = { draft = draft.copy(smallScale = it) },
      )
      LabeledSlider(
        label = "Letter spacing (${String.format("%.2f", draft.letterSpacingEm)}em)",
        value = draft.letterSpacingEm,
        range = -0.03f..0.08f,
        onValueChange = { draft = draft.copy(letterSpacingEm = it) },
      )
      LabeledSlider(
        label = "Line height (${String.format("%.2f", draft.lineHeightMultiplier)}×)",
        value = draft.lineHeightMultiplier,
        range = 0.90f..1.30f,
        onValueChange = { draft = draft.copy(lineHeightMultiplier = it) },
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = {
            onPreviewLive(draft)
            onDismiss()
          },
          modifier = Modifier.weight(1f).height(48.dp),
          shape = RoundedCornerShape(tokens.buttonCornerRadius),
        ) {
          Text("Preview App")
        }
        Button(
          onClick = {
            onApply(draft)
            onDismiss()
          },
          modifier = Modifier.weight(1f).height(48.dp).testTag("apply_typography_button"),
          shape = RoundedCornerShape(tokens.buttonCornerRadius),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = tokens.buttonPrimaryBg,
              contentColor = tokens.buttonPrimaryFg,
            ),
        ) {
          Text("Apply")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorCustomizerSheet(
  initialConfig: ColorCustomization,
  onApply: (ColorCustomization) -> Unit,
  onPreviewLive: (ColorCustomization) -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var draft by remember { mutableStateOf(initialConfig) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = tokens.cardFill.copy(alpha = if (tokens.isDark) 0.96f else 0.98f),
    shape = RoundedCornerShape(topStart = tokens.cardCornerRadius, topEnd = tokens.cardCornerRadius),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Custom Colors", style = MaterialTheme.typography.headlineSmall)
        TextButton(onClick = { draft = ColorCustomization() }) { Text("Clear Custom") }
      }

      ColorSwatchPickerRow(
        title = "Accent color",
        selectedHex = draft.customAccentHex,
        onSelect = { draft = draft.copy(customAccentHex = it) },
      )
      ColorSwatchPickerRow(
        title = "Background color",
        selectedHex = draft.customBackgroundHex,
        onSelect = { draft = draft.copy(customBackgroundHex = it) },
      )
      ColorSwatchPickerRow(
        title = "Card surface color",
        selectedHex = draft.customCardHex,
        onSelect = { draft = draft.copy(customCardHex = it) },
      )
      ColorSwatchPickerRow(
        title = "Primary text color",
        selectedHex = draft.customPrimaryTextHex,
        onSelect = { draft = draft.copy(customPrimaryTextHex = it) },
      )
      ColorSwatchPickerRow(
        title = "Secondary text color",
        selectedHex = draft.customSecondaryTextHex,
        onSelect = { draft = draft.copy(customSecondaryTextHex = it) },
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Gradient canvas background", style = MaterialTheme.typography.titleSmall)
          Text(
            "Blend background into a soft ambient gradient",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = draft.useGradientBackground,
          onCheckedChange = { draft = draft.copy(useGradientBackground = it) },
        )
      }

      if (draft.useGradientBackground) {
        ColorSwatchPickerRow(
          title = "Gradient end color",
          selectedHex = draft.customGradientEndHex,
          onSelect = { draft = draft.copy(customGradientEndHex = it) },
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = {
            onPreviewLive(draft)
            onDismiss()
          },
          modifier = Modifier.weight(1f).height(48.dp),
          shape = RoundedCornerShape(tokens.buttonCornerRadius),
        ) {
          Text("Preview App")
        }
        Button(
          onClick = {
            onApply(draft)
            onDismiss()
          },
          modifier = Modifier.weight(1f).height(48.dp).testTag("apply_colors_button"),
          shape = RoundedCornerShape(tokens.buttonCornerRadius),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = tokens.buttonPrimaryBg,
              contentColor = tokens.buttonPrimaryFg,
            ),
        ) {
          Text("Apply")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ClockCustomizerSheet(
  initialConfig: ClockConfig,
  use24Hour: Boolean,
  onToggle24Hour: (Boolean) -> Unit,
  onUpdate: (ClockConfig) -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var draft by remember { mutableStateOf(initialConfig) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = tokens.cardFill.copy(alpha = if (tokens.isDark) 0.96f else 0.98f),
    shape = RoundedCornerShape(topStart = tokens.cardCornerRadius, topEnd = tokens.cardCornerRadius),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("Clock & Time Appearance", style = MaterialTheme.typography.headlineSmall)

      // Live Clock Preview
      HomeClockWidget(
        clockConfig = draft.copy(showHomeClock = true),
        use24HourFormat = use24Hour,
        today = LocalDate.now(),
      )

      Text("Clock style", style = MaterialTheme.typography.labelLarge)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        ClockStyle.entries.forEach { cs ->
          FilterChip(
            selected = draft.clockStyle == cs,
            onClick = {
              draft = draft.copy(clockStyle = cs)
              onUpdate(draft)
            },
            label = { Text(cs.title) },
            modifier = Modifier.testTag("clock_style_${cs.name}"),
          )
        }
      }

      Text("Date format", style = MaterialTheme.typography.labelLarge)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        DateFormatStyle.entries.forEach { df ->
          FilterChip(
            selected = draft.dateFormatStyle == df,
            onClick = {
              draft = draft.copy(dateFormatStyle = df)
              onUpdate(draft)
            },
            label = { Text(df.title) },
          )
        }
      }

      ToggleRow("Show Home clock widget", draft.showHomeClock) {
        draft = draft.copy(showHomeClock = it)
        onUpdate(draft)
      }
      ToggleRow("24-hour clock format", use24Hour) { onToggle24Hour(it) }
      ToggleRow("Show seconds", draft.showSeconds) {
        draft = draft.copy(showSeconds = it)
        onUpdate(draft)
      }
      ToggleRow("Show date on clock", draft.showDate) {
        draft = draft.copy(showDate = it)
        onUpdate(draft)
      }

      Button(
        onClick = onDismiss,
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(tokens.buttonCornerRadius),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = tokens.buttonPrimaryBg,
            contentColor = tokens.buttonPrimaryFg,
          ),
      ) {
        Text("Done")
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeLayoutCustomizerSheet(
  initialConfig: HomeLayoutConfig,
  onSelectPreset: (HomeLayoutPreset) -> Unit,
  onUpdate: (HomeLayoutConfig) -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var draft by remember(initialConfig) { mutableStateOf(initialConfig) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = tokens.cardFill.copy(alpha = if (tokens.isDark) 0.96f else 0.98f),
    shape = RoundedCornerShape(topStart = tokens.cardCornerRadius, topEnd = tokens.cardCornerRadius),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("Home Dashboard Layout", style = MaterialTheme.typography.headlineSmall)

      Text("Ready-made presets", style = MaterialTheme.typography.labelLarge)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        HomeLayoutPreset.entries.forEach { preset ->
          FilterChip(
            selected = draft.layoutPreset == preset,
            onClick = { onSelectPreset(preset) },
            label = { Text(preset.title) },
            modifier = Modifier.testTag("layout_preset_${preset.name}"),
          )
        }
      }

      OutlinedTextField(
        value = draft.customGreeting,
        onValueChange = {
          draft = draft.copy(customGreeting = it)
          onUpdate(draft)
        },
        label = { Text("Custom greeting (leave blank for time-of-day)") },
        placeholder = { Text("e.g., Cozy focus space") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("custom_greeting_input"),
      )

      Text("Density & Card style", style = MaterialTheme.typography.labelLarge)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DashboardDensity.entries.forEach { d ->
          FilterChip(
            selected = draft.density == d,
            onClick = {
              draft = draft.copy(density = d)
              onUpdate(draft)
            },
            label = { Text(d.label) },
          )
        }
      }
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        CardStyleOption.entries.forEach { cs ->
          FilterChip(
            selected = draft.cardStyle == cs,
            onClick = {
              draft = draft.copy(cardStyle = cs)
              onUpdate(draft)
            },
            label = { Text(cs.label) },
          )
        }
      }

      Text("Clock placement", style = MaterialTheme.typography.labelLarge)
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ClockPlacement.entries.forEach { cp ->
          FilterChip(
            selected = draft.clockPlacement == cp,
            onClick = {
              draft = draft.copy(clockPlacement = cp)
              onUpdate(draft)
            },
            label = { Text(cp.label) },
          )
        }
      }

      Text("Daily summary style", style = MaterialTheme.typography.labelLarge)
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SummaryStyle.entries.forEach { ss ->
          FilterChip(
            selected = draft.summaryStyle == ss,
            onClick = {
              draft = draft.copy(summaryStyle = ss)
              onUpdate(draft)
            },
            label = { Text(ss.label) },
          )
        }
      }

      ToggleRow("Start summary widget expanded", draft.summaryExpanded) {
        draft = draft.copy(summaryExpanded = it)
        onUpdate(draft)
      }

      ColorSwatchPickerRow(
        title = "Summary widget background tint",
        selectedHex = draft.widgetTintHex,
        onSelect = {
          draft = draft.copy(widgetTintHex = it)
          onUpdate(draft)
        },
      )

      Text("Section visibility & order", style = MaterialTheme.typography.labelLarge)
      val order = draft.sectionOrder.ifEmpty { HomeSection.entries.toList() }
      order.forEachIndexed { idx, section ->
        val visible = section !in draft.hiddenSections
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(tokens.buttonCornerRadius),
          color = tokens.cardFill,
          border = BorderStroke(1.dp, tokens.cardBorder),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Switch(
              checked = visible,
              onCheckedChange = { show ->
                val nextHidden =
                  if (show) draft.hiddenSections - section
                  else draft.hiddenSections + section
                draft = draft.copy(hiddenSections = nextHidden)
                onUpdate(draft)
              },
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = section.label,
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              enabled = idx > 0,
              onClick = {
                val mutable = order.toMutableList()
                val moved = mutable.removeAt(idx)
                mutable.add(idx - 1, moved)
                draft = draft.copy(sectionOrder = mutable)
                onUpdate(draft)
              },
            ) {
              Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move section up")
            }
            IconButton(
              enabled = idx < order.lastIndex,
              onClick = {
                val mutable = order.toMutableList()
                val moved = mutable.removeAt(idx)
                mutable.add(idx + 1, moved)
                draft = draft.copy(sectionOrder = mutable)
                onUpdate(draft)
              },
            ) {
              Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move section down")
            }
          }
        }
      }

      Button(
        onClick = onDismiss,
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(tokens.buttonCornerRadius),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = tokens.buttonPrimaryBg,
            contentColor = tokens.buttonPrimaryFg,
          ),
      ) {
        Text("Done")
      }
    }
  }
}

@Composable
private fun LabeledSlider(
  label: String,
  value: Float,
  range: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
) {
  Column {
    Text(label, style = MaterialTheme.typography.labelLarge)
    Slider(value = value, onValueChange = onValueChange, valueRange = range)
  }
}

@Composable
private fun ToggleRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
private fun ColorSwatchPickerRow(
  title: String,
  selectedHex: Long?,
  onSelect: (Long?) -> Unit,
) {
  val tokens = LocalDesignTokens.current
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(title, style = MaterialTheme.typography.labelLarge)
      if (selectedHex != null) {
        TextButton(onClick = { onSelect(null) }) { Text("Default") }
      }
    }
    Row(
      modifier = Modifier.horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      PastelSwatches.customColorOptions.forEach { hex ->
        val sel = selectedHex == hex
        Box(
          modifier =
            Modifier.size(32.dp)
              .clip(CircleShape)
              .background(Color(hex))
              .border(
                width = if (sel) 2.5.dp else 1.dp,
                color = if (sel) MaterialTheme.colorScheme.onSurface else tokens.cardBorder,
                shape = CircleShape,
              )
              .clickable { onSelect(if (sel) null else hex) }
        )
      }
    }
  }
}
