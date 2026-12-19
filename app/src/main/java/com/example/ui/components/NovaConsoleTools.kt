package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.model.AppUpdateInfo
import com.example.data.model.NovaCallSession
import com.example.security.AppSigningInfo
import com.example.security.E2eeCryptoManager
import com.example.ui.theme.NovaCyan
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.random.Random

data class ConsoleTerminalEntry(
  val command: String,
  val output: String,
  val timestampLabel: String = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()),
  val isError: Boolean = false,
)

data class ConsoleCommandSpec(
  val command: String,
  val chipLabel: String,
  val descriptionRu: String,
)

data class ConsoleCommandSnapshot(
  val uid: String,
  val novaId: String,
  val isNetworkAvailable: Boolean,
  val onlineUsers: Int,
  val totalUsers: Int,
  val totalChats: Int,
  val openReports: Int,
  val blockedUsers: Int,
  val gifCount: Int,
  val stickerCount: Int,
  val packCount: Int,
  val cacheKb: Long,
  val decryptedCacheEntries: Int,
  val perfBadge: String,
  val e2eeEnabled: Boolean,
  val selfFingerprint: String,
  val signingInfo: AppSigningInfo,
  val latestUpdate: AppUpdateInfo?,
  val currentVersionName: String = BuildConfig.VERSION_NAME,
  val currentVersionCode: Int = BuildConfig.VERSION_CODE,
  val activeGroupCallCount: Int = 0,
  val activeCallSummary: String = "Нет активного звонка",
  val memoryUsedMb: Long = 0L,
  val memoryMaxMb: Long = 0L,
  val activeSecretTimersCount: Int = 0,
  val cloudBackupSummaryText: String = "Не создана",
  val customAlertProfilesCount: Int = 0,
)

sealed interface ConsoleCommandResult {
  data object ClearTerminal : ConsoleCommandResult
  data class Message(val output: String, val isError: Boolean = false) : ConsoleCommandResult
}

object ConsoleCommandProcessor {
  val QUICK_COMMANDS: List<ConsoleCommandSpec> = listOf(
    ConsoleCommandSpec("/sha1", "/sha1", "Ключи подписи APK SHA-1 / SHA-256"),
    ConsoleCommandSpec("/health", "/health", "Проверка сети, базы и шифрования"),
    ConsoleCommandSpec("/stats", "/stats", "Сводка чатов, юзеров и каталога"),
    ConsoleCommandSpec("/e2ee", "/e2ee", "Мгновенный самотест AES-256-GCM"),
    ConsoleCommandSpec("/network", "/network", "Статус сети и синхронизации"),
    ConsoleCommandSpec("/calls", "/calls", "Монитор WebRTC и групповых звонков"),
    ConsoleCommandSpec("/memory", "/memory", "Использование ОЗУ (JVM Heap) и кэша"),
    ConsoleCommandSpec("/timers", "/timers", "Активные таймеры самоуничтожения"),
    ConsoleCommandSpec("/backup", "/backup", "Состояние зашифрованной облачной копии"),
    ConsoleCommandSpec("/alerts", "/alerts", "Профили рингтонов и вибраций чатов"),
    ConsoleCommandSpec("/uuid", "/uuid", "Сгенерировать UUID v4"),
    ConsoleCommandSpec("/updates", "/updates", "Версия клиента и статус обновлений"),
    ConsoleCommandSpec("/cache", "/cache", "Размер дискового и RAM-кэша"),
    ConsoleCommandSpec("/perf", "/perf", "Активный профиль CPU / GPU"),
    ConsoleCommandSpec("/dice", "/dice", "Случайный тест-кубик (1..6)"),
    ConsoleCommandSpec("/help", "/help", "Список всех команд консоли"),
  )

  fun normalizeCommand(rawInput: String): String {
    val trimmed = rawInput.trim().lowercase(Locale.ROOT)
    if (trimmed.isEmpty()) return "/help"
    val firstToken = trimmed.substringBefore(' ')
    return if (firstToken.startsWith("/")) firstToken else "/$firstToken"
  }

