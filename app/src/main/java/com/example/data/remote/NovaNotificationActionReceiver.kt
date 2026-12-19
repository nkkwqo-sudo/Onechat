package com.example.data.remote

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.example.data.local.NovaPreferences
import com.example.data.model.ChatType
import com.example.data.model.DirectoryProfile
import com.example.data.model.MessageType
import com.example.data.model.SenderType
import com.example.data.repository.NovaMessengerRepository
import com.example.security.E2eeCryptoManager
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Handles interactive notification actions outside the app:
 * - Direct Reply (`RemoteInput`) to a chat notification without opening MainActivity
 * - Mark Read action to acknowledge read receipts and dismiss the notification
 */
class NovaNotificationActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context?, intent: Intent?) {
    if (context == null || intent == null) return
    val action = intent.action ?: return
    val chatId = intent.getStringExtra(NovaNotifications.EXTRA_CHAT_ID).orEmpty().trim()
    if (chatId.isBlank()) return

    val appCtx = context.applicationContext
    val chatTitle = intent.getStringExtra(NovaNotifications.EXTRA_CHAT_TITLE).orEmpty().ifBlank { "Notechat" }

    when (action) {
      NovaNotifications.ACTION_MARK_READ -> {
        NovaNotifications.clearChatNotification(appCtx, chatId)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
          try {
            val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
            if (uid.isNotBlank() && !chatId.startsWith("local_saved_")) {
              val repo = NovaMessengerRepository(appCtx)
              val room = repo.fetchChatRoomById(chatId)
              if (room != null) {
                repo.markLatestRoomMessagesAsRead(room)
              }
            }
          } finally {
            pendingResult.finish()
          }
        }
      }

      NovaNotifications.ACTION_MUTE_1H -> {
        NovaNotifications.muteChatTemporarily(appCtx, chatId, durationMs = 3_600_000L)
        NovaNotifications.clearChatNotification(appCtx, chatId)
      }

      NovaNotifications.ACTION_QUICK_REPLY -> {
        val replyText = RemoteInput.getResultsFromIntent(intent)
          ?.getCharSequence(NovaNotifications.KEY_TEXT_REPLY)
          ?.toString()
          ?.trim()
          .orEmpty()
        if (replyText.isBlank()) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
          try {
            val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
            if (uid.isNotBlank() && !chatId.startsWith("local_saved_")) {
              val repo = NovaMessengerRepository(appCtx)
              val room = repo.fetchChatRoomById(chatId)
              if (room != null) {
                val db = NovaMessengerRepository.createPersistentFirestore(appCtx)
                val myProfile = runCatching {
                  db.collection("directory").document(uid).get().await()
                    .toObject(DirectoryProfile::class.java)
                }.getOrNull()
                val settings = runCatching { NovaPreferences(appCtx).settingsFlow.first() }.getOrNull()
                val shouldEncrypt = (settings?.encryptMessagesEnabled ?: true) && !room.publicRoom
                val sharedKey = if (shouldEncrypt) E2eeCryptoManager.deriveSharedRoomKey(room.id) else null
                val msgType = if (room.parsedType == ChatType.CHANNEL) MessageType.POST else MessageType.TEXT
                val sendRes = repo.sendEncryptedMessage(
                  chatRoom = room,
                  plaintext = replyText,
                  myProfile = myProfile,
                  messageType = msgType,
                  senderType = SenderType.USER,
                  sharedKeyBytes = sharedKey,
                  encrypt = shouldEncrypt,
                )
                if (sendRes.isSuccess) {
                  repo.markLatestRoomMessagesAsRead(room)
                }
              }
            }
            NovaNotifications.showIncomingMessageNotification(
              context = appCtx,
              chatId = chatId,
              chatTitle = chatTitle,
              senderName = "Вы",
              previewText = replyText,
              soundEnabled = false,
              vibrateEnabled = false,
              isOutgoingReply = true,
            )
          } finally {
            pendingResult.finish()
          }
        }
      }
    }
  }
}
