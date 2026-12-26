package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DecryptedMessage
import com.example.ui.theme.NovaCyan
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.withTimeout

@Immutable
data class ChatAiReplySuggestion(
  val toneLabel: String,
  val text: String,
)

@Immutable
sealed interface ChatAiReplyState {
  data object Hidden : ChatAiReplyState
  data object Loading : ChatAiReplyState
  data class Ready(val suggestions: List<ChatAiReplySuggestion>) : ChatAiReplyState
  data class Error(val message: String) : ChatAiReplyState
}

enum class ChatToneRewriteStyle(val labelRu: String, val instructionRu: String) {
  POLITE("Вежливо", "Сделай текст мягче и вежливее, сохранив смысл."),
  CONCISE("Коротко", "Сократи текст до сути в одном коротком предложении."),
  FRIENDLY("Дружелюбно", "Перепиши текст тепло и по-дружески, как в личной переписке."),
  FORMAL("По делу", "Сделай текст чётким, структурированным и деловым."),
  FIX_GRAMMAR("Без ошибок", "Исправь орфографию, пунктуацию и стиль без изменения смысла."),
}

@Immutable
data class ChatToneRewriteState(
  val isVisible: Boolean = false,
  val isLoading: Boolean = false,
  val activeStyle: ChatToneRewriteStyle? = null,
  val originalDraft: String? = null,
  val errorMessage: String? = null,
)

/**
 * Drafts contextual quick replies from recent decrypted chat messages via Firebase AI Logic.
 * No API keys or mock fallback replies.
 */
