package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomStickerItem
import com.example.ui.theme.NovaCyan
import java.io.ByteArrayOutputStream
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class NeonBorderPreset(val labelRu: String, val colorArgb: Long) {
  NONE("Без рамки", 0L),
  CYAN("Циан", 0xFF06B6D4L),
  MAGENTA("Неон розовый", 0xFFEC4899L),
  VIOLET("Фиолет", 0xFF8B5CF6L),
  EMERALD("Изумруд", 0xFF10B981L),
  GOLD("Золото", 0xFFF59E0BL),
  CORAL("Коралл", 0xFFF43F5EL),
}

enum class GradientOverlayPreset(
  val labelRu: String,
  val startArgb: Long,
  val endArgb: Long,
) {
  NONE("Нет", 0L, 0L),
  AURORA("Аврора", 0xFF06B6D4L, 0xFF8B5CF6L),
  SUNSET("Закат", 0xFFF97316L, 0xFFEC4899L),
  CYBER("Кибер", 0xFF2563EBL, 0xFF00E5FFL),
  TOXIC("Лайм", 0xFF10B981L, 0xFFFACC15L),
  FIRE("Огонь", 0xFFEF4444L, 0xFFF59E0BL),
}

@Immutable
data class StickerBatchConfig(
  val filter: PhotoFilterPreset = PhotoFilterPreset.ORIGINAL,
  val neonBorder: NeonBorderPreset = NeonBorderPreset.NONE,
  val borderWidthPx: Float = 10f,
  val gradientOverlay: GradientOverlayPreset = GradientOverlayPreset.NONE,
  val overlayAlpha: Float = 0.28f,
  val roundedCorners: Boolean = true,
) {
  val hasAnyEffect: Boolean
    get() = filter != PhotoFilterPreset.ORIGINAL ||
      neonBorder != NeonBorderPreset.NONE ||
      gradientOverlay != GradientOverlayPreset.NONE
}

object StickerBatchProcessor {
  const val STICKER_RENDER_SIZE = 256

  fun isGifBytes(bytes: ByteArray): Boolean =
    bytes.size >= 6 &&
      bytes[0] == 'G'.code.toByte() &&
      bytes[1] == 'I'.code.toByte() &&
      bytes[2] == 'F'.code.toByte() &&
      bytes[3] == '8'.code.toByte() &&
      (bytes[4] == '7'.code.toByte() || bytes[4] == '9'.code.toByte()) &&
      bytes[5] == 'a'.code.toByte()

  fun decodeBitmapFromBase64(inlineBase64: String): Bitmap? {
    if (inlineBase64.isBlank()) return null
    return runCatching {
      val clean = inlineBase64.substringAfter("base64,", inlineBase64)
      val bytes = Base64.decode(clean, Base64.DEFAULT)
      if (isGifBytes(bytes)) return@runCatching null
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
  }

  fun encodeBitmapToStickerBase64(bitmap: Bitmap, usePng: Boolean = true): String {
    val out = ByteArrayOutputStream()
    if (usePng) {
      bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
      val pngBytes = out.toByteArray()
      if (pngBytes.size <= 190_000) {
        return Base64.encodeToString(pngBytes, Base64.NO_WRAP)
      }
      out.reset()
    }
    var quality = 86
    var compressed: ByteArray
    do {
      out.reset()
      bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
      compressed = out.toByteArray()
      quality -= 10
    } while (compressed.size > 160_000 && quality >= 40)
    return Base64.encodeToString(compressed, Base64.NO_WRAP)
  }

  fun renderEmojiStickerToBitmap(
    item: CustomStickerItem,
    sizePx: Int = STICKER_RENDER_SIZE,
  ): Bitmap {
    val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(
        0f,
        0f,
        sizePx.toFloat(),
        sizePx.toFloat(),
        item.startHex.toInt(),
        item.endHex.toInt(),
        Shader.TileMode.CLAMP,
      )
    }
    val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
    canvas.drawRoundRect(rect, sizePx * 0.22f, sizePx * 0.22f, bgPaint)

    val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      textAlign = Paint.Align.CENTER
      textSize = sizePx * 0.44f
      color = android.graphics.Color.WHITE
    }
    val emojiY = sizePx * 0.50f - (emojiPaint.descent() + emojiPaint.ascent()) / 2f
    canvas.drawText(item.emoji.ifBlank { "✨" }, sizePx / 2f, emojiY, emojiPaint)

