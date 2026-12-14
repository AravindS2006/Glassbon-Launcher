package com.example.ui.drawer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.graphics.AppIconCache
import com.example.core.haptics.LocalMistHaptics
import com.example.core.haptics.MistHapticEvent
import com.example.data.apps.AppInfo
import com.example.data.preferences.IconStyle
import com.example.ui.components.LIQUID_GLASS_RIM_BRUSH
import com.example.ui.components.MistAppIcon
import com.example.ui.theme.EditorialDisplayFontFamily
import com.example.ui.theme.FunctionalSansFontFamily
import com.example.ui.theme.MistColors

/**
 * Floating translucent Liquid Crystal Search Capsule placed directly below the drawer handle.
 *
 * Lets the frosted wallpaper refract straight through while offering instant 2-keystroke recall
 * before passive scrolling triggers habit capture errors.
 */
@Composable
internal fun DrawerQuickSearchPill(
  appCount: Int,
  lowPowerMode: Boolean,
  hapticFeedback: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val haptics = LocalMistHaptics.current
  val cd = stringResource(R.string.cd_drawer_quick_search)
  val pillShape = CAPSULE_SHAPE

  val surfaceModifier = if (lowPowerMode) {
    Modifier
      .clip(pillShape)
      .background(Color(0xC213151A))
      .border(width = 0.8.dp, color = Color(0x30FFFFFF), shape = pillShape)
  } else {
    Modifier
      .clip(pillShape)
      .drawWithCache {
        val bodyBrush = Brush.verticalGradient(
          colors = listOf(Color(0x36FFFFFF), Color(0x181D212B), Color(0x28101218))
        )
        val meniscusBrush = Brush.verticalGradient(
          colors = listOf(Color(0x34FFFFFF), Color.Transparent),
          startY = 0f,
          endY = (size.height * 0.46f).coerceAtLeast(1f)
        )
        onDrawBehind {
          drawRect(brush = bodyBrush)
          drawRect(
            brush = meniscusBrush,
            topLeft = Offset.Zero,
            size = Size(size.width, size.height * 0.46f)
          )
        }
      }
      .border(width = 0.95.dp, brush = LIQUID_GLASS_RIM_BRUSH, shape = pillShape)
  }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .widthIn(max = 560.dp)
      .heightIn(min = 48.dp)
      .padding(horizontal = 20.dp, vertical = 2.dp)
      .then(surfaceModifier)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(bounded = true, color = MistColors.PureWhite),
        role = Role.Button,
        onClick = {
          if (hapticFeedback) {
            haptics.trigger(MistHapticEvent.TAP_LIGHT)
          }
          onClick()
        }
      )
      .semantics { contentDescription = cd }
      .testTag("drawer_quick_search_pill"),
    contentAlignment = Alignment.CenterStart
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
      Icon(
        imageVector = Icons.Rounded.Search,
        contentDescription = null,
        tint = MistColors.PureWhite.copy(alpha = 0.84f),
        modifier = Modifier.size(18.dp)
      )
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = stringResource(R.string.search_placeholder),
        fontFamily = FunctionalSansFontFamily,
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.2.sp,
        color = MistColors.OffWhite.copy(alpha = 0.78f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f)
      )
      if (appCount > 0) {
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(Color(0x22FFFFFF))
            .border(0.6.dp, Color(0x36FFFFFF), CircleShape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = stringResource(R.string.drawer_app_count, appCount),
            fontFamily = FunctionalSansFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = MistColors.OffWhite.copy(alpha = 0.74f),
            maxLines = 1
          )
        }
      }
    }
  }
}

