package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.KeyboardShortcutInfo
import android.view.Menu
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import android.app.Application
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.AuthBootstrapState
import com.example.data.local.NovaLocalOfflineStore
import com.example.data.local.NovaPreferences
import com.example.data.local.NovaRootBootstrapState
import com.example.data.model.AppMode
import com.example.data.model.AppUpdateInfo
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.ChatWallpaperTheme
import com.example.data.model.DeviceAccountRecord
import com.example.data.model.DirectoryProfile
import com.example.data.model.LocalNovaStrings
import com.example.data.model.MessageType
import com.example.data.model.NovaChatLinks
import com.example.data.model.PrivacyAudience
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.model.UserStatus
import com.example.data.model.UserStatusStory
import com.example.data.remote.AppUpdateDownloadState
import com.example.data.remote.NotechatUpdateManager
import com.example.data.remote.NovaNotifications
import com.example.data.repository.NovaMessengerRepository
import com.example.data.repository.SpeakAiRepository
import com.example.performance.LocalNovaPerf
import com.example.performance.NovaPerfMode
import com.example.performance.NovaPerformanceOptimizer
import com.example.security.E2eeCryptoManager
import com.example.security.NovaBiometricManager
import com.example.security.NovaQrContactCodec
import com.example.security.configureAppCheck
import com.example.ui.components.ActiveCallMiniBar
import com.example.ui.components.AddStatusStorySheet
import com.example.ui.components.ContactQrShareAndScanDialog
import com.example.ui.components.DesktopChatInspectorPane
import com.example.ui.components.DesktopChatWelcomePane
import com.example.ui.components.DesktopShortcutsDialog
import com.example.ui.components.DesktopVerticalResizeHandle
import com.example.ui.components.LocalAvatarCornerStyle
import com.example.ui.components.LocalNovaGlassBlurDp
import com.example.ui.components.LocalNovaGlassNeonColor
import com.example.ui.components.MorphingSquaresNavOrbOverlay
import com.example.ui.components.NavOrbDestination
import com.example.ui.components.NovaDesktopSidebarRail
import com.example.ui.components.rememberNovaDesktopCopy
import com.example.ui.components.NotificationCalibrationSheet
import com.example.ui.components.NovaCallOverlayDialog
import com.example.ui.components.NovaMusicPlayerScreen
import com.example.ui.components.NovaSplashLoadingScreen
import com.example.ui.components.PasscodeLockOverlay
import com.example.ui.components.StatusStoryViewerDialog
import com.example.ui.components.StickerManagerModalSheet
import com.example.ui.components.TelegramMusicMiniBar
import com.example.ui.components.UserQuickActionsSheet
import com.example.ui.components.VoiceRoomInviteSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.ChatsHomeScreen
import com.example.ui.screens.EmployeeConsoleScreen
import com.example.ui.screens.FeaturesShowcaseScreen
import com.example.ui.screens.MiniGamesScreen
import com.example.ui.screens.ProfileAndIdScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ZavqonAiScreen
import com.example.ui.screens.onGoogleSignInClicked
import com.example.ui.theme.NovaMotion
import com.example.ui.theme.NovaTheme
import com.example.ui.viewmodel.NovaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

class SessionScopeViewModel : ViewModel() {
  private val stores = LinkedHashMap<String, ViewModelStore>()

  fun ownerFor(uid: String, application: Application?): ViewModelStoreOwner {
    val activeStore = stores.getOrPut(uid) { ViewModelStore() }
    return object : ViewModelStoreOwner, HasDefaultViewModelProviderFactory {
      override val viewModelStore: ViewModelStore = activeStore
      override val defaultViewModelProviderFactory: ViewModelProvider.Factory
        get() = if (application != null) {
          ViewModelProvider.AndroidViewModelFactory.getInstance(application)
        } else {
          ViewModelProvider.NewInstanceFactory()
        }
      override val defaultViewModelCreationExtras: CreationExtras
        get() = MutableCreationExtras().apply {
          if (application != null) set(APPLICATION_KEY, application)
        }
    }
  }

  fun pruneExcept(activeUid: String?) {
    val iterator = stores.entries.iterator()
    while (iterator.hasNext()) {
      val entry = iterator.next()
      if (entry.key != activeUid) {
        entry.value.clear()
        iterator.remove()
      }
    }
  }

  fun clearSession() {
    stores.values.forEach { it.clear() }
    stores.clear()
  }

  override fun onCleared() {
    clearSession()
    super.onCleared()
  }
}

private enum class NovaTab(val labelRu: String) {
  CHATS("Чаты"),
  GAMES("Игры"),
  PROFILE("Профиль"),
  SETTINGS("Настройки"),
  CONSOLE("Консоль"),
}

private val PRIMARY_PHONE_TABS = listOf(
  NovaTab.CHATS,
  NovaTab.GAMES,
  NovaTab.PROFILE,
  NovaTab.SETTINGS,
)

class MainActivity : FragmentActivity() {
  private var latestLaunchIntent by mutableStateOf<Intent?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Mandatory: configure App Check with launch intent before any UI or ViewModels
    configureAppCheck(this, intent)
    NovaNotifications.ensureChannel(this)
    NovaNotifications.ensureCallChannel(this)
    latestLaunchIntent = intent
    enableEdgeToEdge()

