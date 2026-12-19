package com.example.audio

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.NovaMusicPlayerState
import com.example.data.remote.NovaNotifications

class NovaMusicForegroundService : Service() {
  private var mediaSession: MediaSession? = null
  private var noisyReceiverRegistered = false
  private var isForegroundStarted = false
  private var fallbackArtwork: Bitmap? = null

  private val becomingNoisyReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
      if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
        NovaMusicPlayerManager.getInstance(applicationContext).pause()
      }
    }
  }

  override fun onCreate() {
    super.onCreate()
    NovaNotifications.ensureMusicChannel(this)
    initMediaSession()
    registerBecomingNoisyReceiver()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    NovaNotifications.ensureMusicChannel(this)
    val playerManager = NovaMusicPlayerManager.getInstance(applicationContext)

    when (intent?.action) {
      ACTION_PLAY_PAUSE -> playerManager.togglePlayPause()
      ACTION_NEXT -> playerManager.playNext()
      ACTION_PREVIOUS -> playerManager.playPrevious()
      ACTION_STOP -> {
        ensurePlaceholderForegroundIfNeeded()
        playerManager.stopAndClear(notifyService = false)
        stopForegroundAndSelf()
        return START_NOT_STICKY
      }
    }

    val state = playerManager.state.value
    val activeTrack = state.activeTrack
    if (activeTrack == null) {
      ensurePlaceholderForegroundIfNeeded()
      stopForegroundAndSelf()
      return START_NOT_STICKY
    }

    updateMediaSession(playerManager, state)
    val notification = buildMediaNotification(playerManager, state)

    if (state.isPlaying || state.isLoading || !isForegroundStarted) {
      val startedOk = startMediaForeground(notification)
      if (!startedOk) {
        postNotificationOnly(notification)
      } else {
        isForegroundStarted = true
      }
      if (!state.isPlaying && !state.isLoading) {
        // Detach foreground so paused notification remains swipeable/interactive,
        // while keeping the service and MediaSession alive for headset/lockscreen resume.
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
        isForegroundStarted = false
        postNotificationOnly(notification)
      }
    } else {
      ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
      isForegroundStarted = false
      postNotificationOnly(notification)
    }

    return START_NOT_STICKY
  }

  override fun onTaskRemoved(rootIntent: Intent?) {
    val state = NovaMusicPlayerManager.getInstance(applicationContext).state.value
    if (state.activeTrack == null || !state.isPlaying) {
      stopForegroundAndSelf()
    }
    super.onTaskRemoved(rootIntent)
  }

  override fun onDestroy() {
    unregisterBecomingNoisyReceiver()
    runCatching {
      mediaSession?.isActive = false
      mediaSession?.release()
    }
    mediaSession = null
    fallbackArtwork = null
    super.onDestroy()
  }

  private fun initMediaSession() {
    val session = MediaSession(this, "NotechatMusicSession")
    val playerManager = NovaMusicPlayerManager.getInstance(applicationContext)

    val launchIntent = Intent(this, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(NovaNotifications.EXTRA_OPEN_PLAYER, true)
    }
    val sessionActivityPending = PendingIntent.getActivity(
      this,
      REQUEST_OPEN_PLAYER,
      launchIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    session.setSessionActivity(sessionActivityPending)
    session.setCallback(
      object : MediaSession.Callback() {
        override fun onPlay() {
          playerManager.resumeOrPlay()
        }

        override fun onPause() {
          playerManager.pause()
        }

        override fun onSkipToNext() {
          playerManager.playNext()
        }

        override fun onSkipToPrevious() {
          playerManager.playPrevious()
        }

        override fun onSeekTo(pos: Long) {
          playerManager.seekToMs(pos)
        }

        override fun onStop() {
          playerManager.stopAndClear(notifyService = true)
        }
      },
    )
    session.isActive = true
    mediaSession = session
  }

  private fun updateMediaSession(
    playerManager: NovaMusicPlayerManager,
    state: NovaMusicPlayerState,
  ) {
    val session = mediaSession ?: return
    val track = state.activeTrack ?: return
    val artwork = playerManager.extractAlbumArt(track.id, track.localFilePath) ?: getOrCreateFallbackArtwork()
    val duration = state.durationMs.takeIf { it > 0L } ?: track.durationMs.coerceAtLeast(0L)

    val metadata = MediaMetadata.Builder()
      .putString(MediaMetadata.METADATA_KEY_TITLE, track.title.ifBlank { "Без названия" })
      .putString(MediaMetadata.METADATA_KEY_ARTIST, track.artist.ifBlank { "Notechat" })
      .putLong(MediaMetadata.METADATA_KEY_DURATION, duration)
      .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, artwork)
      .putBitmap(MediaMetadata.METADATA_KEY_ART, artwork)
      .build()
    session.setMetadata(metadata)

    val pbStateCode = when {
      state.isLoading -> PlaybackState.STATE_BUFFERING
      state.isPlaying -> PlaybackState.STATE_PLAYING
      else -> PlaybackState.STATE_PAUSED
    }
    val actions = PlaybackState.ACTION_PLAY or
      PlaybackState.ACTION_PAUSE or
      PlaybackState.ACTION_PLAY_PAUSE or
      PlaybackState.ACTION_SKIP_TO_NEXT or
      PlaybackState.ACTION_SKIP_TO_PREVIOUS or
      PlaybackState.ACTION_SEEK_TO or
      PlaybackState.ACTION_STOP

    val playbackState = PlaybackState.Builder()
      .setActions(actions)
      .setState(
        pbStateCode,
        state.currentPositionMs.coerceAtLeast(0L),
        if (state.isPlaying) state.playbackSpeed else 0f,
      )
      .build()
    session.setPlaybackState(playbackState)
    session.isActive = true
  }

  @Suppress("DEPRECATION")
  private fun buildMediaNotification(
    playerManager: NovaMusicPlayerManager,
    state: NovaMusicPlayerState,
  ): Notification {
    val track = state.activeTrack
    val openIntent = Intent(this, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(NovaNotifications.EXTRA_OPEN_PLAYER, true)
    }
    val openPending = PendingIntent.getActivity(
      this,
      REQUEST_OPEN_PLAYER,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val prevPending = serviceActionPendingIntent(ACTION_PREVIOUS, 101)
    val playPausePending = serviceActionPendingIntent(ACTION_PLAY_PAUSE, 102)
    val nextPending = serviceActionPendingIntent(ACTION_NEXT, 103)
    val stopPending = serviceActionPendingIntent(ACTION_STOP, 104)

    val artwork = track?.let { playerManager.extractAlbumArt(it.id, it.localFilePath) }
      ?: getOrCreateFallbackArtwork()

    val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Notification.Builder(this, NovaNotifications.MUSIC_CHANNEL_ID)
    } else {
      Notification.Builder(this)
    }

    val title = track?.title?.ifBlank { "Музыка" } ?: "Музыкальный плеер"
    val subtitle = when {
      state.isLoading -> "Загрузка • ${track?.artist.orEmpty().ifBlank { "Notechat" }}"
      else -> track?.artist?.ifBlank { "Notechat" } ?: "Notechat"
    }

    builder
      .setSmallIcon(R.drawable.ic_stat_notechat)
      .setContentTitle(title)
      .setContentText(subtitle)
      .setLargeIcon(artwork)
      .setContentIntent(openPending)
      .setDeleteIntent(stopPending)
      .setVisibility(Notification.VISIBILITY_PUBLIC)
      .setOngoing(state.isPlaying || state.isLoading)
      .setOnlyAlertOnce(true)
      .setShowWhen(false)
      .addAction(
        Notification.Action.Builder(
          android.R.drawable.ic_media_previous,
          "Предыдущий",
          prevPending,
        ).build(),
      )
      .addAction(
        Notification.Action.Builder(
          if (state.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
          if (state.isPlaying) "Пауза" else "Играть",
          playPausePending,
        ).build(),
      )
      .addAction(
        Notification.Action.Builder(
          android.R.drawable.ic_media_next,
          "Следующий",
          nextPending,
        ).build(),
      )
      .addAction(
        Notification.Action.Builder(
          android.R.drawable.ic_menu_close_clear_cancel,
          "Закрыть",
          stopPending,
        ).build(),
      )

    mediaSession?.sessionToken?.let { token ->
      val mediaStyle = Notification.MediaStyle()
        .setMediaSession(token)
        .setShowActionsInCompactView(0, 1, 2)
      builder.style = mediaStyle
    }

    return builder.build()
  }

  private fun serviceActionPendingIntent(actionName: String, requestCode: Int): PendingIntent {
    val intent = Intent(this, NovaMusicForegroundService::class.java).apply {
      action = actionName
    }
    return PendingIntent.getService(
      this,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun startMediaForeground(notification: Notification): Boolean {
    return runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        ServiceCompat.startForeground(
          this,
          NOTIFICATION_ID,
          notification,
          ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
      } else {
        @Suppress("DEPRECATION")
        startForeground(NOTIFICATION_ID, notification)
      }
      true
    }.getOrDefault(false)
  }

  @Suppress("DEPRECATION")
  private fun ensurePlaceholderForegroundIfNeeded() {
    if (isForegroundStarted) return
    val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Notification.Builder(this, NovaNotifications.MUSIC_CHANNEL_ID)
    } else {
      Notification.Builder(this)
    }
    val placeholder = builder
      .setSmallIcon(R.drawable.ic_stat_notechat)
      .setContentTitle("Notechat")
      .setContentText("Остановка плеера")
      .build()
    if (startMediaForeground(placeholder)) {
      isForegroundStarted = true
    }
  }

  private fun postNotificationOnly(notification: Notification) {
    if (!NovaNotifications.hasNotificationPermission(this)) return
    runCatching {
      NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
    }
  }

  private fun stopForegroundAndSelf() {
    isForegroundStarted = false
    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    runCatching { NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID) }
    stopSelf()
  }

  private fun registerBecomingNoisyReceiver() {
    if (noisyReceiverRegistered) return
    runCatching {
      val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
      ContextCompat.registerReceiver(
        this,
        becomingNoisyReceiver,
        filter,
        ContextCompat.RECEIVER_EXPORTED,
      )
      noisyReceiverRegistered = true
    }
  }

  private fun unregisterBecomingNoisyReceiver() {
    if (!noisyReceiverRegistered) return
    runCatching { unregisterReceiver(becomingNoisyReceiver) }
    noisyReceiverRegistered = false
  }

  private fun getOrCreateFallbackArtwork(): Bitmap {
    fallbackArtwork?.let { return it }
    val size = 256
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(
        0f,
        0f,
        size.toFloat(),
        size.toFloat(),
        intArrayOf(0xFF0EA5E9.toInt(), 0xFF6366F1.toInt(), 0xFF1E1B4B.toInt()),
        null,
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), 42f, 42f, paint)
    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 10f
      color = 0x55FFFFFF
    }
    canvas.drawCircle(size / 2f, size / 2f, size * 0.28f, ringPaint)
    val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFFFFFFFF.toInt()
    }
    canvas.drawCircle(size / 2f, size / 2f, size * 0.08f, centerPaint)
    fallbackArtwork = bmp
    return bmp
  }

  companion object {
    const val NOTIFICATION_ID = 90551
    private const val REQUEST_OPEN_PLAYER = 90552

    const val ACTION_SYNC = "com.example.audio.music.ACTION_SYNC"
    const val ACTION_PLAY_PAUSE = "com.example.audio.music.ACTION_PLAY_PAUSE"
    const val ACTION_NEXT = "com.example.audio.music.ACTION_NEXT"
    const val ACTION_PREVIOUS = "com.example.audio.music.ACTION_PREVIOUS"
    const val ACTION_STOP = "com.example.audio.music.ACTION_STOP"

    fun syncState(context: Context) {
      val appCtx = context.applicationContext
      NovaNotifications.ensureMusicChannel(appCtx)
      val intent = Intent(appCtx, NovaMusicForegroundService::class.java).apply {
        action = ACTION_SYNC
      }
      runCatching {
        ContextCompat.startForegroundService(appCtx, intent)
      }
    }

    fun stop(context: Context) {
      val appCtx = context.applicationContext
      runCatching {
        appCtx.stopService(Intent(appCtx, NovaMusicForegroundService::class.java))
        NotificationManagerCompat.from(appCtx).cancel(NOTIFICATION_ID)
      }
    }
  }
}
