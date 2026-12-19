package com.example.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.model.ChatNotificationAlertProfile
import com.example.data.model.NotificationAlertTone
import com.example.data.model.VibrationPatternPreset
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight, non-blocking synthesized sound effects & vibration engine for Notechat.
 */
object NovaSoundPlayer {
  private const val SAMPLE_RATE = 22_050
  private const val MIN_SOUND_GAP_MS = 180L

  private val audioExecutor = Executors.newSingleThreadExecutor { runnable ->
    Thread(runnable, "nova-sound-fx").apply { isDaemon = true }
  }
  private val lastPlayedAtMs = AtomicLong(0L)
  private val toneCache = ConcurrentHashMap<NotificationAlertTone, ShortArray>()

  private val sentSamples: ShortArray by lazy {
    synthesizeTwoTone(
      freq1Hz = 659.25,
      dur1Ms = 38,
      freq2Hz = 987.77,
      dur2Ms = 56,
      amplitude = 0.24,
      decayRate = 9.0,
    )
  }

  private val receivedSamples: ShortArray by lazy {
    synthesizeTwoTone(
      freq1Hz = 880.0,
      dur1Ms = 46,
      freq2Hz = 1318.51,
      dur2Ms = 82,
      amplitude = 0.28,
      decayRate = 7.5,
    )
  }

  private val notificationSamples: ShortArray by lazy {
    samplesForTone(NotificationAlertTone.DEFAULT)
  }

  private fun samplesForTone(tone: NotificationAlertTone): ShortArray =
    toneCache.getOrPut(tone) {
      synthesizeTwoTone(
        freq1Hz = tone.freq1Hz.takeIf { it > 0.0 } ?: 783.99,
        dur1Ms = tone.dur1Ms.takeIf { it > 0 } ?: 60,
        freq2Hz = tone.freq2Hz.takeIf { it > 0.0 } ?: 1174.66,
        dur2Ms = tone.dur2Ms.takeIf { it > 0 } ?: 110,
        amplitude = 0.34,
        decayRate = 6.2,
      )
    }

  fun playMessageSent(context: Context) {
    playIfAllowed(context, samples = sentSamples, isNotification = false)
  }

  fun playMessageReceived(context: Context) {
    playIfAllowed(context, samples = receivedSamples, isNotification = false)
  }

  fun playNotificationSound(context: Context) {
    playIfAllowed(context, samples = notificationSamples, isNotification = true)
  }

  fun playCustomAlertProfile(
    context: Context,
    profile: ChatNotificationAlertProfile?,
    allowSound: Boolean = true,
    allowVibrate: Boolean = true,
  ) {
    val effectiveTone = profile?.tone ?: NotificationAlertTone.DEFAULT
    val effectiveVibration = profile?.vibration ?: VibrationPatternPreset.DEFAULT
    if (allowSound && effectiveTone != NotificationAlertTone.SILENT) {
      playTonePreview(context, effectiveTone, profile?.customToneUri.orEmpty(), bypassDebounce = false)
    }
    if (allowVibrate && effectiveVibration != VibrationPatternPreset.OFF) {
      triggerVibrationPattern(context, effectiveVibration)
    }
  }

  @Volatile
  private var activeRingtone: android.media.Ringtone? = null

  fun playTonePreview(
    context: Context,
    tone: NotificationAlertTone,
    customToneUri: String = "",
    bypassDebounce: Boolean = true,
  ) {
    if (tone == NotificationAlertTone.SILENT) return
    if (tone == NotificationAlertTone.CUSTOM_URI && customToneUri.isNotBlank()) {
      val appCtx = context.applicationContext
      runCatching {
        audioExecutor.execute {
          val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
          if (am != null && am.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            return@execute
          }
          val played = runCatching {
            activeRingtone?.let { prev -> if (prev.isPlaying) prev.stop() }
            val uri = Uri.parse(customToneUri)
            val ringtone = RingtoneManager.getRingtone(appCtx, uri)
            if (ringtone != null) {
              activeRingtone = ringtone
              ringtone.play()
              true
            } else {
              false
            }
          }.getOrDefault(false)
          if (!played) {
            playPcmTrack(notificationSamples, isNotification = true)
          }
        }
      }
      return
    }
    playIfAllowed(
      context = context,
      samples = samplesForTone(tone),
      isNotification = true,
      bypassDebounce = bypassDebounce,
    )
  }