    if (item.label.isNotBlank()) {
      val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = sizePx * 0.11f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        color = android.graphics.Color.WHITE
      }
      val pillW = (labelPaint.measureText(item.label.take(16)) + 28f).coerceAtMost(sizePx * 0.88f)
      val pillTop = sizePx * 0.74f
      val pillBottom = sizePx * 0.90f
      val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(125, 10, 14, 24)
      }
      canvas.drawRoundRect(
        RectF((sizePx - pillW) / 2f, pillTop, (sizePx + pillW) / 2f, pillBottom),
        18f,
        18f,
        pillPaint,
      )
      val textY = (pillTop + pillBottom) / 2f - (labelPaint.descent() + labelPaint.ascent()) / 2f
      canvas.drawText(item.label.take(16), sizePx / 2f, textY, labelPaint)
    }
    return out
  }

  fun processBitmap(
    source: Bitmap,
    config: StickerBatchConfig,
    targetSizePx: Int = STICKER_RENDER_SIZE,
  ): Bitmap {
    val size = targetSizePx.coerceIn(64, 512)
    val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    val borderPad = if (config.neonBorder != NeonBorderPreset.NONE) {
      config.borderWidthPx.coerceIn(3f, 22f)
    } else {
      0f
    }
    val innerRect = RectF(
      borderPad,
      borderPad,
      size - borderPad,
      size - borderPad,
    )
    val radius = if (config.roundedCorners) size * 0.20f else 8f

    canvas.save()
    val clipPath = Path().apply {
      addRoundRect(innerRect, radius, radius, Path.Direction.CW)
    }
    canvas.clipPath(clipPath)

    // Center-crop source bitmap into innerRect
    val srcSide = min(source.width, source.height).coerceAtLeast(1)
    val srcLeft = ((source.width - srcSide) / 2).coerceAtLeast(0)
    val srcTop = ((source.height - srcSide) / 2).coerceAtLeast(0)
    val srcRect = Rect(srcLeft, srcTop, srcLeft + srcSide, srcTop + srcSide)

    val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    if (config.filter != PhotoFilterPreset.ORIGINAL) {
      val matrix = ColorMatrix(PhotoEditorEngine.colorMatrixValues(config.filter))
      bitmapPaint.colorFilter = ColorMatrixColorFilter(matrix)
    }
    canvas.drawBitmap(source, srcRect, innerRect, bitmapPaint)

    // Gradient overlay
    if (config.gradientOverlay != GradientOverlayPreset.NONE && config.overlayAlpha > 0.01f) {
      val alphaInt = (config.overlayAlpha.coerceIn(0.05f, 0.85f) * 255f).roundToInt()
      val start = (config.gradientOverlay.startArgb.toInt() and 0x00FFFFFF) or (alphaInt shl 24)
      val end = (config.gradientOverlay.endArgb.toInt() and 0x00FFFFFF) or (alphaInt shl 24)
      val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
          innerRect.left,
          innerRect.top,
          innerRect.right,
          innerRect.bottom,
          start,
          end,
          Shader.TileMode.CLAMP,
        )
      }
      canvas.drawRect(innerRect, overlayPaint)
    }
    canvas.restore()

    // Glowing multi-pass neon border
    if (config.neonBorder != NeonBorderPreset.NONE) {
      val baseColor = config.neonBorder.colorArgb.toInt() and 0x00FFFFFF
      val strokeW = config.borderWidthPx.coerceIn(3f, 22f)
      val outerGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokeW * 1.45f
        color = baseColor or (0x4D shl 24)
      }
      val midGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokeW * 0.95f
        color = baseColor or (0xB8 shl 24)
      }
      val coreLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = (strokeW * 0.42f).coerceAtLeast(2f)
        color = android.graphics.Color.WHITE
      }
      canvas.drawRoundRect(innerRect, radius, radius, outerGlow)
      canvas.drawRoundRect(innerRect, radius, radius, midGlow)
      canvas.drawRoundRect(innerRect, radius, radius, coreLine)
    }

    return result
  }

  suspend fun processStickerItem(
    item: CustomStickerItem,
    config: StickerBatchConfig,
  ): CustomStickerItem = withContext(Dispatchers.Default) {
    // Preserve animated GIF frames; apply border/metadata non-destructively
    if (item.isAnimated) {
      return@withContext item.copy(
        neonBorderHex = config.neonBorder.colorArgb,
        filterName = if (config.filter == PhotoFilterPreset.ORIGINAL) "" else config.filter.name,
        overlayStartHex = config.gradientOverlay.startArgb,
        overlayEndHex = config.gradientOverlay.endArgb,
        overlayAlpha = if (config.gradientOverlay == GradientOverlayPreset.NONE) 0f else config.overlayAlpha,
      )
    }

    val sourceBitmap = decodeBitmapFromBase64(item.inlineBase64)
      ?: renderEmojiStickerToBitmap(item, STICKER_RENDER_SIZE)
    val processed = processBitmap(sourceBitmap, config, STICKER_RENDER_SIZE)
    val encoded = encodeBitmapToStickerBase64(processed, usePng = true)
    if (processed !== sourceBitmap && !sourceBitmap.isRecycled) {
      runCatching { sourceBitmap.recycle() }
    }
    if (!processed.isRecycled) {
      runCatching { processed.recycle() }
    }
    item.copy(
      imageUrl = "",
      inlineBase64 = encoded,
      neonBorderHex = config.neonBorder.colorArgb,
      filterName = if (config.filter == PhotoFilterPreset.ORIGINAL) "" else config.filter.name,
      overlayStartHex = config.gradientOverlay.startArgb,
      overlayEndHex = config.gradientOverlay.endArgb,
      overlayAlpha = if (config.gradientOverlay == GradientOverlayPreset.NONE) 0f else config.overlayAlpha,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StickerBatchProcessingPanel(
  queueSize: Int,
  selectedCount: Int,
  config: StickerBatchConfig,
  isProcessing: Boolean,
  progressFraction: Float,
  onConfigChange: (StickerBatchConfig) -> Unit,
  onSelectAll: () -> Unit,
  onClearSelection: () -> Unit,
  onApplyToSelected: () -> Unit,
  onApplyToAll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
    shape = RoundedCornerShape(16.dp),
    modifier = modifier
      .fillMaxWidth()
      .testTag("sticker_batch_panel"),
  ) {
    Column(
      modifier = Modifier.padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Filled.AutoFixHigh,
          contentDescription = null,
          tint = NovaCyan,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Пакетная обработка",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
        )
        NovaGlassStatusPill(
          text = "$selectedCount / $queueSize",
          accentColor = if (selectedCount > 0) NovaCyan else MaterialTheme.colorScheme.outline,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        TextButton(
          onClick = onSelectAll,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("sticker_batch_select_all"),
        ) {
          Icon(Icons.Filled.SelectAll, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Выбрать все")
        }
        TextButton(
          onClick = onClearSelection,
          enabled = selectedCount > 0,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("sticker_batch_clear_selection"),
        ) {
          Icon(Icons.Filled.ClearAll, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Снять")
        }
      }

      Text(
        text = "Фильтр цвета",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        PhotoFilterPreset.entries.forEach { preset ->
          FilterChip(
            selected = config.filter == preset,
            onClick = { onConfigChange(config.copy(filter = preset)) },
            label = { Text(preset.labelRu) },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("sticker_batch_filter_${preset.name}"),
          )
        }
      }

      Text(
        text = "Неоновая рамка",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        NeonBorderPreset.entries.forEach { border ->
          FilterChip(
            selected = config.neonBorder == border,
            onClick = { onConfigChange(config.copy(neonBorder = border)) },
            label = { Text(border.labelRu) },
            leadingIcon = if (border != NeonBorderPreset.NONE) {
              {
                Box(
                  modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(Color(border.colorArgb))
                    .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                )
              }
            } else {
              null
            },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("sticker_batch_border_${border.name}"),
          )
        }
      }

      if (config.neonBorder != NeonBorderPreset.NONE) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "Толщина: ${config.borderWidthPx.roundToInt()} px",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.width(104.dp),
          )
          Slider(
            value = config.borderWidthPx,
            onValueChange = { onConfigChange(config.copy(borderWidthPx = it)) },
            valueRange = 4f..20f,
            modifier = Modifier.weight(1f),
          )
        }
      }

      Text(
        text = "Градиентное наложение",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        GradientOverlayPreset.entries.forEach { ov ->
          FilterChip(
            selected = config.gradientOverlay == ov,
            onClick = { onConfigChange(config.copy(gradientOverlay = ov)) },
            label = { Text(ov.labelRu) },
            leadingIcon = if (ov != GradientOverlayPreset.NONE) {
              {
                Box(
                  modifier = Modifier
                    .size(12.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Brush.linearGradient(listOf(Color(ov.startArgb), Color(ov.endArgb)))),
                )
              }
            } else {
              null
            },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("sticker_batch_overlay_${ov.name}"),
          )
        }
      }

      if (config.gradientOverlay != GradientOverlayPreset.NONE) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "Прозрачность: ${(config.overlayAlpha * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.width(126.dp),
          )
          Slider(
            value = config.overlayAlpha,
            onValueChange = { onConfigChange(config.copy(overlayAlpha = it)) },
            valueRange = 0.08f..0.65f,
            modifier = Modifier.weight(1f),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Скруглённые углы стикера",
          style = MaterialTheme.typography.labelMedium,
        )
        Switch(
          checked = config.roundedCorners,
          onCheckedChange = { onConfigChange(config.copy(roundedCorners = it)) },
          modifier = Modifier.testTag("sticker_batch_rounded_switch"),
        )
      }

      if (isProcessing) {
        LinearProgressIndicator(
          progress = { progressFraction.coerceIn(0f, 1f) },
          modifier = Modifier.fillMaxWidth(),
        )
      }

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Button(
          onClick = onApplyToSelected,
          enabled = !isProcessing && selectedCount > 0,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("sticker_batch_apply_selected"),
        ) {
          if (isProcessing) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
          } else {
            Icon(Icons.Filled.CheckBox, contentDescription = null, modifier = Modifier.size(16.dp))
          }
          Spacer(modifier = Modifier.width(6.dp))
          Text("К выбранным ($selectedCount)", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
          onClick = onApplyToAll,
          enabled = !isProcessing && queueSize > 0,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("sticker_batch_apply_all"),
        ) {
          Text("Ко всем ($queueSize)", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }
  }
}
