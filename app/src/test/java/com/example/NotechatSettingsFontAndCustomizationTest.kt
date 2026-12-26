package com.example

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.text.font.FontFamily
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.NovaPreferences
import com.example.data.local.NovaSettingsState
import com.example.data.model.BubbleTailStyle
import com.example.data.model.ChatBubbleShapeStyle
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.DecryptedMessage
import com.example.data.model.GlobalSearchResults
import com.example.data.model.MessageTranslationEntry
import com.example.data.model.MessageType
import com.example.data.model.MessengerAccentPalette
import com.example.data.model.NovaAppFont
import com.example.data.model.NovaAppLanguage
import com.example.data.model.NovaUiLocalization
import com.example.data.model.SenderType
import com.example.data.model.UiState
import com.example.data.repository.AiStreamState
import com.example.performance.NovaPerfMode
import com.example.performance.NovaPerformanceOptimizer
import com.example.performance.SocTier
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.ChatsHomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.NovaTheme
import com.example.ui.theme.buildNovaTypography
import com.example.ui.theme.novaBodyFontFamilyFor
import com.example.ui.theme.novaDisplayFontFamilyFor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotechatSettingsFontAndCustomizationTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun novaAppFont_mapsAllCoreAndBundledFontsCleanly() {
    assertEquals(
      listOf(NovaAppFont.SYSTEM, NovaAppFont.MONO, NovaAppFont.SERIF),
      NovaAppFont.CORE_FAMILIES,
    )

    assertEquals(FontFamily.Default, novaDisplayFontFamilyFor(NovaAppFont.SYSTEM))
    assertEquals(FontFamily.Default, novaBodyFontFamilyFor(NovaAppFont.SYSTEM))
    assertEquals(FontFamily.Monospace, novaDisplayFontFamilyFor(NovaAppFont.MONO))
    assertEquals(FontFamily.Monospace, novaBodyFontFamilyFor(NovaAppFont.MONO))
    assertEquals(FontFamily.Serif, novaDisplayFontFamilyFor(NovaAppFont.SERIF))
    assertEquals(FontFamily.Serif, novaBodyFontFamilyFor(NovaAppFont.SERIF))

    assertEquals(FontFamily.Default, buildNovaTypography(NovaAppFont.SYSTEM).bodyLarge.fontFamily)
    assertEquals(FontFamily.Monospace, buildNovaTypography(NovaAppFont.MONO).bodyLarge.fontFamily)
    assertEquals(FontFamily.Serif, buildNovaTypography(NovaAppFont.SERIF).bodyLarge.fontFamily)

    val expectedExtraFonts = listOf(
      NovaAppFont.INTER,
      NovaAppFont.MANROPE,
      NovaAppFont.NUNITO,
      NovaAppFont.RUBIK,
      NovaAppFont.MONTSERRAT,
      NovaAppFont.COMFORTAA,
      NovaAppFont.ROBOTO_SLAB,
      NovaAppFont.LORA,
      NovaAppFont.PLAYFAIR,
      NovaAppFont.FIRA_CODE,
      NovaAppFont.OSWALD,
      NovaAppFont.CAVEAT,
      NovaAppFont.BAD_SCRIPT,
    )
    assertTrue(NovaAppFont.DESIGNER_FAMILIES.containsAll(expectedExtraFonts))

    NovaAppFont.entries.forEach { font ->
      val typography = buildNovaTypography(font)
      assertEquals(novaDisplayFontFamilyFor(font), typography.headlineMedium.fontFamily)
      assertEquals(novaBodyFontFamilyFor(font), typography.bodyLarge.fontFamily)
    }
  }

  @Test
  fun uiLocalization_coversAllLanguagesAndPropagatesIntoScreens() {
    NovaAppLanguage.entries.forEach { lang ->
      val strings = NovaUiLocalization.forLanguage(lang)
      assertTrue(strings.settingsTitle.isNotBlank())
      assertTrue(strings.tabChats.isNotBlank())
      assertTrue(strings.tabGames.isNotBlank())
      assertTrue(strings.tabProfile.isNotBlank())
      assertTrue(strings.tabSettings.isNotBlank())
      if (lang != NovaAppLanguage.RUSSIAN) {
        assertNotEquals(NovaUiLocalization.russian().settingsTitle, strings.settingsTitle)
      }
    }

    var currentLanguage by mutableStateOf(NovaAppLanguage.ENGLISH)

    composeRule.setContent {
      NovaTheme(appLanguage = currentLanguage) {
        ChatsHomeScreen(
          currentUserId = "u_me",
          myProfile = null,
          chatsState = UiState.Success(emptyList()),
          directoryState = UiState.Success(emptyList()),
          chatPrefs = emptyMap(),
          selectedChatId = null,
          searchQuery = "",
          globalSearchResults = GlobalSearchResults(),
          onSearchQueryChange = {},
          onSelectChat = {},
          onOpenMessageResult = { _, _ -> },
          onOpenDirectWith = {},
          onCreateGroupOrChannel = { _, _, _, _, _, _, _ -> },
          onOpenProfile = {},
          showStoriesStrip = false,
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithText("Search", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithText("All", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithText("Direct", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("stories_strip").assertDoesNotExist()

    composeRule.runOnUiThread {
      currentLanguage = NovaAppLanguage.GERMAN
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Suchen", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithText("Alle", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun preferences_andPerformanceOptimizer_persistLiteModeAndModularToggles() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val prefs = NovaPreferences(app)

    prefs.setAppFont(NovaAppFont.SERIF)
    prefs.setMessageFontScale(1.30f)
    var state = prefs.settingsFlow.first()
    assertEquals(NovaAppFont.SERIF, state.appFont)
    assertEquals(1.30f, state.messageFontScale, 0.001f)

    prefs.setAppFont(NovaAppFont.FIRA_CODE)
    prefs.setMessageFontScale(2.2f)
    state = prefs.settingsFlow.first()
    assertEquals(NovaAppFont.FIRA_CODE, state.appFont)
    assertEquals(1.50f, state.messageFontScale, 0.001f)

    prefs.setLiteResourceMode(true)
    prefs.setShowStoriesStrip(false)
    prefs.setShowGamesTab(false)
    prefs.setShowMusicPlayerFeature(false)
    state = prefs.settingsFlow.first()
    assertTrue(state.liteResourceMode)
    assertEquals(NovaPerfMode.ECO, state.perfMode)
    assertFalse(state.liquidGlassEnabled)
    assertFalse(state.uiAnimationsEnabled)
    assertFalse(state.autoPlayGifs)
    assertFalse(state.showStoriesStrip)
    assertFalse(state.showGamesTab)
    assertFalse(state.showMusicPlayerFeature)

    val liteConfig = NovaPerformanceOptimizer.resolveConfig(
      context = app,
      mode = state.perfMode,
      liteModeOverride = state.liteResourceMode,
    )
    assertEquals(SocTier.ENTRY, liteConfig.detectedTier)
    assertEquals(NovaPerfMode.ECO, liteConfig.activeMode)
    assertTrue(liteConfig.isUltraLowEnd)
    assertFalse(liteConfig.prewarmOnBoot)
    assertFalse(liteConfig.allowBackdropBlur)
    assertFalse(liteConfig.allowInfiniteUiAnimations)
    assertFalse(liteConfig.enablePulseAnimations)
    assertEquals(0, liteConfig.wallpaperPatternDetailLevel)
    assertEquals(0, liteConfig.gifPrewarmBatchSize)
    assertEquals(140, liteConfig.decryptedMessageCacheSize)
    assertEquals(96, liteConfig.maxAvatarDecodePx)
    assertEquals(18, liteConfig.maxAvatarCacheEntries)
    assertEquals(75, liteConfig.maxVisibleMessagesWindow)
    assertEquals(4, liteConfig.maxChatSearchCacheRooms)
    assertEquals(6L, liteConfig.maxGifDiskCacheMb)

    // Restore clean defaults for subsequent tests
    prefs.setLiteResourceMode(false)
    prefs.setShowStoriesStrip(true)
    prefs.setShowGamesTab(true)
    prefs.setShowMusicPlayerFeature(true)
    prefs.setAppFont(NovaAppFont.SYSTEM)
    prefs.setMessageFontScale(1.0f)
  }

  @Test
  fun settingsScreen_switchesExtraFonts_liteMode_andModularToggles() {
    var settingsState by mutableStateOf(NovaSettingsState())
    var optimizationCount = 0

    composeRule.setContent {
      NovaTheme(
        messengerAccent = settingsState.messengerAccent,
        appFont = settingsState.appFont,
        appLanguage = settingsState.appLanguage,
      ) {
        SettingsScreen(
          settings = settingsState,
          onSetThemeMode = { settingsState = settingsState.copy(themeMode = it) },
          onSetPerfMode = { mode -> settingsState = settingsState.copy(perfMode = mode) },
          onSetNotificationsEnabled = {},
          onSetCompactMessages = { settingsState = settingsState.copy(compactMessages = it) },
          onSetPasscode = {},
          onDisablePasscode = {},
          onLockNow = {},
          onSignOut = {},
          onSetMessageFontScale = { scale ->
            settingsState = settingsState.copy(messageFontScale = scale)
          },
          onSetAppFont = { font ->
            settingsState = settingsState.copy(appFont = font)
          },
          onSetMessengerAccent = { accent ->
            settingsState = settingsState.copy(messengerAccent = accent)
          },
          onSetDefaultBubbleShape = { shape ->
            settingsState = settingsState.copy(defaultBubbleShape = shape)
          },
          onSetDefaultBubbleCornerRadiusDp = { dp ->
            settingsState = settingsState.copy(defaultBubbleCornerRadiusDp = dp)
          },
          onSetDefaultBubbleTailStyle = { tail ->
            settingsState = settingsState.copy(defaultBubbleTailStyle = tail)
          },
          onSetQuickReactionEmoji = { emoji ->
            settingsState = settingsState.copy(quickReactionEmoji = emoji)
          },
          onRunDeepOptimization = { optimizationCount++ },
          onSetLiteResourceMode = { enabled ->
            settingsState = settingsState.copy(
              liteResourceMode = enabled,
              perfMode = if (enabled) NovaPerfMode.ECO else NovaPerfMode.AUTO,
              liquidGlassEnabled = !enabled,
              uiAnimationsEnabled = !enabled,
              autoPlayGifs = !enabled,
            )
          },
          onSetShowStoriesStrip = { settingsState = settingsState.copy(showStoriesStrip = it) },
          onSetShowGamesTab = { settingsState = settingsState.copy(showGamesTab = it) },
          onSetShowMusicPlayerFeature = { settingsState = settingsState.copy(showMusicPlayerFeature = it) },
          onSetLiquidGlassEnabled = { settingsState = settingsState.copy(liquidGlassEnabled = it) },
          onSetUiAnimationsEnabled = { settingsState = settingsState.copy(uiAnimationsEnabled = it) },
          onSetAutoPlayGifs = { settingsState = settingsState.copy(autoPlayGifs = it) },
          onSetAutoCacheMedia = { settingsState = settingsState.copy(autoCacheMedia = it) },
          onSetLinkPreviewsEnabled = { settingsState = settingsState.copy(linkPreviewsEnabled = it) },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_optimization_card"))
    composeRule.onNodeWithTag("settings_run_optimization_button").performClick()
    composeRule.waitForIdle()
    assertEquals(1, optimizationCount)

    // Lite & Modular section
    composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_lite_features_card"))
    composeRule.onNodeWithTag("settings_perf_mode_ECO").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(NovaPerfMode.ECO, settingsState.perfMode)

    composeRule.onNodeWithTag("settings_lite_mode_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(settingsState.liteResourceMode)
    assertFalse(settingsState.liquidGlassEnabled)

    composeRule.onNodeWithTag("settings_toggle_stories_strip_switch").performScrollTo().performClick()
    composeRule.onNodeWithTag("settings_toggle_games_tab_switch").performScrollTo().performClick()
    composeRule.onNodeWithTag("settings_toggle_music_feature_switch").performScrollTo().performClick()
    composeRule.onNodeWithTag("settings_lite_auto_cache_switch").performScrollTo().performClick()
    composeRule.onNodeWithTag("settings_lite_link_previews_switch").performScrollTo().performClick()
    composeRule.onNodeWithTag("settings_lite_compact_switch").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertFalse(settingsState.showStoriesStrip)
    assertFalse(settingsState.showGamesTab)
    assertFalse(settingsState.showMusicPlayerFeature)
    assertFalse(settingsState.autoCacheMedia)
    assertFalse(settingsState.linkPreviewsEnabled)
    assertTrue(settingsState.compactMessages)

    // Typography & new bundled fonts
    composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_typography_card"))
    composeRule.onNodeWithTag("settings_typography_card").assertIsDisplayed()
    composeRule.onNodeWithTag("settings_font_preview_bubble").assertIsDisplayed()
    composeRule.onNodeWithTag("settings_font_scale_value").assertIsDisplayed()
    composeRule.onNodeWithTag("settings_font_scale_chip_100").assertIsDisplayed()

    composeRule.onNodeWithTag("settings_font_scale_chip_130").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(1.30f, settingsState.messageFontScale, 0.01f)
    composeRule.onNodeWithTag("settings_font_scale_value").assertIsDisplayed()

    composeRule.onNodeWithTag("settings_font_family_SYSTEM").performScrollTo().performClick()
    composeRule.onNodeWithTag("settings_font_family_MONO").performScrollTo().performClick()
    composeRule.onNodeWithTag("settings_font_family_SERIF").performScrollTo().performClick()
    composeRule.onNodeWithTag("settings_font_family_INTER").performScrollTo().performClick()
    composeRule.onNodeWithTag("settings_font_family_LORA").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(NovaAppFont.LORA, settingsState.appFont)

    composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_accent_EMERALD_MATRIX"))
    composeRule.onNodeWithTag("settings_accent_EMERALD_MATRIX").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(MessengerAccentPalette.EMERALD_MATRIX, settingsState.messengerAccent)

    composeRule.onNodeWithTag("settings_bubble_style_toggle").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_bubble_shape_PILL").performScrollTo().performClick()
    composeRule.onNodeWithTag("settings_bubble_tail_TELEGRAM_CURVE").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(ChatBubbleShapeStyle.PILL, settingsState.defaultBubbleShape)
    assertEquals(BubbleTailStyle.TELEGRAM_CURVE, settingsState.defaultBubbleTailStyle)

    assertTrue(settingsState.appFont == NovaAppFont.LORA)
  }

  @Test
  fun chatRoomScreen_rendersScaledMessages_replyQuotes_andTranslationsWithoutCrash() {
    val room = ChatRoom(
      id = "dm_font_scale",
      title = "Алиса",
      chatType = ChatType.DIRECT.name,
      memberUids = listOf("u_me", "u_alice"),
    )
    val msg = DecryptedMessage(
      raw = ChatMessage(
        id = "msg_scaled_1",
        chatId = room.id,
        senderId = "u_alice",
        senderName = "Алиса",
        senderType = SenderType.USER.name,
        messageType = MessageType.TEXT.name,
        replyToMessageId = "msg_0",
        replyToSenderName = "Вы",
        replyToPreview = "Проверяем крупный шрифт",
      ),
      text = "Hello! Typography and scaling work smoothly.",
    )
    val translations = mapOf(
      "msg_scaled_1" to MessageTranslationEntry(
        messageId = "msg_scaled_1",
        targetLanguage = NovaAppLanguage.RUSSIAN,
        translatedText = "Привет! Типографика и масштаб работают плавно.",
        isExpanded = true,
      ),
    )

    composeRule.setContent {
      NovaTheme(
        appFont = NovaAppFont.LORA,
        appLanguage = NovaAppLanguage.ENGLISH,
      ) {
        ChatRoomScreen(
          chatRoom = room,
          currentUserId = "u_me",
          messagesState = UiState.Success(listOf(msg)),
          commentsState = UiState.Success(emptyList()),
          activeCommentMessage = null,
          aiStreamState = AiStreamState.Idle,
          chatPref = null,
          compactMode = false,
          showBackButton = true,
          globalFontScale = 1.35f,
          currentAppFont = NovaAppFont.LORA,
          translatedMessages = translations,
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
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("message_reply_quote_msg_scaled_1", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("translated_message_block_msg_scaled_1", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithText("Привет! Типографика и масштаб работают плавно.", useUnmergedTree = true)
      .assertIsDisplayed()
    composeRule.onNodeWithText("Message", useUnmergedTree = true).assertIsDisplayed()
  }
}
