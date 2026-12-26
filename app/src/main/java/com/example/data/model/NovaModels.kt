package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONArray
import org.json.JSONObject

enum class UserStatus(val labelRu: String, val shortDescRu: String) {
  ONLINE("В сети", "Активен сейчас"),
  DND("Не беспокоить", "Уведомления отключены"),
  INVISIBLE("Невидимка", "Скрыт для других"),
  ;

  companion object {
    fun fromRaw(raw: String?): UserStatus =
      entries.firstOrNull { it.name == raw } ?: ONLINE
  }
}

enum class ChatType(val labelRu: String) {
  DIRECT("Личный чат"),
  GROUP("Группа"),
  CHANNEL("Канал"),
  AI("SpeakAI"),
  ;

  companion object {
    fun fromRaw(raw: String?): ChatType =
      entries.firstOrNull { it.name == raw } ?: DIRECT
  }
}

enum class MessageType {
  TEXT,
  STICKER,
  VOICE,
  IMAGE,
  VIDEO,
  VIDEO_NOTE,
  FILE,
  POLL,
  GAME,
  AI,
  POST,
  SYSTEM,
  ;

  companion object {
    fun fromRaw(raw: String?): MessageType =
      entries.firstOrNull { it.name == raw } ?: TEXT
  }
}

enum class ChatFilterTab(val labelRu: String) {
  ALL("Все"),
  DIRECT("Личные"),
  GROUP("Группы"),
  CHANNEL("Каналы"),
}

const val MAX_MEDIA_SIZE_BYTES = 1024L * 1024L * 1024L
const val MAX_STORAGE_ENCRYPTED_DOWNLOAD_BYTES = 1024L * 1024L * 1024L + 16L * 1024L * 1024L
const val STREAMING_CRYPTO_THRESHOLD_BYTES = 4L * 1024L * 1024L
const val MAX_VIDEO_DURATION_MS = 90_000L // 1.5 minutes

enum class CallAudioRoute(val labelRu: String) {
  EARPIECE("Телефон"),
  SPEAKER("Динамик"),
  BLUETOOTH("Bluetooth"),
  WIRED_HEADSET("Гарнитура"),
}

@Immutable
data class RemoteStickerItem(
  val id: String,
  val label: String,
  val imageUrl: String,
  val packId: String = "",
  val packTitle: String = "",
)

@Immutable
data class StorageStickerPack(
  val id: String,
  val title: String,
  val description: String = "",
  val badgeEmoji: String = "☁️",
  val coverUrl: String = "",
  val sourcePath: String = "",
  val stickers: List<RemoteStickerItem> = emptyList(),
  val updatedAtMs: Long = 0L,
) {
  val stickerCount: Int get() = stickers.size
}

@Immutable
data class AppUpdateInfo(
  val id: String = "latest",
  val versionCode: Int = 1,
  val versionName: String = "1.0",
  val title: String = "",
  val changelog: String = "",
  val releaseUrl: String = "",
  val isMandatory: Boolean = false,
  val publishedAtMs: Long = 0L,
) {
  fun isNewerThan(currentVersionCode: Int): Boolean = versionCode > currentVersionCode
}

enum class SelfDestructTimerPreset(
  val seconds: Int,
  val shortLabelRu: String,
  val fullLabelRu: String,
) {
  OFF(0, "Выкл", "Без таймера"),
  SEC_5(5, "5с", "5 секунд"),
  SEC_15(15, "15с", "15 секунд"),
  SEC_30(30, "30с", "30 секунд"),
  MIN_1(60, "1м", "1 минута"),
  MIN_5(300, "5м", "5 минут"),
  HOUR_1(3600, "1ч", "1 час"),
  HOUR_24(86400, "24ч", "24 часа"),
  ;

  companion object {
    val quickSecretPresets: List<SelfDestructTimerPreset> = listOf(OFF, SEC_5, MIN_1, HOUR_1, HOUR_24)

    fun fromSeconds(seconds: Int): SelfDestructTimerPreset =
      entries.firstOrNull { it.seconds == seconds } ?: OFF
  }
}

object NovaSelfDestructFormatter {
  fun formatDuration(seconds: Int): String {
    if (seconds <= 0) return "Выкл"
    val hours = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return when {
      hours > 0 && mins > 0 -> "${hours}ч ${mins}м"
      hours > 0 -> "${hours}ч"
      mins > 0 && secs > 0 -> "${mins}м ${secs}с"
      mins > 0 -> "${mins}м"
      else -> "${secs}с"
    }
  }

  fun formatRemaining(remainingMs: Long): String {
    val totalSec = ((remainingMs + 999L) / 1000L).coerceAtLeast(0L)
    if (totalSec <= 0L) return "0с"
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return when {
      hours > 0L && mins > 0L -> "${hours}ч ${mins}м"
      hours > 0L -> "${hours}ч"
      mins > 0L && secs > 0L -> "${mins}м ${secs}с"
      mins > 0L -> "${mins}м"
      else -> "${secs}с"
    }
  }
}

@Keep
@Immutable
data class CloudBackupSummary(
  val createdAtMillis: Long = 0L,
  val chatCount: Int = 0,
  val messageCount: Int = 0,
  val sizeBytes: Long = 0L,
  val keyFingerprint: String = "",
  val storagePath: String = "",
)

@Immutable
data class CloudBackupUiState(
  val summary: CloudBackupSummary? = null,
  val isCreating: Boolean = false,
  val isRestoring: Boolean = false,
  val isDeleting: Boolean = false,
  val progressPercent: Float? = null,
  val lastError: String? = null,
  val lastStatusMessage: String? = null,
)

@Immutable
data class StickerPackCatalogItem(
  val id: String,
  val titleRu: String,
  val descriptionRu: String,
  val badgeEmoji: String,
  val isBuiltIn: Boolean = false,
  val isCustom: Boolean = false,
  val stickerCount: Int = 0,
  val downloadSizeLabel: String = "Локальный",
  val isAnimated: Boolean = true,
)

@Immutable
data class CustomStickerItem(
  val id: String,
  val label: String,
  val emoji: String = "✨",
  val startHex: Long = 0xFF06B6D4,
  val endHex: Long = 0xFF2563EB,
  val imageUrl: String = "",
  val inlineBase64: String = "",
  val isAnimated: Boolean = false,
  val neonBorderHex: Long = 0L,
  val filterName: String = "",
  val overlayStartHex: Long = 0L,
  val overlayEndHex: Long = 0L,
  val overlayAlpha: Float = 0f,
)

@Immutable
data class StickerCloudSyncUiState(
  val isBackingUp: Boolean = false,
  val isRestoring: Boolean = false,
  val autoSyncEnabled: Boolean = false,
  val lastBackupAtMs: Long = 0L,
  val cloudPackCount: Int = 0,
  val statusMessage: String? = null,
  val errorMessage: String? = null,
)

val STICKER_PACK_CATEGORIES = listOf(
  "Мемы",
  "Реакции",
  "Животные",
  "Люди",
  "Игры",
  "Аниме",
  "Другое",
)

@Immutable
data class CustomStickerPack(
  val id: String,
  val title: String,
  val badgeEmoji: String = "🎨",
  val stickers: List<CustomStickerItem> = emptyList(),
  val createdAtMs: Long = 0L,
  val category: String = "",
)

fun encodePortableFavoriteStickersJson(items: List<CustomStickerItem>): String {
  val arr = JSONArray()
  items.filter { it.id.isNotBlank() }.distinctBy { it.id }.take(64).forEach { s ->
    arr.put(
      JSONObject().apply {
        put("id", s.id.take(48))
        put("label", s.label.take(24))
        put("emoji", s.emoji.take(8))
        put("startHex", s.startHex)
        put("endHex", s.endHex)
        if (s.imageUrl.isNotBlank() && s.imageUrl.length <= 512) {
          put("imageUrl", s.imageUrl)
        }
        if (s.inlineBase64.isNotBlank()) {
          put("inlineBase64", s.inlineBase64)
        }
        if (s.isAnimated) put("isAnimated", true)
        if (s.neonBorderHex != 0L) put("neonBorderHex", s.neonBorderHex)
        if (s.filterName.isNotBlank()) put("filterName", s.filterName.take(24))
        if (s.overlayStartHex != 0L) put("overlayStartHex", s.overlayStartHex)
        if (s.overlayEndHex != 0L) put("overlayEndHex", s.overlayEndHex)
        if (s.overlayAlpha > 0f) put("overlayAlpha", s.overlayAlpha.coerceIn(0f, 1f).toDouble())
      },
    )
  }
  return arr.toString()
}

fun decodePortableFavoriteStickersJson(raw: String): List<CustomStickerItem> {
  val trimmed = raw.trim()
  if (trimmed.isBlank()) return emptyList()
  return runCatching {
    val arr = if (trimmed.startsWith("{")) {
      val obj = JSONObject(trimmed)
      obj.optJSONArray("stickers") ?: obj.optJSONArray("favorites") ?: JSONArray()
    } else {
      JSONArray(trimmed)
    }
    buildList {
      for (i in 0 until arr.length().coerceAtMost(64)) {
        val obj = arr.optJSONObject(i) ?: continue
        val sId = obj.optString("id").trim().take(48)
        if (sId.isBlank()) continue
        val rawUrl = obj.optString("imageUrl").ifBlank { obj.optString("u") }.trim()
        val safeUrl = if (rawUrl.startsWith("https://", ignoreCase = true) || rawUrl.startsWith("http://", ignoreCase = true)) {
          rawUrl.take(512)
        } else {
          ""
        }
        val rawB64 = obj.optString("inlineBase64").ifBlank { obj.optString("b64") }
          .removePrefix("data:image/png;base64,")
          .removePrefix("data:image/webp;base64,")
          .removePrefix("data:image/jpeg;base64,")
        val sLabel = obj.optString("label").ifBlank { obj.optString("l") }.ifBlank { "Стикер" }.take(24)
        val sEmoji = obj.optString("emoji").ifBlank { obj.optString("e") }.ifBlank { "✨" }.take(8)
        val sStart = when {
          obj.has("startHex") -> obj.optLong("startHex", 0xFF06B6D4L)
          obj.has("s") -> obj.optLong("s", 0xFF06B6D4L)
          else -> 0xFF06B6D4L
        }
        val sEnd = when {
          obj.has("endHex") -> obj.optLong("endHex", 0xFF2563EBL)
          obj.has("n") -> obj.optLong("n", 0xFF2563EBL)
          else -> 0xFF2563EBL
        }
        val alphaRaw = obj.optDouble("overlayAlpha", 0.0)
        val safeAlpha = if (alphaRaw.isFinite()) alphaRaw.toFloat().coerceIn(0f, 1f) else 0f
        add(
          CustomStickerItem(
            id = sId,
            label = sLabel,
            emoji = sEmoji,
            startHex = sStart,
            endHex = sEnd,
            imageUrl = safeUrl,
            inlineBase64 = rawB64,
            isAnimated = obj.optBoolean("isAnimated", false) || rawB64.contains("image/gif", ignoreCase = true),
            neonBorderHex = obj.optLong("neonBorderHex", 0L),
            filterName = obj.optString("filterName", "").take(24),
            overlayStartHex = obj.optLong("overlayStartHex", 0L),
            overlayEndHex = obj.optLong("overlayEndHex", 0L),
            overlayAlpha = safeAlpha,
          ),
        )
      }
    }
  }.getOrDefault(emptyList())
}

enum class SharedStickerPackKind {
  CATALOG,
  CUSTOM,
  CLOUD,
}

@Immutable
data class SharedStickerPackPayload(
  val kind: SharedStickerPackKind,
  val packId: String,
  val title: String,
  val badgeEmoji: String,
  val description: String = "",
  val customStickers: List<CustomStickerItem> = emptyList(),
  val remoteStickers: List<RemoteStickerItem> = emptyList(),
)

object NovaStickerPackShareCodec {
  const val TOKEN_PREFIX = "pack|"
  const val CATALOG_PREFIX = "pack|cat|"
  const val CUSTOM_PREFIX = "pack|cust|"
  const val CLOUD_PREFIX = "pack|cloud|"

  fun isSharedPackToken(stickerId: String?): Boolean =
    stickerId != null && stickerId.startsWith(TOKEN_PREFIX)

  fun buildCatalogToken(packId: String): String =
    "${CATALOG_PREFIX}${packId.trim().take(48)}".take(64)

  fun buildCustomToken(packId: String): String =
    "${CUSTOM_PREFIX}${packId.trim().take(48)}".take(64)

  fun buildCloudToken(packId: String): String =
    "${CLOUD_PREFIX}${packId.trim().take(48)}".take(64)

  fun encodeCatalogPlaintext(item: StickerPackCatalogItem): String =
    org.json.JSONObject().apply {
      put("__nova_pack__", 1)
      put("kind", SharedStickerPackKind.CATALOG.name)
      put("id", item.id)
      put("title", item.titleRu)
      put("badge", item.badgeEmoji)
      put("desc", item.descriptionRu)
    }.toString()

