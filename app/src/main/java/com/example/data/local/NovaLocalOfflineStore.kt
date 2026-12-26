package com.example.data.local

import android.content.Context
import com.example.data.model.ChatGameSession
import com.example.data.model.ChatGameStatus
import com.example.data.model.ChatGameType
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.DirectoryProfile
import com.example.data.model.MessageDeliveryStatus
import com.example.data.model.MessageType
import com.example.data.model.NovaPollLogic
import com.example.data.model.PrivacyAudience
import com.example.data.model.SenderType
import com.example.data.model.UserStatus
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Device-local fallback store for users who registered via «Регистрация аккаунта»
 * and have not yet linked their Google account. Stores their local profile and
 * «Избранное» (Saved Notes) messages locally until Google Sign-In is linked.
 */
object NovaLocalOfflineStore {
  private val messagesTrigger = MutableStateFlow(0L)
  private val profileTrigger = MutableStateFlow(0L)
  private val gamesTrigger = MutableStateFlow(0L)

  private fun bumpProfileTrigger() {
    profileTrigger.value = profileTrigger.value + 1L
  }

  private fun bumpMessagesTrigger() {
    messagesTrigger.value = messagesTrigger.value + 1L
  }

  private fun bumpGamesTrigger() {
    gamesTrigger.value = gamesTrigger.value + 1L
  }

  private fun profileFile(context: Context, uid: String): File {
    val dir = File(context.filesDir, "nova_local_store").apply { mkdirs() }
    val safeUid = uid.replace(Regex("[^a-zA-Z0-9_-]"), "_")
    return File(dir, "profile_$safeUid.json")
  }

  private fun notesFile(context: Context, uid: String): File {
    val dir = File(context.filesDir, "nova_local_store").apply { mkdirs() }
    val safeUid = uid.replace(Regex("[^a-zA-Z0-9_-]"), "_")
    return File(dir, "notes_$safeUid.json")
  }

  fun readExistingProfileIfAny(context: Context, uid: String): DirectoryProfile? {
    val file = profileFile(context, uid)
    return if (file.exists()) readProfile(file) else null
  }

  fun clearAccountData(context: Context, uid: String) {
    if (uid.isBlank()) return
    runCatching { profileFile(context, uid).delete() }
    runCatching { notesFile(context, uid).delete() }
    bumpProfileTrigger()
    bumpMessagesTrigger()
  }

  fun getOrCreateProfile(
    context: Context,
    uid: String,
    login: String,
    novaId: String,
    ecPublicKey: String = "",
  ): DirectoryProfile {
    val file = profileFile(context, uid)
    if (file.exists()) {
      readProfile(file)?.let { existing ->
        val betterNovaId = novaId.takeIf { it.isNotBlank() && it != "ID-LOCAL" }
        val betterName = login.takeIf { it.isNotBlank() && it != "Пользователь Nova" && it != "Пользователь Notechat" }
        val needsNovaRepair = existing.novaId == "ID-LOCAL" && betterNovaId != null
        val needsNameRepair = (existing.displayName == "Пользователь Nova" || existing.displayName == "Пользователь Notechat") && betterName != null
        val needsKeyRepair = existing.publicKey.isBlank() && ecPublicKey.isNotBlank()
        if (!needsNovaRepair && !needsNameRepair && !needsKeyRepair) {
          return existing
        }
        val repaired = existing.copy(
          novaId = betterNovaId ?: existing.novaId,
          displayName = betterName?.take(80) ?: existing.displayName,
          publicKey = existing.publicKey.ifBlank { ecPublicKey },
        )
        writeProfile(file, repaired)
        bumpProfileTrigger()
        return repaired
      }
    }
    val initial = DirectoryProfile(
      id = uid,
      userId = uid,
      novaId = novaId.ifBlank { "ID-LOCAL" },
      displayName = login.ifBlank { "Пользователь Notechat" }.take(80),
      bio = "Локальный профиль Notechat. Привяжите Google почту для облачных чатов.",
      avatarPreset = "nova_cyan",
      avatarUrl = "",
      status = UserStatus.ONLINE.name,
      online = true,
      publicKey = ecPublicKey,
    )
    writeProfile(file, initial)
    bumpProfileTrigger()
    return initial
  }

  fun observeProfile(context: Context, uid: String, login: String, novaId: String): Flow<DirectoryProfile> =
    profileTrigger.map {
      getOrCreateProfile(context, uid, login, novaId)
    }

