package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.os.Build
import android.util.Log
import java.io.File
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class VoiceRecordingState(
  val isRecording: Boolean = false,
  val elapsedMs: Long = 0L,
  val amplitudes: List<Int> = emptyList(),
  val error: String? = null,
)

data class RecordedVoiceClip(
  val audioBytes: ByteArray,
  val durationMs: Long,
  val waveform: List<Int>,
)

data class VoicePlaybackState(
  val activeMessageId: String? = null,
  val isLoading: Boolean = false,
  val isPlaying: Boolean = false,
  val progressFraction: Float = 0f,
  val currentPositionMs: Long = 0L,
  val durationMs: Long = 0L,
  val playbackSpeed: Float = 1.0f,
)

class VoiceRecorderController(
  private val context: Context,
  private val scope: CoroutineScope,
) {
  private var recorder: MediaRecorder? = null
  private var outputFile: File? = null
  private var startTimeMs: Long = 0L
  private var tickerJob: Job? = null
  private val recordedSamples = mutableListOf<Int>()

  private val _state = MutableStateFlow(VoiceRecordingState())
  val state: StateFlow<VoiceRecordingState> = _state.asStateFlow()

  fun startRecording(): Boolean {
    if (_state.value.isRecording) return true
    return try {
      val dir = File(context.cacheDir, "voice_rec").apply { mkdirs() }
      val file = File(dir, "nova_voice_${System.currentTimeMillis()}.m4a")
      val mr =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          MediaRecorder(context)
        } else {
          @Suppress("DEPRECATION")
          MediaRecorder()
        }
      mr.apply {
        setAudioSource(MediaRecorder.AudioSource.MIC)
        setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        setAudioSamplingRate(44100)
        setAudioEncodingBitRate(64000)
        setOutputFile(file.absolutePath)
        prepare()
        start()
      }
      recorder = mr
      outputFile = file
      startTimeMs = System.currentTimeMillis()
      recordedSamples.clear()
      _state.value = VoiceRecordingState(isRecording = true, elapsedMs = 0L, amplitudes = emptyList())

      tickerJob?.cancel()
      tickerJob = scope.launch(Dispatchers.Main) {
        while (isActive && _state.value.isRecording) {
          val amp = try {
            recorder?.maxAmplitude ?: 0
          } catch (_: Exception) {
            0
          }
          val normalized = ((amp.coerceIn(0, 24000) / 24000f) * 90f + 10f).toInt().coerceIn(8, 100)
          recordedSamples.add(normalized)
          val elapsed = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L)
          _state.value = _state.value.copy(
            elapsedMs = elapsed,
            amplitudes = recordedSamples.takeLast(32),
          )
          delay(55L)
        }
      }
      true
    } catch (e: Exception) {
      Log.w(TAG, "Failed to start MediaRecorder: ${e.message}", e)
      cleanupInternal()
      _state.value = VoiceRecordingState(error = "Микрофон недоступен: ${e.localizedMessage ?: "ошибка записи"}")
      false
    }
  }

  fun stopAndConsume(): RecordedVoiceClip? {
    if (!_state.value.isRecording) return null
    val duration = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(300L)
    tickerJob?.cancel()
    tickerJob = null
    return try {
      recorder?.apply {
        stop()
        reset()
        release()
      }
      recorder = null
      val file = outputFile
      outputFile = null
      val bytes = if (file != null && file.exists()) {
        file.readBytes().also { file.delete() }
      } else {
        ByteArray(0)
      }
      val condensed = downsampleWaveform(recordedSamples, 32)
      recordedSamples.clear()
      _state.value = VoiceRecordingState()
      if (bytes.isEmpty()) null
      else RecordedVoiceClip(audioBytes = bytes, durationMs = duration, waveform = condensed)
    } catch (e: Exception) {
      Log.w(TAG, "Failed to stop recording cleanly: ${e.message}", e)
      cleanupInternal()
      _state.value = VoiceRecordingState()
      null
    }
  }

  fun cancelRecording() {
    tickerJob?.cancel()
    tickerJob = null
    cleanupInternal()
    recordedSamples.clear()
    _state.value = VoiceRecordingState()
  }

  private fun cleanupInternal() {
    try {
      recorder?.apply {
        try {
          stop()
        } catch (_: Exception) {
        }
        reset()
        release()
      }
    } catch (_: Exception) {
    } finally {
      recorder = null
      outputFile?.delete()
      outputFile = null
    }
  }

  companion object {
    private const val TAG = "VoiceRecorder"

    fun downsampleWaveform(samples: List<Int>, targetBars: Int = 32): List<Int> {
      if (samples.isEmpty()) {
        return List(targetBars) { idx -> 20 + ((idx * 19) % 55) }
      }
      if (samples.size <= targetBars) return samples.map { it.coerceIn(8, 100) }
      val step = samples.size.toFloat() / targetBars
      return List(targetBars) { bar ->
        val start = (bar * step).toInt().coerceIn(0, samples.lastIndex)
        val end = (((bar + 1) * step).toInt()).coerceIn(start + 1, samples.size)
        samples.subList(start, end).average().toInt().coerceIn(8, 100)
      }
    }
  }
}

