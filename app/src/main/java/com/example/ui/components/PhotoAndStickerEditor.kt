package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.performance.NovaBitmapDecoder
import com.example.ui.theme.NovaCyan
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class PhotoFilterPreset(val labelRu: String) {
  ORIGINAL("Оригинал"),
  BW("Ч/Б"),
  WARM("Тёплый"),
  COOL("Холодный"),
  VINTAGE("Винтаж"),
  NEON("Неон"),
  SEPIA("Сепия"),
  FADE("Плёнка"),
}

enum class CropAspectMode(val labelRu: String, val ratio: Float?) {
  FREE("Оригинал", null),
  SQUARE("1:1", 1f),
  PORTRAIT_4_5("4:5", 4f / 5f),
  LANDSCAPE_4_3("4:3", 4f / 3f),
  WIDE_16_9("16:9", 16f / 9f),
}

enum class PhotoEditorTool(val labelRu: String) {
  FILTERS("Фильтры"),
  DRAW("Рисовать"),
  TEXT("Текст"),
  STICKERS("Стикеры"),
  CROP("Обрезка"),
}

@Immutable
data class EditorPoint(val xFrac: Float, val yFrac: Float)

@Immutable
data class EditorStroke(
  val id: String = UUID.randomUUID().toString(),
  val points: List<EditorPoint>,
  val colorArgb: Long,
  val widthFactor: Float = 0.012f,
)

@Immutable
data class EditorTextOverlay(
  val id: String = UUID.randomUUID().toString(),
  val text: String,
  val colorArgb: Long = 0xFFFFFFFFL,
  val xFrac: Float = 0.5f,
  val yFrac: Float = 0.45f,
  val fontSizeSp: Float = 24f,
  val withPillBackground: Boolean = true,
)

@Immutable
data class EditorStickerStamp(
  val id: String = UUID.randomUUID().toString(),
  val emoji: String,
  val xFrac: Float = 0.5f,
  val yFrac: Float = 0.5f,
  val sizeSp: Float = 42f,
)

val EDITOR_COLOR_SWATCHES: List<Long> = listOf(
  0xFFFFFFFFL,
  0xFF0F172AL,
  0xFF06B6D4L,
  0xFFF43F5EL,
  0xFFF59E0BL,
  0xFF10B981L,
  0xFF8B5CF6L,
  0xFFEC4899L,
)

val EDITOR_STICKER_STAMPS: List<String> = listOf(
  "🔥", "❤️", "😂", "✨", "🚀", "😎", "🎉", "💎",
  "👑", "🌸", "⚡", "🥳", "🐾", "🎧", "💬", "💯",
)

object PhotoEditorEngine {
  fun colorMatrixValues(preset: PhotoFilterPreset): FloatArray = when (preset) {
    PhotoFilterPreset.ORIGINAL -> floatArrayOf(
      1f, 0f, 0f, 0f, 0f,
      0f, 1f, 0f, 0f, 0f,
      0f, 0f, 1f, 0f, 0f,
      0f, 0f, 0f, 1f, 0f,
    )
    PhotoFilterPreset.BW -> floatArrayOf(
      0.299f, 0.587f, 0.114f, 0f, 0f,
      0.299f, 0.587f, 0.114f, 0f, 0f,
      0.299f, 0.587f, 0.114f, 0f, 0f,
      0f, 0f, 0f, 1f, 0f,
    )
    PhotoFilterPreset.WARM -> floatArrayOf(
      1.14f, 0f, 0f, 0f, 12f,
      0f, 1.03f, 0f, 0f, 4f,
      0f, 0f, 0.86f, 0f, -6f,
      0f, 0f, 0f, 1f, 0f,
    )
    PhotoFilterPreset.COOL -> floatArrayOf(
      0.88f, 0f, 0f, 0f, -6f,
      0f, 1.02f, 0f, 0f, 4f,
      0f, 0f, 1.18f, 0f, 14f,
      0f, 0f, 0f, 1f, 0f,
    )
    PhotoFilterPreset.VINTAGE -> floatArrayOf(
      0.92f, 0.18f, 0.04f, 0f, 12f,
      0.06f, 0.88f, 0.06f, 0f, 6f,
      0.04f, 0.10f, 0.72f, 0f, 10f,
      0f, 0f, 0f, 1f, 0f,
    )
    PhotoFilterPreset.NEON -> floatArrayOf(
      1.24f, -0.08f, 0f, 0f, -10f,
      -0.06f, 1.20f, 0.08f, 0f, -8f,
      0.10f, -0.05f, 1.32f, 0f, 6f,
      0f, 0f, 0f, 1f, 0f,
    )
    PhotoFilterPreset.SEPIA -> floatArrayOf(
      0.393f, 0.769f, 0.189f, 0f, 0f,
      0.349f, 0.686f, 0.168f, 0f, 0f,
      0.272f, 0.534f, 0.131f, 0f, 0f,
      0f, 0f, 0f, 1f, 0f,
    )
    PhotoFilterPreset.FADE -> floatArrayOf(
      0.90f, 0.04f, 0.04f, 0f, 18f,
      0.04f, 0.90f, 0.04f, 0f, 18f,
      0.04f, 0.04f, 0.94f, 0f, 22f,
      0f, 0f, 0f, 1f, 0f,
    )
  }

