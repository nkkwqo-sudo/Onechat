package com.example.ui.components

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatRoom
import com.example.data.model.DecryptedMessage
import com.example.ui.theme.NovaCyan
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object SettingsSecureExportCrypto {
  const val FORMAT_NAME = "notechat-secure-export"
  const val VERSION = 1
  const val KDF_NAME = "PBKDF2WithHmacSHA256"
  const val CIPHER_NAME = "AES-256-GCM"
  private const val ITERATIONS = 100_000
  private const val KEY_BITS = 256
  private const val SALT_BYTES = 16
  private const val IV_BYTES = 12
  private const val TAG_BITS = 128

  fun buildPayloadJson(
    chats: List<ChatRoom>,
    messagesByChat: Map<String, List<DecryptedMessage>>,
    publicKey: String,
    privateKey: String,
    includeTranscripts: Boolean,
    includeKeys: Boolean,
    exportedAtMs: Long = System.currentTimeMillis(),
  ): Triple<String, Int, Int> {
    val root = JSONObject()
      .put("format", FORMAT_NAME)
      .put("version", VERSION)
      .put("exportedAtMs", exportedAtMs)

    var chatCount = 0
    var messageCount = 0

    if (includeTranscripts) {
      val transcriptsArr = JSONArray()
      val chatsById = chats.associateBy { it.id }
      val allChatIds = (chats.map { it.id } + messagesByChat.keys).distinct()
      allChatIds.forEach { chatId ->
        val msgs = messagesByChat[chatId].orEmpty()
        val room = chatsById[chatId]
        if (msgs.isEmpty() && room == null) return@forEach
        chatCount++
        val msgArr = JSONArray()
        msgs.forEach { m ->
          messageCount++
          msgArr.put(
            JSONObject()
              .put("id", m.raw.id)
              .put("senderId", m.raw.senderId)
              .put("senderName", m.raw.senderName)
              .put("createdAtMillis", m.raw.createdAt?.toDate()?.time ?: 0L)
              .put("messageType", m.raw.messageType)
              .put("text", m.text),
          )
        }
        transcriptsArr.put(
          JSONObject()
            .put("chatId", chatId)
            .put("title", room?.title.orEmpty())
            .put("chatType", room?.chatType.orEmpty())
            .put("messages", msgArr),
        )
      }
      root.put("transcripts", transcriptsArr)
    }

    if (includeKeys) {
      root.put(
        "identityKeys",
        JSONObject()
          .put("algorithm", "ECDH-P256")
          .put("publicKey", publicKey)
          .put("privateKey", privateKey),
      )
    }

    return Triple(root.toString(), chatCount, messageCount)
  }

  fun encryptExportEnvelope(
    plaintextJson: String,
    passphrase: String,
    chatCount: Int,
    messageCount: Int,
    includesKeys: Boolean,
    exportedAtMs: Long = System.currentTimeMillis(),
  ): String {
    val cleanPass = passphrase.trim()
    require(cleanPass.length >= 6) { "Пароль должен содержать минимум 6 символов" }

    val rng = SecureRandom()
    val salt = ByteArray(SALT_BYTES).also(rng::nextBytes)
    val iv = ByteArray(IV_BYTES).also(rng::nextBytes)
    val keyBytes = deriveKey(cleanPass, salt, ITERATIONS)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_BITS, iv))
    val ciphertext = cipher.doFinal(plaintextJson.toByteArray(Charsets.UTF_8))

    val summary = JSONObject()
      .put("chatCount", chatCount)
      .put("messageCount", messageCount)
      .put("includesKeys", includesKeys)

    return JSONObject()
      .put("format", FORMAT_NAME)
      .put("version", VERSION)
      .put("exportedAtMs", exportedAtMs)
      .put("cipher", CIPHER_NAME)
      .put("kdf", KDF_NAME)
      .put("iterations", ITERATIONS)
      .put("saltBase64", encodeB64(salt))
      .put("ivBase64", encodeB64(iv))
      .put("ciphertextBase64", encodeB64(ciphertext))
      .put("summary", summary)
      .toString(2)
  }

  fun decryptExportEnvelope(envelopeJson: String, passphrase: String): String {
    val obj = JSONObject(envelopeJson)
    require(obj.optString("format") == FORMAT_NAME) { "Неизвестный формат экспорта" }
    val iterations = obj.optInt("iterations", ITERATIONS).coerceIn(10_000, 1_000_000)
    val salt = decodeB64(obj.getString("saltBase64"))
    val iv = decodeB64(obj.getString("ivBase64"))
    val ciphertext = decodeB64(obj.getString("ciphertextBase64"))
    val keyBytes = deriveKey(passphrase.trim(), salt, iterations)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_BITS, iv))
    return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
  }

  private fun deriveKey(passphrase: String, salt: ByteArray, iterations: Int): ByteArray {
    val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, KEY_BITS)
    return SecretKeyFactory.getInstance(KDF_NAME).generateSecret(spec).encoded
  }

  private fun encodeB64(bytes: ByteArray): String =
    runCatching { Base64.encodeToString(bytes, Base64.NO_WRAP) }
      .getOrElse { java.util.Base64.getEncoder().encodeToString(bytes) }

  private fun decodeB64(raw: String): ByteArray =
    runCatching { Base64.decode(raw, Base64.DEFAULT) }
      .getOrElse { java.util.Base64.getDecoder().decode(raw) }
}

