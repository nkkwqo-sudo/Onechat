package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.audio.VoicePlayerManager
import com.example.data.model.AudioAttachmentHelper
import com.example.data.model.DecryptedMessage
import com.example.data.model.MessageType
import com.example.performance.NovaPerformanceOptimizer
import com.example.ui.theme.NovaCyan
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun MediaAttachmentPickerSheetContent(
  onPickPhoto: () -> Unit,
  onPickVideo: () -> Unit,
  onPickFile: () -> Unit,
  onCreatePoll: (() -> Unit)? = null,
  onOpenPollTemplates: (() -> Unit)? = null,
  encryptMessagesEnabled: Boolean = false,
  onOpenCamera: (() -> Unit)? = null,
  onPickFromLocalStorage: (() -> Unit)? = null,
  onPickAudio: (() -> Unit)? = null,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .imePadding()
      .navigationBarsPadding()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = "Прикрепить медиа или файл",
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = if (encryptMessagesEnabled) {
        "Фото, видео (до 1.5 мин), файлы и подписи шифруются AES-256-GCM перед отправкой в Firebase."
      } else {
        "Фото, видео (до 1.5 мин) и файлы до 1 ГБ шифруются AES-256-GCM перед загрузкой в Firebase."
      },
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (onOpenCamera != null) {
      MediaPickerOptionRow(
        icon = Icons.Filled.PhotoCamera,
        title = "Камера • Фото и Видео",
        subtitle = "Снять фото или видео (до 1.5 мин) прямо в чат",
        accent = NovaCyan,
        testTag = "attach_camera_option",
        onClick = onOpenCamera,
      )
    }
    MediaPickerOptionRow(
      icon = Icons.Filled.Image,
      title = "Фотография или GIF",
      subtitle = "Выбрать изображение до 1 ГБ из галереи",
      accent = Color(0xFF06B6D4),
      testTag = "attach_photo_option",
      onClick = onPickPhoto,
    )
    MediaPickerOptionRow(
      icon = Icons.Filled.Videocam,
      title = "Видео",
      subtitle = "Отправить видеоролик до 1.5 мин и до 1 ГБ",
      accent = Color(0xFF8B5CF6),
      testTag = "attach_video_option",
      onClick = onPickVideo,
    )
    if (onPickFromLocalStorage != null) {
      MediaPickerOptionRow(
        icon = Icons.Filled.FolderOpen,
        title = "Память устройства (фото и видео)",
        subtitle = "Обзор папок Загрузки, DCIM и SD-карты",
        accent = Color(0xFF3B82F6),
        testTag = "attach_local_storage_option",
        onClick = onPickFromLocalStorage,
      )
    }
    if (onPickAudio != null) {
      MediaPickerOptionRow(
        icon = Icons.Filled.MusicNote,
        title = "Музыка / Аудиофайл",
        subtitle = "MP3, M4A, FLAC, OGG — воспроизведение в плеере",
        accent = Color(0xFFEC4899),
        testTag = "attach_audio_option",
        onClick = onPickAudio,
      )
    }
    MediaPickerOptionRow(
      icon = Icons.Filled.AttachFile,
      title = "Любой файл или документ",
      subtitle = "PDF, архивы, таблицы, аудио и другие файлы до 1 ГБ",
      accent = Color(0xFF10B981),
      testTag = "attach_file_option",
      onClick = onPickFile,
    )
    if (onCreatePoll != null) {
      MediaPickerOptionRow(
        icon = Icons.Filled.Poll,
        title = "Создать опрос",
        subtitle = "Голосование с результатами в реальном времени",
        accent = Color(0xFFF59E0B),
        testTag = "attach_poll_option",
        onClick = onCreatePoll,
      )
    }
    if (onOpenPollTemplates != null) {
      MediaPickerOptionRow(
        icon = Icons.Filled.Poll,
        title = "Шаблоны опросов",
        subtitle = "Готовые сценарии для групп и каналов в один тап",
        accent = NovaCyan,
        testTag = "attach_poll_templates_option",
        onClick = onOpenPollTemplates,
      )
    }
    Spacer(modifier = Modifier.height(12.dp))
  }
}

