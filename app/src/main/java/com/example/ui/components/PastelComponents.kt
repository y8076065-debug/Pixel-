package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.CardStyleOption
import com.example.domain.model.DateFormatStyle
import com.example.domain.model.DesignMode
import com.example.domain.model.PastelSwatches
import com.example.domain.model.SessionStatus
import com.example.domain.model.TimerMode
import com.example.timer.ActiveTimerUiState
import com.example.timer.formatDuration
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDesignTokens
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun PastelCard(
  modifier: Modifier = Modifier,
  tintColor: Color? = null,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val isGlass = tokens.effectiveCardStyle == CardStyleOption.GLASS_PANEL
  val isOutlined = tokens.effectiveCardStyle == CardStyleOption.OUTLINED
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressScale by
    animateFloatAsState(
      targetValue = if (onClick != null && isPressed && tokens.enableMicroInteractions) 0.985f else 1f,
      animationSpec = tween(durationMillis = (110 * tokens.effectiveAnimationScale).toInt()),
      label = "card_press_scale",
    )

  val solidBase = tokens.cardFill.copy(alpha = 1f)
  val bg =
    when {
      isGlass -> {
        val mixed =
          if (tintColor != null) {
            lerp(solidBase, tintColor, if (tokens.isDark) 0.20f else 0.16f)
          } else {
            solidBase
          }
        mixed.copy(alpha = if (tokens.isDark) 0.62f else 0.70f)
      }
      isOutlined -> {
        if (tintColor != null) lerp(solidBase, tintColor, if (tokens.isDark) 0.12f else 0.10f)
        else solidBase
      }
      else -> {
        if (tintColor != null) {
          lerp(solidBase, tintColor, if (tokens.isDark) 0.22f else 0.26f)
        } else {
          solidBase
        }
      }
    }

  val borderBrush =
    if (isGlass) {
      Brush.linearGradient(
        colors =
          listOf(
            tokens.glassHighlightTopLeft,
            if (tintColor != null) tintColor.copy(alpha = 0.32f) else tokens.cardBorder,
            tokens.glassHighlightBottomRight,
          )
      )
    } else {
      val borderColor =
        if (tintColor != null && tokens.designMode != DesignMode.NEO_MINIMAL) {
          lerp(tokens.cardBorder, tintColor, 0.35f)
        } else {
          tokens.cardBorder
        }
      Brush.linearGradient(listOf(borderColor, borderColor))
    }

  val shape = RoundedCornerShape(tokens.cardCornerRadius)
  val clickableMod =
    if (onClick != null) {
      Modifier.clip(shape)
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = onClick,
        )
    } else {
      Modifier
    }

  Surface(
    modifier =
      modifier
        .graphicsLayer {
          scaleX = pressScale
          scaleY = pressScale
        }
        .then(clickableMod),
    shape = shape,
    color = bg,
    border = BorderStroke(tokens.cardBorderWidth, borderBrush),
    tonalElevation = if (isOutlined || isGlass) 0.dp else 1.dp,
    shadowElevation = tokens.cardShadowElevation,
  ) {
    Box {
      if (isGlass) {
        // Subtle specular sheen along top edge for Liquid Glass refraction feel
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(2.dp)
              .background(
                Brush.horizontalGradient(
                  listOf(Color.Transparent, tokens.glassHighlightTopLeft, Color.Transparent)
                )
              )
        )
      } else if (tokens.designMode == DesignMode.PAPER_JOURNAL && tintColor != null) {
        // Subtle left stationery bookmark strip for Paper & Journal
        Box(
          modifier =
            Modifier.align(Alignment.CenterStart)
              .width(4.dp)
              .height(28.dp)
              .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
              .background(tintColor.copy(alpha = 0.78f))
        )
      }
      Column(modifier = Modifier.padding(tokens.cardPadding), content = content)
    }
  }
}

