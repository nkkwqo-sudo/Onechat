package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

sealed interface AiStreamState {
  data object Idle : AiStreamState
  data object Thinking : AiStreamState
  data class Streaming(val text: String) : AiStreamState
  data class Completed(val text: String) : AiStreamState
  data class Error(val message: String) : AiStreamState
}

typealias ZavqonAiRepository = SpeakAiRepository

class SpeakAiRepository {
  private class OpenAiHttpException(val statusCode: Int, message: String) : Exception(message)

  private fun isTransientOpenAiFailure(t: Throwable): Boolean {
    if (t is TimeoutCancellationException || t is SocketTimeoutException) return true
    if (t is OpenAiHttpException) {
      return t.statusCode in setOf(408, 429, 500, 502, 503, 504)
    }
    val msg = (t.message ?: "").lowercase()
    return msg.contains("timeout") ||
      msg.contains("timed out") ||
      msg.contains("429") ||
      msg.contains("503") ||
      msg.contains("502")
  }

  private fun encodeBitmapJpegBase64(bitmap: Bitmap): String {
    val baos = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, baos)
    return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
  }

  fun streamReply(
    historyTurns: List<Pair<Boolean, String>>,
    userPrompt: String,
    imageBitmap: Bitmap? = null,
  ): Flow<AiStreamState> = flow {
    val apiKey = BuildConfig.OPENAI_API_KEY.trim()
    if (!isOpenAiKeyConfigured(apiKey)) {
      emit(
        AiStreamState.Error(
          "Не настроен ключ ChatGPT (OPENAI_API_KEY). Добавьте его в панели Secrets (Секреты) AI Studio для работы SpeakAI.",
        ),
      )
      return@flow
    }

    emit(AiStreamState.Thinking)
    val imageB64 = imageBitmap?.let { encodeBitmapJpegBase64(it) }

    suspend fun runChatGptStream(
      model: String,
      timeoutMs: Long,
      emitChunks: suspend (String) -> Unit,
    ): String {
      val requestJson = buildOpenAiChatRequestJson(
        model = model,
        historyTurns = historyTurns,
        userPrompt = userPrompt,
        imageBase64Jpeg = imageB64,
        stream = true,
      )
      val accumulated = StringBuilder()
      withTimeout(timeoutMs) {
        val conn = (URL(CHAT_COMPLETIONS_URL).openConnection() as HttpURLConnection).apply {
          requestMethod = "POST"
          connectTimeout = 15_000
          readTimeout = timeoutMs.toInt()
          doInput = true
          doOutput = true
          setRequestProperty("Authorization", "Bearer $apiKey")
          setRequestProperty("Content-Type", "application/json; charset=UTF-8")
          setRequestProperty("Accept", "text/event-stream")
        }
        try {
          conn.outputStream.use { out ->
            out.write(requestJson.toByteArray(Charsets.UTF_8))
          }
          val status = conn.responseCode
          if (status !in 200..299) {
            val errBody = runCatching {
              conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull().orEmpty()
            val parsedErr = parseOpenAiErrorMessage(errBody, status)
            throw OpenAiHttpException(status, parsedErr)
          }
          BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
            while (true) {
              val rawLine = reader.readLine() ?: break
              val trimmed = rawLine.trim()
              if (trimmed == "data: [DONE]" || trimmed == "data:[DONE]") break
              val delta = extractDeltaFromOpenAiSseLine(trimmed)
              if (!delta.isNullOrEmpty()) {
                accumulated.append(delta)
                emitChunks(accumulated.toString())
              }
            }
          }
        } finally {
          conn.disconnect()
        }
      }
      return accumulated.toString().trim()
    }

    try {
      val finalText = try {
        runChatGptStream(PRIMARY_MODEL, PRIMARY_TIMEOUT_MS) { partial ->
          emit(AiStreamState.Streaming(partial))
        }
      } catch (e: CancellationException) {
        if (e is TimeoutCancellationException) {
          Log.w(TAG, "Primary ChatGPT ($PRIMARY_MODEL) timed out, failing over to $FALLBACK_MODEL", e)
          runChatGptStream(FALLBACK_MODEL, FALLBACK_TIMEOUT_MS) { partial ->
            emit(AiStreamState.Streaming(partial))
          }
        } else {
          throw e
        }
      } catch (e: Exception) {
        if (isTransientOpenAiFailure(e)) {
          Log.w(TAG, "Primary ChatGPT ($PRIMARY_MODEL) transient error, failing over to $FALLBACK_MODEL: ${e.message}")
          runChatGptStream(FALLBACK_MODEL, FALLBACK_TIMEOUT_MS) { partial ->
            emit(AiStreamState.Streaming(partial))
          }
        } else {
          throw e
        }
      }

      if (finalText.isNotBlank()) {
        emit(AiStreamState.Completed(finalText))
      } else {
        emit(AiStreamState.Error("SpeakAI (ChatGPT) вернул пустой ответ. Попробуйте переформулировать запрос."))
      }
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "SpeakAI ChatGPT timed out", e)
      emit(AiStreamState.Error("Превышено время ожидания ответа SpeakAI (ChatGPT). Проверьте сеть и попробуйте снова."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "SpeakAI ChatGPT inference failed", e)
      emit(AiStreamState.Error(e.localizedMessage ?: "Ошибка подключения к SpeakAI (ChatGPT)."))
    }
  }.flowOn(Dispatchers.IO)

  suspend fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? =
    withContext(Dispatchers.IO) {
      val stream = context.contentResolver.openInputStream(uri) ?: return@withContext null
      val decoded = stream.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
      val maxDim = 1024
      val scale = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height, 1f)
      if (scale >= 1f) {
        decoded
      } else {
        Bitmap.createScaledBitmap(
          decoded,
          (decoded.width * scale).toInt().coerceAtLeast(1),
          (decoded.height * scale).toInt().coerceAtLeast(1),
          true,
        )
      }
    }

  suspend fun transcribeVoiceAudio(audioBytes: ByteArray): Result<String> =
    withContext(Dispatchers.IO) {
      if (audioBytes.isEmpty()) {
        return@withContext Result.failure(IllegalArgumentException("Пустое голосовое сообщение"))
      }
      val apiKey = BuildConfig.OPENAI_API_KEY.trim()
      if (!isOpenAiKeyConfigured(apiKey)) {
        return@withContext Result.failure(
          IllegalStateException("Добавьте OPENAI_API_KEY в панели Secrets (Секреты) AI Studio для расшифровки речи через ChatGPT."),
        )
      }

      val boundary = "----NotechatBoundary${System.nanoTime()}"
      try {
        val transcript = withTimeout(FALLBACK_TIMEOUT_MS) {
          val conn = (URL(TRANSCRIPTIONS_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = FALLBACK_TIMEOUT_MS.toInt()
            doInput = true
            doOutput = true
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
          }
          try {
            conn.outputStream.use { out ->
              fun writeStr(s: String) = out.write(s.toByteArray(Charsets.UTF_8))
              writeStr("--$boundary\r\n")
              writeStr("Content-Disposition: form-data; name=\"model\"\r\n\r\n")
              writeStr("$WHISPER_MODEL\r\n")
              writeStr("--$boundary\r\n")
              writeStr("Content-Disposition: form-data; name=\"file\"; filename=\"voice.m4a\"\r\n")
              writeStr("Content-Type: audio/mp4\r\n\r\n")
              out.write(audioBytes)
              writeStr("\r\n--$boundary--\r\n")
            }
            val status = conn.responseCode
            val stream = if (status in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
              throw OpenAiHttpException(status, parseOpenAiErrorMessage(body, status))
            }
            JSONObject(body).optString("text").trim()
          } finally {
            conn.disconnect()
          }
        }
        if (transcript.isNotBlank()) {
          Result.success(transcript)
        } else {
          Result.failure(IllegalStateException("Речь в аудиосообщении не распознана"))
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "ChatGPT Whisper transcription failed", e)
        Result.failure(IllegalStateException(e.localizedMessage ?: "Не удалось расшифровать голосовое сообщение", e))
      }
    }

  companion object {
    private const val TAG = "SpeakAiRepo"
    private const val DEFAULT_KEY_PLACEHOLDER = "OPENAI_API_KEY_DEFAULT_VALUE"
    const val CHAT_COMPLETIONS_URL = "https://api.openai.com/v1/chat/completions"
    const val TRANSCRIPTIONS_URL = "https://api.openai.com/v1/audio/transcriptions"
    const val PRIMARY_MODEL = "gpt-4o-mini"
    const val FALLBACK_MODEL = "gpt-4o"
    const val WHISPER_MODEL = "whisper-1"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L

    private val SYSTEM_PROMPT = """
      Ты — SpeakAI, встроенный интеллектуальный ассистент мессенджера Notechat на базе ChatGPT (OpenAI).
      Отвечай дружелюбно, лаконично, грамотно и по делу (на языке пользователя, по умолчанию на русском).
      Ты помогаешь пользователям общаться, переводить тексты, анализировать изображения, писать идеи для постов в каналы, объяснять шифрование E2EE (AES-256-GCM + ECDH P-256) и находить ответы на любые вопросы.
    """.trimIndent()

    fun isOpenAiKeyConfigured(rawKey: String = BuildConfig.OPENAI_API_KEY): Boolean {
      val trimmed = rawKey.trim()
      return trimmed.isNotEmpty() && trimmed != DEFAULT_KEY_PLACEHOLDER
    }

    fun buildOpenAiChatRequestJson(
      model: String,
      historyTurns: List<Pair<Boolean, String>>,
      userPrompt: String,
      imageBase64Jpeg: String? = null,
      stream: Boolean = true,
    ): String {
      val messages = JSONArray().apply {
        put(
          JSONObject().apply {
            put("role", "system")
            put("content", SYSTEM_PROMPT)
          },
        )
        historyTurns.takeLast(14).forEach { (isUser, text) ->
          put(
            JSONObject().apply {
              put("role", if (isUser) "user" else "assistant")
              put("content", text)
            },
          )
        }
        val cleanPrompt = userPrompt.ifBlank {
          "Проанализируй это изображение и опиши кратко на русском."
        }
        if (!imageBase64Jpeg.isNullOrBlank()) {
          val parts = JSONArray().apply {
            put(
              JSONObject().apply {
                put("type", "text")
                put("text", cleanPrompt)
              },
            )
            put(
              JSONObject().apply {
                put("type", "image_url")
                put(
                  "image_url",
                  JSONObject().apply {
                    put("url", "data:image/jpeg;base64,$imageBase64Jpeg")
                  },
                )
              },
            )
          }
          put(
            JSONObject().apply {
              put("role", "user")
              put("content", parts)
            },
          )
        } else {
          put(
            JSONObject().apply {
              put("role", "user")
              put("content", cleanPrompt)
            },
          )
        }
      }
      return JSONObject().apply {
        put("model", model)
        put("messages", messages)
        put("stream", stream)
        put("temperature", 0.7)
      }.toString()
    }

    fun extractDeltaFromOpenAiSseLine(line: String): String? {
      val trimmed = line.trim()
      if (!trimmed.startsWith("data:")) return null
      val data = trimmed.removePrefix("data:").trim()
      if (data.isEmpty() || data == "[DONE]") return null
      return runCatching {
        val root = JSONObject(data)
        val choices = root.optJSONArray("choices") ?: return@runCatching null
        if (choices.length() == 0) return@runCatching null
        val first = choices.optJSONObject(0) ?: return@runCatching null
        val delta = first.optJSONObject("delta")
        val chunk = delta?.optString("content")
          ?: first.optJSONObject("message")?.optString("content")
        chunk?.takeIf { it.isNotEmpty() }
      }.getOrNull()
    }

    private fun parseOpenAiErrorMessage(body: String, status: Int): String {
      val apiMessage = runCatching {
        JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
      }.getOrDefault("")
      return when (status) {
        401, 403 -> "Недействительный OPENAI_API_KEY (код $status). Проверьте ключ в панели Secrets AI Studio."
        429 -> apiMessage.ifBlank { "Превышен лимит запросов ChatGPT (429). Повторите чуть позже." }
        else -> apiMessage.ifBlank { "Ошибка ChatGPT API (HTTP $status)." }
      }
    }
  }
}
