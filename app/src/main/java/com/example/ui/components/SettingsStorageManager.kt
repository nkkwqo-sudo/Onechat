package com.example.ui.components

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NovaCyan
import java.io.File
import java.util.Locale

enum class StorageCleanScope(
  val labelRu: String,
  val descriptionRu: String,
  val isDestructive: Boolean = false,
) {
  CHAT_ATTACHMENTS(
    labelRu = "Вложения чатов",
    descriptionRu = "Расшифрованные медиа, голосовые, фото и локальная история",
  ),
  STICKERS(
    labelRu = "Стикеры и GIF",
    descriptionRu = "Кэш стикерпаков, анимаций, GIF и предпросмотров",
  ),
  OTHER_CACHE(
    labelRu = "Прочий кэш",
    descriptionRu = "Временные загрузки, QR-картинки и обновления",
  ),
  ENCRYPTION_KEYS(
    labelRu = "Базы ключей E2EE",
    descriptionRu = "Хранилище DataStore с ключами шифрования и локальными БД",
    isDestructive = true,
  ),
  SAFE_ALL(
    labelRu = "Весь кэш (без ключей)",
    descriptionRu = "Очищает вложения, стикеры и временные файлы, сохраняя ключи",
  ),
}

@Immutable
data class StorageFileEntry(
  val name: String,
  val relativePath: String,
  val sizeBytes: Long,
  val scope: StorageCleanScope,
  val absolutePath: String,
)

@Immutable
data class StorageCategoryReport(
  val scope: StorageCleanScope,
  val totalBytes: Long = 0L,
  val fileCount: Int = 0,
  val sampleFiles: List<StorageFileEntry> = emptyList(),
)

@Immutable
data class StorageInspectionReport(
  val chatAttachments: StorageCategoryReport = StorageCategoryReport(StorageCleanScope.CHAT_ATTACHMENTS),
  val stickers: StorageCategoryReport = StorageCategoryReport(StorageCleanScope.STICKERS),
  val otherCache: StorageCategoryReport = StorageCategoryReport(StorageCleanScope.OTHER_CACHE),
  val encryptionKeys: StorageCategoryReport = StorageCategoryReport(StorageCleanScope.ENCRYPTION_KEYS),
) {
  val safeCleanableBytes: Long
    get() = chatAttachments.totalBytes + stickers.totalBytes + otherCache.totalBytes

  val totalBytes: Long
    get() = safeCleanableBytes + encryptionKeys.totalBytes

  val totalFileCount: Int
    get() = chatAttachments.fileCount + stickers.fileCount + otherCache.fileCount + encryptionKeys.fileCount

  fun categories(): List<StorageCategoryReport> = listOf(
    chatAttachments,
    stickers,
    encryptionKeys,
    otherCache,
  )
}

@Immutable
data class SettingsJumpTarget(
  val key: String,
  val labelRu: String,
)

object SettingsStorageHelper {
  private const val MAX_SAMPLE_FILES = 40

  private val attachmentDirTokens = listOf(
    "media_decrypted",
    "nova_decrypted_media",
    "voice_enc",
    "voice_play",
    "upload_tmp",
    "download_tmp",
    "video_trim_tmp",
    "video_notes_tmp",
    "camera_capture",
    "photo_editor",
    "downloads",
    "notechat_history_cache",
    "nova_local_store",
    "user_videos",
    "music",
  )

  private val stickerDirTokens = listOf(
    "sticker",
    "nova_gif",
    "nova_image_cache",
    "notechat_storage_sticker_packs",
  )

  private val keyDbDirTokens = listOf(
    "datastore",
    "databases",
    "encryption",
    "keystore",
  )

  fun formatBytes(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    return when {
      safe < 1024L -> "$safe Б"
      safe < 1024L * 1024L -> String.format(Locale.US, "%.1f КБ", safe / 1024.0)
      safe < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f МБ", safe / (1024.0 * 1024.0))
      else -> String.format(Locale.US, "%.2f ГБ", safe / (1024.0 * 1024.0 * 1024.0))
    }
  }

  private fun matchesAnyToken(pathLower: String, tokens: List<String>): Boolean =
    tokens.any { token -> pathLower.contains(token) }