  fun computeCenterCropRect(srcWidth: Int, srcHeight: Int, aspect: CropAspectMode): Rect {
    val w = srcWidth.coerceAtLeast(1)
    val h = srcHeight.coerceAtLeast(1)
    val targetRatio = aspect.ratio ?: return Rect(0, 0, w, h)
    val currentRatio = w.toFloat() / h.toFloat()
    return if (currentRatio > targetRatio) {
      val cropW = (h * targetRatio).roundToInt().coerceIn(1, w)
      val left = ((w - cropW) / 2).coerceAtLeast(0)
      Rect(left, 0, left + cropW, h)
    } else {
      val cropH = (w / targetRatio).roundToInt().coerceIn(1, h)
      val top = ((h - cropH) / 2).coerceAtLeast(0)
      Rect(0, top, w, top + cropH)
    }
  }

  fun applyCropRotateAndOverlays(
    source: Bitmap,
    filter: PhotoFilterPreset,
    cropAspect: CropAspectMode,
    rotationDegrees: Int,
    strokes: List<EditorStroke>,
    texts: List<EditorTextOverlay>,
    stickers: List<EditorStickerStamp>,
  ): Bitmap {
    val rot = ((rotationDegrees % 360) + 360) % 360
    val rotated = if (rot != 0) {
      val matrix = Matrix().apply { postRotate(rot.toFloat()) }
      Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    } else {
      source
    }

    val cropRect = computeCenterCropRect(rotated.width, rotated.height, cropAspect)
    val outW = cropRect.width().coerceAtLeast(1)
    val outH = cropRect.height().coerceAtLeast(1)
    val result = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(result)

    val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
      if (filter != PhotoFilterPreset.ORIGINAL) {
        colorFilter = ColorMatrixColorFilter(AndroidColorMatrix(colorMatrixValues(filter)))
      }
    }
    canvas.drawBitmap(
      rotated,
      cropRect,
      Rect(0, 0, outW, outH),
      imagePaint,
    )
    if (rotated !== source) {
      runCatching { rotated.recycle() }
    }

    val baseDim = min(outW, outH).toFloat().coerceAtLeast(64f)

    // 1. Freehand strokes
    strokes.forEach { stroke ->
      if (stroke.points.isEmpty()) return@forEach
      val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color(stroke.colorArgb).toArgb()
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = (stroke.widthFactor * baseDim).coerceAtLeast(3f)
      }
      if (stroke.points.size == 1) {
        val pt = stroke.points.first()
        strokePaint.style = Paint.Style.FILL
        canvas.drawCircle(pt.xFrac * outW, pt.yFrac * outH, strokePaint.strokeWidth / 2f, strokePaint)
      } else {
        val path = AndroidPath()
        stroke.points.forEachIndexed { idx, pt ->
          val x = pt.xFrac * outW
          val y = pt.yFrac * outH
          if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        canvas.drawPath(path, strokePaint)
      }
    }

