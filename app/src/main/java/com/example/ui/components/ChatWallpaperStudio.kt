package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.ChatBubbleAccent
import com.example.data.model.ChatBubbleShapeStyle
import com.example.data.model.ChatFontScale
import com.example.data.model.ChatWallpaperPattern
import com.example.data.model.ChatWallpaperResolver
import com.example.data.model.ChatWallpaperTheme
import com.example.ui.theme.ChatCanvasDarkBottom
import com.example.ui.theme.ChatCanvasDarkTop
import com.example.ui.theme.ChatCanvasLightBottom
import com.example.ui.theme.ChatCanvasLightTop
import com.example.ui.theme.IncomingBubbleDark
import com.example.ui.theme.IncomingBubbleLight
import com.example.ui.theme.NovaCyan
import java.io.File
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

fun buildDirectionalWallpaperBrush(
  startColor: Color,
  endColor: Color,
  direction: Int,
  widthPx: Float,
  heightPx: Float,
): Brush {
  val w = widthPx.coerceAtLeast(1f)
  val h = heightPx.coerceAtLeast(1f)
  return when (direction.coerceIn(0, 3)) {
    1 -> Brush.linearGradient(
      colors = listOf(startColor, endColor),
      start = Offset.Zero,
      end = Offset(w, h),
    )
    2 -> Brush.horizontalGradient(
      colors = listOf(startColor, endColor),
      startX = 0f,
      endX = w,
    )
    3 -> Brush.radialGradient(
      colors = listOf(startColor, endColor),
      center = Offset(w * 0.5f, h * 0.42f),
      radius = max(w, h) * 0.78f,
    )
    else -> Brush.verticalGradient(
      colors = listOf(startColor, endColor),
      startY = 0f,
      endY = h,
    )
  }
}

