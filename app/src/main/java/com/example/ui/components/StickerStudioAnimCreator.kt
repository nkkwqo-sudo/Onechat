package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.model.CustomStickerItem
import com.example.performance.LocalNovaPerf
import com.example.ui.theme.NovaCyan
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class AnimStickerFrame(
  val id: String,
  val label: String,
  val bitmap: Bitmap,
)

enum class GifTextAnimEffect(val labelRu: String) {
  STATIC("Статика"),
  BOUNCE("Прыжок"),
  WAVE("Волна"),
  GLOW_PULSE("Пульс"),
  TYPEWRITER("Печать"),
  SLIDE_IN("Выезд"),
  RAINBOW("Радуга"),
}

enum class GifTextPosition(val labelRu: String) {
  TOP("Сверху"),
  CENTER("Центр"),
  BOTTOM("Снизу"),
}

@Immutable
data class GifTextOverlayConfig(
  val text: String = "",
  val colorArgb: Long = 0xFFFFFFFFL,
  val position: GifTextPosition = GifTextPosition.BOTTOM,
  val effect: GifTextAnimEffect = GifTextAnimEffect.STATIC,
  val scale: Float = 1.0f,
)

object GifTextOverlayRenderer {
  val COLOR_PRESETS: List<Pair<String, Long>> = listOf(
    "Белый" to 0xFFFFFFFFL,
    "Неон циан" to 0xFF00E5FFL,
    "Неон розовый" to 0xFFFF2E97L,
    "Лайм" to 0xFFA3E635L,
    "Золото" to 0xFFFACC15L,
    "Фиолетовый" to 0xFFA855F7L,
  )

  fun visibleTextForFrame(text: String, frameIdx: Int, totalFrames: Int, effect: GifTextAnimEffect): String {
    if (text.isEmpty() || effect != GifTextAnimEffect.TYPEWRITER) return text
    val safeTotal = totalFrames.coerceAtLeast(1)
    val progress = ((frameIdx + 1).toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
    val count = (text.length * progress).roundToInt().coerceIn(1, text.length)
    return text.take(count)
  }

  fun rainbowColorArgb(frameIdx: Int, totalFrames: Int): Int {
    val safeTotal = totalFrames.coerceAtLeast(1)
    val hue = ((frameIdx.toFloat() / safeTotal.toFloat()) * 360f) % 360f
    return android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.92f, 1.0f))
  }

  fun drawAnimatedText(
    canvas: Canvas,
    sizePx: Int,
    frameIdx: Int,
    totalFrames: Int,
    config: GifTextOverlayConfig,
  ) {
    val rawText = config.text.trim()
    if (rawText.isEmpty() || sizePx <= 0) return
    val safeTotal = totalFrames.coerceAtLeast(1)
    val phase = (frameIdx.toFloat() / safeTotal.toFloat()) * (2f * PI.toFloat())
    val baseSize = (sizePx * 0.16f * config.scale.coerceIn(0.6f, 1.6f)).coerceIn(10f, sizePx * 0.34f)
    val pulseScale = if (config.effect == GifTextAnimEffect.GLOW_PULSE) {
      1f + 0.14f * sin(phase)
    } else {
      1f
    }

    val textSize = baseSize * pulseScale
    val baseY = when (config.position) {
      GifTextPosition.TOP -> sizePx * 0.22f
      GifTextPosition.CENTER -> sizePx * 0.54f
      GifTextPosition.BOTTOM -> sizePx * 0.87f
    }

    val bounceOffsetY = if (config.effect == GifTextAnimEffect.BOUNCE) {
      -kotlin.math.abs(sin(phase)) * sizePx * 0.08f
    } else {
      0f
    }

    val slideOffsetX = if (config.effect == GifTextAnimEffect.SLIDE_IN) {
      val norm = ((frameIdx.toFloat() / safeTotal.toFloat()) / 0.55f).coerceIn(0f, 1f)
      val eased = 1f - (1f - norm) * (1f - norm)
      (eased - 1f) * sizePx * 0.72f
    } else {
      0f
    }

    val fillColor = if (config.effect == GifTextAnimEffect.RAINBOW) {
      rainbowColorArgb(frameIdx, safeTotal)
    } else {
      config.colorArgb.toInt()
    }

    val display = visibleTextForFrame(rawText, frameIdx, safeTotal, config.effect)

    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      this.textSize = textSize
      textAlign = Paint.Align.LEFT
      style = Paint.Style.STROKE
      strokeJoin = Paint.Join.ROUND
      strokeCap = Paint.Cap.ROUND
      strokeWidth = (textSize * 0.18f).coerceAtLeast(2.2f)
      color = android.graphics.Color.argb(235, 10, 12, 22)
    }

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      this.textSize = textSize
      textAlign = Paint.Align.LEFT
      style = Paint.Style.FILL
      color = fillColor
      if (config.effect == GifTextAnimEffect.GLOW_PULSE) {
        val radius = (6f + 6f * (0.5f + 0.5f * sin(phase))).coerceAtLeast(2f)
        setShadowLayer(radius, 0f, 0f, fillColor)
      }
    }

    if (config.effect == GifTextAnimEffect.WAVE) {
      val charWidths = FloatArray(display.length)
      var totalW = 0f
      for (i in display.indices) {
        val w = fillPaint.measureText(display, i, i + 1)
        charWidths[i] = w
        totalW += w
      }
      var curX = (sizePx - totalW) * 0.5f
      for (i in display.indices) {
        val ch = display[i].toString()
        val waveY = sin(phase + i * 0.65f) * (sizePx * 0.045f)
        canvas.drawText(ch, curX, baseY + waveY, strokePaint)
        canvas.drawText(ch, curX, baseY + waveY, fillPaint)
        curX += charWidths[i]
      }
    } else {
      val textW = fillPaint.measureText(display)
      val drawX = (sizePx - textW) * 0.5f + slideOffsetX
      val drawY = baseY + bounceOffsetY
      canvas.drawText(display, drawX, drawY, strokePaint)
      canvas.drawText(display, drawX, drawY, fillPaint)
    }
  }
}

