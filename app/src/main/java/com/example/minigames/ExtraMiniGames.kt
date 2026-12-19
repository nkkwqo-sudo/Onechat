package com.example.minigames

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaMotion
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

// =========================================================================
// 5. Найди пару (Memory Match) с 3D spring flip, таймером и комбо-отдачей
// =========================================================================

@Composable
fun NovaMemoryMatchGameCard(
  onScoreUpdate: (Int) -> Unit = {},
) {
  var deck by remember { mutableStateOf(MemoryMatchLogic.createDeck()) }
  var firstPickIdx by remember { mutableStateOf<Int?>(null) }
  var secondPickIdx by remember { mutableStateOf<Int?>(null) }
  var isResolvingPair by remember { mutableStateOf(false) }
  var moves by remember { mutableIntStateOf(0) }
  var bestScore by remember { mutableIntStateOf(0) }
  var combo by remember { mutableIntStateOf(0) }
  var elapsedSec by remember { mutableIntStateOf(0) }
  val haptics = LocalHapticFeedback.current

  val matchedPairs = remember(deck) { deck.count { it.isMatched } / 2 }
  val allMatched = matchedPairs == 8
  val animMoves by animateIntAsState(moves, tween(200), label = "mem_moves")

  LaunchedEffect(moves > 0, allMatched) {
    if (moves > 0 && !allMatched) {
      while (!allMatched) {
        delay(1000L)
        elapsedSec++
      }
    }
  }

  LaunchedEffect(firstPickIdx, secondPickIdx) {
    val a = firstPickIdx
    val b = secondPickIdx
    if (a != null && b != null) {
      isResolvingPair = true
      val cardA = deck[a]
      val cardB = deck[b]
      if (cardA.symbol == cardB.symbol) {
        delay(220L)
        combo++
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        val speedBonus = if (matchedPairs == 7) (45 - elapsedSec).coerceAtLeast(0) else 0
        val nextScore = (matchedPairs + 1) * 20 + combo * 6 + speedBonus
        if (nextScore > bestScore) bestScore = nextScore
        onScoreUpdate(nextScore)
        deck = deck.mapIndexed { idx, c ->
          if (idx == a || idx == b) c.copy(isMatched = true, isFaceUp = true) else c
        }
      } else {
        delay(520L)
        combo = 0
        deck = deck.mapIndexed { idx, c ->
          if (idx == a || idx == b) c.copy(isFaceUp = false) else c
        }
      }
      firstPickIdx = null
      secondPickIdx = null
      isResolvingPair = false
    }
  }

  fun onCardTap(idx: Int) {
    if (isResolvingPair || allMatched) return
    val card = deck.getOrNull(idx) ?: return
    if (card.isFaceUp || card.isMatched) return
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    deck = deck.mapIndexed { i, c -> if (i == idx) c.copy(isFaceUp = true) else c }
    if (firstPickIdx == null) {
      firstPickIdx = idx
    } else if (secondPickIdx == null && idx != firstPickIdx) {
      secondPickIdx = idx
      moves++
    }
  }

  Card(
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("Найди пару", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          Text(
            text = "Пары: $matchedPairs/8 • Ходы: $animMoves • ${elapsedSec}с • Рекорд: $bestScore",
            style = MaterialTheme.typography.labelMedium,
            color = NovaCyan,
          )
        }
        FilledTonalButton(
          onClick = {
            deck = MemoryMatchLogic.createDeck()
            firstPickIdx = null
            secondPickIdx = null
            isResolvingPair = false
            moves = 0
            combo = 0
            elapsedSec = 0
          },
          modifier = Modifier.testTag("game_memory_reset"),
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Заново")
        }
      }

      AnimatedVisibility(
        visible = allMatched,
        enter = NovaMotion.fluidExpandVertically(com.example.performance.LocalNovaPerf.current),
        exit = NovaMotion.fluidShrinkVertically(com.example.performance.LocalNovaPerf.current),
      ) {
        val rating = when {
          moves <= 12 -> "Идеальная память!"
          moves <= 16 -> "Отличный результат!"
          else -> "Все пары найдены!"
        }
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "$rating $moves ходов за ${elapsedSec}с",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(10.dp),
          )
        }
      }

      val density = LocalDensity.current.density
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (r in 0 until 4) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            for (c in 0 until 4) {
              val idx = r * 4 + c
              val card = deck[idx]
              val flipAngle by animateFloatAsState(
                targetValue = if (card.isFaceUp || card.isMatched) 180f else 0f,
                animationSpec = spring(
                  dampingRatio = 0.70f,
                  stiffness = 460f,
                ),
                label = "mem_flip_$idx",
              )
              val matchBounce = remember { Animatable(1f) }
              LaunchedEffect(card.isMatched) {
                if (card.isMatched) {
                  matchBounce.animateTo(1.10f, NovaMotion.overshootPopSpring())
                  matchBounce.animateTo(0.96f, NovaMotion.microSpring())
                } else {
                  matchBounce.snapTo(1f)
                }
              }
              val isFrontVisible = flipAngle >= 90f
              val cardColor by animateColorAsState(
                targetValue = when {
                  card.isMatched -> Color(0xFF059669).copy(alpha = 0.28f)
                  isFrontVisible -> ElectricIndigo.copy(alpha = 0.24f)
                  else -> MaterialTheme.colorScheme.surfaceContainerHighest
                },
                animationSpec = tween(180),
                label = "mem_color_$idx",
              )

              Box(
                modifier = Modifier
                  .weight(1f)
                  .aspectRatio(1f)
                  .graphicsLayer {
                    rotationY = flipAngle
                    scaleX = matchBounce.value
                    scaleY = matchBounce.value
                    cameraDistance = 12f * density
                  }
                  .clip(RoundedCornerShape(14.dp))
                  .background(cardColor)
                  .border(
                    width = if (card.isMatched) 1.75.dp else 1.dp,
                    color = if (card.isMatched) Color(0xFF10B981) else NovaCyan.copy(alpha = 0.28f),
                    shape = RoundedCornerShape(14.dp),
                  )
                  .clickable { onCardTap(idx) }
                  .testTag("memory_card_$idx"),
                contentAlignment = Alignment.Center,
              ) {
                if (isFrontVisible) {
                  Text(
                    text = card.symbol,
                    fontSize = 28.sp,
                    modifier = Modifier.graphicsLayer { rotationY = 180f },
                  )
                } else {
                  Text(
                    text = "✦",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = NovaCyan.copy(alpha = 0.65f),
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

// =========================================================================
// 6. Пятнашки (15-Puzzle) — плавное 2D скольжение плиток (spatial spring)
// =========================================================================

@Composable
fun NovaPuzzle15GameCard(
  onScoreUpdate: (Int) -> Unit = {},
) {
  var board by remember { mutableStateOf(Puzzle15Logic.generateSolvableBoard()) }
  var moves by remember { mutableIntStateOf(0) }
  var bestMoves by remember { mutableIntStateOf(0) }
  val isSolved = remember(board) { Puzzle15Logic.isSolved(board) }
  val animMoves by animateIntAsState(moves, tween(180), label = "p15_moves")
  val haptics = LocalHapticFeedback.current

  Card(
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("Пятнашки 15", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          Text(
            text = "Ходы: $animMoves" + if (bestMoves > 0) " • Лучшее: $bestMoves" else "",
            style = MaterialTheme.typography.labelMedium,
            color = NovaCyan,
          )
        }
        FilledTonalButton(
          onClick = {
            board = Puzzle15Logic.generateSolvableBoard()
            moves = 0
          },
          modifier = Modifier.testTag("game_p15_reset"),
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Перемешать")
        }
      }

      AnimatedVisibility(
        visible = isSolved,
        enter = NovaMotion.fluidExpandVertically(com.example.performance.LocalNovaPerf.current),
        exit = NovaMotion.fluidShrinkVertically(com.example.performance.LocalNovaPerf.current),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Головоломка решена за $moves ходов!",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(10.dp),
          )
        }
      }

      BoxWithConstraints(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(1f)
          .clip(RoundedCornerShape(18.dp))
          .background(MaterialTheme.colorScheme.surfaceContainerHighest)
          .padding(10.dp),
      ) {
        val density = LocalDensity.current
        val gapPx = with(density) { 8.dp.toPx() }
        val innerWidthPx = with(density) { maxWidth.toPx() }
        val tileSizePx = ((innerWidthPx - gapPx * 3f) / 4f).coerceAtLeast(16f)
        val tileSizeDp = with(density) { tileSizePx.toDp() }

        // Background cell wells
        for (idx in 0 until 16) {
          val r = idx / 4
          val c = idx % 4
          val slotX = (c * (tileSizePx + gapPx)).roundToInt()
          val slotY = (r * (tileSizePx + gapPx)).roundToInt()
          Box(
            modifier = Modifier
              .offset { IntOffset(slotX, slotY) }
              .size(tileSizeDp)
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)),
          )
        }

        // Spatial gliding tiles 1..15 keyed by value so each tile moves smoothly in 2D
        for (tileValue in 1..15) {
          key(tileValue) {
            val idx = board.indexOf(tileValue)
            val r = idx / 4
            val c = idx % 4
            val targetOffset = IntOffset(
              x = (c * (tileSizePx + gapPx)).roundToInt(),
              y = (r * (tileSizePx + gapPx)).roundToInt(),
            )
            val animatedOffset by animateIntOffsetAsState(
              targetValue = targetOffset,
              animationSpec = NovaMotion.gameTileGlideSpec(),
              label = "p15_glide_$tileValue",
            )
            val canMove = Puzzle15Logic.canMove(board, idx)
            val inPlace = tileValue == idx + 1
            val bgColor by animateColorAsState(
              targetValue = when {
                inPlace -> Color(0xFF0EA5E9).copy(alpha = 0.30f)
                canMove -> ElectricIndigo.copy(alpha = 0.28f)
                else -> MaterialTheme.colorScheme.surface
              },
              animationSpec = tween(180),
              label = "p15_bg_$tileValue",
            )

            Box(
              modifier = Modifier
                .offset { animatedOffset }
                .size(tileSizeDp)
                .clip(RoundedCornerShape(12.dp))
                .background(bgColor)
                .border(
                  width = if (canMove) 1.5.dp else 1.dp,
                  color = when {
                    inPlace -> NovaCyan.copy(alpha = 0.72f)
                    canMove -> ElectricIndigo.copy(alpha = 0.75f)
                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                  },
                  shape = RoundedCornerShape(12.dp),
                )
                .clickable(enabled = canMove && !isSolved) {
                  val next = Puzzle15Logic.moveTile(board, idx)
                  if (next != board) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    board = next
                    moves++
                    if (Puzzle15Logic.isSolved(next)) {
                      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                      if (bestMoves == 0 || moves < bestMoves) bestMoves = moves
                      onScoreUpdate((200 - moves).coerceAtLeast(25))
                    }
                  }
                }
                .testTag("p15_tile_$idx"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = tileValue.toString(),
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (inPlace) NovaCyan else MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }
  }
}

// =========================================================================
// 7. Кибер-Реакция (Neon Reflex Tap) — плавный таймер, волны импульса и точность
// =========================================================================

@Composable
fun NovaReflexTapGameCard(
  onScoreUpdate: (Int) -> Unit = {},
) {
  val totalDurationMs = 25_000L
  var isRunning by remember { mutableStateOf(false) }
  var targetIdx by remember { mutableIntStateOf(4) }
  var timeLeftMs by remember { mutableIntStateOf(totalDurationMs.toInt()) }
  var score by remember { mutableIntStateOf(0) }
  var bestScore by remember { mutableIntStateOf(0) }
  var combo by remember { mutableIntStateOf(0) }
  var totalTaps by remember { mutableIntStateOf(0) }
  var hitTaps by remember { mutableIntStateOf(0) }
  var hitBurstCell by remember { mutableIntStateOf(-1) }
  var hitBurstNonce by remember { mutableIntStateOf(0) }
  val haptics = LocalHapticFeedback.current

  val animScore by animateIntAsState(score, tween(180), label = "reflex_score")

  LaunchedEffect(isRunning) {
    if (!isRunning) return@LaunchedEffect
    var prevNanos = 0L
    while (isRunning && timeLeftMs > 0) {
      withFrameNanos { nanos ->
        val dtMs = if (prevNanos == 0L) 16 else ((nanos - prevNanos) / 1_000_000L).toInt().coerceIn(1, 80)
        prevNanos = nanos
        val nextLeft = (timeLeftMs - dtMs).coerceAtLeast(0)
        timeLeftMs = nextLeft
        if (nextLeft <= 0) {
          isRunning = false
          if (score > bestScore) bestScore = score
          onScoreUpdate(score)
        }
      }
    }
  }

  val timeProgress = (timeLeftMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
  val timeLeftSec = (timeLeftMs + 999) / 1000
  val accuracyPct = if (totalTaps > 0) ((hitTaps * 100) / totalTaps).coerceIn(0, 100) else 100

  Card(
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Кибер-Реакция", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          Text(
            text = "Очки: $animScore • Комбо x${combo.coerceAtLeast(1)} • Точность $accuracyPct% • Рекорд: $bestScore",
            style = MaterialTheme.typography.labelMedium,
            color = NovaCyan,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Button(
          onClick = {
            score = 0
            combo = 0
            totalTaps = 0
            hitTaps = 0
            hitBurstCell = -1
            timeLeftMs = totalDurationMs.toInt()
            targetIdx = Random.nextInt(9)
            isRunning = true
          },
          modifier = Modifier.testTag("game_reflex_start"),
        ) {
          Icon(
            imageVector = if (isRunning) Icons.Filled.Refresh else Icons.Filled.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(if (isRunning) "Сброс" else "Старт")
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = if (isRunning) "Осталось ${timeLeftSec}с" else if (timeLeftMs == 0) "Раунд завершён!" else "Готово к старту",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "${timeLeftSec}с",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (timeLeftSec <= 5 && isRunning) MaterialTheme.colorScheme.error else NovaCyan,
          )
        }
        LinearProgressIndicator(
          progress = { timeProgress },
          color = if (timeLeftSec <= 5 && isRunning) MaterialTheme.colorScheme.error else NovaCyan,
          trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(999.dp)),
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (r in 0 until 3) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            for (c in 0 until 3) {
              val idx = r * 3 + c
              val isTarget = isRunning && idx == targetIdx
              val targetScale by animateFloatAsState(
                targetValue = if (isTarget) 1f else 0.93f,
                animationSpec = NovaMotion.overshootPopSpring(),
                label = "reflex_scale_$idx",
              )
              val bgColor by animateColorAsState(
                targetValue = if (isTarget) NovaCyan.copy(alpha = 0.30f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                animationSpec = tween(110),
                label = "reflex_bg_$idx",
              )
              val rippleProgress = remember(idx) { Animatable(0f) }
              LaunchedEffect(hitBurstNonce, idx) {
                if (hitBurstCell == idx && hitBurstNonce > 0) {
                  rippleProgress.snapTo(0.05f)
                  rippleProgress.animateTo(1f, tween(340))
                  rippleProgress.snapTo(0f)
                }
              }

              Box(
                modifier = Modifier
                  .weight(1f)
                  .aspectRatio(1f)
                  .graphicsLayer {
                    scaleX = targetScale
                    scaleY = targetScale
                  }
                  .clip(RoundedCornerShape(16.dp))
                  .background(bgColor)
                  .border(
                    width = if (isTarget) 2.dp else 1.dp,
                    color = if (isTarget) NovaCyan else Color.Transparent,
                    shape = RoundedCornerShape(16.dp),
                  )
                  .clickable(enabled = isRunning) {
                    totalTaps++
                    if (idx == targetIdx) {
                      hitTaps++
                      combo++
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      hitBurstCell = idx
                      hitBurstNonce++
                      score += 10 + (combo.coerceAtMost(6) * 2)
                      if (score > bestScore) bestScore = score
                      onScoreUpdate(score)
                      var next = Random.nextInt(9)
                      if (next == targetIdx) next = (next + 1) % 9
                      targetIdx = next
                    } else {
                      combo = 0
                    }
                  }
                  .testTag("reflex_cell_$idx"),
                contentAlignment = Alignment.Center,
              ) {
                val rp = rippleProgress.value
                if (rp > 0f && rp < 1f) {
                  Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                      color = NovaCyan.copy(alpha = (1f - rp) * 0.65f),
                      radius = size.minDimension * (0.25f + rp * 0.45f),
                      style = Stroke(width = 4f * (1f - rp)),
                    )
                  }
                }
                Text(
                  text = if (isTarget) "⚡" else "•",
                  fontSize = if (isTarget) 32.sp else 20.sp,
                  color = if (isTarget) NovaCyan else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                )
              }
            }
          }
        }
      }
    }
  }
}