private fun writeTextToUri(context: Context, uri: Uri, content: String) {
  val out = context.contentResolver.openOutputStream(uri)
    ?: error("Не удалось открыть файл для записи")
  out.bufferedWriter(Charsets.UTF_8).use { writer ->
    writer.write(content)
    writer.flush()
  }
}

@Composable
fun SettingsSecureExportCard(
  chats: List<ChatRoom>,
  messagesByChat: Map<String, List<DecryptedMessage>>,
  ecPublicKey: String,
  ecPrivateKey: String,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var showDialog by remember { mutableStateOf(false) }
  var pendingJson by remember { mutableStateOf<String?>(null) }
  var isExporting by remember { mutableStateOf(false) }
  var statusText by remember { mutableStateOf<String?>(null) }

  val saveLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    val json = pendingJson
    pendingJson = null
    if (uri == null || json == null) {
      isExporting = false
      return@rememberLauncherForActivityResult
    }
    scope.launch {
      val result = runCatching {
        withContext(Dispatchers.IO) {
          writeTextToUri(context, uri, json)
        }
      }
      isExporting = false
      statusText = result.fold(
        onSuccess = { "Защищённый JSON успешно сохранён" },
        onFailure = { "Ошибка сохранения файла" },
      )
    }
  }

  val totalMessages = remember(messagesByChat) {
    messagesByChat.values.sumOf { it.size }
  }
  val hasKeys = ecPublicKey.isNotBlank() && ecPrivateKey.isNotBlank()

  NovaGlassCard(
    modifier = modifier
      .fillMaxWidth()
      .testTag("settings_secure_export_card"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        NovaGlassIconBadge(icon = Icons.Filled.EnhancedEncryption, tint = NovaCyan)
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Защищённый экспорт JSON",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Чатов: ${chats.size} • Сообщений: $totalMessages • Ключи: ${if (hasKeys) "доступны" else "нет"}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Text(
        text = "Переписки и ключи E2EE упаковываются в один JSON, зашифрованный AES-256-GCM с вашим паролем.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      OutlinedButton(
        onClick = {
          statusText = null
          showDialog = true
        },
        enabled = !isExporting,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("settings_open_secure_export_button"),
      ) {
        if (isExporting) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Шифрование...")
        } else {
          Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Экспортировать в JSON")
        }
      }
      if (!statusText.isNullOrBlank()) {
        Text(
          text = statusText.orEmpty(),
          style = MaterialTheme.typography.labelSmall,
          color = NovaCyan,
          modifier = Modifier.testTag("settings_secure_export_status"),
        )
      }
    }
  }

  if (showDialog) {
    SecureExportPassphraseDialog(
      hasKeys = hasKeys,
      onDismiss = { showDialog = false },
      onConfirm = { passphrase, includeTranscripts, includeKeys ->
        showDialog = false
        isExporting = true
        statusText = null
        scope.launch {
          val built = runCatching {
            withContext(Dispatchers.Default) {
              val (payload, chatCount, msgCount) = SettingsSecureExportCrypto.buildPayloadJson(
                chats = chats,
                messagesByChat = messagesByChat,
                publicKey = ecPublicKey,
                privateKey = ecPrivateKey,
                includeTranscripts = includeTranscripts,
                includeKeys = includeKeys,
              )
              SettingsSecureExportCrypto.encryptExportEnvelope(
                plaintextJson = payload,
                passphrase = passphrase,
                chatCount = chatCount,
                messageCount = msgCount,
                includesKeys = includeKeys,
              )
            }
          }
          built.fold(
            onSuccess = { envelope ->
              pendingJson = envelope
              val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
              saveLauncher.launch("notechat_secure_export_$stamp.json")
            },
            onFailure = {
              isExporting = false
              statusText = "Не удалось зашифровать экспорт"
            },
          )
        }
      },
    )
  }
}

