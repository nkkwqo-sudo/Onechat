package com.example.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.media.audiofx.Equalizer
import android.os.Build
import android.os.PowerManager
import android.util.Log
import android.util.LruCache
import com.example.data.model.MusicEqPreset
import com.example.data.model.MusicRepeatMode
import com.example.data.model.NovaMusicPlayerState
import com.example.data.model.NovaMusicTrack
import java.io.File
import java.util.Locale
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class NovaMusicPlayerManager(
  context: Context,
  private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
  onRequestAutoNextTrack: ((NovaMusicTrack) -> Unit)? = null,
) {
  private val appContext = context.applicationContext
  private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
  private var chatAudioResolver: ((NovaMusicTrack) -> Unit)? = onRequestAutoNextTrack

  private var mediaPlayer: MediaPlayer? = null
  private var equalizer: Equalizer? = null
  private var progressJob: Job? = null
  private var sleepTimerJob: Job? = null
  private var fadeJob: Job? = null
  private var closingFadeJob: Job? = null

  private var hasAudioFocus = false
  private var pausedByTransientFocusLoss = false
  private var isDucked = false
  private var audioFocusRequest: AudioFocusRequest? = null

  private val albumArtCache = object : LruCache<String, Bitmap>(16) {}

  private val _state = MutableStateFlow(NovaMusicPlayerState())
  val state: StateFlow<NovaMusicPlayerState> = _state.asStateFlow()

  private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
    scope.launch(Dispatchers.Main.immediate) {
      when (focusChange) {
        AudioManager.AUDIOFOCUS_LOSS -> {
          hasAudioFocus = false
          pausedByTransientFocusLoss = false
          isDucked = false
          pause()
        }
        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
          hasAudioFocus = false
          if (_state.value.isPlaying) {
            pausedByTransientFocusLoss = true
            pause(keepFocus = true)
          }
        }
        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
          isDucked = true
          runCatching {
            mediaPlayer?.setVolume(0.22f, 0.22f)
          }
        }
        AudioManager.AUDIOFOCUS_GAIN -> {
          hasAudioFocus = true
          if (isDucked) {
            isDucked = false
            if (_state.value.isPlaying) {
              runCatching { mediaPlayer?.setVolume(1f, 1f) }
            }
          }
          if (pausedByTransientFocusLoss) {
            pausedByTransientFocusLoss = false
            resumeOrPlay()
          }
        }
      }
    }
  }

  fun setChatAudioResolver(resolver: ((NovaMusicTrack) -> Unit)?) {
    chatAudioResolver = resolver
  }

  fun setLoading(track: NovaMusicTrack, queue: List<NovaMusicTrack>) {
    val cleanQueue = normalizeQueue(track, queue)
    val idx = cleanQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
    releasePlayerOnly()
    _state.value = _state.value.copy(
      activeTrack = track,
      queue = cleanQueue,
      currentIndex = idx,
      isPlaying = false,
      isLoading = true,
      currentPositionMs = 0L,
      durationMs = track.durationMs.coerceAtLeast(0L),
      errorMessage = null,
    )
    syncForegroundService()
  }

  fun playTrackOrToggle(
    track: NovaMusicTrack,
    queue: List<NovaMusicTrack> = _state.value.queue,
    fromAutoNext: Boolean = false,
  ) {
    val active = _state.value
    if (!fromAutoNext && active.activeTrack?.id == track.id && mediaPlayer != null && !active.isLoading && active.errorMessage == null) {
      togglePlayPause()
      return
    }
    val localFile = track.localFilePath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() && it.length() > 0L }
    if (localFile != null) {
      playTrackFile(track, localFile, queue)
      return
    }
    val resolver = chatAudioResolver
    if (resolver != null) {
      resolver(track)
    } else {
      setError("Аудиофайл недоступен на устройстве")
    }
  }

  fun playTrackFile(
    track: NovaMusicTrack,
    file: File,
    queue: List<NovaMusicTrack> = _state.value.queue,
  ) {
    val cur = _state.value
    if (cur.activeTrack?.id == track.id && mediaPlayer != null && !cur.isLoading) {
      togglePlayPause()
      return
    }
    val cleanQueue = normalizeQueue(track, queue)
    val idx = cleanQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
    releasePlayerOnly()

    if (!requestPlaybackAudioFocus()) {
      Log.w(TAG, "AudioFocus denied; continuing softly or pausing if needed")
    }
    pausedByTransientFocusLoss = false
    isDucked = false

    try {
      val mp = MediaPlayer().apply {
        setWakeMode(appContext, PowerManager.PARTIAL_WAKE_LOCK)
        setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build(),
        )
        setDataSource(file.absolutePath)
        prepare()
        setOnCompletionListener {
          handleTrackCompleted()
        }
        applySpeed(this, cur.playbackSpeed)
        setVolume(0.06f, 0.06f)
        start()
      }
      mediaPlayer = mp
      attachAndApplyEqualizer(mp, cur.eqPreset)
      val totalDuration = mp.duration.toLong().takeIf { it > 0L } ?: track.durationMs.coerceAtLeast(1000L)
      val resolvedTrack = if (track.localFilePath.isBlank() || track.durationMs <= 0L) {
        track.copy(
          localFilePath = file.absolutePath,
          durationMs = if (track.durationMs > 0L) track.durationMs else totalDuration,
        )
      } else {
        track
      }
      val updatedQueue = cleanQueue.map { if (it.id == resolvedTrack.id) resolvedTrack else it }
      _state.value = cur.copy(
        activeTrack = resolvedTrack,
        queue = updatedQueue,
        currentIndex = idx,
        isPlaying = true,
        isLoading = false,
        currentPositionMs = 0L,
        durationMs = totalDuration,
        errorMessage = null,
      )
      startProgressTicker(resolvedTrack.id, totalDuration)
      val fadeMs = if (cur.crossfadeSeconds > 0) cur.crossfadeSeconds * 1000L else 220L
      rampVolumeIn(mp, durationMs = fadeMs)
      syncForegroundService()
    } catch (e: Exception) {
      Log.w(TAG, "Failed to play music track ${track.title}: ${e.message}", e)
      releasePlayerOnly()
      abandonPlaybackAudioFocus()
      _state.value = cur.copy(
        activeTrack = track,
        queue = cleanQueue,
        currentIndex = idx,
        isPlaying = false,
        isLoading = false,
        errorMessage = "Не удалось воспроизвести трек: ${e.localizedMessage ?: "формат не поддерживается"}",
      )
      syncForegroundService()
    }
  }

  fun togglePlayPause() {
    val cur = _state.value
    val active = cur.activeTrack ?: return
    val mp = mediaPlayer
    if (mp == null) {
      playTrackOrToggle(active, cur.queue, fromAutoNext = true)
      return
    }
    if (cur.isPlaying || runCatching { mp.isPlaying }.getOrDefault(false)) {
      pause()
    } else {
      resumeOrPlay()
    }
  }

  fun pause(keepFocus: Boolean = false) {
    val cur = _state.value
    val mp = mediaPlayer ?: return
    if (!cur.isPlaying && !runCatching { mp.isPlaying }.getOrDefault(false)) return
    fadeJob?.cancel()
    progressJob?.cancel()
    _state.value = cur.copy(isPlaying = false)
    if (!keepFocus) {
      pausedByTransientFocusLoss = false
      abandonPlaybackAudioFocus()
    }
    syncForegroundService()
    fadeJob = scope.launch(Dispatchers.Main) {
      val steps = 7
      for (i in steps - 1 downTo 0) {
        if (mediaPlayer !== mp || _state.value.isPlaying) return@launch
        val v = (i.toFloat() / steps).let { it * it }
        runCatching { mp.setVolume(v, v) }
        delay(22L)
      }
      if (mediaPlayer === mp && !_state.value.isPlaying) {
        runCatching {
          if (mp.isPlaying) mp.pause()
          mp.setVolume(1f, 1f)
        }
      }
    }
  }

  fun resumeOrPlay() {
    val cur = _state.value
    val active = cur.activeTrack ?: return
    val mp = mediaPlayer
    if (mp == null) {
      playTrackOrToggle(active, cur.queue, fromAutoNext = true)
      return
    }
    if (cur.isPlaying && runCatching { mp.isPlaying }.getOrDefault(false)) return
    requestPlaybackAudioFocus()
    pausedByTransientFocusLoss = false
    isDucked = false
    runCatching {
      fadeJob?.cancel()
      applySpeed(mp, cur.playbackSpeed)
      mp.setVolume(0.06f, 0.06f)
      if (!mp.isPlaying) mp.start()
      _state.value = cur.copy(isPlaying = true, errorMessage = null)
      startProgressTicker(active.id, cur.durationMs.coerceAtLeast(1L))
      rampVolumeIn(mp, durationMs = 190L)
      syncForegroundService()
    }.onFailure {
      playTrackOrToggle(active, cur.queue, fromAutoNext = true)
    }
  }

  fun playNext() {
    val next = resolveNextTrack() ?: return
    playTrackOrToggle(next, _state.value.queue, fromAutoNext = true)
  }

  fun playPrevious() {
    val prev = resolvePreviousTrackOrRewind() ?: return
    playTrackOrToggle(prev, _state.value.queue, fromAutoNext = true)
  }

  fun seekToFraction(fraction: Float) {
    val cur = _state.value
    if (cur.activeTrack == null || cur.isLoading) return
    val clamped = if (fraction.isNaN()) 0f else fraction.coerceIn(0f, 1f)
    val total = cur.durationMs.coerceAtLeast(1L)
    seekToMs((total * clamped).toLong().coerceIn(0L, total))
  }

  fun seekToMs(positionMs: Long) {
    val mp = mediaPlayer ?: return
    val cur = _state.value
    if (cur.activeTrack == null || cur.isLoading) return
    val total = cur.durationMs.coerceAtLeast(1L)
    val targetMs = positionMs.coerceIn(0L, total)
    runCatching {
      mp.seekTo(targetMs.toInt())
      _state.value = cur.copy(currentPositionMs = targetMs)
      syncForegroundService()
    }
  }

  fun seekByMs(deltaMs: Long) {
    val cur = _state.value
    if (cur.activeTrack == null || cur.isLoading) return
    val total = cur.durationMs.coerceAtLeast(1L)
    val target = (cur.currentPositionMs + deltaMs).coerceIn(0L, total)
    seekToMs(target)
  }

  fun cyclePlaybackSpeed(): Float {
    val cur = _state.value
    val next = nextPlaybackSpeed(cur.playbackSpeed)
    val mp = mediaPlayer
    if (mp != null) {
      val wasPlaying = runCatching { mp.isPlaying }.getOrDefault(false)
      applySpeed(mp, next)
      if (!wasPlaying && cur.activeTrack != null) {
        runCatching { if (mp.isPlaying) mp.pause() }
      }
    }
    _state.value = cur.copy(playbackSpeed = next)
    syncForegroundService()
    return next
  }

  fun toggleShuffle(): Boolean {
    val next = !_state.value.shuffleEnabled
    _state.value = _state.value.copy(shuffleEnabled = next)
    return next
  }

  fun cycleRepeat(): MusicRepeatMode {
    val next = cycleRepeatMode(_state.value.repeatMode)
    _state.value = _state.value.copy(repeatMode = next)
    return next
  }

  fun setEqPreset(preset: MusicEqPreset) {
    val presetBands = when (preset) {
      MusicEqPreset.BALANCED -> listOf(0f, 0f, 0f, 0f, 0f)
      MusicEqPreset.BASS_BOOST -> listOf(0.55f, 0.35f, -0.08f, 0.05f, 0.15f)
      MusicEqPreset.VOCAL_CLEAR -> listOf(-0.2f, 0.1f, 0.45f, 0.3f, 0.2f)
      MusicEqPreset.NIGHT_CLUB -> listOf(0.45f, 0.25f, 0.08f, 0.3f, 0.45f)
      MusicEqPreset.ACOUSTIC -> listOf(0.2f, 0.15f, 0.25f, 0.2f, 0.28f)
      MusicEqPreset.CUSTOM -> _state.value.customEqBands
    }
    _state.value = _state.value.copy(eqPreset = preset, customEqBands = presetBands)
    mediaPlayer?.let { attachAndApplyEqualizer(it, preset) }
  }

  fun setCustomEqBand(bandIndex: Int, normalizedLevel: Float) {
    val current = _state.value.customEqBands.toMutableList()
    while (current.size < 5) current.add(0f)
    if (bandIndex !in 0..4) return
    current[bandIndex] = normalizedLevel.coerceIn(-1f, 1f)
    _state.value = _state.value.copy(eqPreset = MusicEqPreset.CUSTOM, customEqBands = current)
    mediaPlayer?.let { attachAndApplyEqualizer(it, MusicEqPreset.CUSTOM) }
  }

  fun setCrossfadeSeconds(seconds: Int) {
    _state.value = _state.value.copy(crossfadeSeconds = seconds.coerceIn(0, 8))
  }

  fun setSleepTimerMinutes(minutes: Int?) {
    sleepTimerJob?.cancel()
    sleepTimerJob = null
    if (minutes == null || minutes <= 0) {
      mediaPlayer?.let { mp -> runCatching { mp.setVolume(if (isDucked) 0.3f else 1f, if (isDucked) 0.3f else 1f) } }
      _state.value = _state.value.copy(
        sleepTimerRemainingSec = 0,
        sleepTimerStopAfterTrack = false,
      )
      return
    }
    var remaining = minutes.coerceIn(1, 180) * 60
    _state.value = _state.value.copy(
      sleepTimerRemainingSec = remaining,
      sleepTimerStopAfterTrack = false,
    )
    sleepTimerJob = scope.launch(Dispatchers.Main) {
      while (isActive && remaining > 0) {
        delay(1000L)
        remaining -= 1
        _state.value = _state.value.copy(sleepTimerRemainingSec = remaining)
        if (remaining in 1..5 && _state.value.isPlaying) {
          val ratio = (remaining / 5f).coerceIn(0.05f, 1f)
          val vol = ratio * ratio * (if (isDucked) 0.3f else 1f)
          mediaPlayer?.let { mp -> runCatching { mp.setVolume(vol, vol) } }
        }
      }
      if (isActive && remaining <= 0) {
        _state.value = _state.value.copy(sleepTimerRemainingSec = 0, isPlaying = false)
        progressJob?.cancel()
        fadeJob?.cancel()
        abandonPlaybackAudioFocus()
        syncForegroundService()
        val mp = mediaPlayer
        if (mp != null) {
          fadeJob = scope.launch(Dispatchers.Main) {
            val steps = 8
            for (i in steps - 1 downTo 0) {
              if (mediaPlayer !== mp || _state.value.isPlaying) return@launch
              val v = (i.toFloat() / steps).let { it * it }
              runCatching { mp.setVolume(v, v) }
              delay(35L)
            }
            if (mediaPlayer === mp && !_state.value.isPlaying) {
              runCatching {
                if (mp.isPlaying) mp.pause()
                mp.setVolume(1f, 1f)
              }
            }
          }
        }
      }
    }
  }

  fun toggleStopAfterCurrentTrack(): Boolean {
    sleepTimerJob?.cancel()
    sleepTimerJob = null
    val next = !_state.value.sleepTimerStopAfterTrack
    _state.value = _state.value.copy(
      sleepTimerStopAfterTrack = next,
      sleepTimerRemainingSec = 0,
    )
    return next
  }

  fun resolveNextTrack(): NovaMusicTrack? {
    val cur = _state.value
    if (cur.queue.isEmpty()) return null
    val nextIdx = nextTrackIndex(
      currentIndex = cur.currentIndex,
      queueSize = cur.queue.size,
      shuffleEnabled = cur.shuffleEnabled,
      repeatMode = if (cur.repeatMode == MusicRepeatMode.ONE) MusicRepeatMode.ALL else cur.repeatMode,
    )
    return if (nextIdx in cur.queue.indices) cur.queue[nextIdx] else null
  }

  fun resolvePreviousTrackOrRewind(): NovaMusicTrack? {
    val cur = _state.value
    if (cur.activeTrack != null && cur.currentPositionMs > 3500L && mediaPlayer != null) {
      seekToFraction(0f)
      return null
    }
    if (cur.queue.isEmpty()) return null
    val prevIdx = previousTrackIndex(
      currentIndex = cur.currentIndex,
      queueSize = cur.queue.size,
      repeatMode = cur.repeatMode,
    )
    return if (prevIdx in cur.queue.indices) cur.queue[prevIdx] else null
  }

  fun updateQueue(tracks: List<NovaMusicTrack>) {
    val cur = _state.value
    val active = cur.activeTrack
    if (active == null) {
      _state.value = cur.copy(queue = tracks.distinctBy { it.id })
      return
    }
    val merged = normalizeQueue(active, tracks)
    val newIdx = merged.indexOfFirst { it.id == active.id }.coerceAtLeast(0)
    _state.value = cur.copy(queue = merged, currentIndex = newIdx)
  }

  fun removeFromQueue(trackId: String) {
    val cur = _state.value
    if (cur.activeTrack?.id == trackId) {
      val next = resolveNextTrack()?.takeIf { it.id != trackId }
      val remaining = cur.queue.filterNot { it.id == trackId }
      if (next != null) {
        _state.value = cur.copy(queue = remaining)
        playTrackOrToggle(next, remaining, fromAutoNext = true)
      } else {
        stopAndClear()
      }
      return
    }
    val remaining = cur.queue.filterNot { it.id == trackId }
    val newIdx = cur.activeTrack?.let { act -> remaining.indexOfFirst { it.id == act.id } } ?: -1
    _state.value = cur.copy(queue = remaining, currentIndex = newIdx)
  }

  fun extractAlbumArt(trackId: String, filePath: String): Bitmap? {
    if (trackId.isBlank() || filePath.isBlank()) return null
    synchronized(albumArtCache) {
      albumArtCache.get(trackId)?.let { return it }
    }
    val bmp = runCatching {
      val file = File(filePath)
      if (!file.exists()) return@runCatching null
      val retriever = MediaMetadataRetriever()
      try {
        retriever.setDataSource(file.absolutePath)
        val embedded = retriever.embeddedPicture ?: return@runCatching null
        BitmapFactory.decodeByteArray(embedded, 0, embedded.size)
      } finally {
        runCatching { retriever.release() }
      }
    }.getOrNull() ?: return null
    synchronized(albumArtCache) {
      albumArtCache.put(trackId, bmp)
    }
    return bmp
  }

  fun setError(message: String) {
    releasePlayerOnly()
    abandonPlaybackAudioFocus()
    _state.value = _state.value.copy(
      isLoading = false,
      isPlaying = false,
      errorMessage = message,
    )
    syncForegroundService()
  }

  fun stopAndClear(notifyService: Boolean = true) {
    sleepTimerJob?.cancel()
    sleepTimerJob = null
    fadeJob?.cancel()
    fadeJob = null
    progressJob?.cancel()
    progressJob = null
    closingFadeJob?.cancel()
    pausedByTransientFocusLoss = false
    isDucked = false
    abandonPlaybackAudioFocus()
    val closingMp = mediaPlayer
    val closingEq = equalizer
    mediaPlayer = null
    equalizer = null
    _state.value = NovaMusicPlayerState(
      playbackSpeed = _state.value.playbackSpeed,
      shuffleEnabled = _state.value.shuffleEnabled,
      repeatMode = _state.value.repeatMode,
      eqPreset = _state.value.eqPreset,
    )
    if (notifyService) {
      NovaMusicForegroundService.stop(appContext)
    }
    if (closingMp != null) {
      closingFadeJob = scope.launch(Dispatchers.Main) {
        try {
          val playing = runCatching { closingMp.isPlaying }.getOrDefault(false)
          if (playing) {
            for (i in 6 downTo 0) {
              val v = (i / 6f).let { it * it }
              runCatching { closingMp.setVolume(v, v) }
              delay(22L)
            }
          }
        } finally {
          runCatching { closingEq?.release() }
          runCatching {
            if (closingMp.isPlaying) closingMp.stop()
            closingMp.reset()
            closingMp.release()
          }
        }
      }
    } else {
      runCatching { closingEq?.release() }
    }
  }

  private fun handleTrackCompleted() {
    val cur = _state.value
    if (cur.sleepTimerStopAfterTrack) {
      progressJob?.cancel()
      abandonPlaybackAudioFocus()
      _state.value = cur.copy(
        isPlaying = false,
        currentPositionMs = cur.durationMs,
        sleepTimerStopAfterTrack = false,
      )
      syncForegroundService()
      return
    }
    val active = cur.activeTrack
    if (cur.repeatMode == MusicRepeatMode.ONE && mediaPlayer != null && active != null) {
      runCatching {
        mediaPlayer?.seekTo(0)
        mediaPlayer?.start()
        _state.value = cur.copy(isPlaying = true, currentPositionMs = 0L)
        startProgressTicker(active.id, cur.durationMs.coerceAtLeast(1L))
        syncForegroundService()
      }
      return
    }
    val nextIdx = nextTrackIndex(
      currentIndex = cur.currentIndex,
      queueSize = cur.queue.size,
      shuffleEnabled = cur.shuffleEnabled,
      repeatMode = cur.repeatMode,
    )
    val nextTrack = cur.queue.getOrNull(nextIdx)
    if (nextTrack != null) {
      playTrackOrToggle(nextTrack, cur.queue, fromAutoNext = true)
    } else {
      progressJob?.cancel()
      abandonPlaybackAudioFocus()
      _state.value = cur.copy(isPlaying = false, currentPositionMs = cur.durationMs)
      syncForegroundService()
    }
  }

  private fun syncForegroundService() {
    if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return
    val st = _state.value
    if (st.activeTrack != null) {
      NovaMusicForegroundService.syncState(appContext)
    } else {
      NovaMusicForegroundService.stop(appContext)
    }
  }

  @Suppress("DEPRECATION")
  private fun requestPlaybackAudioFocus(): Boolean {
    val am = audioManager ?: return true
    if (hasAudioFocus) return true
    val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build(),
        )
        .setAcceptsDelayedFocusGain(true)
        .setWillPauseWhenDucked(false)
        .setOnAudioFocusChangeListener(audioFocusListener)
        .build()
      audioFocusRequest = req
      am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    } else {
      am.requestAudioFocus(
        audioFocusListener,
        AudioManager.STREAM_MUSIC,
        AudioManager.AUDIOFOCUS_GAIN,
      ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }
    hasAudioFocus = granted
    return granted
  }

  @Suppress("DEPRECATION")
  private fun abandonPlaybackAudioFocus() {
    val am = audioManager ?: return
    if (!hasAudioFocus && audioFocusRequest == null) return
    hasAudioFocus = false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      audioFocusRequest?.let { req ->
        runCatching { am.abandonAudioFocusRequest(req) }
      }
      audioFocusRequest = null
    } else {
      runCatching { am.abandonAudioFocus(audioFocusListener) }
    }
  }

  private fun normalizeQueue(track: NovaMusicTrack, queue: List<NovaMusicTrack>): List<NovaMusicTrack> {
    val distinct = queue.distinctBy { it.id }
    return if (distinct.any { it.id == track.id }) distinct else listOf(track) + distinct
  }

  private fun applySpeed(mp: MediaPlayer, speed: Float) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      runCatching {
        val params = (mp.playbackParams ?: PlaybackParams()).setSpeed(speed)
        mp.playbackParams = params
      }
    }
  }

  private fun attachAndApplyEqualizer(mp: MediaPlayer, preset: MusicEqPreset) {
    runCatching {
      val eq = equalizer ?: Equalizer(0, mp.audioSessionId).also {
        it.enabled = true
        equalizer = it
      }
      val bandCount = eq.numberOfBands.toInt().coerceAtLeast(0)
      if (bandCount <= 0) return@runCatching
      val range = eq.bandLevelRange
      val minLvl = range.getOrNull(0)?.toInt() ?: -1500
      val maxLvl = range.getOrNull(1)?.toInt() ?: 1500
      val customBands = _state.value.customEqBands
      if (preset == MusicEqPreset.CUSTOM) {
        for (b in 0 until bandCount) {
          val mappedIdx = if (bandCount == 1) 0 else (b * (customBands.size - 1) / (bandCount - 1)).coerceIn(0, customBands.lastIndex)
          val normalized = customBands.getOrElse(mappedIdx) { 0f }.coerceIn(-1f, 1f)
          val target = if (normalized >= 0f) (normalized * maxLvl).toInt() else (normalized * -minLvl).toInt()
          eq.setBandLevel(b.toShort(), target.coerceIn(minLvl, maxLvl).toShort())
        }
        return@runCatching
      }
      val (bassOffset, midOffset, trebleOffset) = when (preset) {
        MusicEqPreset.BALANCED -> Triple(0, 0, 0)
        MusicEqPreset.BASS_BOOST -> Triple(650, -100, 180)
        MusicEqPreset.VOCAL_CLEAR -> Triple(-200, 520, 260)
        MusicEqPreset.NIGHT_CLUB -> Triple(520, 120, 540)
        MusicEqPreset.ACOUSTIC -> Triple(220, 280, 320)
        MusicEqPreset.CUSTOM -> Triple(0, 0, 0)
      }
      for (b in 0 until bandCount) {
        val target = when {
          b == 0 || (bandCount >= 4 && b == 1) -> bassOffset
          b == bandCount - 1 -> trebleOffset
          else -> midOffset
        }
        eq.setBandLevel(b.toShort(), target.coerceIn(minLvl, maxLvl).toShort())
      }
    }
  }

  private fun rampVolumeIn(mp: MediaPlayer, durationMs: Long = 200L) {
    fadeJob?.cancel()
    fadeJob = scope.launch(Dispatchers.Main) {
      val targetVol = if (isDucked) 0.22f else 1f
      val steps = 8
      val stepDelay = (durationMs / steps).coerceAtLeast(15L)
      for (i in 1..steps) {
        if (mediaPlayer !== mp || !_state.value.isPlaying) return@launch
        val t = i.toFloat() / steps
        val eased = (1f - (1f - t) * (1f - t)) * targetVol
        runCatching { mp.setVolume(eased, eased) }
        if (i < steps) delay(stepDelay)
      }
    }
  }

  private fun releasePlayerOnly() {
    fadeJob?.cancel()
    fadeJob = null
    closingFadeJob?.cancel()
    closingFadeJob = null
    progressJob?.cancel()
    progressJob = null
    runCatching {
      equalizer?.release()
    }
    equalizer = null
    try {
      mediaPlayer?.apply {
        if (isPlaying) stop()
        reset()
        release()
      }
    } catch (_: Exception) {
    } finally {
      mediaPlayer = null
    }
  }

  private fun startProgressTicker(trackId: String, totalDurationMs: Long) {
    progressJob?.cancel()
    progressJob = scope.launch(Dispatchers.Main) {
      while (isActive && mediaPlayer != null && _state.value.activeTrack?.id == trackId) {
        val mp = mediaPlayer ?: break
        val playing = runCatching { mp.isPlaying }.getOrDefault(false)
        if (!playing) {
          if (_state.value.isPlaying) {
            delay(40L)
            continue
          }
          break
        }
        val pos = runCatching { mp.currentPosition.toLong().coerceAtLeast(0L) }.getOrDefault(0L)
        _state.value = _state.value.copy(
          currentPositionMs = pos.coerceAtMost(totalDurationMs),
        )
        delay(80L)
      }
    }
  }

  companion object {
    private const val TAG = "NovaMusicPlayer"

    @Volatile
    private var singletonInstance: NovaMusicPlayerManager? = null

    fun getInstance(context: Context): NovaMusicPlayerManager {
      return singletonInstance ?: synchronized(this) {
        singletonInstance ?: NovaMusicPlayerManager(context.applicationContext).also {
          singletonInstance = it
        }
      }
    }

    fun nextTrackIndex(
      currentIndex: Int,
      queueSize: Int,
      shuffleEnabled: Boolean,
      repeatMode: MusicRepeatMode,
      random: Random = Random.Default,
    ): Int {
      if (queueSize <= 0) return -1
      if (repeatMode == MusicRepeatMode.ONE && currentIndex in 0 until queueSize) {
        return currentIndex
      }
      if (shuffleEnabled && queueSize > 1) {
        var candidate = currentIndex
        repeat(6) {
          val next = random.nextInt(queueSize)
          if (next != currentIndex) {
            candidate = next
            return candidate
          }
        }
        return (currentIndex + 1) % queueSize
      }
      val sequential = currentIndex + 1
      return when {
        sequential < queueSize -> sequential
        repeatMode == MusicRepeatMode.ALL -> 0
        else -> -1
      }
    }

    fun previousTrackIndex(
      currentIndex: Int,
      queueSize: Int,
      repeatMode: MusicRepeatMode,
    ): Int {
      if (queueSize <= 0) return -1
      val prev = currentIndex - 1
      return when {
        prev >= 0 -> prev
        repeatMode == MusicRepeatMode.ALL -> queueSize - 1
        else -> 0
      }
    }

    fun nextPlaybackSpeed(current: Float): Float = when {
      current < 1.15f -> 1.25f
      current < 1.40f -> 1.5f
      current < 1.85f -> 2.0f
      else -> 1.0f
    }

    fun formatSpeedLabel(speed: Float): String = when {
      speed >= 1.9f -> "2x"
      speed >= 1.4f -> "1.5x"
      speed >= 1.2f -> "1.25x"
      else -> "1x"
    }

    fun cycleRepeatMode(current: MusicRepeatMode): MusicRepeatMode = when (current) {
      MusicRepeatMode.OFF -> MusicRepeatMode.ALL
      MusicRepeatMode.ALL -> MusicRepeatMode.ONE
      MusicRepeatMode.ONE -> MusicRepeatMode.OFF
    }

    fun formatTrackTime(durationMs: Long): String {
      val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
      val mins = totalSeconds / 60L
      val secs = totalSeconds % 60L
      return String.format(Locale.US, "%d:%02d", mins, secs)
    }
  }
}
