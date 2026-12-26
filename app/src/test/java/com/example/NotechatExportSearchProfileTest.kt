package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.DecryptedMessage
import com.example.data.model.DirectoryProfile
import com.example.ui.components.SettingsSecureExportCard
import com.example.ui.components.SettingsSecureExportCrypto
import com.example.ui.components.StickerManagerModalSheet
import com.example.ui.screens.ProfileAndIdScreen
import com.example.ui.theme.NovaTheme
import org.json.JSONObject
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
class NotechatExportSearchProfileTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun secureExportCrypto_roundTripsTranscriptsAndKeysAndRejectsWrongPassphrase() {
    val chat = ChatRoom(id = "c1", title = "Команда", chatType = "group")
    val msg = DecryptedMessage(
      raw = ChatMessage(
        id = "m1",
        senderId = "u1",
        senderName = "Алиса",
        createdAt = com.google.firebase.Timestamp(java.util.Date(123456L)),
        messageType = "text",
      ),
      text = "Привет, мир!",
    )

    val (payload, chatCount, messageCount) = SettingsSecureExportCrypto.buildPayloadJson(
      chats = listOf(chat),
      messagesByChat = mapOf("c1" to listOf(msg)),
      publicKey = "PUB_KEY_SAMPLE",
      privateKey = "PRIV_KEY_SECRET",
      includeTranscripts = true,
      includeKeys = true,
      exportedAtMs = 999L,
    )
    assertEquals(1, chatCount)
    assertEquals(1, messageCount)

    val envelope = SettingsSecureExportCrypto.encryptExportEnvelope(
      plaintextJson = payload,
      passphrase = "ExportPass#42",
      chatCount = chatCount,
      messageCount = messageCount,
      includesKeys = true,
      exportedAtMs = 999L,
    )

    assertFalse(envelope.contains("PRIV_KEY_SECRET"))
    assertFalse(envelope.contains("Привет, мир!"))

    val wrongFailed = runCatching {
      SettingsSecureExportCrypto.decryptExportEnvelope(envelope, "WrongPass#99")
    }.isFailure
    assertTrue(wrongFailed)

    val decrypted = SettingsSecureExportCrypto.decryptExportEnvelope(envelope, "ExportPass#42")
    val obj = JSONObject(decrypted)
    assertEquals("PRIV_KEY_SECRET", obj.getJSONObject("identityKeys").getString("privateKey"))
    assertEquals(
      "Привет, мир!",
      obj.getJSONArray("transcripts").getJSONObject(0).getJSONArray("messages").getJSONObject(0).getString("text"),
    )
  }

  @Test
  fun settingsSecureExportCard_validatesPassphraseAndCheckboxes() {
    composeRule.setContent {
      NovaTheme {
        SettingsSecureExportCard(
          chats = listOf(ChatRoom(id = "c1", title = "Тест")),
          messagesByChat = emptyMap(),
          ecPublicKey = "PUB",
          ecPrivateKey = "PRIV",
        )
      }
    }

    composeRule.onNodeWithTag("settings_open_secure_export_button").performClick()
    composeRule.onNodeWithTag("secure_export_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("secure_export_confirm_button").assertIsNotEnabled()

    composeRule.onNodeWithTag("secure_export_passphrase_input").performTextInput("abc123")
    composeRule.onNodeWithTag("secure_export_confirm_input").performTextInput("abc124")
    composeRule.onNodeWithTag("secure_export_confirm_button").assertIsNotEnabled()

    composeRule.onNodeWithTag("secure_export_confirm_input").performClick()
    composeRule.onNodeWithTag("secure_export_confirm_button").assertIsNotEnabled()
  }

  @Test
  fun stickerManagerSheet_togglesSearchBarVisibility() {
    composeRule.setContent {
      NovaTheme {
        StickerManagerModalSheet(
          installedPackIds = emptySet(),
          customStickerPacks = emptyList(),
          onToggleInstallPack = {},
          onCreateCustomPack = { _, _, _ -> },
          onUploadPhotoForNewPack = { _, _ -> },
          onDeleteCustomPack = {},
          onDismiss = {},
        )
      }
    }

    assertTrue(composeRule.onAllNodesWithTag("sticker_store_search_input").fetchSemanticsNodes().isEmpty())
    composeRule.onNodeWithTag("sticker_manager_search_toggle").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sticker_store_search_input").assertIsDisplayed()
  }

  @Test
  fun profileEditDialog_quickMoodChipAndClearButtonsWork() {
    composeRule.setContent {
      NovaTheme {
        ProfileAndIdScreen(
          profile = DirectoryProfile(
            userId = "u1",
            displayName = "Иван",
            bio = "Привет",
            customStatus = "Старый",
          ),
          isUploadingAvatar = false,
          onSelectStatus = {},
          onSaveProfile = { _, _ -> },
          onSelectPreset = {},
          onUploadAvatarUri = {},
        )
      }
    }

    composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("open_edit_profile_button"))
    composeRule.onNodeWithTag("open_edit_profile_button").performClick()
    composeRule.onNodeWithTag("edit_profile_screen").assertIsDisplayed()

    composeRule.onNodeWithTag("edit_profile_status_chip_0").performScrollTo().performClick()
    composeRule.onAllNodesWithText("На связи ⚡").fetchSemanticsNodes().let {
      assertTrue(it.isNotEmpty())
    }

    composeRule.onNodeWithTag("edit_profile_clear_bio_button").performScrollTo().performClick()
    composeRule.onNodeWithTag("edit_profile_bio_input").performScrollTo()
    composeRule.onAllNodesWithText("0/240", useUnmergedTree = true).fetchSemanticsNodes().let {
      assertTrue(it.isNotEmpty())
    }
    composeRule.onNodeWithTag("edit_profile_save_button").performScrollTo().assertIsEnabled()
  }
}