    setContent {
      val context = LocalContext.current
      val preferences = remember { NovaPreferences(context.applicationContext) }
      val rootBootstrap by preferences.rootBootstrapFlow.collectAsStateWithLifecycle(
        initialValue = NovaRootBootstrapState(),
      )
      val globalSettings = rootBootstrap.settings

      var passcodeUnlockedOnBoot by remember { mutableStateOf(false) }
      val rootPerfConfig = remember(context, globalSettings.perfMode, globalSettings.liteResourceMode) {
        NovaPerformanceOptimizer.resolveConfig(
          context = context,
          mode = globalSettings.perfMode,
          liteModeOverride = globalSettings.liteResourceMode,
        )
      }
      val effectivePerfConfig = remember(
        rootPerfConfig,
        globalSettings.uiAnimationsEnabled,
        globalSettings.liquidGlassEnabled,
        globalSettings.liteResourceMode,
      ) {
        val allowAnimations = globalSettings.uiAnimationsEnabled && !globalSettings.liteResourceMode
        val allowGlass = globalSettings.liquidGlassEnabled && !globalSettings.liteResourceMode
        val isUltraWeak = globalSettings.liteResourceMode || rootPerfConfig.isUltraLowEnd
        if (allowAnimations && allowGlass && !isUltraWeak) {
          rootPerfConfig
        } else {
          rootPerfConfig.copy(
            enablePulseAnimations = if (allowAnimations && !isUltraWeak) rootPerfConfig.enablePulseAnimations else false,
            enableShimmerEffects = if (allowAnimations && !isUltraWeak) rootPerfConfig.enableShimmerEffects else false,
            allowInfiniteUiAnimations = if (allowAnimations && !isUltraWeak) rootPerfConfig.allowInfiniteUiAnimations else false,
            allowBackdropBlur = if (allowAnimations && allowGlass && !isUltraWeak) rootPerfConfig.allowBackdropBlur else false,
            imageCrossfadeMs = if (allowAnimations && !isUltraWeak) rootPerfConfig.imageCrossfadeMs else 0,
            wallpaperPatternDetailLevel = if (isUltraWeak) 0 else rootPerfConfig.wallpaperPatternDetailLevel,
            cardShadowElevationDp = if (isUltraWeak || !allowGlass) 0 else rootPerfConfig.cardShadowElevationDp,
          )
        }
      }
      val systemDark = isSystemInDarkTheme()
      val isDarkBars = when (globalSettings.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
      }
      LaunchedEffect(isDarkBars) {
        val statusBarStyle = if (isDarkBars) {
          SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
          SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        }
        val navBarStyle = if (isDarkBars) {
          SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
          SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = statusBarStyle, navigationBarStyle = navBarStyle)
      }

      NovaTheme(
        themeMode = globalSettings.themeMode,
        messengerAccent = globalSettings.messengerAccent,
        appFont = globalSettings.appFont,
        appLanguage = globalSettings.appLanguage,
      ) {
        val effectiveGlassEnabled = globalSettings.liquidGlassEnabled && !globalSettings.liteResourceMode
        CompositionLocalProvider(
          LocalNovaPerf provides effectivePerfConfig,
          LocalNovaGlassBlurDp provides if (globalSettings.uiAnimationsEnabled && effectiveGlassEnabled) globalSettings.glassBlurIntensityDp else 0f,
          LocalNovaGlassNeonColor provides globalSettings.glassNeonColor,
          com.example.ui.components.LocalNovaLiquidGlassEnabled provides effectiveGlassEnabled,
          LocalAvatarCornerStyle provides globalSettings.avatarCornerStyle,
        ) {
          val hasPinLock =
            globalSettings.passcodeEnabled && globalSettings.passcodeHash.isNotBlank()
          val isLockedBoot =
            (hasPinLock || globalSettings.biometricEnabled) && !passcodeUnlockedOnBoot

          LaunchedEffect(isLockedBoot) {
            if (isLockedBoot) {
              E2eeCryptoManager.lockSessionCryptoCaches()
            } else {
              E2eeCryptoManager.unlockSessionCryptoCaches()
            }
          }

          AnimatedContent(
            targetState = isLockedBoot,
            transitionSpec = { NovaMotion.lockTransition(effectivePerfConfig) },
            label = "passcode_lock_transition",
          ) { locked ->
            if (locked) {
              PasscodeLockOverlay(
                hasPinLock = hasPinLock,
                biometricEnabled = globalSettings.biometricEnabled,
                onVerifyPin = { pin ->
                  E2eeCryptoManager.verifyPasscode(pin, globalSettings.passcodeSalt, globalSettings.passcodeHash)
                },
                onUnlocked = {
                  E2eeCryptoManager.unlockSessionCryptoCaches()
                  passcodeUnlockedOnBoot = true
                },
              )
            } else {
              NovaRootContent(
                preferences = preferences,
                authBootstrap = rootBootstrap.auth,
                latestLaunchIntent = latestLaunchIntent,
                onConsumeLaunchIntent = { latestLaunchIntent = null },
                onRequestLock = {
                  E2eeCryptoManager.lockSessionCryptoCaches()
                  passcodeUnlockedOnBoot = false
                },
              )
            }
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    configureAppCheck(this, intent)
    latestLaunchIntent = intent
  }

  override fun onProvideKeyboardShortcuts(
    data: MutableList<KeyboardShortcutGroup>?,
    menu: Menu?,
    deviceId: Int,
  ) {
    super.onProvideKeyboardShortcuts(data, menu, deviceId)
    val items = listOf(
      KeyboardShortcutInfo("Chats", KeyEvent.KEYCODE_1, KeyEvent.META_CTRL_ON),
      KeyboardShortcutInfo("Games", KeyEvent.KEYCODE_2, KeyEvent.META_CTRL_ON),
      KeyboardShortcutInfo("Profile", KeyEvent.KEYCODE_3, KeyEvent.META_CTRL_ON),
      KeyboardShortcutInfo("Settings", KeyEvent.KEYCODE_4, KeyEvent.META_CTRL_ON),
      KeyboardShortcutInfo("Next chat", KeyEvent.KEYCODE_TAB, KeyEvent.META_CTRL_ON),
      KeyboardShortcutInfo("Search chats", KeyEvent.KEYCODE_F, KeyEvent.META_CTRL_ON),
      KeyboardShortcutInfo("Saved Notes", KeyEvent.KEYCODE_N, KeyEvent.META_CTRL_ON),
      KeyboardShortcutInfo("Mute / unmute chat", KeyEvent.KEYCODE_M, KeyEvent.META_CTRL_ON),
      KeyboardShortcutInfo("Pin / unpin chat", KeyEvent.KEYCODE_P, KeyEvent.META_CTRL_ON),
      KeyboardShortcutInfo("Toggle info panel", KeyEvent.KEYCODE_I, KeyEvent.META_CTRL_ON),
      KeyboardShortcutInfo("Keyboard shortcuts", KeyEvent.KEYCODE_SLASH, KeyEvent.META_CTRL_ON),
    )
    data?.add(KeyboardShortcutGroup("Notechat Desktop", items))
  }
}

@Composable
private fun NovaRootContent(
  preferences: NovaPreferences,
  authBootstrap: AuthBootstrapState,
  latestLaunchIntent: Intent?,
  onConsumeLaunchIntent: () -> Unit,
  onRequestLock: () -> Unit,
) {
  val context = LocalContext.current
  val rootScope = rememberCoroutineScope()
  val credentialManager = remember { CredentialManager.create(context) }
  val sessionHost: SessionScopeViewModel = viewModel(key = "nova_session_host")

  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
  var showAuthFeatures by remember { mutableStateOf(false) }
  var justSignedOut by remember { mutableStateOf(false) }
  var isTransitioningSession by remember { mutableStateOf(false) }
  var minSplashFinished by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    delay(700L)
    minSplashFinished = true
  }

  val effectiveUid: String? = when {
    !authBootstrap.loaded || !minSplashFinished || isTransitioningSession -> null
    authBootstrap.pendingGoogleLinkLocalUid != null && currentUser != null -> authBootstrap.pendingGoogleLinkLocalUid
    else -> currentUser?.uid ?: authBootstrap.activeLocalUid
  }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth ->
      currentUser = auth.currentUser
    }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  // Only migrate a local account to Firebase UID when explicitly requested via "Привязать Google"
  LaunchedEffect(currentUser?.uid, authBootstrap.pendingGoogleLinkLocalUid) {
    val fbUser = currentUser
    val pendingLocalUid = authBootstrap.pendingGoogleLinkLocalUid
    if (fbUser != null && !pendingLocalUid.isNullOrBlank()) {
      withContext(NonCancellable) {
        val localProfile = NovaLocalOfflineStore.readExistingProfileIfAny(context.applicationContext, pendingLocalUid)
        val localNotes = NovaLocalOfflineStore.loadMessages(context.applicationContext, pendingLocalUid)
        sessionHost.clearSession()
        preferences.migrateLocalAccountToFirebaseUid(
          localUid = pendingLocalUid,
          firebaseUid = fbUser.uid,
          googleEmail = fbUser.email.orEmpty(),
          fallbackDisplayName = fbUser.displayName.orEmpty(),
        )
        NovaLocalOfflineStore.clearAccountData(context.applicationContext, pendingLocalUid)
        justSignedOut = false
        val appCtx = context.applicationContext
        rootScope.launch(NonCancellable) {
          withTimeoutOrNull(8_000L) {
            val (pubKey, _) = preferences.ensureIdentityKeyPair(fbUser.uid)
            val db = NovaMessengerRepository.createPersistentFirestore(appCtx)
            val repo = NovaMessengerRepository(db, Firebase.auth, appCtx)
            repo.ensureUserBootstrapped(pubKey)
            repo.migrateLocalDataAfterGoogleLink(localProfile, localNotes)
          }
        }
      }
    }
  }

  val performSignOut: (suspend () -> Unit) -> Unit = { beforeAuthClear ->
    if (!isTransitioningSession) {
      rootScope.launch {
        isTransitioningSession = true
        try {
          withContext(NonCancellable) {
            withTimeoutOrNull(1_000L) { beforeAuthClear() }
            sessionHost.clearSession()
            justSignedOut = true
            preferences.endActiveAccountSession()
            if (Firebase.auth.currentUser != null) {
              Firebase.auth.signOut()
            }
            withTimeoutOrNull(800L) {
              runCatching {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
              }
            }
            currentUser = null
          }
        } finally {
          isTransitioningSession = false
        }
      }
    }
  }

  val performSwitchToAccount: (DeviceAccountRecord, suspend () -> Unit) -> Unit = { target, beforeSwitch ->
    if (!isTransitioningSession && target.uid != effectiveUid) {
      rootScope.launch {
        isTransitioningSession = true
        try {
          withContext(NonCancellable) {
            withTimeoutOrNull(1_000L) { beforeSwitch() }
            sessionHost.clearSession()
            if (!target.googleEmailBound || target.uid.startsWith("local_")) {
              if (Firebase.auth.currentUser != null) {
                Firebase.auth.signOut()
                withTimeoutOrNull(800L) {
                  runCatching {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                  }
                }
                currentUser = null
              }
              justSignedOut = false
              preferences.activateLocalAccount(target.uid)
            } else if (Firebase.auth.currentUser?.uid == target.uid) {
              justSignedOut = false
              preferences.clearActiveLocalUid()
              currentUser = Firebase.auth.currentUser
            } else {
              justSignedOut = true
              preferences.markGoogleDirectAuthIntent()
              if (Firebase.auth.currentUser != null) {
                Firebase.auth.signOut()
              }
              withTimeoutOrNull(800L) {
                runCatching {
                  credentialManager.clearCredentialState(ClearCredentialStateRequest())
                }
              }
              currentUser = null
              onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                  justSignedOut = false
                  currentUser = Firebase.auth.currentUser
                },
                onAuthError = {
                  currentUser = Firebase.auth.currentUser
                },
                scope = rootScope,
                onAuthCancelled = {
                  currentUser = Firebase.auth.currentUser
                },
              )
            }
          }
        } finally {
          isTransitioningSession = false
        }
      }
    }
  }

  val performAccountDeleted: () -> Unit = {
    rootScope.launch {
      withContext(NonCancellable) {
        sessionHost.clearSession()
        justSignedOut = true
        preferences.endActiveAccountSession()
        if (Firebase.auth.currentUser != null) {
          Firebase.auth.signOut()
        }
        withTimeoutOrNull(800L) {
          runCatching {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
          }
        }
        currentUser = null
      }
    }
  }

  LaunchedEffect(effectiveUid) {
    if (effectiveUid != null) {
      kotlinx.coroutines.delay(350L)
      sessionHost.pruneExcept(effectiveUid)
    }
  }

  val perf = LocalNovaPerf.current

  Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    if (!authBootstrap.loaded || !minSplashFinished || isTransitioningSession) {
      NovaSplashLoadingScreen(
        statusHint = if (isTransitioningSession) "Переключение аккаунта Notechat…" else null,
      )
    } else {
      AnimatedContent(
        targetState = effectiveUid,
        transitionSpec = { NovaMotion.rootAuthTransition(perf) },
        label = "auth_to_main_transition",
      ) { uid ->
        if (uid == null) {
          AnimatedContent(
            targetState = showAuthFeatures,
            transitionSpec = { NovaMotion.modalVerticalTransition(targetState, perf) },
            label = "auth_features_transition",
          ) { showingFeatures ->
            if (showingFeatures) {
              FeaturesShowcaseScreen(onBack = { showAuthFeatures = false })
            } else {
              AuthScreen(
                preferences = preferences,
                deviceAccounts = authBootstrap.deviceAccounts,
                allowAutoSignIn = !justSignedOut && authBootstrap.deviceAccounts.isEmpty(),
                onAuthSuccess = {
                  justSignedOut = false
                  currentUser = Firebase.auth.currentUser
                },
                onOpenFeatures = { showAuthFeatures = true },
              )
            }
          }
        } else {
          key(uid) {
            val appInstance = context.applicationContext as? Application
            NovaAuthenticatedShell(
              currentUserId = uid,
              sessionOwner = sessionHost.ownerFor(uid, appInstance),
              preferences = preferences,
              latestLaunchIntent = latestLaunchIntent,
              onConsumeLaunchIntent = onConsumeLaunchIntent,
              onRequestLock = onRequestLock,
              onRequestSignOut = performSignOut,
              onRequestSwitchAccount = performSwitchToAccount,
              onAccountDeleted = performAccountDeleted,
              onVerifyAccountPassword = { targetUid, pwd ->
                preferences.verifyPasswordForAccount(targetUid, pwd)
              },
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NovaAuthenticatedShell(
  currentUserId: String,
  sessionOwner: ViewModelStoreOwner,
  preferences: NovaPreferences,
  latestLaunchIntent: Intent?,
  onConsumeLaunchIntent: () -> Unit,
  onRequestLock: () -> Unit,
  onRequestSignOut: (suspend () -> Unit) -> Unit,
  onRequestSwitchAccount: (DeviceAccountRecord, suspend () -> Unit) -> Unit,
  onAccountDeleted: () -> Unit,
  onVerifyAccountPassword: suspend (String, String) -> Boolean,
) {
  val context = LocalContext.current
  val appContext = remember(context) { context.applicationContext }
  val scope = rememberCoroutineScope()
  val credentialManager = remember { CredentialManager.create(context) }

  val viewModel: NovaViewModel = viewModel(
    viewModelStoreOwner = sessionOwner,
    key = currentUserId,
    factory = viewModelFactory {
      initializer {
        val db = NovaMessengerRepository.createPersistentFirestore(appContext)
        val repo = NovaMessengerRepository(db, Firebase.auth, appContext)
        NovaViewModel(
          repository = repo,
          aiRepository = SpeakAiRepository(),
          preferences = preferences,
          currentUserId = currentUserId,
          appContext = appContext,
        )
      }
    },
  )

  val myProfile by viewModel.myProfile.collectAsStateWithLifecycle()
  val directoryState by viewModel.directoryUsers.collectAsStateWithLifecycle()
  val chatsState by viewModel.chats.collectAsStateWithLifecycle()
  val chatPrefs by viewModel.chatPrefs.collectAsStateWithLifecycle()
  val chatDrafts by viewModel.chatDrafts.collectAsStateWithLifecycle()
  val selectedChat by viewModel.selectedChat.collectAsStateWithLifecycle()
  val selectedChatSelfDestructSec by viewModel.selectedChatSelfDestructSec.collectAsStateWithLifecycle()
  val cloudBackupState by viewModel.cloudBackupState.collectAsStateWithLifecycle()
  val aiChatRoom by viewModel.aiChatRoom.collectAsStateWithLifecycle()
  val chatFilterTab by viewModel.chatFilterTab.collectAsStateWithLifecycle()
  val highlightedMessageId by viewModel.highlightedMessageId.collectAsStateWithLifecycle()
  val highlightedSearchQuery by viewModel.highlightedSearchQuery.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val globalSearchResults by viewModel.globalSearchResults.collectAsStateWithLifecycle()
  val messagesState by viewModel.messages.collectAsStateWithLifecycle()
  val aiMessagesState by viewModel.aiMessages.collectAsStateWithLifecycle()
  val commentsState by viewModel.comments.collectAsStateWithLifecycle()
  val activeCommentMessage by viewModel.activeCommentMessage.collectAsStateWithLifecycle()
  val aiStreamState by viewModel.aiStreamState.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val chatWallpaperImages by viewModel.chatWallpaperImages.collectAsStateWithLifecycle()
  val perfConfig by viewModel.perfConfig.collectAsStateWithLifecycle()
  val lastOptimizationReport by viewModel.lastOptimizationReport.collectAsStateWithLifecycle()
  val activeStatusesState by viewModel.activeStatuses.collectAsStateWithLifecycle()
  val visibleStatuses by viewModel.visibleStatuses.collectAsStateWithLifecycle()
  val musicPlayerState by viewModel.musicPlayerState.collectAsStateWithLifecycle()
  val importedMusicTracks by viewModel.importedMusicTracks.collectAsStateWithLifecycle()
  val chatAudioTracks by viewModel.chatAudioTracks.collectAsStateWithLifecycle()
  val musicPlaylists by viewModel.musicPlaylists.collectAsStateWithLifecycle()
  val favoriteMusicTrackIds by viewModel.favoriteMusicTrackIds.collectAsStateWithLifecycle()
  val activeCallSession by viewModel.activeCallSession.collectAsStateWithLifecycle()
  val callElapsedSec by viewModel.callElapsedSec.collectAsStateWithLifecycle()
  val isCallSpeakerOn by viewModel.isCallSpeakerOn.collectAsStateWithLifecycle()
  val isCallMinimized by viewModel.isCallMinimized.collectAsStateWithLifecycle()
  val callAudioRoute by viewModel.callAudioRoute.collectAsStateWithLifecycle()
  val availableCallAudioRoutes by viewModel.availableCallAudioRoutes.collectAsStateWithLifecycle()
  val callConnectionStatus by viewModel.callConnectionStatus.collectAsStateWithLifecycle()
  val consoleDiagnosticLog by viewModel.consoleDiagnosticLog.collectAsStateWithLifecycle()
  val consoleTerminalHistory by viewModel.consoleTerminalHistory.collectAsStateWithLifecycle()
  val isNetworkAvailable by viewModel.isNetworkAvailable.collectAsStateWithLifecycle()
  val isUploadingAvatar by viewModel.isUploadingAvatar.collectAsStateWithLifecycle()
  val isSendingVoice by viewModel.isSendingVoice.collectAsStateWithLifecycle()
  val isSendingMedia by viewModel.isSendingMedia.collectAsStateWithLifecycle()
  val isDeletingAccount by viewModel.isDeletingAccount.collectAsStateWithLifecycle()
  val voiceRecordingState by viewModel.voiceRecordingState.collectAsStateWithLifecycle()
  val voicePlaybackState by viewModel.voicePlaybackState.collectAsStateWithLifecycle()
  val effectiveAppMode by viewModel.effectiveAppMode.collectAsStateWithLifecycle()
  val isPasswordVerified by viewModel.isPasswordVerified.collectAsStateWithLifecycle()
  val blockedUsers by viewModel.blockedUsers.collectAsStateWithLifecycle()
  val blockedUserIds by viewModel.blockedUserIds.collectAsStateWithLifecycle()
  val myReports by viewModel.myReports.collectAsStateWithLifecycle()
  val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
  val remoteStickers by viewModel.remoteStickers.collectAsStateWithLifecycle()
  val isLoadingStickers by viewModel.isLoadingStickers.collectAsStateWithLifecycle()
  val voiceTranscripts by viewModel.voiceTranscripts.collectAsStateWithLifecycle()
  val voiceTranscriptEntries by viewModel.voiceTranscriptEntries.collectAsStateWithLifecycle()
  val transcribingVoiceIds by viewModel.transcribingVoiceIds.collectAsStateWithLifecycle()
  val translatedMessages by viewModel.translatedMessages.collectAsStateWithLifecycle()
  val translatingMessageIds by viewModel.translatingMessageIds.collectAsStateWithLifecycle()
  val deviceAccounts by viewModel.deviceAccounts.collectAsStateWithLifecycle()
  val resolvedPeerMap by viewModel.resolvedPeerMap.collectAsStateWithLifecycle()
  val typingIndicatorLabel by viewModel.typingIndicatorLabel.collectAsStateWithLifecycle()
  val pinnedChatIds by viewModel.pinnedChatIds.collectAsStateWithLifecycle()
  val installedStickerPackIds by viewModel.installedStickerPackIds.collectAsStateWithLifecycle()
  val customStickerPacks by viewModel.customStickerPacks.collectAsStateWithLifecycle()
  val favoriteCustomStickers by viewModel.favoriteCustomStickers.collectAsStateWithLifecycle()
  val stickerCloudSyncState by viewModel.stickerCloudSyncState.collectAsStateWithLifecycle()
  val publicStickerPacksState by viewModel.publicStickerPacksState.collectAsStateWithLifecycle()
  val isPublishingMarketPack by viewModel.isPublishingMarketPack.collectAsStateWithLifecycle()
  val directAliases by viewModel.directAliases.collectAsStateWithLifecycle()
  val peerNotes by viewModel.peerNotes.collectAsStateWithLifecycle()
  val directContactUids by viewModel.directContactUids.collectAsStateWithLifecycle()
  val chatFolders by viewModel.chatFolders.collectAsStateWithLifecycle()
  val selectedFolderId by viewModel.selectedFolderId.collectAsStateWithLifecycle()
  val lockedChatIds by viewModel.lockedChatIds.collectAsStateWithLifecycle()
  val sessionUnlockedChatIds by viewModel.sessionUnlockedChatIds.collectAsStateWithLifecycle()
  val scheduledMessages by viewModel.scheduledMessages.collectAsStateWithLifecycle()
  val storageStickerPacksState by viewModel.storageStickerPacks.collectAsStateWithLifecycle()
  val installedStoragePackIds by viewModel.installedStoragePackIds.collectAsStateWithLifecycle()
  val availableAppUpdate by viewModel.availableAppUpdate.collectAsStateWithLifecycle()
  val isCheckingForUpdates by viewModel.isCheckingForUpdates.collectAsStateWithLifecycle()
  val lastUpdateCheckError by viewModel.lastUpdateCheckError.collectAsStateWithLifecycle()
  val updateBannerDismissedVersion by viewModel.updateBannerDismissedVersion.collectAsStateWithLifecycle()
  val updateDownloadState by viewModel.updateDownloadState.collectAsStateWithLifecycle()
  val searchFilterCategory by viewModel.searchFilterCategory.collectAsStateWithLifecycle()
  val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
  val recentGifIds by viewModel.recentGifIds.collectAsStateWithLifecycle()
  val profileInterests by viewModel.profileInterests.collectAsStateWithLifecycle()
  val miniGameBestScores by viewModel.miniGameBestScores.collectAsStateWithLifecycle()
  val activeGroupCallsByChatId by viewModel.activeGroupCallsByChatId.collectAsStateWithLifecycle()
  val chatAlertProfiles by viewModel.chatAlertProfiles.collectAsStateWithLifecycle()
  val callPeerStates by viewModel.callPeerStates.collectAsStateWithLifecycle()
  val analyticsMessagesByChat by viewModel.analyticsMessagesByChat.collectAsStateWithLifecycle()
  val chatSelfDestructTimers by viewModel.chatSelfDestructTimers.collectAsStateWithLifecycle()
  val chatGamesById by viewModel.chatGamesById.collectAsStateWithLifecycle()
  val publicVideos by viewModel.publicVideos.collectAsStateWithLifecycle()
  val publicVideoChannels by viewModel.publicVideoChannels.collectAsStateWithLifecycle()
  val userOwnedChatChannels by viewModel.userOwnedChatChannels.collectAsStateWithLifecycle()
  val isPublishingPublicVideo by viewModel.isPublishingPublicVideo.collectAsStateWithLifecycle()
  var postUpdateSplashBanner by remember(currentUserId) { mutableStateOf<String?>(null) }
  val activeSecretTimersCount = remember(chatSelfDestructTimers) {
    chatSelfDestructTimers.values.count { it > 0 }
  }
  val customAlertProfilesCount = remember(chatAlertProfiles) {
    chatAlertProfiles.values.count { it.isCustomized }
  }
  val visibleAppUpdate = remember(availableAppUpdate, updateBannerDismissedVersion) {
    availableAppUpdate?.takeIf { it.versionCode != updateBannerDismissedVersion }
  }
  val storageStickerPacksList = (storageStickerPacksState as? UiState.Success)?.data.orEmpty()
  val storagePacksError = (storageStickerPacksState as? UiState.Error)?.message
  val viewerSharesLastSeen = settings.lastSeenVisibility != PrivacyAudience.NOBODY
  val chatsList = (chatsState as? UiState.Success)?.data.orEmpty()
  val miniGamesTotalScore = remember(miniGameBestScores) { miniGameBestScores.values.sum() }

  val directoryList = (directoryState as? UiState.Success)?.data.orEmpty()
  val directoryMap = remember(resolvedPeerMap, directoryList) {
    directoryList.associateBy { it.userId } + resolvedPeerMap
  }
  val peerDisplayNamesMap = remember(directoryMap) {
    directoryMap.mapValues { it.value.displayName }
  }
  val activeStatuses = visibleStatuses.ifEmpty {
    (activeStatusesState as? UiState.Success)?.data.orEmpty()
  }

  val myDeviceRecord = remember(deviceAccounts, currentUserId) {
    deviceAccounts.firstOrNull { it.uid == currentUserId }
  }
  val currentGoogleEmail = remember(currentUserId, myDeviceRecord) {
    if (currentUserId.startsWith("local_")) {
      myDeviceRecord?.googleEmail.orEmpty()
    } else {
      Firebase.auth.currentUser?.email.orEmpty().ifBlank { myDeviceRecord?.googleEmail.orEmpty() }
    }
  }
  val isGoogleEmailBound = myDeviceRecord?.googleEmailBound == true

  val prepareGoogleLink: suspend () -> Unit = {
    if (currentUserId.startsWith("local_")) {
      preferences.setPendingGoogleLinkLocalUid(currentUserId)
      withContext(NonCancellable) {
        if (Firebase.auth.currentUser != null) {
          Firebase.auth.signOut()
          withTimeoutOrNull(800L) {
            runCatching {
              credentialManager.clearCredentialState(ClearCredentialStateRequest())
            }
          }
        }
      }
    }
  }
  val cancelGoogleLink: suspend () -> Unit = {
    if (currentUserId.startsWith("local_")) {
      preferences.setPendingGoogleLinkLocalUid(null)
    }
  }

  val uiStrings = LocalNovaStrings.current
  var currentTab by remember(currentUserId) { mutableStateOf(NovaTab.CHATS) }
  LaunchedEffect(settings.showGamesTab) {
    if (!settings.showGamesTab && currentTab == NovaTab.GAMES) {
      currentTab = NovaTab.CHATS
    }
  }
  var isNavOrbExpanded by remember(currentUserId) { mutableStateOf(false) }
  var hasPickedTabFromOrb by remember(currentUserId) { mutableStateOf(false) }
  val navHaptic = LocalHapticFeedback.current
  val buildNavOrbDestinations: (List<NovaTab>) -> List<NavOrbDestination<NovaTab>> = remember(uiStrings) {
    { tabs ->
      tabs.map { tab ->
        val (selectedIcon, unselectedIcon, accent, tabLabel) = when (tab) {
          NovaTab.CHATS -> listOf(Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, androidx.compose.ui.graphics.Color(0xFF0EA5E9), uiStrings.tabChats)
          NovaTab.GAMES -> listOf(Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports, androidx.compose.ui.graphics.Color(0xFFF59E0B), uiStrings.tabGames)
          NovaTab.PROFILE -> listOf(Icons.Filled.AccountCircle, Icons.Outlined.AccountCircle, androidx.compose.ui.graphics.Color(0xFF10B981), uiStrings.tabProfile)
          NovaTab.SETTINGS -> listOf(Icons.Filled.Settings, Icons.Outlined.Settings, androidx.compose.ui.graphics.Color(0xFF64748B), uiStrings.tabSettings)
          NovaTab.CONSOLE -> listOf(Icons.Filled.Terminal, Icons.Outlined.Terminal, com.example.ui.theme.NovaCyan, uiStrings.tabConsole)
        }
        NavOrbDestination(
          key = tab,
          label = tabLabel as String,
          selectedIcon = selectedIcon as androidx.compose.ui.graphics.vector.ImageVector,
          unselectedIcon = unselectedIcon as androidx.compose.ui.graphics.vector.ImageVector,
          accentColor = accent as androidx.compose.ui.graphics.Color,
          testTag = "bottom_tab_${tab.name}",
        )
      }
    }
  }
  val consoleKeyFingerprint = remember(settings.ecPublicKey) {
    if (settings.ecPublicKey.isNotBlank()) {
      E2eeCryptoManager.computeKeyFingerprint(settings.ecPublicKey.take(32))
    } else {
      "Инициализация..."
    }
  }
  var showFeaturesScreen by remember(currentUserId) { mutableStateOf(false) }
  var showZavqonAiTestDialog by remember(currentUserId) { mutableStateOf(false) }
  var showVoiceCallTestPicker by remember(currentUserId) { mutableStateOf(false) }
  var showVideoNoteTestRecorder by remember(currentUserId) { mutableStateOf(false) }
  var showNotificationCalibrationSheet by remember(currentUserId) { mutableStateOf(false) }
  var showVoiceRoomInviteSheetForCall by remember(currentUserId) { mutableStateOf<com.example.data.model.NovaCallSession?>(null) }
  var inspectedUser by remember(currentUserId) { mutableStateOf<DirectoryProfile?>(null) }
  var viewingStoryGroup by remember(currentUserId) {
    mutableStateOf<Pair<List<UserStatusStory>, UserStatusStory>?>(null)
  }
  var showAddStatusSheet by remember(currentUserId) { mutableStateOf(false) }
  var showMusicPlayerSheet by remember(currentUserId) { mutableStateOf(false) }
  var showPasswordVerifyDialog by remember(currentUserId) { mutableStateOf(false) }
  var showRecentLoginDialog by remember(currentUserId) { mutableStateOf(false) }
  var showStickerManager by remember(currentUserId) { mutableStateOf(false) }
  var showQrContactSheet by remember(currentUserId) { mutableStateOf(false) }
  var qrSheetInitialScanTab by remember(currentUserId) { mutableStateOf(false) }
  var qrInitialRawPayload by remember(currentUserId) { mutableStateOf<String?>(null) }
  var updateDetailsDialogInfo by remember(currentUserId) { mutableStateOf<AppUpdateInfo?>(null) }
  var showDesktopShortcutsDialog by remember(currentUserId) { mutableStateOf(false) }
  var desktopSidebarUserExpanded by remember(currentUserId) { mutableStateOf<Boolean?>(null) }
  var isDesktopInspectorVisible by remember(currentUserId) { mutableStateOf(true) }
  var desktopListPaneWidthDp by remember(currentUserId) { mutableStateOf(336f) }
  val snackbarHostState = remember(currentUserId) { SnackbarHostState() }

  val pickMusicFilesLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenMultipleDocuments(),
  ) { uris ->
    if (uris.isNotEmpty()) {
      viewModel.importMusicUris(uris)
    }
  }

  // Lifecycle presence tracking ("В сети" vs "Был недавно") & auto-lock timeout enforcement
  val lifecycleOwner = LocalLifecycleOwner.current
  var lastBackgroundedAtMs by remember(currentUserId) { mutableStateOf<Long?>(null) }
  DisposableEffect(lifecycleOwner, currentUserId, settings.passcodeEnabled, settings.passcodeHash, settings.biometricEnabled, settings.lockTimeoutSeconds) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_START -> {
          viewModel.setOnlinePresence(true)
          val bgAt = lastBackgroundedAtMs
          lastBackgroundedAtMs = null
          val hasLock = (settings.passcodeEnabled && settings.passcodeHash.isNotBlank()) || settings.biometricEnabled
          if (bgAt != null && hasLock) {
            val elapsedMs = System.currentTimeMillis() - bgAt
            if (elapsedMs >= settings.lockTimeoutSeconds * 1000L) {
              onRequestLock()
            }
          }
        }
        Lifecycle.Event.ON_STOP -> {
          lastBackgroundedAtMs = System.currentTimeMillis()
          viewModel.setOnlinePresence(false)
          viewModel.clearBiometricChatSessionUnlocks()
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val openRoomWithBiometricGate: (ChatRoom, () -> Unit) -> Unit = { targetRoom, onUnlocked ->
    val needsUnlock = targetRoom.id in lockedChatIds && targetRoom.id !in sessionUnlockedChatIds
    if (!needsUnlock) {
      onUnlocked()
    } else {
      NovaBiometricManager.authenticate(
        context = context,
        title = "Доступ к чату «${targetRoom.title.ifBlank { "Чат" }}»",
        subtitle = "Подтвердите отпечаток пальца или лицо для открытия переписки",
        negativeButtonText = "Отмена",
        allowDeviceCredentialFallback = true,
        onSuccess = {
          viewModel.markChatBiometricUnlocked(targetRoom.id)
          onUnlocked()
        },
        onError = { _, _ -> },
      )
    }
  }

  val toggleChatBiometricLockWithAuth: (ChatRoom, Boolean) -> Unit = { targetRoom, wantLock ->
    NovaBiometricManager.authenticate(
      context = context,
      title = if (wantLock) "Защитить чат биометрией" else "Снять защиту чата",
      subtitle = if (wantLock) {
        "Подтвердите личность для блокировки «${targetRoom.title.ifBlank { "Чат" }}»"
      } else {
        "Подтвердите личность для снятия защиты с «${targetRoom.title.ifBlank { "Чат" }}»"
      },
      negativeButtonText = "Отмена",
      allowDeviceCredentialFallback = true,
      onSuccess = {
        viewModel.setChatBiometricLocked(targetRoom.id, wantLock)
      },
      onError = { _, _ -> },
    )
  }

  val performSignOut: () -> Unit = {
    onRequestSignOut { viewModel.markOfflineBeforeSignOut() }
  }
  val performSwitchAccount: (DeviceAccountRecord) -> Unit = { target ->
    onRequestSwitchAccount(target) { viewModel.markOfflineBeforeSignOut() }
  }

  val handleDeleteAccount: () -> Unit = {
    viewModel.deleteMyAccount(
      onDeleted = onAccountDeleted,
      onRecentLoginRequired = {
        showRecentLoginDialog = true
      },
    )
  }

  // Request POST_NOTIFICATIONS on Android 13+ once authenticated
  val notificationPermLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { }
  LaunchedEffect(currentUserId) {
    viewModel.refreshSessionOnEnter()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      !NovaNotifications.hasNotificationPermission(context)
    ) {
      runCatching {
        notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
  }

  LaunchedEffect(currentUserId, latestLaunchIntent) {
    val intent = latestLaunchIntent
    val justUpdated = NotechatUpdateManager.consumeJustUpdatedRestart(appContext, intent)
    if (justUpdated != null) {
      val (_, versionName) = justUpdated
      postUpdateSplashBanner = "Обновляем функции и чаты до v$versionName…"
      viewModel.onPostUpdateRestartSync(versionName)
      delay(950L)
      postUpdateSplashBanner = null
    }
    if (intent != null) {
      val openPlayer = intent.getBooleanExtra(NovaNotifications.EXTRA_OPEN_PLAYER, false)
      val openChatId = intent.getStringExtra(NovaNotifications.EXTRA_CHAT_ID).orEmpty()
      val openUpdates = intent.getBooleanExtra(NovaNotifications.EXTRA_OPEN_UPDATES, false)
      val dataStr = intent.dataString.orEmpty()
      when {
        openPlayer -> {
          showMusicPlayerSheet = true
        }
        openChatId.isNotBlank() -> {
          currentTab = NovaTab.CHATS
          viewModel.openChatById(openChatId)
        }
        openUpdates -> {
          val updateInfo = availableAppUpdate ?: NotechatUpdateManager.loadCachedUpdate(appContext)
          if (updateInfo != null) {
            updateDetailsDialogInfo = updateInfo
          } else {
            currentTab = NovaTab.CONSOLE
            viewModel.checkForUpdates(manual = false)
          }
        }
        NovaQrContactCodec.parse(dataStr) != null -> {
          qrSheetInitialScanTab = true
          qrInitialRawPayload = dataStr
          showQrContactSheet = true
        }
        dataStr.contains("://join/") || dataStr.contains("notechat.me/") || dataStr.contains("nova.me/") -> {
          currentTab = NovaTab.CHATS
          viewModel.joinChatByLinkOrUsername(dataStr) {}
        }
      }
      onConsumeLaunchIntent()
    }
  }

  LaunchedEffect(statusBanner) {
    val msg = statusBanner
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearBanner()
    }
  }

  val systemDark = isSystemInDarkTheme()
  val isDarkTheme = when (settings.themeMode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> systemDark
  }
  val toggleDarkTheme: () -> Unit = {
    viewModel.setThemeMode(if (isDarkTheme) ThemeMode.LIGHT else ThemeMode.DARK)
  }

  val isDndActive = settings.dndEnabled || com.example.data.remote.NovaNotifications.isDndOrQuietHoursActive(appContext)

  val renderTabScreen: @Composable (NovaTab, Boolean) -> Unit = { tab, useSplitPane ->
    when (tab) {
      NovaTab.CHATS -> {
        NovaChatsWorkspace(
          useSplitPane = useSplitPane,
          currentUserId = currentUserId,
          viewModel = viewModel,
          myProfile = myProfile,
          directoryState = directoryState,
          chatsState = chatsState,
          directoryMap = directoryMap,
          chatPrefs = chatPrefs,
          chatDrafts = chatDrafts,
          selectedChat = selectedChat,
          selectedChatSelfDestructSec = selectedChatSelfDestructSec,
          chatFilterTab = chatFilterTab,
          searchQuery = searchQuery,
          globalSearchResults = globalSearchResults,
          effectiveAppMode = effectiveAppMode,
          isPasswordVerified = isPasswordVerified,
          blockedUserIds = blockedUserIds,
          activeStatuses = activeStatuses,
          isNetworkAvailable = isNetworkAvailable,
          messagesState = messagesState,
          commentsState = commentsState,
          activeCommentMessage = activeCommentMessage,
          aiStreamState = aiStreamState,
          voiceRecordingState = voiceRecordingState,
          voicePlaybackState = voicePlaybackState,
          isSendingVoice = isSendingVoice,
          isSendingMedia = isSendingMedia,
          voiceTranscripts = voiceTranscripts,
          voiceTranscriptEntries = voiceTranscriptEntries,
          transcribingVoiceIds = transcribingVoiceIds,
          translatedMessages = translatedMessages,
          translatingMessageIds = translatingMessageIds,
          remoteStickers = remoteStickers,
          isLoadingStickers = isLoadingStickers,
          highlightedMessageId = highlightedMessageId,
          highlightedSearchQuery = highlightedSearchQuery,
          typingIndicatorLabel = typingIndicatorLabel,
          settings = settings,
          chatWallpaperImages = chatWallpaperImages,
          pinnedChatIds = pinnedChatIds,
          directContactUids = directContactUids,
          viewerSharesLastSeen = viewerSharesLastSeen,
          installedStickerPackIds = installedStickerPackIds,
          customStickerPacks = customStickerPacks,
          favoriteCustomStickers = favoriteCustomStickers,
          storageStickerPacksList = storageStickerPacksList,
          installedStoragePackIds = installedStoragePackIds,
          storagePacksError = storagePacksError,
          chatFolders = chatFolders,
          selectedFolderId = selectedFolderId,
          lockedChatIds = lockedChatIds,
          sessionUnlockedChatIds = sessionUnlockedChatIds,
          scheduledMessages = scheduledMessages,
          visibleAppUpdate = visibleAppUpdate,
          directAliases = directAliases,
          peerNotes = peerNotes,
          myPublicKey = myProfile?.publicKey.orEmpty(),
          musicPlayerState = musicPlayerState,
          activeGroupCallsByChatId = activeGroupCallsByChatId,
          onInviteToGroupCall = { call -> showVoiceRoomInviteSheetForCall = call },
          recentGifIds = recentGifIds,
          searchFilterCategory = searchFilterCategory,
          recentSearches = recentSearches,
          chatsList = chatsList,
          isDndActive = isDndActive,
          chatGamesById = chatGamesById,
          miniGameBestScores = miniGameBestScores,
          onOpenNotificationCalibration = { showNotificationCalibrationSheet = true },
          onOpenWithBiometricGate = openRoomWithBiometricGate,
          onToggleChatBiometricLockWithAuth = toggleChatBiometricLockWithAuth,
          onSwitchToPlayer = if (settings.showMusicPlayerFeature) ({ showMusicPlayerSheet = true }) else null,
          onSwitchToProfile = { currentTab = NovaTab.PROFILE },
          onSwitchToConsole = { currentTab = NovaTab.CONSOLE },
          onOpenFeatures = { showFeaturesScreen = true },
          onInspectUser = { inspectedUser = it },
          onOpenAddStatus = { showAddStatusSheet = true },
          onOpenStoryGroup = { groupStories, selectedStory ->
            viewingStoryGroup = groupStories to selectedStory
          },
          onOpenQrSheet = { scanFirst ->
            qrSheetInitialScanTab = scanFirst
            qrInitialRawPayload = null
            showQrContactSheet = true
          },
          onOpenUpdateDetails = { updateDetailsDialogInfo = it },
          onOpenStickerManager = { showStickerManager = true },
          onExpandActiveCall = { viewModel.expandCall() },
          desktopListPaneWidthDp = desktopListPaneWidthDp,
          onResizeDesktopListPane = { next -> desktopListPaneWidthDp = next.coerceIn(256f, 440f) },
          isDesktopInspectorVisible = isDesktopInspectorVisible,
          onSetDesktopInspectorVisible = { isDesktopInspectorVisible = it },
          onOpenDesktopShortcuts = { showDesktopShortcutsDialog = true },
          modifier = Modifier.fillMaxSize(),
        )
      }
      NovaTab.GAMES -> {
        MiniGamesScreen(
          persistedBestScores = miniGameBestScores,
          onPersistBestScore = viewModel::recordMiniGameScore,
          modifier = Modifier.fillMaxSize(),
        )
      }
      NovaTab.PROFILE -> {
        ProfileAndIdScreen(
          profile = myProfile,
          isUploadingAvatar = isUploadingAvatar,
          onSelectStatus = viewModel::updateStatus,
          onSaveProfile = viewModel::updateProfile,
          onSaveCustomStatus = viewModel::updateCustomStatus,
          onOpenAddStatusStory = { showAddStatusSheet = true },
          onSelectPreset = viewModel::selectAvatarPreset,
          onUploadAvatarUri = viewModel::uploadAvatar,
          onSaveExtendedProfile = viewModel::updateExtendedProfile,
          onSelectBannerPreset = viewModel::updateBannerPreset,
          onToggleDiscoverable = viewModel::updateDiscoverable,
          onClearAvatarPhoto = viewModel::clearAvatarPhoto,
          deviceAccounts = deviceAccounts,
          currentUserId = currentUserId,
          currentGoogleEmail = currentGoogleEmail,
          isGoogleEmailBound = isGoogleEmailBound,
          onBindGoogleEmail = viewModel::bindGoogleEmail,
          onPrepareGoogleLink = prepareGoogleLink,
          onCancelGoogleLink = cancelGoogleLink,
          onSaveLocalCredentials = viewModel::saveLocalIdCredentials,
          onSwitchToAccount = performSwitchAccount,
          onVerifyAccountPassword = onVerifyAccountPassword,
          onAddOrSwitchAccount = performSignOut,
          onRemoveDeviceAccount = viewModel::removeDeviceAccount,
          isDeletingAccount = isDeletingAccount,
          onDeleteAccount = handleDeleteAccount,
          animatedAvatarsEnabled = settings.animatedAvatarsEnabled && settings.uiAnimationsEnabled,
          onSelectAvatarAnimation = viewModel::updateAvatarAnimation,
          onSaveProfileExtras = viewModel::updateProfileExtras,
          lastSeenVisibility = settings.lastSeenVisibility,
          groupInvitePolicy = settings.groupInvitePolicy,
          onSetLastSeenVisibility = viewModel::setLastSeenVisibility,
          onSetGroupInvitePolicy = viewModel::setGroupInvitePolicy,
          onEnableEveryonePermissions = viewModel::enablePermissionForEveryone,
          onSaveFullExtendedProfile = viewModel::saveFullExtendedProfile,
          onOpenMyQr = {
            qrSheetInitialScanTab = false
            qrInitialRawPayload = null
            showQrContactSheet = true
          },
          onOpenQrScanner = {
            qrSheetInitialScanTab = true
            qrInitialRawPayload = null
            showQrContactSheet = true
          },
          profileInterests = profileInterests,
          onUpdateProfileInterests = viewModel::setProfileInterests,
          chatsCount = chatsList.size,
          miniGamesTotalScore = miniGamesTotalScore,
          shareListeningStatus = settings.shareListeningStatus,
          isMusicPlaying = musicPlayerState.isPlaying,
          showMusicFeature = settings.showMusicPlayerFeature,
          onToggleShareListening = viewModel::setShareListeningStatus,
          onOpenMusicPlayer = { showMusicPlayerSheet = true },
          modifier = Modifier.fillMaxSize(),
        )
      }
      NovaTab.SETTINGS -> {
        SettingsScreen(
          settings = settings,
          perfConfig = perfConfig,
          effectiveAppMode = effectiveAppMode,
          isPasswordVerified = isPasswordVerified,
          onSwitchAppMode = { mode ->
            if (mode == AppMode.EMPLOYEE_CONSOLE) {
              currentTab = NovaTab.CONSOLE
            } else {
              viewModel.switchAppMode(mode) {}
            }
          },
          onOpenPasswordVerification = { showPasswordVerifyDialog = true },
          onResetPasswordVerification = viewModel::resetPasswordVerification,
          onSetThemeMode = viewModel::setThemeMode,
          onSetPerfMode = viewModel::setPerfMode,
          onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
          onSetMessageSoundsEnabled = viewModel::setMessageSoundsEnabled,
          onTestMessageSound = viewModel::playTestMessageSound,
          onSetCompactMessages = viewModel::setCompactMessages,
          onSetPasscode = viewModel::setPasscode,
          onDisablePasscode = viewModel::disablePasscode,
          onSetBiometricEnabled = viewModel::setBiometricEnabled,
          onLockNow = {
            viewModel.lockAppNow()
            onRequestLock()
          },
          onRotateE2eeKeys = viewModel::rotateE2eeKeys,
          onOpenFeatures = { showFeaturesScreen = true },
          onSignOut = performSignOut,
          isDeletingAccount = isDeletingAccount,
          onDeleteAccount = handleDeleteAccount,
          currentUserId = currentUserId,
          currentGoogleEmail = currentGoogleEmail,
          isGoogleEmailBound = isGoogleEmailBound,
          onBindGoogleEmail = viewModel::bindGoogleEmail,
          onPrepareGoogleLink = prepareGoogleLink,
          onCancelGoogleLink = cancelGoogleLink,
          onSetEncryptMessagesEnabled = viewModel::setEncryptMessagesEnabled,
          onSetLockTimeoutSeconds = viewModel::setLockTimeoutSeconds,
          onSetVibrateEnabled = viewModel::setVibrateEnabled,
          onSetHideNotificationPreview = viewModel::setHideNotificationPreview,
          onSetMessageFontScale = viewModel::setMessageFontScale,
          onSetSendByEnter = viewModel::setSendByEnter,
          onSetReadReceiptsEnabled = viewModel::setReadReceiptsEnabled,
          onSetTypingIndicatorsEnabled = viewModel::setTypingIndicatorsEnabled,
          onSetAllowIncomingCalls = viewModel::setAllowIncomingCalls,
          onSetAutoCacheMedia = viewModel::setAutoCacheMedia,
          onClearCache = viewModel::clearAppCache,
          onSetLastSeenVisibility = viewModel::setLastSeenVisibility,
          onSetGroupInvitePolicy = viewModel::setGroupInvitePolicy,
          onOpenStickerManager = { showStickerManager = true },
          onSetQuickReactionEmoji = viewModel::setQuickReactionEmoji,
          onSetDefaultWallpaperTheme = viewModel::setDefaultWallpaperTheme,
          onSetDefaultWallpaperRaw = viewModel::setDefaultWallpaperRaw,
          onPickDefaultWallpaperImage = viewModel::setDefaultWallpaperImageFromUri,
          onClearDefaultWallpaperImage = viewModel::clearDefaultWallpaperImage,
          onSetDefaultWallpaperDimPercent = viewModel::setDefaultWallpaperDimPercent,
          onSetDefaultBubbleTransparency = viewModel::setDefaultBubbleTransparency,
          onSetMessengerAccent = viewModel::setMessengerAccent,
          onSetAppFont = viewModel::setAppFont,
          onSetAvatarCornerStyle = viewModel::setAvatarCornerStyle,
          onSetDefaultWallpaperPattern = viewModel::setDefaultWallpaperPattern,
          onSetDefaultBubbleAccent = viewModel::setDefaultBubbleAccent,
          onSetDefaultBubbleShape = viewModel::setDefaultBubbleShape,
          onSetDefaultDirectSelfDestructSec = viewModel::setDefaultDirectSelfDestructSec,
          onResetAppearanceDefaults = viewModel::resetAppearanceDefaults,
          onSetUiAnimationsEnabled = viewModel::setUiAnimationsEnabled,
          onSetAnimatedAvatarsEnabled = viewModel::setAnimatedAvatarsEnabled,
          onSetAutoPlayGifs = viewModel::setAutoPlayGifs,
          onSetHapticFeedbackEnabled = viewModel::setHapticFeedbackEnabled,
          onSetShowTimestampsSeconds = viewModel::setShowTimestampsSeconds,
          onSetLinkPreviewsEnabled = viewModel::setLinkPreviewsEnabled,
          onEnableEveryonePermissions = viewModel::enablePermissionForEveryone,
          availableAppUpdate = availableAppUpdate,
          isCheckingForUpdates = isCheckingForUpdates,
          lastUpdateCheckError = lastUpdateCheckError,
          updateDownloadState = updateDownloadState,
          onSetUpdateNotificationsEnabled = viewModel::setUpdateNotificationsEnabled,
          onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
          onStartUpdateDownload = viewModel::startUpdateDownload,
          onCancelUpdateDownload = viewModel::cancelUpdateDownload,
          onOpenDownloadedUpdate = viewModel::openOrShareDownloadedUpdate,
          onApplyUpdateAndRestart = { info ->
            viewModel.applyUpdateAndRestart(context, info)
          },
          onTriggerExternalTestNotification = { viewModel.triggerExternalTestNotification(silent = false) },
          cloudBackupState = cloudBackupState,
          onCreateCloudBackup = viewModel::createCloudBackup,
          onRestoreCloudBackup = viewModel::restoreCloudBackup,
          onDeleteCloudBackup = viewModel::deleteCloudBackup,
          onRefreshCloudBackupMetadata = viewModel::refreshCloudBackupMetadata,
          onClearSearchHistory = viewModel::clearRecentSearches,
          onSmartClearCache = viewModel::smartClearAppCache,
          onSetDefaultBubbleCornerRadiusDp = viewModel::setDefaultBubbleCornerRadiusDp,
          onSetDefaultBubbleTailStyle = viewModel::setDefaultBubbleTailStyle,
          onSetDefaultBubbleGradientAngleDeg = viewModel::setDefaultBubbleGradientAngleDeg,
          lastOptimizationReport = lastOptimizationReport,
          onRunDeepOptimization = viewModel::runDeepOptimization,
          onSetSecretChatScreenProtection = viewModel::setSecretChatScreenProtection,
          chatsList = chatsList,
          chatAlertProfiles = chatAlertProfiles,
          onSetChatAlertProfile = viewModel::setChatAlertProfile,
          onResetChatAlertProfile = viewModel::resetChatAlertProfile,
          onPreviewChatAlertProfile = viewModel::previewChatAlertProfile,
          onSetDndEnabled = viewModel::setDndEnabled,
          onSetQuietHoursEnabled = viewModel::setQuietHoursEnabled,
          onOpenNotificationCalibration = { showNotificationCalibrationSheet = true },
          analyticsMessagesByChat = analyticsMessagesByChat,
          peerDisplayNames = peerDisplayNamesMap,
          onSetLiquidGlassEnabled = viewModel::setLiquidGlassEnabled,
          onSetAppLanguage = viewModel::setAppLanguage,
          onSetTranslationLanguage = viewModel::setTranslationLanguage,
          onSetVoiceTranscriptionLanguage = viewModel::setVoiceTranscriptionLanguage,
          onSetAutoTranslateIncomingMessages = viewModel::setAutoTranslateIncomingMessages,
          onSetLiteResourceMode = viewModel::setLiteResourceMode,
          onSetShowStoriesStrip = viewModel::setShowStoriesStrip,
          onSetShowGamesTab = viewModel::setShowGamesTab,
          onSetShowMusicPlayerFeature = viewModel::setShowMusicPlayerFeature,
          onSetConsolePassword = viewModel::setConsolePassword,
          onVerifyConsolePassword = viewModel::verifyConsolePassword,
          onOpenConsole = { currentTab = NovaTab.CONSOLE },
          modifier = Modifier.fillMaxSize(),
        )
      }
      NovaTab.CONSOLE -> {
        BackHandler { currentTab = NovaTab.CHATS }
        EmployeeConsoleScreen(
          myProfile = myProfile,
          directoryState = directoryState,
          chatsState = chatsState,
          reportsState = myReports,
          blockedUsers = blockedUsers,
          diagnosticLog = consoleDiagnosticLog,
          isNetworkAvailable = isNetworkAvailable,
          onSwitchToStandardMode = { currentTab = NovaTab.CHATS },
          onOpenZavqonAi = { showZavqonAiTestDialog = true },
          onInspectUser = { inspectedUser = it },
          onResolveReport = viewModel::resolveReport,
          onUnblockUser = viewModel::unblockUser,
          onResetPasswordVerification = viewModel::resetPasswordVerification,
          onRunE2eeTest = viewModel::runE2eeDiagnosticTest,
          onRunNotificationTest = viewModel::runTestNotification,
          onRunPresenceTest = viewModel::runPresenceAndSyncTest,
          onCreateTestPoll = {
            viewModel.createTestPollInSavedNotes {
              currentTab = NovaTab.CHATS
            }
          },
          onStartVoiceCallTest = { showVoiceCallTestPicker = true },
          onStartVideoNoteTest = {
            viewModel.openSavedNotesChat()
            currentTab = NovaTab.CHATS
          },
          animatedAvatarsEnabled = settings.animatedAvatarsEnabled && settings.uiAnimationsEnabled,
          onRunCatalogAudit = viewModel::runCatalogAndCacheAudit,
          onRunKeyIntegrityAudit = viewModel::runKeyIntegrityAudit,
          onResolveAllOpenReports = viewModel::resolveAllOpenReports,
          onBuildDiagnosticsReport = viewModel::buildConsoleDiagnosticsReport,
          perfMode = settings.perfMode,
          onCyclePerfMode = viewModel::cyclePerfModeFromConsole,
          onClearCaches = viewModel::clearAppCachesFromConsole,
          onRunBenchmark = viewModel::runConsoleCryptoAndPerfBenchmark,
          latestAppUpdate = availableAppUpdate,
          isCheckingUpdates = isCheckingForUpdates,
          onSyncUpdates = viewModel::syncUpdatesFromConsole,
          terminalHistory = consoleTerminalHistory,
          onExecuteCommand = viewModel::executeConsoleCommand,
          onClearTerminalHistory = viewModel::clearConsoleTerminalHistory,
          activeCallSession = activeCallSession,
          callPeerStates = callPeerStates,
          activeGroupCallsCount = activeGroupCallsByChatId.size,
          activeSecretTimersCount = activeSecretTimersCount,
          decryptedCacheEntries = viewModel.decryptedCacheEntriesCount(),
          customAlertProfilesCount = customAlertProfilesCount,
          onRunDeepOptimization = viewModel::runDeepOptimization,
          onOpenActiveCall = { viewModel.expandCall() },
          onOpenNotificationCalibration = { showNotificationCalibrationSheet = true },
          minimalMode = false,
          isDarkTheme = isDarkTheme,
          onToggleDarkTheme = toggleDarkTheme,
          onOpenFeatures = { showFeaturesScreen = true },
          effectiveAppMode = effectiveAppMode,
          isPasswordVerified = isPasswordVerified,
          onSwitchAppMode = { mode ->
            if (mode == AppMode.STANDARD) {
              viewModel.switchAppMode(AppMode.STANDARD) {}
              currentTab = NovaTab.CHATS
            } else {
              viewModel.switchAppMode(mode) {}
            }
          },
          onOpenPasswordVerification = { showPasswordVerifyDialog = true },
          perfConfig = perfConfig,
          onSetPerfMode = viewModel::setPerfMode,
          glassBlurIntensityDp = settings.glassBlurIntensityDp,
          onSetGlassBlurIntensityDp = viewModel::setGlassBlurIntensityDp,
          glassNeonColor = settings.glassNeonColor,
          onSetGlassNeonColor = viewModel::setGlassNeonColor,
          encryptMessagesEnabled = settings.encryptMessagesEnabled,
          onSetEncryptMessagesEnabled = viewModel::setEncryptMessagesEnabled,
          keyFingerprint = consoleKeyFingerprint,
          onRotateE2eeKeys = viewModel::rotateE2eeKeys,
          onSmartClearCache = viewModel::smartClearAppCache,
          onClearSearchHistory = viewModel::clearRecentSearches,
          lastOptimizationReport = lastOptimizationReport,
          lastUpdateCheckError = lastUpdateCheckError,
          updateDownloadState = updateDownloadState,
          updateNotificationsEnabled = settings.updateNotificationsEnabled,
          onSetUpdateNotificationsEnabled = viewModel::setUpdateNotificationsEnabled,
          onStartUpdateDownload = viewModel::startUpdateDownload,
          onCancelUpdateDownload = viewModel::cancelUpdateDownload,
          onOpenDownloadedUpdate = viewModel::openOrShareDownloadedUpdate,
          onApplyUpdateAndRestart = { info ->
            viewModel.applyUpdateAndRestart(context, info)
          },
          onTriggerExternalTestNotification = { viewModel.triggerExternalTestNotification(silent = false) },
          onTestMessageSound = viewModel::playTestMessageSound,
          analyticsMessagesByChat = analyticsMessagesByChat,
          peerDisplayNames = peerDisplayNamesMap,
          customStickerPacks = customStickerPacks,
          isUploadingStickerImage = isSendingMedia,
          onCreateCustomStickerPack = { title, badge, stickers ->
            viewModel.createCustomStickerPack(title, badge, stickers)
          },
          onCreateCustomStickerPackWithCategory = { title, badge, category, stickers ->
            viewModel.createCustomStickerPack(title, badge, stickers, category = category)
          },
          onUploadStickerImageForNewPack = viewModel::uploadStickerImageForNewPack,
          onAddStickerFromPhotoToPack = { packId, label, uri ->
            viewModel.addCustomStickerFromPhoto(packId, label, uri)
          },
          onDeleteCustomStickerPack = viewModel::deleteCustomStickerPack,
          onShareStickerPackToChat = viewModel::shareStickerPackToChat,
          onImportCustomStickerPack = viewModel::importCustomStickerPack,
          favoriteCustomStickers = favoriteCustomStickers,
          onToggleFavoriteCustomSticker = viewModel::toggleFavoriteCustomSticker,
          onSyncFavoriteStickersFromStudio = viewModel::syncFavoriteCustomStickersFromJson,
          stickerCloudSyncState = stickerCloudSyncState,
          onToggleStickerAutoBackup = viewModel::setStickerAutoBackupEnabled,
          onBackupStickerPacksToCloud = { viewModel.backupCustomStickerPacksToFirestore(isAuto = false) },
          onRestoreStickerPacksFromCloud = viewModel::restoreCustomStickerPacksFromFirestore,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }

  val shortcutTabs = remember(settings.showGamesTab) {
    if (settings.showGamesTab) NovaTab.entries else NovaTab.entries.filter { it != NovaTab.GAMES }
  }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .onPreviewKeyEvent { keyEvent ->
        if (keyEvent.type != KeyEventType.KeyDown || keyEvent.nativeKeyEvent.repeatCount > 0) {
          return@onPreviewKeyEvent false
        }
        val ctrl = keyEvent.isCtrlPressed
        val shift = keyEvent.isShiftPressed
        when {
          ctrl && keyEvent.key == Key.One -> {
            shortcutTabs.getOrNull(0)?.let { currentTab = it }
            true
          }
          ctrl && keyEvent.key == Key.Two -> {
            shortcutTabs.getOrNull(1)?.let { currentTab = it }
            true
          }
          ctrl && keyEvent.key == Key.Three -> {
            shortcutTabs.getOrNull(2)?.let { currentTab = it }
            true
          }
          ctrl && keyEvent.key == Key.Four -> {
            shortcutTabs.getOrNull(3)?.let { currentTab = it }
            true
          }
          ctrl && keyEvent.key == Key.Five -> {
            shortcutTabs.getOrNull(4)?.let { currentTab = it }
            true
          }
          ctrl && keyEvent.key == Key.Tab -> {
            if (chatsList.isNotEmpty()) {
              currentTab = NovaTab.CHATS
              val idx = chatsList.indexOfFirst { it.id == selectedChat?.id }
              val nextIdx = if (shift) {
                if (idx <= 0) chatsList.lastIndex else idx - 1
              } else {
                if (idx < 0 || idx >= chatsList.lastIndex) 0 else idx + 1
              }
              val nextRoom = chatsList[nextIdx]
              openRoomWithBiometricGate(nextRoom) { viewModel.selectChat(nextRoom) }
            }
            true
          }
          ctrl && (keyEvent.key == Key.F || keyEvent.key == Key.K) -> {
            currentTab = NovaTab.CHATS
            viewModel.setSearchQuery(searchQuery.ifBlank { " " })
            if (searchQuery.isBlank()) viewModel.setSearchQuery("")
            true
          }
          ctrl && keyEvent.key == Key.N -> {
            currentTab = NovaTab.CHATS
            viewModel.openSavedNotesChat()
            true
          }
          ctrl && keyEvent.key == Key.M && selectedChat != null -> {
            selectedChat?.id?.let { viewModel.toggleChatMute(it) }
            true
          }
          ctrl && keyEvent.key == Key.P && selectedChat != null -> {
            selectedChat?.id?.let { viewModel.toggleChatPin(it) }
            true
          }
          ctrl && keyEvent.key == Key.I -> {
            isDesktopInspectorVisible = !isDesktopInspectorVisible
            true
          }
          (ctrl && keyEvent.key == Key.Slash) || keyEvent.key == Key.F1 -> {
            showDesktopShortcutsDialog = !showDesktopShortcutsDialog
            true
          }
          keyEvent.key == Key.Escape -> {
            when {
              showDesktopShortcutsDialog -> {
                showDesktopShortcutsDialog = false
                true
              }
              showStickerManager -> {
                showStickerManager = false
                true
              }
              showMusicPlayerSheet -> {
                showMusicPlayerSheet = false
                true
              }
              showNotificationCalibrationSheet -> {
                showNotificationCalibrationSheet = false
                true
              }
              showQrContactSheet -> {
                showQrContactSheet = false
                true
              }
              searchQuery.isNotBlank() -> {
                viewModel.setSearchQuery("")
                true
              }
              else -> false
            }
          }
          else -> false
        }
      },
  ) {
    val isCompactHeight = maxHeight < 480.dp
    val useRailNavigation = maxWidth >= 600.dp || (maxWidth > maxHeight && maxWidth >= 520.dp)
    val effectiveSidebarExpanded = desktopSidebarUserExpanded ?: (maxWidth >= 1080.dp)

    Column(modifier = Modifier.fillMaxSize()) {
      AnimatedVisibility(
        visible = activeCallSession != null && isCallMinimized,
      ) {
        activeCallSession?.let { call ->
          ActiveCallMiniBar(
            call = call,
            currentUserId = currentUserId,
            elapsedSec = callElapsedSec,
            isSpeakerOn = isCallSpeakerOn,
            audioRoute = callAudioRoute,
            onExpand = { viewModel.expandCall() },
            onToggleMic = { viewModel.toggleCallMic(call) },
            onToggleSpeaker = viewModel::toggleCallSpeaker,
            onHangup = { viewModel.endOrDeclineCall(call) },
            modifier = Modifier
              .statusBarsPadding()
              .padding(horizontal = 12.dp, vertical = 4.dp),
          )
        }
      }

      AnimatedVisibility(
        visible = settings.showMusicPlayerFeature && !showMusicPlayerSheet && musicPlayerState.activeTrack != null,
      ) {
        TelegramMusicMiniBar(
          playerState = musicPlayerState,
          onExpand = { showMusicPlayerSheet = true },
          onTogglePlayPause = viewModel::toggleMusicPlayPause,
          onPrevious = viewModel::playPreviousMusicTrack,
          onNext = viewModel::playNextMusicTrack,
          onCycleSpeed = viewModel::cycleMusicPlaybackSpeed,
          onClose = viewModel::stopMusicPlayer,
          modifier = Modifier
            .let { mod ->
              if (activeCallSession != null && isCallMinimized) mod else mod.statusBarsPadding()
            }
            .padding(horizontal = 12.dp, vertical = if (isCompactHeight) 2.dp else 4.dp),
        )
      }

      val visibleTabletTabs = remember(settings.showGamesTab) {
        if (settings.showGamesTab) NovaTab.entries else NovaTab.entries.filter { it != NovaTab.GAMES }
      }
      val visiblePhoneTabs = remember(settings.showGamesTab) {
        if (settings.showGamesTab) PRIMARY_PHONE_TABS else PRIMARY_PHONE_TABS.filter { it != NovaTab.GAMES }
      }

      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        if (useRailNavigation) {
          // PC / Desktop / Tablet Layout: Persistent left sidebar + multi-pane workspace
          val tabletDestinations = remember(visibleTabletTabs, uiStrings) { buildNavOrbDestinations(visibleTabletTabs) }
          Row(modifier = Modifier.fillMaxSize()) {
            NovaDesktopSidebarRail(
              destinations = tabletDestinations,
              selectedKey = currentTab,
              onSelect = { tab ->
                navHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                currentTab = tab
                hasPickedTabFromOrb = true
                isNavOrbExpanded = false
              },
              myProfile = myProfile,
              isNetworkAvailable = isNetworkAvailable,
              isExpanded = effectiveSidebarExpanded,
              onToggleExpanded = {
                desktopSidebarUserExpanded = !effectiveSidebarExpanded
              },
              onOpenShortcuts = { showDesktopShortcutsDialog = true },
              onOpenStickers = { showStickerManager = true },
              onOpenMusicPlayer = if (settings.showMusicPlayerFeature) ({ showMusicPlayerSheet = true }) else null,
              onOpenProfile = { currentTab = NovaTab.PROFILE },
              animatedAvatarsEnabled = settings.animatedAvatarsEnabled && settings.uiAnimationsEnabled,
            )
            VerticalDivider(
              thickness = 0.75.dp,
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )
            Scaffold(
              snackbarHost = { SnackbarHost(snackbarHostState) },
              contentWindowInsets = WindowInsets(0, 0, 0, 0),
              modifier = Modifier.weight(1f).fillMaxHeight(),
            ) { innerPadding ->
              AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                  NovaMotion.verticalTabTransition(
                    forward = targetState.ordinal >= initialState.ordinal,
                    perf = perfConfig,
                  )
                },
                label = "tablet_tab_transition",
                modifier = Modifier
                  .fillMaxSize()
                  .padding(innerPadding)
                  .navigationBarsPadding(),
              ) { tab ->
                renderTabScreen(tab, true)
              }
            }
          }
        } else {
          // Compact Handheld Layout: unified floating animated squares orb (hidden inside open chat room)
          val showNavOrb = !(currentTab == NovaTab.CHATS && selectedChat != null)
          val phoneDestinations = remember(visiblePhoneTabs, uiStrings) { buildNavOrbDestinations(visiblePhoneTabs) }
          Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
              snackbarHost = { SnackbarHost(snackbarHostState) },
              contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) { innerPadding ->
              AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                  NovaMotion.tabTransition(
                    forward = targetState.ordinal >= initialState.ordinal,
                    perf = perfConfig,
                  )
                },
                label = "phone_tab_transition",
                modifier = Modifier
                  .fillMaxSize()
                  .padding(innerPadding)
                  .consumeWindowInsets(innerPadding),
              ) { tab ->
                renderTabScreen(tab, false)
              }
            }

            if (showNavOrb) {
              MorphingSquaresNavOrbOverlay(
                destinations = phoneDestinations,
                selectedKey = currentTab,
                isExpanded = isNavOrbExpanded,
                showSelectedIconInOrb = hasPickedTabFromOrb,
                onToggleExpanded = {
                  navHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  isNavOrbExpanded = !isNavOrbExpanded
                },
                onDismiss = { isNavOrbExpanded = false },
                onSelect = { tab ->
                  navHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  currentTab = tab
                  hasPickedTabFromOrb = true
                  isNavOrbExpanded = false
                },
                orbAlignment = Alignment.BottomCenter,
              )
            }
          }
        }


        if (showNotificationCalibrationSheet) {
          NotificationCalibrationSheet(
            settings = settings,
            onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
            onSetMessageSoundsEnabled = viewModel::setMessageSoundsEnabled,
            onSetVibrateEnabled = viewModel::setVibrateEnabled,
            onSetHideNotificationPreview = viewModel::setHideNotificationPreview,
            onSetDndEnabled = viewModel::setDndEnabled,
            onSetQuietHoursEnabled = viewModel::setQuietHoursEnabled,
            onSetQuietHoursRange = viewModel::setQuietHoursRange,
            onSetNotificationCooldownSec = viewModel::setNotificationCooldownSec,
            onTestSound = viewModel::playTestMessageSound,
            onTestPush = { silent -> viewModel.triggerExternalTestNotification(silent = silent) },
            onClearAllNotifications = viewModel::clearAllMessageNotifications,
            onDismiss = { showNotificationCalibrationSheet = false },
          )
        }

        if (activeCallSession != null && !isCallMinimized) {
          activeCallSession?.let { call ->
            NovaCallOverlayDialog(
              call = call,
              currentUserId = currentUserId,
              elapsedSec = callElapsedSec,
              isSpeakerOn = isCallSpeakerOn,
              connectionStatus = callConnectionStatus,
              audioRoute = callAudioRoute,
              availableAudioRoutes = availableCallAudioRoutes,
              peerConnectionStates = callPeerStates,
              onForceEndGroupCall = if (call.groupCall) {
                { viewModel.forceEndGroupCallForAll(call) }
              } else null,
              onInviteGroupCall = if (call.groupCall) {
                { showVoiceRoomInviteSheetForCall = call }
              } else null,
              onAccept = { viewModel.acceptIncomingCall(call) },
              onEndOrDecline = { viewModel.endOrDeclineCall(call) },
              onToggleMic = { viewModel.toggleCallMic(call) },
              onToggleSpeaker = viewModel::toggleCallSpeaker,
              onMinimize = viewModel::minimizeCall,
              onSelectAudioRoute = viewModel::setCallAudioRoute,
            )
          }
        }

        showVoiceRoomInviteSheetForCall?.let { seedCall ->
          val liveCall = activeCallSession?.takeIf { it.id == seedCall.id }
            ?: activeGroupCallsByChatId[seedCall.chatId]?.takeIf { it.id == seedCall.id }
            ?: seedCall
          val liveRoom = chatsList.firstOrNull { it.id == liveCall.chatId }
          VoiceRoomInviteSheet(
            call = liveCall,
            room = liveRoom,
            currentUserId = currentUserId,
            directoryUsers = directoryList,
            onInviteUser = { user -> viewModel.invitePersonToGroupCall(liveCall, user) },
            onNotifyAllInChat = { viewModel.notifyGroupCallInvite(liveCall) },
            onDismiss = { showVoiceRoomInviteSheetForCall = null },
          )
        }

        if (showQrContactSheet) {
          ContactQrShareAndScanDialog(
            currentUserId = currentUserId,
            myProfile = myProfile,
            publicKeyBase64 = myProfile?.publicKey.orEmpty(),
            animatedAvatarsEnabled = settings.animatedAvatarsEnabled && settings.uiAnimationsEnabled,
            initialScanTab = qrSheetInitialScanTab,
            initialRawQrPayload = qrInitialRawPayload,
            onResolveContact = viewModel::resolveQrContact,
            onConfirmAddContact = { parsed, profile ->
              viewModel.addAndOpenQrContact(parsed, profile) {
                showQrContactSheet = false
                currentTab = NovaTab.CHATS
              }
            },
            onDismiss = {
              showQrContactSheet = false
              qrInitialRawPayload = null
            },
          )
        }

        viewingStoryGroup?.let { (groupStories, selectedStory) ->
          StatusStoryViewerDialog(
            story = selectedStory,
            isMine = selectedStory.authorUid == currentUserId,
            onMarkViewed = { viewModel.markStatusViewed(selectedStory) },
            onDeleteStory = { storyId ->
              viewModel.deleteStatusStory(storyId)
              viewingStoryGroup = null
            },
            onDismiss = { viewingStoryGroup = null },
            stories = groupStories,
            currentUserId = currentUserId,
            onMarkStoryViewed = viewModel::markStatusViewed,
            onReplyToStory = { storyItem, reply ->
              viewModel.replyToStatusStory(storyItem, reply)
              viewingStoryGroup = null
              currentTab = NovaTab.CHATS
            },
          )
        }

        if (showAddStatusSheet) {
          AddStatusStorySheet(
            currentCustomStatus = myProfile?.customStatus.orEmpty(),
            onDismiss = { showAddStatusSheet = false },
            onPublishStory = { txt, emoji, bgId, imgUri, updateSubtitle ->
              viewModel.publishStatusStory(txt, emoji, bgId, imgUri, updateSubtitle)
              showAddStatusSheet = false
            },
            onSaveSubtitleOnly = { subtitle ->
              viewModel.updateCustomStatus(subtitle)
              showAddStatusSheet = false
            },
          )
        }

        if (showStickerManager) {
          StickerManagerModalSheet(
            installedPackIds = installedStickerPackIds,
            customStickerPacks = customStickerPacks,
            isUploadingStickerImage = isSendingMedia,
            storageStickerPacksState = storageStickerPacksState,
            installedStoragePackIds = installedStoragePackIds,
            availableChats = chatsList,
            currentChatId = selectedChat?.id,
            onToggleInstallPack = viewModel::toggleInstallStickerPack,
            onCreateCustomPack = { title, badge, stickers ->
              viewModel.createCustomStickerPack(title, badge, stickers)
            },
            onUploadPhotoForNewPack = { uri, onReady ->
              viewModel.uploadStickerImageForNewPack(uri, onReady)
            },
            onDeleteCustomPack = viewModel::deleteCustomStickerPack,
            onToggleInstallStoragePack = viewModel::toggleInstallStoragePack,
            onRefreshStoragePacks = { viewModel.refreshStorageStickerPacks(true) },
            onSharePackToChat = { targetChat, payload ->
              viewModel.shareStickerPackToChat(targetChat, payload)
              showStickerManager = false
            },
            marketPacksState = publicStickerPacksState,
            currentUserId = currentUserId,
            isPublishingMarketPack = isPublishingMarketPack,
            onDownloadMarketPack = viewModel::downloadMarketStickerPack,
            onToggleLikeMarketPack = viewModel::toggleLikeMarketStickerPack,
            onPublishMarketPack = viewModel::publishStickerPackToMarket,
            onDeleteMarketPack = viewModel::deleteMarketStickerPack,
            onRefreshMarketPacks = viewModel::refreshMarketStickerPacks,
            onDismiss = { showStickerManager = false },
          )
        }

        if (showDesktopShortcutsDialog) {
          DesktopShortcutsDialog(
            onDismiss = { showDesktopShortcutsDialog = false },
          )
        }

        inspectedUser?.let { peer ->
          UserQuickActionsSheet(
            user = peer,
            isBlocked = peer.userId in blockedUserIds,
            viewerUid = currentUserId,
            isViewerContact = peer.userId in directContactUids,
            viewerSharesLastSeen = viewerSharesLastSeen,
            animatedAvatarsEnabled = settings.animatedAvatarsEnabled && settings.uiAnimationsEnabled,
            onDismiss = { inspectedUser = null },
            onWriteMessage = { target ->
              inspectedUser = null
              viewModel.openDirectChatWith(target) {
                currentTab = NovaTab.CHATS
              }
            },
            onToggleBlock = { target, shouldBlock ->
              if (shouldBlock) viewModel.blockUser(target) else viewModel.unblockUser(target.userId)
            },
            onSubmitReport = { target, reason, details ->
              viewModel.reportUser(target, reason, details)
            },
            onVoiceCall = { target ->
              inspectedUser = null
              viewModel.startCallWith(target, isVideo = false)
            },
            onOpenScanner = {
              inspectedUser = null
              qrSheetInitialScanTab = true
              qrInitialRawPayload = null
              showQrContactSheet = true
            },
          )
        }

        if (showFeaturesScreen) {
          Dialog(
            onDismissRequest = { showFeaturesScreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
          ) {
            FeaturesShowcaseScreen(onBack = { showFeaturesScreen = false })
          }
        }

        androidx.compose.animation.AnimatedVisibility(
          visible = showMusicPlayerSheet,
          enter = androidx.compose.animation.slideInVertically(
            initialOffsetY = { it },
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
          ) + fadeIn(tween(180)),
          exit = androidx.compose.animation.slideOutVertically(
            targetOffsetY = { it },
            animationSpec = tween(220),
          ) + fadeOut(tween(140)),
        ) {
          NovaMusicPlayerScreen(
            playerState = musicPlayerState,
            localTracks = importedMusicTracks,
            playlists = musicPlaylists,
            favoriteTrackIds = favoriteMusicTrackIds,
            onPlayTrack = viewModel::playMusicTrack,
            onTogglePlayPause = viewModel::toggleMusicPlayPause,
            onPrevious = viewModel::playPreviousMusicTrack,
            onNext = viewModel::playNextMusicTrack,
            onSeekFraction = viewModel::seekMusicFraction,
            onSeekByMs = viewModel::seekMusicByMs,
            onCycleSpeed = viewModel::cycleMusicPlaybackSpeed,
            onToggleShuffle = viewModel::toggleMusicShuffle,
            onCycleRepeat = viewModel::cycleMusicRepeat,
            onToggleFavorite = viewModel::toggleFavoriteMusicTrack,
            onImportAudioFiles = {
              pickMusicFilesLauncher.launch(arrayOf("audio/*"))
            },
            onRemoveLocalTrack = viewModel::removeImportedMusicTrack,
            onCreatePlaylist = viewModel::createMusicPlaylist,
            onToggleTrackInPlaylist = viewModel::toggleTrackInMusicPlaylist,
            onDeletePlaylist = viewModel::deleteMusicPlaylist,
            onResolveCoverArt = viewModel::resolveMusicCoverArt,
            onSelectEqPreset = viewModel::setMusicEqPreset,
            onSetCustomEqBand = viewModel::setMusicCustomEqBand,
            onSetCrossfadeSeconds = viewModel::setMusicCrossfadeSeconds,
            onSetSleepTimerMinutes = viewModel::setMusicSleepTimerMinutes,
            onToggleStopAfterTrack = viewModel::toggleMusicStopAfterCurrentTrack,
            onStopPlayback = viewModel::stopMusicPlayer,
            isDarkTheme = isDarkTheme,
            onToggleDarkTheme = toggleDarkTheme,
            onBack = { showMusicPlayerSheet = false },
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
          )
        }

        if (showZavqonAiTestDialog) {
          Dialog(
            onDismissRequest = { showZavqonAiTestDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
          ) {
            ZavqonAiScreen(
              messagesState = aiMessagesState,
              aiStreamState = aiStreamState,
              currentUserId = currentUserId,
              compactMode = settings.compactMessages,
              onSendPrompt = viewModel::sendSpeakAiPrompt,
              onRetryLastPrompt = viewModel::retryLastSpeakAiPrompt,
              onDismissError = viewModel::dismissAiError,
              onResetConversation = viewModel::resetSpeakAiConversation,
              onResolveMediaFile = { msg -> viewModel.decryptAiMediaFile(msg) },
              modifier = Modifier.fillMaxSize().systemBarsPadding(),
            )
          }
        }

        if (showVoiceCallTestPicker) {
          val candidates = directoryList.filter { it.userId != currentUserId }.take(12)
          AlertDialog(
            onDismissRequest = { showVoiceCallTestPicker = false },
            title = { Text("Тестовый голосовой звонок") },
            text = {
              if (candidates.isEmpty()) {
                Text("Нет доступных контактов в каталоге для звонка.")
              } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  items(candidates, key = { it.userId }) { peer ->
                    TextButton(
                      onClick = {
                        showVoiceCallTestPicker = false
                        viewModel.startCallWith(peer, isVideo = false)
                      },
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Text(peer.displayName.ifBlank { peer.novaId }, modifier = Modifier.fillMaxWidth())
                    }
                  }
                }
              }
            },
            confirmButton = {
              TextButton(onClick = { showVoiceCallTestPicker = false }) { Text("Закрыть") }
            },
          )
        }

        if (showPasswordVerifyDialog) {
          var passwordInput by remember { mutableStateOf("") }
          AlertDialog(
            onDismissRequest = { showPasswordVerifyDialog = false },
            title = { Text("Верификация режима Консоли") },
            text = {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                  text = "Введите пароль сотрудника для подтверждения доступа к расширенной диагностике.",
                  style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                  value = passwordInput,
                  onValueChange = { passwordInput = it },
                  label = { Text("Пароль верификации") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth().testTag("console_password_input"),
                )
              }
            },
            confirmButton = {
              Button(
                onClick = {
                  viewModel.verifyAccessPassword(passwordInput) { ok ->
                    if (ok) {
                      showPasswordVerifyDialog = false
                      currentTab = NovaTab.CONSOLE
                    }
                  }
                },
              ) { Text("Подтвердить") }
            },
            dismissButton = {
              TextButton(onClick = { showPasswordVerifyDialog = false }) { Text("Отмена") }
            },
          )
        }

        if (showRecentLoginDialog) {
          AlertDialog(
            onDismissRequest = { showRecentLoginDialog = false },
            title = { Text("Требуется повторный вход") },
            text = {
              Text("Данные профиля удалены. Войдите заново, чтобы окончательно удалить учётную запись Firebase Auth.")
            },
            confirmButton = {
              Button(
                onClick = {
                  showRecentLoginDialog = false
                  onAccountDeleted()
                },
              ) { Text("Выйти и завершить") }
            },
            dismissButton = {
              TextButton(onClick = { showRecentLoginDialog = false }) { Text("Закрыть") }
            },
          )
        }

        updateDetailsDialogInfo?.let { info ->
          AlertDialog(
            onDismissRequest = { updateDetailsDialogInfo = null },
            title = {
              Text(info.title.ifBlank { "Обновление Notechat ${info.versionName}" })
            },
            text = {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                  text = "Версия: ${info.versionName} (сборка ${info.versionCode})",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = info.changelog.ifBlank { "Новые возможности, исправления и улучшения стабильности Notechat." },
                  style = MaterialTheme.typography.bodyMedium,
                )
                when (val dl = updateDownloadState) {
                  is AppUpdateDownloadState.Downloading -> {
                    val pct = (dl.progress * 100f).toInt().coerceIn(0, 100)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      Text(
                        text = "${dl.stageLabel} ($pct%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = com.example.ui.theme.NovaCyan,
                      )
                      LinearProgressIndicator(
                        progress = { dl.progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                      )
                    }
                  }
                  is AppUpdateDownloadState.Completed -> {
                    Text(
                      text = "Загружено ✓ ${dl.fileName} • SHA-256: ${dl.sha256Short}",
                      style = MaterialTheme.typography.labelSmall,
                      color = com.example.ui.theme.NovaCyan,
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                  is AppUpdateDownloadState.Failed -> {
                    Text(
                      text = dl.message,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.error,
                    )
                  }
                  AppUpdateDownloadState.Idle -> Unit
                }
              }
            },
            confirmButton = {
              val cleanUrl = info.releaseUrl.trim()
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                when (updateDownloadState) {
                  is AppUpdateDownloadState.Downloading -> {
                    TextButton(onClick = viewModel::cancelUpdateDownload) {
                      Text("Отмена")
                    }
                  }
                  is AppUpdateDownloadState.Completed -> {
                    Button(
                      onClick = { viewModel.openOrShareDownloadedUpdate() },
                      modifier = Modifier.testTag("app_update_dialog_open_bundle_button"),
                    ) {
                      Text("Открыть пакет")
                    }
                  }
                  else -> {
                    Button(
                      onClick = { viewModel.startUpdateDownload(info) },
                      modifier = Modifier.testTag("app_update_dialog_download_button"),
                    ) {
                      Text("Загрузить")
                    }
                  }
                }
                if (cleanUrl.startsWith("https://", ignoreCase = true)) {
                  TextButton(
                    onClick = {
                      updateDetailsDialogInfo = null
                      runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)))
                      }
                    },
                    modifier = Modifier.testTag("app_update_dialog_open_release_button"),
                  ) {
                    Text("Релиз")
                  }
                }
              }
            },
            dismissButton = {
              Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                  onClick = {
                    updateDetailsDialogInfo = null
                    viewModel.applyUpdateAndRestart(context, info)
                  },
                  modifier = Modifier.testTag("app_update_dialog_apply_restart_button"),
                ) {
                  Text("Применить и перезапустить")
                }
                TextButton(
                  onClick = {
                    viewModel.dismissUpdateBanner(info.versionCode)
                    updateDetailsDialogInfo = null
                  },
                  modifier = Modifier.testTag("app_update_dialog_dismiss_button"),
                ) {
                  Text("Скрыть")
                }
              }
            },
          )
        }
      }

      AnimatedVisibility(
        visible = postUpdateSplashBanner != null,
        enter = fadeIn(tween(140)),
        exit = fadeOut(tween(260)),
      ) {
        NovaSplashLoadingScreen(
          statusHint = postUpdateSplashBanner,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }
}

