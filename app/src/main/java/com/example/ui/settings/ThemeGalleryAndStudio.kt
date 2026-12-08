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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.CardStyleOption
import com.example.domain.model.ColorCustomization
import com.example.domain.model.CustomSavedTheme
import com.example.domain.model.DesignMode
import com.example.domain.model.FontPersonality
import com.example.domain.model.PastelPaletteTheme
import com.example.domain.model.PastelSwatches
import com.example.domain.model.ThemeMode
import com.example.domain.model.TypographyConfig
import com.example.domain.model.UserPreferences
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.fontFamiliesForPersonality
import com.example.ui.theme.resolveDesignTokens
import java.util.UUID

@Composable
fun DesignModePreviewCard(
  mode: DesignMode,
  selected: Boolean,
  currentPrefs: UserPreferences,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val previewTokens =
    remember(mode, currentPrefs.paletteTheme, currentPrefs.themeMode) {
      resolveDesignTokens(
        prefs = currentPrefs.copy(designMode = mode),
        systemIsDark = mode.forcesDark,
      )
    }

  val cardShape = RoundedCornerShape(previewTokens.cardCornerRadius.coerceAtMost(22.dp))
  val bgBrush =
    Brush.verticalGradient(
      colors = listOf(previewTokens.backgroundStart, previewTokens.backgroundEnd)
    )

  Surface(
    modifier =
      modifier
        .width(152.dp)
        .clip(cardShape)
        .clickable(onClick = onClick)
        .testTag("design_mode_${mode.name}"),
    shape = cardShape,
    color = Color.Transparent,
    border =
      BorderStroke(
        width = if (selected) 2.dp else 1.dp,
        color = if (selected) MaterialTheme.colorScheme.onSurface else previewTokens.cardBorder,
      ),
  ) {
    Column(modifier = Modifier.background(bgBrush).padding(10.dp)) {
      // Miniature UI preview inside card
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(66.dp)
            .clip(RoundedCornerShape((previewTokens.cardCornerRadius.value * 0.65f).dp))
            .background(previewTokens.cardFill)
            .border(
              0.8.dp,
              previewTokens.cardBorder,
              RoundedCornerShape((previewTokens.cardCornerRadius.value * 0.65f).dp),
            )
            .padding(8.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.size(width = 46.dp, height = 7.dp)
                  .clip(RoundedCornerShape(4.dp))
                  .background(previewTokens.primaryText.copy(alpha = 0.78f))
            )
            Box(
              modifier =
                Modifier.size(14.dp)
                  .clip(CircleShape)
                  .background(previewTokens.accent)
            )
          }
          Box(
            modifier =
              Modifier.size(width = 78.dp, height = 5.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(previewTokens.secondaryText.copy(alpha = 0.45f))
          )
          Spacer(modifier = Modifier.weight(1f))
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
              modifier =
                Modifier.weight(1f)
                  .height(10.dp)
                  .clip(RoundedCornerShape(5.dp))
                  .background(previewTokens.accent.copy(alpha = 0.85f))
            )
            Box(
              modifier =
                Modifier.width(24.dp)
                  .height(10.dp)
                  .clip(RoundedCornerShape(5.dp))
                  .background(previewTokens.secondaryAccent.copy(alpha = 0.75f))
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = mode.title,
          style = MaterialTheme.typography.labelLarge,
          color = previewTokens.primaryText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        if (selected) {
          Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = "Selected",
            modifier = Modifier.size(16.dp),
            tint = previewTokens.primaryText,
          )
        }
      }
      Text(
        text = mode.tagline,
        style = MaterialTheme.typography.labelSmall,
        color = previewTokens.secondaryText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ThemeStudioSheet(
  currentPrefs: UserPreferences,
  savedThemes: List<CustomSavedTheme>,
  onApplyTheme: (CustomSavedTheme, Boolean) -> Unit,
  onSaveStudioTheme: (CustomSavedTheme) -> Unit,
  onRenameTheme: (String, String) -> Unit,
  onDeleteTheme: (String) -> Unit,
  onResetDefaults: () -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var themeName by remember { mutableStateOf("") }
  var selectedMode by remember { mutableStateOf(currentPrefs.designMode) }
  var selectedThemeMode by remember { mutableStateOf(currentPrefs.themeMode) }
  var selectedPalette by remember { mutableStateOf(currentPrefs.paletteTheme) }
  var selectedAccentHex by remember { mutableStateOf(currentPrefs.colorCustomization.customAccentHex) }
  var selectedFont by remember { mutableStateOf(currentPrefs.typographyConfig.fontPersonality) }
  var selectedCardStyle by remember { mutableStateOf(currentPrefs.homeLayoutConfig.cardStyle) }
  var renamingTheme by remember { mutableStateOf<CustomSavedTheme?>(null) }

  val draftTheme =
    CustomSavedTheme(
      id = UUID.randomUUID().toString(),
      name = themeName.trim().ifBlank { "${selectedMode.title} Mix" },
      designMode = selectedMode,
      themeMode = selectedThemeMode,
      paletteTheme = selectedPalette,
      colorCustomization =
        currentPrefs.colorCustomization.copy(
          customAccentHex = selectedAccentHex,
          useGradientBackground = selectedMode == DesignMode.AURORA || selectedMode == DesignMode.LIQUID_GLASS,
        ),
      typographyConfig = currentPrefs.typographyConfig.copy(fontPersonality = selectedFont),
      cardStyle = selectedCardStyle,
    )

  val previewTokens =
    remember(draftTheme) {
      resolveDesignTokens(
        prefs =
          currentPrefs.copy(
            designMode = draftTheme.designMode,
            themeMode = draftTheme.themeMode,
            paletteTheme = draftTheme.paletteTheme,
            colorCustomization = draftTheme.colorCustomization,
            typographyConfig = draftTheme.typographyConfig,
            homeLayoutConfig = currentPrefs.homeLayoutConfig.copy(cardStyle = draftTheme.cardStyle),
          ),
        systemIsDark = draftTheme.designMode.forcesDark,
      )
    }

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
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Theme Studio", style = MaterialTheme.typography.headlineSmall)
        }
        TextButton(onClick = onResetDefaults) { Text("Reset All") }
      }

      // Live Miniature Studio Preview
      val (headFont, bodyFont) = fontFamiliesForPersonality(selectedFont)
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(previewTokens.cardCornerRadius))
            .background(
              Brush.linearGradient(
                listOf(previewTokens.backgroundStart, previewTokens.backgroundEnd)
              )
            )
            .border(1.dp, previewTokens.cardBorder, RoundedCornerShape(previewTokens.cardCornerRadius))
            .padding(14.dp)
      ) {
        Surface(
          shape = RoundedCornerShape(previewTokens.cardCornerRadius),
          color = previewTokens.cardFill,
          border = BorderStroke(1.dp, previewTokens.cardBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(
              text = draftTheme.name,
              fontFamily = headFont,
              fontWeight = FontWeight.SemiBold,
              fontSize = 18.sp,
              color = previewTokens.primaryText,
            )
            Text(
              text = "${selectedMode.title} • ${selectedFont.title}",
              fontFamily = bodyFont,
              fontSize = 12.sp,
              color = previewTokens.secondaryText,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Surface(
                shape = RoundedCornerShape(previewTokens.buttonCornerRadius),
                color = previewTokens.buttonPrimaryBg,
              ) {
                Text(
                  text = "Sample Button",
                  fontFamily = bodyFont,
                  fontSize = 12.sp,
                  color = previewTokens.buttonPrimaryFg,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
              }
              Surface(
                shape = RoundedCornerShape(previewTokens.pillCornerRadius),
                color = previewTokens.secondaryAccent.copy(alpha = 0.45f),
              ) {
                Text(
                  text = "Pastel Pill",
                  fontFamily = bodyFont,
                  fontSize = 12.sp,
                  color = previewTokens.primaryText,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }
          }
        }
      }

      // Mix Controls
      Text("Design mode", style = MaterialTheme.typography.labelLarge)
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        DesignMode.entries.forEach { mode ->
          FilterChip(
            selected = selectedMode == mode,
            onClick = { selectedMode = mode },
            label = { Text(mode.title) },
          )
        }
      }

      Text("Palette & Accent", style = MaterialTheme.typography.labelLarge)
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        PastelPaletteTheme.entries.forEach { pal ->
          FilterChip(
            selected = selectedPalette == pal && selectedAccentHex == null,
            onClick = {
              selectedPalette = pal
              selectedAccentHex = null
            },
            label = { Text(pal.title) },
          )
        }
      }

      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        PastelSwatches.customColorOptions.take(9).forEach { hex ->
          val sel = selectedAccentHex == hex
          Box(
            modifier =
              Modifier.size(32.dp)
                .clip(CircleShape)
                .background(Color(hex))
                .border(
                  width = if (sel) 2.dp else 1.dp,
                  color = if (sel) MaterialTheme.colorScheme.onSurface else tokens.cardBorder,
                  shape = CircleShape,
                )
                .clickable { selectedAccentHex = if (sel) null else hex }
          )
        }
      }

      Text("Typography & Card style", style = MaterialTheme.typography.labelLarge)
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        FontPersonality.entries.forEach { f ->
          FilterChip(
            selected = selectedFont == f,
            onClick = { selectedFont = f },
            label = { Text(f.title) },
          )
        }
      }
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        CardStyleOption.entries.forEach { cs ->
          FilterChip(
            selected = selectedCardStyle == cs,
            onClick = { selectedCardStyle = cs },
            label = { Text(cs.label) },
          )
        }
      }

      OutlinedTextField(
        value = themeName,
        onValueChange = { themeName = it },
        label = { Text("Custom theme name") },
        placeholder = { Text("e.g., Liquid Lavender Morning") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("studio_theme_name_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = { onApplyTheme(draftTheme, true) },
          modifier = Modifier.weight(1f).height(48.dp).testTag("studio_preview_button"),
          shape = RoundedCornerShape(tokens.buttonCornerRadius),
        ) {
          Text("Preview Live")
        }
        Button(
          onClick = {
            onSaveStudioTheme(draftTheme)
            onApplyTheme(draftTheme, false)
            themeName = ""
          },
          modifier = Modifier.weight(1f).height(48.dp).testTag("studio_save_apply_button"),
          shape = RoundedCornerShape(tokens.buttonCornerRadius),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = tokens.buttonPrimaryBg,
              contentColor = tokens.buttonPrimaryFg,
            ),
        ) {
          Text("Save & Apply")
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
      Text("Saved Theme Studio Collection", style = MaterialTheme.typography.titleMedium)
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        savedThemes.forEach { saved ->
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(tokens.buttonCornerRadius),
            color = tokens.cardFill,
            border = BorderStroke(1.dp, tokens.cardBorder),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier.size(16.dp)
                    .clip(CircleShape)
                    .background(
                      Color(saved.colorCustomization.customAccentHex ?: saved.paletteTheme.primaryHex)
                    )
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(saved.name, style = MaterialTheme.typography.titleSmall)
                Text(
                  "${saved.designMode.title} • ${saved.typographyConfig.fontPersonality.title}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(onClick = { renamingTheme = saved }) {
                Icon(Icons.Outlined.Edit, contentDescription = "Rename theme")
              }
              IconButton(onClick = { onDeleteTheme(saved.id) }) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete theme")
              }
              TextButton(onClick = { onApplyTheme(saved, false) }) { Text("Apply") }
            }
          }
        }
      }
    }
  }

  renamingTheme?.let { target ->
    var renamed by remember(target.id) { mutableStateOf(target.name) }
    AlertDialog(
      onDismissRequest = { renamingTheme = null },
      title = { Text("Rename Theme") },
      text = {
        OutlinedTextField(
          value = renamed,
          onValueChange = { renamed = it },
          singleLine = true,
          label = { Text("Theme name") },
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onRenameTheme(target.id, renamed)
            renamingTheme = null
          },
          enabled = renamed.isNotBlank(),
        ) {
          Text("Save")
        }
      },
      dismissButton = { TextButton(onClick = { renamingTheme = null }) { Text("Cancel") } },
    )
  }
}