/**
 * Weightless Liquid Crystal Recent Dock floating at the top of the drawer.
 * Displays up to 4 most-recently-launched apps with translucent crystal refraction and zero
 * heavy opaque card feel.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DrawerRecentStrip(
  apps: List<AppInfo>,
  iconCache: AppIconCache,
  iconStyle: IconStyle,
  hapticFeedback: Boolean,
  reducedMotion: Boolean,
  lowPowerMode: Boolean,
  isScrollInProgressProvider: () -> Boolean,
  onLaunchApp: (AppInfo) -> Unit,
  onLongPressApp: (AppInfo) -> Unit,
  modifier: Modifier = Modifier
) {
  if (apps.isEmpty()) return
  val haptics = LocalMistHaptics.current
  val trayShape = RECENT_TRAY_SHAPE

  val trayModifier = if (lowPowerMode) {
    Modifier
      .clip(trayShape)
      .background(Color(0xB814151A))
      .border(width = 0.8.dp, color = Color(0x28FFFFFF), shape = trayShape)
  } else {
    Modifier
      .clip(trayShape)
      .drawWithCache {
        val bodyBrush = Brush.verticalGradient(
          colors = listOf(Color(0x2EFFFFFF), Color(0x16191D26), Color(0x240F1117))
        )
        val topMeniscus = Brush.verticalGradient(
          colors = listOf(Color(0x28FFFFFF), Color.Transparent),
          startY = 0f,
          endY = (size.height * 0.34f).coerceAtLeast(1f)
        )
        onDrawBehind {
          drawRect(brush = bodyBrush)
          drawRect(
            brush = topMeniscus,
            topLeft = Offset.Zero,
            size = Size(size.width, size.height * 0.34f)
          )
        }
      }
      .border(width = 0.95.dp, brush = LIQUID_GLASS_RIM_BRUSH, shape = trayShape)
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(top = 4.dp, bottom = 10.dp)
      .then(trayModifier)
      .padding(horizontal = 12.dp, vertical = 10.dp)
      .testTag("drawer_recent_strip")
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    ) {
      Box(
        modifier = Modifier
          .size(4.5.dp)
          .background(MistColors.PureWhite.copy(alpha = 0.72f), CircleShape)
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = stringResource(R.string.drawer_recent_section_title).uppercase(),
        fontFamily = FunctionalSansFontFamily,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.6.sp,
        color = MistColors.OffWhite.copy(alpha = 0.68f)
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.Top
    ) {
      val slotCount = 4
      for (slot in 0 until slotCount) {
        val app = apps.getOrNull(slot)
        if (app != null) {
          val interactionSource = remember(app.componentKey) { MutableInteractionSource() }
          val isPressed by interactionSource.collectIsPressedAsState()
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 68.dp)
              .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = MistColors.PureWhite),
                onClick = {
                  if (isScrollInProgressProvider()) {
                    if (hapticFeedback) haptics.trigger(MistHapticEvent.TAP_LIGHT)
                    return@combinedClickable
                  }
                  if (hapticFeedback) haptics.trigger(MistHapticEvent.CONFIRM)
                  onLaunchApp(app)
                },
                onLongClick = {
                  if (hapticFeedback) haptics.trigger(MistHapticEvent.LONG_PRESS)
                  onLongPressApp(app)
                }
              )
              .padding(horizontal = 2.dp, vertical = 4.dp)
              .testTag("drawer_recent_app_${app.packageName}")
          ) {
            MistAppIcon(
              app = app,
              iconCache = iconCache,
              iconStyle = iconStyle,
              tileSize = 38.dp,
              isPressed = isPressed,
              reducedMotion = reducedMotion,
              lowPowerMode = lowPowerMode
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = app.label,
              fontFamily = FunctionalSansFontFamily,
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
              color = MistColors.OffWhite.copy(alpha = 0.90f),
              textAlign = TextAlign.Center,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        } else {
          Spacer(modifier = Modifier.weight(1f))
        }
      }
    }
  }
}

/**
 * Sculptural Liquid-Glass Chapter Medallion separating alphabetical sections cleanly at 120Hz.
 * Zero `.clip()` saveLayer overhead: draws directly via [Modifier.drawBehind] with pre-cached
 * static liquid-glass brushes.
 */