// =========================================================================
// 8. Неон-Флаппи (Nova Hopper) — 60fps Canvas аркада со звёздами, наклоном и следом
// =========================================================================

@Composable
fun NovaHopperGameCard(
  onScoreUpdate: (Int) -> Unit = {},
) {
  var isRunning by remember { mutableStateOf(false) }
  var gameOver by remember { mutableStateOf(false) }
  var score by remember { mutableIntStateOf(0) }
  var bestScore by remember { mutableIntStateOf(0) }
  val haptics = LocalHapticFeedback.current

  // Physics kept outside Compose state; Canvas reads single renderPhase float
  val birdY = remember { mutableFloatStateOf(0.45f) }
  val birdVy = remember { mutableFloatStateOf(0f) }
  val pipeX = remember { mutableFloatStateOf(1.15f) }
  val gapCenterY = remember { mutableFloatStateOf(0.48f) }
  val renderPhase = remember { mutableFloatStateOf(0f) }
  val trailY = remember { FloatArray(10) { 0.45f } }
  val starSeeds = remember {
    List(22) { idx ->
      Triple(
        ((idx * 37) % 100) / 100f,
        ((idx * 61 + 17) % 100) / 100f,
        if (idx % 3 == 0) 0.14f else 0.07f,
      )
    }
  }

  fun resetHopper(startNow: Boolean) {
    birdY.floatValue = 0.45f
    birdVy.floatValue = 0f
    pipeX.floatValue = 1.15f
    gapCenterY.floatValue = 0.48f
    trailY.fill(0.45f)
    score = 0
    gameOver = false
    isRunning = startNow
    renderPhase.floatValue += 0.001f
  }

  LaunchedEffect(isRunning, gameOver) {
    if (!isRunning || gameOver) return@LaunchedEffect
    var prevNanos = 0L
    var trailAccum = 0f
    var pipeScored = false
    while (isRunning && !gameOver) {
      withFrameNanos { nanos ->
        val dt = if (prevNanos == 0L) 0.016f else ((nanos - prevNanos) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
        prevNanos = nanos

        birdVy.floatValue += 1.65f * dt
        birdY.floatValue += birdVy.floatValue * dt
        pipeX.floatValue -= (0.48f + (score * 0.004f).coerceAtMost(0.30f)) * dt

        trailAccum += dt
        if (trailAccum >= 0.025f) {
          trailAccum = 0f
          for (i in trailY.size - 1 downTo 1) {
            trailY[i] = trailY[i - 1]
          }
          trailY[0] = birdY.floatValue
        }

        if (pipeX.floatValue < 0.24f && !pipeScored) {
          pipeScored = true
          score += 10
          if (score > bestScore) bestScore = score
          onScoreUpdate(score)
        }
        if (pipeX.floatValue < -0.14f) {
          pipeX.floatValue = 1.12f
          gapCenterY.floatValue = 0.25f + Random.nextFloat() * 0.50f
          pipeScored = false
        }

        val birdX = 0.26f
        val halfGap = 0.145f
        val hitsPipeX = pipeX.floatValue in (birdX - 0.07f)..(birdX + 0.07f)
        val hitsPipeY = birdY.floatValue < (gapCenterY.floatValue - halfGap) ||
          birdY.floatValue > (gapCenterY.floatValue + halfGap)
        if (birdY.floatValue !in 0.04f..0.96f || (hitsPipeX && hitsPipeY)) {
          gameOver = true
          isRunning = false
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        renderPhase.floatValue = (renderPhase.floatValue + dt) % 1000f
      }
    }
  }

  Card(
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("Неон-Флаппи", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          Text(
            text = "Очки: $score • Рекорд: $bestScore",
            style = MaterialTheme.typography.labelMedium,
            color = NovaCyan,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (!gameOver) {
            Button(
              onClick = { isRunning = !isRunning },
              modifier = Modifier.testTag("game_hopper_toggle"),
            ) {
              Icon(
                imageVector = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(if (isRunning) "Пауза" else "Летим")
            }
          }
          OutlinedButton(
            onClick = { resetHopper(startNow = true) },
            modifier = Modifier.testTag("game_hopper_reset"),
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          }
        }
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(250.dp)
          .clip(RoundedCornerShape(18.dp))
          .background(Brush.verticalGradient(listOf(Color(0xFF060C1A), Color(0xFF0F1D3A))))
          .pointerInput(Unit) {
            detectTapGestures {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              if (gameOver) {
                resetHopper(startNow = true)
              } else {
                if (!isRunning) isRunning = true
                birdVy.floatValue = -0.62f
              }
            }
          }
          .testTag("game_hopper_canvas"),
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val phase = renderPhase.floatValue
          val w = size.width
          val h = size.height

          // 2-layer parallax neon starfield
          for ((sx0, sy0, speed) in starSeeds) {
            val sx = (((sx0 - phase * speed) % 1f) + 1f) % 1f * w
            val sy = sy0 * h
            drawCircle(
              color = Color.White.copy(alpha = if (speed > 0.1f) 0.42f else 0.18f),
              radius = if (speed > 0.1f) 2.4f else 1.4f,
              center = Offset(sx, sy),
            )
          }

          // Neon gradient pipes with glowing caps
          val pX = pipeX.floatValue * w
          val pipeW = w * 0.11f
          val halfGapH = h * 0.145f
          val gapY = gapCenterY.floatValue * h
          val topPipeH = (gapY - halfGapH).coerceAtLeast(0f)
          val bottomPipeTop = (gapY + halfGapH).coerceAtMost(h)
          val pipeBrush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF4338CA), ElectricIndigo, Color(0xFF818CF8)),
            startX = pX - pipeW / 2f,
            endX = pX + pipeW / 2f,
          )
          drawRoundRect(
            brush = pipeBrush,
            topLeft = Offset(pX - pipeW / 2f, -12f),
            size = Size(pipeW, topPipeH + 12f),
            cornerRadius = CornerRadius(12f, 12f),
          )
          if (topPipeH > 8f) {
            drawRoundRect(
              color = NovaCyan.copy(alpha = 0.72f),
              topLeft = Offset(pX - pipeW / 2f - 4f, topPipeH - 10f),
              size = Size(pipeW + 8f, 10f),
              cornerRadius = CornerRadius(6f, 6f),
            )
          }
          drawRoundRect(
            brush = pipeBrush,
            topLeft = Offset(pX - pipeW / 2f, bottomPipeTop),
            size = Size(pipeW, (h - bottomPipeTop + 12f).coerceAtLeast(0f)),
            cornerRadius = CornerRadius(12f, 12f),
          )
          if (bottomPipeTop < h - 8f) {
            drawRoundRect(
              color = NovaCyan.copy(alpha = 0.72f),
              topLeft = Offset(pX - pipeW / 2f - 4f, bottomPipeTop),
              size = Size(pipeW + 8f, 10f),
              cornerRadius = CornerRadius(6f, 6f),
            )
          }

          // Exhaust trail particles
          val bx = w * 0.26f
          val by = birdY.floatValue * h
          val r = (h * 0.055f).coerceIn(12f, 20f)
          val bob = sin(phase * 6f) * 2f
          for (i in trailY.indices) {
            val tFrac = 1f - i.toFloat() / trailY.size
            val tx = bx - (i + 1) * (w * 0.017f)
            val ty = trailY[i] * h + bob
            drawCircle(
              color = NovaCyan.copy(alpha = 0.28f * tFrac),
              radius = r * 0.45f * tFrac,
              center = Offset(tx, ty),
            )
          }

          // Tilted bird/craft rotated smoothly by vertical velocity
          val tiltDeg = (birdVy.floatValue * 48f).coerceIn(-28f, 45f)
          rotate(degrees = tiltDeg, pivot = Offset(bx, by + bob)) {
            drawCircle(
              color = NovaCyan.copy(alpha = 0.28f),
              radius = r * 1.65f,
              center = Offset(bx, by + bob),
            )
            val nosePath = Path().apply {
              moveTo(bx + r * 1.25f, by + bob)
              lineTo(bx + r * 0.4f, by - r * 0.55f + bob)
              lineTo(bx + r * 0.4f, by + r * 0.55f + bob)
              close()
            }
            drawPath(nosePath, color = ElectricIndigo)
            drawCircle(
              color = NovaCyan,
              radius = r,
              center = Offset(bx, by + bob),
            )
            drawCircle(
              color = Color.White,
              radius = r * 0.30f,
              center = Offset(bx + r * 0.35f, by - r * 0.18f + bob),
            )
          }
        }
        if (!isRunning || gameOver) {
          Surface(
            color = Color.Black.copy(alpha = 0.56f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.align(Alignment.Center),
          ) {
            Text(
              text = if (gameOver) "Столкновение! Нажмите для рестарта" else "Нажмите по экрану для прыжка",
              color = Color.White,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
          }
        }
      }
    }
  }
}