  fun encodeCustomPlaintext(pack: CustomStickerPack): String {
    val arr = org.json.JSONArray()
    pack.stickers.take(16).forEach { stk ->
      arr.put(
        org.json.JSONObject().apply {
          put("id", stk.id.take(48))
          put("l", stk.label.take(24))
          put("e", stk.emoji.take(8))
          put("s", stk.startHex)
          put("n", stk.endHex)
          if (stk.imageUrl.isNotBlank() && stk.imageUrl.length <= 512) {
            put("u", stk.imageUrl)
          }
        },
      )
    }
    return org.json.JSONObject().apply {
      put("__nova_pack__", 1)
      put("kind", SharedStickerPackKind.CUSTOM.name)
      put("id", pack.id.take(48))
      put("title", pack.title.take(40))
      put("badge", pack.badgeEmoji.take(8))
      put("stickers", arr)
    }.toString()
  }

  fun encodeCloudPlaintext(pack: StorageStickerPack): String {
    val arr = org.json.JSONArray()
    pack.stickers.take(16).forEach { stk ->
      arr.put(
        org.json.JSONObject().apply {
          put("id", stk.id.take(48))
          put("l", stk.label.take(24))
          put("u", stk.imageUrl.take(512))
        },
      )
    }
    return org.json.JSONObject().apply {
      put("__nova_pack__", 1)
      put("kind", SharedStickerPackKind.CLOUD.name)
      put("id", pack.id.take(48))
      put("title", pack.title.take(40))
      put("badge", pack.badgeEmoji.take(8))
      put("desc", pack.description.take(120))
      put("stickers", arr)
    }.toString()
  }

  fun decode(stickerId: String?, bodyText: String): SharedStickerPackPayload? {
    val token = stickerId?.trim().orEmpty()
    if (!token.startsWith(TOKEN_PREFIX)) return null

    val parsedJson = runCatching {
      val trimmed = bodyText.trim()
      if (trimmed.startsWith("{")) org.json.JSONObject(trimmed) else null
    }.getOrNull()

    val kind = when {
      token.startsWith(CATALOG_PREFIX) -> SharedStickerPackKind.CATALOG
      token.startsWith(CLOUD_PREFIX) -> SharedStickerPackKind.CLOUD
      token.startsWith(CUSTOM_PREFIX) -> SharedStickerPackKind.CUSTOM
      else -> when (parsedJson?.optString("kind")) {
        SharedStickerPackKind.CATALOG.name -> SharedStickerPackKind.CATALOG
        SharedStickerPackKind.CLOUD.name -> SharedStickerPackKind.CLOUD
        else -> SharedStickerPackKind.CUSTOM
      }
    }
    val tokenPackId = when {
      token.startsWith(CATALOG_PREFIX) -> token.removePrefix(CATALOG_PREFIX)
      token.startsWith(CUSTOM_PREFIX) -> token.removePrefix(CUSTOM_PREFIX)
      token.startsWith(CLOUD_PREFIX) -> token.removePrefix(CLOUD_PREFIX)
      else -> token.removePrefix(TOKEN_PREFIX)
    }
    val packId = parsedJson?.optString("id")?.ifBlank { tokenPackId } ?: tokenPackId
    val title = parsedJson?.optString("title")?.ifBlank { null }
      ?: bodyText.takeUnless { it.trim().startsWith("{") }?.take(48)?.ifBlank { null }
      ?: "Анимированный стикерпак"
    val badge = parsedJson?.optString("badge")?.ifBlank { null } ?: "✨"
    val desc = parsedJson?.optString("desc").orEmpty()

    val customList = mutableListOf<CustomStickerItem>()
    val remoteList = mutableListOf<RemoteStickerItem>()
    val arr = parsedJson?.optJSONArray("stickers")
    if (arr != null) {
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val sid = obj.optString("id").ifBlank { "sp_${packId}_$i" }
        val lbl = obj.optString("l").ifBlank { "Стикер" }
        val url = obj.optString("u")
        if (kind == SharedStickerPackKind.CLOUD) {
          if (url.isNotBlank()) {
            remoteList.add(RemoteStickerItem(id = sid, label = lbl, imageUrl = url, packId = packId, packTitle = title))
          }
        } else {
          customList.add(
            CustomStickerItem(
              id = sid,
              label = lbl,
              emoji = obj.optString("e").ifBlank { "✨" },
              startHex = obj.optLong("s", 0xFF06B6D4L),
              endHex = obj.optLong("n", 0xFF2563EBL),
              imageUrl = url,
            ),
          )
        }
      }
    }
    return SharedStickerPackPayload(
      kind = kind,
      packId = packId,
      title = title,
      badgeEmoji = badge,
      description = desc,
      customStickers = customList,
      remoteStickers = remoteList,
    )
  }

  fun formatPreview(stickerId: String?, bodyText: String): String {
    val decoded = decode(stickerId, bodyText)
    return if (decoded != null) {
      "🎁 Стикерпак: ${decoded.badgeEmoji} ${decoded.title}"
    } else {
      "Стикер: $bodyText"
    }
  }
}

@Immutable
@Keep
data class DeviceAccountRecord(
  val uid: String = "",
  val login: String = "",
  val novaId: String = "",
  val displayName: String = "",
  val googleEmail: String = "",
  val googleEmailBound: Boolean = false,
  val passwordSalt: String = "",
  val passwordHash: String = "",
  val addedAtMs: Long = 0L,
)

enum class SenderType {
  USER,
  AI,
  SYSTEM,
  ;

  companion object {
    fun fromRaw(raw: String?): SenderType =
      entries.firstOrNull { it.name == raw } ?: USER
  }
}

enum class ThemeMode(val labelRu: String) {
  SYSTEM("Системная"),
  DARK("Тёмная"),
  LIGHT("Светлая"),
  ;

  companion object {
    fun fromRaw(raw: String?): ThemeMode =
      entries.firstOrNull { it.name == raw } ?: SYSTEM
  }
}

enum class AppMode(val labelRu: String, val descRu: String) {
  STANDARD("Для всех", "Стандартный режим мессенджера"),
  EMPLOYEE_CONSOLE("Консоль", "Защищённый режим с верификацией паролем"),
  ;

  companion object {
    fun fromRaw(raw: String?): AppMode =
      entries.firstOrNull { it.name == raw } ?: STANDARD
  }
}

enum class MessageDeliveryStatus(val labelRu: String) {
  SENT("Отправлено"),
  DELIVERED("Доставлено"),
  READ("Прочитано"),
  ;

  companion object {
    fun fromRaw(raw: String?): MessageDeliveryStatus =
      entries.firstOrNull { it.name == raw } ?: DELIVERED
  }
}

enum class ChatWallpaperTheme(
  val labelRu: String,
  val startHexDark: Long,
  val endHexDark: Long,
  val startHexLight: Long,
  val endHexLight: Long,
  val preferredPattern: ChatWallpaperPattern? = null,
) {
  DEFAULT("Стандартный", 0xFF0A0F1E, 0xFF0A0F1E, 0xFFF8FAFC, 0xFFF8FAFC),
  GRID_BLUEPRINT("Сетка", 0xFF071324, 0xFF0E1D36, 0xFFF0F7FF, 0xFFE2EEFC, ChatWallpaperPattern.GRID),
  MIDNIGHT_AURORA("Северное сияние", 0xFF0B162C, 0xFF162844, 0xFFEFF6FF, 0xFFE0F2FE),
  OCEAN_DEPTH("Глубокий океан", 0xFF061B26, 0xFF0F2D3E, 0xFFECFEFF, 0xFFE0F2FE),
  EMERALD_MIST("Изумрудный бриз", 0xFF071F19, 0xFF11352C, 0xFFECFDF5, 0xFFD1FAE5),
  SUNSET_PLUM("Неоновый закат", 0xFF1D1029, 0xFF33183C, 0xFFFDF2F8, 0xFFF3E8FF),
  CYBER_NEON("Кибер неон", 0xFF0B1026, 0xFF1B1442, 0xFFF5F3FF, 0xFFEDE9FE),
  ROSE_QUARTZ("Розовый кварц", 0xFF1F0D1B, 0xFF34132C, 0xFFFFF1F6, 0xFFFCE7F3),
  WARM_SAND("Тёплый песок", 0xFF1E1710, 0xFF2D2216, 0xFFFFFBEB, 0xFFFEF3C7),
  GRAPHITE_MINIMAL("Графит", 0xFF121318, 0xFF1E2028, 0xFFF4F4F5, 0xFFE4E4E7),
  COSMIC_GOLD("Золотой космос", 0xFF1C1306, 0xFF3B240C, 0xFFFFFBEB, 0xFFFDE68A),
  ARCTIC_MINT("Арктическая мята", 0xFF062024, 0xFF0F3D3E, 0xFFF0FDFA, 0xFFCCFBF1),
  CRIMSON_DUSK("Малиновый закат", 0xFF240914, 0xFF4C0D26, 0xFFFFF1F2, 0xFFFFE4E6),
  FOREST_NIGHT("Лесная ночь", 0xFF071A11, 0xFF143824, 0xFFF0FDF4, 0xFFDCFCE7),
  LAVENDER_DREAM("Лавандовый сон", 0xFF191230, 0xFF312259, 0xFFF5F3FF, 0xFFDDD6FE),
  ROYAL_COBALT("Королевский синий", 0xFF08142E, 0xFF152C5B, 0xFFEFF6FF, 0xFFDBEAFE),
  NEBULA_VIOLET("Туманность", 0xFF1A0F2E, 0xFF3D1D66, 0xFFFDF4FF, 0xFFF3E8FF),
  GLACIER_ICE("Ледник", 0xFF071B2B, 0xFF123C59, 0xFFF0F9FF, 0xFFBAE6FD),
  CYBERPUNK_SUNRISE("Киберрассвет", 0xFF230A20, 0xFF4B1638, 0xFFFFF1F2, 0xFFFCE7F3),
  MIDNIGHT_JADE("Ночной нефрит", 0xFF061E19, 0xFF0F3F34, 0xFFECFDF5, 0xFFA7F3D0),
  ;

  companion object {
    fun fromRaw(raw: String?): ChatWallpaperTheme =
      entries.firstOrNull { it.name == raw } ?: DEFAULT
  }
}

data class CustomGradientSpec(
  val startArgb: Long,
  val endArgb: Long,
  val direction: Int = 0, // 0=Vertical, 1=Diagonal, 2=Horizontal, 3=Radial
)

object ChatWallpaperResolver {
  const val SOLID_PREFIX = "SOLID:#"
  const val GRAD_PREFIX = "GRAD:#"
  const val IMAGE_PREFIX = "IMG:"
  const val GLOBAL_IMAGE_TOKEN = "IMG:global_bg"

  val GRADIENT_DIRECTION_LABELS: List<String> = listOf(
    "Сверху вниз",
    "Диагональ",
    "Слева направо",
    "Радиально",
  )

  val CURATED_SOLID_COLORS: List<Pair<String, Long>> = listOf(
    "Ночной обсидиан" to 0xFF090D16L,
    "Тёмный сапфир" to 0xFF0E1B33L,
    "Глубокий петроль" to 0xFF0B2B36L,
    "Хвойный лес" to 0xFF0D2B20L,
    "Тёмная слива" to 0xFF251233L,
    "Бордовый бархат" to 0xFF33101EL,
    "Графитовый шифер" to 0xFF1E2430L,
    "Антрацит" to 0xFF18181BL,
    "Небесный лёд" to 0xFFE0F2FEL,
    "Мятный бриз" to 0xFFDCFCE7L,
    "Тёплый крем" to 0xFFFEF3C7L,
    "Розовая пудра" to 0xFFFCE7F3L,
    "Нежная лаванда" to 0xFFEDE9FEL,
    "Светлый кварц" to 0xFFE2E8F0L,
  )

  val CURATED_CUSTOM_GRADIENT_SEEDS: List<Triple<String, Long, Long>> = listOf(
    Triple("Ночной циан", 0xFF071324L, 0xFF0891B2L),
    Triple("Неон индиго", 0xFF1E1B4BL, 0xFF7C3AEDL),
    Triple("Кибер закат", 0xFF3B0764L, 0xFFDB2777L),
    Triple("Аврора лес", 0xFF06201BL, 0xFF059669L),
    Triple("Лава и золото", 0xFF3B0A1EL, 0xFFD97706L),
    Triple("Утреннее небо", 0xFFE0F2FEL, 0xFFC7D2FEL),
    Triple("Мятный шёлк", 0xFFECFDF5L, 0xFFA7F3D0L),
    Triple("Персиковый рассвет", 0xFFFFF7EDL, 0xFFFECDD3L),
  )

