package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.local.NovaSettingsState
import com.example.data.model.CallStatus
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.ChatWallpaperPattern
import com.example.data.model.DirectoryProfile
import com.example.data.model.NovaCallSession
import com.example.data.model.UiState
import com.example.data.repository.AiStreamState
import com.example.ui.components.VoiceRoomInviteSheet
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.SettingsScreen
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
class NotechatWallpaperAndVoiceRoomTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun settingsScreen_wallpaperStudioOpensAndSelectsPattern() {
    var selectedPattern: ChatWallpaperPattern? = null
    val targetPattern = ChatWallpaperPattern.entries.first { it != ChatWallpaperPattern.NONE }

    composeRule.setContent {
      NovaTheme {
        SettingsScreen(
          settings = NovaSettingsState(defaultWallpaperPattern = ChatWallpaperPattern.NONE),
          onSetThemeMode = {},
          onSetNotificationsEnabled = {},
          onSetCompactMessages = {},
          onSetPasscode = {},
          onDisablePasscode = {},
          onLockNow = {},
          onSignOut = {},
          onSetDefaultWallpaperPattern = { selectedPattern = it },
        )
      }
    }

    composeRule.onNodeWithTag("settings_wallpaper_studio_toggle").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_wallpaper_pattern_${targetPattern.name}")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()

    assertEquals(targetPattern, selectedPattern)
  }

  @Test
  fun chatRoomScreen_showsWallpaperHeaderButtonForDirectChat() {
    val directRoom = ChatRoom(
      id = "dm_1",
      title = "Алексей",
      chatType = ChatType.DIRECT.name,
      memberUids = listOf("u_me", "u_peer"),
    )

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
        )
      }
    }

    composeRule.onNodeWithTag("chat_wallpaper_header_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
  }

  @Test
  fun chatRoomScreen_channelSupportsAudioRoomHeaderAndInviteBanner() {
    var invitedClicked = false
    val channelRoom = ChatRoom(
      id = "ch_1",
      title = "Новости",
      chatType = ChatType.CHANNEL.name,
      memberUids = listOf("u_me"),
    )
    val liveCall = NovaCallSession(
      id = "call_1",
      callerUid = "u_me",
      callerName = "Вы",
      calleeUid = channelRoom.id,
      calleeName = channelRoom.title,
      memberUids = listOf("u_me"),
      status = CallStatus.ACTIVE.name,
      groupCall = true,
      chatId = channelRoom.id,
      chatTitle = channelRoom.title,
      activeParticipantUids = listOf("u_me"),
      activeParticipantNames = mapOf("u_me" to "Вы"),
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
          activeGroupCall = liveCall,
          onInviteToGroupCall = { invitedClicked = true },
        )
      }
    }

    composeRule.onNodeWithTag("chat_group_call_button").assertIsDisplayed()
    composeRule.onNodeWithTag("active_group_call_banner").assertIsDisplayed()
    composeRule.onNodeWithTag("active_group_call_invite_button").assertIsDisplayed().performClick()
    assertTrue(invitedClicked)
  }

  @Test
  fun voiceRoomInviteSheet_filtersInvitesAndDisablesActiveParticipants() {
    var invitedUserId: String? = null
    var notifiedAll = false
    val call = NovaCallSession(
      id = "call_g1",
      callerUid = "u_me",
      callerName = "Я",
      calleeUid = "grp_1",
      calleeName = "Команда",
      memberUids = listOf("u_me", "u_live", "u_member"),
      status = CallStatus.ACTIVE.name,
      groupCall = true,
      chatId = "grp_1",
      chatTitle = "Команда",
      activeParticipantUids = listOf("u_me", "u_live"),
      activeParticipantNames = mapOf("u_me" to "Я", "u_live" to "Олег"),
    )
    val room = ChatRoom(
      id = "grp_1",
      title = "Команда",
      chatType = ChatType.GROUP.name,
      memberUids = listOf("u_me", "u_live", "u_member"),
    )
    val directory = listOf(
      DirectoryProfile(userId = "u_live", displayName = "Олег", username = "oleg"),
      DirectoryProfile(userId = "u_member", displayName = "Мария", username = "maria"),
      DirectoryProfile(userId = "u_ext", displayName = "Даниил", username = "daniil"),
    )

    composeRule.setContent {
      NovaTheme {
        VoiceRoomInviteSheet(
          call = call,
          room = room,
          currentUserId = "u_me",
          directoryUsers = directory,
          onInviteUser = { invitedUserId = it.userId },
          onNotifyAllInChat = { notifiedAll = true },
          onDismiss = {},
        )
      }
    }

    composeRule.onNodeWithTag("voice_room_invite_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("voice_room_invite_user_u_live").assertIsNotEnabled()
    composeRule.onNodeWithTag("voice_room_invite_user_u_member").assertIsEnabled()

    composeRule.onNodeWithTag("voice_room_invite_all_button").performClick()
    assertTrue(notifiedAll)

    composeRule.onNodeWithTag("voice_room_invite_search").performTextInput("Даниил")
    composeRule.onNodeWithTag("voice_room_invite_user_u_ext").performClick()
    assertEquals("u_ext", invitedUserId)
  }
}
