package com.example

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.biometric.BiometricManager
import androidx.test.core.app.ApplicationProvider
import com.example.audio.NovaMusicPlayerManager
import com.example.audio.NovaWebRtcCallManager
import com.example.audio.VoicePlayerManager
import com.example.data.local.NovaLocalChatHistoryCache
import com.example.data.local.NovaLocalOfflineStore
import com.example.data.local.NovaPreferences
import com.example.data.local.NovaSettingsState
import com.example.data.model.ALL_REACTIONS
import com.example.data.model.AVATAR_PRESETS
import com.example.data.model.AppMode
import com.example.data.model.AppUpdateInfo
import com.example.data.model.AvatarCornerStyle
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.ChatBubbleAccent
import com.example.data.model.ChatBubbleShapeStyle
import com.example.data.model.ChatFilterTab
import com.example.data.model.ChatFolder
import com.example.data.model.ChatFontScale
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.ChatWallpaperPattern
import com.example.data.model.ChatWallpaperResolver
import com.example.data.model.ChatWallpaperTheme
import com.example.data.model.CustomGradientSpec
import com.example.data.model.CustomStickerItem
import com.example.data.model.CustomStickerPack
import com.example.data.model.DecryptedMessage
import com.example.data.model.DirectoryProfile
import com.example.data.model.EMOJI_PICKER_CATEGORIES
import com.example.data.model.MAX_MEDIA_SIZE_BYTES
import com.example.data.model.MAX_VIDEO_DURATION_MS
import com.example.data.model.MessageDeliveryStatus
import com.example.data.model.MessageType
import com.example.data.model.MessengerAccentPalette
import com.example.data.model.NovaCallSession
import com.example.data.model.NovaChatLinks
import com.example.data.model.NovaPollLogic
import com.example.data.model.NovaPollMetadataCodec
import com.example.data.model.NovaStickerPackShareCodec
import com.example.data.model.ParsedJoinTarget
import com.example.data.model.PasswordVerificationAccess
import com.example.data.model.PollMeta
import com.example.data.model.PrivacyAudience
import com.example.data.model.PrivateUserDoc
import com.example.data.model.QUICK_REACTIONS
import com.example.data.model.RemoteStickerItem
import com.example.data.model.ReportDecision
import com.example.data.model.STATUS_BACKGROUNDS
import com.example.data.model.AudioAttachmentHelper
import com.example.data.model.MusicPlaylist
import com.example.data.model.MusicRepeatMode
import com.example.data.model.MusicTrackSource
import com.example.data.model.NovaMusicTrack
import com.example.data.model.ScheduledMessageTask
import com.example.data.model.SharedStickerPackKind
import com.example.data.model.StorageStickerPack
import com.example.data.model.StoryStatusResolver
import com.example.data.model.TypingStatusEntry
import com.example.data.model.TypingStatusFormatter
import com.example.data.model.UserReport
import com.example.data.model.UserStatus
import com.example.data.model.UserStatusStory
import com.example.data.remote.NotechatUpdateManager
import com.example.data.remote.NovaBackgroundSyncWorker
import com.example.data.remote.NovaFirebaseMessagingService
import com.example.data.remote.NovaNotifications
import com.example.data.remote.ScheduledMessageWorker
import com.example.data.model.CloudBackupSummary
import com.example.data.model.NovaSelfDestructFormatter
import com.example.data.model.SelfDestructTimerPreset
import com.example.data.repository.FirebaseStickerPackRepository
import com.example.data.repository.NovaMessengerRepository
import com.example.data.repository.SpeakAiRepository
import com.example.minigames.MemoryMatchLogic
import com.example.minigames.Puzzle15Logic
import com.example.minigames.SnakeMoveDir
import com.example.minigames.SnakeTurnQueue
import com.example.minigames.TttDifficulty
import com.example.minigames.TttSolver
import com.example.performance.NovaMediaThumbCache
import com.example.performance.NovaPerfConfig
import com.example.performance.NovaPerfMode
import com.example.performance.NovaPerformanceOptimizer
import com.example.performance.SocTier
import com.example.security.AppSigningFingerprintHelper
import com.example.security.AppSigningInfo
import com.example.security.BiometricCapability
import com.example.security.E2eeCryptoManager
import com.example.security.NovaBiometricManager
import com.example.security.NovaQrContactCodec
import com.example.ui.components.ChatRoomAnalytics
import com.example.ui.components.ConsoleCommandProcessor
import com.example.ui.components.ConsoleCommandResult
import com.example.ui.components.ConsoleCommandSnapshot
import com.example.ui.components.EmojiAnimationBehavior
import com.example.ui.components.NovaChatQuickActions
import com.example.ui.components.NovaEmojiParser
import com.example.ui.components.NovaGifCatalog
import com.example.ui.components.NovaRichTextParser
import com.example.ui.components.NovaStickerCatalog
import com.example.ui.components.RichTextTokenKind
import com.example.ui.components.extractSharedLinks
import com.example.ui.components.computeMutualSafetyNumber
import com.example.ui.screens.resolveChatDisplayTitle
import com.example.ui.theme.NovaMotion
import com.example.ui.viewmodel.NotechatChatExporter
import com.example.ui.viewmodel.NotechatPdfExporter
import com.example.ui.viewmodel.NovaSearchMatcher
import com.google.firebase.Timestamp
import kotlin.random.Random
import java.io.File
import java.util.Date
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NovaSecurityAndModelsTest {

  @Test
  fun passcodeHashingVerifiesValidPinAndRejectsWrongPin() {
    val salt = E2eeCryptoManager.generateSaltHex()
    val hash = E2eeCryptoManager.hashPasscode("4829", salt)

    assertTrue(E2eeCryptoManager.verifyPasscode("4829", salt, hash))
    assertFalse(E2eeCryptoManager.verifyPasscode("0000", salt, hash))
  }

  @Test
  fun modelsAndStickerCatalogCoverExpectedEnumsAndPacks() {
    assertEquals(UserStatus.DND, UserStatus.fromRaw("DND"))
    assertEquals(UserStatus.ONLINE, UserStatus.fromRaw("UNKNOWN_VALUE"))
    assertEquals(ChatType.CHANNEL, ChatType.fromRaw("CHANNEL"))
    assertTrue(NovaStickerCatalog.all.size >= 20)
    assertTrue(NovaMessengerRepository.computeNovaId("user_123").startsWith("ID-"))
  }

  @Test
  fun globalSearchMatchesByContactNameAndMessageContent() {
    val peer = DirectoryProfile(
      userId = "u_ivan",
      novaId = "ID-4821930",
      displayName = "Иван Соколов",
      bio = "Android-инженер Nova",
    )
    val otherPeer = DirectoryProfile(
      userId = "u_alex",
      novaId = "ID-1122334",
      displayName = "Алексей Петров",
    )
    val directChat = ChatRoom(
      id = "dm_me_u_ivan",
      chatType = ChatType.DIRECT.name,
      title = "Чат с коллегой",
      memberUids = listOf("u_me", "u_ivan"),
      lastMessagePreview = "Привет!",
    )
    val groupChat = ChatRoom(
      id = "grp_1",
      chatType = ChatType.GROUP.name,
      title = "Nova Community",
      memberUids = listOf("u_me", "u_alex"),
      lastMessagePreview = "Релиз завтра",
    )

    val byContactName = NovaSearchMatcher.filterChats(
      chats = listOf(directChat, groupChat),
      directory = listOf(peer, otherPeer),
      currentUserId = "u_me",
      query = "иван",
    )
    assertEquals(listOf("dm_me_u_ivan"), byContactName.map { it.id })

    val matchedContacts = NovaSearchMatcher.filterContacts(
      directory = listOf(peer, otherPeer),
      currentUserId = "u_me",
      query = "4821930",
    )
    assertEquals(listOf("u_ivan"), matchedContacts.map { it.userId })

    val secretMessage = DecryptedMessage(
      raw = ChatMessage(id = "m1", chatId = "grp_1", senderName = "Алексей"),
      text = "Встречаемся в 18:00 для запуска релиза Nova",
    )
    assertTrue(NovaSearchMatcher.matchesMessage(secretMessage, "запуска релиза"))
    assertFalse(NovaSearchMatcher.matchesMessage(secretMessage, "несуществующее"))
  }

  @Test
  fun voiceModelWaveformDownsamplingAndDurationFormattingWork() {
    assertEquals(com.example.data.model.MessageType.VOICE, com.example.data.model.MessageType.fromRaw("VOICE"))

    val downsampled = com.example.audio.VoiceRecorderController.downsampleWaveform(
      samples = List(100) { it },
      targetBars = 20,
    )
    assertEquals(20, downsampled.size)
    assertTrue(downsampled.all { it in 8..100 })
    assertEquals("1:05", com.example.audio.VoicePlayerManager.formatDuration(65_000L))
    assertEquals("0:04", com.example.audio.VoicePlayerManager.formatDuration(4_200L))
  }

  @Test
  fun passwordVerificationAndTwoModesEnforceAccess() {
    assertTrue(PasswordVerificationAccess.verifyPassword("AAjrhcx!78QSnoBots@99X-1"))
    assertFalse(PasswordVerificationAccess.verifyPassword("aajrhcx!78qsnobots@99x-1"))
    assertFalse(PasswordVerificationAccess.verifyPassword(" AAjrhcx!78QSnoBots@99X-1 "))
    assertFalse(PasswordVerificationAccess.verifyPassword(""))
    assertFalse(PasswordVerificationAccess.verifyPassword("wrong-password"))

    assertFalse(PasswordVerificationAccess.canEnterConsole(isPasswordVerified = false))
    assertTrue(PasswordVerificationAccess.canEnterConsole(isPasswordVerified = true))

    assertEquals(
      AppMode.STANDARD,
      PasswordVerificationAccess.resolveEffectiveAppMode(AppMode.EMPLOYEE_CONSOLE, isPasswordVerified = false),
    )
    assertEquals(
      AppMode.EMPLOYEE_CONSOLE,
      PasswordVerificationAccess.resolveEffectiveAppMode(AppMode.EMPLOYEE_CONSOLE, isPasswordVerified = true),
    )
    assertEquals(
      AppMode.STANDARD,
      PasswordVerificationAccess.resolveEffectiveAppMode(AppMode.STANDARD, isPasswordVerified = true),
    )
  }

  @Test
  fun globalSearchMatchesZawqonAliasForZavqonAiBot() {
    val aiRoom = ChatRoom(
      id = "ai_u_me",
      chatType = ChatType.AI.name,
      title = "ZavqonAI",
      memberUids = listOf("u_me"),
    )
    val directChat = ChatRoom(
      id = "dm_1",
      chatType = ChatType.DIRECT.name,
      title = "Алексей",
      memberUids = listOf("u_me", "u_alex"),
    )

    val found = NovaSearchMatcher.filterChats(
      chats = listOf(aiRoom, directChat),
      directory = emptyList(),
      currentUserId = "u_me",
      query = "Zawqon",
    )
    assertEquals(listOf("ai_u_me"), found.map { it.id })
  }

  @Test
  fun mediaMessageTypesAndByteFormattingWork() {
    assertEquals(com.example.data.model.MessageType.IMAGE, com.example.data.model.MessageType.fromRaw("IMAGE"))
    assertEquals(com.example.data.model.MessageType.VIDEO, com.example.data.model.MessageType.fromRaw("VIDEO"))
    assertEquals(com.example.data.model.MessageType.FILE, com.example.data.model.MessageType.fromRaw("FILE"))

    assertEquals("", com.example.ui.components.formatMediaBytes(0L))
    assertEquals("512 Б", com.example.ui.components.formatMediaBytes(512L))
    assertEquals("42 КБ", com.example.ui.components.formatMediaBytes(42L * 1024L))
    assertEquals("2.5 МБ", com.example.ui.components.formatMediaBytes((2.5 * 1024 * 1024).toLong()))
    assertEquals("1.00 ГБ", com.example.ui.components.formatMediaBytes(1024L * 1024L * 1024L))
  }

  @Test
  fun deliveryStatusCustomizationReactionsAndCleanPresetsWork() {
    assertEquals(MessageDeliveryStatus.SENT, MessageDeliveryStatus.fromRaw("SENT"))
    assertEquals(MessageDeliveryStatus.DELIVERED, MessageDeliveryStatus.fromRaw("DELIVERED"))
    assertEquals(MessageDeliveryStatus.READ, MessageDeliveryStatus.fromRaw("READ"))
    assertEquals(MessageDeliveryStatus.DELIVERED, MessageDeliveryStatus.fromRaw("UNKNOWN"))

    assertEquals(ChatWallpaperTheme.MIDNIGHT_AURORA, ChatWallpaperTheme.fromRaw("MIDNIGHT_AURORA"))
    assertEquals(ChatBubbleAccent.EMERALD, ChatBubbleAccent.fromRaw("EMERALD"))
    assertEquals(ChatBubbleShapeStyle.SOFT, ChatBubbleShapeStyle.fromRaw("SOFT"))
    assertEquals(ChatFontScale.LARGE, ChatFontScale.fromRaw("LARGE"))

    assertTrue(QUICK_REACTIONS.size >= 6)
    assertTrue(ALL_REACTIONS.size >= 24)
    assertTrue(ALL_REACTIONS.containsAll(QUICK_REACTIONS))
    assertTrue(AVATAR_PRESETS.none { it.id == "dev_director" })
  }

  @Test
  fun cpuPerformanceProfilesTuneCacheAndVideoSpecsCorrectly() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val eco = NovaPerformanceOptimizer.resolveConfig(context, NovaPerfMode.ECO)
    val balanced = NovaPerformanceOptimizer.resolveConfig(context, NovaPerfMode.BALANCED)
    val turbo = NovaPerformanceOptimizer.resolveConfig(context, NovaPerfMode.TURBO)

    assertFalse(eco.enablePulseAnimations)
    assertEquals(40L, eco.firestoreCacheMb)
    assertEquals(720_000, eco.videoNoteBitrateBps)
    assertEquals(24, eco.videoNoteFrameRate)

    assertTrue(balanced.enablePulseAnimations)
    assertEquals(64L, balanced.firestoreCacheMb)
    assertEquals(950_000, balanced.videoNoteBitrateBps)

    assertTrue(turbo.enablePulseAnimations)
    assertEquals(96L, turbo.firestoreCacheMb)
    assertEquals(1_350_000, turbo.videoNoteBitrateBps)
    assertEquals(NovaPerfMode.ECO, NovaPerfMode.fromRaw("HELIO_ECO"))
    assertEquals(NovaPerfMode.TURBO, NovaPerfMode.fromRaw("HELIO_TURBO"))
    assertEquals(NovaPerfMode.AUTO, NovaPerfMode.fromRaw("UNKNOWN"))
    assertTrue(SocTier.entries.isNotEmpty())
  }

  @Test
  fun presenceLabelsPollsPinsVideoNotesCallsStatusesAndReportsWork() {
    val offlinePeer = DirectoryProfile(
      userId = "u1",
      online = false,
      status = UserStatus.ONLINE.name,
      customStatus = "В дороге",
    )
    assertFalse(offlinePeer.isActivelyOnline())
    assertEquals("Был недавно", offlinePeer.presenceLabelRu())

    val invisiblePeer = DirectoryProfile(
      userId = "u2",
      online = true,
      status = UserStatus.INVISIBLE.name,
    )
    assertFalse(invisiblePeer.isActivelyOnline())
    assertEquals("Невидимка", invisiblePeer.presenceLabelRu())

    val onlinePeer = DirectoryProfile(
      userId = "u3",
      online = true,
      status = UserStatus.ONLINE.name,
    )
    assertTrue(onlinePeer.isActivelyOnline())
    assertEquals("В сети", onlinePeer.presenceLabelRu())

    val pollMsg = ChatMessage(
      id = "p1",
      messageType = MessageType.POLL.name,
      pollQuestion = "Какой день?",
      pollOptions = listOf("Пятница", "Суббота"),
      pollVotes = mapOf(
        "0" to listOf("u1", "u3"),
        "1" to listOf("u2"),
      ),
    )
    assertEquals(3, pollMsg.totalPollVotes())
    assertEquals(2, pollMsg.optionVoteCount(0))
    assertEquals(1, pollMsg.optionVoteCount(1))
    assertTrue(pollMsg.hasUserVotedOption("u1", 0))
    assertFalse(pollMsg.hasUserVotedOption("u1", 1))

    assertEquals(MessageType.VIDEO_NOTE, MessageType.fromRaw("VIDEO_NOTE"))
    assertEquals(MessageType.POLL, MessageType.fromRaw("POLL"))
    assertEquals(ChatFilterTab.DIRECT, ChatFilterTab.entries.first { it == ChatFilterTab.DIRECT })

    val pinnedRoom = ChatRoom(
      id = "room1",
      pinnedMessageId = "m42",
      pinnedMessagePreview = "Важный анонс",
      pinnedSenderName = "Админ",
    )
    assertEquals("m42", pinnedRoom.pinnedMessageId)
    assertEquals("Админ", pinnedRoom.pinnedSenderName)

    val call = NovaCallSession(
      id = "c1",
      callType = CallType.VIDEO.name,
      status = CallStatus.RINGING.name,
    )
    assertEquals(CallType.VIDEO, call.parsedType)
    assertEquals(CallStatus.RINGING, call.parsedStatus)

    val expiredStory = UserStatusStory(id = "s1", expiresAtMillis = System.currentTimeMillis() - 1000L)
    val freshStory = UserStatusStory(id = "s2", expiresAtMillis = System.currentTimeMillis() + 60_000L)
    assertTrue(expiredStory.isExpired())
    assertFalse(freshStory.isExpired())
    assertTrue(STATUS_BACKGROUNDS.size >= 4)

    val pardonedReport = UserReport(
      id = "r1",
      status = "RESOLVED",
      resolutionDecision = ReportDecision.PARDONED.name,
    )
    val warnedReport = UserReport(
      id = "r2",
      status = "RESOLVED",
      resolutionDecision = ReportDecision.WARNED.name,
      resolutionNote = "Предупреждение за спам",
    )
    assertEquals(ReportDecision.PARDONED, pardonedReport.parsedDecision)
    assertEquals("Помилован", pardonedReport.parsedDecision.badgeRu)
    assertEquals(ReportDecision.WARNED, warnedReport.parsedDecision)
    assertEquals("Предупреждение", warnedReport.parsedDecision.badgeRu)
    assertEquals(ReportDecision.NONE, ReportDecision.fromRaw("UNKNOWN"))
  }

  @Test
  fun reactionToggleLogicAddsTogglesOffAndPreservesConcurrentUsers() {
    val added = NovaMessengerRepository.computeToggledReactions(
      current = emptyMap(),
      emoji = "❤️",
      uid = "user_a",
    )
    assertEquals(mapOf("❤️" to listOf("user_a")), added)

    val secondUserAdded = NovaMessengerRepository.computeToggledReactions(
      current = added,
      emoji = "❤️",
      uid = "user_b",
    )
    assertEquals(mapOf("❤️" to listOf("user_a", "user_b")), secondUserAdded)

    val toggledOffByA = NovaMessengerRepository.computeToggledReactions(
      current = secondUserAdded,
      emoji = "❤️",
      uid = "user_a",
    )
    assertEquals(mapOf("❤️" to listOf("user_b")), toggledOffByA)

    val clearedAll = NovaMessengerRepository.computeToggledReactions(
      current = toggledOffByA,
      emoji = "❤️",
      uid = "user_b",
    )
    assertTrue(clearedAll.isEmpty())
  }

  @Test
  fun directChatTitleResolutionPrefersPeerAndFallsBackSafely() {
    val room = ChatRoom(
      id = "dm_u1_u2",
      chatType = ChatType.DIRECT.name,
      title = "Личный чат",
      lastMessageSenderName = "Тимофей",
      memberUids = listOf("u1", "u2"),
    )
    val peerWithDisplay = DirectoryProfile(
      userId = "u2",
      novaId = "ID-2982609",
      displayName = "Тимофей Орлов",
    )
    assertEquals("Тимофей Орлов", resolveChatDisplayTitle(room, peerWithDisplay, "Николай"))

    val peerOnlyId = DirectoryProfile(
      userId = "u2",
      novaId = "ID-2982609",
      displayName = "",
    )
    assertEquals("ID-2982609", resolveChatDisplayTitle(room, peerOnlyId, "Николай"))

    // When peer profile hasn't loaded yet, prefer sender name if it isn't the current user
    assertEquals("Тимофей", resolveChatDisplayTitle(room, null, "Николай"))
    // If last sender name matches current user, fall back to room title
    assertEquals("Личный чат", resolveChatDisplayTitle(room, null, "Тимофей"))

    val group = ChatRoom(
      id = "grp_1",
      chatType = ChatType.GROUP.name,
      title = "Команда Nova",
      lastMessageSenderName = "Кто-то",
    )
    assertEquals("Команда Nova", resolveChatDisplayTitle(group, peerWithDisplay, "Николай"))
  }

  @Test
  fun biometricCapabilityMappingAndSettingsDefaultsWork() {
    assertEquals(BiometricCapability.AVAILABLE, NovaBiometricManager.mapBiometricResult(BiometricManager.BIOMETRIC_SUCCESS))
    assertEquals(BiometricCapability.NONE_ENROLLED, NovaBiometricManager.mapBiometricResult(BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED))
    assertEquals(BiometricCapability.HW_UNAVAILABLE, NovaBiometricManager.mapBiometricResult(BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE))
    assertEquals(BiometricCapability.NO_HARDWARE, NovaBiometricManager.mapBiometricResult(BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE))

    assertTrue(BiometricCapability.AVAILABLE.isAvailable)
    assertFalse(BiometricCapability.NONE_ENROLLED.isAvailable)
    assertFalse(NovaSettingsState().biometricEnabled)

    val context = ApplicationProvider.getApplicationContext<Context>()
    val cap = NovaBiometricManager.checkCapability(context)
    assertTrue(cap in BiometricCapability.entries)

    val ecoPerf = NovaPerfConfig(enablePulseAnimations = false)
    val fullPerf = NovaPerfConfig(enablePulseAnimations = true)
    assertTrue(NovaMotion.ENTER_DURATION_MS in 150..300)
    assertTrue(NovaMotion.EXIT_DURATION_MS < NovaMotion.ENTER_DURATION_MS)
    NovaMotion.lockTransition(ecoPerf)
    NovaMotion.lockTransition(fullPerf)
    NovaMotion.chatPushTransition(true, fullPerf)
    NovaMotion.tabTransition(true, ecoPerf)
  }

  @Test
  fun typingIndicatorGifsDislikeClownAndVideoLimitsWork() {
    val now = 100_000L
    val singleDirect = TypingStatusFormatter.formatTypingLabel(
      entries = listOf(TypingStatusEntry(userId = "u2", displayName = "Иван", typing = true, expiresAtMillis = now + 4_000L)),
      currentUserId = "u1",
      isDirect = true,
      nowMs = now,
    )
    assertEquals("Пользователь печатает...", singleDirect)

    val expired = TypingStatusFormatter.formatTypingLabel(
      entries = listOf(TypingStatusEntry(userId = "u2", displayName = "Иван", typing = true, expiresAtMillis = now - 1_000L)),
      currentUserId = "u1",
      isDirect = true,
      nowMs = now,
    )
    assertNull(expired)

    val two = TypingStatusFormatter.formatTypingLabel(
      entries = listOf(
        TypingStatusEntry(userId = "u2", displayName = "Аня", typing = true, expiresAtMillis = now + 4_000L),
        TypingStatusEntry(userId = "u3", displayName = "Борис", typing = true, expiresAtMillis = now + 4_000L),
      ),
      currentUserId = "u1",
      isDirect = false,
      nowMs = now,
    )
    assertEquals("Аня и Борис печатают...", two)

    assertTrue("👎" in QUICK_REACTIONS)
    assertTrue("🤡" in QUICK_REACTIONS)
    assertTrue("👎" in ALL_REACTIONS)
    assertTrue("🤡" in ALL_REACTIONS)
    assertTrue(NovaStickerCatalog.all.size >= 36)
    assertTrue(NovaStickerCatalog.findById("stk_dislike")?.emoji == "👎")
    assertTrue(NovaStickerCatalog.findById("stk_clown")?.emoji == "🤡")

    assertEquals(90_000L, MAX_VIDEO_DURATION_MS)
    assertEquals(1024L * 1024L * 1024L, MAX_MEDIA_SIZE_BYTES)

    assertTrue(NovaGifCatalog.all.size >= 6)
    val gifBytes = NovaGifCatalog.buildPresetGifBytes(NovaGifCatalog.all.first())
    assertEquals("GIF89a", String(gifBytes.copyOfRange(0, 6), Charsets.US_ASCII))
    assertEquals(0x3B.toByte(), gifBytes.last())
    assertTrue(
      ChatMessage(
        messageType = MessageType.IMAGE.name,
        mediaMimeType = "image/gif",
        mediaFileName = "funny.gif",
      ).isGifMessage,
    )
  }

  @Test
  fun unencryptedDefaultAndLocalRegistrationWithoutGoogleWork() = runBlocking {
    assertFalse(NovaSettingsState().encryptMessagesEnabled)

    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = NovaPreferences(context)
    val reg = prefs.registerLocalAccount("novatester", "pass1234")
    assertTrue(reg.uid.startsWith("local_"))
    assertFalse(reg.googleEmailBound)

    val matched = prefs.verifyIdUserCredentials(reg.novaId, "pass1234")
    assertEquals(reg.uid, matched?.uid)
    assertEquals(reg.uid, prefs.activeLocalUidFlow.first())

    prefs.setEncryptMessagesEnabled(true)
    assertTrue(prefs.settingsFlow.first().encryptMessagesEnabled)
    prefs.setEncryptMessagesEnabled(false)
    assertFalse(prefs.settingsFlow.first().encryptMessagesEnabled)

    val migrated = prefs.migrateLocalAccountToFirebaseUid(
      localUid = reg.uid,
      firebaseUid = "fb_uid_999",
      googleEmail = "tester@gmail.com",
      fallbackDisplayName = "Tester",
    )
    assertEquals("fb_uid_999", migrated?.uid)
    assertTrue(migrated?.googleEmailBound == true)
    assertNull(prefs.activeLocalUidFlow.first())
  }

  @Test
  fun multiAccountSwitchingIsolatesKeysAndResetsPrivilegeState() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = NovaPreferences(context)

    val acc1 = prefs.registerLocalAccount("alexey", "pass1111")
    val key1 = prefs.settingsFlow.first().ecPublicKey
    assertTrue(key1.isNotBlank())

    // Escalate privilege mode in account 1
    prefs.setPasswordVerified(true)
    prefs.setAppMode(AppMode.EMPLOYEE_CONSOLE)
    assertTrue(prefs.settingsFlow.first().passwordVerified)
    assertEquals(AppMode.EMPLOYEE_CONSOLE, prefs.settingsFlow.first().appMode)

    // Register second account with overlapping login but different password
    val acc2 = prefs.registerLocalAccount("alexey", "pass2222")
    val key2 = prefs.settingsFlow.first().ecPublicKey
    assertTrue(key2.isNotBlank())
    assertFalse("Second account must get its own EC keypair", key1 == key2)

    // Switching accounts resets console/passwordVerified privilege state
    assertFalse(prefs.settingsFlow.first().passwordVerified)
    assertEquals(AppMode.STANDARD, prefs.settingsFlow.first().appMode)

    // Credential verification distinguishes overlapping logins by password
    assertEquals(acc1.uid, prefs.verifyIdUserCredentials("alexey", "pass1111")?.uid)
    assertEquals(acc2.uid, prefs.verifyIdUserCredentials("alexey", "pass2222")?.uid)
    assertTrue(prefs.verifyPasswordForAccount(acc1.uid, "pass1111"))
    assertFalse(prefs.verifyPasswordForAccount(acc1.uid, "pass2222"))

    // Switch back to account 1 and verify its EC keypair is restored cleanly
    prefs.activateLocalAccount(acc1.uid)
    assertEquals(acc1.uid, prefs.activeLocalUidFlow.first())
    assertEquals(key1, prefs.settingsFlow.first().ecPublicKey)

    // Explicit Google link flag & endActiveAccountSession
    prefs.setPendingGoogleLinkLocalUid(acc1.uid)
    val bootBeforeSignOut = prefs.authBootstrapFlow.first()
    assertTrue(bootBeforeSignOut.loaded)
    assertEquals(acc1.uid, bootBeforeSignOut.pendingGoogleLinkLocalUid)
    assertTrue(bootBeforeSignOut.deviceAccounts.any { it.uid == acc1.uid })
    assertTrue(bootBeforeSignOut.deviceAccounts.any { it.uid == acc2.uid })

    prefs.endActiveAccountSession()
    val bootAfterSignOut = prefs.authBootstrapFlow.first()
    assertNull(bootAfterSignOut.activeLocalUid)
    assertNull(bootAfterSignOut.pendingGoogleLinkLocalUid)
    assertEquals("", prefs.settingsFlow.first().ecPublicKey)
    assertTrue(bootAfterSignOut.deviceAccounts.size >= 2)
  }

  @Test
  fun deliveryStatusTimestampsAndPollLogicWorkAccurately() {
    val sentOnly = ChatMessage(
      id = "m_sent",
      senderId = "u_me",
      deliveryStatus = MessageDeliveryStatus.SENT.name,
    )
    assertEquals(MessageDeliveryStatus.SENT, sentOnly.resolveDeliveryStatus("u_me", isPendingWrite = false))

    val deliveredWithTs = sentOnly.copy(deliveredAt = Timestamp.now())
    assertEquals(MessageDeliveryStatus.DELIVERED, deliveredWithTs.resolveDeliveryStatus("u_me", isPendingWrite = false))

    val pendingOverrides = deliveredWithTs.copy(readAt = Timestamp.now())
    assertEquals(MessageDeliveryStatus.SENT, pendingOverrides.resolveDeliveryStatus("u_me", isPendingWrite = true))

    val readViaReadBy = sentOnly.copy(readBy = listOf("u_peer"))
    assertEquals(MessageDeliveryStatus.READ, readViaReadBy.resolveDeliveryStatus("u_me", isPendingWrite = false))

    val readViaTimestamp = sentOnly.copy(readAt = Timestamp.now())
    assertEquals(MessageDeliveryStatus.READ, readViaTimestamp.resolveDeliveryStatus("u_me", isPendingWrite = false))

    // Single-choice poll voting switches vote and toggles off cleanly
    val v1 = NovaPollLogic.computeUpdatedPollVotes(emptyMap(), 0, "u1", allowMultiple = false, optionCount = 3)
    assertEquals(listOf("u1"), v1["0"])
    val v2 = NovaPollLogic.computeUpdatedPollVotes(v1, 1, "u1", allowMultiple = false, optionCount = 3)
    assertNull(v2["0"])
    assertEquals(listOf("u1"), v2["1"])
    val v3 = NovaPollLogic.computeUpdatedPollVotes(v2, 1, "u1", allowMultiple = false, optionCount = 3)
    assertTrue(v3.isEmpty())

    // Multi-choice poll voting keeps both options
    val m1 = NovaPollLogic.computeUpdatedPollVotes(emptyMap(), 0, "u1", allowMultiple = true, optionCount = 3)
    val m2 = NovaPollLogic.computeUpdatedPollVotes(m1, 2, "u1", allowMultiple = true, optionCount = 3)
    assertEquals(listOf("u1"), m2["0"])
    assertEquals(listOf("u1"), m2["2"])

    // Local offline store poll voting persists & toggles
    val context = ApplicationProvider.getApplicationContext<Context>()
    val uid = "local_poll_tester"
    NovaLocalOfflineStore.clearAccountData(context, uid)
    val savedPoll = NovaLocalOfflineStore.addMessage(
      context,
      uid,
      ChatMessage(
        id = "poll_local_1",
        chatId = "saved_$uid",
        senderId = uid,
        messageType = MessageType.POLL.name,
        pollQuestion = "Выбор напитка",
        pollOptions = listOf("Чай", "Кофе"),
        pollMultipleChoice = false,
      ),
    )
    NovaLocalOfflineStore.votePoll(context, uid, savedPoll.id, 1)
    val afterVote = NovaLocalOfflineStore.loadMessages(context, uid).first { it.id == savedPoll.id }
    assertTrue(afterVote.hasUserVotedOption(uid, 1))
    assertEquals(1, afterVote.totalPollVotes())

    // Search matcher covers poll question, poll options, and media filename
    val decryptedPoll = DecryptedMessage(raw = afterVote, text = afterVote.pollQuestion)
    assertTrue(NovaSearchMatcher.matchesMessage(decryptedPoll, "кофе"))
    assertTrue(NovaSearchMatcher.matchesMessage(decryptedPoll, "напитка"))
    assertFalse(NovaSearchMatcher.matchesMessage(decryptedPoll, "сок"))
  }

  @Test
  fun telegramReplyEditForwardAndThumbCacheWorkCorrectly() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val uid = "local_tg_tester"
    NovaLocalOfflineStore.clearAccountData(context, uid)

    val added = NovaLocalOfflineStore.addMessage(
      context = context,
      uid = uid,
      message = ChatMessage(
        id = "tg_msg_1",
        chatId = "saved_$uid",
        senderId = uid,
        senderName = "Я",
        messageType = MessageType.TEXT.name,
        ciphertext = "Исходный текст",
        encrypted = false,
        replyToMessageId = "tg_orig_0",
        replyToSenderName = "Алиса",
        replyToPreview = "Начальная реплика",
        forwardedFromName = "Канал Nova",
        edited = false,
      ),
    )
    assertFalse(added.edited)
    assertEquals("tg_orig_0", added.replyToMessageId)
    assertEquals("Алиса", added.replyToSenderName)
    assertEquals("Канал Nova", added.forwardedFromName)

    NovaLocalOfflineStore.editMessage(
      context = context,
      uid = uid,
      messageId = added.id,
      newCiphertext = "Обновлённый текст",
      newIv = "",
      encrypted = false,
    )
    val reloaded = NovaLocalOfflineStore.loadMessages(context, uid).first { it.id == added.id }
    assertTrue(reloaded.edited)
    assertEquals("Обновлённый текст", reloaded.ciphertext)
    assertEquals("tg_orig_0", reloaded.replyToMessageId)
    assertEquals("Канал Nova", reloaded.forwardedFromName)

    // NovaMediaThumbCache respects low-RAM sizing, RGB_565 preference, and trim/clear eviction
    NovaMediaThumbCache.clear()
    NovaMediaThumbCache.configure(memoryClassMb = 128, isLowRam = true, preferRgb565 = true)
    assertTrue(NovaMediaThumbCache.preferRgb565Thumbs)

    val f1 = File(context.cacheDir, "thumb_unit_1.mp4").apply { writeBytes(byteArrayOf(1, 2, 3)) }
    val f2 = File(context.cacheDir, "thumb_unit_2.mp4").apply { writeBytes(byteArrayOf(4, 5, 6)) }
    val bmp1 = Bitmap.createBitmap(16, 16, Bitmap.Config.RGB_565)
    val bmp2 = Bitmap.createBitmap(16, 16, Bitmap.Config.RGB_565)
    NovaMediaThumbCache.put(f1, bmp1)
    NovaMediaThumbCache.put(f2, bmp2)
    assertNotNull(NovaMediaThumbCache.get(f1))
    assertNotNull(NovaMediaThumbCache.get(f2))

    NovaMediaThumbCache.trimToHalf()
    assertNull(NovaMediaThumbCache.get(f1))
    assertNotNull(NovaMediaThumbCache.get(f2))

    NovaMediaThumbCache.clear()
    assertNull(NovaMediaThumbCache.get(f2))
    f1.delete()
    f2.delete()
  }

  @Test
  fun channelGroupLinksExpandedMediaReactionArrayAndWebRtcSafetyWork() {
    // 1. Links & Usernames validation and parsing for public/private channels and groups
    assertEquals("nova_news", NovaChatLinks.normalizeUsername("https://nova.me/@Nova_News"))
    assertTrue(NovaChatLinks.isValidUsername("nova_news_2026", allowEmpty = false))
    assertFalse(NovaChatLinks.isValidUsername("ab", allowEmpty = false))
    assertTrue(NovaChatLinks.isValidUsername("", allowEmpty = true))

    val parsedInvite = NovaChatLinks.parseJoinTarget("https://nova.me/+AbCdEf9988")
    assertTrue(parsedInvite is ParsedJoinTarget.InviteCode)
    assertEquals("AbCdEf9988", (parsedInvite as ParsedJoinTarget.InviteCode).code)

    val parsedUserLink = NovaChatLinks.parseJoinTarget("https://nova.me/tech_channel")
    assertTrue(parsedUserLink is ParsedJoinTarget.Username)
    assertEquals("tech_channel", (parsedUserLink as ParsedJoinTarget.Username).username)

    val parsedDeepInvite = NovaChatLinks.parseJoinTarget("novachat://join/+JoinCode77")
    assertTrue(parsedDeepInvite is ParsedJoinTarget.InviteCode)
    assertEquals("JoinCode77", (parsedDeepInvite as ParsedJoinTarget.InviteCode).code)

    val publicChannel = ChatRoom(
      id = "ch1",
      chatType = ChatType.CHANNEL.name,
      publicRoom = true,
      username = "nova_official",
      inviteCode = "PrivateInv123",
    )
    assertEquals("@nova_official", publicChannel.displayUsername)
    assertEquals("https://notechat.me/nova_official", publicChannel.primaryShareLink)

    val privateChannel = publicChannel.copy(publicRoom = false)
    assertEquals("https://notechat.me/+PrivateInv123", privateChannel.primaryShareLink)

    // 2. Expanded GIFs (18+), Stickers (60+), and Emojis (72+)
    assertTrue(NovaGifCatalog.all.size >= 18)
    assertTrue(NovaStickerCatalog.all.size >= 60)
    assertTrue(EMOJI_PICKER_CATEGORIES.sumOf { it.emojis.size } >= 72)
    NovaGifCatalog.all.takeLast(3).forEach { preset ->
      val bytes = NovaGifCatalog.buildPresetGifBytes(preset)
      assertEquals("GIF89a", String(bytes.copyOfRange(0, 6), Charsets.US_ASCII))
      assertEquals(0x3B.toByte(), bytes.last())
    }

    // 3. Reaction array persisted in local store alongside reactions map
    val context = ApplicationProvider.getApplicationContext<Context>()
    val uid = "local_react_tester"
    NovaLocalOfflineStore.clearAccountData(context, uid)
    val msg = NovaLocalOfflineStore.addMessage(
      context,
      uid,
      ChatMessage(id = "react_1", chatId = "saved_$uid", senderId = uid, ciphertext = "Test", encrypted = false),
    )
    NovaLocalOfflineStore.toggleReaction(context, uid, msg.id, "🔥")
    NovaLocalOfflineStore.toggleReaction(context, uid, msg.id, "🚀")
    val afterReact = NovaLocalOfflineStore.loadMessages(context, uid).first { it.id == msg.id }
    assertEquals(listOf("🔥", "🚀"), afterReact.reactionEmojis)
    NovaLocalOfflineStore.toggleReaction(context, uid, msg.id, "🔥")
    val afterRemove = NovaLocalOfflineStore.loadMessages(context, uid).first { it.id == msg.id }
    assertEquals(listOf("🚀"), afterRemove.reactionEmojis)

    // 4. Audio-only WebRTC Call Manager & Call Notification channel execute safely in Robolectric JVM
    val webRtcMgr = NovaWebRtcCallManager(context)
    webRtcMgr.startCallerSession("call_test_1", false, {}, { _, _, _ -> })
    webRtcMgr.setMicEnabled(false)
    webRtcMgr.dispose()

    NovaNotifications.ensureCallChannel(context)
    NovaNotifications.cancelCallNotification(context, "call_test_1")

    // 5. PrivateUserDoc.archived default & local archive preference persistence
    val unarchivedPref = PrivateUserDoc(chatId = "dm_1")
    assertFalse(unarchivedPref.archived)
    assertTrue(unarchivedPref.copy(archived = true).archived)

    val archivePrefs = NovaPreferences(context)
    runBlocking {
      archivePrefs.setChatArchivedLocal(uid, "dm_1", true)
      assertTrue("dm_1" in archivePrefs.archivedChatIdsFlow(uid).first())
      archivePrefs.setChatArchivedLocal(uid, "dm_1", false)
      assertFalse("dm_1" in archivePrefs.archivedChatIdsFlow(uid).first())
    }
  }

  @Test
  fun expandedSettingsAndProfilePersistenceWork() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = NovaPreferences(context)
    prefs.registerLocalAccount("extuser", "pass1234")

    prefs.setLockTimeoutSeconds(120)
    prefs.setVibrateEnabled(false)
    prefs.setHideNotificationPreview(true)
    prefs.setMessageFontScale(1.15f)
    prefs.setSendByEnter(true)
    prefs.setReadReceiptsEnabled(false)
    prefs.setTypingIndicatorsEnabled(false)
    prefs.setAllowIncomingCalls(false)
    prefs.setAutoCacheMedia(false)

    val st = prefs.settingsFlow.first()
    assertEquals(120, st.lockTimeoutSeconds)
    assertFalse(st.vibrateEnabled)
    assertTrue(st.hideNotificationPreview)
    assertEquals(1.15f, st.messageFontScale, 0.01f)
    assertTrue(st.sendByEnter)
    assertFalse(st.readReceiptsEnabled)
    assertFalse(st.typingIndicatorsEnabled)
    assertFalse(st.allowIncomingCalls)
    assertFalse(st.autoCacheMedia)

    val localUid = "local_ext_tester"
    NovaLocalOfflineStore.clearAccountData(context, localUid)
    NovaLocalOfflineStore.getOrCreateProfile(context, localUid, "Тест", "ID-EXT", "pk")
    NovaLocalOfflineStore.updateProfile(
      context = context,
      uid = localUid,
      username = "nova_hero",
      bannerPreset = "sunset_amber",
      discoverable = false,
    )
    val loadedProfile = NovaLocalOfflineStore.readExistingProfileIfAny(context, localUid)
    assertNotNull(loadedProfile)
    assertEquals("nova_hero", loadedProfile?.username)
    assertEquals("sunset_amber", loadedProfile?.bannerPreset)
    assertFalse(loadedProfile?.discoverable ?: true)
  }

  @Test
  fun pinnedChatsPrivacyAudienceUsernameSanitizationAndCustomStickersWork() = runBlocking {
    // 1. Unified 3-32 char lowercase @username validation & sanitization
    assertEquals("abc_12", NovaChatLinks.sanitizeUsernameInput("  @Abc_12!#  "))
    assertTrue(NovaChatLinks.isValidUsername("abc", allowEmpty = false))
    assertFalse(NovaChatLinks.isValidUsername("ab", allowEmpty = false))

    // 2. PrivacyAudience visibility & group invite enforcement
    val targetHidden = DirectoryProfile(
      userId = "u_target",
      online = true,
      lastSeenVisibility = PrivacyAudience.NOBODY.name,
      groupInvitePolicy = PrivacyAudience.NOBODY.name,
    )
    assertFalse(targetHidden.isLastSeenVisibleTo("u_viewer", isViewerContact = true, viewerSharesLastSeen = true))
    assertFalse(targetHidden.isOnlineVisibleTo("u_viewer", isViewerContact = true, viewerSharesLastSeen = true))
    assertEquals("Был(а) недавно", targetHidden.presenceLabelForViewer("u_viewer", isViewerContact = true, viewerSharesLastSeen = true))
    assertFalse(targetHidden.canBeAddedToGroupBy(isInviterContact = true))

    val targetContactsOnly = DirectoryProfile(
      userId = "u_contacts",
      online = true,
      lastSeenVisibility = PrivacyAudience.CONTACTS.name,
      groupInvitePolicy = PrivacyAudience.CONTACTS.name,
    )
    assertTrue(targetContactsOnly.isOnlineVisibleTo("u_viewer", isViewerContact = true, viewerSharesLastSeen = true))
    assertFalse(targetContactsOnly.isOnlineVisibleTo("u_viewer", isViewerContact = false, viewerSharesLastSeen = true))
    assertFalse(targetContactsOnly.isOnlineVisibleTo("u_viewer", isViewerContact = true, viewerSharesLastSeen = false))
    assertTrue(targetContactsOnly.canBeAddedToGroupBy(isInviterContact = true))
    assertFalse(targetContactsOnly.canBeAddedToGroupBy(isInviterContact = false))

    // 3. Pinned chats, Privacy settings & Custom Sticker Packs in DataStore
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = NovaPreferences(context)
    val uid = "local_pin_sticker_tester"

    prefs.togglePinnedChat(uid, "chat_a")
    prefs.togglePinnedChat(uid, "chat_b")
    assertEquals(listOf("chat_b", "chat_a"), prefs.pinnedChatIdsFlow(uid).first())
    prefs.togglePinnedChat(uid, "chat_b")
    assertEquals(listOf("chat_a"), prefs.pinnedChatIdsFlow(uid).first())

    prefs.setLastSeenVisibility(PrivacyAudience.CONTACTS)
    prefs.setGroupInvitePolicy(PrivacyAudience.NOBODY)
    val privSettings = prefs.settingsFlow.first()
    assertEquals(PrivacyAudience.CONTACTS, privSettings.lastSeenVisibility)
    assertEquals(PrivacyAudience.NOBODY, privSettings.groupInvitePolicy)

    prefs.setStickerPackInstalled(uid, "LOVE_SPARK", true)
    assertTrue("LOVE_SPARK" in prefs.installedStickerPackIdsFlow(uid).first())

    val customPack = CustomStickerPack(
      id = "cpack_1",
      title = "Команда",
      badgeEmoji = "🚀",
      stickers = listOf(CustomStickerItem(id = "cs_1", emoji = "🚀", label = "Старт")),
    )
    prefs.saveCustomStickerPack(uid, customPack)
    assertEquals(1, prefs.customStickerPacksFlow(uid).first().size)
    prefs.addStickerToCustomPack(uid, "cpack_1", CustomStickerItem(id = "cs_2", emoji = "🔥", label = "Топ"))
    assertEquals(2, prefs.customStickerPacksFlow(uid).first().first().stickers.size)

    val tokenId = NovaStickerCatalog.encodeCustomEmojiToken("🚀", 0xFF06B6D4L, 0xFF2563EBL)
    val decoded = NovaStickerCatalog.decodeCustomEmojiToken(tokenId, "Старт")
    assertEquals("🚀", decoded?.emoji)

    prefs.deleteCustomStickerPack(uid, "cpack_1")
    assertTrue(prefs.customStickerPacksFlow(uid).first().isEmpty())
  }

  @Test
  fun chatFoldersBiometricLockExportScheduleAndNotechatLinksWork() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = NovaPreferences(context)
    val uid = "notechat_features_tester"

    // 1. Notechat primary + legacy link parsing
    assertEquals("work_team", NovaChatLinks.normalizeUsername("https://notechat.me/@Work_Team"))
    val noteInvite = NovaChatLinks.parseJoinTarget("notechat://join/+TeamInvite99")
    assertTrue(noteInvite is ParsedJoinTarget.InviteCode)
    assertEquals("TeamInvite99", (noteInvite as ParsedJoinTarget.InviteCode).code)
    val noteHandle = NovaChatLinks.parseJoinTarget("https://notechat.me/design_hub")
    assertTrue(noteHandle is ParsedJoinTarget.Username)
    assertEquals("design_hub", (noteHandle as ParsedJoinTarget.Username).username)

    // 2. Chat folder matching & DataStore CRUD
    val workRoom = ChatRoom(id = "room_work", chatType = ChatType.GROUP.name, title = "Работа")
    val personalRoom = ChatRoom(id = "room_personal", chatType = ChatType.DIRECT.name, title = "Алиса")
    val channelRoom = ChatRoom(id = "room_news", chatType = ChatType.CHANNEL.name, title = "Новости")
    val folder = ChatFolder(
      id = "fld_work",
      name = "Работа",
      emoji = "💼",
      chatIds = setOf("room_work"),
      includedTypes = setOf(ChatType.CHANNEL),
    )
    assertTrue(folder.matches(workRoom))
    assertTrue(folder.matches(channelRoom))
    assertFalse(folder.matches(personalRoom))

    prefs.saveChatFolder(uid, folder)
    assertEquals(1, prefs.chatFoldersFlow(uid).first().size)
    assertTrue(prefs.toggleChatInFolder(uid, "fld_work", "room_personal"))
    assertTrue("room_personal" in prefs.chatFoldersFlow(uid).first().first().chatIds)
    assertFalse(prefs.toggleChatInFolder(uid, "fld_work", "room_personal"))
    prefs.deleteChatFolder(uid, "fld_work")
    assertTrue(prefs.chatFoldersFlow(uid).first().isEmpty())

    // 3. Per-chat biometric lock persistence
    prefs.setChatBiometricLocked(uid, "room_work", true)
    assertTrue("room_work" in prefs.lockedChatIdsFlow(uid).first())
    prefs.setChatBiometricLocked(uid, "room_work", false)
    assertFalse("room_work" in prefs.lockedChatIdsFlow(uid).first())

    // 4. Chat history export in TXT & JSON formats
    val exportRoom = ChatRoom(id = "exp_1", chatType = ChatType.GROUP.name, title = "Проект Notechat")
    val exportMessages = listOf(
      DecryptedMessage(
        raw = ChatMessage(
          id = "m1",
          chatId = "exp_1",
          senderId = uid,
          senderName = "Анна",
          messageType = MessageType.TEXT.name,
          edited = true,
          createdAt = Timestamp(Date(1_700_000_000_000L)),
        ),
        text = "Привет, команда!",
      ),
      DecryptedMessage(
        raw = ChatMessage(
          id = "m2",
          chatId = "exp_1",
          senderId = "u2",
          senderName = "Макс",
          messageType = MessageType.POLL.name,
          pollQuestion = "Релиз завтра?",
          pollOptions = listOf("Да", "Позже"),
          createdAt = Timestamp(Date(1_700_000_060_000L)),
        ),
        text = "Релиз завтра?",
      ),
    )
    val txtExport = NotechatChatExporter.export(exportRoom, exportMessages, asJson = false)
    assertTrue(txtExport.contains("Notechat — Экспорт истории чата"))
    assertTrue(txtExport.contains("Анна"))
    assertTrue(txtExport.contains("Привет, команда!"))
    assertTrue(txtExport.contains("(ред.)"))
    assertTrue(txtExport.contains("[Опрос] Релиз завтра?"))

    val jsonExport = NotechatChatExporter.export(exportRoom, exportMessages, asJson = true)
    val parsedJson = JSONObject(jsonExport)
    assertEquals("Notechat", parsedJson.getString("app"))
    assertEquals("exp_1", parsedJson.getString("chatId"))
    assertEquals(2, parsedJson.getInt("messageCount"))
    assertEquals("Привет, команда!", parsedJson.getJSONArray("messages").getJSONObject(0).getString("text"))

    // 5. Scheduled messages persistence & WorkManager naming
    val task1 = ScheduledMessageTask(
      id = "sch_test_1",
      uid = uid,
      chatId = "exp_1",
      chatTitle = "Проект Notechat",
      publicRoom = false,
      text = "Напоминание о созвоне",
      scheduledAtMillis = System.currentTimeMillis() + 60_000L,
      encrypt = true,
    )
    prefs.upsertScheduledMessage(uid, task1)
    val loadedTasks = prefs.getScheduledMessagesSnapshot(uid)
    assertEquals(1, loadedTasks.size)
    assertEquals("Напоминание о созвоне", loadedTasks.first().text)
    assertEquals("notechat_scheduled_msg_sch_test_1", ScheduledMessageWorker.workNameForTask(task1.id))
    ScheduledMessageWorker.scheduleTask(context, task1)
    ScheduledMessageWorker.cancelTask(context, task1.id)
    prefs.removeScheduledMessage(uid, task1.id)
    assertTrue(prefs.scheduledMessagesFlow(uid).first().isEmpty())

    // 6. Background sync timestamp tracking
    val syncTs = 1_750_000_123_000L
    NovaBackgroundSyncWorker.markForegroundSyncedTimestamp(context, uid, syncTs)
    val bgPrefs = context.getSharedPreferences("nova_bg_sync", Context.MODE_PRIVATE)
    assertEquals(syncTs, bgPrefs.getLong("last_msg_ts_$uid", 0L))
  }

  @Test
  fun localChatHistoryCacheIndexesSearchesAndRemovesMessagesCleanly() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val uid = "history_cache_tester"
    NovaLocalChatHistoryCache.clearForUser(context, uid)

    val m1 = ChatMessage(
      id = "msg_1",
      chatId = "room_alpha",
      senderId = uid,
      senderName = "Анна",
      ciphertext = "Квартальный отчёт по продажам",
      encrypted = false,
      deliveryStatus = MessageDeliveryStatus.SENT.name,
      createdAt = Timestamp(Date(1_760_000_000_000L)),
    )
    val m2 = ChatMessage(
      id = "msg_2",
      chatId = "room_alpha",
      senderId = "peer_1",
      senderName = "Олег",
      ciphertext = "Согласовано",
      replyToPreview = "Бюджет на релиз",
      encrypted = false,
      deliveryStatus = MessageDeliveryStatus.DELIVERED.name,
      deliveredAt = Timestamp(Date(1_760_000_010_000L)),
      createdAt = Timestamp(Date(1_760_000_005_000L)),
    )
    val m3 = ChatMessage(
      id = "msg_3",
      chatId = "room_beta",
      senderId = uid,
      senderName = "Анна",
      ciphertext = "План отпуска на июль",
      encrypted = false,
      deliveryStatus = MessageDeliveryStatus.READ.name,
      readBy = listOf("peer_1"),
      readAt = Timestamp(Date(1_760_000_020_000L)),
      createdAt = Timestamp(Date(1_760_000_015_000L)),
    )

    NovaLocalChatHistoryCache.recordMessages(context, uid, "room_alpha", listOf(m1, m2))
    NovaLocalChatHistoryCache.recordMessages(context, uid, "room_beta", listOf(m3))

    val loadedAlpha = NovaLocalChatHistoryCache.loadMessages(context, uid, "room_alpha")
    assertEquals(listOf("msg_2", "msg_1"), loadedAlpha.map { it.id })
    assertTrue(NovaSearchMatcher.matchesMessage(DecryptedMessage(m2, m2.ciphertext), "бюджет"))
    assertEquals(MessageDeliveryStatus.SENT, m1.resolveDeliveryStatus(uid))
    assertEquals(MessageDeliveryStatus.DELIVERED, m2.resolveDeliveryStatus("peer_1"))
    assertEquals(MessageDeliveryStatus.READ, m3.resolveDeliveryStatus(uid))

    NovaLocalChatHistoryCache.removeMessage(context, uid, "room_alpha", "msg_1")
    assertEquals(listOf("msg_2"), NovaLocalChatHistoryCache.loadMessages(context, uid, "room_alpha").map { it.id })

    NovaLocalChatHistoryCache.removeChat(context, uid, "room_beta")
    assertTrue(NovaLocalChatHistoryCache.loadMessages(context, uid, "room_beta").isEmpty())

    NovaLocalChatHistoryCache.clearForUser(context, uid)
    assertTrue(NovaLocalChatHistoryCache.loadMessages(context, uid, "room_alpha").isEmpty())
  }

  @Test
  fun storageStickerPackRepoUpdateManagerAndPushHelpersWork() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // 1. FirebaseStickerPackRepository helpers & disk serialization
    assertTrue(FirebaseStickerPackRepository.isStickerImageName("cat_wave.webp"))
    assertTrue(FirebaseStickerPackRepository.isStickerImageName("party_dance.GIF"))
    assertFalse(FirebaseStickerPackRepository.isStickerImageName("manifest.json"))
    assertEquals("Neon Cats", FirebaseStickerPackRepository.formatPackTitleFromFolder("neon_cats"))

    val manifest = FirebaseStickerPackRepository.parsePackManifestJson(
      packId = "neon_cats",
      rawJson = """{"title":"Неоновые коты","description":"Набор из облака","badgeEmoji":"🐱","coverFile":"wave.png"}""",
    )
    assertEquals("Неоновые коты", manifest.title)
    assertEquals("Набор из облака", manifest.description)
    assertEquals("🐱", manifest.badgeEmoji)
    assertEquals("wave.png", manifest.coverFile)

    val samplePack = StorageStickerPack(
      id = "neon_cats",
      title = "Неоновые коты",
      description = "Набор из облака",
      badgeEmoji = "🐱",
      coverUrl = "https://example.com/wave.png",
      sourcePath = "sticker_packs/neon_cats",
      stickers = listOf(
        RemoteStickerItem(
          id = "storage_neon_cats_wave_png",
          label = "Wave",
          imageUrl = "https://example.com/wave.png",
          packId = "neon_cats",
          packTitle = "Неоновые коты",
        ),
      ),
      updatedAtMs = System.currentTimeMillis(),
    )
    val serialized = FirebaseStickerPackRepository.serializePacksCache(listOf(samplePack))
    val deserialized = FirebaseStickerPackRepository.deserializePacksCache(serialized)
    assertEquals(1, deserialized.size)
    assertEquals("neon_cats", deserialized.first().id)
    assertEquals(1, deserialized.first().stickers.size)

    // 2. Installed storage pack IDs & update notifications preference persistence + mirroring
    val prefs = NovaPreferences(context)
    val uid = "storage_pack_tester"
    prefs.setStoragePackInstalled(uid, "neon_cats", true)
    assertTrue("neon_cats" in prefs.installedStoragePackIdsFlow(uid).first())
    prefs.setStoragePackInstalled(uid, "neon_cats", false)
    assertFalse("neon_cats" in prefs.installedStoragePackIdsFlow(uid).first())

    prefs.setUpdateNotificationsEnabled(false)
    assertFalse(prefs.settingsFlow.first().updateNotificationsEnabled)
    prefs.setUpdateNotificationsEnabled(true)
    assertTrue(prefs.settingsFlow.first().updateNotificationsEnabled)

    // 3. NotechatUpdateManager payload parsing, caching, version comparison, and dismissal
    val currentCode = NotechatUpdateManager.currentVersionCode()
    val parsedUpdate = NotechatUpdateManager.parseUpdatePayload(
      data = mapOf(
        "releaseId" to "rel_next",
        "versionCode" to (currentCode + 5).toString(),
        "versionName" to "9.9.0",
        "title" to "Notechat 9.9.0",
        "changelog" to "Облачные стикерпаки и пуши",
        "releaseUrl" to "https://notechat.app/releases/9.9.0",
        "isMandatory" to "false",
      ),
    )
    assertNotNull(parsedUpdate)
    assertTrue(parsedUpdate!!.isNewerThan(currentCode))
    assertFalse(AppUpdateInfo(versionCode = currentCode, versionName = "1.0").isNewerThan(currentCode))

    NotechatUpdateManager.saveCachedUpdate(context, parsedUpdate)
    assertEquals("9.9.0", NotechatUpdateManager.loadCachedUpdate(context)?.versionName)
    NotechatUpdateManager.dismissUpdateBanner(context, parsedUpdate.versionCode)
    assertTrue(NotechatUpdateManager.isUpdateDismissed(context, parsedUpdate.versionCode))

    // 4. Push sanitization & deterministic device token doc ID
    assertEquals("🔒 Зашифрованное сообщение", NovaBackgroundSyncWorker.sanitizeRawPreview("E2EE:secret_payload"))
    assertEquals("Привет всем", NovaBackgroundSyncWorker.sanitizeRawPreview("Привет всем"))

    val devId1 = NovaFirebaseMessagingService.deviceDocumentId("fcm_token_sample_abcdef123456")
    val devId2 = NovaFirebaseMessagingService.deviceDocumentId("fcm_token_sample_abcdef123456")
    assertEquals(devId1, devId2)
    assertTrue(devId1.startsWith("dev_"))
  }

  @Test
  fun preUploadMediaEncryptionAndStorageMimeDetectionWork() {
    val chatId = "dm_camera_storage_test"
    val alice = E2eeCryptoManager.generateEcIdentityKeyPair()
    val bob = E2eeCryptoManager.generateEcIdentityKeyPair()
    val sharedKey = E2eeCryptoManager.deriveSharedRoomKey(
      chatId = chatId,
      localPrivateKeyBase64 = alice.privateKeyBase64,
      peerPublicKeyBase64 = bob.publicKeyBase64,
    )

    // Photo bytes must be transformed into non-plaintext bytes with unique IVs per upload
    val rawPhotoBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte()) +
      "SAMPLE_CAMERA_JPEG_PAYLOAD_DATA".toByteArray(Charsets.UTF_8)
    val enc1 = E2eeCryptoManager.encryptBytes(rawPhotoBytes, chatId, sharedKey)
    val enc2 = E2eeCryptoManager.encryptBytes(rawPhotoBytes, chatId, sharedKey)
    assertTrue(enc1.ivBase64.isNotBlank())
    assertTrue(enc2.ivBase64.isNotBlank())
    assertFalse(enc1.ivBase64 == enc2.ivBase64)
    assertFalse(enc1.ciphertextBytes.contentEquals(rawPhotoBytes))
    assertFalse(enc1.ciphertextBytes.contentEquals(enc2.ciphertextBytes))

    val peerKey = E2eeCryptoManager.deriveSharedRoomKey(
      chatId = chatId,
      localPrivateKeyBase64 = bob.privateKeyBase64,
      peerPublicKeyBase64 = alice.publicKeyBase64,
    )
    val decryptedPhoto = E2eeCryptoManager.decryptBytes(
      encryptedBytes = enc1.ciphertextBytes,
      ivBase64 = enc1.ivBase64,
      chatId = chatId,
      keyBytes = peerKey,
    )
    assertTrue(decryptedPhoto.contentEquals(rawPhotoBytes))

    // Storage / SAF MIME & extension detection routes photo vs video vs document cleanly
    assertEquals(
      MessageType.IMAGE,
      com.example.ui.components.detectMediaKindFromMimeOrName("image/jpeg", "IMG_001.jpg"),
    )
    assertEquals(
      MessageType.IMAGE,
      com.example.ui.components.detectMediaKindFromMimeOrName(null, "vacation_photo.webp"),
    )
    assertEquals(
      MessageType.VIDEO,
      com.example.ui.components.detectMediaKindFromMimeOrName("video/mp4", "VID_001.mp4"),
    )
    assertEquals(
      MessageType.VIDEO,
      com.example.ui.components.detectMediaKindFromMimeOrName("", "clip_recording.mov"),
    )
    assertEquals(
      MessageType.FILE,
      com.example.ui.components.detectMediaKindFromMimeOrName("application/pdf", "report.pdf"),
    )
  }

  @Test
  fun streamingFileEncryptionSupportsMultiChunkOneGbBudgetAndTamperDetection() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val tmpDir = File(context.cacheDir, "stream_crypto_test").apply { mkdirs() }
    val rawFile = File(tmpDir, "multi_chunk_source.bin")
    val encFile = File(tmpDir, "multi_chunk_source.nvenc")
    val decFile = File(tmpDir, "multi_chunk_decrypted.bin")

    try {
      // 1.2 MB spans multiple 512 KB streaming chunks to exercise chunk index IV + AAD chaining
      val payload = ByteArray(1_250_000) { idx -> ((idx * 31 + 7) and 0xFF).toByte() }
      rawFile.writeBytes(payload)

      val key = E2eeCryptoManager.deriveSharedRoomKey("room_stream_1gb")
      val wrongKey = E2eeCryptoManager.deriveSharedRoomKey("room_wrong_key")
      val streamIv = E2eeCryptoManager.encryptFileStreaming(
        inputFile = rawFile,
        outputFile = encFile,
        chatId = "room_stream_1gb",
        keyBytes = key,
      )
      assertTrue(streamIv.startsWith(E2eeCryptoManager.STREAM_IV_PREFIX))
      assertTrue(encFile.length() > payload.size)

      E2eeCryptoManager.decryptFileStreaming(
        inputFile = encFile,
        outputFile = decFile,
        ivBase64 = streamIv,
        chatId = "room_stream_1gb",
        keyBytes = key,
      )
      assertTrue(decFile.readBytes().contentEquals(payload))

      // Wrong key must reject authenticated stream
      var wrongKeyFailed = false
      try {
        E2eeCryptoManager.decryptFileStreaming(
          inputFile = encFile,
          outputFile = decFile,
          ivBase64 = streamIv,
          chatId = "room_stream_1gb",
          keyBytes = wrongKey,
        )
      } catch (_: Exception) {
        wrongKeyFailed = true
      }
      assertTrue(wrongKeyFailed)

      // Tampering a byte in encrypted chunk must fail GCM authentication
      val tamperedBytes = encFile.readBytes()
      tamperedBytes[tamperedBytes.size - 20] = (tamperedBytes[tamperedBytes.size - 20].toInt() xor 0xFF).toByte()
      val tamperedFile = File(tmpDir, "tampered.nvenc").apply { writeBytes(tamperedBytes) }
      var tamperFailed = false
      try {
        E2eeCryptoManager.decryptFileStreaming(
          inputFile = tamperedFile,
          outputFile = decFile,
          ivBase64 = streamIv,
          chatId = "room_stream_1gb",
          keyBytes = key,
        )
      } catch (_: Exception) {
        tamperFailed = true
      }
      assertTrue(tamperFailed)
      tamperedFile.delete()
    } finally {
      tmpDir.deleteRecursively()
    }
  }

  @Test
  fun profileAppearanceAndWeakDeviceCalibrationWorkPersistently() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = NovaPreferences(context)
    val uid = "appearance_tester"

    // Empty avatarAnimation inherits preset default; explicit "NONE" stays static
    val blankAnimProfile = DirectoryProfile(userId = uid, avatarPreset = "nova_aurora", avatarAnimation = "")
    val explicitNoneProfile = DirectoryProfile(userId = uid, avatarPreset = "nova_aurora", avatarAnimation = "NONE")
    val explicitOrbitProfile = DirectoryProfile(userId = uid, avatarPreset = "nova_cyan", avatarAnimation = "ORBIT_SPARK")
    assertEquals(com.example.data.model.AvatarAnimationStyle.NONE, explicitNoneProfile.parsedAvatarAnimation)
    assertEquals(com.example.data.model.AvatarAnimationStyle.ORBIT_SPARK, explicitOrbitProfile.parsedAvatarAnimation)
    assertEquals(com.example.data.model.AvatarAnimationStyle.AURORA_WAVE, blankAnimProfile.parsedAvatarAnimation)

    prefs.saveProfileAppearance(
      uid = uid,
      bannerPreset = "cyber_violet",
      avatarAnimation = "NEON_RING",
      avatarPreset = "emerald_pulse",
    )
    val loaded = prefs.profileAppearanceFlow(uid).first()
    assertEquals("cyber_violet", loaded.bannerPreset)
    assertEquals("NEON_RING", loaded.avatarAnimation)
    assertEquals("emerald_pulse", loaded.avatarPreset)

    val eco = NovaPerformanceOptimizer.resolveConfig(context, NovaPerfMode.ECO)
    val turbo = NovaPerformanceOptimizer.resolveConfig(context, NovaPerfMode.TURBO)
    assertTrue(eco.maxAvatarDecodePx < turbo.maxAvatarDecodePx)
    assertEquals(1, eco.wallpaperPatternDetailLevel)
    assertEquals(2, turbo.wallpaperPatternDetailLevel)
    assertTrue(eco.maxDiskMediaCacheMb < turbo.maxDiskMediaCacheMb)
    assertTrue(eco.maxChatSearchCacheRooms < turbo.maxChatSearchCacheRooms)
  }

  @Test
  fun externalNotificationsChannelsClockSkewAndDirectReplyWork() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    org.robolectric.Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)

    // 1. Background suppression must only suppress open chat when app is actively in foreground
    assertTrue(
      com.example.data.remote.NovaBackgroundSyncWorker.shouldSuppressNotificationForRoom(
        roomId = "chat_1",
        selectedChatId = "chat_1",
        inForeground = true,
      ),
    )
    assertFalse(
      com.example.data.remote.NovaBackgroundSyncWorker.shouldSuppressNotificationForRoom(
        roomId = "chat_1",
        selectedChatId = "chat_1",
        inForeground = false,
      ),
    )

    // 2. Clock skew must never advance baseline ahead of Firestore server timestamps
    val serverTs = 1_700_000_000_000L
    val skewedDeviceClock = serverTs + 30_000L
    assertEquals(
      serverTs,
      com.example.data.remote.NovaBackgroundSyncWorker.computeNextSyncBaselineTs(
        storedLastTs = serverTs,
        maxObservedServerTs = 0L,
        deviceNowMs = skewedDeviceClock,
      ),
    )
    assertEquals(
      serverTs + 5_000L,
      com.example.data.remote.NovaBackgroundSyncWorker.computeNextSyncBaselineTs(
        storedLastTs = serverTs,
        maxObservedServerTs = serverTs + 5_000L,
        deviceNowMs = skewedDeviceClock,
      ),
    )

    // 3. All channels created & MessagingStyle + RemoteInput Direct Reply + Mark Read posted
    com.example.data.remote.NovaNotifications.ensureAllChannels(app)
    val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
    assertTrue(nm.getNotificationChannel(com.example.data.remote.NovaNotifications.CHANNEL_ID) != null)
    assertTrue(nm.getNotificationChannel(com.example.data.remote.NovaNotifications.CALL_CHANNEL_ID) != null)
    assertTrue(nm.getNotificationChannel(com.example.data.remote.NovaNotifications.UPDATE_CHANNEL_ID) != null)

    com.example.data.remote.NovaNotifications.showIncomingMessageNotification(
      context = app,
      chatId = "chat_external_demo",
      chatTitle = "Мария",
      senderName = "Мария",
      previewText = "Привет, проверь сообщение!",
      soundEnabled = true,
      vibrateEnabled = true,
    )

    val posted = org.robolectric.Shadows.shadowOf(nm).allNotifications
    assertTrue(posted.isNotEmpty())
    val chatNotif = posted.first { it.channelId == com.example.data.remote.NovaNotifications.CHANNEL_ID }
    val actionTitles = chatNotif.actions?.mapNotNull { it.title?.toString() }.orEmpty()
    assertTrue(actionTitles.contains("Ответить"))
    assertTrue(actionTitles.contains("Прочитано"))
    val replyAction = chatNotif.actions.first { it.title?.toString() == "Ответить" }
    assertTrue((replyAction.remoteInputs?.size ?: 0) == 1)
    assertEquals(
      com.example.data.remote.NovaNotifications.KEY_TEXT_REPLY,
      replyAction.remoteInputs[0].resultKey,
    )

    com.example.data.remote.NovaNotifications.clearChatNotification(app, "chat_external_demo")
  }

  @Test
  fun biometricPrivateKeySealingAndEncryptedPasswordArchiveExportWork() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = NovaPreferences(context)
    val hw = NovaBiometricManager.detectHardware(context)
    assertTrue(hw.summaryRu.isNotBlank())

    // 1. Sealed identity private keys are protected while session vault is locked and accessible when unlocked
    E2eeCryptoManager.unlockSessionCryptoCaches()
    val acc = prefs.registerLocalAccount("vault_tester", "pass1234")
    val (pubKey, privKey) = prefs.ensureIdentityKeyPair(acc.uid)
    assertTrue(pubKey.isNotBlank())
    assertTrue(privKey.isNotBlank())
    assertEquals(privKey, prefs.settingsFlow.first().ecPrivateKey)

    E2eeCryptoManager.lockSessionCryptoCaches()
    assertTrue(E2eeCryptoManager.isSessionVaultLocked())
    assertEquals("", prefs.settingsFlow.first().ecPrivateKey)
    assertEquals("", E2eeCryptoManager.unsealIdentityPrivateKey(E2eeCryptoManager.sealIdentityPrivateKey(privKey, acc.uid), acc.uid))

    E2eeCryptoManager.unlockSessionCryptoCaches()
    assertFalse(E2eeCryptoManager.isSessionVaultLocked())
    assertEquals(privKey, prefs.settingsFlow.first().ecPrivateKey)

    // 2. Password-protected encrypted ZIP chat archive round-trip + wrong-password rejection
    val room = ChatRoom(id = "enc_arch_1", chatType = ChatType.GROUP.name, title = "Секретный архив")
    val msgs = listOf(
      DecryptedMessage(
        raw = ChatMessage(
          id = "a1",
          chatId = "enc_arch_1",
          senderId = acc.uid,
          senderName = "Алиса",
          messageType = MessageType.TEXT.name,
          createdAt = Timestamp(Date(1_760_100_000_000L)),
        ),
        text = "Конфиденциальное сообщение #1",
      ),
      DecryptedMessage(
        raw = ChatMessage(
          id = "a2",
          chatId = "enc_arch_1",
          senderId = "peer_9",
          senderName = "Боб",
          messageType = MessageType.TEXT.name,
          createdAt = Timestamp(Date(1_760_100_060_000L)),
        ),
        text = "Ключи и история под паролем",
      ),
    )

    val zipBytes = NotechatChatExporter.exportEncryptedZip(room, msgs, "SecretPass#2026")
    assertTrue(zipBytes.size > 100)
    // Raw zip archive must NOT leak plaintext messages
    val rawZipStr = String(zipBytes, Charsets.UTF_8)
    assertFalse(rawZipStr.contains("Конфиденциальное сообщение #1"))
    assertFalse(rawZipStr.contains("Ключи и история под паролем"))

    val decrypted = E2eeCryptoManager.decryptEncryptedChatArchiveZip(zipBytes, "SecretPass#2026")
    assertEquals("enc_arch_1", decrypted.chatId)
    assertEquals("Секретный архив", decrypted.chatTitle)
    assertEquals(2, decrypted.messageCount)
    assertTrue(decrypted.historyJson.contains("Конфиденциальное сообщение #1"))
    assertTrue(decrypted.historyTxt.contains("Ключи и история под паролем"))

    var wrongPasswordRejected = false
    try {
      E2eeCryptoManager.decryptEncryptedChatArchiveZip(zipBytes, "WrongPassword!")
    } catch (_: Exception) {
      wrongPasswordRejected = true
    }
    assertTrue("Wrong archive password must fail GCM authentication", wrongPasswordRejected)
  }

  @Test
  fun expandedGifsAnimatedStickersPackSharingAnimatedEmojisAndChatWallpapersWork() {
    // 1. Expanded GIF catalog (84 presets) & valid GIF89a header/trailer for newest presets
    assertTrue("Expected >= 84 GIF presets", NovaGifCatalog.all.size >= 84)
    NovaGifCatalog.all.takeLast(8).forEach { preset ->
      val bytes = NovaGifCatalog.buildPresetGifBytes(preset)
      assertEquals("GIF89a", String(bytes.copyOfRange(0, 6), Charsets.US_ASCII))
      assertEquals(0x3B.toByte(), bytes.last())
    }

    // 2. Expanded Animated Sticker Store (135+ stickers across 14 packs) & 220+ emojis
    assertTrue("Expected >= 135 stickers", NovaStickerCatalog.all.size >= 135)
    assertTrue("Expected >= 14 sticker packs", NovaStickerCatalog.packCatalog.size >= 14)
    assertTrue(NovaStickerCatalog.packCatalog.all { it.isAnimated })
    assertNotNull(NovaStickerCatalog.findCatalogPackById("ANIME_VIBES"))
    assertNotNull(NovaStickerCatalog.findCatalogPackById("NEON_EMOJI_3D"))
    assertNotNull(NovaStickerCatalog.findCatalogPackById("NATURE_WEATHER"))
    assertNotNull(NovaStickerCatalog.findCatalogPackById("SPACE_MISSION"))
    assertNotNull(NovaStickerCatalog.findCatalogPackById("FOOD_PARTY"))
    assertNotNull(NovaStickerCatalog.findCatalogPackById("COZY_ANIMALS"))
    assertNotNull(NovaStickerCatalog.findCatalogPackById("CYBER_HYPE"))
    assertTrue(EMOJI_PICKER_CATEGORIES.size >= 6)
    assertTrue(EMOJI_PICKER_CATEGORIES.sumOf { it.emojis.size } >= 200)

    // 3. Shared Sticker Pack codec round-trips for Catalog, Custom, and Cloud packs
    val catItem = NovaStickerCatalog.findCatalogPackById("ANIME_VIBES")!!
    val catToken = NovaStickerPackShareCodec.buildCatalogToken(catItem.id)
    val catJson = NovaStickerPackShareCodec.encodeCatalogPlaintext(catItem)
    val decodedCat = NovaStickerPackShareCodec.decode(catToken, catJson)
    assertNotNull(decodedCat)
    assertEquals(SharedStickerPackKind.CATALOG, decodedCat!!.kind)
    assertEquals("ANIME_VIBES", decodedCat.packId)
    assertEquals(catItem.titleRu, decodedCat.title)
    assertTrue(NovaStickerPackShareCodec.formatPreview(catToken, catJson).contains(catItem.titleRu))

    val customPack = CustomStickerPack(
      id = "cust_pack_99",
      title = "Мой Арт Пак",
      badgeEmoji = "🎨",
      stickers = listOf(
        CustomStickerItem(id = "s1", label = "Круто", emoji = "🔥", startHex = 0xFF06B6D4L, endHex = 0xFF2563EBL),
        CustomStickerItem(id = "s2", label = "Любовь", emoji = "💖", startHex = 0xFFEC4899L, endHex = 0xFF9333EAL),
      ),
    )
    val custToken = NovaStickerPackShareCodec.buildCustomToken(customPack.id)
    val custJson = NovaStickerPackShareCodec.encodeCustomPlaintext(customPack)
    val decodedCust = NovaStickerPackShareCodec.decode(custToken, custJson)
    assertNotNull(decodedCust)
    assertEquals(SharedStickerPackKind.CUSTOM, decodedCust!!.kind)
    assertEquals("cust_pack_99", decodedCust.packId)
    assertEquals(2, decodedCust.customStickers.size)
    assertEquals("🔥", decodedCust.customStickers.first().emoji)

    val cloudPack = StorageStickerPack(
      id = "cloud_neon_1",
      title = "Неон Облако",
      description = "Из Firebase Storage",
      badgeEmoji = "☁️",
      stickers = listOf(
        RemoteStickerItem(id = "r1", label = "Привет", imageUrl = "https://example.com/1.webp", packId = "cloud_neon_1"),
      ),
    )
    val cloudToken = NovaStickerPackShareCodec.buildCloudToken(cloudPack.id)
    val cloudJson = NovaStickerPackShareCodec.encodeCloudPlaintext(cloudPack)
    val decodedCloud = NovaStickerPackShareCodec.decode(cloudToken, cloudJson)
    assertNotNull(decodedCloud)
    assertEquals(SharedStickerPackKind.CLOUD, decodedCloud!!.kind)
    assertEquals(1, decodedCloud.remoteStickers.size)

    // 4. Animated Emoji Parser (1..3 pure emojis vs mixed text or >3 emojis)
    assertEquals(listOf("❤️"), NovaEmojiParser.extractPureEmojis("❤️"))
    assertEquals(listOf("🔥", "🚀", "✨"), NovaEmojiParser.extractPureEmojis(" 🔥 🚀 ✨ "))
    assertTrue(NovaEmojiParser.isPureEmojiMessage("😂"))
    assertFalse(NovaEmojiParser.isPureEmojiMessage("Привет ❤️"))
    assertFalse(NovaEmojiParser.isPureEmojiMessage("❤️🔥🚀✨"))
    assertFalse(NovaEmojiParser.isPureEmojiMessage("123"))
    assertEquals(EmojiAnimationBehavior.HEARTBEAT, NovaEmojiParser.classifyBehavior("💖"))
    assertEquals(EmojiAnimationBehavior.FLAME_FLICKER, NovaEmojiParser.classifyBehavior("🔥"))
    assertEquals(EmojiAnimationBehavior.LAUGH_SHAKE, NovaEmojiParser.classifyBehavior("😂"))
    assertEquals(EmojiAnimationBehavior.FLOAT_GLIDE, NovaEmojiParser.classifyBehavior("🚀"))
    assertEquals(EmojiAnimationBehavior.SPIN_SPARKLE, NovaEmojiParser.classifyBehavior("✨"))

    // 5. Chat Background Gradients (16 presets) & Custom Solid Color Resolver
    assertTrue(ChatWallpaperTheme.entries.size >= 16)
    assertEquals(ChatWallpaperTheme.COSMIC_GOLD, ChatWallpaperTheme.fromRaw("COSMIC_GOLD"))

    val encodedSolid = ChatWallpaperResolver.encodeSolidColor(0xFF1A2B3CL)
    assertEquals("SOLID:#1A2B3C", encodedSolid)
    assertTrue(ChatWallpaperResolver.isSolidColorRaw(encodedSolid))
    assertEquals(0xFF1A2B3CL, ChatWallpaperResolver.parseSolidColorArgb(encodedSolid))
    assertEquals("#1A2B3C", ChatWallpaperResolver.formatHexLabel(0xFF1A2B3CL))

    val resolvedSolidPair = ChatWallpaperResolver.resolveBackgroundColors(encodedSolid, ChatWallpaperTheme.DEFAULT, isDarkTheme = false)
    assertEquals(0xFF1A2B3CL, resolvedSolidPair.first)
    assertEquals(0xFF1A2B3CL, resolvedSolidPair.second)

    assertTrue(ChatWallpaperResolver.isColorDark(0xFF090D16L))
    assertFalse(ChatWallpaperResolver.isColorDark(0xFFE0F2FEL))

    val hsv = ChatWallpaperResolver.argbToHsv(0xFF3B82F6L)
    val reconstructed = ChatWallpaperResolver.hsvToArgb(hsv[0], hsv[1], hsv[2])
    assertEquals("#3B82F6", ChatWallpaperResolver.formatHexLabel(reconstructed))
  }

  @Test
  fun interactivePollsAndPdfExportWork() {
    // 1. PollMeta encoding, decoding, displayQuestion & withClosed
    val encoded = NovaPollMetadataCodec.encode(
      question = "Какой протокол использует Notechat?",
      meta = PollMeta(
        isAnonymous = true,
        quizCorrectIndex = 1,
        quizExplanation = "AES-256-GCM с ECDH P-256 защищает все чаты.",
        isClosed = false,
      ),
    )
    val decoded = NovaPollMetadataCodec.decode(encoded)
    assertTrue(decoded.isAnonymous)
    assertTrue(decoded.isQuiz)
    assertEquals(1, decoded.quizCorrectIndex)
    assertEquals("AES-256-GCM с ECDH P-256 защищает все чаты.", decoded.quizExplanation)
    assertFalse(decoded.isClosed)
    assertEquals(
      "Какой протокол использует Notechat?",
      NovaPollMetadataCodec.displayQuestion(encoded, ""),
    )

    val closedEncoded = NovaPollMetadataCodec.withClosed(encoded, "Какой протокол использует Notechat?", true)
    assertTrue(NovaPollMetadataCodec.decode(closedEncoded).isClosed)
    assertEquals(1, NovaPollMetadataCodec.decode(closedEncoded).quizCorrectIndex)
    assertFalse(NovaPollMetadataCodec.decode("Опрос: Обычный вопрос").isQuiz)

    // 2. Poll logic: retractAllVotes, hasUserVoted, winningOptionIndices
    val votes = mapOf(
      "0" to listOf("u1", "u2"),
      "1" to listOf("u2", "u3", "u4"),
    )
    assertTrue(NovaPollLogic.hasUserVoted(votes, "u2"))
    assertFalse(NovaPollLogic.hasUserVoted(votes, "u99"))
    assertEquals(setOf(1), NovaPollLogic.winningOptionIndices(votes, 3))

    val retracted = NovaPollLogic.retractAllVotes(votes, "u2")
    assertFalse(NovaPollLogic.hasUserVoted(retracted, "u2"))
    assertEquals(listOf("u1"), retracted["0"])
    assertEquals(listOf("u3", "u4"), retracted["1"])

    // 3. Local offline store: vote, retract, and close poll
    val context = ApplicationProvider.getApplicationContext<Context>()
    val uid = "poll_local_tester"
    NovaLocalOfflineStore.clearAccountData(context, uid)
    val savedPoll = NovaLocalOfflineStore.addMessage(
      context,
      uid,
      ChatMessage(
        id = "poll_msg_1",
        chatId = "local_saved_$uid",
        authorUid = uid,
        senderId = uid,
        senderName = "Тестер",
        messageType = MessageType.POLL.name,
        ciphertext = NovaPollMetadataCodec.encode("Выберите тему", PollMeta(isAnonymous = false)),
        pollQuestion = "Выберите тему",
        pollOptions = listOf("Тёмная", "Неон", "Классика"),
        pollMultipleChoice = true,
        encrypted = false,
      ),
    )
    NovaLocalOfflineStore.votePoll(context, uid, savedPoll.id, 0)
    NovaLocalOfflineStore.votePoll(context, uid, savedPoll.id, 2)
    val afterVotes = NovaLocalOfflineStore.loadMessages(context, uid).first { it.id == savedPoll.id }
    assertTrue(afterVotes.hasUserVotedOption(uid, 0))
    assertTrue(afterVotes.hasUserVotedOption(uid, 2))

    NovaLocalOfflineStore.retractPollVote(context, uid, savedPoll.id)
    val afterRetract = NovaLocalOfflineStore.loadMessages(context, uid).first { it.id == savedPoll.id }
    assertEquals(0, afterRetract.totalPollVotes())

    val closedCipher = NovaPollMetadataCodec.withClosed(afterRetract.ciphertext, afterRetract.pollQuestion, true)
    NovaLocalOfflineStore.setPollClosed(context, uid, savedPoll.id, closedCipher, "", false)
    val afterClose = NovaLocalOfflineStore.loadMessages(context, uid).first { it.id == savedPoll.id }
    assertTrue(afterClose.edited)
    assertTrue(NovaPollMetadataCodec.decode(afterClose.ciphertext).isClosed)

    // 4. Clean JSON/TXT export & search matching for rich polls
    val room = ChatRoom(
      id = "grp_poll_pdf",
      chatType = ChatType.GROUP.name,
      title = "Команда Notechat",
      memberUids = listOf(uid, "u2", "u3"),
    )
    val pollDecrypted = DecryptedMessage(
      raw = ChatMessage(
        id = "p1",
        chatId = room.id,
        senderId = uid,
        senderName = "Алиса",
        messageType = MessageType.POLL.name,
        pollQuestion = "Релиз в пятницу?",
        pollOptions = listOf("Да", "Переносим"),
        pollVotes = mapOf("0" to listOf(uid, "u2"), "1" to listOf("u3")),
        createdAt = Timestamp(Date(1_760_200_000_000L)),
      ),
      text = NovaPollMetadataCodec.encode("Релиз в пятницу?", PollMeta(isAnonymous = true, isClosed = true)),
    )
    val textDecrypted = DecryptedMessage(
      raw = ChatMessage(
        id = "m1",
        chatId = room.id,
        senderId = "u2",
        senderName = "Боб",
        messageType = MessageType.TEXT.name,
        replyToMessageId = "p1",
        replyToSenderName = "Алиса",
        replyToPreview = "Релиз в пятницу?",
        reactions = mapOf("🔥" to listOf(uid, "u2")),
        deliveryStatus = MessageDeliveryStatus.READ.name,
        createdAt = Timestamp(Date(1_760_200_090_000L)),
      ),
      text = "Подтверждаю, сборочный билд готов и проверен!",
    )

    assertFalse(NovaSearchMatcher.matchesMessage(pollDecrypted, "__nova_poll__"))
    assertTrue(NovaSearchMatcher.matchesMessage(pollDecrypted, "пятницу"))

    val exportedJson = NotechatChatExporter.export(room, listOf(pollDecrypted, textDecrypted), asJson = true)
    assertFalse(exportedJson.contains("__nova_poll__"))
    val jsonRoot = JSONObject(exportedJson)
    val firstJsonMsg = jsonRoot.getJSONArray("messages").getJSONObject(0)
    assertEquals("Релиз в пятницу?", firstJsonMsg.getString("text"))
    assertEquals(true, firstJsonMsg.getBoolean("pollAnonymous"))
    assertEquals(true, firstJsonMsg.getBoolean("pollClosed"))
    assertEquals(3, firstJsonMsg.getInt("pollTotalVotes"))

    val exportedTxt = NotechatChatExporter.export(room, listOf(pollDecrypted, textDecrypted), asJson = false)
    assertTrue(exportedTxt.contains("[Опрос, Анонимный, Завершён]"))
    assertTrue(exportedTxt.contains("Да — 66% (2)"))

    // 5. PDF export runs cleanly for empty and populated multi-type chats
    val emptyPdf = NotechatPdfExporter.exportPdfBytes(room, emptyList(), uid)
    assertNotNull(emptyPdf)
    val fullPdf = NotechatPdfExporter.exportPdfBytes(room, listOf(pollDecrypted, textDecrypted), uid)
    assertNotNull(fullPdf)
  }

  @Test
  fun gradientAccentsWallpapersSpringMotionQrContactAndSha1Work() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // 1. Expanded wallpapers (20+) & gradient bubble accents
    assertTrue("Expected >= 20 wallpaper themes", ChatWallpaperTheme.entries.size >= 20)
    assertNotNull(ChatWallpaperTheme.fromRaw("NEBULA_VIOLET"))
    assertNotNull(ChatWallpaperTheme.fromRaw("CYBERPUNK_SUNRISE"))

    val gradients = ChatBubbleAccent.gradientPresets
    assertTrue("Expected >= 6 gradient accents", gradients.size >= 6)
    gradients.forEach { acc ->
      assertTrue(acc.isGradient)
      assertTrue(acc.startHex(true) != acc.endHex(true))
    }
    assertFalse(ChatBubbleAccent.DEFAULT.isGradient)
    assertEquals(ChatBubbleAccent.DEFAULT.startHex(true), ChatBubbleAccent.DEFAULT.endHex(true))

    val prefs = NovaPreferences(context)
    prefs.registerLocalAccount("gradient_tester", "pass1234")
    prefs.setDefaultBubbleAccent(ChatBubbleAccent.GRADIENT_AURORA)
    assertEquals(ChatBubbleAccent.GRADIENT_AURORA, prefs.settingsFlow.first().defaultBubbleAccent)

    // 2. Spring motion specs construct cleanly
    NovaMotion.messageSpring()
    NovaMotion.messageItemFadeInSpec()
    NovaMotion.messageItemFadeOutSpec()
    NovaMotion.messageItemPlacementSpec()
    NovaMotion.bubbleContentSizeSpring()

    // 3. QR Contact Payload build, verification, tamper detection & ZXing Bitmap round-trip
    val ecPair = E2eeCryptoManager.generateEcIdentityKeyPair()
    val payload = NovaQrContactCodec.buildContactQrPayload(
      uid = "uid_qr_alice",
      novaId = "ID-7711223",
      username = "alice_nova",
      displayName = "Алиса Селезнёва",
      publicKey = ecPair.publicKeyBase64,
    )
    assertTrue(payload.startsWith("notechat://contact?"))

    val parsed = NovaQrContactCodec.parse(payload)
    assertNotNull(parsed)
    assertEquals("uid_qr_alice", parsed!!.uid)
    assertEquals("ID-7711223", parsed.novaId)
    assertEquals("alice_nova", parsed.username)
    assertEquals("Алиса Селезнёва", parsed.displayName)
    assertEquals(ecPair.publicKeyBase64, parsed.publicKey)
    assertTrue(parsed.isKeyVerified)
    assertEquals(parsed.advertisedFingerprint, parsed.computedFingerprint)

    // Tampered fingerprint must fail verification
    val tampered = payload.replace(parsed.advertisedFingerprint, "0000-0000-0000-0000")
    val parsedTampered = NovaQrContactCodec.parse(tampered)
    assertNotNull(parsedTampered)
    assertFalse(parsedTampered!!.isKeyVerified)

    // Fallback parsing for links, @username, ID-..., and JSON
    assertEquals("bob_dev", NovaQrContactCodec.parse("https://notechat.me/u/bob_dev")?.username)
    assertEquals("bob_dev", NovaQrContactCodec.parse("@bob_dev")?.username)
    assertEquals("ID-9988776", NovaQrContactCodec.parse("ID-9988776")?.novaId)

    // ZXing Bitmap encode + decode round-trip
    val qrBitmap = NovaQrContactCodec.generateQrBitmap(payload, sizePx = 320)
    assertEquals(320, qrBitmap.width)
    assertEquals(320, qrBitmap.height)
    val decodedFromBitmap = NovaQrContactCodec.decodeQrFromBitmap(qrBitmap)
    assertEquals(payload, decodedFromBitmap)

    // 4. APK SHA-1 / SHA-256 helper formatting & google-services.json alignment
    val sampleBytes = byteArrayOf(
      0x85.toByte(), 0x33, 0x69, 0x7C, 0x7C, 0x3B, 0x8C.toByte(), 0x74,
      0xA5.toByte(), 0x79, 0xDB.toByte(), 0x9F.toByte(), 0x66, 0x49, 0x75, 0x5F,
      0xB4.toByte(), 0x0D, 0xDF.toByte(), 0x73,
    )
    assertEquals(
      "85:33:69:7C:7C:3B:8C:74:A5:79:DB:9F:66:49:75:5F:B4:0D:DF:73",
      AppSigningFingerprintHelper.formatFingerprintBytes(sampleBytes, withColons = true, uppercase = true),
    )
    assertEquals(
      AppSigningFingerprintHelper.EXPECTED_DEBUG_SHA1_NO_COLONS,
      AppSigningFingerprintHelper.formatFingerprintBytes(sampleBytes, withColons = false, uppercase = false),
    )
    val signingInfo = AppSigningFingerprintHelper.readAppSigningInfo(context)
    assertTrue(signingInfo.sha1Colon.contains(":"))
  }

  @Test
  fun miniGamesVoiceGalleryAndCrossClientUpdatesWork() {
    // 1. Tic-Tac-Toe unbeatable minimax bot never loses from any valid human move
    fun verifyBotNeverLoses(board: List<String>, humanTurn: Boolean) {
      val winner = TttSolver.findWinner(board)
      if (winner != null) {
        assertFalse("Unbeatable bot lost on board: $board", winner == "X")
        return
      }
      if (board.none { it.isEmpty() }) return

      if (humanTurn) {
        for (i in board.indices) {
          if (board[i].isEmpty()) {
            val next = board.toMutableList().apply { this[i] = "X" }
            verifyBotNeverLoses(next, humanTurn = false)
          }
        }
      } else {
        val botMove = TttSolver.pickMove(
          board = board,
          botMark = "O",
          difficulty = TttDifficulty.UNBEATABLE,
          random = Random(42),
        )
        assertTrue(botMove in 0..8 && board[botMove].isEmpty())
        val next = board.toMutableList().apply { this[botMove] = "O" }
        verifyBotNeverLoses(next, humanTurn = true)
      }
    }
    verifyBotNeverLoses(List(9) { "" }, humanTurn = true)

    // Immediate winning move detection
    val winningSetup = listOf(
      "O", "O", "",
      "X", "X", "",
      "", "", "",
    )
    assertEquals(2, TttSolver.pickMove(winningSetup, botMark = "O", difficulty = TttDifficulty.UNBEATABLE))

    // 2. SnakeTurnQueue buffers up to 2 orthogonal turns and rejects 180-deg reversals
    val snakeQueue = ArrayDeque<SnakeMoveDir>()
    assertFalse(SnakeTurnQueue.enqueue(snakeQueue, SnakeMoveDir.RIGHT, SnakeMoveDir.LEFT))
    assertTrue(SnakeTurnQueue.enqueue(snakeQueue, SnakeMoveDir.RIGHT, SnakeMoveDir.UP))
    assertTrue(SnakeTurnQueue.enqueue(snakeQueue, SnakeMoveDir.RIGHT, SnakeMoveDir.LEFT)) // U->L is valid!
    assertFalse(SnakeTurnQueue.enqueue(snakeQueue, SnakeMoveDir.RIGHT, SnakeMoveDir.DOWN)) // queue max 2
    assertEquals(listOf(SnakeMoveDir.UP, SnakeMoveDir.LEFT), snakeQueue.toList())

    // 3. Puzzle 15 solvability + tile sliding
    val puzzleBoard = Puzzle15Logic.generateSolvableBoard(Random(17))
    assertTrue(Puzzle15Logic.isSolvable(puzzleBoard))
    assertFalse(Puzzle15Logic.isSolved(puzzleBoard))
    val blankIdx = puzzleBoard.indexOf(0)
    val adjacentIdx = if (blankIdx % 4 > 0) blankIdx - 1 else blankIdx + 1
    val movedBoard = Puzzle15Logic.moveTile(puzzleBoard, adjacentIdx)
    assertEquals(puzzleBoard[adjacentIdx], movedBoard[blankIdx])
    assertEquals(0, movedBoard[adjacentIdx])

    // 4. Memory match deck (16 cards = 8 pairs)
    val deck = MemoryMatchLogic.createDeck(Random(99))
    assertEquals(16, deck.size)
    assertEquals(8, deck.map { it.symbol }.distinct().size)

    // 5. Shared links extraction for Media Gallery
    val msgsWithLinks = listOf(
      DecryptedMessage(
        raw = ChatMessage(id = "m1", chatId = "c1", senderName = "Alice"),
        text = "Глянь доки https://kotlinlang.org/docs/home.html и сайт https://kotlinlang.org/docs/home.html!",
      ),
      DecryptedMessage(
        raw = ChatMessage(id = "m2", chatId = "c1", senderName = "Bob"),
        text = "Инвайт notechat://join/grp_alpha готов.",
      ),
    )
    val links = extractSharedLinks(msgsWithLinks)
    assertEquals(2, links.size)
    assertEquals("notechat://join/grp_alpha", links[0].url)
    assertEquals("https://kotlinlang.org/docs/home.html", links[1].url)
    assertEquals("kotlinlang.org", links[1].domain)

    // 6. Voice playback seek clamping & speed cycling
    assertEquals(0f, VoicePlayerManager.clampSeekFraction(-0.4f), 0.0001f)
    assertEquals(1f, VoicePlayerManager.clampSeekFraction(1.6f), 0.0001f)
    assertEquals(0f, VoicePlayerManager.clampSeekFraction(Float.NaN), 0.0001f)
    assertEquals(1.25f, VoicePlayerManager.nextPlaybackSpeed(1.0f), 0.001f)
    assertEquals(1.5f, VoicePlayerManager.nextPlaybackSpeed(1.25f), 0.001f)
    assertEquals(2.0f, VoicePlayerManager.nextPlaybackSpeed(1.5f), 0.001f)
    assertEquals(1.0f, VoicePlayerManager.nextPlaybackSpeed(2.0f), 0.001f)
    assertEquals("1x", VoicePlayerManager.formatSpeedLabel(1.0f))
    assertEquals("1.25x", VoicePlayerManager.formatSpeedLabel(1.25f))
    assertEquals("1.5x", VoicePlayerManager.formatSpeedLabel(1.5f))
    assertEquals("2x", VoicePlayerManager.formatSpeedLabel(2.0f))

    // 7. Cross-client App Updates payload & docId helpers
    assertEquals("v_42", NotechatUpdateManager.releaseDocId(42))
    val payload = NotechatUpdateManager.buildReleaseDocumentPayload(
      versionCode = 42,
      versionName = "2.5.0",
      publishedByUid = "uid_publisher_1",
    )
    assertEquals(42, payload["versionCode"])
    assertEquals("2.5.0", payload["versionName"])
    assertEquals("uid_publisher_1", payload["publishedByUid"])
    val parsedFcm = NotechatUpdateManager.parseUpdatePayload(
      mapOf(
        "releaseId" to "v_42",
        "versionCode" to "42",
        "versionName" to "2.5.0",
        "title" to "Новая версия",
        "changelog" to "Общие улучшения",
        "isMandatory" to "true",
      ),
    )
    assertNotNull(parsedFcm)
    assertEquals(42, parsedFcm!!.versionCode)
    assertEquals("2.5.0", parsedFcm.versionName)
    assertTrue(parsedFcm.isMandatory)
  }

  @Test
  fun consoleSigningTerminalRichTextSpoilersAndChatToolsWork() {
    val signingInfo = AppSigningInfo(
      sha1Colon = "85:33:69:7C:7C:3B:8C:74:A5:79:DB:9F:66:49:75:5F:B4:0D:DF:73",
      sha1RawHex = AppSigningFingerprintHelper.EXPECTED_DEBUG_SHA1_NO_COLONS,
      sha256Colon = "AA:BB:CC:DD",
      sourceLabel = "Test APK Signature",
      matchesGoogleServices = true,
    )
    val snapshot = ConsoleCommandSnapshot(
      uid = "uid_console_admin",
      novaId = "NOVA-ADMIN-1",
      isNetworkAvailable = true,
      onlineUsers = 14,
      totalUsers = 42,
      totalChats = 9,
      openReports = 2,
      blockedUsers = 1,
      gifCount = NovaGifCatalog.all.size,
      stickerCount = NovaStickerCatalog.all.size,
      packCount = NovaStickerCatalog.packCatalog.size,
      cacheKb = 256L,
      decryptedCacheEntries = 64,
      perfBadge = "HIGH • 120 FPS",
      e2eeEnabled = true,
      selfFingerprint = "FP-1234-ABCD",
      signingInfo = signingInfo,
      latestUpdate = AppUpdateInfo(
        versionCode = 99,
        versionName = "9.9.0",
        title = "Новое обновление",
        changelog = "Фишки консоли",
      ),
      currentVersionName = "1.0",
      currentVersionCode = 1,
    )

    val shaRes = ConsoleCommandProcessor.execute("/sha1", snapshot) as ConsoleCommandResult.Message
    assertFalse(shaRes.isError)
    assertTrue(shaRes.output.contains(signingInfo.sha1Colon))
    assertTrue(shaRes.output.contains(signingInfo.sha1RawHex))
    assertTrue(shaRes.output.contains(signingInfo.sha256Colon))

    val e2eeRes = ConsoleCommandProcessor.execute("/e2ee", snapshot) as ConsoleCommandResult.Message
    assertFalse(e2eeRes.isError)
    assertTrue(e2eeRes.output.contains("AES-256-GCM OK"))

    val statsRes = ConsoleCommandProcessor.execute("/stats", snapshot) as ConsoleCommandResult.Message
    assertTrue(statsRes.output.contains("14 в сети / 42 всего"))
    val updatesRes = ConsoleCommandProcessor.execute("/updates", snapshot) as ConsoleCommandResult.Message
    assertTrue(updatesRes.output.contains("9.9.0"))
    val diceRes = ConsoleCommandProcessor.execute("/dice", snapshot, Random(5)) as ConsoleCommandResult.Message
    assertTrue(diceRes.output.contains("["))
    val helpRes = ConsoleCommandProcessor.execute("/help", snapshot) as ConsoleCommandResult.Message
    assertTrue(helpRes.output.contains("/sha1"))
    assertEquals(ConsoleCommandResult.ClearTerminal, ConsoleCommandProcessor.execute("/clear", snapshot))
    val errRes = ConsoleCommandProcessor.execute("/unknown_cmd", snapshot) as ConsoleCommandResult.Message
    assertTrue(errRes.isError)

    // Rich text parser: spoiler, code, bold, italic, URL/handle underscore safety
    val parsed = NovaRichTextParser.parse(
      "Привет **мир** _тест_ `code()` ||секрет|| и https://example.com/a_b_c @user_name",
    )
    assertTrue(parsed.any { it.kind == RichTextTokenKind.BOLD && it.text == "мир" })
    assertTrue(parsed.any { it.kind == RichTextTokenKind.ITALIC && it.text == "тест" })
    assertTrue(parsed.any { it.kind == RichTextTokenKind.CODE && it.text == "code()" })
    assertTrue(parsed.any { it.kind == RichTextTokenKind.SPOILER && it.text == "секрет" && it.spoilerId == 0 })
    assertFalse(parsed.any { it.kind == RichTextTokenKind.ITALIC && it.text.contains("b") })

    assertEquals("||секрет||", NovaRichTextParser.insertFormattingToken("", "||", "||", "секрет"))
    assertEquals("привет **мир**", NovaRichTextParser.insertFormattingToken("привет мир", "**", "**", "жирный"))
    assertEquals("привет мир", NovaRichTextParser.insertFormattingToken("привет **мир**", "**", "**", "жирный"))

    // Quick actions & analytics
    assertTrue(NovaChatQuickActions.rollDiceMessage(Random(3)).contains("🎲"))
    val coinMsg = NovaChatQuickActions.flipCoinMessage(Random(3))
    assertTrue(coinMsg.contains("Орёл") || coinMsg.contains("Решка"))
    assertTrue(NovaChatQuickActions.randomPercentMessage(Random(3)).contains("🎯"))

    val analyticsMsgs = listOf(
      DecryptedMessage(
        raw = ChatMessage(
          id = "a1",
          chatId = "room1",
          senderId = "u1",
          senderName = "Алиса",
          messageType = MessageType.TEXT.name,
          reactions = mapOf("🔥" to listOf("u1", "u2"), "❤️" to listOf("u2")),
        ),
        text = "Ссылка https://notechat.app/join/abc",
      ),
      DecryptedMessage(
        raw = ChatMessage(
          id = "a2",
          chatId = "room1",
          senderId = "u2",
          senderName = "Боб",
          messageType = MessageType.VOICE.name,
          mediaDurationMs = 12_400L,
        ),
        text = "",
      ),
      DecryptedMessage(
        raw = ChatMessage(
          id = "a3",
          chatId = "room1",
          senderId = "u1",
          senderName = "Алиса",
          messageType = MessageType.POLL.name,
        ),
        text = "Опрос",
      ),
    )
    val analytics = ChatRoomAnalytics.compute(analyticsMsgs, currentUserId = "u1")
    assertEquals(3, analytics.totalMessages)
    assertEquals(2, analytics.myMessages)
    assertEquals(1, analytics.peerMessages)
    assertEquals(1, analytics.voiceMessages)
    assertEquals(12L, analytics.totalVoiceDurationSec)
    assertEquals(1, analytics.pollsCount)
    assertEquals(1, analytics.linksCount)
    assertEquals("Алиса", analytics.topAuthorName)
    assertEquals("🔥", analytics.topEmojis.first().first)
    assertEquals(2, analytics.topEmojis.first().second)
  }

  @Test
  fun selfDestructTimersAndOfflineStoreExpirationWork() {
    assertEquals(SelfDestructTimerPreset.SEC_15, SelfDestructTimerPreset.fromSeconds(15))
    assertEquals(SelfDestructTimerPreset.OFF, SelfDestructTimerPreset.fromSeconds(999))
    assertEquals("Выкл", NovaSelfDestructFormatter.formatDuration(0))
    assertEquals("15с", NovaSelfDestructFormatter.formatDuration(15))
    assertEquals("1м", NovaSelfDestructFormatter.formatDuration(60))
    assertEquals("1м 30с", NovaSelfDestructFormatter.formatDuration(90))
    assertEquals("5с", NovaSelfDestructFormatter.formatRemaining(4_200L))
    assertEquals("0с", NovaSelfDestructFormatter.formatRemaining(0L))

    val baseNow = 1_760_300_000_000L
    val unstarted = ChatMessage(id = "sd1", selfDestructSec = 30, destructAtMillis = 0L)
    assertTrue(unstarted.hasSelfDestruct)
    assertEquals(30_000L, unstarted.remainingDestructMillis(baseNow))
    assertFalse(unstarted.isExpiredAt(baseNow + 100_000L))

    val started = unstarted.copy(destructAtMillis = baseNow + 15_000L)
    assertEquals(10_000L, started.remainingDestructMillis(baseNow + 5_000L))
    assertFalse(started.isExpiredAt(baseNow + 14_999L))
    assertTrue(started.isExpiredAt(baseNow + 15_000L))

    val context = ApplicationProvider.getApplicationContext<Context>()
    val uid = "sd_local_tester"
    NovaLocalOfflineStore.clearAccountData(context, uid)

    val realNow = System.currentTimeMillis()
    val futureCheckNow = realNow + 10_000L
    val expiredMsg = NovaLocalOfflineStore.addMessage(
      context,
      uid,
      ChatMessage(
        id = "exp_1",
        chatId = "local_saved_$uid",
        authorUid = uid,
        senderId = uid,
        senderName = "Тестер",
        ciphertext = "Сгорит сразу",
        encrypted = false,
        selfDestructSec = 5,
        destructAtMillis = realNow + 5_000L,
      ),
    )
    val activeMsg = NovaLocalOfflineStore.addMessage(
      context,
      uid,
      ChatMessage(
        id = "act_1",
        chatId = "local_saved_$uid",
        authorUid = uid,
        senderId = uid,
        senderName = "Тестер",
        ciphertext = "Живёт дольше",
        encrypted = false,
        selfDestructSec = 300,
        destructAtMillis = realNow + 300_000L,
      ),
    )
    val normalMsg = NovaLocalOfflineStore.addMessage(
      context,
      uid,
      ChatMessage(
        id = "norm_1",
        chatId = "local_saved_$uid",
        authorUid = uid,
        senderId = uid,
        senderName = "Тестер",
        ciphertext = "Обычное сообщение",
        encrypted = false,
      ),
    )

    val expiredIds = NovaLocalOfflineStore.deleteExpiredMessages(context, uid, nowMs = futureCheckNow)
    assertTrue(expiredMsg.id in expiredIds)
    val remaining = NovaLocalOfflineStore.loadMessages(context, uid)
    assertFalse(remaining.any { it.id == expiredMsg.id })
    assertTrue(remaining.any { it.id == activeMsg.id })
    assertTrue(remaining.any { it.id == normalMsg.id })
  }

  @Test
  fun encryptedCloudBackupAndPreferencesRestoreWork() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val uid = "backup_tester_uid"
    val prefs = NovaPreferences(context)

    val ecPair = E2eeCryptoManager.generateEcIdentityKeyPair()
    prefs.restoreIdentityKeyPair(uid, ecPair.publicKeyBase64, ecPair.privateKeyBase64)
    prefs.setThemeMode(com.example.data.model.ThemeMode.LIGHT)
    prefs.setDefaultBubbleAccent(ChatBubbleAccent.GRADIENT_COSMIC)
    prefs.setChatDraft(uid, "room_backup_1", "Черновик из бэкапа")

    val snapshot = prefs.exportCloudBackupSnapshot(uid)
    assertEquals(ChatBubbleAccent.GRADIENT_COSMIC.name, snapshot.getString("defaultBubbleAccent"))
    assertTrue(snapshot.getString("draftsJson").contains("Черновик из бэкапа"))

    val bundleJson = JSONObject().apply {
      put("publicKeyBase64", ecPair.publicKeyBase64)
      put("privateKeyBase64", ecPair.privateKeyBase64)
      put("settings", snapshot)
    }.toString()

    val archiveBytes = E2eeCryptoManager.encryptCloudBackupBundle(
      bundleJson = bundleJson,
      passphrase = "secret-backup-pass",
      scopeUid = uid,
      iterations = 10_000,
    )
    val decryptedJson = E2eeCryptoManager.decryptCloudBackupBundle(
      archiveBytes = archiveBytes,
      passphrase = "secret-backup-pass",
    )
    assertEquals(bundleJson, decryptedJson)

    var wrongPassFailed = false
    try {
      E2eeCryptoManager.decryptCloudBackupBundle(archiveBytes, "wrong-pass")
    } catch (_: IllegalArgumentException) {
      wrongPassFailed = true
    }
    assertTrue(wrongPassFailed)

    // Mutate settings and verify restore brings them back
    prefs.setDefaultBubbleAccent(ChatBubbleAccent.DEFAULT)
    prefs.setChatDraft(uid, "room_backup_1", "")
    val restoredObj = JSONObject(decryptedJson)
    prefs.restoreCloudBackupSnapshot(uid, restoredObj.getJSONObject("settings"))
    prefs.restoreIdentityKeyPair(
      uid = uid,
      publicKeyBase64 = restoredObj.getString("publicKeyBase64"),
      privateKeyBase64 = restoredObj.getString("privateKeyBase64"),
    )
    assertEquals(ChatBubbleAccent.GRADIENT_COSMIC, prefs.settingsFlow.first().defaultBubbleAccent)
    assertEquals("Черновик из бэкапа", prefs.chatDraftsFlow(uid).first()["room_backup_1"])
    val (_, restoredPriv) = prefs.ensureIdentityKeyPair(uid)
    assertEquals(ecPair.privateKeyBase64, restoredPriv)

    val meta = CloudBackupSummary(
      createdAtMillis = 1_760_300_123_000L,
      chatCount = 4,
      messageCount = 37,
      sizeBytes = archiveBytes.size.toLong(),
      keyFingerprint = "ABCD-1234",
      storagePath = "backups/$uid/notechat_backup_v1.nvbackup",
    )
    prefs.saveCloudBackupMetadata(uid, meta)
    val loadedMeta = prefs.cloudBackupSummaryFlow(uid).first()
    assertEquals(meta, loadedMeta)

    // History cache replaceChatMessages & loadAllChatsForUser preserve selfDestruct fields
    val cachedMsg = ChatMessage(
      id = "cache_sd_1",
      chatId = "room_backup_1",
      authorUid = uid,
      senderId = uid,
      senderName = "Алиса",
      ciphertext = "Привет",
      encrypted = false,
      selfDestructSec = 60,
      destructAtMillis = 1_760_400_000_000L,
    )
    NovaLocalChatHistoryCache.clearForUser(context, uid)
    NovaLocalChatHistoryCache.replaceChatMessages(context, uid, "room_backup_1", listOf(cachedMsg))
    val allChats = NovaLocalChatHistoryCache.loadAllChatsForUser(context, uid)
    assertEquals(1, allChats["room_backup_1"]?.size)
    assertEquals(60, allChats["room_backup_1"]?.first()?.selfDestructSec)
    assertEquals(1_760_400_000_000L, allChats["room_backup_1"]?.first()?.destructAtMillis)
  }

  @Test
  fun speakAiChatGptPayloadSseAndSearchWork() {
    assertFalse(SpeakAiRepository.isOpenAiKeyConfigured(""))
    assertFalse(SpeakAiRepository.isOpenAiKeyConfigured("OPENAI_API_KEY_DEFAULT_VALUE"))
    assertTrue(SpeakAiRepository.isOpenAiKeyConfigured("sk-test-valid-key"))

    val reqJson = SpeakAiRepository.buildOpenAiChatRequestJson(
      model = SpeakAiRepository.PRIMARY_MODEL,
      historyTurns = listOf(true to "Привет", false to "Привет! Чем помочь?"),
      userPrompt = "Что на фото?",
      imageBase64Jpeg = "AAAA",
      stream = true,
    )
    val reqObj = JSONObject(reqJson)
    assertEquals("gpt-4o-mini", reqObj.getString("model"))
    assertTrue(reqObj.getBoolean("stream"))
    val msgs = reqObj.getJSONArray("messages")
    assertEquals(4, msgs.length())
    assertTrue(msgs.getJSONObject(0).getString("content").contains("SpeakAI"))
    assertTrue(msgs.getJSONObject(0).getString("content").contains("ChatGPT"))
    val userParts = msgs.getJSONObject(3).getJSONArray("content")
    assertEquals("Что на фото?", userParts.getJSONObject(0).getString("text"))
    assertEquals(
      "data:image/jpeg;base64,AAAA",
      userParts.getJSONObject(1).getJSONObject("image_url").getString("url"),
    )

    val sseLine = """data: {"id":"chatcmpl-1","choices":[{"delta":{"content":"Привет"}}]}"""
    assertEquals("Привет", SpeakAiRepository.extractDeltaFromOpenAiSseLine(sseLine))
    assertNull(SpeakAiRepository.extractDeltaFromOpenAiSseLine("data: [DONE]"))
    assertNull(SpeakAiRepository.extractDeltaFromOpenAiSseLine(": ping"))

    val speakAiPreset = AVATAR_PRESETS.firstOrNull { it.id == "zavqon_ai" }
    assertNotNull(speakAiPreset)
    assertEquals("SpeakAI", speakAiPreset!!.label)

    val aiRoom = ChatRoom(
      id = "ai_zavqon_u1",
      chatType = ChatType.AI.name,
      title = "SpeakAI",
      description = "ChatGPT-ассистент Notechat",
      memberUids = listOf("u1"),
    )
    assertEquals("SpeakAI", ChatType.AI.labelRu)
    assertEquals(1, NovaSearchMatcher.filterChats(listOf(aiRoom), emptyMap(), "u1", "SpeakAI").size)
    assertEquals(1, NovaSearchMatcher.filterChats(listOf(aiRoom), emptyMap(), "u1", "Zawqon").size)
    assertEquals(1, NovaSearchMatcher.filterChats(listOf(aiRoom), emptyMap(), "u1", "Zavqon").size)
  }

  @Test
  fun profileCityBirthdayCompletenessAndDirectChatHubPreferencesWork() = runBlocking {
    val emptyProfile = DirectoryProfile(
      userId = "u1",
      novaId = "ID-100100",
      displayName = "",
      avatarPreset = "nova_cyan",
    )
    assertEquals("", emptyProfile.city)
    assertEquals("", emptyProfile.birthday)
    assertEquals(0, emptyProfile.profileCompletenessPercent())

    val fullProfile = DirectoryProfile(
      userId = "u1",
      novaId = "ID-100100",
      displayName = "Алиса",
      username = "alice_dev",
      bio = "Android инженер",
      customStatus = "В потоке",
      roleBadge = "Creator",
      city = "Москва",
      birthday = "14.05",
      avatarPreset = "cyber_fox",
    )
    assertEquals(100, fullProfile.profileCompletenessPercent())

    val context = ApplicationProvider.getApplicationContext<Context>()
    val uid = "direct_hub_tester"
    val prefs = NovaPreferences(context)
    prefs.setDefaultBubbleShape(ChatBubbleShapeStyle.SOFT)
    prefs.setDefaultDirectSelfDestructSec(30)
    prefs.setDirectContactAlias(uid, "peer_bob", "Боб (работа)")
    prefs.setPeerNote(uid, "peer_bob", "Договорились о релизе")

    val loadedSettings = prefs.settingsFlow.first()
    assertEquals(ChatBubbleShapeStyle.SOFT, loadedSettings.defaultBubbleShape)
    assertEquals(30, loadedSettings.defaultDirectSelfDestructSec)
    assertEquals("Боб (работа)", prefs.directAliasesFlow(uid).first()["peer_bob"])
    assertEquals("Договорились о релизе", prefs.peerNotesFlow(uid).first()["peer_bob"])

    val snapshot = prefs.exportCloudBackupSnapshot(uid)
    assertEquals(ChatBubbleShapeStyle.SOFT.name, snapshot.getString("defaultBubbleShape"))
    assertEquals(30, snapshot.getInt("defaultDirectSelfDestructSec"))
    assertTrue(snapshot.getString("directAliasesJson").contains("Боб (работа)"))
    assertTrue(snapshot.getString("peerNotesJson").contains("Договорились о релизе"))

    prefs.resetAppearanceDefaults()
    val resetSettings = prefs.settingsFlow.first()
    assertEquals(ChatBubbleShapeStyle.ROUNDED, resetSettings.defaultBubbleShape)
    assertEquals(ChatBubbleAccent.DEFAULT, resetSettings.defaultBubbleAccent)
    assertEquals(1.0f, resetSettings.messageFontScale, 0.001f)

    prefs.restoreCloudBackupSnapshot(uid, snapshot)
    assertEquals(ChatBubbleShapeStyle.SOFT, prefs.settingsFlow.first().defaultBubbleShape)
    assertEquals(30, prefs.settingsFlow.first().defaultDirectSelfDestructSec)

    val dmRoom = ChatRoom(
      id = "dm_alice_bob",
      chatType = ChatType.DIRECT.name,
      title = "Robert",
      memberUids = listOf("alice", "peer_bob"),
    )
    assertEquals(
      "Боб (работа)",
      resolveChatDisplayTitle(dmRoom, fullProfile, myDisplayName = "Алиса", aliasOverride = "Боб (работа)"),
    )

    val safetyFromAlice = computeMutualSafetyNumber(
      myUid = "alice",
      myPubKey = "PUB_ALICE_123",
      peerUid = "peer_bob",
      peerPubKey = "PUB_BOB_456",
      roomId = "dm_alice_bob",
      fallbackFingerprint = "FP-99",
    )
    val safetyFromBob = computeMutualSafetyNumber(
      myUid = "peer_bob",
      myPubKey = "PUB_BOB_456",
      peerUid = "alice",
      peerPubKey = "PUB_ALICE_123",
      roomId = "dm_alice_bob",
      fallbackFingerprint = "FP-99",
    )
    assertEquals(safetyFromAlice, safetyFromBob)
    assertEquals(9, safetyFromAlice.split(" ").size)
  }

  @Test
  fun customGradientAndImageWallpaperCodecAndPreferencesRoundTripWork(): Unit = runBlocking {
    val startArgb = 0xFF0A2E4DL
    val endArgb = 0xFF1F7A8CL
    val encoded = ChatWallpaperResolver.encodeCustomGradient(startArgb, endArgb, direction = 3)
    assertTrue(encoded.length <= 40)
    assertTrue(ChatWallpaperResolver.isCustomGradientRaw(encoded))
    assertFalse(ChatWallpaperResolver.isSolidColorRaw(encoded))
    assertFalse(ChatWallpaperResolver.isCustomImageRaw(encoded))

    val parsed = ChatWallpaperResolver.parseCustomGradient(encoded)
    assertEquals(CustomGradientSpec(startArgb = startArgb, endArgb = endArgb, direction = 3), parsed)

    // Direction clamping & malformed safety
    val clamped = ChatWallpaperResolver.encodeCustomGradient(startArgb, endArgb, direction = 99)
    assertEquals(3, ChatWallpaperResolver.parseCustomGradient(clamped)?.direction)
    assertNull(ChatWallpaperResolver.parseCustomGradient("GRAD:#ZZZZZZ-#111111:0"))
    assertNull(ChatWallpaperResolver.parseCustomGradient("SOLID:#112233"))

    // Resolve colors & custom image tokens
    assertEquals(
      startArgb to endArgb,
      ChatWallpaperResolver.resolveBackgroundColors(encoded, defaultTheme = ChatWallpaperTheme.DEFAULT, isDarkTheme = true),
    )
    val imgToken = ChatWallpaperResolver.encodeCustomImageToken("chat_bg")
    assertEquals("IMG:chat_bg", imgToken)
    assertTrue(ChatWallpaperResolver.isCustomImageRaw(imgToken))
    assertEquals("chat_bg", ChatWallpaperResolver.parseCustomImageToken(imgToken))

    // Extended customization enums
    assertEquals(ChatWallpaperPattern.WAVES, ChatWallpaperPattern.fromRaw("WAVES"))
    assertEquals(ChatWallpaperPattern.HEXAGON, ChatWallpaperPattern.fromRaw("HEXAGON"))
    assertEquals(ChatWallpaperPattern.STARS, ChatWallpaperPattern.fromRaw("STARS"))
    assertEquals(ChatBubbleAccent.GRADIENT_MIDNIGHT, ChatBubbleAccent.fromRaw("GRADIENT_MIDNIGHT"))
    assertEquals(ChatBubbleAccent.GRADIENT_TOXIC_MINT, ChatBubbleAccent.fromRaw("GRADIENT_TOXIC_MINT"))
    assertEquals(ChatBubbleShapeStyle.PILL, ChatBubbleShapeStyle.fromRaw("PILL"))
    assertEquals(MessengerAccentPalette.EMERALD_MATRIX, MessengerAccentPalette.fromRaw("EMERALD_MATRIX"))
    assertEquals(AvatarCornerStyle.SQUIRCLE, AvatarCornerStyle.fromRaw("SQUIRCLE"))

    // Preferences persistence, backup snapshot, reset, and image import/clear
    val context = ApplicationProvider.getApplicationContext<Context>()
    val uid = "wallpaper_studio_tester"
    val prefs = NovaPreferences(context)

    prefs.setDefaultWallpaperRaw(encoded)
    prefs.setDefaultWallpaperDimPercent(45)
    prefs.setDefaultBubbleTransparency(true)
    prefs.setMessengerAccent(MessengerAccentPalette.EMERALD_MATRIX)
    prefs.setAvatarCornerStyle(AvatarCornerStyle.SQUIRCLE)

    val loaded = prefs.settingsFlow.first()
    assertEquals(encoded, loaded.defaultWallpaperRaw)
    assertEquals(45, loaded.defaultWallpaperDimPercent)
    assertTrue(loaded.defaultBubbleTransparency)
    assertEquals(MessengerAccentPalette.EMERALD_MATRIX, loaded.messengerAccent)
    assertEquals(AvatarCornerStyle.SQUIRCLE, loaded.avatarCornerStyle)

    val tempImageFile = File(context.cacheDir, "test_custom_wallpaper.jpg")
    val bmp = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888)
    bmp.eraseColor(0xFF1E3A5F.toInt())
    tempImageFile.outputStream().use { out ->
      bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
    }
    bmp.recycle()

    val importedGlobalOk = prefs.setDefaultWallpaperImageFromUri(Uri.fromFile(tempImageFile))
    assertTrue(importedGlobalOk)
    val importedGlobalPath = prefs.settingsFlow.first().defaultWallpaperImagePath
    assertTrue(importedGlobalPath.isNotBlank())
    assertTrue(File(importedGlobalPath).exists())
    assertEquals(ChatWallpaperResolver.GLOBAL_IMAGE_TOKEN, prefs.settingsFlow.first().defaultWallpaperRaw)

    val importedChatOk = prefs.setChatWallpaperImageFromUri(uid = uid, chatId = "room_42", uri = Uri.fromFile(tempImageFile))
    assertTrue(importedChatOk)
    val importedChatPath = prefs.chatWallpaperImagesFlow(uid).first()["room_42"].orEmpty()
    assertTrue(importedChatPath.isNotBlank())
    assertTrue(File(importedChatPath).exists())

    // Restore default gradient before snapshot test
    prefs.setDefaultWallpaperRaw(encoded)
    val snapshot = prefs.exportCloudBackupSnapshot(uid)
    assertEquals(encoded, snapshot.getString("defaultWallpaperRaw"))
    assertEquals(45, snapshot.getInt("defaultWallpaperDimPercent"))
    assertTrue(snapshot.getBoolean("defaultBubbleTransparency"))
    assertEquals(MessengerAccentPalette.EMERALD_MATRIX.name, snapshot.getString("messengerAccent"))
    assertEquals(AvatarCornerStyle.SQUIRCLE.name, snapshot.getString("avatarCornerStyle"))

    prefs.resetAppearanceDefaults()
    val reset = prefs.settingsFlow.first()
    assertEquals(ChatWallpaperTheme.DEFAULT.name, reset.defaultWallpaperRaw)
    assertEquals(25, reset.defaultWallpaperDimPercent)
    assertFalse(reset.defaultBubbleTransparency)
    assertEquals(MessengerAccentPalette.CYBER_CYAN, reset.messengerAccent)
    assertEquals(AvatarCornerStyle.CIRCLE, reset.avatarCornerStyle)

    prefs.restoreCloudBackupSnapshot(uid, snapshot)
    val restored = prefs.settingsFlow.first()
    assertEquals(encoded, restored.defaultWallpaperRaw)
    assertEquals(45, restored.defaultWallpaperDimPercent)
    assertTrue(restored.defaultBubbleTransparency)
    assertEquals(MessengerAccentPalette.EMERALD_MATRIX, restored.messengerAccent)
    assertEquals(AvatarCornerStyle.SQUIRCLE, restored.avatarCornerStyle)

    prefs.clearDefaultWallpaperImage()
    prefs.clearChatWallpaperImage(uid, "room_42")
    assertFalse(File(importedGlobalPath).exists())
    assertFalse(File(importedChatPath).exists())
    tempImageFile.delete()
  }

  @Test
  fun storiesContactVisibilityGroupingAndTwentyFourHourTtlWork() {
    val nowMs = 1_780_000_000_000L
    val myUid = "u_me"
    val contacts = setOf("u_friend_unviewed", "u_friend_viewed")

    val myStory = UserStatusStory(
      id = "st_me",
      authorUid = myUid,
      authorName = "Я",
      text = "Работаю",
      createdAt = Timestamp(Date(nowMs - 60_000L)),
      expiresAtMillis = nowMs + StoryStatusResolver.STORY_TTL_MILLIS - 60_000L,
    )
    val friendUnviewed1 = UserStatusStory(
      id = "st_f1",
      authorUid = "u_friend_unviewed",
      authorName = "Алиса",
      text = "Утренний кофе",
      createdAt = Timestamp(Date(nowMs - 120_000L)),
      expiresAtMillis = nowMs + 10_000_000L,
      viewedBy = emptyList(),
    )
    val friendUnviewed2 = UserStatusStory(
      id = "st_f2",
      authorUid = "u_friend_unviewed",
      authorName = "Алиса",
      text = "В пути",
      imageUrl = "https://example.com/story.jpg",
      createdAt = Timestamp(Date(nowMs - 30_000L)),
      expiresAtMillis = nowMs + 20_000_000L,
      viewedBy = emptyList(),
    )
    val friendViewed = UserStatusStory(
      id = "st_fv",
      authorUid = "u_friend_viewed",
      authorName = "Борис",
      text = "Уже видели",
      createdAt = Timestamp(Date(nowMs - 10_000L)),
      expiresAtMillis = nowMs + 3_600_000L * 5,
      viewedBy = listOf(myUid),
    )
    val strangerStory = UserStatusStory(
      id = "st_stranger",
      authorUid = "u_stranger",
      authorName = "Незнакомец",
      text = "Скрыто от неконтактов",
      createdAt = Timestamp(Date(nowMs - 10_000L)),
      expiresAtMillis = nowMs + 10_000_000L,
    )
    val expiredStory = UserStatusStory(
      id = "st_expired",
      authorUid = "u_friend_unviewed",
      authorName = "Алиса",
      text = "Истекла 24ч",
      createdAt = Timestamp(Date(nowMs - StoryStatusResolver.STORY_TTL_MILLIS - 5_000L)),
      expiresAtMillis = nowMs - 5_000L,
    )

    val visible = StoryStatusResolver.filterVisibleForContacts(
      stories = listOf(friendViewed, strangerStory, expiredStory, friendUnviewed2, myStory, friendUnviewed1),
      currentUserId = myUid,
      contactUids = contacts,
      nowMs = nowMs,
    )
    assertFalse(visible.any { it.id == "st_stranger" })
    assertFalse(visible.any { it.id == "st_expired" })
    assertEquals(4, visible.size)

    val groups = StoryStatusResolver.groupStoriesByAuthor(
      stories = visible,
      currentUserId = myUid,
      contactUids = contacts,
      nowMs = nowMs,
    )
    // Order: self first, then unviewed contact ("u_friend_unviewed"), then viewed contact ("u_friend_viewed")
    assertEquals(listOf(myUid, "u_friend_unviewed", "u_friend_viewed"), groups.map { it.authorUid })
    val aliceGroup = groups[1]
    assertEquals(2, aliceGroup.stories.size)
    assertTrue(aliceGroup.hasUnviewed)
    assertTrue(aliceGroup.stories.last().hasPhoto)
    assertEquals("st_f1", aliceGroup.stories.first().id)

    val borisGroup = groups[2]
    assertFalse(borisGroup.hasUnviewed)
    assertEquals("Осталось 5 ч", StoryStatusResolver.formatRemainingLabel(friendViewed.expiresAtMillis, nowMs))
  }

  @Test
  fun musicPlayerHelpersAudioAttachmentDetectionAndPersistenceWork(): Unit = runBlocking {
    // 1. Audio extension / MIME detection & artist-title parsing
    assertTrue(AudioAttachmentHelper.isAudioAttachment("application/octet-stream", "Daft Punk - Harder Better.mp3"))
    assertTrue(AudioAttachmentHelper.isAudioAttachment("audio/flac", "track.dat"))
    assertFalse(AudioAttachmentHelper.isAudioAttachment("application/pdf", "report.pdf"))

    val parsedWithArtist = AudioAttachmentHelper.parseTitleAndArtist("Linkin Park - Numb.mp3")
    assertEquals("Numb", parsedWithArtist.first)
    assertEquals("Linkin Park", parsedWithArtist.second)

    val parsedPlain = AudioAttachmentHelper.parseTitleAndArtist("instrumental_demo.ogg")
    assertEquals("instrumental demo", parsedPlain.first)
    assertEquals("Аудио из чата", parsedPlain.second)

    // 2. Speed, repeat, queue navigation & time formatting helpers
    assertEquals(1.25f, NovaMusicPlayerManager.nextPlaybackSpeed(1.0f), 0.001f)
    assertEquals(1.5f, NovaMusicPlayerManager.nextPlaybackSpeed(1.25f), 0.001f)
    assertEquals(2.0f, NovaMusicPlayerManager.nextPlaybackSpeed(1.5f), 0.001f)
    assertEquals(1.0f, NovaMusicPlayerManager.nextPlaybackSpeed(2.0f), 0.001f)
    assertEquals("1.25x", NovaMusicPlayerManager.formatSpeedLabel(1.25f))
    assertEquals("2x", NovaMusicPlayerManager.formatSpeedLabel(2.0f))

    assertEquals(MusicRepeatMode.ALL, NovaMusicPlayerManager.cycleRepeatMode(MusicRepeatMode.OFF))
    assertEquals(MusicRepeatMode.ONE, NovaMusicPlayerManager.cycleRepeatMode(MusicRepeatMode.ALL))
    assertEquals(MusicRepeatMode.OFF, NovaMusicPlayerManager.cycleRepeatMode(MusicRepeatMode.ONE))

    assertEquals(1, NovaMusicPlayerManager.nextTrackIndex(0, 3, shuffleEnabled = false, repeatMode = MusicRepeatMode.OFF))
    assertEquals(-1, NovaMusicPlayerManager.nextTrackIndex(2, 3, shuffleEnabled = false, repeatMode = MusicRepeatMode.OFF))
    assertEquals(0, NovaMusicPlayerManager.nextTrackIndex(2, 3, shuffleEnabled = false, repeatMode = MusicRepeatMode.ALL))
    assertEquals(2, NovaMusicPlayerManager.previousTrackIndex(0, 3, repeatMode = MusicRepeatMode.ALL))
    assertEquals(0, NovaMusicPlayerManager.previousTrackIndex(0, 3, repeatMode = MusicRepeatMode.OFF))
    assertEquals("3:45", NovaMusicPlayerManager.formatTrackTime(225_000L))

    // 3. Preferences persistence + backup round-trip for imported tracks, favorites & playlists
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = NovaPreferences(context)
    val uid = "music_tester_uid"

    val t1 = NovaMusicTrack(
      id = "trk_1",
      title = "Midnight City",
      artist = "M83",
      durationMs = 243_000L,
      source = MusicTrackSource.LOCAL_FILE,
      localFilePath = "",
    )
    val t2 = NovaMusicTrack(
      id = "trk_2",
      title = "Starlight",
      artist = "Muse",
      durationMs = 240_000L,
      source = MusicTrackSource.LOCAL_FILE,
      localFilePath = "",
    )

    prefs.addImportedTrack(uid, t1)
    prefs.addImportedTrack(uid, t2)
    assertEquals(listOf("trk_2", "trk_1"), prefs.musicTracksFlow(uid).first().map { it.id })

    prefs.toggleFavoriteMusicTrack(uid, "trk_1")
    assertTrue("trk_1" in prefs.favoriteMusicTrackIdsFlow(uid).first())

    val playlist = prefs.createMusicPlaylist(uid, "Ночная дорога", listOf("trk_1"))
    assertNotNull(playlist)
    assertTrue(prefs.toggleTrackInPlaylist(uid, playlist!!.id, "trk_2"))
    val loadedPlaylists = prefs.musicPlaylistsFlow(uid).first()
    assertEquals(1, loadedPlaylists.size)
    assertEquals(listOf("trk_1", "trk_2"), loadedPlaylists.first().trackIds)

    val snapshot = prefs.exportCloudBackupSnapshot(uid)
    prefs.deleteMusicPlaylist(uid, playlist.id)
    prefs.toggleFavoriteMusicTrack(uid, "trk_1")
    assertTrue(prefs.musicPlaylistsFlow(uid).first().isEmpty())
    assertFalse("trk_1" in prefs.favoriteMusicTrackIdsFlow(uid).first())

    prefs.restoreCloudBackupSnapshot(uid, snapshot)
    assertTrue("trk_1" in prefs.favoriteMusicTrackIdsFlow(uid).first())
    assertEquals(1, prefs.musicPlaylistsFlow(uid).first().size)
    assertEquals("Ночная дорога", prefs.musicPlaylistsFlow(uid).first().first().name)
  }
}
