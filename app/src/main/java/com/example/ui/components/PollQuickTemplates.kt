package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatType
import com.example.ui.theme.NovaCyan
import org.json.JSONArray
import org.json.JSONObject

enum class PollTemplateScope(val labelRu: String) {
  ALL("Все"),
  GROUP("Группы"),
  CHANNEL("Каналы"),
  CUSTOM("Мои"),
}

val GroupPollQuickTemplates: List<PollQuickTemplate> = listOf(
  PollQuickTemplate(
    id = "meeting",
    labelRu = "Встреча",
    question = "Когда удобнее встретиться?",
    options = listOf("Сегодня вечером", "Завтра днём", "На выходных", "Онлайн в звонке"),
    allowMultiple = true,
    scope = PollTemplateScope.GROUP,
  ),
  PollQuickTemplate(
    id = "group_checkin",
    labelRu = "Сбор",
    question = "Кто пойдёт на встречу?",
    options = listOf("Точно буду", "Постараюсь", "Опоздаю", "Не смогу"),
    scope = PollTemplateScope.GROUP,
  ),
  PollQuickTemplate(
    id = "food",
    labelRu = "Еда",
    question = "Что закажем поесть?",
    options = listOf("Пицца", "Суши / роллы", "Бургеры", "Домашняя кухня"),
    allowMultiple = true,
    scope = PollTemplateScope.GROUP,
  ),
  PollQuickTemplate(
    id = "group_split",
    labelRu = "Бюджет",
    question = "Как разделим общие расходы?",
    options = listOf("Поровну на всех", "Каждый за себя", "Скинемся позже", "Нужно обсудить"),
    scope = PollTemplateScope.GROUP,
  ),
  PollQuickTemplate(
    id = "group_weekend",
    labelRu = "Выходные",
    question = "Что делаем на выходных?",
    options = listOf("Кино или сериал", "Прогулка в городе", "Игры онлайн", "Поездка за город"),
    allowMultiple = true,
    scope = PollTemplateScope.GROUP,
  ),
  PollQuickTemplate(
    id = "group_retro",
    labelRu = "Ретро",
    question = "Что улучшить в работе группы?",
    options = listOf("Сроки и задачи", "Частота созвонов", "Коммуникация", "Всё отлично!"),
    allowMultiple = true,
    isAnonymous = true,
    scope = PollTemplateScope.GROUP,
  ),
  PollQuickTemplate(
    id = "movie",
    labelRu = "Кино",
    question = "Какой жанр посмотрим?",
    options = listOf("Комедия", "Фантастика", "Триллер", "Документалка"),
    scope = PollTemplateScope.GROUP,
  ),
  PollQuickTemplate(
    id = "yes_no",
    labelRu = "Да / Нет",
    question = "Поддерживаете идею?",
    options = listOf("Да, за!", "Нет", "Нужно обсудить"),
    scope = PollTemplateScope.ALL,
  ),
)

