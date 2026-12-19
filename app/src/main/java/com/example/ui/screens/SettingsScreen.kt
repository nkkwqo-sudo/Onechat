package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsPaused
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.NovaSettingsState
import com.example.data.model.AppMode
import com.example.data.model.AppUpdateInfo
import com.example.data.model.AvatarCornerStyle
import com.example.data.model.BubbleTailStyle
import com.example.data.model.ChatBubbleAccent
import com.example.data.model.ChatBubbleShapeStyle
import com.example.data.model.ChatFontScale
import com.example.data.model.ChatNotificationAlertProfile
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.ChatWallpaperPattern
import com.example.data.model.ChatWallpaperResolver
import com.example.data.model.ChatWallpaperTheme
import com.example.data.model.CloudBackupUiState
import com.example.data.model.DecryptedMessage
import com.example.data.model.MessengerAccentPalette
import com.example.data.model.NotificationAlertTone
import com.example.data.model.NovaAppFont
import com.example.data.model.NovaSelfDestructFormatter
import com.example.data.model.PrivacyAudience
import com.example.data.model.QUICK_REACTIONS
import com.example.data.model.ThemeMode
import com.example.data.model.VibrationPatternPreset
import com.example.data.remote.AppUpdateDownloadState
import com.example.data.remote.NovaNotifications
import com.example.performance.NovaOptimizationReport
import com.example.performance.NovaPerfConfig
import com.example.performance.NovaPerfMode
import com.example.security.BiometricCapability
import com.example.security.NovaBiometricManager
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.FilterChipDefaults
import com.example.ui.components.ChatWallpaperStudioSection
import com.example.ui.components.NovaGlassCard
import com.example.ui.components.NovaGlassIconBadge
import com.example.ui.components.NovaGlassStatusPill
import com.example.ui.components.novaAngledGradientBrush
import com.example.ui.components.novaBubbleSurfaceShape
import com.example.ui.components.novaBubbleTailDecoration
import com.example.ui.components.novaGlassAmbientBackground
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaMotion
import com.example.ui.theme.NovaTheme
import com.example.ui.theme.novaBodyFontFamilyFor
import com.example.ui.theme.novaDisplayFontFamilyFor
import com.example.ui.theme.staggeredReveal
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.launch

