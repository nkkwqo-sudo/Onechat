package com.example.ui.viewmodel

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.util.Log
import android.util.LruCache
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.CallServiceAction
import com.example.audio.NovaCallForegroundService
import com.example.audio.NovaCallServiceBridge
import com.example.audio.NovaMusicPlayerManager
import com.example.audio.NovaSoundPlayer
import com.example.audio.NovaWebRtcCallManager
import com.example.audio.VoicePlaybackState
import com.example.audio.VoicePlayerManager
import com.example.audio.VoiceRecorderController
import com.example.audio.VoiceRecordingState
import com.example.data.local.DEFAULT_INSTALLED_STICKER_PACK_IDS
import com.example.data.local.NovaLocalChatHistoryCache
import com.example.data.local.NovaLocalOfflineStore
import com.example.data.local.NovaPreferences
import com.example.data.local.NovaSettingsState
import com.example.data.local.ProfileAppearancePrefs
import com.example.data.model.AppMode
import com.example.data.model.AvatarAnimationStyle
import com.example.data.model.BubbleTailStyle
import com.example.data.model.CallAudioRoute
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.ChatBubbleAccent
import com.example.data.model.ChatBubbleShapeStyle
import com.example.data.model.ChatFilterTab
import com.example.data.model.ChatFolder
import com.example.data.model.ChatFontScale
import com.example.data.model.ChatGameSession
import com.example.data.model.ChatGameStatus
import com.example.data.model.ChatGameType
import com.example.data.model.ChatMessage
import com.example.data.model.ChatNotificationAlertProfile
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.AvatarCornerStyle
import com.example.data.model.ChatWallpaperPattern
import com.example.data.model.ChatWallpaperResolver
import com.example.data.model.ChatWallpaperTheme
import com.example.data.model.MessengerAccentPalette
import com.example.data.model.NovaAppFont
import com.example.data.model.CloudBackupSummary
import com.example.data.model.CloudBackupUiState
import com.example.data.model.CustomStickerItem
import com.example.data.model.CustomStickerPack
import com.example.data.model.StickerCloudSyncUiState
import com.example.data.model.DecryptedComment
import com.example.data.model.DecryptedMessage
import com.example.data.model.DeviceAccountRecord
import com.example.data.model.DirectoryProfile
import com.example.data.model.GlobalSearchResults
import com.example.data.model.MessageDeliveryStatus
import com.example.data.model.MessageSearchHit
import com.example.data.model.MessageTranslationEntry
import com.example.data.model.MessageType
import com.example.data.model.NotificationAlertTone
import com.example.data.model.NovaAppLanguage
import com.example.data.model.NovaCallSession
import com.example.data.model.NovaChatLinks
import com.example.data.model.NovaGroupCallMeshCoordinator
import com.example.data.model.NovaPollLogic
import com.example.data.model.NovaPollMetadataCodec
import com.example.data.model.NovaSelfDestructFormatter
import com.example.data.model.NovaStickerPackShareCodec
import com.example.data.model.NovaVideoChannel
import com.example.data.model.NovaVideoComment
import com.example.data.model.NovaVideoItem
import com.example.data.model.NovaVideoKind
import com.example.data.model.NovaVideoReaction
import com.example.data.model.PasswordVerificationAccess
import com.example.data.model.PollMeta
import com.example.data.model.PrivacyAudience
import com.example.data.model.PrivateUserDoc
import com.example.data.model.PublicStickerPack
import com.example.data.model.VibrationPatternPreset
import com.example.data.model.RemoteStickerItem
import com.example.data.model.AppUpdateInfo
import com.example.data.model.AudioAttachmentHelper
import com.example.data.model.MusicEqPreset
import com.example.data.model.MusicPlaylist
import com.example.data.model.MusicTrackSource
import com.example.data.model.NovaMusicPlayerState
import com.example.data.model.NovaMusicTrack
import com.example.data.model.ReportDecision
import com.example.data.model.ScheduledMessageTask
import com.example.data.model.SearchFilterCategory
import com.example.data.model.SenderType
import com.example.data.model.SharedStickerPackKind
import com.example.data.model.SharedStickerPackPayload
import com.example.data.model.StickerPackCatalogItem
import com.example.data.model.StorageStickerPack
import com.example.data.model.StoryStatusResolver
import com.example.data.model.ThemeMode
import com.example.data.model.TypingStatusFormatter
import com.example.data.model.UiState
import com.example.data.model.UserReport
import com.example.data.model.UserStatus
import com.example.data.model.UserStatusStory
import com.example.data.model.VoiceTranscriptEntry
import com.example.data.model.decodePortableFavoriteStickersJson
import com.example.data.remote.AppUpdateDownloadState
import com.example.data.remote.NotechatUpdateManager
import com.example.data.remote.NovaBackgroundSyncWorker
import com.example.data.remote.NovaLanguageAiService
import com.example.data.remote.NovaNotifications
import com.example.data.remote.ScheduledMessageWorker
import com.example.data.repository.AiStreamState
import com.example.data.repository.DeleteAccountOutcome
import com.example.data.repository.FirebaseStickerPackRepository
import com.example.data.repository.NovaMessengerRepository
import com.example.data.repository.SpeakAiRepository
import com.example.data.repository.StickerMarketRepository
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.flow.first
import com.example.performance.NovaCacheAnalyzer
import com.example.performance.NovaMediaThumbCache
import com.example.performance.NovaOptimizationReport
import com.example.performance.NovaPerfConfig
import com.example.performance.NovaPerfMode
import com.example.performance.NovaPerformanceOptimizer
import com.example.security.AppSigningFingerprintHelper
import com.example.security.E2eeCryptoManager
import com.example.security.NovaSecureWipeEngine
import com.example.security.ParsedQrContact
import com.example.ui.components.ChatGameEngine
import com.example.ui.components.buildSharedVideoMessageText
import com.example.ui.screens.NovaMiniGame
import com.example.ui.components.ConsoleCommandProcessor
import com.example.ui.components.ConsoleCommandResult
import com.example.ui.components.ConsoleCommandSnapshot
import com.example.ui.components.ConsoleTerminalEntry
import com.example.ui.components.MAX_CHAT_LOTTIE_INLINE_BASE64_LENGTH
import com.example.ui.components.NovaAvatarBitmapCache
import com.example.ui.components.NovaGifCatalog
import com.example.ui.components.NovaGifPreset
import com.example.ui.components.NovaGlassNeonColor
import com.example.ui.components.NovaStickerCatalog
import com.example.ui.components.StickerPackTagStore
import kotlinx.coroutines.flow.onEach
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import org.json.JSONArray
import org.json.JSONObject
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class NovaViewModel(
  private val repository: NovaMessengerRepository,
  private val aiRepository: SpeakAiRepository,
  private val preferences: NovaPreferences,
  private val currentUserId: String,
  private val appContext: Context,
) : ViewModel() {

  val settings: StateFlow<NovaSettingsState> = preferences.settingsFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), NovaSettingsState())

  private val _isLocked = MutableStateFlow(false)
  val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

  private val _statusBanner = MutableStateFlow<String?>(null)
  val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

  private val _selectedChatRaw = MutableStateFlow<ChatRoom?>(null)

  private val _chatFilterTab = MutableStateFlow(ChatFilterTab.ALL)
  val chatFilterTab: StateFlow<ChatFilterTab> = _chatFilterTab.asStateFlow()

  private val _consoleDiagnosticLog = MutableStateFlow<String?>(null)
  val consoleDiagnosticLog: StateFlow<String?> = _consoleDiagnosticLog.asStateFlow()

  private val _consoleTerminalHistory = MutableStateFlow<List<ConsoleTerminalEntry>>(emptyList())
  val consoleTerminalHistory: StateFlow<List<ConsoleTerminalEntry>> = _consoleTerminalHistory.asStateFlow()

  private val _isNetworkAvailable = MutableStateFlow(checkCurrentNetworkAvailable())
  val isNetworkAvailable: StateFlow<Boolean> = _isNetworkAvailable.asStateFlow()

  private val _highlightedMessageId = MutableStateFlow<String?>(null)
  val highlightedMessageId: StateFlow<String?> = _highlightedMessageId.asStateFlow()

  private val _highlightedSearchQuery = MutableStateFlow("")
  val highlightedSearchQuery: StateFlow<String> = _highlightedSearchQuery.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _searchFilterCategory = MutableStateFlow(SearchFilterCategory.ALL)
  val searchFilterCategory: StateFlow<SearchFilterCategory> = _searchFilterCategory.asStateFlow()

  val recentSearches: StateFlow<List<String>> = preferences.recentSearchesFlow(currentUserId)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val recentGifIds: StateFlow<List<String>> = preferences.recentGifIdsFlow(currentUserId)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val profileInterests: StateFlow<List<String>> = preferences.profileInterestsFlow(currentUserId)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val miniGameBestScores: StateFlow<Map<String, Int>> = preferences.miniGameBestScoresFlow(currentUserId)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

  private val _activeCommentMessage = MutableStateFlow<DecryptedMessage?>(null)
  val activeCommentMessage: StateFlow<DecryptedMessage?> = _activeCommentMessage.asStateFlow()

  private val _aiStreamState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
  val aiStreamState: StateFlow<AiStreamState> = _aiStreamState.asStateFlow()

  private val _isUploadingAvatar = MutableStateFlow(false)
  val isUploadingAvatar: StateFlow<Boolean> = _isUploadingAvatar.asStateFlow()

  private val _isSendingVoice = MutableStateFlow(false)
  val isSendingVoice: StateFlow<Boolean> = _isSendingVoice.asStateFlow()

  private val _isSendingMedia = MutableStateFlow(false)
  val isSendingMedia: StateFlow<Boolean> = _isSendingMedia.asStateFlow()

  private val _isDeletingAccount = MutableStateFlow(false)
  val isDeletingAccount: StateFlow<Boolean> = _isDeletingAccount.asStateFlow()

  private val stickerPackRepository = FirebaseStickerPackRepository(appContext)
  private val initialCachedStoragePacks = stickerPackRepository.loadCachedPacks()

  private val _storageStickerPacks = MutableStateFlow<UiState<List<StorageStickerPack>>>(
    UiState.Success(initialCachedStoragePacks),
  )
  val storageStickerPacks: StateFlow<UiState<List<StorageStickerPack>>> = _storageStickerPacks.asStateFlow()

  private val _remoteStickers = MutableStateFlow<List<RemoteStickerItem>>(
    initialCachedStoragePacks.flatMap { it.stickers },
  )
  val remoteStickers: StateFlow<List<RemoteStickerItem>> = _remoteStickers.asStateFlow()

  private val _isLoadingStickers = MutableStateFlow(false)
  val isLoadingStickers: StateFlow<Boolean> = _isLoadingStickers.asStateFlow()

  val installedStoragePackIds: StateFlow<Set<String>> = preferences.installedStoragePackIdsFlow(currentUserId)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

  private val _availableAppUpdate = MutableStateFlow<AppUpdateInfo?>(
    NotechatUpdateManager.loadCachedUpdate(appContext)?.takeIf {
      it.isNewerThan(NotechatUpdateManager.currentVersionCode()) &&
        !NotechatUpdateManager.isUpdateDismissed(appContext, it.versionCode)
    },
  )
  val availableAppUpdate: StateFlow<AppUpdateInfo?> = _availableAppUpdate.asStateFlow()

  private val _isCheckingForUpdates = MutableStateFlow(false)
  val isCheckingForUpdates: StateFlow<Boolean> = _isCheckingForUpdates.asStateFlow()

  private val _lastUpdateCheckError = MutableStateFlow<String?>(null)
  val lastUpdateCheckError: StateFlow<String?> = _lastUpdateCheckError.asStateFlow()

  private val _updateBannerDismissedVersion = MutableStateFlow(0)
  val updateBannerDismissedVersion: StateFlow<Int> = _updateBannerDismissedVersion.asStateFlow()

  private val _updateDownloadState = MutableStateFlow<AppUpdateDownloadState>(AppUpdateDownloadState.Idle)
  val updateDownloadState: StateFlow<AppUpdateDownloadState> = _updateDownloadState.asStateFlow()

  private var updateDownloadJob: Job? = null

  private val _voiceTranscripts = MutableStateFlow<Map<String, String>>(emptyMap())
  val voiceTranscripts: StateFlow<Map<String, String>> = _voiceTranscripts.asStateFlow()

  private val _voiceTranscriptEntries = MutableStateFlow<Map<String, VoiceTranscriptEntry>>(emptyMap())
  val voiceTranscriptEntries: StateFlow<Map<String, VoiceTranscriptEntry>> = _voiceTranscriptEntries.asStateFlow()

  private val _transcribingVoiceIds = MutableStateFlow<Set<String>>(emptySet())
  val transcribingVoiceIds: StateFlow<Set<String>> = _transcribingVoiceIds.asStateFlow()

  private val _translatedMessages = MutableStateFlow<Map<String, MessageTranslationEntry>>(emptyMap())
  val translatedMessages: StateFlow<Map<String, MessageTranslationEntry>> = _translatedMessages.asStateFlow()

  private val _translatingMessageIds = MutableStateFlow<Set<String>>(emptySet())
  val translatingMessageIds: StateFlow<Set<String>> = _translatingMessageIds.asStateFlow()

  private val autoTranslatedMessageKeys = ConcurrentHashMap.newKeySet<String>()

  private val musicPlayer = NovaMusicPlayerManager.getInstance(appContext).apply {
    setChatAudioResolver { next -> playMusicTrackInternal(next, fromAutoNext = true) }
  }
  val musicPlayerState: StateFlow<NovaMusicPlayerState> = musicPlayer.state

  val importedMusicTracks: StateFlow<List<NovaMusicTrack>> =
    preferences.musicTracksFlow(currentUserId)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val musicPlaylists: StateFlow<List<MusicPlaylist>> =
    preferences.musicPlaylistsFlow(currentUserId)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val favoriteMusicTrackIds: StateFlow<Set<String>> =
    preferences.favoriteMusicTrackIdsFlow(currentUserId)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

  private val _observedChatAudioEntries = MutableStateFlow<Map<String, Pair<NovaMusicTrack, ChatMessage>>>(emptyMap())
  val chatAudioTracks: StateFlow<List<NovaMusicTrack>> =
    _observedChatAudioEntries.map { entries ->
      entries.values
        .map { it.first }
        .sortedByDescending { it.addedAtMillis }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  private val _extraPeerProfiles = MutableStateFlow<Map<String, DirectoryProfile>>(emptyMap())
  private val _optimisticPollVotes = MutableStateFlow<Map<String, Map<String, List<String>>>>(emptyMap())
  private val _optimisticProfileOverrides = MutableStateFlow<Map<String, ProfileAppearancePrefs>>(emptyMap())
  private val _liveDraftOverrides = MutableStateFlow<Map<String, String?>>(emptyMap())
  private val draftSaveJobs = ConcurrentHashMap<String, Job>()

  // Self-destruct timers per DIRECT chatId (seconds, 0 = disabled)
  private val _chatSelfDestructOverrides = MutableStateFlow<Map<String, Int>>(emptyMap())
  private val _locallyExpiredMessageIds = MutableStateFlow<Set<String>>(emptySet())
  private val startedDestructTimerIds = mutableSetOf<String>()
  private val deletingExpiredMessageIds = mutableSetOf<String>()
  private val _lastOptimizationReport = MutableStateFlow<NovaOptimizationReport?>(null)
  val lastOptimizationReport: StateFlow<NovaOptimizationReport?> = _lastOptimizationReport.asStateFlow()

  // Encrypted Firebase Storage backup/restore state
  private val _isCreatingBackup = MutableStateFlow(false)
  private val _isRestoringBackup = MutableStateFlow(false)
  private val _isDeletingBackup = MutableStateFlow(false)
  private val _cloudBackupProgress = MutableStateFlow<Float?>(null)
  private val _cloudBackupError = MutableStateFlow<String?>(null)
  private val _cloudBackupStatus = MutableStateFlow<String?>(null)
  private val _restoredBackupRooms = MutableStateFlow<List<ChatRoom>>(emptyList())
  private val _restoredBackupMessages = MutableStateFlow<Map<String, List<ChatMessage>>>(emptyMap())

  val cloudBackupState: StateFlow<CloudBackupUiState> =
    combine(
      preferences.cloudBackupSummaryFlow(currentUserId),
      _isCreatingBackup,
      _isRestoringBackup,
      _isDeletingBackup,
      _cloudBackupError,
    ) { summary, creating, restoring, deleting, err ->
      CloudBackupUiState(
        summary = summary,
        isCreating = creating,
        isRestoring = restoring,
        isDeleting = deleting,
        lastError = err,
      )
    }.combine(_cloudBackupStatus) { state, statusMsg ->
      state.copy(lastStatusMessage = statusMsg)
    }.combine(_cloudBackupProgress) { state, progress ->
      state.copy(progressPercent = progress)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CloudBackupUiState())

  val chatDrafts: StateFlow<Map<String, String>> =
    combine(preferences.chatDraftsFlow(currentUserId), _liveDraftOverrides) { persisted, overrides ->
      if (overrides.isEmpty()) {
        persisted
      } else {
        val merged = persisted.toMutableMap()
        overrides.forEach { (chatId, draftValue) ->
          if (draftValue.isNullOrBlank()) merged.remove(chatId)
          else merged[chatId] = draftValue
        }
        merged
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

  private val voiceRecorder = VoiceRecorderController(appContext, viewModelScope)
  val voiceRecordingState: StateFlow<VoiceRecordingState> = voiceRecorder.state

  private val voicePlayer = VoicePlayerManager(appContext, viewModelScope)
  val voicePlaybackState: StateFlow<VoicePlaybackState> = voicePlayer.state

  private val decryptedTextCache = object : LruCache<String, String>(
    NovaPerformanceOptimizer.current(appContext).decryptedMessageCacheSize,
  ) {}

  val deviceAccounts: StateFlow<List<DeviceAccountRecord>> =
    preferences.deviceAccountsFlow
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  private val webRtcCallManager = NovaWebRtcCallManager(appContext)
  val callConnectionStatus: StateFlow<String> = webRtcCallManager.connectionStatus
  val callPeerStates: StateFlow<Map<String, String>> = webRtcCallManager.peerStates

  val chatAlertProfiles: StateFlow<Map<String, ChatNotificationAlertProfile>> =
    preferences.chatAlertProfilesFlow(currentUserId)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

  val pinnedChatIds: StateFlow<List<String>> = preferences.pinnedChatIdsFlow(currentUserId)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val chatFolders: StateFlow<List<ChatFolder>> = preferences.chatFoldersFlow(currentUserId)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  private val _selectedFolderId = MutableStateFlow<String?>(null)
  val selectedFolderId: StateFlow<String?> = _selectedFolderId.asStateFlow()

  val lockedChatIds: StateFlow<Set<String>> = preferences.lockedChatIdsFlow(currentUserId)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

  private val _sessionUnlockedChatIds = MutableStateFlow<Set<String>>(emptySet())
  val sessionUnlockedChatIds: StateFlow<Set<String>> = _sessionUnlockedChatIds.asStateFlow()

  val scheduledMessages: StateFlow<List<ScheduledMessageTask>> = preferences.scheduledMessagesFlow(currentUserId)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val installedStickerPackIds: StateFlow<Set<String>> = preferences.installedStickerPackIdsFlow(currentUserId)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DEFAULT_INSTALLED_STICKER_PACK_IDS)

  val customStickerPacks: StateFlow<List<CustomStickerPack>> = preferences.customStickerPacksFlow(currentUserId)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val favoriteCustomStickers: StateFlow<List<CustomStickerItem>> = preferences.favoriteCustomStickersFlow(currentUserId)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val stickerAutoBackupEnabled: StateFlow<Boolean> = preferences.stickerAutoBackupEnabledFlow(currentUserId)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

  private val stickerLastBackupAtMs: StateFlow<Long> = preferences.stickerLastBackupAtMsFlow(currentUserId)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0L)

  private val stickerCloudPackCount: StateFlow<Int> = preferences.stickerCloudPackCountFlow(currentUserId)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

  private val _stickerSyncWorking = MutableStateFlow(Triple(false, false, Pair<String?, String?>(null, null)))
  private var stickerAutoBackupJob: Job? = null

  val stickerCloudSyncState: StateFlow<StickerCloudSyncUiState> = combine(
    stickerAutoBackupEnabled,
    stickerLastBackupAtMs,
    stickerCloudPackCount,
    _stickerSyncWorking,
  ) { autoEnabled, lastMs, count, (backingUp, restoring, messages) ->
    StickerCloudSyncUiState(
      isBackingUp = backingUp,
      isRestoring = restoring,
      autoSyncEnabled = autoEnabled,
      lastBackupAtMs = lastMs,
      cloudPackCount = count,
      statusMessage = messages.first,
      errorMessage = messages.second,
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StickerCloudSyncUiState())

  val directAliases: StateFlow<Map<String, String>> = preferences.directAliasesFlow(currentUserId)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

  val peerNotes: StateFlow<Map<String, String>> = preferences.peerNotesFlow(currentUserId)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

  val chatWallpaperImages: StateFlow<Map<String, String>> = preferences.chatWallpaperImagesFlow(currentUserId)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

  private val _isCallSpeakerOn = MutableStateFlow(false)
  val isCallSpeakerOn: StateFlow<Boolean> = _isCallSpeakerOn.asStateFlow()

  private val _isCallMinimized = MutableStateFlow(false)
  val isCallMinimized: StateFlow<Boolean> = _isCallMinimized.asStateFlow()

  private val _callAudioRoute = MutableStateFlow(CallAudioRoute.EARPIECE)
  val callAudioRoute: StateFlow<CallAudioRoute> = _callAudioRoute.asStateFlow()

  private val _availableCallAudioRoutes = MutableStateFlow(
    setOf(CallAudioRoute.EARPIECE, CallAudioRoute.SPEAKER),
  )
  val availableCallAudioRoutes: StateFlow<Set<CallAudioRoute>> = _availableCallAudioRoutes.asStateFlow()

  private val _callElapsedSec = MutableStateFlow(0L)
  val callElapsedSec: StateFlow<Long> = _callElapsedSec.asStateFlow()

  private var toneGenerator: ToneGenerator? = null
  private var callAudioFocusRequest: AudioFocusRequest? = null
  private var callTimerJob: kotlinx.coroutines.Job? = null
  private var callDocSignalingJob: Job? = null
  private var callIceSignalingJob: Job? = null
  private var callGroupSignalsJob: Job? = null
  private var activeSignalingCallId: String? = null
  private var appliedOfferCallId: String? = null
  private var appliedAnswerCallId: String? = null
  private val processedRemoteIceIds = mutableSetOf<String>()
  private val processedGroupSignalIds = mutableSetOf<String>()
  private var lastGroupMeshKey: String = ""
  private var activeCallStartTimestamp: Long = 0L
  private var lastCallTimerSessionId: String? = null

  private var seenMessageIds = mutableSetOf<String>()
  private val markedDeliveredIds = mutableSetOf<String>()
  private val markedReadIds = mutableSetOf<String>()
  private var soundedChatId: String? = null
  private val soundedIncomingMessageIds = mutableSetOf<String>()
  private var hasCapturedOpenChatSoundBaseline = false
  private var initialChatSyncDone = false
  private val lastNotifiedTimestamps = mutableMapOf<String, Long>()

  private var lastSpeakAiPrompt: String? = null
  private var lastSpeakAiImageUri: Uri? = null

  private var typingAutoClearJob: Job? = null
  private var lastTypingSentMs: Long = 0L
  private var lastTypingChatId: String? = null

  val perfConfig: StateFlow<NovaPerfConfig> =
    settings.map { NovaPerformanceOptimizer.resolveConfig(appContext, it.perfMode, it.liteResourceMode) }
      .onEach { cfg ->
        synchronized(decryptedTextCache) {
          decryptedTextCache.resize(cfg.decryptedMessageCacheSize.coerceAtLeast(60))
        }
      }
      .stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        NovaPerformanceOptimizer.current(appContext),
      )

  val activeStatuses: StateFlow<UiState<List<UserStatusStory>>> =
    repository.observeActiveStatuses(currentUserId)
      .toUiStateFlow("statuses")
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val activeGroupCallsByChatId: StateFlow<Map<String, NovaCallSession>> =
    repository.observeMyCalls(currentUserId)
      .map { calls ->
        calls
          .filter { call ->
            val st = call.parsedStatus
            call.groupCall && call.chatId.isNotBlank() && (st == CallStatus.RINGING || st == CallStatus.ACTIVE)
          }
          .associateBy { it.chatId }
      }
      .catch { error ->
        val fsErr = unwrapFirestoreError(error)
        if (fsErr == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing group calls", fsErr ?: error)
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

  val activeCallSession: StateFlow<NovaCallSession?> =
    combine(
      repository.observeMyCalls(currentUserId),
      settings.map { it.allowIncomingCalls }.distinctUntilChanged(),
    ) { calls, allowIncoming ->
      calls.firstOrNull { call ->
        val st = call.parsedStatus
        if (call.groupCall) {
          (st == CallStatus.RINGING || st == CallStatus.ACTIVE) &&
            currentUserId in call.resolvedActiveParticipantUids
        } else {
          val isIncomingBlocked = !allowIncoming && call.callerUid != currentUserId && st == CallStatus.RINGING
          !isIncomingBlocked && (st == CallStatus.RINGING || st == CallStatus.ACTIVE)
        }
      }
    }
      .catch { error ->
        val fsErr = unwrapFirestoreError(error)
        if (fsErr == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing calls", fsErr ?: error)
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

  private val localListeningSnapshot: StateFlow<Triple<String, String, Long>> =
    combine(
      musicPlayerState.map {
        val t = it.activeTrack
        if (t != null && t.title.isNotBlank()) {
          Triple(t.title.trim().take(80), t.artist.trim().take(80), true)
        } else {
          Triple("", "", false)
        }
      }.distinctUntilChanged(),
      settings.map { it.shareListeningStatus }.distinctUntilChanged(),
    ) { (title, artist, hasTrack), shareEnabled ->
      if (shareEnabled && hasTrack && title.isNotBlank()) {
        Triple(title, artist, System.currentTimeMillis())
      } else {
        Triple("", "", 0L)
      }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Triple("", "", 0L))

  val myProfile: StateFlow<DirectoryProfile?> =
    combine(
      repository.observeMyProfile(currentUserId)
        .catch { error ->
          val fsErr = unwrapFirestoreError(error)
          if (fsErr == null && error is CancellationException) throw error
          Log.w(TAG, "Error observing profile", fsErr ?: error)
        },
      preferences.profileAppearanceFlow(currentUserId),
      _optimisticProfileOverrides,
      localListeningSnapshot,
    ) { remote, savedAppearance, optimisticMap, (listenTitle, listenArtist, listenTs) ->
      val opt = optimisticMap[currentUserId]
      remote?.let { p ->
        val effBanner = opt?.bannerPreset?.takeIf { it.isNotBlank() }
          ?: savedAppearance.bannerPreset?.takeIf { it.isNotBlank() }
          ?: p.bannerPreset
        val effAnim = opt?.avatarAnimation?.takeIf { it.isNotBlank() }
          ?: savedAppearance.avatarAnimation?.takeIf { it.isNotBlank() }
          ?: p.avatarAnimation
        val effPreset = opt?.avatarPreset?.takeIf { it.isNotBlank() }
          ?: savedAppearance.avatarPreset?.takeIf { it.isNotBlank() }
          ?: p.avatarPreset
        val useLocalListening = listenTitle.isNotBlank() && listenTs > 0L
        p.copy(
          bannerPreset = effBanner,
          avatarAnimation = effAnim,
          avatarPreset = effPreset,
          listeningTrackTitle = if (useLocalListening) listenTitle else if (settings.value.shareListeningStatus) p.listeningTrackTitle else "",
          listeningTrackArtist = if (useLocalListening) listenArtist else if (settings.value.shareListeningStatus) p.listeningTrackArtist else "",
          listeningUpdatedAtMs = if (useLocalListening) listenTs else if (settings.value.shareListeningStatus) p.listeningUpdatedAtMs else 0L,
        )
      }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

  private fun applyOptimisticAppearance(
    bannerPreset: String? = null,
    avatarAnimation: String? = null,
    avatarPreset: String? = null,
  ) {
    val cur = _optimisticProfileOverrides.value[currentUserId] ?: ProfileAppearancePrefs()
    _optimisticProfileOverrides.value = _optimisticProfileOverrides.value + (
      currentUserId to cur.copy(
        bannerPreset = bannerPreset?.takeIf { it.isNotBlank() } ?: cur.bannerPreset,
        avatarAnimation = avatarAnimation?.takeIf { it.isNotBlank() } ?: cur.avatarAnimation,
        avatarPreset = avatarPreset?.takeIf { it.isNotBlank() } ?: cur.avatarPreset,
      )
      )
  }

  val isPasswordVerified: StateFlow<Boolean> =
    settings.map { it.passwordVerified }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

  val effectiveAppMode: StateFlow<AppMode> =
    settings.map { s ->
      PasswordVerificationAccess.resolveEffectiveAppMode(
        requested = s.appMode,
        isPasswordVerified = s.passwordVerified,
      )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppMode.STANDARD)

  val directoryUsers: StateFlow<UiState<List<DirectoryProfile>>> =
    repository.observeDirectoryUsers(currentUserId)
      .toUiStateFlow("directory")
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val resolvedPeerMap: StateFlow<Map<String, DirectoryProfile>> =
    combine(directoryUsers, _extraPeerProfiles) { dirState, extra ->
      val visible = (dirState as? UiState.Success)?.data.orEmpty().associateBy { it.userId }
      extra + visible
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

  private val _localChatPrefOverrides = MutableStateFlow<Map<String, PrivateUserDoc>>(emptyMap())

  val chatPrefs: StateFlow<Map<String, PrivateUserDoc>> =
    combine(
      repository.observeChatPreferences(currentUserId)
        .catch { error ->
          val fsErr = unwrapFirestoreError(error)
          if (fsErr == null && error is CancellationException) throw error
          Log.w(TAG, "Error observing chat prefs", fsErr ?: error)
          emit(emptyMap())
        },
      preferences.archivedChatIdsFlow(currentUserId),
      _localChatPrefOverrides,
    ) { remotePrefs, localArchivedIds, localOverrides ->
      if (localArchivedIds.isEmpty() && localOverrides.isEmpty()) {
        remotePrefs
      } else {
        val merged = remotePrefs.toMutableMap()
        localArchivedIds.forEach { cid ->
          val existing = merged[cid]
          merged[cid] = existing?.copy(archived = true) ?: PrivateUserDoc(
            userId = currentUserId,
            docType = "CHAT_PREF",
            chatId = cid,
            archived = true,
          )
        }
        localOverrides.forEach { (cid, ov) ->
          val existing = merged[cid]
          merged[cid] = existing?.copy(
            wallpaperTheme = ov.wallpaperTheme,
            wallpaperPattern = ov.wallpaperPattern,
            patternOpacity = ov.patternOpacity,
            bubbleTransparency = ov.bubbleTransparency,
            bubbleAccent = ov.bubbleAccent,
            bubbleShape = ov.bubbleShape,
            fontScale = ov.fontScale,
          ) ?: ov
        }
        merged
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

  val blockedUsers: StateFlow<List<PrivateUserDoc>> =
    repository.observeBlockedUsers(currentUserId)
      .catch { error ->
        val fsErr = unwrapFirestoreError(error)
        if (fsErr == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing blocked users", fsErr ?: error)
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val blockedUserIds: StateFlow<Set<String>> =
    blockedUsers.map { list -> list.mapNotNull { it.targetUserId.takeIf(String::isNotBlank) }.toSet() }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

  val myReports: StateFlow<UiState<List<UserReport>>> =
    repository.observeMyReports(currentUserId)
      .toUiStateFlow("reports")
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val chats: StateFlow<UiState<List<ChatRoom>>> =
    combine(
      repository.observeChats(currentUserId).toUiStateFlow("chats"),
      _restoredBackupRooms,
    ) { remoteState, restoredRooms ->
      if (restoredRooms.isEmpty()) {
        remoteState
      } else {
        when (remoteState) {
          is UiState.Success -> {
            val existingIds = remoteState.data.map { it.id }.toHashSet()
            val extra = restoredRooms.filter { it.id !in existingIds }
            UiState.Success((remoteState.data + extra).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L })
          }
          else -> UiState.Success(restoredRooms)
        }
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val directContactUids: StateFlow<Set<String>> =
    chats.map { state ->
      (state as? UiState.Success)?.data.orEmpty()
        .filter { it.parsedType == ChatType.DIRECT }
        .flatMap { it.memberUids }
        .filter { it.isNotBlank() && it != currentUserId }
        .toSet()
    }.distinctUntilChanged()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

  val userOwnedChatChannels: StateFlow<List<ChatRoom>> =
    chats.map { state ->
      (state as? UiState.Success)?.data.orEmpty()
        .filter { it.parsedType == ChatType.CHANNEL && it.ownerId == currentUserId }
    }.distinctUntilChanged()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val publicVideos: StateFlow<List<NovaVideoItem>> =
    repository.observePublicVideos()
      .catch { error ->
        val fsErr = unwrapFirestoreError(error)
        if (fsErr == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing publicVideos", fsErr ?: error)
        emit(emptyList())
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val publicVideoChannels: StateFlow<List<NovaVideoChannel>> =
    repository.observePublicVideoChannels()
      .catch { error ->
        val fsErr = unwrapFirestoreError(error)
        if (fsErr == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing publicVideoChannels", fsErr ?: error)
        emit(emptyList())
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  private val _isPublishingPublicVideo = MutableStateFlow(false)
  val isPublishingPublicVideo: StateFlow<Boolean> = _isPublishingPublicVideo.asStateFlow()

  private val stickerMarketRepository: StickerMarketRepository by lazy {
    StickerMarketRepository(appContext)
  }

  private val _marketRefreshTick = MutableStateFlow(0)
  private val _isPublishingMarketPack = MutableStateFlow(false)
  val isPublishingMarketPack: StateFlow<Boolean> = _isPublishingMarketPack.asStateFlow()

  val publicStickerPacksState: StateFlow<UiState<List<PublicStickerPack>>> =
    _marketRefreshTick.flatMapLatest {
      stickerMarketRepository.observePublicPacks()
        .map<List<PublicStickerPack>, UiState<List<PublicStickerPack>>> { UiState.Success(it) }
        .catch { error ->
          val fsErr = unwrapFirestoreError(error)
          if (fsErr == null && error is CancellationException) throw error
          Log.w(TAG, "Error observing publicStickerPacks", fsErr ?: error)
          emit(UiState.Error((fsErr ?: error).localizedMessage ?: "Не удалось загрузить Маркет стикеров"))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val visibleStatuses: StateFlow<List<UserStatusStory>> =
    combine(activeStatuses, directContactUids) { statusState, contacts ->
      val all = (statusState as? UiState.Success)?.data.orEmpty()
      StoryStatusResolver.filterVisibleForContacts(
        stories = all,
        currentUserId = currentUserId,
        contactUids = contacts,
      )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val selectedChat: StateFlow<ChatRoom?> =
    combine(_selectedChatRaw, chats) { current, chatsState ->
      if (current == null) null
      else {
        val list = (chatsState as? UiState.Success)?.data
        list?.firstOrNull { it.id == current.id } ?: current
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

  val chatSelfDestructTimers: StateFlow<Map<String, Int>> =
    combine(
      preferences.chatSelfDestructTimersFlow(currentUserId),
      _chatSelfDestructOverrides,
    ) { persisted, overrides ->
      if (overrides.isEmpty()) persisted else persisted + overrides
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

  val selectedChatSelfDestructSec: StateFlow<Int> =
    combine(_selectedChatRaw, chatSelfDestructTimers, settings) { chat, map, s ->
      if (chat != null && chat.parsedType == ChatType.DIRECT) {
        (map[chat.id] ?: s.defaultDirectSelfDestructSec).coerceIn(0, 604_800)
      } else {
        0
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

  val aiChatRoom: StateFlow<ChatRoom?> =
    repository.observeAiTestChat(currentUserId)
      .catch { error ->
        val fsErr = unwrapFirestoreError(error)
        if (fsErr == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing SpeakAI test chat", fsErr ?: error)
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

  val aiMessages: StateFlow<UiState<List<DecryptedMessage>>> =
    aiChatRoom
      .map { it?.let { room -> room.id to room.publicRoom } }
      .distinctUntilChanged()
      .flatMapLatest { pair ->
        if (pair == null) {
          flowOf(UiState.Success(emptyList()))
        } else {
          val (chatId, isPublic) = pair
          val stubRoom = ChatRoom(id = chatId, chatType = ChatType.AI.name, publicRoom = isPublic)
          val key = E2eeCryptoManager.deriveSharedRoomKey(chatId)
          val keyHash = key.contentHashCode()
          combine(
            repository.observeMessages(stubRoom, currentUserId),
            _optimisticPollVotes,
          ) { list, optimisticMap ->
            val decrypted = list.map { obs ->
              val msg = optimisticMap[obs.raw.id]?.let { ov ->
                if (ov == obs.raw.pollVotes) obs.raw else obs.raw.copy(pollVotes = ov)
              } ?: obs.raw
              DecryptedMessage(
                raw = msg,
                text = decryptMessageCached(msg, chatId, key, keyHash),
                isPendingWrite = obs.hasPendingWrites,
              )
            }
            UiState.Success(decrypted) as UiState<List<DecryptedMessage>>
          }
            .flowOn(NovaPerformanceOptimizer.cryptoDispatcher)
            .catch { error ->
              val fsErr = unwrapFirestoreError(error)
              if (fsErr == null && error is CancellationException) throw error
              val root = fsErr ?: error
              emit(UiState.Error(root.message ?: "Ошибка загрузки SpeakAI"))
            }
        }
      }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val globalSearchResults: StateFlow<GlobalSearchResults> =
    combine(
      combine(_searchQuery, _searchFilterCategory) { query, category -> query.trim() to category },
      chats,
      directoryUsers,
      resolvedPeerMap,
      combine(settings, directAliases, chatPrefs, chatDrafts) { prefs, aliases, roomPrefs, drafts ->
        SearchExtraInputs(
          prefs = prefs,
          directAliases = aliases,
          chatPrefs = roomPrefs,
          chatDrafts = drafts,
        )
      },
    ) { queryAndCategory, chatsState, dirState, peerMap, extra ->
      SearchInputs(
        query = queryAndCategory.first,
        filterCategory = queryAndCategory.second,
        chatsState = chatsState,
        directoryState = dirState,
        peerMap = peerMap,
        prefs = extra.prefs,
        directAliases = extra.directAliases,
        chatPrefs = extra.chatPrefs,
        chatDrafts = extra.chatDrafts,
      )
    }.flatMapLatest { (cleanQuery, category, chatsState, dirState, peerMap, prefs, aliases, roomPrefs, drafts) ->
      if (cleanQuery.isBlank() && category == SearchFilterCategory.ALL) {
        flowOf(GlobalSearchResults(filterCategory = category))
      } else {
        flow {
          val chatList = (chatsState as? UiState.Success)?.data.orEmpty()
          val dirList = (dirState as? UiState.Success)?.data.orEmpty()
          val instantMatchedChats = if (cleanQuery.isNotBlank()) {
            NovaSearchMatcher.filterChats(
              chats = chatList,
              peerMap = peerMap,
              currentUserId = currentUserId,
              query = cleanQuery,
              directAliases = aliases,
              chatDrafts = drafts,
              chatPrefs = roomPrefs,
            )
          } else {
            emptyList()
          }
          val matchedContacts = if (cleanQuery.isNotBlank()) {
            NovaSearchMatcher.filterContacts(
              directory = dirList,
              currentUserId = currentUserId,
              query = cleanQuery,
            )
          } else {
            emptyList()
          }

          emit(
            GlobalSearchResults(
              query = cleanQuery,
              filterCategory = category,
              isSearchingMessages = chatList.isNotEmpty(),
              matchingChats = instantMatchedChats,
              matchingContacts = matchedContacts,
              matchingMessages = emptyList(),
            ),
          )

          if (chatList.isEmpty()) {
            emit(
              GlobalSearchResults(
                query = cleanQuery,
                filterCategory = category,
                isSearchingMessages = false,
                matchingChats = instantMatchedChats,
                matchingContacts = matchedContacts,
                matchingMessages = emptyList(),
              ),
            )
            return@flow
          }

          suspend fun searchRooms(
            rooms: List<ChatRoom>,
            preferLocalOnly: Boolean,
          ): List<MessageSearchHit> = coroutineScope {
            rooms.map { room ->
              async(NovaPerformanceOptimizer.cryptoDispatcher) {
                val key = resolveChatKey(room, prefs, dirList)
                val keyHash = key.contentHashCode()
                val rawMessages = repository.fetchMessagesForSearch(
                  chatRoom = room,
                  uid = currentUserId,
                  preferLocalOnly = preferLocalOnly,
                )
                val peerUid = room.memberUids.firstOrNull { it != currentUserId }
                val peer = peerUid?.let { peerMap[it] }
                rawMessages.mapNotNull { msg ->
                  val text = decryptMessageCached(msg, room.id, key, keyHash)
                  val decrypted = DecryptedMessage(raw = msg, text = text)
                  if (NovaSearchMatcher.matchesMessage(decrypted, cleanQuery, category)) {
                    MessageSearchHit(chatRoom = room, message = decrypted, peer = peer)
                  } else {
                    null
                  }
                }
              }
            }.awaitAll().flatten()
          }

          // Pass 1: Instant local history search across ALL conversations (works offline and across all rooms)
          val localHits = searchRooms(chatList, preferLocalOnly = true)
            .sortedByDescending { it.message.raw.createdAt?.toDate()?.time ?: 0L }
            .take(60)
          val localPromotedRooms = (instantMatchedChats + localHits.map { it.chatRoom })
            .distinctBy { it.id }

          emit(
            GlobalSearchResults(
              query = cleanQuery,
              filterCategory = category,
              isSearchingMessages = true,
              matchingChats = localPromotedRooms,
              matchingContacts = matchedContacts,
              matchingMessages = localHits,
            ),
          )

          delay(90L)

          // Pass 2: Merge fresh remote/uncached messages from active chats with local hits
          val limitChats = perfConfig.value.searchChatLimit
          val remoteHits = searchRooms(chatList.take(limitChats), preferLocalOnly = false)
          val mergedHits = (localHits + remoteHits)
            .distinctBy { "${it.chatRoom.id}:${it.message.raw.id}" }
            .sortedByDescending { it.message.raw.createdAt?.toDate()?.time ?: 0L }
            .take(60)

          val promotedRooms = (instantMatchedChats + mergedHits.map { it.chatRoom })
            .distinctBy { it.id }

          emit(
            GlobalSearchResults(
              query = cleanQuery,
              filterCategory = category,
              isSearchingMessages = false,
              matchingChats = promotedRooms,
              matchingContacts = matchedContacts,
              matchingMessages = mergedHits,
            ),
          )
        }
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GlobalSearchResults())

  val typingIndicatorLabel: StateFlow<String?> =
    _selectedChatRaw
      .map { it?.id to it?.parsedType }
      .distinctUntilChanged()
      .flatMapLatest { (chatId, chatType) ->
        if (chatId.isNullOrBlank() || chatType == null || chatId.startsWith("local_saved_") || chatType == ChatType.AI) {
          flowOf<String?>(null)
        } else {
          repository.observeTypingStatuses(chatId).flatMapLatest { entries ->
            flow {
              val nowMs = System.currentTimeMillis()
              val active = entries.filter {
                it.userId.isNotBlank() && it.userId != currentUserId && it.isActive(nowMs)
              }
              emit(
                TypingStatusFormatter.formatTypingLabel(
                  entries = entries,
                  currentUserId = currentUserId,
                  isDirect = chatType == ChatType.DIRECT,
                  nowMs = nowMs,
                ),
              )
              val nextExpiry = active.minOfOrNull { it.expiresAtMillis }
              if (nextExpiry != null) {
                val waitMs = (nextExpiry - nowMs + 60L).coerceAtLeast(100L)
                delay(waitMs)
                emit(
                  TypingStatusFormatter.formatTypingLabel(
                    entries = entries,
                    currentUserId = currentUserId,
                    isDirect = chatType == ChatType.DIRECT,
                    nowMs = System.currentTimeMillis(),
                  ),
                )
              }
            }
          }
        }
      }
      .distinctUntilChanged()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

  // Key observation strictly on (chatId, publicRoom) so previews, pinned updates, or presence heartbeats NEVER recreate the listener
  val messages: StateFlow<UiState<List<DecryptedMessage>>> =
    _selectedChatRaw
      .map { it?.let { room -> room.id to room.publicRoom } }
      .distinctUntilChanged()
      .flatMapLatest { pair ->
        if (pair == null) {
          flowOf(UiState.Success(emptyList()))
        } else {
          val (chatId, isPublic) = pair
          val stubRoom = ChatRoom(id = chatId, publicRoom = isPublic)
          val sharedKey = E2eeCryptoManager.deriveSharedRoomKey(chatId)
          val sharedKeyHash = sharedKey.contentHashCode()
          combine(
            repository.observeMessages(stubRoom, currentUserId),
            _optimisticPollVotes,
            _locallyExpiredMessageIds,
            _restoredBackupMessages.map { it[chatId].orEmpty() }.distinctUntilChanged(),
          ) { list, optimisticMap, expiredIds, restoredFallback ->
            val nowMs = System.currentTimeMillis()
            val liveIds = list.map { it.raw.id }.toHashSet()
            val activeLive = list.filter { obs ->
              obs.raw.id !in expiredIds && !obs.raw.isExpiredAt(nowMs)
            }.map { obs ->
              val msg = optimisticMap[obs.raw.id]?.let { ov ->
                if (ov == obs.raw.pollVotes) obs.raw else obs.raw.copy(pollVotes = ov)
              } ?: obs.raw
              DecryptedMessage(
                raw = msg,
                text = decryptMessageCached(msg, chatId, sharedKey, sharedKeyHash),
                isPendingWrite = obs.hasPendingWrites,
              )
            }
            val restoredOnly = restoredFallback.filter { m ->
              m.id !in liveIds && m.id !in expiredIds && !m.isExpiredAt(nowMs)
            }.map { m ->
              DecryptedMessage(
                raw = m,
                text = decryptMessageCached(m, chatId, sharedKey, sharedKeyHash),
                isPendingWrite = false,
              )
            }
            val sortedMerged = (restoredOnly + activeLive)
              .sortedBy { it.raw.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            val currentPerf = perfConfig.value
            val cappedMerged = if (currentPerf.isEcoMode || currentPerf.isUltraLowEnd) {
              sortedMerged.takeLast(currentPerf.maxVisibleMessagesWindow.coerceAtLeast(40))
            } else {
              sortedMerged
            }
            UiState.Success(cappedMerged) as UiState<List<DecryptedMessage>>
          }
            .distinctUntilChanged()
            .flowOn(NovaPerformanceOptimizer.cryptoDispatcher)
            .catch { error ->
              val fsErr = unwrapFirestoreError(error)
              if (fsErr == null && error is CancellationException) throw error
              val root = fsErr ?: error
              Log.w(TAG, "Error observing messages", root)
              emit(UiState.Error(root.message ?: "Ошибка загрузки сообщений"))
            }
        }
      }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val chatGamesById: StateFlow<Map<String, ChatGameSession>> =
    _selectedChatRaw
      .map { it?.let { room -> room.id to room.publicRoom } }
      .distinctUntilChanged()
      .flatMapLatest { pair ->
        if (pair == null) {
          flowOf(emptyMap())
        } else {
          val (chatId, isPublic) = pair
          repository.observeChatGames(ChatRoom(id = chatId, publicRoom = isPublic), currentUserId)
            .map { list -> list.associateBy { it.id } }
            .catch { error ->
              val fsErr = unwrapFirestoreError(error)
              if (fsErr == null && error is CancellationException) throw error
              emit(emptyMap())
            }
        }
      }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

  private val _cachedRoomMessagesForAnalytics = MutableStateFlow<Map<String, List<DecryptedMessage>>>(emptyMap())
  val analyticsMessagesByChat: StateFlow<Map<String, List<DecryptedMessage>>> =
    combine(_cachedRoomMessagesForAnalytics, _selectedChatRaw, messages) { cached, selChat, openState ->
      val openList = (openState as? UiState.Success)?.data
      if (selChat != null && openList != null) {
        cached + (selChat.id to openList)
      } else {
        cached
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

  val comments: StateFlow<UiState<List<DecryptedComment>>> =
    combine(
      _selectedChatRaw.map { it?.let { r -> r.id to r.publicRoom } }.distinctUntilChanged(),
      _activeCommentMessage.map { it?.raw?.id }.distinctUntilChanged(),
    ) { chatPair, msgId -> chatPair to msgId }
      .flatMapLatest { (chatPair, msgId) ->
        if (chatPair == null || msgId.isNullOrBlank()) {
          flowOf(UiState.Success(emptyList()))
        } else {
          val stubRoom = ChatRoom(id = chatPair.first, publicRoom = chatPair.second)
          repository.observeComments(stubRoom, msgId, currentUserId)
            .map<List<com.example.data.model.ChannelComment>, UiState<List<DecryptedComment>>> { list ->
              val decrypted = list.map { c ->
                val text = if (!c.encrypted || c.iv.isBlank()) {
                  c.ciphertext
                } else {
                  E2eeCryptoManager.decryptMessage(c.ciphertext, c.iv, chatPair.first)
                }
                DecryptedComment(raw = c, text = text)
              }
              UiState.Success(decrypted)
            }
            .catch { error ->
              val fsErr = unwrapFirestoreError(error)
              if (fsErr == null && error is CancellationException) throw error
              val root = fsErr ?: error
              emit(UiState.Error(root.message ?: "Ошибка загрузки комментариев"))
            }
        }
      }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  private var networkCallback: ConnectivityManager.NetworkCallback? = null

  init {
    bootstrapSession()
    registerConnectivityObserver()
    observeIncomingChatNotifications()
    observeSelectedChatReadReceipts()
    observeSelfDestructExpiration()
    observeMissingDirectPeers()
    observePasscodeInitialLock()
    observeCallLifecycleAndTimer()
    observeCallServiceBridgeActions()
    observeChatAudioAttachments()
    observeAnalyticsHistoryCache()
    observeListeningStatusSync()
    viewModelScope.launch(Dispatchers.IO) {
      val cachedRestoredRooms = NovaLocalChatHistoryCache.loadRestoredRooms(appContext, currentUserId)
      if (cachedRestoredRooms.isNotEmpty()) {
        _restoredBackupRooms.value = cachedRestoredRooms
        val cachedRestoredMsgs = NovaLocalChatHistoryCache.loadAllChatsForUser(appContext, currentUserId)
        if (cachedRestoredMsgs.isNotEmpty()) {
          _restoredBackupMessages.value = cachedRestoredMsgs
        }
      }
      val bootPerf = perfConfig.value
      repository.pruneDiskCachesForDeviceTier()
      if (bootPerf.prewarmOnBoot) {
        webRtcCallManager.prewarmFactory()
      }
      ScheduledMessageWorker.rescheduleAllPending(appContext, currentUserId)
      syncNotificationPrefsMirror()
      syncFcmTokenAsync()
      if (!isLocalOnlyAccount()) {
        refreshCloudBackupMetadata()
        NotechatUpdateManager.announceClientVersionIfNewer(
          context = appContext,
          publisherUid = currentUserId,
        )
        if (initialCachedStoragePacks.isEmpty() && !bootPerf.isUltraLowEnd) {
          refreshStorageStickerPacks(forceRefresh = false)
        }
      }
      observeAppUpdatesRealtime()
    }
  }

  fun refreshSessionOnEnter() {
    bootstrapSession()
    setOnlinePresence(true)
    viewModelScope.launch(Dispatchers.IO) {
      ScheduledMessageWorker.rescheduleAllPending(appContext, currentUserId)
      syncNotificationPrefsMirror()
      syncFcmTokenAsync()
    }
    val batch = perfConfig.value.gifPrewarmBatchSize.coerceIn(0, 24)
    if (batch > 0) {
      viewModelScope.launch(NovaPerformanceOptimizer.mediaDispatcher) {
        NovaGifCatalog.prewarmPopularGifs(appContext, limit = batch)
      }
    }
  }

  private suspend fun syncNotificationPrefsMirror() {
    runCatching {
      val s = preferences.settingsFlow.first()
      appContext.getSharedPreferences("nova_bg_sync", Context.MODE_PRIVATE)
        .edit()
        .putBoolean("pref_notifications_enabled", s.notificationsEnabled)
        .putBoolean("pref_message_sounds_enabled", s.messageSoundsEnabled)
        .putBoolean("pref_vibrate_enabled", s.vibrateEnabled)
        .putBoolean("pref_hide_notification_preview", s.hideNotificationPreview)
        .putBoolean("pref_update_notifications_enabled", s.updateNotificationsEnabled)
        .putBoolean("pref_manual_dnd_enabled", s.dndEnabled)
        .putBoolean("pref_quiet_hours_enabled", s.quietHoursEnabled)
        .putInt("pref_quiet_hours_start_min", s.quietHoursStartMinute)
        .putInt("pref_quiet_hours_end_min", s.quietHoursEndMinute)
        .putInt("pref_notification_cooldown_sec", s.notificationCooldownSec)
        .apply()
    }
  }

  private fun syncFcmTokenAsync() {
    if (isLocalOnlyAccount()) return
    runCatching {
      FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
        val clean = token.orEmpty().trim()
        if (clean.isNotBlank()) {
          appContext.getSharedPreferences("nova_bg_sync", Context.MODE_PRIVATE)
            .edit()
            .putString("fcm_token", clean)
            .apply()
          viewModelScope.launch(Dispatchers.IO) {
            repository.syncFcmToken(currentUserId, clean)
          }
        }
      }
    }
  }

  private fun isLocalOnlyAccount(): Boolean =
    currentUserId.startsWith("local_") || Firebase.auth.currentUser?.uid != currentUserId

  private fun observeListeningStatusSync() {
    var lastSyncedKey: Pair<String, String>? = null
    viewModelScope.launch {
      localListeningSnapshot.collect { (title, artist, updatedAtMs) ->
        val nextKey = title to artist
        if (nextKey == lastSyncedKey) return@collect
        if (lastSyncedKey == null && title.isEmpty()) {
          // Avoid unnecessary Firestore writes at cold start when nothing is playing
          lastSyncedKey = nextKey
          return@collect
        }
        lastSyncedKey = nextKey
        if (isLocalOnlyAccount()) {
          NovaLocalOfflineStore.updateProfile(
            appContext,
            currentUserId,
            listeningTrackTitle = title,
            listeningTrackArtist = artist,
            listeningUpdatedAtMs = updatedAtMs,
          )
        } else {
          repository.updateListeningStatus(
            title = title,
            artist = artist,
            updatedAtMs = updatedAtMs,
          )
        }
      }
    }
  }

  private fun observeMissingDirectPeers() {
    viewModelScope.launch {
      combine(chats, directoryUsers) { chatsState, dirState ->
        if (isLocalOnlyAccount()) return@combine emptyList()
        val rooms = (chatsState as? UiState.Success)?.data.orEmpty()
        val knownUids = (dirState as? UiState.Success)?.data.orEmpty().map { it.userId }.toSet()
        rooms
          .filter { it.parsedType == ChatType.DIRECT }
          .mapNotNull { room -> room.memberUids.firstOrNull { it != currentUserId && it.isNotBlank() } }
          .distinct()
          .filter { peerUid -> peerUid !in knownUids && peerUid !in _extraPeerProfiles.value }
      }
        .distinctUntilChanged()
        .collect { missingUids ->
          if (missingUids.isNotEmpty() && !isLocalOnlyAccount()) {
            val fetched = repository.fetchDirectoryProfilesByIds(missingUids)
            if (fetched.isNotEmpty()) {
              _extraPeerProfiles.value = _extraPeerProfiles.value + fetched
            }
          }
        }
    }
  }

  private fun decryptMessageCached(
    msg: ChatMessage,
    chatId: String,
    keyBytes: ByteArray,
    keyHash: Int = keyBytes.contentHashCode(),
  ): String {
    if (!msg.encrypted || msg.iv.isBlank()) {
      return msg.ciphertext
    }
    val cacheKey = "${msg.id}:${msg.iv}:${msg.ciphertext.hashCode()}:$keyHash"
    synchronized(decryptedTextCache) {
      decryptedTextCache.get(cacheKey)?.let { return it }
    }
    val plain = E2eeCryptoManager.decryptMessage(
      ciphertextBase64 = msg.ciphertext,
      ivBase64 = msg.iv,
      chatId = chatId,
      keyBytes = keyBytes,
    )
    synchronized(decryptedTextCache) {
      decryptedTextCache.put(cacheKey, plain)
    }
    return plain
  }

  fun minimizeCall() {
    if (activeCallSession.value != null) {
      _isCallMinimized.value = true
    }
  }

  fun expandCall() {
    _isCallMinimized.value = false
  }

  private fun observeCallServiceBridgeActions() {
    viewModelScope.launch {
      NovaCallServiceBridge.actionEvents.collect { action ->
        when (action) {
          is CallServiceAction.ToggleMic -> {
            val session = activeCallSession.value?.takeIf { it.id == action.callId } ?: return@collect
            toggleCallMic(session)
          }
          is CallServiceAction.ToggleSpeaker -> {
            if (activeCallSession.value?.id == action.callId) {
              toggleCallSpeaker()
            }
          }
          is CallServiceAction.Hangup -> {
            val session = activeCallSession.value?.takeIf { it.id == action.callId }
            if (session != null) {
              endOrDeclineCall(session)
            } else {
              NovaCallForegroundService.stop(appContext)
            }
          }
          is CallServiceAction.Expand -> {
            _isCallMinimized.value = false
          }
        }
      }
    }
  }

  private fun syncForegroundCallNotification(session: NovaCallSession) {
    val st = session.parsedStatus
    val shouldRunForeground = st == CallStatus.ACTIVE ||
      (st == CallStatus.RINGING && session.callerUid == currentUserId)
    if (!shouldRunForeground) return
    val isIncoming = session.calleeUid == currentUserId
    val peerName = if (isIncoming) session.callerName else session.calleeName
    val isMuted = currentUserId in session.mutedByUids
    val startedAt = if (st == CallStatus.ACTIVE && activeCallStartTimestamp > 0L) {
      activeCallStartTimestamp
    } else {
      0L
    }
    NovaCallForegroundService.startOrUpdate(
      context = appContext,
      callId = session.id,
      peerName = peerName,
      isActive = st == CallStatus.ACTIVE,
      isMuted = isMuted,
      isSpeakerOn = _isCallSpeakerOn.value,
      routeLabel = _callAudioRoute.value.labelRu,
      startedAtMs = startedAt,
    )
  }

  private fun observeCallLifecycleAndTimer() {
    viewModelScope.launch {
      activeCallSession.collect { session ->
        if (session == null) {
          stopCallTimerAndAudio()
          return@collect
        }
        val st = session.parsedStatus
        if (st == CallStatus.RINGING) {
          if (lastCallTimerSessionId != "${session.id}_RING") {
            lastCallTimerSessionId = "${session.id}_RING"
            _callElapsedSec.value = 0L
            _isCallMinimized.value = false
            startRingingTone(isIncoming = session.calleeUid == currentUserId)
          }
          if (session.callerUid == currentUserId) {
            syncForegroundCallNotification(session)
          }
        } else if (st == CallStatus.ACTIVE) {
          NovaNotifications.cancelCallNotification(appContext, session.id)
          if (lastCallTimerSessionId != "${session.id}_ACTIVE") {
            lastCallTimerSessionId = "${session.id}_ACTIVE"
            stopToneOnly()
            configureAudioForCall(speakerDefault = false)
            activeCallStartTimestamp = System.currentTimeMillis()
            callTimerJob?.cancel()
            callTimerJob = viewModelScope.launch {
              while (true) {
                _callElapsedSec.value = ((System.currentTimeMillis() - activeCallStartTimestamp) / 1000L).coerceAtLeast(0L)
                kotlinx.coroutines.delay(1000L)
              }
            }
          }
          syncForegroundCallNotification(session)
          if (!session.groupCall &&
            session.callerUid == currentUserId &&
            session.sdpAnswer.isNotBlank() &&
            appliedAnswerCallId != session.id
          ) {
            appliedAnswerCallId = session.id
            webRtcCallManager.applyRemoteAnswer(session.sdpAnswer)
          }
        } else {
          NovaNotifications.cancelCallNotification(appContext, session.id)
          stopCallTimerAndAudio()
        }
      }
    }
  }

  private fun startRingingTone(isIncoming: Boolean) {
    stopToneOnly()
    runCatching {
      val streamType = if (isIncoming) AudioManager.STREAM_RING else AudioManager.STREAM_VOICE_CALL
      val toneType = if (isIncoming) ToneGenerator.TONE_SUP_RINGTONE else ToneGenerator.TONE_SUP_PIP
      toneGenerator = ToneGenerator(streamType, 65).apply {
        startTone(toneType, 1600)
      }
    }
  }

  private fun stopToneOnly() {
    runCatching {
      toneGenerator?.stopTone()
      toneGenerator?.release()
    }
    toneGenerator = null
  }

  fun refreshAvailableAudioRoutes(): Set<CallAudioRoute> {
    val routes = linkedSetOf(CallAudioRoute.EARPIECE, CallAudioRoute.SPEAKER)
    runCatching {
      val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return@runCatching
      val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
      devices.forEach { dev ->
        when (dev.type) {
          AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
          AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
          AudioDeviceInfo.TYPE_BLE_HEADSET,
          AudioDeviceInfo.TYPE_BLE_SPEAKER,
          -> routes.add(CallAudioRoute.BLUETOOTH)

          AudioDeviceInfo.TYPE_WIRED_HEADSET,
          AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
          AudioDeviceInfo.TYPE_USB_HEADSET,
          -> routes.add(CallAudioRoute.WIRED_HEADSET)
        }
      }
    }
    _availableCallAudioRoutes.value = routes
    return routes
  }

  fun setCallAudioRoute(route: CallAudioRoute) {
    val available = refreshAvailableAudioRoutes()
    val effective = if (route in available) route else CallAudioRoute.EARPIECE
    _callAudioRoute.value = effective
    _isCallSpeakerOn.value = effective == CallAudioRoute.SPEAKER

    runCatching {
      val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return@runCatching
      am.mode = AudioManager.MODE_IN_COMMUNICATION
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val commDevices = am.availableCommunicationDevices
        val targetDevice = when (effective) {
          CallAudioRoute.BLUETOOTH -> commDevices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
              it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
              it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP
          }
          CallAudioRoute.WIRED_HEADSET -> commDevices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
              it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
              it.type == AudioDeviceInfo.TYPE_USB_HEADSET
          }
          CallAudioRoute.SPEAKER -> commDevices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
          }
          CallAudioRoute.EARPIECE -> commDevices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
          }
        }
        if (targetDevice != null) {
          am.setCommunicationDevice(targetDevice)
        } else {
          @Suppress("DEPRECATION")
          am.isSpeakerphoneOn = effective == CallAudioRoute.SPEAKER
        }
      } else {
        @Suppress("DEPRECATION")
        if (effective == CallAudioRoute.BLUETOOTH) {
          am.isSpeakerphoneOn = false
          runCatching {
            am.startBluetoothSco()
            am.isBluetoothScoOn = true
          }
        } else {
          runCatching {
            am.isBluetoothScoOn = false
            am.stopBluetoothSco()
          }
          am.isSpeakerphoneOn = effective == CallAudioRoute.SPEAKER
        }
      }
    }
    activeCallSession.value?.let { syncForegroundCallNotification(it) }
  }

  private fun configureAudioForCall(speakerDefault: Boolean) {
    val routes = refreshAvailableAudioRoutes()
    val preferredRoute = when {
      CallAudioRoute.BLUETOOTH in routes -> CallAudioRoute.BLUETOOTH
      CallAudioRoute.WIRED_HEADSET in routes -> CallAudioRoute.WIRED_HEADSET
      speakerDefault -> CallAudioRoute.SPEAKER
      else -> CallAudioRoute.EARPIECE
    }
    runCatching {
      val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return@runCatching
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val req = callAudioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
              .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
              .build(),
          )
          .build()
          .also { callAudioFocusRequest = it }
        am.requestAudioFocus(req)
      }
      am.isMicrophoneMute = false
    }
    setCallAudioRoute(preferredRoute)
  }

  private fun stopCallTimerAndAudio() {
    NovaCallForegroundService.stop(appContext)
    callTimerJob?.cancel()
    callTimerJob = null
    callDocSignalingJob?.cancel()
    callDocSignalingJob = null
    callIceSignalingJob?.cancel()
    callIceSignalingJob = null
    callGroupSignalsJob?.cancel()
    callGroupSignalsJob = null
    activeSignalingCallId = null
    appliedOfferCallId = null
    appliedAnswerCallId = null
    processedRemoteIceIds.clear()
    processedGroupSignalIds.clear()
    lastGroupMeshKey = ""
    webRtcCallManager.endCallSession()
    lastCallTimerSessionId = null
    activeCallStartTimestamp = 0L
    _callElapsedSec.value = 0L
    _isCallSpeakerOn.value = false
    _isCallMinimized.value = false
    _callAudioRoute.value = CallAudioRoute.EARPIECE
    stopToneOnly()
    runCatching {
      val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        am.clearCommunicationDevice()
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        callAudioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
      }
      callAudioFocusRequest = null
      @Suppress("DEPRECATION")
      run {
        am.isBluetoothScoOn = false
        am.stopBluetoothSco()
        am.isSpeakerphoneOn = false
      }
      am.mode = AudioManager.MODE_NORMAL
      am.isMicrophoneMute = false
    }
  }

  private fun startCallSignalingObservers(callId: String) {
    if (callId.isBlank() || activeSignalingCallId == callId) return
    callDocSignalingJob?.cancel()
    callIceSignalingJob?.cancel()
    callGroupSignalsJob?.cancel()
    activeSignalingCallId = callId
    appliedAnswerCallId = null
    processedRemoteIceIds.clear()
    processedGroupSignalIds.clear()
    lastGroupMeshKey = ""

    callDocSignalingJob = viewModelScope.launch {
      repository.observeCallDocument(callId).collect { doc ->
        if (doc == null) return@collect
        if (doc.groupCall) {
          val remoteUids = NovaGroupCallMeshCoordinator.remoteParticipants(
            doc.resolvedActiveParticipantUids,
            currentUserId,
          )
          val meshKey = remoteUids.sorted().joinToString(",")
          if (meshKey != lastGroupMeshKey || webRtcCallManager.activeCallId() != doc.id) {
            lastGroupMeshKey = meshKey
            webRtcCallManager.syncGroupMeshParticipants(
              callId = doc.id,
              localUid = currentUserId,
              remoteUids = remoteUids,
              onSendOffer = { targetUid, sdpOffer ->
                viewModelScope.launch {
                  repository.sendGroupCallSignal(
                    callId = doc.id,
                    targetUid = targetUid,
                    signalType = NovaGroupCallMeshCoordinator.TYPE_OFFER,
                    sdp = sdpOffer,
                  )
                }
              },
              onLocalIce = { targetUid, mid, idx, cand ->
                viewModelScope.launch {
                  repository.sendGroupCallSignal(
                    callId = doc.id,
                    targetUid = targetUid,
                    signalType = NovaGroupCallMeshCoordinator.TYPE_ICE,
                    sdpMid = mid,
                    sdpMLineIndex = idx,
                    candidate = cand,
                  )
                }
              },
            )
          }
          return@collect
        }

        if (doc.callerUid == currentUserId &&
          doc.sdpAnswer.isNotBlank() &&
          appliedAnswerCallId != doc.id
        ) {
          appliedAnswerCallId = doc.id
          webRtcCallManager.applyRemoteAnswer(doc.sdpAnswer)
        }
        if (doc.calleeUid == currentUserId &&
          doc.parsedStatus == CallStatus.ACTIVE &&
          doc.sdpOffer.isNotBlank() &&
          appliedOfferCallId != doc.id
        ) {
          appliedOfferCallId = doc.id
          webRtcCallManager.joinAsCallee(
            callId = doc.id,
            isVideo = false,
            remoteOfferSdp = doc.sdpOffer,
            onAnswerReady = { answerSdp ->
              viewModelScope.launch {
                repository.updateCallAnswer(doc.id, answerSdp)
              }
            },
            onLocalIce = { mid, idx, cand ->
              viewModelScope.launch {
                repository.addCallIceCandidate(doc.id, mid, idx, cand)
              }
            },
          )
        }
      }
    }

    callGroupSignalsJob = viewModelScope.launch {
      repository.observeGroupCallSignals(callId, currentUserId).collect { signals ->
        signals.forEach { sig ->
          if (sig.id.isBlank() || sig.id in processedGroupSignalIds || sig.senderUid == currentUserId) {
            return@forEach
          }
          processedGroupSignalIds.add(sig.id)
          when (sig.signalType) {
            NovaGroupCallMeshCoordinator.TYPE_OFFER -> {
              webRtcCallManager.handleGroupRemoteOffer(
                callId = callId,
                fromUid = sig.senderUid,
                sdpOffer = sig.sdp,
                onSendAnswer = { targetUid, answerSdp ->
                  viewModelScope.launch {
                    repository.sendGroupCallSignal(
                      callId = callId,
                      targetUid = targetUid,
                      signalType = NovaGroupCallMeshCoordinator.TYPE_ANSWER,
                      sdp = answerSdp,
                    )
                  }
                },
                onLocalIce = { targetUid, mid, idx, cand ->
                  viewModelScope.launch {
                    repository.sendGroupCallSignal(
                      callId = callId,
                      targetUid = targetUid,
                      signalType = NovaGroupCallMeshCoordinator.TYPE_ICE,
                      sdpMid = mid,
                      sdpMLineIndex = idx,
                      candidate = cand,
                    )
                  }
                },
              )
            }
            NovaGroupCallMeshCoordinator.TYPE_ANSWER -> {
              webRtcCallManager.handleGroupRemoteAnswer(sig.senderUid, sig.sdp)
            }
            NovaGroupCallMeshCoordinator.TYPE_ICE -> {
              webRtcCallManager.addGroupRemoteIceCandidate(
                fromUid = sig.senderUid,
                sdpMid = sig.sdpMid,
                sdpMLineIndex = sig.sdpMLineIndex,
                candidate = sig.candidate,
              )
            }
          }
        }
      }
    }

    callIceSignalingJob = viewModelScope.launch {
      repository.observeCallIceCandidates(callId).collect { candidates ->
        candidates.forEach { item ->
          if (item.id.isNotBlank() &&
            item.id !in processedRemoteIceIds &&
            item.senderUid != currentUserId &&
            item.candidate.isNotBlank()
          ) {
            processedRemoteIceIds.add(item.id)
            webRtcCallManager.addRemoteIceCandidate(item.sdpMid, item.sdpMLineIndex, item.candidate)
          }
        }
      }
    }
  }

  @SuppressLint("MissingPermission")
  private fun checkCurrentNetworkAvailable(): Boolean {
    return runCatching {
      val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return true
      val net = cm.activeNetwork ?: return false
      val caps = cm.getNetworkCapabilities(net) ?: return false
      caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(true)
  }

  @SuppressLint("MissingPermission")
  private fun registerConnectivityObserver() {
    runCatching {
      val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
      _isNetworkAvailable.value = checkCurrentNetworkAvailable()
      val cb = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
          val connected = checkCurrentNetworkAvailable()
          _isNetworkAvailable.value = connected
          if (connected && !isLocalOnlyAccount()) {
            viewModelScope.launch { repository.setOnlinePresence(true) }
          }
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
          val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            (!networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_SUSPENDED) ||
              checkCurrentNetworkAvailable())
          val effective = if (hasInternet) checkCurrentNetworkAvailable() else false
          val prev = _isNetworkAvailable.value
          if (prev != effective) {
            _isNetworkAvailable.value = effective
            if (!isLocalOnlyAccount()) {
              viewModelScope.launch { repository.setOnlinePresence(effective) }
            }
          }
        }

        override fun onLost(network: Network) {
          val stillConnected = checkCurrentNetworkAvailable()
          _isNetworkAvailable.value = stillConnected
          if (!stillConnected && !isLocalOnlyAccount()) {
            viewModelScope.launch { repository.setOnlinePresence(false) }
          }
        }
      }
      networkCallback = cb
      cm.registerDefaultNetworkCallback(cb)
    }.onFailure {
      Log.w(TAG, "Unable to register NetworkCallback: ${it.message}")
    }
  }

  fun refreshNetworkStatus() {
    val available = checkCurrentNetworkAvailable()
    _isNetworkAvailable.value = available
    if (!isLocalOnlyAccount()) {
      viewModelScope.launch { repository.setOnlinePresence(available) }
    }
    _statusBanner.value = if (available) {
      "Соединение активно (Онлайн)"
    } else {
      "Нет подключения к сети (Офлайн)"
    }
  }

  fun setOnlinePresence(online: Boolean) {
    if (isLocalOnlyAccount()) return
    viewModelScope.launch {
      val effective = online && checkCurrentNetworkAvailable()
      _isNetworkAvailable.value = checkCurrentNetworkAvailable()
      if (!isLocalOnlyAccount()) {
        repository.setOnlinePresence(effective)
      }
    }
  }

  suspend fun markOfflineBeforeSignOut() {
    clearTypingNow()
    if (!isLocalOnlyAccount()) {
      runCatching { repository.setOnlinePresence(false) }
    }
  }

  private fun observeSelectedChatReadReceipts() {
    viewModelScope.launch {
      combine(_selectedChatRaw, messages) { chat, state ->
        chat to (state as? UiState.Success)?.data
      }.collect { (chat, list) ->
        if (chat == null || list == null) return@collect

        if (soundedChatId != chat.id) {
          soundedChatId = chat.id
          soundedIncomingMessageIds.clear()
          list.forEach { soundedIncomingMessageIds.add(it.raw.id) }
          hasCapturedOpenChatSoundBaseline = true
        } else if (!hasCapturedOpenChatSoundBaseline) {
          list.forEach { soundedIncomingMessageIds.add(it.raw.id) }
          hasCapturedOpenChatSoundBaseline = true
        } else if (list.isNotEmpty()) {
          val newIncoming = list.filter { item ->
            val msg = item.raw
            msg.id.isNotBlank() &&
              !item.isPendingWrite &&
              msg.authorUid != currentUserId &&
              msg.senderId != currentUserId &&
              msg.id !in soundedIncomingMessageIds
          }
          if (newIncoming.isNotEmpty()) {
            newIncoming.forEach { soundedIncomingMessageIds.add(it.raw.id) }
            if (soundedIncomingMessageIds.size > 400) {
              soundedIncomingMessageIds.clear()
              list.takeLast(100).forEach { soundedIncomingMessageIds.add(it.raw.id) }
            }
            val chatPref = chatPrefs.value[chat.id]
            val appSettings = settings.value
            val isMuted = chatPref?.muted == true
            val soundAllowed = chatPref?.soundEnabled ?: true
            val alertProfile = chatAlertProfiles.value[chat.id]
            val allowSound = !isMuted &&
              soundAllowed &&
              appSettings.messageSoundsEnabled &&
              myProfile.value?.parsedStatus != UserStatus.DND
            val allowVibrate = !isMuted &&
              (chatPref?.vibrateEnabled ?: true) &&
              appSettings.vibrateEnabled &&
              myProfile.value?.parsedStatus != UserStatus.DND
            if (alertProfile != null && alertProfile.isCustomized) {
              NovaSoundPlayer.playCustomAlertProfile(
                context = appContext,
                profile = alertProfile,
                allowSound = allowSound,
                allowVibrate = allowVibrate,
              )
            } else if (allowSound) {
              NovaSoundPlayer.playMessageReceived(appContext)
            }
          }
        }

        if (list.isEmpty()) return@collect

        val undelivered = list
          .filter { item ->
            val msg = item.raw
            msg.id.isNotBlank() &&
              !item.isPendingWrite &&
              msg.authorUid != currentUserId &&
              msg.deliveredAt == null &&
              msg.readAt == null &&
              msg.deliveryStatus != MessageDeliveryStatus.READ.name &&
              msg.deliveryStatus != MessageDeliveryStatus.DELIVERED.name &&
              msg.id !in markedDeliveredIds
          }
          .map { it.raw }
        if (undelivered.isNotEmpty()) {
          undelivered.forEach { markedDeliveredIds.add(it.id) }
          if (markedDeliveredIds.size > 400) {
            markedDeliveredIds.clear()
            undelivered.forEach { markedDeliveredIds.add(it.id) }
          }
          repository.markMessagesAsDelivered(chat, undelivered)
        }

        val unread = if (settings.value.readReceiptsEnabled) {
          list
            .filter { item ->
              val msg = item.raw
              msg.id.isNotBlank() &&
                !item.isPendingWrite &&
                msg.authorUid != currentUserId &&
                (currentUserId !in msg.readBy || msg.readAt == null) &&
                msg.id !in markedReadIds
            }
            .map { it.raw }
        } else {
          emptyList()
        }
        if (unread.isNotEmpty()) {
          unread.forEach { markedReadIds.add(it.id) }
          if (markedReadIds.size > 400) {
            markedReadIds.clear()
            unread.forEach { markedReadIds.add(it.id) }
          }
          repository.markMessagesAsRead(chat, unread)
        }

        if (chat.parsedType == ChatType.DIRECT) {
          val unstartedDestruct = list
            .filter { item ->
              val msg = item.raw
              msg.id.isNotBlank() &&
                !item.isPendingWrite &&
                msg.selfDestructSec > 0 &&
                msg.destructAtMillis <= 0L &&
                msg.id !in startedDestructTimerIds &&
                (msg.authorUid != currentUserId || chat.memberUids.all { it == currentUserId })
            }
            .map { it.raw }
          if (unstartedDestruct.isNotEmpty()) {
            unstartedDestruct.forEach { startedDestructTimerIds.add(it.id) }
            repository.startSelfDestructTimersIfNeeded(chat, unstartedDestruct)
          }
        }
      }
    }
  }

  private fun observeSelfDestructExpiration() {
    viewModelScope.launch {
      while (true) {
        delay(1000L)
        val chat = selectedChat.value ?: continue
        val list = (messages.value as? UiState.Success)?.data.orEmpty()
        if (list.isEmpty()) continue
        val nowMs = System.currentTimeMillis()
        val expired = list.filter { item ->
          val m = item.raw
          m.id.isNotBlank() &&
            m.isExpiredAt(nowMs) &&
            m.id !in deletingExpiredMessageIds
        }
        if (expired.isNotEmpty()) {
          val expiredIds = expired.map { it.raw.id }
          deletingExpiredMessageIds.addAll(expiredIds)
          _locallyExpiredMessageIds.value = _locallyExpiredMessageIds.value + expiredIds
          _restoredBackupMessages.value = _restoredBackupMessages.value.toMutableMap().apply {
            val prev = this[chat.id] ?: return@apply
            put(chat.id, prev.filterNot { it.id in expiredIds })
          }
          launch {
            repository.deleteExpiredSelfDestructMessages(chat, expired.map { it.raw })
          }
        }
      }
    }
  }

  private fun observePasscodeInitialLock() {
    viewModelScope.launch {
      preferences.settingsFlow.collect { state ->
        if (state.passcodeEnabled && state.passcodeHash.isNotBlank() && !_isLocked.value) {
          // Lock only on initial startup if enabled before unlocking
        }
      }
    }
  }

  private fun bootstrapSession() {
    viewModelScope.launch {
      launch(Dispatchers.IO) {
        NovaSecureWipeEngine.purgeAllExpiredSecretMessages(appContext, currentUserId)
      }
      val (pubKey, _) = preferences.ensureIdentityKeyPair(currentUserId)
      if (currentUserId.startsWith("local_") || Firebase.auth.currentUser == null) {
        val acc = preferences.getDeviceAccounts().firstOrNull { it.uid == currentUserId }
        NovaLocalOfflineStore.getOrCreateProfile(
          context = appContext,
          uid = currentUserId,
          login = acc?.displayName?.ifBlank { acc.login }.orEmpty().ifBlank { "Пользователь Notechat" },
          novaId = acc?.novaId ?: "ID-LOCAL",
          ecPublicKey = pubKey,
        )
        return@launch
      }
      if (Firebase.auth.currentUser?.uid != currentUserId) {
        return@launch
      }
      val result = repository.ensureUserBootstrapped(pubKey)
      result.onSuccess { profile ->
        repository.purgeLegacyStarterChatsIfNeeded(currentUserId, preferences)
        val googleEmail = Firebase.auth.currentUser?.email.orEmpty()
        val consumedPendingReg = preferences.consumePendingRegistrationForUser(
          uid = currentUserId,
          novaId = profile.novaId,
          displayName = profile.displayName,
          googleEmail = googleEmail,
        )
        if (consumedPendingReg) {
          val record = preferences.getDeviceAccounts().firstOrNull { it.uid == currentUserId }
          val loginName = record?.login?.trim().orEmpty()
          if (loginName.isNotBlank() && profile.displayName != loginName) {
            repository.updateDisplayNameAndBio(loginName, profile.bio)
          }
        }
        launch(Dispatchers.IO) {
          refreshCloudBackupMetadata()
        }
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось синхронизировать профиль"
      }
    }
  }

  private fun observeIncomingChatNotifications() {
    viewModelScope.launch {
      combine(chats, chatPrefs, myProfile, settings) { chatsState, prefsMap, profile, appSettings ->
        listOf(chatsState, prefsMap, profile, appSettings)
      }.collect { tuple ->
        val chatsState = tuple[0] as? UiState.Success<*> ?: return@collect
        @Suppress("UNCHECKED_CAST")
        val roomList = chatsState.data as List<ChatRoom>
        @Suppress("UNCHECKED_CAST")
        val prefsMap = tuple[1] as Map<String, PrivateUserDoc>
        val profile = tuple[2] as? DirectoryProfile
        val appSettings = tuple[3] as NovaSettingsState

        // Keep background notification mirror in sync for FCM & WorkManager
        val mutedIds = prefsMap.values.filter { it.muted && it.chatId.isNotBlank() }.map { it.chatId }.toSet()
        val isStatusDnd = profile?.parsedStatus == UserStatus.DND
        val isQuietNow = NovaNotifications.isQuietHoursNow(
          quietEnabled = appSettings.quietHoursEnabled,
          startMinute = appSettings.quietHoursStartMinute,
          endMinute = appSettings.quietHoursEndMinute,
        )
        val isDnd = isStatusDnd || appSettings.dndEnabled || isQuietNow
        appContext.getSharedPreferences("nova_bg_sync", Context.MODE_PRIVATE)
          .edit()
          .putBoolean("pref_notifications_enabled", appSettings.notificationsEnabled)
          .putBoolean("pref_message_sounds_enabled", appSettings.messageSoundsEnabled)
          .putBoolean("pref_vibrate_enabled", appSettings.vibrateEnabled)
          .putBoolean("pref_hide_notification_preview", appSettings.hideNotificationPreview)
          .putBoolean("pref_update_notifications_enabled", appSettings.updateNotificationsEnabled)
          .putBoolean("pref_dnd_active", isStatusDnd)
          .putBoolean("pref_manual_dnd_enabled", appSettings.dndEnabled)
          .putBoolean("pref_quiet_hours_enabled", appSettings.quietHoursEnabled)
          .putInt("pref_quiet_hours_start_min", appSettings.quietHoursStartMinute)
          .putInt("pref_quiet_hours_end_min", appSettings.quietHoursEndMinute)
          .putInt("pref_notification_cooldown_sec", appSettings.notificationCooldownSec)
          .putStringSet("pref_muted_chats", mutedIds)
          .apply()

        if (!initialChatSyncDone) {
          var latestTs = 0L
          roomList.forEach { room ->
            val ts = room.updatedAt?.toDate()?.time ?: 0L
            lastNotifiedTimestamps[room.id] = ts
            if (ts > latestTs) latestTs = ts
          }
          NovaBackgroundSyncWorker.markForegroundSyncedTimestamp(appContext, currentUserId, latestTs)
          initialChatSyncDone = true
          if (!isLocalOnlyAccount()) {
            roomList.take(8).forEach { room ->
              launch { repository.markLatestRoomMessagesAsDelivered(room) }
            }
          }
          return@collect
        }

        val myName = profile?.displayName.orEmpty()
        val inForeground = NovaBackgroundSyncWorker.isForeground()
        val activeChatId = _selectedChatRaw.value?.id
        roomList.forEach { room ->
          val updatedMs = room.updatedAt?.toDate()?.time ?: 0L
          val isViewingInForeground = NovaBackgroundSyncWorker.shouldSuppressNotificationForRoom(
            roomId = room.id,
            selectedChatId = activeChatId,
            inForeground = inForeground,
          )
          if (isViewingInForeground) {
            NovaBackgroundSyncWorker.markForegroundSyncedTimestamp(appContext, currentUserId, updatedMs)
          }
          val prevMs = lastNotifiedTimestamps[room.id] ?: 0L
          if (updatedMs > prevMs && !isViewingInForeground) {
            lastNotifiedTimestamps[room.id] = updatedMs
            val senderName = room.lastMessageSenderName
            if (!isLocalOnlyAccount() && senderName.isNotBlank() && senderName != myName) {
              launch { repository.markLatestRoomMessagesAsDelivered(room) }
            }
            val chatPref = prefsMap[room.id]
            val isMuted = chatPref?.muted == true || NovaNotifications.isChatTemporarilyMuted(appContext, room.id)
            if (appSettings.notificationsEnabled &&
              !isDnd &&
              !isMuted &&
              senderName.isNotBlank() &&
              senderName != myName
            ) {
              val chatSoundAllowed = chatPref?.soundEnabled ?: true
              val alertProfile = chatAlertProfiles.value[room.id]
              val profileAllowsSound = alertProfile?.tone != NotificationAlertTone.SILENT
              val shouldPlaySound = appSettings.messageSoundsEnabled && chatSoundAllowed && profileAllowsSound
              val shouldVibrate = appSettings.vibrateEnabled && (chatPref?.vibrateEnabled ?: true) &&
                alertProfile?.vibration != VibrationPatternPreset.OFF
              val canShowSystemNotification = NovaNotifications.hasNotificationPermission(appContext)
              // Avoid duplicate overlapping sound: play in-app sound directly ONLY if system notifications are unavailable
              if (inForeground && !canShowSystemNotification) {
                if (alertProfile != null && alertProfile.isCustomized) {
                  NovaSoundPlayer.playCustomAlertProfile(
                    context = appContext,
                    profile = alertProfile,
                    allowSound = shouldPlaySound,
                    allowVibrate = shouldVibrate,
                  )
                } else if (shouldPlaySound) {
                  NovaSoundPlayer.playNotificationSound(appContext)
                }
              }
              val hiddenPreview = if (appSettings.hideNotificationPreview) "Новое сообщение" else room.lastMessagePreview
              val hiddenSender = if (appSettings.hideNotificationPreview) "" else senderName
              val resolvedTitle = when {
                appSettings.hideNotificationPreview -> "Notechat"
                room.parsedType == ChatType.DIRECT -> senderName.ifBlank { room.title.ifBlank { "Notechat" } }
                else -> room.title.ifBlank { senderName.ifBlank { "Notechat" } }
              }
              if (canShowSystemNotification) {
                NovaNotifications.showIncomingMessageNotification(
                  context = appContext,
                  chatId = room.id,
                  chatTitle = resolvedTitle,
                  senderName = hiddenSender,
                  previewText = hiddenPreview,
                  soundEnabled = shouldPlaySound,
                  vibrateEnabled = shouldVibrate,
                  alertProfile = alertProfile,
                )
              }
              NovaBackgroundSyncWorker.markForegroundSyncedTimestamp(appContext, currentUserId, updatedMs)
            } else if (!appSettings.notificationsEnabled || isDnd || isMuted || senderName == myName) {
              NovaBackgroundSyncWorker.markForegroundSyncedTimestamp(appContext, currentUserId, updatedMs)
            }
          }
        }
      }
    }
  }

  private fun observeAnalyticsHistoryCache() {
    viewModelScope.launch(NovaPerformanceOptimizer.cryptoDispatcher) {
      chats.collect { state ->
        val rooms = (state as? UiState.Success)?.data.orEmpty()
        val cfg = perfConfig.value
        if (rooms.isEmpty() || cfg.isUltraLowEnd) {
          if (_cachedRoomMessagesForAnalytics.value.isNotEmpty()) {
            _cachedRoomMessagesForAnalytics.value = emptyMap()
          }
          return@collect
        }
        val prefs = settings.value
        val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
        val roomCap = if (cfg.isEcoMode) 3 else cfg.maxChatSearchCacheRooms.coerceIn(4, 20)
        val msgCap = if (cfg.isEcoMode) 25 else 80
        val resultMap = LinkedHashMap<String, List<DecryptedMessage>>()
        for (room in rooms.take(roomCap)) {
          val key = resolveChatKey(room, prefs, dirList)
          val keyHash = key.contentHashCode()
          val rawList = repository.fetchMessagesForSearch(
            chatRoom = room,
            uid = currentUserId,
            preferLocalOnly = true,
          ).takeLast(msgCap)
          if (rawList.isNotEmpty()) {
            resultMap[room.id] = rawList.map { msg ->
              DecryptedMessage(
                raw = msg,
                text = decryptMessageCached(msg, room.id, key, keyHash),
                isPendingWrite = false,
              )
            }
          }
        }
        _cachedRoomMessagesForAnalytics.value = resultMap
      }
    }
  }

  private fun resolveChatKey(
    chat: ChatRoom,
    @Suppress("UNUSED_PARAMETER") prefs: NovaSettingsState,
    @Suppress("UNUSED_PARAMETER") directory: List<DirectoryProfile>,
  ): ByteArray = E2eeCryptoManager.deriveSharedRoomKey(chat.id)

  private suspend fun resolveChatKeyForMutation(
    chat: ChatRoom,
    @Suppress("UNUSED_PARAMETER") directory: List<DirectoryProfile>,
  ): ByteArray = E2eeCryptoManager.deriveSharedRoomKey(chat.id)

  fun ensureAndOpenSpeakAiTestChat(onReady: (ChatRoom) -> Unit = {}) {
    if (isLocalOnlyAccount()) {
      _statusBanner.value = "Привяжите Google почту в Профиле или Настройках для SpeakAI"
      return
    }
    viewModelScope.launch {
      val existing = aiChatRoom.value
      if (existing != null) {
        onReady(existing)
        return@launch
      }
      val res = repository.ensureAiTestChat(myProfile.value)
      res.onSuccess { room ->
        onReady(room)
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось открыть тест SpeakAI"
      }
    }
  }

  fun ensureAndOpenZavqonAiTestChat(onReady: (ChatRoom) -> Unit = {}) =
    ensureAndOpenSpeakAiTestChat(onReady)

  fun openSpeakAiChat(onReady: () -> Unit = {}) {
    ensureAndOpenSpeakAiTestChat { room ->
      _selectedChatRaw.value = room
      onReady()
    }
  }

  fun openZavqonAiChat(onReady: () -> Unit = {}) = openSpeakAiChat(onReady)

  fun setSelectedChatSelfDestructSec(seconds: Int) {
    val chat = selectedChat.value ?: return
    if (chat.parsedType != ChatType.DIRECT) return
    val sanitized = seconds.coerceIn(0, 604_800)
    _chatSelfDestructOverrides.value = _chatSelfDestructOverrides.value + (chat.id to sanitized)
    viewModelScope.launch {
      preferences.setChatSelfDestructTimer(currentUserId, chat.id, sanitized)
    }
    _statusBanner.value = if (sanitized > 0) {
      "Секретный режим: автоудаление через ${NovaSelfDestructFormatter.formatDuration(sanitized)}"
    } else {
      "Таймер самоуничтожения выключен"
    }
  }

  fun burnSecretMessagesInChat(chatRoom: ChatRoom) {
    if (chatRoom.parsedType != ChatType.DIRECT) return
    viewModelScope.launch {
      val res = repository.wipeAllSelfDestructMessagesInChat(chatRoom)
      res.onSuccess { count ->
        synchronized(decryptedTextCache) {
          decryptedTextCache.evictAll()
        }
        _restoredBackupMessages.value = _restoredBackupMessages.value.toMutableMap().apply {
          val prev = this[chatRoom.id] ?: return@apply
          put(chatRoom.id, prev.filterNot { it.selfDestructSec > 0 })
        }
        _statusBanner.value = if (count > 0) {
          "🔥 Секретные сообщения уничтожены ($count)"
        } else {
          "В этом чате нет сообщений с таймером"
        }
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось сжечь таймерные сообщения"
      }
    }
  }

  private fun currentSelfDestructSecFor(chat: ChatRoom): Int =
    if (chat.parsedType == ChatType.DIRECT) {
      (chatSelfDestructTimers.value[chat.id] ?: settings.value.defaultDirectSelfDestructSec)
        .coerceIn(0, 604_800)
    } else {
      0
    }

  fun refreshCloudBackupMetadata() {
    if (isLocalOnlyAccount()) return
    viewModelScope.launch {
      repository.fetchCloudBackupMetadata(currentUserId)
    }
  }

  fun createCloudBackup(passphrase: String) {
    if (isLocalOnlyAccount()) {
      _cloudBackupError.value = "Войдите в Google-аккаунт для облачного бэкапа в Firebase Storage"
      _statusBanner.value = _cloudBackupError.value
      return
    }
    val cleanPass = passphrase.trim()
    if (cleanPass.length < 4) {
      _cloudBackupError.value = "Ключ шифрования должен содержать минимум 4 символа"
      return
    }
    if (_isCreatingBackup.value || _isRestoringBackup.value) return
    viewModelScope.launch {
      _isCreatingBackup.value = true
      _cloudBackupProgress.value = 0.02f
      _cloudBackupError.value = null
      _cloudBackupStatus.value = null
      val rooms = (chats.value as? UiState.Success)?.data.orEmpty()
      val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
      val keyMap = rooms.associate { room ->
        room.id to resolveChatKey(room, settings.value, dirList)
      }
      val res = repository.createEncryptedCloudBackup(
        uid = currentUserId,
        chatRooms = rooms,
        sharedKeyByChatId = keyMap,
        passphrase = cleanPass,
        onProgress = { pct -> _cloudBackupProgress.value = pct },
      )
      _isCreatingBackup.value = false
      _cloudBackupProgress.value = null
      res.onSuccess { summary ->
        val msg = "Зашифрованный бэкап сохранён: ${summary.chatCount} чатов, ${summary.messageCount} сообщ."
        _cloudBackupStatus.value = msg
        _statusBanner.value = msg
      }.onFailure { err ->
        val errMsg = err.localizedMessage ?: "Не удалось создать резервную копию в Firebase Storage"
        _cloudBackupError.value = errMsg
        _statusBanner.value = errMsg
      }
    }
  }

  fun restoreCloudBackup(passphrase: String) {
    if (isLocalOnlyAccount()) {
      _cloudBackupError.value = "Войдите в Google-аккаунт для восстановления из Firebase Storage"
      _statusBanner.value = _cloudBackupError.value
      return
    }
    val cleanPass = passphrase.trim()
    if (cleanPass.length < 4) {
      _cloudBackupError.value = "Введите пароль шифрования (от 4 символов)"
      return
    }
    if (_isCreatingBackup.value || _isRestoringBackup.value) return
    viewModelScope.launch {
      _isRestoringBackup.value = true
      _cloudBackupProgress.value = 0.05f
      _cloudBackupError.value = null
      _cloudBackupStatus.value = null
      val res = repository.restoreEncryptedCloudBackup(
        uid = currentUserId,
        passphrase = cleanPass,
        onProgress = { pct -> _cloudBackupProgress.value = pct },
      )
      _isRestoringBackup.value = false
      _cloudBackupProgress.value = null
      res.onSuccess { restored ->
        _restoredBackupRooms.value = restored.restoredRooms
        _restoredBackupMessages.value = restored.restoredMessagesByChatId
        synchronized(decryptedTextCache) {
          decryptedTextCache.evictAll()
        }
        val msg = "Восстановлено: ${restored.summary.chatCount} чатов, ${restored.summary.messageCount} сообщ. и ключ ${restored.keyFingerprint}"
        _cloudBackupStatus.value = msg
        _statusBanner.value = msg
      }.onFailure { err ->
        val errMsg = err.localizedMessage ?: "Не удалось расшифровать резервную копию (проверьте ключ)"
        _cloudBackupError.value = errMsg
        _statusBanner.value = errMsg
      }
    }
  }

  fun deleteCloudBackup() {
    if (isLocalOnlyAccount() || _isDeletingBackup.value) return
    viewModelScope.launch {
      _isDeletingBackup.value = true
      _cloudBackupError.value = null
      val res = repository.deleteCloudBackup(currentUserId)
      _isDeletingBackup.value = false
      res.onSuccess {
        _cloudBackupStatus.value = "Облачная резервная копия удалена из Firebase Storage"
        _statusBanner.value = _cloudBackupStatus.value
      }.onFailure { err ->
        val errMsg = err.localizedMessage ?: "Не удалось удалить резервную копию"
        _cloudBackupError.value = errMsg
        _statusBanner.value = errMsg
      }
    }
  }

  private fun scheduleStickerAutoBackup() {
    if (!stickerAutoBackupEnabled.value || isLocalOnlyAccount()) return
    stickerAutoBackupJob?.cancel()
    stickerAutoBackupJob = viewModelScope.launch {
      delay(2_200L)
      if (stickerAutoBackupEnabled.value && !isLocalOnlyAccount()) {
        backupCustomStickerPacksToFirestore(isAuto = true)
      }
    }
  }

  fun setStickerAutoBackupEnabled(enabled: Boolean) {
    if (enabled && isLocalOnlyAccount()) {
      _stickerSyncWorking.value = Triple(false, false, null to "Войдите в Google-аккаунт для авто-синхронизации")
      _statusBanner.value = "Войдите в Google-аккаунт для авто-синхронизации стикеров"
      return
    }
    viewModelScope.launch {
      preferences.setStickerAutoBackupEnabled(currentUserId, enabled)
      _stickerSyncWorking.value = Triple(
        false,
        false,
        (if (enabled) "Авто-бэкап включён" else "Авто-бэкап выключен") to null,
      )
      if (enabled && !isLocalOnlyAccount()) {
        backupCustomStickerPacksToFirestore(isAuto = true)
      }
    }
  }

  fun backupCustomStickerPacksToFirestore(isAuto: Boolean = false) {
    if (isLocalOnlyAccount()) {
      val msg = "Войдите в Google-аккаунт для бэкапа стикеров в Firestore"
      _stickerSyncWorking.value = Triple(false, false, null to msg)
      _statusBanner.value = msg
      return
    }
    val cur = _stickerSyncWorking.value
    if (cur.first || cur.second) return
    viewModelScope.launch {
      _stickerSyncWorking.value = Triple(true, false, null to null)
      val packs = preferences.customStickerPacksFlow(currentUserId).first()
      val favorites = preferences.favoriteCustomStickersFlow(currentUserId).first()
      val autoEnabled = preferences.stickerAutoBackupEnabledFlow(currentUserId).first()
      val res = repository.backupCustomStickerPacksToFirestore(
        uid = currentUserId,
        packs = packs,
        favorites = favorites,
        autoSyncEnabled = autoEnabled,
      )
      res.onSuccess { (count, ts) ->
        preferences.setStickerLastBackupAtMs(currentUserId, ts)
        preferences.setStickerCloudPackCount(currentUserId, count)
        val msg = if (isAuto) {
          "Авто-синхронизация: сохранено $count паков"
        } else {
          "Стикерпаки сохранены в Firestore ($count паков, ${favorites.size} избранных)"
        }
        _stickerSyncWorking.value = Triple(false, false, msg to null)
        if (!isAuto) _statusBanner.value = msg
      }.onFailure { err ->
        val errMsg = err.localizedMessage ?: "Не удалось сохранить стикерпаки"
        _stickerSyncWorking.value = Triple(false, false, null to errMsg)
        if (!isAuto) _statusBanner.value = "Ошибка бэкапа стикеров: $errMsg"
      }
    }
  }

  fun restoreCustomStickerPacksFromFirestore() {
    if (isLocalOnlyAccount()) {
      val msg = "Войдите в Google-аккаунт для восстановления стикеров из Firestore"
      _stickerSyncWorking.value = Triple(false, false, null to msg)
      _statusBanner.value = msg
      return
    }
    val cur = _stickerSyncWorking.value
    if (cur.first || cur.second) return
    viewModelScope.launch {
      _stickerSyncWorking.value = Triple(false, true, null to null)
      val res = repository.restoreCustomStickerPacksFromFirestore(currentUserId)
      res.onSuccess { restored ->
        if (restored.packs.isNotEmpty()) {
          restored.packs.forEach { pack ->
            preferences.saveCustomStickerPack(currentUserId, pack)
            preferences.setStickerPackInstalled(currentUserId, pack.id, true)
          }
        }
        if (restored.favorites.isNotEmpty()) {
          val localFavs = preferences.favoriteCustomStickersFlow(currentUserId).first()
          val mergedFavs = (restored.favorites + localFavs).distinctBy { it.id }.take(64)
          preferences.replaceFavoriteCustomStickers(currentUserId, mergedFavs)
        }
        if (restored.updatedAtMs > 0L) {
          preferences.setStickerLastBackupAtMs(currentUserId, restored.updatedAtMs)
        }
        preferences.setStickerCloudPackCount(currentUserId, restored.packs.size)
        val msg = if (restored.packs.isEmpty() && restored.favorites.isEmpty()) {
          "В Firestore пока нет сохранённых стикерпаков"
        } else {
          "Восстановлено из Firestore: ${restored.packs.size} паков, ${restored.favorites.size} избранных"
        }
        _stickerSyncWorking.value = Triple(false, false, msg to null)
        _statusBanner.value = msg
      }.onFailure { err ->
        val errMsg = err.localizedMessage ?: "Не удалось восстановить стикерпаки"
        _stickerSyncWorking.value = Triple(false, false, null to errMsg)
        _statusBanner.value = "Ошибка восстановления стикеров: $errMsg"
      }
    }
  }

  fun switchAppMode(targetMode: AppMode, onNeedsPasswordVerification: () -> Unit) {
    if (targetMode == AppMode.EMPLOYEE_CONSOLE) {
      val verified = settings.value.passwordVerified
      if (!PasswordVerificationAccess.canEnterConsole(verified)) {
        onNeedsPasswordVerification()
        return
      }
      _selectedChatRaw.value = null
      viewModelScope.launch {
        preferences.setAppMode(AppMode.EMPLOYEE_CONSOLE)
      }
    } else {
      viewModelScope.launch {
        preferences.setAppMode(AppMode.STANDARD)
      }
    }
  }

  fun verifyAccessPassword(passwordInput: String, onResult: (Boolean) -> Unit) {
    if (!PasswordVerificationAccess.verifyPassword(passwordInput)) {
      _statusBanner.value = "Неверный пароль верификации"
      onResult(false)
      return
    }
    viewModelScope.launch {
      preferences.setPasswordVerified(true)
      preferences.setAppMode(AppMode.EMPLOYEE_CONSOLE)
      _selectedChatRaw.value = null
      _statusBanner.value = "Верификация паролем пройдена! Консоль открыта"
      onResult(true)
    }
  }

  fun resetPasswordVerification() {
    viewModelScope.launch {
      preferences.setAppMode(AppMode.STANDARD)
      preferences.setPasswordVerified(false)
      _statusBanner.value = "Верификация паролем сброшена"
    }
  }

  fun blockUser(target: DirectoryProfile) {
    if (isLocalOnlyAccount()) {
      _statusBanner.value = "Привяжите Google почту в Профиле или Настройках для облачных функций"
      return
    }
    viewModelScope.launch {
      val res = repository.blockUser(target)
      _statusBanner.value =
        if (res.isSuccess) "Пользователь ${target.displayName.ifBlank { target.novaId }} заблокирован"
        else (res.exceptionOrNull()?.localizedMessage ?: "Не удалось заблокировать пользователя")
    }
  }

  fun unblockUser(targetUserId: String) {
    if (isLocalOnlyAccount()) return
    viewModelScope.launch {
      val res = repository.unblockUser(targetUserId)
      _statusBanner.value =
        if (res.isSuccess) "Пользователь разблокирован"
        else (res.exceptionOrNull()?.localizedMessage ?: "Не удалось разблокировать пользователя")
    }
  }

  fun reportUser(
    target: DirectoryProfile,
    reason: String,
    details: String,
    onDone: () -> Unit = {},
  ) {
    if (isLocalOnlyAccount()) {
      _statusBanner.value = "Привяжите Google почту в Профиле или Настройках для отправки репорта"
      return
    }
    viewModelScope.launch {
      val res = repository.submitUserReport(
        target = target,
        reason = reason,
        details = details,
        myProfile = myProfile.value,
      )
      if (res.isSuccess) {
        _statusBanner.value = "Репорт на ${target.displayName.ifBlank { target.novaId }} отправлен"
        onDone()
      } else {
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Не удалось отправить репорт"
      }
    }
  }

  fun resolveReport(
    reportId: String,
    decision: ReportDecision = ReportDecision.PARDONED,
    note: String = "",
  ) {
    viewModelScope.launch {
      val res = repository.resolveReport(reportId, decision, note)
      _statusBanner.value =
        if (res.isSuccess) {
          when (decision) {
            ReportDecision.PARDONED -> "Решение по репорту: Помиловать"
            ReportDecision.WARNED -> "Предупреждение выдано"
            ReportDecision.NONE -> "Обращение закрыто"
          }
        } else {
          res.exceptionOrNull()?.localizedMessage ?: "Не удалось обновить статус"
        }
    }
  }

  fun setSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun setSearchFilterCategory(category: SearchFilterCategory) {
    _searchFilterCategory.value = category
  }

  fun recordSearchQuery(query: String) {
    val clean = query.trim()
    if (clean.length < 2) return
    viewModelScope.launch {
      preferences.addRecentSearch(currentUserId, clean)
    }
  }

  fun removeRecentSearch(query: String) {
    viewModelScope.launch {
      preferences.removeRecentSearch(currentUserId, query)
    }
  }

  fun clearRecentSearches() {
    viewModelScope.launch {
      preferences.clearRecentSearches(currentUserId)
      _statusBanner.value = "История поиска очищена"
    }
  }

  fun setChatFilterTab(tab: ChatFilterTab) {
    _chatFilterTab.value = tab
  }

  fun selectChat(chat: ChatRoom?) {
    val prev = _selectedChatRaw.value
    if (prev != null && prev.id != chat?.id) {
      flushDraftForChat(prev.id)
      typingAutoClearJob?.cancel()
      val hadActiveTyping = lastTypingChatId != null
      lastTypingSentMs = 0L
      lastTypingChatId = null
      if (hadActiveTyping) {
        viewModelScope.launch { repository.updateTypingStatus(prev, isTyping = false, myProfile = myProfile.value) }
      }
    }
    if (prev?.id != chat?.id) {
      soundedChatId = null
      soundedIncomingMessageIds.clear()
      hasCapturedOpenChatSoundBaseline = false
    }
    _selectedChatRaw.value = chat
    NovaBackgroundSyncWorker.setActiveChatId(chat?.id)
    if (chat != null) {
      NovaNotifications.clearChatNotification(appContext, chat.id)
    }
    _highlightedMessageId.value = null
    _highlightedSearchQuery.value = ""
    _activeCommentMessage.value = null
    if (chat != null && chat.publicRoom && chat.parsedType == ChatType.GROUP && currentUserId !in chat.memberUids) {
      viewModelScope.launch { repository.joinPublicRoom(chat) }
    }
  }

  fun updateChatDraft(chatId: String, text: String) {
    if (chatId.isBlank()) return
    val normalized = if (text.isBlank()) "" else text.take(2000)
    _liveDraftOverrides.value = _liveDraftOverrides.value + (chatId to normalized.ifBlank { null })
    draftSaveJobs.remove(chatId)?.cancel()
    if (normalized.isBlank()) {
      viewModelScope.launch {
        preferences.setChatDraft(currentUserId, chatId, "")
      }
    } else {
      draftSaveJobs[chatId] = viewModelScope.launch {
        delay(250L)
        preferences.setChatDraft(currentUserId, chatId, normalized)
      }
    }
  }

  private fun flushDraftForChat(chatId: String) {
    if (chatId.isBlank()) return
    val pendingJob = draftSaveJobs.remove(chatId) ?: return
    if (pendingJob.isActive) {
      pendingJob.cancel()
      val latest = _liveDraftOverrides.value[chatId].orEmpty()
      viewModelScope.launch {
        preferences.setChatDraft(currentUserId, chatId, latest)
      }
    }
  }

  fun onComposerTextChanged(text: String) {
    val chat = selectedChat.value ?: return
    updateChatDraft(chat.id, text)
    if (!settings.value.typingIndicatorsEnabled) {
      clearTypingNow()
      return
    }
    if (chat.id.startsWith("local_saved_") || chat.parsedType == ChatType.AI || Firebase.auth.currentUser == null) return
    if (text.isBlank()) {
      clearTypingNow()
      return
    }
    val now = System.currentTimeMillis()
    if (lastTypingChatId != chat.id || now - lastTypingSentMs >= 2500L) {
      lastTypingChatId = chat.id
      lastTypingSentMs = now
      viewModelScope.launch {
        repository.updateTypingStatus(chat, isTyping = true, myProfile = myProfile.value)
      }
    }
    typingAutoClearJob?.cancel()
    typingAutoClearJob = viewModelScope.launch {
      delay(3500L)
      lastTypingSentMs = 0L
      lastTypingChatId = null
      repository.updateTypingStatus(chat, isTyping = false, myProfile = myProfile.value)
    }
  }

  fun clearTypingNow() {
    typingAutoClearJob?.cancel()
    val hadActiveTyping = lastTypingChatId != null
    lastTypingSentMs = 0L
    lastTypingChatId = null
    if (!hadActiveTyping) return
    val chat = selectedChat.value ?: return
    viewModelScope.launch {
      repository.updateTypingStatus(chat, isTyping = false, myProfile = myProfile.value)
    }
  }

  private fun playMessageSentSoundIfEnabled() {
    if (settings.value.messageSoundsEnabled) {
      NovaSoundPlayer.playMessageSent(appContext)
    }
  }

  fun openChatAtMessage(
    chat: ChatRoom,
    messageId: String?,
    searchKeyword: String = _searchQuery.value.trim(),
  ) {
    if (_selectedChatRaw.value?.id != chat.id) {
      soundedChatId = null
      soundedIncomingMessageIds.clear()
      hasCapturedOpenChatSoundBaseline = false
    }
    _selectedChatRaw.value = chat
    _highlightedMessageId.value = messageId
    _highlightedSearchQuery.value = searchKeyword.trim()
    _activeCommentMessage.value = null
    if (chat.publicRoom && chat.parsedType == ChatType.GROUP && currentUserId !in chat.memberUids) {
      viewModelScope.launch { repository.joinPublicRoom(chat) }
    }
  }

  fun clearHighlightedMessage() {
    _highlightedMessageId.value = null
  }

  fun clearHighlightedSearchQuery() {
    _highlightedSearchQuery.value = ""
  }

  fun openComments(message: DecryptedMessage?) {
    _activeCommentMessage.value = message
  }

  fun sendMessage(text: String) {
    sendMessageInternal(text = text, replyTo = null)
  }

  fun sendReplyMessage(text: String, replyTo: DecryptedMessage?) {
    sendMessageInternal(text = text, replyTo = replyTo)
  }

  private fun sendMessageInternal(text: String, replyTo: DecryptedMessage?) {
    val chat = selectedChat.value ?: return
    val clean = text.trim()
    if (clean.isEmpty()) return
    clearTypingNow()
    updateChatDraft(chat.id, "")
    val encrypt = settings.value.encryptMessagesEnabled

    val replyId = replyTo?.raw?.id.orEmpty()
    val replySender = replyTo?.raw?.senderName?.ifBlank { "Пользователь" }.orEmpty()
    val replyPreview = replyTo?.let { buildMessageSummaryPreview(it) }.orEmpty()

    viewModelScope.launch {
      val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
      val key = resolveChatKeyForMutation(chat, dirList)
      val res = repository.sendEncryptedMessage(
        chatRoom = chat,
        plaintext = clean,
        myProfile = myProfile.value,
        replyToMessageId = replyId,
        replyToSenderName = replySender,
        replyToPreview = replyPreview,
        selfDestructSec = currentSelfDestructSecFor(chat),
        sharedKeyBytes = key,
        encrypt = encrypt,
      )
      if (res.isFailure) {
        updateChatDraft(chat.id, text)
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Ошибка отправки"
        return@launch
      }
      playMessageSentSoundIfEnabled()

      if (chat.parsedType == ChatType.AI) {
        triggerSpeakAiReply(chat, clean, key)
      }
    }
  }

  private fun buildMessageSummaryPreview(message: DecryptedMessage): String =
    when (MessageType.fromRaw(message.raw.messageType)) {
      MessageType.POLL -> "📊 Опрос: ${message.raw.pollQuestion.ifBlank { message.text }}"
      MessageType.GAME -> "🎮 ${message.text}"
      MessageType.VOICE -> "🎤 ${message.text}"
      MessageType.IMAGE -> if (message.raw.isGifMessage) "GIF" else "📷 Фото"
      MessageType.VIDEO -> "🎬 Видео"
      MessageType.VIDEO_NOTE -> "⭕ Видеокружок"
      MessageType.FILE -> "📎 ${message.raw.mediaFileName.ifBlank { "Файл" }}"
      MessageType.STICKER -> NovaStickerPackShareCodec.formatPreview(message.raw.stickerId, message.text)
      else -> message.text
    }.trim().take(240)

  fun sendPoll(
    question: String,
    options: List<String>,
    allowMultiple: Boolean,
    isAnonymous: Boolean = false,
    quizCorrectIndex: Int = -1,
    quizExplanation: String = "",
  ) {
    val chat = selectedChat.value ?: return
    val encrypt = settings.value.encryptMessagesEnabled
    viewModelScope.launch {
      val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
      val key = resolveChatKeyForMutation(chat, dirList)
      val res = repository.sendPollMessage(
        chatRoom = chat,
        question = question,
        options = options,
        allowMultiple = allowMultiple,
        myProfile = myProfile.value,
        sharedKeyBytes = key,
        encrypt = encrypt,
        isAnonymous = isAnonymous,
        quizCorrectIndex = quizCorrectIndex,
        quizExplanation = quizExplanation,
        selfDestructSec = currentSelfDestructSecFor(chat),
      )
      if (res.isFailure) {
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Не удалось создать опрос"
      } else {
        playMessageSentSoundIfEnabled()
      }
    }
  }

  fun voteInPoll(message: DecryptedMessage, optionIndex: Int) {
    val chat = selectedChat.value ?: return
    val msgId = message.raw.id
    if (msgId.isBlank()) {
      _statusBanner.value = "Опрос ещё сохраняется, повторите через секунду"
      return
    }
    val meta = NovaPollMetadataCodec.decode(message.text)
    if (meta.isClosed) {
      _statusBanner.value = "Опрос уже завершён"
      return
    }
    if (meta.isQuiz && NovaPollLogic.hasUserVoted(message.raw.pollVotes, currentUserId)) {
      _statusBanner.value = "В викторине нельзя изменить ответ"
      return
    }
    val optimisticVotes = NovaPollLogic.computeUpdatedPollVotes(
      currentVotes = message.raw.pollVotes,
      uid = currentUserId,
      optionIndex = optionIndex,
      allowMultiple = message.raw.pollMultipleChoice,
      optionCount = message.raw.pollOptions.size,
    )
    _optimisticPollVotes.value = _optimisticPollVotes.value + (msgId to optimisticVotes)

    viewModelScope.launch {
      val res = repository.voteInPoll(chat, message.raw, optionIndex, message.text)
      if (res.isFailure) {
        _optimisticPollVotes.value = _optimisticPollVotes.value - msgId
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Не удалось проголосовать"
      } else {
        delay(600L)
        if (_optimisticPollVotes.value[msgId] == optimisticVotes) {
          _optimisticPollVotes.value = _optimisticPollVotes.value - msgId
        }
      }
    }
  }

  fun retractPollVote(message: DecryptedMessage) {
    val chat = selectedChat.value ?: return
    val msgId = message.raw.id
    if (msgId.isBlank()) return
    val meta = NovaPollMetadataCodec.decode(message.text)
    if (meta.isClosed) {
      _statusBanner.value = "Опрос уже завершён"
      return
    }
    if (meta.isQuiz) {
      _statusBanner.value = "В викторине нельзя отменить голос"
      return
    }
    val optimisticVotes = NovaPollLogic.retractAllVotes(message.raw.pollVotes, currentUserId)
    _optimisticPollVotes.value = _optimisticPollVotes.value + (msgId to optimisticVotes)

    viewModelScope.launch {
      val res = repository.retractPollVote(chat, message.raw, message.text)
      if (res.isFailure) {
        _optimisticPollVotes.value = _optimisticPollVotes.value - msgId
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Не удалось отменить голос"
      } else {
        delay(600L)
        if (_optimisticPollVotes.value[msgId] == optimisticVotes) {
          _optimisticPollVotes.value = _optimisticPollVotes.value - msgId
        }
      }
    }
  }

  fun togglePollClosed(message: DecryptedMessage) {
    val chat = selectedChat.value ?: return
    val msgId = message.raw.id
    if (msgId.isBlank()) return
    val currentMeta = NovaPollMetadataCodec.decode(message.text)
    val nextClosed = !currentMeta.isClosed
    val encrypt = settings.value.encryptMessagesEnabled
    viewModelScope.launch {
      val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
      val key = resolveChatKeyForMutation(chat, dirList)
      val res = repository.setPollClosed(
        chatRoom = chat,
        message = message.raw,
        currentDecryptedText = message.text,
        closed = nextClosed,
        sharedKeyBytes = key,
        encrypt = encrypt,
      )
      if (res.isSuccess) {
        _statusBanner.value = if (nextClosed) "Опрос завершён" else "Опрос открыт снова"
      } else {
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Не удалось обновить статус опроса"
      }
    }
  }

  fun pinMessage(message: DecryptedMessage) {
    val chat = selectedChat.value ?: return
    val preview = when (MessageType.fromRaw(message.raw.messageType)) {
      MessageType.POLL -> "📊 Опрос: ${message.raw.pollQuestion.ifBlank { message.text }}"
      MessageType.VOICE -> "🎤 ${message.text}"
      MessageType.IMAGE -> "📷 Фото"
      MessageType.VIDEO -> "🎬 Видео"
      MessageType.FILE -> "📎 ${message.raw.mediaFileName.ifBlank { "Файл" }}"
      MessageType.STICKER -> NovaStickerPackShareCodec.formatPreview(message.raw.stickerId, message.text)
      else -> message.text
    }
    viewModelScope.launch {
      val res = repository.pinMessage(chat, message.raw, preview)
      res.onSuccess { updatedRoom ->
        _selectedChatRaw.value = updatedRoom
        _statusBanner.value = "Сообщение закреплено"
      }.onFailure {
        _statusBanner.value = it.localizedMessage ?: "Не удалось закрепить сообщение"
      }
    }
  }

  fun unpinMessage() {
    val chat = selectedChat.value ?: return
    viewModelScope.launch {
      val res = repository.unpinMessage(chat)
      res.onSuccess { updatedRoom ->
        _selectedChatRaw.value = updatedRoom
        _statusBanner.value = "Сообщение откреплено"
      }.onFailure {
        _statusBanner.value = it.localizedMessage ?: "Не удалось открепить сообщение"
      }
    }
  }

  fun deleteMessage(message: DecryptedMessage, targetRoom: ChatRoom? = null) {
    val chat = targetRoom ?: selectedChat.value ?: aiChatRoom.value ?: return
    viewModelScope.launch {
      val res = repository.deleteMessage(chat, message.raw)
      res.onSuccess { updatedRoom ->
        if (_selectedChatRaw.value?.id == updatedRoom.id) {
          _selectedChatRaw.value = updatedRoom
        }
        _statusBanner.value = "Сообщение удалено"
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось удалить сообщение"
      }
    }
  }

  fun editMessage(message: DecryptedMessage, newText: String, targetRoom: ChatRoom? = null) {
    val chat = targetRoom ?: selectedChat.value ?: aiChatRoom.value ?: return
    val clean = newText.trim()
    if (clean.isEmpty()) return
    if (clean == message.text.trim()) return
    val encrypt = settings.value.encryptMessagesEnabled
    viewModelScope.launch {
      val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
      val key = resolveChatKeyForMutation(chat, dirList)
      val res = repository.editMessage(
        chatRoom = chat,
        message = message.raw,
        newPlaintext = clean,
        sharedKeyBytes = key,
        encrypt = encrypt,
      )
      res.onSuccess {
        _statusBanner.value = "Сообщение изменено"
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось изменить сообщение"
      }
    }
  }

  fun forwardMessage(message: DecryptedMessage, targetRoom: ChatRoom, sourceRoom: ChatRoom? = null) {
    val origin = sourceRoom ?: selectedChat.value ?: aiChatRoom.value ?: return
    val encrypt = settings.value.encryptMessagesEnabled
    viewModelScope.launch {
      val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
      val sourceKey = resolveChatKeyForMutation(origin, dirList)
      val targetKey = resolveChatKeyForMutation(targetRoom, dirList)
      val res = repository.forwardMessageToRoom(
        sourceRoom = origin,
        targetRoom = targetRoom,
        sourceMessage = message.raw,
        sourceText = message.text,
        myProfile = myProfile.value,
        sourceSharedKeyBytes = sourceKey,
        targetSharedKeyBytes = targetKey,
        encrypt = encrypt,
      )
      res.onSuccess {
        playMessageSentSoundIfEnabled()
        _statusBanner.value = "Переслано в «${targetRoom.title}»"
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось переслать сообщение"
      }
    }
  }

  fun loadRemoteStickers() {
    refreshStorageStickerPacks(forceRefresh = false)
  }

  fun refreshStorageStickerPacks(forceRefresh: Boolean = true) {
    if (_isLoadingStickers.value) return
    if (isLocalOnlyAccount()) {
      val cached = stickerPackRepository.loadCachedPacks()
      if (cached.isNotEmpty()) {
        _storageStickerPacks.value = UiState.Success(cached)
        _remoteStickers.value = cached.flatMap { it.stickers }
      } else if (forceRefresh) {
        _storageStickerPacks.value = UiState.Error(
          "Привяжите Google почту для загрузки облачных стикерпаков Firebase Storage",
        )
      }
      return
    }
    viewModelScope.launch {
      _isLoadingStickers.value = true
      if ((_storageStickerPacks.value as? UiState.Success)?.data.isNullOrEmpty()) {
        _storageStickerPacks.value = UiState.Loading
      }
      val res = stickerPackRepository.fetchStickerPacks(forceRefresh = forceRefresh)
      _isLoadingStickers.value = false
      res.onSuccess { packs ->
        _storageStickerPacks.value = UiState.Success(packs)
        _remoteStickers.value = packs.flatMap { it.stickers }
      }.onFailure { err ->
        val cached = stickerPackRepository.loadCachedPacks()
        if (cached.isNotEmpty()) {
          _storageStickerPacks.value = UiState.Success(cached)
          _remoteStickers.value = cached.flatMap { it.stickers }
        } else {
          _storageStickerPacks.value = UiState.Error(
            err.localizedMessage ?: "Не удалось загрузить стикерпаки из Firebase Storage",
          )
        }
      }
    }
  }

  fun toggleInstallStoragePack(packId: String) {
    if (packId.isBlank()) return
    viewModelScope.launch {
      val currentlyInstalled = packId in installedStoragePackIds.value
      preferences.setStoragePackInstalled(currentUserId, packId, !currentlyInstalled)
      _statusBanner.value = if (!currentlyInstalled) {
        "Облачный стикерпак добавлен в панель"
      } else {
        "Облачный стикерпак скрыт из панели"
      }
    }
  }

  fun sendSticker(stickerId: String, caption: String, mediaUrl: String? = null) {
    val chat = selectedChat.value ?: return
    clearTypingNow()
    val encrypt = settings.value.encryptMessagesEnabled
    viewModelScope.launch {
      val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
      val key = resolveChatKeyForMutation(chat, dirList)
      val res = repository.sendEncryptedMessage(
        chatRoom = chat,
        plaintext = caption,
        myProfile = myProfile.value,
        messageType = MessageType.STICKER,
        stickerId = stickerId,
        stickerMediaUrl = mediaUrl,
        selfDestructSec = currentSelfDestructSecFor(chat),
        sharedKeyBytes = key,
        encrypt = encrypt,
      )
      if (res.isFailure) {
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Не удалось отправить стикер"
      } else {
        playMessageSentSoundIfEnabled()
      }
    }
  }

  fun toggleInstallStickerPack(packId: String) {
    viewModelScope.launch {
      val currentlyInstalled = packId in installedStickerPackIds.value
      preferences.setStickerPackInstalled(currentUserId, packId, !currentlyInstalled)
      _statusBanner.value = if (!currentlyInstalled) {
        "Набор стикеров добавлен"
      } else {
        "Набор стикеров скрыт из панели"
      }
    }
  }

  fun createCustomStickerPack(
    title: String,
    badgeEmoji: String,
    stickers: List<CustomStickerItem>,
    onCreated: (CustomStickerPack) -> Unit = {},
    category: String = "",
  ) {
    val cleanTitle = title.trim().take(40)
    if (cleanTitle.isBlank()) {
      _statusBanner.value = "Введите название набора"
      return
    }
    if (stickers.isEmpty()) {
      _statusBanner.value = "Добавьте хотя бы один стикер в набор"
      return
    }
    val pack = CustomStickerPack(
      id = "custom_${System.currentTimeMillis()}",
      title = cleanTitle,
      badgeEmoji = badgeEmoji.trim().ifBlank { "🎨" }.take(8),
      stickers = stickers.take(32),
      createdAtMs = System.currentTimeMillis(),
      category = category.trim().take(32),
    )
    viewModelScope.launch {
      preferences.saveCustomStickerPack(currentUserId, pack)
      preferences.setStickerPackInstalled(currentUserId, pack.id, true)
      _statusBanner.value = "Стикерпак «$cleanTitle» создан"
      scheduleStickerAutoBackup()
      onCreated(pack)
    }
  }

  fun addCustomStickerFromPhoto(
    packId: String,
    label: String,
    uri: Uri,
    onDone: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isSendingMedia.value = true
      val res = repository.uploadCustomStickerImage(uri)
      _isSendingMedia.value = false
      res.onSuccess { (url, inlineB64) ->
        val item = CustomStickerItem(
          id = "cs_${System.currentTimeMillis()}",
          label = label.trim().ifBlank { "Свой стикер" }.take(24),
          emoji = "🖼️",
          imageUrl = url,
          inlineBase64 = inlineB64,
        )
        preferences.addStickerToCustomPack(currentUserId, packId, item)
        _statusBanner.value = "Стикер добавлен в набор"
        scheduleStickerAutoBackup()
        onDone()
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось обработать изображение стикера"
      }
    }
  }

  fun uploadStickerImageForNewPack(
    uri: Uri,
    onReady: (url: String, inlineBase64: String) -> Unit,
  ) {
    viewModelScope.launch {
      _isSendingMedia.value = true
      val res = repository.uploadCustomStickerImage(uri)
      _isSendingMedia.value = false
      res.onSuccess { (url, b64) ->
        onReady(url, b64)
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось подготовить стикер"
      }
    }
  }

  fun deleteCustomStickerPack(packId: String) {
    viewModelScope.launch {
      preferences.deleteCustomStickerPack(currentUserId, packId)
      preferences.setStickerPackInstalled(currentUserId, packId, false)
      _statusBanner.value = "Свой стикерпак удалён"
      scheduleStickerAutoBackup()
    }
  }

  fun importCustomStickerPack(pack: CustomStickerPack) {
    val cleanTitle = pack.title.trim().ifBlank { "Импортированный набор" }.take(40)
    if (pack.stickers.isEmpty()) {
      _statusBanner.value = "В импортируемом наборе нет стикеров"
      return
    }
    val normalized = pack.copy(
      id = pack.id.ifBlank { "import_${System.currentTimeMillis()}" }.take(48),
      title = cleanTitle,
      badgeEmoji = pack.badgeEmoji.trim().ifBlank { "✨" }.take(8),
      stickers = pack.stickers.take(32),
      createdAtMs = System.currentTimeMillis(),
    )
    viewModelScope.launch {
      preferences.saveCustomStickerPack(currentUserId, normalized)
      preferences.setStickerPackInstalled(currentUserId, normalized.id, true)
      _statusBanner.value = "Стикерпак «$cleanTitle» импортирован"
      scheduleStickerAutoBackup()
    }
  }

  fun toggleFavoriteCustomSticker(item: CustomStickerItem) {
    if (item.id.isBlank()) return
    viewModelScope.launch {
      val added = preferences.toggleFavoriteCustomSticker(currentUserId, item)
      _statusBanner.value = if (added) {
        "Стикер «${item.label}» добавлен в избранное"
      } else {
        "Стикер убран из избранного"
      }
      scheduleStickerAutoBackup()
    }
  }

  fun syncFavoriteCustomStickersFromJson(rawJson: String) {
    val parsed = decodePortableFavoriteStickersJson(rawJson)
    viewModelScope.launch(Dispatchers.IO) {
      preferences.replaceFavoriteCustomStickers(currentUserId, parsed)
      scheduleStickerAutoBackup()
    }
  }

  fun refreshMarketStickerPacks() {
    _marketRefreshTick.value += 1
  }

  fun downloadMarketStickerPack(pack: PublicStickerPack) {
    val decoded = pack.decodeCustomPack()
    if (decoded == null) {
      _statusBanner.value = "Не удалось распаковать стикерпак «${pack.title}»"
      return
    }
    viewModelScope.launch {
      preferences.saveCustomStickerPack(currentUserId, decoded)
      preferences.setStickerPackInstalled(currentUserId, decoded.id, true)
      if (pack.tags.isNotEmpty()) {
        StickerPackTagStore.saveTagsForPack(appContext, decoded.id, pack.tags)
      }
      _statusBanner.value = "Набор «${pack.title}» установлен из Маркета"
      scheduleStickerAutoBackup()
      stickerMarketRepository.recordDownload(pack.id)
    }
  }

  fun toggleLikeMarketStickerPack(pack: PublicStickerPack) {
    val currentlyLiked = currentUserId in pack.likedBy
    viewModelScope.launch {
      stickerMarketRepository.toggleLike(pack.id, currentlyLiked).onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось обновить отметку"
      }
    }
  }

  fun publishStickerPackToMarket(
    pack: CustomStickerPack,
    description: String,
    tags: List<String>,
  ) {
    if (_isPublishingMarketPack.value) return
    viewModelScope.launch {
      _isPublishingMarketPack.value = true
      val res = stickerMarketRepository.publishPack(
        pack = pack,
        description = description,
        tags = tags,
        authorProfile = myProfile.value,
      )
      _isPublishingMarketPack.value = false
      res.onSuccess {
        _statusBanner.value = "Набор «${pack.title}» опубликован в Маркете"
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось опубликовать набор"
      }
    }
  }

  fun deleteMarketStickerPack(pack: PublicStickerPack) {
    viewModelScope.launch {
      stickerMarketRepository.deletePack(pack.id)
        .onSuccess {
          _statusBanner.value = "Набор «${pack.title}» удалён из Маркета"
        }
        .onFailure { err ->
          _statusBanner.value = err.localizedMessage ?: "Не удалось удалить набор"
        }
    }
  }

  fun saveQuickLottieToMyPack(item: CustomStickerItem) {
    if (item.inlineBase64.length > MAX_CHAT_LOTTIE_INLINE_BASE64_LENGTH) {
      _statusBanner.value = "Анимация слишком большая для сохранения в чат-пак (макс. ~370 КБ JSON)"
      return
    }
    viewModelScope.launch {
      val packId = "custom_lottie_quick"
      val existing = customStickerPacks.value.firstOrNull { it.id == packId }
      if (existing == null) {
        val pack = CustomStickerPack(
          id = packId,
          title = "Мои Lottie",
          badgeEmoji = "✨",
          stickers = listOf(item),
          createdAtMs = System.currentTimeMillis(),
          category = "Анимация",
        )
        preferences.saveCustomStickerPack(currentUserId, pack)
      } else if (existing.stickers.none { it.id == item.id || it.inlineBase64 == item.inlineBase64 }) {
        preferences.addStickerToCustomPack(currentUserId, packId, item)
      }
      preferences.setStickerPackInstalled(currentUserId, packId, true)
      _statusBanner.value = "Lottie «${item.label}» сохранён в «Мои Lottie»"
      scheduleStickerAutoBackup()
    }
  }

  fun sendCustomSticker(item: CustomStickerItem) {
    val chat = selectedChat.value ?: return
    if (item.inlineBase64.length > MAX_CHAT_LOTTIE_INLINE_BASE64_LENGTH) {
      _statusBanner.value = "Стикер слишком большой для отправки в чат (макс. ~370 КБ JSON)"
      return
    }
    clearTypingNow()
    val encrypt = settings.value.encryptMessagesEnabled
    viewModelScope.launch {
      val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
      val key = resolveChatKeyForMutation(chat, dirList)
      val hasPhoto = item.imageUrl.isNotBlank() || item.inlineBase64.isNotBlank()
      val token = if (hasPhoto) {
        item.id.take(64)
      } else {
        NovaStickerCatalog.encodeCustomEmojiToken(item.emoji, item.startHex, item.endHex)
      }
      val res = repository.sendEncryptedMessage(
        chatRoom = chat,
        plaintext = item.label.ifBlank { item.emoji },
        myProfile = myProfile.value,
        messageType = MessageType.STICKER,
        stickerId = token,
        stickerMediaUrl = item.imageUrl.ifBlank { null },
        stickerInlineBase64 = item.inlineBase64.ifBlank { null },
        sharedKeyBytes = key,
        encrypt = encrypt,
      )
      if (res.isFailure) {
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Не удалось отправить стикер"
      } else {
        playMessageSentSoundIfEnabled()
      }
    }
  }

  fun shareStickerPackToChat(targetRoom: ChatRoom, payload: SharedStickerPackPayload) {
    val encrypt = settings.value.encryptMessagesEnabled
    viewModelScope.launch {
      val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
      val key = resolveChatKeyForMutation(targetRoom, dirList)
      val token: String
      val plaintext: String
      when (payload.kind) {
        SharedStickerPackKind.CATALOG -> {
          val catItem = NovaStickerCatalog.findCatalogPackById(payload.packId)
            ?: StickerPackCatalogItem(
              id = payload.packId,
              titleRu = payload.title,
              descriptionRu = payload.description,
              badgeEmoji = payload.badgeEmoji,
            )
          token = NovaStickerPackShareCodec.buildCatalogToken(payload.packId)
          plaintext = NovaStickerPackShareCodec.encodeCatalogPlaintext(catItem)
        }
        SharedStickerPackKind.CUSTOM -> {
          val pack = customStickerPacks.value.firstOrNull { it.id == payload.packId }
            ?: CustomStickerPack(
              id = payload.packId,
              title = payload.title,
              badgeEmoji = payload.badgeEmoji,
              stickers = payload.customStickers,
            )
          token = NovaStickerPackShareCodec.buildCustomToken(payload.packId)
          plaintext = NovaStickerPackShareCodec.encodeCustomPlaintext(pack)
        }
        SharedStickerPackKind.CLOUD -> {
          val cloudPack = (storageStickerPacks.value as? UiState.Success)?.data
            ?.firstOrNull { it.id == payload.packId }
            ?: StorageStickerPack(
              id = payload.packId,
              title = payload.title,
              badgeEmoji = payload.badgeEmoji,
              description = payload.description,
              stickers = payload.remoteStickers,
            )
          token = NovaStickerPackShareCodec.buildCloudToken(payload.packId)
          plaintext = NovaStickerPackShareCodec.encodeCloudPlaintext(cloudPack)
        }
      }
      val res = repository.sendEncryptedMessage(
        chatRoom = targetRoom,
        plaintext = plaintext,
        myProfile = myProfile.value,
        messageType = MessageType.STICKER,
        stickerId = token,
        sharedKeyBytes = key,
        encrypt = encrypt,
      )
      if (res.isFailure) {
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Не удалось поделиться стикерпаком"
      } else {
        playMessageSentSoundIfEnabled()
        _statusBanner.value = "Стикерпак «${payload.title}» отправлен в чат «${targetRoom.title}»"
      }
    }
  }

  fun installSharedStickerPack(payload: SharedStickerPackPayload) {
    viewModelScope.launch {
      when (payload.kind) {
        SharedStickerPackKind.CATALOG -> {
          preferences.setStickerPackInstalled(currentUserId, payload.packId, true)
          _statusBanner.value = "Анимированный набор «${payload.title}» установлен"
        }
        SharedStickerPackKind.CLOUD -> {
          preferences.setStoragePackInstalled(currentUserId, payload.packId, true)
          refreshStorageStickerPacks(forceRefresh = false)
          _statusBanner.value = "Облачный набор «${payload.title}» добавлен"
        }
        SharedStickerPackKind.CUSTOM -> {
          val existing = customStickerPacks.value.any { it.id == payload.packId }
          if (!existing && payload.customStickers.isNotEmpty()) {
            preferences.saveCustomStickerPack(
              currentUserId,
              CustomStickerPack(
                id = payload.packId.ifBlank { "shared_${System.currentTimeMillis()}" },
                title = payload.title.take(40),
                badgeEmoji = payload.badgeEmoji.ifBlank { "✨" }.take(8),
                stickers = payload.customStickers.take(32),
                createdAtMs = System.currentTimeMillis(),
              ),
            )
          }
          preferences.setStickerPackInstalled(currentUserId, payload.packId, true)
          _statusBanner.value = "Стикерпак «${payload.title}» добавлен в ваши наборы"
        }
      }
    }
  }

  fun sendGifPreset(preset: NovaGifPreset) {
    clearTypingNow()
    viewModelScope.launch {
      val gifFile = withContext(NovaPerformanceOptimizer.mediaDispatcher) {
        preferences.recordRecentGif(currentUserId, preset.id)
        NovaGifCatalog.ensureGifFile(appContext, preset)
      }
      sendMediaAttachment(
        uri = Uri.fromFile(gifFile),
        kind = MessageType.IMAGE,
        caption = "${preset.emoji} ${preset.titleRu}",
      )
    }
  }

  fun startVoiceRecording() {
    voicePlayer.stopPlayback()
    val started = voiceRecorder.startRecording()
    if (!started) {
      _statusBanner.value = voiceRecorder.state.value.error ?: "Не удалось запустить запись с микрофона"
    }
  }

  fun cancelVoiceRecording() {
    voiceRecorder.cancelRecording()
  }

  fun stopAndSendVoiceRecording() {
    val chat = selectedChat.value ?: run {
      voiceRecorder.cancelRecording()
      return
    }
    val clip = voiceRecorder.stopAndConsume() ?: return
    clearTypingNow()
    val encrypt = settings.value.encryptMessagesEnabled
    viewModelScope.launch {
      _isSendingVoice.value = true
      val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
      val key = resolveChatKey(chat, settings.value, dirList)
      val res = repository.sendEncryptedVoiceMessage(
        chatRoom = chat,
        audioBytes = clip.audioBytes,
        durationMs = clip.durationMs,
        waveform = clip.waveform,
        myProfile = myProfile.value,
        selfDestructSec = currentSelfDestructSecFor(chat),
        sharedKeyBytes = key,
        encrypt = encrypt,
      )
      _isSendingVoice.value = false
      if (res.isFailure) {
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Не удалось отправить голосовое сообщение"
      } else {
        playMessageSentSoundIfEnabled()
      }
    }
  }

  fun toggleVoicePlayback(message: DecryptedMessage) {
    val chat = selectedChat.value ?: return
    val currentPlayback = voicePlaybackState.value
    if (currentPlayback.activeMessageId == message.raw.id && !currentPlayback.isLoading) {
      voicePlayer.togglePauseResume()
      return
    }
    viewModelScope.launch {
      voicePlayer.setLoading(message.raw.id)
      val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
      val key = resolveChatKey(chat, settings.value, dirList)
      val res = repository.fetchAndDecryptVoiceAudio(
        chatRoom = chat,
        message = message.raw,
        sharedKeyBytes = key,
      )
      res.onSuccess { audioBytes ->
        voicePlayer.playDecryptedBytes(
          messageId = message.raw.id,
          audioBytes = audioBytes,
          fallbackDurationMs = message.raw.mediaDurationMs,
        )
      }.onFailure { err ->
        voicePlayer.stopPlayback(keepSpeed = true)
        _statusBanner.value = err.localizedMessage ?: "Не удалось расшифровать голосовое сообщение"
      }
    }
  }

  fun seekVoicePlayback(message: DecryptedMessage, fraction: Float) {
    val currentPlayback = voicePlaybackState.value
    if (currentPlayback.activeMessageId == message.raw.id && !currentPlayback.isLoading) {
      voicePlayer.seekToFraction(fraction)
    } else {
      toggleVoicePlayback(message)
    }
  }

  fun cycleVoicePlaybackSpeed() {
    voicePlayer.cyclePlaybackSpeed()
  }

  fun setVoicePlaybackSpeed(speed: Float) {
    voicePlayer.setPlaybackSpeed(speed)
  }

  fun sendMediaAttachment(uri: Uri, kind: MessageType, caption: String = "") {
    val chat = selectedChat.value ?: return
    clearTypingNow()
    val encryptCaption = settings.value.encryptMessagesEnabled
    viewModelScope.launch {
      _isSendingMedia.value = true
      val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
      val key = resolveChatKey(chat, settings.value, dirList)
      val res = repository.sendEncryptedMediaMessage(
        chatRoom = chat,
        uri = uri,
        kind = kind,
        caption = caption,
        myProfile = myProfile.value,
        selfDestructSec = currentSelfDestructSecFor(chat),
        sharedKeyBytes = key,
        encrypt = encryptCaption,
      )
      _isSendingMedia.value = false
      if (res.isFailure) {
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Не удалось отправить вложение"
      } else {
        playMessageSentSoundIfEnabled()
        _statusBanner.value = when (kind) {
          MessageType.IMAGE -> "Фото зашифровано (AES-256-GCM) и отправлено"
          MessageType.VIDEO -> "Видео зашифровано (AES-256-GCM) и отправлено"
          MessageType.VIDEO_NOTE -> "Видеокружок зашифрован (AES-256-GCM) и отправлен"
          else -> "Файл зашифрован (AES-256-GCM) и отправлено".replace("отправлено", "отправлен")
        }
      }
      cleanUpTempCameraFileIfOwned(uri)
    }
  }

  private fun cleanUpTempCameraFileIfOwned(uri: Uri) {
    runCatching {
      val captureDir = File(appContext.cacheDir, "camera_capture").canonicalFile
      val candidate = when (uri.scheme) {
        "file" -> uri.path?.let { File(it) }
        "content" -> {
          val seg = uri.lastPathSegment
          if (!seg.isNullOrBlank() && uri.authority == "${appContext.packageName}.fileprovider") {
            File(captureDir, seg)
          } else {
            null
          }
        }
        else -> null
      }
      if (candidate != null && candidate.canonicalPath.startsWith(captureDir.canonicalPath) && candidate.exists()) {
        candidate.delete()
      }
    }
  }

  fun sendVideoNoteFile(videoFile: File, durationMs: Long) {
    val chat = selectedChat.value ?: return
    clearTypingNow()
    val encryptCaption = settings.value.encryptMessagesEnabled
    viewModelScope.launch {
      _isSendingMedia.value = true
      val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
      val key = resolveChatKey(chat, settings.value, dirList)
      val res = repository.sendEncryptedVideoNoteFile(
        chatRoom = chat,
        videoFile = videoFile,
        durationMs = durationMs,
        myProfile = myProfile.value,
        selfDestructSec = currentSelfDestructSecFor(chat),
        sharedKeyBytes = key,
        encrypt = encryptCaption,
      )
      _isSendingMedia.value = false
      if (res.isFailure) {
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Не удалось отправить видеокружок"
      } else {
        playMessageSentSoundIfEnabled()
        _statusBanner.value = "Видеокружок зашифрован (AES-256-GCM) и отправлен"
      }
      runCatching { videoFile.delete() }
    }
  }

  fun transcribeVoiceMessage(message: DecryptedMessage) {
    transcribeVoiceMessageWithLanguage(
      message = message,
      targetLanguage = settings.value.voiceTranscriptionLanguage,
    )
  }

  fun transcribeVoiceMessageWithLanguage(
    message: DecryptedMessage,
    targetLanguage: NovaAppLanguage = settings.value.voiceTranscriptionLanguage,
  ) {
    val chat = selectedChat.value ?: return
    val msgId = message.raw.id
    if (msgId.isBlank() || msgId in _transcribingVoiceIds.value) return
    viewModelScope.launch {
      _transcribingVoiceIds.value = _transcribingVoiceIds.value + msgId
      val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
      val key = resolveChatKey(chat, settings.value, dirList)
      val audioRes = repository.fetchAndDecryptVoiceAudio(
        chatRoom = chat,
        message = message.raw,
        sharedKeyBytes = key,
      )
      audioRes.onSuccess { audioBytes ->
        val aiRes = withContext(Dispatchers.IO) {
          NovaLanguageAiService.transcribeVoiceAudio(
            audioBytes = audioBytes,
            targetLanguage = targetLanguage,
            rawMimeType = message.raw.mediaMimeType,
          )
        }
        aiRes.onSuccess { result ->
          _voiceTranscripts.value = _voiceTranscripts.value + (msgId to result.text)
          _voiceTranscriptEntries.value = _voiceTranscriptEntries.value + (
            msgId to VoiceTranscriptEntry(
              messageId = msgId,
              text = result.text,
              targetLanguage = targetLanguage,
              detectedLanguage = result.detectedLanguage,
              isError = false,
            )
          )
        }.onFailure { err ->
          val errText = err.localizedMessage ?: "Не удалось расшифровать голос"
          _voiceTranscripts.value = _voiceTranscripts.value + (msgId to errText)
          _voiceTranscriptEntries.value = _voiceTranscriptEntries.value + (
            msgId to VoiceTranscriptEntry(
              messageId = msgId,
              text = errText,
              targetLanguage = targetLanguage,
              detectedLanguage = null,
              isError = true,
            )
          )
          _statusBanner.value = errText
        }
      }.onFailure { err ->
        val errText = err.localizedMessage ?: "Не удалось загрузить аудио для расшифровки"
        _statusBanner.value = errText
      }
      _transcribingVoiceIds.value = _transcribingVoiceIds.value - msgId
    }
  }

  fun translateIncomingMessage(
    message: DecryptedMessage,
    targetLanguage: NovaAppLanguage = settings.value.translationLanguage,
  ) {
    val msgId = message.raw.id
    val cleanSource = message.text.trim()
    if (msgId.isBlank() || cleanSource.isBlank() || msgId in _translatingMessageIds.value) return
    val existing = _translatedMessages.value[msgId]
    if (existing != null && !existing.isError && existing.targetLanguage == targetLanguage) {
      _translatedMessages.value = _translatedMessages.value + (msgId to existing.copy(isExpanded = true))
      return
    }
    viewModelScope.launch {
      _translatingMessageIds.value = _translatingMessageIds.value + msgId
      val res = withContext(Dispatchers.IO) {
        NovaLanguageAiService.translateMessage(
          sourceText = cleanSource,
          targetLanguage = targetLanguage,
        )
      }
      res.onSuccess { translated ->
        _translatedMessages.value = _translatedMessages.value + (
          msgId to MessageTranslationEntry(
            messageId = msgId,
            targetLanguage = targetLanguage,
            translatedText = translated,
            isExpanded = true,
            isError = false,
          )
        )
      }.onFailure { err ->
        val errText = err.localizedMessage ?: "Не удалось перевести сообщение"
        _translatedMessages.value = _translatedMessages.value + (
          msgId to MessageTranslationEntry(
            messageId = msgId,
            targetLanguage = targetLanguage,
            translatedText = errText,
            isExpanded = true,
            isError = true,
          )
        )
        _statusBanner.value = errText
      }
      _translatingMessageIds.value = _translatingMessageIds.value - msgId
    }
  }

  fun toggleMessageTranslationExpanded(messageId: String) {
    val existing = _translatedMessages.value[messageId] ?: return
    _translatedMessages.value = _translatedMessages.value + (
      messageId to existing.copy(isExpanded = !existing.isExpanded)
    )
  }

  private fun autoTranslateIncomingBatchIfEnabled(list: List<DecryptedMessage>) {
    val currentSettings = settings.value
    if (!currentSettings.autoTranslateIncomingMessages) return
    val targetLang = currentSettings.translationLanguage
    val candidates = list
      .asReversed()
      .asSequence()
      .filter { item ->
        val raw = item.raw
        raw.id.isNotBlank() &&
          raw.senderId != currentUserId &&
          MessageType.fromRaw(raw.messageType) == MessageType.TEXT &&
          item.text.isNotBlank() &&
          raw.id !in _translatingMessageIds.value
      }
      .take(4)
      .toList()
    for (candidate in candidates) {
      val dedupeKey = "${candidate.raw.id}:${targetLang.code}"
      if (autoTranslatedMessageKeys.add(dedupeKey)) {
        translateIncomingMessage(candidate, targetLang)
      }
    }
  }

  fun downloadMediaMessage(message: DecryptedMessage) {
    val chat = selectedChat.value ?: return
    viewModelScope.launch {
      val key = E2eeCryptoManager.deriveSharedRoomKey(chat.id)
      val fileRes = repository.fetchAndDecryptMediaToFile(
        chatRoom = chat,
        message = message.raw,
        sharedKeyBytes = key,
      )
      fileRes.onSuccess { file ->
        val saveRes = repository.saveDecryptedFileToDownloads(
          sourceFile = file,
          displayName = message.raw.mediaFileName.ifBlank { file.name },
          mimeType = message.raw.mediaMimeType,
        )
        saveRes.onSuccess { savedPath ->
          _statusBanner.value = "Сохранено в $savedPath"
        }.onFailure { err ->
          _statusBanner.value = err.localizedMessage ?: "Не удалось сохранить файл"
        }
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось скачать файл"
      }
    }
  }

  // ==================== Chat Delete, Group/Channel Leave, Member Removal, Calls & Statuses ====================

  fun leaveGroup(chatRoom: ChatRoom, onLeft: () -> Unit = {}) = leaveChatOrChannel(chatRoom, onLeft)

  fun leaveChatOrChannel(chatRoom: ChatRoom, onLeft: () -> Unit = {}) {
    viewModelScope.launch {
      val res = repository.leaveChatOrChannel(chatRoom, myProfile.value)
      res.onSuccess {
        updateChatDraft(chatRoom.id, "")
        if (_selectedChatRaw.value?.id == chatRoom.id) {
          _selectedChatRaw.value = null
        }
        _statusBanner.value = when (chatRoom.parsedType) {
          ChatType.CHANNEL -> "Вы вышли из канала «${chatRoom.title}»"
          ChatType.GROUP -> "Вы вышли из группы «${chatRoom.title}»"
          else -> "Вы вышли из чата"
        }
        onLeft()
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось выйти"
      }
    }
  }

  fun deleteChatRoom(chatRoom: ChatRoom, onDeleted: () -> Unit = {}) {
    viewModelScope.launch {
      val res = repository.deleteChatRoom(chatRoom)
      res.onSuccess {
        updateChatDraft(chatRoom.id, "")
        if (_selectedChatRaw.value?.id == chatRoom.id) {
          _selectedChatRaw.value = null
        }
        _statusBanner.value = when (chatRoom.parsedType) {
          ChatType.CHANNEL -> "Канал «${chatRoom.title}» удалён"
          ChatType.GROUP -> "Группа «${chatRoom.title}» удалена"
          else -> "Чат удалён"
        }
        onDeleted()
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось удалить чат"
      }
    }
  }

  fun removeGroupMember(chatRoom: ChatRoom, memberUid: String) {
    viewModelScope.launch {
      val res = repository.removeMemberFromGroup(chatRoom, memberUid)
      res.onSuccess { updatedRoom ->
        if (_selectedChatRaw.value?.id == updatedRoom.id) {
          _selectedChatRaw.value = updatedRoom
        }
        _statusBanner.value = "Участник удалён из группы"
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось удалить участника"
      }
    }
  }

  fun saveLocalIdCredentials(login: String, password: String) {
    val profile = myProfile.value
    viewModelScope.launch {
      runCatching {
        val isLocal = isLocalOnlyAccount()
        val currentAcc = preferences.getDeviceAccounts().firstOrNull { it.uid == currentUserId }
        val email = if (isLocal) "" else Firebase.auth.currentUser?.email.orEmpty().ifBlank { currentAcc?.googleEmail.orEmpty() }
        val cleanLogin = login.trim().take(48)
        preferences.saveAccountCredentials(
          uid = currentUserId,
          login = cleanLogin,
          password = password,
          novaId = profile?.novaId?.ifBlank { null } ?: currentAcc?.novaId?.ifBlank { null } ?: NovaMessengerRepository.computeNovaId(currentUserId),
          displayName = profile?.displayName?.ifBlank { null } ?: currentAcc?.displayName?.ifBlank { null } ?: cleanLogin,
          googleEmail = email,
          googleEmailBound = if (isLocal) false else (currentAcc?.googleEmailBound ?: email.isNotBlank()),
        )
      }.onSuccess {
        _statusBanner.value = "Логин и пароль для входа по ID сохранены"
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Проверьте логин и пароль"
      }
    }
  }

  fun bindGoogleEmail(email: String) {
    val cleanEmail = email.trim()
    if (cleanEmail.isBlank()) {
      _statusBanner.value = "Не удалось получить Google почту"
      return
    }
    viewModelScope.launch {
      preferences.bindGoogleEmailForAccount(currentUserId, cleanEmail)
      _statusBanner.value = "Google почта $cleanEmail привязана к аккаунту"
    }
  }

  fun removeDeviceAccount(uid: String) {
    viewModelScope.launch {
      preferences.removeDeviceAccount(uid)
      _statusBanner.value = "Аккаунт убран из списка устройства"
    }
  }

  fun updateCustomStatus(customStatus: String) {
    viewModelScope.launch {
      if (isLocalOnlyAccount()) {
        NovaLocalOfflineStore.updateProfile(appContext, currentUserId, customStatus = customStatus.trim())
        _statusBanner.value = if (customStatus.isBlank()) "Статус очищен" else "Статус обновлён"
        return@launch
      }
      val res = repository.updateCustomStatus(customStatus)
      _statusBanner.value =
        if (res.isSuccess) {
          if (customStatus.isBlank()) "Статус очищен" else "Статус обновлён"
        } else {
          res.exceptionOrNull()?.localizedMessage ?: "Не удалось обновить статус"
        }
    }
  }

  fun publishStatusStory(
    text: String,
    emoji: String,
    backgroundId: String,
    imageUri: Uri?,
    alsoSetProfileSubtitle: Boolean = true,
  ) {
    if (isLocalOnlyAccount()) {
      _statusBanner.value = "Привяжите Google почту в Профиле или Настройках для публикации 24ч историй"
      return
    }
    viewModelScope.launch {
      val res = repository.publishStatusStory(text, emoji, backgroundId, imageUri, myProfile.value)
      if (res.isSuccess) {
        if (alsoSetProfileSubtitle && text.isNotBlank()) {
          repository.updateCustomStatus("$emoji ${text.trim()}".take(64))
        }
        _statusBanner.value = "Статус опубликован на 24 часа"
      } else {
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Не удалось опубликовать статус"
      }
    }
  }

  fun markStatusViewed(story: UserStatusStory) {
    if (isLocalOnlyAccount()) return
    viewModelScope.launch {
      repository.markStatusViewed(story)
    }
  }

  fun deleteStatusStory(storyId: String) {
    if (isLocalOnlyAccount()) return
    viewModelScope.launch {
      val res = repository.deleteStatusStory(storyId)
      if (res.isSuccess) {
        _statusBanner.value = "Статус удалён"
      }
    }
  }

  fun replyToStatusStory(story: UserStatusStory, replyText: String) {
    val clean = replyText.trim()
    if (clean.isEmpty()) return
    if (isLocalOnlyAccount()) {
      _statusBanner.value = "Привяжите Google почту для ответов на истории"
      return
    }
    if (story.authorUid.isBlank() || story.authorUid == currentUserId) return
    viewModelScope.launch {
      val peer = resolvedPeerMap.value[story.authorUid] ?: DirectoryProfile(
        userId = story.authorUid,
        novaId = story.authorNovaId,
        displayName = story.authorName.ifBlank { "Контакт" },
        avatarUrl = story.authorAvatarUrl,
        avatarPreset = story.authorAvatarPreset,
      )
      val roomRes = repository.openOrCreateDirectChat(peer, myProfile.value)
      val room = roomRes.getOrNull()
      if (room == null) {
        _statusBanner.value = roomRes.exceptionOrNull()?.localizedMessage ?: "Не удалось открыть чат для ответа"
        return@launch
      }
      val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
      val key = resolveChatKeyForMutation(room, dirList)
      val storySnippet = story.text.trim().ifBlank { "Фото-история" }.take(36)
      val fullMessage = "↪️ Ответ на историю («$storySnippet»): $clean"
      val sendRes = repository.sendEncryptedMessage(
        chatRoom = room,
        plaintext = fullMessage,
        myProfile = myProfile.value,
        selfDestructSec = currentSelfDestructSecFor(room),
        sharedKeyBytes = key,
        encrypt = settings.value.encryptMessagesEnabled,
      )
      if (sendRes.isSuccess) {
        playMessageSentSoundIfEnabled()
        _statusBanner.value = "Ответ на историю отправлен"
      } else {
        _statusBanner.value = sendRes.exceptionOrNull()?.localizedMessage ?: "Не удалось отправить ответ"
      }
    }
  }

  private fun resolveRoomTitleForMusic(room: ChatRoom): String {
    if (room.parsedType == ChatType.DIRECT) {
      val peerUid = room.memberUids.firstOrNull { it != currentUserId }
      val peerName = peerUid?.let { resolvedPeerMap.value[it]?.displayName }?.takeIf { it.isNotBlank() }
      if (peerName != null) return peerName
    }
    return room.title.ifBlank { "Чат" }
  }

  private fun observeChatAudioAttachments() {
    viewModelScope.launch {
      messages.collect { state ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        if (list.isEmpty()) return@collect
        val chatList = (chats.value as? UiState.Success)?.data.orEmpty()
        val roomTitles: Map<String, String> = chatList.associate { it.id to resolveRoomTitleForMusic(it) }
        val additions = buildChatAudioEntriesFromMessages(
          rawMessages = list.map { it.raw },
          roomTitles = roomTitles,
        )
        if (additions.isNotEmpty()) {
          _observedChatAudioEntries.value = _observedChatAudioEntries.value + additions
        }
        autoTranslateIncomingBatchIfEnabled(list)
      }
    }
    viewModelScope.launch(Dispatchers.IO) {
      chats.collect { state ->
        val cfg = perfConfig.value
        if (!settings.value.showMusicPlayerFeature || cfg.isUltraLowEnd) return@collect
        val rooms = (state as? UiState.Success)?.data.orEmpty()
        if (rooms.isEmpty()) return@collect
        val roomCap = cfg.maxChatSearchCacheRooms.coerceIn(3, 18)
        val roomTitles: Map<String, String> = rooms.take(roomCap).associate { it.id to resolveRoomTitleForMusic(it) }
        val collected = LinkedHashMap<String, Pair<NovaMusicTrack, ChatMessage>>()
        for (room in rooms.take(roomCap)) {
          val localMsgs = repository.fetchMessagesForSearch(
            chatRoom = room,
            uid = currentUserId,
            preferLocalOnly = true,
          )
          collected.putAll(buildChatAudioEntriesFromMessages(localMsgs, roomTitles))
        }
        if (collected.isNotEmpty()) {
          _observedChatAudioEntries.value = _observedChatAudioEntries.value + collected
        }
      }
    }
  }

  private fun buildChatAudioEntriesFromMessages(
    rawMessages: List<ChatMessage>,
    roomTitles: Map<String, String>,
  ): Map<String, Pair<NovaMusicTrack, ChatMessage>> {
    val result = LinkedHashMap<String, Pair<NovaMusicTrack, ChatMessage>>()
    for (raw in rawMessages) {
      if (MessageType.fromRaw(raw.messageType) != MessageType.FILE) continue
      if (!AudioAttachmentHelper.isAudioAttachment(raw.mediaMimeType, raw.mediaFileName)) continue
      val trackId = "chat_${raw.id}"
      val (parsedTitle, parsedArtist) = AudioAttachmentHelper.parseTitleAndArtist(raw.mediaFileName)
      val fallbackArtist = raw.senderName.ifBlank { roomTitles[raw.chatId].orEmpty().ifBlank { "Аудио из чата" } }
      val resolvedArtist = if (parsedArtist == "Аудио из чата") fallbackArtist else parsedArtist
      val track = NovaMusicTrack(
        id = trackId,
        title = parsedTitle,
        artist = resolvedArtist,
        durationMs = raw.mediaDurationMs.coerceAtLeast(0L),
        source = MusicTrackSource.CHAT_AUDIO,
        messageId = raw.id,
        chatId = raw.chatId,
        mimeType = raw.mediaMimeType.ifBlank { "audio/*" },
        addedAtMillis = raw.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
      )
      result[trackId] = track to raw
    }
    return result
  }

  fun importMusicUris(uris: List<Uri>) {
    if (uris.isEmpty()) return
    viewModelScope.launch(Dispatchers.IO) {
      val imported = mutableListOf<NovaMusicTrack>()
      for (uri in uris) {
        preferences.importAudioTrackFromUri(currentUserId, uri)?.let { track ->
          imported.add(track)
        }
      }
      if (imported.isEmpty()) {
        _statusBanner.value = "Не удалось импортировать выбранные аудиофайлы"
        return@launch
      }
      _statusBanner.value = if (imported.size == 1) {
        "Трек добавлен: ${imported.first().title}"
      } else {
        "Добавлено треков: ${imported.size}"
      }
      if (musicPlayer.state.value.activeTrack == null) {
        val fullQueue = (imported + importedMusicTracks.value).distinctBy { it.id }
        playMusicTrack(imported.first(), fullQueue)
      }
    }
  }

  fun playChatAudioMessage(message: DecryptedMessage) {
    val raw = message.raw
    val trackId = "chat_${raw.id}"
    val rooms = (chats.value as? UiState.Success)?.data.orEmpty()
    val room = rooms.firstOrNull { it.id == raw.chatId } ?: selectedChat.value
    val fallbackArtist = raw.senderName.ifBlank {
      room?.let { resolveRoomTitleForMusic(it) }.orEmpty().ifBlank { "Аудио из чата" }
    }
    val (title, parsedArtist) = AudioAttachmentHelper.parseTitleAndArtist(raw.mediaFileName)
    val resolvedArtist = if (parsedArtist == "Аудио из чата") fallbackArtist else parsedArtist
    val track = NovaMusicTrack(
      id = trackId,
      title = title,
      artist = resolvedArtist,
      durationMs = raw.mediaDurationMs.coerceAtLeast(0L),
      source = MusicTrackSource.CHAT_AUDIO,
      messageId = raw.id,
      chatId = raw.chatId.ifBlank { room?.id.orEmpty() },
      mimeType = raw.mediaMimeType.ifBlank { "audio/*" },
      addedAtMillis = raw.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
    _observedChatAudioEntries.value = _observedChatAudioEntries.value + (trackId to (track to raw))
    val queue = (listOf(track) + chatAudioTracks.value).distinctBy { it.id }
    playMusicTrack(track, queue)
  }

  fun playMusicTrack(track: NovaMusicTrack, queue: List<NovaMusicTrack> = musicPlayer.state.value.queue) {
    playMusicTrackInternal(track, queue = queue, fromAutoNext = false)
  }

  private fun playMusicTrackInternal(
    track: NovaMusicTrack,
    queue: List<NovaMusicTrack> = musicPlayer.state.value.queue,
    fromAutoNext: Boolean = false,
  ) {
    val active = musicPlayer.state.value
    if (!fromAutoNext && active.activeTrack?.id == track.id && !active.isLoading && active.errorMessage == null) {
      musicPlayer.togglePlayPause()
      return
    }
    val localFile = track.localFilePath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() && it.length() > 0L }
    if (localFile != null) {
      musicPlayer.playTrackFile(track, localFile, queue)
      return
    }
    if (track.source == MusicTrackSource.CHAT_AUDIO && track.messageId.isNotBlank()) {
      musicPlayer.setLoading(track, queue)
      viewModelScope.launch {
        val rooms = (chats.value as? UiState.Success)?.data.orEmpty()
        val room = rooms.firstOrNull { it.id == track.chatId } ?: selectedChat.value
        val rawMsg = _observedChatAudioEntries.value[track.id]?.second
          ?: (messages.value as? UiState.Success)?.data?.firstOrNull { it.raw.id == track.messageId }?.raw
        if (room == null || rawMsg == null) {
          musicPlayer.setError("Аудиофайл из чата недоступен в офлайн-кэше")
          return@launch
        }
        val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
        val key = resolveChatKey(room, settings.value, dirList)
        val res = repository.fetchAndDecryptMediaToFile(
          chatRoom = room,
          message = rawMsg,
          sharedKeyBytes = key,
        )
        res.onSuccess { decryptedFile ->
          musicPlayer.playTrackFile(track, decryptedFile, queue)
        }.onFailure { err ->
          musicPlayer.setError(err.localizedMessage ?: "Не удалось загрузить трек из чата")
        }
      }
      return
    }
    musicPlayer.setError("Файл трека не найден на устройстве")
  }

  fun toggleMusicPlayPause() {
    musicPlayer.togglePlayPause()
  }

  fun playNextMusicTrack() {
    musicPlayer.playNext()
  }

  fun playPreviousMusicTrack() {
    musicPlayer.playPrevious()
  }

  fun seekMusicFraction(fraction: Float) {
    musicPlayer.seekToFraction(fraction)
  }

  fun seekMusicByMs(deltaMs: Long) {
    musicPlayer.seekByMs(deltaMs)
  }

  fun cycleMusicPlaybackSpeed() {
    musicPlayer.cyclePlaybackSpeed()
  }

  fun toggleMusicShuffle() {
    musicPlayer.toggleShuffle()
  }

  fun cycleMusicRepeat() {
    musicPlayer.cycleRepeat()
  }

  fun stopMusicPlayer() {
    musicPlayer.stopAndClear()
  }

  fun setMusicEqPreset(preset: MusicEqPreset) {
    musicPlayer.setEqPreset(preset)
    _statusBanner.value = "Эквалайзер: ${preset.labelRu}"
  }

  fun setMusicCustomEqBand(bandIndex: Int, normalizedLevel: Float) {
    musicPlayer.setCustomEqBand(bandIndex, normalizedLevel)
  }

  fun setMusicCrossfadeSeconds(seconds: Int) {
    musicPlayer.setCrossfadeSeconds(seconds)
  }

  fun setMusicSleepTimerMinutes(minutes: Int?) {
    musicPlayer.setSleepTimerMinutes(minutes)
    _statusBanner.value = if (minutes == null || minutes <= 0) {
      "Таймер сна отключён"
    } else {
      "Таймер сна установлен на $minutes мин"
    }
  }

  fun toggleMusicStopAfterCurrentTrack() {
    musicPlayer.toggleStopAfterCurrentTrack()
  }

  fun shareMusicTrackToChat(track: NovaMusicTrack, targetChat: ChatRoom) {
    viewModelScope.launch {
      val durationLabel = if (track.durationMs > 0L) {
        VoicePlayerManager.formatDuration(track.durationMs)
      } else {
        ""
      }
      val shareText = buildString {
        append("🎵 ")
        append(track.title)
        if (track.artist.isNotBlank()) {
          append(" — ").append(track.artist)
        }
        if (durationLabel.isNotBlank()) {
          append(" (").append(durationLabel).append(')')
        }
      }
      val shouldEncrypt = settings.value.encryptMessagesEnabled && !targetChat.publicRoom
      val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
      val key = if (shouldEncrypt) resolveChatKey(targetChat, settings.value, dirList) else null
      val msgType = if (targetChat.parsedType == ChatType.CHANNEL) MessageType.POST else MessageType.TEXT
      val res = repository.sendEncryptedMessage(
        chatRoom = targetChat,
        plaintext = shareText,
        myProfile = myProfile.value,
        messageType = msgType,
        senderType = SenderType.USER,
        sharedKeyBytes = key,
        encrypt = shouldEncrypt && key != null,
      )
      if (res.isSuccess) {
        playMessageSentSoundIfEnabled()
        _statusBanner.value = "Трек «${track.title}» отправлен в чат"
      } else {
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Не удалось отправить трек"
      }
    }
  }

  fun toggleFavoriteMusicTrack(trackId: String) {
    viewModelScope.launch {
      preferences.toggleFavoriteMusicTrack(currentUserId, trackId)
    }
  }

  fun createMusicPlaylist(name: String, initialTrackIds: List<String> = emptyList()) {
    viewModelScope.launch {
      val created = preferences.createMusicPlaylist(currentUserId, name, initialTrackIds)
      if (created != null) {
        _statusBanner.value = "Плейлист «${created.name}» создан"
      }
    }
  }

  fun toggleTrackInMusicPlaylist(playlistId: String, trackId: String) {
    viewModelScope.launch {
      preferences.toggleTrackInPlaylist(currentUserId, playlistId, trackId)
    }
  }

  fun deleteMusicPlaylist(playlistId: String) {
    viewModelScope.launch {
      preferences.deleteMusicPlaylist(currentUserId, playlistId)
    }
  }

  fun removeImportedMusicTrack(trackId: String) {
    musicPlayer.removeFromQueue(trackId)
    viewModelScope.launch {
      preferences.removeImportedTrack(currentUserId, trackId)
    }
  }

  fun resolveMusicCoverArt(track: NovaMusicTrack): Bitmap? =
    musicPlayer.extractAlbumArt(track.id, track.localFilePath)

  fun startCallWith(peer: DirectoryProfile, @Suppress("UNUSED_PARAMETER") isVideo: Boolean = false) {
    if (isLocalOnlyAccount()) {
      _statusBanner.value = "Привяжите Google почту для звонков"
      return
    }
    viewModelScope.launch {
      val res = repository.startCall(
        peer = peer,
        myProfile = myProfile.value,
        callType = CallType.VOICE,
      )
      res.onSuccess { session ->
        appliedOfferCallId = session.id
        startCallSignalingObservers(session.id)
        webRtcCallManager.startCallerSession(
          callId = session.id,
          isVideo = false,
          onOfferReady = { sdpOffer ->
            viewModelScope.launch {
              repository.updateCallOffer(session.id, sdpOffer)
            }
          },
          onLocalIce = { mid, idx, cand ->
            viewModelScope.launch {
              repository.addCallIceCandidate(session.id, mid, idx, cand)
            }
          },
        )
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось начать звонок"
      }
    }
  }

  fun startOrJoinGroupCall(chatRoom: ChatRoom) {
    if (isLocalOnlyAccount()) {
      _statusBanner.value = "Привяжите Google почту для голосовых комнат"
      return
    }
    if (chatRoom.parsedType != ChatType.GROUP && chatRoom.parsedType != ChatType.CHANNEL) return
    val existing = activeGroupCallsByChatId.value[chatRoom.id]
    viewModelScope.launch {
      if (existing != null) {
        _isCallMinimized.value = false
        if (currentUserId in existing.resolvedActiveParticipantUids) {
          startCallSignalingObservers(existing.id)
          return@launch
        }
        val joinRes = repository.joinGroupCall(
          callSession = existing,
          myDisplayName = myProfile.value?.displayName ?: "Участник",
        )
        joinRes.onSuccess {
          startCallSignalingObservers(existing.id)
        }.onFailure { err ->
          _statusBanner.value = err.localizedMessage ?: "Не удалось присоединиться к эфиру"
        }
        return@launch
      }

      val res = repository.startGroupCall(
        chatRoom = chatRoom,
        myProfile = myProfile.value,
      )
      res.onSuccess { session ->
        _isCallMinimized.value = false
        startCallSignalingObservers(session.id)
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось запустить голосовую комнату"
      }
    }
  }

  fun invitePersonToGroupCall(
    callSession: NovaCallSession,
    user: DirectoryProfile,
  ) {
    if (!callSession.groupCall || user.userId.isBlank()) return
    if (user.userId in callSession.resolvedActiveParticipantUids) {
      _statusBanner.value = "${user.displayName.ifBlank { "Участник" }} уже в эфире"
      return
    }
    val room = (chats.value as? UiState.Success)?.data?.firstOrNull { it.id == callSession.chatId }
      ?: selectedChat.value?.takeIf { it.id == callSession.chatId }
    viewModelScope.launch {
      var targetRoom = room
      if (room != null && room.parsedType == ChatType.GROUP && user.userId !in room.memberUids) {
        val addRes = repository.addMembersToGroup(room, listOf(user.userId))
        addRes.onSuccess { updatedRoom ->
          targetRoom = updatedRoom
        }.onFailure { err ->
          _statusBanner.value = err.localizedMessage ?: "Не удалось добавить участника в группу"
          return@launch
        }
      }

      val callInviteRes = repository.inviteUserToGroupCall(callSession, user.userId)
      if (callInviteRes.isFailure) {
        _statusBanner.value = callInviteRes.exceptionOrNull()?.localizedMessage
          ?: "Не удалось пригласить в голосовой чат"
        return@launch
      }

      val safeName = user.displayName.ifBlank { user.username.ifBlank { "участник" } }
      val roomRef = targetRoom
      if (roomRef != null) {
        val shouldEncrypt = settings.value.encryptMessagesEnabled && !roomRef.publicRoom
        val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
        val key = if (shouldEncrypt) resolveChatKey(roomRef, settings.value, dirList) else null
        val kindLabel = if (roomRef.parsedType == ChatType.CHANNEL) "аудиоэфиру" else "голосовому чату"
        repository.sendEncryptedMessage(
          chatRoom = roomRef,
          plaintext = "📞 $safeName, присоединяйтесь к $kindLabel в «${roomRef.title.ifBlank { "чате" }}»!",
          myProfile = myProfile.value,
          messageType = MessageType.TEXT,
          senderType = SenderType.USER,
          sharedKeyBytes = key,
          encrypt = shouldEncrypt && key != null,
        )
      }
      _statusBanner.value = "Приглашение отправлено: $safeName"
    }
  }

  fun forceEndGroupCallForAll(callSession: NovaCallSession) {
    if (!callSession.groupCall) {
      endOrDeclineCall(callSession)
      return
    }
    NovaNotifications.cancelCallNotification(appContext, callSession.id)
    NovaCallForegroundService.stop(appContext)
    val duration = _callElapsedSec.value
    stopCallTimerAndAudio()
    viewModelScope.launch {
      repository.leaveOrEndGroupCall(
        callSession = callSession,
        durationSec = duration,
        forceEndAll = true,
      )
    }
  }

  fun notifyGroupCallInvite(callSession: NovaCallSession) {
    if (!callSession.groupCall || callSession.chatId.isBlank()) return
    val room = (chats.value as? UiState.Success)?.data?.firstOrNull { it.id == callSession.chatId }
      ?: selectedChat.value?.takeIf { it.id == callSession.chatId }
      ?: return
    val isChannel = room.parsedType == ChatType.CHANNEL
    viewModelScope.launch {
      val shouldEncrypt = settings.value.encryptMessagesEnabled && !room.publicRoom
      val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
      val key = if (shouldEncrypt) resolveChatKey(room, settings.value, dirList) else null
      val kindLabel = if (isChannel) "аудиоэфиру" else "голосовому чату"
      val res = repository.sendEncryptedMessage(
        chatRoom = room,
        plaintext = "📞 Присоединяйтесь к $kindLabel в «${room.title.ifBlank { if (isChannel) "канале" else "группе" }}»!",
        myProfile = myProfile.value,
        messageType = MessageType.TEXT,
        senderType = SenderType.USER,
        sharedKeyBytes = key,
        encrypt = shouldEncrypt && key != null,
      )
      _statusBanner.value = if (res.isSuccess) {
        if (isChannel) "Приглашение отправлено в канал" else "Приглашение отправлено в чат группы"
      } else {
        "Не удалось отправить приглашение"
      }
    }
  }

  fun acceptIncomingCall(callSession: NovaCallSession) {
    NovaNotifications.cancelCallNotification(appContext, callSession.id)
    viewModelScope.launch {
      val res = repository.acceptCall(callSession)
      res.onSuccess {
        startCallSignalingObservers(callSession.id)
        if (callSession.sdpOffer.isNotBlank() && appliedOfferCallId != callSession.id) {
          appliedOfferCallId = callSession.id
          webRtcCallManager.joinAsCallee(
            callId = callSession.id,
            isVideo = false,
            remoteOfferSdp = callSession.sdpOffer,
            onAnswerReady = { answerSdp ->
              viewModelScope.launch {
                repository.updateCallAnswer(callSession.id, answerSdp)
              }
            },
            onLocalIce = { mid, idx, cand ->
              viewModelScope.launch {
                repository.addCallIceCandidate(callSession.id, mid, idx, cand)
              }
            },
          )
        }
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось принять звонок"
      }
    }
  }

  fun handleCallNotificationAction(callId: String, action: String) {
    if (callId.isBlank()) return
    if (action == NovaNotifications.ACTION_CALL_EXPAND) {
      _isCallMinimized.value = false
      return
    }
    NovaNotifications.cancelCallNotification(appContext, callId)
    viewModelScope.launch {
      val session = activeCallSession.value?.takeIf { it.id == callId }
        ?: repository.fetchCallSessionById(callId)
        ?: return@launch
      when (action) {
        NovaNotifications.ACTION_CALL_ANSWER -> acceptIncomingCall(session)
        NovaNotifications.ACTION_CALL_DECLINE -> endOrDeclineCall(session)
      }
    }
  }

  fun endOrDeclineCall(callSession: NovaCallSession) {
    NovaNotifications.cancelCallNotification(appContext, callSession.id)
    NovaCallForegroundService.stop(appContext)
    val duration = _callElapsedSec.value
    stopCallTimerAndAudio()
    viewModelScope.launch {
      if (callSession.groupCall) {
        repository.leaveOrEndGroupCall(
          callSession = callSession,
          durationSec = duration,
          forceEndAll = false,
        )
      } else {
        val isIncomingRinging = callSession.parsedStatus == CallStatus.RINGING && callSession.calleeUid == currentUserId
        val finalStatus = if (isIncomingRinging) CallStatus.DECLINED else CallStatus.ENDED
        repository.endOrDeclineCall(callSession, finalStatus, duration)
      }
    }
  }

  fun toggleCallMic(callSession: NovaCallSession) {
    val currentlyMuted = currentUserId in callSession.mutedByUids
    val nextMuted = !currentlyMuted
    webRtcCallManager.setMicEnabled(!nextMuted)
    runCatching {
      val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
      am?.isMicrophoneMute = nextMuted
    }
    syncForegroundCallNotification(
      callSession.copy(
        mutedByUids = if (nextMuted) {
          (callSession.mutedByUids + currentUserId).distinct()
        } else {
          callSession.mutedByUids.filterNot { it == currentUserId }
        },
      ),
    )
    viewModelScope.launch {
      val videoOn = currentUserId in callSession.videoEnabledByUids
      repository.updateCallMediaState(callSession, micMuted = nextMuted, videoEnabled = videoOn)
    }
  }

  fun toggleCallSpeaker() {
    val nextRoute = if (_callAudioRoute.value == CallAudioRoute.SPEAKER) {
      val available = refreshAvailableAudioRoutes()
      when {
        CallAudioRoute.BLUETOOTH in available -> CallAudioRoute.BLUETOOTH
        CallAudioRoute.WIRED_HEADSET in available -> CallAudioRoute.WIRED_HEADSET
        else -> CallAudioRoute.EARPIECE
      }
    } else {
      CallAudioRoute.SPEAKER
    }
    setCallAudioRoute(nextRoute)
  }

  suspend fun decryptMediaFile(message: DecryptedMessage): Result<File> {
    val chat = selectedChat.value
      ?: return Result.failure(IllegalStateException("Чат не выбран"))
    val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
    val key = resolveChatKey(chat, settings.value, dirList)
    return repository.fetchAndDecryptMediaToFile(
      chatRoom = chat,
      message = message.raw,
      sharedKeyBytes = key,
    )
  }

  fun decryptMediaForMessage(
    message: DecryptedMessage,
    onReady: (File) -> Unit,
  ) {
    viewModelScope.launch {
      val res = decryptMediaFile(message)
      res.onSuccess { file ->
        onReady(file)
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось открыть файл"
      }
    }
  }

  fun deleteMyAccount(
    onDeleted: () -> Unit,
    onRecentLoginRequired: () -> Unit,
  ) {
    if (_isDeletingAccount.value) return
    viewModelScope.launch {
      _isDeletingAccount.value = true
      if (currentUserId.startsWith("local_")) {
        preferences.clearAccountSession(deleteEcKeysForUid = currentUserId)
        _selectedChatRaw.value = null
        _isDeletingAccount.value = false
        onDeleted()
        return@launch
      }
      val res = repository.deleteCurrentUserAccount()
      _isDeletingAccount.value = false
      res.onSuccess { outcome ->
        when (outcome) {
          DeleteAccountOutcome.Deleted -> {
            preferences.clearAccountSession(deleteEcKeysForUid = currentUserId)
            _selectedChatRaw.value = null
            onDeleted()
          }
          DeleteAccountOutcome.RequiresRecentLogin -> {
            preferences.clearAccountSession(deleteEcKeysForUid = currentUserId)
            _statusBanner.value = "Данные профиля удалены. Подтвердите вход ещё раз или войдите заново, чтобы завершить удаление аккаунта."
            onRecentLoginRequired()
          }
        }
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось удалить аккаунт"
      }
    }
  }

  override fun onCleared() {
    stopCallTimerAndAudio()
    webRtcCallManager.dispose()
    networkCallback?.let { cb ->
      runCatching {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        cm?.unregisterNetworkCallback(cb)
      }
    }
    voiceRecorder.cancelRecording()
    voicePlayer.stopPlayback()
    musicPlayer.setChatAudioResolver(null)
    super.onCleared()
  }

  fun sendSpeakAiPrompt(prompt: String, imageUri: Uri? = null) {
    val cleanPrompt = prompt.trim()
    if (cleanPrompt.isEmpty() && imageUri == null) return
    val aiDraftId = aiChatRoom.value?.id ?: SPEAK_AI_DRAFT_KEY
    updateChatDraft(aiDraftId, "")
    updateChatDraft(SPEAK_AI_DRAFT_KEY, "")
    val encrypt = settings.value.encryptMessagesEnabled

    viewModelScope.launch {
      val chat = aiChatRoom.value ?: repository.ensureAiTestChat(myProfile.value).getOrNull() ?: run {
        if (cleanPrompt.isNotEmpty()) updateChatDraft(aiDraftId, prompt)
        _statusBanner.value = "Не удалось открыть SpeakAI"
        return@launch
      }
      val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
      val key = resolveChatKey(chat, settings.value, dirList)
      val sendRes = if (imageUri != null) {
        repository.sendEncryptedMediaMessage(
          chatRoom = chat,
          uri = imageUri,
          kind = MessageType.IMAGE,
          caption = cleanPrompt.ifEmpty { "Проанализируй изображение" },
          myProfile = myProfile.value,
          sharedKeyBytes = key,
          encrypt = encrypt,
        )
      } else {
        repository.sendEncryptedMessage(
          chatRoom = chat,
          plaintext = cleanPrompt,
          myProfile = myProfile.value,
          sharedKeyBytes = key,
          encrypt = encrypt,
        )
      }
      if (sendRes.isFailure) {
        if (cleanPrompt.isNotEmpty()) updateChatDraft(chat.id, prompt)
        _statusBanner.value = sendRes.exceptionOrNull()?.localizedMessage ?: "Ошибка отправки сообщения"
        return@launch
      }
      updateChatDraft(chat.id, "")
      triggerSpeakAiReply(chat, cleanPrompt, key, imageUri)
    }
  }

  fun sendZavqonAiPrompt(prompt: String, imageUri: Uri? = null) = sendSpeakAiPrompt(prompt, imageUri)

  fun retryLastSpeakAiPrompt() {
    val chat = aiChatRoom.value ?: selectedChat.value ?: return
    val prompt = lastSpeakAiPrompt ?: return
    val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
    val key = resolveChatKey(chat, settings.value, dirList)
    triggerSpeakAiReply(chat, prompt, key, lastSpeakAiImageUri)
  }

  fun retryLastZavqonPrompt() = retryLastSpeakAiPrompt()

  fun dismissAiError() {
    if (_aiStreamState.value is AiStreamState.Error) {
      _aiStreamState.value = AiStreamState.Idle
    }
  }

  fun resetSpeakAiConversation() {
    val chat = aiChatRoom.value ?: return
    viewModelScope.launch {
      _aiStreamState.value = AiStreamState.Idle
      val res = repository.resetAiConversation(chat)
      _statusBanner.value =
        if (res.isSuccess) "История диалога со SpeakAI очищена"
        else (res.exceptionOrNull()?.localizedMessage ?: "Не удалось сбросить диалог")
    }
  }

  fun resetZavqonAiConversation() = resetSpeakAiConversation()

  suspend fun decryptAiMediaFile(message: DecryptedMessage): Result<File> {
    val chat = aiChatRoom.value
      ?: return Result.failure(IllegalStateException("SpeakAI чат не готов"))
    val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
    val key = resolveChatKey(chat, settings.value, dirList)
    return repository.fetchAndDecryptMediaToFile(
      chatRoom = chat,
      message = message.raw,
      sharedKeyBytes = key,
    )
  }

  private fun triggerSpeakAiReply(
    chat: ChatRoom,
    userPrompt: String,
    key: ByteArray,
    imageUri: Uri? = null,
  ) {
    lastSpeakAiPrompt = userPrompt
    lastSpeakAiImageUri = imageUri
    viewModelScope.launch {
      val sourceMsgs = when {
        chat.id == aiChatRoom.value?.id -> (aiMessages.value as? UiState.Success)?.data.orEmpty()
        else -> (messages.value as? UiState.Success)?.data.orEmpty()
      }
      val history = sourceMsgs
        .filter { it.raw.messageType != MessageType.STICKER.name }
        .takeLast(14)
        .map { (it.raw.senderType == SenderType.USER.name) to it.text }

      val bitmap = if (imageUri != null) {
        aiRepository.decodeScaledBitmap(appContext, imageUri)
      } else {
        null
      }

      aiRepository.streamReply(history, userPrompt, bitmap).collect { state ->
        _aiStreamState.value = state
        when (state) {
          is AiStreamState.Completed -> {
            repository.sendEncryptedMessage(
              chatRoom = chat,
              plaintext = state.text,
              myProfile = myProfile.value,
              messageType = MessageType.AI,
              senderType = SenderType.AI,
              senderNameOverride = "SpeakAI",
              senderAvatarPresetOverride = "zavqon_ai",
              sharedKeyBytes = key,
              encrypt = settings.value.encryptMessagesEnabled,
            )
            _aiStreamState.value = AiStreamState.Idle
          }
          is AiStreamState.Error -> {
            _statusBanner.value = state.message
          }
          else -> Unit
        }
      }
    }
  }

  fun toggleReaction(message: DecryptedMessage, emoji: String) {
    val chat = selectedChat.value ?: return
    viewModelScope.launch {
      val res = repository.toggleReaction(chat, message.raw, emoji)
      if (res.isFailure) {
        _statusBanner.value = "Не удалось поставить реакцию"
      }
    }
  }

  fun sendComment(commentText: String) {
    val chat = selectedChat.value ?: return
    val msg = _activeCommentMessage.value ?: return
    val encrypt = settings.value.encryptMessagesEnabled
    viewModelScope.launch {
      val res = repository.addCommentToPost(chat, msg.raw, commentText, myProfile.value, encrypt = encrypt)
      if (res.isFailure) {
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Не удалось добавить комментарий"
      }
    }
  }

  fun openDirectChatWith(peer: DirectoryProfile, onReady: (ChatRoom) -> Unit) {
    if (isLocalOnlyAccount() && peer.userId != currentUserId) {
      _statusBanner.value = "Привяжите Google почту в Профиле или Настройках для облачных чатов"
      return
    }
    viewModelScope.launch {
      preferences.setAppMode(AppMode.STANDARD)
      if (_chatFilterTab.value == ChatFilterTab.GROUP || _chatFilterTab.value == ChatFilterTab.CHANNEL) {
        _chatFilterTab.value = ChatFilterTab.ALL
      }
      val res = repository.openOrCreateDirectChat(peer, myProfile.value)
      res.onSuccess { room ->
        _searchQuery.value = ""
        _selectedChatRaw.value = room
        onReady(room)
      }.onFailure {
        _statusBanner.value = it.localizedMessage ?: "Не удалось открыть личный чат"
      }
    }
  }

  fun findAndOpenDirectByNovaId(novaId: String, onReady: (ChatRoom) -> Unit = {}) {
    val cleanId = novaId.trim()
    if (cleanId.isEmpty()) return
    if (isLocalOnlyAccount()) {
      _statusBanner.value = "Привяжите Google почту в Профиле или Настройках для поиска пользователей"
      return
    }
    viewModelScope.launch {
      preferences.setAppMode(AppMode.STANDARD)
      if (_chatFilterTab.value == ChatFilterTab.GROUP || _chatFilterTab.value == ChatFilterTab.CHANNEL) {
        _chatFilterTab.value = ChatFilterTab.ALL
      }
      val lookup = repository.findDirectoryUserByNovaId(cleanId)
      lookup.onSuccess { found ->
        if (found == null) {
          _statusBanner.value = "Пользователь с таким ID не найден"
        } else {
          val openRes = repository.openOrCreateDirectChat(found, myProfile.value)
          openRes.onSuccess { room ->
            _searchQuery.value = ""
            _selectedChatRaw.value = room
            onReady(room)
          }.onFailure { err ->
            _statusBanner.value = err.localizedMessage ?: "Не удалось открыть личный чат"
          }
        }
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Ошибка поиска по ID"
      }
    }
  }

  suspend fun resolveQrContact(parsed: ParsedQrContact): Result<DirectoryProfile?> {
    val cachedList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
    val resolvedMap = _extraPeerProfiles.value
    val localMatch: DirectoryProfile? = when {
      parsed.uid == currentUserId -> myProfile.value
      parsed.uid.isNotBlank() -> resolvedMap[parsed.uid] ?: cachedList.firstOrNull { it.userId == parsed.uid }
      parsed.novaId.isNotBlank() -> cachedList.firstOrNull { it.novaId.equals(parsed.novaId, ignoreCase = true) }
      parsed.username.isNotBlank() -> cachedList.firstOrNull { it.username.equals(parsed.username, ignoreCase = true) }
      else -> null
    }
    if (localMatch != null) {
      return Result.success(localMatch)
    }
    if (isLocalOnlyAccount()) {
      return if (parsed.uid.isNotBlank() && (parsed.displayName.isNotBlank() || parsed.novaId.isNotBlank())) {
        Result.success(
          DirectoryProfile(
            userId = parsed.uid,
            novaId = parsed.novaId.ifBlank { NovaMessengerRepository.computeNovaId(parsed.uid) },
            username = parsed.username,
            displayName = parsed.displayName.ifBlank { parsed.novaId },
            publicKey = parsed.publicKey,
          ),
        )
      } else {
        Result.success(null)
      }
    }
    val remoteRes = when {
      parsed.uid.isNotBlank() -> repository.findDirectoryUserByUid(parsed.uid)
      parsed.novaId.isNotBlank() -> repository.findDirectoryUserByNovaId(parsed.novaId)
      parsed.username.isNotBlank() -> repository.findDirectoryUserByUsername(parsed.username)
      else -> Result.success(null)
    }
    if (remoteRes.isSuccess) {
      val remoteUser = remoteRes.getOrNull()
      if (remoteUser != null) {
        _extraPeerProfiles.value = _extraPeerProfiles.value + (remoteUser.userId to remoteUser)
        return Result.success(remoteUser)
      }
      return Result.success(null)
    }
    // Fallback to signed QR payload profile if offline while Firestore threw network error
    if (parsed.uid.isNotBlank() && parsed.publicKey.isNotBlank()) {
      return Result.success(
        DirectoryProfile(
          userId = parsed.uid,
          novaId = parsed.novaId.ifBlank { NovaMessengerRepository.computeNovaId(parsed.uid) },
          username = parsed.username,
          displayName = parsed.displayName.ifBlank { parsed.novaId },
          publicKey = parsed.publicKey,
        ),
      )
    }
    return remoteRes
  }

  fun addAndOpenQrContact(
    parsed: ParsedQrContact,
    resolvedProfile: DirectoryProfile?,
    onReady: (ChatRoom) -> Unit = {},
  ) {
    val targetProfile = resolvedProfile ?: DirectoryProfile(
      userId = parsed.uid,
      novaId = parsed.novaId,
      username = parsed.username,
      displayName = parsed.displayName.ifBlank { parsed.novaId.ifBlank { "@${parsed.username}" } },
      publicKey = parsed.publicKey,
    )
    if (targetProfile.userId.isBlank()) {
      if (parsed.novaId.isNotBlank()) {
        findAndOpenDirectByNovaId(parsed.novaId, onReady)
      } else if (parsed.username.isNotBlank()) {
        joinChatByLinkOrUsername("@${parsed.username}", onReady)
      } else {
        _statusBanner.value = "Не удалось определить пользователя из QR-кода"
      }
      return
    }
    if (targetProfile.userId == currentUserId) {
      openSavedNotesChat(onReady)
      return
    }
    val keyMismatch = parsed.publicKey.isNotBlank() &&
      targetProfile.publicKey.isNotBlank() &&
      !parsed.publicKey.equals(targetProfile.publicKey, ignoreCase = true)
    viewModelScope.launch {
      preferences.setAppMode(AppMode.STANDARD)
      if (_chatFilterTab.value == ChatFilterTab.GROUP || _chatFilterTab.value == ChatFilterTab.CHANNEL) {
        _chatFilterTab.value = ChatFilterTab.ALL
      }
      val res = repository.openOrCreateDirectChat(targetProfile, myProfile.value)
      res.onSuccess { room ->
        _extraPeerProfiles.value = _extraPeerProfiles.value + (targetProfile.userId to targetProfile)
        _searchQuery.value = ""
        _selectedChatRaw.value = room
        _statusBanner.value = if (keyMismatch) {
          "Чат открыт. Внимание: ключ E2EE в QR отличается от профиля"
        } else {
          "Контакт «${targetProfile.displayName.ifBlank { targetProfile.novaId }}» добавлен по QR"
        }
        onReady(room)
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось открыть чат по QR-коду"
      }
    }
  }

  fun openSavedNotesChat(onReady: (ChatRoom) -> Unit = {}) {
    viewModelScope.launch {
      preferences.setAppMode(AppMode.STANDARD)
      if (_chatFilterTab.value == ChatFilterTab.GROUP || _chatFilterTab.value == ChatFilterTab.CHANNEL) {
        _chatFilterTab.value = ChatFilterTab.ALL
      }
      val res = repository.openOrCreateSavedNotesChat(myProfile.value)
      res.onSuccess { room ->
        _searchQuery.value = ""
        _selectedChatRaw.value = room
        onReady(room)
      }.onFailure {
        _statusBanner.value = it.localizedMessage ?: "Не удалось открыть Избранное"
      }
    }
  }

  fun addGroupMembers(
    chatRoom: ChatRoom,
    newMemberUids: List<String>,
    onDone: () -> Unit = {},
  ) {
    if (isLocalOnlyAccount()) {
      _statusBanner.value = "Привяжите Google почту для управления группами"
      return
    }
    viewModelScope.launch {
      val res = repository.addMembersToGroup(chatRoom, newMemberUids)
      res.onSuccess { updatedRoom ->
        if (_selectedChatRaw.value?.id == updatedRoom.id) {
          _selectedChatRaw.value = updatedRoom
        }
        _statusBanner.value = "Участники добавлены в группу"
        onDone()
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось добавить участников"
      }
    }
  }

  fun createGroupOrChannel(
    chatType: ChatType,
    title: String,
    description: String,
    memberUids: List<String>,
    publicRoom: Boolean,
    avatarPreset: String,
    username: String = "",
    onCreated: (ChatRoom) -> Unit,
  ) {
    if (isLocalOnlyAccount()) {
      _statusBanner.value = "Привяжите Google почту в Профиле или Настройках для создания групп и каналов"
      return
    }
    viewModelScope.launch {
      val res = repository.createGroupOrChannel(
        chatType = chatType,
        title = title,
        description = description,
        memberUids = memberUids,
        publicRoom = publicRoom,
        avatarPreset = avatarPreset,
        username = username,
      )
      res.onSuccess { room ->
        _chatFilterTab.value = ChatFilterTab.ALL
        _selectedChatRaw.value = room
        onCreated(room)
      }.onFailure {
        _statusBanner.value = it.localizedMessage ?: "Не удалось создать ${chatType.labelRu}"
      }
    }
  }

  fun updateRoomLinks(
    chatRoom: ChatRoom,
    username: String,
    regenerateInviteCode: Boolean,
    publicRoom: Boolean,
  ) {
    if (isLocalOnlyAccount()) {
      _statusBanner.value = "Привяжите Google почту для управления ссылками"
      return
    }
    viewModelScope.launch {
      val res = repository.updateGroupOrChannelLinks(
        chatRoom = chatRoom,
        newUsernameRaw = username,
        regenerateInviteCode = regenerateInviteCode,
        publicRoom = publicRoom,
      )
      res.onSuccess { updated ->
        if (_selectedChatRaw.value?.id == updated.id) {
          _selectedChatRaw.value = updated
        }
        _statusBanner.value = if (regenerateInviteCode) {
          "Пригласительная ссылка обновлена"
        } else {
          "Настройки ссылки и юзернейма сохранены"
        }
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось обновить ссылку"
      }
    }
  }

  fun joinChatByLinkOrUsername(
    rawInput: String,
    onJoined: (ChatRoom) -> Unit = {},
  ) {
    if (isLocalOnlyAccount()) {
      _statusBanner.value = "Привяжите Google почту для вступления по ссылке"
      return
    }
    viewModelScope.launch {
      val res = repository.resolveAndJoinChatByLinkOrUsername(rawInput)
      res.onSuccess { room ->
        _chatFilterTab.value = ChatFilterTab.ALL
        _searchQuery.value = ""
        _selectedChatRaw.value = room
        _statusBanner.value = "Вы вступили в «${room.title}»"
        onJoined(room)
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Не удалось перейти по ссылке"
      }
    }
  }

  fun openChatById(
    chatId: String,
    onRoomResolved: (ChatRoom) -> Unit = { selectChat(it) },
  ) {
    if (chatId.isBlank()) return
    val existing = (chats.value as? UiState.Success)?.data?.firstOrNull { it.id == chatId }
    if (existing != null) {
      _chatFilterTab.value = ChatFilterTab.ALL
      _selectedFolderId.value = null
      onRoomResolved(existing)
      return
    }
    if (isLocalOnlyAccount()) return
    viewModelScope.launch {
      repository.fetchChatRoomById(chatId)?.let { fetched ->
        _chatFilterTab.value = ChatFilterTab.ALL
        _selectedFolderId.value = null
        onRoomResolved(fetched)
      }
    }
  }

  // Diagnostic & Test Functions for Protected Console
  fun runE2eeDiagnosticTest() {
    val startNs = System.nanoTime()
    val probeText = "NOVA-E2EE-SELF-TEST-${System.currentTimeMillis()}"
    val testRoomId = "console_diag_room"
    val encrypted = E2eeCryptoManager.encryptMessage(probeText, testRoomId)
    val decrypted = E2eeCryptoManager.decryptMessage(
      encrypted.ciphertextBase64,
      encrypted.ivBase64,
      testRoomId,
    )
    val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000.0)
    val ok = decrypted == probeText
    _consoleDiagnosticLog.value =
      if (ok) "E2EE тест пройден за ${String.format(java.util.Locale.US, "%.2f", elapsedMs)} мс • IV: ${encrypted.ivBase64.take(10)}... • Отпечаток: ${E2eeCryptoManager.computeKeyFingerprint(testRoomId)}"
      else "E2EE тест: ошибка целостности"
  }

  fun runTestNotification() {
    triggerExternalTestNotification(silent = false)
    _consoleDiagnosticLog.value = "Калиброванное push-уведомление отправлено через NovaNotifications"
  }

  fun runPresenceAndSyncTest() {
    viewModelScope.launch {
      val netOk = checkCurrentNetworkAvailable()
      _isNetworkAvailable.value = netOk
      val t0 = System.currentTimeMillis()
      val res = repository.setOnlinePresence(netOk)
      val rtt = System.currentTimeMillis() - t0
      _consoleDiagnosticLog.value = if (res.isSuccess) {
        val statusLabel = myProfile.value?.presenceLabelRu() ?: if (netOk) "В сети" else "Был недавно"
        "Синхронизация Firestore: ОК (${rtt} мс) • Сеть: ${if (netOk) "Подключена" else "Оффлайн"} • Статус: $statusLabel"
      } else {
        "Сеть: ${if (netOk) "Онлайн" else "Оффлайн (Был недавно)"} • Ошибка синхронизации Firestore"
      }
    }
  }

  fun createTestPollInSavedNotes(onOpened: () -> Unit = {}) {
    viewModelScope.launch {
      preferences.setAppMode(AppMode.STANDARD)
      _chatFilterTab.value = ChatFilterTab.DIRECT
      val roomRes = repository.openOrCreateSavedNotesChat(myProfile.value)
      roomRes.onSuccess { room ->
        val pollRes = repository.sendPollMessage(
          chatRoom = room,
          question = "Тест опроса в реальном времени Notechat?",
          options = listOf("Работает мгновенно ⚡", "E2EE включено 🔒", "Проверено в Консоли ✅"),
          allowMultiple = false,
          myProfile = myProfile.value,
        )
        if (pollRes.isSuccess) {
          _consoleDiagnosticLog.value = "Тестовый опрос создан в Избранном"
          _selectedChatRaw.value = room
          onOpened()
        } else {
          _consoleDiagnosticLog.value = "Не удалось создать тестовый опрос"
        }
      }.onFailure {
        _consoleDiagnosticLog.value = "Ошибка доступа к Избранному: ${it.localizedMessage}"
      }
    }
  }

  fun runCatalogAndCacheAudit() {
    val gifCount = NovaGifCatalog.all.size
    val builtInStickers = NovaStickerCatalog.all.size
    val packCatalogCount = NovaStickerCatalog.packCatalog.size
    val installedPacks = installedStickerPackIds.value.size
    val customPacks = customStickerPacks.value.size
    val decryptedCount = synchronized(decryptedTextCache) { decryptedTextCache.size() }
    val cacheBytes = runCatching {
      appContext.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }.getOrDefault(0L)
    val cacheKb = (cacheBytes / 1024L).coerceAtLeast(0L)
    _consoleDiagnosticLog.value =
      "Аудит каталога: GIF $gifCount шт • Стикеры $builtInStickers шт ($installedPacks/$packCatalogCount паков, свои: $customPacks) • Кэш текстов: $decryptedCount • Диск: $cacheKb КБ"
  }

  fun runKeyIntegrityAudit() {
    val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
    val validKeys = dirList.count { it.publicKey.isNotBlank() }
    val totalDir = dirList.size
    val chatsList = (chats.value as? UiState.Success)?.data.orEmpty()
    val s = settings.value
    val selfFp = E2eeCryptoManager.computeKeyFingerprint(s.ecPublicKey.ifBlank { currentUserId })
    _consoleDiagnosticLog.value =
      "Аудит E2EE: ключи у $validKeys/$totalDir участников • Комнат: ${chatsList.size} • Режим: ${if (s.encryptMessagesEnabled) "AES-256-GCM" else "Открытый + E2EE"} • Отпечаток: $selfFp"
  }

  fun resolveAllOpenReports() {
    val openReports = (myReports.value as? UiState.Success)?.data.orEmpty().filter { it.status == "OPEN" }
    if (openReports.isEmpty()) {
      _consoleDiagnosticLog.value = "Открытых репортов для массового разбора нет"
      return
    }
    viewModelScope.launch {
      var resolvedCount = 0
      openReports.forEach { rep ->
        val res = repository.resolveReport(rep.id, ReportDecision.PARDONED, "Массовая проверка консоли")
        if (res.isSuccess) resolvedCount++
      }
      _consoleDiagnosticLog.value = "Массовое решение репортов: закрыто $resolvedCount из ${openReports.size}"
      _statusBanner.value = "Обработано репортов: $resolvedCount"
    }
  }

  fun buildConsoleDiagnosticsReport(): String {
    val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
    val chatsList = (chats.value as? UiState.Success)?.data.orEmpty()
    val reportsList = (myReports.value as? UiState.Success)?.data.orEmpty()
    val s = settings.value
    val perf = perfConfig.value
    val selfFp = E2eeCryptoManager.computeKeyFingerprint(s.ecPublicKey.ifBlank { currentUserId })
    val signingInfo = AppSigningFingerprintHelper.readAppSigningInfo(appContext)
    return buildString {
      append("Notechat Console Diagnostics Report\n")
      append("UID: $currentUserId | Notechat ID: ${myProfile.value?.novaId.orEmpty()}\n")
      append("Network: ${if (_isNetworkAvailable.value) "ONLINE" else "OFFLINE"}\n")
      append("Device: ${perf.detectedChipLabel} (${perf.cpuCores} cores, ${perf.memoryClassMb} MB, Auto)\n")
      append("Directory: ${dirList.size} total, ${dirList.count { it.isActivelyOnline() }} online, ${dirList.count { it.publicKey.isNotBlank() }} keys\n")
      append("Chats: ${chatsList.size} | Blocked: ${blockedUsers.value.size} | Open reports: ${reportsList.count { it.status == "OPEN" }}\n")
      append("Media Catalog: ${NovaGifCatalog.all.size} GIFs, ${NovaStickerCatalog.all.size} stickers, ${customStickerPacks.value.size} custom packs\n")
      append("E2EE: ${if (s.encryptMessagesEnabled) "ENABLED" else "OPTIONAL"} | Fingerprint: $selfFp\n")
      append("APK SHA-1: ${signingInfo.sha1Colon} (Firebase match: ${signingInfo.matchesGoogleServices})\n")
      append("APK SHA-256: ${signingInfo.sha256Colon}\n")
      append("Settings: theme=${s.themeMode.name}, defaultWallpaper=${s.defaultWallpaperTheme.name}/${s.defaultWallpaperPattern.name}, defaultAccent=${s.defaultBubbleAccent.name}, animatedAvatars=${s.animatedAvatarsEnabled}, autoPlayGifs=${s.autoPlayGifs}")
    }
  }

  fun clearAppCachesFromConsole() {
    viewModelScope.launch(Dispatchers.IO) {
      val beforeBytes = runCatching {
        appContext.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
      }.getOrDefault(0L)
      val lruEvicted = synchronized(decryptedTextCache) {
        val count = decryptedTextCache.size()
        decryptedTextCache.evictAll()
        count
      }
      runCatching {
        listOf("nova_gifs", "nova_gif_cache", "voice_play", "media_cache", "video_thumbs").forEach { sub ->
          File(appContext.cacheDir, sub).deleteRecursively()
        }
      }
      val afterBytes = runCatching {
        appContext.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
      }.getOrDefault(0L)
      val freedKb = ((beforeBytes - afterBytes).coerceAtLeast(0L) / 1024L)
      _consoleDiagnosticLog.value =
        "Кэш очищен: освобождено $freedKb КБ на диске • Сброшено $lruEvicted расшифровок"
      _statusBanner.value = "Кэш Notechat очищен ($freedKb КБ)"
    }
  }

  fun runConsoleCryptoAndPerfBenchmark() {
    viewModelScope.launch(Dispatchers.Default) {
      val t0 = System.nanoTime()
      repeat(100) { idx ->
        val enc = E2eeCryptoManager.encryptMessage("NOVA-BENCH-$idx", "console_bench_room")
        E2eeCryptoManager.decryptMessage(enc.ciphertextBase64, enc.ivBase64, "console_bench_room")
      }
      val cryptoMs = (System.nanoTime() - t0) / 1_000_000.0

      val tHash = System.nanoTime()
      val sha = MessageDigest.getInstance("SHA-256")
      val sample = ByteArray(4096) { (it and 0xFF).toByte() }
      repeat(50) { sha.digest(sample) }
      val hashMs = (System.nanoTime() - tHash) / 1_000_000.0

      val perf = perfConfig.value
      _consoleDiagnosticLog.value =
        "Бенчмарк (${perf.detectedChipLabel}, ${perf.cpuCores} яд.): 100×AES-256-GCM за ${String.format(Locale.US, "%.1f", cryptoMs)} мс • 50×SHA-256 за ${String.format(Locale.US, "%.1f", hashMs)} мс • Профиль: ${perf.activeMode.labelRu}"
    }
  }

  fun cyclePerfModeFromConsole() {
    val modes = NovaPerfMode.entries
    val current = settings.value.perfMode
    val next = modes[(modes.indexOf(current) + 1) % modes.size]
    setPerfMode(next)
    _consoleDiagnosticLog.value = "Режим производительности переключён: ${next.labelRu}"
  }

  fun syncUpdatesFromConsole() {
    checkForUpdates(manual = true)
    _consoleDiagnosticLog.value =
      "Запущена синхронизация релизов (v${NotechatUpdateManager.currentVersionName()} #${NotechatUpdateManager.currentVersionCode()})"
  }

  fun clearConsoleTerminalHistory() {
    _consoleTerminalHistory.value = emptyList()
  }

  fun decryptedCacheEntriesCount(): Int =
    synchronized(decryptedTextCache) { decryptedTextCache.size() }

  fun activeSecretTimersCount(): Int =
    chatSelfDestructTimers.value.values.count { it > 0 }

  fun executeConsoleCommand(rawInput: String) {
    val clean = rawInput.trim()
    if (clean.isEmpty()) return
    val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
    val chatsList = (chats.value as? UiState.Success)?.data.orEmpty()
    val reportsList = (myReports.value as? UiState.Success)?.data.orEmpty()
    val s = settings.value
    val perf = perfConfig.value
    val decryptedCount = decryptedCacheEntriesCount()
    val cacheKb = runCatching {
      appContext.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() } / 1024L
    }.getOrDefault(0L)
    val rt = Runtime.getRuntime()
    val usedMb = ((rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)).coerceAtLeast(1L)
    val maxMb = (rt.maxMemory() / (1024L * 1024L)).coerceAtLeast(64L)
    val activeCall = activeCallSession.value
    val callSummary = if (activeCall == null) {
      "Нет активного звонка"
    } else if (activeCall.groupCall) {
      "Группа «${activeCall.chatTitle.ifBlank { activeCall.calleeName }}» (${activeCall.resolvedActiveParticipantUids.size} уч.)"
    } else {
      "1:1 с ${activeCall.calleeName.ifBlank { activeCall.callerName }} (${activeCall.parsedStatus.name})"
    }
    val backupSummary = cloudBackupState.value.summary
    val backupText = if (backupSummary == null) {
      "Облачная копия ещё не создана"
    } else {
      "${backupSummary.chatCount} чатов, ${backupSummary.messageCount} сообщ."
    }
    val snapshot = ConsoleCommandSnapshot(
      uid = currentUserId,
      novaId = myProfile.value?.novaId.orEmpty(),
      isNetworkAvailable = _isNetworkAvailable.value,
      onlineUsers = dirList.count { it.isActivelyOnline() },
      totalUsers = dirList.size,
      totalChats = chatsList.size,
      openReports = reportsList.count { it.status == "OPEN" },
      blockedUsers = blockedUsers.value.size,
      gifCount = NovaGifCatalog.all.size,
      stickerCount = NovaStickerCatalog.all.size,
      packCount = NovaStickerCatalog.packCatalog.size,
      cacheKb = cacheKb,
      decryptedCacheEntries = decryptedCount,
      perfBadge = perf.summaryBadgeRu,
      e2eeEnabled = s.encryptMessagesEnabled,
      selfFingerprint = E2eeCryptoManager.computeKeyFingerprint(s.ecPublicKey.ifBlank { currentUserId }),
      signingInfo = AppSigningFingerprintHelper.readAppSigningInfo(appContext),
      latestUpdate = _availableAppUpdate.value,
      activeGroupCallCount = activeGroupCallsByChatId.value.size,
      activeCallSummary = callSummary,
      memoryUsedMb = usedMb,
      memoryMaxMb = maxMb,
      activeSecretTimersCount = activeSecretTimersCount(),
      cloudBackupSummaryText = backupText,
      customAlertProfilesCount = chatAlertProfiles.value.values.count { it.isCustomized },
    )
    when (val res = ConsoleCommandProcessor.execute(clean, snapshot)) {
      is ConsoleCommandResult.ClearTerminal -> _consoleTerminalHistory.value = emptyList()
      is ConsoleCommandResult.Message -> {
        val entry = ConsoleTerminalEntry(
          command = ConsoleCommandProcessor.normalizeCommand(clean),
          output = res.output,
          isError = res.isError,
        )
        _consoleTerminalHistory.value = (_consoleTerminalHistory.value + entry).takeLast(20)
        _consoleDiagnosticLog.value = res.output
      }
    }
  }

  fun updateStatus(status: UserStatus) {
    viewModelScope.launch {
      if (isLocalOnlyAccount()) {
        NovaLocalOfflineStore.updateProfile(appContext, currentUserId, status = status)
        _statusBanner.value = "Статус изменён: ${status.labelRu}"
        return@launch
      }
      val res = repository.updateUserStatus(status)
      if (res.isSuccess) {
        _statusBanner.value = "Статус изменён: ${status.labelRu}"
      } else {
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Ошибка смены статуса"
      }
    }
  }

  fun updateProfile(displayName: String, bio: String) {
    val current = myProfile.value
    updateExtendedProfile(
      displayName = displayName,
      bio = bio,
      username = current?.username.orEmpty(),
      bannerPreset = current?.bannerPreset ?: "nova_cyan",
      discoverable = current?.discoverable ?: true,
    )
  }

  fun saveFullExtendedProfile(
    displayName: String,
    bio: String,
    username: String,
    bannerPreset: String,
    discoverable: Boolean,
    roleBadge: String,
    profileLink: String,
    customStatus: String,
    avatarAnimation: AvatarAnimationStyle,
    lastSeenVisibility: PrivacyAudience,
    groupInvitePolicy: PrivacyAudience,
    city: String = "",
    birthday: String = "",
  ) {
    val cleanName = displayName.trim().take(80)
    if (cleanName.isEmpty()) {
      _statusBanner.value = "Имя не может быть пустым"
      return
    }
    val cleanUsername = NovaChatLinks.normalizeUsername(username)
    if (!NovaChatLinks.isValidUsername(cleanUsername, allowEmpty = true)) {
      _statusBanner.value = "Юзернейм должен содержать 3–32 символа (a-z, 0-9, _)"
      return
    }
    val cleanBio = bio.trim().take(240)
    val cleanBanner = bannerPreset.trim().ifBlank { "nova_cyan" }.take(64)
    val cleanRole = roleBadge.trim().take(40)
    val cleanLink = profileLink.trim().take(120)
    val cleanCustomStatus = customStatus.trim().take(64)
    val cleanCity = city.trim().take(64)
    val cleanBirthday = birthday.trim().take(32)

    applyOptimisticAppearance(
      bannerPreset = cleanBanner,
      avatarAnimation = avatarAnimation.name,
    )
    viewModelScope.launch {
      preferences.saveProfileAppearance(
        uid = currentUserId,
        bannerPreset = cleanBanner,
        avatarAnimation = avatarAnimation.name,
      )
      preferences.setLastSeenVisibility(lastSeenVisibility)
      preferences.setGroupInvitePolicy(groupInvitePolicy)
      if (isLocalOnlyAccount()) {
        NovaLocalOfflineStore.updateProfile(
          context = appContext,
          uid = currentUserId,
          displayName = cleanName,
          bio = cleanBio,
          username = cleanUsername,
          bannerPreset = cleanBanner,
          discoverable = discoverable,
          avatarAnimation = avatarAnimation.name,
          roleBadge = cleanRole,
          profileLink = cleanLink,
          city = cleanCity,
          birthday = cleanBirthday,
          customStatus = cleanCustomStatus,
          lastSeenVisibility = lastSeenVisibility,
          groupInvitePolicy = groupInvitePolicy,
        )
        val existingAcc = preferences.getDeviceAccounts().firstOrNull { it.uid == currentUserId }
        if (existingAcc != null) {
          preferences.upsertDeviceAccount(existingAcc.copy(displayName = cleanName))
        }
        _statusBanner.value = "Расширенный профиль обновлён"
        return@launch
      }
      val res = repository.updateExtendedProfileFull(
        displayName = cleanName,
        bio = cleanBio,
        username = cleanUsername,
        bannerPreset = cleanBanner,
        discoverable = discoverable,
        roleBadge = cleanRole,
        profileLink = cleanLink,
        customStatus = cleanCustomStatus,
        avatarAnimation = avatarAnimation.name,
        lastSeenVisibility = lastSeenVisibility,
        groupInvitePolicy = groupInvitePolicy,
        city = cleanCity,
        birthday = cleanBirthday,
      )
      if (res.isSuccess) {
        val existingAcc = preferences.getDeviceAccounts().firstOrNull { it.uid == currentUserId }
        if (existingAcc != null && cleanName.isNotBlank()) {
          preferences.upsertDeviceAccount(existingAcc.copy(displayName = cleanName))
        }
        _statusBanner.value = "Расширенный профиль обновлён"
      } else {
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Ошибка сохранения профиля"
      }
    }
  }

  fun enablePermissionForEveryone() {
    viewModelScope.launch {
      preferences.setLastSeenVisibility(PrivacyAudience.EVERYONE)
      preferences.setGroupInvitePolicy(PrivacyAudience.EVERYONE)
      if (isLocalOnlyAccount()) {
        NovaLocalOfflineStore.updateProfile(
          context = appContext,
          uid = currentUserId,
          discoverable = true,
          lastSeenVisibility = PrivacyAudience.EVERYONE,
          groupInvitePolicy = PrivacyAudience.EVERYONE,
        )
        _statusBanner.value = "Включено разрешение для всех: профиль, онлайн и группы открыты"
        return@launch
      }
      val res = repository.enablePermissionForEveryone()
      if (res.isSuccess) {
        _statusBanner.value = "Включено разрешение для всех: профиль, онлайн и группы открыты"
      } else {
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Не удалось обновить разрешения"
      }
    }
  }

  fun updateExtendedProfile(
    displayName: String,
    bio: String,
    username: String,
    bannerPreset: String,
    discoverable: Boolean,
  ) {
    val cleanUsername = NovaChatLinks.normalizeUsername(username)
    if (!NovaChatLinks.isValidUsername(cleanUsername, allowEmpty = true)) {
      _statusBanner.value = "Юзернейм должен содержать 3–32 символа (a-z, 0-9, _)"
      return
    }
    val cleanBanner = bannerPreset.trim().ifBlank { "nova_cyan" }.take(64)
    applyOptimisticAppearance(bannerPreset = cleanBanner)
    viewModelScope.launch {
      preferences.saveProfileAppearance(uid = currentUserId, bannerPreset = cleanBanner)
      if (isLocalOnlyAccount()) {
        val clean = displayName.trim().take(80)
        if (clean.isEmpty()) {
          _statusBanner.value = "Имя не может быть пустым"
          return@launch
        }
        NovaLocalOfflineStore.updateProfile(
          context = appContext,
          uid = currentUserId,
          displayName = clean,
          bio = bio.trim(),
          username = cleanUsername,
          bannerPreset = cleanBanner,
          discoverable = discoverable,
        )
        val existingAcc = preferences.getDeviceAccounts().firstOrNull { it.uid == currentUserId }
        if (existingAcc != null) {
          preferences.upsertDeviceAccount(existingAcc.copy(displayName = clean))
        }
        _statusBanner.value = "Профиль обновлён"
        return@launch
      }
      val res = repository.updateExtendedProfile(
        displayName = displayName,
        bio = bio,
        username = cleanUsername,
        bannerPreset = cleanBanner,
        discoverable = discoverable,
      )
      if (res.isSuccess) {
        val clean = displayName.trim().take(80)
        val existingAcc = preferences.getDeviceAccounts().firstOrNull { it.uid == currentUserId }
        if (existingAcc != null && clean.isNotBlank()) {
          preferences.upsertDeviceAccount(existingAcc.copy(displayName = clean))
        }
        _statusBanner.value = "Профиль обновлён"
      } else {
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Ошибка сохранения"
      }
    }
  }

  fun updateBannerPreset(presetId: String) {
    val cleanPreset = presetId.trim().ifBlank { "nova_cyan" }.take(64)
    applyOptimisticAppearance(bannerPreset = cleanPreset)
    viewModelScope.launch {
      preferences.saveProfileAppearance(uid = currentUserId, bannerPreset = cleanPreset)
      if (isLocalOnlyAccount()) {
        NovaLocalOfflineStore.updateProfile(appContext, currentUserId, bannerPreset = cleanPreset)
        _statusBanner.value = "Обложка профиля обновлена"
        return@launch
      }
      val res = repository.updateBannerPreset(cleanPreset)
      if (res.isSuccess) _statusBanner.value = "Обложка профиля обновлена"
    }
  }

  fun updateAvatarAnimation(style: AvatarAnimationStyle) {
    applyOptimisticAppearance(avatarAnimation = style.name)
    viewModelScope.launch {
      preferences.saveProfileAppearance(uid = currentUserId, avatarAnimation = style.name)
      if (isLocalOnlyAccount()) {
        NovaLocalOfflineStore.updateProfile(appContext, currentUserId, avatarAnimation = style.name)
        _statusBanner.value = "Анимация аватара: ${style.labelRu}"
        return@launch
      }
      val res = repository.updateAvatarAnimation(style.name)
      if (res.isSuccess) _statusBanner.value = "Анимация аватара: ${style.labelRu}"
    }
  }

  fun updateProfileExtras(roleBadge: String, profileLink: String) {
    val cleanRole = roleBadge.trim().take(32)
    val cleanLink = profileLink.trim().take(120)
    viewModelScope.launch {
      if (isLocalOnlyAccount()) {
        NovaLocalOfflineStore.updateProfile(
          context = appContext,
          uid = currentUserId,
          roleBadge = cleanRole,
          profileLink = cleanLink,
        )
        return@launch
      }
      repository.updateProfileExtras(cleanRole, cleanLink)
    }
  }

  fun updateDiscoverable(discoverable: Boolean) {
    viewModelScope.launch {
      if (isLocalOnlyAccount()) {
        NovaLocalOfflineStore.updateProfile(appContext, currentUserId, discoverable = discoverable)
        _statusBanner.value = if (discoverable) "Профиль виден в поиске" else "Профиль скрыт из поиска"
        return@launch
      }
      val res = repository.updateDiscoverable(discoverable)
      if (res.isSuccess) {
        _statusBanner.value = if (discoverable) "Профиль виден в поиске" else "Профиль скрыт из поиска"
      }
    }
  }

  fun clearAvatarPhoto() {
    val preset = myProfile.value?.avatarPreset?.ifBlank { "nova_cyan" } ?: "nova_cyan"
    selectAvatarPreset(preset)
  }

  fun selectAvatarPreset(presetId: String) {
    val cleanPreset = presetId.trim().ifBlank { "nova_cyan" }.take(64)
    applyOptimisticAppearance(avatarPreset = cleanPreset)
    viewModelScope.launch {
      preferences.saveProfileAppearance(uid = currentUserId, avatarPreset = cleanPreset)
      if (isLocalOnlyAccount()) {
        NovaLocalOfflineStore.updateProfile(appContext, currentUserId, avatarPreset = cleanPreset, avatarUrl = "")
        _statusBanner.value = "Аватар обновлён"
        return@launch
      }
      val res = repository.selectAvatarPreset(cleanPreset)
      if (res.isSuccess) _statusBanner.value = "Аватар обновлён"
    }
  }

  fun uploadAvatar(uri: Uri) {
    viewModelScope.launch {
      _isUploadingAvatar.value = true
      if (isLocalOnlyAccount()) {
        val encodedRes = repository.encodeAvatarDataUri(uri)
        _isUploadingAvatar.value = false
        encodedRes.onSuccess { dataUri ->
          NovaLocalOfflineStore.updateProfile(appContext, currentUserId, avatarUrl = dataUri)
          _statusBanner.value = "Фото профиля сохранено"
        }.onFailure { err ->
          _statusBanner.value = err.localizedMessage ?: "Ошибка загрузки аватара"
        }
        return@launch
      }
      val res = repository.uploadAvatarPhoto(uri)
      _isUploadingAvatar.value = false
      _statusBanner.value =
        if (res.isSuccess) "Фото профиля сохранено"
        else (res.exceptionOrNull()?.localizedMessage ?: "Ошибка загрузки аватара")
    }
  }

  fun toggleChatMute(chatId: String) {
    viewModelScope.launch {
      val current = chatPrefs.value[chatId]
      val nextMuted = !(current?.muted ?: false)
      val res = repository.setChatNotificationPrefs(
        chatId = chatId,
        muted = nextMuted,
        soundEnabled = current?.soundEnabled ?: true,
        vibrateEnabled = current?.vibrateEnabled ?: true,
      )
      if (res.isSuccess) {
        _statusBanner.value = if (nextMuted) "Уведомления чата отключены" else "Уведомления чата включены"
      }
    }
  }

  fun toggleChatPin(chatId: String) {
    if (chatId.isBlank()) return
    viewModelScope.launch {
      val nowPinned = preferences.togglePinnedChat(currentUserId, chatId)
      _statusBanner.value = if (nowPinned) "Чат закреплён наверху" else "Чат откреплён"
    }
  }

  fun toggleChatArchive(chatId: String) {
    if (chatId.isBlank()) return
    viewModelScope.launch {
      val nextArchived = !(chatPrefs.value[chatId]?.archived ?: false)
      if (isLocalOnlyAccount()) {
        preferences.setChatArchivedLocal(currentUserId, chatId, nextArchived)
        if (nextArchived && _selectedChatRaw.value?.id == chatId) {
          _selectedChatRaw.value = null
        }
        _statusBanner.value = if (nextArchived) "Чат перемещён в Архив" else "Чат возвращён из Архива"
      } else {
        val res = repository.setChatArchived(chatId = chatId, archived = nextArchived)
        if (res.isSuccess) {
          if (nextArchived && _selectedChatRaw.value?.id == chatId) {
            _selectedChatRaw.value = null
          }
          _statusBanner.value = if (nextArchived) "Чат перемещён в Архив" else "Чат возвращён из Архива"
        } else {
          _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Не удалось обновить архив"
        }
      }
    }
  }

  fun updateChatNotificationDetails(chatId: String, muted: Boolean, sound: Boolean, vibrate: Boolean) {
    viewModelScope.launch {
      repository.setChatNotificationPrefs(chatId, muted, sound, vibrate)
    }
  }

  fun updateChatCustomization(
    chatId: String,
    wallpaperTheme: ChatWallpaperTheme,
    bubbleAccent: ChatBubbleAccent,
    bubbleShape: ChatBubbleShapeStyle,
    fontScale: ChatFontScale,
    wallpaperPattern: ChatWallpaperPattern = ChatWallpaperPattern.NONE,
    patternOpacity: Int = 55,
    bubbleTransparency: Boolean = false,
  ) {
    updateChatCustomizationRaw(
      chatId = chatId,
      wallpaperRaw = wallpaperTheme.name,
      bubbleAccent = bubbleAccent,
      bubbleShape = bubbleShape,
      fontScale = fontScale,
      wallpaperPattern = wallpaperPattern,
      patternOpacity = patternOpacity,
      bubbleTransparency = bubbleTransparency,
    )
  }

  fun updateChatCustomizationRaw(
    chatId: String,
    wallpaperRaw: String,
    bubbleAccent: ChatBubbleAccent,
    bubbleShape: ChatBubbleShapeStyle,
    fontScale: ChatFontScale,
    wallpaperPattern: ChatWallpaperPattern = ChatWallpaperPattern.NONE,
    patternOpacity: Int = 55,
    bubbleTransparency: Boolean = false,
  ) {
    val cleanWallpaper = wallpaperRaw.trim().ifBlank { ChatWallpaperTheme.DEFAULT.name }.take(40)
    val clampedOpacity = patternOpacity.coerceIn(15, 100)
    val localDoc = PrivateUserDoc(
      userId = currentUserId,
      docType = "CHAT_PREF",
      chatId = chatId,
      wallpaperTheme = cleanWallpaper,
      wallpaperPattern = wallpaperPattern.name,
      patternOpacity = clampedOpacity,
      bubbleTransparency = bubbleTransparency,
      bubbleAccent = bubbleAccent.name,
      bubbleShape = bubbleShape.name,
      fontScale = fontScale.name,
    )
    _localChatPrefOverrides.value = _localChatPrefOverrides.value + (chatId to localDoc)
    if (isLocalOnlyAccount()) {
      _statusBanner.value = "Оформление чата применено"
      return
    }
    viewModelScope.launch {
      val res = repository.setChatCustomization(
        chatId = chatId,
        wallpaperTheme = cleanWallpaper,
        bubbleAccent = bubbleAccent.name,
        bubbleShape = bubbleShape.name,
        fontScale = fontScale.name,
        wallpaperPattern = wallpaperPattern.name,
        patternOpacity = clampedOpacity,
        bubbleTransparency = bubbleTransparency,
      )
      if (res.isSuccess) {
        _statusBanner.value = "Оформление чата сохранено"
      } else {
        _statusBanner.value = "Оформление применено локально"
      }
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { preferences.setThemeMode(mode) }
  }

  fun setPerfMode(mode: NovaPerfMode) {
    viewModelScope.launch {
      preferences.setPerfMode(mode)
      _statusBanner.value = "Профиль процессора: ${mode.labelRu}"
    }
  }

  fun setLiteResourceMode(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setLiteResourceMode(enabled)
      if (enabled) {
        synchronized(decryptedTextCache) {
          decryptedTextCache.resize(140)
          decryptedTextCache.trimToSize(60)
        }
        _cachedRoomMessagesForAnalytics.value = emptyMap()
        NovaAvatarBitmapCache.clear()
        NovaMediaThumbCache.clear()
        val report = withContext(Dispatchers.IO) {
          NovaPerformanceOptimizer.resolveConfig(appContext, NovaPerfMode.ECO, liteModeOverride = true)
          repository.pruneDiskCachesForDeviceTier()
          NovaPerformanceOptimizer.runDeepOptimizationPass(appContext, currentUserId)
        }
        _lastOptimizationReport.value = report
        _statusBanner.value = "Ультра-Лайт режим включён • ОЗУ: ${report.usedHeapMb} МБ"
      } else {
        val cfg = NovaPerformanceOptimizer.resolveConfig(appContext, NovaPerfMode.AUTO, liteModeOverride = false)
        synchronized(decryptedTextCache) {
          decryptedTextCache.resize(cfg.decryptedMessageCacheSize.coerceAtLeast(140))
        }
        _statusBanner.value = "Эффекты и стандартная производительность восстановлены"
      }
    }
  }

  fun setShowStoriesStrip(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setShowStoriesStrip(enabled)
      _statusBanner.value = if (enabled) "Истории в чатах включены" else "Истории скрыты для лёгкости интерфейса"
    }
  }

  fun setShowGamesTab(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setShowGamesTab(enabled)
      _statusBanner.value = if (enabled) "Вкладка мини-игр включена" else "Вкладка мини-игр отключена"
    }
  }

  fun setShowMusicPlayerFeature(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setShowMusicPlayerFeature(enabled)
      if (!enabled) {
        stopMusicPlayer()
      }
      _statusBanner.value = if (enabled) "Встроенный плеер включён" else "Музыкальный плеер отключён"
    }
  }

  fun setGlassBlurIntensityDp(dp: Float) {
    viewModelScope.launch {
      preferences.setGlassBlurIntensityDp(dp.coerceIn(0f, 32f))
    }
  }

  fun setGlassNeonColor(color: NovaGlassNeonColor) {
    viewModelScope.launch {
      preferences.setGlassNeonColor(color)
      _statusBanner.value = "Неоновая рамка: ${color.labelRu}"
    }
  }

  fun setLiquidGlassEnabled(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setLiquidGlassEnabled(enabled)
      _statusBanner.value = if (enabled) "Жидкое стекло включено" else "Жидкое стекло отключено"
    }
  }

  fun setShareListeningStatus(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setShareListeningStatus(enabled)
      if (!enabled) {
        if (isLocalOnlyAccount()) {
          NovaLocalOfflineStore.updateProfile(
            appContext,
            currentUserId,
            listeningTrackTitle = "",
            listeningTrackArtist = "",
            listeningUpdatedAtMs = 0L,
          )
        } else {
          repository.updateListeningStatus(title = "", artist = "", updatedAtMs = 0L)
        }
      }
      _statusBanner.value = if (enabled) {
        "Музыка отображается в профиле"
      } else {
        "Музыка скрыта из профиля"
      }
    }
  }

  fun setAppLanguage(language: NovaAppLanguage) {
    viewModelScope.launch {
      preferences.setAppLanguage(language, syncTranslationAndVoice = false)
      _statusBanner.value = "Язык интерфейса: ${language.flagEmoji} ${language.nativeName}"
    }
  }

  fun setTranslationLanguage(language: NovaAppLanguage) {
    viewModelScope.launch {
      preferences.setTranslationLanguage(language)
      _statusBanner.value = "Язык перевода сообщений: ${language.flagEmoji} ${language.nativeName}"
    }
  }

  fun setVoiceTranscriptionLanguage(language: NovaAppLanguage) {
    viewModelScope.launch {
      preferences.setVoiceTranscriptionLanguage(language)
      _statusBanner.value = "Язык расшифровки голоса: ${language.flagEmoji} ${language.nativeName}"
    }
  }

  fun setAutoTranslateIncomingMessages(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setAutoTranslateIncomingMessages(enabled)
      _statusBanner.value = if (enabled) {
        "Автоперевод входящих сообщений включён"
      } else {
        "Автоперевод входящих сообщений выключен"
      }
    }
  }

  fun setConsolePassword(password: String) {
    val clean = password.trim()
    if (clean.length < 4) return
    viewModelScope.launch {
      preferences.setConsolePassword(clean)
      _statusBanner.value = "Пароль консоли разработчика обновлён"
    }
  }

  fun verifyConsolePassword(password: String): Boolean {
    val cur = settings.value
    return E2eeCryptoManager.verifyPasscode(
      pin = password.trim(),
      salt = cur.effectiveConsolePasswordSalt,
      expectedHash = cur.effectiveConsolePasswordHash,
    )
  }

  fun clearConsolePassword() {
    viewModelScope.launch {
      preferences.clearConsolePassword()
      _statusBanner.value = "Пароль консоли разработчика сброшен"
    }
  }

  fun setLockTimeoutSeconds(seconds: Int) {
    viewModelScope.launch { preferences.setLockTimeoutSeconds(seconds) }
  }

  fun setNotificationsEnabled(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setNotificationsEnabled(enabled)
      syncNotificationPrefsMirror()
    }
  }

  fun setUpdateNotificationsEnabled(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setUpdateNotificationsEnabled(enabled)
      syncNotificationPrefsMirror()
      _statusBanner.value = if (enabled) {
        "Уведомления об обновлениях Notechat включены"
      } else {
        "Уведомления об обновлениях отключены"
      }
    }
  }

  private var appUpdatesObserveJob: Job? = null

  private fun observeAppUpdatesRealtime() {
    appUpdatesObserveJob?.cancel()
    appUpdatesObserveJob = viewModelScope.launch(Dispatchers.IO) {
      checkForUpdates(manual = false)
      NotechatUpdateManager.observeLatestUpdate(appContext)
        .catch { err ->
          Log.w(TAG, "App update realtime listener stopped: ${err.message}")
        }
        .collect { latest ->
          _lastUpdateCheckError.value = null
          if (latest != null && latest.isNewerThan(NotechatUpdateManager.currentVersionCode())) {
            _availableAppUpdate.value = latest
            if (!NotechatUpdateManager.isUpdateDismissed(appContext, latest.versionCode)) {
              _updateBannerDismissedVersion.value = 0
            }
            NotechatUpdateManager.maybeDispatchExternalUpdateNotification(
              context = appContext,
              info = latest,
              updateNotificationsEnabled = settings.value.updateNotificationsEnabled,
            )
          } else {
            _availableAppUpdate.value = null
          }
        }
    }
  }

  fun checkForUpdates(manual: Boolean = false) {
    if (_isCheckingForUpdates.value) return
    viewModelScope.launch {
      _isCheckingForUpdates.value = true
      _lastUpdateCheckError.value = null
      if (!isLocalOnlyAccount()) {
        NotechatUpdateManager.announceClientVersionIfNewer(
          context = appContext,
          publisherUid = currentUserId,
        )
      }
      val notify = !manual && settings.value.updateNotificationsEnabled
      val res = NotechatUpdateManager.checkForUpdates(
        context = appContext,
        notifyIfNewer = notify,
        updateNotificationsEnabled = settings.value.updateNotificationsEnabled,
      )
      _isCheckingForUpdates.value = false
      res.onSuccess { info ->
        if (info != null) {
          _availableAppUpdate.value = info
          if (manual) {
            _updateBannerDismissedVersion.value = 0
            _statusBanner.value = "Доступна новая версия Notechat ${info.versionName}"
          }
        } else {
          _availableAppUpdate.value = null
          if (manual) {
            _statusBanner.value = "У вас актуальная версия Notechat ${NotechatUpdateManager.currentVersionName()}"
          }
        }
      }.onFailure { err ->
        val msg = err.localizedMessage ?: "Не удалось проверить обновления"
        _lastUpdateCheckError.value = msg
        if (manual) _statusBanner.value = msg
      }
    }
  }

  fun dismissUpdateBanner(versionCode: Int) {
    _updateBannerDismissedVersion.value = versionCode
    NotechatUpdateManager.dismissUpdateBanner(appContext, versionCode)
  }

  fun startUpdateDownload(target: AppUpdateInfo? = null) {
    val info = target ?: _availableAppUpdate.value ?: NotechatUpdateManager.loadCachedUpdate(appContext)
    if (info == null) {
      _statusBanner.value = "Сначала выполните проверку обновлений"
      return
    }
    if (updateDownloadJob?.isActive == true) return
    val cachedDone = NotechatUpdateManager.findExistingDownloadedUpdate(appContext, info)
    if (cachedDone != null && _updateDownloadState.value is AppUpdateDownloadState.Completed) {
      openOrShareDownloadedUpdate()
      return
    }
    updateDownloadJob = viewModelScope.launch {
      val result = NotechatUpdateManager.downloadUpdateArtifact(
        context = appContext,
        info = info,
        onProgress = { prog ->
          _updateDownloadState.value = prog
        },
      )
      result.onSuccess { completed ->
        _updateDownloadState.value = completed
        _statusBanner.value = "Пакет обновления v${completed.versionName} загружен и проверен"
      }.onFailure { err ->
        val msg = err.localizedMessage ?: "Ошибка загрузки обновления"
        _updateDownloadState.value = AppUpdateDownloadState.Failed(info.versionCode, msg)
        _statusBanner.value = msg
      }
    }
  }

  fun cancelUpdateDownload() {
    updateDownloadJob?.cancel()
    updateDownloadJob = null
    _updateDownloadState.value = AppUpdateDownloadState.Idle
    _statusBanner.value = "Загрузка обновления отменена"
  }

  fun resetUpdateDownload() {
    updateDownloadJob?.cancel()
    updateDownloadJob = null
    _updateDownloadState.value = AppUpdateDownloadState.Idle
  }

  fun openOrShareDownloadedUpdate() {
    val done = _updateDownloadState.value as? AppUpdateDownloadState.Completed ?: run {
      val fallbackInfo = _availableAppUpdate.value ?: NotechatUpdateManager.loadCachedUpdate(appContext)
      if (fallbackInfo != null) {
        NotechatUpdateManager.findExistingDownloadedUpdate(appContext, fallbackInfo)
      } else {
        null
      }
    } ?: return
    val opened = NotechatUpdateManager.openOrShareDownloadedUpdate(appContext, done)
    if (!opened) {
      _statusBanner.value = "Файл релиза сохранён в кэше: ${done.fileName}"
    }
  }

  fun applyUpdateAndRestart(
    context: Context,
    target: AppUpdateInfo? = null,
    onRestartFailed: () -> Unit = {},
  ) {
    val info = target ?: _availableAppUpdate.value ?: NotechatUpdateManager.loadCachedUpdate(appContext)
    if (info == null) {
      _statusBanner.value = "Нет выбранного обновления для перезапуска"
      return
    }
    synchronized(decryptedTextCache) {
      decryptedTextCache.evictAll()
    }
    updateDownloadJob?.cancel()
    updateDownloadJob = null
    _updateDownloadState.value = AppUpdateDownloadState.Idle
    _availableAppUpdate.value = null
    _updateBannerDismissedVersion.value = info.versionCode
    val restarted = NotechatUpdateManager.restartAppWithUpdatedState(context, info)
    if (!restarted) {
      onRestartFailed()
      _statusBanner.value = "Не удалось перезапустить экран автоматически"
    }
  }

  fun onPostUpdateRestartSync(versionName: String) {
    viewModelScope.launch {
      synchronized(decryptedTextCache) {
        decryptedTextCache.evictAll()
      }
      bootstrapSession()
      if (!isLocalOnlyAccount()) {
        refreshStorageStickerPacks(forceRefresh = true)
        refreshCloudBackupMetadata()
      }
      val latest = NotechatUpdateManager.checkForUpdates(
        context = appContext,
        notifyIfNewer = false,
        updateNotificationsEnabled = settings.value.updateNotificationsEnabled,
      ).getOrNull()
      val appliedCode = NotechatUpdateManager.appliedUpdateVersionCode(appContext)
      if (latest != null && latest.versionCode > appliedCode && latest.isNewerThan(NotechatUpdateManager.currentVersionCode())) {
        _availableAppUpdate.value = latest
      } else {
        _availableAppUpdate.value = null
      }
      _statusBanner.value = "Notechat обновлён до v$versionName — чаты и функции синхронизированы"
    }
  }

  fun triggerExternalTestNotification(silent: Boolean = false) {
    val s = settings.value
    if (!NovaNotifications.areSystemNotificationsEnabled(appContext)) {
      _statusBanner.value = "Разрешите уведомления в системных настройках Android"
      return
    }
    NovaNotifications.showIncomingMessageNotification(
      context = appContext,
      chatId = "external_test_${System.currentTimeMillis()}",
      chatTitle = if (silent) "Notechat • Тихий тест" else "Notechat • Калибровка Push",
      senderName = "Система уведомлений",
      previewText = if (silent) {
        "Беззвучный канал уведомлений работает корректно"
      } else {
        "Уведомления за пределами мессенджера откалиброваны и активны"
      },
      soundEnabled = !silent && s.messageSoundsEnabled,
      vibrateEnabled = !silent && s.vibrateEnabled,
      bypassCooldown = true,
    )
    _statusBanner.value = if (silent) {
      "Тихое тестовое уведомление отправлено"
    } else {
      "Тестовое уведомление отправлено в шторку Android"
    }
  }

  fun setMessageSoundsEnabled(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setMessageSoundsEnabled(enabled)
      syncNotificationPrefsMirror()
      if (enabled) {
        NovaSoundPlayer.playNotificationSound(appContext)
      }
    }
  }

  fun setVibrateEnabled(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setVibrateEnabled(enabled)
      syncNotificationPrefsMirror()
    }
  }

  fun setHideNotificationPreview(hide: Boolean) {
    viewModelScope.launch {
      preferences.setHideNotificationPreview(hide)
      syncNotificationPrefsMirror()
    }
  }

  fun setDndEnabled(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setDndEnabled(enabled)
      syncNotificationPrefsMirror()
      _statusBanner.value = if (enabled) {
        "Режим «Не беспокоить» включён — уведомления приглушены"
      } else {
        "Режим «Не беспокоить» выключен"
      }
    }
  }

  fun setQuietHoursEnabled(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setQuietHoursEnabled(enabled)
      syncNotificationPrefsMirror()
      _statusBanner.value = if (enabled) {
        "Тихие часы активны: ${settings.value.quietHoursRangeLabelRu()}"
      } else {
        "Тихие часы по расписанию выключены"
      }
    }
  }

  fun setQuietHoursRange(startMinute: Int, endMinute: Int) {
    viewModelScope.launch {
      preferences.setQuietHoursRange(startMinute, endMinute)
      syncNotificationPrefsMirror()
    }
  }

  fun setNotificationCooldownSec(seconds: Int) {
    viewModelScope.launch {
      preferences.setNotificationCooldownSec(seconds)
      syncNotificationPrefsMirror()
    }
  }

  fun clearAllMessageNotifications() {
    NovaNotifications.clearAllMessageNotifications(appContext)
    _statusBanner.value = "Уведомления чатов в шторке очищены"
  }

  fun playTestMessageSound() {
    NovaSoundPlayer.playNotificationSound(appContext)
  }

  fun setChatAlertProfile(profile: ChatNotificationAlertProfile) {
    if (profile.chatId.isBlank()) return
    viewModelScope.launch {
      preferences.setChatAlertProfile(currentUserId, profile)
      _statusBanner.value = "Сигнал уведомлений обновлён: ${profile.summaryLabelRu()}"
    }
  }

  fun resetChatAlertProfile(chatId: String) {
    if (chatId.isBlank()) return
    viewModelScope.launch {
      preferences.removeChatAlertProfile(currentUserId, chatId)
      _statusBanner.value = "Сигнал уведомлений чата сброшен по умолчанию"
    }
  }

  fun previewChatAlertProfile(profile: ChatNotificationAlertProfile) {
    NovaSoundPlayer.playCustomAlertProfile(
      context = appContext,
      profile = profile,
      allowSound = profile.tone != NotificationAlertTone.SILENT,
      allowVibrate = profile.vibration != VibrationPatternPreset.OFF,
    )
  }

  fun setCompactMessages(compact: Boolean) {
    viewModelScope.launch { preferences.setCompactMessages(compact) }
  }

  fun setMessageFontScale(scale: Float) {
    viewModelScope.launch { preferences.setMessageFontScale(scale) }
  }

  fun setSendByEnter(enabled: Boolean) {
    viewModelScope.launch { preferences.setSendByEnter(enabled) }
  }

  fun setReadReceiptsEnabled(enabled: Boolean) {
    viewModelScope.launch { preferences.setReadReceiptsEnabled(enabled) }
  }

  fun setTypingIndicatorsEnabled(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setTypingIndicatorsEnabled(enabled)
      if (!enabled) clearTypingNow()
    }
  }

  fun setAllowIncomingCalls(enabled: Boolean) {
    viewModelScope.launch { preferences.setAllowIncomingCalls(enabled) }
  }

  fun setLastSeenVisibility(audience: PrivacyAudience) {
    viewModelScope.launch {
      preferences.setLastSeenVisibility(audience)
      if (isLocalOnlyAccount()) {
        NovaLocalOfflineStore.updateProfile(
          context = appContext,
          uid = currentUserId,
          lastSeenVisibility = audience,
        )
      } else {
        repository.updateLastSeenVisibility(audience)
      }
      _statusBanner.value = "Видимость статуса «был в сети»: ${audience.labelRu}"
    }
  }

  fun setGroupInvitePolicy(audience: PrivacyAudience) {
    viewModelScope.launch {
      preferences.setGroupInvitePolicy(audience)
      if (isLocalOnlyAccount()) {
        NovaLocalOfflineStore.updateProfile(
          context = appContext,
          uid = currentUserId,
          groupInvitePolicy = audience,
        )
      } else {
        repository.updateGroupInvitePolicy(audience)
      }
      _statusBanner.value = "Добавление в группы: ${audience.labelRu}"
    }
  }

  fun setAutoCacheMedia(enabled: Boolean) {
    viewModelScope.launch { preferences.setAutoCacheMedia(enabled) }
  }

  fun setQuickReactionEmoji(emoji: String) {
    viewModelScope.launch { preferences.setQuickReactionEmoji(emoji) }
  }

  fun setDefaultWallpaperTheme(theme: ChatWallpaperTheme) {
    viewModelScope.launch { preferences.setDefaultWallpaperTheme(theme) }
  }

  fun setDefaultWallpaperRaw(raw: String) {
    viewModelScope.launch {
      preferences.setDefaultWallpaperRaw(raw)
      _statusBanner.value = "Фон чатов по умолчанию обновлён"
    }
  }

  fun setDefaultWallpaperImageFromUri(uri: Uri) {
    viewModelScope.launch {
      val ok = preferences.setDefaultWallpaperImageFromUri(uri)
      _statusBanner.value = if (ok) {
        "Своё фото установлено фоном чатов"
      } else {
        "Не удалось загрузить выбранное фото"
      }
    }
  }

  fun clearDefaultWallpaperImage() {
    viewModelScope.launch {
      preferences.clearDefaultWallpaperImage()
      _statusBanner.value = "Фото фона сброшено"
    }
  }

  fun setDefaultWallpaperDimPercent(percent: Int) {
    viewModelScope.launch { preferences.setDefaultWallpaperDimPercent(percent) }
  }

  fun setDefaultBubbleTransparency(enabled: Boolean) {
    viewModelScope.launch { preferences.setDefaultBubbleTransparency(enabled) }
  }

  fun setMessengerAccent(palette: MessengerAccentPalette) {
    viewModelScope.launch {
      preferences.setMessengerAccent(palette)
      _statusBanner.value = "Акцент мессенджера: ${palette.labelRu}"
    }
  }

  fun setAppFont(font: NovaAppFont) {
    viewModelScope.launch {
      preferences.setAppFont(font)
      _statusBanner.value = "Шрифт приложения: ${font.labelRu}"
    }
  }

  fun setAvatarCornerStyle(style: AvatarCornerStyle) {
    viewModelScope.launch {
      preferences.setAvatarCornerStyle(style)
      _statusBanner.value = "Форма аватаров: ${style.labelRu}"
    }
  }

  fun setChatWallpaperImageFromUri(
    chatId: String,
    uri: Uri,
    wallpaperPattern: ChatWallpaperPattern,
    patternOpacity: Int,
    bubbleTransparency: Boolean,
    bubbleAccent: ChatBubbleAccent,
    bubbleShape: ChatBubbleShapeStyle,
    fontScale: ChatFontScale,
  ) {
    viewModelScope.launch {
      val ok = preferences.setChatWallpaperImageFromUri(currentUserId, chatId, uri)
      if (ok) {
        updateChatCustomizationRaw(
          chatId = chatId,
          wallpaperRaw = ChatWallpaperResolver.encodeCustomImageToken("chat_bg"),
          bubbleAccent = bubbleAccent,
          bubbleShape = bubbleShape,
          fontScale = fontScale,
          wallpaperPattern = wallpaperPattern,
          patternOpacity = patternOpacity,
          bubbleTransparency = bubbleTransparency,
        )
      } else {
        _statusBanner.value = "Не удалось импортировать изображение фона"
      }
    }
  }

  fun clearChatWallpaperImage(chatId: String) {
    viewModelScope.launch {
      preferences.clearChatWallpaperImage(currentUserId, chatId)
    }
  }

  fun setDefaultWallpaperPattern(pattern: ChatWallpaperPattern) {
    viewModelScope.launch { preferences.setDefaultWallpaperPattern(pattern) }
  }

  fun setDefaultBubbleAccent(accent: ChatBubbleAccent) {
    viewModelScope.launch { preferences.setDefaultBubbleAccent(accent) }
  }

  fun setDefaultBubbleShape(shape: ChatBubbleShapeStyle) {
    viewModelScope.launch {
      preferences.setDefaultBubbleShape(shape)
      _statusBanner.value = "Форма углов по умолчанию: ${shape.labelRu}"
    }
  }

  fun setDefaultBubbleCornerRadiusDp(radiusDp: Int) {
    viewModelScope.launch {
      preferences.setDefaultBubbleCornerRadiusDp(radiusDp)
    }
  }

  fun setDefaultBubbleTailStyle(style: BubbleTailStyle) {
    viewModelScope.launch {
      preferences.setDefaultBubbleTailStyle(style)
      _statusBanner.value = "Стиль хвостика: ${style.labelRu}"
    }
  }

  fun setDefaultBubbleGradientAngleDeg(angleDeg: Int) {
    viewModelScope.launch {
      preferences.setDefaultBubbleGradientAngleDeg(angleDeg)
    }
  }

  fun setProfileInterests(interests: List<String>) {
    viewModelScope.launch {
      preferences.setProfileInterests(currentUserId, interests)
      _statusBanner.value = "Теги интересов обновлены"
    }
  }

  fun recordMiniGameScore(gameId: String, score: Int) {
    if (gameId.isBlank() || score <= 0) return
    viewModelScope.launch {
      preferences.recordMiniGameScore(currentUserId, gameId, score)
    }
  }

  fun setDefaultDirectSelfDestructSec(seconds: Int) {
    val clean = seconds.coerceIn(0, 604_800)
    viewModelScope.launch {
      preferences.setDefaultDirectSelfDestructSec(clean)
      _statusBanner.value = if (clean > 0) {
        "Автоудаление для новых личных чатов: ${NovaSelfDestructFormatter.formatDuration(clean)}"
      } else {
        "Автоудаление по умолчанию выключено"
      }
    }
  }

  fun resetAppearanceDefaults() {
    viewModelScope.launch {
      preferences.resetAppearanceDefaults()
      _statusBanner.value = "Настройки оформления сброшены по умолчанию"
    }
  }

  fun setDirectContactAlias(peerUid: String, alias: String) {
    if (peerUid.isBlank()) return
    viewModelScope.launch {
      preferences.setDirectContactAlias(currentUserId, peerUid, alias)
      val clean = alias.trim()
      _statusBanner.value = if (clean.isEmpty()) {
        "Личный псевдоним сброшен"
      } else {
        "Псевдоним «$clean» сохранён"
      }
    }
  }

  fun setPeerNote(peerUid: String, note: String) {
    if (peerUid.isBlank()) return
    viewModelScope.launch {
      preferences.setPeerNote(currentUserId, peerUid, note)
      _statusBanner.value = if (note.trim().isEmpty()) {
        "Заметка о собеседнике удалена"
      } else {
        "Личная заметка сохранена"
      }
    }
  }

  fun setUiAnimationsEnabled(enabled: Boolean) {
    viewModelScope.launch { preferences.setUiAnimationsEnabled(enabled) }
  }

  fun setAnimatedAvatarsEnabled(enabled: Boolean) {
    viewModelScope.launch { preferences.setAnimatedAvatarsEnabled(enabled) }
  }

  fun setAutoPlayGifs(enabled: Boolean) {
    viewModelScope.launch { preferences.setAutoPlayGifs(enabled) }
  }

  fun setHapticFeedbackEnabled(enabled: Boolean) {
    viewModelScope.launch { preferences.setHapticFeedbackEnabled(enabled) }
  }

  fun setShowTimestampsSeconds(enabled: Boolean) {
    viewModelScope.launch { preferences.setShowTimestampsSeconds(enabled) }
  }

  fun setLinkPreviewsEnabled(enabled: Boolean) {
    viewModelScope.launch { preferences.setLinkPreviewsEnabled(enabled) }
  }

  fun clearAppCache() {
    viewModelScope.launch {
      NovaMediaThumbCache.clear()
      synchronized(decryptedTextCache) {
        decryptedTextCache.evictAll()
      }
      runCatching {
        appContext.cacheDir.listFiles()?.forEach { child ->
          if (child.name != "datastore") {
            child.deleteRecursively()
          }
        }
      }
      _statusBanner.value = "Кэш приложения очищен"
    }
  }

  fun smartClearAppCache(keepWallpapers: Boolean = true) {
    viewModelScope.launch {
      NovaMediaThumbCache.clear()
      synchronized(decryptedTextCache) {
        decryptedTextCache.evictAll()
      }
      val freedBytes = NovaCacheAnalyzer.smartClearMediaCache(appContext, keepWallpapers = keepWallpapers)
      _statusBanner.value = if (freedBytes > 0L) {
        "Освобождено ${NovaCacheAnalyzer.formatBytes(freedBytes)}"
      } else {
        "Временный медиа-кэш уже чист"
      }
    }
  }

  fun runDeepOptimization() {
    viewModelScope.launch(Dispatchers.IO) {
      synchronized(decryptedTextCache) {
        decryptedTextCache.trimToSize(decryptedTextCache.maxSize() / 2)
      }
      val report = NovaPerformanceOptimizer.runDeepOptimizationPass(appContext, currentUserId)
      _lastOptimizationReport.value = report
      val freedLabel = NovaCacheAnalyzer.formatBytes(report.freedBytes)
      _statusBanner.value = if (report.purgedExpiredMessages > 0 || report.freedBytes > 0L) {
        "Оптимизация (${report.durationMs} мс): освобождено $freedLabel, удалено таймерных: ${report.purgedExpiredMessages}"
      } else {
        "Память оптимизирована за ${report.durationMs} мс (ОЗУ: ${report.usedHeapMb} МБ)"
      }
    }
  }

  fun setSecretChatScreenProtection(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setSecretChatScreenProtection(enabled)
      _statusBanner.value = if (enabled) {
        "Защита от скриншотов в секретных чатах включена"
      } else {
        "Защита экрана в секретных чатах отключена"
      }
    }
  }

  fun setEncryptMessagesEnabled(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setEncryptMessagesEnabled(enabled)
      _statusBanner.value =
        if (enabled) "Шифрование сообщений (AES-256-GCM) включено"
        else "Сообщения отправляются без шифрования"
    }
  }

  fun setPasscode(pin: String) {
    viewModelScope.launch {
      preferences.setPasscode(pin)
      _statusBanner.value = "Код-пароль установлен"
    }
  }

  fun disablePasscode() {
    viewModelScope.launch {
      preferences.disablePasscode()
      if (!settings.value.biometricEnabled) {
        _isLocked.value = false
      }
      _statusBanner.value = "Код-пароль отключён"
    }
  }

  fun setBiometricEnabled(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setBiometricEnabled(enabled)
      if (!enabled && !settings.value.passcodeEnabled) {
        E2eeCryptoManager.unlockSessionCryptoCaches()
        _isLocked.value = false
      }
      _statusBanner.value =
        if (enabled) "Биометрическая защита при запуске включена"
        else "Биометрическая защита при запуске отключена"
    }
  }

  fun lockAppNow() {
    if (settings.value.passcodeEnabled || settings.value.biometricEnabled) {
      E2eeCryptoManager.lockSessionCryptoCaches()
      synchronized(decryptedTextCache) {
        decryptedTextCache.evictAll()
      }
      _isLocked.value = true
    }
  }

  fun verifyPin(pin: String): Boolean {
    val s = settings.value
    return E2eeCryptoManager.verifyPasscode(pin, s.passcodeSalt, s.passcodeHash)
  }

  fun unlockApp() {
    E2eeCryptoManager.unlockSessionCryptoCaches()
    _isLocked.value = false
  }

  fun rotateE2eeKeys() {
    viewModelScope.launch {
      val newPub = preferences.rotateIdentityKeyPair(currentUserId)
      if (isLocalOnlyAccount()) {
        NovaLocalOfflineStore.updateProfile(appContext, currentUserId, publicKey = newPub)
      } else {
        repository.ensureUserBootstrapped(newPub)
      }
      _statusBanner.value = "Ключи шифрования ECDH P-256 обновлены"
    }
  }

  // ---- Chat Folders ----
  fun selectFolder(folderId: String?) {
    _selectedFolderId.value = folderId
  }

  fun saveChatFolder(
    id: String? = null,
    name: String,
    emoji: String,
    chatIds: Set<String>,
    includedTypes: Set<ChatType> = emptySet(),
  ) {
    val cleanName = name.trim().take(28)
    if (cleanName.isBlank()) {
      _statusBanner.value = "Введите название папки"
      return
    }
    val folderId = id?.takeIf { it.isNotBlank() } ?: "fld_${UUID.randomUUID().toString().take(8)}"
    val folder = ChatFolder(
      id = folderId,
      name = cleanName,
      emoji = emoji.trim().take(6).ifBlank { "📁" },
      chatIds = chatIds,
      includedTypes = includedTypes,
    )
    viewModelScope.launch {
      preferences.saveChatFolder(currentUserId, folder)
      _statusBanner.value = "Папка «$cleanName» сохранена"
    }
  }

  fun deleteChatFolder(folderId: String) {
    viewModelScope.launch {
      preferences.deleteChatFolder(currentUserId, folderId)
      if (_selectedFolderId.value == folderId) {
        _selectedFolderId.value = null
      }
      _statusBanner.value = "Папка удалена"
    }
  }

  fun toggleChatInFolder(folderId: String, chatId: String) {
    viewModelScope.launch {
      val added = preferences.toggleChatInFolder(currentUserId, folderId, chatId)
      _statusBanner.value = if (added) "Чат добавлен в папку" else "Чат убран из папки"
    }
  }

  // ---- Per-Chat Biometric Locks ----
  fun setChatBiometricLocked(chatId: String, locked: Boolean) {
    if (chatId.isBlank()) return
    viewModelScope.launch {
      preferences.setChatBiometricLocked(currentUserId, chatId, locked)
      if (!locked) {
        _sessionUnlockedChatIds.value = _sessionUnlockedChatIds.value - chatId
      } else {
        _sessionUnlockedChatIds.value = _sessionUnlockedChatIds.value + chatId
      }
      _statusBanner.value = if (locked) {
        "Чат защищён биометрией"
      } else {
        "Биометрическая защита чата снята"
      }
    }
  }

  fun markChatBiometricUnlocked(chatId: String) {
    if (chatId.isBlank()) return
    _sessionUnlockedChatIds.value = _sessionUnlockedChatIds.value + chatId
  }

  fun clearBiometricChatSessionUnlocks() {
    _sessionUnlockedChatIds.value = emptySet()
  }

  // ---- Chat History Export (PDF / TXT / JSON / Password-Protected Encrypted ZIP) ----
  fun buildChatHistoryExport(
    room: ChatRoom,
    messages: List<DecryptedMessage>,
    asJson: Boolean,
  ): String = NotechatChatExporter.export(room, messages, asJson)

  fun buildEncryptedChatArchiveZip(
    room: ChatRoom,
    messages: List<DecryptedMessage>,
    password: String,
  ): ByteArray = NotechatChatExporter.exportEncryptedZip(room, messages, password)

  fun buildChatHistoryPdfBytes(
    room: ChatRoom,
    messages: List<DecryptedMessage>,
  ): ByteArray = NotechatPdfExporter.exportPdfBytes(room, messages, currentUserId)

  fun exportChatHistoryPdfToUri(
    uri: Uri,
    room: ChatRoom,
    messages: List<DecryptedMessage>,
  ) {
    viewModelScope.launch(Dispatchers.IO) {
      val res = runCatching {
        val pdfBytes = NotechatPdfExporter.exportPdfBytes(room, messages, currentUserId)
        appContext.contentResolver.openOutputStream(uri)?.use { stream ->
          stream.write(pdfBytes)
          stream.flush()
        } ?: error("Не удалось открыть PDF-файл для записи")
      }
      if (res.isSuccess) {
        _statusBanner.value = "История чата экспортирована (PDF)"
      } else {
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Ошибка экспорта PDF"
      }
    }
  }

  fun writeExportToUri(uri: Uri, content: String, formatLabel: String) {
    writeExportBytesToUri(uri, content.toByteArray(Charsets.UTF_8), formatLabel)
  }

  fun writeExportBytesToUri(uri: Uri, bytes: ByteArray, formatLabel: String) {
    viewModelScope.launch(Dispatchers.IO) {
      val res = runCatching {
        appContext.contentResolver.openOutputStream(uri)?.use { stream ->
          stream.write(bytes)
          stream.flush()
        } ?: error("Не удалось открыть файл для записи")
      }
      if (res.isSuccess) {
        _statusBanner.value = "История чата экспортирована ($formatLabel)"
      } else {
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Ошибка экспорта истории"
      }
    }
  }

  // ---- Scheduled Messages (WorkManager) ----
  fun scheduleMessage(
    chatRoom: ChatRoom,
    text: String,
    scheduledAtMillis: Long,
  ) {
    val cleanText = text.trim()
    if (cleanText.isBlank()) {
      _statusBanner.value = "Введите текст отложенного сообщения"
      return
    }
    val safeTriggerAt = scheduledAtMillis.coerceAtLeast(System.currentTimeMillis() + 5_000L)
    val task = ScheduledMessageTask(
      id = "sch_${UUID.randomUUID().toString().replace("-", "").take(12)}",
      uid = currentUserId,
      chatId = chatRoom.id,
      chatTitle = chatRoom.title,
      publicRoom = chatRoom.publicRoom,
      text = cleanText,
      scheduledAtMillis = safeTriggerAt,
      encrypt = settings.value.encryptMessagesEnabled,
    )
    viewModelScope.launch {
      preferences.upsertScheduledMessage(currentUserId, task)
      ScheduledMessageWorker.scheduleTask(appContext, task)
      val fmt = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault())
      _statusBanner.value = "Отправка запланирована на ${fmt.format(Date(safeTriggerAt))}"
    }
  }

  fun cancelScheduledMessage(taskId: String) {
    viewModelScope.launch {
      ScheduledMessageWorker.cancelTask(appContext, taskId)
      preferences.removeScheduledMessage(currentUserId, taskId)
      _statusBanner.value = "Отложенное сообщение отменено"
    }
  }

  fun sendScheduledMessageNow(task: ScheduledMessageTask) {
    viewModelScope.launch {
      ScheduledMessageWorker.cancelTask(appContext, task.id)
      val room = (chats.value as? UiState.Success)?.data?.firstOrNull { it.id == task.chatId }
        ?: repository.fetchChatRoomById(task.chatId)
        ?: ChatRoom(
          id = task.chatId,
          chatType = ChatType.DIRECT.name,
          title = task.chatTitle,
          ownerId = currentUserId,
          memberUids = listOf(currentUserId),
          publicRoom = task.publicRoom,
        )
      val key = if (task.encrypt) E2eeCryptoManager.deriveSharedRoomKey(room.id) else null
      val msgType = if (room.parsedType == ChatType.CHANNEL) MessageType.POST else MessageType.TEXT
      val res = repository.sendEncryptedMessage(
        chatRoom = room,
        plaintext = task.text,
        myProfile = myProfile.value,
        messageType = msgType,
        senderType = SenderType.USER,
        sharedKeyBytes = key,
        encrypt = task.encrypt && key != null,
      )
      if (res.isSuccess) {
        preferences.removeScheduledMessage(currentUserId, task.id)
        playMessageSentSoundIfEnabled()
        _statusBanner.value = "Отложенное сообщение отправлено"
      } else {
        ScheduledMessageWorker.scheduleTask(appContext, task)
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Не удалось отправить сообщение"
      }
    }
  }

  fun launchChatGame(gameType: ChatGameType) {
    val chat = selectedChat.value ?: return
    viewModelScope.launch {
      val initialBoard = ChatGameEngine.initialBoardState(gameType)
      val res = repository.createChatGameAndMessage(
        chatRoom = chat,
        gameType = gameType,
        initialBoardState = initialBoard,
        myProfile = myProfile.value,
      )
      if (res.isFailure) {
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Не удалось запустить игру"
      } else {
        playMessageSentSoundIfEnabled()
      }
    }
  }

  fun rematchChatGame(session: ChatGameSession) {
    launchChatGame(session.parsedType)
  }

  fun joinChatGame(gameId: String) {
    val chat = selectedChat.value ?: return
    val game = chatGamesById.value[gameId] ?: return
    viewModelScope.launch {
      val res = repository.joinChatGameSession(chat, game, myProfile.value)
      if (res.isFailure) {
        _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Не удалось присоединиться к игре"
      }
    }
  }

  fun playTicTacToeCell(gameId: String, cellIndex: Int) {
    if (cellIndex !in 0..8) return
    val chat = selectedChat.value ?: return
    val game = chatGamesById.value[gameId] ?: return
    if (game.parsedStatus == ChatGameStatus.FINISHED) return
    val uid = currentUserId
    if (uid.isBlank()) return

    viewModelScope.launch {
      val activeGame = if (game.opponentUid.isBlank() && game.creatorUid != uid) {
        repository.joinChatGameSession(chat, game, myProfile.value).getOrElse { err ->
          _statusBanner.value = err.localizedMessage ?: "Не удалось войти в партию"
          return@launch
        }
      } else {
        game
      }

      val board = ChatGameEngine.normalizeTicTacToeBoard(activeGame.boardState)
      if (board[cellIndex] != '.') return@launch

      val isSinglePlayerSandbox = chat.id.startsWith("local_saved_") ||
        (activeGame.opponentUid.isBlank() && activeGame.creatorUid == uid &&
          board.count { it == 'X' } > board.count { it == 'O' })
      val symbol: Char = when {
        isSinglePlayerSandbox -> {
          val xCount = board.count { it == 'X' }
          val oCount = board.count { it == 'O' }
          if (xCount <= oCount) 'X' else 'O'
        }
        activeGame.creatorUid == uid -> {
          if (activeGame.turnUid.isNotBlank() && activeGame.turnUid != uid && activeGame.opponentUid.isNotBlank()) return@launch
          'X'
        }
        activeGame.opponentUid == uid -> {
          if (activeGame.turnUid.isNotBlank() && activeGame.turnUid != uid) return@launch
          'O'
        }
        else -> return@launch
      }

      val chars = board.toCharArray()
      chars[cellIndex] = symbol
      val nextBoard = String(chars)
      val winChar = ChatGameEngine.checkTicTacToeWinner(nextBoard)
      val isDraw = winChar == null && ChatGameEngine.isTicTacToeFull(nextBoard)
      val nextStatus = if (winChar != null || isDraw) ChatGameStatus.FINISHED else ChatGameStatus.ACTIVE
      val winnerUid = when (winChar) {
        'X' -> activeGame.creatorUid
        'O' -> activeGame.opponentUid.ifBlank { activeGame.creatorUid }
        else -> ""
      }
      val nextTurnUid = when {
        nextStatus == ChatGameStatus.FINISHED -> ""
        symbol == 'X' -> activeGame.opponentUid.ifBlank { activeGame.creatorUid }
        else -> activeGame.creatorUid
      }
      val resultNote = when {
        winChar == 'X' -> "Победа ${activeGame.creatorName.ifBlank { "X" }} (✕)"
        winChar == 'O' -> "Победа ${activeGame.opponentName.ifBlank { "O" }} (◯)"
        isDraw -> "Боевая ничья!"
        else -> ""
      }

      val updates = buildMap<String, Any> {
        put("boardState", nextBoard)
        put("status", nextStatus.name)
        put("turnUid", nextTurnUid)
        if (winnerUid.isNotBlank()) put("winnerUid", winnerUid)
        if (resultNote.isNotBlank()) put("resultNote", resultNote)
      }
      repository.updateChatGameSession(
        chatRoom = chat,
        gameId = activeGame.id,
        updates = updates,
        localSession = activeGame.copy(
          boardState = nextBoard,
          status = nextStatus.name,
          turnUid = nextTurnUid,
          winnerUid = winnerUid,
          resultNote = resultNote,
        ),
      )
    }
  }

  fun playConnect4Column(gameId: String, colIndex: Int) {
    if (colIndex !in 0 until ChatGameEngine.CONNECT4_COLS) return
    val chat = selectedChat.value ?: return
    val game = chatGamesById.value[gameId] ?: return
    if (game.parsedStatus == ChatGameStatus.FINISHED) return
    val uid = currentUserId
    if (uid.isBlank()) return

    viewModelScope.launch {
      val activeGame = if (game.opponentUid.isBlank() && game.creatorUid != uid) {
        repository.joinChatGameSession(chat, game, myProfile.value).getOrElse { err ->
          _statusBanner.value = err.localizedMessage ?: "Не удалось войти в партию"
          return@launch
        }
      } else {
        game
      }

      val norm = ChatGameEngine.normalizeConnect4Board(activeGame.boardState)
      val isSandbox = chat.id.startsWith("local_saved_") ||
        (activeGame.opponentUid.isBlank() && activeGame.creatorUid == uid &&
          norm.count { it == 'R' } > norm.count { it == 'Y' })
      val symbol: Char = when {
        isSandbox -> if (norm.count { it == 'R' } <= norm.count { it == 'Y' }) 'R' else 'Y'
        activeGame.creatorUid == uid -> {
          if (activeGame.turnUid.isNotBlank() && activeGame.turnUid != uid && activeGame.opponentUid.isNotBlank()) return@launch
          'R'
        }
        activeGame.opponentUid == uid -> {
          if (activeGame.turnUid.isNotBlank() && activeGame.turnUid != uid) return@launch
          'Y'
        }
        else -> return@launch
      }

      val moveResult = ChatGameEngine.applyConnect4Move(norm, colIndex, symbol) ?: return@launch
      val nextBoard = moveResult.first
      val winChar = ChatGameEngine.checkConnect4Winner(nextBoard)
      val isDraw = winChar == null && ChatGameEngine.isConnect4Full(nextBoard)
      val nextStatus = if (winChar != null || isDraw) ChatGameStatus.FINISHED else ChatGameStatus.ACTIVE
      val winnerUid = when (winChar) {
        'R' -> activeGame.creatorUid
        'Y' -> activeGame.opponentUid.ifBlank { activeGame.creatorUid }
        else -> ""
      }
      val nextTurnUid = when {
        nextStatus == ChatGameStatus.FINISHED -> ""
        symbol == 'R' -> activeGame.opponentUid.ifBlank { activeGame.creatorUid }
        else -> activeGame.creatorUid
      }
      val resultNote = when {
        winChar == 'R' -> "Победа ${activeGame.creatorName.ifBlank { "Красных" }} 🔴"
        winChar == 'Y' -> "Победа ${activeGame.opponentName.ifBlank { "Жёлтых" }} 🟡"
        isDraw -> "Ничья — поле заполнено!"
        else -> ""
      }

      val updates = buildMap<String, Any> {
        put("boardState", nextBoard)
        put("status", nextStatus.name)
        put("turnUid", nextTurnUid)
        if (winnerUid.isNotBlank()) put("winnerUid", winnerUid)
        if (resultNote.isNotBlank()) put("resultNote", resultNote)
      }
      repository.updateChatGameSession(
        chatRoom = chat,
        gameId = activeGame.id,
        updates = updates,
        localSession = activeGame.copy(
          boardState = nextBoard,
          status = nextStatus.name,
          turnUid = nextTurnUid,
          winnerUid = winnerUid,
          resultNote = resultNote,
        ),
      )
    }
  }

  fun playNimMove(gameId: String, rowIndex: Int, takeCount: Int) {
    val chat = selectedChat.value ?: return
    val game = chatGamesById.value[gameId] ?: return
    if (game.parsedStatus == ChatGameStatus.FINISHED) return
    val uid = currentUserId
    if (uid.isBlank()) return

    viewModelScope.launch {
      val activeGame = if (game.opponentUid.isBlank() && game.creatorUid != uid) {
        repository.joinChatGameSession(chat, game, myProfile.value).getOrElse { err ->
          _statusBanner.value = err.localizedMessage ?: "Не удалось войти в партию"
          return@launch
        }
      } else {
        game
      }

      val isSandbox = chat.id.startsWith("local_saved_") ||
        (activeGame.opponentUid.isBlank() && activeGame.creatorUid == uid)
      if (!isSandbox && activeGame.turnUid.isNotBlank() && activeGame.turnUid != uid) return@launch

      val nextBoard = ChatGameEngine.applyNimMove(activeGame.boardState, rowIndex, takeCount) ?: return@launch
      val finished = ChatGameEngine.isNimFinished(nextBoard)
      val nextStatus = if (finished) ChatGameStatus.FINISHED else ChatGameStatus.ACTIVE
      val winnerUid = if (finished) uid else ""
      val nextTurnUid = when {
        finished -> ""
        activeGame.opponentUid.isBlank() -> activeGame.creatorUid
        uid == activeGame.creatorUid -> activeGame.opponentUid
        else -> activeGame.creatorUid
      }
      val winnerName = if (uid == activeGame.creatorUid) {
        activeGame.creatorName.ifBlank { "Игрок 1" }
      } else {
        activeGame.opponentName.ifBlank { "Игрок 2" }
      }
      val resultNote = if (finished) "Победа $winnerName — забрал последнюю палочку!" else ""

      val updates = buildMap<String, Any> {
        put("boardState", nextBoard)
        put("status", nextStatus.name)
        put("turnUid", nextTurnUid)
        if (winnerUid.isNotBlank()) put("winnerUid", winnerUid)
        if (resultNote.isNotBlank()) put("resultNote", resultNote)
      }
      repository.updateChatGameSession(
        chatRoom = chat,
        gameId = activeGame.id,
        updates = updates,
        localSession = activeGame.copy(
          boardState = nextBoard,
          status = nextStatus.name,
          turnUid = nextTurnUid,
          winnerUid = winnerUid,
          resultNote = resultNote,
        ),
      )
    }
  }

  fun shareVideoToChat(
    chatRoom: ChatRoom,
    video: NovaVideoItem,
    comment: String = "",
    onResult: ((Boolean, String?) -> Unit)? = null,
  ) {
    val text = buildSharedVideoMessageText(video, comment)
    val encrypt = settings.value.encryptMessagesEnabled
    viewModelScope.launch {
      val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
      val key = resolveChatKeyForMutation(chatRoom, dirList)
      val msgType = if (chatRoom.parsedType == ChatType.CHANNEL) MessageType.POST else MessageType.TEXT
      val res = repository.sendEncryptedMessage(
        chatRoom = chatRoom,
        plaintext = text,
        myProfile = myProfile.value,
        messageType = msgType,
        senderType = SenderType.USER,
        sharedKeyBytes = key,
        encrypt = encrypt && key != null,
      )
      if (res.isSuccess) {
        playMessageSentSoundIfEnabled()
        _statusBanner.value = "Видео отправлено в «${chatRoom.title}»"
        onResult?.invoke(true, null)
      } else {
        val err = res.exceptionOrNull()?.localizedMessage ?: "Не удалось отправить видео в чат"
        _statusBanner.value = err
        onResult?.invoke(false, err)
      }
    }
  }

  fun playRpsChoice(gameId: String, choice: ChatGameEngine.RpsChoice) {
    val chat = selectedChat.value ?: return
    val game = chatGamesById.value[gameId] ?: return
    if (game.parsedStatus == ChatGameStatus.FINISHED) return
    val uid = currentUserId
    if (uid.isBlank()) return

    viewModelScope.launch {
      val activeGame = if (game.opponentUid.isBlank() && game.creatorUid != uid) {
        repository.joinChatGameSession(chat, game, myProfile.value).getOrElse { err ->
          _statusBanner.value = err.localizedMessage ?: "Не удалось войти в дуэль"
          return@launch
        }
      } else {
        game
      }
      if (uid != activeGame.creatorUid && uid != activeGame.opponentUid) return@launch

      val nextMoves = activeGame.playerMoves.toMutableMap()
      nextMoves[uid] = choice.code

      var nextStatus = ChatGameStatus.ACTIVE
      var winnerUid = ""
      var resultNote = ""
      val creatorChoice = ChatGameEngine.RpsChoice.fromCode(nextMoves[activeGame.creatorUid])
      val oppUid = activeGame.opponentUid
      val oppChoice = if (oppUid.isNotBlank()) ChatGameEngine.RpsChoice.fromCode(nextMoves[oppUid]) else null

      if (creatorChoice != null && oppChoice != null) {
        nextStatus = ChatGameStatus.FINISHED
        val cmp = ChatGameEngine.compareRps(creatorChoice, oppChoice)
        when {
          cmp > 0 -> {
            winnerUid = activeGame.creatorUid
            resultNote = "${creatorChoice.emoji} побеждает ${oppChoice.emoji} — выиграл(а) ${activeGame.creatorName.ifBlank { "Игрок 1" }}"
          }
          cmp < 0 -> {
            winnerUid = oppUid
            resultNote = "${oppChoice.emoji} побеждает ${creatorChoice.emoji} — выиграл(а) ${activeGame.opponentName.ifBlank { "Игрок 2" }}"
          }
          else -> {
            resultNote = "Ничья: ${creatorChoice.emoji} = ${oppChoice.emoji}"
          }
        }
      } else if (chat.id.startsWith("local_saved_") && activeGame.opponentUid.isBlank()) {
        // Play against built-in bot in Saved Notes
        val botChoice = ChatGameEngine.RpsChoice.entries.random()
        nextMoves["bot_notechat"] = botChoice.code
        nextStatus = ChatGameStatus.FINISHED
        val cmp = ChatGameEngine.compareRps(choice, botChoice)
        when {
          cmp > 0 -> {
            winnerUid = uid
            resultNote = "Вы: ${choice.emoji} vs Бот: ${botChoice.emoji} — Победа!"
          }
          cmp < 0 -> {
            winnerUid = "bot_notechat"
            resultNote = "Вы: ${choice.emoji} vs Бот: ${botChoice.emoji} — Победил бот"
          }
          else -> {
            resultNote = "Ничья: ${choice.emoji} vs ${botChoice.emoji}"
          }
        }
      }

      val finalOpponentUid = if (chat.id.startsWith("local_saved_") && activeGame.opponentUid.isBlank()) "bot_notechat" else activeGame.opponentUid
      val finalOpponentName = if (chat.id.startsWith("local_saved_") && activeGame.opponentUid.isBlank()) "Бот Notechat" else activeGame.opponentName

      val updates = buildMap<String, Any> {
        put("playerMoves", nextMoves)
        put("status", nextStatus.name)
        if (winnerUid.isNotBlank()) put("winnerUid", winnerUid)
        if (resultNote.isNotBlank()) put("resultNote", resultNote)
        if (finalOpponentUid != activeGame.opponentUid) {
          put("opponentUid", finalOpponentUid)
          put("opponentName", finalOpponentName)
        }
      }
      repository.updateChatGameSession(
        chatRoom = chat,
        gameId = activeGame.id,
        updates = updates,
        localSession = activeGame.copy(
          opponentUid = finalOpponentUid,
          opponentName = finalOpponentName,
          playerMoves = nextMoves,
          status = nextStatus.name,
          winnerUid = winnerUid,
          resultNote = resultNote,
        ),
      )
    }
  }

  fun rollDiceDuel(gameId: String) {
    val chat = selectedChat.value ?: return
    val game = chatGamesById.value[gameId] ?: return
    if (game.parsedStatus == ChatGameStatus.FINISHED) return
    val uid = currentUserId
    if (uid.isBlank()) return

    viewModelScope.launch {
      val activeGame = if (game.opponentUid.isBlank() && game.creatorUid != uid) {
        repository.joinChatGameSession(chat, game, myProfile.value).getOrElse { err ->
          _statusBanner.value = err.localizedMessage ?: "Не удалось войти в дуэль"
          return@launch
        }
      } else {
        game
      }
      if (uid != activeGame.creatorUid && uid != activeGame.opponentUid) return@launch
      if (activeGame.playerMoves[uid]?.isNotBlank() == true) return@launch

      val (d1, d2) = ChatGameEngine.rollTwoDice()
      val sum = (d1 + d2).toLong()
      val nextMoves = activeGame.playerMoves.toMutableMap().apply { put(uid, "$d1+$d2") }
      val nextScores = activeGame.playerScores.toMutableMap().apply { put(uid, sum) }

      var nextStatus = ChatGameStatus.ACTIVE
      var winnerUid = ""
      var resultNote = ""
      var finalOppUid = activeGame.opponentUid
      var finalOppName = activeGame.opponentName

      if (chat.id.startsWith("local_saved_") && finalOppUid.isBlank()) {
        val (bd1, bd2) = ChatGameEngine.rollTwoDice()
        val botSum = (bd1 + bd2).toLong()
        finalOppUid = "bot_notechat"
        finalOppName = "Бот Notechat"
        nextMoves[finalOppUid] = "$bd1+$bd2"
        nextScores[finalOppUid] = botSum
      }

      val p1Score = nextScores[activeGame.creatorUid]
      val p2Score = if (finalOppUid.isNotBlank()) nextScores[finalOppUid] else null
      if (p1Score != null && p2Score != null) {
        nextStatus = ChatGameStatus.FINISHED
        when {
          p1Score > p2Score -> {
            winnerUid = activeGame.creatorUid
            resultNote = "${activeGame.creatorName.ifBlank { "Игрок 1" }}: $p1Score > $p2Score — Победа!"
          }
          p2Score > p1Score -> {
            winnerUid = finalOppUid
            resultNote = "${finalOppName.ifBlank { "Игрок 2" }}: $p2Score > $p1Score — Победа!"
          }
          else -> {
            resultNote = "Ничья: $p1Score = $p2Score!"
          }
        }
      }

      val updates = buildMap<String, Any> {
        put("playerMoves", nextMoves)
        put("playerScores", nextScores)
        put("status", nextStatus.name)
        if (winnerUid.isNotBlank()) put("winnerUid", winnerUid)
        if (resultNote.isNotBlank()) put("resultNote", resultNote)
        if (finalOppUid != activeGame.opponentUid) {
          put("opponentUid", finalOppUid)
          put("opponentName", finalOppName)
        }
      }
      repository.updateChatGameSession(
        chatRoom = chat,
        gameId = activeGame.id,
        updates = updates,
        localSession = activeGame.copy(
          opponentUid = finalOppUid,
          opponentName = finalOppName,
          playerMoves = nextMoves,
          playerScores = nextScores,
          status = nextStatus.name,
          winnerUid = winnerUid,
          resultNote = resultNote,
        ),
      )
    }
  }

  fun shareSoloGameScoreInChat(game: NovaMiniGame, score: Int) {
    val chat = selectedChat.value ?: return
    val uid = currentUserId
    if (uid.isBlank()) return
    val cleanScore = score.coerceAtLeast(0).toLong()
    val playerName = (myProfile.value?.displayName ?: "Игрок").ifBlank { "Игрок" }.take(40)
    viewModelScope.launch {
      val existing = chatGamesById.value.values.firstOrNull {
        it.parsedType == ChatGameType.SCORE_CHALLENGE &&
          it.boardState == game.name &&
          it.parsedStatus != ChatGameStatus.FINISHED
      }
      if (existing != null) {
        val nextScores = existing.playerScores.toMutableMap()
        val prevBest = nextScores[uid] ?: 0L
        if (cleanScore > prevBest || uid !in nextScores) {
          nextScores[uid] = maxOf(prevBest, cleanScore)
        }
        val nextMoves = existing.playerMoves.toMutableMap().apply { put(uid, playerName) }
        val res = repository.updateChatGameSession(
          chatRoom = chat,
          gameId = existing.id,
          updates = mapOf(
            "playerScores" to nextScores,
            "playerMoves" to nextMoves,
          ),
          localSession = existing.copy(playerScores = nextScores, playerMoves = nextMoves),
        )
        if (res.isSuccess) {
          _statusBanner.value = "Результат ${game.titleRu} ($cleanScore очк.) обновлён в рейтинге чата!"
        }
      } else {
        val res = repository.createChatGameAndMessage(
          chatRoom = chat,
          gameType = ChatGameType.SCORE_CHALLENGE,
          initialBoardState = game.name,
          myProfile = myProfile.value,
          targetScoreTitle = "Челлендж: ${game.titleRu}",
          initialPlayerMoves = mapOf(uid to playerName),
          initialPlayerScores = mapOf(uid to cleanScore),
          statusOverride = ChatGameStatus.ACTIVE,
        )
        if (res.isSuccess) {
          playMessageSentSoundIfEnabled()
          _statusBanner.value = "Рекорд ${game.titleRu} ($cleanScore очк.) отправлен в чат!"
        } else {
          _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Не удалось отправить рекорд"
        }
      }
    }
  }

  fun publishPublicVideo(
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
    linkedChatId: String = "",
    accentStartArgb: Long,
    accentEndArgb: Long,
    onDone: (Boolean, String?) -> Unit = { _, _ -> },
  ) {
    viewModelScope.launch {
      _isPublishingPublicVideo.value = true
      val res = repository.publishPublicVideo(
        videoId = videoId,
        title = title,
        description = description,
        category = category,
        kind = kind,
        localFile = File(localFilePath),
        durationSec = durationSec,
        channelId = channelId,
        channelTitle = channelTitle,
        channelHandle = channelHandle,
        channelAvatarEmoji = channelAvatarEmoji,
        channelDescription = channelDescription,
        linkedChatId = linkedChatId,
        accentStartArgb = accentStartArgb,
        accentEndArgb = accentEndArgb,
      )
      _isPublishingPublicVideo.value = false
      res.onSuccess {
        _statusBanner.value = if (kind == NovaVideoKind.SHORT) {
          "Короткое видео опубликовано для всех пользователей!"
        } else {
          "Видео опубликовано для всех пользователей!"
        }
        onDone(true, null)
      }.onFailure { err ->
        val msg = err.localizedMessage ?: "Видео сохранено локально (облако недоступно)"
        _statusBanner.value = msg
        onDone(false, msg)
      }
    }
  }

  fun toggleRemoteVideoReaction(videoId: String, targetReaction: NovaVideoReaction) {
    viewModelScope.launch {
      repository.togglePublicVideoReaction(videoId, targetReaction)
    }
  }

  fun recordRemoteVideoView(videoId: String) {
    viewModelScope.launch {
      repository.recordPublicVideoView(videoId)
    }
  }

  fun toggleRemoteChannelSubscription(channelId: String) {
    viewModelScope.launch {
      repository.toggleVideoChannelSubscription(channelId)
    }
  }

  fun deleteRemotePublicVideo(videoId: String) {
    viewModelScope.launch {
      repository.deletePublicVideo(videoId)
    }
  }

  fun observePublicVideoComments(videoId: String): Flow<List<NovaVideoComment>> =
    repository.observePublicVideoComments(videoId)

  fun addPublicVideoComment(
    videoId: String,
    text: String,
    parentCommentId: String = "",
    authorAvatarEmoji: String = "💬",
    onResult: ((Boolean, String?) -> Unit)? = null,
  ) {
    val authorName = myProfile.value?.displayName?.takeIf { it.isNotBlank() } ?: "Пользователь Notechat"
    viewModelScope.launch {
      val res = repository.addPublicVideoComment(
        videoId = videoId,
        authorName = authorName,
        authorAvatarEmoji = authorAvatarEmoji,
        text = text,
        parentCommentId = parentCommentId,
      )
      res.onSuccess {
        onResult?.invoke(true, null)
      }.onFailure { err ->
        onResult?.invoke(false, err.localizedMessage ?: "Не удалось отправить комментарий")
      }
    }
  }

  fun togglePublicVideoCommentLike(videoId: String, commentId: String) {
    viewModelScope.launch {
      repository.togglePublicVideoCommentLike(videoId, commentId)
    }
  }

  fun deletePublicVideoComment(videoId: String, commentId: String) {
    viewModelScope.launch {
      repository.deletePublicVideoComment(videoId, commentId)
    }
  }

  fun clearBanner() {
    _statusBanner.value = null
  }

  private fun <T> Flow<T>.toUiStateFlow(label: String): Flow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = unwrapFirestoreError(error)
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Error observing $label", root)
        emit(UiState.Error(root.message ?: "Ошибка синхронизации ($label)"))
      }

  private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
    generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()

  companion object {
    private const val TAG = "NovaViewModel"
    const val SPEAK_AI_DRAFT_KEY = "zavqon_ai_draft"
    const val ZAVQON_AI_DRAFT_KEY = SPEAK_AI_DRAFT_KEY
  }
}

