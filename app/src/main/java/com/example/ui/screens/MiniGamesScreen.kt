package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.material.icons.filled.Abc
import androidx.compose.material.icons.filled.TouchApp
import com.example.data.model.LocalNovaStrings
import com.example.minigames.MiniGameDescriptor
import com.example.minigames.MiniGamesFrameworkHost
import com.example.minigames.NovaHopperGameCard
import com.example.minigames.NovaMemoryMatchGameCard
import com.example.minigames.NovaNeonSimonGameCard
import com.example.minigames.NovaPuzzle15GameCard
import com.example.minigames.NovaReflexTapGameCard
import com.example.minigames.NovaWordPuzzle5GameCard
import com.example.minigames.SnakeMoveDir
import com.example.minigames.SnakeTurnQueue
import com.example.minigames.TttDifficulty
import com.example.minigames.TttSolver
import com.example.minigames.rememberMiniGameManager
import com.example.ui.components.LocalNovaLiquidGlassEnabled
import com.example.ui.components.novaGlassAmbientBackground
import com.example.ui.components.novaLiquidGlassSheen
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaMotion
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class NovaMiniGame(val titleRu: String, val subtitleRu: String) {
  G2048("2048 Notechat", "Складывайте плитки до 2048"),
  TICTACTOE("Крестики-нолики", "Минимакс-бот без поражений или вдвоём"),
  MINESWEEPER("Сапёр 8×8", "Найдите 10 мин без подрыва"),
  SNAKE("Змейка", "Плавные 60 FPS — собирайте кристаллы"),
  MEMORY("Найди пару", "3D-переворот карточек на память"),
  PUZZLE15("Пятнашки 15", "Классическая сдвиговая головоломка"),
  REFLEX("Кибер-Реакция", "Ловите импульсы и копите комбо"),
  FLAPPY("Неон-Флаппи", "Аркада с прыжками сквозь врата"),
  WORD5("5 Букв", "Угадайте русское слово из 5 букв"),
  SIMON("Неон-Саймон", "Повторяйте световые последовательности"),
  LIGHTS_OUT("Выключи свет", "Погасите все 5×5 неоновых огней"),
  MATH_SPRINT("Мат-Спринт", "Быстрый счёт на время с сериями"),
}

fun buildNovaMiniGameDescriptors(): List<MiniGameDescriptor> = listOf(
  MiniGameDescriptor(
    id = NovaMiniGame.G2048.name,
    title = NovaMiniGame.G2048.titleRu,
    subtitle = NovaMiniGame.G2048.subtitleRu,
    category = "Головоломка",
    accentColor = NovaCyan,
    icon = Icons.Filled.GridView,
  ) { scope ->
    Nova2048GameCard(onScoreUpdate = scope::reportScore)
  },
  MiniGameDescriptor(
    id = NovaMiniGame.TICTACTOE.name,
    title = NovaMiniGame.TICTACTOE.titleRu,
    subtitle = NovaMiniGame.TICTACTOE.subtitleRu,
    category = "Классика",
    accentColor = ElectricIndigo,
    icon = Icons.Filled.GridOn,
  ) { scope ->
    NovaTicTacToeGameCard(onWinsUpdate = scope::reportScore)
  },
  MiniGameDescriptor(
    id = NovaMiniGame.MINESWEEPER.name,
    title = NovaMiniGame.MINESWEEPER.titleRu,
    subtitle = NovaMiniGame.MINESWEEPER.subtitleRu,
    category = "Логика",
    accentColor = Color(0xFF38BDF8),
    icon = Icons.Filled.Flag,
  ) { scope ->
    NovaMinesweeperGameCard(onWinScore = scope::reportScore)
  },
  MiniGameDescriptor(
    id = NovaMiniGame.SNAKE.name,
    title = NovaMiniGame.SNAKE.titleRu,
    subtitle = NovaMiniGame.SNAKE.subtitleRu,
    category = "Аркада",
    accentColor = Color(0xFF34D399),
    icon = Icons.Filled.Gesture,
  ) { scope ->
    NovaSnakeGameCard(onScoreUpdate = scope::reportScore)
  },
  MiniGameDescriptor(
    id = NovaMiniGame.MEMORY.name,
    title = NovaMiniGame.MEMORY.titleRu,
    subtitle = NovaMiniGame.MEMORY.subtitleRu,
    category = "Память",
    accentColor = Color(0xFFA855F7),
    icon = Icons.Filled.Psychology,
  ) { scope ->
    NovaMemoryMatchGameCard(onScoreUpdate = scope::reportScore)
  },
  MiniGameDescriptor(
    id = NovaMiniGame.PUZZLE15.name,
    title = NovaMiniGame.PUZZLE15.titleRu,
    subtitle = NovaMiniGame.PUZZLE15.subtitleRu,
    category = "Головоломка",
    accentColor = Color(0xFF0EA5E9),
    icon = Icons.Filled.Extension,
  ) { scope ->
    NovaPuzzle15GameCard(onScoreUpdate = scope::reportScore)
  },
  MiniGameDescriptor(
    id = NovaMiniGame.REFLEX.name,
    title = NovaMiniGame.REFLEX.titleRu,
    subtitle = NovaMiniGame.REFLEX.subtitleRu,
    category = "Реакция",
    accentColor = Color(0xFFF59E0B),
    icon = Icons.Filled.Bolt,
  ) { scope ->
    NovaReflexTapGameCard(onScoreUpdate = scope::reportScore)
  },
  MiniGameDescriptor(
    id = NovaMiniGame.FLAPPY.name,
    title = NovaMiniGame.FLAPPY.titleRu,
    subtitle = NovaMiniGame.FLAPPY.subtitleRu,
    category = "Аркада",
    accentColor = Color(0xFFEC4899),
    icon = Icons.Filled.FlightTakeoff,
  ) { scope ->
    NovaHopperGameCard(onScoreUpdate = scope::reportScore)
  },
  MiniGameDescriptor(
    id = NovaMiniGame.WORD5.name,
    title = NovaMiniGame.WORD5.titleRu,
    subtitle = NovaMiniGame.WORD5.subtitleRu,
    category = "Слова",
    accentColor = Color(0xFF22C55E),
    icon = Icons.Filled.Abc,
  ) { scope ->
    NovaWordPuzzle5GameCard(onScoreUpdate = scope::reportScore)
  },
  MiniGameDescriptor(
    id = NovaMiniGame.SIMON.name,
    title = NovaMiniGame.SIMON.titleRu,
    subtitle = NovaMiniGame.SIMON.subtitleRu,
    category = "Память",
    accentColor = Color(0xFF8B5CF6),
    icon = Icons.Filled.TouchApp,
  ) { scope ->
    NovaNeonSimonGameCard(onScoreUpdate = scope::reportScore)
  },
  MiniGameDescriptor(
    id = NovaMiniGame.LIGHTS_OUT.name,
    title = NovaMiniGame.LIGHTS_OUT.titleRu,
    subtitle = NovaMiniGame.LIGHTS_OUT.subtitleRu,
    category = "Головоломка",
    accentColor = NovaCyan,
    icon = Icons.Filled.GridOn,
  ) { scope ->
    com.example.ui.components.NovaLightsOutGameCard(onScoreUpdate = scope::reportScore)
  },
  MiniGameDescriptor(
    id = NovaMiniGame.MATH_SPRINT.name,
    title = NovaMiniGame.MATH_SPRINT.titleRu,
    subtitle = NovaMiniGame.MATH_SPRINT.subtitleRu,
    category = "Аркада",
    accentColor = Color(0xFFF59E0B),
    icon = Icons.Filled.Bolt,
  ) { scope ->
    com.example.ui.components.NovaMathSprintGameCard(onScoreUpdate = scope::reportScore)
  },
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiniGamesScreen(
  persistedBestScores: Map<String, Int> = emptyMap(),
  onPersistBestScore: (String, Int) -> Unit = { _, _ -> },
  modifier: Modifier = Modifier,
) {
  val descriptors = remember { buildNovaMiniGameDescriptors() }
  val gameManager = rememberMiniGameManager(
    games = descriptors,
    initialGameId = null,
    initialBestScores = persistedBestScores,
    onBestScoreChanged = onPersistBestScore,
  )
  val uiStrings = LocalNovaStrings.current
  val activeSubtitle = gameManager.activeGame?.subtitle ?: uiStrings.miniGamesSubtitle

  val liquidGlassEnabled = LocalNovaLiquidGlassEnabled.current

  Scaffold(
    modifier = modifier
      .then(
        if (liquidGlassEnabled) {
          Modifier.novaGlassAmbientBackground(
            primaryGlowAlpha = 0.20f,
            secondaryGlowAlpha = 0.16f,
            tertiaryGlowAlpha = 0.13f,
          )
        } else {
          Modifier
        },
      )
      .testTag("mini_games_screen"),
    containerColor = if (liquidGlassEnabled) Color.Transparent else MaterialTheme.colorScheme.background,
    topBar = {
      val isDarkGames = com.example.ui.components.isNovaDarkSurface()
      TopAppBar(
        modifier = if (liquidGlassEnabled) {
          Modifier.novaLiquidGlassSheen(accentColor = NovaCyan, intensity = 0.45f)
        } else {
          Modifier
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = if (liquidGlassEnabled) {
            MaterialTheme.colorScheme.surface.copy(alpha = if (isDarkGames) 0.28f else 0.46f)
          } else {
            MaterialTheme.colorScheme.surface
          },
        ),
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.SportsEsports,
              contentDescription = null,
              tint = NovaCyan,
            )
            Column {
              Text(uiStrings.miniGamesTitle)
              AnimatedContent(
                targetState = activeSubtitle,
                transitionSpec = {
                  (slideInVertically { it / 2 } + fadeIn(tween(180))) togetherWith
                    (slideOutVertically { -it / 2 } + fadeOut(tween(140)))
                },
                label = "mini_game_subtitle",
              ) { subtitle ->
                Text(
                  text = subtitle,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        },
      )
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .navigationBarsPadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      val containerMaxWidth = if (maxWidth >= 700.dp) 860.dp else 640.dp
      MiniGamesFrameworkHost(
        manager = gameManager,
        modifier = Modifier
          .widthIn(max = containerMaxWidth)
          .fillMaxSize(),
      )
    }
  }
}

@Composable
private fun PressBounceTonalButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
  content: @Composable RowScope.() -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (pressed) 0.90f else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessHigh,
    ),
    label = "dpad_press_scale",
  )
  FilledTonalButton(
    onClick = onClick,
    interactionSource = interactionSource,
    contentPadding = contentPadding,
    modifier = modifier.graphicsLayer {
      scaleX = scale
      scaleY = scale
    },
    content = content,
  )
}

