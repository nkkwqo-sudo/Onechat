package com.example.data.repository

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import android.util.Log
import android.webkit.MimeTypeMap
import java.io.File
import java.nio.ByteBuffer
import com.example.R
import com.example.data.local.NovaLocalChatHistoryCache
import com.example.data.local.NovaLocalOfflineStore
import com.example.data.local.NovaPreferences
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.ChannelComment
import com.example.data.model.ChatGameSession
import com.example.data.model.ChatGameStatus
import com.example.data.model.ChatGameType
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.CloudBackupSummary
import com.example.data.model.CustomStickerItem
import com.example.data.model.CustomStickerPack
import com.example.data.model.DirectoryProfile
import com.example.data.model.MAX_MEDIA_SIZE_BYTES
import com.example.data.model.MAX_STORAGE_ENCRYPTED_DOWNLOAD_BYTES
import com.example.data.model.MAX_VIDEO_DURATION_MS
import com.example.data.model.STREAMING_CRYPTO_THRESHOLD_BYTES
import com.example.data.model.MessageDeliveryStatus
import com.example.data.model.MessageType
import com.example.data.model.NovaCallIceCandidate
import com.example.data.model.NovaCallSession
import com.example.data.model.NovaChatLinks
import com.example.data.model.NovaGroupCallSignal
import com.example.data.model.NovaPollLogic
import com.example.data.model.NovaPollMetadataCodec
import com.example.data.model.NovaSelfDestructFormatter
import com.example.data.model.NovaStickerPackShareCodec
import com.example.data.model.NovaVideoChannel
import com.example.data.model.NovaVideoComment
import com.example.data.model.NovaVideoItem
import com.example.data.model.NovaVideoKind
import com.example.data.model.NovaVideoReaction
import com.example.data.model.normalizeChannelHandle
import com.example.data.model.ParsedJoinTarget
import com.example.data.model.PollMeta
import com.example.data.model.PrivateUserDoc
import com.example.data.model.RemoteStickerItem
import com.example.data.model.ReportDecision
import com.example.data.model.SenderType
import com.example.data.model.TypingStatusEntry
import com.example.data.model.UserReport
import com.example.data.model.UserStatus
import com.example.data.model.UserStatusStory
import com.example.performance.NovaPerformanceOptimizer
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.security.E2eeCryptoManager
import com.example.security.NovaSecureWipeEngine
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import java.io.ByteArrayOutputStream
import java.util.Date
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

sealed interface DeleteAccountOutcome {
  data object Deleted : DeleteAccountOutcome
  data object RequiresRecentLogin : DeleteAccountOutcome
}

data class ObservedMessage(
  val raw: ChatMessage,
  val hasPendingWrites: Boolean = false,
)

data class CloudBackupRestoreResult(
  val summary: CloudBackupSummary,
  val restoredRooms: List<ChatRoom>,
  val restoredMessagesByChatId: Map<String, List<ChatMessage>>,
  val restoredPublicKey: String,
  val keyFingerprint: String,
)

private data class CachedSearchMessages(
  val messages: List<ChatMessage>,
  val cachedAtMs: Long,
)

private data class CachedDirectoryProfile(
  val profile: DirectoryProfile,
  val cachedAtMs: Long,
)

class NovaMessengerRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth,
  private val appContext: Context,
) {
  constructor(context: Context) : this(
    db = createPersistentFirestore(context.applicationContext),
    auth = FirebaseAuth.getInstance(),
    appContext = context.applicationContext,
  )

  private val searchRoomCache = ConcurrentHashMap<String, CachedSearchMessages>()
  private val peerProfileCache = ConcurrentHashMap<String, CachedDirectoryProfile>()

  @Volatile
  private var cloudFunctionsUnavailableUntilMs: Long = 0L

  private fun invalidateSearchCache(chatId: String) {
    if (chatId.isNotBlank()) {
      searchRoomCache.remove(chatId)
    }
  }

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("Требуется авторизация в Notechat")
  }

  private fun isActiveFirebaseSessionFor(uid: String): Boolean =
    uid.isNotBlank() && !uid.startsWith("local_") && auth.currentUser?.uid == uid

  suspend fun migrateLocalDataAfterGoogleLink(
    localProfile: DirectoryProfile?,
    localNotes: List<ChatMessage>,
  ) {
    val uid = auth.currentUser?.uid ?: return
    if (localProfile != null) {
      runCatching {
        val updates = buildMap<String, Any> {
          localProfile.displayName
            .takeIf { it.isNotBlank() && it != "Пользователь Nova" && it != "Пользователь Notechat" }
            ?.let { put("displayName", it.take(80)) }
          localProfile.bio
            .takeIf {
              it.isNotBlank() &&
                !it.startsWith("Локальный профиль Nova") &&
                !it.startsWith("Локальный профиль Notechat")
            }
            ?.let { put("bio", it.take(240)) }
          localProfile.avatarPreset.takeIf { it.isNotBlank() }?.let { put("avatarPreset", it.take(64)) }
          localProfile.avatarAnimation.takeIf { it.isNotBlank() }?.let { put("avatarAnimation", it.take(40)) }
          localProfile.bannerPreset.takeIf { it.isNotBlank() }?.let { put("bannerPreset", it.take(64)) }
          localProfile.roleBadge.takeIf { it.isNotBlank() }?.let { put("roleBadge", it.take(40)) }
          localProfile.profileLink.takeIf { it.isNotBlank() }?.let { put("profileLink", it.take(120)) }
          localProfile.customStatus.takeIf { it.isNotBlank() }?.let { put("customStatus", it.take(64)) }
          put("updatedAt", FieldValue.serverTimestamp())
        }
        if (updates.size > 1) {
          db.collection("directory").document(uid).update(updates).await()
        }
      }
    }
    if (localNotes.isNotEmpty()) {
      runCatching {
        val roomRes = openOrCreateSavedNotesChat(localProfile?.copy(id = uid, userId = uid))
        val targetRoom = roomRes.getOrNull() ?: return@runCatching
        val key = E2eeCryptoManager.deriveSharedRoomKey(targetRoom.id)
        localNotes.takeLast(25).forEach { msg ->
          val type = MessageType.fromRaw(msg.messageType)
          if (type == MessageType.TEXT || type == MessageType.STICKER) {
            val text = if (msg.encrypted && msg.iv.isNotBlank()) {
              E2eeCryptoManager.decryptMessage(msg.ciphertext, msg.iv, msg.chatId)
            } else {
              msg.ciphertext
            }
            sendEncryptedMessage(
              chatRoom = targetRoom,
              plaintext = text,
              myProfile = localProfile?.copy(id = uid, userId = uid),
              messageType = type,
              stickerId = msg.stickerId.takeIf { it.isNotBlank() },
              stickerMediaUrl = msg.mediaUrl.takeIf { it.isNotBlank() && !it.startsWith("inline://") },
              sharedKeyBytes = key,
              encrypt = msg.encrypted,
            )
          }
        }
      }
    }
  }

  suspend fun ensureUserBootstrapped(publicKeyBase64: String): Result<DirectoryProfile> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
    val user = auth.currentUser!!
    val dirPath = "directory/$uid"
    return try {
      val dirRef = db.collection("directory").document(uid)
      val existingSnap = dirRef.get().await()
      val generatedNovaId = computeNovaId(uid)
      val phoneFallback = user.phoneNumber?.takeIf { it.isNotBlank() }?.let { phone ->
        val tail = phone.filter(Char::isDigit).takeLast(4)
        if (tail.isNotEmpty()) "Notechat ••••$tail" else "Пользователь Notechat"
      }
      val fallbackName = user.displayName?.takeIf { it.isNotBlank() }
        ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
        ?: phoneFallback
        ?: "Пользователь Notechat"

      val profile: DirectoryProfile
      if (!existingSnap.exists()) {
        val payload = mapOf(
          "userId" to uid,
          "novaId" to generatedNovaId,
          "displayName" to fallbackName.take(80),
          "bio" to "В Notechat с E2EE шифрованием",
          "avatarUrl" to (user.photoUrl?.toString()?.take(500) ?: ""),
          "avatarPreset" to "nova_cyan",
          "status" to UserStatus.ONLINE.name,
          "publicKey" to publicKeyBase64.take(512),
          "discoverable" to true,
          "online" to true,
          "lastSeenAt" to FieldValue.serverTimestamp(),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        dirRef.set(payload).await()
        profile = DirectoryProfile(
          id = uid,
          userId = uid,
          novaId = generatedNovaId,
          displayName = fallbackName.take(80),
          bio = "В Notechat с E2EE шифрованием",
          avatarUrl = user.photoUrl?.toString().orEmpty(),
          avatarPreset = "nova_cyan",
          status = UserStatus.ONLINE.name,
          publicKey = publicKeyBase64,
          discoverable = true,
          online = true,
        )
      } else {
        val currentStatus = existingSnap.getString("status") ?: UserStatus.ONLINE.name
        dirRef.update(
          mapOf(
            "publicKey" to publicKeyBase64.take(512),
            "status" to currentStatus,
            "discoverable" to true,
            "online" to true,
            "lastSeenAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
        profile = existingSnap.toObject(
          DirectoryProfile::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        )?.copy(discoverable = true, online = true, publicKey = publicKeyBase64.take(512))
          ?: DirectoryProfile(
            userId = uid,
            novaId = generatedNovaId,
            displayName = fallbackName,
            publicKey = publicKeyBase64,
            online = true,
          )
      }

      // Save private PII isolated under /users/{uid}/private/profile
      val privateProfileRef = db.collection("users").document(uid).collection("private").document("profile")
      val privSnap = privateProfileRef.get().await()
      if (!privSnap.exists()) {
        val privPayload = buildMap<String, Any> {
          put("userId", uid)
          put("docType", "PROFILE")
          user.email?.takeIf { it.isNotBlank() }?.let { put("email", it.take(160)) }
          user.phoneNumber?.takeIf { it.isNotBlank() }?.let { put("phoneNumber", it.take(32)) }
          put("createdAt", FieldValue.serverTimestamp())
          put("updatedAt", FieldValue.serverTimestamp())
        }
        privateProfileRef.set(privPayload).await()
      } else if (!user.phoneNumber.isNullOrBlank() && privSnap.getString("phoneNumber").isNullOrBlank()) {
        privateProfileRef.update(
          mapOf(
            "phoneNumber" to user.phoneNumber!!.take(32),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }

      // Do not auto-create starter channels, groups, or ZavqonAI rooms on registration
      Result.success(profile)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, dirPath)
      Result.failure(e)
    }
  }

  suspend fun purgeLegacyStarterChatsIfNeeded(uid: String, preferences: NovaPreferences) {
    if (uid.isBlank() || preferences.hasClearedLegacyChatsV2(uid)) return
    val sanitized = sanitizeId(uid)
    listOf("channel_nova_$sanitized", "group_nova_$sanitized").forEach { legacyId ->
      runCatching {
        val ref = db.collection("chats").document(legacyId)
        val snap = ref.get().await()
        if (snap.exists() && snap.getString("ownerId") == uid) {
          ref.delete().await()
        }
      }
    }
    preferences.markLegacyChatsClearedV2(uid)
  }

  suspend fun ensureAiTestChat(profile: DirectoryProfile?): Result<ChatRoom> {
    var path = "chats"
    return try {
      val uid = requireUserId()
      val aiChatId = "ai_${sanitizeId(uid)}"
      path = "chats/$aiChatId"
      val aiChatRef = db.collection("chats").document(aiChatId)
      val aiSnap = aiChatRef.get().await()
      if (aiSnap.exists()) {
        val existing = aiSnap.toObject(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        if (existing != null) {
          if (existing.title.equals("ZavqonAI", ignoreCase = true) ||
            existing.title.equals("ZawqonAI", ignoreCase = true)
          ) {
            runCatching {
              aiChatRef.update(
                mapOf(
                  "title" to "SpeakAI",
                  "description" to "AI-ассистент SpeakAI на базе ChatGPT",
                  "lastMessageSenderName" to "SpeakAI",
                  "updatedAt" to FieldValue.serverTimestamp(),
                ),
              ).await()
            }
            return Result.success(
              existing.copy(
                title = "SpeakAI",
                description = "AI-ассистент SpeakAI на базе ChatGPT",
                lastMessageSenderName = "SpeakAI",
              ),
            )
          }
          return Result.success(existing)
        }
      }
      val fp = E2eeCryptoManager.computeKeyFingerprint(aiChatId)
      val displayName = profile?.displayName?.ifBlank { "Пользователь Notechat" } ?: "Пользователь Notechat"
      aiChatRef.set(
        mapOf(
          "chatType" to ChatType.AI.name,
          "title" to "SpeakAI",
          "description" to "AI-ассистент SpeakAI на базе ChatGPT",
          "ownerId" to uid,
          "memberUids" to listOf(uid),
          "publicRoom" to false,
          "avatarPreset" to "zavqon_ai",
          "lastMessagePreview" to "Привет! Я SpeakAI на базе ChatGPT. Чем помочь?",
          "lastMessageSenderName" to "SpeakAI",
          "encryptionAlgorithm" to "AES-256-GCM",
          "keyFingerprint" to fp,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()

      val welcomeCipher = E2eeCryptoManager.encryptMessage(
        "Привет, $displayName! Я SpeakAI — твой умный ассистент на базе ChatGPT.",
        aiChatId,
      )
      aiChatRef.collection("messages").document("welcome_ai").set(
        mapOf(
          "chatId" to aiChatId,
          "authorUid" to uid,
          "senderId" to "speak_ai",
          "senderName" to "SpeakAI",
          "senderNovaId" to "AI-CORE",
          "senderAvatarPreset" to "zavqon_ai",
          "senderType" to SenderType.AI.name,
          "messageType" to MessageType.AI.name,
          "ciphertext" to welcomeCipher.ciphertextBase64,
          "iv" to welcomeCipher.ivBase64,
          "encrypted" to true,
          "memberUids" to listOf(uid),
          "publicRoom" to false,
          "reactions" to emptyMap<String, List<String>>(),
          "commentCount" to 0L,
          "deliveryStatus" to "READ",
          "readBy" to listOf(uid),
          "deliveredAt" to FieldValue.serverTimestamp(),
          "readAt" to FieldValue.serverTimestamp(),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()

      val created = runCatching {
        aiChatRef.get().await().toObject(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }.getOrNull() ?: ChatRoom(
        id = aiChatId,
        chatType = ChatType.AI.name,
        title = "SpeakAI",
        description = "AI-ассистент SpeakAI на базе ChatGPT",
        ownerId = uid,
        memberUids = listOf(uid),
        publicRoom = false,
        avatarPreset = "zavqon_ai",
        encryptionAlgorithm = "AES-256-GCM",
        keyFingerprint = fp,
      )
      Result.success(created)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  fun observeMyProfile(uid: String): Flow<DirectoryProfile?> = flow {
    if (uid.isBlank()) {
      emit(null)
      return@flow
    }
    if (uid.startsWith("local_") || auth.currentUser == null) {
      val acc = runCatching {
        NovaPreferences(appContext).getDeviceAccounts().firstOrNull { it.uid == uid }
      }.getOrNull()
      val login = acc?.displayName?.ifBlank { acc.login }.orEmpty().ifBlank { "Пользователь Notechat" }
      val novaId = acc?.novaId?.ifBlank { "ID-LOCAL" } ?: "ID-LOCAL"
      emitAll(NovaLocalOfflineStore.observeProfile(appContext, uid, login, novaId))
      return@flow
    }
    if (!isActiveFirebaseSessionFor(uid)) {
      emit(null)
      return@flow
    }
    emitAll(
      db.collection("directory").document(uid)
        .snapshots()
        .map { snap ->
          if (snap.exists()) {
            snap.toObject(DirectoryProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .distinctUntilChanged()
        .catch { error ->
          unwrapAndHandle(error, OperationType.GET, "directory/$uid", uid)
        },
    )
  }

  fun observeDirectoryUsers(uid: String): Flow<List<DirectoryProfile>> = flow {
    if (!isActiveFirebaseSessionFor(uid)) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("directory")
        .whereEqualTo("discoverable", true)
        .snapshots()
        .map { snap ->
          val nowMs = System.currentTimeMillis()
          snap.toObjects(DirectoryProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .also { profiles ->
              profiles.forEach { p ->
                if (p.userId.isNotBlank()) {
                  peerProfileCache[p.userId] = CachedDirectoryProfile(p, nowMs)
                }
              }
            }
            .sortedByDescending { it.userId == uid }
        }
        .distinctUntilChanged()
        .catch { error ->
          unwrapAndHandle(error, OperationType.LIST, "directory", uid)
        },
    )
  }

  fun observeChats(uid: String): Flow<List<ChatRoom>> = flow {
    if (uid.isBlank()) {
      emit(emptyList())
      return@flow
    }
    if (uid.startsWith("local_") || auth.currentUser == null) {
      emitAll(NovaLocalOfflineStore.observeSavedNotesRoom(appContext, uid).map { listOf(it) })
      return@flow
    }
    if (!isActiveFirebaseSessionFor(uid)) {
      emit(emptyList())
      return@flow
    }
    // Observe ONLY chats where this user is explicitly a member; exclude AI test room from main list
    emitAll(
      db.collection("chats")
        .whereArrayContains("memberUids", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .filter { it.parsedType != ChatType.AI }
            .sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
        }
        .distinctUntilChanged()
        .catch { error ->
          unwrapAndHandle(error, OperationType.LIST, "chats", uid)
        },
    )
  }

  suspend fun fetchDirectoryProfilesByIds(uids: List<String>): Map<String, DirectoryProfile> {
    val cleanIds = uids.filter { it.isNotBlank() }.distinct().take(30)
    if (cleanIds.isEmpty()) return emptyMap()
    val nowMs = System.currentTimeMillis()
    val result = LinkedHashMap<String, DirectoryProfile>()
    val missing = mutableListOf<String>()
    cleanIds.forEach { targetUid ->
      val cached = peerProfileCache[targetUid]
      if (cached != null && nowMs - cached.cachedAtMs <= PEER_CACHE_TTL_MS) {
        result[targetUid] = cached.profile
      } else {
        missing.add(targetUid)
      }
    }
    if (missing.isEmpty()) return result
    val fetchedList = coroutineScope {
      missing.map { targetUid ->
        async(Dispatchers.IO) {
          runCatching {
            val snap = db.collection("directory").document(targetUid).get().await()
            if (snap.exists()) {
              snap.toObject(DirectoryProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.let { targetUid to it }
            } else {
              null
            }
          }.getOrNull()
        }
      }.awaitAll()
    }
    val freshTs = System.currentTimeMillis()
    fetchedList.filterNotNull().forEach { (targetUid, profile) ->
      peerProfileCache[targetUid] = CachedDirectoryProfile(profile, freshTs)
      result[targetUid] = profile
    }
    return result
  }

  fun observeAiTestChat(uid: String): Flow<ChatRoom?> = flow {
    if (!isActiveFirebaseSessionFor(uid)) {
      emit(null)
      return@flow
    }
    val aiChatId = "ai_${sanitizeId(uid)}"
    emitAll(
      db.collection("chats").document(aiChatId)
        .snapshots()
        .map { snap ->
          if (snap.exists()) {
            snap.toObject(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .catch { error ->
          unwrapAndHandle(error, OperationType.GET, "chats/$aiChatId", uid)
        },
    )
  }

  fun observeTypingStatuses(chatId: String): Flow<List<TypingStatusEntry>> = flow {
    if (chatId.isBlank() || chatId.startsWith("local_saved_") || auth.currentUser == null) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("chats").document(chatId).collection("typing")
        .snapshots()
        .map { snap ->
          snap.toObjects(TypingStatusEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          if (error is CancellationException) throw error
          Log.w(TAG, "Typing listener ignored for $chatId: ${error.message}")
          emit(emptyList())
        },
    )
  }

  suspend fun updateTypingStatus(
    chatRoom: ChatRoom,
    isTyping: Boolean,
    myProfile: DirectoryProfile?,
  ) {
    if (chatRoom.id.isBlank() || chatRoom.id.startsWith("local_saved_") || chatRoom.id.startsWith("ai_")) return
    val uid = auth.currentUser?.uid ?: return
    val typingRef = db.collection("chats").document(chatRoom.id).collection("typing").document(uid)
    runCatching {
      if (isTyping) {
        val name = (myProfile?.displayName?.ifBlank { myProfile.novaId } ?: "Пользователь").take(80)
        typingRef.set(
          mapOf(
            "userId" to uid,
            "displayName" to name,
            "typing" to true,
            "expiresAtMillis" to (System.currentTimeMillis() + 6_000L),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      } else {
        typingRef.delete().await()
      }
    }
  }

  fun observeMessages(chatRoom: ChatRoom, uid: String): Flow<List<ObservedMessage>> = flow {
    if (uid.isBlank() || chatRoom.id.isBlank()) {
      emit(emptyList())
      return@flow
    }
    if (chatRoom.id.startsWith("local_saved_") || uid.startsWith("local_") || auth.currentUser == null) {
      emitAll(
        NovaLocalOfflineStore.observeMessages(appContext, uid).map { list ->
          list.map { ObservedMessage(raw = it, hasPendingWrites = false) }
        },
      )
      return@flow
    }
    if (!isActiveFirebaseSessionFor(uid)) {
      emit(emptyList())
      return@flow
    }
    val baseQuery = db.collection("chats").document(chatRoom.id).collection("messages")
    val alignedQuery: Query =
      if (chatRoom.publicRoom) {
        baseQuery.whereEqualTo("publicRoom", true)
      } else {
        baseQuery.whereArrayContains("memberUids", uid)
      }

    emitAll(
      alignedQuery.snapshots(MetadataChanges.INCLUDE)
        .map { snap ->
          val items = snap.documents.mapNotNull { doc ->
            val msg = doc.toObject(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
              ?: return@mapNotNull null
            ObservedMessage(
              raw = msg,
              hasPendingWrites = doc.metadata.hasPendingWrites(),
            )
          }.sortedBy { it.raw.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
          NovaLocalChatHistoryCache.recordMessages(
            context = appContext,
            uid = uid,
            chatId = chatRoom.id,
            messages = items.map { it.raw },
          )
          items
        }
        .distinctUntilChanged()
        .catch { error ->
          unwrapAndHandle(error, OperationType.LIST, "chats/${chatRoom.id}/messages", uid)
        },
    )
  }

  suspend fun fetchMessagesForSearch(
    chatRoom: ChatRoom,
    uid: String,
    preferLocalOnly: Boolean = false,
  ): List<ChatMessage> {
    if (uid.isBlank() || chatRoom.id.isBlank()) return emptyList()
    if (chatRoom.id.startsWith("local_saved_") || uid.startsWith("local_") || auth.currentUser == null) {
      return NovaLocalOfflineStore.loadMessages(appContext, uid)
        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    if (!isActiveFirebaseSessionFor(uid)) return emptyList()

    val localCached = withContext(Dispatchers.IO) {
      NovaLocalChatHistoryCache.loadMessages(appContext, uid, chatRoom.id)
    }
    if (preferLocalOnly) {
      return localCached
    }

    val nowMs = System.currentTimeMillis()
    searchRoomCache[chatRoom.id]?.let { cached ->
      if (nowMs - cached.cachedAtMs <= SEARCH_CACHE_TTL_MS) {
        return mergeSearchMessages(localCached, cached.messages)
      }
    }
    val path = "chats/${chatRoom.id}/messages"
    return try {
      val baseQuery = db.collection("chats").document(chatRoom.id).collection("messages")
      val alignedQuery: Query =
        if (chatRoom.publicRoom) {
          baseQuery.whereEqualTo("publicRoom", true).limit(SEARCH_ROOM_MESSAGE_LIMIT)
        } else {
          baseQuery.whereArrayContains("memberUids", uid).limit(SEARCH_ROOM_MESSAGE_LIMIT)
        }
      val loaded = alignedQuery.get().await()
        .toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
      withContext(Dispatchers.IO) {
        NovaLocalChatHistoryCache.recordMessages(appContext, uid, chatRoom.id, loaded)
      }
      val merged = mergeSearchMessages(localCached, loaded)
      val maxSearchRooms = NovaPerformanceOptimizer.current(appContext).maxChatSearchCacheRooms.coerceAtLeast(4)
      if (searchRoomCache.size >= maxSearchRooms && !searchRoomCache.containsKey(chatRoom.id)) {
        val oldestKey = searchRoomCache.entries.minByOrNull { it.value.cachedAtMs }?.key
        if (oldestKey != null) searchRoomCache.remove(oldestKey)
      }
      searchRoomCache[chatRoom.id] = CachedSearchMessages(messages = merged, cachedAtMs = nowMs)
      merged
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, path)
      localCached
    }
  }

  private fun mergeSearchMessages(
    localCached: List<ChatMessage>,
    remoteMessages: List<ChatMessage>,
  ): List<ChatMessage> {
    if (localCached.isEmpty()) return remoteMessages
    if (remoteMessages.isEmpty()) return localCached
    val byId = LinkedHashMap<String, ChatMessage>()
    localCached.forEach { if (it.id.isNotBlank()) byId[it.id] = it }
    remoteMessages.forEach { if (it.id.isNotBlank()) byId[it.id] = it }
    return byId.values.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
  }

  fun observeComments(chatRoom: ChatRoom, messageId: String, uid: String): Flow<List<ChannelComment>> = flow {
    if (chatRoom.id.isBlank() || messageId.isBlank() || !isActiveFirebaseSessionFor(uid)) {
      emit(emptyList())
      return@flow
    }
    val baseQuery = db.collection("chats").document(chatRoom.id)
      .collection("messages").document(messageId)
      .collection("comments")
    val alignedQuery: Query =
      if (chatRoom.publicRoom) {
        baseQuery.whereEqualTo("publicRoom", true)
      } else {
        baseQuery.whereArrayContains("memberUids", uid)
      }

    emitAll(
      alignedQuery.snapshots()
        .map { snap ->
          snap.toObjects(ChannelComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
        }
        .catch { error ->
          unwrapAndHandle(error, OperationType.LIST, "chats/${chatRoom.id}/messages/$messageId/comments", uid)
        },
    )
  }

  fun observeChatPreferences(uid: String): Flow<Map<String, PrivateUserDoc>> = flow {
    if (!isActiveFirebaseSessionFor(uid)) {
      emit(emptyMap())
      return@flow
    }
    emitAll(
      db.collection("users").document(uid).collection("private")
        .snapshots()
        .map { snap ->
          snap.toObjects(PrivateUserDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .filter { it.docType == "CHAT_PREF" && it.chatId.isNotBlank() }
            .associateBy { it.chatId }
        }
        .catch { error ->
          unwrapAndHandle(error, OperationType.LIST, "users/$uid/private", uid)
        },
    )
  }

  private suspend fun upsertDirectoryFields(uid: String, fields: Map<String, Any>) {
    val dirRef = db.collection("directory").document(uid)
    val updatePatch = buildMap<String, Any> {
      putAll(fields)
      put("updatedAt", FieldValue.serverTimestamp())
    }
    try {
      dirRef.update(updatePatch).await()
    } catch (e: FirebaseFirestoreException) {
      if (e.code != FirebaseFirestoreException.Code.NOT_FOUND) throw e
      val user = auth.currentUser
      val fallbackName = (fields["displayName"] as? String)?.takeIf { it.isNotBlank() }
        ?: user?.displayName?.takeIf { it.isNotBlank() }
        ?: user?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
        ?: "Пользователь Notechat"
      val baseDoc = buildMap<String, Any> {
        put("userId", uid)
        put("novaId", computeNovaId(uid))
        put("displayName", fallbackName.take(80))
        put("bio", "В Notechat с E2EE шифрованием")
        put("avatarUrl", user?.photoUrl?.toString()?.take(500) ?: "")
        put("avatarPreset", "nova_cyan")
        put("status", UserStatus.ONLINE.name)
        put("discoverable", true)
        put("online", true)
        put("lastSeenVisibility", com.example.data.model.PrivacyAudience.EVERYONE.name)
        put("groupInvitePolicy", com.example.data.model.PrivacyAudience.EVERYONE.name)
        put("lastSeenAt", FieldValue.serverTimestamp())
        put("createdAt", FieldValue.serverTimestamp())
        putAll(fields)
        put("updatedAt", FieldValue.serverTimestamp())
      }
      dirRef.set(baseDoc).await()
    }
  }

  private suspend fun checkUsernameAvailable(uid: String, cleanUsername: String) {
    if (cleanUsername.isEmpty()) return
    val directoryMatches = runCatching {
      db.collection("directory")
        .whereEqualTo("discoverable", true)
        .whereEqualTo("username", cleanUsername)
        .limit(3)
        .get()
        .await()
        .toObjects(DirectoryProfile::class.java)
    }.getOrElse {
      runCatching {
        db.collection("directory")
          .whereEqualTo("discoverable", true)
          .limit(100)
          .get()
          .await()
          .toObjects(DirectoryProfile::class.java)
          .filter { it.username.equals(cleanUsername, ignoreCase = true) }
      }.getOrDefault(emptyList())
    }
    val takenByUser = directoryMatches.any { it.userId.isNotBlank() && it.userId != uid }
    require(!takenByUser) { "Юзернейм @$cleanUsername уже занят" }

    val inviteSnap = runCatching {
      db.collection("chatInvites")
        .document(NovaChatLinks.inviteDocIdForUsername(cleanUsername))
        .get()
        .await()
    }.getOrNull()
    require(inviteSnap == null || !inviteSnap.exists()) {
      "Юзернейм @$cleanUsername занят группой или каналом"
    }
  }

  suspend fun syncFcmToken(uid: String, token: String): Result<Unit> {
    if (uid.isBlank() || uid.startsWith("local_") || token.length < 16) {
      return Result.success(Unit)
    }
    return try {
      val devId = com.example.data.remote.NovaFirebaseMessagingService.deviceDocumentId(token)
      db.collection("users")
        .document(uid)
        .collection("devices")
        .document(devId)
        .set(
          mapOf(
            "userId" to uid,
            "token" to token.take(512),
            "platform" to "ANDROID",
            "deviceModel" to "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}".trim().take(64),
            "appVersionCode" to com.example.data.remote.NotechatUpdateManager.currentVersionCode(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        .await()
      appContext
        .getSharedPreferences("nova_bg_sync", Context.MODE_PRIVATE)
        .edit()
        .putString("fcm_token", token.take(512))
        .putString("fcm_synced_uid", uid)
        .apply()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Unable to sync FCM token: ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun updateUserStatus(status: UserStatus): Result<Unit> {
    var path = "directory"
    return try {
      val uid = requireUserId()
      path = "directory/$uid"
      upsertDirectoryFields(
        uid = uid,
        fields = mapOf(
          "status" to status.name,
          "online" to (status != UserStatus.INVISIBLE),
          "lastSeenAt" to FieldValue.serverTimestamp(),
        ),
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun setOnlinePresence(online: Boolean): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.success(Unit)
    val path = "directory/$uid"
    return try {
      upsertDirectoryFields(
        uid = uid,
        fields = mapOf(
          "online" to online,
          "lastSeenAt" to FieldValue.serverTimestamp(),
        ),
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Presence update ignored ($path): ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun updateDisplayNameAndBio(displayName: String, bio: String): Result<Unit> {
    var path = "directory"
    return try {
      val uid = requireUserId()
      val cleanName = displayName.trim().take(80)
      require(cleanName.isNotEmpty()) { "Имя не может быть пустым" }
      path = "directory/$uid"
      upsertDirectoryFields(
        uid = uid,
        fields = mapOf(
          "displayName" to cleanName,
          "bio" to bio.trim().take(240),
        ),
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateCustomStatus(customStatus: String): Result<Unit> {
    var path = "directory"
    return try {
      val uid = requireUserId()
      path = "directory/$uid"
      upsertDirectoryFields(
        uid = uid,
        fields = mapOf("customStatus" to customStatus.trim().take(64)),
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateListeningStatus(
    title: String,
    artist: String,
    updatedAtMs: Long,
  ): Result<Unit> {
    var path = "directory"
    return try {
      val uid = requireUserId()
      if (uid.startsWith("local_")) return Result.success(Unit)
      path = "directory/$uid"
      val cleanTitle = title.trim().take(80)
      val cleanArtist = if (cleanTitle.isEmpty()) "" else artist.trim().take(80)
      val safeTs = if (cleanTitle.isEmpty()) 0L else updatedAtMs.coerceAtLeast(0L)
      upsertDirectoryFields(
        uid = uid,
        fields = mapOf(
          "listeningTrackTitle" to cleanTitle,
          "listeningTrackArtist" to cleanArtist,
          "listeningUpdatedAtMs" to safeTs,
        ),
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Listening status update ignored ($path): ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun selectAvatarPreset(presetId: String): Result<Unit> {
    var path = "directory"
    return try {
      val uid = requireUserId()
      path = "directory/$uid"
      upsertDirectoryFields(
        uid = uid,
        fields = mapOf(
          "avatarPreset" to presetId.ifBlank { "nova_cyan" }.take(64),
          "avatarUrl" to "",
        ),
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateExtendedProfile(
    displayName: String,
    bio: String,
    username: String,
    bannerPreset: String,
    discoverable: Boolean,
  ): Result<Unit> = updateExtendedProfileFull(
    displayName = displayName,
    bio = bio,
    username = username,
    bannerPreset = bannerPreset,
    discoverable = discoverable,
  )

  suspend fun updateExtendedProfileFull(
    displayName: String,
    bio: String,
    username: String,
    bannerPreset: String,
    discoverable: Boolean,
    roleBadge: String? = null,
    profileLink: String? = null,
    customStatus: String? = null,
    avatarAnimation: String? = null,
    lastSeenVisibility: com.example.data.model.PrivacyAudience? = null,
    groupInvitePolicy: com.example.data.model.PrivacyAudience? = null,
    city: String? = null,
    birthday: String? = null,
  ): Result<Unit> {
    var path = "directory"
    return try {
      val uid = requireUserId()
      val cleanName = displayName.trim().take(80)
      require(cleanName.isNotEmpty()) { "Имя не может быть пустым" }
      val cleanUsername = NovaChatLinks.normalizeUsername(username)
      require(NovaChatLinks.isValidUsername(cleanUsername, allowEmpty = true)) {
        "Юзернейм должен содержать 3–32 символа (a-z, 0-9, _)"
      }
      checkUsernameAvailable(uid, cleanUsername)
      path = "directory/$uid"
      val fields = buildMap<String, Any> {
        put("displayName", cleanName)
        put("bio", bio.trim().take(240))
        put("username", cleanUsername)
        put("bannerPreset", bannerPreset.trim().ifBlank { "nova_cyan" }.take(64))
        put("discoverable", discoverable)
        if (roleBadge != null) {
          put("roleBadge", roleBadge.trim().take(40))
        }
        if (profileLink != null) {
          put("profileLink", profileLink.trim().take(120))
        }
        if (city != null) {
          put("city", city.trim().take(64))
        }
        if (birthday != null) {
          put("birthday", birthday.trim().take(32))
        }
        if (customStatus != null) {
          put("customStatus", customStatus.trim().take(64))
        }
        if (avatarAnimation != null &&
          avatarAnimation in setOf("NONE", "PULSE_GLOW", "NEON_RING", "ORBIT_SPARK", "AURORA_WAVE")
        ) {
          put("avatarAnimation", avatarAnimation)
        }
        if (lastSeenVisibility != null) {
          put("lastSeenVisibility", lastSeenVisibility.name)
        }
        if (groupInvitePolicy != null) {
          put("groupInvitePolicy", groupInvitePolicy.name)
        }
      }
      upsertDirectoryFields(uid = uid, fields = fields)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateBannerPreset(presetId: String): Result<Unit> {
    var path = "directory"
    return try {
      val uid = requireUserId()
      path = "directory/$uid"
      upsertDirectoryFields(
        uid = uid,
        fields = mapOf("bannerPreset" to presetId.ifBlank { "nova_cyan" }.take(64)),
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateAvatarAnimation(animationStyle: String): Result<Unit> {
    var path = "directory"
    return try {
      val uid = requireUserId()
      path = "directory/$uid"
      val safeAnim = if (animationStyle in setOf("NONE", "PULSE_GLOW", "NEON_RING", "ORBIT_SPARK", "AURORA_WAVE")) {
        animationStyle
      } else {
        "NONE"
      }
      upsertDirectoryFields(
        uid = uid,
        fields = mapOf("avatarAnimation" to safeAnim),
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateProfileExtras(roleBadge: String, profileLink: String): Result<Unit> {
    var path = "directory"
    return try {
      val uid = requireUserId()
      path = "directory/$uid"
      upsertDirectoryFields(
        uid = uid,
        fields = mapOf(
          "roleBadge" to roleBadge.trim().take(40),
          "profileLink" to profileLink.trim().take(120),
        ),
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateDiscoverable(discoverable: Boolean): Result<Unit> {
    var path = "directory"
    return try {
      val uid = requireUserId()
      path = "directory/$uid"
      upsertDirectoryFields(
        uid = uid,
        fields = mapOf("discoverable" to discoverable),
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateLastSeenVisibility(audience: com.example.data.model.PrivacyAudience): Result<Unit> {
    var path = "directory"
    return try {
      val uid = requireUserId()
      path = "directory/$uid"
      upsertDirectoryFields(
        uid = uid,
        fields = mapOf("lastSeenVisibility" to audience.name),
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateGroupInvitePolicy(audience: com.example.data.model.PrivacyAudience): Result<Unit> {
    var path = "directory"
    return try {
      val uid = requireUserId()
      path = "directory/$uid"
      upsertDirectoryFields(
        uid = uid,
        fields = mapOf("groupInvitePolicy" to audience.name),
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun enablePermissionForEveryone(): Result<Unit> {
    var path = "directory"
    return try {
      val uid = requireUserId()
      path = "directory/$uid"
      upsertDirectoryFields(
        uid = uid,
        fields = mapOf(
          "discoverable" to true,
          "lastSeenVisibility" to com.example.data.model.PrivacyAudience.EVERYONE.name,
          "groupInvitePolicy" to com.example.data.model.PrivacyAudience.EVERYONE.name,
        ),
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun uploadAvatarPhoto(uri: Uri): Result<String> {
    var path = "directory"
    return try {
      val uid = requireUserId()
      path = "directory/$uid"
      val storageUrl = try {
        val storageRef = FirebaseStorage.getInstance().reference.child("avatars/$uid.jpg")
        storageRef.putFile(uri).await()
        storageRef.downloadUrl.await().toString()
      } catch (storageEx: Exception) {
        Log.w(TAG, "Firebase Storage unavailable or unprovisioned; using compressed avatar thumbnail", storageEx)
        encodeCompressedDataUri(uri)
      }
      upsertDirectoryFields(
        uid = uid,
        fields = mapOf("avatarUrl" to storageUrl.take(65536)),
      )
      Result.success(storageUrl)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun encodeAvatarDataUri(uri: Uri): Result<String> = runCatching {
    encodeCompressedDataUri(uri)
  }

  private suspend fun encodeCompressedDataUri(uri: Uri): String =
    withContext(Dispatchers.IO) {
      val stream = appContext.contentResolver.openInputStream(uri)
        ?: throw IllegalStateException("Не удалось открыть выбранное фото")
      val original = stream.use { BitmapFactory.decodeStream(it) }
        ?: throw IllegalStateException("Некорректный формат изображения")
      val maxDim = 160
      val scale = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
      val scaled = Bitmap.createScaledBitmap(
        original,
        (original.width * scale).toInt().coerceAtLeast(1),
        (original.height * scale).toInt().coerceAtLeast(1),
        true,
      )
      val out = ByteArrayOutputStream()
      scaled.compress(Bitmap.CompressFormat.JPEG, 70, out)
      val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
      "data:image/jpeg;base64,$b64"
    }

  suspend fun setChatNotificationPrefs(
    chatId: String,
    muted: Boolean,
    soundEnabled: Boolean = true,
    vibrateEnabled: Boolean = true,
  ): Result<Unit> {
    var path = "users"
    return try {
      val uid = requireUserId()
      val safeId = "chat_prefs_${sanitizeId(chatId)}"
      path = "users/$uid/private/$safeId"
      val docRef = db.collection("users").document(uid).collection("private").document(safeId)
      val snap = docRef.get().await()
      if (!snap.exists()) {
        docRef.set(
          mapOf(
            "userId" to uid,
            "docType" to "CHAT_PREF",
            "chatId" to chatId.take(128),
            "muted" to muted,
            "soundEnabled" to soundEnabled,
            "vibrateEnabled" to vibrateEnabled,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      } else {
        docRef.update(
          mapOf(
            "muted" to muted,
            "soundEnabled" to soundEnabled,
            "vibrateEnabled" to vibrateEnabled,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun setChatArchived(
    chatId: String,
    archived: Boolean,
  ): Result<Unit> {
    var path = "users"
    return try {
      val uid = requireUserId()
      val safeId = "chat_prefs_${sanitizeId(chatId)}"
      path = "users/$uid/private/$safeId"
      val docRef = db.collection("users").document(uid).collection("private").document(safeId)
      val snap = docRef.get().await()
      if (!snap.exists()) {
        docRef.set(
          mapOf(
            "userId" to uid,
            "docType" to "CHAT_PREF",
            "chatId" to chatId.take(128),
            "muted" to false,
            "archived" to archived,
            "soundEnabled" to true,
            "vibrateEnabled" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      } else {
        docRef.update(
          mapOf(
            "archived" to archived,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun setChatCustomization(
    chatId: String,
    wallpaperTheme: String,
    bubbleAccent: String,
    bubbleShape: String,
    fontScale: String,
    wallpaperPattern: String = "NONE",
    patternOpacity: Int = 55,
    bubbleTransparency: Boolean = false,
  ): Result<Unit> {
    var path = "users"
    return try {
      val uid = requireUserId()
      val safeId = "chat_prefs_${sanitizeId(chatId)}"
      val clampedOpacity = patternOpacity.coerceIn(15, 100)
      path = "users/$uid/private/$safeId"
      val docRef = db.collection("users").document(uid).collection("private").document(safeId)
      val snap = docRef.get().await()
      if (!snap.exists()) {
        docRef.set(
          mapOf(
            "userId" to uid,
            "docType" to "CHAT_PREF",
            "chatId" to chatId.take(128),
            "muted" to false,
            "soundEnabled" to true,
            "vibrateEnabled" to true,
            "wallpaperTheme" to wallpaperTheme.take(40),
            "wallpaperPattern" to wallpaperPattern.take(40),
            "patternOpacity" to clampedOpacity,
            "bubbleTransparency" to bubbleTransparency,
            "bubbleAccent" to bubbleAccent.take(40),
            "bubbleShape" to bubbleShape.take(40),
            "fontScale" to fontScale.take(40),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      } else {
        docRef.update(
          mapOf(
            "wallpaperTheme" to wallpaperTheme.take(40),
            "wallpaperPattern" to wallpaperPattern.take(40),
            "patternOpacity" to clampedOpacity,
            "bubbleTransparency" to bubbleTransparency,
            "bubbleAccent" to bubbleAccent.take(40),
            "bubbleShape" to bubbleShape.take(40),
            "fontScale" to fontScale.take(40),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun findDirectoryUserByNovaId(novaIdRaw: String): Result<DirectoryProfile?> {
    var path = "directory"
    return try {
      val uid = requireUserId()
      val normalized = novaIdRaw.trim().uppercase().let { raw ->
        if (raw.startsWith("ID-")) raw else "ID-$raw"
      }
      path = "directory?novaId=$normalized"
      val snap = db.collection("directory")
        .whereEqualTo("discoverable", true)
        .whereEqualTo("novaId", normalized)
        .limit(1)
        .get()
        .await()
      val match = snap.toObjects(
        DirectoryProfile::class.java,
        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
      ).firstOrNull { it.userId != uid }
      Result.success(match)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, path)
      Result.failure(e)
    }
  }

  suspend fun findDirectoryUserByUsername(usernameRaw: String): Result<DirectoryProfile?> {
    var path = "directory"
    return try {
      val uid = requireUserId()
      val clean = NovaChatLinks.normalizeUsername(usernameRaw)
      require(NovaChatLinks.isValidUsername(clean, allowEmpty = false)) {
        "Юзернейм должен содержать 3–32 символа (a-z, 0-9, _)"
      }
      path = "directory?username=$clean"
      val snap = db.collection("directory")
        .whereEqualTo("discoverable", true)
        .whereEqualTo("username", clean)
        .limit(2)
        .get()
        .await()
      val match = snap.toObjects(
        DirectoryProfile::class.java,
        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
      ).firstOrNull { it.userId.isNotBlank() && it.userId != uid }
      Result.success(match)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, path)
      Result.failure(e)
    }
  }

  suspend fun findDirectoryUserByUid(targetUidRaw: String): Result<DirectoryProfile?> {
    val targetUid = targetUidRaw.trim()
    if (targetUid.isBlank()) return Result.success(null)
    val path = "directory/$targetUid"
    return try {
      requireUserId()
      val snap = db.collection("directory")
        .document(targetUid)
        .get()
        .await()
      val profile = snap.toObject(
        DirectoryProfile::class.java,
        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
      )
      Result.success(profile?.takeIf { it.userId.isNotBlank() })
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, path)
      Result.failure(e)
    }
  }

  suspend fun openOrCreateDirectChat(
    peer: DirectoryProfile,
    myProfile: DirectoryProfile?,
  ): Result<ChatRoom> {
    var path = "chats"
    return try {
      val uid = requireUserId()
      require(peer.userId.isNotBlank()) { "Некорректный идентификатор собеседника" }
      if (peer.userId == uid) {
        return openOrCreateSavedNotesChat(myProfile)
      }

      // 1. Reuse any active DIRECT room where both users are currently members
      val existingActiveDm = runCatching {
        db.collection("chats")
          .whereArrayContains("memberUids", uid)
          .get()
          .await()
          .toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .filter { it.parsedType == ChatType.DIRECT && peer.userId in it.memberUids }
          .maxByOrNull { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
      }.getOrNull()
      if (existingActiveDm != null) {
        return Result.success(existingActiveDm)
      }

      val sorted = listOf(uid, peer.userId).sorted()
      val baseChatId = "dm_${sanitizeId(sorted[0]).take(36)}_${sanitizeId(sorted[1]).take(36)}"
      path = "chats/$baseChatId"
      val baseDocRef = db.collection("chats").document(baseChatId)

      var needsFreshUniqueRoom = false
      val baseSnap = try {
        baseDocRef.get().await()
      } catch (e: FirebaseFirestoreException) {
        if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
          // Caller previously left the deterministic DM while peer stayed in it -> create fresh DM room
          needsFreshUniqueRoom = true
          null
        } else {
          throw e
        }
      }

      val title = peer.displayName.ifBlank { peer.novaId.ifBlank { "Личный чат" } }.take(80)
      val members = sorted.distinct()
      val senderName = myProfile?.displayName?.takeIf { it.isNotBlank() } ?: "Notechat"

      if (!needsFreshUniqueRoom && baseSnap != null && baseSnap.exists()) {
        val room = baseSnap.toObject(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        if (room != null) {
          if (uid in room.memberUids && peer.userId in room.memberUids) {
            return Result.success(room)
          }
          if (uid in room.memberUids && peer.userId !in room.memberUids) {
            // Peer previously left this DM; restore peer so both users receive chat & messages
            val restoredOk = runCatching {
              baseDocRef.update(
                mapOf(
                  "memberUids" to members,
                  "title" to title,
                  "lastMessagePreview" to "Личный чат открыт",
                  "lastMessageSenderName" to senderName,
                  "updatedAt" to FieldValue.serverTimestamp(),
                ),
              ).await()
              true
            }.getOrDefault(false)
            if (restoredOk) {
              return Result.success(room.copy(memberUids = members, title = title))
            }
            needsFreshUniqueRoom = true
          }
        }
      }

      val targetChatId = if (needsFreshUniqueRoom) {
        "dm_${sanitizeId(sorted[0]).take(24)}_${sanitizeId(sorted[1]).take(24)}_${System.currentTimeMillis()}"
      } else {
        baseChatId
      }
      path = "chats/$targetChatId"
      val docRef = db.collection("chats").document(targetChatId)
      val fp = E2eeCryptoManager.computeKeyFingerprint(targetChatId)
      docRef.set(
        mapOf(
          "chatType" to ChatType.DIRECT.name,
          "title" to title,
          "description" to "Личный E2EE чат • ${peer.novaId}",
          "ownerId" to uid,
          "memberUids" to members,
          "publicRoom" to false,
          "avatarPreset" to peer.avatarPreset.ifBlank { "nova_cyan" },
          "lastMessagePreview" to "Защищённый чат создан",
          "lastMessageSenderName" to senderName,
          "encryptionAlgorithm" to "AES-256-GCM",
          "keyFingerprint" to fp,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      val created = runCatching {
        docRef.get().await().toObject(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }.getOrNull()
        ?: ChatRoom(
          id = targetChatId,
          chatType = ChatType.DIRECT.name,
          title = title,
          description = "Личный E2EE чат • ${peer.novaId}",
          ownerId = uid,
          memberUids = members,
          publicRoom = false,
          avatarPreset = peer.avatarPreset.ifBlank { "nova_cyan" },
          encryptionAlgorithm = "AES-256-GCM",
          keyFingerprint = fp,
        )
      Result.success(created)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun openOrCreateSavedNotesChat(myProfile: DirectoryProfile?): Result<ChatRoom> {
    var path = "chats"
    return try {
      val fbUid = auth.currentUser?.uid
      if (fbUid == null) {
        val localUid = myProfile?.userId?.takeIf { it.isNotBlank() }
          ?: return Result.failure(IllegalStateException("Требуется авторизация в Notechat"))
        val existingMsgs = NovaLocalOfflineStore.loadMessages(appContext, localUid)
        return Result.success(NovaLocalOfflineStore.buildSavedNotesRoom(localUid, existingMsgs))
      }
      val uid = fbUid
      val chatId = "dm_self_${sanitizeId(uid).take(48)}"
      path = "chats/$chatId"
      val docRef = db.collection("chats").document(chatId)
      val snap = runCatching { docRef.get().await() }.getOrNull()
      if (snap != null && snap.exists()) {
        val room = snap.toObject(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        if (room != null) return Result.success(room)
      }
      val fp = E2eeCryptoManager.computeKeyFingerprint(chatId)
      docRef.set(
        mapOf(
          "chatType" to ChatType.DIRECT.name,
          "title" to "Избранное",
          "description" to "Личный E2EE чат и заметки • ${myProfile?.novaId ?: "Notechat"}",
          "ownerId" to uid,
          "memberUids" to listOf(uid),
          "publicRoom" to false,
          "avatarPreset" to (myProfile?.avatarPreset?.takeIf { it.isNotBlank() } ?: "nova_indigo"),
          "lastMessagePreview" to "Личный чат для заметок и файлов",
          "lastMessageSenderName" to (myProfile?.displayName?.takeIf { it.isNotBlank() } ?: "Вы"),
          "encryptionAlgorithm" to "AES-256-GCM",
          "keyFingerprint" to fp,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      val created = runCatching {
        docRef.get().await().toObject(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }.getOrNull()
        ?: ChatRoom(
          id = chatId,
          chatType = ChatType.DIRECT.name,
          title = "Избранное",
          description = "Личный E2EE чат и заметки",
          ownerId = uid,
          memberUids = listOf(uid),
          publicRoom = false,
          avatarPreset = myProfile?.avatarPreset?.ifBlank { "nova_indigo" } ?: "nova_indigo",
          encryptionAlgorithm = "AES-256-GCM",
          keyFingerprint = fp,
        )
      Result.success(created)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun createGroupOrChannel(
    chatType: ChatType,
    title: String,
    description: String,
    memberUids: List<String>,
    publicRoom: Boolean,
    avatarPreset: String,
    username: String = "",
  ): Result<ChatRoom> {
    var path = "chats"
    return try {
      val uid = requireUserId()
      val cleanTitle = title.trim().take(80)
      require(cleanTitle.isNotEmpty()) { "Введите название" }
      val cleanDesc = description.trim().take(300)
      val cleanUsername = NovaChatLinks.normalizeUsername(username)
      if (cleanUsername.isNotEmpty()) {
        require(NovaChatLinks.isValidUsername(cleanUsername, allowEmpty = false)) {
          "Юзернейм должен содержать 3–32 символа (a-z, 0-9, _)"
        }
        val existingUsernameDoc = db.collection("chatInvites")
          .document(NovaChatLinks.inviteDocIdForUsername(cleanUsername))
          .get()
          .await()
        require(!existingUsernameDoc.exists()) { "Юзернейм @$cleanUsername уже занят" }
      }

      val inviteCode = NovaChatLinks.generateInviteCode(14)
      val docRef = db.collection("chats").document()
      val chatId = docRef.id
      path = docRef.path
      val requestedOtherUids = memberUids.filter { it.isNotBlank() && it != uid }.distinct()
      val allowedOtherUids = if (chatType == ChatType.GROUP && requestedOtherUids.isNotEmpty()) {
        filterEligibleGroupInvitees(inviterUid = uid, candidateUids = requestedOtherUids).first
      } else {
        requestedOtherUids
      }
      val finalMembers = (listOf(uid) + allowedOtherUids).distinct().take(50)
      val fp = E2eeCryptoManager.computeKeyFingerprint(chatId)
      val payload = buildMap<String, Any> {
        put("chatType", chatType.name)
        put("title", cleanTitle)
        put("description", cleanDesc)
        put("ownerId", uid)
        put("memberUids", finalMembers)
        put("publicRoom", publicRoom)
        if (cleanUsername.isNotEmpty()) put("username", cleanUsername)
        put("inviteCode", inviteCode)
        put("avatarPreset", avatarPreset.take(64))
        put("lastMessagePreview", if (chatType == ChatType.CHANNEL) "Канал создан" else "Группа создана")
        put("lastMessageSenderName", "Notechat")
        put("encryptionAlgorithm", "AES-256-GCM")
        put("keyFingerprint", fp)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      docRef.set(payload).await()

      // Write lookup docs into /chatInvites for both inviteCode and optional @username
      writeChatInviteLookups(
        chatId = chatId,
        chatType = chatType,
        title = cleanTitle,
        description = cleanDesc,
        publicRoom = publicRoom,
        username = cleanUsername,
        inviteCode = inviteCode,
        ownerId = uid,
        avatarPreset = avatarPreset,
      )

      val room = ChatRoom(
        id = chatId,
        chatType = chatType.name,
        title = cleanTitle,
        description = cleanDesc,
        ownerId = uid,
        memberUids = finalMembers,
        publicRoom = publicRoom,
        username = cleanUsername,
        inviteCode = inviteCode,
        avatarPreset = avatarPreset,
        encryptionAlgorithm = "AES-256-GCM",
        keyFingerprint = fp,
      )
      Result.success(room)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  private suspend fun writeChatInviteLookups(
    chatId: String,
    chatType: ChatType,
    title: String,
    description: String,
    publicRoom: Boolean,
    username: String,
    inviteCode: String,
    ownerId: String,
    avatarPreset: String,
  ) {
    val basePayload = buildMap<String, Any> {
      put("chatId", chatId)
      put("chatType", chatType.name)
      put("title", title.take(80))
      if (description.isNotBlank()) put("description", description.take(300))
      put("publicRoom", publicRoom)
      if (username.isNotBlank()) put("username", username.take(32))
      if (inviteCode.isNotBlank()) put("inviteCode", inviteCode.take(48))
      put("ownerId", ownerId)
      if (avatarPreset.isNotBlank()) put("avatarPreset", avatarPreset.take(64))
      put("createdAt", FieldValue.serverTimestamp())
      put("updatedAt", FieldValue.serverTimestamp())
    }
    if (inviteCode.isNotBlank()) {
      db.collection("chatInvites")
        .document(NovaChatLinks.inviteDocIdForCode(inviteCode))
        .set(basePayload)
        .await()
    }
    if (username.isNotBlank()) {
      db.collection("chatInvites")
        .document(NovaChatLinks.inviteDocIdForUsername(username))
        .set(basePayload)
        .await()
    }
  }

  suspend fun updateGroupOrChannelLinks(
    chatRoom: ChatRoom,
    newUsernameRaw: String,
    regenerateInviteCode: Boolean = false,
    publicRoom: Boolean = chatRoom.publicRoom,
  ): Result<ChatRoom> {
    val path = "chats/${chatRoom.id}"
    return try {
      val uid = requireUserId()
      require(chatRoom.parsedType == ChatType.GROUP || chatRoom.parsedType == ChatType.CHANNEL) {
        "Ссылки и юзернеймы доступны только для групп и каналов"
      }
      require(chatRoom.ownerId == uid) {
        "Изменять ссылку и юзернейм может только владелец"
      }

      val cleanNewUsername = NovaChatLinks.normalizeUsername(newUsernameRaw)
      val oldUsername = NovaChatLinks.normalizeUsername(chatRoom.username)
      if (cleanNewUsername.isNotEmpty()) {
        require(NovaChatLinks.isValidUsername(cleanNewUsername, allowEmpty = false)) {
          "Юзернейм должен содержать 3–32 символа (a-z, 0-9, _)"
        }
        if (cleanNewUsername != oldUsername) {
          val existingSnap = db.collection("chatInvites")
            .document(NovaChatLinks.inviteDocIdForUsername(cleanNewUsername))
            .get()
            .await()
          if (existingSnap.exists() && existingSnap.getString("chatId") != chatRoom.id) {
            throw IllegalArgumentException("Юзернейм @$cleanNewUsername уже занят")
          }
        }
      }

      val oldInviteCode = chatRoom.inviteCode.trim()
      val nextInviteCode = if (regenerateInviteCode || oldInviteCode.length < 6) {
        NovaChatLinks.generateInviteCode(14)
      } else {
        oldInviteCode
      }

      db.collection("chats").document(chatRoom.id).update(
        mapOf(
          "username" to cleanNewUsername,
          "inviteCode" to nextInviteCode,
          "publicRoom" to publicRoom,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()

      if (oldUsername.isNotEmpty() && oldUsername != cleanNewUsername) {
        runCatching {
          db.collection("chatInvites")
            .document(NovaChatLinks.inviteDocIdForUsername(oldUsername))
            .delete()
            .await()
        }
      }
      if (oldInviteCode.isNotEmpty() && oldInviteCode != nextInviteCode) {
        runCatching {
          db.collection("chatInvites")
            .document(NovaChatLinks.inviteDocIdForCode(oldInviteCode))
            .delete()
            .await()
        }
      }

      writeChatInviteLookups(
        chatId = chatRoom.id,
        chatType = chatRoom.parsedType,
        title = chatRoom.title,
        description = chatRoom.description,
        publicRoom = publicRoom,
        username = cleanNewUsername,
        inviteCode = nextInviteCode,
        ownerId = uid,
        avatarPreset = chatRoom.avatarPreset,
      )

      Result.success(
        chatRoom.copy(
          username = cleanNewUsername,
          inviteCode = nextInviteCode,
          publicRoom = publicRoom,
        ),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun resolveAndJoinChatByLinkOrUsername(rawInput: String): Result<ChatRoom> {
    var path = "chatInvites"
    return try {
      val uid = requireUserId()
      val trimmed = rawInput.trim()
      val parsed = NovaChatLinks.parseJoinTarget(trimmed)
        ?: if (NovaChatLinks.isValidUsername(trimmed, allowEmpty = false)) {
          ParsedJoinTarget.Username(NovaChatLinks.normalizeUsername(trimmed))
        } else {
          null
        }
      require(parsed != null) { "Укажите корректную ссылку https://notechat.me/... или @username" }

      val inviteKey = when (parsed) {
        is ParsedJoinTarget.InviteCode -> NovaChatLinks.inviteDocIdForCode(parsed.code)
        is ParsedJoinTarget.Username -> NovaChatLinks.inviteDocIdForUsername(parsed.username)
      }
      path = "chatInvites/$inviteKey"
      val inviteSnap = db.collection("chatInvites").document(inviteKey).get().await()
      if (!inviteSnap.exists() && parsed is ParsedJoinTarget.Username) {
        val userMatch = findDirectoryUserByUsername(parsed.username).getOrNull()
        if (userMatch != null) {
          val myProf = runCatching {
            db.collection("directory").document(uid).get().await()
              .toObject(DirectoryProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          }.getOrNull()
          return openOrCreateDirectChat(userMatch, myProf)
        }
      }
      require(inviteSnap.exists()) { "Чат, канал или пользователь по этой ссылке не найдены" }
      val chatId = inviteSnap.getString("chatId").orEmpty()
      require(chatId.isNotBlank()) { "Ссылка повреждена или устарела" }

      path = "chats/$chatId"
      db.collection("chats").document(chatId).update(
        mapOf(
          "memberUids" to FieldValue.arrayUnion(uid),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()

      val roomSnap = db.collection("chats").document(chatId).get().await()
      val room = roomSnap.toObject(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        ?: throw IllegalStateException("Не удалось загрузить комнату")
      Result.success(room)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, path)
      Result.failure(e)
    }
  }

  suspend fun joinPublicRoom(chatRoom: ChatRoom): Result<Unit> {
    val path = "chats/${chatRoom.id}"
    return try {
      val uid = requireUserId()
      if (uid in chatRoom.memberUids) return Result.success(Unit)
      db.collection("chats").document(chatRoom.id).update(
        mapOf(
          "memberUids" to FieldValue.arrayUnion(uid),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  private suspend fun filterEligibleGroupInvitees(
    inviterUid: String,
    candidateUids: List<String>,
  ): Pair<List<String>, List<String>> {
    val cleanTargets = candidateUids.filter { it.isNotBlank() && it != inviterUid }.distinct()
    if (cleanTargets.isEmpty()) return emptyList<String>() to emptyList()
    val profiles = fetchDirectoryProfilesByIds(cleanTargets)
    val needsContactCheck = profiles.values.any {
      it.parsedGroupInvitePolicy == com.example.data.model.PrivacyAudience.CONTACTS
    }
    val directPeers: Set<String> = if (needsContactCheck) {
      runCatching {
        db.collection("chats")
          .whereArrayContains("memberUids", inviterUid)
          .get()
          .await()
          .toObjects(ChatRoom::class.java)
          .filter { it.parsedType == ChatType.DIRECT }
          .flatMap { it.memberUids }
          .filter { it != inviterUid }
          .toSet()
      }.getOrDefault(emptySet())
    } else {
      emptySet()
    }
    val allowed = mutableListOf<String>()
    val blockedNames = mutableListOf<String>()
    cleanTargets.forEach { targetUid ->
      val p = profiles[targetUid]
      if (p == null || p.canBeAddedToGroupBy(isInviterContact = targetUid in directPeers)) {
        allowed.add(targetUid)
      } else {
        blockedNames.add(p.displayName.ifBlank { p.novaId.ifBlank { targetUid } })
      }
    }
    return allowed to blockedNames
  }

  suspend fun addMembersToGroup(
    chatRoom: ChatRoom,
    newMemberUids: List<String>,
  ): Result<ChatRoom> {
    val path = "chats/${chatRoom.id}"
    return try {
      val uid = requireUserId()
      require(chatRoom.parsedType == ChatType.GROUP) { "Добавление участников доступно только в группах" }
      val (allowedNew, blockedNames) = filterEligibleGroupInvitees(uid, newMemberUids)
      require(allowedNew.isNotEmpty()) {
        if (blockedNames.isNotEmpty()) {
          "${blockedNames.joinToString(", ")} ограничил(а) добавление в группы"
        } else {
          "Выберите новых участников"
        }
      }
      val mergedMembers = (chatRoom.memberUids + allowedNew)
        .filter { it.isNotBlank() }
        .distinct()
        .take(50)
      require(mergedMembers.size > chatRoom.memberUids.size) { "Выберите новых участников" }
      db.collection("chats").document(chatRoom.id).update(
        mapOf(
          "memberUids" to mergedMembers,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(chatRoom.copy(memberUids = mergedMembers))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun leaveGroup(
    chatRoom: ChatRoom,
    myProfile: DirectoryProfile?,
  ): Result<Unit> = leaveChatOrChannel(chatRoom, myProfile)

  suspend fun leaveChatOrChannel(
    chatRoom: ChatRoom,
    myProfile: DirectoryProfile?,
  ): Result<Unit> {
    val path = "chats/${chatRoom.id}"
    return try {
      val uid = requireUserId()
      val remaining = chatRoom.memberUids.filter { it != uid }.distinct()
      val docRef = db.collection("chats").document(chatRoom.id)
      if (remaining.isEmpty()) {
        if (chatRoom.ownerId == uid || chatRoom.parsedType == ChatType.DIRECT) {
          docRef.delete().await()
        } else {
          throw IllegalStateException("Невозможно удалить комнату: вы не владелец")
        }
      } else {
        if (chatRoom.parsedType == ChatType.GROUP) {
          val senderName = myProfile?.displayName?.ifBlank { myProfile.novaId } ?: "Участник"
          runCatching {
            sendEncryptedMessage(
              chatRoom = chatRoom,
              plaintext = "$senderName вышел(а) из группы",
              myProfile = myProfile,
              messageType = MessageType.SYSTEM,
              senderType = SenderType.SYSTEM,
            )
          }
        }
        val updateMap = if (chatRoom.ownerId == uid && (chatRoom.parsedType == ChatType.GROUP || chatRoom.parsedType == ChatType.CHANNEL)) {
          mapOf(
            "memberUids" to remaining,
            "ownerId" to remaining.first(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        } else {
          mapOf(
            "memberUids" to remaining,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        }
        docRef.update(updateMap).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun removeMemberFromGroup(
    chatRoom: ChatRoom,
    memberUidToRemove: String,
  ): Result<ChatRoom> {
    val path = "chats/${chatRoom.id}"
    return try {
      val uid = requireUserId()
      require(chatRoom.parsedType == ChatType.GROUP) { "Удаление участников доступно только в группах" }
      require(chatRoom.ownerId == uid) { "Только владелец группы может удалять участников" }
      require(memberUidToRemove.isNotBlank() && memberUidToRemove != uid) { "Нельзя удалить владельца группы" }
      val updatedMembers = chatRoom.memberUids.filter { it != memberUidToRemove }.distinct()
      require(updatedMembers.size < chatRoom.memberUids.size) { "Участник не найден в группе" }
      db.collection("chats").document(chatRoom.id).update(
        mapOf(
          "memberUids" to updatedMembers,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(chatRoom.copy(memberUids = updatedMembers))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteChatRoom(chatRoom: ChatRoom): Result<Unit> {
    val path = "chats/${chatRoom.id}"
    return try {
      val uid = requireUserId()
      val canDelete = chatRoom.ownerId == uid ||
        (chatRoom.parsedType == ChatType.DIRECT && uid in chatRoom.memberUids)
      require(canDelete) { "Удалить чат или канал может только владелец (или участник личного чата)" }

      // Best-effort cleanup of own messages in this room
      runCatching {
        val ownMsgs = db.collection("chats").document(chatRoom.id)
          .collection("messages")
          .whereEqualTo("authorUid", uid)
          .limit(50)
          .get()
          .await()
        ownMsgs.documents.forEach { doc -> runCatching { doc.reference.delete().await() } }
      }

      if (chatRoom.inviteCode.isNotBlank()) {
        runCatching {
          db.collection("chatInvites")
            .document(NovaChatLinks.inviteDocIdForCode(chatRoom.inviteCode))
            .delete()
            .await()
        }
      }
      val cleanUser = NovaChatLinks.normalizeUsername(chatRoom.username)
      if (cleanUser.isNotBlank()) {
        runCatching {
          db.collection("chatInvites")
            .document(NovaChatLinks.inviteDocIdForUsername(cleanUser))
            .delete()
            .await()
        }
      }
      db.collection("chats").document(chatRoom.id).delete().await()
      invalidateSearchCache(chatRoom.id)
      NovaLocalChatHistoryCache.removeChat(appContext, uid, chatRoom.id)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun fetchFirebaseStorageStickers(): List<RemoteStickerItem> {
    return withContext(Dispatchers.IO) {
      runCatching {
        val listResult = FirebaseStorage.getInstance().reference.child("stickers").listAll().await()
        listResult.items.take(36).mapNotNull { item ->
          runCatching {
            val url = item.downloadUrl.await().toString()
            RemoteStickerItem(
              id = "storage_${sanitizeId(item.name)}",
              label = item.name.substringBeforeLast('.').ifBlank { "Стикер" },
              imageUrl = url,
            )
          }.getOrNull()
        }
      }.getOrDefault(emptyList())
    }
  }

  private suspend fun ensureRoomMemberBeforeWrite(chatRoom: ChatRoom, uid: String): List<String> {
    if (uid in chatRoom.memberUids) return chatRoom.memberUids
    if (chatRoom.publicRoom) {
      joinPublicRoom(chatRoom)
    }
    return (chatRoom.memberUids + uid).distinct().take(50)
  }

  suspend fun uploadCustomStickerImage(uri: Uri): Result<Pair<String, String>> =
    withContext(NovaPerformanceOptimizer.mediaDispatcher) {
      runCatching {
        val rawBytes = appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
          ?: throw IllegalStateException("Не удалось открыть изображение для стикера")
        val original = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
          ?: throw IllegalStateException("Некорректный формат изображения")
        val maxDim = 256
        val scale = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
        val scaled = Bitmap.createScaledBitmap(
          original,
          (original.width * scale).toInt().coerceAtLeast(1),
          (original.height * scale).toInt().coerceAtLeast(1),
          true,
        )
        var quality = 82
        var compressed: ByteArray
        do {
          val out = ByteArrayOutputStream()
          scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
          compressed = out.toByteArray()
          quality -= 12
        } while (compressed.size > 160_000 && quality >= 36)

        val fbUid = auth.currentUser?.uid
        if (fbUid != null) {
          val remoteUrl = runCatching {
            val ref = FirebaseStorage.getInstance().reference
              .child("stickers_custom/$fbUid/stk_${System.currentTimeMillis()}.jpg")
            ref.putBytes(compressed).await()
            ref.downloadUrl.await().toString().take(2048)
          }.getOrNull()
          if (!remoteUrl.isNullOrBlank()) {
            return@runCatching remoteUrl to ""
          }
        }
        val b64 = Base64.encodeToString(compressed, Base64.NO_WRAP)
        "" to b64.take(480_000)
      }
    }

  suspend fun sendEncryptedMessage(
    chatRoom: ChatRoom,
    plaintext: String,
    myProfile: DirectoryProfile?,
    messageType: MessageType = if (chatRoom.parsedType == ChatType.CHANNEL) MessageType.POST else MessageType.TEXT,
    senderType: SenderType = SenderType.USER,
    senderNameOverride: String? = null,
    senderAvatarPresetOverride: String? = null,
    stickerId: String? = null,
    stickerMediaUrl: String? = null,
    stickerInlineBase64: String? = null,
    replyToMessageId: String = "",
    replyToSenderName: String = "",
    replyToPreview: String = "",
    forwardedFromName: String = "",
    sharedKeyBytes: ByteArray? = null,
    encrypt: Boolean = false,
    selfDestructSec: Int = 0,
  ): Result<Unit> {
    var path = "chats/${chatRoom.id}/messages"
    return try {
      val cleanText = plaintext.trim()
      val cleanStickerInline = stickerInlineBase64?.trim().orEmpty().take(480_000)
      require(
        cleanText.isNotEmpty() || !stickerId.isNullOrBlank() || cleanStickerInline.isNotEmpty(),
      ) { "Пустое сообщение" }
      val plainBody = cleanText.ifEmpty { "Стикер" }
      val cleanReplyId = replyToMessageId.trim().take(128)
      val cleanReplySender = replyToSenderName.trim().take(80)
      val cleanReplyPreview = replyToPreview.trim().take(240)
      val cleanForwardedFrom = forwardedFromName.trim().take(80)
      val effectiveDestructSec = if (chatRoom.parsedType == ChatType.DIRECT && selfDestructSec > 0) {
        selfDestructSec.coerceIn(1, 604_800)
      } else {
        0
      }
      val effectiveMediaUrl = stickerMediaUrl?.trim().orEmpty().ifBlank {
        if (cleanStickerInline.isNotEmpty()) "inline://sticker" else ""
      }

      if (chatRoom.id.startsWith("local_saved_")) {
        val localUid = myProfile?.userId?.takeIf { it.isNotBlank() } ?: chatRoom.ownerId
        val localEncrypted = if (encrypt) {
          E2eeCryptoManager.encryptMessage(plainBody, chatRoom.id, sharedKeyBytes)
        } else {
          null
        }
        val payloadText = localEncrypted?.ciphertextBase64 ?: plainBody
        val ivStr = localEncrypted?.ivBase64.orEmpty()
        NovaLocalOfflineStore.addMessage(
          appContext,
          localUid,
          ChatMessage(
            chatId = chatRoom.id,
            authorUid = localUid,
            senderId = localUid,
            senderName = (senderNameOverride ?: myProfile?.displayName ?: "Вы").take(80),
            senderNovaId = myProfile?.novaId.orEmpty(),
            senderType = senderType.name,
            messageType = messageType.name,
            ciphertext = payloadText.take(16000),
            iv = ivStr,
            stickerId = stickerId.orEmpty(),
            mediaUrl = effectiveMediaUrl,
            mediaInlineBase64 = cleanStickerInline,
            replyToMessageId = cleanReplyId,
            replyToSenderName = cleanReplySender,
            replyToPreview = cleanReplyPreview,
            forwardedFromName = cleanForwardedFrom,
            selfDestructSec = effectiveDestructSec,
            encrypted = encrypt,
            memberUids = listOf(localUid),
          ),
        )
        return Result.success(Unit)
      }

      val uid = requireUserId()
      val encrypted = if (encrypt) {
        E2eeCryptoManager.encryptMessage(
          plaintext = plainBody,
          chatId = chatRoom.id,
          keyBytes = sharedKeyBytes,
        )
      } else {
        null
      }
      val msgRef = db.collection("chats").document(chatRoom.id).collection("messages").document()
      path = msgRef.path

      val senderDisplayName = (senderNameOverride ?: myProfile?.displayName ?: "Notechat User").take(80)
      val members = ensureRoomMemberBeforeWrite(chatRoom, uid)

      val isImmediateReadRoom =
        chatRoom.parsedType == ChatType.AI ||
          (chatRoom.parsedType == ChatType.DIRECT && members.all { it == uid })
      val initialDestructAtMs = if (effectiveDestructSec > 0 && isImmediateReadRoom) {
        System.currentTimeMillis() + effectiveDestructSec * 1000L
      } else {
        0L
      }

      val payload = buildMap<String, Any> {
        put("chatId", chatRoom.id)
        put("authorUid", uid)
        put("senderId", if (senderType == SenderType.AI) "speak_ai" else uid)
        put("senderName", senderDisplayName)
        myProfile?.novaId?.takeIf { it.isNotBlank() && senderType == SenderType.USER }?.let {
          put("senderNovaId", it.take(32))
        }
        val senderAvatar = myProfile?.avatarUrl?.takeIf { it.isNotBlank() }
        if (senderType == SenderType.USER && senderAvatar != null) {
          put("senderAvatarUrl", senderAvatar.take(65536))
        }
        put("senderAvatarPreset", (senderAvatarPresetOverride ?: myProfile?.avatarPreset ?: "nova_cyan").take(64))
        put("senderType", senderType.name)
        put("messageType", messageType.name)
        put("ciphertext", (encrypted?.ciphertextBase64 ?: plainBody).take(16000))
        put("iv", (encrypted?.ivBase64 ?: "").take(128))
        stickerId?.takeIf { it.isNotBlank() }?.let { put("stickerId", it.take(64)) }
        effectiveMediaUrl.takeIf { it.isNotBlank() }?.let { put("mediaUrl", it.take(2048)) }
        if (cleanStickerInline.isNotEmpty()) put("mediaInlineBase64", cleanStickerInline)
        if (cleanReplyId.isNotBlank()) put("replyToMessageId", cleanReplyId)
        if (cleanReplySender.isNotBlank()) put("replyToSenderName", cleanReplySender)
        if (cleanReplyPreview.isNotBlank()) put("replyToPreview", cleanReplyPreview)
        if (cleanForwardedFrom.isNotBlank()) put("forwardedFromName", cleanForwardedFrom)
        put("edited", false)
        if (effectiveDestructSec > 0) {
          put("selfDestructSec", effectiveDestructSec)
          put("destructAtMillis", initialDestructAtMs)
        }
        put("encrypted", encrypt)
        put("memberUids", members)
        put("publicRoom", chatRoom.publicRoom)
        put("reactions", emptyMap<String, List<String>>())
        put("commentCount", 0L)
        put("deliveryStatus", if (isImmediateReadRoom) "READ" else "SENT")
        put("readBy", listOf(uid))
        if (isImmediateReadRoom) {
          put("deliveredAt", FieldValue.serverTimestamp())
          put("readAt", FieldValue.serverTimestamp())
        }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      msgRef.set(payload).await()
      invalidateSearchCache(chatRoom.id)

      val preview = when {
        effectiveDestructSec > 0 ->
          "⏱ Самоуничтожение (${NovaSelfDestructFormatter.formatDuration(effectiveDestructSec)})"
        !stickerId.isNullOrBlank() || cleanStickerInline.isNotEmpty() ->
          NovaStickerPackShareCodec.formatPreview(stickerId, plainBody)
        else -> cleanText
      }.take(120)

      if (uid in members) {
        runCatching {
          db.collection("chats").document(chatRoom.id).update(
            mapOf(
              "lastMessagePreview" to preview,
              "lastMessageSenderName" to senderDisplayName,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          ).await()
        }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun sendPollMessage(
    chatRoom: ChatRoom,
    question: String,
    options: List<String>,
    allowMultiple: Boolean,
    myProfile: DirectoryProfile?,
    sharedKeyBytes: ByteArray? = null,
    encrypt: Boolean = false,
    forwardedFromName: String = "",
    isAnonymous: Boolean = false,
    quizCorrectIndex: Int = -1,
    quizExplanation: String = "",
    selfDestructSec: Int = 0,
  ): Result<Unit> {
    var path = "chats/${chatRoom.id}/messages"
    return try {
      val cleanQuestion = question.trim().take(240)
      val cleanOptions = options.map { it.trim().take(80) }.filter { it.isNotEmpty() }.distinct().take(10)
      require(cleanQuestion.isNotEmpty()) { "Введите вопрос опроса" }
      require(cleanOptions.size >= 2) { "Добавьте минимум 2 варианта ответа" }
      val safeQuizIdx = if (!allowMultiple && quizCorrectIndex in cleanOptions.indices) quizCorrectIndex else -1
      val safeExplanation = if (safeQuizIdx >= 0) quizExplanation.trim().take(160) else ""
      val pollMeta = PollMeta(
        isAnonymous = isAnonymous,
        quizCorrectIndex = safeQuizIdx,
        quizExplanation = safeExplanation,
        isClosed = false,
      )
      val summaryPlain = NovaPollMetadataCodec.encode(cleanQuestion, pollMeta)
      val cleanForwardedFrom = forwardedFromName.trim().take(80)
      val effectiveDestructSec = if (chatRoom.parsedType == ChatType.DIRECT && selfDestructSec > 0) {
        selfDestructSec.coerceIn(1, 604_800)
      } else {
        0
      }

      if (chatRoom.id.startsWith("local_saved_")) {
        val localUid = myProfile?.userId?.takeIf { it.isNotBlank() } ?: chatRoom.ownerId
        NovaLocalOfflineStore.addMessage(
          appContext,
          localUid,
          ChatMessage(
            chatId = chatRoom.id,
            authorUid = localUid,
            senderId = localUid,
            senderName = (myProfile?.displayName ?: "Вы").take(80),
            senderNovaId = myProfile?.novaId.orEmpty(),
            senderType = SenderType.USER.name,
            messageType = MessageType.POLL.name,
            ciphertext = summaryPlain,
            iv = "",
            pollQuestion = cleanQuestion,
            pollOptions = cleanOptions,
            pollMultipleChoice = allowMultiple,
            forwardedFromName = cleanForwardedFrom,
            selfDestructSec = effectiveDestructSec,
            encrypted = false,
            memberUids = listOf(localUid),
          ),
        )
        return Result.success(Unit)
      }

      val uid = requireUserId()
      val encrypted = if (encrypt) {
        E2eeCryptoManager.encryptMessage(
          plaintext = summaryPlain,
          chatId = chatRoom.id,
          keyBytes = sharedKeyBytes,
        )
      } else {
        null
      }
      val msgRef = db.collection("chats").document(chatRoom.id).collection("messages").document()
      path = msgRef.path

      val senderDisplayName = (myProfile?.displayName ?: "Notechat User").take(80)
      val members = ensureRoomMemberBeforeWrite(chatRoom, uid)

      val isImmediateReadRoom =
        chatRoom.parsedType == ChatType.AI ||
          (chatRoom.parsedType == ChatType.DIRECT && members.all { it == uid })
      val initialDestructAtMs = if (effectiveDestructSec > 0 && isImmediateReadRoom) {
        System.currentTimeMillis() + effectiveDestructSec * 1000L
      } else {
        0L
      }

      val payload = buildMap<String, Any> {
        put("chatId", chatRoom.id)
        put("authorUid", uid)
        put("senderId", uid)
        put("senderName", senderDisplayName)
        myProfile?.novaId?.takeIf { it.isNotBlank() }?.let { put("senderNovaId", it.take(32)) }
        val senderAvatar = myProfile?.avatarUrl?.takeIf { it.isNotBlank() }
        if (senderAvatar != null) {
          put("senderAvatarUrl", senderAvatar.take(65536))
        }
        put("senderAvatarPreset", (myProfile?.avatarPreset ?: "nova_cyan").take(64))
        put("senderType", SenderType.USER.name)
        put("messageType", MessageType.POLL.name)
        put("ciphertext", (encrypted?.ciphertextBase64 ?: summaryPlain).take(16000))
        put("iv", (encrypted?.ivBase64 ?: "").take(128))
        put("pollQuestion", cleanQuestion)
        put("pollOptions", cleanOptions)
        put("pollVotes", emptyMap<String, List<String>>())
        put("pollMultipleChoice", allowMultiple)
        if (cleanForwardedFrom.isNotBlank()) put("forwardedFromName", cleanForwardedFrom)
        put("edited", false)
        if (effectiveDestructSec > 0) {
          put("selfDestructSec", effectiveDestructSec)
          put("destructAtMillis", initialDestructAtMs)
        }
        put("encrypted", encrypt)
        put("memberUids", members)
        put("publicRoom", chatRoom.publicRoom)
        put("reactions", emptyMap<String, List<String>>())
        put("commentCount", 0L)
        put("deliveryStatus", if (isImmediateReadRoom) "READ" else "SENT")
        put("readBy", listOf(uid))
        if (isImmediateReadRoom) {
          put("deliveredAt", FieldValue.serverTimestamp())
          put("readAt", FieldValue.serverTimestamp())
        }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      msgRef.set(payload).await()
      invalidateSearchCache(chatRoom.id)

      if (uid in members) {
        runCatching {
          val preview = if (effectiveDestructSec > 0) {
            "⏱ Опрос (${NovaSelfDestructFormatter.formatDuration(effectiveDestructSec)})"
          } else {
            "📊 $cleanQuestion".take(120)
          }
          db.collection("chats").document(chatRoom.id).update(
            mapOf(
              "lastMessagePreview" to preview,
              "lastMessageSenderName" to senderDisplayName,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          ).await()
        }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  fun observeChatGames(chatRoom: ChatRoom, uid: String): Flow<List<ChatGameSession>> {
    if (chatRoom.id.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
    if (chatRoom.id.startsWith("local_saved_")) {
      return NovaLocalOfflineStore.observeLocalGames(appContext, chatRoom.id)
    }
    if (uid.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
    val base = db.collection("chats").document(chatRoom.id).collection("games")
    val query = if (chatRoom.publicRoom) {
      base.whereEqualTo("publicRoom", true)
    } else {
      base.whereArrayContains("memberUids", uid)
    }
    return query
      .orderBy("updatedAt", Query.Direction.DESCENDING)
      .limit(50L)
      .snapshots(MetadataChanges.EXCLUDE)
      .map { snap ->
        snap.toObjects(ChatGameSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
      .catch { err ->
        val path = "chats/${chatRoom.id}/games"
        handleFirestoreError(err, OperationType.LIST, path)
        emit(emptyList())
      }
  }

  suspend fun createChatGameAndMessage(
    chatRoom: ChatRoom,
    gameType: ChatGameType,
    initialBoardState: String,
    myProfile: DirectoryProfile?,
    targetScoreTitle: String = "",
    initialPlayerMoves: Map<String, String> = emptyMap(),
    initialPlayerScores: Map<String, Long> = emptyMap(),
    statusOverride: ChatGameStatus? = null,
  ): Result<ChatGameSession> {
    var path = "chats/${chatRoom.id}/games"
    return try {
      val cleanTitle = targetScoreTitle.trim().take(80)
      val senderName = (myProfile?.displayName ?: "Игрок").ifBlank { "Игрок" }.take(80)
      val gameStatus = statusOverride ?: if (gameType == ChatGameType.SCORE_CHALLENGE) {
        ChatGameStatus.ACTIVE
      } else {
        ChatGameStatus.WAITING
      }
      val previewText = when (gameType) {
        ChatGameType.SCORE_CHALLENGE ->
          "🏆 ${cleanTitle.ifBlank { "Рекорд мини-игры" }}"
        else -> "🎮 ${gameType.labelRu}"
      }

      if (chatRoom.id.startsWith("local_saved_")) {
        val localUid = myProfile?.userId?.takeIf { it.isNotBlank() } ?: chatRoom.ownerId
        val gameId = "lgame_${java.util.UUID.randomUUID().toString().take(10)}"
        val nowTs = Timestamp.now()
        val localSession = ChatGameSession(
          id = gameId,
          chatId = chatRoom.id,
          gameType = gameType.name,
          status = gameStatus.name,
          creatorUid = localUid,
          creatorName = senderName,
          memberUids = listOf(localUid),
          publicRoom = false,
          turnUid = localUid,
          boardState = initialBoardState.take(128),
          playerMoves = initialPlayerMoves,
          playerScores = initialPlayerScores,
          targetScoreTitle = cleanTitle,
          roundNumber = 1,
          createdAt = nowTs,
          updatedAt = nowTs,
        )
        NovaLocalOfflineStore.upsertLocalGame(appContext, chatRoom.id, localSession)
        NovaLocalOfflineStore.addMessage(
          appContext,
          localUid,
          ChatMessage(
            chatId = chatRoom.id,
            authorUid = localUid,
            senderId = localUid,
            senderName = senderName,
            senderNovaId = myProfile?.novaId.orEmpty(),
            senderType = SenderType.USER.name,
            messageType = MessageType.GAME.name,
            ciphertext = previewText,
            iv = "",
            gameId = gameId,
            encrypted = false,
            memberUids = listOf(localUid),
          ),
        )
        return Result.success(localSession)
      }

      val uid = requireUserId()
      val members = ensureRoomMemberBeforeWrite(chatRoom, uid)
      val gameRef = db.collection("chats").document(chatRoom.id).collection("games").document()
      path = gameRef.path
      val gamePayload = buildMap<String, Any> {
        put("chatId", chatRoom.id)
        put("gameType", gameType.name)
        put("status", gameStatus.name)
        put("creatorUid", uid)
        put("creatorName", senderName)
        put("opponentUid", "")
        put("opponentName", "")
        put("memberUids", members)
        put("publicRoom", chatRoom.publicRoom)
        put("turnUid", uid)
        put("boardState", initialBoardState.take(128))
        put("playerMoves", initialPlayerMoves)
        put("playerScores", initialPlayerScores)
        if (cleanTitle.isNotBlank()) put("targetScoreTitle", cleanTitle)
        put("roundNumber", 1)
        put("winnerUid", "")
        put("resultNote", "")
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      gameRef.set(gamePayload).await()

      val msgRef = db.collection("chats").document(chatRoom.id).collection("messages").document()
      path = msgRef.path
      val msgPayload = buildMap<String, Any> {
        put("chatId", chatRoom.id)
        put("authorUid", uid)
        put("senderId", uid)
        put("senderName", senderName)
        myProfile?.novaId?.takeIf { it.isNotBlank() }?.let { put("senderNovaId", it.take(32)) }
        val senderAvatar = myProfile?.avatarUrl?.takeIf { it.isNotBlank() }
        if (senderAvatar != null) {
          put("senderAvatarUrl", senderAvatar.take(65536))
        }
        put("senderAvatarPreset", (myProfile?.avatarPreset ?: "nova_cyan").take(64))
        put("senderType", SenderType.USER.name)
        put("messageType", MessageType.GAME.name)
        put("ciphertext", previewText.take(240))
        put("iv", "")
        put("gameId", gameRef.id)
        put("edited", false)
        put("encrypted", false)
        put("memberUids", members)
        put("publicRoom", chatRoom.publicRoom)
        put("reactions", emptyMap<String, List<String>>())
        put("commentCount", 0L)
        put("deliveryStatus", if (chatRoom.parsedType == ChatType.AI) "READ" else "SENT")
        put("readBy", listOf(uid))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      msgRef.set(msgPayload).await()
      invalidateSearchCache(chatRoom.id)

      if (uid in members) {
        runCatching {
          db.collection("chats").document(chatRoom.id).update(
            mapOf(
              "lastMessagePreview" to previewText.take(120),
              "lastMessageSenderName" to senderName,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          ).await()
        }
      }

      val createdSession = ChatGameSession(
        id = gameRef.id,
        chatId = chatRoom.id,
        gameType = gameType.name,
        status = gameStatus.name,
        creatorUid = uid,
        creatorName = senderName,
        memberUids = members,
        publicRoom = chatRoom.publicRoom,
        turnUid = uid,
        boardState = initialBoardState.take(128),
        playerMoves = initialPlayerMoves,
        playerScores = initialPlayerScores,
        targetScoreTitle = cleanTitle,
        roundNumber = 1,
      )
      Result.success(createdSession)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun joinChatGameSession(
    chatRoom: ChatRoom,
    game: ChatGameSession,
    myProfile: DirectoryProfile?,
  ): Result<ChatGameSession> {
    val path = "chats/${chatRoom.id}/games/${game.id}"
    return try {
      val uid = if (chatRoom.id.startsWith("local_saved_")) {
        myProfile?.userId?.takeIf { it.isNotBlank() } ?: chatRoom.ownerId
      } else {
        requireUserId()
      }
      if (game.creatorUid == uid) return Result.success(game)
      if (game.opponentUid.isNotBlank() && game.opponentUid != uid) {
        return Result.failure(IllegalStateException("В игре уже участвуют два игрока"))
      }
      val oppName = (myProfile?.displayName ?: "Игрок 2").ifBlank { "Игрок 2" }.take(80)
      val nextTurn = if (game.turnUid.isBlank() || game.turnUid == game.creatorUid) uid else game.turnUid
      val updated = game.copy(
        opponentUid = uid,
        opponentName = oppName,
        status = ChatGameStatus.ACTIVE.name,
        turnUid = nextTurn,
      )
      if (chatRoom.id.startsWith("local_saved_")) {
        NovaLocalOfflineStore.upsertLocalGame(appContext, chatRoom.id, updated)
        return Result.success(updated)
      }
      db.collection("chats").document(chatRoom.id)
        .collection("games").document(game.id)
        .update(
          mapOf(
            "opponentUid" to uid,
            "opponentName" to oppName,
            "status" to ChatGameStatus.ACTIVE.name,
            "turnUid" to nextTurn,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      Result.success(updated)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateChatGameSession(
    chatRoom: ChatRoom,
    gameId: String,
    updates: Map<String, Any>,
    localSession: ChatGameSession? = null,
  ): Result<Unit> {
    val path = "chats/${chatRoom.id}/games/$gameId"
    return try {
      if (chatRoom.id.startsWith("local_saved_")) {
        localSession?.let { NovaLocalOfflineStore.upsertLocalGame(appContext, chatRoom.id, it) }
        return Result.success(Unit)
      }
      val payload = updates.toMutableMap().apply {
        put("updatedAt", FieldValue.serverTimestamp())
      }
      db.collection("chats").document(chatRoom.id)
        .collection("games").document(gameId)
        .update(payload)
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun voteInPoll(
    chatRoom: ChatRoom,
    message: ChatMessage,
    optionIndex: Int,
    decryptedMetaText: String = "",
  ): Result<Unit> {
    if (message.id.isBlank()) {
      return Result.failure(IllegalArgumentException("Опрос ещё не сохранён"))
    }
    val meta = NovaPollMetadataCodec.decode(
      decryptedMetaText.ifBlank { if (!message.encrypted) message.ciphertext else "" },
    )
    if (meta.isClosed) {
      return Result.failure(IllegalStateException("Опрос уже завершён"))
    }
    val effectiveUid = if (chatRoom.id.startsWith("local_saved_") || auth.currentUser == null) {
      auth.currentUser?.uid ?: chatRoom.ownerId
    } else {
      auth.currentUser?.uid ?: ""
    }
    if (meta.isQuiz && NovaPollLogic.hasUserVoted(message.pollVotes, effectiveUid)) {
      return Result.failure(IllegalStateException("В викторине нельзя изменить ответ"))
    }
    if (chatRoom.id.startsWith("local_saved_") || auth.currentUser == null) {
      NovaLocalOfflineStore.votePoll(appContext, effectiveUid, message.id, optionIndex)
      invalidateSearchCache(chatRoom.id)
      return Result.success(Unit)
    }
    val path = "chats/${chatRoom.id}/messages/${message.id}"
    return try {
      val uid = requireUserId()
      val msgRef = db.collection("chats").document(chatRoom.id)
        .collection("messages").document(message.id)

      try {
        db.runTransaction { tx ->
          val snap = tx.get(msgRef)
          val liveCipher = snap.getString("ciphertext").orEmpty()
          val liveEncrypted = snap.getBoolean("encrypted") ?: message.encrypted
          val liveMeta = NovaPollMetadataCodec.decode(
            if (!liveEncrypted && liveCipher.isNotBlank()) liveCipher else decryptedMetaText,
          )
          if (liveMeta.isClosed) {
            throw IllegalStateException("Опрос уже завершён")
          }
          @Suppress("UNCHECKED_CAST")
          val rawVotes = (snap.get("pollVotes") as? Map<String, Any?>).orEmpty()
          val currentVotes = LinkedHashMap<String, List<String>>()
          rawVotes.forEach { (k, v) ->
            val list = (v as? List<*>)?.mapNotNull { it as? String }?.distinct().orEmpty()
            if (list.isNotEmpty()) currentVotes[k] = list
          }
          if (liveMeta.isQuiz && NovaPollLogic.hasUserVoted(currentVotes, uid)) {
            throw IllegalStateException("В викторине нельзя изменить ответ")
          }
          val liveMulti = snap.getBoolean("pollMultipleChoice") ?: message.pollMultipleChoice
          val liveOptionCount = (snap.get("pollOptions") as? List<*>)?.size ?: message.pollOptions.size
          val bounded = NovaPollLogic.computeUpdatedPollVotes(
            currentVotes = currentVotes,
            uid = uid,
            optionIndex = optionIndex,
            allowMultiple = liveMulti,
            optionCount = liveOptionCount,
          )
          tx.update(
            msgRef,
            mapOf(
              "pollVotes" to bounded,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }.await()
      } catch (txError: FirebaseFirestoreException) {
        if (txError.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
          txError.code == FirebaseFirestoreException.Code.ABORTED
        ) {
          val fallbackVotes = NovaPollLogic.computeUpdatedPollVotes(
            currentVotes = message.pollVotes,
            uid = uid,
            optionIndex = optionIndex,
            allowMultiple = message.pollMultipleChoice,
            optionCount = message.pollOptions.size,
          )
          msgRef.update(
            mapOf(
              "pollVotes" to fallbackVotes,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          ).await()
        } else {
          throw txError
        }
      }
      invalidateSearchCache(chatRoom.id)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun retractPollVote(
    chatRoom: ChatRoom,
    message: ChatMessage,
    decryptedMetaText: String = "",
  ): Result<Unit> {
    if (message.id.isBlank()) {
      return Result.failure(IllegalArgumentException("Опрос ещё не сохранён"))
    }
    val meta = NovaPollMetadataCodec.decode(
      decryptedMetaText.ifBlank { if (!message.encrypted) message.ciphertext else "" },
    )
    if (meta.isClosed) {
      return Result.failure(IllegalStateException("Опрос уже завершён"))
    }
    if (meta.isQuiz) {
      return Result.failure(IllegalStateException("В викторине нельзя отменить голос"))
    }
    if (chatRoom.id.startsWith("local_saved_") || auth.currentUser == null) {
      val localUid = auth.currentUser?.uid ?: chatRoom.ownerId
      NovaLocalOfflineStore.retractPollVote(appContext, localUid, message.id)
      invalidateSearchCache(chatRoom.id)
      return Result.success(Unit)
    }
    val path = "chats/${chatRoom.id}/messages/${message.id}"
    return try {
      val uid = requireUserId()
      val msgRef = db.collection("chats").document(chatRoom.id)
        .collection("messages").document(message.id)

      try {
        db.runTransaction { tx ->
          val snap = tx.get(msgRef)
          @Suppress("UNCHECKED_CAST")
          val rawVotes = (snap.get("pollVotes") as? Map<String, Any?>).orEmpty()
          val currentVotes = LinkedHashMap<String, List<String>>()
          rawVotes.forEach { (k, v) ->
            val list = (v as? List<*>)?.mapNotNull { it as? String }?.distinct().orEmpty()
            if (list.isNotEmpty()) currentVotes[k] = list
          }
          val retracted = NovaPollLogic.retractAllVotes(currentVotes, uid)
          tx.update(
            msgRef,
            mapOf(
              "pollVotes" to retracted,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }.await()
      } catch (txError: FirebaseFirestoreException) {
        if (txError.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
          txError.code == FirebaseFirestoreException.Code.ABORTED
        ) {
          val fallbackVotes = NovaPollLogic.retractAllVotes(message.pollVotes, uid)
          msgRef.update(
            mapOf(
              "pollVotes" to fallbackVotes,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          ).await()
        } else {
          throw txError
        }
      }
      invalidateSearchCache(chatRoom.id)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun setPollClosed(
    chatRoom: ChatRoom,
    message: ChatMessage,
    currentDecryptedText: String,
    closed: Boolean,
    sharedKeyBytes: ByteArray? = null,
    encrypt: Boolean = false,
  ): Result<Unit> {
    if (message.id.isBlank()) {
      return Result.failure(IllegalArgumentException("Опрос ещё не сохранён"))
    }
    val updatedPlainMeta = NovaPollMetadataCodec.withClosed(
      rawText = currentDecryptedText.ifBlank { if (!message.encrypted) message.ciphertext else "" },
      fallbackQuestion = message.pollQuestion,
      closed = closed,
    )
    return editMessage(
      chatRoom = chatRoom,
      message = message,
      newPlaintext = updatedPlainMeta,
      sharedKeyBytes = sharedKeyBytes,
      encrypt = encrypt,
    )
  }

  suspend fun pinMessage(
    chatRoom: ChatRoom,
    message: ChatMessage,
    previewText: String,
  ): Result<ChatRoom> {
    val path = "chats/${chatRoom.id}"
    return try {
      requireUserId()
      val cleanPreview = previewText.trim().ifBlank { "Сообщение" }.take(240)
      val sender = message.senderName.ifBlank { "Notechat" }.take(80)
      db.collection("chats").document(chatRoom.id).update(
        mapOf(
          "pinnedMessageId" to message.id.take(128),
          "pinnedMessagePreview" to cleanPreview,
          "pinnedSenderName" to sender,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(
        chatRoom.copy(
          pinnedMessageId = message.id,
          pinnedMessagePreview = cleanPreview,
          pinnedSenderName = sender,
        ),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun unpinMessage(chatRoom: ChatRoom): Result<ChatRoom> {
    val path = "chats/${chatRoom.id}"
    return try {
      requireUserId()
      db.collection("chats").document(chatRoom.id).update(
        mapOf(
          "pinnedMessageId" to "",
          "pinnedMessagePreview" to "",
          "pinnedSenderName" to "",
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(
        chatRoom.copy(
          pinnedMessageId = "",
          pinnedMessagePreview = "",
          pinnedSenderName = "",
        ),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteMessage(
    chatRoom: ChatRoom,
    message: ChatMessage,
  ): Result<ChatRoom> {
    val msgId = message.id
    if (msgId.isBlank()) return Result.failure(IllegalArgumentException("Некорректный ID сообщения"))
    if (chatRoom.id.startsWith("local_saved_")) {
      NovaSecureWipeEngine.scrubDeletedMessages(appContext, chatRoom.ownerId, chatRoom.id, listOf(msgId))
      return Result.success(chatRoom)
    }
    val path = "chats/${chatRoom.id}/messages/$msgId"
    return try {
      val uid = requireUserId()
      db.collection("chats").document(chatRoom.id)
        .collection("messages").document(msgId)
        .delete()
        .await()
      invalidateSearchCache(chatRoom.id)
      NovaSecureWipeEngine.scrubDeletedMessages(appContext, uid, chatRoom.id, listOf(msgId))

      val wasPinned = chatRoom.pinnedMessageId == msgId
      val roomUpdates = buildMap<String, Any> {
        put("lastMessagePreview", "Сообщение удалено")
        put("lastMessageSenderName", message.senderName.ifBlank { "Notechat" }.take(80))
        if (wasPinned) {
          put("pinnedMessageId", "")
          put("pinnedMessagePreview", "")
          put("pinnedSenderName", "")
        }
        put("updatedAt", FieldValue.serverTimestamp())
      }
      runCatching {
        db.collection("chats").document(chatRoom.id).update(roomUpdates).await()
      }

      val updatedRoom = if (wasPinned) {
        chatRoom.copy(
          lastMessagePreview = "Сообщение удалено",
          pinnedMessageId = "",
          pinnedMessagePreview = "",
          pinnedSenderName = "",
        )
      } else {
        chatRoom.copy(lastMessagePreview = "Сообщение удалено")
      }
      Result.success(updatedRoom)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun editMessage(
    chatRoom: ChatRoom,
    message: ChatMessage,
    newPlaintext: String,
    sharedKeyBytes: ByteArray? = null,
    encrypt: Boolean = false,
  ): Result<Unit> {
    val cleanText = newPlaintext.trim()
    if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Сообщение не может быть пустым"))
    if (message.id.isBlank()) return Result.failure(IllegalArgumentException("Некорректный ID сообщения"))
    if (chatRoom.id.startsWith("local_saved_")) {
      val enc = if (encrypt) E2eeCryptoManager.encryptMessage(cleanText, chatRoom.id, sharedKeyBytes) else null
      NovaLocalOfflineStore.editMessage(
        context = appContext,
        uid = chatRoom.ownerId,
        messageId = message.id,
        newCiphertext = enc?.ciphertextBase64 ?: cleanText,
        newIv = enc?.ivBase64.orEmpty(),
        encrypted = encrypt,
      )
      invalidateSearchCache(chatRoom.id)
      return Result.success(Unit)
    }
    val path = "chats/${chatRoom.id}/messages/${message.id}"
    return try {
      requireUserId()
      val useEncrypt = message.encrypted || encrypt
      val enc = if (useEncrypt) {
        E2eeCryptoManager.encryptMessage(cleanText, chatRoom.id, sharedKeyBytes)
      } else {
        null
      }
      db.collection("chats").document(chatRoom.id)
        .collection("messages").document(message.id)
        .update(
          mapOf(
            "ciphertext" to (enc?.ciphertextBase64 ?: cleanText).take(16000),
            "iv" to (enc?.ivBase64 ?: "").take(128),
            "edited" to true,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      invalidateSearchCache(chatRoom.id)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun forwardMessageToRoom(
    sourceRoom: ChatRoom,
    targetRoom: ChatRoom,
    sourceMessage: ChatMessage,
    sourceText: String,
    myProfile: DirectoryProfile?,
    sourceSharedKeyBytes: ByteArray? = null,
    targetSharedKeyBytes: ByteArray? = null,
    encrypt: Boolean = false,
  ): Result<Unit> {
    val forwardFrom = sourceMessage.forwardedFromName.ifBlank {
      sourceMessage.senderName.ifBlank { "Notechat" }
    }.trim().take(80)
    val srcKind = MessageType.fromRaw(sourceMessage.messageType)

    // For media attachments (photo/video/circle/file/voice), resolve/decrypt and re-send with target room key
    val isMediaKind = srcKind in listOf(
      MessageType.IMAGE,
      MessageType.VIDEO,
      MessageType.VIDEO_NOTE,
      MessageType.FILE,
      MessageType.VOICE,
    )
    if (isMediaKind) {
      if (srcKind == MessageType.VOICE) {
        val bytes = fetchAndDecryptVoiceAudio(sourceRoom, sourceMessage, sourceSharedKeyBytes)
          .getOrElse { return Result.failure(it) }
        return sendEncryptedVoiceMessage(
          chatRoom = targetRoom,
          audioBytes = bytes,
          durationMs = sourceMessage.mediaDurationMs,
          waveform = sourceMessage.mediaWaveform,
          myProfile = myProfile,
          sharedKeyBytes = targetSharedKeyBytes,
          encrypt = encrypt,
          forwardedFromName = forwardFrom,
        )
      }
      val localFile = fetchAndDecryptMediaToFile(sourceRoom, sourceMessage, sourceSharedKeyBytes)
        .getOrElse { return Result.failure(it) }
      return sendEncryptedMediaMessage(
        chatRoom = targetRoom,
        uri = android.net.Uri.fromFile(localFile),
        kind = srcKind,
        caption = sourceText,
        myProfile = myProfile,
        sharedKeyBytes = targetSharedKeyBytes,
        encrypt = encrypt,
        forwardedFromName = forwardFrom,
      )
    }

    if (srcKind == MessageType.POLL && sourceMessage.pollOptions.size >= 2) {
      val pollMeta = NovaPollMetadataCodec.decode(sourceText)
      return sendPollMessage(
        chatRoom = targetRoom,
        question = sourceMessage.pollQuestion.ifBlank { NovaPollMetadataCodec.displayQuestion(sourceText, "") },
        options = sourceMessage.pollOptions,
        allowMultiple = sourceMessage.pollMultipleChoice,
        myProfile = myProfile,
        sharedKeyBytes = targetSharedKeyBytes,
        encrypt = encrypt,
        forwardedFromName = forwardFrom,
        isAnonymous = pollMeta.isAnonymous,
        quizCorrectIndex = pollMeta.quizCorrectIndex,
        quizExplanation = pollMeta.quizExplanation,
      )
    }

    val targetType = when {
      srcKind == MessageType.STICKER -> MessageType.STICKER
      targetRoom.parsedType == ChatType.CHANNEL && srcKind == MessageType.TEXT -> MessageType.POST
      srcKind == MessageType.POST -> MessageType.TEXT
      else -> MessageType.TEXT
    }
    return sendEncryptedMessage(
      chatRoom = targetRoom,
      plaintext = sourceText.ifBlank { sourceMessage.pollQuestion.ifBlank { "Сообщение" } },
      myProfile = myProfile,
      messageType = targetType,
      stickerId = sourceMessage.stickerId.takeIf { it.isNotBlank() },
      stickerMediaUrl = sourceMessage.mediaUrl.takeIf { srcKind == MessageType.STICKER && it.isNotBlank() },
      forwardedFromName = forwardFrom,
      sharedKeyBytes = targetSharedKeyBytes,
      encrypt = encrypt,
    )
  }

  suspend fun sendEncryptedVoiceMessage(
    chatRoom: ChatRoom,
    audioBytes: ByteArray,
    durationMs: Long,
    waveform: List<Int>,
    myProfile: DirectoryProfile?,
    sharedKeyBytes: ByteArray? = null,
    encrypt: Boolean = false,
    forwardedFromName: String = "",
    selfDestructSec: Int = 0,
  ): Result<Unit> {
    var path = "chats/${chatRoom.id}/messages"
    return try {
      require(audioBytes.isNotEmpty()) { "Пустая голосовая запись" }
      val formattedDur = com.example.audio.VoicePlayerManager.formatDuration(durationMs)
      val captionText = "Голосовое сообщение ($formattedDur)"
      val cleanForwardedFrom = forwardedFromName.trim().take(80)
      val effectiveDestructSec = if (chatRoom.parsedType == ChatType.DIRECT && selfDestructSec > 0) {
        selfDestructSec.coerceIn(1, 604_800)
      } else {
        0
      }

      if (chatRoom.id.startsWith("local_saved_")) {
        val localUid = myProfile?.userId?.takeIf { it.isNotBlank() } ?: chatRoom.ownerId
        val b64 = Base64.encodeToString(audioBytes, Base64.NO_WRAP)
        require(b64.length <= 500_000) { "Запись слишком длинная для локального хранилища" }
        NovaLocalOfflineStore.addMessage(
          appContext,
          localUid,
          ChatMessage(
            chatId = chatRoom.id,
            authorUid = localUid,
            senderId = localUid,
            senderName = (myProfile?.displayName ?: "Вы").take(80),
            senderNovaId = myProfile?.novaId.orEmpty(),
            senderType = SenderType.USER.name,
            messageType = MessageType.VOICE.name,
            ciphertext = captionText,
            iv = "",
            mediaUrl = "inline://raw",
            mediaIv = "",
            mediaDurationMs = durationMs.coerceIn(0L, 600_000L),
            mediaSizeBytes = audioBytes.size.toLong(),
            mediaWaveform = waveform.take(64),
            mediaInlineBase64 = b64,
            forwardedFromName = cleanForwardedFrom,
            selfDestructSec = effectiveDestructSec,
            encrypted = false,
            memberUids = listOf(localUid),
          ),
        )
        return Result.success(Unit)
      }

      val uid = requireUserId()
      val msgRef = db.collection("chats").document(chatRoom.id).collection("messages").document()
      path = msgRef.path
      val msgId = msgRef.id

      val encryptedAudio = if (encrypt) {
        withContext(Dispatchers.Default) {
          E2eeCryptoManager.encryptBytes(
            plainBytes = audioBytes,
            chatId = chatRoom.id,
            keyBytes = sharedKeyBytes,
          )
        }
      } else {
        null
      }
      val uploadBytes = encryptedAudio?.ciphertextBytes ?: audioBytes

      var mediaUrl = ""
      var inlineBase64 = ""
      try {
        val ext = if (encrypt) "enc" else "m4a"
        val storageRef = FirebaseStorage.getInstance()
          .reference
          .child("voice_messages/${chatRoom.id}/$msgId.$ext")
        storageRef.putBytes(uploadBytes).await()
        mediaUrl = storageRef.downloadUrl.await().toString().take(2048)
      } catch (storageEx: Exception) {
        Log.w(TAG, "Firebase Storage unavailable for voice upload; using inline fallback", storageEx)
        val b64 = Base64.encodeToString(uploadBytes, Base64.NO_WRAP)
        if (b64.length <= 500_000) {
          inlineBase64 = b64
          mediaUrl = if (encrypt) "inline://e2ee" else "inline://raw"
        } else {
          throw IllegalStateException("Запись слишком длинная для оффлайн-отправки без Storage")
        }
      }

      val encryptedCaption = if (encrypt) {
        E2eeCryptoManager.encryptMessage(
          plaintext = captionText,
          chatId = chatRoom.id,
          keyBytes = sharedKeyBytes,
        )
      } else {
        null
      }

      val senderDisplayName = (myProfile?.displayName ?: "Notechat User").take(80)
      val members = ensureRoomMemberBeforeWrite(chatRoom, uid)

      val isImmediateReadRoom =
        chatRoom.parsedType == ChatType.AI ||
          (chatRoom.parsedType == ChatType.DIRECT && members.all { it == uid })
      val initialDestructAtMs = if (effectiveDestructSec > 0 && isImmediateReadRoom) {
        System.currentTimeMillis() + effectiveDestructSec * 1000L
      } else {
        0L
      }

      val payload = buildMap<String, Any> {
        put("chatId", chatRoom.id)
        put("authorUid", uid)
        put("senderId", uid)
        put("senderName", senderDisplayName)
        myProfile?.novaId?.takeIf { it.isNotBlank() }?.let { put("senderNovaId", it.take(32)) }
        val senderAvatar = myProfile?.avatarUrl?.takeIf { it.isNotBlank() }
        if (senderAvatar != null) {
          put("senderAvatarUrl", senderAvatar.take(65536))
        }
        put("senderAvatarPreset", (myProfile?.avatarPreset ?: "nova_cyan").take(64))
        put("senderType", SenderType.USER.name)
        put("messageType", MessageType.VOICE.name)
        put("ciphertext", (encryptedCaption?.ciphertextBase64 ?: captionText).take(16000))
        put("iv", (encryptedCaption?.ivBase64 ?: "").take(128))
        put("mediaUrl", mediaUrl)
        put("mediaIv", (encryptedAudio?.ivBase64 ?: "").take(128))
        put("mediaDurationMs", durationMs.coerceIn(0L, 600_000L))
        put("mediaSizeBytes", uploadBytes.size.toLong())
        put("mediaWaveform", waveform.take(64))
        if (inlineBase64.isNotEmpty()) {
          put("mediaInlineBase64", inlineBase64)
        }
        if (cleanForwardedFrom.isNotBlank()) put("forwardedFromName", cleanForwardedFrom)
        put("edited", false)
        if (effectiveDestructSec > 0) {
          put("selfDestructSec", effectiveDestructSec)
          put("destructAtMillis", initialDestructAtMs)
        }
        put("encrypted", encrypt)
        put("memberUids", members)
        put("publicRoom", chatRoom.publicRoom)
        put("reactions", emptyMap<String, List<String>>())
        put("commentCount", 0L)
        put("deliveryStatus", if (isImmediateReadRoom) "READ" else "SENT")
        put("readBy", listOf(uid))
        if (isImmediateReadRoom) {
          put("deliveredAt", FieldValue.serverTimestamp())
          put("readAt", FieldValue.serverTimestamp())
        }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      msgRef.set(payload).await()
      invalidateSearchCache(chatRoom.id)

      if (uid in members) {
        runCatching {
          val preview = if (effectiveDestructSec > 0) {
            "⏱ Голосовое (${NovaSelfDestructFormatter.formatDuration(effectiveDestructSec)})"
          } else {
            "🎤 $captionText"
          }
          db.collection("chats").document(chatRoom.id).update(
            mapOf(
              "lastMessagePreview" to preview,
              "lastMessageSenderName" to senderDisplayName,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          ).await()
        }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun fetchAndDecryptVoiceAudio(
    chatRoom: ChatRoom,
    message: ChatMessage,
    sharedKeyBytes: ByteArray? = null,
  ): Result<ByteArray> {
    return try {
      if (!chatRoom.id.startsWith("local_saved_")) {
        requireUserId()
      }
      val encryptedBytes: ByteArray = withContext(Dispatchers.IO) {
        val cacheDir = java.io.File(appContext.cacheDir, "voice_enc").apply { mkdirs() }
        val cachedEnc = java.io.File(cacheDir, "${sanitizeId(message.id)}.enc")
        if (cachedEnc.exists() && cachedEnc.length() > 0L) {
          cachedEnc.readBytes()
        } else if (message.mediaInlineBase64.isNotBlank()) {
          val raw = Base64.decode(message.mediaInlineBase64, Base64.NO_WRAP)
          cachedEnc.writeBytes(raw)
          raw
        } else if (message.mediaUrl.startsWith("http")) {
          val downloaded = try {
            FirebaseStorage.getInstance().getReferenceFromUrl(message.mediaUrl)
              .getBytes(MAX_STORAGE_ENCRYPTED_DOWNLOAD_BYTES)
              .await()
          } catch (_: Exception) {
            java.net.URL(message.mediaUrl).openStream().use { it.readBytes() }
          }
          cachedEnc.writeBytes(downloaded)
          downloaded
        } else {
          throw IllegalStateException("Аудиофайл недоступен")
        }
      }

      val decryptedBytes = withContext(Dispatchers.Default) {
        if (message.mediaIv.isBlank()) {
          encryptedBytes
        } else {
          E2eeCryptoManager.decryptBytes(
            encryptedBytes = encryptedBytes,
            ivBase64 = message.mediaIv,
            chatId = chatRoom.id,
            keyBytes = sharedKeyBytes,
          )
        }
      }
      Result.success(decryptedBytes)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun sendEncryptedMediaMessage(
    chatRoom: ChatRoom,
    uri: Uri,
    kind: MessageType,
    caption: String,
    myProfile: DirectoryProfile?,
    sharedKeyBytes: ByteArray? = null,
    encrypt: Boolean = false,
    forwardedFromName: String = "",
    selfDestructSec: Int = 0,
  ): Result<Unit> {
    var path = "chats/${chatRoom.id}/messages"
    var resolved: ResolvedTempAttachment? = null
    var streamingEncTempFile: File? = null
    return try {
      resolved = withContext(Dispatchers.IO) { resolveUriAttachmentToTempFile(uri, kind) }
      val attachment = resolved
      require(attachment.sizeBytes > 0L) { "Выбранный файл пуст" }
      require(attachment.sizeBytes <= MAX_MEDIA_SIZE_BYTES) { "Максимальный размер файла — 1 ГБ" }
      val cleanForwardedFrom = forwardedFromName.trim().take(80)
      val effectiveDestructSec = if (chatRoom.parsedType == ChatType.DIRECT && selfDestructSec > 0) {
        selfDestructSec.coerceIn(1, 604_800)
      } else {
        0
      }

      val resolvedDurationMs = withContext(NovaPerformanceOptimizer.mediaDispatcher) {
        if (kind == MessageType.VIDEO || kind == MessageType.VIDEO_NOTE) {
          extractVideoDurationMs(uri, attachment.tempFile)
        } else {
          0L
        }
      }
      if ((kind == MessageType.VIDEO || kind == MessageType.VIDEO_NOTE) && resolvedDurationMs > MAX_VIDEO_DURATION_MS) {
        throw IllegalArgumentException("Максимальная длительность видео — 1.5 минуты (90 сек)")
      }

      val isGif = kind == MessageType.IMAGE &&
        (attachment.mimeType.equals("image/gif", ignoreCase = true) || attachment.fileName.endsWith(".gif", ignoreCase = true))

      val cleanCaption = caption.trim()
      val labelPrefix = when {
        isGif -> "GIF"
        kind == MessageType.IMAGE -> "📷 Фото"
        kind == MessageType.VIDEO -> "🎬 Видео"
        kind == MessageType.VIDEO_NOTE -> "⭕ Видеокружок"
        else -> "📎 Файл"
      }
      val displayCaption = cleanCaption.ifEmpty { "$labelPrefix: ${attachment.fileName}" }

      if (chatRoom.id.startsWith("local_saved_")) {
        val localUid = myProfile?.userId?.takeIf { it.isNotBlank() } ?: chatRoom.ownerId
        if (attachment.sizeBytes > STREAMING_CRYPTO_THRESHOLD_BYTES) {
          throw IllegalStateException("Файлы больше 4 МБ требуют привязки Google и Firebase Storage")
        }
        var rawLocalBytes = withContext(Dispatchers.IO) { attachment.tempFile.readBytes() }
        if (Base64.encodeToString(rawLocalBytes, Base64.NO_WRAP).length > 500_000 && kind == MessageType.IMAGE && !isGif) {
          rawLocalBytes = withContext(NovaPerformanceOptimizer.mediaDispatcher) { compressImageBytesForInline(rawLocalBytes) }
        }
        val localEnc = withContext(NovaPerformanceOptimizer.cryptoDispatcher) {
          E2eeCryptoManager.encryptBytes(
            plainBytes = rawLocalBytes,
            chatId = chatRoom.id,
            keyBytes = sharedKeyBytes,
          )
        }
        val b64 = Base64.encodeToString(localEnc.ciphertextBytes, Base64.NO_WRAP)
        require(b64.length <= 510_000) { "Файл больше локального лимита без привязки Google" }
        NovaLocalOfflineStore.addMessage(
          appContext,
          localUid,
          ChatMessage(
            chatId = chatRoom.id,
            authorUid = localUid,
            senderId = localUid,
            senderName = (myProfile?.displayName ?: "Вы").take(80),
            senderNovaId = myProfile?.novaId.orEmpty(),
            senderType = SenderType.USER.name,
            messageType = kind.name,
            ciphertext = displayCaption,
            iv = "",
            mediaUrl = "inline://e2ee",
            mediaIv = localEnc.ivBase64,
            mediaFileName = attachment.fileName.take(160),
            mediaMimeType = attachment.mimeType.take(100),
            mediaDurationMs = resolvedDurationMs.coerceIn(0L, MAX_VIDEO_DURATION_MS),
            mediaSizeBytes = rawLocalBytes.size.toLong(),
            mediaInlineBase64 = b64,
            forwardedFromName = cleanForwardedFrom,
            selfDestructSec = effectiveDestructSec,
            encrypted = true,
            memberUids = listOf(localUid),
          ),
        )
        return Result.success(Unit)
      }

      val uid = requireUserId()
      val msgRef = db.collection("chats").document(chatRoom.id).collection("messages").document()
      path = msgRef.path
      val msgId = msgRef.id

      // Always encrypt photo/video/file payloads with AES-256-GCM before upload to Firebase.
      var mediaIv = ""
      var finalSizeBytes = attachment.sizeBytes
      var mediaUrl = ""
      var inlineBase64 = ""
      val storageRef = FirebaseStorage.getInstance()
        .reference
        .child("chat_media/${chatRoom.id}/$msgId.enc")

      if (attachment.sizeBytes > STREAMING_CRYPTO_THRESHOLD_BYTES) {
        val uploadTmpDir = File(appContext.cacheDir, "upload_tmp").apply { mkdirs() }
        val encFile = File(uploadTmpDir, "enc_${msgId}_${System.nanoTime()}.nvenc")
        streamingEncTempFile = encFile
        mediaIv = withContext(NovaPerformanceOptimizer.cryptoDispatcher) {
          E2eeCryptoManager.encryptFileStreaming(
            inputFile = attachment.tempFile,
            outputFile = encFile,
            chatId = chatRoom.id,
            keyBytes = sharedKeyBytes,
          )
        }
        try {
          storageRef.putFile(Uri.fromFile(encFile)).await()
          mediaUrl = storageRef.downloadUrl.await().toString().take(2048)
        } catch (storageEx: Exception) {
          throw IllegalStateException(
            "Для файлов больше 350 КБ (до 1 ГБ) требуется подключение к Firebase Storage",
            storageEx,
          )
        }
      } else {
        val rawBytes = withContext(Dispatchers.IO) { attachment.tempFile.readBytes() }
        val initialEnc = withContext(NovaPerformanceOptimizer.cryptoDispatcher) {
          E2eeCryptoManager.encryptBytes(
            plainBytes = rawBytes,
            chatId = chatRoom.id,
            keyBytes = sharedKeyBytes,
          )
        }
        val uploadBytes = initialEnc.ciphertextBytes
        mediaIv = initialEnc.ivBase64

        try {
          storageRef.putBytes(uploadBytes).await()
          mediaUrl = storageRef.downloadUrl.await().toString().take(2048)
        } catch (storageEx: Exception) {
          Log.w(TAG, "Firebase Storage unavailable for media upload; attempting encrypted inline fallback", storageEx)
          val initialB64 = Base64.encodeToString(uploadBytes, Base64.NO_WRAP)
          if (initialB64.length <= 500_000) {
            inlineBase64 = initialB64
            mediaUrl = "inline://e2ee"
          } else if (kind == MessageType.IMAGE && !isGif) {
            val compressedImage = withContext(NovaPerformanceOptimizer.mediaDispatcher) { compressImageBytesForInline(rawBytes) }
            val compressedEnc = withContext(NovaPerformanceOptimizer.cryptoDispatcher) {
              E2eeCryptoManager.encryptBytes(
                plainBytes = compressedImage,
                chatId = chatRoom.id,
                keyBytes = sharedKeyBytes,
              )
            }
            val compactB64 = Base64.encodeToString(compressedEnc.ciphertextBytes, Base64.NO_WRAP)
            if (compactB64.length <= 500_000) {
              mediaIv = compressedEnc.ivBase64
              finalSizeBytes = compressedImage.size.toLong()
              inlineBase64 = compactB64
              mediaUrl = "inline://e2ee"
            } else {
              throw IllegalStateException("Фото слишком большое для отправки без Firebase Storage")
            }
          } else if (isGif) {
            throw IllegalStateException("GIF-файл слишком большой (>350 КБ) для отправки без Firebase Storage")
          } else if (kind == MessageType.VIDEO || kind == MessageType.VIDEO_NOTE) {
            val trimmed = withContext(NovaPerformanceOptimizer.mediaDispatcher) {
              trimMp4ForInlineFallback(rawBytes, maxRawBytes = 345_000)
            }
            if (trimmed != null && trimmed.isNotEmpty()) {
              val trimmedEnc = withContext(NovaPerformanceOptimizer.cryptoDispatcher) {
                E2eeCryptoManager.encryptBytes(
                  plainBytes = trimmed,
                  chatId = chatRoom.id,
                  keyBytes = sharedKeyBytes,
                )
              }
              val compactB64 = Base64.encodeToString(trimmedEnc.ciphertextBytes, Base64.NO_WRAP)
              if (compactB64.length <= 510_000) {
                mediaIv = trimmedEnc.ivBase64
                finalSizeBytes = trimmed.size.toLong()
                inlineBase64 = compactB64
                mediaUrl = "inline://e2ee"
              } else {
                throw IllegalStateException("Видео больше оффлайн-лимита; выберите ролик короче или подключите Storage")
              }
            } else {
              throw IllegalStateException("Видео слишком большое (>350 КБ) для отправки без Firebase Storage")
            }
          } else {
            throw IllegalStateException("Файл слишком большой (>350 КБ) для отправки без Firebase Storage")
          }
        }
      }

      val encryptedCaption = if (encrypt) {
        E2eeCryptoManager.encryptMessage(
          plaintext = displayCaption,
          chatId = chatRoom.id,
          keyBytes = sharedKeyBytes,
        )
      } else {
        null
      }

      val senderDisplayName = (myProfile?.displayName ?: "Notechat User").take(80)
      val members = ensureRoomMemberBeforeWrite(chatRoom, uid)

      val isImmediateReadRoom =
        chatRoom.parsedType == ChatType.AI ||
          (chatRoom.parsedType == ChatType.DIRECT && members.all { it == uid })
      val initialDestructAtMs = if (effectiveDestructSec > 0 && isImmediateReadRoom) {
        System.currentTimeMillis() + effectiveDestructSec * 1000L
      } else {
        0L
      }

      val payload = buildMap<String, Any> {
        put("chatId", chatRoom.id)
        put("authorUid", uid)
        put("senderId", uid)
        put("senderName", senderDisplayName)
        myProfile?.novaId?.takeIf { it.isNotBlank() }?.let { put("senderNovaId", it.take(32)) }
        val senderAvatar = myProfile?.avatarUrl?.takeIf { it.isNotBlank() }
        if (senderAvatar != null) {
          put("senderAvatarUrl", senderAvatar.take(65536))
        }
        put("senderAvatarPreset", (myProfile?.avatarPreset ?: "nova_cyan").take(64))
        put("senderType", SenderType.USER.name)
        put("messageType", kind.name)
        put("ciphertext", (encryptedCaption?.ciphertextBase64 ?: displayCaption).take(16000))
        put("iv", (encryptedCaption?.ivBase64 ?: "").take(128))
        put("mediaUrl", mediaUrl)
        put("mediaIv", mediaIv.take(128))
        put("mediaFileName", attachment.fileName.take(160))
        put("mediaMimeType", attachment.mimeType.take(100))
        if (resolvedDurationMs > 0L) {
          put("mediaDurationMs", resolvedDurationMs.coerceIn(0L, MAX_VIDEO_DURATION_MS))
        }
        put("mediaSizeBytes", finalSizeBytes.coerceIn(0L, MAX_MEDIA_SIZE_BYTES))
        if (inlineBase64.isNotEmpty()) {
          put("mediaInlineBase64", inlineBase64)
        }
        if (cleanForwardedFrom.isNotBlank()) put("forwardedFromName", cleanForwardedFrom)
        put("edited", false)
        if (effectiveDestructSec > 0) {
          put("selfDestructSec", effectiveDestructSec)
          put("destructAtMillis", initialDestructAtMs)
        }
        put("encrypted", true)
        put("memberUids", members)
        put("publicRoom", chatRoom.publicRoom)
        put("reactions", emptyMap<String, List<String>>())
        put("commentCount", 0L)
        put("deliveryStatus", if (isImmediateReadRoom) "READ" else "SENT")
        put("readBy", listOf(uid))
        if (isImmediateReadRoom) {
          put("deliveredAt", FieldValue.serverTimestamp())
          put("readAt", FieldValue.serverTimestamp())
        }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      msgRef.set(payload).await()
      invalidateSearchCache(chatRoom.id)

      if (uid in members) {
        runCatching {
          val preview = if (effectiveDestructSec > 0) {
            "⏱ $labelPrefix (${NovaSelfDestructFormatter.formatDuration(effectiveDestructSec)})"
          } else {
            "$labelPrefix: ${attachment.fileName}".take(120)
          }
          db.collection("chats").document(chatRoom.id).update(
            mapOf(
              "lastMessagePreview" to preview,
              "lastMessageSenderName" to senderDisplayName,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          ).await()
        }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    } finally {
      runCatching {
        if (resolved?.deleteOnFinish == true) resolved.tempFile.delete()
        streamingEncTempFile?.delete()
      }
    }
  }

  suspend fun fetchAndDecryptMediaToFile(
    chatRoom: ChatRoom,
    message: ChatMessage,
    sharedKeyBytes: ByteArray? = null,
  ): Result<java.io.File> {
    var encTempFile: File? = null
    return try {
      if (!chatRoom.id.startsWith("local_saved_")) {
        requireUserId()
      }
      val safeFileName = sanitizeFileName(
        message.mediaFileName.ifBlank {
          when (MessageType.fromRaw(message.messageType)) {
            MessageType.IMAGE -> if (message.isGifMessage) "anim_${message.id}.gif" else "photo_${message.id}.jpg"
            MessageType.VIDEO -> "video_${message.id}.mp4"
            MessageType.VIDEO_NOTE -> "circle_${message.id}.mp4"
            else -> "file_${message.id}.bin"
          }
        },
      )
      val outDir = File(appContext.cacheDir, "media_decrypted").apply { mkdirs() }
      val outFile = File(outDir, "${sanitizeId(message.id)}_$safeFileName")
      if (outFile.exists() && outFile.length() > 0L) {
        return Result.success(outFile)
      }

      if (message.mediaInlineBase64.isNotBlank()) {
        val encryptedBytes = Base64.decode(message.mediaInlineBase64, Base64.NO_WRAP)
        val decryptedBytes = withContext(NovaPerformanceOptimizer.cryptoDispatcher) {
          if (message.mediaIv.isBlank()) {
            encryptedBytes
          } else {
            E2eeCryptoManager.decryptBytes(
              encryptedBytes = encryptedBytes,
              ivBase64 = message.mediaIv,
              chatId = chatRoom.id,
              keyBytes = sharedKeyBytes,
            )
          }
        }
        withContext(Dispatchers.IO) {
          outFile.writeBytes(decryptedBytes)
        }
        return Result.success(outFile)
      }

      if (!message.mediaUrl.startsWith("http")) {
        throw IllegalStateException("Медиафайл недоступен")
      }

      val dlTmpDir = File(appContext.cacheDir, "download_tmp").apply { mkdirs() }
      val tmpEnc = File(dlTmpDir, "dl_${sanitizeId(message.id)}_${System.nanoTime()}.enc")
      encTempFile = tmpEnc

      withContext(Dispatchers.IO) {
        try {
          FirebaseStorage.getInstance().getReferenceFromUrl(message.mediaUrl)
            .getFile(tmpEnc)
            .await()
        } catch (_: Exception) {
          java.net.URL(message.mediaUrl).openStream().use { input ->
            tmpEnc.outputStream().use { output ->
              val buffer = ByteArray(64 * 1024)
              var total = 0L
              while (true) {
                val n = input.read(buffer)
                if (n <= 0) break
                total += n
                if (total > MAX_STORAGE_ENCRYPTED_DOWNLOAD_BYTES) {
                  throw IllegalArgumentException("Файл превышает допустимый размер загрузки")
                }
                output.write(buffer, 0, n)
              }
            }
          }
        }
        if (tmpEnc.length() > MAX_STORAGE_ENCRYPTED_DOWNLOAD_BYTES) {
          throw IllegalArgumentException("Файл превышает допустимый размер загрузки (1 ГБ)")
        }
      }

      withContext(NovaPerformanceOptimizer.cryptoDispatcher) {
        E2eeCryptoManager.decryptFileStreaming(
          inputFile = tmpEnc,
          outputFile = outFile,
          ivBase64 = message.mediaIv,
          chatId = chatRoom.id,
          keyBytes = sharedKeyBytes,
        )
      }
      withContext(Dispatchers.IO) {
        pruneDiskCachesForDeviceTier()
      }
      Result.success(outFile)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    } finally {
      runCatching { encTempFile?.delete() }
    }
  }

  suspend fun sendEncryptedVideoNoteFile(
    chatRoom: ChatRoom,
    videoFile: java.io.File,
    durationMs: Long,
    myProfile: DirectoryProfile?,
    sharedKeyBytes: ByteArray? = null,
    encrypt: Boolean = false,
    selfDestructSec: Int = 0,
  ): Result<Unit> {
    var path = "chats/${chatRoom.id}/messages"
    var streamingEncFile: File? = null
    return try {
      require(durationMs <= MAX_VIDEO_DURATION_MS) { "Максимальная длительность видеокружка — 1.5 минуты (90 сек)" }
      val fileLen = withContext(NovaPerformanceOptimizer.mediaDispatcher) {
        require(videoFile.exists() && videoFile.length() > 0L) { "Видеокружок не записан" }
        require(videoFile.length() <= MAX_MEDIA_SIZE_BYTES) { "Видеокружок больше 1 ГБ" }
        videoFile.length()
      }

      val formattedDur = com.example.audio.VoicePlayerManager.formatDuration(durationMs)
      val displayCaption = "⭕ Видеокружок ($formattedDur)"
      val effectiveDestructSec = if (chatRoom.parsedType == ChatType.DIRECT && selfDestructSec > 0) {
        selfDestructSec.coerceIn(1, 604_800)
      } else {
        0
      }

      if (chatRoom.id.startsWith("local_saved_")) {
        val localUid = myProfile?.userId?.takeIf { it.isNotBlank() } ?: chatRoom.ownerId
        if (fileLen > STREAMING_CRYPTO_THRESHOLD_BYTES) {
          throw IllegalStateException("Кружок длиннее локального лимита без привязки Google")
        }
        val rawBytes = withContext(Dispatchers.IO) { videoFile.readBytes() }
        val localBytes = if (Base64.encodeToString(rawBytes, Base64.NO_WRAP).length <= 500_000) {
          rawBytes
        } else {
          withContext(NovaPerformanceOptimizer.mediaDispatcher) {
            trimMp4ForInlineFallback(rawBytes, maxRawBytes = 345_000)
          } ?: throw IllegalStateException("Кружок длиннее локального лимита без привязки Google")
        }
        val localEnc = withContext(NovaPerformanceOptimizer.cryptoDispatcher) {
          E2eeCryptoManager.encryptBytes(
            plainBytes = localBytes,
            chatId = chatRoom.id,
            keyBytes = sharedKeyBytes,
          )
        }
        NovaLocalOfflineStore.addMessage(
          appContext,
          localUid,
          ChatMessage(
            chatId = chatRoom.id,
            authorUid = localUid,
            senderId = localUid,
            senderName = (myProfile?.displayName ?: "Вы").take(80),
            senderNovaId = myProfile?.novaId.orEmpty(),
            senderType = SenderType.USER.name,
            messageType = MessageType.VIDEO_NOTE.name,
            ciphertext = displayCaption,
            iv = "",
            mediaUrl = "inline://e2ee",
            mediaIv = localEnc.ivBase64,
            mediaFileName = "circle_local.mp4",
            mediaMimeType = "video/mp4",
            mediaDurationMs = durationMs.coerceIn(0L, MAX_VIDEO_DURATION_MS),
            mediaSizeBytes = localBytes.size.toLong(),
            mediaInlineBase64 = Base64.encodeToString(localEnc.ciphertextBytes, Base64.NO_WRAP),
            selfDestructSec = effectiveDestructSec,
            encrypted = true,
            memberUids = listOf(localUid),
          ),
        )
        return Result.success(Unit)
      }

      val uid = requireUserId()
      val msgRef = db.collection("chats").document(chatRoom.id).collection("messages").document()
      path = msgRef.path
      val msgId = msgRef.id

      var mediaIv = ""
      var finalSizeBytes = fileLen
      var mediaUrl = ""
      var inlineBase64 = ""
      val storageRef = FirebaseStorage.getInstance()
        .reference
        .child("video_notes/${chatRoom.id}/$msgId.enc")

      if (fileLen > STREAMING_CRYPTO_THRESHOLD_BYTES) {
        val uploadTmpDir = File(appContext.cacheDir, "upload_tmp").apply { mkdirs() }
        val encFile = File(uploadTmpDir, "circle_${msgId}_${System.nanoTime()}.nvenc")
        streamingEncFile = encFile
        mediaIv = withContext(NovaPerformanceOptimizer.cryptoDispatcher) {
          E2eeCryptoManager.encryptFileStreaming(
            inputFile = videoFile,
            outputFile = encFile,
            chatId = chatRoom.id,
            keyBytes = sharedKeyBytes,
          )
        }
        storageRef.putFile(Uri.fromFile(encFile)).await()
        mediaUrl = storageRef.downloadUrl.await().toString().take(2048)
      } else {
        val rawBytes = withContext(Dispatchers.IO) { videoFile.readBytes() }
        val initialEnc = withContext(NovaPerformanceOptimizer.cryptoDispatcher) {
          E2eeCryptoManager.encryptBytes(
            plainBytes = rawBytes,
            chatId = chatRoom.id,
            keyBytes = sharedKeyBytes,
          )
        }
        val uploadBytes = initialEnc.ciphertextBytes
        mediaIv = initialEnc.ivBase64

        try {
          storageRef.putBytes(uploadBytes).await()
          mediaUrl = storageRef.downloadUrl.await().toString().take(2048)
        } catch (storageEx: Exception) {
          Log.w(TAG, "Storage unavailable for video note; using encrypted inline fallback", storageEx)
          val b64 = Base64.encodeToString(uploadBytes, Base64.NO_WRAP)
          if (b64.length <= 510_000) {
            inlineBase64 = b64
            mediaUrl = "inline://e2ee"
          } else {
            val trimmed = withContext(NovaPerformanceOptimizer.mediaDispatcher) {
              trimMp4ForInlineFallback(rawBytes, maxRawBytes = 345_000)
            }
            if (trimmed != null && trimmed.isNotEmpty()) {
              val trimmedEnc = withContext(NovaPerformanceOptimizer.cryptoDispatcher) {
                E2eeCryptoManager.encryptBytes(
                  plainBytes = trimmed,
                  chatId = chatRoom.id,
                  keyBytes = sharedKeyBytes,
                )
              }
              val compactB64 = Base64.encodeToString(trimmedEnc.ciphertextBytes, Base64.NO_WRAP)
              if (compactB64.length <= 510_000) {
                mediaIv = trimmedEnc.ivBase64
                finalSizeBytes = trimmed.size.toLong()
                inlineBase64 = compactB64
                mediaUrl = "inline://e2ee"
              } else {
                throw IllegalStateException("Кружок длиннее оффлайн-лимита без Storage (попробуйте короче 4–5 сек)")
              }
            } else {
              throw IllegalStateException("Кружок получился длиннее оффлайн-лимита без Storage (попробуйте короче 4–5 сек)")
            }
          }
        }
      }

      val encryptedCaption = if (encrypt) {
        E2eeCryptoManager.encryptMessage(
          plaintext = displayCaption,
          chatId = chatRoom.id,
          keyBytes = sharedKeyBytes,
        )
      } else {
        null
      }

      val senderDisplayName = (myProfile?.displayName ?: "Notechat User").take(80)
      val members = ensureRoomMemberBeforeWrite(chatRoom, uid)

      val isImmediateReadRoom =
        chatRoom.parsedType == ChatType.AI ||
          (chatRoom.parsedType == ChatType.DIRECT && members.all { it == uid })
      val initialDestructAtMs = if (effectiveDestructSec > 0 && isImmediateReadRoom) {
        System.currentTimeMillis() + effectiveDestructSec * 1000L
      } else {
        0L
      }

      val payload = buildMap<String, Any> {
        put("chatId", chatRoom.id)
        put("authorUid", uid)
        put("senderId", uid)
        put("senderName", senderDisplayName)
        myProfile?.novaId?.takeIf { it.isNotBlank() }?.let { put("senderNovaId", it.take(32)) }
        if (!myProfile?.avatarUrl.isNullOrBlank()) {
          put("senderAvatarUrl", myProfile!!.avatarUrl.take(65536))
        }
        put("senderAvatarPreset", (myProfile?.avatarPreset ?: "nova_cyan").take(64))
        put("senderType", SenderType.USER.name)
        put("messageType", MessageType.VIDEO_NOTE.name)
        put("ciphertext", (encryptedCaption?.ciphertextBase64 ?: displayCaption).take(16000))
        put("iv", (encryptedCaption?.ivBase64 ?: "").take(128))
        put("mediaUrl", mediaUrl)
        put("mediaIv", mediaIv.take(128))
        put("mediaFileName", "circle_$msgId.mp4")
        put("mediaMimeType", "video/mp4")
        put("mediaDurationMs", durationMs.coerceIn(0L, MAX_VIDEO_DURATION_MS))
        put("mediaSizeBytes", finalSizeBytes.coerceIn(0L, MAX_MEDIA_SIZE_BYTES))
        if (inlineBase64.isNotEmpty()) {
          put("mediaInlineBase64", inlineBase64)
        }
        if (effectiveDestructSec > 0) {
          put("selfDestructSec", effectiveDestructSec)
          put("destructAtMillis", initialDestructAtMs)
        }
        put("encrypted", true)
        put("memberUids", members)
        put("publicRoom", chatRoom.publicRoom)
        put("reactions", emptyMap<String, List<String>>())
        put("commentCount", 0L)
        put("deliveryStatus", if (isImmediateReadRoom) "READ" else "SENT")
        put("readBy", listOf(uid))
        if (isImmediateReadRoom) {
          put("deliveredAt", FieldValue.serverTimestamp())
          put("readAt", FieldValue.serverTimestamp())
        }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      msgRef.set(payload).await()
      invalidateSearchCache(chatRoom.id)

      if (uid in members) {
        runCatching {
          val preview = if (effectiveDestructSec > 0) {
            "⏱ Видеокружок (${NovaSelfDestructFormatter.formatDuration(effectiveDestructSec)})"
          } else {
            displayCaption.take(120)
          }
          db.collection("chats").document(chatRoom.id).update(
            mapOf(
              "lastMessagePreview" to preview,
              "lastMessageSenderName" to senderDisplayName,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          ).await()
        }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    } finally {
      runCatching { streamingEncFile?.delete() }
    }
  }

  suspend fun saveDecryptedFileToDownloads(
    sourceFile: File,
    displayName: String,
    mimeType: String,
  ): Result<String> = withContext(Dispatchers.IO) {
    try {
      require(sourceFile.exists() && sourceFile.length() > 0L) { "Файл недоступен для сохранения" }
      val safeName = sanitizeFileName(displayName.ifBlank { sourceFile.name })
      val resolvedMime = mimeType.ifBlank { "application/octet-stream" }

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
          put(MediaStore.Downloads.DISPLAY_NAME, safeName)
          put(MediaStore.Downloads.MIME_TYPE, resolvedMime)
          put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Notechat")
          put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = appContext.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
          ?: throw IllegalStateException("Не удалось создать файл в Загрузках")
        resolver.openOutputStream(uri)?.use { out ->
          sourceFile.inputStream().use { input -> input.copyTo(out) }
        } ?: throw IllegalStateException("Не удалось записать файл в Загрузки")
        val doneValues = ContentValues().apply {
          put(MediaStore.Downloads.IS_PENDING, 0)
        }
        resolver.update(uri, doneValues, null, null)
        Result.success("Загрузки/Notechat/$safeName")
      } else {
        val downloadsDir = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
          ?: File(appContext.filesDir, "downloads")
        val novaDir = File(downloadsDir, "Notechat").apply { mkdirs() }
        val target = File(novaDir, safeName)
        sourceFile.copyTo(target, overwrite = true)
        Result.success("Notechat/$safeName")
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private data class ResolvedTempAttachment(
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val tempFile: File,
    val deleteOnFinish: Boolean,
  )

  private fun resolveUriAttachmentToTempFile(uri: Uri, kind: MessageType): ResolvedTempAttachment {
    if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
      val f = File(uri.path!!)
      require(f.exists()) { "Локальный файл недоступен" }
      val len = f.length()
      require(len <= MAX_MEDIA_SIZE_BYTES) { "Максимальный размер файла — 1 ГБ" }
      val mime = if (f.name.endsWith(".gif", ignoreCase = true)) {
        "image/gif"
      } else {
        when (kind) {
          MessageType.IMAGE -> "image/jpeg"
          MessageType.VIDEO -> "video/mp4"
          else -> "application/octet-stream"
        }
      }
      return ResolvedTempAttachment(
        fileName = f.name,
        mimeType = mime,
        sizeBytes = len,
        tempFile = f,
        deleteOnFinish = false,
      )
    }

    val resolver = appContext.contentResolver
    var fileName = ""
    var reportedSize = -1L
    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
      if (cursor.moveToFirst()) {
        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (nameIdx >= 0) fileName = cursor.getString(nameIdx).orEmpty()
        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
          reportedSize = cursor.getLong(sizeIdx)
        }
      }
    }
    if (reportedSize > MAX_MEDIA_SIZE_BYTES) {
      throw IllegalArgumentException("Максимальный размер файла — 1 ГБ")
    }

    val detectedMime = resolver.getType(uri).orEmpty()
    val rawMime = when {
      detectedMime.isNotBlank() -> detectedMime
      fileName.endsWith(".gif", ignoreCase = true) -> "image/gif"
      kind == MessageType.IMAGE -> "image/jpeg"
      kind == MessageType.VIDEO -> "video/mp4"
      else -> "application/octet-stream"
    }
    if (fileName.isBlank()) {
      val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(rawMime)
        ?: when (kind) {
          MessageType.IMAGE -> "jpg"
          MessageType.VIDEO -> "mp4"
          else -> "bin"
        }
      fileName = "notechat_${System.currentTimeMillis()}.$ext"
    }

    val uploadTmpDir = File(appContext.cacheDir, "upload_tmp").apply { mkdirs() }
    val outFile = File(uploadTmpDir, "raw_${System.nanoTime()}.bin")
    var succeeded = false
    var totalRead = 0L
    try {
      resolver.openInputStream(uri)?.use { input ->
        java.io.BufferedOutputStream(outFile.outputStream(), 64 * 1024).use { out ->
          val buffer = ByteArray(64 * 1024)
          while (true) {
            val n = input.read(buffer)
            if (n <= 0) break
            totalRead += n
            if (totalRead > MAX_MEDIA_SIZE_BYTES) {
              throw IllegalArgumentException("Максимальный размер файла — 1 ГБ")
            }
            out.write(buffer, 0, n)
          }
          out.flush()
        }
      } ?: throw IllegalStateException("Не удалось прочитать выбранный файл")
      succeeded = true
    } finally {
      if (!succeeded) {
        runCatching { outFile.delete() }
      }
    }

    return ResolvedTempAttachment(
      fileName = fileName,
      mimeType = rawMime,
      sizeBytes = totalRead,
      tempFile = outFile,
      deleteOnFinish = true,
    )
  }

  fun pruneDiskCachesForDeviceTier(context: Context = appContext) {
    runCatching {
      val perf = NovaPerformanceOptimizer.current(context)
      val maxBytes = perf.maxDiskMediaCacheMb * 1024L * 1024L
      val nowMs = System.currentTimeMillis()
      val staleTempCutoffMs = nowMs - 2 * 60 * 60 * 1000L

      // Always purge abandoned upload/download/trim staging files older than 2 hours
      listOf("upload_tmp", "download_tmp", "video_trim_tmp", "camera_capture").forEach { dirName ->
        val dir = File(context.cacheDir, dirName)
        if (dir.isDirectory) {
          dir.listFiles()?.forEach { f ->
            if (f.isFile && f.lastModified() < staleTempCutoffMs) {
              runCatching { f.delete() }
            }
          }
        }
      }

      // Enforce total decrypted media cache budget per hardware tier
      val mediaDir = File(context.cacheDir, "media_decrypted")
      if (!mediaDir.isDirectory) return
      val files = mediaDir.listFiles()?.filter { it.isFile }?.sortedBy { it.lastModified() } ?: return
      var totalSize = files.sumOf { it.length() }
      if (totalSize <= maxBytes) return
      for (file in files) {
        if (totalSize <= maxBytes) break
        val len = file.length()
        if (file.delete()) {
          totalSize -= len
        }
      }
    }
  }

  private fun compressImageBytesForInline(rawBytes: ByteArray): ByteArray {
    val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return rawBytes
    val maxDim = 960
    val scale = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height, 1f)
    val scaled = Bitmap.createScaledBitmap(
      bitmap,
      (bitmap.width * scale).toInt().coerceAtLeast(1),
      (bitmap.height * scale).toInt().coerceAtLeast(1),
      true,
    )
    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 76, out)
    return out.toByteArray()
  }

  private fun extractVideoDurationMs(uri: Uri, rawFile: File): Long {
    val retriever = MediaMetadataRetriever()
    return try {
      try {
        retriever.setDataSource(appContext, uri)
      } catch (_: Exception) {
        retriever.setDataSource(rawFile.absolutePath)
      }
      retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
    } catch (_: Exception) {
      0L
    } finally {
      runCatching { retriever.release() }
    }
  }

  private fun trimMp4ForInlineFallback(rawBytes: ByteArray, maxRawBytes: Int = 345_000): ByteArray? {
    val tmpDir = File(appContext.cacheDir, "video_trim_tmp").apply { mkdirs() }
    val inFile = File(tmpDir, "in_${System.nanoTime()}.mp4")
    val outFile = File(tmpDir, "out_${System.nanoTime()}.mp4")
    val extractor = MediaExtractor()
    var muxer: MediaMuxer? = null
    return try {
      inFile.writeBytes(rawBytes)
      extractor.setDataSource(inFile.absolutePath)
      val trackMap = LinkedHashMap<Int, Int>()
      muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
      for (i in 0 until extractor.trackCount) {
        val format = extractor.getTrackFormat(i)
        val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
        if (mime.startsWith("video/") || mime.startsWith("audio/")) {
          val dstIndex = muxer.addTrack(format)
          trackMap[i] = dstIndex
          extractor.selectTrack(i)
        }
      }
      if (trackMap.isEmpty()) return null
      muxer.start()

      val bufSize = 128 * 1024
      val buffer = ByteBuffer.allocate(bufSize)
      val info = MediaCodec.BufferInfo()
      var accumulatedBytes = 12_000L
      val budget = (maxRawBytes * 0.90).toLong()

      while (true) {
        val sampleTrack = extractor.sampleTrackIndex
        if (sampleTrack < 0) break
        val size = extractor.readSampleData(buffer, 0)
        if (size < 0) break
        if (accumulatedBytes + size > budget && accumulatedBytes > 24_000L) {
          break
        }
        val dstTrack = trackMap[sampleTrack]
        if (dstTrack != null) {
          info.offset = 0
          info.size = size
          info.presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
          @Suppress("DEPRECATION")
          info.flags = extractor.sampleFlags
          muxer.writeSampleData(dstTrack, buffer, info)
          accumulatedBytes += size
        }
        extractor.advance()
      }
      muxer.stop()
      muxer.release()
      muxer = null

      if (outFile.exists() && outFile.length() in 1L..maxRawBytes.toLong()) {
        outFile.readBytes()
      } else {
        null
      }
    } catch (e: Exception) {
      Log.w(TAG, "MP4 trim fallback skipped: ${e.message}")
      null
    } finally {
      runCatching { muxer?.release() }
      runCatching { extractor.release() }
      runCatching { inFile.delete() }
      runCatching { outFile.delete() }
    }
  }

  private fun sanitizeFileName(raw: String): String =
    raw.replace(Regex("[^a-zA-Z0-9._\\-а-яА-ЯёЁ ]"), "_").take(80)

  suspend fun toggleReaction(
    chatRoom: ChatRoom,
    message: ChatMessage,
    emoji: String,
  ): Result<Unit> {
    if (chatRoom.id.startsWith("local_saved_")) {
      NovaLocalOfflineStore.toggleReaction(appContext, chatRoom.ownerId, message.id, emoji)
      return Result.success(Unit)
    }
    val path = "chats/${chatRoom.id}/messages/${message.id}"
    return try {
      val uid = requireUserId()
      val msgRef = db.collection("chats").document(chatRoom.id)
        .collection("messages").document(message.id)

      db.runTransaction { tx ->
        val snap = tx.get(msgRef)
        @Suppress("UNCHECKED_CAST")
        val rawReactions = (snap.get("reactions") as? Map<String, Any?>).orEmpty()
        val parsed = LinkedHashMap<String, List<String>>()
        rawReactions.forEach { (k, v) ->
          val list = (v as? List<*>)?.mapNotNull { it as? String }?.distinct().orEmpty()
          if (list.isNotEmpty()) parsed[k] = list
        }
        val bounded = computeToggledReactions(parsed, emoji, uid)
        tx.update(
          msgRef,
          mapOf(
            "reactions" to bounded,
            "reactionEmojis" to bounded.keys.toList(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()
      invalidateSearchCache(chatRoom.id)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  private suspend fun tryInvokeReceiptCloudFunction(
    functionName: String,
    chatId: String,
    messageIds: List<String>,
  ): Boolean {
    if (chatId.isBlank() || messageIds.isEmpty()) return false
    if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return false
    val now = System.currentTimeMillis()
    if (now < cloudFunctionsUnavailableUntilMs) return false
    val user = auth.currentUser ?: return false
    val projectId = runCatching { db.app.options.projectId.orEmpty() }.getOrDefault("")
    if (projectId.isBlank()) return false

    return withContext(Dispatchers.IO) {
      try {
        val token = user.getIdToken(false).await()?.token.orEmpty()
        if (token.isBlank()) return@withContext false
        val endpoint = java.net.URL("https://us-central1-$projectId.cloudfunctions.net/$functionName")
        val conn = (endpoint.openConnection() as java.net.HttpURLConnection).apply {
          requestMethod = "POST"
          connectTimeout = 3500
          readTimeout = 3500
          doOutput = true
          setRequestProperty("Content-Type", "application/json; charset=UTF-8")
          setRequestProperty("Authorization", "Bearer $token")
        }
        val payload = org.json.JSONObject().apply {
          put(
            "data",
            org.json.JSONObject().apply {
              put("chatId", chatId)
              put("messageIds", org.json.JSONArray(messageIds))
            },
          )
        }
        conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        conn.disconnect()
        if (code in 200..299) {
          true
        } else {
          if (code == 404 || code >= 500) {
            cloudFunctionsUnavailableUntilMs = System.currentTimeMillis() + 5 * 60_000L
          }
          false
        }
      } catch (_: Exception) {
        cloudFunctionsUnavailableUntilMs = System.currentTimeMillis() + 5 * 60_000L
        false
      }
    }
  }

  suspend fun markMessagesAsDelivered(
    chatRoom: ChatRoom,
    messages: List<ChatMessage>,
  ): Result<Unit> {
    if (chatRoom.id.startsWith("local_saved_") || auth.currentUser == null) return Result.success(Unit)
    val path = "chats/${chatRoom.id}/messages"
    return try {
      val uid = requireUserId()
      val targets = messages
        .filter {
          it.id.isNotBlank() &&
            it.authorUid != uid &&
            it.deliveredAt == null &&
            it.readAt == null &&
            it.deliveryStatus != MessageDeliveryStatus.READ.name &&
            it.deliveryStatus != MessageDeliveryStatus.DELIVERED.name
        }
        .take(20)
      if (targets.isEmpty()) return Result.success(Unit)

      val handledByCloudFn = tryInvokeReceiptCloudFunction(
        functionName = "acknowledgeMessageDelivery",
        chatId = chatRoom.id,
        messageIds = targets.map { it.id },
      )
      if (handledByCloudFn) return Result.success(Unit)

      val batch = db.batch()
      targets.forEach { msg ->
        val ref = db.collection("chats").document(chatRoom.id)
          .collection("messages").document(msg.id)
        batch.update(
          ref,
          mapOf(
            "deliveryStatus" to MessageDeliveryStatus.DELIVERED.name,
            "deliveredAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Delivery receipt update skipped ($path): ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun markLatestRoomMessagesAsDelivered(chatRoom: ChatRoom): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.success(Unit)
    if (chatRoom.id.isBlank() || chatRoom.id.startsWith("local_saved_") || chatRoom.parsedType == ChatType.AI) {
      return Result.success(Unit)
    }
    return try {
      val baseQuery = db.collection("chats").document(chatRoom.id).collection("messages")
      val alignedQuery: Query =
        if (chatRoom.publicRoom) {
          baseQuery.whereEqualTo("publicRoom", true).limit(20L)
        } else {
          baseQuery.whereArrayContains("memberUids", uid).limit(20L)
        }
      val docs = alignedQuery.get().await()
        .toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      markMessagesAsDelivered(chatRoom, docs)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Latest room delivery acknowledgment skipped: ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun markLatestRoomMessagesAsRead(chatRoom: ChatRoom): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.success(Unit)
    if (chatRoom.id.isBlank() || chatRoom.id.startsWith("local_saved_") || chatRoom.parsedType == ChatType.AI) {
      return Result.success(Unit)
    }
    return try {
      val baseQuery = db.collection("chats").document(chatRoom.id).collection("messages")
      val alignedQuery: Query =
        if (chatRoom.publicRoom) {
          baseQuery.whereEqualTo("publicRoom", true).limit(20L)
        } else {
          baseQuery.whereArrayContains("memberUids", uid).limit(20L)
        }
      val docs = alignedQuery.get().await()
        .toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      markMessagesAsRead(chatRoom, docs)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Latest room read acknowledgment skipped: ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun markMessagesAsRead(
    chatRoom: ChatRoom,
    unreadMessages: List<ChatMessage>,
  ): Result<Unit> {
    if (chatRoom.id.startsWith("local_saved_") || auth.currentUser == null) return Result.success(Unit)
    val path = "chats/${chatRoom.id}/messages"
    return try {
      val uid = requireUserId()
      val targets = unreadMessages
        .filter { it.id.isNotBlank() && it.authorUid != uid && (uid !in it.readBy || it.readAt == null) }
        .take(20)
      if (targets.isEmpty()) return Result.success(Unit)

      val hasSelfDestructTargets = targets.any { it.selfDestructSec > 0 && it.destructAtMillis <= 0L }
      if (!hasSelfDestructTargets) {
        val handledByCloudFn = tryInvokeReceiptCloudFunction(
          functionName = "markConversationMessagesRead",
          chatId = chatRoom.id,
          messageIds = targets.map { it.id },
        )
        if (handledByCloudFn) return Result.success(Unit)
      }

      val nowMs = System.currentTimeMillis()
      val batch = db.batch()
      targets.forEach { msg ->
        val ref = db.collection("chats").document(chatRoom.id)
          .collection("messages").document(msg.id)
        val updates = buildMap<String, Any> {
          put("deliveryStatus", MessageDeliveryStatus.READ.name)
          put("readBy", FieldValue.arrayUnion(uid))
          if (msg.deliveredAt == null) {
            put("deliveredAt", FieldValue.serverTimestamp())
          }
          if (msg.readAt == null) {
            put("readAt", FieldValue.serverTimestamp())
          }
          if (msg.selfDestructSec > 0 && msg.destructAtMillis <= 0L) {
            put("destructAtMillis", nowMs + msg.selfDestructSec.toLong() * 1000L)
          }
          put("updatedAt", FieldValue.serverTimestamp())
        }
        batch.update(ref, updates)
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun startSelfDestructTimersIfNeeded(
    chatRoom: ChatRoom,
    messages: List<ChatMessage>,
  ): Result<Unit> {
    if (chatRoom.parsedType != ChatType.DIRECT || chatRoom.id.startsWith("local_saved_")) {
      return Result.success(Unit)
    }
    if (auth.currentUser == null) return Result.success(Unit)
    val path = "chats/${chatRoom.id}/messages"
    return try {
      val uid = requireUserId()
      val nowMs = System.currentTimeMillis()
      val targets = messages.filter { msg ->
        msg.id.isNotBlank() &&
          msg.selfDestructSec > 0 &&
          msg.destructAtMillis <= 0L &&
          (msg.authorUid != uid || chatRoom.memberUids.all { it == uid })
      }.take(20)
      if (targets.isEmpty()) return Result.success(Unit)

      val batch = db.batch()
      targets.forEach { msg ->
        val ref = db.collection("chats").document(chatRoom.id)
          .collection("messages").document(msg.id)
        val expiresAt = nowMs + msg.selfDestructSec.toLong() * 1000L
        batch.update(
          ref,
          mapOf(
            "destructAtMillis" to expiresAt,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Self-destruct timer start skipped ($path): ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun deleteExpiredSelfDestructMessages(
    chatRoom: ChatRoom,
    expiredMessages: List<ChatMessage>,
  ): Result<Unit> {
    if (expiredMessages.isEmpty()) return Result.success(Unit)
    val expiredIds = expiredMessages.mapNotNull { it.id.takeIf { id -> id.isNotBlank() } }.distinct()
    if (expiredIds.isEmpty()) return Result.success(Unit)

    if (chatRoom.id.startsWith("local_saved_")) {
      val localUid = auth.currentUser?.uid ?: chatRoom.ownerId
      NovaSecureWipeEngine.scrubDeletedMessages(appContext, localUid, chatRoom.id, expiredIds)
      return Result.success(Unit)
    }

    val path = "chats/${chatRoom.id}/messages"
    return try {
      val uid = requireUserId()
      expiredIds.chunked(20).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { msgId ->
          batch.delete(
            db.collection("chats").document(chatRoom.id)
              .collection("messages").document(msgId),
          )
        }
        batch.commit().await()
      }
      NovaSecureWipeEngine.scrubDeletedMessages(appContext, uid, chatRoom.id, expiredIds)
      invalidateSearchCache(chatRoom.id)

      runCatching {
        val updates = mutableMapOf<String, Any>(
          "lastMessagePreview" to "🔥 Сообщение удалено по таймеру",
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (chatRoom.pinnedMessageId in expiredIds) {
          updates["pinnedMessageId"] = ""
          updates["pinnedMessagePreview"] = ""
          updates["pinnedSenderName"] = ""
        }
        db.collection("chats").document(chatRoom.id).update(updates).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Expired self-destruct cleanup skipped ($path): ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun wipeAllSelfDestructMessagesInChat(chatRoom: ChatRoom): Result<Int> {
    if (chatRoom.parsedType != ChatType.DIRECT) return Result.success(0)
    if (chatRoom.id.startsWith("local_saved_")) {
      val localUid = auth.currentUser?.uid ?: chatRoom.ownerId
      val secretIds = NovaLocalOfflineStore.loadMessages(appContext, localUid)
        .filter { it.selfDestructSec > 0 }
        .map { it.id }
      if (secretIds.isNotEmpty()) {
        NovaSecureWipeEngine.scrubDeletedMessages(appContext, localUid, chatRoom.id, secretIds)
      }
      return Result.success(secretIds.size)
    }

    val path = "chats/${chatRoom.id}/messages"
    return try {
      val uid = requireUserId()
      val snapshot = db.collection("chats").document(chatRoom.id)
        .collection("messages")
        .whereGreaterThan("selfDestructSec", 0)
        .limit(100)
        .get()
        .await()
      val wipedIds = snapshot.documents.map { it.id }.filter { it.isNotBlank() }
      if (wipedIds.isNotEmpty()) {
        wipedIds.chunked(20).forEach { chunk ->
          val batch = db.batch()
          chunk.forEach { msgId ->
            batch.delete(
              db.collection("chats").document(chatRoom.id)
                .collection("messages").document(msgId),
            )
          }
          batch.commit().await()
        }
        NovaSecureWipeEngine.scrubDeletedMessages(appContext, uid, chatRoom.id, wipedIds)
        invalidateSearchCache(chatRoom.id)

        runCatching {
          val updates = mutableMapOf<String, Any>(
            "lastMessagePreview" to "🔥 Секретные сообщения уничтожены",
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          if (chatRoom.pinnedMessageId in wipedIds) {
            updates["pinnedMessageId"] = ""
            updates["pinnedMessagePreview"] = ""
            updates["pinnedSenderName"] = ""
          }
          db.collection("chats").document(chatRoom.id).update(updates).await()
        }
      }
      Result.success(wipedIds.size)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun addCommentToPost(
    chatRoom: ChatRoom,
    message: ChatMessage,
    commentText: String,
    myProfile: DirectoryProfile?,
    encrypt: Boolean = false,
  ): Result<Unit> {
    var path = "chats/${chatRoom.id}/messages/${message.id}/comments"
    return try {
      val uid = requireUserId()
      val clean = commentText.trim()
      require(clean.isNotEmpty()) { "Комментарий не может быть пустым" }
      val encrypted = if (encrypt) E2eeCryptoManager.encryptMessage(clean, chatRoom.id) else null
      val commentRef = db.collection("chats").document(chatRoom.id)
        .collection("messages").document(message.id)
        .collection("comments").document()
      path = commentRef.path

      val payload = buildMap<String, Any> {
        put("chatId", chatRoom.id)
        put("messageId", message.id)
        put("authorUid", uid)
        put("authorName", (myProfile?.displayName ?: "Notechat User").take(80))
        if (!myProfile?.avatarUrl.isNullOrBlank()) {
          put("authorAvatarUrl", myProfile!!.avatarUrl.take(65536))
        }
        put("authorAvatarPreset", (myProfile?.avatarPreset ?: "nova_cyan").take(64))
        put("ciphertext", (encrypted?.ciphertextBase64 ?: clean).take(4000))
        put("iv", (encrypted?.ivBase64 ?: "").take(128))
        put("encrypted", encrypt)
        put("memberUids", message.memberUids.ifEmpty { listOf(uid) })
        put("publicRoom", message.publicRoom)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      commentRef.set(payload).await()

      db.collection("chats").document(chatRoom.id)
        .collection("messages").document(message.id)
        .update(
          mapOf(
            "commentCount" to FieldValue.increment(1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  fun observeBlockedUsers(uid: String): Flow<List<PrivateUserDoc>> = flow {
    if (!isActiveFirebaseSessionFor(uid)) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("users").document(uid).collection("private")
        .snapshots()
        .map { snap ->
          snap.toObjects(PrivateUserDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .filter { it.docType == "BLOCKED_USER" && it.targetUserId.isNotBlank() }
            .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }
        .catch { error ->
          unwrapAndHandle(error, OperationType.LIST, "users/$uid/private", uid)
        },
    )
  }

  suspend fun blockUser(target: DirectoryProfile): Result<Unit> {
    var path = "users"
    return try {
      val uid = requireUserId()
      require(target.userId.isNotBlank() && target.userId != uid) { "Нельзя заблокировать самого себя" }
      val safeId = "block_${sanitizeId(target.userId)}"
      path = "users/$uid/private/$safeId"
      val docRef = db.collection("users").document(uid).collection("private").document(safeId)
      val snap = docRef.get().await()
      if (!snap.exists()) {
        docRef.set(
          mapOf(
            "userId" to uid,
            "docType" to "BLOCKED_USER",
            "targetUserId" to target.userId.take(128),
            "targetDisplayName" to target.displayName.ifBlank { target.novaId }.take(80),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      } else {
        docRef.update(
          mapOf(
            "targetDisplayName" to target.displayName.ifBlank { target.novaId }.take(80),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun unblockUser(targetUserId: String): Result<Unit> {
    var path = "users"
    return try {
      val uid = requireUserId()
      val safeId = "block_${sanitizeId(targetUserId)}"
      path = "users/$uid/private/$safeId"
      db.collection("users").document(uid).collection("private").document(safeId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  fun observeMyReports(uid: String): Flow<List<UserReport>> = flow {
    if (!isActiveFirebaseSessionFor(uid)) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("reports")
        .whereEqualTo("reporterUid", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(UserReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }
        .catch { error ->
          unwrapAndHandle(error, OperationType.LIST, "reports", uid)
        },
    )
  }

  suspend fun submitUserReport(
    target: DirectoryProfile,
    reason: String,
    details: String,
    myProfile: DirectoryProfile?,
  ): Result<Unit> {
    var path = "reports"
    return try {
      val uid = requireUserId()
      require(target.userId.isNotBlank() && target.userId != uid) { "Нельзя отправить репорт на себя" }
      val cleanReason = reason.trim().take(80)
      require(cleanReason.isNotEmpty()) { "Выберите причину жалобы" }

      val docRef = db.collection("reports").document()
      path = docRef.path
      val payload = buildMap<String, Any> {
        put("reporterUid", uid)
        put("reporterName", (myProfile?.displayName ?: "Участник Notechat").take(80))
        put("targetUid", target.userId.take(128))
        put("targetName", target.displayName.ifBlank { target.novaId }.take(80))
        target.novaId.takeIf { it.isNotBlank() }?.let { put("targetNovaId", it.take(32)) }
        put("reason", cleanReason)
        details.trim().take(500).takeIf { it.isNotEmpty() }?.let { put("details", it) }
        put("status", "OPEN")
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun resolveReport(
    reportId: String,
    decision: ReportDecision,
    note: String = "",
  ): Result<Unit> {
    val path = "reports/$reportId"
    return try {
      requireUserId()
      val updates = buildMap<String, Any> {
        put("status", "RESOLVED")
        if (decision != ReportDecision.NONE) {
          put("resolutionDecision", decision.name)
        }
        note.trim().take(300).takeIf { it.isNotEmpty() }?.let { put("resolutionNote", it) }
        put("updatedAt", FieldValue.serverTimestamp())
      }
      db.collection("reports").document(reportId).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  // ==================== Status Stories (24h) ====================

  fun observeActiveStatuses(uid: String): Flow<List<UserStatusStory>> = flow {
    if (!isActiveFirebaseSessionFor(uid)) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("statuses")
        .whereEqualTo("active", true)
        .snapshots()
        .map { snap ->
          val nowMs = System.currentTimeMillis()
          snap.toObjects(UserStatusStory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .filter { !it.isExpired(nowMs) }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }
        .catch { error ->
          unwrapAndHandle(error, OperationType.LIST, "statuses", uid)
        },
    )
  }

  suspend fun publishStatusStory(
    text: String,
    emoji: String,
    backgroundId: String,
    imageUri: Uri?,
    myProfile: DirectoryProfile?,
  ): Result<Unit> {
    var path = "statuses"
    return try {
      val uid = requireUserId()
      val cleanText = text.trim().take(240)
      val cleanEmoji = emoji.trim().take(16).ifBlank { "✨" }
      require(cleanText.isNotEmpty() || imageUri != null) { "Введите текст статуса или добавьте фото" }

      var imageInline = ""
      var imageUrl = ""
      if (imageUri != null) {
        val raw = withContext(NovaPerformanceOptimizer.mediaDispatcher) {
          appContext.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
        }
        if (raw != null && raw.isNotEmpty()) {
          val compressed = withContext(NovaPerformanceOptimizer.mediaDispatcher) {
            compressImageBytesForInline(raw)
          }
          try {
            val docIdTmp = System.currentTimeMillis().toString()
            val ref = FirebaseStorage.getInstance().reference.child("statuses/$uid/$docIdTmp.jpg")
            ref.putBytes(compressed).await()
            imageUrl = ref.downloadUrl.await().toString().take(2048)
          } catch (_: Exception) {
            val b64 = Base64.encodeToString(compressed, Base64.NO_WRAP)
            if (b64.length <= 500_000) {
              imageInline = b64
            }
          }
        }
      }

      val docRef = db.collection("statuses").document()
      path = docRef.path
      val expiresAt = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
      val payload = buildMap<String, Any> {
        put("authorUid", uid)
        put("authorName", (myProfile?.displayName ?: "Notechat User").take(80))
        myProfile?.novaId?.takeIf { it.isNotBlank() }?.let { put("authorNovaId", it.take(32)) }
        if (!myProfile?.avatarUrl.isNullOrBlank()) {
          put("authorAvatarUrl", myProfile!!.avatarUrl.take(65536))
        }
        put("authorAvatarPreset", (myProfile?.avatarPreset ?: "nova_cyan").take(64))
        put("text", cleanText.ifEmpty { "Новый статус" })
        put("emoji", cleanEmoji)
        put("backgroundId", backgroundId.take(40).ifBlank { "aurora" })
        if (imageInline.isNotEmpty()) put("imageInlineBase64", imageInline)
        if (imageUrl.isNotEmpty()) put("imageUrl", imageUrl)
        put("viewedBy", listOf(uid))
        put("active", true)
        put("expiresAtMillis", expiresAt)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun markStatusViewed(story: UserStatusStory): Result<Unit> {
    val path = "statuses/${story.id}"
    return try {
      val uid = requireUserId()
      if (story.id.isBlank() || uid in story.viewedBy) return Result.success(Unit)
      val merged = (story.viewedBy + uid).distinct().take(100)
      db.collection("statuses").document(story.id).update(
        mapOf(
          "viewedBy" to merged,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Unable to mark story viewed: ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun deleteStatusStory(storyId: String): Result<Unit> {
    val path = "statuses/$storyId"
    return try {
      requireUserId()
      db.collection("statuses").document(storyId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // ==================== Audio & Video Calls Signaling ====================

  suspend fun fetchChatRoomById(chatId: String): ChatRoom? {
    if (chatId.isBlank() || auth.currentUser == null) return null
    return runCatching {
      val snap = db.collection("chats").document(chatId).get().await()
      if (snap.exists()) {
        snap.toObject(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      } else {
        null
      }
    }.getOrNull()
  }

  suspend fun fetchCallSessionById(callId: String): NovaCallSession? {
    if (callId.isBlank() || auth.currentUser == null) return null
    return runCatching {
      val snap = db.collection("calls").document(callId).get().await()
      if (snap.exists()) {
        snap.toObject(NovaCallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      } else {
        null
      }
    }.getOrNull()
  }

  fun observeMyCalls(uid: String): Flow<List<NovaCallSession>> = flow {
    if (!isActiveFirebaseSessionFor(uid)) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("calls")
        .whereArrayContains("memberUids", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(NovaCallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
        }
        .catch { error ->
          unwrapAndHandle(error, OperationType.LIST, "calls", uid)
        },
    )
  }

  fun observeCallDocument(callId: String): Flow<NovaCallSession?> = flow {
    if (callId.isBlank() || auth.currentUser == null) {
      emit(null)
      return@flow
    }
    emitAll(
      db.collection("calls").document(callId)
        .snapshots()
        .map { snap ->
          if (snap.exists()) {
            snap.toObject(NovaCallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .catch { error ->
          if (error is CancellationException) throw error
          Log.w(TAG, "Unable to observe call $callId: ${error.message}")
        },
    )
  }

  fun observeCallIceCandidates(callId: String): Flow<List<NovaCallIceCandidate>> = flow {
    if (callId.isBlank() || auth.currentUser == null) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("calls").document(callId).collection("candidates")
        .snapshots()
        .map { snap ->
          snap.toObjects(NovaCallIceCandidate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          if (error is CancellationException) throw error
          Log.w(TAG, "Unable to observe ICE candidates for $callId: ${error.message}")
        },
    )
  }

  suspend fun addCallIceCandidate(
    callId: String,
    sdpMid: String,
    sdpMLineIndex: Int,
    candidate: String,
  ): Result<Unit> {
    if (callId.isBlank() || candidate.isBlank()) return Result.success(Unit)
    val path = "calls/$callId/candidates"
    return try {
      val uid = requireUserId()
      db.collection("calls").document(callId).collection("candidates").document().set(
        mapOf(
          "senderUid" to uid,
          "sdpMid" to sdpMid.take(64),
          "sdpMLineIndex" to sdpMLineIndex.coerceIn(0, 32),
          "candidate" to candidate.take(2048),
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Unable to send ICE candidate ($path): ${e.message}")
      Result.failure(e)
    }
  }

  fun observeGroupCallSignals(callId: String, targetUid: String): Flow<List<NovaGroupCallSignal>> = flow {
    if (callId.isBlank() || targetUid.isBlank() || auth.currentUser == null) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("calls").document(callId).collection("signals")
        .whereEqualTo("targetUid", targetUid)
        .snapshots()
        .map { snap ->
          snap.toObjects(NovaGroupCallSignal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
        }
        .catch { error ->
          if (error is CancellationException) throw error
          Log.w(TAG, "Unable to observe group call signals for $callId: ${error.message}")
        },
    )
  }

  suspend fun sendGroupCallSignal(
    callId: String,
    targetUid: String,
    signalType: String,
    sdp: String = "",
    sdpMid: String = "",
    sdpMLineIndex: Int = 0,
    candidate: String = "",
  ): Result<Unit> {
    if (callId.isBlank() || targetUid.isBlank() || signalType !in listOf("OFFER", "ANSWER", "ICE")) {
      return Result.success(Unit)
    }
    val cleanSdp = sdp.take(24576)
    val cleanCand = candidate.take(2048)
    if (signalType == "ICE" && cleanCand.isBlank()) return Result.success(Unit)
    if ((signalType == "OFFER" || signalType == "ANSWER") && cleanSdp.isBlank()) return Result.success(Unit)
    val path = "calls/$callId/signals"
    return try {
      val uid = requireUserId()
      if (targetUid == uid) return Result.success(Unit)
      db.collection("calls").document(callId).collection("signals").document().set(
        mapOf(
          "senderUid" to uid,
          "targetUid" to targetUid.take(128),
          "signalType" to signalType,
          "sdp" to cleanSdp,
          "sdpMid" to sdpMid.take(64),
          "sdpMLineIndex" to sdpMLineIndex.coerceIn(0, 32),
          "candidate" to cleanCand,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Unable to send group call signal ($path): ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun startCall(
    peer: DirectoryProfile,
    myProfile: DirectoryProfile?,
    callType: CallType,
    sdpOffer: String = "",
  ): Result<NovaCallSession> {
    var path = "calls"
    return try {
      val uid = requireUserId()
      require(peer.userId.isNotBlank() && peer.userId != uid) { "Невозможно позвонить этому контакту" }
      val docRef = db.collection("calls").document()
      path = docRef.path
      val effectiveCallType = CallType.VOICE
      val initialVideoList = emptyList<String>()
      val cleanOffer = sdpOffer.trim().take(24576)
      val payload = buildMap<String, Any> {
        put("callerUid", uid)
        put("callerName", (myProfile?.displayName ?: "Notechat User").take(80))
        myProfile?.novaId?.takeIf { it.isNotBlank() }?.let { put("callerNovaId", it.take(32)) }
        if (!myProfile?.avatarUrl.isNullOrBlank()) {
          put("callerAvatarUrl", myProfile!!.avatarUrl.take(65536))
        }
        put("callerAvatarPreset", (myProfile?.avatarPreset ?: "nova_cyan").take(64))
        put("calleeUid", peer.userId.take(128))
        put("calleeName", peer.displayName.ifBlank { peer.novaId.ifBlank { "Собеседник" } }.take(80))
        peer.novaId.takeIf { it.isNotBlank() }?.let { put("calleeNovaId", it.take(32)) }
        if (peer.avatarUrl.isNotBlank()) {
          put("calleeAvatarUrl", peer.avatarUrl.take(65536))
        }
        put("calleeAvatarPreset", peer.avatarPreset.ifBlank { "nova_indigo" }.take(64))
        put("memberUids", listOf(uid, peer.userId))
        put("callType", effectiveCallType.name)
        put("status", CallStatus.RINGING.name)
        put("mutedByUids", emptyList<String>())
        put("videoEnabledByUids", initialVideoList)
        put("durationSec", 0L)
        if (cleanOffer.isNotEmpty()) {
          put("sdpOffer", cleanOffer)
          put("offerByUid", uid)
        }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      docRef.set(payload).await()
      Result.success(
        NovaCallSession(
          id = docRef.id,
          callerUid = uid,
          callerName = myProfile?.displayName ?: "Notechat User",
          callerNovaId = myProfile?.novaId.orEmpty(),
          callerAvatarUrl = myProfile?.avatarUrl.orEmpty(),
          callerAvatarPreset = myProfile?.avatarPreset ?: "nova_cyan",
          calleeUid = peer.userId,
          calleeName = peer.displayName.ifBlank { peer.novaId },
          calleeNovaId = peer.novaId,
          calleeAvatarUrl = peer.avatarUrl,
          calleeAvatarPreset = peer.avatarPreset.ifBlank { "nova_indigo" },
          memberUids = listOf(uid, peer.userId),
          callType = effectiveCallType.name,
          status = CallStatus.RINGING.name,
          videoEnabledByUids = initialVideoList,
          sdpOffer = cleanOffer,
          offerByUid = if (cleanOffer.isNotEmpty()) uid else "",
        ),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun startGroupCall(
    chatRoom: ChatRoom,
    myProfile: DirectoryProfile?,
    sdpOffer: String = "",
  ): Result<NovaCallSession> {
    var path = "calls"
    return try {
      val uid = requireUserId()
      require(chatRoom.parsedType == ChatType.GROUP || chatRoom.parsedType == ChatType.CHANNEL) {
        "Аудиокомнаты доступны в группах и каналах"
      }
      val isChannel = chatRoom.parsedType == ChatType.CHANNEL
      val callerDisplay = (myProfile?.displayName ?: "Участник").ifBlank { "Участник" }.take(80)
      val members = (chatRoom.memberUids + uid).filter { it.isNotBlank() }.distinct().take(50)
      val activeNames = mapOf(uid to callerDisplay)
      val docRef = db.collection("calls").document()
      path = docRef.path
      val cleanOffer = sdpOffer.trim().take(24576)
      val roomFallbackTitle = if (isChannel) "Аудиоэфир" else "Групповой звонок"
      val roomFallbackChatTitle = if (isChannel) "Канал" else "Группа"
      val payload = buildMap<String, Any> {
        put("callerUid", uid)
        put("callerName", callerDisplay)
        myProfile?.novaId?.takeIf { it.isNotBlank() }?.let { put("callerNovaId", it.take(32)) }
        if (!myProfile?.avatarUrl.isNullOrBlank()) {
          put("callerAvatarUrl", myProfile!!.avatarUrl.take(65536))
        }
        put("callerAvatarPreset", (myProfile?.avatarPreset ?: "nova_cyan").take(64))
        put("calleeUid", chatRoom.id.take(128))
        put("calleeName", chatRoom.title.ifBlank { roomFallbackTitle }.take(80))
        put("calleeAvatarPreset", chatRoom.avatarPreset.ifBlank { "nova_indigo" }.take(64))
        put("memberUids", members)
        put("callType", CallType.VOICE.name)
        put("status", CallStatus.ACTIVE.name)
        put("groupCall", true)
        put("chatId", chatRoom.id.take(128))
        put("chatTitle", chatRoom.title.ifBlank { roomFallbackChatTitle }.take(100))
        put("activeParticipantUids", listOf(uid))
        put("activeParticipantNames", activeNames)
        put("mutedByUids", emptyList<String>())
        put("videoEnabledByUids", emptyList<String>())
        put("durationSec", 0L)
        if (cleanOffer.isNotEmpty()) {
          put("sdpOffer", cleanOffer)
          put("offerByUid", uid)
        }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      docRef.set(payload).await()
      Result.success(
        NovaCallSession(
          id = docRef.id,
          callerUid = uid,
          callerName = callerDisplay,
          callerNovaId = myProfile?.novaId.orEmpty(),
          callerAvatarUrl = myProfile?.avatarUrl.orEmpty(),
          callerAvatarPreset = myProfile?.avatarPreset ?: "nova_cyan",
          calleeUid = chatRoom.id,
          calleeName = chatRoom.title.ifBlank { roomFallbackTitle },
          calleeAvatarPreset = chatRoom.avatarPreset.ifBlank { "nova_indigo" },
          memberUids = members,
          callType = CallType.VOICE.name,
          status = CallStatus.ACTIVE.name,
          groupCall = true,
          chatId = chatRoom.id,
          chatTitle = chatRoom.title.ifBlank { roomFallbackChatTitle },
          activeParticipantUids = listOf(uid),
          activeParticipantNames = activeNames,
          sdpOffer = cleanOffer,
          offerByUid = if (cleanOffer.isNotEmpty()) uid else "",
        ),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun inviteUserToGroupCall(
    callSession: NovaCallSession,
    inviteeUid: String,
  ): Result<Unit> {
    val path = "calls/${callSession.id}"
    return try {
      val cleanInvitee = inviteeUid.trim()
      require(callSession.groupCall) { "Приглашения доступны только в голосовых комнатах" }
      require(cleanInvitee.isNotBlank()) { "Не выбран участник для приглашения" }
      val nextMembers = (callSession.memberUids + cleanInvitee)
        .filter { it.isNotBlank() }
        .distinct()
        .take(50)
      if (cleanInvitee !in callSession.memberUids) {
        db.collection("calls").document(callSession.id).update(
          mapOf(
            "memberUids" to nextMembers,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun joinGroupCall(
    callSession: NovaCallSession,
    myDisplayName: String,
    sdpAnswer: String = "",
  ): Result<Unit> {
    val path = "calls/${callSession.id}"
    return try {
      val uid = requireUserId()
      val nextActive = (callSession.resolvedActiveParticipantUids + uid).distinct().take(50)
      val nextNames = callSession.activeParticipantNames.toMutableMap().apply {
        put(uid, myDisplayName.ifBlank { "Участник" }.take(60))
      }
      val updates = buildMap<String, Any> {
        put("status", CallStatus.ACTIVE.name)
        put("activeParticipantUids", nextActive)
        put("activeParticipantNames", nextNames)
        if (sdpAnswer.isNotBlank()) {
          put("sdpAnswer", sdpAnswer.take(24576))
        }
        put("updatedAt", FieldValue.serverTimestamp())
      }
      db.collection("calls").document(callSession.id).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun leaveOrEndGroupCall(
    callSession: NovaCallSession,
    durationSec: Long,
    forceEndAll: Boolean = false,
  ): Result<Unit> {
    val path = "calls/${callSession.id}"
    return try {
      val uid = requireUserId()
      val remaining = if (forceEndAll) {
        emptyList()
      } else {
        callSession.resolvedActiveParticipantUids.filterNot { it == uid }
      }
      val shouldEnd = remaining.isEmpty() || forceEndAll
      val nextNames = callSession.activeParticipantNames.filterKeys { it in remaining }
      val updates = buildMap<String, Any> {
        put("activeParticipantUids", remaining)
        put("activeParticipantNames", nextNames)
        put("mutedByUids", callSession.mutedByUids.filterNot { it == uid })
        if (shouldEnd) {
          put("status", CallStatus.ENDED.name)
          put("endedByUid", uid)
          put("durationSec", durationSec.coerceIn(0L, 86400L))
        }
        put("updatedAt", FieldValue.serverTimestamp())
      }
      db.collection("calls").document(callSession.id).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateCallOffer(callId: String, sdpOffer: String): Result<Unit> {
    if (callId.isBlank() || sdpOffer.isBlank()) return Result.success(Unit)
    val path = "calls/$callId"
    return try {
      val uid = requireUserId()
      db.collection("calls").document(callId).update(
        mapOf(
          "sdpOffer" to sdpOffer.take(24576),
          "offerByUid" to uid,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Unable to update call offer: ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun updateCallAnswer(callId: String, sdpAnswer: String): Result<Unit> {
    if (callId.isBlank() || sdpAnswer.isBlank()) return Result.success(Unit)
    val path = "calls/$callId"
    return try {
      requireUserId()
      db.collection("calls").document(callId).update(
        mapOf(
          "sdpAnswer" to sdpAnswer.take(24576),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Unable to update call answer: ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun acceptCall(callSession: NovaCallSession, sdpAnswer: String = ""): Result<Unit> {
    val path = "calls/${callSession.id}"
    return try {
      val uid = requireUserId()
      val updatedVideo = emptyList<String>()
      val updates = buildMap<String, Any> {
        put("status", CallStatus.ACTIVE.name)
        put("videoEnabledByUids", updatedVideo)
        if (sdpAnswer.isNotBlank()) {
          put("sdpAnswer", sdpAnswer.take(24576))
        }
        put("updatedAt", FieldValue.serverTimestamp())
      }
      db.collection("calls").document(callSession.id).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun endOrDeclineCall(
    callSession: NovaCallSession,
    status: CallStatus,
    durationSec: Long,
  ): Result<Unit> {
    val path = "calls/${callSession.id}"
    return try {
      val uid = requireUserId()
      db.collection("calls").document(callSession.id).update(
        mapOf(
          "status" to status.name,
          "endedByUid" to uid,
          "durationSec" to durationSec.coerceIn(0L, 86400L),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateCallMediaState(
    callSession: NovaCallSession,
    micMuted: Boolean,
    videoEnabled: Boolean,
  ): Result<Unit> {
    val path = "calls/${callSession.id}"
    return try {
      val uid = requireUserId()
      val nextMuted = if (micMuted) (callSession.mutedByUids + uid).distinct() else callSession.mutedByUids.filter { it != uid }
      val nextVideo = if (videoEnabled) (callSession.videoEnabledByUids + uid).distinct() else callSession.videoEnabledByUids.filter { it != uid }
      val cap = if (callSession.groupCall) 50 else 2
      db.collection("calls").document(callSession.id).update(
        mapOf(
          "mutedByUids" to nextMuted.take(cap),
          "videoEnabledByUids" to nextVideo.take(cap),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Unable to update call media flags: ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun resetAiConversation(chatRoom: ChatRoom): Result<Unit> {
    val path = "chats/${chatRoom.id}/messages"
    return try {
      val uid = requireUserId()
      val msgDocs = db.collection("chats").document(chatRoom.id)
        .collection("messages")
        .whereArrayContains("memberUids", uid)
        .get()
        .await()
      msgDocs.documents.forEach { doc ->
        if (doc.getString("authorUid") == uid && doc.id != "welcome_ai") {
          doc.reference.delete().await()
        }
      }
      db.collection("chats").document(chatRoom.id).update(
        mapOf(
          "lastMessagePreview" to "Диалог с SpeakAI сброшен",
          "lastMessageSenderName" to "SpeakAI",
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteCurrentUserAccount(): Result<DeleteAccountOutcome> {
    var path = "directory"
    return try {
      val user = auth.currentUser ?: return Result.success(DeleteAccountOutcome.Deleted)
      val uid = user.uid

      // 1. Delete owner-only private docs
      path = "users/$uid/private"
      val privDocs = db.collection("users").document(uid).collection("private").get().await()
      privDocs.documents.forEach { doc -> doc.reference.delete().await() }

      // 2. Delete reports authored by this user
      path = "reports"
      val myReportDocs = db.collection("reports").whereEqualTo("reporterUid", uid).get().await()
      myReportDocs.documents.forEach { doc -> doc.reference.delete().await() }

      // 3. Delete personal SpeakAI room and messages authored by user
      val aiChatId = "ai_${sanitizeId(uid)}"
      path = "chats/$aiChatId"
      val aiRef = db.collection("chats").document(aiChatId)
      val aiSnap = aiRef.get().await()
      if (aiSnap.exists()) {
        val msgDocs = aiRef.collection("messages").whereEqualTo("memberUids", listOf(uid)).get().await()
        msgDocs.documents.forEach { doc ->
          if (doc.getString("authorUid") == uid) {
            doc.reference.delete().await()
          }
        }
        if (aiSnap.getString("ownerId") == uid) {
          aiRef.delete().await()
        }
      }

      // 4. Delete directory profile
      path = "directory/$uid"
      val dirRef = db.collection("directory").document(uid)
      if (dirRef.get().await().exists()) {
        dirRef.delete().await()
      }

      // 5. Best-effort avatar & backup cleanup in Storage
      try {
        FirebaseStorage.getInstance().reference.child("avatars/$uid.jpg").delete().await()
      } catch (_: Exception) {
        // Ignore if no Storage file exists
      }
      try {
        FirebaseStorage.getInstance().reference.child("backups/$uid/$CLOUD_BACKUP_FILE_NAME").delete().await()
      } catch (_: Exception) {
        // Ignore if no backup exists
      }

      // 6. Clear local history cache & delete Firebase Auth account (may require recent login)
      NovaLocalChatHistoryCache.clearForUser(appContext, uid)
      try {
        user.delete().await()
        Result.success(DeleteAccountOutcome.Deleted)
      } catch (_: FirebaseAuthRecentLoginRequiredException) {
        Result.success(DeleteAccountOutcome.RequiresRecentLogin)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun createEncryptedCloudBackup(
    uid: String,
    chatRooms: List<ChatRoom>,
    sharedKeyByChatId: Map<String, ByteArray>,
    passphrase: String,
    onProgress: (Float) -> Unit = {},
  ): Result<CloudBackupSummary> {
    if (uid.isBlank()) {
      return Result.failure(IllegalArgumentException("Войдите в аккаунт для создания резервной копии"))
    }
    if (auth.currentUser?.uid != uid) {
      return Result.failure(IllegalStateException("Облачный бэкап в Firebase Storage доступен после входа в Google-аккаунт"))
    }
    return try {
      onProgress(0.05f)
      val prefs = NovaPreferences(appContext)
      val (pubKey, privKey) = prefs.ensureIdentityKeyPair(uid)
      val keyFingerprint = E2eeCryptoManager.computeKeyFingerprint(pubKey)
      val settingsSnapshot = prefs.exportCloudBackupSnapshot(uid)

      val localCached = NovaLocalChatHistoryCache.loadAllChatsForUser(appContext, uid)
      val localSavedMsgs = NovaLocalOfflineStore.loadMessages(appContext, uid)
      val roomsById = LinkedHashMap<String, ChatRoom>()
      chatRooms.forEach { if (it.id.isNotBlank()) roomsById[it.id] = it }

      val messagesByRoom = LinkedHashMap<String, List<ChatMessage>>()
      val nowMs = System.currentTimeMillis()
      val totalRooms = roomsById.size.coerceAtLeast(1)
      var processedRooms = 0

      for (room in roomsById.values) {
        val fetched = if (room.id.startsWith("local_saved_")) {
          localSavedMsgs
        } else {
          val liveMsgs = runCatching {
            val baseQ = db.collection("chats").document(room.id).collection("messages")
            val q = if (room.publicRoom) baseQ.whereEqualTo("publicRoom", true) else baseQ.whereArrayContains("memberUids", uid)
            q.orderBy("createdAt", Query.Direction.DESCENDING)
              .limit(400L)
              .get()
              .await()
              .toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          }.getOrDefault(emptyList())
          val merged = LinkedHashMap<String, ChatMessage>()
          localCached[room.id].orEmpty().forEach { merged[it.id] = it }
          liveMsgs.forEach { merged[it.id] = it }
          merged.values.toList()
        }.filterNot { it.isExpiredAt(nowMs) }

        val sharedKey = sharedKeyByChatId[room.id]
        val portableMsgs = fetched.map { m ->
          val plainBody = if (m.encrypted) {
            runCatching {
              E2eeCryptoManager.decryptMessage(
                ciphertextBase64 = m.ciphertext,
                ivBase64 = m.iv,
                chatId = room.id,
                keyBytes = sharedKey,
              )
            }.getOrDefault(m.ciphertext)
          } else {
            m.ciphertext
          }
          m.copy(
            ciphertext = plainBody,
            iv = "",
            encrypted = false,
          )
        }.sortedBy { it.createdAt?.toDate()?.time ?: 0L }

        if (portableMsgs.isNotEmpty() || room.parsedType == ChatType.DIRECT || room.parsedType == ChatType.GROUP) {
          messagesByRoom[room.id] = portableMsgs
        }
        processedRooms++
        onProgress(0.08f + 0.42f * (processedRooms.toFloat() / totalRooms.toFloat()))
      }

      // Include any locally cached chats not in current rooms list
      localCached.forEach { (chatId, list) ->
        if (chatId !in messagesByRoom && list.isNotEmpty()) {
          val active = list.filterNot { it.isExpiredAt(nowMs) }
          if (active.isNotEmpty()) {
            messagesByRoom[chatId] = active
          }
        }
      }

      val createdAtMillis = System.currentTimeMillis()
      val totalMessages = messagesByRoom.values.sumOf { it.size }
      val chatsArray = JSONArray()
      roomsById.values.forEach { room ->
        chatsArray.put(
          JSONObject().apply {
            put("id", room.id)
            put("chatType", room.chatType)
            put("title", room.title)
            put("description", room.description)
            put("ownerId", room.ownerId)
            put("memberUids", JSONArray(room.memberUids))
            put("publicRoom", room.publicRoom)
            put("username", room.username)
            put("inviteCode", room.inviteCode)
            put("avatarPreset", room.avatarPreset)
            put("lastMessagePreview", room.lastMessagePreview)
            put("lastMessageSenderName", room.lastMessageSenderName)
            put("encryptionAlgorithm", room.encryptionAlgorithm)
            put("keyFingerprint", room.keyFingerprint)
          },
        )
      }

      val historiesObj = JSONObject()
      messagesByRoom.forEach { (chatId, list) ->
        val msgArr = JSONArray()
        list.forEach { m ->
          val reactionsObj = JSONObject().apply {
            m.reactions.forEach { (k, v) -> put(k, JSONArray(v)) }
          }
          val pollVotesObj = JSONObject().apply {
            m.pollVotes.forEach { (k, v) -> put(k, JSONArray(v)) }
          }
          msgArr.put(
            JSONObject().apply {
              put("id", m.id)
              put("chatId", m.chatId.ifBlank { chatId })
              put("authorUid", m.authorUid)
              put("senderId", m.senderId)
              put("senderName", m.senderName)
              put("senderNovaId", m.senderNovaId)
              put("senderAvatarPreset", m.senderAvatarPreset)
              put("senderType", m.senderType)
              put("messageType", m.messageType)
              put("ciphertext", m.ciphertext)
              put("stickerId", m.stickerId)
              put("gameId", m.gameId)
              put("mediaUrl", m.mediaUrl)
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
              put("createdAtMs", m.createdAt?.toDate()?.time ?: createdAtMillis)
            },
          )
        }
        historiesObj.put(chatId, msgArr)
      }

      onProgress(0.55f)
      val bundleJson = JSONObject().apply {
        put("version", 2)
        put("uid", uid)
        put("createdAtMillis", createdAtMillis)
        put(
          "e2eeIdentity",
          JSONObject().apply {
            put("publicKey", pubKey)
            put("privateKey", privKey)
            put("fingerprint", keyFingerprint)
          },
        )
        put("settings", settingsSnapshot)
        put("chats", chatsArray)
        put("messagesByChat", historiesObj)
      }.toString()

      val encryptedArchiveBytes = withContext(NovaPerformanceOptimizer.cryptoDispatcher) {
        E2eeCryptoManager.encryptCloudBackupBundle(
          bundleJson = bundleJson,
          passphrase = passphrase,
          scopeUid = uid,
        )
      }
      onProgress(0.65f)

      val storagePath = "backups/$uid/$CLOUD_BACKUP_FILE_NAME"
      val storageRef = FirebaseStorage.getInstance().reference.child(storagePath)
      val metadata = StorageMetadata.Builder()
        .setContentType("application/octet-stream")
        .setCustomMetadata("createdAtMillis", createdAtMillis.toString())
        .setCustomMetadata("chatCount", roomsById.size.toString())
        .setCustomMetadata("messageCount", totalMessages.toString())
        .setCustomMetadata("keyFingerprint", keyFingerprint)
        .build()

      storageRef.putBytes(encryptedArchiveBytes, metadata)
        .addOnProgressListener { snap ->
          val total = snap.totalByteCount.coerceAtLeast(1L)
          val frac = snap.bytesTransferred.toFloat() / total.toFloat()
          onProgress((0.65f + 0.34f * frac).coerceIn(0.65f, 0.99f))
        }
        .await()
      onProgress(1.0f)

      val summary = CloudBackupSummary(
        createdAtMillis = createdAtMillis,
        chatCount = roomsById.size,
        messageCount = totalMessages,
        sizeBytes = encryptedArchiveBytes.size.toLong(),
        keyFingerprint = keyFingerprint,
        storagePath = storagePath,
      )
      prefs.saveCloudBackupMetadata(uid, summary)
      Result.success(summary)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Cloud backup creation failed", e)
      Result.failure(e)
    }
  }

  suspend fun fetchCloudBackupMetadata(uid: String): Result<CloudBackupSummary?> {
    if (uid.isBlank() || auth.currentUser?.uid != uid) {
      return Result.success(null)
    }
    val storagePath = "backups/$uid/$CLOUD_BACKUP_FILE_NAME"
    return try {
      val meta = FirebaseStorage.getInstance().reference.child(storagePath).metadata.await()
      val summary = CloudBackupSummary(
        createdAtMillis = meta.getCustomMetadata("createdAtMillis")?.toLongOrNull()
          ?: meta.updatedTimeMillis,
        chatCount = meta.getCustomMetadata("chatCount")?.toIntOrNull() ?: 0,
        messageCount = meta.getCustomMetadata("messageCount")?.toIntOrNull() ?: 0,
        sizeBytes = meta.sizeBytes,
        keyFingerprint = meta.getCustomMetadata("keyFingerprint").orEmpty(),
        storagePath = storagePath,
      )
      NovaPreferences(appContext).saveCloudBackupMetadata(uid, summary)
      Result.success(summary)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      val msg = (e.message ?: "").lowercase()
      if (msg.contains("does not exist") || msg.contains("object not found") || msg.contains("404")) {
        Result.success(null)
      } else {
        Result.failure(e)
      }
    }
  }

  suspend fun restoreEncryptedCloudBackup(
    uid: String,
    passphrase: String,
    onProgress: (Float) -> Unit = {},
  ): Result<CloudBackupRestoreResult> {
    if (uid.isBlank() || auth.currentUser?.uid != uid) {
      return Result.failure(IllegalStateException("Восстановление из Firebase Storage требует входа в Google-аккаунт"))
    }
    return try {
      onProgress(0.12f)
      val storagePath = "backups/$uid/$CLOUD_BACKUP_FILE_NAME"
      val storageRef = FirebaseStorage.getInstance().reference.child(storagePath)
      val archiveBytes = storageRef.getBytes(MAX_CLOUD_BACKUP_DOWNLOAD_BYTES).await()
      onProgress(0.45f)
      val plainJson = withContext(NovaPerformanceOptimizer.cryptoDispatcher) {
        E2eeCryptoManager.decryptCloudBackupBundle(archiveBytes, passphrase)
      }
      onProgress(0.68f)
      val bundle = JSONObject(plainJson)
      val bundleUid = bundle.optString("uid")
      require(bundleUid.isBlank() || bundleUid == uid) {
        "Резервная копия принадлежит другому аккаунту"
      }

      val prefs = NovaPreferences(appContext)
      val e2eeObj = bundle.getJSONObject("e2eeIdentity")
      val pubKey = e2eeObj.getString("publicKey")
      val privKey = e2eeObj.getString("privateKey")
      val fingerprint = e2eeObj.optString("fingerprint").ifBlank {
        E2eeCryptoManager.computeKeyFingerprint(pubKey)
      }
      prefs.restoreIdentityKeyPair(uid, pubKey, privKey)

      // Publish restored public key to user directory
      runCatching {
        db.collection("directory").document(uid).update(
          mapOf(
            "publicKey" to pubKey,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }

      val settingsObj = bundle.optJSONObject("settings")
      if (settingsObj != null) {
        prefs.restoreCloudBackupSnapshot(uid, settingsObj)
      }

      val nowMs = System.currentTimeMillis()
      val restoredRooms = mutableListOf<ChatRoom>()
      val chatsArr = bundle.optJSONArray("chats") ?: JSONArray()
      for (i in 0 until chatsArr.length()) {
        val cObj = chatsArr.optJSONObject(i) ?: continue
        val cid = cObj.optString("id")
        if (cid.isBlank()) continue
        val membersArr = cObj.optJSONArray("memberUids") ?: JSONArray()
        val memberUids = List(membersArr.length()) { idx -> membersArr.optString(idx) }.filter { it.isNotBlank() }
        restoredRooms.add(
          ChatRoom(
            id = cid,
            chatType = cObj.optString("chatType", ChatType.DIRECT.name),
            title = cObj.optString("title", "Чат"),
            description = cObj.optString("description"),
            ownerId = cObj.optString("ownerId"),
            memberUids = memberUids,
            publicRoom = cObj.optBoolean("publicRoom", false),
            username = cObj.optString("username"),
            inviteCode = cObj.optString("inviteCode"),
            avatarPreset = cObj.optString("avatarPreset", "nova_cyan"),
            lastMessagePreview = cObj.optString("lastMessagePreview"),
            lastMessageSenderName = cObj.optString("lastMessageSenderName"),
            encryptionAlgorithm = cObj.optString("encryptionAlgorithm", "AES-256-GCM"),
            keyFingerprint = cObj.optString("keyFingerprint"),
          ),
        )
      }
      NovaLocalChatHistoryCache.saveRestoredRooms(appContext, uid, restoredRooms)

      onProgress(0.82f)
      val restoredMessagesByChat = LinkedHashMap<String, List<ChatMessage>>()
      val historiesObj = bundle.optJSONObject("messagesByChat") ?: JSONObject()
      val keys = historiesObj.keys()
      while (keys.hasNext()) {
        val chatId = keys.next()
        val msgArr = historiesObj.optJSONArray(chatId) ?: continue
        val list = buildList {
          for (j in 0 until msgArr.length()) {
            val mObj = msgArr.optJSONObject(j) ?: continue
            val msgId = mObj.optString("id")
            if (msgId.isBlank()) continue
            val pollOptsArr = mObj.optJSONArray("pollOptions")
            val pollOpts = if (pollOptsArr != null) {
              List(pollOptsArr.length()) { idx -> pollOptsArr.optString(idx) }.filter { it.isNotBlank() }
            } else {
              emptyList()
            }
            val reactionsObj = mObj.optJSONObject("reactions")
            val reactionsMap = buildMap<String, List<String>> {
              reactionsObj?.keys()?.forEach { rk ->
                val listArr = reactionsObj.optJSONArray(rk)
                if (listArr != null) {
                  put(rk, List(listArr.length()) { idx -> listArr.optString(idx) }.filter { it.isNotBlank() })
                }
              }
            }
            val pollVotesObj = mObj.optJSONObject("pollVotes")
            val pollVotesMap = buildMap<String, List<String>> {
              pollVotesObj?.keys()?.forEach { vk ->
                val listArr = pollVotesObj.optJSONArray(vk)
                if (listArr != null) {
                  put(vk, List(listArr.length()) { idx -> listArr.optString(idx) }.filter { it.isNotBlank() })
                }
              }
            }
            val reactionEmojisArr = mObj.optJSONArray("reactionEmojis")
            val reactionEmojis = if (reactionEmojisArr != null) {
              List(reactionEmojisArr.length()) { idx -> reactionEmojisArr.optString(idx) }.filter { it.isNotBlank() }
            } else {
              reactionsMap.keys.toList()
            }
            val readByArr = mObj.optJSONArray("readBy")
            val readBy = if (readByArr != null) {
              List(readByArr.length()) { idx -> readByArr.optString(idx) }.filter { it.isNotBlank() }
            } else {
              listOf(uid)
            }
            val createdMs = mObj.optLong("createdAtMs", nowMs)
            val msg = ChatMessage(
              id = msgId,
              chatId = mObj.optString("chatId", chatId),
              authorUid = mObj.optString("authorUid"),
              senderId = mObj.optString("senderId"),
              senderName = mObj.optString("senderName"),
              senderNovaId = mObj.optString("senderNovaId"),
              senderAvatarPreset = mObj.optString("senderAvatarPreset", "nova_cyan"),
              senderType = mObj.optString("senderType", SenderType.USER.name),
              messageType = mObj.optString("messageType", MessageType.TEXT.name),
              ciphertext = mObj.optString("ciphertext"),
              iv = "",
              stickerId = mObj.optString("stickerId"),
              gameId = mObj.optString("gameId"),
              mediaUrl = mObj.optString("mediaUrl"),
              mediaFileName = mObj.optString("mediaFileName"),
              mediaMimeType = mObj.optString("mediaMimeType"),
              mediaDurationMs = mObj.optLong("mediaDurationMs", 0L),
              mediaSizeBytes = mObj.optLong("mediaSizeBytes", 0L),
              pollQuestion = mObj.optString("pollQuestion"),
              pollOptions = pollOpts,
              pollVotes = pollVotesMap,
              pollMultipleChoice = mObj.optBoolean("pollMultipleChoice", false),
              reactions = reactionsMap,
              reactionEmojis = reactionEmojis,
              replyToMessageId = mObj.optString("replyToMessageId"),
              replyToSenderName = mObj.optString("replyToSenderName"),
              replyToPreview = mObj.optString("replyToPreview"),
              forwardedFromName = mObj.optString("forwardedFromName"),
              edited = mObj.optBoolean("edited", false),
              selfDestructSec = mObj.optInt("selfDestructSec", 0),
              destructAtMillis = mObj.optLong("destructAtMillis", 0L),
              deliveryStatus = mObj.optString("deliveryStatus", MessageDeliveryStatus.READ.name),
              readBy = readBy,
              createdAt = Timestamp(Date(createdMs)),
              encrypted = false,
            )
            if (!msg.isExpiredAt(nowMs)) {
              add(msg)
            }
          }
        }
        restoredMessagesByChat[chatId] = list
        if (chatId.startsWith("local_saved_")) {
          NovaLocalOfflineStore.replaceAllMessages(appContext, uid, list)
        } else {
          NovaLocalChatHistoryCache.replaceChatMessages(appContext, uid, chatId, list)
        }
      }
      onProgress(1.0f)

      val createdAtMillis = bundle.optLong("createdAtMillis", System.currentTimeMillis())
      val totalMsgs = restoredMessagesByChat.values.sumOf { it.size }
      val summary = CloudBackupSummary(
        createdAtMillis = createdAtMillis,
        chatCount = restoredRooms.size,
        messageCount = totalMsgs,
        sizeBytes = archiveBytes.size.toLong(),
        keyFingerprint = fingerprint,
        storagePath = storagePath,
      )
      prefs.saveCloudBackupMetadata(uid, summary)
      Result.success(
        CloudBackupRestoreResult(
          summary = summary,
          restoredRooms = restoredRooms,
          restoredMessagesByChatId = restoredMessagesByChat,
          restoredPublicKey = pubKey,
          keyFingerprint = fingerprint,
        ),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Cloud backup restore failed", e)
      Result.failure(e)
    }
  }

  suspend fun deleteCloudBackup(uid: String): Result<Unit> {
    if (uid.isBlank() || auth.currentUser?.uid != uid) {
      return Result.failure(IllegalStateException("Требуется авторизация Google"))
    }
    return try {
      val ref = FirebaseStorage.getInstance().reference.child("backups/$uid/$CLOUD_BACKUP_FILE_NAME")
      runCatching { ref.delete().await() }
      NovaPreferences(appContext).saveCloudBackupMetadata(uid, null)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  data class StickerCloudRestoreResult(
    val packs: List<CustomStickerPack>,
    val favorites: List<CustomStickerItem>,
    val autoSyncEnabled: Boolean,
    val updatedAtMs: Long,
  )

  suspend fun backupCustomStickerPacksToFirestore(
    uid: String,
    packs: List<CustomStickerPack>,
    favorites: List<CustomStickerItem> = emptyList(),
    autoSyncEnabled: Boolean = false,
  ): Result<Pair<Int, Long>> {
    if (!isActiveFirebaseSessionFor(uid)) {
      return Result.failure(IllegalStateException("Войдите в Google-аккаунт для облачного бэкапа стикеров"))
    }
    val collectionPath = "users/$uid/sticker_backups"
    val colRef = db.collection("users").document(uid).collection("sticker_backups")
    return try {
      val limitedPacks = packs.filter { it.id.isNotBlank() && it.title.isNotBlank() }
        .distinctBy { it.id }
        .take(com.example.data.model.StickerPackJsonCodec.MAX_PACKS)
      val existingDocs = colRef.get().await().documents
      val desiredDocIds = mutableSetOf("meta")
      val uploadedPackIds = mutableListOf<String>()

      for (pack in limitedPacks) {
        val docId = com.example.data.model.StickerPackJsonCodec.backupDocIdForPack(pack.id)
        val packJson = com.example.data.model.StickerPackJsonCodec.encodeSinglePack(pack)
        if (packJson.toByteArray(Charsets.UTF_8).size > 880_000) {
          throw IllegalStateException("Набор «${pack.title}» превышает лимит облачного документа (880 КБ). Уменьшите число фото/GIF.")
        }
        val payload = hashMapOf(
          "userId" to uid,
          "kind" to "PACK",
          "packId" to pack.id.take(48),
          "packJson" to packJson,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        colRef.document(docId).set(payload).await()
        desiredDocIds.add(docId)
        uploadedPackIds.add(pack.id.take(48))
      }

      // Remove stale per-pack docs that no longer exist locally
      for (doc in existingDocs) {
        if (doc.id !in desiredDocIds && doc.id != "meta") {
          runCatching { colRef.document(doc.id).delete().await() }
        }
      }

      val rawFavJson = com.example.data.model.encodePortableFavoriteStickersJson(favorites)
      val safeFavJson = if (rawFavJson.toByteArray(Charsets.UTF_8).size <= 380_000) {
        rawFavJson
      } else {
        com.example.data.model.encodePortableFavoriteStickersJson(favorites.filter { it.inlineBase64.isBlank() })
      }
      val metaPayload = hashMapOf(
        "userId" to uid,
        "kind" to "MANIFEST",
        "packIds" to uploadedPackIds,
        "packCount" to uploadedPackIds.size,
        "favoritesJson" to safeFavJson,
        "autoSyncEnabled" to autoSyncEnabled,
        "schemaVersion" to 1,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      colRef.document("meta").set(metaPayload).await()
      val nowMs = System.currentTimeMillis()
      Result.success(uploadedPackIds.size to nowMs)
    } catch (e: CancellationException) {
      throw e
    } catch (e: FirebaseFirestoreException) {
      handleFirestoreError(e, OperationType.WRITE, "$collectionPath/meta")
      Result.failure(e)
    } catch (e: Exception) {
      Log.e(TAG, "Sticker pack Firestore backup failed", e)
      Result.failure(e)
    }
  }

  suspend fun restoreCustomStickerPacksFromFirestore(uid: String): Result<StickerCloudRestoreResult> {
    if (!isActiveFirebaseSessionFor(uid)) {
      return Result.failure(IllegalStateException("Войдите в Google-аккаунт для восстановления стикеров"))
    }
    val collectionPath = "users/$uid/sticker_backups"
    val colRef = db.collection("users").document(uid).collection("sticker_backups")
    return try {
      val snapshot = colRef.get().await()
      val metaDoc = snapshot.documents.firstOrNull { it.id == "meta" }
      val favoritesJson = metaDoc?.getString("favoritesJson").orEmpty()
      val favorites = if (favoritesJson.isNotBlank()) {
        com.example.data.model.decodePortableFavoriteStickersJson(favoritesJson)
      } else {
        emptyList()
      }
      val autoSyncEnabled = metaDoc?.getBoolean("autoSyncEnabled") ?: false
      val updatedAtMs = metaDoc?.getTimestamp("updatedAt")?.toDate()?.time ?: 0L
      val restoredPacks = snapshot.documents
        .filter { it.id != "meta" && it.getString("kind") == "PACK" }
        .mapNotNull { doc ->
          val rawJson = doc.getString("packJson").orEmpty()
          com.example.data.model.StickerPackJsonCodec.decodeSinglePack(rawJson)
        }
        .sortedByDescending { it.createdAtMs }
      Result.success(
        StickerCloudRestoreResult(
          packs = restoredPacks,
          favorites = favorites,
          autoSyncEnabled = autoSyncEnabled,
          updatedAtMs = updatedAtMs,
        ),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: FirebaseFirestoreException) {
      handleFirestoreError(e, OperationType.LIST, collectionPath)
      Result.failure(e)
    } catch (e: Exception) {
      Log.e(TAG, "Sticker pack Firestore restore failed", e)
      Result.failure(e)
    }
  }

  fun observePublicVideos(): Flow<List<NovaVideoItem>> = flow {
    if (auth.currentUser == null) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("publicVideos")
        .whereEqualTo("visibility", "PUBLIC")
        .snapshots()
        .map { snap ->
          snap.documents.mapNotNull { doc -> parsePublicVideoDoc(doc) }
            .sortedByDescending { it.createdAtMs }
        }
        .catch { error ->
          if (error is CancellationException) throw error
          Log.w(TAG, "Unable to observe publicVideos: ${error.message}")
          emit(emptyList())
        },
    )
  }

  fun observePublicVideoChannels(): Flow<List<NovaVideoChannel>> = flow {
    if (auth.currentUser == null) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("videoChannels")
        .whereEqualTo("publicChannel", true)
        .snapshots()
        .map { snap ->
          snap.documents.mapNotNull { doc -> parseVideoChannelDoc(doc) }
            .sortedByDescending { it.subscriberUids.size }
        }
        .catch { error ->
          if (error is CancellationException) throw error
          Log.w(TAG, "Unable to observe videoChannels: ${error.message}")
          emit(emptyList())
        },
    )
  }

  suspend fun publishPublicVideo(
    videoId: String,
    title: String,
    description: String,
    category: String,
    kind: NovaVideoKind,
    localFile: File,
    durationSec: Int,
    channelId: String,
    channelTitle: String,
    channelHandle: String,
    channelAvatarEmoji: String,
    channelDescription: String,
    linkedChatId: String = "",
    accentStartArgb: Long,
    accentEndArgb: Long,
  ): Result<NovaVideoItem> {
    val uid = auth.currentUser?.uid
      ?: return Result.failure(IllegalStateException("Войдите в аккаунт Google, чтобы видео увидели все пользователи"))
    if (!localFile.exists() || localFile.length() <= 0L) {
      return Result.failure(IllegalStateException("Видеофайл не найден на устройстве"))
    }
    val cleanVideoId = sanitizeId(videoId).take(120).ifBlank { "vid_${System.currentTimeMillis()}" }
    val cleanChannelId = sanitizeId(channelId).take(120).ifBlank { "ch_u_${sanitizeId(uid).take(24)}" }
    val cleanTitle = title.trim().ifBlank {
      if (kind == NovaVideoKind.SHORT) "Короткое видео" else "Видео"
    }.take(120)
    val cleanDesc = description.trim().take(500)
    val cleanCategory = category.trim().ifBlank { "Мои" }.take(40)
    val cleanChannelTitle = channelTitle.trim().ifBlank { "Канал Notechat" }.take(80)
    val cleanHandle = normalizeChannelHandle(channelHandle, cleanChannelTitle).take(40)
    val cleanEmoji = channelAvatarEmoji.trim().ifBlank { "📺" }.take(16)
    val cleanChannelDesc = channelDescription.trim().ifBlank { "Автор каналов Notechat Видео и Короткие" }.take(300)
    val cleanLinkedChat = linkedChatId.trim().take(128)
    val ext = localFile.extension.lowercase().takeIf { it in setOf("mp4", "webm", "mov", "mkv") } ?: "mp4"
    val mime = when (ext) {
      "webm" -> "video/webm"
      "mov" -> "video/quicktime"
      "mkv" -> "video/x-matroska"
      else -> "video/mp4"
    }

    return try {
      val storagePath = "public_videos/$uid/$cleanVideoId.$ext"
      val storageRef = FirebaseStorage.getInstance().reference.child(storagePath)
      val metadata = StorageMetadata.Builder()
        .setContentType(mime)
        .build()
      storageRef.putFile(Uri.fromFile(localFile), metadata).await()
      val downloadUrl = storageRef.downloadUrl.await().toString().take(2048)

      val channelRef = db.collection("videoChannels").document(cleanChannelId)
      val existingChannel = channelRef.get().await()
      if (!existingChannel.exists()) {
        val channelPayload = buildMap<String, Any> {
          put("title", cleanChannelTitle)
          put("handle", cleanHandle)
          put("avatarEmoji", cleanEmoji)
          put("description", cleanChannelDesc)
          put("ownerUid", uid)
          if (cleanLinkedChat.isNotEmpty()) put("linkedChatId", cleanLinkedChat)
          put("subscriberUids", listOf(uid))
          put("publicChannel", true)
          put("verified", false)
          put("accentStartArgb", accentStartArgb)
          put("accentEndArgb", accentEndArgb)
          put("createdAt", FieldValue.serverTimestamp())
          put("updatedAt", FieldValue.serverTimestamp())
        }
        channelRef.set(channelPayload).await()
      } else if (existingChannel.getString("ownerUid") == uid) {
        val updates = buildMap<String, Any> {
          put("title", cleanChannelTitle)
          put("handle", cleanHandle)
          put("avatarEmoji", cleanEmoji)
          put("description", cleanChannelDesc)
          if (cleanLinkedChat.isNotEmpty()) put("linkedChatId", cleanLinkedChat)
          put("updatedAt", FieldValue.serverTimestamp())
        }
        channelRef.update(updates).await()
      }

      val videoRef = db.collection("publicVideos").document(cleanVideoId)
      val videoPayload = buildMap<String, Any> {
        put("title", cleanTitle)
        put("description", cleanDesc)
        put("author", cleanChannelTitle)
        put("authorUid", uid)
        put("category", cleanCategory)
        put("kind", kind.name)
        put("mediaUrl", downloadUrl)
        put("durationSec", durationSec.coerceIn(0, 86_400))
        put("channelId", cleanChannelId)
        put("channelTitle", cleanChannelTitle)
        put("channelHandle", cleanHandle)
        put("channelAvatarEmoji", cleanEmoji)
        put("channelVerified", false)
        if (cleanLinkedChat.isNotEmpty()) put("linkedChatId", cleanLinkedChat)
        put("visibility", "PUBLIC")
        put("accentStartArgb", accentStartArgb)
        put("accentEndArgb", accentEndArgb)
        put("likedBy", emptyList<String>())
        put("dislikedBy", emptyList<String>())
        put("viewCount", 0)
        put("viewedBy", emptyList<String>())
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      videoRef.set(videoPayload).await()

      Result.success(
        NovaVideoItem(
          id = cleanVideoId,
          title = cleanTitle,
          description = cleanDesc,
          author = cleanChannelTitle,
          category = cleanCategory,
          kind = kind,
          mediaUrlOrPath = downloadUrl,
          isLocalFile = false,
          durationSec = durationSec.coerceIn(0, 86_400),
          accentStartArgb = accentStartArgb,
          accentEndArgb = accentEndArgb,
          createdAtMs = System.currentTimeMillis(),
          isUserUploaded = true,
          channelId = cleanChannelId,
          channelTitle = cleanChannelTitle,
          channelHandle = cleanHandle,
          channelAvatarEmoji = cleanEmoji,
          isChannelVerified = false,
          authorUid = uid,
          linkedChatId = cleanLinkedChat,
          isPublicForAll = true,
        ),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Failed to publish public video $cleanVideoId", e)
      Result.failure(e)
    }
  }

  suspend fun togglePublicVideoReaction(
    videoId: String,
    targetReaction: NovaVideoReaction,
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
    if (videoId.isBlank()) return Result.success(Unit)
    return try {
      val ref = db.collection("publicVideos").document(videoId)
      db.runTransaction { tx ->
        val snap = tx.get(ref)
        if (!snap.exists()) return@runTransaction null
        val oldLiked = (snap.get("likedBy") as? List<*>)?.filterIsInstance<String>().orEmpty()
        val oldDisliked = (snap.get("dislikedBy") as? List<*>)?.filterIsInstance<String>().orEmpty()
        val newLiked = oldLiked.filterNot { it == uid }.toMutableList()
        val newDisliked = oldDisliked.filterNot { it == uid }.toMutableList()
        when (targetReaction) {
          NovaVideoReaction.LIKE -> newLiked.add(uid)
          NovaVideoReaction.DISLIKE -> newDisliked.add(uid)
          NovaVideoReaction.NONE -> Unit
        }
        tx.update(
          ref,
          mapOf(
            "likedBy" to newLiked.distinct().take(500),
            "dislikedBy" to newDisliked.distinct().take(500),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        null
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Unable to update reaction on public video $videoId: ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun recordPublicVideoView(videoId: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.success(Unit)
    if (videoId.isBlank()) return Result.success(Unit)
    return try {
      val ref = db.collection("publicVideos").document(videoId)
      db.runTransaction { tx ->
        val snap = tx.get(ref)
        if (!snap.exists()) return@runTransaction null
        if (snap.getString("visibility") != "PUBLIC") return@runTransaction null
        val oldViewed = (snap.get("viewedBy") as? List<*>)?.filterIsInstance<String>().orEmpty()
        if (uid in oldViewed || oldViewed.size >= 500) return@runTransaction null
        val oldViewCount = ((snap.get("viewCount") as? Number)?.toInt() ?: oldViewed.size).coerceAtLeast(0)
        tx.update(
          ref,
          mapOf(
            "viewedBy" to (oldViewed + uid).distinct().take(500),
            "viewCount" to oldViewCount + 1,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        null
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Unable to record view on public video $videoId: ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun toggleVideoChannelSubscription(channelId: String): Result<Boolean> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
    if (channelId.isBlank()) return Result.success(false)
    return try {
      val ref = db.collection("videoChannels").document(channelId)
      val subscribed = db.runTransaction { tx ->
        val snap = tx.get(ref)
        if (!snap.exists()) return@runTransaction null
        val current = (snap.get("subscriberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
        val isSub = uid in current
        val updated = if (isSub) current.filterNot { it == uid } else (current + uid).distinct().take(500)
        tx.update(
          ref,
          mapOf(
            "subscriberUids" to updated,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        !isSub
      }.await()
      Result.success(subscribed ?: false)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Unable to toggle subscription on channel $channelId: ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun deletePublicVideo(videoId: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
    if (videoId.isBlank()) return Result.success(Unit)
    return try {
      val ref = db.collection("publicVideos").document(videoId)
      val snap = ref.get().await()
      if (snap.exists() && snap.getString("authorUid") == uid) {
        ref.delete().await()
        listOf("mp4", "webm", "mov", "mkv").forEach { ext ->
          runCatching {
            FirebaseStorage.getInstance().reference.child("public_videos/$uid/$videoId.$ext").delete().await()
          }
        }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  fun observePublicVideoComments(videoId: String): Flow<List<NovaVideoComment>> = flow {
    if (auth.currentUser == null || videoId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("publicVideos")
        .document(videoId)
        .collection("comments")
        .orderBy("createdAt", Query.Direction.ASCENDING)
        .snapshots()
        .map { snap ->
          snap.documents.mapNotNull { doc ->
            val text = doc.getString("text")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val likedBy = (doc.get("likedBy") as? List<*>)?.filterIsInstance<String>().orEmpty()
            NovaVideoComment(
              id = doc.id,
              videoId = doc.getString("videoId").orEmpty().ifBlank { videoId },
              authorUid = doc.getString("authorUid").orEmpty(),
              authorName = doc.getString("authorName").orEmpty().ifBlank { "Автор" },
              authorAvatarEmoji = doc.getString("authorAvatarEmoji").orEmpty().ifBlank { "👤" },
              text = text,
              parentCommentId = doc.getString("parentCommentId").orEmpty(),
              isCreatorReply = doc.getBoolean("isCreatorReply") == true,
              likedBy = likedBy,
              createdAtMs = doc.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis(),
            )
          }
        }
        .catch { error ->
          if (error is CancellationException) throw error
          Log.w(TAG, "Unable to observe comments for video $videoId: ${error.message}")
          emit(emptyList())
        },
    )
  }

  suspend fun addPublicVideoComment(
    videoId: String,
    authorName: String,
    authorAvatarEmoji: String,
    text: String,
    parentCommentId: String = "",
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
    val cleanText = text.trim().take(600)
    if (videoId.isBlank() || cleanText.isEmpty()) {
      return Result.failure(IllegalArgumentException("Комментарий не может быть пустым"))
    }
    return try {
      val videoRef = db.collection("publicVideos").document(videoId)
      val videoSnap = videoRef.get().await()
      if (!videoSnap.exists()) {
        return Result.failure(IllegalStateException("Видео не найдено"))
      }
      val isCreatorReply = videoSnap.getString("authorUid") == uid
      val cleanParent = parentCommentId.trim().take(64)
      val payload = hashMapOf<String, Any>(
        "videoId" to videoId,
        "authorUid" to uid,
        "authorName" to authorName.trim().ifBlank { "Пользователь Notechat" }.take(80),
        "authorAvatarEmoji" to authorAvatarEmoji.trim().ifBlank { "👤" }.take(16),
        "text" to cleanText,
        "isCreatorReply" to isCreatorReply,
        "likedBy" to emptyList<String>(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (cleanParent.isNotEmpty()) {
        payload["parentCommentId"] = cleanParent
      }
      videoRef.collection("comments").document().set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Unable to add comment on video $videoId: ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun togglePublicVideoCommentLike(videoId: String, commentId: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
    if (videoId.isBlank() || commentId.isBlank()) return Result.success(Unit)
    return try {
      val ref = db.collection("publicVideos").document(videoId).collection("comments").document(commentId)
      db.runTransaction { tx ->
        val snap = tx.get(ref)
        if (!snap.exists()) return@runTransaction null
        val oldLiked = (snap.get("likedBy") as? List<*>)?.filterIsInstance<String>().orEmpty()
        val newLiked = if (uid in oldLiked) {
          oldLiked.filterNot { it == uid }
        } else {
          (oldLiked + uid).distinct().take(500)
        }
        tx.update(
          ref,
          mapOf(
            "likedBy" to newLiked,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        null
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Unable to toggle comment like on $videoId/$commentId: ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun deletePublicVideoComment(videoId: String, commentId: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
    if (videoId.isBlank() || commentId.isBlank()) return Result.success(Unit)
    return try {
      val ref = db.collection("publicVideos").document(videoId).collection("comments").document(commentId)
      val snap = ref.get().await()
      if (!snap.exists()) return Result.success(Unit)
      val videoOwnerUid = db.collection("publicVideos").document(videoId).get().await().getString("authorUid")
      if (snap.getString("authorUid") == uid || videoOwnerUid == uid) {
        ref.delete().await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Unable to delete comment $videoId/$commentId: ${e.message}")
      Result.failure(e)
    }
  }

  private fun parsePublicVideoDoc(doc: DocumentSnapshot): NovaVideoItem? {
    val title = doc.getString("title")?.takeIf { it.isNotBlank() } ?: return null
    val mediaUrl = doc.getString("mediaUrl")?.takeIf { it.isNotBlank() } ?: return null
    val kind = runCatching {
      NovaVideoKind.valueOf(doc.getString("kind") ?: NovaVideoKind.REGULAR.name)
    }.getOrDefault(NovaVideoKind.REGULAR)
    val author = doc.getString("author").orEmpty().ifBlank { "Автор Notechat" }
    val channelTitle = doc.getString("channelTitle").orEmpty().ifBlank { author }
    val channelHandle = doc.getString("channelHandle").orEmpty().ifBlank {
      normalizeChannelHandle(channelTitle)
    }
    val likedBy = (doc.get("likedBy") as? List<*>)?.filterIsInstance<String>().orEmpty()
    val dislikedBy = (doc.get("dislikedBy") as? List<*>)?.filterIsInstance<String>().orEmpty()
    val viewedBy = (doc.get("viewedBy") as? List<*>)?.filterIsInstance<String>().orEmpty()
    val remoteViewCount = ((doc.get("viewCount") as? Number)?.toInt() ?: viewedBy.size).coerceAtLeast(viewedBy.size)
    val createdAtMs = doc.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis()
    val authorUid = doc.getString("authorUid").orEmpty()
    return NovaVideoItem(
      id = doc.id,
      title = title,
      description = doc.getString("description").orEmpty(),
      author = author,
      category = doc.getString("category").orEmpty().ifBlank { "Мои" },
      kind = kind,
      mediaUrlOrPath = mediaUrl,
      isLocalFile = false,
      durationSec = (doc.getLong("durationSec") ?: 0L).toInt().coerceAtLeast(0),
      baseViews = 0,
      remoteViewCount = remoteViewCount,
      baseLikes = 0,
      baseDislikes = 0,
      accentStartArgb = doc.getLong("accentStartArgb") ?: 0xFF0EA5E9L,
      accentEndArgb = doc.getLong("accentEndArgb") ?: 0xFF6366F1L,
      createdAtMs = createdAtMs,
      isUserUploaded = authorUid.isNotBlank() && authorUid == auth.currentUser?.uid,
      channelId = doc.getString("channelId").orEmpty(),
      channelTitle = channelTitle,
      channelHandle = channelHandle,
      channelAvatarEmoji = doc.getString("channelAvatarEmoji").orEmpty().ifBlank { "📺" },
      isChannelVerified = doc.getBoolean("channelVerified") ?: false,
      authorUid = authorUid,
      linkedChatId = doc.getString("linkedChatId").orEmpty(),
      isPublicForAll = doc.getString("visibility") == "PUBLIC",
      likedBy = likedBy,
      dislikedBy = dislikedBy,
      viewedBy = viewedBy,
    )
  }

  private fun parseVideoChannelDoc(doc: DocumentSnapshot): NovaVideoChannel? {
    val title = doc.getString("title")?.takeIf { it.isNotBlank() } ?: return null
    val subscriberUids = (doc.get("subscriberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
    return NovaVideoChannel(
      id = doc.id,
      title = title,
      handle = doc.getString("handle").orEmpty().ifBlank { normalizeChannelHandle(title) },
      avatarEmoji = doc.getString("avatarEmoji").orEmpty().ifBlank { "📺" },
      description = doc.getString("description").orEmpty(),
      ownerUid = doc.getString("ownerUid").orEmpty(),
      linkedChatId = doc.getString("linkedChatId").orEmpty(),
      baseSubscribers = 0,
      subscriberUids = subscriberUids,
      isVerified = doc.getBoolean("verified") ?: false,
      isPublic = doc.getBoolean("publicChannel") ?: true,
      accentStartArgb = doc.getLong("accentStartArgb") ?: 0xFF0EA5E9L,
      accentEndArgb = doc.getLong("accentEndArgb") ?: 0xFF6366F1L,
      createdAtMs = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
    )
  }

  private fun unwrapAndHandle(
    error: Throwable,
    operationType: OperationType,
    path: String,
    expectedUid: String,
  ): Nothing {
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val ex = firestoreError ?: (error as? Exception)
    if (ex != null && auth.currentUser?.uid == expectedUid) {
      handleFirestoreError(ex, operationType, path)
    }
    throw error
  }

  companion object {
    private const val TAG = "NovaMessengerRepo"
    private const val SEARCH_CACHE_TTL_MS = 25_000L
    private const val PEER_CACHE_TTL_MS = 45_000L
    private const val SEARCH_ROOM_MESSAGE_LIMIT = 100L
    private const val CLOUD_BACKUP_FILE_NAME = "notechat_backup_v1.nvbackup"
    private const val MAX_CLOUD_BACKUP_DOWNLOAD_BYTES = 64L * 1024L * 1024L

    fun createPersistentFirestore(context: Context): FirebaseFirestore {
      val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
      try {
        val perf = NovaPerformanceOptimizer.current(context.applicationContext)
        val settings = firestoreSettings {
          setLocalCacheSettings(
            PersistentCacheSettings.newBuilder()
              .setSizeBytes(perf.firestoreCacheMb * 1024L * 1024L)
              .build(),
          )
        }
        db.firestoreSettings = settings
      } catch (e: Exception) {
        Log.d(TAG, "Firestore persistent cache settings already initialized: ${e.message}")
      }
      return db
    }

    fun computeNovaId(uid: String): String {
      val numeric = (abs(uid.hashCode()) % 9_000_000) + 1_000_000
      return "ID-$numeric"
    }

    fun sanitizeId(raw: String): String =
      raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")

    fun computeToggledReactions(
      current: Map<String, List<String>>,
      emoji: String,
      uid: String,
    ): Map<String, List<String>> {
      val updated = LinkedHashMap<String, MutableList<String>>()
      current.forEach { (k, v) ->
        val clean = v.filter { it.isNotBlank() }.distinct().toMutableList()
        if (clean.isNotEmpty()) updated[k] = clean
      }
      val list = updated.getOrPut(emoji) { mutableListOf() }
      if (uid in list) {
        list.remove(uid)
        if (list.isEmpty()) updated.remove(emoji)
      } else {
        list.add(uid)
      }
      return updated.entries
        .take(72)
        .associate { it.key to it.value.distinct().take(50) }
    }
  }
}
