package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.performance.LocalNovaPerf
import java.text.BreakIterator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

enum class EmojiAnimationBehavior {
  HEARTBEAT,
  FLAME_FLICKER,
  LAUGH_SHAKE,
  FLOAT_GLIDE,
  SPIN_SPARKLE,
  BOUNCE_POP,
}

object NovaEmojiParser {
  private val HEART_EMOJIS = setOf(
    "❤️", "❤", "💖", "💗", "💓", "💞", "💕", "💘", "💝", "❤️‍🔥", "❤️‍🩹",
    "💜", "💙", "💚", "🧡", "💛", "🖤", "🤍", "🤎", "🩵", "🩷", "🩶",
    "🫶", "🥰", "😍", "😘", "🫂", "🌹", "💐", "🥹",
  )
  private val FLAME_EMOJIS = setOf("🔥", "⚡", "💥", "☄️", "☀️", "☀", "🌋", "🧨", "🌶️", "🥊", "🏎️", "⚔️", "💣", "🎇", "🎆")
  private val LAUGH_EMOJIS = setOf("😂", "🤣", "🤡", "🥳", "🤯", "😮", "🤪", "😝", "😜", "😭", "😡", "🤬", "💀", "😁", "😅", "🤑", "🤠", "🫨", "😱")
  private val FLOAT_EMOJIS = setOf("🚀", "🛸", "👻", "🌙", "💸", "🎈", "🦋", "☁️", "🌈", "🪐", "🕊️", "🌌", "🐬", "🦩", "🫧", "🌊", "✈️", "⛵", "🎵", "🎶")
  private val SPIN_EMOJIS = setOf("✨", "🌟", "⭐", "🪩", "👑", "💎", "🏆", "💫", "🌸", "🌺", "🌻", "🎯", "🎲", "🔮", "🪄", "🥇", "🌀", "❄️", "🎧")

  fun classifyBehavior(emojiCluster: String): EmojiAnimationBehavior {
    val clean = emojiCluster.trim()
    return when {
      clean in HEART_EMOJIS || clean.contains("❤️") || clean.contains("💖") -> EmojiAnimationBehavior.HEARTBEAT
      clean in FLAME_EMOJIS || clean.contains("🔥") || clean.contains("⚡") -> EmojiAnimationBehavior.FLAME_FLICKER
      clean in LAUGH_EMOJIS -> EmojiAnimationBehavior.LAUGH_SHAKE
      clean in FLOAT_EMOJIS -> EmojiAnimationBehavior.FLOAT_GLIDE
      clean in SPIN_EMOJIS -> EmojiAnimationBehavior.SPIN_SPARKLE
      else -> EmojiAnimationBehavior.BOUNCE_POP
    }
  }

  fun extractPureEmojis(text: String, maxCount: Int = 3): List<String> {
    val trimmed = text.trim()
    if (trimmed.isEmpty() || trimmed.length > 48) return emptyList()
    val clusters = splitGraphemeClusters(trimmed)
    if (clusters.isEmpty() || clusters.size > maxCount) return emptyList()
    val result = ArrayList<String>(clusters.size)
    for (cluster in clusters) {
      if (cluster.isBlank()) continue
      if (!isEmojiCluster(cluster)) return emptyList()
      result.add(cluster)
      if (result.size > maxCount) return emptyList()
    }
    return result
  }

  fun isPureEmojiMessage(text: String, maxCount: Int = 3): Boolean =
    extractPureEmojis(text, maxCount = maxCount).isNotEmpty()

  private fun splitGraphemeClusters(input: String): List<String> {
    val iterator = BreakIterator.getCharacterInstance()
    iterator.setText(input)
    val list = mutableListOf<String>()
    var start = iterator.first()
    var end = iterator.next()
    while (end != BreakIterator.DONE) {
      val token = input.substring(start, end)
      if (token.isNotBlank()) {
        list.add(token)
      }
      start = end
      end = iterator.next()
    }
    return list
  }

  private fun isEmojiCluster(cluster: String): Boolean {
    var hasEmojiBase = false
    var i = 0
    while (i < cluster.length) {
      val cp = cluster.codePointAt(i)
      i += Character.charCount(cp)
      if (cp == 0x200D || cp == 0xFE0F || cp == 0xFE0E || cp == 0x20E3) {
        continue
      }
      if (cp in 0x1F3FB..0x1F3FF) {
        continue
      }
      if (isEmojiCodePoint(cp)) {
        hasEmojiBase = true
        continue
      }
      // Keycap digit/symbol base (#, *, 0-9) only valid when cluster contains U+20E3 or U+FE0F
      if ((cp in '0'.code..'9'.code || cp == '#'.code || cp == '*'.code) &&
        cluster.contains('\u20E3')
      ) {
        hasEmojiBase = true
        continue
      }
      return false
    }
    return hasEmojiBase
  }

  private fun isEmojiCodePoint(cp: Int): Boolean = when (cp) {
    in 0x1F300..0x1FAFF -> true // Misc Symbols & Pictographs, Emoticons, Transport, Supplemental, Extended-A
    in 0x2600..0x27BF -> true   // Misc symbols (☀️, ❤️, ✨, ✅, ⚡, ❄️, etc.)
    in 0x231A..0x23FA -> true   // Watch, hourglass, media controls
    0x2B50, 0x2B55, 0x2934, 0x2935, 0x25AA, 0x25AB, 0x25B6, 0x25C0,
    0x25FB, 0x25FC, 0x25FD, 0x25FE, 0x2B05, 0x2B06, 0x2B07, 0x2B1B, 0x2B1C,
    0x3030, 0x303D, 0x3297, 0x3299, 0x00A9, 0x00AE, 0x203C, 0x2049,
    0x2122, 0x2139, 0x2194, 0x2195, 0x2196, 0x2197, 0x2198, 0x2199,
    0x21A9, 0x21AA, 0x24C2 -> true
    else -> false
  }
}