private data class SearchExtraInputs(
  val prefs: NovaSettingsState,
  val directAliases: Map<String, String>,
  val chatPrefs: Map<String, PrivateUserDoc>,
  val chatDrafts: Map<String, String>,
)

private data class SearchInputs(
  val query: String,
  val filterCategory: SearchFilterCategory,
  val chatsState: UiState<List<ChatRoom>>,
  val directoryState: UiState<List<DirectoryProfile>>,
  val peerMap: Map<String, DirectoryProfile>,
  val prefs: NovaSettingsState,
  val directAliases: Map<String, String>,
  val chatPrefs: Map<String, PrivateUserDoc>,
  val chatDrafts: Map<String, String>,
)

object NovaSearchMatcher {
  fun filterChats(
    chats: List<ChatRoom>,
    directory: List<DirectoryProfile>,
    currentUserId: String,
    query: String,
  ): List<ChatRoom> = filterChats(
    chats = chats,
    peerMap = directory.associateBy { it.userId },
    currentUserId = currentUserId,
    query = query,
  )

  fun filterChats(
    chats: List<ChatRoom>,
    peerMap: Map<String, DirectoryProfile>,
    currentUserId: String,
    query: String,
  ): List<ChatRoom> = filterChats(
    chats = chats,
    peerMap = peerMap,
    currentUserId = currentUserId,
    query = query,
    directAliases = emptyMap(),
    chatDrafts = emptyMap(),
    chatPrefs = emptyMap(),
  )

