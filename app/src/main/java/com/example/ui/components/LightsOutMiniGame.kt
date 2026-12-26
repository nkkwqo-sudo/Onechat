package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NovaCyan
import kotlin.random.Random

object LightsOutEngine {
  const val GRID_SIZE = 5
  const val CELL_COUNT = GRID_SIZE * GRID_SIZE

  fun toggle(board: List<Boolean>, row: Int, col: Int): List<Boolean> {
    if (row !in 0 until GRID_SIZE || col !in 0 until GRID_SIZE) return board
    val copy = board.toMutableList()
    val coords = listOf(
      row to col,
      (row - 1) to col,
      (row + 1) to col,
      row to (col - 1),
      row to (col + 1),
    )
    for ((r, c) in coords) {
      if (r in 0 until GRID_SIZE && c in 0 until GRID_SIZE) {
        val idx = r * GRID_SIZE + c
        copy[idx] = !copy[idx]
      }
    }
    return copy
  }

  fun isSolved(board: List<Boolean>): Boolean = board.none { it }

  fun remainingLitCount(board: List<Boolean>): Int = board.count { it }

  /**
   * Generates a guaranteed-solvable puzzle by applying random legal toggles to an all-off board.
   */
  fun generateSolvableBoard(level: Int, random: Random = Random.Default): List<Boolean> {
    val toggleSteps = (level + 2).coerceIn(3, 12)
    var board = List(CELL_COUNT) { false }
    var attempts = 0
    while ((isSolved(board) || attempts == 0) && attempts < 10) {
      board = List(CELL_COUNT) { false }
      repeat(toggleSteps) {
        val r = random.nextInt(GRID_SIZE)
        val c = random.nextInt(GRID_SIZE)
        board = toggle(board, r, c)
      }
      attempts++
    }
    return board
  }

  fun computeLevelScore(moves: Int, level: Int): Int =
    (level * 120 - moves * 4).coerceAtLeast(level * 25)
}

@Composable
internal fun NovaLightsOutGameCard(
  onScoreUpdate: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  var level by remember { mutableIntStateOf(1) }
  var moves by remember { mutableIntStateOf(0) }
  var totalScore by remember { mutableIntStateOf(0) }
  var board by remember { mutableStateOf(LightsOutEngine.generateSolvableBoard(level = 1)) }
  var initialBoard by remember { mutableStateOf(board) }
  var solved by remember { mutableStateOf(false) }
  val litCount = remember(board) { LightsOutEngine.remainingLitCount(board) }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(4.dp)
      .testTag("lights_out_game_card"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      LightsOutStatPill(label = "Уровень", value = "$level", modifier = Modifier.weight(1f))
      LightsOutStatPill(label = "Ходы", value = "$moves", modifier = Modifier.weight(1f))
      LightsOutStatPill(label = "Огни", value = "$litCount", modifier = Modifier.weight(1f))
      LightsOutStatPill(label = "Очки", value = "$totalScore", accent = true, modifier = Modifier.weight(1f))
    }

    Text(
      text = if (solved) {
        "Поле погашено за $moves ход(ов)! Отличная логика ✨"
      } else {
        "Нажатие переключает плитку и 4 соседа. Погасите все огни!"
      },
      style = MaterialTheme.typography.bodySmall,
      color = if (solved) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
      fontWeight = if (solved) FontWeight.Bold else FontWeight.Normal,
    )

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 4.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      for (row in 0 until LightsOutEngine.GRID_SIZE) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          for (col in 0 until LightsOutEngine.GRID_SIZE) {
            val idx = row * LightsOutEngine.GRID_SIZE + col
            val isLit = board[idx]
            val cellBg by animateColorAsState(
              targetValue = if (isLit) NovaCyan else MaterialTheme.colorScheme.surfaceContainerHigh,
              animationSpec = tween(140),
              label = "lights_out_cell_${row}_$col",
            )
            Surface(
              color = cellBg,
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(
                width = if (isLit) 1.5.dp else 0.75.dp,
                color = if (isLit) Color.White.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
              ),
              shadowElevation = if (isLit) 6.dp else 0.dp,
              onClick = {
                if (solved) return@Surface
                val next = LightsOutEngine.toggle(board, row, col)
                board = next
                moves++
                if (LightsOutEngine.isSolved(next)) {
                  solved = true
                  val earned = LightsOutEngine.computeLevelScore(moves, level)
                  totalScore += earned
                  onScoreUpdate(totalScore)
                }
              },
              modifier = Modifier
                .weight(1f)
                .aspectRatio(1f)
                .heightIn(min = 48.dp)
                .testTag("lights_out_cell_${row}_$col"),
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                if (isLit) {
                  Icon(
                    imageVector = Icons.Filled.Lightbulb,
                    contentDescription = "Включённый огонь",
                    tint = Color(0xFF042F2E),
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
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
          board = initialBoard
          moves = 0
          solved = false
        },
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("lights_out_reset_button"),
      ) {
        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Заново")
      }
      Button(
        onClick = {
          if (solved) level++
          val fresh = LightsOutEngine.generateSolvableBoard(level)
          board = fresh
          initialBoard = fresh
          moves = 0
          solved = false
        },
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("lights_out_next_button"),
      ) {
        Text(if (solved) "След. уровень" else "Новый расклад")
      }
    }
  }
}

@Composable
private fun LightsOutStatPill(
  label: String,
  value: String,
  accent: Boolean = false,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = if (accent) NovaCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
    shape = RoundedCornerShape(12.dp),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = if (accent) NovaCyan else MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
