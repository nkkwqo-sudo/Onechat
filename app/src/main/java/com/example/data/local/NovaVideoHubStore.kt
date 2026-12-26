package com.example.data.local

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.data.model.BUILTIN_NOVA_VIDEOS
import com.example.data.model.BUILTIN_VIDEO_CHANNELS
import com.example.data.model.NovaChannelCreatorStats
import com.example.data.model.NovaVideoChannel
import com.example.data.model.NovaVideoComment
import com.example.data.model.NovaVideoItem
import com.example.data.model.NovaVideoKind
import com.example.data.model.NovaVideoReaction
import com.example.data.model.normalizeChannelHandle
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

data class NovaVideoHubSnapshot(
  val videos: List<NovaVideoItem>,
  val reactions: Map<String, NovaVideoReaction>,
  val favoriteIds: Set<String>,
  val channels: List<NovaVideoChannel> = BUILTIN_VIDEO_CHANNELS,
  val subscribedChannelIds: Set<String> = emptySet(),
  val viewedVideoIds: Set<String> = emptySet(),
  val currentUid: String = "",
) {
  fun reactionFor(videoId: String): NovaVideoReaction {
    val local = reactions[videoId]
    if (local != null) return local
    val video = videos.firstOrNull { it.id == videoId }
    if (video != null && currentUid.isNotBlank()) {
      if (currentUid in video.likedBy) return NovaVideoReaction.LIKE
      if (currentUid in video.dislikedBy) return NovaVideoReaction.DISLIKE
    }
    return NovaVideoReaction.NONE
  }

  fun isFavorite(videoId: String): Boolean = favoriteIds.contains(videoId)

  fun displayLikes(item: NovaVideoItem): Int {
    val effective = reactionFor(item.id)
    if (item.authorUid.isNotBlank() || item.likedBy.isNotEmpty() || item.dislikedBy.isNotEmpty()) {
      val alreadyInRemote = currentUid.isNotBlank() && currentUid in item.likedBy
      val delta = when {
        effective == NovaVideoReaction.LIKE && !alreadyInRemote -> 1
        effective != NovaVideoReaction.LIKE && alreadyInRemote -> -1
        else -> 0
      }
      return (item.baseLikes + item.likedBy.size + delta).coerceAtLeast(0)
    }
    val bonus = if (effective == NovaVideoReaction.LIKE) 1 else 0
    return (item.baseLikes + bonus).coerceAtLeast(0)
  }

  fun displayDislikes(item: NovaVideoItem): Int {
    val effective = reactionFor(item.id)
    if (item.authorUid.isNotBlank() || item.likedBy.isNotEmpty() || item.dislikedBy.isNotEmpty()) {
      val alreadyInRemote = currentUid.isNotBlank() && currentUid in item.dislikedBy
      val delta = when {
        effective == NovaVideoReaction.DISLIKE && !alreadyInRemote -> 1
        effective != NovaVideoReaction.DISLIKE && alreadyInRemote -> -1
        else -> 0
      }
      return (item.baseDislikes + item.dislikedBy.size + delta).coerceAtLeast(0)
    }
    val bonus = if (effective == NovaVideoReaction.DISLIKE) 1 else 0
    return (item.baseDislikes + bonus).coerceAtLeast(0)
  }

  fun channelFor(item: NovaVideoItem): NovaVideoChannel {
    val targetId = item.resolvedChannelId()
    return channels.firstOrNull { it.id == targetId }
      ?: NovaVideoChannel(
        id = targetId,
        title = item.resolvedChannelTitle(),
        handle = item.resolvedChannelHandle(),
        avatarEmoji = item.channelAvatarEmoji.ifBlank { "📺" },
        description = "Автор каналов Notechat Видео и Короткие",
        ownerUid = item.authorUid,
        linkedChatId = item.linkedChatId,
        baseSubscribers = 0,
        isVerified = item.isChannelVerified,
        accentStartArgb = item.accentStartArgb,
        accentEndArgb = item.accentEndArgb,
      )
  }

  fun isSubscribedToChannel(channelId: String): Boolean {
    if (channelId in subscribedChannelIds) return true
    if (currentUid.isNotBlank()) {
      val remote = channels.firstOrNull { it.id == channelId }
      if (remote != null && currentUid in remote.subscriberUids) return true
    }
    return false
  }

  fun displaySubscribers(channel: NovaVideoChannel): Int {
    val remoteCount = channel.subscriberUids.size
    val remoteHasMe = currentUid.isNotBlank() && currentUid in channel.subscriberUids
    val localHas = channel.id in subscribedChannelIds
    val bonus = if (localHas && !remoteHasMe) 1 else 0
    return (channel.baseSubscribers + remoteCount + bonus).coerceAtLeast(0)
  }

  fun displayViews(item: NovaVideoItem): Int {
    val remoteCount = maxOf(item.remoteViewCount, item.viewedBy.size)
    val remoteHasMe = currentUid.isNotBlank() && currentUid in item.viewedBy
    val localHasMe = item.id in viewedVideoIds
    val bonus = if (localHasMe && !remoteHasMe) 1 else 0
    return (item.baseViews + remoteCount + bonus).coerceAtLeast(0)
  }

  fun statsForChannel(channel: NovaVideoChannel): NovaChannelCreatorStats {
    val channelVideos = videos.filter { it.resolvedChannelId() == channel.id }
    var regularCount = 0
    var shortCount = 0
    var totalViews = 0
    var totalLikes = 0
    var totalDislikes = 0
    var topVideo: NovaVideoItem? = null
    var topViews = -1
    channelVideos.forEach { video ->
      if (video.kind == NovaVideoKind.SHORT) shortCount++ else regularCount++
      val views = displayViews(video)
      totalViews += views
      totalLikes += displayLikes(video)
      totalDislikes += displayDislikes(video)
      if (views > topViews) {
        topViews = views
        topVideo = video
      }
    }
    return NovaChannelCreatorStats(
      channel = channel,
      videoCount = channelVideos.size,
      regularCount = regularCount,
      shortCount = shortCount,
      totalViews = totalViews,
      totalLikes = totalLikes,
      totalDislikes = totalDislikes,
      subscriberCount = displaySubscribers(channel),
      topVideo = topVideo,
      topVideoViews = topViews.coerceAtLeast(0),
    )
  }
}

