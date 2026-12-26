package com.example

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.NovaLocalChatHistoryCache
import com.example.data.local.NovaPreferences
import com.example.data.local.NovaSettingsState
import com.example.data.model.BubbleTailStyle
import com.example.data.model.CallStatus
import com.example.data.model.ChatBubbleAccent
import com.example.data.model.ChatMessage
import com.example.data.model.ChatNotificationAlertProfile
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.DecryptedMessage
import com.example.data.model.DirectoryProfile
import com.example.data.model.GlobalSearchResults
import com.example.data.model.MessageType
import com.example.data.model.MusicEqPreset
import com.example.data.model.MusicTrackSource
import com.example.data.model.NotificationAlertTone
import com.example.data.model.NovaCallSession
import com.example.data.model.NovaGroupCallMeshCoordinator
import com.example.data.model.NovaMusicPlayerState
import com.example.data.model.NovaMusicTrack
import com.example.data.model.NovaSelfDestructFormatter
import com.example.data.model.PROFILE_INTEREST_TAGS
import com.example.data.model.SearchFilterCategory
import com.example.data.model.SelfDestructTimerPreset
import com.example.data.model.UiState
import com.example.data.model.VibrationPatternPreset
import com.example.data.remote.NovaNotifications
import com.example.data.repository.AiStreamState
import com.example.minigames.NeonSimonLogic
import com.example.minigames.Word5LetterState
import com.example.minigames.WordPuzzle5Logic
import com.example.performance.NovaBitmapDecoder
import com.example.performance.NovaCacheAnalyzer
import com.example.performance.NovaMediaThumbCache
import com.example.performance.NovaOptimizationReport
import com.example.performance.NovaPerformanceOptimizer
import com.example.security.AppSigningInfo
import com.example.security.E2eeCryptoManager
import com.example.security.NovaQrContactCodec
import com.example.security.NovaSecureWipeEngine
import com.example.security.ParsedQrContact
import com.example.ui.components.AnalyticsPeriod
import com.example.ui.components.AnimatedMessageReveal
import com.example.ui.components.ChatAnalyticsDashboardDialog
import com.example.ui.components.ConsoleCommandProcessor
import com.example.ui.components.ConsoleCommandResult
import com.example.ui.components.ConsoleCommandSnapshot
import com.example.ui.components.ContactQrShareAndScanDialog
import com.example.ui.components.CropAspectMode
import com.example.ui.components.EditorPoint
import com.example.ui.components.EditorStickerStamp
import com.example.ui.components.EditorStroke
import com.example.ui.components.EditorTextOverlay
import com.example.ui.components.GifCategory
import com.example.ui.components.NovaAnalyticsEngine
import com.example.ui.components.NovaCallOverlayDialog
import com.example.ui.components.NovaGifCatalog
import com.example.ui.components.NovaMusicPlayerSheet
import com.example.ui.components.PhotoEditorEngine
import com.example.ui.components.PhotoFilterPreset
import com.example.ui.components.StickerPickerSheetContent
import com.example.ui.components.UserQuickActionsSheet
import com.example.minigames.MiniGameDescriptor
import com.example.minigames.MiniGamesFrameworkHost
import com.example.minigames.rememberMiniGameManager
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.ChatsHomeScreen
import com.example.ui.screens.EmployeeConsoleScreen
import com.example.ui.screens.FeaturesShowcaseScreen
import com.example.ui.screens.MiniGamesScreen
import com.example.ui.screens.ProfileAndIdScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ZavqonAiScreen
import com.example.ui.theme.NovaTheme
import com.example.ui.viewmodel.NovaSearchMatcher
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import java.util.Date
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NovaExpandedFeaturesTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun photoEditorEngineAppliesFilterCropRotateDrawTextAndSticker() {
    val src = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888).apply {
      eraseColor(AndroidColor.rgb(220, 40, 40))
    }

    val rendered = PhotoEditorEngine.applyCropRotateAndOverlays(
      source = src,
      filter = PhotoFilterPreset.BW,
      cropAspect = CropAspectMode.SQUARE,
      rotationDegrees = 90,
      strokes = listOf(
        EditorStroke(
          points = listOf(EditorPoint(0.2f, 0.2f), EditorPoint(0.8f, 0.8f)),
          colorArgb = 0xFF06B6D4L,
          widthFactor = 0.02f,
        ),
      ),
      texts = listOf(
        EditorTextOverlay(text = "NOVA", xFrac = 0.5f, yFrac = 0.5f, withPillBackground = true),
      ),
      stickers = listOf(
        EditorStickerStamp(emoji = "🔥", xFrac = 0.3f, yFrac = 0.3f),
      ),
    )

    // After rotating 120x80 by 90 deg -> 80x120; center-cropping 1:1 -> 80x80
    assertEquals(80, rendered.width)
    assertEquals(80, rendered.height)

    // Corner pixel without overlays should be grayscale from BW filter
    val px = rendered.getPixel(4, 4)
    val r = AndroidColor.red(px)
    val g = AndroidColor.green(px)
    val b = AndroidColor.blue(px)
    assertTrue("Expected near-grayscale channels after BW filter, got ($r,$g,$b)", kotlin.math.abs(r - g) <= 2 && kotlin.math.abs(g - b) <= 2)
  }

  @Test
  fun mediaCacheBitmapDecoderAndCacheAnalyzerWork() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    assertEquals(4, NovaBitmapDecoder.calculateInSampleSize(4000, 3000, 1000))
    assertEquals(1, NovaBitmapDecoder.calculateInSampleSize(800, 600, 1000))

    NovaMediaThumbCache.clear()
    NovaMediaThumbCache.configure(memoryClassMb = 256, isLowRam = false, preferRgb565 = true)
    val thumb = Bitmap.createBitmap(64, 64, Bitmap.Config.RGB_565)
    NovaMediaThumbCache.putByKey("test_thumb_1", thumb)
    assertNotNull(NovaMediaThumbCache.getByKey("test_thumb_1"))
    assertTrue(NovaMediaThumbCache.currentSizeKb() >= 1)

    val tempCacheFile = File(app.cacheDir, "temp_media_test.jpg").apply {
      writeBytes(ByteArray(2048) { 7 })
    }
    val wallpapersDir = File(app.filesDir, "chat_wallpapers").apply { mkdirs() }
    val wallpaperFile = File(wallpapersDir, "wallpaper_custom.jpg").apply {
      writeBytes(ByteArray(1024) { 3 })
    }

    val before = NovaCacheAnalyzer.inspect(app)
    assertTrue(before.imagesBytes >= 2048L)
    assertTrue(before.wallpaperBytes >= 1024L)

    val freed = NovaCacheAnalyzer.smartClearMediaCache(app, keepWallpapers = true)
    assertTrue(freed >= 2048L)
    assertFalse(tempCacheFile.exists())
    assertTrue("Custom wallpapers must be preserved during smart cleanup", wallpaperFile.exists())
    assertNull(NovaMediaThumbCache.getByKey("test_thumb_1"))
  }

  @Test
  fun searchFiltersRecentSearchesProfileInterestsAndGameScoresPersist() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val prefs = NovaPreferences(app)

    // 1. Search category matcher
    val photoMsg = DecryptedMessage(raw = ChatMessage(id = "p1", messageType = MessageType.IMAGE.name), text = "Фото")
    val voiceMsg = DecryptedMessage(raw = ChatMessage(id = "v1", messageType = MessageType.VOICE.name), text = "Голос")
    val pollMsg = DecryptedMessage(raw = ChatMessage(id = "q1", messageType = MessageType.POLL.name), text = "Опрос")
    val linkMsg = DecryptedMessage(raw = ChatMessage(id = "l1", messageType = MessageType.TEXT.name), text = "Открой https://nova.app")

    assertTrue(NovaSearchMatcher.matchesCategory(photoMsg, SearchFilterCategory.MEDIA))
    assertFalse(NovaSearchMatcher.matchesCategory(voiceMsg, SearchFilterCategory.MEDIA))
    assertTrue(NovaSearchMatcher.matchesCategory(voiceMsg, SearchFilterCategory.VOICE))
    assertTrue(NovaSearchMatcher.matchesCategory(pollMsg, SearchFilterCategory.POLLS))
    assertTrue(NovaSearchMatcher.matchesCategory(linkMsg, SearchFilterCategory.LINKS))

    // 2. Recent searches
    val uid = "u_me"
    prefs.clearRecentSearches(uid)
    prefs.addRecentSearch(uid, "проект")
    prefs.addRecentSearch(uid, "музыка")
    prefs.addRecentSearch(uid, "проект")
    assertEquals(listOf("проект", "музыка"), prefs.recentSearchesFlow(uid).first())
    prefs.removeRecentSearch(uid, "музыка")
    assertEquals(listOf("проект"), prefs.recentSearchesFlow(uid).first())

    // 3. Bubble geometry preferences
    prefs.setDefaultBubbleCornerRadiusDp(24)
    prefs.setDefaultBubbleTailStyle(BubbleTailStyle.TELEGRAM_CURVE)
    prefs.setDefaultBubbleGradientAngleDeg(90)
    val settings = prefs.settingsFlow.first()
    assertEquals(24, settings.defaultBubbleCornerRadiusDp)
    assertEquals(BubbleTailStyle.TELEGRAM_CURVE, settings.defaultBubbleTailStyle)
    assertEquals(90, settings.defaultBubbleGradientAngleDeg)

    // 4. Profile interests & mini-game best scores
    val chosen = PROFILE_INTEREST_TAGS.take(3)
    prefs.setProfileInterests(uid, chosen)
    assertEquals(chosen, prefs.profileInterestsFlow(uid).first())

    prefs.recordMiniGameScore(uid, "WORD5", 120)
    prefs.recordMiniGameScore(uid, "WORD5", 85)
    assertEquals(120, prefs.miniGameBestScoresFlow(uid).first()["WORD5"])
  }

  @Test
  fun wordPuzzle5AndNeonSimonLogicAndTenGameLobbyWork() {
    val eval = WordPuzzle5Logic.evaluateGuess(target = "МЕЧТА", guess = "МАЯКИ")
    assertEquals(Word5LetterState.CORRECT, eval[0]) // М == М
    assertEquals(Word5LetterState.PRESENT, eval[1]) // А exists at index 4
    assertEquals(Word5LetterState.ABSENT, eval[2])

    assertTrue(NeonSimonLogic.isPrefixMatch(listOf(0, 2, 3), listOf(0, 2)))
    assertFalse(NeonSimonLogic.isPrefixMatch(listOf(0, 2, 3), listOf(0, 1)))

    composeRule.setContent {
      NovaTheme {
        MiniGamesScreen(
          persistedBestScores = mapOf("WORD5" to 180, "SIMON" to 90),
          onPersistBestScore = { _, _ -> },
        )
      }
    }

    composeRule.waitForIdle()
    // MiniGamesScreen now opens directly on the Games Menu lobby
    composeRule.onNodeWithTag("mini_games_rank_card").assertIsDisplayed()

    // Open "5 Букв" and "Неон-Саймон" tabs
    composeRule.onNodeWithTag("mini_game_lobby_card_WORD5").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("game_word5_reset").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("game_word5_key_М").performScrollTo().performClick()
    composeRule.onNodeWithTag("game_word5_backspace").performScrollTo().performClick()

    composeRule.onNodeWithTag("game_tab_SIMON").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("game_simon_start").performScrollTo().assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("simon_pad_0").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun chatsHomeSearchFiltersAndRecentHistoryWork() {
    var activeFilter by mutableStateOf(SearchFilterCategory.ALL)
    var recents by mutableStateOf(listOf("договор", "плейлист"))
    var query by mutableStateOf("привет")

    composeRule.setContent {
      NovaTheme {
        ChatsHomeScreen(
          currentUserId = "u_me",
          myProfile = DirectoryProfile(userId = "u_me", displayName = "Илья"),
          chatsState = UiState.Success(emptyList()),
          directoryState = UiState.Success(emptyList()),
          chatPrefs = emptyMap(),
          selectedChatId = null,
          searchQuery = query,
          globalSearchResults = GlobalSearchResults(query = query, filterCategory = activeFilter),
          onSearchQueryChange = { query = it },
          onSelectChat = {},
          onOpenMessageResult = { _, _ -> },
          onOpenDirectWith = {},
          onCreateGroupOrChannel = { _, _, _, _, _, _, _ -> },
          onOpenProfile = {},
          searchFilterCategory = activeFilter,
          onSelectSearchFilter = { activeFilter = it },
          recentSearches = recents,
          onUseRecentSearch = { query = it },
          onRemoveRecentSearch = { item -> recents = recents - item },
          onClearRecentSearches = { recents = emptyList() },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("search_filter_chip_MEDIA").assertIsDisplayed().performClick()
    assertEquals(SearchFilterCategory.MEDIA, activeFilter)

    // Clear query -> recent searches appear when filter is non-ALL (isSearching == true)
    query = ""
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("recent_searches_panel").assertIsDisplayed()
    composeRule.onNodeWithTag("recent_search_chip_0").performClick()
    assertEquals("договор", query)

    query = ""
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("clear_recent_searches_button").performClick()
    assertTrue(recents.isEmpty())
  }

  @Test
  fun settingsBubbleCustomizationPreviewAndCacheBreakdownWork() {
    var state by mutableStateOf(NovaSettingsState())
    var smartCleared = false
    var historyCleared = false

    var showConsole by mutableStateOf(false)

    composeRule.setContent {
      NovaTheme {
        if (!showConsole) {
          SettingsScreen(
            settings = state,
            onSetThemeMode = {},
            onSetNotificationsEnabled = {},
            onSetCompactMessages = {},
            onSetPasscode = {},
            onDisablePasscode = {},
            onLockNow = {},
            onRotateE2eeKeys = {},
            onOpenFeatures = {},
            onSignOut = {},
            onSetDefaultBubbleCornerRadiusDp = { state = state.copy(defaultBubbleCornerRadiusDp = it) },
            onSetDefaultBubbleTailStyle = { state = state.copy(defaultBubbleTailStyle = it) },
            onSetDefaultBubbleGradientAngleDeg = { state = state.copy(defaultBubbleGradientAngleDeg = it) },
            onSetDefaultBubbleAccent = { state = state.copy(defaultBubbleAccent = it) },
            onOpenConsole = { showConsole = true },
          )
        } else {
          EmployeeConsoleScreen(
            myProfile = DirectoryProfile(userId = "u_me", displayName = "Я"),
            directoryState = UiState.Success(emptyList()),
            chatsState = UiState.Success(emptyList()),
            reportsState = UiState.Success(emptyList()),
            blockedUsers = emptyList(),
            onSwitchToStandardMode = { showConsole = false },
            onOpenZavqonAi = {},
            onInspectUser = {},
            onResolveReport = { _, _, _ -> },
            onUnblockUser = {},
            onResetPasswordVerification = {},
            onClearSearchHistory = { historyCleared = true },
            onSmartClearCache = { smartCleared = true },
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_live_bubble_preview"))
    composeRule.onNodeWithTag("settings_live_bubble_preview").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("bubble_tail_style_TELEGRAM_CURVE"))
    composeRule.onNodeWithTag("bubble_tail_style_TELEGRAM_CURVE").performScrollTo().performClick()
    assertEquals(BubbleTailStyle.TELEGRAM_CURVE, state.defaultBubbleTailStyle)

    composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("bubble_gradient_angle_90"))
    composeRule.onNodeWithTag("bubble_gradient_angle_90").performScrollTo().performClick()
    assertEquals(90, state.defaultBubbleGradientAngleDeg)

    composeRule.onNodeWithTag("settings_open_console_button").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("employee_console_list").performScrollToNode(hasTestTag("settings_cache_breakdown_card"))
    composeRule.onNodeWithTag("settings_cache_breakdown_card").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("employee_console_list").performScrollToNode(hasTestTag("settings_smart_clear_cache_button"))
    composeRule.onNodeWithTag("settings_smart_clear_cache_button").performScrollTo().performClick()
    assertTrue(smartCleared)

    composeRule.onNodeWithTag("employee_console_list").performScrollToNode(hasTestTag("settings_clear_search_history_button"))
    composeRule.onNodeWithTag("settings_clear_search_history_button").performScrollTo().performClick()
    assertTrue(historyCleared)
  }

  @Test
  fun profileStatsInterestsGroupCallsAndMusicPlayerEnhancementsWork() {
    var updatedInterests by mutableStateOf(listOf(PROFILE_INTEREST_TAGS.first()))
    var groupCallStarted = false
    var openedActiveCall = false
    var selectedEq by mutableStateOf(MusicEqPreset.BALANCED)
    var sleepMins by mutableStateOf<Int?>(null)
    var screenMode by mutableStateOf("PROFILE")

    val groupRoom = ChatRoom(
      id = "grp_call",
      chatType = ChatType.GROUP.name,
      title = "Команда Дизайна",
      ownerId = "u_me",
      memberUids = listOf("u_me", "u_alice", "u_bob"),
    )
    val activeCall = NovaCallSession(
      id = "call_grp_1",
      callerUid = "u_alice",
      callerName = "Алиса",
      calleeUid = "u_me",
      calleeName = "Команда Дизайна",
      chatId = "grp_call",
      chatTitle = "Команда Дизайна",
      groupCall = true,
      memberUids = listOf("u_me", "u_alice", "u_bob"),
      activeParticipantUids = listOf("u_alice"),
      activeParticipantNames = mapOf("u_alice" to "Алиса", "u_me" to "Илья"),
      status = CallStatus.ACTIVE.name,
    )
    val demoTrack = NovaMusicTrack(
      id = "trk_1",
      title = "Midnight Synth",
      artist = "Nova FM",
      durationMs = 195_000L,
      source = MusicTrackSource.LOCAL_FILE,
    )

    composeRule.setContent {
      NovaTheme {
        when (screenMode) {
          "PROFILE" -> ProfileAndIdScreen(
            profile = DirectoryProfile(userId = "u_me", novaId = "ID-1010", displayName = "Илья"),
            isUploadingAvatar = false,
            onSelectStatus = {},
            onSaveProfile = { _, _ -> },
            onSelectPreset = {},
            onUploadAvatarUri = {},
            profileInterests = updatedInterests,
            onUpdateProfileInterests = { updatedInterests = it },
            chatsCount = 12,
            miniGamesTotalScore = 820,
          )
          "GROUP_CHAT" -> ChatRoomScreen(
            chatRoom = groupRoom,
            currentUserId = "u_me",
            messagesState = UiState.Success(emptyList()),
            commentsState = UiState.Success(emptyList()),
            activeCommentMessage = null,
            aiStreamState = AiStreamState.Idle,
            chatPref = null,
            compactMode = false,
            showBackButton = true,
            onBack = {},
            onSendMessage = {},
            onSendSticker = { _, _, _ -> },
            onToggleReaction = { _, _ -> },
            onOpenComments = {},
            onSendComment = {},
            onToggleMute = {},
            onUpdateChatNotificationDetails = { _, _, _ -> },
            activeGroupCall = activeCall,
            onStartOrJoinGroupCall = { groupCallStarted = true },
            onOpenActiveGroupCall = { openedActiveCall = true },
          )
          "CALL_OVERLAY" -> NovaCallOverlayDialog(
            call = activeCall.copy(activeParticipantUids = listOf("u_alice", "u_me")),
            currentUserId = "u_me",
            elapsedSec = 42L,
            isSpeakerOn = false,
            onAccept = {},
            onEndOrDecline = {},
            onToggleMic = {},
            onToggleSpeaker = {},
          )
          "MUSIC" -> NovaMusicPlayerSheet(
            playerState = NovaMusicPlayerState(
              activeTrack = demoTrack,
              isPlaying = true,
              eqPreset = selectedEq,
              sleepTimerRemainingSec = sleepMins?.times(60) ?: 0,
            ),
            localTracks = listOf(demoTrack),
            chatAudioTracks = emptyList(),
            playlists = emptyList(),
            favoriteTrackIds = emptySet(),
            onPlayTrack = { _, _ -> },
            onTogglePlayPause = {},
            onPrevious = {},
            onNext = {},
            onSeekFraction = {},
            onCycleSpeed = {},
            onToggleShuffle = {},
            onCycleRepeat = {},
            onToggleFavorite = {},
            onImportAudioFiles = {},
            onRemoveLocalTrack = {},
            onCreatePlaylist = { _, _ -> },
            onToggleTrackInPlaylist = { _, _ -> },
            onDeletePlaylist = {},
            availableChats = listOf(groupRoom),
            onSelectEqPreset = { selectedEq = it },
            onSetSleepTimerMinutes = { sleepMins = it },
            onToggleStopAfterTrack = {},
            onShareTrackToChat = { _, _ -> },
            onDismiss = {},
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("profile_stats_achievements_card"))
    composeRule.onNodeWithTag("profile_stats_achievements_card").assertIsDisplayed()
    composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("profile_interests_card"))
    composeRule.onNodeWithTag("profile_interests_card").assertIsDisplayed()
    composeRule.onNodeWithTag("profile_interest_chip_1").performClick()
    assertTrue(PROFILE_INTEREST_TAGS[1] in updatedInterests)

    screenMode = "GROUP_CHAT"
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chat_group_call_button").assertIsDisplayed().performClick()
    assertTrue(groupCallStarted)
    composeRule.onNodeWithTag("active_group_call_banner").assertIsDisplayed()
    composeRule.onNodeWithTag("active_group_call_join_button").performClick()
    assertFalse(openedActiveCall) // activeCall only had u_alice so joining triggers startOrJoinGroupCall

    screenMode = "CALL_OVERLAY"
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("group_call_participants_panel").assertIsDisplayed()

    screenMode = "MUSIC"
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("music_share_to_chat_button").assertIsDisplayed()
    composeRule.onNodeWithTag("music_eq_presets_row").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("music_eq_chip_BASS_BOOST").performScrollTo().performClick()
    assertEquals(MusicEqPreset.BASS_BOOST, selectedEq)
    composeRule.onNodeWithTag("music_sleep_timer_row").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("music_sleep_timer_row").performScrollToNode(hasTestTag("music_sleep_chip_10m"))
    composeRule.onNodeWithTag("music_sleep_chip_10m").performClick()
    assertEquals(10, sleepMins)
  }

  @Test
  fun secretChatTimersSecureWipeAndDeepOptimizationWork() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val prefs = NovaPreferences(app)

    // 1. Secret timer presets (5s, 1m, 1h, 24h) and formatting
    assertEquals(SelfDestructTimerPreset.HOUR_1, SelfDestructTimerPreset.fromSeconds(3600))
    assertEquals(SelfDestructTimerPreset.HOUR_24, SelfDestructTimerPreset.fromSeconds(86400))
    assertEquals(
      listOf(
        SelfDestructTimerPreset.OFF,
        SelfDestructTimerPreset.SEC_5,
        SelfDestructTimerPreset.MIN_1,
        SelfDestructTimerPreset.HOUR_1,
        SelfDestructTimerPreset.HOUR_24,
      ),
      SelfDestructTimerPreset.quickSecretPresets,
    )
    assertEquals("1ч", NovaSelfDestructFormatter.formatDuration(3600))
    assertEquals("24ч", NovaSelfDestructFormatter.formatDuration(86400))
    assertEquals("2ч", NovaSelfDestructFormatter.formatRemaining(7_200_000L))

    // 2. Per-chat self-destruct timer and screen protection persistence
    val uid = "u_secret"
    prefs.setChatSelfDestructTimer(uid, "chat_sec_1", 3600)
    prefs.setChatSelfDestructTimer(uid, "chat_sec_2", 86400)
    val timers = prefs.chatSelfDestructTimersFlow(uid).first()
    assertEquals(3600, timers["chat_sec_1"])
    assertEquals(86400, timers["chat_sec_2"])

    prefs.setSecretChatScreenProtection(false)
    assertFalse(prefs.settingsFlow.first().secretChatScreenProtection)
    prefs.setSecretChatScreenProtection(true)
    assertTrue(prefs.settingsFlow.first().secretChatScreenProtection)

    // 3. Cryptographic overwrite + expired secret purge + LRU history trim
    val secretFile = File(File(app.filesDir, "nova_decrypted_media").apply { mkdirs() }, "media_exp_msg_1.jpg").apply {
      writeBytes(ByteArray(2048) { 0x5A })
    }
    val oldCacheFile = File(app.cacheDir, "stale_temp_blob.bin").apply {
      writeBytes(ByteArray(1024) { 0x3C })
      setLastModified(System.currentTimeMillis() - 90L * 3600L * 1000L)
    }
    val wallpaperDir = File(app.filesDir, "chat_wallpapers").apply { mkdirs() }
    val keepWallpaper = File(wallpaperDir, "wallpaper_keep.jpg").apply {
      writeBytes(ByteArray(512) { 0x11 })
      setLastModified(System.currentTimeMillis() - 90L * 3600L * 1000L)
    }

    NovaLocalChatHistoryCache.trimMemoryCache(0)
    NovaLocalChatHistoryCache.configureMemoryLimit(4)
    val nowMs = System.currentTimeMillis()
    NovaLocalChatHistoryCache.replaceChatMessages(
      context = app,
      uid = uid,
      chatId = "chat_sec_1",
      messages = listOf(
        ChatMessage(
          id = "exp_msg_1",
          chatId = "chat_sec_1",
          selfDestructSec = 5,
          destructAtMillis = nowMs - 10_000L,
        ),
        ChatMessage(
          id = "live_msg_2",
          chatId = "chat_sec_1",
          selfDestructSec = 3600,
          destructAtMillis = nowMs + 3_500_000L,
        ),
      ),
    )
    // Add extra rooms to verify LRU bounding and trimMemoryCache
    for (i in 1..6) {
      NovaLocalChatHistoryCache.recordMessages(
        context = app,
        uid = uid,
        chatId = "lru_room_$i",
        messages = listOf(ChatMessage(id = "m_$i", chatId = "lru_room_$i")),
      )
    }
    assertTrue(NovaLocalChatHistoryCache.memoryRoomCount() <= 4)

    val report = NovaPerformanceOptimizer.runDeepOptimizationPass(app, uid, nowMs = nowMs)
    assertTrue(report.purgedExpiredMessages >= 1)
    assertTrue(report.freedBytes >= 1024L)
    assertFalse("Expired secret media file must be wiped", secretFile.exists())
    assertFalse("Stale temp file must be wiped during optimization", oldCacheFile.exists())
    assertTrue("Custom wallpapers must never be deleted by optimization", keepWallpaper.exists())
    val remainingMsgs = NovaLocalChatHistoryCache.loadMessages(app, uid, "chat_sec_1")
    assertEquals(listOf("live_msg_2"), remainingMsgs.map { it.id })
  }

  @Test
  fun secretChatUiAndSettingsOptimizationControlsWork() {
    var activeTimer by mutableStateOf(60)
    var burnTriggered = false
    var settingsState by mutableStateOf(NovaSettingsState(defaultDirectSelfDestructSec = 5))
    var optReport by mutableStateOf<NovaOptimizationReport?>(null)
    var mode by mutableStateOf("CHAT")

    val directRoom = ChatRoom(
      id = "dir_secret",
      chatType = ChatType.DIRECT.name,
      title = "Секретный диалог",
      ownerId = "u_me",
      memberUids = listOf("u_me", "u_peer"),
    )
    val nowMs = System.currentTimeMillis()
    val secretMsg = DecryptedMessage(
      raw = ChatMessage(
        id = "sec_m1",
        chatId = "dir_secret",
        senderId = "u_me",
        authorUid = "u_me",
        messageType = MessageType.TEXT.name,
        selfDestructSec = 60,
        destructAtMillis = nowMs + 45_000L,
      ),
      text = "Секретное сообщение",
    )

    composeRule.setContent {
      NovaTheme {
        if (mode == "CHAT") {
          ChatRoomScreen(
            chatRoom = directRoom,
            currentUserId = "u_me",
            messagesState = UiState.Success(listOf(secretMsg)),
            commentsState = UiState.Success(emptyList()),
            activeCommentMessage = null,
            aiStreamState = AiStreamState.Idle,
            chatPref = null,
            compactMode = false,
            showBackButton = true,
            onBack = {},
            onSendMessage = {},
            onSendSticker = { _, _, _ -> },
            onToggleReaction = { _, _ -> },
            onOpenComments = {},
            onSendComment = {},
            onToggleMute = {},
            onUpdateChatNotificationDetails = { _, _, _ -> },
            selfDestructSec = activeTimer,
            onSetSelfDestructSec = { activeTimer = it },
            secretScreenProtectionEnabled = settingsState.secretChatScreenProtection,
            onBurnSecretMessages = { burnTriggered = true },
          )
        } else if (mode == "SETTINGS") {
          SettingsScreen(
            settings = settingsState,
            onSetThemeMode = {},
            onSetNotificationsEnabled = {},
            onSetCompactMessages = {},
            onSetPasscode = {},
            onDisablePasscode = {},
            onLockNow = {},
            onRotateE2eeKeys = {},
            onOpenFeatures = {},
            onSignOut = {},
            onSetDefaultDirectSelfDestructSec = { settingsState = settingsState.copy(defaultDirectSelfDestructSec = it) },
            onSetSecretChatScreenProtection = { settingsState = settingsState.copy(secretChatScreenProtection = it) },
            onOpenConsole = { mode = "CONSOLE" },
          )
        } else {
          EmployeeConsoleScreen(
            myProfile = DirectoryProfile(userId = "u_me", displayName = "Я"),
            directoryState = UiState.Success(emptyList()),
            chatsState = UiState.Success(emptyList()),
            reportsState = UiState.Success(emptyList()),
            blockedUsers = emptyList(),
            onSwitchToStandardMode = { mode = "SETTINGS" },
            onOpenZavqonAi = {},
            onInspectUser = {},
            onResolveReport = { _, _, _ -> },
            onUnblockUser = {},
            onResetPasswordVerification = {},
            lastOptimizationReport = optReport,
            onRunDeepOptimization = {
              optReport = NovaOptimizationReport(
                freedBytes = 4096L,
                purgedExpiredMessages = 3,
                trimmedMemoryRooms = 2,
                usedHeapMb = 64,
                durationMs = 12L,
              )
            },
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("self_destruct_active_banner").assertIsDisplayed()
    composeRule.onNodeWithTag("message_destruct_timer_sec_m1", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("chat_overflow_menu_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("self_destruct_timer_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("quick_secret_preset_3600").assertIsDisplayed()
    composeRule.onNodeWithTag("self_destruct_preset_86400").performScrollTo().performClick()
    assertEquals(86400, activeTimer)

    composeRule.onNodeWithTag("chat_overflow_menu_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("self_destruct_timer_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("burn_secret_messages_button").performScrollTo().performClick()
    assertTrue(burnTriggered)

    mode = "SETTINGS"
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("default_self_destruct_86400"))
    composeRule.onNodeWithTag("default_self_destruct_86400").performScrollTo().performClick()
    assertEquals(86400, settingsState.defaultDirectSelfDestructSec)

    composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_secret_screen_protect_switch"))
    composeRule.onNodeWithTag("settings_secret_screen_protect_switch").performScrollTo().performClick()
    assertFalse(settingsState.secretChatScreenProtection)

    composeRule.onNodeWithTag("settings_open_console_button").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("employee_console_list").performScrollToNode(hasTestTag("settings_deep_optimize_button"))
    composeRule.onNodeWithTag("settings_deep_optimize_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("employee_console_list").performScrollToNode(hasTestTag("settings_optimization_report_card"))
    composeRule.onNodeWithTag("settings_optimization_report_card").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun perChatAlertProfilesPersistResolveChannelsAndWorkInSettings() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val prefs = NovaPreferences(app)
    val uid = "u_alerts_test"
    val room = ChatRoom(
      id = "grp_alerts_1",
      chatType = ChatType.GROUP.name,
      title = "Проект Альфа",
      ownerId = uid,
      memberUids = listOf(uid, "u_bob"),
    )

    val profile = ChatNotificationAlertProfile(
      chatId = room.id,
      tone = NotificationAlertTone.CYBER_PULSE,
      vibration = VibrationPatternPreset.HEARTBEAT,
    )
    prefs.setChatAlertProfile(uid, profile)
    val saved = prefs.chatAlertProfilesFlow(uid).first()[room.id]
    assertNotNull(saved)
    assertEquals(NotificationAlertTone.CYBER_PULSE, saved?.tone)
    assertEquals(VibrationPatternPreset.HEARTBEAT, saved?.vibration)

    val ch1 = NovaNotifications.resolveChannelIdForProfile(profile, soundEnabled = true, vibrateEnabled = true)
    val ch2 = NovaNotifications.resolveChannelIdForProfile(
      profile.copy(tone = NotificationAlertTone.SOLAR_BELL),
      soundEnabled = true,
      vibrateEnabled = true,
    )
    val chDefault = NovaNotifications.resolveChannelIdForProfile(null, soundEnabled = true, vibrateEnabled = true)
    assertNotEquals(chDefault, ch1)
    assertNotEquals(ch1, ch2)
    assertEquals(NovaNotifications.CHANNEL_ID, chDefault)

    prefs.removeChatAlertProfile(uid, room.id)
    assertNull(prefs.chatAlertProfilesFlow(uid).first()[room.id])

    var uiProfiles by mutableStateOf(mapOf(room.id to ChatNotificationAlertProfile(chatId = room.id)))
    var previewed: ChatNotificationAlertProfile? = null
    var resetCalled = false

    composeRule.setContent {
      NovaTheme {
        SettingsScreen(
          settings = NovaSettingsState(),
          onSetThemeMode = {},
          onSetNotificationsEnabled = {},
          onSetCompactMessages = {},
          onSetPasscode = {},
          onDisablePasscode = {},
          onLockNow = {},
          onRotateE2eeKeys = {},
          onOpenFeatures = {},
          onSignOut = {},
          chatsList = listOf(room),
          chatAlertProfiles = uiProfiles,
          onSetChatAlertProfile = { next -> uiProfiles = uiProfiles + (next.chatId to next) },
          onResetChatAlertProfile = { id ->
            resetCalled = true
            uiProfiles = uiProfiles - id
          },
          onPreviewChatAlertProfile = { p -> previewed = p },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_chat_alert_card"))
    composeRule.onNodeWithTag("settings_chat_alert_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("alert_tone_CYBER_PULSE").performScrollTo().performClick()
    assertEquals(NotificationAlertTone.CYBER_PULSE, uiProfiles[room.id]?.tone)

    composeRule.onNodeWithTag("alert_vibration_DOUBLE").performScrollTo().performClick()
    assertEquals(VibrationPatternPreset.DOUBLE, uiProfiles[room.id]?.vibration)

    composeRule.onNodeWithTag("alert_preview_button").performScrollTo().performClick()
    assertEquals(NotificationAlertTone.CYBER_PULSE, previewed?.tone)

    composeRule.onNodeWithTag("alert_reset_button").performScrollTo().performClick()
    assertTrue(resetCalled)
  }

  @Test
  fun analyticsEngineAndDashboardDialogComputeChartsAndPeriods() {
    val nowMs = 1_765_000_000_000L // fixed reference timestamp
    val twoDaysAgoMs = nowMs - 2L * 86_400_000L
    val twentyDaysAgoMs = nowMs - 20L * 86_400_000L

    val msgs = listOf(
      DecryptedMessage(
        raw = ChatMessage(
          id = "a1",
          chatId = "chat_1",
          senderId = "u_me",
          authorUid = "u_me",
          senderName = "Илья",
          messageType = MessageType.IMAGE.name,
          createdAt = Timestamp(Date(twoDaysAgoMs)),
          reactions = mapOf("🔥" to listOf("u_alice", "u_bob")),
        ),
        text = "Фото макета https://nova.app",
      ),
      DecryptedMessage(
        raw = ChatMessage(
          id = "a2",
          chatId = "chat_1",
          senderId = "u_alice",
          authorUid = "u_alice",
          senderName = "Алиса",
          messageType = MessageType.VOICE.name,
          mediaDurationMs = 15_000L,
          selfDestructSec = 60,
          createdAt = Timestamp(Date(twoDaysAgoMs + 3_600_000L)),
        ),
        text = "Голосовое",
      ),
      DecryptedMessage(
        raw = ChatMessage(
          id = "a3",
          chatId = "chat_1",
          senderId = "u_bob",
          authorUid = "u_bob",
          senderName = "Боб",
          messageType = MessageType.POLL.name,
          createdAt = Timestamp(Date(twentyDaysAgoMs)),
        ),
        text = "Опрос по релизу",
      ),
    )

    val allData = NovaAnalyticsEngine.compute(msgs, currentUserId = "u_me", period = AnalyticsPeriod.ALL_TIME, nowMs = nowMs)
    assertEquals(3, allData.totalMessages)
    assertEquals(1, allData.myMessages)
    assertEquals(2, allData.peerMessages)
    assertEquals(1, allData.photosCount)
    assertEquals(1, allData.voiceCount)
    assertEquals(15L, allData.totalVoiceDurationSec)
    assertEquals(1, allData.pollsCount)
    assertEquals(1, allData.secretTimersCount)
    assertEquals(24, allData.hourlyActivity.size)
    assertEquals("🔥", allData.topReactions.firstOrNull()?.first)

    val sevenDayData = NovaAnalyticsEngine.compute(msgs, currentUserId = "u_me", period = AnalyticsPeriod.DAYS_7, nowMs = nowMs)
    assertEquals(2, sevenDayData.totalMessages)

    composeRule.setContent {
      NovaTheme {
        ChatAnalyticsDashboardDialog(
          initialChatId = "chat_1",
          initialChatTitle = "Команда",
          chatsList = listOf(ChatRoom(id = "chat_1", title = "Команда", chatType = ChatType.GROUP.name)),
          messagesByChat = mapOf("chat_1" to msgs),
          currentUserId = "u_me",
          onDismiss = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("analytics_dashboard_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("analytics_period_DAYS_7").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("analytics_hourly_tooltip").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun consoleCommandsAndInteractiveCardsWork() {
    val snapshot = ConsoleCommandSnapshot(
      uid = "u_console",
      novaId = "ID-0001",
      isNetworkAvailable = true,
      onlineUsers = 4,
      totalUsers = 10,
      totalChats = 7,
      openReports = 1,
      blockedUsers = 0,
      gifCount = 3,
      stickerCount = 20,
      packCount = 2,
      cacheKb = 512L,
      decryptedCacheEntries = 42,
      perfBadge = "Высокий (High)",
      e2eeEnabled = true,
      selfFingerprint = "AB12CD34",
      signingInfo = AppSigningInfo("AA:BB", "aabb", "CC:DD", true, "Debug"),
      latestUpdate = null,
      activeGroupCallCount = 2,
      activeCallSummary = "Команда (3 уч.)",
      memoryUsedMb = 48L,
      memoryMaxMb = 256L,
      activeSecretTimersCount = 3,
      cloudBackupSummaryText = "Сохранена",
      customAlertProfilesCount = 4,
    )

    val netRes = ConsoleCommandProcessor.execute("/network", snapshot) as ConsoleCommandResult.Message
    assertTrue(netRes.output.contains("4 из 10"))
    val callsRes = ConsoleCommandProcessor.execute("/calls", snapshot) as ConsoleCommandResult.Message
    assertTrue(callsRes.output.contains("2"))
    val memRes = ConsoleCommandProcessor.execute("/memory", snapshot) as ConsoleCommandResult.Message
    assertTrue(memRes.output.contains("48 / 256"))
    val timersRes = ConsoleCommandProcessor.execute("/timers", snapshot) as ConsoleCommandResult.Message
    assertTrue(timersRes.output.contains("3"))
    val backupRes = ConsoleCommandProcessor.execute("/backup", snapshot) as ConsoleCommandResult.Message
    assertTrue(backupRes.output.contains("Сохранена"))
    val alertsRes = ConsoleCommandProcessor.execute("/alerts", snapshot) as ConsoleCommandResult.Message
    assertTrue(alertsRes.output.contains("4"))
    val uuidRes = ConsoleCommandProcessor.execute("/uuid", snapshot) as ConsoleCommandResult.Message
    assertTrue(uuidRes.output.contains("UUID v4"))
    val hashOk = ConsoleCommandProcessor.execute("/hash тест", snapshot) as ConsoleCommandResult.Message
    assertFalse(hashOk.isError)
    val hashErr = ConsoleCommandProcessor.execute("/hash", snapshot) as ConsoleCommandResult.Message
    assertTrue(hashErr.isError)

    val callSession = NovaCallSession(
      id = "call_mesh_1",
      callerUid = "u_me",
      callerName = "Илья",
      calleeUid = "u_bob",
      calleeName = "Команда",
      chatId = "grp_1",
      chatTitle = "Команда",
      groupCall = true,
      activeParticipantUids = listOf("u_me", "u_bob"),
      activeParticipantNames = mapOf("u_me" to "Илья", "u_bob" to "Боб"),
      status = CallStatus.ACTIVE.name,
    )

    composeRule.setContent {
      NovaTheme {
        EmployeeConsoleScreen(
          myProfile = DirectoryProfile(userId = "u_me", displayName = "Илья"),
          directoryState = UiState.Success(emptyList()),
          chatsState = UiState.Success(emptyList()),
          reportsState = UiState.Success(emptyList()),
          blockedUsers = emptyList(),
          onSwitchToStandardMode = {},
          onOpenZavqonAi = {},
          onInspectUser = {},
          onResolveReport = { _, _, _ -> },
          onUnblockUser = {},
          onResetPasswordVerification = {},
          activeCallSession = callSession,
          callPeerStates = mapOf("u_bob" to "Подключён"),
          activeGroupCallsCount = 1,
          activeSecretTimersCount = 2,
          decryptedCacheEntries = 18,
          customAlertProfilesCount = 3,
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("employee_console_list").performScrollToNode(hasTestTag("console_crypto_playground_card"))
    composeRule.onNodeWithTag("console_crypto_encrypt_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("console_crypto_output").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("console_crypto_decrypt_button").performScrollTo().performClick()

    composeRule.onNodeWithTag("employee_console_list").performScrollToNode(hasTestTag("console_webrtc_monitor_card"))
    composeRule.onNodeWithTag("console_webrtc_monitor_card").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("employee_console_list").performScrollToNode(hasTestTag("console_memory_timers_card"))
    composeRule.onNodeWithTag("console_memory_timers_card").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("employee_console_list").performScrollToNode(hasTestTag("console_category_chips"))
    composeRule.onNodeWithTag("console_category_UPDATES").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("employee_console_list").performScrollToNode(hasTestTag("settings_updates_card"))
    composeRule.onNodeWithTag("settings_updates_card").assertIsDisplayed()
    composeRule.onNodeWithTag("console_crypto_playground_card").assertDoesNotExist()
    composeRule.onNodeWithTag("console_category_ALL").performClick()
    composeRule.waitForIdle()
  }

  @Test
  fun groupCallMeshCoordinatorAndOverlayControlsWork() {
    // Deterministic initiator selection: lower UID always initiates offer
    assertTrue(NovaGroupCallMeshCoordinator.shouldInitiateOffer("u_alice", "u_bob"))
    assertFalse(NovaGroupCallMeshCoordinator.shouldInitiateOffer("u_bob", "u_alice"))
    assertFalse(NovaGroupCallMeshCoordinator.shouldInitiateOffer("u_alice", "u_alice"))
    assertEquals(
      listOf("u_bob", "u_carol"),
      NovaGroupCallMeshCoordinator.remoteParticipants(listOf("u_alice", "u_bob", "u_bob", "u_carol"), "u_alice"),
    )

    var invited = false
    var endedForAll = false
    val groupCall = NovaCallSession(
      id = "call_grp_mesh",
      callerUid = "u_me",
      callerName = "Илья",
      calleeUid = "u_alice",
      calleeName = "Команда",
      chatId = "grp_mesh",
      chatTitle = "Команда",
      groupCall = true,
      memberUids = listOf("u_me", "u_alice", "u_bob"),
      activeParticipantUids = listOf("u_me", "u_alice", "u_bob"),
      activeParticipantNames = mapOf("u_me" to "Илья", "u_alice" to "Алиса", "u_bob" to "Боб"),
      status = CallStatus.ACTIVE.name,
    )

    composeRule.setContent {
      NovaTheme {
        NovaCallOverlayDialog(
          call = groupCall,
          currentUserId = "u_me",
          elapsedSec = 25L,
          isSpeakerOn = true,
          connectionStatus = "Голосовая связь активна (2 уч.)",
          peerConnectionStates = mapOf("u_alice" to "Подключён", "u_bob" to "ICE…"),
          onInviteGroupCall = { invited = true },
          onForceEndGroupCall = { endedForAll = true },
          onAccept = {},
          onEndOrDecline = {},
          onToggleMic = {},
          onToggleSpeaker = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("group_call_participants_panel").assertIsDisplayed()
    composeRule.onNodeWithTag("group_call_invite_button").assertIsDisplayed().performClick()
    assertTrue(invited)
    composeRule.onNodeWithTag("group_call_end_all_button").performScrollTo().assertIsDisplayed().performClick()
    assertTrue(endedForAll)
  }

  @Test
  fun userProfileQrSharingAndScannerExchangeWork() {
    val myPubKey = E2eeCryptoManager.generateEcIdentityKeyPair().publicKeyBase64
    val peerPubKey = E2eeCryptoManager.generateEcIdentityKeyPair().publicKeyBase64
    val myProfile = DirectoryProfile(
      userId = "u_me_qr",
      novaId = "ID-771122",
      username = "ilya_nova",
      displayName = "Илья",
      publicKey = myPubKey,
    )
    val peerProfile = DirectoryProfile(
      userId = "u_peer_qr",
      novaId = "ID-883344",
      username = "alisa_dev",
      displayName = "Алиса",
      publicKey = peerPubKey,
    )
    val peerQrPayload = NovaQrContactCodec.buildContactQrPayload(
      uid = peerProfile.userId,
      novaId = peerProfile.novaId,
      username = peerProfile.username,
      displayName = peerProfile.displayName,
      publicKey = peerProfile.publicKey,
    )
    val expectedPeerFp = NovaQrContactCodec.computePublicKeyFingerprint(peerPubKey)

    var surface by mutableStateOf("SHEET_PEER")
    var scannerOpenedCount = 0
    var myQrOpenedCount = 0
    var confirmedParsed: ParsedQrContact? = null
    var confirmedPeer: DirectoryProfile? = null

    composeRule.setContent {
      NovaTheme {
        when (surface) {
          "SHEET_PEER" -> UserQuickActionsSheet(
            user = peerProfile,
            isBlocked = false,
            viewerUid = myProfile.userId,
            onDismiss = {},
            onWriteMessage = {},
            onToggleBlock = { _, _ -> },
            onSubmitReport = { _, _, _ -> },
            onOpenScanner = { scannerOpenedCount++ },
            isSelfPreview = false,
          )
          "SHEET_SELF" -> UserQuickActionsSheet(
            user = myProfile,
            isBlocked = false,
            viewerUid = myProfile.userId,
            onDismiss = {},
            onWriteMessage = {},
            onToggleBlock = { _, _ -> },
            onSubmitReport = { _, _, _ -> },
            onOpenScanner = { scannerOpenedCount++ },
            isSelfPreview = true,
          )
          "PROFILE" -> ProfileAndIdScreen(
            profile = myProfile,
            isUploadingAvatar = false,
            onSelectStatus = {},
            onSaveProfile = { _, _ -> },
            onSelectPreset = {},
            onUploadAvatarUri = {},
            onOpenMyQr = { myQrOpenedCount++ },
            onOpenQrScanner = { scannerOpenedCount++ },
          )
          "QR_DIALOG" -> ContactQrShareAndScanDialog(
            currentUserId = myProfile.userId,
            myProfile = myProfile,
            publicKeyBase64 = myPubKey,
            onResolveContact = { parsed ->
              val found = if (parsed.uid == peerProfile.userId || parsed.novaId == peerProfile.novaId) {
                peerProfile
              } else {
                null
              }
              Result.success(found)
            },
            onConfirmAddContact = { parsed, peer ->
              confirmedParsed = parsed
              confirmedPeer = peer
            },
            onDismiss = {},
          )
        }
      }
    }

    // 1. Peer Quick Actions Sheet QR card + E2EE fingerprint + copy + open scanner
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("user_action_qr_code").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("user_profile_qr_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("user_profile_qr_image").assertIsDisplayed()
    composeRule.onNodeWithText("E2EE: $expectedPeerFp").assertIsDisplayed()
    composeRule.onNodeWithTag("user_profile_qr_copy_button").performScrollTo().performClick()
    composeRule.onNodeWithText("Скопировано ✓").assertIsDisplayed()
    composeRule.onNodeWithTag("user_profile_scan_qr_button").performScrollTo().performClick()
    assertEquals(1, scannerOpenedCount)

    // 2. Self preview Quick Actions Sheet QR card
    surface = "SHEET_SELF"
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("user_action_qr_code").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("user_profile_qr_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("user_profile_scan_qr_button").performScrollTo().performClick()
    assertEquals(2, scannerOpenedCount)

    // 3. Profile digital card ("Визитка") embeds clickable QR preview opening full QR sheet
    surface = "PROFILE"
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("profile_share_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("profile_share_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("profile_share_qr_preview").assertIsDisplayed().performClick()
    assertEquals(1, myQrOpenedCount)

    // 4. Full ContactQrShareAndScanDialog: show own QR -> switch to scanner -> scan/paste payload -> add contact
    surface = "QR_DIALOG"
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("my_qr_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("my_qr_bitmap_container").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("my_qr_image", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("switch_to_qr_scanner_button").performScrollTo().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("qr_manual_input").performScrollTo().performTextInput(peerQrPayload)
    composeRule.onNodeWithTag("qr_manual_submit_button").performScrollTo().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("qr_scanned_result_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("qr_confirm_add_contact_button").performScrollTo().performClick()
    assertEquals(peerProfile.userId, confirmedParsed?.uid)
    assertEquals(peerProfile.userId, confirmedPeer?.userId)
  }

  @Test
  fun chatBubbleSpringEntranceAndTapAnimationsWork() {
    val room = ChatRoom(
      id = "chat_motion_1",
      chatType = ChatType.DIRECT.name,
      title = "Алиса",
      ownerId = "u_me",
      memberUids = listOf("u_me", "u_alice"),
    )
    val initialMessages = listOf(
      DecryptedMessage(
        raw = ChatMessage(
          id = "m_in_1",
          chatId = room.id,
          senderId = "u_alice",
          authorUid = "u_alice",
          senderName = "Алиса",
          messageType = MessageType.TEXT.name,
        ),
        text = "Привет! Как анимация?",
      ),
      DecryptedMessage(
        raw = ChatMessage(
          id = "m_out_1",
          chatId = room.id,
          senderId = "u_me",
          authorUid = "u_me",
          senderName = "Илья",
          messageType = MessageType.TEXT.name,
        ),
        text = "Пружинит очень плавно",
      ),
      DecryptedMessage(
        raw = ChatMessage(
          id = "stk_1",
          chatId = room.id,
          senderId = "u_me",
          authorUid = "u_me",
          senderName = "Илья",
          messageType = MessageType.STICKER.name,
          stickerId = "nova_rocket",
        ),
        text = "🚀 Ракета",
      ),
    )

    var messages by mutableStateOf(initialMessages)
    var revealVisible by mutableStateOf(true)
    var mode by mutableStateOf("CHAT")

    composeRule.setContent {
      NovaTheme {
        when (mode) {
          "CHAT" -> Column {
            AnimatedMessageReveal(
              messageId = "standalone_reveal",
              isMine = false,
              animateEnter = true,
              visible = revealVisible,
              modifier = Modifier.testTag("standalone_message_reveal"),
            ) {
              Text("Reveal item")
            }
            ChatRoomScreen(
              chatRoom = room,
              currentUserId = "u_me",
              messagesState = UiState.Success(messages),
              commentsState = UiState.Success(emptyList()),
              activeCommentMessage = null,
              aiStreamState = AiStreamState.Idle,
              chatPref = null,
              compactMode = false,
              showBackButton = true,
              onBack = {},
              onSendMessage = {},
              onSendSticker = { _, _, _ -> },
              onToggleReaction = { _, _ -> },
              onOpenComments = {},
              onSendComment = {},
              onToggleMute = {},
              onUpdateChatNotificationDetails = { _, _, _ -> },
            )
          }
          "AI" -> ZavqonAiScreen(
            messagesState = UiState.Success(initialMessages.take(2)),
            aiStreamState = AiStreamState.Idle,
            currentUserId = "u_me",
            compactMode = false,
            onSendPrompt = { _, _ -> },
            onRetryLastPrompt = {},
            onDismissError = {},
            onResetConversation = {},
            onResolveMediaFile = { Result.failure(IllegalStateException("no file")) },
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("standalone_message_reveal").assertIsDisplayed()

    // Append new message after baseline capture -> triggers AnimatedMessageReveal spring entrance
    messages = messages + DecryptedMessage(
      raw = ChatMessage(
        id = "m_in_new",
        chatId = room.id,
        senderId = "u_alice",
        authorUid = "u_alice",
        senderName = "Алиса",
        messageType = MessageType.TEXT.name,
      ),
      text = "Новое входящее сообщение с пружиной",
    )
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("message_bubble_m_in_new").assertIsDisplayed()

    // Tapping standard message bubble triggers bubbleTapSpring + opens action sheet immediately
    composeRule.onNodeWithTag("message_bubble_m_in_new").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("reply_message_action_button").assertIsDisplayed()
    composeRule.onNodeWithTag("copy_message_action_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    // Tapping sticker bubble triggers sticker bubbleTapSpring + opens action sheet cleanly
    composeRule.onNodeWithTag("message_bubble_stk_1").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("reply_message_action_button").assertIsDisplayed()

    // Toggle reveal exit and verify ZavqonAiScreen bubbles render with bubbleTapSpring
    revealVisible = false
    mode = "AI"
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Привет! Как анимация?").assertIsDisplayed().performClick()
    composeRule.onNodeWithText("Пружинит очень плавно").assertIsDisplayed().performClick()
  }

  @Test
  fun gifCatalogExpandedWithCategoriesCacheBudgetAndPrewarm() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    assertTrue("Expected at least 120 GIF presets", NovaGifCatalog.all.size >= 120)
    assertEquals(
      "GIF preset IDs must be unique",
      NovaGifCatalog.all.size,
      NovaGifCatalog.all.distinctBy { it.id }.size,
    )
    GifCategory.entries.filter { it != GifCategory.ALL }.forEach { cat ->
      val count = NovaGifCatalog.all.count { it.category == cat }
      assertTrue("Category ${cat.name} should have >= 8 GIFs, got $count", count >= 8)
    }
    assertTrue(NovaGifCatalog.all.all { it.keywords.isNotBlank() && it.titleRu.isNotBlank() })

    NovaGifCatalog.clearMemoryIndex()
    val firstPreset = NovaGifCatalog.all.first()
    val secondPreset = NovaGifCatalog.all.last()
    val firstFile = NovaGifCatalog.ensureGifFile(app, firstPreset)
    val secondFile = NovaGifCatalog.ensureGifFile(app, secondPreset)
    assertTrue(firstFile.exists() && firstFile.length() > 64L)
    assertTrue(secondFile.exists() && secondFile.length() > 64L)

    val header = firstFile.readBytes().take(6).toByteArray().toString(Charsets.US_ASCII)
    assertEquals("GIF89a", header)

    val peeked = NovaGifCatalog.peekCachedGifFile(app, firstPreset)
    assertNotNull(peeked)
    assertEquals(firstFile.absolutePath, peeked?.absolutePath)

    // Prewarm & enforce tight budget without throwing
    NovaGifCatalog.prewarmPopularGifs(app, limit = 4)
    NovaGifCatalog.enforceDiskCacheBudget(app, maxBytes = 1024L)
    NovaGifCatalog.clearMemoryIndex()
  }

  @Test
  fun stickerPickerGifSearchRecentRowAndEmptyState() {
    val recentFirst = NovaGifCatalog.all[0]
    val recentSecond = NovaGifCatalog.all[1]
    val searchTarget = NovaGifCatalog.all.last()

    composeRule.setContent {
      NovaTheme {
        Box(modifier = Modifier.size(400.dp, 680.dp)) {
          StickerPickerSheetContent(
            remoteStickers = emptyList(),
            installedPackIds = emptySet(),
            recentGifIds = listOf(recentFirst.id, recentSecond.id),
            onEmojiSelected = {},
            onStickerSelected = {},
            onGifSelected = {},
            onPickDeviceGif = {},
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("picker_tab_gifs").assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("gif_search_input").assertIsDisplayed()
    composeRule.onNodeWithTag("gif_recent_row").assertIsDisplayed()
    composeRule.onNodeWithTag("recent_gif_item_${recentFirst.id}").assertIsDisplayed()

    composeRule.onNodeWithTag("gif_search_input").performTextInput("__no_such_gif_999__")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("gif_empty_state").assertIsDisplayed()

    composeRule.onNodeWithTag("gif_clear_search_button").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("gif_search_input").performTextInput(searchTarget.titleRu)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("gif_item_${searchTarget.id}").assertIsDisplayed()
  }

  @Test
  fun preferencesRecentGifsAndDeepOptimizationPass() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val prefs = NovaPreferences(app)
    val uid = "u_gif_perf_${System.currentTimeMillis()}"

    repeat(20) { idx ->
      prefs.recordRecentGif(uid, "gif_$idx")
    }
    val recent = prefs.recentGifIdsFlow(uid).first()
    assertEquals(16, recent.size)
    assertEquals("gif_19", recent.first())

    val report = NovaPerformanceOptimizer.runDeepOptimizationPass(app, uid)
    assertTrue(report.durationMs >= 0L)
    assertTrue(report.trimmedMemoryRooms >= 0)
    assertTrue(report.freedBytes >= 0L)
    assertTrue(report.purgedExpiredMessages >= 0)
  }

  @Test
  fun adaptiveLayoutsRenderOnWideAndCompactLandscapeBounds() {
    var mode by mutableStateOf("FEATURES_WIDE")

    composeRule.setContent {
      NovaTheme {
        when (mode) {
          "FEATURES_WIDE" -> Box(modifier = Modifier.size(840.dp, 620.dp)) {
            FeaturesShowcaseScreen(onBack = {})
          }
          "GAMES_LANDSCAPE" -> Box(modifier = Modifier.size(680.dp, 360.dp)) {
            val manager = rememberMiniGameManager(
              games = listOf(
                MiniGameDescriptor(
                  id = "test_g1",
                  title = "Арена",
                  subtitle = "Тест",
                ) {
                  Text("Game body", modifier = Modifier.testTag("landscape_game_body"))
                },
                MiniGameDescriptor(
                  id = "test_g2",
                  title = "Пазл",
                  subtitle = "Тест 2",
                ) {
                  Text("Puzzle body")
                },
              ),
              initialGameId = "test_g1",
            )
            MiniGamesFrameworkHost(manager = manager)
          }
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("replay_features_animation_button").assertIsDisplayed()

    mode = "GAMES_LANDSCAPE"
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mini_games_framework_strip").assertIsDisplayed()
    composeRule.onNodeWithTag("landscape_game_body").assertIsDisplayed()
  }

  @Test
  fun consoleStickerPackManagerCreatorCodecAndWebStudioControlsWork() {
    val samplePack = com.example.data.model.CustomStickerPack(
      id = "web_101",
      title = "Космос",
      badgeEmoji = "🚀",
      stickers = listOf(
        com.example.data.model.CustomStickerItem(
          id = "cs_1",
          label = "Старт",
          emoji = "🔥",
          startHex = 0xFF06B6D4L,
          endHex = 0xFF2563EBL,
          inlineBase64 = "iVBORw0KGgo=",
        ),
        com.example.data.model.CustomStickerItem(
          id = "cs_2",
          label = "Опасный URL",
          emoji = "⚠️",
          imageUrl = "javascript:alert(1)",
        ),
      ),
    )

    val json = com.example.ui.components.encodePortableStickerPackJson(samplePack)
    val decoded = com.example.ui.components.decodePortableStickerPackJson(json).getOrThrow()
    assertEquals("Космос", decoded.title)
    assertEquals("🚀", decoded.badgeEmoji)
    assertEquals(2, decoded.stickers.size)
    assertEquals("iVBORw0KGgo=", decoded.stickers[0].inlineBase64)
    assertEquals("", decoded.stickers[1].imageUrl)

    var packs by mutableStateOf(listOf(decoded))
    var deletedPackId: String? = null

    composeRule.setContent {
      NovaTheme {
        EmployeeConsoleScreen(
          myProfile = DirectoryProfile(userId = "u_me", displayName = "Аня"),
          directoryState = UiState.Success(emptyList()),
          chatsState = UiState.Success(emptyList()),
          reportsState = UiState.Success(emptyList()),
          blockedUsers = emptyList(),
          onSwitchToStandardMode = {},
          onOpenZavqonAi = {},
          onInspectUser = {},
          onResolveReport = { _, _, _ -> },
          onUnblockUser = {},
          onResetPasswordVerification = {},
          customStickerPacks = packs,
          onCreateCustomStickerPack = { title, badge, stickers ->
            packs = packs + com.example.data.model.CustomStickerPack(
              id = "created_1",
              title = title,
              badgeEmoji = badge,
              stickers = stickers,
            )
          },
          onDeleteCustomStickerPack = {
            deletedPackId = it
            packs = packs.filterNot { p -> p.id == it }
          },
          onImportCustomStickerPack = { packs = packs + it },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("employee_console_list").performScrollToNode(hasTestTag("console_category_chips"))
    composeRule.onNodeWithTag("console_category_STICKERS").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("employee_console_list").performScrollToNode(hasTestTag("console_sticker_manager_card"))
    composeRule.onNodeWithTag("console_sticker_manager_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("console_open_sticker_web_button").assertIsDisplayed()
    composeRule.onNodeWithTag("console_share_sticker_web_button").assertIsDisplayed()

    composeRule.onNodeWithTag("console_sticker_pack_title_input").performScrollTo().performTextInput("Мемы")
    composeRule.onNodeWithTag("console_sticker_add_emoji_button").performScrollTo().performClick()
    composeRule.onNodeWithTag("console_sticker_save_pack_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(packs.any { it.title == "Мемы" })

    composeRule.onNodeWithTag("console_pack_delete_web_101").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("web_101", deletedPackId)
  }
}
