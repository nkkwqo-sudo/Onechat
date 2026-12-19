package com.example.ui.components

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.audio.VoicePlaybackState
import com.example.audio.VoicePlayerManager
import com.example.data.model.DecryptedMessage
import com.example.data.model.MessageType
import com.example.performance.NovaPerformanceOptimizer
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.discordPressScale
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MediaGridFilter(val labelRu: String) {
  ALL("Все медиа"),
  PHOTOS("Фото"),
  VIDEOS("Видео"),
  DOCUMENTS("Файлы"),
  LINKS("Ссылки"),
  VOICE("Голосовые"),
}

data class SharedChatLinkItem(
  val url: String,
  val domain: String,
  val message: DecryptedMessage,
  val snippet: String,
)

private val SHARED_LINK_REGEX = Regex(
  """(?:https?://|notechat://|novachat://)[^\s<>\]\[(){}"']+""",
  RegexOption.IGNORE_CASE,
)

fun extractSharedLinks(messages: List<DecryptedMessage>): List<SharedChatLinkItem> {
  val seenKeys = HashSet<String>()
  val out = mutableListOf<SharedChatLinkItem>()
  messages.asReversed().forEach { item ->
    val text = item.text
    if (text.isBlank()) return@forEach
    SHARED_LINK_REGEX.findAll(text).forEach { match ->
      val rawUrl = match.value.trimEnd('.', ',', ';', ':', '!', '?', ')')
      if (rawUrl.isBlank()) return@forEach
      val dedupKey = "${item.raw.id}_$rawUrl"
      if (!seenKeys.add(dedupKey)) return@forEach
      val parsedHost = runCatching { Uri.parse(rawUrl).host.orEmpty() }.getOrDefault("")
      val domain = parsedHost.removePrefix("www.").ifBlank {
        rawUrl.substringBefore("://", "link").uppercase(Locale.US)
      }
      out += SharedChatLinkItem(
        url = rawUrl,
        domain = domain,
        message = item,
        snippet = text.trim().take(120),
      )
    }
  }
  return out
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatMediaGridViewer(
  chatTitle: String,
  mediaMessages: List<DecryptedMessage>,
  allMessages: List<DecryptedMessage> = mediaMessages,
  voicePlaybackState: VoicePlaybackState = VoicePlaybackState(),
  onToggleVoicePlayback: (DecryptedMessage) -> Unit = {},
  onResolveMediaFile: suspend (DecryptedMessage) -> Result<File>,
  onOpenImagePreview: (File, String, DecryptedMessage) -> Unit,
  onOpenVideoPlayer: (File, String, DecryptedMessage) -> Unit,
  onOpenSystemFile: (File, String) -> Unit = { _, _ -> },
  onDownloadMedia: (DecryptedMessage) -> Unit = {},
  onJumpToMessage: (DecryptedMessage) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedFilter by remember { mutableStateOf(MediaGridFilter.ALL) }

  val photoCount = remember(mediaMessages) {
    mediaMessages.count { MessageType.fromRaw(it.raw.messageType) == MessageType.IMAGE }
  }
  val videoCount = remember(mediaMessages) {
    mediaMessages.count {
      val kind = MessageType.fromRaw(it.raw.messageType)
      kind == MessageType.VIDEO || kind == MessageType.VIDEO_NOTE
    }
  }
  val documentMessages = remember(allMessages) {
    allMessages.filter { MessageType.fromRaw(it.raw.messageType) == MessageType.FILE }.asReversed()
  }
  val voiceMessages = remember(allMessages) {
    allMessages.filter { MessageType.fromRaw(it.raw.messageType) == MessageType.VOICE }.asReversed()
  }
  val linkItems = remember(allMessages) {
    extractSharedLinks(allMessages)
  }

  val filteredMedia = remember(mediaMessages, selectedFilter) {
    when (selectedFilter) {
      MediaGridFilter.ALL -> mediaMessages
      MediaGridFilter.PHOTOS -> mediaMessages.filter {
        MessageType.fromRaw(it.raw.messageType) == MessageType.IMAGE
      }
      MediaGridFilter.VIDEOS -> mediaMessages.filter {
        val kind = MessageType.fromRaw(it.raw.messageType)
        kind == MessageType.VIDEO || kind == MessageType.VIDEO_NOTE
      }
      else -> emptyList()
    }
  }

  val totalSharedCount = mediaMessages.size + documentMessages.size + linkItems.size + voiceMessages.size

  Scaffold(
    modifier = modifier
      .fillMaxSize()
      .testTag("chat_media_grid_viewer"),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface,
        ),
        navigationIcon = {
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("close_media_grid_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Вернуться в чат",
            )
          }
        },
        title = {
          Column {
            Text(
              text = "Общие материалы",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "$chatTitle • $totalSharedCount эл.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
      )
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .navigationBarsPadding(),
    ) {
      LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(MediaGridFilter.entries) { filter ->
          val count = when (filter) {
            MediaGridFilter.ALL -> mediaMessages.size
            MediaGridFilter.PHOTOS -> photoCount
            MediaGridFilter.VIDEOS -> videoCount
            MediaGridFilter.DOCUMENTS -> documentMessages.size
            MediaGridFilter.LINKS -> linkItems.size
            MediaGridFilter.VOICE -> voiceMessages.size
          }
          val isSelected = selectedFilter == filter
          val chipInteraction = remember(filter) { MutableInteractionSource() }
          Surface(
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .discordPressScale(chipInteraction, pressedScale = 0.96f)
              .clip(RoundedCornerShape(12.dp))
              .clickable(
                interactionSource = chipInteraction,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = { selectedFilter = filter },
              )
              .testTag("media_grid_filter_${filter.name}"),
          ) {
            Text(
              text = "${filter.labelRu} ($count)",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
              color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

      when (selectedFilter) {
        MediaGridFilter.DOCUMENTS -> {
          if (documentMessages.isEmpty()) {
            SharedEmptyPlaceholder(
              icon = Icons.Filled.Description,
              title = "В этом чате пока нет файлов",
              subtitle = "Документы, архивы и PDF-файлы появятся здесь автоматически",
            )
          } else {
            LazyColumn(
              contentPadding = PaddingValues(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier
                .fillMaxSize()
                .testTag("chat_shared_documents_list"),
            ) {
              items(
                items = documentMessages,
                key = { "doc_${it.raw.id.ifBlank { "${it.raw.senderId}_${it.raw.createdAt?.seconds}" }}" },
              ) { item ->
                SharedDocumentRow(
                  message = item,
                  onResolveMediaFile = onResolveMediaFile,
                  onOpenSystemFile = onOpenSystemFile,
                  onDownloadMedia = { onDownloadMedia(item) },
                  onJumpToMessage = { onJumpToMessage(item) },
                )
              }
            }
          }
        }

        MediaGridFilter.LINKS -> {
          if (linkItems.isEmpty()) {
            SharedEmptyPlaceholder(
              icon = Icons.Filled.Link,
              title = "Ссылки ещё не отправлялись",
              subtitle = "Веб-адреса и ссылки-приглашения Notechat из сообщений появятся здесь",
            )
          } else {
            LazyColumn(
              contentPadding = PaddingValues(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier
                .fillMaxSize()
                .testTag("chat_shared_links_list"),
            ) {
              items(
                items = linkItems,
                key = { "lnk_${it.message.raw.id}_${it.url.hashCode()}" },
              ) { link ->
                SharedLinkRow(
                  item = link,
                  onJumpToMessage = { onJumpToMessage(link.message) },
                )
              }
            }
          }
        }

        MediaGridFilter.VOICE -> {
          if (voiceMessages.isEmpty()) {
            SharedEmptyPlaceholder(
              icon = Icons.Filled.Mic,
              title = "Нет голосовых сообщений",
              subtitle = "Зашифрованные голосовые заметки этого чата будут собраны в одном списке",
            )
          } else {
            LazyColumn(
              contentPadding = PaddingValues(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier
                .fillMaxSize()
                .testTag("chat_shared_voice_list"),
            ) {
              items(
                items = voiceMessages,
                key = { "voice_${it.raw.id.ifBlank { "${it.raw.senderId}_${it.raw.createdAt?.seconds}" }}" },
              ) { item ->
                SharedVoiceRow(
                  message = item,
                  playbackState = voicePlaybackState,
                  onTogglePlay = { onToggleVoicePlayback(item) },
                  onJumpToMessage = { onJumpToMessage(item) },
                )
              }
            }
          }
        }

        else -> {
          if (filteredMedia.isEmpty()) {
            SharedEmptyPlaceholder(
              icon = when (selectedFilter) {
                MediaGridFilter.PHOTOS -> Icons.Filled.Image
                MediaGridFilter.VIDEOS -> Icons.Filled.Videocam
                else -> Icons.Filled.PhotoLibrary
              },
              title = when (selectedFilter) {
                MediaGridFilter.PHOTOS -> "В этом чате пока нет фотографий"
                MediaGridFilter.VIDEOS -> "В этом чате пока нет видео"
                else -> "В этом чате пока нет фото и видео"
              },
              subtitle = "Отправленные и полученные изображения, GIF и видео автоматически появятся в этой сетке",
            )
          } else {
            LazyVerticalGrid(
              columns = GridCells.Fixed(3),
              contentPadding = PaddingValues(4.dp),
              horizontalArrangement = Arrangement.spacedBy(3.dp),
              verticalArrangement = Arrangement.spacedBy(3.dp),
              modifier = Modifier
                .fillMaxSize()
                .testTag("chat_media_grid_list"),
            ) {
              items(
                items = filteredMedia,
                key = { it.raw.id.ifBlank { "${it.raw.senderId}_${it.raw.createdAt?.seconds}" } },
              ) { item ->
                MediaGridTile(
                  message = item,
                  onResolveMediaFile = onResolveMediaFile,
                  onOpenImagePreview = onOpenImagePreview,
                  onOpenVideoPlayer = onOpenVideoPlayer,
                  onLongPress = { onJumpToMessage(item) },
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
private fun SharedEmptyPlaceholder(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(24.dp)
      .testTag("chat_media_grid_empty"),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(52.dp),
      )
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun SharedDocumentRow(
  message: DecryptedMessage,
  onResolveMediaFile: suspend (DecryptedMessage) -> Result<File>,
  onOpenSystemFile: (File, String) -> Unit,
  onDownloadMedia: () -> Unit,
  onJumpToMessage: () -> Unit,
) {
  val msg = message.raw
  val scope = rememberCoroutineScope()
  var isResolving by remember(msg.id) { mutableStateOf(false) }
  val fileName = msg.mediaFileName.ifBlank { "Документ Notechat" }
  val sizeLabel = formatReadableSize(msg.mediaSizeBytes)
  val dateLabel = remember(msg.createdAt) {
    val ms = msg.createdAt?.toDate()?.time ?: 0L
    if (ms > 0L) SimpleDateFormat("dd MMM, HH:mm", Locale.forLanguageTag("ru")).format(Date(ms)) else ""
  }

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainer,
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable(enabled = !isResolving) {
        scope.launch {
          isResolving = true
          onResolveMediaFile(message)
            .onSuccess { file -> onOpenSystemFile(file, msg.mediaMimeType) }
          isResolving = false
        }
      }
      .testTag("shared_doc_item_${msg.id}"),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(NovaCyan.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        if (isResolving) {
          CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = NovaCyan)
        } else {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.InsertDriveFile,
            contentDescription = null,
            tint = NovaCyan,
          )
        }
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = fileName,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (msg.encrypted) {
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = "E2EE",
              tint = NovaCyan,
              modifier = Modifier.size(12.dp),
            )
          }
          Text(
            text = listOfNotNull(
              sizeLabel.takeIf { it.isNotBlank() },
              msg.senderName.takeIf { it.isNotBlank() },
              dateLabel.takeIf { it.isNotBlank() },
            ).joinToString(" • "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      IconButton(
        onClick = onDownloadMedia,
        modifier = Modifier.testTag("shared_doc_download_${msg.id}"),
      ) {
        Icon(
          imageVector = Icons.Filled.Download,
          contentDescription = "Сохранить файл",
          tint = NovaCyan,
        )
      }
      IconButton(onClick = onJumpToMessage) {
        Icon(
          imageVector = Icons.Filled.OpenInNew,
          contentDescription = "Перейти к сообщению",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun SharedLinkRow(
  item: SharedChatLinkItem,
  onJumpToMessage: () -> Unit,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  var copied by remember(item.url) { mutableStateOf(false) }

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainer,
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable {
        runCatching {
          context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(item.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
          )
        }
      }
      .testTag("shared_link_item_${item.message.raw.id}"),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Link,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = item.domain,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = item.url,
          style = MaterialTheme.typography.bodySmall,
          color = NovaCyan,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (item.message.raw.senderName.isNotBlank()) {
          Text(
            text = "${item.message.raw.senderName}: ${item.snippet}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      IconButton(
        onClick = {
          clipboard.setText(AnnotatedString(item.url))
          copied = true
        },
      ) {
        Icon(
          imageVector = Icons.Filled.ContentCopy,
          contentDescription = "Скопировать ссылку",
          tint = if (copied) NovaCyan else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      IconButton(onClick = onJumpToMessage) {
        Icon(
          imageVector = Icons.Filled.OpenInNew,
          contentDescription = "Перейти к сообщению",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun SharedVoiceRow(
  message: DecryptedMessage,
  playbackState: VoicePlaybackState,
  onTogglePlay: () -> Unit,
  onJumpToMessage: () -> Unit,
) {
  val msg = message.raw
  val isActive = playbackState.activeMessageId == msg.id
  val isPlaying = isActive && playbackState.isPlaying
  val isLoading = isActive && playbackState.isLoading
  val durationText = VoicePlayerManager.formatDuration(
    if (isActive && playbackState.currentPositionMs > 0L) playbackState.currentPositionMs else msg.mediaDurationMs,
  )

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainer,
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onTogglePlay)
      .testTag("shared_voice_item_${msg.id}"),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      IconButton(
        onClick = onTogglePlay,
        modifier = Modifier
          .size(44.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
      ) {
        if (isLoading) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        } else {
          Icon(
            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = if (isPlaying) "Пауза" else "Воспроизвести",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.GraphicEq,
            contentDescription = null,
            tint = NovaCyan,
            modifier = Modifier.size(15.dp),
          )
          Text(
            text = "${msg.senderName.ifBlank { "Голосовое" }} • $durationText",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (msg.encrypted) {
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = "E2EE",
              tint = NovaCyan,
              modifier = Modifier.size(12.dp),
            )
          }
        }
        val bars = msg.mediaWaveform.ifEmpty { listOf(22, 46, 68, 34, 82, 50, 62, 38, 72, 44) }
        val progress = if (isActive) playbackState.progressFraction else 0f
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(16.dp),
          horizontalArrangement = Arrangement.spacedBy(2.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          bars.take(24).forEachIndexed { idx, amp ->
            val filled = (idx.toFloat() / 24f) <= progress
            Box(
              modifier = Modifier
                .weight(1f)
                .height(((amp.coerceIn(15, 100) / 100f) * 14f).dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                  if (filled) NovaCyan else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                ),
            )
          }
        }
      }
      IconButton(onClick = onJumpToMessage) {
        Icon(
          imageVector = Icons.Filled.OpenInNew,
          contentDescription = "Перейти к сообщению",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

private fun formatReadableSize(bytes: Long): String {
  if (bytes <= 0L) return ""
  return when {
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f МБ", bytes / (1024f * 1024f))
    bytes >= 1024L -> "${bytes / 1024L} КБ"
    else -> "$bytes Б"
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaGridTile(
  message: DecryptedMessage,
  onResolveMediaFile: suspend (DecryptedMessage) -> Result<File>,
  onOpenImagePreview: (File, String, DecryptedMessage) -> Unit,
  onOpenVideoPlayer: (File, String, DecryptedMessage) -> Unit,
  onLongPress: () -> Unit,
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val msg = message.raw
  val kind = MessageType.fromRaw(msg.messageType)
  val isVideo = kind == MessageType.VIDEO || kind == MessageType.VIDEO_NOTE
  val displayTitle = msg.mediaFileName.ifBlank {
    when (kind) {
      MessageType.IMAGE -> if (msg.isGifMessage) "animation.gif" else "Фотография.jpg"
      MessageType.VIDEO -> "Видео.mp4"
      MessageType.VIDEO_NOTE -> "Видеокружок.mp4"
      else -> "Медиа"
    }
  }

  var resolvedFile by remember(msg.id) { mutableStateOf<File?>(null) }
  var videoThumb by remember(msg.id) { mutableStateOf<Bitmap?>(null) }
  var isLoading by remember(msg.id) { mutableStateOf(false) }
  var loadFailed by remember(msg.id) { mutableStateOf(false) }
  var openTrigger by remember(msg.id) { mutableIntStateOf(0) }
  val tileInteraction = remember(msg.id) { MutableInteractionSource() }

  LaunchedEffect(msg.id) {
    val shouldPreload = kind == MessageType.IMAGE ||
      msg.mediaInlineBase64.isNotBlank() ||
      msg.mediaSizeBytes in 1L..(4L * 1024L * 1024L)
    if (shouldPreload) {
      isLoading = true
      loadFailed = false
      onResolveMediaFile(message)
        .onSuccess { file ->
          resolvedFile = file
          if (isVideo) {
            videoThumb = withContext(NovaPerformanceOptimizer.mediaDispatcher) {
              extractVideoFrameThumbnail(file)
            }
          }
        }
        .onFailure { loadFailed = true }
      isLoading = false
    }
  }

  LaunchedEffect(openTrigger) {
    if (openTrigger <= 0) return@LaunchedEffect
    val existing = resolvedFile
    if (existing != null && existing.exists() && existing.length() > 0L) {
      if (isVideo) onOpenVideoPlayer(existing, displayTitle, message)
      else onOpenImagePreview(existing, displayTitle, message)
      return@LaunchedEffect
    }
    isLoading = true
    loadFailed = false
    onResolveMediaFile(message)
      .onSuccess { file ->
        resolvedFile = file
        if (isVideo) {
          if (videoThumb == null) {
            videoThumb = withContext(NovaPerformanceOptimizer.mediaDispatcher) {
              extractVideoFrameThumbnail(file)
            }
          }
          onOpenVideoPlayer(file, displayTitle, message)
        } else {
          onOpenImagePreview(file, displayTitle, message)
        }
      }
      .onFailure { loadFailed = true }
    isLoading = false
  }

  Box(
    modifier = Modifier
      .aspectRatio(1f)
      .discordPressScale(tileInteraction, pressedScale = 0.96f)
      .clip(RoundedCornerShape(8.dp))
      .background(
        if (isVideo) Color(0xFF0F172A)
        else MaterialTheme.colorScheme.surfaceContainerHigh,
      )
      .combinedClickable(
        interactionSource = tileInteraction,
        indication = androidx.compose.foundation.LocalIndication.current,
        onClick = { openTrigger++ },
        onLongClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onLongPress()
        },
      )
      .testTag("media_grid_item_${msg.id}"),
    contentAlignment = Alignment.Center,
  ) {
    if (!isVideo) {
      val file = resolvedFile
      if (file != null) {
        AsyncImage(
          model = file,
          imageLoader = NovaGifImageLoader.get(context),
          contentDescription = if (msg.isGifMessage) "GIF: $displayTitle" else "Фото: $displayTitle",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      } else if (loadFailed) {
        Icon(
          imageVector = Icons.Filled.BrokenImage,
          contentDescription = "Фото недоступно",
          tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
          modifier = Modifier.size(28.dp),
        )
      } else {
        Icon(
          imageVector = Icons.Filled.Image,
          contentDescription = displayTitle,
          tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
          modifier = Modifier.size(28.dp),
        )
      }

      if (msg.isGifMessage) {
        Surface(
          color = Color.Black.copy(alpha = 0.7f),
          shape = RoundedCornerShape(6.dp),
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(6.dp),
        ) {
          Text(
            text = "GIF",
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = NovaCyan,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }
    } else {
      val thumb = videoThumb
      if (thumb != null) {
        Image(
          bitmap = thumb.asImageBitmap(),
          contentDescription = "Видео: $displayTitle",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(Color.Black.copy(alpha = 0.1f), Color.Black.copy(alpha = 0.48f)),
              ),
            ),
        )
      } else {
        Icon(
          imageVector = Icons.Filled.Videocam,
          contentDescription = "Видео: $displayTitle",
          tint = Color.White.copy(alpha = 0.35f),
          modifier = Modifier.size(30.dp),
        )
      }

      if (!isLoading) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.58f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = "Воспроизвести видео",
            tint = Color.White,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      val durationText = when {
        msg.mediaDurationMs > 0L -> VoicePlayerManager.formatDuration(msg.mediaDurationMs)
        kind == MessageType.VIDEO_NOTE -> "Кружок"
        else -> "Видео"
      }
      Surface(
        color = Color.Black.copy(alpha = 0.72f),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(6.dp),
      ) {
        Text(
          text = durationText,
          style = MaterialTheme.typography.labelSmall,
          fontSize = 10.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color.White,
          modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
        )
      }
    }

    if (isLoading) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.25f)),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator(
          modifier = Modifier.size(22.dp),
          strokeWidth = 2.dp,
          color = NovaCyan,
        )
      }
    }
  }
}
