package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.model.DesignMode
import com.example.ui.theme.LocalDesignTokens

@Composable
fun LittleDaysBackdrop(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val bgModifier =
    if (tokens.useGradientBackground) {
      Modifier.background(
        Brush.verticalGradient(
          colors = listOf(tokens.backgroundStart, tokens.backgroundEnd)
        )
      )
    } else {
      Modifier.background(tokens.backgroundStart)
    }

  Box(modifier = modifier.fillMaxSize().then(bgModifier)) {
    when (tokens.designMode) {
      DesignMode.LIQUID_GLASS, DesignMode.AURORA -> {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val w = size.width
          val h = size.height
          // Soft ambient refractive orbs that give Liquid Glass and Aurora depth
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(tokens.auroraOrb1, Color.Transparent),
                center = Offset(w * 0.18f, h * 0.14f),
                radius = w * 0.62f,
              ),
            radius = w * 0.62f,
            center = Offset(w * 0.18f, h * 0.14f),
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(tokens.auroraOrb2, Color.Transparent),
                center = Offset(w * 0.85f, h * 0.34f),
                radius = w * 0.56f,
              ),
            radius = w * 0.56f,
            center = Offset(w * 0.85f, h * 0.34f),
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(tokens.auroraOrb3, Color.Transparent),
                center = Offset(w * 0.42f, h * 0.82f),
                radius = w * 0.65f,
              ),
            radius = w * 0.65f,
            center = Offset(w * 0.42f, h * 0.82f),
          )
        }
      }
      DesignMode.PAPER_JOURNAL -> {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val spacing = 30.dp.toPx()
          var y = spacing * 2f
          while (y < size.height) {
            drawLine(
              color = tokens.paperRuledLineColor,
              start = Offset(0f, y),
              end = Offset(size.width, y),
              strokeWidth = 1.dp.toPx(),
            )
            y += spacing
          }
          val marginX = 32.dp.toPx()
          drawLine(
            color = tokens.paperMarginLineColor,
            start = Offset(marginX, 0f),
            end = Offset(marginX, size.height),
            strokeWidth = 1.2.dp.toPx(),
          )
        }
      }
      else -> Unit
    }
    content()
  }
}

@Composable
fun StaggeredEntrance(
  index: Int = 0,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  if (!tokens.enableCardEntrance) {
    Box(modifier = modifier) { content() }
    return
  }

  var visible by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { visible = true }

  val delayMs = (index.coerceAtMost(6) * 32 * tokens.effectiveAnimationScale).toInt()
  val durMs = (260 * tokens.effectiveAnimationScale).toInt().coerceAtLeast(80)

  AnimatedVisibility(
    visible = visible,
    modifier = modifier,
    enter =
      fadeIn(animationSpec = tween(durationMillis = durMs, delayMillis = delayMs)) +
        slideInVertically(
          animationSpec = tween(durationMillis = durMs, delayMillis = delayMs),
          initialOffsetY = { it / 12 },
        ),
  ) {
    content()
  }
}