fun DrawScope.drawChatWallpaperPattern(
  pattern: ChatWallpaperPattern,
  baseColor: Color,
  opacityPercent: Int,
  isDarkTheme: Boolean,
  detailLevel: Int = 2,
) {
  if (pattern == ChatWallpaperPattern.NONE) return
  val lowDetail = detailLevel <= 1
  val densityScale = if (lowDetail) 1.5f else 1f
  val strength = (opacityPercent.coerceIn(15, 100) / 100f)
  val baseLineAlpha = if (isDarkTheme) 0.14f else 0.12f
  val lineColor = baseColor.copy(alpha = (baseLineAlpha * (0.45f + strength)).coerceIn(0.04f, 0.28f))
  val minorLineColor = baseColor.copy(alpha = (baseLineAlpha * 0.45f * (0.45f + strength)).coerceIn(0.02f, 0.14f))

  when (pattern) {
    ChatWallpaperPattern.NONE -> Unit
    ChatWallpaperPattern.DOTS -> {
      val step = (40f * densityScale).dp.toPx()
      val r = 1.9.dp.toPx()
      var row = 0
      var y = step * 0.5f
      while (y < size.height) {
        val offsetX = if (row % 2 == 0) 0f else step * 0.5f
        var x = step * 0.4f + offsetX
        while (x < size.width) {
          drawCircle(color = lineColor, radius = r, center = Offset(x, y))
          x += step
        }
        y += step
        row++
      }
    }
    ChatWallpaperPattern.GRID -> {
      val step = (28f * densityScale).dp.toPx()
      val strokePx = 1.dp.toPx()
      var x = 0f
      var col = 0
      while (x <= size.width) {
        drawLine(
          color = if (col % 4 == 0) lineColor else minorLineColor,
          start = Offset(x, 0f),
          end = Offset(x, size.height),
          strokeWidth = if (col % 4 == 0) strokePx * 1.35f else strokePx * 0.85f,
        )
        x += step
        col++
      }
      var y = 0f
      var row = 0
      while (y <= size.height) {
        drawLine(
          color = if (row % 4 == 0) lineColor else minorLineColor,
          start = Offset(0f, y),
          end = Offset(size.width, y),
          strokeWidth = if (row % 4 == 0) strokePx * 1.35f else strokePx * 0.85f,
        )
        y += step
        row++
      }
    }
    ChatWallpaperPattern.DIAGONAL -> {
      val step = (26f * densityScale).dp.toPx()
      val strokePx = 1.dp.toPx()
      var offset = -size.height
      while (offset < size.width) {
        drawLine(
          color = lineColor,
          start = Offset(offset, 0f),
          end = Offset(offset + size.height, size.height),
          strokeWidth = strokePx,
        )
        offset += step
      }
    }
    ChatWallpaperPattern.MATRIX -> {
      val minorStep = (18f * densityScale).dp.toPx()
      val majorStep = minorStep * 3f
      val strokePx = 0.85.dp.toPx()
      var x = 0f
      while (x <= size.width) {
        drawLine(minorLineColor, Offset(x, 0f), Offset(x, size.height), strokePx)
        x += if (lowDetail) majorStep else minorStep
      }
      var y = 0f
      while (y <= size.height) {
        drawLine(minorLineColor, Offset(0f, y), Offset(size.width, y), strokePx)
        y += if (lowDetail) majorStep else minorStep
      }
      var mx = 0f
      while (mx <= size.width) {
        var my = 0f
        while (my <= size.height) {
          drawCircle(color = lineColor, radius = 1.8.dp.toPx(), center = Offset(mx, my))
          my += majorStep
        }
        mx += majorStep
      }
    }
    ChatWallpaperPattern.WAVES -> {
      val waveSpacing = (36f * densityScale).dp.toPx()
      val halfPeriod = (44f * densityScale).dp.toPx()
      val amplitude = 11.dp.toPx()
      val strokePx = 1.15.dp.toPx()
      val path = Path()
      var row = 0
      var y = waveSpacing * 0.5f
      while (y < size.height + waveSpacing) {
        path.reset()
        var x = if (row % 2 == 0) -halfPeriod else 0f
        path.moveTo(x, y)
        var up = true
        while (x < size.width + halfPeriod) {
          val nextX = x + halfPeriod
          val ctrlX = x + halfPeriod * 0.5f
          val ctrlY = y + if (up) -amplitude else amplitude
          path.quadraticTo(ctrlX, ctrlY, nextX, y)
          x = nextX
          up = !up
        }
        drawPath(
          path = path,
          color = if (row % 2 == 0) lineColor else minorLineColor,
          style = Stroke(width = strokePx),
        )
        y += waveSpacing
        row++
      }
    }
    ChatWallpaperPattern.HEXAGON -> {
      val radius = (22f * densityScale).dp.toPx()
      val dx = radius * 1.5f
      val dy = radius * 1.7320508f
      val strokePx = 0.95.dp.toPx()
      val hexPath = Path()
      var col = 0
      var cx = 0f
      while (cx < size.width + radius) {
        var cy = if (col % 2 == 0) 0f else dy * 0.5f
        while (cy < size.height + radius) {
          hexPath.reset()
          for (i in 0 until 6) {
            val angle = Math.toRadians((60.0 * i)).toFloat()
            val px = cx + radius * cos(angle)
            val py = cy + radius * sin(angle)
            if (i == 0) hexPath.moveTo(px, py) else hexPath.lineTo(px, py)
          }
          hexPath.close()
          drawPath(
            path = hexPath,
            color = minorLineColor,
            style = Stroke(width = strokePx),
          )
          cy += dy
        }
        cx += dx
        col++
      }
    }
    ChatWallpaperPattern.STARS -> {
      val cell = (54f * densityScale).dp.toPx()
      val sparkRadius = 3.2.dp.toPx()
      val dustRadius = 1.3.dp.toPx()
      var row = 0
      var y = cell * 0.45f
      while (y < size.height) {
        var col = 0
        var x = cell * 0.35f
        while (x < size.width) {
          val seed = ((row * 31 + col * 17) and 0xFF)
          val jx = ((seed % 11) - 5) * 2.2f
          val jy = (((seed / 11) % 11) - 5) * 2.2f
          val cx = x + jx
          val cy = y + jy
          if ((row + col) % 3 == 0) {
            drawLine(lineColor, Offset(cx - sparkRadius, cy), Offset(cx + sparkRadius, cy), 1.1.dp.toPx())
            drawLine(lineColor, Offset(cx, cy - sparkRadius), Offset(cx, cy + sparkRadius), 1.1.dp.toPx())
          } else {
            drawCircle(
              color = if (seed % 2 == 0) lineColor else minorLineColor,
              radius = dustRadius,
              center = Offset(cx, cy),
            )
          }
          x += cell
          col++
        }
        y += cell
        row++
      }
    }
  }
}

