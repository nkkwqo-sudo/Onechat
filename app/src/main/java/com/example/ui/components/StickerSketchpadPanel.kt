package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CustomStickerItem
import com.example.ui.theme.NovaCyan
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

enum class SketchpadToolMode(val labelRu: String) {
  BRUSH("Кисть"),
  NEON("Неон"),
  ERASER("Ластик"),
}

enum class SketchpadBgMode(val labelRu: String) {
  TRANSPARENT("Прозрачный"),
  DARK("Тёмный"),
  WHITE("Светлый"),
  NEON_GRADIENT("Градиент"),
}

@Immutable
data class SketchStroke(
  val normalizedPoints: List<Offset>,
  val colorArgb: Int,
  val normalizedWidth: Float,
  val isNeon: Boolean = false,
  val isEraser: Boolean = false,
)

private val SKETCHPAD_COLORS = listOf(
  Color(0xFFFFFFFF),
  Color(0xFF06B6D4),
  Color(0xFFEC4899),
  Color(0xFFFACC15),
  Color(0xFF22C55E),
  Color(0xFFF97316),
  Color(0xFF8B5CF6),
  Color(0xFFEF4444),
  Color(0xFF3B82F6),
  Color(0xFF0F172A),
)

/**
 * Renders the current vector sketchpad strokes onto a high-res 512x512 ARGB_8888 bitmap
 * ready to be encoded into a PNG sticker or pushed as a frame into GIF creation.
 */
object StickerSketchpadRenderer {
  fun renderBitmap(
    strokes: List<SketchStroke>,
    bgMode: SketchpadBgMode,
    sizePx: Int = 512,
  ): Bitmap {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)

    when (bgMode) {
      SketchpadBgMode.TRANSPARENT -> Unit
      SketchpadBgMode.DARK -> {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0B1324.toInt() }
        canvas.drawRoundRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), sizePx * 0.16f, sizePx * 0.16f, p)
      }
      SketchpadBgMode.WHITE -> {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF8FAFC.toInt() }
        canvas.drawRoundRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), sizePx * 0.16f, sizePx * 0.16f, p)
      }
      SketchpadBgMode.NEON_GRADIENT -> {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          shader = LinearGradient(
            0f,
            0f,
            sizePx.toFloat(),
            sizePx.toFloat(),
            intArrayOf(0xFF0E7490.toInt(), 0xFF312E81.toInt(), 0xFF86198F.toInt()),
            null,
            Shader.TileMode.CLAMP,
          )
        }
        canvas.drawRoundRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), sizePx * 0.16f, sizePx * 0.16f, p)
      }
    }

    val strokeLayer = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val strokeCanvas = AndroidCanvas(strokeLayer)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeCap = Paint.Cap.ROUND
      strokeJoin = Paint.Join.ROUND
    }

    strokes.forEach { stroke ->
      val pts = stroke.normalizedPoints
      if (pts.isEmpty()) return@forEach
      val widthPx = (stroke.normalizedWidth * sizePx).coerceIn(2f, sizePx * 0.25f)
      if (stroke.isEraser) {
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        paint.maskFilter = null
        paint.color = android.graphics.Color.TRANSPARENT
        paint.strokeWidth = widthPx
      } else if (stroke.isNeon) {
        paint.xfermode = null
        paint.color = stroke.colorArgb
        paint.strokeWidth = widthPx * 1.45f
        paint.maskFilter = BlurMaskFilter(widthPx * 0.85f, BlurMaskFilter.Blur.NORMAL)
        drawStrokeOnAndroidCanvas(strokeCanvas, pts, sizePx, paint, isDot = pts.size == 1, dotRadius = widthPx * 0.65f)

        paint.maskFilter = null
        paint.color = android.graphics.Color.WHITE
        paint.strokeWidth = (widthPx * 0.52f).coerceAtLeast(2f)
        drawStrokeOnAndroidCanvas(strokeCanvas, pts, sizePx, paint, isDot = pts.size == 1, dotRadius = widthPx * 0.28f)
        return@forEach
      } else {
        paint.xfermode = null
        paint.maskFilter = null
        paint.color = stroke.colorArgb
        paint.strokeWidth = widthPx
      }
      drawStrokeOnAndroidCanvas(strokeCanvas, pts, sizePx, paint, isDot = pts.size == 1, dotRadius = widthPx * 0.5f)
    }

    paint.xfermode = null
    paint.maskFilter = null
    canvas.drawBitmap(strokeLayer, 0f, 0f, null)
    strokeLayer.recycle()
    return bmp
  }

  private fun drawStrokeOnAndroidCanvas(
    canvas: AndroidCanvas,
    pts: List<Offset>,
    sizePx: Int,
    paint: Paint,
    isDot: Boolean,
    dotRadius: Float,
  ) {
    if (isDot) {
      val prevStyle = paint.style
      paint.style = Paint.Style.FILL
      canvas.drawCircle(pts[0].x * sizePx, pts[0].y * sizePx, dotRadius, paint)
      paint.style = prevStyle
      return
    }
    val path = AndroidPath()
    path.moveTo(pts[0].x * sizePx, pts[0].y * sizePx)
    for (i in 1 until pts.size) {
      val prev = pts[i - 1]
      val cur = pts[i]
      val midX = ((prev.x + cur.x) * 0.5f) * sizePx
      val midY = ((prev.y + cur.y) * 0.5f) * sizePx
      path.quadTo(prev.x * sizePx, prev.y * sizePx, midX, midY)
    }
    val last = pts.last()
    path.lineTo(last.x * sizePx, last.y * sizePx)
    canvas.drawPath(path, paint)
  }

  fun encodeStickerPngBase64(
    strokes: List<SketchStroke>,
    bgMode: SketchpadBgMode,
  ): String {
    val bmp = renderBitmap(strokes, bgMode, sizePx = 512)
    return try {
      val out = ByteArrayOutputStream()
      bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
      var bytes = out.toByteArray()
      if (bytes.size > 340_000) {
        val scaled = Bitmap.createScaledBitmap(bmp, 320, 320, true)
        val out2 = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.WEBP, 88, out2)
        bytes = out2.toByteArray()
        scaled.recycle()
      }
      Base64.encodeToString(bytes, Base64.NO_WRAP)
    } finally {
      bmp.recycle()
    }
  }
}