  fun filterChats(
    chats: List<ChatRoom>,
    peerMap: Map<String, DirectoryProfile>,
    currentUserId: String,
    query: String,
    directAliases: Map<String, String>,
    chatDrafts: Map<String, String> = emptyMap(),
    chatPrefs: Map<String, PrivateUserDoc> = emptyMap(),
    activeOnly: Boolean = false,
  ): List<ChatRoom> {
    val rawQ = query.trim()
    if (rawQ.isEmpty()) {
      return if (activeOnly) chats.filter { chatPrefs[it.id]?.archived != true } else chats
    }
    val low = rawQ.lowercase()
    val isAiAliasQuery = low.contains("zawqon") || low.contains("zavqon") || low.contains("speakai") || low.contains("speak ai")
    val q = if (low.contains("zawqon")) rawQ.replace("zawqon", "zavqon", ignoreCase = true) else rawQ
    val cleanHandle = q.removePrefix("@")
    val matched = chats.filter { room ->
      if (activeOnly && chatPrefs[room.id]?.archived == true) return@filter false
      val otherUids = room.memberUids.filter { it != currentUserId }
      val peerProfiles = otherUids.mapNotNull { peerMap[it] }
      val aliasMatch = otherUids.any { uid ->
        directAliases[uid]?.contains(q, ignoreCase = true) == true
      }
      val draftMatch = chatDrafts[room.id]?.contains(q, ignoreCase = true) == true
      (isAiAliasQuery && room.parsedType == ChatType.AI) ||
        aliasMatch ||
        draftMatch ||
        room.title.contains(q, ignoreCase = true) ||
        room.title.contains(rawQ, ignoreCase = true) ||
        room.username.contains(cleanHandle, ignoreCase = true) ||
        room.displayUsername.contains(q, ignoreCase = true) ||
        room.description.contains(q, ignoreCase = true) ||
        room.lastMessagePreview.contains(q, ignoreCase = true) ||
        room.lastMessageSenderName.contains(q, ignoreCase = true) ||
        peerProfiles.any {
          it.displayName.contains(q, ignoreCase = true) ||
            it.username.contains(cleanHandle, ignoreCase = true) ||
            it.novaId.contains(q, ignoreCase = true) ||
            it.customStatus.contains(q, ignoreCase = true)
        }
    }
    return matched.sortedWith(
      compareBy<ChatRoom> { chatPrefs[it.id]?.archived == true }
        .thenByDescending { room ->
          val otherUid = room.memberUids.firstOrNull { it != currentUserId }
          val peer = otherUid?.let { peerMap[it] }
          val alias = otherUid?.let { directAliases[it] }.orEmpty()
          val titleMatched = room.title.startsWith(q, ignoreCase = true) ||
            alias.startsWith(q, ignoreCase = true) ||
            (peer?.displayName?.startsWith(q, ignoreCase = true) == true)
          if (titleMatched) 1 else 0
        }
        .thenByDescending { it.updatedAt?.toDate()?.time ?: 0L },
    )
  }

