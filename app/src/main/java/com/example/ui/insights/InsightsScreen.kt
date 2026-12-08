package com.example.ui.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.analytics.CategoryBreakdownItem
import com.example.domain.analytics.DayBarPoint
import com.example.domain.model.PastelSwatches
import com.example.ui.components.Formatters
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPillBadge
import com.example.ui.theme.LocalLittleDaysAccents
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
  viewModel: InsightsViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val tokens = com.example.ui.theme.LocalDesignTokens.current
  val accents = LocalLittleDaysAccents.current

  var showRangePicker by remember { mutableStateOf(false) }
  var showDrilldownSheet by remember { mutableStateOf(false) }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
      verticalArrangement = Arrangement.spacedBy(tokens.sectionSpacing),
    ) {
      item {
        Text("Insights", style = MaterialTheme.typography.displayMedium)
        Text(
          text = "Understand your rhythm—work, rest, movement, and joy.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // Period Filter (Daily / Weekly / Monthly / Range)
      item {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          InsightsPeriod.entries.forEachIndexed { index, period ->
            SegmentedButton(
              selected = state.period == period,
              onClick = { viewModel.selectPeriod(period) },
              shape = SegmentedButtonDefaults.itemShape(index, InsightsPeriod.entries.size),
              modifier = Modifier.testTag("insights_tab_${period.name}"),
            ) {
              Text(period.label)
            }
          }
        }
      }

      // Category include / exclude chips
      if (state.availableCategories.isNotEmpty()) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FilterChip(
              selected = state.excludedCategories.isEmpty(),
              onClick = { viewModel.clearCategoryFilters() },
              label = { Text("All Categories") },
            )
            state.availableCategories.forEach { cat ->
              val included = cat !in state.excludedCategories
              FilterChip(
                selected = included,
                onClick = { viewModel.toggleCategoryFilter(cat) },
                label = { Text(cat) },
              )
            }
          }
        }
      }

      // Period Navigator
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = { viewModel.stepBackward() }, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous period")
          }
          val periodLabel =
            when (state.period) {
              InsightsPeriod.DAILY -> Formatters.formatFullDate(state.dailySummary.date)
              InsightsPeriod.WEEKLY ->
                "${state.weeklySummary.startDate.format(DateTimeFormatter.ofPattern("MMM d"))} – ${state.weeklySummary.endDate.format(DateTimeFormatter.ofPattern("MMM d"))}"
              InsightsPeriod.MONTHLY ->
                LocalDate.of(state.monthlySummary.year, state.monthlySummary.month, 1)
                  .format(DateTimeFormatter.ofPattern("MMMM yyyy"))
              InsightsPeriod.CUSTOM ->
                "${Formatters.formatShortDate(state.customStartDate)} – ${Formatters.formatShortDate(state.customEndDate)}"
            }
          TextButton(
            onClick = { if (state.period == InsightsPeriod.CUSTOM) showRangePicker = true },
          ) {
            Text(periodLabel, style = MaterialTheme.typography.titleLarge)
          }
          IconButton(onClick = { viewModel.stepForward() }, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next period")
          }
        }
      }

      when (state.period) {
        InsightsPeriod.DAILY -> {
          val d = state.dailySummary
          item {
            PastelCard(tintColor = accents.warmCream) {
              Text("Total tracked time", style = MaterialTheme.typography.labelLarge)
              Text(
                text = Formatters.formatHumanDuration(d.totalSeconds),
                style = MaterialTheme.typography.displayMedium,
              )
              Spacer(modifier = Modifier.height(12.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                InsightStatTile(
                  "Productive",
                  Formatters.formatHumanDuration(d.productiveSeconds),
                  accents.powderBlue,
                  Modifier.weight(1f),
                )
                InsightStatTile(
                  "Leisure & Rest",
                  Formatters.formatHumanDuration(d.leisureSeconds),
                  accents.blush,
                  Modifier.weight(1f),
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                InsightStatTile(
                  "Exercise",
                  Formatters.formatHumanDuration(d.exerciseSeconds),
                  accents.peach,
                  Modifier.weight(1f),
                )
                InsightStatTile(
                  "Completed",
                  "${d.completedTasksCount} / ${d.totalTasksCount}",
                  accents.butter,
                  Modifier.weight(1f),
                )
              }
            }
          }

          item {
            CategoryDistributionCard(
              title = "Category Distribution",
              items = d.categoryBreakdown,
              emptyMessage = "No tracked sessions recorded for this day yet.",
            )
          }
        }

        InsightsPeriod.WEEKLY -> {
          val w = state.weeklySummary
          item {
            PastelCard(tintColor = accents.warmCream) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text("Total weekly tracked", style = MaterialTheme.typography.labelLarge)
                  Text(
                    text = Formatters.formatHumanDuration(w.totalSeconds),
                    style = MaterialTheme.typography.displayMedium,
                  )
                }
                PastelPillBadge(
                  text = "Avg ${Formatters.formatHumanDuration(w.averageDailySeconds)}/day",
                  color = accents.lavender,
                )
              }
              Spacer(modifier = Modifier.height(12.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                InsightStatTile(
                  "Productive",
                  Formatters.formatHumanDuration(w.productiveSeconds),
                  accents.powderBlue,
                  Modifier.weight(1f),
                )
                InsightStatTile(
                  "Leisure & Rest",
                  Formatters.formatHumanDuration(w.leisureSeconds),
                  accents.blush,
                  Modifier.weight(1f),
                )
              }
            }
          }

          item {
            PastelCard {
              Text("Daily Comparison", style = MaterialTheme.typography.titleMedium)
              Spacer(modifier = Modifier.height(12.dp))
              PastelBarChart(
                points = w.dailyPoints,
                barColor = accents.lavender,
                secondaryBarColor = accents.blush,
              )
            }
          }

          item {
            PastelCard(tintColor = accents.butter) {
              Text("Planned vs. Actual", style = MaterialTheme.typography.titleMedium)
              Spacer(modifier = Modifier.height(6.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "Planned: ${Formatters.formatHumanDuration(w.plannedTotalSeconds)}",
                  style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                  text = "Tracked: ${Formatters.formatHumanDuration(w.totalSeconds)}",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              val ratio =
                if (w.plannedTotalSeconds > 0L)
                  (w.totalSeconds.toFloat() / w.plannedTotalSeconds.toFloat()).coerceIn(0f, 1f)
                else 0f
              val animRatio by
                androidx.compose.animation.core.animateFloatAsState(
                  targetValue = ratio,
                  animationSpec = androidx.compose.animation.core.tween((420 * tokens.effectiveAnimationScale).toInt()),
                  label = "insights_ratio",
                )
              LinearProgressIndicator(
                progress = { animRatio },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)),
                color = tokens.accent,
                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
              )
            }
          }

          item {
            CategoryDistributionCard(
              title = "Most Tracked Categories",
              items = w.topCategories,
              emptyMessage = "Track an activity during this week to see your category mix.",
            )
          }
        }

        InsightsPeriod.MONTHLY -> {
          val m = state.monthlySummary
          item {
            PastelCard(tintColor = accents.warmCream) {
              Text("Monthly tracked total", style = MaterialTheme.typography.labelLarge)
              Text(
                text = Formatters.formatHumanDuration(m.totalSeconds),
                style = MaterialTheme.typography.displayMedium,
              )
              Spacer(modifier = Modifier.height(8.dp))
              val diffSeconds = m.totalSeconds - m.previousMonthSeconds
              val comparisonText =
                when {
                  m.previousMonthSeconds == 0L -> "Not enough prior data"
                  diffSeconds >= 0L ->
                    "+${Formatters.formatHumanDuration(diffSeconds)} compared to last month"
                  else ->
                    "${Formatters.formatHumanDuration(-diffSeconds)} gentler than last month"
                }
              Text(
                text = comparisonText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(12.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                InsightStatTile(
                  "Active Days",
                  "${m.activeDaysCount} of ${m.daysInMonth}",
                  accents.butter,
                  Modifier.weight(1f),
                )
                InsightStatTile(
                  "Productive",
                  Formatters.formatHumanDuration(m.productiveSeconds),
                  accents.powderBlue,
                  Modifier.weight(1f),
                )
                InsightStatTile(
                  "Leisure",
                  Formatters.formatHumanDuration(m.leisureSeconds),
                  accents.blush,
                  Modifier.weight(1f),
                )
              }
            }
          }

          item {
            PastelCard {
              Text("Weekly Trends This Month", style = MaterialTheme.typography.titleMedium)
              Spacer(modifier = Modifier.height(12.dp))
              PastelBarChart(
                points = m.weeklyTrendPoints,
                barColor = accents.peach,
                secondaryBarColor = accents.lavender,
              )
            }
          }

          item {
            CategoryDistributionCard(
              title = "Time per Category",
              items = m.categoryBreakdown,
              emptyMessage = "No tracked sessions in this month yet.",
            )
          }
        }

        InsightsPeriod.CUSTOM -> {
          val r = state.rangeAnalytics
          if (r != null) {
            item {
              PastelCard(tintColor = accents.warmCream) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text("Custom Range Total", style = MaterialTheme.typography.labelLarge)
                    Text(
                      text = Formatters.formatHumanDuration(r.totalFocusSeconds),
                      style = MaterialTheme.typography.displayMedium,
                    )
                  }
                  OutlinedButton(
                    onClick = { showRangePicker = true },
                    shape = RoundedCornerShape(14.dp),
                  ) { Text("Pick Dates") }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text =
                    if (!r.hasSufficientPriorData) "Not enough prior data"
                    else if (r.deltaVsPreviousSeconds >= 0) "+${Formatters.formatHumanDuration(r.deltaVsPreviousSeconds)} vs prior period"
                    else "${Formatters.formatHumanDuration(-r.deltaVsPreviousSeconds)} less than prior period",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            if (r.dailyPoints.isNotEmpty()) {
              item {
                PastelCard {
                  Text("Period Breakdown", style = MaterialTheme.typography.titleMedium)
                  Spacer(modifier = Modifier.height(10.dp))
                  PastelBarChart(
                    points = r.dailyPoints,
                    barColor = accents.lavender,
                    secondaryBarColor = accents.blush,
                  )
                }
              }
            }

            item {
              CategoryDistributionCard(
                title = "Categories in Range",
                items = r.categoryBreakdown,
                emptyMessage = "No completed focus or timeline blocks in this range.",
              )
            }
          }
        }
      }

      // Cross-module Break Time, Untracked Window, Habits & Drill-down Card
      state.rangeAnalytics?.let { ra ->
        item {
          PastelCard(tintColor = accents.powderBlue) {
            Text("Balance & Rhythm Summary", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              InsightStatTile(
                "Breaks Rested",
                Formatters.formatHumanDuration(ra.totalBreakSeconds),
                accents.butter,
                Modifier.weight(1f),
              )
              InsightStatTile(
                "Habit Check-ins",
                "${ra.habitSummary.completedCheckIns} done",
                accents.lavender,
                Modifier.weight(1f),
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Open/unlogged time: ${Formatters.formatHumanDuration(ra.untrackedWindowSeconds)} • ${if (ra.hasSufficientPriorData) "Prior period: ${Formatters.formatHumanDuration(ra.previousPeriodFocusSeconds)}" else "Not enough prior data for comparison"}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (ra.records.isNotEmpty()) {
              Spacer(modifier = Modifier.height(8.dp))
              OutlinedButton(
                onClick = { showDrilldownSheet = true },
                modifier = Modifier.fillMaxWidth().testTag("insights_drilldown_button"),
                shape = RoundedCornerShape(tokens.buttonCornerRadius),
              ) {
                Text("Inspect ${ra.records.size} Contributing Record(s)")
              }
            }
          }
        }
      }

      if (state.recentJournals.isNotEmpty()) {
        item {
          PastelCard(tintColor = accents.blush) {
            Text("Recent Journal Reflections", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            state.recentJournals.forEach { j ->
              val d = LocalDate.ofEpochDay(j.dateEpochDay)
              Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Text(
                  text =
                    "${Formatters.formatShortDate(d)} ${j.mood?.let { "• ${it.emoji} ${it.label}" } ?: ""}",
                  style = MaterialTheme.typography.labelLarge,
                )
                if (j.accomplishedText.isNotBlank()) {
                  Text(
                    text = j.accomplishedText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showRangePicker) {
    val pickerState = rememberDateRangePickerState()
    DatePickerDialog(
      onDismissRequest = { showRangePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            val s = pickerState.selectedStartDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
            val e = pickerState.selectedEndDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
            if (s != null && e != null) viewModel.setCustomRange(s, e)
            showRangePicker = false
          }
        ) { Text("Apply") }
      },
      dismissButton = { TextButton(onClick = { showRangePicker = false }) { Text("Cancel") } },
    ) {
      DateRangePicker(state = pickerState)
    }
  }

  if (showDrilldownSheet && state.rangeAnalytics != null) {
    val records = state.rangeAnalytics!!.records
    ModalBottomSheet(
      onDismissRequest = { showDrilldownSheet = false },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
      LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        item { Text("Tracked Records (${records.size})", style = MaterialTheme.typography.headlineSmall) }
        items(records, key = { it.id }) { rec ->
          PastelCard(tintColor = PastelSwatches.parseColor(rec.colorHex)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(rec.title, style = MaterialTheme.typography.titleSmall)
                Text(
                  "${rec.categoryName} • ${rec.sourceLabel} • ${Formatters.formatShortDate(LocalDate.ofEpochDay(rec.dateEpochDay))}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(Formatters.formatHumanDuration(rec.durationSeconds), style = MaterialTheme.typography.titleSmall)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun InsightStatTile(
  label: String,
  value: String,
  color: Color,
  modifier: Modifier = Modifier,
) {
  PastelCard(tintColor = color, modifier = modifier) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(text = value, style = MaterialTheme.typography.titleLarge)
  }
}

@Composable
private fun CategoryDistributionCard(
  title: String,
  items: List<CategoryBreakdownItem>,
  emptyMessage: String,
) {
  PastelCard {
    Text(title, style = MaterialTheme.typography.titleMedium)
    Spacer(modifier = Modifier.height(12.dp))
    if (items.isEmpty()) {
      Text(
        text = emptyMessage,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Canvas(modifier = Modifier.size(112.dp)) {
          val strokeWidth = 18.dp.toPx()
          val diameter = size.minDimension - strokeWidth
          val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
          val arcSize = Size(diameter, diameter)
          var startAngle = -90f
          items.forEach { item ->
            val sweep = (item.percentage * 360f).coerceAtLeast(4f)
            drawArc(
              color = PastelSwatches.parseColor(item.colorHex),
              startAngle = startAngle,
              sweepAngle = sweep - 3f,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            startAngle += sweep
          }
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items.forEach { item ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier.size(10.dp)
                    .clip(CircleShape)
                    .background(PastelSwatches.parseColor(item.colorHex))
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = item.categoryName,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = Formatters.formatHumanDuration(item.totalSeconds),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PastelBarChart(
  points: List<DayBarPoint>,
  barColor: Color,
  secondaryBarColor: Color,
) {
  val maxSec = (points.maxOfOrNull { it.totalSeconds } ?: 0L).coerceAtLeast(60L)
  val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)

  Column {
    Canvas(modifier = Modifier.fillMaxWidth().height(136.dp)) {
      val count = points.size.coerceAtLeast(1)
      val slotWidth = size.width / count
      val barWidth = (slotWidth * 0.52f).coerceAtMost(36.dp.toPx())
      points.forEachIndexed { idx, p ->
        val left = idx * slotWidth + (slotWidth - barWidth) / 2f
        drawRoundRect(
          color = trackColor,
          topLeft = Offset(left, 0f),
          size = Size(barWidth, size.height),
          cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
        )
        val fraction = (p.totalSeconds.toFloat() / maxSec.toFloat()).coerceIn(0f, 1f)
        val barH = size.height * fraction
        if (barH > 0f) {
          drawRoundRect(
            color = if (p.productiveSeconds >= p.leisureSeconds) barColor else secondaryBarColor,
            topLeft = Offset(left, size.height - barH),
            size = Size(barWidth, barH),
            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth()) {
      points.forEach { p ->
        Column(
          modifier = Modifier.weight(1f),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(p.label, style = MaterialTheme.typography.labelSmall)
          if (p.totalSeconds > 0L) {
            Text(
              text = Formatters.formatHumanDuration(p.totalSeconds),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
