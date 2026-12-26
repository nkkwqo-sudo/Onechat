package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppMode
import com.example.data.model.AudioAttachmentHelper
import com.example.data.model.AvatarCornerStyle
import com.example.data.model.BubbleTailStyle
import com.example.data.model.ChatBubbleAccent
import com.example.data.model.ChatBubbleShapeStyle
import com.example.data.model.ChatFolder
import com.example.data.model.ChatNotificationAlertProfile
import com.example.data.model.ChatType
import com.example.data.model.ChatWallpaperPattern
import com.example.data.model.ChatWallpaperResolver
import com.example.data.model.ChatWallpaperTheme
import com.example.data.model.CloudBackupSummary
import com.example.data.model.CustomStickerItem
import com.example.data.model.CustomStickerPack
import com.example.data.model.DeviceAccountRecord
import com.example.data.model.MessengerAccentPalette
import com.example.data.model.MusicPlaylist
import com.example.data.model.MusicTrackSource
import com.example.data.model.NotificationAlertTone
import com.example.data.model.NovaAppFont
import com.example.data.model.NovaAppLanguage
import com.example.data.model.NovaMusicTrack
import com.example.data.model.PrivacyAudience
import com.example.data.model.ScheduledMessageTask
import com.example.data.model.ThemeMode
import com.example.data.model.VibrationPatternPreset
import com.example.data.model.decodePortableFavoriteStickersJson
import com.example.data.model.encodePortableFavoriteStickersJson
import com.example.performance.NovaPerfMode
import com.example.performance.NovaPerformanceOptimizer
import com.example.security.E2eeCryptoManager
import com.example.ui.components.NovaGlassNeonColor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.SecureRandom
import java.util.UUID

private val Context.novaDataStore: DataStore<Preferences> by preferencesDataStore(name = "nova_settings")

val DEFAULT_INSTALLED_STICKER_PACK_IDS: Set<String> = setOf("MASCOT_NOVA", "REACTIONS", "TECH_WORK", "MOOD_NOTES")

@Immutable
data class NovaSettingsState(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val appMode: AppMode = AppMode.STANDARD,
  val passwordVerified: Boolean = false,
  val passcodeEnabled: Boolean = false,
  val passcodeHash: String = "",
  val passcodeSalt: String = "",
  val biometricEnabled: Boolean = false,
  val lockTimeoutSeconds: Int = 0,
  val notificationsEnabled: Boolean = true,
  val messageSoundsEnabled: Boolean = true,
  val vibrateEnabled: Boolean = true,
  val hideNotificationPreview: Boolean = false,
  val compactMessages: Boolean = false,
  val messageFontScale: Float = 1.0f,
  val sendByEnter: Boolean = false,
  val readReceiptsEnabled: Boolean = true,
  val typingIndicatorsEnabled: Boolean = true,
  val allowIncomingCalls: Boolean = true,
  val lastSeenVisibility: PrivacyAudience = PrivacyAudience.EVERYONE,
  val groupInvitePolicy: PrivacyAudience = PrivacyAudience.EVERYONE,
  val autoCacheMedia: Boolean = true,
  val customNovaId: String = "",
  val hasSeenWelcomeCard: Boolean = false,
  val ecPublicKey: String = "",
  val ecPrivateKey: String = "",
  val perfMode: NovaPerfMode = NovaPerfMode.AUTO,
  val glassBlurIntensityDp: Float = 18f,
  val glassNeonColor: NovaGlassNeonColor = NovaGlassNeonColor.ADAPTIVE,
  val encryptMessagesEnabled: Boolean = false,
  val quickReactionEmoji: String = "❤️",
  val defaultWallpaperTheme: ChatWallpaperTheme = ChatWallpaperTheme.DEFAULT,
  val defaultWallpaperRaw: String = ChatWallpaperTheme.DEFAULT.name,
  val defaultWallpaperImagePath: String = "",
  val defaultWallpaperDimPercent: Int = 25,
  val defaultBubbleTransparency: Boolean = false,
  val defaultWallpaperPattern: ChatWallpaperPattern = ChatWallpaperPattern.NONE,
  val defaultBubbleAccent: ChatBubbleAccent = ChatBubbleAccent.DEFAULT,
  val defaultBubbleShape: ChatBubbleShapeStyle = ChatBubbleShapeStyle.ROUNDED,
  val defaultBubbleCornerRadiusDp: Int = 18,
  val defaultBubbleTailStyle: BubbleTailStyle = BubbleTailStyle.CLASSIC_DROP,
  val defaultBubbleGradientAngleDeg: Int = 135,
  val defaultDirectSelfDestructSec: Int = 0,
  val messengerAccent: MessengerAccentPalette = MessengerAccentPalette.CYBER_CYAN,
  val appFont: NovaAppFont = NovaAppFont.DEFAULT,
  val avatarCornerStyle: AvatarCornerStyle = AvatarCornerStyle.CIRCLE,
  val uiAnimationsEnabled: Boolean = true,
  val animatedAvatarsEnabled: Boolean = true,
  val autoPlayGifs: Boolean = true,
  val hapticFeedbackEnabled: Boolean = true,
  val showTimestampsSeconds: Boolean = false,
  val linkPreviewsEnabled: Boolean = true,
  val updateNotificationsEnabled: Boolean = true,
  val secretChatScreenProtection: Boolean = true,
  val dndEnabled: Boolean = false,
  val quietHoursEnabled: Boolean = false,
  val quietHoursStartMinute: Int = 23 * 60,
  val quietHoursEndMinute: Int = 8 * 60,
  val notificationCooldownSec: Int = 3,
  val liquidGlassEnabled: Boolean = true,
  val shareListeningStatus: Boolean = true,
  val appLanguage: NovaAppLanguage = NovaAppLanguage.RUSSIAN,
  val translationLanguage: NovaAppLanguage = NovaAppLanguage.RUSSIAN,
  val voiceTranscriptionLanguage: NovaAppLanguage = NovaAppLanguage.RUSSIAN,
  val autoTranslateIncomingMessages: Boolean = false,
  val liteResourceMode: Boolean = false,
  val showStoriesStrip: Boolean = true,
  val showGamesTab: Boolean = true,
  val showMusicPlayerFeature: Boolean = true,
  val consolePasswordHash: String = "",
  val consolePasswordSalt: String = "",
) {
  val hasConsolePassword: Boolean
    get() = true

  val effectiveConsolePasswordSalt: String
    get() = consolePasswordSalt.ifBlank { DEFAULT_CONSOLE_SALT }

  val effectiveConsolePasswordHash: String
    get() = consolePasswordHash.ifBlank { DEFAULT_CONSOLE_HASH }

  companion object {
    const val DEFAULT_CONSOLE_SALT = "d4a5e88735b93b9a836ceceb22878290"
    const val DEFAULT_CONSOLE_HASH = "b9d204d747df39ca6e60f622310dbf23c1f9202eef5a751f9a32471ed9466ddf"
  }

  val effectiveDefaultWallpaperRaw: String
    get() = defaultWallpaperRaw.trim().ifBlank { defaultWallpaperTheme.name }

  fun quietHoursRangeLabelRu(): String {
    fun fmt(totalMin: Int): String {
      val clamped = ((totalMin % 1440) + 1440) % 1440
      val h = clamped / 60
      val m = clamped % 60
      return String.format(java.util.Locale.US, "%02d:%02d", h, m)
    }
    return "${fmt(quietHoursStartMinute)} – ${fmt(quietHoursEndMinute)}"
  }
}

data class AuthBootstrapState(
  val activeLocalUid: String? = null,
  val deviceAccounts: List<DeviceAccountRecord> = emptyList(),
  val pendingGoogleLinkLocalUid: String? = null,
  val loaded: Boolean = false,
)

data class NovaRootBootstrapState(
  val settings: NovaSettingsState = NovaSettingsState(),
  val auth: AuthBootstrapState = AuthBootstrapState(),
  val loaded: Boolean = false,
)

@Immutable
data class ProfileAppearancePrefs(
  val bannerPreset: String? = null,
  val avatarAnimation: String? = null,
  val avatarPreset: String? = null,
)

class NovaPreferences(context: Context) {
  private val appContext = context.applicationContext

  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val APP_MODE = stringPreferencesKey("app_mode")
    val PASSWORD_VERIFIED = booleanPreferencesKey("password_verified")
    val PASSCODE_ENABLED = booleanPreferencesKey("passcode_enabled")
    val PASSCODE_HASH = stringPreferencesKey("passcode_hash")
    val PASSCODE_SALT = stringPreferencesKey("passcode_salt")
    val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
    val LOCK_TIMEOUT_SEC = intPreferencesKey("lock_timeout_sec")
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val MESSAGE_SOUNDS_ENABLED = booleanPreferencesKey("message_sounds_enabled")
    val VIBRATE_ENABLED = booleanPreferencesKey("vibrate_enabled")
    val HIDE_NOTIFICATION_PREVIEW = booleanPreferencesKey("hide_notification_preview")
    val COMPACT_MESSAGES = booleanPreferencesKey("compact_messages")
    val MESSAGE_FONT_SCALE = floatPreferencesKey("message_font_scale")
    val SEND_BY_ENTER = booleanPreferencesKey("send_by_enter")
    val READ_RECEIPTS_ENABLED = booleanPreferencesKey("read_receipts_enabled")
    val TYPING_INDICATORS_ENABLED = booleanPreferencesKey("typing_indicators_enabled")
    val ALLOW_INCOMING_CALLS = booleanPreferencesKey("allow_incoming_calls")
    val LAST_SEEN_VISIBILITY = stringPreferencesKey("last_seen_visibility")
    val GROUP_INVITE_POLICY = stringPreferencesKey("group_invite_policy")
    val AUTO_CACHE_MEDIA = booleanPreferencesKey("auto_cache_media")
    val CUSTOM_NOVA_ID = stringPreferencesKey("custom_nova_id")
    val EC_PUBLIC_KEY = stringPreferencesKey("ec_public_key")
    val EC_PRIVATE_KEY = stringPreferencesKey("ec_private_key")
    val EC_KEY_OWNER_UID = stringPreferencesKey("ec_key_owner_uid")
    val PERF_MODE = stringPreferencesKey("perf_mode")
    val GLASS_BLUR_INTENSITY_DP = floatPreferencesKey("glass_blur_intensity_dp")
    val GLASS_NEON_COLOR = stringPreferencesKey("glass_neon_color")
    val LIQUID_GLASS_ENABLED = booleanPreferencesKey("liquid_glass_enabled")
    val SHARE_LISTENING_STATUS = booleanPreferencesKey("share_listening_status")
    val APP_LANGUAGE = stringPreferencesKey("app_language")
    val TRANSLATION_LANGUAGE = stringPreferencesKey("translation_language")
    val VOICE_TRANSCRIPTION_LANGUAGE = stringPreferencesKey("voice_transcription_language")
    val AUTO_TRANSLATE_INCOMING = booleanPreferencesKey("auto_translate_incoming_messages")
    val LITE_RESOURCE_MODE = booleanPreferencesKey("lite_resource_mode")
    val SHOW_STORIES_STRIP = booleanPreferencesKey("show_stories_strip")
    val SHOW_GAMES_TAB = booleanPreferencesKey("show_games_tab")
    val SHOW_MUSIC_PLAYER_FEATURE = booleanPreferencesKey("show_music_player_feature")
    val CONSOLE_PASSWORD_HASH = stringPreferencesKey("console_password_hash")
    val CONSOLE_PASSWORD_SALT = stringPreferencesKey("console_password_salt")
    val DEVICE_ACCOUNTS_JSON = stringPreferencesKey("device_accounts_json")
    val PENDING_REG_LOGIN = stringPreferencesKey("pending_reg_login")
    val PENDING_REG_SALT = stringPreferencesKey("pending_reg_salt")
    val PENDING_REG_HASH = stringPreferencesKey("pending_reg_hash")
    val ACTIVE_AUTH_INTENT = stringPreferencesKey("active_auth_intent")
    val ENCRYPT_MESSAGES_ENABLED = booleanPreferencesKey("encrypt_messages_enabled")
    val QUICK_REACTION_EMOJI = stringPreferencesKey("quick_reaction_emoji")
    val DEFAULT_WALLPAPER_THEME = stringPreferencesKey("default_wallpaper_theme")
    val DEFAULT_WALLPAPER_RAW = stringPreferencesKey("default_wallpaper_raw")
    val DEFAULT_WALLPAPER_IMAGE_PATH = stringPreferencesKey("default_wallpaper_image_path")
    val DEFAULT_WALLPAPER_DIM_PERCENT = intPreferencesKey("default_wallpaper_dim_percent")
    val DEFAULT_BUBBLE_TRANSPARENCY = booleanPreferencesKey("default_bubble_transparency")
    val DEFAULT_WALLPAPER_PATTERN = stringPreferencesKey("default_wallpaper_pattern")
    val DEFAULT_BUBBLE_ACCENT = stringPreferencesKey("default_bubble_accent")
    val DEFAULT_BUBBLE_SHAPE = stringPreferencesKey("default_bubble_shape")
    val DEFAULT_BUBBLE_CORNER_RADIUS_DP = intPreferencesKey("default_bubble_corner_radius_dp")
    val DEFAULT_BUBBLE_TAIL_STYLE = stringPreferencesKey("default_bubble_tail_style")
    val DEFAULT_BUBBLE_GRADIENT_ANGLE_DEG = intPreferencesKey("default_bubble_gradient_angle_deg")
    val DEFAULT_DIRECT_SELF_DESTRUCT_SEC = intPreferencesKey("default_direct_self_destruct_sec")
    val MESSENGER_ACCENT = stringPreferencesKey("messenger_accent")
    val APP_FONT = stringPreferencesKey("app_font")
    val AVATAR_CORNER_STYLE = stringPreferencesKey("avatar_corner_style")
    val UI_ANIMATIONS_ENABLED = booleanPreferencesKey("ui_animations_enabled")
    val ANIMATED_AVATARS_ENABLED = booleanPreferencesKey("animated_avatars_enabled")
    val AUTO_PLAY_GIFS = booleanPreferencesKey("auto_play_gifs")
    val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
    val SHOW_TIMESTAMPS_SECONDS = booleanPreferencesKey("show_timestamps_seconds")
    val LINK_PREVIEWS_ENABLED = booleanPreferencesKey("link_previews_enabled")
    val UPDATE_NOTIFICATIONS_ENABLED = booleanPreferencesKey("update_notifications_enabled")
    val SECRET_CHAT_SCREEN_PROTECTION = booleanPreferencesKey("secret_chat_screen_protection")
    val DND_ENABLED = booleanPreferencesKey("dnd_enabled")
    val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
    val QUIET_HOURS_START_MIN = intPreferencesKey("quiet_hours_start_min")
    val QUIET_HOURS_END_MIN = intPreferencesKey("quiet_hours_end_min")
    val NOTIFICATION_COOLDOWN_SEC = intPreferencesKey("notification_cooldown_sec")
    val ACTIVE_LOCAL_UID = stringPreferencesKey("active_local_uid")
    val PENDING_GOOGLE_LINK_LOCAL_UID = stringPreferencesKey("pending_google_link_local_uid")

