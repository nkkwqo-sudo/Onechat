package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.ImeAction
import android.content.Intent
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.performance.LocalNovaPerf
import com.example.audio.VoicePlaybackState
import com.example.audio.VoicePlayerManager
import com.example.audio.VoiceRecordingState
import com.example.data.local.ChatBookmarkItem
import com.example.data.local.DEFAULT_INSTALLED_STICKER_PACK_IDS
import com.example.data.local.NovaBookmarksStore
import com.example.data.model.ALL_REACTIONS
import com.example.data.model.AvatarAnimationStyle
import com.example.data.model.AvatarCornerStyle
import com.example.data.model.BubbleTailStyle
import com.example.data.model.CallStatus
import com.example.data.model.ChatBubbleAccent
import com.example.data.model.ChatBubbleShapeStyle
import com.example.data.model.ChatFontScale
import com.example.data.model.ChatGameSession
import com.example.data.model.ChatGameType
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.ChatWallpaperPattern
import com.example.data.model.ChatWallpaperResolver
import com.example.data.model.ChatWallpaperTheme
import com.example.data.model.CustomStickerItem
import com.example.data.model.CustomStickerPack
import com.example.data.model.DecryptedComment
import com.example.data.model.DecryptedMessage
import com.example.data.model.DirectoryProfile
import com.example.data.model.LocalNovaStrings
import com.example.data.model.MessageDeliveryStatus
import com.example.data.model.MessageTranslationEntry
import com.example.data.model.NovaAppLanguage
import com.example.data.model.VoiceTranscriptEntry
import com.example.ui.components.NovaLanguagePickerBottomSheet
import com.example.data.model.MessageType
import com.example.data.model.NovaAppFont
import com.example.data.model.NovaCallSession
import com.example.data.model.NovaChatLinks
import com.example.data.model.NovaPollMetadataCodec
import com.example.data.model.NovaSelfDestructFormatter
import com.example.data.model.NovaStickerPackShareCodec
import com.example.data.model.PrivateUserDoc
import com.example.data.model.QUICK_REACTIONS
import com.example.data.model.RemoteStickerItem
import com.example.data.model.ScheduledMessageTask
import com.example.data.model.SelfDestructTimerPreset
import com.example.data.model.SenderType
import com.example.data.model.SharedStickerPackKind
import com.example.data.model.SharedStickerPackPayload
import com.example.data.model.StorageStickerPack
import com.example.data.model.UiState
import com.example.data.model.UserStatus
import com.example.data.repository.AiStreamState
import com.example.security.NovaBiometricManager
import com.example.ui.components.AnimatedChatEmojiCluster
import com.example.ui.components.AnimatedMessageReveal
import com.example.ui.components.ChatAiReplyService
import com.example.ui.components.ChatToneRewriteBar
import com.example.ui.components.ChatToneRewriteState
import com.example.ui.components.ChatAnalyticsDashboardDialog
import com.example.ui.components.ChatBookmarksSheet
import com.example.ui.components.ChatCameraCaptureDialog
import com.example.ui.components.ChatGameEngine
import com.example.ui.components.ChatGameFullBoardDialog
import com.example.ui.components.ChatGameMessageCard
import com.example.ui.components.ChatMediaGridViewer
import com.example.ui.components.ChatMiniGamesHubSheet
import com.example.ui.components.ChatQuickToolsStrip
import com.example.ui.components.ChatSoloMiniGameDialog
import com.example.ui.components.ChatWallpaperBackgroundLayer
import com.example.ui.components.ChatWallpaperStudioSection
import com.example.ui.components.ComposerFourSquareHubButton
import com.example.ui.components.ComposerHubAction
import com.example.ui.components.ComposerHubActionDock
import com.example.ui.components.CreatePollDialog
import com.example.ui.components.LocalNovaLiquidGlassEnabled
import com.example.ui.components.novaGlassAmbientBackground
import com.example.ui.components.novaLiquidGlassSheen
import com.example.ui.components.rememberLiquidGlassBorder
import com.example.ui.components.PollQuickTemplate
import com.example.ui.components.PollQuickTemplateInlineBar
import com.example.ui.components.PollQuickTemplateStore
import com.example.ui.components.PollQuickTemplatesSheetContent
import com.example.ui.components.DirectChatHubSheet
import com.example.ui.components.FullScreenImagePreviewDialog
import com.example.ui.components.FullScreenVideoPlayerDialog
import com.example.ui.components.MediaAttachmentPickerSheetContent
import com.example.ui.components.MediaMessageBubbleContent
import com.example.ui.components.MediaSendPreviewDialog
import com.example.ui.components.NetworkStatusHeaderBadge
import com.example.ui.components.NovaAvatar
import com.example.ui.components.NovaCustomEmojiStickerArtwork
import com.example.ui.components.NovaEmojiParser
import com.example.ui.components.NovaFormattedMessageText
import com.example.ui.components.NovaGifPreset
import com.example.ui.components.NovaInlineBase64StickerArtwork
import com.example.ui.components.NovaLottieStickerArtwork
import com.example.ui.components.NovaMarkdownVisualTransformation
import com.example.ui.components.NovaRemoteStickerArtwork
import com.example.ui.components.NovaRichTextParser
import com.example.ui.components.NovaStickerArtwork
import com.example.ui.components.NovaStickerCatalog
import com.example.ui.components.PhotoAndStickerEditorDialog
import com.example.ui.components.PollMessageBubbleContent
import com.example.ui.components.PollResultsSheet
import com.example.ui.components.SharedStickerPackBubbleCard
import com.example.ui.components.StickerLottieValidator
import com.example.ui.components.StickerPickerSheetContent
import com.example.ui.components.VideoNoteBubbleContent
import com.example.ui.components.VideoNoteRecorderDialog
import com.example.ui.components.VoiceInteractiveWaveform
import com.example.ui.components.buildHighlightedText
import com.example.ui.components.detectMediaKindFromMimeOrName
import com.example.ui.components.novaAngledGradientBrush
import com.example.ui.components.novaBubbleSurfaceShape
import com.example.ui.components.novaBubbleTailDecoration
import com.example.ui.components.openDecryptedFileWithSystem
import com.example.ui.theme.AiBubbleDark
import com.example.ui.theme.AiBubbleLight
import com.example.ui.theme.IncomingBubbleDark
import com.example.ui.theme.IncomingBubbleLight
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaMotion
import com.example.ui.theme.OutgoingBubbleDark
import com.example.ui.theme.OutgoingBubbleLight
import com.example.ui.theme.TelegramReadTickDark
import com.example.ui.theme.TelegramReadTickLight
import com.example.ui.theme.bubbleTapSpring
import com.example.ui.theme.discordPressScale
import com.example.ui.viewmodel.NovaSearchMatcher
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val IDLE_VOICE_PLAYBACK = VoicePlaybackState()
private const val GROUP_GAP_MS = 180_000L

internal data class NovaMessageRowMeta(
  val showDateSeparator: Boolean,
  val dateLabel: String,
  val timeLabel: String,
  val isGroupedWithPrev: Boolean,
  val isGroupedWithNext: Boolean,
)

internal fun buildNovaMessageRowMeta(
  messages: List<DecryptedMessage>,
  isChannel: Boolean,
  blockedUserIds: Set<String>,
  dayFormat: SimpleDateFormat,
  timeFormat: SimpleDateFormat,
): List<NovaMessageRowMeta> {
  if (messages.isEmpty()) return emptyList()
  val cal = Calendar.getInstance()
  val todayKey = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
  cal.add(Calendar.DAY_OF_YEAR, -1)
  val yesterdayKey = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
  val fallbackNowMs = System.currentTimeMillis()

  val n = messages.size
  val dayKeys = IntArray(n)
  val timesMs = LongArray(n)
  val timeLabels = Array(n) { "" }
  val dates = arrayOfNulls<Date>(n)

  for (i in 0 until n) {
    val d = messages[i].raw.createdAt?.toDate()
    dates[i] = d
    if (d != null) {
      timesMs[i] = d.time
      cal.time = d
      dayKeys[i] = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
      timeLabels[i] = timeFormat.format(d)
    } else {
      timesMs[i] = fallbackNowMs
      dayKeys[i] = todayKey
    }
  }

  fun canGroupPair(idxEarlier: Int, idxLater: Int): Boolean {
    if (isChannel) return false
    val eRaw = messages[idxEarlier].raw
    val lRaw = messages[idxLater].raw
    if (eRaw.senderId != lRaw.senderId || eRaw.senderType != lRaw.senderType) return false
    val eType = MessageType.fromRaw(eRaw.messageType)
    val lType = MessageType.fromRaw(lRaw.messageType)
    if (eType == MessageType.POLL || lType == MessageType.POLL ||
      eType == MessageType.STICKER || lType == MessageType.STICKER
    ) {
      return false
    }
    if (eRaw.senderId in blockedUserIds || lRaw.senderId in blockedUserIds) return false
    if (dayKeys[idxEarlier] != dayKeys[idxLater]) return false
    return (timesMs[idxLater] - timesMs[idxEarlier]) in 0L..GROUP_GAP_MS
  }

  val canGroupPrevArr = BooleanArray(n)
  for (i in 1 until n) {
    canGroupPrevArr[i] = canGroupPair(i - 1, i)
  }

  return List(n) { i ->
    val showDate = i == 0 || dayKeys[i - 1] != dayKeys[i]
    val dateLabel = if (!showDate) {
      ""
    } else {
      when (dayKeys[i]) {
        todayKey -> "Сегодня"
        yesterdayKey -> "Вчера"
        else -> dates[i]?.let { dayFormat.format(it) } ?: "Сегодня"
      }
    }
    NovaMessageRowMeta(
      showDateSeparator = showDate,
      dateLabel = dateLabel,
      timeLabel = timeLabels[i],
      isGroupedWithPrev = canGroupPrevArr[i],
      isGroupedWithNext = i + 1 < n && canGroupPrevArr[i + 1],
    )
  }
}