  fun updateProfile(
    context: Context,
    uid: String,
    displayName: String? = null,
    bio: String? = null,
    username: String? = null,
    bannerPreset: String? = null,
    discoverable: Boolean? = null,
    status: UserStatus? = null,
    avatarPreset: String? = null,
    avatarUrl: String? = null,
    avatarAnimation: String? = null,
    roleBadge: String? = null,
    profileLink: String? = null,
    city: String? = null,
    birthday: String? = null,
    customStatus: String? = null,
    publicKey: String? = null,
    lastSeenVisibility: PrivacyAudience? = null,
    groupInvitePolicy: PrivacyAudience? = null,
    listeningTrackTitle: String? = null,
    listeningTrackArtist: String? = null,
    listeningUpdatedAtMs: Long? = null,
  ): DirectoryProfile {
    val current = getOrCreateProfile(context, uid, "Пользователь Notechat", "ID-LOCAL")
    val nextStatus = status ?: current.parsedStatus
    val updated = current.copy(
      displayName = displayName?.take(80) ?: current.displayName,
      bio = bio?.take(240) ?: current.bio,
      username = username?.trim()?.removePrefix("@")?.take(32) ?: current.username,
      bannerPreset = bannerPreset?.take(64) ?: current.bannerPreset,
      discoverable = discoverable ?: current.discoverable,
      status = nextStatus.name,
      online = nextStatus != UserStatus.INVISIBLE,
      avatarPreset = avatarPreset ?: current.avatarPreset,
      avatarUrl = avatarUrl ?: current.avatarUrl,
      avatarAnimation = avatarAnimation?.take(40) ?: current.avatarAnimation,
      roleBadge = roleBadge?.trim()?.take(40) ?: current.roleBadge,
      profileLink = profileLink?.trim()?.take(120) ?: current.profileLink,
      city = city?.trim()?.take(64) ?: current.city,
      birthday = birthday?.trim()?.take(32) ?: current.birthday,
      customStatus = customStatus?.take(64) ?: current.customStatus,
      publicKey = publicKey ?: current.publicKey,
      lastSeenVisibility = lastSeenVisibility?.name ?: current.lastSeenVisibility,
      groupInvitePolicy = groupInvitePolicy?.name ?: current.groupInvitePolicy,
      listeningTrackTitle = listeningTrackTitle?.trim()?.take(80) ?: current.listeningTrackTitle,
      listeningTrackArtist = listeningTrackArtist?.trim()?.take(80) ?: current.listeningTrackArtist,
      listeningUpdatedAtMs = listeningUpdatedAtMs?.coerceAtLeast(0L) ?: current.listeningUpdatedAtMs,
    )
    writeProfile(profileFile(context, uid), updated)
    bumpProfileTrigger()
    return updated
  }

  fun buildSavedNotesRoom(uid: String, messages: List<ChatMessage>): ChatRoom {
    val last = messages.lastOrNull()
    return ChatRoom(
      id = "local_saved_$uid",
      chatType = ChatType.DIRECT.name,
      title = "Избранное",
      description = "Личные заметки (локально до привязки Google)",
      ownerId = uid,
      memberUids = listOf(uid),
      publicRoom = false,
      avatarPreset = "nova_indigo",
      lastMessagePreview = last?.let { previewFor(it) } ?: "Личный чат для заметок и файлов",
      lastMessageSenderName = if (last != null) last.senderName.ifBlank { "Вы" } else "",
    )
  }

  fun observeSavedNotesRoom(context: Context, uid: String): Flow<ChatRoom> =
    messagesTrigger.map {
      val list = loadMessages(context, uid)
      buildSavedNotesRoom(uid, list)
    }

  fun observeMessages(context: Context, uid: String): Flow<List<ChatMessage>> =
    messagesTrigger.map {
      loadMessages(context, uid)
    }

  fun addMessage(context: Context, uid: String, message: ChatMessage): ChatMessage {
    val current = loadMessages(context, uid).toMutableList()
    val assignedId = message.id.ifBlank { "loc_${UUID.randomUUID().toString().take(10)}" }
    val nowTs = Timestamp.now()
    val nowMs = System.currentTimeMillis()
    val destructMs = when {
      message.destructAtMillis > 0L -> message.destructAtMillis
      message.selfDestructSec > 0 -> nowMs + (message.selfDestructSec * 1000L)
      else -> 0L
    }
    val saved = message.copy(
      id = assignedId,
      createdAt = message.createdAt ?: nowTs,
      updatedAt = nowTs,
      deliveredAt = message.deliveredAt ?: nowTs,
      readAt = message.readAt ?: nowTs,
      deliveryStatus = MessageDeliveryStatus.READ.name,
      readBy = listOf(uid),
      destructAtMillis = destructMs,
    )
    current.add(saved)
    saveMessages(context, uid, current)
    bumpMessagesTrigger()
    return saved
  }

