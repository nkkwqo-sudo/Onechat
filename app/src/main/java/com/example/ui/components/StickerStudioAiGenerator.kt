package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomStickerItem
import com.example.ui.theme.NovaCyan
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

enum class AiStickerStylePreset(val labelRu: String, val promptSuffix: String) {
  KAWAII("Кавайи", "cute kawaii vector sticker illustration, expressive eyes, clean pastel colors"),
  CYBERPUNK("Киберпанк", "cyberpunk neon sticker art, glowing cyan and magenta accents, sharp contrast"),
  ICON_3D("3D-иконка", "glossy 3D rendered sticker icon, soft studio lighting, playful rounded geometry"),
  MEME("Мем-арт", "bold funny cartoon meme reaction sticker, exaggerated expression, crisp ink lines"),
  PIXEL("Пиксель-арт", "retro 16-bit pixel art sticker badge, vibrant palette, crisp edges"),
  ANIME("Аниме", "expressive anime chibi reaction sticker, dynamic shading, vibrant highlights"),
  NEON("Неон", "glowing neon line art sticker on deep dark rounded badge, electric rim light"),
}

@Immutable
sealed interface StickerAiGenState {
  data object Idle : StickerAiGenState
  data class Generating(val prompt: String) : StickerAiGenState
  data class Ready(val bitmap: Bitmap, val label: String, val base64: String) : StickerAiGenState
  data class Error(val message: String) : StickerAiGenState
}

/**
 * Generates custom stickers via Firebase AI Logic (`gemini-nano-banana-2.1`).
 * Never uses API keys or mock fallback bitmaps.
 */
