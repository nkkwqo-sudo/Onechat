package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.NovaLocalChatHistoryCache
import com.example.data.model.AppMode
import com.example.data.model.AppUpdateInfo
import com.example.data.model.AvatarAnimationStyle
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.DecryptedMessage
import com.example.data.model.DirectoryProfile
import com.example.data.model.NovaCallSession
import com.example.data.model.PrivateUserDoc
import com.example.data.model.ReportDecision
import com.example.data.model.UiState
import com.example.data.model.UserReport
import com.example.data.model.UserStatus
import com.example.data.remote.AppUpdateDownloadState
import com.example.performance.NovaCacheAnalyzer
import com.example.performance.NovaMediaThumbCache
import com.example.performance.NovaOptimizationReport
import com.example.performance.NovaPerfConfig
import com.example.performance.NovaPerfMode
import com.example.performance.NovaPerformanceOptimizer
import com.example.security.AppSigningFingerprintHelper
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.graphics.Color
import com.example.ui.components.ChatAnalyticsDashboardDialog
import com.example.ui.components.ConsoleCategory
import com.example.ui.components.ConsoleCryptoPlaygroundCard
import com.example.ui.components.ConsoleMemoryAndTimersCard
import com.example.ui.components.ConsoleOverviewHeader
import com.example.data.model.CustomStickerItem
import com.example.data.model.CustomStickerPack
import com.example.data.model.SharedStickerPackPayload
import com.example.ui.components.ConsoleSigningKeyCard
import com.example.ui.components.ConsoleStickerPackManagerSection
import com.example.ui.components.ConsoleTerminalCard
import com.example.ui.components.ConsoleTerminalEntry
import com.example.ui.components.ConsoleWebRtcMonitorCard
import com.example.ui.components.NovaAvatar
import com.example.ui.components.NovaGlassCard
import com.example.ui.components.NovaGlassIconBadge
import com.example.ui.components.NovaGlassNeonColor
import com.example.ui.components.novaGlassAmbientBackground
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.staggeredReveal
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeConsoleScreen(
  myProfile: DirectoryProfile?,
  directoryState: UiState<List<DirectoryProfile>>,
  chatsState: UiState<List<ChatRoom>>,
  reportsState: UiState<List<UserReport>>,
  blockedUsers: List<PrivateUserDoc>,
  diagnosticLog: String? = null,
  isNetworkAvailable: Boolean = true,
  onSwitchToStandardMode: () -> Unit,
  onOpenZavqonAi: () -> Unit,
  onInspectUser: (DirectoryProfile) -> Unit,
  onResolveReport: (String, ReportDecision, String) -> Unit,
  onUnblockUser: (String) -> Unit,
  onResetPasswordVerification: () -> Unit,
  onRunE2eeTest: () -> Unit = {},
  onRunNotificationTest: () -> Unit = {},
  onRunPresenceTest: () -> Unit = {},
  onCreateTestPoll: () -> Unit = {},
  onStartVoiceCallTest: () -> Unit = {},
  onStartVideoNoteTest: () -> Unit = {},
  animatedAvatarsEnabled: Boolean = true,
  onRunCatalogAudit: () -> Unit = {},
  onRunKeyIntegrityAudit: () -> Unit = {},
  onResolveAllOpenReports: () -> Unit = {},
  onBuildDiagnosticsReport: () -> String = { "" },
  perfMode: NovaPerfMode = NovaPerfMode.AUTO,
  onCyclePerfMode: () -> Unit = {},
  onClearCaches: () -> Unit = {},
  onRunBenchmark: () -> Unit = {},
  latestAppUpdate: AppUpdateInfo? = null,
  isCheckingUpdates: Boolean = false,
  onSyncUpdates: () -> Unit = {},
  terminalHistory: List<ConsoleTerminalEntry> = emptyList(),
  onExecuteCommand: (String) -> Unit = {},
  onClearTerminalHistory: () -> Unit = {},
  activeCallSession: NovaCallSession? = null,
  callPeerStates: Map<String, String> = emptyMap(),
  activeGroupCallsCount: Int = 0,
  activeSecretTimersCount: Int = 0,
  decryptedCacheEntries: Int = 0,
  customAlertProfilesCount: Int = 0,
  onRunDeepOptimization: () -> Unit = {},
  onOpenActiveCall: () -> Unit = {},
  onOpenNotificationCalibration: (() -> Unit)? = null,
  minimalMode: Boolean = false,
  isDarkTheme: Boolean = false,
  onToggleDarkTheme: (() -> Unit)? = null,
  onOpenFeatures: () -> Unit = {},
  effectiveAppMode: AppMode = AppMode.STANDARD,
  isPasswordVerified: Boolean = false,
  onSwitchAppMode: (AppMode) -> Unit = {},
  onOpenPasswordVerification: () -> Unit = {},
  perfConfig: NovaPerfConfig? = null,
  onSetPerfMode: (NovaPerfMode) -> Unit = {},
  glassBlurIntensityDp: Float = 18f,
  onSetGlassBlurIntensityDp: (Float) -> Unit = {},
  glassNeonColor: NovaGlassNeonColor = NovaGlassNeonColor.ADAPTIVE,
  onSetGlassNeonColor: (NovaGlassNeonColor) -> Unit = {},
  encryptMessagesEnabled: Boolean = false,
  onSetEncryptMessagesEnabled: (Boolean) -> Unit = {},
  keyFingerprint: String = "",
  onRotateE2eeKeys: () -> Unit = {},
  onSmartClearCache: (Boolean) -> Unit = { onClearCaches() },
  onClearSearchHistory: () -> Unit = {},
  lastOptimizationReport: NovaOptimizationReport? = null,
  lastUpdateCheckError: String? = null,
  updateDownloadState: AppUpdateDownloadState = AppUpdateDownloadState.Idle,
  updateNotificationsEnabled: Boolean = true,
  onSetUpdateNotificationsEnabled: (Boolean) -> Unit = {},
  onStartUpdateDownload: (AppUpdateInfo?) -> Unit = {},
  onCancelUpdateDownload: () -> Unit = {},
  onOpenDownloadedUpdate: () -> Unit = {},
  onApplyUpdateAndRestart: (AppUpdateInfo) -> Unit = {},
  onTriggerExternalTestNotification: () -> Unit = {},
  onTestMessageSound: () -> Unit = {},
  analyticsMessagesByChat: Map<String, List<DecryptedMessage>> = emptyMap(),
  peerDisplayNames: Map<String, String> = emptyMap(),
  customStickerPacks: List<CustomStickerPack> = emptyList(),
  isUploadingStickerImage: Boolean = false,
  onCreateCustomStickerPack: (String, String, List<CustomStickerItem>) -> Unit = { _, _, _ -> },
  onCreateCustomStickerPackWithCategory: ((String, String, String, List<CustomStickerItem>) -> Unit)? = null,
  onUploadStickerImageForNewPack: (Uri, (String, String) -> Unit) -> Unit = { _, _ -> },
  onAddStickerFromPhotoToPack: (String, String, Uri) -> Unit = { _, _, _ -> },
  onDeleteCustomStickerPack: (String) -> Unit = {},
  onShareStickerPackToChat: (ChatRoom, SharedStickerPackPayload) -> Unit = { _, _ -> },
  onImportCustomStickerPack: (CustomStickerPack) -> Unit = {},
  favoriteCustomStickers: List<CustomStickerItem> = emptyList(),
  onToggleFavoriteCustomSticker: (CustomStickerItem) -> Unit = {},
  onSyncFavoriteStickersFromStudio: (String) -> Unit = {},
  stickerCloudSyncState: com.example.data.model.StickerCloudSyncUiState = com.example.data.model.StickerCloudSyncUiState(),
  onToggleStickerAutoBackup: (Boolean) -> Unit = {},
  onBackupStickerPacksToCloud: () -> Unit = {},
  onRestoreStickerPacksFromCloud: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  if (!minimalMode) {
    BackHandler(onBack = onSwitchToStandardMode)
  }
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val signingInfo = remember(context) { AppSigningFingerprintHelper.readAppSigningInfo(context) }
  val activePerf = perfConfig ?: remember(perfMode) {
    NovaPerformanceOptimizer.resolveConfig(context, perfMode)
  }
  val memoryUsedMb = remember {
    val rt = Runtime.getRuntime()
    ((rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)).coerceAtLeast(1L)
  }
  val memoryMaxMb = remember {
    (Runtime.getRuntime().maxMemory() / (1024L * 1024L)).coerceAtLeast(64L)
  }
  var cacheVersion by remember { mutableIntStateOf(0) }
  val diskCacheKb by produceState(initialValue = 0L, key1 = context, key2 = cacheVersion) {
    value = withContext(Dispatchers.IO) {
      runCatching {
        context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() } / 1024L
      }.getOrDefault(0L)
    }
  }
  var warnDialogReport by remember { mutableStateOf<UserReport?>(null) }
  var warnNoteInput by remember { mutableStateOf("") }
  var directorySearchQuery by remember { mutableStateOf("") }
  var onlyOpenReports by remember { mutableStateOf(false) }
  var copiedDiagnosticsBanner by remember { mutableStateOf(false) }
  var showAnalyticsDashboard by remember { mutableStateOf(false) }
  var selectedCategory by remember { mutableStateOf(ConsoleCategory.ALL) }
  fun inConsoleCat(vararg cats: ConsoleCategory): Boolean =
    selectedCategory == ConsoleCategory.ALL || selectedCategory in cats

  val users = (directoryState as? UiState.Success)?.data.orEmpty()
  val chats = (chatsState as? UiState.Success)?.data.orEmpty()
  val reports = (reportsState as? UiState.Success)?.data.orEmpty()
  val filteredUsers = remember(users, directorySearchQuery) {
    val q = directorySearchQuery.trim()
    if (q.isEmpty()) users
    else users.filter {
      it.displayName.contains(q, ignoreCase = true) ||
        it.novaId.contains(q, ignoreCase = true) ||
        it.username.contains(q.removePrefix("@"), ignoreCase = true) ||
        it.roleBadge.contains(q, ignoreCase = true)
    }
  }
  val displayedReports = remember(reports, onlyOpenReports) {
    if (onlyOpenReports) reports.filter { it.status == "OPEN" } else reports
  }
  val onlineUsersCount = remember(users) { users.count { it.isActivelyOnline() } }
  val recentOfflineCount = remember(users) { users.count { !it.isActivelyOnline() && it.parsedStatus != UserStatus.INVISIBLE } }
  val dndCount = remember(users) { users.count { it.parsedStatus == UserStatus.DND } }
  val invisibleCount = remember(users) { users.count { it.parsedStatus == UserStatus.INVISIBLE } }
  val directCount = remember(chats) { chats.count { it.parsedType == ChatType.DIRECT } }
  val groupCount = remember(chats) { chats.count { it.parsedType == ChatType.GROUP } }
  val channelCount = remember(chats) { chats.count { it.parsedType == ChatType.CHANNEL } }
  val pinnedCount = remember(chats) { chats.count { it.pinnedMessageId.isNotBlank() } }
  val openReportsCount = remember(reports) { reports.count { it.status == "OPEN" } }
  val peerMap = remember(users) { users.associateBy { it.userId } }
  val timeFormat = remember { SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()) }
  val listState = rememberLazyListState()

  Scaffold(
    modifier = modifier.novaGlassAmbientBackground(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
          scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        ),
        title = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            NovaGlassIconBadge(
              icon = if (minimalMode) Icons.Filled.Terminal else Icons.Filled.AdminPanelSettings,
              tint = NovaCyan,
              size = 36.dp,
              iconSize = 20.dp,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = if (minimalMode) "Консоль" else "Защищённая консоль",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = if (minimalMode) {
                  "Терминал • E2EE • Оптимизация • CPU: ${perfMode.labelRu}"
                } else {
                  "Верификация пройдена • ${myProfile?.novaId ?: "NOVA"}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        },
        actions = {
          if (minimalMode) {
            if (onToggleDarkTheme != null) {
              IconButton(
                onClick = onToggleDarkTheme,
                modifier = Modifier.testTag("console_toggle_theme_button"),
              ) {
                Icon(
                  imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                  contentDescription = if (isDarkTheme) "Светлая тема" else "Тёмная тема",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          } else {
            FilledTonalButton(
              onClick = onSwitchToStandardMode,
              modifier = Modifier
                .padding(end = 8.dp)
                .height(48.dp)
                .testTag("switch_to_standard_mode"),
            ) {
              Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Для всех")
            }
          }
        },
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
      val contentMaxWidth = if (maxWidth >= 700.dp) 840.dp else 720.dp
      val horizontalPad = if (maxWidth >= 600.dp) 20.dp else 14.dp
      LazyColumn(
        state = listState,
        modifier = Modifier
          .widthIn(max = contentMaxWidth)
          .fillMaxSize()
          .testTag("employee_console_list"),
        contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item(key = "console_overview_header", contentType = "console_header") {
          ConsoleOverviewHeader(
            isNetworkAvailable = isNetworkAvailable,
            isPasswordVerified = isPasswordVerified,
            perfMode = perfMode,
            hasUpdateAvailable = latestAppUpdate != null,
            minimalMode = minimalMode,
            selectedCategory = selectedCategory,
            onSelectCategory = { selectedCategory = it },
            glassBlurIntensityDp = glassBlurIntensityDp,
            onSetGlassBlurIntensityDp = onSetGlassBlurIntensityDp,
            glassNeonColor = glassNeonColor,
            onSetGlassNeonColor = onSetGlassNeonColor,
          )
        }

        if (!minimalMode && inConsoleCat(ConsoleCategory.SYSTEM)) {
        // Quick Mode & SpeakAI bar + Features CTA
        item(key = "console_quick_mode", contentType = "console_actions") {
          Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
              .animateItem()
              .staggeredReveal(0, selectedCategory),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = onOpenZavqonAi,
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("console_open_zavqon"),
              ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Тест SpeakAI", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              OutlinedButton(
                onClick = onSwitchToStandardMode,
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("console_exit_to_user_mode"),
              ) {
                Icon(Icons.Filled.Group, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Обычный режим", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
            FilledTonalButton(
              onClick = onOpenFeatures,
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("settings_view_features_button"),
            ) {
              Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Функции и архитектура Notechat", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }

        // App Mode & Verification Card (moved from Settings)
        item(key = "console_app_mode_card", contentType = "console_card") {
          NovaGlassCard(
            cornerRadius = 20.dp,
            highlighted = isPasswordVerified,
            accentBorderColor = if (isPasswordVerified) NovaCyan else MaterialTheme.colorScheme.primary,
            modifier = Modifier
              .animateItem()
              .staggeredReveal(1, selectedCategory)
              .testTag("console_app_mode_card"),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                NovaGlassIconBadge(
                  icon = Icons.Filled.AdminPanelSettings,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Режим работы Notechat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
              Text(
                text = if (isPasswordVerified) {
                  "Верификация паролем пройдена — доступны оба режима: обычный и консоль."
                } else {
                  "Режим «Для всех» активен. Режим консоли открывается после верификации паролем."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                AppMode.entries.forEachIndexed { index, mode ->
                  SegmentedButton(
                    selected = effectiveAppMode == mode,
                    onClick = { onSwitchAppMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index, AppMode.entries.size),
                    modifier = Modifier.testTag("settings_app_mode_${mode.name}"),
                  ) {
                    Text(
                      text = if (mode == AppMode.EMPLOYEE_CONSOLE && !isPasswordVerified) "${mode.labelRu} 🔒" else mode.labelRu,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
              if (!isPasswordVerified) {
                OutlinedButton(
                  onClick = onOpenPasswordVerification,
                  modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_verify_password_button"),
                ) {
                  Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Пройти верификацию паролем", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              } else {
                TextButton(
                  onClick = onResetPasswordVerification,
                  modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp).testTag("settings_reset_verification_button"),
                ) {
                  Text("Сбросить верификацию")
                }
              }
            }
          }
        }

        // System Telemetry Cards
        item(key = "console_telemetry_cards", contentType = "console_metrics") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            ConsoleMetricCard(
              label = "В сети / Всего",
              value = "$onlineUsersCount / ${users.size}",
              modifier = Modifier.weight(1f),
            )
            ConsoleMetricCard(
              label = "Комнаты E2EE",
              value = "${chats.size}",
              modifier = Modifier.weight(1f),
            )
            ConsoleMetricCard(
              label = "Репорты",
              value = "$openReportsCount откр.",
              modifier = Modifier.weight(1f),
            )
          }
        }
        } // end !minimalMode top messenger summary blocks

        // Performance & FPS Profile Card (moved from Settings)
        if (inConsoleCat(ConsoleCategory.SYSTEM)) {
        item(key = "console_performance_card", contentType = "console_card") {
          NovaGlassCard(
            cornerRadius = 20.dp,
            accentBorderColor = NovaCyan,
            modifier = Modifier
              .fillMaxWidth()
              .animateItem()
              .staggeredReveal(2, selectedCategory)
              .testTag("settings_performance_card"),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                NovaGlassIconBadge(icon = Icons.Filled.Memory, tint = NovaCyan)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Плавность интерфейса и FPS", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
              Text(
                text = "${activePerf.detectedChipLabel} • ${activePerf.cpuCores} ядер • ${activePerf.memoryClassMb} МБ RAM",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "Профиль: ${activePerf.detectedTier.labelRu} • ${activePerf.videoNoteFrameRate} FPS • Анимации: ${if (activePerf.enablePulseAnimations) "плавные" else "эконом"}",
                style = MaterialTheme.typography.labelSmall,
                color = NovaCyan,
              )
              SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                NovaPerfMode.entries.forEachIndexed { index, mode ->
                  SegmentedButton(
                    selected = perfMode == mode,
                    onClick = { onSetPerfMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index, NovaPerfMode.entries.size),
                    modifier = Modifier.testTag("settings_perf_mode_${mode.name}"),
                  ) {
                    Text(mode.labelRu, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }
            }
          }
        }

        }

        // Custom Sticker Pack Manager, Creator & Web Studio (PC / Android / iPhone)
        if (inConsoleCat(ConsoleCategory.STICKERS)) {
          item(key = "console_sticker_manager", contentType = "console_card") {
            ConsoleStickerPackManagerSection(
              customStickerPacks = customStickerPacks,
              availableChats = chats,
              isUploadingStickerImage = isUploadingStickerImage,
              onCreateCustomPack = onCreateCustomStickerPack,
              onCreateCustomPackWithCategory = onCreateCustomStickerPackWithCategory,
              onUploadStickerImageForNewPack = onUploadStickerImageForNewPack,
              onAddStickerFromPhotoToPack = onAddStickerFromPhotoToPack,
              onDeleteCustomPack = onDeleteCustomStickerPack,
              onShareStickerPackToChat = onShareStickerPackToChat,
              onImportCustomPack = onImportCustomStickerPack,
              favoriteStickers = favoriteCustomStickers,
              onToggleFavoriteSticker = onToggleFavoriteCustomSticker,
              onSyncFavoriteStickersFromStudio = onSyncFavoriteStickersFromStudio,
              cloudSyncState = stickerCloudSyncState,
              onToggleCloudAutoSync = onToggleStickerAutoBackup,
              onBackupPacksToCloud = onBackupStickerPacksToCloud,
              onRestorePacksFromCloud = onRestoreStickerPacksFromCloud,
              modifier = Modifier
                .animateItem()
                .staggeredReveal(1, selectedCategory),
            )
          }
        }

        // App Updates Management & Restart Card (moved from Settings)
        if (inConsoleCat(ConsoleCategory.UPDATES)) {
        item(key = "console_updates_card", contentType = "console_card") {
          NovaGlassCard(
            cornerRadius = 20.dp,
            highlighted = latestAppUpdate != null,
            accentBorderColor = if (latestAppUpdate != null) NovaCyan else MaterialTheme.colorScheme.primary,
            modifier = Modifier
              .fillMaxWidth()
              .animateItem()
              .staggeredReveal(1, selectedCategory)
              .testTag("settings_updates_card"),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                NovaGlassIconBadge(icon = Icons.Filled.SystemUpdate, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Обновления Notechat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
              Text(
                text = "Текущая версия: ${BuildConfig.VERSION_NAME} (сборка ${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Уведомления о новых версиях", style = MaterialTheme.typography.titleSmall)
                  Text(
                    "Push и фоновая синхронизация обновлений",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = updateNotificationsEnabled,
                  onCheckedChange = onSetUpdateNotificationsEnabled,
                  modifier = Modifier.testTag("settings_update_notifications_switch"),
                )
              }
              if (latestAppUpdate != null) {
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.fillMaxWidth().testTag("settings_available_update_box"),
                ) {
                  Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = "Доступно обновление: ${latestAppUpdate.versionName}",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    if (latestAppUpdate.changelog.isNotBlank()) {
                      Text(
                        text = latestAppUpdate.changelog,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                    }
                    when (updateDownloadState) {
                      is AppUpdateDownloadState.Downloading -> {
                        val pct = (updateDownloadState.progress * 100f).toInt().coerceIn(0, 100)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                          Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                          ) {
                            Text(
                              text = updateDownloadState.stageLabel,
                              style = MaterialTheme.typography.labelSmall,
                              color = NovaCyan,
                            )
                            Text(
                              text = "$pct% • ${formatConsoleBytes(updateDownloadState.downloadedBytes)}",
                              style = MaterialTheme.typography.labelSmall,
                              fontWeight = FontWeight.Bold,
                            )
                          }
                          LinearProgressIndicator(
                            progress = { updateDownloadState.progress.coerceIn(0f, 1f) },
                            color = NovaCyan,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                          )
                          OutlinedButton(
                            onClick = onCancelUpdateDownload,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_cancel_update_download_button"),
                          ) {
                            Text("Отменить загрузку")
                          }
                        }
                      }
                      is AppUpdateDownloadState.Completed -> {
                        Surface(
                          color = NovaCyan.copy(alpha = 0.14f),
                          shape = RoundedCornerShape(10.dp),
                          modifier = Modifier.fillMaxWidth(),
                        ) {
                          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                              text = "Пакет загружен и проверен ✓ (SHA-256: ${updateDownloadState.sha256Short})",
                              style = MaterialTheme.typography.labelMedium,
                              fontWeight = FontWeight.Bold,
                              color = NovaCyan,
                            )
                            Text(
                              text = "${updateDownloadState.fileName} • ${formatConsoleBytes(updateDownloadState.sizeBytes)}",
                              style = MaterialTheme.typography.labelSmall,
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                          }
                        }
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                          Button(
                            onClick = onOpenDownloadedUpdate,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_open_downloaded_update_button"),
                          ) {
                            Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Открыть", maxLines = 1, overflow = TextOverflow.Ellipsis)
                          }
                          if (latestAppUpdate.releaseUrl.startsWith("https://", ignoreCase = true)) {
                            OutlinedButton(
                              onClick = {
                                runCatching {
                                  context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(latestAppUpdate.releaseUrl))
                                      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                  )
                                }
                              },
                              modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_open_update_release_button"),
                            ) {
                              Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                              Spacer(modifier = Modifier.width(6.dp))
                              Text("Релиз", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                          }
                        }
                      }
                      is AppUpdateDownloadState.Failed -> {
                        Text(
                          text = updateDownloadState.message,
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.error,
                        )
                        FilledTonalButton(
                          onClick = { onStartUpdateDownload(latestAppUpdate) },
                          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_retry_update_download_button"),
                        ) {
                          Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                          Spacer(modifier = Modifier.width(6.dp))
                          Text("Повторить загрузку")
                        }
                      }
                      AppUpdateDownloadState.Idle -> {
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                          Button(
                            onClick = { onStartUpdateDownload(latestAppUpdate) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_start_update_download_button"),
                          ) {
                            Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Загрузить", maxLines = 1, overflow = TextOverflow.Ellipsis)
                          }
                          if (latestAppUpdate.releaseUrl.startsWith("https://", ignoreCase = true)) {
                            OutlinedButton(
                              onClick = {
                                runCatching {
                                  context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(latestAppUpdate.releaseUrl))
                                      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                  )
                                }
                              },
                              modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_open_update_release_button"),
                            ) {
                              Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                              Spacer(modifier = Modifier.width(6.dp))
                              Text("Релиз", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                          }
                        }
                      }
                    }
                    FilledTonalButton(
                      onClick = { onApplyUpdateAndRestart(latestAppUpdate) },
                      modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_apply_update_restart_button"),
                    ) {
                      Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text("Применить и перезапустить", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                  }
                }
              }
              lastUpdateCheckError?.let { err ->
                Text(
                  text = err,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.error,
                )
              }
              Button(
                onClick = onSyncUpdates,
                enabled = !isCheckingUpdates,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_check_updates_button"),
              ) {
                if (isCheckingUpdates) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Проверка обновлений...")
                } else {
                  Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Проверить обновления")
                }
              }
            }
          }
        }

        // APK Signing Keys (SHA-1 / SHA-256) & Release Sync Card
        item(key = "console_signing_keys", contentType = "console_card") {
          ConsoleSigningKeyCard(
            signingInfo = signingInfo,
            latestAppUpdate = latestAppUpdate,
            isCheckingUpdates = isCheckingUpdates,
            onSyncUpdates = onSyncUpdates,
          )
        }

        }

        if (!minimalMode && inConsoleCat(ConsoleCategory.DIAGNOSTICS)) {
        // Console Detailed Statistics & Analytics Dashboard Card (moved from Settings)
        item(key = "console_detailed_stats", contentType = "console_card") {
          val totalAnalyzedMessages = remember(analyticsMessagesByChat) {
            analyticsMessagesByChat.values.sumOf { it.size }
          }
          NovaGlassCard(
            cornerRadius = 20.dp,
            accentBorderColor = NovaCyan,
            modifier = Modifier
              .animateItem()
              .staggeredReveal(1, selectedCategory)
              .testTag("console_stats_card"),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                NovaGlassIconBadge(icon = Icons.Filled.Analytics, tint = NovaCyan)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Статистика и аналитика Notechat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
              Text(
                text = "Чаты: Личных $directCount • Групп $groupCount • Каналов $channelCount • Закрепов $pinnedCount",
                style = MaterialTheme.typography.bodySmall,
              )
              Text(
                text = "Присутствие: В сети $onlineUsersCount • Был недавно $recentOfflineCount • DND $dndCount • Невидимка $invisibleCount",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "Сеть: ${if (isNetworkAvailable) "Подключена (онлайн)" else "Нет сети (оффлайн)"} • В кэше анализа: $totalAnalyzedMessages сообщ.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
              FilledTonalButton(
                onClick = { showAnalyticsDashboard = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_open_analytics_button"),
              ) {
                Icon(Icons.Filled.Analytics, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Открыть дашборд аналитики", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }
        } // end !minimalMode detailed stats

        // E2EE, Cache Breakdown, Smart Clean & Deep Optimization Card (moved from Settings)
        if (inConsoleCat(ConsoleCategory.SYSTEM, ConsoleCategory.DIAGNOSTICS)) {
        item(key = "console_e2ee_cache", contentType = "console_card") {
          val cacheBreakdown = remember(cacheVersion, context) { NovaCacheAnalyzer.inspect(context) }
          val thumbCapMb = remember(cacheVersion) { (NovaMediaThumbCache.maxCapacityKb() / 1024).coerceAtLeast(1) }
          val cachedRoomsNow = remember(cacheVersion, lastOptimizationReport) {
            NovaLocalChatHistoryCache.memoryRoomCount()
          }
          NovaGlassCard(
            cornerRadius = 20.dp,
            accentBorderColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
              .fillMaxWidth()
              .animateItem()
              .staggeredReveal(2, selectedCategory)
              .testTag("console_e2ee_cache_card"),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                NovaGlassIconBadge(icon = Icons.Filled.Key, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Шифрование, кэш и память", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Шифровать сообщения (AES-256-GCM)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                  Text(
                    text = if (encryptMessagesEnabled) "Включено: текст, голос и медиа шифруются" else "Выключено: сообщения без E2EE-обёртки",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = encryptMessagesEnabled,
                  onCheckedChange = onSetEncryptMessagesEnabled,
                  modifier = Modifier.testTag("encrypt_messages_switch"),
                )
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Offline Persistence: Активен • Кэш диска: $diskCacheKb КБ",
                  style = MaterialTheme.typography.bodySmall,
                )
              }
              if (keyFingerprint.isNotBlank()) {
                Text(
                  text = "Отпечаток ключа ECDH P-256: $keyFingerprint",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("settings_cache_breakdown_card"),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text("Детализация кэша и RAM-буфера", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  Text(
                    text = "Фото/видео: ${NovaCacheAnalyzer.formatBytes(cacheBreakdown.imagesBytes + cacheBreakdown.videoBytes)} • Аудио: ${NovaCacheAnalyzer.formatBytes(cacheBreakdown.audioBytes)} • Обои: ${NovaCacheAnalyzer.formatBytes(cacheBreakdown.wallpaperBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = "RAM OOM-кэш: ${NovaMediaThumbCache.currentSizeKb()} КБ / ${thumbCapMb} МБ • Попаданий: ${NovaMediaThumbCache.hitRatePercent()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = NovaCyan,
                  )
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FilledTonalButton(
                  onClick = {
                    onSmartClearCache(true)
                    cacheVersion++
                  },
                  modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_smart_clear_cache_button"),
                ) {
                  Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Умная очистка", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                  onClick = onClearSearchHistory,
                  modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_clear_search_history_button"),
                ) {
                  Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("История поиска", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
              Button(
                onClick = {
                  onRunDeepOptimization()
                  cacheVersion++
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_deep_optimize_button"),
              ) {
                Icon(Icons.Filled.Memory, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Оптимизировать память ($cachedRoomsNow чатов)", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              if (lastOptimizationReport != null) {
                Surface(
                  color = NovaCyan.copy(alpha = 0.12f),
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, NovaCyan.copy(alpha = 0.4f)),
                  modifier = Modifier.fillMaxWidth().testTag("settings_optimization_report_card"),
                ) {
                  Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                  ) {
                    Text(
                      text = "Отчёт оптимизации (${lastOptimizationReport.durationMs} мс)",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = NovaCyan,
                    )
                    Text(
                      text = "Затёрто файлов: ${NovaCacheAnalyzer.formatBytes(lastOptimizationReport.freedBytes)} • Таймерных удалено: ${lastOptimizationReport.purgedExpiredMessages}",
                      style = MaterialTheme.typography.labelSmall,
                    )
                    Text(
                      text = "Сжато комнат ОЗУ: ${lastOptimizationReport.trimmedMemoryRooms} • Текущая куча JVM: ${lastOptimizationReport.usedHeapMb} МБ",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
              OutlinedButton(
                onClick = onRotateE2eeKeys,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("rotate_e2ee_keys_button"),
              ) {
                Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Обновить ключи E2EE", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }

        }

        // Console Test Functions & Diagnostics
        if (inConsoleCat(ConsoleCategory.DIAGNOSTICS)) {
        item(key = "console_tests_section", contentType = "console_card") {
          NovaGlassCard(
            cornerRadius = 20.dp,
            accentBorderColor = MaterialTheme.colorScheme.secondary,
            modifier = Modifier
              .animateItem()
              .staggeredReveal(3, selectedCategory)
              .testTag("console_tests_card"),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                NovaGlassIconBadge(icon = Icons.Filled.BugReport, tint = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = if (minimalMode) "Система и производительность" else "Тестовые функции",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
              if (!minimalMode) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FilledTonalButton(
                  onClick = onRunE2eeTest,
                  modifier = Modifier.weight(1f).height(48.dp).testTag("console_test_e2ee"),
                ) {
                  Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Тест E2EE", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                  onClick = onRunNotificationTest,
                  modifier = Modifier.weight(1f).height(48.dp).testTag("console_test_notification"),
                ) {
                  Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Тест Push", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = onRunPresenceTest,
                  modifier = Modifier.weight(1f).height(48.dp).testTag("console_test_presence"),
                ) {
                  Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Тест сети", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                  onClick = onCreateTestPoll,
                  modifier = Modifier.weight(1f).height(48.dp).testTag("console_test_poll"),
                ) {
                  Icon(Icons.Filled.Poll, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Тест опрос", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
              } // end !minimalMode top 2 test rows
              if (onOpenNotificationCalibration != null) {
                FilledTonalButton(
                  onClick = onOpenNotificationCalibration,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("console_notification_calibration_button"),
                ) {
                  Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Студия калибровки уведомлений", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
              if (!minimalMode) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FilledTonalButton(
                  onClick = onStartVoiceCallTest,
                  modifier = Modifier.weight(1f).height(48.dp).testTag("console_test_voice_call"),
                ) {
                  Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Тест звонка", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                  onClick = onStartVideoNoteTest,
                  modifier = Modifier.weight(1f).height(48.dp).testTag("console_test_video_note"),
                ) {
                  Icon(Icons.Filled.RadioButtonChecked, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Тест кружка", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = onRunCatalogAudit,
                  modifier = Modifier.weight(1f).height(48.dp).testTag("console_audit_catalog_button"),
                ) {
                  Icon(Icons.Filled.Storage, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Аудит GIF и кэша", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                  onClick = onRunKeyIntegrityAudit,
                  modifier = Modifier.weight(1f).height(48.dp).testTag("console_audit_keys_button"),
                ) {
                  Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Аудит ключей", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
              } // end !minimalMode messenger test actions
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FilledTonalButton(
                  onClick = onRunBenchmark,
                  modifier = Modifier.weight(1f).height(48.dp).testTag("console_run_benchmark_button"),
                ) {
                  Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Бенчмарк", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                  onClick = onClearCaches,
                  modifier = Modifier.weight(1f).height(48.dp).testTag("console_clear_cache_button"),
                ) {
                  Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Очистить кэш", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
              OutlinedButton(
                onClick = onCyclePerfMode,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("console_cycle_perf_button"),
              ) {
                Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Профиль CPU/FPS: ${perfMode.labelRu}", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              OutlinedButton(
                onClick = {
                  val fullReport = onBuildDiagnosticsReport()
                  if (fullReport.isNotBlank()) {
                    clipboardManager.setText(AnnotatedString(fullReport))
                    copiedDiagnosticsBanner = true
                  }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("console_export_diagnostics_button"),
              ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (copiedDiagnosticsBanner) "Полный отчёт скопирован ✓" else "Скопировать отчёт диагностики")
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = onTestMessageSound,
                  modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("test_notification_sound_button"),
                ) {
                  Text("Тест звука", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                  onClick = onTriggerExternalTestNotification,
                  modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("test_external_notification_button"),
                ) {
                  Text("Внешний Push", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
              OutlinedButton(
                onClick = {
                  val intent = Intent().apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                      action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
                      putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    } else {
                      action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                      data = Uri.fromParts("package", context.packageName, null)
                    }
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                  }
                  runCatching { context.startActivity(intent) }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_system_notif_settings_button"),
              ) {
                Text("Системные настройки уведомлений Android", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              if (!diagnosticLog.isNullOrBlank()) {
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainerHigh,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("console_diagnostic_output"),
                ) {
                  Text(
                    text = diagnosticLog,
                    style = MaterialTheme.typography.labelMedium,
                    color = NovaCyan,
                    modifier = Modifier.padding(10.dp),
                  )
                }
              }
            }
          }
        }

        // Interactive Console Terminal
        item(key = "console_terminal_card", contentType = "console_terminal") {
          ConsoleTerminalCard(
            history = terminalHistory,
            onExecuteCommand = onExecuteCommand,
            onClearHistory = onClearTerminalHistory,
          )
        }

        if (!minimalMode && inConsoleCat(ConsoleCategory.DIAGNOSTICS)) {
        // WebRTC Group & 1:1 Calls Live Monitor
        item(key = "console_webrtc_monitor", contentType = "console_card") {
          ConsoleWebRtcMonitorCard(
            activeCall = activeCallSession,
            peerStates = callPeerStates,
            activeGroupCallsCount = activeGroupCallsCount,
            onOpenActiveCall = {
              if (activeCallSession != null) onOpenActiveCall() else onStartVoiceCallTest()
            },
          )
        }
        }
        }

        // RAM, Cache & Self-Destruct Timers Inspector
        if (inConsoleCat(ConsoleCategory.SYSTEM, ConsoleCategory.DIAGNOSTICS)) {
        item(key = "console_ram_timers", contentType = "console_card") {
          ConsoleMemoryAndTimersCard(
            memoryUsedMb = memoryUsedMb,
            memoryMaxMb = memoryMaxMb,
            cacheKb = diskCacheKb,
            decryptedCacheEntries = decryptedCacheEntries,
            activeSecretTimersCount = activeSecretTimersCount,
            customAlertProfilesCount = customAlertProfilesCount,
            onRunDeepOptimization = onRunDeepOptimization,
          )
        }
        }

        // Interactive AES-256-GCM Crypto Playground
        if (inConsoleCat(ConsoleCategory.DIAGNOSTICS)) {
        item(key = "console_crypto_playground", contentType = "console_card") {
          ConsoleCryptoPlaygroundCard()
        }
        }

        if (!minimalMode && inConsoleCat(ConsoleCategory.MODERATION)) {
        // Nova Directory Quick Inspect (tap avatar -> Write / Block / Report)
        item(key = "console_directory_header", contentType = "console_header") {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Участники Notechat (${filteredUsers.size})",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            OutlinedTextField(
              value = directorySearchQuery,
              onValueChange = { directorySearchQuery = it.take(64) },
              placeholder = { Text("Поиск по имени, @username, ID или роли...") },
              leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
              trailingIcon = {
                if (directorySearchQuery.isNotEmpty()) {
                  IconButton(onClick = { directorySearchQuery = "" }) {
                    Icon(Icons.Filled.Close, contentDescription = "Очистить")
                  }
                }
              },
              singleLine = true,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("console_user_search_input"),
            )
          }
        }
        items(filteredUsers, key = { "console_user_${it.userId}" }, contentType = { "console_user" }) { person ->
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable { onInspectUser(person) }
              .testTag("console_user_card_${person.userId}"),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              NovaAvatar(
                displayName = person.displayName,
                avatarUrl = person.avatarUrl,
                avatarPreset = person.avatarPreset,
                avatarAnimation = if (animatedAvatarsEnabled) person.parsedAvatarAnimation else AvatarAnimationStyle.NONE,
                status = person.parsedStatus,
                animatePulse = animatedAvatarsEnabled,
                size = 42.dp,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (person.roleBadge.isNotBlank()) "${person.displayName} • ${person.roleBadge}" else person.displayName,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = "${person.novaId} • ${person.parsedStatus.labelRu}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text = "Действия",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }

        // Moderation Reports Queue
        item(key = "console_reports_header", contentType = "console_header") {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Filled.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                Text(
                  text = "Очередь репортов (${displayedReports.size})",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
              if (openReportsCount > 0) {
                TextButton(
                  onClick = onResolveAllOpenReports,
                  modifier = Modifier.testTag("console_resolve_all_reports_button"),
                ) {
                  Text("Закрыть откр. ($openReportsCount)")
                }
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(
                selected = !onlyOpenReports,
                onClick = { onlyOpenReports = false },
                label = { Text("Все (${reports.size})") },
                modifier = Modifier.testTag("console_reports_filter_all"),
              )
              FilterChip(
                selected = onlyOpenReports,
                onClick = { onlyOpenReports = true },
                label = { Text("Открытые ($openReportsCount)") },
                modifier = Modifier.testTag("console_reports_filter_open"),
              )
            }
          }
        }
        if (displayedReports.isEmpty()) {
          item(key = "console_reports_empty", contentType = "console_card") {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
              Text(
                text = if (onlyOpenReports) {
                  "Открытых жалоб нет. Переключитесь на «Все», чтобы посмотреть историю."
                } else {
                  "Активных жалоб нет. Нажмите на иконку любого пользователя -> «Репорт», чтобы отправить обращение в консоль."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(14.dp),
              )
            }
          }
        } else {
          items(displayedReports, key = { "rep_${it.id}" }, contentType = { "console_report" }) { rep ->
            val isOpen = rep.status == "OPEN"
            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(
                containerColor = if (isOpen) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow,
              ),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "${rep.targetName} (${rep.targetNovaId.ifBlank { rep.targetUid.take(8) }})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Surface(
                    color = when {
                      isOpen -> MaterialTheme.colorScheme.errorContainer
                      rep.parsedDecision == ReportDecision.WARNED -> MaterialTheme.colorScheme.tertiaryContainer
                      else -> MaterialTheme.colorScheme.primaryContainer
                    },
                    shape = RoundedCornerShape(50),
                  ) {
                    Text(
                      text = when {
                        isOpen -> "OPEN"
                        rep.parsedDecision != ReportDecision.NONE -> rep.parsedDecision.badgeRu
                        else -> "РЕШЕНО"
                      },
                      style = MaterialTheme.typography.labelSmall,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                }
                Text(
                  text = "Причина: ${rep.reason}",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Medium,
                )
                if (rep.details.isNotBlank()) {
                  Text(
                    text = rep.details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (!isOpen && rep.resolutionNote.isNotBlank()) {
                  Text(
                    text = "Решение: ${rep.resolutionNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = rep.createdAt?.toDate()?.let { timeFormat.format(it) }.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  peerMap[rep.targetUid]?.let { targetProfile ->
                    TextButton(onClick = { onInspectUser(targetProfile) }) {
                      Text("Профиль")
                    }
                  }
                }
                if (isOpen) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    OutlinedButton(
                      onClick = { onResolveReport(rep.id, ReportDecision.PARDONED, "") },
                      modifier = Modifier
                        .weight(1f)
                        .testTag("report_pardon_${rep.id}"),
                    ) {
                      Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Помиловать", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                      onClick = {
                        warnNoteInput = ""
                        warnDialogReport = rep
                      },
                      colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                      ),
                      modifier = Modifier
                        .weight(1f)
                        .testTag("report_warn_${rep.id}"),
                    ) {
                      Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Предупреждение", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                  }
                }
              }
            }
          }
        }

        // Blocked Users List
        if (blockedUsers.isNotEmpty()) {
          item(key = "console_blocked_header", contentType = "console_header") {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Filled.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error)
              Text(
                text = "Заблокированные (${blockedUsers.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
          }
          items(blockedUsers, key = { "blocked_${it.id}" }, contentType = { "console_blocked" }) { doc ->
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = doc.targetDisplayName.ifBlank { doc.targetUserId },
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                )
                TextButton(
                  onClick = { onUnblockUser(doc.targetUserId) },
                  modifier = Modifier.testTag("console_unblock_${doc.targetUserId}"),
                ) {
                  Text("Разблокировать")
                }
              }
            }
          }
        }
        } // end !minimalMode directory/moderation/blocked sections
      }
    }
  }

  warnDialogReport?.let { rep ->
    AlertDialog(
      onDismissRequest = { warnDialogReport = null },
      title = { Text("Выдать предупреждение?") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Пользователь: ${rep.targetName} (${rep.targetNovaId.ifBlank { rep.targetUid.take(8) }})\nЖалоба: ${rep.reason}",
            style = MaterialTheme.typography.bodySmall,
          )
          OutlinedTextField(
            value = warnNoteInput,
            onValueChange = { warnNoteInput = it.take(300) },
            label = { Text("Комментарий (необязательно)") },
            placeholder = { Text("Например: соблюдайте правила чата") },
            maxLines = 3,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("report_warn_note_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onResolveReport(rep.id, ReportDecision.WARNED, warnNoteInput)
            warnDialogReport = null
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
          modifier = Modifier.testTag("confirm_warn_report_button"),
        ) {
          Text("Выдать предупреждение")
        }
      },
      dismissButton = {
        TextButton(onClick = { warnDialogReport = null }) {
          Text("Отмена")
        }
      },
    )
  }

  if (showAnalyticsDashboard) {
    ChatAnalyticsDashboardDialog(
      initialChatId = null,
      chatsList = chats,
      messagesByChat = analyticsMessagesByChat,
      currentUserId = myProfile?.userId.orEmpty(),
      peerDisplayNames = peerDisplayNames,
      onDismiss = { showAnalyticsDashboard = false },
    )
  }
}

private fun formatConsoleBytes(bytes: Long): String = when {
  bytes < 1024L -> "$bytes Б"
  bytes < 1024L * 1024L -> "${bytes / 1024L} КБ"
  else -> String.format(Locale.US, "%.1f МБ", bytes / (1024.0 * 1024.0))
}

@Composable
private fun ConsoleMetricCard(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  NovaGlassCard(
    modifier = modifier,
    cornerRadius = 18.dp,
    accentBorderColor = MaterialTheme.colorScheme.primary,
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun PasswordVerificationDialog(
  onDismiss: () -> Unit,
  onVerifyPassword: (String, (Boolean) -> Unit) -> Unit,
) {
  var passwordInput by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  var showError by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = NovaCyan) },
    title = { Text("Верификация паролем") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Введите пароль верификации для подтверждения доступа к режиму Консоли Notechat.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = passwordInput,
          onValueChange = {
            passwordInput = it
            showError = false
          },
          label = { Text("Пароль верификации") },
          isError = showError,
          singleLine = true,
          visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
          trailingIcon = {
            IconButton(
              onClick = { passwordVisible = !passwordVisible },
              modifier = Modifier.testTag("toggle_password_visibility"),
            ) {
              Icon(
                imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                contentDescription = if (passwordVisible) "Скрыть пароль" else "Показать пароль",
              )
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("verification_password_input"),
        )
        if (showError) {
          Text(
            text = "Неверный пароль верификации. Попробуйте снова.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onVerifyPassword(passwordInput) { ok ->
            if (ok) onDismiss() else showError = true
          }
        },
        enabled = passwordInput.isNotEmpty(),
        modifier = Modifier.testTag("confirm_password_verification_button"),
      ) {
        Text("Подтвердить")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Отмена")
      }
    },
  )
}
