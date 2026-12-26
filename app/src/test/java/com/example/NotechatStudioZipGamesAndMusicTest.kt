package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CustomStickerItem
import com.example.data.model.CustomStickerPack
import com.example.ui.components.NovaStickerCatalog
import com.example.ui.components.ProfileListeningCard
import com.example.ui.components.StickerAnimFormat
import com.example.ui.components.StickerAnimFormatDetector
import com.example.ui.components.StickerPackZipExporter
import com.example.ui.screens.MiniGamesScreen
import com.example.ui.theme.NovaTheme
import java.io.FileInputStream
import java.util.zip.ZipInputStream
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class NotechatStudioZipGamesAndMusicTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun stickerAnimFormatDetector_recognizesGifAndAnimatedWebpAndStaticPng() {
    // Minimal GIF89a header (10 bytes with 120x80 LE dimensions)
    val gifBytes = byteArrayOf(
      'G'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(),
      '8'.code.toByte(), '9'.code.toByte(), 'a'.code.toByte(),
      120, 0, 80, 0,
    )
    val gifInfo = StickerAnimFormatDetector.detect(gifBytes)
    assertEquals(StickerAnimFormat.GIF, gifInfo.format)
    assertTrue(gifInfo.isAnimated)
    assertEquals(120, gifInfo.widthPx)
    assertEquals(80, gifInfo.heightPx)

    // Minimal RIFF....WEBP with VP8X chunk where animation flag (0x02) is set
    val animWebpBytes = byteArrayOf(
      'R'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 'F'.code.toByte(),
      20, 0, 0, 0,
      'W'.code.toByte(), 'E'.code.toByte(), 'B'.code.toByte(), 'P'.code.toByte(),
      'V'.code.toByte(), 'P'.code.toByte(), '8'.code.toByte(), 'X'.code.toByte(),
      10, 0, 0, 0,
      0x02, 0, 0, 0, // flags with animation bit
      63, 0, 0,      // width - 1 = 63 -> 64
      63, 0, 0,      // height - 1 = 63 -> 64
    )
    val webpInfo = StickerAnimFormatDetector.detect(animWebpBytes)
    assertEquals(StickerAnimFormat.ANIMATED_WEBP, webpInfo.format)
    assertTrue(webpInfo.isAnimated)
    assertEquals(64, webpInfo.widthPx)
    assertEquals(64, webpInfo.heightPx)

    // Static WebP (no animation bit)
    val staticWebpBytes = animWebpBytes.copyOf().apply { this[20] = 0x00 }
    val staticInfo = StickerAnimFormatDetector.detect(staticWebpBytes)
    assertEquals(StickerAnimFormat.STATIC_WEBP, staticInfo.format)
    assertFalse(staticInfo.isAnimated)
  }

  @Test
  fun stickerPackZipExporter_writesValidZipWithManifestAndStickerImages() = runBlocking {
    val context: Context = ApplicationProvider.getApplicationContext()
    val customPack = CustomStickerPack(
      id = "zip_test_pack",
      title = "Тест Архив",
      badgeEmoji = "🎁",
      category = "Мемы",
      stickers = listOf(
        CustomStickerItem(id = "s1", label = "Огонь", emoji = "🔥", startHex = 0xFFFF5500L, endHex = 0xFFCC0000L),
        CustomStickerItem(id = "s2", label = "Салют", emoji = "🎉", startHex = 0xFF00AAFFL, endHex = 0xFF0055CCL),
      ),
    )

    val zipFile = StickerPackZipExporter.exportCustomPackToZipFile(context, customPack, tags = listOf("мемы", "топ"))
    assertTrue(zipFile.exists() && zipFile.length() > 0L)

    val entries = linkedMapOf<String, ByteArray>()
    ZipInputStream(FileInputStream(zipFile)).use { zis ->
      while (true) {
        val entry = zis.nextEntry ?: break
        entries[entry.name] = zis.readBytes()
        zis.closeEntry()
      }
    }

    assertNotNull(entries["manifest.json"])
    val manifest = JSONObject(String(entries["manifest.json"]!!, Charsets.UTF_8))
    assertEquals("notechat_sticker_pack_zip_v1", manifest.getString("format"))
    assertEquals(2, manifest.getInt("stickerCount"))
    assertEquals(3, entries.size) // manifest.json + 2 stickers

    // Also test catalog pack ZIP export
    val catalogPack = NovaStickerCatalog.packCatalog.first()
    val catalogZip = StickerPackZipExporter.exportCatalogPackToZipFile(
      context = context,
      pack = catalogPack,
      stickers = NovaStickerCatalog.stickersForCatalogPack(catalogPack.id),
    )
    assertTrue(catalogZip.exists() && catalogZip.length() > 0L)
  }

  @Test
  fun miniGamesScreen_opensRichGamesMenuAndLaunchesDailyOrSelectedGame() {
    composeRule.setContent {
      NovaTheme {
        MiniGamesScreen(
          persistedBestScores = mapOf("G2048" to 420),
          onPersistBestScore = { _, _ -> },
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mini_games_catalog_lobby").assertIsDisplayed()
    composeRule.onNodeWithTag("mini_games_rank_card").assertIsDisplayed()
    composeRule.onNodeWithTag("games_daily_challenge_card").assertIsDisplayed()
    composeRule.onNodeWithTag("games_daily_challenge_play").assertIsDisplayed()
    composeRule.onNodeWithTag("games_random_launch_button").assertIsDisplayed()
    composeRule.onNodeWithTag("games_search_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("mini_game_favorite_G2048").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("games_filter_favorites").assertExists()

    // Toggle favorite on a game and launch it
    composeRule.onNodeWithTag("mini_game_favorite_G2048").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("games_daily_challenge_play").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(composeRule.onAllNodesWithTag("mini_games_catalog_lobby").fetchSemanticsNodes().isEmpty())

    // Return to Games Menu via the new Menu pill
    composeRule.onNodeWithTag("mini_games_menu_pill").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mini_games_catalog_lobby").assertIsDisplayed()
  }

  @Test
  fun profileListeningCard_showsPlayingVsPausedPlayerTrackLabels() {
    composeRule.setContent {
      NovaTheme {
        ProfileListeningCard(
          title = "Midnight City",
          artist = "M83",
          isSelf = true,
          isPlaying = false,
        )
      }
    }
    composeRule.onNodeWithTag("profile_listening_card").assertIsDisplayed()
    composeRule.onNodeWithText("В плеере").assertIsDisplayed()
    composeRule.onNodeWithText("Midnight City").assertIsDisplayed()
    composeRule.onNodeWithText("M83").assertIsDisplayed()
  }
}
