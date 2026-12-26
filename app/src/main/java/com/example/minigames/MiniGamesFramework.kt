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
import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.heightIn
import java.util.Calendar
import androidx.compose.foundation.BorderStroke
import com.example.ui.components.LocalNovaLiquidGlassEnabled
import com.example.ui.components.novaLiquidGlassSheen
import com.example.ui.components.rememberLiquidGlassBorder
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
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = if (isCompactHeight) 6.dp else 10.dp)
          .testTag("mini_games_framework_strip"),
      ) {
        val menuSelected = activeDescriptor == null
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = if (menuSelected) NovaCyan.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
          border = if (menuSelected) androidx.compose.foundation.BorderStroke(1.dp, NovaCyan.copy(alpha = 0.7f)) else null,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              manager.closeActiveGame()
            }
            .testTag("mini_games_menu_pill"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.GridView,
              contentDescription = "Меню игр",
              tint = if (menuSelected) NovaCyan else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Меню",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = if (menuSelected) FontWeight.Bold else FontWeight.Medium,
              color = if (menuSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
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
                modifier = Modifier.testTag("mini_game_close_to_lobby"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "Выбрать другую игру",
                  modifier = Modifier.size(18.dp),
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
            val liquidGlass = LocalNovaLiquidGlassEnabled.current
            if (liquidGlass) {
              Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.62f),
                shape = RoundedCornerShape(24.dp),
                border = rememberLiquidGlassBorder(accentColor = game.accentColor, highlighted = true, width = 1.1.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("mini_game_glass_stage"),
              ) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .novaLiquidGlassSheen(accentColor = game.accentColor, intensity = 0.55f)
                    .padding(8.dp),
                ) {
                  game.content(scope)
                }
              }
            } else {
              game.content(scope)
            }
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

  val liquidGlass = LocalNovaLiquidGlassEnabled.current
  val bgColor by animateColorAsState(
    targetValue = when {
      selected -> descriptor.accentColor.copy(alpha = if (liquidGlass) 0.24f else 0.22f)
      liquidGlass -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.68f)
      else -> MaterialTheme.colorScheme.surfaceContainerHigh
    },
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "launcher_pill_bg",
  )
  val borderColor by animateColorAsState(
    targetValue = when {
      selected -> descriptor.accentColor.copy(alpha = if (liquidGlass) 0.92f else 1f)
      liquidGlass -> Color.White.copy(alpha = 0.34f)
      else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    },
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
      .then(
        if (liquidGlass) {
          Modifier.novaLiquidGlassSheen(
            accentColor = descriptor.accentColor,
            intensity = if (selected) 0.85f else 0.45f,
          )
        } else {
          Modifier
        },
      )
      .border(if (selected) 1.4.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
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

private const val GAMES_PREFS_NAME = "nova_games_prefs"
private const val KEY_FAVORITE_GAMES = "favorite_game_ids"

private fun loadFavoriteGames(context: Context): Set<String> =
  context.getSharedPreferences(GAMES_PREFS_NAME, Context.MODE_PRIVATE)
    .getStringSet(KEY_FAVORITE_GAMES, emptySet())
    .orEmpty()
    .toSet()

private fun saveFavoriteGames(context: Context, ids: Set<String>) {
  context.getSharedPreferences(GAMES_PREFS_NAME, Context.MODE_PRIVATE)
    .edit()
    .putStringSet(KEY_FAVORITE_GAMES, ids)
    .apply()
}

@Composable
private fun MiniGamesCatalogLobby(
  games: List<MiniGameDescriptor>,
  statsMap: Map<String, MiniGameSessionStats>,
  isWideGrid: Boolean = false,
  onLaunchGame: (String) -> Unit,
) {
  val context = LocalContext.current
  var selectedCategory by remember { mutableStateOf("Все") }
  var showFavoritesOnly by remember { mutableStateOf(false) }
  var searchQuery by remember { mutableStateOf("") }
  var favoriteIds by remember(context) { mutableStateOf(loadFavoriteGames(context)) }

  fun toggleFavorite(gameId: String) {
    val updated = if (gameId in favoriteIds) favoriteIds - gameId else favoriteIds + gameId
    favoriteIds = updated
    saveFavoriteGames(context, updated)
  }

  val categories = remember(games) {
    listOf("Все") + games.map { it.category }.distinct()
  }
  val filteredGames = remember(games, selectedCategory, showFavoritesOnly, searchQuery, favoriteIds) {
    val q = searchQuery.trim().lowercase()
    games.filter { g ->
      val catOk = selectedCategory == "Все" || g.category == selectedCategory
      val favOk = !showFavoritesOnly || g.id in favoriteIds
      val qOk = q.isEmpty() ||
        g.title.lowercase().contains(q) ||
        g.subtitle.lowercase().contains(q) ||
        g.category.lowercase().contains(q)
      catOk && favOk && qOk
    }
  }

  val dailyGame = remember(games) {
    if (games.isEmpty()) null
    else {
      val dayIdx = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
      games[dayIdx % games.size]
    }
  }

  val totalBest = remember(statsMap) { statsMap.values.sumOf { it.bestScore } }
  val totalPlays = remember(statsMap) { statsMap.values.sumOf { it.launches } }
  val unlockedGamesCount = remember(statsMap) { statsMap.values.count { it.bestScore > 0 } }
  val (playerRank, nextThreshold, prevThreshold) = remember(totalBest) {
    when {
      totalBest >= 1500 -> Triple("Кибер-легенда", 3000, 1500)
      totalBest >= 700 -> Triple("Мастер арены", 1500, 700)
      totalBest >= 250 -> Triple("Игрок", 700, 250)
      else -> Triple("Новичок", 250, 0)
    }
  }
  val rankProgress = remember(totalBest, nextThreshold, prevThreshold) {
    ((totalBest - prevThreshold).toFloat() / (nextThreshold - prevThreshold).coerceAtLeast(1).toFloat())
      .coerceIn(0f, 1f)
  }
  val animatedTotalBest by animateIntAsState(totalBest, tween(280), label = "lobby_total_best")
  val liquidGlass = LocalNovaLiquidGlassEnabled.current

  Column(
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = Modifier.testTag("mini_games_catalog_lobby"),
  ) {
    // 1. Player XP & Rank Progress Card
    Surface(
      color = if (liquidGlass) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.64f)
      } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
      },
      shape = RoundedCornerShape(20.dp),
      border = if (liquidGlass) {
        rememberLiquidGlassBorder(accentColor = NovaCyan, highlighted = true, width = 1.1.dp)
      } else {
        null
      },
      modifier = Modifier
        .fillMaxWidth()
        .testTag("mini_games_rank_card"),
    ) {
      Column(
        modifier = Modifier
          .then(if (liquidGlass) Modifier.novaLiquidGlassSheen(accentColor = NovaCyan, intensity = 0.72f) else Modifier)
          .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Ранг: $playerRank",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = NovaCyan,
            )
            Text(
              text = "Открыто игр: $unlockedGamesCount/${games.size} • Сыграно: $totalPlays • Очки: $animatedTotalBest",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Surface(
            color = NovaCyan.copy(alpha = 0.16f),
            shape = CircleShape,
          ) {
            Box(
              modifier = Modifier.size(38.dp),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = NovaCyan,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
        LinearProgressIndicator(
          progress = { rankProgress },
          color = NovaCyan,
          trackColor = NovaCyan.copy(alpha = 0.16f),
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(999.dp)),
        )
        Text(
          text = "До следующего ранга: ${(nextThreshold - totalBest).coerceAtLeast(0)} очк.",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // 2. Daily Challenge Spotlight Card
    if (dailyGame != null) {
      val dailyStats = statsMap[dailyGame.id] ?: MiniGameSessionStats(dailyGame.id)
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = if (liquidGlass) {
          rememberLiquidGlassBorder(accentColor = dailyGame.accentColor, highlighted = true, width = 1.2.dp)
        } else {
          null
        },
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(22.dp))
          .testTag("games_daily_challenge_card"),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(
              Brush.linearGradient(
                listOf(
                  dailyGame.accentColor.copy(alpha = if (liquidGlass) 0.34f else 0.24f),
                  MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (liquidGlass) 0.78f else 0.94f),
                ),
              ),
            )
            .padding(14.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(48.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(dailyGame.accentColor.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = dailyGame.icon,
                  contentDescription = null,
                  tint = dailyGame.accentColor,
                  modifier = Modifier.size(26.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Whatshot,
                    contentDescription = null,
                    tint = dailyGame.accentColor,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = "Игра дня • Испытание",
                    style = MaterialTheme.typography.labelSmall,
                    color = dailyGame.accentColor,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Text(
                  text = dailyGame.title,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.ExtraBold,
                )
                Text(
                  text = dailyGame.subtitle,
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
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Button(
                onClick = { onLaunchGame(dailyGame.id) },
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("games_daily_challenge_play"),
              ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Играть сейчас", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              FilledTonalButton(
                onClick = {
                  if (games.isNotEmpty()) {
                    val pool = if (games.size > 1) games.filter { it.id != dailyGame.id } else games
                    val picked = pool.random()
                    onLaunchGame(picked.id)
                  }
                },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("games_random_launch_button"),
              ) {
                Icon(Icons.Filled.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Случайная")
              }
            }
            if (dailyStats.bestScore > 0) {
              Text(
                text = "Ваш лучший результат: ★ ${dailyStats.bestScore}",
                style = MaterialTheme.typography.labelSmall,
                color = dailyGame.accentColor,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }
    }

    // 3. Search & Quick Filters
    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      placeholder = { Text("Найти игру по названию или жанру...") },
      leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
      trailingIcon = {
        if (searchQuery.isNotEmpty()) {
          IconButton(onClick = { searchQuery = "" }) {
            Icon(Icons.Filled.Close, contentDescription = "Очистить поиск")
          }
        }
      },
      singleLine = true,
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("games_search_input"),
    )

    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
    ) {
      FilterChip(
        selected = showFavoritesOnly,
        onClick = { showFavoritesOnly = !showFavoritesOnly },
        label = { Text("Избранные (${favoriteIds.size})") },
        leadingIcon = {
          Icon(
            imageVector = if (showFavoritesOnly) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        },
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("games_filter_favorites"),
      )
      categories.forEach { cat ->
        FilterChip(
          selected = selectedCategory == cat,
          onClick = { selectedCategory = cat },
          label = { Text(cat) },
          modifier = Modifier.heightIn(min = 48.dp),
        )
      }
    }

    // 4. Section header
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = if (showFavoritesOnly) "Избранные игры (${filteredGames.size})" else "Каталог игр (${filteredGames.size})",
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
              text = "$animatedTotalBest",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = NovaCyan,
            )
          }
        }
      }
    }

    // 5. Game cards grid
    if (filteredGames.isEmpty()) {
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.SportsEsports,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(32.dp),
          )
          Text(
            text = if (showFavoritesOnly) "Добавьте игры звёздочкой, чтобы они появились здесь" else "Игры не найдены",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    } else if (isWideGrid) {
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
                stats = st,
                isFavorite = game.id in favoriteIds,
                isDaily = dailyGame?.id == game.id,
                idx = idx,
                selectedCategory = "$selectedCategory-$showFavoritesOnly",
                onToggleFavorite = { toggleFavorite(game.id) },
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
          stats = st,
          isFavorite = game.id in favoriteIds,
          isDaily = dailyGame?.id == game.id,
          idx = idx,
          selectedCategory = "$selectedCategory-$showFavoritesOnly",
          onToggleFavorite = { toggleFavorite(game.id) },
          onClick = { onLaunchGame(game.id) },
        )
      }
    }
  }
}