@Composable
private fun TabIcon(
  tab: NovaTab,
  selected: Boolean,
  pressed: Boolean = false,
) {
  val springScale by animateFloatAsState(
    targetValue = when {
      pressed -> 0.85f
      selected -> 1.14f
      else -> 1.0f
    },
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "nav_tab_icon_scale_${tab.name}",
  )
  val springRotation by animateFloatAsState(
    targetValue = when {
      !selected -> 0f
      tab == NovaTab.CONSOLE -> 6f
      else -> 0f
    },
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMediumLow,
    ),
    label = "nav_tab_icon_rotation_${tab.name}",
  )
  val springLift by animateFloatAsState(
    targetValue = if (selected) -3.5f else 0f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "nav_tab_icon_lift_${tab.name}",
  )
  val iconTint by animateColorAsState(
    targetValue = when {
      selected && tab == NovaTab.CONSOLE -> com.example.ui.theme.NovaCyan
      selected -> MaterialTheme.colorScheme.primary
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    },
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "nav_tab_icon_tint_${tab.name}",
  )

  Box(contentAlignment = Alignment.TopEnd) {
    AnimatedContent(
      targetState = selected,
      transitionSpec = {
        (scaleIn(
          initialScale = 0.72f,
          animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
          ),
        ) + fadeIn(tween(150))) togetherWith (scaleOut(targetScale = 0.78f, animationSpec = tween(100)) + fadeOut(tween(100)))
      },
      label = "nav_tab_icon_morph_${tab.name}",
    ) { isSelected ->
      val icon = when (tab) {
        NovaTab.CHATS -> if (isSelected) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline
        NovaTab.GAMES -> if (isSelected) Icons.Filled.SportsEsports else Icons.Outlined.SportsEsports
        NovaTab.PROFILE -> if (isSelected) Icons.Filled.AccountCircle else Icons.Outlined.AccountCircle
        NovaTab.SETTINGS -> if (isSelected) Icons.Filled.Settings else Icons.Outlined.Settings
        NovaTab.CONSOLE -> if (isSelected) Icons.Filled.Terminal else Icons.Outlined.Terminal
      }
      Icon(
        imageVector = icon,
        contentDescription = tab.labelRu,
        tint = iconTint,
        modifier = Modifier.graphicsLayer {
          scaleX = springScale
          scaleY = springScale
          rotationZ = springRotation
          translationY = springLift
        },
      )
    }
    AnimatedVisibility(
      visible = selected && tab == NovaTab.CONSOLE,
      enter = scaleIn(
        initialScale = 0.2f,
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessMedium,
        ),
      ) + fadeIn(),
      exit = scaleOut(targetScale = 0.2f) + fadeOut(),
    ) {
      Box(
        modifier = Modifier
          .size(6.dp)
          .clip(CircleShape)
          .background(com.example.ui.theme.NovaCyan),
      )
    }
  }
}

