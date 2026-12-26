package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ChatGameSession
import com.example.data.model.ChatGameStatus
import com.example.data.model.ChatGameType
import com.example.minigames.MiniGamesFrameworkHost
import com.example.minigames.rememberMiniGameManager
import com.example.ui.screens.NovaMiniGame
import com.example.ui.screens.buildNovaMiniGameDescriptors
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaMotion
import kotlin.random.Random

/**
 * Deterministic board & turn logic for in-chat multiplayer games and score challenges.
 */
object ChatGameEngine {
  const val TICTACTOE_EMPTY = "........."
  const val CONNECT4_ROWS = 6
  const val CONNECT4_COLS = 7
  val CONNECT4_EMPTY: String = ".".repeat(CONNECT4_ROWS * CONNECT4_COLS)

  enum class RpsChoice(val code: String, val labelRu: String, val emoji: String) {
    ROCK("ROCK", "Камень", "🪨"),
    SCISSORS("SCISSORS", "Ножницы", "✂️"),
    PAPER("PAPER", "Бумага", "📄"),
    ;

    companion object {
      fun fromCode(raw: String?): RpsChoice? =
        entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) }
    }
  }

  const val NIM_INITIAL_STATE = "3,5,7"

  fun initialBoardState(type: ChatGameType, soloGameId: String = ""): String = when (type) {
    ChatGameType.TICTACTOE -> TICTACTOE_EMPTY
    ChatGameType.CONNECT4 -> CONNECT4_EMPTY
    ChatGameType.RPS -> "PICK"
    ChatGameType.DICE_DUEL -> "ROLL"
    ChatGameType.NIM -> NIM_INITIAL_STATE
    ChatGameType.SCORE_CHALLENGE -> soloGameId.ifBlank { NovaMiniGame.G2048.name }
  }

  fun parseNimRows(board: String): List<Int> {
    val parts = board.split(",").mapNotNull { it.trim().toIntOrNull() }
    if (parts.size != 3) return listOf(3, 5, 7)
    return parts.map { it.coerceIn(0, 9) }
  }

  fun formatNimState(rows: List<Int>): String =
    rows.take(3).joinToString(",") { it.coerceIn(0, 9).toString() }

  fun applyNimMove(board: String, rowIndex: Int, takeCount: Int): String? {
    val rows = parseNimRows(board).toMutableList()
    if (rowIndex !in 0..2) return null
    val available = rows[rowIndex]
    if (takeCount !in 1..3 || takeCount > available) return null
    rows[rowIndex] = available - takeCount
    return formatNimState(rows)
  }

  fun isNimFinished(board: String): Boolean = parseNimRows(board).all { it == 0 }

  fun normalizeTicTacToeBoard(board: String): String =
    board.padEnd(9, '.').take(9)

  fun checkTicTacToeWinner(board: String): Char? {
    val b = normalizeTicTacToeBoard(board)
    val lines = arrayOf(
      intArrayOf(0, 1, 2),
      intArrayOf(3, 4, 5),
      intArrayOf(6, 7, 8),
      intArrayOf(0, 3, 6),
      intArrayOf(1, 4, 7),
      intArrayOf(2, 5, 8),
      intArrayOf(0, 4, 8),
      intArrayOf(2, 4, 6),
    )
    for (line in lines) {
      val a = b[line[0]]
      if (a != '.' && a == b[line[1]] && a == b[line[2]]) return a
    }
    return null
  }

  fun isTicTacToeFull(board: String): Boolean =
    normalizeTicTacToeBoard(board).none { it == '.' }

  fun normalizeConnect4Board(board: String): String =
    board.padEnd(CONNECT4_ROWS * CONNECT4_COLS, '.').take(CONNECT4_ROWS * CONNECT4_COLS)

  fun findConnect4DropRow(board: String, col: Int): Int {
    if (col !in 0 until CONNECT4_COLS) return -1
    val b = normalizeConnect4Board(board)
    for (row in (CONNECT4_ROWS - 1) downTo 0) {
      if (b[row * CONNECT4_COLS + col] == '.') return row
    }
    return -1
  }

  fun applyConnect4Move(board: String, col: Int, symbol: Char): Pair<String, Int>? {
    val row = findConnect4DropRow(board, col)
    if (row < 0) return null
    val chars = normalizeConnect4Board(board).toCharArray()
    chars[row * CONNECT4_COLS + col] = symbol
    return String(chars) to row
  }

  fun checkConnect4Winner(board: String): Char? {
    val b = normalizeConnect4Board(board)
    fun at(r: Int, c: Int): Char = b[r * CONNECT4_COLS + c]
    val dirs = arrayOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)
    for (r in 0 until CONNECT4_ROWS) {
      for (c in 0 until CONNECT4_COLS) {
        val ch = at(r, c)
        if (ch == '.') continue
        for ((dr, dc) in dirs) {
          var ok = true
          for (step in 1..3) {
            val nr = r + dr * step
            val nc = c + dc * step
            if (nr !in 0 until CONNECT4_ROWS || nc !in 0 until CONNECT4_COLS || at(nr, nc) != ch) {
              ok = false
              break
            }
          }
          if (ok) return ch
        }
      }
    }
    return null
  }

  fun isConnect4Full(board: String): Boolean =
    normalizeConnect4Board(board).none { it == '.' }

  /** Returns +1 if first wins, -1 if second wins, 0 if draw. */
  fun compareRps(first: RpsChoice, second: RpsChoice): Int {
    if (first == second) return 0
    return when {
      first == RpsChoice.ROCK && second == RpsChoice.SCISSORS -> 1
      first == RpsChoice.SCISSORS && second == RpsChoice.PAPER -> 1
      first == RpsChoice.PAPER && second == RpsChoice.ROCK -> 1
      else -> -1
    }
  }

  fun rollTwoDice(random: Random = Random.Default): Pair<Int, Int> {
    val d1 = random.nextInt(1, 7)
    val d2 = random.nextInt(1, 7)
    return d1 to d2
  }
}

