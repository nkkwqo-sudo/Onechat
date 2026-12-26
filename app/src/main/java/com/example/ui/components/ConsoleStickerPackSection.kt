package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.data.model.ChatRoom
import com.example.data.model.CustomStickerItem
import com.example.data.model.CustomStickerPack
import com.example.data.model.SharedStickerPackKind
import com.example.data.model.SharedStickerPackPayload
import com.example.data.model.StickerCloudSyncUiState
import com.example.data.model.encodePortableFavoriteStickersJson
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaMotion
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private val CONSOLE_STICKER_GRADIENTS = listOf(
  0xFF06B6D4L to 0xFF2563EBL,
  0xFFEC4899L to 0xFF9333EAL,
  0xFFF97316L to 0xFFFACC15L,
  0xFF059669L to 0xFF14B8A6L,
  0xFF4F46E5L to 0xFF0EA5E9L,
)

private const val STICKER_STUDIO_ASSET_PATH = "sticker_studio/index.html"
private const val STICKER_STUDIO_ASSET_URL = "file:///android_asset/$STICKER_STUDIO_ASSET_PATH"

/**
 * Encodes a custom sticker pack into portable JSON compatible with both
 * Notechat Android (`NovaStickerPackShareCodec`) and the responsive Web Sticker Studio.
 */
fun encodePortableStickerPackJson(pack: CustomStickerPack): String {
  val arr = JSONArray()
  pack.stickers.take(32).forEach { stk ->
    arr.put(
      JSONObject().apply {
        put("id", stk.id.take(48))
        put("l", stk.label.take(24))
        put("e", stk.emoji.take(8))
        put("s", stk.startHex)
        put("n", stk.endHex)
        if (stk.imageUrl.isNotBlank() && stk.imageUrl.length <= 512) {
          put("u", stk.imageUrl)
        }
        if (stk.inlineBase64.isNotBlank()) {
          put("b64", stk.inlineBase64)
        }
        if (stk.isAnimated) put("isAnimated", true)
        if (stk.neonBorderHex != 0L) put("neonBorderHex", stk.neonBorderHex)
        if (stk.filterName.isNotBlank()) put("filterName", stk.filterName.take(24))
        if (stk.overlayStartHex != 0L) put("overlayStartHex", stk.overlayStartHex)
        if (stk.overlayEndHex != 0L) put("overlayEndHex", stk.overlayEndHex)
        if (stk.overlayAlpha > 0f) put("overlayAlpha", stk.overlayAlpha.coerceIn(0f, 1f).toDouble())
      },
    )
  }
  return JSONObject().apply {
    put("__nova_pack__", 1)
    put("kind", SharedStickerPackKind.CUSTOM.name)
    put("id", pack.id.take(48))
    put("title", pack.title.take(40))
    put("badge", pack.badgeEmoji.take(8))
    if (pack.category.isNotBlank()) {
      put("category", pack.category.take(32))
    }
    put("stickers", arr)
  }.toString()
}

fun decodePortableStickerPackJson(raw: String): Result<CustomStickerPack> = runCatching {
  val trimmed = raw.trim()
  require(trimmed.startsWith("{")) { "Ожидается JSON-код стикерпака" }
  val obj = JSONObject(trimmed)
  val arr = obj.optJSONArray("stickers") ?: throw IllegalArgumentException("В коде нет списка стикеров")
  require(arr.length() > 0) { "Стикерпак пуст" }
  val items = buildList {
    for (i in 0 until arr.length().coerceAtMost(32)) {
      val s = arr.optJSONObject(i) ?: continue
      val rawUrl = s.optString("u").trim()
      val safeUrl = if (rawUrl.startsWith("https://", ignoreCase = true) || rawUrl.startsWith("http://", ignoreCase = true)) {
        rawUrl.take(512)
      } else {
        ""
      }
      val rawB64Full = s.optString("b64").ifBlank { s.optString("inlineBase64") }
      val isLottieData = StickerLottieValidator.isLottieInlineBase64(rawB64Full)
      val rawB64 = if (isLottieData) {
        if (rawB64Full.startsWith(LOTTIE_DATA_URI_PREFIX, ignoreCase = true)) rawB64Full
        else "$LOTTIE_DATA_URI_PREFIX${rawB64Full.substringAfter("base64,", rawB64Full)}"
      } else {
        rawB64Full
          .removePrefix("data:image/png;base64,")
          .removePrefix("data:image/webp;base64,")
          .removePrefix("data:image/jpeg;base64,")
          .removePrefix("data:image/gif;base64,")
      }
      val alphaRaw = s.optDouble("overlayAlpha", 0.0)
      val safeAlpha = if (alphaRaw.isFinite()) alphaRaw.toFloat().coerceIn(0f, 1f) else 0f
      val detectedAnim = isLottieData || runCatching {
        val bytes = android.util.Base64.decode(rawB64.substringAfter("base64,", rawB64), android.util.Base64.DEFAULT)
        StickerAnimFormatDetector.isGifBytes(bytes) || StickerAnimFormatDetector.isAnimatedWebpBytes(bytes)
      }.getOrDefault(false)
      add(
        CustomStickerItem(
          id = s.optString("id").ifBlank { "cs_${System.currentTimeMillis()}_$i" }.take(48),
          label = s.optString("l").ifBlank { s.optString("label").ifBlank { "Стикер" } }.take(24),
          emoji = s.optString("e").ifBlank { s.optString("emoji").ifBlank { "✨" } }.take(8),
          startHex = s.optLong("s", CONSOLE_STICKER_GRADIENTS[0].first),
          endHex = s.optLong("n", CONSOLE_STICKER_GRADIENTS[0].second),
          imageUrl = safeUrl,
          inlineBase64 = rawB64,
          isAnimated = s.optBoolean("isAnimated", false) || rawB64Full.contains("image/gif", ignoreCase = true) || detectedAnim,
          neonBorderHex = s.optLong("neonBorderHex", 0L),
          filterName = s.optString("filterName", "").take(24),
          overlayStartHex = s.optLong("overlayStartHex", 0L),
          overlayEndHex = s.optLong("overlayEndHex", 0L),
          overlayAlpha = safeAlpha,
        ),
      )
    }
  }
  require(items.isNotEmpty()) { "Не удалось прочитать ни одного стикера" }
  CustomStickerPack(
    id = obj.optString("id").ifBlank { "import_${System.currentTimeMillis()}" }.take(48),
    title = obj.optString("title").ifBlank { "Импортированный набор" }.take(40),
    badgeEmoji = obj.optString("badge").ifBlank { "✨" }.take(8),
    stickers = items,
    createdAtMs = System.currentTimeMillis(),
    category = obj.optString("category", "").ifBlank {
      val tagsArr = obj.optJSONArray("tags")
      tagsArr?.optString(0).orEmpty()
    }.take(32),
  )
}

