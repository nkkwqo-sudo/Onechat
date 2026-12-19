package com.example.data.remote

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.audio.NovaSoundPlayer
import com.example.data.model.ChatNotificationAlertProfile
import com.example.data.model.NotificationAlertTone
import com.example.data.model.VibrationPatternPreset
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

data class NotificationHealthStatus(
  val hasRuntimePermission: Boolean,
  val systemNotificationsEnabled: Boolean,
  val messageChannelMutedByOs: Boolean,
  val dndOrQuietActive: Boolean,
  val quietHoursActiveNow: Boolean,
)

object NovaNotifications {
  const val CHANNEL_ID = "nova_messages_channel"
  const val CHANNEL_SOUND_ONLY_ID = "nova_messages_sound_only"
  const val CHANNEL_VIBRATE_ONLY_ID = "nova_messages_vibrate_only"
  const val CHANNEL_SILENT_ID = "nova_messages_silent"

  private const val CHANNEL_NAME = "Сообщения Notechat"
  private const val CHANNEL_DESC = "Уведомления о новых сообщениях, группах и каналах Notechat"

  const val CALL_CHANNEL_ID = "nova_calls_channel"
  private const val CALL_CHANNEL_NAME = "Звонки Notechat"
  private const val CALL_CHANNEL_DESC = "Входящие аудио и видеозвонки Notechat"

  const val UPDATE_CHANNEL_ID = "nova_updates_channel"
  private const val UPDATE_CHANNEL_NAME = "Обновления Notechat"
  private const val UPDATE_CHANNEL_DESC = "Уведомления о новых версиях и обновлениях Notechat"

  const val MUSIC_CHANNEL_ID = "nova_music_playback_channel"
  private const val MUSIC_CHANNEL_NAME = "Музыкальный плеер"
  private const val MUSIC_CHANNEL_DESC = "Управление воспроизведением музыки в фоне и на экране блокировки"

  private const val MESSAGES_GROUP_KEY = "notechat_messages_group"
  private const val MESSAGES_SUMMARY_ID = 70001
  private const val BG_SYNC_PREFS = "nova_bg_sync"

  const val EXTRA_CHAT_ID = "open_chat_id"
  const val EXTRA_CHAT_TITLE = "chat_title"
  const val EXTRA_CALL_ID = "call_id"
  const val EXTRA_CALL_ACTION = "call_action"
  const val EXTRA_OPEN_UPDATES = "open_updates_dialog"
  const val EXTRA_OPEN_PLAYER = "open_music_player"
  const val EXTRA_MESSAGE_ID = "message_id"
  const val KEY_TEXT_REPLY = "notechat_remote_reply_text"

  const val ACTION_CALL_ANSWER = "com.example.action.CALL_ANSWER"
  const val ACTION_CALL_DECLINE = "com.example.action.CALL_DECLINE"
  const val ACTION_CALL_EXPAND = "com.example.action.CALL_EXPAND"
  const val ACTION_QUICK_REPLY = "com.example.action.QUICK_REPLY"
  const val ACTION_MARK_READ = "com.example.action.MARK_READ"
  const val ACTION_MUTE_1H = "com.example.action.MUTE_1H"

  private data class BufferedChatLine(
    val chatTitle: String,
    val senderName: String,
    val text: String,
    val timestampMs: Long,
  )

  private val recentLinesByChat = ConcurrentHashMap<String, MutableList<BufferedChatLine>>()
  private val lastSoundAtByChat = ConcurrentHashMap<String, Long>()

