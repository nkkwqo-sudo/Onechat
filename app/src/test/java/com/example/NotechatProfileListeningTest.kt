package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.ChatRoom
import com.example.data.model.DirectoryProfile
import com.example.data.model.PrivacyAudience
import com.example.data.model.UserStatus
import com.example.ui.components.DirectChatHubSheet
import com.example.ui.components.UserQuickActionsSheet
import com.example.ui.screens.ProfileAndIdScreen
import com.example.ui.theme.NovaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotechatProfileListeningTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun directoryProfile_listeningFreshnessAndPrivacyRulesWork() {
    val now = 1_700_000_000_000L
    val fresh = DirectoryProfile(
      userId = "u_peer",
      displayName = "Мария",
      status = UserStatus.ONLINE.name,
      listeningTrackTitle = "Midnight City",
      listeningTrackArtist = "M83",
      listeningUpdatedAtMs = now - 60_000L,
    )
    assertTrue(fresh.hasFreshListeningTrack(now))
    assertEquals("Midnight City — M83", fresh.listeningLabel())
    assertTrue(fresh.isListeningVisibleTo(viewerUid = "u_me", nowMs = now))

    val stale = fresh.copy(listeningUpdatedAtMs = now - 7L * 60L * 60L * 1000L)
    assertFalse(stale.hasFreshListeningTrack(now))
    assertFalse(stale.isListeningVisibleTo(viewerUid = "u_me", nowMs = now))

    val invisible = fresh.copy(status = UserStatus.INVISIBLE.name)
    assertFalse(invisible.isListeningVisibleTo(viewerUid = "u_me", nowMs = now))
    assertTrue(invisible.isListeningVisibleTo(viewerUid = "u_peer", nowMs = now))

    val contactsOnly = fresh.copy(lastSeenVisibility = PrivacyAudience.CONTACTS.name)
    assertFalse(contactsOnly.isListeningVisibleTo(viewerUid = "u_me", isViewerContact = false, nowMs = now))
    assertTrue(contactsOnly.isListeningVisibleTo(viewerUid = "u_me", isViewerContact = true, nowMs = now))

    val nobody = fresh.copy(lastSeenVisibility = PrivacyAudience.NOBODY.name)
    assertFalse(nobody.isListeningVisibleTo(viewerUid = "u_me", isViewerContact = true, nowMs = now))
  }

  @Test
  fun userQuickActionsSheet_displaysPeerListeningTrackWhenVisible() {
    val peer = DirectoryProfile(
      userId = "peer_1",
      novaId = "ID-100200",
      displayName = "Алексей",
      status = UserStatus.ONLINE.name,
      listeningTrackTitle = "Северное сияние",
      listeningTrackArtist = "Кино",
      listeningUpdatedAtMs = System.currentTimeMillis(),
    )

    composeRule.setContent {
      NovaTheme {
        UserQuickActionsSheet(
          user = peer,
          isBlocked = false,
          viewerUid = "me_1",
          onDismiss = {},
          onWriteMessage = {},
          onToggleBlock = { _, _ -> },
          onSubmitReport = { _, _, _ -> },
        )
      }
    }

    composeRule.onNodeWithTag("profile_listening_card").assertIsDisplayed()
    composeRule.onNodeWithText("Сейчас слушает").assertIsDisplayed()
    composeRule.onNodeWithText("Северное сияние").assertIsDisplayed()
    composeRule.onNodeWithText("Кино").assertIsDisplayed()
  }

  @Test
  fun directChatHubSheet_displaysPeerListeningTrack() {
    val peer = DirectoryProfile(
      userId = "peer_2",
      novaId = "ID-300400",
      displayName = "Ольга",
      status = UserStatus.ONLINE.name,
      listeningTrackTitle = "Космос",
      listeningTrackArtist = "Электроника",
      listeningUpdatedAtMs = System.currentTimeMillis(),
    )

    composeRule.setContent {
      NovaTheme {
        DirectChatHubSheet(
          chatRoom = ChatRoom(id = "c_1", title = "Ольга", chatType = "DIRECT"),
          currentUserId = "me_1",
          peerProfile = peer,
          resolvedTitle = "Ольга",
          initialAlias = "",
          initialNote = "",
          myPublicKey = "PUB",
          chatPref = null,
          selfDestructSec = 0,
          isPinned = false,
          isArchived = false,
          isBiometricallyLocked = false,
          isPeerContact = true,
          viewerSharesLastSeen = true,
          animatedAvatarsEnabled = false,
          onSaveAlias = {},
          onSaveNote = {},
          onUpdateNotifications = { _, _, _ -> },
          onTogglePin = {},
          onToggleArchive = {},
          onToggleBiometricLock = {},
          onOpenSelfDestruct = {},
          onOpenCustomization = {},
          onOpenMediaGallery = {},
          onOpenPeerQr = {},
          onDismiss = {},
        )
      }
    }

    composeRule.onNodeWithTag("profile_listening_card").assertIsDisplayed()
    composeRule.onNodeWithText("Космос").assertIsDisplayed()
  }

  @Test
  fun profileScreen_showsAndTogglesOwnListeningPrivacy() {
    var toggledValue: Boolean? = null
    val me = DirectoryProfile(
      userId = "me_1",
      displayName = "Иван",
      listeningTrackTitle = "Ветер перемен",
      listeningTrackArtist = "Synthwave",
      listeningUpdatedAtMs = System.currentTimeMillis(),
    )

    composeRule.setContent {
      NovaTheme {
        ProfileAndIdScreen(
          profile = me,
          isUploadingAvatar = false,
          onSelectStatus = {},
          onSaveProfile = { _, _ -> },
          onSelectPreset = {},
          onUploadAvatarUri = {},
          shareListeningStatus = true,
          onToggleShareListening = { toggledValue = it },
        )
      }
    }

    composeRule.onNodeWithTag("profile_listening_card").assertIsDisplayed()
    composeRule.onNodeWithText("Вы сейчас слушаете").assertIsDisplayed()

    composeRule.onNodeWithTag("profile_list")
      .performScrollToNode(hasTestTag("profile_share_listening_switch"))
    composeRule.onNodeWithTag("profile_share_listening_switch")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    assertEquals(false, toggledValue)
  }

  @Test
  fun profileScreen_hidesListeningCardWhenDisabled() {
    val me = DirectoryProfile(
      userId = "me_1",
      displayName = "Иван",
      listeningTrackTitle = "Трек",
      listeningTrackArtist = "Артист",
      listeningUpdatedAtMs = System.currentTimeMillis(),
    )

    composeRule.setContent {
      NovaTheme {
        ProfileAndIdScreen(
          profile = me,
          isUploadingAvatar = false,
          onSelectStatus = {},
          onSaveProfile = { _, _ -> },
          onSelectPreset = {},
          onUploadAvatarUri = {},
          shareListeningStatus = false,
        )
      }
    }

    assertTrue(composeRule.onAllNodesWithTag("profile_listening_card").fetchSemanticsNodes().isEmpty())
  }
}