@Composable
private fun ChatDateSeparatorPill(
  label: String,
  borderless: Boolean = false,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .padding(vertical = if (borderless) 12.dp else 8.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      color = MaterialTheme.colorScheme.surface.copy(alpha = if (borderless) 0.60f else 0.84f),
      shape = RoundedCornerShape(50),
      border = if (borderless) null else BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ChatRoomScreen(
  chatRoom: ChatRoom,
  currentUserId: String,
  messagesState: UiState<List<DecryptedMessage>>,
  commentsState: UiState<List<DecryptedComment>>,
  activeCommentMessage: DecryptedMessage?,
  aiStreamState: AiStreamState,
  chatPref: PrivateUserDoc?,
  compactMode: Boolean,
  showBackButton: Boolean,
  onBack: () -> Unit,
  onSendMessage: (String) -> Unit,
  onSendSticker: (String, String, String?) -> Unit,
  onToggleReaction: (DecryptedMessage, String) -> Unit,
  onOpenComments: (DecryptedMessage?) -> Unit,
  onSendComment: (String) -> Unit,
  onToggleMute: () -> Unit,
  onUpdateChatNotificationDetails: (Boolean, Boolean, Boolean) -> Unit,
  onUpdateChatCustomization: (ChatWallpaperTheme, ChatBubbleAccent, ChatBubbleShapeStyle, ChatFontScale) -> Unit = { _, _, _, _ -> },
  directoryUsers: List<DirectoryProfile> = emptyList(),
  onAddGroupMembers: (List<String>) -> Unit = {},
  onRemoveGroupMember: (String) -> Unit = {},
  voiceRecordingState: VoiceRecordingState = VoiceRecordingState(),
  voicePlaybackState: VoicePlaybackState = VoicePlaybackState(),
  isSendingVoice: Boolean = false,
  isSendingMedia: Boolean = false,
  onStartVoiceRecording: () -> Unit = {},
  onCancelVoiceRecording: () -> Unit = {},
  onStopAndSendVoiceRecording: () -> Unit = {},
  onToggleVoicePlayback: (DecryptedMessage) -> Unit = {},
  onSeekVoicePlayback: (DecryptedMessage, Float) -> Unit = { _, _ -> },
  onCycleVoiceSpeed: () -> Unit = {},
  onSetVoiceSpeed: (Float) -> Unit = {},
  voiceTranscripts: Map<String, String> = emptyMap(),
  transcribingVoiceIds: Set<String> = emptySet(),
  onTranscribeVoice: (DecryptedMessage) -> Unit = {},
  onSendMediaAttachment: (Uri, MessageType, String) -> Unit = { _, _, _ -> },
  onSendVideoNoteFile: (File, Long) -> Unit = { _, _ -> },
  onSendPoll: (String, List<String>, Boolean) -> Unit = { _, _, _ -> },
  onVotePoll: (DecryptedMessage, Int) -> Unit = { _, _ -> },
  onPinMessage: (DecryptedMessage) -> Unit = {},
  onUnpinMessage: () -> Unit = {},
  onDeleteMessage: (DecryptedMessage) -> Unit = {},
  onLeaveGroup: () -> Unit = {},
  onDeleteChat: () -> Unit = {},
  onDownloadMedia: (DecryptedMessage) -> Unit = {},
  remoteStickers: List<RemoteStickerItem> = emptyList(),
  isLoadingRemoteStickers: Boolean = false,
  onOpenStickerPicker: () -> Unit = {},
  onResolveMediaFile: suspend (DecryptedMessage) -> Result<File> = {
    Result.failure(IllegalStateException("Медиафайл недоступен"))
  },
  highlightedMessageId: String? = null,
  highlightedSearchQuery: String = "",
  onClearHighlight: () -> Unit = {},
  blockedUserIds: Set<String> = emptySet(),
  peerProfile: DirectoryProfile? = null,
  onInspectUser: (DirectoryProfile) -> Unit = {},
  onRetryAiPrompt: () -> Unit = {},
  onDismissAiError: () -> Unit = {},
  typingIndicatorLabel: String? = null,
  onMessageInputChanged: (String) -> Unit = {},
  initialDraft: String = "",
  onDraftChanged: (String) -> Unit = {},
  onSendGifPreset: (NovaGifPreset) -> Unit = {},
  encryptMessagesEnabled: Boolean = false,
  onSetEncryptMessagesEnabled: (Boolean) -> Unit = {},
  availableChats: List<ChatRoom> = emptyList(),
  onReplySendMessage: (String, DecryptedMessage) -> Unit = { text, _ -> onSendMessage(text) },
  onEditMessage: (DecryptedMessage, String) -> Unit = { _, _ -> },
  onForwardMessage: (DecryptedMessage, ChatRoom) -> Unit = { _, _ -> },
  onUpdateRoomLinks: (username: String, regenerateInvite: Boolean, publicRoom: Boolean) -> Unit = { _, _, _ -> },
  onStartCall: (DirectoryProfile, Boolean) -> Unit = { _, _ -> },
  sendByEnter: Boolean = false,
  globalFontScale: Float = 1.0f,
  directContactUids: Set<String> = emptySet(),
  viewerSharesLastSeen: Boolean = true,
  installedStickerPackIds: Set<String> = DEFAULT_INSTALLED_STICKER_PACK_IDS,
  customStickerPacks: List<CustomStickerPack> = emptyList(),
  favoriteCustomStickers: List<CustomStickerItem> = emptyList(),
  onToggleFavoriteCustomSticker: ((CustomStickerItem) -> Unit)? = null,
  onCustomStickerSelected: (CustomStickerItem) -> Unit = {},
  onSaveLottieToPack: (CustomStickerItem) -> Unit = {},
  onOpenStickerManager: () -> Unit = {},
  defaultWallpaperTheme: ChatWallpaperTheme = ChatWallpaperTheme.DEFAULT,
  defaultWallpaperPattern: ChatWallpaperPattern = ChatWallpaperPattern.NONE,
  defaultBubbleAccent: ChatBubbleAccent = ChatBubbleAccent.DEFAULT,
  quickReactionEmoji: String = "❤️",
  animatedAvatarsEnabled: Boolean = true,
  autoPlayGifs: Boolean = true,
  hapticFeedbackEnabled: Boolean = true,
  showTimestampsSeconds: Boolean = false,
  linkPreviewsEnabled: Boolean = true,
  onUpdateChatCustomizationDetails: ((ChatWallpaperTheme, ChatWallpaperPattern, Int, Boolean, ChatBubbleAccent, ChatBubbleShapeStyle, ChatFontScale) -> Unit)? = null,
  scheduledMessages: List<ScheduledMessageTask> = emptyList(),
  onScheduleMessage: (String, Long) -> Unit = { _, _ -> },
  onCancelScheduledMessage: (String) -> Unit = {},
  onSendScheduledMessageNow: (ScheduledMessageTask) -> Unit = {},
  isBiometricallyLocked: Boolean = false,
  isBiometricUnlockedThisSession: Boolean = true,
  onUnlockChatBiometric: () -> Unit = {},
  onToggleChatBiometricLock: (Boolean) -> Unit = {},
  onBuildExportContent: (Boolean) -> String = { "" },
  onExportToUri: (Uri, String, String) -> Unit = { _, _, _ -> },
  onBuildEncryptedArchiveZip: (String) -> ByteArray = { ByteArray(0) },
  onExportBytesToUri: (Uri, ByteArray, String) -> Unit = { _, _, _ -> },
  storageStickerPacks: List<StorageStickerPack> = emptyList(),
  installedStoragePackIds: Set<String> = emptySet(),
  storagePacksError: String? = null,
  onRetryLoadStoragePacks: () -> Unit = {},
  onUpdateChatCustomizationRaw: ((String, ChatWallpaperPattern, Int, Boolean, ChatBubbleAccent, ChatBubbleShapeStyle, ChatFontScale) -> Unit)? = null,
  onShareStickerPackInChat: (SharedStickerPackPayload) -> Unit = {},
  onInstallSharedStickerPack: (SharedStickerPackPayload) -> Unit = {},
  onSendPollExpanded: ((String, List<String>, Boolean, Boolean, Int, String) -> Unit)? = null,
  onRetractPollVote: (DecryptedMessage) -> Unit = {},
  onTogglePollClosed: (DecryptedMessage) -> Unit = {},
  onExportPdfToUri: (Uri) -> Unit = {},
  selfDestructSec: Int = 0,
  onSetSelfDestructSec: (Int) -> Unit = {},
  defaultBubbleShape: ChatBubbleShapeStyle = ChatBubbleShapeStyle.ROUNDED,
  defaultWallpaperRaw: String = ChatWallpaperTheme.DEFAULT.name,
  defaultWallpaperImagePath: String = "",
  defaultWallpaperDimPercent: Int = 25,
  defaultBubbleTransparency: Boolean = false,
  chatCustomWallpaperImagePath: String = "",
  onPickChatWallpaperImage: (Uri, ChatWallpaperPattern, Int, Boolean, ChatBubbleAccent, ChatBubbleShapeStyle, ChatFontScale) -> Unit = { _, _, _, _, _, _, _ -> },
  onClearChatWallpaperImage: () -> Unit = {},
  onSetWallpaperDimPercent: (Int) -> Unit = {},
  peerAlias: String = "",
  peerNote: String = "",
  myPublicKey: String = "",
  isPinned: Boolean = false,
  isArchived: Boolean = false,
  onSavePeerAlias: (String) -> Unit = {},
  onSavePeerNote: (String) -> Unit = {},
  onTogglePinChat: () -> Unit = {},
  onToggleArchiveChat: () -> Unit = {},
  onOpenPeerQr: () -> Unit = {},
  activeMusicTrackId: String? = null,
  isMusicPlaying: Boolean = false,
  musicProgressFraction: Float = 0f,
  onPlayChatAudioMessage: ((DecryptedMessage) -> Unit)? = null,
  bubbleCornerRadiusDp: Int = 18,
  bubbleTailStyle: BubbleTailStyle = BubbleTailStyle.CLASSIC_DROP,
  bubbleGradientAngleDeg: Int = 135,
  activeGroupCall: NovaCallSession? = null,
  onStartOrJoinGroupCall: () -> Unit = {},
  onOpenActiveGroupCall: () -> Unit = {},
  onInviteToGroupCall: (() -> Unit)? = null,
  secretScreenProtectionEnabled: Boolean = true,
  onBurnSecretMessages: () -> Unit = {},
  recentGifIds: List<String> = emptyList(),
  currentAppFont: NovaAppFont = NovaAppFont.DEFAULT,
  onSelectAppFont: ((NovaAppFont) -> Unit)? = null,
  chatGamesById: Map<String, ChatGameSession> = emptyMap(),
  miniGameBestScores: Map<String, Int> = emptyMap(),
  onPersistMiniGameBestScore: (String, Int) -> Unit = { _, _ -> },
  onLaunchChatGame: (ChatGameType) -> Unit = {},
  onJoinChatGame: (String) -> Unit = {},
  onPlayTicTacToeCell: (String, Int) -> Unit = { _, _ -> },
  onPlayConnect4Column: (String, Int) -> Unit = { _, _ -> },
  onPlayNimMove: (String, Int, Int) -> Unit = { _, _, _ -> },
  onPlayRpsChoice: (String, ChatGameEngine.RpsChoice) -> Unit = { _, _ -> },
  onRollDiceDuel: (String) -> Unit = {},
  onRematchChatGame: (ChatGameSession) -> Unit = {},
  onShareSoloGameScore: (NovaMiniGame, Int) -> Unit = { _, _ -> },
  isNetworkAvailable: Boolean = true,
  onRefreshNetworkStatus: () -> Unit = {},
  translationLanguage: NovaAppLanguage = NovaAppLanguage.RUSSIAN,
  voiceTranscriptionLanguage: NovaAppLanguage = NovaAppLanguage.RUSSIAN,
  autoTranslateIncomingMessages: Boolean = false,
  translatedMessages: Map<String, MessageTranslationEntry> = emptyMap(),
  translatingMessageIds: Set<String> = emptySet(),
  voiceTranscriptEntries: Map<String, VoiceTranscriptEntry> = emptyMap(),
  onTranslateMessage: (DecryptedMessage, NovaAppLanguage) -> Unit = { _, _ -> },
  onToggleMessageTranslation: (String) -> Unit = {},
  onSetTranslationLanguage: (NovaAppLanguage) -> Unit = {},
  onSetVoiceTranscriptionLanguage: (NovaAppLanguage) -> Unit = {},
  onTranscribeVoiceWithLanguage: (DecryptedMessage, NovaAppLanguage) -> Unit = { msg, _ ->
    onTranscribeVoice(msg)
  },
  onSetAutoTranslateIncomingMessages: (Boolean) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val uiStrings = LocalNovaStrings.current
  val context = LocalContext.current
  val perfConfig = LocalNovaPerf.current
  val clipboardManager = LocalClipboardManager.current
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  var inputFieldValue by remember(chatRoom.id) {
    mutableStateOf(TextFieldValue(text = initialDraft, selection = TextRange(initialDraft.length)))
  }
  val inputText = inputFieldValue.text
  fun setInputTextValue(newText: String) {
    inputFieldValue = TextFieldValue(text = newText, selection = TextRange(newText.length))
  }
  var didHydrateDraft by remember(chatRoom.id) { mutableStateOf(initialDraft.isNotEmpty()) }
  LaunchedEffect(chatRoom.id, initialDraft) {
    if (!didHydrateDraft && inputText.isEmpty() && initialDraft.isNotEmpty()) {
      setInputTextValue(initialDraft)
      didHydrateDraft = true
    }
  }
  var isComposerHubExpanded by remember(chatRoom.id) { mutableStateOf(false) }
  var selectedHubAction by remember(chatRoom.id) { mutableStateOf<ComposerHubAction?>(null) }
  var hubActionAnimTrigger by remember(chatRoom.id) { mutableIntStateOf(0) }
  LaunchedEffect(voiceRecordingState.isRecording) {
    if (voiceRecordingState.isRecording) {
      isComposerHubExpanded = false
    }
  }
  var isLocalSearchOpen by remember(chatRoom.id) { mutableStateOf(false) }
  var localSearchQuery by remember(chatRoom.id) { mutableStateOf("") }
  var localSearchFilterOnly by remember(chatRoom.id) { mutableStateOf(false) }
  var activeSearchMatchCursor by remember(chatRoom.id) { mutableIntStateOf(0) }
  var showStickerPicker by remember { mutableStateOf(false) }
  var showMediaPickerSheet by remember { mutableStateOf(false) }
  var showCameraCaptureDialog by remember(chatRoom.id) { mutableStateOf(false) }
  var pendingMediaUpload by remember(chatRoom.id) { mutableStateOf<PendingMediaUpload?>(null) }
  var showPhotoEditor by remember(chatRoom.id) { mutableStateOf(false) }
  var showCreatePollDialog by remember { mutableStateOf(false) }
  var showPollTemplatesSheet by remember(chatRoom.id) { mutableStateOf(false) }
  var pollDialogInitialTemplate by remember(chatRoom.id) { mutableStateOf<PollQuickTemplate?>(null) }
  var customPollTemplates by remember(context) {
    mutableStateOf(PollQuickTemplateStore.loadCustomTemplates(context))
  }
  val isGroupOrChannelRoom =
    chatRoom.parsedType == ChatType.GROUP || chatRoom.parsedType == ChatType.CHANNEL
  var showLeaveGroupConfirm by remember { mutableStateOf(false) }
  var showDeleteChatConfirm by remember { mutableStateOf(false) }
  var showTopOverflowMenu by remember { mutableStateOf(false) }
  var previewImageState by remember { mutableStateOf<Triple<File, String, DecryptedMessage>?>(null) }
  var playVideoState by remember { mutableStateOf<Triple<File, String, DecryptedMessage>?>(null) }
  var reactionTargetMsg by remember { mutableStateOf<DecryptedMessage?>(null) }
  var deleteConfirmTarget by remember { mutableStateOf<DecryptedMessage?>(null) }
  var replyingToMsg by remember(chatRoom.id) { mutableStateOf<DecryptedMessage?>(null) }
  var editingMsg by remember(chatRoom.id) { mutableStateOf<DecryptedMessage?>(null) }
  var forwardTargetMsg by remember(chatRoom.id) { mutableStateOf<DecryptedMessage?>(null) }
  var showSecurityAndPrefsDialog by remember { mutableStateOf(false) }
  var showCustomizationSheet by remember { mutableStateOf(false) }
  var showGroupMembersSheet by remember { mutableStateOf(false) }
  var showDirectHubSheet by remember(chatRoom.id) { mutableStateOf(false) }
  var showMediaGridViewer by remember(chatRoom.id) { mutableStateOf(false) }
  var showBookmarksSheet by remember(chatRoom.id) { mutableStateOf(false) }
  val bookmarksStore = remember(context) { NovaBookmarksStore(context.applicationContext) }
  var bookmarks by remember(currentUserId) { mutableStateOf<List<ChatBookmarkItem>>(emptyList()) }
  LaunchedEffect(bookmarksStore, currentUserId) {
    bookmarks = withContext(Dispatchers.IO) { bookmarksStore.loadAll(currentUserId) }
  }
  val bookmarkedMessageIds = remember(bookmarks, chatRoom.id) {
    bookmarks.asSequence()
      .filter { !it.isSnippet && it.chatId == chatRoom.id }
      .map { it.messageId }
      .toSet()
  }
  var showMicPermissionDeniedHint by remember { mutableStateOf(false) }
  var isHoldVoiceRecording by remember(chatRoom.id) { mutableStateOf(false) }
  var activePulseMessageId by remember { mutableStateOf<String?>(null) }
  var reactionBurstPopup by remember(chatRoom.id) { mutableStateOf<Pair<Long, String>?>(null) }
  var showExportDialog by remember { mutableStateOf(false) }
  var pendingExportPayload by remember { mutableStateOf<Pair<String, String>?>(null) }
  var showEncryptedArchivePasswordDialog by remember { mutableStateOf(false) }
  var pendingEncryptedArchiveBytes by remember { mutableStateOf<ByteArray?>(null) }
  var pollResultsTargetId by remember(chatRoom.id) { mutableStateOf<String?>(null) }
  var showScheduleDialog by remember(chatRoom.id) { mutableStateOf(false) }
  var showScheduledSheet by remember(chatRoom.id) { mutableStateOf(false) }
  var showQuickToolsStrip by remember(chatRoom.id) { mutableStateOf(false) }
  var composerVideoNoteMode by remember(chatRoom.id) { mutableStateOf(false) }
  var showVideoNoteRecorder by remember(chatRoom.id) { mutableStateOf(false) }
  var toneRewriteState by remember(chatRoom.id) { mutableStateOf(ChatToneRewriteState()) }
  var showChatAnalyticsDialog by remember(chatRoom.id) { mutableStateOf(false) }
  var showSelfDestructDialog by remember(chatRoom.id) { mutableStateOf(false) }
  var liveDestructClockMs by remember(chatRoom.id) { mutableLongStateOf(System.currentTimeMillis()) }
  var biometricGateError by remember(chatRoom.id) { mutableStateOf<String?>(null) }
  var showMiniGamesHubSheet by remember(chatRoom.id) { mutableStateOf(false) }
  var fullBoardGameId by remember(chatRoom.id) { mutableStateOf<String?>(null) }
  var activeSoloChatGame by remember(chatRoom.id) { mutableStateOf<Pair<NovaMiniGame, Int>?>(null) }
  var chatLanguagePickerMode by remember(chatRoom.id) { mutableStateOf<String?>(null) }
  var reTranscribeTargetMsg by remember(chatRoom.id) { mutableStateOf<DecryptedMessage?>(null) }
  val listState = rememberLazyListState()
  val timeFormat = remember(showTimestampsSeconds) {
    SimpleDateFormat(if (showTimestampsSeconds) "HH:mm:ss" else "HH:mm", Locale.getDefault())
  }
  val dayFormat = remember { SimpleDateFormat("d MMMM", Locale.forLanguageTag("ru")) }
  val seenMessageIds = remember(chatRoom.id) { mutableSetOf<String>() }
  var baselineCaptured by remember(chatRoom.id) { mutableStateOf(false) }

  LaunchedEffect(reactionBurstPopup) {
    val active = reactionBurstPopup ?: return@LaunchedEffect
    kotlinx.coroutines.delay(950L)
    if (reactionBurstPopup == active) {
      reactionBurstPopup = null
    }
  }

  val triggerEmojiReaction: (DecryptedMessage, String) -> Unit = { target, emoji ->
    if (hapticFeedbackEnabled) {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    onToggleReaction(target, emoji)
    reactionBurstPopup = System.currentTimeMillis() to emoji
  }

  DisposableEffect(chatRoom.id, chatRoom.parsedType, selfDestructSec, secretScreenProtectionEnabled) {
    val window = tailFindActivity(context)?.window
    val shouldSecure = chatRoom.parsedType == ChatType.DIRECT && selfDestructSec > 0 && secretScreenProtectionEnabled
    val hadFlagBefore = runCatching {
      ((window?.attributes?.flags ?: 0) and WindowManager.LayoutParams.FLAG_SECURE) != 0
    }.getOrDefault(false)
    if (shouldSecure && window != null) {
      runCatching { window.addFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }
    onDispose {
      if (shouldSecure && window != null && !hadFlagBefore) {
        runCatching { window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
      }
    }
  }

  if (showBackButton || isLocalSearchOpen || showMediaGridViewer) {
    BackHandler {
      when {
        showMediaGridViewer -> showMediaGridViewer = false
        isLocalSearchOpen -> {
          isLocalSearchOpen = false
          localSearchQuery = ""
          localSearchFilterOnly = false
        }
        showBackButton -> onBack()
      }
    }
  }

  val rawRoomWallpaperString = chatPref?.wallpaperTheme?.trim().orEmpty()
  val effectiveDefaultRaw = defaultWallpaperRaw.trim().ifBlank { defaultWallpaperTheme.name }
  val isInheritingGlobalWallpaper = rawRoomWallpaperString.isBlank() || rawRoomWallpaperString == ChatWallpaperTheme.DEFAULT.name
  val resolvedWallpaperRaw = if (isInheritingGlobalWallpaper) effectiveDefaultRaw else rawRoomWallpaperString
  val effectiveWallpaperImagePath = if (ChatWallpaperResolver.isCustomImageRaw(resolvedWallpaperRaw)) {
    if (isInheritingGlobalWallpaper) defaultWallpaperImagePath
    else chatCustomWallpaperImagePath.ifBlank { defaultWallpaperImagePath }
  } else {
    ""
  }
  val rawRoomWallpaper = chatPref?.parsedWallpaperTheme ?: ChatWallpaperTheme.DEFAULT
  val wallpaperTheme = if (rawRoomWallpaper == ChatWallpaperTheme.DEFAULT) defaultWallpaperTheme else rawRoomWallpaper
  val rawRoomPattern = chatPref?.parsedWallpaperPattern ?: ChatWallpaperPattern.NONE
  val hasExplicitRoomPattern = chatPref != null &&
    (chatPref.wallpaperTheme != ChatWallpaperTheme.DEFAULT.name || chatPref.wallpaperPattern != ChatWallpaperPattern.NONE.name)
  val wallpaperPattern = when {
    rawRoomPattern != ChatWallpaperPattern.NONE -> rawRoomPattern
    rawRoomWallpaper != ChatWallpaperTheme.DEFAULT && rawRoomWallpaper.preferredPattern != null -> rawRoomWallpaper.preferredPattern
    hasExplicitRoomPattern -> ChatWallpaperPattern.NONE
    defaultWallpaperPattern != ChatWallpaperPattern.NONE -> defaultWallpaperPattern
    defaultWallpaperTheme.preferredPattern != null -> defaultWallpaperTheme.preferredPattern
    else -> ChatWallpaperPattern.DOTS
  }
  val patternOpacity = (chatPref?.patternOpacity ?: 55).coerceIn(15, 100)
  val bubbleTransparency = if (chatPref != null && (chatPref.bubbleTransparency || hasExplicitRoomPattern)) {
    chatPref.bubbleTransparency
  } else {
    defaultBubbleTransparency
  }
  val rawRoomAccent = chatPref?.parsedBubbleAccent ?: ChatBubbleAccent.DEFAULT
  val bubbleAccent = if (rawRoomAccent == ChatBubbleAccent.DEFAULT) defaultBubbleAccent else rawRoomAccent
  val rawRoomShape = chatPref?.parsedBubbleShape ?: ChatBubbleShapeStyle.ROUNDED
  val hasExplicitShapeOrRoomTheme = chatPref != null && (
    chatPref.wallpaperTheme != ChatWallpaperTheme.DEFAULT.name ||
      chatPref.wallpaperPattern != ChatWallpaperPattern.NONE.name ||
      chatPref.bubbleAccent != ChatBubbleAccent.DEFAULT.name ||
      chatPref.bubbleShape != ChatBubbleShapeStyle.ROUNDED.name ||
      chatPref.fontScale != ChatFontScale.NORMAL.name
    )
  val bubbleShape = if (rawRoomShape == ChatBubbleShapeStyle.ROUNDED && !hasExplicitShapeOrRoomTheme) {
    defaultBubbleShape
  } else {
    rawRoomShape
  }
  val fontScale = chatPref?.parsedFontScale ?: ChatFontScale.NORMAL
  val isDarkTheme = MaterialTheme.colorScheme.background.red < 0.2f

  val micPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      showMicPermissionDeniedHint = false
      onStartVoiceRecording()
    } else {
      showMicPermissionDeniedHint = true
    }
  }

  val pickImageLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      pendingMediaUpload = PendingMediaUpload(
        uri = uri,
        kind = MessageType.IMAGE,
        sourceLabel = "Галерея",
      )
    }
  }

  val pickVideoLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      pendingMediaUpload = PendingMediaUpload(
        uri = uri,
        kind = MessageType.VIDEO,
        sourceLabel = "Галерея",
      )
    }
  }

  val pickStorageMediaLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      val mime = context.contentResolver.getType(uri)
      var name: String? = null
      runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
          if (c.moveToFirst()) {
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) name = c.getString(idx)
          }
        }
      }
      val kind = detectMediaKindFromMimeOrName(mime, name)
      pendingMediaUpload = PendingMediaUpload(
        uri = uri,
        kind = kind,
        sourceLabel = "Память устройства",
      )
    }
  }

  val pickFileLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      onSendMediaAttachment(uri, MessageType.FILE, "")
    }
  }

  val pickAudioLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      onSendMediaAttachment(uri, MessageType.FILE, "")
    }
  }

  val pickGifLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      onSendMediaAttachment(uri, MessageType.IMAGE, "GIF")
    }
  }

  val exportTxtLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/plain"),
  ) { uri ->
    val payload = pendingExportPayload
    pendingExportPayload = null
    if (uri != null && payload != null) {
      onExportToUri(uri, payload.first, payload.second)
    }
  }

  val exportJsonLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    val payload = pendingExportPayload
    pendingExportPayload = null
    if (uri != null && payload != null) {
      onExportToUri(uri, payload.first, payload.second)
    }
  }

  val exportEncryptedZipLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/zip"),
  ) { uri ->
    val bytes = pendingEncryptedArchiveBytes
    pendingEncryptedArchiveBytes = null
    if (uri != null && bytes != null && bytes.isNotEmpty()) {
      onExportBytesToUri(uri, bytes, "Зашифрованный ZIP")
    }
  }

  val exportPdfLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/pdf"),
  ) { uri ->
    if (uri != null) {
      onExportPdfToUri(uri)
    }
  }

  val canPostInRoom =
    chatRoom.parsedType != ChatType.CHANNEL || chatRoom.ownerId == currentUserId
  val isMuted = chatPref?.muted == true

  val rawMsgList = (messagesState as? UiState.Success)?.data.orEmpty()
  val hasActiveDestructTimers = remember(rawMsgList) {
    rawMsgList.any { it.raw.hasSelfDestruct && it.raw.destructAtMillis > 0L }
  }
  LaunchedEffect(chatRoom.id, hasActiveDestructTimers) {
    if (hasActiveDestructTimers) {
      while (true) {
        liveDestructClockMs = System.currentTimeMillis()
        kotlinx.coroutines.delay(1000L)
      }
    }
  }
  val msgList = remember(rawMsgList, liveDestructClockMs) {
    rawMsgList.filterNot { it.raw.isExpiredAt(liveDestructClockMs) }
  }
  val sharedMediaMessages = remember(msgList) {
    msgList.filter { item ->
      val kind = MessageType.fromRaw(item.raw.messageType)
      kind == MessageType.IMAGE || kind == MessageType.VIDEO || kind == MessageType.VIDEO_NOTE
    }.asReversed()
  }
  val peerSenderFallback = remember(chatRoom.id, msgList, currentUserId) {
    msgList.firstOrNull { it.raw.senderId.isNotBlank() && it.raw.senderId != currentUserId }
      ?.raw
      ?.senderName
      ?.trim()
      .orEmpty()
  }
  val resolvedRoomDisplayTitle = remember(chatRoom.id, chatRoom.title, chatRoom.chatType, peerProfile, peerSenderFallback, peerAlias) {
    if (chatRoom.parsedType == ChatType.DIRECT) {
      peerAlias.trim().takeIf { it.isNotBlank() }
        ?: peerProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: peerProfile?.novaId?.takeIf { it.isNotBlank() }
        ?: peerSenderFallback.takeIf { it.isNotBlank() }
        ?: resolveChatDisplayTitle(chatRoom, peerProfile)
    } else {
      chatRoom.title
    }
  }
  val cleanSearchQuery = localSearchQuery.trim()
  val matchedMessageIds = remember(msgList, cleanSearchQuery) {
    if (cleanSearchQuery.isEmpty()) emptyList()
    else msgList.filter { NovaSearchMatcher.matchesMessage(it, cleanSearchQuery) }.map { it.raw.id }
  }
  val matchedIdSet = remember(matchedMessageIds) { matchedMessageIds.toSet() }
  val displayedMsgList = remember(msgList, localSearchFilterOnly, cleanSearchQuery, matchedIdSet) {
    if (localSearchFilterOnly && cleanSearchQuery.isNotEmpty()) {
      msgList.filter { it.raw.id in matchedIdSet }
    } else {
      msgList
    }
  }
  val activeSearchMatchId = matchedMessageIds.getOrNull(activeSearchMatchCursor)

  val isNearBottom by remember {
    derivedStateOf {
      val info = listState.layoutInfo
      val total = info.totalItemsCount
      if (total == 0) true
      else {
        val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
        lastVisible >= total - 2
      }
    }
  }
  var didInitialScroll by remember(chatRoom.id) { mutableStateOf(false) }
  var previousMessageCount by remember(chatRoom.id) { mutableIntStateOf(0) }

  LaunchedEffect(chatRoom.id, messagesState) {
    if (messagesState is UiState.Success && !baselineCaptured) {
      messagesState.data.forEach { seenMessageIds.add(it.raw.id) }
      baselineCaptured = true
    }
  }

  LaunchedEffect(chatRoom.id, highlightedMessageId, highlightedSearchQuery) {
    val incomingQuery = highlightedSearchQuery.trim()
    if (highlightedMessageId != null && incomingQuery.isNotEmpty()) {
      localSearchQuery = incomingQuery
      isLocalSearchOpen = true
    }
  }

  LaunchedEffect(cleanSearchQuery, matchedMessageIds.size, highlightedMessageId) {
    if (cleanSearchQuery.isNotEmpty() && matchedMessageIds.isNotEmpty()) {
      val explicitCursor = highlightedMessageId?.let { target -> matchedMessageIds.indexOf(target) } ?: -1
      val resolvedCursor = if (explicitCursor >= 0) explicitCursor else matchedMessageIds.lastIndex
      activeSearchMatchCursor = resolvedCursor
      val targetId = matchedMessageIds[resolvedCursor]
      val targetIdx = displayedMsgList.indexOfFirst { it.raw.id == targetId }
      if (targetIdx >= 0) {
        listState.animateScrollToItem(targetIdx)
      }
    } else {
      activeSearchMatchCursor = 0
    }
  }

  LaunchedEffect(chatRoom.id, msgList.size, highlightedMessageId) {
    val targetId = highlightedMessageId
    if (targetId != null && msgList.isNotEmpty()) {
      val targetIndex = displayedMsgList.indexOfFirst { it.raw.id == targetId }
      if (targetIndex >= 0) {
        listState.animateScrollToItem(targetIndex)
        activePulseMessageId = targetId
        kotlinx.coroutines.delay(2500L)
        activePulseMessageId = null
        onClearHighlight()
      }
    } else if (!didInitialScroll && msgList.isNotEmpty()) {
      listState.scrollToItem(displayedMsgList.lastIndex.coerceAtLeast(0))
      didInitialScroll = true
      previousMessageCount = msgList.size
    } else if (msgList.size > previousMessageCount) {
      val newestMine = msgList.lastOrNull()?.raw?.senderId == currentUserId
      if ((isNearBottom || newestMine) && !isLocalSearchOpen && displayedMsgList.isNotEmpty()) {
        listState.animateScrollToItem(displayedMsgList.lastIndex)
      }
      previousMessageCount = msgList.size
    } else {
      previousMessageCount = msgList.size
    }
  }

  LaunchedEffect(aiStreamState) {
    if (chatRoom.parsedType == ChatType.AI &&
      (aiStreamState is AiStreamState.Thinking || aiStreamState is AiStreamState.Streaming) &&
      isNearBottom &&
      displayedMsgList.isNotEmpty()
    ) {
      listState.scrollToItem(displayedMsgList.size)
    }
  }

  val isDirectScreen = chatRoom.parsedType == ChatType.DIRECT
  val useDirectLiquidGlass = isDirectScreen && LocalNovaLiquidGlassEnabled.current
  val edgeSwipeModifier = if (showBackButton) {
    Modifier.pointerInput(chatRoom.id, showBackButton) {
      val edgeWidthPx = 36.dp.toPx()
      val backThresholdPx = 76.dp.toPx()
      awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (down.position.x > edgeWidthPx) return@awaitEachGesture
        var totalDx = 0f
        var totalDy = 0f
        var triggered = false
        while (true) {
          val event = awaitPointerEvent()
          val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
          if (change == null || !change.pressed) break
          val dx = change.position.x - change.previousPosition.x
          val dy = change.position.y - change.previousPosition.y
          totalDx += dx
          totalDy += dy
          if (totalDx > backThresholdPx && kotlin.math.abs(totalDx) > kotlin.math.abs(totalDy) * 1.35f) {
            change.consume()
            triggered = true
            break
          }
          if (kotlin.math.abs(totalDy) > 48f && kotlin.math.abs(totalDy) > kotlin.math.abs(totalDx)) {
            break
          }
        }
        if (triggered) {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onBack()
        }
      }
    }
  } else {
    Modifier
  }
  Box(
    modifier = modifier
      .fillMaxSize()
      .then(
        if (useDirectLiquidGlass) {
          Modifier.novaGlassAmbientBackground(
            primaryGlowAlpha = 0.16f,
            secondaryGlowAlpha = 0.13f,
            tertiaryGlowAlpha = 0.10f,
          )
        } else {
          Modifier
        },
      )
      .then(edgeSwipeModifier),
  ) {
    if (isDirectScreen) {
      ChatWallpaperBackgroundLayer(
        wallpaperRaw = resolvedWallpaperRaw,
        customImagePath = effectiveWallpaperImagePath,
        dimPercent = defaultWallpaperDimPercent,
        pattern = wallpaperPattern,
        patternOpacity = patternOpacity,
        defaultTheme = defaultWallpaperTheme,
        isDarkTheme = isDarkTheme,
        primaryColor = MaterialTheme.colorScheme.primary,
        detailLevel = perfConfig.wallpaperPatternDetailLevel,
        modifier = Modifier
          .matchParentSize(),
      )
    }
  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = if (isDirectScreen) Color.Transparent else MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        modifier = if (useDirectLiquidGlass) {
          Modifier
            .novaLiquidGlassSheen(accentColor = MaterialTheme.colorScheme.primary, intensity = 0.48f)
            .testTag("direct_chat_liquid_glass_header")
        } else {
          Modifier
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = when {
            useDirectLiquidGlass -> MaterialTheme.colorScheme.surface.copy(alpha = if (isDarkTheme) 0.28f else 0.48f)
            isDirectScreen -> MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
            else -> MaterialTheme.colorScheme.surface
          },
        ),
        navigationIcon = {
          if (showBackButton) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
            }
          }
        },
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable {
              if (isDirectScreen) showDirectHubSheet = true
              else showSecurityAndPrefsDialog = true
            },
          ) {
            val roomDisplayTitle = resolvedRoomDisplayTitle
            val roomStatus = when (chatRoom.parsedType) {
              ChatType.AI -> UserStatus.ONLINE
              ChatType.DIRECT -> peerProfile?.parsedStatus ?: UserStatus.ONLINE
              else -> null
            }
            NovaAvatar(
              displayName = roomDisplayTitle,
              avatarUrl = peerProfile?.avatarUrl.orEmpty(),
              avatarPreset = peerProfile?.avatarPreset?.takeIf { isDirectScreen && it.isNotBlank() } ?: chatRoom.avatarPreset,
              status = roomStatus,
              isOnline = if (isDirectScreen) {
                peerProfile?.isOnlineVisibleTo(
                  viewerUid = currentUserId,
                  isViewerContact = peerProfile.userId in directContactUids,
                  viewerSharesLastSeen = viewerSharesLastSeen,
                ) ?: true
              } else {
                true
              },
              showStatusBadge = roomStatus != null,
              avatarAnimation = when {
                !animatedAvatarsEnabled -> AvatarAnimationStyle.NONE
                chatRoom.parsedType == ChatType.AI -> AvatarAnimationStyle.AURORA_WAVE
                else -> peerProfile?.parsedAvatarAnimation ?: AvatarAnimationStyle.NONE
              },
              animatePulse = animatedAvatarsEnabled && perfConfig.enablePulseAnimations,
              size = if (isDirectScreen) 40.dp else 38.dp,
              modifier = Modifier
                .clip(CircleShape)
                .clickable {
                  if (isDirectScreen) showDirectHubSheet = true
                  else if (peerProfile != null) onInspectUser(peerProfile)
                  else showSecurityAndPrefsDialog = true
                },
            )
            Spacer(modifier = Modifier.width(if (isDirectScreen) 12.dp else 10.dp))
            Column {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = roomDisplayTitle,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f, fill = false),
                )
                if (!isNetworkAvailable) {
                  NetworkStatusHeaderBadge(
                    isOnline = false,
                    compact = true,
                    onClick = onRefreshNetworkStatus,
                    badgeTestTag = "chat_header_network_status",
                  )
                }
              }
              val activeTyping = typingIndicatorLabel?.takeIf { it.isNotBlank() }
              val subtitleText = if (!isNetworkAvailable) {
                "Нет сети • Офлайн"
              } else if (activeTyping != null) {
                activeTyping
              } else {
                when (chatRoom.parsedType) {
                  ChatType.AI -> "SpeakAI • В сети"
                  ChatType.CHANNEL -> {
                    val privacy = if (chatRoom.publicRoom) "Публичный канал" else "Приватный канал"
                    val uname = chatRoom.displayUsername.takeIf { it.isNotBlank() }
                    if (uname != null) "$privacy • $uname" else privacy
                  }
                  ChatType.GROUP -> {
                    val uname = chatRoom.displayUsername.takeIf { it.isNotBlank() }
                    val count = "${chatRoom.memberUids.size} уч."
                    if (uname != null) "$count • $uname" else count
                  }
                  ChatType.DIRECT -> {
                    val presence = if (peerProfile != null) {
                      peerProfile.customStatus.takeIf { it.isNotBlank() }
                        ?: peerProfile.presenceLabelForViewer(
                          viewerUid = currentUserId,
                          isViewerContact = peerProfile.userId in directContactUids,
                          viewerSharesLastSeen = viewerSharesLastSeen,
                        )
                    } else {
                      "личный чат"
                    }
                    if (selfDestructSec > 0) {
                      "🛡️ ${NovaSelfDestructFormatter.formatDuration(selfDestructSec)} • $presence"
                    } else {
                      presence
                    }
                  }
                }
              }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                if (isNetworkAvailable) {
                  NetworkStatusHeaderBadge(
                    isOnline = true,
                    compact = true,
                    onClick = null,
                    badgeTestTag = "chat_header_network_status",
                  )
                }
                Text(
                  text = subtitleText,
                  style = MaterialTheme.typography.labelSmall,
                  color = when {
                    !isNetworkAvailable -> MaterialTheme.colorScheme.error
                    activeTyping != null -> NovaCyan
                    isDirectScreen && selfDestructSec > 0 -> NovaCyan
                    isDirectScreen && peerProfile?.isOnlineVisibleTo(
                      viewerUid = currentUserId,
                      isViewerContact = peerProfile.userId in directContactUids,
                      viewerSharesLastSeen = viewerSharesLastSeen,
                    ) == true -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                  },
                  fontWeight = if (!isNetworkAvailable || activeTyping != null || (isDirectScreen && selfDestructSec > 0)) {
                    FontWeight.SemiBold
                  } else {
                    FontWeight.Normal
                  },
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        },
        actions = {
          if (!isDirectScreen && chatRoom.parsedType == ChatType.DIRECT) {
            IconButton(
              onClick = { showSelfDestructDialog = true },
              modifier = Modifier.testTag("self_destruct_timer_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Timer,
                contentDescription = "Таймер самоуничтожения сообщений",
                tint = if (selfDestructSec > 0) NovaCyan else MaterialTheme.colorScheme.onSurface,
              )
            }
          }
          if (chatRoom.parsedType == ChatType.DIRECT || chatRoom.parsedType == ChatType.GROUP) {
            IconButton(
              onClick = { showCustomizationSheet = true },
              modifier = Modifier.testTag("chat_wallpaper_header_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Palette,
                contentDescription = "Обои, градиенты и паттерн чата",
                tint = if (showCustomizationSheet) NovaCyan else MaterialTheme.colorScheme.onSurface,
              )
            }
          }
          if (isDirectScreen && peerProfile != null) {
            IconButton(
              onClick = { onStartCall(peerProfile, false) },
              modifier = Modifier.testTag("chat_voice_call_button"),
            ) {
              Icon(Icons.Filled.Call, contentDescription = "Аудиозвонок")
            }
          }
          if (chatRoom.parsedType == ChatType.GROUP || chatRoom.parsedType == ChatType.CHANNEL) {
            val isChannelRoom = chatRoom.parsedType == ChatType.CHANNEL
            val groupCallLive = activeGroupCall != null &&
              (activeGroupCall.parsedStatus == CallStatus.ACTIVE || activeGroupCall.parsedStatus == CallStatus.RINGING)
            IconButton(
              onClick = {
                if (groupCallLive && currentUserId in activeGroupCall!!.resolvedActiveParticipantUids) {
                  onOpenActiveGroupCall()
                } else {
                  onStartOrJoinGroupCall()
                }
              },
              modifier = Modifier.testTag("chat_group_call_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Call,
                contentDescription = when {
                  isChannelRoom && groupCallLive -> "Аудиоэфир активен"
                  isChannelRoom -> "Начать аудиоэфир"
                  groupCallLive -> "Голосовой чат активен"
                  else -> "Голосовой чат"
                },
                tint = if (groupCallLive) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurface,
              )
            }
          }
          if (chatRoom.parsedType == ChatType.GROUP || chatRoom.parsedType == ChatType.CHANNEL) {
            IconButton(
              onClick = { showGroupMembersSheet = true },
              modifier = Modifier.testTag("room_info_links_button"),
            ) {
              Icon(
                imageVector = if (chatRoom.parsedType == ChatType.GROUP) Icons.Filled.GroupAdd else Icons.Filled.Link,
                contentDescription = if (chatRoom.parsedType == ChatType.GROUP) {
                  "Участники, ссылки и @username"
                } else {
                  "Ссылки и @username канала"
                },
              )
            }
          }
          // Media grid and bookmarks are cleanly accessible from the overflow menu for all chat types
          IconButton(
            onClick = {
              isLocalSearchOpen = !isLocalSearchOpen
              if (!isLocalSearchOpen) {
                localSearchQuery = ""
                localSearchFilterOnly = false
              }
            },
            modifier = Modifier.testTag("chat_local_search_button"),
          ) {
            Icon(
              imageVector = if (isLocalSearchOpen) Icons.Filled.Close else Icons.Filled.Search,
              contentDescription = if (isLocalSearchOpen) "Закрыть поиск" else "Поиск в чате",
              tint = if (isLocalSearchOpen) NovaCyan else MaterialTheme.colorScheme.onSurface,
            )
          }
          Box {
            IconButton(
              onClick = { showTopOverflowMenu = true },
              modifier = Modifier.testTag("chat_overflow_menu_button"),
            ) {
              Icon(Icons.Filled.MoreVert, contentDescription = "Меню чата")
            }
            DropdownMenu(
              expanded = showTopOverflowMenu,
              onDismissRequest = { showTopOverflowMenu = false },
            ) {
              if (isDirectScreen) {
                DropdownMenuItem(
                  text = { Text("Профиль чата, заметка и E2EE") },
                  leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null, tint = NovaCyan) },
                  onClick = {
                    showTopOverflowMenu = false
                    showDirectHubSheet = true
                  },
                  modifier = Modifier.testTag("menu_direct_chat_hub"),
                )
                DropdownMenuItem(
                  text = {
                    Text(
                      if (selfDestructSec > 0) {
                        "Таймер (${NovaSelfDestructFormatter.formatDuration(selfDestructSec)})"
                      } else {
                        "Таймер самоуничтожения"
                      },
                    )
                  },
                  leadingIcon = { Icon(Icons.Filled.Timer, contentDescription = null, tint = NovaCyan) },
                  onClick = {
                    showTopOverflowMenu = false
                    showSelfDestructDialog = true
                  },
                  modifier = Modifier.testTag("self_destruct_timer_button"),
                )
                DropdownMenuItem(
                  text = {
                    Text(
                      if (bookmarkedMessageIds.isNotEmpty()) {
                        "Закладки (${bookmarkedMessageIds.size})"
                      } else {
                        "Закладки и сниппеты"
                      },
                    )
                  },
                  leadingIcon = {
                    Icon(
                      imageVector = if (bookmarkedMessageIds.isNotEmpty()) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                      contentDescription = null,
                      tint = NovaCyan,
                    )
                  },
                  onClick = {
                    showTopOverflowMenu = false
                    showBookmarksSheet = true
                  },
                  modifier = Modifier.testTag("menu_chat_bookmarks"),
                )
              }
              if (chatRoom.parsedType == ChatType.GROUP || chatRoom.parsedType == ChatType.CHANNEL) {
                DropdownMenuItem(
                  text = { Text("Ссылки и @username") },
                  leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null, tint = NovaCyan) },
                  onClick = {
                    showTopOverflowMenu = false
                    showGroupMembersSheet = true
                  },
                  modifier = Modifier.testTag("menu_room_links"),
                )
                DropdownMenuItem(
                  text = {
                    Text(
                      if (bookmarkedMessageIds.isNotEmpty()) {
                        "Закладки (${bookmarkedMessageIds.size})"
                      } else {
                        "Закладки и сниппеты"
                      },
                    )
                  },
                  leadingIcon = {
                    Icon(
                      imageVector = if (bookmarkedMessageIds.isNotEmpty()) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                      contentDescription = null,
                      tint = NovaCyan,
                    )
                  },
                  onClick = {
                    showTopOverflowMenu = false
                    showBookmarksSheet = true
                  },
                  modifier = Modifier.testTag("menu_chat_bookmarks"),
                )
              }
              DropdownMenuItem(
                text = { Text("Медиа, файлы и ссылки (${sharedMediaMessages.size})") },
                leadingIcon = { Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = NovaCyan) },
                onClick = {
                  showTopOverflowMenu = false
                  showMediaGridViewer = true
                },
                modifier = Modifier.testTag("menu_media_grid"),
              )
              if (canPostInRoom && chatRoom.parsedType != ChatType.AI) {
                DropdownMenuItem(
                  text = { Text("Создать опрос") },
                  leadingIcon = { Icon(Icons.Filled.Poll, contentDescription = null, tint = NovaCyan) },
                  onClick = {
                    showTopOverflowMenu = false
                    pollDialogInitialTemplate = null
                    showCreatePollDialog = true
                  },
                  modifier = Modifier.testTag("menu_create_poll"),
                )
                if (isGroupOrChannelRoom) {
                  DropdownMenuItem(
                    text = { Text("Шаблоны опросов") },
                    leadingIcon = { Icon(Icons.Filled.Poll, contentDescription = null, tint = Color(0xFFF59E0B)) },
                    onClick = {
                      showTopOverflowMenu = false
                      showPollTemplatesSheet = true
                    },
                    modifier = Modifier.testTag("menu_poll_templates"),
                  )
                }
                DropdownMenuItem(
                  text = { Text("Мини-игры в чате") },
                  leadingIcon = { Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = Color(0xFF10B981)) },
                  onClick = {
                    showTopOverflowMenu = false
                    showMiniGamesHubSheet = true
                  },
                  modifier = Modifier.testTag("menu_chat_mini_games"),
                )
              }
              if (canPostInRoom) {
                DropdownMenuItem(
                  text = { Text(if (showQuickToolsStrip) "Скрыть панель фишек ⚡" else "Фишки текста и кубик ⚡") },
                  leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = NovaCyan) },
                  onClick = {
                    showTopOverflowMenu = false
                    showQuickToolsStrip = !showQuickToolsStrip
                  },
                  modifier = Modifier.testTag("menu_chat_quick_tools"),
                )
              }
              DropdownMenuItem(
                text = { Text("Статистика чата") },
                leadingIcon = { Icon(Icons.Filled.Analytics, contentDescription = null, tint = NovaCyan) },
                onClick = {
                  showTopOverflowMenu = false
                  showChatAnalyticsDialog = true
                },
                modifier = Modifier.testTag("menu_chat_analytics"),
              )
              DropdownMenuItem(
                text = { Text("Оформление чата") },
                leadingIcon = { Icon(Icons.Filled.Palette, contentDescription = null) },
                onClick = {
                  showTopOverflowMenu = false
                  showCustomizationSheet = true
                },
                modifier = Modifier.testTag("chat_customize_button"),
              )
              DropdownMenuItem(
                text = { Text("Перевод: ${translationLanguage.flagEmoji} ${translationLanguage.nativeName}") },
                leadingIcon = { Icon(Icons.Filled.Translate, contentDescription = null, tint = NovaCyan) },
                onClick = {
                  showTopOverflowMenu = false
                  chatLanguagePickerMode = "TRANSLATION"
                },
                modifier = Modifier.testTag("menu_chat_translation_language"),
              )
              DropdownMenuItem(
                text = {
                  Text(
                    if (autoTranslateIncomingMessages) "Автоперевод входящих: ВКЛ"
                    else "Автоперевод входящих: ВЫКЛ",
                  )
                },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Filled.Language,
                    contentDescription = null,
                    tint = if (autoTranslateIncomingMessages) NovaCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                onClick = {
                  showTopOverflowMenu = false
                  onSetAutoTranslateIncomingMessages(!autoTranslateIncomingMessages)
                },
                modifier = Modifier.testTag("menu_chat_auto_translate"),
              )
              DropdownMenuItem(
                text = { Text(if (isMuted) "Включить уведомления" else "Отключить уведомления") },
                leadingIcon = {
                  Icon(
                    imageVector = if (isMuted) Icons.Filled.Notifications else Icons.Filled.NotificationsOff,
                    contentDescription = null,
                  )
                },
                onClick = {
                  showTopOverflowMenu = false
                  onToggleMute()
                },
                modifier = Modifier.testTag("chat_mute_toggle"),
              )
              DropdownMenuItem(
                text = { Text("Шифрование и настройки") },
                leadingIcon = { Icon(Icons.Filled.Security, contentDescription = null) },
                onClick = {
                  showTopOverflowMenu = false
                  showSecurityAndPrefsDialog = true
                },
              )
              DropdownMenuItem(
                text = { Text("Экспорт истории (PDF / TXT / JSON)") },
                leadingIcon = { Icon(Icons.Filled.Download, contentDescription = null, tint = NovaCyan) },
                onClick = {
                  showTopOverflowMenu = false
                  showExportDialog = true
                },
                modifier = Modifier.testTag("chat_export_menu_item"),
              )
              if (chatRoom.parsedType != ChatType.AI) {
                DropdownMenuItem(
                  text = {
                    Text(
                      if (isBiometricallyLocked) "Снять блокировку биометрией"
                      else "Заблокировать биометрией",
                    )
                  },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Filled.Fingerprint,
                      contentDescription = null,
                      tint = if (isBiometricallyLocked) MaterialTheme.colorScheme.error else NovaCyan,
                    )
                  },
                  onClick = {
                    showTopOverflowMenu = false
                    val wantLock = !isBiometricallyLocked
                    NovaBiometricManager.authenticate(
                      context = context,
                      title = if (wantLock) "Защитить чат биометрией" else "Снять защиту чата",
                      subtitle = if (wantLock) {
                        "Подтвердите личность для блокировки «$resolvedRoomDisplayTitle»"
                      } else {
                        "Подтвердите личность для снятия защиты с «$resolvedRoomDisplayTitle»"
                      },
                      negativeButtonText = "Отмена",
                      allowDeviceCredentialFallback = true,
                      onSuccess = {
                        biometricGateError = null
                        onToggleChatBiometricLock(wantLock)
                      },
                      onError = { _, msg ->
                        if (msg.isNotBlank()) biometricGateError = msg
                      },
                    )
                  },
                  modifier = Modifier.testTag("chat_biometric_lock_toggle"),
                )
              }
              if (chatRoom.parsedType != ChatType.AI) {
                DropdownMenuItem(
                  text = {
                    Text(
                      when (chatRoom.parsedType) {
                        ChatType.CHANNEL -> "Выйти из канала"
                        ChatType.GROUP -> "Выйти из группы"
                        else -> "Выйти из чата"
                      },
                    )
                  },
                  leadingIcon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null) },
                  onClick = {
                    showTopOverflowMenu = false
                    showLeaveGroupConfirm = true
                  },
                )
              }
              val canDeleteRoom =
                chatRoom.parsedType == ChatType.DIRECT || chatRoom.ownerId == currentUserId
              if (canDeleteRoom && chatRoom.parsedType != ChatType.AI) {
                DropdownMenuItem(
                  text = {
                    Text(
                      when (chatRoom.parsedType) {
                        ChatType.CHANNEL -> "Удалить канал"
                        ChatType.GROUP -> "Удалить группу"
                        else -> "Удалить чат"
                      },
                      color = MaterialTheme.colorScheme.error,
                    )
                  },
                  leadingIcon = {
                    Icon(
                      Icons.Filled.Delete,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.error,
                    )
                  },
                  onClick = {
                    showTopOverflowMenu = false
                    showDeleteChatConfirm = true
                  },
                )
              }
            }
          }
        },
      )
    },
    bottomBar = {
      Surface(
        color = if (isDirectScreen) Color.Transparent else MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          if (!isDirectScreen) {
            HorizontalDivider(
              thickness = 0.5.dp,
              color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
            )
          }
        val composerInsetModifier = Modifier
          .fillMaxWidth()
          .windowInsetsPadding(
            WindowInsets.safeDrawing
              .union(WindowInsets.ime)
              .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
          )
          .padding(bottom = if (isDirectScreen) 10.dp else 4.dp)
        if (canPostInRoom) {
          Column(modifier = composerInsetModifier) {
            AnimatedVisibility(visible = showMicPermissionDeniedHint) {
              Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "Разрешите доступ к микрофону для записи голосовых сообщений",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f),
                  )
                  TextButton(onClick = { showMicPermissionDeniedHint = false }) {
                    Text("ОК")
                  }
                }
              }
            }

            AnimatedVisibility(visible = !typingIndicatorLabel.isNullOrBlank()) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 16.dp, vertical = 4.dp)
                  .testTag("typing_indicator_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                val typingPulse = rememberInfiniteTransition(label = "typing_pulse")
                val dotAlpha by typingPulse.animateFloat(
                  initialValue = 0.25f,
                  targetValue = 1f,
                  animationSpec = infiniteRepeatable(
                    animation = tween(550, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                  ),
                  label = "typing_dot_alpha",
                )
                Box(
                  modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(NovaCyan.copy(alpha = dotAlpha)),
                )
                Text(
                  text = typingIndicatorLabel.orEmpty(),
                  style = MaterialTheme.typography.labelMedium,
                  color = NovaCyan,
                  fontWeight = FontWeight.Medium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            AnimatedVisibility(visible = isSendingMedia || isSendingVoice) {
              Column(modifier = Modifier.fillMaxWidth()) {
                LinearProgressIndicator(
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("media_upload_progress"),
                )
                Text(
                  text = when {
                    isSendingMedia && encryptMessagesEnabled -> "Шифрование AES-256-GCM и отправка вложения..."
                    isSendingMedia -> "Отправка медиа или GIF..."
                    encryptMessagesEnabled -> "Шифрование и отправка голосового..."
                    else -> "Отправка голосового сообщения..."
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                )
              }
            }

            AnimatedVisibility(
              visible = (editingMsg != null || replyingToMsg != null) && !voiceRecordingState.isRecording,
              enter = NovaMotion.chipBarEnter(),
              exit = NovaMotion.chipBarExit(),
            ) {
              val isEdit = editingMsg != null
              val previewMsg = editingMsg ?: replyingToMsg
              if (previewMsg != null) {
                val previewLine = when (MessageType.fromRaw(previewMsg.raw.messageType)) {
                  MessageType.POLL -> "📊 ${NovaPollMetadataCodec.displayQuestion(previewMsg.text, previewMsg.raw.pollQuestion)}"
                  MessageType.VOICE -> "🎤 Голосовое сообщение"
                  MessageType.IMAGE -> if (previewMsg.raw.isGifMessage) "GIF" else "📷 Фото"
                  MessageType.VIDEO -> "🎬 Видео"
                  MessageType.VIDEO_NOTE -> "⭕ Видеокружок"
                  MessageType.FILE -> "📎 ${previewMsg.raw.mediaFileName.ifBlank { "Файл" }}"
                  MessageType.STICKER ->
                    if (NovaStickerPackShareCodec.isSharedPackToken(previewMsg.raw.stickerId)) "🎁 Стикерпак"
                    else "🎭 Стикер"
                  MessageType.GAME -> previewMsg.text.ifBlank { "🎮 Мини-игра в чате" }
                  else -> previewMsg.text
                }.trim()
                Surface(
                  color = if (isDirectScreen) {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)
                  } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                  },
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .testTag(if (isEdit) "composer_edit_bar" else "composer_reply_bar"),
                ) {
                  Row(
                    modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Box(
                      modifier = Modifier
                        .width(3.dp)
                        .height(30.dp)
                        .clip(RoundedCornerShape(50))
                        .background(NovaCyan),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Icon(
                      imageVector = if (isEdit) Icons.Filled.Edit else Icons.AutoMirrored.Filled.Reply,
                      contentDescription = null,
                      tint = NovaCyan,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = if (isEdit) "Редактирование сообщения"
                        else "Ответ • ${previewMsg.raw.senderName.ifBlank { "Пользователь" }}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = NovaCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = previewLine.ifBlank { "Сообщение" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    IconButton(
                      onClick = {
                        if (editingMsg != null) {
                          editingMsg = null
                          setInputTextValue("")
                          onDraftChanged("")
                        }
                        replyingToMsg = null
                      },
                      modifier = Modifier.testTag("cancel_reply_edit_button"),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Отменить",
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }
              }
            }

            AnimatedVisibility(
              visible = scheduledMessages.isNotEmpty() && chatRoom.parsedType != ChatType.AI && !voiceRecordingState.isRecording,
              enter = NovaMotion.chipBarEnter(),
              exit = NovaMotion.chipBarExit(),
            ) {
              val nextTask = scheduledMessages.minByOrNull { it.scheduledAtMillis }
              val nextTimeLabel = remember(nextTask?.scheduledAtMillis) {
                nextTask?.let {
                  SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date(it.scheduledAtMillis))
                }.orEmpty()
              }
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 4.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { showScheduledSheet = true }
                  .testTag("chat_scheduled_badge"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = "Отложенные сообщения",
                    tint = NovaCyan,
                    modifier = Modifier.size(18.dp),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Отложенные сообщения (${scheduledMessages.size})",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    if (nextTask != null) {
                      Text(
                        text = "$nextTimeLabel • ${nextTask.text}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                  Text(
                    text = "Список",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = NovaCyan,
                  )
                }
              }
            }

            AnimatedVisibility(
              visible = chatRoom.parsedType == ChatType.DIRECT && selfDestructSec > 0 && !voiceRecordingState.isRecording,
              enter = NovaMotion.chipBarEnter(),
              exit = NovaMotion.chipBarExit(),
            ) {
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, NovaCyan.copy(alpha = 0.45f)),
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 4.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .clickable { showSelfDestructDialog = true }
                  .testTag("self_destruct_active_banner"),
              ) {
                Row(
                  modifier = Modifier.padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Security,
                    contentDescription = "Секретный чат",
                    tint = NovaCyan,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = buildString {
                      append("Секретный чат • ")
                      append(NovaSelfDestructFormatter.formatDuration(selfDestructSec))
                      if (secretScreenProtectionEnabled) append(" • Экран защищён")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  IconButton(
                    onClick = { onSetSelfDestructSec(0) },
                    modifier = Modifier.testTag("self_destruct_disable_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Close,
                      contentDescription = "Выключить таймер самоуничтожения",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }

            AnimatedVisibility(
              visible = editingMsg == null && inputText.isNotBlank() && !voiceRecordingState.isRecording,
              enter = NovaMotion.chipBarEnter(),
              exit = NovaMotion.chipBarExit(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 0.dp)
                  .testTag("composer_draft_indicator"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = "Черновик • не отправлено",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.error,
                  )
                }
                Row(
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                      setInputTextValue("")
                      onDraftChanged("")
                      onMessageInputChanged("")
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("clear_draft_button"),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Очистить черновик",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = "Убрать",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            val hasText = inputText.isNotBlank()
            val canSendText = hasText && !isSendingMedia && !isSendingVoice
            val submitCurrentInput: () -> Unit = {
              if (canSendText) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val textToSend = inputText
                val currentEditTarget = editingMsg
                setInputTextValue("")
                isComposerHubExpanded = false
                if (currentEditTarget != null) {
                  editingMsg = null
                  onEditMessage(currentEditTarget, textToSend)
                } else {
                  onDraftChanged("")
                  val replyTarget = replyingToMsg
                  replyingToMsg = null
                  if (replyTarget != null) {
                    onReplySendMessage(textToSend, replyTarget)
                  } else {
                    onSendMessage(textToSend)
                  }
                }
              }
            }
            if (toneRewriteState.isVisible && !voiceRecordingState.isRecording) {
              ChatToneRewriteBar(
                state = toneRewriteState,
                onSelectStyle = { style ->
                  val source = (toneRewriteState.originalDraft ?: inputFieldValue.text).trim()
                  if (source.length < 4) {
                    toneRewriteState = toneRewriteState.copy(
                      errorMessage = "Введите хотя бы несколько слов для перефразирования.",
                    )
                    return@ChatToneRewriteBar
                  }
                  toneRewriteState = toneRewriteState.copy(
                    isLoading = true,
                    activeStyle = style,
                    originalDraft = toneRewriteState.originalDraft ?: inputFieldValue.text,
                    errorMessage = null,
                  )
                  scope.launch {
                    val result = withContext(Dispatchers.IO) {
                      ChatAiReplyService.rewriteDraftTone(source, style)
                    }
                    result.fold(
                      onSuccess = { rewritten ->
                        setInputTextValue(rewritten)
                        if (editingMsg == null) onDraftChanged(rewritten)
                        onMessageInputChanged(rewritten)
                        toneRewriteState = toneRewriteState.copy(isLoading = false, errorMessage = null)
                      },
                      onFailure = { err ->
                        toneRewriteState = toneRewriteState.copy(
                          isLoading = false,
                          errorMessage = err.localizedMessage ?: "Не удалось переписать текст",
                        )
                      },
                    )
                  }
                },
                onUndoOriginal = {
                  val original = toneRewriteState.originalDraft ?: return@ChatToneRewriteBar
                  setInputTextValue(original)
                  if (editingMsg == null) onDraftChanged(original)
                  onMessageInputChanged(original)
                  toneRewriteState = toneRewriteState.copy(
                    originalDraft = null,
                    activeStyle = null,
                    errorMessage = null,
                  )
                },
                onClose = { toneRewriteState = ChatToneRewriteState() },
              )
            }
            AnimatedVisibility(
              visible = showQuickToolsStrip && !voiceRecordingState.isRecording,
              enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.96f),
              exit = fadeOut(tween(110)),
            ) {
              ChatQuickToolsStrip(
                onWrapFormat = { prefix, suffix, placeholder ->
                  val updated = NovaRichTextParser.insertFormattingToken(
                    current = inputFieldValue,
                    prefix = prefix,
                    suffix = suffix,
                    placeholder = placeholder,
                  )
                  inputFieldValue = updated
                  if (editingMsg == null) onDraftChanged(updated.text)
                  onMessageInputChanged(updated.text)
                },
                onInsertQuickPhrase = { phrase ->
                  val updated = if (inputText.isBlank()) phrase else "${inputText.trimEnd()} $phrase"
                  setInputTextValue(updated)
                  if (editingMsg == null) onDraftChanged(updated)
                  onMessageInputChanged(updated)
                },
                onSendQuickActionMessage = { actionText ->
                  onSendMessage(actionText)
                },
                currentAppFont = currentAppFont,
                onSelectAppFont = onSelectAppFont,
                onOpenPollTemplates = if (canPostInRoom && isGroupOrChannelRoom) {
                  {
                    showQuickToolsStrip = false
                    showPollTemplatesSheet = true
                  }
                } else {
                  null
                },
                onClose = { showQuickToolsStrip = false },
              )
            }
            AnimatedVisibility(
              visible = showQuickToolsStrip && canPostInRoom && isGroupOrChannelRoom && !voiceRecordingState.isRecording,
              enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.96f),
              exit = fadeOut(tween(110)),
            ) {
              PollQuickTemplateInlineBar(
                chatType = chatRoom.parsedType,
                customTemplates = customPollTemplates,
                onPickTemplate = { tpl ->
                  pollDialogInitialTemplate = tpl
                  showCreatePollDialog = true
                },
                onOpenAllTemplates = {
                  showQuickToolsStrip = false
                  showPollTemplatesSheet = true
                },
              )
            }
            ComposerHubActionDock(
              visible = isComposerHubExpanded && !voiceRecordingState.isRecording,
              activeAction = selectedHubAction,
              isFormattingOpen = showQuickToolsStrip,
              enabled = !isSendingMedia && !isSendingVoice,
              onSelectAction = { action ->
                isComposerHubExpanded = false
                selectedHubAction = action
                hubActionAnimTrigger++
                when (action) {
                  ComposerHubAction.MEDIA -> showMediaPickerSheet = true
                  ComposerHubAction.CAMERA -> showCameraCaptureDialog = true
                  ComposerHubAction.FORMATTING -> showQuickToolsStrip = !showQuickToolsStrip
                  ComposerHubAction.STICKERS -> {
                    onOpenStickerPicker()
                    showStickerPicker = true
                  }
                  ComposerHubAction.GAMES -> {
                    showMiniGamesHubSheet = true
                  }
                  ComposerHubAction.VOICE -> {
                    val hasPerm = ContextCompat.checkSelfPermission(
                      context,
                      Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPerm) {
                      showMicPermissionDeniedHint = false
                      isHoldVoiceRecording = false
                      onStartVoiceRecording()
                    } else {
                      isHoldVoiceRecording = false
                      micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                  }
                }
              },
            )
            val markdownMarkerColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
            val markdownCodeBg = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
            val markdownSpoilerBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
            val markdownVisualTransformation = remember(markdownMarkerColor, markdownCodeBg, markdownSpoilerBg) {
              NovaMarkdownVisualTransformation(
                markerColor = markdownMarkerColor,
                codeBackground = markdownCodeBg,
                spoilerBackground = markdownSpoilerBg,
              )
            }
            Surface(
              color = when {
                useDirectLiquidGlass -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (isDarkTheme) 0.30f else 0.48f)
                isDirectScreen -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
                else -> MaterialTheme.colorScheme.surfaceContainer
              },
              shape = RoundedCornerShape(if (isDirectScreen) 28.dp else 24.dp),
              border = if (useDirectLiquidGlass) {
                rememberLiquidGlassBorder(
                  accentColor = MaterialTheme.colorScheme.primary,
                  highlighted = false,
                  width = 0.75.dp,
                )
              } else {
                null
              },
              shadowElevation = if (useDirectLiquidGlass) 0.dp else if (isDirectScreen) 2.dp else 0.dp,
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isDirectScreen) 12.dp else 10.dp, vertical = if (isDirectScreen) 8.dp else 6.dp)
                .then(if (useDirectLiquidGlass) Modifier.testTag("direct_chat_liquid_glass_composer") else Modifier),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .then(
                    if (useDirectLiquidGlass) {
                      Modifier.novaLiquidGlassSheen(
                        accentColor = MaterialTheme.colorScheme.primary,
                        intensity = 0.68f,
                      )
                    } else {
                      Modifier
                    },
                  )
                  .padding(horizontal = if (isDirectScreen) 6.dp else 4.dp, vertical = if (isDirectScreen) 4.dp else 2.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                AnimatedContent(
                  targetState = voiceRecordingState.isRecording,
                  transitionSpec = {
                    (fadeIn(tween(180, easing = NovaMotion.EmphasizedDecelerate)) +
                      scaleIn(initialScale = 0.97f, animationSpec = tween(180, easing = NovaMotion.EmphasizedDecelerate))) togetherWith
                      fadeOut(tween(120, easing = NovaMotion.EmphasizedAccelerate))
                  },
                  label = "composer_voice_left_transition",
                  modifier = Modifier.weight(1f),
                ) { recording ->
                  if (recording) {
                    VoiceRecordingComposerInfo(
                      recordingState = voiceRecordingState,
                      isHoldGesture = isHoldVoiceRecording,
                      onCancel = {
                        isHoldVoiceRecording = false
                        onCancelVoiceRecording()
                      },
                    )
                  } else {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      ComposerFourSquareHubButton(
                        isExpanded = isComposerHubExpanded,
                        selectedAction = selectedHubAction,
                        actionAnimTrigger = hubActionAnimTrigger,
                        enabled = !isSendingMedia && !isSendingVoice,
                        isFormattingOpen = showQuickToolsStrip,
                        onToggleExpand = { isComposerHubExpanded = !isComposerHubExpanded },
                        modifier = Modifier.padding(start = 2.dp),
                      )

                      OutlinedTextField(
                        value = inputFieldValue,
                        onValueChange = { next ->
                          val textChanged = next.text != inputFieldValue.text
                          inputFieldValue = next
                          if (textChanged) {
                            if (editingMsg == null) {
                              onDraftChanged(next.text)
                            }
                            onMessageInputChanged(next.text)
                          }
                        },
                        visualTransformation = markdownVisualTransformation,
                        keyboardOptions = KeyboardOptions(
                          imeAction = if (sendByEnter) ImeAction.Send else ImeAction.Default,
                        ),
                        keyboardActions = KeyboardActions(
                          onSend = {
                            if (sendByEnter) submitCurrentInput()
                          },
                        ),
                        placeholder = {
                          Text(
                            text = when {
                              editingMsg != null -> "Изменить сообщение..."
                              chatRoom.parsedType == ChatType.CHANNEL -> "Пост в канал..."
                              chatRoom.parsedType == ChatType.AI -> "Спросить SpeakAI..."
                              else -> uiStrings.messageInputPlaceholder
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                          focusedContainerColor = Color.Transparent,
                          unfocusedContainerColor = Color.Transparent,
                          focusedBorderColor = Color.Transparent,
                          unfocusedBorderColor = Color.Transparent,
                        ),
                        maxLines = 4,
                        modifier = Modifier
                          .weight(1f)
                          .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.type == KeyEventType.KeyDown &&
                              keyEvent.nativeKeyEvent.repeatCount == 0 &&
                              (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter)
                            ) {
                              when {
                                keyEvent.isCtrlPressed -> {
                                  submitCurrentInput()
                                  true
                                }
                                sendByEnter && !keyEvent.isShiftPressed -> {
                                  submitCurrentInput()
                                  true
                                }
                                else -> false
                              }
                            } else {
                              false
                            }
                          }
                          .testTag("chat_message_input"),
                      )

                      if (inputFieldValue.text.trim().length >= 4 && !voiceRecordingState.isRecording) {
                        IconButton(
                          onClick = {
                            toneRewriteState = if (toneRewriteState.isVisible) {
                              ChatToneRewriteState()
                            } else {
                              ChatToneRewriteState(isVisible = true)
                            }
                          },
                          enabled = !isSendingMedia && !isSendingVoice,
                          modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_tone_rewrite_button"),
                        ) {
                          Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Изменить тон сообщения ИИ",
                            tint = if (toneRewriteState.isVisible) NovaCyan
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                          )
                        }
                      }
                    }
                  }
                }

                AnimatedContent(
                  targetState = hasText || editingMsg != null,
                  transitionSpec = {
                    (scaleIn(initialScale = 0.72f, animationSpec = NovaMotion.discordPopSpring()) +
                      fadeIn(NovaMotion.standardTween(130))) togetherWith
                      (scaleOut(targetScale = 0.72f, animationSpec = NovaMotion.exitTween(100)) +
                        fadeOut(NovaMotion.exitTween(100)))
                  },
                  label = "composer_mic_send_morph",
                ) { showSend ->
                  if (showSend) {
                    val sendInteraction = remember { MutableInteractionSource() }
                    val currentEditTarget = editingMsg
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      if (currentEditTarget == null && chatRoom.parsedType != ChatType.AI) {
                        IconButton(
                          onClick = { showScheduleDialog = true },
                          enabled = canSendText,
                          modifier = Modifier.testTag("schedule_message_button"),
                        ) {
                          Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = "Запланировать отправку",
                            tint = NovaCyan,
                            modifier = Modifier.size(20.dp),
                          )
                        }
                      }
                      IconButton(
                        onClick = submitCurrentInput,
                        enabled = canSendText,
                        interactionSource = sendInteraction,
                        modifier = Modifier
                          .size(48.dp)
                          .discordPressScale(sendInteraction, pressedScale = 0.90f)
                          .clip(CircleShape)
                          .background(MaterialTheme.colorScheme.primary)
                          .testTag("chat_send_button"),
                      ) {
                        Icon(
                          imageVector = if (currentEditTarget != null) Icons.Filled.Check else Icons.AutoMirrored.Filled.Send,
                          contentDescription = if (currentEditTarget != null) "Сохранить изменения" else "Отправить сообщение",
                          tint = MaterialTheme.colorScheme.onPrimary,
                          modifier = Modifier.size(20.dp),
                        )
                      }
                    }
                  } else if (voiceRecordingState.isRecording && !isHoldVoiceRecording) {
                    IconButton(
                      onClick = { onStopAndSendVoiceRecording() },
                      modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("voice_record_send_button"),
                    ) {
                      Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Отправить зашифрованное голосовое",
                        tint = MaterialTheme.colorScheme.onPrimary,
                      )
                    }
                  } else {
                    val micEnabled = !isSendingMedia && !isSendingVoice
                    Box(
                      contentAlignment = Alignment.Center,
                      modifier = Modifier
                        .size(48.dp)
                        .graphicsLayer {
                          val s = if (isHoldVoiceRecording) 1.24f else 1f
                          scaleX = s
                          scaleY = s
                        }
                        .clip(CircleShape)
                        .background(
                          if (isHoldVoiceRecording) Color(0xFFEF4444) else Color.Transparent,
                        )
                        .pointerInput(micEnabled, composerVideoNoteMode) {
                          if (!micEnabled) return@pointerInput
                          awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var liftedEarly = false
                            var lastEventUptime = down.uptimeMillis
                            var totalDragX = 0f

                            val waitedUp = withTimeoutOrNull(260L) {
                              while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                if (change != null) {
                                  lastEventUptime = maxOf(lastEventUptime, change.uptimeMillis)
                                }
                                if (change == null || !change.pressed) {
                                  liftedEarly = true
                                  break
                                }
                              }
                              true
                            }

                            if (waitedUp == true && liftedEarly) {
                              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                              composerVideoNoteMode = !composerVideoNoteMode
                              return@awaitEachGesture
                            }

                            if (composerVideoNoteMode) {
                              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                              showVideoNoteRecorder = true
                              return@awaitEachGesture
                            }

                            val hasPerm = ContextCompat.checkSelfPermission(
                              context,
                              Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!hasPerm) {
                              micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                              return@awaitEachGesture
                            }

                            var cancelledBySwipe = false
                            var lockedHandsFree = false
                            var totalDragY = 0f
                            isHoldVoiceRecording = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onStartVoiceRecording()

                            while (true) {
                              val event = awaitPointerEvent()
                              val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                              if (change != null) {
                                lastEventUptime = maxOf(lastEventUptime, change.uptimeMillis)
                              }
                              if (change == null || !change.pressed) {
                                break
                              }
                              val deltaX = change.position.x - change.previousPosition.x
                              val deltaY = change.position.y - change.previousPosition.y
                              totalDragX += deltaX
                              totalDragY += deltaY
                              if (totalDragX < -130f) {
                                cancelledBySwipe = true
                                isHoldVoiceRecording = false
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCancelVoiceRecording()
                                break
                              }
                              if (totalDragY < -90f) {
                                lockedHandsFree = true
                                isHoldVoiceRecording = false
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                break
                              }
                            }

                            if (!cancelledBySwipe && !lockedHandsFree) {
                              isHoldVoiceRecording = false
                              onStopAndSendVoiceRecording()
                            }
                          }
                        }
                        .testTag(if (composerVideoNoteMode) "video_note_start_button" else "voice_record_start_button"),
                    ) {
                      AnimatedContent(
                        targetState = composerVideoNoteMode,
                        transitionSpec = {
                          (scaleIn(initialScale = 0.72f, animationSpec = NovaMotion.discordPopSpring()) + fadeIn(tween(120))) togetherWith
                            (scaleOut(targetScale = 0.72f, animationSpec = tween(90)) + fadeOut(tween(90)))
                        },
                        label = "composer_mic_video_note_toggle",
                      ) { isVideoMode ->
                        if (isVideoMode) {
                          Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                              .size(28.dp)
                              .clip(CircleShape)
                              .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape),
                          ) {
                            Icon(
                              imageVector = Icons.Filled.Videocam,
                              contentDescription = "Нажмите для голосового, удерживайте для видеокружка",
                              tint = MaterialTheme.colorScheme.primary,
                              modifier = Modifier.size(16.dp),
                            )
                          }
                        } else {
                          Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = "Нажмите для видеокружка, удерживайте для голосового",
                            tint = if (isHoldVoiceRecording) Color.White else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        } else {
          Box(
            modifier = composerInsetModifier.padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
          ) {
            Surface(
              color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
              shape = RoundedCornerShape(20.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "Канал только для чтения",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
              )
            }
          }
        }
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      if (!isDirectScreen) {
        ChatWallpaperBackgroundLayer(
          wallpaperRaw = resolvedWallpaperRaw,
          customImagePath = effectiveWallpaperImagePath,
          dimPercent = defaultWallpaperDimPercent,
          pattern = wallpaperPattern,
          patternOpacity = patternOpacity,
          defaultTheme = defaultWallpaperTheme,
          isDarkTheme = isDarkTheme,
          primaryColor = MaterialTheme.colorScheme.primary,
          detailLevel = perfConfig.wallpaperPatternDetailLevel,
          modifier = Modifier.matchParentSize(),
        )
      }
      Column(modifier = Modifier.fillMaxSize()) {
      AnimatedVisibility(
        visible = !isNetworkAvailable,
        enter = expandVertically(animationSpec = tween(180)) + fadeIn(tween(180)),
        exit = shrinkVertically(animationSpec = tween(150)) + fadeOut(tween(150)),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer.copy(alpha = if (useDirectLiquidGlass) 0.72f else 0.92f),
          modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRefreshNetworkStatus)
            .testTag("chat_offline_header_banner"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            NetworkStatusHeaderBadge(
              isOnline = false,
              compact = true,
              badgeTestTag = "chat_offline_banner_badge",
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Ожидание подключения к сети",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onErrorContainer,
              fontWeight = FontWeight.Medium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
      // Expandable Local Chat Search Bar (filters messages in real-time by text)
      AnimatedVisibility(
        visible = isLocalSearchOpen,
        enter = expandVertically(
          animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
        ) + fadeIn(tween(220)),
        exit = shrinkVertically(tween(170)) + fadeOut(tween(140)),
      ) {
        Surface(
          color = if (useDirectLiquidGlass) {
            MaterialTheme.colorScheme.surface.copy(alpha = if (isDarkTheme) 0.28f else 0.46f)
          } else {
            MaterialTheme.colorScheme.surface
          },
          border = if (useDirectLiquidGlass) {
            rememberLiquidGlassBorder(
              accentColor = MaterialTheme.colorScheme.primary,
              highlighted = false,
              width = 0.6.dp,
            )
          } else {
            null
          },
          tonalElevation = if (useDirectLiquidGlass) 0.dp else 1.dp,
          modifier = Modifier
            .fillMaxWidth()
            .then(if (useDirectLiquidGlass) Modifier.novaLiquidGlassSheen(intensity = 0.45f) else Modifier)
            .testTag("chat_local_search_bar"),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              OutlinedTextField(
                value = localSearchQuery,
                onValueChange = { localSearchQuery = it },
                placeholder = { Text("Поиск по сообщениям...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                  if (localSearchQuery.isNotEmpty()) {
                    IconButton(onClick = { localSearchQuery = "" }) {
                      Icon(Icons.Filled.Close, contentDescription = "Очистить запрос")
                    }
                  }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (useDirectLiquidGlass) (if (isDarkTheme) 0.34f else 0.56f) else 1f),
                  unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (useDirectLiquidGlass) (if (isDarkTheme) 0.24f else 0.44f) else 1f),
                  focusedBorderColor = Color.Transparent,
                  unfocusedBorderColor = Color.Transparent,
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("chat_local_search_input"),
              )
              if (cleanSearchQuery.isNotEmpty()) {
                IconButton(
                  enabled = matchedMessageIds.isNotEmpty(),
                  onClick = {
                    val prev = if (activeSearchMatchCursor > 0) activeSearchMatchCursor - 1 else matchedMessageIds.lastIndex
                    activeSearchMatchCursor = prev
                    val targetId = matchedMessageIds.getOrNull(prev)
                    val targetIdx = displayedMsgList.indexOfFirst { it.raw.id == targetId }
                    if (targetIdx >= 0) scope.launch { listState.animateScrollToItem(targetIdx) }
                  },
                  modifier = Modifier.testTag("chat_search_prev_button"),
                ) {
                  Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Предыдущее совпадение")
                }
                IconButton(
                  enabled = matchedMessageIds.isNotEmpty(),
                  onClick = {
                    val next = if (activeSearchMatchCursor < matchedMessageIds.lastIndex) activeSearchMatchCursor + 1 else 0
                    activeSearchMatchCursor = next
                    val targetId = matchedMessageIds.getOrNull(next)
                    val targetIdx = displayedMsgList.indexOfFirst { it.raw.id == targetId }
                    if (targetIdx >= 0) scope.launch { listState.animateScrollToItem(targetIdx) }
                  },
                  modifier = Modifier.testTag("chat_search_next_button"),
                ) {
                  Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Следующее совпадение")
                }
              }
            }

            if (cleanSearchQuery.isNotEmpty()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = if (matchedMessageIds.isEmpty()) "Совпадений: 0"
                  else "Найдено: ${activeSearchMatchCursor + 1} / ${matchedMessageIds.size}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.testTag("chat_search_counter"),
                )
                FilterChip(
                  selected = localSearchFilterOnly,
                  onClick = { localSearchFilterOnly = !localSearchFilterOnly },
                  label = { Text("Только найденные") },
                  modifier = Modifier.testTag("chat_search_filter_toggle"),
                )
              }
            }
          }
        }
      }

      // Active Group / Channel Audio Room Banner (live multi-user WebRTC voice conversation)
      val isChannelRoomBanner = chatRoom.parsedType == ChatType.CHANNEL
      val groupCallVisible = (chatRoom.parsedType == ChatType.GROUP || isChannelRoomBanner) &&
        activeGroupCall != null &&
        (activeGroupCall.parsedStatus == CallStatus.ACTIVE || activeGroupCall.parsedStatus == CallStatus.RINGING)
      AnimatedVisibility(
        visible = groupCallVisible,
        enter = NovaMotion.chipBarEnter(),
        exit = NovaMotion.chipBarExit(),
      ) {
        activeGroupCall?.let { gCall ->
          val activeIds = gCall.resolvedActiveParticipantUids
          val alreadyInCall = currentUserId in activeIds
          Surface(
            color = Color(0xFF064E3B).copy(alpha = 0.94f),
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                if (alreadyInCall) onOpenActiveGroupCall() else onStartOrJoinGroupCall()
              }
              .testTag("active_group_call_banner"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Call,
                contentDescription = null,
                tint = Color(0xFF6EE7B7),
                modifier = Modifier.size(18.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (isChannelRoomBanner) "Аудиоэфир идёт" else "Голосовой чат идёт",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
                Text(
                  text = "Участников в эфире: ${activeIds.size.coerceAtLeast(1)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.85f),
                )
              }
              if (onInviteToGroupCall != null) {
                Surface(
                  color = Color.White.copy(alpha = 0.16f),
                  shape = RoundedCornerShape(999.dp),
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onInviteToGroupCall)
                    .testTag("active_group_call_invite_button"),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = "Позвать",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = Color.White,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                  }
                }
              }
              Surface(
                color = Color(0xFF10B981),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .clickable {
                    if (alreadyInCall) onOpenActiveGroupCall() else onStartOrJoinGroupCall()
                  }
                  .testTag("active_group_call_join_button"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = if (alreadyInCall) "Открыть" else "Присоединиться",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                  )
                }
              }
            }
          }
        }
      }

      // Telegram-style Pinned Message Banner (clickable scroll-to & highlight + unpin button)
      AnimatedVisibility(
        visible = chatRoom.pinnedMessageId.isNotBlank() && !isLocalSearchOpen,
        enter = NovaMotion.chipBarEnter(),
        exit = NovaMotion.chipBarExit(),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
          tonalElevation = 0.dp,
          modifier = Modifier
            .fillMaxWidth()
            .clickable {
              val targetIdx = displayedMsgList.indexOfFirst { it.raw.id == chatRoom.pinnedMessageId }
              if (targetIdx >= 0) {
                scope.launch {
                  listState.animateScrollToItem(targetIdx)
                  activePulseMessageId = chatRoom.pinnedMessageId
                  kotlinx.coroutines.delay(1800L)
                  activePulseMessageId = null
                }
              }
            }
            .testTag("pinned_message_banner"),
        ) {
          Column {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier
                  .width(3.dp)
                  .height(30.dp)
                  .clip(RoundedCornerShape(50))
                  .background(MaterialTheme.colorScheme.primary),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Закреплённое сообщение • ${chatRoom.pinnedSenderName.ifBlank { "Участник" }}",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = chatRoom.pinnedMessagePreview.ifBlank { "Нажмите, чтобы перейти" },
                  style = MaterialTheme.typography.bodySmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              IconButton(
                onClick = onUnpinMessage,
                modifier = Modifier.testTag("unpin_message_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "Открепить сообщение",
                  modifier = Modifier.size(18.dp),
                )
              }
            }
            HorizontalDivider(
              thickness = 0.5.dp,
              color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
            )
          }
        }
      }

      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
      ) {
      when (messagesState) {
        is UiState.Loading -> {
          CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
        is UiState.Error -> {
          Text(
            text = messagesState.message,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.align(Alignment.Center).padding(20.dp),
          )
        }
        is UiState.Success -> {
          val isChannelPost = chatRoom.parsedType == ChatType.CHANNEL
          val isDirectChat = chatRoom.parsedType == ChatType.DIRECT
          val dirAvatarAnimMap = remember(directoryUsers) {
            directoryUsers.associate { it.userId to it.parsedAvatarAnimation }
          }
          val rowMetaList = remember(displayedMsgList, isChannelPost, blockedUserIds, timeFormat) {
            buildNovaMessageRowMeta(
              messages = displayedMsgList,
              isChannel = isChannelPost,
              blockedUserIds = blockedUserIds,
              dayFormat = dayFormat,
              timeFormat = timeFormat,
            )
          }
          LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
              horizontal = if (isDirectChat) 16.dp else 12.dp,
              vertical = if (isDirectChat) 16.dp else 12.dp,
            ),
            verticalArrangement = Arrangement.Top,
            modifier = Modifier
              .fillMaxSize()
              .testTag("chat_messages_list"),
          ) {
            if (isLocalSearchOpen && cleanSearchQuery.isNotEmpty() && displayedMsgList.isEmpty()) {
              item(key = "local_search_empty_placeholder", contentType = "placeholder") {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 48.dp)
                    .testTag("chat_local_search_empty"),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.SearchOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(44.dp),
                  )
                  Text(
                    text = "По запросу «$cleanSearchQuery» сообщений нет",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "Попробуйте изменить запрос или отключить фильтр",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            } else if (displayedMsgList.isEmpty() && aiStreamState is AiStreamState.Idle) {
              item(key = "empty_chat_placeholder", contentType = "placeholder") {
                if (isDirectChat) {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 24.dp, vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Surface(
                      color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                      shape = RoundedCornerShape(22.dp),
                      tonalElevation = 1.dp,
                      modifier = Modifier.widthIn(max = 276.dp),
                    ) {
                      Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Text(
                          text = "Сообщений пока нет",
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                          text = "Напишите первое сообщение, отправьте стикер или голосовое",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                      }
                    }
                  }
                } else {
                  Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 20.dp),
                  ) {
                    Column(
                      modifier = Modifier.padding(18.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Icon(
                        imageVector = if (encryptMessagesEnabled) Icons.Filled.Lock else Icons.Filled.LockOpen,
                        contentDescription = null,
                        tint = NovaCyan,
                        modifier = Modifier.size(28.dp),
                      )
                      Text(
                        text = "Сообщений пока нет",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                      )
                      Text(
                        text = "Напишите первое сообщение, отправьте стикер, GIF, медиа или создайте опрос",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
              }
            }

            itemsIndexed(
              items = displayedMsgList,
              key = { _, it -> it.raw.id },
              contentType = { _, it -> it.raw.messageType },
            ) { index, item ->
              val msg = item.raw
              val meta = rowMetaList[index]
              val isMine = msg.senderId == currentUserId && msg.senderType == SenderType.USER.name
              val isAi = msg.senderType == SenderType.AI.name
              val shouldAnimateEntrance = remember(msg.id) {
                if (seenMessageIds.size > 900) seenMessageIds.clear()
                baselineCaptured && seenMessageIds.add(msg.id)
              }
              val rowPlaybackState = if (msg.messageType == MessageType.VOICE.name && voicePlaybackState.activeMessageId == msg.id) {
                voicePlaybackState
              } else {
                IDLE_VOICE_PLAYBACK
              }

              Column(
                modifier = Modifier.animateItem(
                  fadeInSpec = if (perfConfig.enablePulseAnimations) {
                    NovaMotion.messageItemFadeInSpec()
                  } else {
                    tween(110, easing = NovaMotion.EmphasizedDecelerate)
                  },
                  fadeOutSpec = if (perfConfig.enablePulseAnimations) {
                    NovaMotion.messageItemFadeOutSpec()
                  } else {
                    tween(90, easing = NovaMotion.EmphasizedAccelerate)
                  },
                  placementSpec = if (perfConfig.enablePulseAnimations) {
                    NovaMotion.messageItemPlacementSpec()
                  } else {
                    null
                  },
                ),
              ) {
                if (meta.showDateSeparator) {
                  ChatDateSeparatorPill(
                    label = meta.dateLabel,
                    borderless = true,
                    modifier = Modifier.testTag("date_separator_$index"),
                  )
                } else {
                  Spacer(
                    modifier = Modifier.height(
                      when {
                        meta.isGroupedWithPrev -> if (isDirectChat) 4.dp else 2.dp
                        compactMode -> 4.dp
                        isDirectChat -> 14.dp
                        else -> 8.dp
                      },
                    ),
                  )
                }
                AnimatedMessageReveal(
                  messageId = msg.id,
                  isMine = isMine && !isChannelPost,
                  animateEnter = shouldAnimateEntrance,
                ) {
                  MessageRow(
                    item = item,
                    isMine = isMine && !isChannelPost,
                    isAi = isAi,
                    isDirectChat = isDirectChat,
                    showIncomingSenderName = !isDirectChat && !meta.isGroupedWithPrev,
                    showIncomingAvatar = !meta.isGroupedWithNext,
                    reserveIncomingAvatarSlot = !isDirectChat || isAi,
                    animateStickerBounce = shouldAnimateEntrance,
                    isBlockedSender = !isAi && !isMine && msg.senderId in blockedUserIds,
                    isChannelPost = isChannelPost,
                    isHighlighted = activePulseMessageId == msg.id,
                    searchQuery = cleanSearchQuery,
                    isSearchMatch = cleanSearchQuery.isNotEmpty() && msg.id in matchedIdSet,
                    isActiveSearchMatch = activeSearchMatchId == msg.id,
                    currentUserId = currentUserId,
                    timeLabel = meta.timeLabel,
                    destructClockMs = liveDestructClockMs,
                    bubbleAccent = bubbleAccent,
                    bubbleShape = bubbleShape,
                    bubbleTransparency = bubbleTransparency,
                    fontScale = fontScale,
                    globalFontScale = globalFontScale,
                    animatedAvatarsEnabled = animatedAvatarsEnabled,
                    senderAvatarAnimation = if (isAi) AvatarAnimationStyle.AURORA_WAVE
                    else (dirAvatarAnimMap[msg.senderId] ?: AvatarAnimationStyle.NONE),
                    playbackState = rowPlaybackState,
                    voiceTranscript = voiceTranscriptEntries[msg.id]?.text ?: voiceTranscripts[msg.id],
                    voiceTranscriptEntry = voiceTranscriptEntries[msg.id],
                    voiceTranscriptionLanguage = voiceTranscriptionLanguage,
                    isTranscribingVoice = msg.id in transcribingVoiceIds,
                    translationLanguage = translationLanguage,
                    translationEntry = translatedMessages[msg.id],
                    isTranslatingMessage = msg.id in translatingMessageIds,
                    onToggleVoicePlayback = { onToggleVoicePlayback(item) },
                    onSeekVoicePlayback = { fraction -> onSeekVoicePlayback(item, fraction) },
                    onCycleVoiceSpeed = onCycleVoiceSpeed,
                    onSetVoiceSpeed = onSetVoiceSpeed,
                    onTranscribeVoice = { onTranscribeVoiceWithLanguage(item, voiceTranscriptionLanguage) },
                    onPickVoiceTranscriptionLanguage = {
                      reTranscribeTargetMsg = item
                      chatLanguagePickerMode = "VOICE"
                    },
                    onTranslateMessage = { onTranslateMessage(item, translationLanguage) },
                    onToggleTranslationExpanded = { onToggleMessageTranslation(msg.id) },
                    onPickTranslationLanguage = {
                      chatLanguagePickerMode = "TRANSLATION"
                    },
                    onVotePoll = { optionIdx -> onVotePoll(item, optionIdx) },
                    onRetractPollVote = { onRetractPollVote(item) },
                    canManagePoll = msg.authorUid == currentUserId || msg.senderId == currentUserId,
                    onTogglePollClosed = { onTogglePollClosed(item) },
                    onOpenPollResults = { pollResultsTargetId = msg.id },
                    onResolveMediaFile = onResolveMediaFile,
                    onOpenImagePreview = { file, title -> previewImageState = Triple(file, title, item) },
                    onOpenVideoPlayer = { file, title -> playVideoState = Triple(file, title, item) },
                    onOpenSystemFile = { file, mime -> openDecryptedFileWithSystem(context, file, mime) },
                    onDownloadMedia = { onDownloadMedia(item) },
                    onLongPressOrReact = { reactionTargetMsg = item },
                    onDoubleTapReact = { triggerEmojiReaction(item, quickReactionEmoji) },
                    onQuickReply = {
                      if (!isChannelPost || chatRoom.ownerId == currentUserId) {
                        editingMsg = null
                        replyingToMsg = item
                      }
                    },
                    onJumpToQuotedMessage = { quotedId ->
                      val targetIdx = displayedMsgList.indexOfFirst { it.raw.id == quotedId }
                      if (targetIdx >= 0) {
                        scope.launch {
                          listState.animateScrollToItem(targetIdx)
                          activePulseMessageId = quotedId
                          kotlinx.coroutines.delay(1800L)
                          if (activePulseMessageId == quotedId) activePulseMessageId = null
                        }
                      }
                    },
                    onToggleReaction = { emoji -> triggerEmojiReaction(item, emoji) },
                    onOpenComments = { onOpenComments(item) },
                    onAvatarClick = {
                      if (!isAi && msg.senderId.isNotBlank() && msg.senderId != currentUserId) {
                        onInspectUser(
                          DirectoryProfile(
                            userId = msg.senderId,
                            novaId = msg.senderNovaId.ifBlank { "Notechat" },
                            displayName = msg.senderName,
                            avatarUrl = msg.senderAvatarUrl,
                            avatarPreset = msg.senderAvatarPreset,
                          ),
                        )
                      }
                    },
                    installedStickerPackIds = installedStickerPackIds,
                    customStickerPacks = customStickerPacks,
                    installedStoragePackIds = installedStoragePackIds,
                    onOpenStickerPicker = {
                      onOpenStickerPicker()
                      showStickerPicker = true
                    },
                    onInstallSharedStickerPack = onInstallSharedStickerPack,
                    activeMusicTrackId = activeMusicTrackId,
                    isMusicPlaying = isMusicPlaying,
                    musicProgressFraction = musicProgressFraction,
                    onPlayChatAudioMessage = onPlayChatAudioMessage,
                    bubbleCornerRadiusDp = bubbleCornerRadiusDp,
                    bubbleTailStyle = bubbleTailStyle,
                    bubbleGradientAngleDeg = bubbleGradientAngleDeg,
                    chatGameSession = msg.gameId.takeIf { it.isNotBlank() }?.let { chatGamesById[it] },
                    onJoinChatGame = onJoinChatGame,
                    onPlayTicTacToeCell = onPlayTicTacToeCell,
                    onPlayConnect4Column = onPlayConnect4Column,
                    onPlayNimMove = onPlayNimMove,
                    onPlayRpsChoice = onPlayRpsChoice,
                    onRollDiceDuel = onRollDiceDuel,
                    onRematchChatGame = onRematchChatGame,
                    onOpenSoloGameChallenge = { soloGame, targetScore ->
                      activeSoloChatGame = soloGame to targetScore
                    },
                    onOpenGameFullBoard = { session ->
                      fullBoardGameId = session.id
                    },
                  )
                }
              }
            }

            // Streaming SpeakAI bubble while thinking/typing
            if (chatRoom.parsedType == ChatType.AI &&
              (aiStreamState is AiStreamState.Thinking || aiStreamState is AiStreamState.Streaming)
            ) {
              item(key = "ai_streaming_bubble") {
                val preview = when (aiStreamState) {
                  AiStreamState.Thinking -> "SpeakAI печатает..."
                  is AiStreamState.Streaming -> aiStreamState.text
                  AiStreamState.Idle, is AiStreamState.Completed, is AiStreamState.Error -> ""
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.Bottom,
                ) {
                  NovaAvatar(
                    displayName = "SpeakAI",
                    avatarPreset = "zavqon_ai",
                    status = UserStatus.ONLINE,
                    avatarAnimation = if (animatedAvatarsEnabled) AvatarAnimationStyle.AURORA_WAVE else AvatarAnimationStyle.NONE,
                    animatePulse = animatedAvatarsEnabled && perfConfig.enablePulseAnimations,
                    size = 32.dp,
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.widthIn(max = 300.dp),
                  ) {
                    Text(
                      text = preview,
                      style = MaterialTheme.typography.bodyMedium,
                      modifier = Modifier.padding(12.dp),
                    )
                  }
                }
              }
            }

            if (chatRoom.parsedType == ChatType.AI && aiStreamState is AiStreamState.Error) {
              item(key = "chat_ai_error_banner") {
                Surface(
                  color = MaterialTheme.colorScheme.errorContainer,
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = aiStreamState.message,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onErrorContainer,
                      modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onDismissAiError) { Text("Скрыть") }
                    TextButton(onClick = onRetryAiPrompt) { Text("Повторить") }
                  }
                }
              }
            }
          }

          androidx.compose.animation.AnimatedVisibility(
            visible = displayedMsgList.isNotEmpty() && !isNearBottom,
            enter = fadeIn(tween(160, easing = NovaMotion.EmphasizedDecelerate)) +
              scaleIn(initialScale = 0.86f, animationSpec = tween(160, easing = NovaMotion.EmphasizedDecelerate)),
            exit = fadeOut(tween(120, easing = NovaMotion.EmphasizedAccelerate)) +
              scaleOut(targetScale = 0.86f, animationSpec = tween(120, easing = NovaMotion.EmphasizedAccelerate)),
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(14.dp),
          ) {
            SmallFloatingActionButton(
              onClick = {
                scope.launch {
                  if (displayedMsgList.isNotEmpty()) {
                    listState.animateScrollToItem(displayedMsgList.lastIndex)
                  }
                }
              },
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.testTag("scroll_to_bottom_button"),
            ) {
              Icon(Icons.Filled.ArrowDownward, contentDescription = "Прокрутить вниз")
            }
          }
        }
      }
      }
    }
    }
  }

  AnimatedVisibility(
    visible = showMediaGridViewer,
    enter = fadeIn(tween(190, easing = NovaMotion.EmphasizedDecelerate)) +
      scaleIn(initialScale = 0.96f, animationSpec = tween(210, easing = NovaMotion.EmphasizedDecelerate)),
    exit = fadeOut(tween(140, easing = NovaMotion.EmphasizedAccelerate)),
  ) {
    ChatMediaGridViewer(
      chatTitle = resolvedRoomDisplayTitle,
      mediaMessages = sharedMediaMessages,
      allMessages = msgList,
      voicePlaybackState = voicePlaybackState,
      onToggleVoicePlayback = onToggleVoicePlayback,
      onResolveMediaFile = onResolveMediaFile,
      onOpenImagePreview = { file, title, item -> previewImageState = Triple(file, title, item) },
      onOpenVideoPlayer = { file, title, item -> playVideoState = Triple(file, title, item) },
      onOpenSystemFile = { file, mime -> openDecryptedFileWithSystem(context, file, mime) },
      onDownloadMedia = onDownloadMedia,
      onJumpToMessage = { target ->
        showMediaGridViewer = false
        localSearchFilterOnly = false
        isLocalSearchOpen = false
        val idx = msgList.indexOfFirst { it.raw.id == target.raw.id }
        if (idx >= 0) {
          scope.launch {
            listState.animateScrollToItem(idx)
            activePulseMessageId = target.raw.id
            kotlinx.coroutines.delay(1800L)
            if (activePulseMessageId == target.raw.id) {
              activePulseMessageId = null
            }
          }
        }
      },
      onDismiss = { showMediaGridViewer = false },
    )
  }
  // Floating Animated Selected Emoji Reaction Burst Popup
  AnimatedVisibility(
    visible = reactionBurstPopup != null,
    enter = fadeIn(tween(110)),
    exit = fadeOut(tween(240)),
    modifier = Modifier
      .align(Alignment.Center)
      .testTag("reaction_burst_popup"),
  ) {
    val burstPair = reactionBurstPopup
    if (burstPair != null) {
      val burstScale = remember(burstPair.first) { Animatable(0.32f) }
      val burstRiseY = remember(burstPair.first) { Animatable(24f) }
      LaunchedEffect(burstPair.first) {
        launch {
          burstScale.animateTo(
            targetValue = 1.0f,
            animationSpec = spring(
              dampingRatio = 0.42f,
              stiffness = Spring.StiffnessMediumLow,
            ),
          )
        }
        launch {
          burstRiseY.animateTo(
            targetValue = -32f,
            animationSpec = spring(
              dampingRatio = 0.7f,
              stiffness = Spring.StiffnessLow,
            ),
          )
        }
      }
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.96f),
        border = BorderStroke(2.dp, NovaCyan),
        tonalElevation = 8.dp,
        shadowElevation = 14.dp,
        modifier = Modifier.graphicsLayer {
          scaleX = burstScale.value
          scaleY = burstScale.value
          translationY = burstRiseY.value
        },
      ) {
        Box(
          modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = burstPair.second,
            fontSize = 44.sp,
          )
        }
      }
    }
  }
  if (showChatAnalyticsDialog) {
    ChatAnalyticsDashboardDialog(
      initialChatId = chatRoom.id,
      initialChatTitle = resolvedRoomDisplayTitle,
      chatsList = listOf(chatRoom),
      messagesByChat = mapOf(chatRoom.id to msgList),
      currentUserId = currentUserId,
      peerDisplayNames = remember(directoryUsers, peerProfile) {
        buildMap {
          directoryUsers.forEach { put(it.userId, it.displayName) }
          peerProfile?.let { put(it.userId, it.displayName) }
        }
      },
      onDismiss = { showChatAnalyticsDialog = false },
    )
  }
  if (isBiometricallyLocked && !isBiometricUnlockedThisSession) {
    Surface(
      color = MaterialTheme.colorScheme.background,
      modifier = Modifier
        .fillMaxSize()
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {},
        )
        .testTag("chat_biometric_lock_gate"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Surface(
          shape = CircleShape,
          color = NovaCyan.copy(alpha = 0.14f),
          modifier = Modifier.size(88.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.Fingerprint,
              contentDescription = "Чат защищён биометрией",
              tint = NovaCyan,
              modifier = Modifier.size(48.dp),
            )
          }
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
          text = "Чат защищён биометрией",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = resolvedRoomDisplayTitle.ifBlank { "Конфиденциальный чат" },
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!biometricGateError.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = biometricGateError.orEmpty(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error,
          )
        }
        Spacer(modifier = Modifier.height(22.dp))
        Button(
          onClick = {
            NovaBiometricManager.authenticate(
              context = context,
              title = "Доступ к чату «$resolvedRoomDisplayTitle»",
              subtitle = "Подтвердите отпечаток пальца или лицо для открытия переписки",
              negativeButtonText = "Отмена",
              allowDeviceCredentialFallback = true,
              onSuccess = {
                biometricGateError = null
                onUnlockChatBiometric()
              },
              onFailedAttempt = {
                biometricGateError = "Биометрия не распознана, попробуйте ещё раз"
              },
              onError = { _, msg ->
                if (msg.isNotBlank()) biometricGateError = msg
              },
            )
          },
          modifier = Modifier
            .height(48.dp)
            .testTag("unlock_chat_biometric_button"),
        ) {
          Icon(Icons.Filled.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Разблокировать")
        }
        if (showBackButton) {
          Spacer(modifier = Modifier.height(10.dp))
          TextButton(onClick = onBack, modifier = Modifier.testTag("biometric_gate_back_button")) {
            Text("Назад к чатам")
          }
        }
      }
    }
  }
  }

  // Interactive Spring-Animated Long-Press Reaction Picker & Action Menu
  reactionTargetMsg?.let { target ->
    val targetPreview = remember(target.raw.id, target.text, target.raw.messageType, target.raw.pollQuestion) {
      val trimmed = target.text.trim()
      when (MessageType.fromRaw(target.raw.messageType)) {
        MessageType.VOICE -> "🎤 Голосовое сообщение"
        MessageType.VIDEO_NOTE -> "🎥 Видеосообщение"
        MessageType.STICKER ->
          if (NovaStickerPackShareCodec.isSharedPackToken(target.raw.stickerId)) "🎁 Стикерпак"
          else "🎭 Стикер"
        MessageType.IMAGE -> trimmed.ifBlank { "🖼️ Изображение" }
        MessageType.VIDEO -> trimmed.ifBlank { "🎬 Видео" }
        MessageType.FILE -> trimmed.ifBlank { "📎 ${target.raw.mediaFileName.ifBlank { "Файл" }}" }
        MessageType.POLL -> "📊 ${NovaPollMetadataCodec.displayQuestion(trimmed, target.raw.pollQuestion)}"
        MessageType.GAME -> trimmed.ifBlank { "🎮 Мини-игра в чате" }
        else -> trimmed
      }
    }
    val enterScale = remember(target.raw.id) { Animatable(0.92f) }
    val enterAlpha = remember(target.raw.id) { Animatable(0.25f) }
    Dialog(
      onDismissRequest = { reactionTargetMsg = null },
    ) {
      LaunchedEffect(target.raw.id) {
        launch {
          enterScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
              dampingRatio = 0.62f,
              stiffness = Spring.StiffnessMediumLow,
            ),
          )
        }
        launch {
          enterAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(140),
          )
        }
      }
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .graphicsLayer {
            scaleX = enterScale.value
            scaleY = enterScale.value
            alpha = enterAlpha.value
          }
          .testTag("reaction_picker_dialog"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
          // Floating Telegram-style Interactive Quick Reaction Pill
          Surface(
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            tonalElevation = 8.dp,
            shadowElevation = 12.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            LazyRow(
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              itemsIndexed(QUICK_REACTIONS) { idx, emoji ->
                val voters = target.raw.reactions[emoji].orEmpty()
                val isSelected = currentUserId in voters
                val pillInteraction = remember(target.raw.id, emoji) { MutableInteractionSource() }
                val pillPop = remember(target.raw.id, idx) { Animatable(0.5f) }
                LaunchedEffect(target.raw.id, idx) {
                  kotlinx.coroutines.delay(idx * 22L)
                  pillPop.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium),
                  )
                }
                Surface(
                  shape = CircleShape,
                  color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                  border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                  modifier = Modifier
                    .size(48.dp)
                    .graphicsLayer {
                      scaleX = pillPop.value
                      scaleY = pillPop.value
                    }
                    .discordPressScale(pillInteraction, pressedScale = 0.84f)
                    .clip(CircleShape)
                    .clickable(
                      interactionSource = pillInteraction,
                      indication = LocalIndication.current,
                    ) {
                      triggerEmojiReaction(target, emoji)
                      reactionTargetMsg = null
                    }
                    .testTag("reaction_pick_$emoji"),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(emoji, fontSize = 23.sp)
                    if (voters.isNotEmpty()) {
                      Text(
                        text = voters.size.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                          .align(Alignment.BottomEnd)
                          .padding(end = 5.dp, bottom = 2.dp),
                      )
                    }
                  }
                }
              }
            }
          }

          // Main Card: Message Snippet + Receipt Timestamps + Actions + All Reactions
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (targetPreview.isNotBlank()) {
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainerHigh,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(
                      text = target.raw.senderName.ifBlank { "Сообщение" },
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = targetPreview,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                    val sentText = target.raw.createdAt?.toDate()?.let { timeFormat.format(it) }
                    val deliveredText = target.raw.deliveredAt?.toDate()?.let { timeFormat.format(it) }
                    val readText = target.raw.readAt?.toDate()?.let { timeFormat.format(it) }
                    val receiptLine = listOfNotNull(
                      sentText?.let { "Отправлено $it" },
                      deliveredText?.let { "Доставлено $it" },
                      readText?.let { "Прочитано $it" },
                    ).joinToString(" • ")
                    if (receiptLine.isNotBlank()) {
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(
                        text = receiptLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = NovaCyan,
                        modifier = Modifier.testTag("message_receipt_timestamps"),
                      )
                    }
                  }
                }
              }

              val isAlreadyPinned = chatRoom.pinnedMessageId == target.raw.id
              val canDelete =
                target.raw.authorUid == currentUserId ||
                  target.raw.senderId == currentUserId ||
                  chatRoom.ownerId == currentUserId ||
                  chatRoom.parsedType == ChatType.DIRECT
              val copyableText = remember(target.raw.id, target.text, target.raw.pollQuestion, target.raw.pollOptions) {
                if (MessageType.fromRaw(target.raw.messageType) == MessageType.POLL) {
                  buildString {
                    append(NovaPollMetadataCodec.displayQuestion(target.text, target.raw.pollQuestion))
                    if (target.raw.pollOptions.isNotEmpty()) {
                      append("\n")
                      append(target.raw.pollOptions.joinToString("\n") { "• $it" })
                    }
                  }.trim()
                } else {
                  target.text.trim()
                }
              }
              val targetKind = MessageType.fromRaw(target.raw.messageType)
              val isOwnAuthor =
                target.raw.senderType == SenderType.USER.name &&
                  (target.raw.authorUid == currentUserId || target.raw.senderId == currentUserId)
              val canEditText = isOwnAuthor && (targetKind == MessageType.TEXT || targetKind == MessageType.POST)
              val canReplyHere = chatRoom.parsedType != ChatType.CHANNEL || chatRoom.ownerId == currentUserId

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                if (canReplyHere) {
                  FilledTonalActionPill(
                    icon = Icons.AutoMirrored.Filled.Reply,
                    label = "Ответить",
                    onClick = {
                      editingMsg = null
                      replyingToMsg = target
                      reactionTargetMsg = null
                    },
                    modifier = Modifier.testTag("reply_message_action_button"),
                  )
                }
                if (canEditText) {
                  FilledTonalActionPill(
                    icon = Icons.Filled.Edit,
                    label = "Изменить",
                    onClick = {
                      replyingToMsg = null
                      editingMsg = target
                      setInputTextValue(target.text)
                      reactionTargetMsg = null
                    },
                    modifier = Modifier.testTag("edit_message_action_button"),
                  )
                }
                if (availableChats.isNotEmpty()) {
                  FilledTonalActionPill(
                    icon = Icons.AutoMirrored.Filled.Send,
                    label = "Переслать",
                    onClick = {
                      forwardTargetMsg = target
                      reactionTargetMsg = null
                    },
                    modifier = Modifier.testTag("forward_message_action_button"),
                  )
                }
                if (copyableText.isNotBlank()) {
                  FilledTonalActionPill(
                    icon = Icons.Filled.Translate,
                    label = "Перевести (${translationLanguage.code.uppercase()})",
                    onClick = {
                      onTranslateMessage(target, translationLanguage)
                      reactionTargetMsg = null
                    },
                    modifier = Modifier.testTag("translate_message_action_button"),
                  )
                  FilledTonalActionPill(
                    icon = Icons.Filled.ContentCopy,
                    label = "Копировать",
                    onClick = {
                      clipboardManager.setText(AnnotatedString(copyableText))
                      reactionTargetMsg = null
                    },
                    modifier = Modifier.testTag("copy_message_action_button"),
                  )
                }
                if (copyableText.isNotBlank()) {
                  val isBookmarked = target.raw.id in bookmarkedMessageIds
                  FilledTonalActionPill(
                    icon = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    label = if (isBookmarked) "В закладках" else "В закладки",
                    onClick = {
                      scope.launch {
                        val (_, updated) = withContext(Dispatchers.IO) {
                          bookmarksStore.toggleMessageBookmark(
                            userId = currentUserId,
                            chatId = chatRoom.id,
                            chatTitle = resolvedRoomDisplayTitle,
                            messageId = target.raw.id,
                            senderName = target.raw.senderName,
                            text = copyableText,
                            messageType = target.raw.messageType,
                          )
                        }
                        bookmarks = updated
                      }
                      reactionTargetMsg = null
                    },
                    modifier = Modifier.testTag("bookmark_message_action_button"),
                  )
                }
                FilledTonalActionPill(
                  icon = Icons.Filled.PushPin,
                  label = if (isAlreadyPinned) "Открепить" else "Закрепить",
                  onClick = {
                    if (isAlreadyPinned) onUnpinMessage() else onPinMessage(target)
                    reactionTargetMsg = null
                  },
                  modifier = Modifier.testTag("pin_message_action_button"),
                )
                if (canDelete) {
                  FilledTonalActionPill(
                    icon = Icons.Filled.Delete,
                    label = "Удалить",
                    isDestructive = true,
                    onClick = {
                      deleteConfirmTarget = target
                      reactionTargetMsg = null
                    },
                    modifier = Modifier.testTag("delete_message_action_button"),
                  )
                }
                TextButton(onClick = { reactionTargetMsg = null }) {
                  Text("Закрыть")
                }
              }

              HorizontalDivider()

              Text(
                text = "Все реакции (${ALL_REACTIONS.size})",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(104.dp)
                  .verticalScroll(rememberScrollState()),
              ) {
                ALL_REACTIONS.forEach { emoji ->
                  val voters = target.raw.reactions[emoji].orEmpty()
                  val isSelected = currentUserId in voters
                  val allInteraction = remember(target.raw.id, "all_$emoji") { MutableInteractionSource() }
                  Surface(
                    shape = CircleShape,
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                      .size(48.dp)
                      .discordPressScale(allInteraction, pressedScale = 0.86f)
                      .clip(CircleShape)
                      .clickable(
                        interactionSource = allInteraction,
                        indication = LocalIndication.current,
                      ) {
                        triggerEmojiReaction(target, emoji)
                        reactionTargetMsg = null
                      }
                      .testTag("reaction_all_pick_$emoji"),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Text(emoji, fontSize = 21.sp)
                      if (voters.isNotEmpty()) {
                        Text(
                          text = voters.size.toString(),
                          style = MaterialTheme.typography.labelSmall,
                          fontSize = 10.sp,
                          fontWeight = FontWeight.Bold,
                          color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                          modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 5.dp, bottom = 2.dp),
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

  forwardTargetMsg?.let { fwdTarget ->
    val forwardSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { forwardTargetMsg = null },
      sheetState = forwardSheetState,
      modifier = Modifier.testTag("forward_chat_picker_sheet"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Переслать сообщение",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = fwdTarget.text.trim().ifBlank { "Медиа / опрос" },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        HorizontalDivider()
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .height(280.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(availableChats, key = { it.id }) { room ->
            val targetName = if (room.parsedType == ChatType.DIRECT) {
              val peerId = room.memberUids.firstOrNull { it != currentUserId }
              directoryUsers.firstOrNull { it.userId == peerId }?.displayName ?: room.title
            } else {
              room.title
            }
            Surface(
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                  onForwardMessage(fwdTarget, room)
                  forwardTargetMsg = null
                }
                .testTag("forward_to_chat_${room.id}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                NovaAvatar(
                  displayName = targetName,
                  avatarPreset = room.avatarPreset,
                  showStatusBadge = false,
                  animatePulse = false,
                  size = 38.dp,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = targetName.ifBlank { "Чат" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = when (room.parsedType) {
                      ChatType.DIRECT -> "Личный чат"
                      ChatType.GROUP -> "Группа • ${room.memberUids.size} уч."
                      ChatType.CHANNEL -> "Канал"
                      ChatType.AI -> "SpeakAI"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.Send,
                  contentDescription = "Отправить",
                  tint = NovaCyan,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(10.dp))
      }
    }
  }

  deleteConfirmTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteConfirmTarget = null },
      title = { Text("Удалить сообщение?") },
      text = {
        Text(
          text = "Сообщение будет удалено из чата для всех участников.",
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteMessage(target)
            deleteConfirmTarget = null
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
          modifier = Modifier.testTag("confirm_delete_message_button"),
        ) {
          Text("Удалить")
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteConfirmTarget = null }) {
          Text("Отмена")
        }
      },
    )
  }

  // Emoji, Sticker & GIF Picker Bottom Sheet
  if (showStickerPicker) {
    ModalBottomSheet(onDismissRequest = { showStickerPicker = false }) {
      StickerPickerSheetContent(
        remoteStickers = remoteStickers,
        installedPackIds = installedStickerPackIds,
        customStickerPacks = customStickerPacks,
        favoriteCustomStickers = favoriteCustomStickers,
        onToggleFavoriteCustomSticker = onToggleFavoriteCustomSticker,
        storageStickerPacks = storageStickerPacks,
        installedStoragePackIds = installedStoragePackIds,
        storagePacksError = storagePacksError,
        isLoadingRemoteStickers = isLoadingRemoteStickers,
        autoPlayGifs = autoPlayGifs,
        recentGifIds = recentGifIds,
        onRetryLoadStoragePacks = onRetryLoadStoragePacks,
        onEmojiSelected = { emoji ->
          val current = inputFieldValue
          val start = current.selection.min.coerceIn(0, current.text.length)
          val end = current.selection.max.coerceIn(start, current.text.length)
          val nextText = current.text.substring(0, start) + emoji + current.text.substring(end)
          val nextCursor = start + emoji.length
          inputFieldValue = TextFieldValue(text = nextText, selection = TextRange(nextCursor))
          if (editingMsg == null) {
            onDraftChanged(nextText)
          }
          onMessageInputChanged(nextText)
        },
        onStickerSelected = { sticker ->
          showStickerPicker = false
          onSendSticker(sticker.id, sticker.captionRu, null)
        },
        onCustomStickerSelected = { custom ->
          showStickerPicker = false
          onCustomStickerSelected(custom)
        },
        onSaveLottieToPack = onSaveLottieToPack,
        onRemoteStickerSelected = { remote ->
          showStickerPicker = false
          onSendSticker(remote.id, remote.label, remote.imageUrl)
        },
        onGifSelected = { preset ->
          showStickerPicker = false
          onSendGifPreset(preset)
        },
        onPickDeviceGif = {
          showStickerPicker = false
          pickGifLauncher.launch(arrayOf("image/gif"))
        },
        onOpenStickerManager = {
          showStickerPicker = false
          onOpenStickerManager()
        },
        onSharePackInChat = { payload ->
          showStickerPicker = false
          onShareStickerPackInChat(payload)
        },
      )
    }
  }

  // Photo / Video / Camera / Local Storage / Document / Poll Picker Bottom Sheet (strictly <= 35 MB)
  if (showMediaPickerSheet) {
    ModalBottomSheet(onDismissRequest = { showMediaPickerSheet = false }) {
      MediaAttachmentPickerSheetContent(
        onPickPhoto = {
          showMediaPickerSheet = false
          pickImageLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
          )
        },
        onPickVideo = {
          showMediaPickerSheet = false
          pickVideoLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
          )
        },
        onPickFile = {
          showMediaPickerSheet = false
          pickFileLauncher.launch(arrayOf("*/*"))
        },
        onCreatePoll = if (canPostInRoom && chatRoom.parsedType != ChatType.AI) {
          {
            showMediaPickerSheet = false
            pollDialogInitialTemplate = null
            showCreatePollDialog = true
          }
        } else {
          null
        },
        onOpenPollTemplates = if (canPostInRoom && isGroupOrChannelRoom) {
          {
            showMediaPickerSheet = false
            showPollTemplatesSheet = true
          }
        } else {
          null
        },
        encryptMessagesEnabled = encryptMessagesEnabled,
        onOpenCamera = {
          showMediaPickerSheet = false
          showCameraCaptureDialog = true
        },
        onPickFromLocalStorage = {
          showMediaPickerSheet = false
          pickStorageMediaLauncher.launch(arrayOf("image/*", "video/*"))
        },
        onPickAudio = {
          showMediaPickerSheet = false
          pickAudioLauncher.launch(arrayOf("audio/*"))
        },
      )
    }
  }

  if (showCameraCaptureDialog) {
    ChatCameraCaptureDialog(
      onDismiss = { showCameraCaptureDialog = false },
      onMediaCaptured = { uri, kind, file ->
        showCameraCaptureDialog = false
        pendingMediaUpload = PendingMediaUpload(
          uri = uri,
          kind = kind,
          sourceLabel = "Камера",
          tempCaptureFile = file,
        )
      },
      onPickFromStorage = {
        showCameraCaptureDialog = false
        pickStorageMediaLauncher.launch(arrayOf("image/*", "video/*"))
      },
    )
  }

  pendingMediaUpload?.let { pending ->
    if (showPhotoEditor && pending.kind == MessageType.IMAGE) {
      PhotoAndStickerEditorDialog(
        sourceUri = pending.uri,
        onDismiss = { showPhotoEditor = false },
        onSaveEdited = { editedUri, editedFile ->
          pendingMediaUpload = pending.copy(uri = editedUri, tempCaptureFile = editedFile)
          showPhotoEditor = false
        },
      )
    } else {
      MediaSendPreviewDialog(
        uri = pending.uri,
        kind = pending.kind,
        sourceLabel = pending.sourceLabel,
        onDismiss = {
          pending.tempCaptureFile?.let { runCatching { it.delete() } }
          pendingMediaUpload = null
          showPhotoEditor = false
        },
        onRetake = if (pending.tempCaptureFile != null) {
          {
            runCatching { pending.tempCaptureFile.delete() }
            pendingMediaUpload = null
            showPhotoEditor = false
            showCameraCaptureDialog = true
          }
        } else {
          null
        },
        onEditImage = if (pending.kind == MessageType.IMAGE) {
          { showPhotoEditor = true }
        } else {
          null
        },
        onConfirmSend = { caption ->
          pendingMediaUpload = null
          showPhotoEditor = false
          onSendMediaAttachment(pending.uri, pending.kind, caption)
        },
      )
    }
  }

  if (showCreatePollDialog) {
    CreatePollDialog(
      chatType = chatRoom.parsedType,
      initialTemplate = pollDialogInitialTemplate,
      customTemplates = customPollTemplates,
      onSaveCustomTemplate = { tpl ->
        customPollTemplates = PollQuickTemplateStore.saveCustomTemplate(context, tpl)
      },
      onDismiss = {
        showCreatePollDialog = false
        pollDialogInitialTemplate = null
      },
      onCreatePoll = { question, options, allowMultiple, isAnonymous, quizCorrectIndex, quizExplanation ->
        showCreatePollDialog = false
        pollDialogInitialTemplate = null
        if (onSendPollExpanded != null) {
          onSendPollExpanded(question, options, allowMultiple, isAnonymous, quizCorrectIndex, quizExplanation)
        } else {
          onSendPoll(question, options, allowMultiple)
        }
      },
    )
  }

  if (showPollTemplatesSheet) {
    ModalBottomSheet(onDismissRequest = { showPollTemplatesSheet = false }) {
      PollQuickTemplatesSheetContent(
        chatType = chatRoom.parsedType,
        customTemplates = customPollTemplates,
        onInstantPublish = { tpl ->
          showPollTemplatesSheet = false
          if (onSendPollExpanded != null) {
            onSendPollExpanded(
              tpl.question,
              tpl.options,
              tpl.allowMultiple,
              tpl.isAnonymous,
              tpl.quizCorrectIndex,
              tpl.quizExplanation,
            )
          } else {
            onSendPoll(tpl.question, tpl.options, tpl.allowMultiple)
          }
        },
        onEditInDialog = { tpl ->
          showPollTemplatesSheet = false
          pollDialogInitialTemplate = tpl
          showCreatePollDialog = true
        },
        onCreateBlankPoll = {
          showPollTemplatesSheet = false
          pollDialogInitialTemplate = null
          showCreatePollDialog = true
        },
        onDeleteCustomTemplate = { id ->
          customPollTemplates = PollQuickTemplateStore.deleteCustomTemplate(context, id)
        },
        onDismiss = { showPollTemplatesSheet = false },
      )
    }
  }

  val pollResultsTarget = remember(pollResultsTargetId, msgList) {
    pollResultsTargetId?.let { id -> msgList.firstOrNull { it.raw.id == id } }
  }
  pollResultsTarget?.let { pollMsg ->
    ModalBottomSheet(onDismissRequest = { pollResultsTargetId = null }) {
      Box(modifier = Modifier.fillMaxWidth().imePadding().navigationBarsPadding()) {
        PollResultsSheet(
          message = pollMsg,
          currentUserId = currentUserId,
          directoryUsers = directoryUsers,
          onDismiss = { pollResultsTargetId = null },
        )
      }
    }
  }

  // Video Note Recorder Dialog (opened when holding the Video Note mode button)
  if (showVideoNoteRecorder) {
    VideoNoteRecorderDialog(
      onDismiss = { showVideoNoteRecorder = false },
      onSendRecordedVideoNote = { file, durationMs ->
        showVideoNoteRecorder = false
        onSendVideoNoteFile(file, durationMs)
      },
      onPickGalleryVideoAsCircle = { uri ->
        showVideoNoteRecorder = false
        onSendMediaAttachment(uri, MessageType.VIDEO_NOTE, "")
      },
    )
  }

  // Full-Screen Decrypted Image Preview
  previewImageState?.let { (file, title, msgItem) ->
    FullScreenImagePreviewDialog(
      file = file,
      title = title,
      onDismiss = { previewImageState = null },
      onOpenExternal = { openDecryptedFileWithSystem(context, file, "image/*") },
      onDownload = { onDownloadMedia(msgItem) },
    )
  }

  // Full-Screen Decrypted Video Player
  playVideoState?.let { (file, title, msgItem) ->
    FullScreenVideoPlayerDialog(
      file = file,
      title = title,
      onDismiss = { playVideoState = null },
      onOpenExternal = { openDecryptedFileWithSystem(context, file, "video/*") },
      onDownload = { onDownloadMedia(msgItem) },
    )
  }

  // Channel Comments Bottom Sheet
  activeCommentMessage?.let { post ->
    ModalBottomSheet(onDismissRequest = { onOpenComments(null) }) {
      Box(modifier = Modifier.fillMaxWidth().imePadding().navigationBarsPadding()) {
        ChannelCommentsSheet(
          post = post,
          commentsState = commentsState,
          onSendComment = onSendComment,
        )
      }
    }
  }

  // E2EE Security & Per-Chat Notification Settings Dialog
  if (showSecurityAndPrefsDialog) {
    var mutedState by remember(chatPref) { mutableStateOf(chatPref?.muted ?: false) }
    var soundState by remember(chatPref) { mutableStateOf(chatPref?.soundEnabled ?: true) }
    var vibrateState by remember(chatPref) { mutableStateOf(chatPref?.vibrateEnabled ?: true) }

    AlertDialog(
      onDismissRequest = { showSecurityAndPrefsDialog = false },
      title = { Text("Безопасность и уведомления чата") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            shape = RoundedCornerShape(14.dp),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (encryptMessagesEnabled) "Шифровать сообщения (AES-256-GCM)" else "Сообщения без шифрования",
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "Отпечаток ключа:\n${chatRoom.keyFingerprint}",
                    style = MaterialTheme.typography.labelSmall,
                  )
                }
                Switch(
                  checked = encryptMessagesEnabled,
                  onCheckedChange = onSetEncryptMessagesEnabled,
                  modifier = Modifier.testTag("chat_encrypt_messages_switch"),
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Отключить уведомления")
            Switch(checked = mutedState, onCheckedChange = { mutedState = it })
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Звук уведомлений")
            Switch(checked = soundState, onCheckedChange = { soundState = it }, enabled = !mutedState)
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Вибрация")
            Switch(checked = vibrateState, onCheckedChange = { vibrateState = it }, enabled = !mutedState)
          }
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            onUpdateChatNotificationDetails(mutedState, soundState, vibrateState)
            showSecurityAndPrefsDialog = false
          },
        ) { Text("Сохранить") }
      },
      dismissButton = {
        Row {
          if (chatRoom.parsedType == ChatType.GROUP) {
            TextButton(
              onClick = {
                showSecurityAndPrefsDialog = false
                showLeaveGroupConfirm = true
              },
              modifier = Modifier.testTag("dialog_leave_group_button"),
            ) {
              Text("Выйти", color = MaterialTheme.colorScheme.error)
            }
          }
          TextButton(
            onClick = {
              showSecurityAndPrefsDialog = false
              showCustomizationSheet = true
            },
          ) { Text("Оформление") }
          TextButton(onClick = { showSecurityAndPrefsDialog = false }) { Text("Закрыть") }
        }
      },
    )
  }

  // Per-Chat Customization Sheet
  if (showCustomizationSheet) {
    val customizeSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showCustomizationSheet = false },
      sheetState = customizeSheetState,
    ) {
      Box(modifier = Modifier.fillMaxWidth().imePadding().navigationBarsPadding()) {
        ChatCustomizationSheet(
          initialWallpaperRaw = resolvedWallpaperRaw,
          customImagePath = chatCustomWallpaperImagePath.ifBlank { effectiveWallpaperImagePath },
          initialDimPercent = defaultWallpaperDimPercent,
          initialPattern = wallpaperPattern,
          initialPatternOpacity = patternOpacity,
          initialBubbleTransparency = bubbleTransparency,
          initialAccent = bubbleAccent,
          initialShape = bubbleShape,
          initialFontScale = fontScale,
          isDarkTheme = isDarkTheme,
          onPickImageUri = { uri, pat, opq, trans, acc, shp, fs ->
            onPickChatWallpaperImage(uri, pat, opq, trans, acc, shp, fs)
          },
          onClearImage = onClearChatWallpaperImage,
          onDimPercentChange = onSetWallpaperDimPercent,
          onSaveRaw = { wpRaw, pat, opq, trans, acc, shp, fs ->
            showCustomizationSheet = false
            if (onUpdateChatCustomizationRaw != null) {
              onUpdateChatCustomizationRaw(wpRaw, pat, opq, trans, acc, shp, fs)
            } else {
              val parsedTheme = ChatWallpaperTheme.fromRaw(wpRaw)
              if (onUpdateChatCustomizationDetails != null) {
                onUpdateChatCustomizationDetails(parsedTheme, pat, opq, trans, acc, shp, fs)
              } else {
                onUpdateChatCustomization(parsedTheme, acc, shp, fs)
              }
            }
          },
        )
      }
    }
  }

  // Direct Chat Hub Sheet (Alias, Private Peer Note, Quick Toggles, E2EE Safety Number)
  if (showDirectHubSheet && chatRoom.parsedType == ChatType.DIRECT) {
    ModalBottomSheet(onDismissRequest = { showDirectHubSheet = false }) {
      Box(modifier = Modifier.fillMaxWidth().imePadding().navigationBarsPadding()) {
        DirectChatHubSheet(
          chatRoom = chatRoom,
          currentUserId = currentUserId,
          peerProfile = peerProfile,
          resolvedTitle = resolvedRoomDisplayTitle,
          initialAlias = peerAlias,
          initialNote = peerNote,
          myPublicKey = myPublicKey,
          chatPref = chatPref,
          selfDestructSec = selfDestructSec,
          isPinned = isPinned,
          isArchived = isArchived,
          isBiometricallyLocked = isBiometricallyLocked,
          isPeerContact = peerProfile != null && peerProfile.userId in directContactUids,
          viewerSharesLastSeen = viewerSharesLastSeen,
          animatedAvatarsEnabled = animatedAvatarsEnabled,
          onSaveAlias = onSavePeerAlias,
          onSaveNote = onSavePeerNote,
          onUpdateNotifications = onUpdateChatNotificationDetails,
          onTogglePin = onTogglePinChat,
          onToggleArchive = onToggleArchiveChat,
          onToggleBiometricLock = {
            val wantLock = !isBiometricallyLocked
            NovaBiometricManager.authenticate(
              context = context,
              title = if (wantLock) "Защитить чат биометрией" else "Снять защиту чата",
              subtitle = "Подтвердите личность для «$resolvedRoomDisplayTitle»",
              negativeButtonText = "Отмена",
              allowDeviceCredentialFallback = true,
              onSuccess = {
                biometricGateError = null
                onToggleChatBiometricLock(wantLock)
              },
              onError = { _, msg ->
                if (msg.isNotBlank()) biometricGateError = msg
              },
            )
          },
          onOpenSelfDestruct = { showSelfDestructDialog = true },
          onOpenCustomization = { showCustomizationSheet = true },
          onOpenMediaGallery = { showMediaGridViewer = true },
          onStartCall = peerProfile?.let { p -> { onStartCall(p, false) } },
          onInspectPeer = peerProfile?.let { p -> { onInspectUser(p) } },
          onOpenPeerQr = onOpenPeerQr,
          onDismiss = { showDirectHubSheet = false },
        )
      }
    }
  }

  // Group & Channel Info, Links, @username & Members Sheet
  if (showGroupMembersSheet && (chatRoom.parsedType == ChatType.GROUP || chatRoom.parsedType == ChatType.CHANNEL)) {
    ModalBottomSheet(onDismissRequest = { showGroupMembersSheet = false }) {
      Box(modifier = Modifier.fillMaxWidth().imePadding().navigationBarsPadding()) {
        RoomInfoAndLinksSheet(
          chatRoom = chatRoom,
          currentUserId = currentUserId,
          directoryUsers = directoryUsers,
          directContactUids = directContactUids,
          viewerSharesLastSeen = viewerSharesLastSeen,
          onAddMembers = { uids ->
            showGroupMembersSheet = false
            onAddGroupMembers(uids)
          },
          onRemoveMember = onRemoveGroupMember,
          onUpdateRoomLinks = onUpdateRoomLinks,
          onLeaveGroup = {
            showGroupMembersSheet = false
            showLeaveGroupConfirm = true
          },
        )
      }
    }
  }

  if (showExportDialog) {
    val baseFileName = remember(chatRoom.id, resolvedRoomDisplayTitle) {
      resolvedRoomDisplayTitle
        .ifBlank { chatRoom.id }
        .lowercase(Locale.ROOT)
        .replace(Regex("[^a-zа-я0-9_-]+"), "_")
        .trim('_')
        .ifBlank { "notechat_chat" }
        .take(36)
    }
    AlertDialog(
      onDismissRequest = { showExportDialog = false },
      icon = { Icon(Icons.Filled.Download, contentDescription = null, tint = NovaCyan) },
      title = { Text("Экспорт истории чата") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Сохранить «$resolvedRoomDisplayTitle» (${msgList.size} сообщ.) локально для резервной копии.",
            style = MaterialTheme.typography.bodyMedium,
          )
          Button(
            onClick = {
              showExportDialog = false
              exportPdfLauncher.launch("${baseFileName}_history.pdf")
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("export_pdf_button"),
          ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Сохранить как PDF (.pdf)")
          }
          OutlinedButton(
            onClick = {
              val txt = onBuildExportContent(false)
              pendingExportPayload = txt to "TXT"
              showExportDialog = false
              exportTxtLauncher.launch("${baseFileName}_history.txt")
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("export_txt_button"),
          ) {
            Text("Сохранить как текст (.txt)")
          }
          OutlinedButton(
            onClick = {
              val json = onBuildExportContent(true)
              pendingExportPayload = json to "JSON"
              showExportDialog = false
              exportJsonLauncher.launch("${baseFileName}_history.json")
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("export_json_button"),
          ) {
            Text("Сохранить как JSON (.json)")
          }
          OutlinedButton(
            onClick = {
              showExportDialog = false
              showEncryptedArchivePasswordDialog = true
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("export_encrypted_zip_button"),
          ) {
            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Зашифрованный архив (.zip)")
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showExportDialog = false }) { Text("Закрыть") }
      },
    )
  }

  if (showEncryptedArchivePasswordDialog) {
    var archivePassword by remember(chatRoom.id) { mutableStateOf("") }
    var archivePasswordConfirm by remember(chatRoom.id) { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var archiveError by remember { mutableStateOf<String?>(null) }
    val baseZipName = remember(chatRoom.id, resolvedRoomDisplayTitle) {
      resolvedRoomDisplayTitle
        .ifBlank { chatRoom.id }
        .lowercase(Locale.ROOT)
        .replace(Regex("[^a-zа-я0-9_-]+"), "_")
        .trim('_')
        .ifBlank { "notechat_chat" }
        .take(36)
    }
    AlertDialog(
      onDismissRequest = { showEncryptedArchivePasswordDialog = false },
      icon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = NovaCyan) },
      title = { Text("Зашифрованный архив чата") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "История переписки будет зашифрована алгоритмом AES-256-GCM (PBKDF2-SHA256) и упакована в локальный ZIP-архив.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = archivePassword,
            onValueChange = {
              archivePassword = it
              archiveError = null
            },
            label = { Text("Пароль архива (от 6 символов)") },
            singleLine = true,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
              IconButton(onClick = { passwordVisible = !passwordVisible }) {
                Icon(
                  imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                  contentDescription = if (passwordVisible) "Скрыть пароль" else "Показать пароль",
                )
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("export_archive_password_input"),
          )
          OutlinedTextField(
            value = archivePasswordConfirm,
            onValueChange = {
              archivePasswordConfirm = it
              archiveError = null
            },
            label = { Text("Повторите пароль") },
            singleLine = true,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("export_archive_password_confirm_input"),
          )
          archiveError?.let { err ->
            Text(
              text = err,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      },
      dismissButton = {
        TextButton(onClick = { showEncryptedArchivePasswordDialog = false }) { Text("Отмена") }
      },
      confirmButton = {
        Button(
          onClick = {
            when {
              archivePassword.length < 6 -> archiveError = "Минимум 6 символов в пароле"
              archivePassword != archivePasswordConfirm -> archiveError = "Пароли не совпадают"
              else -> {
                val zipBytes = runCatching { onBuildEncryptedArchiveZip(archivePassword) }
                if (zipBytes.isSuccess && zipBytes.getOrThrow().isNotEmpty()) {
                  pendingEncryptedArchiveBytes = zipBytes.getOrThrow()
                  showEncryptedArchivePasswordDialog = false
                  exportEncryptedZipLauncher.launch("${baseZipName}_encrypted_backup.zip")
                } else {
                  archiveError = zipBytes.exceptionOrNull()?.localizedMessage ?: "Не удалось создать архив"
                }
              }
            }
          },
          modifier = Modifier.testTag("confirm_export_encrypted_zip_button"),
        ) {
          Text("Создать архив")
        }
      },
    )
  }

  if (showScheduleDialog) {
    var customMinutesText by remember(chatRoom.id) { mutableStateOf("30") }
    val customMinutes = customMinutesText.toLongOrNull()?.coerceIn(1L, 43_200L)
    val draftToSchedule = inputText
    val submitScheduleAt: (Long) -> Unit = { triggerAtMs ->
      if (draftToSchedule.isNotBlank()) {
        setInputTextValue("")
        onDraftChanged("")
        onMessageInputChanged("")
        replyingToMsg = null
        showScheduleDialog = false
        onScheduleMessage(draftToSchedule, triggerAtMs)
      }
    }
    AlertDialog(
      onDismissRequest = { showScheduleDialog = false },
      icon = { Icon(Icons.Filled.Schedule, contentDescription = null, tint = NovaCyan) },
      title = { Text("Запланировать сообщение") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = draftToSchedule,
              style = MaterialTheme.typography.bodySmall,
              maxLines = 3,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(10.dp),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = { submitScheduleAt(System.currentTimeMillis() + 15 * 60_000L) },
              modifier = Modifier.weight(1f).testTag("schedule_preset_15m"),
            ) {
              Text("+15 мин", maxLines = 1)
            }
            OutlinedButton(
              onClick = { submitScheduleAt(System.currentTimeMillis() + 60 * 60_000L) },
              modifier = Modifier.weight(1f).testTag("schedule_preset_1h"),
            ) {
              Text("+1 час", maxLines = 1)
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = { submitScheduleAt(System.currentTimeMillis() + 3 * 60 * 60_000L) },
              modifier = Modifier.weight(1f).testTag("schedule_preset_3h"),
            ) {
              Text("+3 часа", maxLines = 1)
            }
            OutlinedButton(
              onClick = {
                val cal = Calendar.getInstance().apply {
                  add(Calendar.DAY_OF_YEAR, 1)
                  set(Calendar.HOUR_OF_DAY, 9)
                  set(Calendar.MINUTE, 0)
                  set(Calendar.SECOND, 0)
                  set(Calendar.MILLISECOND, 0)
                }
                submitScheduleAt(cal.timeInMillis)
              },
              modifier = Modifier.weight(1f).testTag("schedule_preset_tomorrow"),
            ) {
              Text("Завтра 09:00", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
          OutlinedTextField(
            value = customMinutesText,
            onValueChange = { raw ->
              customMinutesText = raw.filter { it.isDigit() }.take(5)
            },
            label = { Text("Через сколько минут") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("schedule_custom_minutes_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val mins = customMinutes ?: 15L
            submitScheduleAt(System.currentTimeMillis() + mins * 60_000L)
          },
          enabled = draftToSchedule.isNotBlank() && customMinutes != null,
          modifier = Modifier.testTag("schedule_confirm_button"),
        ) {
          Text("Запланировать")
        }
      },
      dismissButton = {
        TextButton(onClick = { showScheduleDialog = false }) { Text("Отмена") }
      },
    )
  }

  if (showScheduledSheet) {
    val scheduleDateFmt = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }
    ModalBottomSheet(
      onDismissRequest = { showScheduledSheet = false },
      modifier = Modifier.testTag("scheduled_messages_sheet"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .imePadding()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Отложенные сообщения (${scheduledMessages.size})",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        if (scheduledMessages.isEmpty()) {
          Text(
            text = "Нет запланированных сообщений в этом чате.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp),
          )
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .height(280.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 18.dp),
          ) {
            items(scheduledMessages.sortedBy { it.scheduledAtMillis }, key = { it.id }) { task ->
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      Icon(Icons.Filled.Schedule, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(16.dp))
                      Text(
                        text = scheduleDateFmt.format(Date(task.scheduledAtMillis)),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = NovaCyan,
                      )
                    }
                    Row {
                      TextButton(
                        onClick = { onSendScheduledMessageNow(task) },
                        modifier = Modifier.testTag("send_scheduled_now_${task.id}"),
                      ) {
                        Text("Отправить сейчас")
                      }
                      IconButton(
                        onClick = { onCancelScheduledMessage(task.id) },
                        modifier = Modifier.testTag("cancel_scheduled_${task.id}"),
                      ) {
                        Icon(
                          Icons.Filled.Delete,
                          contentDescription = "Отменить отложенное сообщение",
                          tint = MaterialTheme.colorScheme.error,
                        )
                      }
                    }
                  }
                  Text(
                    text = task.text,
                    style = MaterialTheme.typography.bodyMedium,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showLeaveGroupConfirm) {
    val leaveLabel = when (chatRoom.parsedType) {
      ChatType.CHANNEL -> "Выйти из канала «${chatRoom.title}»?"
      ChatType.GROUP -> "Выйти из группы «${chatRoom.title}»?"
      else -> "Выйти из чата?"
    }
    AlertDialog(
      onDismissRequest = { showLeaveGroupConfirm = false },
      icon = {
        Icon(
          Icons.AutoMirrored.Filled.ExitToApp,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.error,
        )
      },
      title = { Text(leaveLabel) },
      text = {
        Text(
          "Вы перестанете получать сообщения этой комнаты. В группах и каналах права владельца передадутся автоматически, если остались участники.",
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showLeaveGroupConfirm = false
            onLeaveGroup()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("leave_group_confirm_button"),
        ) {
          Text("Выйти")
        }
      },
      dismissButton = {
        TextButton(onClick = { showLeaveGroupConfirm = false }) {
          Text("Отмена")
        }
      },
    )
  }

  if (showDeleteChatConfirm) {
    val deleteLabel = when (chatRoom.parsedType) {
      ChatType.CHANNEL -> "Удалить канал «${chatRoom.title}»?"
      ChatType.GROUP -> "Удалить группу «${chatRoom.title}»?"
      else -> "Удалить чат?"
    }
    AlertDialog(
      onDismissRequest = { showDeleteChatConfirm = false },
      icon = {
        Icon(
          Icons.Filled.Delete,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.error,
        )
      },
      title = { Text(deleteLabel) },
      text = {
        Text("Комната будет удалена для участников без возможности восстановления.")
      },
      confirmButton = {
        Button(
          onClick = {
            showDeleteChatConfirm = false
            onDeleteChat()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("delete_chat_confirm_button"),
        ) {
          Text("Удалить")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteChatConfirm = false }) {
          Text("Отмена")
        }
      },
    )
  }

  if (showSelfDestructDialog && chatRoom.parsedType == ChatType.DIRECT) {
    val activeSecretMsgsCount = remember(rawMsgList) {
      rawMsgList.count { it.raw.selfDestructSec > 0 }
    }
    AlertDialog(
      onDismissRequest = { showSelfDestructDialog = false },
      icon = {
        Icon(Icons.Filled.Security, contentDescription = null, tint = NovaCyan)
      },
      title = { Text("Секретный чат и таймер") },
      text = {
        Column(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
          Text(
            text = "Новые сообщения, медиа и файлы будут автоматически уничтожены и затёрты на устройстве после прочтения.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (secretScreenProtectionEnabled && selfDestructSec > 0) {
            Text(
              text = "🛡️ Защита от скриншотов (FLAG_SECURE) активна",
              style = MaterialTheme.typography.labelSmall,
              color = NovaCyan,
              fontWeight = FontWeight.SemiBold,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            SelfDestructTimerPreset.quickSecretPresets.forEach { preset ->
              val selected = selfDestructSec == preset.seconds
              Surface(
                color = if (selected) NovaCyan.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(10.dp),
                border = if (selected) BorderStroke(1.dp, NovaCyan) else null,
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(10.dp))
                  .clickable {
                    onSetSelfDestructSec(preset.seconds)
                    showSelfDestructDialog = false
                  }
                  .testTag("quick_secret_preset_${preset.seconds}"),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                ) {
                  Text(
                    text = preset.shortLabelRu,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) NovaCyan else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                  )
                }
              }
            }
          }
          Column(
            verticalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            SelfDestructTimerPreset.entries.forEach { preset ->
              val selected = selfDestructSec == preset.seconds
              Surface(
                color = if (selected) NovaCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(12.dp),
                border = if (selected) BorderStroke(1.dp, NovaCyan) else null,
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    onSetSelfDestructSec(preset.seconds)
                    showSelfDestructDialog = false
                  }
                  .testTag("self_destruct_preset_${preset.seconds}"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = preset.fullLabelRu,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) NovaCyan else MaterialTheme.colorScheme.onSurface,
                  )
                  if (selected) {
                    Icon(
                      imageVector = Icons.Filled.Done,
                      contentDescription = "Выбрано",
                      tint = NovaCyan,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }
          OutlinedButton(
            onClick = {
              showSelfDestructDialog = false
              onBurnSecretMessages()
            },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("burn_secret_messages_button"),
          ) {
            Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (activeSecretMsgsCount > 0) {
                "Сжечь таймерные сообщения ($activeSecretMsgsCount)"
              } else {
                "Сжечь таймерные сообщения"
              },
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showSelfDestructDialog = false }) {
          Text("Закрыть")
        }
      },
    )
  }

  if (showMiniGamesHubSheet) {
    ChatMiniGamesHubSheet(
      chatTitle = resolvedRoomDisplayTitle,
      persistedBestScores = miniGameBestScores,
      onDismiss = { showMiniGamesHubSheet = false },
      onLaunchMultiplayerGame = { gameType ->
        showMiniGamesHubSheet = false
        onLaunchChatGame(gameType)
      },
      onSelectSoloGame = { soloGame ->
        showMiniGamesHubSheet = false
        activeSoloChatGame = soloGame to 0
      },
    )
  }

  fullBoardGameId?.let { activeGameId ->
    val session = chatGamesById[activeGameId]
    if (session != null) {
      ChatGameFullBoardDialog(
        session = session,
        currentUserId = currentUserId,
        onDismiss = { fullBoardGameId = null },
        onJoinGame = onJoinChatGame,
        onPlayTicTacToe = onPlayTicTacToeCell,
        onPlayConnect4 = onPlayConnect4Column,
        onPlayNimMove = onPlayNimMove,
        onPlayRps = onPlayRpsChoice,
        onRollDiceDuel = onRollDiceDuel,
        onRematch = { finishedSession ->
          fullBoardGameId = null
          onRematchChatGame(finishedSession)
        },
      )
    } else {
      fullBoardGameId = null
    }
  }

  activeSoloChatGame?.let { (initialSoloGame, challengeScore) ->
    ChatSoloMiniGameDialog(
      initialGame = initialSoloGame,
      targetChallengeScore = challengeScore,
      persistedBestScores = miniGameBestScores,
      onPersistBestScore = onPersistMiniGameBestScore,
      onShareScoreToChat = { playedGame, score ->
        onShareSoloGameScore(playedGame, score)
      },
      onDismiss = { activeSoloChatGame = null },
    )
  }

  if (showBookmarksSheet) {
    ChatBookmarksSheet(
      currentChatId = chatRoom.id,
      bookmarks = bookmarks,
      onInsertIntoComposer = { snippetText ->
        val current = inputText.trimEnd()
        val combined = if (current.isEmpty()) snippetText else "$current\n$snippetText"
        setInputTextValue(combined)
      },
      onCopyText = { txt ->
        clipboardManager.setText(AnnotatedString(txt))
      },
      onCreateSnippet = { title, text ->
        scope.launch {
          bookmarks = withContext(Dispatchers.IO) {
            bookmarksStore.addSnippet(currentUserId, title, text)
          }
        }
      },
      onDeleteBookmark = { bookmarkId ->
        scope.launch {
          bookmarks = withContext(Dispatchers.IO) {
            bookmarksStore.deleteBookmark(currentUserId, bookmarkId)
          }
        }
      },
      onDismiss = { showBookmarksSheet = false },
    )
  }

  chatLanguagePickerMode?.let { pickerMode ->
    val currentSelection = when (pickerMode) {
      "VOICE" -> voiceTranscriptionLanguage
      else -> translationLanguage
    }
    val pickerTitle = when (pickerMode) {
      "VOICE" -> "Язык расшифровки голоса"
      else -> "Язык перевода сообщений"
    }
    NovaLanguagePickerBottomSheet(
      title = pickerTitle,
      selectedLanguage = currentSelection,
      onSelectLanguage = { chosen ->
        when (pickerMode) {
          "VOICE" -> {
            onSetVoiceTranscriptionLanguage(chosen)
            reTranscribeTargetMsg?.let { voiceMsg ->
              onTranscribeVoiceWithLanguage(voiceMsg, chosen)
            }
          }
          else -> onSetTranslationLanguage(chosen)
        }
        chatLanguagePickerMode = null
        reTranscribeTargetMsg = null
      },
      onDismiss = {
        chatLanguagePickerMode = null
        reTranscribeTargetMsg = null
      },
    )
  }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun MessageRow(
  item: DecryptedMessage,
  isMine: Boolean,
  isAi: Boolean,
  isDirectChat: Boolean = false,
  showIncomingSenderName: Boolean = true,
  showIncomingAvatar: Boolean = true,
  reserveIncomingAvatarSlot: Boolean = true,
  animateStickerBounce: Boolean = false,
  isBlockedSender: Boolean = false,
  isChannelPost: Boolean,
  isHighlighted: Boolean,
  searchQuery: String = "",
  isSearchMatch: Boolean = false,
  isActiveSearchMatch: Boolean = false,
  currentUserId: String,
  timeLabel: String,
  destructClockMs: Long = System.currentTimeMillis(),
  bubbleAccent: ChatBubbleAccent,
  bubbleShape: ChatBubbleShapeStyle,
  bubbleTransparency: Boolean = false,
  fontScale: ChatFontScale,
  globalFontScale: Float = 1.0f,
  animatedAvatarsEnabled: Boolean = true,
  senderAvatarAnimation: AvatarAnimationStyle = AvatarAnimationStyle.NONE,
  playbackState: VoicePlaybackState,
  voiceTranscript: String? = null,
  voiceTranscriptEntry: VoiceTranscriptEntry? = null,
  voiceTranscriptionLanguage: NovaAppLanguage = NovaAppLanguage.RUSSIAN,
  isTranscribingVoice: Boolean = false,
  translationLanguage: NovaAppLanguage = NovaAppLanguage.RUSSIAN,
  translationEntry: MessageTranslationEntry? = null,
  isTranslatingMessage: Boolean = false,
  onToggleVoicePlayback: () -> Unit,
  onSeekVoicePlayback: (Float) -> Unit = {},
  onCycleVoiceSpeed: () -> Unit = {},
  onSetVoiceSpeed: (Float) -> Unit = {},
  onTranscribeVoice: () -> Unit = {},
  onPickVoiceTranscriptionLanguage: () -> Unit = {},
  onTranslateMessage: () -> Unit = {},
  onToggleTranslationExpanded: () -> Unit = {},
  onPickTranslationLanguage: () -> Unit = {},
  onVotePoll: (Int) -> Unit = {},
  onRetractPollVote: () -> Unit = {},
  canManagePoll: Boolean = false,
  onTogglePollClosed: () -> Unit = {},
  onOpenPollResults: () -> Unit = {},
  onResolveMediaFile: suspend (DecryptedMessage) -> Result<File>,
  onOpenImagePreview: (File, String) -> Unit,
  onOpenVideoPlayer: (File, String) -> Unit,
  onOpenSystemFile: (File, String) -> Unit,
  onDownloadMedia: () -> Unit = {},
  onLongPressOrReact: () -> Unit,
  onDoubleTapReact: () -> Unit = {},
  onQuickReply: () -> Unit = {},
  onJumpToQuotedMessage: (String) -> Unit = {},
  onToggleReaction: (String) -> Unit,
  onOpenComments: () -> Unit,
  onAvatarClick: () -> Unit = {},
  installedStickerPackIds: Set<String> = DEFAULT_INSTALLED_STICKER_PACK_IDS,
  customStickerPacks: List<CustomStickerPack> = emptyList(),
  installedStoragePackIds: Set<String> = emptySet(),
  onOpenStickerPicker: () -> Unit = {},
  onInstallSharedStickerPack: (SharedStickerPackPayload) -> Unit = {},
  activeMusicTrackId: String? = null,
  isMusicPlaying: Boolean = false,
  musicProgressFraction: Float = 0f,
  onPlayChatAudioMessage: ((DecryptedMessage) -> Unit)? = null,
  bubbleCornerRadiusDp: Int = 18,
  bubbleTailStyle: BubbleTailStyle = BubbleTailStyle.CLASSIC_DROP,
  bubbleGradientAngleDeg: Int = 135,
  chatGameSession: ChatGameSession? = null,
  onJoinChatGame: (String) -> Unit = {},
  onPlayTicTacToeCell: (String, Int) -> Unit = { _, _ -> },
  onPlayConnect4Column: (String, Int) -> Unit = { _, _ -> },
  onPlayNimMove: (String, Int, Int) -> Unit = { _, _, _ -> },
  onPlayRpsChoice: (String, ChatGameEngine.RpsChoice) -> Unit = { _, _ -> },
  onRollDiceDuel: (String) -> Unit = {},
  onRematchChatGame: (ChatGameSession) -> Unit = {},
  onOpenSoloGameChallenge: (NovaMiniGame, Int) -> Unit = { _, _ -> },
  onOpenGameFullBoard: (ChatGameSession) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val msg = item.raw
  val uiStrings = LocalNovaStrings.current
  val haptic = LocalHapticFeedback.current
  val triggerLongPress: () -> Unit = {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    onLongPressOrReact()
  }
  val perfConfig = LocalNovaPerf.current
  val isDark = MaterialTheme.colorScheme.background.red < 0.2f
  val bubbleAlpha = when {
    !bubbleTransparency -> 1f
    isMine -> if (isDark) 0.84f else 0.88f
    else -> if (isDark) 0.78f else 0.84f
  }
  val isGradientOutgoing = isMine && bubbleAccent.isGradient
  val baseBubbleColor = when {
    isAi -> if (isDark) AiBubbleDark else AiBubbleLight
    isMine ->
      if (bubbleAccent == ChatBubbleAccent.DEFAULT) {
        if (isDark) OutgoingBubbleDark else OutgoingBubbleLight
      } else {
        Color(bubbleAccent.startHex(isDark))
      }
    else -> if (isDark) IncomingBubbleDark else IncomingBubbleLight
  }
  val bubbleColor = baseBubbleColor.copy(alpha = bubbleAlpha)
  val outgoingGradientBrush = remember(isGradientOutgoing, bubbleAccent, isDark, bubbleAlpha, bubbleGradientAngleDeg) {
    if (isGradientOutgoing) {
      novaAngledGradientBrush(
        colors = listOf(
          Color(bubbleAccent.startHex(isDark)).copy(alpha = bubbleAlpha),
          Color(bubbleAccent.endHex(isDark)).copy(alpha = bubbleAlpha),
        ),
        angleDeg = bubbleGradientAngleDeg,
      )
    } else {
      null
    }
  }
  val textColor = when {
    isMine -> Color.White
    else -> MaterialTheme.colorScheme.onSurface
  }
  val highlightBg = when {
    isActiveSearchMatch -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    isHighlighted -> NovaCyan.copy(alpha = 0.18f)
    isSearchMatch -> NovaCyan.copy(alpha = 0.10f)
    else -> Color.Transparent
  }
  val hasHighlightBorder = isHighlighted || isActiveSearchMatch
  var swipeOffsetPx by remember(msg.id) { mutableFloatStateOf(0f) }
  var isSwipingReply by remember(msg.id) { mutableStateOf(false) }
  val springSwipeOffsetPx by animateFloatAsState(
    targetValue = swipeOffsetPx,
    animationSpec = NovaMotion.messageSpring(),
    label = "bubble_swipe_spring",
  )

  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(highlightBg),
  ) {
    val activeOffset = if (isSwipingReply) swipeOffsetPx else springSwipeOffsetPx
    val swipeProgress = ((-activeOffset) / 68f).coerceIn(0f, 1f)
    if (swipeProgress > 0.05f) {
      Surface(
        color = if (swipeProgress >= 0.99f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = CircleShape,
        modifier = Modifier
          .align(Alignment.CenterEnd)
          .padding(end = 8.dp)
          .size(30.dp)
          .graphicsLayer {
            alpha = swipeProgress
            val s = 0.65f + 0.35f * swipeProgress
            scaleX = s
            scaleY = s
          },
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Reply,
            contentDescription = null,
            tint = if (swipeProgress >= 0.99f) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .pointerInput(msg.id) {
          var didTrigger = false
          detectHorizontalDragGestures(
            onDragStart = { isSwipingReply = true },
            onHorizontalDrag = { _, dragAmount ->
              val next = (swipeOffsetPx + dragAmount).coerceIn(-96f, 0f)
              swipeOffsetPx = next
              if (!didTrigger && next <= -68f) {
                didTrigger = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onQuickReply()
              }
            },
            onDragEnd = {
              isSwipingReply = false
              swipeOffsetPx = 0f
              didTrigger = false
            },
            onDragCancel = {
              isSwipingReply = false
              swipeOffsetPx = 0f
              didTrigger = false
            },
          )
        }
        .graphicsLayer {
          translationX = activeOffset * 0.48f
        }
        .padding(horizontal = if (isDirectChat) 4.dp else 2.dp, vertical = if (isDirectChat) 2.dp else 1.dp),
      horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
      verticalAlignment = Alignment.Bottom,
    ) {
    if (!isMine && reserveIncomingAvatarSlot) {
      if (showIncomingAvatar) {
        NovaAvatar(
          displayName = msg.senderName,
          avatarUrl = msg.senderAvatarUrl,
          avatarPreset = msg.senderAvatarPreset,
          status = UserStatus.ONLINE,
          showStatusBadge = false,
          avatarAnimation = if (animatedAvatarsEnabled) senderAvatarAnimation else AvatarAnimationStyle.NONE,
          animatePulse = animatedAvatarsEnabled && senderAvatarAnimation != AvatarAnimationStyle.NONE,
          size = 30.dp,
          modifier = Modifier
            .clip(CircleShape)
            .clickable(enabled = !isAi && msg.senderId != currentUserId, onClick = onAvatarClick)
            .testTag("message_sender_avatar_${msg.id}"),
        )
        Spacer(modifier = Modifier.width(6.dp))
      } else {
        Spacer(modifier = Modifier.width(36.dp))
      }
    }

    Column(
      horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
      modifier = Modifier.widthIn(
        max = when {
          isChannelPost -> 360.dp
          isDirectChat -> 320.dp
          else -> 296.dp
        },
      ),
    ) {
      if (msg.messageType == MessageType.STICKER.name) {
        val sharedPackPayload = remember(msg.stickerId, item.text) {
          NovaStickerPackShareCodec.decode(msg.stickerId, item.text)
        }
        if (sharedPackPayload != null) {
          val isPackInstalled = when (sharedPackPayload.kind) {
            SharedStickerPackKind.CATALOG -> sharedPackPayload.packId in installedStickerPackIds
            SharedStickerPackKind.CUSTOM ->
              customStickerPacks.any { it.id == sharedPackPayload.packId } &&
                sharedPackPayload.packId in installedStickerPackIds
            SharedStickerPackKind.CLOUD -> sharedPackPayload.packId in installedStoragePackIds
          }
          SharedStickerPackBubbleCard(
            payload = sharedPackPayload,
            isInstalled = isPackInstalled,
            isMine = isMine,
            onInstallOrOpen = {
              if (isPackInstalled) onOpenStickerPicker()
              else onInstallSharedStickerPack(sharedPackPayload)
            },
            messageId = msg.id,
            modifier = Modifier.testTag("message_bubble_${msg.id}"),
          )
        } else {
          val stickerInteraction = remember(msg.id) { MutableInteractionSource() }
          var stickerTapPulse by remember(msg.id) { mutableIntStateOf(0) }
          val lottieRawJson = remember(msg.mediaInlineBase64) {
            if (StickerLottieValidator.isLottieInlineBase64(msg.mediaInlineBase64)) {
              StickerLottieValidator.decodeLottieJson(msg.mediaInlineBase64)
            } else {
              null
            }
          }
          var isLottiePlaying by remember(msg.id) { mutableStateOf(true) }
          Box(
            modifier = Modifier
              .bubbleTapSpring(
                interactionSource = stickerInteraction,
                tapPulseKey = stickerTapPulse,
                pressedScale = 0.93f,
                popPeakScale = 1.055f,
              )
              .combinedClickable(
                interactionSource = stickerInteraction,
                indication = null,
                onClick = {
                  stickerTapPulse++
                  if (lottieRawJson != null) {
                    isLottiePlaying = !isLottiePlaying
                  } else {
                    onLongPressOrReact()
                  }
                },
                onLongClick = {
                  stickerTapPulse++
                  triggerLongPress()
                },
              )
              .testTag("message_bubble_${msg.id}"),
          ) {
            val customEmojiItem = remember(msg.stickerId, item.text) {
              NovaStickerCatalog.decodeCustomEmojiToken(msg.stickerId, item.text)
            }
            if (lottieRawJson != null) {
              NovaLottieStickerArtwork(
                rawJson = lottieRawJson,
                label = item.text,
                size = 156.dp,
                isPlaying = isLottiePlaying,
                showBadge = true,
                frameless = true,
                modifier = Modifier.testTag("chat_lottie_sticker_${msg.id}"),
              )
            } else if (msg.mediaUrl.isNotBlank() && msg.mediaUrl != "inline://sticker") {
              NovaRemoteStickerArtwork(
                imageUrl = msg.mediaUrl,
                label = item.text,
                size = 132.dp,
              )
            } else if (msg.mediaInlineBase64.isNotBlank()) {
              NovaInlineBase64StickerArtwork(
                inlineBase64 = msg.mediaInlineBase64,
                label = item.text,
                size = 132.dp,
              )
            } else if (customEmojiItem != null) {
              NovaCustomEmojiStickerArtwork(
                item = customEmojiItem,
                labelOverride = item.text,
                size = 132.dp,
                animateBounce = animateStickerBounce,
                enableLoopAnimation = true,
              )
            } else {
              val sticker = NovaStickerCatalog.findById(msg.stickerId) ?: NovaStickerCatalog.all.first()
              NovaStickerArtwork(
                sticker = sticker,
                size = 132.dp,
                animateBounce = animateStickerBounce,
                enableLoopAnimation = true,
              )
            }
          }
        }
      } else {
        val bubbleInteraction = remember(msg.id) { MutableInteractionSource() }
        var bubbleTapPulse by remember(msg.id) { mutableIntStateOf(0) }
        val useBubbleLiquidGlass = isDirectChat && LocalNovaLiquidGlassEnabled.current
        val isDarkBubble = com.example.ui.components.isNovaDarkSurface()
        val bubbleGlassAlpha = when {
          isMine && isDarkBubble -> 0.48f
          isMine -> 0.62f
          isDarkBubble -> 0.36f
          else -> 0.54f
        }
        val bubbleBorder = when {
          hasHighlightBorder -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
          useBubbleLiquidGlass -> rememberLiquidGlassBorder(
            accentColor = if (isMine) MaterialTheme.colorScheme.primary else NovaCyan,
            highlighted = false,
            width = 0.65.dp,
          )
          !isMine && !isDirectChat -> BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.24f))
          bubbleTransparency -> BorderStroke(0.5.dp, Color.White.copy(alpha = 0.25f))
          else -> null
        }
        val effectiveCornerDp = if (bubbleShape != ChatBubbleShapeStyle.ROUNDED) {
          bubbleShape.outerDp
        } else {
          bubbleCornerRadiusDp.coerceIn(6, 28)
        }
        val bubbleSurfaceShape = novaBubbleSurfaceShape(
          isMine = isMine,
          cornerRadiusDp = effectiveCornerDp,
          tailStyle = bubbleTailStyle,
        )
        val effectiveBubbleColor = when {
          outgoingGradientBrush != null -> Color.Transparent
          useBubbleLiquidGlass -> bubbleColor.copy(alpha = bubbleGlassAlpha)
          else -> bubbleColor
        }
        Surface(
          color = effectiveBubbleColor,
          shape = bubbleSurfaceShape,
          border = bubbleBorder,
          tonalElevation = if (useBubbleLiquidGlass || isMine) 0.dp else if (isDirectChat) 1.5.dp else 1.dp,
          shadowElevation = if (useBubbleLiquidGlass) 0.dp else if (isDirectChat) 0.5.dp else 0.dp,
          modifier = Modifier
            .bubbleTapSpring(
              interactionSource = bubbleInteraction,
              tapPulseKey = bubbleTapPulse,
              pressedScale = 0.955f,
              popPeakScale = 1.032f,
            )
            .novaBubbleTailDecoration(
              isMine = isMine,
              tailStyle = bubbleTailStyle,
              solidColor = if (useBubbleLiquidGlass) bubbleColor.copy(alpha = bubbleGlassAlpha) else bubbleColor,
              gradientBrush = outgoingGradientBrush,
            )
            .let { baseMod ->
              if (outgoingGradientBrush != null) {
                baseMod.background(
                  brush = outgoingGradientBrush,
                  shape = bubbleSurfaceShape,
                  alpha = if (useBubbleLiquidGlass) (if (isDarkBubble) 0.56f else 0.72f) else 1f,
                )
              } else {
                baseMod
              }
            }
            .combinedClickable(
              interactionSource = bubbleInteraction,
              indication = LocalIndication.current,
              onClick = {
                bubbleTapPulse++
                onLongPressOrReact()
              },
              onLongClick = {
                bubbleTapPulse++
                triggerLongPress()
              },
            )
            .testTag("message_bubble_${msg.id}"),
        ) {
          val bubbleMsgType = MessageType.fromRaw(msg.messageType)
          val isOverlayImageBubble = bubbleMsgType == MessageType.IMAGE &&
            !isBlockedSender &&
            !(!isMine && showIncomingSenderName) &&
            msg.forwardedFromName.isBlank() &&
            msg.replyToPreview.isBlank() &&
            msg.replyToMessageId.isBlank()
          Column(
            modifier = Modifier
              .then(
                if (useBubbleLiquidGlass) {
                  Modifier.novaLiquidGlassSheen(
                    accentColor = if (isMine) MaterialTheme.colorScheme.primary else NovaCyan,
                    intensity = if (isMine) 0.42f else 0.55f,
                  )
                } else {
                  Modifier
                },
              )
              .animateContentSize(animationSpec = NovaMotion.bubbleContentSizeSpring())
              .padding(
                horizontal = when {
                  isOverlayImageBubble -> 3.dp
                  isDirectChat -> 15.dp
                  else -> 14.dp
                },
                vertical = when {
                  isOverlayImageBubble -> 3.dp
                  isDirectChat -> 10.dp
                  else -> 9.dp
                },
              ),
          ) {
            if (!isMine && showIncomingSenderName) {
              Text(
                text = msg.senderName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(modifier = Modifier.height(2.dp))
            }

            if (msg.forwardedFromName.isNotBlank()) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                  .padding(bottom = 4.dp)
                  .testTag("message_forwarded_${msg.id}"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.Reply,
                  contentDescription = null,
                  tint = if (isMine) Color.White.copy(alpha = 0.85f) else NovaCyan,
                  modifier = Modifier.size(12.dp),
                )
                Text(
                  text = "Переслано от ${msg.forwardedFromName}",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Medium,
                  color = if (isMine) Color.White.copy(alpha = 0.85f) else NovaCyan,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            if (msg.replyToPreview.isNotBlank() || msg.replyToMessageId.isNotBlank()) {
              val quoteAccent = if (isMine) Color.White.copy(alpha = 0.9f) else NovaCyan
              val quoteBg = if (isMine) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh
              Surface(
                color = quoteBg,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(bottom = 6.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .clickable(enabled = msg.replyToMessageId.isNotBlank()) {
                    onJumpToQuotedMessage(msg.replyToMessageId)
                  }
                  .testTag("message_reply_quote_${msg.id}"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier = Modifier
                      .width(2.5.dp)
                      .height(26.dp)
                      .clip(RoundedCornerShape(50))
                      .background(quoteAccent),
                  )
                  Spacer(modifier = Modifier.width(7.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    if (msg.replyToSenderName.isNotBlank()) {
                      Text(
                        text = msg.replyToSenderName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = quoteAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    val quoteBodyStyle = MaterialTheme.typography.bodySmall.let { base ->
                      val scale = globalFontScale.coerceIn(0.80f, 1.50f)
                      base.copy(
                        fontSize = base.fontSize * scale,
                        lineHeight = base.lineHeight * scale,
                      )
                    }
                    Text(
                      text = buildHighlightedText(
                        msg.replyToPreview.ifBlank { uiStrings.messageInputPlaceholder },
                        searchQuery,
                        if (isMine) Color.White.copy(alpha = 0.25f) else NovaCyan.copy(alpha = 0.25f),
                        if (isMine) Color.White else MaterialTheme.colorScheme.primary,
                      ),
                      style = quoteBodyStyle,
                      color = if (isMine) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }

            val resolvedType = MessageType.fromRaw(msg.messageType)
            if (isBlockedSender) {
              Text(
                text = uiStrings.blockedUserMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
              )
            } else if (resolvedType == MessageType.VOICE) {
              VoiceMessageBubbleContent(
                message = item,
                isMine = isMine,
                textColor = textColor,
                playbackState = playbackState,
                transcript = voiceTranscript,
                transcriptEntry = voiceTranscriptEntry,
                transcriptionLanguage = voiceTranscriptionLanguage,
                isTranscribing = isTranscribingVoice,
                fontScaleMultiplier = fontScale.multiplier * globalFontScale.coerceIn(0.80f, 1.50f),
                onTogglePlayback = onToggleVoicePlayback,
                onSeekPlayback = onSeekVoicePlayback,
                onCycleSpeed = onCycleVoiceSpeed,
                onSetSpeed = onSetVoiceSpeed,
                onTranscribe = onTranscribeVoice,
                onPickTranscriptionLanguage = onPickVoiceTranscriptionLanguage,
                onLongPress = triggerLongPress,
              )
            } else if (resolvedType == MessageType.VIDEO_NOTE) {
              VideoNoteBubbleContent(
                message = item,
                isMine = isMine,
                textColor = textColor,
                onResolveMediaFile = onResolveMediaFile,
                onOpenFullVideo = onOpenVideoPlayer,
                onDownloadVideoNote = onDownloadMedia,
                onLongPress = triggerLongPress,
              )
            } else if (resolvedType == MessageType.POLL) {
              PollMessageBubbleContent(
                message = item,
                currentUserId = currentUserId,
                isMine = isMine,
                textColor = textColor,
                onVoteOption = onVotePoll,
                onLongPress = triggerLongPress,
                searchQuery = searchQuery,
                onRetractVote = onRetractPollVote,
                canManagePoll = canManagePoll,
                onToggleClosed = onTogglePollClosed,
                onShowResults = onOpenPollResults,
              )
            } else if (resolvedType == MessageType.GAME) {
              ChatGameMessageCard(
                session = chatGameSession,
                gameId = msg.gameId.ifBlank { msg.id },
                fallbackTitle = item.text,
                currentUserId = currentUserId,
                isIncoming = !isMine,
                onJoinGame = onJoinChatGame,
                onPlayTicTacToe = onPlayTicTacToeCell,
                onPlayConnect4 = onPlayConnect4Column,
                onPlayNimMove = onPlayNimMove,
                onPlayRps = onPlayRpsChoice,
                onRollDiceDuel = onRollDiceDuel,
                onRematch = onRematchChatGame,
                onOpenSoloGameForChallenge = onOpenSoloGameChallenge,
                onOpenFullBoard = onOpenGameFullBoard,
              )
            } else if (resolvedType == MessageType.IMAGE || resolvedType == MessageType.VIDEO || resolvedType == MessageType.FILE) {
              MediaMessageBubbleContent(
                message = item,
                isMine = isMine,
                textColor = textColor,
                onResolveMediaFile = onResolveMediaFile,
                onOpenImagePreview = onOpenImagePreview,
                onOpenVideoPlayer = onOpenVideoPlayer,
                onOpenSystemFile = onOpenSystemFile,
                onDownloadMedia = { onDownloadMedia() },
                onLongPress = triggerLongPress,
                activeMusicTrackId = activeMusicTrackId,
                isMusicPlaying = isMusicPlaying,
                musicProgressFraction = musicProgressFraction,
                onPlayAudioAttachment = onPlayChatAudioMessage,
                imageOverlayFooter = if (isOverlayImageBubble) {
                  {
                    Surface(
                      color = Color.Black.copy(alpha = 0.56f),
                      shape = RoundedCornerShape(50),
                      modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                      ) {
                        if (timeLabel.isNotBlank()) {
                          Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                          )
                        }
                        if (isMine) {
                          val resolvedStatus = msg.resolveDeliveryStatus(currentUserId, item.isPendingWrite)
                          val statusIcon = when {
                            item.isPendingWrite -> Icons.Filled.Schedule
                            resolvedStatus == MessageDeliveryStatus.SENT -> Icons.Filled.Done
                            else -> Icons.Filled.DoneAll
                          }
                          val statusTint = when {
                            item.isPendingWrite -> Color.White.copy(alpha = 0.65f)
                            resolvedStatus == MessageDeliveryStatus.SENT -> Color.White.copy(alpha = 0.85f)
                            resolvedStatus == MessageDeliveryStatus.DELIVERED -> Color.White.copy(alpha = 0.95f)
                            else -> if (isDark) TelegramReadTickDark else NovaCyan
                          }
                          Icon(
                            imageVector = statusIcon,
                            contentDescription = if (item.isPendingWrite) "Отправляется" else resolvedStatus.labelRu,
                            tint = statusTint,
                            modifier = Modifier
                              .size(14.dp)
                              .testTag("message_status_${msg.id}"),
                          )
                        }
                      }
                    }
                  }
                } else {
                  null
                },
              )
            } else {
              val pureEmojis = remember(item.text, searchQuery) {
                if (searchQuery.isBlank()) NovaEmojiParser.extractPureEmojis(item.text, maxCount = 3)
                else emptyList()
              }
              if (pureEmojis.isNotEmpty()) {
                AnimatedChatEmojiCluster(
                  emojis = pureEmojis,
                  animate = true,
                  modifier = Modifier.testTag("animated_emoji_message_${msg.id}"),
                )
              } else {
                val effectiveMultiplier = fontScale.multiplier * globalFontScale.coerceIn(0.80f, 1.50f)
                val scaledStyle = MaterialTheme.typography.bodyLarge.copy(
                  fontSize = MaterialTheme.typography.bodyLarge.fontSize * effectiveMultiplier,
                  lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * effectiveMultiplier,
                )
                val textHighlightBg = if (isMine) Color.White.copy(alpha = 0.28f) else NovaCyan.copy(alpha = 0.28f)
                val textHighlightFg = if (isMine) Color.White else MaterialTheme.colorScheme.primary
                NovaFormattedMessageText(
                  text = item.text,
                  searchQuery = searchQuery,
                  style = scaledStyle,
                  color = textColor,
                  isMine = isMine,
                  highlightBackground = textHighlightBg,
                  highlightTextColor = textHighlightFg,
                )
              }
            }

            val canTranslateTextBubble =
              !isBlockedSender &&
                !isMine &&
                resolvedType == MessageType.TEXT &&
                item.text.isNotBlank()
            if (canTranslateTextBubble || isTranslatingMessage || translationEntry != null) {
              Spacer(modifier = Modifier.height(6.dp))
              if (isTranslatingMessage) {
                Surface(
                  color = if (isMine) Color.White.copy(alpha = 0.14f)
                  else MaterialTheme.colorScheme.surfaceContainerHigh,
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("translating_message_indicator_${msg.id}"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(13.dp),
                      strokeWidth = 1.6.dp,
                      color = NovaCyan,
                    )
                    Text(
                      text = "Перевод на ${translationLanguage.nativeName}...",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              } else if (translationEntry != null && translationEntry.isExpanded) {
                Surface(
                  color = if (isMine) Color.White.copy(alpha = 0.14f)
                  else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(
                    width = 0.75.dp,
                    color = if (translationEntry.isError) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                    else NovaCyan.copy(alpha = 0.32f),
                  ),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("translated_message_block_${msg.id}"),
                ) {
                  Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                          .minimumInteractiveComponentSize()
                          .clip(RoundedCornerShape(8.dp))
                          .clickable(onClick = onPickTranslationLanguage)
                          .padding(horizontal = 4.dp, vertical = 2.dp)
                          .testTag("translated_message_lang_${msg.id}"),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.Translate,
                          contentDescription = "Выбрать язык перевода",
                          tint = if (translationEntry.isError) MaterialTheme.colorScheme.error else NovaCyan,
                          modifier = Modifier.size(13.dp),
                        )
                        Text(
                          text = "${translationEntry.targetLanguage.flagEmoji} ${translationEntry.targetLanguage.nativeName}",
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.SemiBold,
                          color = if (translationEntry.isError) MaterialTheme.colorScheme.error else NovaCyan,
                        )
                      }
                      Text(
                        text = if (translationEntry.isError) uiStrings.retryLabel else uiStrings.hideTranslationLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                          .minimumInteractiveComponentSize()
                          .clip(RoundedCornerShape(8.dp))
                          .clickable {
                            if (translationEntry.isError) onTranslateMessage() else onToggleTranslationExpanded()
                          }
                          .padding(horizontal = 6.dp, vertical = 2.dp)
                          .testTag("toggle_translated_message_${msg.id}"),
                      )
                    }
                    val translatedMultiplier = fontScale.multiplier * globalFontScale.coerceIn(0.80f, 1.50f)
                    val scaledTranslatedStyle = MaterialTheme.typography.bodyMedium.copy(
                      fontSize = MaterialTheme.typography.bodyMedium.fontSize * translatedMultiplier,
                      lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * translatedMultiplier,
                    )
                    Text(
                      text = translationEntry.translatedText,
                      style = scaledTranslatedStyle,
                      color = if (translationEntry.isError) MaterialTheme.colorScheme.error else textColor,
                    )
                  }
                }
              } else if (canTranslateTextBubble) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .clip(RoundedCornerShape(10.dp))
                      .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f))
                      .clickable {
                        if (translationEntry != null && translationEntry.targetLanguage == translationLanguage && !translationEntry.isError) {
                          onToggleTranslationExpanded()
                        } else {
                          onTranslateMessage()
                        }
                      }
                      .padding(horizontal = 8.dp, vertical = 4.dp)
                      .testTag("translate_message_inline_${msg.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Translate,
                      contentDescription = uiStrings.translateButtonLabel,
                      tint = NovaCyan,
                      modifier = Modifier.size(13.dp),
                    )
                    Text(
                      text = if (translationEntry != null && !translationEntry.isError) {
                        "${uiStrings.translateButtonLabel} (${translationEntry.targetLanguage.code.uppercase()})"
                      } else {
                        "${uiStrings.translateButtonLabel} • ${translationLanguage.code.uppercase()}"
                      },
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.SemiBold,
                      color = NovaCyan,
                    )
                  }
                }
              }
            }

            if (!isOverlayImageBubble) {
            Spacer(modifier = Modifier.height(3.dp))
            Row(
              modifier = Modifier.align(Alignment.End),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              if (msg.hasSelfDestruct) {
                val remainingMs = msg.remainingDestructMillis(destructClockMs)
                val totalMs = (msg.selfDestructSec.toLong() * 1000L).coerceAtLeast(1000L)
                val rawProgress = if (msg.destructAtMillis > 0L) {
                  (remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                } else {
                  1f
                }
                val animatedProgress by animateFloatAsState(
                  targetValue = rawProgress,
                  animationSpec = tween(durationMillis = 320),
                  label = "destruct_ring_${msg.id}",
                )
                val isUrgent = msg.destructAtMillis > 0L && remainingMs <= 5_000L
                val timerTint = when {
                  isUrgent -> Color(0xFFFB7185)
                  isMine -> Color.White.copy(alpha = 0.90f)
                  else -> NovaCyan
                }
                val timerLabel = if (msg.destructAtMillis > 0L) {
                  NovaSelfDestructFormatter.formatRemaining(remainingMs)
                } else {
                  NovaSelfDestructFormatter.formatDuration(msg.selfDestructSec)
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                  modifier = Modifier.testTag("message_destruct_timer_${msg.id}"),
                ) {
                  if (msg.destructAtMillis > 0L) {
                    CircularProgressIndicator(
                      progress = { animatedProgress },
                      color = timerTint,
                      trackColor = timerTint.copy(alpha = 0.22f),
                      strokeWidth = 2.dp,
                      modifier = Modifier.size(11.dp),
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Filled.Timer,
                      contentDescription = "Таймер самоуничтожения",
                      tint = timerTint,
                      modifier = Modifier.size(11.dp),
                    )
                  }
                  Text(
                    text = timerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = timerTint,
                  )
                }
              }
              AnimatedVisibility(
                visible = msg.edited,
                enter = NovaMotion.bubbleSubItemEnter(perfConfig),
                exit = NovaMotion.bubbleSubItemExit(perfConfig),
              ) {
                Text(
                  text = "изм.",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isMine) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.testTag("message_edited_badge_${msg.id}"),
                )
              }
              if (timeLabel.isNotBlank()) {
                Text(
                  text = timeLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isMine) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (isMine) {
                val resolvedStatus = msg.resolveDeliveryStatus(currentUserId, item.isPendingWrite)
                val statusIcon = when {
                  item.isPendingWrite -> Icons.Filled.Schedule
                  resolvedStatus == MessageDeliveryStatus.SENT -> Icons.Filled.Done
                  else -> Icons.Filled.DoneAll
                }
                val statusContentDesc = if (item.isPendingWrite) {
                  "Отправляется"
                } else {
                  resolvedStatus.labelRu
                }
                val statusTint = when {
                  item.isPendingWrite -> Color.White.copy(alpha = 0.56f)
                  resolvedStatus == MessageDeliveryStatus.SENT -> Color.White.copy(alpha = 0.72f)
                  resolvedStatus == MessageDeliveryStatus.DELIVERED -> Color.White.copy(alpha = 0.92f)
                  else -> if (isDark) TelegramReadTickDark else TelegramReadTickLight
                }
                Icon(
                  imageVector = statusIcon,
                  contentDescription = statusContentDesc,
                  tint = statusTint,
                  modifier = Modifier
                    .size(15.dp)
                    .testTag("message_status_${msg.id}"),
                )
              }
            }
            }
          }
        }
      }

      // Reactions Bar with smooth spring enter/exit & layout transitions
      AnimatedVisibility(
        visible = msg.reactions.isNotEmpty(),
        enter = NovaMotion.bubbleSubItemEnter(perfConfig),
        exit = NovaMotion.bubbleSubItemExit(perfConfig),
      ) {
        Column {
          Spacer(modifier = Modifier.height(3.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.animateContentSize(animationSpec = NovaMotion.bubbleContentSizeSpring()),
          ) {
            msg.reactions.entries.forEach { (emoji, uids) ->
              androidx.compose.runtime.key(emoji) {
                val reactedByMe = currentUserId in uids
                val pillInteraction = remember(msg.id, emoji) { MutableInteractionSource() }
                val pillPopScale = remember(msg.id, emoji) { Animatable(0.84f) }
                LaunchedEffect(msg.id, emoji) {
                  pillPopScale.animateTo(
                    targetValue = 1f,
                    animationSpec = NovaMotion.discordPopSpring(),
                  )
                }
                val pillScale by animateFloatAsState(
                  targetValue = if (reactedByMe) 1.04f else 1.0f,
                  animationSpec = NovaMotion.discordPopSpring(),
                  label = "reaction_pill_scale",
                )
                Surface(
                  color =
                    if (reactedByMe) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                  border = if (reactedByMe) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                  shape = RoundedCornerShape(50),
                  modifier = Modifier
                    .graphicsLayer {
                      val combined = pillScale * pillPopScale.value
                      scaleX = combined
                      scaleY = combined
                    }
                    .discordPressScale(pillInteraction, pressedScale = 0.90f)
                    .clip(RoundedCornerShape(50))
                    .clickable(
                      interactionSource = pillInteraction,
                      indication = LocalIndication.current,
                      onClick = { onToggleReaction(emoji) },
                    ),
                ) {
                  Text(
                    text = "$emoji ${uids.size}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (reactedByMe) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }
            }
          }
        }
      }

      // Channel Post Comments Button
      if (isChannelPost) {
        Spacer(modifier = Modifier.height(4.dp))
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onOpenComments() }
            .testTag("open_comments_${msg.id}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.AutoMirrored.Filled.Comment,
              contentDescription = "Комментарии",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = "Комментарии (${msg.commentCount})",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }
    }
  }
}

@Composable
private fun ChannelCommentsSheet(
  post: DecryptedMessage,
  commentsState: UiState<List<DecryptedComment>>,
  onSendComment: (String) -> Unit,
) {
  var commentDraft by remember { mutableStateOf("") }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 8.dp),
  ) {
    Text(
      text = "Комментарии к посту",
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = post.text,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(modifier = Modifier.height(10.dp))

    when (commentsState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Text(commentsState.message, color = MaterialTheme.colorScheme.error)
      }
      is UiState.Success -> {
        if (commentsState.data.isEmpty()) {
          Box(modifier = Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
            Text("Пока нет комментариев. Станьте первым!", color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .height(220.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(commentsState.data, key = { it.raw.id }) { comment ->
              Row(verticalAlignment = Alignment.Top) {
                NovaAvatar(
                  displayName = comment.raw.authorName,
                  avatarUrl = comment.raw.authorAvatarUrl,
                  avatarPreset = comment.raw.authorAvatarPreset,
                  showStatusBadge = false,
                  size = 32.dp,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainer,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                      text = comment.raw.authorName,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(comment.text, style = MaterialTheme.typography.bodyMedium)
                  }
                }
              }
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedTextField(
        value = commentDraft,
        onValueChange = { commentDraft = it },
        placeholder = { Text("Написать комментарий...") },
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("channel_comment_input"),
      )
      Spacer(modifier = Modifier.width(8.dp))
      IconButton(
        onClick = {
          if (commentDraft.isNotBlank()) {
            onSendComment(commentDraft)
            commentDraft = ""
          }
        },
        enabled = commentDraft.isNotBlank(),
        modifier = Modifier.testTag("channel_comment_send_button"),
      ) {
        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Отправить комментарий")
      }
    }
  }
}

@Composable
private fun VoiceRecordingComposerInfo(
  recordingState: VoiceRecordingState,
  isHoldGesture: Boolean,
  onCancel: () -> Unit,
) {
  val perf = LocalNovaPerf.current
  val dotAlpha = if (perf.enablePulseAnimations) {
    val infinite = rememberInfiniteTransition(label = "rec_pulse")
    infinite.animateFloat(
      initialValue = 0.35f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
      label = "rec_dot_alpha",
    ).value
  } else {
    0.9f
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 4.dp, vertical = 4.dp)
      .testTag("voice_recording_bar"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(
      onClick = onCancel,
      modifier = Modifier
        .size(48.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.errorContainer)
        .testTag("voice_record_cancel_button"),
    ) {
      Icon(
        Icons.Filled.Delete,
        contentDescription = "Отменить запись",
        tint = MaterialTheme.colorScheme.onErrorContainer,
      )
    }
    Spacer(modifier = Modifier.width(6.dp))
    Surface(
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      shape = RoundedCornerShape(20.dp),
      modifier = Modifier.weight(1f),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(Color(0xFFEF4444).copy(alpha = dotAlpha)),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = VoicePlayerManager.formatDuration(recordingState.elapsedMs),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.width(8.dp))
        val bars = recordingState.amplitudes.ifEmpty { listOf(18, 32, 24, 48, 30, 56, 40, 28, 44, 22) }
        Row(
          modifier = Modifier
            .weight(1f)
            .height(22.dp)
            .testTag("voice_recording_live_waveform"),
          horizontalArrangement = Arrangement.spacedBy(2.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val maxVisible = if (isHoldGesture) 12 else 22
          bars.takeLast(maxVisible).forEach { level ->
            val targetFraction = (level.coerceIn(10, 100) / 100f)
            val animHeight = if (perf.enablePulseAnimations) {
              animateFloatAsState(
                targetValue = targetFraction,
                animationSpec = tween(70, easing = NovaMotion.EmphasizedDecelerate),
                label = "rec_bar_h",
              ).value
            } else {
              targetFraction
            }
            Box(
              modifier = Modifier
                .weight(1f)
                .height((animHeight * 20f).coerceAtLeast(3f).dp)
                .clip(RoundedCornerShape(4.dp))
                .background(NovaCyan),
            )
          }
        }
        if (isHoldGesture) {
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "← Отмена • ↑ Замок",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
          )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
          Icons.Filled.Lock,
          contentDescription = "E2EE шифрование",
          tint = NovaCyan,
          modifier = Modifier.size(14.dp),
        )
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VoiceMessageBubbleContent(
  message: DecryptedMessage,
  isMine: Boolean,
  textColor: Color,
  playbackState: VoicePlaybackState,
  transcript: String? = null,
  transcriptEntry: VoiceTranscriptEntry? = null,
  transcriptionLanguage: NovaAppLanguage = NovaAppLanguage.RUSSIAN,
  isTranscribing: Boolean = false,
  fontScaleMultiplier: Float = 1.0f,
  onTogglePlayback: () -> Unit,
  onSeekPlayback: (Float) -> Unit = {},
  onCycleSpeed: () -> Unit = {},
  onSetSpeed: (Float) -> Unit = {},
  onTranscribe: () -> Unit = {},
  onPickTranscriptionLanguage: () -> Unit = {},
  onLongPress: (() -> Unit)? = null,
) {
  val uiStrings = LocalNovaStrings.current
  val msg = message.raw
  val isActive = playbackState.activeMessageId == msg.id
  val isLoading = isActive && playbackState.isLoading
  val isPlaying = isActive && playbackState.isPlaying
  val progress = if (isActive) playbackState.progressFraction else 0f
  val bars = remember(msg.id, msg.mediaWaveform) {
    msg.mediaWaveform.ifEmpty {
      listOf(22, 48, 35, 76, 54, 88, 62, 40, 72, 92, 50, 38, 64, 80, 44, 28, 56, 70, 42, 66, 48, 34, 60, 30)
    }.take(28)
  }

  var transcriptExpanded by remember(msg.id, transcript) { mutableStateOf(!transcript.isNullOrBlank()) }
  val isErrorTranscript = transcript?.startsWith("Не удалось") == true

  Column(
    verticalArrangement = Arrangement.spacedBy(8.dp),
    modifier = Modifier.combinedClickable(
      onClick = { onLongPress?.invoke() },
      onLongClick = onLongPress,
    ),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.widthIn(min = 228.dp),
    ) {
      IconButton(
        onClick = onTogglePlayback,
        modifier = Modifier
          .size(48.dp)
          .clip(CircleShape)
          .background(
            if (isMine) Color.White.copy(alpha = 0.22f)
            else MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
          )
          .testTag("voice_play_button_${msg.id}"),
      ) {
        if (isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
          )
        } else {
          Icon(
            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = if (isPlaying) "Пауза" else "Воспроизвести голосовое",
            tint = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
          )
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        VoiceInteractiveWaveform(
          messageId = msg.id,
          bars = bars,
          isMine = isMine,
          isActive = isActive,
          isPlaying = isPlaying,
          progress = progress,
          onSeekPlayback = onSeekPlayback,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("voice_waveform_${msg.id}"),
        )
        Spacer(modifier = Modifier.height(6.dp))
        val totalMs = if (isActive && playbackState.durationMs > 0L) playbackState.durationMs else msg.mediaDurationMs
        val durationLabel = if (isActive && playbackState.currentPositionMs > 0L) {
          "${VoicePlayerManager.formatDuration(playbackState.currentPositionMs)} / ${VoicePlayerManager.formatDuration(totalMs)}"
        } else {
          VoicePlayerManager.formatDuration(totalMs)
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (msg.encrypted) {
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = "E2EE AES-256-GCM",
              tint = if (isMine) Color.White.copy(alpha = 0.85f) else NovaCyan,
              modifier = Modifier.size(12.dp),
            )
          }
          Text(
            text = durationLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = if (isMine) Color.White.copy(alpha = 0.9f) else textColor.copy(alpha = 0.85f),
          )
          Surface(
            color = if (isMine) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
              .defaultMinSize(minHeight = 28.dp)
              .clip(RoundedCornerShape(8.dp))
              .clickable(onClick = onCycleSpeed)
              .testTag("voice_speed_button_${msg.id}"),
          ) {
            Text(
              text = VoicePlayerManager.formatSpeedLabel(playbackState.playbackSpeed),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            )
          }
          Surface(
            color = if (isMine) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .defaultMinSize(minHeight = 28.dp)
              .clip(RoundedCornerShape(10.dp))
              .clickable(enabled = !isTranscribing) {
                when {
                  transcript.isNullOrBlank() || isErrorTranscript -> {
                    transcriptExpanded = true
                    onTranscribe()
                  }
                  else -> transcriptExpanded = !transcriptExpanded
                }
              }
              .testTag("transcribe_voice_${msg.id}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              if (isTranscribing) {
                CircularProgressIndicator(
                  modifier = Modifier.size(12.dp),
                  strokeWidth = 1.5.dp,
                  color = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
                )
              } else {
                Icon(
                  imageVector = Icons.Filled.AutoAwesome,
                  contentDescription = null,
                  tint = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(12.dp),
                )
              }
              Text(
                text = when {
                  isTranscribing -> "${uiStrings.voiceTranscribeBtn}..."
                  isErrorTranscript -> uiStrings.retryLabel
                  !transcript.isNullOrBlank() && transcriptExpanded -> uiStrings.hideLabel
                  !transcript.isNullOrBlank() -> uiStrings.voiceTranscribeBtn
                  else -> uiStrings.voiceTranscribeBtn
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
          Surface(
            color = if (isMine) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(10.dp))
              .clickable(enabled = !isTranscribing, onClick = onPickTranscriptionLanguage)
              .testTag("voice_transcript_lang_${msg.id}"),
          ) {
            Text(
              text = "${transcriptionLanguage.flagEmoji} ${transcriptionLanguage.code.uppercase()}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            )
          }
        }
        if (isActive) {
          Row(
            modifier = Modifier.padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            VoicePlayerManager.SPEED_OPTIONS.forEach { spd ->
              val label = VoicePlayerManager.formatSpeedLabel(spd)
              val selected = kotlin.math.abs(playbackState.playbackSpeed - spd) < 0.08f
              Surface(
                color = when {
                  selected && isMine -> Color.White
                  selected -> MaterialTheme.colorScheme.primary
                  isMine -> Color.White.copy(alpha = 0.16f)
                  else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .clickable { onSetSpeed(spd) }
                  .testTag("voice_speed_chip_${msg.id}_$label"),
              ) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color = when {
                    selected && isMine -> MaterialTheme.colorScheme.primary
                    selected -> MaterialTheme.colorScheme.onPrimary
                    isMine -> Color.White.copy(alpha = 0.9f)
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                  },
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                )
              }
            }
          }
        }
      }
    }

    if (!transcript.isNullOrBlank() && transcriptExpanded) {
      val summaryScope = rememberCoroutineScope()
      var summaryText by remember(msg.id, transcript) { mutableStateOf<String?>(null) }
      var isSummarizing by remember(msg.id, transcript) { mutableStateOf(false) }
      var summaryError by remember(msg.id, transcript) { mutableStateOf<String?>(null) }

      Surface(
        color = if (isMine) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("voice_transcript_${msg.id}"),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            val activeTranscriptLang = transcriptEntry?.targetLanguage ?: transcriptionLanguage
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${uiStrings.voiceTranscriptHeader} • ${activeTranscriptLang.flagEmoji} ${activeTranscriptLang.nativeName}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isMine) Color.White.copy(alpha = 0.85f) else NovaCyan,
              )
              val detectedSrc = transcriptEntry?.detectedLanguage
              if (!detectedSrc.isNullOrBlank()) {
                Text(
                  text = "$detectedSrc → ${activeTranscriptLang.nativeName}",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                  color = if (isMine) Color.White.copy(alpha = 0.68f) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            if (transcript.trim().length >= 24 && !isErrorTranscript && summaryText == null) {
              Surface(
                color = if (isMine) Color.White.copy(alpha = 0.2f) else NovaCyan.copy(alpha = 0.16f),
                shape = RoundedCornerShape(50),
                onClick = {
                  if (isSummarizing) return@Surface
                  isSummarizing = true
                  summaryError = null
                  summaryScope.launch {
                    val res = withContext(Dispatchers.IO) {
                      ChatAiReplyService.summarizeVoiceTranscript(transcript)
                    }
                    isSummarizing = false
                    res.fold(
                      onSuccess = { summaryText = it },
                      onFailure = { summaryError = it.localizedMessage ?: "Не удалось создать резюме" },
                    )
                  }
                },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("voice_summarize_${msg.id}"),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                  if (isSummarizing) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(12.dp),
                      strokeWidth = 1.5.dp,
                      color = if (isMine) Color.White else NovaCyan,
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Filled.AutoAwesome,
                      contentDescription = null,
                      tint = if (isMine) Color.White else NovaCyan,
                      modifier = Modifier.size(12.dp),
                    )
                  }
                  Text(
                    text = if (isSummarizing) uiStrings.voiceAnalyzingLabel else uiStrings.voiceAiSummaryBtn,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isMine) Color.White else NovaCyan,
                  )
                }
              }
            }
          }
          val clampedVoiceScale = fontScaleMultiplier.coerceIn(0.80f, 1.65f)
          val scaledVoiceBodyStyle = MaterialTheme.typography.bodySmall.copy(
            fontSize = MaterialTheme.typography.bodySmall.fontSize * clampedVoiceScale,
            lineHeight = MaterialTheme.typography.bodySmall.lineHeight * clampedVoiceScale,
          )
          Text(
            text = transcript,
            style = scaledVoiceBodyStyle,
            color = if (isMine) Color.White else textColor,
          )
          if (summaryText != null) {
            Surface(
              color = if (isMine) Color.Black.copy(alpha = 0.22f) else NovaCyan.copy(alpha = 0.12f),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("voice_summary_result_${msg.id}"),
            ) {
              Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                Text(
                  text = uiStrings.voiceSummaryTitle,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = if (isMine) Color.White else NovaCyan,
                )
                Text(
                  text = summaryText.orEmpty(),
                  style = scaledVoiceBodyStyle,
                  color = if (isMine) Color.White.copy(alpha = 0.95f) else textColor,
                )
              }
            }
          } else if (summaryError != null) {
            Text(
              text = summaryError.orEmpty(),
              style = MaterialTheme.typography.labelSmall,
              color = if (isMine) Color(0xFFFCA5A5) else MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FilledTonalActionPill(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  isDestructive: Boolean = false,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = if (isDestructive) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
    shape = RoundedCornerShape(14.dp),
    modifier = modifier
      .defaultMinSize(minHeight = 40.dp)
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ChatCustomizationSheet(
  initialWallpaperRaw: String,
  customImagePath: String,
  initialDimPercent: Int,
  initialPattern: ChatWallpaperPattern,
  initialPatternOpacity: Int,
  initialBubbleTransparency: Boolean,
  initialAccent: ChatBubbleAccent,
  initialShape: ChatBubbleShapeStyle,
  initialFontScale: ChatFontScale,
  isDarkTheme: Boolean,
  onPickImageUri: (Uri, ChatWallpaperPattern, Int, Boolean, ChatBubbleAccent, ChatBubbleShapeStyle, ChatFontScale) -> Unit,
  onClearImage: () -> Unit,
  onDimPercentChange: (Int) -> Unit,
  onSaveRaw: (
    String,
    ChatWallpaperPattern,
    Int,
    Boolean,
    ChatBubbleAccent,
    ChatBubbleShapeStyle,
    ChatFontScale,
  ) -> Unit,
) {
  var wallpaperRaw by remember(initialWallpaperRaw) { mutableStateOf(initialWallpaperRaw) }
  var dimPercent by remember(initialDimPercent) { mutableIntStateOf(initialDimPercent.coerceIn(0, 75)) }
  var pattern by remember { mutableStateOf(initialPattern) }
  var patternOpacity by remember { mutableIntStateOf(initialPatternOpacity.coerceIn(15, 100)) }
  var bubbleTransparency by remember { mutableStateOf(initialBubbleTransparency) }
  var accent by remember { mutableStateOf(initialAccent) }
  var shapeStyle by remember { mutableStateOf(initialShape) }
  var fontScale by remember { mutableStateOf(initialFontScale) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 8.dp)
      .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = "Оформление чата",
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
    )

    Text("Фон чата", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    ChatWallpaperStudioSection(
      wallpaperRaw = wallpaperRaw,
      customImagePath = customImagePath,
      imageTokenKey = "chat_bg",
      dimPercent = dimPercent,
      pattern = pattern,
      patternOpacity = patternOpacity,
      bubbleTransparency = bubbleTransparency,
      accent = accent,
      shapeStyle = shapeStyle,
      fontScale = fontScale,
      isDarkTheme = isDarkTheme,
      tagPrefix = "customize",
      showLivePreview = true,
      showDimSliderAlways = false,
      onWallpaperRawChange = { wallpaperRaw = it },
      onPatternSuggested = { pattern = it },
      onPickImageUri = { uri ->
        wallpaperRaw = ChatWallpaperResolver.encodeCustomImageToken("chat_bg")
        onPickImageUri(uri, pattern, patternOpacity, bubbleTransparency, accent, shapeStyle, fontScale)
      },
      onClearImage = {
        onClearImage()
        wallpaperRaw = ChatWallpaperTheme.DEFAULT.name
      },
      onDimPercentChange = {
        dimPercent = it
        onDimPercentChange(it)
      },
    )

    Text("Узор фона", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.testTag("customize_patterns_row"),
    ) {
      items(ChatWallpaperPattern.entries) { pat ->
        FilterChip(
          selected = pattern == pat,
          onClick = { pattern = pat },
          label = { Text(pat.labelRu) },
          modifier = Modifier.testTag("customize_pattern_${pat.name}"),
        )
      }
    }

    if (pattern != ChatWallpaperPattern.NONE) {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Яркость узора", style = MaterialTheme.typography.labelMedium)
          Text("$patternOpacity%", style = MaterialTheme.typography.labelMedium, color = NovaCyan)
        }
        Slider(
          value = patternOpacity.toFloat(),
          onValueChange = { patternOpacity = it.toInt().coerceIn(15, 100) },
          valueRange = 15f..100f,
          modifier = Modifier.testTag("customize_pattern_opacity_slider"),
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Полупрозрачные пузырьки", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Text(
          "Мягко пропускают сетку и градиент",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Switch(
        checked = bubbleTransparency,
        onCheckedChange = { bubbleTransparency = it },
        modifier = Modifier.testTag("customize_bubble_transparency_switch"),
      )
    }

    var accentFilterMode by remember { mutableIntStateOf(if (accent.isGradient) 1 else 0) }
    Text("Акцент и градиенты сообщений", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = accentFilterMode == 0,
        onClick = { accentFilterMode = 0 },
        label = { Text("Все (${ChatBubbleAccent.entries.size})") },
        modifier = Modifier.testTag("customize_accent_filter_all"),
      )
      FilterChip(
        selected = accentFilterMode == 1,
        onClick = { accentFilterMode = 1 },
        label = { Text("Градиенты (${ChatBubbleAccent.gradientPresets.size})") },
        modifier = Modifier.testTag("customize_accent_filter_gradients"),
      )
      FilterChip(
        selected = accentFilterMode == 2,
        onClick = { accentFilterMode = 2 },
        label = { Text("Сплошные") },
        modifier = Modifier.testTag("customize_accent_filter_solid"),
      )
    }
    val displayedAccents = remember(accentFilterMode) {
      when (accentFilterMode) {
        1 -> ChatBubbleAccent.gradientPresets
        2 -> ChatBubbleAccent.solidPresets
        else -> ChatBubbleAccent.entries
      }
    }
    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.testTag("customize_accents_row"),
    ) {
      items(displayedAccents) { acc ->
        val selected = accent == acc
        val swatchBrush = remember(acc, isDarkTheme) {
          Brush.linearGradient(
            listOf(Color(acc.startHex(isDarkTheme)), Color(acc.endHex(isDarkTheme))),
          )
        }
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { accent = acc }
            .padding(4.dp)
            .testTag("customize_accent_${acc.name}"),
        ) {
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(swatchBrush)
              .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) Color.White else MaterialTheme.colorScheme.outlineVariant,
                shape = CircleShape,
              ),
            contentAlignment = Alignment.Center,
          ) {
            if (selected) {
              Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            } else if (acc.isGradient) {
              Box(
                modifier = Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(Color.White.copy(alpha = 0.72f)),
              )
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(acc.labelRu, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
      }
    }

    Text("Форма пузырьков", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      ChatBubbleShapeStyle.entries.forEach { shp ->
        FilterChip(
          selected = shapeStyle == shp,
          onClick = { shapeStyle = shp },
          label = { Text(shp.labelRu) },
          modifier = Modifier.testTag("customize_shape_${shp.name}"),
        )
      }
    }

    Text("Размер текста", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      ChatFontScale.entries.forEach { fs ->
        FilterChip(
          selected = fontScale == fs,
          onClick = { fontScale = fs },
          label = { Text(fs.labelRu) },
          modifier = Modifier.testTag("customize_font_${fs.name}"),
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = {
          onClearImage()
          onSaveRaw(
            ChatWallpaperTheme.DEFAULT.name,
            ChatWallpaperPattern.NONE,
            55,
            false,
            ChatBubbleAccent.DEFAULT,
            ChatBubbleShapeStyle.ROUNDED,
            ChatFontScale.NORMAL,
          )
        },
        modifier = Modifier.weight(1f).height(48.dp),
      ) {
        Text("Сбросить")
      }
      Button(
        onClick = { onSaveRaw(wallpaperRaw, pattern, patternOpacity, bubbleTransparency, accent, shapeStyle, fontScale) },
        modifier = Modifier.weight(1f).height(48.dp).testTag("customize_save_button"),
      ) {
        Text("Применить")
      }
    }
  }
}

@Composable
private fun RoomInfoAndLinksSheet(
  chatRoom: ChatRoom,
  currentUserId: String,
  directoryUsers: List<DirectoryProfile>,
  directContactUids: Set<String> = emptySet(),
  viewerSharesLastSeen: Boolean = true,
  onAddMembers: (List<String>) -> Unit,
  onRemoveMember: (String) -> Unit = {},
  onUpdateRoomLinks: (username: String, regenerateInvite: Boolean, publicRoom: Boolean) -> Unit = { _, _, _ -> },
  onLeaveGroup: () -> Unit = {},
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val isChannel = chatRoom.parsedType == ChatType.CHANNEL
  val isOwner = chatRoom.ownerId == currentUserId

  var usernameInput by remember(chatRoom.id, chatRoom.username) { mutableStateOf(chatRoom.username) }
  var publicRoomState by remember(chatRoom.id, chatRoom.publicRoom) { mutableStateOf(chatRoom.publicRoom) }
  var copiedHint by remember { mutableStateOf<String?>(null) }

  var searchQuery by remember { mutableStateOf("") }
  val selectedNewUids = remember { mutableStateListOf<String>() }
  val dirMap = remember(directoryUsers) { directoryUsers.associateBy { it.userId } }
  val availableToAdd = remember(directoryUsers, chatRoom.memberUids, searchQuery) {
    val q = searchQuery.trim()
    directoryUsers.filter { profile ->
      profile.userId !in chatRoom.memberUids &&
        (q.isEmpty() ||
          profile.displayName.contains(q, ignoreCase = true) ||
          profile.novaId.contains(q, ignoreCase = true))
    }
  }

  val cleanUsername = NovaChatLinks.normalizeUsername(usernameInput)
  val validUsername = NovaChatLinks.isValidUsername(cleanUsername, allowEmpty = true)
  val inviteLink = NovaChatLinks.buildInviteLink(chatRoom.inviteCode)
  val usernameLink = NovaChatLinks.buildUsernameLink(cleanUsername)

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 8.dp)
      .testTag("room_info_links_sheet"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = if (isChannel) "Канал и ссылки" else "Группа, ссылки и участники",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Surface(
        color = if (chatRoom.publicRoom) NovaCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(50),
      ) {
        Text(
          text = if (chatRoom.publicRoom) "Публичный" else "Приватный",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color = if (chatRoom.publicRoom) NovaCyan else MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
      }
    }

    // Links & @username management for both public/private groups & channels
    Surface(
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("room_links_section"),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Пригласительная ссылка и @username",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )

        if (inviteLink.isNotBlank()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Filled.Link, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(18.dp))
            Text(
              text = inviteLink,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.Medium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier
                .weight(1f)
                .testTag("room_invite_link_text"),
            )
            IconButton(
              onClick = {
                clipboardManager.setText(AnnotatedString(inviteLink))
                copiedHint = "Ссылка-приглашение скопирована"
              },
              modifier = Modifier.size(36.dp).testTag("copy_invite_link_button"),
            ) {
              Icon(Icons.Filled.ContentCopy, contentDescription = "Скопировать ссылку", modifier = Modifier.size(18.dp))
            }
            IconButton(
              onClick = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(Intent.EXTRA_TEXT, "Присоединяйся в ${chatRoom.title}: $inviteLink")
                }
                context.startActivity(Intent.createChooser(shareIntent, "Поделиться ссылкой"))
              },
              modifier = Modifier.size(36.dp).testTag("share_invite_link_button"),
            ) {
              Icon(Icons.Filled.Share, contentDescription = "Поделиться ссылкой", modifier = Modifier.size(18.dp))
            }
          }
        }

        if (usernameLink.isNotBlank()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "@$cleanUsername • $usernameLink",
              style = MaterialTheme.typography.bodySmall,
              color = NovaCyan,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = {
                clipboardManager.setText(AnnotatedString(usernameLink))
                copiedHint = "Ссылка по @username скопирована"
              },
              modifier = Modifier.size(36.dp).testTag("copy_username_link_button"),
            ) {
              Icon(Icons.Filled.ContentCopy, contentDescription = "Скопировать @username ссылку", modifier = Modifier.size(18.dp))
            }
          }
        }

        if (copiedHint != null) {
          Text(
            text = copiedHint!!,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        if (isOwner) {
          OutlinedTextField(
            value = usernameInput,
            onValueChange = { usernameInput = it.take(33) },
            label = { Text("Юзернейм (@username)") },
            placeholder = { Text("nova_news") },
            prefix = { Text("@") },
            supportingText = {
              Text(
                if (!validUsername && cleanUsername.isNotEmpty()) {
                  "3–32 символа: латинские буквы, цифры и _"
                } else {
                  "Можно задать и для публичного, и для приватного ${if (isChannel) "канала" else "чата"}"
                },
              )
            },
            isError = cleanUsername.isNotEmpty() && !validUsername,
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("room_username_input"),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (publicRoomState) "Публичный (виден в каталоге)" else "Приватный (вход по ссылке)",
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.weight(1f),
            )
            Switch(
              checked = publicRoomState,
              onCheckedChange = { publicRoomState = it },
              modifier = Modifier.testTag("room_public_switch"),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = { onUpdateRoomLinks(cleanUsername, true, publicRoomState) },
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("regenerate_invite_link_button"),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Обновить ссылку", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Button(
              onClick = { onUpdateRoomLinks(cleanUsername, false, publicRoomState) },
              enabled = validUsername,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("save_room_links_button"),
            ) {
              Text("Сохранить")
            }
          }
        }
      }
    }

    if (!isChannel) {
      HorizontalDivider()
      Text(
        text = "Участники группы (${chatRoom.memberUids.size})",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )

      LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(chatRoom.memberUids, key = { it }) { memberUid ->
          val profile = dirMap[memberUid]
          val label = when {
            memberUid == currentUserId -> "Вы"
            profile != null && profile.displayName.isNotBlank() -> profile.displayName
            else -> memberUid.take(8)
          }
          val canKick = isOwner && memberUid != currentUserId && memberUid != chatRoom.ownerId
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(68.dp),
          ) {
            Box(contentAlignment = Alignment.TopEnd) {
              NovaAvatar(
                displayName = label,
                avatarUrl = profile?.avatarUrl.orEmpty(),
                avatarPreset = profile?.avatarPreset ?: "nova_cyan",
                status = profile?.parsedStatus ?: UserStatus.ONLINE,
                isOnline = profile?.isActivelyOnline() ?: true,
                size = 40.dp,
              )
              if (canKick) {
                Icon(
                  imageVector = Icons.Filled.RemoveCircleOutline,
                  contentDescription = "Удалить участника",
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable { onRemoveMember(memberUid) }
                    .testTag("kick_member_$memberUid"),
                )
              }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = label,
              style = MaterialTheme.typography.labelSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      HorizontalDivider()
      Text(
        text = "Добавить участников",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )

      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Поиск по имени или Notechat ID...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("group_add_search_input"),
      )

      if (availableToAdd.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(90.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Все доступные пользователи уже в группе",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .height(170.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(availableToAdd, key = { it.userId }) { candidate ->
            val isContact = candidate.userId in directContactUids
            val canInvite = candidate.canBeAddedToGroupBy(isContact)
            val checked = canInvite && candidate.userId in selectedNewUids
            Surface(
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = canInvite) {
                  if (checked) selectedNewUids.remove(candidate.userId) else selectedNewUids.add(candidate.userId)
                }
                .testTag("group_candidate_${candidate.userId}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Checkbox(
                  checked = checked,
                  enabled = canInvite,
                  onCheckedChange = { isChecked ->
                    if (isChecked) {
                      if (candidate.userId !in selectedNewUids) selectedNewUids.add(candidate.userId)
                    } else {
                      selectedNewUids.remove(candidate.userId)
                    }
                  },
                )
                NovaAvatar(
                  displayName = candidate.displayName,
                  avatarUrl = candidate.avatarUrl,
                  avatarPreset = candidate.avatarPreset,
                  status = candidate.parsedStatus,
                  isOnline = candidate.isOnlineVisibleTo(currentUserId, isContact, viewerSharesLastSeen),
                  size = 38.dp,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = candidate.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = if (!canInvite) {
                      "Запрещено настройками приватности"
                    } else {
                      "${candidate.novaId} • ${candidate.presenceLabelForViewer(currentUserId, isContact, viewerSharesLastSeen)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }

      Button(
        onClick = { onAddMembers(selectedNewUids.toList()) },
        enabled = selectedNewUids.isNotEmpty(),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("confirm_add_group_members_button"),
      ) {
        Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Добавить в группу (${selectedNewUids.size})")
      }
    }

    OutlinedButton(
      onClick = onLeaveGroup,
      colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 14.dp)
        .height(48.dp)
        .testTag("leave_group_button"),
    ) {
      Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Text(if (isChannel) "Выйти из канала" else "Выйти из группы")
    }
  }
}

private data class PendingMediaUpload(
  val uri: Uri,
  val kind: MessageType,
  val sourceLabel: String,
  val tempCaptureFile: File? = null,
)

private tailrec fun tailFindActivity(context: Context): Activity? =
  when (context) {
    is Activity -> context
    is ContextWrapper -> tailFindActivity(context.baseContext)
    else -> null
  }


