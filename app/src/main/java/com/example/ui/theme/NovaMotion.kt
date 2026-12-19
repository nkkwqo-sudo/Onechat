package com.example.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import com.example.performance.LocalNovaPerf
import com.example.performance.NovaPerfConfig
import kotlinx.coroutines.flow.collectLatest

/**
 * Calibrated Discord-inspired snappy springs and Material 3 motion curves
 * tuned across all screen sizes and SoCs.
 */
object NovaMotion {
  val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
  val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
  val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

  const val ENTER_DURATION_MS = 210
  const val EXIT_DURATION_MS = 140
  const val QUICK_DURATION_MS = 150

  fun microSpring(): SpringSpec<Float> =
    spring(
      dampingRatio = 0.72f,
      stiffness = 620f,
    )

  fun discordPopSpring(): SpringSpec<Float> =
    spring(
      dampingRatio = 0.65f,
      stiffness = 680f,
    )

  fun screenOffsetSpring(): SpringSpec<IntOffset> =
    spring(
      dampingRatio = 0.90f,
      stiffness = 560f,
    )

  fun messageSpring(): SpringSpec<Float> =
    spring(
      dampingRatio = 0.68f,
      stiffness = 430f,
    )

  fun messageItemFadeInSpec(): FiniteAnimationSpec<Float> =
    spring(
      dampingRatio = 0.78f,
      stiffness = 440f,
    )

  fun messageItemFadeOutSpec(): FiniteAnimationSpec<Float> =
    spring(
      dampingRatio = 0.88f,
      stiffness = 500f,
    )

  fun messageItemPlacementSpec(): FiniteAnimationSpec<IntOffset> =
    spring(
      dampingRatio = 0.76f,
      stiffness = 440f,
    )

  fun bubbleContentSizeSpring(): SpringSpec<androidx.compose.ui.unit.IntSize> =
    spring(
      dampingRatio = 0.82f,
      stiffness = 480f,
    )

