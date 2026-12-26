package com.example

import android.Manifest
import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.NovaPreferences
import com.example.data.local.NovaSettingsState
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.DecryptedMessage
import com.example.data.model.MessageTranslationEntry
import com.example.data.model.MessageType
import com.example.data.model.NovaAppLanguage
import com.example.data.model.NovaAuthLocalization
import com.example.data.model.SenderType
import com.example.data.model.UiState
import com.example.data.model.VoiceTranscriptEntry
import com.example.data.remote.NovaLanguageAiService
import com.example.data.repository.AiStreamState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.NovaTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotechatTranslateLanguageVoiceTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun novaAppLanguage_supportsAllRequestedLanguagesAndAuthLocalization() {
    val expected = listOf(
      NovaAppLanguage.RUSSIAN,
      NovaAppLanguage.ENGLISH,
      NovaAppLanguage.JAPANESE,
      NovaAppLanguage.KOREAN,
      NovaAppLanguage.FRENCH,
      NovaAppLanguage.SPANISH,
      NovaAppLanguage.ARABIC,
      NovaAppLanguage.PORTUGUESE,
      NovaAppLanguage.ITALIAN,
      NovaAppLanguage.GERMAN,
    )
    expected.forEach { lang ->
      assertTrue(lang in NovaAppLanguage.entries)
      assertTrue(lang in NovaAppLanguage.FEATURED)
      assertEquals(lang, NovaAppLanguage.fromRaw(lang.code))
      val localized = NovaAuthLocalization.forLanguage(lang)
      assertTrue(localized.registerButton.isNotBlank())
      assertTrue(localized.googleButton.isNotBlank())
      assertTrue(localized.idSignInButton.isNotBlank())
    }
    assertTrue(NovaAppLanguage.search("япон").contains(NovaAppLanguage.JAPANESE))
    assertTrue(NovaAppLanguage.search("kor").contains(NovaAppLanguage.KOREAN))
    assertTrue(NovaAppLanguage.search("العربية").contains(NovaAppLanguage.ARABIC))
  }

  @Test
  fun preferences_persistsAppTranslationVoiceLanguagesAndAutoTranslate() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val prefs = NovaPreferences(app)

    prefs.setAppLanguage(NovaAppLanguage.JAPANESE, syncTranslationAndVoice = true)
    var state = prefs.settingsFlow.first()
    assertEquals(NovaAppLanguage.JAPANESE, state.appLanguage)
    assertEquals(NovaAppLanguage.JAPANESE, state.translationLanguage)
    assertEquals(NovaAppLanguage.JAPANESE, state.voiceTranscriptionLanguage)

    prefs.setTranslationLanguage(NovaAppLanguage.FRENCH)
    prefs.setVoiceTranscriptionLanguage(NovaAppLanguage.KOREAN)
    prefs.setAutoTranslateIncomingMessages(true)

    state = prefs.settingsFlow.first()
    assertEquals(NovaAppLanguage.JAPANESE, state.appLanguage)
    assertEquals(NovaAppLanguage.FRENCH, state.translationLanguage)
    assertEquals(NovaAppLanguage.KOREAN, state.voiceTranscriptionLanguage)
    assertTrue(state.autoTranslateIncomingMessages)
  }

  @Test
  fun languageAiService_promptsAndParsersHandleMultilingualTranscription() {
    val translationPrompt = NovaLanguageAiService.buildTranslationPrompt(
      sourceText = "Bonjour, comment ça va ?",
      targetLanguage = NovaAppLanguage.SPANISH,
    )
    assertTrue(translationPrompt.contains("Spanish"))
    assertTrue(translationPrompt.contains("Bonjour, comment ça va ?"))

    val voicePrompt = NovaLanguageAiService.buildVoiceTranscriptionPrompt(NovaAppLanguage.GERMAN)
    assertTrue(voicePrompt.contains("German"))
    assertTrue(voicePrompt.contains("DETECTED_LANG:"))
    assertTrue(voicePrompt.contains("TEXT:"))

    val parsed = NovaLanguageAiService.parseVoiceTranscriptionResponse(
      rawOutput = "DETECTED_LANG: Japanese\nTEXT: Guten Abend! Wir treffen uns um sieben Uhr.",
      targetLanguage = NovaAppLanguage.GERMAN,
    )
    assertTrue(parsed.isSuccess)
    assertEquals("Guten Abend! Wir treffen uns um sieben Uhr.", parsed.getOrThrow().text)
    assertEquals("Japanese", parsed.getOrThrow().detectedLanguage)

    val noSpeech = NovaLanguageAiService.parseVoiceTranscriptionResponse(
      rawOutput = "NO_SPEECH",
      targetLanguage = NovaAppLanguage.RUSSIAN,
    )
    assertTrue(noSpeech.isFailure)
    assertEquals("audio/mp4", NovaLanguageAiService.normalizeAudioMimeType("audio/m4a"))
  }

  @Test
  fun authScreen_languageSelectorSwitchesAuthCopyAcrossLanguages() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val prefs = NovaPreferences(app)
    runBlocking {
      prefs.setAppLanguage(NovaAppLanguage.RUSSIAN, syncTranslationAndVoice = true)
    }

    composeRule.setContent {
      NovaTheme {
        AuthScreen(
          preferences = prefs,
          allowAutoSignIn = false,
          onAuthSuccess = {},
        )
      }
    }

    composeRule.onNodeWithTag("auth_language_selector_button").assertIsDisplayed()
    composeRule.onNodeWithText("Продолжить с Google").assertIsDisplayed()

    composeRule.onNodeWithTag("auth_language_selector_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("language_picker_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("language_option_en").performScrollTo().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithText("Continue with Google").assertIsDisplayed()

    composeRule.onNodeWithTag("auth_language_selector_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("language_option_ja").performScrollTo().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithText("Googleで続行").assertIsDisplayed()
  }

  @Test
  fun settingsScreen_displaysLanguageCardAndAllowsChangingInterfaceTranslationAndVoiceLanguages() {
    var settingsState by mutableStateOf(NovaSettingsState())

    composeRule.setContent {
      NovaTheme {
        SettingsScreen(
          settings = settingsState,
          onSetThemeMode = {},
          onSetNotificationsEnabled = {},
          onSetCompactMessages = {},
          onSetPasscode = {},
          onDisablePasscode = {},
          onLockNow = {},
          onSignOut = {},
          onSetAppLanguage = { lang -> settingsState = settingsState.copy(appLanguage = lang) },
          onSetTranslationLanguage = { lang -> settingsState = settingsState.copy(translationLanguage = lang) },
          onSetVoiceTranscriptionLanguage = { lang ->
            settingsState = settingsState.copy(voiceTranscriptionLanguage = lang)
          },
          onSetAutoTranslateIncomingMessages = { enabled ->
            settingsState = settingsState.copy(autoTranslateIncomingMessages = enabled)
          },
        )
      }
    }

    composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_languages_card"))
    composeRule.onNodeWithTag("settings_languages_card").assertIsDisplayed()
    composeRule.onNodeWithTag("settings_featured_lang_ko").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(NovaAppLanguage.KOREAN, settingsState.appLanguage)

    composeRule.onNodeWithTag("settings_auto_translate_switch").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(settingsState.autoTranslateIncomingMessages)

    composeRule.onNodeWithTag("settings_translation_language_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("language_picker_list").performScrollToNode(hasTestTag("language_option_es"))
    composeRule.onNodeWithTag("language_option_es").performClick()
    composeRule.waitForIdle()
    assertEquals(NovaAppLanguage.SPANISH, settingsState.translationLanguage)

    composeRule.onNodeWithTag("settings_voice_language_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("language_picker_list").performScrollToNode(hasTestTag("language_option_fr"))
    composeRule.onNodeWithTag("language_option_fr").performClick()
    composeRule.waitForIdle()
    assertEquals(NovaAppLanguage.FRENCH, settingsState.voiceTranscriptionLanguage)
  }

  @Test
  fun chatRoomScreen_supportsHubVoiceRecording_incomingTranslation_andVoiceLanguageSelection() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)

    val dmRoom = ChatRoom(
      id = "dm_lang_voice",
      title = "Kenji",
      chatType = ChatType.DIRECT.name,
      memberUids = listOf("u_me", "u_kenji"),
    )
    val textMsg = DecryptedMessage(
      raw = ChatMessage(
        id = "m1",
        chatId = dmRoom.id,
        authorUid = "u_kenji",
        senderId = "u_kenji",
        senderName = "Kenji",
        senderType = SenderType.USER.name,
        messageType = MessageType.TEXT.name,
      ),
      text = "おはようございます！今日の予定はどうですか？",
    )
    val voiceMsg = DecryptedMessage(
      raw = ChatMessage(
        id = "v1",
        chatId = dmRoom.id,
        authorUid = "u_kenji",
        senderId = "u_kenji",
        senderName = "Kenji",
        senderType = SenderType.USER.name,
        messageType = MessageType.VOICE.name,
        mediaDurationMs = 4_200L,
      ),
      text = "Голосовое сообщение",
    )

    var voiceRecordingStarted = false
    var pickedVoiceLang: NovaAppLanguage? = null
    var transcribedTargetLang: NovaAppLanguage? = null
    var translateClicked = false
    var translations by mutableStateOf<Map<String, MessageTranslationEntry>>(emptyMap())
    var voiceEntries by mutableStateOf<Map<String, VoiceTranscriptEntry>>(emptyMap())
    var voiceLang by mutableStateOf(NovaAppLanguage.RUSSIAN)

    composeRule.setContent {
      NovaTheme {
        ChatRoomScreen(
          chatRoom = dmRoom,
          currentUserId = "u_me",
          messagesState = UiState.Success(listOf(textMsg, voiceMsg)),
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
          onStartVoiceRecording = { voiceRecordingStarted = true },
          translationLanguage = NovaAppLanguage.RUSSIAN,
          voiceTranscriptionLanguage = voiceLang,
          translatedMessages = translations,
          voiceTranscriptEntries = voiceEntries,
          onTranslateMessage = { msg, lang ->
            translateClicked = true
            translations = translations + (
              msg.raw.id to MessageTranslationEntry(
                messageId = msg.raw.id,
                targetLanguage = lang,
                translatedText = "Доброе утро! Какие планы на сегодня?",
                isExpanded = true,
              )
            )
          },
          onSetVoiceTranscriptionLanguage = { lang ->
            pickedVoiceLang = lang
            voiceLang = lang
          },
          onTranscribeVoiceWithLanguage = { msg, lang ->
            transcribedTargetLang = lang
            voiceEntries = voiceEntries + (
              msg.raw.id to VoiceTranscriptEntry(
                messageId = msg.raw.id,
                text = "Добро пожаловать в Notechat!",
                targetLanguage = lang,
                detectedLanguage = "Japanese",
              )
            )
          },
        )
      }
    }

    // 1. Incoming message translation
    composeRule.onNodeWithTag("chat_messages_list").performScrollToIndex(0)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("translate_message_inline_m1").performClick()
    composeRule.waitForIdle()
    assertTrue("Expected translate_message_inline_m1 click to trigger onTranslateMessage", translateClicked)
    composeRule.onNodeWithTag("translated_message_block_m1", useUnmergedTree = true).assertExists()
    composeRule.onNodeWithText("Доброе утро! Какие планы на сегодня?", useUnmergedTree = true).assertExists()

    // 2. Voice message language chip & transcription result with detected language
    composeRule.onNodeWithTag("chat_messages_list").performScrollToIndex(1)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("voice_transcript_lang_v1").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("language_picker_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("language_picker_list").performScrollToNode(hasTestTag("language_option_en"))
    composeRule.onNodeWithTag("language_option_en").performClick()
    composeRule.waitForIdle()
    assertEquals(NovaAppLanguage.ENGLISH, pickedVoiceLang)
    assertEquals(NovaAppLanguage.ENGLISH, transcribedTargetLang)
    composeRule.onNodeWithTag("voice_transcript_v1", useUnmergedTree = true).assertExists()
    composeRule.onNodeWithText("Добро пожаловать в Notechat!", useUnmergedTree = true).assertExists()

    // 3. Direct 1-tap voice recording action via Composer Action Hub
    composeRule.onNodeWithTag("composer_hub_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("chat_voice_record_hub_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    assertTrue(voiceRecordingStarted)
  }
}
