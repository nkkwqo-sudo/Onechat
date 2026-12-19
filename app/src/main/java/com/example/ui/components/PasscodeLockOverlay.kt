package com.example.ui.components

import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.performance.LocalNovaPerf
import com.example.security.BiometricCapability
import com.example.security.E2eeCryptoManager
import com.example.security.NovaBiometricManager
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun PasscodeLockOverlay(
  title: String = "Блокировка Notechat",
  subtitle: String = "Введите 4-значный код для разблокировки",
  hasPinLock: Boolean = true,
  biometricEnabled: Boolean = false,
  onVerifyPin: (String) -> Boolean,
  onUnlocked: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val perf = LocalNovaPerf.current
  var enteredPin by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }
  var biometricStatusHint by remember { mutableStateOf<String?>(null) }
  val biometricCapability = remember(biometricEnabled) { NovaBiometricManager.checkCapability(context) }
  val biometricHardware = remember(biometricEnabled) { NovaBiometricManager.detectHardware(context) }
  val canUseBiometricPrompt =
    biometricEnabled &&
      (biometricCapability.isAvailable || (!hasPinLock && NovaBiometricManager.isDeviceCredentialFallbackAvailable(context)))
  val shakeOffset = remember { Animatable(0f) }
  val scope = rememberCoroutineScope()

  fun launchBiometricPrompt() {
    if (!biometricEnabled) return
    biometricStatusHint = null
    errorText = null
    NovaBiometricManager.authenticate(
      context = context,
      title = "Разблокировка Notechat",
      subtitle = if (hasPinLock) {
        "Подтвердите ${biometricHardware.summaryRu.lowercase()} или введите PIN для доступа к чатам и ключам"
      } else {
        "Подтвердите ${biometricHardware.summaryRu.lowercase()} для доступа к чатам и приватным ключам"
      },
      negativeButtonText = if (hasPinLock) "Использовать PIN-код" else "Отмена",
      allowDeviceCredentialFallback = !hasPinLock,
      onSuccess = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        E2eeCryptoManager.unlockSessionCryptoCaches()
        errorText = null
        onUnlocked()
      },
      onFailedAttempt = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        biometricStatusHint = "Биометрия не распознана, попробуйте снова"
      },
      onError = { code, message ->
        val cancelledByUser =
          code == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
            code == BiometricPrompt.ERROR_USER_CANCELED ||
            code == BiometricPrompt.ERROR_CANCELED
        if (!cancelledByUser && message.isNotBlank()) {
          biometricStatusHint = message
        }
      },
    )
  }

  LaunchedEffect(biometricEnabled, canUseBiometricPrompt) {
    if (biometricEnabled && canUseBiometricPrompt) {
      delay(220L)
      launchBiometricPrompt()
    }
  }

  LaunchedEffect(enteredPin) {
    if (hasPinLock && enteredPin.length == 4) {
      if (onVerifyPin(enteredPin)) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        E2eeCryptoManager.unlockSessionCryptoCaches()
        errorText = null
        onUnlocked()
      } else {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        errorText = "Неверный код-пароль"
        scope.launch {
          for (delta in listOf(-16f, 16f, -11f, 11f, -5f, 0f)) {
            shakeOffset.animateTo(delta, tween(38, easing = LinearEasing))
          }
        }
        enteredPin = ""
      }
    }
  }

  val pulseScale = if (perf.enablePulseAnimations && biometricEnabled) {
    val infinite = rememberInfiniteTransition(label = "lock_biometric_pulse")
    val value by infinite.animateFloat(
      initialValue = 1f,
      targetValue = 1.07f,
      animationSpec = infiniteRepeatable(
        animation = tween(1500, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse,
      ),
      label = "lock_emblem_scale",
    )
    value
  } else {
    1f
  }

  Surface(
    modifier = modifier
      .fillMaxSize()
      .testTag("lock_screen_overlay"),
    color = MaterialTheme.colorScheme.background,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .systemBarsPadding()
        .padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Box(
          modifier = Modifier
            .size(76.dp)
            .graphicsLayer {
              scaleX = pulseScale
              scaleY = pulseScale
            }
            .clip(CircleShape)
            .background(
              Brush.linearGradient(
                listOf(
                  MaterialTheme.colorScheme.primaryContainer,
                  ElectricIndigo.copy(alpha = 0.22f),
                ),
              ),
            )
            .border(
              BorderStroke(1.5.dp, NovaCyan.copy(alpha = 0.45f)),
              CircleShape,
            ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (biometricEnabled && !hasPinLock) Icons.Filled.Fingerprint else Icons.Filled.Lock,
            contentDescription = "Блокировка",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(34.dp),
          )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        val activeSubtitle = when {
          errorText != null -> errorText!!
          biometricStatusHint != null -> biometricStatusHint!!
          !hasPinLock && biometricEnabled -> "Чаты и приватные ключи защищены. Подтвердите ${biometricHardware.summaryRu.lowercase()} для входа"
          hasPinLock && biometricEnabled -> "Введите PIN-код или подтвердите ${biometricHardware.summaryRu.lowercase()} для доступа к чатам и ключам"
          else -> subtitle
        }
        AnimatedContent(
          targetState = activeSubtitle,
          transitionSpec = {
            fadeIn(tween(180)) togetherWith fadeOut(tween(120))
          },
          label = "lock_subtitle_anim",
        ) { msgText ->
          Text(
            text = msgText,
            style = MaterialTheme.typography.bodyMedium,
            color =
              if (errorText != null || biometricStatusHint != null) MaterialTheme.colorScheme.error
              else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
        }

        if (hasPinLock) {
          Spacer(modifier = Modifier.height(24.dp))

          Row(
            modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
            horizontalArrangement = Arrangement.spacedBy(18.dp),
          ) {
            repeat(4) { index ->
              val filled = index < enteredPin.length
              val dotScale by animateFloatAsState(
                targetValue = if (filled) 1.16f else 0.92f,
                animationSpec = NovaMotion.microSpring(),
                label = "pin_dot_scale_$index",
              )
              Box(
                modifier = Modifier
                  .size(18.dp)
                  .graphicsLayer {
                    scaleX = dotScale
                    scaleY = dotScale
                  }
                  .clip(CircleShape)
                  .background(
                    if (filled) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant,
                  )
                  .border(
                    width = 1.5.dp,
                    color = if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = CircleShape,
                  ),
              )
            }
          }

          Spacer(modifier = Modifier.height(34.dp))

          val biometricSlotKey = if (biometricEnabled) "BIO" else ""
          val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf(biometricSlotKey, "0", "DEL"),
          )

          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            rows.forEach { row ->
              Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                row.forEach { key ->
                  when (key) {
                    "" -> Spacer(modifier = Modifier.size(72.dp))
                    "BIO" -> {
                      IconButton(
                        onClick = { launchBiometricPrompt() },
                        modifier = Modifier
                          .size(72.dp)
                          .clip(CircleShape)
                          .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                          .testTag("pin_biometric_button"),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.Fingerprint,
                          contentDescription = "Войти по отпечатку пальца",
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(32.dp),
                        )
                      }
                    }
                    "DEL" -> {
                      IconButton(
                        onClick = {
                          if (enteredPin.isNotEmpty()) {
                            enteredPin = enteredPin.dropLast(1)
                            errorText = null
                          }
                        },
                        modifier = Modifier
                          .size(72.dp)
                          .testTag("pin_backspace"),
                      ) {
                        Icon(
                          imageVector = Icons.AutoMirrored.Filled.Backspace,
                          contentDescription = "Стереть",
                        )
                      }
                    }
                    else -> {
                      Box(
                        modifier = Modifier
                          .size(72.dp)
                          .clip(CircleShape)
                          .background(MaterialTheme.colorScheme.surfaceContainer)
                          .clickable {
                            if (enteredPin.length < 4) {
                              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                              enteredPin += key
                              errorText = null
                            }
                          }
                          .testTag("pin_key_$key"),
                        contentAlignment = Alignment.Center,
                      ) {
                        Text(
                          text = key,
                          fontSize = 24.sp,
                          fontWeight = FontWeight.SemiBold,
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        } else {
          // Biometric-only mode (no 4-digit PIN set)
          Spacer(modifier = Modifier.height(28.dp))

          Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(18.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Security,
                  contentDescription = null,
                  tint = NovaCyan,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = if (canUseBiometricPrompt) "Ключи и чаты защищены биометрией" else biometricCapability.labelRu,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
              }

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Fingerprint,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
                Icon(
                  imageVector = Icons.Filled.Face,
                  contentDescription = null,
                  tint = NovaCyan,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = biometricHardware.summaryRu,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              Button(
                onClick = { launchBiometricPrompt() },
                enabled = canUseBiometricPrompt,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(52.dp)
                  .testTag("biometric_unlock_button"),
              ) {
                Icon(
                  imageVector = if (biometricHardware.hasFace && !biometricHardware.hasFingerprint) Icons.Filled.Face else Icons.Filled.Fingerprint,
                  contentDescription = null,
                  modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Разблокировать (${biometricHardware.summaryRu})")
              }

              if (!canUseBiometricPrompt) {
                OutlinedButton(
                  onClick = {
                    runCatching { context.startActivity(NovaBiometricManager.buildBiometricEnrollIntent()) }
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_biometric_enroll_button"),
                ) {
                  Text("Настроить биометрию устройства")
                }
              }
            }
          }
        }
      }
    }
  }
}