  fun isSolidColorRaw(raw: String?): Boolean =
    parseSolidColorArgb(raw) != null

  fun isCustomGradientRaw(raw: String?): Boolean =
    parseCustomGradient(raw) != null

  fun isCustomImageRaw(raw: String?): Boolean =
    parseCustomImageToken(raw) != null

  fun parseCustomImageToken(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    if (!trimmed.startsWith(IMAGE_PREFIX, ignoreCase = false)) return null
    val key = trimmed.substring(IMAGE_PREFIX.length).trim()
    return key.takeIf { it.isNotEmpty() && it.length <= 36 }
  }

  fun encodeCustomImageToken(key: String): String {
    val clean = key.trim().ifEmpty { "global_bg" }.take(36)
    return "$IMAGE_PREFIX$clean"
  }

  fun parseCustomGradient(raw: String?): CustomGradientSpec? {
    val trimmed = raw?.trim().orEmpty()
    if (!trimmed.startsWith(GRAD_PREFIX, ignoreCase = true)) return null
    val body = trimmed.substring(GRAD_PREFIX.length)
    val parts = body.split(':')
    if (parts.size < 2) return null
    val startHex = parts[0].removePrefix("#")
    val endHex = parts[1].removePrefix("#")
    if (startHex.length != 6 || endHex.length != 6) return null
    val startRgb = startHex.toLongOrNull(16) ?: return null
    val endRgb = endHex.toLongOrNull(16) ?: return null
    val dir = parts.getOrNull(2)?.toIntOrNull()?.coerceIn(0, 3) ?: 0
    return CustomGradientSpec(
      startArgb = 0xFF000000L or startRgb,
      endArgb = 0xFF000000L or endRgb,
      direction = dir,
    )
  }

  fun encodeCustomGradient(startArgb: Long, endArgb: Long, direction: Int = 0): String {
    val s = (startArgb and 0xFFFFFFL).toString(16).uppercase().padStart(6, '0')
    val e = (endArgb and 0xFFFFFFL).toString(16).uppercase().padStart(6, '0')
    val dir = direction.coerceIn(0, 3)
    return "${GRAD_PREFIX}$s:#$e:$dir"
  }

  fun parseSolidColorArgb(raw: String?): Long? {
    val trimmed = raw?.trim().orEmpty()
    if (!trimmed.startsWith(SOLID_PREFIX, ignoreCase = true)) return null
    val hex = trimmed.substring(SOLID_PREFIX.length)
    if (hex.length != 6 || !hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
      return null
    }
    val rgb = hex.toLongOrNull(16) ?: return null
    return 0xFF000000L or rgb
  }

  fun encodeSolidColor(argb: Long): String {
    val rgb = argb and 0xFFFFFFL
    return "$SOLID_PREFIX${rgb.toString(16).uppercase().padStart(6, '0')}"
  }

  fun formatHexLabel(argb: Long): String {
    val rgb = argb and 0xFFFFFFL
    return "#${rgb.toString(16).uppercase().padStart(6, '0')}"
  }

  fun resolveBackgroundColors(
    rawWallpaperTheme: String?,
    defaultTheme: ChatWallpaperTheme,
    isDarkTheme: Boolean,
  ): Pair<Long, Long> {
    parseCustomGradient(rawWallpaperTheme)?.let { grad ->
      return grad.startArgb to grad.endArgb
    }
    parseSolidColorArgb(rawWallpaperTheme)?.let { solid ->
      return solid to solid
    }
    if (isCustomImageRaw(rawWallpaperTheme)) {
      return 0xFF080D18L to 0xFF0F172AL
    }
    val parsed = ChatWallpaperTheme.fromRaw(rawWallpaperTheme)
    val effective = if (parsed == ChatWallpaperTheme.DEFAULT) defaultTheme else parsed
    return if (isDarkTheme) {
      effective.startHexDark to effective.endHexDark
    } else {
      effective.startHexLight to effective.endHexLight
    }
  }

  fun isColorDark(argb: Long): Boolean {
    val r = ((argb ushr 16) and 0xFFL) / 255.0
    val g = ((argb ushr 8) and 0xFFL) / 255.0
    val b = (argb and 0xFFL) / 255.0
    val luminance = 0.299 * r + 0.587 * g + 0.114 * b
    return luminance < 0.52
  }

  fun hsvToArgb(hue: Float, saturation: Float, value: Float): Long {
    val h = ((hue % 360f) + 360f) % 360f
    val s = saturation.coerceIn(0f, 1f)
    val v = value.coerceIn(0f, 1f)
    val c = v * s
    val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
    val m = v - c
    val (rf, gf, bf) = when {
      h < 60f -> Triple(c, x, 0f)
      h < 120f -> Triple(x, c, 0f)
      h < 180f -> Triple(0f, c, x)
      h < 240f -> Triple(0f, x, c)
      h < 300f -> Triple(x, 0f, c)
      else -> Triple(c, 0f, x)
    }
    val r = kotlin.math.round((rf + m) * 255f).toInt().coerceIn(0, 255).toLong()
    val g = kotlin.math.round((gf + m) * 255f).toInt().coerceIn(0, 255).toLong()
    val b = kotlin.math.round((bf + m) * 255f).toInt().coerceIn(0, 255).toLong()
    return 0xFF000000L or (r shl 16) or (g shl 8) or b
  }

  fun argbToHsv(argb: Long): FloatArray {
    val r = ((argb ushr 16) and 0xFFL) / 255f
    val g = ((argb ushr 8) and 0xFFL) / 255f
    val b = (argb and 0xFFL) / 255f
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val h = when {
      delta == 0f -> 0f
      max == r -> 60f * (((g - b) / delta) % 6f)
      max == g -> 60f * (((b - r) / delta) + 2f)
      else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    val s = if (max == 0f) 0f else delta / max
    return floatArrayOf(h, s, max)
  }
}

enum class ChatWallpaperPattern(val labelRu: String, val descRu: String) {
  NONE("Чистый", "Без узора"),
  GRID("Сетка", "Чёткая инженерная сетка"),
  DOTS("Точки", "Минималистичная матрица точек"),
  DIAGONAL("Полосы", "Тонкие диагональные линии"),
  MATRIX("Матрица", "Двойная координатная сетка"),
  WAVES("Волны", "Плавные синусоидальные волны"),
  HEXAGON("Соты", "Геометрическая сотовая сетка"),
  STARS("Космос", "Россыпь звёзд и искр"),
  ;

  companion object {
    fun fromRaw(raw: String?): ChatWallpaperPattern =
      entries.firstOrNull { it.name == raw } ?: NONE
  }
}

enum class AvatarAnimationStyle(val labelRu: String, val shortDescRu: String) {
  NONE("Статика", "Без эффекта"),
  PULSE_GLOW("Пульс", "Мягкое неоновое сияние"),
  NEON_RING("Неон-кольцо", "Вращающийся градиент"),
  ORBIT_SPARK("Орбита", "Бегущая по орбите искра"),
  AURORA_WAVE("Аврора", "Живой перелив оттенков"),
  ;

  companion object {
    fun fromRaw(raw: String?): AvatarAnimationStyle =
      entries.firstOrNull { it.name == raw } ?: NONE
  }
}

enum class ChatBubbleAccent(
  val labelRu: String,
  val darkHex: Long,
  val lightHex: Long,
  val darkEndHex: Long = darkHex,
  val lightEndHex: Long = lightHex,
  val isGradient: Boolean = false,
) {
  DEFAULT("Классический", 0xFF1E3A8A, 0xFF2563EB),
  CYAN("Кибер Циан", 0xFF0E7490, 0xFF0891B2),
  INDIGO("Ультра Индиго", 0xFF4338CA, 0xFF4F46E5),
  EMERALD("Изумруд", 0xFF047857, 0xFF059669),
  CORAL("Коралл", 0xFFBE185D, 0xFFDB2777),
  AMBER("Янтарь", 0xFFB45309, 0xFFD97706),
  GRADIENT_NEON(
    labelRu = "Неон градиент",
    darkHex = 0xFF0E7490,
    lightHex = 0xFF0891B2,
    darkEndHex = 0xFF4338CA,
    lightEndHex = 0xFF4F46E5,
    isGradient = true,
  ),
  GRADIENT_AURORA(
    labelRu = "Аврора градиент",
    darkHex = 0xFF047857,
    lightHex = 0xFF059669,
    darkEndHex = 0xFF0E7490,
    lightEndHex = 0xFF0284C7,
    isGradient = true,
  ),
  GRADIENT_SUNSET(
    labelRu = "Закат градиент",
    darkHex = 0xFFBE185D,
    lightHex = 0xFFDB2777,
    darkEndHex = 0xFFB45309,
    lightEndHex = 0xFFEA580C,
    isGradient = true,
  ),
  GRADIENT_AMETHYST(
    labelRu = "Аметист",
    darkHex = 0xFF5B21B6,
    lightHex = 0xFF7C3AED,
    darkEndHex = 0xFF9D174D,
    lightEndHex = 0xFFDB2777,
    isGradient = true,
  ),
  GRADIENT_OCEAN(
    labelRu = "Океан",
    darkHex = 0xFF1E3A8A,
    lightHex = 0xFF2563EB,
    darkEndHex = 0xFF0F766E,
    lightEndHex = 0xFF0D9488,
    isGradient = true,
  ),
  GRADIENT_COSMIC(
    labelRu = "Космос",
    darkHex = 0xFF9A3412,
    lightHex = 0xFFC2410C,
    darkEndHex = 0xFF9F1239,
    lightEndHex = 0xFFE11D48,
    isGradient = true,
  ),
  GRADIENT_MIDNIGHT(
    labelRu = "Полночь",
    darkHex = 0xFF1E293B,
    lightHex = 0xFF334155,
    darkEndHex = 0xFF4338CA,
    lightEndHex = 0xFF4F46E5,
    isGradient = true,
  ),
  GRADIENT_TOXIC_MINT(
    labelRu = "Неон-мята",
    darkHex = 0xFF065F46,
    lightHex = 0xFF10B981,
    darkEndHex = 0xFF0E7490,
    lightEndHex = 0xFF06B6D4,
    isGradient = true,
  ),
  ;

  fun startHex(isDark: Boolean): Long = if (isDark) darkHex else lightHex

  fun endHex(isDark: Boolean): Long = if (isDark) darkEndHex else lightEndHex

  companion object {
    val gradientPresets: List<ChatBubbleAccent>
      get() = entries.filter { it.isGradient }

    val solidPresets: List<ChatBubbleAccent>
      get() = entries.filter { !it.isGradient }

    fun fromRaw(raw: String?): ChatBubbleAccent =
      entries.firstOrNull { it.name == raw } ?: DEFAULT
  }
}

enum class ChatBubbleShapeStyle(val labelRu: String, val outerDp: Int, val innerDp: Int) {
  ROUNDED("Классика", 18, 4),
  SOFT("Мягкие", 24, 8),
  COMPACT("Строгие", 12, 3),
  PILL("Капсула", 26, 10),
  ;

  companion object {
    fun fromRaw(raw: String?): ChatBubbleShapeStyle =
      entries.firstOrNull { it.name == raw } ?: ROUNDED
  }
}

enum class BubbleTailStyle(val labelRu: String, val descRu: String) {
  TELEGRAM_CURVE("Плавный хвостик", "Изогнутый хвостик Telegram"),
  CLASSIC_DROP("Мягкая капля", "Асимметричный скошенный угол"),
  SHARP_CUT("Острый срез", "Чёткий уголок 2–3 dp"),
  NO_TAIL("Без хвостика", "Симметричные скруглённые углы"),
  ;