  fun filterContacts(
    directory: List<DirectoryProfile>,
    currentUserId: String,
    query: String,
  ): List<DirectoryProfile> {
    val q = query.trim()
    if (q.isEmpty()) return emptyList()
    val cleanHandle = q.removePrefix("@")
    return directory.filter { profile ->
      profile.userId != currentUserId &&
        (profile.displayName.contains(q, ignoreCase = true) ||
          profile.username.contains(cleanHandle, ignoreCase = true) ||
          profile.novaId.contains(q, ignoreCase = true) ||
          profile.bio.contains(q, ignoreCase = true))
    }
  }

  fun matchesCategory(message: DecryptedMessage, category: SearchFilterCategory): Boolean {
    val raw = message.raw
    val msgType = MessageType.fromRaw(raw.messageType)
    return when (category) {
      SearchFilterCategory.ALL -> true
      SearchFilterCategory.MESSAGES -> msgType == MessageType.TEXT || msgType == MessageType.POST
      SearchFilterCategory.MEDIA -> msgType == MessageType.IMAGE || msgType == MessageType.VIDEO || msgType == MessageType.VIDEO_NOTE || raw.isGifMessage
      SearchFilterCategory.VOICE -> msgType == MessageType.VOICE
      SearchFilterCategory.FILES -> msgType == MessageType.FILE
      SearchFilterCategory.POLLS -> msgType == MessageType.POLL
      SearchFilterCategory.LINKS -> containsLink(message.text) || containsLink(raw.replyToPreview)
    }
  }