object ChatAiReplyService {
  private val replyModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-2.5-flash",
      generationConfig = generationConfig {
        temperature = 0.6f
        maxOutputTokens = 260
      },
    )
  }

  fun buildConversationPrompt(
    messages: List<DecryptedMessage>,
    currentUserId: String,
    chatTitle: String,
  ): String {
    val contextLines = messages
      .filter { it.text.isNotBlank() }
      .takeLast(8)
      .joinToString("\n") { msg ->
        val speaker = if (msg.raw.senderId == currentUserId || msg.raw.authorUid == currentUserId) {
          "Я"
        } else {
          msg.raw.senderName.ifBlank { "Собеседник" }
        }
        val cleanText = msg.text.replace("\n", " ").trim().take(200)
        "$speaker: $cleanText"
      }

    return buildString {
      appendLine("Ты — встроенный помощник Notechat для быстрых ответов в чате.")
      if (chatTitle.isNotBlank()) appendLine("Чат: $chatTitle")
      appendLine("Последние сообщения:")
      appendLine(contextLines.ifBlank { "Сообщений пока нет." })
      appendLine()
      appendLine("Предложи ровно 3 коротких естественных варианта ответа ОТ МОЕГО ИМЕНИ (на языке последних сообщений, обычно русский).")
      appendLine("Формат строго 3 строки, каждая строка: ТОН | ТЕКСТ")
      appendLine("Тона: Дружелюбно, Коротко, По делу.")
      appendLine("Не добавляй нумерацию, кавычки, markdown или лишние пояснения.")
    }
  }

  fun parseSuggestions(rawOutput: String): List<ChatAiReplySuggestion> {
    val defaultTones = listOf("Дружелюбно", "Коротко", "По делу")
    return rawOutput
      .lineSequence()
      .map { it.trim().removePrefix("-").removePrefix("•").removePrefix("*").trim() }
      .map { it.replace(Regex("^\\d+[.)]\\s*"), "").trim() }
      .filter { it.isNotBlank() }
      .mapIndexed { idx, line ->
        val pipeIdx = line.indexOf('|')
        if (pipeIdx > 0 && pipeIdx < line.lastIndex) {
          val tone = line.substring(0, pipeIdx).trim().take(24)
          val text = line.substring(pipeIdx + 1).trim().trim('"', '«', '»')
          ChatAiReplySuggestion(
            toneLabel = tone.ifBlank { defaultTones.getOrElse(idx) { "Ответ" } },
            text = text,
          )
        } else {
          ChatAiReplySuggestion(
            toneLabel = defaultTones.getOrElse(idx) { "Ответ" },
            text = line.trim('"', '«', '»'),
          )
        }
      }
      .filter { it.text.isNotBlank() }
      .take(3)
      .toList()
  }

  suspend fun draftReplies(
    messages: List<DecryptedMessage>,
    currentUserId: String,
    chatTitle: String,
  ): Result<List<ChatAiReplySuggestion>> {
    if (messages.none { it.text.isNotBlank() }) {
      return Result.failure(IllegalStateException("В чате пока нет текстовых сообщений для анализа."))
    }
    return try {
      val prompt = buildConversationPrompt(messages, currentUserId, chatTitle)
      val response = withTimeout(25_000L) {
        replyModel.generateContent(prompt)
      }
      val parsed = parseSuggestions(response.text.orEmpty())
      if (parsed.isEmpty()) {
        Result.failure(IllegalStateException("Не удалось разобрать варианты ответа. Попробуйте ещё раз."))
      } else {
        Result.success(parsed)
      }
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  fun buildVoiceSummaryPrompt(transcript: String): String = buildString {
    appendLine("Кратко суммируй расшифровку голосового сообщения в 1–2 лаконичных предложениях (или 2 коротких пункта) на языке оригинала.")
    appendLine("Без вводных фраз, без markdown и без кавычек.")
    appendLine()
    append(transcript.trim().take(2000))
  }

  suspend fun summarizeVoiceTranscript(transcript: String): Result<String> {
    val clean = transcript.trim()
    if (clean.length < 24) {
      return Result.failure(IllegalStateException("Текст слишком короткий для резюме."))
    }
    return try {
      val response = withTimeout(20_000L) {
        replyModel.generateContent(buildVoiceSummaryPrompt(clean))
      }
      val summary = response.text.orEmpty().trim()
      if (summary.isBlank()) {
        Result.failure(IllegalStateException("Не удалось получить резюме. Попробуйте ещё раз."))
      } else {
        Result.success(summary)
      }
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  fun buildToneRewritePrompt(draftText: String, style: ChatToneRewriteStyle): String = buildString {
    appendLine("Перепиши черновик сообщения для чата.")
    appendLine("Задача: ${style.instructionRu}")
    appendLine("Сохрани исходный язык сообщения. Верни ТОЛЬКО готовый текст сообщения без кавычек, пояснений и markdown.")
    appendLine()
    append(draftText.trim().take(1500))
  }

  suspend fun rewriteDraftTone(draftText: String, style: ChatToneRewriteStyle): Result<String> {
    val clean = draftText.trim()
    if (clean.length < 4) {
      return Result.failure(IllegalStateException("Введите хотя бы несколько слов для перефразирования."))
    }
    return try {
      val response = withTimeout(20_000L) {
        replyModel.generateContent(buildToneRewritePrompt(clean, style))
      }
      val rewritten = response.text.orEmpty().trim().trim('"', '«', '»')
      if (rewritten.isBlank()) {
        Result.failure(IllegalStateException("Не удалось переписать текст. Попробуйте снова."))
      } else {
        Result.success(rewritten)
      }
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}

@Composable
internal fun ChatAiReplySuggestionsBar(
  state: ChatAiReplyState,
  onPickSuggestion: (String) -> Unit,
  onRetry: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (state is ChatAiReplyState.Hidden) return

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(0.5.dp, NovaCyan.copy(alpha = 0.4f)),
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 8.dp, vertical = 4.dp)
      .testTag("ai_reply_suggestions_bar"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Filled.AutoAwesome,
          contentDescription = null,
          tint = NovaCyan,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Быстрые ответы ИИ",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
        )
        if (state is ChatAiReplyState.Ready || state is ChatAiReplyState.Error) {
          IconButton(
            onClick = onRetry,
            modifier = Modifier
              .size(48.dp)
              .testTag("ai_reply_retry_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = "Обновить варианты",
              tint = NovaCyan,
              modifier = Modifier.size(18.dp),
            )
          }
        }
        IconButton(
          onClick = onClose,
          modifier = Modifier
            .size(48.dp)
            .testTag("ai_reply_close_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Закрыть подсказки ИИ",
            modifier = Modifier.size(18.dp),
          )
        }
      }

      when (state) {
        ChatAiReplyState.Hidden -> Unit
        ChatAiReplyState.Loading -> {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(bottom = 6.dp, end = 8.dp),
          ) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = NovaCyan,
            )
            Text(
              text = "Анализирую последние сообщения и готовлю 3 ответа...",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        is ChatAiReplyState.Error -> {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(end = 8.dp),
          ) {
            Text(
              text = state.message,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
              Text("Повторить")
            }
          }
        }
        is ChatAiReplyState.Ready -> {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(end = 8.dp)
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            state.suggestions.forEachIndexed { idx, suggestion ->
              Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                onClick = { onPickSuggestion(suggestion.text) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("ai_reply_chip_$idx"),
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Text(
                    text = suggestion.toneLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = NovaCyan,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = suggestion.text,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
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

@Composable
internal fun ChatToneRewriteBar(
  state: ChatToneRewriteState,
  onSelectStyle: (ChatToneRewriteStyle) -> Unit,
  onUndoOriginal: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (!state.isVisible) return

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(0.5.dp, NovaCyan.copy(alpha = 0.45f)),
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 8.dp, vertical = 4.dp)
      .testTag("ai_tone_rewrite_bar"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Filled.Edit,
          contentDescription = null,
          tint = NovaCyan,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Тон сообщения ИИ",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
        )
        if (!state.originalDraft.isNullOrBlank()) {
          TextButton(
            onClick = onUndoOriginal,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("ai_tone_undo_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Undo,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Вернуть")
          }
        }
        IconButton(
          onClick = onClose,
          modifier = Modifier
            .size(48.dp)
            .testTag("ai_tone_close_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Закрыть панель перефразирования",
            modifier = Modifier.size(18.dp),
          )
        }
      }

      if (state.isLoading) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.padding(bottom = 4.dp, end = 8.dp),
        ) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = NovaCyan,
          )
          Text(
            text = "Меняю стиль: ${state.activeStyle?.labelRu.orEmpty()}...",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else if (!state.errorMessage.isNullOrBlank()) {
        Text(
          text = state.errorMessage,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
          modifier = Modifier.padding(end = 8.dp),
        )
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(end = 8.dp)
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ChatToneRewriteStyle.entries.forEach { style ->
          val isActive = state.activeStyle == style
          Surface(
            color = if (isActive) NovaCyan.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(50),
            border = BorderStroke(
              width = 0.75.dp,
              color = if (isActive) NovaCyan else MaterialTheme.colorScheme.outlineVariant,
            ),
            enabled = !state.isLoading,
            onClick = { onSelectStyle(style) },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("ai_tone_chip_${style.name.lowercase()}"),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
              Text(
                text = style.labelRu,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                color = if (isActive) NovaCyan else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
              )
            }
          }
        }
      }
    }
  }
}
