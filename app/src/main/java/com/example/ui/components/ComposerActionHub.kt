package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.performance.LocalNovaPerf
import com.example.ui.theme.NovaCyan
import kotlinx.coroutines.launch

enum class ComposerHubAction(
  val shortLabelRu: String,
  val contentDescriptionRu: String,
  val icon: ImageVector,
  val testTag: String,
) {
  MEDIA(
    shortLabelRu = "Медиа",
    contentDescriptionRu = "Прикрепить фото, видео или файл",
    icon = Icons.Filled.AttachFile,
    testTag = "chat_attach_media_button",
  ),
  CAMERA(
    shortLabelRu = "Камера",
    contentDescriptionRu = "Снять фото или видео на камеру",
    icon = Icons.Filled.PhotoCamera,
    testTag = "chat_camera_button",
  ),
  FORMATTING(
    shortLabelRu = "Стиль",
    contentDescriptionRu = "Markdown, шрифты, быстрые фразы и кубик",
    icon = Icons.Filled.AutoAwesome,
    testTag = "toggle_chat_quick_tools_button",
  ),
  STICKERS(
    shortLabelRu = "Эмодзи",
    contentDescriptionRu = "Эмодзи, стикеры и GIF",
    icon = Icons.Filled.EmojiEmotions,
    testTag = "open_sticker_picker_button",
  ),
  GAMES(
    shortLabelRu = "Игры",
    contentDescriptionRu = "Мини-игры и дуэли в чате",
    icon = Icons.Filled.SportsEsports,
    testTag = "open_chat_games_hub_button",
  ),
  VOICE(
    shortLabelRu = "Голос",
    contentDescriptionRu = "Записать и отправить голосовое сообщение",
    icon = Icons.Filled.Mic,
    testTag = "chat_voice_record_hub_button",
  ),
}