  private val linkRegex = Regex("(https?://|www\\.|nova\\.me/)\\S+", RegexOption.IGNORE_CASE)

  private fun containsLink(text: String): Boolean = text.isNotBlank() && linkRegex.containsMatchIn(text)

  fun matchesMessage(
    message: DecryptedMessage,
    query: String,
    category: SearchFilterCategory = SearchFilterCategory.ALL,
  ): Boolean {
    if (!matchesCategory(message, category)) return false
    val q = query.trim()
    if (q.isEmpty()) return category != SearchFilterCategory.ALL
    val raw = message.raw
    val searchableText = if (MessageType.fromRaw(raw.messageType) == MessageType.POLL) {
      val pollMeta = NovaPollMetadataCodec.decode(message.text)
      buildString {
        append(NovaPollMetadataCodec.displayQuestion(message.text, raw.pollQuestion))
        if (pollMeta.quizExplanation.isNotBlank()) {
          append(' ').append(pollMeta.quizExplanation)
        }
      }
    } else {
      message.text
    }
    return searchableText.contains(q, ignoreCase = true) ||
      raw.pollQuestion.contains(q, ignoreCase = true) ||
      raw.pollOptions.any { it.contains(q, ignoreCase = true) } ||
      raw.replyToPreview.contains(q, ignoreCase = true) ||
      raw.mediaFileName.contains(q, ignoreCase = true) ||
      raw.senderName.contains(q, ignoreCase = true) ||
      raw.senderNovaId.contains(q, ignoreCase = true)
  }
}