/**
 * Pure-Kotlin animated GIF89a encoder with a 216-color RGB cube + 40 grayscale ramp global palette
 * and standard LZW compression. Produces playable looping GIF stickers with zero external dependencies.
 */
object StickerGifEncoder {
  fun <T> buildSequence(frames: List<T>, pingPong: Boolean): List<T> {
    if (!pingPong || frames.size <= 2) return frames
    return frames + frames.subList(1, frames.size - 1).reversed()
  }

  private fun buildGlobalPalette(): ByteArray {
    val palette = ByteArray(256 * 3)
    var idx = 0
    // 6x6x6 color cube (indices 0..215)
    for (r in 0..5) {
      for (g in 0..5) {
        for (b in 0..5) {
          palette[idx++] = (r * 51).toByte()
          palette[idx++] = (g * 51).toByte()
          palette[idx++] = (b * 51).toByte()
        }
      }
    }
    // 40 grayscale steps (indices 216..255)
    for (i in 0 until 40) {
      val v = (i * 255 / 39).coerceIn(0, 255).toByte()
      palette[idx++] = v
      palette[idx++] = v
      palette[idx++] = v
    }
    return palette
  }

  private fun quantizeArgb(argb: Int): Int {
    val r = (argb ushr 16) and 0xFF
    val g = (argb ushr 8) and 0xFF
    val b = argb and 0xFF
    val maxDiff = maxOf(kotlin.math.abs(r - g), kotlin.math.abs(g - b), kotlin.math.abs(r - b))
    if (maxDiff <= 10) {
      val lum = (r * 299 + g * 587 + b * 114) / 1000
      return 216 + ((lum * 39 + 127) / 255).coerceIn(0, 39)
    }
    val ri = (r + 25) / 51
    val gi = (g + 25) / 51
    val bi = (b + 25) / 51
    return (ri.coerceIn(0, 5) * 36) + (gi.coerceIn(0, 5) * 6) + bi.coerceIn(0, 5)
  }