  fun bubbleSubItemEnter(perf: NovaPerfConfig): EnterTransition =
    if (!perf.enablePulseAnimations) {
      fadeIn(tween(110))
    } else {
      expandVertically(
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 500f),
      ) + fadeIn(
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 480f),
      ) + scaleIn(
        initialScale = 0.88f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 560f),
      )
    }

  fun bubbleSubItemExit(perf: NovaPerfConfig): ExitTransition =
    if (!perf.enablePulseAnimations) {
      fadeOut(tween(90))
    } else {
      shrinkVertically(
        animationSpec = spring(dampingRatio = 0.90f, stiffness = 540f),
      ) + fadeOut(
        animationSpec = spring(dampingRatio = 0.95f, stiffness = 560f),
      ) + scaleOut(
        targetScale = 0.88f,
        animationSpec = spring(dampingRatio = 0.90f, stiffness = 560f),
      )
    }

  fun stickerSpring(): SpringSpec<Float> =
    spring(
      dampingRatio = 0.64f,
      stiffness = 540f,
    )

  fun <T> standardTween(durationMs: Int = ENTER_DURATION_MS): TweenSpec<T> =
    tween(durationMillis = durationMs, easing = EmphasizedDecelerate)

  fun <T> exitTween(durationMs: Int = EXIT_DURATION_MS): TweenSpec<T> =
    tween(durationMillis = durationMs, easing = EmphasizedAccelerate)

  fun lockTransition(perf: NovaPerfConfig): ContentTransform {
    return if (!perf.enablePulseAnimations) {
      fadeIn(tween(140, easing = FastOutSlowInEasing)) togetherWith
        fadeOut(tween(110, easing = EmphasizedAccelerate))
    } else {
      (fadeIn(tween(220, easing = EmphasizedDecelerate)) +
        scaleIn(initialScale = 0.96f, animationSpec = discordPopSpring())) togetherWith
        (fadeOut(tween(160, easing = EmphasizedAccelerate)) +
          scaleOut(targetScale = 1.02f, animationSpec = tween(160, easing = EmphasizedAccelerate)))
    }
  }

  fun rootAuthTransition(perf: NovaPerfConfig): ContentTransform {
    return if (!perf.enablePulseAnimations) {
      fadeIn(tween(140)) togetherWith fadeOut(tween(110))
    } else {
      (fadeIn(tween(220, easing = EmphasizedDecelerate)) +
        scaleIn(initialScale = 0.96f, animationSpec = discordPopSpring())) togetherWith
        (fadeOut(tween(150, easing = EmphasizedAccelerate)) +
          scaleOut(targetScale = 0.985f, animationSpec = tween(150, easing = EmphasizedAccelerate)))
    }
  }

  fun tabTransition(forward: Boolean, perf: NovaPerfConfig): ContentTransform {
    return if (!perf.enablePulseAnimations) {
      fadeIn(tween(120)) togetherWith fadeOut(tween(100))
    } else {
      val dir = if (forward) 1 else -1
      (slideInHorizontally(
        initialOffsetX = { dir * (it / 10) },
        animationSpec = screenOffsetSpring(),
      ) + fadeIn(tween(190, easing = EmphasizedDecelerate)) +
        scaleIn(initialScale = 0.98f, animationSpec = microSpring())) togetherWith
        (slideOutHorizontally(
          targetOffsetX = { -dir * (it / 14) },
          animationSpec = exitTween(130),
        ) + fadeOut(exitTween(120)))
    }
  }

  fun verticalTabTransition(forward: Boolean, perf: NovaPerfConfig): ContentTransform {
    return if (!perf.enablePulseAnimations) {
      fadeIn(tween(120)) togetherWith fadeOut(tween(100))
    } else {
      val dir = if (forward) 1 else -1
      (slideInVertically(
        initialOffsetY = { dir * (it / 12) },
        animationSpec = screenOffsetSpring(),
      ) + fadeIn(tween(190, easing = EmphasizedDecelerate))) togetherWith
        (slideOutVertically(
          targetOffsetY = { -dir * (it / 16) },
          animationSpec = exitTween(130),
        ) + fadeOut(exitTween(120)))
    }
  }

  fun chatPushTransition(enteringChat: Boolean, perf: NovaPerfConfig): ContentTransform {
    return if (!perf.enablePulseAnimations) {
      fadeIn(tween(130)) togetherWith fadeOut(tween(100))
    } else if (enteringChat) {
      (slideInHorizontally(
        initialOffsetX = { it / 3 },
        animationSpec = screenOffsetSpring(),
      ) + fadeIn(tween(200, easing = EmphasizedDecelerate)) +
        scaleIn(initialScale = 0.98f, animationSpec = microSpring())) togetherWith
        (slideOutHorizontally(
          targetOffsetX = { -it / 6 },
          animationSpec = exitTween(160),
        ) + fadeOut(exitTween(140)))
    } else {
      (slideInHorizontally(
        initialOffsetX = { -it / 6 },
        animationSpec = screenOffsetSpring(),
      ) + fadeIn(tween(200, easing = EmphasizedDecelerate))) togetherWith
        (slideOutHorizontally(
          targetOffsetX = { it / 3 },
          animationSpec = exitTween(160),
        ) + fadeOut(exitTween(140)))
    }
  }

  fun modalVerticalTransition(opening: Boolean, perf: NovaPerfConfig): ContentTransform {
    return if (!perf.enablePulseAnimations) {
      fadeIn(tween(130)) togetherWith fadeOut(tween(100))
    } else if (opening) {
      (slideInVertically(
        initialOffsetY = { it / 7 },
        animationSpec = screenOffsetSpring(),
      ) + fadeIn(tween(200, easing = EmphasizedDecelerate)) +
        scaleIn(initialScale = 0.95f, animationSpec = discordPopSpring())) togetherWith
        fadeOut(exitTween(130))
    } else {
      fadeIn(tween(190, easing = EmphasizedDecelerate)) togetherWith
        (slideOutVertically(
          targetOffsetY = { it / 7 },
          animationSpec = exitTween(160),
        ) + fadeOut(exitTween(140)) +
          scaleOut(targetScale = 0.96f, animationSpec = exitTween(140)))
    }
  }

  fun detailPaneTransition(perf: NovaPerfConfig): ContentTransform {
    return if (!perf.enablePulseAnimations) {
      fadeIn(tween(120)) togetherWith fadeOut(tween(100))
    } else {
      (slideInHorizontally(
        initialOffsetX = { it / 8 },
        animationSpec = screenOffsetSpring(),
      ) + fadeIn(tween(190, easing = EmphasizedDecelerate))) togetherWith
        (slideOutHorizontally(
          targetOffsetX = { -it / 12 },
          animationSpec = exitTween(130),
        ) + fadeOut(exitTween(120)))
    }
  }

  fun chipBarEnter(): EnterTransition =
    androidx.compose.animation.expandVertically(
      animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 520f),
    ) + fadeIn(tween(160, easing = EmphasizedDecelerate)) +
      scaleIn(initialScale = 0.96f, animationSpec = microSpring())

  fun chipBarExit(): ExitTransition =
    androidx.compose.animation.shrinkVertically(
      animationSpec = tween(140, easing = EmphasizedAccelerate),
    ) + fadeOut(tween(120, easing = EmphasizedAccelerate)) +
      scaleOut(targetScale = 0.96f, animationSpec = tween(120))

  fun gameTileGlideSpec(): SpringSpec<IntOffset> =
    spring(
      dampingRatio = 0.78f,
      stiffness = 580f,
    )

  fun overshootPopSpring(): SpringSpec<Float> =
    spring(
      dampingRatio = 0.58f,
      stiffness = 620f,
    )

  fun fluidExpandVertically(perf: NovaPerfConfig): EnterTransition =
    if (!perf.enablePulseAnimations) {
      fadeIn(tween(110))
    } else {
      expandVertically(
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 460f),
      ) + fadeIn(tween(180, easing = EmphasizedDecelerate))
    }

  fun fluidShrinkVertically(perf: NovaPerfConfig): ExitTransition =
    if (!perf.enablePulseAnimations) {
      fadeOut(tween(90))
    } else {
      shrinkVertically(
        animationSpec = spring(dampingRatio = 0.92f, stiffness = 520f),
      ) + fadeOut(tween(130, easing = EmphasizedAccelerate))
    }
}

