package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.performance.LocalNovaPerf
import com.example.ui.theme.NovaCyan
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay

data class NavOrbDestination<T>(
  val key: T,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val accentColor: Color,
  val testTag: String,
)

@Composable
fun <T> MorphingSquaresNavOrbOverlay(
  destinations: List<NavOrbDestination<T>>,
  selectedKey: T,
  isExpanded: Boolean,
  showSelectedIconInOrb: Boolean,
  onToggleExpanded: () -> Unit,
  onDismiss: () -> Unit,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
  orbAlignment: Alignment = Alignment.BottomCenter,
) {
  val perf = LocalNovaPerf.current
  val liquidGlass = LocalNovaLiquidGlassEnabled.current
  val isDark = isNovaDarkSurface()
  val activeDestination = remember(destinations, selectedKey) {
    destinations.firstOrNull { it.key == selectedKey } ?: destinations.firstOrNull()
  }

  var morphPulseTick by remember { mutableIntStateOf(0) }
  LaunchedEffect(selectedKey, showSelectedIconInOrb) {
    if (showSelectedIconInOrb) {
      morphPulseTick++
    }
  }

  var isPulsing by remember { mutableIntStateOf(0) }
  LaunchedEffect(morphPulseTick) {
    if (morphPulseTick > 0) {
      isPulsing = 1
      delay(220L)
      isPulsing = 0
    }
  }

  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()

  val orbScale by animateFloatAsState(
    targetValue = when {
      pressed -> 0.88f
      isPulsing == 1 -> 1.14f
      isExpanded -> 1.06f
      else -> 1.0f
    },
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "nav_orb_scale",
  )

  val orbBackground by animateColorAsState(
    targetValue = when {
      isExpanded -> MaterialTheme.colorScheme.primary
      showSelectedIconInOrb && activeDestination != null -> MaterialTheme.colorScheme.surfaceContainerHighest
      else -> MaterialTheme.colorScheme.primaryContainer
    },
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "nav_orb_bg",
  )

  val orbBorderColor by animateColorAsState(
    targetValue = when {
      isExpanded -> Color.White.copy(alpha = 0.45f)
      showSelectedIconInOrb && activeDestination != null -> activeDestination.accentColor.copy(alpha = 0.65f)
      else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    },
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "nav_orb_border",
  )

  if (isExpanded) {
    BackHandler { onDismiss() }
  }

  Box(modifier = modifier.fillMaxSize()) {
    // Dim backdrop scrim when menu list is open
    AnimatedVisibility(
      visible = isExpanded,
      enter = fadeIn(tween(180)),
      exit = fadeOut(tween(160)),
      modifier = Modifier.fillMaxSize(),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = if (liquidGlass) 0.28f else 0.44f))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onDismiss,
          )
          .testTag("nav_orb_scrim"),
      )
    }

    Column(
      horizontalAlignment = when (orbAlignment) {
        Alignment.BottomStart -> Alignment.Start
        Alignment.BottomEnd -> Alignment.End
        else -> Alignment.CenterHorizontally
      },
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier
        .align(orbAlignment)
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
      // Animated popup list of sections
      AnimatedVisibility(
        visible = isExpanded,
        enter = fadeIn(tween(180)) +
          scaleIn(
            initialScale = 0.78f,
            transformOrigin = when (orbAlignment) {
              Alignment.BottomStart -> TransformOrigin(0.15f, 1f)
              Alignment.BottomEnd -> TransformOrigin(0.85f, 1f)
              else -> TransformOrigin(0.5f, 1f)
            },
            animationSpec = spring(
              dampingRatio = Spring.DampingRatioMediumBouncy,
              stiffness = Spring.StiffnessMedium,
            ),
          ) +
          slideInVertically(
            initialOffsetY = { it / 3 },
            animationSpec = spring(
              dampingRatio = Spring.DampingRatioMediumBouncy,
              stiffness = Spring.StiffnessMedium,
            ),
          ),
        exit = fadeOut(tween(140)) +
          scaleOut(
            targetScale = 0.82f,
            transformOrigin = when (orbAlignment) {
              Alignment.BottomStart -> TransformOrigin(0.15f, 1f)
              Alignment.BottomEnd -> TransformOrigin(0.85f, 1f)
              else -> TransformOrigin(0.5f, 1f)
            },
          ) +
          slideOutVertically(targetOffsetY = { it / 4 }),
      ) {
        val menuBorder = if (liquidGlass) {
          rememberLiquidGlassBorder(
            accentColor = activeDestination?.accentColor ?: MaterialTheme.colorScheme.primary,
            highlighted = true,
            width = 0.8.dp,
          )
        } else {
          BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        }
        Surface(
          color = if (liquidGlass) {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.44f else 0.62f)
          } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
          },
          shape = RoundedCornerShape(28.dp),
          tonalElevation = if (perf.isEcoMode || liquidGlass) 0.dp else 8.dp,
          shadowElevation = if (perf.isEcoMode || liquidGlass) 0.dp else 14.dp,
          border = menuBorder,
          modifier = Modifier
            .widthIn(min = 244.dp, max = 292.dp)
            .testTag("nav_orb_menu"),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .then(
                if (liquidGlass) {
                  Modifier.novaLiquidGlassSheen(
                    accentColor = activeDestination?.accentColor ?: MaterialTheme.colorScheme.primary,
                    intensity = 0.72f,
                  )
                } else {
                  Modifier
                },
              )
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AnimatedSquaresGlyph(
                isExpanded = false,
                primaryColor = MaterialTheme.colorScheme.primary,
                secondaryColor = NovaCyan,
                size = 18.dp,
              )
              Text(
                text = "Разделы",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
              )
              if (activeDestination != null) {
                Surface(
                  color = activeDestination.accentColor.copy(alpha = 0.16f),
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Text(
                    text = activeDestination.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = activeDestination.accentColor,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }
            }

            destinations.forEachIndexed { index, dest ->
              val isSelected = dest.key == selectedKey
              val rowBg by animateColorAsState(
                targetValue = if (isSelected) {
                  dest.accentColor.copy(alpha = 0.16f)
                } else {
                  Color.Transparent
                },
                animationSpec = tween(160),
                label = "nav_orb_row_bg_$index",
              )

              Surface(
                color = rowBg,
                shape = RoundedCornerShape(18.dp),
                onClick = { onSelect(dest.key) },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag(dest.testTag),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 10.dp),
                ) {
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                      .size(36.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .background(
                        if (isSelected) dest.accentColor
                        else dest.accentColor.copy(alpha = 0.14f),
                      ),
                  ) {
                    Icon(
                      imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                      contentDescription = null,
                      tint = if (isSelected) Color.White else dest.accentColor,
                      modifier = Modifier.size(20.dp),
                    )
                  }

                  Text(
                    text = dest.label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )

                  if (isSelected) {
                    Box(
                      contentAlignment = Alignment.Center,
                      modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(dest.accentColor),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Выбрано",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Single floating circular orb with animated squares that morph into the chosen icon
      Box(contentAlignment = Alignment.BottomEnd) {
        val orbAccent = activeDestination?.accentColor ?: MaterialTheme.colorScheme.primary
        val orbBorder = if (liquidGlass) {
          rememberLiquidGlassBorder(
            accentColor = orbAccent,
            highlighted = isExpanded || showSelectedIconInOrb,
            width = 0.85.dp,
          )
        } else {
          BorderStroke(1.5.dp, orbBorderColor)
        }
        Surface(
          color = if (liquidGlass) {
            orbBackground.copy(alpha = if (isExpanded) 0.48f else if (isDark) 0.30f else 0.48f)
          } else {
            orbBackground
          },
          shape = CircleShape,
          tonalElevation = if (perf.isEcoMode || liquidGlass) 0.dp else 6.dp,
          shadowElevation = if (perf.isEcoMode || liquidGlass) 0.dp else 10.dp,
          border = orbBorder,
          modifier = Modifier
            .size(62.dp)
            .graphicsLayer {
              scaleX = orbScale
              scaleY = orbScale
            }
            .clip(CircleShape)
            .clickable(
              interactionSource = interactionSource,
              indication = null,
              role = Role.Button,
              onClick = onToggleExpanded,
            )
            .semantics {
              contentDescription = if (isExpanded) {
                "Закрыть меню разделов"
              } else {
                "Открыть разделы. Текущий: ${activeDestination?.label.orEmpty()}"
              }
            }
            .testTag("nav_orb_button"),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .fillMaxSize()
              .then(
                if (liquidGlass) {
                  Modifier.novaLiquidGlassSheen(accentColor = orbAccent, intensity = 0.82f)
                } else {
                  Modifier
                },
              ),
          ) {
            val orbMode = when {
              isExpanded -> NavOrbCenterMode.SQUARES_OPEN
              showSelectedIconInOrb && activeDestination != null -> NavOrbCenterMode.SELECTED_ICON
              else -> NavOrbCenterMode.SQUARES_IDLE
            }

            AnimatedContent(
              targetState = orbMode to (activeDestination?.key),
              transitionSpec = {
                (scaleIn(
                  initialScale = 0.35f,
                  animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                  ),
                ) + fadeIn(tween(170))) togetherWith
                  (scaleOut(
                    targetScale = 0.35f,
                    animationSpec = tween(120),
                  ) + fadeOut(tween(120)))
              },
              label = "nav_orb_morph_content",
            ) { (mode, _) ->
              when (mode) {
                NavOrbCenterMode.SQUARES_IDLE -> {
                  AnimatedSquaresGlyph(
                    isExpanded = false,
                    primaryColor = MaterialTheme.colorScheme.primary,
                    secondaryColor = NovaCyan,
                    size = 28.dp,
                  )
                }

                NavOrbCenterMode.SQUARES_OPEN -> {
                  AnimatedSquaresGlyph(
                    isExpanded = true,
                    primaryColor = MaterialTheme.colorScheme.onPrimary,
                    secondaryColor = NovaCyan,
                    size = 28.dp,
                  )
                }

                NavOrbCenterMode.SELECTED_ICON -> {
                  val dest = activeDestination
                  if (dest != null) {
                    Column(
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.Center,
                    ) {
                      Icon(
                        imageVector = dest.selectedIcon,
                        contentDescription = dest.label,
                        tint = dest.accentColor,
                        modifier = Modifier.size(26.dp),
                      )
                      Text(
                        text = dest.label.take(6),
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = dest.accentColor,
                        maxLines = 1,
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // Tiny persistent animated-squares badge showing the orb can be tapped anytime
        androidx.compose.animation.AnimatedVisibility(
          visible = !isExpanded && showSelectedIconInOrb,
          enter = scaleIn(
            animationSpec = spring(
              dampingRatio = Spring.DampingRatioMediumBouncy,
              stiffness = Spring.StiffnessMedium,
            ),
          ) + fadeIn(),
          exit = scaleOut() + fadeOut(),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = CircleShape,
            shadowElevation = 4.dp,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
            modifier = Modifier.size(22.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              AnimatedSquaresGlyph(
                isExpanded = false,
                primaryColor = MaterialTheme.colorScheme.onPrimary,
                secondaryColor = NovaCyan,
                size = 11.dp,
              )
            }
          }
        }
      }
    }
  }
}

private enum class NavOrbCenterMode {
  SQUARES_IDLE,
  SQUARES_OPEN,
  SELECTED_ICON,
}

@Composable
private fun AnimatedSquaresGlyph(
  isExpanded: Boolean,
  primaryColor: Color,
  secondaryColor: Color,
  size: Dp,
  modifier: Modifier = Modifier,
) {
  val perf = LocalNovaPerf.current
  val phase: Float = if (perf.allowInfiniteUiAnimations) {
    val infiniteTransition = rememberInfiniteTransition(label = "animated_squares_transition")
    val anim by infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = (2.0 * PI).toFloat(),
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 2200, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "squares_phase",
    )
    anim
  } else {
    0f
  }

  val openRotation by animateFloatAsState(
    targetValue = if (isExpanded) 45f else 0f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "squares_open_rotation",
  )

  val spreadProgress by animateFloatAsState(
    targetValue = if (isExpanded) 0.16f else 0f,
    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
    label = "squares_spread",
  )

  Canvas(modifier = modifier.size(size)) {
    val total = this.size.minDimension
    val gap = total * (0.14f + spreadProgress * 0.25f)
    val baseCell = (total - gap) / 2f
    val center = Offset(this.size.width / 2f, this.size.height / 2f)

    rotate(degrees = openRotation, pivot = center) {
      val positions = listOf(
        Offset(center.x - gap / 2f - baseCell, center.y - gap / 2f - baseCell),
        Offset(center.x + gap / 2f, center.y - gap / 2f - baseCell),
        Offset(center.x - gap / 2f - baseCell, center.y + gap / 2f),
        Offset(center.x + gap / 2f, center.y + gap / 2f),
      )

      positions.forEachIndexed { idx, topLeft ->
        val wave = sin(phase + idx * 1.15f)
        val scale = if (isExpanded) {
          0.92f + 0.08f * wave
        } else {
          0.88f + 0.14f * wave
        }
        val cellW = baseCell * scale
        val cellH = baseCell * scale
        val dx = (baseCell - cellW) / 2f
        val dy = (baseCell - cellH) / 2f
        val radius = cellW * (if (isExpanded) 0.42f else 0.28f)
        val tint = if (idx == 0 || idx == 3) primaryColor else secondaryColor.copy(alpha = 0.92f)
        val alpha = (0.82f + 0.18f * ((wave + 1f) / 2f)).coerceIn(0.65f, 1f)

        drawRoundRect(
          color = tint.copy(alpha = alpha),
          topLeft = Offset(topLeft.x + dx, topLeft.y + dy),
          size = Size(cellW, cellH),
          cornerRadius = CornerRadius(radius, radius),
        )
      }
    }
  }
}
