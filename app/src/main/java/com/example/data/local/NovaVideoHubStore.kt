package com.example.data.local

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.data.model.BUILTIN_NOVA_VIDEOS
import com.example.data.model.NovaVideoItem
import com.example.data.model.NovaVideoKind
import com.example.data.model.NovaVideoReaction
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

data class NovaVideoHubSnapshot(
  val videos: List<NovaVideoItem>,
  val reactions: Map<String, NovaVideoReaction>,
  val favoriteIds: Set<String>,
) {
  fun reactionFor(videoId: String): NovaVideoReaction = reactions[videoId] ?: NovaVideoReaction.NONE

  fun isFavorite(videoId: String): Boolean = favoriteIds.contains(videoId)

  fun displayLikes(item: NovaVideoItem): Int {
    val bonus = if (reactionFor(item.id) == NovaVideoReaction.LIKE) 1 else 0
    return (item.baseLikes + bonus).coerceAtLeast(0)
  }

  fun displayDislikes(item: NovaVideoItem): Int {
    val bonus = if (reactionFor(item.id) == NovaVideoReaction.DISLIKE) 1 else 0
    return (item.baseDislikes + bonus).coerceAtLeast(0)
  }
}

data class CopiedVideoResult(
  val file: File,
  val durationSec: Int,
)

class NovaVideoHubStore(private val context: Context) {
  private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun loadSnapshot(): NovaVideoHubSnapshot {
    val reactions = readReactions()
    val favorites = readFavorites()
    val userVideos = readUserVideos()
    val combined = userVideos.sortedByDescending { it.createdAtMs } + BUILTIN_NOVA_VIDEOS
    return NovaVideoHubSnapshot(
      videos = combined,
      reactions = reactions,
      favoriteIds = favorites,
    )
  }

  fun toggleLike(videoId: String): NovaVideoHubSnapshot {
    val reactions = readReactions().toMutableMap()
    val current = reactions[videoId] ?: NovaVideoReaction.NONE
    if (current == NovaVideoReaction.LIKE) {
      reactions.remove(videoId)
    } else {
      reactions[videoId] = NovaVideoReaction.LIKE
    }
    writeReactions(reactions)
    return loadSnapshot()
  }

  fun toggleDislike(videoId: String): NovaVideoHubSnapshot {
    val reactions = readReactions().toMutableMap()
    val current = reactions[videoId] ?: NovaVideoReaction.NONE
    if (current == NovaVideoReaction.DISLIKE) {
      reactions.remove(videoId)
    } else {
      reactions[videoId] = NovaVideoReaction.DISLIKE
    }
    writeReactions(reactions)
    return loadSnapshot()
  }

  fun toggleFavorite(videoId: String): NovaVideoHubSnapshot {
    val favorites = readFavorites().toMutableSet()
    if (!favorites.add(videoId)) {
      favorites.remove(videoId)
    }
    writeFavorites(favorites)
    return loadSnapshot()
  }

  fun addUserVideo(
    title: String,
    description: String,
    category: String,
    kind: NovaVideoKind,
    localFilePath: String,
    durationSec: Int,
    author: String = "Моё видео",
  ): NovaVideoHubSnapshot {
    val cleanTitle = title.trim().ifEmpty {
      if (kind == NovaVideoKind.SHORT) "Новое короткое видео" else "Новое видео"
    }
    val cleanDesc = description.trim().ifEmpty { "Загружено пользователем с устройства." }
    val cleanCategory = category.trim().ifEmpty { "Мои" }
    val accentPair = if (kind == NovaVideoKind.SHORT) {
      0xFFEC4899L to 0xFF8B5CF6L
    } else {
      0xFF0EA5E9L to 0xFF14B8A6L
    }

    val newItem = NovaVideoItem(
      id = "user_${UUID.randomUUID()}",
      title = cleanTitle,
      description = cleanDesc,
      author = author.trim().ifEmpty { "Моё видео" },
      category = cleanCategory,
      kind = kind,
      mediaUrlOrPath = localFilePath,
      isLocalFile = true,
      durationSec = durationSec.coerceAtLeast(0),
      baseLikes = 0,
      baseDislikes = 0,
      accentStartArgb = accentPair.first,
      accentEndArgb = accentPair.second,
      createdAtMs = System.currentTimeMillis(),
      isUserUploaded = true,
    )

    val list = readUserVideos().toMutableList()
    list.add(0, newItem)
    writeUserVideos(list)
    return loadSnapshot()
  }

  fun deleteUserVideo(videoId: String): NovaVideoHubSnapshot {
    val list = readUserVideos().toMutableList()
    val target = list.firstOrNull { it.id == videoId }
    if (target != null) {
      list.remove(target)
      writeUserVideos(list)
      if (target.isLocalFile) {
        val file = File(target.mediaUrlOrPath)
        val userDir = File(context.filesDir, USER_VIDEOS_DIR)
        runCatching {
          if (file.canonicalPath.startsWith(userDir.canonicalPath) && file.exists()) {
            file.delete()
          }
        }
      }
      val reactions = readReactions().toMutableMap()
      if (reactions.remove(videoId) != null) writeReactions(reactions)
      val favorites = readFavorites().toMutableSet()
      if (favorites.remove(videoId)) writeFavorites(favorites)
    }
    return loadSnapshot()
  }