fun shareStickerStudioHtmlFile(context: Context): Boolean = runCatching {
  val outDir = File(context.cacheDir, "sticker_web").apply { mkdirs() }
  val outFile = File(outDir, "Notechat-Sticker-Studio.html")
  context.assets.open(STICKER_STUDIO_ASSET_PATH).use { input ->
    outFile.outputStream().use { output -> input.copyTo(output) }
  }
  val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
  val shareIntent = Intent(Intent.ACTION_SEND).apply {
    type = "text/html"
    putExtra(Intent.EXTRA_STREAM, uri)
    putExtra(Intent.EXTRA_SUBJECT, "Notechat Sticker Studio (Web / Android / iPhone)")
    putExtra(
      Intent.EXTRA_TEXT,
      "Откройте файл Notechat-Sticker-Studio.html в браузере на ПК, Android или iPhone (Safari), чтобы создавать и обмениваться стикерпаками Notechat.",
    )
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
  }
  val chooser = Intent.createChooser(shareIntent, "Поделиться веб-версией Sticker Studio").apply {
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  context.startActivity(chooser)
  true
}.getOrDefault(false)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConsoleStickerPackManagerSection(
  customStickerPacks: List<CustomStickerPack>,
  availableChats: List<ChatRoom>,
  isUploadingStickerImage: Boolean,
  onCreateCustomPack: (title: String, badgeEmoji: String, stickers: List<CustomStickerItem>) -> Unit,
  onUploadStickerImageForNewPack: (uri: Uri, onReady: (url: String, inlineBase64: String) -> Unit) -> Unit,
  onAddStickerFromPhotoToPack: (packId: String, label: String, uri: Uri) -> Unit,
  onDeleteCustomPack: (packId: String) -> Unit,
  onShareStickerPackToChat: (targetRoom: ChatRoom, payload: SharedStickerPackPayload) -> Unit,
  onImportCustomPack: (CustomStickerPack) -> Unit,
  favoriteStickers: List<CustomStickerItem> = emptyList(),
  onToggleFavoriteSticker: (CustomStickerItem) -> Unit = {},
  onSyncFavoriteStickersFromStudio: (String) -> Unit = {},
  onCreateCustomPackWithCategory: ((title: String, badgeEmoji: String, category: String, stickers: List<CustomStickerItem>) -> Unit)? = null,
  cloudSyncState: StickerCloudSyncUiState = StickerCloudSyncUiState(),
  onToggleCloudAutoSync: (Boolean) -> Unit = {},
  onBackupPacksToCloud: () -> Unit = {},
  onRestorePacksFromCloud: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val scope = rememberCoroutineScope()
  val favoriteStickerIds = remember(favoriteStickers) { favoriteStickers.map { it.id }.toSet() }

  var packTitle by remember { mutableStateOf("") }
  var packBadge by remember { mutableStateOf("🎨") }
  var packCategory by remember { mutableStateOf(com.example.data.model.STICKER_PACK_CATEGORIES.first()) }
  var packCustomTagsInput by remember { mutableStateOf("") }
  var itemEmoji by remember { mutableStateOf("🔥") }
  var itemLabel by remember { mutableStateOf("") }
  var selectedGradientIdx by remember { mutableIntStateOf(0) }
  val draftStickers = remember { mutableStateListOf<CustomStickerItem>() }
  val selectedDraftIds = remember { mutableStateListOf<String>() }
  var batchConfig by remember { mutableStateOf(StickerBatchConfig()) }
  var isBatchProcessing by remember { mutableStateOf(false) }
  var batchProgress by remember { mutableFloatStateOf(0f) }
  val animFrames = remember { mutableStateListOf<AnimStickerFrame>() }
  var creatorTab by remember { mutableStateOf(0) } // 0 = classic, 1 = AI, 2 = GIF/WebP, 3 = Lottie
  var statusHint by remember { mutableStateOf<String?>(null) }

  var favoritesSearchQuery by remember { mutableStateOf("") }
  var favoritesTypeFilter by remember { mutableStateOf("Все") }
  var packsSearchQuery by remember { mutableStateOf("") }
  var selectedFilterCategory by remember { mutableStateOf("Все") }
  var selectedTagFilter by remember { mutableStateOf<String?>(null) }
  var packTagsMap by remember(context) { mutableStateOf(StickerPackTagStore.loadAll(context)) }
  var editingTagPack by remember { mutableStateOf<Pair<String, String>?>(null) }

  var targetPackIdForUpload by remember { mutableStateOf<String?>(null) }
  var pendingSharePack by remember { mutableStateOf<CustomStickerPack?>(null) }
  var showImportDialog by remember { mutableStateOf(false) }
  var showWebStudioDialog by remember { mutableStateOf(false) }
  var importJsonText by remember { mutableStateOf("") }
  var importError by remember { mutableStateOf<String?>(null) }
  var showCreatorForm by remember { mutableStateOf(true) }
  val exportingZipPackIds = remember { mutableStateListOf<String>() }

  fun runBatchProcessing(targetIds: Set<String>) {
    if (isBatchProcessing || targetIds.isEmpty()) return
    isBatchProcessing = true
    batchProgress = 0f
    val cfgSnap = batchConfig
    scope.launch {
      val snapshot = draftStickers.toList()
      val targets = snapshot.mapIndexedNotNull { idx, item ->
        if (item.id in targetIds) idx to item else null
      }
      if (targets.isEmpty()) {
        isBatchProcessing = false
        return@launch
      }
      var doneCount = 0
      for ((idx, item) in targets) {
        val processed = StickerBatchProcessor.processStickerItem(item, cfgSnap)
        val liveIdx = draftStickers.indexOfFirst { it.id == item.id }
        if (liveIdx >= 0) {
          draftStickers[liveIdx] = processed
        } else if (idx in draftStickers.indices) {
          draftStickers[idx] = processed
        }
        doneCount++
        batchProgress = doneCount.toFloat() / targets.size.toFloat()
      }
      isBatchProcessing = false
      statusHint = "Обработано стикеров: $doneCount (${cfgSnap.filter.labelRu}, ${cfgSnap.neonBorder.labelRu}, ${cfgSnap.gradientOverlay.labelRu})"
    }
  }

  val newPackPhotoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(12),
  ) { uris ->
    if (uris.isNotEmpty()) {
      val labelSnap = itemLabel.trim().ifBlank { "Фото" }.take(24)
      val remaining = (32 - draftStickers.size).coerceAtLeast(0)
      uris.take(remaining).forEachIndexed { idx, uri ->
        onUploadStickerImageForNewPack(uri) { url, inlineB64 ->
          val newId = "cs_${System.currentTimeMillis()}_${draftStickers.size}_$idx"
          draftStickers.add(
            CustomStickerItem(
              id = newId,
              label = if (uris.size == 1) labelSnap else "$labelSnap ${idx + 1}".take(24),
              emoji = "🖼️",
              imageUrl = url,
              inlineBase64 = inlineB64,
            ),
          )
          selectedDraftIds.add(newId)
          statusHint = "Добавлено фото в очередь: ${draftStickers.size}"
        }
      }
    }
  }

  val existingPackPhotoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    val targetId = targetPackIdForUpload
    targetPackIdForUpload = null
    if (uri != null && !targetId.isNullOrBlank()) {
      onAddStickerFromPhotoToPack(targetId, itemLabel.trim().ifBlank { "Стикер" }, uri)
      statusHint = "Загрузка стикера в набор..."
    }
  }

  NovaGlassCard(
    cornerRadius = 22.dp,
    accentBorderColor = NovaCyan,
    modifier = modifier.testTag("console_sticker_manager_card"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        NovaGlassIconBadge(
          icon = Icons.Filled.Style,
          tint = NovaCyan,
          size = 38.dp,
          iconSize = 20.dp,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Менеджер и студия стикерпаков",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Загрузка, экспорт и веб-студия для ПК, Android и iPhone",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        NovaGlassStatusPill(
          text = "${customStickerPacks.size} паков",
          accentColor = NovaCyan,
        )
      }

      // Web Studio (Desktop / Android / iPhone) Launcher Banner
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Language,
              contentDescription = null,
              tint = NovaCyan,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Веб-версия Sticker Studio",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
          Text(
            text = "Адаптивный редактор с поддержкой Safari (iPhone), Android и ПК. Поддерживает drag-and-drop, авто-обрезку, выгрузку PNG и обмен JSON-кодами.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = { showWebStudioDialog = true },
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("console_open_sticker_web_button"),
            ) {
              Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Открыть Web", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
              onClick = {
                val ok = shareStickerStudioHtmlFile(context)
                statusHint = if (ok) "Файл веб-студии готов к отправке" else "Не удалось открыть меню отправки"
              },
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("console_share_sticker_web_button"),
            ) {
              Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Отправить HTML", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }
      }

      // Toggle Creator & Import Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = { showCreatorForm = !showCreatorForm },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("console_toggle_sticker_creator_button"),
        ) {
          Icon(Icons.Filled.EmojiEmotions, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (showCreatorForm) "Скрыть редактор" else "Создать пак", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
          onClick = {
            importError = null
            showImportDialog = true
          },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("console_sticker_import_button"),
        ) {
          Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Импорт JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }

      AnimatedVisibility(
        visible = showCreatorForm,
        enter = NovaMotion.fluidExpandVertically(com.example.performance.LocalNovaPerf.current),
        exit = NovaMotion.fluidShrinkVertically(com.example.performance.LocalNovaPerf.current),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Создать свой стикерпак",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
              )
              if (draftStickers.isNotEmpty()) {
                NovaGlassStatusPill(
                  text = "В очереди: ${draftStickers.size}",
                  accentColor = NovaCyan,
                )
              }
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              FilterChip(
                selected = creatorTab == 0,
                onClick = { creatorTab = 0 },
                label = { Text("Эмодзи и фото") },
                leadingIcon = { Icon(Icons.Filled.EmojiEmotions, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("console_creator_tab_classic"),
              )
              FilterChip(
                selected = creatorTab == 1,
                onClick = { creatorTab = 1 },
                label = { Text("AI-стикер") },
                leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("console_creator_tab_ai"),
              )
              FilterChip(
                selected = creatorTab == 2,
                onClick = { creatorTab = 2 },
                label = { Text("GIF / WebP") },
                leadingIcon = { Icon(Icons.Filled.MovieCreation, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("console_creator_tab_gif"),
              )
              FilterChip(
                selected = creatorTab == 3,
                onClick = { creatorTab = 3 },
                label = { Text("Lottie (.json)") },
                leadingIcon = { Icon(Icons.Filled.Animation, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("console_creator_tab_lottie"),
              )
              FilterChip(
                selected = creatorTab == 4,
                onClick = { creatorTab = 4 },
                label = { Text("Скетчпад") },
                leadingIcon = { Icon(Icons.Filled.Brush, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("console_creator_tab_sketchpad"),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = packTitle,
                onValueChange = { packTitle = it.take(40) },
                label = { Text("Название набора") },
                placeholder = { Text("Мои мемы") },
                singleLine = true,
                modifier = Modifier
                  .weight(1f)
                  .testTag("console_sticker_pack_title_input"),
              )
              OutlinedTextField(
                value = packBadge,
                onValueChange = { packBadge = it.take(4) },
                label = { Text("Иконка") },
                singleLine = true,
                modifier = Modifier
                  .width(82.dp)
                  .testTag("console_sticker_pack_badge_input"),
              )
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              com.example.data.model.STICKER_PACK_CATEGORIES.forEach { cat ->
                FilterChip(
                  selected = packCategory == cat,
                  onClick = { packCategory = cat },
                  label = { Text(cat) },
                  modifier = Modifier.testTag("console_pack_category_chip_$cat"),
                )
              }
            }
            OutlinedTextField(
              value = packCustomTagsInput,
              onValueChange = { packCustomTagsInput = it.take(100) },
              label = { Text("Пользовательские теги (через запятую)") },
              placeholder = { Text("например: коты, мемы, неон") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("console_sticker_pack_tags_input"),
            )
            if (creatorTab == 0) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedTextField(
                  value = itemEmoji,
                  onValueChange = { itemEmoji = it.take(4) },
                  label = { Text("Эмодзи") },
                  singleLine = true,
                  modifier = Modifier
                    .width(82.dp)
                    .testTag("console_sticker_item_emoji_input"),
                )
                OutlinedTextField(
                  value = itemLabel,
                  onValueChange = { itemLabel = it.take(24) },
                  label = { Text("Подпись стикера") },
                  placeholder = { Text("Огонь!") },
                  singleLine = true,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("console_sticker_item_label_input"),
                )
              }
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                CONSOLE_STICKER_GRADIENTS.forEachIndexed { idx, (start, end) ->
                  FilterChip(
                    selected = selectedGradientIdx == idx,
                    onClick = { selectedGradientIdx = idx },
                    label = { Text("Фон ${idx + 1}") },
                    leadingIcon = {
                      Box(
                        modifier = Modifier
                          .size(14.dp)
                          .clip(RoundedCornerShape(4.dp))
                          .background(Brush.linearGradient(listOf(Color(start), Color(end)))),
                      )
                    },
                  )
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = {
                    val (start, end) = CONSOLE_STICKER_GRADIENTS[selectedGradientIdx]
                    val newId = "cs_${System.currentTimeMillis()}_${draftStickers.size}"
                    draftStickers.add(
                      CustomStickerItem(
                        id = newId,
                        label = itemLabel.trim().ifBlank { "Стикер" }.take(24),
                        emoji = itemEmoji.trim().ifBlank { "✨" },
                        startHex = start,
                        endHex = end,
                      ),
                    )
                    selectedDraftIds.add(newId)
                  },
                  enabled = draftStickers.size < 32,
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("console_sticker_add_emoji_button"),
                ) {
                  Text("+ Эмодзи", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                  onClick = {
                    newPackPhotoPicker.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                  },
                  enabled = !isUploadingStickerImage && draftStickers.size < 32,
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("console_sticker_upload_photo_button"),
                ) {
                  if (isUploadingStickerImage) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                  } else {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Загрузить фото", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }
              StickerAnimUploadPreviewPanel(
                defaultLabel = itemLabel,
                compact = true,
                onAddSticker = { animItem ->
                  if (draftStickers.size < 32) {
                    draftStickers.add(animItem)
                    selectedDraftIds.add(animItem.id)
                    statusHint = "Стикер «${animItem.label}» добавлен в очередь"
                  } else {
                    statusHint = "В наборе уже максимум (32 стикера)"
                  }
                },
              )
            } else if (creatorTab == 1) {
              StickerStudioAiGeneratorPanel(
                onAddStickerToDraft = { item ->
                  if (draftStickers.size < 32) {
                    draftStickers.add(item)
                    selectedDraftIds.add(item.id)
                    statusHint = "AI-стикер «${item.label}» добавлен в черновик"
                  } else {
                    statusHint = "В наборе уже максимум (32 стикера)"
                  }
                },
                onAddStickerToFavorites = { item ->
                  onToggleFavoriteSticker(item)
                  statusHint = "AI-стикер «${item.label}» добавлен в избранное"
                },
                onSendBitmapToAnimQueue = { bmp, lbl ->
                  if (animFrames.size < 16) {
                    animFrames.add(
                      AnimStickerFrame(
                        id = "frm_ai_${System.currentTimeMillis()}",
                        label = lbl,
                        bitmap = bmp,
                      ),
                    )
                    creatorTab = 2
                    statusHint = "AI-кадр добавлен в GIF-конструктор"
                  }
                },
              )
            } else if (creatorTab == 3) {
              StickerLottieImportPreviewPanel(
                defaultLabel = itemLabel,
                onAddSticker = { lottieItem ->
                  if (draftStickers.size < 32) {
                    draftStickers.add(lottieItem)
                    selectedDraftIds.add(lottieItem.id)
                    statusHint = "Lottie-стикер «${lottieItem.label}» добавлен в черновик"
                  } else {
                    statusHint = "В наборе уже максимум (32 стикера)"
                  }
                },
              )
            } else if (creatorTab == 4) {
              StickerSketchpadPanel(
                defaultLabel = itemLabel,
                onAddSticker = { sketchItem ->
                  if (draftStickers.size < 32) {
                    draftStickers.add(sketchItem)
                    selectedDraftIds.add(sketchItem.id)
                    statusHint = "Рисунок «${sketchItem.label}» добавлен в черновик"
                  } else {
                    statusHint = "В наборе уже максимум (32 стикера)"
                  }
                },
                onSendBitmapToAnimFrame = { bmp, lbl ->
                  if (animFrames.size < 16) {
                    animFrames.add(
                      AnimStickerFrame(
                        id = "frm_sketch_${System.currentTimeMillis()}",
                        label = lbl,
                        bitmap = bmp,
                      ),
                    )
                    creatorTab = 2
                    statusHint = "Рисунок добавлен кадром в GIF-конструктор"
                  }
                },
              )
            } else {
              StickerAnimUploadPreviewPanel(
                defaultLabel = itemLabel,
                onAddSticker = { animItem ->
                  if (draftStickers.size < 32) {
                    draftStickers.add(animItem)
                    selectedDraftIds.add(animItem.id)
                    statusHint = "Анимированный стикер «${animItem.label}» добавлен в черновик"
                  } else {
                    statusHint = "В наборе уже максимум (32 стикера)"
                  }
                },
              )
              StickerAnimCreatorPanel(
                frames = animFrames,
                draftStickers = draftStickers,
                onAddFrames = { added ->
                  val room = (16 - animFrames.size).coerceAtLeast(0)
                  animFrames.addAll(added.take(room))
                },
                onMoveFrame = { from, to ->
                  if (from in animFrames.indices && to in animFrames.indices) {
                    val moved = animFrames.removeAt(from)
                    animFrames.add(to, moved)
                  }
                },
                onDuplicateFrame = { idx ->
                  if (idx in animFrames.indices && animFrames.size < 16) {
                    val src = animFrames[idx]
                    animFrames.add(
                      idx + 1,
                      src.copy(id = "frm_dup_${System.currentTimeMillis()}_$idx"),
                    )
                  }
                },
                onRemoveFrame = { idx ->
                  if (idx in animFrames.indices) animFrames.removeAt(idx)
                },
                onClearFrames = { animFrames.clear() },
                onGifStickerCreated = { gifItem ->
                  if (draftStickers.size < 32) {
                    draftStickers.add(gifItem)
                    selectedDraftIds.add(gifItem.id)
                    statusHint = "GIF-стикер «${gifItem.label}» добавлен в черновик"
                  } else {
                    statusHint = "В наборе уже максимум (32 стикера)"
                  }
                },
              )
            }

            if (draftStickers.isNotEmpty()) {
              Text(
                text = "Очередь стикеров (нажмите для выбора): ${selectedDraftIds.size} выбрано",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(draftStickers, key = { it.id }) { stk ->
                  val isSelected = stk.id in selectedDraftIds
                  Box(
                    modifier = Modifier
                      .size(74.dp)
                      .clip(RoundedCornerShape(18.dp))
                      .clickable {
                        if (isSelected) selectedDraftIds.remove(stk.id)
                        else selectedDraftIds.add(stk.id)
                      }
                      .testTag("draft_sticker_item_${stk.id}"),
                  ) {
                    when {
                      stk.imageUrl.isNotBlank() -> NovaRemoteStickerArtwork(stk.imageUrl, stk.label, 70.dp)
                      stk.inlineBase64.isNotBlank() -> NovaInlineBase64StickerArtwork(
                        inlineBase64 = stk.inlineBase64,
                        label = stk.label,
                        size = 70.dp,
                        neonBorderHex = stk.neonBorderHex,
                      )
                      else -> NovaCustomEmojiStickerArtwork(stk, size = 70.dp, animateBounce = false)
                    }
                    Surface(
                      shape = CircleShape,
                      color = if (isSelected) NovaCyan else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
                      modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(2.dp)
                        .size(22.dp),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        if (isSelected) {
                          Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Выбран",
                            tint = Color.Black,
                            modifier = Modifier.size(14.dp),
                          )
                        }
                      }
                    }
                    Surface(
                      shape = CircleShape,
                      color = MaterialTheme.colorScheme.error,
                      modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable {
                          draftStickers.remove(stk)
                          selectedDraftIds.remove(stk.id)
                        },
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(
                          imageVector = Icons.Filled.Close,
                          contentDescription = "Убрать стикер",
                          tint = MaterialTheme.colorScheme.onError,
                          modifier = Modifier.size(13.dp),
                        )
                      }
                    }
                  }
                }
              }

              StickerBatchProcessingPanel(
                queueSize = draftStickers.size,
                selectedCount = selectedDraftIds.count { id -> draftStickers.any { it.id == id } },
                config = batchConfig,
                isProcessing = isBatchProcessing,
                progressFraction = batchProgress,
                onConfigChange = { batchConfig = it },
                onSelectAll = {
                  selectedDraftIds.clear()
                  selectedDraftIds.addAll(draftStickers.map { it.id })
                },
                onClearSelection = { selectedDraftIds.clear() },
                onApplyToSelected = {
                  runBatchProcessing(selectedDraftIds.toSet())
                },
                onApplyToAll = {
                  val allIds = draftStickers.map { it.id }.toSet()
                  selectedDraftIds.clear()
                  selectedDraftIds.addAll(allIds)
                  runBatchProcessing(allIds)
                },
              )
            }
            Button(
              onClick = {
                val createdTitle = packTitle.trim()
                val parsedTags = StickerPackTagStore.parseCsvTags(packCustomTagsInput)
                val draftCopy = draftStickers.toList()
                if (onCreateCustomPackWithCategory != null) {
                  onCreateCustomPackWithCategory(createdTitle, packBadge, packCategory, draftCopy)
                } else {
                  onCreateCustomPack(createdTitle, packBadge, draftCopy)
                }
                if (parsedTags.isNotEmpty()) {
                  packTagsMap = StickerPackTagStore.savePendingTitleTags(context, createdTitle, parsedTags)
                }
                packTitle = ""
                packCustomTagsInput = ""
                itemLabel = ""
                draftStickers.clear()
                selectedDraftIds.clear()
                statusHint = "Стикерпак «$createdTitle» ($packCategory) создан"
              },
              enabled = packTitle.trim().isNotEmpty() && draftStickers.isNotEmpty() && !isBatchProcessing,
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("console_sticker_save_pack_button"),
            ) {
              Text("Создать стикерпак (${draftStickers.size})")
            }
          }
        }
      }

      if (!statusHint.isNullOrBlank()) {
        Text(
          text = statusHint!!,
          style = MaterialTheme.typography.labelSmall,
          color = NovaCyan,
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.20f))

      StickerStudioCloudSyncCard(
        syncState = cloudSyncState,
        localPackCount = customStickerPacks.size,
        onToggleAutoSync = onToggleCloudAutoSync,
        onBackupNow = onBackupPacksToCloud,
        onRestoreNow = onRestorePacksFromCloud,
      )

      if (favoriteStickers.isNotEmpty()) {
        val favQuery = favoritesSearchQuery.trim().lowercase()
        val filteredFavorites = remember(favoriteStickers, favQuery, favoritesTypeFilter) {
          favoriteStickers.filter { stk ->
            val qMatch = favQuery.isBlank() ||
              stk.label.lowercase().contains(favQuery) ||
              stk.emoji.lowercase().contains(favQuery)
            val typeMatch = when (favoritesTypeFilter) {
              "Lottie" -> StickerLottieValidator.isLottieInlineBase64(stk.inlineBase64)
              "Анимация" -> stk.isAnimated || StickerLottieValidator.isLottieInlineBase64(stk.inlineBase64)
              "Фото" -> (stk.imageUrl.isNotBlank() || stk.inlineBase64.isNotBlank()) && !StickerLottieValidator.isLottieInlineBase64(stk.inlineBase64)
              "Эмодзи" -> stk.imageUrl.isBlank() && stk.inlineBase64.isBlank()
              else -> true
            }
            qMatch && typeMatch
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "⭐ Избранные стикеры (${filteredFavorites.size}/${favoriteStickers.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          NovaGlassStatusPill(
            text = "Синхронизированы с чатом",
            accentColor = Color(0xFFF59E0B),
          )
        }
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.testTag("console_favorites_type_filter_row"),
        ) {
          items(listOf("Все", "Анимация", "Lottie", "Фото", "Эмодзи"), key = { "fav_type_$it" }) { typeOpt ->
            FilterChip(
              selected = favoritesTypeFilter == typeOpt,
              onClick = { favoritesTypeFilter = typeOpt },
              label = { Text(typeOpt) },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("console_fav_type_chip_$typeOpt"),
            )
          }
        }
        OutlinedTextField(
          value = favoritesSearchQuery,
          onValueChange = { favoritesSearchQuery = it },
          placeholder = { Text("Поиск по подписи или эмодзи...") },
          singleLine = true,
          trailingIcon = {
            if (favoritesSearchQuery.isNotEmpty()) {
              IconButton(onClick = { favoritesSearchQuery = "" }) {
                Icon(Icons.Filled.Close, contentDescription = "Очистить поиск")
              }
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("console_favorites_search_input"),
        )
        if (filteredFavorites.isEmpty()) {
          Text(
            text = "По запросу «$favoritesSearchQuery» избранные стикеры не найдены.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("console_favorite_stickers_strip"),
          ) {
            items(filteredFavorites, key = { "fav_strip_${it.id}" }) { stk ->
              Box(modifier = Modifier.size(64.dp)) {
                when {
                  stk.imageUrl.isNotBlank() -> NovaRemoteStickerArtwork(stk.imageUrl, stk.label, 60.dp)
                  stk.inlineBase64.isNotBlank() -> NovaInlineBase64StickerArtwork(
                    inlineBase64 = stk.inlineBase64,
                    label = stk.label,
                    size = 60.dp,
                    neonBorderHex = stk.neonBorderHex,
                  )
                  else -> NovaCustomEmojiStickerArtwork(stk, size = 60.dp, animateBounce = false)
                }
                Box(
                  modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onToggleFavoriteSticker(stk) }
                    .testTag("console_fav_strip_star_${stk.id}"),
                  contentAlignment = Alignment.TopEnd,
                ) {
                  Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                    modifier = Modifier.size(22.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "Убрать стикер ${stk.label} из избранного",
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(14.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
      }

      val allCustomTags = remember(customStickerPacks, packTagsMap) {
        val set = linkedSetOf<String>()
        customStickerPacks.forEach { pack ->
          val byId = StickerPackTagStore.tagsForPack(pack.id, packTagsMap)
          val byTitle = packTagsMap["title_${pack.title.trim().lowercase()}"].orEmpty()
          set.addAll(byId)
          set.addAll(byTitle)
        }
        set.toList().sorted()
      }
      val packQuery = packsSearchQuery.trim().lowercase().removePrefix("#")
      val filteredPacks = remember(customStickerPacks, selectedFilterCategory, selectedTagFilter, packQuery, packTagsMap) {
        customStickerPacks.filter { pack ->
          val pTags = (
            StickerPackTagStore.tagsForPack(pack.id, packTagsMap) +
              packTagsMap["title_${pack.title.trim().lowercase()}"].orEmpty()
            ).distinct()
          val catMatch = selectedFilterCategory == "Все" ||
            pack.category.equals(selectedFilterCategory, ignoreCase = true) ||
            (selectedFilterCategory == "Другое" && pack.category.isBlank())
          val tagMatch = selectedTagFilter == null ||
            pTags.any { it.equals(selectedTagFilter, ignoreCase = true) }
          val qMatch = packQuery.isBlank() ||
            pack.title.lowercase().contains(packQuery) ||
            pack.category.lowercase().contains(packQuery) ||
            pTags.any { it.contains(packQuery) } ||
            pack.stickers.any {
              it.label.lowercase().contains(packQuery) ||
                it.emoji.lowercase().contains(packQuery) ||
                (packQuery == "lottie" && StickerLottieValidator.isLottieInlineBase64(it.inlineBase64))
            }
          catMatch && tagMatch && qMatch
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Мои наборы (${filteredPacks.size}/${customStickerPacks.size})",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        if (selectedFilterCategory != "Все" || selectedTagFilter != null || packsSearchQuery.isNotBlank()) {
          TextButton(
            onClick = {
              selectedFilterCategory = "Все"
              selectedTagFilter = null
              packsSearchQuery = ""
            },
            modifier = Modifier.testTag("console_packs_reset_filters_button"),
          ) {
            Text("Сбросить")
          }
        }
      }

      if (customStickerPacks.isNotEmpty()) {
        OutlinedTextField(
          value = packsSearchQuery,
          onValueChange = { packsSearchQuery = it },
          placeholder = { Text("Поиск по набору, #тегу, стикеру или lottie...") },
          singleLine = true,
          trailingIcon = {
            if (packsSearchQuery.isNotEmpty()) {
              IconButton(onClick = { packsSearchQuery = "" }) {
                Icon(Icons.Filled.Close, contentDescription = "Очистить поиск")
              }
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("console_packs_search_input"),
        )
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.testTag("console_packs_filter_row"),
        ) {
          item {
            FilterChip(
              selected = selectedFilterCategory == "Все",
              onClick = { selectedFilterCategory = "Все" },
              label = { Text("Все темы") },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("console_packs_filter_Все"),
            )
          }
          items(com.example.data.model.STICKER_PACK_CATEGORIES, key = { "filter_$it" }) { cat ->
            FilterChip(
              selected = selectedFilterCategory == cat,
              onClick = { selectedFilterCategory = cat },
              label = { Text(cat) },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("console_packs_filter_$cat"),
            )
          }
        }
        if (allCustomTags.isNotEmpty()) {
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.testTag("console_packs_tag_filter_row"),
          ) {
            item {
              FilterChip(
                selected = selectedTagFilter == null,
                onClick = { selectedTagFilter = null },
                label = { Text("Все теги") },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("console_packs_tag_filter_all"),
              )
            }
            items(allCustomTags, key = { "tag_filter_$it" }) { tag ->
              val isSelected = selectedTagFilter.equals(tag, ignoreCase = true)
              FilterChip(
                selected = isSelected,
                onClick = { selectedTagFilter = if (isSelected) null else tag },
                label = { Text("#$tag") },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("console_packs_tag_filter_$tag"),
              )
            }
          }
        }
      }

      if (customStickerPacks.isEmpty()) {
        Text(
          text = "Пока нет пользовательских наборов. Создайте стикерпак выше или импортируйте JSON из веб-студии.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else if (filteredPacks.isEmpty()) {
        Text(
          text = "По выбранным теме, тегу или поиску ничего не найдено.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        filteredPacks.forEach { pack ->
          val packTags = remember(pack.id, pack.title, packTagsMap) {
            (
              StickerPackTagStore.tagsForPack(pack.id, packTagsMap) +
                packTagsMap["title_${pack.title.trim().lowercase()}"].orEmpty()
              ).distinct()
          }
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("console_pack_card_${pack.id}"),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${pack.badgeEmoji} ${pack.title} (${pack.stickers.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (pack.category.isNotBlank()) {
                    Text(
                      text = "Категория: ${pack.category}",
                      style = MaterialTheme.typography.labelSmall,
                      color = NovaCyan,
                    )
                  }
                }
                IconButton(
                  onClick = { onDeleteCustomPack(pack.id) },
                  modifier = Modifier.testTag("console_pack_delete_${pack.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Удалить набор ${pack.title}",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(pack.stickers, key = { it.id }) { stk ->
                  val isFav = stk.id in favoriteStickerIds
                  Box(modifier = Modifier.size(62.dp)) {
                    when {
                      stk.imageUrl.isNotBlank() -> NovaRemoteStickerArtwork(stk.imageUrl, stk.label, 58.dp)
                      stk.inlineBase64.isNotBlank() -> NovaInlineBase64StickerArtwork(
                        inlineBase64 = stk.inlineBase64,
                        label = stk.label,
                        size = 58.dp,
                        neonBorderHex = stk.neonBorderHex,
                      )
                      else -> NovaCustomEmojiStickerArtwork(stk, size = 58.dp, animateBounce = false)
                    }
                    Box(
                      modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onToggleFavoriteSticker(stk) }
                        .testTag("console_sticker_fav_${stk.id}"),
                      contentAlignment = Alignment.TopEnd,
                    ) {
                      Surface(
                        shape = CircleShape,
                        color = if (isFav) Color(0xFFF59E0B).copy(alpha = 0.92f) else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                        modifier = Modifier.size(22.dp),
                      ) {
                        Box(contentAlignment = Alignment.Center) {
                          Icon(
                            imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (isFav) "Убрать из избранного" else "Добавить в избранное",
                            tint = if (isFav) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                          )
                        }
                      }
                    }
                  }
                }
              }
              StickerPackTagsRow(
                packId = pack.id,
                tags = packTags,
                onTagClick = { tag ->
                  selectedTagFilter = if (selectedTagFilter.equals(tag, ignoreCase = true)) null else tag
                },
                onAddOrEditTags = { editingTagPack = pack.id to pack.title },
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                OutlinedButton(
                  onClick = {
                    targetPackIdForUpload = pack.id
                    existingPackPhotoPicker.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                  },
                  enabled = !isUploadingStickerImage && pack.stickers.size < 32,
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("console_pack_add_photo_${pack.id}"),
                ) {
                  Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("+ Фото", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                  onClick = { pendingSharePack = pack },
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("console_pack_share_${pack.id}"),
                ) {
                  Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("В чат", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(
                  onClick = {
                    if (pack.id !in exportingZipPackIds) {
                      exportingZipPackIds.add(pack.id)
                      scope.launch {
                        runCatching {
                          val tags = StickerPackTagStore.tagsForPack(pack.id, StickerPackTagStore.loadAll(context))
                          val zip = StickerPackZipExporter.exportCustomPackToZipFile(context, pack, tags)
                          StickerPackZipExporter.shareZipFile(context, zip, pack.title)
                        }.onSuccess { ok ->
                          statusHint = if (ok) "ZIP-архив «${pack.title}» готов к отправке" else "Не удалось открыть меню отправки ZIP"
                        }.onFailure { err ->
                          statusHint = "Ошибка экспорта ZIP: ${err.localizedMessage ?: "неизвестно"}"
                        }
                        exportingZipPackIds.remove(pack.id)
                      }
                    }
                  },
                  enabled = pack.id !in exportingZipPackIds,
                  modifier = Modifier.testTag("console_pack_export_zip_${pack.id}"),
                ) {
                  if (pack.id in exportingZipPackIds) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                  } else {
                    Icon(
                      imageVector = Icons.Filled.FolderZip,
                      contentDescription = "Экспортировать «${pack.title}» в ZIP",
                      tint = NovaCyan,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
                IconButton(
                  onClick = {
                    val json = encodePortableStickerPackJson(pack)
                    clipboardManager.setText(AnnotatedString(json))
                    statusHint = "JSON-код «${pack.title}» скопирован для веб-версии и обмена"
                  },
                  modifier = Modifier.testTag("console_pack_export_${pack.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = "Скопировать JSON набора ${pack.title}",
                    tint = NovaCyan,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  pendingSharePack?.let { pack ->
    AlertDialog(
      onDismissRequest = { pendingSharePack = null },
      title = { Text("Отправить «${pack.badgeEmoji} ${pack.title}»") },
      text = {
        if (availableChats.isEmpty()) {
          Text("Создайте или откройте чат, чтобы отправить стикерпак, либо скопируйте JSON-код.")
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 260.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(availableChats, key = { it.id }) { room ->
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    onShareStickerPackToChat(
                      room,
                      SharedStickerPackPayload(
                        kind = SharedStickerPackKind.CUSTOM,
                        packId = pack.id,
                        title = pack.title,
                        badgeEmoji = pack.badgeEmoji,
                        customStickers = pack.stickers,
                      ),
                    )
                    pendingSharePack = null
                  },
              ) {
                Text(
                  text = room.title.ifBlank { "Чат" },
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                )
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            clipboardManager.setText(AnnotatedString(encodePortableStickerPackJson(pack)))
            statusHint = "JSON-код «${pack.title}» скопирован"
            pendingSharePack = null
          },
        ) {
          Text("Копировать JSON")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingSharePack = null }) {
          Text("Закрыть")
        }
      },
    )
  }

  if (showImportDialog) {
    AlertDialog(
      onDismissRequest = { showImportDialog = false },
      modifier = Modifier.testTag("console_sticker_import_dialog"),
      title = { Text("Импорт стикерпака (JSON)") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Вставьте JSON-код, экспортированный из веб-версии Sticker Studio (ПК, Android или iPhone).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = importJsonText,
            onValueChange = {
              importJsonText = it
              importError = null
            },
            label = { Text("JSON-код набора") },
            maxLines = 6,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("console_sticker_import_input"),
          )
          if (!importError.isNullOrBlank()) {
            Text(
              text = importError!!,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            decodePortableStickerPackJson(importJsonText).onSuccess { imported ->
              onImportCustomPack(imported)
              importJsonText = ""
              showImportDialog = false
              statusHint = "Импортирован «${imported.title}» (${imported.stickers.size})"
            }.onFailure { err ->
              importError = err.localizedMessage ?: "Не удалось прочитать код стикерпака"
            }
          },
          enabled = importJsonText.isNotBlank(),
          modifier = Modifier.testTag("console_sticker_import_confirm_button"),
        ) {
          Text("Импортировать")
        }
      },
      dismissButton = {
        TextButton(onClick = { showImportDialog = false }) {
          Text("Отмена")
        }
      },
    )
  }

  if (showWebStudioDialog) {
    StickerStudioWebDialog(
      initialFavoritesJson = remember(favoriteStickers) { encodePortableFavoriteStickersJson(favoriteStickers) },
      onSyncFavoritesJson = onSyncFavoriteStickersFromStudio,
      onDismiss = { showWebStudioDialog = false },
      onShareHtml = {
        val ok = shareStickerStudioHtmlFile(context)
        statusHint = if (ok) "Файл веб-студии готов к отправке" else "Не удалось открыть меню отправки"
      },
    )
  }

  editingTagPack?.let { (packId, pTitle) ->
    StickerPackTagEditorDialog(
      packTitle = pTitle,
      currentTags = StickerPackTagStore.tagsForPack(packId, packTagsMap),
      onSave = { updatedTags ->
        packTagsMap = StickerPackTagStore.saveTagsForPack(context, packId, updatedTags)
        editingTagPack = null
        statusHint = "Теги набора «$pTitle» сохранены"
      },
      onDismiss = { editingTagPack = null },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
private fun StickerStudioWebDialog(
  initialFavoritesJson: String,
  onSyncFavoritesJson: (String) -> Unit,
  onDismiss: () -> Unit,
  onShareHtml: () -> Unit,
) {
  var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  val scope = rememberCoroutineScope()
  val currentOnSyncFavoritesJson by rememberUpdatedState(onSyncFavoritesJson)
  val currentInitialFavoritesJson by rememberUpdatedState(initialFavoritesJson)

  val webFileChooser = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.GetMultipleContents(),
  ) { uris ->
    pendingFileCallback?.onReceiveValue(uris.toTypedArray())
    pendingFileCallback = null
  }

  DisposableEffect(Unit) {
    onDispose {
      pendingFileCallback?.onReceiveValue(null)
      pendingFileCallback = null
      webViewRef?.destroy()
      webViewRef = null
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxSize()
        .testTag("console_sticker_web_dialog"),
      color = MaterialTheme.colorScheme.background,
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
          title = {
            Column {
              Text("Sticker Studio (Web)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(
                text = "Адаптивная версия: ПК • Android • iPhone",
                style = MaterialTheme.typography.labelSmall,
                color = NovaCyan,
              )
            }
          },
          actions = {
            IconButton(
              onClick = onShareHtml,
              modifier = Modifier.testTag("console_sticker_web_share_action"),
            ) {
              Icon(Icons.Filled.Share, contentDescription = "Поделиться HTML-файлом")
            }
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.testTag("console_sticker_web_close_button"),
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Закрыть веб-студию")
            }
          },
        )
        AndroidView(
          factory = { ctx ->
            WebView(ctx).apply {
              settings.javaScriptEnabled = true
              settings.domStorageEnabled = true
              settings.allowFileAccess = false
              settings.allowContentAccess = false
              @Suppress("DEPRECATION")
              settings.allowFileAccessFromFileURLs = false
              @Suppress("DEPRECATION")
              settings.allowUniversalAccessFromFileURLs = false
              settings.useWideViewPort = true
              settings.loadWithOverviewMode = true
              settings.cacheMode = WebSettings.LOAD_DEFAULT
              addJavascriptInterface(
                object {
                  @JavascriptInterface
                  fun getFavoriteStickersJson(): String = currentInitialFavoritesJson

                  @JavascriptInterface
                  fun syncFavoriteStickersJson(json: String) {
                    scope.launch(Dispatchers.Main) {
                      currentOnSyncFavoritesJson(json)
                    }
                  }
                },
                "NovaAndroidStickers",
              )
              webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                  return url == null || !url.startsWith("file:///android_asset/")
                }
              }
              webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(
                  webView: WebView?,
                  filePathCallback: ValueCallback<Array<Uri>>?,
                  fileChooserParams: FileChooserParams?,
                ): Boolean {
                  pendingFileCallback?.onReceiveValue(null)
                  pendingFileCallback = filePathCallback
                  webFileChooser.launch("image/*")
                  return true
                }
              }
              loadUrl(STICKER_STUDIO_ASSET_URL)
              webViewRef = this
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        )
      }
    }
  }
}