@Composable
fun ComposerFourSquareHubButton(
  isExpanded: Boolean,
  selectedAction: ComposerHubAction?,
  actionAnimTrigger: Int,
  enabled: Boolean,
  isFormattingOpen: Boolean,
  onToggleExpand: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val perf = LocalNovaPerf.current
  val haptic = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }

  // Smooth GPU-only rotation when toggling the 4-squares hub open/closed
  val hubRotation by animateFloatAsState(
    targetValue = if (isExpanded) 45f else 0f,
    animationSpec = if (perf.enablePulseAnimations) {
      spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMedium)
    } else {
      tween(durationMillis = 90)
    },
    label = "hub_four_square_rotation",
  )

  val hubScale by animateFloatAsState(
    targetValue = if (isExpanded) 1.08f else 1f,
    animationSpec = if (perf.enablePulseAnimations) {
      spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)
    } else {
      tween(durationMillis = 80)
    },
    label = "hub_four_square_scale",
  )

  // Signature micro-animation when a selected action replaces the 4 squares
  val actionScale = remember { Animatable(1f) }
  val actionRotation = remember { Animatable(0f) }
  val actionBounceY = remember { Animatable(0f) }

  LaunchedEffect(selectedAction, actionAnimTrigger, isExpanded) {
    if (isExpanded || selectedAction == null || actionAnimTrigger <= 0) {
      actionScale.snapTo(1f)
      actionRotation.snapTo(0f)
      actionBounceY.snapTo(0f)
      return@LaunchedEffect
    }
    if (!perf.enablePulseAnimations) {
      actionScale.snapTo(1.16f)
      actionScale.animateTo(1f, tween(90))
      return@LaunchedEffect
    }

    actionScale.snapTo(0.72f)
    actionRotation.snapTo(0f)
    actionBounceY.snapTo(0f)

    when (selectedAction) {
      ComposerHubAction.MEDIA -> {
        launch {
          actionScale.animateTo(1.26f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
          actionScale.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow))
        }
        launch {
          actionRotation.animateTo(-22f, tween(95, easing = FastOutSlowInEasing))
          actionRotation.animateTo(14f, tween(110, easing = FastOutSlowInEasing))
          actionRotation.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium))
        }
      }
      ComposerHubAction.CAMERA -> {
        launch {
          actionScale.animateTo(1.30f, tween(90, easing = FastOutSlowInEasing))
          actionScale.animateTo(0.90f, tween(80))
          actionScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium))
        }
        launch {
          actionRotation.animateTo(-12f, tween(90))
          actionRotation.animateTo(0f, spring(dampingRatio = 0.60f, stiffness = Spring.StiffnessMedium))
        }
      }
      ComposerHubAction.FORMATTING -> {
        launch {
          actionScale.animateTo(1.28f, spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium))
          actionScale.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow))
        }
        launch {
          actionRotation.animateTo(180f, tween(240, easing = FastOutSlowInEasing))
          actionRotation.animateTo(360f, spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow))
          actionRotation.snapTo(0f)
        }
      }
      ComposerHubAction.STICKERS -> {
        launch {
          actionScale.animateTo(1.26f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
          actionScale.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow))
        }
        launch {
          actionBounceY.animateTo(-10f, tween(95, easing = FastOutSlowInEasing))
          actionBounceY.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
        }
        launch {
          actionRotation.animateTo(-14f, tween(80))
          actionRotation.animateTo(14f, tween(95))
          actionRotation.animateTo(0f, spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium))
        }
      }
      ComposerHubAction.GAMES -> {
        launch {
          actionScale.animateTo(1.28f, spring(dampingRatio = 0.44f, stiffness = Spring.StiffnessMedium))
          actionScale.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow))
        }
        launch {
          actionBounceY.animateTo(-9f, tween(90, easing = FastOutSlowInEasing))
          actionBounceY.animateTo(0f, spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium))
        }
        launch {
          actionRotation.animateTo(-18f, tween(85))
          actionRotation.animateTo(16f, tween(95))
          actionRotation.animateTo(0f, spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMedium))
        }
      }
      ComposerHubAction.VOICE -> {
        launch {
          actionScale.animateTo(1.30f, spring(dampingRatio = 0.44f, stiffness = Spring.StiffnessMedium))
          actionScale.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow))
        }
        launch {
          actionBounceY.animateTo(-8f, tween(90, easing = FastOutSlowInEasing))
          actionBounceY.animateTo(0f, spring(dampingRatio = 0.50f, stiffness = Spring.StiffnessMedium))
        }
      }
    }
  }

  val containerColor = when {
    isExpanded -> MaterialTheme.colorScheme.primaryContainer
    selectedAction == ComposerHubAction.FORMATTING && isFormattingOpen -> NovaCyan.copy(alpha = 0.16f)
    selectedAction != null -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
    else -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
  }

  val iconTint = when {
    isExpanded -> MaterialTheme.colorScheme.onPrimaryContainer
    selectedAction == ComposerHubAction.FORMATTING && isFormattingOpen -> NovaCyan
    selectedAction != null -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.onSurfaceVariant
  }

  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
      .size(48.dp)
      .clip(CircleShape)
      .background(containerColor)
      .clickable(
        enabled = enabled,
        interactionSource = interactionSource,
        indication = ripple(bounded = true, radius = 24.dp),
        role = Role.Button,
        onClickLabel = if (isExpanded) "Скрыть меню действий" else "Открыть меню инструментов",
      ) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onToggleExpand()
      }
      .testTag("composer_hub_button"),
  ) {
    val displayAction = if (isExpanded) null else selectedAction
    AnimatedContent(
      targetState = displayAction,
      transitionSpec = {
        (scaleIn(
          initialScale = 0.55f,
          animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        ) + fadeIn(tween(130))) togetherWith (
          scaleOut(
            targetScale = 0.55f,
            animationSpec = tween(durationMillis = 110),
          ) + fadeOut(tween(100))
        )
      },
      label = "composer_hub_center_morph",
    ) { targetAction ->
      if (targetAction == null) {
        FourSquaresGridGlyph(
          color = iconTint,
          accentColor = NovaCyan,
          isExpanded = isExpanded,
          modifier = Modifier
            .size(20.dp)
            .graphicsLayer {
              rotationZ = hubRotation
              scaleX = hubScale
              scaleY = hubScale
            },
        )
      } else {
        Icon(
          imageVector = targetAction.icon,
          contentDescription = targetAction.contentDescriptionRu,
          tint = iconTint,
          modifier = Modifier
            .size(21.dp)
            .graphicsLayer {
              scaleX = actionScale.value
              scaleY = actionScale.value
              rotationZ = actionRotation.value
              translationY = actionBounceY.value
            },
        )
      }
    }
  }
}

