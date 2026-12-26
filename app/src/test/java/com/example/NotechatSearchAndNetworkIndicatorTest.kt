package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.DirectoryProfile
import com.example.data.model.GlobalSearchResults
import com.example.data.model.PrivateUserDoc
import com.example.data.model.UiState
import com.example.data.repository.AiStreamState
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.ChatsHomeScreen
import com.example.ui.theme.NovaTheme
import com.example.ui.viewmodel.NovaSearchMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class NotechatSearchAndNetworkIndicatorTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun matcherInstantFiltersActiveChatsAliasesAndDraftsAheadOfArchived() {
    val peerAlice = DirectoryProfile(userId = "u_alice", novaId = "ID-1001", displayName = "Алиса")
    val peerBob = DirectoryProfile(userId = "u_bob", novaId = "ID-1002", displayName = "Борис")

    val dmAlice = ChatRoom(
      id = "dm_alice",
      chatType = ChatType.DIRECT.name,
      title = "Личный чат",
      memberUids = listOf("u_me", "u_alice"),
      lastMessagePreview = "Привет!",
    )
    val groupProject = ChatRoom(
      id = "grp_proj",
      chatType = ChatType.GROUP.name,
      title = "Дизайн проекта",
      memberUids = listOf("u_me", "u_alice", "u_bob"),
      lastMessagePreview = "Созвон в 18:00",
    )
    val dmBobArchived = ChatRoom(
      id = "dm_bob",
      chatType = ChatType.DIRECT.name,
      title = "Личный чат",
      memberUids = listOf("u_me", "u_bob"),
      lastMessagePreview = "Архивный диалог дизайна",
    )

    val allChats = listOf(dmBobArchived, dmAlice, groupProject)
    val peerMap = mapOf("u_alice" to peerAlice, "u_bob" to peerBob)
    val prefs = mapOf("dm_bob" to PrivateUserDoc(chatId = "dm_bob", archived = true))
    val aliases = mapOf("u_alice" to "Коллега Дизайнер")
    val drafts = mapOf("dm_alice" to "Черновик дизайн-макета")

    // Alias + draft match on active DM + group title match; non-archived rooms sort before archived
    val matchesAll = NovaSearchMatcher.filterChats(
      chats = allChats,
      peerMap = peerMap,
      currentUserId = "u_me",
      query = "дизайн",
      directAliases = aliases,
      chatDrafts = drafts,
      chatPrefs = prefs,
    )
    assertEquals(3, matchesAll.size)
    assertEquals("grp_proj", matchesAll[0].id)
    assertEquals("dm_alice", matchesAll[1].id)
    assertEquals("dm_bob", matchesAll[2].id)

    // activeOnly excludes archived dialogs cleanly
    val activeOnlyMatches = NovaSearchMatcher.filterChats(
      chats = allChats,
      peerMap = peerMap,
      currentUserId = "u_me",
      query = "дизайн",
      directAliases = aliases,
      chatDrafts = drafts,
      chatPrefs = prefs,
      activeOnly = true,
    )
    assertEquals(listOf("grp_proj", "dm_alice"), activeOnlyMatches.map { it.id })
  }

  @Test
  fun chatsHomeHeaderDisplaysOnlineAndOfflineNetworkBadgeAndTriggersRefresh() {
    var networkAvailable by mutableStateOf(true)
    var refreshClicks = 0

    composeRule.setContent {
      NovaTheme {
        ChatsHomeScreen(
          currentUserId = "u_me",
          myProfile = DirectoryProfile(
            userId = "u_me",
            novaId = "ID-0001",
            displayName = "Тимофей",
            customStatus = "всем спокойной ночи",
          ),
          chatsState = UiState.Success(emptyList()),
          directoryState = UiState.Success(emptyList()),
          chatPrefs = emptyMap(),
          selectedChatId = null,
          searchQuery = "",
          globalSearchResults = GlobalSearchResults(),
          isNetworkAvailable = networkAvailable,
          onRefreshNetworkStatus = { refreshClicks += 1 },
          onSearchQueryChange = {},
          onSelectChat = {},
          onOpenMessageResult = { _, _ -> },
          onOpenDirectWith = {},
          onCreateGroupOrChannel = { _, _, _, _, _, _, _ -> },
          onOpenProfile = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("header_network_status_indicator")
      .assertIsDisplayed()
      .assertContentDescriptionEquals("Сетевое соединение: Онлайн")
    composeRule.onNodeWithText("Онлайн").assertIsDisplayed()

    composeRule.onNodeWithTag("header_network_status_indicator").performClick()
    composeRule.waitForIdle()
    assertEquals(1, refreshClicks)

    networkAvailable = false
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("header_network_status_indicator")
      .assertIsDisplayed()
      .assertContentDescriptionEquals("Сетевое соединение: Офлайн")
    composeRule.onNodeWithText("Офлайн").assertIsDisplayed()
  }

  @Test
  fun chatsHomeInstantSearchFiltersActiveChatsAndSeparatesArchived() {
    val peerAlice = DirectoryProfile(userId = "u_alice", novaId = "ID-1001", displayName = "Анна Ковалёва")
    val peerViktor = DirectoryProfile(userId = "u_viktor", novaId = "ID-1002", displayName = "Виктор")
    val dmAnna = ChatRoom(
      id = "dm_anna",
      chatType = ChatType.DIRECT.name,
      title = "Личный чат",
      memberUids = listOf("u_me", "u_alice"),
      lastMessagePreview = "Отправила релиз на проверку",
    )
    val grpRelease = ChatRoom(
      id = "grp_release",
      chatType = ChatType.GROUP.name,
      title = "Релиз 2.0",
      memberUids = listOf("u_me", "u_alice", "u_viktor"),
      lastMessagePreview = "Всё готово",
    )
    val dmViktorArchived = ChatRoom(
      id = "dm_viktor_arch",
      chatType = ChatType.DIRECT.name,
      title = "Личный чат",
      memberUids = listOf("u_me", "u_viktor"),
      lastMessagePreview = "Старый релиз 1.0",
    )

    val allChats = listOf(dmAnna, grpRelease, dmViktorArchived)
    val directory = listOf(peerAlice, peerViktor)
    val peerMap = directory.associateBy { it.userId }
    val prefs = mapOf("dm_viktor_arch" to PrivateUserDoc(chatId = "dm_viktor_arch", archived = true))

    var queryState by mutableStateOf("")
    composeRule.setContent {
      NovaTheme {
        val searchResults = if (queryState.isBlank()) {
          GlobalSearchResults()
        } else {
          GlobalSearchResults(
            query = queryState,
            matchingChats = NovaSearchMatcher.filterChats(
              chats = allChats,
              peerMap = peerMap,
              currentUserId = "u_me",
              query = queryState,
              directAliases = emptyMap(),
              chatDrafts = emptyMap(),
              chatPrefs = prefs,
            ),
            matchingContacts = NovaSearchMatcher.filterContacts(directory, "u_me", queryState),
          )
        }
        ChatsHomeScreen(
          currentUserId = "u_me",
          myProfile = DirectoryProfile(userId = "u_me", novaId = "ID-0001", displayName = "Я"),
          chatsState = UiState.Success(allChats),
          directoryState = UiState.Success(directory),
          chatPrefs = prefs,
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
    composeRule.onNodeWithTag("chats_search_input").performTextInput("релиз")
    composeRule.waitForIdle()

    composeRule.onNodeWithText("Активные чаты и диалоги (2)").assertIsDisplayed()
    composeRule.onNodeWithTag("search_instant_count_badge").assertIsDisplayed()
    composeRule.onNodeWithTag("search_chat_item_dm_anna").assertIsDisplayed()
    composeRule.onNodeWithTag("search_chat_item_grp_release").assertIsDisplayed()
    composeRule.onNodeWithTag("global_search_results_list")
      .performScrollToNode(hasTestTag("search_chat_item_dm_viktor_arch"))
    composeRule.onNodeWithText("В архиве (1)").assertIsDisplayed()
    composeRule.onNodeWithTag("search_chat_item_dm_viktor_arch").assertIsDisplayed()

    composeRule.onNodeWithTag("clear_search_button").performClick()
    composeRule.waitForIdle()
    assertTrue(queryState.isEmpty())
  }

  @Test
  fun chatRoomHeaderDisplaysNetworkStatusIndicatorForOnlineAndOffline() {
    var online by mutableStateOf(true)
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
          isNetworkAvailable = online,
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chat_header_network_status")
      .assertIsDisplayed()
      .assertContentDescriptionEquals("Сетевое соединение: Онлайн")

    online = false
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chat_header_network_status")
      .assertIsDisplayed()
      .assertContentDescriptionEquals("Сетевое соединение: Офлайн")
    composeRule.onNodeWithText("Нет сети • Офлайн").assertIsDisplayed()
  }
}
