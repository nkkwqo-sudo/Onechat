package com.example.minigames

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaMotion
import com.example.ui.theme.staggeredReveal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Metadata and Composable entry point for an embedded mini-game managed by [MiniGameManager].
 */
@Immutable
data class MiniGameDescriptor(
  val id: String,
  val title: String,
  val subtitle: String,
  val category: String = "Аркада",
  val accentColor: Color = NovaCyan,
  val icon: ImageVector = Icons.Filled.SportsEsports,
  val content: @Composable (MiniGameSessionScope) -> Unit,
)

/**
 * Per-game runtime metrics tracked across sessions in memory.
 */
@Immutable
data class MiniGameSessionStats(
  val gameId: String,
  val launches: Int = 0,
  val bestScore: Int = 0,
  val lastScore: Int = 0,
)

/**
 * Session callback bridge supplied to an active embedded mini-game composable.
 */
interface MiniGameSessionScope {
  val descriptor: MiniGameDescriptor
  val stats: MiniGameSessionStats
  fun reportScore(score: Int)
  fun launchOther(gameId: String)
  fun exitToLobby()
}

/**
 * Simple API to register, launch, switch, track scores, and close embedded mini-games.
 */
@Stable
class MiniGameManager(
  initialGames: List<MiniGameDescriptor> = emptyList(),
  initialGameId: String? = initialGames.firstOrNull()?.id,
  initialBestScores: Map<String, Int> = emptyMap(),
  private val onBestScoreChanged: (String, Int) -> Unit = { _, _ -> },
) {
  private val _games = mutableStateListOf<MiniGameDescriptor>().apply {
    addAll(initialGames.distinctBy { it.id })
  }
  val games: List<MiniGameDescriptor> get() = _games

  var activeGameId by mutableStateOf(initialGameId?.takeIf { id -> _games.any { it.id == id } })
    private set

  private val _stats = MutableStateFlow<Map<String, MiniGameSessionStats>>(
    initialGames.associate { g ->
      g.id to MiniGameSessionStats(
        gameId = g.id,
        launches = if (g.id == initialGameId) 1 else 0,
        bestScore = (initialBestScores[g.id] ?: 0).coerceAtLeast(0),
      )
    },
  )
  val stats: StateFlow<Map<String, MiniGameSessionStats>> = _stats.asStateFlow()

  val activeGame: MiniGameDescriptor?
    get() = activeGameId?.let { id -> _games.firstOrNull { it.id == id } }

  fun registerGame(descriptor: MiniGameDescriptor) {
    val existingIndex = _games.indexOfFirst { it.id == descriptor.id }
    if (existingIndex >= 0) {
      _games[existingIndex] = descriptor
    } else {
      _games.add(descriptor)
    }
    _stats.update { current ->
      if (descriptor.id in current) current
      else current + (descriptor.id to MiniGameSessionStats(gameId = descriptor.id))
    }
    if (activeGameId == null) {
      activeGameId = descriptor.id
    }
  }

  fun unregisterGame(gameId: String) {
    _games.removeAll { it.id == gameId }
    if (activeGameId == gameId) {
      activeGameId = _games.firstOrNull()?.id
    }
  }

  fun launchGame(gameId: String) {
    if (_games.none { it.id == gameId }) return
    activeGameId = gameId
    _stats.update { current ->
      val prev = current[gameId] ?: MiniGameSessionStats(gameId = gameId)
      current + (gameId to prev.copy(launches = prev.launches + 1))
    }
  }

  fun closeActiveGame() {
    activeGameId = null
  }

  fun syncExternalBestScores(externalScores: Map<String, Int>) {
    if (externalScores.isEmpty()) return
    _stats.update { current ->
      val updated = current.toMutableMap()
      externalScores.forEach { (id, extScore) ->
        val clean = extScore.coerceAtLeast(0)
        val prev = updated[id] ?: MiniGameSessionStats(gameId = id)
        if (clean > prev.bestScore) {
          updated[id] = prev.copy(bestScore = clean)
        }
      }
      updated
    }
  }

  fun reportScore(gameId: String, score: Int) {
    if (score < 0) return
    var newBestToPersist: Int? = null
    _stats.update { current ->
      val prev = current[gameId] ?: MiniGameSessionStats(gameId = gameId)
      val nextBest = maxOf(prev.bestScore, score)
      if (nextBest > prev.bestScore) {
        newBestToPersist = nextBest
      }
      current + (
        gameId to prev.copy(
          lastScore = score,
          bestScore = nextBest,
        )
      )
    }
    newBestToPersist?.let { best -> onBestScoreChanged(gameId, best) }
  }

  fun statsFor(gameId: String): MiniGameSessionStats {
    return _stats.value[gameId] ?: MiniGameSessionStats(gameId = gameId)
  }

  fun totalBestScore(): Int = _stats.value.values.sumOf { it.bestScore }
}

