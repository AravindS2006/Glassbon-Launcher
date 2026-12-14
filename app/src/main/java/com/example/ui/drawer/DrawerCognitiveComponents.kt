package com.example.ui.drawer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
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
import com.example.ui.components.MistAppIcon
import com.example.ui.theme.EditorialDisplayFontFamily
import com.example.ui.theme.FunctionalSansFontFamily
import com.example.ui.theme.MistColors

/**
 * Intent-first frosted search trigger placed directly below the drawer handle.
 *
 * Psychologically counters Norman capture errors by offering effortless 2-keystroke recall
 * before the user falls into passive list scrolling.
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
  val pillShape = remember { RoundedCornerShape(15.dp) }
  val fillColor = if (lowPowerMode) Color(0xC0141519) else Color(0x9C16171C)
  val borderColor = if (lowPowerMode) Color(0x28FFFFFF) else Color(0x34FFFFFF)

  Box(
    modifier = modifier
      .fillMaxWidth()
      .widthIn(max = 560.dp)
      .heightIn(min = 48.dp)
      .padding(horizontal = 20.dp, vertical = 2.dp)
      .clip(pillShape)
      .background(fillColor)
      .border(width = 0.85.dp, color = borderColor, shape = pillShape)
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
        .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
      Icon(
        imageVector = Icons.Rounded.Search,
        contentDescription = null,
        tint = MistColors.OffWhite.copy(alpha = 0.78f),
        modifier = Modifier.size(18.dp)
      )
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = stringResource(R.string.search_placeholder),
        fontFamily = FunctionalSansFontFamily,
        fontSize = 14.sp,
        color = MistColors.OffWhite.copy(alpha = 0.68f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f)
      )
      if (appCount > 0) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0x16FFFFFF))
            .padding(horizontal = 7.dp, vertical = 2.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = stringResource(R.string.drawer_app_count, appCount),
            fontFamily = FunctionalSansFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = MistColors.OffWhite.copy(alpha = 0.56f),
            maxLines = 1
          )
        }
      }
    }
  }
}

/**
 * ACT-R recency quick-recall strip showing up to 4 most-recently-launched apps at the top of the
 * drawer so users can jump straight back to active tasks without scrolling past habit-triggering
 * distractors.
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
  val cardShape = remember { RoundedCornerShape(20.dp) }
  val cardFill = if (lowPowerMode) Color(0xB8141519) else Color(0x8E15161B)
  val cardBorder = if (lowPowerMode) Color(0x22FFFFFF) else Color(0x2EFFFFFF)

  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(top = 4.dp, bottom = 10.dp)
      .clip(cardShape)
      .background(cardFill)
      .border(width = 0.85.dp, color = cardBorder, shape = cardShape)
      .padding(horizontal = 12.dp, vertical = 10.dp)
      .testTag("drawer_recent_strip")
  ) {
    Text(
      text = stringResource(R.string.drawer_recent_section_title).uppercase(),
      fontFamily = FunctionalSansFontFamily,
      fontSize = 10.5.sp,
      fontWeight = FontWeight.SemiBold,
      letterSpacing = 1.4.sp,
      color = MistColors.OffWhite.copy(alpha = 0.58f),
      modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )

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
              .clip(RoundedCornerShape(14.dp))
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
            Spacer(modifier = Modifier.height(5.dp))
            Text(
              text = app.label,
              fontFamily = FunctionalSansFontFamily,
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
              color = MistColors.OffWhite.copy(alpha = 0.88f),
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
 * Sculpted Gestalt chapter landmark separating alphabetical sections clearly at 60-120Hz scroll
 * speeds so section headers never blend visually into app names.
 */