private enum class SettingsCategory(val labelRu: String) {
  ALL("Все"),
  APPEARANCE("Вид"),
  CHATS("Чаты"),
  PRIVACY("Приватность"),
  ACCOUNT("Аккаунт"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  settings: NovaSettingsState,
  @Suppress("UNUSED_PARAMETER") perfConfig: NovaPerfConfig? = null,
  @Suppress("UNUSED_PARAMETER") effectiveAppMode: AppMode = AppMode.STANDARD,
  @Suppress("UNUSED_PARAMETER") isPasswordVerified: Boolean = false,
  @Suppress("UNUSED_PARAMETER") onSwitchAppMode: (AppMode) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onOpenPasswordVerification: () -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onResetPasswordVerification: () -> Unit = {},
  onSetThemeMode: (ThemeMode) -> Unit,
  @Suppress("UNUSED_PARAMETER") onSetPerfMode: (NovaPerfMode) -> Unit = {},
  onSetNotificationsEnabled: (Boolean) -> Unit,
  onSetMessageSoundsEnabled: (Boolean) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onTestMessageSound: () -> Unit = {},
  onSetCompactMessages: (Boolean) -> Unit,
  onSetPasscode: (String) -> Unit,
  onDisablePasscode: () -> Unit,
  onSetBiometricEnabled: (Boolean) -> Unit = {},
  onLockNow: () -> Unit,
  @Suppress("UNUSED_PARAMETER") onRotateE2eeKeys: () -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onOpenFeatures: () -> Unit = {},
  onSignOut: () -> Unit,
  isDeletingAccount: Boolean = false,
  onDeleteAccount: () -> Unit = {},
  currentUserId: String = "",
  currentGoogleEmail: String = "",
  isGoogleEmailBound: Boolean = true,
  onBindGoogleEmail: (String) -> Unit = {},
  onPrepareGoogleLink: suspend () -> Unit = {},
  onCancelGoogleLink: suspend () -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onSetEncryptMessagesEnabled: (Boolean) -> Unit = {},
  onSetLockTimeoutSeconds: (Int) -> Unit = {},
  onSetVibrateEnabled: (Boolean) -> Unit = {},
  onSetHideNotificationPreview: (Boolean) -> Unit = {},
  onSetMessageFontScale: (Float) -> Unit = {},
  onSetSendByEnter: (Boolean) -> Unit = {},
  onSetReadReceiptsEnabled: (Boolean) -> Unit = {},
  onSetTypingIndicatorsEnabled: (Boolean) -> Unit = {},
  onSetAllowIncomingCalls: (Boolean) -> Unit = {},
  onSetAutoCacheMedia: (Boolean) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onClearCache: () -> Unit = {},
  onSetLastSeenVisibility: (PrivacyAudience) -> Unit = {},
  onSetGroupInvitePolicy: (PrivacyAudience) -> Unit = {},
  onOpenStickerManager: () -> Unit = {},
  onSetQuickReactionEmoji: (String) -> Unit = {},
  onSetDefaultWallpaperTheme: (ChatWallpaperTheme) -> Unit = {},
  onSetDefaultWallpaperRaw: (String) -> Unit = {},
  onPickDefaultWallpaperImage: (Uri) -> Unit = {},
  onClearDefaultWallpaperImage: () -> Unit = {},
  onSetDefaultWallpaperDimPercent: (Int) -> Unit = {},
  onSetDefaultBubbleTransparency: (Boolean) -> Unit = {},
  onSetMessengerAccent: (MessengerAccentPalette) -> Unit = {},
  onSetAppFont: (NovaAppFont) -> Unit = {},
  onSetAvatarCornerStyle: (AvatarCornerStyle) -> Unit = {},
  onSetDefaultWallpaperPattern: (ChatWallpaperPattern) -> Unit = {},
  onSetDefaultBubbleAccent: (ChatBubbleAccent) -> Unit = {},
  onSetDefaultBubbleShape: (ChatBubbleShapeStyle) -> Unit = {},
  onSetDefaultDirectSelfDestructSec: (Int) -> Unit = {},
  onResetAppearanceDefaults: () -> Unit = {},
  onSetAnimatedAvatarsEnabled: (Boolean) -> Unit = {},
  onSetAutoPlayGifs: (Boolean) -> Unit = {},
  onSetHapticFeedbackEnabled: (Boolean) -> Unit = {},
  onSetShowTimestampsSeconds: (Boolean) -> Unit = {},
  onSetLinkPreviewsEnabled: (Boolean) -> Unit = {},
  onEnableEveryonePermissions: () -> Unit = {},
  @Suppress("UNUSED_PARAMETER") availableAppUpdate: AppUpdateInfo? = null,
  @Suppress("UNUSED_PARAMETER") isCheckingForUpdates: Boolean = false,
  @Suppress("UNUSED_PARAMETER") lastUpdateCheckError: String? = null,
  @Suppress("UNUSED_PARAMETER") updateDownloadState: AppUpdateDownloadState = AppUpdateDownloadState.Idle,
  @Suppress("UNUSED_PARAMETER") onSetUpdateNotificationsEnabled: (Boolean) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onCheckForUpdates: () -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onStartUpdateDownload: (AppUpdateInfo?) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onCancelUpdateDownload: () -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onOpenDownloadedUpdate: () -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onApplyUpdateAndRestart: (AppUpdateInfo) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onTriggerExternalTestNotification: () -> Unit = {},
  cloudBackupState: CloudBackupUiState = CloudBackupUiState(),
  onCreateCloudBackup: (String) -> Unit = {},
  onRestoreCloudBackup: (String) -> Unit = {},
  onDeleteCloudBackup: () -> Unit = {},
  onRefreshCloudBackupMetadata: () -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onClearSearchHistory: () -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onSmartClearCache: (Boolean) -> Unit = {},
  onSetDefaultBubbleCornerRadiusDp: (Int) -> Unit = {},
  onSetDefaultBubbleTailStyle: (BubbleTailStyle) -> Unit = {},
  onSetDefaultBubbleGradientAngleDeg: (Int) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") lastOptimizationReport: NovaOptimizationReport? = null,
  @Suppress("UNUSED_PARAMETER") onRunDeepOptimization: () -> Unit = {},
  onSetSecretChatScreenProtection: (Boolean) -> Unit = {},
  chatsList: List<ChatRoom> = emptyList(),
  chatAlertProfiles: Map<String, ChatNotificationAlertProfile> = emptyMap(),
  onSetChatAlertProfile: (ChatNotificationAlertProfile) -> Unit = {},
  onResetChatAlertProfile: (String) -> Unit = {},
  onPreviewChatAlertProfile: (ChatNotificationAlertProfile) -> Unit = {},
  onSetDndEnabled: (Boolean) -> Unit = {},
  onSetQuietHoursEnabled: (Boolean) -> Unit = {},
  onOpenNotificationCalibration: (() -> Unit)? = null,
  @Suppress("UNUSED_PARAMETER") analyticsMessagesByChat: Map<String, List<DecryptedMessage>> = emptyMap(),
  peerDisplayNames: Map<String, String> = emptyMap(),
  onOpenConsole: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember { CredentialManager.create(context) }
  var isBindingGoogle by remember(currentUserId) { mutableStateOf(false) }
  var bindGoogleError by remember(currentUserId) { mutableStateOf<String?>(null) }
  var hasNotifPerm by remember { mutableStateOf(NovaNotifications.hasNotificationPermission(context)) }
  var systemNotificationsActive by remember {
    mutableStateOf(NovaNotifications.areSystemNotificationsEnabled(context))
  }
  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasNotifPerm = NovaNotifications.hasNotificationPermission(context)
        systemNotificationsActive = NovaNotifications.areSystemNotificationsEnabled(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }
  var biometricCapability by remember { mutableStateOf(NovaBiometricManager.checkCapability(context)) }
  var biometricErrorMessage by remember { mutableStateOf<String?>(null) }
  var showPinDialog by remember { mutableStateOf(false) }
  var showDeleteAccountDialog by remember { mutableStateOf(false) }
  var cloudBackupPassphraseMode by remember { mutableStateOf<String?>(null) }
  var cloudBackupPassphraseInput by remember { mutableStateOf("") }
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf(SettingsCategory.ALL) }
  val listState = rememberLazyListState()
  val showScrollToTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 2 } }

  val matchesQuery: (String) -> Boolean = remember(searchQuery) {
    { keywords ->
      val q = searchQuery.trim()
      q.isEmpty() || keywords.contains(q, ignoreCase = true)
    }
  }
  val hasSearch = searchQuery.isNotBlank()
  fun inCat(vararg cats: SettingsCategory): Boolean =
    hasSearch || selectedCategory == SettingsCategory.ALL || selectedCategory in cats

  val notifPermLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasNotifPerm = granted
    systemNotificationsActive = NovaNotifications.areSystemNotificationsEnabled(context)
    if (granted) onSetNotificationsEnabled(true)
  }

  val showGoogle = inCat(SettingsCategory.ACCOUNT) && matchesQuery("google почта аккаунт облако синхронизация")
  val showAppearance = inCat(SettingsCategory.APPEARANCE) && matchesQuery("тема оформление компактный размер шрифт текст стикеры обои фон сетка узор анимация аватары акцент градиент пузыри углы форма сброс")
  val showChatInput = inCat(SettingsCategory.CHATS) && matchesQuery("чаты ввод enter отправка медиа автокэширование реакция gif гифки автовоспроизведение вибрация отклик секунды время ссылки предпросмотр таймер автоудаление самоуничтожение личные")
  val showPrivacySection = inCat(SettingsCategory.PRIVACY) && matchesQuery("конфиденциальность видимость был в сети статус группы приглашения кто видит")
  val showPrivacyCalls = inCat(SettingsCategory.PRIVACY) && matchesQuery("приватность прочтение галочки печатает звонки скрывать текст")
  val showSecurity = inCat(SettingsCategory.PRIVACY) && matchesQuery("безопасность код пароль pin биометрия отпечаток автоблокировка защита экрана")
  val showNotifications = inCat(SettingsCategory.CHATS) && matchesQuery("уведомления звук вибрация тихие часы dnd калибровка тон рингтон мелодия группа чат")
  val showCloudBackup = inCat(SettingsCategory.ACCOUNT, SettingsCategory.PRIVACY) && matchesQuery("бэкап backup резерв облако storage восстановить копия")
  val showAccountActions = inCat(SettingsCategory.ACCOUNT) && matchesQuery("выйти удалить аккаунт")
  val hasAnyMatch = showGoogle || showAppearance ||
    showChatInput || showPrivacySection || showPrivacyCalls || showSecurity ||
    showNotifications || showCloudBackup || showAccountActions

  Scaffold(
    modifier = modifier.novaGlassAmbientBackground(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text("Настройки", fontWeight = FontWeight.Bold)
            Text(
              text = "Вид • Чаты • Приватность • Аккаунт",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
        actions = {
          if (onOpenConsole != null) {
            IconButton(
              onClick = onOpenConsole,
              modifier = Modifier.testTag("settings_open_console_button"),
            ) {
              NovaGlassIconBadge(
                icon = Icons.Filled.Terminal,
                tint = NovaCyan,
                size = 34.dp,
                iconSize = 18.dp,
                contentDescription = "Открыть консоль и диагностику",
              )
            }
          }
          AnimatedVisibility(
            visible = showScrollToTop,
            enter = NovaMotion.chipBarEnter(),
            exit = NovaMotion.chipBarExit(),
          ) {
            FilledTonalButton(
              onClick = { scope.launch { listState.animateScrollToItem(0) } },
              shape = CircleShape,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier
                .padding(end = 8.dp)
                .height(48.dp)
                .testTag("settings_scroll_to_top_button"),
            ) {
              Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Наверх", modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Наверх")
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
          scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        ),
      )
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .imePadding()
        .navigationBarsPadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      val contentMaxWidth = if (maxWidth >= 700.dp) 840.dp else 680.dp
      val horizontalPad = if (maxWidth >= 600.dp) 20.dp else 14.dp
      LazyColumn(
        state = listState,
        modifier = Modifier
          .widthIn(max = contentMaxWidth)
          .fillMaxSize()
          .testTag("settings_list"),
        contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Glass Pill Settings Search Bar
        item(key = "settings_search_bar", contentType = "settings_search") {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it.take(64) },
            placeholder = { Text("Поиск по настройкам (обои, звук, приватность...)") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(
                  onClick = { searchQuery = "" },
                  modifier = Modifier.testTag("settings_clear_search_button"),
                ) {
                  Icon(Icons.Filled.Close, contentDescription = "Очистить поиск")
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
              unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
              focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.58f),
              unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("settings_search_input"),
          )
        }

        // Settings Category Filter Chips
        item(key = "settings_category_pills") {
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            items(SettingsCategory.entries) { category ->
              val isSelected = selectedCategory == category
              FilterChip(
                selected = isSelected,
                onClick = { selectedCategory = category },
                label = {
                  Text(
                    text = category.labelRu,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                  )
                },
                colors = FilterChipDefaults.filterChipColors(
                  containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                  selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                border = FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = isSelected,
                  borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.30f),
                  selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                ),
                modifier = Modifier.testTag("settings_category_${category.name}"),
              )
            }
          }
        }

        if (!hasAnyMatch) {
          item(key = "settings_search_empty", contentType = "settings_card") {
            NovaGlassCard(
              modifier = Modifier
                .animateItem()
                .testTag("settings_search_empty"),
            ) {
              Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                NovaGlassIconBadge(
                  icon = Icons.Filled.Search,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Text("Ничего не найдено", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                  "Попробуйте другой запрос: «обои», «приватность», «уведомления» или «бэкап».",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        // Bind Google Account Card ("Привяжите Google почту")
        if (showGoogle) {
        item(key = "settings_google_bind", contentType = "settings_card") {
          NovaGlassCard(
            containerColor = if (isGoogleEmailBound) null else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.62f),
            accentBorderColor = if (isGoogleEmailBound) NovaCyan else MaterialTheme.colorScheme.tertiary,
            highlighted = !isGoogleEmailBound,
            modifier = Modifier
              .animateItem()
              .staggeredReveal(0, selectedCategory)
              .testTag("settings_google_bind_card"),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                NovaGlassIconBadge(
                  icon = if (isGoogleEmailBound) Icons.Filled.CheckCircle else Icons.Filled.AccountCircle,
                  tint = if (isGoogleEmailBound) NovaCyan else MaterialTheme.colorScheme.tertiary,
                )
                Text(
                  text = if (isGoogleEmailBound) "Google почта привязана" else "Привяжите Google почту",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.weight(1f),
                )
                if (isGoogleEmailBound) {
                  NovaGlassStatusPill(text = "Активен", accentColor = NovaCyan)
                }
              }
              Text(
                text = if (isGoogleEmailBound) {
                  "Привязанный аккаунт Google: ${currentGoogleEmail.ifBlank { "Активен" }}"
                } else {
                  "Привяжите Google почту для облачной синхронизации чатов, контактов и резервного восстановления."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (!isGoogleEmailBound) {
                Button(
                  onClick = {
                    val isLocal = currentUserId.startsWith("local_")
                    val activeEmail = if (isLocal) "" else Firebase.auth.currentUser?.email.orEmpty().ifBlank { currentGoogleEmail }
                    isBindingGoogle = true
                    bindGoogleError = null
                    scope.launch {
                      onPrepareGoogleLink()
                      onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                          isBindingGoogle = false
                          if (!isLocal) {
                            val pickedEmail = Firebase.auth.currentUser?.email.orEmpty().ifBlank { activeEmail }
                            if (pickedEmail.isNotBlank()) {
                              onBindGoogleEmail(pickedEmail)
                            } else {
                              bindGoogleError = "Google аккаунт не вернул email"
                            }
                          }
                        },
                        onAuthError = { msg ->
                          isBindingGoogle = false
                          scope.launch { onCancelGoogleLink() }
                          if (!isLocal && activeEmail.isNotBlank()) {
                            onBindGoogleEmail(activeEmail)
                          } else {
                            bindGoogleError = msg
                          }
                        },
                        scope = scope,
                        onAuthCancelled = {
                          isBindingGoogle = false
                          scope.launch { onCancelGoogleLink() }
                        },
                      )
                    }
                  },
                  enabled = !isBindingGoogle,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_bind_google_button"),
                ) {
                  if (isBindingGoogle) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(18.dp),
                      strokeWidth = 2.dp,
                      color = MaterialTheme.colorScheme.onPrimary,
                    )
                  } else {
                    Icon(Icons.Filled.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Привязать Google почту")
                  }
                }
                bindGoogleError?.let { err ->
                  Text(
                    text = err,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                  )
                }
              }
            }
          }
        }
        }

        // Theme, Font Scale & Appearance
        if (showAppearance) {
        item(key = "settings_appearance", contentType = "settings_card") {
          NovaGlassCard(
            modifier = Modifier
              .animateItem()
              .staggeredReveal(1, selectedCategory),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                NovaGlassIconBadge(
                  icon = Icons.Filled.DarkMode,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Оформление и текст", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                ThemeMode.entries.forEach { mode ->
                  val selected = settings.themeMode == mode
                  NovaTheme(themeMode = mode) {
                    val previewColors = MaterialTheme.colorScheme
                    Surface(
                      shape = RoundedCornerShape(16.dp),
                      color = previewColors.surfaceContainerLow,
                      border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) previewColors.primary else previewColors.outline.copy(alpha = 0.35f),
                      ),
                      modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSetThemeMode(mode) }
                        .testTag("theme_mode_${mode.name}"),
                    ) {
                      Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                      ) {
                        Box(
                          modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(previewColors.background)
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        ) {
                          Box(
                            modifier = Modifier
                              .align(Alignment.CenterStart)
                              .width(26.dp)
                              .height(10.dp)
                              .clip(RoundedCornerShape(5.dp))
                              .background(previewColors.surfaceContainerHigh),
                          )
                          Box(
                            modifier = Modifier
                              .align(Alignment.CenterEnd)
                              .width(22.dp)
                              .height(10.dp)
                              .clip(RoundedCornerShape(5.dp))
                              .background(previewColors.primary),
                          )
                        }
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                          Icon(
                            imageVector = when (mode) {
                              ThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
                              ThemeMode.DARK -> Icons.Filled.DarkMode
                              ThemeMode.LIGHT -> Icons.Filled.LightMode
                            },
                            contentDescription = null,
                            tint = if (selected) previewColors.primary else previewColors.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                          )
                          Text(
                            text = mode.labelRu,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) previewColors.primary else previewColors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                    }
                  }
                }
              }

              Text(
                text = "Размер текста сообщений (${(settings.messageFontScale * 100).toInt()}%)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              val fontScales = listOf(0.9f to "90%", 1.0f to "100%", 1.15f to "115%", 1.3f to "130%")
              SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                fontScales.forEachIndexed { index, (scale, label) ->
                  SegmentedButton(
                    selected = abs(settings.messageFontScale - scale) < 0.03f,
                    onClick = { onSetMessageFontScale(scale) },
                    shape = SegmentedButtonDefaults.itemShape(index, fontScales.size),
                    modifier = Modifier.testTag("font_scale_${(scale * 100).toInt()}"),
                  ) {
                    Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Компактный режим чатов", style = MaterialTheme.typography.titleSmall)
                  Text(
                    "Уменьшенные отступы между сообщениями",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = settings.compactMessages,
                  onCheckedChange = onSetCompactMessages,
                  modifier = Modifier.testTag("compact_messages_switch"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Анимированные аватары", style = MaterialTheme.typography.titleSmall)
                  Text(
                    "Неоновые кольца, пульс и орбита вокруг профилей",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = settings.animatedAvatarsEnabled,
                  onCheckedChange = onSetAnimatedAvatarsEnabled,
                  modifier = Modifier.testTag("settings_animated_avatars_switch"),
                )
              }

              val previewIsDark = when (settings.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
              }

              Text(
                text = "Акцент интерфейса мессенджера",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MessengerAccentPalette.entries) { palette ->
                  val selected = settings.messengerAccent == palette
                  val startColor = Color(if (previewIsDark) palette.primaryDarkHex else palette.primaryLightHex)
                  val endColor = Color(if (previewIsDark) palette.secondaryDarkHex else palette.secondaryLightHex)
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                      width = if (selected) 2.dp else 1.dp,
                      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    ),
                    modifier = Modifier
                      .clip(RoundedCornerShape(14.dp))
                      .clickable { onSetMessengerAccent(palette) }
                      .testTag("settings_messenger_accent_${palette.name}"),
                  ) {
                    Box(
                      modifier = Modifier
                        .background(Brush.linearGradient(listOf(startColor, endColor)))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                      Text(
                        text = if (selected) "✓ ${palette.labelRu}" else palette.labelRu,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      )
                    }
                  }
                }
              }

              Text(
                text = "Шрифт интерфейса и сообщений",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(NovaAppFont.entries) { fontOption ->
                  val selected = settings.appFont == fontOption
                  val titleFamily = novaDisplayFontFamilyFor(fontOption)
                  val bodyFamily = novaBodyFontFamilyFor(fontOption)
                  Surface(
                    color = if (selected) {
                      MaterialTheme.colorScheme.primaryContainer
                    } else {
                      MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                      width = if (selected) 2.dp else 1.dp,
                      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                    ),
                    modifier = Modifier
                      .clip(RoundedCornerShape(14.dp))
                      .clickable { onSetAppFont(fontOption) }
                      .testTag("settings_app_font_${fontOption.name}"),
                  ) {
                    Column(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                      verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                      Text(
                        text = if (selected) "✓ ${fontOption.labelRu}" else fontOption.labelRu,
                        fontFamily = titleFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                      )
                      Text(
                        text = fontOption.previewSample,
                        fontFamily = bodyFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
              }

              Text(
                text = "Форма аватаров",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                AvatarCornerStyle.entries.forEachIndexed { index, cornerStyle ->
                  SegmentedButton(
                    selected = settings.avatarCornerStyle == cornerStyle,
                    onClick = { onSetAvatarCornerStyle(cornerStyle) },
                    shape = SegmentedButtonDefaults.itemShape(index, AvatarCornerStyle.entries.size),
                    modifier = Modifier.testTag("settings_avatar_corner_${cornerStyle.name}"),
                  ) {
                    Text(cornerStyle.labelRu, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }

              Text(
                text = "Фон чатов по умолчанию",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              val activeDefaultRaw = settings.effectiveDefaultWallpaperRaw
              val isCustomDefaultWallpaper = ChatWallpaperResolver.isCustomGradientRaw(activeDefaultRaw) ||
                ChatWallpaperResolver.isSolidColorRaw(activeDefaultRaw) ||
                ChatWallpaperResolver.isCustomImageRaw(activeDefaultRaw)
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ChatWallpaperTheme.entries) { wp ->
                  val selected = !isCustomDefaultWallpaper && settings.defaultWallpaperTheme == wp
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                      width = if (selected) 2.dp else 1.dp,
                      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    ),
                    modifier = Modifier
                      .clip(RoundedCornerShape(14.dp))
                      .clickable {
                        onSetDefaultWallpaperTheme(wp)
                        onSetDefaultWallpaperRaw(wp.name)
                        wp.preferredPattern?.let { preferred ->
                          onSetDefaultWallpaperPattern(preferred)
                        }
                      }
                      .testTag("default_wallpaper_${wp.name}"),
                  ) {
                    Box(
                      modifier = Modifier
                        .background(
                          Brush.verticalGradient(
                            listOf(Color(wp.startHexDark), Color(wp.endHexDark)),
                          ),
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                      Text(
                        text = if (selected) "✓ ${wp.labelRu}" else wp.labelRu,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      )
                    }
                  }
                }
              }

              var showWallpaperStudio by remember { mutableStateOf(isCustomDefaultWallpaper) }
              OutlinedButton(
                onClick = { showWallpaperStudio = !showWallpaperStudio },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("settings_open_wallpaper_studio_button"),
              ) {
                Text(
                  text = when {
                    showWallpaperStudio -> "Свернуть студию фона чатов"
                    ChatWallpaperResolver.isCustomImageRaw(activeDefaultRaw) -> "Студия фона: установлено своё фото"
                    ChatWallpaperResolver.isCustomGradientRaw(activeDefaultRaw) -> "Студия фона: свой градиент"
                    ChatWallpaperResolver.isSolidColorRaw(activeDefaultRaw) -> "Студия фона: свой цвет"
                    else -> "Настроить свой градиент или фото фона"
                  },
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              AnimatedVisibility(visible = showWallpaperStudio) {
                ChatWallpaperStudioSection(
                  wallpaperRaw = activeDefaultRaw,
                  customImagePath = settings.defaultWallpaperImagePath,
                  imageTokenKey = "global_bg",
                  dimPercent = settings.defaultWallpaperDimPercent,
                  pattern = settings.defaultWallpaperPattern,
                  patternOpacity = 55,
                  bubbleTransparency = settings.defaultBubbleTransparency,
                  accent = settings.defaultBubbleAccent,
                  shapeStyle = settings.defaultBubbleShape,
                  fontScale = ChatFontScale.NORMAL,
                  isDarkTheme = previewIsDark,
                  tagPrefix = "settings",
                  showLivePreview = true,
                  showDimSliderAlways = true,
                  onWallpaperRawChange = onSetDefaultWallpaperRaw,
                  onPatternSuggested = onSetDefaultWallpaperPattern,
                  onPickImageUri = onPickDefaultWallpaperImage,
                  onClearImage = onClearDefaultWallpaperImage,
                  onDimPercentChange = onSetDefaultWallpaperDimPercent,
                )
              }

              Text(
                text = "Узор фона (включая Сетку, Волны, Соты, Космос)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ChatWallpaperPattern.entries) { pat ->
                  FilterChip(
                    selected = settings.defaultWallpaperPattern == pat,
                    onClick = { onSetDefaultWallpaperPattern(pat) },
                    label = { Text(pat.labelRu) },
                    modifier = Modifier.testTag("default_pattern_${pat.name}"),
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Полупрозрачные пузыри по умолчанию", style = MaterialTheme.typography.titleSmall)
                  Text(
                    "Мягко пропускают обои, фото и узоры сквозь сообщения",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = settings.defaultBubbleTransparency,
                  onCheckedChange = onSetDefaultBubbleTransparency,
                  modifier = Modifier.testTag("default_bubble_transparency_switch"),
                )
              }

              Text(
                text = "Акцент сообщений по умолчанию (включая градиенты)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ChatBubbleAccent.entries) { acc ->
                  val selected = settings.defaultBubbleAccent == acc
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                      width = if (selected) 2.dp else 1.dp,
                      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    ),
                    modifier = Modifier
                      .clip(RoundedCornerShape(14.dp))
                      .clickable { onSetDefaultBubbleAccent(acc) }
                      .testTag("default_bubble_accent_${acc.name}"),
                  ) {
                    Box(
                      modifier = Modifier
                        .background(
                          Brush.linearGradient(
                            listOf(
                              Color(acc.startHex(previewIsDark)),
                              Color(acc.endHex(previewIsDark)),
                            ),
                          ),
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                      Text(
                        text = if (selected) "✓ ${acc.labelRu}" else acc.labelRu,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      )
                    }
                  }
                }
              }

              Text(
                text = "Форма углов пузырей по умолчанию",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ChatBubbleShapeStyle.entries.forEachIndexed { index, shape ->
                  SegmentedButton(
                    selected = settings.defaultBubbleShape == shape,
                    onClick = { onSetDefaultBubbleShape(shape) },
                    shape = SegmentedButtonDefaults.itemShape(index, ChatBubbleShapeStyle.entries.size),
                    modifier = Modifier.testTag("default_bubble_shape_${shape.name}"),
                  ) {
                    Text(shape.labelRu, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }

              // Custom Corner Radius Slider (6..28 dp)
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Скругление углов пузырей",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "${settings.defaultBubbleCornerRadiusDp} dp",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = NovaCyan,
                )
              }
              Slider(
                value = settings.defaultBubbleCornerRadiusDp.toFloat(),
                onValueChange = { onSetDefaultBubbleCornerRadiusDp(it.toInt().coerceIn(6, 28)) },
                valueRange = 6f..28f,
                steps = 21,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("bubble_corner_radius_slider"),
              )

              // Bubble Tail Style Selector
              Text(
                text = "Стиль хвостика пузыря",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                BubbleTailStyle.entries.forEach { tail ->
                  FilterChip(
                    selected = settings.defaultBubbleTailStyle == tail,
                    onClick = { onSetDefaultBubbleTailStyle(tail) },
                    label = { Text(tail.labelRu, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("bubble_tail_style_${tail.name}"),
                  )
                }
              }

              // Bubble Gradient Angle
              Text(
                text = "Угол градиента (${settings.defaultBubbleGradientAngleDeg}°)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              val angleOptions = listOf(0, 90, 135, 180)
              SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                angleOptions.forEachIndexed { idx, deg ->
                  SegmentedButton(
                    selected = settings.defaultBubbleGradientAngleDeg == deg,
                    onClick = { onSetDefaultBubbleGradientAngleDeg(deg) },
                    shape = SegmentedButtonDefaults.itemShape(idx, angleOptions.size),
                    modifier = Modifier.testTag("bubble_gradient_angle_$deg"),
                  ) {
                    Text("$deg°")
                  }
                }
              }

              // Live Bubble Preview
              val previewShapeOut = novaBubbleSurfaceShape(
                isMine = true,
                cornerRadiusDp = settings.defaultBubbleCornerRadiusDp,
                tailStyle = settings.defaultBubbleTailStyle,
              )
              val previewShapeIn = novaBubbleSurfaceShape(
                isMine = false,
                cornerRadiusDp = settings.defaultBubbleCornerRadiusDp,
                tailStyle = settings.defaultBubbleTailStyle,
              )
              val outColors = listOf(
                Color(settings.defaultBubbleAccent.startHex(previewIsDark)),
                Color(settings.defaultBubbleAccent.endHex(previewIsDark)),
              )
              val outBrush = novaAngledGradientBrush(outColors, settings.defaultBubbleGradientAngleDeg)
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("settings_live_bubble_preview"),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = "Предпросмотр стиля пузырей",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Box(
                    modifier = Modifier
                      .align(Alignment.Start)
                      .novaBubbleTailDecoration(
                        isMine = false,
                        tailStyle = settings.defaultBubbleTailStyle,
                        solidColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                      )
                      .clip(previewShapeIn)
                      .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                      .padding(horizontal = 12.dp, vertical = 8.dp),
                  ) {
                    Text(
                      text = "Привет! Как новые хвостики?",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                  Box(
                    modifier = Modifier
                      .align(Alignment.End)
                      .novaBubbleTailDecoration(
                        isMine = true,
                        tailStyle = settings.defaultBubbleTailStyle,
                        solidColor = outColors.first(),
                        gradientBrush = outBrush,
                      )
                      .clip(previewShapeOut)
                      .background(outBrush)
                      .padding(horizontal = 12.dp, vertical = 8.dp),
                  ) {
                    Text(
                      text = "Супер плавно и ярко ✨",
                      style = MaterialTheme.typography.bodySmall,
                      color = Color.White,
                    )
                  }
                }
              }

              OutlinedButton(
                onClick = onOpenStickerManager,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("settings_open_sticker_manager_button"),
              ) {
                Icon(Icons.Filled.EmojiEmotions, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Магазин и наборы стикеров")
              }

              FilledTonalButton(
                onClick = onResetAppearanceDefaults,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(46.dp)
                  .testTag("reset_appearance_defaults_button"),
              ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Сбросить оформление по умолчанию")
              }
            }
          }
        }
        }

        // Chats & Input Behavior
        if (showChatInput) {
        item(key = "settings_chat_input", contentType = "settings_card") {
          NovaGlassCard(
            accentBorderColor = MaterialTheme.colorScheme.secondary,
            modifier = Modifier
              .animateItem()
              .staggeredReveal(2, selectedCategory),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                NovaGlassIconBadge(
                  icon = Icons.Filled.Forum,
                  tint = MaterialTheme.colorScheme.secondary,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Чаты и ввод", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Отправка клавишей Enter", style = MaterialTheme.typography.titleSmall)
                  Text(
                    "Кнопка отправки на клавиатуре сразу отправляет сообщение",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = settings.sendByEnter,
                  onCheckedChange = onSetSendByEnter,
                  modifier = Modifier.testTag("send_by_enter_switch"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Автокэширование медиа", style = MaterialTheme.typography.titleSmall)
                  Text(
                    "Сохранять превью фото и видеокружков для быстрого открытия",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = settings.autoCacheMedia,
                  onCheckedChange = onSetAutoCacheMedia,
                  modifier = Modifier.testTag("auto_cache_media_switch"),
                )
              }

              Text(
                text = "Быстрая реакция (двойной тап по сообщению)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QUICK_REACTIONS) { emoji ->
                  val isSel = settings.quickReactionEmoji == emoji
                  Surface(
                    shape = CircleShape,
                    color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = if (isSel) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                      .clip(CircleShape)
                      .clickable { onSetQuickReactionEmoji(emoji) }
                      .testTag("quick_reaction_$emoji"),
                  ) {
                    Text(
                      text = emoji,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Автовоспроизведение GIF", style = MaterialTheme.typography.titleSmall)
                  Text(
                    "Живые анимированные гифки прямо в ленте и панели выбора",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = settings.autoPlayGifs,
                  onCheckedChange = onSetAutoPlayGifs,
                  modifier = Modifier.testTag("settings_autoplay_gifs_switch"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Тактильный отклик (вибро)", style = MaterialTheme.typography.titleSmall)
                  Text(
                    "Мягкая вибрация при удержании и реакциях",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = settings.hapticFeedbackEnabled,
                  onCheckedChange = onSetHapticFeedbackEnabled,
                  modifier = Modifier.testTag("settings_haptic_switch"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Секунды во времени (ЧЧ:мм:сс)", style = MaterialTheme.typography.titleSmall)
                  Text(
                    "Точное время отправки и прочтения сообщений",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = settings.showTimestampsSeconds,
                  onCheckedChange = onSetShowTimestampsSeconds,
                  modifier = Modifier.testTag("settings_timestamps_seconds_switch"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Предпросмотр ссылок и приглашений", style = MaterialTheme.typography.titleSmall)
                  Text(
                    "Показывать карточки для notechat.me и внешних ссылок",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = settings.linkPreviewsEnabled,
                  onCheckedChange = onSetLinkPreviewsEnabled,
                  modifier = Modifier.testTag("settings_link_previews_switch"),
                )
              }

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(Icons.Filled.Timer, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(18.dp))
                Text(
                  text = "Таймер автоудаления для новых личных чатов",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              val selfDestructPresets = listOf(0 to "Выкл", 5 to "5с", 60 to "1м", 3600 to "1ч", 86400 to "24ч")
              SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                selfDestructPresets.forEachIndexed { index, (sec, label) ->
                  SegmentedButton(
                    selected = settings.defaultDirectSelfDestructSec == sec,
                    onClick = { onSetDefaultDirectSelfDestructSec(sec) },
                    shape = SegmentedButtonDefaults.itemShape(index, selfDestructPresets.size),
                    modifier = Modifier.testTag("default_self_destruct_$sec"),
                  ) {
                    Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }
            }
          }
        }
        }


        // Dedicated Privacy Section («Конфиденциальность»)
        if (showPrivacySection) {
        item(key = "settings_privacy_section", contentType = "settings_card") {
          NovaGlassCard(
            accentBorderColor = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier
              .fillMaxWidth()
              .animateItem()
              .staggeredReveal(3, selectedCategory)
              .testTag("settings_privacy_section"),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                NovaGlassIconBadge(
                  icon = Icons.Filled.VisibilityOff,
                  tint = MaterialTheme.colorScheme.tertiary,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Конфиденциальность", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }

              Text(
                text = "Кто видит статус «был в сети»",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "При скрытии времени захода другие увидят приблизительный статус «Был недавно»",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                PrivacyAudience.entries.forEachIndexed { index, audience ->
                  SegmentedButton(
                    selected = settings.lastSeenVisibility == audience,
                    onClick = { onSetLastSeenVisibility(audience) },
                    shape = SegmentedButtonDefaults.itemShape(index, PrivacyAudience.entries.size),
                    modifier = Modifier.testTag("privacy_last_seen_${audience.name}"),
                  ) {
                    Text(audience.labelRu, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }

              Text(
                text = "Кто может добавлять меня в группы",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "Ограничьте приглашения в групповые чаты только контактами или отключите полностью",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                PrivacyAudience.entries.forEachIndexed { index, audience ->
                  SegmentedButton(
                    selected = settings.groupInvitePolicy == audience,
                    onClick = { onSetGroupInvitePolicy(audience) },
                    shape = SegmentedButtonDefaults.itemShape(index, PrivacyAudience.entries.size),
                    modifier = Modifier.testTag("privacy_group_invite_${audience.name}"),
                  ) {
                    Text(audience.labelRu, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }

              OutlinedButton(
                onClick = onEnableEveryonePermissions,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("settings_allow_all_privacy_button"),
              ) {
                Text("Разрешить всем (поиск, онлайн и группы)")
              }
            }
          }
        }
        }

        // Privacy & Calls
        if (showPrivacyCalls) {
        item(key = "settings_privacy_calls", contentType = "settings_card") {
          NovaGlassCard(
            accentBorderColor = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier
              .animateItem()
              .staggeredReveal(4, selectedCategory),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                NovaGlassIconBadge(
                  icon = Icons.Filled.PrivacyTip,
                  tint = MaterialTheme.colorScheme.tertiary,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Приватность и звонки", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Отчёты о прочтении (✓✓)", style = MaterialTheme.typography.titleSmall)
                  Text(
                    "Собеседник видит, когда вы прочитали его сообщения",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = settings.readReceiptsEnabled,
                  onCheckedChange = onSetReadReceiptsEnabled,
                  modifier = Modifier.testTag("read_receipts_switch"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Индикатор «печатает...»", style = MaterialTheme.typography.titleSmall)
                  Text(
                    "Показывать другим участникам статус набора текста",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = settings.typingIndicatorsEnabled,
                  onCheckedChange = onSetTypingIndicatorsEnabled,
                  modifier = Modifier.testTag("typing_indicators_switch"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Принимать входящие звонки", style = MaterialTheme.typography.titleSmall)
                  Text(
                    if (settings.allowIncomingCalls) "Аудиозвонки разрешены" else "Входящие вызовы скрываются автоматически",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = settings.allowIncomingCalls,
                  onCheckedChange = onSetAllowIncomingCalls,
                  modifier = Modifier.testTag("allow_incoming_calls_switch"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Скрывать текст в уведомлениях", style = MaterialTheme.typography.titleSmall)
                  Text(
                    "Показывать только «Новое сообщение» без отправителя и текста",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = settings.hideNotificationPreview,
                  onCheckedChange = onSetHideNotificationPreview,
                  modifier = Modifier.testTag("hide_notif_preview_switch"),
                )
              }
            }
          }
        }
        }

        // Security, Passcode & Biometric Lock
        if (showSecurity) {
        item(key = "settings_security", contentType = "settings_card") {
          NovaGlassCard(
            accentBorderColor = if (settings.passcodeEnabled) NovaCyan else MaterialTheme.colorScheme.primary,
            highlighted = settings.passcodeEnabled,
            modifier = Modifier
              .animateItem()
              .staggeredReveal(5, selectedCategory),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                NovaGlassIconBadge(
                  icon = Icons.Filled.Lock,
                  tint = if (settings.passcodeEnabled) NovaCyan else MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = "Код-пароль и биометрия",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.weight(1f),
                )
                if (settings.passcodeEnabled) {
                  NovaGlassStatusPill(text = "Защита", accentColor = NovaCyan)
                }
              }

              Text(
                text = if (settings.passcodeEnabled) "Код-пароль активен (SHA-256 защита)" else "Код-пароль не установлен",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      modifier = Modifier.weight(1f),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Fingerprint,
                        contentDescription = null,
                        tint = if (biometricCapability.isAvailable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                      )
                      Spacer(modifier = Modifier.width(10.dp))
                      Column {
                        Text(
                          text = "Биометрия при запуске (отпечаток / лицо)",
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                          text = "${biometricCapability.labelRu} • защита чатов и приватных ключей",
                          style = MaterialTheme.typography.labelSmall,
                          color = if (biometricCapability.isAvailable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }
                    Switch(
                      checked = settings.biometricEnabled,
                      onCheckedChange = { wantEnable ->
                        biometricCapability = NovaBiometricManager.checkCapability(context)
                        biometricErrorMessage = null
                        if (!wantEnable) {
                          onSetBiometricEnabled(false)
                        } else if (!biometricCapability.isAvailable) {
                          biometricErrorMessage = biometricCapability.descriptionRu
                        } else {
                          NovaBiometricManager.authenticate(
                            context = context,
                            title = "Включить биометрическую защиту",
                            subtitle = "Подтвердите отпечаток пальца или лицо для защиты чатов и приватных ключей при запуске",
                            negativeButtonText = "Отмена",
                            onSuccess = {
                              biometricErrorMessage = null
                              onSetBiometricEnabled(true)
                            },
                            onFailedAttempt = {
                              biometricErrorMessage = "Биометрия не распознана, попробуйте ещё раз"
                            },
                            onError = { _, msg ->
                              if (msg.isNotBlank()) biometricErrorMessage = msg
                            },
                          )
                        }
                      },
                      modifier = Modifier.testTag("biometric_lock_switch"),
                    )
                  }

                  if (biometricCapability == BiometricCapability.NONE_ENROLLED) {
                    OutlinedButton(
                      onClick = {
                        runCatching { context.startActivity(NovaBiometricManager.buildBiometricEnrollIntent()) }
                      },
                      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_enroll_biometric_button"),
                    ) {
                      Text("Настроить отпечаток / лицо в Android")
                    }
                  }

                  biometricErrorMessage?.let { err ->
                    Text(
                      text = err,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.error,
                    )
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Защита экрана в секретных чатах",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "Блокирует скриншоты и запись экрана при активном таймере (FLAG_SECURE)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = settings.secretChatScreenProtection,
                  onCheckedChange = onSetSecretChatScreenProtection,
                  modifier = Modifier.testTag("settings_secret_screen_protect_switch"),
                )
              }

              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = { showPinDialog = true },
                  modifier = Modifier.weight(1f).testTag("setup_passcode_button"),
                ) {
                  Text(if (settings.passcodeEnabled) "Изменить PIN" else "Задать PIN-код")
                }
                if (settings.passcodeEnabled || settings.biometricEnabled) {
                  OutlinedButton(
                    onClick = onLockNow,
                    modifier = Modifier.testTag("lock_now_button"),
                  ) {
                    Text("Заблокировать")
                  }
                }
                if (settings.passcodeEnabled) {
                  TextButton(onClick = onDisablePasscode) {
                    Text("Снять PIN")
                  }
                }
              }
              if (settings.passcodeEnabled || settings.biometricEnabled) {
                Text(
                  text = "Автоблокировка при сворачивании",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val timeouts = listOf(0 to "Сразу", 30 to "30с", 60 to "1м", 300 to "5м")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                  timeouts.forEachIndexed { index, (sec, label) ->
                    SegmentedButton(
                      selected = settings.lockTimeoutSeconds == sec,
                      onClick = { onSetLockTimeoutSeconds(sec) },
                      shape = SegmentedButtonDefaults.itemShape(index, timeouts.size),
                      modifier = Modifier.testTag("lock_timeout_$sec"),
                    ) {
                      Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                  }
                }
              }
            }
          }
        }
        }

        // Notifications
        if (showNotifications) {
        item(key = "settings_notifications", contentType = "settings_card") {
          NovaGlassCard(
            accentBorderColor = MaterialTheme.colorScheme.secondary,
            modifier = Modifier
              .animateItem()
              .staggeredReveal(6, selectedCategory),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                NovaGlassIconBadge(
                  icon = Icons.Filled.NotificationsActive,
                  tint = MaterialTheme.colorScheme.secondary,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Уведомления", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Уведомления о новых сообщениях", modifier = Modifier.weight(1f))
                Switch(
                  checked = settings.notificationsEnabled,
                  onCheckedChange = { enabled ->
                    if (enabled && !hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                      notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                      onSetNotificationsEnabled(enabled)
                    }
                  },
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Звук сообщений и уведомлений")
                  Text(
                    text = if (settings.messageSoundsEnabled) "Включён • отправка, входящие и push" else "Выключен",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = settings.messageSoundsEnabled,
                  onCheckedChange = onSetMessageSoundsEnabled,
                  modifier = Modifier.testTag("message_sounds_switch"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Вибрация при уведомлениях")
                  Text(
                    text = if (settings.vibrateEnabled) "Включена" else "Без вибрации",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = settings.vibrateEnabled,
                  onCheckedChange = onSetVibrateEnabled,
                  modifier = Modifier.testTag("vibrate_switch"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Не беспокоить (DND)")
                  Text(
                    text = if (settings.dndEnabled) "Бесшумный режим активен вручную" else "Отключён",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = settings.dndEnabled,
                  onCheckedChange = onSetDndEnabled,
                  modifier = Modifier.testTag("dnd_switch"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Тихие часы по расписанию")
                  Text(
                    text = if (settings.quietHoursEnabled) {
                      "Активно: ${settings.quietHoursRangeLabelRu()}"
                    } else {
                      "По расписанию (${settings.quietHoursRangeLabelRu()})"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = settings.quietHoursEnabled,
                  onCheckedChange = onSetQuietHoursEnabled,
                  modifier = Modifier.testTag("quiet_hours_switch"),
                )
              }

              val systemNotificationsEnabled = systemNotificationsActive || NovaNotifications.areSystemNotificationsEnabled(context)
              Surface(
                color = if (systemNotificationsEnabled && settings.notificationsEnabled) {
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                  MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("external_notifications_status_card"),
              ) {
                Text(
                  text = if (systemNotificationsEnabled && settings.notificationsEnabled) {
                    "Внешние push-уведомления (шторка Android и фон): активны"
                  } else {
                    "Внешние уведомления ограничены — проверьте переключатель и системные настройки Android"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
              }

              if (onOpenNotificationCalibration != null) {
                FilledTonalButton(
                  onClick = onOpenNotificationCalibration,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_notification_calibration_button"),
                ) {
                  Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Открыть студию калибровки уведомлений")
                }
              }

              if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                OutlinedButton(
                  onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                  modifier = Modifier.fillMaxWidth().testTag("grant_notifications_perm_button"),
                ) {
                  Text("Разрешить системные уведомления")
                }
              }

              HorizontalDivider()

              // Per-Chat & Per-Group Custom Notification Alert Tone & Vibration Pattern
              var selectedAlertChatId by remember(chatsList) {
                mutableStateOf(chatsList.firstOrNull()?.id.orEmpty())
              }
              if (selectedAlertChatId.isNotBlank() && chatsList.none { it.id == selectedAlertChatId }) {
                selectedAlertChatId = chatsList.firstOrNull()?.id.orEmpty()
              }
              val ringtonePickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult(),
              ) { result ->
                if (result.resultCode == Activity.RESULT_OK && selectedAlertChatId.isNotBlank()) {
                  @Suppress("DEPRECATION")
                  val pickedUri = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
                  val currentProf = chatAlertProfiles[selectedAlertChatId]
                    ?: ChatNotificationAlertProfile(chatId = selectedAlertChatId)
                  if (pickedUri != null) {
                    val title = runCatching {
                      RingtoneManager.getRingtone(context, pickedUri)?.getTitle(context).orEmpty()
                    }.getOrDefault("").ifBlank { "Мелодия устройства" }
                    onSetChatAlertProfile(
                      currentProf.copy(
                        chatId = selectedAlertChatId,
                        tone = NotificationAlertTone.CUSTOM_URI,
                        customToneUri = pickedUri.toString(),
                        customToneTitle = title,
                      ),
                    )
                  } else {
                    onSetChatAlertProfile(
                      currentProf.copy(
                        chatId = selectedAlertChatId,
                        tone = NotificationAlertTone.SILENT,
                        customToneUri = "",
                        customToneTitle = "",
                      ),
                    )
                  }
                }
              }

              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("settings_chat_alert_card"),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(Icons.Filled.MusicNote, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(18.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(
                        text = "Тон и вибрация для чатов",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                    if (chatAlertProfiles.isNotEmpty()) {
                      Surface(
                        color = NovaCyan.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50),
                      ) {
                        Text(
                          text = "Настроено: ${chatAlertProfiles.size}",
                          style = MaterialTheme.typography.labelSmall,
                          color = NovaCyan,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                      }
                    }
                  }

                  if (chatsList.isEmpty()) {
                    Text(
                      text = "Создайте или откройте чат или группу, чтобы задать персональный сигнал и вибрацию.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  } else {
                    LazyRow(
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      items(chatsList, key = { it.id }) { room ->
                        val roomLabel = remember(room, peerDisplayNames, currentUserId) {
                          if (room.parsedType == ChatType.DIRECT) {
                            val peerUid = room.memberUids.firstOrNull { it != currentUserId }
                            peerUid?.let { peerDisplayNames[it] }?.takeIf { it.isNotBlank() }
                              ?: room.title.ifBlank { "Личный чат" }
                          } else {
                            val prefix = if (room.parsedType == ChatType.GROUP) "👥 " else ""
                            prefix + room.title.ifBlank { room.parsedType.labelRu }
                          }
                        }
                        val customized = chatAlertProfiles[room.id]?.isCustomized == true
                        FilterChip(
                          selected = selectedAlertChatId == room.id,
                          onClick = { selectedAlertChatId = room.id },
                          label = {
                            Text(
                              text = if (customized) "🔔 $roomLabel" else roomLabel,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                            )
                          },
                          modifier = Modifier.testTag("alert_chat_chip_${room.id}"),
                        )
                      }
                    }

                    val activeProfile = chatAlertProfiles[selectedAlertChatId]
                      ?: ChatNotificationAlertProfile(chatId = selectedAlertChatId)

                    Text(
                      text = "Активный профиль: ${activeProfile.summaryLabelRu()}",
                      style = MaterialTheme.typography.labelSmall,
                      color = NovaCyan,
                      fontWeight = FontWeight.Medium,
                      modifier = Modifier.testTag("alert_profile_summary"),
                    )

                    Text(
                      text = "Звуковой сигнал",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      val tones = NotificationAlertTone.entries.filter { it != NotificationAlertTone.CUSTOM_URI }
                      items(tones, key = { it.name }) { tone ->
                        FilterChip(
                          selected = activeProfile.tone == tone,
                          onClick = {
                            val next = activeProfile.copy(chatId = selectedAlertChatId, tone = tone)
                            onSetChatAlertProfile(next)
                            onPreviewChatAlertProfile(next.copy(vibration = VibrationPatternPreset.OFF))
                          },
                          label = { Text(tone.labelRu) },
                          modifier = Modifier.testTag("alert_tone_${tone.name}"),
                        )
                      }
                    }

                    OutlinedButton(
                      onClick = {
                        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                          putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                          putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Мелодия уведомлений для чата")
                          putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                          putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                          if (activeProfile.customToneUri.isNotBlank()) {
                            runCatching { Uri.parse(activeProfile.customToneUri) }.getOrNull()?.let { uri ->
                              putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, uri)
                            }
                          }
                        }
                        runCatching { ringtonePickerLauncher.launch(intent) }
                      },
                      modifier = Modifier.fillMaxWidth().testTag("alert_custom_ringtone_button"),
                    ) {
                      Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(
                        text = if (activeProfile.tone == NotificationAlertTone.CUSTOM_URI && activeProfile.customToneTitle.isNotBlank()) {
                          "Рингтон: ${activeProfile.customToneTitle}"
                        } else {
                          "Выбрать мелодию Android"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(Icons.Filled.Vibration, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(
                        text = "Рисунок вибрации",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    LazyRow(
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      items(VibrationPatternPreset.entries, key = { it.name }) { preset ->
                        FilterChip(
                          selected = activeProfile.vibration == preset,
                          onClick = {
                            val next = activeProfile.copy(chatId = selectedAlertChatId, vibration = preset)
                            onSetChatAlertProfile(next)
                            onPreviewChatAlertProfile(next.copy(tone = NotificationAlertTone.SILENT))
                          },
                          label = { Text(preset.labelRu) },
                          modifier = Modifier.testTag("alert_vibration_${preset.name}"),
                        )
                      }
                    }

                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      FilledTonalButton(
                        onClick = { onPreviewChatAlertProfile(activeProfile) },
                        modifier = Modifier.weight(1f).testTag("alert_preview_button"),
                      ) {
                        Text("Проверить профиль", maxLines = 1, overflow = TextOverflow.Ellipsis)
                      }
                      OutlinedButton(
                        onClick = { onResetChatAlertProfile(selectedAlertChatId) },
                        enabled = activeProfile.isCustomized,
                        modifier = Modifier.testTag("alert_reset_button"),
                      ) {
                        Text("Сбросить")
                      }
                    }
                  }
                }
              }
            }
          }
        }
        }

        if (showCloudBackup) {
        item(key = "settings_cloud_backup", contentType = "settings_card") {
          NovaGlassCard(
            accentBorderColor = NovaCyan,
            modifier = Modifier
              .animateItem()
              .staggeredReveal(7, selectedCategory)
              .testTag("cloud_backup_card"),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              val backupBusy = cloudBackupState.isCreating || cloudBackupState.isRestoring || cloudBackupState.isDeleting
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
              ) {
                NovaGlassIconBadge(
                  icon = Icons.Filled.CloudUpload,
                  tint = NovaCyan,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = "Облачный бэкап (Firebase Storage)",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.weight(1f),
                )
                IconButton(
                  onClick = onRefreshCloudBackupMetadata,
                  enabled = !backupBusy,
                  modifier = Modifier.testTag("refresh_cloud_backup_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Обновить статус резервной копии",
                    tint = NovaCyan,
                  )
                }
              }
              Text(
                text = "Зашифрованная резервная копия истории чатов, настроек и ключей E2EE (PBKDF2 + AES-256-GCM) на вашем личном пароле.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              val backupSummary = cloudBackupState.summary
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  if (backupSummary != null) {
                    val dateStr = remember(backupSummary.createdAtMillis) {
                      SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
                        .format(Date(backupSummary.createdAtMillis))
                    }
                    Text(
                      text = "Последняя копия: $dateStr",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                      color = NovaCyan,
                    )
                    Text(
                      text = "${backupSummary.chatCount} чатов • ${backupSummary.messageCount} сообщений • ${formatCacheBytes(backupSummary.sizeBytes)}",
                      style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                      text = "E2EE ключ: ${backupSummary.keyFingerprint} • ${backupSummary.storagePath}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  } else {
                    Text(
                      text = "Резервная копия в Firebase Storage пока не найдена",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              val backupPct = cloudBackupState.progressPercent
              if (backupPct != null && (cloudBackupState.isCreating || cloudBackupState.isRestoring)) {
                val pctInt = (backupPct * 100f).toInt().coerceIn(0, 100)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = if (cloudBackupState.isCreating) "Шифрование и выгрузка..." else "Загрузка и расшифровка...",
                      style = MaterialTheme.typography.labelSmall,
                      color = NovaCyan,
                    )
                    Text(
                      text = "$pctInt%",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  LinearProgressIndicator(
                    progress = { backupPct.coerceIn(0f, 1f) },
                    color = NovaCyan,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                  )
                }
              }

              cloudBackupState.lastError?.takeIf { it.isNotBlank() }?.let { err ->
                Text(
                  text = err,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.error,
                  modifier = Modifier.testTag("cloud_backup_error_text"),
                )
              }
              cloudBackupState.lastStatusMessage?.takeIf { it.isNotBlank() }?.let { ok ->
                Text(
                  text = ok,
                  style = MaterialTheme.typography.labelSmall,
                  color = NovaCyan,
                  modifier = Modifier.testTag("cloud_backup_status_text"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = {
                    cloudBackupPassphraseInput = ""
                    cloudBackupPassphraseMode = "create"
                  },
                  enabled = !backupBusy,
                  modifier = Modifier.weight(1f).height(48.dp).testTag("create_cloud_backup_button"),
                ) {
                  if (cloudBackupState.isCreating) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(16.dp),
                      strokeWidth = 2.dp,
                      color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Шифрование...", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  } else {
                    Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Создать бэкап", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
                OutlinedButton(
                  onClick = {
                    cloudBackupPassphraseInput = ""
                    cloudBackupPassphraseMode = "restore"
                  },
                  enabled = !backupBusy,
                  modifier = Modifier.weight(1f).height(48.dp).testTag("restore_cloud_backup_button"),
                ) {
                  if (cloudBackupState.isRestoring) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Загрузка...", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  } else {
                    Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Восстановить", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }

              if (backupSummary != null) {
                TextButton(
                  onClick = onDeleteCloudBackup,
                  enabled = !backupBusy,
                  colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                  modifier = Modifier.align(Alignment.End).testTag("delete_cloud_backup_button"),
                ) {
                  Text(if (cloudBackupState.isDeleting) "Удаление..." else "Удалить копию из облака")
                }
              }
            }
          }
        }
        }

        if (onOpenConsole != null && !hasSearch) {
          item(key = "settings_console_footer", contentType = "settings_card") {
            NovaGlassCard(
              cornerRadius = 18.dp,
              accentBorderColor = NovaCyan,
              onClick = onOpenConsole,
              modifier = Modifier
                .animateItem()
                .testTag("settings_console_footer_card"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                NovaGlassIconBadge(
                  icon = Icons.Filled.Terminal,
                  tint = NovaCyan,
                  size = 34.dp,
                  iconSize = 18.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Расширенные инструменты",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "Диагностика, кэш, E2EE и обновления в Консоли",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                  contentDescription = "Перейти в Консоль",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        // Sign Out & Account Deletion
        if (showAccountActions) {
        item(key = "settings_account_actions", contentType = "settings_actions") {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.animateItem()) {
            OutlinedButton(
              onClick = onSignOut,
              enabled = !isDeletingAccount,
              colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Выйти из аккаунта")
            }

            Button(
              onClick = { showDeleteAccountDialog = true },
              enabled = !isDeletingAccount,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
              ),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("delete_account_button"),
            ) {
              if (isDeletingAccount) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Удаление аккаунта...")
              } else {
                Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Удалить аккаунт")
              }
            }
          }
          Spacer(modifier = Modifier.height(24.dp))
        }
        }
      }
    }
  }

  if (showDeleteAccountDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteAccountDialog = false },
      title = { Text("Удалить аккаунт Notechat?") },
      text = {
        Text(
          "Ваш профиль в каталоге, личные настройки уведомлений, заблокированный список и ключ E2EE будут безвозвратно удалены из Firestore и Firebase Auth.",
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showDeleteAccountDialog = false
            onDeleteAccount()
          },
          colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("confirm_delete_account_button"),
        ) {
          Text("Удалить навсегда")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteAccountDialog = false }) { Text("Отмена") }
      },
    )
  }

  if (showPinDialog) {
    var pinInput by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showPinDialog = false },
      title = { Text("Установить 4-значный код-пароль") },
      text = {
        OutlinedTextField(
          value = pinInput,
          onValueChange = { next -> pinInput = next.filter { it.isDigit() }.take(4) },
          label = { Text("4 цифры PIN-кода") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("new_pin_input"),
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            if (pinInput.length == 4) {
              onSetPasscode(pinInput)
              showPinDialog = false
            }
          },
          enabled = pinInput.length == 4,
        ) { Text("Сохранить") }
      },
      dismissButton = {
        TextButton(onClick = { showPinDialog = false }) { Text("Отмена") }
      },
    )
  }

  cloudBackupPassphraseMode?.let { mode ->
    val isCreateMode = mode == "create"
    AlertDialog(
      onDismissRequest = { cloudBackupPassphraseMode = null },
      title = {
        Text(
          if (isCreateMode) "Ключ шифрования резервной копии"
          else "Расшифровка облачной копии",
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = if (isCreateMode) {
              "Введите секретный пароль (минимум 4 символа). Он защищает историю чатов, настройки и приватный ключ E2EE в Firebase Storage."
            } else {
              "Введите пароль, которым была зашифрована ваша резервная копия в Firebase Storage."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = cloudBackupPassphraseInput,
            onValueChange = { cloudBackupPassphraseInput = it.take(128) },
            label = { Text("Пароль шифрования") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("cloud_backup_passphrase_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val clean = cloudBackupPassphraseInput.trim()
            cloudBackupPassphraseMode = null
            cloudBackupPassphraseInput = ""
            if (isCreateMode) {
              onCreateCloudBackup(clean)
            } else {
              onRestoreCloudBackup(clean)
            }
          },
          enabled = cloudBackupPassphraseInput.trim().length >= 4,
          modifier = Modifier.testTag("cloud_backup_confirm_button"),
        ) {
          Text(if (isCreateMode) "Зашифровать и загрузить" else "Расшифровать и восстановить")
        }
      },
      dismissButton = {
        TextButton(onClick = { cloudBackupPassphraseMode = null }) {
          Text("Отмена")
        }
      },
      modifier = Modifier.testTag("cloud_backup_passphrase_dialog"),
    )
  }
}

private fun formatCacheBytes(bytes: Long): String = when {
  bytes < 1024L -> "$bytes Б"
  bytes < 1024L * 1024L -> "${bytes / 1024L} КБ"
  else -> String.format(Locale.US, "%.1f МБ", bytes / (1024.0 * 1024.0))
}
