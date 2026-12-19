package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Style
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaMotion
import java.io.File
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
      },
    )
  }
  return JSONObject().apply {
    put("__nova_pack__", 1)
    put("kind", SharedStickerPackKind.CUSTOM.name)
    put("id", pack.id.take(48))
    put("title", pack.title.take(40))
    put("badge", pack.badgeEmoji.take(8))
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
      val rawB64 = s.optString("b64").ifBlank { s.optString("inlineBase64") }
        .removePrefix("data:image/png;base64,")
        .removePrefix("data:image/webp;base64,")
        .removePrefix("data:image/jpeg;base64,")
      add(
        CustomStickerItem(
          id = s.optString("id").ifBlank { "cs_${System.currentTimeMillis()}_$i" }.take(48),
          label = s.optString("l").ifBlank { s.optString("label").ifBlank { "Стикер" } }.take(24),
          emoji = s.optString("e").ifBlank { s.optString("emoji").ifBlank { "✨" } }.take(8),
          startHex = s.optLong("s", CONSOLE_STICKER_GRADIENTS[0].first),
          endHex = s.optLong("n", CONSOLE_STICKER_GRADIENTS[0].second),
          imageUrl = safeUrl,
          inlineBase64 = rawB64,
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
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current

  var packTitle by remember { mutableStateOf("") }
  var packBadge by remember { mutableStateOf("🎨") }
  var itemEmoji by remember { mutableStateOf("🔥") }
  var itemLabel by remember { mutableStateOf("") }
  var selectedGradientIdx by remember { mutableIntStateOf(0) }
  val draftStickers = remember { mutableStateListOf<CustomStickerItem>() }
  var statusHint by remember { mutableStateOf<String?>(null) }

  var targetPackIdForUpload by remember { mutableStateOf<String?>(null) }
  var pendingSharePack by remember { mutableStateOf<CustomStickerPack?>(null) }
  var showImportDialog by remember { mutableStateOf(false) }
  var showWebStudioDialog by remember { mutableStateOf(false) }
  var importJsonText by remember { mutableStateOf("") }
  var importError by remember { mutableStateOf<String?>(null) }
  var showCreatorForm by remember { mutableStateOf(true) }

  val newPackPhotoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      val labelSnap = itemLabel.trim().ifBlank { "Фото" }.take(24)
      onUploadStickerImageForNewPack(uri) { url, inlineB64 ->
        draftStickers.add(
          CustomStickerItem(
            id = "cs_${System.currentTimeMillis()}_${draftStickers.size}",
            label = labelSnap,
            emoji = "🖼️",
            imageUrl = url,
            inlineBase64 = inlineB64,
          ),
        )
        statusHint = "Фото добавлено в черновик"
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
            Text(
              text = "Создать свой стикерпак",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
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
                  draftStickers.add(
                    CustomStickerItem(
                      id = "cs_${System.currentTimeMillis()}_${draftStickers.size}",
                      label = itemLabel.trim().ifBlank { "Стикер" }.take(24),
                      emoji = itemEmoji.trim().ifBlank { "✨" },
                      startHex = start,
                      endHex = end,
                    ),
                  )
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
            if (draftStickers.isNotEmpty()) {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(draftStickers, key = { it.id }) { stk ->
                  Box(modifier = Modifier.size(72.dp)) {
                    when {
                      stk.imageUrl.isNotBlank() -> NovaRemoteStickerArtwork(stk.imageUrl, stk.label, 68.dp)
                      stk.inlineBase64.isNotBlank() -> NovaInlineBase64StickerArtwork(stk.inlineBase64, stk.label, 68.dp)
                      else -> NovaCustomEmojiStickerArtwork(stk, size = 68.dp, animateBounce = false)
                    }
                    Surface(
                      shape = CircleShape,
                      color = MaterialTheme.colorScheme.error,
                      modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable { draftStickers.remove(stk) },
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
            }
            Button(
              onClick = {
                val createdTitle = packTitle.trim()
                onCreateCustomPack(createdTitle, packBadge, draftStickers.toList())
                packTitle = ""
                itemLabel = ""
                draftStickers.clear()
                statusHint = "Стикерпак «$createdTitle» создан"
              },
              enabled = packTitle.trim().isNotEmpty() && draftStickers.isNotEmpty(),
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

      Text(
        text = "Мои наборы (${customStickerPacks.size})",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )

      if (customStickerPacks.isEmpty()) {
        Text(
          text = "Пока нет пользовательских наборов. Создайте стикерпак выше или импортируйте JSON из веб-студии.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        customStickerPacks.forEach { pack ->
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
                Text(
                  text = "${pack.badgeEmoji} ${pack.title} (${pack.stickers.size})",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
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
                  when {
                    stk.imageUrl.isNotBlank() -> NovaRemoteStickerArtwork(stk.imageUrl, stk.label, 58.dp)
                    stk.inlineBase64.isNotBlank() -> NovaInlineBase64StickerArtwork(stk.inlineBase64, stk.label, 58.dp)
                    else -> NovaCustomEmojiStickerArtwork(stk, size = 58.dp, animateBounce = false)
                  }
                }
              }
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
      onDismiss = { showWebStudioDialog = false },
      onShareHtml = {
        val ok = shareStickerStudioHtmlFile(context)
        statusHint = if (ok) "Файл веб-студии готов к отправке" else "Не удалось открыть меню отправки"
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun StickerStudioWebDialog(
  onDismiss: () -> Unit,
  onShareHtml: () -> Unit,
) {
  var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }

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
