package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

/**
 * Shared JSON encoder/decoder for syncing and backing up custom sticker packs
 * across Notechat Android, Web Sticker Studio, and Firebase Firestore.
 */
object StickerPackJsonCodec {
  const val MAX_PACKS = 24
  const val MAX_STICKERS_PER_PACK = 32
  const val MAX_INLINE_BASE64_LENGTH = 480_000
  const val MAX_IMAGE_URL_LENGTH = 512

  fun sanitizeImageUrl(rawUrl: String): String {
    val trimmed = rawUrl.trim()
    return if (
      trimmed.startsWith("https://", ignoreCase = true) ||
      trimmed.startsWith("http://", ignoreCase = true)
    ) {
      trimmed.take(MAX_IMAGE_URL_LENGTH)
    } else {
      ""
    }
  }

  fun sanitizeInlineBase64(raw: String): String {
    val stripped = raw.trim()
      .substringAfter("base64,", raw.trim())
    return stripped.take(MAX_INLINE_BASE64_LENGTH)
  }

  fun encodeStickerItem(item: CustomStickerItem): JSONObject =
    JSONObject().apply {
      put("id", item.id.take(48))
      put("label", item.label.take(24))
      put("emoji", item.emoji.take(8))
      put("startHex", item.startHex)
      put("endHex", item.endHex)
      val safeUrl = sanitizeImageUrl(item.imageUrl)
      if (safeUrl.isNotBlank()) put("imageUrl", safeUrl)
      val safeB64 = sanitizeInlineBase64(item.inlineBase64)
      if (safeB64.isNotBlank()) put("inlineBase64", safeB64)
      if (item.isAnimated) put("isAnimated", true)
      if (item.neonBorderHex != 0L) put("neonBorderHex", item.neonBorderHex)
      if (item.filterName.isNotBlank()) put("filterName", item.filterName.take(24))
      if (item.overlayStartHex != 0L) put("overlayStartHex", item.overlayStartHex)
      if (item.overlayEndHex != 0L) put("overlayEndHex", item.overlayEndHex)
      if (item.overlayAlpha > 0f) put("overlayAlpha", item.overlayAlpha.coerceIn(0f, 1f).toDouble())
    }

  fun decodeStickerItem(obj: JSONObject, fallbackId: String): CustomStickerItem {
    val rawUrl = obj.optString("imageUrl").ifBlank { obj.optString("u") }
    val rawB64 = obj.optString("inlineBase64").ifBlank { obj.optString("b64") }
    val label = obj.optString("label").ifBlank { obj.optString("l") }.ifBlank { "Стикер" }.take(24)
    val emoji = obj.optString("emoji").ifBlank { obj.optString("e") }.ifBlank { "✨" }.take(8)
    val startHex = when {
      obj.has("startHex") -> obj.optLong("startHex", 0xFF06B6D4L)
      obj.has("s") -> obj.optLong("s", 0xFF06B6D4L)
      else -> 0xFF06B6D4L
    }
    val endHex = when {
      obj.has("endHex") -> obj.optLong("endHex", 0xFF2563EBL)
      obj.has("n") -> obj.optLong("n", 0xFF2563EBL)
      else -> 0xFF2563EBL
    }
    val alphaRaw = obj.optDouble("overlayAlpha", 0.0)
    val safeAlpha = if (alphaRaw.isFinite()) alphaRaw.toFloat().coerceIn(0f, 1f) else 0f
    return CustomStickerItem(
      id = obj.optString("id").trim().ifBlank { fallbackId }.take(48),
      label = label,
      emoji = emoji,
      startHex = startHex,
      endHex = endHex,
      imageUrl = sanitizeImageUrl(rawUrl),
      inlineBase64 = sanitizeInlineBase64(rawB64),
      isAnimated = obj.optBoolean("isAnimated", false) || rawB64.contains("image/gif", ignoreCase = true),
      neonBorderHex = obj.optLong("neonBorderHex", 0L),
      filterName = obj.optString("filterName", "").take(24),
      overlayStartHex = obj.optLong("overlayStartHex", 0L),
      overlayEndHex = obj.optLong("overlayEndHex", 0L),
      overlayAlpha = safeAlpha,
    )
  }

  fun encodeSinglePack(pack: CustomStickerPack): String {
    val stickersArr = JSONArray()
    pack.stickers.take(MAX_STICKERS_PER_PACK).forEach { s ->
      stickersArr.put(encodeStickerItem(s))
    }
    return JSONObject().apply {
      put("id", pack.id.take(48))
      put("title", pack.title.take(40))
      put("badgeEmoji", pack.badgeEmoji.take(8))
      put("createdAtMs", pack.createdAtMs)
      if (pack.category.isNotBlank()) put("category", pack.category.take(32))
      put("stickers", stickersArr)
    }.toString()
  }

  fun decodeSinglePack(raw: String): CustomStickerPack? {
    val trimmed = raw.trim()
    if (!trimmed.startsWith("{")) return null
    return runCatching {
      val obj = JSONObject(trimmed)
      val id = obj.optString("id").trim().take(48)
      val title = obj.optString("title").trim().take(40)
      if (id.isBlank() || title.isBlank()) return@runCatching null
      val arr = obj.optJSONArray("stickers") ?: JSONArray()
      val items = buildList {
        for (i in 0 until arr.length().coerceAtMost(MAX_STICKERS_PER_PACK)) {
          val sObj = arr.optJSONObject(i) ?: continue
          add(decodeStickerItem(sObj, fallbackId = "cs_${id}_$i"))
        }
      }
      val category = obj.optString("category", "").ifBlank {
        obj.optJSONArray("tags")?.optString(0).orEmpty()
      }.take(32)
      CustomStickerPack(
        id = id,
        title = title,
        badgeEmoji = obj.optString("badgeEmoji").ifBlank { obj.optString("badge") }.ifBlank { "🎨" }.take(8),
        stickers = items,
        createdAtMs = obj.optLong("createdAtMs", 0L),
        category = category,
      )
    }.getOrNull()
  }

  fun encodePacksList(packs: List<CustomStickerPack>): String {
    val arr = JSONArray()
    packs.filter { it.id.isNotBlank() && it.title.isNotBlank() }
      .distinctBy { it.id }
      .take(MAX_PACKS)
      .forEach { pack ->
        arr.put(JSONObject(encodeSinglePack(pack)))
      }
    return arr.toString()
  }

  fun decodePacksList(raw: String): List<CustomStickerPack> {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(trimmed)
      buildList {
        for (i in 0 until arr.length().coerceAtMost(MAX_PACKS)) {
          val obj = arr.optJSONObject(i) ?: continue
          decodeSinglePack(obj.toString())?.let { add(it) }
        }
      }
    }.getOrDefault(emptyList())
  }

  /**
   * Produces a Firestore-safe document ID for a custom pack doc inside
   * `/users/{uid}/sticker_backups/{docId}`.
   */
  fun backupDocIdForPack(packId: String): String {
    val cleaned = packId.trim().replace(Regex("[^A-Za-z0-9_-]"), "_").take(52)
    return "pack_${cleaned.ifBlank { "default" }}"
  }
}

fun encodeCustomStickerPacksJson(packs: List<CustomStickerPack>): String =
  StickerPackJsonCodec.encodePacksList(packs)

fun decodeCustomStickerPacksJsonList(raw: String): List<CustomStickerPack> =
  StickerPackJsonCodec.decodePacksList(raw)