  fun ensureAllChannels(context: Context) {
    ensureChannel(context)
    ensureCallChannel(context)
    ensureUpdateChannel(context)
    ensureMusicChannel(context)
  }

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
      val audioAttrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val fullChannel = NotificationChannel(
          CHANNEL_ID,
          CHANNEL_NAME,
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = CHANNEL_DESC
          enableLights(true)
          setShowBadge(true)
          enableVibration(true)
          setSound(soundUri, audioAttrs)
        }
        manager.createNotificationChannel(fullChannel)
      }

      if (manager.getNotificationChannel(CHANNEL_SOUND_ONLY_ID) == null) {
        val soundOnly = NotificationChannel(
          CHANNEL_SOUND_ONLY_ID,
          "Сообщения (только звук)",
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = "Уведомления со звуком без вибрации"
          enableLights(true)
          setShowBadge(true)
          enableVibration(false)
          setSound(soundUri, audioAttrs)
        }
        manager.createNotificationChannel(soundOnly)
      }

      if (manager.getNotificationChannel(CHANNEL_VIBRATE_ONLY_ID) == null) {
        val vibrateOnly = NotificationChannel(
          CHANNEL_VIBRATE_ONLY_ID,
          "Сообщения (только вибрация)",
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = "Уведомления с вибрацией без системного звука"
          enableLights(true)
          setShowBadge(true)
          enableVibration(true)
          setSound(null, null)
        }
        manager.createNotificationChannel(vibrateOnly)
      }

      if (manager.getNotificationChannel(CHANNEL_SILENT_ID) == null) {
        val silent = NotificationChannel(
          CHANNEL_SILENT_ID,
          "Сообщения (беззвучные)",
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
          description = "Тихие уведомления без звука и вибрации"
          enableLights(true)
          setShowBadge(true)
          enableVibration(false)
          setSound(null, null)
        }
        manager.createNotificationChannel(silent)
      }
    }
  }

  fun ensureCallChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      val existing = manager?.getNotificationChannel(CALL_CHANNEL_ID)
      val channel = NotificationChannel(
        CALL_CHANNEL_ID,
        CALL_CHANNEL_NAME,
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = CALL_CHANNEL_DESC
        setShowBadge(true)
        if (existing == null) {
          val ringUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
          val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
          enableVibration(true)
          vibrationPattern = longArrayOf(0L, 450L, 250L, 450L)
          setSound(ringUri, audioAttrs)
        }
      }
      manager?.createNotificationChannel(channel)
    }
  }

  fun ensureUpdateChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      val existing = manager?.getNotificationChannel(UPDATE_CHANNEL_ID)
      val channel = NotificationChannel(
        UPDATE_CHANNEL_ID,
        UPDATE_CHANNEL_NAME,
        NotificationManager.IMPORTANCE_DEFAULT,
      ).apply {
        description = UPDATE_CHANNEL_DESC
        setShowBadge(true)
        if (existing == null) {
          enableVibration(false)
        }
      }
      manager?.createNotificationChannel(channel)
    }
  }

  fun ensureMusicChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      val channel = NotificationChannel(
        MUSIC_CHANNEL_ID,
        MUSIC_CHANNEL_NAME,
        NotificationManager.IMPORTANCE_LOW,
      ).apply {
        description = MUSIC_CHANNEL_DESC
        setSound(null, null)
        enableVibration(false)
        setShowBadge(false)
      }
      manager?.createNotificationChannel(channel)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun areSystemNotificationsEnabled(context: Context): Boolean {
    return hasNotificationPermission(context) &&
      NotificationManagerCompat.from(context).areNotificationsEnabled()
  }

  fun isQuietHoursNow(
    quietEnabled: Boolean,
    startMinute: Int,
    endMinute: Int,
    nowMillis: Long = System.currentTimeMillis(),
  ): Boolean {
    if (!quietEnabled) return false
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val curMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    val start = ((startMinute % 1440) + 1440) % 1440
    val end = ((endMinute % 1440) + 1440) % 1440
    if (start == end) return true
    return if (start < end) {
      curMin in start until end
    } else {
      curMin >= start || curMin < end
    }
  }

  fun isQuietHoursActive(context: Context, nowMillis: Long = System.currentTimeMillis()): Boolean {
    val prefs = context.applicationContext.getSharedPreferences(BG_SYNC_PREFS, Context.MODE_PRIVATE)
    val quietEnabled = prefs.getBoolean("pref_quiet_hours_enabled", false)
    val startMin = prefs.getInt("pref_quiet_hours_start_min", 23 * 60)
    val endMin = prefs.getInt("pref_quiet_hours_end_min", 8 * 60)
    return isQuietHoursNow(quietEnabled, startMin, endMin, nowMillis)
  }

  fun isDndOrQuietHoursActive(context: Context, nowMillis: Long = System.currentTimeMillis()): Boolean {
    val prefs = context.applicationContext.getSharedPreferences(BG_SYNC_PREFS, Context.MODE_PRIVATE)
    if (prefs.getBoolean("pref_dnd_active", false)) return true
    if (prefs.getBoolean("pref_manual_dnd_enabled", false)) return true
    return isQuietHoursActive(context, nowMillis)
  }

  fun muteChatTemporarily(context: Context, chatId: String, durationMs: Long = 3_600_000L) {
    if (chatId.isBlank()) return
    val untilMs = System.currentTimeMillis() + durationMs.coerceAtLeast(60_000L)
    runCatching {
      context.applicationContext.getSharedPreferences(BG_SYNC_PREFS, Context.MODE_PRIVATE)
        .edit()
        .putLong("mute_until_$chatId", untilMs)
        .apply()
    }
  }

  fun clearTemporaryMute(context: Context, chatId: String) {
    if (chatId.isBlank()) return
    runCatching {
      context.applicationContext.getSharedPreferences(BG_SYNC_PREFS, Context.MODE_PRIVATE)
        .edit()
        .remove("mute_until_$chatId")
        .apply()
    }
  }

  fun isChatTemporarilyMuted(
    context: Context,
    chatId: String,
    nowMillis: Long = System.currentTimeMillis(),
  ): Boolean {
    if (chatId.isBlank()) return false
    val prefs = context.applicationContext.getSharedPreferences(BG_SYNC_PREFS, Context.MODE_PRIVATE)
    val untilMs = prefs.getLong("mute_until_$chatId", 0L)
    if (untilMs <= 0L) return false
    if (nowMillis < untilMs) return true
    clearTemporaryMute(context, chatId)
    return false
  }

  fun inspectNotificationHealth(context: Context): NotificationHealthStatus {
    val hasPerm = hasNotificationPermission(context)
    val sysEnabled = hasPerm && NotificationManagerCompat.from(context).areNotificationsEnabled()
    val channelMuted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      val ch = manager?.getNotificationChannel(CHANNEL_ID)
      ch != null && ch.importance == NotificationManager.IMPORTANCE_NONE
    } else {
      false
    }
    return NotificationHealthStatus(
      hasRuntimePermission = hasPerm,
      systemNotificationsEnabled = sysEnabled,
      messageChannelMutedByOs = channelMuted,
      dndOrQuietActive = isDndOrQuietHoursActive(context),
      quietHoursActiveNow = isQuietHoursActive(context),
    )
  }

  private fun shouldSuppressSoundByCooldown(
    context: Context,
    chatId: String,
    nowMs: Long,
  ): Boolean {
    val prefs = context.applicationContext.getSharedPreferences(BG_SYNC_PREFS, Context.MODE_PRIVATE)
    val cooldownSec = prefs.getInt("pref_notification_cooldown_sec", 3).coerceIn(0, 120)
    if (cooldownSec <= 0) {
      lastSoundAtByChat[chatId] = nowMs
      return false
    }
    val prevMs = lastSoundAtByChat[chatId] ?: 0L
    if (nowMs - prevMs < cooldownSec * 1000L) {
      return true
    }
    lastSoundAtByChat[chatId] = nowMs
    return false
  }

  fun clearChatNotification(context: Context, chatId: String) {
    if (chatId.isBlank()) return
    recentLinesByChat.remove(chatId)
    runCatching {
      val managerCompat = NotificationManagerCompat.from(context)
      managerCompat.cancel(chatId.hashCode())
      if (recentLinesByChat.size <= 1) {
        managerCompat.cancel(MESSAGES_SUMMARY_ID)
      } else {
        postGroupSummaryNotification(context, managerCompat)
      }
    }
  }

  fun clearAllMessageNotifications(context: Context) {
    val ids = recentLinesByChat.keys.toList()
    recentLinesByChat.clear()
    lastSoundAtByChat.clear()
    runCatching {
      val managerCompat = NotificationManagerCompat.from(context)
      ids.forEach { managerCompat.cancel(it.hashCode()) }
      managerCompat.cancel(MESSAGES_SUMMARY_ID)
    }
  }

  fun resolveChannelIdForProfile(
    profile: ChatNotificationAlertProfile?,
    soundEnabled: Boolean,
    vibrateEnabled: Boolean,
  ): String {
    if (profile == null || !profile.isCustomized) {
      return when {
        soundEnabled && vibrateEnabled -> CHANNEL_ID
        soundEnabled && !vibrateEnabled -> CHANNEL_SOUND_ONLY_ID
        !soundEnabled && vibrateEnabled -> CHANNEL_VIBRATE_ONLY_ID
        else -> CHANNEL_SILENT_ID
      }
    }
    val effectiveTone = if (!soundEnabled) NotificationAlertTone.SILENT else profile.tone
    val effectiveVibration = if (!vibrateEnabled) VibrationPatternPreset.OFF else profile.vibration
    val isSynthesizedTone = effectiveTone != NotificationAlertTone.DEFAULT &&
      effectiveTone != NotificationAlertTone.CUSTOM_URI &&
      effectiveTone != NotificationAlertTone.SILENT
    val uriTag = if (effectiveTone == NotificationAlertTone.CUSTOM_URI && profile.customToneUri.isNotBlank()) {
      "_${abs(profile.customToneUri.hashCode())}"
    } else if (isSynthesizedTone) {
      "_synth"
    } else {
      ""
    }
    return "nova_msg_v2_${effectiveTone.name.lowercase()}_${effectiveVibration.name.lowercase()}$uriTag"
  }

  fun ensureProfileChannel(
    context: Context,
    profile: ChatNotificationAlertProfile?,
    soundEnabled: Boolean,
    vibrateEnabled: Boolean,
  ): String {
    ensureChannel(context)
    val channelId = resolveChannelIdForProfile(profile, soundEnabled, vibrateEnabled)
    if (channelId == CHANNEL_ID ||
      channelId == CHANNEL_SOUND_ONLY_ID ||
      channelId == CHANNEL_VIBRATE_ONLY_ID ||
      channelId == CHANNEL_SILENT_ID ||
      Build.VERSION.SDK_INT < Build.VERSION_CODES.O
    ) {
      return channelId
    }
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      ?: return CHANNEL_ID
    if (manager.getNotificationChannel(channelId) != null) {
      return channelId
    }
    val effectiveTone = if (!soundEnabled) NotificationAlertTone.SILENT else (profile?.tone ?: NotificationAlertTone.DEFAULT)
    val effectiveVibration = if (!vibrateEnabled) VibrationPatternPreset.OFF else (profile?.vibration ?: VibrationPatternPreset.DEFAULT)
    val isSynthesizedTone = effectiveTone != NotificationAlertTone.DEFAULT &&
      effectiveTone != NotificationAlertTone.CUSTOM_URI &&
      effectiveTone != NotificationAlertTone.SILENT
    val channelLabel = buildString {
      append("Чаты • ")
      append(effectiveTone.labelRu)
      append(" / ")
      append(effectiveVibration.labelRu)
    }
    val channel = NotificationChannel(
      channelId,
      channelLabel,
      NotificationManager.IMPORTANCE_HIGH,
    ).apply {
      description = "Персональный профиль уведомлений Notechat"
      enableLights(true)
      setShowBadge(true)
      if (effectiveVibration == VibrationPatternPreset.OFF) {
        enableVibration(false)
      } else {
        enableVibration(true)
        vibrationPattern = effectiveVibration.timingsMs
      }
      // For synthesized tones we silence the Android channel sound so it never overlaps with NovaSoundPlayer
      if (effectiveTone == NotificationAlertTone.SILENT || isSynthesizedTone) {
        setSound(null, null)
      } else {
        val customUri = profile?.customToneUri.orEmpty()
        val uri = if (effectiveTone == NotificationAlertTone.CUSTOM_URI && customUri.isNotBlank()) {
          runCatching { Uri.parse(customUri) }.getOrNull()
        } else {
          null
        } ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_NOTIFICATION)
          .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
          .build()
        setSound(uri, audioAttrs)
      }
    }
    manager.createNotificationChannel(channel)
    return channelId
  }

  fun showIncomingMessageNotification(
    context: Context,
    chatId: String,
    chatTitle: String,
    senderName: String,
    previewText: String,
    soundEnabled: Boolean = true,
    vibrateEnabled: Boolean = true,
    isOutgoingReply: Boolean = false,
    alertProfile: ChatNotificationAlertProfile? = null,
    bypassCooldown: Boolean = false,
  ) {
    if (!hasNotificationPermission(context)) return
    val safeChatId = chatId.ifBlank { "nova_general" }
    val safeTitle = chatTitle.ifBlank { "Notechat" }
    val safeSender = senderName.ifBlank { safeTitle }
    val nowMs = System.currentTimeMillis()

    val cooledDown = !isOutgoingReply && !bypassCooldown && shouldSuppressSoundByCooldown(context, safeChatId, nowMs)
    val effectiveSoundEnabled = !cooledDown && !isOutgoingReply && soundEnabled && alertProfile?.tone != NotificationAlertTone.SILENT
    val effectiveVibrateEnabled = !cooledDown && !isOutgoingReply && vibrateEnabled && alertProfile?.vibration != VibrationPatternPreset.OFF

    val targetChannelId = ensureProfileChannel(
      context = context,
      profile = alertProfile,
      soundEnabled = effectiveSoundEnabled,
      vibrateEnabled = effectiveVibrateEnabled,
    )

    val lines = recentLinesByChat.getOrPut(safeChatId) { mutableListOf() }
    synchronized(lines) {
      lines.add(
        BufferedChatLine(
          chatTitle = safeTitle,
          senderName = safeSender,
          text = previewText,
          timestampMs = nowMs,
        ),
      )
      while (lines.size > 5) lines.removeAt(0)
    }

    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(EXTRA_CHAT_ID, safeChatId)
    }
    val pendingIntent = PendingIntent.getActivity(
      context,
      safeChatId.hashCode(),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val mePerson = Person.Builder().setName("Вы").build()
    val messagingStyle = NotificationCompat.MessagingStyle(mePerson)
      .setConversationTitle(if (safeTitle != safeSender) safeTitle else null)
      .setGroupConversation(safeTitle != safeSender)

    synchronized(lines) {
      lines.forEach { entry ->
        val person = if (entry.senderName == "Вы") {
          mePerson
        } else {
          Person.Builder().setName(entry.senderName).build()
        }
        messagingStyle.addMessage(entry.text, entry.timestampMs, person)
      }
    }

    val publicSummary = NotificationCompat.Builder(context, CHANNEL_SILENT_ID)
      .setSmallIcon(R.drawable.ic_stat_notechat)
      .setContentTitle("Notechat")
      .setContentText("Новое сообщение")
      .build()

    val replyRemoteInput = RemoteInput.Builder(KEY_TEXT_REPLY)
      .setLabel("Ответить…")
      .build()
    val replyIntent = Intent(context, NovaNotificationActionReceiver::class.java).apply {
      action = ACTION_QUICK_REPLY
      putExtra(EXTRA_CHAT_ID, safeChatId)
      putExtra(EXTRA_CHAT_TITLE, safeTitle)
    }
    val replyFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
    } else {
      PendingIntent.FLAG_UPDATE_CURRENT
    }
    val replyPendingIntent = PendingIntent.getBroadcast(
      context,
      ("reply_$safeChatId").hashCode(),
      replyIntent,
      replyFlags,
    )
    val replyAction = NotificationCompat.Action.Builder(
      R.drawable.ic_stat_notechat,
      "Ответить",
      replyPendingIntent,
    )
      .addRemoteInput(replyRemoteInput)
      .setAllowGeneratedReplies(true)
      .build()

    val markReadIntent = Intent(context, NovaNotificationActionReceiver::class.java).apply {
      action = ACTION_MARK_READ
      putExtra(EXTRA_CHAT_ID, safeChatId)
    }
    val markReadPendingIntent = PendingIntent.getBroadcast(
      context,
      ("read_$safeChatId").hashCode(),
      markReadIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val markReadAction = NotificationCompat.Action.Builder(
      0,
      "Прочитано",
      markReadPendingIntent,
    ).build()

    val mute1hIntent = Intent(context, NovaNotificationActionReceiver::class.java).apply {
      action = ACTION_MUTE_1H
      putExtra(EXTRA_CHAT_ID, safeChatId)
    }
    val mute1hPendingIntent = PendingIntent.getBroadcast(
      context,
      ("mute1h_$safeChatId").hashCode(),
      mute1hIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val mute1hAction = NotificationCompat.Action.Builder(
      0,
      "Тихо 1ч",
      mute1hPendingIntent,
    ).build()

    val bodyText = if (senderName.isNotBlank() && senderName != safeTitle) "$senderName: $previewText" else previewText
    val onlyAlertOnce = isOutgoingReply || cooledDown
    val builder = NotificationCompat.Builder(context, targetChannelId)
      .setSmallIcon(R.drawable.ic_stat_notechat)
      .setContentTitle(safeTitle)
      .setContentText(bodyText)
      .setStyle(messagingStyle)
      .setPriority(if (effectiveSoundEnabled || effectiveVibrateEnabled) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
      .setCategory(NotificationCompat.CATEGORY_MESSAGE)
      .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
      .setPublicVersion(publicSummary)
      .setWhen(nowMs)
      .setShowWhen(true)
      .setGroup(MESSAGES_GROUP_KEY)
      .setAutoCancel(true)
      .setOnlyAlertOnce(onlyAlertOnce)
      .setContentIntent(pendingIntent)

    if (!safeChatId.startsWith("external_test_") && !safeChatId.startsWith("console_test_")) {
      builder.addAction(replyAction)
      builder.addAction(markReadAction)
      builder.addAction(mute1hAction)
    }

    val isSynthesizedCustomTone = alertProfile != null &&
      alertProfile.tone != NotificationAlertTone.DEFAULT &&
      alertProfile.tone != NotificationAlertTone.CUSTOM_URI &&
      alertProfile.tone != NotificationAlertTone.SILENT

    when {
      isOutgoingReply || cooledDown || (!effectiveSoundEnabled && !effectiveVibrateEnabled) -> {
        builder.setSilent(true)
      }
      isSynthesizedCustomTone -> {
        // Synthesized chime plays cleanly via NovaSoundPlayer without overlapping system notification ding
        builder.setSound(null)
        if (effectiveVibrateEnabled) {
          builder.setVibrate((alertProfile?.vibration ?: VibrationPatternPreset.DEFAULT).timingsMs)
        } else {
          builder.setVibrate(longArrayOf(0L))
        }
      }
      effectiveSoundEnabled && effectiveVibrateEnabled -> {
        val toneUri = if (alertProfile?.tone == NotificationAlertTone.CUSTOM_URI && alertProfile.customToneUri.isNotBlank()) {
          runCatching { Uri.parse(alertProfile.customToneUri) }.getOrNull()
        } else {
          null
        } ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        builder.setSound(toneUri)
        builder.setVibrate((alertProfile?.vibration ?: VibrationPatternPreset.DEFAULT).timingsMs)
      }
      effectiveSoundEnabled -> {
        val toneUri = if (alertProfile?.tone == NotificationAlertTone.CUSTOM_URI && alertProfile.customToneUri.isNotBlank()) {
          runCatching { Uri.parse(alertProfile.customToneUri) }.getOrNull()
        } else {
          null
        } ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        builder.setSound(toneUri)
        builder.setVibrate(longArrayOf(0L))
      }
      else -> {
        builder.setSound(null)
        builder.setVibrate((alertProfile?.vibration ?: VibrationPatternPreset.DEFAULT).timingsMs)
      }
    }

    if (isSynthesizedCustomTone && effectiveSoundEnabled) {
      NovaSoundPlayer.playTonePreview(context, alertProfile!!.tone, bypassDebounce = false)
    }

    try {
      val managerCompat = NotificationManagerCompat.from(context)
      managerCompat.notify(safeChatId.hashCode(), builder.build())

      if (recentLinesByChat.size > 1) {
        postGroupSummaryNotification(context, managerCompat)
      }
    } catch (_: SecurityException) {
      // Permission revoked concurrently
    }
  }

  private fun postGroupSummaryNotification(
    context: Context,
    managerCompat: NotificationManagerCompat,
  ) {
    val inboxStyle = NotificationCompat.InboxStyle()
      .setSummaryText("${recentLinesByChat.size} активных чата")
    var totalMessages = 0
    recentLinesByChat.entries.take(5).forEach { (_, list) ->
      synchronized(list) {
        totalMessages += list.size
        list.lastOrNull()?.let { latest ->
          inboxStyle.addLine("${latest.chatTitle}: ${latest.text}")
        }
      }
    }
    val summaryNotification = NotificationCompat.Builder(context, CHANNEL_SILENT_ID)
      .setSmallIcon(R.drawable.ic_stat_notechat)
      .setContentTitle("Notechat")
      .setContentText("Новые сообщения ($totalMessages) в ${recentLinesByChat.size} чатах")
      .setStyle(inboxStyle)
      .setGroup(MESSAGES_GROUP_KEY)
      .setGroupSummary(true)
      .setAutoCancel(true)
      .setSilent(true)
      .build()
    managerCompat.notify(MESSAGES_SUMMARY_ID, summaryNotification)
  }

  fun showAppUpdateNotification(
    context: Context,
    versionName: String,
    versionCode: Int,
    changelog: String,
    releaseUrl: String = "",
  ) {
    if (!hasNotificationPermission(context)) return
    ensureUpdateChannel(context)

    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(EXTRA_OPEN_UPDATES, true)
    }
    val pendingIntent = PendingIntent.getActivity(
      context,
      ("update_$versionCode").hashCode(),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val title = "Доступно обновление Notechat $versionName"
    val body = changelog.ifBlank { "Нажмите, чтобы посмотреть новые функции и детали обновления" }
    val builder = NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_notechat)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setCategory(NotificationCompat.CATEGORY_STATUS)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)

    if (releaseUrl.startsWith("https://", ignoreCase = true)) {
      val openUrlIntent = Intent(Intent.ACTION_VIEW, Uri.parse(releaseUrl)).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      val urlPending = PendingIntent.getActivity(
        context,
        ("update_url_$versionCode").hashCode(),
        openUrlIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      builder.addAction(0, "Открыть релиз", urlPending)
    }

    try {
      NotificationManagerCompat.from(context).notify(90210 + versionCode, builder.build())
    } catch (_: SecurityException) {
      // Permission revoked concurrently
    }
  }

  fun showIncomingCallNotification(
    context: Context,
    callId: String,
    callerName: String,
    isVideo: Boolean,
  ) {
    if (callId.isBlank() || !hasNotificationPermission(context)) return
    ensureCallChannel(context)

    val tapIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(EXTRA_CALL_ID, callId)
    }
    val tapPending = PendingIntent.getActivity(
      context,
      ("call_tap_$callId").hashCode(),
      tapIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val answerIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(EXTRA_CALL_ID, callId)
      putExtra(EXTRA_CALL_ACTION, ACTION_CALL_ANSWER)
    }
    val answerPending = PendingIntent.getActivity(
      context,
      ("call_answer_$callId").hashCode(),
      answerIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val declineIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(EXTRA_CALL_ID, callId)
      putExtra(EXTRA_CALL_ACTION, ACTION_CALL_DECLINE)
    }
    val declinePending = PendingIntent.getActivity(
      context,
      ("call_decline_$callId").hashCode(),
      declineIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val label = if (isVideo) "Входящий видеозвонок Notechat" else "Входящий аудиозвонок Notechat"
    val builder = NotificationCompat.Builder(context, CALL_CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_notechat)
      .setContentTitle(callerName.ifBlank { "Звонок Notechat" })
      .setContentText(label)
      .setPriority(NotificationCompat.PRIORITY_MAX)
      .setCategory(NotificationCompat.CATEGORY_CALL)
      .setOngoing(true)
      .setAutoCancel(true)
      .setContentIntent(tapPending)
      .addAction(0, "Ответить", answerPending)
      .addAction(0, "Отклонить", declinePending)

    try {
      NotificationManagerCompat.from(context).notify(("call_$callId").hashCode(), builder.build())
    } catch (_: SecurityException) {
      // Permission revoked concurrently
    }
  }

  fun cancelCallNotification(context: Context, callId: String) {
    if (callId.isBlank()) return
    runCatching {
      NotificationManagerCompat.from(context).cancel(("call_$callId").hashCode())
    }
  }
}