// =========================================================================
// 9. 5 Букв (WordPuzzle5Logic + NovaWordPuzzle5GameCard)
// =========================================================================

enum class Word5LetterState {
  EMPTY,
  CORRECT,
  PRESENT,
  ABSENT,
}

object WordPuzzle5Logic {
  val dictionary: List<String> = listOf(
    "МЕЧТА", "ВЕТЕР", "ОКЕАН", "ЛАМПА", "КНИГА",
    "ГОРОД", "ПТИЦА", "ВОЛНА", "ШТОРМ", "ИСКРА",
    "ЗЕМЛЯ", "БЕРЕГ", "ПОЕЗД", "СЛОВО", "ТАЙНА",
    "МАЯКИ", "ЭКРАН", "РАДИО", "АРБУЗ", "ВРЕМЯ",
  )

  fun pickRandomWord(exclude: String = ""): String {
    val candidates = dictionary.filter { it != exclude }.ifEmpty { dictionary }
    return candidates[Random.nextInt(candidates.size)]
  }

  fun evaluateGuess(target: String, guess: String): List<Word5LetterState> {
    val cleanTarget = target.uppercase()
    val cleanGuess = guess.uppercase()
    if (cleanTarget.length != 5 || cleanGuess.length != 5) {
      return List(5) { Word5LetterState.ABSENT }
    }
    val result = MutableList(5) { Word5LetterState.ABSENT }
    val remainingCounts = HashMap<Char, Int>()
    for (i in 0 until 5) {
      if (cleanGuess[i] == cleanTarget[i]) {
        result[i] = Word5LetterState.CORRECT
      } else {
        remainingCounts[cleanTarget[i]] = (remainingCounts[cleanTarget[i]] ?: 0) + 1
      }
    }
    for (i in 0 until 5) {
      if (result[i] == Word5LetterState.CORRECT) continue
      val ch = cleanGuess[i]
      val avail = remainingCounts[ch] ?: 0
      if (avail > 0) {
        result[i] = Word5LetterState.PRESENT
        remainingCounts[ch] = avail - 1
      }
    }
    return result
  }
}