  @SuppressLint("MissingPermission")
  fun triggerVibrationPattern(context: Context, preset: VibrationPatternPreset) {
    if (preset == VibrationPatternPreset.OFF) return
    val timings = preset.timingsMs
    if (timings.size < 2) return
    val appCtx = context.applicationContext
    runCatching {
      val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
      } else {
        @Suppress("DEPRECATION")
        appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      } ?: return
      if (!vibrator.hasVibrator()) return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
      } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(timings, -1)
      }
    }
  }

  private fun playIfAllowed(
    context: Context,
    samples: ShortArray,
    isNotification: Boolean,
    bypassDebounce: Boolean = false,
  ) {
    if (!bypassDebounce) {
      val now = System.currentTimeMillis()
      val prev = lastPlayedAtMs.get()
      if (now - prev < MIN_SOUND_GAP_MS) return
      if (!lastPlayedAtMs.compareAndSet(prev, now)) return
    }

    val appCtx = context.applicationContext
    runCatching {
      audioExecutor.execute {
        runCatching {
          val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
          if (am != null && am.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            return@runCatching
          }
          val playedTrack = playPcmTrack(samples, isNotification)
          if (!playedTrack && isNotification) {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(appCtx, uri)?.play()
          }
        }
      }
    }
  }

  private fun playPcmTrack(samples: ShortArray, isNotification: Boolean): Boolean {
    val byteSize = samples.size * 2
    val attributes = AudioAttributes.Builder()
      .setUsage(
        if (isNotification) AudioAttributes.USAGE_NOTIFICATION
        else AudioAttributes.USAGE_ASSISTANCE_SONIFICATION,
      )
      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
      .build()

    val format = AudioFormat.Builder()
      .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
      .setSampleRate(SAMPLE_RATE)
      .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
      .build()

    val track = AudioTrack(
      attributes,
      format,
      byteSize,
      AudioTrack.MODE_STATIC,
      AudioManager.AUDIO_SESSION_ID_GENERATE,
    )
    if (track.state != AudioTrack.STATE_INITIALIZED) {
      runCatching { track.release() }
      return false
    }
    return try {
      track.write(samples, 0, samples.size)
      track.play()
      val durationMs = ((samples.size * 1000L) / SAMPLE_RATE) + 45L
      Thread.sleep(durationMs.coerceIn(60L, 400L))
      true
    } finally {
      runCatching {
        track.stop()
        track.release()
      }
    }
  }

  private fun synthesizeTwoTone(
    freq1Hz: Double,
    dur1Ms: Int,
    freq2Hz: Double,
    dur2Ms: Int,
    amplitude: Double,
    decayRate: Double,
  ): ShortArray {
    val count1 = (SAMPLE_RATE * dur1Ms) / 1000
    val count2 = (SAMPLE_RATE * dur2Ms) / 1000
    val total = count1 + count2
    if (total <= 0) return ShortArray(0)
    val out = ShortArray(total)
    val attackSamples = (SAMPLE_RATE * 0.006).toInt().coerceAtLeast(1)

    for (i in 0 until total) {
      val inFirst = i < count1
      val localIdx = if (inFirst) i else i - count1
      val localCount = if (inFirst) count1 else count2
      val freq = if (inFirst) freq1Hz else freq2Hz

      val t = localIdx.toDouble() / SAMPLE_RATE
      val norm = localIdx.toDouble() / localCount.coerceAtLeast(1)
      val attack = if (localIdx < attackSamples) localIdx.toDouble() / attackSamples else 1.0
      val envelope = attack * exp(-decayRate * norm)

      val wave = 0.85 * sin(2.0 * PI * freq * t) + 0.15 * sin(2.0 * PI * (freq * 2.0) * t)
      val sample = (wave * amplitude * envelope * Short.MAX_VALUE)
        .toInt()
        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
      out[i] = sample.toShort()
    }
    return out
  }
}
