package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.sp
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
import com.example.data.model.ChatWallpaperPattern
import com.example.data.model.ChatWallpaperTheme
import com.example.data.model.CloudBackupUiState
import com.example.data.model.DecryptedMessage
import com.example.data.model.LocalNovaStrings
import com.example.data.model.MessengerAccentPalette
import com.example.data.model.NovaAppFont
import com.example.data.model.NovaAppLanguage
import com.example.data.model.NovaUiStrings
import com.example.data.model.PrivacyAudience
import com.example.data.model.ThemeMode
import com.example.data.remote.AppUpdateDownloadState
import com.example.data.remote.NovaNotifications
import com.example.performance.NovaOptimizationReport
import com.example.performance.NovaPerfConfig
import com.example.performance.NovaPerfMode
import com.example.security.NovaBiometricManager
import com.example.ui.components.ChatWallpaperStudioSection
import com.example.ui.components.NovaGlassCard
import com.example.ui.components.NovaGlassIconBadge
import com.example.ui.components.NovaLanguagePickerBottomSheet
import com.example.ui.components.NovaLanguageSelectorPill
import com.example.ui.components.SettingsSecureExportCard
import com.example.ui.components.SettingsStorageEntryCard
import com.example.ui.components.SettingsStorageHelper
import com.example.ui.components.SettingsStorageManagerScreen
import com.example.ui.components.StorageCleanScope
import com.example.ui.components.StorageInspectionReport
import com.example.ui.components.novaGlassAmbientBackground
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.novaBodyFontFamilyFor
import com.example.ui.theme.novaDisplayFontFamilyFor
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  settings: NovaSettingsState,
  perfConfig: NovaPerfConfig? = null,
  @Suppress("UNUSED_PARAMETER") effectiveAppMode: AppMode = AppMode.STANDARD,
  @Suppress("UNUSED_PARAMETER") isPasswordVerified: Boolean = false,
  @Suppress("UNUSED_PARAMETER") onSwitchAppMode: (AppMode) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onOpenPasswordVerification: () -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onResetPasswordVerification: () -> Unit = {},
  onSetThemeMode: (ThemeMode) -> Unit,
  onSetPerfMode: (NovaPerfMode) -> Unit = {},
  onSetNotificationsEnabled: (Boolean) -> Unit,
  onSetMessageSoundsEnabled: (Boolean) -> Unit = {},
  onTestMessageSound: () -> Unit = {},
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
  @Suppress("UNUSED_PARAMETER") currentUserId: String = "",
  currentGoogleEmail: String = "",
  isGoogleEmailBound: Boolean = true,
  @Suppress("UNUSED_PARAMETER") onBindGoogleEmail: (String) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onPrepareGoogleLink: suspend () -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onCancelGoogleLink: suspend () -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onSetEncryptMessagesEnabled: (Boolean) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onSetLockTimeoutSeconds: (Int) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onSetVibrateEnabled: (Boolean) -> Unit = {},
  onSetHideNotificationPreview: (Boolean) -> Unit = {},
  onSetMessageFontScale: (Float) -> Unit = {},
  onSetSendByEnter: (Boolean) -> Unit = {},
  onSetReadReceiptsEnabled: (Boolean) -> Unit = {},
  onSetTypingIndicatorsEnabled: (Boolean) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onSetAllowIncomingCalls: (Boolean) -> Unit = {},
  onSetAutoCacheMedia: (Boolean) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onClearCache: () -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onSetLastSeenVisibility: (PrivacyAudience) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onSetGroupInvitePolicy: (PrivacyAudience) -> Unit = {},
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
  @Suppress("UNUSED_PARAMETER") onSetDefaultDirectSelfDestructSec: (Int) -> Unit = {},
  onResetAppearanceDefaults: () -> Unit = {},
  onSetUiAnimationsEnabled: (Boolean) -> Unit = {},
  onSetAnimatedAvatarsEnabled: (Boolean) -> Unit = {},
  onSetAutoPlayGifs: (Boolean) -> Unit = {},
  onSetHapticFeedbackEnabled: (Boolean) -> Unit = {},
  onSetShowTimestampsSeconds: (Boolean) -> Unit = {},
  onSetLinkPreviewsEnabled: (Boolean) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onEnableEveryonePermissions: () -> Unit = {},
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
  @Suppress("UNUSED_PARAMETER") onRefreshCloudBackupMetadata: () -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onClearSearchHistory: () -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onSmartClearCache: (Boolean) -> Unit = {},
  onSetDefaultBubbleCornerRadiusDp: (Int) -> Unit = {},
  onSetDefaultBubbleTailStyle: (BubbleTailStyle) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onSetDefaultBubbleGradientAngleDeg: (Int) -> Unit = {},
  lastOptimizationReport: NovaOptimizationReport? = null,
  onRunDeepOptimization: () -> Unit = {},
  onSetSecretChatScreenProtection: (Boolean) -> Unit = {},
  chatsList: List<ChatRoom> = emptyList(),
  @Suppress("UNUSED_PARAMETER") chatAlertProfiles: Map<String, ChatNotificationAlertProfile> = emptyMap(),
  @Suppress("UNUSED_PARAMETER") onSetChatAlertProfile: (ChatNotificationAlertProfile) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onResetChatAlertProfile: (String) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onPreviewChatAlertProfile: (ChatNotificationAlertProfile) -> Unit = {},
  onSetDndEnabled: (Boolean) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onSetQuietHoursEnabled: (Boolean) -> Unit = {},
  onOpenNotificationCalibration: (() -> Unit)? = null,
  analyticsMessagesByChat: Map<String, List<DecryptedMessage>> = emptyMap(),
  @Suppress("UNUSED_PARAMETER") peerDisplayNames: Map<String, String> = emptyMap(),
  onSetLiquidGlassEnabled: (Boolean) -> Unit = {},
  onSetConsolePassword: (String) -> Unit = {},
  onVerifyConsolePassword: (String) -> Boolean = { false },
  onOpenConsole: (() -> Unit)? = null,
  onSetAppLanguage: (NovaAppLanguage) -> Unit = {},
  onSetTranslationLanguage: (NovaAppLanguage) -> Unit = {},
  onSetVoiceTranscriptionLanguage: (NovaAppLanguage) -> Unit = {},
  onSetAutoTranslateIncomingMessages: (Boolean) -> Unit = {},
  onSetLiteResourceMode: (Boolean) -> Unit = {},
  onSetShowStoriesStrip: (Boolean) -> Unit = {},
  onSetShowGamesTab: (Boolean) -> Unit = {},
  onSetShowMusicPlayerFeature: (Boolean) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val uiStrings = LocalNovaStrings.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  @Suppress("UNUSED_VARIABLE")
  val unusedCreds = remember { CredentialManager.create(context) }

  var showStorageManager by remember { mutableStateOf(false) }
  var storageReport by remember { mutableStateOf(StorageInspectionReport()) }
  var isStorageBusy by remember { mutableStateOf(false) }
  var storageStatusMessage by remember { mutableStateOf<String?>(null) }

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

  val biometricCapability = remember(context) { NovaBiometricManager.checkCapability(context) }
  var searchQuery by remember { mutableStateOf("") }
  var showPinDialog by remember { mutableStateOf(false) }
  var showConsolePasswordDialog by remember { mutableStateOf(false) }
  var showDeleteAccountDialog by remember { mutableStateOf(false) }
  var cloudBackupPassphraseMode by remember { mutableStateOf<String?>(null) }
  var cloudBackupPassphraseInput by remember { mutableStateOf("") }
  val listState = rememberLazyListState()

  val rescanStorage: () -> Unit = remember(context, scope) {
    {
      isStorageBusy = true
      scope.launch {
        val next = withContext(Dispatchers.IO) { SettingsStorageHelper.inspectAppStorage(context) }
        storageReport = next
        isStorageBusy = false
      }
    }
  }

  LaunchedEffect(Unit) {
    rescanStorage()
  }

  val matchesQuery: (String) -> Boolean = remember(searchQuery) {
    { keywords ->
      val q = searchQuery.trim()
      q.isEmpty() || keywords.contains(q, ignoreCase = true)
    }
  }

  var showWallpaperStudio by remember { mutableStateOf(false) }
  var showBubbleStyleStudio by remember { mutableStateOf(false) }
  var activeLanguagePickerTarget by remember { mutableStateOf<String?>(null) }
  val isDarkTheme = MaterialTheme.colorScheme.background.red < 0.2f

  val showLiteFeatures = matchesQuery("оптимизация экономия озу батарея лёгкий ультра слабые устройство процессор отключить лишнее истории игры музыка эффекты стекло анимации gif кэш ссылки компактный perf lite performance eco ultra weak ram modules ${uiStrings.liteFeaturesTitle} ${uiStrings.liteModeTitle}")
  val showTypography = matchesQuery("шрифт шрифты размер кегль текст системный моноширинный засечки inter nunito manrope lora fira oswald font family size scale typography ${uiStrings.typographyTitle}")
  val showAppearance = matchesQuery("тема оформление светлая тёмная компактный анимации стикеры жидкое стекло glass обои фон градиент паттерн акцент палитра пузырь аватар хвостик wallpaper pattern bubble accent ${uiStrings.appearanceTitle}")
  val showLanguages = matchesQuery("язык языки перевод переводчик голос расшифровка русский английский японский корейский французский испанский арабский португальский итальянский немецкий китайский турецкий language translate ${uiStrings.languagesTitle}")
  val showChatsAndNotifs = matchesQuery("чаты уведомления enter gif звук не беспокоить dnd калибровка реакция печатает секунды ссылки кэш вибрация ${uiStrings.chatsAndNotifsTitle}")
  val showPrivacyAndSecurity = matchesQuery("приватность безопасность прочтение скрывать текст экран pin код биометрия отпечаток ${uiStrings.privacySecurityTitle}")
  val showStorage = matchesQuery("память хранилище кэш вложения стикеры ключи e2ee очистить оптимизация ускорить ${uiStrings.optimizeCardTitle}")
  val showBackup = matchesQuery("бэкап backup резерв копия облако восстановить экспорт export json ключи переписки ${uiStrings.backupTitle}")
  val showAccount = matchesQuery("выйти удалить аккаунт ${uiStrings.signOutBtn} ${uiStrings.deleteAccountBtn}")
  val hasAnyMatch = showLiteFeatures || showTypography || showAppearance || showLanguages || showChatsAndNotifs || showPrivacyAndSecurity || showStorage || showBackup || showAccount

  AnimatedContent(
    targetState = showStorageManager,
    transitionSpec = {
      if (targetState) {
        (slideInHorizontally(initialOffsetX = { it / 4 }, animationSpec = tween(220)) + fadeIn(tween(180))) togetherWith
          (slideOutHorizontally(targetOffsetX = { -it / 8 }, animationSpec = tween(180)) + fadeOut(tween(140)))
      } else {
        (slideInHorizontally(initialOffsetX = { -it / 8 }, animationSpec = tween(200)) + fadeIn(tween(160))) togetherWith
          (slideOutHorizontally(targetOffsetX = { it / 4 }, animationSpec = tween(180)) + fadeOut(tween(140)))
      }
    },
    label = "settings_subscreen_transition",
    modifier = modifier.fillMaxSize(),
  ) { isStorageOpen ->
    if (isStorageOpen) {
      SettingsStorageManagerScreen(
        report = storageReport,
        isBusy = isStorageBusy,
        statusMessage = storageStatusMessage,
        onBack = { showStorageManager = false },
        onRefresh = {
          storageStatusMessage = null
          rescanStorage()
        },
        onClearScope = { cleanScope ->
          isStorageBusy = true
          scope.launch {
            val (freed, count, updated) = withContext(Dispatchers.IO) {
              val (bytes, files) = SettingsStorageHelper.clearAppStorage(context, cleanScope)
              val rescanned = SettingsStorageHelper.inspectAppStorage(context)
              Triple(bytes, files, rescanned)
            }
            storageReport = updated
            storageStatusMessage = when {
              freed > 0L -> "Освобождено ${SettingsStorageHelper.formatBytes(freed)} ($count файл.) — ${cleanScope.labelRu}"
              cleanScope == StorageCleanScope.ENCRYPTION_KEYS -> "Базы ключей очищены"
              else -> "Категория «${cleanScope.labelRu}» уже пуста"
            }
            isStorageBusy = false
          }
        },
        onDeleteFile = { entry ->
          isStorageBusy = true
          scope.launch {
            val (freed, updated) = withContext(Dispatchers.IO) {
              val bytes = SettingsStorageHelper.deleteSingleFile(entry)
              val rescanned = SettingsStorageHelper.inspectAppStorage(context)
              bytes to rescanned
            }
            storageReport = updated
            storageStatusMessage = if (freed > 0L) {
              "Удалён «${entry.name}» (${SettingsStorageHelper.formatBytes(freed)})"
            } else {
              "Не удалось удалить «${entry.name}»"
            }
            isStorageBusy = false
          }
        },
      )
    } else {
      Scaffold(
        modifier = Modifier.novaGlassAmbientBackground(),
        containerColor = Color.Transparent,
        topBar = {
          TopAppBar(
            title = {
              Text(
                text = uiStrings.settingsTitle,
                fontWeight = FontWeight.Bold,
              )
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
          )
        },
      ) { innerPadding ->
        BoxWithConstraints(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          val horizontalPad = if (maxWidth >= 600.dp) 24.dp else 16.dp
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
              state = listState,
              modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
              contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              item(key = "settings_search_bar", contentType = "settings_search") {
                OutlinedTextField(
                  value = searchQuery,
                  onValueChange = { searchQuery = it.take(64) },
                  placeholder = { Text(uiStrings.settingsSearchPlaceholder) },
                  leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                  trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                      IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.testTag("settings_clear_search_button"),
                      ) {
                        Icon(Icons.Filled.Close, contentDescription = uiStrings.closeLabel)
                      }
                    }
                  },
                  singleLine = true,
                  shape = RoundedCornerShape(24.dp),
                  colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                  ),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_search_input"),
                )
              }

              if (!hasAnyMatch) {
                item(key = "settings_search_empty") {
                  NovaGlassCard(modifier = Modifier.fillMaxWidth().testTag("settings_search_empty")) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(20.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Text(uiStrings.settingsEmptyTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                      Text(
                        uiStrings.settingsEmptyHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
              }

              if (showStorage) {
                item(key = "settings_storage_entry", contentType = "settings_card") {
                  SettingsStorageEntryCard(
                    report = storageReport,
                    isBusy = isStorageBusy,
                    onOpenManager = {
                      storageStatusMessage = null
                      rescanStorage()
                      showStorageManager = true
                    },
                  )
                }
                item(key = "settings_optimization_card", contentType = "settings_card") {
                  NovaGlassCard(
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("settings_optimization_card"),
                  ) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(16.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(10.dp),
                          modifier = Modifier.weight(1f),
                        ) {
                          NovaGlassIconBadge(icon = Icons.Filled.Speed, tint = NovaCyan)
                          Column {
                            Text(
                              text = uiStrings.optimizeCardTitle,
                              style = MaterialTheme.typography.titleSmall,
                              fontWeight = FontWeight.Bold,
                            )
                            Text(
                              text = if (lastOptimizationReport != null) {
                                "${lastOptimizationReport.durationMs} ms • RAM ${lastOptimizationReport.usedHeapMb} MB"
                              } else {
                                uiStrings.optimizeCardSubtitle
                              },
                              style = MaterialTheme.typography.labelSmall,
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                          }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                          onClick = onRunDeepOptimization,
                          modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_run_optimization_button"),
                        ) {
                          Text(uiStrings.optimizeRunBtn)
                        }
                      }
                    }
                  }
                }
              }

              if (showLiteFeatures) {
                item(key = "settings_lite_features", contentType = "settings_card") {
                  NovaGlassCard(
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("settings_lite_features_card"),
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                      verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      SettingsCardHeader(icon = Icons.Filled.Tune, title = uiStrings.liteFeaturesTitle)
                      Text(
                        text = uiStrings.liteFeaturesSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      if (perfConfig != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                          Text(
                            text = perfConfig.summaryBadgeRu,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                          )
                          Text(
                            text = "${perfConfig.memoryClassMb} МБ RAM • кэш ${perfConfig.decryptedMessageCacheSize} • окно ${perfConfig.maxVisibleMessagesWindow}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("settings_perf_budget_summary"),
                          )
                        }
                      }
                      Text(
                        text = uiStrings.perfModeTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        NovaPerfMode.entries.forEach { mode ->
                          FilterChip(
                            selected = settings.perfMode == mode,
                            onClick = { onSetPerfMode(mode) },
                            label = { Text(uiStrings.perfModeLabel(mode)) },
                            modifier = Modifier
                              .heightIn(min = 48.dp)
                              .testTag("settings_perf_mode_${mode.name}"),
                          )
                        }
                      }
                      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                          text = uiStrings.liteModeTitle,
                          style = MaterialTheme.typography.bodyLarge,
                          fontWeight = FontWeight.Medium,
                        )
                        Text(
                          text = uiStrings.liteModeSubtitle,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                          onClick = { onSetLiteResourceMode(!settings.liteResourceMode) },
                          colors = if (settings.liteResourceMode) {
                            ButtonDefaults.filledTonalButtonColors()
                          } else {
                            ButtonDefaults.buttonColors()
                          },
                          modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_lite_mode_button"),
                        ) {
                          Text(
                            if (settings.liteResourceMode) uiStrings.liteModeRestoreBtn
                            else uiStrings.liteModeEnableBtn,
                          )
                        }
                      }
                      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                      Text(
                        text = uiStrings.modularSectionTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      SettingsSwitchRow(
                        title = uiStrings.toggleStoriesStrip,
                        checked = settings.showStoriesStrip,
                        onCheckedChange = onSetShowStoriesStrip,
                        switchTestTag = "settings_toggle_stories_strip_switch",
                      )
                      SettingsSwitchRow(
                        title = uiStrings.toggleGamesTab,
                        checked = settings.showGamesTab,
                        onCheckedChange = onSetShowGamesTab,
                        switchTestTag = "settings_toggle_games_tab_switch",
                      )
                      SettingsSwitchRow(
                        title = uiStrings.toggleMusicFeature,
                        checked = settings.showMusicPlayerFeature,
                        onCheckedChange = onSetShowMusicPlayerFeature,
                        switchTestTag = "settings_toggle_music_feature_switch",
                      )
                      SettingsSwitchRow(
                        title = uiStrings.liquidGlassTitle,
                        checked = settings.liquidGlassEnabled,
                        onCheckedChange = onSetLiquidGlassEnabled,
                        switchTestTag = "settings_lite_liquid_glass_switch",
                      )
                      SettingsSwitchRow(
                        title = uiStrings.uiAnimations,
                        checked = settings.uiAnimationsEnabled,
                        onCheckedChange = onSetUiAnimationsEnabled,
                        switchTestTag = "settings_lite_animations_switch",
                      )
                      SettingsSwitchRow(
                        title = uiStrings.autoPlayGifs,
                        checked = settings.autoPlayGifs,
                        onCheckedChange = onSetAutoPlayGifs,
                        switchTestTag = "settings_lite_gifs_switch",
                      )
                      SettingsSwitchRow(
                        title = uiStrings.autoCacheMedia,
                        checked = settings.autoCacheMedia,
                        onCheckedChange = onSetAutoCacheMedia,
                        switchTestTag = "settings_lite_auto_cache_switch",
                      )
                      SettingsSwitchRow(
                        title = uiStrings.linkPreviews,
                        checked = settings.linkPreviewsEnabled,
                        onCheckedChange = onSetLinkPreviewsEnabled,
                        switchTestTag = "settings_lite_link_previews_switch",
                      )
                      SettingsSwitchRow(
                        title = uiStrings.compactChats,
                        checked = settings.compactMessages,
                        onCheckedChange = onSetCompactMessages,
                        switchTestTag = "settings_lite_compact_switch",
                      )
                    }
                  }
                }
              }

              if (showTypography) {
                item(key = "settings_typography", contentType = "settings_card") {
                  SettingsTypographyCard(
                    settings = settings,
                    uiStrings = uiStrings,
                    isDarkTheme = isDarkTheme,
                    onSetMessageFontScale = onSetMessageFontScale,
                    onSetAppFont = onSetAppFont,
                  )
                }
              }

              if (showAppearance) {
                item(key = "settings_appearance", contentType = "settings_card") {
                  NovaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(16.dp),
                      verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      SettingsCardHeader(icon = Icons.Filled.Palette, title = uiStrings.appearanceTitle)
                      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                          FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(uiStrings.themeModeLabel(mode)) },
                            modifier = Modifier
                              .heightIn(min = 48.dp)
                              .testTag("theme_mode_${mode.name}"),
                          )
                        }
                      }
                      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                      SettingsSwitchRow(
                        title = uiStrings.compactChats,
                        checked = settings.compactMessages,
                        onCheckedChange = onSetCompactMessages,
                      )
                      SettingsSwitchRow(
                        title = uiStrings.uiAnimations,
                        checked = settings.uiAnimationsEnabled,
                        onCheckedChange = onSetUiAnimationsEnabled,
                      )
                      SettingsSwitchRow(
                        title = uiStrings.liquidGlassTitle,
                        subtitle = uiStrings.liquidGlassSubtitle,
                        checked = settings.liquidGlassEnabled,
                        onCheckedChange = onSetLiquidGlassEnabled,
                        switchTestTag = "settings_liquid_glass_switch",
                      )
                      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = uiStrings.wallpapersTitle,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                          )
                          Text(
                            text = uiStrings.wallpapersSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                        TextButton(
                          onClick = { showWallpaperStudio = !showWallpaperStudio },
                          modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_wallpaper_studio_toggle"),
                        ) {
                          Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                          )
                          Spacer(modifier = Modifier.width(6.dp))
                          Text(if (showWallpaperStudio) uiStrings.hideLabel else uiStrings.configureLabel)
                        }
                      }
                      AnimatedVisibility(
                        visible = showWallpaperStudio,
                        enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
                      ) {
                        Column(
                          modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .testTag("settings_wallpaper_studio_panel"),
                          verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                          ChatWallpaperStudioSection(
                            wallpaperRaw = settings.effectiveDefaultWallpaperRaw,
                            customImagePath = settings.defaultWallpaperImagePath,
                            imageTokenKey = "settings_default_wp_${settings.defaultWallpaperImagePath}",
                            dimPercent = settings.defaultWallpaperDimPercent,
                            pattern = settings.defaultWallpaperPattern,
                            patternOpacity = 55,
                            bubbleTransparency = settings.defaultBubbleTransparency,
                            accent = settings.defaultBubbleAccent,
                            shapeStyle = settings.defaultBubbleShape,
                            fontScale = ChatFontScale.NORMAL,
                            isDarkTheme = isDarkTheme,
                            tagPrefix = "settings_wp",
                            showLivePreview = true,
                            onWallpaperRawChange = { raw ->
                              onSetDefaultWallpaperRaw(raw)
                              val legacy = ChatWallpaperTheme.entries.firstOrNull { it.name == raw }
                              if (legacy != null) onSetDefaultWallpaperTheme(legacy)
                            },
                            onPatternSuggested = onSetDefaultWallpaperPattern,
                            onPickImageUri = onPickDefaultWallpaperImage,
                            onClearImage = onClearDefaultWallpaperImage,
                            onDimPercentChange = onSetDefaultWallpaperDimPercent,
                          )
                          Text(
                            text = uiStrings.wallpaperPatternTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                          FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                          ) {
                            ChatWallpaperPattern.entries.forEach { pat ->
                              FilterChip(
                                selected = settings.defaultWallpaperPattern == pat,
                                onClick = { onSetDefaultWallpaperPattern(pat) },
                                label = { Text(pat.labelRu) },
                                modifier = Modifier
                                  .heightIn(min = 48.dp)
                                  .testTag("settings_wallpaper_pattern_${pat.name}"),
                              )
                            }
                          }
                        }
                      }
                      TextButton(
                        onClick = onOpenStickerManager,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("settings_open_stickers_button"),
                      ) {
                        Icon(Icons.Filled.SentimentSatisfiedAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(uiStrings.stickerPacksBtn)
                      }
                      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                      Text(
                        text = uiStrings.accentPaletteTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        MessengerAccentPalette.entries.forEach { palette ->
                          val swatchColor = Color(if (isDarkTheme) palette.primaryDarkHex else palette.primaryLightHex)
                          FilterChip(
                            selected = settings.messengerAccent == palette,
                            onClick = { onSetMessengerAccent(palette) },
                            leadingIcon = {
                              Box(
                                modifier = Modifier
                                  .size(12.dp)
                                  .clip(CircleShape)
                                  .background(swatchColor),
                              )
                            },
                            label = { Text(palette.labelRu) },
                            modifier = Modifier
                              .heightIn(min = 48.dp)
                              .testTag("settings_accent_${palette.name}"),
                          )
                        }
                      }
                      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = uiStrings.bubblesAvatarsTitle,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                          )
                          Text(
                            text = "${settings.defaultBubbleShape.labelRu} • ${settings.defaultBubbleTailStyle.labelRu} • ${settings.avatarCornerStyle.labelRu}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                        TextButton(
                          onClick = { showBubbleStyleStudio = !showBubbleStyleStudio },
                          modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_bubble_style_toggle"),
                        ) {
                          Icon(
                            imageVector = Icons.Filled.ChatBubbleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                          )
                          Spacer(modifier = Modifier.width(6.dp))
                          Text(if (showBubbleStyleStudio) uiStrings.hideLabel else uiStrings.configureLabel)
                        }
                      }
                      AnimatedVisibility(
                        visible = showBubbleStyleStudio,
                        enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
                      ) {
                        Column(
                          modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .testTag("settings_bubble_style_panel"),
                          verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                          Text(
                            text = uiStrings.bubbleShapeTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                          FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                          ) {
                            ChatBubbleShapeStyle.entries.forEach { shapeStyle ->
                              FilterChip(
                                selected = settings.defaultBubbleShape == shapeStyle,
                                onClick = {
                                  onSetDefaultBubbleShape(shapeStyle)
                                  onSetDefaultBubbleCornerRadiusDp(shapeStyle.outerDp)
                                },
                                label = { Text(shapeStyle.labelRu) },
                                modifier = Modifier
                                  .heightIn(min = 48.dp)
                                  .testTag("settings_bubble_shape_${shapeStyle.name}"),
                              )
                            }
                          }
                          Text(
                            text = uiStrings.bubbleTailTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                          FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                          ) {
                            BubbleTailStyle.entries.forEach { tail ->
                              FilterChip(
                                selected = settings.defaultBubbleTailStyle == tail,
                                onClick = { onSetDefaultBubbleTailStyle(tail) },
                                label = { Text(tail.labelRu) },
                                modifier = Modifier
                                  .heightIn(min = 48.dp)
                                  .testTag("settings_bubble_tail_${tail.name}"),
                              )
                            }
                          }
                          Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                          ) {
                            Text(
                              text = uiStrings.bubbleRadiusTitle,
                              style = MaterialTheme.typography.labelMedium,
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                              text = "${settings.defaultBubbleCornerRadiusDp} dp",
                              style = MaterialTheme.typography.labelMedium,
                              fontWeight = FontWeight.Bold,
                              color = MaterialTheme.colorScheme.primary,
                            )
                          }
                          Slider(
                            value = settings.defaultBubbleCornerRadiusDp.toFloat().coerceIn(6f, 28f),
                            onValueChange = { onSetDefaultBubbleCornerRadiusDp(it.roundToInt()) },
                            valueRange = 6f..28f,
                            steps = 10,
                            modifier = Modifier.testTag("settings_bubble_radius_slider"),
                          )
                          Text(
                            text = uiStrings.outgoingColorTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                          FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                          ) {
                            ChatBubbleAccent.entries.forEach { acc ->
                              val dotColor = if (acc == ChatBubbleAccent.DEFAULT) {
                                MaterialTheme.colorScheme.primary
                              } else {
                                Color(acc.startHex(isDarkTheme))
                              }
                              FilterChip(
                                selected = settings.defaultBubbleAccent == acc,
                                onClick = { onSetDefaultBubbleAccent(acc) },
                                leadingIcon = {
                                  Box(
                                    modifier = Modifier
                                      .size(12.dp)
                                      .clip(CircleShape)
                                      .background(dotColor),
                                  )
                                },
                                label = { Text(acc.labelRu) },
                                modifier = Modifier
                                  .heightIn(min = 48.dp)
                                  .testTag("settings_bubble_accent_${acc.name}"),
                              )
                            }
                          }
                          SettingsSwitchRow(
                            title = uiStrings.transparentBubbles,
                            checked = settings.defaultBubbleTransparency,
                            onCheckedChange = onSetDefaultBubbleTransparency,
                            switchTestTag = "settings_bubble_transparency_switch",
                          )
                          Text(
                            text = uiStrings.avatarShapeTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                          FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                          ) {
                            AvatarCornerStyle.entries.forEach { cornerStyle ->
                              FilterChip(
                                selected = settings.avatarCornerStyle == cornerStyle,
                                onClick = { onSetAvatarCornerStyle(cornerStyle) },
                                label = { Text(cornerStyle.labelRu) },
                                modifier = Modifier
                                  .heightIn(min = 48.dp)
                                  .testTag("settings_avatar_corner_${cornerStyle.name}"),
                              )
                            }
                          }
                          SettingsSwitchRow(
                            title = uiStrings.animatedAvatars,
                            checked = settings.animatedAvatarsEnabled,
                            onCheckedChange = onSetAnimatedAvatarsEnabled,
                            switchTestTag = "settings_animated_avatars_switch",
                          )
                          OutlinedButton(
                            onClick = onResetAppearanceDefaults,
                            modifier = Modifier
                              .fillMaxWidth()
                              .heightIn(min = 48.dp)
                              .testTag("settings_reset_appearance_button"),
                          ) {
                            Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(uiStrings.resetAppearanceBtn)
                          }
                        }
                      }
                    }
                  }
                }
              }

              if (showLanguages) {
                item(key = "settings_languages", contentType = "settings_card") {
                  NovaGlassCard(
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("settings_languages_card"),
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                      verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      SettingsCardHeader(icon = Icons.Filled.Language, title = uiStrings.languagesTitle)
                      Text(
                        text = uiStrings.languagesSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        NovaAppLanguage.FEATURED.forEach { lang ->
                          FilterChip(
                            selected = settings.appLanguage == lang,
                            onClick = { onSetAppLanguage(lang) },
                            label = { Text("${lang.flagEmoji} ${lang.nativeName}") },
                            modifier = Modifier
                              .heightIn(min = 48.dp)
                              .testTag("settings_featured_lang_${lang.code}"),
                          )
                        }
                        FilterChip(
                          selected = settings.appLanguage !in NovaAppLanguage.FEATURED,
                          onClick = { activeLanguagePickerTarget = "app" },
                          label = { Text("${uiStrings.moreLabel} (${NovaAppLanguage.entries.size})...") },
                          modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_more_languages_chip"),
                        )
                      }
                      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                          Text(
                            text = uiStrings.translationLanguageTitle,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                          )
                          Text(
                            text = uiStrings.translationLanguageSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                        NovaLanguageSelectorPill(
                          selectedLanguage = settings.translationLanguage,
                          onClick = { activeLanguagePickerTarget = "translation" },
                          modifier = Modifier.testTag("settings_translation_language_button"),
                        )
                      }
                      SettingsSwitchRow(
                        title = uiStrings.autoTranslateTitle,
                        subtitle = uiStrings.autoTranslateSubtitle,
                        icon = Icons.Filled.Translate,
                        checked = settings.autoTranslateIncomingMessages,
                        onCheckedChange = onSetAutoTranslateIncomingMessages,
                        switchTestTag = "settings_auto_translate_switch",
                      )
                      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                          Text(
                            text = uiStrings.voiceLanguageTitle,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                          )
                          Text(
                            text = uiStrings.voiceLanguageSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                        NovaLanguageSelectorPill(
                          selectedLanguage = settings.voiceTranscriptionLanguage,
                          onClick = { activeLanguagePickerTarget = "voice" },
                          modifier = Modifier.testTag("settings_voice_language_button"),
                        )
                      }
                    }
                  }
                }
              }

              if (showChatsAndNotifs) {
                item(key = "settings_chats_notifs", contentType = "settings_card") {
                  NovaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(16.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      SettingsCardHeader(icon = Icons.Filled.Notifications, title = uiStrings.chatsAndNotifsTitle)
                      Text(
                        text = uiStrings.quickReactionTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        val reactionOptions = listOf("❤️", "🔥", "👍", "😂", "⚡", "🎉")
                        reactionOptions.forEachIndexed { idx, emoji ->
                          FilterChip(
                            selected = settings.quickReactionEmoji == emoji,
                            onClick = { onSetQuickReactionEmoji(emoji) },
                            label = { Text(emoji, fontSize = 16.sp) },
                            modifier = Modifier
                              .heightIn(min = 48.dp)
                              .testTag("settings_quick_reaction_$idx"),
                          )
                        }
                      }
                      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                      SettingsSwitchRow(
                        title = uiStrings.sendByEnter,
                        checked = settings.sendByEnter,
                        onCheckedChange = onSetSendByEnter,
                      )
                      SettingsSwitchRow(
                        title = uiStrings.typingIndicators,
                        checked = settings.typingIndicatorsEnabled,
                        onCheckedChange = onSetTypingIndicatorsEnabled,
                        switchTestTag = "settings_typing_indicators_switch",
                      )
                      SettingsSwitchRow(
                        title = uiStrings.timestampsSeconds,
                        checked = settings.showTimestampsSeconds,
                        onCheckedChange = onSetShowTimestampsSeconds,
                        switchTestTag = "settings_timestamps_seconds_switch",
                      )
                      SettingsSwitchRow(
                        title = uiStrings.linkPreviews,
                        checked = settings.linkPreviewsEnabled,
                        onCheckedChange = onSetLinkPreviewsEnabled,
                        switchTestTag = "settings_link_previews_switch",
                      )
                      SettingsSwitchRow(
                        title = uiStrings.autoPlayGifs,
                        checked = settings.autoPlayGifs,
                        onCheckedChange = onSetAutoPlayGifs,
                      )
                      SettingsSwitchRow(
                        title = uiStrings.autoCacheMedia,
                        checked = settings.autoCacheMedia,
                        onCheckedChange = onSetAutoCacheMedia,
                        switchTestTag = "settings_auto_cache_media_switch",
                      )
                      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                      SettingsSwitchRow(
                        title = uiStrings.notificationsEnabled,
                        subtitle = if (!hasNotifPerm || !systemNotificationsActive) uiStrings.notificationsDisabledHint else null,
                        checked = settings.notificationsEnabled,
                        onCheckedChange = onSetNotificationsEnabled,
                      )
                      SettingsSwitchRow(
                        title = uiStrings.messageSounds,
                        checked = settings.messageSoundsEnabled,
                        onCheckedChange = onSetMessageSoundsEnabled,
                      )
                      SettingsSwitchRow(
                        title = uiStrings.hapticFeedback,
                        checked = settings.hapticFeedbackEnabled,
                        onCheckedChange = onSetHapticFeedbackEnabled,
                        switchTestTag = "settings_haptics_switch",
                      )
                      SettingsSwitchRow(
                        title = uiStrings.dndTitle,
                        checked = settings.dndEnabled,
                        onCheckedChange = onSetDndEnabled,
                      )
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        TextButton(
                          onClick = onTestMessageSound,
                          modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_test_sound_button"),
                        ) {
                          Icon(Icons.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                          Spacer(modifier = Modifier.width(6.dp))
                          Text(uiStrings.testSoundBtn)
                        }
                        if (onOpenNotificationCalibration != null) {
                          TextButton(
                            onClick = onOpenNotificationCalibration,
                            modifier = Modifier.heightIn(min = 48.dp),
                          ) {
                            Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(uiStrings.calibrationBtn)
                          }
                        }
                      }
                    }
                  }
                }
              }

              if (showPrivacyAndSecurity) {
                item(key = "settings_privacy_security", contentType = "settings_card") {
                  NovaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(16.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      SettingsCardHeader(icon = Icons.Filled.Security, title = uiStrings.privacySecurityTitle)
                      SettingsSwitchRow(
                        title = uiStrings.readReceipts,
                        checked = settings.readReceiptsEnabled,
                        onCheckedChange = onSetReadReceiptsEnabled,
                      )
                      SettingsSwitchRow(
                        title = uiStrings.hideNotifPreview,
                        checked = settings.hideNotificationPreview,
                        onCheckedChange = onSetHideNotificationPreview,
                      )
                      SettingsSwitchRow(
                        title = uiStrings.secretScreenProtection,
                        checked = settings.secretChatScreenProtection,
                        onCheckedChange = onSetSecretChatScreenProtection,
                      )
                      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        OutlinedButton(
                          onClick = { showPinDialog = true },
                          modifier = Modifier.weight(1f).height(48.dp).testTag("set_pin_button"),
                        ) {
                          Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                          Spacer(modifier = Modifier.width(6.dp))
                          Text(if (settings.passcodeEnabled) uiStrings.changePinBtn else uiStrings.setPinBtn, maxLines = 1)
                        }
                        if (settings.passcodeEnabled) {
                          OutlinedButton(
                            onClick = onLockNow,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("lock_now_button"),
                          ) {
                            Text(uiStrings.lockNowBtn, maxLines = 1)
                          }
                        }
                      }
                      if (settings.passcodeEnabled) {
                        TextButton(
                          onClick = onDisablePasscode,
                          colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                          modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                          Text(uiStrings.disablePinBtn)
                        }
                      }
                      if (settings.passcodeEnabled && biometricCapability.isAvailable) {
                        SettingsSwitchRow(
                          title = uiStrings.biometricBtn,
                          icon = Icons.Filled.Fingerprint,
                          checked = settings.biometricEnabled,
                          onCheckedChange = onSetBiometricEnabled,
                        )
                      }
                    }
                  }
                }
              }

              if (showBackup) {
                item(key = "settings_cloud_backup", contentType = "settings_card") {
                  val backupBusy = cloudBackupState.isCreating || cloudBackupState.isRestoring || cloudBackupState.isDeleting
                  NovaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(16.dp),
                      verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      SettingsCardHeader(icon = Icons.Filled.CloudUpload, title = uiStrings.backupTitle)
                      if (currentGoogleEmail.isNotBlank() && isGoogleEmailBound) {
                        Text(
                          text = currentGoogleEmail,
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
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
                          Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                          Spacer(modifier = Modifier.width(6.dp))
                          Text(uiStrings.backupBtn, maxLines = 1)
                        }
                        OutlinedButton(
                          onClick = {
                            cloudBackupPassphraseInput = ""
                            cloudBackupPassphraseMode = "restore"
                          },
                          enabled = !backupBusy,
                          modifier = Modifier.weight(1f).height(48.dp).testTag("restore_cloud_backup_button"),
                        ) {
                          Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                          Spacer(modifier = Modifier.width(6.dp))
                          Text(uiStrings.restoreBtn, maxLines = 1)
                        }
                      }
                      if (cloudBackupState.summary != null) {
                        TextButton(
                          onClick = onDeleteCloudBackup,
                          enabled = !backupBusy,
                          colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                          modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp),
                        ) {
                          Text(uiStrings.deleteBackupBtn)
                        }
                      }
                    }
                  }
                }
                item(key = "settings_secure_export", contentType = "settings_card") {
                  SettingsSecureExportCard(
                    chats = chatsList,
                    messagesByChat = analyticsMessagesByChat,
                    ecPublicKey = settings.ecPublicKey,
                    ecPrivateKey = settings.ecPrivateKey,
                  )
                }
              }

              if (onOpenConsole != null && searchQuery.isBlank()) {
                item(key = "settings_console_footer", contentType = "settings_card") {
                  NovaGlassCard(
                    accentBorderColor = NovaCyan,
                    onClick = { showConsolePasswordDialog = true },
                    modifier = Modifier.fillMaxWidth().testTag("settings_console_footer_card"),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                      NovaGlassIconBadge(icon = Icons.Filled.Terminal, tint = NovaCyan)
                      Column(modifier = Modifier.weight(1f)) {
                        Text(uiStrings.devConsoleTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                          if (settings.hasConsolePassword) "PIN / Password" else "Set Password",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = NovaCyan,
                        modifier = Modifier.size(18.dp),
                      )
                      Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                  }
                }
              }

              if (showAccount) {
                item(key = "settings_account_actions", contentType = "settings_actions") {
                  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                      onClick = onSignOut,
                      enabled = !isDeletingAccount,
                      colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
                    ) {
                      Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(uiStrings.signOutBtn)
                    }
                    Button(
                      onClick = { showDeleteAccountDialog = true },
                      enabled = !isDeletingAccount,
                      colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                      ),
                      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_account_button"),
                    ) {
                      if (isDeletingAccount) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(uiStrings.deletingLabel)
                      } else {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(uiStrings.deleteAccountBtn)
                      }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showDeleteAccountDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteAccountDialog = false },
      title = { Text("Удалить аккаунт Notechat?") },
      text = { Text("Профиль, настройки и ключи E2EE будут безвозвратно удалены.") },
      confirmButton = {
        TextButton(
          onClick = {
            showDeleteAccountDialog = false
            onDeleteAccount()
          },
          colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("confirm_delete_account_button"),
        ) { Text("Удалить навсегда") }
      },
      dismissButton = { TextButton(onClick = { showDeleteAccountDialog = false }) { Text("Отмена") } },
    )
  }

  if (showPinDialog) {
    var pinInput by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showPinDialog = false },
      title = { Text("Задать 4-значный PIN") },
      text = {
        OutlinedTextField(
          value = pinInput,
          onValueChange = { next -> pinInput = next.filter { it.isDigit() }.take(4) },
          label = { Text("4 цифры") },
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
      dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Отмена") } },
    )
  }

  cloudBackupPassphraseMode?.let { mode ->
    val isCreate = mode == "create"
    AlertDialog(
      onDismissRequest = { cloudBackupPassphraseMode = null },
      title = { Text(if (isCreate) "Пароль резервной копии" else "Расшифровка копии") },
      text = {
        OutlinedTextField(
          value = cloudBackupPassphraseInput,
          onValueChange = { cloudBackupPassphraseInput = it.take(128) },
          label = { Text("Пароль (мин. 4 символа)") },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("cloud_backup_passphrase_input"),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            val clean = cloudBackupPassphraseInput.trim()
            cloudBackupPassphraseMode = null
            cloudBackupPassphraseInput = ""
            if (isCreate) onCreateCloudBackup(clean) else onRestoreCloudBackup(clean)
          },
          enabled = cloudBackupPassphraseInput.trim().length >= 4,
          modifier = Modifier.testTag("cloud_backup_confirm_button"),
        ) { Text(if (isCreate) "Создать" else "Восстановить") }
      },
      dismissButton = { TextButton(onClick = { cloudBackupPassphraseMode = null }) { Text("Отмена") } },
      modifier = Modifier.testTag("cloud_backup_passphrase_dialog"),
    )
  }

  if (showConsolePasswordDialog && onOpenConsole != null) {
    ConsolePasswordDialog(
      hasExistingPassword = settings.hasConsolePassword,
      onVerify = onVerifyConsolePassword,
      onSaveNewPassword = onSetConsolePassword,
      onUnlocked = {
        showConsolePasswordDialog = false
        onOpenConsole()
      },
      onDismiss = { showConsolePasswordDialog = false },
    )
  }

  activeLanguagePickerTarget?.let { target ->
    val (sheetTitle, sheetSubtitle, currentLang) = when (target) {
      "translation" -> Triple(
        uiStrings.translationLangSheetTitle,
        uiStrings.translationLangSheetSubtitle,
        settings.translationLanguage,
      )
      "voice" -> Triple(
        uiStrings.voiceLangSheetTitle,
        uiStrings.voiceLangSheetSubtitle,
        settings.voiceTranscriptionLanguage,
      )
      else -> Triple(
        uiStrings.appLangSheetTitle,
        uiStrings.appLangSheetSubtitle,
        settings.appLanguage,
      )
    }
    NovaLanguagePickerBottomSheet(
      title = sheetTitle,
      subtitle = sheetSubtitle,
      selectedLanguage = currentLang,
      onSelectLanguage = { chosen ->
        when (target) {
          "translation" -> onSetTranslationLanguage(chosen)
          "voice" -> onSetVoiceTranscriptionLanguage(chosen)
          else -> onSetAppLanguage(chosen)
        }
      },
      onDismiss = { activeLanguagePickerTarget = null },
    )
  }
}

