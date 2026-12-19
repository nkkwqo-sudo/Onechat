package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.NovaPreferences
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivityStartupTest {

  @get:Rule
  val composeRule = createEmptyComposeRule()

  private lateinit var prefs: NovaPreferences

  @Before
  fun resetPrefs() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    prefs = NovaPreferences(context)
    prefs.disablePasscode()
    prefs.setBiometricEnabled(false)
    prefs.endActiveAccountSession()
  }

  private fun waitForTag(tag: String) {
    composeRule.waitForIdle()
    try {
      composeRule.waitUntil(timeoutMillis = 12_000L) {
        composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
      }
    } catch (e: Throwable) {
      val tree = runCatching {
        composeRule.onAllNodes(androidx.compose.ui.test.isRoot()).fetchSemanticsNodes()
          .indices.joinToString("\n") { idx ->
            composeRule.onAllNodes(androidx.compose.ui.test.isRoot())[idx].printToString()
          }
      }.getOrDefault("")
      throw AssertionError("Timed out waiting for tag '$tag'. Tree:\n$tree", e)
    }
  }

  @Test
  fun coldStartRendersAuthScreenAndRegistersLocalAccountWithoutCrashing() {
    ActivityScenario.launch(MainActivity::class.java).use {
      waitForTag("auth_mode_tabs")
      composeRule.onNodeWithTag("auth_mode_tabs").performScrollTo().assertIsDisplayed()
      composeRule.onNodeWithTag("auth_tab_REGISTER").performScrollTo().performClick()
      waitForTag("auth_register_login_input")
      composeRule.onNodeWithTag("auth_register_login_input").performScrollTo().performTextInput("novabotuser")
      composeRule.onNodeWithTag("auth_register_password_input").performScrollTo().performTextInput("pass1234")
      composeRule.onNodeWithTag("auth_register_password_repeat_input").performScrollTo().performTextInput("pass1234")
      composeRule.onNodeWithTag("auth_register_submit_button").performScrollTo().performClick()
      waitForTag("chats_search_input")
      composeRule.onNodeWithTag("chats_search_input").assertIsDisplayed()
    }
  }

  @Test
  fun localAccountBootstrapEntersAuthenticatedShellAndSwitchesTabsWithoutCrashing() {
    runBlocking {
      prefs.registerLocalAccount("startup_tester", "pass1234")
    }
    ActivityScenario.launch(MainActivity::class.java).use {
      waitForTag("chats_search_input")
      composeRule.onNodeWithTag("chats_search_input").assertIsDisplayed()
      composeRule.onNodeWithTag("nav_orb_button").assertIsDisplayed().performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("nav_orb_menu").assertIsDisplayed()
      composeRule.onNodeWithTag("bottom_tab_VIDEOS").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("videos_tab_regular").assertIsDisplayed()
      composeRule.onNodeWithTag("nav_orb_button").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("bottom_tab_GAMES").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("mini_games_screen").assertIsDisplayed()
      composeRule.onNodeWithTag("nav_orb_button").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("bottom_tab_PROFILE").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("nav_orb_button").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("bottom_tab_SETTINGS").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("nav_orb_button").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("bottom_tab_CHATS").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("chats_search_input").assertIsDisplayed()
    }
  }

  @Test
  fun passcodeAndBiometricLockOverlayOnBootUnlocksIntoAppWithoutCrashing() {
    runBlocking {
      prefs.registerLocalAccount("locked_tester", "pass1234")
      prefs.setPasscode("4829")
      prefs.setBiometricEnabled(true)
    }
    ActivityScenario.launch(MainActivity::class.java).use {
      waitForTag("lock_screen_overlay")
      composeRule.onNodeWithTag("lock_screen_overlay").assertIsDisplayed()
      composeRule.onNodeWithTag("pin_key_4").performClick()
      composeRule.onNodeWithTag("pin_key_8").performClick()
      composeRule.onNodeWithTag("pin_key_2").performClick()
      composeRule.onNodeWithTag("pin_key_9").performClick()
      waitForTag("chats_search_input")
      composeRule.onNodeWithTag("chats_search_input").assertIsDisplayed()
    }
  }

  @Test
  fun switchingBetweenSavedAccountsInsideSessionWorksWithoutCrashing() {
    val acc1 = runBlocking {
      val first = prefs.registerLocalAccount("switch_one", "pass1111")
      prefs.registerLocalAccount("switch_two", "pass2222")
      first
    }
    ActivityScenario.launch(MainActivity::class.java).use {
      waitForTag("chats_search_input")
      composeRule.onNodeWithTag("chats_search_input").assertIsDisplayed()

      runBlocking {
        prefs.activateLocalAccount(acc1.uid)
      }
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("chats_search_input").assertIsDisplayed()
    }
  }
}
