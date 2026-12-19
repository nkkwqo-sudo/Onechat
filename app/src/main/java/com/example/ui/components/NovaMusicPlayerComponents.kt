package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.audio.NovaMusicPlayerManager
import com.example.data.model.ChatRoom
import com.example.data.model.MusicEqPreset
import com.example.data.model.MusicPlaylist
import com.example.data.model.MusicRepeatMode
import com.example.data.model.MusicTrackSource
import com.example.data.model.NovaMusicPlayerState
import com.example.data.model.NovaMusicTrack
import com.example.performance.LocalNovaPerf
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaMotion
import com.example.ui.theme.bubbleTapSpring
import com.example.ui.theme.discordPressScale
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

enum class MusicLibraryTab(val labelRu: String) {
  PLAYER("Плеер"),
  MY_MUSIC("Моя музыка"),
  CHAT_AUDIO("Из чатов"),
  FAVORITES("Избранное"),
  PLAYLISTS("Плейлисты"),
}

@Composable
fun TelegramMusicMiniBar(
  playerState: NovaMusicPlayerState,
  onExpand: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  onCycleSpeed: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val active = playerState.activeTrack ?: return
  val accentColor by animateColorAsState(
    targetValue = Color(active.coverColorSeed),
    animationSpec = tween(durationMillis = 360),
    label = "mini_bar_accent",
  )
  val smoothProgress by animateFloatAsState(
    targetValue = playerState.progressFraction,
    animationSpec = tween(durationMillis = 90, easing = LinearEasing),
    label = "mini_bar_progress",
  )
  val barInteraction = remember { MutableInteractionSource() }
  val prevInteraction = remember { MutableInteractionSource() }
  val playInteraction = remember { MutableInteractionSource() }
  val nextInteraction = remember { MutableInteractionSource() }
  val speedInteraction = remember { MutableInteractionSource() }
  val closeInteraction = remember { MutableInteractionSource() }

  val pulseTransition = rememberInfiniteTransition(label = "mini_bar_disc")
  val discScale by pulseTransition.animateFloat(
    initialValue = 0.94f,
    targetValue = if (playerState.isPlaying) 1.07f else 0.96f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 850, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "mini_bar_disc_scale",
  )

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape = RoundedCornerShape(14.dp),
    tonalElevation = 4.dp,
    shadowElevation = 4.dp,
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
    modifier = modifier
      .fillMaxWidth()
      .discordPressScale(barInteraction, pressedScale = 0.985f)
      .clip(RoundedCornerShape(14.dp))
      .clickable(
        interactionSource = barInteraction,
        indication = androidx.compose.material3.ripple(),
        onClick = onExpand,
      )
      .testTag("telegram_music_mini_bar"),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onExpand)
            .testTag("mini_music_expand_area"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .graphicsLayer {
                scaleX = discScale
                scaleY = discScale
              }
              .clip(CircleShape)
              .background(
                Brush.linearGradient(
                  listOf(accentColor, accentColor.copy(alpha = 0.6f)),
                ),
              ),
            contentAlignment = Alignment.Center,
          ) {
            AnimatedContent(
              targetState = playerState.isPlaying,
              transitionSpec = {
                (scaleIn(initialScale = 0.65f) + fadeIn(tween(140))) togetherWith
                  (scaleOut(targetScale = 0.65f) + fadeOut(tween(100)))
              },
              label = "mini_bar_icon_morph",
            ) { playing ->
              Icon(
                imageVector = if (playing) Icons.Filled.GraphicEq else Icons.Filled.MusicNote,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
            }
          }

          AnimatedContent(
            targetState = active,
            contentKey = { it.id },
            transitionSpec = {
              (slideInHorizontally(initialOffsetX = { it / 6 }) + fadeIn(tween(180))) togetherWith
                (slideOutHorizontally(targetOffsetX = { -it / 6 }) + fadeOut(tween(120)))
            },
            label = "mini_bar_track_info",
            modifier = Modifier.weight(1f),
          ) { curTrack ->
            Column {
              Text(
                text = curTrack.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = curTrack.artist,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          MusicVisualizerBars(
            isPlaying = playerState.isPlaying,
            accentColor = accentColor,
            barCount = 4,
            maxHeight = 18.dp,
          )
        }

        IconButton(
          onClick = onPrevious,
          interactionSource = prevInteraction,
          modifier = Modifier
            .discordPressScale(prevInteraction, pressedScale = 0.85f)
            .testTag("mini_music_prev"),
        ) {
          Icon(
            imageVector = Icons.Filled.SkipPrevious,
            contentDescription = "Предыдущий трек",
            modifier = Modifier.size(20.dp),
          )
        }

        IconButton(
          onClick = onTogglePlayPause,
          interactionSource = playInteraction,
          modifier = Modifier
            .discordPressScale(playInteraction, pressedScale = 0.85f)
            .testTag("mini_music_play_pause"),
        ) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
          ) {
            AnimatedContent(
              targetState = Pair(playerState.isLoading, playerState.isPlaying),
              transitionSpec = {
                (scaleIn(initialScale = 0.55f, animationSpec = NovaMotion.discordPopSpring()) + fadeIn(tween(140))) togetherWith
                  (scaleOut(targetScale = 0.55f) + fadeOut(tween(100)))
              },
              label = "mini_play_pause_morph",
            ) { (loading, playing) ->
              if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
              } else {
                Icon(
                  imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                  contentDescription = if (playing) "Пауза" else "Воспроизвести",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }
        }

        IconButton(
          onClick = onNext,
          interactionSource = nextInteraction,
          modifier = Modifier
            .discordPressScale(nextInteraction, pressedScale = 0.85f)
            .testTag("mini_music_next"),
        ) {
          Icon(
            imageVector = Icons.Filled.SkipNext,
            contentDescription = "Следующий трек",
            modifier = Modifier.size(20.dp),
          )
        }

        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(50),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .discordPressScale(speedInteraction, pressedScale = 0.90f)
            .clip(RoundedCornerShape(50))
            .clickable(
              interactionSource = speedInteraction,
              indication = androidx.compose.material3.ripple(),
              onClick = onCycleSpeed,
            )
            .testTag("mini_music_speed_button"),
        ) {
          Text(
            text = NovaMusicPlayerManager.formatSpeedLabel(playerState.playbackSpeed),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
          )
        }

        IconButton(
          onClick = onClose,
          interactionSource = closeInteraction,
          modifier = Modifier
            .discordPressScale(closeInteraction, pressedScale = 0.85f)
            .testTag("mini_music_close_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Остановить и закрыть плеер",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      LinearProgressIndicator(
        progress = { smoothProgress },
        color = accentColor,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
          .fillMaxWidth()
          .height(2.5.dp),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NovaMusicPlayerScreen(
  playerState: NovaMusicPlayerState,
  localTracks: List<NovaMusicTrack>,
  playlists: List<MusicPlaylist>,
  favoriteTrackIds: Set<String>,
  onPlayTrack: (NovaMusicTrack, List<NovaMusicTrack>) -> Unit,
  onTogglePlayPause: () -> Unit,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  onSeekFraction: (Float) -> Unit,
  onSeekByMs: (Long) -> Unit = {},
  onCycleSpeed: () -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onToggleFavorite: (String) -> Unit,
  onImportAudioFiles: () -> Unit,
  onRemoveLocalTrack: (String) -> Unit,
  onCreatePlaylist: (String, List<String>) -> Unit,
  onToggleTrackInPlaylist: (String, String) -> Unit,
  onDeletePlaylist: (String) -> Unit,
  onResolveCoverArt: (NovaMusicTrack) -> Bitmap? = { null },
  onSelectEqPreset: (MusicEqPreset) -> Unit = {},
  onSetSleepTimerMinutes: (Int?) -> Unit = {},
  onToggleStopAfterTrack: () -> Unit = {},
  onStopPlayback: (() -> Unit)? = null,
  isDarkTheme: Boolean = false,
  onToggleDarkTheme: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val topIconScale by animateFloatAsState(
    targetValue = if (playerState.isPlaying) 1.08f else 1.0f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
    label = "player_top_icon_scale",
  )

  Scaffold(
    modifier = modifier,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface,
        ),
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(36.dp)
                .graphicsLayer {
                  scaleX = topIconScale
                  scaleY = topIconScale
                }
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = if (playerState.isPlaying) Icons.Filled.GraphicEq else Icons.Filled.LibraryMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
            }
            Column {
              Text(
                text = "Плеер",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              val subtitle = if (playerState.activeTrack != null) {
                if (playerState.isPlaying) "Играет • ${playerState.activeTrack.title}" else "Пауза • ${playerState.activeTrack.title}"
              } else {
                "Треков: ${localTracks.size} • Плейлистов: ${playlists.size}"
              }
              AnimatedContent(
                targetState = subtitle,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "player_top_subtitle",
              ) { labelText ->
                Text(
                  text = labelText,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        },
        actions = {
          if (onToggleDarkTheme != null) {
            val themeInteraction = remember { MutableInteractionSource() }
            IconButton(
              onClick = onToggleDarkTheme,
              interactionSource = themeInteraction,
              modifier = Modifier
                .discordPressScale(themeInteraction, pressedScale = 0.86f)
                .testTag("player_toggle_theme_button"),
            ) {
              Icon(
                imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                contentDescription = if (isDarkTheme) "Светлая тема" else "Тёмная тема",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          val importInteraction = remember { MutableInteractionSource() }
          FilledTonalButton(
            onClick = onImportAudioFiles,
            interactionSource = importInteraction,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier
              .padding(end = 8.dp)
              .height(40.dp)
              .discordPressScale(importInteraction, pressedScale = 0.94f)
              .testTag("music_screen_import_button"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Добавить", style = MaterialTheme.typography.labelMedium)
          }
        },
      )
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .imePadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      val isCompactHeight = maxHeight < 520.dp
      NovaMusicPlayerBody(
        playerState = playerState,
        localTracks = localTracks,
        chatAudioTracks = emptyList(),
        playlists = playlists,
        favoriteTrackIds = favoriteTrackIds,
        onPlayTrack = onPlayTrack,
        onTogglePlayPause = onTogglePlayPause,
        onPrevious = onPrevious,
        onNext = onNext,
        onSeekFraction = onSeekFraction,
        onSeekByMs = onSeekByMs,
        onCycleSpeed = onCycleSpeed,
        onToggleShuffle = onToggleShuffle,
        onCycleRepeat = onCycleRepeat,
        onToggleFavorite = onToggleFavorite,
        onImportAudioFiles = onImportAudioFiles,
        onRemoveLocalTrack = onRemoveLocalTrack,
        onCreatePlaylist = onCreatePlaylist,
        onToggleTrackInPlaylist = onToggleTrackInPlaylist,
        onDeletePlaylist = onDeletePlaylist,
        onResolveCoverArt = onResolveCoverArt,
        availableChats = emptyList(),
        onSelectEqPreset = onSelectEqPreset,
        onSetSleepTimerMinutes = onSetSleepTimerMinutes,
        onToggleStopAfterTrack = onToggleStopAfterTrack,
        onStopPlayback = onStopPlayback,
        onShareTrackToChat = null,
        showChatFeatures = false,
        showSheetHeader = false,
        isCompactHeight = isCompactHeight,
        modifier = Modifier
          .widthIn(max = 760.dp)
          .fillMaxSize()
          .padding(horizontal = 16.dp, vertical = 6.dp),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NovaMusicPlayerSheet(
  playerState: NovaMusicPlayerState,
  localTracks: List<NovaMusicTrack>,
  chatAudioTracks: List<NovaMusicTrack>,
  playlists: List<MusicPlaylist>,
  favoriteTrackIds: Set<String>,
  onPlayTrack: (NovaMusicTrack, List<NovaMusicTrack>) -> Unit,
  onTogglePlayPause: () -> Unit,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  onSeekFraction: (Float) -> Unit,
  onSeekByMs: (Long) -> Unit = {},
  onCycleSpeed: () -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onToggleFavorite: (String) -> Unit,
  onImportAudioFiles: () -> Unit,
  onRemoveLocalTrack: (String) -> Unit,
  onCreatePlaylist: (String, List<String>) -> Unit,
  onToggleTrackInPlaylist: (String, String) -> Unit,
  onDeletePlaylist: (String) -> Unit,
  onResolveCoverArt: (NovaMusicTrack) -> Bitmap? = { null },
  availableChats: List<ChatRoom> = emptyList(),
  onSelectEqPreset: (MusicEqPreset) -> Unit = {},
  onSetSleepTimerMinutes: (Int?) -> Unit = {},
  onToggleStopAfterTrack: () -> Unit = {},
  onShareTrackToChat: ((NovaMusicTrack, ChatRoom) -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("vk_music_player_sheet"),
  ) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxWidth()
        .imePadding()
        .navigationBarsPadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      val isCompactHeight = maxHeight < 520.dp
      val sheetMaxHeight = (maxHeight * 0.92f).coerceAtLeast(280.dp).coerceAtMost(720.dp)
      val sheetMinHeight = if (isCompactHeight) 260.dp else 400.dp

      NovaMusicPlayerBody(
        playerState = playerState,
        localTracks = localTracks,
        chatAudioTracks = chatAudioTracks,
        playlists = playlists,
        favoriteTrackIds = favoriteTrackIds,
        onPlayTrack = onPlayTrack,
        onTogglePlayPause = onTogglePlayPause,
        onPrevious = onPrevious,
        onNext = onNext,
        onSeekFraction = onSeekFraction,
        onSeekByMs = onSeekByMs,
        onCycleSpeed = onCycleSpeed,
        onToggleShuffle = onToggleShuffle,
        onCycleRepeat = onCycleRepeat,
        onToggleFavorite = onToggleFavorite,
        onImportAudioFiles = onImportAudioFiles,
        onRemoveLocalTrack = onRemoveLocalTrack,
        onCreatePlaylist = onCreatePlaylist,
        onToggleTrackInPlaylist = onToggleTrackInPlaylist,
        onDeletePlaylist = onDeletePlaylist,
        onResolveCoverArt = onResolveCoverArt,
        availableChats = availableChats,
        onSelectEqPreset = onSelectEqPreset,
        onSetSleepTimerMinutes = onSetSleepTimerMinutes,
        onToggleStopAfterTrack = onToggleStopAfterTrack,
        onShareTrackToChat = onShareTrackToChat,
        showChatFeatures = true,
        showSheetHeader = true,
        isCompactHeight = isCompactHeight,
        modifier = Modifier
          .widthIn(max = 720.dp)
          .fillMaxWidth()
          .heightIn(min = sheetMinHeight.coerceAtMost(sheetMaxHeight), max = sheetMaxHeight)
          .padding(horizontal = 16.dp),
      )
    }
  }
}

@Composable
private fun NovaMusicPlayerBody(
  playerState: NovaMusicPlayerState,
  localTracks: List<NovaMusicTrack>,
  chatAudioTracks: List<NovaMusicTrack>,
  playlists: List<MusicPlaylist>,
  favoriteTrackIds: Set<String>,
  onPlayTrack: (NovaMusicTrack, List<NovaMusicTrack>) -> Unit,
  onTogglePlayPause: () -> Unit,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  onSeekFraction: (Float) -> Unit,
  onSeekByMs: (Long) -> Unit = {},
  onCycleSpeed: () -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onToggleFavorite: (String) -> Unit,
  onImportAudioFiles: () -> Unit,
  onRemoveLocalTrack: (String) -> Unit,
  onCreatePlaylist: (String, List<String>) -> Unit,
  onToggleTrackInPlaylist: (String, String) -> Unit,
  onDeletePlaylist: (String) -> Unit,
  onResolveCoverArt: (NovaMusicTrack) -> Bitmap? = { null },
  availableChats: List<ChatRoom> = emptyList(),
  onSelectEqPreset: (MusicEqPreset) -> Unit = {},
  onSetSleepTimerMinutes: (Int?) -> Unit = {},
  onToggleStopAfterTrack: () -> Unit = {},
  onStopPlayback: (() -> Unit)? = null,
  onShareTrackToChat: ((NovaMusicTrack, ChatRoom) -> Unit)? = null,
  showChatFeatures: Boolean = true,
  showSheetHeader: Boolean = true,
  isCompactHeight: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val perf = LocalNovaPerf.current
  var selectedTab by remember {
    mutableStateOf(
      if (playerState.activeTrack != null) MusicLibraryTab.PLAYER else MusicLibraryTab.MY_MUSIC,
    )
  }
  LaunchedEffect(playerState.activeTrack != null) {
    if (playerState.activeTrack != null) {
      selectedTab = MusicLibraryTab.PLAYER
    }
  }
  var searchQuery by remember { mutableStateOf("") }
  var showCreatePlaylistDialog by remember { mutableStateOf(false) }
  var newPlaylistName by remember { mutableStateOf("") }
  var playlistPickerTargetTrack by remember { mutableStateOf<NovaMusicTrack?>(null) }
  var sharePickerTargetTrack by remember { mutableStateOf<NovaMusicTrack?>(null) }
  var expandedPlaylistId by remember { mutableStateOf<String?>(null) }

  val allTracksById = remember(localTracks, chatAudioTracks, playerState.queue) {
    (localTracks + chatAudioTracks + playerState.queue).associateBy { it.id }
  }
  val favoriteTracks = remember(localTracks, chatAudioTracks, favoriteTrackIds) {
    (localTracks + chatAudioTracks).distinctBy { it.id }.filter { it.id in favoriteTrackIds }
  }
  val cleanSearch = searchQuery.trim().lowercase()
  val visibleTabs = remember(showChatFeatures) {
    if (showChatFeatures) MusicLibraryTab.entries
    else MusicLibraryTab.entries.filter { it != MusicLibraryTab.CHAT_AUDIO }
  }

  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 10.dp),
  ) {
    if (showSheetHeader) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.LibraryMusic,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          Column {
            Text(
              text = "Музыка Notechat",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Локальный плеер, плейлисты и эквалайзер",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        FilledTonalButton(
          onClick = onImportAudioFiles,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.height(40.dp).testTag("music_import_audio_button"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Добавить", style = MaterialTheme.typography.labelMedium)
        }
      }
    }

    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      items(visibleTabs, key = { it.name }) { tab ->
        val badge = when (tab) {
          MusicLibraryTab.MY_MUSIC -> if (localTracks.isNotEmpty()) " (${localTracks.size})" else ""
          MusicLibraryTab.CHAT_AUDIO -> if (chatAudioTracks.isNotEmpty()) " (${chatAudioTracks.size})" else ""
          MusicLibraryTab.FAVORITES -> if (favoriteTracks.isNotEmpty()) " (${favoriteTracks.size})" else ""
          MusicLibraryTab.PLAYLISTS -> if (playlists.isNotEmpty()) " (${playlists.size})" else ""
          MusicLibraryTab.PLAYER -> ""
        }
        FilterChip(
          selected = selectedTab == tab,
          onClick = { selectedTab = tab },
          label = { Text("${tab.labelRu}$badge") },
          modifier = Modifier.testTag("music_tab_${tab.name}"),
        )
      }
    }

    AnimatedContent(
      targetState = selectedTab,
      transitionSpec = {
        NovaMotion.tabTransition(
          forward = targetState.ordinal >= initialState.ordinal,
          perf = perf,
        )
      },
      label = "music_library_tab_transition",
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
    ) { tab ->
      when (tab) {
        MusicLibraryTab.PLAYER -> {
          val active = playerState.activeTrack
          AnimatedContent(
            targetState = active != null,
            transitionSpec = {
              if (!perf.enablePulseAnimations) {
                fadeIn(tween(140)) togetherWith fadeOut(tween(110))
              } else {
                (fadeIn(tween(240, easing = NovaMotion.EmphasizedDecelerate)) +
                  scaleIn(initialScale = 0.93f, animationSpec = NovaMotion.discordPopSpring())) togetherWith
                  (fadeOut(tween(170, easing = NovaMotion.EmphasizedAccelerate)) +
                    scaleOut(targetScale = 0.90f, animationSpec = tween(170)))
              }
            },
            label = "music_player_empty_or_active",
            modifier = Modifier.fillMaxSize(),
          ) { hasActive ->
            if (!hasActive || active == null) {
              val idlePulse = rememberInfiniteTransition(label = "empty_music_float")
              val noteFloatOffset by idlePulse.animateFloat(
                initialValue = -4f,
                targetValue = 4f,
                animationSpec = infiniteRepeatable(
                  animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
                  repeatMode = RepeatMode.Reverse,
                ),
                label = "empty_note_float_y",
              )
              val importBtnInteraction = remember { MutableInteractionSource() }
              val libraryBtnInteraction = remember { MutableInteractionSource() }
              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
              ) {
                Icon(
                  imageVector = Icons.Filled.MusicNote,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier
                    .size(58.dp)
                    .graphicsLayer {
                      translationY = if (perf.enablePulseAnimations) noteFloatOffset else 0f
                    },
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = "Сейчас ничего не играет",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = if (showChatFeatures) {
                    "Выберите аудиофайл из чатов или добавьте треки с устройства"
                  } else {
                    "Добавьте аудиофайлы с устройства (MP3, M4A, FLAC, WAV) или откройте медиатеку"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Button(
                    onClick = onImportAudioFiles,
                    interactionSource = importBtnInteraction,
                    modifier = Modifier
                      .height(48.dp)
                      .discordPressScale(importBtnInteraction, pressedScale = 0.94f)
                      .testTag("music_empty_import_button"),
                  ) {
                    Text("Выбрать треки")
                  }
                  OutlinedButton(
                    onClick = { selectedTab = MusicLibraryTab.MY_MUSIC },
                    interactionSource = libraryBtnInteraction,
                    modifier = Modifier
                      .height(48.dp)
                      .discordPressScale(libraryBtnInteraction, pressedScale = 0.94f)
                      .testTag("music_empty_library_button"),
                  ) {
                    Text("Медиатека")
                  }
                }
              }
            } else {
              val isFavorite = active.id in favoriteTrackIds
              var sliderDragging by remember(active.id) { mutableStateOf(false) }
              var sliderDraftValue by remember(active.id) { mutableFloatStateOf(0f) }
              val smoothProgress by animateFloatAsState(
                targetValue = playerState.progressFraction,
                animationSpec = tween(durationMillis = 90, easing = LinearEasing),
                label = "music_slider_smooth_progress",
              )
              val sliderValue = if (sliderDragging) sliderDraftValue else smoothProgress

              val seedAccent by animateColorAsState(
                targetValue = Color(active.coverColorSeed),
                animationSpec = tween(durationMillis = 420),
                label = "music_seed_accent",
              )
              val discAngle = remember(active.id) { Animatable(0f) }
              var wasDiscSpinning by remember(active.id) { mutableStateOf(false) }
              LaunchedEffect(playerState.isPlaying, active.id, perf.enablePulseAnimations) {
                if (!perf.enablePulseAnimations) return@LaunchedEffect
                if (playerState.isPlaying) {
                  wasDiscSpinning = true
                  var lastFrameMs = 0L
                  while (isActive) {
                    val frameMs = withInfiniteAnimationFrameMillis { it }
                    if (lastFrameMs != 0L) {
                      val dtSec = ((frameMs - lastFrameMs).coerceIn(0L, 64L)) / 1000f
                      val next = (discAngle.value + 28f * dtSec) % 36000f
                      discAngle.snapTo(next)
                    }
                    lastFrameMs = frameMs
                  }
                } else if (wasDiscSpinning) {
                  wasDiscSpinning = false
                  discAngle.animateTo(
                    targetValue = discAngle.value + 16f,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                  )
                }
              }

              val haloTransition = rememberInfiniteTransition(label = "music_halo_pulse")
              val rawHaloPulse by haloTransition.animateFloat(
                initialValue = 0.96f,
                targetValue = 1.06f,
                animationSpec = infiniteRepeatable(
                  animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                  repeatMode = RepeatMode.Reverse,
                ),
                label = "music_halo_pulse_val",
              )
              val haloScale by animateFloatAsState(
                targetValue = if (playerState.isPlaying && perf.enablePulseAnimations) rawHaloPulse else 0.96f,
                animationSpec = tween(durationMillis = 260),
                label = "music_halo_scale_smooth",
              )
              val haloAlpha by animateFloatAsState(
                targetValue = if (playerState.isPlaying) 0.58f else 0.18f,
                animationSpec = tween(durationMillis = 360),
                label = "music_halo_alpha",
              )
              val coverLiftScale by animateFloatAsState(
                targetValue = if (playerState.isPlaying) 1f else 0.91f,
                animationSpec = spring(
                  dampingRatio = Spring.DampingRatioMediumBouncy,
                  stiffness = Spring.StiffnessLow,
                ),
                label = "music_cover_lift",
              )
              val favoriteBounce by animateFloatAsState(
                targetValue = if (isFavorite) 1.14f else 1.0f,
                animationSpec = NovaMotion.overshootPopSpring(),
                label = "music_favorite_bounce",
              )

              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                AnimatedContent(
                  targetState = active,
                  contentKey = { it.id },
                  transitionSpec = {
                    if (!perf.enablePulseAnimations) {
                      fadeIn(tween(130)) togetherWith fadeOut(tween(100))
                    } else {
                      (slideInHorizontally(
                        initialOffsetX = { it / 7 },
                        animationSpec = NovaMotion.screenOffsetSpring(),
                      ) + fadeIn(tween(220, easing = NovaMotion.EmphasizedDecelerate)) +
                        scaleIn(initialScale = 0.94f, animationSpec = NovaMotion.discordPopSpring())) togetherWith
                        (slideOutHorizontally(
                          targetOffsetX = { -it / 9 },
                          animationSpec = tween(160, easing = NovaMotion.EmphasizedAccelerate),
                        ) + fadeOut(tween(140)))
                    }
                  },
                  label = "music_active_track_switch",
                  modifier = Modifier.fillMaxWidth(),
                ) { currentTrack ->
                  val currentIsFav = currentTrack.id in favoriteTrackIds
                  val likeInteraction = remember(currentTrack.id) { MutableInteractionSource() }
                  val addPlaylistInteraction = remember(currentTrack.id) { MutableInteractionSource() }
                  val shareInteraction = remember(currentTrack.id) { MutableInteractionSource() }

                  if (isCompactHeight) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                      Box(
                        modifier = Modifier
                          .size(104.dp)
                          .graphicsLayer {
                            scaleX = coverLiftScale
                            scaleY = coverLiftScale
                          },
                        contentAlignment = Alignment.Center,
                      ) {
                        Box(
                          modifier = Modifier
                            .size(100.dp)
                            .graphicsLayer {
                              scaleX = haloScale
                              scaleY = haloScale
                              rotationZ = discAngle.value
                            }
                            .clip(CircleShape)
                            .background(
                              Brush.sweepGradient(
                                listOf(
                                  seedAccent.copy(alpha = haloAlpha),
                                  NovaCyan.copy(alpha = haloAlpha * 0.78f),
                                  seedAccent.copy(alpha = haloAlpha),
                                ),
                              ),
                            )
                            .border(
                              width = 1.5.dp,
                              color = seedAccent.copy(alpha = (haloAlpha + 0.15f).coerceAtMost(0.85f)),
                              shape = CircleShape,
                            ),
                        )
                        Box(
                          modifier = Modifier
                            .graphicsLayer {
                              rotationZ = discAngle.value * 0.35f
                            }
                            .clip(CircleShape)
                            .border(1.5.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                        ) {
                          MusicTrackCoverArtwork(
                            track = currentTrack,
                            size = 86.dp,
                            cornerRadius = 43.dp,
                            onResolveCoverArt = onResolveCoverArt,
                          )
                        }
                      }
                      Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Text(
                          text = currentTrack.title,
                          style = MaterialTheme.typography.titleMedium,
                          fontWeight = FontWeight.Bold,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text = "${currentTrack.artist} • ${if (currentTrack.source == MusicTrackSource.CHAT_AUDIO) "Из чата" else "Моя музыка"}",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                          MusicVisualizerBars(
                            isPlaying = playerState.isPlaying,
                            accentColor = seedAccent,
                            barCount = 8,
                            maxHeight = 20.dp,
                            modifier = Modifier.testTag("music_player_visualizer"),
                          )
                          Spacer(modifier = Modifier.weight(1f))
                          IconButton(
                            onClick = { onToggleFavorite(currentTrack.id) },
                            interactionSource = likeInteraction,
                            modifier = Modifier
                              .discordPressScale(likeInteraction, pressedScale = 0.82f)
                              .testTag("music_like_button"),
                          ) {
                            Icon(
                              imageVector = if (currentIsFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                              contentDescription = if (currentIsFav) "Убрать из избранного" else "В избранное",
                              tint = if (currentIsFav) Color(0xFFEC4899) else MaterialTheme.colorScheme.onSurfaceVariant,
                              modifier = Modifier.graphicsLayer {
                                scaleX = favoriteBounce
                                scaleY = favoriteBounce
                              },
                            )
                          }
                          IconButton(
                            onClick = { playlistPickerTargetTrack = currentTrack },
                            interactionSource = addPlaylistInteraction,
                            modifier = Modifier
                              .discordPressScale(addPlaylistInteraction, pressedScale = 0.85f)
                              .testTag("music_add_to_playlist_button"),
                          ) {
                            Icon(
                              imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                              contentDescription = "Добавить в плейлист",
                            )
                          }
                          if (onShareTrackToChat != null) {
                            IconButton(
                              onClick = { sharePickerTargetTrack = currentTrack },
                              interactionSource = shareInteraction,
                              modifier = Modifier
                                .discordPressScale(shareInteraction, pressedScale = 0.85f)
                                .testTag("music_share_to_chat_button"),
                            ) {
                              Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Поделиться треком в чат",
                              )
                            }
                          }
                        }
                      }
                    }
                  } else {
                    Column(
                      modifier = Modifier.fillMaxWidth(),
                      verticalArrangement = Arrangement.spacedBy(10.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                      var showHeartPop by remember(currentTrack.id) { mutableStateOf(false) }
                      var coverSwipeOffsetX by remember(currentTrack.id) { mutableFloatStateOf(0f) }
                      LaunchedEffect(showHeartPop) {
                        if (showHeartPop) {
                          kotlinx.coroutines.delay(560L)
                          showHeartPop = false
                        }
                      }
                      Box(
                        modifier = Modifier
                          .size(230.dp)
                          .pointerInput(currentTrack.id) {
                            detectTapGestures(
                              onDoubleTap = {
                                onToggleFavorite(currentTrack.id)
                                showHeartPop = true
                              },
                            )
                          }
                          .pointerInput(currentTrack.id) {
                            var accDrag = 0f
                            detectHorizontalDragGestures(
                              onDragStart = { accDrag = 0f },
                              onHorizontalDrag = { _, dragAmount ->
                                accDrag += dragAmount
                                coverSwipeOffsetX = (accDrag * 0.25f).coerceIn(-36f, 36f)
                              },
                              onDragEnd = {
                                if (accDrag <= -72f) {
                                  onNext()
                                } else if (accDrag >= 72f) {
                                  onPrevious()
                                }
                                coverSwipeOffsetX = 0f
                                accDrag = 0f
                              },
                              onDragCancel = {
                                coverSwipeOffsetX = 0f
                                accDrag = 0f
                              },
                            )
                          }
                          .graphicsLayer {
                            scaleX = coverLiftScale
                            scaleY = coverLiftScale
                            translationX = coverSwipeOffsetX
                          },
                        contentAlignment = Alignment.Center,
                      ) {
                        // Subtle radial ambient glow behind artwork
                        Box(
                          modifier = Modifier
                            .size(228.dp)
                            .graphicsLayer {
                              scaleX = haloScale * 1.04f
                              scaleY = haloScale * 1.04f
                            }
                            .clip(CircleShape)
                            .background(
                              Brush.radialGradient(
                                listOf(
                                  seedAccent.copy(alpha = haloAlpha * 0.55f),
                                  NovaCyan.copy(alpha = haloAlpha * 0.20f),
                                  Color.Transparent,
                                ),
                              ),
                            ),
                        )
                        Box(
                          modifier = Modifier
                            .size(204.dp)
                            .graphicsLayer {
                              scaleX = haloScale
                              scaleY = haloScale
                              rotationZ = discAngle.value
                            }
                            .clip(CircleShape)
                            .background(
                              Brush.sweepGradient(
                                listOf(
                                  seedAccent.copy(alpha = haloAlpha),
                                  NovaCyan.copy(alpha = haloAlpha * 0.78f),
                                  seedAccent.copy(alpha = haloAlpha),
                                ),
                              ),
                            )
                            .border(
                              width = 1.5.dp,
                              color = seedAccent.copy(alpha = (haloAlpha + 0.15f).coerceAtMost(0.85f)),
                              shape = CircleShape,
                            ),
                        )
                        Box(
                          modifier = Modifier
                            .graphicsLayer {
                              rotationZ = discAngle.value * 0.35f
                            }
                            .clip(CircleShape)
                            .border(2.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                        ) {
                          MusicTrackCoverArtwork(
                            track = currentTrack,
                            size = 180.dp,
                            cornerRadius = 90.dp,
                            onResolveCoverArt = onResolveCoverArt,
                          )
                        }
                        androidx.compose.animation.AnimatedVisibility(
                          visible = showHeartPop,
                          enter = scaleIn(initialScale = 0.35f, animationSpec = NovaMotion.overshootPopSpring()) + fadeIn(tween(120)),
                          exit = scaleOut(targetScale = 1.25f) + fadeOut(tween(220)),
                        ) {
                          Surface(
                            color = Color.Black.copy(alpha = 0.45f),
                            shape = CircleShape,
                            modifier = Modifier.size(64.dp),
                          ) {
                            Box(contentAlignment = Alignment.Center) {
                              Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = Color(0xFFEC4899),
                                modifier = Modifier.size(36.dp),
                              )
                            }
                          }
                        }
                      }

                      MusicVisualizerBars(
                        isPlaying = playerState.isPlaying,
                        accentColor = seedAccent,
                        barCount = 10,
                        maxHeight = 28.dp,
                        modifier = Modifier.testTag("music_player_visualizer"),
                      )

                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = currentTrack.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          Text(
                            text = "${currentTrack.artist} • ${if (currentTrack.source == MusicTrackSource.CHAT_AUDIO) "Из чата" else "Моя музыка"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                        IconButton(
                          onClick = { onToggleFavorite(currentTrack.id) },
                          interactionSource = likeInteraction,
                          modifier = Modifier
                            .discordPressScale(likeInteraction, pressedScale = 0.82f)
                            .testTag("music_like_button"),
                        ) {
                          Icon(
                            imageVector = if (currentIsFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (currentIsFav) "Убрать из избранного" else "В избранное",
                            tint = if (currentIsFav) Color(0xFFEC4899) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.graphicsLayer {
                              scaleX = favoriteBounce
                              scaleY = favoriteBounce
                            },
                          )
                        }
                        IconButton(
                          onClick = { playlistPickerTargetTrack = currentTrack },
                          interactionSource = addPlaylistInteraction,
                          modifier = Modifier
                            .discordPressScale(addPlaylistInteraction, pressedScale = 0.85f)
                            .testTag("music_add_to_playlist_button"),
                        ) {
                          Icon(
                            imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                            contentDescription = "Добавить в плейлист",
                          )
                        }
                        if (onShareTrackToChat != null) {
                          IconButton(
                            onClick = { sharePickerTargetTrack = currentTrack },
                            interactionSource = shareInteraction,
                            modifier = Modifier
                              .discordPressScale(shareInteraction, pressedScale = 0.85f)
                              .testTag("music_share_to_chat_button"),
                          ) {
                            Icon(
                              imageVector = Icons.Filled.Share,
                              contentDescription = "Поделиться треком в чат",
                            )
                          }
                        }
                      }
                    }
                  }
                }

                AnimatedVisibility(
                  visible = playerState.errorMessage != null,
                  enter = NovaMotion.fluidExpandVertically(perf),
                  exit = NovaMotion.fluidShrinkVertically(perf),
                ) {
                  playerState.errorMessage?.let { err ->
                    Surface(
                      color = MaterialTheme.colorScheme.errorContainer,
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Text(
                        text = err,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp),
                      )
                    }
                  }
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                  Slider(
                    value = sliderValue,
                    onValueChange = {
                      sliderDragging = true
                      sliderDraftValue = it
                    },
                    onValueChangeFinished = {
                      onSeekFraction(sliderDraftValue)
                      sliderDragging = false
                    },
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("music_seek_slider"),
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    val previewPosMs = if (sliderDragging) {
                      (playerState.durationMs * sliderDraftValue).toLong()
                    } else {
                      playerState.currentPositionMs
                    }
                    Text(
                      text = NovaMusicPlayerManager.formatTrackTime(previewPosMs),
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                          .minimumInteractiveComponentSize()
                          .clip(RoundedCornerShape(50))
                          .clickable { onSeekByMs(-15_000L) }
                          .testTag("music_seek_back_15s"),
                      ) {
                        Text(
                          text = "-15с",
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.SemiBold,
                          color = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                      }
                      Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                          .minimumInteractiveComponentSize()
                          .clip(RoundedCornerShape(50))
                          .clickable { onSeekByMs(15_000L) }
                          .testTag("music_seek_forward_15s"),
                      ) {
                        Text(
                          text = "+15с",
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.SemiBold,
                          color = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                      }
                    }
                    Text(
                      text = NovaMusicPlayerManager.formatTrackTime(playerState.durationMs),
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }

                // Main Player Controls with tactile spring press & shape morph
                val shuffleInteraction = remember { MutableInteractionSource() }
                val prevInteraction = remember { MutableInteractionSource() }
                val playPauseInteraction = remember { MutableInteractionSource() }
                val nextInteraction = remember { MutableInteractionSource() }
                val repeatInteraction = remember { MutableInteractionSource() }

                val playCornerRadius by animateDpAsState(
                  targetValue = if (playerState.isPlaying) 20.dp else 32.dp,
                  animationSpec = spring(dampingRatio = 0.65f, stiffness = 520f),
                  label = "music_play_corner_morph",
                )
                val playContainerColor by animateColorAsState(
                  targetValue = if (playerState.isPlaying) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.primaryContainer
                  },
                  animationSpec = tween(durationMillis = 240),
                  label = "music_play_container_color",
                )
                val playContentColor by animateColorAsState(
                  targetValue = if (playerState.isPlaying) {
                    MaterialTheme.colorScheme.onPrimary
                  } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                  },
                  animationSpec = tween(durationMillis = 240),
                  label = "music_play_content_color",
                )
                val shuffleScale by animateFloatAsState(
                  targetValue = if (playerState.shuffleEnabled) 1.12f else 1f,
                  animationSpec = NovaMotion.overshootPopSpring(),
                  label = "music_shuffle_scale",
                )
                val repeatRotation by animateFloatAsState(
                  targetValue = when (playerState.repeatMode) {
                    MusicRepeatMode.OFF -> 0f
                    MusicRepeatMode.ALL -> 180f
                    MusicRepeatMode.ONE -> 360f
                  },
                  animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
                  label = "music_repeat_spin",
                )

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceEvenly,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  IconButton(
                    onClick = onToggleShuffle,
                    interactionSource = shuffleInteraction,
                    modifier = Modifier
                      .discordPressScale(shuffleInteraction, pressedScale = 0.84f)
                      .testTag("music_shuffle_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Shuffle,
                      contentDescription = "Перемешать",
                      tint = if (playerState.shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.graphicsLayer {
                        scaleX = shuffleScale
                        scaleY = shuffleScale
                      },
                    )
                  }

                  IconButton(
                    onClick = onPrevious,
                    interactionSource = prevInteraction,
                    modifier = Modifier
                      .discordPressScale(prevInteraction, pressedScale = 0.82f)
                      .testTag("music_prev_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.SkipPrevious,
                      contentDescription = "Предыдущий",
                      modifier = Modifier.size(30.dp),
                    )
                  }

                  Surface(
                    color = playContainerColor,
                    shape = RoundedCornerShape(playCornerRadius),
                    tonalElevation = 4.dp,
                    shadowElevation = if (playerState.isPlaying) 6.dp else 2.dp,
                    modifier = Modifier
                      .size(64.dp)
                      .discordPressScale(playPauseInteraction, pressedScale = 0.88f)
                      .clip(RoundedCornerShape(playCornerRadius))
                      .clickable(
                        interactionSource = playPauseInteraction,
                        indication = androidx.compose.material3.ripple(),
                        onClick = onTogglePlayPause,
                      )
                      .testTag("music_play_pause_button"),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      AnimatedContent(
                        targetState = Pair(playerState.isLoading, playerState.isPlaying),
                        transitionSpec = {
                          (scaleIn(initialScale = 0.55f, animationSpec = NovaMotion.discordPopSpring()) + fadeIn(tween(150))) togetherWith
                            (scaleOut(targetScale = 0.55f) + fadeOut(tween(100)))
                        },
                        label = "music_play_pause_icon_morph",
                      ) { (loading, playing) ->
                        if (loading) {
                          CircularProgressIndicator(
                            color = playContentColor,
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 2.5.dp,
                          )
                        } else {
                          Icon(
                            imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playing) "Пауза" else "Играть",
                            tint = playContentColor,
                            modifier = Modifier.size(34.dp),
                          )
                        }
                      }
                    }
                  }

                  IconButton(
                    onClick = onNext,
                    interactionSource = nextInteraction,
                    modifier = Modifier
                      .discordPressScale(nextInteraction, pressedScale = 0.82f)
                      .testTag("music_next_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.SkipNext,
                      contentDescription = "Следующий",
                      modifier = Modifier.size(30.dp),
                    )
                  }

                  IconButton(
                    onClick = onCycleRepeat,
                    interactionSource = repeatInteraction,
                    modifier = Modifier
                      .discordPressScale(repeatInteraction, pressedScale = 0.84f)
                      .testTag("music_repeat_button"),
                  ) {
                    val repeatIcon = if (playerState.repeatMode == MusicRepeatMode.ONE) {
                      Icons.Filled.RepeatOne
                    } else {
                      Icons.Filled.Repeat
                    }
                    val repeatTint = if (playerState.repeatMode == MusicRepeatMode.OFF) {
                      MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                      MaterialTheme.colorScheme.primary
                    }
                    Icon(
                      imageVector = repeatIcon,
                      contentDescription = playerState.repeatMode.labelRu,
                      tint = repeatTint,
                      modifier = Modifier.graphicsLayer {
                        rotationZ = repeatRotation
                      },
                    )
                  }
                }

                // Speed, Stop & Queue Row
                val speedInteraction = remember { MutableInteractionSource() }
                val stopInteraction = remember { MutableInteractionSource() }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = "Очередь (${playerState.queue.size}) • ${playerState.repeatMode.labelRu}",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    if (onStopPlayback != null) {
                      FilledTonalButton(
                        onClick = onStopPlayback,
                        interactionSource = stopInteraction,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                          .minimumInteractiveComponentSize()
                          .height(34.dp)
                          .discordPressScale(stopInteraction, pressedScale = 0.90f)
                          .testTag("music_stop_button"),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.Stop,
                          contentDescription = "Остановить воспроизведение",
                          modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Стоп", style = MaterialTheme.typography.labelMedium)
                      }
                    }
                    FilterChip(
                      selected = playerState.playbackSpeed > 1.05f,
                      onClick = onCycleSpeed,
                      interactionSource = speedInteraction,
                      label = { Text("${NovaMusicPlayerManager.formatSpeedLabel(playerState.playbackSpeed)}") },
                      modifier = Modifier
                        .discordPressScale(speedInteraction, pressedScale = 0.93f)
                        .testTag("music_speed_button"),
                    )
                  }
                }

                // Equalizer Presets Row
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Equalizer,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(17.dp),
                    )
                    Text(
                      text = "Эквалайзер: ${playerState.eqPreset.labelRu}",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                  LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("music_eq_presets_row"),
                  ) {
                    items(MusicEqPreset.entries) { preset ->
                      val eqInteraction = remember(preset) { MutableInteractionSource() }
                      FilterChip(
                        selected = playerState.eqPreset == preset,
                        onClick = { onSelectEqPreset(preset) },
                        interactionSource = eqInteraction,
                        label = { Text(preset.labelRu, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                          .discordPressScale(eqInteraction, pressedScale = 0.93f)
                          .testTag("music_eq_chip_${preset.name}"),
                      )
                    }
                  }
                }

                // Sleep Timer Controls
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Bedtime,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp),
                      )
                      Text(
                        text = "Таймер сна",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                    AnimatedVisibility(
                      visible = playerState.sleepTimerRemainingSec != null || playerState.sleepTimerStopAfterTrack,
                      enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.9f),
                      exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.9f),
                    ) {
                      val remSec = playerState.sleepTimerRemainingSec
                      if (remSec != null) {
                        Text(
                          text = "Осталось ${NovaMusicPlayerManager.formatTrackTime(remSec * 1000L)}",
                          style = MaterialTheme.typography.labelSmall,
                          color = NovaCyan,
                          fontWeight = FontWeight.Bold,
                          modifier = Modifier.testTag("music_sleep_timer_countdown"),
                        )
                      } else if (playerState.sleepTimerStopAfterTrack) {
                        Text(
                          text = "Пауза после трека",
                          style = MaterialTheme.typography.labelSmall,
                          color = NovaCyan,
                          fontWeight = FontWeight.Bold,
                        )
                      }
                    }
                  }
                  LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("music_sleep_timer_row"),
                  ) {
                    item {
                      val offInteraction = remember { MutableInteractionSource() }
                      FilterChip(
                        selected = playerState.sleepTimerRemainingSec == null && !playerState.sleepTimerStopAfterTrack,
                        onClick = {
                          onSetSleepTimerMinutes(null)
                          if (playerState.sleepTimerStopAfterTrack) onToggleStopAfterTrack()
                        },
                        interactionSource = offInteraction,
                        label = { Text("Выкл") },
                        modifier = Modifier
                          .discordPressScale(offInteraction, pressedScale = 0.93f)
                          .testTag("music_sleep_chip_off"),
                      )
                    }
                    items(listOf(10, 20, 30)) { mins ->
                      val minInteraction = remember(mins) { MutableInteractionSource() }
                      FilterChip(
                        selected = false,
                        onClick = { onSetSleepTimerMinutes(mins) },
                        interactionSource = minInteraction,
                        label = { Text("$mins мин") },
                        modifier = Modifier
                          .discordPressScale(minInteraction, pressedScale = 0.93f)
                          .testTag("music_sleep_chip_${mins}m"),
                      )
                    }
                    item {
                      val endInteraction = remember { MutableInteractionSource() }
                      FilterChip(
                        selected = playerState.sleepTimerStopAfterTrack,
                        onClick = onToggleStopAfterTrack,
                        interactionSource = endInteraction,
                        label = { Text("До конца трека") },
                        modifier = Modifier
                          .discordPressScale(endInteraction, pressedScale = 0.93f)
                          .testTag("music_sleep_chip_end_track"),
                      )
                    }
                  }
                }

                if (playerState.queue.isNotEmpty()) {
                  Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    playerState.queue.forEachIndexed { idx, qTrack ->
                      val isCurrent = qTrack.id == active.id
                      MusicTrackRowItem(
                        track = qTrack,
                        isActive = isCurrent,
                        isPlaying = isCurrent && playerState.isPlaying,
                        isFavorite = qTrack.id in favoriteTrackIds,
                        onClick = { onPlayTrack(qTrack, playerState.queue) },
                        onToggleFavorite = { onToggleFavorite(qTrack.id) },
                        onAddToPlaylist = { playlistPickerTargetTrack = qTrack },
                        onResolveCoverArt = onResolveCoverArt,
                        testTag = "music_queue_row_$idx",
                      )
                    }
                  }
                }
                Spacer(modifier = Modifier.height(14.dp))
              }
            }
          }
        }

        MusicLibraryTab.MY_MUSIC,
        MusicLibraryTab.CHAT_AUDIO,
        MusicLibraryTab.FAVORITES -> {
          val baseList = when (tab) {
            MusicLibraryTab.MY_MUSIC -> localTracks
            MusicLibraryTab.CHAT_AUDIO -> chatAudioTracks
            MusicLibraryTab.FAVORITES -> favoriteTracks
            else -> emptyList()
          }
          val filteredTracks = remember(baseList, cleanSearch) {
            if (cleanSearch.isEmpty()) baseList
            else baseList.filter {
              it.title.lowercase().contains(cleanSearch) || it.artist.lowercase().contains(cleanSearch)
            }
          }
          val playAllInteraction = remember { MutableInteractionSource() }
          val shuffleAllInteraction = remember { MutableInteractionSource() }

          Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 10.dp),
          ) {
            OutlinedTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              placeholder = { Text("Поиск по трекам и исполнителям") },
              leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
              singleLine = true,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.fillMaxWidth().testTag("music_search_input"),
            )

            if (filteredTracks.isNotEmpty()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FilledTonalButton(
                  onClick = { onPlayTrack(filteredTracks.first(), filteredTracks) },
                  interactionSource = playAllInteraction,
                  modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .discordPressScale(playAllInteraction, pressedScale = 0.95f)
                    .testTag("music_play_all_button"),
                ) {
                  Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Играть всё")
                }
                OutlinedButton(
                  onClick = {
                    val shuffled = filteredTracks.shuffled()
                    onPlayTrack(shuffled.first(), shuffled)
                  },
                  interactionSource = shuffleAllInteraction,
                  modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .discordPressScale(shuffleAllInteraction, pressedScale = 0.95f)
                    .testTag("music_shuffle_all_button"),
                ) {
                  Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Перемешать")
                }
              }
            }

            if (filteredTracks.isEmpty()) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .weight(1f),
                contentAlignment = Alignment.Center,
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = when (tab) {
                      MusicLibraryTab.MY_MUSIC -> "Локальная библиотека пока пуста"
                      MusicLibraryTab.CHAT_AUDIO -> "В чатах пока нет аудиофайлов"
                      MusicLibraryTab.FAVORITES -> "Нет любимых треков"
                      else -> ""
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                  )
                  if (tab == MusicLibraryTab.MY_MUSIC) {
                    val addEmptyInteraction = remember { MutableInteractionSource() }
                    Button(
                      onClick = onImportAudioFiles,
                      interactionSource = addEmptyInteraction,
                      modifier = Modifier
                        .height(48.dp)
                        .discordPressScale(addEmptyInteraction, pressedScale = 0.94f),
                    ) {
                      Text("Добавить MP3 / M4A / FLAC с устройства")
                    }
                  }
                }
              }
            } else {
              LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 18.dp),
              ) {
                items(filteredTracks, key = { "${tab.name}_${it.id}" }) { track ->
                  val isCurrent = playerState.activeTrack?.id == track.id
                  MusicTrackRowItem(
                    track = track,
                    isActive = isCurrent,
                    isPlaying = isCurrent && playerState.isPlaying,
                    isFavorite = track.id in favoriteTrackIds,
                    onClick = {
                      onPlayTrack(track, filteredTracks)
                      selectedTab = MusicLibraryTab.PLAYER
                    },
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onAddToPlaylist = { playlistPickerTargetTrack = track },
                    onDeleteLocal = if (track.source == MusicTrackSource.LOCAL_FILE) {
                      { onRemoveLocalTrack(track.id) }
                    } else {
                      null
                    },
                    onResolveCoverArt = onResolveCoverArt,
                    testTag = "music_track_row_${track.id}",
                    modifier = Modifier.animateItem(),
                  )
                }
              }
            }
          }
        }

        MusicLibraryTab.PLAYLISTS -> {
          val createPlInteraction = remember { MutableInteractionSource() }
          Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Ваши плейлисты (${playlists.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              FilledTonalButton(
                onClick = { showCreatePlaylistDialog = true },
                interactionSource = createPlInteraction,
                modifier = Modifier
                  .discordPressScale(createPlInteraction, pressedScale = 0.94f)
                  .testTag("music_create_playlist_button"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Создать")
              }
            }

            if (playlists.isEmpty()) {
              Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "Создайте плейлист, чтобы группировать любимые треки",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )
              }
            } else {
              LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 18.dp),
              ) {
                items(playlists, key = { it.id }) { pl ->
                  val plTracks = pl.trackIds.mapNotNull { allTracksById[it] }
                  val isExpanded = expandedPlaylistId == pl.id
                  val cardInteraction = remember(pl.id) { MutableInteractionSource() }
                  Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                      .animateItem()
                      .fillMaxWidth()
                      .discordPressScale(cardInteraction, pressedScale = 0.98f)
                      .clip(RoundedCornerShape(16.dp))
                      .clickable(
                        interactionSource = cardInteraction,
                        indication = androidx.compose.material3.ripple(),
                      ) {
                        expandedPlaylistId = if (isExpanded) null else pl.id
                      }
                      .testTag("music_playlist_card_${pl.id}"),
                  ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                      ) {
                        Box(
                          modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                          contentAlignment = Alignment.Center,
                        ) {
                          Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                          )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                          Text(pl.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                          Text(
                            text = "Треков: ${plTracks.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                        if (plTracks.isNotEmpty()) {
                          val playPlInteraction = remember(pl.id) { MutableInteractionSource() }
                          IconButton(
                            onClick = {
                              onPlayTrack(plTracks.first(), plTracks)
                              selectedTab = MusicLibraryTab.PLAYER
                            },
                            interactionSource = playPlInteraction,
                            modifier = Modifier
                              .discordPressScale(playPlInteraction, pressedScale = 0.85f)
                              .testTag("music_playlist_play_${pl.id}"),
                          ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Играть плейлист", tint = MaterialTheme.colorScheme.primary)
                          }
                        }
                        val delPlInteraction = remember(pl.id) { MutableInteractionSource() }
                        IconButton(
                          onClick = { onDeletePlaylist(pl.id) },
                          interactionSource = delPlInteraction,
                          modifier = Modifier
                            .discordPressScale(delPlInteraction, pressedScale = 0.85f)
                            .testTag("music_playlist_delete_${pl.id}"),
                        ) {
                          Icon(Icons.Filled.Delete, contentDescription = "Удалить плейлист", tint = MaterialTheme.colorScheme.error)
                        }
                      }

                      AnimatedVisibility(
                        visible = isExpanded && plTracks.isNotEmpty(),
                        enter = NovaMotion.fluidExpandVertically(perf),
                        exit = NovaMotion.fluidShrinkVertically(perf),
                      ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                          HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                          plTracks.forEach { t ->
                            val isCur = playerState.activeTrack?.id == t.id
                            MusicTrackRowItem(
                              track = t,
                              isActive = isCur,
                              isPlaying = isCur && playerState.isPlaying,
                              isFavorite = t.id in favoriteTrackIds,
                              onClick = {
                                onPlayTrack(t, plTracks)
                                selectedTab = MusicLibraryTab.PLAYER
                              },
                              onToggleFavorite = { onToggleFavorite(t.id) },
                              onDeleteLocal = { onToggleTrackInPlaylist(pl.id, t.id) },
                              onResolveCoverArt = onResolveCoverArt,
                              testTag = "playlist_track_${pl.id}_${t.id}",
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
      }
    }
  }

  if (showCreatePlaylistDialog) {
    AlertDialog(
      onDismissRequest = {
        showCreatePlaylistDialog = false
        newPlaylistName = ""
      },
      title = { Text("Новый плейлист") },
      text = {
        OutlinedTextField(
          value = newPlaylistName,
          onValueChange = { newPlaylistName = it.take(48) },
          label = { Text("Название плейлиста") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("music_playlist_name_input"),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            val clean = newPlaylistName.trim()
            if (clean.isNotEmpty()) {
              val initial = playlistPickerTargetTrack?.let { listOf(it.id) } ?: emptyList()
              onCreatePlaylist(clean, initial)
            }
            newPlaylistName = ""
            showCreatePlaylistDialog = false
          },
          enabled = newPlaylistName.trim().isNotEmpty(),
          modifier = Modifier.testTag("music_playlist_confirm_button"),
        ) {
          Text("Создать")
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            showCreatePlaylistDialog = false
            newPlaylistName = ""
          },
        ) {
          Text("Отмена")
        }
      },
    )
  }

  playlistPickerTargetTrack?.let { target ->
    AlertDialog(
      onDismissRequest = { playlistPickerTargetTrack = null },
      title = { Text("Добавить в плейлист") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "${target.title} — ${target.artist}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (playlists.isEmpty()) {
            Text(
              text = "Плейлистов пока нет. Создайте новый ниже.",
              style = MaterialTheme.typography.bodySmall,
            )
          } else {
            playlists.forEach { pl ->
              val checked = target.id in pl.trackIds
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { onToggleTrackInPlaylist(pl.id, target.id) }
                  .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Checkbox(
                  checked = checked,
                  onCheckedChange = { onToggleTrackInPlaylist(pl.id, target.id) },
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(pl.name, style = MaterialTheme.typography.bodyMedium)
              }
            }
          }
          TextButton(
            onClick = { showCreatePlaylistDialog = true },
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Создать новый плейлист")
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { playlistPickerTargetTrack = null }) {
          Text("Готово")
        }
      },
    )
  }

  sharePickerTargetTrack?.let { target ->
    AlertDialog(
      onDismissRequest = { sharePickerTargetTrack = null },
      title = { Text("Отправить трек в чат") },
      text = {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 320.dp)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "${target.title} — ${target.artist}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (availableChats.isEmpty()) {
            Text(
              text = "Нет доступных чатов для отправки",
              style = MaterialTheme.typography.bodySmall,
            )
          } else {
            availableChats.take(15).forEach { room ->
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    onShareTrackToChat?.invoke(target, room)
                    sharePickerTargetTrack = null
                  }
                  .testTag("music_share_chat_${room.id}"),
              ) {
                Text(
                  text = room.title.ifBlank { "Диалог Notechat" },
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { sharePickerTargetTrack = null }) {
          Text("Отмена")
        }
      },
    )
  }
}