  fun deleteMessage(context: Context, uid: String, messageId: String) {
    val updated = loadMessages(context, uid).filter { it.id != messageId }
    saveMessages(context, uid, updated)
    bumpMessagesTrigger()
  }

  fun deleteExpiredMessages(context: Context, uid: String, nowMs: Long = System.currentTimeMillis()): List<String> {
    val raw = loadMessagesRaw(context, uid)
    val expiredIds = raw.filter { it.isExpiredAt(nowMs) }.map { it.id }
    if (expiredIds.isNotEmpty()) {
      val kept = raw.filterNot { it.isExpiredAt(nowMs) }
      saveMessages(context, uid, kept)
      bumpMessagesTrigger()
    }
    return expiredIds
  }

  fun replaceAllMessages(context: Context, uid: String, messages: List<ChatMessage>) {
    if (uid.isBlank()) return
    saveMessages(context, uid, messages)
    bumpMessagesTrigger()
  }

  fun editMessage(
    context: Context,
    uid: String,
    messageId: String,
    newCiphertext: String,
    newIv: String,
    encrypted: Boolean,
  ) {
    val nowTs = Timestamp.now()
    val updated = loadMessages(context, uid).map { msg ->
      if (msg.id != messageId) msg
      else msg.copy(
        ciphertext = newCiphertext.take(16000),
        iv = newIv.take(128),
        encrypted = encrypted,
        edited = true,
        updatedAt = nowTs,
      )
    }
    saveMessages(context, uid, updated)
    bumpMessagesTrigger()
  }

  fun toggleReaction(context: Context, uid: String, messageId: String, emoji: String) {
    val current = loadMessages(context, uid).map { msg ->
      if (msg.id != messageId) msg
      else {
        val next = msg.reactions.toMutableMap()
        val users = next[emoji].orEmpty().toMutableList()
        if (uid in users) users.remove(uid) else users.add(uid)
        if (users.isEmpty()) next.remove(emoji) else next[emoji] = users
        msg.copy(
          reactions = next,
          reactionEmojis = next.keys.toList(),
        )
      }
    }
    saveMessages(context, uid, current)
    bumpMessagesTrigger()
  }

  fun votePoll(context: Context, uid: String, messageId: String, optionIndex: Int) {
    val current = loadMessages(context, uid).map { msg ->
      if (msg.id != messageId) msg
      else {
        val nextVotes = NovaPollLogic.computeUpdatedPollVotes(
          currentVotes = msg.pollVotes,
          optionIndex = optionIndex,
          uid = uid,
          allowMultiple = msg.pollMultipleChoice,
          optionCount = msg.pollOptions.size,
        )
        msg.copy(
          pollVotes = nextVotes,
          updatedAt = Timestamp.now(),
        )
      }
    }
    saveMessages(context, uid, current)
    bumpMessagesTrigger()
  }

  fun retractPollVote(context: Context, uid: String, messageId: String) {
    val current = loadMessages(context, uid).map { msg ->
      if (msg.id != messageId) msg
      else {
        val nextVotes = NovaPollLogic.retractAllVotes(
          currentVotes = msg.pollVotes,
          uid = uid,
        )
        msg.copy(
          pollVotes = nextVotes,
          updatedAt = Timestamp.now(),
        )
      }
    }
    saveMessages(context, uid, current)
    bumpMessagesTrigger()
  }

  fun setPollClosed(
    context: Context,
    uid: String,
    messageId: String,
    newCiphertext: String,
    newIv: String,
    encrypted: Boolean,
  ) {
    editMessage(
      context = context,
      uid = uid,
      messageId = messageId,
      newCiphertext = newCiphertext,
      newIv = newIv,
      encrypted = encrypted,
    )
  }

