package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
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

  // Quantize extracted brand hue into a 12-entry static Liquid Crystal Prism shader table
  // -> ZERO per-app GPU Brush allocations during 120Hz scroll while preserving pre-attentive color pop-out!
  val prismStyle: LiquidPrismStyle? = remember(app.componentKey, iconBitmap, isGlassMono) {
    if (!isGlassMono) null
    else iconCache.getAccentColor(app.componentKey)?.let { LiquidPrismPalette.forArgb(it) }
  }

  // Ultra-Smooth: translucent liquid-crystal squircle + chromatic refraction sheen + pearl meniscus + specular rim.
  // Low Power: minimal solid squircle + thin chromatic-kissed hairline stroke (zero gradient passes).
  val tileModifier = if (isGlassMono) {
    if (lowPowerMode) {
      val flatColor = if (highContrastBackdrop) Color(0xD215161A) else MistColors.IconTileFillBottom
      val borderColor = prismStyle?.lowPowerBorder ?: MistColors.FrostedPanelBorder
      Modifier.drawBehind {
        val radius = size.width * 0.35f
        val corner = CornerRadius(radius, radius)
        drawRoundRect(
          color = flatColor,
          cornerRadius = corner
        )
        drawRoundRect(
          color = borderColor,
          cornerRadius = corner,
          style = Stroke(width = 0.75.dp.toPx())
        )
      }
    } else {
      val fillBrush = if (highContrastBackdrop) TILE_FILL_CONTRAST_BRUSH else TILE_FILL_BRUSH
      val sheenBrush = prismStyle?.sheenBrush ?: INNER_SHEEN_BRUSH
      val rimBrush = prismStyle?.rimBrush ?: RIM_HIGHLIGHT_BRUSH
      val sheenHeightFraction = if (prismStyle != null) 0.72f else 0.46f
      Modifier.drawBehind {
        val radius = size.width * 0.35f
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
        // Delicate liquid crystal upper meniscus pinpoint gleam
        drawRoundRect(
          brush = PEARL_MENISCUS_BRUSH,
          topLeft = Offset(size.width * 0.16f, size.height * 0.05f),
          size = Size(size.width * 0.68f, size.height * 0.14f),
          cornerRadius = CornerRadius(radius * 0.7f, radius * 0.7f)
        )
        drawRoundRect(
          brush = rimBrush,
          cornerRadius = corner,
          style = Stroke(width = 0.8.dp.toPx())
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
          val s = if (isPressed) 0.91f else 1f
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

@Immutable
private data class LiquidPrismStyle(
  val sheenBrush: Brush,
  val rimBrush: Brush,
  val lowPowerBorder: Color
)

/**
 * 12 pre-allocated spectral liquid-glass buckets (30° hue increments).
 * Eliminates per-icon Skia gradient shader allocations during rapid 120Hz scrolling.
 */
private object LiquidPrismPalette {
  private val buckets: Array<LiquidPrismStyle> = Array(12) { idx ->
    val hue = idx * 30f
    val argb = AndroidColor.HSVToColor(255, floatArrayOf(hue, 0.58f, 0.94f))
    val c = Color(argb)
    LiquidPrismStyle(
      sheenBrush = Brush.verticalGradient(
        colors = listOf(
          c.copy(alpha = 0.28f),
          c.copy(alpha = 0.09f),
          Color.Transparent
        )
      ),
      rimBrush = Brush.linearGradient(
        colors = listOf(
          c.copy(alpha = 0.44f),
          MistColors.SpecularRimMid,
          c.copy(alpha = 0.18f)
        )
      ),
      lowPowerBorder = c.copy(alpha = 0.36f)
    )
  }

  fun forArgb(argb: Int): LiquidPrismStyle {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(argb, hsv)
    val idx = (((hsv[0] + 15f) % 360f) / 30f).toInt().coerceIn(0, buckets.lastIndex)
    return buckets[idx]
  }
}

private val TILE_FILL_BRUSH = Brush.verticalGradient(
  colors = listOf(MistColors.IconTileFillTop, MistColors.IconTileFillBottom)
)

private val TILE_FILL_CONTRAST_BRUSH = Brush.verticalGradient(
  colors = listOf(Color(0xDE22242C), Color(0xD0111218))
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

private val PEARL_MENISCUS_BRUSH = Brush.verticalGradient(
  colors = listOf(Color(0x36FFFFFF), Color.Transparent)
)