val ChannelPollQuickTemplates: List<PollQuickTemplate> = listOf(
  PollQuickTemplate(
    id = "ch_content",
    labelRu = "Формат",
    question = "Какой формат постов хотите видеть чаще?",
    options = listOf("Короткие разборы", "Пошаговые гайды", "Новости и тренды", "Подборки и советы"),
    allowMultiple = true,
    scope = PollTemplateScope.CHANNEL,
  ),
  PollQuickTemplate(
    id = "ch_topic",
    labelRu = "Тема поста",
    question = "О чём написать следующий пост?",
    options = listOf("Кейс из практики", "Инструменты", "Частые ошибки", "Ответы на вопросы"),
    scope = PollTemplateScope.CHANNEL,
  ),
  PollQuickTemplate(
    id = "ch_stream",
    labelRu = "Эфир",
    question = "Когда удобнее провести прямой эфир?",
    options = listOf("Будни вечером", "Суббота днём", "Воскресенье вечером", "Лучше в записи"),
    scope = PollTemplateScope.CHANNEL,
  ),
  PollQuickTemplate(
    id = "ch_rating",
    labelRu = "Оценка поста",
    question = "Как вам сегодняшний выпуск?",
    options = listOf("🔥 Топ!", "👍 Полезно", "😐 Нормально", "👎 Нужно лучше"),
    isAnonymous = true,
    scope = PollTemplateScope.CHANNEL,
  ),
  PollQuickTemplate(
    id = "ch_quiz",
    labelRu = "Викторина",
    question = "Сколько планет в Солнечной системе?",
    options = listOf("7", "8", "9", "10"),
    scope = PollTemplateScope.CHANNEL,
    quizCorrectIndex = 1,
    quizExplanation = "После переклассификации Плутона в 2006 году планет восемь.",
  ),
  PollQuickTemplate(
    id = "rating",
    labelRu = "Оценка 1–5",
    question = "Как оцениваете результат?",
    options = listOf("5 — Отлично", "4 — Хорошо", "3 — Нормально", "2 — Слабо", "1 — Плохо"),
    isAnonymous = true,
    scope = PollTemplateScope.ALL,
  ),
  PollQuickTemplate(
    id = "yes_no",
    labelRu = "Да / Нет",
    question = "Поддерживаете идею?",
    options = listOf("Да, за!", "Нет", "Нужно обсудить"),
    scope = PollTemplateScope.ALL,
  ),
)

fun defaultPollTemplateScopeFor(chatType: ChatType): PollTemplateScope = when (chatType) {
  ChatType.GROUP -> PollTemplateScope.GROUP
  ChatType.CHANNEL -> PollTemplateScope.CHANNEL
  else -> PollTemplateScope.ALL
}

fun pollTemplatesForScope(
  scope: PollTemplateScope,
  customTemplates: List<PollQuickTemplate> = emptyList(),
): List<PollQuickTemplate> = when (scope) {
  PollTemplateScope.GROUP -> {
    customTemplates.filter { it.scope == PollTemplateScope.GROUP || it.scope == PollTemplateScope.ALL } +
      GroupPollQuickTemplates
  }
  PollTemplateScope.CHANNEL -> {
    customTemplates.filter { it.scope == PollTemplateScope.CHANNEL || it.scope == PollTemplateScope.ALL } +
      ChannelPollQuickTemplates
  }
  PollTemplateScope.CUSTOM -> customTemplates
  PollTemplateScope.ALL -> {
    val merged = linkedMapOf<String, PollQuickTemplate>()
    customTemplates.forEach { merged[it.id] = it }
    DefaultPollQuickTemplates.forEach { merged.putIfAbsent(it.id, it) }
    GroupPollQuickTemplates.forEach { merged.putIfAbsent(it.id, it) }
    ChannelPollQuickTemplates.forEach { merged.putIfAbsent(it.id, it) }
    merged.values.toList()
  }
}

object PollQuickTemplateStore {
  private const val PREFS_NAME = "nova_poll_quick_templates"
  private const val KEY_CUSTOM = "custom_templates_json"
  private const val MAX_CUSTOM_TEMPLATES = 20

