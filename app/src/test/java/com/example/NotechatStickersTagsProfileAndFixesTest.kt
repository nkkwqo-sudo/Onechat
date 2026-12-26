package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DirectoryProfile
import com.example.data.model.GlobalSearchResults
import com.example.data.model.UiState
import com.example.data.model.UserStatus
import com.example.ui.components.StickerPackTagStore
import com.example.ui.screens.ChatsHomeScreen
import com.example.ui.screens.ProfileAndIdScreen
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
class NotechatStickersTagsProfileAndFixesTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun chatsHome_keepsMusicPlayerOnlyNextToSearchAndShortensStoryLabel() {
    val me = DirectoryProfile(
      userId = "u_me",
      novaId = "ID-1001",
      displayName = "Тимофей",
      status = UserStatus.ONLINE.name,
    )
    composeRule.setContent {
      NovaTheme {
        ChatsHomeScreen(
          currentUserId = "u_me",
          myProfile = me,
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
          onOpenMusicPlayer = {},
        )
      }
    }

    assertTrue(
      composeRule.onAllNodesWithTag("open_music_player_header_button")
        .fetchSemanticsNodes()
        .isEmpty(),
    )
    composeRule.onNodeWithTag("open_music_player_button").assertIsDisplayed()
    composeRule.onNodeWithText("История").assertIsDisplayed()
  }

  @Test
  fun createGroupSheet_usesUnifiedScrollListWithPinnedCreateButton() {
    val peers = (1..6).map { i ->
      DirectoryProfile(
        userId = "u_peer_$i",
        novaId = "ID-200$i",
        displayName = "Участник $i",
        status = UserStatus.ONLINE.name,
      )
    }

    composeRule.setContent {
      NovaTheme {
        ChatsHomeScreen(
          currentUserId = "u_me",
          myProfile = DirectoryProfile(userId = "u_me", novaId = "ID-1", displayName = "Я"),
          chatsState = UiState.Success(emptyList()),
          directoryState = UiState.Success(peers),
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
        )
      }
    }

    composeRule.onNodeWithTag("create_chat_fab").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("create_room_scroll_list").assertIsDisplayed()
    composeRule.onNodeWithTag("confirm_create_room_button").assertIsDisplayed()
  }

  @Test
  fun editProfile_pinsSaveChangesButtonImmediatelyVisible() {
    val profile = DirectoryProfile(
      userId = "u_me",
      novaId = "ID-777",
      displayName = "Тимофей",
      username = "timofeika",
      status = UserStatus.ONLINE.name,
    )

    composeRule.setContent {
      NovaTheme {
        ProfileAndIdScreen(
          profile = profile,
          isUploadingAvatar = false,
          onSelectStatus = {},
          onSaveProfile = { _, _ -> },
          onSelectPreset = {},
          onUploadAvatarUri = {},
          currentUserId = "u_me",
          chatsCount = 12,
          miniGamesTotalScore = 450,
        )
      }
    }

    composeRule.onNodeWithTag("open_edit_profile_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("edit_profile_save_button").assertIsDisplayed()
    composeRule.onNodeWithTag("edit_profile_top_save_button").assertIsDisplayed()
  }

  @Test
  fun stickerPackTagStore_parsesPersistsAndReturnsDefaults() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val parsed = StickerPackTagStore.parseCsvTags("#Мемы, эмоции;  работа, мемы")
    assertEquals(listOf("мемы", "эмоции", "работа"), parsed)

    val defaultTags = StickerPackTagStore.tagsForPack("CYBER_CATS", emptyMap())
    assertTrue("коты" in defaultTags)

    val savedMap = StickerPackTagStore.saveTagsForPack(app, "custom_pack_42", listOf("Кот", "#лайк"))
    assertEquals(listOf("кот", "лайк"), savedMap["custom_pack_42"])

    val reloaded = StickerPackTagStore.loadAll(app)
    assertEquals(listOf("кот", "лайк"), StickerPackTagStore.tagsForPack("custom_pack_42", reloaded))
  }
}
