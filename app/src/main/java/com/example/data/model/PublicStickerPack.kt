package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import org.json.JSONArray
import org.json.JSONObject

/**
 * Community sticker pack published to `/publicStickerPacks/{packId}` in Firestore so any
 * signed-in Notechat user can search, preview, like, and install packs created by others.
 */
@Keep
@IgnoreExtraProperties
data class PublicStickerPack(
  @DocumentId val id: String = "",
  val title: String = "",
  val description: String = "",
  val badgeEmoji: String = "🎨",
  val category: String = "",
  val tags: List<String> = emptyList(),
  val authorUid: String = "",
  val authorName: String = "",
  val authorNovaId: String = "",
  val packJson: String = "",
  val stickerCount: Int = 0,
  val hasLottie: Boolean = false,
  val hasAnimated: Boolean = false,
  val visibility: String = "PUBLIC",
  val downloadCount: Int = 0,
  val downloadedBy: List<String> = emptyList(),
  val likedBy: List<String> = emptyList(),
  val createdAtMs: Long = 0L,
  val updatedAtMs: Long = 0L,
) {
  /**
   * Decodes the embedded portable JSON payload into a local [CustomStickerPack] ready to save
   * in DataStore and render in the chat sticker picker.
   */
  fun decodeCustomPack(): CustomStickerPack? {
    if (packJson.isBlank()) return null
    return runCatching {
      val obj = JSONObject(packJson)
      val stickersArr = obj.optJSONArray("stickers") ?: JSONArray()
      val items = buildList {
        for (i in 0 until stickersArr.length()) {
          val s = stickersArr.optJSONObject(i) ?: continue
          val rawEmoji = s.optString("emoji", "✨").ifBlank { "✨" }
          val inline = s.optString("inlineBase64", "")
          val imageUrl = s.optString("imageUrl", "")
          val isAnim = s.optBoolean("isAnimated", false) ||
            inline.startsWith("data:application/lottie+json;base64,", ignoreCase = true) ||
            inline.startsWith("data:image/gif", ignoreCase = true)
          add(
            CustomStickerItem(
              id = s.optString("id", "mkt_${id}_$i").take(64),
              label = s.optString("label", rawEmoji).take(24),
              emoji = rawEmoji.take(12),
              startHex = s.optLong("startHex", 0xFF06B6D4L),
              endHex = s.optLong("endHex", 0xFF2563EBL),
              imageUrl = imageUrl,
              inlineBase64 = inline,
              neonBorderHex = s.optLong("neonBorderHex", 0L),
              isAnimated = isAnim,
            ),
          )
        }
      }
      if (items.isEmpty()) return null
      CustomStickerPack(
        id = "market_${id.take(40)}",
        title = title.ifBlank { obj.optString("title", "Набор") }.take(40),
        badgeEmoji = badgeEmoji.ifBlank { obj.optString("badgeEmoji", "🎨") }.take(8),
        stickers = items.take(32),
        createdAtMs = if (createdAtMs > 0L) createdAtMs else System.currentTimeMillis(),
        category = category.ifBlank { obj.optString("category", "") }.take(32),
      )
    }.getOrNull()
  }

  companion object {
    const val MAX_PACK_JSON_BYTES = 650_000
    const val MAX_TAGS = 8

    fun encodePackJson(pack: CustomStickerPack): String {
      val root = JSONObject()
      root.put("title", pack.title.take(40))
      root.put("badgeEmoji", pack.badgeEmoji.take(8))
      root.put("category", pack.category.take(32))
      val arr = JSONArray()
      pack.stickers.take(32).forEach { stk ->
        val s = JSONObject()
        s.put("id", stk.id.take(64))
        s.put("label", stk.label.take(24))
        s.put("emoji", stk.emoji.take(12))
        s.put("startHex", stk.startHex)
        s.put("endHex", stk.endHex)
        if (stk.imageUrl.isNotBlank()) s.put("imageUrl", stk.imageUrl)
        if (stk.inlineBase64.isNotBlank()) s.put("inlineBase64", stk.inlineBase64)
        if (stk.neonBorderHex != 0L) s.put("neonBorderHex", stk.neonBorderHex)
        if (stk.isAnimated) s.put("isAnimated", true)
        arr.put(s)
      }
      root.put("stickers", arr)
      return root.toString()
    }
  }
}
