package com.example.ui.components

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.data.model.CustomStickerItem
import com.example.ui.theme.NovaCyan
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

const val LOTTIE_DATA_URI_PREFIX = "data:application/lottie+json;base64,"

@Immutable
data class LottieStickerMetadata(
  val name: String = "",
  val widthPx: Int = 512,
  val heightPx: Int = 512,
  val fps: Float = 30f,
  val durationSec: Float = 1f,
  val layersCount: Int = 0,
  val sizeBytes: Int = 0,
) {
  val formattedSize: String
    get() = when {
      sizeBytes >= 1024 -> "${(sizeBytes / 1024).coerceAtLeast(1)} КБ"
      else -> "$sizeBytes Б"
    }

  val formattedDuration: String
    get() = String.format(Locale.US, "%.1f с", durationSec.coerceAtLeast(0.1f))
}

object StickerLottieValidator {
  const val MAX_LOTTIE_BYTES = 2 * 1024 * 1024

  fun isLottieInlineBase64(raw: String?): Boolean {
    if (raw.isNullOrBlank()) return false
    if (raw.startsWith(LOTTIE_DATA_URI_PREFIX, ignoreCase = true)) return true
    val clean = raw.substringAfter("base64,", raw).trim()
    if (!clean.startsWith("ey") && !clean.startsWith("ew")) return false // JSON objects start with '{' -> "ey" in Base64
    return runCatching {
      val bytes = Base64.decode(clean, Base64.DEFAULT)
      isLottieJsonBytes(bytes)
    }.getOrDefault(false)
  }

  fun decodeLottieJson(inlineBase64: String?): String? {
    if (inlineBase64.isNullOrBlank()) return null
    val clean = inlineBase64.substringAfter("base64,", inlineBase64).trim()
    return runCatching {
      val bytes = Base64.decode(clean, Base64.DEFAULT)
      val text = String(bytes, Charsets.UTF_8).trim()
      text.takeIf { parseMetadata(it) != null }
    }.getOrNull()
  }

  fun isLottieJsonBytes(bytes: ByteArray?): Boolean {
    if (bytes == null || bytes.size < 20 || bytes.size > MAX_LOTTIE_BYTES) return false
    val text = runCatching { String(bytes, Charsets.UTF_8) }.getOrNull() ?: return false
    return parseMetadata(text) != null
  }

  fun parseMetadata(rawJson: String): LottieStickerMetadata? {
    val trimmed = rawJson.trim()
    if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return null
    val bytesLen = trimmed.toByteArray(Charsets.UTF_8).size
    if (bytesLen > MAX_LOTTIE_BYTES) return null
    return runCatching {
      val obj = JSONObject(trimmed)
      val layers = obj.optJSONArray("layers") ?: return null
      val hasVersion = obj.has("v") && obj.optString("v").isNotBlank()
      val fr = obj.optDouble("fr", Double.NaN)
      val ip = obj.optDouble("ip", Double.NaN)
      val op = obj.optDouble("op", Double.NaN)
      if (!hasVersion || !fr.isFinite() || fr <= 0.0 || !ip.isFinite() || !op.isFinite() || op <= ip) {
        return null
      }
      val w = obj.optInt("w", 512).coerceAtLeast(1)
      val h = obj.optInt("h", 512).coerceAtLeast(1)
      val duration = ((op - ip) / fr).toFloat().coerceAtLeast(0.1f)
      LottieStickerMetadata(
        name = obj.optString("nm", "").trim().take(24),
        widthPx = w,
        heightPx = h,
        fps = fr.toFloat(),
        durationSec = duration,
        layersCount = layers.length(),
        sizeBytes = bytesLen,
      )
    }.getOrNull()
  }

  suspend fun readAndValidateUri(
    context: Context,
    uri: Uri,
  ): Result<Pair<String, LottieStickerMetadata>> = withContext(Dispatchers.IO) {
    runCatching {
      val out = ByteArrayOutputStream()
      val stream = context.contentResolver.openInputStream(uri)
        ?: throw IllegalArgumentException("Не удалось открыть файл Lottie (.json)")
      stream.use { input ->
        val buf = ByteArray(16 * 1024)
        var total = 0
        while (true) {
          val n = input.read(buf)
          if (n <= 0) break
          total += n
          if (total > MAX_LOTTIE_BYTES) {
            throw IllegalArgumentException("Lottie-файл слишком большой (макс. 2 МБ)")
          }
          out.write(buf, 0, n)
        }
      }
      val json = String(out.toByteArray(), Charsets.UTF_8)
      val meta = parseMetadata(json)
        ?: throw IllegalArgumentException("Файл не является корректной Lottie-анимацией (.json)")
      json to meta
    }
  }

