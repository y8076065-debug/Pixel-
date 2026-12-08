package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ClockConfig
import com.example.domain.model.ClockStyle
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.PlayfairDisplayFontFamily
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

@Composable
fun rememberLiveLocalTime(showSeconds: Boolean): LocalTime {
  var now by remember { mutableStateOf(LocalTime.now()) }
  LaunchedEffect(showSeconds) {
    while (true) {
      now = LocalTime.now()
      delay(if (showSeconds) 1000L else 10_000L)
    }
  }
  return now
}

fun formatClockTime(
  time: LocalTime,
  use24Hour: Boolean,
  showSeconds: Boolean,
): String {
  val pattern =
    when {
      use24Hour && showSeconds -> "HH:mm:ss"
      use24Hour -> "HH:mm"
      showSeconds -> "h:mm:ss a"
      else -> "h:mm a"
    }
  return time.format(DateTimeFormatter.ofPattern(pattern))
}

@Composable
fun HomeClockWidget(
  clockConfig: ClockConfig,
  use24HourFormat: Boolean,
  today: LocalDate,
  compactInline: Boolean = false,
  modifier: Modifier = Modifier,
) {
  if (!clockConfig.showHomeClock) return
  val now = rememberLiveLocalTime(clockConfig.showSeconds)
  val tokens = LocalDesignTokens.current
  val timeText = formatClockTime(now, use24HourFormat, clockConfig.showSeconds)
  val dateText = Formatters.formatDateWithStyle(today, clockConfig.dateFormatStyle)

  if (compactInline || clockConfig.clockStyle == ClockStyle.COMPACT) {
    CompactClockPill(
      timeText = timeText,
      dateText = if (clockConfig.showDate) dateText else null,
      modifier = modifier.testTag("home_clock_widget"),
    )
    return
  }

  when (clockConfig.clockStyle) {
    ClockStyle.MINIMAL_DIGITAL -> {
      PastelCard(modifier = modifier.fillMaxWidth().testTag("home_clock_widget")) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = timeText,
              fontFamily = InterFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 32.sp,
              letterSpacing = (-0.8).sp,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (clockConfig.showDate) {
              Text(
                text = dateText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          PastelPillBadge(
            text = if (use24HourFormat) "24H" else "12H",
            color = tokens.accent,
          )
        }
      }
    }

    ClockStyle.LARGE_EDITORIAL -> {
      PastelCard(
        tintColor = tokens.accent,
        modifier = modifier.fillMaxWidth().testTag("home_clock_widget"),
      ) {
        Text(
          text = timeText,
          fontFamily = FrauncesFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 44.sp,
          letterSpacing = (-1.0).sp,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (clockConfig.showDate) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = dateText,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    ClockStyle.ELEGANT_SERIF -> {
      PastelCard(
        tintColor = tokens.secondaryAccent,
        modifier = modifier.fillMaxWidth().testTag("home_clock_widget"),
      ) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = timeText,
            fontFamily = PlayfairDisplayFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 38.sp,
            color = MaterialTheme.colorScheme.onSurface,
          )
          if (clockConfig.showDate) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = dateText,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    ClockStyle.FLIP_INSPIRED -> {
      FlipInspiredClockCard(
        time = now,
        use24Hour = use24HourFormat,
        showSeconds = clockConfig.showSeconds,
        dateText = if (clockConfig.showDate) dateText else null,
        modifier = modifier.fillMaxWidth().testTag("home_clock_widget"),
      )
    }

    ClockStyle.ANALOG_WIDGET -> {
      AnalogClockCard(
        time = now,
        timeText = timeText,
        dateText = if (clockConfig.showDate) dateText else null,
        showSeconds = clockConfig.showSeconds,
        modifier = modifier.fillMaxWidth().testTag("home_clock_widget"),
      )
    }

    ClockStyle.DATE_TIME_COMBO -> {
      PastelCard(modifier = modifier.fillMaxWidth().testTag("home_clock_widget")) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (clockConfig.showDate) {
            Text(
              text = dateText,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f),
            )
          }
          Surface(
            shape = RoundedCornerShape(tokens.pillCornerRadius),
            color = tokens.buttonTonalBg,
            border = BorderStroke(1.dp, tokens.cardBorder),
          ) {
            Text(
              text = timeText,
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.SemiBold,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
          }
        }
      }
    }

    ClockStyle.COMPACT -> Unit
  }
}

@Composable
private fun CompactClockPill(
  timeText: String,
  dateText: String?,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDesignTokens.current
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(tokens.pillCornerRadius),
    color = tokens.cardFill,
    border = BorderStroke(1.dp, tokens.cardBorder),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = timeText,
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.SemiBold,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (dateText != null) {
        Text(
          text = "• $dateText",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun FlipInspiredClockCard(
  time: LocalTime,
  use24Hour: Boolean,
  showSeconds: Boolean,
  dateText: String?,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDesignTokens.current
  val hourNum =
    if (use24Hour) time.hour
    else {
      val mod = time.hour % 12
      if (mod == 0) 12 else mod
    }
  val hourStr = hourNum.toString().padStart(2, '0')
  val minStr = time.minute.toString().padStart(2, '0')
  val secStr = time.second.toString().padStart(2, '0')
  val amPm = if (!use24Hour) (if (time.hour < 12) "AM" else "PM") else null

  PastelCard(modifier = modifier) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FlipTile(text = hourStr, subLabel = amPm)
      Text(
        text = ":",
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        modifier = Modifier.padding(horizontal = 6.dp),
      )
      FlipTile(text = minStr)
      if (showSeconds) {
        Text(
          text = ":",
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 24.sp,
          modifier = Modifier.padding(horizontal = 4.dp),
        )
        FlipTile(text = secStr, tileSize = 52.dp)
      }
    }
    if (dateText != null) {
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = dateText,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.align(Alignment.CenterHorizontally),
      )
    }
  }
}

@Composable
private fun FlipTile(
  text: String,
  subLabel: String? = null,
  tileSize: Dp = 64.dp,
) {
  val tokens = LocalDesignTokens.current
  val tileBg = lerp(tokens.cardFill.copy(alpha = 1f), tokens.accent, if (tokens.isDark) 0.18f else 0.16f)
  Surface(
    modifier = Modifier.size(width = tileSize + 8.dp, height = tileSize),
    shape = RoundedCornerShape(14.dp),
    color = tileBg,
    border = BorderStroke(1.dp, tokens.cardBorder),
  ) {
    Box(contentAlignment = Alignment.Center) {
      // Subtle center flip crease
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
      )
      Text(
        text = text,
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = if (tileSize < 60.dp) 22.sp else 28.sp,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (subLabel != null) {
        Text(
          text = subLabel,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.align(Alignment.TopStart).padding(start = 5.dp, top = 3.dp),
        )
      }
    }
  }
}

@Composable
private fun AnalogClockCard(
  time: LocalTime,
  timeText: String,
  dateText: String?,
  showSeconds: Boolean,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDesignTokens.current
  val hourColor = MaterialTheme.colorScheme.onSurface
  val minuteColor = tokens.accent
  val secondColor = tokens.secondaryAccent
  val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)

  PastelCard(modifier = modifier) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Canvas(modifier = Modifier.size(68.dp)) {
        val radius = size.minDimension / 2f - 4.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(
          color = tokens.cardBorder,
          radius = radius,
          center = center,
          style = Stroke(width = 2.dp.toPx()),
        )

        for (i in 0 until 12) {
          val angle = (i * 30.0 - 90.0) * PI / 180.0
          val inner = radius - if (i % 3 == 0) 7.dp.toPx() else 4.dp.toPx()
          drawLine(
            color = tickColor,
            start =
              Offset(
                center.x + (inner * cos(angle)).toFloat(),
                center.y + (inner * sin(angle)).toFloat(),
              ),
            end =
              Offset(
                center.x + (radius * cos(angle)).toFloat(),
                center.y + (radius * sin(angle)).toFloat(),
              ),
            strokeWidth = if (i % 3 == 0) 2.dp.toPx() else 1.2.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }

        val hourAngle = (((time.hour % 12) + time.minute / 60f) * 30f - 90f) * PI / 180.0
        val minAngle = ((time.minute + time.second / 60f) * 6f - 90f) * PI / 180.0
        drawLine(
          color = hourColor,
          start = center,
          end =
            Offset(
              center.x + (radius * 0.50f * cos(hourAngle)).toFloat(),
              center.y + (radius * 0.50f * sin(hourAngle)).toFloat(),
            ),
          strokeWidth = 3.dp.toPx(),
          cap = StrokeCap.Round,
        )
        drawLine(
          color = minuteColor,
          start = center,
          end =
            Offset(
              center.x + (radius * 0.72f * cos(minAngle)).toFloat(),
              center.y + (radius * 0.72f * sin(minAngle)).toFloat(),
            ),
          strokeWidth = 2.dp.toPx(),
          cap = StrokeCap.Round,
        )
        if (showSeconds) {
          val secAngle = (time.second * 6f - 90f) * PI / 180.0
          drawLine(
            color = secondColor,
            start = center,
            end =
              Offset(
                center.x + (radius * 0.80f * cos(secAngle)).toFloat(),
                center.y + (radius * 0.80f * sin(secAngle)).toFloat(),
              ),
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
        drawCircle(color = hourColor, radius = 3.dp.toPx(), center = center)
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = timeText,
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (dateText != null) {
          Text(
            text = dateText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

/**
 * Vector-drawn heart icon using smooth Bezier curves on Canvas (never an emoji).
 */
@Composable
fun VectorHeartIcon(
  color: Color,
  modifier: Modifier = Modifier,
  size: Dp = 14.dp,
) {
  Canvas(
    modifier =
      modifier
        .size(size)
        .semantics { contentDescription = "Handcrafted heart" }
  ) {
    val w = this.size.width
    val h = this.size.height
    val path =
      Path().apply {
        moveTo(w * 0.5f, h * 0.88f)
        cubicTo(
          w * 0.12f, h * 0.62f,
          w * 0.02f, h * 0.34f,
          w * 0.22f, h * 0.18f,
        )
        cubicTo(
          w * 0.36f, h * 0.07f,
          w * 0.48f, h * 0.18f,
          w * 0.50f, h * 0.28f,
        )
        cubicTo(
          w * 0.52f, h * 0.18f,
          w * 0.64f, h * 0.07f,
          w * 0.78f, h * 0.18f,
        )
        cubicTo(
          w * 0.98f, h * 0.34f,
          w * 0.88f, h * 0.62f,
          w * 0.5f, h * 0.88f,
        )
        close()
      }
    drawPath(path = path, color = color)
  }
}