// =========================================================================
// 1. 2048 Nova
// =========================================================================

private enum class MoveDir { UP, DOWN, LEFT, RIGHT }

private fun init2048Board(): List<Int> {
  val board = MutableList(16) { 0 }
  spawn2048Tile(board)
  spawn2048Tile(board)
  return board
}

private fun spawn2048Tile(board: MutableList<Int>) {
  val empty = board.indices.filter { board[it] == 0 }
  if (empty.isEmpty()) return
  val idx = empty[Random.nextInt(empty.size)]
  board[idx] = if (Random.nextFloat() < 0.9f) 2 else 4
}

private fun slideLine2048(line: List<Int>): Pair<List<Int>, Int> {
  val nonZero = line.filter { it != 0 }.toMutableList()
  val merged = mutableListOf<Int>()
  var scoreGain = 0
  var i = 0
  while (i < nonZero.size) {
    if (i + 1 < nonZero.size && nonZero[i] == nonZero[i + 1]) {
      val doubled = nonZero[i] * 2
      merged.add(doubled)
      scoreGain += doubled
      i += 2
    } else {
      merged.add(nonZero[i])
      i += 1
    }
  }
  while (merged.size < 4) merged.add(0)
  return merged to scoreGain
}

private fun move2048Board(board: List<Int>, dir: MoveDir): Triple<List<Int>, Int, Boolean> {
  val next = board.toMutableList()
  var totalGain = 0
  for (i in 0 until 4) {
    val line = when (dir) {
      MoveDir.LEFT -> (0 until 4).map { c -> next[i * 4 + c] }
      MoveDir.RIGHT -> (3 downTo 0).map { c -> next[i * 4 + c] }
      MoveDir.UP -> (0 until 4).map { r -> next[r * 4 + i] }
      MoveDir.DOWN -> (3 downTo 0).map { r -> next[r * 4 + i] }
    }
    val (slid, gain) = slideLine2048(line)
    totalGain += gain
    when (dir) {
      MoveDir.LEFT -> (0 until 4).forEach { c -> next[i * 4 + c] = slid[c] }
      MoveDir.RIGHT -> (0 until 4).forEach { idx -> next[i * 4 + (3 - idx)] = slid[idx] }
      MoveDir.UP -> (0 until 4).forEach { r -> next[r * 4 + i] = slid[r] }
      MoveDir.DOWN -> (0 until 4).forEach { idx -> next[(3 - idx) * 4 + i] = slid[idx] }
    }
  }
  val changed = next != board
  if (changed) {
    spawn2048Tile(next)
  }
  return Triple(next, totalGain, changed)
}

private fun canMove2048(board: List<Int>): Boolean {
  if (board.any { it == 0 }) return true
  for (r in 0 until 4) {
    for (c in 0 until 4) {
      val v = board[r * 4 + c]
      if (c + 1 < 4 && board[r * 4 + c + 1] == v) return true
      if (r + 1 < 4 && board[(r + 1) * 4 + c] == v) return true
    }
  }
  return false
}

