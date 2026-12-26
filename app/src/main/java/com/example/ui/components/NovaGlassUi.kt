package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.performance.LocalNovaPerf
import com.example.ui.theme.discordPressScale

val LocalNovaGlassBlurDp = staticCompositionLocalOf { 18f }

enum class NovaGlassNeonColor(val labelRu: String, val hexColor: Long) {
  ADAPTIVE("Адаптив", 0L),
  CYBER_CYAN("Неон Циан", 0xFF22D3EEL),
  NEON_PINK("Неон Пинк", 0xFFEC4899L),
  ELECTRIC_INDIGO("Ультра", 0xFF818CF8L),
  EMERALD("Изумруд", 0xFF10B981L),
  SOLAR_GOLD("Золотой", 0xFFF59E0BL),
  ;

  companion object {
    fun fromRaw(raw: String?): NovaGlassNeonColor =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: ADAPTIVE
  }
}

val LocalNovaGlassNeonColor = staticCompositionLocalOf { NovaGlassNeonColor.ADAPTIVE }

val LocalNovaLiquidGlassEnabled = staticCompositionLocalOf { true }

/**
 * Lightweight, GPU-friendly frosted glass aesthetic helpers using semantic Material 3 tokens.
 * Adapts cleanly across light/dark modes, custom MessengerAccentPalette, and weak/ECO devices.
 */
@Composable
fun isNovaDarkSurface(): Boolean {
  val bg = MaterialTheme.colorScheme.background
  return if (bg == Color.Unspecified) isSystemInDarkTheme() else bg.luminance() < 0.45f
}

@Composable
fun Modifier.novaGlassAmbientBackground(
  primaryGlowAlpha: Float? = null,
  secondaryGlowAlpha: Float? = null,
  tertiaryGlowAlpha: Float? = null,
): Modifier {
  val perf = LocalNovaPerf.current
  val blurDp = perf.effectiveBlurDp(LocalNovaGlassBlurDp.current)
  val isDark = isNovaDarkSurface()
  val bg = MaterialTheme.colorScheme.background
  val primary = MaterialTheme.colorScheme.primary
  val secondary = MaterialTheme.colorScheme.secondary
  val tertiary = MaterialTheme.colorScheme.tertiary

  if (perf.isEcoMode) {
    return this.drawBehind {
      drawRect(color = bg)
    }
  }

  val glowBoost = (0.55f + (blurDp / 32f) * 0.65f).coerceIn(0.45f, 1.25f)
  val pAlpha = ((primaryGlowAlpha ?: if (isDark) 0.16f else 0.10f) * glowBoost).coerceIn(0f, 0.28f)
  val sAlpha = ((secondaryGlowAlpha ?: if (isDark) 0.12f else 0.08f) * glowBoost).coerceIn(0f, 0.24f)
  val tAlpha = ((tertiaryGlowAlpha ?: if (isDark) 0.09f else 0.06f) * glowBoost).coerceIn(0f, 0.20f)

  return this.drawBehind {
    drawRect(color = bg)
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(primary.copy(alpha = pAlpha), Color.Transparent),
        center = Offset(size.width * 0.14f, size.height * 0.06f),
        radius = (size.maxDimension * 0.58f).coerceAtLeast(180f),
      ),
      radius = (size.maxDimension * 0.58f).coerceAtLeast(180f),
      center = Offset(size.width * 0.14f, size.height * 0.06f),
    )
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(secondary.copy(alpha = sAlpha), Color.Transparent),
        center = Offset(size.width * 0.90f, size.height * 0.24f),
        radius = (size.maxDimension * 0.48f).coerceAtLeast(160f),
      ),
      radius = (size.maxDimension * 0.48f).coerceAtLeast(160f),
      center = Offset(size.width * 0.90f, size.height * 0.24f),
    )
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(tertiary.copy(alpha = tAlpha), Color.Transparent),
        center = Offset(size.width * 0.48f, size.height * 0.92f),
        radius = (size.maxDimension * 0.52f).coerceAtLeast(180f),
      ),
      radius = (size.maxDimension * 0.52f).coerceAtLeast(180f),
      center = Offset(size.width * 0.48f, size.height * 0.92f),
    )
  }
}