@Composable
fun rememberMiniGameManager(
  games: List<MiniGameDescriptor>,
  initialGameId: String? = games.firstOrNull()?.id,
  initialBestScores: Map<String, Int> = emptyMap(),
  onBestScoreChanged: (String, Int) -> Unit = { _, _ -> },
): MiniGameManager {
  val manager = remember(games.map { it.id }) {
    MiniGameManager(
      initialGames = games,
      initialGameId = initialGameId,
      initialBestScores = initialBestScores,
      onBestScoreChanged = onBestScoreChanged,
    )
  }
  LaunchedEffect(initialBestScores) {
    manager.syncExternalBestScores(initialBestScores)
  }
  return manager
}

/**
 * Spring-animated host container that renders the selector pill bar, session record badge,
 * and active embedded mini-game using [MiniGameManager].
 */
@Composable
fun MiniGamesFrameworkHost(
  manager: MiniGameManager,
  modifier: Modifier = Modifier,
) {
  val allStats by manager.stats.collectAsState()
  val activeDescriptor = manager.activeGame
  val games = manager.games
  val haptics = LocalHapticFeedback.current

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isCompactHeight = maxHeight < 480.dp
    val isWideLobby = maxWidth >= 660.dp

    Column(modifier = Modifier.fillMaxSize()) {
      // Spring-animated launcher strip
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = if (isCompactHeight) 6.dp else 10.dp)
          .testTag("mini_games_framework_strip"),
      ) {
        games.forEach { game ->
          val selected = game.id == manager.activeGameId
          val gameStats = allStats[game.id] ?: MiniGameSessionStats(game.id)
          MiniGameLauncherPill(
            descriptor = game,
            bestScore = gameStats.bestScore,
            selected = selected,
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              manager.launchGame(game.id)
            },
          )
        }
      }

      // Active game info & spring-animated session stats banner
      AnimatedVisibility(
        visible = activeDescriptor != null,
        enter = expandVertically(
          animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
          ),
        ) + fadeIn(tween(180)),
        exit = shrinkVertically(tween(140)) + fadeOut(tween(120)),
      ) {
        activeDescriptor?.let { desc ->
          val st = allStats[desc.id] ?: MiniGameSessionStats(desc.id)
          val animatedBestScore by animateIntAsState(
            targetValue = st.bestScore,
            animationSpec = tween(240),
            label = "banner_best_${desc.id}",
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Surface(
                color = desc.accentColor.copy(alpha = 0.16f),
                shape = RoundedCornerShape(999.dp),
              ) {
                Text(
                  text = desc.category,
                  style = MaterialTheme.typography.labelSmall,
                  color = desc.accentColor,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                )
              }
              if (st.bestScore > 0) {
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainerHigh,
                  shape = RoundedCornerShape(999.dp),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.EmojiEvents,
                      contentDescription = null,
                      tint = NovaCyan,
                      modifier = Modifier.size(12.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = "$animatedBestScore",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
            }
            if (games.size > 1) {
              IconButton(
                onClick = { manager.closeActiveGame() },
                modifier = Modifier
                  .size(32.dp)
                  .testTag("mini_game_close_to_lobby"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "Выбрать другую игру",
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }
      }

      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(
            top = if (isCompactHeight) 6.dp else 10.dp,
            bottom = if (isCompactHeight) 14.dp else 24.dp,
          ),
      ) {
        AnimatedContent(
          targetState = activeDescriptor,
          contentKey = { it?.id ?: "__lobby__" },
          transitionSpec = {
            val fromIdx = initialState?.let { prev -> games.indexOfFirst { it.id == prev.id } } ?: -1
            val toIdx = targetState?.let { next -> games.indexOfFirst { it.id == next.id } } ?: -1
            val forward = toIdx >= fromIdx
            val enterSlide = slideInHorizontally(
              animationSpec = NovaMotion.screenOffsetSpring(),
              initialOffsetX = { fullWidth -> if (forward) fullWidth / 4 else -fullWidth / 4 },
            )
            val exitSlide = slideOutHorizontally(
              animationSpec = tween(160),
              targetOffsetX = { fullWidth -> if (forward) -fullWidth / 5 else fullWidth / 5 },
            )
            (enterSlide + scaleIn(
              initialScale = 0.94f,
              animationSpec = NovaMotion.discordPopSpring(),
            ) + fadeIn(tween(200))) togetherWith
              (exitSlide + scaleOut(targetScale = 0.96f, animationSpec = tween(140)) + fadeOut(tween(140)))
          },
          modifier = Modifier.padding(horizontal = 16.dp),
          label = "mini_game_framework_content",
        ) { game ->
          if (game == null) {
            MiniGamesCatalogLobby(
              games = games,
              statsMap = allStats,
              isWideGrid = isWideLobby,
              onLaunchGame = { id ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                manager.launchGame(id)
              },
            )
          } else {
            val currentStats = allStats[game.id] ?: MiniGameSessionStats(game.id)
            val scope = remember(game.id, currentStats) {
              object : MiniGameSessionScope {
                override val descriptor: MiniGameDescriptor = game
                override val stats: MiniGameSessionStats = currentStats
                override fun reportScore(score: Int) = manager.reportScore(game.id, score)
                override fun launchOther(gameId: String) = manager.launchGame(gameId)
                override fun exitToLobby() = manager.closeActiveGame()
              }
            }
            game.content(scope)
          }
        }
      }
    }
  }
}

@Composable
private fun MiniGameLauncherPill(
  descriptor: MiniGameDescriptor,
  bestScore: Int,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()

  val pressScale by animateFloatAsState(
    targetValue = when {
      pressed -> 0.92f
      selected -> 1.03f
      else -> 1f
    },
    animationSpec = NovaMotion.discordPopSpring(),
    label = "launcher_pill_scale",
  )

  val iconRotation by animateFloatAsState(
    targetValue = if (selected) -8f else 0f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMediumLow,
    ),
    label = "launcher_pill_icon_rot",
  )

  val bgColor by animateColorAsState(
    targetValue = if (selected) descriptor.accentColor.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "launcher_pill_bg",
  )
  val borderColor by animateColorAsState(
    targetValue = if (selected) descriptor.accentColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "launcher_pill_border",
  )
  val animBest by animateIntAsState(bestScore, tween(220), label = "pill_best_${descriptor.id}")

  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    modifier = Modifier
      .graphicsLayer {
        scaleX = pressScale
        scaleY = pressScale
      }
      .clip(RoundedCornerShape(16.dp))
      .background(bgColor)
      .border(1.5.dp, borderColor, RoundedCornerShape(16.dp))
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick,
      )
      .padding(horizontal = 12.dp, vertical = 9.dp)
      .testTag("game_tab_${descriptor.id}"),
  ) {
    Icon(
      imageVector = descriptor.icon,
      contentDescription = null,
      tint = if (selected) descriptor.accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier
        .size(18.dp)
        .graphicsLayer { rotationZ = iconRotation },
    )
    Text(
      text = descriptor.title,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    if (bestScore > 0) {
      Box(
        modifier = Modifier
          .clip(CircleShape)
          .background(descriptor.accentColor.copy(alpha = 0.2f))
          .padding(horizontal = 6.dp, vertical = 2.dp),
      ) {
        Text(
          text = animBest.toString(),
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = descriptor.accentColor,
        )
      }
    }
  }
}