private val CYRILLIC_KEYBOARD_ROWS = listOf(
  listOf("Й", "Ц", "У", "К", "Е", "Н", "Г", "Ш", "Щ", "З", "Х"),
  listOf("Ф", "Ы", "В", "А", "П", "Р", "О", "Л", "Д", "Ж", "Э"),
  listOf("Я", "Ч", "С", "М", "И", "Т", "Ь", "Б", "Ю"),
)

@Composable
fun NovaWordPuzzle5GameCard(
  onScoreUpdate: (Int) -> Unit = {},
) {
  var targetWord by remember { mutableStateOf(WordPuzzle5Logic.pickRandomWord()) }
  var guesses by remember { mutableStateOf<List<String>>(emptyList()) }
  var currentInput by remember { mutableStateOf("") }
  var streak by remember { mutableIntStateOf(0) }
  var totalScore by remember { mutableIntStateOf(0) }
  val haptics = LocalHapticFeedback.current

  val won = guesses.any { it == targetWord }
  val lost = !won && guesses.size >= 6
  val finished = won || lost

  val letterStatusMap = remember(guesses, targetWord) {
    val map = HashMap<Char, Word5LetterState>()
    guesses.forEach { g ->
      val states = WordPuzzle5Logic.evaluateGuess(targetWord, g)
      g.forEachIndexed { idx, ch ->
        val next = states[idx]
        val prev = map[ch]
        val priority = { s: Word5LetterState ->
          when (s) {
            Word5LetterState.CORRECT -> 3
            Word5LetterState.PRESENT -> 2
            Word5LetterState.ABSENT -> 1
            Word5LetterState.EMPTY -> 0
          }
        }
        if (prev == null || priority(next) > priority(prev)) {
          map[ch] = next
        }
      }
    }
    map
  }

  fun startNewWord(resetStreak: Boolean) {
    if (resetStreak) streak = 0
    targetWord = WordPuzzle5Logic.pickRandomWord(exclude = targetWord)
    guesses = emptyList()
    currentInput = ""
  }

  fun submitGuess() {
    if (finished || currentInput.length != 5) return
    val submitted = currentInput.uppercase()
    val nextGuesses = guesses + submitted
    guesses = nextGuesses
    currentInput = ""
    if (submitted == targetWord) {
      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
      streak++
      val roundPoints = ((7 - nextGuesses.size) * 25 + streak * 15).coerceAtLeast(30)
      totalScore += roundPoints
      onScoreUpdate(totalScore)
    } else if (nextGuesses.size >= 6) {
      streak = 0
    } else {
      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
  }

  Card(
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("5 Букв", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          Text(
            text = "Очки: $totalScore • Серия побед: $streak",
            style = MaterialTheme.typography.labelMedium,
            color = NovaCyan,
          )
        }
        FilledTonalButton(
          onClick = { startNewWord(resetStreak = !won) },
          modifier = Modifier.testTag("game_word5_reset"),
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(if (won) "Дальше" else "Слово")
        }
      }

      Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        for (rowIdx in 0 until 6) {
          val rowWord = when {
            rowIdx < guesses.size -> guesses[rowIdx]
            rowIdx == guesses.size -> currentInput
            else -> ""
          }
          val rowStates = if (rowIdx < guesses.size) {
            WordPuzzle5Logic.evaluateGuess(targetWord, rowWord)
          } else {
            List(5) { Word5LetterState.EMPTY }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            for (colIdx in 0 until 5) {
              val ch = rowWord.getOrNull(colIdx)?.toString().orEmpty()
              val st = rowStates[colIdx]
              val cellBg by animateColorAsState(
                targetValue = when (st) {
                  Word5LetterState.CORRECT -> Color(0xFF10B981).copy(alpha = 0.85f)
                  Word5LetterState.PRESENT -> Color(0xFFF59E0B).copy(alpha = 0.82f)
                  Word5LetterState.ABSENT -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)
                  Word5LetterState.EMPTY -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                animationSpec = tween(220),
                label = "w5_cell_${rowIdx}_$colIdx",
              )
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(44.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(cellBg)
                  .border(
                    width = if (rowIdx == guesses.size && ch.isNotEmpty()) 1.5.dp else 1.dp,
                    color = if (st == Word5LetterState.EMPTY && ch.isNotEmpty()) NovaCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(10.dp),
                  ),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = ch,
                  fontSize = 18.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = if (st == Word5LetterState.CORRECT || st == Word5LetterState.PRESENT) {
                    Color.White
                  } else {
                    MaterialTheme.colorScheme.onSurface
                  },
                )
              }
            }
          }
        }
      }

      if (finished) {
        Surface(
          color = if (won) Color(0xFF10B981).copy(alpha = 0.18f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = if (won) "Угадано! Слово: $targetWord" else "Загаданное слово: $targetWord",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(10.dp),
          )
        }
      }

      Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        CYRILLIC_KEYBOARD_ROWS.forEach { keyRow ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            keyRow.forEach { keyChar ->
              val keyState = letterStatusMap[keyChar.first()] ?: Word5LetterState.EMPTY
              val bgColor = when (keyState) {
                Word5LetterState.CORRECT -> Color(0xFF10B981).copy(alpha = 0.8f)
                Word5LetterState.PRESENT -> Color(0xFFF59E0B).copy(alpha = 0.8f)
                Word5LetterState.ABSENT -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.4f)
                Word5LetterState.EMPTY -> MaterialTheme.colorScheme.surfaceContainerHighest
              }
              Surface(
                color = bgColor,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(34.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .clickable(enabled = !finished && currentInput.length < 5) {
                    currentInput += keyChar
                  }
                  .testTag("game_word5_key_$keyChar"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = keyChar,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (keyState == Word5LetterState.CORRECT || keyState == Word5LetterState.PRESENT) Color.White else MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = {
              if (currentInput.isNotEmpty()) currentInput = currentInput.dropLast(1)
            },
            enabled = !finished && currentInput.isNotEmpty(),
            modifier = Modifier.weight(1f).testTag("game_word5_backspace"),
          ) {
            Text("⌫ Стереть")
          }
          Button(
            onClick = { submitGuess() },
            enabled = !finished && currentInput.length == 5,
            modifier = Modifier.weight(1.3f).testTag("game_word5_submit"),
          ) {
            Text("Проверить")
          }
        }
      }
    }
  }
}

