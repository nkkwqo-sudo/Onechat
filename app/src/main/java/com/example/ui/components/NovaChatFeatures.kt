package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DecryptedMessage
import com.example.data.model.MessageType
import com.example.data.model.NovaAppFont
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.novaBodyFontFamilyFor
import kotlin.random.Random

object NovaChatQuickActions {
  val QUICK_PHRASES: List<String> = listOf(
    "Уже бегу 🏃",
    "Супер! 👍",
    "На связи ⚡",
    "Созвонимся? 📞",
    "Принято ✅",
    "Спасибо ❤️",
  )

  fun rollDiceMessage(random: Random = Random.Default): String {
    val value = random.nextInt(1, 7)
    return "🎲 Бросок кубика: выпало **$value**"
  }

  fun flipCoinMessage(random: Random = Random.Default): String {
    val side = if (random.nextBoolean()) "Орёл" else "Решка"
    return "🪙 Подбросили монетку: **$side**"
  }

  fun randomPercentMessage(random: Random = Random.Default): String {
    val value = random.nextInt(1, 101)
    return "🎯 Случайное число (1–100): **$value**"
  }

  val ICEBREAKER_QUESTIONS: List<String> = listOf(
    "Если бы можно было телепортироваться прямо сейчас — куда бы отправились?",
    "Какой фильм или сериал ты можешь пересматривать бесконечно?",
    "Что самое приятное случилось у тебя на этой неделе?",
    "Кофе, чай или что-то ещё? Идеальное утро для тебя?",
    "Какой навык мечтаешь освоить в этом году?",
    "Если бы завтра был полностью свободный день без дел — чем бы занялся?",
  )

  val MAGIC_BALL_ANSWERS: List<String> = listOf(
    "Бесспорно! ✨",
    "Определённо да",
    "Скорее всего — да",
    "Спроси чуть позже",
    "Пока не ясно, попробуй ещё",
    "Лучше не загадывать",
    "Даже не думай",
    "Шансы невысоки",
  )

  val RPS_MOVES: List<String> = listOf("Камень ✊", "Ножницы ✌️", "Бумага ✋")

  fun randomIcebreakerMessage(random: Random = Random.Default): String {
    val q = ICEBREAKER_QUESTIONS[random.nextInt(ICEBREAKER_QUESTIONS.size)]
    return "❓ Вопрос дня: $q"
  }

  fun magicEightBallMessage(random: Random = Random.Default): String {
    val ans = MAGIC_BALL_ANSWERS[random.nextInt(MAGIC_BALL_ANSWERS.size)]
    return "🔮 Шар-8 отвечает: **$ans**"
  }

  fun rpsThrowMessage(random: Random = Random.Default): String {
    val move = RPS_MOVES[random.nextInt(RPS_MOVES.size)]
    return "🎮 Мой ход в КНБ: **$move**"
  }
}

data class ChatRoomAnalytics(
  val totalMessages: Int,
  val myMessages: Int,
  val peerMessages: Int,
  val voiceMessages: Int,
  val totalVoiceDurationSec: Long,
  val mediaCount: Int,
  val pollsCount: Int,
  val linksCount: Int,
  val topEmojis: List<Pair<String, Int>>,
  val topAuthorName: String,
  val secretTimerMessages: Int = 0,
) {
  companion object {
    fun compute(
      messages: List<DecryptedMessage>,
      currentUserId: String,
    ): ChatRoomAnalytics {
      var mine = 0
      var voices = 0
      var voiceDurationMs = 0L
      var media = 0
      var polls = 0
      val reactionFreq = LinkedHashMap<String, Int>()
      val authorFreq = LinkedHashMap<String, Int>()

      messages.forEach { item ->
        val raw = item.raw
        if (raw.senderId == currentUserId) mine++
        val senderLabel = raw.senderName.ifBlank { raw.senderId.take(8) }
        if (senderLabel.isNotBlank()) {
          authorFreq[senderLabel] = (authorFreq[senderLabel] ?: 0) + 1
        }
        when (MessageType.fromRaw(raw.messageType)) {
          MessageType.VOICE -> {
            voices++
            voiceDurationMs += raw.mediaDurationMs.coerceAtLeast(0L)
          }
          MessageType.IMAGE, MessageType.VIDEO, MessageType.VIDEO_NOTE, MessageType.FILE -> media++
          MessageType.POLL -> polls++
          else -> Unit
        }
        raw.reactions.forEach { (emoji, uids) ->
          if (uids.isNotEmpty()) {
            reactionFreq[emoji] = (reactionFreq[emoji] ?: 0) + uids.size
          }
        }
      }

      val linksCount = extractSharedLinks(messages).size
      val topEmojis = reactionFreq.entries
        .sortedByDescending { it.value }
        .take(5)
        .map { it.key to it.value }
      val topAuthor = authorFreq.entries.maxByOrNull { it.value }?.key.orEmpty()

      val secretTimers = messages.count { it.raw.selfDestructSec > 0 }

      return ChatRoomAnalytics(
        totalMessages = messages.size,
        myMessages = mine,
        peerMessages = (messages.size - mine).coerceAtLeast(0),
        voiceMessages = voices,
        totalVoiceDurationSec = (voiceDurationMs / 1000L).coerceAtLeast(0L),
        mediaCount = media,
        pollsCount = polls,
        linksCount = linksCount,
        topEmojis = topEmojis,
        topAuthorName = topAuthor,
        secretTimerMessages = secretTimers,
      )
    }
  }
}

