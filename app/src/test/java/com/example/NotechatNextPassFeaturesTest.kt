package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.data.local.ChatBookmarkItem
import com.example.data.local.NovaBookmarksCodec
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.NovaVideoItem
import com.example.data.model.NovaVideoKind
import com.example.ui.components.ChatBookmarksSheetContent
import com.example.ui.components.ChatGameEngine
import com.example.ui.components.NimInteractiveBoard
import com.example.ui.components.ShareVideoToChatSheetContent
import com.example.ui.components.buildSharedVideoMessageText
import com.example.ui.theme.NovaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotechatNextPassFeaturesTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun bookmarksCodec_roundTripsMessagesAndSnippets() {
    val items = listOf(
      ChatBookmarkItem(
        id = "bmk_1",
        chatId = "chat_1",
        chatTitle = "Команда",
        messageId = "msg_42",
        senderName = "Алиса",
        text = "Важный адрес встречи",
        isSnippet = false,
        savedAtMs = 1700000000000L,
      ),
      ChatBookmarkItem(
        id = "snp_1",
        snippetTitle = "Приветствие",
        text = "Привет! Скоро буду на связи.",
        isSnippet = true,
        savedAtMs = 1700000005000L,
      ),
    )

    val decoded = NovaBookmarksCodec.decode(NovaBookmarksCodec.encode(items))
    assertEquals(2, decoded.size)
    assertEquals("msg_42", decoded[0].messageId)
    assertFalse(decoded[0].isSnippet)
    assertEquals("Приветствие", decoded[1].snippetTitle)
    assertTrue(decoded[1].isSnippet)
  }

  @Test
  fun bookmarksSheet_filtersTabsCreatesSnippetAndInsertsText() {
    var createdTitle = ""
    var createdText = ""
    var insertedText = ""
    val sampleBookmarks = listOf(
      ChatBookmarkItem(
        id = "bmk_here",
        chatId = "room_a",
        chatTitle = "Дизайн",
        messageId = "m1",
        senderName = "Боб",
        text = "Макет готов",
        isSnippet = false,
      ),
      ChatBookmarkItem(
        id = "snp_saved",
        snippetTitle = "Подпись",
        text = "Спасибо за ответ!",
        isSnippet = true,
      ),
    )

    composeRule.setContent {
      NovaTheme {
        ChatBookmarksSheetContent(
          currentChatId = "room_a",
          bookmarks = sampleBookmarks,
          onInsertIntoComposer = { insertedText = it },
          onCopyText = {},
          onCreateSnippet = { title, text ->
            createdTitle = title
            createdText = text
          },
          onDeleteBookmark = {},
          onDismiss = {},
        )
      }
    }

    composeRule.onNodeWithText("Макет готов").assertIsDisplayed()
    composeRule.onNodeWithTag("bookmark_insert_bmk_here").performClick()
    assertEquals("Макет готов", insertedText)

    composeRule.onNodeWithTag("bookmarks_tab_snippets").performClick()
    composeRule.onNodeWithText("Спасибо за ответ!").assertIsDisplayed()

    composeRule.onNodeWithTag("bookmarks_add_snippet_toggle").performClick()
    composeRule.onNodeWithTag("snippet_title_input").performTextInput("Адрес")
    composeRule.onNodeWithTag("snippet_text_input").performTextInput("ул. Мира, 10")
    composeRule.onNodeWithTag("snippet_save_button").performClick()
    assertEquals("Адрес", createdTitle)
    assertEquals("ул. Мира, 10", createdText)
  }

  @Test
  fun shareVideoToChat_formatsMessageAndDispatchesSelectedChat() {
    val video = NovaVideoItem(
      id = "vid_share_1",
      title = "Утренний обзор",
      description = "Коротко о новостях",
      author = "Notechat TV",
      category = "Технологии",
      kind = NovaVideoKind.SHORT,
      mediaUrlOrPath = "https://example.com/short.mp4",
    )
    val formatted = buildSharedVideoMessageText(video, "Посмотри это!")
    assertTrue(formatted.contains("Короткое видео: Утренний обзор"))
    assertTrue(formatted.contains("Notechat TV"))
    assertTrue(formatted.contains("https://example.com/short.mp4"))
    assertTrue(formatted.contains("Посмотри это!"))

    val chats = listOf(
      ChatRoom(id = "c1", title = "Рабочий чат", chatType = ChatType.GROUP.name),
      ChatRoom(id = "c2", title = "Семья", chatType = ChatType.DIRECT.name),
    )
    var sentRoomId = ""
    var sentComment = ""

    composeRule.setContent {
      NovaTheme {
        ShareVideoToChatSheetContent(
          video = video,
          chats = chats,
          onSendToChat = { room, comment ->
            sentRoomId = room.id
            sentComment = comment
          },
          onDismiss = {},
        )
      }
    }

    composeRule.onNodeWithTag("share_video_comment_input").performTextInput("Крутой клип")
    composeRule.onNodeWithTag("share_video_search_input").performTextInput("Семья")
    composeRule.onNodeWithTag("share_video_send_c2").performClick()
    assertEquals("c2", sentRoomId)
    assertEquals("Крутой клип", sentComment)
  }

  @Test
  fun nimEngine_enforcesRulesAndBoardEmitsMove() {
    assertEquals(listOf(3, 5, 7), ChatGameEngine.parseNimRows(ChatGameEngine.NIM_INITIAL_STATE))
    assertEquals("1,5,7", ChatGameEngine.applyNimMove("3,5,7", 0, 2))
    assertNull(ChatGameEngine.applyNimMove("3,5,7", 0, 4))
    assertNull(ChatGameEngine.applyNimMove("0,5,7", 0, 1))
    assertNull(ChatGameEngine.applyNimMove("3,5,7", 3, 1))
    assertFalse(ChatGameEngine.isNimFinished("0,0,1"))
    assertTrue(ChatGameEngine.isNimFinished("0,0,0"))

    var playedRow = -1
    var playedCount = -1
    composeRule.setContent {
      NovaTheme {
        NimInteractiveBoard(
          gameId = "nim_t1",
          boardState = "3,5,7",
          enabled = true,
          compact = false,
          onTakeSticks = { row, count ->
            playedRow = row
            playedCount = count
          },
        )
      }
    }

    composeRule.onNodeWithTag("nim_row_nim_t1_1").performClick()
    composeRule.onNodeWithTag("nim_take_nim_t1_3").performClick()
    assertEquals(1, playedRow)
    assertEquals(3, playedCount)
  }
}