@Composable
fun AnimatedChatEmojiCluster(
  emojis: List<String>,
  modifier: Modifier = Modifier,
  animate: Boolean = true,
) {
  val perf = LocalNovaPerf.current
  val allowAnim = animate && perf.enablePulseAnimations
  val fontSize: TextUnit = when (emojis.size) {
    1 -> 48.sp
    2 -> 38.sp
    else -> 32.sp
  }

  val phase = if (allowAnim) {
    val transition = rememberInfiniteTransition(label = "emoji_cluster_loop")
    val p by transition.animateFloat(
      initialValue = 0f,
      targetValue = (2.0 * PI).toFloat(),
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 1500, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "emoji_phase",
    )
    p
  } else {
    0f
  }

  Row(
    modifier = modifier.padding(vertical = 2.dp, horizontal = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(if (emojis.size == 1) 0.dp else 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    emojis.forEachIndexed { idx, emoji ->
      val behavior = remember(emoji) { NovaEmojiParser.classifyBehavior(emoji) }
      val offsetPhase = phase + idx * 0.85f
      val sVal = sin(offsetPhase.toDouble()).toFloat()
      val fastS = sin((offsetPhase * 2f).toDouble()).toFloat()

      var scale = 1f
      var rot = 0f
      var ty = 0f
      var tx = 0f

      if (allowAnim) {
        when (behavior) {
          EmojiAnimationBehavior.HEARTBEAT -> {
            val beat = abs(sin((offsetPhase * 1.35f).toDouble())).toFloat()
            scale = 0.96f + beat * 0.16f
          }
          EmojiAnimationBehavior.FLAME_FLICKER -> {
            scale = 0.96f + abs(fastS) * 0.12f
            rot = sVal * 6f
            ty = -abs(sVal) * 3.5f
          }
          EmojiAnimationBehavior.LAUGH_SHAKE -> {
            rot = fastS * 9f
            ty = -abs(fastS) * 4.5f
            scale = 1.02f + abs(sVal) * 0.06f
          }
          EmojiAnimationBehavior.FLOAT_GLIDE -> {
            ty = sVal * 5.5f
            tx = sin((offsetPhase * 0.5f).toDouble()).toFloat() * 3f
            rot = sVal * 4f
          }
          EmojiAnimationBehavior.SPIN_SPARKLE -> {
            scale = 0.95f + abs(sVal) * 0.14f
            rot = sin((offsetPhase * 0.75f).toDouble()).toFloat() * 14f
          }
          EmojiAnimationBehavior.BOUNCE_POP -> {
            ty = -abs(sVal) * 6f
            scale = 0.97f + abs(sVal) * 0.10f
          }
        }
      }

      Text(
        text = emoji,
        fontSize = fontSize,
        modifier = Modifier
          .graphicsLayer {
            scaleX = scale
            scaleY = scale
            rotationZ = rot
            translationY = ty
            translationX = tx
          }
          .testTag("animated_emoji_glyph_$idx"),
      )
    }
  }
}

@Composable
fun AnimatedPickerEmojiGlyph(
  emoji: String,
  animate: Boolean = true,
  fontSize: TextUnit = 24.sp,
  sharedFactor: Float? = null,
) {
  val perf = LocalNovaPerf.current
  val allowAnim = animate && perf.enablePulseAnimations
  val behavior = remember(emoji) { NovaEmojiParser.classifyBehavior(emoji) }

  if (!allowAnim) {
    Text(text = emoji, fontSize = fontSize)
    return
  }

  val factor = if (sharedFactor != null) {
    sharedFactor
  } else {
    val transition = rememberInfiniteTransition(label = "picker_emoji_$emoji")
    val animated by transition.animateFloat(
      initialValue = -1f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse,
      ),
      label = "picker_emoji_factor",
    )
    animated
  }

  Text(
    text = emoji,
    fontSize = fontSize,
    modifier = Modifier.graphicsLayer {
      when (behavior) {
        EmojiAnimationBehavior.HEARTBEAT -> {
          val s = 0.96f + abs(factor) * 0.12f
          scaleX = s
          scaleY = s
        }
        EmojiAnimationBehavior.FLAME_FLICKER -> {
          rotationZ = factor * 5f
          translationY = -abs(factor) * 2f
        }
        EmojiAnimationBehavior.LAUGH_SHAKE -> {
          rotationZ = factor * 7f
        }
        EmojiAnimationBehavior.FLOAT_GLIDE -> {
          translationY = factor * 2.5f
        }
        EmojiAnimationBehavior.SPIN_SPARKLE -> {
          rotationZ = factor * 10f
          val s = 0.96f + abs(factor) * 0.10f
          scaleX = s
          scaleY = s
        }
        EmojiAnimationBehavior.BOUNCE_POP -> {
          translationY = -abs(factor) * 2.5f
        }
      }
    },
  )
}