data class CopiedVideoResult(
  val file: File,
  val durationSec: Int,
)

class NovaVideoHubStore(private val context: Context) {
  private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun loadSnapshot(
    remoteVideos: List<NovaVideoItem> = emptyList(),
    remoteChannels: List<NovaVideoChannel> = emptyList(),
    currentUid: String = "",
  ): NovaVideoHubSnapshot = buildSnapshot(
    reactions = readReactions(),
    favorites = readFavorites(),
    subscribedChannels = readSubscribedChannels(),
    viewedVideoIds = readViewedVideoIds(),
    localUserVideos = readUserVideos(),
    localUserChannels = readUserChannels(),
    remoteVideos = remoteVideos,
    remoteChannels = remoteChannels,
    currentUid = currentUid,
  )

  fun toggleLike(
    videoId: String,
    remoteVideos: List<NovaVideoItem> = emptyList(),
    remoteChannels: List<NovaVideoChannel> = emptyList(),
    currentUid: String = "",
  ): NovaVideoHubSnapshot {
    val reactions = readReactions().toMutableMap()
    val snapshotBefore = loadSnapshot(remoteVideos, remoteChannels, currentUid)
    val current = snapshotBefore.reactionFor(videoId)
    if (current == NovaVideoReaction.LIKE) {
      reactions[videoId] = NovaVideoReaction.NONE
    } else {
      reactions[videoId] = NovaVideoReaction.LIKE
    }
    writeReactions(reactions)
    return loadSnapshot(remoteVideos, remoteChannels, currentUid)
  }

  fun toggleDislike(
    videoId: String,
    remoteVideos: List<NovaVideoItem> = emptyList(),
    remoteChannels: List<NovaVideoChannel> = emptyList(),
    currentUid: String = "",
  ): NovaVideoHubSnapshot {
    val reactions = readReactions().toMutableMap()
    val snapshotBefore = loadSnapshot(remoteVideos, remoteChannels, currentUid)
    val current = snapshotBefore.reactionFor(videoId)
    if (current == NovaVideoReaction.DISLIKE) {
      reactions[videoId] = NovaVideoReaction.NONE
    } else {
      reactions[videoId] = NovaVideoReaction.DISLIKE
    }
    writeReactions(reactions)
    return loadSnapshot(remoteVideos, remoteChannels, currentUid)
  }