@Composable
fun rememberNovaGlassBorder(
  accentColor: Color = MaterialTheme.colorScheme.primary,
  highlighted: Boolean = false,
  width: Dp = 1.dp,
): BorderStroke {
  val isDark = isNovaDarkSurface()
  val perf = LocalNovaPerf.current
  val neonChoice = LocalNovaGlassNeonColor.current
  val hasCustomNeon = neonChoice != NovaGlassNeonColor.ADAPTIVE
  val resolvedNeon = if (hasCustomNeon) Color(neonChoice.hexColor) else accentColor

  val topColor = when {
    hasCustomNeon && perf.isEcoMode -> resolvedNeon.copy(alpha = 0.42f)
    hasCustomNeon -> resolvedNeon.copy(alpha = if (isDark) 0.92f else 0.85f)
    highlighted -> accentColor.copy(alpha = if (isDark) 0.52f else 0.42f)
    else -> if (isDark) Color.White.copy(alpha = 0.13f) else Color.White.copy(alpha = 0.90f)
  }
  val midColor = when {
    hasCustomNeon && !perf.isEcoMode -> resolvedNeon.copy(alpha = if (isDark) 0.36f else 0.28f)
    else -> null
  }
  val bottomColor = when {
    hasCustomNeon && perf.isEcoMode -> resolvedNeon.copy(alpha = 0.28f)
    hasCustomNeon -> resolvedNeon.copy(alpha = if (isDark) 0.72f else 0.62f)
    highlighted -> accentColor.copy(alpha = if (isDark) 0.16f else 0.14f)
    else -> if (isDark) Color.White.copy(alpha = 0.03f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
  }
  val finalWidth = when {
    hasCustomNeon && !perf.isEcoMode -> if (highlighted) 1.7.dp else 1.35.dp
    else -> width
  }
  return remember(topColor, midColor, bottomColor, finalWidth) {
    val stops = if (midColor != null) {
      listOf(topColor, midColor, bottomColor)
    } else {
      listOf(topColor, bottomColor)
    }
    BorderStroke(
      width = finalWidth,
      brush = Brush.linearGradient(
        colors = stops,
        start = Offset.Zero,
        end = Offset(0f, 340f),
      ),
    )
  }
}

/**
 * Returns a clean, Telegram-style translucent glass fill color that keeps background wallpapers
 * and ambient glows crisply visible underneath without looking milky or muddy.
 */
@Composable
fun telegramGlassFillColor(
  baseColor: Color = MaterialTheme.colorScheme.surface,
  darkAlpha: Float = 0.30f,
  lightAlpha: Float = 0.48f,
): Color {
  val isDark = isNovaDarkSurface()
  val perf = LocalNovaPerf.current
  if (perf.isEcoMode) return baseColor.copy(alpha = if (isDark) 0.86f else 0.90f)
  return baseColor.copy(alpha = if (isDark) darkAlpha else lightAlpha)
}

/**
 * Razor-thin specular hairline glass rim modeled after Telegram's transparent glass UI:
 * bright micro-reflection on the top-left corner, crystal-clear sides, and a soft bottom edge.
 */
@Composable
fun rememberLiquidGlassBorder(
  accentColor: Color = MaterialTheme.colorScheme.primary,
  highlighted: Boolean = false,
  width: Dp = if (highlighted) 0.85.dp else 0.65.dp,
): BorderStroke {
  val isDark = isNovaDarkSurface()
  val clampedWidth = width.coerceAtMost(if (highlighted) 1.0.dp else 0.8.dp)
  val topLeftRim = if (highlighted) {
    Color.White.copy(alpha = if (isDark) 0.36f else 0.92f)
  } else {
    Color.White.copy(alpha = if (isDark) 0.24f else 0.82f)
  }
  val midEdge = if (highlighted) {
    accentColor.copy(alpha = if (isDark) 0.20f else 0.16f)
  } else {
    Color.White.copy(alpha = if (isDark) 0.06f else 0.22f)
  }
  val bottomRightRim = if (highlighted) {
    accentColor.copy(alpha = if (isDark) 0.34f else 0.26f)
  } else {
    if (isDark) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
  }
  return remember(topLeftRim, midEdge, bottomRightRim, clampedWidth) {
    BorderStroke(
      width = clampedWidth,
      brush = Brush.linearGradient(
        colors = listOf(topLeftRim, midEdge, bottomRightRim),
        start = Offset.Zero,
        end = Offset(380f, 380f),
      ),
    )
  }
}

/**
 * Applies a delicate, crystal-clear optical glass sheen modeled after Telegram's transparent glass:
 * subtle top-edge refraction fade, razor-sharp inner specular hairline, and whisper-soft bottom edge.
 * Automatically becomes a no-op when liquid glass is disabled or in eco mode.
 */
@Composable
fun Modifier.novaLiquidGlassSheen(
  accentColor: Color = MaterialTheme.colorScheme.primary,
  intensity: Float = 1f,
  enabledOverride: Boolean? = null,
): Modifier {
  val liquidEnabled = enabledOverride ?: LocalNovaLiquidGlassEnabled.current
  val perf = LocalNovaPerf.current
  if (!liquidEnabled || perf.isEcoMode) return this
  val isDark = isNovaDarkSurface()
  val safe = intensity.coerceIn(0.2f, 1.4f)
  val topGloss = Color.White.copy(alpha = ((if (isDark) 0.07f else 0.34f) * safe).coerceIn(0f, 0.44f))
  val midClear = Color.White.copy(alpha = ((if (isDark) 0.012f else 0.06f) * safe).coerceIn(0f, 0.12f))
  val bottomTint = accentColor.copy(alpha = ((if (isDark) 0.03f else 0.035f) * safe).coerceIn(0f, 0.08f))
  val topLineAlpha = ((if (isDark) 0.20f else 0.68f) * safe.coerceAtMost(1f)).coerceIn(0f, 0.78f)
  val bottomLineAlpha = ((if (isDark) 0.06f else 0.20f) * safe.coerceAtMost(1f)).coerceIn(0f, 0.26f)
  return this.drawBehind {
    // Soft vertical optical fade so the surface reads as clear glass, never milky plastic
    drawRect(
      brush = Brush.verticalGradient(
        0.0f to topGloss,
        0.42f to midClear,
        1.0f to bottomTint,
      ),
    )
    // Razor-sharp inner top specular highlight
    drawLine(
      brush = Brush.horizontalGradient(
        colors = listOf(
          Color.Transparent,
          Color.White.copy(alpha = topLineAlpha),
          Color.Transparent,
        ),
      ),
      start = Offset(size.width * 0.06f, 0.9f),
      end = Offset(size.width * 0.94f, 0.9f),
      strokeWidth = 0.95f,
    )
    // Delicate bottom cool refraction edge
    if (size.height > 20f) {
      drawLine(
        brush = Brush.horizontalGradient(
          colors = listOf(
            Color.Transparent,
            Color.White.copy(alpha = bottomLineAlpha),
            Color.Transparent,
          ),
        ),
        start = Offset(size.width * 0.12f, size.height - 0.8f),
        end = Offset(size.width * 0.88f, size.height - 0.8f),
        strokeWidth = 0.6f,
      )
    }
  }
}

@Composable
fun NovaGlassCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 22.dp,
  containerColor: Color? = null,
  accentBorderColor: Color = MaterialTheme.colorScheme.primary,
  highlighted: Boolean = false,
  animateSize: Boolean = true,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val perf = LocalNovaPerf.current
  val effectiveBlurDp = perf.effectiveBlurDp(LocalNovaGlassBlurDp.current)
  val frostFraction = (effectiveBlurDp / 32f).coerceIn(0f, 1f)
  val isDark = isNovaDarkSurface()
  val neonChoice = LocalNovaGlassNeonColor.current
  val hasCustomNeon = neonChoice != NovaGlassNeonColor.ADAPTIVE
  val neonGlowColor = if (hasCustomNeon) Color(neonChoice.hexColor) else accentBorderColor
  val shape = RoundedCornerShape(cornerRadius)
  val baseColor = containerColor ?: if (perf.isEcoMode) {
    if (isDark) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surface
  } else if (isDark) {
    val alpha = (0.72f - frostFraction * 0.34f).coerceIn(0.32f, 0.78f)
    MaterialTheme.colorScheme.surfaceContainer.copy(alpha = alpha)
  } else {
    val alpha = (0.82f - frostFraction * 0.32f).coerceIn(0.46f, 0.86f)
    MaterialTheme.colorScheme.surface.copy(alpha = alpha)
  }
  val animatedContainer = if (perf.isEcoMode) {
    baseColor
  } else {
    val color by animateColorAsState(
      targetValue = baseColor,
      animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
      label = "glass_card_container",
    )
    color
  }
  val sheenAlpha = if (perf.isEcoMode) 0f else {
    if (isDark) 0.02f + frostFraction * 0.055f else 0.14f + frostFraction * 0.28f
  }
  val sheenTop = if (hasCustomNeon && !perf.isEcoMode) {
    neonGlowColor.copy(alpha = (if (isDark) 0.10f else 0.07f) + frostFraction * 0.05f)
  } else {
    Color.White.copy(alpha = sheenAlpha)
  }
  val sheenBottom = if (hasCustomNeon && !perf.isEcoMode) {
    neonGlowColor.copy(alpha = if (isDark) 0.02f else 0.015f)
  } else {
    Color.Transparent
  }
  val border = rememberNovaGlassBorder(
    accentColor = accentBorderColor,
    highlighted = highlighted,
    width = if (highlighted) 0.9.dp else 0.65.dp,
  )
  val interactionSource = remember { MutableInteractionSource() }
  val clickMod = if (onClick != null) {
    Modifier
      .then(if (perf.isEcoMode) Modifier else Modifier.discordPressScale(interactionSource = interactionSource, pressedScale = 0.98f))
      .clip(shape)
      .clickable(
        interactionSource = interactionSource,
        indication = androidx.compose.material3.ripple(),
        onClick = onClick,
      )
  } else {
    Modifier
  }

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .then(clickMod),
    shape = shape,
    color = animatedContainer,
    border = border,
    tonalElevation = if (perf.isEcoMode) 0.dp else if (isDark) 2.dp else 1.dp,
    shadowElevation = if (perf.isEcoMode || isDark) 0.dp else perf.cardShadowElevationDp.dp,
  ) {
    Column(
      modifier = Modifier
        .then(
          if ((sheenAlpha > 0f || hasCustomNeon) && !perf.isEcoMode) {
            Modifier.background(
              brush = Brush.verticalGradient(
                colors = listOf(sheenTop, sheenBottom),
              ),
            )
          } else {
            Modifier
          },
        )
        .then(
          if (animateSize && !perf.isEcoMode) {
            Modifier.animateContentSize(
              animationSpec = spring(dampingRatio = 0.86f, stiffness = 440f),
            )
          } else {
            Modifier
          },
        ),
      content = content,
    )
  }
}