  fun encodeAnimatedGif(
    frames: List<Bitmap>,
    frameDelayMs: Int = 180,
    sizePx: Int = 144,
    pingPong: Boolean = false,
    neonBorder: NeonBorderPreset = NeonBorderPreset.NONE,
    textOverlay: GifTextOverlayConfig = GifTextOverlayConfig(),
  ): ByteArray {
    require(frames.isNotEmpty()) { "Добавьте хотя бы 1 кадр для GIF-стикера" }
    val dim = sizePx.coerceIn(64, 220)
    val delayCs = (frameDelayMs.coerceIn(60, 1000) / 10).coerceAtLeast(6)
    val sequence = buildSequence(frames, pingPong)

    val out = ByteArrayOutputStream(32 * 1024)
    // Header
    out.write("GIF89a".toByteArray(Charsets.US_ASCII))
    // Logical Screen Descriptor
    writeLeShort(out, dim)
    writeLeShort(out, dim)
    out.write(0xF7) // Global color table flag (1) | color res (7) | sort (0) | GCT size (7 => 256 colors)
    out.write(0)    // Background color index
    out.write(0)    // Pixel aspect ratio
    // Global Color Table (256 * 3 bytes)
    out.write(buildGlobalPalette())

    // NETSCAPE2.0 infinite looping extension
    out.write(0x21)
    out.write(0xFF)
    out.write(11)
    out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
    out.write(3)
    out.write(1)
    writeLeShort(out, 0) // loop forever
    out.write(0)

    val batchCfg = StickerBatchConfig(
      neonBorder = neonBorder,
      borderWidthPx = 8f,
      roundedCorners = true,
    )
    val argbBuffer = IntArray(dim * dim)
    val indexedPixels = ByteArray(dim * dim)
    val hasTextOverlay = textOverlay.text.isNotBlank()

    sequence.forEachIndexed { frameIdx, rawFrame ->
      val base = if (neonBorder != NeonBorderPreset.NONE) {
        StickerBatchProcessor.processBitmap(rawFrame, batchCfg, dim)
      } else {
        Bitmap.createScaledBitmap(rawFrame, dim, dim, true)
      }
      val rendered = if (hasTextOverlay) {
        val mutable = if (base.isMutable && base.config == Bitmap.Config.ARGB_8888) {
          base
        } else {
          base.copy(Bitmap.Config.ARGB_8888, true).also {
            if (base !== rawFrame && !base.isRecycled) runCatching { base.recycle() }
          }
        }
        val canvas = Canvas(mutable)
        GifTextOverlayRenderer.drawAnimatedText(
          canvas = canvas,
          sizePx = dim,
          frameIdx = frameIdx,
          totalFrames = sequence.size,
          config = textOverlay,
        )
        mutable
      } else {
        base
      }
      rendered.getPixels(argbBuffer, 0, dim, 0, 0, dim, dim)
      for (i in argbBuffer.indices) {
        indexedPixels[i] = quantizeArgb(argbBuffer[i]).toByte()
      }
      if (rendered !== rawFrame && !rendered.isRecycled) {
        runCatching { rendered.recycle() }
      }

      // Graphic Control Extension
      out.write(0x21)
      out.write(0xF9)
      out.write(4)
      out.write(0x04) // disposal: do not dispose
      writeLeShort(out, delayCs)
      out.write(0)    // transparent color index (unused)
      out.write(0)

      // Image Descriptor
      out.write(0x2C)
      writeLeShort(out, 0)
      writeLeShort(out, 0)
      writeLeShort(out, dim)
      writeLeShort(out, dim)
      out.write(0) // No local color table

      // LZW-encoded image data (minCodeSize = 8)
      encodeLzw(out, indexedPixels, minCodeSize = 8)
    }

    // GIF Trailer
    out.write(0x3B)
    return out.toByteArray()
  }

  private fun writeLeShort(out: OutputStream, value: Int) {
    out.write(value and 0xFF)
    out.write((value ushr 8) and 0xFF)
  }