  companion object {
    fun fromRaw(raw: String?): BubbleTailStyle =
      entries.firstOrNull { it.name == raw } ?: CLASSIC_DROP
  }
}

enum class MessengerAccentPalette(
  val labelRu: String,
  val primaryDarkHex: Long,
  val primaryLightHex: Long,
  val secondaryDarkHex: Long,
  val secondaryLightHex: Long,
  val containerDarkHex: Long,
  val containerLightHex: Long,
) {
  CYBER_CYAN(
    labelRu = "Циан",
    primaryDarkHex = 0xFF38BDF8,
    primaryLightHex = 0xFF2563EB,
    secondaryDarkHex = 0xFF06B6D4,
    secondaryLightHex = 0xFF0891B2,
    containerDarkHex = 0xFF143554,
    containerLightHex = 0xFFDBEAFE,
  ),
  DISCORD_BLURPLE(
    labelRu = "Индиго",
    primaryDarkHex = 0xFF818CF8,
    primaryLightHex = 0xFF4F46E5,
    secondaryDarkHex = 0xFFA78BFA,
    secondaryLightHex = 0xFF7C3AED,
    containerDarkHex = 0xFF26235C,
    containerLightHex = 0xFFE0E7FF,
  ),
  EMERALD_MATRIX(
    labelRu = "Изумруд",
    primaryDarkHex = 0xFF34D399,
    primaryLightHex = 0xFF059669,
    secondaryDarkHex = 0xFF2DD4BF,
    secondaryLightHex = 0xFF0D9488,
    containerDarkHex = 0xFF0F382C,
    containerLightHex = 0xFFD1FAE5,
  ),
  CRIMSON_NEON(
    labelRu = "Рубин",
    primaryDarkHex = 0xFFF472B6,
    primaryLightHex = 0xFFDB2777,
    secondaryDarkHex = 0xFFFB7185,
    secondaryLightHex = 0xFFE11D48,
    containerDarkHex = 0xFF4A1633,
    containerLightHex = 0xFFFCE7F3,
  ),
  AMBER_SOLAR(
    labelRu = "Янтарь",
    primaryDarkHex = 0xFFFBBF24,
    primaryLightHex = 0xFFD97706,
    secondaryDarkHex = 0xFFFB923C,
    secondaryLightHex = 0xFFEA580C,
    containerDarkHex = 0xFF472A0E,
    containerLightHex = 0xFFFEF3C7,
  ),
  ROYAL_COBALT(
    labelRu = "Сапфир",
    primaryDarkHex = 0xFF60A5FA,
    primaryLightHex = 0xFF1D4ED8,
    secondaryDarkHex = 0xFF38BDF8,
    secondaryLightHex = 0xFF0284C7,
    containerDarkHex = 0xFF142D5C,
    containerLightHex = 0xFFDBEAFE,
  ),
  ;

  companion object {
    fun fromRaw(raw: String?): MessengerAccentPalette =
      entries.firstOrNull { it.name == raw } ?: CYBER_CYAN
  }
}

enum class AvatarCornerStyle(val labelRu: String, val cornerPercent: Int) {
  CIRCLE("Круг", 50),
  SQUIRCLE("Сквиркл", 30),
  SOFT_SQUARE("Плитка", 18),
  ;

  companion object {
    fun fromRaw(raw: String?): AvatarCornerStyle =
      entries.firstOrNull { it.name == raw } ?: CIRCLE
  }
}

enum class ChatFontScale(val labelRu: String, val multiplier: Float) {
  SMALL("Компактный", 0.90f),
  NORMAL("Обычный", 1.00f),
  LARGE("Крупный", 1.15f),
  ;

  companion object {
    fun fromRaw(raw: String?): ChatFontScale =
      entries.firstOrNull { it.name == raw } ?: NORMAL
  }
}

enum class NovaAppFont(
  val labelRu: String,
  val subtitleRu: String,
  val previewSample: String,
) {
  DEFAULT("Notechat", "Space + Jakarta", "Чёткий баланс"),
  SYSTEM("Системный", "По умолчанию", "Стандартный шрифт"),
  MONO("Моноширинный", "Monospace", "code_mode()"),
  SERIF("С засечками", "Serif", "Книжный стиль"),
  INTER("Inter", "Универсальный", "Чистый интерфейс"),
  MANROPE("Manrope", "Техно", "Точный баланс"),
  NUNITO("Nunito", "Дружелюбный", "Плавные формы"),
  RUBIK("Rubik", "Округлый", "Мягкий ритм"),
  MONTSERRAT("Montserrat", "Модерн", "Геометрия"),
  COMFORTAA("Comfortaa", "Футуризм", "Воздушный"),
  ROBOTO_SLAB("Roboto Slab", "Брусковый", "Чёткие засечки"),
  LORA("Lora", "Литературный", "Книжный тон"),
  PLAYFAIR("Playfair", "Классика", "Журнальный"),
  FIRA_CODE("Fira Code", "Разработка", "-> code_tag()"),
  OSWALD("Oswald", "Узкий дисплей", "Плотный ритм"),
  CAVEAT("Caveat", "Рукопись", "От руки"),
  BAD_SCRIPT("Bad Script", "Каллиграфия", "Живой почерк"),
  ;

  companion object {
    val CORE_FAMILIES: List<NovaAppFont>
      get() = listOf(SYSTEM, MONO, SERIF)

    val DESIGNER_FAMILIES: List<NovaAppFont>
      get() = listOf(
        DEFAULT,
        INTER,
        MANROPE,
        NUNITO,
        RUBIK,
        MONTSERRAT,
        COMFORTAA,
        ROBOTO_SLAB,
        LORA,
        PLAYFAIR,
        FIRA_CODE,
        OSWALD,
        CAVEAT,
        BAD_SCRIPT,
      )

    fun fromRaw(raw: String?): NovaAppFont =
      entries.firstOrNull { it.name == raw } ?: DEFAULT
  }
}

object PasswordVerificationAccess {
  private const val ACCESS_SALT = "NOVA_PWD_SALT_2026_K9X"
  private const val ACCESS_DOMAIN = "NOVA_ACCESS_VERIFY_V1"
  private const val EXPECTED_DIGEST_HEX =
    "2ef261c7d9255807b2ee055c8be0c20cff64465daf73d51078f47eba6a5772b5"

  fun verifyPassword(input: String): Boolean {
    if (input.isEmpty()) return false
    val payload = "$ACCESS_SALT:$input:$ACCESS_DOMAIN"
    val digest = java.security.MessageDigest.getInstance("SHA-256")
      .digest(payload.toByteArray(Charsets.UTF_8))
    val actualHex = digest.joinToString("") { "%02x".format(it) }
    return java.security.MessageDigest.isEqual(
      actualHex.toByteArray(Charsets.UTF_8),
      EXPECTED_DIGEST_HEX.toByteArray(Charsets.UTF_8),
    )
  }

  fun canEnterConsole(isPasswordVerified: Boolean): Boolean = isPasswordVerified

  fun resolveEffectiveAppMode(requested: AppMode, isPasswordVerified: Boolean): AppMode =
    if (requested == AppMode.EMPLOYEE_CONSOLE && isPasswordVerified) AppMode.EMPLOYEE_CONSOLE
    else AppMode.STANDARD
}

val REPORT_REASONS_RU = listOf(
  "Спам и реклама",
  "Оскорбления и агрессия",
  "Мошенничество",
  "Выдача за другого человека",
  "Нарушение правил Notechat",
)

enum class PrivacyAudience(val labelRu: String, val shortDescRu: String) {
  EVERYONE("Все", "Видно всем пользователям Notechat"),
  CONTACTS("Контакты", "Только собеседникам из ваших чатов"),
  NOBODY("Никто", "Скрыто от всех пользователей"),
  ;

  companion object {
    fun fromRaw(raw: String?): PrivacyAudience =
      entries.firstOrNull { it.name == raw } ?: EVERYONE
  }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class DirectoryProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val novaId: String = "",
  val displayName: String = "",
  val username: String = "",
  val bio: String = "",
  val avatarUrl: String = "",
  val avatarPreset: String = "nova_cyan",
  val avatarAnimation: String = "",
  val bannerPreset: String = "nova_cyan",
  val roleBadge: String = "",
  val profileLink: String = "",
  val city: String = "",
  val birthday: String = "",
  val status: String = UserStatus.ONLINE.name,
  val customStatus: String = "",
  val publicKey: String = "",
  val discoverable: Boolean = true,
  val online: Boolean = true,
  val lastSeenVisibility: String = PrivacyAudience.EVERYONE.name,
  val groupInvitePolicy: String = PrivacyAudience.EVERYONE.name,
  val listeningTrackTitle: String = "",
  val listeningTrackArtist: String = "",
  val listeningUpdatedAtMs: Long = 0L,
  @ServerTimestamp val lastSeenAt: Timestamp? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedStatus: UserStatus
    get() = UserStatus.fromRaw(status)

  val parsedAvatarAnimation: AvatarAnimationStyle
    get() {
      if (avatarAnimation == AvatarAnimationStyle.NONE.name) return AvatarAnimationStyle.NONE
      if (avatarAnimation.isNotBlank()) return AvatarAnimationStyle.fromRaw(avatarAnimation)
      return AVATAR_PRESETS.firstOrNull { it.id == avatarPreset }?.defaultAnimation
        ?: AvatarAnimationStyle.NONE
    }

  val parsedLastSeenVisibility: PrivacyAudience
    get() = PrivacyAudience.fromRaw(lastSeenVisibility)

  val parsedGroupInvitePolicy: PrivacyAudience
    get() = PrivacyAudience.fromRaw(groupInvitePolicy)

  fun isActivelyOnline(nowMs: Long = System.currentTimeMillis()): Boolean {
    if (parsedStatus == UserStatus.INVISIBLE || !online) return false
    val seenMs = lastSeenAt?.toDate()?.time
    if (seenMs != null && nowMs - seenMs > 180_000L) return false
    return true
  }

  fun isLastSeenVisibleTo(
    viewerUid: String = "",
    isViewerContact: Boolean = true,
    viewerSharesLastSeen: Boolean = true,
  ): Boolean {
    if (viewerUid.isNotBlank() && viewerUid == userId) return true
    if (!viewerSharesLastSeen) return false
    return when (parsedLastSeenVisibility) {
      PrivacyAudience.EVERYONE -> true
      PrivacyAudience.CONTACTS -> isViewerContact
      PrivacyAudience.NOBODY -> false
    }
  }

  fun isOnlineVisibleTo(
    viewerUid: String = "",
    isViewerContact: Boolean = true,
    viewerSharesLastSeen: Boolean = true,
    nowMs: Long = System.currentTimeMillis(),
  ): Boolean {
    if (!isLastSeenVisibleTo(viewerUid, isViewerContact, viewerSharesLastSeen)) return false
    return isActivelyOnline(nowMs)
  }

  fun canBeAddedToGroupBy(isInviterContact: Boolean): Boolean =
    when (parsedGroupInvitePolicy) {
      PrivacyAudience.EVERYONE -> true
      PrivacyAudience.CONTACTS -> isInviterContact
      PrivacyAudience.NOBODY -> false
    }

  fun hasFreshListeningTrack(nowMs: Long = System.currentTimeMillis()): Boolean {
    if (listeningTrackTitle.isBlank() || listeningUpdatedAtMs <= 0L) return false
    return (nowMs - listeningUpdatedAtMs) <= 6L * 60L * 60L * 1000L
  }

  fun listeningLabel(): String {
    val title = listeningTrackTitle.trim()
    if (title.isBlank()) return ""
    val artist = listeningTrackArtist.trim()
    return if (artist.isNotBlank() && !artist.equals("Неизвестный исполнитель", ignoreCase = true)) {
      "$title — $artist"
    } else {
      title
    }
  }

  fun isListeningVisibleTo(
    viewerUid: String = "",
    isViewerContact: Boolean = true,
    viewerSharesLastSeen: Boolean = true,
    nowMs: Long = System.currentTimeMillis(),
  ): Boolean {
    if (!hasFreshListeningTrack(nowMs)) return false
    if (viewerUid.isNotBlank() && viewerUid == userId) return true
    if (parsedStatus == UserStatus.INVISIBLE) return false
    return isLastSeenVisibleTo(
      viewerUid = viewerUid,
      isViewerContact = isViewerContact,
      viewerSharesLastSeen = viewerSharesLastSeen,
    )
  }

  fun presenceLabelRu(nowMs: Long = System.currentTimeMillis()): String =
    presenceLabelForViewer(nowMs = nowMs)

  fun presenceLabelForViewer(
    viewerUid: String = "",
    isViewerContact: Boolean = true,
    viewerSharesLastSeen: Boolean = true,
    nowMs: Long = System.currentTimeMillis(),
  ): String {
    if (parsedStatus == UserStatus.INVISIBLE) return UserStatus.INVISIBLE.labelRu
    if (!isLastSeenVisibleTo(viewerUid, isViewerContact, viewerSharesLastSeen)) {
      return "Был(а) недавно"
    }
    if (isActivelyOnline(nowMs)) return parsedStatus.labelRu
    val seenMs = lastSeenAt?.toDate()?.time
    if (seenMs != null && seenMs > 0L) {
      val diffMin = ((nowMs - seenMs) / 60_000L).coerceAtLeast(0L)
      return when {
        diffMin < 60L -> "Был в сети ${diffMin.coerceAtLeast(1L)} мин назад"
        diffMin < 24L * 60L -> {
          val calSeen = java.util.Calendar.getInstance().apply { timeInMillis = seenMs }
          val calNow = java.util.Calendar.getInstance().apply { timeInMillis = nowMs }
          val hh = calSeen.get(java.util.Calendar.HOUR_OF_DAY)
          val mm = calSeen.get(java.util.Calendar.MINUTE)
          val timeStr = String.format(java.util.Locale.US, "%02d:%02d", hh, mm)
          if (calSeen.get(java.util.Calendar.DAY_OF_YEAR) == calNow.get(java.util.Calendar.DAY_OF_YEAR) &&
            calSeen.get(java.util.Calendar.YEAR) == calNow.get(java.util.Calendar.YEAR)
          ) {
            "Был в сети в $timeStr"
          } else {
            "Был в сети вчера в $timeStr"
          }
        }
        else -> "Был в сети давно"
      }
    }
    return "Был недавно"
  }

