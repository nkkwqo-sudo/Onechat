package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.CustomStickerItem
import com.example.data.model.CustomStickerPack
import com.example.data.model.StickerPackCatalogItem
import com.example.data.model.StorageStickerPack
import com.example.ui.theme.NovaCyan
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

enum class StickerAnimFormat(val mimeType: String, val extension: String, val shortLabel: String) {
  GIF("image/gif", "gif", "GIF"),
  ANIMATED_WEBP("image/webp", "webp", "WebP"),
  STATIC_WEBP("image/webp", "webp", "WebP"),
  PNG("image/png", "png", "PNG"),
  JPEG("image/jpeg", "jpg", "JPG"),
  UNKNOWN("application/octet-stream", "bin", "FILE"),
}

@Immutable
data class StickerAnimFormatInfo(
  val format: StickerAnimFormat,
  val isAnimated: Boolean,
  val widthPx: Int = 0,
  val heightPx: Int = 0,
  val sizeBytes: Int = 0,
) {
  val badgeLabel: String
    get() = when {
      format == StickerAnimFormat.GIF -> "GIF • Анимация"
      format == StickerAnimFormat.ANIMATED_WEBP -> "WebP • Анимация"
      else -> format.shortLabel
    }

  val formattedSize: String
    get() = when {
      sizeBytes >= 1024 * 1024 -> String.format(Locale.US, "%.1f МБ", sizeBytes / (1024f * 1024f))
      sizeBytes >= 1024 -> "${(sizeBytes / 1024)} КБ"
      else -> "$sizeBytes Б"
    }
}

object StickerAnimFormatDetector {
  const val MAX_UPLOAD_BYTES = 4 * 1024 * 1024

  fun isGifBytes(bytes: ByteArray?): Boolean =
    bytes != null &&
      bytes.size >= 6 &&
      bytes[0] == 'G'.code.toByte() &&
      bytes[1] == 'I'.code.toByte() &&
      bytes[2] == 'F'.code.toByte() &&
      bytes[3] == '8'.code.toByte() &&
      (bytes[4] == '7'.code.toByte() || bytes[4] == '9'.code.toByte()) &&
      bytes[5] == 'a'.code.toByte()

  fun isWebpBytes(bytes: ByteArray?): Boolean =
    bytes != null &&
      bytes.size >= 12 &&
      bytes[0] == 'R'.code.toByte() &&
      bytes[1] == 'I'.code.toByte() &&
      bytes[2] == 'F'.code.toByte() &&
      bytes[3] == 'F'.code.toByte() &&
      bytes[8] == 'W'.code.toByte() &&
      bytes[9] == 'E'.code.toByte() &&
      bytes[10] == 'B'.code.toByte() &&
      bytes[11] == 'P'.code.toByte()

  fun isAnimatedWebpBytes(bytes: ByteArray?): Boolean {
    if (!isWebpBytes(bytes) || bytes == null) return false
    var pos = 12
    while (pos + 8 <= bytes.size) {
      val c0 = bytes[pos].toInt().toChar()
      val c1 = bytes[pos + 1].toInt().toChar()
      val c2 = bytes[pos + 2].toInt().toChar()
      val c3 = bytes[pos + 3].toInt().toChar()
      val chunkSize = readLe32(bytes, pos + 4)
      if (chunkSize < 0) break
      val fourCc = "$c0$c1$c2$c3"
      if (fourCc == "VP8X" && pos + 9 <= bytes.size) {
        val flags = bytes[pos + 8].toInt() and 0xFF
        if ((flags and 0x02) != 0) return true
      }
      if (fourCc == "ANIM" || fourCc == "ANMF") return true
      val padded = chunkSize + (chunkSize and 1)
      pos += 8 + padded
      if (pos <= 0 || pos > bytes.size) break
    }
    return false
  }

  private fun isPngBytes(bytes: ByteArray?): Boolean =
    bytes != null &&
      bytes.size >= 8 &&
      bytes[0] == 0x89.toByte() &&
      bytes[1] == 'P'.code.toByte() &&
      bytes[2] == 'N'.code.toByte() &&
      bytes[3] == 'G'.code.toByte()

