package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NovaCyan
import kotlin.random.Random
import kotlinx.coroutines.delay

@Immutable
data class MathSprintQuestion(
  val expression: String,
  val correctAnswer: Int,
  val choices: List<Int>,
)

object MathSprintEngine {
  const val ROUND_DURATION_SEC = 30

  fun generateQuestion(level: Int, random: Random = Random.Default): MathSprintQuestion {
    val maxOperand = (10 + level * 5).coerceAtMost(45)
    val op = when (random.nextInt(if (level >= 2) 3 else 2)) {
      0 -> "+"
      1 -> "−"
      else -> "×"
    }
    val (a, b, answer) = when (op) {
      "+" -> {
        val x = random.nextInt(2, maxOperand)
        val y = random.nextInt(2, maxOperand)
        Triple(x, y, x + y)
      }
      "−" -> {
        val x = random.nextInt(6, maxOperand + 6)
        val y = random.nextInt(1, x)
        Triple(x, y, x - y)
      }
      else -> {
        val x = random.nextInt(2, 10)
        val y = random.nextInt(2, 10)
        Triple(x, y, x * y)
      }
    }
    val options = linkedSetOf(answer)
    while (options.size < 4) {
      val delta = random.nextInt(-7, 8).let { if (it == 0) 3 else it }
      val candidate = (answer + delta).coerceAtLeast(0)
      options.add(candidate)
    }
    return MathSprintQuestion(
      expression = "$a $op $b = ?",
      correctAnswer = answer,
      choices = options.toList().shuffled(random),
    )
  }

  fun computePoints(streak: Int): Int = 10 + (streak.coerceAtMost(8) * 3)
}

@Composable
internal fun NovaMathSprintGameCard(
  onScoreUpdate: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  var isRunning by remember { mutableStateOf(false) }
  var isFinished by remember { mutableStateOf(false) }
  var remainingSec by remember { mutableIntStateOf(MathSprintEngine.ROUND_DURATION_SEC) }
  var score by remember { mutableIntStateOf(0) }
  var streak by remember { mutableIntStateOf(0) }
  var solvedCount by remember { mutableIntStateOf(0) }
  var question by remember { mutableStateOf(MathSprintEngine.generateQuestion(level = 1)) }
  var lastFeedback by remember { mutableStateOf<Boolean?>(null) }

  LaunchedEffect(isRunning) {
    if (!isRunning) return@LaunchedEffect
    while (remainingSec > 0) {
      delay(1000L)
      remainingSec--
    }
    isRunning = false
    isFinished = true
    onScoreUpdate(score)
  }

  LaunchedEffect(lastFeedback) {
    if (lastFeedback != null) {
      delay(260L)
      lastFeedback = null
    }
  }

  val cardBorderColor by animateColorAsState(
    targetValue = when (lastFeedback) {
      true -> Color(0xFF10B981)
      false -> MaterialTheme.colorScheme.error
      null -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    },
    animationSpec = tween(160),
    label = "math_sprint_feedback_border",
  )

  fun startRound() {
    score = 0
    streak = 0
    solvedCount = 0
    remainingSec = MathSprintEngine.ROUND_DURATION_SEC
    question = MathSprintEngine.generateQuestion(level = 1)
    isFinished = false
    isRunning = true
    lastFeedback = null
  }

  fun answerChoice(choice: Int) {
    if (!isRunning) return
    if (choice == question.correctAnswer) {
      streak++
      solvedCount++
      score += MathSprintEngine.computePoints(streak)
      lastFeedback = true
      onScoreUpdate(score)
    } else {
      streak = 0
      lastFeedback = false
    }
    val level = (solvedCount / 4) + 1
    question = MathSprintEngine.generateQuestion(level = level)
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(4.dp)
      .testTag("math_sprint_game_card"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      MathStatPill("Время", "${remainingSec}с", modifier = Modifier.weight(1f))
      MathStatPill("Серия", "×$streak", accent = streak >= 3, modifier = Modifier.weight(1f))
      MathStatPill("Решено", "$solvedCount", modifier = Modifier.weight(1f))
      MathStatPill("Очки", "$score", accent = true, modifier = Modifier.weight(1f))
    }

    if (isRunning) {
      LinearProgressIndicator(
        progress = { (remainingSec.toFloat() / MathSprintEngine.ROUND_DURATION_SEC.toFloat()).coerceIn(0f, 1f) },
        color = if (remainingSec <= 6) MaterialTheme.colorScheme.error else NovaCyan,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(RoundedCornerShape(50)),
      )
    }

    Surface(
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      shape = RoundedCornerShape(20.dp),
      border = BorderStroke(1.5.dp, cardBorderColor),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        when {
          !isRunning && !isFinished -> {
            Icon(
              imageVector = Icons.Filled.Bolt,
              contentDescription = null,
              tint = NovaCyan,
              modifier = Modifier.size(34.dp),
            )
            Text(
              text = "30 секунд на максимум примеров!",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
            )
            Text(
              text = "Каждый верный ответ подряд усиливает бонус серии.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
          isFinished -> {
            Text(
              text = "Раунд завершён!",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = NovaCyan,
            )
            Text(
              text = "$score очков • Решено примеров: $solvedCount",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium,
            )
          }
          else -> {
            Text(
              text = question.expression,
              style = MaterialTheme.typography.headlineMedium,
              fontWeight = FontWeight.ExtraBold,
              modifier = Modifier.testTag("math_sprint_expression"),
            )
          }
        }
      }
    }

    if (isRunning) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        for (row in 0..1) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            for (col in 0..1) {
              val idx = row * 2 + col
              val value = question.choices.getOrElse(idx) { 0 }
              Button(
                onClick = { answerChoice(value) },
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primaryContainer,
                  contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 56.dp)
                  .testTag("math_sprint_choice_$idx"),
              ) {
                Text(
                  text = "$value",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }
    } else {
      Button(
        onClick = ::startRound,
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("math_sprint_start_button"),
      ) {
        Icon(
          imageVector = if (isFinished) Icons.Filled.Refresh else Icons.Filled.PlayArrow,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(if (isFinished) "Сыграть снова" else "Старт (30 сек)")
      }
    }
  }
}

@Composable
private fun MathStatPill(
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
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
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
