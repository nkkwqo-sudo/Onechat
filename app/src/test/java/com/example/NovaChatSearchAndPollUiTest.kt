package com.example

import android.Manifest
import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.audio.VoiceRecordingState
import com.example.data.local.DEFAULT_INSTALLED_STICKER_PACK_IDS
import com.example.data.local.NovaPreferences
import com.example.data.local.NovaSettingsState
import com.example.data.model.AppUpdateInfo
import com.example.data.model.AvatarAnimationStyle
import com.example.data.model.AvatarCornerStyle
import com.example.data.model.ChatBubbleAccent
import com.example.data.model.ChatBubbleShapeStyle
import com.example.data.model.ChatFontScale
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.ChatWallpaperPattern
import com.example.data.model.ChatWallpaperResolver
import com.example.data.model.CustomStickerItem
import com.example.data.model.CustomStickerPack
import com.example.data.model.DecryptedMessage
import com.example.data.model.DirectoryProfile
import com.example.data.model.GlobalSearchResults
import com.example.data.model.MessageDeliveryStatus
import com.example.data.model.MessageType
import com.example.data.model.MessengerAccentPalette
import com.example.data.model.MusicPlaylist
import com.example.data.model.MusicRepeatMode
import com.example.data.model.MusicTrackSource
import com.example.data.model.NovaMusicPlayerState
import com.example.data.model.NovaMusicTrack
import com.example.data.model.PrivacyAudience
import com.example.data.model.PrivateUserDoc
import com.example.data.model.RemoteStickerItem
import com.example.data.model.StorageStickerPack
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.model.UserStatusStory
import com.example.ui.components.AddStatusStorySheet
import com.example.ui.components.NovaMusicPlayerSheet
import com.example.ui.components.StatusStoryViewerDialog
import com.example.ui.components.StickerManagerModalSheet
import com.example.ui.components.TelegramMusicMiniBar
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.ChatsHomeScreen
import com.example.ui.screens.EmployeeConsoleScreen
import com.example.ui.screens.MiniGamesScreen
import com.example.ui.screens.ProfileAndIdScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.NovaTheme
import com.example.ui.viewmodel.NovaSearchMatcher
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NovaChatSearchAndPollUiTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun chatListSearchFiltersByContactNameAndMessageContentInRealTime() {
    val peerAnna = DirectoryProfile(userId = "u_anna", novaId = "ID-1001", displayName = "Анна Морозова")
    val peerDmitry = DirectoryProfile(userId = "u_dmitry", novaId = "ID-1002", displayName = "Дмитрий Волков")
    val chatAnna = ChatRoom(
      id = "dm_anna",
      chatType = ChatType.DIRECT.name,
      title = "Личный чат",
      memberUids = listOf("u_me", "u_anna"),
      lastMessagePreview = "Отправила презентацию",
    )
    val chatDmitry = ChatRoom(
      id = "dm_dmitry",
      chatType = ChatType.DIRECT.name,
      title = "Личный чат",
      memberUids = listOf("u_me", "u_dmitry"),
      lastMessagePreview = "Встретимся у офиса в 15:00",
    )
    val allChats = listOf(chatAnna, chatDmitry)
    val directory = listOf(peerAnna, peerDmitry)

    var queryState by mutableStateOf("")
    composeRule.setContent {
      NovaTheme {
        val searchResults = if (queryState.isBlank()) {
          GlobalSearchResults()
        } else {
          GlobalSearchResults(
            query = queryState,
            matchingChats = NovaSearchMatcher.filterChats(allChats, directory, "u_me", queryState),
            matchingContacts = NovaSearchMatcher.filterContacts(directory, "u_me", queryState),
          )
        }
        ChatsHomeScreen(
          currentUserId = "u_me",
          myProfile = DirectoryProfile(userId = "u_me", novaId = "ID-0001", displayName = "Я"),
          chatsState = UiState.Success(allChats),
          directoryState = UiState.Success(directory),
          chatPrefs = emptyMap(),
          selectedChatId = null,
          searchQuery = queryState,
          globalSearchResults = searchResults,
          onSearchQueryChange = { queryState = it },
          onSelectChat = {},
          onOpenMessageResult = { _, _ -> },
          onOpenDirectWith = {},
          onCreateGroupOrChannel = { _, _, _, _, _, _, _ -> },
          onOpenProfile = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chat_item_dm_anna").assertIsDisplayed()
    composeRule.onNodeWithTag("chat_item_dm_dmitry").assertIsDisplayed()

    composeRule.onNodeWithTag("chats_search_input").performTextInput("Анна")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("search_chat_item_dm_anna").assertIsDisplayed()
    composeRule.onNodeWithTag("search_chat_item_dm_dmitry").assertDoesNotExist()

    composeRule.onNodeWithTag("clear_search_button").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("chats_search_input").performTextInput("офиса")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("search_chat_item_dm_dmitry").assertIsDisplayed()
    composeRule.onNodeWithTag("search_chat_item_dm_anna").assertDoesNotExist()
  }

  @Test
  fun localSearchInChatFiltersMessagesAndPollsVoteCorrectly() {
    val nowTs = Timestamp.now()
    val msg1 = DecryptedMessage(
      raw = ChatMessage(
        id = "m_1",
        chatId = "grp_1",
        senderId = "u_me",
        senderName = "Я",
        deliveryStatus = MessageDeliveryStatus.READ.name,
        deliveredAt = nowTs,
        readAt = nowTs,
      ),
      text = "Привет! Подготовь отчёт по спринту",
    )
    val msg2 = DecryptedMessage(
      raw = ChatMessage(
        id = "m_2",
        chatId = "grp_1",
        senderId = "u_peer",
        senderName = "Алиса",
      ),
      text = "Хорошо, отправлю вечером",
    )
    val pollMsg = DecryptedMessage(
      raw = ChatMessage(
        id = "m_poll",
        chatId = "grp_1",
        senderId = "u_me",
        senderName = "Я",
        messageType = MessageType.POLL.name,
        pollQuestion = "Время созвона?",
        pollOptions = listOf("10:00", "16:00"),
      ),
      text = "Время созвона?",
    )

    var votedOption = -1
    composeRule.setContent {
      NovaTheme {
        ChatRoomScreen(
          chatRoom = ChatRoom(
            id = "grp_1",
            chatType = ChatType.GROUP.name,
            title = "Команда",
            memberUids = listOf("u_me", "u_peer"),
            ownerId = "u_me",
          ),
          currentUserId = "u_me",
          messagesState = UiState.Success(listOf(msg1, msg2, pollMsg)),
          commentsState = UiState.Success(emptyList()),
          activeCommentMessage = null,
          aiStreamState = com.example.data.repository.AiStreamState.Idle,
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
          onVotePoll = { _, opt -> votedOption = opt },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("poll_option_m_poll_1").performClick()
    assertEquals(1, votedOption)

    // Open local search and filter to only matching messages
    composeRule.onNodeWithTag("chat_local_search_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chat_local_search_input").performTextInput("спринту")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chat_search_counter").assertIsDisplayed()
    composeRule.onNodeWithTag("chat_search_filter_toggle").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("message_bubble_m_1").assertIsDisplayed()
    composeRule.onNodeWithTag("message_status_m_1", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("date_separator_0").assertIsDisplayed()
    composeRule.onNodeWithTag("message_bubble_m_2").assertDoesNotExist()

    // Open message actions dialog and verify Copy button is present
    composeRule.onNodeWithTag("message_bubble_m_1").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("copy_message_action_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    // Sound engine executes safely without crashing in Robolectric JVM
    val appCtx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    com.example.audio.NovaSoundPlayer.playMessageSent(appCtx)
    com.example.audio.NovaSoundPlayer.playMessageReceived(appCtx)
    com.example.audio.NovaSoundPlayer.playNotificationSound(appCtx)

    // Non-matching query displays empty search state
    composeRule.onNodeWithTag("chat_local_search_input").performTextInput("xyz_none")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chat_local_search_empty").assertIsDisplayed()
    composeRule.onNodeWithText("Найдено: 1 / 1").assertDoesNotExist()
  }

  @Test
  fun draftShowsInChatListAndRestoresAndClearsInRoom() {
    val peerAnna = DirectoryProfile(userId = "u_anna", novaId = "ID-1001", displayName = "Анна")
    val chatAnna = ChatRoom(
      id = "dm_anna",
      chatType = ChatType.DIRECT.name,
      title = "Личный чат",
      memberUids = listOf("u_me", "u_anna"),
      lastMessagePreview = "Старое сообщение",
    )

    var showRoom by mutableStateOf(false)
    var savedDraft by mutableStateOf("Неотправленный текст")
    var sentMessage by mutableStateOf("")

    composeRule.setContent {
      NovaTheme {
        if (!showRoom) {
          ChatsHomeScreen(
            currentUserId = "u_me",
            myProfile = DirectoryProfile(userId = "u_me", novaId = "ID-0001", displayName = "Я"),
            chatsState = UiState.Success(listOf(chatAnna)),
            directoryState = UiState.Success(listOf(peerAnna)),
            chatPrefs = emptyMap(),
            chatDrafts = if (savedDraft.isBlank()) emptyMap() else mapOf("dm_anna" to savedDraft),
            selectedChatId = null,
            searchQuery = "",
            globalSearchResults = GlobalSearchResults(),
            onSearchQueryChange = {},
            onSelectChat = { showRoom = true },
            onOpenMessageResult = { _, _ -> },
            onOpenDirectWith = {},
            onCreateGroupOrChannel = { _, _, _, _, _, _, _ -> },
            onOpenProfile = {},
          )
        } else {
          ChatRoomScreen(
            chatRoom = chatAnna,
            currentUserId = "u_me",
            messagesState = UiState.Success(emptyList()),
            commentsState = UiState.Success(emptyList()),
            activeCommentMessage = null,
            aiStreamState = com.example.data.repository.AiStreamState.Idle,
            chatPref = null,
            compactMode = false,
            showBackButton = true,
            onBack = { showRoom = false },
            onSendMessage = { sentMessage = it },
            onSendSticker = { _, _, _ -> },
            onToggleReaction = { _, _ -> },
            onOpenComments = {},
            onSendComment = {},
            onToggleMute = {},
            onUpdateChatNotificationDetails = { _, _, _ -> },
            initialDraft = savedDraft,
            onDraftChanged = { savedDraft = it },
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chat_draft_preview_dm_anna", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithText("Черновик: Неотправленный текст", useUnmergedTree = true).assertIsDisplayed()

    // Open chat and verify restored draft + draft indicator
    composeRule.onNodeWithTag("chat_item_dm_anna").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("composer_draft_indicator").assertIsDisplayed()
    composeRule.onNodeWithText("Неотправленный текст").assertIsDisplayed()

    // Clear via clear_draft_button, type new draft, then send -> clears draft
    composeRule.onNodeWithTag("clear_draft_button").performClick()
    composeRule.waitForIdle()
    assertEquals("", savedDraft)
    composeRule.onNodeWithTag("composer_draft_indicator").assertDoesNotExist()

    composeRule.onNodeWithTag("chat_message_input").performTextReplacement("Неотправленный текст!")
    composeRule.waitForIdle()
    assertEquals("Неотправленный текст!", savedDraft)
    composeRule.onNodeWithTag("composer_draft_indicator").assertIsDisplayed()

    composeRule.onNodeWithTag("chat_send_button").performClick()
    composeRule.waitForIdle()
    assertEquals("Неотправленный текст!", sentMessage)
    assertEquals("", savedDraft)
    composeRule.onNodeWithTag("composer_draft_indicator").assertDoesNotExist()
  }

  @Test
  fun mediaGridViewerAggregatesAndFiltersConversationImagesAndVideos() {
    val appCtx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    val tempPhoto = java.io.File(appCtx.cacheDir, "test_grid_photo.jpg").apply {
      writeBytes(byteArrayOf(1, 2, 3, 4))
    }
    val tempVideo = java.io.File(appCtx.cacheDir, "test_grid_video.mp4").apply {
      writeBytes(byteArrayOf(5, 6, 7, 8))
    }

    val textMsg = DecryptedMessage(
      raw = ChatMessage(
        id = "m_text",
        chatId = "room_media",
        senderId = "u_me",
        messageType = MessageType.TEXT.name,
      ),
      text = "Обычное сообщение",
    )
    val imageMsg = DecryptedMessage(
      raw = ChatMessage(
        id = "m_img_1",
        chatId = "room_media",
        senderId = "u_peer",
        messageType = MessageType.IMAGE.name,
        mediaFileName = "sunset.jpg",
      ),
      text = "",
    )
    val videoMsg = DecryptedMessage(
      raw = ChatMessage(
        id = "m_vid_1",
        chatId = "room_media",
        senderId = "u_me",
        messageType = MessageType.VIDEO.name,
        mediaFileName = "demo.mp4",
        mediaDurationMs = 15_000L,
      ),
      text = "",
    )
    val fileMsg = DecryptedMessage(
      raw = ChatMessage(
        id = "m_file_1",
        chatId = "room_media",
        senderId = "u_me",
        messageType = MessageType.FILE.name,
        mediaFileName = "spec.pdf",
      ),
      text = "",
    )

    composeRule.setContent {
      NovaTheme {
        ChatRoomScreen(
          chatRoom = ChatRoom(
            id = "room_media",
            chatType = ChatType.GROUP.name,
            title = "Медиа чат",
            memberUids = listOf("u_me", "u_peer"),
          ),
          currentUserId = "u_me",
          messagesState = UiState.Success(listOf(textMsg, imageMsg, videoMsg, fileMsg)),
          commentsState = UiState.Success(emptyList()),
          activeCommentMessage = null,
          aiStreamState = com.example.data.repository.AiStreamState.Idle,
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
          onResolveMediaFile = { msg ->
            when (msg.raw.id) {
              "m_img_1" -> Result.success(tempPhoto)
              "m_vid_1" -> Result.success(tempVideo)
              else -> Result.failure(IllegalStateException("Not found"))
            }
          },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chat_media_grid_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("chat_media_grid_viewer").assertIsDisplayed()
    composeRule.onNodeWithTag("media_grid_item_m_img_1").assertIsDisplayed()
    composeRule.onNodeWithTag("media_grid_item_m_vid_1").assertIsDisplayed()
    composeRule.onNodeWithTag("media_grid_item_m_text").assertDoesNotExist()
    composeRule.onNodeWithTag("media_grid_item_m_file_1").assertDoesNotExist()

    // Filter to Photos only
    composeRule.onNodeWithTag("media_grid_filter_PHOTOS").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("media_grid_item_m_img_1").assertIsDisplayed()
    composeRule.onNodeWithTag("media_grid_item_m_vid_1").assertDoesNotExist()

    // Filter to Videos only
    composeRule.onNodeWithTag("media_grid_filter_VIDEOS").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("media_grid_item_m_vid_1").assertIsDisplayed()
    composeRule.onNodeWithTag("media_grid_item_m_img_1").assertDoesNotExist()

    // Back to All and tap image to open preview
    composeRule.onNodeWithTag("media_grid_filter_ALL").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("media_grid_item_m_img_1").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("sunset.jpg").assertIsDisplayed()

    // Close preview then close media grid viewer
    composeRule.onNodeWithContentDescription("Закрыть").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("close_media_grid_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chat_media_grid_viewer").assertDoesNotExist()
  }

  @Test
  fun telegramStatusTicksReplyQuoteEditAndForwardPickerWork() {
    val nowTs = Timestamp.now()
    val pendingMsg = DecryptedMessage(
      raw = ChatMessage(
        id = "m_pending",
        chatId = "dm_1",
        senderId = "u_me",
        senderName = "Я",
        deliveryStatus = MessageDeliveryStatus.SENT.name,
      ),
      text = "В очереди отправки",
      isPendingWrite = true,
    )
    val sentMsg = DecryptedMessage(
      raw = ChatMessage(
        id = "m_sent",
        chatId = "dm_1",
        senderId = "u_me",
        senderName = "Я",
        deliveryStatus = MessageDeliveryStatus.SENT.name,
        createdAt = nowTs,
      ),
      text = "Отправленное сообщение",
    )
    val deliveredMsg = DecryptedMessage(
      raw = ChatMessage(
        id = "m_delivered",
        chatId = "dm_1",
        senderId = "u_me",
        senderName = "Я",
        deliveryStatus = MessageDeliveryStatus.DELIVERED.name,
        deliveredAt = nowTs,
        createdAt = nowTs,
      ),
      text = "Доставленное сообщение",
    )
    val readMsg = DecryptedMessage(
      raw = ChatMessage(
        id = "m_read",
        chatId = "dm_1",
        senderId = "u_me",
        senderName = "Я",
        deliveryStatus = MessageDeliveryStatus.READ.name,
        deliveredAt = nowTs,
        readAt = nowTs,
        createdAt = nowTs,
      ),
      text = "Прочитанное сообщение",
    )
    val quotedEditedForwardedMsg = DecryptedMessage(
      raw = ChatMessage(
        id = "m_reply",
        chatId = "dm_1",
        senderId = "u_peer",
        senderName = "Алиса",
        replyToMessageId = "m_sent",
        replyToSenderName = "Я",
        replyToPreview = "Отправленное сообщение",
        forwardedFromName = "Канал новостей",
        edited = true,
        createdAt = nowTs,
      ),
      text = "Ответ на сообщение",
    )

    val mainRoom = ChatRoom(
      id = "dm_1",
      chatType = ChatType.DIRECT.name,
      title = "Алиса",
      memberUids = listOf("u_me", "u_peer"),
    )
    val forwardTargetRoom = ChatRoom(
      id = "grp_target",
      chatType = ChatType.GROUP.name,
      title = "Команда разработки",
      memberUids = listOf("u_me", "u_peer"),
    )

    var repliedToId = ""
    var replyBody = ""
    var editedMsgId = ""
    var editedBody = ""
    var forwardedMsgId = ""
    var forwardedRoomId = ""

    composeRule.setContent {
      NovaTheme {
        ChatRoomScreen(
          chatRoom = mainRoom,
          currentUserId = "u_me",
          messagesState = UiState.Success(
            listOf(pendingMsg, sentMsg, deliveredMsg, readMsg, quotedEditedForwardedMsg),
          ),
          commentsState = UiState.Success(emptyList()),
          activeCommentMessage = null,
          aiStreamState = com.example.data.repository.AiStreamState.Idle,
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
          availableChats = listOf(mainRoom, forwardTargetRoom),
          onReplySendMessage = { text, target ->
            replyBody = text
            repliedToId = target.raw.id
          },
          onEditMessage = { target, newText ->
            editedMsgId = target.raw.id
            editedBody = newText
          },
          onForwardMessage = { target, dest ->
            forwardedMsgId = target.raw.id
            forwardedRoomId = dest.id
          },
        )
      }
    }

    composeRule.waitForIdle()

    // 1. Verify all 4 message delivery states render with exact status descriptions
    composeRule.onNodeWithTag("chat_messages_list")
      .performScrollToNode(hasTestTag("message_bubble_m_pending"))
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("message_status_m_pending", useUnmergedTree = true)
      .assertIsDisplayed()
      .assertContentDescriptionEquals("Отправляется")

    composeRule.onNodeWithTag("chat_messages_list")
      .performScrollToNode(hasTestTag("message_bubble_m_sent"))
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("message_status_m_sent", useUnmergedTree = true)
      .assertIsDisplayed()
      .assertContentDescriptionEquals(MessageDeliveryStatus.SENT.labelRu)

    composeRule.onNodeWithTag("chat_messages_list")
      .performScrollToNode(hasTestTag("message_bubble_m_delivered"))
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("message_status_m_delivered", useUnmergedTree = true)
      .assertIsDisplayed()
      .assertContentDescriptionEquals(MessageDeliveryStatus.DELIVERED.labelRu)

    composeRule.onNodeWithTag("chat_messages_list")
      .performScrollToNode(hasTestTag("message_bubble_m_read"))
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("message_status_m_read", useUnmergedTree = true)
      .assertIsDisplayed()
      .assertContentDescriptionEquals(MessageDeliveryStatus.READ.labelRu)

    // 2. Verify forwarded label, quote card, and "изм." badge render
    composeRule.onNodeWithTag("chat_messages_list")
      .performScrollToNode(hasTestTag("message_bubble_m_reply"))
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("message_forwarded_m_reply", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("message_reply_quote_m_reply", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("message_edited_badge_m_reply", useUnmergedTree = true).assertIsDisplayed()

    // 3. Reply flow via message actions dialog
    composeRule.onNodeWithTag("chat_messages_list")
      .performScrollToNode(hasTestTag("message_bubble_m_sent"))
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("message_bubble_m_sent").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("reply_message_action_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("composer_reply_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("chat_message_input").performTextReplacement("Мой ответ")
    composeRule.onNodeWithTag("chat_send_button").performClick()
    composeRule.waitForIdle()
    assertEquals("m_sent", repliedToId)
    assertEquals("Мой ответ", replyBody)
    composeRule.onNodeWithTag("composer_reply_bar").assertDoesNotExist()

    // 4. Edit flow via message actions dialog
    composeRule.onNodeWithTag("chat_messages_list")
      .performScrollToNode(hasTestTag("message_bubble_m_read"))
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("message_bubble_m_read").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("edit_message_action_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("composer_edit_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("chat_message_input").performTextReplacement("Обновлённое сообщение")
    composeRule.onNodeWithTag("chat_send_button").performClick()
    composeRule.waitForIdle()
    assertEquals("m_read", editedMsgId)
    assertEquals("Обновлённое сообщение", editedBody)
    composeRule.onNodeWithTag("composer_edit_bar").assertDoesNotExist()

    // 5. Forward flow opens chat picker sheet and triggers callback
    composeRule.onNodeWithTag("message_bubble_m_read").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("forward_message_action_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("forward_chat_picker_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("forward_to_chat_grp_target")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    composeRule.waitForIdle()
    assertEquals("m_read", forwardedMsgId)
    assertEquals("grp_target", forwardedRoomId)
  }

  @Test
  fun channelAndGroupLinksJoinDialogAndCreateSheetWork() {
    var joinedInput by mutableStateOf("")
    var createdType: ChatType? by mutableStateOf(null)
    var createdUsername by mutableStateOf("")

    composeRule.setContent {
      NovaTheme {
        ChatsHomeScreen(
          currentUserId = "u_me",
          myProfile = DirectoryProfile(userId = "u_me", novaId = "ID-0001", displayName = "Я"),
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
          onCreateGroupOrChannel = { type, _, _, _, _, _, username ->
            createdType = type
            createdUsername = username
          },
          onJoinByLinkOrUsername = { joinedInput = it },
          onOpenProfile = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chats_overflow_menu_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("join_by_link_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("join_by_link_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("join_by_link_input").performTextInput("https://nova.me/+AbCdEf1234")
    composeRule.onNodeWithTag("confirm_join_by_link_button").performClick()
    composeRule.waitForIdle()
    assertEquals("https://nova.me/+AbCdEf1234", joinedInput)

    composeRule.onNodeWithTag("create_chat_fab").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("create_type_channel").performClick()
    composeRule.onNodeWithTag("create_room_title_input").performTextInput("Nova News")
    composeRule.onNodeWithTag("create_room_username_input").performScrollTo().performTextInput("nova_news_ch")
    composeRule.onNodeWithTag("confirm_create_room_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(ChatType.CHANNEL, createdType)
    assertEquals("nova_news_ch", createdUsername)
  }

  @Test
  fun roomLinksSheetCallButtonsEmojiPickerAndHoldToRecordWork() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)
    val peer = DirectoryProfile(userId = "u_peer", novaId = "ID-2002", displayName = "Алиса")
    var showChannelRoom by mutableStateOf(false)
    var updatedUsername by mutableStateOf("")
    var updatedPublic by mutableStateOf(false)
    var calledIsVideo: Boolean? by mutableStateOf(null)
    var voiceStarted by mutableStateOf(false)
    var voiceStopped by mutableStateOf(false)
    var isRecordingState by mutableStateOf(false)

    composeRule.setContent {
      NovaTheme {
        val room = if (showChannelRoom) {
          ChatRoom(
            id = "ch_news",
            chatType = ChatType.CHANNEL.name,
            title = "Новости Nova",
            ownerId = "u_me",
            memberUids = listOf("u_me", "u_peer"),
            publicRoom = true,
            username = "nova_news",
            inviteCode = "InvCode999888",
          )
        } else {
          ChatRoom(
            id = "dm_peer",
            chatType = ChatType.DIRECT.name,
            title = "Личный чат",
            ownerId = "u_me",
            memberUids = listOf("u_me", "u_peer"),
          )
        }
        ChatRoomScreen(
          chatRoom = room,
          currentUserId = "u_me",
          messagesState = UiState.Success(emptyList()),
          commentsState = UiState.Success(emptyList()),
          activeCommentMessage = null,
          aiStreamState = com.example.data.repository.AiStreamState.Idle,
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
          peerProfile = if (showChannelRoom) null else peer,
          voiceRecordingState = VoiceRecordingState(isRecording = isRecordingState, elapsedMs = 500L),
          onStartVoiceRecording = {
            voiceStarted = true
            isRecordingState = true
          },
          onCancelVoiceRecording = { isRecordingState = false },
          onStopAndSendVoiceRecording = {
            voiceStopped = true
            isRecordingState = false
          },
          onUpdateRoomLinks = { u, _, pub ->
            updatedUsername = u
            updatedPublic = pub
          },
          onStartCall = { _, isVideo ->
            calledIsVideo = isVideo
          },
        )
      }
    }

    composeRule.waitForIdle()
    // Audio-only call button in DIRECT chat
    composeRule.onNodeWithTag("chat_voice_call_button").assertIsDisplayed().performClick()
    assertEquals(false, calledIsVideo)
    assertTrue(composeRule.onAllNodesWithTag("chat_video_call_button").fetchSemanticsNodes().isEmpty())

    // Media picker Emoji tab inserts emoji into input
    composeRule.onNodeWithTag("composer_hub_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("open_sticker_picker_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("picker_tab_emoji").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("emoji_picker_item_0").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("picker_tab_gifs").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("gif_item_${com.example.ui.components.NovaGifCatalog.all.first().id}").performClick()
    composeRule.waitForIdle()

    // Clear input so voice mic button is shown, then test hold-to-record gesture
    composeRule.onNodeWithTag("chat_message_input").performTextReplacement("")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("voice_record_start_button").performTouchInput {
      down(center)
      advanceEventTime(450L)
      up()
    }
    composeRule.waitForIdle()
    assertEquals(true, voiceStarted)
    assertEquals(true, voiceStopped)

    // Switch to Channel room and verify links/username management sheet
    showChannelRoom = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("room_info_links_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("room_info_links_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("room_username_input").performTextReplacement("nova_updated")
    composeRule.onNodeWithTag("room_public_switch").performClick()
    composeRule.onNodeWithTag("save_room_links_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("nova_updated", updatedUsername)
    assertEquals(false, updatedPublic)
  }

  @Test
  fun archiveFolderAndOverflowMenuMoveChatsBetweenMainListAndArchive() {
    val chatMain = ChatRoom(id = "dm_main", chatType = ChatType.DIRECT.name, title = "Основной чат", memberUids = listOf("u_me", "u1"))
    val chatArch = ChatRoom(id = "dm_arch", chatType = ChatType.DIRECT.name, title = "Архивный чат", memberUids = listOf("u_me", "u2"))
    var archivedIds by mutableStateOf(setOf("dm_arch"))

    composeRule.setContent {
      NovaTheme {
        ChatsHomeScreen(
          currentUserId = "u_me",
          myProfile = DirectoryProfile(userId = "u_me", novaId = "ID-0001", displayName = "Я"),
          chatsState = UiState.Success(listOf(chatMain, chatArch)),
          directoryState = UiState.Success(
            listOf(
              DirectoryProfile(userId = "u1", displayName = "Иван"),
              DirectoryProfile(userId = "u2", displayName = "Олег Архив"),
            ),
          ),
          chatPrefs = archivedIds.associateWith { PrivateUserDoc(chatId = it, archived = true) },
          selectedChatId = null,
          searchQuery = "",
          globalSearchResults = GlobalSearchResults(),
          onSearchQueryChange = {},
          onSelectChat = {},
          onOpenMessageResult = { _, _ -> },
          onOpenDirectWith = {},
          onCreateGroupOrChannel = { _, _, _, _, _, _, _ -> },
          onOpenProfile = {},
          onToggleArchiveChat = { room ->
            archivedIds = if (room.id in archivedIds) archivedIds - room.id else archivedIds + room.id
          },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("archived_folder_row").assertIsDisplayed()
    composeRule.onNodeWithTag("chats_overflow_menu_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("menu_open_archive_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("archived_chats_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("unarchive_chat_dm_arch").performClick()
    composeRule.waitForIdle()
    assertTrue("dm_arch" !in archivedIds)
  }

  @Test
  fun authScreenExcludesPhoneTabAndPrivacyPolicyBottomSheetWorks() {
    val context = ApplicationProvider.getApplicationContext<Application>()
    val prefs = NovaPreferences(context)
    composeRule.setContent {
      NovaTheme {
        AuthScreen(preferences = prefs, onAuthSuccess = {})
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("auth_tab_PHONE").assertDoesNotExist()
    composeRule.onNodeWithTag("auth_phone_input").assertDoesNotExist()
    composeRule.onNodeWithTag("auth_phone_send_code_button").assertDoesNotExist()

    composeRule.onNodeWithTag("auth_privacy_policy_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("privacy_policy_sheet").assertIsDisplayed()
    composeRule.onNodeWithText("ПОЛИТИКА КОНФИДЕНЦИАЛЬНОСТИ").assertIsDisplayed()
    composeRule.onNodeWithText("ООО «ЗАВКОНГРУП» (ZAVQONGroup), ОГРН/ИНН указываются при регистрации", substring = true).assertIsDisplayed()
    composeRule.onNodeWithText("1. Общие положения").assertIsDisplayed()
    composeRule.onNodeWithTag("privacy_policy_accept_button").performClick()
    composeRule.waitForIdle()
    assertTrue(composeRule.onAllNodesWithTag("privacy_policy_sheet").fetchSemanticsNodes().isEmpty())
  }

  @Test
  fun profileEditOverlayAndMiniGamesScreenWork() {
    var showGames by mutableStateOf(false)
    var savedName by mutableStateOf("")
    var savedBio by mutableStateOf("")
    var savedStatus by mutableStateOf("")

    composeRule.setContent {
      NovaTheme {
        if (!showGames) {
          ProfileAndIdScreen(
            profile = DirectoryProfile(userId = "u_me", novaId = "ID-0001", displayName = "Артём"),
            isUploadingAvatar = false,
            onSelectStatus = {},
            onSaveProfile = { n, b ->
              savedName = n
              savedBio = b
            },
            onSaveCustomStatus = { savedStatus = it },
            onSelectPreset = {},
            onUploadAvatarUri = {},
          )
        } else {
          MiniGamesScreen()
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("open_edit_profile_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("edit_profile_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("edit_profile_name_input").performTextReplacement("Артём Нова")
    composeRule.onNodeWithTag("edit_profile_custom_status_input").performTextReplacement("Работаю")
    composeRule.onNodeWithTag("edit_profile_bio_input").performTextReplacement("Команда Nova+")
    composeRule.onNodeWithTag("edit_profile_save_button").performClick()
    composeRule.waitForIdle()
    assertEquals("Артём Нова", savedName)
    assertEquals("Команда Nova+", savedBio)
    assertEquals("Работаю", savedStatus)

    showGames = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mini_games_screen").assertIsDisplayed()

    // Launch 2048 from the new Games Menu lobby
    composeRule.onNodeWithTag("mini_game_lobby_card_G2048").performScrollTo().performClick()
    composeRule.waitForIdle()

    // 1. 2048 Nova move & reset animations
    composeRule.onNodeWithTag("game_2048_left").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("game_2048_reset").performScrollTo().performClick()
    composeRule.waitForIdle()

    // 2. Крестики-нолики
    composeRule.onNodeWithTag("game_tab_TICTACTOE").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ttt_cell_0").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("game_ttt_reset").performScrollTo().performClick()
    composeRule.waitForIdle()

    // 3. Сапёр 8×8
    composeRule.onNodeWithTag("game_tab_MINESWEEPER").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mines_flag_toggle").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mines_cell_0").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("game_mines_reset").performScrollTo().performClick()
    composeRule.waitForIdle()

    // 4. Змейка Nova
    composeRule.onNodeWithTag("game_tab_SNAKE").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("game_snake_up").performScrollTo().performClick()
    composeRule.onNodeWithTag("game_snake_toggle").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("game_snake_reset").performScrollTo().performClick()
    composeRule.waitForIdle()

    // 5. Return to Mini-Games catalog lobby and relaunch via lobby card
    composeRule.onNodeWithTag("mini_game_close_to_lobby").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mini_games_catalog_lobby").assertIsDisplayed()
    composeRule.onNodeWithTag("mini_game_lobby_card_TICTACTOE").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ttt_cell_4").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun miniGamesFrameworkManagesAndLaunchesEmbeddedGames() {
    val g1 = com.example.minigames.MiniGameDescriptor(
      id = "g1",
      title = "Test One",
      subtitle = "First",
    ) {}
    val g2 = com.example.minigames.MiniGameDescriptor(
      id = "g2",
      title = "Test Two",
      subtitle = "Second",
    ) {}
    val manager = com.example.minigames.MiniGameManager(initialGames = listOf(g1))
    assertEquals("g1", manager.activeGameId)
    manager.registerGame(g2)
    assertEquals(2, manager.games.size)
    manager.launchGame("g2")
    assertEquals("g2", manager.activeGameId)
    assertEquals(1, manager.statsFor("g2").launches)
    manager.reportScore("g2", 42)
    manager.reportScore("g2", 20)
    assertEquals(42, manager.statsFor("g2").bestScore)
    assertEquals(20, manager.statsFor("g2").lastScore)
    manager.closeActiveGame()
    assertEquals(null, manager.activeGameId)
    manager.unregisterGame("g1")
    assertEquals(1, manager.games.size)
  }

  @Test
  fun expandedProfileAndSettingsCapabilitiesWork() {
    var savedExtName = ""
    var savedExtUser = ""
    var savedExtBanner = ""
    var savedDiscoverable = true
    var clearedAvatar = false
    var selectedBanner = ""

    var settingsState by mutableStateOf(com.example.data.local.NovaSettingsState(passcodeEnabled = true))
    var cacheCleared = false
    var stickerManagerOpened = false
    var showSettings by mutableStateOf(false)
    var showConsole by mutableStateOf(false)

    composeRule.setContent {
      NovaTheme(themeMode = settingsState.themeMode) {
        if (!showSettings) {
          ProfileAndIdScreen(
            profile = DirectoryProfile(
              userId = "u_me",
              novaId = "ID-778899",
              displayName = "Мария",
              avatarUrl = "https://example.com/avatar.jpg",
              bannerPreset = "nova_cyan",
            ),
            isUploadingAvatar = false,
            onSelectStatus = {},
            onSaveProfile = { _, _ -> },
            onSelectPreset = {},
            onUploadAvatarUri = {},
            onSaveExtendedProfile = { name, _, username, banner, discoverable ->
              savedExtName = name
              savedExtUser = username
              savedExtBanner = banner
              savedDiscoverable = discoverable
            },
            onSelectBannerPreset = { selectedBanner = it },
            onToggleDiscoverable = { savedDiscoverable = it },
            onClearAvatarPhoto = { clearedAvatar = true },
          )
        } else if (!showConsole) {
          com.example.ui.screens.SettingsScreen(
            settings = settingsState,
            onSetThemeMode = { settingsState = settingsState.copy(themeMode = it) },
            onSetNotificationsEnabled = { settingsState = settingsState.copy(notificationsEnabled = it) },
            onSetCompactMessages = { settingsState = settingsState.copy(compactMessages = it) },
            onSetPasscode = {},
            onDisablePasscode = {},
            onLockNow = {},
            onRotateE2eeKeys = {},
            onOpenFeatures = {},
            onSignOut = {},
            onSetLockTimeoutSeconds = { settingsState = settingsState.copy(lockTimeoutSeconds = it) },
            onSetVibrateEnabled = { settingsState = settingsState.copy(vibrateEnabled = it) },
            onSetHideNotificationPreview = { settingsState = settingsState.copy(hideNotificationPreview = it) },
            onSetMessageFontScale = { settingsState = settingsState.copy(messageFontScale = it) },
            onSetSendByEnter = { settingsState = settingsState.copy(sendByEnter = it) },
            onSetReadReceiptsEnabled = { settingsState = settingsState.copy(readReceiptsEnabled = it) },
            onSetTypingIndicatorsEnabled = { settingsState = settingsState.copy(typingIndicatorsEnabled = it) },
            onSetAllowIncomingCalls = { settingsState = settingsState.copy(allowIncomingCalls = it) },
            onSetAutoCacheMedia = { settingsState = settingsState.copy(autoCacheMedia = it) },
            onClearCache = { cacheCleared = true },
            onSetLastSeenVisibility = { settingsState = settingsState.copy(lastSeenVisibility = it) },
            onSetGroupInvitePolicy = { settingsState = settingsState.copy(groupInvitePolicy = it) },
            onOpenStickerManager = { stickerManagerOpened = true },
            onOpenConsole = { showConsole = true },
          )
        } else {
          EmployeeConsoleScreen(
            myProfile = DirectoryProfile(userId = "u_me", displayName = "Мария"),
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
            onClearCaches = { cacheCleared = true },
          )
        }
      }
    }

    composeRule.waitForIdle()
    // 1. Profile banner, clear avatar, share card, 3-char @username, and absence of city/birthday
    composeRule.onNodeWithTag("profile_city_input").assertDoesNotExist()
    composeRule.onNodeWithTag("profile_birthday_input").assertDoesNotExist()
    composeRule.onNodeWithTag("profile_clear_avatar_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(clearedAvatar)

    composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("profile_banner_preset_emerald_pulse"))
    composeRule.onNodeWithTag("profile_banner_preset_emerald_pulse").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("emerald_pulse", selectedBanner)

    composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("profile_share_button"))
    composeRule.onNodeWithTag("profile_share_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("profile_share_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("profile_share_copy_button").performClick()
    composeRule.onNodeWithText("Закрыть").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("open_edit_profile_button"))
    composeRule.onNodeWithTag("open_edit_profile_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("edit_profile_city_input").performScrollTo().performTextReplacement("Москва")
    composeRule.onNodeWithTag("edit_profile_birthday_input").performScrollTo().performTextReplacement("14.05")
    composeRule.onNodeWithTag("edit_profile_name_input").performScrollTo().performTextReplacement("Мария Смирнова")
    composeRule.onNodeWithTag("edit_profile_username_input").performScrollTo().performTextReplacement("m_n")
    composeRule.onNodeWithTag("edit_profile_save_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("Мария Смирнова", savedExtName)
    assertEquals("m_n", savedExtUser)
    assertEquals("emerald_pulse", savedExtBanner)

    // 2. Expanded Settings: Theme visual switcher, Privacy («Конфиденциальность»), Sticker Manager, Search & Controls
    showSettings = true
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("theme_mode_DARK"))
    composeRule.onNodeWithTag("theme_mode_DARK").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(ThemeMode.DARK, settingsState.themeMode)
    composeRule.onNodeWithTag("theme_mode_LIGHT").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(ThemeMode.LIGHT, settingsState.themeMode)

    composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_open_sticker_manager_button"))
    composeRule.onNodeWithTag("settings_open_sticker_manager_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(stickerManagerOpened)

    composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_privacy_section"))
    composeRule.onNodeWithTag("privacy_last_seen_NOBODY").performScrollTo().performClick()
    composeRule.onNodeWithTag("privacy_group_invite_CONTACTS").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(PrivacyAudience.NOBODY, settingsState.lastSeenVisibility)
    assertEquals(PrivacyAudience.CONTACTS, settingsState.groupInvitePolicy)

    composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("font_scale_115"))
    composeRule.onNodeWithTag("font_scale_115").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(1.15f, settingsState.messageFontScale, 0.01f)

    composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("send_by_enter_switch"))
    composeRule.onNodeWithTag("send_by_enter_switch").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(settingsState.sendByEnter)

    composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("read_receipts_switch"))
    composeRule.onNodeWithTag("read_receipts_switch").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(!settingsState.readReceiptsEnabled)

    composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("allow_incoming_calls_switch"))
    composeRule.onNodeWithTag("allow_incoming_calls_switch").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(!settingsState.allowIncomingCalls)

    composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("lock_timeout_60"))
    composeRule.onNodeWithTag("lock_timeout_60").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(60, settingsState.lockTimeoutSeconds)

    composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_search_input"))
    composeRule.onNodeWithTag("settings_search_input").performScrollTo().performTextInput("конфиденциальность")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_privacy_section").assertIsDisplayed()
    composeRule.onNodeWithTag("settings_clear_search_button").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("settings_open_console_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("employee_console_list").performScrollToNode(hasTestTag("console_clear_cache_button"))
    composeRule.onNodeWithTag("console_clear_cache_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(cacheCleared)
  }

  @Test
  fun pinnedChatsShowPinBadgeAndToggleViaContextMenu() {
    val chat1 = ChatRoom(id = "dm_1", chatType = ChatType.DIRECT.name, title = "Первый", memberUids = listOf("u_me", "u1"))
    val chat2 = ChatRoom(id = "dm_2", chatType = ChatType.DIRECT.name, title = "Важный", memberUids = listOf("u_me", "u2"))
    var pinnedIds by mutableStateOf(listOf("dm_2"))

    composeRule.setContent {
      NovaTheme {
        ChatsHomeScreen(
          currentUserId = "u_me",
          myProfile = DirectoryProfile(userId = "u_me", displayName = "Я"),
          chatsState = UiState.Success(listOf(chat1, chat2)),
          directoryState = UiState.Success(
            listOf(
              DirectoryProfile(userId = "u1", displayName = "Артём"),
              DirectoryProfile(userId = "u2", displayName = "Борис"),
            ),
          ),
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
          pinnedChatIds = pinnedIds,
          onTogglePinChat = { room ->
            pinnedIds = if (room.id in pinnedIds) pinnedIds - room.id else listOf(room.id) + pinnedIds
          },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chat_pinned_badge_dm_2", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("chat_pinned_badge_dm_1", useUnmergedTree = true).assertDoesNotExist()

    composeRule.onNodeWithTag("chat_item_dm_1").performTouchInput { longClick() }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chat_pin_action_dm_1").assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    assertTrue("dm_1" in pinnedIds)
    composeRule.onNodeWithTag("chat_pinned_badge_dm_1", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun stickerManagerSheetAllowsCatalogToggleAndCreatingCustomPack() {
    var installed by mutableStateOf(DEFAULT_INSTALLED_STICKER_PACK_IDS)
    var createdTitle = ""
    var createdStickers: List<CustomStickerItem> = emptyList()
    var customPacks by mutableStateOf<List<CustomStickerPack>>(emptyList())

    composeRule.setContent {
      NovaTheme {
        StickerManagerModalSheet(
          installedPackIds = installed,
          customStickerPacks = customPacks,
          onToggleInstallPack = { packId ->
            installed = if (packId in installed) installed - packId else installed + packId
          },
          onCreateCustomPack = { title, badge, stickers ->
            createdTitle = title
            createdStickers = stickers
            customPacks = customPacks + CustomStickerPack(
              id = "custom_test_1",
              title = title,
              badgeEmoji = badge,
              stickers = stickers,
            )
          },
          onUploadPhotoForNewPack = { _, _ -> },
          onDeleteCustomPack = { id -> customPacks = customPacks.filterNot { it.id == id } },
          onDismiss = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sticker_manager_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("sticker_manager_tab_CREATE").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("custom_pack_title_input").performTextReplacement("Мой пак")
    composeRule.onNodeWithTag("custom_pack_create_list")
      .performScrollToNode(hasTestTag("add_emoji_sticker_to_pack_button"))
    composeRule.onNodeWithTag("add_emoji_sticker_to_pack_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("create_custom_pack_button").performClick()
    composeRule.waitForIdle()

    assertEquals("Мой пак", createdTitle)
    assertEquals(1, createdStickers.size)
  }

  @Test
  fun globalSearchJumpHighlightsKeywordInChatAndMasksLockedChatSnippets() {
    val openRoom = ChatRoom(
      id = "grp_open",
      chatType = ChatType.GROUP.name,
      title = "Проект Notechat",
      memberUids = listOf("u_me", "u_peer"),
    )
    val lockedRoom = ChatRoom(
      id = "dm_secret",
      chatType = ChatType.DIRECT.name,
      title = "Секретный чат",
      memberUids = listOf("u_me", "u_peer"),
    )
    val msgOld = DecryptedMessage(
      raw = ChatMessage(
        id = "m_old",
        chatId = "grp_open",
        senderId = "u_peer",
        senderName = "Алиса",
        deliveryStatus = MessageDeliveryStatus.DELIVERED.name,
      ),
      text = "Подготовили релиз первой версии",
    )
    val msgMiddle = DecryptedMessage(
      raw = ChatMessage(
        id = "m_mid",
        chatId = "grp_open",
        senderId = "u_me",
        senderName = "Я",
        deliveryStatus = MessageDeliveryStatus.SENT.name,
      ),
      text = "Обычная заметка без ключевого слова",
    )
    val msgNew = DecryptedMessage(
      raw = ChatMessage(
        id = "m_new",
        chatId = "grp_open",
        senderId = "u_me",
        senderName = "Я",
        deliveryStatus = MessageDeliveryStatus.READ.name,
      ),
      text = "Финальный релиз запланирован на пятницу",
    )
    val lockedHitMsg = DecryptedMessage(
      raw = ChatMessage(
        id = "m_secret",
        chatId = "dm_secret",
        senderId = "u_peer",
        senderName = "Борис",
      ),
      text = "Секретный код для релиз сборки",
    )

    var openedRoomId by mutableStateOf<String?>(null)
    var highlightedMsgId by mutableStateOf<String?>(null)
    var highlightedQuery by mutableStateOf("")

    composeRule.setContent {
      NovaTheme {
        if (openedRoomId == null) {
          ChatsHomeScreen(
            currentUserId = "u_me",
            myProfile = DirectoryProfile(userId = "u_me", displayName = "Я"),
            chatsState = UiState.Success(listOf(openRoom, lockedRoom)),
            directoryState = UiState.Success(emptyList()),
            chatPrefs = emptyMap(),
            selectedChatId = null,
            searchQuery = "релиз",
            globalSearchResults = GlobalSearchResults(
              query = "релиз",
              isSearchingMessages = false,
              matchingChats = emptyList(),
              matchingContacts = emptyList(),
              matchingMessages = listOf(
                com.example.data.model.MessageSearchHit(openRoom, msgOld, null),
                com.example.data.model.MessageSearchHit(lockedRoom, lockedHitMsg, null),
              ),
            ),
            lockedChatIds = setOf("dm_secret"),
            sessionUnlockedChatIds = emptySet(),
            onSearchQueryChange = {},
            onSelectChat = {},
            onOpenMessageResult = { room, msgId ->
              openedRoomId = room.id
              highlightedMsgId = msgId
              highlightedQuery = "релиз"
            },
            onOpenDirectWith = {},
            onCreateGroupOrChannel = { _, _, _, _, _, _, _ -> },
            onOpenProfile = {},
          )
        } else {
          ChatRoomScreen(
            chatRoom = openRoom,
            currentUserId = "u_me",
            messagesState = UiState.Success(listOf(msgOld, msgMiddle, msgNew)),
            commentsState = UiState.Success(emptyList()),
            activeCommentMessage = null,
            aiStreamState = com.example.data.repository.AiStreamState.Idle,
            chatPref = null,
            compactMode = false,
            showBackButton = true,
            onBack = { openedRoomId = null },
            onSendMessage = {},
            onSendSticker = { _, _, _ -> },
            onToggleReaction = { _, _ -> },
            onOpenComments = {},
            onSendComment = {},
            onToggleMute = {},
            onUpdateChatNotificationDetails = { _, _, _ -> },
            highlightedMessageId = highlightedMsgId,
            highlightedSearchQuery = highlightedQuery,
            onClearHighlight = { highlightedMsgId = null },
          )
        }
      }
    }

    composeRule.waitForIdle()
    // Locked chat hit snippet stays masked in global search
    composeRule.onNodeWithTag("search_message_item_m_secret").assertIsDisplayed()
    composeRule.onNodeWithText("🔒 Сообщение скрыто (чат защищён биометрией)", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithText("Борис: Секретный код для релиз сборки", useUnmergedTree = true).assertDoesNotExist()

    // Clicking open chat hit navigates to room, auto-opens in-chat search with keyword, and selects hit #1 of 2
    composeRule.onNodeWithTag("search_message_item_m_old").assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("chat_local_search_input").assertIsDisplayed()
    composeRule.onNodeWithText("релиз").assertIsDisplayed()
    composeRule.onNodeWithTag("chat_search_counter").assertIsDisplayed()
    composeRule.onNodeWithText("Найдено: 1 / 2").assertIsDisplayed()
  }

  @Test
  fun cloudStickerPacksTabDisplaysStoragePacksErrorsAndInstallToggle() {
    val samplePack = StorageStickerPack(
      id = "space_pack",
      title = "Космос",
      description = "Облачный набор",
      badgeEmoji = "🚀",
      coverUrl = "https://example.com/rocket.png",
      sourcePath = "sticker_packs/space_pack",
      stickers = listOf(
        RemoteStickerItem(
          id = "stk_rocket",
          label = "Ракета",
          imageUrl = "https://example.com/rocket.png",
          packId = "space_pack",
          packTitle = "Космос",
        ),
      ),
    )
    var packsState by mutableStateOf<UiState<List<StorageStickerPack>>>(UiState.Error("Ошибка сети Storage"))
    var installedStorageIds by mutableStateOf(emptySet<String>())
    var refreshed = false

    composeRule.setContent {
      NovaTheme {
        StickerManagerModalSheet(
          installedPackIds = DEFAULT_INSTALLED_STICKER_PACK_IDS,
          customStickerPacks = emptyList(),
          storageStickerPacksState = packsState,
          installedStoragePackIds = installedStorageIds,
          onToggleInstallPack = {},
          onCreateCustomPack = { _, _, _ -> },
          onUploadPhotoForNewPack = { _, _ -> },
          onDeleteCustomPack = {},
          onToggleInstallStoragePack = { packId ->
            installedStorageIds = if (packId in installedStorageIds) {
              installedStorageIds - packId
            } else {
              installedStorageIds + packId
            }
          },
          onRefreshStoragePacks = {
            refreshed = true
            packsState = UiState.Success(listOf(samplePack))
          },
          onDismiss = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sticker_manager_tab_CLOUD").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("retry_storage_packs_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    assertTrue(refreshed)

    composeRule.onNodeWithTag("storage_pack_card_space_pack").assertIsDisplayed()
    composeRule.onNodeWithTag("storage_pack_toggle_space_pack").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    assertTrue("space_pack" in installedStorageIds)
  }

  @Test
  fun extendedProfileSettingsSaveAtomicallyAndEnableEveryonePermissions() {
    var everyoneEnabledCount = 0
    var savedFullName = ""
    var savedLastSeen: PrivacyAudience? = null
    var savedGroupInvite: PrivacyAudience? = null

    composeRule.setContent {
      NovaTheme {
        ProfileAndIdScreen(
          profile = DirectoryProfile(
            userId = "u_me",
            novaId = "ID-9090",
            displayName = "Елена",
            discoverable = false,
          ),
          isUploadingAvatar = false,
          onSelectStatus = {},
          onSaveProfile = { _, _ -> },
          onSelectPreset = {},
          onUploadAvatarUri = {},
          lastSeenVisibility = PrivacyAudience.NOBODY,
          groupInvitePolicy = PrivacyAudience.NOBODY,
          onEnableEveryonePermissions = { everyoneEnabledCount += 1 },
          onSaveFullExtendedProfile = { name, _, _, _, _, _, _, _, _, lastSeen, groupInvite, _, _ ->
            savedFullName = name
            savedLastSeen = lastSeen
            savedGroupInvite = groupInvite
          },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("profile_everyone_permission_switch"))
    composeRule.onNodeWithTag("profile_everyone_permission_switch").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(1, everyoneEnabledCount)

    composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("profile_last_seen_CONTACTS"))
    composeRule.onNodeWithTag("profile_last_seen_CONTACTS").performScrollTo().performClick()
    composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("profile_group_invite_EVERYONE"))
    composeRule.onNodeWithTag("profile_group_invite_EVERYONE").performScrollTo().performClick()
    composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("save_profile_button"))
    composeRule.onNodeWithTag("save_profile_button").performScrollTo().performClick()
    composeRule.waitForIdle()

    assertEquals("Елена", savedFullName)
    assertEquals(PrivacyAudience.CONTACTS, savedLastSeen)
    assertEquals(PrivacyAudience.EVERYONE, savedGroupInvite)
  }

  @Test
  fun settingsUpdatesExternalNotificationsAndChatsUpdateBannerWork() {
    var settingsState by mutableStateOf(com.example.data.local.NovaSettingsState())
    var allowAllCalled = false
    var testExternalNotifCalled = false
    var checkUpdatesCalled = false
    var bannerDismissedVersion by mutableStateOf(0)
    val updateInfo = AppUpdateInfo(
      id = "rel_260",
      versionCode = 260,
      versionName = "2.6.0",
      title = "Notechat 2.6.0",
      changelog = "Облачные стикерпаки и внешние уведомления",
      releaseUrl = "https://notechat.app/releases/2.6.0",
    )

    var screenMode by mutableStateOf("SETTINGS")
    composeRule.setContent {
      NovaTheme {
        when (screenMode) {
          "SETTINGS" -> {
            com.example.ui.screens.SettingsScreen(
              settings = settingsState,
              onSetThemeMode = { settingsState = settingsState.copy(themeMode = it) },
              onSetNotificationsEnabled = { settingsState = settingsState.copy(notificationsEnabled = it) },
              onSetCompactMessages = {},
              onSetPasscode = {},
              onDisablePasscode = {},
              onLockNow = {},
              onRotateE2eeKeys = {},
              onOpenFeatures = {},
              onSignOut = {},
              onEnableEveryonePermissions = { allowAllCalled = true },
              onOpenConsole = { screenMode = "CONSOLE" },
            )
          }
          "CONSOLE" -> {
            EmployeeConsoleScreen(
              myProfile = DirectoryProfile(userId = "u_me", displayName = "Я"),
              directoryState = UiState.Success(emptyList()),
              chatsState = UiState.Success(emptyList()),
              reportsState = UiState.Success(emptyList()),
              blockedUsers = emptyList(),
              onSwitchToStandardMode = { screenMode = "CHATS" },
              onOpenZavqonAi = {},
              onInspectUser = {},
              onResolveReport = { _, _, _ -> },
              onUnblockUser = {},
              onResetPasswordVerification = {},
              latestAppUpdate = updateInfo,
              updateNotificationsEnabled = settingsState.updateNotificationsEnabled,
              onSetUpdateNotificationsEnabled = {
                settingsState = settingsState.copy(updateNotificationsEnabled = it)
              },
              onSyncUpdates = { checkUpdatesCalled = true },
              onTriggerExternalTestNotification = { testExternalNotifCalled = true },
            )
          }
          else -> {
            ChatsHomeScreen(
              currentUserId = "u_me",
              myProfile = DirectoryProfile(userId = "u_me", displayName = "Я"),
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
              availableAppUpdate = if (bannerDismissedVersion == updateInfo.versionCode) null else updateInfo,
              onDismissUpdateBanner = { bannerDismissedVersion = it },
            )
          }
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_allow_all_privacy_button"))
    composeRule.onNodeWithTag("settings_allow_all_privacy_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(allowAllCalled)

    composeRule.onNodeWithTag("settings_open_console_button").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("employee_console_list").performScrollToNode(hasTestTag("test_external_notification_button"))
    composeRule.onNodeWithTag("test_external_notification_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(testExternalNotifCalled)

    composeRule.onNodeWithTag("employee_console_list").performScrollToNode(hasTestTag("settings_updates_card"))
    composeRule.onNodeWithTag("settings_update_notifications_switch").performScrollTo().performClick()
    composeRule.onNodeWithTag("settings_check_updates_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(!settingsState.updateNotificationsEnabled)
    assertTrue(checkUpdatesCalled)

    screenMode = "CHATS"
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("app_update_banner").assertIsDisplayed()
    composeRule.onNodeWithTag("dismiss_app_update_banner_button").performClick()
    composeRule.waitForIdle()
    assertEquals(260, bannerDismissedVersion)
    composeRule.onNodeWithTag("app_update_banner").assertDoesNotExist()
  }

  @Test
  fun chatCameraLocalStorageAndEncryptedPreviewDialogWork() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)

    var cameraOpenedFromSheet = false
    var localStorageOpenedFromSheet = false
    var sentCaption: String? = null
    var showCamera by mutableStateOf(false)
    var showPreview by mutableStateOf(false)

    val tempUri = android.net.Uri.parse("file:///tmp/sample_camera_photo.jpg")

    composeRule.setContent {
      NovaTheme {
        if (showCamera) {
          com.example.ui.components.ChatCameraCaptureDialog(
            onDismiss = { showCamera = false },
            onMediaCaptured = { _, _, _ -> showCamera = false },
            onPickFromStorage = { showCamera = false },
          )
        } else if (showPreview) {
          com.example.ui.components.MediaSendPreviewDialog(
            uri = tempUri,
            kind = MessageType.IMAGE,
            sourceLabel = "Камера",
            onDismiss = { showPreview = false },
            onConfirmSend = { caption ->
              sentCaption = caption
              showPreview = false
            },
          )
        } else {
          com.example.ui.components.MediaAttachmentPickerSheetContent(
            onPickPhoto = {},
            onPickVideo = {},
            onPickFile = {},
            onCreatePoll = {},
            encryptMessagesEnabled = false,
            onOpenCamera = { cameraOpenedFromSheet = true },
            onPickFromLocalStorage = { localStorageOpenedFromSheet = true },
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("attach_camera_option").performScrollTo().assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("attach_local_storage_option").performScrollTo().assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("attach_photo_option").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("attach_video_option").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("attach_file_option").performScrollTo().assertIsDisplayed()
    assertTrue(cameraOpenedFromSheet)
    assertTrue(localStorageOpenedFromSheet)

    showCamera = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chat_camera_capture_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("camera_mode_photo_tab").assertIsDisplayed()
    composeRule.onNodeWithTag("camera_mode_video_tab").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("camera_shutter_button").assertIsDisplayed()
    composeRule.onNodeWithTag("camera_flip_button").assertIsDisplayed()
    composeRule.onNodeWithTag("camera_flash_button").assertIsDisplayed()
    composeRule.onNodeWithTag("camera_close_button").performClick()
    composeRule.waitForIdle()

    showPreview = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("media_send_preview_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("media_preview_encryption_badge").assertIsDisplayed()
    composeRule.onNodeWithTag("media_preview_caption_input").performTextInput("Фото с объекта")
    composeRule.onNodeWithTag("media_preview_send_button").performClick()
    composeRule.waitForIdle()
    assertEquals("Фото с объекта", sentCaption)
  }

  @Test
  fun visibleFolderManagementDeletesFoldersAndCallMiniBarSwitchesRoutes() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)

    var folders by mutableStateOf(
      listOf(
        com.example.data.model.ChatFolder(id = "fld_work", name = "Работа", emoji = "💼"),
        com.example.data.model.ChatFolder(id = "fld_news", name = "Каналы", emoji = "📢"),
      ),
    )
    var selectedFolderId by mutableStateOf<String?>(null)
    var isCallMinimized by mutableStateOf(false)
    var activeRoute by mutableStateOf(com.example.data.model.CallAudioRoute.EARPIECE)
    var endedCall = false

    composeRule.setContent {
      NovaTheme {
        androidx.compose.foundation.layout.Column {
          if (isCallMinimized && !endedCall) {
            com.example.ui.components.ActiveCallMiniBar(
              call = com.example.data.model.NovaCallSession(
                id = "call_1",
                callerUid = "u_me",
                calleeUid = "u_peer",
                calleeName = "Мария",
                status = com.example.data.model.CallStatus.ACTIVE.name,
              ),
              currentUserId = "u_me",
              elapsedSec = 14L,
              isSpeakerOn = activeRoute == com.example.data.model.CallAudioRoute.SPEAKER,
              audioRoute = activeRoute,
              onExpand = { isCallMinimized = false },
              onToggleMic = {},
              onToggleSpeaker = {
                activeRoute = if (activeRoute == com.example.data.model.CallAudioRoute.SPEAKER) {
                  com.example.data.model.CallAudioRoute.EARPIECE
                } else {
                  com.example.data.model.CallAudioRoute.SPEAKER
                }
              },
              onHangup = { endedCall = true },
            )
          } else if (!endedCall) {
            com.example.ui.components.NovaCallOverlayDialog(
              call = com.example.data.model.NovaCallSession(
                id = "call_1",
                callerUid = "u_me",
                calleeUid = "u_peer",
                calleeName = "Мария",
                status = com.example.data.model.CallStatus.ACTIVE.name,
              ),
              currentUserId = "u_me",
              elapsedSec = 14L,
              isSpeakerOn = activeRoute == com.example.data.model.CallAudioRoute.SPEAKER,
              audioRoute = activeRoute,
              availableAudioRoutes = setOf(
                com.example.data.model.CallAudioRoute.EARPIECE,
                com.example.data.model.CallAudioRoute.SPEAKER,
                com.example.data.model.CallAudioRoute.BLUETOOTH,
              ),
              onAccept = {},
              onEndOrDecline = { endedCall = true },
              onToggleMic = {},
              onToggleSpeaker = {},
              onMinimize = { isCallMinimized = true },
              onSelectAudioRoute = { activeRoute = it },
            )
          }

          ChatsHomeScreen(
            currentUserId = "u_me",
            myProfile = DirectoryProfile(userId = "u_me", displayName = "Я"),
            chatsState = UiState.Success(emptyList()),
            directoryState = UiState.Success(emptyList()),
            chatPrefs = emptyMap(),
            selectedChatId = null,
            searchQuery = "",
            globalSearchResults = GlobalSearchResults(),
            chatFolders = folders,
            selectedFolderId = selectedFolderId,
            onSelectFolder = { selectedFolderId = it },
            onDeleteFolder = { fId ->
              folders = folders.filterNot { it.id == fId }
              if (selectedFolderId == fId) selectedFolderId = null
            },
            onSearchQueryChange = {},
            onSelectChat = {},
            onOpenMessageResult = { _, _ -> },
            onOpenDirectWith = {},
            onCreateGroupOrChannel = { _, _, _, _, _, _, _ -> },
            onOpenProfile = {},
          )
        }
      }
    }

    composeRule.waitForIdle()
    // 1. Switch call audio route to Bluetooth and minimize call to MiniBar
    composeRule.onNodeWithTag("call_audio_route_BLUETOOTH").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    assertEquals(com.example.data.model.CallAudioRoute.BLUETOOTH, activeRoute)

    composeRule.onNodeWithTag("call_minimize_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("active_call_mini_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("mini_call_hangup_button").performClick()
    composeRule.waitForIdle()
    assertTrue(endedCall)

    // 2. Delete folder cleanly via visible ManageFoldersDialog & direct button
    composeRule.onNodeWithTag("chat_folders_row").performScrollToNode(hasTestTag("manage_folders_button"))
    composeRule.onNodeWithTag("manage_folders_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("manage_folders_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("manage_delete_folder_fld_work").performClick()
    composeRule.waitForIdle()
    assertEquals(listOf("fld_news"), folders.map { it.id })
    composeRule.onNodeWithTag("manage_folders_done_button").performClick()
    composeRule.waitForIdle()

    // Select remaining folder and delete via active empty folder button
    composeRule.onNodeWithTag("folder_tab_custom_fld_news").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("delete_empty_folder_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    assertTrue(folders.isEmpty())
  }

  @Test
  fun profileBannerAndAvatarAnimationDoNotRevertOnProfileUpdates() {
    var profileState by mutableStateOf(
      DirectoryProfile(
        userId = "u_me",
        novaId = "ID-5555",
        displayName = "Игорь",
        bannerPreset = "nova_cyan",
        avatarPreset = "nova_cyan",
        avatarAnimation = "PULSE_GLOW",
      ),
    )

    composeRule.setContent {
      NovaTheme {
        ProfileAndIdScreen(
          profile = profileState,
          isUploadingAvatar = false,
          onSelectStatus = {},
          onSaveProfile = { _, _ -> },
          onSelectPreset = { profileState = profileState.copy(avatarPreset = it) },
          onUploadAvatarUri = {},
          onSelectBannerPreset = { banner ->
            profileState = profileState.copy(bannerPreset = banner)
          },
          onSelectAvatarAnimation = { anim ->
            profileState = profileState.copy(avatarAnimation = anim.name)
          },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("profile_banner_preset_electric_indigo"))
    composeRule.onNodeWithTag("profile_banner_preset_electric_indigo").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("electric_indigo", profileState.bannerPreset)

    composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("profile_avatar_anim_row"))
    composeRule.onNodeWithTag("profile_avatar_anim_row").performScrollToNode(hasTestTag("profile_avatar_anim_ORBIT_SPARK"))
    composeRule.onNodeWithTag("profile_avatar_anim_ORBIT_SPARK").performClick()
    composeRule.waitForIdle()
    assertEquals("ORBIT_SPARK", profileState.avatarAnimation)

    // Unrelated profile field update must NOT revert bannerPreset or avatarAnimation
    profileState = profileState.copy(online = true, bio = "Обновлённое био")
    composeRule.waitForIdle()
    assertEquals("electric_indigo", profileState.bannerPreset)
    assertEquals("ORBIT_SPARK", profileState.avatarAnimation)
  }

  @Test
  fun settingsAppearanceCustomGradientAccentAvatarStyleAndImageTabWork() {
    var settingsState by mutableStateOf(NovaSettingsState())

    composeRule.setContent {
      NovaTheme(messengerAccent = settingsState.messengerAccent) {
        SettingsScreen(
          settings = settingsState,
          onSetThemeMode = { settingsState = settingsState.copy(themeMode = it) },
          onSetNotificationsEnabled = {},
          onSetCompactMessages = {},
          onSetPasscode = {},
          onDisablePasscode = {},
          onLockNow = {},
          onRotateE2eeKeys = {},
          onOpenFeatures = {},
          onSignOut = {},
          onSetDefaultWallpaperRaw = { settingsState = settingsState.copy(defaultWallpaperRaw = it) },
          onSetDefaultWallpaperDimPercent = { settingsState = settingsState.copy(defaultWallpaperDimPercent = it) },
          onSetDefaultBubbleTransparency = { settingsState = settingsState.copy(defaultBubbleTransparency = it) },
          onSetMessengerAccent = { settingsState = settingsState.copy(messengerAccent = it) },
          onSetAvatarCornerStyle = { settingsState = settingsState.copy(avatarCornerStyle = it) },
          onSetDefaultWallpaperPattern = { settingsState = settingsState.copy(defaultWallpaperPattern = it) },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_category_APPEARANCE").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_avatar_corner_SQUIRCLE"))
    composeRule.onNodeWithTag("settings_avatar_corner_SQUIRCLE").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(AvatarCornerStyle.SQUIRCLE, settingsState.avatarCornerStyle)

    composeRule.onNodeWithTag("settings_messenger_accent_EMERALD_MATRIX").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(MessengerAccentPalette.EMERALD_MATRIX, settingsState.messengerAccent)

    composeRule.onNodeWithTag("default_bubble_transparency_switch").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(settingsState.defaultBubbleTransparency)

    composeRule.onNodeWithTag("settings_open_wallpaper_studio_button").performScrollTo().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("settings_mode_custom_gradient").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(ChatWallpaperResolver.isCustomGradientRaw(settingsState.defaultWallpaperRaw))

    composeRule.onNodeWithTag("settings_grad_swap_button").performScrollTo()
    composeRule.onNodeWithTag("settings_grad_seed_1").performScrollTo().performClick()
    composeRule.onNodeWithTag("settings_grad_start_hue").performScrollTo()
    composeRule.onNodeWithTag("settings_grad_dir_3").performScrollTo().performClick()
    composeRule.waitForIdle()
    val radialSpec = ChatWallpaperResolver.parseCustomGradient(settingsState.defaultWallpaperRaw)
    assertEquals(3, radialSpec?.direction)

    composeRule.onNodeWithTag("settings_grad_swap_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    val swappedSpec = ChatWallpaperResolver.parseCustomGradient(settingsState.defaultWallpaperRaw)
    assertEquals(radialSpec?.endArgb, swappedSpec?.startArgb)
    assertEquals(radialSpec?.startArgb, swappedSpec?.endArgb)

    composeRule.onNodeWithTag("settings_mode_image").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_pick_wallpaper_image_button").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("settings_wallpaper_dim_slider").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun chatCustomizationSheetSupportsCustomGradientImageAndNewPatterns() {
    val chat = ChatRoom(
      id = "group_design",
      chatType = ChatType.GROUP.name,
      title = "Дизайн чатов",
      memberUids = listOf("u_me", "u_anna"),
    )
    var savedWallpaperRaw: String? = null
    var savedPattern: ChatWallpaperPattern? = null
    var savedAccent: ChatBubbleAccent? = null
    var savedShape: ChatBubbleShapeStyle? = null

    composeRule.setContent {
      NovaTheme {
        ChatRoomScreen(
          chatRoom = chat,
          currentUserId = "u_me",
          messagesState = UiState.Success(emptyList()),
          commentsState = UiState.Success(emptyList()),
          activeCommentMessage = null,
          aiStreamState = com.example.data.repository.AiStreamState.Idle,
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
          directoryUsers = emptyList(),
          onPinMessage = {},
          onUnpinMessage = {},
          onUpdateChatCustomizationRaw = { wpRaw, pat, _, _, acc, shp, _ ->
            savedWallpaperRaw = wpRaw
            savedPattern = pat
            savedAccent = acc
            savedShape = shp
          },
          onStartCall = { _, _ -> },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chat_overflow_menu_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chat_customize_button").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("customize_mode_image").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("customize_mode_custom_gradient").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("customize_grad_swap_button").performScrollTo()
    composeRule.onNodeWithTag("customize_grad_seed_0").performScrollTo().performClick()
    composeRule.onNodeWithTag("customize_grad_start_hue").performScrollTo()
    composeRule.onNodeWithTag("customize_grad_dir_2").performScrollTo().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("customize_bubble_transparency_switch").performScrollTo()
    composeRule.onNodeWithTag("customize_patterns_row").performScrollTo().performScrollToNode(hasTestTag("customize_pattern_WAVES"))
    composeRule.onNodeWithTag("customize_pattern_WAVES").performClick()
    composeRule.onNodeWithTag("customize_patterns_row").performScrollToNode(hasTestTag("customize_pattern_HEXAGON"))
    composeRule.onNodeWithTag("customize_pattern_HEXAGON").assertExists()
    composeRule.onNodeWithTag("customize_patterns_row").performScrollToNode(hasTestTag("customize_pattern_STARS"))
    composeRule.onNodeWithTag("customize_pattern_STARS").assertExists()

    composeRule.onNodeWithTag("customize_shape_PILL").performScrollTo()
    composeRule.onNodeWithTag("customize_accent_filter_gradients").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("customize_accents_row").performScrollTo().performScrollToNode(hasTestTag("customize_accent_GRADIENT_MIDNIGHT"))
    composeRule.onNodeWithTag("customize_accent_GRADIENT_MIDNIGHT").performClick()
    composeRule.onNodeWithTag("customize_shape_PILL").performScrollTo().performClick()
    composeRule.onNodeWithTag("customize_save_button").performScrollTo().performClick()
    composeRule.waitForIdle()

    assertTrue(ChatWallpaperResolver.isCustomGradientRaw(savedWallpaperRaw ?: ""))
    assertEquals(2, ChatWallpaperResolver.parseCustomGradient(savedWallpaperRaw)?.direction)
    assertEquals(ChatWallpaperPattern.WAVES, savedPattern)
    assertEquals(ChatBubbleAccent.GRADIENT_MIDNIGHT, savedAccent)
    assertEquals(ChatBubbleShapeStyle.PILL, savedShape)
  }

  @Test
  fun storiesStripFiltersContactsSupportsComposerAndMultiStoryViewerReply() {
    val nowMs = System.currentTimeMillis()
    val contact1 = UserStatusStory(
      id = "s_c1",
      authorUid = "u_friend",
      authorName = "Алиса",
      emoji = "☕",
      text = "Утренний кофе",
      createdAt = Timestamp(java.util.Date(nowMs - 60_000L)),
      expiresAtMillis = nowMs + 10_000_000L,
    )
    val contact2 = UserStatusStory(
      id = "s_c2",
      authorUid = "u_friend",
      authorName = "Алиса",
      emoji = "🚀",
      text = "Второй кадр",
      createdAt = Timestamp(java.util.Date(nowMs - 30_000L)),
      expiresAtMillis = nowMs + 12_000_000L,
    )
    val stranger = UserStatusStory(
      id = "s_stranger",
      authorUid = "u_stranger",
      authorName = "Чужой",
      text = "Не должен отображаться",
      createdAt = Timestamp(java.util.Date(nowMs - 20_000L)),
      expiresAtMillis = nowMs + 10_000_000L,
    )

    var showComposer by mutableStateOf(false)
    var publishedText = ""
    var viewerStories by mutableStateOf<List<UserStatusStory>?>(null)
    var lastReply = ""
    var musicOpened = false

    composeRule.setContent {
      NovaTheme {
        ChatsHomeScreen(
          currentUserId = "u_me",
          myProfile = DirectoryProfile(userId = "u_me", displayName = "Я"),
          chatsState = UiState.Success(emptyList()),
          directoryState = UiState.Success(
            listOf(DirectoryProfile(userId = "u_friend", displayName = "Алиса")),
          ),
          chatPrefs = emptyMap(),
          selectedChatId = null,
          searchQuery = "",
          globalSearchResults = GlobalSearchResults(),
          directContactUids = setOf("u_friend"),
          activeStatuses = listOf(contact1, contact2, stranger),
          onSearchQueryChange = {},
          onSelectChat = {},
          onOpenMessageResult = { _, _ -> },
          onOpenDirectWith = {},
          onCreateGroupOrChannel = { _, _, _, _, _, _, _ -> },
          onOpenProfile = {},
          onOpenAddStatus = { showComposer = true },
          onOpenStoryGroup = { groupStories, _ -> viewerStories = groupStories },
          onOpenMusicPlayer = { musicOpened = true },
        )

        if (showComposer) {
          AddStatusStorySheet(
            currentCustomStatus = "",
            onDismiss = { showComposer = false },
            onPublishStory = { text, _, _, _, _ ->
              publishedText = text
              showComposer = false
            },
            onSaveSubtitleOnly = {},
          )
        }

        viewerStories?.let { group ->
          StatusStoryViewerDialog(
            story = group.first(),
            stories = group,
            currentUserId = "u_me",
            isMine = false,
            onMarkViewed = {},
            onReplyToStory = { _, text -> lastReply = text },
            onDeleteStory = {},
            onDismiss = { viewerStories = null },
          )
        }
      }
    }

    composeRule.waitForIdle()
    // Strip always visible with Add Story and only contacts shown (stranger excluded)
    composeRule.onNodeWithTag("stories_strip").assertIsDisplayed()
    composeRule.onNodeWithTag("stories_add_button").assertIsDisplayed()
    composeRule.onNodeWithTag("story_group_u_friend").assertIsDisplayed()
    composeRule.onNodeWithTag("story_group_u_stranger").assertDoesNotExist()

    // Music player icon button in search bar
    composeRule.onNodeWithTag("open_music_player_button").assertIsDisplayed().performClick()
    assertTrue(musicOpened)

    // Open Story Composer, switch Photo/Text mode chips, type story text, publish
    composeRule.onNodeWithTag("stories_add_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("add_status_story_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("story_composer_preview").assertIsDisplayed()
    composeRule.onNodeWithTag("story_mode_photo_chip").performScrollTo().performClick()
    composeRule.onNodeWithTag("story_pick_photo_button").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("story_mode_text_chip").performScrollTo().performClick()
    composeRule.onNodeWithTag("add_status_text_input").performScrollTo().performTextInput("Статус на 24 часа")
    composeRule.onNodeWithTag("publish_status_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("Статус на 24 часа", publishedText)

    // Open grouped Story Viewer -> tap next -> quick reply
    composeRule.onNodeWithTag("story_group_u_friend").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("status_story_viewer").assertIsDisplayed()
    composeRule.onNodeWithTag("story_ttl_badge").assertIsDisplayed()
    composeRule.onNodeWithText("Утренний кофе").assertIsDisplayed()

    composeRule.onNodeWithTag("story_next_tap_zone").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Второй кадр").assertIsDisplayed()

    composeRule.onNodeWithTag("story_reply_input").performTextInput("Крутая история!")
    composeRule.onNodeWithTag("story_reply_send_button").performClick()
    composeRule.waitForIdle()
    assertEquals("Крутая история!", lastReply)
  }

  @Test
  fun telegramMiniPlayerVkMusicSheetAndInlineChatAudioCardWork() {
    val track1 = NovaMusicTrack(
      id = "t1",
      title = "Nightcall",
      artist = "Kavinsky",
      durationMs = 258_000L,
      source = MusicTrackSource.LOCAL_FILE,
    )
    val track2 = NovaMusicTrack(
      id = "chat_m_audio",
      title = "Sunset Synth",
      artist = "Алиса",
      durationMs = 195_000L,
      source = MusicTrackSource.CHAT_AUDIO,
      messageId = "m_audio",
      chatId = "dm_music",
    )
    val audioMsg = DecryptedMessage(
      raw = ChatMessage(
        id = "m_audio",
        chatId = "dm_music",
        senderId = "u_peer",
        senderName = "Алиса",
        messageType = MessageType.FILE.name,
        mediaFileName = "Kavinsky - Sunset Synth.mp3",
        mediaMimeType = "audio/mpeg",
        mediaSizeBytes = 4_200_000L,
        mediaDurationMs = 195_000L,
      ),
      text = "Трек",
    )

    var playerState by mutableStateOf(
      NovaMusicPlayerState(
        activeTrack = track1,
        queue = listOf(track1, track2),
        currentIndex = 0,
        isPlaying = true,
        currentPositionMs = 45_000L,
        durationMs = 258_000L,
        playbackSpeed = 1.0f,
      ),
    )
    var showSheet by mutableStateOf(false)
    var favorites by mutableStateOf(setOf<String>())
    var playlists by mutableStateOf(emptyList<MusicPlaylist>())
    var chatAudioClickedId: String? = null

    composeRule.setContent {
      NovaTheme {
        androidx.compose.foundation.layout.Column {
          TelegramMusicMiniBar(
            playerState = playerState,
            onExpand = { showSheet = true },
            onTogglePlayPause = { playerState = playerState.copy(isPlaying = !playerState.isPlaying) },
            onPrevious = {},
            onNext = { playerState = playerState.copy(activeTrack = track2, currentIndex = 1) },
            onCycleSpeed = { playerState = playerState.copy(playbackSpeed = 1.25f) },
            onClose = {},
          )

          ChatRoomScreen(
            chatRoom = ChatRoom(
              id = "dm_music",
              chatType = ChatType.DIRECT.name,
              title = "Музыкальный чат",
              memberUids = listOf("u_me", "u_peer"),
            ),
            currentUserId = "u_me",
            messagesState = UiState.Success(listOf(audioMsg)),
            commentsState = UiState.Success(emptyList()),
            activeCommentMessage = null,
            aiStreamState = com.example.data.repository.AiStreamState.Idle,
            chatPref = null,
            compactMode = false,
            showBackButton = false,
            onBack = {},
            onSendMessage = {},
            onSendSticker = { _, _, _ -> },
            onToggleReaction = { _, _ -> },
            onOpenComments = {},
            onSendComment = {},
            onToggleMute = {},
            onUpdateChatNotificationDetails = { _, _, _ -> },
            activeMusicTrackId = playerState.activeTrack?.id,
            isMusicPlaying = playerState.isPlaying,
            musicProgressFraction = playerState.progressFraction,
            onPlayChatAudioMessage = { msg -> chatAudioClickedId = msg.raw.id },
          )

          if (showSheet) {
            NovaMusicPlayerSheet(
              playerState = playerState,
              localTracks = listOf(track1),
              chatAudioTracks = listOf(track2),
              playlists = playlists,
              favoriteTrackIds = favorites,
              onPlayTrack = { t, q ->
                playerState = playerState.copy(activeTrack = t, queue = q, isPlaying = true)
              },
              onTogglePlayPause = { playerState = playerState.copy(isPlaying = !playerState.isPlaying) },
              onPrevious = {},
              onNext = {},
              onSeekFraction = {},
              onCycleSpeed = { playerState = playerState.copy(playbackSpeed = 1.5f) },
              onToggleShuffle = { playerState = playerState.copy(shuffleEnabled = !playerState.shuffleEnabled) },
              onCycleRepeat = { playerState = playerState.copy(repeatMode = MusicRepeatMode.ALL) },
              onToggleFavorite = { id ->
                favorites = if (id in favorites) favorites - id else favorites + id
              },
              onImportAudioFiles = {},
              onRemoveLocalTrack = {},
              onCreatePlaylist = { name, ids ->
                playlists = playlists + MusicPlaylist(id = "pl_1", name = name, trackIds = ids)
              },
              onToggleTrackInPlaylist = { _, _ -> },
              onDeletePlaylist = { id -> playlists = playlists.filterNot { it.id == id } },
              onDismiss = { showSheet = false },
            )
          }
        }
      }
    }

    composeRule.waitForIdle()
    // 1. Mini-bar visible with speed & next controls + inline audio card inside chat
    composeRule.onNodeWithTag("telegram_music_mini_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("mini_music_speed_button").performClick()
    composeRule.waitForIdle()
    assertEquals(1.25f, playerState.playbackSpeed, 0.01f)

    composeRule.onNodeWithTag("media_audio_card_m_audio").assertIsDisplayed()
    composeRule.onNodeWithTag("media_audio_play_m_audio").performClick()
    assertEquals("m_audio", chatAudioClickedId)

    // 2. Expand mini-bar -> VK & Telegram full player sheet
    composeRule.onNodeWithTag("mini_music_expand_area").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("vk_music_player_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("music_like_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue("t1" in favorites)

    // 3. Switch tabs: Chat Audio, Favorites, Playlists (create playlist)
    composeRule.onNodeWithTag("music_tab_CHAT_AUDIO").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("music_track_row_chat_m_audio").assertIsDisplayed()

    composeRule.onNodeWithTag("music_tab_FAVORITES").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("music_track_row_t1").assertIsDisplayed()

    composeRule.onNodeWithTag("music_tab_PLAYLISTS").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("music_create_playlist_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("music_playlist_name_input").performTextInput("В дорогу")
    composeRule.onNodeWithTag("music_playlist_confirm_button").performClick()
    composeRule.waitForIdle()
    assertEquals(1, playlists.size)
    assertEquals("В дорогу", playlists.first().name)
    composeRule.onNodeWithTag("music_playlist_card_pl_1").assertIsDisplayed()
  }
}