object NotechatChatExporter {
  fun export(
    room: ChatRoom,
    messages: List<DecryptedMessage>,
    asJson: Boolean,
  ): String {
    val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
    val readableFmt = SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault())
    val ordered = messages.sortedBy { it.raw.createdAt?.toDate()?.time ?: 0L }
    if (asJson) {
      val msgArr = JSONArray()
      ordered.forEach { dec ->
        val m = dec.raw
        val ts = m.createdAt?.toDate()?.time ?: 0L
        val isPoll = MessageType.fromRaw(m.messageType) == MessageType.POLL
        val pollMeta = if (isPoll) NovaPollMetadataCodec.decode(dec.text) else null
        val displayText = if (isPoll) {
          NovaPollMetadataCodec.displayQuestion(dec.text, m.pollQuestion)
        } else {
          dec.text
        }
        msgArr.put(
          JSONObject().apply {
            put("id", m.id)
            put("senderId", m.senderId)
            put("senderName", m.senderName.ifBlank { "Участник" })
            put("messageType", m.messageType)
            put("text", displayText)
            put("timestampMs", ts)
            if (ts > 0L) put("timestampIso", isoFmt.format(Date(ts)))
            put("encrypted", m.encrypted)
            put("edited", m.edited)
            if (m.replyToMessageId.isNotBlank()) put("replyToMessageId", m.replyToMessageId)
            if (m.forwardedFromName.isNotBlank()) put("forwardedFromName", m.forwardedFromName)
            if (m.mediaFileName.isNotBlank()) put("mediaFileName", m.mediaFileName)
            if (m.pollQuestion.isNotBlank() || isPoll) {
              put("pollQuestion", NovaPollMetadataCodec.displayQuestion(dec.text, m.pollQuestion))
              put("pollOptions", JSONArray(m.pollOptions))
              put("pollTotalVotes", m.totalPollVotes())
              if (pollMeta != null) {
                put("pollAnonymous", pollMeta.isAnonymous)
                put("pollClosed", pollMeta.isClosed)
                if (pollMeta.isQuiz) put("pollQuizCorrectIndex", pollMeta.quizCorrectIndex)
              }
              val countsObj = JSONObject()
              m.pollOptions.forEachIndexed { idx, opt ->
                val count = m.optionVoteCount(idx)
                countsObj.put(opt, count)
              }
              put("pollVoteCounts", countsObj)
            }
          },
        )
      }
      return JSONObject().apply {
        put("app", "Notechat")
        put("exportedAtIso", isoFmt.format(Date()))
        put("chatId", room.id)
        put("chatType", room.chatType)
        put("title", room.title.ifBlank { "Чат Notechat" })
        put("messageCount", ordered.size)
        put("messages", msgArr)
      }.toString(2)
    }

