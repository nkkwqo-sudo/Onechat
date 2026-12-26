package com.example

import android.Manifest
import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.DecryptedMessage
import com.example.data.model.SenderType
import com.example.data.model.UiState
import com.example.data.repository.AiStreamState
import com.example.ui.components.FullScreenImagePreviewDialog
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.theme.NovaTheme
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import androidx.test.core.app.ApplicationProvider
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotechatSearchZoomVoiceAndCleanRoomsTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun directChat_removesAiQuickRepliesAndTogglesMicToVideoNoteOnTap() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)
    val directRoom = ChatRoom(
      id = "dm_voice_toggle",
      title = "Алина",
      chatType = ChatType.DIRECT.name,
      memberUids = listOf("u_me", "u_peer"),
    )
    var voiceStarted = false
    var voiceStopped = false

    composeRule.setContent {
      NovaTheme {
        ChatRoomScreen(
          chatRoom = directRoom,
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
          onStartVoiceRecording = { voiceStarted = true },
          onStopAndSendVoiceRecording = { voiceStopped = true },
        )
      }
    }

    assertTrue(composeRule.onAllNodesWithTag("ai_reply_draft_button").fetchSemanticsNodes().isEmpty())
    composeRule.onNodeWithTag("voice_record_start_button").assertIsDisplayed()

    composeRule.onNodeWithTag("voice_record_start_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("video_note_start_button").assertIsDisplayed()
    assertFalse(voiceStarted)

    composeRule.onNodeWithTag("video_note_start_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("voice_record_start_button").assertIsDisplayed()
    assertFalse(voiceStarted)

    composeRule.onNodeWithTag("voice_record_start_button").performTouchInput {
      down(center)
      advanceEventTime(450L)
      up()
    }
    composeRule.waitForIdle()
    assertTrue(voiceStarted)
    assertTrue(voiceStopped)
  }

  @Test
  fun groupRoom_hidesHeaderClutterAndPerBubblePadlock() {
    val groupRoom = ChatRoom(
      id = "grp_clean",
      title = "Команда",
      chatType = ChatType.GROUP.name,
      memberUids = listOf("u_me", "u_a", "u_b"),
    )
    val msgs = listOf(
      DecryptedMessage(
        raw = ChatMessage(
          id = "gm1",
          chatId = groupRoom.id,
          authorUid = "u_a",
          senderId = "u_a",
          senderName = "Марк",
          senderType = SenderType.USER.name,
          encrypted = true,
        ),
        text = "Встреча в 18:00",
      ),
    )

    composeRule.setContent {
      NovaTheme {
        ChatRoomScreen(
          chatRoom = groupRoom,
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

    assertTrue(composeRule.onAllNodesWithTag("chat_media_grid_button").fetchSemanticsNodes().isEmpty())
    assertTrue(composeRule.onAllNodesWithTag("chat_bookmarks_button").fetchSemanticsNodes().isEmpty())
    assertTrue(
      composeRule.onAllNodesWithContentDescription("E2EE", useUnmergedTree = true)
        .fetchSemanticsNodes()
        .isEmpty(),
    )

    composeRule.onNodeWithTag("chat_overflow_menu_button").performClick()
    composeRule.onNodeWithTag("menu_chat_bookmarks").assertIsDisplayed()
    composeRule.onNodeWithTag("menu_media_grid").assertIsDisplayed()
  }

  @Test
  fun channelRoom_showsCleanReadOnlyFooter() {
    val channelRoom = ChatRoom(
      id = "ch_clean",
      title = "Новости",
      chatType = ChatType.CHANNEL.name,
      ownerId = "u_owner",
      memberUids = listOf("u_owner", "u_me"),
    )

    composeRule.setContent {
      NovaTheme {
        ChatRoomScreen(
          chatRoom = channelRoom,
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
        )
      }
    }

    assertTrue(composeRule.onAllNodesWithTag("chat_media_grid_button").fetchSemanticsNodes().isEmpty())
    assertTrue(composeRule.onAllNodesWithTag("chat_bookmarks_button").fetchSemanticsNodes().isEmpty())
    composeRule.onNodeWithText("Канал только для чтения").assertIsDisplayed()
  }

  @Test
  fun fullScreenImagePreviewDialog_supportsZoomControls() {
    val dummyFile = File.createTempFile("preview_zoom_", ".png").apply { deleteOnExit() }

    composeRule.setContent {
      NovaTheme {
        FullScreenImagePreviewDialog(
          file = dummyFile,
          title = "Фото",
          onDismiss = {},
          onOpenExternal = {},
        )
      }
    }

    composeRule.onNodeWithTag("photo_zoom_controls").assertIsDisplayed()
    composeRule.onNodeWithText("100%").assertIsDisplayed()
    composeRule.onNodeWithTag("photo_zoom_out_button").assertIsNotEnabled()

    composeRule.onNodeWithTag("photo_zoom_in_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("150%").assertIsDisplayed()
    composeRule.onNodeWithTag("photo_zoom_out_button").assertIsEnabled()

    composeRule.onNodeWithTag("photo_zoom_reset_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("100%").assertIsDisplayed()
    composeRule.onNodeWithTag("photo_zoom_out_button").assertIsNotEnabled()
  }
}
