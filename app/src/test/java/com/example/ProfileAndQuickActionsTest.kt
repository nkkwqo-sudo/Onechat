package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.local.StatusMoodExpiryHelper
import com.example.data.local.StatusMoodExpiryPreset
import com.example.data.local.StatusMoodExpiryState
import com.example.data.model.ChatMessage
import com.example.data.model.DecryptedMessage
import com.example.data.model.PrivacyAudience
import com.example.ui.components.ChatAiReplyService
import com.example.ui.components.ChatAiReplyState
import com.example.ui.components.ChatAiReplySuggestion
import com.example.ui.components.ChatAiReplySuggestionsBar
import com.example.ui.screens.PrivacySnapshotCard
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
class ProfileAndQuickActionsTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun statusMoodExpiry_formatsRemainingAndDetectsExpiration() {
    val baseMs = 1_700_000_000_000L
    val fourHoursExp = StatusMoodExpiryHelper.computeExpiresAt(StatusMoodExpiryPreset.FOUR_HOURS, baseMs)
    val state = StatusMoodExpiryState(expiresAtMs = fourHoursExp, preset = StatusMoodExpiryPreset.FOUR_HOURS)

    assertFalse(state.isExpired(baseMs + 60_000L))
    assertEquals("3 ч 59 мин", state.remainingLabelRu(baseMs + 60_000L))
    assertTrue(state.isExpired(baseMs + 4L * 60L * 60L * 1000L))
    assertEquals("Истёк", state.remainingLabelRu(baseMs + 4L * 60L * 60L * 1000L))

    val foreverState = StatusMoodExpiryState(
      expiresAtMs = StatusMoodExpiryHelper.computeExpiresAt(StatusMoodExpiryPreset.FOREVER, baseMs),
      preset = StatusMoodExpiryPreset.FOREVER,
    )
    assertFalse(foreverState.isExpired(baseMs + 999_999_999L))
    assertNull(foreverState.remainingLabelRu(baseMs))
  }

  @Test
  fun privacySnapshotCard_showsLevelAndTriggersPresets() {
    var openClicked = false
    var privateClicked = false

    composeRule.setContent {
      NovaTheme {
        PrivacySnapshotCard(
          discoverable = false,
          lastSeenVisibility = PrivacyAudience.NOBODY,
          groupInvitePolicy = PrivacyAudience.CONTACTS,
          onApplyOpenPreset = { openClicked = true },
          onApplyPrivatePreset = { privateClicked = true },
        )
      }
    }

    composeRule.onNodeWithText("Приватный • 90%").assertIsDisplayed()
    composeRule.onNodeWithTag("privacy_preset_open_button").performClick()
    composeRule.onNodeWithTag("privacy_preset_private_button").performClick()
    assertTrue(openClicked)
    assertTrue(privateClicked)
  }

  @Test
  fun chatAiReplyService_buildsPromptAndParsesSuggestions() {
    val messages = listOf(
      DecryptedMessage(
        raw = ChatMessage(id = "1", senderId = "bob", senderName = "Боб"),
        text = "Успеешь сегодня к 18:00?",
      ),
      DecryptedMessage(
        raw = ChatMessage(id = "2", senderId = "me", senderName = "Я"),
        text = "Сейчас уточню!",
      ),
    )

    val prompt = ChatAiReplyService.buildConversationPrompt(messages, "me", "Команда")
    assertTrue(prompt.contains("Боб: Успеешь сегодня к 18:00?"))
    assertTrue(prompt.contains("Я: Сейчас уточню!"))

    val parsed = ChatAiReplyService.parseSuggestions(
      """
      1. Дружелюбно | Да, конечно, буду к 18:00!
      2. Коротко | Буду вовремя
      3. По делу | Подтверждаю встречу в 18:00.
      """.trimIndent(),
    )
    assertEquals(3, parsed.size)
    assertEquals("Дружелюбно", parsed[0].toneLabel)
    assertEquals("Да, конечно, буду к 18:00!", parsed[0].text)
    assertEquals("Коротко", parsed[1].toneLabel)
    assertEquals("По делу", parsed[2].toneLabel)
  }

  @Test
  fun chatAiReplySuggestionsBar_dispatchesSelectedReply() {
    var pickedText = ""
    composeRule.setContent {
      NovaTheme {
        ChatAiReplySuggestionsBar(
          state = ChatAiReplyState.Ready(
            listOf(
              ChatAiReplySuggestion("Дружелюбно", "Супер, скоро буду!"),
              ChatAiReplySuggestion("Коротко", "Ок, понял"),
            ),
          ),
          onPickSuggestion = { pickedText = it },
          onRetry = {},
          onClose = {},
        )
      }
    }

    composeRule.onNodeWithText("Супер, скоро буду!").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_reply_chip_1").performClick()
    assertEquals("Ок, понял", pickedText)
  }
}
