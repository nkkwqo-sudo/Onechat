package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.ChatType
import com.example.ui.components.ChannelPollQuickTemplates
import com.example.ui.components.CreatePollDialog
import com.example.ui.components.GroupPollQuickTemplates
import com.example.ui.components.PollQuickTemplate
import com.example.ui.components.PollQuickTemplateInlineBar
import com.example.ui.components.PollQuickTemplateStore
import com.example.ui.components.PollQuickTemplatesSheetContent
import com.example.ui.components.PollTemplateScope
import com.example.ui.components.defaultPollTemplateScopeFor
import com.example.ui.components.pollTemplatesForScope
import com.example.ui.theme.NovaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotechatPollQuickTemplatesTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun scopeRoutingAndJsonRoundTrip_preserveGroupChannelAndCustomTemplates() {
    assertEquals(PollTemplateScope.GROUP, defaultPollTemplateScopeFor(ChatType.GROUP))
    assertEquals(PollTemplateScope.CHANNEL, defaultPollTemplateScopeFor(ChatType.CHANNEL))
    assertEquals(PollTemplateScope.ALL, defaultPollTemplateScopeFor(ChatType.DIRECT))

    val customGroup = PollQuickTemplate(
      id = "custom_standup",
      labelRu = "Стендап",
      question = "Что делаем сегодня?",
      options = listOf("Фронтенд", "Бэкенд", "Релиз"),
      allowMultiple = true,
      isAnonymous = false,
      scope = PollTemplateScope.GROUP,
      isCustom = true,
    )
    val customQuiz = PollQuickTemplate(
      id = "custom_quiz",
      labelRu = "Квиз дня",
      question = "2 + 2 = ?",
      options = listOf("3", "4", "5"),
      scope = PollTemplateScope.CHANNEL,
      quizCorrectIndex = 1,
      quizExplanation = "Базовая арифметика",
      isCustom = true,
    )

    val groupList = pollTemplatesForScope(PollTemplateScope.GROUP, listOf(customGroup, customQuiz))
    assertEquals("custom_standup", groupList.first().id)
    assertTrue(groupList.any { it.id == "group_checkin" })
    assertTrue(groupList.none { it.id == "ch_stream" })

    val channelList = pollTemplatesForScope(PollTemplateScope.CHANNEL, listOf(customGroup, customQuiz))
    assertEquals("custom_quiz", channelList.first().id)
    assertTrue(channelList.any { it.id == "ch_topic" })
    assertTrue(channelList.any { it.id == "ch_quiz" && it.quizCorrectIndex == 1 })

    val encoded = PollQuickTemplateStore.encodeTemplates(listOf(customGroup, customQuiz))
    val decoded = PollQuickTemplateStore.decodeTemplates(encoded)
    assertEquals(2, decoded.size)
    assertEquals(customQuiz.quizCorrectIndex, decoded[1].quizCorrectIndex)
    assertEquals(customQuiz.quizExplanation, decoded[1].quizExplanation)
    assertTrue(PollQuickTemplateStore.decodeTemplates("not-json").isEmpty())
  }

  @Test
  fun inlineBar_showsGroupHeadingAndDispatchesTemplateAndAllClicks() {
    var pickedId: String? = null
    var openedAll = false

    composeRule.setContent {
      NovaTheme {
        PollQuickTemplateInlineBar(
          chatType = ChatType.GROUP,
          customTemplates = emptyList(),
          onPickTemplate = { pickedId = it.id },
          onOpenAllTemplates = { openedAll = true },
        )
      }
    }

    composeRule.onNodeWithTag("in_chat_poll_templates_bar").assertIsDisplayed()
    composeRule.onNodeWithText("Быстрые опросы группы").assertIsDisplayed()
    composeRule.onNodeWithTag("inline_poll_template_meeting").performClick()
    assertEquals("meeting", pickedId)

    composeRule.onNodeWithTag("open_all_poll_templates_button").performClick()
    assertTrue(openedAll)
  }

  @Test
  fun templatesSheet_publishesEditsAndSwitchesBetweenChannelAndGroupScopes() {
    var publishedId: String? = null
    var editedId: String? = null
    val channelTopic = ChannelPollQuickTemplates.first { it.id == "ch_topic" }
    val groupCheckin = GroupPollQuickTemplates.first { it.id == "group_checkin" }

    composeRule.setContent {
      NovaTheme {
        PollQuickTemplatesSheetContent(
          chatType = ChatType.CHANNEL,
          customTemplates = emptyList(),
          onInstantPublish = { publishedId = it.id },
          onEditInDialog = { editedId = it.id },
          onCreateBlankPoll = {},
          onDeleteCustomTemplate = {},
          onDismiss = {},
        )
      }
    }

    composeRule.onNodeWithTag("poll_templates_sheet").assertIsDisplayed()
    composeRule.onNode(androidx.compose.ui.test.hasScrollToIndexAction())
      .performScrollToNode(androidx.compose.ui.test.hasTestTag("poll_sheet_card_${channelTopic.id}"))
    composeRule.onNodeWithTag("poll_sheet_card_${channelTopic.id}").assertIsDisplayed()
    composeRule.onNodeWithTag("poll_sheet_send_${channelTopic.id}").performScrollTo().performClick()
    assertEquals(channelTopic.id, publishedId)

    composeRule.onNodeWithTag("poll_sheet_edit_${channelTopic.id}").performScrollTo().performClick()
    assertEquals(channelTopic.id, editedId)

    composeRule.onNodeWithTag("poll_sheet_scope_GROUP").performClick()
    composeRule.onNode(androidx.compose.ui.test.hasScrollToIndexAction())
      .performScrollToNode(androidx.compose.ui.test.hasTestTag("poll_sheet_card_${groupCheckin.id}"))
    composeRule.onNodeWithTag("poll_sheet_card_${groupCheckin.id}").assertIsDisplayed()
  }

  @Test
  fun createPollDialog_prefillsChannelQuizAndSavesCustomTemplate() {
    val quizTemplate = ChannelPollQuickTemplates.first { it.id == "ch_quiz" }
    var savedTemplate: PollQuickTemplate? = null

    composeRule.setContent {
      NovaTheme {
        CreatePollDialog(
          chatType = ChatType.CHANNEL,
          initialTemplate = quizTemplate,
          customTemplates = emptyList(),
          onSaveCustomTemplate = { savedTemplate = it },
          onDismiss = {},
          onCreatePoll = { _, _, _, _, _, _ -> },
        )
      }
    }

    composeRule.onNodeWithTag("poll_question_input").assertTextContains(quizTemplate.question)
    composeRule.onNodeWithTag("poll_quiz_explanation_input").assertTextContains(quizTemplate.quizExplanation)
    composeRule.onNodeWithTag("poll_save_template_button")
      .performScrollTo()
      .performClick()

    assertNotNull(savedTemplate)
    assertEquals(PollTemplateScope.CHANNEL, savedTemplate?.scope)
    assertEquals(quizTemplate.quizCorrectIndex, savedTemplate?.quizCorrectIndex)
    assertEquals(quizTemplate.question, savedTemplate?.question)
  }
}