@Composable
fun ChatWallpaperBackgroundLayer(
  wallpaperRaw: String,
  customImagePath: String,
  dimPercent: Int,
  pattern: ChatWallpaperPattern,
  patternOpacity: Int,
  defaultTheme: ChatWallpaperTheme,
  isDarkTheme: Boolean,
  primaryColor: Color,
  detailLevel: Int = 2,
  modifier: Modifier = Modifier,
) {
  val customSpec = remember(wallpaperRaw) { ChatWallpaperResolver.parseCustomGradient(wallpaperRaw) }
  val isCustomImage = remember(wallpaperRaw, customImagePath) {
    ChatWallpaperResolver.isCustomImageRaw(wallpaperRaw) &&
      customImagePath.isNotBlank() &&
      File(customImagePath).exists()
  }
  val bgColors = remember(wallpaperRaw, defaultTheme, isDarkTheme) {
    ChatWallpaperResolver.resolveBackgroundColors(
      rawWallpaperTheme = wallpaperRaw,
      defaultTheme = defaultTheme,
      isDarkTheme = isDarkTheme,
    )
  }
  val effectiveBgIsDark = remember(wallpaperRaw, bgColors, isDarkTheme, isCustomImage) {
    when {
      isCustomImage -> true
      wallpaperRaw == ChatWallpaperTheme.DEFAULT.name -> isDarkTheme
      else -> ChatWallpaperResolver.isColorDark(bgColors.first)
    }
  }
  val patternBaseColor = remember(effectiveBgIsDark, wallpaperRaw, pattern, primaryColor) {
    if (effectiveBgIsDark) {
      if (wallpaperRaw == ChatWallpaperTheme.GRID_BLUEPRINT.name || pattern == ChatWallpaperPattern.GRID) {
        Color(0xFF7DD3FC)
      } else {
        primaryColor
      }
    } else {
      if (wallpaperRaw == ChatWallpaperTheme.GRID_BLUEPRINT.name || pattern == ChatWallpaperPattern.GRID) {
        Color(0xFF1D4ED8)
      } else {
        primaryColor
      }
    }
  }

  Box(modifier = modifier) {
    if (isCustomImage) {
      AsyncImage(
        model = File(customImagePath),
        contentDescription = "Пользовательский фон чата",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      val scrimAlpha = (dimPercent.coerceIn(0, 75) / 100f)
      if (scrimAlpha > 0f) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = scrimAlpha)),
        )
      }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
      if (!isCustomImage) {
        val startColor = if (wallpaperRaw == ChatWallpaperTheme.DEFAULT.name) {
          if (effectiveBgIsDark) ChatCanvasDarkTop else ChatCanvasLightTop
        } else {
          Color(bgColors.first)
        }
        if (detailLevel <= 0) {
          drawRect(color = startColor)
        } else {
          val endColor = if (wallpaperRaw == ChatWallpaperTheme.DEFAULT.name) {
            if (effectiveBgIsDark) ChatCanvasDarkBottom else ChatCanvasLightBottom
          } else {
            Color(bgColors.second)
          }
          val brush = buildDirectionalWallpaperBrush(
            startColor = startColor,
            endColor = endColor,
            direction = customSpec?.direction ?: 0,
            widthPx = size.width,
            heightPx = size.height,
          )
          drawRect(brush = brush)
          val dimAlpha = (dimPercent.coerceIn(0, 75) / 100f) * 0.45f
          if (dimAlpha > 0.01f && wallpaperRaw != ChatWallpaperTheme.DEFAULT.name) {
            drawRect(color = Color.Black.copy(alpha = dimAlpha))
          }
        }
      }
      if (detailLevel > 0) {
        drawChatWallpaperPattern(
          pattern = pattern,
          baseColor = patternBaseColor,
          opacityPercent = patternOpacity,
          isDarkTheme = effectiveBgIsDark,
          detailLevel = detailLevel,
        )
      }
    }
  }
}