@Composable
fun Modifier.discordPressScale(
  interactionSource: InteractionSource,
  enabled: Boolean = true,
  pressedScale: Float = 0.965f,
): Modifier {
  val perf = LocalNovaPerf.current
  if (!perf.enablePulseAnimations || !enabled) return this
  val scale = remember(interactionSource) { Animatable(1f) }
  LaunchedEffect(interactionSource) {
    interactionSource.interactions.collectLatest { interaction ->
      when (interaction) {
        is PressInteraction.Press -> {
          scale.animateTo(pressedScale, NovaMotion.discordPopSpring())
        }
        is PressInteraction.Release, is PressInteraction.Cancel -> {
          scale.animateTo(1f, NovaMotion.discordPopSpring())
        }
      }
    }
  }
  return this.graphicsLayer {
    val s = scale.value
    scaleX = s
    scaleY = s
  }
}

/**
 * Tactile spring tap feedback for chat message bubbles:
 * - Soft press-in squish (`pressedScale`) on touch down
 * - Snappy overshoot spring rebound on tap / double-tap (`tapPulseKey` increments)
 */
@Composable
fun Modifier.bubbleTapSpring(
  interactionSource: InteractionSource,
  tapPulseKey: Int = 0,
  enabled: Boolean = true,
  pressedScale: Float = 0.955f,
  popPeakScale: Float = 1.032f,
): Modifier {
  val perf = LocalNovaPerf.current
  if (!perf.enablePulseAnimations || !enabled) return this
  val pressScale = remember(interactionSource) { Animatable(1f) }
  val tapPulse = remember { Animatable(1f) }

  LaunchedEffect(interactionSource) {
    interactionSource.interactions.collectLatest { interaction ->
      when (interaction) {
        is PressInteraction.Press -> {
          pressScale.animateTo(
            targetValue = pressedScale,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 640f),
          )
        }
        is PressInteraction.Release -> {
          pressScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.56f, stiffness = 560f),
          )
        }
        is PressInteraction.Cancel -> {
          pressScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.76f, stiffness = 580f),
          )
        }
      }
    }
  }

  LaunchedEffect(tapPulseKey) {
    if (tapPulseKey > 0) {
      tapPulse.snapTo(1f)
      tapPulse.animateTo(
        targetValue = popPeakScale,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 760f),
      )
      tapPulse.animateTo(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 480f),
      )
    }
  }

  return this.graphicsLayer {
    val combined = (pressScale.value * tapPulse.value).coerceIn(0.90f, 1.08f)
    scaleX = combined
    scaleY = combined
  }
}

@Composable
fun Modifier.staggeredReveal(
  index: Int,
  revealKey: Any? = Unit,
  enabled: Boolean = true,
): Modifier {
  val perf = LocalNovaPerf.current
  if (!perf.enablePulseAnimations || !enabled) return this
  val progress = remember(revealKey, index) { Animatable(0f) }
  LaunchedEffect(revealKey, index) {
    val delayMs = (index.coerceIn(0, 8) * 26L)
    if (delayMs > 0L) kotlinx.coroutines.delay(delayMs)
    progress.animateTo(
      targetValue = 1f,
      animationSpec = spring(
        dampingRatio = 0.82f,
        stiffness = 460f,
      ),
    )
  }
  return this.graphicsLayer {
    val t = progress.value.coerceIn(0f, 1.05f)
    alpha = t.coerceIn(0f, 1f)
    val inv = (1f - t).coerceAtLeast(0f)
    translationY = inv * 24f
    val s = 0.955f + 0.045f * t
    scaleX = s
    scaleY = s
  }
}
