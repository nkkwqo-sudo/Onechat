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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VideoLibrary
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.data.local.CopiedVideoResult
import com.example.data.local.NovaVideoHubSnapshot
import com.example.data.local.NovaVideoHubStore
import com.example.data.model.NovaVideoItem
import com.example.data.model.NovaVideoKind
import com.example.data.model.NovaVideoReaction
import com.example.data.model.VIDEO_HUB_CATEGORIES
import com.example.data.model.formatCompactCounter
import com.example.data.model.formatVideoDurationSec
import com.example.performance.LocalNovaPerf
import com.example.ui.components.FullScreenVideoStreamDialog
import com.example.ui.components.applyCenterCropMatrix
import com.example.ui.theme.NovaCyan
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val store = remember(context) { NovaVideoHubStore(context.applicationContext) }
  var snapshot by remember(store) { mutableStateOf(store.loadSnapshot()) }

  var activeSubTab by remember { mutableStateOf(initialSubTab) }
  var selectedCategory by remember { mutableStateOf("Все") }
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

  val normalizedQuery = searchQuery.trim().lowercase()

  fun matchesQuery(item: NovaVideoItem): Boolean {
    if (normalizedQuery.isEmpty()) return true
    return item.title.lowercase().contains(normalizedQuery) ||
      item.description.lowercase().contains(normalizedQuery) ||
      item.author.lowercase().contains(normalizedQuery) ||
      item.category.lowercase().contains(normalizedQuery)
  }

  val regularVideos = remember(snapshot.videos, selectedCategory, normalizedQuery) {
    snapshot.videos
      .filter { it.kind == NovaVideoKind.REGULAR }
      .filter {
        when (selectedCategory) {
          "Все" -> true
          "Мои" -> it.isUserUploaded
          else -> it.category.equals(selectedCategory, ignoreCase = true)
        }
      }
      .filter(::matchesQuery)
  }

  val shortVideos = remember(snapshot.videos, normalizedQuery) {
    snapshot.videos
      .filter { it.kind == NovaVideoKind.SHORT }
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
              text = "${snapshot.videos.size} роликов • ${snapshot.favoriteIds.size} в избранном",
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

    // Content area
    when (activeSubTab) {
      VideoHubSubTab.REGULAR -> {
        RegularVideosFeed(
          videos = regularVideos,
          snapshot = snapshot,
          selectedCategory = selectedCategory,
          onSelectCategory = { selectedCategory = it },
          onPlayVideo = { activeFullScreenVideo = it },
          onToggleLike = { snapshot = store.toggleLike(it) },
          onToggleDislike = { snapshot = store.toggleDislike(it) },
          onToggleFavorite = { item ->
            val wasFav = snapshot.isFavorite(item.id)
            snapshot = store.toggleFavorite(item.id)
            statusMessage = if (wasFav) "Убрано из избранного" else "Добавлено в избранное"
          },
          onDeleteUserVideo = { item ->
            snapshot = store.deleteUserVideo(item.id)
            statusMessage = "Видео удалено"
          },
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
          onToggleLike = { snapshot = store.toggleLike(it) },
          onToggleDislike = { snapshot = store.toggleDislike(it) },
          onToggleFavorite = { item ->
            val wasFav = snapshot.isFavorite(item.id)
            snapshot = store.toggleFavorite(item.id)
            statusMessage = if (wasFav) "Убрано из избранного" else "Добавлено в избранное"
          },
          onOpenFullScreen = { activeFullScreenVideo = it },
          onOpenUpload = { showUploadSheet = true },
          onDeleteUserVideo = { item ->
            snapshot = store.deleteUserVideo(item.id)
            statusMessage = "Короткое видео удалено"
          },
          modifier = Modifier.weight(1f),
        )
      }

      VideoHubSubTab.FAVORITES -> {
        FavoritesVideosFeed(
          videos = favoriteVideos,
          snapshot = snapshot,
          onPlayVideo = { activeFullScreenVideo = it },
          onToggleLike = { snapshot = store.toggleLike(it) },
          onToggleDislike = { snapshot = store.toggleDislike(it) },
          onToggleFavorite = { item ->
            snapshot = store.toggleFavorite(item.id)
            statusMessage = "Убрано из избранного"
          },
          onDeleteUserVideo = { item ->
            snapshot = store.deleteUserVideo(item.id)
            statusMessage = "Видео удалено"
          },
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
    )
  }

  if (showUploadSheet) {
    UploadVideoBottomSheet(
      onDismiss = { showUploadSheet = false },
      onSaveVideo = { title, description, category, kind, copied ->
        snapshot = store.addUserVideo(
          title = title,
          description = description,
          category = category,
          kind = kind,
          localFilePath = copied.file.absolutePath,
          durationSec = copied.durationSec,
        )
        showUploadSheet = false
        activeSubTab = if (kind == NovaVideoKind.SHORT) VideoHubSubTab.SHORTS else VideoHubSubTab.REGULAR
        if (kind == NovaVideoKind.REGULAR) selectedCategory = "Все"
        statusMessage = if (kind == NovaVideoKind.SHORT) {
          "Короткое видео добавлено"
        } else {
          "Видео успешно загружено"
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
}

@Composable
private fun RegularVideosFeed(
  videos: List<NovaVideoItem>,
  snapshot: NovaVideoHubSnapshot,
  selectedCategory: String,
  onSelectCategory: (String) -> Unit,
  onPlayVideo: (NovaVideoItem) -> Unit,
  onToggleLike: (String) -> Unit,
  onToggleDislike: (String) -> Unit,
  onToggleFavorite: (NovaVideoItem) -> Unit,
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
        RegularVideoCard(
          item = item,
          reaction = snapshot.reactionFor(item.id),
          isFavorite = snapshot.isFavorite(item.id),
          likeCount = snapshot.displayLikes(item),
          dislikeCount = snapshot.displayDislikes(item),
          showKindBadge = false,
          onPlay = { onPlayVideo(item) },
          onLike = { onToggleLike(item.id) },
          onDislike = { onToggleDislike(item.id) },
          onFavorite = { onToggleFavorite(item) },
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
  onToggleLike: (String) -> Unit,
  onToggleDislike: (String) -> Unit,
  onToggleFavorite: (NovaVideoItem) -> Unit,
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
        RegularVideoCard(
          item = item,
          reaction = snapshot.reactionFor(item.id),
          isFavorite = snapshot.isFavorite(item.id),
          likeCount = snapshot.displayLikes(item),
          dislikeCount = snapshot.displayDislikes(item),
          showKindBadge = true,
          onPlay = { onPlayVideo(item) },
          onLike = { onToggleLike(item.id) },
          onDislike = { onToggleDislike(item.id) },
          onFavorite = { onToggleFavorite(item) },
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
  reaction: NovaVideoReaction,
  isFavorite: Boolean,
  likeCount: Int,
  dislikeCount: Int,
  showKindBadge: Boolean,
  onPlay: () -> Unit,
  onLike: () -> Unit,
  onDislike: () -> Unit,
  onFavorite: () -> Unit,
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
        Text(
          text = item.author,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Medium,
        )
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
  onToggleLike: (String) -> Unit,
  onToggleDislike: (String) -> Unit,
  onToggleFavorite: (NovaVideoItem) -> Unit,
  onOpenFullScreen: (NovaVideoItem) -> Unit,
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
    val isActivePage = pagerState.currentPage == pageIndex
    ShortVideoPage(
      item = item,
      isActivePage = isActivePage,
      isMuted = isMuted,
      reaction = snapshot.reactionFor(item.id),
      isFavorite = snapshot.isFavorite(item.id),
      likeCount = snapshot.displayLikes(item),
      dislikeCount = snapshot.displayDislikes(item),
      onToggleMute = onToggleMute,
      onLike = { onToggleLike(item.id) },
      onDislike = { onToggleDislike(item.id) },
      onFavorite = { onToggleFavorite(item) },
      onOpenFullScreen = { onOpenFullScreen(item) },
      onOpenUpload = onOpenUpload,
      onDelete = if (item.isUserUploaded) ({ onDeleteUserVideo(item) }) else null,
    )
  }
}

@Composable
private fun ShortVideoPage(
  item: NovaVideoItem,
  isActivePage: Boolean,
  isMuted: Boolean,
  reaction: NovaVideoReaction,
  isFavorite: Boolean,
  likeCount: Int,
  dislikeCount: Int,
  onToggleMute: () -> Unit,
  onLike: () -> Unit,
  onDislike: () -> Unit,
  onFavorite: () -> Unit,
  onOpenFullScreen: () -> Unit,
  onOpenUpload: () -> Unit,
  onDelete: (() -> Unit)?,
) {
  val startColor = remember(item.accentStartArgb) { Color(item.accentStartArgb) }
  val endColor = remember(item.accentEndArgb) { Color(item.accentEndArgb) }

  var retryKey by remember(item.id) { mutableIntStateOf(0) }
  var isUserPaused by remember(item.id, isActivePage) { mutableStateOf(false) }
  var isPrepared by remember(item.id, isActivePage, retryKey) { mutableStateOf(false) }
  var playerError by remember(item.id, isActivePage, retryKey) { mutableStateOf(false) }
  var progressFraction by remember(item.id, isActivePage, retryKey) { mutableFloatStateOf(0f) }
  var mediaPlayer by remember(item.id, isActivePage, retryKey) { mutableStateOf<MediaPlayer?>(null) }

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

  DisposableEffect(item.id, isActivePage, retryKey) {
    onDispose {
      runCatching {
        mediaPlayer?.stop()
        mediaPlayer?.release()
      }
      mediaPlayer = null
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
                runCatching {
                  val mp = MediaPlayer().apply {
                    setDataSource(item.mediaUrlOrPath)
                    setSurface(Surface(st))
                    isLooping = true
                    setOnPreparedListener { prepared ->
                      applyCenterCropMatrix(tv, prepared.videoWidth, prepared.videoHeight)
                      isPrepared = true
                      val v = if (isMuted) 0f else 1f
                      prepared.setVolume(v, v)
                      if (isActivePage && !isUserPaused) prepared.start()
                    }
                    setOnErrorListener { _, _, _ ->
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
                runCatching {
                  mediaPlayer?.stop()
                  mediaPlayer?.release()
                }
                mediaPlayer = null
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
    if (isActivePage && !isPrepared && !playerError) {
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

    // Bottom-left metadata overlay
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
          color = Color.White.copy(alpha = 0.22f),
          shape = RoundedCornerShape(10.dp),
        ) {
          Text(
            text = if (item.isUserUploaded) "Моё короткое" else "Короткое",
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        Text(
          text = item.author,
          color = Color.White.copy(alpha = 0.9f),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UploadVideoBottomSheet(
  onDismiss: () -> Unit,
  onSaveVideo: (
    title: String,
    description: String,
    category: String,
    kind: NovaVideoKind,
    copied: CopiedVideoResult,
  ) -> Unit,
  copyVideoFile: suspend (Uri) -> CopiedVideoResult?,
  discardUnusedFile: (File) -> Unit,
) {
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var title by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf("Мои") }
  var selectedKind by remember { mutableStateOf(NovaVideoKind.REGULAR) }
  var isCopying by remember { mutableStateOf(false) }
  var copiedResult by remember { mutableStateOf<CopiedVideoResult?>(null) }
  var errorText by remember { mutableStateOf<String?>(null) }

  val pickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      errorText = null
      isCopying = true
      scope.launch {
        val prev = copiedResult
        val result = copyVideoFile(uri)
        isCopying = false
        if (result != null) {
          if (prev != null) discardUnusedFile(prev.file)
          copiedResult = result
          if (title.isBlank()) {
            title = if (selectedKind == NovaVideoKind.SHORT) "Моё короткое видео" else "Моё видео"
          }
        } else {
          errorText = "Не удалось скопировать выбранное видео."
        }
      }
    }
  }

  val dismissWithCleanup: () -> Unit = {
    copiedResult?.let { discardUnusedFile(it.file) }
    onDismiss()
  }

  ModalBottomSheet(
    onDismissRequest = dismissWithCleanup,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .imePadding()
        .navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 10.dp)
        .testTag("video_upload_sheet"),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Загрузить видео",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Видео сохранится на устройстве и появится в ленте.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = dismissWithCleanup,
          modifier = Modifier.size(48.dp),
        ) {
          Icon(Icons.Filled.Close, contentDescription = "Закрыть")
        }
      }

      // Zero-permission Photo Picker button
      Surface(
        color = if (copiedResult != null) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
          1.dp,
          if (copiedResult != null) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outlineVariant,
        ),
        onClick = {
          pickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
          )
        },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("upload_pick_video_button"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.padding(16.dp),
        ) {
          if (isCopying) {
            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
          } else {
            Icon(
              imageVector = if (copiedResult != null) Icons.Filled.Movie else Icons.Filled.UploadFile,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(28.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = when {
                isCopying -> "Подготовка видео..."
                copiedResult != null -> "Видео выбрано (${formatVideoDurationSec(copiedResult?.durationSec ?: 0)})"
                else -> "Выбрать видео из галереи"
              },
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = if (copiedResult != null) "Нажмите, чтобы заменить файл" else "MP4, MOV, WebM • без лишних разрешений",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (errorText != null) {
        Text(
          text = errorText.orEmpty(),
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.bodySmall,
        )
      }

      // Format selector: Обычное видео / Короткое (Shorts)
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Формат",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = selectedKind == NovaVideoKind.REGULAR,
            onClick = { selectedKind = NovaVideoKind.REGULAR },
            label = { Text("Обычное видео") },
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("upload_kind_regular"),
          )
          FilterChip(
            selected = selectedKind == NovaVideoKind.SHORT,
            onClick = { selectedKind = NovaVideoKind.SHORT },
            label = { Text("Короткое (Shorts)") },
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("upload_kind_short"),
          )
        }
      }

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Название видео") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("upload_video_title_input"),
      )

      OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text("Описание (необязательно)") },
        minLines = 2,
        maxLines = 4,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("upload_video_desc_input"),
      )

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Категория",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          VIDEO_HUB_CATEGORIES.filter { it != "Все" }.forEach { category ->
            FilterChip(
              selected = selectedCategory == category,
              onClick = { selectedCategory = category },
              label = { Text(category) },
              modifier = Modifier.height(48.dp),
            )
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 6.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = dismissWithCleanup,
          modifier = Modifier
            .weight(1f)
            .height(50.dp),
        ) {
          Text("Отмена")
        }
        Button(
          onClick = {
            val result = copiedResult
            if (result == null) {
              errorText = "Сначала выберите видео из галереи."
            } else {
              onSaveVideo(title, description, selectedCategory, selectedKind, result)
            }
          },
          enabled = !isCopying,
          modifier = Modifier
            .weight(1.4f)
            .height(50.dp)
            .testTag("upload_video_save_button"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Опубликовать")
        }
      }
    }
  }
}
