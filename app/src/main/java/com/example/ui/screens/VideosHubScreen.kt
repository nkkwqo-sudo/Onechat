package com.example.ui.screens

import android.content.Intent
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.local.NovaVideoHubSnapshot
import com.example.data.local.NovaVideoHubStore
import com.example.data.model.BUILTIN_NOVA_VIDEOS
import com.example.data.model.BUILTIN_VIDEO_CHANNELS
import com.example.data.model.ChatRoom
import com.example.data.model.DirectoryProfile
import com.example.data.model.NovaVideoChannel
import com.example.data.model.NovaVideoComment
import com.example.data.model.NovaVideoItem
import com.example.data.model.NovaVideoKind
import com.example.data.model.NovaVideoReaction
import com.example.data.model.VIDEO_HUB_CATEGORIES
import com.example.data.model.formatCompactCounter
import com.example.data.model.formatVideoDurationSec
import com.example.performance.LocalNovaPerf
import com.example.ui.components.ChannelAuthorProfileSheet
import com.example.ui.components.ChannelAuthorsDiscoveryStrip
import com.example.ui.components.FullScreenVideoStreamDialog
import com.example.ui.components.ShareVideoToChatSheet
import com.example.ui.components.UploadVideoBottomSheet
import com.example.ui.components.VideoCommentsSheet
import com.example.ui.components.applyCenterCropMatrix
import com.example.ui.components.releaseMediaPlayerAsync
import com.example.ui.theme.NovaCyan
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle

enum class VideoHubSubTab(val labelRu: String, val testTag: String) {
  REGULAR("Видео", "videos_tab_regular"),
  SHORTS("Короткие", "videos_tab_shorts"),
  FAVORITES("Избранное", "videos_tab_favorites"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideosHubScreen(
  modifier: Modifier = Modifier,
  initialSubTab: VideoHubSubTab = VideoHubSubTab.REGULAR,
  remotePublicVideos: List<NovaVideoItem> = emptyList(),
  remoteVideoChannels: List<NovaVideoChannel> = emptyList(),
  currentUserId: String = "",
  myProfile: DirectoryProfile? = null,
  userOwnedChatChannels: List<ChatRoom> = emptyList(),
  isPublishingRemoteVideo: Boolean = false,
  onPublishPublicVideo: ((
    videoId: String,
    title: String,
    description: String,
    category: String,
    kind: NovaVideoKind,
    localFilePath: String,
    durationSec: Int,
    channelId: String,
    channelTitle: String,
    channelHandle: String,
    channelAvatarEmoji: String,
    channelDescription: String,
    linkedChatId: String,
    accentStartArgb: Long,
    accentEndArgb: Long,
  ) -> Unit)? = null,
  onToggleRemoteVideoReaction: ((String, NovaVideoReaction) -> Unit)? = null,
  onRecordRemoteVideoView: ((String) -> Unit)? = null,
  onToggleRemoteChannelSubscription: ((String) -> Unit)? = null,
  onDeleteRemotePublicVideo: ((String) -> Unit)? = null,
  onOpenLinkedChatChannel: ((String) -> Unit)? = null,
  observeRemoteVideoComments: ((String) -> Flow<List<NovaVideoComment>>)? = null,
  onAddRemoteVideoComment: ((videoId: String, text: String, parentCommentId: String, onResult: (Boolean, String?) -> Unit) -> Unit)? = null,
  onToggleRemoteVideoCommentLike: ((videoId: String, commentId: String) -> Unit)? = null,
  onDeleteRemoteVideoComment: ((videoId: String, commentId: String) -> Unit)? = null,
  availableChats: List<ChatRoom> = emptyList(),
  onShareVideoToChat: ((chatRoom: ChatRoom, video: NovaVideoItem, comment: String) -> Unit)? = null,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val store = remember(context) { NovaVideoHubStore(context.applicationContext) }
  var snapshot by remember(store) {
    mutableStateOf(
      NovaVideoHubStore.buildSnapshot(
        remoteVideos = remotePublicVideos,
        remoteChannels = remoteVideoChannels,
        currentUid = currentUserId,
      ),
    )
  }

  LaunchedEffect(store, remotePublicVideos, remoteVideoChannels, currentUserId) {
    snapshot = withContext(Dispatchers.IO) {
      store.loadSnapshot(
        remoteVideos = remotePublicVideos,
        remoteChannels = remoteVideoChannels,
        currentUid = currentUserId,
      )
    }
  }

  var activeSubTab by remember { mutableStateOf(initialSubTab) }
  var selectedCategory by remember { mutableStateOf("Все") }
  var selectedChannelFilterId by remember { mutableStateOf<String?>(null) }
  var inspectedChannel by remember { mutableStateOf<NovaVideoChannel?>(null) }
  var commentTargetVideo by remember { mutableStateOf<NovaVideoItem?>(null) }
  var shareTargetVideo by remember { mutableStateOf<NovaVideoItem?>(null) }
  var localComments by remember { mutableStateOf<List<NovaVideoComment>>(emptyList()) }
  var isSendingComment by remember { mutableStateOf(false) }
  var commentErrorText by remember { mutableStateOf<String?>(null) }
  var searchVisible by remember { mutableStateOf(false) }
  var searchQuery by remember { mutableStateOf("") }
  var activeFullScreenVideo by remember { mutableStateOf<NovaVideoItem?>(null) }
  var shortsMuted by remember { mutableStateOf(false) }
  var showUploadSheet by remember { mutableStateOf(false) }
  var statusMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(statusMessage) {
    if (statusMessage != null) {
      delay(2600L)
      statusMessage = null
    }
  }

  fun toggleLikeAsync(item: NovaVideoItem) {
    scope.launch {
      val updated = withContext(Dispatchers.IO) {
        store.toggleLike(item.id, remotePublicVideos, remoteVideoChannels, currentUserId)
      }
      snapshot = updated
      if (item.authorUid.isNotBlank()) {
        onToggleRemoteVideoReaction?.invoke(item.id, updated.reactionFor(item.id))
      }
    }
  }

  fun toggleDislikeAsync(item: NovaVideoItem) {
    scope.launch {
      val updated = withContext(Dispatchers.IO) {
        store.toggleDislike(item.id, remotePublicVideos, remoteVideoChannels, currentUserId)
      }
      snapshot = updated
      if (item.authorUid.isNotBlank()) {
        onToggleRemoteVideoReaction?.invoke(item.id, updated.reactionFor(item.id))
      }
    }
  }

  fun toggleFavoriteAsync(item: NovaVideoItem, feedbackOnRemoveOnly: Boolean = false) {
    val wasFav = snapshot.isFavorite(item.id)
    scope.launch {
      snapshot = withContext(Dispatchers.IO) {
        store.toggleFavorite(item.id, remotePublicVideos, remoteVideoChannels, currentUserId)
      }
      statusMessage = if (wasFav || feedbackOnRemoveOnly) "Убрано из избранного" else "Добавлено в избранное"
    }
  }

  fun toggleChannelSubscriptionAsync(channel: NovaVideoChannel) {
    val wasSubscribed = snapshot.isSubscribedToChannel(channel.id)
    scope.launch {
      val updated = withContext(Dispatchers.IO) {
        store.toggleChannelSubscription(channel.id, remotePublicVideos, remoteVideoChannels, currentUserId)
      }
      snapshot = updated
      if (channel.ownerUid.isNotBlank()) {
        onToggleRemoteChannelSubscription?.invoke(channel.id)
      }
      statusMessage = if (wasSubscribed) {
        "Вы отписались от «${channel.title}»"
      } else {
        "Вы подписались на «${channel.title}»"
      }
    }
  }

  fun recordVideoViewAsync(item: NovaVideoItem) {
    scope.launch {
      val (isNewView, updated) = withContext(Dispatchers.IO) {
        store.recordVideoView(item.id, remotePublicVideos, remoteVideoChannels, currentUserId)
      }
      snapshot = updated
      if (isNewView && item.authorUid.isNotBlank()) {
        onRecordRemoteVideoView?.invoke(item.id)
      }
    }
  }

  fun openVideoPlayer(item: NovaVideoItem) {
    activeFullScreenVideo = item
    recordVideoViewAsync(item)
  }

  fun deleteUserVideoAsync(item: NovaVideoItem, message: String) {
    scope.launch {
      snapshot = withContext(Dispatchers.IO) {
        store.deleteUserVideo(item.id, remotePublicVideos, remoteVideoChannels, currentUserId)
      }
      if (item.authorUid.isNotBlank()) {
        onDeleteRemotePublicVideo?.invoke(item.id)
      }
      statusMessage = message
    }
  }

  val normalizedQuery = searchQuery.trim().lowercase()

  fun matchesQuery(item: NovaVideoItem): Boolean {
    if (normalizedQuery.isEmpty()) return true
    return item.title.lowercase().contains(normalizedQuery) ||
      item.description.lowercase().contains(normalizedQuery) ||
      item.author.lowercase().contains(normalizedQuery) ||
      item.channelTitle.lowercase().contains(normalizedQuery) ||
      item.channelHandle.lowercase().contains(normalizedQuery) ||
      item.category.lowercase().contains(normalizedQuery)
  }

  val regularVideos = remember(snapshot.videos, selectedCategory, selectedChannelFilterId, normalizedQuery) {
    snapshot.videos
      .filter { it.kind == NovaVideoKind.REGULAR }
      .filter { selectedChannelFilterId == null || it.resolvedChannelId() == selectedChannelFilterId }
      .filter {
        when (selectedCategory) {
          "Все" -> true
          "Мои" -> it.isUserUploaded
          else -> it.category.equals(selectedCategory, ignoreCase = true)
        }
      }
      .filter(::matchesQuery)
  }

  val shortVideos = remember(snapshot.videos, selectedChannelFilterId, normalizedQuery) {
    snapshot.videos
      .filter { it.kind == NovaVideoKind.SHORT }
      .filter { selectedChannelFilterId == null || it.resolvedChannelId() == selectedChannelFilterId }
      .filter(::matchesQuery)
  }

  val favoriteVideos = remember(snapshot.videos, snapshot.favoriteIds, normalizedQuery) {
    snapshot.videos
      .filter { snapshot.isFavorite(it.id) }
      .filter(::matchesQuery)
  }

  val isShortsMode = activeSubTab == VideoHubSubTab.SHORTS

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(if (isShortsMode) Color.Black else MaterialTheme.colorScheme.background),
  ) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding(),
  ) {
    // Header
    Surface(
      color = if (isShortsMode) Color.Black.copy(alpha = 0.85f) else MaterialTheme.colorScheme.surface,
      tonalElevation = 0.dp,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Видео",
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              color = if (isShortsMode) Color.White else MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "${snapshot.videos.size} роликов • ${snapshot.channels.size} авторов каналов",
              style = MaterialTheme.typography.labelMedium,
              color = if (isShortsMode) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            IconButton(
              onClick = {
                searchVisible = !searchVisible
                if (!searchVisible) searchQuery = ""
              },
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(
                  if (isShortsMode) Color.White.copy(alpha = 0.14f)
                  else MaterialTheme.colorScheme.surfaceContainerHigh,
                )
                .testTag("videos_search_toggle"),
            ) {
              Icon(
                imageVector = if (searchVisible) Icons.Filled.Close else Icons.Filled.Search,
                contentDescription = if (searchVisible) "Закрыть поиск" else "Поиск видео",
                tint = if (isShortsMode) Color.White else MaterialTheme.colorScheme.onSurface,
              )
            }

            FilledTonalButton(
              onClick = { showUploadSheet = true },
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
              modifier = Modifier
                .height(48.dp)
                .testTag("videos_upload_button"),
            ) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Загрузить", maxLines = 1)
            }
          }
        }

        AnimatedVisibility(
          visible = searchVisible,
          enter = expandVertically() + fadeIn(),
          exit = shrinkVertically() + fadeOut(),
        ) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Поиск по названию, автору или теме...") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(Icons.Filled.Close, contentDescription = "Очистить поиск")
                }
              }
            },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("videos_search_input"),
          )
        }

        // Sub-tabs row: Видео | Короткие | Избранное
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          VideoHubSubTab.entries.forEach { tab ->
            val selected = activeSubTab == tab
            val badgeCount = when (tab) {
              VideoHubSubTab.REGULAR -> regularVideos.size
              VideoHubSubTab.SHORTS -> shortVideos.size
              VideoHubSubTab.FAVORITES -> favoriteVideos.size
            }
            val bgColor = when {
              selected && isShortsMode -> NovaCyan
              selected -> MaterialTheme.colorScheme.primary
              isShortsMode -> Color.White.copy(alpha = 0.12f)
              else -> MaterialTheme.colorScheme.surfaceContainerHigh
            }
            val contentColor = when {
              selected && isShortsMode -> Color(0xFF042F2E)
              selected -> MaterialTheme.colorScheme.onPrimary
              isShortsMode -> Color.White
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
              color = bgColor,
              shape = RoundedCornerShape(14.dp),
              onClick = { activeSubTab = tab },
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag(tab.testTag),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                  .fillMaxSize()
                  .padding(horizontal = 8.dp),
              ) {
                Text(
                  text = "${tab.labelRu} ($badgeCount)",
                  color = contentColor,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }

    if (!isShortsMode) {
      HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
      )
    }

    if (isPublishingRemoteVideo) {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
          Text(
            text = "Публикация видео в общую ленту для всех пользователей...",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    // Content area
    when (activeSubTab) {
      VideoHubSubTab.REGULAR -> {
        RegularVideosFeed(
          videos = regularVideos,
          snapshot = snapshot,
          selectedCategory = selectedCategory,
          selectedChannelFilterId = selectedChannelFilterId,
          onSelectCategory = { selectedCategory = it },
          onClearChannelFilter = { selectedChannelFilterId = null },
          onInspectChannel = { inspectedChannel = it },
          onToggleChannelSubscribe = ::toggleChannelSubscriptionAsync,
          onPlayVideo = ::openVideoPlayer,
          onToggleLike = ::toggleLikeAsync,
          onToggleDislike = ::toggleDislikeAsync,
          onToggleFavorite = { item -> toggleFavoriteAsync(item) },
          onOpenComments = { item ->
            commentErrorText = null
            commentTargetVideo = item
          },
          onShareVideo = if (availableChats.isNotEmpty() && onShareVideoToChat != null) ({ item ->
            shareTargetVideo = item
          }) else null,
          onDeleteUserVideo = { item -> deleteUserVideoAsync(item, "Видео удалено") },
          onOpenUpload = { showUploadSheet = true },
          modifier = Modifier.weight(1f),
        )
      }

      VideoHubSubTab.SHORTS -> {
        ShortsVerticalFeed(
          videos = shortVideos,
          snapshot = snapshot,
          isMuted = shortsMuted,
          onToggleMute = { shortsMuted = !shortsMuted },
          onToggleLike = ::toggleLikeAsync,
          onToggleDislike = ::toggleDislikeAsync,
          onToggleFavorite = { item -> toggleFavoriteAsync(item) },
          onOpenComments = { item ->
            commentErrorText = null
            commentTargetVideo = item
          },
          onShareVideo = if (availableChats.isNotEmpty() && onShareVideoToChat != null) ({ item ->
            shareTargetVideo = item
          }) else null,
          onInspectChannel = { inspectedChannel = it },
          onToggleChannelSubscribe = ::toggleChannelSubscriptionAsync,
          onOpenFullScreen = ::openVideoPlayer,
          onRecordView = ::recordVideoViewAsync,
          onOpenUpload = { showUploadSheet = true },
          onDeleteUserVideo = { item -> deleteUserVideoAsync(item, "Короткое видео удалено") },
          modifier = Modifier.weight(1f),
        )
      }

      VideoHubSubTab.FAVORITES -> {
        FavoritesVideosFeed(
          videos = favoriteVideos,
          snapshot = snapshot,
          onPlayVideo = ::openVideoPlayer,
          onInspectChannel = { inspectedChannel = it },
          onToggleChannelSubscribe = ::toggleChannelSubscriptionAsync,
          onToggleLike = ::toggleLikeAsync,
          onToggleDislike = ::toggleDislikeAsync,
          onToggleFavorite = { item -> toggleFavoriteAsync(item, feedbackOnRemoveOnly = true) },
          onOpenComments = { item ->
            commentErrorText = null
            commentTargetVideo = item
          },
          onShareVideo = if (availableChats.isNotEmpty() && onShareVideoToChat != null) ({ item ->
            shareTargetVideo = item
          }) else null,
          onDeleteUserVideo = { item -> deleteUserVideoAsync(item, "Видео удалено") },
          onBrowseRegular = { activeSubTab = VideoHubSubTab.REGULAR },
          onBrowseShorts = { activeSubTab = VideoHubSubTab.SHORTS },
          modifier = Modifier.weight(1f),
        )
      }
    }
  }

    AnimatedVisibility(
      visible = statusMessage != null,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 88.dp),
    ) {
      Surface(
        color = MaterialTheme.colorScheme.inverseSurface,
        shape = RoundedCornerShape(14.dp),
        shadowElevation = 6.dp,
      ) {
        Text(
          text = statusMessage.orEmpty(),
          color = MaterialTheme.colorScheme.inverseOnSurface,
          style = MaterialTheme.typography.labelLarge,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
      }
    }
  }

  val playing = activeFullScreenVideo
  if (playing != null) {
    FullScreenVideoStreamDialog(
      mediaUrlOrPath = playing.mediaUrlOrPath,
      title = playing.title,
      subtitle = "${playing.author} • ${playing.category}",
      onDismiss = { activeFullScreenVideo = null },
      onOpenExternal = {
        runCatching {
          val uri = if (playing.isLocalFile) {
            Uri.fromFile(File(playing.mediaUrlOrPath))
          } else {
            Uri.parse(playing.mediaUrlOrPath)
          }
          val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "video/*")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
          context.startActivity(intent)
        }
      },
      onOpenComments = {
        commentErrorText = null
        commentTargetVideo = playing
      },
    )
  }

  if (showUploadSheet) {
    UploadVideoBottomSheet(
      myProfile = myProfile,
      currentUserId = currentUserId,
      userOwnedChatChannels = userOwnedChatChannels,
      onDismiss = { showUploadSheet = false },
      onSaveVideo = { title, description, category, kind, copied, channelDraft ->
        val newVideoId = "vid_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(8)}"
        val accentStart = if (kind == NovaVideoKind.SHORT) 0xFFEC4899L else 0xFF0EA5E9L
        val accentEnd = if (kind == NovaVideoKind.SHORT) 0xFF8B5CF6L else 0xFF14B8A6L
        scope.launch {
          snapshot = withContext(Dispatchers.IO) {
            store.addUserVideo(
              title = title,
              description = description,
              category = category,
              kind = kind,
              localFilePath = copied.file.absolutePath,
              durationSec = copied.durationSec,
              author = channelDraft.channelTitle,
              videoId = newVideoId,
              channelId = channelDraft.channelId,
              channelTitle = channelDraft.channelTitle,
              channelHandle = channelDraft.channelHandle,
              channelAvatarEmoji = channelDraft.channelAvatarEmoji,
              authorUid = currentUserId,
              linkedChatId = channelDraft.linkedChatId,
              isPublicForAll = channelDraft.isPublicForAll,
              remoteVideos = remotePublicVideos,
              remoteChannels = remoteVideoChannels,
              currentUid = currentUserId,
            )
          }
          if (channelDraft.isPublicForAll) {
            onPublishPublicVideo?.invoke(
              newVideoId,
              title,
              description,
              category,
              kind,
              copied.file.absolutePath,
              copied.durationSec,
              channelDraft.channelId,
              channelDraft.channelTitle,
              channelDraft.channelHandle,
              channelDraft.channelAvatarEmoji,
              channelDraft.channelDescription,
              channelDraft.linkedChatId,
              accentStart,
              accentEnd,
            )
          }
          showUploadSheet = false
          activeSubTab = if (kind == NovaVideoKind.SHORT) VideoHubSubTab.SHORTS else VideoHubSubTab.REGULAR
          if (kind == NovaVideoKind.REGULAR) selectedCategory = "Все"
          selectedChannelFilterId = null
          statusMessage = when {
            channelDraft.isPublicForAll && onPublishPublicVideo != null ->
              "Публикация в общую ленту для всех пользователей..."
            kind == NovaVideoKind.SHORT -> "Короткое видео добавлено"
            else -> "Видео успешно загружено"
          }
        }
      },
      copyVideoFile = { uri ->
        withContext(Dispatchers.IO) {
          NovaVideoHubStore.copyPickedVideoToAppStorage(context.applicationContext, uri)
        }
      },
      discardUnusedFile = { file ->
        scope.launch(Dispatchers.IO) {
          runCatching { if (file.exists()) file.delete() }
        }
      },
    )
  }

  val activeChannel = inspectedChannel
  if (activeChannel != null) {
    val latestChannel = snapshot.channels.firstOrNull { it.id == activeChannel.id } ?: activeChannel
    val channelVideos = remember(snapshot.videos, latestChannel.id) {
      snapshot.videos.filter { it.resolvedChannelId() == latestChannel.id }
    }
    val channelStats = remember(snapshot, latestChannel) {
      snapshot.statsForChannel(latestChannel)
    }
    ChannelAuthorProfileSheet(
      channel = latestChannel,
      channelVideos = channelVideos,
      stats = channelStats,
      snapshot = snapshot,
      isSubscribed = snapshot.isSubscribedToChannel(latestChannel.id),
      subscriberCount = channelStats.subscriberCount,
      isFilterActive = selectedChannelFilterId == latestChannel.id,
      onToggleSubscribe = { toggleChannelSubscriptionAsync(latestChannel) },
      onToggleFilterByChannel = {
        selectedChannelFilterId = if (selectedChannelFilterId == latestChannel.id) null else latestChannel.id
      },
      onPlayVideo = ::openVideoPlayer,
      onOpenLinkedChat = onOpenLinkedChatChannel,
      onDismiss = { inspectedChannel = null },
    )
  }

  val targetCommentVideo = commentTargetVideo
  if (targetCommentVideo != null) {
    val isRemoteCommunityVideo = targetCommentVideo.authorUid.isNotBlank() && observeRemoteVideoComments != null
    val remoteCommentsFlow = remember(targetCommentVideo.id, isRemoteCommunityVideo) {
      if (isRemoteCommunityVideo) observeRemoteVideoComments.invoke(targetCommentVideo.id) else emptyFlow()
    }
    val remoteComments by remoteCommentsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(targetCommentVideo.id, isRemoteCommunityVideo) {
      if (!isRemoteCommunityVideo) {
        localComments = withContext(Dispatchers.IO) { store.loadLocalComments(targetCommentVideo.id) }
      }
    }

    val isVideoOwner = (currentUserId.isNotBlank() && targetCommentVideo.authorUid == currentUserId) ||
      (targetCommentVideo.authorUid.isBlank() && targetCommentVideo.isUserUploaded)

    VideoCommentsSheet(
      video = targetCommentVideo,
      comments = if (isRemoteCommunityVideo) remoteComments else localComments,
      currentUserId = currentUserId,
      isVideoOwner = isVideoOwner,
      isSending = isSendingComment,
      errorText = commentErrorText,
      onSendComment = { text, parentId ->
        commentErrorText = null
        if (isRemoteCommunityVideo && onAddRemoteVideoComment != null) {
          isSendingComment = true
          onAddRemoteVideoComment.invoke(targetCommentVideo.id, text, parentId) { ok, err ->
            isSendingComment = false
            if (!ok) {
              commentErrorText = err ?: "Не удалось отправить комментарий"
            }
          }
        } else {
          scope.launch {
            val authorName = myProfile?.displayName?.takeIf { it.isNotBlank() } ?: "Вы"
            localComments = withContext(Dispatchers.IO) {
              store.addLocalComment(
                videoId = targetCommentVideo.id,
                authorUid = currentUserId.ifBlank { "local_self" },
                authorName = authorName,
                authorAvatarEmoji = "💬",
                text = text,
                parentCommentId = parentId,
                isCreatorReply = isVideoOwner,
              )
            }
          }
        }
      },
      onToggleLike = { commentId ->
        if (isRemoteCommunityVideo && onToggleRemoteVideoCommentLike != null) {
          onToggleRemoteVideoCommentLike.invoke(targetCommentVideo.id, commentId)
        } else {
          scope.launch {
            localComments = withContext(Dispatchers.IO) {
              store.toggleLocalCommentLike(targetCommentVideo.id, commentId, currentUserId)
            }
          }
        }
      },
      onDeleteComment = { commentId ->
        if (isRemoteCommunityVideo && onDeleteRemoteVideoComment != null) {
          onDeleteRemoteVideoComment.invoke(targetCommentVideo.id, commentId)
        } else {
          scope.launch {
            localComments = withContext(Dispatchers.IO) {
              store.deleteLocalComment(targetCommentVideo.id, commentId)
            }
          }
        }
      },
      onDismiss = {
        commentTargetVideo = null
        commentErrorText = null
      },
    )
  }

  val targetShareVideo = shareTargetVideo
  if (targetShareVideo != null && onShareVideoToChat != null) {
    ShareVideoToChatSheet(
      video = targetShareVideo,
      chats = availableChats,
      onSendToChat = { room, comment ->
        onShareVideoToChat.invoke(room, targetShareVideo, comment)
        shareTargetVideo = null
        statusMessage = "Видео отправлено в «${room.title.ifBlank { "чат" }}»"
      },
      onDismiss = { shareTargetVideo = null },
    )
  }
}