@Composable
private fun FourSquaresGridGlyph(
  color: Color,
  accentColor: Color,
  isExpanded: Boolean,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val gap = size.width * 0.16f
    val cellSize = (size.width - gap) / 2f
    val corner = CornerRadius(cellSize * 0.34f, cellSize * 0.34f)
    val squareSize = Size(cellSize, cellSize)

    // Top-left
    drawRoundRect(
      color = color,
      topLeft = Offset(0f, 0f),
      size = squareSize,
      cornerRadius = corner,
    )
    // Top-right (subtle accent dot square when expanded)
    drawRoundRect(
      color = if (isExpanded) accentColor else color.copy(alpha = 0.85f),
      topLeft = Offset(cellSize + gap, 0f),
      size = squareSize,
      cornerRadius = corner,
    )
    // Bottom-left
    drawRoundRect(
      color = color.copy(alpha = 0.85f),
      topLeft = Offset(0f, cellSize + gap),
      size = squareSize,
      cornerRadius = corner,
    )
    // Bottom-right
    drawRoundRect(
      color = if (isExpanded) color else accentColor.copy(alpha = 0.88f),
      topLeft = Offset(cellSize + gap, cellSize + gap),
      size = squareSize,
      cornerRadius = corner,
    )
  }
}

@Composable
fun ComposerHubActionDock(
  visible: Boolean,
  activeAction: ComposerHubAction?,
  isFormattingOpen: Boolean,
  enabled: Boolean,
  onSelectAction: (ComposerHubAction) -> Unit,
  modifier: Modifier = Modifier,
) {
  val perf = LocalNovaPerf.current
  val haptic = LocalHapticFeedback.current

  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(tween(140)) +
      expandVertically(
        expandFrom = Alignment.Bottom,
        animationSpec = if (perf.enablePulseAnimations) {
          spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
        } else {
          tween(110)
        },
      ) +
      scaleIn(initialScale = 0.92f, animationSpec = tween(150)),
    exit = fadeOut(tween(100)) +
      shrinkVertically(shrinkTowards = Alignment.Bottom, animationSpec = tween(110)) +
      scaleOut(targetScale = 0.94f, animationSpec = tween(100)),
    modifier = modifier,
  ) {
    Surface(
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      shape = RoundedCornerShape(22.dp),
      shadowElevation = 6.dp,
      border = BorderStroke(
        width = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
      ),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 4.dp)
        .testTag("composer_hub_dock"),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ComposerHubAction.entries.forEachIndexed { index, action ->
          val isHighlighted = (action == activeAction) ||
            (action == ComposerHubAction.FORMATTING && isFormattingOpen)
          val accentTint = when (action) {
            ComposerHubAction.MEDIA -> MaterialTheme.colorScheme.primary
            ComposerHubAction.CAMERA -> Color(0xFF0EA5E9)
            ComposerHubAction.FORMATTING -> NovaCyan
            ComposerHubAction.STICKERS -> Color(0xFFF59E0B)
            ComposerHubAction.GAMES -> Color(0xFF10B981)
            ComposerHubAction.VOICE -> Color(0xFFEF4444)
          }

          val itemInteraction = remember { MutableInteractionSource() }
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(
                if (isHighlighted) accentTint.copy(alpha = 0.14f) else Color.Transparent,
              )
              .clickable(
                enabled = enabled,
                interactionSource = itemInteraction,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClickLabel = action.contentDescriptionRu,
              ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectAction(action)
              }
              .padding(horizontal = 4.dp, vertical = 6.dp)
              .testTag(action.testTag),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                  if (isHighlighted) accentTint.copy(alpha = 0.20f)
                  else accentTint.copy(alpha = 0.11f),
                ),
            ) {
              Icon(
                imageVector = action.icon,
                contentDescription = action.contentDescriptionRu,
                tint = accentTint,
                modifier = Modifier.size(20.dp),
              )
            }
            Text(
              text = action.shortLabelRu,
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
              fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
              color = if (isHighlighted) accentTint else MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}