  fun loadCustomTemplates(context: Context): List<PollQuickTemplate> {
    val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_CUSTOM, null)
      .orEmpty()
    return decodeTemplates(raw)
  }

  fun saveCustomTemplate(context: Context, template: PollQuickTemplate): List<PollQuickTemplate> {
    val normalized = template.copy(
      id = template.id.ifBlank { "custom_${System.currentTimeMillis()}" },
      isCustom = true,
    )
    val updated = (listOf(normalized) + loadCustomTemplates(context).filterNot { it.id == normalized.id })
      .take(MAX_CUSTOM_TEMPLATES)
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_CUSTOM, encodeTemplates(updated))
      .apply()
    return updated
  }

  fun deleteCustomTemplate(context: Context, id: String): List<PollQuickTemplate> {
    val updated = loadCustomTemplates(context).filterNot { it.id == id }
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_CUSTOM, encodeTemplates(updated))
      .apply()
    return updated
  }

  fun encodeTemplates(templates: List<PollQuickTemplate>): String {
    val arr = JSONArray()
    templates.forEach { tpl ->
      val obj = JSONObject()
        .put("id", tpl.id)
        .put("labelRu", tpl.labelRu)
        .put("question", tpl.question)
        .put("options", JSONArray(tpl.options))
        .put("allowMultiple", tpl.allowMultiple)
        .put("isAnonymous", tpl.isAnonymous)
        .put("scope", tpl.scope.name)
        .put("quizCorrectIndex", tpl.quizCorrectIndex)
        .put("quizExplanation", tpl.quizExplanation)
        .put("isCustom", true)
      arr.put(obj)
    }
    return arr.toString()
  }

  fun decodeTemplates(rawJson: String): List<PollQuickTemplate> {
    if (rawJson.isBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(rawJson)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val question = obj.optString("question").trim()
          val optsArr = obj.optJSONArray("options") ?: continue
          val opts = buildList {
            for (j in 0 until optsArr.length()) {
              val value = optsArr.optString(j).trim()
              if (value.isNotEmpty()) add(value)
            }
          }
          if (question.isEmpty() || opts.size < 2) continue
          val scopeName = obj.optString("scope", PollTemplateScope.ALL.name)
          val scope = PollTemplateScope.entries.firstOrNull { it.name == scopeName } ?: PollTemplateScope.ALL
          add(
            PollQuickTemplate(
              id = obj.optString("id").ifBlank { "custom_$i" },
              labelRu = obj.optString("labelRu").ifBlank { question.take(18) },
              question = question,
              options = opts.take(10),
              allowMultiple = obj.optBoolean("allowMultiple", false),
              isAnonymous = obj.optBoolean("isAnonymous", false),
              scope = scope,
              quizCorrectIndex = obj.optInt("quizCorrectIndex", -1),
              quizExplanation = obj.optString("quizExplanation", ""),
              isCustom = true,
            ),
          )
        }
      }
    }.getOrDefault(emptyList())
  }
}

