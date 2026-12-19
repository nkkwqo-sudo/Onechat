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
  val topColor = if (highlighted) {
    accentColor.copy(alpha = if (isDark) 0.52f else 0.42f)
  } else {
    if (isDark) Color.White.copy(alpha = 0.13f) else Color.White.copy(alpha = 0.90f)
  }
  val bottomColor = if (highlighted) {
    accentColor.copy(alpha = if (isDark) 0.16f else 0.14f)
  } else {
    if (isDark) Color.White.copy(alpha = 0.03f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
  }
  return remember(topColor, bottomColor, width) {
    BorderStroke(
      width = width,
      brush = Brush.linearGradient(
        colors = listOf(topColor, bottomColor),
        start = Offset.Zero,
        end = Offset(0f, 320f),
      ),
    )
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
  val shape = RoundedCornerShape(cornerRadius)
  val baseColor = containerColor ?: if (perf.isEcoMode) {
    if (isDark) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surface
  } else if (isDark) {
    val alpha = (0.94f - frostFraction * 0.28f).coerceIn(0.62f, 0.96f)
    MaterialTheme.colorScheme.surfaceContainer.copy(alpha = alpha)
  } else {
    val alpha = (0.97f - frostFraction * 0.26f).coerceIn(0.68f, 0.98f)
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
    if (isDark) 0.02f + frostFraction * 0.09f else 0.20f + frostFraction * 0.50f
  }
  val sheenTop = Color.White.copy(alpha = sheenAlpha)
  val sheenBottom = Color.Transparent
  val border = rememberNovaGlassBorder(
    accentColor = accentBorderColor,
    highlighted = highlighted,
    width = if (highlighted) 1.2.dp else 0.9.dp,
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
          if (sheenAlpha > 0f) {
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
  Box(
    modifier = Modifier
      .size(size)
      .clip(RoundedCornerShape(12.dp))
      .background(
        brush = Brush.linearGradient(
          colors = listOf(
            tint.copy(alpha = if (isDark) 0.28f else 0.16f),
            tint.copy(alpha = if (isDark) 0.12f else 0.08f),
          ),
        ),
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