  fun toggleFavorite(
    videoId: String,
    remoteVideos: List<NovaVideoItem> = emptyList(),
    remoteChannels: List<NovaVideoChannel> = emptyList(),
    currentUid: String = "",
  ): NovaVideoHubSnapshot {
    val favorites = readFavorites().toMutableSet()
    if (!favorites.add(videoId)) {
      favorites.remove(videoId)
    }
    writeFavorites(favorites)
    return loadSnapshot(remoteVideos, remoteChannels, currentUid)
  }

  fun toggleChannelSubscription(
    channelId: String,
    remoteVideos: List<NovaVideoItem> = emptyList(),
    remoteChannels: List<NovaVideoChannel> = emptyList(),
    currentUid: String = "",
  ): NovaVideoHubSnapshot {
    val subs = readSubscribedChannels().toMutableSet()
    if (!subs.add(channelId)) {
      subs.remove(channelId)
    }
    writeSubscribedChannels(subs)
    return loadSnapshot(remoteVideos, remoteChannels, currentUid)
  }

  fun setChannelSubscribed(channelId: String, subscribed: Boolean) {
    val subs = readSubscribedChannels().toMutableSet()
    if (subscribed) subs.add(channelId) else subs.remove(channelId)
    writeSubscribedChannels(subs)
  }

  fun recordVideoView(
    videoId: String,
    remoteVideos: List<NovaVideoItem> = emptyList(),
    remoteChannels: List<NovaVideoChannel> = emptyList(),
    currentUid: String = "",
  ): Pair<Boolean, NovaVideoHubSnapshot> {
    if (videoId.isBlank()) {
      return false to loadSnapshot(remoteVideos, remoteChannels, currentUid)
    }
    val viewed = readViewedVideoIds().toMutableSet()
    val newlyAdded = viewed.add(videoId)
    if (newlyAdded) {
      writeViewedVideoIds(viewed)
    }
    return newlyAdded to loadSnapshot(remoteVideos, remoteChannels, currentUid)
  }

  fun saveLocalChannel(channel: NovaVideoChannel) {
    val list = readUserChannels().toMutableList()
    list.removeAll { it.id == channel.id }
    list.add(0, channel)
    writeUserChannels(list)
  }