@Composable
internal fun DrawerSectionLandmark(
  title: String,
  appCount: Int,
  isFavoritesHeader: Boolean,
  useSans: Boolean,
  lowPowerMode: Boolean,
  isHighlightedProvider: () -> Boolean,
  modifier: Modifier = Modifier
) {
  val badgeShape = remember { RoundedCornerShape(9.dp) }
  val dividerBrush = remember(lowPowerMode) {
    if (lowPowerMode) null
    else Brush.horizontalGradient(
      colors = listOf(Color(0x2EFFFFFF), Color(0x0DFFFFFF), Color.Transparent)
    )
  }

  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = modifier
      .fillMaxWidth()
      .padding(start = 2.dp, end = 4.dp)
      .drawBehind {
        if (isHighlightedProvider()) {
          drawCircle(
            color = MistColors.PureWhite.copy(alpha = 0.94f),
            radius = 3.dp.toPx(),
            center = Offset(x = -8.dp.toPx(), y = size.height / 2f)
          )
        }
      }
  ) {
    if (isFavoritesHeader) {
      Box(
        modifier = Modifier
          .height(26.dp)
          .clip(badgeShape)
          .drawBehind {
            val highlighted = isHighlightedProvider()
            val cr = CornerRadius(9.dp.toPx(), 9.dp.toPx())
            drawRoundRect(
              color = if (highlighted) Color(0x34FFFFFF) else Color(0x18FFFFFF),
              cornerRadius = cr
            )
            drawRoundRect(
              color = if (highlighted) Color(0x66FFFFFF) else Color(0x2AFFFFFF),
              cornerRadius = cr,
              style = Stroke(width = 0.8.dp.toPx())
            )
          }
          .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = "★  $title",
          fontFamily = FunctionalSansFontFamily,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.SemiBold,
          letterSpacing = 0.6.sp,
          color = MistColors.PureWhite.copy(alpha = 0.95f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    } else {
      Box(
        modifier = Modifier
          .size(28.dp)
          .clip(badgeShape)
          .drawBehind {
            val highlighted = isHighlightedProvider()
            val cr = CornerRadius(9.dp.toPx(), 9.dp.toPx())
            drawRoundRect(
              color = if (highlighted) Color(0x36FFFFFF) else Color(0x18FFFFFF),
              cornerRadius = cr
            )
            drawRoundRect(
              color = if (highlighted) Color(0x6EFFFFFF) else Color(0x2BFFFFFF),
              cornerRadius = cr,
              style = Stroke(width = 0.85.dp.toPx())
            )
          },
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = title,
          fontFamily = if (useSans) FunctionalSansFontFamily else EditorialDisplayFontFamily,
          fontSize = if (useSans) 14.5.sp else 17.sp,
          fontWeight = FontWeight.SemiBold,
          color = MistColors.PureWhite.copy(alpha = 0.96f),
          maxLines = 1
        )
      }
    }

    Spacer(modifier = Modifier.width(10.dp))

    Box(
      modifier = Modifier
        .weight(1f)
        .height(1.dp)
        .then(
          if (dividerBrush != null) {
            Modifier.background(dividerBrush)
          } else {
            Modifier.background(Color(0x20FFFFFF))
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
        color = MistColors.OffWhite.copy(alpha = 0.42f),
        maxLines = 1
      )
    }
  }
}

/**
 * Floating spatial orientation anchor displaying the active alphabetical chapter while scrolling
 * so the user's working memory never loses track of their position in long app lists.
 */
@Composable
internal fun DrawerStickySectionPill(
  visible: Boolean,
  sectionKey: String?,
  reducedMotion: Boolean,
  lowPowerMode: Boolean,
  modifier: Modifier = Modifier
) {
  val pillShape = remember { RoundedCornerShape(11.dp) }
  val displayKey = sectionKey?.takeIf { it.isNotBlank() } ?: return
  val cd = stringResource(R.string.cd_sticky_section_indicator, displayKey)

  AnimatedVisibility(
    visible = visible,
    enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(130)),
    exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(180)),
    modifier = modifier
  ) {
    Box(
      modifier = Modifier
        .height(30.dp)
        .widthIn(min = 32.dp)
        .clip(pillShape)
        .background(if (lowPowerMode) Color(0xDC131418) else Color(0xCC181920))
        .border(
          width = 0.9.dp,
          color = Color(0x42FFFFFF),
          shape = pillShape
        )
        .padding(horizontal = 10.dp)
        .semantics { contentDescription = cd }
        .testTag("drawer_sticky_section_pill"),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = displayKey,
        fontFamily = FunctionalSansFontFamily,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = MistColors.PureWhite.copy(alpha = 0.96f),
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
