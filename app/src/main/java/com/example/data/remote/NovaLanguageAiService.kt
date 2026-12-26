package com.example.data.remote

import com.example.data.model.NovaAppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout

data class VoiceTranscriptionResult(
  val text: String,
  val detectedLanguage: String? = null,
)

/**
 * Built-in incoming message translation and multimodal voice message transcription
 * powered by Firebase AI Logic (`gemini-4-hydrogen` with automatic failover to
 * `gemini-3.5-flash-lite`), requiring no API keys on the client.
 */
object NovaLanguageAiService {
  private val primaryModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-4-hydrogen",
      generationConfig = generationConfig {
        temperature = 0.2f
        thinkingConfig = thinkingConfig {
          thinkingLevel = ThinkingLevel.LOW
        }
      },
    )
  }

  private val fallbackModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.5-flash-lite",
      generationConfig = generationConfig {
        temperature = 0.2f
        thinkingConfig = thinkingConfig {
          thinkingLevel = ThinkingLevel.MINIMAL
        }
      },
    )
  }

  fun buildTranslationPrompt(
    sourceText: String,
    targetLanguage: NovaAppLanguage,
  ): String = buildString {
    appendLine("You are an expert messenger translator.")
    appendLine("Translate the following incoming chat message naturally and accurately into ${targetLanguage.aiLanguageName} (${targetLanguage.nativeName}).")
    appendLine("Rules:")
    appendLine("- Preserve meaning, tone, line breaks, markdown formatting, emojis, @mentions, numbers, and URLs.")
    appendLine("- If the message is already written in ${targetLanguage.aiLanguageName}, polish nothing and return it naturally in ${targetLanguage.aiLanguageName}.")
    appendLine("- Return ONLY the translated message text without quotes, labels, or explanations.")
    appendLine()
    append(sourceText.trim().take(3500))
  }

  fun cleanTranslatedOutput(rawOutput: String): String =
    rawOutput
      .trim()
      .removePrefix("```")
      .removeSuffix("```")
      .trim()
      .trim('"', '«', '»')

  fun buildVoiceTranscriptionPrompt(targetLanguage: NovaAppLanguage): String = buildString {
    appendLine("You are an accurate speech-to-text transcriber and translator for voice messages.")
    appendLine("Listen carefully to the attached audio clip.")
    appendLine("Tasks:")
    appendLine("1. Transcribe all spoken words accurately with proper punctuation, capitalization, and natural sentences.")
    appendLine("2. Identify the main language spoken in the audio.")
    appendLine("3. Produce the final transcript written in ${targetLanguage.aiLanguageName} (${targetLanguage.nativeName}):")
    appendLine("   - If the speaker speaks ${targetLanguage.aiLanguageName}, output the clean verbatim transcript in ${targetLanguage.aiLanguageName}.")
    appendLine("   - If the speaker speaks a different language, accurately translate the transcript into natural ${targetLanguage.aiLanguageName}.")
    appendLine("4. If there is no intelligible human speech (only silence or noise), respond with exactly: NO_SPEECH")
    appendLine()
    appendLine("Format your response strictly as:")
    appendLine("DETECTED_LANG: <short English or Russian name of spoken language>")
    appendLine("TEXT: <final punctuated transcript in ${targetLanguage.aiLanguageName}>")
  }

  fun parseVoiceTranscriptionResponse(
    rawOutput: String,
    targetLanguage: NovaAppLanguage,
  ): Result<VoiceTranscriptionResult> {
    val trimmed = rawOutput.trim()
    if (trimmed.isBlank()) {
      return Result.failure(IllegalStateException("Не удалось распознать речь в голосовом сообщении"))
    }
    if (trimmed.equals("NO_SPEECH", ignoreCase = true) || trimmed.contains("TEXT: NO_SPEECH", ignoreCase = true)) {
      return Result.failure(IllegalStateException("Речь в голосовом сообщении не распознана"))
    }

    var detectedLang: String? = null
    val textLines = mutableListOf<String>()
    var inTextBlock = false

    for (line in trimmed.lineSequence()) {
      val clean = line.trim()
      when {
        clean.startsWith("DETECTED_LANG:", ignoreCase = true) -> {
          detectedLang = clean.substringAfter(':').trim().takeIf { it.isNotBlank() }
          inTextBlock = false
        }
        clean.startsWith("TEXT:", ignoreCase = true) -> {
          val after = clean.substringAfter(':').trim()
          if (after.isNotBlank()) textLines.add(after)
          inTextBlock = true
        }
        inTextBlock -> {
          textLines.add(line)
        }
        else -> {
          // Collect unstructured output in case the model answered directly
          textLines.add(line)
        }
      }
    }

    val resolvedText = textLines.joinToString("\n").trim().trim('"', '«', '»')
    if (resolvedText.isBlank() || resolvedText.equals("NO_SPEECH", ignoreCase = true)) {
      return Result.failure(IllegalStateException("Речь в голосовом сообщении не распознана"))
    }

    val normalizedDetected = detectedLang?.takeUnless { lang ->
      lang.equals(targetLanguage.aiLanguageName, ignoreCase = true) ||
        lang.equals(targetLanguage.nativeName, ignoreCase = true) ||
        lang.equals(targetLanguage.labelRu, ignoreCase = true) ||
        lang.equals(targetLanguage.code, ignoreCase = true)
    }

    return Result.success(
      VoiceTranscriptionResult(
        text = resolvedText,
        detectedLanguage = normalizedDetected,
      ),
    )
  }

  fun normalizeAudioMimeType(rawMimeType: String?): String {
    val clean = rawMimeType?.trim()?.lowercase().orEmpty()
    return when {
      clean.isBlank() -> "audio/mp4"
      clean == "audio/m4a" || clean == "audio/x-m4a" -> "audio/mp4"
      clean.startsWith("audio/") -> clean
      else -> "audio/mp4"
    }
  }

  suspend fun translateMessage(
    sourceText: String,
    targetLanguage: NovaAppLanguage,
  ): Result<String> {
    val cleanInput = sourceText.trim()
    if (cleanInput.isBlank()) {
      return Result.failure(IllegalArgumentException("Пустое сообщение нельзя перевести"))
    }
    val prompt = buildTranslationPrompt(cleanInput, targetLanguage)
    return runWithModelFailover(timeoutMs = 20_000L) { model ->
      val response = model.generateContent(prompt)
      val translated = cleanTranslatedOutput(response.text.orEmpty())
      if (translated.isBlank()) {
        Result.failure(IllegalStateException("Не удалось перевести сообщение"))
      } else {
        Result.success(translated)
      }
    }
  }

  suspend fun transcribeVoiceAudio(
    audioBytes: ByteArray,
    targetLanguage: NovaAppLanguage,
    rawMimeType: String? = "audio/mp4",
  ): Result<VoiceTranscriptionResult> {
    if (audioBytes.isEmpty()) {
      return Result.failure(IllegalArgumentException("Аудиофайл пуст"))
    }
    val mimeType = normalizeAudioMimeType(rawMimeType)
    val prompt = buildVoiceTranscriptionPrompt(targetLanguage)
    val multimodalContent = content {
      inlineData(audioBytes, mimeType)
      text(prompt)
    }
    return runWithModelFailover(timeoutMs = 35_000L) { model ->
      val response = model.generateContent(multimodalContent)
      parseVoiceTranscriptionResponse(response.text.orEmpty(), targetLanguage)
    }
  }

  private suspend fun <T> runWithModelFailover(
    timeoutMs: Long,
    block: suspend (com.google.firebase.ai.GenerativeModel) -> Result<T>,
  ): Result<T> {
    val primaryAttempt = try {
      withTimeout(timeoutMs) { block(primaryModel) }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
    if (primaryAttempt.isSuccess) return primaryAttempt

    return try {
      withTimeout(timeoutMs) { block(fallbackModel) }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      val fallbackMsg = e.localizedMessage ?: primaryAttempt.exceptionOrNull()?.localizedMessage
      Result.failure(IllegalStateException(fallbackMsg ?: "Сервис ИИ временно недоступен"))
    }
  }
}
