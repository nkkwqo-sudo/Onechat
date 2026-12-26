package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.performance.LocalNovaPerf
import com.example.ui.theme.NovaCyan

@Composable
fun ProfileListeningCard(
  title: String,
  artist: String,
  modifier: Modifier = Modifier,
  isSelf: Boolean = false,
  isCompact: Boolean = false,
  isPlaying: Boolean = true,
  onClick: (() -> Unit)? = null,
) {
  val cleanTitle = title.trim()
  if (cleanTitle.isEmpty()) return
  val cleanArtist = artist.trim().takeUnless {
    it.equals("Неизвестный исполнитель", ignoreCase = true)
  }.orEmpty()

  val liquidGlass = LocalNovaLiquidGlassEnabled.current
  val isDark = isNovaDarkSurface()
  val accent = MaterialTheme.colorScheme.primary
  val shape = RoundedCornerShape(if (isCompact) 14.dp else 18.dp)
  val border = if (liquidGlass) {
    rememberLiquidGlassBorder(accentColor = NovaCyan, highlighted = true, width = 0.7.dp)
  } else {
    null
  }
  val containerColor = when {
    liquidGlass -> NovaCyan.copy(alpha = if (isDark) 0.12f else 0.14f)
    else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
  }

  Surface(
    shape = shape,
    color = containerColor,
    border = border,
    modifier = modifier
      .fillMaxWidth()
      .clip(shape)
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
      .semantics {
        val label = if (cleanArtist.isNotEmpty()) "$cleanTitle — $cleanArtist" else cleanTitle
        contentDescription = when {
          isSelf && isPlaying -> "Вы сейчас слушаете: $label"
          isSelf -> "В плеере: $label"
          isPlaying -> "Сейчас слушает: $label"
          else -> "В плеере: $label"
        }
      }
      .testTag("profile_listening_card"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .then(if (liquidGlass) Modifier.novaLiquidGlassSheen(accentColor = NovaCyan, intensity = 0.55f) else Modifier)
        .padding(
          horizontal = if (isCompact) 10.dp else 12.dp,
          vertical = if (isCompact) 8.dp else 10.dp,
        ),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(if (isCompact) 34.dp else 40.dp)
          .clip(RoundedCornerShape(if (isCompact) 10.dp else 12.dp))
          .background(accent.copy(alpha = if (isDark) 0.24f else 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        ListeningEqualizerBars(tint = NovaCyan, animate = isPlaying)
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = when {
            isSelf && isPlaying -> "Вы сейчас слушаете"
            isSelf -> "В плеере"
            isPlaying -> "Сейчас слушает"
            else -> "В плеере"
          },
          style = MaterialTheme.typography.labelSmall,
          color = NovaCyan,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = cleanTitle,
          style = if (isCompact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.testTag("profile_listening_title"),
        )
        if (cleanArtist.isNotEmpty()) {
          Text(
            text = cleanArtist,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("profile_listening_artist"),
          )
        }
      }
      Icon(
        imageVector = if (isPlaying) Icons.Filled.GraphicEq else Icons.Filled.MusicNote,
        contentDescription = null,
        tint = NovaCyan.copy(alpha = 0.85f),
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
fun ProfileListeningPill(
  title: String,
  artist: String = "",
  modifier: Modifier = Modifier,
) {
  val cleanTitle = title.trim()
  if (cleanTitle.isEmpty()) return
  val cleanArtist = artist.trim().takeUnless {
    it.equals("Неизвестный исполнитель", ignoreCase = true)
  }.orEmpty()
  val text = if (cleanArtist.isNotEmpty()) "$cleanTitle — $cleanArtist" else cleanTitle
  val liquidGlass = LocalNovaLiquidGlassEnabled.current
  val isDark = isNovaDarkSurface()

  Surface(
    shape = CircleShape,
    color = NovaCyan.copy(alpha = if (isDark) 0.18f else 0.12f),
    border = if (liquidGlass) rememberLiquidGlassBorder(accentColor = NovaCyan, width = 0.75.dp) else null,
    modifier = modifier.testTag("profile_listening_pill"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Filled.MusicNote,
        contentDescription = null,
        tint = NovaCyan,
        modifier = Modifier.size(12.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = NovaCyan,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ListeningEqualizerBars(
  tint: androidx.compose.ui.graphics.Color,
  animate: Boolean = true,
) {
  val perf = LocalNovaPerf.current
  if (perf.isEcoMode || !animate) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(2.5.dp),
      verticalAlignment = Alignment.Bottom,
      modifier = Modifier.height(16.dp),
    ) {
      Box(Modifier.width(3.dp).height(9.dp).clip(CircleShape).background(tint))
      Box(Modifier.width(3.dp).height(15.dp).clip(CircleShape).background(tint))
      Box(Modifier.width(3.dp).height(11.dp).clip(CircleShape).background(tint))
    }
    return
  }

  val transition = rememberInfiniteTransition(label = "profile_listening_eq")
  val b1 by transition.animateFloat(
    initialValue = 0.35f,
    targetValue = 1.0f,
    animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "eq_bar_1",
  )
  val b2 by transition.animateFloat(
    initialValue = 0.95f,
    targetValue = 0.30f,
    animationSpec = infiniteRepeatable(tween(510, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "eq_bar_2",
  )
  val b3 by transition.animateFloat(
    initialValue = 0.45f,
    targetValue = 0.90f,
    animationSpec = infiniteRepeatable(tween(460, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "eq_bar_3",
  )
  Row(
    horizontalArrangement = Arrangement.spacedBy(2.5.dp),
    verticalAlignment = Alignment.Bottom,
    modifier = Modifier.height(16.dp),
  ) {
    Box(Modifier.width(3.dp).height((16f * b1).dp).clip(CircleShape).background(tint))
    Box(Modifier.width(3.dp).height((16f * b2).dp).clip(CircleShape).background(tint))
    Box(Modifier.width(3.dp).height((16f * b3).dp).clip(CircleShape).background(tint))
  }
}