@Composable
private fun Tile2048Cell(
  value: Int,
  modifier: Modifier = Modifier,
) {
  val targetBg = when (value) {
    0 -> MaterialTheme.colorScheme.surfaceContainer
    2 -> Color(0xFF1E3A5F)
    4 -> Color(0xFF224C7A)
    8 -> Color(0xFF0E7490)
    16 -> Color(0xFF0284C7)
    32 -> Color(0xFF2563EB)
    64 -> Color(0xFF4F46E5)
    128 -> Color(0xFF7C3AED)
    256 -> Color(0xFF9333EA)
    512 -> Color(0xFFDB2777)
    else -> Color(0xFF06B6D4)
  }
  val animatedBg by animateColorAsState(
    targetValue = targetBg,
    animationSpec = tween(durationMillis = 180),
    label = "tile_2048_bg",
  )
  val borderColor by animateColorAsState(
    targetValue = if (value >= 64) NovaCyan.copy(alpha = 0.65f) else Color.Transparent,
    animationSpec = tween(durationMillis = 220),
    label = "tile_2048_border",
  )

  var previousValue by remember { mutableIntStateOf(value) }
  val popScale = remember { Animatable(1f) }
  LaunchedEffect(value) {
    if (value != previousValue) {
      if (previousValue == 0 && value > 0) {
        popScale.snapTo(0.58f)
        popScale.animateTo(
          targetValue = 1f,
          animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
          ),
        )
      } else if (value > previousValue) {
        popScale.snapTo(1.16f)
        popScale.animateTo(
          targetValue = 1f,
          animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
          ),
        )
      }
      previousValue = value
    }
  }

  Box(
    modifier = modifier
      .aspectRatio(1f)
      .graphicsLayer {
        val s = popScale.value
        scaleX = s
        scaleY = s
      }
      .clip(RoundedCornerShape(12.dp))
      .background(animatedBg)
      .border(1.5.dp, borderColor, RoundedCornerShape(12.dp)),
    contentAlignment = Alignment.Center,
  ) {
    AnimatedVisibility(
      visible = value > 0,
      enter = fadeIn(tween(110)) + scaleIn(initialScale = 0.72f, animationSpec = tween(130)),
      exit = fadeOut(tween(80)) + scaleOut(targetScale = 0.72f, animationSpec = tween(80)),
    ) {
      Text(
        text = value.toString(),
        color = Color.White,
        fontWeight = FontWeight.Bold,
        fontSize = when {
          value >= 1000 -> 16.sp
          value >= 100 -> 18.sp
          else -> 21.sp
        },
      )
    }
  }
}

@Composable
private fun Nova2048GameCard(
  onScoreUpdate: (Int) -> Unit = {},
) {
  var board by remember { mutableStateOf(init2048Board()) }
  var score by remember { mutableIntStateOf(0) }
  var bestScore by remember { mutableIntStateOf(0) }
  var previousBoard by remember { mutableStateOf<List<Int>?>(null) }
  var previousScore by remember { mutableIntStateOf(0) }
  val hasWon = board.any { it >= 2048 }
  val gameOver = !canMove2048(board)
  val haptics = LocalHapticFeedback.current
  val scope = androidx.compose.runtime.rememberCoroutineScope()
  val nudgeX = remember { Animatable(0f) }
  val nudgeY = remember { Animatable(0f) }

  val animatedScore by animateIntAsState(
    targetValue = score,
    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
    label = "score_2048",
  )
  val animatedBest by animateIntAsState(
    targetValue = bestScore,
    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
    label = "best_2048",
  )
  val boardAlpha by animateFloatAsState(
    targetValue = if (gameOver) 0.74f else 1f,
    animationSpec = tween(260),
    label = "board_2048_alpha",
  )
  val scorePop = remember { Animatable(1f) }
  LaunchedEffect(score) {
    if (score > 0) {
      scorePop.snapTo(1.1f)
      scorePop.animateTo(
        1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
      )
    }
  }

  fun applyMove(dir: MoveDir) {
    if (gameOver) return
    val (next, gain, changed) = move2048Board(board, dir)
    if (changed) {
      previousBoard = board
      previousScore = score
      board = next
      score += gain
      if (score > bestScore) bestScore = score
      onScoreUpdate(score)
      if (gain > 0) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      }
      scope.launch {
        val dx = when (dir) {
          MoveDir.LEFT -> -10f
          MoveDir.RIGHT -> 10f
          else -> 0f
        }
        val dy = when (dir) {
          MoveDir.UP -> -10f
          MoveDir.DOWN -> 10f
          else -> 0f
        }
        nudgeX.snapTo(dx)
        nudgeY.snapTo(dy)
        nudgeX.animateTo(0f, NovaMotion.microSpring())
        nudgeY.animateTo(0f, NovaMotion.microSpring())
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
        Column(modifier = Modifier.weight(1f)) {
          Text("2048 Notechat", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          Text(
            text = "Счёт: $animatedScore • Рекорд: $animatedBest",
            style = MaterialTheme.typography.labelMedium,
            color = NovaCyan,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.graphicsLayer {
              val s = scorePop.value
              scaleX = s
              scaleY = s
            },
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (previousBoard != null) {
            PressBounceTonalButton(
              onClick = {
                previousBoard?.let { prev ->
                  board = prev
                  score = previousScore
                  previousBoard = null
                }
              },
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier = Modifier.testTag("game_2048_undo"),
            ) {
              Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Шаг назад", modifier = Modifier.size(16.dp))
            }
          }
          PressBounceTonalButton(
            onClick = {
              board = init2048Board()
              score = 0
              previousBoard = null
              previousScore = 0
            },
            modifier = Modifier.testTag("game_2048_reset"),
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Заново")
          }
        }
      }

      AnimatedVisibility(
        visible = hasWon || gameOver,
        enter = expandVertically(
          animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        ) + fadeIn(tween(200)),
        exit = shrinkVertically(animationSpec = tween(160)) + fadeOut(tween(140)),
      ) {
        Surface(
          color = if (hasWon) NovaCyan.copy(alpha = 0.2f) else MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = if (hasWon) "Победа! Вы собрали плитку 2048!" else "Ходов больше нет — начните новую игру или отмените ход.",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(12.dp),
            textAlign = TextAlign.Center,
          )
        }
      }

      var dragX = 0f
      var dragY = 0f
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .graphicsLayer {
            alpha = boardAlpha
            translationX = nudgeX.value
            translationY = nudgeY.value
          }
          .clip(RoundedCornerShape(18.dp))
          .background(MaterialTheme.colorScheme.surfaceContainerHighest)
          .pointerInput(gameOver) {
            detectDragGestures(
              onDragStart = {
                dragX = 0f
                dragY = 0f
              },
              onDragEnd = {
                if (abs(dragX) > abs(dragY) && abs(dragX) > 32f) {
                  applyMove(if (dragX > 0f) MoveDir.RIGHT else MoveDir.LEFT)
                } else if (abs(dragY) > abs(dragX) && abs(dragY) > 32f) {
                  applyMove(if (dragY > 0f) MoveDir.DOWN else MoveDir.UP)
                }
              },
              onDrag = { change, dragAmount ->
                change.consume()
                dragX += dragAmount.x
                dragY += dragAmount.y
              },
            )
          }
          .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        for (r in 0 until 4) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            for (c in 0 until 4) {
              Tile2048Cell(
                value = board[r * 4 + c],
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      // Accessible directional controls
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        PressBounceTonalButton(
          onClick = { applyMove(MoveDir.UP) },
          modifier = Modifier.testTag("game_2048_up"),
        ) {
          Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Вверх")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          PressBounceTonalButton(
            onClick = { applyMove(MoveDir.LEFT) },
            modifier = Modifier.testTag("game_2048_left"),
          ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Влево")
          }
          PressBounceTonalButton(
            onClick = { applyMove(MoveDir.DOWN) },
            modifier = Modifier.testTag("game_2048_down"),
          ) {
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Вниз")
          }
          PressBounceTonalButton(
            onClick = { applyMove(MoveDir.RIGHT) },
            modifier = Modifier.testTag("game_2048_right"),
          ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Вправо")
          }
        }
      }
    }
  }
}

