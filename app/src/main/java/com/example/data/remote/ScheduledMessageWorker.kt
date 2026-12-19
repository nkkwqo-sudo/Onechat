package com.example.data.remote

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.NovaLocalOfflineStore
import com.example.data.local.NovaPreferences
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.DirectoryProfile
import com.example.data.model.MessageType
import com.example.data.model.ScheduledMessageTask
import com.example.data.model.SenderType
import com.example.data.repository.NovaMessengerRepository
import com.example.security.E2eeCryptoManager
import com.google.firebase.auth.FirebaseAuth
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await

class ScheduledMessageWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val taskId = inputData.getString(KEY_TASK_ID).orEmpty()
    val inputUid = inputData.getString(KEY_UID).orEmpty()
    if (taskId.isBlank()) return Result.success()

    val prefs = NovaPreferences(applicationContext)
    val effectiveUid = inputUid.ifBlank {
      FirebaseAuth.getInstance().currentUser?.uid
        ?: prefs.activeLocalUidFlow.first().orEmpty()
    }
    if (effectiveUid.isBlank()) return Result.success()

    val task = prefs.getScheduledMessagesSnapshot(effectiveUid).firstOrNull { it.id == taskId }
      ?: return Result.success()

    return try {
      val repo = NovaMessengerRepository(applicationContext)
      val isLocalAccount = effectiveUid.startsWith("local_")
      val room: ChatRoom
      val myProfile: DirectoryProfile?

      if (isLocalAccount || task.chatId.startsWith("local_saved_")) {
        room = ChatRoom(
          id = task.chatId,
          chatType = ChatType.DIRECT.name,
          title = task.chatTitle.ifBlank { "Заметки Notechat" },
          ownerId = effectiveUid,
          memberUids = listOf(effectiveUid),
          publicRoom = task.publicRoom,
        )
        myProfile = NovaLocalOfflineStore.readExistingProfileIfAny(applicationContext, effectiveUid)
      } else {
        val currentFbUid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
        if (currentFbUid.isBlank() || (task.uid.isNotBlank() && currentFbUid != task.uid)) {
          if (runAttemptCount < 3) return Result.retry()
          prefs.removeScheduledMessage(effectiveUid, task.id)
          return Result.failure()
        }
        val fetched = repo.fetchChatRoomById(task.chatId)
        if (fetched == null) {
          if (runAttemptCount < 2) return Result.retry()
          prefs.removeScheduledMessage(effectiveUid, task.id)
          return Result.failure()
        }
        room = fetched
        myProfile = runCatching {
          NovaMessengerRepository.createPersistentFirestore(applicationContext)
            .collection("directory")
            .document(currentFbUid)
            .get()
            .await()
            .toObject(DirectoryProfile::class.java)
        }.getOrNull()
      }

      val sharedKey = if (task.encrypt) E2eeCryptoManager.deriveSharedRoomKey(room.id) else null
      val msgType = if (room.parsedType == ChatType.CHANNEL) MessageType.POST else MessageType.TEXT
      val res = repo.sendEncryptedMessage(
        chatRoom = room,
        plaintext = task.text,
        myProfile = myProfile,
        messageType = msgType,
        senderType = SenderType.USER,
        sharedKeyBytes = sharedKey,
        encrypt = task.encrypt && sharedKey != null,
      )

      if (res.isSuccess) {
        prefs.removeScheduledMessage(effectiveUid, task.id)
        if (!NovaBackgroundSyncWorker.isForeground()) {
          val settings = runCatching { prefs.settingsFlow.first() }.getOrNull()
          if (settings == null || settings.notificationsEnabled) {
            val preview = if (settings?.hideNotificationPreview == true) {
              "Отложенное сообщение отправлено"
            } else {
              task.text.take(120)
            }
            NovaNotifications.showIncomingMessageNotification(
              context = applicationContext,
              chatId = room.id,
              chatTitle = task.chatTitle.ifBlank { "Notechat" },
              senderName = "Отправлено по расписанию",
              previewText = preview,
              soundEnabled = settings?.messageSoundsEnabled ?: true,
              vibrateEnabled = settings?.vibrateEnabled ?: true,
            )
          }
        }
        Result.success()
      } else {
        if (runAttemptCount < 3) Result.retry() else Result.failure()
      }
    } catch (t: Throwable) {
      Log.w(TAG, "Scheduled send failed for $taskId: ${t.message}")
      if (runAttemptCount < 3) Result.retry() else Result.failure()
    }
  }

  companion object {
    private const val TAG = "ScheduledMsgWorker"
    private const val KEY_TASK_ID = "scheduled_task_id"
    private const val KEY_UID = "scheduled_uid"
    private const val WORK_PREFIX = "notechat_scheduled_msg_"

    fun workNameForTask(taskId: String): String = "$WORK_PREFIX$taskId"

    fun scheduleTask(context: Context, task: ScheduledMessageTask) {
      if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return
      if (task.id.isBlank()) return
      runCatching {
        val delayMs = (task.scheduledAtMillis - System.currentTimeMillis()).coerceAtLeast(1_500L)
        val input = Data.Builder()
          .putString(KEY_TASK_ID, task.id)
          .putString(KEY_UID, task.uid)
          .build()
        val constraintsBuilder = Constraints.Builder()
        if (!task.chatId.startsWith("local_saved_") && !task.uid.startsWith("local_")) {
          constraintsBuilder.setRequiredNetworkType(NetworkType.CONNECTED)
        }
        val request = OneTimeWorkRequestBuilder<ScheduledMessageWorker>()
          .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
          .setConstraints(constraintsBuilder.build())
          .setInputData(input)
          .addTag(WORK_PREFIX)
          .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
          workNameForTask(task.id),
          ExistingWorkPolicy.REPLACE,
          request,
        )
      }
    }

    fun cancelTask(context: Context, taskId: String) {
      if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return
      if (taskId.isBlank()) return
      runCatching {
        WorkManager.getInstance(context.applicationContext)
          .cancelUniqueWork(workNameForTask(taskId))
      }
    }

    suspend fun rescheduleAllPending(context: Context, uid: String) {
      if (uid.isBlank() || Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return
      val pending = runCatching { NovaPreferences(context).getScheduledMessagesSnapshot(uid) }
        .getOrDefault(emptyList())
      pending.forEach { task ->
        scheduleTask(context, task)
      }
    }
  }
}
