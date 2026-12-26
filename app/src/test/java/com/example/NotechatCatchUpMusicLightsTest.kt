package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.MusicEqPreset
import com.example.data.model.NovaMusicPlayerState
import com.example.data.model.PrivateUserDoc
import com.example.ui.components.ChatAiReplyService
import com.example.ui.components.ChatCatchUpFilter
import com.example.ui.components.ChatsCatchUpBanner
import com.example.ui.components.LightsOutEngine
import com.example.ui.components.NovaLightsOutGameCard
import com.example.ui.components.computeChatCatchUpStats
import com.example.ui.components.isChatWaitingForReply
import com.example.ui.theme.NovaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotechatCatchUpMusicLightsTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun catchUpStats_countsWaitingPinnedMutedAndSkipsArchivedOrAi() {
    val rooms = listOf(
      ChatRoom(
        id = "r1",
        chatType = ChatType.DIRECT.name,
        title = "Аня",
        lastMessageSenderName = "Аня",
        lastMessagePreview = "Привет, как дела?",
      ),
      ChatRoom(
        id = "r2",
        chatType = ChatType.DIRECT.name,
        title = "Боб",
        lastMessageSenderName = "Вы",
        lastMessagePreview = "Уже иду",
      ),
      ChatRoom(
        id = "r3",
        chatType = ChatType.GROUP.name,
        title = "Команда",
        lastMessageSenderName = "Макс",
        lastMessagePreview = "Новый релиз готов",
      ),
      ChatRoom(
        id = "r_archived",
        chatType = ChatType.DIRECT.name,
        title = "Старый чат",
        lastMessageSenderName = "Кто-то",
        lastMessagePreview = "Давно",
      ),
      ChatRoom(
        id = "r_ai",
        chatType = ChatType.AI.name,
        title = "Zavqon AI",
        lastMessageSenderName = "Zavqon AI",
        lastMessagePreview = "Чем помочь?",
      ),
    )
    val prefs = mapOf(
      "r3" to PrivateUserDoc(chatId = "r3", muted = true),
      "r_archived" to PrivateUserDoc(chatId = "r_archived", archived = true),
    )
    val pinned = setOf("r1", "r3")

    assertTrue(isChatWaitingForReply(rooms[0], myDisplayName = "Я"))
    assertFalse(isChatWaitingForReply(rooms[1], myDisplayName = "Я"))
    assertFalse(isChatWaitingForReply(rooms[4], myDisplayName = "Я"))

    val stats = computeChatCatchUpStats(rooms, prefs, pinned, myDisplayName = "Я")
    assertEquals(3, stats.activeCount)
    assertEquals(2, stats.waitingReplyCount)
    assertEquals(2, stats.pinnedCount)
    assertEquals(1, stats.mutedCount)
    assertEquals(1, stats.archivedCount)
  }

  @Test
  fun chatsCatchUpBanner_displaysCountsAndTriggersFilterCallback() {
    val rooms = listOf(
      ChatRoom(
        id = "r1",
        chatType = ChatType.DIRECT.name,
        title = "Аня",
        lastMessageSenderName = "Аня",
        lastMessagePreview = "Ответишь?",
      ),
    )
    val stats = computeChatCatchUpStats(rooms, emptyMap(), setOf("r1"), myDisplayName = "Я")
    var selected: ChatCatchUpFilter? = null

    composeRule.setContent {
      NovaTheme {
        ChatsCatchUpBanner(
          stats = stats,
          activeFilter = ChatCatchUpFilter.ALL,
          onSelectFilter = { selected = it },
        )
      }
    }

    composeRule.onNodeWithTag("chats_catch_up_banner").assertIsDisplayed()
    composeRule.onNodeWithTag("chats_waiting_badge").assertIsDisplayed()
    composeRule.onNodeWithTag("catch_up_filter_waiting").performClick()
    assertEquals(ChatCatchUpFilter.WAITING_REPLY, selected)
  }

  @Test
  fun lightsOutEngine_togglesCrossAndGeneratesSolvableBoards() {
    val empty = List(LightsOutEngine.CELL_COUNT) { false }
    assertTrue(LightsOutEngine.isSolved(empty))

    val afterCenter = LightsOutEngine.toggle(empty, 2, 2)
    assertEquals(5, LightsOutEngine.remainingLitCount(afterCenter))
    assertFalse(LightsOutEngine.isSolved(afterCenter))

    val toggledBack = LightsOutEngine.toggle(afterCenter, 2, 2)
    assertTrue(LightsOutEngine.isSolved(toggledBack))

    val afterCorner = LightsOutEngine.toggle(empty, 0, 0)
    assertEquals(3, LightsOutEngine.remainingLitCount(afterCorner))

    val generated = LightsOutEngine.generateSolvableBoard(level = 2, random = Random(42))
    assertEquals(LightsOutEngine.CELL_COUNT, generated.size)
    assertFalse(LightsOutEngine.isSolved(generated))

    assertTrue(LightsOutEngine.computeLevelScore(moves = 5, level = 2) > LightsOutEngine.computeLevelScore(moves = 20, level = 2))
  }

  @Test
  fun lightsOutGameCard_tapsCellAndIncrementsMoves() {
    composeRule.setContent {
      NovaTheme {
        NovaLightsOutGameCard(onScoreUpdate = {})
      }
    }

    composeRule.onNodeWithTag("lights_out_game_card").assertIsDisplayed()
    composeRule.onNodeWithTag("lights_out_cell_2_2").performClick()
    val ones = composeRule.onAllNodes(androidx.compose.ui.test.hasText("1")).fetchSemanticsNodes()
    assertTrue("Expected both Level and Moves pills to show 1", ones.size >= 2)
  }

  @Test
  fun voiceSummaryPrompt_containsTranscript() {
    val transcript = "Привет! Встреча переносится на завтра в десять утра в переговорке на третьем этаже."
    val prompt = ChatAiReplyService.buildVoiceSummaryPrompt(transcript)
    assertTrue(prompt.contains(transcript))
    assertTrue(prompt.contains("1–2"))
  }

  @Test
  fun musicPlayerState_hasFiveCustomEqBandsAndZeroCrossfadeByDefault() {
    val state = NovaMusicPlayerState()
    assertEquals(5, state.customEqBands.size)
    assertEquals(0, state.crossfadeSeconds)
    assertEquals("Свой", MusicEqPreset.CUSTOM.labelRu)
    assertEquals(MusicEqPreset.CUSTOM, MusicEqPreset.fromRaw("CUSTOM"))
  }
}