@Composable
fun MusicVisualizerBars(
  isPlaying: Boolean,
  accentColor: Color,
  barCount: Int = 8,
  maxHeight: Dp = 24.dp,
  modifier: Modifier = Modifier,
) {
  val phaseTransition = rememberInfiniteTransition(label = "music_visualizer_bars")
  val phase by phaseTransition.animateFloat(
    initialValue = 0f,
    targetValue = if (isPlaying) (Math.PI * 2.0).toFloat() else 0f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1400, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "music_visualizer_phase",
  )

  Row(
    modifier = modifier.height(maxHeight),
    horizontalArrangement = Arrangement.spacedBy(3.dp),
    verticalAlignment = Alignment.Bottom,
  ) {
    for (idx in 0 until barCount) {
      val wave = abs(sin((phase * 1.4f + idx * 0.72f).toDouble())).toFloat()
      val targetFraction = if (isPlaying) (0.24f + wave * 0.76f) else 0.18f
      val smoothFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 120),
        label = "bar_$idx",
      )
      Box(
        modifier = Modifier
          .width(if (barCount <= 5) 3.dp else 4.dp)
          .height(maxHeight * smoothFraction)
          .clip(RoundedCornerShape(999.dp))
          .background(
            Brush.verticalGradient(
              listOf(
                NovaCyan,
                accentColor,
              ),
            ),
          ),
      )
    }
  }
}