  private fun isJpegBytes(bytes: ByteArray?): Boolean =
    bytes != null &&
      bytes.size >= 3 &&
      bytes[0] == 0xFF.toByte() &&
      bytes[1] == 0xD8.toByte() &&
      bytes[2] == 0xFF.toByte()

  fun detect(bytes: ByteArray): StickerAnimFormatInfo {
    return when {
      isGifBytes(bytes) -> {
        val w = if (bytes.size >= 10) readLe16(bytes, 6) else 0
        val h = if (bytes.size >= 10) readLe16(bytes, 8) else 0
        StickerAnimFormatInfo(
          format = StickerAnimFormat.GIF,
          isAnimated = true,
          widthPx = w,
          heightPx = h,
          sizeBytes = bytes.size,
        )
      }
      isWebpBytes(bytes) -> {
        val animated = isAnimatedWebpBytes(bytes)
        val (w, h) = parseWebpDimensions(bytes)
        StickerAnimFormatInfo(
          format = if (animated) StickerAnimFormat.ANIMATED_WEBP else StickerAnimFormat.STATIC_WEBP,
          isAnimated = animated,
          widthPx = w,
          heightPx = h,
          sizeBytes = bytes.size,
        )
      }
      isPngBytes(bytes) -> {
        val w = if (bytes.size >= 24) readBe32(bytes, 16) else 0
        val h = if (bytes.size >= 24) readBe32(bytes, 20) else 0
        StickerAnimFormatInfo(
          format = StickerAnimFormat.PNG,
          isAnimated = false,
          widthPx = w,
          heightPx = h,
          sizeBytes = bytes.size,
        )
      }
      isJpegBytes(bytes) -> StickerAnimFormatInfo(
        format = StickerAnimFormat.JPEG,
        isAnimated = false,
        sizeBytes = bytes.size,
      )
      else -> StickerAnimFormatInfo(
        format = StickerAnimFormat.UNKNOWN,
        isAnimated = false,
        sizeBytes = bytes.size,
      )
    }
  }

  private fun parseWebpDimensions(bytes: ByteArray): Pair<Int, Int> {
    var pos = 12
    while (pos + 8 <= bytes.size) {
      val fourCc = "${bytes[pos].toInt().toChar()}${bytes[pos + 1].toInt().toChar()}${bytes[pos + 2].toInt().toChar()}${bytes[pos + 3].toInt().toChar()}"
      val chunkSize = readLe32(bytes, pos + 4)
      if (fourCc == "VP8X" && pos + 18 <= bytes.size) {
        val w = 1 + readLe24(bytes, pos + 12)
        val h = 1 + readLe24(bytes, pos + 15)
        return w to h
      }
      if (fourCc == "VP8L" && pos + 13 <= bytes.size) {
        val bits = readLe32(bytes, pos + 9)
        val w = (bits and 0x3FFF) + 1
        val h = ((bits shr 14) and 0x3FFF) + 1
        return w to h
      }
      val padded = chunkSize + (chunkSize and 1)
      if (chunkSize < 0) break
      pos += 8 + padded
    }
    return 0 to 0
  }

  private fun readLe16(b: ByteArray, offset: Int): Int =
    (b[offset].toInt() and 0xFF) or ((b[offset + 1].toInt() and 0xFF) shl 8)

  private fun readLe24(b: ByteArray, offset: Int): Int =
    (b[offset].toInt() and 0xFF) or
      ((b[offset + 1].toInt() and 0xFF) shl 8) or
      ((b[offset + 2].toInt() and 0xFF) shl 16)

  private fun readLe32(b: ByteArray, offset: Int): Int =
    (b[offset].toInt() and 0xFF) or
      ((b[offset + 1].toInt() and 0xFF) shl 8) or
      ((b[offset + 2].toInt() and 0xFF) shl 16) or
      ((b[offset + 3].toInt() and 0xFF) shl 24)

  private fun readBe32(b: ByteArray, offset: Int): Int =
    ((b[offset].toInt() and 0xFF) shl 24) or
      ((b[offset + 1].toInt() and 0xFF) shl 16) or
      ((b[offset + 2].toInt() and 0xFF) shl 8) or
      (b[offset + 3].toInt() and 0xFF)