@Composable
private fun RegularVideosFeed(
  videos: List<NovaVideoItem>,
  snapshot: NovaVideoHubSnapshot,
  selectedCategory: String,
  selectedChannelFilterId: String?,
  onSelectCategory: (String) -> Unit,
  onClearChannelFilter: () -> Unit,
  onInspectChannel: (NovaVideoChannel) -> Unit,
  onToggleChannelSubscribe: (NovaVideoChannel) -> Unit,
  onPlayVideo: (NovaVideoItem) -> Unit,
  onToggleLike: (NovaVideoItem) -> Unit,
  onToggleDislike: (NovaVideoItem) -> Unit,
  onToggleFavorite: (NovaVideoItem) -> Unit,
  onOpenComments: (NovaVideoItem) -> Unit,
  onShareVideo: ((NovaVideoItem) -> Unit)? = null,
  onDeleteUserVideo: (NovaVideoItem) -> Unit,
  onOpenUpload: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxWidth(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item(key = "categories_row") {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        VIDEO_HUB_CATEGORIES.forEach { category ->
          FilterChip(
            selected = selectedCategory == category,
            onClick = { onSelectCategory(category) },
            label = { Text(category) },
            modifier = Modifier
              .height(48.dp)
              .testTag("videos_category_$category"),
          )
        }
      }
    }

    item(key = "channel_authors_strip_item") {
      ChannelAuthorsDiscoveryStrip(
        channels = snapshot.channels,
        snapshot = snapshot,
        selectedChannelFilterId = selectedChannelFilterId,
        onInspectChannel = onInspectChannel,
        onClearChannelFilter = onClearChannelFilter,
      )
    }

    if (videos.isEmpty()) {
      item(key = "regular_empty") {
        EmptyVideosCard(
          title = "Видео пока не найдены",
          subtitle = "Попробуйте другую категорию или загрузите своё видео с устройства.",
          primaryLabel = "Загрузить видео",
          onPrimaryClick = onOpenUpload,
        )
      }
    } else {
      items(videos, key = { it.id }) { item ->
        val channel = snapshot.channelFor(item)
        RegularVideoCard(
          item = item,
          channel = channel,
          isSubscribedToChannel = snapshot.isSubscribedToChannel(channel.id),
          channelSubscribers = snapshot.displaySubscribers(channel),
          reaction = snapshot.reactionFor(item.id),
          isFavorite = snapshot.isFavorite(item.id),
          likeCount = snapshot.displayLikes(item),
          dislikeCount = snapshot.displayDislikes(item),
          viewCount = snapshot.displayViews(item),
          showKindBadge = false,
          onPlay = { onPlayVideo(item) },
          onInspectChannel = { onInspectChannel(channel) },
          onToggleSubscribeChannel = { onToggleChannelSubscribe(channel) },
          onLike = { onToggleLike(item) },
          onDislike = { onToggleDislike(item) },
          onFavorite = { onToggleFavorite(item) },
          onComments = { onOpenComments(item) },
          onShare = if (onShareVideo != null) ({ onShareVideo(item) }) else null,
          onDelete = if (item.isUserUploaded) ({ onDeleteUserVideo(item) }) else null,
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 680.dp)
            .animateItem(),
        )
      }
    }

    item(key = "regular_bottom_spacer") {
      Spacer(modifier = Modifier.height(88.dp))
    }
  }
}