@Composable
internal fun DrawerSectionLandmark(
  title: String,
  appCount: Int,
  isFavoritesHeader: Boolean,
  useSans: Boolean,
  lowPowerMode: Boolean,
  rowSectionKey: String,
  focusedSectionProvider: () -> String?,
  modifier: Modifier = Modifier
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = modifier
      .fillMaxWidth()
      .padding(start = 2.dp, end = 4.dp)
      .drawBehind {
        if (focusedSectionProvider() == rowSectionKey) {
          drawCircle(
            color = MistColors.PureWhite.copy(alpha = 0.95f),
            radius = 3.dp.toPx(),
            center = Offset(x = -8.dp.toPx(), y = size.height / 2f)
          )
        }
      }
  ) {
    val badgeModifier = Modifier.drawBehind {
      val highlighted = focusedSectionProvider() == rowSectionKey
      val cr = CornerRadius(10.dp.toPx(), 10.dp.toPx())
      if (lowPowerMode) {
        drawRoundRect(
          color = if (highlighted) Color(0x36FFFFFF) else Color(0x1CFFFFFF),
          cornerRadius = cr
        )
        drawRoundRect(
          color = if (highlighted) Color(0x70FFFFFF) else Color(0x30FFFFFF),
          cornerRadius = cr,
          style = Stroke(width = 0.8.dp.toPx())
        )
      } else {
        drawRoundRect(
          brush = if (highlighted) LENS_FILL_FOCUSED_BRUSH else LENS_FILL_IDLE_BRUSH,
          cornerRadius = cr
        )
        drawRoundRect(
          brush = LENS_TOP_MENISCUS_BRUSH,
          size = Size(size.width, size.height * 0.45f),
          cornerRadius = cr
        )
        drawRoundRect(
          brush = if (highlighted) LENS_RIM_FOCUSED_BRUSH else LIQUID_GLASS_RIM_BRUSH,
          cornerRadius = cr,
          style = Stroke(width = 0.9.dp.toPx())
        )
      }
    }

    if (isFavoritesHeader) {
      Box(
        modifier = badgeModifier
          .height(27.dp)
          .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = "★  $title",
          fontFamily = FunctionalSansFontFamily,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          letterSpacing = 0.7.sp,
          color = MistColors.PureWhite.copy(alpha = 0.96f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    } else {
      Box(
        modifier = badgeModifier.size(29.dp),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = title,
          fontFamily = if (useSans) FunctionalSansFontFamily else EditorialDisplayFontFamily,
          fontSize = if (useSans) 14.5.sp else 17.5.sp,
          fontWeight = FontWeight.SemiBold,
          color = MistColors.PureWhite.copy(alpha = 0.98f),
          maxLines = 1
        )
      }
    }

    Spacer(modifier = Modifier.width(10.dp))

    Box(
      modifier = Modifier
        .weight(1f)
        .height(0.85.dp)
        .then(
          if (lowPowerMode) {
            Modifier.background(Color(0x20FFFFFF))
          } else {
            Modifier.background(LIGHT_THREAD_BRUSH)
          }
        )
    )

    if (appCount > 0) {
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = appCount.toString(),
        fontFamily = FunctionalSansFontFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = MistColors.OffWhite.copy(alpha = 0.40f),
        maxLines = 1
      )
    }
  }
}

/**
 * Floating crystal spatial orientation lens displaying the active alphabetical chapter while
 * scrolling so working memory never loses track of position in long app lists.
 */
@Composable
internal fun DrawerStickySectionPill(
  visible: Boolean,
  sectionKey: String?,
  reducedMotion: Boolean,
  lowPowerMode: Boolean,
  modifier: Modifier = Modifier
) {
  val displayKey = sectionKey?.takeIf { it.isNotBlank() } ?: return
  val cd = stringResource(R.string.cd_sticky_section_indicator, displayKey)
  val pillShape = STICKY_LENS_SHAPE

  AnimatedVisibility(
    visible = visible,
    enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(130)) + scaleIn(tween(150), initialScale = 0.90f),
    exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(170)) + scaleOut(tween(150), targetScale = 0.92f),
    modifier = modifier
  ) {
    val bgMod = if (lowPowerMode) {
      Modifier
        .clip(pillShape)
        .background(Color(0xDC13151B))
        .border(width = 0.85.dp, color = Color(0x46FFFFFF), shape = pillShape)
    } else {
      Modifier
        .clip(pillShape)
        .background(STICKY_LENS_FILL_BRUSH)
        .border(width = 0.95.dp, brush = LIQUID_GLASS_RIM_BRUSH, shape = pillShape)
    }

    Box(
      modifier = Modifier
        .height(31.dp)
        .widthIn(min = 33.dp)
        .then(bgMod)
        .padding(horizontal = 10.dp)
        .semantics { contentDescription = cd }
        .testTag("drawer_sticky_section_pill"),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = displayKey,
        fontFamily = FunctionalSansFontFamily,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = MistColors.PureWhite.copy(alpha = 0.98f),
        maxLines = 1
      )
    }
  }
}

