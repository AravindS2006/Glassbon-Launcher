package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.core.haptics.LocalMistHaptics
import com.example.core.haptics.MistHapticEvent
import com.example.ui.theme.MistColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatingCircleButton(
  icon: ImageVector,
  contentDescription: String,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  onLongClick: (() -> Unit)? = null,
  hapticFeedback: Boolean = true,
  reducedMotion: Boolean = false,
  lowPowerMode: Boolean = false
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val haptics = LocalMistHaptics.current

  val scaleModifier = if (reducedMotion) {
    Modifier
  } else {
    val scale by animateFloatAsState(
      targetValue = if (isPressed) 0.90f else 1f,
      animationSpec = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
      ),
      label = "floating_btn_scale"
    )
    Modifier.graphicsLayer {
      scaleX = scale
      scaleY = scale
    }
  }

  val surfaceModifier = if (lowPowerMode) {
    Modifier
      .clip(CircleShape)
      .background(MistColors.FloatingButtonFillBottom)
      .border(0.75.dp, MistColors.FrostedPanelBorder, CircleShape)
  } else {
    Modifier
      .drawWithCache {
        val shadowBrush = Brush.radialGradient(
          colors = listOf(Color(0x58000000), Color.Transparent),
          radius = (size.minDimension * 0.68f).coerceAtLeast(1f)
        )
        onDrawBehind {
          drawCircle(brush = shadowBrush)
        }
      }
      .clip(CircleShape)
      .background(FLOATING_BTN_FILL_BRUSH)
      .drawWithCache {
        val innerSheen = Brush.verticalGradient(
          colors = listOf(Color(0x32FFFFFF), Color.Transparent),
          startY = 0f,
          endY = (size.height * 0.48f).coerceAtLeast(1f)
        )
        onDrawBehind {
          drawCircle(brush = innerSheen)
        }
      }
      .border(0.95.dp, FLOATING_BTN_BORDER_BRUSH, CircleShape)
  }

  Box(
    modifier = modifier
      .testTag(testTag)
      .size(54.dp)
      .then(scaleModifier)
      .then(surfaceModifier)
      .combinedClickable(
        interactionSource = interactionSource,
        indication = ripple(bounded = true, color = MistColors.PureWhite),
        role = Role.Button,
        onClick = {
          if (hapticFeedback) {
            haptics.trigger(MistHapticEvent.CONFIRM)
          }
          onClick()
        },
        onLongClick = if (onLongClick != null) {
          {
            if (hapticFeedback) {
              haptics.trigger(MistHapticEvent.LONG_PRESS)
            }
            onLongClick()
          }
        } else {
          null
        }
      ),
    contentAlignment = Alignment.Center
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = MistColors.OffWhite,
      modifier = Modifier.size(22.dp)
    )
  }
}

private val FLOATING_BTN_FILL_BRUSH = Brush.verticalGradient(
  colors = listOf(MistColors.FloatingButtonFillTop, MistColors.FloatingButtonFillBottom)
)

private val FLOATING_BTN_BORDER_BRUSH = Brush.linearGradient(
  colors = listOf(MistColors.SpecularRimTop, MistColors.SpecularRimMid, MistColors.SpecularRimBottom)
)
