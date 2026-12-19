package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.performance.LocalNovaPerf
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.NovaCyan
import kotlinx.coroutines.delay

private val SPLASH_STAGE_LABELS = listOf(
  "Инициализация ключей E2EE…",
  "Загрузка профилей и чатов…",
  "Калибровка уведомлений и аудио…",
  "Подключение к Notechat…",
)

@Composable
fun NovaSplashLoadingScreen(
  statusHint: String? = null,
  modifier: Modifier = Modifier,
) {
  val perf = LocalNovaPerf.current
  var stageIndex by remember { mutableIntStateOf(0) }
  var appeared by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    appeared = true
    while (true) {
      delay(480L)
      stageIndex = (stageIndex + 1) % SPLASH_STAGE_LABELS.size
    }
  }

  val emblemScale by animateFloatAsState(
    targetValue = if (appeared) 1f else 0.78f,
    animationSpec = spring(dampingRatio = 0.68f, stiffness = 260f),
    label = "splash_emblem_scale",
  )

  val infinite = rememberInfiniteTransition(label = "nova_splash_loop")
  val orbitAngle by if (perf.enablePulseAnimations) {
    infinite.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 2800, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "splash_orbit_angle",
    )
  } else {
    remember { mutableStateOf(24f) }
  }

  val glowPulse by if (perf.enablePulseAnimations) {
    infinite.animateFloat(
      initialValue = 0.88f,
      targetValue = 1.12f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse,
      ),
      label = "splash_glow_pulse",
    )
  } else {
    remember { mutableStateOf(1f) }
  }

  val activeLabel = statusHint?.takeIf { it.isNotBlank() } ?: SPLASH_STAGE_LABELS[stageIndex]

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.surfaceContainerLowest,
            MaterialTheme.colorScheme.background,
          ),
        ),
      )
      .systemBarsPadding()
      .testTag("nova_splash_loading_screen"),
    contentAlignment = Alignment.Center,
  ) {
    // Subtle ambient backdrop radial glow
    Box(
      modifier = Modifier
        .size(280.dp)
        .graphicsLayer {
          scaleX = glowPulse
          scaleY = glowPulse
        }
        .background(
          Brush.radialGradient(
            colors = listOf(
              NovaCyan.copy(alpha = 0.22f),
              ElectricIndigo.copy(alpha = 0.10f),
              Color.Transparent,
            ),
          ),
          shape = CircleShape,
        ),
    )

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(18.dp),
      modifier = Modifier
        .widthIn(max = 340.dp)
        .padding(horizontal = 24.dp),
    ) {
      // Orbiting ring + Notechat emblem
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(124.dp)
          .graphicsLayer {
            scaleX = emblemScale
            scaleY = emblemScale
          },
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val strokeWidth = 3.5.dp.toPx()
          drawCircle(
            color = NovaCyan.copy(alpha = 0.18f),
            style = Stroke(width = strokeWidth),
          )
          drawArc(
            brush = Brush.sweepGradient(
              colors = listOf(
                NovaCyan,
                ElectricIndigo,
                Color.Transparent,
                NovaCyan,
              ),
            ),
            startAngle = orbitAngle,
            sweepAngle = 220f,
            useCenter = false,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
          )
          val innerRadius = size.minDimension * 0.42f
          val rad = Math.toRadians(orbitAngle.toDouble())
          val dotX = center.x + (kotlin.math.cos(rad) * innerRadius).toFloat()
          val dotY = center.y + (kotlin.math.sin(rad) * innerRadius).toFloat()
          drawCircle(
            color = NovaCyan,
            radius = 4.dp.toPx(),
            center = Offset(dotX, dotY),
          )
        }

        Surface(
          shape = RoundedCornerShape(28.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          tonalElevation = 6.dp,
          shadowElevation = 10.dp,
          modifier = Modifier.size(78.dp),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.linearGradient(
                  colors = listOf(
                    NovaCyan.copy(alpha = 0.25f),
                    ElectricIndigo.copy(alpha = 0.28f),
                  ),
                ),
              ),
          ) {
            Icon(
              imageVector = Icons.Filled.ChatBubble,
              contentDescription = "Notechat",
              tint = NovaCyan,
              modifier = Modifier.size(38.dp),
            )
          }
        }
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = "Notechat",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = 0.4.sp,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            tint = NovaCyan,
            modifier = Modifier.size(13.dp),
          )
          Text(
            text = "AES-256-GCM • ECDH P-256 • v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      LinearProgressIndicator(
        color = NovaCyan,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier
          .fillMaxWidth(0.72f)
          .height(5.dp)
          .clip(RoundedCornerShape(50)),
      )

      AnimatedContent(
        targetState = activeLabel,
        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
        label = "splash_stage_text",
      ) { text ->
        Text(
          text = text,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }

    Surface(
      color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
      shape = RoundedCornerShape(50),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 28.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
      ) {
        Spacer(
          modifier = Modifier
            .size(7.dp)
            .clip(CircleShape)
            .background(NovaCyan),
        )
        Text(
          text = "Защищённый мессенджер и медиаплеер",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