  private fun encodeLzw(out: OutputStream, pixels: ByteArray, minCodeSize: Int) {
    out.write(minCodeSize)
    val clearCode = 1 shl minCodeSize
    val eoiCode = clearCode + 1
    var nextCode = eoiCode + 1
    var codeSize = minCodeSize + 1
    val maxTableSize = 4096

    // Hash table mapping (prefix << 8 | suffix) -> code
    val dict = HashMap<Int, Int>(2048)

    val subBlock = ByteArray(255)
    var subLen = 0
    var bitBuf = 0
    var bitCount = 0

    fun flushSubBlock() {
      if (subLen > 0) {
        out.write(subLen)
        out.write(subBlock, 0, subLen)
        subLen = 0
      }
    }

    fun emitCode(code: Int) {
      bitBuf = bitBuf or (code shl bitCount)
      bitCount += codeSize
      while (bitCount >= 8) {
        subBlock[subLen++] = (bitBuf and 0xFF).toByte()
        if (subLen == 255) flushSubBlock()
        bitBuf = bitBuf ushr 8
        bitCount -= 8
      }
    }

    emitCode(clearCode)
    if (pixels.isNotEmpty()) {
      var prefix = pixels[0].toInt() and 0xFF
      for (i in 1 until pixels.size) {
        val k = pixels[i].toInt() and 0xFF
        val key = (prefix shl 8) or k
        val existing = dict[key]
        if (existing != null) {
          prefix = existing
        } else {
          emitCode(prefix)
          if (nextCode < maxTableSize) {
            dict[key] = nextCode++
            if (nextCode > (1 shl codeSize) && codeSize < 12) {
              codeSize++
            }
          } else {
            emitCode(clearCode)
            dict.clear()
            nextCode = eoiCode + 1
            codeSize = minCodeSize + 1
          }
          prefix = k
        }
      }
      emitCode(prefix)
    }
    emitCode(eoiCode)

    if (bitCount > 0) {
      subBlock[subLen++] = (bitBuf and 0xFF).toByte()
      if (subLen == 255) flushSubBlock()
    }
    flushSubBlock()
    out.write(0) // Block terminator
  }
}