@Composable
fun ChatQuickToolsStrip(
  onWrapFormat: (prefix: String, suffix: String, placeholder: String) -> Unit,
  onInsertQuickPhrase: (String) -> Unit,
  onSendQuickActionMessage: (String) -> Unit,
  currentAppFont: NovaAppFont = NovaAppFont.DEFAULT,
  onSelectAppFont: ((NovaAppFont) -> Unit)? = null,
  onOpenPollTemplates: (() -> Unit)? = null,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showFontRow by remember { mutableStateOf(false) }
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape = RoundedCornerShape(18.dp),
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 10.dp, vertical = 4.dp)
      .testTag("chat_quick_tools_strip"),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = null,
            tint = NovaCyan,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Markdown, шрифты и быстрые действия",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
          )
        }
        TextButton(
          onClick = onClose,
          modifier = Modifier.testTag("close_quick_tools_button"),
        ) {
          Text("Скрыть", style = MaterialTheme.typography.labelSmall)
        }
      }

      // Formatting, Font Toggle & Randomizer row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        FilterChip(
          selected = false,
          onClick = { onWrapFormat("**", "**", "жирный") },
          leadingIcon = { Icon(Icons.Filled.FormatBold, contentDescription = null, modifier = Modifier.size(15.dp)) },
          label = { Text("Жирный") },
          modifier = Modifier.testTag("format_bold_chip"),
        )
        FilterChip(
          selected = false,
          onClick = { onWrapFormat("_", "_", "курсив") },
          leadingIcon = { Icon(Icons.Filled.FormatItalic, contentDescription = null, modifier = Modifier.size(15.dp)) },
          label = { Text("Курсив") },
          modifier = Modifier.testTag("format_italic_chip"),
        )
        FilterChip(
          selected = false,
          onClick = { onWrapFormat("~~", "~~", "зачёркнутый") },
          leadingIcon = { Icon(Icons.Filled.FormatStrikethrough, contentDescription = null, modifier = Modifier.size(15.dp)) },
          label = { Text("Зачёрк.") },
          modifier = Modifier.testTag("format_strike_chip"),
        )
        FilterChip(
          selected = false,
          onClick = { onWrapFormat("`", "`", "код") },
          leadingIcon = { Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(15.dp)) },
          label = { Text("Код") },
          modifier = Modifier.testTag("format_code_chip"),
        )
        FilterChip(
          selected = false,
          onClick = { onWrapFormat("||", "||", "секрет") },
          leadingIcon = { Icon(Icons.Filled.VisibilityOff, contentDescription = null, modifier = Modifier.size(15.dp)) },
          label = { Text("Спойлер") },
          modifier = Modifier.testTag("format_spoiler_chip"),
        )
        if (onSelectAppFont != null) {
          FilterChip(
            selected = showFontRow,
            onClick = { showFontRow = !showFontRow },
            leadingIcon = { Icon(Icons.Filled.TextFields, contentDescription = null, modifier = Modifier.size(15.dp)) },
            label = { Text("Шрифт: ${currentAppFont.labelRu}") },
            modifier = Modifier.testTag("toggle_quick_font_chip"),
          )
        }
        AssistChip(
          onClick = { onSendQuickActionMessage(NovaChatQuickActions.rollDiceMessage()) },
          label = { Text("🎲 Кубик") },
          modifier = Modifier.testTag("quick_action_dice_chip"),
        )
        AssistChip(
          onClick = { onSendQuickActionMessage(NovaChatQuickActions.flipCoinMessage()) },
          label = { Text("🪙 Монетка") },
          modifier = Modifier.testTag("quick_action_coin_chip"),
        )
        AssistChip(
          onClick = { onSendQuickActionMessage(NovaChatQuickActions.randomPercentMessage()) },
          label = { Text("🎯 1–100") },
          modifier = Modifier.testTag("quick_action_rand100_chip"),
        )
        AssistChip(
          onClick = { onSendQuickActionMessage(NovaChatQuickActions.randomIcebreakerMessage()) },
          label = { Text("❓ Вопрос") },
          modifier = Modifier.testTag("quick_action_icebreaker_chip"),
        )
        AssistChip(
          onClick = { onSendQuickActionMessage(NovaChatQuickActions.magicEightBallMessage()) },
          label = { Text("🔮 Шар-8") },
          modifier = Modifier.testTag("quick_action_magic8_chip"),
        )
        AssistChip(
          onClick = { onSendQuickActionMessage(NovaChatQuickActions.rpsThrowMessage()) },
          label = { Text("✊ КНБ") },
          modifier = Modifier.testTag("quick_action_rps_chip"),
        )
        if (onOpenPollTemplates != null) {
          AssistChip(
            onClick = onOpenPollTemplates,
            label = { Text("📊 Опросы") },
            modifier = Modifier.testTag("quick_action_poll_templates_chip"),
          )
        }
      }

      if (showFontRow && onSelectAppFont != null) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          NovaAppFont.entries.forEach { fontOption ->
            val selected = currentAppFont == fontOption
            FilterChip(
              selected = selected,
              onClick = { onSelectAppFont(fontOption) },
              label = {
                Text(
                  text = fontOption.labelRu,
                  fontFamily = novaBodyFontFamilyFor(fontOption),
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                )
              },
              modifier = Modifier.testTag("quick_font_${fontOption.name}"),
            )
          }
        }
      }

      // Quick phrases row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        NovaChatQuickActions.QUICK_PHRASES.forEachIndexed { idx, phrase ->
          AssistChip(
            onClick = { onInsertQuickPhrase(phrase) },
            label = { Text(phrase) },
            modifier = Modifier.testTag("quick_phrase_chip_$idx"),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatAnalyticsDialog(
  chatTitle: String,
  analytics: ChatRoomAnalytics,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(Icons.Filled.Analytics, contentDescription = null, tint = NovaCyan) },
    title = { Text("Статистика чата") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = chatTitle,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = NovaCyan,
        )
        HorizontalDivider()
        Text("Всего сообщений: ${analytics.totalMessages}", style = MaterialTheme.typography.bodyMedium)
        Text(
          text = "От вас: ${analytics.myMessages} • От собеседников: ${analytics.peerMessages}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "Медиафайлы: ${analytics.mediaCount} • Ссылки: ${analytics.linksCount} • Опросы: ${analytics.pollsCount}",
          style = MaterialTheme.typography.bodySmall,
        )
        Text(
          text = "Голосовые: ${analytics.voiceMessages} (${analytics.totalVoiceDurationSec} сек.)",
          style = MaterialTheme.typography.bodySmall,
        )
        if (analytics.secretTimerMessages > 0) {
          Text(
            text = "🔥 Таймерных сообщений: ${analytics.secretTimerMessages}",
            style = MaterialTheme.typography.bodySmall,
            color = NovaCyan,
            fontWeight = FontWeight.Medium,
          )
        }
        if (analytics.topAuthorName.isNotBlank()) {
          Text(
            text = "Самый активный участник: ${analytics.topAuthorName}",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
          )
        }
        if (analytics.topEmojis.isNotEmpty()) {
          Spacer(modifier = Modifier.height(2.dp))
          Text("Топ реакций:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            analytics.topEmojis.forEach { (emoji, count) ->
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(50),
              ) {
                Text(
                  text = "$emoji ×$count",
                  style = MaterialTheme.typography.labelMedium,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.testTag("close_chat_analytics_button")) {
        Text("Закрыть")
      }
    },
  )
}
