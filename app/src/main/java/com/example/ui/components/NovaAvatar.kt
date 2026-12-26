package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.LruCache
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.AVATAR_PRESETS
import com.example.data.model.AvatarAnimationStyle
import com.example.data.model.AvatarCornerStyle
import com.example.data.model.UserStatus
import com.example.performance.LocalNovaPerf
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.StatusDndColor
import com.example.ui.theme.StatusInvisibleColor
import com.example.ui.theme.StatusOnlineColor
import kotlin.math.cos
import kotlin.math.sin

internal object NovaAvatarBitmapCache {
  private val cache = object : LruCache<String, ImageBitmap>(56) {}

  fun configureMaxEntries(maxEntries: Int) {
    synchronized(cache) {
      cache.resize(maxEntries.coerceIn(12, 72))
    }
  }

  fun maxCapacityEntries(): Int = synchronized(cache) { cache.maxSize() }

  fun getOrDecode(
    dataUri: String,
    preferRgb565: Boolean = false,
    maxDecodePx: Int = 240,
  ): ImageBitmap? {
    if (!dataUri.startsWith("data:image")) return null
    val key = "${dataUri.length}:${dataUri.hashCode()}:${if (preferRgb565) 1 else 0}:$maxDecodePx:${dataUri.takeLast(16)}"
    synchronized(cache) {
      cache.get(key)?.let { return it }
    }
    val decoded = runCatching {
      val base64Part = dataUri.substringAfter("base64,", "")
      if (base64Part.isNotBlank()) {
        val bytes = Base64.decode(base64Part, Base64.NO_WRAP)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        val target = maxDecodePx.coerceIn(64, 512)
        if (bounds.outWidth > target || bounds.outHeight > target) {
          val halfW = bounds.outWidth / 2
          val halfH = bounds.outHeight / 2
          while ((halfW / sample) >= target && (halfH / sample) >= target) {
            sample *= 2
          }
        }
        val opts = BitmapFactory.Options().apply {
          inSampleSize = sample
          inPreferredConfig = if (preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
      } else {
        null
      }
    }.getOrNull()
    if (decoded != null) {
      synchronized(cache) {
        cache.put(key, decoded)
      }
    }
    return decoded
  }

  fun trimToHalf() {
    synchronized(cache) {
      cache.trimToSize((cache.size() / 2).coerceAtLeast(0))
    }
  }

  fun clear() {
    synchronized(cache) {
      cache.evictAll()
    }
  }
}

val LocalAvatarCornerStyle = compositionLocalOf { AvatarCornerStyle.CIRCLE }

@Composable
fun NovaAvatar(
  displayName: String,
  avatarUrl: String = "",
  avatarPreset: String = "nova_cyan",
  avatarAnimation: AvatarAnimationStyle = AvatarAnimationStyle.NONE,
  status: UserStatus? = null,
  isOnline: Boolean = true,
  hasActiveStatusRing: Boolean = false,
  size: Dp = 44.dp,
  showStatusBadge: Boolean = true,
  animatePulse: Boolean = true,
  cornerStyle: AvatarCornerStyle = LocalAvatarCornerStyle.current,
  badgeBorderColor: Color = MaterialTheme.colorScheme.surface,
  hideWhenOffline: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val resolvedAvatarShape = when (cornerStyle) {
    AvatarCornerStyle.CIRCLE -> CircleShape
    AvatarCornerStyle.SQUIRCLE -> RoundedCornerShape(percent = 30)
    AvatarCornerStyle.SOFT_SQUARE -> RoundedCornerShape(percent = 18)
  }
  val preset = remember(avatarPreset) {
    AVATAR_PRESETS.firstOrNull { it.id == avatarPreset } ?: AVATAR_PRESETS.first()
  }
  val effectiveAnimation = avatarAnimation
  val perf = LocalNovaPerf.current
  val enableAnim = animatePulse && perf.enablePulseAnimations && effectiveAnimation != AvatarAnimationStyle.NONE

  val animProgress = if (enableAnim) {
    val infinite = rememberInfiniteTransition(label = "avatar_anim_${effectiveAnimation.name}")
    val value by infinite.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(
        animation = tween(
          durationMillis = when (effectiveAnimation) {
            AvatarAnimationStyle.PULSE_GLOW -> 1650
            AvatarAnimationStyle.NEON_RING -> 2400
            AvatarAnimationStyle.ORBIT_SPARK -> 2000
            AvatarAnimationStyle.AURORA_WAVE -> 2800
            AvatarAnimationStyle.NONE -> 1000
          },
          easing = if (effectiveAnimation == AvatarAnimationStyle.PULSE_GLOW) FastOutSlowInEasing else LinearEasing,
        ),
        repeatMode = if (effectiveAnimation == AvatarAnimationStyle.PULSE_GLOW) RepeatMode.Reverse else RepeatMode.Restart,
      ),
      label = "avatar_progress_${effectiveAnimation.name}",
    )
    value
  } else {
    0f
  }

  val preferRgb565 = perf.preferRgb565
  val maxDecodePx = perf.maxAvatarDecodePx
  val decodedBitmap = remember(avatarUrl, preferRgb565, maxDecodePx) {
    NovaAvatarBitmapCache.getOrDecode(avatarUrl, preferRgb565, maxDecodePx)
  }

  val initial = remember(displayName) {
    displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "N"
  }

  val animInset = if (size >= 72.dp) 4.5.dp else 3.dp
  val ringModifier = when {
    hasActiveStatusRing -> Modifier
      .border(2.5.dp, Brush.linearGradient(listOf(NovaCyan, ElectricIndigo)), resolvedAvatarShape)
      .padding(3.dp)
    effectiveAnimation != AvatarAnimationStyle.NONE -> Modifier.padding(animInset)
    else -> Modifier
  }

  val pulseScale = if (enableAnim && effectiveAnimation == AvatarAnimationStyle.PULSE_GLOW) {
    0.975f + animProgress * 0.065f
  } else {
    1f
  }

  val presetStart = remember(preset.startHex) { Color(preset.startHex) }
  val presetEnd = remember(preset.endHex) { Color(preset.endHex) }
  val presetLinearBrush = remember(presetStart, presetEnd) {
    Brush.linearGradient(listOf(presetStart, presetEnd))
  }
  val neonSweepBrush = remember {
    Brush.sweepGradient(listOf(NovaCyan, ElectricIndigo, Color(0xFFEC4899), NovaCyan))
  }
  val auroraSweepBrush = remember {
    Brush.sweepGradient(
      listOf(
        Color(0xFF2DD4BF),
        Color(0xFF38BDF8),
        Color(0xFFA855F7),
        Color(0xFFF43F5E),
        Color(0xFF2DD4BF),
      ),
    )
  }

  Box(modifier = modifier.size(size)) {
    if (effectiveAnimation != AvatarAnimationStyle.NONE) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val strokePx = (this.size.minDimension * 0.075f).coerceIn(2.2.dp.toPx(), 4.5.dp.toPx())
        val radius = (this.size.minDimension / 2f) - strokePx * 0.5f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val rectTopLeft = Offset(strokePx * 0.5f, strokePx * 0.5f)
        val rectSize = Size(
          (this.size.width - strokePx).coerceAtLeast(1f),
          (this.size.height - strokePx).coerceAtLeast(1f),
        )
        val cornerPx = if (cornerStyle == AvatarCornerStyle.CIRCLE) {
          radius
        } else {
          rectSize.minDimension * (cornerStyle.cornerPercent / 100f)
        }
        val cornerRadius = CornerRadius(cornerPx, cornerPx)
        when (effectiveAnimation) {
          AvatarAnimationStyle.PULSE_GLOW -> {
            val haloAlpha = 0.28f + 0.55f * animProgress
            if (cornerStyle == AvatarCornerStyle.CIRCLE) {
              drawCircle(
                color = presetStart.copy(alpha = haloAlpha * 0.35f),
                radius = radius + strokePx * 0.9f,
                center = center,
              )
              drawCircle(
                brush = presetLinearBrush,
                radius = radius,
                center = center,
                style = Stroke(width = strokePx * (0.85f + 0.35f * animProgress)),
              )
            } else {
              drawRoundRect(
                color = presetStart.copy(alpha = haloAlpha * 0.35f),
                topLeft = Offset.Zero,
                size = this.size,
                cornerRadius = cornerRadius,
              )
              drawRoundRect(
                brush = presetLinearBrush,
                topLeft = rectTopLeft,
                size = rectSize,
                cornerRadius = cornerRadius,
                style = Stroke(width = strokePx * (0.85f + 0.35f * animProgress)),
              )
            }
          }
          AvatarAnimationStyle.NEON_RING -> {
            rotate(degrees = animProgress * 360f, pivot = center) {
              if (cornerStyle == AvatarCornerStyle.CIRCLE) {
                drawCircle(
                  brush = neonSweepBrush,
                  radius = radius,
                  center = center,
                  style = Stroke(width = strokePx * 1.05f, cap = StrokeCap.Round),
                )
              } else {
                drawRoundRect(
                  brush = neonSweepBrush,
                  topLeft = rectTopLeft,
                  size = rectSize,
                  cornerRadius = cornerRadius,
                  style = Stroke(width = strokePx * 1.05f),
                )
              }
            }
          }
          AvatarAnimationStyle.ORBIT_SPARK -> {
            drawCircle(
              color = NovaCyan.copy(alpha = 0.42f),
              radius = radius,
              center = center,
              style = Stroke(width = strokePx * 0.7f),
            )
            val angleRad = (animProgress * 2.0 * Math.PI)
            val sx = center.x + (radius * cos(angleRad)).toFloat()
            val sy = center.y + (radius * sin(angleRad)).toFloat()
            val tailRad = angleRad - 0.55
            val tx = center.x + (radius * cos(tailRad)).toFloat()
            val ty = center.y + (radius * sin(tailRad)).toFloat()
            drawCircle(
              color = ElectricIndigo.copy(alpha = 0.55f),
              radius = strokePx * 1.1f,
              center = Offset(tx, ty),
            )
            drawCircle(
              color = NovaCyan.copy(alpha = 0.72f),
              radius = strokePx * 1.85f,
              center = Offset(sx, sy),
            )
            drawCircle(
              color = Color.White,
              radius = strokePx * 1.15f,
              center = Offset(sx, sy),
            )
          }
          AvatarAnimationStyle.AURORA_WAVE -> {
            rotate(degrees = animProgress * 360f, pivot = center) {
              drawCircle(
                brush = auroraSweepBrush,
                radius = radius,
                center = center,
                style = Stroke(width = strokePx * 1.15f),
              )
            }
          }
          AvatarAnimationStyle.NONE -> Unit
        }
      }
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
          scaleX = pulseScale
          scaleY = pulseScale
        }
        .then(ringModifier)
        .clip(resolvedAvatarShape)
        .background(
          Brush.linearGradient(
            listOf(Color(preset.startHex), Color(preset.endHex)),
          ),
        ),
      contentAlignment = Alignment.Center,
    ) {
      when {
        decodedBitmap != null -> {
          Image(
            bitmap = decodedBitmap,
            contentDescription = displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }
        avatarUrl.isNotBlank() && !avatarUrl.startsWith("data:image") -> {
          AsyncImage(
            model = avatarUrl,
            contentDescription = displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }
        else -> {
          Text(
            text = if (avatarPreset == "zavqon_ai") "✧" else initial,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.40f).sp,
          )
        }
      }
    }

    val shouldShowBadge = showStatusBadge && status != null && (
      !hideWhenOffline || (isOnline && status != UserStatus.INVISIBLE) || status == UserStatus.DND
      )
    if (shouldShowBadge && status != null) {
      StatusIndicatorDot(
        status = status,
        isOnline = isOnline,
        animatePulse = animatePulse,
        borderColor = badgeBorderColor,
        dotSize = (size * 0.28f).coerceIn(11.dp, 16.dp),
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .offset(x = 1.dp, y = 1.dp),
      )
    }
  }
}