  fun buildStickerItem(
    rawJson: String,
    meta: LottieStickerMetadata,
    label: String,
    emoji: String = "✨",
  ): CustomStickerItem {
    val cleanLabel = label.trim().ifBlank { meta.name.ifBlank { "Lottie" } }.take(24)
    val b64 = Base64.encodeToString(rawJson.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    return CustomStickerItem(
      id = "lottie_${System.currentTimeMillis()}_${(rawJson.length xor cleanLabel.hashCode()).ushr(1) % 9999}",
      label = cleanLabel,
      emoji = emoji,
      inlineBase64 = "$LOTTIE_DATA_URI_PREFIX$b64",
      isAnimated = true,
    )
  }
}

@Composable
fun NovaLottieStickerArtwork(
  rawJson: String,
  label: String,
  size: Dp = 132.dp,
  isPlaying: Boolean = true,
  speed: Float = 1f,
  showBadge: Boolean = true,
  neonBorderHex: Long = 0L,
  frameless: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val enableAnimated = com.example.performance.LocalNovaPerf.current.allowInfiniteUiAnimations
  val compositionResult = rememberLottieComposition(
    spec = LottieCompositionSpec.JsonString(rawJson),
    cacheKey = "lottie_${rawJson.hashCode()}",
  )
  val borderMod = if (neonBorderHex != 0L && !frameless) {
    Modifier.border(2.dp, Color(neonBorderHex), RoundedCornerShape(22.dp))
  } else {
    Modifier
  }

  Box(
    modifier = modifier
      .size(size)
      .then(
        if (frameless) {
          Modifier
        } else {
          Modifier
            .clip(RoundedCornerShape(22.dp))
            .then(borderMod)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        },
      ),
    contentAlignment = Alignment.Center,
  ) {
    val comp = compositionResult.value
    if (comp != null) {
      LottieAnimation(
        composition = comp,
        isPlaying = isPlaying && enableAnimated,
        iterations = LottieConstants.IterateForever,
        speed = speed,
        contentScale = ContentScale.Fit,
        modifier = Modifier
          .fillMaxSize()
          .padding(4.dp),
      )
    } else if (compositionResult.isFailure) {
      Text("JSON", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
    } else {
      CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = NovaCyan)
    }

    if (showBadge) {
      Surface(
        color = Color.Black.copy(alpha = 0.65f),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(4.dp),
      ) {
        Text(
          text = "LOTTIE",
          style = MaterialTheme.typography.labelSmall,
          fontSize = 8.sp,
          fontWeight = FontWeight.Bold,
          color = NovaCyan,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
        )
      }
    }
  }
}

private val LOTTIE_SPEED_OPTIONS = listOf(0.5f, 1.0f, 1.5f, 2.0f)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StickerLottieImportPreviewPanel(
  onAddSticker: (CustomStickerItem) -> Unit,
  modifier: Modifier = Modifier,
  defaultLabel: String = "",
  compact: Boolean = false,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var isLoading by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }
  var lottieJson by remember { mutableStateOf<String?>(null) }
  var lottieMeta by remember { mutableStateOf<LottieStickerMetadata?>(null) }
  var previewLabel by remember(defaultLabel) { mutableStateOf(defaultLabel) }
  var isPlaying by remember { mutableStateOf(true) }
  var speed by remember { mutableFloatStateOf(1.0f) }
  var showPasteDialog by remember { mutableStateOf(false) }
  var pasteInput by remember { mutableStateOf("") }

