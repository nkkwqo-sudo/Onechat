package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.local.NovaSettingsState
import com.example.security.E2eeCryptoManager
import com.example.ui.components.LocalNovaLiquidGlassEnabled
import com.example.ui.screens.MiniGamesScreen
import com.example.ui.screens.SettingsScreen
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
class NotechatConsolePasswordAndLiquidGlassTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun settingsScreen_togglesLiquidGlassPreference() {
    var lastValue: Boolean? = null
    composeRule.setContent {
      NovaTheme {
        SettingsScreen(
          settings = NovaSettingsState(liquidGlassEnabled = true),
          onSetThemeMode = {},
          onSetNotificationsEnabled = {},
          onSetCompactMessages = {},
          onSetPasscode = {},
          onDisablePasscode = {},
          onLockNow = {},
          onSignOut = {},
          onSetLiquidGlassEnabled = { lastValue = it },
        )
      }
    }

    composeRule.onNode(hasScrollAction())
      .performScrollToNode(hasTestTag("settings_liquid_glass_switch"))
    composeRule.onNodeWithTag("settings_liquid_glass_switch")
      .assertIsDisplayed()
      .performClick()
    assertEquals(false, lastValue)
  }

  @Test
  fun settingsScreen_defaultConsolePasswordIsActiveAndRejectsWrongPassword() {
    var openedConsole = false
    val defaultSettings = NovaSettingsState(consolePasswordHash = "", consolePasswordSalt = "")

    assertTrue(defaultSettings.hasConsolePassword)
    assertFalse(
      E2eeCryptoManager.verifyPasscode(
        "wrong-pass",
        defaultSettings.effectiveConsolePasswordSalt,
        defaultSettings.effectiveConsolePasswordHash,
      ),
    )

    composeRule.setContent {
      NovaTheme {
        SettingsScreen(
          settings = defaultSettings,
          onSetThemeMode = {},
          onSetNotificationsEnabled = {},
          onSetCompactMessages = {},
          onSetPasscode = {},
          onDisablePasscode = {},
          onLockNow = {},
          onSignOut = {},
          onVerifyConsolePassword = {
            E2eeCryptoManager.verifyPasscode(
              it,
              defaultSettings.effectiveConsolePasswordSalt,
              defaultSettings.effectiveConsolePasswordHash,
            )
          },
          onOpenConsole = { openedConsole = true },
        )
      }
    }

    composeRule.onNode(hasScrollAction())
      .performScrollToNode(hasTestTag("settings_console_footer_card"))
    composeRule.onNodeWithTag("settings_console_footer_card").performClick()
    composeRule.onNodeWithTag("console_password_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("console_password_submit_button").assertIsNotEnabled()

    composeRule.onNodeWithTag("console_password_input").performTextInput("wrong123")
    composeRule.onNodeWithTag("console_password_submit_button").performClick()
    composeRule.onNodeWithTag("console_password_error").assertIsDisplayed()
    assertFalse(openedConsole)
  }

  @Test
  fun settingsScreen_changeConsolePasswordFlowUpdatesPasswordAfterVerifyingCurrent() {
    val salt = E2eeCryptoManager.generateSaltHex()
    val hash = E2eeCryptoManager.hashPasscode("cur123", salt)
    var savedPassword: String? = null
    var openedConsole = false

    composeRule.setContent {
      NovaTheme {
        SettingsScreen(
          settings = NovaSettingsState(consolePasswordHash = hash, consolePasswordSalt = salt),
          onSetThemeMode = {},
          onSetNotificationsEnabled = {},
          onSetCompactMessages = {},
          onSetPasscode = {},
          onDisablePasscode = {},
          onLockNow = {},
          onSignOut = {},
          onVerifyConsolePassword = { E2eeCryptoManager.verifyPasscode(it, salt, hash) },
          onSetConsolePassword = { savedPassword = it },
          onOpenConsole = { openedConsole = true },
        )
      }
    }

    composeRule.onNode(hasScrollAction())
      .performScrollToNode(hasTestTag("settings_console_footer_card"))
    composeRule.onNodeWithTag("settings_console_footer_card").performClick()
    composeRule.onNodeWithTag("console_password_dialog").assertIsDisplayed()

    composeRule.onNodeWithTag("console_password_input").performTextInput("cur123")
    composeRule.onNodeWithTag("console_change_password_button").performClick()

    composeRule.onNodeWithTag("console_password_input").performTextInput("dev123")
    composeRule.onNodeWithTag("console_password_confirm_input").performTextInput("dev123")
    composeRule.onNodeWithTag("console_password_submit_button").performClick()

    assertEquals("dev123", savedPassword)
    assertTrue(openedConsole)
  }

  @Test
  fun settingsScreen_existingConsolePasswordBlocksWrongAndUnlocksCorrect() {
    val salt = E2eeCryptoManager.generateSaltHex()
    val hash = E2eeCryptoManager.hashPasscode("secret99", salt)
    var openedConsole = false

    composeRule.setContent {
      NovaTheme {
        SettingsScreen(
          settings = NovaSettingsState(
            consolePasswordSalt = salt,
            consolePasswordHash = hash,
          ),
          onSetThemeMode = {},
          onSetNotificationsEnabled = {},
          onSetCompactMessages = {},
          onSetPasscode = {},
          onDisablePasscode = {},
          onLockNow = {},
          onSignOut = {},
          onVerifyConsolePassword = { E2eeCryptoManager.verifyPasscode(it, salt, hash) },
          onOpenConsole = { openedConsole = true },
        )
      }
    }

    composeRule.onNode(hasScrollAction())
      .performScrollToNode(hasTestTag("settings_console_footer_card"))
    composeRule.onNodeWithTag("settings_console_footer_card").performClick()
    composeRule.onNodeWithTag("console_password_dialog").assertIsDisplayed()

    composeRule.onNodeWithTag("console_password_input").performTextInput("wrong")
    composeRule.onNodeWithTag("console_password_submit_button").performClick()
    composeRule.onNodeWithTag("console_password_error").assertIsDisplayed()
    assertFalse(openedConsole)

    composeRule.onNodeWithTag("console_password_input").performTextInput("secret99")
    composeRule.onNodeWithTag("console_password_submit_button").performClick()
    assertTrue(openedConsole)
  }

  @Test
  fun miniGamesScreen_rendersGlassStageOnlyWhenLiquidGlassEnabled() {
    composeRule.setContent {
      NovaTheme {
        CompositionLocalProvider(LocalNovaLiquidGlassEnabled provides true) {
          MiniGamesScreen()
        }
      }
    }
    composeRule.onNodeWithTag("mini_games_catalog_lobby").assertIsDisplayed()
    composeRule.onNodeWithTag("mini_game_lobby_card_G2048").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mini_game_glass_stage").assertIsDisplayed()
  }

  @Test
  fun miniGamesScreen_hidesGlassStageWhenLiquidGlassDisabled() {
    composeRule.setContent {
      NovaTheme {
        CompositionLocalProvider(LocalNovaLiquidGlassEnabled provides false) {
          MiniGamesScreen()
        }
      }
    }
    composeRule.onNodeWithTag("mini_games_catalog_lobby").assertIsDisplayed()
    composeRule.onNodeWithTag("mini_game_lobby_card_G2048").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(composeRule.onAllNodesWithTag("mini_game_glass_stage").fetchSemanticsNodes().isEmpty())
  }
}