  private fun previewFor(msg: ChatMessage): String {
    if (msg.selfDestructSec > 0) {
      return "⏱ Самоуничтожение (${com.example.data.model.NovaSelfDestructFormatter.formatDuration(msg.selfDestructSec)})"
    }
    return when (MessageType.fromRaw(msg.messageType)) {
      MessageType.STICKER ->
        if (com.example.data.model.NovaStickerPackShareCodec.isSharedPackToken(msg.stickerId)) {
          "🎁 Стикерпак"
        } else {
          "Стикер"
        }
      MessageType.VOICE -> "🎤 Голосовое сообщение"
      MessageType.POLL -> "📊 ${msg.pollQuestion}"
      MessageType.GAME -> "🎮 ${msg.ciphertext.ifBlank { "Мини-игра" }.take(48)}"
      MessageType.IMAGE -> if (msg.isGifMessage) "GIF" else "📷 Фото"
      MessageType.VIDEO -> "🎬 Видео"
      MessageType.VIDEO_NOTE -> "⭕ Видеокружок"
      else -> if (msg.encrypted) "Зашифрованное сообщение" else msg.ciphertext.take(64)
    }
  }

  private fun readProfile(file: File): DirectoryProfile? = runCatching {
    val obj = JSONObject(file.readText())
    val uid = obj.optString("userId")
    DirectoryProfile(
      id = uid,
      userId = uid,
      novaId = obj.optString("novaId"),
      displayName = obj.optString("displayName"),
      username = obj.optString("username"),
      bio = obj.optString("bio"),
      avatarPreset = obj.optString("avatarPreset", "nova_cyan"),
      avatarAnimation = obj.optString("avatarAnimation", ""),
      bannerPreset = obj.optString("bannerPreset", "nova_cyan"),
      roleBadge = obj.optString("roleBadge"),
      profileLink = obj.optString("profileLink"),
      avatarUrl = obj.optString("avatarUrl"),
      status = obj.optString("status", UserStatus.ONLINE.name),
      customStatus = obj.optString("customStatus"),
      discoverable = obj.optBoolean("discoverable", true),
      online = obj.optBoolean("online", true),
      publicKey = obj.optString("publicKey"),
      lastSeenVisibility = PrivacyAudience.fromRaw(obj.optString("lastSeenVisibility")).name,
      groupInvitePolicy = PrivacyAudience.fromRaw(obj.optString("groupInvitePolicy")).name,
    )
  }.getOrNull()

  private fun writeProfile(file: File, p: DirectoryProfile) {
    runCatching {
      val obj = JSONObject().apply {
        put("userId", p.userId)
        put("novaId", p.novaId)
        put("displayName", p.displayName)
        put("username", p.username)
        put("bio", p.bio)
        put("avatarPreset", p.avatarPreset)
        put("avatarAnimation", p.avatarAnimation)
        put("bannerPreset", p.bannerPreset)
        put("roleBadge", p.roleBadge)
        put("profileLink", p.profileLink)
        put("avatarUrl", p.avatarUrl)
        put("status", p.status)
        put("customStatus", p.customStatus)
        put("discoverable", p.discoverable)
        put("online", p.online)
        put("publicKey", p.publicKey)
        put("lastSeenVisibility", p.lastSeenVisibility)
        put("groupInvitePolicy", p.groupInvitePolicy)
      }
      file.writeText(obj.toString())
    }
  }

  fun loadMessages(context: Context, uid: String): List<ChatMessage> {
    val nowMs = System.currentTimeMillis()
    val raw = loadMessagesRaw(context, uid)
    val active = raw.filterNot { it.isExpiredAt(nowMs) }
    if (active.size != raw.size) {
      saveMessages(context, uid, active)
    }
    return active
  }

