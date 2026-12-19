package com.example.data.remote

import android.content.Context
import android.os.Build
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import java.security.MessageDigest

class NovaFirebaseMessagingService : FirebaseMessagingService() {

  override fun onNewToken(token: String) {
    super.onNewToken(token)
    if (token.isBlank()) return
    val appCtx = applicationContext
    appCtx
      .getSharedPreferences("nova_bg_sync", Context.MODE_PRIVATE)
      .edit()
      .putString("fcm_token", token)
      .remove("fcm_synced_uid")
      .apply()

    val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
    if (!uid.isNullOrBlank()) {
      syncTokenToFirestoreAsync(appCtx, uid, token)
    }
  }

  override fun onMessageReceived(message: RemoteMessage) {
    super.onMessageReceived(message)
    val appCtx = applicationContext
    NovaNotifications.ensureAllChannels(appCtx)

    val syncPrefs = appCtx.getSharedPreferences("nova_bg_sync", Context.MODE_PRIVATE)
    val notificationsEnabled = syncPrefs.getBoolean("pref_notifications_enabled", true)
    val soundEnabled = syncPrefs.getBoolean("pref_message_sounds_enabled", true)
    val vibrateEnabled = syncPrefs.getBoolean("pref_vibrate_enabled", true)
    val hidePreview = syncPrefs.getBoolean("pref_hide_notification_preview", false)
    val updateNotifsEnabled = syncPrefs.getBoolean("pref_update_notifications_enabled", true)
    val dndActive = NovaNotifications.isDndOrQuietHoursActive(appCtx)
    val mutedChats = syncPrefs.getStringSet("pref_muted_chats", emptySet()).orEmpty()

    val data = message.data
    val type = data["type"].orEmpty().uppercase()

    if (type == "APP_UPDATE" || type == "UPDATE") {
      val info = NotechatUpdateManager.parseUpdatePayload(
        data = data,
        fallbackTitle = message.notification?.title.orEmpty(),
        fallbackBody = message.notification?.body.orEmpty(),
      )
      if (info != null) {
        NotechatUpdateManager.saveCachedUpdate(appCtx, info)
        if (updateNotifsEnabled && info.isNewerThan(NotechatUpdateManager.currentVersionCode())) {
          NovaNotifications.showAppUpdateNotification(
            context = appCtx,
            versionName = info.versionName,
            versionCode = info.versionCode,
            changelog = info.changelog.ifBlank { message.notification?.body ?: "Доступна новая версия Notechat" },
            releaseUrl = info.releaseUrl,
          )
        }
      }
      return
    }

    if (!notificationsEnabled || dndActive) return

    if (type == "CALL") {
      val callId = data["callId"].orEmpty().ifBlank { data["call_id"].orEmpty() }
      val callerName = data["callerName"].orEmpty().ifBlank {
        message.notification?.title ?: "Звонок Notechat"
      }
      val isVideo = data["callType"].equals("VIDEO", ignoreCase = true)
      if (callId.isNotBlank()) {
        NovaNotifications.showIncomingCallNotification(
          context = appCtx,
          callId = callId,
          callerName = callerName,
          isVideo = isVideo,
        )
      }
      return
    }

    val chatId = data["chatId"].orEmpty()
      .ifBlank { data["open_chat_id"].orEmpty() }
      .ifBlank { "nova_fcm_general" }
    if (chatId in mutedChats || NovaNotifications.isChatTemporarilyMuted(appCtx, chatId)) return

    val forceOutside = data["forceOutside"].equals("true", ignoreCase = true)
    val activeForegroundChatId = NovaBackgroundSyncWorker.activeForegroundChatId()
    if (NovaBackgroundSyncWorker.isForeground() && activeForegroundChatId == chatId && !forceOutside) {
      return
    }

    val messageId = data["messageId"].orEmpty()
    if (messageId.isNotBlank()) {
      val dedupKey = "notified_msg_$messageId"
      if (syncPrefs.getBoolean(dedupKey, false)) return
      syncPrefs.edit().putBoolean(dedupKey, true).apply()
    }

    val rawTitle = data["chatTitle"].orEmpty()
      .ifBlank { message.notification?.title ?: "Notechat" }
    val rawSender = data["senderName"].orEmpty()
    val rawPreview = data["preview"].orEmpty()
      .ifBlank { message.notification?.body ?: "Новое сообщение" }

    val alertProfilesJson = syncPrefs.getString("chat_alert_profiles_json", "").orEmpty()
    val alertProfile = com.example.data.local.NovaPreferences(appCtx)
      .decodeChatAlertProfiles(alertProfilesJson)[chatId]

    NovaNotifications.showIncomingMessageNotification(
      context = appCtx,
      chatId = chatId,
      chatTitle = if (hidePreview) "Notechat" else rawTitle,
      senderName = if (hidePreview) "" else rawSender,
      previewText = if (hidePreview) "Новое сообщение" else rawPreview,
      soundEnabled = soundEnabled,
      vibrateEnabled = vibrateEnabled,
      alertProfile = alertProfile,
    )
  }

  companion object {
    fun deviceDocumentId(token: String): String {
      val digest = MessageDigest.getInstance("SHA-256")
        .digest(token.toByteArray(Charsets.UTF_8))
      return "dev_" + digest.joinToString("") { "%02x".format(it) }.take(24)
    }

    fun syncTokenToFirestoreAsync(context: Context, uid: String, token: String) {
      if (uid.isBlank() || token.length < 16 || uid.startsWith("local_")) return
      runCatching {
        val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
        val devId = deviceDocumentId(token)
        db.collection("users")
          .document(uid)
          .collection("devices")
          .document(devId)
          .set(
            mapOf(
              "userId" to uid,
              "token" to token.take(512),
              "platform" to "ANDROID",
              "deviceModel" to "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(64),
              "appVersionCode" to NotechatUpdateManager.currentVersionCode(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          .addOnSuccessListener {
            context.applicationContext
              .getSharedPreferences("nova_bg_sync", Context.MODE_PRIVATE)
              .edit()
              .putString("fcm_token", token.take(512))
              .putString("fcm_synced_uid", uid)
              .apply()
          }
      }
    }
  }
}