    fun ecPublicKeyForUid(uid: String) = stringPreferencesKey("ec_public_key_$uid")
    fun ecPrivateKeyForUid(uid: String) = stringPreferencesKey("ec_private_key_$uid")
    fun legacyChatsClearedV2(uid: String) = booleanPreferencesKey("legacy_chats_cleared_v2_$uid")
    fun chatDraftsJson(uid: String) = stringPreferencesKey("chat_drafts_json_${uid.ifBlank { "default" }}")
    fun archivedChatsJson(uid: String) = stringPreferencesKey("archived_chats_json_${uid.ifBlank { "default" }}")
    fun pinnedChatsJson(uid: String) = stringPreferencesKey("pinned_chats_json_${uid.ifBlank { "default" }}")
    fun installedStickerPacksJson(uid: String) = stringPreferencesKey("installed_sticker_packs_json_${uid.ifBlank { "default" }}")
    fun installedStoragePacksJson(uid: String) = stringPreferencesKey("installed_storage_packs_json_${uid.ifBlank { "default" }}")
    fun customStickerPacksJson(uid: String) = stringPreferencesKey("custom_sticker_packs_json_${uid.ifBlank { "default" }}")
    fun favoriteCustomStickersJson(uid: String) = stringPreferencesKey("favorite_custom_stickers_json_${uid.ifBlank { "default" }}")
    fun stickerAutoBackupEnabled(uid: String) = booleanPreferencesKey("sticker_auto_backup_enabled_${uid.ifBlank { "default" }}")
    fun stickerLastBackupAtMs(uid: String) = longPreferencesKey("sticker_last_backup_at_ms_${uid.ifBlank { "default" }}")
    fun stickerCloudPackCount(uid: String) = intPreferencesKey("sticker_cloud_pack_count_${uid.ifBlank { "default" }}")
    fun chatFoldersJson(uid: String) = stringPreferencesKey("chat_folders_json_${uid.ifBlank { "default" }}")
    fun lockedChatsJson(uid: String) = stringPreferencesKey("locked_chats_json_${uid.ifBlank { "default" }}")
    fun scheduledMessagesJson(uid: String) = stringPreferencesKey("scheduled_messages_json_${uid.ifBlank { "default" }}")
    fun profileBannerPreset(uid: String) = stringPreferencesKey("profile_banner_preset_${uid.ifBlank { "default" }}")
    fun profileAvatarAnimation(uid: String) = stringPreferencesKey("profile_avatar_animation_${uid.ifBlank { "default" }}")
    fun profileAvatarPreset(uid: String) = stringPreferencesKey("profile_avatar_preset_${uid.ifBlank { "default" }}")
    fun cloudBackupMetaJson(uid: String) = stringPreferencesKey("cloud_backup_meta_${uid.ifBlank { "default" }}")
    fun directAliasesJson(uid: String) = stringPreferencesKey("direct_aliases_json_${uid.ifBlank { "default" }}")
    fun peerNotesJson(uid: String) = stringPreferencesKey("peer_notes_json_${uid.ifBlank { "default" }}")
    fun chatWallpaperImagesJson(uid: String) = stringPreferencesKey("chat_wallpaper_images_json_${uid.ifBlank { "default" }}")
    fun musicTracksJson(uid: String) = stringPreferencesKey("music_tracks_json_${uid.ifBlank { "default" }}")
    fun musicPlaylistsJson(uid: String) = stringPreferencesKey("music_playlists_json_${uid.ifBlank { "default" }}")
    fun musicFavoritesJson(uid: String) = stringPreferencesKey("music_favorites_json_${uid.ifBlank { "default" }}")
    fun recentSearchesJson(uid: String) = stringPreferencesKey("recent_searches_json_${uid.ifBlank { "default" }}")
    fun recentGifsJson(uid: String) = stringPreferencesKey("recent_gifs_json_${uid.ifBlank { "default" }}")
    fun miniGameBestScoresJson(uid: String) = stringPreferencesKey("minigame_best_scores_json_${uid.ifBlank { "default" }}")
    fun profileInterestsJson(uid: String) = stringPreferencesKey("profile_interests_json_${uid.ifBlank { "default" }}")
    fun chatSelfDestructTimersJson(uid: String) = stringPreferencesKey("chat_self_destruct_timers_json_${uid.ifBlank { "default" }}")
    fun chatAlertProfilesJson(uid: String) = stringPreferencesKey("chat_alert_profiles_json_${uid.ifBlank { "default" }}")
  }

  private fun decodeSettings(prefs: Preferences): NovaSettingsState {
      val legacyTheme = ChatWallpaperTheme.fromRaw(prefs[Keys.DEFAULT_WALLPAPER_THEME])
      val rawWallpaper = prefs[Keys.DEFAULT_WALLPAPER_RAW]?.trim()?.ifBlank { legacyTheme.name } ?: legacyTheme.name
      val imgPath = prefs[Keys.DEFAULT_WALLPAPER_IMAGE_PATH].orEmpty()
      val autoWeakDefaults = prefs[Keys.LITE_RESOURCE_MODE] == null &&
        !Build.FINGERPRINT.equals("robolectric", ignoreCase = true) &&
        NovaPerformanceOptimizer.isVeryWeakDevice(appContext)
      val effectiveLiteMode = prefs[Keys.LITE_RESOURCE_MODE] ?: autoWeakDefaults
      return NovaSettingsState(
        themeMode = ThemeMode.fromRaw(prefs[Keys.THEME_MODE]),
        appMode = AppMode.fromRaw(prefs[Keys.APP_MODE]),
        passwordVerified = prefs[Keys.PASSWORD_VERIFIED] ?: false,
        passcodeEnabled = prefs[Keys.PASSCODE_ENABLED] ?: false,
        passcodeHash = prefs[Keys.PASSCODE_HASH] ?: "",
        passcodeSalt = prefs[Keys.PASSCODE_SALT] ?: "",
        biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
        lockTimeoutSeconds = prefs[Keys.LOCK_TIMEOUT_SEC] ?: 0,
        notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
        messageSoundsEnabled = prefs[Keys.MESSAGE_SOUNDS_ENABLED] ?: true,
        vibrateEnabled = prefs[Keys.VIBRATE_ENABLED] ?: true,
        hideNotificationPreview = prefs[Keys.HIDE_NOTIFICATION_PREVIEW] ?: false,
        compactMessages = prefs[Keys.COMPACT_MESSAGES] ?: autoWeakDefaults,
        messageFontScale = (prefs[Keys.MESSAGE_FONT_SCALE] ?: 1.0f).coerceIn(0.80f, 1.50f),
        sendByEnter = prefs[Keys.SEND_BY_ENTER] ?: false,
        readReceiptsEnabled = prefs[Keys.READ_RECEIPTS_ENABLED] ?: true,
        typingIndicatorsEnabled = prefs[Keys.TYPING_INDICATORS_ENABLED] ?: true,
        allowIncomingCalls = prefs[Keys.ALLOW_INCOMING_CALLS] ?: true,
        lastSeenVisibility = PrivacyAudience.fromRaw(prefs[Keys.LAST_SEEN_VISIBILITY]),
        groupInvitePolicy = PrivacyAudience.fromRaw(prefs[Keys.GROUP_INVITE_POLICY]),
        autoCacheMedia = prefs[Keys.AUTO_CACHE_MEDIA] ?: !autoWeakDefaults,
        customNovaId = prefs[Keys.CUSTOM_NOVA_ID] ?: "",
        hasSeenWelcomeCard = true,
        ecPublicKey = prefs[Keys.EC_PUBLIC_KEY] ?: "",
        ecPrivateKey = run {
          val rawPriv = prefs[Keys.EC_PRIVATE_KEY] ?: ""
          val owner = prefs[Keys.EC_KEY_OWNER_UID] ?: prefs[Keys.ACTIVE_LOCAL_UID] ?: ""
          if (rawPriv.isBlank() || E2eeCryptoManager.isSessionVaultLocked()) ""
          else E2eeCryptoManager.unsealIdentityPrivateKey(rawPriv, owner)
        },
        perfMode = if (prefs[Keys.PERF_MODE] != null) NovaPerfMode.fromRaw(prefs[Keys.PERF_MODE]) else if (autoWeakDefaults) NovaPerfMode.ECO else NovaPerfMode.AUTO,
        glassBlurIntensityDp = (prefs[Keys.GLASS_BLUR_INTENSITY_DP] ?: 18f).coerceIn(0f, 32f),
        glassNeonColor = NovaGlassNeonColor.fromRaw(prefs[Keys.GLASS_NEON_COLOR]),
        encryptMessagesEnabled = prefs[Keys.ENCRYPT_MESSAGES_ENABLED] ?: false,
        quickReactionEmoji = prefs[Keys.QUICK_REACTION_EMOJI]?.takeIf { it.isNotBlank() } ?: "❤️",
        defaultWallpaperTheme = legacyTheme,
        defaultWallpaperRaw = rawWallpaper,
        defaultWallpaperImagePath = imgPath,
        defaultWallpaperDimPercent = (prefs[Keys.DEFAULT_WALLPAPER_DIM_PERCENT] ?: 25).coerceIn(0, 75),
        defaultBubbleTransparency = prefs[Keys.DEFAULT_BUBBLE_TRANSPARENCY] ?: false,
        defaultWallpaperPattern = ChatWallpaperPattern.fromRaw(prefs[Keys.DEFAULT_WALLPAPER_PATTERN]),
        defaultBubbleAccent = ChatBubbleAccent.fromRaw(prefs[Keys.DEFAULT_BUBBLE_ACCENT]),
        defaultBubbleShape = ChatBubbleShapeStyle.fromRaw(prefs[Keys.DEFAULT_BUBBLE_SHAPE]),
        defaultBubbleCornerRadiusDp = (prefs[Keys.DEFAULT_BUBBLE_CORNER_RADIUS_DP] ?: ChatBubbleShapeStyle.fromRaw(prefs[Keys.DEFAULT_BUBBLE_SHAPE]).outerDp).coerceIn(6, 28),
        defaultBubbleTailStyle = BubbleTailStyle.fromRaw(prefs[Keys.DEFAULT_BUBBLE_TAIL_STYLE]),
        defaultBubbleGradientAngleDeg = (prefs[Keys.DEFAULT_BUBBLE_GRADIENT_ANGLE_DEG] ?: 135).coerceIn(0, 315),
        defaultDirectSelfDestructSec = (prefs[Keys.DEFAULT_DIRECT_SELF_DESTRUCT_SEC] ?: 0).coerceIn(0, 604_800),
        messengerAccent = MessengerAccentPalette.fromRaw(prefs[Keys.MESSENGER_ACCENT]),
        appFont = NovaAppFont.fromRaw(prefs[Keys.APP_FONT]),
        avatarCornerStyle = AvatarCornerStyle.fromRaw(prefs[Keys.AVATAR_CORNER_STYLE]),
        uiAnimationsEnabled = prefs[Keys.UI_ANIMATIONS_ENABLED] ?: !autoWeakDefaults,
        animatedAvatarsEnabled = prefs[Keys.ANIMATED_AVATARS_ENABLED] ?: !autoWeakDefaults,
        autoPlayGifs = prefs[Keys.AUTO_PLAY_GIFS] ?: !autoWeakDefaults,
        hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK_ENABLED] ?: true,
        showTimestampsSeconds = prefs[Keys.SHOW_TIMESTAMPS_SECONDS] ?: false,
        linkPreviewsEnabled = prefs[Keys.LINK_PREVIEWS_ENABLED] ?: !autoWeakDefaults,
        updateNotificationsEnabled = prefs[Keys.UPDATE_NOTIFICATIONS_ENABLED] ?: true,
        secretChatScreenProtection = prefs[Keys.SECRET_CHAT_SCREEN_PROTECTION] ?: true,
        dndEnabled = prefs[Keys.DND_ENABLED] ?: false,
        quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: false,
        quietHoursStartMinute = (prefs[Keys.QUIET_HOURS_START_MIN] ?: (23 * 60)).coerceIn(0, 1439),
        quietHoursEndMinute = (prefs[Keys.QUIET_HOURS_END_MIN] ?: (8 * 60)).coerceIn(0, 1439),
        notificationCooldownSec = (prefs[Keys.NOTIFICATION_COOLDOWN_SEC] ?: 3).coerceIn(0, 120),
        liquidGlassEnabled = prefs[Keys.LIQUID_GLASS_ENABLED] ?: !autoWeakDefaults,
        shareListeningStatus = prefs[Keys.SHARE_LISTENING_STATUS] ?: true,
        appLanguage = NovaAppLanguage.fromRaw(prefs[Keys.APP_LANGUAGE]),
        translationLanguage = NovaAppLanguage.fromRaw(prefs[Keys.TRANSLATION_LANGUAGE] ?: prefs[Keys.APP_LANGUAGE]),
        voiceTranscriptionLanguage = NovaAppLanguage.fromRaw(prefs[Keys.VOICE_TRANSCRIPTION_LANGUAGE] ?: prefs[Keys.APP_LANGUAGE]),
        autoTranslateIncomingMessages = prefs[Keys.AUTO_TRANSLATE_INCOMING] ?: false,
        liteResourceMode = effectiveLiteMode,
        showStoriesStrip = prefs[Keys.SHOW_STORIES_STRIP] ?: true,
        showGamesTab = prefs[Keys.SHOW_GAMES_TAB] ?: true,
        showMusicPlayerFeature = prefs[Keys.SHOW_MUSIC_PLAYER_FEATURE] ?: true,
        consolePasswordHash = prefs[Keys.CONSOLE_PASSWORD_HASH] ?: "",
        consolePasswordSalt = prefs[Keys.CONSOLE_PASSWORD_SALT] ?: "",
      )
    }

  private fun decodeAuthBootstrap(prefs: Preferences): AuthBootstrapState =
    AuthBootstrapState(
      activeLocalUid = prefs[Keys.ACTIVE_LOCAL_UID]?.takeIf { it.isNotBlank() },
      deviceAccounts = decodeAccounts(prefs[Keys.DEVICE_ACCOUNTS_JSON].orEmpty()),
      pendingGoogleLinkLocalUid = prefs[Keys.PENDING_GOOGLE_LINK_LOCAL_UID]?.takeIf { it.isNotBlank() },
      loaded = true,
    )

  val rootBootstrapFlow: Flow<NovaRootBootstrapState> =
    appContext.novaDataStore.data.map { prefs ->
      NovaRootBootstrapState(
        settings = decodeSettings(prefs),
        auth = decodeAuthBootstrap(prefs),
        loaded = true,
      )
    }

  val settingsFlow: Flow<NovaSettingsState> =
    appContext.novaDataStore.data.map { prefs -> decodeSettings(prefs) }

  val activeLocalUidFlow: Flow<String?> =
    appContext.novaDataStore.data.map { prefs ->
      prefs[Keys.ACTIVE_LOCAL_UID]?.takeIf { it.isNotBlank() }
    }

  val authBootstrapFlow: Flow<AuthBootstrapState> =
    appContext.novaDataStore.data.map { prefs -> decodeAuthBootstrap(prefs) }

  fun archivedChatIdsFlow(uid: String): Flow<Set<String>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeStringSet(prefs[Keys.archivedChatsJson(uid)].orEmpty())
    }

  suspend fun setChatArchivedLocal(uid: String, chatId: String, archived: Boolean) {
    if (uid.isBlank() || chatId.isBlank()) return
    appContext.novaDataStore.edit { prefs ->
      val current = decodeStringSet(prefs[Keys.archivedChatsJson(uid)].orEmpty()).toMutableSet()
      if (archived) current.add(chatId) else current.remove(chatId)
      if (current.isEmpty()) {
        prefs.remove(Keys.archivedChatsJson(uid))
      } else {
        prefs[Keys.archivedChatsJson(uid)] = encodeStringSet(current)
      }
    }
  }

  fun pinnedChatIdsFlow(uid: String): Flow<List<String>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeStringList(prefs[Keys.pinnedChatsJson(uid)].orEmpty())
    }

  suspend fun togglePinnedChat(uid: String, chatId: String): Boolean {
    if (uid.isBlank() || chatId.isBlank()) return false
    var nowPinned = false
    appContext.novaDataStore.edit { prefs ->
      val current = decodeStringList(prefs[Keys.pinnedChatsJson(uid)].orEmpty()).toMutableList()
      if (chatId in current) {
        current.removeAll { it == chatId }
        nowPinned = false
      } else {
        current.add(0, chatId)
        nowPinned = true
      }
      val bounded = current.distinct().take(20)
      if (bounded.isEmpty()) {
        prefs.remove(Keys.pinnedChatsJson(uid))
      } else {
        prefs[Keys.pinnedChatsJson(uid)] = encodeStringList(bounded)
      }
    }
    return nowPinned
  }

  fun profileAppearanceFlow(uid: String): Flow<ProfileAppearancePrefs> =
    appContext.novaDataStore.data.map { prefs ->
      val scopeUid = uid.ifBlank { "default" }
      ProfileAppearancePrefs(
        bannerPreset = prefs[Keys.profileBannerPreset(scopeUid)],
        avatarAnimation = prefs[Keys.profileAvatarAnimation(scopeUid)],
        avatarPreset = prefs[Keys.profileAvatarPreset(scopeUid)],
      )
    }

  suspend fun saveProfileAppearance(
    uid: String,
    bannerPreset: String? = null,
    avatarAnimation: String? = null,
    avatarPreset: String? = null,
  ) {
    val scopeUid = uid.ifBlank { "default" }
    appContext.novaDataStore.edit { prefs ->
      bannerPreset?.takeIf { it.isNotBlank() }?.let {
        prefs[Keys.profileBannerPreset(scopeUid)] = it.take(64)
      }
      avatarAnimation?.takeIf { it.isNotBlank() }?.let {
        prefs[Keys.profileAvatarAnimation(scopeUid)] = it.take(40)
      }
      avatarPreset?.takeIf { it.isNotBlank() }?.let {
        prefs[Keys.profileAvatarPreset(scopeUid)] = it.take(64)
      }
    }
  }

  fun chatFoldersFlow(uid: String): Flow<List<ChatFolder>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeChatFolders(prefs[Keys.chatFoldersJson(uid)].orEmpty())
    }

  suspend fun saveChatFolder(uid: String, folder: ChatFolder) {
    val scopeUid = uid.ifBlank { "default" }
    val cleanName = folder.name.trim().take(28)
    if (folder.id.isBlank() || cleanName.isBlank()) return
    val sanitized = folder.copy(
      name = cleanName,
      emoji = folder.emoji.trim().take(6).ifBlank { "📁" },
    )
    appContext.novaDataStore.edit { prefs ->
      val current = decodeChatFolders(prefs[Keys.chatFoldersJson(scopeUid)].orEmpty()).toMutableList()
      val idx = current.indexOfFirst { it.id == sanitized.id }
      if (idx >= 0) {
        current[idx] = sanitized
      } else {
        current.add(sanitized)
      }
      prefs[Keys.chatFoldersJson(scopeUid)] = encodeChatFolders(current.take(20))
    }
  }

  suspend fun deleteChatFolder(uid: String, folderId: String) {
    val scopeUid = uid.ifBlank { "default" }
    if (folderId.isBlank()) return
    appContext.novaDataStore.edit { prefs ->
      val next = decodeChatFolders(prefs[Keys.chatFoldersJson(scopeUid)].orEmpty())
        .filterNot { it.id == folderId }
      if (next.isEmpty()) {
        prefs.remove(Keys.chatFoldersJson(scopeUid))
      } else {
        prefs[Keys.chatFoldersJson(scopeUid)] = encodeChatFolders(next)
      }
    }
  }

  suspend fun toggleChatInFolder(uid: String, folderId: String, chatId: String): Boolean {
    val scopeUid = uid.ifBlank { "default" }
    if (folderId.isBlank() || chatId.isBlank()) return false
    var added = false
    appContext.novaDataStore.edit { prefs ->
      val current = decodeChatFolders(prefs[Keys.chatFoldersJson(scopeUid)].orEmpty()).toMutableList()
      val idx = current.indexOfFirst { it.id == folderId }
      if (idx >= 0) {
        val existing = current[idx]
        val nextIds = if (chatId in existing.chatIds) {
          added = false
          existing.chatIds - chatId
        } else {
          added = true
          existing.chatIds + chatId
        }
        current[idx] = existing.copy(chatIds = nextIds)
        prefs[Keys.chatFoldersJson(scopeUid)] = encodeChatFolders(current)
      }
    }
    return added
  }

  fun lockedChatIdsFlow(uid: String): Flow<Set<String>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeStringSet(prefs[Keys.lockedChatsJson(uid)].orEmpty())
    }

  suspend fun setChatBiometricLocked(uid: String, chatId: String, locked: Boolean) {
    val scopeUid = uid.ifBlank { "default" }
    if (chatId.isBlank()) return
    appContext.novaDataStore.edit { prefs ->
      val current = decodeStringSet(prefs[Keys.lockedChatsJson(scopeUid)].orEmpty()).toMutableSet()
      if (locked) current.add(chatId) else current.remove(chatId)
      if (current.isEmpty()) {
        prefs.remove(Keys.lockedChatsJson(scopeUid))
      } else {
        prefs[Keys.lockedChatsJson(scopeUid)] = encodeStringSet(current)
      }
    }
  }

  fun scheduledMessagesFlow(uid: String): Flow<List<ScheduledMessageTask>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeScheduledMessages(prefs[Keys.scheduledMessagesJson(uid)].orEmpty())
        .sortedBy { it.scheduledAtMillis }
    }

  suspend fun getScheduledMessagesSnapshot(uid: String): List<ScheduledMessageTask> {
    val scopeUid = uid.ifBlank { "default" }
    val raw = appContext.novaDataStore.data.first()[Keys.scheduledMessagesJson(scopeUid)].orEmpty()
    return decodeScheduledMessages(raw).sortedBy { it.scheduledAtMillis }
  }

  suspend fun upsertScheduledMessage(uid: String, task: ScheduledMessageTask) {
    val scopeUid = uid.ifBlank { "default" }
    if (task.id.isBlank() || task.chatId.isBlank() || task.text.isBlank()) return
    appContext.novaDataStore.edit { prefs ->
      val current = decodeScheduledMessages(prefs[Keys.scheduledMessagesJson(scopeUid)].orEmpty())
        .filterNot { it.id == task.id }
        .toMutableList()
      current.add(task)
      prefs[Keys.scheduledMessagesJson(scopeUid)] = encodeScheduledMessages(
        current.sortedBy { it.scheduledAtMillis }.take(50),
      )
    }
  }

  suspend fun removeScheduledMessage(uid: String, taskId: String) {
    val scopeUid = uid.ifBlank { "default" }
    if (taskId.isBlank()) return
    appContext.novaDataStore.edit { prefs ->
      val next = decodeScheduledMessages(prefs[Keys.scheduledMessagesJson(scopeUid)].orEmpty())
        .filterNot { it.id == taskId }
      if (next.isEmpty()) {
        prefs.remove(Keys.scheduledMessagesJson(scopeUid))
      } else {
        prefs[Keys.scheduledMessagesJson(scopeUid)] = encodeScheduledMessages(next)
      }
    }
  }

  fun installedStickerPackIdsFlow(uid: String): Flow<Set<String>> =
    appContext.novaDataStore.data.map { prefs ->
      val raw = prefs[Keys.installedStickerPacksJson(uid)]
      if (raw == null) DEFAULT_INSTALLED_STICKER_PACK_IDS else decodeStringSet(raw)
    }

  suspend fun setStickerPackInstalled(uid: String, packId: String, installed: Boolean) {
    if (packId.isBlank()) return
    val scopeUid = uid.ifBlank { "default" }
    appContext.novaDataStore.edit { prefs ->
      val raw = prefs[Keys.installedStickerPacksJson(scopeUid)]
      val current = if (raw == null) {
        DEFAULT_INSTALLED_STICKER_PACK_IDS.toMutableSet()
      } else {
        decodeStringSet(raw).toMutableSet()
      }
      if (installed) current.add(packId) else current.remove(packId)
      prefs[Keys.installedStickerPacksJson(scopeUid)] = encodeStringSet(current)
    }
  }

  fun installedStoragePackIdsFlow(uid: String): Flow<Set<String>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeStringSet(prefs[Keys.installedStoragePacksJson(uid)].orEmpty())
    }

  suspend fun setStoragePackInstalled(uid: String, packId: String, installed: Boolean) {
    if (packId.isBlank()) return
    val scopeUid = uid.ifBlank { "default" }
    appContext.novaDataStore.edit { prefs ->
      val current = decodeStringSet(prefs[Keys.installedStoragePacksJson(scopeUid)].orEmpty()).toMutableSet()
      if (installed) current.add(packId) else current.remove(packId)
      if (current.isEmpty()) {
        prefs.remove(Keys.installedStoragePacksJson(scopeUid))
      } else {
        prefs[Keys.installedStoragePacksJson(scopeUid)] = encodeStringSet(current)
      }
    }
  }

  fun customStickerPacksFlow(uid: String): Flow<List<CustomStickerPack>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeCustomStickerPacks(prefs[Keys.customStickerPacksJson(uid)].orEmpty())
    }

  suspend fun saveCustomStickerPack(uid: String, pack: CustomStickerPack) {
    val scopeUid = uid.ifBlank { "default" }
    if (pack.id.isBlank() || pack.title.isBlank()) return
    appContext.novaDataStore.edit { prefs ->
      val current = decodeCustomStickerPacks(prefs[Keys.customStickerPacksJson(scopeUid)].orEmpty()).toMutableList()
      val idx = current.indexOfFirst { it.id == pack.id }
      if (idx >= 0) {
        current[idx] = pack
      } else {
        current.add(0, pack)
      }
      prefs[Keys.customStickerPacksJson(scopeUid)] = encodeCustomStickerPacks(current.take(24))
    }
  }

  suspend fun addStickerToCustomPack(uid: String, packId: String, sticker: CustomStickerItem) {
    val scopeUid = uid.ifBlank { "default" }
    if (packId.isBlank() || sticker.id.isBlank()) return
    appContext.novaDataStore.edit { prefs ->
      val current = decodeCustomStickerPacks(prefs[Keys.customStickerPacksJson(scopeUid)].orEmpty()).toMutableList()
      val idx = current.indexOfFirst { it.id == packId }
      if (idx >= 0) {
        val pack = current[idx]
        val nextStickers = (pack.stickers.filterNot { it.id == sticker.id } + sticker).take(32)
        current[idx] = pack.copy(stickers = nextStickers)
        prefs[Keys.customStickerPacksJson(scopeUid)] = encodeCustomStickerPacks(current)
      }
    }
  }

  suspend fun deleteCustomStickerPack(uid: String, packId: String) {
    val scopeUid = uid.ifBlank { "default" }
    if (packId.isBlank()) return
    appContext.novaDataStore.edit { prefs ->
      val current = decodeCustomStickerPacks(prefs[Keys.customStickerPacksJson(scopeUid)].orEmpty())
        .filterNot { it.id == packId }
      if (current.isEmpty()) {
        prefs.remove(Keys.customStickerPacksJson(scopeUid))
      } else {
        prefs[Keys.customStickerPacksJson(scopeUid)] = encodeCustomStickerPacks(current)
      }
    }
  }

  fun favoriteCustomStickersFlow(uid: String): Flow<List<CustomStickerItem>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeCustomStickerItemsList(prefs[Keys.favoriteCustomStickersJson(uid)].orEmpty())
    }

  suspend fun toggleFavoriteCustomSticker(uid: String, item: CustomStickerItem): Boolean {
    val scopeUid = uid.ifBlank { "default" }
    if (item.id.isBlank()) return false
    var added = false
    appContext.novaDataStore.edit { prefs ->
      val current = decodeCustomStickerItemsList(prefs[Keys.favoriteCustomStickersJson(scopeUid)].orEmpty())
        .toMutableList()
      val existingIdx = current.indexOfFirst { it.id == item.id }
      if (existingIdx >= 0) {
        current.removeAt(existingIdx)
        added = false
      } else {
        current.add(0, item)
        added = true
      }
      val bounded = current.distinctBy { it.id }.take(64)
      if (bounded.isEmpty()) {
        prefs.remove(Keys.favoriteCustomStickersJson(scopeUid))
      } else {
        prefs[Keys.favoriteCustomStickersJson(scopeUid)] = encodeCustomStickerItemsList(bounded)
      }
    }
    return added
  }

  suspend fun replaceFavoriteCustomStickers(uid: String, items: List<CustomStickerItem>) {
    val scopeUid = uid.ifBlank { "default" }
    val bounded = items.filter { it.id.isNotBlank() }.distinctBy { it.id }.take(64)
    appContext.novaDataStore.edit { prefs ->
      if (bounded.isEmpty()) {
        prefs.remove(Keys.favoriteCustomStickersJson(scopeUid))
      } else {
        prefs[Keys.favoriteCustomStickersJson(scopeUid)] = encodeCustomStickerItemsList(bounded)
      }
    }
  }

  fun stickerAutoBackupEnabledFlow(uid: String): Flow<Boolean> =
    appContext.novaDataStore.data.map { prefs ->
      prefs[Keys.stickerAutoBackupEnabled(uid)] ?: false
    }

  suspend fun setStickerAutoBackupEnabled(uid: String, enabled: Boolean) {
    val scopeUid = uid.ifBlank { "default" }
    appContext.novaDataStore.edit { prefs ->
      prefs[Keys.stickerAutoBackupEnabled(scopeUid)] = enabled
    }
  }

  fun stickerLastBackupAtMsFlow(uid: String): Flow<Long> =
    appContext.novaDataStore.data.map { prefs ->
      prefs[Keys.stickerLastBackupAtMs(uid)] ?: 0L
    }

  suspend fun setStickerLastBackupAtMs(uid: String, timestampMs: Long) {
    val scopeUid = uid.ifBlank { "default" }
    appContext.novaDataStore.edit { prefs ->
      prefs[Keys.stickerLastBackupAtMs(scopeUid)] = timestampMs.coerceAtLeast(0L)
    }
  }

  fun stickerCloudPackCountFlow(uid: String): Flow<Int> =
    appContext.novaDataStore.data.map { prefs ->
      prefs[Keys.stickerCloudPackCount(uid)] ?: 0
    }

  suspend fun setStickerCloudPackCount(uid: String, count: Int) {
    val scopeUid = uid.ifBlank { "default" }
    appContext.novaDataStore.edit { prefs ->
      prefs[Keys.stickerCloudPackCount(scopeUid)] = count.coerceAtLeast(0)
    }
  }

  fun chatDraftsFlow(uid: String): Flow<Map<String, String>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeDrafts(prefs[Keys.chatDraftsJson(uid)].orEmpty())
    }

  suspend fun setChatDraft(uid: String, chatId: String, draftText: String) {
    if (uid.isBlank() || chatId.isBlank()) return
    appContext.novaDataStore.edit { prefs ->
      val current = decodeDrafts(prefs[Keys.chatDraftsJson(uid)].orEmpty()).toMutableMap()
      if (draftText.isBlank()) {
        if (current.remove(chatId) == null) return@edit
      } else {
        current.remove(chatId)
        current[chatId] = draftText.take(2000)
        while (current.size > 50) {
          val oldestKey = current.keys.firstOrNull() ?: break
          current.remove(oldestKey)
        }
      }
      if (current.isEmpty()) {
        prefs.remove(Keys.chatDraftsJson(uid))
      } else {
        prefs[Keys.chatDraftsJson(uid)] = encodeDrafts(current)
      }
    }
  }

  suspend fun ensureIdentityKeyPair(uid: String = ""): Pair<String, String> {
    val current = appContext.novaDataStore.data.first()
    val scope = uid.ifBlank { "default" }
    val scopedPub = if (uid.isNotBlank()) current[Keys.ecPublicKeyForUid(uid)] else null
    val scopedPrivStored = if (uid.isNotBlank()) current[Keys.ecPrivateKeyForUid(uid)] else null
    if (!scopedPub.isNullOrBlank() && !scopedPrivStored.isNullOrBlank()) {
      val unsealed = E2eeCryptoManager.unsealIdentityPrivateKey(scopedPrivStored, scope)
      val sealedForStorage = if (E2eeCryptoManager.isSealedPrivateKey(scopedPrivStored)) {
        scopedPrivStored
      } else {
        E2eeCryptoManager.sealIdentityPrivateKey(scopedPrivStored, scope)
      }
      appContext.novaDataStore.edit { prefs ->
        prefs[Keys.EC_PUBLIC_KEY] = scopedPub
        prefs[Keys.EC_PRIVATE_KEY] = sealedForStorage
        if (uid.isNotBlank()) {
          prefs[Keys.EC_KEY_OWNER_UID] = uid
          prefs[Keys.ecPrivateKeyForUid(uid)] = sealedForStorage
        }
      }
      return scopedPub to unsealed
    }
    val legacyOwner = current[Keys.EC_KEY_OWNER_UID].orEmpty()
    val legacyPub = current[Keys.EC_PUBLIC_KEY]
    val legacyPrivStored = current[Keys.EC_PRIVATE_KEY]
    val hasAnyScopedKeys = current.asMap().keys.any { it.name.startsWith("ec_public_key_") }
    val canAdoptLegacy = !legacyPub.isNullOrBlank() &&
      !legacyPrivStored.isNullOrBlank() &&
      ((uid.isNotBlank() && legacyOwner == uid) || (legacyOwner.isBlank() && !hasAnyScopedKeys))
    if (canAdoptLegacy) {
      val legacyPlain = E2eeCryptoManager.unsealIdentityPrivateKey(legacyPrivStored!!, legacyOwner.ifBlank { scope })
      val sealedTarget = if (legacyPlain.isNotBlank()) {
        E2eeCryptoManager.sealIdentityPrivateKey(legacyPlain, scope)
      } else {
        legacyPrivStored
      }
      if (uid.isNotBlank()) {
        appContext.novaDataStore.edit { prefs ->
          prefs[Keys.ecPublicKeyForUid(uid)] = legacyPub!!
          prefs[Keys.ecPrivateKeyForUid(uid)] = sealedTarget
          prefs[Keys.EC_PRIVATE_KEY] = sealedTarget
          prefs[Keys.EC_KEY_OWNER_UID] = uid
        }
      }
      return legacyPub!! to legacyPlain
    }
    val generated = E2eeCryptoManager.generateEcIdentityKeyPair()
    val sealedPriv = E2eeCryptoManager.sealIdentityPrivateKey(generated.privateKeyBase64, scope)
    appContext.novaDataStore.edit { prefs ->
      prefs[Keys.EC_PUBLIC_KEY] = generated.publicKeyBase64
      prefs[Keys.EC_PRIVATE_KEY] = sealedPriv
      if (uid.isNotBlank()) {
        prefs[Keys.EC_KEY_OWNER_UID] = uid
        prefs[Keys.ecPublicKeyForUid(uid)] = generated.publicKeyBase64
        prefs[Keys.ecPrivateKeyForUid(uid)] = sealedPriv
      }
    }
    return generated.publicKeyBase64 to generated.privateKeyBase64
  }

  suspend fun rotateIdentityKeyPair(uid: String = ""): String {
    val scope = uid.ifBlank { "default" }
    val generated = E2eeCryptoManager.generateEcIdentityKeyPair()
    val sealedPriv = E2eeCryptoManager.sealIdentityPrivateKey(generated.privateKeyBase64, scope)
    appContext.novaDataStore.edit { prefs ->
      prefs[Keys.EC_PUBLIC_KEY] = generated.publicKeyBase64
      prefs[Keys.EC_PRIVATE_KEY] = sealedPriv
      if (uid.isNotBlank()) {
        prefs[Keys.EC_KEY_OWNER_UID] = uid
        prefs[Keys.ecPublicKeyForUid(uid)] = generated.publicKeyBase64
        prefs[Keys.ecPrivateKeyForUid(uid)] = sealedPriv
      }
    }
    return generated.publicKeyBase64
  }

  suspend fun restoreIdentityKeyPair(
    uid: String,
    publicKeyBase64: String,
    privateKeyBase64: String,
  ): String {
    require(publicKeyBase64.isNotBlank() && privateKeyBase64.isNotBlank()) {
      "Ключи E2EE в резервной копии отсутствуют"
    }
    val scope = uid.ifBlank { "default" }
    val sealedPriv = E2eeCryptoManager.sealIdentityPrivateKey(privateKeyBase64, scope)
    appContext.novaDataStore.edit { prefs ->
      prefs[Keys.EC_PUBLIC_KEY] = publicKeyBase64
      prefs[Keys.EC_PRIVATE_KEY] = sealedPriv
      if (uid.isNotBlank()) {
        prefs[Keys.EC_KEY_OWNER_UID] = uid
        prefs[Keys.ecPublicKeyForUid(uid)] = publicKeyBase64
        prefs[Keys.ecPrivateKeyForUid(uid)] = sealedPriv
      }
    }
    return publicKeyBase64
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    appContext.novaDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setAppMode(mode: AppMode) {
    appContext.novaDataStore.edit { it[Keys.APP_MODE] = mode.name }
  }

  suspend fun setPasswordVerified(verified: Boolean) {
    appContext.novaDataStore.edit { it[Keys.PASSWORD_VERIFIED] = verified }
  }

  suspend fun setPasscode(pin: String) {
    val salt = E2eeCryptoManager.generateSaltHex()
    val hash = E2eeCryptoManager.hashPasscode(pin, salt)
    appContext.novaDataStore.edit { prefs ->
      prefs[Keys.PASSCODE_SALT] = salt
      prefs[Keys.PASSCODE_HASH] = hash
      prefs[Keys.PASSCODE_ENABLED] = true
    }
  }

  suspend fun disablePasscode() {
    appContext.novaDataStore.edit { prefs ->
      prefs[Keys.PASSCODE_ENABLED] = false
      prefs[Keys.PASSCODE_HASH] = ""
      prefs[Keys.PASSCODE_SALT] = ""
    }
  }

  suspend fun setBiometricEnabled(enabled: Boolean) {
    appContext.novaDataStore.edit { prefs ->
      prefs[Keys.BIOMETRIC_ENABLED] = enabled
    }
  }

  private fun mirrorBgPref(key: String, value: Boolean) {
    runCatching {
      appContext.getSharedPreferences("nova_bg_sync", Context.MODE_PRIVATE)
        .edit()
        .putBoolean(key, value)
        .apply()
    }
  }

  private fun mirrorBgPref(key: String, value: Int) {
    runCatching {
      appContext.getSharedPreferences("nova_bg_sync", Context.MODE_PRIVATE)
        .edit()
        .putInt(key, value)
        .apply()
    }
  }

  suspend fun setNotificationsEnabled(enabled: Boolean) {
    mirrorBgPref("pref_notifications_enabled", enabled)
    appContext.novaDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
  }

  suspend fun setMessageSoundsEnabled(enabled: Boolean) {
    mirrorBgPref("pref_message_sounds_enabled", enabled)
    appContext.novaDataStore.edit { it[Keys.MESSAGE_SOUNDS_ENABLED] = enabled }
  }

  suspend fun setCompactMessages(compact: Boolean) {
    appContext.novaDataStore.edit { it[Keys.COMPACT_MESSAGES] = compact }
  }

  suspend fun setLockTimeoutSeconds(seconds: Int) {
    appContext.novaDataStore.edit { it[Keys.LOCK_TIMEOUT_SEC] = seconds }
  }

  suspend fun setPerfMode(mode: NovaPerfMode) {
    appContext.novaDataStore.edit { it[Keys.PERF_MODE] = mode.name }
  }

  suspend fun setGlassBlurIntensityDp(dp: Float) {
    val safe = dp.coerceIn(0f, 32f)
    appContext.novaDataStore.edit { it[Keys.GLASS_BLUR_INTENSITY_DP] = safe }
  }

  suspend fun setGlassNeonColor(color: NovaGlassNeonColor) {
    appContext.novaDataStore.edit { it[Keys.GLASS_NEON_COLOR] = color.name }
  }

  suspend fun setLiquidGlassEnabled(enabled: Boolean) {
    appContext.novaDataStore.edit { it[Keys.LIQUID_GLASS_ENABLED] = enabled }
  }

  suspend fun setShareListeningStatus(enabled: Boolean) {
    appContext.novaDataStore.edit { it[Keys.SHARE_LISTENING_STATUS] = enabled }
  }

  suspend fun setAppLanguage(language: NovaAppLanguage, syncTranslationAndVoice: Boolean = true) {
    appContext.novaDataStore.edit { prefs ->
      val prevApp = NovaAppLanguage.fromRaw(prefs[Keys.APP_LANGUAGE])
      prefs[Keys.APP_LANGUAGE] = language.code
      if (syncTranslationAndVoice || prefs[Keys.TRANSLATION_LANGUAGE].isNullOrBlank() || prefs[Keys.TRANSLATION_LANGUAGE] == prevApp.code) {
        prefs[Keys.TRANSLATION_LANGUAGE] = language.code
      }
      if (syncTranslationAndVoice || prefs[Keys.VOICE_TRANSCRIPTION_LANGUAGE].isNullOrBlank() || prefs[Keys.VOICE_TRANSCRIPTION_LANGUAGE] == prevApp.code) {
        prefs[Keys.VOICE_TRANSCRIPTION_LANGUAGE] = language.code
      }
    }
  }

  suspend fun setTranslationLanguage(language: NovaAppLanguage) {
    appContext.novaDataStore.edit { it[Keys.TRANSLATION_LANGUAGE] = language.code }
  }

  suspend fun setVoiceTranscriptionLanguage(language: NovaAppLanguage) {
    appContext.novaDataStore.edit { it[Keys.VOICE_TRANSCRIPTION_LANGUAGE] = language.code }
  }

  suspend fun setAutoTranslateIncomingMessages(enabled: Boolean) {
    appContext.novaDataStore.edit { it[Keys.AUTO_TRANSLATE_INCOMING] = enabled }
  }

  suspend fun setLiteResourceMode(enabled: Boolean) {
    appContext.novaDataStore.edit { prefs ->
      prefs[Keys.LITE_RESOURCE_MODE] = enabled
      if (enabled) {
        prefs[Keys.PERF_MODE] = NovaPerfMode.ECO.name
        prefs[Keys.LIQUID_GLASS_ENABLED] = false
        prefs[Keys.UI_ANIMATIONS_ENABLED] = false
        prefs[Keys.ANIMATED_AVATARS_ENABLED] = false
        prefs[Keys.AUTO_PLAY_GIFS] = false
        prefs[Keys.AUTO_CACHE_MEDIA] = false
        prefs[Keys.LINK_PREVIEWS_ENABLED] = false
      } else {
        prefs[Keys.PERF_MODE] = NovaPerfMode.AUTO.name
        prefs[Keys.LIQUID_GLASS_ENABLED] = true
        prefs[Keys.UI_ANIMATIONS_ENABLED] = true
        prefs[Keys.ANIMATED_AVATARS_ENABLED] = true
        prefs[Keys.AUTO_PLAY_GIFS] = true
        prefs[Keys.AUTO_CACHE_MEDIA] = true
        prefs[Keys.LINK_PREVIEWS_ENABLED] = true
      }
    }
  }

  suspend fun setShowStoriesStrip(enabled: Boolean) {
    appContext.novaDataStore.edit { it[Keys.SHOW_STORIES_STRIP] = enabled }
  }

  suspend fun setShowGamesTab(enabled: Boolean) {
    appContext.novaDataStore.edit { it[Keys.SHOW_GAMES_TAB] = enabled }
  }

  suspend fun setShowMusicPlayerFeature(enabled: Boolean) {
    appContext.novaDataStore.edit { it[Keys.SHOW_MUSIC_PLAYER_FEATURE] = enabled }
  }

  suspend fun setConsolePassword(password: String) {
    val clean = password.trim()
    require(clean.length >= 4) { "Пароль должен содержать минимум 4 символа" }
    val salt = E2eeCryptoManager.generateSaltHex()
    val hash = E2eeCryptoManager.hashPasscode(clean, salt)
    appContext.novaDataStore.edit { prefs ->
      prefs[Keys.CONSOLE_PASSWORD_SALT] = salt
      prefs[Keys.CONSOLE_PASSWORD_HASH] = hash
    }
  }

  suspend fun clearConsolePassword() {
    appContext.novaDataStore.edit { prefs ->
      prefs[Keys.CONSOLE_PASSWORD_SALT] = ""
      prefs[Keys.CONSOLE_PASSWORD_HASH] = ""
    }
  }

  suspend fun setEncryptMessagesEnabled(enabled: Boolean) {
    appContext.novaDataStore.edit { it[Keys.ENCRYPT_MESSAGES_ENABLED] = enabled }
  }

  suspend fun setVibrateEnabled(enabled: Boolean) {
    mirrorBgPref("pref_vibrate_enabled", enabled)
    appContext.novaDataStore.edit { it[Keys.VIBRATE_ENABLED] = enabled }
  }

  suspend fun setHideNotificationPreview(hidden: Boolean) {
    mirrorBgPref("pref_hide_notification_preview", hidden)
    appContext.novaDataStore.edit { it[Keys.HIDE_NOTIFICATION_PREVIEW] = hidden }
  }

  suspend fun setUpdateNotificationsEnabled(enabled: Boolean) {
    mirrorBgPref("pref_update_notifications_enabled", enabled)
    appContext.novaDataStore.edit { it[Keys.UPDATE_NOTIFICATIONS_ENABLED] = enabled }
  }

  suspend fun setDndEnabled(enabled: Boolean) {
    mirrorBgPref("pref_manual_dnd_enabled", enabled)
    appContext.novaDataStore.edit { it[Keys.DND_ENABLED] = enabled }
  }

  suspend fun setQuietHoursEnabled(enabled: Boolean) {
    mirrorBgPref("pref_quiet_hours_enabled", enabled)
    appContext.novaDataStore.edit { it[Keys.QUIET_HOURS_ENABLED] = enabled }
  }

  suspend fun setQuietHoursRange(startMinute: Int, endMinute: Int) {
    val startClamped = ((startMinute % 1440) + 1440) % 1440
    val endClamped = ((endMinute % 1440) + 1440) % 1440
    mirrorBgPref("pref_quiet_hours_start_min", startClamped)
    mirrorBgPref("pref_quiet_hours_end_min", endClamped)
    appContext.novaDataStore.edit {
      it[Keys.QUIET_HOURS_START_MIN] = startClamped
      it[Keys.QUIET_HOURS_END_MIN] = endClamped
    }
  }

  suspend fun setNotificationCooldownSec(seconds: Int) {
    val clamped = seconds.coerceIn(0, 120)
    mirrorBgPref("pref_notification_cooldown_sec", clamped)
    appContext.novaDataStore.edit { it[Keys.NOTIFICATION_COOLDOWN_SEC] = clamped }
  }

  suspend fun setMessageFontScale(scale: Float) {
    appContext.novaDataStore.edit { it[Keys.MESSAGE_FONT_SCALE] = scale.coerceIn(0.80f, 1.50f) }
  }

  suspend fun setSendByEnter(enabled: Boolean) {
    appContext.novaDataStore.edit { it[Keys.SEND_BY_ENTER] = enabled }
  }

  suspend fun setReadReceiptsEnabled(enabled: Boolean) {
    appContext.novaDataStore.edit { it[Keys.READ_RECEIPTS_ENABLED] = enabled }
  }

  suspend fun setTypingIndicatorsEnabled(enabled: Boolean) {
    appContext.novaDataStore.edit { it[Keys.TYPING_INDICATORS_ENABLED] = enabled }
  }

  suspend fun setAllowIncomingCalls(allowed: Boolean) {
    appContext.novaDataStore.edit { it[Keys.ALLOW_INCOMING_CALLS] = allowed }
  }

  suspend fun setLastSeenVisibility(audience: PrivacyAudience) {
    appContext.novaDataStore.edit { it[Keys.LAST_SEEN_VISIBILITY] = audience.name }
  }

  suspend fun setGroupInvitePolicy(audience: PrivacyAudience) {
    appContext.novaDataStore.edit { it[Keys.GROUP_INVITE_POLICY] = audience.name }
  }

  suspend fun setAutoCacheMedia(enabled: Boolean) {
    appContext.novaDataStore.edit { it[Keys.AUTO_CACHE_MEDIA] = enabled }
  }

  suspend fun setQuickReactionEmoji(emoji: String) {
    val clean = emoji.trim().take(8).ifEmpty { "❤️" }
    appContext.novaDataStore.edit { it[Keys.QUICK_REACTION_EMOJI] = clean }
  }

  suspend fun setDefaultWallpaperTheme(theme: ChatWallpaperTheme) {
    appContext.novaDataStore.edit {
      it[Keys.DEFAULT_WALLPAPER_THEME] = theme.name
      it[Keys.DEFAULT_WALLPAPER_RAW] = theme.name
    }
  }

  suspend fun setDefaultWallpaperRaw(raw: String) {
    val clean = raw.trim().ifBlank { ChatWallpaperTheme.DEFAULT.name }.take(40)
    appContext.novaDataStore.edit {
      it[Keys.DEFAULT_WALLPAPER_RAW] = clean
      it[Keys.DEFAULT_WALLPAPER_THEME] = ChatWallpaperTheme.fromRaw(clean).name
    }
  }

  suspend fun setDefaultWallpaperDimPercent(percent: Int) {
    appContext.novaDataStore.edit { it[Keys.DEFAULT_WALLPAPER_DIM_PERCENT] = percent.coerceIn(0, 75) }
  }

  suspend fun setDefaultBubbleTransparency(enabled: Boolean) {
    appContext.novaDataStore.edit { it[Keys.DEFAULT_BUBBLE_TRANSPARENCY] = enabled }
  }

  suspend fun setMessengerAccent(palette: MessengerAccentPalette) {
    appContext.novaDataStore.edit { it[Keys.MESSENGER_ACCENT] = palette.name }
  }

  suspend fun setAppFont(font: NovaAppFont) {
    appContext.novaDataStore.edit { it[Keys.APP_FONT] = font.name }
  }

  suspend fun setAvatarCornerStyle(style: AvatarCornerStyle) {
    appContext.novaDataStore.edit { it[Keys.AVATAR_CORNER_STYLE] = style.name }
  }

  suspend fun setDefaultWallpaperImageFromUri(uri: Uri): Boolean {
    val importedPath = importWallpaperImageFromUri(uri, "global_bg") ?: return false
    var previousPath = ""
    appContext.novaDataStore.edit { prefs ->
      previousPath = prefs[Keys.DEFAULT_WALLPAPER_IMAGE_PATH].orEmpty()
      prefs[Keys.DEFAULT_WALLPAPER_IMAGE_PATH] = importedPath
      prefs[Keys.DEFAULT_WALLPAPER_RAW] = ChatWallpaperResolver.GLOBAL_IMAGE_TOKEN
      prefs[Keys.DEFAULT_WALLPAPER_THEME] = ChatWallpaperTheme.DEFAULT.name
    }
    if (previousPath.isNotBlank() && previousPath != importedPath) {
      runCatching { File(previousPath).delete() }
    }
    return true
  }

  suspend fun clearDefaultWallpaperImage() {
    var previousPath = ""
    appContext.novaDataStore.edit { prefs ->
      previousPath = prefs[Keys.DEFAULT_WALLPAPER_IMAGE_PATH].orEmpty()
      prefs.remove(Keys.DEFAULT_WALLPAPER_IMAGE_PATH)
      val currentRaw = prefs[Keys.DEFAULT_WALLPAPER_RAW].orEmpty()
      if (ChatWallpaperResolver.isCustomImageRaw(currentRaw)) {
        val fallbackTheme = ChatWallpaperTheme.fromRaw(prefs[Keys.DEFAULT_WALLPAPER_THEME]).name
        prefs[Keys.DEFAULT_WALLPAPER_RAW] = fallbackTheme
      }
    }
    if (previousPath.isNotBlank()) {
      runCatching { File(previousPath).delete() }
    }
  }

  fun chatWallpaperImagesFlow(uid: String): Flow<Map<String, String>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeDrafts(prefs[Keys.chatWallpaperImagesJson(uid)].orEmpty())
    }

  suspend fun setChatWallpaperImageFromUri(uid: String, chatId: String, uri: Uri): Boolean {
    if (chatId.isBlank()) return false
    val scope = uid.ifBlank { "default" }
    val safeTag = chatId.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24)
    val importedPath = importWallpaperImageFromUri(uri, "chat_$safeTag") ?: return false
    var oldPath = ""
    appContext.novaDataStore.edit { prefs ->
      val current = decodeDrafts(prefs[Keys.chatWallpaperImagesJson(scope)].orEmpty()).toMutableMap()
      oldPath = current[chatId].orEmpty()
      current[chatId] = importedPath
      prefs[Keys.chatWallpaperImagesJson(scope)] = encodeDrafts(current)
    }
    if (oldPath.isNotBlank() && oldPath != importedPath) {
      runCatching { File(oldPath).delete() }
    }
    return true
  }

  suspend fun clearChatWallpaperImage(uid: String, chatId: String) {
    if (chatId.isBlank()) return
    val scope = uid.ifBlank { "default" }
    var oldPath = ""
    appContext.novaDataStore.edit { prefs ->
      val current = decodeDrafts(prefs[Keys.chatWallpaperImagesJson(scope)].orEmpty()).toMutableMap()
      oldPath = current.remove(chatId).orEmpty()
      if (current.isEmpty()) {
        prefs.remove(Keys.chatWallpaperImagesJson(scope))
      } else {
        prefs[Keys.chatWallpaperImagesJson(scope)] = encodeDrafts(current)
      }
    }
    if (oldPath.isNotBlank()) {
      runCatching { File(oldPath).delete() }
    }
  }

  private fun importWallpaperImageFromUri(uri: Uri, prefix: String): String? = runCatching {
    val resolver = appContext.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, bounds)
    }
    val maxSide = 1600
    var sample = 1
    if (bounds.outWidth > maxSide || bounds.outHeight > maxSide) {
      val halfW = bounds.outWidth / 2
      val halfH = bounds.outHeight / 2
      while ((halfW / sample) >= maxSide && (halfH / sample) >= maxSide) {
        sample *= 2
      }
    }
    val opts = BitmapFactory.Options().apply {
      inSampleSize = sample
      inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val decoded = resolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, opts)
    } ?: return null

    val dir = File(appContext.filesDir, "wallpapers").apply { mkdirs() }
    val outFile = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
    FileOutputStream(outFile).use { fos ->
      decoded.compress(Bitmap.CompressFormat.JPEG, 88, fos)
    }
    decoded.recycle()
    outFile.absolutePath
  }.getOrNull()

  suspend fun setDefaultWallpaperPattern(pattern: ChatWallpaperPattern) {
    appContext.novaDataStore.edit { it[Keys.DEFAULT_WALLPAPER_PATTERN] = pattern.name }
  }

  suspend fun setDefaultBubbleAccent(accent: ChatBubbleAccent) {
    appContext.novaDataStore.edit { it[Keys.DEFAULT_BUBBLE_ACCENT] = accent.name }
  }

  suspend fun setDefaultBubbleShape(shape: ChatBubbleShapeStyle) {
    appContext.novaDataStore.edit {
      it[Keys.DEFAULT_BUBBLE_SHAPE] = shape.name
      it[Keys.DEFAULT_BUBBLE_CORNER_RADIUS_DP] = shape.outerDp
    }
  }

  suspend fun setDefaultBubbleCornerRadiusDp(radiusDp: Int) {
    appContext.novaDataStore.edit { it[Keys.DEFAULT_BUBBLE_CORNER_RADIUS_DP] = radiusDp.coerceIn(6, 28) }
  }

  suspend fun setDefaultBubbleTailStyle(tailStyle: BubbleTailStyle) {
    appContext.novaDataStore.edit { it[Keys.DEFAULT_BUBBLE_TAIL_STYLE] = tailStyle.name }
  }

  suspend fun setDefaultBubbleGradientAngleDeg(angleDeg: Int) {
    appContext.novaDataStore.edit { it[Keys.DEFAULT_BUBBLE_GRADIENT_ANGLE_DEG] = angleDeg.coerceIn(0, 315) }
  }

  suspend fun setDefaultDirectSelfDestructSec(seconds: Int) {
    appContext.novaDataStore.edit { it[Keys.DEFAULT_DIRECT_SELF_DESTRUCT_SEC] = seconds.coerceIn(0, 604_800) }
  }

  suspend fun setSecretChatScreenProtection(enabled: Boolean) {
    appContext.novaDataStore.edit { it[Keys.SECRET_CHAT_SCREEN_PROTECTION] = enabled }
  }

  fun chatSelfDestructTimersFlow(uid: String): Flow<Map<String, Int>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeIntMap(prefs[Keys.chatSelfDestructTimersJson(uid)].orEmpty())
    }

  suspend fun setChatSelfDestructTimer(uid: String, chatId: String, seconds: Int) {
    if (chatId.isBlank()) return
    val scope = uid.ifBlank { "default" }
    val sanitized = seconds.coerceIn(0, 604_800)
    appContext.novaDataStore.edit { prefs ->
      val current = decodeIntMap(prefs[Keys.chatSelfDestructTimersJson(scope)].orEmpty()).toMutableMap()
      if (sanitized == 0) {
        current[chatId] = 0
      } else {
        current[chatId] = sanitized
      }
      prefs[Keys.chatSelfDestructTimersJson(scope)] = encodeIntMap(current)
    }
  }

  private fun decodeIntMap(raw: String): Map<String, Int> {
    if (raw.isBlank()) return emptyMap()
    return runCatching {
      val obj = JSONObject(raw)
      buildMap {
        obj.keys().forEach { key ->
          if (key.isNotBlank()) put(key, obj.optInt(key, 0).coerceIn(0, 604_800))
        }
      }
    }.getOrDefault(emptyMap())
  }

  private fun encodeIntMap(values: Map<String, Int>): String {
    val obj = JSONObject()
    values.forEach { (k, v) ->
      if (k.isNotBlank()) obj.put(k, v.coerceIn(0, 604_800))
    }
    return obj.toString()
  }

  fun chatAlertProfilesFlow(uid: String): Flow<Map<String, ChatNotificationAlertProfile>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeChatAlertProfiles(prefs[Keys.chatAlertProfilesJson(uid)].orEmpty())
    }

  suspend fun setChatAlertProfile(uid: String, profile: ChatNotificationAlertProfile) {
    val cleanChatId = profile.chatId.trim().take(128)
    if (cleanChatId.isBlank()) return
    val scope = uid.ifBlank { "default" }
    val normalized = profile.copy(
      chatId = cleanChatId,
      customToneUri = if (profile.tone == NotificationAlertTone.CUSTOM_URI) profile.customToneUri.take(512) else "",
      customToneTitle = if (profile.tone == NotificationAlertTone.CUSTOM_URI) profile.customToneTitle.take(80) else "",
    )
    var encodedOut = ""
    appContext.novaDataStore.edit { prefs ->
      val current = decodeChatAlertProfiles(prefs[Keys.chatAlertProfilesJson(scope)].orEmpty()).toMutableMap()
      if (!normalized.isCustomized) {
        current.remove(cleanChatId)
      } else {
        current[cleanChatId] = normalized
      }
      if (current.isEmpty()) {
        prefs.remove(Keys.chatAlertProfilesJson(scope))
        encodedOut = ""
      } else {
        encodedOut = encodeChatAlertProfiles(current)
        prefs[Keys.chatAlertProfilesJson(scope)] = encodedOut
      }
    }
    mirrorChatAlertProfilesBgPref(encodedOut)
  }

  suspend fun removeChatAlertProfile(uid: String, chatId: String) {
    if (chatId.isBlank()) return
    val scope = uid.ifBlank { "default" }
    var encodedOut = ""
    appContext.novaDataStore.edit { prefs ->
      val current = decodeChatAlertProfiles(prefs[Keys.chatAlertProfilesJson(scope)].orEmpty()).toMutableMap()
      current.remove(chatId)
      if (current.isEmpty()) {
        prefs.remove(Keys.chatAlertProfilesJson(scope))
        encodedOut = ""
      } else {
        encodedOut = encodeChatAlertProfiles(current)
        prefs[Keys.chatAlertProfilesJson(scope)] = encodedOut
      }
    }
    mirrorChatAlertProfilesBgPref(encodedOut)
  }

  private fun mirrorChatAlertProfilesBgPref(encoded: String) {
    runCatching {
      appContext.getSharedPreferences("nova_bg_sync", Context.MODE_PRIVATE)
        .edit()
        .putString("chat_alert_profiles_json", encoded)
        .apply()
    }
  }

  fun decodeChatAlertProfiles(raw: String): Map<String, ChatNotificationAlertProfile> {
    if (raw.isBlank()) return emptyMap()
    return runCatching {
      val root = JSONObject(raw)
      buildMap {
        root.keys().forEach { chatId ->
          if (chatId.isBlank()) return@forEach
          val obj = root.optJSONObject(chatId) ?: return@forEach
          val profile = ChatNotificationAlertProfile(
            chatId = chatId,
            tone = NotificationAlertTone.fromRaw(obj.optString("tone")),
            customToneUri = obj.optString("customToneUri", ""),
            customToneTitle = obj.optString("customToneTitle", ""),
            vibration = VibrationPatternPreset.fromRaw(obj.optString("vibration")),
          )
          if (profile.isCustomized) {
            put(chatId, profile)
          }
        }
      }
    }.getOrDefault(emptyMap())
  }

  private fun encodeChatAlertProfiles(values: Map<String, ChatNotificationAlertProfile>): String {
    val root = JSONObject()
    values.forEach { (chatId, profile) ->
      if (chatId.isNotBlank() && profile.isCustomized) {
        root.put(
          chatId,
          JSONObject().apply {
            put("tone", profile.tone.name)
            if (profile.customToneUri.isNotBlank()) put("customToneUri", profile.customToneUri)
            if (profile.customToneTitle.isNotBlank()) put("customToneTitle", profile.customToneTitle)
            put("vibration", profile.vibration.name)
          },
        )
      }
    }
    return root.toString()
  }

  fun recentSearchesFlow(uid: String): Flow<List<String>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeStringList(prefs[Keys.recentSearchesJson(uid)].orEmpty())
    }

  suspend fun addRecentSearch(uid: String, query: String) {
    val clean = query.trim().take(80)
    if (clean.length < 2) return
    val scope = uid.ifBlank { "default" }
    appContext.novaDataStore.edit { prefs ->
      val current = decodeStringList(prefs[Keys.recentSearchesJson(scope)].orEmpty()).toMutableList()
      current.removeAll { it.equals(clean, ignoreCase = true) }
      current.add(0, clean)
      val bounded = current.take(12)
      prefs[Keys.recentSearchesJson(scope)] = encodeStringList(bounded)
    }
  }

  suspend fun removeRecentSearch(uid: String, query: String) {
    val scope = uid.ifBlank { "default" }
    appContext.novaDataStore.edit { prefs ->
      val current = decodeStringList(prefs[Keys.recentSearchesJson(scope)].orEmpty())
        .filterNot { it.equals(query, ignoreCase = true) }
      if (current.isEmpty()) prefs.remove(Keys.recentSearchesJson(scope))
      else prefs[Keys.recentSearchesJson(scope)] = encodeStringList(current)
    }
  }

  suspend fun clearRecentSearches(uid: String) {
    val scope = uid.ifBlank { "default" }
    appContext.novaDataStore.edit { it.remove(Keys.recentSearchesJson(scope)) }
  }

  fun recentGifIdsFlow(uid: String): Flow<List<String>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeStringList(prefs[Keys.recentGifsJson(uid)].orEmpty())
    }

  suspend fun recordRecentGif(uid: String, gifId: String) {
    val clean = gifId.trim().take(64)
    if (clean.isBlank()) return
    val scope = uid.ifBlank { "default" }
    appContext.novaDataStore.edit { prefs ->
      val current = decodeStringList(prefs[Keys.recentGifsJson(scope)].orEmpty()).toMutableList()
      current.removeAll { it == clean }
      current.add(0, clean)
      prefs[Keys.recentGifsJson(scope)] = encodeStringList(current.take(16))
    }
  }

  fun miniGameBestScoresFlow(uid: String): Flow<Map<String, Int>> =
    appContext.novaDataStore.data.map { prefs ->
      val raw = prefs[Keys.miniGameBestScoresJson(uid)].orEmpty()
      if (raw.isBlank()) emptyMap()
      else runCatching {
        val obj = JSONObject(raw)
        buildMap {
          obj.keys().forEach { k -> put(k, obj.optInt(k, 0)) }
        }
      }.getOrDefault(emptyMap())
    }

  suspend fun recordMiniGameScore(uid: String, gameId: String, score: Int) {
    if (gameId.isBlank() || score <= 0) return
    val scope = uid.ifBlank { "default" }
    appContext.novaDataStore.edit { prefs ->
      val raw = prefs[Keys.miniGameBestScoresJson(scope)].orEmpty()
      val obj = runCatching { if (raw.isBlank()) JSONObject() else JSONObject(raw) }.getOrElse { JSONObject() }
      val prev = obj.optInt(gameId, 0)
      if (score > prev) {
        obj.put(gameId, score)
        prefs[Keys.miniGameBestScoresJson(scope)] = obj.toString()
      }
    }
  }

  fun profileInterestsFlow(uid: String): Flow<List<String>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeStringList(prefs[Keys.profileInterestsJson(uid)].orEmpty())
    }

  suspend fun setProfileInterests(uid: String, interests: List<String>) {
    val scope = uid.ifBlank { "default" }
    val cleaned = interests.map { it.trim().take(24) }.filter { it.isNotBlank() }.distinct().take(6)
    appContext.novaDataStore.edit { prefs ->
      if (cleaned.isEmpty()) prefs.remove(Keys.profileInterestsJson(scope))
      else prefs[Keys.profileInterestsJson(scope)] = encodeStringList(cleaned)
    }
  }

  suspend fun resetAppearanceDefaults() {
    var oldGlobalPath = ""
    appContext.novaDataStore.edit { prefs ->
      oldGlobalPath = prefs[Keys.DEFAULT_WALLPAPER_IMAGE_PATH].orEmpty()
      prefs[Keys.THEME_MODE] = ThemeMode.SYSTEM.name
      prefs[Keys.MESSAGE_FONT_SCALE] = 1.0f
      prefs[Keys.COMPACT_MESSAGES] = false
      prefs[Keys.ANIMATED_AVATARS_ENABLED] = true
      prefs[Keys.DEFAULT_WALLPAPER_THEME] = ChatWallpaperTheme.DEFAULT.name
      prefs[Keys.DEFAULT_WALLPAPER_RAW] = ChatWallpaperTheme.DEFAULT.name
      prefs.remove(Keys.DEFAULT_WALLPAPER_IMAGE_PATH)
      prefs[Keys.DEFAULT_WALLPAPER_DIM_PERCENT] = 25
      prefs[Keys.DEFAULT_BUBBLE_TRANSPARENCY] = false
      prefs[Keys.DEFAULT_WALLPAPER_PATTERN] = ChatWallpaperPattern.NONE.name
      prefs[Keys.DEFAULT_BUBBLE_ACCENT] = ChatBubbleAccent.DEFAULT.name
      prefs[Keys.DEFAULT_BUBBLE_SHAPE] = ChatBubbleShapeStyle.ROUNDED.name
      prefs[Keys.DEFAULT_BUBBLE_CORNER_RADIUS_DP] = 18
      prefs[Keys.DEFAULT_BUBBLE_TAIL_STYLE] = BubbleTailStyle.CLASSIC_DROP.name
      prefs[Keys.DEFAULT_BUBBLE_GRADIENT_ANGLE_DEG] = 135
      prefs[Keys.MESSENGER_ACCENT] = MessengerAccentPalette.CYBER_CYAN.name
      prefs[Keys.AVATAR_CORNER_STYLE] = AvatarCornerStyle.CIRCLE.name
    }
    if (oldGlobalPath.isNotBlank()) {
      runCatching { File(oldGlobalPath).delete() }
    }
  }

  fun directAliasesFlow(uid: String): Flow<Map<String, String>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeDrafts(prefs[Keys.directAliasesJson(uid)].orEmpty())
    }

  suspend fun setDirectContactAlias(uid: String, peerUid: String, alias: String) {
    val scope = uid.ifBlank { "default" }
    if (peerUid.isBlank()) return
    appContext.novaDataStore.edit { prefs ->
      val current = decodeDrafts(prefs[Keys.directAliasesJson(scope)].orEmpty()).toMutableMap()
      val clean = alias.trim().take(48)
      if (clean.isEmpty()) {
        current.remove(peerUid)
      } else {
        current[peerUid] = clean
      }
      if (current.isEmpty()) {
        prefs.remove(Keys.directAliasesJson(scope))
      } else {
        prefs[Keys.directAliasesJson(scope)] = encodeDrafts(current)
      }
    }
  }

  fun peerNotesFlow(uid: String): Flow<Map<String, String>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeDrafts(prefs[Keys.peerNotesJson(uid)].orEmpty())
    }

  suspend fun setPeerNote(uid: String, peerUid: String, note: String) {
    val scope = uid.ifBlank { "default" }
    if (peerUid.isBlank()) return
    appContext.novaDataStore.edit { prefs ->
      val current = decodeDrafts(prefs[Keys.peerNotesJson(scope)].orEmpty()).toMutableMap()
      val clean = note.trim().take(400)
      if (clean.isEmpty()) {
        current.remove(peerUid)
      } else {
        current[peerUid] = clean
      }
      if (current.isEmpty()) {
        prefs.remove(Keys.peerNotesJson(scope))
      } else {
        prefs[Keys.peerNotesJson(scope)] = encodeDrafts(current)
      }
    }
  }

  fun musicTracksFlow(uid: String): Flow<List<NovaMusicTrack>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeMusicTracks(prefs[Keys.musicTracksJson(uid)].orEmpty())
    }

  fun musicPlaylistsFlow(uid: String): Flow<List<MusicPlaylist>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeMusicPlaylists(prefs[Keys.musicPlaylistsJson(uid)].orEmpty())
    }

  fun favoriteMusicTrackIdsFlow(uid: String): Flow<Set<String>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeStringSet(prefs[Keys.musicFavoritesJson(uid)].orEmpty())
    }

  suspend fun importAudioTrackFromUri(uid: String, uri: Uri): NovaMusicTrack? {
    val track = copyAndReadAudioTrackMetadata(uri) ?: return null
    addImportedTrack(uid, track)
    return track
  }

  suspend fun addImportedTrack(uid: String, track: NovaMusicTrack) {
    if (track.id.isBlank() || track.title.isBlank()) return
    val scope = uid.ifBlank { "default" }
    appContext.novaDataStore.edit { prefs ->
      val current = decodeMusicTracks(prefs[Keys.musicTracksJson(scope)].orEmpty())
        .filterNot { it.id == track.id }
        .toMutableList()
      current.add(0, track)
      prefs[Keys.musicTracksJson(scope)] = encodeMusicTracks(current.take(200))
    }
  }

  suspend fun removeImportedTrack(uid: String, trackId: String) {
    if (trackId.isBlank()) return
    val scope = uid.ifBlank { "default" }
    var removedPath = ""
    appContext.novaDataStore.edit { prefs ->
      val current = decodeMusicTracks(prefs[Keys.musicTracksJson(scope)].orEmpty())
      removedPath = current.firstOrNull { it.id == trackId }?.localFilePath.orEmpty()
      val next = current.filterNot { it.id == trackId }
      if (next.isEmpty()) {
        prefs.remove(Keys.musicTracksJson(scope))
      } else {
        prefs[Keys.musicTracksJson(scope)] = encodeMusicTracks(next)
      }
      val favs = decodeStringSet(prefs[Keys.musicFavoritesJson(scope)].orEmpty()).toMutableSet()
      if (favs.remove(trackId)) {
        if (favs.isEmpty()) prefs.remove(Keys.musicFavoritesJson(scope))
        else prefs[Keys.musicFavoritesJson(scope)] = encodeStringSet(favs)
      }
      val playlists = decodeMusicPlaylists(prefs[Keys.musicPlaylistsJson(scope)].orEmpty())
        .map { pl -> pl.copy(trackIds = pl.trackIds.filterNot { it == trackId }) }
      if (playlists.isNotEmpty()) {
        prefs[Keys.musicPlaylistsJson(scope)] = encodeMusicPlaylists(playlists)
      }
    }
    if (removedPath.isNotBlank()) {
      runCatching {
        val f = File(removedPath)
        val musicDir = File(appContext.filesDir, "music")
        if (f.exists() && f.absolutePath.startsWith(musicDir.absolutePath)) {
          f.delete()
        }
      }
    }
  }

  suspend fun toggleFavoriteMusicTrack(uid: String, trackId: String): Boolean {
    if (trackId.isBlank()) return false
    val scope = uid.ifBlank { "default" }
    var nowFavorite = false
    appContext.novaDataStore.edit { prefs ->
      val current = decodeStringSet(prefs[Keys.musicFavoritesJson(scope)].orEmpty()).toMutableSet()
      nowFavorite = if (trackId in current) {
        current.remove(trackId)
        false
      } else {
        current.add(trackId)
        true
      }
      if (current.isEmpty()) {
        prefs.remove(Keys.musicFavoritesJson(scope))
      } else {
        prefs[Keys.musicFavoritesJson(scope)] = encodeStringSet(current)
      }
    }
    return nowFavorite
  }

  suspend fun createMusicPlaylist(
    uid: String,
    name: String,
    initialTrackIds: List<String> = emptyList(),
  ): MusicPlaylist? {
    val cleanName = name.trim().take(48)
    if (cleanName.isBlank()) return null
    val scope = uid.ifBlank { "default" }
    val playlist = MusicPlaylist(
      id = "pl_${UUID.randomUUID().toString().replace("-", "").take(10)}",
      name = cleanName,
      trackIds = initialTrackIds.distinct(),
    )
    appContext.novaDataStore.edit { prefs ->
      val current = decodeMusicPlaylists(prefs[Keys.musicPlaylistsJson(scope)].orEmpty()).toMutableList()
      current.add(0, playlist)
      prefs[Keys.musicPlaylistsJson(scope)] = encodeMusicPlaylists(current.take(40))
    }
    return playlist
  }

  suspend fun toggleTrackInPlaylist(uid: String, playlistId: String, trackId: String): Boolean {
    if (playlistId.isBlank() || trackId.isBlank()) return false
    val scope = uid.ifBlank { "default" }
    var added = false
    appContext.novaDataStore.edit { prefs ->
      val current = decodeMusicPlaylists(prefs[Keys.musicPlaylistsJson(scope)].orEmpty()).toMutableList()
      val idx = current.indexOfFirst { it.id == playlistId }
      if (idx >= 0) {
        val existing = current[idx]
        val nextIds = if (trackId in existing.trackIds) {
          added = false
          existing.trackIds.filterNot { it == trackId }
        } else {
          added = true
          (existing.trackIds + trackId).distinct()
        }
        current[idx] = existing.copy(trackIds = nextIds)
        prefs[Keys.musicPlaylistsJson(scope)] = encodeMusicPlaylists(current)
      }
    }
    return added
  }

  suspend fun deleteMusicPlaylist(uid: String, playlistId: String) {
    if (playlistId.isBlank()) return
    val scope = uid.ifBlank { "default" }
    appContext.novaDataStore.edit { prefs ->
      val next = decodeMusicPlaylists(prefs[Keys.musicPlaylistsJson(scope)].orEmpty())
        .filterNot { it.id == playlistId }
      if (next.isEmpty()) {
        prefs.remove(Keys.musicPlaylistsJson(scope))
      } else {
        prefs[Keys.musicPlaylistsJson(scope)] = encodeMusicPlaylists(next)
      }
    }
  }

  private fun copyAndReadAudioTrackMetadata(uri: Uri): NovaMusicTrack? = runCatching {
    val resolver = appContext.contentResolver
    var fileName = "track.mp3"
    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
      if (c.moveToFirst()) {
        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0) {
          val n = c.getString(idx)
          if (!n.isNullOrBlank()) fileName = n
        }
      }
    }
    val mime = resolver.getType(uri).orEmpty().ifBlank { "audio/mpeg" }
    val ext = fileName.substringAfterLast('.', "").lowercase()
      .takeIf { it.length in 2..5 && it.all(Char::isLetterOrDigit) } ?: "mp3"
    val musicDir = File(appContext.filesDir, "music").apply { mkdirs() }
    val trackId = "loc_${UUID.randomUUID().toString().replace("-", "").take(12)}"
    val destFile = File(musicDir, "$trackId.$ext")
    resolver.openInputStream(uri)?.use { input ->
      FileOutputStream(destFile).use { output ->
        input.copyTo(output)
      }
    } ?: return null
    if (!destFile.exists() || destFile.length() == 0L) return null

    var metaTitle: String? = null
    var metaArtist: String? = null
    var metaDuration = 0L
    val retriever = MediaMetadataRetriever()
    try {
      retriever.setDataSource(destFile.absolutePath)
      metaTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.trim()?.takeIf { it.isNotBlank() }
      metaArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.trim()?.takeIf { it.isNotBlank() }
        ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)?.trim()?.takeIf { it.isNotBlank() }
      metaDuration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
    } catch (_: Exception) {
    } finally {
      runCatching { retriever.release() }
    }

    val (parsedTitle, parsedArtist) = AudioAttachmentHelper.parseTitleAndArtist(fileName)
    val paletteSeeds = listOf(0xFF0EA5E9L, 0xFF6366F1L, 0xFFEC4899L, 0xFF10B981L, 0xFFF59E0BL, 0xFF8B5CF6L)
    NovaMusicTrack(
      id = trackId,
      title = metaTitle ?: parsedTitle,
      artist = metaArtist ?: parsedArtist.let { if (it == "Аудио из чата") "Локальный трек" else it },
      durationMs = metaDuration,
      localFilePath = destFile.absolutePath,
      mimeType = mime,
      source = MusicTrackSource.LOCAL_FILE,
      coverColorSeed = paletteSeeds[kotlin.math.abs(fileName.hashCode()) % paletteSeeds.size],
      addedAtMillis = System.currentTimeMillis(),
    )
  }.getOrNull()

  suspend fun setUiAnimationsEnabled(enabled: Boolean) {
    appContext.novaDataStore.edit { it[Keys.UI_ANIMATIONS_ENABLED] = enabled }
  }

  suspend fun setAnimatedAvatarsEnabled(enabled: Boolean) {
    appContext.novaDataStore.edit { it[Keys.ANIMATED_AVATARS_ENABLED] = enabled }
  }

  suspend fun setAutoPlayGifs(enabled: Boolean) {
    appContext.novaDataStore.edit { it[Keys.AUTO_PLAY_GIFS] = enabled }
  }

  suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
    appContext.novaDataStore.edit { it[Keys.HAPTIC_FEEDBACK_ENABLED] = enabled }
  }

  suspend fun setShowTimestampsSeconds(enabled: Boolean) {
    appContext.novaDataStore.edit { it[Keys.SHOW_TIMESTAMPS_SECONDS] = enabled }
  }

  suspend fun setLinkPreviewsEnabled(enabled: Boolean) {
    appContext.novaDataStore.edit { it[Keys.LINK_PREVIEWS_ENABLED] = enabled }
  }

  suspend fun registerLocalAccount(login: String, password: String): DeviceAccountRecord {
    val cleanLogin = login.trim().take(48)
    require(cleanLogin.length >= 3) { "Логин должен быть минимум 3 символа" }
    require(password.length >= 4) { "Пароль должен быть минимум 4 символа" }
    val existingIds = getDeviceAccounts().map { it.novaId }.toSet()
    val localUid = "local_${UUID.randomUUID().toString().replace("-", "").take(12)}"
    val rng = SecureRandom()
    var novaId: String
    do {
      val randomNum = 1_000_000 + rng.nextInt(9_000_000)
      novaId = "ID-$randomNum"
    } while (novaId in existingIds)
    val salt = E2eeCryptoManager.generateSaltHex()
    val hash = E2eeCryptoManager.hashPasscode(password, salt)
    val record = DeviceAccountRecord(
      uid = localUid,
      login = cleanLogin,
      novaId = novaId,
      displayName = cleanLogin,
      googleEmail = "",
      googleEmailBound = false,
      passwordSalt = salt,
      passwordHash = hash,
      addedAtMs = System.currentTimeMillis(),
    )
    val (pubKey, _) = ensureIdentityKeyPair(localUid)
    NovaLocalOfflineStore.getOrCreateProfile(
      context = appContext,
      uid = localUid,
      login = cleanLogin,
      novaId = novaId,
      ecPublicKey = pubKey,
    )
    upsertDeviceAccount(record)
    appContext.novaDataStore.edit { prefs ->
      prefs[Keys.ACTIVE_LOCAL_UID] = localUid
      prefs[Keys.APP_MODE] = AppMode.STANDARD.name
      prefs[Keys.PASSWORD_VERIFIED] = false
      prefs.remove(Keys.PENDING_GOOGLE_LINK_LOCAL_UID)
      prefs.remove(Keys.PENDING_REG_LOGIN)
      prefs.remove(Keys.PENDING_REG_SALT)
      prefs.remove(Keys.PENDING_REG_HASH)
      prefs.remove(Keys.ACTIVE_AUTH_INTENT)
    }
    return record
  }

  suspend fun activateLocalAccount(uid: String) {
    if (uid.isBlank()) return
    ensureIdentityKeyPair(uid)
    appContext.novaDataStore.edit { prefs ->
      prefs[Keys.ACTIVE_LOCAL_UID] = uid
      prefs[Keys.APP_MODE] = AppMode.STANDARD.name
      prefs[Keys.PASSWORD_VERIFIED] = false
      prefs.remove(Keys.PENDING_GOOGLE_LINK_LOCAL_UID)
      prefs.remove(Keys.ACTIVE_AUTH_INTENT)
    }
  }

  suspend fun clearActiveLocalUid() {
    appContext.novaDataStore.edit { prefs ->
      prefs.remove(Keys.ACTIVE_LOCAL_UID)
      prefs.remove(Keys.PENDING_GOOGLE_LINK_LOCAL_UID)
    }
  }

  suspend fun setPendingGoogleLinkLocalUid(localUid: String?) {
    appContext.novaDataStore.edit { prefs ->
      if (localUid.isNullOrBlank()) {
        prefs.remove(Keys.PENDING_GOOGLE_LINK_LOCAL_UID)
      } else {
        prefs[Keys.PENDING_GOOGLE_LINK_LOCAL_UID] = localUid
      }
    }
  }

  suspend fun endActiveAccountSession() {
    appContext.novaDataStore.edit { prefs ->
      prefs.remove(Keys.ACTIVE_LOCAL_UID)
      prefs.remove(Keys.PENDING_GOOGLE_LINK_LOCAL_UID)
      prefs[Keys.APP_MODE] = AppMode.STANDARD.name
      prefs[Keys.PASSWORD_VERIFIED] = false
      prefs.remove(Keys.EC_PUBLIC_KEY)
      prefs.remove(Keys.EC_PRIVATE_KEY)
      prefs.remove(Keys.EC_KEY_OWNER_UID)
      prefs.remove(Keys.PENDING_REG_LOGIN)
      prefs.remove(Keys.PENDING_REG_SALT)
      prefs.remove(Keys.PENDING_REG_HASH)
      prefs.remove(Keys.ACTIVE_AUTH_INTENT)
    }
  }

  suspend fun migrateLocalAccountToFirebaseUid(
    localUid: String,
    firebaseUid: String,
    googleEmail: String,
    fallbackDisplayName: String,
  ): DeviceAccountRecord? {
    if (localUid.isBlank() || firebaseUid.isBlank()) return null
    var migrated: DeviceAccountRecord? = null
    appContext.novaDataStore.edit { prefs ->
      val current = decodeAccounts(prefs[Keys.DEVICE_ACCOUNTS_JSON].orEmpty()).toMutableList()
      val localRec = current.firstOrNull { it.uid == localUid }
      val existingFb = current.firstOrNull { it.uid == firebaseUid }
      if (localRec != null) {
        val merged = DeviceAccountRecord(
          uid = firebaseUid,
          login = localRec.login.ifBlank { existingFb?.login.orEmpty() },
          novaId = existingFb?.novaId?.ifBlank { localRec.novaId } ?: localRec.novaId,
          displayName = localRec.displayName.ifBlank { existingFb?.displayName ?: fallbackDisplayName },
          googleEmail = googleEmail.ifBlank { existingFb?.googleEmail.orEmpty() },
          googleEmailBound = googleEmail.isNotBlank() || existingFb?.googleEmailBound == true,
          passwordSalt = localRec.passwordSalt.ifBlank { existingFb?.passwordSalt.orEmpty() },
          passwordHash = localRec.passwordHash.ifBlank { existingFb?.passwordHash.orEmpty() },
          addedAtMs = localRec.addedAtMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
        )
        current.removeAll { it.uid == localUid || it.uid == firebaseUid }
        current.add(merged)
        prefs[Keys.DEVICE_ACCOUNTS_JSON] = encodeAccounts(current)
        migrated = merged
      }
      val fbExistingPub = prefs[Keys.ecPublicKeyForUid(firebaseUid)]
      val fbExistingPriv = prefs[Keys.ecPrivateKeyForUid(firebaseUid)]
      val localPub = prefs[Keys.ecPublicKeyForUid(localUid)]
      val localPriv = prefs[Keys.ecPrivateKeyForUid(localUid)]
      if (fbExistingPub.isNullOrBlank() && fbExistingPriv.isNullOrBlank() && !localPub.isNullOrBlank() && !localPriv.isNullOrBlank()) {
        prefs[Keys.ecPublicKeyForUid(firebaseUid)] = localPub
        prefs[Keys.ecPrivateKeyForUid(firebaseUid)] = localPriv
        prefs[Keys.EC_PUBLIC_KEY] = localPub
        prefs[Keys.EC_PRIVATE_KEY] = localPriv
        prefs[Keys.EC_KEY_OWNER_UID] = firebaseUid
      }
      prefs.remove(Keys.ecPublicKeyForUid(localUid))
      prefs.remove(Keys.ecPrivateKeyForUid(localUid))
      val localDrafts = decodeDrafts(prefs[Keys.chatDraftsJson(localUid)].orEmpty())
      if (localDrafts.isNotEmpty()) {
        val fbDrafts = decodeDrafts(prefs[Keys.chatDraftsJson(firebaseUid)].orEmpty()).toMutableMap()
        localDrafts.forEach { (k, v) -> fbDrafts.putIfAbsent(k, v) }
        prefs[Keys.chatDraftsJson(firebaseUid)] = encodeDrafts(fbDrafts)
      }
      prefs.remove(Keys.chatDraftsJson(localUid))
      val localPinned = decodeStringList(prefs[Keys.pinnedChatsJson(localUid)].orEmpty())
      if (localPinned.isNotEmpty()) {
        val fbPinned = decodeStringList(prefs[Keys.pinnedChatsJson(firebaseUid)].orEmpty())
        prefs[Keys.pinnedChatsJson(firebaseUid)] = encodeStringList((fbPinned + localPinned).distinct().take(20))
      }
      prefs.remove(Keys.pinnedChatsJson(localUid))
      val localInstalled = prefs[Keys.installedStickerPacksJson(localUid)]
      if (!localInstalled.isNullOrBlank()) {
        val fbInstalled = prefs[Keys.installedStickerPacksJson(firebaseUid)]
        val merged = (decodeStringSet(fbInstalled.orEmpty()) + decodeStringSet(localInstalled))
        if (merged.isNotEmpty()) {
          prefs[Keys.installedStickerPacksJson(firebaseUid)] = encodeStringSet(merged)
        }
      }
      prefs.remove(Keys.installedStickerPacksJson(localUid))
      val localCustomPacks = decodeCustomStickerPacks(prefs[Keys.customStickerPacksJson(localUid)].orEmpty())
      if (localCustomPacks.isNotEmpty()) {
        val fbCustomPacks = decodeCustomStickerPacks(prefs[Keys.customStickerPacksJson(firebaseUid)].orEmpty())
        val mergedPacks = (fbCustomPacks + localCustomPacks).distinctBy { it.id }.take(24)
        prefs[Keys.customStickerPacksJson(firebaseUid)] = encodeCustomStickerPacks(mergedPacks)
      }
      prefs.remove(Keys.customStickerPacksJson(localUid))
      val localFavoriteStickers = decodeCustomStickerItemsList(prefs[Keys.favoriteCustomStickersJson(localUid)].orEmpty())
      if (localFavoriteStickers.isNotEmpty()) {
        val fbFavs = decodeCustomStickerItemsList(prefs[Keys.favoriteCustomStickersJson(firebaseUid)].orEmpty())
        val mergedFavs = (fbFavs + localFavoriteStickers).distinctBy { it.id }.take(64)
        prefs[Keys.favoriteCustomStickersJson(firebaseUid)] = encodeCustomStickerItemsList(mergedFavs)
      }
      prefs.remove(Keys.favoriteCustomStickersJson(localUid))
      val localFolders = decodeChatFolders(prefs[Keys.chatFoldersJson(localUid)].orEmpty())
      if (localFolders.isNotEmpty()) {
        val fbFolders = decodeChatFolders(prefs[Keys.chatFoldersJson(firebaseUid)].orEmpty())
        prefs[Keys.chatFoldersJson(firebaseUid)] = encodeChatFolders((fbFolders + localFolders).distinctBy { it.id }.take(20))
      }
      prefs.remove(Keys.chatFoldersJson(localUid))
      val localLocked = decodeStringSet(prefs[Keys.lockedChatsJson(localUid)].orEmpty())
      if (localLocked.isNotEmpty()) {
        val fbLocked = decodeStringSet(prefs[Keys.lockedChatsJson(firebaseUid)].orEmpty())
        prefs[Keys.lockedChatsJson(firebaseUid)] = encodeStringSet(fbLocked + localLocked)
      }
      prefs.remove(Keys.lockedChatsJson(localUid))
      val localScheduled = decodeScheduledMessages(prefs[Keys.scheduledMessagesJson(localUid)].orEmpty())
      if (localScheduled.isNotEmpty()) {
        val fbScheduled = decodeScheduledMessages(prefs[Keys.scheduledMessagesJson(firebaseUid)].orEmpty())
        prefs[Keys.scheduledMessagesJson(firebaseUid)] = encodeScheduledMessages(
          (fbScheduled + localScheduled.map { it.copy(uid = firebaseUid) }).distinctBy { it.id }.take(50),
        )
      }
      prefs.remove(Keys.scheduledMessagesJson(localUid))
      val localAliases = decodeDrafts(prefs[Keys.directAliasesJson(localUid)].orEmpty())
      if (localAliases.isNotEmpty()) {
        val fbAliases = decodeDrafts(prefs[Keys.directAliasesJson(firebaseUid)].orEmpty()).toMutableMap()
        localAliases.forEach { (k, v) -> fbAliases.putIfAbsent(k, v) }
        prefs[Keys.directAliasesJson(firebaseUid)] = encodeDrafts(fbAliases)
      }
      prefs.remove(Keys.directAliasesJson(localUid))
      val localNotes = decodeDrafts(prefs[Keys.peerNotesJson(localUid)].orEmpty())
      if (localNotes.isNotEmpty()) {
        val fbNotes = decodeDrafts(prefs[Keys.peerNotesJson(firebaseUid)].orEmpty()).toMutableMap()
        localNotes.forEach { (k, v) -> fbNotes.putIfAbsent(k, v) }
        prefs[Keys.peerNotesJson(firebaseUid)] = encodeDrafts(fbNotes)
      }
      prefs.remove(Keys.peerNotesJson(localUid))
      val localTracks = decodeMusicTracks(prefs[Keys.musicTracksJson(localUid)].orEmpty())
      if (localTracks.isNotEmpty()) {
        val fbTracks = decodeMusicTracks(prefs[Keys.musicTracksJson(firebaseUid)].orEmpty())
        prefs[Keys.musicTracksJson(firebaseUid)] = encodeMusicTracks((fbTracks + localTracks).distinctBy { it.id }.take(200))
      }
      prefs.remove(Keys.musicTracksJson(localUid))
      val localPlaylists = decodeMusicPlaylists(prefs[Keys.musicPlaylistsJson(localUid)].orEmpty())
      if (localPlaylists.isNotEmpty()) {
        val fbPlaylists = decodeMusicPlaylists(prefs[Keys.musicPlaylistsJson(firebaseUid)].orEmpty())
        prefs[Keys.musicPlaylistsJson(firebaseUid)] = encodeMusicPlaylists((fbPlaylists + localPlaylists).distinctBy { it.id }.take(40))
      }
      prefs.remove(Keys.musicPlaylistsJson(localUid))
      val localFavs = decodeStringSet(prefs[Keys.musicFavoritesJson(localUid)].orEmpty())
      if (localFavs.isNotEmpty()) {
        val fbFavs = decodeStringSet(prefs[Keys.musicFavoritesJson(firebaseUid)].orEmpty())
        prefs[Keys.musicFavoritesJson(firebaseUid)] = encodeStringSet(fbFavs + localFavs)
      }
      prefs.remove(Keys.musicFavoritesJson(localUid))
      val localAlertProfiles = decodeChatAlertProfiles(prefs[Keys.chatAlertProfilesJson(localUid)].orEmpty())
      if (localAlertProfiles.isNotEmpty()) {
        val fbProfiles = decodeChatAlertProfiles(prefs[Keys.chatAlertProfilesJson(firebaseUid)].orEmpty()).toMutableMap()
        localAlertProfiles.forEach { (k, v) -> fbProfiles.putIfAbsent(k, v) }
        prefs[Keys.chatAlertProfilesJson(firebaseUid)] = encodeChatAlertProfiles(fbProfiles)
      }
      prefs.remove(Keys.chatAlertProfilesJson(localUid))
      prefs.remove(Keys.ACTIVE_LOCAL_UID)
      prefs.remove(Keys.PENDING_GOOGLE_LINK_LOCAL_UID)
    }
    return migrated
  }

  val deviceAccountsFlow: Flow<List<DeviceAccountRecord>> =
    appContext.novaDataStore.data.map { prefs ->
      decodeAccounts(prefs[Keys.DEVICE_ACCOUNTS_JSON].orEmpty())
    }

  suspend fun getDeviceAccounts(): List<DeviceAccountRecord> {
    val raw = appContext.novaDataStore.data.first()[Keys.DEVICE_ACCOUNTS_JSON].orEmpty()
    return decodeAccounts(raw)
  }

  suspend fun upsertDeviceAccount(record: DeviceAccountRecord) {
    if (record.uid.isBlank()) return
    appContext.novaDataStore.edit { prefs ->
      val current = decodeAccounts(prefs[Keys.DEVICE_ACCOUNTS_JSON].orEmpty()).toMutableList()
      val idx = current.indexOfFirst { it.uid == record.uid }
      if (idx >= 0) {
        val existing = current[idx]
        current[idx] = existing.copy(
          login = record.login.ifBlank { existing.login },
          novaId = record.novaId.ifBlank { existing.novaId },
          displayName = record.displayName.ifBlank { existing.displayName },
          googleEmail = record.googleEmail.ifBlank { existing.googleEmail },
          googleEmailBound = existing.googleEmailBound || record.googleEmailBound,
          passwordSalt = record.passwordSalt.ifBlank { existing.passwordSalt },
          passwordHash = record.passwordHash.ifBlank { existing.passwordHash },
          addedAtMs = if (existing.addedAtMs > 0L) existing.addedAtMs else record.addedAtMs,
        )
      } else {
        current.add(
          record.copy(
            addedAtMs = if (record.addedAtMs > 0L) record.addedAtMs else System.currentTimeMillis(),
          ),
        )
      }
      prefs[Keys.DEVICE_ACCOUNTS_JSON] = encodeAccounts(current)
    }
  }

  suspend fun saveAccountCredentials(
    uid: String,
    login: String,
    password: String,
    novaId: String,
    displayName: String,
    googleEmail: String,
    googleEmailBound: Boolean,
  ) {
    val cleanLogin = login.trim().take(48)
    require(cleanLogin.length >= 3) { "Логин должен быть от 3 символов" }
    require(password.length >= 4) { "Пароль должен быть от 4 символов" }
    val salt = E2eeCryptoManager.generateSaltHex()
    val hash = E2eeCryptoManager.hashPasscode(password, salt)
    upsertDeviceAccount(
      DeviceAccountRecord(
        uid = uid,
        login = cleanLogin,
        novaId = novaId,
        displayName = displayName,
        googleEmail = googleEmail,
        googleEmailBound = googleEmailBound,
        passwordSalt = salt,
        passwordHash = hash,
        addedAtMs = System.currentTimeMillis(),
      ),
    )
  }

  suspend fun bindGoogleEmailForAccount(uid: String, googleEmail: String) {
    if (uid.isBlank() || googleEmail.isBlank()) return
    appContext.novaDataStore.edit { prefs ->
      val current = decodeAccounts(prefs[Keys.DEVICE_ACCOUNTS_JSON].orEmpty()).toMutableList()
      val idx = current.indexOfFirst { it.uid == uid }
      if (idx >= 0) {
        current[idx] = current[idx].copy(
          googleEmail = googleEmail.trim(),
          googleEmailBound = true,
        )
      } else {
        current.add(
          DeviceAccountRecord(
            uid = uid,
            googleEmail = googleEmail.trim(),
            googleEmailBound = true,
            addedAtMs = System.currentTimeMillis(),
          ),
        )
      }
      prefs[Keys.DEVICE_ACCOUNTS_JSON] = encodeAccounts(current)
    }
  }

  suspend fun removeDeviceAccount(uid: String) {
    appContext.novaDataStore.edit { prefs ->
      val updated = decodeAccounts(prefs[Keys.DEVICE_ACCOUNTS_JSON].orEmpty()).filter { it.uid != uid }
      prefs[Keys.DEVICE_ACCOUNTS_JSON] = encodeAccounts(updated)
      if (uid.isNotBlank()) {
        prefs.remove(Keys.ecPublicKeyForUid(uid))
        prefs.remove(Keys.ecPrivateKeyForUid(uid))
        prefs.remove(Keys.chatDraftsJson(uid))
        prefs.remove(Keys.archivedChatsJson(uid))
        prefs.remove(Keys.pinnedChatsJson(uid))
        prefs.remove(Keys.installedStickerPacksJson(uid))
        prefs.remove(Keys.customStickerPacksJson(uid))
        prefs.remove(Keys.favoriteCustomStickersJson(uid))
        prefs.remove(Keys.chatFoldersJson(uid))
        prefs.remove(Keys.lockedChatsJson(uid))
        prefs.remove(Keys.scheduledMessagesJson(uid))
        prefs.remove(Keys.chatAlertProfilesJson(uid))
        if (prefs[Keys.ACTIVE_LOCAL_UID] == uid) {
          prefs.remove(Keys.ACTIVE_LOCAL_UID)
        }
      }
    }
    if (uid.startsWith("local_")) {
      NovaLocalOfflineStore.clearAccountData(appContext, uid)
    }
  }

  suspend fun stagePendingAccountRegistration(login: String, password: String) {
    val cleanLogin = login.trim().take(48)
    require(cleanLogin.length >= 3) { "Логин должен быть минимум 3 символа" }
    require(password.length >= 4) { "Пароль должен быть минимум 4 символа" }
    val salt = E2eeCryptoManager.generateSaltHex()
    val hash = E2eeCryptoManager.hashPasscode(password, salt)
    appContext.novaDataStore.edit { prefs ->
      prefs[Keys.PENDING_REG_LOGIN] = cleanLogin
      prefs[Keys.PENDING_REG_SALT] = salt
      prefs[Keys.PENDING_REG_HASH] = hash
      prefs[Keys.ACTIVE_AUTH_INTENT] = "REGISTER_CREDENTIALS"
    }
  }

  suspend fun markGoogleDirectAuthIntent() {
    appContext.novaDataStore.edit { prefs ->
      prefs.remove(Keys.ACTIVE_LOCAL_UID)
      prefs.remove(Keys.PENDING_GOOGLE_LINK_LOCAL_UID)
      prefs.remove(Keys.PENDING_REG_LOGIN)
      prefs.remove(Keys.PENDING_REG_SALT)
      prefs.remove(Keys.PENDING_REG_HASH)
      prefs[Keys.ACTIVE_AUTH_INTENT] = "GOOGLE"
    }
  }

  suspend fun verifyIdUserCredentials(idOrLoginRaw: String, password: String): DeviceAccountRecord? {
    val query = idOrLoginRaw.trim()
    if (query.isBlank() || password.isEmpty()) return null
    val normalizedId = query.uppercase().let { if (it.startsWith("ID-")) it else "ID-$it" }
    val accounts = getDeviceAccounts()
    return accounts.firstOrNull { rec ->
      val idMatch = rec.login.equals(query, ignoreCase = true) ||
        rec.novaId.equals(query, ignoreCase = true) ||
        rec.novaId.equals(normalizedId, ignoreCase = true)
      idMatch &&
        rec.passwordHash.isNotBlank() &&
        rec.passwordSalt.isNotBlank() &&
        E2eeCryptoManager.verifyPasscode(password, rec.passwordSalt, rec.passwordHash)
    }
  }

  suspend fun verifyPasswordForAccount(uid: String, password: String): Boolean {
    if (uid.isBlank() || password.isEmpty()) return false
    val rec = getDeviceAccounts().firstOrNull { it.uid == uid } ?: return false
    if (rec.passwordHash.isBlank() || rec.passwordSalt.isBlank()) return false
    return E2eeCryptoManager.verifyPasscode(password, rec.passwordSalt, rec.passwordHash)
  }

  suspend fun consumePendingRegistrationForUser(
    uid: String,
    novaId: String,
    displayName: String,
    googleEmail: String,
  ): Boolean {
    val prefs = appContext.novaDataStore.data.first()
    val pendingLogin = prefs[Keys.PENDING_REG_LOGIN].orEmpty()
    val pendingSalt = prefs[Keys.PENDING_REG_SALT].orEmpty()
    val pendingHash = prefs[Keys.PENDING_REG_HASH].orEmpty()
    val intent = prefs[Keys.ACTIVE_AUTH_INTENT].orEmpty()
    val existing = decodeAccounts(prefs[Keys.DEVICE_ACCOUNTS_JSON].orEmpty()).firstOrNull { it.uid == uid }

    if (pendingLogin.isNotBlank() && pendingHash.isNotBlank()) {
      upsertDeviceAccount(
        DeviceAccountRecord(
          uid = uid,
          login = pendingLogin,
          novaId = novaId,
          displayName = displayName.ifBlank { pendingLogin },
          googleEmail = googleEmail,
          googleEmailBound = false,
          passwordSalt = pendingSalt,
          passwordHash = pendingHash,
          addedAtMs = System.currentTimeMillis(),
        ),
      )
      appContext.novaDataStore.edit { editPrefs ->
        editPrefs.remove(Keys.PENDING_REG_LOGIN)
        editPrefs.remove(Keys.PENDING_REG_SALT)
        editPrefs.remove(Keys.PENDING_REG_HASH)
        editPrefs.remove(Keys.ACTIVE_AUTH_INTENT)
      }
      return true
    }

    upsertDeviceAccount(
      DeviceAccountRecord(
        uid = uid,
        login = existing?.login.orEmpty(),
        novaId = novaId,
        displayName = displayName,
        googleEmail = googleEmail,
        googleEmailBound = existing?.googleEmailBound ?: (intent == "GOOGLE" || googleEmail.isNotBlank()),
        passwordSalt = existing?.passwordSalt.orEmpty(),
        passwordHash = existing?.passwordHash.orEmpty(),
        addedAtMs = existing?.addedAtMs ?: System.currentTimeMillis(),
      ),
    )
    if (intent.isNotBlank()) {
      appContext.novaDataStore.edit { it.remove(Keys.ACTIVE_AUTH_INTENT) }
    }
    return false
  }

  suspend fun hasClearedLegacyChatsV2(uid: String): Boolean {
    if (uid.isBlank()) return true
    return appContext.novaDataStore.data.first()[Keys.legacyChatsClearedV2(uid)] ?: false
  }

  suspend fun markLegacyChatsClearedV2(uid: String) {
    if (uid.isBlank()) return
    appContext.novaDataStore.edit { it[Keys.legacyChatsClearedV2(uid)] = true }
  }

  suspend fun clearAccountSession(deleteEcKeysForUid: String = "") {
    appContext.novaDataStore.edit { prefs ->
      prefs.remove(Keys.PASSCODE_ENABLED)
      prefs.remove(Keys.PASSCODE_HASH)
      prefs.remove(Keys.PASSCODE_SALT)
      prefs.remove(Keys.CUSTOM_NOVA_ID)
      prefs.remove(Keys.APP_MODE)
      prefs.remove(Keys.PASSWORD_VERIFIED)
      prefs.remove(Keys.ACTIVE_LOCAL_UID)
      prefs.remove(Keys.PENDING_GOOGLE_LINK_LOCAL_UID)
      if (deleteEcKeysForUid.isNotBlank()) {
        prefs.remove(Keys.EC_PUBLIC_KEY)
        prefs.remove(Keys.EC_PRIVATE_KEY)
        prefs.remove(Keys.EC_KEY_OWNER_UID)
        prefs.remove(Keys.ecPublicKeyForUid(deleteEcKeysForUid))
        prefs.remove(Keys.ecPrivateKeyForUid(deleteEcKeysForUid))
        prefs.remove(Keys.chatDraftsJson(deleteEcKeysForUid))
        prefs.remove(Keys.archivedChatsJson(deleteEcKeysForUid))
        prefs.remove(Keys.pinnedChatsJson(deleteEcKeysForUid))
        prefs.remove(Keys.installedStickerPacksJson(deleteEcKeysForUid))
        prefs.remove(Keys.customStickerPacksJson(deleteEcKeysForUid))
        prefs.remove(Keys.favoriteCustomStickersJson(deleteEcKeysForUid))
        prefs.remove(Keys.chatFoldersJson(deleteEcKeysForUid))
        prefs.remove(Keys.lockedChatsJson(deleteEcKeysForUid))
        prefs.remove(Keys.scheduledMessagesJson(deleteEcKeysForUid))
        prefs.remove(Keys.chatAlertProfilesJson(deleteEcKeysForUid))
        val updated = decodeAccounts(prefs[Keys.DEVICE_ACCOUNTS_JSON].orEmpty())
          .filter { it.uid != deleteEcKeysForUid }
        prefs[Keys.DEVICE_ACCOUNTS_JSON] = encodeAccounts(updated)
      }
    }
    if (deleteEcKeysForUid.startsWith("local_")) {
      NovaLocalOfflineStore.clearAccountData(appContext, deleteEcKeysForUid)
    }
  }

  private fun decodeAccounts(raw: String): List<DeviceAccountRecord> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val uid = obj.optString("uid")
          if (uid.isBlank()) continue
          add(
            DeviceAccountRecord(
              uid = uid,
              login = obj.optString("login"),
              novaId = obj.optString("novaId"),
              displayName = obj.optString("displayName"),
              googleEmail = obj.optString("googleEmail"),
              googleEmailBound = obj.optBoolean("googleEmailBound", false),
              passwordSalt = obj.optString("passwordSalt"),
              passwordHash = obj.optString("passwordHash"),
              addedAtMs = obj.optLong("addedAtMs", 0L),
            ),
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun encodeAccounts(list: List<DeviceAccountRecord>): String {
    val arr = JSONArray()
    list.distinctBy { it.uid }.forEach { rec ->
      arr.put(
        JSONObject().apply {
          put("uid", rec.uid)
          put("login", rec.login)
          put("novaId", rec.novaId)
          put("displayName", rec.displayName)
          put("googleEmail", rec.googleEmail)
          put("googleEmailBound", rec.googleEmailBound)
          put("passwordSalt", rec.passwordSalt)
          put("passwordHash", rec.passwordHash)
          put("addedAtMs", rec.addedAtMs)
        },
      )
    }
    return arr.toString()
  }

  private fun decodeDrafts(raw: String): Map<String, String> {
    if (raw.isBlank()) return emptyMap()
    return runCatching {
      val obj = JSONObject(raw)
      val out = LinkedHashMap<String, String>()
      val keys = obj.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        val v = obj.optString(k, "")
        if (k.isNotBlank() && v.isNotBlank()) {
          out[k] = v
        }
      }
      out
    }.getOrDefault(emptyMap())
  }

  private fun decodeStringSet(raw: String): Set<String> {
    if (raw.isBlank()) return emptySet()
    return runCatching {
      val arr = JSONArray(raw)
      buildSet {
        for (i in 0 until arr.length()) {
          val v = arr.optString(i)
          if (v.isNotBlank()) add(v)
        }
      }
    }.getOrDefault(emptySet())
  }

  private fun encodeStringSet(set: Set<String>): String {
    val arr = JSONArray()
    set.forEach { if (it.isNotBlank()) arr.put(it) }
    return arr.toString()
  }

  private fun decodeStringList(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val v = arr.optString(i)
          if (v.isNotBlank()) add(v)
        }
      }.distinct()
    }.getOrDefault(emptyList())
  }

  private fun encodeStringList(list: List<String>): String {
    val arr = JSONArray()
    list.distinct().forEach { if (it.isNotBlank()) arr.put(it) }
    return arr.toString()
  }

  private fun decodeCustomStickerPacks(raw: String): List<CustomStickerPack> =
    com.example.data.model.StickerPackJsonCodec.decodePacksList(raw)

  private fun encodeCustomStickerPacks(packs: List<CustomStickerPack>): String =
    com.example.data.model.StickerPackJsonCodec.encodePacksList(packs)

  private fun decodeCustomStickerItemsList(raw: String): List<CustomStickerItem> =
    decodePortableFavoriteStickersJson(raw)

  private fun encodeCustomStickerItemsList(items: List<CustomStickerItem>): String =
    encodePortableFavoriteStickersJson(items)

  private fun encodeDrafts(map: Map<String, String>): String {
    val obj = JSONObject()
    map.forEach { (k, v) ->
      if (k.isNotBlank() && v.isNotBlank()) {
        obj.put(k, v)
      }
    }
    return obj.toString()
  }

  private fun decodeChatFolders(raw: String): List<ChatFolder> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val id = obj.optString("id")
          val name = obj.optString("name")
          if (id.isBlank() || name.isBlank()) continue
          val chatIdsArr = obj.optJSONArray("chatIds") ?: JSONArray()
          val chatIds = buildSet {
            for (j in 0 until chatIdsArr.length()) {
              val cid = chatIdsArr.optString(j)
              if (cid.isNotBlank()) add(cid)
            }
          }
          val typesArr = obj.optJSONArray("includedTypes") ?: JSONArray()
          val includedTypes = buildSet {
            for (j in 0 until typesArr.length()) {
              val rawType = typesArr.optString(j)
              if (rawType.isNotBlank()) {
                add(ChatType.fromRaw(rawType))
              }
            }
          }
          add(
            ChatFolder(
              id = id,
              name = name,
              emoji = obj.optString("emoji", "📁").ifBlank { "📁" },
              chatIds = chatIds,
              includedTypes = includedTypes,
            ),
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun encodeChatFolders(folders: List<ChatFolder>): String {
    val arr = JSONArray()
    folders.distinctBy { it.id }.forEach { folder ->
      val chatIdsArr = JSONArray().apply { folder.chatIds.forEach { put(it) } }
      val typesArr = JSONArray().apply { folder.includedTypes.forEach { put(it.name) } }
      arr.put(
        JSONObject().apply {
          put("id", folder.id)
          put("name", folder.name)
          put("emoji", folder.emoji)
          put("chatIds", chatIdsArr)
          put("includedTypes", typesArr)
        },
      )
    }
    return arr.toString()
  }

  private fun decodeScheduledMessages(raw: String): List<ScheduledMessageTask> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val id = obj.optString("id")
          val chatId = obj.optString("chatId")
          val text = obj.optString("text")
          if (id.isBlank() || chatId.isBlank() || text.isBlank()) continue
          add(
            ScheduledMessageTask(
              id = id,
              uid = obj.optString("uid"),
              chatId = chatId,
              chatTitle = obj.optString("chatTitle"),
              publicRoom = obj.optBoolean("publicRoom", false),
              text = text,
              scheduledAtMillis = obj.optLong("scheduledAtMillis", 0L),
              encrypt = obj.optBoolean("encrypt", false),
            ),
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun encodeScheduledMessages(tasks: List<ScheduledMessageTask>): String {
    val arr = JSONArray()
    tasks.distinctBy { it.id }.forEach { t ->
      arr.put(
        JSONObject().apply {
          put("id", t.id)
          put("uid", t.uid)
          put("chatId", t.chatId)
          put("chatTitle", t.chatTitle)
          put("publicRoom", t.publicRoom)
          put("text", t.text)
          put("scheduledAtMillis", t.scheduledAtMillis)
          put("encrypt", t.encrypt)
        },
      )
    }
    return arr.toString()
  }

  fun cloudBackupSummaryFlow(uid: String): Flow<CloudBackupSummary?> =
    appContext.novaDataStore.data.map { prefs ->
      decodeCloudBackupSummary(prefs[Keys.cloudBackupMetaJson(uid)].orEmpty())
    }

  suspend fun saveCloudBackupMetadata(uid: String, summary: CloudBackupSummary?) {
    if (uid.isBlank()) return
    appContext.novaDataStore.edit { prefs ->
      if (summary == null) {
        prefs.remove(Keys.cloudBackupMetaJson(uid))
      } else {
        prefs[Keys.cloudBackupMetaJson(uid)] = encodeCloudBackupSummary(summary)
      }
    }
  }

  suspend fun exportCloudBackupSnapshot(uid: String): JSONObject {
    val prefs = appContext.novaDataStore.data.first()
    val settings = decodeSettings(prefs)
    val scope = uid.ifBlank { "default" }
    val draftsMap = decodeDrafts(prefs[Keys.chatDraftsJson(scope)].orEmpty())
    val archivedSet = decodeStringSet(prefs[Keys.archivedChatsJson(scope)].orEmpty())
    val pinnedList = decodeStringList(prefs[Keys.pinnedChatsJson(scope)].orEmpty())
    val installedStickers = prefs[Keys.installedStickerPacksJson(scope)]?.let { decodeStringSet(it) }
      ?: DEFAULT_INSTALLED_STICKER_PACK_IDS
    val installedStorage = decodeStringSet(prefs[Keys.installedStoragePacksJson(scope)].orEmpty())
    val customPacksRaw = prefs[Keys.customStickerPacksJson(scope)].orEmpty()
    val favoriteStickersRaw = prefs[Keys.favoriteCustomStickersJson(scope)].orEmpty()
    val foldersRaw = prefs[Keys.chatFoldersJson(scope)].orEmpty()
    val lockedSet = decodeStringSet(prefs[Keys.lockedChatsJson(scope)].orEmpty())
    val aliasesRaw = prefs[Keys.directAliasesJson(scope)].orEmpty()
    val notesRaw = prefs[Keys.peerNotesJson(scope)].orEmpty()
    val playlistsRaw = prefs[Keys.musicPlaylistsJson(scope)].orEmpty()
    val musicFavoritesRaw = prefs[Keys.musicFavoritesJson(scope)].orEmpty()
    val chatSelfDestructTimersRaw = prefs[Keys.chatSelfDestructTimersJson(scope)].orEmpty()
    val chatAlertProfilesRaw = prefs[Keys.chatAlertProfilesJson(scope)].orEmpty()

    return JSONObject().apply {
      put("themeMode", settings.themeMode.name)
      put("appMode", settings.appMode.name)
      put("notificationsEnabled", settings.notificationsEnabled)
      put("messageSoundsEnabled", settings.messageSoundsEnabled)
      put("vibrateEnabled", settings.vibrateEnabled)
      put("hideNotificationPreview", settings.hideNotificationPreview)
      put("compactMessages", settings.compactMessages)
      put("messageFontScale", settings.messageFontScale.toDouble())
      put("sendByEnter", settings.sendByEnter)
      put("readReceiptsEnabled", settings.readReceiptsEnabled)
      put("typingIndicatorsEnabled", settings.typingIndicatorsEnabled)
      put("allowIncomingCalls", settings.allowIncomingCalls)
      put("lastSeenVisibility", settings.lastSeenVisibility.name)
      put("groupInvitePolicy", settings.groupInvitePolicy.name)
      put("autoCacheMedia", settings.autoCacheMedia)
      put("perfMode", settings.perfMode.name)
      put("glassBlurIntensityDp", settings.glassBlurIntensityDp.toDouble())
      put("glassNeonColor", settings.glassNeonColor.name)
      put("liquidGlassEnabled", settings.liquidGlassEnabled)
      put("shareListeningStatus", settings.shareListeningStatus)
      put("encryptMessagesEnabled", settings.encryptMessagesEnabled)
      put("quickReactionEmoji", settings.quickReactionEmoji)
      put("defaultWallpaperTheme", settings.defaultWallpaperTheme.name)
      put("defaultWallpaperRaw", settings.defaultWallpaperRaw)
      put("defaultWallpaperDimPercent", settings.defaultWallpaperDimPercent)
      put("defaultBubbleTransparency", settings.defaultBubbleTransparency)
      put("defaultWallpaperPattern", settings.defaultWallpaperPattern.name)
      put("defaultBubbleAccent", settings.defaultBubbleAccent.name)
      put("defaultBubbleShape", settings.defaultBubbleShape.name)
      put("defaultBubbleCornerRadiusDp", settings.defaultBubbleCornerRadiusDp)
      put("defaultBubbleTailStyle", settings.defaultBubbleTailStyle.name)
      put("defaultBubbleGradientAngleDeg", settings.defaultBubbleGradientAngleDeg)
      put("defaultDirectSelfDestructSec", settings.defaultDirectSelfDestructSec)
      put("messengerAccent", settings.messengerAccent.name)
      put("avatarCornerStyle", settings.avatarCornerStyle.name)
      put("uiAnimationsEnabled", settings.uiAnimationsEnabled)
      put("animatedAvatarsEnabled", settings.animatedAvatarsEnabled)
      put("autoPlayGifs", settings.autoPlayGifs)
      put("hapticFeedbackEnabled", settings.hapticFeedbackEnabled)
      put("showTimestampsSeconds", settings.showTimestampsSeconds)
      put("linkPreviewsEnabled", settings.linkPreviewsEnabled)
      put("updateNotificationsEnabled", settings.updateNotificationsEnabled)
      put("secretChatScreenProtection", settings.secretChatScreenProtection)
      put("dndEnabled", settings.dndEnabled)
      put("quietHoursEnabled", settings.quietHoursEnabled)
      put("quietHoursStartMinute", settings.quietHoursStartMinute)
      put("quietHoursEndMinute", settings.quietHoursEndMinute)
      put("notificationCooldownSec", settings.notificationCooldownSec)
      put("liteResourceMode", settings.liteResourceMode)
      put("showStoriesStrip", settings.showStoriesStrip)
      put("showGamesTab", settings.showGamesTab)
      put("showMusicPlayerFeature", settings.showMusicPlayerFeature)
      put("appLanguage", settings.appLanguage.code)
      put("appFont", settings.appFont.name)
      put("draftsJson", encodeDrafts(draftsMap))
      put("archivedChatsJson", encodeStringSet(archivedSet))
      put("pinnedChatsJson", encodeStringList(pinnedList))
      put("installedStickerPacksJson", encodeStringSet(installedStickers))
      put("installedStoragePacksJson", encodeStringSet(installedStorage))
      put("customStickerPacksJson", customPacksRaw)
      put("favoriteCustomStickersJson", favoriteStickersRaw)
      put("chatFoldersJson", foldersRaw)
      put("lockedChatsJson", encodeStringSet(lockedSet))
      put("directAliasesJson", aliasesRaw)
      put("peerNotesJson", notesRaw)
      put("musicPlaylistsJson", playlistsRaw)
      put("musicFavoritesJson", musicFavoritesRaw)
      put("chatSelfDestructTimersJson", chatSelfDestructTimersRaw)
      put("chatAlertProfilesJson", chatAlertProfilesRaw)
    }
  }

  suspend fun restoreCloudBackupSnapshot(uid: String, obj: JSONObject) {
    val scope = uid.ifBlank { "default" }
    appContext.novaDataStore.edit { prefs ->
      if (obj.has("themeMode")) prefs[Keys.THEME_MODE] = ThemeMode.fromRaw(obj.optString("themeMode")).name
      if (obj.has("notificationsEnabled")) prefs[Keys.NOTIFICATIONS_ENABLED] = obj.optBoolean("notificationsEnabled", true)
      if (obj.has("messageSoundsEnabled")) prefs[Keys.MESSAGE_SOUNDS_ENABLED] = obj.optBoolean("messageSoundsEnabled", true)
      if (obj.has("vibrateEnabled")) prefs[Keys.VIBRATE_ENABLED] = obj.optBoolean("vibrateEnabled", true)
      if (obj.has("hideNotificationPreview")) prefs[Keys.HIDE_NOTIFICATION_PREVIEW] = obj.optBoolean("hideNotificationPreview", false)
      if (obj.has("compactMessages")) prefs[Keys.COMPACT_MESSAGES] = obj.optBoolean("compactMessages", false)
      if (obj.has("messageFontScale")) {
        prefs[Keys.MESSAGE_FONT_SCALE] = obj.optDouble("messageFontScale", 1.0).toFloat().coerceIn(0.80f, 1.50f)
      }
      if (obj.has("sendByEnter")) prefs[Keys.SEND_BY_ENTER] = obj.optBoolean("sendByEnter", false)
      if (obj.has("readReceiptsEnabled")) prefs[Keys.READ_RECEIPTS_ENABLED] = obj.optBoolean("readReceiptsEnabled", true)
      if (obj.has("typingIndicatorsEnabled")) prefs[Keys.TYPING_INDICATORS_ENABLED] = obj.optBoolean("typingIndicatorsEnabled", true)
      if (obj.has("allowIncomingCalls")) prefs[Keys.ALLOW_INCOMING_CALLS] = obj.optBoolean("allowIncomingCalls", true)
      if (obj.has("lastSeenVisibility")) prefs[Keys.LAST_SEEN_VISIBILITY] = PrivacyAudience.fromRaw(obj.optString("lastSeenVisibility")).name
      if (obj.has("groupInvitePolicy")) prefs[Keys.GROUP_INVITE_POLICY] = PrivacyAudience.fromRaw(obj.optString("groupInvitePolicy")).name
      if (obj.has("autoCacheMedia")) prefs[Keys.AUTO_CACHE_MEDIA] = obj.optBoolean("autoCacheMedia", true)
      if (obj.has("perfMode")) prefs[Keys.PERF_MODE] = NovaPerfMode.fromRaw(obj.optString("perfMode")).name
      if (obj.has("glassBlurIntensityDp")) {
        prefs[Keys.GLASS_BLUR_INTENSITY_DP] = obj.optDouble("glassBlurIntensityDp", 18.0).toFloat().coerceIn(0f, 32f)
      }
      if (obj.has("glassNeonColor")) {
        prefs[Keys.GLASS_NEON_COLOR] = NovaGlassNeonColor.fromRaw(obj.optString("glassNeonColor")).name
      }
      if (obj.has("liquidGlassEnabled")) {
        prefs[Keys.LIQUID_GLASS_ENABLED] = obj.optBoolean("liquidGlassEnabled", true)
      }
      if (obj.has("shareListeningStatus")) {
        prefs[Keys.SHARE_LISTENING_STATUS] = obj.optBoolean("shareListeningStatus", true)
      }
      if (obj.has("encryptMessagesEnabled")) prefs[Keys.ENCRYPT_MESSAGES_ENABLED] = obj.optBoolean("encryptMessagesEnabled", false)
      val reaction = obj.optString("quickReactionEmoji")
      if (reaction.isNotBlank()) prefs[Keys.QUICK_REACTION_EMOJI] = reaction.take(16)
      if (obj.has("defaultWallpaperTheme")) {
        val wp = ChatWallpaperTheme.fromRaw(obj.optString("defaultWallpaperTheme")).name
        prefs[Keys.DEFAULT_WALLPAPER_THEME] = wp
        if (!obj.has("defaultWallpaperRaw")) prefs[Keys.DEFAULT_WALLPAPER_RAW] = wp
      }
      if (obj.has("defaultWallpaperRaw")) {
        val rawWp = obj.optString("defaultWallpaperRaw").trim().take(40)
        if (rawWp.isNotBlank() && !ChatWallpaperResolver.isCustomImageRaw(rawWp)) {
          prefs[Keys.DEFAULT_WALLPAPER_RAW] = rawWp
        }
      }
      if (obj.has("defaultWallpaperDimPercent")) {
        prefs[Keys.DEFAULT_WALLPAPER_DIM_PERCENT] = obj.optInt("defaultWallpaperDimPercent", 25).coerceIn(0, 75)
      }
      if (obj.has("defaultBubbleTransparency")) {
        prefs[Keys.DEFAULT_BUBBLE_TRANSPARENCY] = obj.optBoolean("defaultBubbleTransparency", false)
      }
      if (obj.has("defaultWallpaperPattern")) prefs[Keys.DEFAULT_WALLPAPER_PATTERN] = ChatWallpaperPattern.fromRaw(obj.optString("defaultWallpaperPattern")).name
      if (obj.has("defaultBubbleAccent")) prefs[Keys.DEFAULT_BUBBLE_ACCENT] = ChatBubbleAccent.fromRaw(obj.optString("defaultBubbleAccent")).name
      if (obj.has("defaultBubbleShape")) prefs[Keys.DEFAULT_BUBBLE_SHAPE] = ChatBubbleShapeStyle.fromRaw(obj.optString("defaultBubbleShape")).name
      if (obj.has("defaultBubbleCornerRadiusDp")) {
        prefs[Keys.DEFAULT_BUBBLE_CORNER_RADIUS_DP] = obj.optInt("defaultBubbleCornerRadiusDp", 18).coerceIn(6, 28)
      }
      if (obj.has("defaultBubbleTailStyle")) prefs[Keys.DEFAULT_BUBBLE_TAIL_STYLE] = BubbleTailStyle.fromRaw(obj.optString("defaultBubbleTailStyle")).name
      if (obj.has("defaultBubbleGradientAngleDeg")) {
        prefs[Keys.DEFAULT_BUBBLE_GRADIENT_ANGLE_DEG] = obj.optInt("defaultBubbleGradientAngleDeg", 135).coerceIn(0, 315)
      }
      if (obj.has("defaultDirectSelfDestructSec")) {
        prefs[Keys.DEFAULT_DIRECT_SELF_DESTRUCT_SEC] = obj.optInt("defaultDirectSelfDestructSec", 0).coerceIn(0, 604_800)
      }
      if (obj.has("messengerAccent")) prefs[Keys.MESSENGER_ACCENT] = MessengerAccentPalette.fromRaw(obj.optString("messengerAccent")).name
      if (obj.has("avatarCornerStyle")) prefs[Keys.AVATAR_CORNER_STYLE] = AvatarCornerStyle.fromRaw(obj.optString("avatarCornerStyle")).name
      if (obj.has("uiAnimationsEnabled")) prefs[Keys.UI_ANIMATIONS_ENABLED] = obj.optBoolean("uiAnimationsEnabled", true)
      if (obj.has("animatedAvatarsEnabled")) prefs[Keys.ANIMATED_AVATARS_ENABLED] = obj.optBoolean("animatedAvatarsEnabled", true)
      if (obj.has("autoPlayGifs")) prefs[Keys.AUTO_PLAY_GIFS] = obj.optBoolean("autoPlayGifs", true)
      if (obj.has("hapticFeedbackEnabled")) prefs[Keys.HAPTIC_FEEDBACK_ENABLED] = obj.optBoolean("hapticFeedbackEnabled", true)
      if (obj.has("showTimestampsSeconds")) prefs[Keys.SHOW_TIMESTAMPS_SECONDS] = obj.optBoolean("showTimestampsSeconds", false)
      if (obj.has("linkPreviewsEnabled")) prefs[Keys.LINK_PREVIEWS_ENABLED] = obj.optBoolean("linkPreviewsEnabled", true)
      if (obj.has("updateNotificationsEnabled")) prefs[Keys.UPDATE_NOTIFICATIONS_ENABLED] = obj.optBoolean("updateNotificationsEnabled", true)
      if (obj.has("secretChatScreenProtection")) prefs[Keys.SECRET_CHAT_SCREEN_PROTECTION] = obj.optBoolean("secretChatScreenProtection", true)
      if (obj.has("dndEnabled")) prefs[Keys.DND_ENABLED] = obj.optBoolean("dndEnabled", false)
      if (obj.has("quietHoursEnabled")) prefs[Keys.QUIET_HOURS_ENABLED] = obj.optBoolean("quietHoursEnabled", false)
      if (obj.has("quietHoursStartMinute")) prefs[Keys.QUIET_HOURS_START_MIN] = obj.optInt("quietHoursStartMinute", 23 * 60).coerceIn(0, 1439)
      if (obj.has("quietHoursEndMinute")) prefs[Keys.QUIET_HOURS_END_MIN] = obj.optInt("quietHoursEndMinute", 8 * 60).coerceIn(0, 1439)
      if (obj.has("notificationCooldownSec")) prefs[Keys.NOTIFICATION_COOLDOWN_SEC] = obj.optInt("notificationCooldownSec", 3).coerceIn(0, 120)
      if (obj.has("liteResourceMode")) prefs[Keys.LITE_RESOURCE_MODE] = obj.optBoolean("liteResourceMode", false)
      if (obj.has("showStoriesStrip")) prefs[Keys.SHOW_STORIES_STRIP] = obj.optBoolean("showStoriesStrip", true)
      if (obj.has("showGamesTab")) prefs[Keys.SHOW_GAMES_TAB] = obj.optBoolean("showGamesTab", true)
      if (obj.has("showMusicPlayerFeature")) prefs[Keys.SHOW_MUSIC_PLAYER_FEATURE] = obj.optBoolean("showMusicPlayerFeature", true)
      if (obj.has("appLanguage")) prefs[Keys.APP_LANGUAGE] = NovaAppLanguage.fromRaw(obj.optString("appLanguage")).code
      if (obj.has("appFont")) prefs[Keys.APP_FONT] = NovaAppFont.fromRaw(obj.optString("appFont")).name

      val draftsJson = obj.optString("draftsJson")
      if (draftsJson.isNotBlank()) prefs[Keys.chatDraftsJson(scope)] = draftsJson
      val archivedJson = obj.optString("archivedChatsJson")
      if (archivedJson.isNotBlank()) prefs[Keys.archivedChatsJson(scope)] = archivedJson
      val pinnedJson = obj.optString("pinnedChatsJson")
      if (pinnedJson.isNotBlank()) prefs[Keys.pinnedChatsJson(scope)] = pinnedJson
      val stickerPacksJson = obj.optString("installedStickerPacksJson")
      if (stickerPacksJson.isNotBlank()) prefs[Keys.installedStickerPacksJson(scope)] = stickerPacksJson
      val storagePacksJson = obj.optString("installedStoragePacksJson")
      if (storagePacksJson.isNotBlank()) prefs[Keys.installedStoragePacksJson(scope)] = storagePacksJson
      val customPacksJson = obj.optString("customStickerPacksJson")
      if (customPacksJson.isNotBlank()) prefs[Keys.customStickerPacksJson(scope)] = customPacksJson
      val favStickersJson = obj.optString("favoriteCustomStickersJson")
      if (favStickersJson.isNotBlank()) prefs[Keys.favoriteCustomStickersJson(scope)] = favStickersJson
      val foldersJson = obj.optString("chatFoldersJson")
      if (foldersJson.isNotBlank()) prefs[Keys.chatFoldersJson(scope)] = foldersJson
      val lockedJson = obj.optString("lockedChatsJson")
      if (lockedJson.isNotBlank()) prefs[Keys.lockedChatsJson(scope)] = lockedJson
      val aliasesJson = obj.optString("directAliasesJson")
      if (aliasesJson.isNotBlank()) prefs[Keys.directAliasesJson(scope)] = aliasesJson
      val notesJson = obj.optString("peerNotesJson")
      if (notesJson.isNotBlank()) prefs[Keys.peerNotesJson(scope)] = notesJson
      val playlistsJson = obj.optString("musicPlaylistsJson")
      if (playlistsJson.isNotBlank()) prefs[Keys.musicPlaylistsJson(scope)] = playlistsJson
      val musicFavoritesJson = obj.optString("musicFavoritesJson")
      if (musicFavoritesJson.isNotBlank()) prefs[Keys.musicFavoritesJson(scope)] = musicFavoritesJson
      val selfDestructTimersJson = obj.optString("chatSelfDestructTimersJson")
      if (selfDestructTimersJson.isNotBlank()) prefs[Keys.chatSelfDestructTimersJson(scope)] = selfDestructTimersJson
      val alertProfilesJson = obj.optString("chatAlertProfilesJson")
      if (alertProfilesJson.isNotBlank()) {
        prefs[Keys.chatAlertProfilesJson(scope)] = alertProfilesJson
        mirrorChatAlertProfilesBgPref(alertProfilesJson)
      }
    }
  }

  private fun decodeMusicTracks(raw: String): List<NovaMusicTrack> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val id = obj.optString("id")
          val title = obj.optString("title")
          if (id.isBlank() || title.isBlank()) continue
          val source = runCatching {
            MusicTrackSource.valueOf(obj.optString("source", MusicTrackSource.LOCAL_FILE.name))
          }.getOrDefault(MusicTrackSource.LOCAL_FILE)
          add(
            NovaMusicTrack(
              id = id,
              title = title,
              artist = obj.optString("artist", "Неизвестный исполнитель"),
              durationMs = obj.optLong("durationMs", 0L),
              localFilePath = obj.optString("localFilePath"),
              messageId = obj.optString("messageId"),
              chatId = obj.optString("chatId"),
              mimeType = obj.optString("mimeType", "audio/mpeg"),
              source = source,
              coverColorSeed = obj.optLong("coverColorSeed", 0xFF0EA5E9L),
              addedAtMillis = obj.optLong("addedAtMillis", 0L),
            ),
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun encodeMusicTracks(tracks: List<NovaMusicTrack>): String {
    val arr = JSONArray()
    tracks.distinctBy { it.id }.forEach { t ->
      arr.put(
        JSONObject().apply {
          put("id", t.id)
          put("title", t.title)
          put("artist", t.artist)
          put("durationMs", t.durationMs)
          put("localFilePath", t.localFilePath)
          put("messageId", t.messageId)
          put("chatId", t.chatId)
          put("mimeType", t.mimeType)
          put("source", t.source.name)
          put("coverColorSeed", t.coverColorSeed)
          put("addedAtMillis", t.addedAtMillis)
        },
      )
    }
    return arr.toString()
  }

  private fun decodeMusicPlaylists(raw: String): List<MusicPlaylist> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val id = obj.optString("id")
          val name = obj.optString("name")
          if (id.isBlank() || name.isBlank()) continue
          val idsArr = obj.optJSONArray("trackIds") ?: JSONArray()
          val trackIds = buildList {
            for (j in 0 until idsArr.length()) {
              val tid = idsArr.optString(j)
              if (tid.isNotBlank()) add(tid)
            }
          }
          add(MusicPlaylist(id = id, name = name, trackIds = trackIds))
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun encodeMusicPlaylists(playlists: List<MusicPlaylist>): String {
    val arr = JSONArray()
    playlists.distinctBy { it.id }.forEach { pl ->
      arr.put(
        JSONObject().apply {
          put("id", pl.id)
          put("name", pl.name)
          put("trackIds", JSONArray().apply { pl.trackIds.distinct().forEach { put(it) } })
        },
      )
    }
    return arr.toString()
  }

  private fun encodeCloudBackupSummary(summary: CloudBackupSummary): String =
    JSONObject().apply {
      put("createdAtMillis", summary.createdAtMillis)
      put("chatCount", summary.chatCount)
      put("messageCount", summary.messageCount)
      put("sizeBytes", summary.sizeBytes)
      put("keyFingerprint", summary.keyFingerprint)
      put("storagePath", summary.storagePath)
    }.toString()

  private fun decodeCloudBackupSummary(raw: String): CloudBackupSummary? {
    if (raw.isBlank()) return null
    return runCatching {
      val obj = JSONObject(raw)
      CloudBackupSummary(
        createdAtMillis = obj.optLong("createdAtMillis", 0L),
        chatCount = obj.optInt("chatCount", 0),
        messageCount = obj.optInt("messageCount", 0),
        sizeBytes = obj.optLong("sizeBytes", 0L),
        keyFingerprint = obj.optString("keyFingerprint"),
        storagePath = obj.optString("storagePath"),
      )
    }.getOrNull()
  }
}