@Composable
private fun ConsolePasswordDialog(
  hasExistingPassword: Boolean,
  onVerify: (String) -> Boolean,
  onSaveNewPassword: (String) -> Unit,
  onUnlocked: () -> Unit,
  onDismiss: () -> Unit,
) {
  var passwordInput by remember { mutableStateOf("") }
  var confirmInput by remember { mutableStateOf("") }
  var showPassword by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var isChangingPassword by remember { mutableStateOf(false) }
  var currentVerified by remember { mutableStateOf(false) }

  val isSetupMode = !hasExistingPassword || (isChangingPassword && currentVerified)
  val canSubmit = if (isSetupMode) {
    passwordInput.trim().length >= 4 && passwordInput.trim() == confirmInput.trim()
  } else {
    passwordInput.isNotBlank()
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("console_password_dialog"),
    icon = {
      Icon(
        imageVector = Icons.Filled.Lock,
        contentDescription = null,
        tint = NovaCyan,
      )
    },
    title = {
      Text(
        when {
          !hasExistingPassword -> "Пароль консоли разработчика"
          isSetupMode -> "Новый пароль консоли"
          else -> "Вход в консоль разработчика"
        },
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = when {
            !hasExistingPassword -> "Задайте пароль (мин. 4 символа). Он будет храниться в зашифрованном виде на устройстве."
            isSetupMode -> "Придумайте новый пароль (мин. 4 символа) и подтвердите его."
            else -> "Введите пароль для доступа к инструментам разработчика."
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = passwordInput,
          onValueChange = {
            passwordInput = it.take(64)
            errorMessage = null
          },
          label = { Text(if (isSetupMode) "Новый пароль" else "Пароль") },
          singleLine = true,
          visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
          trailingIcon = {
            IconButton(
              onClick = { showPassword = !showPassword },
              modifier = Modifier.testTag("console_password_visibility_toggle"),
            ) {
              Icon(
                imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                contentDescription = if (showPassword) "Скрыть пароль" else "Показать пароль",
              )
            }
          },
          isError = errorMessage != null,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("console_password_input"),
        )
        if (isSetupMode) {
          OutlinedTextField(
            value = confirmInput,
            onValueChange = {
              confirmInput = it.take(64)
              errorMessage = null
            },
            label = { Text("Повторите пароль") },
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            isError = confirmInput.isNotEmpty() && confirmInput.trim() != passwordInput.trim(),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("console_password_confirm_input"),
          )
        }
        if (errorMessage != null) {
          Text(
            text = errorMessage.orEmpty(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("console_password_error"),
          )
        }
        if (hasExistingPassword && !isSetupMode) {
          TextButton(
            onClick = {
              if (onVerify(passwordInput)) {
                currentVerified = true
                isChangingPassword = true
                passwordInput = ""
                confirmInput = ""
                errorMessage = null
              } else {
                errorMessage = "Введите текущий пароль, чтобы сменить его"
              }
            },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("console_change_password_button"),
          ) {
            Text("Сменить пароль")
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (isSetupMode) {
            val clean = passwordInput.trim()
            if (clean.length < 4) {
              errorMessage = "Минимум 4 символа"
            } else if (clean != confirmInput.trim()) {
              errorMessage = "Пароли не совпадают"
            } else {
              onSaveNewPassword(clean)
              onUnlocked()
            }
          } else {
            if (onVerify(passwordInput)) {
              onUnlocked()
            } else {
              errorMessage = "Неверный пароль"
              passwordInput = ""
            }
          }
        },
        enabled = canSubmit,
        modifier = Modifier.testTag("console_password_submit_button"),
      ) {
        Text(if (isSetupMode) "Сохранить и войти" else "Войти")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Отмена") }
    },
  )
}

@Composable
private fun SettingsCardHeader(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    NovaGlassIconBadge(icon = icon, tint = MaterialTheme.colorScheme.primary)
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun SettingsSwitchRow(
  title: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  subtitle: String? = null,
  icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
  switchTestTag: String? = null,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 48.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
      )
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsTypographyCard(
  settings: NovaSettingsState,
  uiStrings: NovaUiStrings,
  isDarkTheme: Boolean,
  onSetMessageFontScale: (Float) -> Unit,
  onSetAppFont: (NovaAppFont) -> Unit,
) {
  val clampedScale = settings.messageFontScale.coerceIn(0.80f, 1.50f)
  val scalePercent = (clampedScale * 100f).roundToInt()
  val activeBodyFamily = novaBodyFontFamilyFor(settings.appFont)
  val activeDisplayFamily = novaDisplayFontFamilyFor(settings.appFont)
  val previewCornerDp = if (settings.defaultBubbleShape != ChatBubbleShapeStyle.ROUNDED) {
    settings.defaultBubbleShape.outerDp.dp
  } else {
    settings.defaultBubbleCornerRadiusDp.coerceIn(6, 28).dp
  }
  val outgoingColor = if (settings.defaultBubbleAccent == ChatBubbleAccent.DEFAULT) {
    MaterialTheme.colorScheme.primary
  } else {
    Color(settings.defaultBubbleAccent.startHex(isDarkTheme))
  }
  val outgoingEndColor = if (settings.defaultBubbleAccent == ChatBubbleAccent.DEFAULT) {
    MaterialTheme.colorScheme.primary
  } else {
    Color(settings.defaultBubbleAccent.endHex(isDarkTheme))
  }

  NovaGlassCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("settings_typography_card"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      SettingsCardHeader(icon = Icons.Filled.FormatSize, title = uiStrings.typographyTitle)

      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.78f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f)),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("settings_font_preview_bubble"),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = uiStrings.fontPreviewHeader,
              style = MaterialTheme.typography.labelSmall,
              fontFamily = activeDisplayFamily,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "${uiStrings.fontLabel(settings.appFont)} • $scalePercent%",
              style = MaterialTheme.typography.labelSmall,
              fontFamily = activeBodyFamily,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
              alpha = if (settings.defaultBubbleTransparency) 0.72f else 1f,
            ),
            shape = RoundedCornerShape(
              topStart = previewCornerDp,
              topEnd = previewCornerDp,
              bottomEnd = previewCornerDp,
              bottomStart = 4.dp,
            ),
            modifier = Modifier.fillMaxWidth(0.86f),
          ) {
            Text(
              text = uiStrings.fontPreviewIncoming,
              fontFamily = activeBodyFamily,
              fontSize = 14.sp * clampedScale,
              lineHeight = 20.sp * clampedScale,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth(0.84f)
                .clip(
                  RoundedCornerShape(
                    topStart = previewCornerDp,
                    topEnd = previewCornerDp,
                    bottomStart = previewCornerDp,
                    bottomEnd = 4.dp,
                  ),
                )
                .then(
                  if (settings.defaultBubbleAccent.isGradient) {
                    Modifier.background(
                      Brush.linearGradient(listOf(outgoingColor, outgoingEndColor)),
                      alpha = if (settings.defaultBubbleTransparency) 0.80f else 1f,
                    )
                  } else {
                    Modifier.background(
                      outgoingColor.copy(alpha = if (settings.defaultBubbleTransparency) 0.80f else 1f),
                    )
                  },
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
              Text(
                text = "${uiStrings.fontPreviewOutgoing} ${settings.quickReactionEmoji}",
                fontFamily = activeBodyFamily,
                fontSize = 15.sp * clampedScale,
                lineHeight = 21.sp * clampedScale,
                color = Color.White,
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = uiStrings.messageFontSizeTitle,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
          )
          Text(
            text = uiStrings.messageFontSizeSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          if (scalePercent != 100) {
            TextButton(
              onClick = { onSetMessageFontScale(1.0f) },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("settings_font_scale_reset_button"),
            ) {
              Text("100%")
            }
          }
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("settings_font_scale_value"),
          ) {
            Text(
              text = "$scalePercent%",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }
      }

      Slider(
        value = clampedScale,
        onValueChange = { raw ->
          val snapped = ((raw * 20f).roundToInt() / 20f).coerceIn(0.80f, 1.50f)
          onSetMessageFontScale(snapped)
        },
        valueRange = 0.80f..1.50f,
        steps = 13,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("settings_message_font_slider"),
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val presets = listOf(
          85 to 0.85f,
          100 to 1.00f,
          115 to 1.15f,
          130 to 1.30f,
          145 to 1.45f,
        )
        presets.forEach { (pct, scaleVal) ->
          FilterChip(
            selected = kotlin.math.abs(clampedScale - scaleVal) < 0.03f,
            onClick = { onSetMessageFontScale(scaleVal) },
            label = { Text("$pct%") },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("settings_font_scale_chip_$pct"),
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

      Text(
        text = uiStrings.fontFamilyTitle,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
      )
      Text(
        text = uiStrings.fontFamilyCoreSubtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        NovaAppFont.CORE_FAMILIES.forEach { fontOption ->
          val selected = settings.appFont == fontOption
          val optionFamily = novaBodyFontFamilyFor(fontOption)
          FilterChip(
            selected = selected,
            onClick = { onSetAppFont(fontOption) },
            label = {
              Column(modifier = Modifier.padding(vertical = 2.dp)) {
                Text(
                  text = uiStrings.fontLabel(fontOption),
                  fontFamily = optionFamily,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                )
                Text(
                  text = fontOption.previewSample,
                  fontFamily = optionFamily,
                  style = MaterialTheme.typography.labelSmall,
                  color = if (selected) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                )
              }
            },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("settings_font_family_${fontOption.name}"),
          )
        }
      }

      Text(
        text = uiStrings.fontFamilyExtraTitle,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        NovaAppFont.DESIGNER_FAMILIES.forEach { fontOption ->
          val selected = settings.appFont == fontOption
          val optionFamily = novaBodyFontFamilyFor(fontOption)
          FilterChip(
            selected = selected,
            onClick = { onSetAppFont(fontOption) },
            label = {
              Text(
                text = uiStrings.fontLabel(fontOption),
                fontFamily = optionFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              )
            },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("settings_font_family_${fontOption.name}"),
          )
        }
      }
    }
  }
}