  fun execute(rawInput: String, snapshot: ConsoleCommandSnapshot, random: Random = Random.Default): ConsoleCommandResult {
    val trimmedRaw = rawInput.trim()
    val cmd = normalizeCommand(trimmedRaw)
    val argText = if (trimmedRaw.contains(' ')) trimmedRaw.substringAfter(' ').trim() else ""
    return when (cmd) {
      "/clear", "/cls" -> ConsoleCommandResult.ClearTerminal

      "/help", "/?" -> ConsoleCommandResult.Message(
        buildString {
          appendLine("Доступные команды консоли Notechat:")
          QUICK_COMMANDS.forEach { spec ->
            appendLine("  ${spec.command.padEnd(10)} — ${spec.descriptionRu}")
          }
          appendLine("  /hash <txt> — Посчитать SHA-256 хэш строки")
          append("  /clear     — Очистить историю терминала")
        },
      )

      "/sha1", "/sign", "/signing", "/key" -> ConsoleCommandResult.Message(
        buildString {
          appendLine("Ключ подписи APK (${snapshot.signingInfo.sourceLabel}):")
          appendLine("  SHA-1:     ${snapshot.signingInfo.sha1Colon}")
          appendLine("  SHA-1 hex: ${snapshot.signingInfo.sha1RawHex}")
          appendLine("  SHA-256:   ${snapshot.signingInfo.sha256Colon}")
          append("  Firebase:  ${if (snapshot.signingInfo.matchesGoogleServices) "Совпадает с google-services.json ✅" else "Отличается от google-services.json ⚠️"}")
        },
      )

      "/health", "/status", "/ping" -> ConsoleCommandResult.Message(
        buildString {
          appendLine("Состояние узлов Notechat:")
          appendLine("  Сеть:       ${if (snapshot.isNetworkAvailable) "ONLINE ✅" else "OFFLINE (кэш) ⚠️"}")
          appendLine("  Профиль:    ${snapshot.novaId.ifBlank { snapshot.uid.take(12) }}")
          appendLine("  E2EE режим: ${if (snapshot.e2eeEnabled) "Обязательное AES-256-GCM" else "Адаптивное AES-256-GCM"}")
          append("  Ключ-ID:    ${snapshot.selfFingerprint}")
        },
      )

      "/network", "/net" -> ConsoleCommandResult.Message(
        buildString {
          appendLine("Сетевой контур и Firestore:")
          appendLine("  Транспорт:  ${if (snapshot.isNetworkAvailable) "Подключён (онлайн)" else "Автономный режим (офлайн)"}")
          appendLine("  Онлайн:     ${snapshot.onlineUsers} из ${snapshot.totalUsers} участников")
          append("  Протокол:   TLS 1.3 + E2EE • Кэш: ${snapshot.cacheKb} КБ")
        },
      )

      "/calls", "/webrtc" -> ConsoleCommandResult.Message(
        buildString {
          appendLine("WebRTC и групповые звонки:")
          appendLine("  Активных групповых: ${snapshot.activeGroupCallCount}")
          append("  Текущий вызов:      ${snapshot.activeCallSummary}")
        },
      )

      "/memory", "/ram" -> {
        val pct = if (snapshot.memoryMaxMb > 0L) ((snapshot.memoryUsedMb * 100L) / snapshot.memoryMaxMb) else 0L
        ConsoleCommandResult.Message(
          buildString {
            appendLine("Память и кэш Notechat:")
            appendLine("  JVM Heap:  ${snapshot.memoryUsedMb} / ${snapshot.memoryMaxMb} МБ ($pct%)")
            appendLine("  Диск-кэш:  ${snapshot.cacheKb} КБ")
            append("  LruCache:  ${snapshot.decryptedCacheEntries} расшифровок в ОЗУ")
          },
        )
      }

      "/timers", "/destruct" -> ConsoleCommandResult.Message(
        "Секретные таймеры самоуничтожения: активно ${snapshot.activeSecretTimersCount} шт.",
      )

      "/backup", "/cloud" -> ConsoleCommandResult.Message(
        "Облачная резервная копия: ${snapshot.cloudBackupSummaryText}",
      )

      "/alerts", "/tones" -> ConsoleCommandResult.Message(
        "Персональные звуки и вибрации чатов: настроено профилей — ${snapshot.customAlertProfilesCount}",
      )

      "/uuid" -> ConsoleCommandResult.Message(
        "UUID v4: ${UUID.randomUUID()}",
      )

      "/hash", "/sha256" -> {
        if (argText.isBlank()) {
          ConsoleCommandResult.Message(
            output = "Использование: /hash <текст>",
            isError = true,
          )
        } else {
          val digest = MessageDigest.getInstance("SHA-256")
            .digest(argText.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
          ConsoleCommandResult.Message("SHA-256 («$argText»):\n  $digest")
        }
      }

      "/stats" -> ConsoleCommandResult.Message(
        buildString {
          appendLine("Статистика пространства Notechat:")
          appendLine("  Участники:  ${snapshot.onlineUsers} в сети / ${snapshot.totalUsers} всего")
          appendLine("  Комнаты:    ${snapshot.totalChats} | Блокировки: ${snapshot.blockedUsers}")
          appendLine("  Репорты:    ${snapshot.openReports} открытых")
          append("  Контент:    ${snapshot.gifCount} GIF, ${snapshot.stickerCount} стикеров (${snapshot.packCount} паков)")
        },
      )

      "/e2ee", "/crypto" -> {
        val t0 = System.nanoTime()
        val probe = "NOVA-CMD-PROBE-${System.currentTimeMillis()}"
        val enc = E2eeCryptoManager.encryptMessage(probe, "console_cmd_room")
        val dec = E2eeCryptoManager.decryptMessage(enc.ciphertextBase64, enc.ivBase64, "console_cmd_room")
        val elapsedMs = (System.nanoTime() - t0) / 1_000_000.0
        val ok = dec == probe
        ConsoleCommandResult.Message(
          output = if (ok) {
            "AES-256-GCM OK (${String.format(Locale.US, "%.2f", elapsedMs)} мс) • IV: ${enc.ivBase64.take(12)}... • FP: ${snapshot.selfFingerprint}"
          } else {
            "Ошибка самодиагностики E2EE!"
          },
          isError = !ok,
        )
      }

      "/cache" -> ConsoleCommandResult.Message(
        "Кэш приложения: ${snapshot.cacheKb} КБ на диске • ${snapshot.decryptedCacheEntries} записей LruCache (тексты)",
      )

      "/perf", "/cpu" -> ConsoleCommandResult.Message(
        "Профиль устройства: ${snapshot.perfBadge}",
      )

      "/updates", "/version" -> {
        val upd = snapshot.latestUpdate
        val updateLine = if (upd != null) {
          "Найдена версия ${upd.versionName} (сборка ${upd.versionCode}) — ${upd.title}"
        } else {
          "Установлена актуальная версия"
        }
        ConsoleCommandResult.Message(
          "Клиент: v${snapshot.currentVersionName} (сборка ${snapshot.currentVersionCode})\nОблако: $updateLine",
        )
      }

      "/dice", "/roll" -> {
        val roll = random.nextInt(1, 7)
        ConsoleCommandResult.Message("🎲 Результат генератора энтропии: выпало [$roll]")
      }

      else -> ConsoleCommandResult.Message(
        output = "Неизвестная команда: $cmd. Введите /help для списка команд.",
        isError = true,
      )
    }
  }
}

@Composable
fun ConsoleSigningKeyCard(
  signingInfo: AppSigningInfo,
  latestAppUpdate: AppUpdateInfo?,
  isCheckingUpdates: Boolean,
  onSyncUpdates: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val clipboardManager = LocalClipboardManager.current
  var copiedSha1 by remember { mutableStateOf(false) }
  var copiedSha256 by remember { mutableStateOf(false) }
  var showFullHashes by remember { mutableStateOf(false) }

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    modifier = modifier
      .fillMaxWidth()
      .testTag("console_signing_key_card"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Filled.Key,
            contentDescription = null,
            tint = NovaCyan,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "Ключ подписи APK (SHA-1 / SHA-256)",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "v${BuildConfig.VERSION_NAME} (сборка ${BuildConfig.VERSION_CODE}) • ${signingInfo.sourceLabel}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Surface(
          color = if (signingInfo.matchesGoogleServices) {
            Color(0xFF10B981).copy(alpha = 0.16f)
          } else {
            MaterialTheme.colorScheme.tertiaryContainer
          },
          shape = RoundedCornerShape(50),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Verified,
              contentDescription = null,
              tint = if (signingInfo.matchesGoogleServices) Color(0xFF10B981) else MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.size(13.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = if (signingInfo.matchesGoogleServices) "Firebase OK" else "Custom Key",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = if (signingInfo.matchesGoogleServices) Color(0xFF10B981) else MaterialTheme.colorScheme.onTertiaryContainer,
            )
          }
        }
      }

      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "SHA-1:",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = NovaCyan,
            )
            TextButton(
              onClick = { showFullHashes = !showFullHashes },
              modifier = Modifier.testTag("console_toggle_raw_sha_button"),
            ) {
              Text(if (showFullHashes) "Скрыть hex/SHA-256" else "Показать hex и SHA-256")
            }
          }
          SelectionContainer {
            Text(
              text = signingInfo.sha1Colon,
              style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
              ),
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.testTag("console_sha1_value"),
            )
          }

          if (showFullHashes) {
            Text(
              text = "SHA-1 (hex без двоеточий):",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SelectionContainer {
              Text(
                text = signingInfo.sha1RawHex,
                style = MaterialTheme.typography.bodySmall.copy(
                  fontFamily = FontFamily.Monospace,
                  fontSize = 11.sp,
                ),
              )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "SHA-256:",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SelectionContainer {
              Text(
                text = signingInfo.sha256Colon,
                style = MaterialTheme.typography.bodySmall.copy(
                  fontFamily = FontFamily.Monospace,
                  fontSize = 10.5.sp,
                ),
                modifier = Modifier.testTag("console_sha256_value"),
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = {
            clipboardManager.setText(AnnotatedString(signingInfo.sha1Colon))
            copiedSha1 = true
            copiedSha256 = false
          },
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("console_copy_sha1_button"),
        ) {
          Icon(
            imageVector = if (copiedSha1) Icons.Filled.Check else Icons.Filled.ContentCopy,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (copiedSha1) "SHA-1 скопирован" else "Копировать SHA-1",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        OutlinedButton(
          onClick = {
            clipboardManager.setText(AnnotatedString(signingInfo.sha256Colon))
            copiedSha256 = true
            copiedSha1 = false
          },
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("console_copy_sha256_button"),
        ) {
          Icon(
            imageVector = if (copiedSha256) Icons.Filled.Check else Icons.Filled.Security,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (copiedSha256) "SHA-256 скопирован" else "SHA-256",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = if (latestAppUpdate != null) {
            "Новое обновление в облаке: v${latestAppUpdate.versionName} (#${latestAppUpdate.versionCode})"
          } else {
            "Синхронизация релизов: актуальная сборка #${BuildConfig.VERSION_CODE}"
          },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        TextButton(
          onClick = onSyncUpdates,
          enabled = !isCheckingUpdates,
          modifier = Modifier.testTag("console_sync_updates_button"),
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(if (isCheckingUpdates) "Проверка..." else "Синхр. релиз")
        }
      }
    }
  }
}

@Composable
fun ConsoleTerminalCard(
  history: List<ConsoleTerminalEntry>,
  onExecuteCommand: (String) -> Unit,
  onClearHistory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var commandInput by remember { mutableStateOf("") }
  val clipboardManager = LocalClipboardManager.current

  fun submit(cmdText: String) {
    val clean = cmdText.trim()
    if (clean.isEmpty()) return
    onExecuteCommand(clean)
    commandInput = ""
  }

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    modifier = modifier
      .fillMaxWidth()
      .testTag("console_terminal_card"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Terminal, contentDescription = null, tint = NovaCyan)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Интерактивный терминал Notechat",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        if (history.isNotEmpty()) {
          Row {
            IconButton(
              onClick = {
                val allText = history.joinToString("\n\n") { "$ ${it.command} [${it.timestampLabel}]\n${it.output}" }
                clipboardManager.setText(AnnotatedString(allText))
              },
              modifier = Modifier.testTag("console_terminal_copy_button"),
            ) {
              Icon(Icons.Filled.ContentCopy, contentDescription = "Скопировать вывод", modifier = Modifier.size(18.dp))
            }
            IconButton(
              onClick = onClearHistory,
              modifier = Modifier.testTag("console_terminal_clear_button"),
            ) {
              Icon(Icons.Filled.ClearAll, contentDescription = "Очистить терминал", modifier = Modifier.size(18.dp))
            }
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        ConsoleCommandProcessor.QUICK_COMMANDS.forEach { spec ->
          AssistChip(
            onClick = { submit(spec.command) },
            label = {
              Text(
                text = spec.chipLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
              )
            },
            modifier = Modifier.testTag("console_cmd_chip_${spec.command.removePrefix("/")}"),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = commandInput,
          onValueChange = { commandInput = it.take(80) },
          placeholder = { Text("Введите команду, например /sha1 или /health") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
          keyboardActions = KeyboardActions(onSend = { submit(commandInput) }),
          modifier = Modifier
            .weight(1f)
            .testTag("console_terminal_input"),
        )
        FilledTonalButton(
          onClick = { submit(commandInput) },
          enabled = commandInput.isNotBlank(),
          modifier = Modifier
            .height(52.dp)
            .testTag("console_terminal_run_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Выполнить", modifier = Modifier.size(18.dp))
        }
      }

      Surface(
        color = Color(0xFF090F1E),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("console_terminal_output"),
      ) {
        SelectionContainer {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (history.isEmpty()) {
              Text(
                text = "$ note-console ready. Нажмите /sha1, /health или введите /help.",
                style = MaterialTheme.typography.bodySmall.copy(
                  fontFamily = FontFamily.Monospace,
                  fontSize = 11.5.sp,
                ),
                color = Color(0xFF94A3B8),
              )
            } else {
              history.takeLast(6).forEach { entry ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = "$ ${entry.command}  [${entry.timestampLabel}]",
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontFamily = FontFamily.Monospace,
                      fontWeight = FontWeight.Bold,
                    ),
                    color = Color(0xFF38BDF8),
                  )
                  Text(
                    text = entry.output,
                    style = MaterialTheme.typography.bodySmall.copy(
                      fontFamily = FontFamily.Monospace,
                      fontSize = 11.5.sp,
                    ),
                    color = if (entry.isError) Color(0xFFFCA5A5) else Color(0xFFE2E8F0),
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
fun ConsoleCryptoPlaygroundCard(
  modifier: Modifier = Modifier,
) {
  var plainInput by remember { mutableStateOf("Секретное сообщение Notechat") }
  var roomSeedInput by remember { mutableStateOf("console_sandbox_room") }
  var cipherBase64 by remember { mutableStateOf("") }
  var ivBase64 by remember { mutableStateOf("") }
  var decryptedOutput by remember { mutableStateOf("") }
  var roundtripOk by remember { mutableStateOf<Boolean?>(null) }

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    modifier = modifier
      .fillMaxWidth()
      .testTag("console_crypto_playground_card"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.EnhancedEncryption, contentDescription = null, tint = NovaCyan)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = "Лаборатория шифрования AES-256-GCM",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Отпечаток комнаты: ${E2eeCryptoManager.computeKeyFingerprint(roomSeedInput.ifBlank { "default" })}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      OutlinedTextField(
        value = plainInput,
        onValueChange = { plainInput = it.take(240) },
        label = { Text("Исходный текст") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("console_crypto_input"),
      )

      OutlinedTextField(
        value = roomSeedInput,
        onValueChange = { roomSeedInput = it.take(64) },
        label = { Text("Идентификатор комнаты (ключ)") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("console_crypto_room_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = {
            val roomId = roomSeedInput.trim().ifBlank { "console_sandbox_room" }
            val enc = E2eeCryptoManager.encryptMessage(plainInput, roomId)
            cipherBase64 = enc.ciphertextBase64
            ivBase64 = enc.ivBase64
            decryptedOutput = ""
            roundtripOk = null
          },
          enabled = plainInput.isNotBlank(),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("console_crypto_encrypt_button"),
        ) {
          Text("Зашифровать", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
          onClick = {
            val roomId = roomSeedInput.trim().ifBlank { "console_sandbox_room" }
            val dec = E2eeCryptoManager.decryptMessage(cipherBase64, ivBase64, roomId)
            decryptedOutput = dec
            roundtripOk = dec == plainInput
          },
          enabled = cipherBase64.isNotBlank() && ivBase64.isNotBlank(),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("console_crypto_decrypt_button"),
        ) {
          Text("Расшифровать", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }

      if (cipherBase64.isNotBlank()) {
        Surface(
          color = Color(0xFF090F1E),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("console_crypto_output"),
        ) {
          SelectionContainer {
            Column(
              modifier = Modifier.padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = "IV: $ivBase64",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = Color(0xFF38BDF8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "CIPHER: $cipherBase64",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                color = Color(0xFFE2E8F0),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              if (decryptedOutput.isNotBlank()) {
                Text(
                  text = if (roundtripOk == true) "✓ Расшифровано (Roundtrip OK): $decryptedOutput" else "Расшифровано: $decryptedOutput",
                  style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                  color = if (roundtripOk == true) Color(0xFF34D399) else Color(0xFFFCA5A5),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun ConsoleWebRtcMonitorCard(
  activeCall: NovaCallSession?,
  peerStates: Map<String, String>,
  activeGroupCallsCount: Int,
  onOpenActiveCall: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    modifier = modifier
      .fillMaxWidth()
      .testTag("console_webrtc_monitor_card"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Call, contentDescription = null, tint = NovaCyan)
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "Монитор WebRTC и групповых звонков",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Активных групповых комнат: $activeGroupCallsCount",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Surface(
          color = if (activeCall != null) Color(0xFF10B981).copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh,
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text = if (activeCall != null) "В эфире" else "Свободно",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (activeCall != null) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      if (activeCall != null) {
        val participants = activeCall.resolvedActiveParticipantUids
        Text(
          text = "${if (activeCall.groupCall) "Групповой" else "Личный"} звонок: ${activeCall.chatTitle.ifBlank { activeCall.calleeName }} • ${participants.size} уч.",
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.Medium,
        )
        if (peerStates.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            peerStates.entries.forEach { (uid, st) ->
              val name = activeCall.activeParticipantNames[uid] ?: uid.take(10)
              Text(
                text = "• $name: $st",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = NovaCyan,
              )
            }
          }
        }
      } else {
        Text(
          text = "Сейчас нет активной WebRTC-сессии. Запустите звонок из любого группового чата или нажмите «Тест звонка».",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      OutlinedButton(
        onClick = onOpenActiveCall,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("console_webrtc_open_call_button"),
      ) {
        Text(if (activeCall != null) "Развернуть панель звонка" else "Выбрать участника для звонка")
      }
    }
  }
}

@Composable
fun ConsoleMemoryAndTimersCard(
  memoryUsedMb: Long,
  memoryMaxMb: Long,
  cacheKb: Long,
  decryptedCacheEntries: Int,
  activeSecretTimersCount: Int,
  customAlertProfilesCount: Int,
  onRunDeepOptimization: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val fraction = if (memoryMaxMb > 0L) (memoryUsedMb.toFloat() / memoryMaxMb.toFloat()).coerceIn(0f, 1f) else 0f
  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    modifier = modifier
      .fillMaxWidth()
      .testTag("console_memory_timers_card"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Memory, contentDescription = null, tint = NovaCyan)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "ОЗУ, кэш и таймеры секретных чатов",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
        }
        Text(
          text = "$memoryUsedMb / $memoryMaxMb МБ",
          style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
          color = NovaCyan,
        )
      }

      LinearProgressIndicator(
        progress = { fraction },
        modifier = Modifier
          .fillMaxWidth()
          .height(8.dp)
          .clip(RoundedCornerShape(50)),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.tertiary)
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "Таймеров: $activeSecretTimersCount",
            style = MaterialTheme.typography.labelMedium,
          )
        }
        Text(
          text = "LRU: $decryptedCacheEntries • Диск: $cacheKb КБ • Тоны: $customAlertProfilesCount",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      FilledTonalButton(
        onClick = onRunDeepOptimization,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("console_optimize_ram_button"),
      ) {
        Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Оптимизировать ОЗУ и очистить expired")
      }
    }
  }
}