/**
 * Optimal Viewing Position (O'Regan) label formatting: subtly anchors the initial letterform with
 * higher luminance and SemiBold weight so rapid vertical eye fixations lock onto the right app
 * faster and avoid lookalike misreads (e.g., Contacts vs Compass).
 */
internal fun buildOvpAppLabel(label: String): AnnotatedString {
  if (label.isEmpty()) return AnnotatedString("")
  return buildAnnotatedString {
    withStyle(
      SpanStyle(
        fontWeight = FontWeight.SemiBold,
        color = MistColors.PureWhite
      )
    ) {
      append(label[0])
    }
    if (label.length > 1) {
      withStyle(
        SpanStyle(
          fontWeight = FontWeight.Normal,
          color = MistColors.OffWhite.copy(alpha = 0.88f)
        )
      ) {
        append(label.substring(1))
      }
    }
  }
}

/**
 * Highlights matching characters in search results with crisp SemiBold pure white so users confirm
 * the target app instantaneously without misreading similar names.
 */
internal fun buildSearchHighlightedLabel(label: String, query: String): AnnotatedString {
  val trimmed = query.trim()
  if (trimmed.isEmpty()) return buildOvpAppLabel(label)
  val matchStart = label.indexOf(trimmed, ignoreCase = true)
  if (matchStart < 0) return buildOvpAppLabel(label)
  val matchEnd = (matchStart + trimmed.length).coerceAtMost(label.length)
  return buildAnnotatedString {
    if (matchStart > 0) {
      withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = MistColors.OffWhite.copy(alpha = 0.70f))) {
        append(label.substring(0, matchStart))
      }
    }
    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = MistColors.PureWhite)) {
      append(label.substring(matchStart, matchEnd))
    }
    if (matchEnd < label.length) {
      withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = MistColors.OffWhite.copy(alpha = 0.70f))) {
        append(label.substring(matchEnd))
      }
    }
  }
}

private val CAPSULE_SHAPE = RoundedCornerShape(24.dp)
private val RECENT_TRAY_SHAPE = RoundedCornerShape(24.dp)
private val STICKY_LENS_SHAPE = RoundedCornerShape(12.dp)

private val LENS_FILL_IDLE_BRUSH = Brush.verticalGradient(
  colors = listOf(Color(0x30FFFFFF), Color(0x14171A24))
)

private val LENS_FILL_FOCUSED_BRUSH = Brush.verticalGradient(
  colors = listOf(Color(0x52FFFFFF), Color(0x2AFFFFFF))
)

private val LENS_TOP_MENISCUS_BRUSH = Brush.verticalGradient(
  colors = listOf(Color(0x36FFFFFF), Color.Transparent)
)

private val LENS_RIM_FOCUSED_BRUSH = Brush.linearGradient(
  colors = listOf(Color(0xCCFFFFFF), Color(0x52FFFFFF), Color(0x88FFFFFF))
)

private val LIGHT_THREAD_BRUSH = Brush.horizontalGradient(
  colors = listOf(Color(0x3CFFFFFF), Color(0x12FFFFFF), Color.Transparent)
)

private val STICKY_LENS_FILL_BRUSH = Brush.verticalGradient(
  colors = listOf(Color(0xD8252936), Color(0xC813151D))
)