  fun profileCompletenessPercent(): Int {
    var filled = 0
    val total = 8
    if (displayName.isNotBlank()) filled++
    if (username.isNotBlank()) filled++
    if (bio.isNotBlank()) filled++
    if (customStatus.isNotBlank()) filled++
    if (roleBadge.isNotBlank()) filled++
    if (city.isNotBlank()) filled++
    if (birthday.isNotBlank()) filled++
    if (avatarUrl.isNotBlank() || avatarPreset != "nova_cyan") filled++
    return ((filled * 100) / total).coerceIn(0, 100)
  }
}

data class ProfileBannerPreset(
  val id: String,
  val labelRu: String,
  val startHex: Long,
  val endHex: Long,
)

val PROFILE_BANNER_PRESETS = listOf(
  ProfileBannerPreset("nova_cyan", "Неон", 0xFF0A2A4A, 0xFF06B6D4),
  ProfileBannerPreset("electric_indigo", "Индиго", 0xFF1E1B4B, 0xFF6366F1),
  ProfileBannerPreset("emerald_pulse", "Изумруд", 0xFF064E3B, 0xFF10B981),
  ProfileBannerPreset("sunset_amber", "Закат", 0xFF7C2D12, 0xFFF59E0B),
  ProfileBannerPreset("rose_quartz", "Кварц", 0xFF831843, 0xFFEC4899),
  ProfileBannerPreset("cyber_grid", "Сетка", 0xFF082032, 0xFF38BDF8),
  ProfileBannerPreset("deep_crimson", "Рубин", 0xFF4C0519, 0xFFF43F5E),
  ProfileBannerPreset("aurora_borealis", "Сияние", 0xFF0F172A, 0xFF2DD4BF),
)

val PROFILE_STATUS_MOODS = listOf(
  "⚡ На связи",
  "💼 Работаю",
  "🎮 В мини-играх",
  "🎧 Слушаю музыку",
  "🚀 В пути",
  "🌙 Отдыхаю",
  "🔥 В потоке",
  "🛡️ Приватный режим",
)

val PROFILE_ROLE_SUGGESTIONS = listOf(
  "Создатель",
  "Разработчик",
  "Дизайнер",
  "Геймер",
  "Тимлид",
  "Комьюнити",
)

@Keep
@IgnoreExtraProperties
data class PrivateUserDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  val docType: String = "CHAT_PREF",
  val email: String = "",
  val chatId: String = "",
  val targetUserId: String = "",
  val targetDisplayName: String = "",
  val muted: Boolean = false,
  val archived: Boolean = false,
  val soundEnabled: Boolean = true,
  val vibrateEnabled: Boolean = true,
  val wallpaperTheme: String = ChatWallpaperTheme.DEFAULT.name,
  val wallpaperPattern: String = ChatWallpaperPattern.NONE.name,
  val patternOpacity: Int = 55,
  val bubbleTransparency: Boolean = false,
  val bubbleAccent: String = ChatBubbleAccent.DEFAULT.name,
  val bubbleShape: String = ChatBubbleShapeStyle.ROUNDED.name,
  val fontScale: String = ChatFontScale.NORMAL.name,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedWallpaperTheme: ChatWallpaperTheme
    get() = ChatWallpaperTheme.fromRaw(wallpaperTheme)
  val parsedWallpaperPattern: ChatWallpaperPattern
    get() = ChatWallpaperPattern.fromRaw(wallpaperPattern)
  val parsedBubbleAccent: ChatBubbleAccent
    get() = ChatBubbleAccent.fromRaw(bubbleAccent)
  val parsedBubbleShape: ChatBubbleShapeStyle
    get() = ChatBubbleShapeStyle.fromRaw(bubbleShape)
  val parsedFontScale: ChatFontScale
    get() = ChatFontScale.fromRaw(fontScale)
}

enum class ReportDecision(val labelRu: String, val badgeRu: String) {
  NONE("На рассмотрении", "OPEN"),
  PARDONED("Помиловать", "Помилован"),
  WARNED("Выдать предупреждение", "Предупреждение"),
  ;

  companion object {
    fun fromRaw(raw: String?): ReportDecision =
      entries.firstOrNull { it.name == raw } ?: NONE
  }
}

@Keep
@IgnoreExtraProperties
data class UserReport(
  @DocumentId val id: String = "",
  val reporterUid: String = "",
  val reporterName: String = "",
  val targetUid: String = "",
  val targetName: String = "",
  val targetNovaId: String = "",
  val reason: String = "",
  val details: String = "",
  val status: String = "OPEN",
  val resolutionDecision: String = "",
  val resolutionNote: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedDecision: ReportDecision
    get() = ReportDecision.fromRaw(resolutionDecision)
}

@Immutable
@Keep
@IgnoreExtraProperties
data class ChatRoom(
  @DocumentId val id: String = "",
  val chatType: String = ChatType.DIRECT.name,
  val title: String = "",
  val description: String = "",
  val ownerId: String = "",
  val memberUids: List<String> = emptyList(),
  val publicRoom: Boolean = false,
  val username: String = "",
  val inviteCode: String = "",
  val avatarPreset: String = "nova_indigo",
  val lastMessagePreview: String = "",
  val lastMessageSenderName: String = "",
  val pinnedMessageId: String = "",
  val pinnedMessagePreview: String = "",
  val pinnedSenderName: String = "",
  val encryptionAlgorithm: String = "AES-256-GCM",
  val keyFingerprint: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedType: ChatType
    get() = ChatType.fromRaw(chatType)

  val displayUsername: String
    get() = NovaChatLinks.normalizeUsername(username).let { if (it.isNotBlank()) "@$it" else "" }

  val primaryShareLink: String
    get() = NovaChatLinks.bestShareLink(this)
}

@Keep
@IgnoreExtraProperties
data class ChatInviteLookup(
  @DocumentId val id: String = "",
  val chatId: String = "",
  val chatType: String = ChatType.GROUP.name,
  val title: String = "",
  val description: String = "",
  val publicRoom: Boolean = false,
  val username: String = "",
  val inviteCode: String = "",
  val ownerId: String = "",
  val avatarPreset: String = "nova_indigo",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedType: ChatType
    get() = ChatType.fromRaw(chatType)
}

sealed interface ParsedJoinTarget {
  data class Username(val username: String) : ParsedJoinTarget
  data class InviteCode(val code: String) : ParsedJoinTarget
}

object NovaChatLinks {
  private val USERNAME_REGEX = Regex("^[a-z0-9_]{3,32}$")
  private val INVITE_CODE_REGEX = Regex("^[a-zA-Z0-9_-]{6,48}$")
  private const val INVITE_ALPHABET = "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789"
  private val random = java.security.SecureRandom()

  fun normalizeUsername(raw: String): String =
    raw.trim()
      .removePrefix("https://notechat.me/")
      .removePrefix("http://notechat.me/")
      .removePrefix("notechat.me/")
      .removePrefix("https://nova.me/")
      .removePrefix("http://nova.me/")
      .removePrefix("nova.me/")
      .removePrefix("@")
      .trim()
      .lowercase()
      .take(32)

  fun sanitizeUsernameInput(raw: String): String =
    normalizeUsername(raw)
      .replace(Regex("[^a-z0-9_]"), "")
      .take(32)

  fun isValidUsername(raw: String, allowEmpty: Boolean = true): Boolean {
    val clean = normalizeUsername(raw)
    if (clean.isEmpty()) return allowEmpty
    return USERNAME_REGEX.matches(clean)
  }

  fun isValidInviteCode(raw: String): Boolean {
    val clean = raw.trim().removePrefix("+")
    return INVITE_CODE_REGEX.matches(clean)
  }

  fun generateInviteCode(length: Int = 14): String {
    val sb = StringBuilder(length)
    repeat(length) {
      sb.append(INVITE_ALPHABET[random.nextInt(INVITE_ALPHABET.length)])
    }
    return sb.toString()
  }

  fun inviteDocIdForCode(code: String): String = "inv_${code.trim().removePrefix("+")}"

  fun inviteDocIdForUsername(username: String): String = "usr_${normalizeUsername(username)}"

  fun buildUsernameLink(username: String): String {
    val clean = normalizeUsername(username)
    return if (clean.isNotBlank()) "https://notechat.me/$clean" else ""
  }

  fun buildInviteLink(inviteCode: String): String {
    val clean = inviteCode.trim().removePrefix("+")
    return if (clean.isNotBlank()) "https://notechat.me/+$clean" else ""
  }

  fun bestShareLink(room: ChatRoom): String {
    val userLink = buildUsernameLink(room.username)
    val invLink = buildInviteLink(room.inviteCode)
    return when {
      room.publicRoom && userLink.isNotBlank() -> userLink
      invLink.isNotBlank() -> invLink
      userLink.isNotBlank() -> userLink
      else -> ""
    }
  }

  fun parseJoinTarget(rawInput: String): ParsedJoinTarget? {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return null
    val noScheme = when {
      trimmed.startsWith("notechat://join/", ignoreCase = true) ->
        trimmed.substring("notechat://join/".length)
      trimmed.startsWith("https://notechat.me/", ignoreCase = true) ->
        trimmed.substring("https://notechat.me/".length)
      trimmed.startsWith("http://notechat.me/", ignoreCase = true) ->
        trimmed.substring("http://notechat.me/".length)
      trimmed.startsWith("notechat.me/", ignoreCase = true) ->
        trimmed.substring("notechat.me/".length)
      trimmed.startsWith("novachat://join/", ignoreCase = true) ->
        trimmed.substring("novachat://join/".length)
      trimmed.startsWith("https://nova.me/", ignoreCase = true) ->
        trimmed.substring("https://nova.me/".length)
      trimmed.startsWith("http://nova.me/", ignoreCase = true) ->
        trimmed.substring("http://nova.me/".length)
      trimmed.startsWith("nova.me/", ignoreCase = true) ->
        trimmed.substring("nova.me/".length)
      else -> trimmed
    }.trim().trimStart('/').substringBefore('?').substringBefore('#')

    if (noScheme.startsWith("+")) {
      val code = noScheme.removePrefix("+").trim()
      return if (isValidInviteCode(code)) ParsedJoinTarget.InviteCode(code) else null
    }
    if (noScheme.startsWith("join/", ignoreCase = true)) {
      val code = noScheme.substring(5).removePrefix("+").trim()
      return if (isValidInviteCode(code)) ParsedJoinTarget.InviteCode(code) else null
    }
    if (noScheme.startsWith("code/", ignoreCase = true)) {
      val code = noScheme.substring(5).removePrefix("+").trim()
      return if (isValidInviteCode(code)) ParsedJoinTarget.InviteCode(code) else null
    }
    if (noScheme.startsWith("inv_", ignoreCase = true)) {
      val code = noScheme.removePrefix("inv_").trim()
      return if (isValidInviteCode(code)) ParsedJoinTarget.InviteCode(code) else null
    }
    if (noScheme.startsWith("@") ||
      trimmed.contains("notechat.me/", ignoreCase = true) ||
      trimmed.startsWith("notechat://", ignoreCase = true) ||
      trimmed.contains("nova.me/", ignoreCase = true) ||
      trimmed.startsWith("novachat://", ignoreCase = true)
    ) {
      val cleanUser = normalizeUsername(noScheme)
      return if (USERNAME_REGEX.matches(cleanUser)) ParsedJoinTarget.Username(cleanUser) else null
    }
    return null
  }
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
  @DocumentId val id: String = "",
  val chatId: String = "",
  val authorUid: String = "",
  val senderId: String = "",
  val senderName: String = "",
  val senderNovaId: String = "",
  val senderAvatarUrl: String = "",
  val senderAvatarPreset: String = "nova_cyan",
  val senderType: String = SenderType.USER.name,
  val messageType: String = MessageType.TEXT.name,
  val ciphertext: String = "",
  val iv: String = "",
  val stickerId: String = "",
  val gameId: String = "",
  val mediaUrl: String = "",
  val mediaIv: String = "",
  val mediaFileName: String = "",
  val mediaMimeType: String = "",
  val mediaDurationMs: Long = 0L,
  val mediaSizeBytes: Long = 0L,
  val mediaWaveform: List<Int> = emptyList(),
  val mediaInlineBase64: String = "",
  val pollQuestion: String = "",
  val pollOptions: List<String> = emptyList(),
  val pollVotes: Map<String, List<String>> = emptyMap(),
  val pollMultipleChoice: Boolean = false,
  val encrypted: Boolean = true,
  val memberUids: List<String> = emptyList(),
  val publicRoom: Boolean = false,
  val reactions: Map<String, List<String>> = emptyMap(),
  val reactionEmojis: List<String> = emptyList(),
  val commentCount: Long = 0L,
  val replyToMessageId: String = "",
  val replyToSenderName: String = "",
  val replyToPreview: String = "",
  val forwardedFromName: String = "",
  val edited: Boolean = false,
  val selfDestructSec: Int = 0,
  val destructAtMillis: Long = 0L,
  val deliveryStatus: String = MessageDeliveryStatus.SENT.name,
  val readBy: List<String> = emptyList(),
  @ServerTimestamp val deliveredAt: Timestamp? = null,
  @ServerTimestamp val readAt: Timestamp? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val hasSelfDestruct: Boolean
    get() = selfDestructSec > 0

