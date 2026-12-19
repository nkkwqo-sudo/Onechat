package com.example.data.local

import android.content.Context
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.MessageDeliveryStatus
import com.example.data.model.MessageType
import com.example.data.model.SenderType
import com.google.firebase.Timestamp
import java.io.File
import java.util.Date
import java.util.concurrent.ConcurrentHashMap
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistent device-local message history index across all chats for fast offline/global keyword search.
 */
object NovaLocalChatHistoryCache {
  private const val MAX_MESSAGES_PER_CHAT = 300
  private const val DEFAULT_MEMORY_ROOMS = 24
  private const val DIR_NAME = "notechat_history_cache"

  @Volatile
  private var maxMemoryRooms: Int = DEFAULT_MEMORY_ROOMS

  private val cacheLock = Any()
  private val memoryCache = object : LinkedHashMap<String, List<ChatMessage>>(32, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<ChatMessage>>?): Boolean =
      size > maxMemoryRooms
  }

  fun configureMemoryLimit(maxRooms: Int) {
    maxMemoryRooms = maxRooms.coerceIn(2, 64)
    trimMemoryCache(maxMemoryRooms)
  }

  fun trimMemoryCache(targetRooms: Int = maxMemoryRooms / 2) {
    val cap = targetRooms.coerceAtLeast(0)
    synchronized(cacheLock) {
      while (memoryCache.size > cap) {
        val eldestKey = memoryCache.entries.firstOrNull()?.key ?: break
        memoryCache.remove(eldestKey)
      }
    }
  }

  fun memoryRoomCount(): Int = synchronized(cacheLock) { memoryCache.size }

  private fun cacheKey(uid: String, chatId: String): String = "$uid::$chatId"

  private fun historyFile(context: Context, uid: String, chatId: String): File {
    val safeUid = uid.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(48)
    val safeChat = chatId.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(64)
    val dir = File(context.applicationContext.filesDir, "$DIR_NAME/$safeUid").apply { mkdirs() }
    return File(dir, "$safeChat.json")
  }

  fun recordMessages(
    context: Context,
    uid: String,
    chatId: String,
    messages: List<ChatMessage>,
  ) {
    if (uid.isBlank() || chatId.isBlank() || messages.isEmpty()) return
    val key = cacheKey(uid, chatId)
    val existing = synchronized(cacheLock) { memoryCache[key] } ?: readFromDisk(historyFile(context, uid, chatId))
    val merged = LinkedHashMap<String, ChatMessage>()
    existing.forEach { if (it.id.isNotBlank()) merged[it.id] = it }
    messages.forEach { if (it.id.isNotBlank()) merged[it.id] = it }
    val bounded = merged.values
      .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
      .take(MAX_MESSAGES_PER_CHAT)
    synchronized(cacheLock) {
      memoryCache[key] = bounded
    }
    writeToDisk(historyFile(context, uid, chatId), bounded)
  }

  fun loadMessages(
    context: Context,
    uid: String,
    chatId: String,
  ): List<ChatMessage> {
    if (uid.isBlank() || chatId.isBlank()) return emptyList()
    val nowMs = System.currentTimeMillis()
    val key = cacheKey(uid, chatId)
    synchronized(cacheLock) {
      memoryCache[key]?.let { cached ->
        val filtered = cached.filterNot { it.isExpiredAt(nowMs) }
        if (filtered.size != cached.size) {
          memoryCache[key] = filtered
        }
        return filtered
      }
    }
    val loaded = readFromDisk(historyFile(context, uid, chatId))
    val active = loaded.filterNot { it.isExpiredAt(nowMs) }
    synchronized(cacheLock) {
      memoryCache[key] = active
    }
    if (active.size != loaded.size) {
      writeToDisk(historyFile(context, uid, chatId), active)
    }
    return active
  }

  fun replaceChatMessages(
    context: Context,
    uid: String,
    chatId: String,
    messages: List<ChatMessage>,
  ) {
    if (uid.isBlank() || chatId.isBlank()) return
    val bounded = messages
      .filter { it.id.isNotBlank() }
      .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
      .take(MAX_MESSAGES_PER_CHAT)
    val key = cacheKey(uid, chatId)
    synchronized(cacheLock) {
      memoryCache[key] = bounded
    }
    writeToDisk(historyFile(context, uid, chatId), bounded)
  }

  fun loadAllChatsForUser(context: Context, uid: String): Map<String, List<ChatMessage>> {
    if (uid.isBlank()) return emptyMap()
    val safeUid = uid.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(48)
    val dir = File(context.applicationContext.filesDir, "$DIR_NAME/$safeUid")
    val result = LinkedHashMap<String, List<ChatMessage>>()
    if (dir.exists()) {
      dir.listFiles()?.forEach { file ->
        if (file.isFile && file.name.endsWith(".json")) {
          val list = readFromDisk(file)
          val resolvedChatId = list.firstOrNull { it.chatId.isNotBlank() }?.chatId
            ?: file.name.removeSuffix(".json")
          if (resolvedChatId.isNotBlank() && list.isNotEmpty()) {
            result[resolvedChatId] = list
          }
        }
      }
    }
    val prefix = "$uid::"
    synchronized(cacheLock) {
      memoryCache.forEach { (key, list) ->
        if (key.startsWith(prefix) && list.isNotEmpty()) {
          result[key.removePrefix(prefix)] = list
        }
      }
    }
    return result
  }

  fun purgeExpiredMessages(
    context: Context,
    uid: String,
    nowMs: Long = System.currentTimeMillis(),
  ): Map<String, List<String>> {
    if (uid.isBlank()) return emptyMap()
    val purgedByChat = LinkedHashMap<String, List<String>>()
    val safeUid = uid.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(48)
    val dir = File(context.applicationContext.filesDir, "$DIR_NAME/$safeUid")
    if (dir.exists()) {
      dir.listFiles()?.forEach { file ->
        if (file.isFile && file.name.endsWith(".json")) {
          val loaded = readFromDisk(file)
          val expired = loaded.filter { it.isExpiredAt(nowMs) }
          if (expired.isNotEmpty()) {
            val chatId = loaded.firstOrNull { it.chatId.isNotBlank() }?.chatId
              ?: file.name.removeSuffix(".json")
            val active = loaded.filterNot { it.isExpiredAt(nowMs) }
            purgedByChat[chatId] = expired.map { it.id }
            synchronized(cacheLock) {
              memoryCache[cacheKey(uid, chatId)] = active
            }
            writeToDisk(file, active)
          }
        }
      }
    }
    return purgedByChat
  }

  fun removeMessage(
    context: Context,
    uid: String,
    chatId: String,
    messageId: String,
  ) {
    if (uid.isBlank() || chatId.isBlank() || messageId.isBlank()) return
    val updated = loadMessages(context, uid, chatId).filterNot { it.id == messageId }
    synchronized(cacheLock) {
      memoryCache[cacheKey(uid, chatId)] = updated
    }
    writeToDisk(historyFile(context, uid, chatId), updated)
  }

  fun removeChat(
    context: Context,
    uid: String,
    chatId: String,
  ) {
    if (uid.isBlank() || chatId.isBlank()) return
    synchronized(cacheLock) {
      memoryCache.remove(cacheKey(uid, chatId))
    }
    runCatching { historyFile(context, uid, chatId).delete() }
  }

  fun clearForUser(context: Context, uid: String) {
    if (uid.isBlank()) return
    val prefix = "$uid::"
    synchronized(cacheLock) {
      memoryCache.keys.filter { it.startsWith(prefix) }.forEach { memoryCache.remove(it) }
    }
    val safeUid = uid.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(48)
    runCatching { File(context.applicationContext.filesDir, "$DIR_NAME/$safeUid").deleteRecursively() }
    runCatching { restoredRoomsFile(context, uid).delete() }
  }

  private fun restoredRoomsFile(context: Context, uid: String): File {
    val safeUid = uid.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(48)
    val dir = File(context.applicationContext.filesDir, "$DIR_NAME/$safeUid").apply { mkdirs() }
    return File(dir, "_restored_rooms.meta")
  }

  fun saveRestoredRooms(context: Context, uid: String, rooms: List<ChatRoom>) {
    if (uid.isBlank()) return
    runCatching {
      val arr = JSONArray()
      rooms.forEach { r ->
        if (r.id.isBlank()) return@forEach
        arr.put(
          JSONObject().apply {
            put("id", r.id)
            put("chatType", r.chatType)
            put("title", r.title)
            put("description", r.description)
            put("ownerId", r.ownerId)
            put("memberUids", JSONArray(r.memberUids))
            put("publicRoom", r.publicRoom)
            put("username", r.username)
            put("inviteCode", r.inviteCode)
            put("avatarPreset", r.avatarPreset)
            put("lastMessagePreview", r.lastMessagePreview)
            put("lastMessageSenderName", r.lastMessageSenderName)
            put("encryptionAlgorithm", r.encryptionAlgorithm)
            put("keyFingerprint", r.keyFingerprint)
            put("updatedAtMs", r.updatedAt?.toDate()?.time ?: System.currentTimeMillis())
          },
        )
      }
      val file = restoredRoomsFile(context, uid)
      val tmp = File(file.parentFile, "${file.name}.tmp")
      tmp.writeText(arr.toString())
      if (!tmp.renameTo(file)) {
        file.writeText(arr.toString())
        tmp.delete()
      }
    }
  }

  fun loadRestoredRooms(context: Context, uid: String): List<ChatRoom> {
    if (uid.isBlank()) return emptyList()
    val file = restoredRoomsFile(context, uid)
    if (!file.exists()) return emptyList()
    return runCatching {
      val arr = JSONArray(file.readText())
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.optJSONObject(i) ?: continue
          val cid = o.optString("id")
          if (cid.isBlank()) continue
          val membersArr = o.optJSONArray("memberUids")
          val memberUids = if (membersArr != null) {
            List(membersArr.length()) { idx -> membersArr.optString(idx) }.filter { it.isNotBlank() }
          } else {
            emptyList()
          }
          val updatedMs = o.optLong("updatedAtMs", 0L)
          add(
            ChatRoom(
              id = cid,
              chatType = o.optString("chatType", ChatType.DIRECT.name),
              title = o.optString("title", "Чат"),
              description = o.optString("description"),
              ownerId = o.optString("ownerId"),
              memberUids = memberUids,
              publicRoom = o.optBoolean("publicRoom", false),
              username = o.optString("username"),
              inviteCode = o.optString("inviteCode"),
              avatarPreset = o.optString("avatarPreset", "nova_cyan"),
              lastMessagePreview = o.optString("lastMessagePreview"),
              lastMessageSenderName = o.optString("lastMessageSenderName"),
              encryptionAlgorithm = o.optString("encryptionAlgorithm", "AES-256-GCM"),
              keyFingerprint = o.optString("keyFingerprint"),
              updatedAt = updatedMs.takeIf { it > 0L }?.let { Timestamp(Date(it)) },
            ),
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun writeToDisk(file: File, messages: List<ChatMessage>) {
    runCatching {
      val arr = JSONArray()
      messages.forEach { m ->
        val reactionsObj = JSONObject().apply {
          m.reactions.forEach { (k, v) -> put(k, JSONArray(v)) }
        }
        val pollVotesObj = JSONObject().apply {
          m.pollVotes.forEach { (k, v) -> put(k, JSONArray(v)) }
        }
        arr.put(
          JSONObject().apply {
            put("id", m.id)
            put("chatId", m.chatId)
            put("authorUid", m.authorUid)
            put("senderId", m.senderId)
            put("senderName", m.senderName)
            put("senderNovaId", m.senderNovaId)
            put("senderType", m.senderType)
            put("messageType", m.messageType)
            put("ciphertext", m.ciphertext)
            put("iv", m.iv)
            put("encrypted", m.encrypted)
            put("stickerId", m.stickerId)
            put("gameId", m.gameId)
            put("mediaUrl", m.mediaUrl)
            put("mediaIv", m.mediaIv)
            put("mediaFileName", m.mediaFileName)
            put("mediaMimeType", m.mediaMimeType)
            put("mediaDurationMs", m.mediaDurationMs)
            put("mediaSizeBytes", m.mediaSizeBytes)
            put("pollQuestion", m.pollQuestion)
            put("pollOptions", JSONArray(m.pollOptions))
            put("pollVotes", pollVotesObj)
            put("pollMultipleChoice", m.pollMultipleChoice)
            put("reactions", reactionsObj)
            put("reactionEmojis", JSONArray(m.reactionEmojis.ifEmpty { m.reactions.keys.toList() }))
            put("replyToMessageId", m.replyToMessageId)
            put("replyToSenderName", m.replyToSenderName)
            put("replyToPreview", m.replyToPreview)
            put("forwardedFromName", m.forwardedFromName)
            put("edited", m.edited)
            put("selfDestructSec", m.selfDestructSec)
            put("destructAtMillis", m.destructAtMillis)
            put("deliveryStatus", m.deliveryStatus)
            put("readBy", JSONArray(m.readBy))
            put("createdAtMs", m.createdAt?.toDate()?.time ?: 0L)
            put("deliveredAtMs", m.deliveredAt?.toDate()?.time ?: 0L)
            put("readAtMs", m.readAt?.toDate()?.time ?: 0L)
          },
        )
      }
      val tmp = File(file.parentFile, "${file.name}.tmp")
      tmp.writeText(arr.toString())
      if (!tmp.renameTo(file)) {
        file.writeText(arr.toString())
        tmp.delete()
      }
    }
  }

  private fun readFromDisk(file: File): List<ChatMessage> {
    if (!file.exists()) return emptyList()
    return runCatching {
      val arr = JSONArray(file.readText())
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.optJSONObject(i) ?: continue
          val id = o.optString("id")
          if (id.isBlank()) continue
          val pollArr = o.optJSONArray("pollOptions")
          val pollOptions = if (pollArr != null) {
            List(pollArr.length()) { idx -> pollArr.optString(idx) }.filter { it.isNotBlank() }
          } else {
            emptyList()
          }
          val reactionsObj = o.optJSONObject("reactions")
          val reactionsMap = buildMap<String, List<String>> {
            if (reactionsObj != null) {
              reactionsObj.keys().forEach { k ->
                val listArr = reactionsObj.optJSONArray(k)
                if (listArr != null) {
                  put(k, List(listArr.length()) { idx -> listArr.optString(idx) }.filter { it.isNotBlank() })
                }
              }
            }
          }
          val pollVotesObj = o.optJSONObject("pollVotes")
          val pollVotesMap = buildMap<String, List<String>> {
            if (pollVotesObj != null) {
              pollVotesObj.keys().forEach { k ->
                val listArr = pollVotesObj.optJSONArray(k)
                if (listArr != null) {
                  put(k, List(listArr.length()) { idx -> listArr.optString(idx) }.filter { it.isNotBlank() })
                }
              }
            }
          }
          val reactionEmojisArr = o.optJSONArray("reactionEmojis")
          val reactionEmojis = if (reactionEmojisArr != null) {
            List(reactionEmojisArr.length()) { idx -> reactionEmojisArr.optString(idx) }.filter { it.isNotBlank() }
          } else {
            reactionsMap.keys.toList()
          }
          val readArr = o.optJSONArray("readBy")
          val readBy = if (readArr != null) {
            List(readArr.length()) { idx -> readArr.optString(idx) }.filter { it.isNotBlank() }
          } else {
            emptyList()
          }
          val createdMs = o.optLong("createdAtMs", 0L)
          val deliveredMs = o.optLong("deliveredAtMs", 0L)
          val readMs = o.optLong("readAtMs", 0L)
          add(
            ChatMessage(
              id = id,
              chatId = o.optString("chatId"),
              authorUid = o.optString("authorUid"),
              senderId = o.optString("senderId"),
              senderName = o.optString("senderName"),
              senderNovaId = o.optString("senderNovaId"),
              senderType = o.optString("senderType", SenderType.USER.name),
              messageType = o.optString("messageType", MessageType.TEXT.name),
              ciphertext = o.optString("ciphertext"),
              iv = o.optString("iv"),
              encrypted = o.optBoolean("encrypted", false),
              stickerId = o.optString("stickerId"),
              gameId = o.optString("gameId"),
              mediaUrl = o.optString("mediaUrl"),
              mediaIv = o.optString("mediaIv"),
              mediaFileName = o.optString("mediaFileName"),
              mediaMimeType = o.optString("mediaMimeType"),
              mediaDurationMs = o.optLong("mediaDurationMs", 0L),
              mediaSizeBytes = o.optLong("mediaSizeBytes", 0L),
              pollQuestion = o.optString("pollQuestion"),
              pollOptions = pollOptions,
              pollVotes = pollVotesMap,
              pollMultipleChoice = o.optBoolean("pollMultipleChoice", false),
              reactions = reactionsMap,
              reactionEmojis = reactionEmojis,
              replyToMessageId = o.optString("replyToMessageId"),
              replyToSenderName = o.optString("replyToSenderName"),
              replyToPreview = o.optString("replyToPreview"),
              forwardedFromName = o.optString("forwardedFromName"),
              edited = o.optBoolean("edited", false),
              selfDestructSec = o.optInt("selfDestructSec", 0),
              destructAtMillis = o.optLong("destructAtMillis", 0L),
              deliveryStatus = o.optString("deliveryStatus", MessageDeliveryStatus.SENT.name),
              readBy = readBy,
              createdAt = createdMs.takeIf { it > 0L }?.let { Timestamp(Date(it)) },
              deliveredAt = deliveredMs.takeIf { it > 0L }?.let { Timestamp(Date(it)) },
              readAt = readMs.takeIf { it > 0L }?.let { Timestamp(Date(it)) },
            ),
          )
        }
      }
    }.getOrDefault(emptyList())
  }
}