class VoicePlayerManager(
  private val context: Context,
  private val scope: CoroutineScope,
) {
  private var player: MediaPlayer? = null
  private var progressJob: Job? = null
  private var preferredSpeed: Float = 1.0f

  private val _state = MutableStateFlow(VoicePlaybackState())
  val state: StateFlow<VoicePlaybackState> = _state.asStateFlow()

  fun setLoading(messageId: String) {
    stopPlayback(keepSpeed = true)
    _state.value = VoicePlaybackState(
      activeMessageId = messageId,
      isLoading = true,
      playbackSpeed = preferredSpeed,
    )
  }

  fun playDecryptedBytes(messageId: String, audioBytes: ByteArray, fallbackDurationMs: Long) {
    if (_state.value.activeMessageId == messageId && player != null) {
      togglePauseResume()
      return
    }
    stopPlayback(keepSpeed = true)
    try {
      val dir = File(context.cacheDir, "voice_play").apply { mkdirs() }
      val audioFile = File(dir, "play_${messageId.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.m4a")
      audioFile.writeBytes(audioBytes)

      val mp = MediaPlayer().apply {
        setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build(),
        )
        setDataSource(audioFile.absolutePath)
        prepare()
        setOnCompletionListener {
          stopPlayback(keepSpeed = true)
        }
        applySpeed(this, preferredSpeed)
        start()
      }
      player = mp
      val totalDuration = mp.duration.toLong().takeIf { it > 0L } ?: fallbackDurationMs.coerceAtLeast(1000L)
      _state.value = VoicePlaybackState(
        activeMessageId = messageId,
        isLoading = false,
        isPlaying = true,
        progressFraction = 0f,
        currentPositionMs = 0L,
        durationMs = totalDuration,
        playbackSpeed = preferredSpeed,
      )
      startProgressTicker(messageId, totalDuration)
    } catch (e: Exception) {
      Log.w(TAG, "Playback error: ${e.message}", e)
      stopPlayback(keepSpeed = true)
    }
  }

  fun togglePauseResume() {
    val mp = player ?: return
    val currentId = _state.value.activeMessageId ?: return
    if (mp.isPlaying) {
      mp.pause()
      progressJob?.cancel()
      _state.value = _state.value.copy(isPlaying = false)
    } else {
      applySpeed(mp, preferredSpeed)
      mp.start()
      val total = _state.value.durationMs.coerceAtLeast(1L)
      _state.value = _state.value.copy(isPlaying = true, playbackSpeed = preferredSpeed)
      startProgressTicker(currentId, total)
    }
  }

  fun seekToFraction(fraction: Float) {
    val mp = player ?: return
    val current = _state.value
    if (current.activeMessageId == null || current.isLoading) return
    val clamped = clampSeekFraction(fraction)
    val total = current.durationMs.coerceAtLeast(1L)
    val targetMs = (total * clamped).toInt().coerceIn(0, total.toInt())
    runCatching {
      mp.seekTo(targetMs)
      _state.value = current.copy(
        progressFraction = clamped,
        currentPositionMs = targetMs.toLong(),
      )
    }
  }

  fun cyclePlaybackSpeed(): Float = setPlaybackSpeed(nextPlaybackSpeed(preferredSpeed))

  fun setPlaybackSpeed(speed: Float): Float {
    preferredSpeed = speed.coerceIn(0.5f, 2.5f)
    val mp = player
    if (mp != null) {
      val wasPlaying = runCatching { mp.isPlaying }.getOrDefault(false)
      applySpeed(mp, preferredSpeed)
      if (!wasPlaying && _state.value.activeMessageId != null) {
        runCatching { if (mp.isPlaying) mp.pause() }
      }
    }
    _state.value = _state.value.copy(playbackSpeed = preferredSpeed)
    return preferredSpeed
  }

  private fun applySpeed(mp: MediaPlayer, speed: Float) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      runCatching {
        val params = (mp.playbackParams ?: PlaybackParams()).setSpeed(speed)
        mp.playbackParams = params
      }
    }
  }

  fun stopPlayback(keepSpeed: Boolean = false) {
    progressJob?.cancel()
    progressJob = null
    if (!keepSpeed) preferredSpeed = 1.0f
    try {
      player?.apply {
        if (isPlaying) stop()
        reset()
        release()
      }
    } catch (_: Exception) {
    } finally {
      player = null
      _state.value = VoicePlaybackState(playbackSpeed = preferredSpeed)
    }
  }

  private fun startProgressTicker(messageId: String, totalDurationMs: Long) {
    progressJob?.cancel()
    progressJob = scope.launch(Dispatchers.Main) {
      while (isActive && player != null && _state.value.activeMessageId == messageId) {
        val mp = player ?: break
        if (!mp.isPlaying) break
        val pos = mp.currentPosition.toLong().coerceAtLeast(0L)
        val frac = (pos.toFloat() / totalDurationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
        _state.value = _state.value.copy(
          currentPositionMs = pos,
          progressFraction = frac,
        )
        delay(45L)
      }
    }
  }

  companion object {
    private const val TAG = "VoicePlayer"

    val SPEED_OPTIONS: List<Float> = listOf(1.0f, 1.25f, 1.5f, 2.0f)

    fun clampSeekFraction(fraction: Float): Float =
      if (fraction.isNaN()) 0f else fraction.coerceIn(0f, 1f)

    fun nextPlaybackSpeed(current: Float): Float = when {
      current < 1.12f -> 1.25f
      current < 1.38f -> 1.5f
      current < 1.75f -> 2.0f
      else -> 1.0f
    }

    fun formatSpeedLabel(speed: Float): String = when {
      speed >= 1.9f -> "2x"
      speed >= 1.4f -> "1.5x"
      speed >= 1.15f -> "1.25x"
      else -> "1x"
    }

    fun formatDuration(durationMs: Long): String {
      val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
      val mins = totalSeconds / 60L
      val secs = totalSeconds % 60L
      return String.format(Locale.US, "%d:%02d", mins, secs)
    }
  }
}