  val openLottieLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      errorText = null
      isLoading = true
      scope.launch {
        StickerLottieValidator.readAndValidateUri(context, uri)
          .onSuccess { (json, meta) ->
            lottieJson = json
            lottieMeta = meta
            isPlaying = true
            speed = 1.0f
            if (previewLabel.isBlank()) {
              previewLabel = meta.name.ifBlank { "Lottie анимация" }
            }
          }
          .onFailure { err ->
            errorText = err.localizedMessage ?: "Не удалось прочитать Lottie JSON"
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
        color = NovaCyan.copy(alpha = 0.30f),
        shape = RoundedCornerShape(if (compact) 14.dp else 18.dp),
      )
      .testTag("studio_lottie_import_panel"),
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
            text = "Векторные Lottie-анимации (.json)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Импорт .json файлов с плавным предпросмотром и скоростью",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = { openLottieLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
          enabled = !isLoading,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("studio_pick_lottie_button"),
        ) {
          if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
          } else {
            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Выбрать .json", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
        OutlinedButton(
          onClick = {
            errorText = null
            showPasteDialog = true
          },
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("studio_paste_lottie_button"),
        ) {
          Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("JSON")
        }
      }

      if (!errorText.isNullOrBlank()) {
        Text(
          text = errorText!!,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.error,
          modifier = Modifier.testTag("studio_lottie_error_text"),
        )
      }

      val activeJson = lottieJson
      val meta = lottieMeta
      if (activeJson != null && meta != null) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("studio_lottie_preview_card"),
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
              NovaLottieStickerArtwork(
                rawJson = activeJson,
                label = previewLabel,
                size = 92.dp,
                isPlaying = isPlaying,
                speed = speed,
                showBadge = true,
                neonBorderHex = 0xFF06B6D4L,
              )

              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Surface(
                  color = NovaCyan.copy(alpha = 0.16f),
                  shape = RoundedCornerShape(8.dp),
                ) {
                  Text(
                    text = "Lottie • Вектор",
                    style = MaterialTheme.typography.labelSmall,
                    color = NovaCyan,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
                Text(
                  text = "${meta.widthPx}×${meta.heightPx} • ${meta.fps.toInt()} FPS • ${meta.formattedDuration}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "Слоёв: ${meta.layersCount} • ${meta.formattedSize}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                  IconButton(
                    onClick = { isPlaying = !isPlaying },
                    modifier = Modifier.testTag("studio_lottie_toggle_play"),
                  ) {
                    Icon(
                      imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                      contentDescription = if (isPlaying) "Пауза" else "Воспроизвести",
                      tint = NovaCyan,
                    )
                  }
                  IconButton(
                    onClick = {
                      lottieJson = null
                      lottieMeta = null
                      errorText = null
                    },
                    modifier = Modifier.testTag("studio_lottie_clear_preview"),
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

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              LOTTIE_SPEED_OPTIONS.forEach { option ->
                FilterChip(
                  selected = speed == option,
                  onClick = { speed = option },
                  label = {
                    Text(
                      if (option == option.toInt().toFloat()) "${option.toInt()}×"
                      else "${option}×",
                    )
                  },
                  modifier = Modifier.testTag("studio_lottie_speed_$option"),
                )
              }
            }

            OutlinedTextField(
              value = previewLabel,
              onValueChange = { previewLabel = it.take(24) },
              label = { Text("Подпись стикера") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("studio_lottie_label_input"),
            )

            Button(
              onClick = {
                val item = StickerLottieValidator.buildStickerItem(
                  rawJson = activeJson,
                  meta = meta,
                  label = previewLabel,
                )
                onAddSticker(item)
                lottieJson = null
                lottieMeta = null
                previewLabel = ""
              },
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("studio_lottie_add_to_pack_button"),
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

  if (showPasteDialog) {
    AlertDialog(
      onDismissRequest = { showPasteDialog = false },
      title = { Text("Вставить Lottie JSON") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Вставьте содержимое векторного .json файла Lottie (поддерживается до 2 МБ).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = pasteInput,
            onValueChange = { pasteInput = it },
            label = { Text("Lottie JSON") },
            maxLines = 6,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("studio_lottie_paste_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val meta = StickerLottieValidator.parseMetadata(pasteInput)
            if (meta != null) {
              lottieJson = pasteInput.trim()
              lottieMeta = meta
              isPlaying = true
              if (previewLabel.isBlank()) {
                previewLabel = meta.name.ifBlank { "Lottie анимация" }
              }
              pasteInput = ""
              showPasteDialog = false
              errorText = null
            } else {
              errorText = "Вставленный JSON не является корректной Lottie-анимацией"
              showPasteDialog = false
            }
          },
          enabled = pasteInput.isNotBlank(),
          modifier = Modifier.testTag("studio_lottie_paste_confirm"),
        ) {
          Text("Предпросмотр")
        }
      },
      dismissButton = {
        TextButton(onClick = { showPasteDialog = false }) {
          Text("Отмена")
        }
      },
    )
  }
}