@Composable
private fun MiniGameLobbyCard(
  game: MiniGameDescriptor,
  stats: MiniGameSessionStats,
  isFavorite: Boolean,
  isDaily: Boolean,
  idx: Int,
  selectedCategory: String,
  onToggleFavorite: () -> Unit,
  onClick: () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val pressScale by animateFloatAsState(
    targetValue = if (pressed) 0.96f else 1f,
    animationSpec = NovaMotion.discordPopSpring(),
    label = "lobby_card_press_$idx",
  )

  val liquidGlass = LocalNovaLiquidGlassEnabled.current
  Surface(
    color = if (liquidGlass) {
      MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.62f)
    } else {
      MaterialTheme.colorScheme.surfaceContainer
    },
    shape = RoundedCornerShape(20.dp),
    border = if (liquidGlass) {
      rememberLiquidGlassBorder(accentColor = game.accentColor, highlighted = isDaily, width = 1.dp)
    } else {
      null
    },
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
      modifier = Modifier
        .then(if (liquidGlass) Modifier.novaLiquidGlassSheen(accentColor = game.accentColor, intensity = 0.6f) else Modifier)
        .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(48.dp)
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
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = game.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          Surface(
            color = game.accentColor.copy(alpha = 0.14f),
            shape = RoundedCornerShape(6.dp),
          ) {
            Text(
              text = if (isDaily) "ДНЯ" else game.category,
              style = MaterialTheme.typography.labelSmall,
              color = game.accentColor,
              fontWeight = if (isDaily) FontWeight.Bold else FontWeight.Medium,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
            )
          }
        }
        Text(
          text = game.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (stats.bestScore > 0 || stats.launches > 0) {
          Text(
            text = buildList {
              if (stats.bestScore > 0) add("★ ${stats.bestScore}")
              if (stats.launches > 0) add("Игр: ${stats.launches}")
            }.joinToString(" • "),
            style = MaterialTheme.typography.labelSmall,
            color = game.accentColor,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
      IconButton(
        onClick = onToggleFavorite,
        modifier = Modifier.testTag("mini_game_favorite_${game.id}"),
      ) {
        Icon(
          imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
          contentDescription = if (isFavorite) "Убрать из избранного" else "В избранное",
          tint = if (isFavorite) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}