  private fun classifyFile(file: File, isFromDatabaseDir: Boolean): StorageCleanScope {
    val lower = file.absolutePath.lowercase(Locale.ROOT)
    val ext = file.extension.lowercase(Locale.ROOT)
    if (
      isFromDatabaseDir ||
      ext == "db" ||
      ext == "db-wal" ||
      ext == "db-shm" ||
      ext == "preferences_pb" ||
      matchesAnyToken(lower, keyDbDirTokens)
    ) {
      return StorageCleanScope.ENCRYPTION_KEYS
    }
    if (matchesAnyToken(lower, stickerDirTokens)) {
      return StorageCleanScope.STICKERS
    }
    if (matchesAnyToken(lower, attachmentDirTokens)) {
      return StorageCleanScope.CHAT_ATTACHMENTS
    }
    return StorageCleanScope.OTHER_CACHE
  }

  private fun walkRoot(
    root: File?,
    isFromDatabaseDir: Boolean,
    labelPrefix: String,
    visitor: (File, String, StorageCleanScope) -> Unit,
  ) {
    if (root == null || !root.exists()) return
    val rootPath = root.absolutePath
    root.walkTopDown().forEach { entry ->
      if (entry.isFile) {
        val rel = entry.absolutePath.removePrefix(rootPath).trimStart(File.separatorChar)
        val pretty = if (rel.isEmpty()) "$labelPrefix/${entry.name}" else "$labelPrefix/$rel"
        visitor(entry, pretty, classifyFile(entry, isFromDatabaseDir))
      }
    }
  }

  fun inspectDirectories(
    cacheDirs: List<File>,
    filesDir: File?,
    databasesDir: File? = null,
    noBackupDir: File? = null,
  ): StorageInspectionReport {
    val buckets = mutableMapOf(
      StorageCleanScope.CHAT_ATTACHMENTS to mutableListOf<StorageFileEntry>(),
      StorageCleanScope.STICKERS to mutableListOf<StorageFileEntry>(),
      StorageCleanScope.ENCRYPTION_KEYS to mutableListOf<StorageFileEntry>(),
      StorageCleanScope.OTHER_CACHE to mutableListOf<StorageFileEntry>(),
    )
    val totals = mutableMapOf(
      StorageCleanScope.CHAT_ATTACHMENTS to 0L,
      StorageCleanScope.STICKERS to 0L,
      StorageCleanScope.ENCRYPTION_KEYS to 0L,
      StorageCleanScope.OTHER_CACHE to 0L,
    )
    val counts = mutableMapOf(
      StorageCleanScope.CHAT_ATTACHMENTS to 0,
      StorageCleanScope.STICKERS to 0,
      StorageCleanScope.ENCRYPTION_KEYS to 0,
      StorageCleanScope.OTHER_CACHE to 0,
    )

    val seenPaths = HashSet<String>()
    val record: (File, String, StorageCleanScope) -> Unit = { file, relPath, scope ->
      if (seenPaths.add(file.absolutePath)) {
        val size = file.length().coerceAtLeast(0L)
        totals[scope] = (totals[scope] ?: 0L) + size
        counts[scope] = (counts[scope] ?: 0) + 1
        val list = buckets.getValue(scope)
        list.add(
          StorageFileEntry(
            name = file.name,
            relativePath = relPath,
            sizeBytes = size,
            scope = scope,
            absolutePath = file.absolutePath,
          ),
        )
      }
    }

    cacheDirs.forEachIndexed { idx, dir ->
      val prefix = if (idx == 0) "cache" else "ext_cache"
      walkRoot(dir, isFromDatabaseDir = false, labelPrefix = prefix, visitor = record)
    }
    walkRoot(filesDir, isFromDatabaseDir = false, labelPrefix = "files", visitor = record)
    walkRoot(databasesDir, isFromDatabaseDir = true, labelPrefix = "databases", visitor = record)
    walkRoot(noBackupDir, isFromDatabaseDir = true, labelPrefix = "keys", visitor = record)

    fun buildReport(scope: StorageCleanScope): StorageCategoryReport = StorageCategoryReport(
      scope = scope,
      totalBytes = totals[scope] ?: 0L,
      fileCount = counts[scope] ?: 0,
      sampleFiles = buckets.getValue(scope)
        .sortedByDescending { it.sizeBytes }
        .take(MAX_SAMPLE_FILES),
    )

    return StorageInspectionReport(
      chatAttachments = buildReport(StorageCleanScope.CHAT_ATTACHMENTS),
      stickers = buildReport(StorageCleanScope.STICKERS),
      otherCache = buildReport(StorageCleanScope.OTHER_CACHE),
      encryptionKeys = buildReport(StorageCleanScope.ENCRYPTION_KEYS),
    )
  }

