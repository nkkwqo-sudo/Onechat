package com.example

import android.app.Application
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomStickerItem
import com.example.data.model.CustomStickerPack
import com.example.data.model.PublicStickerPack
import com.example.data.model.UiState
import com.example.ui.components.BuiltInLottieStickers
import com.example.ui.components.ChatLottiePickerSection
import com.example.ui.components.ConsoleStickerPackManagerSection
import com.example.ui.components.MAX_CHAT_LOTTIE_INLINE_BASE64_LENGTH
import com.example.ui.components.SketchStroke
import com.example.ui.components.SketchpadBgMode
import com.example.ui.components.StickerLottieValidator
import com.example.ui.components.StickerMarketTabContent
import com.example.ui.components.StickerSketchpadRenderer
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
@Config(sdk = [34], application = Application::class)
class NotechatLottieChatAndMarketTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun builtInLottieStickers_allValidAndWithinChatPayloadLimit() {
    assertTrue(BuiltInLottieStickers.all.size >= 6)
    BuiltInLottieStickers.all.forEach { preset ->
      val meta = StickerLottieValidator.parseMetadata(preset.rawJson)
      assertNotNull("Preset ${preset.id} must have valid Lottie JSON", meta)
      val item = preset.toCustomStickerItem()
      assertTrue(item.isAnimated)
      assertTrue(StickerLottieValidator.isLottieInlineBase64(item.inlineBase64))
      assertTrue(
        "Preset ${preset.id} exceeds chat inline limit",
        item.inlineBase64.length <= MAX_CHAT_LOTTIE_INLINE_BASE64_LENGTH,
      )
    }
  }

  @Test
  fun publicStickerPack_encodeDecodeRoundTripPreservesLottieAndMetadata() {
    val lottieItem = BuiltInLottieStickers.all.first().toCustomStickerItem()
    val emojiItem = CustomStickerItem(id = "em_1", label = "Огонь", emoji = "🔥")
    val sourcePack = CustomStickerPack(
      id = "pack_src_1",
      title = "Космос Lottie",
      badgeEmoji = "🪐",
      stickers = listOf(lottieItem, emojiItem),
      category = "Анимация",
    )
    val encoded = PublicStickerPack.encodePackJson(sourcePack)
    assertTrue(encoded.toByteArray(Charsets.UTF_8).size <= PublicStickerPack.MAX_PACK_JSON_BYTES)

    val marketPack = PublicStickerPack(
      id = "sp_roundtrip_1",
      title = sourcePack.title,
      badgeEmoji = sourcePack.badgeEmoji,
      category = sourcePack.category,
      tags = listOf("lottie", "космос"),
      authorUid = "uid_alice",
      authorName = "Алиса",
      packJson = encoded,
      stickerCount = 2,
      hasLottie = true,
      hasAnimated = true,
    )

    val decoded = marketPack.decodeCustomPack()
    assertNotNull(decoded)
    assertEquals("market_sp_roundtrip_1", decoded!!.id)
    assertEquals("Космос Lottie", decoded.title)
    assertEquals(2, decoded.stickers.size)
    assertTrue(StickerLottieValidator.isLottieInlineBase64(decoded.stickers[0].inlineBase64))
    assertEquals("🔥", decoded.stickers[1].emoji)
  }

  @Test
  fun chatLottiePickerSection_rendersPresetsAndTriggersSendCallback() {
    var sentItem: CustomStickerItem? = null
    composeRule.setContent {
      NovaTheme {
        ChatLottiePickerSection(
          customStickerPacks = emptyList(),
          favoriteCustomStickers = emptyList(),
          gridHeight = 240.dp,
          onSendLottieSticker = { sentItem = it },
          onSaveLottieToPack = {},
          onOpenStickerManager = {},
        )
      }
    }

    composeRule.onNodeWithTag("chat_lottie_picker_section").assertIsDisplayed()
    composeRule.onNodeWithTag("chat_lottie_preset_lottie_preset_heart")
      .performScrollTo()
      .performClick()

    val item = sentItem
    assertNotNull(item)
    assertEquals("lottie_preset_heart", item!!.id)
    assertTrue(StickerLottieValidator.isLottieInlineBase64(item.inlineBase64))
  }

  @Test
  fun stickerMarketTabContent_filtersByLottieAndTriggersDownloadAndPublish() {
    val lottiePack = PublicStickerPack(
      id = "sp_lottie_1",
      title = "Неон Lottie",
      description = "Векторные иконки",
      badgeEmoji = "✨",
      tags = listOf("lottie", "неон"),
      authorUid = "uid_bob",
      authorName = "Боб",
      packJson = PublicStickerPack.encodePackJson(
        CustomStickerPack(
          id = "p_lottie",
          title = "Неон Lottie",
          stickers = listOf(BuiltInLottieStickers.all.first().toCustomStickerItem()),
        ),
      ),
      stickerCount = 1,
      hasLottie = true,
      hasAnimated = true,
      downloadCount = 12,
    )
    val staticPack = PublicStickerPack(
      id = "sp_static_2",
      title = "Мемы Classic",
      description = "Обычные стикеры",
      badgeEmoji = "😎",
      tags = listOf("мемы"),
      authorUid = "uid_charlie",
      authorName = "Чарли",
      packJson = PublicStickerPack.encodePackJson(
        CustomStickerPack(
          id = "p_static",
          title = "Мемы Classic",
          stickers = listOf(CustomStickerItem(id = "s1", label = "Кек", emoji = "😎")),
        ),
      ),
      stickerCount = 1,
      hasLottie = false,
      hasAnimated = false,
      downloadCount = 3,
    )
    val myPack = CustomStickerPack(
      id = "my_pack_1",
      title = "Авторский пак",
      badgeEmoji = "🎨",
      stickers = listOf(CustomStickerItem(id = "mine1", label = "Привет", emoji = "👋")),
    )

    var downloadedPack: PublicStickerPack? = null
    var publishedTuple: Triple<CustomStickerPack, String, List<String>>? = null

    composeRule.setContent {
      NovaTheme {
        StickerMarketTabContent(
          marketPacksState = UiState.Success(listOf(lottiePack, staticPack)),
          currentUserId = "uid_alice",
          customStickerPacks = listOf(myPack),
          installedPackIds = emptySet(),
          isPublishing = false,
          onDownloadPack = { downloadedPack = it },
          onToggleLikePack = {},
          onPublishPack = { pack, desc, tags ->
            publishedTuple = Triple(pack, desc, tags)
          },
          onDeletePack = {},
        )
      }
    }

    composeRule.onNodeWithTag("market_pack_card_sp_lottie_1").assertIsDisplayed()

    composeRule.onNodeWithTag("market_filter_LOTTIE").performClick()
    composeRule.waitForIdle()
    assertEquals(1, composeRule.onAllNodesWithTag("market_pack_card_sp_lottie_1").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("market_pack_card_sp_static_2").fetchSemanticsNodes().size)

    composeRule.onNodeWithTag("market_download_btn_sp_lottie_1").performScrollTo().performClick()
    assertEquals("sp_lottie_1", downloadedPack?.id)

    composeRule.onNodeWithTag("sticker_market_publish_button").performClick()
    composeRule.onNodeWithTag("market_publish_desc_input").performTextInput("Топовый набор")
    composeRule.onNodeWithTag("market_publish_tags_input").performTextInput("lottie, вайб")
    composeRule.onNodeWithTag("market_publish_confirm_button").performClick()

    val tuple = publishedTuple
    assertNotNull(tuple)
    assertEquals("my_pack_1", tuple!!.first.id)
    assertEquals("Топовый набор", tuple.second)
    assertTrue("lottie" in tuple.third)
    assertTrue("вайб" in tuple.third)
  }

  @Test
  fun stickerSketchpad_rendersHandDrawnStrokesAndOpensInsideStudio() {
    val strokes = listOf(
      SketchStroke(
        normalizedPoints = listOf(Offset(0.15f, 0.25f), Offset(0.5f, 0.55f), Offset(0.85f, 0.25f)),
        colorArgb = Color(0xFF06B6D4).toArgb(),
        normalizedWidth = 0.03f,
        isNeon = true,
      ),
      SketchStroke(
        normalizedPoints = listOf(Offset(0.4f, 0.7f)),
        colorArgb = Color(0xFFEC4899).toArgb(),
        normalizedWidth = 0.04f,
      ),
    )
    val b64 = StickerSketchpadRenderer.encodeStickerPngBase64(strokes, SketchpadBgMode.DARK)
    assertTrue(b64.isNotBlank())
    val decodedBytes = Base64.decode(b64, Base64.DEFAULT)
    val bmp = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
    assertNotNull(bmp)
    assertEquals(512, bmp.width)
    assertEquals(512, bmp.height)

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

    composeRule.onNodeWithTag("console_creator_tab_sketchpad").performScrollTo().assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sticker_sketchpad_panel").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("sketchpad_canvas").assertExists()
  }
}