@Composable
fun NovaGlassIconBadge(
  icon: ImageVector,
  tint: Color = MaterialTheme.colorScheme.primary,
  size: Dp = 36.dp,
  iconSize: Dp = 19.dp,
  contentDescription: String? = null,
) {
  val isDark = isNovaDarkSurface()
  val perf = LocalNovaPerf.current
  val lightweight = perf.isEcoMode || perf.isUltraLowEnd
  Box(
    modifier = Modifier
      .size(size)
      .clip(RoundedCornerShape(12.dp))
      .then(
        if (lightweight) {
          Modifier.background(tint.copy(alpha = if (isDark) 0.18f else 0.12f))
        } else {
          Modifier.background(
            brush = Brush.linearGradient(
              colors = listOf(
                tint.copy(alpha = if (isDark) 0.28f else 0.16f),
                tint.copy(alpha = if (isDark) 0.12f else 0.08f),
              ),
            ),
          )
        },
      )
      .border(
        width = 0.8.dp,
        color = tint.copy(alpha = if (isDark) 0.36f else 0.24f),
        shape = RoundedCornerShape(12.dp),
      ),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = tint,
      modifier = Modifier.size(iconSize),
    )
  }
}

@Composable
fun NovaGlassStatusPill(
  text: String,
  accentColor: Color,
  icon: ImageVector? = null,
  modifier: Modifier = Modifier,
) {
  val isDark = isNovaDarkSurface()
  Surface(
    modifier = modifier,
    shape = CircleShape,
    color = accentColor.copy(alpha = if (isDark) 0.20f else 0.12f),
    border = BorderStroke(
      width = 0.8.dp,
      color = accentColor.copy(alpha = if (isDark) 0.42f else 0.28f),
    ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(13.dp),
        )
      } else {
        Box(
          modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(accentColor),
        )
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = if (isDark) accentColor.copy(alpha = 0.96f) else accentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun NovaGlassSectionHeader(
  title: String,
  subtitle: String? = null,
  icon: ImageVector? = null,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 4.dp, vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (icon != null) {
      NovaGlassIconBadge(
        icon = icon,
        tint = accentColor,
        size = 28.dp,
        iconSize = 15.dp,
      )
      Spacer(modifier = Modifier.width(8.dp))
    } else {
      Box(
        modifier = Modifier
          .size(6.dp)
          .clip(CircleShape)
          .background(accentColor),
      )
      Spacer(modifier = Modifier.width(8.dp))
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
