package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VisibilityOff
import com.example.data.model.ChatType
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import com.example.data.model.BubbleTailStyle
import com.example.data.model.DecryptedMessage
import com.example.data.model.DirectoryProfile
import com.example.data.model.NovaPollLogic
import com.example.data.model.NovaPollMetadataCodec
import com.example.data.model.UserStatus
import com.example.performance.LocalNovaPerf
import com.example.ui.theme.DiscordBlurple
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaMotion
import com.example.ui.theme.discordPressScale

/**
 * Shared text highlight helper for chat list search and in-chat local search.
 */
internal fun buildHighlightedText(
  text: String,
  query: String,
  highlightBackground: Color,
  highlightTextColor: Color,
): AnnotatedString {
  val trimmed = query.trim()
  if (trimmed.isEmpty()) return AnnotatedString(text)
  return buildAnnotatedString {
    var cursor = 0
    while (cursor < text.length) {
      val idx = text.indexOf(trimmed, startIndex = cursor, ignoreCase = true)
      if (idx < 0) {
        append(text.substring(cursor))
        break
      }
      if (idx > cursor) {
        append(text.substring(cursor, idx))
      }
      withStyle(
        SpanStyle(
          background = highlightBackground,
          color = highlightTextColor,
          fontWeight = FontWeight.Bold,
        ),
      ) {
        append(text.substring(idx, idx + trimmed.length))
      }
      cursor = idx + trimmed.length
    }
  }
}

/**
 * Computes custom chat bubble corner geometry respecting user-selected corner radius and tail style.
 */
fun novaBubbleSurfaceShape(
  isMine: Boolean,
  cornerRadiusDp: Int,
  tailStyle: BubbleTailStyle,
): Shape {
  val outer = cornerRadiusDp.coerceIn(6, 28)
  val cornerSmall = when (tailStyle) {
    BubbleTailStyle.NO_TAIL -> outer
    BubbleTailStyle.TELEGRAM_CURVE -> 4
    BubbleTailStyle.CLASSIC_DROP -> (outer / 4).coerceIn(4, 9)
    BubbleTailStyle.SHARP_CUT -> 2
  }
  return RoundedCornerShape(
    topStart = outer.dp,
    topEnd = outer.dp,
    bottomStart = if (isMine) outer.dp else cornerSmall.dp,
    bottomEnd = if (isMine) cornerSmall.dp else outer.dp,
  )
}

/**
 * Draws an optional Telegram-style curved vector tail along the bottom anchor corner of a chat bubble.
 */
fun Modifier.novaBubbleTailDecoration(
  isMine: Boolean,
  tailStyle: BubbleTailStyle,
  solidColor: Color,
  gradientBrush: Brush? = null,
): Modifier {
  if (tailStyle != BubbleTailStyle.TELEGRAM_CURVE) return this
  return this.drawBehind {
    val tailW = 8.dp.toPx()
    val tailH = 10.dp.toPx()
    val path = Path().apply {
      if (isMine) {
        val baseX = size.width - 2.dp.toPx()
        val tipX = size.width + tailW * 0.58f
        val bottomY = size.height
        moveTo(baseX - 4.dp.toPx(), bottomY)
        quadraticTo(baseX + tailW * 0.35f, bottomY, tipX, bottomY - 1.dp.toPx())
        quadraticTo(baseX + tailW * 0.10f, bottomY - tailH * 0.45f, baseX, bottomY - tailH)
        close()
      } else {
        val baseX = 2.dp.toPx()
        val tipX = -tailW * 0.58f
        val bottomY = size.height
        moveTo(baseX + 4.dp.toPx(), bottomY)
        quadraticTo(baseX - tailW * 0.35f, bottomY, tipX, bottomY - 1.dp.toPx())
        quadraticTo(baseX - tailW * 0.10f, bottomY - tailH * 0.45f, baseX, bottomY - tailH)
        close()
      }
    }
    if (gradientBrush != null) {
      drawPath(path = path, brush = gradientBrush)
    } else {
      drawPath(path = path, color = solidColor)
    }
  }
}

/**
 * Builds a linear gradient brush rotated by user-configured gradient angle in degrees.
 */
fun novaAngledGradientBrush(
  colors: List<Color>,
  angleDeg: Int,
): Brush {
  val rad = (angleDeg.coerceIn(0, 360) * PI / 180.0).toFloat()
  val dx = cos(rad)
  val dy = sin(rad)
  val start = androidx.compose.ui.geometry.Offset(
    x = if (dx >= 0f) 0f else Float.POSITIVE_INFINITY,
    y = if (dy >= 0f) 0f else Float.POSITIVE_INFINITY,
  )
  val end = androidx.compose.ui.geometry.Offset(
    x = if (dx >= 0f) Float.POSITIVE_INFINITY else 0f,
    y = if (dy >= 0f) Float.POSITIVE_INFINITY else 0f,
  )
  return Brush.linearGradient(colors = colors, start = start, end = end)
}