// =========================================================================
// 2. Крестики-нолики
// =========================================================================

private val TTT_LINES = listOf(
  listOf(0, 1, 2),
  listOf(3, 4, 5),
  listOf(6, 7, 8),
  listOf(0, 3, 6),
  listOf(1, 4, 7),
  listOf(2, 5, 8),
  listOf(0, 4, 8),
  listOf(2, 4, 6),
)

private fun findTttWinner(board: List<String>): String? {
  for (line in TTT_LINES) {
    val a = board[line[0]]
    if (a.isNotEmpty() && a == board[line[1]] && a == board[line[2]]) return a
  }
  return null
}

private fun findTttWinningLine(board: List<String>): List<Int>? {
  for (line in TTT_LINES) {
    val a = board[line[0]]
    if (a.isNotEmpty() && a == board[line[1]] && a == board[line[2]]) return line
  }
  return null
}

private fun pickAiTttMove(
  board: List<String>,
  botMark: String = "O",
  difficulty: TttDifficulty = TttDifficulty.UNBEATABLE,
): Int = TttSolver.pickMove(board = board, botMark = botMark, difficulty = difficulty)

@Composable
private fun TicTacToeCell(
  idx: Int,
  mark: String,
  isWinningCell: Boolean,
  onTap: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val targetBg = when {
    isWinningCell && mark == "X" -> NovaCyan.copy(alpha = 0.24f)
    isWinningCell && mark == "O" -> ElectricIndigo.copy(alpha = 0.26f)
    else -> MaterialTheme.colorScheme.surfaceContainerHighest
  }
  val bgColor by animateColorAsState(
    targetValue = targetBg,
    animationSpec = tween(220),
    label = "ttt_cell_bg_$idx",
  )
  val borderColor by animateColorAsState(
    targetValue = when {
      isWinningCell && mark == "X" -> NovaCyan
      isWinningCell && mark == "O" -> ElectricIndigo
      else -> Color.Transparent
    },
    animationSpec = tween(220),
    label = "ttt_cell_border_$idx",
  )

  val winPulse = remember { Animatable(1f) }
  LaunchedEffect(isWinningCell) {
    if (isWinningCell) {
      winPulse.animateTo(1.09f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
      winPulse.animateTo(0.97f, tween(110))
      winPulse.animateTo(1.04f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
      winPulse.animateTo(1f, tween(140))
    } else {
      winPulse.snapTo(1f)
    }
  }

  Surface(
    color = bgColor,
    shape = RoundedCornerShape(16.dp),
    modifier = modifier
      .aspectRatio(1f)
      .graphicsLayer {
        val s = winPulse.value
        scaleX = s
        scaleY = s
      }
      .clip(RoundedCornerShape(16.dp))
      .border(2.dp, borderColor, RoundedCornerShape(16.dp))
      .clickable { onTap() }
      .testTag("ttt_cell_$idx"),
  ) {
    Box(contentAlignment = Alignment.Center) {
      AnimatedVisibility(
        visible = mark.isNotEmpty(),
        enter = scaleIn(
          initialScale = 0.25f,
          animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
          ),
        ) + fadeIn(tween(140)),
        exit = scaleOut(targetScale = 0.4f, animationSpec = tween(100)) + fadeOut(tween(100)),
      ) {
        Text(
          text = mark,
          fontSize = 34.sp,
          fontWeight = FontWeight.ExtraBold,
          color = if (mark == "X") NovaCyan else ElectricIndigo,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NovaTicTacToeGameCard(
  onWinsUpdate: (Int) -> Unit = {},
) {
  var board by remember { mutableStateOf(List(9) { "" }) }
  var vsBot by remember { mutableStateOf(true) }
  var difficulty by remember { mutableStateOf(TttDifficulty.UNBEATABLE) }
  var playerMark by remember { mutableStateOf("X") }
  var currentTurn by remember { mutableStateOf("X") }
  var xWins by remember { mutableIntStateOf(0) }
  var oWins by remember { mutableIntStateOf(0) }
  var draws by remember { mutableIntStateOf(0) }

  val botMark = if (playerMark == "X") "O" else "X"
  val winningLine = findTttWinningLine(board)
  val winner = winningLine?.let { board[it.first()] }
  val isDraw = winner == null && board.none { it.isEmpty() }

  val animX by animateIntAsState(xWins, tween(220), label = "ttt_x_wins")
  val animD by animateIntAsState(draws, tween(220), label = "ttt_draws")
  val animO by animateIntAsState(oWins, tween(220), label = "ttt_o_wins")

  fun resetBoard(
    nextVsBot: Boolean = vsBot,
    nextPlayerMark: String = playerMark,
    nextDiff: TttDifficulty = difficulty,
  ) {
    val initial = MutableList(9) { "" }
    if (nextVsBot && nextPlayerMark == "O") {
      val openMove = pickAiTttMove(initial, botMark = "X", difficulty = nextDiff)
      if (openMove >= 0) initial[openMove] = "X"
      currentTurn = "O"
    } else {
      currentTurn = "X"
    }
    board = initial
  }

  fun onCellTap(idx: Int) {
    if (board[idx].isNotEmpty() || winner != null || isDraw) return
    val afterMove = board.toMutableList().apply { this[idx] = currentTurn }
    val w1 = findTttWinner(afterMove)
    if (w1 == "X") {
      board = afterMove
      xWins++
      if (!vsBot || playerMark == "X") onWinsUpdate(xWins * 10)
      return
    } else if (w1 == "O") {
      board = afterMove
      oWins++
      if (!vsBot || playerMark == "O") onWinsUpdate(oWins * 10)
      return
    } else if (afterMove.none { it.isEmpty() }) {
      board = afterMove
      draws++
      return
    }

    if (vsBot && currentTurn == playerMark) {
      val botIdx = pickAiTttMove(afterMove, botMark = botMark, difficulty = difficulty)
      if (botIdx >= 0) {
        afterMove[botIdx] = botMark
        val w2 = findTttWinner(afterMove)
        if (w2 == "O") {
          oWins++
        } else if (w2 == "X") {
          xWins++
        } else if (afterMove.none { it.isEmpty() }) {
          draws++
        }
      }
      board = afterMove
      currentTurn = playerMark
    } else {
      board = afterMove
      currentTurn = if (currentTurn == "X") "O" else "X"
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
        Text("Крестики-нолики", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        PressBounceTonalButton(
          onClick = { resetBoard() },
          modifier = Modifier.testTag("game_ttt_reset"),
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Новая")
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        FilterChip(
          selected = vsBot,
          onClick = {
            vsBot = true
            resetBoard(nextVsBot = true)
          },
          label = { Text("Против бота") },
        )
        FilterChip(
          selected = !vsBot,
          onClick = {
            vsBot = false
            resetBoard(nextVsBot = false)
          },
          label = { Text("2 игрока") },
        )
        if (vsBot) {
          TttDifficulty.entries.forEach { diff ->
            FilterChip(
              selected = difficulty == diff,
              onClick = {
                difficulty = diff
                resetBoard(nextDiff = diff)
              },
              label = { Text(diff.labelRu) },
              modifier = Modifier.testTag("game_ttt_diff_${diff.name}"),
            )
          }
          FilterChip(
            selected = playerMark == "X",
            onClick = {
              val nextMark = if (playerMark == "X") "O" else "X"
              playerMark = nextMark
              resetBoard(nextPlayerMark = nextMark)
            },
            label = { Text("Вы: $playerMark") },
            modifier = Modifier.testTag("game_ttt_side_toggle"),
          )
        }
      }

      Text(
        text = "X: $animX  •  Ничьи: $animD  •  O: $animO",
        style = MaterialTheme.typography.labelLarge,
        color = NovaCyan,
        fontWeight = FontWeight.SemiBold,
      )

      val statusText = when {
        winner != null -> "Победитель: $winner!"
        isDraw -> "Ничья!"
        else -> "Сейчас ходит: $currentTurn"
      }
      AnimatedContent(
        targetState = statusText,
        transitionSpec = {
          (slideInVertically { -it / 2 } + fadeIn(tween(180))) togetherWith
            (slideOutVertically { it / 2 } + fadeOut(tween(140)))
        },
        label = "ttt_status_text",
      ) { status ->
        Text(
          text = status,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = if (winner != null) NovaCyan else MaterialTheme.colorScheme.onSurface,
        )
      }

      val strikeProgress = remember { Animatable(0f) }
      LaunchedEffect(winningLine) {
        if (winningLine != null) {
          strikeProgress.snapTo(0f)
          strikeProgress.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        } else {
          strikeProgress.snapTo(0f)
        }
      }

      Box(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          for (r in 0 until 3) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              for (c in 0 until 3) {
                val idx = r * 3 + c
                TicTacToeCell(
                  idx = idx,
                  mark = board[idx],
                  isWinningCell = winningLine?.contains(idx) == true,
                  onTap = { onCellTap(idx) },
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
        if (winningLine != null && strikeProgress.value > 0.01f) {
          val lineColor = if (winner == "X") NovaCyan else ElectricIndigo
          Canvas(modifier = Modifier.matchParentSize()) {
            val startIdx = winningLine.first()
            val endIdx = winningLine.last()
            val cellW = size.width / 3f
            val cellH = size.height / 3f
            val p1 = Offset((startIdx % 3 + 0.5f) * cellW, (startIdx / 3 + 0.5f) * cellH)
            val p2 = Offset((endIdx % 3 + 0.5f) * cellW, (endIdx / 3 + 0.5f) * cellH)
            val curEnd = Offset(
              x = p1.x + (p2.x - p1.x) * strikeProgress.value,
              y = p1.y + (p2.y - p1.y) * strikeProgress.value,
            )
            drawLine(
              color = lineColor.copy(alpha = 0.35f),
              start = p1,
              end = curEnd,
              strokeWidth = 18f,
              cap = StrokeCap.Round,
            )
            drawLine(
              color = lineColor,
              start = p1,
              end = curEnd,
              strokeWidth = 8f,
              cap = StrokeCap.Round,
            )
          }
        }
      }
    }
  }
}

// =========================================================================
// 3. Сапёр 8×8
// =========================================================================

private data class MineCell(
  val isMine: Boolean = false,
  val adjacent: Int = 0,
  val revealed: Boolean = false,
  val flagged: Boolean = false,
)

private fun buildMinesBoard(safeIdx: Int, rows: Int = 8, cols: Int = 8, minesCount: Int = 10): List<MineCell> {
  val total = rows * cols
  val safeSet = mutableSetOf<Int>()
  val sr = safeIdx / cols
  val sc = safeIdx % cols
  for (dr in -1..1) {
    for (dc in -1..1) {
      val nr = sr + dr
      val nc = sc + dc
      if (nr in 0 until rows && nc in 0 until cols) safeSet.add(nr * cols + nc)
    }
  }
  val minePositions = (0 until total).filter { it !in safeSet }.shuffled().take(minesCount).toSet()
  return List(total) { idx ->
    if (idx in minePositions) {
      MineCell(isMine = true)
    } else {
      val r = idx / cols
      val c = idx % cols
      var adj = 0
      for (dr in -1..1) {
        for (dc in -1..1) {
          val nr = r + dr
          val nc = c + dc
          if (nr in 0 until rows && nc in 0 until cols && (nr * cols + nc) in minePositions) adj++
        }
      }
      MineCell(isMine = false, adjacent = adj)
    }
  }
}

private fun revealMineFlood(board: List<MineCell>, startIdx: Int, rows: Int = 8, cols: Int = 8): List<MineCell> {
  val next = board.toMutableList()
  val queue = ArrayDeque<Int>()
  queue.add(startIdx)
  while (queue.isNotEmpty()) {
    val cur = queue.removeFirst()
    val cell = next[cur]
    if (cell.revealed || cell.flagged) continue
    next[cur] = cell.copy(revealed = true)
    if (!cell.isMine && cell.adjacent == 0) {
      val r = cur / cols
      val c = cur % cols
      for (dr in -1..1) {
        for (dc in -1..1) {
          val nr = r + dr
          val nc = c + dc
          if (nr in 0 until rows && nc in 0 until cols) {
            val ni = nr * cols + nc
            if (!next[ni].revealed) queue.add(ni)
          }
        }
      }
    }
  }
  return next
}

@Composable
private fun MinesweeperCellView(
  idx: Int,
  cell: MineCell,
  onPress: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val targetBg = when {
    cell.revealed && cell.isMine -> MaterialTheme.colorScheme.errorContainer
    cell.revealed -> MaterialTheme.colorScheme.surfaceContainerLow
    cell.flagged -> ElectricIndigo.copy(alpha = 0.25f)
    else -> MaterialTheme.colorScheme.surfaceContainerHighest
  }
  val animatedBg by animateColorAsState(
    targetValue = targetBg,
    animationSpec = tween(180),
    label = "mines_bg_$idx",
  )

  val popScale = remember { Animatable(1f) }
  var prevRevealed by remember { mutableStateOf(cell.revealed) }
  var prevFlagged by remember { mutableStateOf(cell.flagged) }

  LaunchedEffect(cell.revealed, cell.flagged) {
    if (cell.revealed && !prevRevealed) {
      if (cell.isMine) {
        popScale.snapTo(1.22f)
      } else {
        val waveDelay = ((idx / 8) + (idx % 8)) * 8L
        if (waveDelay > 0L) delay(waveDelay)
        popScale.snapTo(0.76f)
      }
      popScale.animateTo(
        targetValue = 1f,
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessMedium,
        ),
      )
    } else if (cell.flagged != prevFlagged) {
      popScale.snapTo(1.16f)
      popScale.animateTo(
        targetValue = 1f,
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessHigh,
        ),
      )
    }
    prevRevealed = cell.revealed
    prevFlagged = cell.flagged
  }

  val label = when {
    !cell.revealed && cell.flagged -> "🚩"
    !cell.revealed -> ""
    cell.isMine -> "💣"
    cell.adjacent == 0 -> ""
    else -> cell.adjacent.toString()
  }

  Box(
    modifier = modifier
      .aspectRatio(1f)
      .graphicsLayer {
        val s = popScale.value
        scaleX = s
        scaleY = s
      }
      .clip(RoundedCornerShape(6.dp))
      .background(animatedBg)
      .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
      .clickable { onPress() }
      .testTag("mines_cell_$idx"),
    contentAlignment = Alignment.Center,
  ) {
    AnimatedContent(
      targetState = label,
      transitionSpec = {
        (scaleIn(
          initialScale = 0.4f,
          animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        ) + fadeIn(tween(120))) togetherWith (scaleOut(targetScale = 0.4f, animationSpec = tween(80)) + fadeOut(tween(80)))
      },
      label = "mines_label_$idx",
    ) { symbol ->
      if (symbol.isNotEmpty()) {
        Text(
          text = symbol,
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
          color = when {
            symbol == "🚩" || symbol == "💣" -> MaterialTheme.colorScheme.onSurface
            cell.adjacent == 1 -> Color(0xFF38BDF8)
            cell.adjacent == 2 -> Color(0xFF34D399)
            cell.adjacent == 3 -> Color(0xFFF59E0B)
            else -> MaterialTheme.colorScheme.onSurface
          },
        )
      }
    }
  }
}

@Composable
private fun NovaMinesweeperGameCard(
  onWinScore: (Int) -> Unit = {},
) {
  val total = 64
  val minesTotal = 10
  var cells by remember { mutableStateOf(List(total) { MineCell() }) }
  var initialized by remember { mutableStateOf(false) }
  var flagMode by remember { mutableStateOf(false) }
  var lost by remember { mutableStateOf(false) }

  var elapsedSec by remember { mutableIntStateOf(0) }
  val won = initialized && !lost && cells.count { !it.isMine && !it.revealed } == 0
  LaunchedEffect(initialized, won, lost) {
    if (initialized && !won && !lost) {
      while (!won && !lost) {
        delay(1000L)
        elapsedSec++
      }
    }
  }
  LaunchedEffect(won) {
    if (won) onWinScore((150 - elapsedSec).coerceAtLeast(60))
  }
  val flagsUsed = cells.count { it.flagged }
  val remainingMines by animateIntAsState(
    targetValue = (minesTotal - flagsUsed).coerceAtLeast(0),
    animationSpec = tween(200),
    label = "mines_remaining",
  )

  val shakeOffset = remember { Animatable(0f) }
  LaunchedEffect(lost) {
    if (lost) {
      val keyframes = listOf(-14f, 14f, -10f, 10f, -6f, 6f, -3f, 0f)
      for (x in keyframes) {
        shakeOffset.animateTo(x, tween(durationMillis = 32, easing = LinearEasing))
      }
    } else {
      shakeOffset.snapTo(0f)
    }
  }

  fun resetMines() {
    cells = List(total) { MineCell() }
    initialized = false
    lost = false
    flagMode = false
    elapsedSec = 0
  }

  fun onCellPress(idx: Int) {
    if (lost || won) return
    if (flagMode) {
      val c = cells[idx]
      if (!c.revealed) {
        cells = cells.toMutableList().apply { this[idx] = c.copy(flagged = !c.flagged) }
      }
      return
    }
    val working = if (!initialized) {
      initialized = true
      buildMinesBoard(idx)
    } else {
      cells
    }
    val target = working[idx]
    if (target.flagged || target.revealed) return
    if (target.isMine) {
      lost = true
      cells = working.map { if (it.isMine) it.copy(revealed = true) else it }
    } else {
      cells = revealMineFlood(working, idx)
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
        Column {
          Text("Сапёр 8×8", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          Text(
            text = "Мин осталось: $remainingMines • Время: ${elapsedSec}с",
            style = MaterialTheme.typography.labelMedium,
            color = NovaCyan,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = flagMode,
            onClick = { flagMode = !flagMode },
            leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text(if (flagMode) "Флаг" else "Открыть") },
            modifier = Modifier.testTag("mines_flag_toggle"),
          )
          PressBounceTonalButton(
            onClick = { resetMines() },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.testTag("game_mines_reset"),
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          }
        }
      }

      AnimatedVisibility(
        visible = lost || won,
        enter = expandVertically(
          animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        ) + fadeIn(tween(180)),
        exit = shrinkVertically(tween(150)) + fadeOut(tween(130)),
      ) {
        Surface(
          color = if (won) NovaCyan.copy(alpha = 0.22f) else MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = if (won) "Поздравляем! Все клетки открыты за ${elapsedSec}с!" else "Бум! Вы наступили на мину.",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(10.dp),
          )
        }
      }

      val winBurst = remember { Animatable(0f) }
      LaunchedEffect(won) {
        if (won) {
          winBurst.snapTo(0.05f)
          winBurst.animateTo(1f, tween(900))
        } else {
          winBurst.snapTo(0f)
        }
      }

      Box(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.graphicsLayer { translationX = shakeOffset.value },
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          for (r in 0 until 8) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              for (c in 0 until 8) {
                val idx = r * 8 + c
                MinesweeperCellView(
                  idx = idx,
                  cell = cells[idx],
                  onPress = { onCellPress(idx) },
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
        val wb = winBurst.value
        if (won && wb > 0f && wb < 1f) {
          Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension * 0.55f
            for (k in 0 until 12) {
              val ang = (k / 12.0) * Math.PI * 2.0
              val dist = maxR * wb
              val px = center.x + (cos(ang) * dist).toFloat()
              val py = center.y + (sin(ang) * dist).toFloat()
              drawCircle(
                color = if (k % 2 == 0) NovaCyan.copy(alpha = 1f - wb) else ElectricIndigo.copy(alpha = 1f - wb),
                radius = 7f * (1f - wb * 0.5f),
                center = Offset(px, py),
              )
            }
          }
        }
      }
    }
  }
}

// =========================================================================
// 4. Змейка
// =========================================================================

private fun spawnSnakeApple(snake: List<Pair<Int, Int>>, gridSize: Int): Pair<Int, Int> {
  val occupied = snake.toSet()
  val candidates = mutableListOf<Pair<Int, Int>>()
  for (x in 0 until gridSize) {
    for (y in 0 until gridSize) {
      val pt = x to y
      if (pt !in occupied) candidates.add(pt)
    }
  }
  return if (candidates.isEmpty()) 0 to 0 else candidates.random()
}

private class SnakeSimulationHolder(
  val gridSize: Int = 14,
) {
  var prevSnake: List<Pair<Int, Int>> = listOf(7 to 7, 6 to 7, 5 to 7)
  var snake: List<Pair<Int, Int>> = listOf(7 to 7, 6 to 7, 5 to 7)
  var direction: SnakeMoveDir = SnakeMoveDir.RIGHT
  val turnQueue: ArrayDeque<SnakeMoveDir> = ArrayDeque(3)
  var apple: Pair<Int, Int> = 10 to 7
  var eatBurstAlpha: Float = 0f
  var eatBurstPos: Pair<Int, Int> = 10 to 7

  fun reset() {
    val initial = listOf(7 to 7, 6 to 7, 5 to 7)
    prevSnake = initial
    snake = initial
    direction = SnakeMoveDir.RIGHT
    turnQueue.clear()
    apple = spawnSnakeApple(initial, gridSize)
    eatBurstAlpha = 0f
  }
}

private fun MoveDir.toSnakeDir(): SnakeMoveDir = when (this) {
  MoveDir.UP -> SnakeMoveDir.UP
  MoveDir.DOWN -> SnakeMoveDir.DOWN
  MoveDir.LEFT -> SnakeMoveDir.LEFT
  MoveDir.RIGHT -> SnakeMoveDir.RIGHT
}

@Composable
private fun NovaSnakeGameCard(
  onScoreUpdate: (Int) -> Unit = {},
) {
  val gridSize = 14
  val sim = remember { SnakeSimulationHolder(gridSize) }
  var isRunning by remember { mutableStateOf(false) }
  var gameOver by remember { mutableStateOf(false) }
  var score by remember { mutableIntStateOf(0) }
  var bestScore by remember { mutableIntStateOf(0) }

  // Single primitive frame state read strictly inside Canvas draw pass -> zero widget tree recompositions!
  val frameProgress = remember { mutableFloatStateOf(1f) }
  val pulseClock = remember { mutableFloatStateOf(0f) }

  val animatedScore by animateIntAsState(score, tween(200), label = "snake_score")
  val animatedBest by animateIntAsState(bestScore, tween(200), label = "snake_best")

  fun resetSnake() {
    sim.reset()
    score = 0
    gameOver = false
    frameProgress.floatValue = 1f
    isRunning = true
  }

  fun setDir(nextDir: MoveDir) {
    SnakeTurnQueue.enqueue(sim.turnQueue, sim.direction, nextDir.toSnakeDir())
  }

  // Unified 60fps simulation + smooth sub-cell interpolation loop (zero per-tick Animatable or Compose list churn)
  LaunchedEffect(isRunning, gameOver) {
    if (!isRunning || gameOver) {
      frameProgress.floatValue = 1f
      return@LaunchedEffect
    }
    var prevNanos = 0L
    var accumSec = 0f
    while (isRunning && !gameOver) {
      withFrameNanos { nanos ->
        val dt = if (prevNanos == 0L) 0.016f else ((nanos - prevNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        prevNanos = nanos

        val stepIntervalSec = (0.165f - (score / 10) * 0.0022f).coerceIn(0.095f, 0.165f)
        accumSec += dt
        if (sim.eatBurstAlpha > 0f) {
          sim.eatBurstAlpha = (sim.eatBurstAlpha - dt * 2.8f).coerceAtLeast(0f)
        }

        while (accumSec >= stepIntervalSec && isRunning && !gameOver) {
          accumSec -= stepIntervalSec
          if (sim.turnQueue.isNotEmpty()) {
            sim.direction = sim.turnQueue.removeFirst()
          }
          val currentSnake = sim.snake
          val head = currentSnake.first()
          val nextHead = when (sim.direction) {
            SnakeMoveDir.UP -> head.first to (head.second - 1)
            SnakeMoveDir.DOWN -> head.first to (head.second + 1)
            SnakeMoveDir.LEFT -> (head.first - 1) to head.second
            SnakeMoveDir.RIGHT -> (head.first + 1) to head.second
          }
          val hitWall = nextHead.first !in 0 until gridSize || nextHead.second !in 0 until gridSize
          val ate = nextHead == sim.apple
          val hitSelf = if (ate) nextHead in currentSnake else nextHead in currentSnake.dropLast(1)
          if (hitWall || hitSelf) {
            gameOver = true
            isRunning = false
            accumSec = stepIntervalSec
            break
          } else {
            val nextSnake = ArrayList<Pair<Int, Int>>(currentSnake.size + if (ate) 1 else 0)
            nextSnake.add(nextHead)
            val limit = if (ate) currentSnake.size else currentSnake.size - 1
            for (i in 0 until limit) {
              nextSnake.add(currentSnake[i])
            }
            sim.prevSnake = currentSnake
            sim.snake = nextSnake
            if (ate) {
              sim.eatBurstPos = nextHead
              sim.eatBurstAlpha = 1f
              score += 10
              if (score > bestScore) bestScore = score
              onScoreUpdate(score)
              sim.apple = spawnSnakeApple(nextSnake, gridSize)
            }
          }
        }

        frameProgress.floatValue = if (gameOver) 1f else (accumSec / stepIntervalSec).coerceIn(0f, 1f)
        pulseClock.floatValue = (pulseClock.floatValue + dt * 4.5f) % 62.8318f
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
          Text("Змейка Notechat", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          Text(
            text = "Очки: $animatedScore • Рекорд: $animatedBest",
            style = MaterialTheme.typography.labelMedium,
            color = NovaCyan,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (!gameOver) {
            Button(
              onClick = { isRunning = !isRunning },
              modifier = Modifier.testTag("game_snake_toggle"),
            ) {
              Icon(
                imageVector = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(if (isRunning) "Пауза" else "Старт")
            }
          }
          OutlinedButton(
            onClick = { resetSnake() },
            modifier = Modifier.testTag("game_snake_reset"),
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          }
        }
      }

      AnimatedVisibility(
        visible = gameOver,
        enter = expandVertically(
          animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        ) + fadeIn(tween(180)),
        exit = shrinkVertically(tween(150)) + fadeOut(tween(130)),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Игра окончена! Итоговый счёт: $score",
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(10.dp),
          )
        }
      }

      var swipeX = 0f
      var swipeY = 0f
      val gridLineColor = remember { NovaCyan.copy(alpha = 0.06f) }
      val appleColor = remember { Color(0xFFEF4444) }
      val appleAuraColor = remember { Color(0xFFEF4444).copy(alpha = 0.24f) }
      val headGlowColor = remember { NovaCyan.copy(alpha = 0.24f) }
      val eyeColor = remember { Color(0xFF06101E) }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(1f)
          .clip(RoundedCornerShape(18.dp))
          .background(Color(0xFF0B1325))
          .drawWithCache {
            val gridPath = Path()
            val cellW = size.width / gridSize
            val cellH = size.height / gridSize
            for (i in 1 until gridSize) {
              val x = i * cellW
              val y = i * cellH
              gridPath.moveTo(x, 0f)
              gridPath.lineTo(x, size.height)
              gridPath.moveTo(0f, y)
              gridPath.lineTo(size.width, y)
            }
            onDrawBehind {
              drawPath(gridPath, color = gridLineColor, style = Stroke(width = 1f))
            }
          }
          .pointerInput(Unit) {
            detectDragGestures(
              onDragStart = {
                swipeX = 0f
                swipeY = 0f
              },
              onDrag = { change, dragAmount ->
                change.consume()
                swipeX += dragAmount.x
                swipeY += dragAmount.y
                if (abs(swipeX) > 26f || abs(swipeY) > 26f) {
                  if (abs(swipeX) > abs(swipeY)) {
                    setDir(if (swipeX > 0f) MoveDir.RIGHT else MoveDir.LEFT)
                  } else {
                    setDir(if (swipeY > 0f) MoveDir.DOWN else MoveDir.UP)
                  }
                  swipeX = 0f
                  swipeY = 0f
                }
              },
            )
          },
      ) {
        val spinePath = remember { Path() }
        Canvas(modifier = Modifier.fillMaxSize()) {
          val cellW = size.width / gridSize
          val cellH = size.height / gridSize
          val t = frameProgress.floatValue
          val pulse = 0.94f + sin(pulseClock.floatValue) * 0.12f
          val currentSnake = sim.snake
          val prevPts = sim.prevSnake
          val curApple = sim.apple

          // Pulsing crystal apple + aura glow
          val appleCenter = Offset(
            x = (curApple.first + 0.5f) * cellW,
            y = (curApple.second + 0.5f) * cellH,
          )
          drawCircle(
            color = appleAuraColor,
            radius = (minOf(cellW, cellH) * 0.65f) * pulse,
            center = appleCenter,
          )
          val appleW = (cellW - 4f) * (0.85f + (pulse - 0.84f) * 0.45f)
          val appleH = (cellH - 4f) * (0.85f + (pulse - 0.84f) * 0.45f)
          drawRoundRect(
            color = appleColor,
            topLeft = Offset(appleCenter.x - appleW / 2f, appleCenter.y - appleH / 2f),
            size = Size(appleW, appleH),
            cornerRadius = CornerRadius(cellW * 0.35f, cellH * 0.35f),
          )

          // Eat crystal shockwave + 8 radial sparks
          if (sim.eatBurstAlpha > 0f) {
            val a = sim.eatBurstAlpha
            val burstCenter = Offset(
              x = (sim.eatBurstPos.first + 0.5f) * cellW,
              y = (sim.eatBurstPos.second + 0.5f) * cellH,
            )
            val expand = 1f + (1f - a) * 1.45f
            drawCircle(
              color = NovaCyan.copy(alpha = a * 0.55f),
              radius = minOf(cellW, cellH) * 0.55f * expand,
              center = burstCenter,
              style = Stroke(width = 3f * a),
            )
            val sparkDist = minOf(cellW, cellH) * (0.35f + (1f - a) * 1.25f)
            for (sIdx in 0 until 8) {
              val ang = sIdx * (Math.PI / 4.0)
              val sx = burstCenter.x + (cos(ang) * sparkDist).toFloat()
              val sy = burstCenter.y + (sin(ang) * sparkDist).toFloat()
              drawCircle(
                color = if (sIdx % 2 == 0) NovaCyan.copy(alpha = a) else Color.White.copy(alpha = a),
                radius = (minOf(cellW, cellH) * 0.12f) * a,
                center = Offset(sx, sy),
              )
            }
          }

          // Continuous smooth neon spine path connecting interpolated centers
          val count = currentSnake.size.coerceAtLeast(1)
          var headCx = 0f
          var headCy = 0f
          spinePath.reset()
          for (idx in currentSnake.indices) {
            val segment = currentSnake[idx]
            val prevPt = if (idx < prevPts.size) prevPts[idx] else segment
            val adjacentStep = abs(segment.first - prevPt.first) + abs(segment.second - prevPt.second) <= 1
            val interpX = if (adjacentStep) prevPt.first + (segment.first - prevPt.first) * t else segment.first.toFloat()
            val interpY = if (adjacentStep) prevPt.second + (segment.second - prevPt.second) * t else segment.second.toFloat()
            val cx = (interpX + 0.5f) * cellW
            val cy = (interpY + 0.5f) * cellH
            if (idx == 0) {
              headCx = cx
              headCy = cy
              spinePath.moveTo(cx, cy)
            } else {
              spinePath.lineTo(cx, cy)
            }
          }
          if (count > 1) {
            drawPath(
              path = spinePath,
              color = ElectricIndigo.copy(alpha = 0.34f),
              style = Stroke(
                width = minOf(cellW, cellH) * 0.92f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
              ),
            )
            drawPath(
              path = spinePath,
              color = ElectricIndigo.copy(alpha = 0.85f),
              style = Stroke(
                width = minOf(cellW, cellH) * 0.70f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
              ),
            )
          }

          // Tapered neon head & glowing nodes
          for (idx in currentSnake.indices) {
            val segment = currentSnake[idx]
            val prevPt = if (idx < prevPts.size) prevPts[idx] else segment
            val adjacentStep = abs(segment.first - prevPt.first) + abs(segment.second - prevPt.second) <= 1
            val interpX = if (adjacentStep) prevPt.first + (segment.first - prevPt.first) * t else segment.first.toFloat()
            val interpY = if (adjacentStep) prevPt.second + (segment.second - prevPt.second) * t else segment.second.toFloat()
            val taper = 1f - (idx.toFloat() / count.toFloat()) * 0.24f
            val cx = (interpX + 0.5f) * cellW
            val cy = (interpY + 0.5f) * cellH

            if (idx == 0) {
              drawCircle(
                color = headGlowColor,
                radius = minOf(cellW, cellH) * 0.68f,
                center = Offset(headCx, headCy),
              )
              val segW = (cellW - 2f) * taper
              val segH = (cellH - 2f) * taper
              drawRoundRect(
                color = NovaCyan,
                topLeft = Offset(headCx - segW / 2f, headCy - segH / 2f),
                size = Size(segW, segH),
                cornerRadius = CornerRadius(cellW * 0.34f, cellH * 0.34f),
              )
              val eyeOffset = minOf(cellW, cellH) * 0.17f
              val eyeRadius = (minOf(cellW, cellH) * 0.095f).coerceAtLeast(2f)
              val (e1, e2) = when (sim.direction) {
                SnakeMoveDir.UP -> Offset(headCx - eyeOffset, headCy - eyeOffset) to Offset(headCx + eyeOffset, headCy - eyeOffset)
                SnakeMoveDir.DOWN -> Offset(headCx - eyeOffset, headCy + eyeOffset) to Offset(headCx + eyeOffset, headCy + eyeOffset)
                SnakeMoveDir.LEFT -> Offset(headCx - eyeOffset, headCy - eyeOffset) to Offset(headCx - eyeOffset, headCy + eyeOffset)
                SnakeMoveDir.RIGHT -> Offset(headCx + eyeOffset, headCy - eyeOffset) to Offset(headCx + eyeOffset, headCy + eyeOffset)
              }
              drawCircle(color = eyeColor, radius = eyeRadius, center = e1)
              drawCircle(color = eyeColor, radius = eyeRadius, center = e2)
            } else {
              drawCircle(
                color = NovaCyan.copy(alpha = (0.35f - idx * 0.015f).coerceAtLeast(0.10f)),
                radius = (minOf(cellW, cellH) * 0.22f) * taper,
                center = Offset(cx, cy),
              )
            }
          }
        }
      }

      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        PressBounceTonalButton(
          onClick = { setDir(MoveDir.UP) },
          modifier = Modifier.testTag("game_snake_up"),
        ) {
          Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Вверх")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          PressBounceTonalButton(
            onClick = { setDir(MoveDir.LEFT) },
            modifier = Modifier.testTag("game_snake_left"),
          ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Влево")
          }
          PressBounceTonalButton(
            onClick = { setDir(MoveDir.DOWN) },
            modifier = Modifier.testTag("game_snake_down"),
          ) {
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Вниз")
          }
          PressBounceTonalButton(
            onClick = { setDir(MoveDir.RIGHT) },
            modifier = Modifier.testTag("game_snake_right"),
          ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Вправо")
          }
        }
      }
    }
  }
}
