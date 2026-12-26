package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.MusicTrackSource
import com.example.data.model.NovaMusicPlayerState
import com.example.data.model.NovaMusicTrack
import com.example.ui.components.ChatAiReplyService
import com.example.ui.components.ChatToneRewriteBar
import com.example.ui.components.ChatToneRewriteState
import com.example.ui.components.ChatToneRewriteStyle
import com.example.ui.components.CreatePollDialog
import com.example.ui.components.DefaultPollQuickTemplates
import com.example.ui.components.SettingsStorageHelper
import com.example.ui.components.SettingsStorageManagerScreen
import com.example.ui.components.StorageCategoryReport
import com.example.ui.components.StorageCleanScope
import com.example.ui.components.StorageFileEntry
import com.example.ui.components.StorageInspectionReport
import com.example.ui.components.TelegramMusicMiniBar
import com.example.ui.theme.NovaTheme
import java.io.File
import kotlin.io.path.createTempDirectory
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
class NotechatStorageTonePollsTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun storageHelper_inspectsAndSelectivelyClearsAttachmentsStickersAndKeyDbs() {
    assertEquals("512 Б", SettingsStorageHelper.formatBytes(512L))
    assertEquals("2.0 КБ", SettingsStorageHelper.formatBytes(2048L))
    assertEquals("1.5 МБ", SettingsStorageHelper.formatBytes(1_572_864L))