@Composable
private fun MediaPickerOptionRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  accent: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(46.dp)
          .clip(CircleShape)
          .background(accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(imageVector = icon, contentDescription = title, tint = accent)
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaMessageBubbleContent(
  message: DecryptedMessage,
  isMine: Boolean,
  textColor: Color,
  onResolveMediaFile: suspend (DecryptedMessage) -> Result<File>,
  onOpenImagePreview: (File, String) -> Unit,
  onOpenVideoPlayer: (File, String) -> Unit,
  onOpenSystemFile: (File, String) -> Unit,
  onDownloadMedia: ((DecryptedMessage) -> Unit)? = null,
  onLongPress: (() -> Unit)? = null,
  activeMusicTrackId: String? = null,
  isMusicPlaying: Boolean = false,
  musicProgressFraction: Float = 0f,
  onPlayAudioAttachment: ((DecryptedMessage) -> Unit)? = null,
  imageOverlayFooter: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? = null,
) {
  val msg = message.raw
  val kind = MessageType.fromRaw(msg.messageType)
  val fileName = msg.mediaFileName.ifBlank {
    when (kind) {
      MessageType.IMAGE -> "Фотография.jpg"
      MessageType.VIDEO -> "Видео.mp4"
      MessageType.VIDEO_NOTE -> "Видеокружок.mp4"
      else -> "Документ"
    }
  }
  val sizeLabel = formatMediaBytes(msg.mediaSizeBytes)

  when (kind) {
    MessageType.IMAGE -> {
      var localImageFile by remember(msg.id) { mutableStateOf<File?>(null) }
      var loadFailed by remember(msg.id) { mutableStateOf(false) }

      LaunchedEffect(msg.id) {
        onResolveMediaFile(message)
          .onSuccess { localImageFile = it }
          .onFailure { loadFailed = true }
      }

      Box(
        modifier = Modifier
          .widthIn(min = 200.dp, max = 264.dp)
          .height(if (msg.isGifMessage) 196.dp else 210.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(
            if (isMine) Color.Black.copy(alpha = 0.22f)
            else MaterialTheme.colorScheme.surfaceContainerHighest,
          )
          .combinedClickable(
            enabled = localImageFile != null || onLongPress != null,
            onClick = { localImageFile?.let { onOpenImagePreview(it, fileName) } },
            onLongClick = onLongPress,
          )
          .testTag("media_image_card_${msg.id}"),
        contentAlignment = Alignment.Center,
      ) {
        val imgFile = localImageFile
        val context = LocalContext.current
        if (imgFile != null) {
          AsyncImage(
            model = imgFile,
            imageLoader = NovaGifImageLoader.get(context),
            contentDescription = if (msg.isGifMessage) "GIF: $fileName" else "Фотография: $fileName",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          if (msg.isGifMessage) {
            Surface(
              color = Color.Black.copy(alpha = 0.58f),
              shape = RoundedCornerShape(50),
              modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .testTag("gif_badge_${msg.id}"),
            ) {
              Text(
                text = "GIF",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }
          if (onDownloadMedia != null) {
            IconButton(
              onClick = { onDownloadMedia(message) },
              modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(2.dp)
                .testTag("download_media_${msg.id}"),
            ) {
              Surface(
                color = Color.Black.copy(alpha = 0.48f),
                shape = CircleShape,
                modifier = Modifier.size(30.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = "Скачать изображение",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
          }
        } else if (loadFailed) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              Icons.Filled.Image,
              contentDescription = null,
              tint = textColor.copy(alpha = 0.7f),
              modifier = Modifier.size(34.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Фото недоступно",
              style = MaterialTheme.typography.labelSmall,
              color = textColor.copy(alpha = 0.8f),
            )
          }
        } else {
          CircularProgressIndicator(
            modifier = Modifier.size(28.dp),
            strokeWidth = 2.5.dp,
            color = if (isMine) Color.White else NovaCyan,
          )
        }
        imageOverlayFooter?.invoke(this)
      }
    }

    MessageType.VIDEO -> {
      var localVideoFile by remember(msg.id) { mutableStateOf<File?>(null) }
      var thumbBitmap by remember(msg.id) { mutableStateOf<Bitmap?>(null) }
      var isDecrypting by remember(msg.id) { mutableStateOf(false) }
      var loadError by remember(msg.id) { mutableStateOf<String?>(null) }
      var requestPlay by remember(msg.id) { mutableIntStateOf(0) }

      // Preload thumbnail for inline or already-cached videos so cards show an instant preview frame
      LaunchedEffect(msg.id) {
        if (msg.mediaInlineBase64.isNotBlank() || msg.mediaSizeBytes <= 4L * 1024L * 1024L) {
          isDecrypting = true
          onResolveMediaFile(message)
            .onSuccess { file ->
              localVideoFile = file
              thumbBitmap = withContext(NovaPerformanceOptimizer.mediaDispatcher) {
                extractVideoFrameThumbnail(file)
              }
            }
            .onFailure { err ->
              loadError = err.localizedMessage ?: "Видео недоступно"
            }
          isDecrypting = false
        }
      }

      LaunchedEffect(requestPlay) {
        if (requestPlay > 0) {
          val existing = localVideoFile
          if (existing != null && existing.exists() && existing.length() > 0L) {
            onOpenVideoPlayer(existing, fileName)
          } else {
            isDecrypting = true
            loadError = null
            onResolveMediaFile(message)
              .onSuccess { file ->
                localVideoFile = file
                if (thumbBitmap == null) {
                  thumbBitmap = withContext(NovaPerformanceOptimizer.mediaDispatcher) {
                    extractVideoFrameThumbnail(file)
                  }
                }
                onOpenVideoPlayer(file, fileName)
              }
              .onFailure { err ->
                loadError = err.localizedMessage ?: "Не удалось загрузить видео"
              }
            isDecrypting = false
          }
        }
      }

      val durText = if (msg.mediaDurationMs > 0L) {
        VoicePlayerManager.formatDuration(msg.mediaDurationMs)
      } else {
        ""
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
          modifier = Modifier
            .widthIn(min = 210.dp, max = 260.dp)
            .height(158.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0F172A))
            .combinedClickable(
              onClick = { requestPlay++ },
              onLongClick = onLongPress,
            )
            .testTag("media_video_card_${msg.id}"),
          contentAlignment = Alignment.Center,
        ) {
          val thumb = thumbBitmap
          if (thumb != null) {
            Image(
              bitmap = thumb.asImageBitmap(),
              contentDescription = "Видео: $fileName",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.24f)),
            )
          }

          when {
            isDecrypting -> {
              CircularProgressIndicator(
                modifier = Modifier.size(30.dp),
                strokeWidth = 2.5.dp,
                color = NovaCyan,
              )
            }
            loadError != null -> {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Refresh,
                  contentDescription = "Повторить загрузку видео",
                  tint = Color.White,
                  modifier = Modifier.size(28.dp),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = loadError ?: "Ошибка загрузки",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.9f),
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            else -> {
              Box(
                modifier = Modifier
                  .size(54.dp)
                  .clip(CircleShape)
                  .background(Color.Black.copy(alpha = 0.56f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Filled.PlayArrow,
                  contentDescription = "Воспроизвести видео",
                  tint = Color.White,
                  modifier = Modifier.size(32.dp),
                )
              }
            }
          }

          Row(
            modifier = Modifier
              .align(Alignment.TopStart)
              .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Surface(
              color = Color.Black.copy(alpha = 0.58f),
              shape = RoundedCornerShape(50),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Videocam,
                  contentDescription = null,
                  tint = NovaCyan,
                  modifier = Modifier.size(12.dp),
                )
                Text(
                  text = if (durText.isNotBlank()) durText else "Видео",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.widthIn(min = 210.dp, max = 260.dp),
        ) {
          Text(
            text = "$fileName${if (sizeLabel.isNotBlank()) " • $sizeLabel" else ""}",
            style = MaterialTheme.typography.labelSmall,
            color = if (isMine) Color.White.copy(alpha = 0.85f) else textColor.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          if (onDownloadMedia != null) {
            IconButton(
              onClick = { onDownloadMedia(message) },
              modifier = Modifier.size(28.dp).testTag("download_media_${msg.id}"),
            ) {
              Icon(
                imageVector = Icons.Filled.Download,
                contentDescription = "Скачать видео",
                tint = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }
    }

    else -> {
      // FILE / Document or Playable Telegram/VK Audio Attachment
      var isDecrypting by remember(msg.id) { mutableStateOf(false) }
      var requestOpen by remember(msg.id) { mutableStateOf(false) }
      val isAudioTrack = remember(msg.mediaMimeType, fileName) {
        AudioAttachmentHelper.isAudioAttachment(msg.mediaMimeType, fileName)
      }
      val trackId = "chat_${msg.id}"
      val isThisTrackActive = isAudioTrack && activeMusicTrackId == trackId

      LaunchedEffect(requestOpen) {
        if (requestOpen) {
          isDecrypting = true
          onResolveMediaFile(message)
            .onSuccess { file -> onOpenSystemFile(file, msg.mediaMimeType.ifBlank { "*/*" }) }
          isDecrypting = false
          requestOpen = false
        }
      }

      if (isAudioTrack) {
        val (trackTitle, trackArtist) = remember(fileName) {
          AudioAttachmentHelper.parseTitleAndArtist(fileName)
        }
        val subtitleText = buildString {
          append(trackArtist)
          if (msg.mediaDurationMs > 0L) {
            append(" • ")
            append(VoicePlayerManager.formatDuration(msg.mediaDurationMs))
          } else if (sizeLabel.isNotBlank()) {
            append(" • ")
            append(sizeLabel)
          }
        }

        Surface(
          color = if (isMine) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .widthIn(min = 224.dp, max = 276.dp)
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
              onClick = {
                if (onPlayAudioAttachment != null) onPlayAudioAttachment(message)
                else requestOpen = true
              },
              onLongClick = onLongPress,
            )
            .testTag("media_audio_card_${msg.id}"),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                color = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
                shape = CircleShape,
                modifier = Modifier
                  .size(44.dp)
                  .clip(CircleShape)
                  .clickable {
                    if (onPlayAudioAttachment != null) onPlayAudioAttachment(message)
                    else requestOpen = true
                  }
                  .testTag("media_audio_play_${msg.id}"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  if (isDecrypting) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(18.dp),
                      strokeWidth = 2.dp,
                      color = if (isMine) MaterialTheme.colorScheme.primary else Color.White,
                    )
                  } else {
                    Icon(
                      imageVector = if (isThisTrackActive && isMusicPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                      contentDescription = if (isThisTrackActive && isMusicPlaying) "Пауза" else "Играть трек",
                      tint = if (isMine) MaterialTheme.colorScheme.primary else Color.White,
                      modifier = Modifier.size(24.dp),
                    )
                  }
                }
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = trackTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = textColor,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                  if (msg.encrypted) {
                    Icon(
                      Icons.Filled.Lock,
                      contentDescription = "E2EE",
                      tint = if (isMine) Color.White.copy(alpha = 0.78f) else NovaCyan,
                      modifier = Modifier.size(11.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                  }
                  Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMine) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              if (onDownloadMedia != null) {
                IconButton(
                  onClick = { onDownloadMedia(message) },
                  modifier = Modifier.size(34.dp).testTag("download_media_${msg.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = "Скачать аудио",
                    tint = if (isMine) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
            if (isThisTrackActive) {
              LinearProgressIndicator(
                progress = { musicProgressFraction },
                color = if (isMine) Color.White else NovaCyan,
                trackColor = if (isMine) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(3.dp)
                  .clip(RoundedCornerShape(50)),
              )
            }
          }
        }
      } else {
        Surface(
          color = if (isMine) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .widthIn(min = 210.dp, max = 260.dp)
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
              onClick = { requestOpen = true },
              onLongClick = onLongPress,
            )
            .testTag("media_file_card_${msg.id}"),
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isMine) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
              contentAlignment = Alignment.Center,
            ) {
              if (isDecrypting) {
                CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  strokeWidth = 2.dp,
                  color = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
                )
              } else {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.InsertDriveFile,
                  contentDescription = "Открыть файл",
                  tint = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
                )
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = fileName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                if (msg.encrypted) {
                  Icon(
                    Icons.Filled.Lock,
                    contentDescription = "E2EE",
                    tint = if (isMine) Color.White.copy(alpha = 0.78f) else NovaCyan,
                    modifier = Modifier.size(11.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                  text = "Файл${if (sizeLabel.isNotBlank()) " • $sizeLabel" else ""}",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isMine) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            if (onDownloadMedia != null) {
              IconButton(
                onClick = { onDownloadMedia(message) },
                modifier = Modifier.size(36.dp).testTag("download_media_${msg.id}"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Download,
                  contentDescription = "Скачать файл",
                  tint = if (isMine) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
              }
            } else {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "Открыть",
                tint = if (isMine) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun FullScreenImagePreviewDialog(
  file: File,
  title: String,
  onDismiss: () -> Unit,
  onOpenExternal: () -> Unit,
  onDownload: (() -> Unit)? = null,
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    var zoomScale by remember(file.absolutePath) { mutableFloatStateOf(1f) }
    var panOffset by remember(file.absolutePath) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    fun clampOffset(offset: Offset, scale: Float): Offset {
      if (scale <= 1.01f || containerSize.width == 0 || containerSize.height == 0) return Offset.Zero
      val maxX = (containerSize.width * (scale - 1f)) / 2f
      val maxY = (containerSize.height * (scale - 1f)) / 2f
      return Offset(
        x = offset.x.coerceIn(-maxX, maxX),
        y = offset.y.coerceIn(-maxY, maxY),
      )
    }

    fun applyScale(nextScale: Float) {
      val clamped = nextScale.coerceIn(1f, 5f)
      zoomScale = clamped
      panOffset = clampOffset(panOffset, clamped)
    }

    Surface(
      color = Color.Black.copy(alpha = 0.96f),
      modifier = Modifier
        .fillMaxSize()
        .testTag("fullscreen_image_preview_dialog"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .systemBarsPadding()
          .padding(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = title,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          if (onDownload != null) {
            IconButton(onClick = onDownload) {
              Icon(Icons.Filled.Download, contentDescription = "Скачать", tint = Color.White)
            }
          }
          IconButton(onClick = onOpenExternal) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Открыть", tint = Color.White)
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = Color.White)
          }
        }
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .clipToBounds()
            .onSizeChanged { containerSize = it }
            .pointerInput(file.absolutePath) {
              detectTapGestures(
                onDoubleTap = {
                  if (zoomScale > 1.2f) applyScale(1f) else applyScale(2.5f)
                },
              )
            }
            .pointerInput(file.absolutePath) {
              detectTransformGestures { _, pan, zoom, _ ->
                val nextScale = (zoomScale * zoom).coerceIn(1f, 5f)
                val nextOffset = if (nextScale > 1.01f) {
                  clampOffset(panOffset + pan, nextScale)
                } else {
                  Offset.Zero
                }
                zoomScale = nextScale
                panOffset = nextOffset
              }
            }
            .testTag("photo_preview_zoom_canvas"),
          contentAlignment = Alignment.Center,
        ) {
          val previewContext = LocalContext.current
          AsyncImage(
            model = file,
            imageLoader = NovaGifImageLoader.get(previewContext),
            contentDescription = title,
            contentScale = ContentScale.Fit,
            modifier = Modifier
              .fillMaxSize()
              .graphicsLayer {
                scaleX = zoomScale
                scaleY = zoomScale
                translationX = panOffset.x
                translationY = panOffset.y
              },
          )

          Surface(
            color = Color.Black.copy(alpha = 0.56f),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .padding(bottom = 12.dp)
              .testTag("photo_zoom_controls"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(2.dp),
              modifier = Modifier.padding(horizontal = 4.dp),
            ) {
              IconButton(
                onClick = { applyScale(zoomScale - 0.5f) },
                enabled = zoomScale > 1.01f,
                modifier = Modifier.testTag("photo_zoom_out_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Remove,
                  contentDescription = "Отдалить фото",
                  tint = if (zoomScale > 1.01f) Color.White else Color.White.copy(alpha = 0.35f),
                )
              }
              TextButton(
                onClick = { applyScale(1f) },
                modifier = Modifier.testTag("photo_zoom_reset_button"),
              ) {
                Text(
                  text = "${(zoomScale * 100).toInt()}%",
                  color = Color.White,
                  style = MaterialTheme.typography.labelLarge,
                )
              }
              IconButton(
                onClick = { applyScale(zoomScale + 0.5f) },
                enabled = zoomScale < 4.99f,
                modifier = Modifier.testTag("photo_zoom_in_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Add,
                  contentDescription = "Приблизить фото",
                  tint = if (zoomScale < 4.99f) Color.White else Color.White.copy(alpha = 0.35f),
                )
              }
            }
          }
        }
      }
    }
  }
}

private val VIDEO_PLAYBACK_SPEEDS = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

private fun formatSpeedLabel(speed: Float): String {
  return when (speed) {
    0.75f -> "0.75×"
    1.0f -> "1×"
    1.25f -> "1.25×"
    1.5f -> "1.5×"
    2.0f -> "2×"
    else -> "${String.format(Locale.US, "%.2f", speed)}×"
  }
}

@Composable
fun FullScreenVideoPlayerDialog(
  file: File,
  title: String,
  onDismiss: () -> Unit,
  onOpenExternal: () -> Unit,
  onDownload: (() -> Unit)? = null,
) {
  FullScreenVideoPlayerContent(
    sourcePathOrUrl = file.absolutePath,
    title = title,
    subtitle = null,
    onDismiss = onDismiss,
    onOpenExternal = onOpenExternal,
    onDownload = onDownload,
  )
}

@Composable
fun FullScreenVideoStreamDialog(
  mediaUrlOrPath: String,
  title: String,
  subtitle: String? = null,
  onDismiss: () -> Unit,
  onOpenExternal: (() -> Unit)? = null,
  onDownload: (() -> Unit)? = null,
  onOpenComments: (() -> Unit)? = null,
) {
  FullScreenVideoPlayerContent(
    sourcePathOrUrl = mediaUrlOrPath,
    title = title,
    subtitle = subtitle,
    onDismiss = onDismiss,
    onOpenExternal = onOpenExternal,
    onDownload = onDownload,
    onOpenComments = onOpenComments,
  )
}

@Composable
private fun FullScreenVideoPlayerContent(
  sourcePathOrUrl: String,
  title: String,
  subtitle: String?,
  onDismiss: () -> Unit,
  onOpenExternal: (() -> Unit)?,
  onDownload: (() -> Unit)?,
  onOpenComments: (() -> Unit)? = null,
) {
  var retryKey by remember(sourcePathOrUrl) { mutableIntStateOf(0) }
  var isPlaying by remember(sourcePathOrUrl, retryKey) { mutableStateOf(true) }
  var isMuted by remember(sourcePathOrUrl) { mutableStateOf(false) }
  var isLooping by remember(sourcePathOrUrl) { mutableStateOf(false) }
  var isCenterCrop by remember(sourcePathOrUrl) { mutableStateOf(false) }
  var speedIndex by remember(sourcePathOrUrl) { mutableIntStateOf(1) } // 1.0x
  var isPrepared by remember(sourcePathOrUrl, retryKey) { mutableStateOf(false) }
  var isBuffering by remember(sourcePathOrUrl, retryKey) { mutableStateOf(false) }
  var isCompleted by remember(sourcePathOrUrl, retryKey) { mutableStateOf(false) }
  var playerError by remember(sourcePathOrUrl, retryKey) { mutableStateOf<String?>(null) }
  var currentPosMs by remember(sourcePathOrUrl, retryKey) { mutableLongStateOf(0L) }
  var durationMs by remember(sourcePathOrUrl, retryKey) { mutableLongStateOf(0L) }
  var mediaPlayer by remember(sourcePathOrUrl, retryKey) { mutableStateOf<MediaPlayer?>(null) }
  var textureViewRef by remember(sourcePathOrUrl, retryKey) { mutableStateOf<TextureView?>(null) }

  var controlsVisible by remember(sourcePathOrUrl) { mutableStateOf(true) }
  var interactionTick by remember(sourcePathOrUrl) { mutableIntStateOf(0) }
  var seekBadgeText by remember(sourcePathOrUrl) { mutableStateOf<String?>(null) }
  var seekBadgeIsForward by remember(sourcePathOrUrl) { mutableStateOf(true) }
  var seekBadgeTick by remember(sourcePathOrUrl) { mutableIntStateOf(0) }
  var isUserSeeking by remember(sourcePathOrUrl) { mutableStateOf(false) }
  var pendingSeekFraction by remember(sourcePathOrUrl) { mutableFloatStateOf(0f) }

  val currentSpeed = VIDEO_PLAYBACK_SPEEDS.getOrElse(speedIndex) { 1.0f }

  fun seekByMs(deltaMs: Long) {
    val mp = mediaPlayer
    val base = if (durationMs > 0L) durationMs else runCatching { mp?.duration?.toLong() ?: 0L }.getOrDefault(0L)
    val target = (currentPosMs + deltaMs).coerceIn(0L, if (base > 0L) base else Long.MAX_VALUE)
    currentPosMs = target
    isCompleted = false
    runCatching { mp?.seekTo(target.toInt()) }
    seekBadgeIsForward = deltaMs >= 0L
    seekBadgeText = if (deltaMs >= 0L) "+${deltaMs / 1000}с" else "${deltaMs / 1000}с"
    seekBadgeTick++
    interactionTick++
  }

  LaunchedEffect(isPlaying, isPrepared, mediaPlayer) {
    val mp = mediaPlayer ?: return@LaunchedEffect
    if (!isPrepared) return@LaunchedEffect
    runCatching {
      if (isPlaying && !mp.isPlaying) mp.start()
      else if (!isPlaying && mp.isPlaying) mp.pause()
    }
  }

  LaunchedEffect(isMuted, mediaPlayer) {
    val mp = mediaPlayer ?: return@LaunchedEffect
    runCatching {
      val v = if (isMuted) 0f else 1f
      mp.setVolume(v, v)
    }
  }

  LaunchedEffect(isLooping, mediaPlayer) {
    val mp = mediaPlayer ?: return@LaunchedEffect
    runCatching { mp.isLooping = isLooping }
  }

  LaunchedEffect(currentSpeed, isPrepared, isPlaying, mediaPlayer) {
    val mp = mediaPlayer ?: return@LaunchedEffect
    if (!isPrepared) return@LaunchedEffect
    runCatching {
      val params = mp.playbackParams
      params.speed = currentSpeed
      mp.playbackParams = params
      if (!isPlaying && mp.isPlaying) mp.pause()
    }
  }

  LaunchedEffect(isCenterCrop, textureViewRef, mediaPlayer, isPrepared) {
    val tv = textureViewRef ?: return@LaunchedEffect
    val mp = mediaPlayer ?: return@LaunchedEffect
    if (!isPrepared) return@LaunchedEffect
    runCatching {
      if (isCenterCrop) {
        applyCenterCropMatrix(tv, mp.videoWidth, mp.videoHeight)
      } else {
        applyFitCenterMatrix(tv, mp.videoWidth, mp.videoHeight)
      }
    }
  }

  val disposedRef = remember(sourcePathOrUrl, retryKey) { java.util.concurrent.atomic.AtomicBoolean(false) }
  val perf = com.example.performance.LocalNovaPerf.current
  val pollMs = if (perf.isEcoMode) 280L else 150L

  LaunchedEffect(isPlaying, isPrepared, mediaPlayer, isUserSeeking, pollMs) {
    val mp = mediaPlayer ?: return@LaunchedEffect
    while (isPrepared && isPlaying && !isUserSeeking) {
      runCatching {
        currentPosMs = mp.currentPosition.toLong().coerceAtLeast(0L)
        if (durationMs <= 0L) durationMs = mp.duration.toLong().coerceAtLeast(0L)
      }
      delay(pollMs)
    }
  }

  // Watchdog against stalled network streams so loading never hangs indefinitely
  LaunchedEffect(sourcePathOrUrl, retryKey, isPrepared, playerError) {
    if (!isPrepared && playerError == null) {
      delay(12_000L)
      if (!isPrepared && playerError == null && !disposedRef.get()) {
        val stalled = mediaPlayer
        mediaPlayer = null
        releaseMediaPlayerAsync(stalled)
        isBuffering = false
        playerError = "Слишком долгая загрузка видео. Проверьте соединение или повторите."
        controlsVisible = true
      }
    }
  }

  // Auto-hide controls after 3.2s of inactivity while actively playing
  LaunchedEffect(controlsVisible, isPlaying, isUserSeeking, playerError, interactionTick) {
    if (controlsVisible && isPlaying && !isUserSeeking && playerError == null) {
      delay(3200L)
      controlsVisible = false
    }
  }

  // Auto-dismiss double-tap seek indicator
  LaunchedEffect(seekBadgeTick) {
    if (seekBadgeTick > 0 && seekBadgeText != null) {
      delay(650L)
      seekBadgeText = null
    }
  }

  DisposableEffect(sourcePathOrUrl, retryKey) {
    onDispose {
      disposedRef.set(true)
      val mp = mediaPlayer
      mediaPlayer = null
      textureViewRef = null
      releaseMediaPlayerAsync(mp)
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      color = Color.Black,
      modifier = Modifier
        .fillMaxSize()
        .testTag("fullscreen_video_player"),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black)
          .pointerInput(sourcePathOrUrl, retryKey) {
            detectTapGestures(
              onTap = {
                controlsVisible = !controlsVisible
                if (controlsVisible) interactionTick++
              },
              onDoubleTap = { offset ->
                if (offset.x < size.width * 0.42f) {
                  seekByMs(-10_000L)
                } else if (offset.x > size.width * 0.58f) {
                  seekByMs(10_000L)
                } else {
                  isPlaying = !isPlaying
                  controlsVisible = true
                  interactionTick++
                }
              },
            )
          },
      ) {
        if (playerError != null) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
              .align(Alignment.Center)
              .padding(28.dp),
          ) {
            Text(
              text = playerError ?: "Ошибка воспроизведения видео",
              color = Color.White,
              style = MaterialTheme.typography.bodyLarge,
              textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Button(
                onClick = { retryKey++ },
                modifier = Modifier.height(48.dp),
              ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Повторить")
              }
              if (onOpenExternal != null) {
                FilledTonalButton(
                  onClick = onOpenExternal,
                  modifier = Modifier.height(48.dp),
                ) {
                  Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Внешний")
                }
              }
            }
          }
        } else {
          AndroidView(
            factory = { ctx ->
              TextureView(ctx).apply {
                val tv = this
                textureViewRef = tv
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                  override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                    if (disposedRef.get()) return
                    runCatching {
                      val mp = MediaPlayer().apply {
                        setDataSource(sourcePathOrUrl)
                        setSurface(Surface(st))
                        setLooping(isLooping)
                        setScreenOnWhilePlaying(true)
                        setOnInfoListener { _, what, _ ->
                          when (what) {
                            MediaPlayer.MEDIA_INFO_BUFFERING_START -> isBuffering = true
                            MediaPlayer.MEDIA_INFO_BUFFERING_END,
                            MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START -> isBuffering = false
                          }
                          false
                        }
                        setOnPreparedListener { prepared ->
                          if (disposedRef.get() || prepared !== mediaPlayer) {
                            releaseMediaPlayerAsync(prepared)
                            return@setOnPreparedListener
                          }
                          if (isCenterCrop) {
                            applyCenterCropMatrix(tv, prepared.videoWidth, prepared.videoHeight)
                          } else {
                            applyFitCenterMatrix(tv, prepared.videoWidth, prepared.videoHeight)
                          }
                          durationMs = prepared.duration.toLong().coerceAtLeast(0L)
                          isPrepared = true
                          isBuffering = false
                          isCompleted = false
                          val v = if (isMuted) 0f else 1f
                          prepared.setVolume(v, v)
                          runCatching {
                            val params = prepared.playbackParams
                            params.speed = currentSpeed
                            prepared.playbackParams = params
                          }
                          if (isPlaying) prepared.start() else prepared.pause()
                        }
                        setOnCompletionListener {
                          if (!isLooping) {
                            isPlaying = false
                            isCompleted = true
                            currentPosMs = durationMs
                            controlsVisible = true
                          }
                        }
                        setOnErrorListener { _, what, extra ->
                          playerError = "Не удалось воспроизвести видео ($what/$extra)"
                          isBuffering = false
                          controlsVisible = true
                          true
                        }
                        prepareAsync()
                      }
                      mediaPlayer = mp
                    }.onFailure { err ->
                      playerError = err.localizedMessage ?: "Ошибка видеоплеера"
                      controlsVisible = true
                    }
                  }

                  override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                    val mp = mediaPlayer ?: return
                    runCatching {
                      if (isCenterCrop) {
                        applyCenterCropMatrix(tv, mp.videoWidth, mp.videoHeight)
                      } else {
                        applyFitCenterMatrix(tv, mp.videoWidth, mp.videoHeight)
                      }
                    }
                  }

                  override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                    disposedRef.set(true)
                    val mp = mediaPlayer
                    mediaPlayer = null
                    releaseMediaPlayerAsync(mp)
                    return true
                  }

                  override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
                }
              }
            },
            modifier = Modifier.fillMaxSize(),
          )

          if (!isPrepared || isBuffering) {
            CircularProgressIndicator(
              color = NovaCyan,
              strokeWidth = 3.dp,
              modifier = Modifier
                .align(Alignment.Center)
                .size(44.dp),
            )
          }
        }

        // Animated double-tap seek indicator
        AnimatedVisibility(
          visible = seekBadgeText != null,
          enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.8f),
          exit = fadeOut(tween(180)) + scaleOut(targetScale = 1.08f),
          modifier = Modifier
            .align(if (seekBadgeIsForward) Alignment.CenterEnd else Alignment.CenterStart)
            .padding(horizontal = 36.dp),
        ) {
          Surface(
            color = Color.Black.copy(alpha = 0.65f),
            shape = CircleShape,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
              Icon(
                imageVector = if (seekBadgeIsForward) Icons.Filled.Forward10 else Icons.Filled.Replay10,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = seekBadgeText.orEmpty(),
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        // Top gradient overlay controls
        AnimatedVisibility(
          visible = controlsVisible,
          enter = fadeIn(tween(180)),
          exit = fadeOut(tween(220)),
          modifier = Modifier.align(Alignment.TopCenter),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .background(
                Brush.verticalGradient(
                  listOf(Color.Black.copy(alpha = 0.78f), Color.Black.copy(alpha = 0.35f), Color.Transparent),
                ),
              )
              .systemBarsPadding()
              .padding(horizontal = 12.dp, vertical = 10.dp),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Surface(
                color = Color.White.copy(alpha = 0.14f),
                shape = CircleShape,
              ) {
                IconButton(
                  onClick = onDismiss,
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("video_player_close_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Закрыть",
                    tint = Color.White,
                  )
                }
              }

              Column(
                modifier = Modifier
                  .weight(1f)
                  .padding(horizontal = 6.dp),
              ) {
                Text(
                  text = title,
                  color = Color.White,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                  Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              if (onOpenComments != null) {
                Surface(
                  color = Color.White.copy(alpha = 0.14f),
                  shape = CircleShape,
                ) {
                  IconButton(
                    onClick = {
                      interactionTick++
                      onOpenComments()
                    },
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("video_player_comments_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.ChatBubbleOutline,
                      contentDescription = "Комментарии к видео",
                      tint = Color.White,
                    )
                  }
                }
              }

              if (onDownload != null) {
                Surface(
                  color = Color.White.copy(alpha = 0.14f),
                  shape = CircleShape,
                ) {
                  IconButton(
                    onClick = {
                      interactionTick++
                      onDownload()
                    },
                    modifier = Modifier.size(48.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Download,
                      contentDescription = "Скачать видео",
                      tint = Color.White,
                    )
                  }
                }
              }

              if (onOpenExternal != null) {
                Surface(
                  color = Color.White.copy(alpha = 0.14f),
                  shape = CircleShape,
                ) {
                  IconButton(
                    onClick = {
                      interactionTick++
                      onOpenExternal()
                    },
                    modifier = Modifier.size(48.dp),
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                      contentDescription = "Открыть во внешнем плеере",
                      tint = Color.White,
                    )
                  }
                }
              }
            }
          }
        }

        // Center transport controls (-10s, Play/Pause, +10s)
        AnimatedVisibility(
          visible = controlsVisible && playerError == null,
          enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f),
          exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.92f),
          modifier = Modifier.align(Alignment.Center),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp),
          ) {
            Surface(
              color = Color.Black.copy(alpha = 0.52f),
              shape = CircleShape,
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
            ) {
              IconButton(
                onClick = { seekByMs(-10_000L) },
                modifier = Modifier
                  .size(54.dp)
                  .testTag("video_rewind_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Replay10,
                  contentDescription = "Назад на 10 секунд",
                  tint = Color.White,
                  modifier = Modifier.size(28.dp),
                )
              }
            }

            Surface(
              color = NovaCyan,
              shape = CircleShape,
              shadowElevation = 6.dp,
            ) {
              IconButton(
                onClick = {
                  if (isCompleted || (currentPosMs >= durationMs && durationMs > 0L)) {
                    runCatching { mediaPlayer?.seekTo(0) }
                    currentPosMs = 0L
                    isCompleted = false
                  }
                  isPlaying = !isPlaying
                  interactionTick++
                },
                modifier = Modifier
                  .size(68.dp)
                  .testTag("video_play_pause_button"),
              ) {
                Icon(
                  imageVector = when {
                    isCompleted -> Icons.Filled.Replay
                    isPlaying -> Icons.Filled.Pause
                    else -> Icons.Filled.PlayArrow
                  },
                  contentDescription = when {
                    isCompleted -> "Смотреть заново"
                    isPlaying -> "Пауза"
                    else -> "Играть"
                  },
                  tint = Color(0xFF042F2E),
                  modifier = Modifier.size(34.dp),
                )
              }
            }

            Surface(
              color = Color.Black.copy(alpha = 0.52f),
              shape = CircleShape,
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
            ) {
              IconButton(
                onClick = { seekByMs(10_000L) },
                modifier = Modifier
                  .size(54.dp)
                  .testTag("video_forward_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Forward10,
                  contentDescription = "Вперёд на 10 секунд",
                  tint = Color.White,
                  modifier = Modifier.size(28.dp),
                )
              }
            }
          }
        }

        // Bottom gradient scrim with seek bar & quick utility controls
        AnimatedVisibility(
          visible = controlsVisible,
          enter = fadeIn(tween(180)),
          exit = fadeOut(tween(220)),
          modifier = Modifier.align(Alignment.BottomCenter),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .background(
                Brush.verticalGradient(
                  listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.88f)),
                ),
              )
              .navigationBarsPadding()
              .padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            val sliderValue = if (isUserSeeking) {
              pendingSeekFraction
            } else if (durationMs > 0L) {
              (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            } else {
              0f
            }

            val displayedPosMs = if (isUserSeeking && durationMs > 0L) {
              (pendingSeekFraction * durationMs).toLong()
            } else {
              currentPosMs
            }

            if (durationMs > 0L) {
              Slider(
                value = sliderValue,
                onValueChange = { fraction ->
                  isUserSeeking = true
                  pendingSeekFraction = fraction
                  interactionTick++
                },
                onValueChangeFinished = {
                  val targetMs = (pendingSeekFraction * durationMs).toLong()
                  currentPosMs = targetMs
                  isCompleted = false
                  runCatching { mediaPlayer?.seekTo(targetMs.toInt()) }
                  isUserSeeking = false
                  interactionTick++
                },
                colors = SliderDefaults.colors(
                  thumbColor = NovaCyan,
                  activeTrackColor = NovaCyan,
                  inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                ),
                modifier = Modifier.fillMaxWidth(),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "${VoicePlayerManager.formatDuration(displayedPosMs)} / ${VoicePlayerManager.formatDuration(durationMs)}",
                color = Color.White.copy(alpha = 0.92f),
                style = MaterialTheme.typography.labelLarge.copy(
                  fontFeatureSettings = "tnum",
                  letterSpacing = 0.2.sp,
                ),
              )

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                // Playback speed cycle
                Surface(
                  color = if (currentSpeed != 1.0f) NovaCyan.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.14f),
                  shape = RoundedCornerShape(14.dp),
                  border = if (currentSpeed != 1.0f) BorderStroke(1.dp, NovaCyan.copy(alpha = 0.65f)) else null,
                  onClick = {
                    speedIndex = (speedIndex + 1) % VIDEO_PLAYBACK_SPEEDS.size
                    interactionTick++
                  },
                  modifier = Modifier
                    .semantics(mergeDescendants = true) {}
                    .testTag("video_speed_button"),
                ) {
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                      .height(48.dp)
                      .padding(horizontal = 12.dp),
                  ) {
                    Text(
                      text = formatSpeedLabel(currentSpeed),
                      color = if (currentSpeed != 1.0f) NovaCyan else Color.White,
                      style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                }

                // Loop toggle
                Surface(
                  color = if (isLooping) NovaCyan.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.14f),
                  shape = CircleShape,
                  border = if (isLooping) BorderStroke(1.dp, NovaCyan.copy(alpha = 0.65f)) else null,
                ) {
                  IconButton(
                    onClick = {
                      isLooping = !isLooping
                      interactionTick++
                    },
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("video_loop_button"),
                  ) {
                    Icon(
                      imageVector = if (isLooping) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                      contentDescription = if (isLooping) "Повтор включён" else "Повтор выключен",
                      tint = if (isLooping) NovaCyan else Color.White,
                    )
                  }
                }

                // Aspect ratio toggle (Fit / Crop)
                Surface(
                  color = if (isCenterCrop) NovaCyan.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.14f),
                  shape = CircleShape,
                  border = if (isCenterCrop) BorderStroke(1.dp, NovaCyan.copy(alpha = 0.65f)) else null,
                ) {
                  IconButton(
                    onClick = {
                      isCenterCrop = !isCenterCrop
                      interactionTick++
                    },
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("video_aspect_button"),
                  ) {
                    Icon(
                      imageVector = if (isCenterCrop) Icons.Filled.FitScreen else Icons.Filled.CropFree,
                      contentDescription = if (isCenterCrop) "Вписать видео" else "Заполнить экран",
                      tint = if (isCenterCrop) NovaCyan else Color.White,
                    )
                  }
                }

                // Mute / Unmute
                Surface(
                  color = if (isMuted) Color(0xFFEF4444).copy(alpha = 0.26f) else Color.White.copy(alpha = 0.14f),
                  shape = CircleShape,
                ) {
                  IconButton(
                    onClick = {
                      isMuted = !isMuted
                      interactionTick++
                    },
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("video_mute_button"),
                  ) {
                    Icon(
                      imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                      contentDescription = if (isMuted) "Включить звук" else "Выключить звук",
                      tint = Color.White,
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
}

internal fun applyFitCenterMatrix(textureView: TextureView, videoWidth: Int, videoHeight: Int) {
  if (videoWidth <= 0 || videoHeight <= 0) return
  val viewWidth = textureView.width.toFloat()
  val viewHeight = textureView.height.toFloat()
  if (viewWidth <= 0f || viewHeight <= 0f) return

  val videoAspect = videoWidth.toFloat() / videoHeight.toFloat()
  val viewAspect = viewWidth / viewHeight
  val scaleX: Float
  val scaleY: Float
  if (videoAspect > viewAspect) {
    scaleX = 1f
    scaleY = viewAspect / videoAspect
  } else {
    scaleX = videoAspect / viewAspect
    scaleY = 1f
  }
  val matrix = Matrix()
  matrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
  textureView.setTransform(matrix)
}

fun detectMediaKindFromMimeOrName(mimeType: String?, fileName: String?): MessageType {
  val mime = mimeType.orEmpty().trim().lowercase(Locale.ROOT)
  val name = fileName.orEmpty().trim().lowercase(Locale.ROOT)
  return when {
    mime.startsWith("video/") -> MessageType.VIDEO
    name.endsWith(".mp4") || name.endsWith(".mov") || name.endsWith(".mkv") ||
      name.endsWith(".webm") || name.endsWith(".3gp") || name.endsWith(".avi") -> MessageType.VIDEO
    mime.startsWith("image/") -> MessageType.IMAGE
    name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png") ||
      name.endsWith(".webp") || name.endsWith(".gif") || name.endsWith(".heic") || name.endsWith(".bmp") -> MessageType.IMAGE
    else -> MessageType.FILE
  }
}

@Composable
fun MediaSendPreviewDialog(
  uri: Uri,
  kind: MessageType,
  sourceLabel: String = "",
  onDismiss: () -> Unit,
  onConfirmSend: (String) -> Unit,
  onRetake: (() -> Unit)? = null,
  onEditImage: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  var caption by remember(uri) { mutableStateOf("") }
  var displayName by remember(uri) {
    mutableStateOf(
      when (kind) {
        MessageType.IMAGE -> "Фотография"
        MessageType.VIDEO -> "Видеоролик"
        else -> "Медиафайл"
      },
    )
  }
  var fileSizeBytes by remember(uri) { mutableLongStateOf(0L) }
  var videoThumb by remember(uri) { mutableStateOf<Bitmap?>(null) }

  LaunchedEffect(uri, kind) {
    withContext(Dispatchers.IO) {
      runCatching {
        if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
          val f = File(uri.path!!)
          if (f.exists()) {
            displayName = f.name
            fileSizeBytes = f.length()
          }
        } else {
          context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null,
          )?.use { c ->
            if (c.moveToFirst()) {
              val nIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
              if (nIdx >= 0) {
                val n = c.getString(nIdx)
                if (!n.isNullOrBlank()) displayName = n
              }
              val sIdx = c.getColumnIndex(OpenableColumns.SIZE)
              if (sIdx >= 0 && !c.isNull(sIdx)) {
                fileSizeBytes = c.getLong(sIdx)
              }
            }
          }
        }
      }
      if (kind == MessageType.VIDEO) {
        val frame = runCatching {
          val retriever = MediaMetadataRetriever()
          try {
            retriever.setDataSource(context, uri)
            retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
          } finally {
            runCatching { retriever.release() }
          }
        }.getOrNull()
        if (frame != null) {
          videoThumb = frame
        }
      }
    }
  }

  val sizeLabel = formatMediaBytes(fileSizeBytes)

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("media_send_preview_dialog"),
    title = {
      Text(
        text = when (kind) {
          MessageType.IMAGE -> "Отправка фото"
          MessageType.VIDEO -> "Отправка видео"
          else -> "Отправка файла"
        },
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.verticalScroll(rememberScrollState()),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
          contentAlignment = Alignment.Center,
        ) {
          when {
            kind == MessageType.IMAGE -> {
              AsyncImage(
                model = uri,
                imageLoader = NovaGifImageLoader.get(context),
                contentDescription = "Предпросмотр фото",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            }
            kind == MessageType.VIDEO && videoThumb != null -> {
              Image(
                bitmap = videoThumb!!.asImageBitmap(),
                contentDescription = "Предпросмотр видео",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
              Box(
                modifier = Modifier
                  .size(48.dp)
                  .clip(CircleShape)
                  .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Filled.PlayArrow,
                  contentDescription = "Видео",
                  tint = Color.White,
                  modifier = Modifier.size(30.dp),
                )
              }
            }
            kind == MessageType.VIDEO -> {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                  imageVector = Icons.Filled.Videocam,
                  contentDescription = null,
                  tint = NovaCyan,
                  modifier = Modifier.size(46.dp),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = "Видео готово к отправке",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            else -> {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.InsertDriveFile,
                contentDescription = null,
                tint = NovaCyan,
                modifier = Modifier.size(44.dp),
              )
            }
          }
        }

        if (kind == MessageType.IMAGE && onEditImage != null) {
          androidx.compose.material3.OutlinedButton(
            onClick = onEditImage,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("media_preview_edit_image_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Edit,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Редактор: фильтры, кроп, стикеры и текст")
          }
        }

        Text(
          text = buildString {
            if (sourceLabel.isNotBlank()) {
              append(sourceLabel)
              append(" • ")
            }
            append(displayName)
            if (sizeLabel.isNotBlank()) {
              append(" ($sizeLabel)")
            }
          },
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )

        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("media_preview_encryption_badge"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Шифрование AES-256-GCM перед загрузкой в Firebase",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }

        OutlinedTextField(
          value = caption,
          onValueChange = { caption = it.take(400) },
          label = { Text("Подпись (необязательно)") },
          singleLine = false,
          maxLines = 3,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("media_preview_caption_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirmSend(caption) },
        modifier = Modifier
          .height(48.dp)
          .testTag("media_preview_send_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.Send,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Отправить")
      }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (onRetake != null) {
          TextButton(
            onClick = onRetake,
            modifier = Modifier
              .height(48.dp)
              .testTag("media_preview_retake_button"),
          ) {
            Text("Переснять")
          }
        }
        TextButton(
          onClick = onDismiss,
          modifier = Modifier
            .height(48.dp)
            .testTag("media_preview_cancel_button"),
        ) {
          Text("Отмена")
        }
      }
    },
  )
}

fun openDecryptedFileWithSystem(context: Context, file: File, mimeType: String) {
  val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
  val viewIntent = Intent(Intent.ACTION_VIEW).apply {
    setDataAndType(uri, mimeType.ifBlank { "*/*" })
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
  }
  try {
    context.startActivity(Intent.createChooser(viewIntent, "Открыть файл"))
  } catch (_: Exception) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = mimeType.ifBlank { "*/*" }
      putExtra(Intent.EXTRA_STREAM, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Поделиться файлом"))
  }
}

fun formatMediaBytes(bytes: Long): String {
  if (bytes <= 0L) return ""
  return when {
    bytes < 1024L -> "$bytes Б"
    bytes < 1024L * 1024L -> "${bytes / 1024L} КБ"
    bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f МБ", bytes / (1024.0 * 1024.0))
    else -> String.format(Locale.US, "%.2f ГБ", bytes / (1024.0 * 1024.0 * 1024.0))
  }
}