// =========================================================================
// 10. Неон-Саймон (NeonSimonLogic + NovaNeonSimonGameCard)
// =========================================================================

object NeonSimonLogic {
  fun nextSequence(current: List<Int>, nextPad: Int = Random.nextInt(4)): List<Int> =
    current + nextPad.coerceIn(0, 3)

  fun isPrefixMatch(sequence: List<Int>, userInputs: List<Int>): Boolean {
    if (userInputs.size > sequence.size) return false
    return userInputs.indices.all { idx -> sequence[idx] == userInputs[idx] }
  }
}

@Composable
fun NovaNeonSimonGameCard(
  onScoreUpdate: (Int) -> Unit = {},
) {
  var sequence by remember { mutableStateOf<List<Int>>(emptyList()) }
  var userStep by remember { mutableIntStateOf(0) }
  var activePad by remember { mutableIntStateOf(-1) }
  var isShowingSeq by remember { mutableStateOf(false) }
  var isPlayingRound by remember { mutableStateOf(false) }
  var gameOver by remember { mutableStateOf(false) }
  var score by remember { mutableIntStateOf(0) }
  var bestScore by remember { mutableIntStateOf(0) }
  var flashTrigger by remember { mutableIntStateOf(0) }
  val haptics = LocalHapticFeedback.current

  val padDefs = remember {
    listOf(
      Color(0xFF06B6D4) to "Циан",
      Color(0xFF6366F1) to "Индиго",
      Color(0xFF10B981) to "Изумруд",
      Color(0xFFEC4899) to "Неон",
    )
  }

  LaunchedEffect(flashTrigger) {
    if (flashTrigger <= 0 || sequence.isEmpty()) return@LaunchedEffect
    isShowingSeq = true
    userStep = 0
    delay(320L)
    val speedMs = (420L - sequence.size * 18L).coerceAtLeast(180L)
    sequence.forEach { padIdx ->
      activePad = padIdx
      delay(speedMs)
      activePad = -1
      delay(140L)
    }
    isShowingSeq = false
  }

  fun startSimonGame() {
    score = 0
    gameOver = false
    isPlayingRound = true
    sequence = NeonSimonLogic.nextSequence(emptyList())
    flashTrigger++
  }

  fun onPadTapped(padIdx: Int) {
    if (!isPlayingRound || isShowingSeq || gameOver) return
    val expected = sequence.getOrNull(userStep) ?: return
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    if (padIdx == expected) {
      val nextStep = userStep + 1
      if (nextStep >= sequence.size) {
        score += sequence.size * 15
        if (score > bestScore) bestScore = score
        onScoreUpdate(score)
        userStep = 0
        sequence = NeonSimonLogic.nextSequence(sequence)
        flashTrigger++
      } else {
        userStep = nextStep
      }
    } else {
      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
      gameOver = true
      isPlayingRound = false
      if (score > bestScore) bestScore = score
      onScoreUpdate(score)
    }
  }

  Card(
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Неон-Саймон", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          Text(
            text = "Раунд ${sequence.size} • Очки: $score • Рекорд: $bestScore",
            style = MaterialTheme.typography.labelMedium,
            color = NovaCyan,
          )
        }
        Button(
          onClick = { startSimonGame() },
          modifier = Modifier.testTag("game_simon_start"),
        ) {
          Icon(
            imageVector = if (isPlayingRound) Icons.Filled.Refresh else Icons.Filled.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(if (isPlayingRound) "Заново" else "Старт")
        }
      }

      Text(
        text = when {
          gameOver -> "Ошибка! Нажмите «Старт», чтобы попробовать снова."
          !isPlayingRound -> "Запомните световую последовательность и повторите её."
          isShowingSeq -> "Запоминайте последовательность..."
          else -> "Ваш ход: шаг ${userStep + 1} из ${sequence.size}"
        },
        style = MaterialTheme.typography.bodySmall,
        color = if (gameOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (r in 0 until 2) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            for (c in 0 until 2) {
              val padIdx = r * 2 + c
              val (padColor, padLabel) = padDefs[padIdx]
              val lit = activePad == padIdx
              val scale by animateFloatAsState(
                targetValue = if (lit) 1.05f else 0.96f,
                animationSpec = NovaMotion.overshootPopSpring(),
                label = "simon_pad_scale_$padIdx",
              )
              val fill by animateColorAsState(
                targetValue = if (lit) padColor else padColor.copy(alpha = 0.26f),
                animationSpec = tween(120),
                label = "simon_pad_color_$padIdx",
              )
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(104.dp)
                  .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                  }
                  .clip(RoundedCornerShape(20.dp))
                  .background(fill)
                  .border(
                    width = if (lit) 2.5.dp else 1.5.dp,
                    color = if (lit) Color.White else padColor.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(20.dp),
                  )
                  .clickable(enabled = isPlayingRound && !isShowingSeq && !gameOver) {
                    onPadTapped(padIdx)
                  }
                  .testTag("simon_pad_$padIdx"),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = padLabel,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = if (lit) Color.White else padColor,
                )
              }
            }
          }
        }
      }
    }
  }
}