@Composable
private fun MusicTrackRowItem(
  track: NovaMusicTrack,
  isActive: Boolean,
  isPlaying: Boolean,
  isFavorite: Boolean,
  onClick: () -> Unit,
  onToggleFavorite: () -> Unit,
  onAddToPlaylist: (() -> Unit)? = null,
  onDeleteLocal: (() -> Unit)? = null,
  onResolveCoverArt: (NovaMusicTrack) -> Bitmap? = { null },
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val rowInteraction = remember(track.id) { MutableInteractionSource() }
  val likeInteraction = remember(track.id) { MutableInteractionSource() }
  val playlistInteraction = remember(track.id) { MutableInteractionSource() }
  val deleteInteraction = remember(track.id) { MutableInteractionSource() }
  var tapPulseKey by remember { mutableIntStateOf(0) }

  val bgColor by animateColorAsState(
    targetValue = if (isActive) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f)
    } else {
      MaterialTheme.colorScheme.surfaceContainerLow
    },
    animationSpec = tween(durationMillis = 240),
    label = "track_row_bg_${track.id}",
  )
  val borderColor by animateColorAsState(
    targetValue = if (isActive) {
      Color(track.coverColorSeed).copy(alpha = 0.55f)
    } else {
      Color.Transparent
    },
    animationSpec = tween(durationMillis = 240),
    label = "track_row_border_${track.id}",
  )
  val favScale by animateFloatAsState(
    targetValue = if (isFavorite) 1.15f else 1f,
    animationSpec = NovaMotion.overshootPopSpring(),
    label = "track_row_fav_scale_${track.id}",
  )

  Surface(
    color = bgColor,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, borderColor),
    modifier = modifier
      .fillMaxWidth()
      .bubbleTapSpring(
        interactionSource = rowInteraction,
        tapPulseKey = tapPulseKey,
        pressedScale = 0.96f,
        popPeakScale = 1.028f,
      )
      .clip(RoundedCornerShape(14.dp))
      .clickable(
        interactionSource = rowInteraction,
        indication = androidx.compose.material3.ripple(),
      ) {
        tapPulseKey++
        onClick()
      }
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        MusicTrackCoverArtwork(
          track = track,
          size = 44.dp,
          cornerRadius = 10.dp,
          onResolveCoverArt = onResolveCoverArt,
        )
        androidx.compose.animation.AnimatedVisibility(
          visible = isActive,
          enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.78f),
          exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.78f),
        ) {
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(Color.Black.copy(alpha = 0.52f)),
            contentAlignment = Alignment.Center,
          ) {
            if (isPlaying) {
              MusicVisualizerBars(
                isPlaying = true,
                accentColor = Color(track.coverColorSeed),
                barCount = 3,
                maxHeight = 16.dp,
              )
            } else {
              Icon(
                imageVector = Icons.Filled.Pause,
                contentDescription = null,
                tint = NovaCyan,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = track.title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
          color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val dur = if (track.durationMs > 0L) " • ${NovaMusicPlayerManager.formatTrackTime(track.durationMs)}" else ""
        Text(
          text = "${track.artist}$dur",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      IconButton(
        onClick = onToggleFavorite,
        interactionSource = likeInteraction,
        modifier = Modifier
          .discordPressScale(likeInteraction, pressedScale = 0.80f)
          .testTag("music_row_like_${track.id}"),
      ) {
        Icon(
          imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
          contentDescription = "Избранное",
          tint = if (isFavorite) Color(0xFFEC4899) else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier
            .size(18.dp)
            .graphicsLayer {
              scaleX = favScale
              scaleY = favScale
            },
        )
      }

      if (onAddToPlaylist != null) {
        IconButton(
          onClick = onAddToPlaylist,
          interactionSource = playlistInteraction,
          modifier = Modifier
            .discordPressScale(playlistInteraction, pressedScale = 0.82f)
            .testTag("music_row_playlist_${track.id}"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
            contentDescription = "В плейлист",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp),
          )
        }
      }

      if (onDeleteLocal != null) {
        IconButton(
          onClick = onDeleteLocal,
          interactionSource = deleteInteraction,
          modifier = Modifier
            .discordPressScale(deleteInteraction, pressedScale = 0.82f)
            .testTag("music_row_delete_${track.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.Delete,
            contentDescription = "Удалить",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
fun MusicTrackCoverArtwork(
  track: NovaMusicTrack,
  size: Dp,
  cornerRadius: Dp,
  onResolveCoverArt: (NovaMusicTrack) -> Bitmap?,
) {
  val coverBitmap by produceState<Bitmap?>(initialValue = null, track.id, track.localFilePath) {
    value = withContext(Dispatchers.IO) {
      onResolveCoverArt(track)
    }
  }
  val seedColor = Color(track.coverColorSeed)
  val secondaryColor = Color(
    red = (seedColor.red * 0.65f + 0.12f).coerceIn(0f, 1f),
    green = (seedColor.green * 0.55f + 0.10f).coerceIn(0f, 1f),
    blue = (seedColor.blue * 0.85f + 0.18f).coerceIn(0f, 1f),
    alpha = 1f,
  )

  Box(
    modifier = Modifier
      .size(size)
      .clip(RoundedCornerShape(cornerRadius))
      .background(Brush.linearGradient(listOf(seedColor, secondaryColor))),
    contentAlignment = Alignment.Center,
  ) {
    AnimatedContent(
      targetState = coverBitmap,
      transitionSpec = {
        fadeIn(tween(240)) togetherWith fadeOut(tween(160))
      },
      label = "cover_art_fade_${track.id}",
    ) { bmp ->
      if (bmp != null) {
        Image(
          bitmap = bmp.asImageBitmap(),
          contentDescription = track.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Icon(
            imageVector = if (size >= 100.dp) Icons.Filled.Album else Icons.Filled.MusicNote,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.size(size * 0.46f),
          )
        }
      }
    }
  }
}
