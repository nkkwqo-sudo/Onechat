package com.example.audio

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.remote.NovaNotifications
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed interface CallServiceAction {
  val callId: String

  data class ToggleMic(override val callId: String) : CallServiceAction
  data class ToggleSpeaker(override val callId: String) : CallServiceAction
  data class Hangup(override val callId: String) : CallServiceAction
  data class Expand(override val callId: String) : CallServiceAction
}

object NovaCallServiceBridge {
  private val _actionEvents = MutableSharedFlow<CallServiceAction>(extraBufferCapacity = 16)
  val actionEvents: SharedFlow<CallServiceAction> = _actionEvents.asSharedFlow()

  fun emit(action: CallServiceAction) {
    _actionEvents.tryEmit(action)
  }
}

class NovaCallForegroundService : Service() {
  private var wakeLock: PowerManager.WakeLock? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    val action = intent?.action.orEmpty()
    val callId = intent?.getStringExtra(EXTRA_CALL_ID).orEmpty()

    when (action) {
      ACTION_TOGGLE_MIC -> {
        if (callId.isNotBlank()) NovaCallServiceBridge.emit(CallServiceAction.ToggleMic(callId))
        return START_NOT_STICKY
      }
      ACTION_TOGGLE_SPEAKER -> {
        if (callId.isNotBlank()) NovaCallServiceBridge.emit(CallServiceAction.ToggleSpeaker(callId))
        return START_NOT_STICKY
      }
      ACTION_HANGUP -> {
        if (callId.isNotBlank()) NovaCallServiceBridge.emit(CallServiceAction.Hangup(callId))
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
        return START_NOT_STICKY
      }
      ACTION_STOP -> {
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
        return START_NOT_STICKY
      }
    }

    val peerName = intent?.getStringExtra(EXTRA_PEER_NAME).orEmpty().ifBlank { "Участник Notechat" }
    val isActive = intent?.getBooleanExtra(EXTRA_IS_ACTIVE, false) ?: false
    val isMuted = intent?.getBooleanExtra(EXTRA_IS_MUTED, false) ?: false
    val isSpeakerOn = intent?.getBooleanExtra(EXTRA_IS_SPEAKER_ON, false) ?: false
    val routeLabel = intent?.getStringExtra(EXTRA_ROUTE_LABEL).orEmpty()
    val startedAtMs = intent?.getLongExtra(EXTRA_STARTED_AT_MS, System.currentTimeMillis())
      ?: System.currentTimeMillis()

    ensureOngoingChannel(this)
    val notification = buildOngoingNotification(
      context = this,
      callId = callId,
      peerName = peerName,
      isActive = isActive,
      isMuted = isMuted,
      isSpeakerOn = isSpeakerOn,
      routeLabel = routeLabel,
      startedAtMs = startedAtMs,
    )

    val hasMicPerm = ContextCompat.checkSelfPermission(
      this,
      Manifest.permission.RECORD_AUDIO,
    ) == PackageManager.PERMISSION_GRANTED