  fun remainingDestructMillis(nowMs: Long = System.currentTimeMillis()): Long {
    if (selfDestructSec <= 0) return Long.MAX_VALUE
    if (destructAtMillis <= 0L) return selfDestructSec * 1000L
    return (destructAtMillis - nowMs).coerceAtLeast(0L)
  }

  fun isExpiredAt(nowMs: Long = System.currentTimeMillis()): Boolean =
    selfDestructSec > 0 && destructAtMillis > 0L && nowMs >= destructAtMillis

  val parsedDeliveryStatus: MessageDeliveryStatus
    get() = MessageDeliveryStatus.fromRaw(deliveryStatus)

  fun resolveDeliveryStatus(
    currentUserId: String,
    isPendingWrite: Boolean = false,
  ): MessageDeliveryStatus {
    if (isPendingWrite) return MessageDeliveryStatus.SENT
    val readByPeer = readBy.any { it.isNotBlank() && it != currentUserId }
    return when {
      readAt != null || deliveryStatus == MessageDeliveryStatus.READ.name || readByPeer ->
        MessageDeliveryStatus.READ
      deliveredAt != null || deliveryStatus == MessageDeliveryStatus.DELIVERED.name ->
        MessageDeliveryStatus.DELIVERED
      else -> MessageDeliveryStatus.SENT
    }
  }

  val isGifMessage: Boolean
    get() = messageType == MessageType.IMAGE.name &&
      (mediaMimeType.equals("image/gif", ignoreCase = true) ||
        mediaFileName.endsWith(".gif", ignoreCase = true))

  fun totalPollVotes(): Int = pollVotes.values.sumOf { it.size }

  fun optionVoteCount(index: Int): Int = pollVotes[index.toString()]?.size ?: 0

  fun hasUserVotedOption(uid: String, index: Int): Boolean =
    uid.isNotBlank() && uid in pollVotes[index.toString()].orEmpty()
}

@Immutable
data class PollMeta(
  val isAnonymous: Boolean = false,
  val quizCorrectIndex: Int = -1,
  val quizExplanation: String = "",
  val isClosed: Boolean = false,
) {
  val isQuiz: Boolean get() = quizCorrectIndex >= 0
}

object NovaPollMetadataCodec {
  private const val MARKER_KEY = "__nova_poll__"

  fun encode(
    question: String,
    meta: PollMeta,
  ): String = org.json.JSONObject().apply {
    put(MARKER_KEY, 1)
    put("q", question.trim().take(240))
    put("anon", meta.isAnonymous)
    put("quiz", meta.quizCorrectIndex)
    if (meta.quizExplanation.isNotBlank()) {
      put("exp", meta.quizExplanation.trim().take(160))
    }
    put("closed", meta.isClosed)
  }.toString()

  fun decode(rawText: String?): PollMeta {
    val trimmed = rawText?.trim().orEmpty()
    if (!trimmed.startsWith("{")) return PollMeta()
    val obj = runCatching { org.json.JSONObject(trimmed) }.getOrNull() ?: return PollMeta()
    if (!obj.has(MARKER_KEY) && !obj.has("anon") && !obj.has("quiz") && !obj.has("closed")) {
      return PollMeta()
    }
    return PollMeta(
      isAnonymous = obj.optBoolean("anon", false),
      quizCorrectIndex = obj.optInt("quiz", -1),
      quizExplanation = obj.optString("exp", ""),
      isClosed = obj.optBoolean("closed", false),
    )
  }

  fun displayQuestion(rawText: String?, fallbackQuestion: String): String {
    if (fallbackQuestion.isNotBlank()) return fallbackQuestion
    val trimmed = rawText?.trim().orEmpty()
    if (trimmed.startsWith("{")) {
      val obj = runCatching { org.json.JSONObject(trimmed) }.getOrNull()
      val q = obj?.optString("q").orEmpty()
      if (q.isNotBlank()) return q
    }
    return trimmed.removePrefix("Опрос:").trim().ifBlank { "Опрос" }
  }

  fun withClosed(
    rawText: String?,
    fallbackQuestion: String,
    closed: Boolean,
  ): String {
    val current = decode(rawText)
    val q = displayQuestion(rawText, fallbackQuestion)
    return encode(q, current.copy(isClosed = closed))
  }
}

object NovaPollLogic {
  fun computeUpdatedPollVotes(
    currentVotes: Map<String, List<String>>,
    optionIndex: Int,
    uid: String,
    allowMultiple: Boolean,
    optionCount: Int = 10,
  ): Map<String, List<String>> {
    if (uid.isBlank() || optionIndex < 0 || (optionCount > 0 && optionIndex >= optionCount)) {
      return currentVotes
    }
    val updated = LinkedHashMap<String, MutableList<String>>()
    currentVotes.forEach { (k, v) ->
      val clean = v.filter { it.isNotBlank() }.distinct().toMutableList()
      if (clean.isNotEmpty()) updated[k] = clean
    }
    val targetKey = optionIndex.toString()
    val alreadyVotedTarget = uid in updated[targetKey].orEmpty()
    if (!allowMultiple) {
      val iter = updated.entries.iterator()
      while (iter.hasNext()) {
        val entry = iter.next()
        entry.value.remove(uid)
        if (entry.value.isEmpty()) iter.remove()
      }
      if (!alreadyVotedTarget) {
        updated.getOrPut(targetKey) { mutableListOf() }.add(uid)
      }
    } else {
      val list = updated.getOrPut(targetKey) { mutableListOf() }
      if (alreadyVotedTarget) {
        list.remove(uid)
        if (list.isEmpty()) updated.remove(targetKey)
      } else {
        list.add(uid)
      }
    }
    return updated.entries
      .take(10)
      .associate { it.key to it.value.distinct().take(50) }
  }

  fun retractAllVotes(
    currentVotes: Map<String, List<String>>,
    uid: String,
  ): Map<String, List<String>> {
    if (uid.isBlank()) return currentVotes
    val updated = LinkedHashMap<String, List<String>>()
    currentVotes.forEach { (k, v) ->
      val remaining = v.filter { it.isNotBlank() && it != uid }.distinct()
      if (remaining.isNotEmpty()) updated[k] = remaining
    }
    return updated
  }

  fun hasUserVoted(
    currentVotes: Map<String, List<String>>,
    uid: String,
  ): Boolean = uid.isNotBlank() && currentVotes.values.any { uid in it }

  fun winningOptionIndices(
    currentVotes: Map<String, List<String>>,
    optionCount: Int,
  ): Set<Int> {
    if (optionCount <= 0) return emptySet()
    var maxVotes = 0
    val counts = IntArray(optionCount)
    for (i in 0 until optionCount) {
      val c = currentVotes[i.toString()]?.size ?: 0
      counts[i] = c
      if (c > maxVotes) maxVotes = c
    }
    if (maxVotes <= 0) return emptySet()
    val winners = LinkedHashSet<Int>()
    for (i in 0 until optionCount) {
      if (counts[i] == maxVotes) winners.add(i)
    }
    return winners
  }
}

@Immutable
data class DecryptedMessage(
  val raw: ChatMessage,
  val text: String,
  val isPendingWrite: Boolean = false,
)

@Immutable
data class MessageSearchHit(
  val chatRoom: ChatRoom,
  val message: DecryptedMessage,
  val peer: DirectoryProfile? = null,
)

enum class SearchFilterCategory(val labelRu: String) {
  ALL("Всё"),
  MESSAGES("Сообщения"),
  MEDIA("Фото и видео"),
  VOICE("Голосовые"),
  FILES("Файлы"),
  POLLS("Опросы"),
  LINKS("Ссылки"),
}

@Immutable
data class GlobalSearchResults(
  val query: String = "",
  val filterCategory: SearchFilterCategory = SearchFilterCategory.ALL,
  val isSearchingMessages: Boolean = false,
  val matchingChats: List<ChatRoom> = emptyList(),
  val matchingContacts: List<DirectoryProfile> = emptyList(),
  val matchingMessages: List<MessageSearchHit> = emptyList(),
)