fun shareAnimatedGifFile(context: Context, gifBytes: ByteArray, fileLabel: String): Boolean = runCatching {
  val dir = File(context.cacheDir, "sticker_gifs").apply { mkdirs() }
  val safeName = fileLabel.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "notechat_sticker" }.take(32)
  val outFile = File(dir, "$safeName.gif")
  outFile.writeBytes(gifBytes)
  val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
  val shareIntent = Intent(Intent.ACTION_SEND).apply {
    type = "image/gif"
    putExtra(Intent.EXTRA_STREAM, uri)
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
  }
  val chooser = Intent.createChooser(shareIntent, "Поделиться GIF-стикером").apply {
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  context.startActivity(chooser)
  true
}.getOrDefault(false)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StickerAnimCreatorPanel(
  frames: List<AnimStickerFrame>,
  draftStickers: List<CustomStickerItem>,
  onAddFrames: (List<AnimStickerFrame>) -> Unit,
  onMoveFrame: (fromIdx: Int, toIdx: Int) -> Unit,
  onDuplicateFrame: (idx: Int) -> Unit,
  onRemoveFrame: (idx: Int) -> Unit,
  onClearFrames: () -> Unit,
  onGifStickerCreated: (CustomStickerItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val enableAnimated: Boolean = LocalNovaPerf.current.allowInfiniteUiAnimations

  var gifLabel by remember { mutableStateOf("") }
  var frameDelayMs by remember { mutableIntStateOf(180) }
  var pingPong by remember { mutableStateOf(false) }
  var borderPreset by remember { mutableStateOf(NeonBorderPreset.NONE) }
  var overlayText by remember { mutableStateOf("") }
  var overlayColorArgb by remember { mutableStateOf(0xFFFFFFFFL) }
  var overlayPosition by remember { mutableStateOf(GifTextPosition.BOTTOM) }
  var overlayEffect by remember { mutableStateOf(GifTextAnimEffect.BOUNCE) }
  var overlayScale by remember { mutableStateOf(1.0f) }
  var isPlaying by remember(enableAnimated) { mutableStateOf<Boolean>(enableAnimated) }
  var previewIndex by remember { mutableIntStateOf(0) }
  var isEncoding by remember { mutableStateOf(false) }
  var lastGifBytes by remember { mutableStateOf<ByteArray?>(null) }
  var statusText by remember { mutableStateOf<String?>(null) }

  val textOverlayConfig = remember(overlayText, overlayColorArgb, overlayPosition, overlayEffect, overlayScale) {
    GifTextOverlayConfig(
      text = overlayText,
      colorArgb = overlayColorArgb,
      position = overlayPosition,
      effect = overlayEffect,
      scale = overlayScale,
    )
  }

  val multiPhotoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(12),
  ) { uris: List<Uri> ->
    if (uris.isEmpty()) return@rememberLauncherForActivityResult
    scope.launch {
      val loaded = withContext(Dispatchers.IO) {
        uris.mapIndexedNotNull { idx, uri ->
          runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
            val scaled = Bitmap.createScaledBitmap(bmp, 160, 160, true)
            if (scaled !== bmp) runCatching { bmp.recycle() }
            AnimStickerFrame(
              id = "frm_${System.currentTimeMillis()}_$idx",
              label = "Кадр ${frames.size + idx + 1}",
              bitmap = scaled,
            )
          }.getOrNull()
        }
      }
      if (loaded.isNotEmpty()) {
        onAddFrames(loaded)
        lastGifBytes = null
        statusText = "Добавлено кадров: ${loaded.size}"
      }
    }
  }

  val sequence = remember(frames, pingPong) {
    StickerGifEncoder.buildSequence(frames, pingPong)
  }

  LaunchedEffect(isPlaying, sequence.size, frameDelayMs) {
    if (!isPlaying || sequence.size <= 1) {
      previewIndex = 0
      return@LaunchedEffect
    }
    while (true) {
      previewIndex = (previewIndex + 1) % sequence.size
      delay(frameDelayMs.toLong().coerceIn(60L, 1000L))
    }
  }

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
    shape = RoundedCornerShape(16.dp),
    modifier = modifier
      .fillMaxWidth()
      .testTag("sticker_anim_creator_panel"),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Filled.MovieCreation,
          contentDescription = null,
          tint = NovaCyan,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Конструктор GIF-стикеров",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Склейка кадров, порядок, FPS, пинг-понг и экспорт .GIF",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        NovaGlassStatusPill(text = "${frames.size} кадров", accentColor = NovaCyan)
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = {
            multiPhotoPicker.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
          },
          enabled = frames.size < 16,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("sticker_anim_add_photos_button"),
        ) {
          Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("+ Фото", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
          onClick = {
            scope.launch {
              val converted = withContext(Dispatchers.Default) {
                draftStickers.filterNot { it.isAnimated }.take(12).mapIndexed { idx, stk ->
                  val bmp = StickerBatchProcessor.decodeBitmapFromBase64(stk.inlineBase64)
                    ?: StickerBatchProcessor.renderEmojiStickerToBitmap(stk, 160)
                  AnimStickerFrame(
                    id = "frm_stk_${stk.id}_${System.currentTimeMillis()}_$idx",
                    label = stk.label.ifBlank { "Кадр" },
                    bitmap = Bitmap.createScaledBitmap(bmp, 160, 160, true),
                  )
                }
              }
              if (converted.isNotEmpty()) {
                onAddFrames(converted)
                lastGifBytes = null
                statusText = "Импортировано кадров из черновика: ${converted.size}"
              }
            }
          },
          enabled = draftStickers.any { !it.isAnimated } && frames.size < 16,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("sticker_anim_import_draft_button"),
        ) {
          Text("Из черновика", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }

      if (frames.isNotEmpty()) {
        // Live preview box
        val safeIdx = previewIndex.coerceIn(0, (sequence.size - 1).coerceAtLeast(0))
        val activeFrame = sequence.getOrNull(safeIdx)
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(104.dp)
              .clip(RoundedCornerShape(18.dp))
              .background(MaterialTheme.colorScheme.surface)
              .border(
                width = if (borderPreset != NeonBorderPreset.NONE) 3.dp else 1.dp,
                color = if (borderPreset != NeonBorderPreset.NONE) Color(borderPreset.colorArgb) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                shape = RoundedCornerShape(18.dp),
              ),
            contentAlignment = Alignment.Center,
          ) {
            if (activeFrame != null) {
              val previewBitmap = remember(activeFrame.id, safeIdx, sequence.size, textOverlayConfig) {
                if (textOverlayConfig.text.isBlank()) {
                  activeFrame.bitmap
                } else {
                  val scaled = Bitmap.createScaledBitmap(activeFrame.bitmap, 160, 160, true)
                  val copy = if (scaled.isMutable && scaled.config == Bitmap.Config.ARGB_8888) {
                    scaled
                  } else {
                    scaled.copy(Bitmap.Config.ARGB_8888, true)
                  }
                  GifTextOverlayRenderer.drawAnimatedText(
                    canvas = Canvas(copy),
                    sizePx = 160,
                    frameIdx = safeIdx,
                    totalFrames = sequence.size,
                    config = textOverlayConfig,
                  )
                  copy
                }
              }
              Image(
                bitmap = previewBitmap.asImageBitmap(),
                contentDescription = "Превью анимации: ${activeFrame.label}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            }
          }
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "Кадр ${safeIdx + 1} из ${sequence.size}",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Скорость: ${frameDelayMs} мс (~${(1000f / frameDelayMs).roundToInt()} кадр/с)",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              OutlinedButton(
                onClick = { isPlaying = !isPlaying },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("sticker_anim_play_toggle"),
              ) {
                Icon(
                  imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                  contentDescription = if (isPlaying) "Пауза" else "Воспроизвести",
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isPlaying) "Пауза" else "Пуск")
              }
              IconButton(
                onClick = {
                  onClearFrames()
                  lastGifBytes = null
                },
                modifier = Modifier.testTag("sticker_anim_clear_button"),
              ) {
                Icon(Icons.Filled.Close, contentDescription = "Очистить все кадры")
              }
            }
          }
        }

        // Frame strip with reorder / duplicate / remove
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          itemsIndexed(frames, key = { _, f -> f.id }) { idx, frame ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.width(96.dp),
            ) {
              Column(
                modifier = Modifier.padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(10.dp)),
                ) {
                  Image(
                    bitmap = frame.bitmap.asImageBitmap(),
                    contentDescription = frame.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                }
                Text(
                  text = "#${idx + 1}",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                  IconButton(
                    onClick = { if (idx > 0) onMoveFrame(idx, idx - 1) },
                    enabled = idx > 0,
                    modifier = Modifier.testTag("sticker_anim_move_left_$idx"),
                  ) {
                    Icon(
                      Icons.AutoMirrored.Filled.ArrowBack,
                      contentDescription = "Сдвинуть влево",
                      modifier = Modifier.size(16.dp),
                    )
                  }
                  IconButton(
                    onClick = { if (idx < frames.lastIndex) onMoveFrame(idx, idx + 1) },
                    enabled = idx < frames.lastIndex,
                    modifier = Modifier.testTag("sticker_anim_move_right_$idx"),
                  ) {
                    Icon(
                      Icons.AutoMirrored.Filled.ArrowForward,
                      contentDescription = "Сдвинуть вправо",
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                  IconButton(
                    onClick = { onDuplicateFrame(idx) },
                    enabled = frames.size < 16,
                    modifier = Modifier.testTag("sticker_anim_dup_$idx"),
                  ) {
                    Icon(
                      Icons.Filled.ContentCopy,
                      contentDescription = "Дублировать кадр",
                      modifier = Modifier.size(15.dp),
                    )
                  }
                  IconButton(
                    onClick = { onRemoveFrame(idx) },
                    modifier = Modifier.testTag("sticker_anim_remove_$idx"),
                  ) {
                    Icon(
                      Icons.Filled.Close,
                      contentDescription = "Удалить кадр",
                      tint = MaterialTheme.colorScheme.error,
                      modifier = Modifier.size(15.dp),
                    )
                  }
                }
              }
            }
          }
        }
      } else {
        Text(
          text = "Добавьте от 2 фото, стикеры из черновика или сгенерированный AI-стикер, чтобы собрать зацикленную GIF-анимацию.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      OutlinedTextField(
        value = gifLabel,
        onValueChange = { gifLabel = it.take(24) },
        label = { Text("Подпись GIF-стикера") },
        placeholder = { Text("Танец") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("sticker_anim_label_input"),
      )

      Column {
        Text(
          text = "Длительность кадра: $frameDelayMs мс",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
          value = frameDelayMs.toFloat(),
          onValueChange = { frameDelayMs = it.roundToInt() },
          valueRange = 80f..600f,
          modifier = Modifier.testTag("sticker_anim_delay_slider"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("Пинг-понг (туда-обратно)", style = MaterialTheme.typography.labelMedium)
        Switch(
          checked = pingPong,
          onCheckedChange = { pingPong = it },
          modifier = Modifier.testTag("sticker_anim_pingpong_switch"),
        )
      }

      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        itemsIndexed(NeonBorderPreset.entries, key = { _, b -> "anim_b_${b.name}" }) { _, border ->
          FilterChip(
            selected = borderPreset == border,
            onClick = { borderPreset = border },
            label = { Text(border.labelRu) },
            modifier = Modifier.heightIn(min = 48.dp),
          )
        }
      }

      // Animated Text Effects Overlay controls
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.8f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Анимированный текст на GIF",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
          OutlinedTextField(
            value = overlayText,
            onValueChange = { overlayText = it.take(20) },
            label = { Text("Текст на кадрах") },
            placeholder = { Text("Например: ВАУ! или LOL") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("sticker_anim_text_input"),
          )
          Text(
            text = "Эффект анимации",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            GifTextAnimEffect.entries.forEach { eff ->
              FilterChip(
                selected = overlayEffect == eff,
                onClick = { overlayEffect = eff },
                label = { Text(eff.labelRu) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("sticker_anim_text_effect_${eff.name}"),
              )
            }
          }
          Text(
            text = "Позиция текста",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            GifTextPosition.entries.forEach { pos ->
              FilterChip(
                selected = overlayPosition == pos,
                onClick = { overlayPosition = pos },
                label = { Text(pos.labelRu) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("sticker_anim_text_pos_${pos.name}"),
              )
            }
          }
          Text(
            text = "Цвет текста",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            GifTextOverlayRenderer.COLOR_PRESETS.forEach { (label, hex) ->
              FilterChip(
                selected = overlayColorArgb == hex,
                onClick = { overlayColorArgb = hex },
                label = { Text(label) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("sticker_anim_text_color_$hex"),
              )
            }
          }
          Column {
            Text(
              text = "Размер текста: ${(overlayScale * 100).roundToInt()}%",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
              value = overlayScale,
              onValueChange = { overlayScale = it },
              valueRange = 0.6f..1.5f,
              modifier = Modifier.testTag("sticker_anim_text_size_slider"),
            )
          }
        }
      }

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Button(
          onClick = {
            if (isEncoding || frames.isEmpty()) return@Button
            isEncoding = true
            statusText = null
            val snapshotFrames = frames.map { it.bitmap }
            val labelSnap = gifLabel.trim().ifBlank { "GIF-стикер" }.take(24)
            val overlaySnap = textOverlayConfig
            scope.launch {
              val res = withContext(Dispatchers.Default) {
                runCatching {
                  StickerGifEncoder.encodeAnimatedGif(
                    frames = snapshotFrames,
                    frameDelayMs = frameDelayMs,
                    sizePx = 128,
                    pingPong = pingPong,
                    neonBorder = borderPreset,
                    textOverlay = overlaySnap,
                  )
                }
              }
              isEncoding = false
              res.onSuccess { gifBytes ->
                lastGifBytes = gifBytes
                val b64 = Base64.encodeToString(gifBytes, Base64.NO_WRAP)
                if (b64.length > 460_000) {
                  statusText = "GIF получился слишком большим (${gifBytes.size / 1024} КБ). Уберите пару кадров."
                } else {
                  onGifStickerCreated(
                    CustomStickerItem(
                      id = "gif_${System.currentTimeMillis()}",
                      label = labelSnap,
                      emoji = "🎞️",
                      inlineBase64 = b64,
                      isAnimated = true,
                      neonBorderHex = borderPreset.colorArgb,
                    ),
                  )
                  statusText = "GIF-стикер добавлен в черновик (${gifBytes.size / 1024} КБ)"
                }
              }.onFailure { err ->
                statusText = err.localizedMessage ?: "Не удалось собрать GIF"
              }
            }
          },
          enabled = !isEncoding && frames.isNotEmpty(),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("sticker_anim_build_gif_button"),
        ) {
          if (isEncoding) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
          } else {
            Icon(Icons.Filled.MovieCreation, contentDescription = null, modifier = Modifier.size(16.dp))
          }
          Spacer(modifier = Modifier.width(6.dp))
          Text("Создать GIF-стикер")
        }

        lastGifBytes?.let { bytes ->
          OutlinedButton(
            onClick = {
              val ok = shareAnimatedGifFile(context, bytes, gifLabel.ifBlank { "notechat_sticker" })
              if (!ok) statusText = "Не удалось открыть меню отправки GIF"
            },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("sticker_anim_share_gif_button"),
          ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Поделиться .GIF")
          }
        }
      }

      if (!statusText.isNullOrBlank()) {
        Text(
          text = statusText!!,
          style = MaterialTheme.typography.labelSmall,
          color = NovaCyan,
        )
      }
    }
  }
}