  suspend fun readAndValidateUri(
    context: Context,
    uri: Uri,
    maxBytes: Int = MAX_UPLOAD_BYTES,
  ): Result<Pair<ByteArray, StickerAnimFormatInfo>> = withContext(Dispatchers.IO) {
    runCatching {
      val out = ByteArrayOutputStream()
      val input = context.contentResolver.openInputStream(uri)
        ?: throw IllegalArgumentException("Не удалось открыть выбранный файл")
      input.use { stream ->
        val buf = ByteArray(16 * 1024)
        var total = 0
        while (true) {
          val n = stream.read(buf)
          if (n <= 0) break
          total += n
          if (total > maxBytes) {
            throw IllegalArgumentException("Файл слишком большой (макс. ${maxBytes / (1024 * 1024)} МБ)")
          }
          out.write(buf, 0, n)
        }
      }
      val bytes = out.toByteArray()
      val info = detect(bytes)
      if (info.format == StickerAnimFormat.UNKNOWN) {
        throw IllegalArgumentException("Поддерживаются только GIF, WebP, PNG и JPG")
      }
      bytes to info
    }
  }

  fun buildStickerItem(
    bytes: ByteArray,
    info: StickerAnimFormatInfo,
    label: String,
    emoji: String = if (info.isAnimated) "🎬" else "🖼️",
  ): CustomStickerItem {
    val cleanLabel = label.trim().ifBlank {
      if (info.isAnimated) "${info.format.shortLabel} стикер" else "Стикер"
    }.take(24)
    val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
    return CustomStickerItem(
      id = "anim_${System.currentTimeMillis()}_${(bytes.size xor cleanLabel.hashCode()).ushr(1) % 9999}",
      label = cleanLabel,
      emoji = emoji,
      inlineBase64 = "data:${info.format.mimeType};base64,$b64",
      isAnimated = info.isAnimated,
    )
  }
}

/**
 * Reusable Sticker Studio panel for picking animated GIF / WebP (or PNG) stickers
 * using the zero-permission Android SAF picker, showing a live animated preview card,
 * format metadata, and adding the sticker straight into a pack draft.
 */
