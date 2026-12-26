package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.CustomStickerPack
import com.example.data.model.DirectoryProfile
import com.example.data.model.PublicStickerPack
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Firestore repository for the Notechat public Sticker Market (`/publicStickerPacks/{packId}`).
 * Uses the provisioned named database from `R.string.firestore_database_id` and enforces all
 * schema and ownership invariants defined in `firestore.rules`.
 */
class StickerMarketRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) {

  constructor(context: Context) : this(
    db = FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id)),
    auth = FirebaseAuth.getInstance(),
  )

  private fun requireUserId(): String {
    val uid = auth.currentUser?.uid
    if (uid.isNullOrBlank()) {
      throw IllegalStateException("Войдите в аккаунт Google, чтобы работать с Маркетом стикеров")
    }
    return uid
  }

  /**
   * Streams all public community sticker packs ordered by newest first.
   * Query predicate `.whereEqualTo("visibility", "PUBLIC")` matches `allow list` in `firestore.rules`.
   */
  fun observePublicPacks(): Flow<List<PublicStickerPack>> = flow {
    if (auth.currentUser == null) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection(COLLECTION_PUBLIC_STICKER_PACKS)
        .whereEqualTo("visibility", "PUBLIC")
        .snapshots()
        .map { snap ->
          snap.documents
            .mapNotNull { doc -> parsePublicStickerPack(doc) }
            .sortedByDescending { it.downloadCount * 1000L + (it.createdAtMs / 1000L) }
        }
        .catch { error ->
          val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (fsError == null && error is CancellationException) throw error
          Log.w(TAG, "Unable to observe publicStickerPacks: ${(fsError ?: error).message}")
          throw (fsError ?: error)
        },
    )
  }

  suspend fun publishPack(
    pack: CustomStickerPack,
    description: String,
    tags: List<String>,
    authorProfile: DirectoryProfile?,
  ): Result<String> {
    val docId = "sp_${System.currentTimeMillis()}_${pack.id.filter { it.isLetterOrDigit() || it == '_' }.take(24)}"
    val path = "$COLLECTION_PUBLIC_STICKER_PACKS/$docId"
    return try {
      val uid = requireUserId()
      val cleanTitle = pack.title.trim().take(40)
      require(cleanTitle.isNotBlank()) { "У набора должно быть название" }
      require(pack.stickers.isNotEmpty()) { "В наборе должен быть хотя бы один стикер" }

      val packJson = PublicStickerPack.encodePackJson(pack)
      require(packJson.toByteArray(Charsets.UTF_8).size <= PublicStickerPack.MAX_PACK_JSON_BYTES) {
        "Набор слишком большой для публикации в Маркете (макс. 650 КБ JSON). Уменьшите число крупных фото или анимаций."
      }

      val cleanTags = tags
        .map { it.trim().removePrefix("#").lowercase().take(20) }
        .filter { it.isNotBlank() }
        .distinct()
        .take(PublicStickerPack.MAX_TAGS)
      val hasLottie = pack.stickers.any {
        it.inlineBase64.startsWith("data:application/lottie+json;base64,", ignoreCase = true)
      }
      val hasAnimated = hasLottie || pack.stickers.any {
        it.isAnimated || it.inlineBase64.startsWith("data:image/gif", ignoreCase = true)
      }
      val authorName = authorProfile?.displayName?.trim()?.ifBlank { "Автор Notechat" }?.take(80)
        ?: auth.currentUser?.displayName?.trim()?.ifBlank { "Автор Notechat" }?.take(80)
        ?: "Автор Notechat"

      val payload = buildMap<String, Any> {
        put("title", cleanTitle)
        put("description", description.trim().take(200))
        put("badgeEmoji", pack.badgeEmoji.trim().ifBlank { "🎨" }.take(16))
        put("category", pack.category.trim().take(32))
        put("tags", cleanTags)
        put("authorUid", uid)
        put("authorName", authorName)
        val novaId = authorProfile?.novaId?.trim().orEmpty().take(32)
        if (novaId.isNotEmpty()) put("authorNovaId", novaId)
        put("packJson", packJson)
        put("stickerCount", pack.stickers.size.coerceIn(1, 32))
        put("hasLottie", hasLottie)
        put("hasAnimated", hasAnimated)
        put("visibility", "PUBLIC")
        put("downloadCount", 0)
        put("downloadedBy", emptyList<String>())
        put("likedBy", emptyList<String>())
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }

      db.collection(COLLECTION_PUBLIC_STICKER_PACKS).document(docId).set(payload).await()
      Result.success(docId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun recordDownload(packId: String): Result<Unit> {
    val cleanId = packId.trim()
    val path = "$COLLECTION_PUBLIC_STICKER_PACKS/$cleanId"
    return try {
      val uid = requireUserId()
      val ref = db.collection(COLLECTION_PUBLIC_STICKER_PACKS).document(cleanId)
      db.runTransaction { tx ->
        val snap = tx.get(ref)
        val already = (snap.get("downloadedBy") as? List<*>)?.any { it == uid } == true
        if (!already && snap.exists()) {
          val currentCount = (snap.get("downloadCount") as? Number)?.toInt() ?: 0
          tx.update(
            ref,
            mapOf(
              "downloadedBy" to FieldValue.arrayUnion(uid),
              "downloadCount" to (currentCount + 1),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun toggleLike(packId: String, currentlyLiked: Boolean): Result<Unit> {
    val cleanId = packId.trim()
    val path = "$COLLECTION_PUBLIC_STICKER_PACKS/$cleanId"
    return try {
      val uid = requireUserId()
      val ref = db.collection(COLLECTION_PUBLIC_STICKER_PACKS).document(cleanId)
      ref.update(
        mapOf(
          "likedBy" to if (currentlyLiked) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid),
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

  suspend fun deletePack(packId: String): Result<Unit> {
    val cleanId = packId.trim()
    val path = "$COLLECTION_PUBLIC_STICKER_PACKS/$cleanId"
    return try {
      requireUserId()
      db.collection(COLLECTION_PUBLIC_STICKER_PACKS).document(cleanId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  private fun parsePublicStickerPack(doc: DocumentSnapshot): PublicStickerPack? {
    val data = doc.data ?: return null
    val title = (data["title"] as? String).orEmpty()
    val packJson = (data["packJson"] as? String).orEmpty()
    if (title.isBlank() || packJson.isBlank()) return null

    val tags = (data["tags"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
    val downloadedBy = (data["downloadedBy"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
    val likedBy = (data["likedBy"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
    val createdTs = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    val updatedTs = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

    return PublicStickerPack(
      id = doc.id,
      title = title,
      description = (data["description"] as? String).orEmpty(),
      badgeEmoji = (data["badgeEmoji"] as? String).orEmpty().ifBlank { "🎨" },
      category = (data["category"] as? String).orEmpty(),
      tags = tags,
      authorUid = (data["authorUid"] as? String).orEmpty(),
      authorName = (data["authorName"] as? String).orEmpty().ifBlank { "Автор Notechat" },
      authorNovaId = (data["authorNovaId"] as? String).orEmpty(),
      packJson = packJson,
      stickerCount = (data["stickerCount"] as? Number)?.toInt() ?: 0,
      hasLottie = (data["hasLottie"] as? Boolean) ?: false,
      hasAnimated = (data["hasAnimated"] as? Boolean) ?: false,
      visibility = (data["visibility"] as? String).orEmpty().ifBlank { "PUBLIC" },
      downloadCount = (data["downloadCount"] as? Number)?.toInt() ?: 0,
      downloadedBy = downloadedBy,
      likedBy = likedBy,
      createdAtMs = createdTs?.toDate()?.time ?: 0L,
      updatedAtMs = updatedTs?.toDate()?.time ?: 0L,
    )
  }

  companion object {
    const val COLLECTION_PUBLIC_STICKER_PACKS = "publicStickerPacks"
    private const val TAG = "StickerMarketRepo"
  }
}