    val startedForeground = runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && hasMicPerm) {
        ServiceCompat.startForeground(
          this,
          NOTIFICATION_ID,
          notification,
          ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
        )
        true
      } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        @Suppress("DEPRECATION")
        startForeground(NOTIFICATION_ID, notification)
        true
      } else {
        false
      }
    }.getOrDefault(false)

    if (startedForeground) {
      acquireWakeLock()
    } else {
      stopSelf()
    }
    return START_NOT_STICKY
  }

  override fun onDestroy() {
    releaseWakeLock()
    super.onDestroy()
  }

  private fun acquireWakeLock() {
    runCatching {
      if (wakeLock?.isHeld == true) return
      val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
      wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Notechat::OngoingCallWakeLock").apply {
        setReferenceCounted(false)
        acquire(2 * 60 * 60 * 1000L)
      }
    }
  }

  private fun releaseWakeLock() {
    runCatching {
      if (wakeLock?.isHeld == true) {
        wakeLock?.release()
      }
    }
    wakeLock = null
  }

  private fun buildOngoingNotification(
    context: Context,
    callId: String,
    peerName: String,
    isActive: Boolean,
    isMuted: Boolean,
    isSpeakerOn: Boolean,
    routeLabel: String,
    startedAtMs: Long,
  ): Notification {
    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(NovaNotifications.EXTRA_CALL_ID, callId)
      putExtra(NovaNotifications.EXTRA_CALL_ACTION, NovaNotifications.ACTION_CALL_EXPAND)
    }
    val openPending = PendingIntent.getActivity(
      context,
      ("ongoing_open_$callId").hashCode(),
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val muteIntent = Intent(context, NovaCallForegroundService::class.java).apply {
      action = ACTION_TOGGLE_MIC
      putExtra(EXTRA_CALL_ID, callId)
    }
    val mutePending = PendingIntent.getService(
      context,
      ("ongoing_mute_$callId").hashCode(),
      muteIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val speakerIntent = Intent(context, NovaCallForegroundService::class.java).apply {
      action = ACTION_TOGGLE_SPEAKER
      putExtra(EXTRA_CALL_ID, callId)
    }
    val speakerPending = PendingIntent.getService(
      context,
      ("ongoing_speaker_$callId").hashCode(),
      speakerIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val hangupIntent = Intent(context, NovaCallForegroundService::class.java).apply {
      action = ACTION_HANGUP
      putExtra(EXTRA_CALL_ID, callId)
    }
    val hangupPending = PendingIntent.getService(
      context,
      ("ongoing_hangup_$callId").hashCode(),
      hangupIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val micText = if (isMuted) "Микр. выкл" else "Микр. вкл"
    val outputText = routeLabel.ifBlank { if (isSpeakerOn) "Динамик" else "Телефон" }
    val statusLine = if (isActive) {
      "Фоновый звонок • $micText • $outputText"
    } else {
      "Соединение… • $micText"
    }

    val builder = NotificationCompat.Builder(context, ONGOING_CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle(peerName)
      .setContentText(statusLine)
      .setCategory(NotificationCompat.CATEGORY_CALL)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setSilent(true)
      .setContentIntent(openPending)
      .addAction(0, if (isMuted) "Вкл. микр" else "Без звука", mutePending)
      .addAction(0, if (isSpeakerOn) "Трубка" else "Динамик", speakerPending)
      .addAction(0, "Сброс", hangupPending)

    if (isActive && startedAtMs > 0L) {
      builder.setWhen(startedAtMs)
      builder.setUsesChronometer(true)
      builder.setShowWhen(true)
    }

    return builder.build()
  }

  companion object {
    const val ONGOING_CHANNEL_ID = "nova_ongoing_call_channel"
    private const val ONGOING_CHANNEL_NAME = "Активный звонок Notechat"
    private const val ONGOING_CHANNEL_DESC = "Уведомление и фоновая работа голосовых звонков"
    private const val NOTIFICATION_ID = 90451

    const val ACTION_START_OR_UPDATE = "com.example.audio.action.START_OR_UPDATE"
    const val ACTION_TOGGLE_MIC = "com.example.audio.action.TOGGLE_MIC"
    const val ACTION_TOGGLE_SPEAKER = "com.example.audio.action.TOGGLE_SPEAKER"
    const val ACTION_HANGUP = "com.example.audio.action.HANGUP"
    const val ACTION_STOP = "com.example.audio.action.STOP"

    const val EXTRA_CALL_ID = "extra_call_id"
    const val EXTRA_PEER_NAME = "extra_peer_name"
    const val EXTRA_IS_ACTIVE = "extra_is_active"
    const val EXTRA_IS_MUTED = "extra_is_muted"
    const val EXTRA_IS_SPEAKER_ON = "extra_is_speaker_on"
    const val EXTRA_ROUTE_LABEL = "extra_route_label"
    const val EXTRA_STARTED_AT_MS = "extra_started_at_ms"

    fun ensureOngoingChannel(context: Context) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val channel = NotificationChannel(
          ONGOING_CHANNEL_ID,
          ONGOING_CHANNEL_NAME,
          NotificationManager.IMPORTANCE_LOW,
        ).apply {
          description = ONGOING_CHANNEL_DESC
          setSound(null, null)
          enableVibration(false)
          setShowBadge(false)
        }
        manager?.createNotificationChannel(channel)
      }
    }

    fun startOrUpdate(
      context: Context,
      callId: String,
      peerName: String,
      isActive: Boolean,
      isMuted: Boolean,
      isSpeakerOn: Boolean,
      routeLabel: String,
      startedAtMs: Long,
    ) {
      if (callId.isBlank()) return
      val hasMicPerm = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO,
      ) == PackageManager.PERMISSION_GRANTED
      if (!hasMicPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        return
      }
      runCatching {
        val intent = Intent(context, NovaCallForegroundService::class.java).apply {
          action = ACTION_START_OR_UPDATE
          putExtra(EXTRA_CALL_ID, callId)
          putExtra(EXTRA_PEER_NAME, peerName)
          putExtra(EXTRA_IS_ACTIVE, isActive)
          putExtra(EXTRA_IS_MUTED, isMuted)
          putExtra(EXTRA_IS_SPEAKER_ON, isSpeakerOn)
          putExtra(EXTRA_ROUTE_LABEL, routeLabel)
          putExtra(EXTRA_STARTED_AT_MS, startedAtMs)
        }
        ContextCompat.startForegroundService(context, intent)
      }
    }

    fun stop(context: Context) {
      runCatching {
        context.stopService(Intent(context, NovaCallForegroundService::class.java))
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
      }
    }
  }
}