    val root = createTempDirectory("nova_storage_manager_test").toFile()
    try {
      val cacheDir = File(root, "cache").apply { mkdirs() }
      val filesDir = File(root, "files").apply { mkdirs() }
      val dbDir = File(root, "databases").apply { mkdirs() }

      val attachmentFile = File(cacheDir, "media_decrypted/photo_1.jpg").apply {
        parentFile?.mkdirs()
        writeBytes(ByteArray(1500))
      }
      val stickerFile = File(cacheDir, "sticker_gifs/pack_anim.gif").apply {
        parentFile?.mkdirs()
        writeBytes(ByteArray(2200))
      }
      val otherFile = File(cacheDir, "updates/patch.tmp").apply {
        parentFile?.mkdirs()
        writeBytes(ByteArray(400))
      }
      val datastoreKeyFile = File(filesDir, "datastore/nova_settings.preferences_pb").apply {
        parentFile?.mkdirs()
        writeBytes(ByteArray(900))
      }
      val sqliteKeyDb = File(dbDir, "e2ee_keys.db").apply {
        writeBytes(ByteArray(1100))
      }

      val initial = SettingsStorageHelper.inspectDirectories(
        cacheDirs = listOf(cacheDir),
        filesDir = filesDir,
        databasesDir = dbDir,
      )
      assertEquals(1500L, initial.chatAttachments.totalBytes)
      assertEquals(2200L, initial.stickers.totalBytes)
      assertEquals(400L, initial.otherCache.totalBytes)
      assertEquals(2000L, initial.encryptionKeys.totalBytes)
      assertEquals(4100L, initial.safeCleanableBytes)

      val (freedSafe, deletedSafe) = SettingsStorageHelper.clearDirectories(
        cacheDirs = listOf(cacheDir),
        filesDir = filesDir,
        databasesDir = dbDir,
        scope = StorageCleanScope.SAFE_ALL,
      )
      assertEquals(4100L, freedSafe)
      assertEquals(3, deletedSafe)
      assertFalse(attachmentFile.exists())
      assertFalse(stickerFile.exists())
      assertFalse(otherFile.exists())
      assertTrue(datastoreKeyFile.exists())
      assertTrue(sqliteKeyDb.exists())

      val (freedKeys, deletedKeys) = SettingsStorageHelper.clearDirectories(
        cacheDirs = listOf(cacheDir),
        filesDir = filesDir,
        databasesDir = dbDir,
        scope = StorageCleanScope.ENCRYPTION_KEYS,
      )
      assertEquals(2000L, freedKeys)
      assertEquals(2, deletedKeys)
      assertFalse(datastoreKeyFile.exists())
      assertFalse(sqliteKeyDb.exists())
    } finally {
      root.deleteRecursively()
    }
  }

  @Test
  fun storageManagerScreen_inspectsFilesAndConfirmsKeyDbWipe() {
    var clearedScope: StorageCleanScope? = null
    val report = StorageInspectionReport(
      chatAttachments = StorageCategoryReport(
        scope = StorageCleanScope.CHAT_ATTACHMENTS,
        totalBytes = 2048L,
        fileCount = 1,
        sampleFiles = listOf(
          StorageFileEntry("photo.jpg", "cache/media_decrypted/photo.jpg", 2048L, StorageCleanScope.CHAT_ATTACHMENTS, "/tmp/photo.jpg"),
        ),
      ),
      stickers = StorageCategoryReport(
        scope = StorageCleanScope.STICKERS,
        totalBytes = 1024L,
        fileCount = 1,
      ),
      encryptionKeys = StorageCategoryReport(
        scope = StorageCleanScope.ENCRYPTION_KEYS,
        totalBytes = 512L,
        fileCount = 1,
      ),
      otherCache = StorageCategoryReport(
        scope = StorageCleanScope.OTHER_CACHE,
        totalBytes = 256L,
        fileCount = 1,
      ),
    )

    composeRule.setContent {
      NovaTheme {
        SettingsStorageManagerScreen(
          report = report,
          isBusy = false,
          statusMessage = null,
          onBack = {},
          onRefresh = {},
          onClearScope = { clearedScope = it },
        )
      }
    }

    composeRule.onNodeWithTag("settings_storage_manager_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("storage_inspect_CHAT_ATTACHMENTS").performClick()
    composeRule.onNodeWithText("photo.jpg").assertIsDisplayed()

    // Destructive encryption key database wipe requires confirmation dialog
    composeRule.onNode(androidx.compose.ui.test.hasScrollAction())
      .performScrollToNode(androidx.compose.ui.test.hasTestTag("storage_category_card_ENCRYPTION_KEYS"))
    composeRule.onNodeWithTag("storage_clear_ENCRYPTION_KEYS")
      .performScrollTo()
      .performClick()
    composeRule.onNodeWithTag("storage_confirm_clear_keys_button").assertIsDisplayed()
    composeRule.onNodeWithTag("storage_confirm_clear_keys_button").performClick()
    assertEquals(StorageCleanScope.ENCRYPTION_KEYS, clearedScope)
  }

  @Test
  fun telegramMusicMiniBar_rendersTrackAndDispatchesControls() {
    var toggledPlay = false
    var closed = false
    val state = NovaMusicPlayerState(
      activeTrack = NovaMusicTrack(
        id = "t1",
        title = "Midnight Echo",
        artist = "Notechat Artist",
        durationMs = 180_000L,
        source = MusicTrackSource.LOCAL_FILE,
      ),
      isPlaying = true,
      currentPositionMs = 45_000L,
      durationMs = 180_000L,
      playbackSpeed = 1.5f,
    )

    composeRule.setContent {
      NovaTheme {
        TelegramMusicMiniBar(
          playerState = state,
          onExpand = {},
          onTogglePlayPause = { toggledPlay = true },
          onPrevious = {},
          onNext = {},
          onCycleSpeed = {},
          onClose = { closed = true },
        )
      }
    }

    composeRule.onNodeWithTag("telegram_music_mini_bar").assertIsDisplayed()
    composeRule.onNodeWithText("Midnight Echo").assertIsDisplayed()
    composeRule.onNodeWithText("Notechat Artist").assertIsDisplayed()
    composeRule.onNodeWithTag("mini_music_play_pause").performClick()
    composeRule.onNodeWithTag("mini_music_close_button").performClick()
    assertTrue(toggledPlay)
    assertTrue(closed)
  }

  @Test
  fun toneRewriter_buildsPromptAndHandlesChipAndUndoClicks() {
    val prompt = ChatAiReplyService.buildToneRewritePrompt("Ну че ты там, отвечай уже", ChatToneRewriteStyle.POLITE)
    assertTrue(prompt.contains("вежливее"))
    assertTrue(prompt.contains("Ну че ты там, отвечай уже"))

    var pickedStyle: ChatToneRewriteStyle? = null
    var undoClicked = false

    composeRule.setContent {
      NovaTheme {
        ChatToneRewriteBar(
          state = ChatToneRewriteState(
            isVisible = true,
            originalDraft = "Ну че ты там",
          ),
          onSelectStyle = { pickedStyle = it },
          onUndoOriginal = { undoClicked = true },
          onClose = {},
        )
      }
    }

    composeRule.onNodeWithTag("ai_tone_rewrite_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_tone_chip_polite").performClick()
    assertEquals(ChatToneRewriteStyle.POLITE, pickedStyle)

    composeRule.onNodeWithTag("ai_tone_undo_button").performClick()
    assertTrue(undoClicked)
  }

  @Test
  fun createPollDialog_quickTemplatePrefillsQuestionAndOptions() {
    val meetingTemplate = DefaultPollQuickTemplates.first { it.id == "meeting" }
    composeRule.setContent {
      NovaTheme {
        CreatePollDialog(
          onDismiss = {},
          onCreatePoll = { _, _, _, _, _, _ -> },
        )
      }
    }

    composeRule.onNodeWithTag("poll_templates_row").assertIsDisplayed()
    composeRule.onNodeWithTag("poll_template_meeting").performClick()
    composeRule.onNodeWithTag("poll_question_input").assertTextContains(meetingTemplate.question)
    composeRule.onNodeWithTag("poll_option_input_0").assertTextContains(meetingTemplate.options[0])
  }
}
