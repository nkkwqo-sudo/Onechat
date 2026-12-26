package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.model.NovaMusicPlayerState
import com.example.ui.components.MathSprintEngine
import com.example.ui.components.NovaChatQuickActions
import com.example.ui.components.NovaMathSprintGameCard
import com.example.ui.components.NovaMusicPlayerScreen
import com.example.ui.theme.NovaTheme
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotechatCleanChatsMathTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun mathSprintEngine_generatesValidChoicesAndScalesPointsByStreak() {
    val seeded = Random(42)
    repeat(20) { idx ->
      val level = (idx / 5) + 1
      val question = MathSprintEngine.generateQuestion(level = level, random = seeded)
      assertEquals("Expected 4 unique answer choices", 4, question.choices.toSet().size)
      assertTrue(
        "Choices should contain correctAnswer=${question.correctAnswer}",
        question.choices.contains(question.correctAnswer),
      )
      assertTrue(
        "Expression should end with '= ?'",
        question.expression.endsWith("= ?"),
      )
    }

    val p1 = MathSprintEngine.computePoints(1)
    val p3 = MathSprintEngine.computePoints(3)
    val p8 = MathSprintEngine.computePoints(8)
    val p20 = MathSprintEngine.computePoints(20)
    assertTrue(p3 > p1)
    assertTrue(p8 > p3)
    assertEquals(p8, p20)
  }

  @Test
  fun mathSprintGameCard_startsRoundAndDisplaysExpressionAndChoices() {
    composeRule.setContent {
      NovaTheme {
        NovaMathSprintGameCard(onScoreUpdate = {})
      }
    }

    composeRule.onNodeWithTag("math_sprint_game_card").assertIsDisplayed()
    composeRule.onNodeWithTag("math_sprint_start_button").assertIsDisplayed().performClick()

    composeRule.onNodeWithTag("math_sprint_expression").assertIsDisplayed()
    (0..3).forEach { idx ->
      composeRule.onNodeWithTag("math_sprint_choice_$idx").assertIsDisplayed()
    }
  }

  @Test
  fun chatQuickActions_generateIcebreakerMagicEightBallAndRpsMessages() {
    val seeded = Random(7)
    val icebreaker = NovaChatQuickActions.randomIcebreakerMessage(seeded)
    val magic8 = NovaChatQuickActions.magicEightBallMessage(seeded)
    val rps = NovaChatQuickActions.rpsThrowMessage(seeded)

    assertTrue(icebreaker.isNotBlank())
    assertTrue(icebreaker.contains("Вопрос дня"))
    assertTrue(magic8.isNotBlank())
    assertTrue(magic8.contains("Шар-8"))
    assertTrue(rps.isNotBlank())
    assertTrue(rps.contains("КНБ"))
  }

  @Test
  fun musicPlayerScreen_rendersBackButtonWhenOnBackProvidedAndInvokesCallback() {
    var closed = false
    composeRule.setContent {
      NovaTheme {
        NovaMusicPlayerScreen(
          playerState = NovaMusicPlayerState(),
          localTracks = emptyList(),
          playlists = emptyList(),
          favoriteTrackIds = emptySet(),
          onPlayTrack = { _, _ -> },
          onTogglePlayPause = {},
          onPrevious = {},
          onNext = {},
          onSeekFraction = {},
          onCycleSpeed = {},
          onToggleShuffle = {},
          onCycleRepeat = {},
          onToggleFavorite = {},
          onImportAudioFiles = {},
          onRemoveLocalTrack = {},
          onCreatePlaylist = { _, _ -> },
          onToggleTrackInPlaylist = { _, _ -> },
          onDeletePlaylist = {},
          onBack = { closed = true },
        )
      }
    }

    composeRule.onNodeWithTag("music_player_back_button")
      .assertIsDisplayed()
      .performClick()
    assertTrue("Expected onBack callback to fire", closed)
  }
}
