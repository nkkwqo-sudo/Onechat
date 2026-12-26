package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.CustomStickerItem
import com.example.data.model.CustomStickerPack
import com.example.data.model.DirectoryProfile
import com.example.data.model.GlobalSearchResults
import com.example.data.model.PrivateUserDoc
import com.example.data.model.SearchFilterCategory
import com.example.data.model.SharedStickerPackKind
import com.example.data.model.SharedStickerPackPayload
import com.example.data.model.UiState
import com.example.data.repository.AiStreamState
import com.example.ui.components.ConsoleStickerPackManagerSection
import com.example.ui.components.decodePortableStickerPackJson
import com.example.ui.components.encodePortableStickerPackJson
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.ChatsHomeScreen
import com.example.ui.theme.NovaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NovaStickersAndGesturesTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun portableStickerPackCodecHandlesEdgeCasesAndSanitizesUrls() {
    assertTrue(decodePortableStickerPackJson("").isFailure)
    assertTrue(decodePortableStickerPackJson("   ").isFailure)
    assertTrue(decodePortableStickerPackJson("[]").isFailure)
    assertTrue(decodePortableStickerPackJson("""{"title":"Без стикеров"}""").isFailure)
    assertTrue(decodePortableStickerPackJson("""{"title":"Пусто","stickers":[]}""").isFailure)

    val sanitizedInput = """
      {
        "__nova_pack__": 1,
        "id": "safe_pack",
        "title": "Безопасный набор",
        "badge": "🛡️",
        "stickers": [
          {
            "id": "s_js",
            "l": "JS",
            "e": "⚠️",
            "u": "javascript:alert(1)",
            "b64": "data:image/png;base64,iVBORw0KGgo="
          },
          {
            "id": "s_file",
            "l": "File",
            "e": "📁",
            "u": "file:///etc/passwd",
            "b64": "data:image/webp;base64,UklGRg=="
          },
          {
            "id": "s_https",
            "l": "Valid",
            "e": "✨",
            "u": "https://cdn.example.com/sticker.png",
            "b64": "data:image/jpeg;base64,/9j/4AAQ"
          }
        ]
      }
    """.trimIndent()

    val decoded = decodePortableStickerPackJson(sanitizedInput).getOrThrow()
    assertEquals("safe_pack", decoded.id)
    assertEquals("Безопасный набор", decoded.title)
    assertEquals(3, decoded.stickers.size)
    assertEquals("", decoded.stickers[0].imageUrl)
    assertEquals("iVBORw0KGgo=", decoded.stickers[0].inlineBase64)
    assertEquals("", decoded.stickers[1].imageUrl)
    assertEquals("UklGRg==", decoded.stickers[1].inlineBase64)
    assertEquals("https://cdn.example.com/sticker.png", decoded.stickers[2].imageUrl)
    assertEquals("/9j/4AAQ", decoded.stickers[2].inlineBase64)

    val oversizedPack = CustomStickerPack(
      id = "big_pack",
      title = "Большой набор",
      badgeEmoji = "🎯",
      stickers = (1..40).map { idx ->
        CustomStickerItem(
          id = "stk_$idx",
          label = "С$idx",
          emoji = "🔥",
          startHex = 0xFF06B6D4L,
          endHex = 0xFF2563EBL,
        )
      },
    )
    val encodedOversized = encodePortableStickerPackJson(oversizedPack)
    val roundTripped = decodePortableStickerPackJson(encodedOversized).getOrThrow()
    assertEquals(32, roundTripped.stickers.size)
    assertEquals("big_pack", roundTripped.id)
    assertEquals("Большой набор", roundTripped.title)
    assertEquals("stk_1", roundTripped.stickers.first().id)
    assertEquals("stk_32", roundTripped.stickers.last().id)
  }

  @Test
  fun consoleStickerPackManagerImportValidateShareExportAndToggleWork() {
    val existingPack = CustomStickerPack(
      id = "pack_alpha",
      title = "Альфа",
      badgeEmoji = "⚡",
      stickers = listOf(
        CustomStickerItem(
          id = "a1",
          label = "Буст",
          emoji = "🚀",
          startHex = 0xFF06B6D4L,
          endHex = 0xFF2563EBL,
        ),
      ),
    )
    val targetRoom = ChatRoom(
      id = "room_team",
      title = "Команда Дизайна",
      chatType = ChatType.GROUP.name,
      memberUids = listOf("me", "alex"),
    )

    var importedPack: CustomStickerPack? = null
    var sharedRoom: ChatRoom? = null
    var sharedPayload: SharedStickerPackPayload? = null
    var deletedPackId: String? = null

    composeRule.setContent {
      NovaTheme {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
          ConsoleStickerPackManagerSection(
            customStickerPacks = listOf(existingPack),
            availableChats = listOf(targetRoom),
            isUploadingStickerImage = false,
            onCreateCustomPack = { _, _, _ -> },
            onUploadStickerImageForNewPack = { _, _ -> },
            onAddStickerFromPhotoToPack = { _, _, _ -> },
            onDeleteCustomPack = { deletedPackId = it },
            onShareStickerPackToChat = { room, payload ->
              sharedRoom = room
              sharedPayload = payload
            },
            onImportCustomPack = { importedPack = it },
          )
        }
      }
    }

    composeRule.onNodeWithTag("console_sticker_pack_title_input").assertIsDisplayed()
    composeRule.onNodeWithTag("console_toggle_sticker_creator_button").performClick()
    composeRule.onNodeWithTag("console_sticker_pack_title_input").assertDoesNotExist()
    composeRule.onNodeWithTag("console_toggle_sticker_creator_button").performClick()
    composeRule.onNodeWithTag("console_sticker_pack_title_input").assertIsDisplayed()

    composeRule.onNodeWithTag("console_sticker_import_button").performScrollTo().performClick()
    composeRule.onNodeWithTag("console_sticker_import_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("console_sticker_import_input").performTextInput("not json")
    composeRule.onNodeWithTag("console_sticker_import_confirm_button").performClick()
    composeRule.onNodeWithText("Ожидается JSON-код стикерпака").assertIsDisplayed()

    val validJson = encodePortableStickerPackJson(
      CustomStickerPack(
        id = "pack_imported",
        title = "Импорт",
        badgeEmoji = "🌟",
        stickers = listOf(CustomStickerItem(id = "i1", label = "Круто", emoji = "😎")),
      ),
    )
    composeRule.onNodeWithTag("console_sticker_import_input").performClick()
    composeRule.onNodeWithText("Отмена").performClick()
    composeRule.onNodeWithTag("console_sticker_import_button").performScrollTo().performClick()
    composeRule.onNodeWithTag("console_sticker_import_input").performTextInput(validJson)
    composeRule.onNodeWithTag("console_sticker_import_confirm_button").performClick()

    assertNotNull(importedPack)
    assertEquals("pack_imported", importedPack?.id)
    assertEquals("Импорт", importedPack?.title)

    composeRule.onNodeWithTag("console_pack_export_pack_alpha").performScrollTo().performClick()
    composeRule.onNodeWithText("JSON-код «Альфа» скопирован", substring = true)
      .performScrollTo()
      .assertIsDisplayed()

    composeRule.onNodeWithTag("console_pack_share_pack_alpha").performScrollTo().performClick()
    composeRule.onNodeWithText("Команда Дизайна").performClick()
    assertEquals("room_team", sharedRoom?.id)
    assertEquals(SharedStickerPackKind.CUSTOM, sharedPayload?.kind)
    assertEquals("pack_alpha", sharedPayload?.packId)

    composeRule.onNodeWithTag("console_pack_delete_pack_alpha").performScrollTo().performClick()
    assertEquals("pack_alpha", deletedPackId)
  }

  @Test
  fun chatsHomeExtractedSearchBarFilterRecentAndClearWork() {
    var query by mutableStateOf("")
    var selectedFilter by mutableStateOf(SearchFilterCategory.ALL)
    var usedRecent: String? = null
    var removedRecent: String? = null
    var clearedRecents = false

    composeRule.setContent {
      NovaTheme {
        ChatsHomeScreen(
          currentUserId = "me",
          myProfile = DirectoryProfile(userId = "me", displayName = "Никита"),
          chatsState = UiState.Success(emptyList()),
          directoryState = UiState.Success(emptyList()),
          chatPrefs = emptyMap(),
          selectedChatId = null,
          searchQuery = query,
          globalSearchResults = GlobalSearchResults(filterCategory = selectedFilter),
          onSearchQueryChange = { query = it },
          onSelectChat = {},
          onOpenMessageResult = { _, _ -> },
          onOpenDirectWith = {},
          onCreateGroupOrChannel = { _, _, _, _, _, _, _ -> },
          onOpenProfile = {},
          searchFilterCategory = selectedFilter,
          onSelectSearchFilter = { selectedFilter = it },
          recentSearches = listOf("проект", "встреча"),
          onUseRecentSearch = {
            usedRecent = it
            query = it
          },
          onRemoveRecentSearch = { removedRecent = it },
          onClearRecentSearches = { clearedRecents = true },
        )
      }
    }

    composeRule.onNodeWithTag("chats_search_input").performClick()
    composeRule.onNodeWithTag("search_filter_chips_row").assertIsDisplayed()
    composeRule.onNodeWithTag("recent_searches_panel").assertIsDisplayed()

    composeRule.onNodeWithTag("remove_recent_search_0").performClick()
    assertEquals("проект", removedRecent)

    composeRule.onNodeWithTag("clear_recent_searches_button").performClick()
    assertTrue(clearedRecents)

    composeRule.onNodeWithTag("recent_search_chip_1").performClick()
    assertEquals("встреча", usedRecent)
    assertEquals("встреча", query)

    composeRule.onNodeWithTag("search_filter_chip_MESSAGES").performClick()
    assertEquals(SearchFilterCategory.MESSAGES, selectedFilter)

    composeRule.onNodeWithTag("clear_search_button").performClick()
    assertEquals("", query)
    assertEquals(SearchFilterCategory.ALL, selectedFilter)
  }

  @Test
  fun chatsHomeSwipeGesturesPinArchiveAiGuardAndArchivedRowWork() {
    val aiRoom = ChatRoom(
      id = "ai_assistant",
      title = "ИИ-ассистент",
      chatType = ChatType.AI.name,
      memberUids = listOf("me"),
      lastMessagePreview = "Чем помочь?",
    )
    val directRoom = ChatRoom(
      id = "direct_1",
      title = "Мария",
      chatType = ChatType.DIRECT.name,
      memberUids = listOf("me", "maria"),
      lastMessagePreview = "Созвон в 18:00",
    )
    val archivedRoom = ChatRoom(
      id = "group_archived",
      title = "Старый проект",
      chatType = ChatType.GROUP.name,
      memberUids = listOf("me", "maria"),
      lastMessagePreview = "Закрыто",
    )
    val pinnedEvents = mutableListOf<String>()
    val archiveEvents = mutableListOf<String>()

    composeRule.setContent {
      NovaTheme {
        ChatsHomeScreen(
          currentUserId = "me",
          myProfile = DirectoryProfile(userId = "me", displayName = "Никита"),
          chatsState = UiState.Success(listOf(aiRoom, directRoom, archivedRoom)),
          directoryState = UiState.Success(
            listOf(DirectoryProfile(userId = "maria", displayName = "Мария")),
          ),
          chatPrefs = mapOf(
            "group_archived" to PrivateUserDoc(archived = true),
          ),
          selectedChatId = null,
          searchQuery = "",
          globalSearchResults = GlobalSearchResults(),
          onSearchQueryChange = {},
          onSelectChat = {},
          onOpenMessageResult = { _, _ -> },
          onOpenDirectWith = {},
          onCreateGroupOrChannel = { _, _, _, _, _, _, _ -> },
          onOpenProfile = {},
          onTogglePinChat = { pinnedEvents.add(it.id) },
          onToggleArchiveChat = { archiveEvents.add(it.id) },
        )
      }
    }

    composeRule.onNodeWithTag("chats_pull_to_refresh").assertIsDisplayed()
    composeRule.onNodeWithTag("chat_swipe_row_ai_assistant").assertDoesNotExist()
    composeRule.onNodeWithTag("archived_folder_row").assertIsDisplayed()

    composeRule.onNodeWithTag("chat_swipe_row_direct_1").performTouchInput {
      swipeRight()
    }
    composeRule.waitForIdle()
    assertTrue("Swipe right should pin direct_1", "direct_1" in pinnedEvents)

    composeRule.onNodeWithTag("chat_swipe_row_direct_1").performTouchInput {
      swipeLeft()
    }
    composeRule.waitForIdle()
    assertTrue("Swipe left should archive direct_1", "direct_1" in archiveEvents)

    composeRule.onNodeWithTag("archived_folder_row").performClick()
    composeRule.onAllNodesWithText("Старый проект").assertCountEquals(2)
  }

  @Test
  fun chatRoomLeftEdgeSwipeBackTriggersOnBack() {
    var backCount = 0
    val room = ChatRoom(
      id = "direct_swipe",
      title = "Иван",
      chatType = ChatType.DIRECT.name,
      memberUids = listOf("me", "ivan"),
    )

    composeRule.setContent {
      NovaTheme {
        ChatRoomScreen(
          chatRoom = room,
          currentUserId = "me",
          messagesState = UiState.Success(emptyList()),
          commentsState = UiState.Success(emptyList()),
          activeCommentMessage = null,
          aiStreamState = AiStreamState.Idle,
          chatPref = null,
          compactMode = true,
          showBackButton = true,
          onBack = { backCount++ },
          onSendMessage = {},
          onSendSticker = { _, _, _ -> },
          onToggleReaction = { _, _ -> },
          onOpenComments = {},
          onSendComment = {},
          onToggleMute = {},
          onUpdateChatNotificationDetails = { _, _, _ -> },
          modifier = Modifier.fillMaxSize(),
        )
      }
    }

    composeRule.onRoot().performTouchInput {
      val edgeStart = Offset(10.dp.toPx(), centerY)
      val dragEnd = Offset(220.dp.toPx(), centerY)
      swipe(start = edgeStart, end = dragEnd, durationMillis = 180)
    }
    composeRule.waitForIdle()
    assertEquals(1, backCount)
    assertFalse(backCount > 1)
  }

  @Test
  fun cameraErgonomicControlsToggleAndCloseWork() {
    var closed = false
    composeRule.setContent {
      NovaTheme {
        com.example.ui.components.ChatCameraCaptureDialog(
          onDismiss = { closed = true },
          onMediaCaptured = { _, _, _ -> },
          onPickFromStorage = {},
        )
      }
    }

    composeRule.onNodeWithTag("chat_camera_capture_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("camera_open_settings_button").assertIsDisplayed()
    composeRule.onNodeWithTag("camera_zoom_pill").assertIsDisplayed()
    composeRule.onNodeWithTag("camera_zoom_0_5x").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("camera_zoom_1x").assertIsDisplayed()
    composeRule.onNodeWithTag("camera_zoom_2x").assertIsDisplayed()
    composeRule.onNodeWithTag("camera_grid_button").assertIsDisplayed()
    composeRule.onNodeWithTag("camera_timer_button").assertIsDisplayed()
    composeRule.onNodeWithTag("camera_flash_button").assertIsDisplayed()
    composeRule.onNodeWithTag("camera_mode_photo_tab").assertIsDisplayed()
    composeRule.onNodeWithTag("camera_mode_video_tab").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("camera_shutter_button").assertIsDisplayed()
    composeRule.onNodeWithTag("camera_flip_button").assertIsDisplayed()
    composeRule.onNodeWithTag("camera_pick_storage_button").assertIsDisplayed()
    composeRule.onNodeWithTag("camera_close_button").performClick()
    assertTrue(closed)
  }

  @Test
  fun stickerStudioHtmlIncludesCropAndScaleTool() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    val html = context.assets.open("sticker_studio/index.html").bufferedReader().use { it.readText() }
    assertTrue(html.contains("id=\"cropModal\""))
    assertTrue(html.contains("id=\"cropCanvas\""))
    assertTrue(html.contains("id=\"cropZoomSlider\""))
    assertTrue(html.contains("id=\"cropRotateBtn\""))
    assertTrue(html.contains("id=\"cropResetBtn\""))
    assertTrue(html.contains("id=\"cropOutlineToggle\""))
    assertTrue(html.contains("id=\"cropApplyBtn\""))
    assertTrue(html.contains("id=\"cropFilterRow\""))
    assertTrue(html.contains("data-filter=\"grayscale\""))
    assertTrue(html.contains("data-filter=\"sepia\""))
    assertTrue(html.contains("data-filter=\"contrast\""))
    assertTrue(html.contains("applyPixelFilter"))
    assertTrue(html.contains("id=\"draftAnimToggle\""))
    assertTrue(html.contains("id=\"packsAnimToggle\""))
    assertTrue(html.contains("@keyframes sticker-wobble"))
    assertTrue(html.contains("@keyframes sticker-pulse"))
    assertTrue(html.contains("setPreviewAnimation"))
    assertTrue(html.contains("computeCropMetrics"))
    assertTrue(html.contains("id=\"glassBlurSlider\""))
    assertTrue(html.contains("id=\"ecoModeToggle\""))
    assertTrue(html.contains("id=\"studioSettingsPanel\""))
    assertTrue(html.contains("id=\"cardFavorites\""))
    assertTrue(html.contains("id=\"favoritesStrip\""))
    assertTrue(html.contains("data-tab=\"favorites\""))
    assertTrue(html.contains("NovaAndroidStickers"))
    assertTrue(html.contains("--glass-blur"))
    assertTrue(html.contains("body.eco-mode"))
    assertFalse(html.contains("innerHTML"))
  }

  @Test
  fun consoleHeaderGlassBlurSliderAndEcoModeWork() {
    var blurValue = 18f
    var selectedNeon = com.example.ui.components.NovaGlassNeonColor.ADAPTIVE
    val ecoConfig = com.example.performance.NovaPerfConfig(
      activeMode = com.example.performance.NovaPerfMode.ECO,
      detectedTier = com.example.performance.SocTier.ENTRY,
      allowBackdropBlur = false,
      allowInfiniteUiAnimations = false,
      cardShadowElevationDp = 0,
    )
    assertTrue(ecoConfig.isEcoMode)
    assertEquals(0f, ecoConfig.effectiveBlurDp(24f), 0.01f)

    composeRule.setContent {
      NovaTheme {
        androidx.compose.runtime.CompositionLocalProvider(
          com.example.performance.LocalNovaPerf provides com.example.performance.NovaPerfConfig(
            activeMode = com.example.performance.NovaPerfMode.BALANCED,
            detectedTier = com.example.performance.SocTier.MID,
          ),
        ) {
          com.example.ui.components.ConsoleOverviewHeader(
            isNetworkAvailable = true,
            isPasswordVerified = true,
            perfMode = com.example.performance.NovaPerfMode.BALANCED,
            hasUpdateAvailable = false,
            minimalMode = false,
            selectedCategory = com.example.ui.components.ConsoleCategory.ALL,
            onSelectCategory = {},
            glassBlurIntensityDp = blurValue,
            onSetGlassBlurIntensityDp = { blurValue = it },
            glassNeonColor = selectedNeon,
            onSetGlassNeonColor = { selectedNeon = it },
          )
        }
      }
    }

    composeRule.onNodeWithTag("console_glass_blur_slider").assertIsDisplayed()
    composeRule.onNodeWithTag("console_glass_blur_value").assertIsDisplayed()
    composeRule.onNodeWithText("18 px").assertIsDisplayed()
    composeRule.onNodeWithTag("console_glass_neon_picker").assertIsDisplayed()
    composeRule.onNodeWithTag("console_glass_neon_CYBER_CYAN").performClick()
    assertEquals(com.example.ui.components.NovaGlassNeonColor.CYBER_CYAN, selectedNeon)
  }

  @Test
  fun consoleHeaderDisablesGlassBlurInEcoMode() {
    composeRule.setContent {
      NovaTheme {
        androidx.compose.runtime.CompositionLocalProvider(
          com.example.performance.LocalNovaPerf provides com.example.performance.NovaPerfConfig(
            activeMode = com.example.performance.NovaPerfMode.ECO,
            detectedTier = com.example.performance.SocTier.ENTRY,
            allowBackdropBlur = false,
            allowInfiniteUiAnimations = false,
            cardShadowElevationDp = 0,
          ),
        ) {
          com.example.ui.components.ConsoleOverviewHeader(
            isNetworkAvailable = true,
            isPasswordVerified = false,
            perfMode = com.example.performance.NovaPerfMode.ECO,
            hasUpdateAvailable = false,
            minimalMode = false,
            selectedCategory = com.example.ui.components.ConsoleCategory.ALL,
            onSelectCategory = {},
            glassBlurIntensityDp = 24f,
            onSetGlassBlurIntensityDp = {},
          )
        }
      }
    }

    composeRule.onNodeWithText("Выкл (Эко)").assertIsDisplayed()
    composeRule.onNodeWithText("Отключено в режиме «Эко» для плавной работы на слабых телефонах.").assertIsDisplayed()
  }

  @Test
  fun favoriteStickersQuickAccessTabAndPortableCodecWork() {
    val favSticker = CustomStickerItem(
      id = "fav_rocket",
      label = "Ракета",
      emoji = "🚀",
      startHex = 0xFF06B6D4L,
      endHex = 0xFF2563EBL,
    )
    val encoded = com.example.data.model.encodePortableFavoriteStickersJson(listOf(favSticker))
    val decoded = com.example.data.model.decodePortableFavoriteStickersJson(encoded)
    assertEquals(1, decoded.size)
    assertEquals("fav_rocket", decoded.first().id)
    assertEquals("Ракета", decoded.first().label)

    var sentSticker: CustomStickerItem? = null
    var toggledSticker: CustomStickerItem? = null

    composeRule.setContent {
      NovaTheme {
        com.example.ui.components.StickerPickerSheetContent(
          favoriteCustomStickers = listOf(favSticker),
          onToggleFavoriteCustomSticker = { toggledSticker = it },
          onStickerSelected = {},
          onCustomStickerSelected = { sentSticker = it },
        )
      }
    }

    composeRule.onNodeWithTag("picker_sticker_pack_favorites").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("favorite_sticker_item_fav_rocket").assertIsDisplayed().performClick()
    assertEquals("fav_rocket", sentSticker?.id)

    composeRule.onNodeWithTag("picker_favorite_item_star_fav_rocket").performClick()
    assertEquals("fav_rocket", toggledSticker?.id)
  }

  @Test
  fun stickerStudioHtmlIncludesCategoryTagsAndLiveSearch() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    val html = context.assets.open("sticker_studio/index.html").bufferedReader().use { it.readText() }
    assertTrue(html.contains("id=\"packCategoryPicker\""))
    assertTrue(html.contains("id=\"packsCategoryFilter\""))
    assertTrue(html.contains("id=\"favoritesSearchInput\""))
    assertTrue(html.contains("id=\"favoritesSearchClear\""))
    assertTrue(html.contains("id=\"packsSearchInput\""))
    assertTrue(html.contains("id=\"packsSearchClear\""))
    assertTrue(html.contains("PACK_CATEGORIES"))
    assertTrue(html.contains("matchesStickerQuery"))
    assertTrue(html.contains("normalizePackCategory"))
    assertFalse(html.contains("innerHTML"))
  }

  @Test
  fun consoleStickerSectionCategoryTagsAndLiveSearchFilterWork() {
    val packMemes = CustomStickerPack(
      id = "pack_memes",
      title = "Мемный набор",
      badgeEmoji = "😂",
      category = "Мемы",
      stickers = listOf(
        CustomStickerItem(id = "s_lol", label = "Смешно", emoji = "😂"),
      ),
    )
    val packAnimals = CustomStickerPack(
      id = "pack_animals",
      title = "Пушистые",
      badgeEmoji = "🐱",
      category = "Животные",
      stickers = listOf(
        CustomStickerItem(id = "s_cat", label = "Котик", emoji = "🐱"),
      ),
    )

    val portableJson = com.example.ui.components.encodePortableStickerPackJson(packMemes)
    val decoded = com.example.ui.components.decodePortableStickerPackJson(portableJson).getOrNull()
    assertEquals("Мемы", decoded?.category)

    var createdCategory = ""
    composeRule.setContent {
      NovaTheme {
        androidx.compose.foundation.lazy.LazyColumn {
          item {
            com.example.ui.components.ConsoleStickerPackManagerSection(
              customStickerPacks = listOf(packMemes, packAnimals),
              availableChats = emptyList(),
              isUploadingStickerImage = false,
              onCreateCustomPack = { _, _, _ -> },
              onCreateCustomPackWithCategory = { _, _, category, _ ->
                createdCategory = category
              },
              onUploadStickerImageForNewPack = { _, _ -> },
              onAddStickerFromPhotoToPack = { _, _, _ -> },
              onDeleteCustomPack = {},
              onShareStickerPackToChat = { _, _ -> },
              onImportCustomPack = {},
              favoriteStickers = listOf(
                CustomStickerItem(id = "fav_1", label = "Котик", emoji = "🐱"),
                CustomStickerItem(id = "fav_2", label = "Ракета", emoji = "🚀"),
              ),
            )
          }
        }
      }
    }

    // Category tag selector in creator
    composeRule.onNodeWithTag("console_pack_category_chip_Реакции").performScrollTo().assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("console_sticker_pack_title_input").performScrollTo().performTextInput("Новые реакции")
    composeRule.onNodeWithTag("console_sticker_add_emoji_button").performScrollTo().performClick()
    composeRule.onNodeWithTag("console_sticker_save_pack_button").performScrollTo().performClick()
    assertEquals("Реакции", createdCategory)

    // Live search in Favorites filters down to matching label/emoji
    composeRule.onNodeWithTag("console_favorites_search_input").performScrollTo().assertIsDisplayed().performTextInput("Ракета")
    composeRule.onNodeWithTag("console_favorite_stickers_strip").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("console_fav_strip_star_fav_2").assertIsDisplayed()
    composeRule.onNodeWithTag("console_fav_strip_star_fav_1").assertDoesNotExist()

    // Live search & category filter in Packs
    composeRule.onNodeWithTag("console_packs_filter_row").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("console_packs_filter_Животные").performScrollTo().assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("console_pack_card_pack_animals").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("console_pack_card_pack_memes").assertDoesNotExist()

    composeRule.onNodeWithTag("console_packs_filter_row").performScrollTo()
    composeRule.onNodeWithTag("console_packs_filter_Все").performScrollTo().performClick()
    composeRule.onNodeWithTag("console_packs_search_input").performScrollTo().performTextInput("Кот")
    composeRule.onNodeWithTag("console_pack_card_pack_animals").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("console_pack_card_pack_memes").assertDoesNotExist()
  }
}