@Composable
fun StickerAnimUploadPreviewPanel(
  onAddSticker: (CustomStickerItem) -> Unit,
  modifier: Modifier = Modifier,
  defaultLabel: String = "",
  compact: Boolean = false,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var isLoading by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }
  var pickedBytes by remember { mutableStateOf<ByteArray?>(null) }
  var pickedInfo by remember { mutableStateOf<StickerAnimFormatInfo?>(null) }
  var previewLabel by remember(defaultLabel) { mutableStateOf(defaultLabel) }
  var isPreviewPlaying by remember { mutableStateOf(true) }

  val openAnimLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      errorText = null
      isLoading = true
      scope.launch {
        StickerAnimFormatDetector.readAndValidateUri(context, uri)
          .onSuccess { (bytes, info) ->
            pickedBytes = bytes
            pickedInfo = info
            isPreviewPlaying = true
            if (previewLabel.isBlank()) {
              previewLabel = if (info.isAnimated) "${info.format.shortLabel} анимация" else info.format.shortLabel
            }
          }
          .onFailure { err ->
            errorText = err.localizedMessage ?: "Не удалось загрузить файл"
          }
        isLoading = false
      }
    }
  }

  Surface(
    shape = RoundedCornerShape(if (compact) 14.dp else 18.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
    modifier = modifier
      .fillMaxWidth()
      .border(
        width = 1.dp,
        color = NovaCyan.copy(alpha = 0.28f),
        shape = RoundedCornerShape(if (compact) 14.dp else 18.dp),
      )
      .testTag("studio_anim_upload_panel"),
  ) {
    Column(
      modifier = Modifier.padding(if (compact) 10.dp else 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Animation,
          contentDescription = null,
          tint = NovaCyan,
          modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Загрузка GIF и WebP стикеров",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Анимированные .gif, .webp и .png с живым предпросмотром",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      OutlinedButton(
        onClick = {
          openAnimLauncher.launch(arrayOf("image/gif", "image/webp", "image/png"))
        },
        enabled = !isLoading,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("studio_pick_anim_sticker_button"),
      ) {
        if (isLoading) {
          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Чтение файла...")
        } else {
          Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Выбрать GIF / WebP файл", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }

      if (!errorText.isNullOrBlank()) {
        Text(
          text = errorText!!,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.error,
          modifier = Modifier.testTag("studio_anim_error_text"),
        )
      }

      val bytes = pickedBytes
      val info = pickedInfo
      if (bytes != null && info != null) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("studio_anim_preview_card"),
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(88.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                  .border(1.5.dp, NovaCyan.copy(alpha = 0.65f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
              ) {
                if (isPreviewPlaying) {
                  AsyncImage(
                    model = remember(bytes, context) {
                      ImageRequest.Builder(context)
                        .data(bytes)
                        .crossfade(false)
                        .build()
                    },
                    imageLoader = remember(context) { NovaGifImageLoader.get(context) },
                    contentDescription = "Предпросмотр ${info.badgeLabel}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                } else {
                  val staticBmp = remember(bytes) {
                    runCatching {
                      android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    }.getOrNull()
                  }
                  if (staticBmp != null) {
                    AsyncImage(
                      model = staticBmp,
                      contentDescription = "Пауза предпросмотра",
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxSize(),
                    )
                  }
                }
                Surface(
                  color = Color.Black.copy(alpha = 0.65f),
                  shape = RoundedCornerShape(6.dp),
                  modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(4.dp),
                ) {
                  Text(
                    text = info.format.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = NovaCyan,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                  )
                }
              }

              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Surface(
                  color = if (info.isAnimated) NovaCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                  shape = RoundedCornerShape(8.dp),
                ) {
                  Text(
                    text = info.badgeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (info.isAnimated) NovaCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
                val dimText = if (info.widthPx > 0 && info.heightPx > 0) "${info.widthPx}×${info.heightPx} • " else ""
                Text(
                  text = "$dimText${info.formattedSize}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  if (info.isAnimated) {
                    IconButton(
                      onClick = { isPreviewPlaying = !isPreviewPlaying },
                      modifier = Modifier.testTag("studio_anim_preview_toggle_play"),
                    ) {
                      Icon(
                        imageVector = if (isPreviewPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPreviewPlaying) "Пауза" else "Воспроизвести",
                        tint = NovaCyan,
                      )
                    }
                  }
                  IconButton(
                    onClick = {
                      pickedBytes = null
                      pickedInfo = null
                      errorText = null
                    },
                    modifier = Modifier.testTag("studio_anim_clear_preview"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Close,
                      contentDescription = "Убрать предпросмотр",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }

            OutlinedTextField(
              value = previewLabel,
              onValueChange = { previewLabel = it.take(24) },
              label = { Text("Подпись стикера") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("studio_anim_label_input"),
            )

            Button(
              onClick = {
                val item = StickerAnimFormatDetector.buildStickerItem(
                  bytes = bytes,
                  info = info,
                  label = previewLabel,
                )
                onAddSticker(item)
                pickedBytes = null
                pickedInfo = null
                previewLabel = ""
              },
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("studio_anim_add_to_pack_button"),
            ) {
              Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Добавить в набор")
            }
          }
        }
      }
    }
  }
}

/**
 * Exports any Notechat sticker pack (custom, catalog, or cloud storage) into a portable
 * ZIP archive containing every sticker image plus `manifest.json`, and shares it via
 * Android FileProvider + ACTION_SEND.
 */
object StickerPackZipExporter {

  private fun sanitizeFileName(raw: String, fallback: String): String {
    val cleaned = raw.trim()
      .replace(Regex("[^a-zA-Z0-9а-яА-ЯёЁ_-]+"), "_")
      .trim('_')
      .take(40)
    return cleaned.ifBlank { fallback }
  }

  private fun zipOutputFile(context: Context, title: String, packId: String): File {
    val dir = File(context.cacheDir, "sticker_zips").apply { mkdirs() }
    val safeName = sanitizeFileName(title, sanitizeFileName(packId, "sticker_pack"))
    return File(dir, "${safeName}.zip")
  }

  private fun renderEmojiStickerPng(
    emoji: String,
    label: String,
    startHex: Long,
    endHex: Long,
    sizePx: Int = 256,
  ): ByteArray {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val rect = RectF(8f, 8f, sizePx - 8f, sizePx - 8f)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(
        0f,
        0f,
        sizePx.toFloat(),
        sizePx.toFloat(),
        startHex.toInt(),
        endHex.toInt(),
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawRoundRect(rect, sizePx * 0.22f, sizePx * 0.22f, bgPaint)

    val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      textAlign = Paint.Align.CENTER
      textSize = sizePx * 0.44f
    }
    val emojiY = sizePx * 0.56f
    canvas.drawText(emoji.ifBlank { "✨" }, sizePx / 2f, emojiY, emojiPaint)

    if (label.isNotBlank()) {
      val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = sizePx * 0.095f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      canvas.drawText(label.take(18), sizePx / 2f, sizePx * 0.84f, labelPaint)
    }

    return ByteArrayOutputStream().use { baos ->
      bmp.compress(Bitmap.CompressFormat.PNG, 95, baos)
      bmp.recycle()
      baos.toByteArray()
    }
  }

  private fun downloadUrlBytes(urlString: String): ByteArray? = runCatching {
    if (!urlString.startsWith("https://", ignoreCase = true) && !urlString.startsWith("http://", ignoreCase = true)) {
      return null
    }
    val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
      connectTimeout = 6_000
      readTimeout = 8_000
      instanceFollowRedirects = true
    }
    try {
      if (conn.responseCode in 200..299) {
        conn.inputStream.use { it.readBytes() }.takeIf { it.isNotEmpty() && it.size <= 8 * 1024 * 1024 }
      } else {
        null
      }
    } finally {
      conn.disconnect()
    }
  }.getOrNull()

  suspend fun exportCustomPackToZipFile(
    context: Context,
    pack: CustomStickerPack,
    tags: List<String> = emptyList(),
  ): File = withContext(Dispatchers.IO) {
    val outFile = zipOutputFile(context, pack.title, pack.id)
    val manifestEntries = JSONArray()
    ZipOutputStream(FileOutputStream(outFile)).use { zos ->
      pack.stickers.forEachIndexed { idx, stk ->
        val rawBytes: ByteArray = when {
          stk.inlineBase64.isNotBlank() -> {
            runCatching {
              val clean = stk.inlineBase64.substringAfter("base64,", stk.inlineBase64)
              Base64.decode(clean, Base64.DEFAULT)
            }.getOrNull()
          }
          stk.imageUrl.isNotBlank() -> downloadUrlBytes(stk.imageUrl)
          else -> null
        } ?: renderEmojiStickerPng(
          emoji = stk.emoji,
          label = stk.label,
          startHex = stk.startHex,
          endHex = stk.endHex,
        )

        val isLottie = StickerLottieValidator.isLottieInlineBase64(stk.inlineBase64) ||
          StickerLottieValidator.isLottieJsonBytes(rawBytes)
        val fmt = StickerAnimFormatDetector.detect(rawBytes)
        val ext = when {
          isLottie -> "json"
          fmt.format == StickerAnimFormat.UNKNOWN -> "png"
          else -> fmt.format.extension
        }
        val formatLabel = if (isLottie) "LOTTIE" else fmt.format.shortLabel
        val safeLabel = sanitizeFileName(stk.label, "sticker")
        val fileName = String.format(Locale.US, "stickers/%02d_%s.%s", idx + 1, safeLabel, ext)

        zos.putNextEntry(ZipEntry(fileName))
        zos.write(rawBytes)
        zos.closeEntry()

        manifestEntries.put(
          JSONObject().apply {
            put("id", stk.id)
            put("file", fileName)
            put("label", stk.label)
            put("emoji", stk.emoji)
            put("isAnimated", isLottie || stk.isAnimated || fmt.isAnimated)
            put("format", formatLabel)
          },
        )
      }

      val manifest = JSONObject().apply {
        put("format", "notechat_sticker_pack_zip_v1")
        put("kind", "CUSTOM")
        put("id", pack.id)
        put("title", pack.title)
        put("badgeEmoji", pack.badgeEmoji)
        if (pack.category.isNotBlank()) put("category", pack.category)
        put("tags", JSONArray(tags))
        put("stickerCount", manifestEntries.length())
        put("exportedAtMs", System.currentTimeMillis())
        put("stickers", manifestEntries)
      }
      zos.putNextEntry(ZipEntry("manifest.json"))
      zos.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
      zos.closeEntry()
    }
    outFile
  }

  suspend fun exportCatalogPackToZipFile(
    context: Context,
    pack: StickerPackCatalogItem,
    stickers: List<NovaSticker>,
    tags: List<String> = emptyList(),
  ): File = withContext(Dispatchers.IO) {
    val outFile = zipOutputFile(context, pack.titleRu, pack.id)
    val manifestEntries = JSONArray()
    ZipOutputStream(FileOutputStream(outFile)).use { zos ->
      stickers.forEachIndexed { idx, stk ->
        val png = renderEmojiStickerPng(
          emoji = stk.emoji,
          label = stk.captionRu,
          startHex = stk.startColor,
          endHex = stk.endColor,
        )
        val safeLabel = sanitizeFileName(stk.captionRu, "sticker")
        val fileName = String.format(Locale.US, "stickers/%02d_%s.png", idx + 1, safeLabel)
        zos.putNextEntry(ZipEntry(fileName))
        zos.write(png)
        zos.closeEntry()

        manifestEntries.put(
          JSONObject().apply {
            put("id", stk.id)
            put("file", fileName)
            put("label", stk.captionRu)
            put("emoji", stk.emoji)
            put("isAnimated", false)
            put("format", "PNG")
          },
        )
      }

      val manifest = JSONObject().apply {
        put("format", "notechat_sticker_pack_zip_v1")
        put("kind", "CATALOG")
        put("id", pack.id)
        put("title", pack.titleRu)
        put("badgeEmoji", pack.badgeEmoji)
        put("description", pack.descriptionRu)
        put("tags", JSONArray(tags))
        put("stickerCount", manifestEntries.length())
        put("exportedAtMs", System.currentTimeMillis())
        put("stickers", manifestEntries)
      }
      zos.putNextEntry(ZipEntry("manifest.json"))
      zos.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
      zos.closeEntry()
    }
    outFile
  }

  suspend fun exportStoragePackToZipFile(
    context: Context,
    pack: StorageStickerPack,
    tags: List<String> = emptyList(),
  ): File = withContext(Dispatchers.IO) {
    val outFile = zipOutputFile(context, pack.title, pack.id)
    val manifestEntries = JSONArray()
    ZipOutputStream(FileOutputStream(outFile)).use { zos ->
      pack.stickers.forEachIndexed { idx, stk ->
        val rawBytes = downloadUrlBytes(stk.imageUrl)
          ?: renderEmojiStickerPng(
            emoji = pack.badgeEmoji,
            label = stk.label,
            startHex = 0xFF06B6D4L,
            endHex = 0xFF2563EBL,
          )
        val fmt = StickerAnimFormatDetector.detect(rawBytes)
        val ext = if (fmt.format == StickerAnimFormat.UNKNOWN) "png" else fmt.format.extension
        val safeLabel = sanitizeFileName(stk.label, "sticker")
        val fileName = String.format(Locale.US, "stickers/%02d_%s.%s", idx + 1, safeLabel, ext)
        zos.putNextEntry(ZipEntry(fileName))
        zos.write(rawBytes)
        zos.closeEntry()

        manifestEntries.put(
          JSONObject().apply {
            put("id", stk.id)
            put("file", fileName)
            put("label", stk.label)
            put("isAnimated", fmt.isAnimated)
            put("format", fmt.format.shortLabel)
          },
        )
      }

      val manifest = JSONObject().apply {
        put("format", "notechat_sticker_pack_zip_v1")
        put("kind", "CLOUD")
        put("id", pack.id)
        put("title", pack.title)
        put("badgeEmoji", pack.badgeEmoji)
        put("description", pack.description)
        put("tags", JSONArray(tags))
        put("stickerCount", manifestEntries.length())
        put("exportedAtMs", System.currentTimeMillis())
        put("stickers", manifestEntries)
      }
      zos.putNextEntry(ZipEntry("manifest.json"))
      zos.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
      zos.closeEntry()
    }
    outFile
  }

  fun shareZipFile(context: Context, zipFile: File, packTitle: String): Boolean = runCatching {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", zipFile)
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "application/zip"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, "Стикерпак Notechat: $packTitle")
      putExtra(Intent.EXTRA_TEXT, "ZIP-архив стикерпака «$packTitle» со всеми изображениями и manifest.json.")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(intent, "Экспортировать стикерпак (ZIP)").apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
    true
  }.getOrDefault(false)
}