  fun addUserVideo(
    title: String,
    description: String,
    category: String,
    kind: NovaVideoKind,
    localFilePath: String,
    durationSec: Int,
    author: String = "Моё видео",
    videoId: String = "user_${UUID.randomUUID().toString().replace("-", "")}",
    channelId: String = "",
    channelTitle: String = author,
    channelHandle: String = "",
    channelAvatarEmoji: String = "📺",
    authorUid: String = "",
    linkedChatId: String = "",
    isPublicForAll: Boolean = true,
    remoteVideos: List<NovaVideoItem> = emptyList(),
    remoteChannels: List<NovaVideoChannel> = emptyList(),
    currentUid: String = authorUid,
  ): NovaVideoHubSnapshot {
    val cleanTitle = title.trim().ifEmpty {
      if (kind == NovaVideoKind.SHORT) "Новое короткое видео" else "Новое видео"
    }
    val cleanDesc = description.trim().ifEmpty { "Опубликовано пользователем в Notechat." }
    val cleanCategory = category.trim().ifEmpty { "Мои" }
    val cleanChannelTitle = channelTitle.trim().ifEmpty { author.trim().ifEmpty { "Мой канал" } }
    val cleanHandle = normalizeChannelHandle(channelHandle, cleanChannelTitle)
    val cleanChannelId = channelId.trim().ifEmpty {
      val uidSlug = authorUid.takeIf { it.isNotBlank() }?.let { "_${it.take(12)}" }.orEmpty()
      "ch_user${uidSlug}_${Math.abs(cleanChannelTitle.hashCode())}"
    }
    val accentPair = if (kind == NovaVideoKind.SHORT) {
      0xFFEC4899L to 0xFF8B5CF6L
    } else {
      0xFF0EA5E9L to 0xFF14B8A6L
    }
    val nowMs = System.currentTimeMillis()

    val newChannel = NovaVideoChannel(
      id = cleanChannelId,
      title = cleanChannelTitle,
      handle = cleanHandle,
      avatarEmoji = channelAvatarEmoji.ifBlank { "📺" },
      description = "Авторский канал пользователя Notechat",
      ownerUid = authorUid,
      linkedChatId = linkedChatId,
      isVerified = false,
      isPublic = isPublicForAll,
      accentStartArgb = accentPair.first,
      accentEndArgb = accentPair.second,
      createdAtMs = nowMs,
    )
    saveLocalChannel(newChannel)

    val newItem = NovaVideoItem(
      id = videoId,
      title = cleanTitle,
      description = cleanDesc,
      author = cleanChannelTitle,
      category = cleanCategory,
      kind = kind,
      mediaUrlOrPath = localFilePath,
      isLocalFile = true,
      durationSec = durationSec.coerceAtLeast(0),
      baseLikes = 0,
      baseDislikes = 0,
      accentStartArgb = accentPair.first,
      accentEndArgb = accentPair.second,
      createdAtMs = nowMs,
      isUserUploaded = true,
      channelId = cleanChannelId,
      channelTitle = cleanChannelTitle,
      channelHandle = cleanHandle,
      channelAvatarEmoji = channelAvatarEmoji.ifBlank { "📺" },
      isChannelVerified = false,
      authorUid = authorUid,
      linkedChatId = linkedChatId,
      isPublicForAll = isPublicForAll,
    )

    val list = readUserVideos().toMutableList()
    list.removeAll { it.id == videoId }
    list.add(0, newItem)
    writeUserVideos(list)
    return loadSnapshot(remoteVideos, remoteChannels, currentUid)
  }