private enum class WallpaperSourceTab(val labelRu: String) {
  THEMES("Темы"),
  CUSTOM_GRADIENT("Свой градиент"),
  SOLID("Сплошной"),
  IMAGE("Своё фото"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatWallpaperStudioSection(
  wallpaperRaw: String,
  customImagePath: String,
  imageTokenKey: String,
  dimPercent: Int,
  pattern: ChatWallpaperPattern,
  patternOpacity: Int,
  bubbleTransparency: Boolean,
  accent: ChatBubbleAccent,
  shapeStyle: ChatBubbleShapeStyle,
  fontScale: ChatFontScale,
  isDarkTheme: Boolean,
  tagPrefix: String,
  showLivePreview: Boolean = true,
  showDimSliderAlways: Boolean = false,
  onWallpaperRawChange: (String) -> Unit,
  onPatternSuggested: (ChatWallpaperPattern) -> Unit = {},
  onPickImageUri: (Uri) -> Unit,
  onClearImage: () -> Unit,
  onDimPercentChange: (Int) -> Unit,
) {
  val initialTab = remember(wallpaperRaw) {
    when {
      ChatWallpaperResolver.isCustomImageRaw(wallpaperRaw) -> WallpaperSourceTab.IMAGE
      ChatWallpaperResolver.isCustomGradientRaw(wallpaperRaw) -> WallpaperSourceTab.CUSTOM_GRADIENT
      ChatWallpaperResolver.isSolidColorRaw(wallpaperRaw) -> WallpaperSourceTab.SOLID
      else -> WallpaperSourceTab.THEMES
    }
  }
  var activeTab by remember { mutableStateOf(initialTab) }

  val parsedGrad = remember(wallpaperRaw) { ChatWallpaperResolver.parseCustomGradient(wallpaperRaw) }
  val initialGradStartHsv = remember(parsedGrad) {
    ChatWallpaperResolver.argbToHsv(
      parsedGrad?.startArgb ?: ChatWallpaperResolver.CURATED_CUSTOM_GRADIENT_SEEDS.first().second,
    )
  }
  val initialGradEndHsv = remember(parsedGrad) {
    ChatWallpaperResolver.argbToHsv(
      parsedGrad?.endArgb ?: ChatWallpaperResolver.CURATED_CUSTOM_GRADIENT_SEEDS.first().third,
    )
  }
  var gradStartHue by remember { mutableFloatStateOf(initialGradStartHsv[0]) }
  var gradStartSat by remember { mutableFloatStateOf(initialGradStartHsv[1]) }
  var gradStartVal by remember { mutableFloatStateOf(initialGradStartHsv[2].coerceIn(0.08f, 0.96f)) }
  var gradEndHue by remember { mutableFloatStateOf(initialGradEndHsv[0]) }
  var gradEndSat by remember { mutableFloatStateOf(initialGradEndHsv[1]) }
  var gradEndVal by remember { mutableFloatStateOf(initialGradEndHsv[2].coerceIn(0.08f, 0.96f)) }
  var gradDirection by remember { mutableIntStateOf(parsedGrad?.direction ?: 1) }

  val initialSolidArgb = remember(wallpaperRaw) { ChatWallpaperResolver.parseSolidColorArgb(wallpaperRaw) }
  val initialSolidHsv = remember(initialSolidArgb) {
    ChatWallpaperResolver.argbToHsv(
      initialSolidArgb ?: ChatWallpaperResolver.CURATED_SOLID_COLORS.first().second,
    )
  }
  var solidHue by remember { mutableFloatStateOf(initialSolidHsv[0]) }
  var solidSat by remember { mutableFloatStateOf(initialSolidHsv[1]) }
  var solidVal by remember { mutableFloatStateOf(initialSolidHsv[2].coerceIn(0.08f, 0.96f)) }

  val activeGradStartArgb = ChatWallpaperResolver.hsvToArgb(gradStartHue, gradStartSat, gradStartVal)
  val activeGradEndArgb = ChatWallpaperResolver.hsvToArgb(gradEndHue, gradEndSat, gradEndVal)
  val activeSolidArgb = ChatWallpaperResolver.hsvToArgb(solidHue, solidSat, solidVal)

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      activeTab = WallpaperSourceTab.IMAGE
      onPickImageUri(uri)
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    if (showLivePreview) {
      val previewBubbleAlpha = if (bubbleTransparency) 0.85f else 1f
      val basePreviewStart =
        if (accent == ChatBubbleAccent.DEFAULT) MaterialTheme.colorScheme.primary
        else Color(accent.startHex(isDarkTheme))
      val basePreviewEnd =
        if (accent == ChatBubbleAccent.DEFAULT) MaterialTheme.colorScheme.primary
        else Color(accent.endHex(isDarkTheme))
      val outgoingPreviewShape = RoundedCornerShape(
        topStart = shapeStyle.outerDp.dp,
        topEnd = shapeStyle.outerDp.dp,
        bottomStart = shapeStyle.outerDp.dp,
        bottomEnd = shapeStyle.innerDp.dp,
      )
      val outgoingPreviewBrush = Brush.linearGradient(
        listOf(
          basePreviewStart.copy(alpha = previewBubbleAlpha),
          basePreviewEnd.copy(alpha = previewBubbleAlpha),
        ),
      )
      val incomingPreviewColor = (if (isDarkTheme) IncomingBubbleDark else IncomingBubbleLight)
        .let { if (bubbleTransparency) it.copy(alpha = 0.80f) else it }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(126.dp)
          .clip(RoundedCornerShape(18.dp))
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
      ) {
        ChatWallpaperBackgroundLayer(
          wallpaperRaw = wallpaperRaw,
          customImagePath = customImagePath,
          dimPercent = dimPercent,
          pattern = pattern,
          patternOpacity = patternOpacity,
          defaultTheme = ChatWallpaperTheme.DEFAULT,
          isDarkTheme = isDarkTheme,
          primaryColor = MaterialTheme.colorScheme.primary,
          modifier = Modifier.fillMaxSize(),
        )
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Surface(
            color = incomingPreviewColor,
            shape = RoundedCornerShape(
              topStart = shapeStyle.outerDp.dp,
              topEnd = shapeStyle.outerDp.dp,
              bottomStart = shapeStyle.innerDp.dp,
              bottomEnd = shapeStyle.outerDp.dp,
            ),
          ) {
            Text(
              text = "Привет! Как смотрится новый фон?",
              fontSize = 13.sp * fontScale.multiplier,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            )
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Surface(
              color = Color.Transparent,
              shape = outgoingPreviewShape,
              modifier = Modifier.background(brush = outgoingPreviewBrush, shape = outgoingPreviewShape),
            ) {
              Text(
                text = "Круто! ${accent.labelRu}",
                color = Color.White,
                fontSize = 13.sp * fontScale.multiplier,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
              )
            }
          }
        }
      }
    }

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      FilterChip(
        selected = activeTab == WallpaperSourceTab.THEMES,
        onClick = {
          activeTab = WallpaperSourceTab.THEMES
          if (ChatWallpaperResolver.isSolidColorRaw(wallpaperRaw) ||
            ChatWallpaperResolver.isCustomGradientRaw(wallpaperRaw) ||
            ChatWallpaperResolver.isCustomImageRaw(wallpaperRaw)
          ) {
            onWallpaperRawChange(ChatWallpaperTheme.MIDNIGHT_AURORA.name)
          }
        },
        leadingIcon = { Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(16.dp)) },
        label = { Text("Темы (${ChatWallpaperTheme.entries.size})") },
        modifier = Modifier.testTag("${tagPrefix}_mode_gradients"),
      )
      FilterChip(
        selected = activeTab == WallpaperSourceTab.CUSTOM_GRADIENT,
        onClick = {
          activeTab = WallpaperSourceTab.CUSTOM_GRADIENT
          onWallpaperRawChange(
            ChatWallpaperResolver.encodeCustomGradient(activeGradStartArgb, activeGradEndArgb, gradDirection),
          )
        },
        leadingIcon = { Icon(Icons.Filled.Gradient, contentDescription = null, modifier = Modifier.size(16.dp)) },
        label = { Text("Свой градиент") },
        modifier = Modifier.testTag("${tagPrefix}_mode_custom_gradient"),
      )
      FilterChip(
        selected = activeTab == WallpaperSourceTab.SOLID,
        onClick = {
          activeTab = WallpaperSourceTab.SOLID
          onWallpaperRawChange(ChatWallpaperResolver.encodeSolidColor(activeSolidArgb))
        },
        label = { Text("Сплошной цвет") },
        modifier = Modifier.testTag("${tagPrefix}_mode_solid"),
      )
      FilterChip(
        selected = activeTab == WallpaperSourceTab.IMAGE,
        onClick = {
          activeTab = WallpaperSourceTab.IMAGE
          if (customImagePath.isNotBlank() && File(customImagePath).exists()) {
            onWallpaperRawChange(ChatWallpaperResolver.encodeCustomImageToken(imageTokenKey))
          }
        },
        leadingIcon = { Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
        label = { Text("Своё фото") },
        modifier = Modifier.testTag("${tagPrefix}_mode_image"),
      )
    }

    when (activeTab) {
      WallpaperSourceTab.THEMES -> {
        val currentTheme = ChatWallpaperTheme.fromRaw(wallpaperRaw)
        val previewPatternColor = if (isDarkTheme) Color(0xFF7DD3FC) else Color(0xFF1D4ED8)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(ChatWallpaperTheme.entries) { wp ->
            val selected = !ChatWallpaperResolver.isCustomGradientRaw(wallpaperRaw) &&
              !ChatWallpaperResolver.isSolidColorRaw(wallpaperRaw) &&
              !ChatWallpaperResolver.isCustomImageRaw(wallpaperRaw) &&
              currentTheme == wp
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                  onWallpaperRawChange(wp.name)
                  wp.preferredPattern?.let(onPatternSuggested)
                }
                .padding(4.dp)
                .testTag("${tagPrefix}_wallpaper_${wp.name}"),
            ) {
              Box(
                modifier = Modifier
                  .size(46.dp)
                  .clip(CircleShape)
                  .background(
                    Brush.linearGradient(
                      listOf(
                        Color(if (isDarkTheme) wp.startHexDark else wp.startHexLight),
                        Color(if (isDarkTheme) wp.endHexDark else wp.endHexLight),
                      ),
                    ),
                  )
                  .drawBehind {
                    val p = wp.preferredPattern ?: ChatWallpaperPattern.NONE
                    if (p != ChatWallpaperPattern.NONE) {
                      drawChatWallpaperPattern(p, previewPatternColor, 70, isDarkTheme)
                    }
                  }
                  .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = CircleShape,
                  ),
                contentAlignment = Alignment.Center,
              ) {
                if (selected) {
                  Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(wp.labelRu, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
          }
        }
      }

      WallpaperSourceTab.CUSTOM_GRADIENT -> {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          itemsIndexed(ChatWallpaperResolver.CURATED_CUSTOM_GRADIENT_SEEDS) { idx, (label, sArgb, eArgb) ->
            val selected = activeGradStartArgb == sArgb && activeGradEndArgb == eArgb
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                  val sHsv = ChatWallpaperResolver.argbToHsv(sArgb)
                  val eHsv = ChatWallpaperResolver.argbToHsv(eArgb)
                  gradStartHue = sHsv[0]
                  gradStartSat = sHsv[1]
                  gradStartVal = sHsv[2].coerceIn(0.08f, 0.96f)
                  gradEndHue = eHsv[0]
                  gradEndSat = eHsv[1]
                  gradEndVal = eHsv[2].coerceIn(0.08f, 0.96f)
                  onWallpaperRawChange(
                    ChatWallpaperResolver.encodeCustomGradient(sArgb, eArgb, gradDirection),
                  )
                }
                .padding(4.dp)
                .testTag("${tagPrefix}_grad_seed_$idx"),
            ) {
              Box(
                modifier = Modifier
                  .size(46.dp)
                  .clip(CircleShape)
                  .background(Brush.linearGradient(listOf(Color(sArgb), Color(eArgb))))
                  .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = CircleShape,
                  ),
                contentAlignment = Alignment.Center,
              ) {
                if (selected) {
                  Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
                }
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
          }
        }

        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(
                      Brush.linearGradient(listOf(Color(activeGradStartArgb), Color(activeGradEndArgb))),
                    )
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                )
                Column {
                  Text("Конструктор 2-цветного градиента", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                  Text(
                    "${ChatWallpaperResolver.formatHexLabel(activeGradStartArgb)} → ${ChatWallpaperResolver.formatHexLabel(activeGradEndArgb)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              IconButton(
                onClick = {
                  val sh = gradStartHue
                  val ss = gradStartSat
                  val sv = gradStartVal
                  gradStartHue = gradEndHue
                  gradStartSat = gradEndSat
                  gradStartVal = gradEndVal
                  gradEndHue = sh
                  gradEndSat = ss
                  gradEndVal = sv
                  val newStart = ChatWallpaperResolver.hsvToArgb(gradStartHue, gradStartSat, gradStartVal)
                  val newEnd = ChatWallpaperResolver.hsvToArgb(gradEndHue, gradEndSat, gradEndVal)
                  onWallpaperRawChange(
                    ChatWallpaperResolver.encodeCustomGradient(newStart, newEnd, gradDirection),
                  )
                },
                modifier = Modifier.testTag("${tagPrefix}_grad_swap_button"),
              ) {
                Icon(Icons.Filled.SwapHoriz, contentDescription = "Поменять цвета градиента")
              }
            }

            Text("Направление градиента", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              itemsIndexed(ChatWallpaperResolver.GRADIENT_DIRECTION_LABELS) { dirIdx, label ->
                FilterChip(
                  selected = gradDirection == dirIdx,
                  onClick = {
                    gradDirection = dirIdx
                    onWallpaperRawChange(
                      ChatWallpaperResolver.encodeCustomGradient(activeGradStartArgb, activeGradEndArgb, dirIdx),
                    )
                  },
                  label = { Text(label) },
                  modifier = Modifier.testTag("${tagPrefix}_grad_dir_$dirIdx"),
                )
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Box(
                modifier = Modifier
                  .size(14.dp)
                  .clip(CircleShape)
                  .background(Color(activeGradStartArgb)),
              )
              Text("Цвет 1 (старт)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
            Slider(
              value = gradStartHue,
              onValueChange = {
                gradStartHue = it
                val s = ChatWallpaperResolver.hsvToArgb(it, gradStartSat, gradStartVal)
                onWallpaperRawChange(ChatWallpaperResolver.encodeCustomGradient(s, activeGradEndArgb, gradDirection))
              },
              valueRange = 0f..360f,
              modifier = Modifier.testTag("${tagPrefix}_grad_start_hue"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Насыщенность", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                  value = gradStartSat,
                  onValueChange = {
                    gradStartSat = it
                    val s = ChatWallpaperResolver.hsvToArgb(gradStartHue, it, gradStartVal)
                    onWallpaperRawChange(ChatWallpaperResolver.encodeCustomGradient(s, activeGradEndArgb, gradDirection))
                  },
                  valueRange = 0f..1f,
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text("Яркость", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                  value = gradStartVal,
                  onValueChange = {
                    gradStartVal = it
                    val s = ChatWallpaperResolver.hsvToArgb(gradStartHue, gradStartSat, it)
                    onWallpaperRawChange(ChatWallpaperResolver.encodeCustomGradient(s, activeGradEndArgb, gradDirection))
                  },
                  valueRange = 0.08f..0.96f,
                )
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Box(
                modifier = Modifier
                  .size(14.dp)
                  .clip(CircleShape)
                  .background(Color(activeGradEndArgb)),
              )
              Text("Цвет 2 (финиш)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
            Slider(
              value = gradEndHue,
              onValueChange = {
                gradEndHue = it
                val e = ChatWallpaperResolver.hsvToArgb(it, gradEndSat, gradEndVal)
                onWallpaperRawChange(ChatWallpaperResolver.encodeCustomGradient(activeGradStartArgb, e, gradDirection))
              },
              valueRange = 0f..360f,
              modifier = Modifier.testTag("${tagPrefix}_grad_end_hue"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Насыщенность", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                  value = gradEndSat,
                  onValueChange = {
                    gradEndSat = it
                    val e = ChatWallpaperResolver.hsvToArgb(gradEndHue, it, gradEndVal)
                    onWallpaperRawChange(ChatWallpaperResolver.encodeCustomGradient(activeGradStartArgb, e, gradDirection))
                  },
                  valueRange = 0f..1f,
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text("Яркость", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                  value = gradEndVal,
                  onValueChange = {
                    gradEndVal = it
                    val e = ChatWallpaperResolver.hsvToArgb(gradEndHue, gradEndSat, it)
                    onWallpaperRawChange(ChatWallpaperResolver.encodeCustomGradient(activeGradStartArgb, e, gradDirection))
                  },
                  valueRange = 0.08f..0.96f,
                )
              }
            }
          }
        }
      }

      WallpaperSourceTab.SOLID -> {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          itemsIndexed(ChatWallpaperResolver.CURATED_SOLID_COLORS) { idx, (label, argb) ->
            val selected = activeSolidArgb == argb
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                  val hsv = ChatWallpaperResolver.argbToHsv(argb)
                  solidHue = hsv[0]
                  solidSat = hsv[1]
                  solidVal = hsv[2].coerceIn(0.08f, 0.96f)
                  onWallpaperRawChange(ChatWallpaperResolver.encodeSolidColor(argb))
                }
                .padding(4.dp)
                .testTag("${tagPrefix}_solid_preset_$idx"),
            ) {
              Box(
                modifier = Modifier
                  .size(46.dp)
                  .clip(CircleShape)
                  .background(Color(argb))
                  .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = CircleShape,
                  ),
                contentAlignment = Alignment.Center,
              ) {
                if (selected) {
                  Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = if (ChatWallpaperResolver.isColorDark(argb)) Color.White else Color.Black,
                  )
                }
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
          }
        }

        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(activeSolidArgb))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                )
                Text("Свой цвет", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
              }
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(50),
              ) {
                Text(
                  text = ChatWallpaperResolver.formatHexLabel(activeSolidArgb),
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
            Text("Оттенок", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Slider(
              value = solidHue,
              onValueChange = {
                solidHue = it
                onWallpaperRawChange(
                  ChatWallpaperResolver.encodeSolidColor(ChatWallpaperResolver.hsvToArgb(it, solidSat, solidVal)),
                )
              },
              valueRange = 0f..360f,
              modifier = Modifier.testTag("${tagPrefix}_solid_hue_slider"),
            )
            Text("Насыщенность", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Slider(
              value = solidSat,
              onValueChange = {
                solidSat = it
                onWallpaperRawChange(
                  ChatWallpaperResolver.encodeSolidColor(ChatWallpaperResolver.hsvToArgb(solidHue, it, solidVal)),
                )
              },
              valueRange = 0f..1f,
              modifier = Modifier.testTag("${tagPrefix}_solid_sat_slider"),
            )
            Text("Яркость", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Slider(
              value = solidVal,
              onValueChange = {
                solidVal = it
                onWallpaperRawChange(
                  ChatWallpaperResolver.encodeSolidColor(ChatWallpaperResolver.hsvToArgb(solidHue, solidSat, it)),
                )
              },
              valueRange = 0.08f..0.96f,
              modifier = Modifier.testTag("${tagPrefix}_solid_val_slider"),
            )
          }
        }
      }

      WallpaperSourceTab.IMAGE -> {
        val hasLocalImage = customImagePath.isNotBlank() && File(customImagePath).exists()
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier
                  .size(64.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                  .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
              ) {
                if (hasLocalImage) {
                  AsyncImage(
                    model = File(customImagePath),
                    contentDescription = "Миниатюра выбранного фона",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                } else {
                  Icon(
                    Icons.Filled.PhotoLibrary,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = if (hasLocalImage) "Своё фото установлено" else "Фото фона из галереи",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = if (hasLocalImage) {
                    "Изображение сохранено локально. Настройте затемнение ниже для читаемости текста."
                  } else {
                    "Безопасный системный выбор фото без лишних разрешений к памяти устройства."
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilledTonalButton(
                onClick = {
                  photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                  )
                },
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("${tagPrefix}_pick_wallpaper_image_button"),
              ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (hasLocalImage) "Заменить фото" else "Выбрать из галереи", maxLines = 1)
              }
              if (hasLocalImage) {
                OutlinedButton(
                  onClick = onClearImage,
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                  modifier = Modifier
                    .height(48.dp)
                    .testTag("${tagPrefix}_clear_wallpaper_image_button"),
                ) {
                  Icon(Icons.Filled.DeleteOutline, contentDescription = "Убрать фото фона", modifier = Modifier.size(18.dp))
                }
              }
            }
          }
        }
      }
    }

    if (showDimSliderAlways || activeTab == WallpaperSourceTab.IMAGE || ChatWallpaperResolver.isCustomImageRaw(wallpaperRaw)) {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Затемнение фона", style = MaterialTheme.typography.labelMedium)
          Text("$dimPercent%", style = MaterialTheme.typography.labelMedium, color = NovaCyan, fontWeight = FontWeight.SemiBold)
        }
        Slider(
          value = dimPercent.toFloat(),
          onValueChange = { onDimPercentChange(it.toInt().coerceIn(0, 75)) },
          valueRange = 0f..75f,
          modifier = Modifier.testTag("${tagPrefix}_wallpaper_dim_slider"),
        )
      }
    }
  }
}
