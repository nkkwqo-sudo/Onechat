package com.example.minigames

import kotlin.random.Random

enum class TttDifficulty(val labelRu: String) {
  UNBEATABLE("Непобедимый"),
  TACTICAL("Тактик"),
  CASUAL("Обычный"),
}

object TttSolver {
  private val LINES = arrayOf(
    intArrayOf(0, 1, 2),
    intArrayOf(3, 4, 5),
    intArrayOf(6, 7, 8),
    intArrayOf(0, 3, 6),
    intArrayOf(1, 4, 7),
    intArrayOf(2, 5, 8),
    intArrayOf(0, 4, 8),
    intArrayOf(2, 4, 6),
  )

  fun findWinner(board: List<String>): String? {
    for (line in LINES) {
      val a = board[line[0]]
      if (a.isNotEmpty() && a == board[line[1]] && a == board[line[2]]) return a
    }
    return null
  }

  fun pickMove(
    board: List<String>,
    botMark: String = "O",
    difficulty: TttDifficulty = TttDifficulty.UNBEATABLE,
    random: Random = Random.Default,
  ): Int {
    val empty = board.indices.filter { board[it].isEmpty() }
    if (empty.isEmpty()) return -1
    val humanMark = if (botMark == "X") "O" else "X"

    // Casual: 40% optimal block/win, 60% random
    if (difficulty == TttDifficulty.CASUAL && random.nextFloat() < 0.6f) {
      return empty.random(random)
    }

    // Immediate win or block
    for (idx in empty) {
      val test = board.toMutableList().apply { this[idx] = botMark }
      if (findWinner(test) == botMark) return idx
    }
    for (idx in empty) {
      val test = board.toMutableList().apply { this[idx] = humanMark }
      if (findWinner(test) == humanMark) return idx
    }

    // Tactical: 78% minimax, 22% heuristic variance
    if (difficulty == TttDifficulty.TACTICAL && random.nextFloat() < 0.22f) {
      val corners = listOf(0, 2, 6, 8).filter { board[it].isEmpty() }
      if (board[4].isEmpty()) return 4
      if (corners.isNotEmpty()) return corners.random(random)
      return empty.random(random)
    }

    // Full alpha-beta Minimax with depth scoring
    if (empty.size == 9) {
      return listOf(0, 2, 4, 6, 8).random(random)
    }

    val mutable = board.toMutableList()
    var bestScore = Int.MIN_VALUE
    val bestMoves = mutableListOf<Int>()

    for (idx in empty) {
      mutable[idx] = botMark
      val score = minimax(
        board = mutable,
        depth = 0,
        isMaximizing = false,
        alpha = Int.MIN_VALUE,
        beta = Int.MAX_VALUE,
        botMark = botMark,
        humanMark = humanMark,
      )
      mutable[idx] = ""
      if (score > bestScore) {
        bestScore = score
        bestMoves.clear()
        bestMoves.add(idx)
      } else if (score == bestScore) {
        bestMoves.add(idx)
      }
    }
    return if (bestMoves.isNotEmpty()) bestMoves.random(random) else empty.first()
  }

  private fun minimax(
    board: MutableList<String>,
    depth: Int,
    isMaximizing: Boolean,
    alpha: Int,
    beta: Int,
    botMark: String,
    humanMark: String,
  ): Int {
    val w = findWinner(board)
    if (w == botMark) return 10 - depth
    if (w == humanMark) return depth - 10
    var hasEmpty = false
    for (cell in board) {
      if (cell.isEmpty()) {
        hasEmpty = true
        break
      }
    }
    if (!hasEmpty) return 0

    var a = alpha
    var b = beta
    if (isMaximizing) {
      var best = Int.MIN_VALUE
      for (i in 0 until 9) {
        if (board[i].isEmpty()) {
          board[i] = botMark
          val s = minimax(board, depth + 1, false, a, b, botMark, humanMark)
          board[i] = ""
          if (s > best) best = s
          if (best > a) a = best
          if (b <= a) break
        }
      }
      return best
    } else {
      var best = Int.MAX_VALUE
      for (i in 0 until 9) {
        if (board[i].isEmpty()) {
          board[i] = humanMark
          val s = minimax(board, depth + 1, true, a, b, botMark, humanMark)
          board[i] = ""
          if (s < best) best = s
          if (best < b) b = best
          if (b <= a) break
        }
      }
      return best
    }
  }
}