@Composable
private fun FavoritesVideosFeed(
  videos: List<NovaVideoItem>,
  snapshot: NovaVideoHubSnapshot,
  onPlayVideo: (NovaVideoItem) -> Unit,
  onInspectChannel: (NovaVideoChannel) -> Unit,
  onToggleChannelSubscribe: (NovaVideoChannel) -> Unit,
  onToggleLike: (NovaVideoItem) -> Unit,
  onToggleDislike: (NovaVideoItem) -> Unit,
  onToggleFavorite: (NovaVideoItem) -> Unit,
  onOpenComments: (NovaVideoItem) -> Unit,
  onShareVideo: ((NovaVideoItem) -> Unit)? = null,
  onDeleteUserVideo: (NovaVideoItem) -> Unit,
  onBrowseRegular: () -> Unit,
  onBrowseShorts: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxWidth(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    if (videos.isEmpty()) {
      item(key = "favorites_empty") {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = CircleShape,
              modifier = Modifier.size(64.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Outlined.FavoriteBorder,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(30.dp),
                )
              }
            }
            Text(
              text = "В избранном пока пусто",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "Нажмите на сердечко у любого видео или короткого ролика, чтобы сохранить его сюда.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Button(onClick = onBrowseRegular, modifier = Modifier.height(48.dp)) {
                Text("К видео")
              }
              OutlinedButton(onClick = onBrowseShorts, modifier = Modifier.height(48.dp)) {
                Text("Короткие")
              }
            }
          }
        }
      }
    } else {
      items(videos, key = { it.id }) { item ->
        val channel = snapshot.channelFor(item)
        RegularVideoCard(
          item = item,
          channel = channel,
          isSubscribedToChannel = snapshot.isSubscribedToChannel(channel.id),
          channelSubscribers = snapshot.displaySubscribers(channel),
          reaction = snapshot.reactionFor(item.id),
          isFavorite = snapshot.isFavorite(item.id),
          likeCount = snapshot.displayLikes(item),
          dislikeCount = snapshot.displayDislikes(item),
          viewCount = snapshot.displayViews(item),
          showKindBadge = true,
          onPlay = { onPlayVideo(item) },
          onInspectChannel = { onInspectChannel(channel) },
          onToggleSubscribeChannel = { onToggleChannelSubscribe(channel) },
          onLike = { onToggleLike(item) },
          onDislike = { onToggleDislike(item) },
          onFavorite = { onToggleFavorite(item) },
          onComments = { onOpenComments(item) },
          onShare = if (onShareVideo != null) ({ onShareVideo(item) }) else null,
          onDelete = if (item.isUserUploaded) ({ onDeleteUserVideo(item) }) else null,
          modifier = Modifier
            .fillMaxWidth()
            .animateItem(),
        )
      }
    }
  }
}

