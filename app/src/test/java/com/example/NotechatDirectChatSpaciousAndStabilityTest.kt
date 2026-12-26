package com.example

import androidx.compose.animation.AnimatedContent
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.DecryptedMessage
import com.example.data.model.SenderType
import com.example.data.model.UiState
import com.example.data.repository.AiStreamState
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.theme.NovaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotechatDirectChatSpaciousAndStabilityTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun directChat_movesBookmarksToOverflowAndHidesPerBubblePadlock() {
    val directRoom = ChatRoom(
      id = "dm_airy",
      title = "София",
      chatType = ChatType.DIRECT.name,
      memberUids = listOf("u_me", "u_peer"),
    )
    val msgs = listOf(
      DecryptedMessage(
        raw = ChatMessage(
          id = "m1",
          chatId = directRoom.id,
          authorUid = "u_me",
          senderId = "u_me",
          senderName = "Я",
          senderType = SenderType.USER.name,
          encrypted = true,
        ),
        text = "Привет! Как дела?",
      ),
    )

    composeRule.setContent {
      NovaTheme {
        ChatRoomScreen(
          chatRoom = directRoom,
          currentUserId = "u_me",
          messagesState = UiState.Success(msgs),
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
    }

    assertTrue(composeRule.onAllNodesWithTag("chat_bookmarks_button").fetchSemanticsNodes().isEmpty())
    assertTrue(
      composeRule.onAllNodesWithContentDescription("E2EE", useUnmergedTree = true)
        .fetchSemanticsNodes()
        .isEmpty(),
    )
    composeRule.onNodeWithTag("chat_wallpaper_header_button").assertIsDisplayed()
    composeRule.onNodeWithTag("chat_local_search_button").assertIsDisplayed()
    composeRule.onNodeWithTag("chat_overflow_menu_button").performClick()
    composeRule.onNodeWithTag("menu_chat_bookmarks").assertIsDisplayed()
  }

  @Test
  fun animatedContentKeyedByChatId_doesNotResetStateWhenPreviewChanges() {
    var mountedCount = 0
    val roomState = mutableStateOf(
      ChatRoom(
        id = "dm_stable",
        title = "Артём",
        chatType = ChatType.DIRECT.name,
        lastMessagePreview = "Старое сообщение",
      ),
    )

    composeRule.setContent {
      val currentRoom by roomState
      AnimatedContent(targetState = currentRoom.id, label = "test_room_key") { roomId ->
        val localCount = remember(roomId) {
          mountedCount++
          mutableIntStateOf(mountedCount)
        }
        Text("room=${roomId}_preview=${currentRoom.lastMessagePreview}_mount=${localCount.intValue}")
      }
    }

    composeRule.onNodeWithText("room=dm_stable_preview=Старое сообщение_mount=1").assertIsDisplayed()

    composeRule.runOnIdle {
      roomState.value = roomState.value.copy(lastMessagePreview = "Новое сообщение")
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithText("room=dm_stable_preview=Новое сообщение_mount=1").assertIsDisplayed()
    assertEquals(1, mountedCount)
  }
}