/**
 * Interactive animated voice waveform bars that ripple organically while audio is playing
 * and support tap / horizontal scrub seek.
 */
@Composable
fun VoiceInteractiveWaveform(
  messageId: String,
  bars: List<Int>,
  isMine: Boolean,
  isActive: Boolean,
  isPlaying: Boolean,
  progress: Float,
  onSeekPlayback: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val perf = LocalNovaPerf.current
  val animateWave = isPlaying && perf.enablePulseAnimations
  val wavePhase = if (animateWave) {
    val pulseTransition = rememberInfiniteTransition(label = "voice_wave_$messageId")
    val phase by pulseTransition.animateFloat(
      initialValue = 0f,
      targetValue = (2.0 * PI).toFloat(),
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 900, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "voice_wave_phase",
    )
    phase
  } else {
    0f
  }

  val clampedProgress = progress.coerceIn(0f, 1f)
  val dotColor = if (isMine) Color.White else NovaCyan

  androidx.compose.foundation.layout.BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .height(30.dp)
      .pointerInput(messageId) {
        detectTapGestures { offset ->
          val frac = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
          onSeekPlayback(frac)
        }
      }
      .pointerInput(messageId) {
        detectHorizontalDragGestures { change, _ ->
          change.consume()
          val frac = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
          onSeekPlayback(frac)
        }
      }
      .testTag("voice_waveform_$messageId"),
    contentAlignment = Alignment.CenterStart,
  ) {
    val activeIdx = (clampedProgress * bars.size).toInt().coerceIn(0, (bars.size - 1).coerceAtLeast(0))
    Row(
      modifier = Modifier.fillMaxSize(),
      horizontalArrangement = Arrangement.spacedBy(2.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      bars.forEachIndexed { idx, amp ->
        val barFraction = idx.toFloat() / bars.size.coerceAtLeast(1).toFloat()
        val filled = barFraction <= clampedProgress
        val waveBoost = if (animateWave) {
          val dist = kotlin.math.abs(idx - activeIdx)
          val proximity = if (dist <= 3) 1.25f else 0.7f
          (1f + 0.28f * proximity * sin(wavePhase + idx * 0.55f)).coerceIn(0.65f, 1.38f)
        } else {
          1f
        }
        val isPlayheadBar = isPlaying && idx == activeIdx
        val targetHeightDp = ((amp.coerceIn(14, 100) / 100f) * 26f * waveBoost).coerceIn(4f, 28f)
        Box(
          modifier = Modifier
            .weight(1f)
            .height(targetHeightDp.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(
              when {
                isPlayheadBar && isMine -> Color.White
                isPlayheadBar -> NovaCyan
                filled && isMine -> Color.White
                filled -> MaterialTheme.colorScheme.primary
                isMine -> Color.White.copy(alpha = 0.36f)
                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
              },
            ),
        )
      }
    }

    if (isActive || clampedProgress > 0f) {
      val dotSize = 10.dp
      val travelWidth = (maxWidth - dotSize).coerceAtLeast(0.dp)
      Box(
        modifier = Modifier
          .align(Alignment.CenterStart)
          .padding(start = travelWidth * clampedProgress)
          .size(dotSize)
          .clip(androidx.compose.foundation.shape.CircleShape)
          .background(dotColor),
      )
    }
  }
}

/**
 * Fluid RenderThread-only message entrance & exit animation with spring physics
 * tuned across all CPU tiers. Directional origin/slide matches incoming vs outgoing side.
 */
@Composable
fun AnimatedMessageReveal(
  messageId: String,
  isMine: Boolean,
  animateEnter: Boolean,
  visible: Boolean = true,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val perf = LocalNovaPerf.current
  val progress = remember(messageId) { Animatable(if (animateEnter) 0f else 1f) }

  LaunchedEffect(messageId, animateEnter) {
    if (animateEnter && progress.value < 1f) {
      if (perf.enablePulseAnimations) {
        progress.animateTo(
          targetValue = 1f,
          animationSpec = NovaMotion.messageSpring(),
        )
      } else {
        progress.animateTo(
          targetValue = 1f,
          animationSpec = tween(durationMillis = 120, easing = NovaMotion.EmphasizedDecelerate),
        )
      }
    }
  }

  AnimatedVisibility(
    visible = visible,
    exit = if (perf.enablePulseAnimations) {
      shrinkVertically(animationSpec = spring(dampingRatio = 0.85f, stiffness = 460f)) +
        slideOutHorizontally(
          targetOffsetX = { w -> if (isMine) w / 4 else -w / 4 },
          animationSpec = spring(dampingRatio = 0.85f, stiffness = 480f),
        ) +
        fadeOut(tween(150, easing = NovaMotion.EmphasizedAccelerate))
    } else {
      fadeOut(tween(110))
    },
    modifier = modifier,
  ) {
    Box(
      modifier = Modifier.graphicsLayer {
        val t = progress.value
        alpha = t.coerceIn(0f, 1f)
        if (t < 0.999f || t > 1.001f) {
          val inv = 1f - t
          if (perf.enablePulseAnimations) {
            transformOrigin = TransformOrigin(if (isMine) 0.94f else 0.06f, 0.90f)
            val scale = (0.86f + 0.14f * t).coerceIn(0.84f, 1.05f)
            scaleX = scale
            scaleY = scale
            translationX = inv * if (isMine) 48f else -48f
            translationY = inv * 26f
          } else {
            translationY = inv * 8f
          }
        }
      },
    ) {
      content()
    }
  }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun PollMessageBubbleContent(
  message: DecryptedMessage,
  currentUserId: String,
  isMine: Boolean,
  textColor: Color,
  onVoteOption: (Int) -> Unit,
  onLongPress: (() -> Unit)? = null,
  searchQuery: String = "",
  onRetractVote: () -> Unit = {},
  canManagePoll: Boolean = false,
  onToggleClosed: () -> Unit = {},
  onShowResults: () -> Unit = {},
) {
  val msg = message.raw
  val pollMeta = remember(message.text) { NovaPollMetadataCodec.decode(message.text) }
  val questionText = remember(message.text, msg.pollQuestion) {
    NovaPollMetadataCodec.displayQuestion(message.text, msg.pollQuestion)
  }
  val totalVotes = msg.totalPollVotes()
  val hasVoted = remember(msg.pollVotes, currentUserId) {
    NovaPollLogic.hasUserVoted(msg.pollVotes, currentUserId)
  }
  val winningIndices = remember(msg.pollVotes, msg.pollOptions.size, pollMeta.isClosed) {
    if (pollMeta.isClosed && totalVotes > 0) {
      NovaPollLogic.winningOptionIndices(msg.pollVotes, msg.pollOptions.size)
    } else {
      emptySet()
    }
  }
  val revealQuizResults = pollMeta.isQuiz && (hasVoted || pollMeta.isClosed)
  val canTapOptions = !pollMeta.isClosed && !(pollMeta.isQuiz && hasVoted)

  val perf = LocalNovaPerf.current
  val highlightBg = if (isMine) Color.White.copy(alpha = 0.28f) else NovaCyan.copy(alpha = 0.28f)
  val highlightFg = if (isMine) Color.White else MaterialTheme.colorScheme.primary
  val correctGreen = Color(0xFF10B981)
  val wrongRed = Color(0xFFEF4444)
  val winnerAmber = Color(0xFFF59E0B)

  Column(
    modifier = Modifier
      .widthIn(min = 232.dp, max = 296.dp)
      .animateContentSize(animationSpec = NovaMotion.bubbleContentSizeSpring())
      .testTag("poll_bubble_${msg.id}"),
    verticalArrangement = Arrangement.spacedBy(7.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Icon(
        imageVector = if (pollMeta.isQuiz) Icons.Filled.Quiz else Icons.Filled.Poll,
        contentDescription = if (pollMeta.isQuiz) "Викторина" else "Опрос",
        tint = if (isMine) Color.White else NovaCyan,
        modifier = Modifier.size(16.dp),
      )
      val modeLabel = buildString {
        append(if (pollMeta.isQuiz) "Викторина" else "Опрос")
        if (pollMeta.isAnonymous) {
          append(" • Анонимно")
        } else if (msg.pollMultipleChoice && !pollMeta.isQuiz) {
          append(" • Несколько ответов")
        }
      }
      Text(
        text = modeLabel,
        style = MaterialTheme.typography.labelSmall,
        color = if (isMine) Color.White.copy(alpha = 0.88f) else MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      if (pollMeta.isClosed) {
        Surface(
          color = if (isMine) Color.White.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHighest,
          shape = RoundedCornerShape(50),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = null,
              tint = if (isMine) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(11.dp),
            )
            Text(
              text = "Завершён",
              style = MaterialTheme.typography.labelSmall,
              color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }

    Text(
      text = buildHighlightedText(
        questionText,
        searchQuery,
        highlightBg,
        highlightFg,
      ),
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.SemiBold,
      color = textColor,
    )

    msg.pollOptions.forEachIndexed { idx, optionText ->
      val count = msg.optionVoteCount(idx)
      val pct = if (totalVotes > 0) (count * 100) / totalVotes else 0
      val showBarProgress = totalVotes > 0 && (!pollMeta.isQuiz || revealQuizResults)
      val targetFraction = if (showBarProgress) count.toFloat() / totalVotes.toFloat() else 0f
      val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = if (perf.enablePulseAnimations) NovaMotion.microSpring() else tween(110),
        label = "poll_bar_${msg.id}_$idx",
      )
      val selected = msg.hasUserVotedOption(currentUserId, idx)
      val isQuizCorrect = revealQuizResults && idx == pollMeta.quizCorrectIndex
      val isQuizWrongSelected = revealQuizResults && selected && idx != pollMeta.quizCorrectIndex
      val isClosedWinner = pollMeta.isClosed && !pollMeta.isQuiz && idx in winningIndices
      val optionInteraction = remember(msg.id, idx) { MutableInteractionSource() }

      val borderColor = when {
        isQuizCorrect -> correctGreen
        isQuizWrongSelected -> wrongRed
        isClosedWinner -> winnerAmber
        selected -> if (isMine) Color.White else DiscordBlurple
        else -> if (isMine) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
      }
      val barColor = when {
        isQuizCorrect -> correctGreen.copy(alpha = if (isMine) 0.34f else 0.24f)
        isQuizWrongSelected -> wrongRed.copy(alpha = if (isMine) 0.30f else 0.20f)
        isClosedWinner -> winnerAmber.copy(alpha = if (isMine) 0.30f else 0.22f)
        isMine -> Color.White.copy(alpha = 0.22f)
        else -> DiscordBlurple.copy(alpha = 0.22f)
      }
      val iconVector = when {
        isQuizCorrect -> Icons.Filled.CheckCircle
        isQuizWrongSelected -> Icons.Filled.Cancel
        selected -> Icons.Filled.CheckCircle
        else -> Icons.Filled.RadioButtonUnchecked
      }
      val iconTint = when {
        isQuizCorrect -> if (isMine) Color(0xFF6EE7B7) else correctGreen
        isQuizWrongSelected -> if (isMine) Color(0xFFFCA5A5) else wrongRed
        selected -> if (isMine) Color.White else NovaCyan
        else -> textColor.copy(alpha = 0.55f)
      }

      Surface(
        color = if (isMine) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerHighest,
        border = BorderStroke(
          width = if (selected || isQuizCorrect || isClosedWinner) 1.5.dp else 0.75.dp,
          color = borderColor,
        ),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
          .fillMaxWidth()
          .discordPressScale(optionInteraction, pressedScale = if (canTapOptions) 0.975f else 1f)
          .clip(RoundedCornerShape(10.dp))
          .combinedClickable(
            interactionSource = optionInteraction,
            indication = androidx.compose.foundation.LocalIndication.current,
            onClick = { if (canTapOptions) onVoteOption(idx) },
            onLongClick = onLongPress,
          )
          .testTag("poll_option_${msg.id}_$idx"),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
              if (animatedFraction > 0.01f) {
                drawRect(
                  color = barColor,
                  size = Size(width = size.width * animatedFraction.coerceIn(0f, 1f), height = size.height),
                )
              }
            }
            .padding(horizontal = 10.dp, vertical = 9.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = iconVector,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = buildHighlightedText(optionText, searchQuery, highlightBg, highlightFg),
            style = MaterialTheme.typography.bodyMedium,
            color = textColor,
            fontWeight = if (selected || isQuizCorrect || isClosedWinner) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          if (isClosedWinner) {
            Icon(
              imageVector = Icons.Filled.EmojiEvents,
              contentDescription = "Лидер опроса",
              tint = if (isMine) Color(0xFFFDE68A) else winnerAmber,
              modifier = Modifier.size(15.dp),
            )
          }
          if (showBarProgress) {
            Text(
              text = "$pct% ($count)",
              style = MaterialTheme.typography.labelSmall,
              color = if (isMine) Color.White.copy(alpha = 0.92f) else textColor.copy(alpha = 0.85f),
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }

    if (revealQuizResults && pollMeta.quizExplanation.isNotBlank()) {
      Surface(
        color = if (isMine) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("poll_quiz_explanation_${msg.id}"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Info,
            contentDescription = null,
            tint = if (isMine) Color.White.copy(alpha = 0.85f) else NovaCyan,
            modifier = Modifier
              .padding(top = 1.dp)
              .size(14.dp),
          )
          Text(
            text = pollMeta.quizExplanation,
            style = MaterialTheme.typography.labelSmall,
            color = if (isMine) Color.White.copy(alpha = 0.9f) else textColor.copy(alpha = 0.85f),
          )
        }
      }
    }

    val footerText = when {
      pollMeta.isClosed && totalVotes == 0 -> "Голосование закрыто • нет голосов"
      pollMeta.isClosed -> "Голосование закрыто • Всего голосов: $totalVotes"
      pollMeta.isQuiz && !hasVoted -> "Выберите правильный ответ"
      totalVotes == 0 -> "Нажмите на вариант, чтобы проголосовать"
      else -> "Всего голосов: $totalVotes"
    }
    Text(
      text = footerText,
      style = MaterialTheme.typography.labelSmall,
      color = if (isMine) Color.White.copy(alpha = 0.78f) else textColor.copy(alpha = 0.72f),
    )

    val canShowResultsBtn = !pollMeta.isAnonymous && totalVotes > 0 && (!pollMeta.isQuiz || revealQuizResults)
    val canRetract = !pollMeta.isClosed && !pollMeta.isQuiz && hasVoted
    if (canRetract || canShowResultsBtn || canManagePoll) {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        if (canRetract) {
          PollFooterActionChip(
            label = "Отменить голос",
            icon = Icons.Filled.Refresh,
            isMine = isMine,
            onClick = onRetractVote,
            testTag = "poll_retract_vote_${msg.id}",
          )
        }
        if (canShowResultsBtn) {
          PollFooterActionChip(
            label = "Участники • $totalVotes",
            icon = Icons.Filled.People,
            isMine = isMine,
            onClick = onShowResults,
            testTag = "poll_results_button_${msg.id}",
          )
        }
        if (canManagePoll) {
          PollFooterActionChip(
            label = if (pollMeta.isClosed) "Открыть" else "Завершить",
            icon = if (pollMeta.isClosed) Icons.Filled.LockOpen else Icons.Filled.Lock,
            isMine = isMine,
            onClick = onToggleClosed,
            testTag = "poll_toggle_closed_${msg.id}",
          )
        }
      }
    }
  }
}

@Composable
private fun PollFooterActionChip(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  isMine: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    color = if (isMine) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
    shape = RoundedCornerShape(50),
    modifier = Modifier
      .heightIn(min = 34.dp)
      .clip(RoundedCornerShape(50))
      .clickable(onClick = onClick)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PollResultsSheet(
  message: DecryptedMessage,
  currentUserId: String,
  directoryUsers: List<DirectoryProfile>,
  onDismiss: () -> Unit,
) {
  val msg = message.raw
  val pollMeta = remember(message.text) { NovaPollMetadataCodec.decode(message.text) }
  val questionText = remember(message.text, msg.pollQuestion) {
    NovaPollMetadataCodec.displayQuestion(message.text, msg.pollQuestion)
  }
  val totalVotes = msg.totalPollVotes()
  val peerByUid = remember(directoryUsers) { directoryUsers.associateBy { it.userId } }
  val winners = remember(msg.pollVotes, msg.pollOptions.size, pollMeta.isClosed) {
    if (pollMeta.isClosed && totalVotes > 0) {
      NovaPollLogic.winningOptionIndices(msg.pollVotes, msg.pollOptions.size)
    } else {
      emptySet()
    }
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 10.dp)
      .testTag("poll_results_sheet"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = if (pollMeta.isQuiz) Icons.Filled.Quiz else Icons.Filled.Poll,
        contentDescription = null,
        tint = NovaCyan,
      )
      Text(
        text = if (pollMeta.isQuiz) "Результаты викторины" else "Результаты опроса",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.weight(1f),
      )
      TextButton(onClick = onDismiss) { Text("Закрыть") }
    }

    Text(
      text = questionText,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.SemiBold,
    )

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(50),
      ) {
        Text(
          text = "Всего голосов: $totalVotes",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
      }
      if (pollMeta.isClosed) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text = "Опрос завершён",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
      if (pollMeta.isAnonymous) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          shape = RoundedCornerShape(50),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(Icons.Filled.VisibilityOff, contentDescription = null, modifier = Modifier.size(14.dp))
            Text(
              text = "Анонимное голосование",
              style = MaterialTheme.typography.labelMedium,
            )
          }
        }
      }
    }

    HorizontalDivider()

    msg.pollOptions.forEachIndexed { idx, opt ->
      val voterIds = msg.pollVotes[idx.toString()].orEmpty().distinct()
      val count = voterIds.size
      val pct = if (totalVotes > 0) (count * 100) / totalVotes else 0
      val isCorrect = pollMeta.isQuiz && idx == pollMeta.quizCorrectIndex
      val isWinner = !pollMeta.isQuiz && idx in winners

      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
          width = if (isCorrect || isWinner) 1.5.dp else 1.dp,
          color = when {
            isCorrect -> Color(0xFF10B981)
            isWinner -> Color(0xFFF59E0B)
            else -> MaterialTheme.colorScheme.outlineVariant
          },
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (isCorrect) {
              Icon(
                Icons.Filled.CheckCircle,
                contentDescription = "Правильный ответ",
                tint = Color(0xFF10B981),
                modifier = Modifier.size(18.dp),
              )
            } else if (isWinner) {
              Icon(
                Icons.Filled.EmojiEvents,
                contentDescription = "Лидер",
                tint = Color(0xFFF59E0B),
                modifier = Modifier.size(18.dp),
              )
            }
            Text(
              text = opt,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = "$pct% ($count)",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          LinearProgressIndicator(
            progress = { if (totalVotes > 0) count.toFloat() / totalVotes.toFloat() else 0f },
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(RoundedCornerShape(50)),
            color = when {
              isCorrect -> Color(0xFF10B981)
              isWinner -> Color(0xFFF59E0B)
              else -> NovaCyan
            },
          )
          if (!pollMeta.isAnonymous && voterIds.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              voterIds.forEach { voterUid ->
                val profile = peerByUid[voterUid]
                val displayName = when {
                  voterUid == currentUserId -> "Вы" + (profile?.displayName?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty())
                  profile != null && profile.displayName.isNotBlank() -> profile.displayName
                  else -> "Участник ${voterUid.take(6)}"
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  NovaAvatar(
                    displayName = displayName,
                    avatarUrl = profile?.avatarUrl.orEmpty(),
                    avatarPreset = profile?.avatarPreset ?: "nova_cyan",
                    status = profile?.parsedStatus ?: UserStatus.ONLINE,
                    showStatusBadge = false,
                    size = 28.dp,
                  )
                  val subtitleHandle = profile?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }
                    ?: profile?.novaId?.takeIf { it.isNotBlank() }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = displayName,
                      style = MaterialTheme.typography.bodySmall,
                      fontWeight = FontWeight.Medium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitleHandle.isNullOrBlank()) {
                      Text(
                        text = subtitleHandle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
              }
            }
          } else if (!pollMeta.isAnonymous) {
            Text(
              text = "Пока нет голосов",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(14.dp))
  }
}

data class PollQuickTemplate(
  val id: String,
  val labelRu: String,
  val question: String,
  val options: List<String>,
  val allowMultiple: Boolean = false,
  val isAnonymous: Boolean = false,
  val scope: PollTemplateScope = PollTemplateScope.ALL,
  val quizCorrectIndex: Int = -1,
  val quizExplanation: String = "",
  val isCustom: Boolean = false,
)

val DefaultPollQuickTemplates: List<PollQuickTemplate> = listOf(
  PollQuickTemplate(
    id = "meeting",
    labelRu = "Встреча",
    question = "Когда удобнее встретиться?",
    options = listOf("Сегодня вечером", "Завтра днём", "На выходных", "Онлайн в звонке"),
    allowMultiple = true,
    scope = PollTemplateScope.GROUP,
  ),
  PollQuickTemplate(
    id = "food",
    labelRu = "Еда",
    question = "Что закажем поесть?",
    options = listOf("Пицца", "Суши / роллы", "Бургеры", "Домашняя кухня"),
    allowMultiple = true,
    scope = PollTemplateScope.GROUP,
  ),
  PollQuickTemplate(
    id = "yes_no",
    labelRu = "Да / Нет",
    question = "Поддерживаете идею?",
    options = listOf("Да, за!", "Нет", "Нужно обсудить"),
    scope = PollTemplateScope.ALL,
  ),
  PollQuickTemplate(
    id = "movie",
    labelRu = "Кино",
    question = "Какой жанр посмотрим?",
    options = listOf("Комедия", "Фантастика", "Триллер", "Документалка"),
    scope = PollTemplateScope.GROUP,
  ),
  PollQuickTemplate(
    id = "rating",
    labelRu = "Оценка 1–5",
    question = "Как оцениваете результат?",
    options = listOf("5 — Отлично", "4 — Хорошо", "3 — Нормально", "2 — Слабо", "1 — Плохо"),
    isAnonymous = true,
    scope = PollTemplateScope.CHANNEL,
  ),
)

@Composable
fun CreatePollDialog(
  onDismiss: () -> Unit,
  onCreatePoll: (
    question: String,
    options: List<String>,
    allowMultiple: Boolean,
    isAnonymous: Boolean,
    quizCorrectIndex: Int,
    quizExplanation: String,
  ) -> Unit,
  chatType: ChatType = ChatType.DIRECT,
  initialTemplate: PollQuickTemplate? = null,
  customTemplates: List<PollQuickTemplate> = emptyList(),
  onSaveCustomTemplate: ((PollQuickTemplate) -> Unit)? = null,
) {
  var selectedTemplateScope by remember(chatType) {
    mutableStateOf(defaultPollTemplateScopeFor(chatType))
  }
  var question by remember(initialTemplate?.id) { mutableStateOf(initialTemplate?.question.orEmpty()) }
  var allowMultiple by remember(initialTemplate?.id) { mutableStateOf(initialTemplate?.allowMultiple ?: false) }
  var isAnonymous by remember(initialTemplate?.id) { mutableStateOf(initialTemplate?.isAnonymous ?: false) }
  var isQuizMode by remember(initialTemplate?.id) {
    mutableStateOf((initialTemplate?.quizCorrectIndex ?: -1) >= 0)
  }
  var quizCorrectRawIndex by remember(initialTemplate?.id) {
    mutableIntStateOf((initialTemplate?.quizCorrectIndex ?: 0).coerceAtLeast(0))
  }
  var quizExplanation by remember(initialTemplate?.id) {
    mutableStateOf(initialTemplate?.quizExplanation.orEmpty())
  }
  var savedTemplateFeedback by remember { mutableStateOf(false) }
  val options = remember(initialTemplate?.id) {
    mutableStateListOf<String>().apply {
      val seed = initialTemplate?.options.orEmpty()
      if (seed.size >= 2) {
        addAll(seed.take(10))
      } else {
        add("")
        add("")
      }
    }
  }
  val visibleTemplates = remember(selectedTemplateScope, customTemplates) {
    pollTemplatesForScope(selectedTemplateScope, customTemplates)
  }

  val nonBlankIndexed = options.mapIndexedNotNull { idx, raw ->
    val trimmed = raw.trim()
    if (trimmed.isNotEmpty()) idx to trimmed else null
  }
  val validOptions = nonBlankIndexed.map { it.second }.distinctBy { it.lowercase() }
  val hasDuplicates = nonBlankIndexed.size != validOptions.size
  val resolvedQuizIndex = remember(isQuizMode, quizCorrectRawIndex, nonBlankIndexed, validOptions) {
    if (!isQuizMode) {
      -1
    } else {
      val selectedText = nonBlankIndexed.firstOrNull { it.first == quizCorrectRawIndex }?.second
      if (selectedText != null) {
        validOptions.indexOfFirst { it.equals(selectedText, ignoreCase = true) }
      } else {
        -1
      }
    }
  }
  val canCreate =
    question.isNotBlank() &&
      validOptions.size >= 2 &&
      !hasDuplicates &&
      (!isQuizMode || resolvedQuizIndex in validOptions.indices)

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = if (isQuizMode) Icons.Filled.Quiz else Icons.Filled.Poll,
        contentDescription = null,
        tint = NovaCyan,
      )
    },
    title = { Text(if (isQuizMode) "Создать викторину" else "Создать опрос") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = when (chatType) {
              ChatType.GROUP -> "Шаблоны для группы"
              ChatType.CHANNEL -> "Шаблоны для канала"
              else -> "Быстрые шаблоны"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
          )
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("poll_template_scope_row"),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          val scopeChoices = buildList {
            add(PollTemplateScope.GROUP)
            add(PollTemplateScope.CHANNEL)
            if (customTemplates.isNotEmpty()) add(PollTemplateScope.CUSTOM)
            add(PollTemplateScope.ALL)
          }
          scopeChoices.forEach { scope ->
            FilterChip(
              selected = selectedTemplateScope == scope,
              onClick = { selectedTemplateScope = scope },
              label = { Text(scope.labelRu, maxLines = 1) },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("poll_scope_${scope.name}"),
            )
          }
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("poll_templates_row"),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          visibleTemplates.forEach { tpl ->
            FilterChip(
              selected = question == tpl.question,
              onClick = {
                question = tpl.question
                options.clear()
                options.addAll(tpl.options)
                allowMultiple = tpl.allowMultiple
                isAnonymous = tpl.isAnonymous
                isQuizMode = tpl.quizCorrectIndex >= 0
                quizCorrectRawIndex = tpl.quizCorrectIndex.coerceAtLeast(0)
                quizExplanation = tpl.quizExplanation
                savedTemplateFeedback = false
              },
              label = { Text(tpl.labelRu, maxLines = 1) },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("poll_template_${tpl.id}"),
            )
          }
        }

        OutlinedTextField(
          value = question,
          onValueChange = { question = it.take(240) },
          label = { Text("Вопрос опроса") },
          maxLines = 2,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("poll_question_input"),
        )

        if (isQuizMode) {
          Text(
            text = "Отметьте правильный вариант ответа:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )
        }

        options.forEachIndexed { index, value ->
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            if (isQuizMode) {
              val isPicked = quizCorrectRawIndex == index
              IconButton(
                onClick = { quizCorrectRawIndex = index },
                modifier = Modifier.testTag("poll_quiz_correct_$index"),
              ) {
                Icon(
                  imageVector = if (isPicked) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                  contentDescription = "Правильный ответ ${index + 1}",
                  tint = if (isPicked) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            OutlinedTextField(
              value = value,
              onValueChange = { next -> options[index] = next.take(80) },
              label = { Text("Вариант ${index + 1}") },
              singleLine = true,
              modifier = Modifier
                .weight(1f)
                .testTag("poll_option_input_$index"),
            )
            if (options.size > 2) {
              IconButton(
                onClick = {
                  options.removeAt(index)
                  if (quizCorrectRawIndex == index) {
                    quizCorrectRawIndex = 0
                  } else if (quizCorrectRawIndex > index) {
                    quizCorrectRawIndex -= 1
                  }
                },
              ) {
                Icon(Icons.Filled.Close, contentDescription = "Убрать вариант")
              }
            }
          }
        }

        if (hasDuplicates) {
          Text(
            text = "Варианты ответа не должны повторяться",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
          )
        } else if (question.isNotBlank() && validOptions.size < 2) {
          Text(
            text = "Укажите минимум 2 непустых варианта",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else if (isQuizMode && validOptions.size >= 2 && resolvedQuizIndex !in validOptions.indices) {
          Text(
            text = "Выберите непустой правильный ответ для викторины",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
          )
        }

        if (options.size < 10) {
          TextButton(
            onClick = { options.add("") },
            modifier = Modifier.testTag("poll_add_option_button"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Добавить вариант (${options.size}/10)")
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Анонимное голосование",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          Switch(
            checked = isAnonymous,
            onCheckedChange = { isAnonymous = it },
            modifier = Modifier.testTag("poll_anonymous_switch"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Несколько вариантов ответа",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          Switch(
            checked = allowMultiple && !isQuizMode,
            enabled = !isQuizMode,
            onCheckedChange = { allowMultiple = it },
            modifier = Modifier.testTag("poll_multiple_switch"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Режим викторины (правильный ответ)",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          Switch(
            checked = isQuizMode,
            onCheckedChange = { enabled ->
              isQuizMode = enabled
              if (enabled) {
                allowMultiple = false
                if (quizCorrectRawIndex !in options.indices) {
                  quizCorrectRawIndex = 0
                }
              }
            },
            modifier = Modifier.testTag("poll_quiz_switch"),
          )
        }

        if (isQuizMode) {
          OutlinedTextField(
            value = quizExplanation,
            onValueChange = { quizExplanation = it.take(160) },
            label = { Text("Пояснение ответа (необязательно)") },
            maxLines = 2,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("poll_quiz_explanation_input"),
          )
        }

        if (onSaveCustomTemplate != null) {
          TextButton(
            onClick = {
              val trimmedQuestion = question.trim()
              if (trimmedQuestion.isNotEmpty() && validOptions.size >= 2) {
                onSaveCustomTemplate(
                  PollQuickTemplate(
                    id = "custom_${System.currentTimeMillis()}",
                    labelRu = trimmedQuestion.take(18),
                    question = trimmedQuestion,
                    options = validOptions.take(10),
                    allowMultiple = allowMultiple && !isQuizMode,
                    isAnonymous = isAnonymous,
                    scope = defaultPollTemplateScopeFor(chatType),
                    quizCorrectIndex = if (isQuizMode) resolvedQuizIndex else -1,
                    quizExplanation = if (isQuizMode) quizExplanation.trim() else "",
                    isCustom = true,
                  ),
                )
                savedTemplateFeedback = true
              }
            },
            enabled = canCreate,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("poll_save_template_button"),
          ) {
            Icon(
              imageVector = if (savedTemplateFeedback) Icons.Filled.CheckCircle else Icons.Filled.BookmarkAdd,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (savedTemplateFeedback) "Шаблон сохранён" else "Сохранить как шаблон")
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onCreatePoll(
            question.trim(),
            validOptions,
            allowMultiple && !isQuizMode,
            isAnonymous,
            if (isQuizMode) resolvedQuizIndex else -1,
            if (isQuizMode) quizExplanation.trim() else "",
          )
          onDismiss()
        },
        enabled = canCreate,
        modifier = Modifier.testTag("poll_submit_button"),
      ) {
        Text("Опубликовать")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Отмена") }
    },
  )
}