  private fun readReactions(): Map<String, NovaVideoReaction> {
    val raw = prefs.getString(KEY_REACTIONS, null) ?: return emptyMap()
    return runCatching {
      val obj = JSONObject(raw)
      val map = LinkedHashMap<String, NovaVideoReaction>()
      val keys = obj.keys()
      while (keys.hasNext()) {
        val key = keys.next()
        val value = runCatching { NovaVideoReaction.valueOf(obj.optString(key)) }.getOrNull()
        if (value != null && value != NovaVideoReaction.NONE) {
          map[key] = value
        }
      }
      map
    }.getOrDefault(emptyMap())
  }

  private fun writeReactions(reactions: Map<String, NovaVideoReaction>) {
    val obj = JSONObject()
    reactions.forEach { (id, reaction) ->
      if (reaction != NovaVideoReaction.NONE) {
        obj.put(id, reaction.name)
      }
    }
    prefs.edit().putString(KEY_REACTIONS, obj.toString()).apply()
  }

  private fun readFavorites(): Set<String> {
    val raw = prefs.getString(KEY_FAVORITES, null) ?: return emptySet()
    return runCatching {
      val arr = JSONArray(raw)
      val set = LinkedHashSet<String>()
      for (i in 0 until arr.length()) {
        val id = arr.optString(i)
        if (id.isNotBlank()) set.add(id)
      }
      set
    }.getOrDefault(emptySet())
  }

  private fun writeFavorites(favorites: Set<String>) {
    val arr = JSONArray()
    favorites.forEach { arr.put(it) }
    prefs.edit().putString(KEY_FAVORITES, arr.toString()).apply()
  }

  private fun readUserVideos(): List<NovaVideoItem> {
    val raw = prefs.getString(KEY_USER_VIDEOS, null) ?: return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      val result = mutableListOf<NovaVideoItem>()
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val path = obj.optString("mediaUrlOrPath")
        val id = obj.optString("id")
        if (id.isBlank() || path.isBlank()) continue
        val kind = runCatching {
          NovaVideoKind.valueOf(obj.optString("kind", NovaVideoKind.REGULAR.name))
        }.getOrDefault(NovaVideoKind.REGULAR)
        result.add(
          NovaVideoItem(
            id = id,
            title = obj.optString("title", "Видео"),
            description = obj.optString("description", ""),
            author = obj.optString("author", "Моё видео"),
            category = obj.optString("category", "Мои"),
            kind = kind,
            mediaUrlOrPath = path,
            isLocalFile = obj.optBoolean("isLocalFile", true),
            durationSec = obj.optInt("durationSec", 0),
            baseLikes = 0,
            baseDislikes = 0,
            accentStartArgb = obj.optLong("accentStartArgb", 0xFF0EA5E9L),
            accentEndArgb = obj.optLong("accentEndArgb", 0xFF14B8A6L),
            createdAtMs = obj.optLong("createdAtMs", 0L),
            isUserUploaded = true,
          ),
        )
      }
      result
    }.getOrDefault(emptyList())
  }

  private fun writeUserVideos(videos: List<NovaVideoItem>) {
    val arr = JSONArray()
    videos.forEach { item ->
      arr.put(
        JSONObject()
          .put("id", item.id)
          .put("title", item.title)
          .put("description", item.description)
          .put("author", item.author)
          .put("category", item.category)
          .put("kind", item.kind.name)
          .put("mediaUrlOrPath", item.mediaUrlOrPath)
          .put("isLocalFile", item.isLocalFile)
          .put("durationSec", item.durationSec)
          .put("accentStartArgb", item.accentStartArgb)
          .put("accentEndArgb", item.accentEndArgb)
          .put("createdAtMs", item.createdAtMs),
      )
    }
    prefs.edit().putString(KEY_USER_VIDEOS, arr.toString()).apply()
  }

  companion object {
    private const val PREFS_NAME = "nova_video_hub_prefs"
    private const val KEY_REACTIONS = "reactions_json"
    private const val KEY_FAVORITES = "favorites_json"
    private const val KEY_USER_VIDEOS = "user_videos_json"
    private const val USER_VIDEOS_DIR = "user_videos"

    fun copyPickedVideoToAppStorage(context: Context, uri: Uri): CopiedVideoResult? {
      return runCatching {
        val dir = File(context.filesDir, USER_VIDEOS_DIR).apply { mkdirs() }
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
        val ext = when {
          mime.contains("webm") -> "webm"
          mime.contains("quicktime") || mime.contains("mov") -> "mov"
          mime.contains("mkv") -> "mkv"
          else -> "mp4"
        }
        val destFile = File(dir, "vid_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
          FileOutputStream(destFile).use { output ->
            input.copyTo(output)
          }
        } ?: return null

        val durationSec = runCatching {
          val retriever = MediaMetadataRetriever()
          try {
            retriever.setDataSource(destFile.absolutePath)
            val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            (ms / 1000L).toInt().coerceAtLeast(0)
          } finally {
            retriever.release()
          }
        }.getOrDefault(0)

        CopiedVideoResult(file = destFile, durationSec = durationSec)
      }.getOrNull()
    }
  }
}
