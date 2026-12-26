package com.example

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.NovaVideoHubStore
import com.example.data.model.BUILTIN_NOVA_VIDEOS
import com.example.data.model.NovaVideoKind
import com.example.data.model.NovaVideoReaction
import com.example.ui.components.FullScreenVideoPlayerDialog
import com.example.ui.screens.VideosHubScreen
import com.example.ui.theme.NovaTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class NovaVideoHubTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    context.getSharedPreferences("nova_video_hub_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    File(context.filesDir, "user_videos").deleteRecursively()
  }

  @Test
  fun videoHubStorePersistsMutuallyExclusiveReactionsFavoritesAndUserVideos() {
    val store = NovaVideoHubStore(context)
    val initial = store.loadSnapshot()
    val firstBuiltIn = BUILTIN_NOVA_VIDEOS.first()
    assertEquals(BUILTIN_NOVA_VIDEOS.size, initial.videos.size)
    assertEquals(NovaVideoReaction.NONE, initial.reactionFor(firstBuiltIn.id))

    // Like then switch to dislike (mutually exclusive)
    val liked = store.toggleLike(firstBuiltIn.id)
    assertEquals(NovaVideoReaction.LIKE, liked.reactionFor(firstBuiltIn.id))
    assertEquals(firstBuiltIn.baseLikes + 1, liked.displayLikes(firstBuiltIn))
    assertEquals(firstBuiltIn.baseDislikes, liked.displayDislikes(firstBuiltIn))

    val disliked = store.toggleDislike(firstBuiltIn.id)
    assertEquals(NovaVideoReaction.DISLIKE, disliked.reactionFor(firstBuiltIn.id))
    assertEquals(firstBuiltIn.baseLikes, disliked.displayLikes(firstBuiltIn))
    assertEquals(firstBuiltIn.baseDislikes + 1, disliked.displayDislikes(firstBuiltIn))

    // Toggle favorite on and persist across a new store instance
    store.toggleFavorite(firstBuiltIn.id)
    val reloaded = NovaVideoHubStore(context).loadSnapshot()
    assertEquals(NovaVideoReaction.DISLIKE, reloaded.reactionFor(firstBuiltIn.id))
    assertTrue(reloaded.isFavorite(firstBuiltIn.id))

    // Add and delete user-uploaded short video
    val userDir = File(context.filesDir, "user_videos").apply { mkdirs() }
    val mockVideo = File(userDir, "sample_short.mp4").apply { writeText("mp4-bytes") }
    val afterAdd = store.addUserVideo(
      title = "Мой тест-шортс",
      description = "Короткое тестовое видео",
      category = "Мои",
      kind = NovaVideoKind.SHORT,
      localFilePath = mockVideo.absolutePath,
      durationSec = 18,
    )
    val added = afterAdd.videos.first()
    assertEquals("Мой тест-шортс", added.title)
    assertEquals(NovaVideoKind.SHORT, added.kind)
    assertTrue(added.isUserUploaded)

    store.toggleLike(added.id)
    store.toggleFavorite(added.id)
    val afterDelete = store.deleteUserVideo(added.id)
    assertFalse(afterDelete.videos.any { it.id == added.id })
    assertFalse(afterDelete.isFavorite(added.id))
    assertEquals(NovaVideoReaction.NONE, afterDelete.reactionFor(added.id))
    assertFalse(mockVideo.exists())
  }

  @Test
  fun videosHubScreenSupportsSubTabsSearchReactionsFavoritesAndUploadSheet() {
    val firstRegular = BUILTIN_NOVA_VIDEOS.first { it.kind == NovaVideoKind.REGULAR }

    composeRule.setContent {
      NovaTheme {
        VideosHubScreen()
      }
    }

    composeRule.onNodeWithTag("videos_tab_regular").assertIsDisplayed()
    composeRule.onNodeWithTag("videos_tab_shorts").assertIsDisplayed()
    composeRule.onNodeWithTag("videos_tab_favorites").assertIsDisplayed()
    composeRule.onNodeWithTag("video_card_${firstRegular.id}").assertIsDisplayed()

    // Like, dislike, and favorite the first regular video
    composeRule.onNodeWithTag("video_like_${firstRegular.id}").performClick()
    composeRule.onNodeWithTag("video_dislike_${firstRegular.id}").performClick()
    composeRule.onNodeWithTag("video_fav_${firstRegular.id}").performClick()

    // Switch to Favorites and verify it appears
    composeRule.onNodeWithTag("videos_tab_favorites").performClick()
    composeRule.onNodeWithTag("video_card_${firstRegular.id}").assertIsDisplayed()

    // Switch to Shorts vertical pager
    composeRule.onNodeWithTag("videos_tab_shorts").performClick()
    composeRule.onNodeWithTag("shorts_vertical_pager").assertIsDisplayed()

    // Search filters videos
    composeRule.onNodeWithTag("videos_tab_regular").performClick()
    composeRule.onNodeWithTag("videos_search_toggle").performClick()
    composeRule.onNodeWithTag("videos_search_input").performTextInput("Синтел")
    composeRule.onNodeWithText("Синтел: Поиск дракона").assertIsDisplayed()

    // Open Upload modal bottom sheet and switch format to Shorts
    composeRule.onNodeWithTag("videos_upload_button").performClick()
    composeRule.onNodeWithTag("video_upload_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("upload_kind_short").performClick()
    composeRule.onNodeWithTag("upload_video_title_input").performTextInput("Закат на море")
    composeRule.onNodeWithTag("upload_video_save_button").performClick()
    composeRule.onNodeWithText("Сначала выберите видео из галереи.").assertIsDisplayed()
  }

  @Test
  fun upgradedFullScreenVideoPlayerDisplaysAllErgonomicControlsAndCyclesSpeed() {
    val tempVideo = File.createTempFile("player_ui_test", ".mp4", context.cacheDir)
    try {
      var dismissed = false
      composeRule.setContent {
        NovaTheme {
          FullScreenVideoPlayerDialog(
            file = tempVideo,
            title = "Тестовый ролик",
            onDismiss = { dismissed = true },
            onOpenExternal = {},
          )
        }
      }

      composeRule.onNodeWithTag("fullscreen_video_player").assertIsDisplayed()
      composeRule.onNodeWithTag("video_player_close_button").assertIsDisplayed()
      composeRule.onNodeWithTag("video_rewind_button").assertIsDisplayed()
      composeRule.onNodeWithTag("video_play_pause_button").assertIsDisplayed()
      composeRule.onNodeWithTag("video_forward_button").assertIsDisplayed()
      composeRule.onNodeWithTag("video_mute_button").assertIsDisplayed()
      composeRule.onNodeWithTag("video_loop_button").assertIsDisplayed()
      composeRule.onNodeWithTag("video_aspect_button").assertIsDisplayed()
      composeRule.onNodeWithTag("video_speed_button").assertIsDisplayed()

      // Cycle playback speed: 1× -> 1.25× -> 1.5× -> 2× -> 0.75×
      composeRule.onNodeWithText("1×").assertIsDisplayed()
      composeRule.onNodeWithTag("video_speed_button").performClick()
      composeRule.onNodeWithText("1.25×").assertIsDisplayed()
      composeRule.onNodeWithTag("video_speed_button").performClick()
      composeRule.onNodeWithText("1.5×").assertIsDisplayed()
      composeRule.onNodeWithTag("video_speed_button").performClick()
      composeRule.onNodeWithText("2×").assertIsDisplayed()
      composeRule.onNodeWithTag("video_speed_button").performClick()
      composeRule.onNodeWithText("0.75×").assertIsDisplayed()

      // Toggle loop, aspect, mute, and close
      composeRule.onNodeWithTag("video_loop_button").performClick()
      composeRule.onNodeWithTag("video_aspect_button").performClick()
      composeRule.onNodeWithTag("video_mute_button").performClick()
      composeRule.onNodeWithTag("video_player_close_button").performClick()
      assertTrue(dismissed)
    } finally {
      tempVideo.delete()
    }
  }

  @Test
  fun morphingSquaresNavOrbOpensListDismissesAndMorphsToSelectedIcon() {
    val destinations = listOf(
      com.example.ui.components.NavOrbDestination(
        key = "CHATS",
        label = "Чаты",
        selectedIcon = androidx.compose.material.icons.Icons.Filled.ChatBubble,
        unselectedIcon = androidx.compose.material.icons.Icons.Outlined.ChatBubbleOutline,
        accentColor = androidx.compose.ui.graphics.Color(0xFF0EA5E9),
        testTag = "bottom_tab_CHATS",
      ),
      com.example.ui.components.NavOrbDestination(
        key = "VIDEOS",
        label = "Видео",
        selectedIcon = androidx.compose.material.icons.Icons.Filled.VideoLibrary,
        unselectedIcon = androidx.compose.material.icons.Icons.Outlined.VideoLibrary,
        accentColor = androidx.compose.ui.graphics.Color(0xFFEC4899),
        testTag = "bottom_tab_VIDEOS",
      ),
    )

    var selected = "CHATS"
    var expanded = false
    var showIcon = false

    composeRule.setContent {
      NovaTheme {
        val currentSelected = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(selected) }
        val currentExpanded = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(expanded) }
        val currentShowIcon = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(showIcon) }
        com.example.ui.components.MorphingSquaresNavOrbOverlay(
          destinations = destinations,
          selectedKey = currentSelected.value,
          isExpanded = currentExpanded.value,
          showSelectedIconInOrb = currentShowIcon.value,
          onToggleExpanded = {
            currentExpanded.value = !currentExpanded.value
            expanded = currentExpanded.value
          },
          onDismiss = {
            currentExpanded.value = false
            expanded = false
          },
          onSelect = { key ->
            currentSelected.value = key
            selected = key
            currentShowIcon.value = true
            showIcon = true
            currentExpanded.value = false
            expanded = false
          },
        )
      }
    }

    composeRule.onNodeWithTag("nav_orb_button").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("nav_orb_menu").assertIsDisplayed()
    composeRule.onNodeWithTag("nav_orb_scrim").performClick()
    composeRule.onNodeWithTag("nav_orb_menu").assertDoesNotExist()

    composeRule.onNodeWithTag("nav_orb_button").performClick()
    composeRule.onNodeWithTag("bottom_tab_VIDEOS").performClick()
    composeRule.waitForIdle()
    assertEquals("VIDEOS", selected)
    assertTrue(showIcon)
    assertFalse(expanded)
    composeRule.onNodeWithText("Видео").assertIsDisplayed()
  }

  @Test
  fun asyncMediaPlayerCleanupHandlesNullSafely() {
    com.example.ui.components.releaseMediaPlayerAsync(null)
  }

  @Test
  fun videoHubStoreSupportsChannelsSubscriptionsAndPublicRemoteVideos() {
    val store = NovaVideoHubStore(context)
    val remoteChannel = com.example.data.model.NovaVideoChannel(
      id = "ch_community_alex",
      title = "Канал Алекса",
      handle = "@alex_vlog",
      avatarEmoji = "🎥",
      description = "Публичные видео для всех",
      ownerUid = "alex_uid",
      subscriberUids = listOf("alex_uid", "maria_uid"),
      isPublic = true,
    )
    val remoteShort = com.example.data.model.NovaVideoItem(
      id = "pub_short_alex_1",
      title = "Утренний бег",
      description = "Ролик из сообщества",
      author = "Канал Алекса",
      category = "Приключения",
      kind = NovaVideoKind.SHORT,
      mediaUrlOrPath = "https://example.com/short.mp4",
      durationSec = 14,
      authorUid = "alex_uid",
      channelId = "ch_community_alex",
      channelTitle = "Канал Алекса",
      channelHandle = "@alex_vlog",
      channelAvatarEmoji = "🎥",
      isPublicForAll = true,
      likedBy = listOf("maria_uid"),
    )

    val merged = store.loadSnapshot(
      remoteVideos = listOf(remoteShort),
      remoteChannels = listOf(remoteChannel),
      currentUid = "ordinary_user_1",
    )

    // Ordinary user sees community video uploaded by another user & its Channel Author
    assertTrue(merged.videos.any { it.id == "pub_short_alex_1" && !it.isUserUploaded })
    val resolvedChannel = merged.channelFor(remoteShort)
    assertEquals("Канал Алекса", resolvedChannel.title)
    assertEquals("@alex_vlog", resolvedChannel.handle)
    assertEquals(2, merged.displaySubscribers(resolvedChannel))
    assertEquals(1, merged.displayLikes(remoteShort))

    // Subscribe locally and verify persistence
    val subAfter = store.toggleChannelSubscription(
      channelId = "ch_community_alex",
      remoteVideos = listOf(remoteShort),
      remoteChannels = listOf(remoteChannel),
      currentUid = "ordinary_user_1",
    )
    assertTrue(subAfter.isSubscribedToChannel("ch_community_alex"))
    assertEquals(3, subAfter.displaySubscribers(resolvedChannel))
  }

  @Test
  fun videosHubScreenDisplaysChannelAuthorsProfileSheetAndUploadChannelSelector() {
    val remoteChannel = com.example.data.model.NovaVideoChannel(
      id = "ch_alex",
      title = "Алекс Live",
      handle = "@alex_live",
      avatarEmoji = "🎥",
      description = "Канал автора для всех пользователей",
      ownerUid = "alex_uid",
      subscriberUids = listOf("alex_uid"),
      isPublic = true,
    )
    val remoteRegular = com.example.data.model.NovaVideoItem(
      id = "pub_reg_alex",
      title = "Обзор города от Алекса",
      description = "Доступно каждому пользователю",
      author = "Алекс Live",
      category = "Приключения",
      kind = NovaVideoKind.REGULAR,
      mediaUrlOrPath = "https://example.com/city.mp4",
      durationSec = 95,
      authorUid = "alex_uid",
      channelId = "ch_alex",
      channelTitle = "Алекс Live",
      channelHandle = "@alex_live",
      channelAvatarEmoji = "🎥",
      isPublicForAll = true,
    )
    val remoteShort = com.example.data.model.NovaVideoItem(
      id = "pub_short_alex",
      title = "Шорт от Алекса",
      description = "Виден всем в Коротких",
      author = "Алекс Live",
      category = "Приключения",
      kind = NovaVideoKind.SHORT,
      mediaUrlOrPath = "https://example.com/short.mp4",
      durationSec = 15,
      authorUid = "alex_uid",
      channelId = "ch_alex",
      channelTitle = "Алекс Live",
      channelHandle = "@alex_live",
      channelAvatarEmoji = "🎥",
      isPublicForAll = true,
    )

    val subscribedChannelCallbacks = mutableListOf<String>()
    composeRule.setContent {
      NovaTheme {
        VideosHubScreen(
          remotePublicVideos = listOf(remoteRegular, remoteShort),
          remoteVideoChannels = listOf(remoteChannel),
          currentUserId = "ordinary_user_bob",
          onToggleRemoteChannelSubscription = { subscribedChannelCallbacks.add(it) },
        )
      }
    }

    // Channel authors strip and community regular video appear for ordinary user
    composeRule.onNodeWithTag("channel_authors_strip").assertIsDisplayed()
    composeRule.onNodeWithTag("channel_author_card_ch_alex").assertIsDisplayed()
    composeRule.onNodeWithTag("video_card_pub_reg_alex").performScrollTo().assertIsDisplayed()

    // Open Channel Author Profile Sheet and subscribe
    composeRule.onNodeWithTag("channel_author_card_ch_alex").performScrollTo().performClick()
    composeRule.onNodeWithTag("channel_author_profile_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("channel_sheet_subscribe_ch_alex").performClick()
    composeRule.waitUntil(timeoutMillis = 3_000L) {
      "ch_alex" in subscribedChannelCallbacks
    }
    composeRule.onNodeWithTag("channel_sheet_subscribe_ch_alex").assertTextContains("Подписаны", substring = true)
    composeRule.onNodeWithTag("channel_sheet_filter_ch_alex").performClick()

    // Switch to Shorts and verify community Short & Channel Author appear
    composeRule.onNodeWithTag("videos_tab_shorts").performClick()
    composeRule.onNodeWithTag("short_channel_author_pub_short_alex").assertIsDisplayed()

    // Open Upload sheet and verify Channel Author picker & public visibility toggle
    composeRule.onNodeWithTag("videos_upload_button").performClick()
    composeRule.onNodeWithTag("video_upload_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("upload_channel_personal").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("upload_channel_title_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("upload_channel_handle_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("upload_public_for_all_switch").performScrollTo().assertIsDisplayed()
  }
}