    // 2. Sticker stamps
    stickers.forEach { stamp ->
      val pxSize = (stamp.sizeSp / 340f) * baseDim
      val stickerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = pxSize.coerceAtLeast(24f)
        textAlign = Paint.Align.CENTER
      }
      val cx = stamp.xFrac * outW
      val cy = stamp.yFrac * outH - (stickerPaint.ascent() + stickerPaint.descent()) / 2f
      canvas.drawText(stamp.emoji, cx, cy, stickerPaint)
    }

    // 3. Custom text overlays
    texts.forEach { overlay ->
      val pxSize = (overlay.fontSizeSp / 340f) * baseDim
      val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color(overlay.colorArgb).toArgb()
        textSize = pxSize.coerceAtLeast(18f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        setShadowLayer(4f, 0f, 2f, 0x88000000.toInt())
      }
      val cx = overlay.xFrac * outW
      val cy = overlay.yFrac * outH
      if (overlay.withPillBackground) {
        val textW = textPaint.measureText(overlay.text)
        val padH = pxSize * 0.55f
        val padV = pxSize * 0.35f
        val bgRect = RectF(
          cx - textW / 2f - padH,
          cy - pxSize * 0.72f - padV,
          cx + textW / 2f + padH,
          cy + pxSize * 0.32f + padV,
        )
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = 0xAA0B1220.toInt()
        }
        canvas.drawRoundRect(bgRect, pxSize * 0.45f, pxSize * 0.45f, bgPaint)
      }
      canvas.drawText(overlay.text, cx, cy, textPaint)
    }

    return result
  }

  suspend fun renderEditedPhotoToCacheFile(
    context: Context,
    sourceUri: Uri,
    filter: PhotoFilterPreset,
    cropAspect: CropAspectMode,
    rotationDegrees: Int,
    strokes: List<EditorStroke>,
    texts: List<EditorTextOverlay>,
    stickers: List<EditorStickerStamp>,
  ): File? = withContext(Dispatchers.IO) {
    val decoded = NovaBitmapDecoder.decodeSampledBitmapFromUri(
      context = context,
      uri = sourceUri,
      maxDimPx = 1600,
      preferRgb565 = false,
    ) ?: return@withContext null

    val edited = applyCropRotateAndOverlays(
      source = decoded,
      filter = filter,
      cropAspect = cropAspect,
      rotationDegrees = rotationDegrees,
      strokes = strokes,
      texts = texts,
      stickers = stickers,
    )
    if (edited !== decoded) {
      runCatching { decoded.recycle() }
    }

    val dir = File(context.cacheDir, "photo_editor").apply { mkdirs() }
    val outFile = File(dir, "edited_${System.currentTimeMillis()}.jpg")
    FileOutputStream(outFile).use { fos ->
      edited.compress(Bitmap.CompressFormat.JPEG, 92, fos)
    }
    runCatching { edited.recycle() }
    outFile
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoAndStickerEditorDialog(
  sourceUri: Uri,
  onDismiss: () -> Unit,
  onSaveEdited: (Uri, File) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val density = LocalDensity.current

  var previewBitmap by remember(sourceUri) { mutableStateOf<Bitmap?>(null) }
  var isLoadingBitmap by remember(sourceUri) { mutableStateOf(true) }
  var isExporting by remember { mutableStateOf(false) }

  var activeTool by remember { mutableStateOf(PhotoEditorTool.FILTERS) }
  var selectedFilter by remember { mutableStateOf(PhotoFilterPreset.ORIGINAL) }
  var cropAspect by remember { mutableStateOf(CropAspectMode.FREE) }
  var rotationDegrees by remember { mutableIntStateOf(0) }

  var brushColorArgb by remember { mutableStateOf(0xFF06B6D4L) }
  var brushWidthFactor by remember { mutableFloatStateOf(0.014f) }
  val strokes = remember { mutableStateListOf<EditorStroke>() }
  val activeStrokePoints = remember { mutableStateListOf<EditorPoint>() }

  val textOverlays = remember { mutableStateListOf<EditorTextOverlay>() }
  val stickerStamps = remember { mutableStateListOf<EditorStickerStamp>() }

  var showAddTextDialog by remember { mutableStateOf(false) }
  var newTextInput by remember { mutableStateOf("") }
  var newTextColorArgb by remember { mutableStateOf(0xFFFFFFFFL) }
  var newTextSizeSp by remember { mutableFloatStateOf(24f) }
  var newTextPillBg by remember { mutableStateOf(true) }

  LaunchedEffect(sourceUri) {
    isLoadingBitmap = true
    previewBitmap = withContext(Dispatchers.IO) {
      NovaBitmapDecoder.decodeSampledBitmapFromUri(
        context = context,
        uri = sourceUri,
        maxDimPx = 1080,
        preferRgb565 = false,
      )
    }
    isLoadingBitmap = false
  }

  val rotatedPreviewBitmap = remember(previewBitmap, rotationDegrees, cropAspect) {
    val bmp = previewBitmap ?: return@remember null
    val rot = ((rotationDegrees % 360) + 360) % 360
    val rotated = if (rot != 0) {
      val m = Matrix().apply { postRotate(rot.toFloat()) }
      Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    } else {
      bmp
    }
    val rect = PhotoEditorEngine.computeCenterCropRect(rotated.width, rotated.height, cropAspect)
    if (rect.width() == rotated.width && rect.height() == rotated.height) {
      rotated
    } else {
      Bitmap.createBitmap(rotated, rect.left, rect.top, rect.width(), rect.height())
    }
  }

  val activeColorFilter = remember(selectedFilter) {
    if (selectedFilter == PhotoFilterPreset.ORIGINAL) null
    else ColorFilter.colorMatrix(ColorMatrix(PhotoEditorEngine.colorMatrixValues(selectedFilter)))
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxSize()
        .testTag("photo_editor_dialog"),
      color = Color(0xFF0A0F1A),
      contentColor = Color.White,
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Top toolbar
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(48.dp).testTag("photo_editor_close_button"),
          ) {
            Icon(Icons.Filled.Close, contentDescription = "Закрыть редактор", tint = Color.White)
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "Редактор фото",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
            Text(
              text = activeTool.labelRu,
              style = MaterialTheme.typography.labelSmall,
              color = NovaCyan,
            )
          }
          Button(
            onClick = {
              if (isExporting) return@Button
              isExporting = true
              scope.launch {
                val outFile = PhotoEditorEngine.renderEditedPhotoToCacheFile(
                  context = context,
                  sourceUri = sourceUri,
                  filter = selectedFilter,
                  cropAspect = cropAspect,
                  rotationDegrees = rotationDegrees,
                  strokes = strokes.toList(),
                  texts = textOverlays.toList(),
                  stickers = stickerStamps.toList(),
                )
                isExporting = false
                if (outFile != null) {
                  onSaveEdited(Uri.fromFile(outFile), outFile)
                } else {
                  onDismiss()
                }
              }
            },
            enabled = !isExporting && !isLoadingBitmap,
            modifier = Modifier.height(44.dp).testTag("photo_editor_save_button"),
          ) {
            if (isExporting) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
            } else {
              Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Готово")
            }
          }
        }

        // Interactive Canvas Preview Area
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
          contentAlignment = Alignment.Center,
        ) {
          when {
            isLoadingBitmap -> {
              CircularProgressIndicator(color = NovaCyan)
            }
            rotatedPreviewBitmap != null -> {
              val bmpRatio = rotatedPreviewBitmap.width.toFloat() / rotatedPreviewBitmap.height.toFloat().coerceAtLeast(1f)
              BoxWithConstraints(
                modifier = Modifier
                  .fillMaxWidth()
                  .aspectRatio(bmpRatio.coerceIn(0.45f, 1.9f), matchHeightConstraintsFirst = bmpRatio < 0.9f)
                  .clip(RoundedCornerShape(16.dp))
                  .background(Color.Black),
              ) {
                val boxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val boxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                val basePx = min(boxW, boxH)

                Image(
                  bitmap = rotatedPreviewBitmap.asImageBitmap(),
                  contentDescription = "Редактируемое фото",
                  contentScale = ContentScale.FillBounds,
                  colorFilter = activeColorFilter,
                  modifier = Modifier.fillMaxSize(),
                )

                // Drawing Canvas overlay
                Canvas(
                  modifier = Modifier
                    .fillMaxSize()
                    .then(
                      if (activeTool == PhotoEditorTool.DRAW) {
                        Modifier.pointerInput(brushColorArgb, brushWidthFactor) {
                          detectDragGestures(
                            onDragStart = { offset ->
                              activeStrokePoints.clear()
                              activeStrokePoints.add(
                                EditorPoint(
                                  (offset.x / boxW).coerceIn(0f, 1f),
                                  (offset.y / boxH).coerceIn(0f, 1f),
                                ),
                              )
                            },
                            onDrag = { change, _ ->
                              change.consume()
                              activeStrokePoints.add(
                                EditorPoint(
                                  (change.position.x / boxW).coerceIn(0f, 1f),
                                  (change.position.y / boxH).coerceIn(0f, 1f),
                                ),
                              )
                            },
                            onDragEnd = {
                              if (activeStrokePoints.isNotEmpty()) {
                                strokes.add(
                                  EditorStroke(
                                    points = activeStrokePoints.toList(),
                                    colorArgb = brushColorArgb,
                                    widthFactor = brushWidthFactor,
                                  ),
                                )
                              }
                              activeStrokePoints.clear()
                            },
                            onDragCancel = {
                              activeStrokePoints.clear()
                            },
                          )
                        }
                      } else {
                        Modifier
                      },
                    )
                    .testTag("photo_editor_draw_canvas"),
                ) {
                  val drawSingleStroke: (List<EditorPoint>, Color, Float) -> Unit = { pts, c, wf ->
                    if (pts.size == 1) {
                      drawCircle(
                        color = c,
                        radius = (wf * basePx) / 2f,
                        center = Offset(pts.first().xFrac * size.width, pts.first().yFrac * size.height),
                      )
                    } else if (pts.size > 1) {
                      val p = Path().apply {
                        pts.forEachIndexed { idx, pt ->
                          val x = pt.xFrac * size.width
                          val y = pt.yFrac * size.height
                          if (idx == 0) moveTo(x, y) else lineTo(x, y)
                        }
                      }
                      drawPath(
                        path = p,
                        color = c,
                        style = Stroke(
                          width = (wf * basePx).coerceAtLeast(3f),
                          cap = StrokeCap.Round,
                          join = StrokeJoin.Round,
                        ),
                      )
                    }
                  }
                  strokes.forEach { s ->
                    drawSingleStroke(s.points, Color(s.colorArgb), s.widthFactor)
                  }
                  if (activeStrokePoints.isNotEmpty()) {
                    drawSingleStroke(activeStrokePoints, Color(brushColorArgb), brushWidthFactor)
                  }
                }

                // Draggable Sticker Stamps
                stickerStamps.forEachIndexed { idx, stamp ->
                  val offsetX = (stamp.xFrac * boxW).roundToInt() - with(density) { 24.dp.toPx().roundToInt() }
                  val offsetY = (stamp.yFrac * boxH).roundToInt() - with(density) { 24.dp.toPx().roundToInt() }
                  Box(
                    modifier = Modifier
                      .offset { IntOffset(offsetX, offsetY) }
                      .pointerInput(stamp.id) {
                        detectDragGestures { change, dragAmount ->
                          change.consume()
                          val cur = stickerStamps.getOrNull(idx) ?: return@detectDragGestures
                          stickerStamps[idx] = cur.copy(
                            xFrac = (cur.xFrac + dragAmount.x / boxW).coerceIn(0.06f, 0.94f),
                            yFrac = (cur.yFrac + dragAmount.y / boxH).coerceIn(0.06f, 0.94f),
                          )
                        }
                      }
                      .clickable {
                        stickerStamps.removeAll { it.id == stamp.id }
                      }
                      .testTag("photo_editor_stamp_${stamp.id}"),
                  ) {
                    Text(text = stamp.emoji, fontSize = stamp.sizeSp.sp)
                  }
                }

                // Draggable Custom Text Overlays
                textOverlays.forEachIndexed { idx, overlay ->
                  val offsetX = (overlay.xFrac * boxW).roundToInt() - with(density) { 64.dp.toPx().roundToInt() }
                  val offsetY = (overlay.yFrac * boxH).roundToInt() - with(density) { 18.dp.toPx().roundToInt() }
                  Surface(
                    color = if (overlay.withPillBackground) Color(0xAA0B1220) else Color.Transparent,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                      .offset { IntOffset(offsetX, offsetY) }
                      .pointerInput(overlay.id) {
                        detectDragGestures { change, dragAmount ->
                          change.consume()
                          val cur = textOverlays.getOrNull(idx) ?: return@detectDragGestures
                          textOverlays[idx] = cur.copy(
                            xFrac = (cur.xFrac + dragAmount.x / boxW).coerceIn(0.1f, 0.9f),
                            yFrac = (cur.yFrac + dragAmount.y / boxH).coerceIn(0.1f, 0.9f),
                          )
                        }
                      }
                      .testTag("photo_editor_text_overlay_${overlay.id}"),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                      Text(
                        text = overlay.text,
                        color = Color(overlay.colorArgb),
                        fontSize = overlay.fontSizeSp.sp,
                        fontWeight = FontWeight.Bold,
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                      Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Удалить надпись",
                        tint = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier
                          .size(16.dp)
                          .clickable { textOverlays.removeAll { it.id == overlay.id } },
                      )
                    }
                  }
                }
              }
            }
            else -> {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Не удалось загрузить изображение для предпросмотра", color = Color.White.copy(alpha = 0.75f))
                Text("Но фильтры и обрезка всё равно доступны", style = MaterialTheme.typography.labelSmall, color = NovaCyan)
              }
            }
          }
        }

        // Tool Controls Tray
        Surface(
          color = Color(0xFF111927),
          shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            when (activeTool) {
              PhotoEditorTool.FILTERS -> {
                LazyRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.testTag("photo_editor_filters_row"),
                ) {
                  items(PhotoFilterPreset.entries) { preset ->
                    FilterChip(
                      selected = selectedFilter == preset,
                      onClick = { selectedFilter = preset },
                      label = { Text(preset.labelRu) },
                      modifier = Modifier.testTag("photo_editor_filter_${preset.name}"),
                    )
                  }
                }
              }
              PhotoEditorTool.DRAW -> {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                  EDITOR_COLOR_SWATCHES.forEach { argb ->
                    val isSel = brushColorArgb == argb
                    Box(
                      modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                          width = if (isSel) 2.5.dp else 1.dp,
                          color = if (isSel) NovaCyan else Color.White.copy(alpha = 0.4f),
                          shape = CircleShape,
                        )
                        .clickable { brushColorArgb = argb }
                        .testTag("photo_editor_brush_color_${argb.toString(16)}"),
                    )
                  }
                  IconButton(
                    onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                    enabled = strokes.isNotEmpty(),
                    modifier = Modifier.testTag("photo_editor_undo_draw"),
                  ) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Отменить штрих", tint = Color.White)
                  }
                  IconButton(
                    onClick = { strokes.clear() },
                    enabled = strokes.isNotEmpty(),
                    modifier = Modifier.testTag("photo_editor_clear_draw"),
                  ) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = "Очистить рисунок", tint = Color.White)
                  }
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Text("Толщина", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
                  Slider(
                    value = brushWidthFactor,
                    onValueChange = { brushWidthFactor = it.coerceIn(0.006f, 0.04f) },
                    valueRange = 0.006f..0.04f,
                    modifier = Modifier.weight(1f).testTag("photo_editor_brush_slider"),
                  )
                }
              }
              PhotoEditorTool.TEXT -> {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "Перетаскивайте текст по фото • Надписей: ${textOverlays.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  Button(
                    onClick = { showAddTextDialog = true },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("photo_editor_add_text_button"),
                  ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Добавить текст")
                  }
                }
              }
              PhotoEditorTool.STICKERS -> {
                Text(
                  text = "Нажмите на стикер чтобы добавить (перетащите по фото, тап — удалить)",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.72f),
                )
                LazyRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.testTag("photo_editor_stickers_row"),
                ) {
                  items(EDITOR_STICKER_STAMPS) { emoji ->
                    Surface(
                      color = Color(0xFF1C273A),
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                          stickerStamps.add(
                            EditorStickerStamp(
                              emoji = emoji,
                              xFrac = 0.35f + ((stickerStamps.size % 4) * 0.1f),
                              yFrac = 0.35f + ((stickerStamps.size % 3) * 0.12f),
                            ),
                          )
                        }
                        .testTag("photo_editor_sticker_pick_$emoji"),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Text(text = emoji, fontSize = 24.sp)
                      }
                    }
                  }
                }
              }
              PhotoEditorTool.CROP -> {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    items(CropAspectMode.entries) { mode ->
                      FilterChip(
                        selected = cropAspect == mode,
                        onClick = { cropAspect = mode },
                        label = { Text(mode.labelRu) },
                        modifier = Modifier.testTag("photo_editor_crop_${mode.name}"),
                      )
                    }
                  }
                  Surface(
                    color = Color(0xFF1C273A),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                      .height(40.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .clickable { rotationDegrees = (rotationDegrees + 90) % 360 }
                      .testTag("photo_editor_rotate_button"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 12.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(Icons.Filled.RotateRight, contentDescription = "Повернуть на 90°", tint = NovaCyan, modifier = Modifier.size(18.dp))
                      Text("${rotationDegrees}°", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                  }
                }
              }
            }

            // Bottom tool switcher tabs
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              PhotoEditorTool.entries.forEach { tool ->
                val selected = activeTool == tool
                val icon = when (tool) {
                  PhotoEditorTool.FILTERS -> Icons.Filled.AutoFixHigh
                  PhotoEditorTool.DRAW -> Icons.Filled.Brush
                  PhotoEditorTool.TEXT -> Icons.Filled.TextFields
                  PhotoEditorTool.STICKERS -> Icons.Filled.EmojiEmotions
                  PhotoEditorTool.CROP -> Icons.Filled.Crop
                }
                Surface(
                  color = if (selected) NovaCyan.copy(alpha = 0.22f) else Color(0xFF1A2232),
                  shape = RoundedCornerShape(14.dp),
                  border = if (selected) BorderStroke(1.dp, NovaCyan) else null,
                  modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { activeTool = tool }
                    .testTag("photo_editor_tool_${tool.name}"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(icon, contentDescription = null, tint = if (selected) NovaCyan else Color.White, modifier = Modifier.size(18.dp))
                    Text(
                      text = tool.labelRu,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      color = if (selected) NovaCyan else Color.White,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddTextDialog) {
    AlertDialog(
      onDismissRequest = { showAddTextDialog = false },
      modifier = Modifier.testTag("photo_editor_text_dialog"),
      title = { Text("Текст на фото", fontWeight = FontWeight.Bold) },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = newTextInput,
            onValueChange = { newTextInput = it.take(80) },
            label = { Text("Введите текст") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("photo_editor_text_input"),
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            EDITOR_COLOR_SWATCHES.forEach { argb ->
              Box(
                modifier = Modifier
                  .size(30.dp)
                  .clip(CircleShape)
                  .background(Color(argb))
                  .border(
                    width = if (newTextColorArgb == argb) 2.5.dp else 1.dp,
                    color = if (newTextColorArgb == argb) NovaCyan else MaterialTheme.colorScheme.outlineVariant,
                    shape = CircleShape,
                  )
                  .clickable { newTextColorArgb = argb },
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Подложка под текстом", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = newTextPillBg, onCheckedChange = { newTextPillBg = it })
          }
          Column {
            Text("Размер: ${newTextSizeSp.roundToInt()} sp", style = MaterialTheme.typography.labelMedium)
            Slider(
              value = newTextSizeSp,
              onValueChange = { newTextSizeSp = it.coerceIn(16f, 38f) },
              valueRange = 16f..38f,
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val clean = newTextInput.trim()
            if (clean.isNotEmpty()) {
              textOverlays.add(
                EditorTextOverlay(
                  text = clean,
                  colorArgb = newTextColorArgb,
                  fontSizeSp = newTextSizeSp,
                  withPillBackground = newTextPillBg,
                ),
              )
            }
            newTextInput = ""
            showAddTextDialog = false
          },
          enabled = newTextInput.isNotBlank(),
          modifier = Modifier.height(48.dp).testTag("photo_editor_confirm_text_button"),
        ) {
          Text("Добавить")
        }
      },
      dismissButton = {
        TextButton(onClick = { showAddTextDialog = false }, modifier = Modifier.height(48.dp)) {
          Text("Отмена")
        }
      },
    )
  }
}