  fun deleteUserVideo(
    videoId: String,
    remoteVideos: List<NovaVideoItem> = emptyList(),
    remoteChannels: List<NovaVideoChannel> = emptyList(),
    currentUid: String = "",
  ): NovaVideoHubSnapshot {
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
      val viewed = readViewedVideoIds().toMutableSet()
      if (viewed.remove(videoId)) writeViewedVideoIds(viewed)
      val comments = readAllLocalComments().toMutableMap()
      if (comments.remove(videoId) != null) writeAllLocalComments(comments)
    }
    return loadSnapshot(remoteVideos, remoteChannels, currentUid)
  }

  fun loadLocalComments(videoId: String): List<NovaVideoComment> =
    readAllLocalComments()[videoId].orEmpty().sortedBy { it.createdAtMs }

  fun addLocalComment(
    videoId: String,
    authorUid: String,
    authorName: String,
    authorAvatarEmoji: String,
    text: String,
    parentCommentId: String = "",
    isCreatorReply: Boolean = false,
  ): List<NovaVideoComment> {
    val cleanText = text.trim().take(600)
    if (videoId.isBlank() || cleanText.isEmpty()) return loadLocalComments(videoId)
    val all = readAllLocalComments().toMutableMap()
    val list = all[videoId].orEmpty().toMutableList()
    list.add(
      NovaVideoComment(
        id = "lcmt_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(6)}",
        videoId = videoId,
        authorUid = authorUid,
        authorName = authorName.trim().ifBlank { "Пользователь Notechat" }.take(80),
        authorAvatarEmoji = authorAvatarEmoji.trim().ifBlank { "👤" }.take(16),
        text = cleanText,
        parentCommentId = parentCommentId.trim().take(64),
        isCreatorReply = isCreatorReply,
        likedBy = emptyList(),
        createdAtMs = System.currentTimeMillis(),
      ),
    )
    all[videoId] = list.takeLast(200)
    writeAllLocalComments(all)
    return all[videoId].orEmpty().sortedBy { it.createdAtMs }
  }

  fun toggleLocalCommentLike(
    videoId: String,
    commentId: String,
    userId: String,
  ): List<NovaVideoComment> {
    val actorKey = userId.ifBlank { "local_self" }
    val all = readAllLocalComments().toMutableMap()
    val updated = all[videoId].orEmpty().map { comment ->
      if (comment.id != commentId) {
        comment
      } else {
        val likes = comment.likedBy.toMutableList()
        if (actorKey in likes) likes.removeAll { it == actorKey } else likes.add(actorKey)
        comment.copy(likedBy = likes.distinct().take(500))
      }
    }
    all[videoId] = updated
    writeAllLocalComments(all)
    return updated.sortedBy { it.createdAtMs }
  }

  fun deleteLocalComment(
    videoId: String,
    commentId: String,
  ): List<NovaVideoComment> {
    val all = readAllLocalComments().toMutableMap()
    val updated = all[videoId].orEmpty().filterNot { it.id == commentId || it.parentCommentId == commentId }
    all[videoId] = updated
    writeAllLocalComments(all)
    return updated.sortedBy { it.createdAtMs }
  }

  private fun readAllLocalComments(): Map<String, List<NovaVideoComment>> {
    val raw = prefs.getString(KEY_LOCAL_COMMENTS, null) ?: return emptyMap()
    return runCatching {
      val root = JSONObject(raw)
      val map = LinkedHashMap<String, List<NovaVideoComment>>()
      val keys = root.keys()
      while (keys.hasNext()) {
        val vid = keys.next()
        val arr = root.optJSONArray(vid) ?: continue
        val items = mutableListOf<NovaVideoComment>()
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val cid = obj.optString("id")
          val text = obj.optString("text")
          if (cid.isBlank() || text.isBlank()) continue
          val likedArr = obj.optJSONArray("likedBy")
          val likedBy = buildList {
            if (likedArr != null) {
              for (j in 0 until likedArr.length()) {
                val u = likedArr.optString(j)
                if (u.isNotBlank()) add(u)
              }
            }
          }
          items.add(
            NovaVideoComment(
              id = cid,
              videoId = obj.optString("videoId", vid),
              authorUid = obj.optString("authorUid", ""),
              authorName = obj.optString("authorName", "Пользователь"),
              authorAvatarEmoji = obj.optString("authorAvatarEmoji", "👤"),
              text = text,
              parentCommentId = obj.optString("parentCommentId", ""),
              isCreatorReply = obj.optBoolean("isCreatorReply", false),
              likedBy = likedBy,
              createdAtMs = obj.optLong("createdAtMs", 0L),
            ),
          )
        }
        map[vid] = items
      }
      map
    }.getOrDefault(emptyMap())
  }

  private fun writeAllLocalComments(map: Map<String, List<NovaVideoComment>>) {
    val root = JSONObject()
    map.forEach { (vid, comments) ->
      val arr = JSONArray()
      comments.forEach { c ->
        val likesArr = JSONArray()
        c.likedBy.forEach { likesArr.put(it) }
        arr.put(
          JSONObject()
            .put("id", c.id)
            .put("videoId", c.videoId)
            .put("authorUid", c.authorUid)
            .put("authorName", c.authorName)
            .put("authorAvatarEmoji", c.authorAvatarEmoji)
            .put("text", c.text)
            .put("parentCommentId", c.parentCommentId)
            .put("isCreatorReply", c.isCreatorReply)
            .put("likedBy", likesArr)
            .put("createdAtMs", c.createdAtMs),
        )
      }
      root.put(vid, arr)
    }
    prefs.edit().putString(KEY_LOCAL_COMMENTS, root.toString()).apply()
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
        if (value != null) {
          map[key] = value
        }
      }
      map
    }.getOrDefault(emptyMap())
  }

  private fun writeReactions(reactions: Map<String, NovaVideoReaction>) {
    val obj = JSONObject()
    reactions.forEach { (id, reaction) ->
      obj.put(id, reaction.name)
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

  private fun readSubscribedChannels(): Set<String> {
    val raw = prefs.getString(KEY_SUBSCRIBED_CHANNELS, null) ?: return emptySet()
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

  private fun writeSubscribedChannels(channels: Set<String>) {
    val arr = JSONArray()
    channels.forEach { arr.put(it) }
    prefs.edit().putString(KEY_SUBSCRIBED_CHANNELS, arr.toString()).apply()
  }

  private fun readViewedVideoIds(): Set<String> {
    val raw = prefs.getString(KEY_VIEWED_VIDEO_IDS, null) ?: return emptySet()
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

  private fun writeViewedVideoIds(viewedIds: Set<String>) {
    val arr = JSONArray()
    viewedIds.forEach { arr.put(it) }
    prefs.edit().putString(KEY_VIEWED_VIDEO_IDS, arr.toString()).apply()
  }

  private fun readUserChannels(): List<NovaVideoChannel> {
    val raw = prefs.getString(KEY_USER_CHANNELS, null) ?: return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      val result = mutableListOf<NovaVideoChannel>()
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val id = obj.optString("id")
        val title = obj.optString("title")
        if (id.isBlank() || title.isBlank()) continue
        result.add(
          NovaVideoChannel(
            id = id,
            title = title,
            handle = obj.optString("handle", normalizeChannelHandle(title)),
            avatarEmoji = obj.optString("avatarEmoji", "📺"),
            description = obj.optString("description", ""),
            ownerUid = obj.optString("ownerUid", ""),
            linkedChatId = obj.optString("linkedChatId", ""),
            baseSubscribers = obj.optInt("baseSubscribers", 0),
            isVerified = obj.optBoolean("isVerified", false),
            isPublic = obj.optBoolean("isPublic", true),
            accentStartArgb = obj.optLong("accentStartArgb", 0xFF0EA5E9L),
            accentEndArgb = obj.optLong("accentEndArgb", 0xFF6366F1L),
            createdAtMs = obj.optLong("createdAtMs", 0L),
          ),
        )
      }
      result
    }.getOrDefault(emptyList())
  }

  private fun writeUserChannels(channels: List<NovaVideoChannel>) {
    val arr = JSONArray()
    channels.forEach { ch ->
      arr.put(
        JSONObject()
          .put("id", ch.id)
          .put("title", ch.title)
          .put("handle", ch.handle)
          .put("avatarEmoji", ch.avatarEmoji)
          .put("description", ch.description)
          .put("ownerUid", ch.ownerUid)
          .put("linkedChatId", ch.linkedChatId)
          .put("baseSubscribers", ch.baseSubscribers)
          .put("isVerified", ch.isVerified)
          .put("isPublic", ch.isPublic)
          .put("accentStartArgb", ch.accentStartArgb)
          .put("accentEndArgb", ch.accentEndArgb)
          .put("createdAtMs", ch.createdAtMs),
      )
    }
    prefs.edit().putString(KEY_USER_CHANNELS, arr.toString()).apply()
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
        val author = obj.optString("author", "Моё видео")
        val channelTitle = obj.optString("channelTitle", author)
        result.add(
          NovaVideoItem(
            id = id,
            title = obj.optString("title", "Видео"),
            description = obj.optString("description", ""),
            author = author,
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
            channelId = obj.optString("channelId", ""),
            channelTitle = channelTitle,
            channelHandle = obj.optString("channelHandle", normalizeChannelHandle(channelTitle)),
            channelAvatarEmoji = obj.optString("channelAvatarEmoji", "📺"),
            isChannelVerified = obj.optBoolean("isChannelVerified", false),
            authorUid = obj.optString("authorUid", ""),
            linkedChatId = obj.optString("linkedChatId", ""),
            isPublicForAll = obj.optBoolean("isPublicForAll", true),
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
          .put("createdAtMs", item.createdAtMs)
          .put("channelId", item.channelId)
          .put("channelTitle", item.channelTitle)
          .put("channelHandle", item.channelHandle)
          .put("channelAvatarEmoji", item.channelAvatarEmoji)
          .put("isChannelVerified", item.isChannelVerified)
          .put("authorUid", item.authorUid)
          .put("linkedChatId", item.linkedChatId)
          .put("isPublicForAll", item.isPublicForAll),
      )
    }
    prefs.edit().putString(KEY_USER_VIDEOS, arr.toString()).apply()
  }

  companion object {
    private const val PREFS_NAME = "nova_video_hub_prefs"
    private const val KEY_REACTIONS = "reactions_json"
    private const val KEY_FAVORITES = "favorites_json"
    private const val KEY_USER_VIDEOS = "user_videos_json"
    private const val KEY_SUBSCRIBED_CHANNELS = "subscribed_channels_json"
    private const val KEY_VIEWED_VIDEO_IDS = "viewed_video_ids_json"
    private const val KEY_USER_CHANNELS = "user_channels_json"
    private const val KEY_LOCAL_COMMENTS = "local_video_comments_json"
    private const val USER_VIDEOS_DIR = "user_videos"
    private val BUILTIN_CHANNEL_IDS = BUILTIN_VIDEO_CHANNELS.map { it.id }.toSet()

    fun buildSnapshot(
      reactions: Map<String, NovaVideoReaction> = emptyMap(),
      favorites: Set<String> = emptySet(),
      subscribedChannels: Set<String> = emptySet(),
      viewedVideoIds: Set<String> = emptySet(),
      localUserVideos: List<NovaVideoItem> = emptyList(),
      localUserChannels: List<NovaVideoChannel> = emptyList(),
      remoteVideos: List<NovaVideoItem> = emptyList(),
      remoteChannels: List<NovaVideoChannel> = emptyList(),
      currentUid: String = "",
    ): NovaVideoHubSnapshot {
      val mergedVideosById = LinkedHashMap<String, NovaVideoItem>()
      localUserVideos.forEach { localItem ->
        mergedVideosById[localItem.id] = localItem
      }
      remoteVideos.forEach { remoteItem ->
        val existingLocal = mergedVideosById[remoteItem.id]
        if (existingLocal != null) {
          val localFileValid = existingLocal.isLocalFile && File(existingLocal.mediaUrlOrPath).exists()
          mergedVideosById[remoteItem.id] = remoteItem.copy(
            mediaUrlOrPath = if (localFileValid) existingLocal.mediaUrlOrPath else remoteItem.mediaUrlOrPath,
            isLocalFile = localFileValid,
            isUserUploaded = remoteItem.authorUid == currentUid || existingLocal.isUserUploaded,
          )
        } else {
          mergedVideosById[remoteItem.id] = remoteItem.copy(
            isUserUploaded = currentUid.isNotBlank() && remoteItem.authorUid == currentUid,
          )
        }
      }

      val communityVideos = mergedVideosById.values.sortedByDescending { it.createdAtMs }
      val combinedVideos = communityVideos + BUILTIN_NOVA_VIDEOS

      val mergedChannelsById = LinkedHashMap<String, NovaVideoChannel>()
      remoteChannels.forEach { ch -> mergedChannelsById[ch.id] = ch }
      localUserChannels.forEach { localCh ->
        if (!mergedChannelsById.containsKey(localCh.id)) {
          mergedChannelsById[localCh.id] = localCh
        }
      }
      BUILTIN_VIDEO_CHANNELS.forEach { builtinCh ->
        if (!mergedChannelsById.containsKey(builtinCh.id)) {
          mergedChannelsById[builtinCh.id] = builtinCh
        }
      }
      communityVideos.forEach { video ->
        val cid = video.resolvedChannelId()
        if (!mergedChannelsById.containsKey(cid)) {
          mergedChannelsById[cid] = NovaVideoChannel(
            id = cid,
            title = video.resolvedChannelTitle(),
            handle = video.resolvedChannelHandle(),
            avatarEmoji = video.channelAvatarEmoji.ifBlank { "📺" },
            description = "Канал автора Notechat",
            ownerUid = video.authorUid,
            linkedChatId = video.linkedChatId,
            isVerified = video.isChannelVerified,
            accentStartArgb = video.accentStartArgb,
            accentEndArgb = video.accentEndArgb,
            createdAtMs = video.createdAtMs,
          )
        }
      }

      val orderedChannels = mergedChannelsById.values.sortedWith(
        compareByDescending<NovaVideoChannel> { it.id !in BUILTIN_CHANNEL_IDS }
          .thenByDescending { it.createdAtMs }
          .thenBy { it.title },
      )

      return NovaVideoHubSnapshot(
        videos = combinedVideos,
        reactions = reactions,
        favoriteIds = favorites,
        channels = orderedChannels,
        subscribedChannelIds = subscribedChannels,
        viewedVideoIds = viewedVideoIds,
        currentUid = currentUid,
      )
    }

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