@Composable
fun PollQuickTemplateInlineBar(
  chatType: ChatType,
  customTemplates: List<PollQuickTemplate>,
  onPickTemplate: (PollQuickTemplate) -> Unit,
  onOpenAllTemplates: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scope = remember(chatType) { defaultPollTemplateScopeFor(chatType) }
  val templates = remember(scope, customTemplates) {
    pollTemplatesForScope(scope, customTemplates).take(6)
  }

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 10.dp, vertical = 4.dp)
      .testTag("in_chat_poll_templates_bar"),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = if (chatType == ChatType.CHANNEL) Icons.Filled.Campaign else Icons.Filled.Groups,
            contentDescription = null,
            tint = NovaCyan,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = if (chatType == ChatType.CHANNEL) "Быстрые опросы канала" else "Быстрые опросы группы",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
          )
        }
        TextButton(
          onClick = onOpenAllTemplates,
          modifier = Modifier.testTag("open_all_poll_templates_button"),
        ) {
          Text("Все шаблоны", style = MaterialTheme.typography.labelSmall)
        }
      }
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        templates.forEach { tpl ->
          FilterChip(
            selected = false,
            onClick = { onPickTemplate(tpl) },
            leadingIcon = {
              Icon(
                imageVector = if (tpl.quizCorrectIndex >= 0) Icons.Filled.Quiz else Icons.Filled.Poll,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            label = { Text(tpl.labelRu, maxLines = 1) },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("inline_poll_template_${tpl.id}"),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PollQuickTemplatesSheetContent(
  chatType: ChatType,
  customTemplates: List<PollQuickTemplate>,
  onInstantPublish: (PollQuickTemplate) -> Unit,
  onEditInDialog: (PollQuickTemplate) -> Unit,
  onCreateBlankPoll: () -> Unit,
  onDeleteCustomTemplate: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedScope by remember(chatType) { mutableStateOf(defaultPollTemplateScopeFor(chatType)) }
  val availableScopes = remember(customTemplates) {
    if (customTemplates.isNotEmpty()) {
      listOf(PollTemplateScope.GROUP, PollTemplateScope.CHANNEL, PollTemplateScope.CUSTOM, PollTemplateScope.ALL)
    } else {
      listOf(PollTemplateScope.GROUP, PollTemplateScope.CHANNEL, PollTemplateScope.ALL)
    }
  }
  val templates = remember(selectedScope, customTemplates) {
    pollTemplatesForScope(selectedScope, customTemplates)
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .imePadding()
      .navigationBarsPadding()
      .padding(horizontal = 16.dp, vertical = 8.dp)
      .testTag("poll_templates_sheet"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Шаблоны опросов",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = if (chatType == ChatType.CHANNEL) {
            "Готовые опросы для подписчиков канала — отправьте сразу или отредактируйте"
          } else {
            "Готовые опросы для группы — для встреч, решений и обратной связи"
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      OutlinedButton(
        onClick = {
          onDismiss()
          onCreateBlankPoll()
        },
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("poll_sheet_blank_button"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Свой")
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      availableScopes.forEach { scope ->
        FilterChip(
          selected = selectedScope == scope,
          onClick = { selectedScope = scope },
          label = { Text(scope.labelRu) },
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("poll_sheet_scope_${scope.name}"),
        )
      }
    }

    if (templates.isEmpty()) {
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Poll,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(28.dp),
          )
          Text(
            text = "Пока нет сохранённых шаблонов",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "Создайте опрос и нажмите «Сохранить шаблон», чтобы быстро повторять его.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 420.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(templates, key = { "${it.scope.name}_${it.id}" }) { tpl ->
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("poll_sheet_card_${tpl.id}"),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = if (tpl.quizCorrectIndex >= 0) Icons.Filled.Quiz else Icons.Filled.Poll,
                    contentDescription = null,
                    tint = NovaCyan,
                    modifier = Modifier.size(20.dp),
                  )
                  Text(
                    text = tpl.labelRu,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                if (tpl.isCustom) {
                  IconButton(
                    onClick = { onDeleteCustomTemplate(tpl.id) },
                    modifier = Modifier.testTag("poll_sheet_delete_${tpl.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.DeleteOutline,
                      contentDescription = "Удалить шаблон",
                      tint = MaterialTheme.colorScheme.error,
                    )
                  }
                }
              }

              Text(
                text = tpl.question,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                tpl.options.take(4).forEach { opt ->
                  Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text(
                      text = opt,
                      style = MaterialTheme.typography.labelSmall,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }
                if (tpl.options.size > 4) {
                  Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text(
                      text = "+${tpl.options.size - 4}",
                      style = MaterialTheme.typography.labelSmall,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  if (tpl.isAnonymous) {
                    PollMetaTag(text = "Анонимно", icon = Icons.Filled.VisibilityOff)
                  }
                  if (tpl.allowMultiple) {
                    PollMetaTag(text = "Мультивыбор")
                  }
                  if (tpl.quizCorrectIndex >= 0) {
                    PollMetaTag(text = "Викторина", icon = Icons.Filled.Quiz)
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = { onEditInDialog(tpl) },
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("poll_sheet_edit_${tpl.id}"),
                ) {
                  Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Изменить", maxLines = 1)
                }
                Button(
                  onClick = { onInstantPublish(tpl) },
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("poll_sheet_send_${tpl.id}"),
                ) {
                  Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Отправить", maxLines = 1)
                }
              }
            }
          }
        }
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
  }
}

@Composable
private fun PollMetaTag(
  text: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
  Surface(
    color = NovaCyan.copy(alpha = 0.14f),
    shape = RoundedCornerShape(8.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = NovaCyan,
          modifier = Modifier.size(12.dp),
        )
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = NovaCyan,
        fontWeight = FontWeight.Medium,
      )
    }
  }
}