object StickerAiLogicService {
  private val stickerModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-nano-banana-2.1",
      generationConfig = generationConfig {
        responseModalities = listOf(ResponseModality.IMAGE)
      },
    )
  }

  fun composePrompt(
    userPrompt: String,
    style: AiStickerStylePreset,
    whiteStickerOutline: Boolean,
  ): String {
    val outlineClause = if (whiteStickerOutline) {
      "thick clean white die-cut sticker outline, centered subject, isolated composition"
    } else {
      "centered subject, vibrant cohesive square badge composition"
    }
    return "Design a single messenger sticker: ${userPrompt.trim()}. Style: ${style.promptSuffix}. $outlineClause. No watermark, no messy text blocks."
  }

  suspend fun generateStickerBitmap(
    userPrompt: String,
    style: AiStickerStylePreset,
    whiteStickerOutline: Boolean,
  ): Result<Bitmap> = try {
    val fullPrompt = composePrompt(userPrompt, style, whiteStickerOutline)
    val response = withTimeout(60_000L) {
      stickerModel.generateContent(fullPrompt)
    }
    val bitmap = response.candidates
      .firstOrNull()
      ?.content
      ?.parts
      ?.filterIsInstance<ImagePart>()
      ?.firstOrNull()
      ?.image
    if (bitmap != null) {
      Result.success(bitmap)
    } else {
      Result.failure(IllegalStateException("Модель не вернула изображение. Попробуйте уточнить описание стикера."))
    }
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    Result.failure(e)
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StickerStudioAiGeneratorPanel(
  onAddStickerToDraft: (CustomStickerItem) -> Unit,
  onAddStickerToFavorites: (CustomStickerItem) -> Unit,
  onSendBitmapToAnimQueue: (Bitmap, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val scope = rememberCoroutineScope()
  var promptText by remember { mutableStateOf("") }
  var labelText by remember { mutableStateOf("") }
  var selectedStyle by remember { mutableStateOf(AiStickerStylePreset.KAWAII) }
  var whiteOutline by remember { mutableStateOf(true) }
  var genState by remember { mutableStateOf<StickerAiGenState>(StickerAiGenState.Idle) }

  val isBusy = genState is StickerAiGenState.Generating

  fun runGeneration() {
    val cleanPrompt = promptText.trim()
    if (cleanPrompt.isEmpty() || isBusy) return
    val stickerLabel = labelText.trim().ifBlank { cleanPrompt.take(20) }.take(24)
    genState = StickerAiGenState.Generating(cleanPrompt)
    scope.launch {
      val result = StickerAiLogicService.generateStickerBitmap(
        userPrompt = cleanPrompt,
        style = selectedStyle,
        whiteStickerOutline = whiteOutline,
      )
      result.onSuccess { rawBitmap ->
        val encodedPair = withContext(Dispatchers.Default) {
          val maxSide = StickerBatchProcessor.STICKER_RENDER_SIZE
          val scale = minOf(maxSide.toFloat() / rawBitmap.width, maxSide.toFloat() / rawBitmap.height, 1f)
          val scaled = Bitmap.createScaledBitmap(
            rawBitmap,
            (rawBitmap.width * scale).toInt().coerceAtLeast(1),
            (rawBitmap.height * scale).toInt().coerceAtLeast(1),
            true,
          )
          scaled to StickerBatchProcessor.encodeBitmapToStickerBase64(scaled, usePng = true)
        }
        genState = StickerAiGenState.Ready(
          bitmap = encodedPair.first,
          label = stickerLabel,
          base64 = encodedPair.second,
        )
      }.onFailure { err ->
        val rawMsg = err.localizedMessage?.trim().orEmpty()
        val displayMsg = if (rawMsg.isNotBlank()) {
          "Не удалось сгенерировать стикер: $rawMsg"
        } else {
          "Не удалось сгенерировать стикер. Проверьте подключение к сети и попробуйте снова."
        }
        genState = StickerAiGenState.Error(displayMsg)
      }
    }
  }

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
    shape = RoundedCornerShape(16.dp),
    modifier = modifier
      .fillMaxWidth()
      .testTag("sticker_ai_generator_panel"),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Filled.AutoAwesome,
          contentDescription = null,
          tint = NovaCyan,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "AI-генератор стикеров",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Создание уникальных картинок прямо в Sticker Studio",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      OutlinedTextField(
        value = promptText,
        onValueChange = { promptText = it.take(180) },
        label = { Text("Опишите стикер") },
        placeholder = { Text("Например: весёлый кот в наушниках пьёт кофе") },
        maxLines = 2,
        enabled = !isBusy,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("sticker_ai_prompt_input"),
      )

      OutlinedTextField(
        value = labelText,
        onValueChange = { labelText = it.take(24) },
        label = { Text("Подпись (необязательно)") },
        placeholder = { Text("Доброе утро!") },
        singleLine = true,
        enabled = !isBusy,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("sticker_ai_label_input"),
      )

      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(AiStickerStylePreset.entries, key = { it.name }) { style ->
          FilterChip(
            selected = selectedStyle == style,
            onClick = { selectedStyle = style },
            enabled = !isBusy,
            label = { Text(style.labelRu) },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("sticker_ai_style_${style.name}"),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Белая контурная обводка",
          style = MaterialTheme.typography.labelMedium,
        )
        Switch(
          checked = whiteOutline,
          onCheckedChange = { whiteOutline = it },
          enabled = !isBusy,
          modifier = Modifier.testTag("sticker_ai_outline_switch"),
        )
      }

      Button(
        onClick = ::runGeneration,
        enabled = !isBusy && promptText.trim().length >= 3,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("sticker_ai_generate_button"),
      ) {
        if (isBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Генерируем стикер (обычно 15–45 сек)...")
        } else {
          Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Сгенерировать AI-стикер")
        }
      }

      when (val state = genState) {
        is StickerAiGenState.Idle -> {
          Text(
            text = "Введите описание от 3 символов и выберите стиль. Результат можно сразу добавить в набор, в избранное или в GIF-анимацию.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        is StickerAiGenState.Generating -> {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("sticker_ai_loading_card"),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
              Text(
                text = "Рисуем «${state.prompt}»...",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
        is StickerAiGenState.Error -> {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("sticker_ai_error_card"),
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = state.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
              OutlinedButton(
                onClick = ::runGeneration,
                modifier = Modifier.heightIn(min = 48.dp),
              ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Повторить")
              }
            }
          }
        }
        is StickerAiGenState.Ready -> {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("sticker_ai_result_card"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier = Modifier
                .size(156.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(2.dp, NovaCyan, RoundedCornerShape(22.dp)),
              contentAlignment = Alignment.Center,
            ) {
              Image(
                bitmap = state.bitmap.asImageBitmap(),
                contentDescription = state.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            }
            Text(
              text = "Готово: «${state.label}»",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
            )
            val builtItem = remember(state.base64, state.label) {
              CustomStickerItem(
                id = "ai_${System.currentTimeMillis()}",
                label = state.label,
                emoji = "🤖",
                inlineBase64 = state.base64,
              )
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Button(
                onClick = { onAddStickerToDraft(builtItem) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("sticker_ai_add_draft_button"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("В черновик")
              }
              OutlinedButton(
                onClick = { onAddStickerToFavorites(builtItem) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("sticker_ai_add_fav_button"),
              ) {
                Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("В избранное")
              }
              OutlinedButton(
                onClick = { onSendBitmapToAnimQueue(state.bitmap, state.label) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("sticker_ai_send_anim_button"),
              ) {
                Icon(Icons.Filled.MovieCreation, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("В кадр GIF")
              }
            }
            Spacer(modifier = Modifier.height(2.dp))
          }
        }
      }
    }
  }
}