    return buildString {
      append("Notechat — Экспорт истории чата\n")
      append("Чат: ${room.title.ifBlank { "Чат Notechat" }} (${room.parsedType.labelRu})\n")
      append("Экспортировано: ${readableFmt.format(Date())}\n")
      append("Сообщений: ${ordered.size}\n")
      append("=".repeat(44)).append('\n')
      ordered.forEach { dec ->
        val m = dec.raw
        val timeLabel = m.createdAt?.toDate()?.let { readableFmt.format(it) } ?: "—"
        val sender = m.senderName.ifBlank { "Участник" }
        append("[$timeLabel] $sender")
        if (m.forwardedFromName.isNotBlank()) {
          append(" (переслано от ${m.forwardedFromName})")
        }
        append(": ")
        if (m.isGifMessage) {
          append("[GIF] ${dec.text}")
        } else {
          when (MessageType.fromRaw(m.messageType)) {
            MessageType.POLL -> {
              val pollMeta = NovaPollMetadataCodec.decode(dec.text)
              val q = NovaPollMetadataCodec.displayQuestion(dec.text, m.pollQuestion)
              val totalVotes = m.totalPollVotes()
              val tagList = buildList {
                add(if (pollMeta.isQuiz) "Викторина" else "Опрос")
                if (pollMeta.isAnonymous) add("Анонимный")
                if (pollMeta.isClosed) add("Завершён")
              }
              val optsSummary = m.pollOptions.mapIndexed { idx, opt ->
                val c = m.optionVoteCount(idx)
                val pct = if (totalVotes > 0) (c * 100) / totalVotes else 0
                "$opt — $pct% ($c)"
              }.joinToString(" | ")
              append("[${tagList.joinToString(", ")}] $q ($optsSummary)")
            }
            MessageType.GAME -> append("[Мини-игра] ${dec.text}")
            MessageType.VOICE -> append("[Голосовое сообщение] ${dec.text}")
            MessageType.VIDEO_NOTE -> append("[Видеокружок] ${dec.text}")
            MessageType.IMAGE -> append("[Фото] ${dec.text}")
            MessageType.VIDEO -> append("[Видео] ${dec.text}")
            MessageType.FILE -> append("[Файл: ${m.mediaFileName.ifBlank { "вложение" }}] ${dec.text}")
            MessageType.STICKER -> append(NovaStickerPackShareCodec.formatPreview(m.stickerId, dec.text))
            else -> append(dec.text)
          }
        }
        if (m.edited) append(" (ред.)")
        append('\n')
      }
    }
  }

  fun exportEncryptedZip(
    room: ChatRoom,
    messages: List<DecryptedMessage>,
    password: String,
  ): ByteArray {
    val json = export(room, messages, asJson = true)
    val txt = export(room, messages, asJson = false)
    return E2eeCryptoManager.exportEncryptedChatArchiveZip(
      chatId = room.id,
      chatTitle = room.title.ifBlank { "Чат Notechat" },
      historyJson = json,
      historyTxt = txt,
      messageCount = messages.size,
      password = password,
    )
  }
}
