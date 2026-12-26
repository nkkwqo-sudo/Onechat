package com.example

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Base64
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.model.CustomStickerItem
import com.example.data.model.CustomStickerPack
import com.example.data.model.StickerCloudSyncUiState
import com.example.data.model.StickerPackJsonCodec
import com.example.data.model.decodeCustomStickerPacksJsonList
import com.example.data.model.decodePortableFavoriteStickersJson
import com.example.data.model.encodeCustomStickerPacksJson
import com.example.data.model.encodePortableFavoriteStickersJson
import com.example.ui.components.AiStickerStylePreset
import com.example.ui.components.ConsoleStickerPackManagerSection
import com.example.ui.components.GradientOverlayPreset
import com.example.ui.components.NeonBorderPreset
import com.example.ui.components.PhotoFilterPreset
import com.example.ui.components.StickerAiLogicService
import com.example.ui.components.StickerBatchConfig
import com.example.ui.components.StickerBatchProcessor
import com.example.ui.components.StickerGifEncoder
import com.example.ui.components.StickerStudioCloudSyncCard
import com.example.ui.theme.NovaTheme
import kotlinx.coroutines.runBlocking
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
class StickerStudioUpgradesTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun stickerPackJsonCodec_roundTripsExtendedMetadataAndSanitizesUrls() {
    val pack = CustomStickerPack(
      id = "pack_cyber_1",
      title = "Кибер-коты",
      badgeEmoji = "😼",
      category = "Животные",
      createdAtMs = 1_700_000_000_000L,
      stickers = listOf(
        CustomStickerItem(
          id = "stk_1",
          label = "Неон",
          emoji = "⚡",
          startHex = 0xFF06B6D4L,
          endHex = 0xFF8B5CF6L,
          imageUrl = "javascript:alert(1)",
          isAnimated = true,
          neonBorderHex = 0xFFEC4899L,
          filterName = PhotoFilterPreset.NEON.name,
          overlayStartHex = 0xFF06B6D4L,
          overlayEndHex = 0xFF8B5CF6L,
          overlayAlpha = 0.32f,
        ),
        CustomStickerItem(
          id = "stk_2",
          label = "Ок",
          emoji = "👌",
          imageUrl = "https://example.com/ok.png",
        ),
      ),
    )

    val encoded = encodeCustomStickerPacksJson(listOf(pack))
    val decoded = decodeCustomStickerPacksJsonList(encoded)
    assertEquals(1, decoded.size)
    val out = decoded.first()
    assertEquals("pack_cyber_1", out.id)
    assertEquals("Животные", out.category)
    assertEquals(2, out.stickers.size)
    assertEquals("", out.stickers[0].imageUrl)
    assertTrue(out.stickers[0].isAnimated)
    assertEquals(0xFFEC4899L, out.stickers[0].neonBorderHex)
    assertEquals(PhotoFilterPreset.NEON.name, out.stickers[0].filterName)
    assertEquals(0.32f, out.stickers[0].overlayAlpha, 0.01f)
    assertEquals("https://example.com/ok.png", out.stickers[1].imageUrl)

    assertEquals("pack_my_custom-id_1", StickerPackJsonCodec.backupDocIdForPack("my/custom-id 1"))