  fun inspectAppStorage(context: Context): StorageInspectionReport {
    val cacheDirs = listOfNotNull(context.cacheDir, context.externalCacheDir)
    val dbDir = File(context.applicationInfo.dataDir, "databases")
    val noBackupDir = context.noBackupFilesDir
    return inspectDirectories(
      cacheDirs = cacheDirs,
      filesDir = context.filesDir,
      databasesDir = dbDir,
      noBackupDir = noBackupDir,
    )
  }

  fun clearDirectories(
    cacheDirs: List<File>,
    filesDir: File?,
    databasesDir: File? = null,
    noBackupDir: File? = null,
    scope: StorageCleanScope,
  ): Pair<Long, Int> {
    var freedBytes = 0L
    var deletedCount = 0
    val shouldDelete: (StorageCleanScope) -> Boolean = { fileScope ->
      when (scope) {
        StorageCleanScope.SAFE_ALL -> fileScope != StorageCleanScope.ENCRYPTION_KEYS
        else -> fileScope == scope
      }
    }

    val roots: List<Pair<File?, Boolean>> = buildList {
      cacheDirs.forEach { add(it to false) }
      add(filesDir to false)
      if (scope == StorageCleanScope.ENCRYPTION_KEYS) {
        add(databasesDir to true)
        add(noBackupDir to true)
      }
    }

    for ((root, isDbDir) in roots) {
      if (root == null || !root.exists()) continue
      val entries = root.walkBottomUp().toList()
      for (entry in entries) {
        if (entry == root) continue
        if (entry.isFile) {
          val fileScope = classifyFile(entry, isDbDir)
          if (shouldDelete(fileScope)) {
            val size = entry.length().coerceAtLeast(0L)
            if (entry.delete()) {
              freedBytes += size
              deletedCount++
            }
          }
        } else if (entry.isDirectory && entry.list().isNullOrEmpty()) {
          entry.delete()
        }
      }
    }
    return freedBytes to deletedCount
  }

  fun clearAppStorage(context: Context, scope: StorageCleanScope): Pair<Long, Int> {
    val cacheDirs = listOfNotNull(context.cacheDir, context.externalCacheDir)
    val dbDir = File(context.applicationInfo.dataDir, "databases")
    return clearDirectories(
      cacheDirs = cacheDirs,
      filesDir = context.filesDir,
      databasesDir = dbDir,
      noBackupDir = context.noBackupFilesDir,
      scope = scope,
    )
  }

  fun deleteSingleFile(entry: StorageFileEntry): Long {
    val file = File(entry.absolutePath)
    if (!file.exists() || !file.isFile) return 0L
    val size = file.length().coerceAtLeast(0L)
    return if (file.delete()) size else 0L
  }
}

@Composable
internal fun SettingsQuickJumpBar(
  targets: List<SettingsJumpTarget>,
  activeKey: String?,
  onJumpTo: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .horizontalScroll(rememberScrollState())
      .testTag("settings_quick_jump_bar"),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    targets.forEach { target ->
      val isActive = activeKey == target.key
      FilterChip(
        selected = isActive,
        onClick = { onJumpTo(target.key) },
        label = {
          Text(
            text = target.labelRu,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
          )
        },
        colors = FilterChipDefaults.filterChipColors(
          containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
          selectedContainerColor = NovaCyan.copy(alpha = 0.22f),
          selectedLabelColor = NovaCyan,
        ),
        border = FilterChipDefaults.filterChipBorder(
          enabled = true,
          selected = isActive,
          borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
          selectedBorderColor = NovaCyan.copy(alpha = 0.65f),
        ),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("settings_jump_${target.key}"),
      )
    }
  }
}

