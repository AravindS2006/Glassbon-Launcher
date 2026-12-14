package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.graphics.AppIconCache
import com.example.data.apps.AppInfo
import com.example.data.preferences.IconStyle
import com.example.ui.theme.FunctionalSansFontFamily
import com.example.ui.theme.MistColors

@Composable
fun MistAppIcon(
  app: AppInfo,
  iconCache: AppIconCache,
  iconStyle: IconStyle,
  tileSize: Dp,
  modifier: Modifier = Modifier,
  isPressed: Boolean = false,
  reducedMotion: Boolean = false,
  lowPowerMode: Boolean = false,
  highContrastBackdrop: Boolean = false
) {
  val cached = iconCache.getCached(app.componentKey, iconStyle)
  val iconBitmap: ImageBitmap? = if (cached != null) {
    cached
  } else {
    val produced by produceState<ImageBitmap?>(
      initialValue = null,
      key1 = app.componentKey,
      key2 = iconStyle
    ) {
      value = iconCache.loadIcon(app, iconStyle)
    }
    produced
  }

  val isGlassMono = iconStyle == IconStyle.DOT_MONO
  val originalShape = remember(tileSize, isGlassMono) {
    if (isGlassMono) null else RoundedCornerShape((tileSize.value * 0.30f).dp)
  }

  // Re-reads once iconBitmap finishes loading; provides pre-attentive brand hue pop-out without breaking glass cohesion
  val accentArgb = remember(app.componentKey, iconBitmap) {
    if (isGlassMono) iconCache.getAccentColor(app.componentKey) else null
  }
  val accentColor = remember(accentArgb) { accentArgb?.let { Color(it) } }
  val chromaticSheenBrush = remember(accentColor, lowPowerMode) {
    if (accentColor != null && !lowPowerMode) {
      Brush.verticalGradient(
        colors = listOf(
          accentColor.copy(alpha = 0.30f),
          accentColor.copy(alpha = 0.08f),
          Color.Transparent
        )
      )
    } else {
      null
    }
  }
  val chromaticRimBrush = remember(accentColor, lowPowerMode) {
    if (accentColor != null && !lowPowerMode) {
      Brush.linearGradient(
        colors = listOf(
          accentColor.copy(alpha = 0.56f),
          MistColors.SpecularRimMid,
          accentColor.copy(alpha = 0.22f)
        )
      )
    } else {
      null
    }
  }

  // In Ultra-Smooth: single-pass frosted squircle + chromatic inner sheen + specular rim.
  // In Low Power: minimal solid squircle + thin chromatic-kissed hairline stroke (zero gradient passes).
  val tileModifier = if (isGlassMono) {
    if (lowPowerMode) {
      val flatColor = if (highContrastBackdrop) Color(0xD215161A) else MistColors.IconTileFillBottom
      val borderColor = accentColor?.copy(alpha = 0.44f) ?: MistColors.FrostedPanelBorder
      Modifier.drawBehind {
        val radius = size.width * 0.30f
        val corner = CornerRadius(radius, radius)
        drawRoundRect(
          color = flatColor,
          cornerRadius = corner
        )
        drawRoundRect(
          color = borderColor,
          cornerRadius = corner,
          style = Stroke(width = 0.9.dp.toPx())
        )
      }
    } else {
      val fillBrush = if (highContrastBackdrop) TILE_FILL_CONTRAST_BRUSH else TILE_FILL_BRUSH
      val sheenBrush = chromaticSheenBrush ?: INNER_SHEEN_BRUSH
      val rimBrush = chromaticRimBrush ?: RIM_HIGHLIGHT_BRUSH
      val sheenHeightFraction = if (chromaticSheenBrush != null) 0.62f else 0.42f
      Modifier.drawBehind {
        val radius = size.width * 0.30f
        val corner = CornerRadius(radius, radius)
        drawRoundRect(
          brush = fillBrush,
          cornerRadius = corner
        )
        drawRoundRect(
          brush = sheenBrush,
          size = Size(size.width, size.height * sheenHeightFraction),
          cornerRadius = corner
        )
        drawRoundRect(
          brush = rimBrush,
          cornerRadius = corner,
          style = Stroke(width = 0.95.dp.toPx())
        )
      }
    }
  } else {
    Modifier.clip(originalShape!!)
  }

  Box(
    modifier = modifier
      .size(tileSize)
      .then(
        if (reducedMotion) Modifier else Modifier.graphicsLayer {
          val s = if (isPressed) 0.92f else 1f
          scaleX = s
          scaleY = s
        }
      )
      .then(tileModifier),
    contentAlignment = Alignment.Center
  ) {
    val bmp = iconBitmap
    if (bmp != null) {
      Image(
        bitmap = bmp,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier
          .fillMaxSize()
          .padding(if (isGlassMono) (tileSize.value * 0.19f).dp else 0.dp)
      )
    } else {
      Text(
        text = app.label.take(1).uppercase(),
        fontFamily = FunctionalSansFontFamily,
        fontSize = (tileSize.value * 0.36f).sp,
        color = MistColors.OffWhite.copy(alpha = 0.88f)
      )
    }
  }
}

private val TILE_FILL_BRUSH = Brush.verticalGradient(
  colors = listOf(MistColors.IconTileFillTop, MistColors.IconTileFillBottom)
)

private val TILE_FILL_CONTRAST_BRUSH = Brush.verticalGradient(
  colors = listOf(Color(0xD8202126), Color(0xCC111215))
)

private val RIM_HIGHLIGHT_BRUSH = Brush.linearGradient(
  colors = listOf(
    MistColors.SpecularRimTop,
    MistColors.SpecularRimMid,
    MistColors.SpecularRimBottom
  )
)

private val INNER_SHEEN_BRUSH = Brush.verticalGradient(
  colors = listOf(MistColors.InnerTopSheen, Color.Transparent)
)
