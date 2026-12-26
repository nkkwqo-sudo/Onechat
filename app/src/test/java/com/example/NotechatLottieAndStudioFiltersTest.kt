package com.example

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CustomStickerItem
import com.example.data.model.CustomStickerPack
import com.example.ui.components.ConsoleStickerPackManagerSection
import com.example.ui.components.StickerLottieValidator
import com.example.ui.components.StickerPackTagStore
import com.example.ui.components.StickerPackZipExporter
import com.example.ui.theme.NovaTheme
import java.io.FileInputStream
import java.util.zip.ZipInputStream
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class NotechatLottieAndStudioFiltersTest {

  @get:Rule
  val composeRule = createComposeRule()

  private val sampleLottieJson = """
    {"v":"5.7.4","fr":30,"ip":0,"op":60,"w":256,"h":256,"nm":"Sparkle","layers":[{"ty":4,"nm":"Star"}]}
  """.trimIndent()

  @Test
  fun lottieValidator_parsesValidLottieAndRejectsNonLottieJson() {
    val meta = StickerLottieValidator.parseMetadata(sampleLottieJson)
    assertNotNull(meta)
    assertEquals("Sparkle", meta!!.name)
    assertEquals(256, meta.widthPx)
    assertEquals(256, meta.heightPx)
    assertEquals(30, meta.fps.toInt())
    assertEquals(2.0f, meta.durationSec, 0.01f)
    assertEquals(1, meta.layersCount)
    assertTrue(StickerLottieValidator.isLottieJsonBytes(sampleLottieJson.toByteArray(Charsets.UTF_8)))

    assertNull(StickerLottieValidator.parseMetadata("""{"hello":"world"}"""))
    assertFalse(StickerLottieValidator.isLottieJsonBytes("""{"v":"5.7.4","layers":[]}""".toByteArray()))

    val item = StickerLottieValidator.buildStickerItem(sampleLottieJson, meta, "Искра")
    assertTrue(item.isAnimated)
    assertTrue(StickerLottieValidator.isLottieInlineBase64(item.inlineBase64))
    assertEquals(sampleLottieJson, StickerLottieValidator.decodeLottieJson(item.inlineBase64))
  }

  @Test
  fun zipExporter_exportsLottieStickerAsJsonWithLottieFormat() = runBlocking {
    val context: Context = ApplicationProvider.getApplicationContext()
    val meta = StickerLottieValidator.parseMetadata(sampleLottieJson)!!
    val lottieSticker = StickerLottieValidator.buildStickerItem(sampleLottieJson, meta, "Искра")
    val pack = CustomStickerPack(
      id = "lottie_zip_pack",
      title = "Lottie Набор",
      badgeEmoji = "✨",
      stickers = listOf(lottieSticker),
    )

    val zip = StickerPackZipExporter.exportCustomPackToZipFile(context, pack, tags = listOf("вектор"))
    assertTrue(zip.exists() && zip.length() > 0L)

    val entries = linkedMapOf<String, ByteArray>()
    ZipInputStream(FileInputStream(zip)).use { zis ->
      while (true) {
        val e = zis.nextEntry ?: break
        entries[e.name] = zis.readBytes()
        zis.closeEntry()
      }
    }

    assertTrue(entries.keys.any { it.endsWith(".json") && it.startsWith("stickers/") })
    val manifest = JSONObject(String(entries["manifest.json"]!!, Charsets.UTF_8))
    val stickerJson = manifest.getJSONArray("stickers").getJSONObject(0)
    assertEquals("LOTTIE", stickerJson.getString("format"))
    assertTrue(stickerJson.getBoolean("isAnimated"))
  }

  @Test
  fun studio_supportsLottieTabAndFiltersPacksByThemeAndCustomTags() {
    val context: Context = ApplicationProvider.getApplicationContext()
    StickerPackTagStore.saveTagsForPack(context, "pack_cats", listOf("коты", "мило"))
    StickerPackTagStore.saveTagsForPack(context, "pack_games", listOf("игры", "неон"))

    val packs = listOf(
      CustomStickerPack(
        id = "pack_cats",
        title = "Пушистики",
        badgeEmoji = "🐱",
        category = "Животные",
        stickers = listOf(CustomStickerItem(id = "c1", label = "Мур", emoji = "🐱")),
      ),
      CustomStickerPack(
        id = "pack_games",
        title = "Геймеры",
        badgeEmoji = "🎮",
        category = "Игры",
        stickers = listOf(CustomStickerItem(id = "g1", label = "GG", emoji = "🎮")),
      ),
    )

    composeRule.setContent {
      NovaTheme {
        androidx.compose.foundation.layout.Column(
          modifier = androidx.compose.ui.Modifier.verticalScroll(
            androidx.compose.foundation.rememberScrollState()
          )
        ) {
          ConsoleStickerPackManagerSection(
            customStickerPacks = packs,
            availableChats = emptyList(),
            isUploadingStickerImage = false,
            onCreateCustomPack = { _, _, _ -> },
            onUploadStickerImageForNewPack = { _, _ -> },
            onAddStickerFromPhotoToPack = { _, _, _ -> },
            onDeleteCustomPack = {},
            onShareStickerPackToChat = { _, _ -> },
            onImportCustomPack = {},
          )
        }
      }
    }

    // Lottie tab works and displays import panel
    composeRule.onNodeWithTag("console_creator_tab_lottie").performScrollTo().assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("studio_lottie_import_panel").assertExists()

    // Custom tag filter isolates matching pack
    composeRule.onNodeWithTag("console_packs_tag_filter_row").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("console_packs_tag_filter_коты").performClick()
    composeRule.waitForIdle()
    assertTrue(composeRule.onAllNodesWithTag("console_pack_card_pack_cats").fetchSemanticsNodes().isNotEmpty())
    assertTrue(composeRule.onAllNodesWithTag("console_pack_card_pack_games").fetchSemanticsNodes().isEmpty())

    // Reset filters brings both back
    composeRule.onNodeWithTag("console_packs_reset_filters_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(composeRule.onAllNodesWithTag("console_pack_card_pack_games").fetchSemanticsNodes().isNotEmpty())
  }
}