@Composable
fun ChatGameMessageCard(
  session: ChatGameSession?,
  gameId: String,
  fallbackTitle: String,
  currentUserId: String,
  isIncoming: Boolean,
  onJoinGame: (String) -> Unit,
  onPlayTicTacToe: (String, Int) -> Unit,
  onPlayConnect4: (String, Int) -> Unit,
  onPlayRps: (String, ChatGameEngine.RpsChoice) -> Unit,
  onRollDiceDuel: (String) -> Unit,
  onPlayNimMove: (String, Int, Int) -> Unit = { _, _, _ -> },
  onRematch: (ChatGameSession) -> Unit,
  onOpenSoloGameForChallenge: (NovaMiniGame, Int) -> Unit,
  onOpenFullBoard: (ChatGameSession) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  val gameType = session?.parsedType ?: ChatGameType.TICTACTOE
  val status = session?.parsedStatus ?: ChatGameStatus.WAITING
  val borderColor = if (isIncoming) {
    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
  } else {
    NovaCyan.copy(alpha = 0.45f)
  }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
    border = BorderStroke(1.dp, borderColor),
    modifier = modifier
      .fillMaxWidth()
      .widthIn(min = 240.dp, max = 330.dp)
      .testTag("chat_game_card_$gameId"),
  ) {
    Column(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.padding(12.dp),
    ) {
      // Header
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(
                Brush.linearGradient(listOf(NovaCyan.copy(alpha = 0.25f), ElectricIndigo.copy(alpha = 0.28f))),
              ),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = gameType.emoji,
              fontSize = 15.sp,
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = session?.targetScoreTitle?.takeIf { it.isNotBlank() }
                ?: fallbackTitle.ifBlank { gameType.labelRu },
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = buildStatusLine(session, currentUserId),
              style = MaterialTheme.typography.labelSmall,
              color = statusTint(session, currentUserId),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        if (session != null && gameType != ChatGameType.SCORE_CHALLENGE) {
          IconButton(
            onClick = { onOpenFullBoard(session) },
            modifier = Modifier.testTag("chat_game_expand_$gameId"),
          ) {
            Icon(
              imageVector = Icons.Filled.OpenInFull,
              contentDescription = "Открыть игровое поле",
              tint = NovaCyan,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      if (session == null) {
        Text(
          text = "Загружаем игровую сессию...",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        // Players bar (except score challenge)
        if (gameType != ChatGameType.SCORE_CHALLENGE) {
          PlayersVersusStrip(session = session, currentUserId = currentUserId)
        }

        // Need to join prompt when someone else challenges
        val canJoin = status == ChatGameStatus.WAITING &&
          session.opponentUid.isBlank() &&
          currentUserId.isNotBlank() &&
          currentUserId != session.creatorUid &&
          gameType.isMultiplayerTurnBased

        if (canJoin) {
          Button(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onJoinGame(session.id)
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("chat_game_join_${session.id}"),
          ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Принять вызов", fontWeight = FontWeight.SemiBold)
          }
        }

        when (gameType) {
          ChatGameType.TICTACTOE -> {
            val canAct = status != ChatGameStatus.FINISHED && isUsersTurnOrSolo(session, currentUserId)
            TicTacToeBoardGrid(
              board = session.boardState,
              enabled = canAct,
              cellSizeDp = 52,
              onCellTap = { idx ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPlayTicTacToe(session.id, idx)
              },
            )
          }

          ChatGameType.CONNECT4 -> {
            Connect4MiniPreview(
              board = session.boardState,
              onOpenBoard = { onOpenFullBoard(session) },
            )
            if (status != ChatGameStatus.FINISHED) {
              FilledTonalButton(
                onClick = { onOpenFullBoard(session) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .testTag("chat_game_play_connect4_${session.id}"),
              ) {
                Icon(Icons.Filled.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (isUsersTurnOrSolo(session, currentUserId)) "Ваш ход • Открыть 7×6" else "Смотреть поле 7×6",
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }

          ChatGameType.RPS -> {
            RpsDuelCardContent(
              session = session,
              currentUserId = currentUserId,
              onPick = { choice ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPlayRps(session.id, choice)
              },
            )
          }

          ChatGameType.DICE_DUEL -> {
            DiceDuelCardContent(
              session = session,
              currentUserId = currentUserId,
              onRoll = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onRollDiceDuel(session.id)
              },
            )
          }

          ChatGameType.NIM -> {
            val canAct = status != ChatGameStatus.FINISHED && isUsersTurnOrSolo(session, currentUserId)
            NimInteractiveBoard(
              gameId = session.id,
              boardState = session.boardState,
              enabled = canAct,
              compact = true,
              onTakeSticks = { rowIdx, count ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPlayNimMove(session.id, rowIdx, count)
              },
            )
          }

          ChatGameType.SCORE_CHALLENGE -> {
            ScoreChallengeCardContent(
              session = session,
              currentUserId = currentUserId,
              onPlayToBeat = { soloGame, targetScore ->
                onOpenSoloGameForChallenge(soloGame, targetScore)
              },
            )
          }
        }

        AnimatedVisibility(
          visible = status == ChatGameStatus.FINISHED,
          enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.92f),
          exit = fadeOut(tween(150)) + scaleOut(),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (session.resultNote.isNotBlank()) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (session.winnerUid == currentUserId) {
                  Color(0xFF10B981).copy(alpha = 0.16f)
                } else {
                  ElectricIndigo.copy(alpha = 0.14f)
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = if (session.winnerUid == currentUserId) Color(0xFF10B981) else NovaCyan,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = session.resultNote,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
            if (gameType.isMultiplayerTurnBased) {
              OutlinedButton(
                onClick = { onRematch(session) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .testTag("chat_game_rematch_${session.id}"),
              ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Реванш", fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PlayersVersusStrip(
  session: ChatGameSession,
  currentUserId: String,
) {
  val p1Label = session.creatorName.ifBlank { "Игрок 1" }
  val p2Label = session.opponentName.ifBlank { "Ожидание..." }
  val isP1Turn = session.parsedStatus != ChatGameStatus.FINISHED && session.turnUid == session.creatorUid
  val isP2Turn = session.parsedStatus != ChatGameStatus.FINISHED &&
    session.opponentUid.isNotBlank() &&
    session.turnUid == session.opponentUid

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = if (isP1Turn) NovaCyan.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer,
      border = if (isP1Turn) BorderStroke(1.dp, NovaCyan) else null,
      modifier = Modifier.weight(1f),
    ) {
      Text(
        text = if (session.creatorUid == currentUserId) "Вы ($p1Label)" else p1Label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = if (isP1Turn) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
      )
    }
    Text(
      text = "vs",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      fontWeight = FontWeight.Bold,
    )
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = if (isP2Turn) Color(0xFFF59E0B).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer,
      border = if (isP2Turn) BorderStroke(1.dp, Color(0xFFF59E0B)) else null,
      modifier = Modifier.weight(1f),
    ) {
      Text(
        text = if (session.opponentUid == currentUserId && currentUserId.isNotBlank()) "Вы ($p2Label)" else p2Label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = if (isP2Turn) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.End,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 5.dp),
      )
    }
  }
}

@Composable
fun TicTacToeBoardGrid(
  board: String,
  enabled: Boolean,
  cellSizeDp: Int = 56,
  onCellTap: (Int) -> Unit,
) {
  val norm = ChatGameEngine.normalizeTicTacToeBoard(board)
  Column(
    verticalArrangement = Arrangement.spacedBy(6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.fillMaxWidth(),
  ) {
    for (r in 0..2) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        for (c in 0..2) {
          val idx = r * 3 + c
          val ch = norm[idx]
          val cellBg by animateColorAsState(
            targetValue = when (ch) {
              'X' -> NovaCyan.copy(alpha = 0.20f)
              'O' -> Color(0xFFF59E0B).copy(alpha = 0.20f)
              else -> MaterialTheme.colorScheme.surfaceContainer
            },
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "ttt_cell_$idx",
          )
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = cellBg,
            border = BorderStroke(
              1.dp,
              when (ch) {
                'X' -> NovaCyan.copy(alpha = 0.65f)
                'O' -> Color(0xFFF59E0B).copy(alpha = 0.65f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
              },
            ),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .size(cellSizeDp.coerceAtLeast(48).dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable(enabled = enabled && ch == '.') { onCellTap(idx) }
              .testTag("ttt_cell_$idx"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              AnimatedContent(
                targetState = ch,
                transitionSpec = {
                  (scaleIn(initialScale = 0.4f, animationSpec = NovaMotion.discordPopSpring()) + fadeIn()) togetherWith
                    fadeOut(tween(100))
                },
                label = "ttt_symbol_$idx",
              ) { sym ->
                when (sym) {
                  'X' -> Text(
                    text = "✕",
                    fontSize = (cellSizeDp * 0.44f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = NovaCyan,
                  )
                  'O' -> Text(
                    text = "◯",
                    fontSize = (cellSizeDp * 0.42f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFF59E0B),
                  )
                  else -> Spacer(modifier = Modifier.size(4.dp))
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun Connect4MiniPreview(
  board: String,
  onOpenBoard: () -> Unit,
) {
  val norm = ChatGameEngine.normalizeConnect4Board(board)
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = Color(0xFF0F172A),
    border = BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.45f)),
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 48.dp)
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onOpenBoard),
  ) {
    Column(
      verticalArrangement = Arrangement.spacedBy(4.dp),
      modifier = Modifier.padding(10.dp),
    ) {
      for (r in 0 until ChatGameEngine.CONNECT4_ROWS) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          for (c in 0 until ChatGameEngine.CONNECT4_COLS) {
            val ch = norm[r * ChatGameEngine.CONNECT4_COLS + c]
            Box(
              modifier = Modifier
                .weight(1f)
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(
                  when (ch) {
                    'R' -> Color(0xFFEF4444)
                    'Y' -> Color(0xFFFACC15)
                    else -> Color(0xFF1E293B)
                  },
                ),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun RpsDuelCardContent(
  session: ChatGameSession,
  currentUserId: String,
  onPick: (ChatGameEngine.RpsChoice) -> Unit,
) {
  val myChoice = ChatGameEngine.RpsChoice.fromCode(session.playerMoves[currentUserId])
  val isFinished = session.parsedStatus == ChatGameStatus.FINISHED
  val creatorChoice = ChatGameEngine.RpsChoice.fromCode(session.playerMoves[session.creatorUid])
  val oppChoice = if (session.opponentUid.isNotBlank()) {
    ChatGameEngine.RpsChoice.fromCode(session.playerMoves[session.opponentUid])
  } else null

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    if (isFinished && creatorChoice != null && oppChoice != null) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(creatorChoice.emoji, fontSize = 28.sp)
          Text(creatorChoice.labelRu, style = MaterialTheme.typography.labelSmall)
        }
        Text("⚔️", fontSize = 20.sp)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(oppChoice.emoji, fontSize = 28.sp)
          Text(oppChoice.labelRu, style = MaterialTheme.typography.labelSmall)
        }
      }
    } else if (myChoice != null) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = NovaCyan.copy(alpha = 0.14f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "Ваш выбор: ${myChoice.emoji} ${myChoice.labelRu}. Ждём соперника...",
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.Medium,
          modifier = Modifier.padding(10.dp),
        )
      }
    }

    if (!isFinished && myChoice == null) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        ChatGameEngine.RpsChoice.entries.forEach { choice ->
          FilledTonalButton(
            onClick = { onPick(choice) },
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("rps_pick_${choice.code}_${session.id}"),
          ) {
            Text(
              text = "${choice.emoji} ${choice.labelRu}",
              style = MaterialTheme.typography.labelSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DiceDuelCardContent(
  session: ChatGameSession,
  currentUserId: String,
  onRoll: () -> Unit,
) {
  val creatorRoll = session.playerMoves[session.creatorUid]
  val creatorScore = session.playerScores[session.creatorUid]
  val oppRoll = if (session.opponentUid.isNotBlank()) session.playerMoves[session.opponentUid] else null
  val oppScore = if (session.opponentUid.isNotBlank()) session.playerScores[session.opponentUid] else null
  val alreadyRolled = session.playerMoves[currentUserId]?.isNotBlank() == true
  val isFinished = session.parsedStatus == ChatGameStatus.FINISHED

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.weight(1f),
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.padding(10.dp),
        ) {
          Text(
            text = if (creatorRoll != null) "🎲 $creatorRoll" else "🎲 ?",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = creatorScore?.let { "Сумма: $it" } ?: "Ожидает бросок",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.weight(1f),
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.padding(10.dp),
        ) {
          Text(
            text = if (oppRoll != null) "🎲 $oppRoll" else "🎲 ?",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = oppScore?.let { "Сумма: $it" } ?: "Ожидает бросок",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    if (!isFinished && !alreadyRolled) {
      Button(
        onClick = onRoll,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("dice_roll_${session.id}"),
      ) {
        Icon(Icons.Filled.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Бросить 2 кубика", fontWeight = FontWeight.SemiBold)
      }
    }
  }
}

@Composable
private fun ScoreChallengeCardContent(
  session: ChatGameSession,
  currentUserId: String,
  onPlayToBeat: (NovaMiniGame, Int) -> Unit,
) {
  val soloGame = remember(session.boardState) {
    NovaMiniGame.entries.firstOrNull { it.name == session.boardState } ?: NovaMiniGame.G2048
  }
  val leaderboard = remember(session.playerScores, session.playerMoves) {
    session.playerScores.entries
      .sortedByDescending { it.value }
      .take(5)
  }
  val topScore = leaderboard.firstOrNull()?.value?.toInt() ?: 0

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    if (leaderboard.isNotEmpty()) {
      leaderboard.forEachIndexed { idx, (uid, score) ->
        val name = session.playerMoves[uid]?.ifBlank { null }
          ?: if (uid == currentUserId) "Вы" else "Игрок ${idx + 1}"
        val medal = when (idx) {
          0 -> "🥇"
          1 -> "🥈"
          2 -> "🥉"
          else -> "•"
        }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (idx == 0) NovaCyan.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          ) {
            Text(
              text = "$medal $name",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = if (uid == currentUserId) FontWeight.Bold else FontWeight.Medium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = "$score очк.",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = if (idx == 0) NovaCyan else MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }
    FilledTonalButton(
      onClick = { onPlayToBeat(soloGame, topScore) },
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .testTag("score_challenge_play_${session.id}"),
    ) {
      Icon(Icons.Filled.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(6.dp))
      Text("Играть и побить рекорд!", fontWeight = FontWeight.SemiBold)
    }
  }
}

@Composable
fun ChatGameFullBoardDialog(
  session: ChatGameSession,
  currentUserId: String,
  onDismiss: () -> Unit,
  onJoinGame: (String) -> Unit,
  onPlayTicTacToe: (String, Int) -> Unit,
  onPlayConnect4: (String, Int) -> Unit,
  onPlayRps: (String, ChatGameEngine.RpsChoice) -> Unit,
  onRollDiceDuel: (String) -> Unit,
  onPlayNimMove: (String, Int, Int) -> Unit = { _, _, _ -> },
  onRematch: (ChatGameSession) -> Unit,
) {
  val haptics = LocalHapticFeedback.current
  val gameType = session.parsedType
  val status = session.parsedStatus
  val canAct = status != ChatGameStatus.FINISHED && isUsersTurnOrSolo(session, currentUserId)

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 24.dp)
        .widthIn(max = 520.dp)
        .testTag("chat_game_full_dialog"),
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .padding(18.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "${gameType.emoji} ${gameType.labelRu}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = buildStatusLine(session, currentUserId),
              style = MaterialTheme.typography.bodySmall,
              color = statusTint(session, currentUserId),
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = "Закрыть")
          }
        }

        PlayersVersusStrip(session = session, currentUserId = currentUserId)

        if (status == ChatGameStatus.WAITING &&
          session.opponentUid.isBlank() &&
          currentUserId.isNotBlank() &&
          currentUserId != session.creatorUid &&
          gameType.isMultiplayerTurnBased
        ) {
          Button(
            onClick = { onJoinGame(session.id) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp),
          ) {
            Text("Присоединиться к игре")
          }
        }

        when (gameType) {
          ChatGameType.TICTACTOE -> {
            TicTacToeBoardGrid(
              board = session.boardState,
              enabled = canAct,
              cellSizeDp = 78,
              onCellTap = { idx ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPlayTicTacToe(session.id, idx)
              },
            )
          }

          ChatGameType.CONNECT4 -> {
            Connect4InteractiveBoard(
              board = session.boardState,
              enabled = canAct,
              onDropColumn = { col ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPlayConnect4(session.id, col)
              },
            )
          }

          ChatGameType.RPS -> {
            RpsDuelCardContent(
              session = session,
              currentUserId = currentUserId,
              onPick = { choice ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPlayRps(session.id, choice)
              },
            )
          }

          ChatGameType.DICE_DUEL -> {
            DiceDuelCardContent(
              session = session,
              currentUserId = currentUserId,
              onRoll = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onRollDiceDuel(session.id)
              },
            )
          }

          ChatGameType.NIM -> {
            NimInteractiveBoard(
              gameId = session.id,
              boardState = session.boardState,
              enabled = canAct,
              compact = false,
              onTakeSticks = { rowIdx, count ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPlayNimMove(session.id, rowIdx, count)
              },
            )
          }

          ChatGameType.SCORE_CHALLENGE -> Unit
        }

        if (status == ChatGameStatus.FINISHED) {
          if (session.resultNote.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = NovaCyan.copy(alpha = 0.14f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "🏆 ${session.resultNote}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
              onClick = onDismiss,
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp),
            ) {
              Text("Закрыть")
            }
            Button(
              onClick = { onRematch(session) },
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Реванш")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun Connect4InteractiveBoard(
  board: String,
  enabled: Boolean,
  onDropColumn: (Int) -> Unit,
) {
  val norm = ChatGameEngine.normalizeConnect4Board(board)
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    // Column tap buttons (ensure >=48dp height!)
    Row(
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      for (col in 0 until ChatGameEngine.CONNECT4_COLS) {
        val canDrop = enabled && ChatGameEngine.findConnect4DropRow(norm, col) >= 0
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (canDrop) NovaCyan.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = canDrop) { onDropColumn(col) }
            .testTag("c4_col_$col"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = "▼",
              fontWeight = FontWeight.Bold,
              color = if (canDrop) NovaCyan else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            )
          }
        }
      }
    }

    Surface(
      shape = RoundedCornerShape(18.dp),
      color = Color(0xFF0F172A),
      border = BorderStroke(1.5.dp, ElectricIndigo.copy(alpha = 0.55f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(10.dp),
      ) {
        for (r in 0 until ChatGameEngine.CONNECT4_ROWS) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            for (c in 0 until ChatGameEngine.CONNECT4_COLS) {
              val ch = norm[r * ChatGameEngine.CONNECT4_COLS + c]
              val dropAnim = remember(ch) { Animatable(if (ch == '.') 1f else 0.35f) }
              LaunchedEffect(ch) {
                if (ch != '.') {
                  dropAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                      dampingRatio = Spring.DampingRatioMediumBouncy,
                      stiffness = Spring.StiffnessMedium,
                    ),
                  )
                }
              }
              Box(
                modifier = Modifier
                  .weight(1f)
                  .aspectRatio(1f)
                  .graphicsLayer {
                    scaleX = dropAnim.value
                    scaleY = dropAnim.value
                  }
                  .clip(CircleShape)
                  .background(
                    when (ch) {
                      'R' -> Brush.radialGradient(listOf(Color(0xFFFCA5A5), Color(0xFFDC2626)))
                      'Y' -> Brush.radialGradient(listOf(Color(0xFFFEF08A), Color(0xFFEAB308)))
                      else -> Brush.radialGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A)))
                    },
                  )
                  .clickable(enabled = enabled && ChatGameEngine.findConnect4DropRow(norm, c) >= 0) {
                    onDropColumn(c)
                  },
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatMiniGamesHubSheet(
  chatTitle: String,
  persistedBestScores: Map<String, Int>,
  onDismiss: () -> Unit,
  onLaunchMultiplayerGame: (ChatGameType) -> Unit,
  onSelectSoloGame: (NovaMiniGame) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedTab by remember { mutableIntStateOf(0) }
  val soloGames = remember { buildNovaMiniGameDescriptors() }
  val multiplayerGames = remember {
    listOf(
      ChatGameType.TICTACTOE,
      ChatGameType.CONNECT4,
      ChatGameType.RPS,
      ChatGameType.DICE_DUEL,
      ChatGameType.NIM,
    )
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    modifier = Modifier.testTag("chat_mini_games_hub_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(bottom = 16.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 4.dp),
      ) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
              Brush.linearGradient(listOf(NovaCyan.copy(alpha = 0.25f), ElectricIndigo.copy(alpha = 0.25f))),
            ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.SportsEsports,
            contentDescription = null,
            tint = NovaCyan,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Игровой хаб чата",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = chatTitle.ifBlank { "Играйте прямо в переписке" },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      SecondaryTabRow(selectedTabIndex = selectedTab) {
        Tab(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          text = { Text("Дуэли в чате") },
        )
        Tab(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          text = { Text("Соло-аркада (10)") },
        )
      }

      LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 460.dp),
      ) {
        if (selectedTab == 0) {
          items(multiplayerGames, key = { it.name }) { gameType ->
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clip(RoundedCornerShape(18.dp))
                .clickable { onLaunchMultiplayerGame(gameType) }
                .testTag("launch_chat_game_${gameType.name}"),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(14.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(NovaCyan.copy(alpha = 0.16f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(gameType.emoji, fontSize = 20.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = gameType.labelRu,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = gameType.subtitleRu,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                FilledTonalButton(
                  onClick = { onLaunchMultiplayerGame(gameType) },
                  modifier = Modifier.heightIn(min = 48.dp),
                ) {
                  Text("В чат")
                }
              }
            }
          }
        } else {
          items(soloGames, key = { it.id }) { desc ->
            val miniGame = NovaMiniGame.entries.firstOrNull { it.name == desc.id } ?: NovaMiniGame.G2048
            val best = persistedBestScores[desc.id] ?: 0
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clip(RoundedCornerShape(18.dp))
                .clickable { onSelectSoloGame(miniGame) }
                .testTag("launch_chat_solo_${desc.id}"),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(14.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(desc.accentColor.copy(alpha = 0.18f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = desc.icon,
                    contentDescription = null,
                    tint = desc.accentColor,
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = desc.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = desc.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                if (best > 0) {
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = desc.accentColor.copy(alpha = 0.16f),
                  ) {
                    Text(
                      text = "★ $best",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = desc.accentColor,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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
}

@Composable
fun ChatSoloMiniGameDialog(
  initialGame: NovaMiniGame,
  targetChallengeScore: Int = 0,
  persistedBestScores: Map<String, Int>,
  onPersistBestScore: (String, Int) -> Unit,
  onShareScoreToChat: (NovaMiniGame, Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val descriptors = remember { buildNovaMiniGameDescriptors() }
  val gameManager = rememberMiniGameManager(
    games = descriptors,
    initialGameId = initialGame.name,
    initialBestScores = persistedBestScores,
    onBestScoreChanged = onPersistBestScore,
  )
  val stats by gameManager.stats.collectAsState()
  val activeGameId = gameManager.activeGameId ?: initialGame.name
  val activeEnum = NovaMiniGame.entries.firstOrNull { it.name == activeGameId } ?: initialGame
  val activeStats = stats[activeGameId]
  val scoreToShare = maxOf(activeStats?.lastScore ?: 0, activeStats?.bestScore ?: 0)

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      color = MaterialTheme.colorScheme.background,
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .testTag("chat_solo_mini_game_dialog"),
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = activeEnum.titleRu,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            if (targetChallengeScore > 0) {
              Text(
                text = "Цель челленджа: побить $targetChallengeScore очк.",
                style = MaterialTheme.typography.labelSmall,
                color = NovaCyan,
              )
            }
          }
          FilledTonalButton(
            onClick = {
              onShareScoreToChat(activeEnum, scoreToShare)
              onDismiss()
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("share_solo_score_to_chat_button"),
          ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (scoreToShare > 0) "В чат ($scoreToShare)" else "В чат",
              fontWeight = FontWeight.SemiBold,
            )
          }
          Spacer(modifier = Modifier.width(4.dp))
          IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = "Закрыть")
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        Box(modifier = Modifier.weight(1f)) {
          MiniGamesFrameworkHost(manager = gameManager)
        }
      }
    }
  }
}

private fun isUsersTurnOrSolo(session: ChatGameSession, currentUserId: String): Boolean {
  if (session.parsedStatus == ChatGameStatus.FINISHED) return false
  if (session.opponentUid.isBlank()) {
    return currentUserId.isBlank() || currentUserId == session.creatorUid
  }
  return session.turnUid.isBlank() || session.turnUid == currentUserId
}

private fun buildStatusLine(session: ChatGameSession?, currentUserId: String): String {
  if (session == null) return "Синхронизация..."
  if (session.parsedType == ChatGameType.SCORE_CHALLENGE) {
    return "${session.playerScores.size} уч. в рейтинге"
  }
  return when (session.parsedStatus) {
    ChatGameStatus.WAITING ->
      if (session.creatorUid == currentUserId) "Ждём соперника (можно ходить)" else "Вызов открыт!"
    ChatGameStatus.ACTIVE ->
      when (session.parsedType) {
        ChatGameType.RPS -> "Сделайте тайный выбор"
        ChatGameType.DICE_DUEL -> "Бросайте кубики 2d6"
        else -> if (session.turnUid == currentUserId) "Ваш ход!" else "Ход соперника"
      }
    ChatGameStatus.FINISHED ->
      when {
        session.isDraw -> "Ничья"
        session.winnerUid == currentUserId -> "Вы победили!"
        else -> "Партия завершена"
      }
  }
}

@Composable
private fun statusTint(session: ChatGameSession?, currentUserId: String): Color {
  if (session == null) return MaterialTheme.colorScheme.onSurfaceVariant
  return when (session.parsedStatus) {
    ChatGameStatus.WAITING -> Color(0xFFF59E0B)
    ChatGameStatus.ACTIVE -> if (session.turnUid == currentUserId) NovaCyan else MaterialTheme.colorScheme.onSurfaceVariant
    ChatGameStatus.FINISHED -> if (session.winnerUid == currentUserId) Color(0xFF10B981) else MaterialTheme.colorScheme.primary
  }
}

@Composable
fun NimInteractiveBoard(
  gameId: String,
  boardState: String,
  enabled: Boolean,
  compact: Boolean,
  onTakeSticks: (rowIndex: Int, count: Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val rows = remember(boardState) { ChatGameEngine.parseNimRows(boardState) }
  var selectedRow by remember(gameId, boardState) {
    mutableIntStateOf(rows.indexOfFirst { it > 0 }.coerceAtLeast(0))
  }
  val safeSelected = if (rows.getOrElse(selectedRow) { 0 } > 0) {
    selectedRow
  } else {
    rows.indexOfFirst { it > 0 }.coerceAtLeast(0)
  }
  val available = rows.getOrElse(safeSelected) { 0 }
  val allEmpty = rows.all { it == 0 }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
  ) {
    Text(
      text = if (allEmpty) "Все палочки разобраны!" else "Выберите ряд и заберите 1–3 палочки. Побеждает последний ход.",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    rows.forEachIndexed { rowIdx, count ->
      val isSelected = rowIdx == safeSelected && count > 0 && enabled
      Surface(
        color = when {
          isSelected -> NovaCyan.copy(alpha = 0.16f)
          count == 0 -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.45f)
          else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)
        },
        shape = RoundedCornerShape(12.dp),
        border = if (isSelected) BorderStroke(1.5.dp, NovaCyan) else null,
        onClick = { if (enabled && count > 0) selectedRow = rowIdx },
        enabled = enabled && count > 0,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("nim_row_${gameId}_$rowIdx"),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "Ряд ${rowIdx + 1}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) NovaCyan else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.width(4.dp))
          Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (count == 0) {
              Text(
                text = "пусто",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
              )
            } else {
              repeat(count) {
                Box(
                  modifier = Modifier
                    .width(if (compact) 7.dp else 10.dp)
                    .height(if (compact) 22.dp else 30.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isSelected) NovaCyan else MaterialTheme.colorScheme.primary),
                )
              }
            }
          }
          Text(
            text = "$count",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }

    if (enabled && available > 0) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val maxTake = minOf(3, available)
        for (take in 1..maxTake) {
          FilledTonalButton(
            onClick = { onTakeSticks(safeSelected, take) },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("nim_take_${gameId}_$take"),
          ) {
            Text(
              text = "−$take",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}
