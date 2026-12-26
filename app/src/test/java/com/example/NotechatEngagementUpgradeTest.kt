package com.example

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.audio.VoicePlayerManager
import com.example.data.model.NovaVideoComment
import com.example.data.model.NovaVideoItem
import com.example.data.model.NovaVideoKind
import com.example.performance.NovaPerfConfig
import com.example.ui.components.GifTextAnimEffect
import com.example.ui.components.GifTextOverlayConfig
import com.example.ui.components.GifTextOverlayRenderer
import com.example.ui.components.GifTextPosition
import com.example.ui.components.StickerGifEncoder
import com.example.ui.components.VideoCommentsSheetContent
import com.example.ui.theme.NovaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotechatEngagementUpgradeTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun voicePlayerSpeedControls_cycleAndFormatFourSteps() {
    assertEquals(listOf(1.0f, 1.25f, 1.5f, 2.0f), VoicePlayerManager.SPEED_OPTIONS)
    assertEquals(1.25f, VoicePlayerManager.nextPlaybackSpeed(1.0f), 0.001f)
    assertEquals(1.5f, VoicePlayerManager.nextPlaybackSpeed(1.25f), 0.001f)
    assertEquals(2.0f, VoicePlayerManager.nextPlaybackSpeed(1.5f), 0.001f)
    assertEquals(1.0f, VoicePlayerManager.nextPlaybackSpeed(2.0f), 0.001f)

    assertEquals("1x", VoicePlayerManager.formatSpeedLabel(1.0f))
    assertEquals("1.25x", VoicePlayerManager.formatSpeedLabel(1.25f))
    assertEquals("1.5x", VoicePlayerManager.formatSpeedLabel(1.5f))
    assertEquals("2x", VoicePlayerManager.formatSpeedLabel(2.0f))
  }

  @Test
  fun gifTextOverlayRenderer_andEncoderProduceValidAnimatedGif() {
    // Typewriter progressively reveals characters
    assertEquals("N", GifTextOverlayRenderer.visibleTextForFrame("Notechat", 0, 8, GifTextAnimEffect.TYPEWRITER))
    assertEquals("Notechat", GifTextOverlayRenderer.visibleTextForFrame("Notechat", 7, 8, GifTextAnimEffect.TYPEWRITER))

    // Rainbow cycles color across frames
    val c0 = GifTextOverlayRenderer.rainbowColorArgb(0, 6)
    val c3 = GifTextOverlayRenderer.rainbowColorArgb(3, 6)
    assertNotEquals(c0, c3)

    val frame1 = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLACK) }
    val frame2 = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.DKGRAY) }
    val frame3 = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }

    val gifBytes = StickerGifEncoder.encodeAnimatedGif(
      frames = listOf(frame1, frame2, frame3),
      frameDelayMs = 120,
      sizePx = 64,
      pingPong = true,
      textOverlay = GifTextOverlayConfig(
        text = "ВАУ!",
        colorArgb = 0xFF00E5FFL,
        position = GifTextPosition.BOTTOM,
        effect = GifTextAnimEffect.BOUNCE,
        scale = 1.1f,
      ),
    )

    val header = String(gifBytes.copyOfRange(0, 6), Charsets.US_ASCII)
    assertEquals("GIF89a", header)
    assertEquals(0x3B.toByte(), gifBytes.last())
    assertTrue("Expected non-trivial GIF bytes", gifBytes.size > 100)
  }

  @Test
  fun videoCommentsSheet_displaysCreatorBadgeAndSendsReply() {
    val video = NovaVideoItem(
      id = "vid_test_1",
      title = "Тестовое видео",
      description = "Описание",
      author = "Канал",
      category = "Все",
      kind = NovaVideoKind.REGULAR,
      mediaUrlOrPath = "https://example.com/v.mp4",
      authorUid = "creator_uid",
    )
    val comments = listOf(
      NovaVideoComment(
        id = "c1",
        videoId = video.id,
        authorUid = "viewer_1",
        authorName = "Алексей",
        authorAvatarEmoji = "😊",
        text = "Отличный ролик!",
        createdAtMs = System.currentTimeMillis() - 120_000L,
      ),
      NovaVideoComment(
        id = "c2",
        videoId = video.id,
        authorUid = "creator_uid",
        authorName = "Автор",
        authorAvatarEmoji = "🎬",
        text = "Спасибо за поддержку!",
        parentCommentId = "c1",
        isCreatorReply = true,
        likedBy = listOf("viewer_1"),
        createdAtMs = System.currentTimeMillis() - 60_000L,
      ),
    )

    var sentText = ""
    var sentParentId = ""
    var likedCommentId = ""

    composeRule.setContent {
      NovaTheme {
        VideoCommentsSheetContent(
          video = video,
          comments = comments,
          currentUserId = "viewer_1",
          isVideoOwner = false,
          onSendComment = { text, parentId ->
            sentText = text
            sentParentId = parentId
          },
          onToggleLike = { cid -> likedCommentId = cid },
          onDeleteComment = {},
          onDismiss = {},
        )
      }
    }

    composeRule.onNodeWithText("Отличный ролик!").assertIsDisplayed()
    composeRule.onNodeWithText("Спасибо за поддержку!").assertIsDisplayed()
    composeRule.onNodeWithText("Автор канала").assertIsDisplayed()

    composeRule.onNodeWithTag("video_comment_like_c1").performClick()
    assertEquals("c1", likedCommentId)

    composeRule.onNodeWithTag("video_comment_reply_c1").performClick()
    composeRule.onNodeWithTag("video_comment_input").performTextInput("Круто!")
    composeRule.onNodeWithTag("video_comment_send_button").performClick()

    assertEquals("Круто!", sentText)
    assertEquals("c1", sentParentId)
  }

  @Test
  fun perfConfig_masterDisableClearsAnimationsAndBlur() {
    val base = NovaPerfConfig(
      enablePulseAnimations = true,
      enableShimmerEffects = true,
      allowInfiniteUiAnimations = true,
      allowBackdropBlur = true,
      imageCrossfadeMs = 120,
    )
    val disabled = base.copy(
      enablePulseAnimations = false,
      enableShimmerEffects = false,
      allowInfiniteUiAnimations = false,
      allowBackdropBlur = false,
      imageCrossfadeMs = 0,
    )
    assertFalse(disabled.enablePulseAnimations)
    assertFalse(disabled.enableShimmerEffects)
    assertFalse(disabled.allowInfiniteUiAnimations)
    assertFalse(disabled.allowBackdropBlur)
    assertEquals(0f, disabled.effectiveBlurDp(18f), 0.001f)
    assertEquals(0, disabled.imageCrossfadeMs)
  }
}