/**
 * Interactive freehand Sketchpad embedded in Sticker Studio for drawing custom hand-made stickers
 * and optionally sending them as animation frames to the GIF builder.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StickerSketchpadPanel(
  defaultLabel: String = "Рисунок",
  compact: Boolean = false,
  onAddSticker: (CustomStickerItem) -> Unit,
  onSendBitmapToAnimFrame: ((Bitmap, String) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  var toolMode by remember { mutableStateOf(SketchpadToolMode.BRUSH) }
  var bgMode by remember { mutableStateOf(SketchpadBgMode.TRANSPARENT) }
  var selectedColor by remember { mutableStateOf(SKETCHPAD_COLORS[1]) }
  var strokeWidthDp by remember { mutableFloatStateOf(10f) }
  var showGrid by remember { mutableStateOf(true) }
  var stickerLabel by remember(defaultLabel) { mutableStateOf(defaultLabel.ifBlank { "Рисунок" }.take(24)) }
  var canvasSizePx by remember { mutableStateOf(IntSize(1, 1)) }
  var statusHint by remember { mutableStateOf<String?>(null) }

  val strokes = remember { mutableStateListOf<SketchStroke>() }
  val activePoints = remember { mutableStateListOf<Offset>() }
  var revision by remember { mutableIntStateOf(0) }

  fun norm(pos: Offset): Offset {
    val w = canvasSizePx.width.coerceAtLeast(1).toFloat()
    val h = canvasSizePx.height.coerceAtLeast(1).toFloat()
    return Offset((pos.x / w).coerceIn(0f, 1f), (pos.y / h).coerceIn(0f, 1f))
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("sticker_sketchpad_panel"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = "Скетчпад стикеров (рисование от руки)",
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
    )

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      SketchpadToolMode.entries.forEach { mode ->
        FilterChip(
          selected = toolMode == mode,
          onClick = { toolMode = mode },
          label = { Text(mode.labelRu) },
          leadingIcon = {
            Icon(
              imageVector = when (mode) {
                SketchpadToolMode.BRUSH -> Icons.Filled.Brush
                SketchpadToolMode.NEON -> Icons.Filled.AutoAwesome
                SketchpadToolMode.ERASER -> Icons.Filled.DeleteSweep
              },
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("sketchpad_tool_${mode.name}"),
        )
      }
      FilterChip(
        selected = showGrid,
        onClick = { showGrid = !showGrid },
        label = { Text("Сетка") },
        leadingIcon = { Icon(Icons.Filled.GridOn, contentDescription = null, modifier = Modifier.size(16.dp)) },
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("sketchpad_grid_toggle"),
      )
    }

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      SketchpadBgMode.entries.forEach { bg ->
        FilterChip(
          selected = bgMode == bg,
          onClick = { bgMode = bg },
          label = { Text(bg.labelRu) },
          modifier = Modifier.testTag("sketchpad_bg_${bg.name}"),
        )
      }
    }

    // Color swatches with >= 48.dp touch targets
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(2.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      SKETCHPAD_COLORS.forEachIndexed { idx, color ->
        val isSelected = selectedColor == color && toolMode != SketchpadToolMode.ERASER
        Box(
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable {
              selectedColor = color
              if (toolMode == SketchpadToolMode.ERASER) {
                toolMode = SketchpadToolMode.BRUSH
              }
            }
            .testTag("sketchpad_color_$idx"),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier = Modifier
              .size(28.dp)
              .clip(CircleShape)
              .background(color)
              .border(
                width = if (isSelected) 2.5.dp else 1.dp,
                color = if (isSelected) NovaCyan else Color.White.copy(alpha = 0.45f),
                shape = CircleShape,
              ),
            contentAlignment = Alignment.Center,
          ) {
            if (isSelected) {
              Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Выбранный цвет",
                tint = if (color == Color(0xFFFFFFFF) || color == Color(0xFFFACC15)) Color.Black else Color.White,
                modifier = Modifier.size(14.dp),
              )
            }
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = "Толщина: ${strokeWidthDp.roundToInt()} px",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Slider(
        value = strokeWidthDp,
        onValueChange = { strokeWidthDp = it },
        valueRange = 3f..32f,
        modifier = Modifier
          .weight(1f)
          .testTag("sketchpad_width_slider"),
      )
    }

    val canvasMaxSide = if (compact) 250.dp else 300.dp
    BoxWithConstraints(
      modifier = Modifier.fillMaxWidth(),
      contentAlignment = Alignment.Center,
    ) {
      val side = maxWidth.coerceAtMost(canvasMaxSide)
      val bgMod = when (bgMode) {
        SketchpadBgMode.TRANSPARENT -> Modifier.background(Color(0xFF141D2F).copy(alpha = 0.55f))
        SketchpadBgMode.DARK -> Modifier.background(Color(0xFF0B1324))
        SketchpadBgMode.WHITE -> Modifier.background(Color(0xFFF8FAFC))
        SketchpadBgMode.NEON_GRADIENT -> Modifier.background(
          Brush.linearGradient(listOf(Color(0xFF0E7490), Color(0xFF312E81), Color(0xFF86198F))),
        )
      }
      Box(
        modifier = Modifier
          .size(side)
          .aspectRatio(1f)
          .clip(RoundedCornerShape(24.dp))
          .then(bgMod)
          .border(1.2.dp, NovaCyan.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
          .onSizeChanged { canvasSizePx = it }
          .pointerInput(toolMode, selectedColor, strokeWidthDp) {
            detectTapGestures { tapOffset ->
              val n = norm(tapOffset)
              val wNorm = (strokeWidthDp / side.toPx()).coerceIn(0.008f, 0.22f)
              strokes.add(
                SketchStroke(
                  normalizedPoints = listOf(n),
                  colorArgb = selectedColor.toArgb(),
                  normalizedWidth = wNorm,
                  isNeon = toolMode == SketchpadToolMode.NEON,
                  isEraser = toolMode == SketchpadToolMode.ERASER,
                ),
              )
              revision++
              statusHint = null
            }
          }
          .pointerInput(toolMode, selectedColor, strokeWidthDp) {
            detectDragGestures(
              onDragStart = { startOffset ->
                activePoints.clear()
                activePoints.add(norm(startOffset))
                revision++
              },
              onDrag = { change, _ ->
                change.consume()
                activePoints.add(norm(change.position))
                revision++
              },
              onDragEnd = {
                if (activePoints.isNotEmpty()) {
                  val wNorm = (strokeWidthDp / side.toPx()).coerceIn(0.008f, 0.22f)
                  strokes.add(
                    SketchStroke(
                      normalizedPoints = activePoints.toList(),
                      colorArgb = selectedColor.toArgb(),
                      normalizedWidth = wNorm,
                      isNeon = toolMode == SketchpadToolMode.NEON,
                      isEraser = toolMode == SketchpadToolMode.ERASER,
                    ),
                  )
                  activePoints.clear()
                  revision++
                  statusHint = null
                }
              },
              onDragCancel = {
                activePoints.clear()
                revision++
              },
            )
          }
          .testTag("sketchpad_canvas"),
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          @Suppress("UNUSED_VARIABLE")
          val redrawTrigger = revision
          if (bgMode == SketchpadBgMode.TRANSPARENT) {
            val step = size.width / 8f
            for (r in 0 until 8) {
              for (c in 0 until 8) {
                if ((r + c) % 2 == 0) {
                  drawRect(
                    color = Color.White.copy(alpha = 0.06f),
                    topLeft = Offset(c * step, r * step),
                    size = androidx.compose.ui.geometry.Size(step, step),
                  )
                }
              }
            }
          }
          if (showGrid) {
            val third = size.width / 3f
            val gridColor = if (bgMode == SketchpadBgMode.WHITE) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.14f)
            drawLine(gridColor, Offset(third, 0f), Offset(third, size.height), strokeWidth = 1f)
            drawLine(gridColor, Offset(third * 2f, 0f), Offset(third * 2f, size.height), strokeWidth = 1f)
            drawLine(gridColor, Offset(0f, third), Offset(size.width, third), strokeWidth = 1f)
            drawLine(gridColor, Offset(0f, third * 2f), Offset(size.width, third * 2f), strokeWidth = 1f)
          }

          fun drawSingleStroke(s: SketchStroke) {
            if (s.normalizedPoints.isEmpty()) return
            val wPx = (s.normalizedWidth * size.width).coerceIn(2f, size.width * 0.22f)
            val drawColor = when {
              s.isEraser && bgMode == SketchpadBgMode.WHITE -> Color(0xFFF8FAFC)
              s.isEraser && bgMode == SketchpadBgMode.DARK -> Color(0xFF0B1324)
              s.isEraser -> Color(0xFF141D2F)
              else -> Color(s.colorArgb)
            }
            if (s.normalizedPoints.size == 1) {
              val pt = Offset(s.normalizedPoints[0].x * size.width, s.normalizedPoints[0].y * size.height)
              if (s.isNeon) {
                drawCircle(drawColor.copy(alpha = 0.45f), radius = wPx * 0.85f, center = pt)
                drawCircle(Color.White, radius = wPx * 0.3f, center = pt)
              } else {
                drawCircle(drawColor, radius = wPx * 0.5f, center = pt)
              }
              return
            }
            val path = Path().apply {
              moveTo(s.normalizedPoints[0].x * size.width, s.normalizedPoints[0].y * size.height)
              for (i in 1 until s.normalizedPoints.size) {
                val p0 = s.normalizedPoints[i - 1]
                val p1 = s.normalizedPoints[i]
                quadraticTo(
                  p0.x * size.width,
                  p0.y * size.height,
                  ((p0.x + p1.x) * 0.5f) * size.width,
                  ((p0.y + p1.y) * 0.5f) * size.height,
                )
              }
              val last = s.normalizedPoints.last()
              lineTo(last.x * size.width, last.y * size.height)
            }
            if (s.isNeon) {
              drawPath(
                path = path,
                color = drawColor.copy(alpha = 0.48f),
                style = Stroke(width = wPx * 1.55f, cap = StrokeCap.Round, join = StrokeJoin.Round),
              )
              drawPath(
                path = path,
                color = Color.White,
                style = Stroke(width = (wPx * 0.52f).coerceAtLeast(2f), cap = StrokeCap.Round, join = StrokeJoin.Round),
              )
            } else {
              drawPath(
                path = path,
                color = drawColor,
                style = Stroke(width = wPx, cap = StrokeCap.Round, join = StrokeJoin.Round),
              )
            }
          }

          strokes.forEach { drawSingleStroke(it) }
          if (activePoints.isNotEmpty()) {
            val previewNorm = (strokeWidthDp / size.width.coerceAtLeast(1f)).coerceIn(0.008f, 0.22f)
            drawSingleStroke(
              SketchStroke(
                normalizedPoints = activePoints,
                colorArgb = selectedColor.toArgb(),
                normalizedWidth = previewNorm,
                isNeon = toolMode == SketchpadToolMode.NEON,
                isEraser = toolMode == SketchpadToolMode.ERASER,
              ),
            )
          }
        }

        if (strokes.isEmpty() && activePoints.isEmpty()) {
          Text(
            text = "Проведите пальцем, чтобы нарисовать стикер",
            style = MaterialTheme.typography.labelSmall,
            color = if (bgMode == SketchpadBgMode.WHITE) Color.Black.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.55f),
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .padding(bottom = 12.dp),
          )
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = {
          if (strokes.isNotEmpty()) {
            strokes.removeAt(strokes.lastIndex)
            revision++
          }
        },
        enabled = strokes.isNotEmpty(),
        modifier = Modifier
          .weight(1f)
          .heightIn(min = 48.dp)
          .testTag("sketchpad_undo_button"),
      ) {
        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Назад")
      }
      OutlinedButton(
        onClick = {
          strokes.clear()
          activePoints.clear()
          revision++
        },
        enabled = strokes.isNotEmpty(),
        modifier = Modifier
          .weight(1f)
          .heightIn(min = 48.dp)
          .testTag("sketchpad_clear_button"),
      ) {
        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Очистить")
      }
    }

    OutlinedTextField(
      value = stickerLabel,
      onValueChange = { stickerLabel = it.take(24) },
      label = { Text("Подпись рисунка") },
      singleLine = true,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("sketchpad_label_input"),
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Button(
        onClick = {
          val b64 = StickerSketchpadRenderer.encodeStickerPngBase64(strokes.toList(), bgMode)
          val item = CustomStickerItem(
            id = "sketch_${System.currentTimeMillis()}",
            label = stickerLabel.trim().ifBlank { "Рисунок" }.take(24),
            emoji = "🖌️",
            inlineBase64 = b64,
            isAnimated = false,
          )
          onAddSticker(item)
          statusHint = "Рисунок «${item.label}» добавлен как стикер"
        },
        enabled = strokes.isNotEmpty(),
        modifier = Modifier
          .weight(1f)
          .heightIn(min = 48.dp)
          .testTag("sketchpad_add_sticker_button"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Добавить стикер", maxLines = 1, overflow = TextOverflow.Ellipsis)
      }

      if (onSendBitmapToAnimFrame != null) {
        OutlinedButton(
          onClick = {
            val bmp = StickerSketchpadRenderer.renderBitmap(strokes.toList(), bgMode, sizePx = 512)
            onSendBitmapToAnimFrame(bmp, stickerLabel.trim().ifBlank { "Кадр" }.take(24))
            statusHint = "Рисунок отправлен кадром в GIF-конструктор"
          },
          enabled = strokes.isNotEmpty(),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("sketchpad_to_gif_frame_button"),
        ) {
          Icon(Icons.Filled.MovieCreation, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Кадр GIF")
        }
      }
    }

    if (!statusHint.isNullOrBlank()) {
      Text(
        text = statusHint!!,
        style = MaterialTheme.typography.labelSmall,
        color = NovaCyan,
        modifier = Modifier.testTag("sketchpad_status_text"),
      )
    }
  }
}