@Keep
@IgnoreExtraProperties
data class ChannelComment(
  @DocumentId val id: String = "",
  val chatId: String = "",
  val messageId: String = "",
  val authorUid: String = "",
  val authorName: String = "",
  val authorAvatarUrl: String = "",
  val authorAvatarPreset: String = "nova_cyan",
  val ciphertext: String = "",
  val iv: String = "",
  val encrypted: Boolean = true,
  val memberUids: List<String> = emptyList(),
  val publicRoom: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class DecryptedComment(
  val raw: ChannelComment,
  val text: String,
)

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

val QUICK_REACTIONS = listOf("❤️", "👍", "👎", "🔥", "😂", "🤡", "😮", "👏")

data class EmojiCategory(
  val id: String,
  val titleRu: String,
  val emojis: List<String>,
)

val EMOJI_PICKER_CATEGORIES = listOf(
  EmojiCategory(
    id = "emotions",
    titleRu = "Эмоции",
    emojis = listOf(
      "❤️", "😂", "🤣", "😍", "🥰", "🤩", "😎", "🥳",
      "🤯", "😮", "😢", "😭", "😡", "🤡", "🤔", "👀",
      "😴", "🫡", "😇", "🥹", "😏", "🥶", "🫠", "🤝",
      "😜", "🤪", "😘", "🤗", "😬", "🤫", "😈", "👻",
      "😊", "😁", "😅", "😉", "😌", "😋", "🤓", "🥸",
      "🤠", "🥱", "😵", "🥴", "🤮", "🤧", "😷", "🤒",
      "🤕", "🤑", "🤭", "🫢", "🫣", "🤨", "🧐", "😤",
      "🤬", "😠", "😞", "😔", "😟", "😕", "🙁", "☹️",
      "😣", "😖", "😫", "😩", "🥺", "😨", "😰", "😥",
      "😓", "😱", "😳", "🫨", "🫣", "😶‍🌫️", "😐", "😑",
      "😶", "🫥", "🙄", "😒", "🤐", "😪", "🤤", "🤠",
      "😈", "👿", "💀", "☠️", "👽", "👾", "🤖", "💩",
    ),
  ),
  EmojiCategory(
    id = "gestures",
    titleRu = "Жесты и Сердца",
    emojis = listOf(
      "👍", "👎", "👏", "🙏", "💪", "🫶", "👋", "👌",
      "✌️", "🤞", "🔥", "💯", "🤍", "💖", "💜", "💙",
      "💚", "🖤", "💥", "⚡", "✨", "🌟", "👑", "🏆",
      "🫂", "💗", "💞", "🧡", "💛", "🤙", "🙌", "💫",
      "💘", "💝", "💕", "💓", "💔", "❤️‍🔥", "❤️‍🩹", "🩵",
      "🩷", "🩶", "🤎", "🫰", "🫵", "✊", "👊", "🤛",
      "🤜", "✋", "🖐️", "🖖", "💅", "🫱", "🫲", "🫳",
      "🫴", "🤌", "🤏", "👈", "👉", "👆", "👇", "☝️",
      "✍️", "🤳", "🦾", "🦿", "🧠", "🫀", "👁️", "👅",
    ),
  ),
  EmojiCategory(
    id = "animals",
    titleRu = "Звери и Природа",
    emojis = listOf(
      "🐱", "🐶", "🦊", "🐻", "🐼", "🐨", "🦁", "🐯",
      "🐸", "🐵", "🦄", "🐉", "🦉", "🦋", "🐝", "🐙",
      "🐬", "🦈", "🐢", "🐧", "🦩", "🦚", "🐾", "🌸",
      "🌺", "🌻", "🌹", "🌷", "🍀", "🌿", "🌵", "🌊",
      "🌈", "❄️", "🌪️", "🌋", "☄️", "🌙", "☀️", "⭐",
      "🐺", "🦝", "🐰", "🐹", "🐭", "🐷", "🐮", "🐴",
      "🦌", "🦒", "🐘", "🦏", "🦛", "🐪", "🦘", "🦥",
      "🦦", "🦨", "🦡", "🦔", "🐿️", "🦅", "🦆", "🦢",
      "🦜", "🐊", "🐍", "🦖", "🦕", "🐳", "🐋", "🦀",
      "🦞", "🦐", "🦑", "🐚", "🍄", "🌾", "🌴", "🌲",
    ),
  ),
  EmojiCategory(
    id = "food",
    titleRu = "Еда и Напитки",
    emojis = listOf(
      "🍕", "🍔", "🍟", "🌮", "🍣", "🍜", "🍙", "🍡",
      "🍩", "🍪", "🍰", "🎂", "🧁", "🍫", "🍿", "☕",
      "🧋", "🧃", "🍹", "🥂", "🎉", "🎊", "🎁", "🎈",
      "🪩", "🕯️", "🎀", "💐", "🍓", "🍒", "🍉", "🥑",
      "🥐", "🥖", "🥨", "🥯", "🥞", "🧇", "🧀", "🥓",
      "🥩", "🍗", "🌭", "🥪", "🌯", "🥙", "🧆", "🍝",
      "🍛", "🍲", "🥟", "🍤", "🍥", "🍦", "🍧", "🍨",
      "🥧", "🍬", "🍭", "🍮", "🍯", "🍵", "🫖", "🥤",
      "🍺", "🍷", "🍸", "🍾", "🍎", "🍊", "🍋", "🍍",
      "🥭", "🍑", "🍇", "🫐", "🥝", "🥥", "🌶️", "🧄",
    ),
  ),
  EmojiCategory(
    id = "sport_games",
    titleRu = "Игры и Спорт",
    emojis = listOf(
      "🎮", "🕹️", "👾", "🎲", "♟️", "🧩", "🎯", "🎳",
      "⚽", "🏀", "🏈", "🎾", "🏐", "🥊", "🥇", "🥈",
      "🥉", "🏅", "🎿", "🏂", "🚴", "🏎️", "🚀", "🛸",
      "⚾", "🥎", "🏉", "🏓", "🏸", "🏒", "🏑", "🥍",
      "🏏", "⛳", "🏹", "🎣", "🤿", "🥋", "⛸️", "🛷",
      "🛹", "🛼", "🏋️", "🤸", "🏄", "🏊", "🧗", "🏆",
      "🎰", "🃏", "🀄", "🎴", "🎭", "🎨", "🖌️", "🖍️",
    ),
  ),
  EmojiCategory(
    id = "music_party",
    titleRu = "Музыка и Вайб",
    emojis = listOf(
      "🎧", "🎵", "🎶", "🎼", "🎤", "🎙️", "🎸", "🎹",
      "🥁", "🎷", "🎺", "🎻", "🪕", "🪗", "📻", "🪩",
      "🎬", "🎥", "📸", "📷", "📹", "🎞️", "🎟️", "🎫",
      "🎇", "🎆", "🧨", "🪅", "🪄", "🔮", "💎", "👑",
      "🕯️", "🏮", "🎐", "🎏", "🎎", "🎍", "🎄", "🎃",
    ),
  ),
  EmojiCategory(
    id = "travel",
    titleRu = "Путешествия",
    emojis = listOf(
      "✈️", "🛫", "🛬", "🚀", "🛸", "🚁", "🛶", "⛵",
      "🚤", "🚢", "🚗", "🚕", "🚙", "🚌", "🏎️", "🚓",
      "🚑", "🚒", "🚜", "🏍️", "🛵", "🚲", "🛴", "🚂",
      "🚆", "🚇", "🚊", "🏖️", "🏝️", "🏔️", "⛰️", "🌋",
      "🏕️", "🏙️", "🌃", "🌆", "🌉", "🗽", "🗼", "🏰",
      "🗺️", "🧭", "🧳", "⛱️", "🌅", "🌄", "🌌", "🪐",
    ),
  ),
  EmojiCategory(
    id = "objects",
    titleRu = "Символы и Техника",
    emojis = listOf(
      "💎", "🛡️", "💡", "🔒", "🔓", "🔑", "🗝️", "💸",
      "💰", "💳", "🪙", "📡", "🔋", "🪫", "💻", "🖥️",
      "⌨️", "🖱️", "📱", "📲", "⌚", "⏰", "⏳", "⏱️",
      "🔔", "🔕", "📢", "📣", "⚙️", "🔧", "🔨", "🛠️",
      "⚔️", "💣", "🧲", "🧪", "🧬", "🔬", "🔭", "💊",
      "📌", "📍", "📎", "📝", "📚", "📖", "📁", "🗂️",
      "✅", "❌", "⚠️", "❗", "❓", "💢", "💤", "💬",
      "💭", "🗯️", "🏳️‍🌈", "🏴‍☠️", "⚡", "🔥", "❄️", "🌀",
    ),
  ),
)

val ALL_REACTIONS = EMOJI_PICKER_CATEGORIES.flatMap { it.emojis }.distinct()

data class AvatarPreset(
  val id: String,
  val label: String,
  val startHex: Long,
  val endHex: Long,
  val glyph: String,
  val defaultAnimation: AvatarAnimationStyle = AvatarAnimationStyle.NONE,
)

val AVATAR_PRESETS = listOf(
  AvatarPreset("nova_cyan", "Notechat Циан", 0xFF06B6D4, 0xFF2563EB, "✦"),
  AvatarPreset("nova_indigo", "Космос", 0xFF4F46E5, 0xFF9333EA, "◈"),
  AvatarPreset("nova_emerald", "Изумруд", 0xFF059669, 0xFF14B8A6, "◆"),
  AvatarPreset("nova_sunset", "Закат", 0xFFF97316, 0xFFE11D48, "☀"),
  AvatarPreset("nova_gold", "Янтарь", 0xFFF59E0B, 0xFFD97706, "★"),
  AvatarPreset("nova_violet", "Неон", 0xFF8B5CF6, 0xFFEC4899, "⚡"),
  AvatarPreset("zavqon_ai", "SpeakAI", 0xFF0EA5E9, 0xFF6366F1, "✧", AvatarAnimationStyle.PULSE_GLOW),
  AvatarPreset("nova_ocean", "Океан", 0xFF0284C7, 0xFF0F766E, "◎"),
  AvatarPreset("nova_aurora", "Аврора ✨", 0xFF06B6D4, 0xFF8B5CF6, "✺", AvatarAnimationStyle.AURORA_WAVE),
  AvatarPreset("nova_orbit", "Орбита ✨", 0xFF3B82F6, 0xFFEC4899, "❂", AvatarAnimationStyle.ORBIT_SPARK),
  AvatarPreset("nova_matrix", "Сетка ✨", 0xFF10B981, 0xFF0284C7, "❖", AvatarAnimationStyle.NEON_RING),
  AvatarPreset("nova_ruby", "Импульс ✨", 0xFFE11D48, 0xFFF59E0B, "❋", AvatarAnimationStyle.PULSE_GLOW),
)

val PROFILE_INTEREST_TAGS = listOf(
  "Разработка",
  "Музыка",
  "Игры",
  "Дизайн",
  "Путешествия",
  "Кино",
  "Спорт",
  "Книги",
  "Технологии",
  "Криптография",
  "Фотография",
  "Кофе",
)

enum class CallType(val labelRu: String) {
  VOICE("Аудиозвонок"),
  VIDEO("Видеозвонок"),
  ;

  companion object {
    fun fromRaw(raw: String?): CallType =
      entries.firstOrNull { it.name == raw } ?: VOICE
  }
}

enum class CallStatus(val labelRu: String) {
  RINGING("Вызов..."),
  ACTIVE("Разговор"),
  ENDED("Завершён"),
  DECLINED("Отклонён"),
  ;

  companion object {
    fun fromRaw(raw: String?): CallStatus =
      entries.firstOrNull { it.name == raw } ?: ENDED
  }
}

@Keep
@IgnoreExtraProperties
data class NovaCallSession(
  @DocumentId val id: String = "",
  val callerUid: String = "",
  val callerName: String = "",
  val callerNovaId: String = "",
  val callerAvatarUrl: String = "",
  val callerAvatarPreset: String = "nova_cyan",
  val calleeUid: String = "",
  val calleeName: String = "",
  val calleeNovaId: String = "",
  val calleeAvatarUrl: String = "",
  val calleeAvatarPreset: String = "nova_indigo",
  val memberUids: List<String> = emptyList(),
  val callType: String = CallType.VOICE.name,
  val status: String = CallStatus.RINGING.name,
  val groupCall: Boolean = false,
  val chatId: String = "",
  val chatTitle: String = "",
  val activeParticipantUids: List<String> = emptyList(),
  val activeParticipantNames: Map<String, String> = emptyMap(),
  val mutedByUids: List<String> = emptyList(),
  val videoEnabledByUids: List<String> = emptyList(),
  val endedByUid: String = "",
  val durationSec: Long = 0L,
  val sdpOffer: String = "",
  val sdpAnswer: String = "",
  val offerByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedType: CallType
    get() = CallType.fromRaw(callType)

  val parsedStatus: CallStatus
    get() = CallStatus.fromRaw(status)

  val resolvedActiveParticipantUids: List<String>
    get() = if (activeParticipantUids.isNotEmpty()) {
      activeParticipantUids
    } else if (groupCall) {
      listOfNotNull(callerUid.takeIf { it.isNotBlank() })
    } else {
      memberUids
    }
}

@Keep
@IgnoreExtraProperties
data class NovaCallIceCandidate(
  @DocumentId val id: String = "",
  val senderUid: String = "",
  val sdpMid: String = "",
  val sdpMLineIndex: Int = 0,
  val candidate: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NovaGroupCallSignal(
  @DocumentId val id: String = "",
  val senderUid: String = "",
  val targetUid: String = "",
  val signalType: String = "",
  val sdp: String = "",
  val sdpMid: String = "",
  val sdpMLineIndex: Int = 0,
  val candidate: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

object NovaGroupCallMeshCoordinator {
  const val TYPE_OFFER = "OFFER"
  const val TYPE_ANSWER = "ANSWER"
  const val TYPE_ICE = "ICE"

  fun shouldInitiateOffer(localUid: String, remoteUid: String): Boolean =
    localUid.isNotBlank() && remoteUid.isNotBlank() && localUid != remoteUid && localUid < remoteUid

  fun remoteParticipants(activeParticipantUids: List<String>, currentUid: String): List<String> =
    activeParticipantUids
      .asSequence()
      .map { it.trim() }
      .filter { it.isNotBlank() && it != currentUid }
      .distinct()
      .toList()
}

@Keep
@IgnoreExtraProperties
data class UserStatusStory(
  @DocumentId val id: String = "",
  val authorUid: String = "",
  val authorName: String = "",
  val authorNovaId: String = "",
  val authorAvatarUrl: String = "",
  val authorAvatarPreset: String = "nova_cyan",
  val text: String = "",
  val emoji: String = "✨",
  val backgroundId: String = "aurora",
  val imageInlineBase64: String = "",
  val imageUrl: String = "",
  val viewedBy: List<String> = emptyList(),
  val active: Boolean = true,
  val expiresAtMillis: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
    !active || (expiresAtMillis > 0L && nowMs > expiresAtMillis)

  val hasPhoto: Boolean
    get() = imageInlineBase64.isNotBlank() || imageUrl.isNotBlank()
}

@Immutable
data class StoryAuthorGroup(
  val authorUid: String,
  val authorName: String,
  val authorNovaId: String = "",
  val authorAvatarUrl: String = "",
  val authorAvatarPreset: String = "nova_cyan",
  val stories: List<UserStatusStory> = emptyList(),
  val hasUnviewed: Boolean = false,
  val isMine: Boolean = false,
) {
  val latestStory: UserStatusStory?
    get() = stories.firstOrNull()
}

object StoryStatusResolver {
  const val STORY_TTL_MILLIS = 24L * 60L * 60L * 1000L

  fun filterVisibleForContacts(
    stories: List<UserStatusStory>,
    currentUserId: String,
    contactUids: Set<String>,
    nowMs: Long = System.currentTimeMillis(),
  ): List<UserStatusStory> =
    stories.filter { story ->
      !story.isExpired(nowMs) &&
        (story.authorUid == currentUserId || story.authorUid in contactUids)
    }.sortedByDescending { it.createdAt?.toDate()?.time ?: (it.expiresAtMillis - STORY_TTL_MILLIS) }

  fun groupStoriesByAuthor(
    stories: List<UserStatusStory>,
    currentUserId: String,
    contactUids: Set<String>,
    peerMap: Map<String, DirectoryProfile> = emptyMap(),
    nowMs: Long = System.currentTimeMillis(),
  ): List<StoryAuthorGroup> {
    val visible = filterVisibleForContacts(stories, currentUserId, contactUids, nowMs)
    if (visible.isEmpty()) return emptyList()
    return visible
      .groupBy { it.authorUid }
      .entries
      .map { (uid, authorStories) ->
        val ordered = authorStories.sortedBy {
          it.createdAt?.toDate()?.time ?: (it.expiresAtMillis - STORY_TTL_MILLIS)
        }
        val peer = peerMap[uid]
        val latest = ordered.last()
        val hasUnviewed = uid != currentUserId && ordered.any { currentUserId !in it.viewedBy }
        StoryAuthorGroup(
          authorUid = uid,
          authorName = peer?.displayName?.ifBlank { latest.authorName } ?: latest.authorName.ifBlank { "Контакт" },
          authorNovaId = peer?.novaId?.ifBlank { latest.authorNovaId } ?: latest.authorNovaId,
          authorAvatarUrl = peer?.avatarUrl?.ifBlank { latest.authorAvatarUrl } ?: latest.authorAvatarUrl,
          authorAvatarPreset = peer?.avatarPreset?.ifBlank { latest.authorAvatarPreset } ?: latest.authorAvatarPreset,
          stories = ordered,
          hasUnviewed = hasUnviewed,
          isMine = uid == currentUserId,
        )
      }
      .sortedWith(
        compareByDescending<StoryAuthorGroup> { it.isMine }
          .thenByDescending { it.hasUnviewed }
          .thenByDescending { group ->
            group.stories.maxOfOrNull { it.createdAt?.toDate()?.time ?: (it.expiresAtMillis - STORY_TTL_MILLIS) } ?: 0L
          },
      )
  }

  fun formatRemainingLabel(expiresAtMillis: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (expiresAtMillis <= 0L) return "24 ч"
    val remMs = (expiresAtMillis - nowMs).coerceAtLeast(0L)
    if (remMs <= 0L) return "Истекла"
    val totalMin = remMs / 60_000L
    val hours = totalMin / 60L
    val mins = totalMin % 60L
    return when {
      hours >= 1L -> "Осталось $hours ч"
      mins >= 1L -> "Осталось $mins мин"
      else -> "Менее 1 мин"
    }
  }
}

enum class MusicTrackSource {
  LOCAL_FILE,
  CHAT_AUDIO,
}

enum class MusicRepeatMode(val labelRu: String) {
  OFF("Без повтора"),
  ALL("Повтор всех"),
  ONE("Повтор трека"),
}

@Immutable
data class NovaMusicTrack(
  val id: String,
  val title: String,
  val artist: String = "Неизвестный исполнитель",
  val durationMs: Long = 0L,
  val localFilePath: String = "",
  val messageId: String = "",
  val chatId: String = "",
  val mimeType: String = "audio/mpeg",
  val source: MusicTrackSource = MusicTrackSource.LOCAL_FILE,
  val coverColorSeed: Long = 0xFF0EA5E9L,
  val addedAtMillis: Long = 0L,
)

@Immutable
data class MusicPlaylist(
  val id: String,
  val name: String,
  val trackIds: List<String> = emptyList(),
)

enum class MusicEqPreset(val labelRu: String) {
  BALANCED("Баланс"),
  BASS_BOOST("Бас-буст"),
  VOCAL_CLEAR("Вокал"),
  NIGHT_CLUB("Клуб"),
  ACOUSTIC("Акустика"),
  CUSTOM("Свой"),
  ;

  companion object {
    fun fromRaw(raw: String?): MusicEqPreset =
      entries.firstOrNull { it.name == raw } ?: BALANCED
  }
}

@Immutable
data class NovaMusicPlayerState(
  val activeTrack: NovaMusicTrack? = null,
  val queue: List<NovaMusicTrack> = emptyList(),
  val currentIndex: Int = -1,
  val isPlaying: Boolean = false,
  val isLoading: Boolean = false,
  val currentPositionMs: Long = 0L,
  val durationMs: Long = 0L,
  val playbackSpeed: Float = 1.0f,
  val shuffleEnabled: Boolean = false,
  val repeatMode: MusicRepeatMode = MusicRepeatMode.OFF,
  val eqPreset: MusicEqPreset = MusicEqPreset.BALANCED,
  val customEqBands: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
  val crossfadeSeconds: Int = 0,
  val sleepTimerRemainingSec: Int? = null,
  val sleepTimerStopAfterTrack: Boolean = false,
  val errorMessage: String? = null,
) {
  val progressFraction: Float
    get() = if (durationMs > 0L) (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

object AudioAttachmentHelper {
  private val audioExtensions = listOf(".mp3", ".m4a", ".aac", ".wav", ".ogg", ".opus", ".flac")

  fun isAudioAttachment(mimeType: String?, fileName: String?): Boolean {
    val mime = mimeType.orEmpty().trim().lowercase()
    if (mime.startsWith("audio/")) return true
    val name = fileName.orEmpty().trim().lowercase()
    return audioExtensions.any { name.endsWith(it) }
  }

  fun parseTitleAndArtist(fileName: String?): Pair<String, String> {
    val clean = fileName.orEmpty()
      .substringBeforeLast('.')
      .replace('_', ' ')
      .trim()
      .ifBlank { "Аудиотрек" }
    val parts = clean.split(" - ", limit = 2)
    return if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
      parts[1].trim() to parts[0].trim()
    } else {
      clean to "Аудио из чата"
    }
  }
}

data class StatusBackgroundPreset(
  val id: String,
  val label: String,
  val startHex: Long,
  val endHex: Long,
)

val STATUS_BACKGROUNDS = listOf(
  StatusBackgroundPreset("aurora", "Сияние", 0xFF0EA5E9, 0xFF4F46E5),
  StatusBackgroundPreset("sunset", "Закат", 0xFFF97316, 0xFFDB2777),
  StatusBackgroundPreset("emerald", "Изумруд", 0xFF059669, 0xFF0D9488),
  StatusBackgroundPreset("midnight", "Ночь", 0xFF1E1B4B, 0xFF312E81),
  StatusBackgroundPreset("gold", "Золото", 0xFFD97706, 0xFF9F1239),
)

@Keep
@IgnoreExtraProperties
data class TypingStatusEntry(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val typing: Boolean = false,
  val expiresAtMillis: Long = 0L,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun isActive(nowMs: Long = System.currentTimeMillis()): Boolean =
    typing && expiresAtMillis > nowMs
}

object TypingStatusFormatter {
  fun formatTypingLabel(
    entries: List<TypingStatusEntry>,
    currentUserId: String,
    isDirect: Boolean,
    nowMs: Long = System.currentTimeMillis(),
  ): String? {
    val active = entries.filter { it.userId.isNotBlank() && it.userId != currentUserId && it.isActive(nowMs) }
    if (active.isEmpty()) return null
    return when {
      isDirect || active.size == 1 && active.first().displayName.isBlank() -> "Пользователь печатает..."
      active.size == 1 -> "${active.first().displayName.trim()} печатает..."
      active.size == 2 -> {
        val n1 = active[0].displayName.ifBlank { "Участник" }
        val n2 = active[1].displayName.ifBlank { "участник" }
        "$n1 и $n2 печатают..."
      }
      else -> "${active.size} участника печатают..."
    }
  }
}

@Immutable
data class ChatFolder(
  val id: String,
  val name: String,
  val emoji: String = "📁",
  val chatIds: Set<String> = emptySet(),
  val includedTypes: Set<ChatType> = emptySet(),
) {
  fun matches(room: ChatRoom): Boolean =
    room.id in chatIds || room.parsedType in includedTypes
}

@Immutable
data class ScheduledMessageTask(
  val id: String,
  val uid: String,
  val chatId: String,
  val chatTitle: String,
  val publicRoom: Boolean,
  val text: String,
  val scheduledAtMillis: Long,
  val encrypt: Boolean = false,
)

enum class NotificationAlertTone(
  val labelRu: String,
  val descRu: String,
  val freq1Hz: Double,
  val freq2Hz: Double,
  val dur1Ms: Int,
  val dur2Ms: Int,
) {
  DEFAULT("Системный", "Стандартный звук Android", 783.99, 1174.66, 60, 110),
  NOVA_CHIME("Кристалл", "Чистый стеклянный перезвон", 880.0, 1318.51, 55, 115),
  CYBER_PULSE("Кибер-импульс", "Чёткий цифровой сигнал", 1046.50, 1567.98, 42, 84),
  SOFT_MARIMBA("Маримба", "Тёплый мягкий аккорд", 523.25, 783.99, 70, 130),
  SOLAR_BELL("Звонок группы", "Яркий колокольчик для групп", 987.77, 1479.98, 52, 125),
  SILENT("Без звука", "Тихий режим для этого чата", 0.0, 0.0, 0, 0),
  CUSTOM_URI("Свой рингтон", "Системная мелодия Android", 783.99, 1174.66, 60, 110);

  companion object {
    fun fromRaw(raw: String?): NotificationAlertTone =
      entries.firstOrNull { it.name == raw } ?: DEFAULT
  }
}

enum class VibrationPatternPreset(
  val labelRu: String,
  val descRu: String,
  val timingsMs: LongArray,
) {
  DEFAULT("Стандартная", "Одиночный отклик", longArrayOf(0L, 180L)),
  SHORT("Короткая", "Быстрый лёгкий щелчок", longArrayOf(0L, 70L)),
  DOUBLE("Двойная", "Два чётких импульса", longArrayOf(0L, 110L, 85L, 110L)),
  HEARTBEAT("Пульс", "Ритм двойного стука", longArrayOf(0L, 80L, 70L, 150L, 240L, 80L)),
  LONG_WAVE("Волна", "Длинный вибровызов для групп", longArrayOf(0L, 360L, 130L, 360L)),
  OFF("Отключена", "Без вибрации для чата", longArrayOf(0L));

  companion object {
    fun fromRaw(raw: String?): VibrationPatternPreset =
      entries.firstOrNull { it.name == raw } ?: DEFAULT
  }
}

@Immutable
data class ChatNotificationAlertProfile(
  val chatId: String = "",
  val tone: NotificationAlertTone = NotificationAlertTone.DEFAULT,
  val customToneUri: String = "",
  val customToneTitle: String = "",
  val vibration: VibrationPatternPreset = VibrationPatternPreset.DEFAULT,
) {
  val isCustomized: Boolean
    get() = tone != NotificationAlertTone.DEFAULT || vibration != VibrationPatternPreset.DEFAULT

  fun summaryLabelRu(): String {
    val toneTitle = if (tone == NotificationAlertTone.CUSTOM_URI && customToneTitle.isNotBlank()) {
      customToneTitle
    } else {
      tone.labelRu
    }
    return "$toneTitle • ${vibration.labelRu}"
  }
}

enum class ChatGameType(
  val labelRu: String,
  val emoji: String,
  val subtitleRu: String,
  val isMultiplayerTurnBased: Boolean = true,
) {
  TICTACTOE("Крестики-нолики", "❌⭕", "Классика 3×3 прямо в пузыре", true),
  CONNECT4("4 в ряд", "🔴🟡", "Соберите 4 фишки на поле 7×6", true),
  RPS("Камень-ножницы-бумага", "🪨✂️📄", "Тайный выбор и быстрая дуэль", true),
  DICE_DUEL("Битва кубиков 2d6", "🎲🎲", "У кого сумма двух кубиков выше", true),
  NIM("Ним: 3 ряда", "🪵", "Заберите последнюю палочку (3-5-7)", true),
  SCORE_CHALLENGE("Челлендж рекорда", "🏆", "Таблица результатов мини-игры в чате", false),
  ;

  companion object {
    fun fromRaw(raw: String?): ChatGameType =
      entries.firstOrNull { it.name == raw } ?: TICTACTOE
  }
}

enum class ChatGameStatus(val labelRu: String) {
  WAITING("Ожидание соперника"),
  ACTIVE("Игра идёт"),
  FINISHED("Завершена"),
  ;

  companion object {
    fun fromRaw(raw: String?): ChatGameStatus =
      entries.firstOrNull { it.name == raw } ?: WAITING
  }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class ChatGameSession(
  @DocumentId val id: String = "",
  val chatId: String = "",
  val gameType: String = ChatGameType.TICTACTOE.name,
  val status: String = ChatGameStatus.WAITING.name,
  val creatorUid: String = "",
  val creatorName: String = "",
  val opponentUid: String = "",
  val opponentName: String = "",
  val memberUids: List<String> = emptyList(),
  val publicRoom: Boolean = false,
  val turnUid: String = "",
  val boardState: String = "",
  val playerMoves: Map<String, String> = emptyMap(),
  val playerScores: Map<String, Long> = emptyMap(),
  val targetScoreTitle: String = "",
  val roundNumber: Int = 1,
  val winnerUid: String = "",
  val resultNote: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedType: ChatGameType
    get() = ChatGameType.fromRaw(gameType)

  val parsedStatus: ChatGameStatus
    get() = ChatGameStatus.fromRaw(status)

  val isDraw: Boolean
    get() = parsedStatus == ChatGameStatus.FINISHED && winnerUid.isBlank()
}