@Composable
fun PastelPillBadge(
  text: String,
  color: Color,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDesignTokens.current
  val isGlass = tokens.effectiveCardStyle == CardStyleOption.GLASS_PANEL
  val pillBg =
    if (isGlass) {
      lerp(tokens.cardFill.copy(alpha = 1f), color, if (tokens.isDark) 0.34f else 0.40f)
        .copy(alpha = if (tokens.isDark) 0.72f else 0.78f)
    } else {
      lerp(tokens.cardFill.copy(alpha = 1f), color, if (tokens.isDark) 0.32f else 0.44f)
    }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(tokens.pillCornerRadius),
    color = pillBg,
    border =
      if (isGlass) BorderStroke(0.75.dp, tokens.glassHighlightTopLeft.copy(alpha = 0.55f))
      else if (tokens.designMode == DesignMode.NEO_MINIMAL) BorderStroke(1.dp, tokens.cardBorder)
      else null,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun ActiveSessionMiniBar(
  state: ActiveTimerUiState?,
  onOpenTimer: () -> Unit,
  onTogglePauseResume: () -> Unit,
  onFinish: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDesignTokens.current
  AnimatedVisibility(
    visible = state != null,
    enter = fadeIn(tween((220 * tokens.effectiveAnimationScale).toInt())),
    exit = fadeOut(tween((180 * tokens.effectiveAnimationScale).toInt())),
    modifier = modifier,
  ) {
    if (state != null) {
      val accent = PastelSwatches.parseColor(state.colorHex, tokens.accent)
      val isGlass = tokens.effectiveCardStyle == CardStyleOption.GLASS_PANEL
      val barBg =
        lerp(tokens.cardFill.copy(alpha = 1f), accent, if (tokens.isDark) 0.30f else 0.34f)
          .let { if (isGlass) it.copy(alpha = if (tokens.isDark) 0.76f else 0.82f) else it }
      val isRunning = state.status == SessionStatus.RUNNING
      val displayTime =
        if (state.timerMode == TimerMode.COUNTDOWN && !state.targetReached) {
          formatDuration(state.remainingSeconds)
        } else {
          formatDuration(state.elapsedSeconds)
        }

      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("active_session_mini_bar")
            .clickable(onClick = onOpenTimer),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        color = barBg,
        border =
          BorderStroke(
            1.dp,
            if (isGlass) tokens.glassHighlightTopLeft else lerp(tokens.cardBorder, accent, 0.5f),
          ),
        shadowElevation = if (tokens.designMode == DesignMode.NEO_MINIMAL) 0.dp else 6.dp,
      ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.size(10.dp)
                  .clip(CircleShape)
                  .background(
                    if (isRunning) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant
                  )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = state.activityName,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text =
                  when {
                    state.isBreakRunning -> "Break • ${formatDuration(state.breakRemainingSeconds)}"
                    isRunning && state.targetReached -> "Target reached • +${formatDuration(state.elapsedSeconds)}"
                    isRunning -> "Active • ${state.categoryName}"
                    else -> "Paused • ${state.categoryName}"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
              )
            }
            Text(
              text = displayTime,
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Bold,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 8.dp),
            )
            IconButton(
              onClick = onTogglePauseResume,
              modifier = Modifier.size(48.dp).testTag("mini_timer_pause_resume"),
            ) {
              Icon(
                imageVector = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (isRunning) "Pause session" else "Resume session",
                tint = MaterialTheme.colorScheme.onSurface,
              )
            }
            IconButton(
              onClick = onFinish,
              modifier = Modifier.size(48.dp).testTag("mini_timer_finish"),
            ) {
              Icon(
                imageVector = Icons.Filled.Stop,
                contentDescription = "Finish session",
                tint = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
          if (state.timerMode == TimerMode.COUNTDOWN && state.targetDurationSeconds > 0L) {
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
              progress = { state.progressFraction },
              modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
              color = MaterialTheme.colorScheme.onSurface,
              trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
            )
          }
        }
      }
    }
  }
}

@Composable
fun NotificationRationaleDialog(
  onAllow: () -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = tokens.cardFill.copy(alpha = if (tokens.isDark) 0.94f else 0.96f),
    shape = RoundedCornerShape(tokens.cardCornerRadius),
    icon = {
      Icon(
        imageVector = Icons.Outlined.NotificationsActive,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurface,
      )
    },
    title = {
      Text(
        text = stringResource(R.string.notif_permission_title),
        style = MaterialTheme.typography.headlineSmall,
      )
    },
    text = {
      Text(
        text = stringResource(R.string.notif_permission_body),
        style = MaterialTheme.typography.bodyMedium,
      )
    },
    confirmButton = {
      Button(
        onClick = onAllow,
        shape = RoundedCornerShape(tokens.buttonCornerRadius),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = tokens.buttonPrimaryBg,
            contentColor = tokens.buttonPrimaryFg,
          ),
      ) {
        Text(stringResource(R.string.notif_permission_allow))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.notif_permission_later))
      }
    },
  )
}

object Formatters {
  fun formatHumanDuration(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val mins = safe / 60L
    val hours = mins / 60L
    val remMins = mins % 60L
    return when {
      safe == 0L -> "0m"
      safe < 60L -> "${safe}s"
      hours > 0L && remMins > 0L -> "${hours}h ${remMins}m"
      hours > 0L -> "${hours}h"
      else -> "${mins}m"
    }
  }

  fun formatMinutesLabel(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
      h > 0 && m > 0 -> "${h}h ${m}m"
      h > 0 -> "${h}h"
      else -> "${m}m"
    }
  }

  fun formatTimestamp(millis: Long, use24Hour: Boolean): String {
    val pattern = if (use24Hour) "HH:mm" else "h:mm a"
    val formatter = DateTimeFormatter.ofPattern(pattern)
    return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalTime().format(formatter)
  }

  fun greetingForHour(hour: Int): String {
    return when (hour) {
      in 5..11 -> "Good morning"
      in 12..16 -> "Good afternoon"
      in 17..21 -> "Good evening"
      else -> "Quiet night"
    }
  }

  fun formatFullDate(date: LocalDate): String {
    return date.format(DateTimeFormatter.ofPattern("EEEE, MMMM d"))
  }

  fun formatShortDate(date: LocalDate): String {
    return date.format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
  }

  fun formatDateWithStyle(date: LocalDate, style: DateFormatStyle): String {
    return date.format(DateTimeFormatter.ofPattern(style.pattern))
  }
}
