package com.example.data.local

import android.content.Context
import androidx.compose.runtime.Immutable
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class ChatBookmarkItem(
  val id: String,
  val chatId: String = "",
  val chatTitle: String = "",
  val messageId: String = "",
  val senderName: String = "",
  val text: String,
  val messageType: String = "TEXT",
  val snippetTitle: String = "",
  val isSnippet: Boolean = false,
  val savedAtMs: Long = 0L,
)

object NovaBookmarksCodec {
  fun encode(items: List<ChatBookmarkItem>): String {
    val arr = JSONArray()
    items.forEach { item ->
      arr.put(
        JSONObject()
          .put("id", item.id)
          .put("chatId", item.chatId)
          .put("chatTitle", item.chatTitle)
          .put("messageId", item.messageId)
          .put("senderName", item.senderName)
          .put("text", item.text)
          .put("messageType", item.messageType)
          .put("snippetTitle", item.snippetTitle)
          .put("isSnippet", item.isSnippet)
          .put("savedAtMs", item.savedAtMs),
      )
    }
    return arr.toString()
  }

  fun decode(raw: String?): List<ChatBookmarkItem> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val id = obj.optString("id")
          val text = obj.optString("text")
          if (id.isBlank() || text.isBlank()) continue
          add(
            ChatBookmarkItem(
              id = id,
              chatId = obj.optString("chatId", ""),
              chatTitle = obj.optString("chatTitle", ""),
              messageId = obj.optString("messageId", ""),
              senderName = obj.optString("senderName", ""),
              text = text,
              messageType = obj.optString("messageType", "TEXT"),
              snippetTitle = obj.optString("snippetTitle", ""),
              isSnippet = obj.optBoolean("isSnippet", false),
              savedAtMs = obj.optLong("savedAtMs", 0L),
            ),
          )
        }
      }
    }.getOrDefault(emptyList())
  }
}

class NovaBookmarksStore(context: Context) {
  private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private fun keyForUser(userId: String): String =
    "bookmarks_${userId.ifBlank { "default" }}"

  fun loadAll(userId: String): List<ChatBookmarkItem> =
    NovaBookmarksCodec.decode(prefs.getString(keyForUser(userId), null))
      .sortedByDescending { it.savedAtMs }

  private fun saveAll(userId: String, items: List<ChatBookmarkItem>) {
    val trimmed = items.sortedByDescending { it.savedAtMs }.take(MAX_BOOKMARKS)
    prefs.edit().putString(keyForUser(userId), NovaBookmarksCodec.encode(trimmed)).apply()
  }

  fun toggleMessageBookmark(
    userId: String,
    chatId: String,
    chatTitle: String,
    messageId: String,
    senderName: String,
    text: String,
    messageType: String = "TEXT",
  ): Pair<Boolean, List<ChatBookmarkItem>> {
    val current = loadAll(userId).toMutableList()
    val existingIdx = current.indexOfFirst { !it.isSnippet && it.chatId == chatId && it.messageId == messageId }
    if (existingIdx >= 0) {
      current.removeAt(existingIdx)
      saveAll(userId, current)
      return false to current.sortedByDescending { it.savedAtMs }
    }
    val cleanText = text.trim().take(2000)
    if (cleanText.isEmpty()) return false to current.sortedByDescending { it.savedAtMs }
    val item = ChatBookmarkItem(
      id = "bmk_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(6)}",
      chatId = chatId,
      chatTitle = chatTitle.trim().take(80),
      messageId = messageId,
      senderName = senderName.trim().ifBlank { "Сообщение" }.take(80),
      text = cleanText,
      messageType = messageType,
      isSnippet = false,
      savedAtMs = System.currentTimeMillis(),
    )
    current.add(0, item)
    saveAll(userId, current)
    return true to current.sortedByDescending { it.savedAtMs }
  }

  fun addSnippet(
    userId: String,
    title: String,
    text: String,
  ): List<ChatBookmarkItem> {
    val cleanText = text.trim().take(2000)
    if (cleanText.isEmpty()) return loadAll(userId)
    val cleanTitle = title.trim().ifBlank { cleanText.lineSequence().firstOrNull().orEmpty().take(36) }.take(60)
    val current = loadAll(userId).toMutableList()
    current.add(
      0,
      ChatBookmarkItem(
        id = "snp_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(6)}",
        snippetTitle = cleanTitle,
        text = cleanText,
        messageType = "TEXT",
        isSnippet = true,
        savedAtMs = System.currentTimeMillis(),
      ),
    )
    saveAll(userId, current)
    return current.sortedByDescending { it.savedAtMs }
  }

  fun deleteBookmark(userId: String, bookmarkId: String): List<ChatBookmarkItem> {
    val updated = loadAll(userId).filterNot { it.id == bookmarkId }
    saveAll(userId, updated)
    return updated
  }

  companion object {
    private const val PREFS_NAME = "nova_chat_bookmarks_prefs"
    private const val MAX_BOOKMARKS = 300
  }
}