@Composable
private fun RegularVideoCard(
  item: NovaVideoItem,
  channel: NovaVideoChannel,
  isSubscribedToChannel: Boolean,
  channelSubscribers: Int,
  reaction: NovaVideoReaction,
  isFavorite: Boolean,
  likeCount: Int,
  dislikeCount: Int,
  viewCount: Int,
  showKindBadge: Boolean,
  onPlay: () -> Unit,
  onInspectChannel: () -> Unit,
  onToggleSubscribeChannel: () -> Unit,
  onLike: () -> Unit,
  onDislike: () -> Unit,
  onFavorite: () -> Unit,
  onComments: () -> Unit,
  onShare: (() -> Unit)? = null,
  onDelete: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  val startColor = remember(item.accentStartArgb) { Color(item.accentStartArgb) }
  val endColor = remember(item.accentEndArgb) { Color(item.accentEndArgb) }

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(22.dp),
    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    onClick = onPlay,
    modifier = modifier.testTag("video_card_${item.id}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Hero gradient preview thumbnail
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(16f / 9f)
          .background(Brush.linearGradient(listOf(startColor, endColor))),
      ) {
        // Subtle decorative circles for visual depth
        Box(
          modifier = Modifier
            .size(160.dp)
            .align(Alignment.TopEnd)
            .padding(end = 10.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f)),
        )
        Box(
          modifier = Modifier
            .size(96.dp)
            .align(Alignment.BottomStart)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.14f)),
        )

        // Subtle dark scrim at bottom for badge legibility
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .align(Alignment.BottomCenter)
            .background(
              Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))),
            ),
        )

        // Top badges
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .align(Alignment.TopStart),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            color = Color.Black.copy(alpha = 0.46f),
            shape = RoundedCornerShape(10.dp),
          ) {
            Text(
              text = item.category,
              color = Color.White,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Medium,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
          if (showKindBadge) {
            Surface(
              color = if (item.kind == NovaVideoKind.SHORT) Color(0xFFEC4899) else NovaCyan,
              shape = RoundedCornerShape(10.dp),
            ) {
              Text(
                text = item.kind.labelRu,
                color = if (item.kind == NovaVideoKind.SHORT) Color.White else Color(0xFF042F2E),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
          if (item.isUserUploaded) {
            Surface(
              color = Color(0xFF10B981),
              shape = RoundedCornerShape(10.dp),
            ) {
              Text(
                text = "Моё",
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
        }

        // Center play pill
        Surface(
          color = Color.Black.copy(alpha = 0.48f),
          shape = CircleShape,
          border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f)),
          modifier = Modifier
            .size(62.dp)
            .align(Alignment.Center),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.PlayArrow,
              contentDescription = "Смотреть ${item.title}",
              tint = Color.White,
              modifier = Modifier.size(34.dp),
            )
          }
        }

        // Bottom-start views badge on thumbnail
        Surface(
          color = Color.Black.copy(alpha = 0.65f),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(12.dp)
            .testTag("video_views_${item.id}"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Visibility,
              contentDescription = "Просмотры",
              tint = NovaCyan,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = "${formatCompactCounter(viewCount)} просм.",
              color = Color.White,
              style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
              fontWeight = FontWeight.Medium,
            )
          }
        }

        // Duration pill
        if (item.durationSec > 0) {
          Surface(
            color = Color.Black.copy(alpha = 0.72f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(12.dp),
          ) {
            Text(
              text = formatVideoDurationSec(item.durationSec),
              color = Color.White,
              style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
      }

      // Details & actions
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = item.title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )

        // Interactive Channel Author row
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            onClick = onInspectChannel,
            color = Color.Transparent,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("video_channel_author_${item.id}"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier
                .height(48.dp)
                .padding(end = 6.dp),
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .size(32.dp)
                  .clip(CircleShape)
                  .background(
                    Brush.linearGradient(
                      listOf(Color(channel.accentStartArgb), Color(channel.accentEndArgb)),
                    ),
                  ),
              ) {
                Text(text = channel.avatarEmoji.ifBlank { "📺" }, fontSize = 15.sp)
              }
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = channel.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                  )
                  if (channel.isVerified) {
                    Icon(
                      imageVector = Icons.Filled.Verified,
                      contentDescription = "Подтверждённый автор",
                      tint = NovaCyan,
                      modifier = Modifier.size(14.dp),
                    )
                  }
                }
                Text(
                  text = "${channel.handle} • ${formatCompactCounter(channelSubscribers)} подп.",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }

          Surface(
            onClick = onToggleSubscribeChannel,
            color = if (isSubscribedToChannel) {
              MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
              MaterialTheme.colorScheme.primaryContainer
            },
            shape = RoundedCornerShape(14.dp),
            border = if (isSubscribedToChannel) {
              BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
            } else {
              null
            },
            modifier = Modifier.testTag("video_subscribe_${item.id}"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              modifier = Modifier
                .height(48.dp)
                .padding(horizontal = 12.dp),
            ) {
              if (isSubscribedToChannel) {
                Icon(
                  imageVector = Icons.Filled.Check,
                  contentDescription = null,
                  tint = NovaCyan,
                  modifier = Modifier.size(14.dp),
                )
              }
              Text(
                text = if (isSubscribedToChannel) "Подписаны" else "Подписаться",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isSubscribedToChannel) {
                  MaterialTheme.colorScheme.onSurface
                } else {
                  MaterialTheme.colorScheme.onPrimaryContainer
                },
                maxLines = 1,
              )
            }
          }
        }

        if (item.description.isNotBlank()) {
          Text(
            text = item.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val isLiked = reaction == NovaVideoReaction.LIKE
          val isDisliked = reaction == NovaVideoReaction.DISLIKE

          // Like button
          Surface(
            color = if (isLiked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(14.dp),
            onClick = onLike,
            modifier = Modifier
              .semantics(mergeDescendants = true) {}
              .testTag("video_like_${item.id}"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier
                .height(48.dp)
                .padding(horizontal = 14.dp),
            ) {
              Icon(
                imageVector = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                contentDescription = "Нравится",
                tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = formatCompactCounter(likeCount),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (isLiked) FontWeight.SemiBold else FontWeight.Medium,
              )
            }
          }

          // Dislike button
          Surface(
            color = if (isDisliked) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(14.dp),
            onClick = onDislike,
            modifier = Modifier
              .semantics(mergeDescendants = true) {}
              .testTag("video_dislike_${item.id}"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier
                .height(48.dp)
                .padding(horizontal = 14.dp),
            ) {
              Icon(
                imageVector = if (isDisliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                contentDescription = "Не нравится",
                tint = if (isDisliked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = formatCompactCounter(dislikeCount),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = if (isDisliked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (isDisliked) FontWeight.SemiBold else FontWeight.Medium,
              )
            }
          }

          Spacer(modifier = Modifier.weight(1f))

          // Comments button
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = CircleShape,
          ) {
            IconButton(
              onClick = onComments,
              modifier = Modifier
                .size(48.dp)
                .testTag("video_comment_${item.id}"),
            ) {
              Icon(
                imageVector = Icons.Outlined.ChatBubbleOutline,
                contentDescription = "Комментарии",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          if (onShare != null) {
            Surface(
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              shape = CircleShape,
            ) {
              IconButton(
                onClick = onShare,
                modifier = Modifier
                  .size(48.dp)
                  .testTag("video_share_${item.id}"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Share,
                  contentDescription = "Поделиться в чат",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          // Favorite toggle
          Surface(
            color = if (isFavorite) Color(0xFFEC4899).copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = CircleShape,
          ) {
            IconButton(
              onClick = onFavorite,
              modifier = Modifier
                .size(48.dp)
                .testTag("video_fav_${item.id}"),
            ) {
              Icon(
                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (isFavorite) "Убрать из избранного" else "В избранное",
                tint = if (isFavorite) Color(0xFFEC4899) else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          if (onDelete != null) {
            Surface(
              color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
              shape = CircleShape,
            ) {
              IconButton(
                onClick = onDelete,
                modifier = Modifier
                  .size(48.dp)
                  .testTag("video_delete_${item.id}"),
              ) {
                Icon(
                  imageVector = Icons.Filled.DeleteOutline,
                  contentDescription = "Удалить видео",
                  tint = MaterialTheme.colorScheme.error,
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
private fun ShortsVerticalFeed(
  videos: List<NovaVideoItem>,
  snapshot: NovaVideoHubSnapshot,
  isMuted: Boolean,
  onToggleMute: () -> Unit,
  onToggleLike: (NovaVideoItem) -> Unit,
  onToggleDislike: (NovaVideoItem) -> Unit,
  onToggleFavorite: (NovaVideoItem) -> Unit,
  onOpenComments: (NovaVideoItem) -> Unit,
  onShareVideo: ((NovaVideoItem) -> Unit)? = null,
  onInspectChannel: (NovaVideoChannel) -> Unit,
  onToggleChannelSubscribe: (NovaVideoChannel) -> Unit,
  onOpenFullScreen: (NovaVideoItem) -> Unit,
  onRecordView: (NovaVideoItem) -> Unit,
  onOpenUpload: () -> Unit,
  onDeleteUserVideo: (NovaVideoItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (videos.isEmpty()) {
    Box(
      modifier = modifier
        .fillMaxWidth()
        .background(Color.Black)
        .padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      EmptyVideosCard(
        title = "Короткие видео не найдены",
        subtitle = "Загрузите свой вертикальный или короткий ролик в ленту Shorts.",
        primaryLabel = "Загрузить короткое",
        onPrimaryClick = onOpenUpload,
      )
    }
    return
  }

  val pagerState = rememberPagerState(pageCount = { videos.size })

  VerticalPager(
    state = pagerState,
    beyondViewportPageCount = 0,
    modifier = modifier
      .fillMaxWidth()
      .background(Color.Black)
      .testTag("shorts_vertical_pager"),
  ) { pageIndex ->
    val item = videos[pageIndex]
    val channel = snapshot.channelFor(item)
    val isActivePage = pagerState.currentPage == pageIndex
    ShortVideoPage(
      item = item,
      channel = channel,
      isSubscribedToChannel = snapshot.isSubscribedToChannel(channel.id),
      isActivePage = isActivePage,
      isMuted = isMuted,
      reaction = snapshot.reactionFor(item.id),
      isFavorite = snapshot.isFavorite(item.id),
      likeCount = snapshot.displayLikes(item),
      dislikeCount = snapshot.displayDislikes(item),
      viewCount = snapshot.displayViews(item),
      onToggleMute = onToggleMute,
      onLike = { onToggleLike(item) },
      onDislike = { onToggleDislike(item) },
      onFavorite = { onToggleFavorite(item) },
      onComments = { onOpenComments(item) },
      onShare = if (onShareVideo != null) ({ onShareVideo(item) }) else null,
      onInspectChannel = { onInspectChannel(channel) },
      onToggleSubscribeChannel = { onToggleChannelSubscribe(channel) },
      onOpenFullScreen = { onOpenFullScreen(item) },
      onViewed = { onRecordView(item) },
      onOpenUpload = onOpenUpload,
      onDelete = if (item.isUserUploaded) ({ onDeleteUserVideo(item) }) else null,
    )
  }
}

@Composable
private fun ShortVideoPage(
  item: NovaVideoItem,
  channel: NovaVideoChannel,
  isSubscribedToChannel: Boolean,
  isActivePage: Boolean,
  isMuted: Boolean,
  reaction: NovaVideoReaction,
  isFavorite: Boolean,
  likeCount: Int,
  dislikeCount: Int,
  viewCount: Int,
  onToggleMute: () -> Unit,
  onLike: () -> Unit,
  onDislike: () -> Unit,
  onFavorite: () -> Unit,
  onComments: () -> Unit,
  onShare: (() -> Unit)? = null,
  onInspectChannel: () -> Unit,
  onToggleSubscribeChannel: () -> Unit,
  onOpenFullScreen: () -> Unit,
  onViewed: () -> Unit,
  onOpenUpload: () -> Unit,
  onDelete: (() -> Unit)?,
) {
  val startColor = remember(item.accentStartArgb) { Color(item.accentStartArgb) }
  val endColor = remember(item.accentEndArgb) { Color(item.accentEndArgb) }

  LaunchedEffect(item.id, isActivePage) {
    if (isActivePage) {
      onViewed()
    }
  }

  var retryKey by remember(item.id) { mutableIntStateOf(0) }
  var isUserPaused by remember(item.id, isActivePage) { mutableStateOf(false) }
  var isPrepared by remember(item.id, isActivePage, retryKey) { mutableStateOf(false) }
  var isBuffering by remember(item.id, isActivePage, retryKey) { mutableStateOf(false) }
  var playerError by remember(item.id, isActivePage, retryKey) { mutableStateOf(false) }
  var progressFraction by remember(item.id, isActivePage, retryKey) { mutableFloatStateOf(0f) }
  var mediaPlayer by remember(item.id, isActivePage, retryKey) { mutableStateOf<MediaPlayer?>(null) }
  val disposedRef = remember(item.id, isActivePage, retryKey) { AtomicBoolean(false) }

  LaunchedEffect(isActivePage, isUserPaused, isPrepared, mediaPlayer) {
    val mp = mediaPlayer ?: return@LaunchedEffect
    if (!isPrepared) return@LaunchedEffect
    runCatching {
      if (isActivePage && !isUserPaused && !mp.isPlaying) mp.start()
      else if ((!isActivePage || isUserPaused) && mp.isPlaying) mp.pause()
    }
  }

  LaunchedEffect(isMuted, mediaPlayer) {
    val mp = mediaPlayer ?: return@LaunchedEffect
    runCatching {
      val v = if (isMuted) 0f else 1f
      mp.setVolume(v, v)
    }
  }

  val perf = LocalNovaPerf.current
  val pollIntervalMs = if (perf.isEcoMode) 360L else 160L
  LaunchedEffect(isActivePage, isUserPaused, isPrepared, mediaPlayer, pollIntervalMs) {
    val mp = mediaPlayer ?: return@LaunchedEffect
    while (isActivePage && !isUserPaused && isPrepared) {
      runCatching {
        val dur = mp.duration.toFloat()
        if (dur > 0f) {
          progressFraction = (mp.currentPosition.toFloat() / dur).coerceIn(0f, 1f)
        }
      }
      delay(pollIntervalMs)
    }
  }

  // Timeout watchdog so stalled short video streams fail gracefully instead of spinning forever
  LaunchedEffect(item.id, isActivePage, retryKey, isPrepared, playerError) {
    if (isActivePage && !isPrepared && !playerError) {
      delay(10_000L)
      if (isActivePage && !isPrepared && !playerError && !disposedRef.get()) {
        val stalled = mediaPlayer
        mediaPlayer = null
        releaseMediaPlayerAsync(stalled)
        isBuffering = false
        playerError = true
      }
    }
  }

  DisposableEffect(item.id, isActivePage, retryKey) {
    onDispose {
      disposedRef.set(true)
      val mp = mediaPlayer
      mediaPlayer = null
      releaseMediaPlayerAsync(mp)
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Brush.linearGradient(listOf(startColor, endColor)))
      .pointerInput(item.id) {
        detectTapGestures(
          onTap = {
            isUserPaused = !isUserPaused
          },
          onDoubleTap = {
            if (reaction != NovaVideoReaction.LIKE) onLike()
          },
        )
      },
  ) {
    if (isActivePage && !playerError) {
      AndroidView(
        factory = { ctx ->
          TextureView(ctx).apply {
            val tv = this
            surfaceTextureListener = object : TextureView.SurfaceTextureListener {
              override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                if (disposedRef.get() || !isActivePage) return
                runCatching {
                  val mp = MediaPlayer().apply {
                    setDataSource(item.mediaUrlOrPath)
                    setSurface(Surface(st))
                    isLooping = true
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
                      if (disposedRef.get() || !isActivePage || prepared !== mediaPlayer) {
                        releaseMediaPlayerAsync(prepared)
                        return@setOnPreparedListener
                      }
                      applyCenterCropMatrix(tv, prepared.videoWidth, prepared.videoHeight)
                      isPrepared = true
                      isBuffering = false
                      val v = if (isMuted) 0f else 1f
                      prepared.setVolume(v, v)
                      if (isActivePage && !isUserPaused) prepared.start()
                    }
                    setOnErrorListener { _, _, _ ->
                      isBuffering = false
                      playerError = true
                      true
                    }
                    prepareAsync()
                  }
                  mediaPlayer = mp
                }.onFailure {
                  playerError = true
                }
              }

              override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                val mp = mediaPlayer ?: return
                runCatching { applyCenterCropMatrix(tv, mp.videoWidth, mp.videoHeight) }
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
    }

    // Center loading / pause / retry overlays
    if (isActivePage && (!isPrepared || isBuffering) && !playerError) {
      CircularProgressIndicator(
        color = Color.White.copy(alpha = 0.85f),
        strokeWidth = 2.5.dp,
        modifier = Modifier
          .align(Alignment.Center)
          .size(38.dp),
      )
    }

    if (playerError) {
      Surface(
        color = Color.Black.copy(alpha = 0.55f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.align(Alignment.Center),
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
        ) {
          Text(
            text = "Не удалось загрузить поток",
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium,
          )
          FilledTonalButton(
            onClick = {
              playerError = false
              retryKey++
            },
            modifier = Modifier.height(48.dp),
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Повторить")
          }
        }
      }
    } else if (isUserPaused) {
      Surface(
        color = Color.Black.copy(alpha = 0.52f),
        shape = CircleShape,
        modifier = Modifier
          .align(Alignment.Center)
          .size(72.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = "Продолжить",
            tint = Color.White,
            modifier = Modifier.size(40.dp),
          )
        }
      }
    }

    // Bottom gradient overlay for crisp text readability
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(220.dp)
        .align(Alignment.BottomCenter)
        .background(
          Brush.verticalGradient(
            listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.88f)),
          ),
        ),
    )

    // Right-side floating vertical action column
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 12.dp, bottom = 88.dp),
    ) {
      val isLiked = reaction == NovaVideoReaction.LIKE
      val isDisliked = reaction == NovaVideoReaction.DISLIKE

      ShortsActionBubble(
        icon = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
        label = formatCompactCounter(likeCount),
        active = isLiked,
        activeTint = NovaCyan,
        contentDescription = "Нравится",
        testTag = "short_like_${item.id}",
        onClick = onLike,
      )

      ShortsActionBubble(
        icon = if (isDisliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
        label = formatCompactCounter(dislikeCount),
        active = isDisliked,
        activeTint = Color(0xFFEF4444),
        contentDescription = "Не нравится",
        testTag = "short_dislike_${item.id}",
        onClick = onDislike,
      )

      ShortsActionBubble(
        icon = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
        label = if (isFavorite) "Сохранено" else "В избр.",
        active = isFavorite,
        activeTint = Color(0xFFEC4899),
        contentDescription = if (isFavorite) "Убрать из избранного" else "В избранное",
        testTag = "short_fav_${item.id}",
        onClick = onFavorite,
      )

      ShortsActionBubble(
        icon = Icons.Outlined.ChatBubbleOutline,
        label = "Комм.",
        active = false,
        activeTint = NovaCyan,
        contentDescription = "Открыть комментарии",
        testTag = "short_comment_${item.id}",
        onClick = onComments,
      )

      if (onShare != null) {
        ShortsActionBubble(
          icon = Icons.Filled.Share,
          label = "В чат",
          active = false,
          activeTint = NovaCyan,
          contentDescription = "Поделиться в чат",
          testTag = "short_share_${item.id}",
          onClick = onShare,
        )
      }

      ShortsActionBubble(
        icon = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
        label = if (isMuted) "Без зв." else "Звук",
        active = isMuted,
        activeTint = Color(0xFFF59E0B),
        contentDescription = if (isMuted) "Включить звук" else "Выключить звук",
        testTag = "short_mute_button",
        onClick = onToggleMute,
      )

      ShortsActionBubble(
        icon = Icons.Filled.Add,
        label = "Загрузить",
        active = false,
        activeTint = Color.White,
        contentDescription = "Загрузить короткое видео",
        testTag = "short_upload_button",
        onClick = onOpenUpload,
      )

      if (onDelete != null) {
        ShortsActionBubble(
          icon = Icons.Filled.DeleteOutline,
          label = "Удалить",
          active = true,
          activeTint = Color(0xFFEF4444),
          contentDescription = "Удалить видео",
          testTag = "short_delete_${item.id}",
          onClick = onDelete,
        )
      }
    }

    // Bottom-left metadata overlay with clickable Channel Author & Subscribe button
    Column(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .fillMaxWidth()
        .padding(start = 16.dp, end = 88.dp, bottom = 88.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          onClick = onInspectChannel,
          color = Color.White.copy(alpha = 0.16f),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.28f)),
          modifier = Modifier
            .weight(1f, fill = false)
            .testTag("short_channel_author_${item.id}"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
              .height(48.dp)
              .padding(horizontal = 10.dp),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                  Brush.linearGradient(
                    listOf(Color(channel.accentStartArgb), Color(channel.accentEndArgb)),
                  ),
                ),
            ) {
              Text(text = channel.avatarEmoji.ifBlank { "📺" }, fontSize = 14.sp)
            }
            Column {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = channel.title,
                  color = Color.White,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (channel.isVerified) {
                  Icon(
                    imageVector = Icons.Filled.Verified,
                    contentDescription = "Подтверждённый автор",
                    tint = NovaCyan,
                    modifier = Modifier.size(14.dp),
                  )
                }
              }
              Text(
                text = channel.handle,
                color = Color.White.copy(alpha = 0.78f),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        Surface(
          onClick = onToggleSubscribeChannel,
          color = if (isSubscribedToChannel) Color.White.copy(alpha = 0.2f) else NovaCyan,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.testTag("short_subscribe_${item.id}"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
              .height(48.dp)
              .padding(horizontal = 12.dp),
          ) {
            Text(
              text = if (isSubscribedToChannel) "Подписаны" else "Подписаться",
              color = if (isSubscribedToChannel) Color.White else Color(0xFF042F2E),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
          }
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          color = Color.Black.copy(alpha = 0.45f),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.testTag("short_views_${item.id}"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Visibility,
              contentDescription = "Просмотры",
              tint = NovaCyan,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = "${formatCompactCounter(viewCount)} просм.",
              color = Color.White,
              style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
              fontWeight = FontWeight.Medium,
            )
          }
        }
        if (item.isPublicForAll && item.authorUid.isNotBlank()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Public,
              contentDescription = null,
              tint = NovaCyan,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = if (item.isUserUploaded) "Ваше короткое для всех" else "Из ленты сообщества",
              color = NovaCyan,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }

      Text(
        text = item.title,
        color = Color.White,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      if (item.description.isNotBlank()) {
        Text(
          text = item.description,
          color = Color.White.copy(alpha = 0.85f),
          style = MaterialTheme.typography.bodyMedium,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Surface(
        color = Color.White.copy(alpha = 0.18f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
        onClick = onOpenFullScreen,
        modifier = Modifier.testTag("short_fullscreen_${item.id}"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier
            .height(48.dp)
            .padding(horizontal = 14.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Fullscreen,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "Открыть плеер",
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
          )
        }
      }
    }

    // Thin progress bar along the bottom edge
    LinearProgressIndicator(
      progress = { progressFraction },
      color = NovaCyan,
      trackColor = Color.White.copy(alpha = 0.2f),
      modifier = Modifier
        .fillMaxWidth()
        .height(3.dp)
        .align(Alignment.BottomCenter),
    )
  }
}

@Composable
private fun ShortsActionBubble(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  active: Boolean,
  activeTint: Color,
  contentDescription: String,
  testTag: String,
  onClick: () -> Unit,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Surface(
      color = if (active) activeTint.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.44f),
      shape = CircleShape,
      border = if (active) BorderStroke(1.dp, activeTint.copy(alpha = 0.8f)) else BorderStroke(0.5.dp, Color.White.copy(alpha = 0.25f)),
    ) {
      IconButton(
        onClick = onClick,
        modifier = Modifier
          .size(48.dp)
          .testTag(testTag),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = contentDescription,
          tint = if (active) activeTint else Color.White,
          modifier = Modifier.size(24.dp),
        )
      }
    }
    Text(
      text = label,
      color = Color.White,
      style = MaterialTheme.typography.labelSmall.copy(
        fontSize = 10.sp,
        fontFeatureSettings = "tnum",
      ),
      fontWeight = FontWeight.Medium,
      maxLines = 1,
    )
  }
}

@Composable
private fun EmptyVideosCard(
  title: String,
  subtitle: String,
  primaryLabel: String,
  onPrimaryClick: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(24.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.VideoLibrary,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(42.dp),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      Button(
        onClick = onPrimaryClick,
        modifier = Modifier.height(48.dp),
      ) {
        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(primaryLabel)
      }
    }
  }
}
