package com.example.security

import android.content.Context
import com.example.data.local.NovaLocalChatHistoryCache
import com.example.data.local.NovaLocalOfflineStore
import com.example.performance.NovaMediaThumbCache
import java.io.File
import java.io.RandomAccessFile
import java.security.SecureRandom

/**
 * Secure client-side deletion utility for secret chats and self-destructing messages.
 * Overwrites cached media bytes before unlinking and scrubs local message indexes & RAM caches.
 */
object NovaSecureWipeEngine {
  private val secureRandom = SecureRandom()

  fun secureWipeFile(file: File): Boolean {
    if (!file.exists() || !file.isFile) return false
    val len = file.length()
    if (len > 0L) {
      runCatching {
        RandomAccessFile(file, "rw").use { raf ->
          val chunk = ByteArray(4096)
          var remaining = len
          raf.seek(0L)
          while (remaining > 0L) {
            secureRandom.nextBytes(chunk)
            val toWrite = minOf(remaining, chunk.size.toLong()).toInt()
            raf.write(chunk, 0, toWrite)
            remaining -= toWrite
          }
          raf.fd.sync()
          raf.seek(0L)
          chunk.fill(0)
          remaining = len
          while (remaining > 0L) {
            val toWrite = minOf(remaining, chunk.size.toLong()).toInt()
            raf.write(chunk, 0, toWrite)
            remaining -= toWrite
          }
          raf.fd.sync()
        }
      }
    }
    return runCatching { file.delete() }.getOrDefault(false)
  }

  fun scrubDeletedMessages(
    context: Context,
    uid: String,
    chatId: String,
    messageIds: List<String>,
  ): Int {
    val cleanIds = messageIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    if (cleanIds.isEmpty()) return 0

    var wipedFiles = 0
    val decryptedDir = File(context.applicationContext.filesDir, "nova_decrypted_media")
    val cacheDir = context.applicationContext.cacheDir
    val searchRoots = listOf(decryptedDir, cacheDir)

    searchRoots.forEach { root ->
      if (!root.exists()) return@forEach
      root.listFiles()?.forEach { entry ->
        if (entry.isFile && cleanIds.any { id -> entry.name.contains(id) }) {
          if (secureWipeFile(entry)) wipedFiles++
        }
      }
    }

    cleanIds.forEach { msgId ->
      if (uid.isNotBlank() && chatId.isNotBlank()) {
        NovaLocalChatHistoryCache.removeMessage(context, uid, chatId, msgId)
      }
      if (uid.isNotBlank()) {
        runCatching { NovaLocalOfflineStore.deleteMessage(context, uid, msgId) }
      }
      NovaMediaThumbCache.removeMatching(msgId)
    }
    return wipedFiles
  }

  fun purgeAllExpiredSecretMessages(
    context: Context,
    uid: String,
    nowMs: Long = System.currentTimeMillis(),
  ): Int {
    if (uid.isBlank()) return 0
    val expiredIdsByChat = NovaLocalChatHistoryCache.purgeExpiredMessages(context, uid, nowMs)
    var totalPurged = 0
    expiredIdsByChat.forEach { (chatId, msgIds) ->
      totalPurged += msgIds.size
      scrubDeletedMessages(context, uid, chatId, msgIds)
    }
    return totalPurged
  }
}