@Composable
private fun SecureExportPassphraseDialog(
  hasKeys: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (passphrase: String, includeTranscripts: Boolean, includeKeys: Boolean) -> Unit,
) {
  var includeTranscripts by remember { mutableStateOf(true) }
  var includeKeys by remember { mutableStateOf(hasKeys) }
  var passphrase by remember { mutableStateOf("") }
  var confirm by remember { mutableStateOf("") }
  var visible by remember { mutableStateOf(false) }

  val valid = (includeTranscripts || includeKeys) &&
    passphrase.trim().length >= 6 &&
    passphrase.trim() == confirm.trim()

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("secure_export_dialog"),
    icon = {
      Icon(Icons.Filled.EnhancedEncryption, contentDescription = null, tint = NovaCyan)
    },
    title = { Text("Шифрованный экспорт JSON") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
          Checkbox(
            checked = includeTranscripts,
            onCheckedChange = { includeTranscripts = it },
            modifier = Modifier.testTag("secure_export_include_transcripts"),
          )
          Text("Переписки и история чатов", style = MaterialTheme.typography.bodyMedium)
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
          Checkbox(
            checked = includeKeys && hasKeys,
            enabled = hasKeys,
            onCheckedChange = { includeKeys = it },
            modifier = Modifier.testTag("secure_export_include_keys"),
          )
          Text(
            if (hasKeys) "Зашифрованные ключи E2EE" else "Ключи E2EE пока не созданы",
            style = MaterialTheme.typography.bodyMedium,
          )
        }
        OutlinedTextField(
          value = passphrase,
          onValueChange = { passphrase = it.take(128) },
          label = { Text("Пароль шифрования (мин. 6)") },
          singleLine = true,
          visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
          trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
              Icon(
                imageVector = if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                contentDescription = if (visible) "Скрыть пароль" else "Показать пароль",
              )
            }
          },
          modifier = Modifier.fillMaxWidth().testTag("secure_export_passphrase_input"),
        )
        OutlinedTextField(
          value = confirm,
          onValueChange = { confirm = it.take(128) },
          label = { Text("Повторите пароль") },
          singleLine = true,
          visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
          isError = confirm.isNotEmpty() && confirm.trim() != passphrase.trim(),
          modifier = Modifier.fillMaxWidth().testTag("secure_export_confirm_input"),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "Без этого пароля файл невозможно расшифровать.",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(passphrase.trim(), includeTranscripts, includeKeys && hasKeys) },
        enabled = valid,
        modifier = Modifier.testTag("secure_export_confirm_button"),
      ) {
        Text("Зашифровать и сохранить")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Отмена") }
    },
  )
}
