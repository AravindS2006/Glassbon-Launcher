package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MistColors

/**
 * Gliss signature translucent obsidian glass surface.
 *
 * Uses [Modifier.drawWithCache] to pre-build its subtle neutral top highlight and precision
 * hairline rim once per layout size (zero per-frame gradient allocations, zero milky haze).
 */
@Composable
fun GlassSurface(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(22.dp),
  backgroundColor: Color = MistColors.FrostedPanelSurface,
  borderColor: Color = MistColors.FrostedPanelBorder,
  lowPowerMode: Boolean = false,
  content: @Composable BoxScope.() -> Unit
) {
  val visualModifier = if (lowPowerMode) {
    Modifier
      .clip(shape)
      .background(backgroundColor)
      .border(0.75.dp, borderColor, shape)
  } else {
    Modifier
      .clip(shape)
      .drawWithCache {
        val topLifted = Color(
          red = (backgroundColor.red + 0.025f).coerceAtMost(1f),
          green = (backgroundColor.green + 0.025f).coerceAtMost(1f),
          blue = (backgroundColor.blue + 0.028f).coerceAtMost(1f),
          alpha = backgroundColor.alpha.coerceIn(0.24f, 0.98f)
        )
        val bodyBrush = Brush.verticalGradient(
          colors = listOf(topLifted, backgroundColor)
        )
        val meniscusHeight = (size.height * 0.14f).coerceAtLeast(1f)
        val meniscusBrush = Brush.verticalGradient(
          colors = listOf(Color(0x10FFFFFF), Color.Transparent),
          startY = 0f,
          endY = meniscusHeight
        )
        onDrawBehind {
          drawRect(brush = bodyBrush)
          drawRect(
            brush = meniscusBrush,
            topLeft = Offset.Zero,
            size = Size(size.width, meniscusHeight)
          )
        }
      }
      .border(0.8.dp, LIQUID_GLASS_RIM_BRUSH, shape)
  }

  Box(
    modifier = modifier.then(visualModifier),
    content = content
  )
}

internal val LIQUID_GLASS_RIM_BRUSH = Brush.linearGradient(
  colors = listOf(
    Color(0x46FFFFFF),
    Color(0x16FFFFFF),
    Color(0x26FFFFFF)
  )
)