@Composable
internal fun SettingsStorageEntryCard(
  report: StorageInspectionReport,
  isBusy: Boolean,
  onOpenManager: () -> Unit,
  modifier: Modifier = Modifier,
) {
  NovaGlassCard(
    onClick = onOpenManager,
    modifier = modifier
      .fillMaxWidth()
      .testTag("settings_open_storage_manager_card"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      NovaGlassIconBadge(icon = Icons.Filled.Storage, tint = NovaCyan)
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Память и кэш",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = if (isBusy) {
            "Подсчёт локальных данных..."
          } else {
            "Занято: ${SettingsStorageHelper.formatBytes(report.totalBytes)} • ${report.totalFileCount} файл(ов)"
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (isBusy) {
        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
      } else {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = "Открыть менеджер хранилища",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsStorageManagerScreen(
  report: StorageInspectionReport,
  isBusy: Boolean,
  statusMessage: String?,
  onBack: () -> Unit,
  onRefresh: () -> Unit,
  onClearScope: (StorageCleanScope) -> Unit,
  onDeleteFile: (StorageFileEntry) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  var expandedScope by remember { mutableStateOf<StorageCleanScope?>(null) }
  var pendingDestructiveScope by remember { mutableStateOf<StorageCleanScope?>(null) }

  val total = report.totalBytes.coerceAtLeast(1L).toFloat()
  val attachmentsColor = NovaCyan
  val stickersColor = Color(0xFFA78BFA)
  val keysColor = Color(0xFFEF4444)
  val otherColor = Color(0xFFF59E0B)

  val colorFor: (StorageCleanScope) -> Color = remember {
    { scope ->
      when (scope) {
        StorageCleanScope.CHAT_ATTACHMENTS -> attachmentsColor
        StorageCleanScope.STICKERS -> stickersColor
        StorageCleanScope.ENCRYPTION_KEYS -> keysColor
        StorageCleanScope.OTHER_CACHE -> otherColor
        StorageCleanScope.SAFE_ALL -> NovaCyan
      }
    }
  }

  val iconFor: (StorageCleanScope) -> ImageVector = remember {
    { scope ->
      when (scope) {
        StorageCleanScope.CHAT_ATTACHMENTS -> Icons.Filled.AttachFile
        StorageCleanScope.STICKERS -> Icons.Filled.SentimentSatisfiedAlt
        StorageCleanScope.ENCRYPTION_KEYS -> Icons.Filled.Key
        StorageCleanScope.OTHER_CACHE -> Icons.Filled.FolderOpen
        StorageCleanScope.SAFE_ALL -> Icons.Filled.Storage
      }
    }
  }

  Scaffold(
    modifier = modifier
      .fillMaxSize()
      .novaGlassAmbientBackground()
      .testTag("settings_storage_manager_screen"),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text("Память и кэш", fontWeight = FontWeight.Bold)
            Text(
              text = "${SettingsStorageHelper.formatBytes(report.totalBytes)} • ${report.totalFileCount} файл(ов)",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("storage_manager_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Назад в настройки",
            )
          }
        },
        actions = {
          IconButton(
            onClick = onRefresh,
            enabled = !isBusy,
            modifier = Modifier.testTag("storage_refresh_button"),
          ) {
            if (isBusy) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
              Icon(Icons.Filled.Refresh, contentDescription = "Пересчитать размер")
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
      )
    },
    bottomBar = {
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f),
        tonalElevation = 4.dp,
        modifier = Modifier
          .fillMaxWidth()
          .windowInsetsPadding(WindowInsets.navigationBars),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = { onClearScope(StorageCleanScope.SAFE_ALL) },
            enabled = !isBusy && report.safeCleanableBytes > 0L,
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("storage_clear_all_button"),
          ) {
            Icon(
              imageVector = if (report.safeCleanableBytes > 0L) Icons.Filled.DeleteSweep else Icons.Filled.CleaningServices,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (report.safeCleanableBytes > 0L) {
                "Очистить кэш (${SettingsStorageHelper.formatBytes(report.safeCleanableBytes)})"
              } else {
                "Кэш уже очищен"
              },
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item(key = "storage_overview_card") {
        NovaGlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Bottom,
            ) {
              Column {
                Text(
                  text = "Использовано локально",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = SettingsStorageHelper.formatBytes(report.totalBytes),
                  style = MaterialTheme.typography.headlineSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
              Surface(
                color = NovaCyan.copy(alpha = 0.14f),
                shape = RoundedCornerShape(50),
              ) {
                Text(
                  text = "Можно очистить: ${SettingsStorageHelper.formatBytes(report.safeCleanableBytes)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = NovaCyan,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }

            // Stacked bar
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            ) {
              report.categories().forEach { cat ->
                if (cat.totalBytes > 0L) {
                  val frac = (cat.totalBytes.toFloat() / total).coerceAtLeast(0.03f)
                  Box(
                    modifier = Modifier
                      .weight(frac)
                      .fillMaxHeight()
                      .background(colorFor(cat.scope)),
                  )
                }
              }
            }

            if (!statusMessage.isNullOrBlank()) {
              Surface(
                color = Color(0xFF10B981).copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.5.dp, Color(0xFF10B981).copy(alpha = 0.45f)),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("storage_status_banner"),
              ) {
                Text(
                  text = statusMessage,
                  style = MaterialTheme.typography.bodySmall,
                  color = Color(0xFF10B981),
                  fontWeight = FontWeight.Medium,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
              }
            }
          }
        }
      }

      items(report.categories(), key = { it.scope.name }) { category ->
        val accent = colorFor(category.scope)
        val isExpanded = expandedScope == category.scope
        val isDestructive = category.scope.isDestructive

        NovaGlassCard(
          accentBorderColor = if (isDestructive) keysColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.primary,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("storage_category_card_${category.scope.name}"),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              NovaGlassIconBadge(icon = iconFor(category.scope), tint = accent)
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = category.scope.labelRu,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = category.scope.descriptionRu,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Column(horizontalAlignment = Alignment.End) {
                Text(
                  text = SettingsStorageHelper.formatBytes(category.totalBytes),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = accent,
                )
                Text(
                  text = "${category.fileCount} файл.",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedButton(
                onClick = {
                  expandedScope = if (isExpanded) null else category.scope
                },
                enabled = category.sampleFiles.isNotEmpty(),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("storage_inspect_${category.scope.name}"),
              ) {
                Icon(
                  imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isExpanded) "Скрыть" else "Файлы (${category.fileCount})", maxLines = 1)
              }
              Button(
                onClick = {
                  if (isDestructive) {
                    pendingDestructiveScope = category.scope
                  } else {
                    onClearScope(category.scope)
                  }
                },
                enabled = !isBusy && category.totalBytes > 0L,
                colors = if (isDestructive) {
                  ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                  )
                } else {
                  ButtonDefaults.buttonColors(
                    containerColor = accent.copy(alpha = 0.18f),
                    contentColor = accent,
                  )
                },
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("storage_clear_${category.scope.name}"),
              ) {
                Icon(
                  imageVector = if (isDestructive) Icons.Filled.Warning else Icons.Filled.DeleteOutline,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Очистить", maxLines = 1)
              }
            }

            AnimatedVisibility(
              visible = isExpanded && category.sampleFiles.isNotEmpty(),
              enter = expandVertically() + fadeIn(),
              exit = shrinkVertically() + fadeOut(),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f))
                  .padding(horizontal = 10.dp, vertical = 6.dp),
              ) {
                category.sampleFiles.forEachIndexed { idx, entry ->
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .heightIn(min = 48.dp)
                      .clickable(enabled = !isDestructive && !isBusy) { onDeleteFile(entry) }
                      .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = entry.name,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = entry.relativePath,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Text(
                      text = SettingsStorageHelper.formatBytes(entry.sizeBytes),
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.SemiBold,
                    )
                    if (!isDestructive) {
                      IconButton(
                        onClick = { onDeleteFile(entry) },
                        enabled = !isBusy,
                        modifier = Modifier.testTag("storage_delete_file_${entry.name}"),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.DeleteOutline,
                          contentDescription = "Удалить ${entry.name}",
                          tint = MaterialTheme.colorScheme.error,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  }
                  if (idx < category.sampleFiles.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  pendingDestructiveScope?.let { targetScope ->
    AlertDialog(
      onDismissRequest = { pendingDestructiveScope = null },
      icon = {
        Icon(
          imageVector = Icons.Filled.Warning,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.error,
        )
      },
      title = { Text("Очистить базы ключей E2EE?") },
      text = {
        Text(
          "Удаление баз ключей шифрования и локального хранилища сбросит локальные ключи сессий и настройки приложения. " +
            "После этого старые зашифрованные сообщения могут потребовать повторного восстановления из облачного бэкапа.",
        )
      },
      confirmButton = {
        Button(
          onClick = {
            pendingDestructiveScope = null
            onClearScope(targetScope)
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
          modifier = Modifier.testTag("storage_confirm_clear_keys_button"),
        ) {
          Text("Всё равно очистить")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDestructiveScope = null }) {
          Text("Отмена")
        }
      },
    )
  }
}