@Composable
fun StatusIndicatorDot(
  status: UserStatus,
  isOnline: Boolean = true,
  animatePulse: Boolean = true,
  borderColor: Color = MaterialTheme.colorScheme.surface,
  dotSize: Dp = 12.dp,
  modifier: Modifier = Modifier,
) {
  val enablePulse =
    animatePulse && LocalNovaPerf.current.enablePulseAnimations && isOnline && status == UserStatus.ONLINE
  val pulseScale = if (enablePulse) {
    val infiniteTransition = rememberInfiniteTransition(label = "status_pulse")
    val animated by infiniteTransition.animateFloat(
      initialValue = 1f,
      targetValue = 1.12f,
      animationSpec = infiniteRepeatable(
        animation = tween(1600, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse,
      ),
      label = "pulse",
    )
    animated
  } else {
    1f
  }

  val ringWidth = if (dotSize <= 11.dp) 1.5.dp else 2.dp
  when {
    status == UserStatus.DND -> {
      Box(
        modifier = modifier
          .size(dotSize)
          .clip(CircleShape)
          .background(borderColor)
          .padding(ringWidth)
          .clip(CircleShape)
          .background(StatusDndColor)
          .padding(1.5.dp),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Remove,
          contentDescription = status.labelRu,
          tint = Color.White,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
    !isOnline && status != UserStatus.INVISIBLE -> {
      Box(
        modifier = modifier
          .size(dotSize)
          .clip(CircleShape)
          .background(borderColor)
          .padding(ringWidth)
          .clip(CircleShape)
          .background(Color(0xFF64748B)),
      )
    }
    status == UserStatus.ONLINE -> {
      Box(
        modifier = modifier
          .size(dotSize)
          .graphicsLayer {
            scaleX = pulseScale
            scaleY = pulseScale
          }
          .clip(CircleShape)
          .background(borderColor)
          .padding(ringWidth)
          .clip(CircleShape)
          .background(StatusOnlineColor),
      )
    }
    else -> {
      Box(
        modifier = modifier
          .size(dotSize)
          .clip(CircleShape)
          .background(borderColor)
          .padding(ringWidth)
          .clip(CircleShape)
          .border(1.75.dp, StatusInvisibleColor, CircleShape),
      )
    }
  }
}