enum class SnakeMoveDir {
  UP,
  DOWN,
  LEFT,
  RIGHT,
}

object SnakeTurnQueue {
  fun isOpposite(a: SnakeMoveDir, b: SnakeMoveDir): Boolean =
    (a == SnakeMoveDir.UP && b == SnakeMoveDir.DOWN) ||
      (a == SnakeMoveDir.DOWN && b == SnakeMoveDir.UP) ||
      (a == SnakeMoveDir.LEFT && b == SnakeMoveDir.RIGHT) ||
      (a == SnakeMoveDir.RIGHT && b == SnakeMoveDir.LEFT)

  fun enqueue(
    queue: ArrayDeque<SnakeMoveDir>,
    currentDir: SnakeMoveDir,
    requested: SnakeMoveDir,
  ): Boolean {
    if (queue.size >= 2) return false
    val referenceDir = queue.lastOrNull() ?: currentDir
    if (requested == referenceDir || isOpposite(referenceDir, requested)) return false
    queue.addLast(requested)
    return true
  }
}

object Puzzle15Logic {
  val SOLVED_BOARD: List<Int> = listOf(
    1, 2, 3, 4,
    5, 6, 7, 8,
    9, 10, 11, 12,
    13, 14, 15, 0,
  )

  fun isSolved(board: List<Int>): Boolean = board == SOLVED_BOARD

  fun isSolvable(board: List<Int>): Boolean {
    if (board.size != 16) return false
    var inversions = 0
    for (i in 0 until 15) {
      val a = board[i]
      if (a == 0) continue
      for (j in i + 1 until 16) {
        val b = board[j]
        if (b != 0 && a > b) inversions++
      }
    }
    val blankIdx = board.indexOf(0)
    if (blankIdx < 0) return false
    val blankRowFromBottom = 4 - (blankIdx / 4) // 1..4
    return (blankRowFromBottom % 2 == 0) != (inversions % 2 == 0)
  }

  fun generateSolvableBoard(random: Random = Random.Default): List<Int> {
    while (true) {
      val candidate = (0..15).shuffled(random)
      if (!isSolved(candidate) && isSolvable(candidate)) {
        return candidate
      }
    }
  }

  fun canMove(board: List<Int>, index: Int): Boolean {
    if (index !in 0 until 16) return false
    val blank = board.indexOf(0)
    if (blank < 0 || blank == index) return false
    val r1 = index / 4
    val c1 = index % 4
    val r2 = blank / 4
    val c2 = blank % 4
    return kotlin.math.abs(r1 - r2) + kotlin.math.abs(c1 - c2) == 1
  }

  fun moveTile(board: List<Int>, index: Int): List<Int> {
    if (!canMove(board, index)) return board
    val blank = board.indexOf(0)
    return board.toMutableList().apply {
      this[blank] = this[index]
      this[index] = 0
    }
  }
}

object MemoryMatchLogic {
  private val CARD_SYMBOLS = listOf(
    "🚀", "💎", "⚡", "🔥", "🪩", "🛸", "🎮", "👑",
  )

  data class MemoryCard(
    val id: Int,
    val symbol: String,
    val isFaceUp: Boolean = false,
    val isMatched: Boolean = false,
  )

  fun createDeck(random: Random = Random.Default): List<MemoryCard> {
    val pairs = (CARD_SYMBOLS + CARD_SYMBOLS).shuffled(random)
    return pairs.mapIndexed { idx, sym ->
      MemoryCard(id = idx, symbol = sym)
    }
  }
}