  private fun loadMessagesRaw(context: Context, uid: String): List<ChatMessage> {
    val file = notesFile(context, uid)
    if (!file.exists()) return emptyList()
    return runCatching {
      val arr = JSONArray(file.readText())
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val reactionsObj = obj.optJSONObject("reactions")
          val reactionsMap = buildMap<String, List<String>> {
            if (reactionsObj != null) {
              reactionsObj.keys().forEach { k ->
                val listArr = reactionsObj.optJSONArray(k)
                if (listArr != null) {
                  put(k, List(listArr.length()) { listArr.optString(it) }.filter { it.isNotBlank() })
                }
              }
            }
          }
          val pollOptsArr = obj.optJSONArray("pollOptions")
          val pollOptions = if (pollOptsArr != null) {
            List(pollOptsArr.length()) { pollOptsArr.optString(it) }
          } else emptyList()

          val pollVotesObj = obj.optJSONObject("pollVotes")
          val pollVotesMap = buildMap<String, List<String>> {
            if (pollVotesObj != null) {
              pollVotesObj.keys().forEach { k ->
                val listArr = pollVotesObj.optJSONArray(k)
                if (listArr != null) {
                  put(k, List(listArr.length()) { listArr.optString(it) }.filter { it.isNotBlank() })
                }
              }
            }
          }

          val waveformArr = obj.optJSONArray("mediaWaveform")
          val waveform = if (waveformArr != null) {
            List(waveformArr.length()) { waveformArr.optInt(it) }
          } else emptyList()

          val ms = obj.optLong("createdAtMs", System.currentTimeMillis())
          val deliveredMs = obj.optLong("deliveredAtMs", ms)
          val readMs = obj.optLong("readAtMs", ms)
          add(
            ChatMessage(
              id = obj.optString("id"),
              chatId = obj.optString("chatId"),
              authorUid = obj.optString("authorUid"),
              senderId = obj.optString("senderId"),
              senderName = obj.optString("senderName"),
              senderNovaId = obj.optString("senderNovaId"),
              senderType = obj.optString("senderType", SenderType.USER.name),
              messageType = obj.optString("messageType", MessageType.TEXT.name),
              ciphertext = obj.optString("ciphertext"),
              iv = obj.optString("iv"),
              encrypted = obj.optBoolean("encrypted", false),
              stickerId = obj.optString("stickerId"),
              gameId = obj.optString("gameId"),
              mediaUrl = obj.optString("mediaUrl"),
              mediaIv = obj.optString("mediaIv"),
              mediaMimeType = obj.optString("mediaMimeType"),
              mediaFileName = obj.optString("mediaFileName"),
              mediaDurationMs = obj.optLong("mediaDurationMs", 0L),
              mediaSizeBytes = obj.optLong("mediaSizeBytes", 0L),
              mediaWaveform = waveform,
              mediaInlineBase64 = obj.optString("mediaInlineBase64"),
              pollQuestion = obj.optString("pollQuestion"),
              pollOptions = pollOptions,
              pollVotes = pollVotesMap,
              pollMultipleChoice = obj.optBoolean("pollMultipleChoice", false),
              reactions = reactionsMap,
              reactionEmojis = run {
                val arrEmojis = obj.optJSONArray("reactionEmojis")
                if (arrEmojis != null) {
                  List(arrEmojis.length()) { arrEmojis.optString(it) }.filter { it.isNotBlank() }
                } else {
                  reactionsMap.keys.toList()
                }
              },
              replyToMessageId = obj.optString("replyToMessageId"),
              replyToSenderName = obj.optString("replyToSenderName"),
              replyToPreview = obj.optString("replyToPreview"),
              forwardedFromName = obj.optString("forwardedFromName"),
              edited = obj.optBoolean("edited", false),
              selfDestructSec = obj.optInt("selfDestructSec", 0),
              destructAtMillis = obj.optLong("destructAtMillis", 0L),
              deliveryStatus = obj.optString("deliveryStatus", MessageDeliveryStatus.READ.name),
              readBy = listOf(uid),
              deliveredAt = Timestamp(deliveredMs / 1000L, ((deliveredMs % 1000L) * 1_000_000L).toInt()),
              readAt = Timestamp(readMs / 1000L, ((readMs % 1000L) * 1_000_000L).toInt()),
              createdAt = Timestamp(ms / 1000L, ((ms % 1000L) * 1_000_000L).toInt()),
            ),
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun saveMessages(context: Context, uid: String, list: List<ChatMessage>) {
    runCatching {
      val arr = JSONArray()
      list.forEach { m ->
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
            put("mediaMimeType", m.mediaMimeType)
            put("mediaFileName", m.mediaFileName)
            put("mediaDurationMs", m.mediaDurationMs)
            put("mediaSizeBytes", m.mediaSizeBytes)
            put("mediaWaveform", JSONArray(m.mediaWaveform))
            put("mediaInlineBase64", m.mediaInlineBase64)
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
            val createdMs = m.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            put("createdAtMs", createdMs)
            put("deliveredAtMs", m.deliveredAt?.toDate()?.time ?: createdMs)
            put("readAtMs", m.readAt?.toDate()?.time ?: createdMs)
          },
        )
      }
      notesFile(context, uid).writeText(arr.toString())
    }
  }

  private fun gamesFile(context: Context, chatId: String): File {
    val dir = File(context.filesDir, "nova_local_store").apply { mkdirs() }
    val safeChat = chatId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
    return File(dir, "games_$safeChat.json")
  }

  fun observeLocalGames(context: Context, chatId: String): Flow<List<ChatGameSession>> =
    gamesTrigger.map { loadLocalGames(context, chatId) }

  fun getLocalGame(context: Context, chatId: String, gameId: String): ChatGameSession? =
    loadLocalGames(context, chatId).firstOrNull { it.id == gameId }

  fun upsertLocalGame(context: Context, chatId: String, session: ChatGameSession) {
    if (chatId.isBlank() || session.id.isBlank()) return
    val current = loadLocalGames(context, chatId).filterNot { it.id == session.id }.toMutableList()
    current.add(0, session.copy(chatId = chatId, updatedAt = Timestamp.now()))
    saveLocalGames(context, chatId, current.take(100))
    bumpGamesTrigger()
  }

  private fun loadLocalGames(context: Context, chatId: String): List<ChatGameSession> {
    val file = gamesFile(context, chatId)
    if (!file.exists()) return emptyList()
    return runCatching {
      val arr = JSONArray(file.readText())
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.optJSONObject(i) ?: continue
          val id = o.optString("id")
          if (id.isBlank()) continue
          val movesObj = o.optJSONObject("playerMoves")
          val moves = buildMap<String, String> {
            movesObj?.keys()?.forEach { k -> put(k, movesObj.optString(k)) }
          }
          val scoresObj = o.optJSONObject("playerScores")
          val scores = buildMap<String, Long> {
            scoresObj?.keys()?.forEach { k -> put(k, scoresObj.optLong(k, 0L)) }
          }
          val membersArr = o.optJSONArray("memberUids")
          val memberUids = if (membersArr != null) {
            List(membersArr.length()) { idx -> membersArr.optString(idx) }.filter { it.isNotBlank() }
          } else emptyList()
          val createdMs = o.optLong("createdAtMs", System.currentTimeMillis())
          val updatedMs = o.optLong("updatedAtMs", createdMs)
          add(
            ChatGameSession(
              id = id,
              chatId = o.optString("chatId", chatId),
              gameType = o.optString("gameType", ChatGameType.TICTACTOE.name),
              status = o.optString("status", ChatGameStatus.WAITING.name),
              creatorUid = o.optString("creatorUid"),
              creatorName = o.optString("creatorName"),
              opponentUid = o.optString("opponentUid"),
              opponentName = o.optString("opponentName"),
              memberUids = memberUids,
              publicRoom = o.optBoolean("publicRoom", false),
              turnUid = o.optString("turnUid"),
              boardState = o.optString("boardState"),
              playerMoves = moves,
              playerScores = scores,
              targetScoreTitle = o.optString("targetScoreTitle"),
              roundNumber = o.optInt("roundNumber", 1),
              winnerUid = o.optString("winnerUid"),
              resultNote = o.optString("resultNote"),
              createdAt = Timestamp(createdMs / 1000L, ((createdMs % 1000L) * 1_000_000L).toInt()),
              updatedAt = Timestamp(updatedMs / 1000L, ((updatedMs % 1000L) * 1_000_000L).toInt()),
            ),
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun saveLocalGames(context: Context, chatId: String, games: List<ChatGameSession>) {
    runCatching {
      val arr = JSONArray()
      games.forEach { g ->
        arr.put(
          JSONObject().apply {
            put("id", g.id)
            put("chatId", g.chatId)
            put("gameType", g.gameType)
            put("status", g.status)
            put("creatorUid", g.creatorUid)
            put("creatorName", g.creatorName)
            put("opponentUid", g.opponentUid)
            put("opponentName", g.opponentName)
            put("memberUids", JSONArray(g.memberUids))
            put("publicRoom", g.publicRoom)
            put("turnUid", g.turnUid)
            put("boardState", g.boardState)
            put("playerMoves", JSONObject().apply { g.playerMoves.forEach { (k, v) -> put(k, v) } })
            put("playerScores", JSONObject().apply { g.playerScores.forEach { (k, v) -> put(k, v) } })
            put("targetScoreTitle", g.targetScoreTitle)
            put("roundNumber", g.roundNumber)
            put("winnerUid", g.winnerUid)
            put("resultNote", g.resultNote)
            put("createdAtMs", g.createdAt?.toDate()?.time ?: System.currentTimeMillis())
            put("updatedAtMs", g.updatedAt?.toDate()?.time ?: System.currentTimeMillis())
          },
        )
      }
      gamesFile(context, chatId).writeText(arr.toString())
    }
  }
}
