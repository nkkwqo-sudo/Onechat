package com.example.data.remote

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.NovaPreferences
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.MessageType
import com.example.data.model.NovaCallSession
import com.example.data.model.PrivateUserDoc
import com.example.data.repository.NovaMessengerRepository
import com.example.security.E2eeCryptoManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Query
import com.google.firebase.messaging.FirebaseMessaging
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await

class NovaBackgroundSyncWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    if (appInForeground) return Result.success()
    val novaPrefs = NovaPreferences(applicationContext)
    val settings = runCatching { novaPrefs.settingsFlow.first() }.getOrNull()
    val notifAllowed = settings?.notificationsEnabled ?: true
    val updateNotifAllowed = settings?.updateNotificationsEnabled ?: true
    val hasPermission = NovaNotifications.hasNotificationPermission(applicationContext)

    val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
      ?: return Result.success()
    val uid = currentUser.uid
    if (uid.isBlank()) return Result.success()

    return try {
      val db = NovaMessengerRepository.createPersistentFirestore(applicationContext)
      val syncPrefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      val now = System.currentTimeMillis()

      // Ensure FCM token stays registered for this UID so real-time pushes arrive even when killed
      if (syncPrefs.getString("fcm_synced_uid", "") != uid) {
        val token = runCatching { FirebaseMessaging.getInstance().token.await() }.getOrNull().orEmpty().trim()
        if (token.length >= 16) {
          NovaFirebaseMessagingService.syncTokenToFirestoreAsync(applicationContext, uid, token)
        }
      }

      // 1. Check remote app/release updates and notify outside app if enabled
      runCatching {
        NotechatUpdateManager.checkForUpdates(
          context = applicationContext,
          db = db,
          notifyIfNewer = hasPermission && updateNotifAllowed,
          updateNotificationsEnabled = updateNotifAllowed,
        )
      }

      val dndActive = NovaNotifications.isDndOrQuietHoursActive(applicationContext, now)
      if (!notifAllowed || !hasPermission || dndActive) {
        return Result.success()
      }

      val baselineKey = "last_msg_ts_$uid"
      val storedLastTs = syncPrefs.getLong(baselineKey, 0L)
      val effectiveCutoffTs = if (storedLastTs > 0L) storedLastTs else (now - 120_000L)

      val privDocs = runCatching {
        db.collection("users").document(uid).collection("private")
          .whereEqualTo("docType", "CHAT_PREF")
          .get()
          .await()
          .toObjects(PrivateUserDoc::class.java)
      }.getOrDefault(emptyList())
      val mutedChatIds = privDocs.filter { it.muted && it.chatId.isNotBlank() }.map { it.chatId }.toSet()
      val soundPrefByChat = privDocs.associateBy { it.chatId }
      val alertProfiles = runCatching { novaPrefs.chatAlertProfilesFlow(uid).first() }.getOrDefault(emptyMap())

      val rooms = runCatching {
        db.collection("chats")
          .whereArrayContains("memberUids", uid)
          .limit(25)
          .get()
          .await()
          .toObjects(ChatRoom::class.java)
      }.getOrDefault(emptyList())

      var maxObservedTs = 0L
      val hidePreview = settings?.hideNotificationPreview == true

      rooms.forEach { room ->
        val updatedMs = room.updatedAt?.toDate()?.time ?: room.createdAt?.toDate()?.time ?: 0L
        if (updatedMs > maxObservedTs) {
          maxObservedTs = updatedMs
        }
        if (updatedMs <= effectiveCutoffTs ||
          room.id.isBlank() ||
          room.id in mutedChatIds ||
          NovaNotifications.isChatTemporarilyMuted(applicationContext, room.id, now)
        ) {
          return@forEach
        }

        val chatPref = soundPrefByChat[room.id]
        val soundOn = (settings?.messageSoundsEnabled ?: true) && (chatPref?.soundEnabled ?: true)
        val vibOn = (settings?.vibrateEnabled ?: true) && (chatPref?.vibrateEnabled ?: true)

        val recentMessages = runCatching {
          db.collection("chats").document(room.id).collection("messages")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(5)
            .get()
            .await()
            .toObjects(ChatMessage::class.java)
        }.getOrDefault(emptyList())

        val unseenIncoming = recentMessages
          .filter { msg ->
            val msgTs = msg.createdAt?.toDate()?.time ?: msg.updatedAt?.toDate()?.time ?: updatedMs
            msgTs > effectiveCutoffTs &&
              msg.authorUid != uid &&
              msg.senderId != uid &&
              msg.id.isNotBlank() &&
              !syncPrefs.getBoolean("notified_msg_${msg.id}", false)
          }
          .sortedBy { msg -> msg.createdAt?.toDate()?.time ?: msg.updatedAt?.toDate()?.time ?: 0L }

        if (unseenIncoming.isNotEmpty()) {
          val editor = syncPrefs.edit()
          unseenIncoming.forEach { msg -> editor.putBoolean("notified_msg_${msg.id}", true) }
          editor.apply()

          unseenIncoming.forEachIndexed { idx, incomingMsg ->
            val preview = formatNotificationPreview(incomingMsg, room.id)
            val senderName = incomingMsg.senderName.ifBlank { room.lastMessageSenderName.ifBlank { "Сообщение" } }
            val resolvedTitle = when {
              hidePreview -> "Notechat"
              room.parsedType == ChatType.DIRECT -> senderName.ifBlank { room.title.ifBlank { "Notechat" } }
              else -> room.title.ifBlank { senderName.ifBlank { "Notechat" } }
            }
            val roomAlertProfile = alertProfiles[room.id]
            NovaNotifications.showIncomingMessageNotification(
              context = applicationContext,
              chatId = room.id,
              chatTitle = resolvedTitle,
              senderName = if (hidePreview) "" else senderName,
              previewText = if (hidePreview) "Новое сообщение" else preview,
              soundEnabled = if (idx == unseenIncoming.lastIndex) soundOn else false,
              vibrateEnabled = if (idx == unseenIncoming.lastIndex) vibOn else false,
              alertProfile = roomAlertProfile,
            )
          }
        } else if (recentMessages.isEmpty() && room.lastMessagePreview.isNotBlank()) {
          val dedupFallbackKey = "notified_room_${room.id}_$updatedMs"
          if (!syncPrefs.getBoolean(dedupFallbackKey, false)) {
            syncPrefs.edit().putBoolean(dedupFallbackKey, true).apply()
            val senderName = room.lastMessageSenderName.ifBlank { "Сообщение" }
            val resolvedTitle = when {
              hidePreview -> "Notechat"
              room.parsedType == ChatType.DIRECT -> senderName.ifBlank { room.title.ifBlank { "Notechat" } }
              else -> room.title.ifBlank { senderName.ifBlank { "Notechat" } }
            }
            NovaNotifications.showIncomingMessageNotification(
              context = applicationContext,
              chatId = room.id,
              chatTitle = resolvedTitle,
              senderName = if (hidePreview) "" else senderName,
              previewText = if (hidePreview) "Новое сообщение" else sanitizeRawPreview(room.lastMessagePreview),
              soundEnabled = soundOn,
              vibrateEnabled = vibOn,
              alertProfile = alertProfiles[room.id],
            )
          }
        }
      }
      val nextBaseline = computeNextSyncBaselineTs(
        storedLastTs = storedLastTs,
        maxObservedServerTs = maxObservedTs,
        deviceNowMs = now,
      )
      if (nextBaseline > storedLastTs) {
        syncPrefs.edit().putLong(baselineKey, nextBaseline).apply()
      }

      val calls = runCatching {
        db.collection("calls")
          .whereArrayContains("memberUids", uid)
          .whereEqualTo("status", CallStatus.RINGING.name)
          .limit(5)
          .get()
          .await()
          .toObjects(NovaCallSession::class.java)
      }.getOrDefault(emptyList())

      calls.forEach { call ->
        val callTs = call.updatedAt?.toDate()?.time ?: call.createdAt?.toDate()?.time ?: now
        val isRecentRinging = call.calleeUid == uid && (now - callTs) <= 120_000L
        if (isRecentRinging && syncPrefs.getString(KEY_LAST_RING_CALL_ID, "") != call.id) {
          NovaNotifications.showIncomingCallNotification(
            context = applicationContext,
            callId = call.id,
            callerName = call.callerName,
            isVideo = call.parsedType == CallType.VIDEO,
          )
          syncPrefs.edit().putString(KEY_LAST_RING_CALL_ID, call.id).apply()
        }
      }

      Result.success()
    } catch (t: Throwable) {
      Log.w(TAG, "Background sync pass failed: ${t.message}")
      Result.retry()
    }
  }

  companion object {
    private const val TAG = "NovaBgSyncWorker"
    private const val PREFS_NAME = "nova_bg_sync"
    private const val KEY_LAST_RING_CALL_ID = "last_ring_call_id"
    private const val PERIODIC_WORK_NAME = "nova_background_sync_periodic"
    private const val IMMEDIATE_WORK_NAME = "nova_background_sync_immediate"
    private const val FOLLOWUP_WORK_NAME = "nova_background_sync_followup"
    private const val EXTENDED_FOLLOWUP_WORK_NAME = "nova_background_sync_extended"

    @Volatile
    private var appInForeground: Boolean = false

    @Volatile
    private var activeChatId: String? = null

    fun markForeground(foreground: Boolean) {
      appInForeground = foreground
    }

    fun isForeground(): Boolean = appInForeground

    fun setActiveChatId(chatId: String?) {
      activeChatId = chatId?.takeIf { it.isNotBlank() }
    }

    fun activeForegroundChatId(): String? = if (appInForeground) activeChatId else null

    fun shouldSuppressNotificationForRoom(
      roomId: String,
      selectedChatId: String?,
      inForeground: Boolean,
    ): Boolean {
      return inForeground && !selectedChatId.isNullOrBlank() && selectedChatId == roomId
    }

    /**
     * Never advances stored baseline using device wall clock (`deviceNowMs`) when
     * `maxObservedServerTs > 0` or a baseline already exists — prevents clock-skew
     * from skipping incoming messages whose Firestore server timestamp trails device time.
     */
    fun computeNextSyncBaselineTs(
      storedLastTs: Long,
      maxObservedServerTs: Long,
      deviceNowMs: Long,
    ): Long {
      if (maxObservedServerTs > storedLastTs) return maxObservedServerTs
      if (storedLastTs > 0L) return storedLastTs
      return (deviceNowMs - 60_000L).coerceAtLeast(1L)
    }

    fun formatNotificationPreview(msg: ChatMessage, chatId: String): String {
      if (msg.isGifMessage) return "🎬 GIF"
      return when (MessageType.fromRaw(msg.messageType)) {
        MessageType.VOICE -> "🎤 Голосовое сообщение"
        MessageType.VIDEO_NOTE -> "🎥 Видеокружок"
        MessageType.IMAGE -> "🖼️ Фотография"
        MessageType.VIDEO -> "🎬 Видео"
        MessageType.FILE -> "📎 Файл: ${msg.mediaFileName.ifBlank { "вложение" }}"
        MessageType.STICKER -> "🎨 Стикер"
        MessageType.POLL -> "📊 Опрос: ${msg.pollQuestion.ifBlank { "Новый опрос" }}"
        else -> {
          val text = if (msg.encrypted && msg.iv.isNotBlank()) {
            runCatching {
              E2eeCryptoManager.decryptMessage(msg.ciphertext, msg.iv, chatId)
            }.getOrDefault("")
          } else {
            msg.ciphertext
          }
          sanitizeRawPreview(text)
        }
      }
    }

    fun sanitizeRawPreview(raw: String): String {
      val clean = raw.trim()
      if (clean.isBlank() || clean.startsWith("E2EE:") || clean.startsWith("[Ошибка расшифровки")) {
        return "🔒 Зашифрованное сообщение"
      }
      return clean.take(140)
    }

    fun markForegroundSyncedTimestamp(context: Context, uid: String, timestampMs: Long) {
      if (uid.isBlank() || timestampMs <= 0L) return
      runCatching {
        val syncPrefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "last_msg_ts_$uid"
        val prev = syncPrefs.getLong(key, 0L)
        if (timestampMs > prev) {
          syncPrefs.edit().putLong(key, timestampMs).apply()
        }
      }
    }

    fun schedulePeriodic(context: Context) {
      if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return
      runCatching {
        val constraints = Constraints.Builder()
          .setRequiredNetworkType(NetworkType.CONNECTED)
          .build()
        val request = PeriodicWorkRequestBuilder<NovaBackgroundSyncWorker>(15, TimeUnit.MINUTES)
          .setConstraints(constraints)
          .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
          PERIODIC_WORK_NAME,
          ExistingPeriodicWorkPolicy.KEEP,
          request,
        )
      }
    }

    fun enqueueImmediate(context: Context) {
      if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return
      runCatching {
        val wm = WorkManager.getInstance(context.applicationContext)
        val constraints = Constraints.Builder()
          .setRequiredNetworkType(NetworkType.CONNECTED)
          .build()
        val quickRequest = OneTimeWorkRequestBuilder<NovaBackgroundSyncWorker>()
          .setInitialDelay(4, TimeUnit.SECONDS)
          .setConstraints(constraints)
          .build()
        wm.enqueueUniqueWork(
          IMMEDIATE_WORK_NAME,
          ExistingWorkPolicy.REPLACE,
          quickRequest,
        )
        val followUpRequest = OneTimeWorkRequestBuilder<NovaBackgroundSyncWorker>()
          .setInitialDelay(30, TimeUnit.SECONDS)
          .setConstraints(constraints)
          .build()
        wm.enqueueUniqueWork(
          FOLLOWUP_WORK_NAME,
          ExistingWorkPolicy.REPLACE,
          followUpRequest,
        )
        val extendedFollowUpRequest = OneTimeWorkRequestBuilder<NovaBackgroundSyncWorker>()
          .setInitialDelay(120, TimeUnit.SECONDS)
          .setConstraints(constraints)
          .build()
        wm.enqueueUniqueWork(
          EXTENDED_FOLLOWUP_WORK_NAME,
          ExistingWorkPolicy.REPLACE,
          extendedFollowUpRequest,
        )
      }
    }
  }
}
