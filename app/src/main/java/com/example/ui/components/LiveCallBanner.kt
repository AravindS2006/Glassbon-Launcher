package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.haptics.LocalMistHaptics
import com.example.core.haptics.MistHapticEvent
import com.example.platform.ActiveCallInfo
import com.example.platform.LiveCallStatus
import com.example.ui.theme.FunctionalSansFontFamily
import com.example.ui.theme.MistColors

@Composable
fun LiveCallBanner(
  activeCall: ActiveCallInfo?,
  reducedMotion: Boolean,
  lowPowerMode: Boolean,
  onOpenCall: (ActiveCallInfo) -> Unit,
  onAnswerCall: (ActiveCallInfo) -> Unit,
  onDeclineCall: (ActiveCallInfo) -> Unit,
  modifier: Modifier = Modifier
) {
  val enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(170)) + expandVertically(tween(180))
  val exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(140)) + shrinkVertically(tween(160))

  AnimatedVisibility(
    visible = activeCall != null,
    enter = enter,
    exit = exit,
    modifier = modifier
  ) {
    val call = activeCall ?: return@AnimatedVisibility
    val haptics = LocalMistHaptics.current
    val isIncoming = call.status == LiveCallStatus.INCOMING
    val statusLabel = when (call.status) {
      LiveCallStatus.INCOMING -> stringResource(R.string.call_banner_incoming)
      LiveCallStatus.SCREENING -> stringResource(R.string.call_banner_screening)
      LiveCallStatus.ONGOING -> stringResource(R.string.call_banner_ongoing)
    }

    val pulseAlpha = if (!reducedMotion && !lowPowerMode && isIncoming) {
      val transition = rememberInfiniteTransition(label = "call_pulse")
      transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
          animation = tween(durationMillis = 760),
          repeatMode = RepeatMode.Reverse
        ),
        label = "call_dot_alpha"
      ).value
    } else {
      1f
    }

    GlassSurface(
      shape = RoundedCornerShape(18.dp),
      backgroundColor = if (isIncoming) Color(0xEB15171A) else Color(0xDF131417),
      borderColor = if (isIncoming) Color(0x524ADE80) else MistColors.FrostedPanelBorder,
      lowPowerMode = lowPowerMode,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("live_call_banner")
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
      ) {
        // Primary tap area: tapping caller/app jumps straight into Phone / WhatsApp call window
        val openDesc = stringResource(R.string.cd_call_open)
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = ripple(bounded = true, color = MistColors.PureWhite),
              role = Role.Button,
              onClick = {
                haptics.trigger(MistHapticEvent.CONFIRM)
                onOpenCall(call)
              }
            )
            .semantics { contentDescription = openDesc }
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .testTag("live_call_open_area")
        ) {
          Box(
            modifier = Modifier
              .size(9.dp)
              .clip(CircleShape)
              .graphicsLayer { alpha = pulseAlpha }
              .background(if (isIncoming) Color(0xFF4ADE80) else Color(0xFF60A5FA))
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "${call.appLabel.uppercase()} · ${statusLabel.uppercase()}",
              fontFamily = FunctionalSansFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 10.sp,
              letterSpacing = 0.85.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              color = if (isIncoming) Color(0xFF86EFAC) else MistColors.FrostedGrey
            )
            Text(
              text = call.callerName,
              fontFamily = FunctionalSansFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 14.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              color = MistColors.PureWhite
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
          if (call.declineIntent != null) {
            val declineDesc = stringResource(R.string.cd_call_decline)
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(
                  interactionSource = remember { MutableInteractionSource() },
                  indication = ripple(bounded = true, color = Color(0xFFF87171)),
                  role = Role.Button,
                  onClick = {
                    haptics.trigger(MistHapticEvent.CONFIRM)
                    onDeclineCall(call)
                  }
                )
                .semantics { contentDescription = declineDesc }
                .testTag("live_call_decline_button")
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .size(34.dp)
                  .clip(CircleShape)
                  .background(Color(0x36EF4444))
                  .border(0.7.dp, Color(0x72F87171), CircleShape)
              ) {
                Icon(
                  imageVector = Icons.Rounded.CallEnd,
                  contentDescription = null,
                  tint = Color(0xFFFCA5A5),
                  modifier = Modifier.size(16.dp)
                )
              }
            }
          }

          if (isIncoming && call.answerIntent != null) {
            val answerDesc = stringResource(R.string.cd_call_answer)
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(
                  interactionSource = remember { MutableInteractionSource() },
                  indication = ripple(bounded = true, color = Color(0xFF4ADE80)),
                  role = Role.Button,
                  onClick = {
                    haptics.trigger(MistHapticEvent.CONFIRM)
                    onAnswerCall(call)
                  }
                )
                .semantics { contentDescription = answerDesc }
                .padding(horizontal = 4.dp)
                .testTag("live_call_answer_button")
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .heightIn(min = 34.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(Color(0xFF4ADE80))
                  .padding(horizontal = 11.dp, vertical = 6.dp)
              ) {
                Icon(
                  imageVector = Icons.Rounded.Call,
                  contentDescription = null,
                  tint = MistColors.NearBlack,
                  modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = stringResource(R.string.call_banner_answer),
                  fontFamily = FunctionalSansFontFamily,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 12.sp,
                  maxLines = 1,
                  softWrap = false,
                  color = MistColors.NearBlack
                )
              }
            }
          } else {
            val openBtnDesc = stringResource(R.string.cd_call_open)
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(
                  interactionSource = remember { MutableInteractionSource() },
                  indication = ripple(bounded = true, color = MistColors.PureWhite),
                  role = Role.Button,
                  onClick = {
                    haptics.trigger(MistHapticEvent.CONFIRM)
                    onOpenCall(call)
                  }
                )
                .semantics { contentDescription = openBtnDesc }
                .padding(horizontal = 4.dp)
                .testTag("live_call_open_button")
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .heightIn(min = 34.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(Color(0x28FFFFFF))
                  .border(0.7.dp, Color(0x46FFFFFF), RoundedCornerShape(14.dp))
                  .padding(horizontal = 10.dp, vertical = 6.dp)
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                  contentDescription = null,
                  tint = MistColors.PureWhite,
                  modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = stringResource(R.string.call_banner_open),
                  fontFamily = FunctionalSansFontFamily,
                  fontWeight = FontWeight.Medium,
                  fontSize = 12.sp,
                  maxLines = 1,
                  softWrap = false,
                  color = MistColors.PureWhite
                )
              }
            }
          }
        }
      }
    }
  }
}