@Composable
private fun MiniGamesCatalogLobby(
  games: List<MiniGameDescriptor>,
  statsMap: Map<String, MiniGameSessionStats>,
  isWideGrid: Boolean = false,
  onLaunchGame: (String) -> Unit,
) {
  var selectedCategory by remember { mutableStateOf("Все") }
  val categories = remember(games) {
    listOf("Все") + games.map { it.category }.distinct()
  }
  val filteredGames = remember(games, selectedCategory) {
    if (selectedCategory == "Все") games else games.filter { it.category == selectedCategory }
  }
  val totalBest = remember(statsMap) { statsMap.values.sumOf { it.bestScore } }
  val unlockedGamesCount = remember(statsMap) { statsMap.values.count { it.bestScore > 0 } }
  val playerRank = remember(totalBest) {
    when {
      totalBest >= 1500 -> "Кибер-легенда"
      totalBest >= 700 -> "Мастер арены"
      totalBest >= 250 -> "Игрок"
      else -> "Новичок"
    }
  }
  val animatedTotalBest by animateIntAsState(totalBest, tween(280), label = "lobby_total_best")

  Column(
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = Modifier.testTag("mini_games_catalog_lobby"),
  ) {
    Surface(
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("mini_games_rank_card"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Ранг: $playerRank",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = NovaCyan,
          )
          Text(
            text = "Пройдено игр: $unlockedGamesCount из ${games.size} • Рекорд: $animatedTotalBest",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Icon(
          imageVector = Icons.Filled.EmojiEvents,
          contentDescription = null,
          tint = NovaCyan,
          modifier = Modifier.size(22.dp),
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Выберите мини-игру",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      if (totalBest > 0) {
        Surface(
          color = NovaCyan.copy(alpha = 0.16f),
          shape = RoundedCornerShape(999.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.EmojiEvents,
              contentDescription = null,
              tint = NovaCyan,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "Сумма: $animatedTotalBest",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = NovaCyan,
            )
          }
        }
      }
    }

    if (categories.size > 2) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
      ) {
        categories.forEach { cat ->
          FilterChip(
            selected = selectedCategory == cat,
            onClick = { selectedCategory = cat },
            label = { Text(cat) },
          )
        }
      }
    }

    if (isWideGrid) {
      val pairs = remember(filteredGames) { filteredGames.chunked(2) }
      pairs.forEachIndexed { pairIdx, pair ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          pair.forEachIndexed { colIdx, game ->
            val idx = pairIdx * 2 + colIdx
            val st = statsMap[game.id] ?: MiniGameSessionStats(game.id)
            Box(modifier = Modifier.weight(1f)) {
              MiniGameLobbyCard(
                game = game,
                bestScore = st.bestScore,
                idx = idx,
                selectedCategory = selectedCategory,
                onClick = { onLaunchGame(game.id) },
              )
            }
          }
          if (pair.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
          }
        }
      }
    } else {
      filteredGames.forEachIndexed { idx, game ->
        val st = statsMap[game.id] ?: MiniGameSessionStats(game.id)
        MiniGameLobbyCard(
          game = game,
          bestScore = st.bestScore,
          idx = idx,
          selectedCategory = selectedCategory,
          onClick = { onLaunchGame(game.id) },
        )
      }
    }
  }
}