    val favEncoded = encodePortableFavoriteStickersJson(pack.stickers)
    val favDecoded = decodePortableFavoriteStickersJson(favEncoded)
    assertEquals(2, favDecoded.size)
    assertTrue(favDecoded[0].isAnimated)
    assertEquals(0xFFEC4899L, favDecoded[0].neonBorderHex)
  }

  @Test
  fun batchProcessor_appliesFilterNeonBorderAndOverlayAndPreservesGifFlag() = runBlocking {
    val src = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888).apply {
      eraseColor(Color.rgb(40, 120, 200))
    }
    val config = StickerBatchConfig(
      filter = PhotoFilterPreset.BW,
      neonBorder = NeonBorderPreset.MAGENTA,
      borderWidthPx = 10f,
      gradientOverlay = GradientOverlayPreset.AURORA,
      overlayAlpha = 0.35f,
      roundedCorners = true,
    )
    val processedBmp = StickerBatchProcessor.processBitmap(src, config, targetSizePx = 128)
    assertEquals(128, processedBmp.width)
    assertEquals(128, processedBmp.height)

    val staticItem = CustomStickerItem(
      id = "static_1",
      label = "Тест",
      emoji = "🔥",
      inlineBase64 = StickerBatchProcessor.encodeBitmapToStickerBase64(src),
    )
    val processedStatic = StickerBatchProcessor.processStickerItem(staticItem, config)
    assertTrue(processedStatic.inlineBase64.isNotBlank())
    assertEquals(NeonBorderPreset.MAGENTA.colorArgb, processedStatic.neonBorderHex)
    assertEquals(PhotoFilterPreset.BW.name, processedStatic.filterName)
    assertEquals(GradientOverlayPreset.AURORA.startArgb, processedStatic.overlayStartHex)

    val gifBytes = "GIF89a0000".toByteArray(Charsets.US_ASCII)
    val gifItem = CustomStickerItem(
      id = "gif_1",
      label = "Гифка",
      emoji = "🎞️",
      inlineBase64 = Base64.encodeToString(gifBytes, Base64.NO_WRAP),
      isAnimated = true,
    )
    val processedGif = StickerBatchProcessor.processStickerItem(gifItem, config)
    assertTrue(processedGif.isAnimated)
    assertEquals(gifItem.inlineBase64, processedGif.inlineBase64)
    assertEquals(NeonBorderPreset.MAGENTA.colorArgb, processedGif.neonBorderHex)
  }

  @Test
  fun gifEncoder_buildsPingPongSequenceAndValidGif89aBytes() {
    val seq = StickerGifEncoder.buildSequence(listOf("A", "B", "C"), pingPong = true)
    assertEquals(listOf("A", "B", "C", "B"), seq)

    val seqNoLoop = StickerGifEncoder.buildSequence(listOf("A", "B", "C"), pingPong = false)
    assertEquals(listOf("A", "B", "C"), seqNoLoop)

    val f1 = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }
    val f2 = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.CYAN) }
    val gif = StickerGifEncoder.encodeAnimatedGif(
      frames = listOf(f1, f2),
      frameDelayMs = 150,
      sizePx = 64,
      pingPong = true,
      neonBorder = NeonBorderPreset.CYAN,
    )
    assertTrue(gif.size > 800)
    val header = String(gif.copyOfRange(0, 6), Charsets.US_ASCII)
    assertEquals("GIF89a", header)
    assertEquals(0x3B.toByte(), gif.last())
    assertTrue(StickerBatchProcessor.isGifBytes(gif))
    assertFalse(StickerBatchProcessor.isGifBytes("PNG12345".toByteArray(Charsets.US_ASCII)))
  }

  @Test
  fun aiPromptComposer_includesStyleAndDieCutOutline() {
    val withOutline = StickerAiLogicService.composePrompt(
      userPrompt = "кот в очках",
      style = AiStickerStylePreset.CYBERPUNK,
      whiteStickerOutline = true,
    )
    assertTrue(withOutline.contains("кот в очках"))
    assertTrue(withOutline.contains("cyberpunk"))
    assertTrue(withOutline.contains("white die-cut sticker outline"))
  }

  @Test
  fun cloudSyncCard_triggersToggleBackupAndRestoreCallbacks() {
    var toggled: Boolean? = null
    var backedUp = false
    var restored = false

    composeRule.setContent {
      NovaTheme {
        StickerStudioCloudSyncCard(
          syncState = StickerCloudSyncUiState(
            autoSyncEnabled = false,
            cloudPackCount = 3,
            statusMessage = "Готово",
          ),
          localPackCount = 2,
          onToggleAutoSync = { toggled = it },
          onBackupNow = { backedUp = true },
          onRestoreNow = { restored = true },
        )
      }
    }

    composeRule.onNodeWithTag("sticker_cloud_autosync_switch").performClick()
    composeRule.onNodeWithTag("sticker_cloud_backup_button").performClick()
    composeRule.onNodeWithTag("sticker_cloud_restore_button").performClick()

    assertEquals(true, toggled)
    assertTrue(backedUp)
    assertTrue(restored)
    composeRule.onNodeWithTag("sticker_cloud_status_text").assertIsDisplayed()
  }

  @Test
  fun consoleStudio_switchesBetweenClassicBatchAiAndGifTabs() {
    composeRule.setContent {
      NovaTheme {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
          ConsoleStickerPackManagerSection(
            customStickerPacks = emptyList(),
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

    // Add an emoji sticker -> batch panel should appear
    composeRule.onNodeWithTag("console_sticker_add_emoji_button").performScrollTo().performClick()
    composeRule.onNodeWithTag("sticker_batch_panel").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("sticker_batch_filter_NEON").performScrollTo().performClick()
    composeRule.onNodeWithTag("sticker_batch_border_CYAN").performScrollTo().performClick()
    composeRule.onNodeWithTag("sticker_batch_overlay_AURORA").performScrollTo().performClick()
    composeRule.onNodeWithTag("sticker_batch_apply_selected").assertIsEnabled()

    // Switch to AI sticker generator tab
    composeRule.onNodeWithTag("console_creator_tab_ai").performScrollTo().performClick()
    composeRule.onNodeWithTag("sticker_ai_generator_panel").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("sticker_ai_generate_button").assertIsNotEnabled()
    composeRule.onNodeWithTag("sticker_ai_prompt_input").performTextInput("космический пёс")
    composeRule.onNodeWithTag("sticker_ai_generate_button").assertIsEnabled()

    // Switch to GIF animation creator tab
    composeRule.onNodeWithTag("console_creator_tab_gif").performScrollTo().performClick()
    composeRule.onNodeWithTag("sticker_anim_creator_panel").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("sticker_anim_build_gif_button").assertIsNotEnabled()
    composeRule.onNodeWithTag("sticker_anim_import_draft_button").performScrollTo().performClick()
  }
}
