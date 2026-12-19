package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.model.RemoteStickerItem
import com.example.data.model.StorageStickerPack
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import java.io.File
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class StoragePackManifest(
  val title: String = "",
  val description: String = "",
  val badgeEmoji: String = "☁️",
  val coverFile: String = "",
)

/**
 * Fetches, groups, caches, and manages custom sticker packs stored in Firebase Storage.
 *
 * Supported Storage layouts:
 * - `sticker_packs/<packId>/...` (with optional `manifest.json` metadata + image files)
 * - `stickers/<packId>/...` (nested folders inside `stickers/`)
 * - `stickers/<file.webp|png|jpg|gif>` (flat legacy stickers grouped into "Облачные стикеры")
 */
class FirebaseStickerPackRepository(
  context: Context,
  private val storageProvider: () -> FirebaseStorage = { FirebaseStorage.getInstance() },
) {
  private val appContext: Context = context.applicationContext

  private fun cacheFile(): File = File(appContext.filesDir, CACHE_FILE_NAME)

  fun loadCachedPacks(): List<StorageStickerPack> {
    val file = cacheFile()
    if (!file.exists()) return emptyList()
    return runCatching { deserializePacksCache(file.readText(StandardCharsets.UTF_8)) }
      .getOrDefault(emptyList())
  }

  private fun saveCachedPacks(packs: List<StorageStickerPack>) {
    runCatching {
      cacheFile().writeText(serializePacksCache(packs), StandardCharsets.UTF_8)
    }.onFailure {
      Log.w(TAG, "Unable to cache storage sticker packs: ${it.message}")
    }
  }

  suspend fun fetchStickerPacks(forceRefresh: Boolean = false): Result<List<StorageStickerPack>> =
    withContext(Dispatchers.IO) {
      val cached = loadCachedPacks()
      if (!forceRefresh && cached.isNotEmpty()) {
        val newest = cached.maxOfOrNull { it.updatedAtMs } ?: 0L
        if (System.currentTimeMillis() - newest <= CACHE_TTL_MS) {
          return@withContext Result.success(cached)
        }
      }

      val fetchResult = runCatching {
        val rootRef = storageProvider().reference
        val packs = mutableListOf<StorageStickerPack>()

        // 1. Primary custom packs directory: sticker_packs/<packId>/...
        val packsFolder = runCatching { rootRef.child("sticker_packs").listAll().await() }.getOrNull()
        if (packsFolder != null) {
          val fetchedPacks = coroutineScope {
            packsFolder.prefixes.take(20).map { prefix ->
              async {
                fetchPackFromPrefix(
                  prefixRef = prefix,
                  sourceRoot = "sticker_packs",
                )
              }
            }.awaitAll()
          }.filterNotNull()
          packs.addAll(fetchedPacks)
        }

        // 2. Legacy/flat & nested directory: stickers/
        val stickersFolder = runCatching { rootRef.child("stickers").listAll().await() }.getOrNull()
        if (stickersFolder != null) {
          val nestedPacks = coroutineScope {
            stickersFolder.prefixes.take(15).map { prefix ->
              async {
                fetchPackFromPrefix(
                  prefixRef = prefix,
                  sourceRoot = "stickers",
                )
              }
            }.awaitAll()
          }.filterNotNull()
          packs.addAll(nestedPacks)

          val rootItems = stickersFolder.items.filter { isStickerImageName(it.name) }.take(40)
          if (rootItems.isNotEmpty()) {
            val remoteItems = fetchRemoteItems(
              refs = rootItems,
              packId = DEFAULT_CLOUD_PACK_ID,
              packTitle = DEFAULT_CLOUD_PACK_TITLE,
            )
            if (remoteItems.isNotEmpty()) {
              packs.add(
                StorageStickerPack(
                  id = DEFAULT_CLOUD_PACK_ID,
                  title = DEFAULT_CLOUD_PACK_TITLE,
                  description = "Стикеры из облачного каталога Notechat",
                  badgeEmoji = "☁️",
                  coverUrl = remoteItems.first().imageUrl,
                  sourcePath = "stickers",
                  stickers = remoteItems,
                  updatedAtMs = System.currentTimeMillis(),
                ),
              )
            }
          }
        }

        // Deduplicate by pack ID preserving custom sticker_packs priority
        packs.distinctBy { it.id }.filter { it.stickers.isNotEmpty() }
      }

      fetchResult.fold(
        onSuccess = { loaded ->
          if (loaded.isNotEmpty()) {
            saveCachedPacks(loaded)
            Result.success(loaded)
          } else {
            Result.success(emptyList())
          }
        },
        onFailure = { err ->
          Log.w(TAG, "Failed to fetch Firebase Storage sticker packs: ${err.message}")
          if (cached.isNotEmpty()) {
            Result.success(cached)
          } else {
            Result.failure(err)
          }
        },
      )
    }

  suspend fun uploadStickerToCloudPack(
    packId: String,
    packTitle: String,
    badgeEmoji: String,
    description: String,
    fileName: String,
    imageBytes: ByteArray,
  ): Result<RemoteStickerItem> = withContext(Dispatchers.IO) {
    runCatching {
      val safePackId = sanitizeStorageSegment(packId).ifBlank { "custom_pack" }
      val safeName = sanitizeStorageSegment(fileName.substringBeforeLast('.')).ifBlank {
        "stk_${System.currentTimeMillis()}"
      } + ".jpg"
      val packRef = storageProvider().reference.child("sticker_packs").child(safePackId)

      // Write or refresh manifest.json so pack metadata appears for everyone
      val manifestJson = JSONObject().apply {
        put("title", packTitle.trim().ifBlank { formatPackTitleFromFolder(safePackId) }.take(48))
        put("description", description.trim().take(160))
        put("badgeEmoji", badgeEmoji.trim().ifBlank { "🎨" }.take(8))
      }.toString()
      runCatching {
        packRef.child("manifest.json")
          .putBytes(manifestJson.toByteArray(StandardCharsets.UTF_8))
          .await()
      }

      val itemRef = packRef.child(safeName)
      itemRef.putBytes(imageBytes).await()
      val downloadUrl = itemRef.downloadUrl.await().toString().take(2048)
      RemoteStickerItem(
        id = "storage_${safePackId}_${sanitizeStorageSegment(safeName)}",
        label = safeName.substringBeforeLast('.').ifBlank { "Стикер" },
        imageUrl = downloadUrl,
        packId = safePackId,
        packTitle = packTitle.trim().ifBlank { formatPackTitleFromFolder(safePackId) },
      )
    }
  }

  private suspend fun fetchPackFromPrefix(
    prefixRef: StorageReference,
    sourceRoot: String,
  ): StorageStickerPack? {
    val packId = sanitizeStorageSegment(prefixRef.name).ifBlank { return null }
    val contents = runCatching { prefixRef.listAll().await() }.getOrNull() ?: return null
    val manifestItem = contents.items.firstOrNull {
      it.name.equals("manifest.json", ignoreCase = true) ||
        it.name.equals("pack.json", ignoreCase = true)
    }
    val manifest = if (manifestItem != null) {
      runCatching {
        val bytes = manifestItem.getBytes(MAX_MANIFEST_BYTES).await()
        parsePackManifestJson(packId, String(bytes, StandardCharsets.UTF_8))
      }.getOrDefault(StoragePackManifest())
    } else {
      StoragePackManifest()
    }

    val title = manifest.title.ifBlank { formatPackTitleFromFolder(prefixRef.name) }
    val stickerItems = contents.items.filter { isStickerImageName(it.name) }.take(40)
    if (stickerItems.isEmpty()) return null

    val remoteStickers = fetchRemoteItems(
      refs = stickerItems,
      packId = packId,
      packTitle = title,
    )
    if (remoteStickers.isEmpty()) return null

    val coverUrl = if (manifest.coverFile.isNotBlank()) {
      remoteStickers.firstOrNull {
        it.id.contains(sanitizeStorageSegment(manifest.coverFile), ignoreCase = true)
      }?.imageUrl ?: remoteStickers.first().imageUrl
    } else {
      remoteStickers.first().imageUrl
    }

    return StorageStickerPack(
      id = packId,
      title = title,
      description = manifest.description.ifBlank { "Стикерпак из Firebase Storage (${remoteStickers.size} шт.)" },
      badgeEmoji = manifest.badgeEmoji.ifBlank { "☁️" },
      coverUrl = coverUrl,
      sourcePath = "$sourceRoot/${prefixRef.name}",
      stickers = remoteStickers,
      updatedAtMs = System.currentTimeMillis(),
    )
  }

  private suspend fun fetchRemoteItems(
    refs: List<StorageReference>,
    packId: String,
    packTitle: String,
  ): List<RemoteStickerItem> = coroutineScope {
    refs.map { ref ->
      async {
        runCatching {
          val url = ref.downloadUrl.await().toString()
          val cleanLabel = ref.name.substringBeforeLast('.')
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
            .ifBlank { "Стикер" }
          RemoteStickerItem(
            id = "storage_${packId}_${sanitizeStorageSegment(ref.name)}",
            label = cleanLabel,
            imageUrl = url,
            packId = packId,
            packTitle = packTitle,
          )
        }.getOrNull()
      }
    }.awaitAll().filterNotNull()
  }

  companion object {
    private const val TAG = "FirebaseStickerRepo"
    private const val CACHE_FILE_NAME = "notechat_storage_sticker_packs.json"
    private const val CACHE_TTL_MS = 5 * 60_000L
    private const val MAX_MANIFEST_BYTES = 64L * 1024L
    const val DEFAULT_CLOUD_PACK_ID = "cloud_general"
    const val DEFAULT_CLOUD_PACK_TITLE = "Облачные стикеры"

    fun isStickerImageName(name: String): Boolean {
      val ext = name.substringAfterLast('.', "").lowercase()
      return ext in setOf("webp", "png", "jpg", "jpeg", "gif")
    }

    fun sanitizeStorageSegment(raw: String): String =
      raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64)

    fun formatPackTitleFromFolder(folderName: String): String {
      val words = folderName
        .replace('_', ' ')
        .replace('-', ' ')
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
      if (words.isEmpty()) return "Стикерпак"
      return words.joinToString(" ") { w ->
        w.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase() else ch.toString() }
      }.take(48)
    }

    fun parsePackManifestJson(packId: String, rawJson: String): StoragePackManifest {
      if (rawJson.isBlank()) return StoragePackManifest()
      return runCatching {
        val obj = JSONObject(rawJson)
        StoragePackManifest(
          title = obj.optString("title", "").trim().ifBlank { formatPackTitleFromFolder(packId) }.take(48),
          description = obj.optString("description", "").trim().take(160),
          badgeEmoji = obj.optString("badgeEmoji", "☁️").trim().ifBlank { "☁️" }.take(8),
          coverFile = obj.optString("coverFile", "").trim().take(96),
        )
      }.getOrDefault(StoragePackManifest())
    }

    fun serializePacksCache(packs: List<StorageStickerPack>): String {
      val root = JSONArray()
      packs.forEach { pack ->
        val itemsArr = JSONArray()
        pack.stickers.forEach { stk ->
          itemsArr.put(
            JSONObject().apply {
              put("id", stk.id)
              put("label", stk.label)
              put("imageUrl", stk.imageUrl)
              put("packId", stk.packId)
              put("packTitle", stk.packTitle)
            },
          )
        }
        root.put(
          JSONObject().apply {
            put("id", pack.id)
            put("title", pack.title)
            put("description", pack.description)
            put("badgeEmoji", pack.badgeEmoji)
            put("coverUrl", pack.coverUrl)
            put("sourcePath", pack.sourcePath)
            put("updatedAtMs", pack.updatedAtMs)
            put("stickers", itemsArr)
          },
        )
      }
      return root.toString()
    }

    fun deserializePacksCache(raw: String): List<StorageStickerPack> {
      if (raw.isBlank()) return emptyList()
      return runCatching {
        val arr = JSONArray(raw)
        buildList {
          for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id")
            val title = obj.optString("title")
            if (id.isBlank() || title.isBlank()) continue
            val stickersArr = obj.optJSONArray("stickers") ?: JSONArray()
            val stickers = buildList {
              for (j in 0 until stickersArr.length()) {
                val item = stickersArr.optJSONObject(j) ?: continue
                val sid = item.optString("id")
                val url = item.optString("imageUrl")
                if (sid.isBlank() || url.isBlank()) continue
                add(
                  RemoteStickerItem(
                    id = sid,
                    label = item.optString("label", "Стикер"),
                    imageUrl = url,
                    packId = item.optString("packId", id),
                    packTitle = item.optString("packTitle", title),
                  ),
                )
              }
            }
            if (stickers.isNotEmpty()) {
              add(
                StorageStickerPack(
                  id = id,
                  title = title,
                  description = obj.optString("description"),
                  badgeEmoji = obj.optString("badgeEmoji", "☁️").ifBlank { "☁️" },
                  coverUrl = obj.optString("coverUrl", stickers.first().imageUrl),
                  sourcePath = obj.optString("sourcePath"),
                  stickers = stickers,
                  updatedAtMs = obj.optLong("updatedAtMs", 0L),
                ),
              )
            }
          }
        }
      }.getOrDefault(emptyList())
    }
  }
}