@Composable
private fun MiniGameLobbyCard(
  game: MiniGameDescriptor,
  bestScore: Int,
  idx: Int,
  selectedCategory: String,
  onClick: () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val pressScale by animateFloatAsState(
    targetValue = if (pressed) 0.96f else 1f,
    animationSpec = NovaMotion.discordPopSpring(),
    label = "lobby_card_press_$idx",
  )

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainer,
    shape = RoundedCornerShape(20.dp),
    modifier = Modifier
      .fillMaxWidth()
      .staggeredReveal(index = idx, revealKey = selectedCategory)
      .graphicsLayer {
        scaleX = pressScale
        scaleY = pressScale
      }
      .clip(RoundedCornerShape(20.dp))
      .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
      .testTag("mini_game_lobby_card_${game.id}"),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier = Modifier
          .size(46.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(game.accentColor.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = game.icon,
          contentDescription = null,
          tint = game.accentColor,
          modifier = Modifier.size(24.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = game.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Surface(
            color = game.accentColor.copy(alpha = 0.14f),
            shape = RoundedCornerShape(6.dp),
          ) {
            Text(
              text = game.category,
              style = MaterialTheme.typography.labelSmall,
              color = game.accentColor,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
            )
          }
        }
        Text(
          text = game.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (bestScore > 0) {
        Text(
          text = "★ $bestScore",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = game.accentColor,
        )
      }
    }
  }
}