@Composable
private fun TabLabel(
  tab: NovaTab,
  selected: Boolean,
) {
  val labelScale by animateFloatAsState(
    targetValue = if (selected) 1.06f else 1.0f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "nav_tab_label_scale_${tab.name}",
  )
  val labelColor by animateColorAsState(
    targetValue = when {
      selected && tab == NovaTab.CONSOLE -> com.example.ui.theme.NovaCyan
      selected -> MaterialTheme.colorScheme.primary
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    },
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "nav_tab_label_color_${tab.name}",
  )
  Text(
    text = tab.labelRu,
    color = labelColor,
    fontSize = 10.sp,
    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
    maxLines = 1,
    softWrap = false,
    overflow = TextOverflow.Ellipsis,
    modifier = Modifier.graphicsLayer {
      scaleX = labelScale
      scaleY = labelScale
    },
  )
}

@Composable
private fun NovaChatsWorkspace(
  useSplitPane: Boolean,
  currentUserId: String,
  viewModel: NovaViewModel,
  myProfile: DirectoryProfile?,
  directoryState: UiState<List<DirectoryProfile>>,
  chatsState: UiState<List<ChatRoom>>,
  directoryMap: Map<String, DirectoryProfile>,
  chatPrefs: Map<String, com.example.data.model.PrivateUserDoc>,
  chatDrafts: Map<String, String>,
  selectedChat: ChatRoom?,
  selectedChatSelfDestructSec: Int,
  chatFilterTab: com.example.data.model.ChatFilterTab,
  searchQuery: String,
  globalSearchResults: com.example.data.model.GlobalSearchResults,
  effectiveAppMode: AppMode,
  isPasswordVerified: Boolean,
  blockedUserIds: Set<String>,
  activeStatuses: List<UserStatusStory>,
  isNetworkAvailable: Boolean,
  messagesState: UiState<List<com.example.data.model.DecryptedMessage>>,
  commentsState: UiState<List<com.example.data.model.DecryptedComment>>,
  activeCommentMessage: com.example.data.model.DecryptedMessage?,
  aiStreamState: com.example.data.repository.AiStreamState,
  voiceRecordingState: com.example.audio.VoiceRecordingState,
  voicePlaybackState: com.example.audio.VoicePlaybackState,
  isSendingVoice: Boolean,
  isSendingMedia: Boolean,
  voiceTranscripts: Map<String, String>,
  voiceTranscriptEntries: Map<String, com.example.data.model.VoiceTranscriptEntry>,
  transcribingVoiceIds: Set<String>,
  translatedMessages: Map<String, com.example.data.model.MessageTranslationEntry>,
  translatingMessageIds: Set<String>,
  remoteStickers: List<com.example.data.model.RemoteStickerItem>,
  isLoadingStickers: Boolean,
  highlightedMessageId: String?,
  highlightedSearchQuery: String,
  typingIndicatorLabel: String?,
  settings: com.example.data.local.NovaSettingsState,
  chatWallpaperImages: Map<String, String>,
  pinnedChatIds: List<String>,
  directContactUids: Set<String>,
  viewerSharesLastSeen: Boolean,
  installedStickerPackIds: Set<String>,
  customStickerPacks: List<com.example.data.model.CustomStickerPack>,
  favoriteCustomStickers: List<com.example.data.model.CustomStickerItem> = emptyList(),
  storageStickerPacksList: List<com.example.data.model.StorageStickerPack>,
  installedStoragePackIds: Set<String>,
  storagePacksError: String?,
  chatFolders: List<com.example.data.model.ChatFolder>,
  selectedFolderId: String?,
  lockedChatIds: Set<String>,
  sessionUnlockedChatIds: Set<String>,
  scheduledMessages: List<com.example.data.model.ScheduledMessageTask>,
  visibleAppUpdate: AppUpdateInfo?,
  directAliases: Map<String, String>,
  peerNotes: Map<String, String>,
  myPublicKey: String,
  musicPlayerState: com.example.data.model.NovaMusicPlayerState,
  activeGroupCallsByChatId: Map<String, com.example.data.model.NovaCallSession>,
  onInviteToGroupCall: (com.example.data.model.NovaCallSession) -> Unit = {},
  recentGifIds: List<String>,
  searchFilterCategory: com.example.data.model.SearchFilterCategory,
  recentSearches: List<String>,
  chatsList: List<ChatRoom>,
  isDndActive: Boolean,
  chatGamesById: Map<String, com.example.data.model.ChatGameSession> = emptyMap(),
  miniGameBestScores: Map<String, Int> = emptyMap(),
  onOpenNotificationCalibration: () -> Unit,
  onOpenWithBiometricGate: (ChatRoom, () -> Unit) -> Unit,
  onToggleChatBiometricLockWithAuth: (ChatRoom, Boolean) -> Unit,
  onSwitchToPlayer: (() -> Unit)?,
  onSwitchToProfile: () -> Unit,
  onSwitchToConsole: () -> Unit,
  onOpenFeatures: () -> Unit,
  onInspectUser: (DirectoryProfile) -> Unit,
  onOpenAddStatus: () -> Unit,
  onOpenStoryGroup: (List<UserStatusStory>, UserStatusStory) -> Unit,
  onOpenQrSheet: (Boolean) -> Unit,
  onOpenUpdateDetails: (AppUpdateInfo) -> Unit,
  onOpenStickerManager: () -> Unit,
  onExpandActiveCall: () -> Unit,
  desktopListPaneWidthDp: Float = 336f,
  onResizeDesktopListPane: (Float) -> Unit = {},
  isDesktopInspectorVisible: Boolean = true,
  onSetDesktopInspectorVisible: (Boolean) -> Unit = {},
  onOpenDesktopShortcuts: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val currentMessagesList = (messagesState as? UiState.Success)?.data.orEmpty()

  val renderRoom: @Composable (ChatRoom, Boolean, Modifier) -> Unit = { room, showBack, roomMod ->
    val peerUid = if (room.parsedType == ChatType.DIRECT) {
      room.memberUids.firstOrNull { it != currentUserId }
    } else {
      null
    }
    val peerProfile = peerUid?.let { directoryMap[it] }
    val roomPrefs = chatPrefs[room.id]
    val isRoomLocked = room.id in lockedChatIds
    val isRoomUnlocked = room.id in sessionUnlockedChatIds
    val musicProgress = if (musicPlayerState.durationMs > 0L) {
      (musicPlayerState.currentPositionMs.toFloat() / musicPlayerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
      0f
    }

    ChatRoomScreen(
      chatRoom = room,
      currentUserId = currentUserId,
      messagesState = messagesState,
      commentsState = commentsState,
      activeCommentMessage = activeCommentMessage,
      aiStreamState = aiStreamState,
      chatPref = roomPrefs,
      compactMode = settings.compactMessages,
      showBackButton = showBack,
      onBack = { viewModel.selectChat(null) },
      onSendMessage = viewModel::sendMessage,
      onSendSticker = { stickerId, caption, mediaUrl ->
        viewModel.sendSticker(stickerId, caption, mediaUrl)
      },
      onToggleReaction = viewModel::toggleReaction,
      onOpenComments = viewModel::openComments,
      onSendComment = viewModel::sendComment,
      onToggleMute = { viewModel.toggleChatMute(room.id) },
      onUpdateChatNotificationDetails = { muted, sound, vibrate ->
        viewModel.updateChatNotificationDetails(room.id, muted, sound, vibrate)
      },
      onUpdateChatCustomization = { wp, accent, shape, fontScale ->
        viewModel.updateChatCustomization(room.id, wp, accent, shape, fontScale)
      },
      directoryUsers = directoryMap.values.toList(),
      onAddGroupMembers = { uids -> viewModel.addGroupMembers(room, uids) },
      onRemoveGroupMember = { uid -> viewModel.removeGroupMember(room, uid) },
      voiceRecordingState = voiceRecordingState,
      voicePlaybackState = voicePlaybackState,
      isSendingVoice = isSendingVoice,
      isSendingMedia = isSendingMedia,
      onStartVoiceRecording = viewModel::startVoiceRecording,
      onCancelVoiceRecording = viewModel::cancelVoiceRecording,
      onStopAndSendVoiceRecording = viewModel::stopAndSendVoiceRecording,
      onToggleVoicePlayback = viewModel::toggleVoicePlayback,
      onSeekVoicePlayback = viewModel::seekVoicePlayback,
      onCycleVoiceSpeed = viewModel::cycleVoicePlaybackSpeed,
      onSetVoiceSpeed = viewModel::setVoicePlaybackSpeed,
      voiceTranscripts = voiceTranscripts,
      transcribingVoiceIds = transcribingVoiceIds,
      onTranscribeVoice = viewModel::transcribeVoiceMessage,
      onSendMediaAttachment = viewModel::sendMediaAttachment,
      onSendVideoNoteFile = viewModel::sendVideoNoteFile,
      onSendPoll = { q, opts, multi -> viewModel.sendPoll(q, opts, multi) },
      onVotePoll = viewModel::voteInPoll,
      onPinMessage = viewModel::pinMessage,
      onUnpinMessage = viewModel::unpinMessage,
      onDeleteMessage = { msg -> viewModel.deleteMessage(msg, room) },
      onLeaveGroup = { viewModel.leaveGroup(room) },
      onDeleteChat = { viewModel.deleteChatRoom(room) },
      onDownloadMedia = viewModel::downloadMediaMessage,
      remoteStickers = remoteStickers,
      isLoadingRemoteStickers = isLoadingStickers,
      onOpenStickerPicker = viewModel::loadRemoteStickers,
      onResolveMediaFile = { msg -> viewModel.decryptMediaFile(msg) },
      highlightedMessageId = highlightedMessageId,
      highlightedSearchQuery = highlightedSearchQuery,
      onClearHighlight = viewModel::clearHighlightedMessage,
      blockedUserIds = blockedUserIds,
      peerProfile = peerProfile,
      onInspectUser = onInspectUser,
      onRetryAiPrompt = viewModel::retryLastSpeakAiPrompt,
      onDismissAiError = viewModel::dismissAiError,
      typingIndicatorLabel = typingIndicatorLabel,
      onMessageInputChanged = viewModel::onComposerTextChanged,
      initialDraft = chatDrafts[room.id].orEmpty(),
      onDraftChanged = { draft -> viewModel.updateChatDraft(room.id, draft) },
      onSendGifPreset = viewModel::sendGifPreset,
      encryptMessagesEnabled = settings.encryptMessagesEnabled,
      onSetEncryptMessagesEnabled = viewModel::setEncryptMessagesEnabled,
      availableChats = chatsList.filter { it.id != room.id },
      onReplySendMessage = { text, replyTo -> viewModel.sendReplyMessage(text, replyTo) },
      onEditMessage = { msg, newText -> viewModel.editMessage(msg, newText, room) },
      onForwardMessage = { msg, target -> viewModel.forwardMessage(msg, target, room) },
      onUpdateRoomLinks = { uname, regen, pub -> viewModel.updateRoomLinks(room, uname, regen, pub) },
      onStartCall = { peer, isVideo -> viewModel.startCallWith(peer, isVideo) },
      sendByEnter = settings.sendByEnter,
      globalFontScale = settings.messageFontScale,
      directContactUids = directContactUids,
      viewerSharesLastSeen = viewerSharesLastSeen,
      installedStickerPackIds = installedStickerPackIds,
      customStickerPacks = customStickerPacks,
      favoriteCustomStickers = favoriteCustomStickers,
      onToggleFavoriteCustomSticker = viewModel::toggleFavoriteCustomSticker,
      onCustomStickerSelected = viewModel::sendCustomSticker,
      onSaveLottieToPack = viewModel::saveQuickLottieToMyPack,
      onOpenStickerManager = onOpenStickerManager,
      defaultWallpaperTheme = settings.defaultWallpaperTheme,
      defaultWallpaperPattern = settings.defaultWallpaperPattern,
      defaultBubbleAccent = settings.defaultBubbleAccent,
      quickReactionEmoji = settings.quickReactionEmoji,
      animatedAvatarsEnabled = settings.animatedAvatarsEnabled && settings.uiAnimationsEnabled,
      autoPlayGifs = settings.autoPlayGifs,
      hapticFeedbackEnabled = settings.hapticFeedbackEnabled,
      showTimestampsSeconds = settings.showTimestampsSeconds,
      linkPreviewsEnabled = settings.linkPreviewsEnabled,
      onUpdateChatCustomizationDetails = { wp, pat, op, trans, acc, sh, fs ->
        viewModel.updateChatCustomization(room.id, wp, acc, sh, fs, pat, op, trans)
      },
      scheduledMessages = scheduledMessages.filter { it.chatId == room.id },
      onScheduleMessage = { txt, atMs -> viewModel.scheduleMessage(room, txt, atMs) },
      onCancelScheduledMessage = viewModel::cancelScheduledMessage,
      onSendScheduledMessageNow = viewModel::sendScheduledMessageNow,
      isBiometricallyLocked = isRoomLocked,
      isBiometricUnlockedThisSession = isRoomUnlocked,
      onUnlockChatBiometric = {
        NovaBiometricManager.authenticate(
          context = context,
          title = "Доступ к чату",
          subtitle = "Подтвердите личность для открытия переписки",
          negativeButtonText = "Отмена",
          allowDeviceCredentialFallback = true,
          onSuccess = { viewModel.markChatBiometricUnlocked(room.id) },
          onError = { _, _ -> },
        )
      },
      onToggleChatBiometricLock = { want -> viewModel.setChatBiometricLocked(room.id, want) },
      onBuildExportContent = { asJson ->
        viewModel.buildChatHistoryExport(room, currentMessagesList, asJson)
      },
      onExportToUri = viewModel::writeExportToUri,
      onBuildEncryptedArchiveZip = { pwd ->
        viewModel.buildEncryptedChatArchiveZip(room, currentMessagesList, pwd)
      },
      onExportBytesToUri = viewModel::writeExportBytesToUri,
      storageStickerPacks = storageStickerPacksList,
      installedStoragePackIds = installedStoragePackIds,
      storagePacksError = storagePacksError,
      onRetryLoadStoragePacks = { viewModel.refreshStorageStickerPacks(true) },
      onUpdateChatCustomizationRaw = { rawWp, pat, op, trans, acc, sh, fs ->
        viewModel.updateChatCustomizationRaw(room.id, rawWp, acc, sh, fs, pat, op, trans)
      },
      onShareStickerPackInChat = { payload -> viewModel.shareStickerPackToChat(room, payload) },
      onInstallSharedStickerPack = viewModel::installSharedStickerPack,
      onSendPollExpanded = { q, opts, multi, anon, quizIdx, expl ->
        viewModel.sendPoll(q, opts, multi, anon, quizIdx, expl)
      },
      onRetractPollVote = viewModel::retractPollVote,
      onTogglePollClosed = viewModel::togglePollClosed,
      onExportPdfToUri = { uri -> viewModel.exportChatHistoryPdfToUri(uri, room, currentMessagesList) },
      selfDestructSec = selectedChatSelfDestructSec,
      onSetSelfDestructSec = viewModel::setSelectedChatSelfDestructSec,
      defaultBubbleShape = settings.defaultBubbleShape,
      defaultWallpaperRaw = settings.defaultWallpaperRaw,
      defaultWallpaperImagePath = settings.defaultWallpaperImagePath,
      defaultWallpaperDimPercent = settings.defaultWallpaperDimPercent,
      defaultBubbleTransparency = settings.defaultBubbleTransparency,
      chatCustomWallpaperImagePath = chatWallpaperImages[room.id].orEmpty(),
      onPickChatWallpaperImage = { uri, pat, op, trans, acc, sh, fs ->
        viewModel.setChatWallpaperImageFromUri(room.id, uri, pat, op, trans, acc, sh, fs)
      },
      onClearChatWallpaperImage = { viewModel.clearChatWallpaperImage(room.id) },
      onSetWallpaperDimPercent = viewModel::setDefaultWallpaperDimPercent,
      peerAlias = peerUid?.let { directAliases[it].orEmpty() }.orEmpty(),
      peerNote = peerUid?.let { peerNotes[it].orEmpty() }.orEmpty(),
      myPublicKey = myPublicKey,
      isPinned = room.id in pinnedChatIds,
      isArchived = roomPrefs?.archived == true,
      onSavePeerAlias = { alias -> if (peerUid != null) viewModel.setDirectContactAlias(peerUid, alias) },
      onSavePeerNote = { note -> if (peerUid != null) viewModel.setPeerNote(peerUid, note) },
      onTogglePinChat = { viewModel.toggleChatPin(room.id) },
      onToggleArchiveChat = { viewModel.toggleChatArchive(room.id) },
      onOpenPeerQr = { onOpenQrSheet(false) },
      activeMusicTrackId = musicPlayerState.activeTrack?.id,
      isMusicPlaying = musicPlayerState.isPlaying,
      musicProgressFraction = musicProgress,
      onPlayChatAudioMessage = viewModel::playChatAudioMessage,
      bubbleCornerRadiusDp = settings.defaultBubbleCornerRadiusDp,
      bubbleTailStyle = settings.defaultBubbleTailStyle,
      bubbleGradientAngleDeg = settings.defaultBubbleGradientAngleDeg,
      activeGroupCall = activeGroupCallsByChatId[room.id],
      onStartOrJoinGroupCall = { viewModel.startOrJoinGroupCall(room) },
      onOpenActiveGroupCall = onExpandActiveCall,
      onInviteToGroupCall = activeGroupCallsByChatId[room.id]?.let { liveCall ->
        { onInviteToGroupCall(liveCall) }
      },
      secretScreenProtectionEnabled = settings.secretChatScreenProtection,
      onBurnSecretMessages = { viewModel.burnSecretMessagesInChat(room) },
      recentGifIds = recentGifIds,
      currentAppFont = settings.appFont,
      onSelectAppFont = viewModel::setAppFont,
      chatGamesById = chatGamesById,
      miniGameBestScores = miniGameBestScores,
      onPersistMiniGameBestScore = viewModel::recordMiniGameScore,
      onLaunchChatGame = viewModel::launchChatGame,
      onJoinChatGame = viewModel::joinChatGame,
      onPlayTicTacToeCell = viewModel::playTicTacToeCell,
      onPlayConnect4Column = viewModel::playConnect4Column,
      onPlayNimMove = viewModel::playNimMove,
      onPlayRpsChoice = viewModel::playRpsChoice,
      onRollDiceDuel = viewModel::rollDiceDuel,
      onRematchChatGame = viewModel::rematchChatGame,
      onShareSoloGameScore = viewModel::shareSoloGameScoreInChat,
      isNetworkAvailable = isNetworkAvailable,
      onRefreshNetworkStatus = viewModel::refreshNetworkStatus,
      translationLanguage = settings.translationLanguage,
      voiceTranscriptionLanguage = settings.voiceTranscriptionLanguage,
      autoTranslateIncomingMessages = settings.autoTranslateIncomingMessages,
      translatedMessages = translatedMessages,
      translatingMessageIds = translatingMessageIds,
      voiceTranscriptEntries = voiceTranscriptEntries,
      onTranslateMessage = viewModel::translateIncomingMessage,
      onToggleMessageTranslation = viewModel::toggleMessageTranslationExpanded,
      onSetTranslationLanguage = viewModel::setTranslationLanguage,
      onSetVoiceTranscriptionLanguage = viewModel::setVoiceTranscriptionLanguage,
      onTranscribeVoiceWithLanguage = viewModel::transcribeVoiceMessageWithLanguage,
      onSetAutoTranslateIncomingMessages = viewModel::setAutoTranslateIncomingMessages,
      modifier = roomMod,
    )
  }

  val renderChatsList: @Composable (Modifier) -> Unit = { listMod ->
    ChatsHomeScreen(
      currentUserId = currentUserId,
      myProfile = myProfile,
      chatsState = chatsState,
      directoryState = directoryState,
      extraPeerMap = directoryMap,
      chatPrefs = chatPrefs,
      chatDrafts = chatDrafts,
      selectedChatId = selectedChat?.id,
      selectedTab = chatFilterTab,
      onSelectTab = viewModel::setChatFilterTab,
      searchQuery = searchQuery,
      globalSearchResults = globalSearchResults,
      effectiveAppMode = effectiveAppMode,
      isPasswordVerified = isPasswordVerified,
      blockedUserIds = blockedUserIds,
      activeStatuses = activeStatuses,
      isNetworkAvailable = isNetworkAvailable,
      onRefreshNetworkStatus = viewModel::refreshNetworkStatus,
      onSearchQueryChange = viewModel::setSearchQuery,
      onSelectChat = { room ->
        onOpenWithBiometricGate(room) { viewModel.selectChat(room) }
      },
      onOpenMessageResult = { room, msgId ->
        onOpenWithBiometricGate(room) { viewModel.openChatAtMessage(room, msgId) }
      },
      onOpenDirectWith = { peer -> viewModel.openDirectChatWith(peer) {} },
      onOpenSavedNotes = { viewModel.openSavedNotesChat() },
      onInspectUser = onInspectUser,
      onOpenStatusStory = { story -> onOpenStoryGroup(activeStatuses, story) },
      onOpenAddStatus = onOpenAddStatus,
      onSwitchAppMode = { _ -> onSwitchToConsole() },
      onCreateGroupOrChannel = { type, title, desc, members, pub, preset, uname ->
        viewModel.createGroupOrChannel(type, title, desc, members, pub, preset, uname) {}
      },
      onJoinByLinkOrUsername = { raw -> viewModel.joinChatByLinkOrUsername(raw) {} },
      onOpenFeatures = onOpenFeatures,
      onOpenProfile = onSwitchToProfile,
      onFindAndOpenByNovaId = { id -> viewModel.findAndOpenDirectByNovaId(id) {} },
      onDeleteChat = { room -> viewModel.deleteChatRoom(room) },
      onLeaveChat = { room -> viewModel.leaveGroup(room) },
      onToggleArchiveChat = { room -> viewModel.toggleChatArchive(room.id) },
      onToggleMuteChat = { room -> viewModel.toggleChatMute(room.id) },
      pinnedChatIds = pinnedChatIds,
      directContactUids = directContactUids,
      viewerSharesLastSeen = viewerSharesLastSeen,
      onTogglePinChat = { room -> viewModel.toggleChatPin(room.id) },
      animatedAvatarsEnabled = settings.animatedAvatarsEnabled && settings.uiAnimationsEnabled,
      chatFolders = chatFolders,
      selectedFolderId = selectedFolderId,
      onSelectFolder = viewModel::selectFolder,
      onSaveFolder = viewModel::saveChatFolder,
      onDeleteFolder = viewModel::deleteChatFolder,
      onToggleChatInFolder = viewModel::toggleChatInFolder,
      lockedChatIds = lockedChatIds,
      sessionUnlockedChatIds = sessionUnlockedChatIds,
      onToggleChatBiometricLock = onToggleChatBiometricLockWithAuth,
      availableAppUpdate = visibleAppUpdate,
      onOpenUpdateDetails = onOpenUpdateDetails,
      onDismissUpdateBanner = viewModel::dismissUpdateBanner,
      onOpenQrContactSheet = onOpenQrSheet,
      directAliases = directAliases,
      peerNotes = peerNotes,
      onOpenStoryGroup = onOpenStoryGroup,
      onOpenMusicPlayer = onSwitchToPlayer,
      isMusicPlaying = musicPlayerState.isPlaying,
      isDndActive = isDndActive,
      showStoriesStrip = settings.showStoriesStrip,
      onOpenNotificationCalibration = onOpenNotificationCalibration,
      searchFilterCategory = searchFilterCategory,
      onSelectSearchFilter = viewModel::setSearchFilterCategory,
      recentSearches = recentSearches,
      onUseRecentSearch = viewModel::setSearchQuery,
      onRemoveRecentSearch = viewModel::removeRecentSearch,
      onClearRecentSearches = viewModel::clearRecentSearches,
      onRecordSearchQuery = viewModel::recordSearchQuery,
      onRefreshChats = viewModel::refreshSessionOnEnter,
      minimalMode = false,
      modifier = listMod,
    )
  }

  if (useSplitPane) {
    val density = LocalDensity.current
    val desktopCopy = rememberNovaDesktopCopy()
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
      val canShowInspector = maxWidth >= 820.dp
      val resolvedListWidthDp = desktopListPaneWidthDp.coerceIn(
        minimumValue = 256f,
        maximumValue = (maxWidth.value * 0.44f).coerceAtLeast(280f).coerceAtMost(440f),
      )
      val inspectorWidth = if (maxWidth >= 1180.dp) 316.dp else 284.dp

      Row(modifier = Modifier.fillMaxSize()) {
        renderChatsList(
          Modifier
            .width(resolvedListWidthDp.dp)
            .fillMaxHeight(),
        )
        DesktopVerticalResizeHandle(
          onDragDeltaPx = { deltaPx ->
            val deltaDp = with(density) { deltaPx.toDp().value }
            onResizeDesktopListPane(desktopListPaneWidthDp + deltaDp)
          },
        )
        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          if (selectedChat != null) {
            renderRoom(selectedChat, false, Modifier.fillMaxSize())
            if (canShowInspector && !isDesktopInspectorVisible) {
              Surface(
                shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                tonalElevation = 4.dp,
                modifier = Modifier
                  .align(Alignment.CenterEnd)
                  .padding(top = 8.dp),
              ) {
                IconButton(
                  onClick = { onSetDesktopInspectorVisible(true) },
                  modifier = Modifier.testTag("desktop_inspector_open_button"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.AccountCircle,
                    contentDescription = desktopCopy.inspectorShow,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          } else {
            DesktopChatWelcomePane(
              onOpenSavedNotes = { viewModel.openSavedNotesChat() },
              onOpenQrSheet = { onOpenQrSheet(false) },
              onOpenShortcuts = onOpenDesktopShortcuts,
              onFocusSearch = {
                viewModel.setSearchQuery(searchQuery)
              },
              modifier = Modifier.fillMaxSize(),
            )
          }
        }
        if (selectedChat != null && canShowInspector && isDesktopInspectorVisible) {
          val peerUid = if (selectedChat.parsedType == ChatType.DIRECT) {
            selectedChat.memberUids.firstOrNull { it != currentUserId }
          } else {
            null
          }
          val peerProfile = peerUid?.let { directoryMap[it] }
          val roomPrefs = chatPrefs[selectedChat.id]
          VerticalDivider(
            thickness = 0.75.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
          )
          DesktopChatInspectorPane(
            room = selectedChat,
            peerProfile = peerProfile,
            messages = currentMessagesList.map { it.raw },
            isMuted = roomPrefs?.muted == true,
            isPinned = selectedChat.id in pinnedChatIds,
            isArchived = roomPrefs?.archived == true,
            animatedAvatarsEnabled = settings.animatedAvatarsEnabled && settings.uiAnimationsEnabled,
            onStartCall = { peer, isVideo -> viewModel.startCallWith(peer, isVideo) },
            onToggleMute = { viewModel.toggleChatMute(selectedChat.id) },
            onTogglePin = { viewModel.toggleChatPin(selectedChat.id) },
            onToggleArchive = { viewModel.toggleChatArchive(selectedChat.id) },
            onInspectPeer = peerProfile?.let { peer -> ({ onInspectUser(peer) }) },
            onClose = { onSetDesktopInspectorVisible(false) },
            modifier = Modifier.width(inspectorWidth),
          )
        }
      }
    }
  } else {
    val lastOpenRoom = remember { mutableStateOf<ChatRoom?>(null) }
    if (selectedChat != null) {
      lastOpenRoom.value = selectedChat
    }
    AnimatedContent(
      targetState = selectedChat?.id,
      transitionSpec = {
        val enteringRoom = targetState != null
        if (enteringRoom) {
          fadeIn(tween(180)) togetherWith fadeOut(tween(120))
        } else {
          fadeIn(tween(150)) togetherWith fadeOut(tween(120))
        }
      },
      label = "compact_chat_room_transition",
      modifier = modifier.fillMaxSize(),
    ) { roomId ->
      if (roomId != null) {
        val activeRoom = selectedChat?.takeIf { it.id == roomId }
          ?: chatsList.firstOrNull { it.id == roomId }
          ?: lastOpenRoom.value?.takeIf { it.id == roomId }
        if (activeRoom != null) {
          renderRoom(activeRoom, true, Modifier.fillMaxSize())
        } else {
          renderChatsList(Modifier.fillMaxSize())
        }
      } else {
        renderChatsList(Modifier.fillMaxSize())
      }
    }
  }
}

