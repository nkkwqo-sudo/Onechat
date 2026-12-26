package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.credentials.CredentialManager
import com.example.data.model.AVATAR_PRESETS
import com.example.data.model.AvatarAnimationStyle
import com.example.data.model.DeviceAccountRecord
import com.example.data.model.DirectoryProfile
import com.example.data.model.LocalNovaStrings
import com.example.data.model.NovaChatLinks
import com.example.data.model.PROFILE_BANNER_PRESETS
import com.example.data.model.PROFILE_INTEREST_TAGS
import com.example.data.model.PROFILE_ROLE_SUGGESTIONS
import com.example.data.model.PROFILE_STATUS_MOODS
import com.example.data.model.PrivacyAudience
import com.example.data.model.UserStatus
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.LinearProgressIndicator
import com.example.security.NovaQrContactCodec
import com.example.ui.components.LocalNovaLiquidGlassEnabled
import com.example.ui.components.NovaAvatar
import com.example.ui.components.ProfileListeningCard
import com.example.ui.components.StatusIndicatorDot
import com.example.ui.components.UserQuickActionsSheet
import com.example.ui.components.isNovaDarkSurface
import com.example.ui.components.novaGlassAmbientBackground
import com.example.ui.components.novaLiquidGlassSheen
import com.example.ui.components.rememberLiquidGlassBorder
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaMotion
import com.example.ui.theme.staggeredReveal
import com.example.data.local.NovaStatusMoodStore
import com.example.data.local.StatusMoodExpiryPreset
import com.example.data.local.StatusMoodExpiryState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileAndIdScreen(
  profile: DirectoryProfile?,
  isUploadingAvatar: Boolean,
  onSelectStatus: (UserStatus) -> Unit,
  onSaveProfile: (String, String) -> Unit,
  onSaveCustomStatus: (String) -> Unit = {},
  onOpenAddStatusStory: () -> Unit = {},
  onSelectPreset: (String) -> Unit,
  onUploadAvatarUri: (Uri) -> Unit,
  onSaveExtendedProfile: (
    displayName: String,
    bio: String,
    username: String,
    bannerPreset: String,
    discoverable: Boolean,
  ) -> Unit = { name, bio, _, _, _ -> onSaveProfile(name, bio) },
  onSelectBannerPreset: (String) -> Unit = {},
  onToggleDiscoverable: (Boolean) -> Unit = {},
  onClearAvatarPhoto: () -> Unit = {},
  deviceAccounts: List<DeviceAccountRecord> = emptyList(),
  currentUserId: String = "",
  currentGoogleEmail: String = "",
  isGoogleEmailBound: Boolean = false,
  onBindGoogleEmail: (String) -> Unit = {},
  onPrepareGoogleLink: suspend () -> Unit = {},
  onCancelGoogleLink: suspend () -> Unit = {},
  onSaveLocalCredentials: (String, String) -> Unit = { _, _ -> },
  onSwitchToAccount: (DeviceAccountRecord) -> Unit = {},
  onVerifyAccountPassword: suspend (String, String) -> Boolean = { _, _ -> false },
  onAddOrSwitchAccount: () -> Unit = {},
  onRemoveDeviceAccount: (String) -> Unit = {},
  isDeletingAccount: Boolean = false,
  onDeleteAccount: () -> Unit = {},
  animatedAvatarsEnabled: Boolean = true,
  onSelectAvatarAnimation: (AvatarAnimationStyle) -> Unit = {},
  onSaveProfileExtras: (roleBadge: String, profileLink: String) -> Unit = { _, _ -> },
  lastSeenVisibility: PrivacyAudience = PrivacyAudience.EVERYONE,
  groupInvitePolicy: PrivacyAudience = PrivacyAudience.EVERYONE,
  onSetLastSeenVisibility: (PrivacyAudience) -> Unit = {},
  onSetGroupInvitePolicy: (PrivacyAudience) -> Unit = {},
  onEnableEveryonePermissions: () -> Unit = {},
  onSaveFullExtendedProfile: ((
    displayName: String,
    bio: String,
    username: String,
    bannerPreset: String,
    discoverable: Boolean,
    roleBadge: String,
    profileLink: String,
    customStatus: String,
    avatarAnimation: AvatarAnimationStyle,
    lastSeenVisibility: PrivacyAudience,
    groupInvitePolicy: PrivacyAudience,
    city: String,
    birthday: String,
  ) -> Unit)? = null,
  onOpenMyQr: () -> Unit = {},
  onOpenQrScanner: () -> Unit = {},
  profileInterests: List<String> = emptyList(),
  onUpdateProfileInterests: (List<String>) -> Unit = {},
  chatsCount: Int = 0,
  miniGamesTotalScore: Int = 0,
  shareListeningStatus: Boolean = true,
  isMusicPlaying: Boolean = true,
  showMusicFeature: Boolean = true,
  onToggleShareListening: (Boolean) -> Unit = {},
  onOpenMusicPlayer: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val uiStrings = LocalNovaStrings.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember { CredentialManager.create(context) }

  var nameInput by remember(currentUserId, profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
  var bioInput by remember(currentUserId, profile?.bio) { mutableStateOf(profile?.bio.orEmpty()) }
  var usernameInput by remember(currentUserId, profile?.username) { mutableStateOf(profile?.username.orEmpty()) }
  var bannerPresetInput by remember(currentUserId) {
    mutableStateOf(profile?.bannerPreset?.ifBlank { "nova_cyan" } ?: "nova_cyan")
  }
  LaunchedEffect(currentUserId, profile?.bannerPreset) {
    val incomingBanner = profile?.bannerPreset?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
    if (bannerPresetInput != incomingBanner) {
      bannerPresetInput = incomingBanner
    }
  }
  var roleBadgeInput by remember(currentUserId, profile?.roleBadge) { mutableStateOf(profile?.roleBadge.orEmpty()) }
  var profileLinkInput by remember(currentUserId, profile?.profileLink) { mutableStateOf(profile?.profileLink.orEmpty()) }
  var avatarAnimInput by remember(currentUserId) {
    mutableStateOf(profile?.parsedAvatarAnimation ?: AvatarAnimationStyle.NONE)
  }
  LaunchedEffect(currentUserId, profile?.avatarAnimation, profile?.avatarPreset) {
    val p = profile ?: return@LaunchedEffect
    if (p.avatarAnimation.isNotBlank() || avatarAnimInput == AvatarAnimationStyle.NONE) {
      avatarAnimInput = p.parsedAvatarAnimation
    }
  }
  var discoverableInput by remember(currentUserId, profile?.discoverable) {
    mutableStateOf(profile?.discoverable ?: true)
  }
  var lastSeenInput by remember(currentUserId, lastSeenVisibility, profile?.lastSeenVisibility) {
    mutableStateOf(
      profile?.lastSeenVisibility?.takeIf { it.isNotBlank() }?.let { PrivacyAudience.fromRaw(it) }
        ?: lastSeenVisibility,
    )
  }
  var groupInviteInput by remember(currentUserId, groupInvitePolicy, profile?.groupInvitePolicy) {
    mutableStateOf(
      profile?.groupInvitePolicy?.takeIf { it.isNotBlank() }?.let { PrivacyAudience.fromRaw(it) }
        ?: groupInvitePolicy,
    )
  }
  var customStatusInput by remember(currentUserId, profile?.customStatus) { mutableStateOf(profile?.customStatus.orEmpty()) }
  val profileExtrasPrefs = remember(context) {
    context.applicationContext.getSharedPreferences("nova_profile_extras", android.content.Context.MODE_PRIVATE)
  }
  var availabilityNote by remember(currentUserId) {
    mutableStateOf(profileExtrasPrefs.getString("availability_$currentUserId", "").orEmpty())
  }
  var copiedProfileLink by remember(currentUserId) { mutableStateOf(false) }
  fun setAvailabilityNote(note: String) {
    availabilityNote = note
    profileExtrasPrefs.edit().putString("availability_$currentUserId", note).apply()
  }
  val statusMoodStore = remember(context) { NovaStatusMoodStore(context.applicationContext) }
  var moodExpiryState by remember(currentUserId) { mutableStateOf(StatusMoodExpiryState()) }
  var selectedMoodPreset by remember(currentUserId) { mutableStateOf(StatusMoodExpiryPreset.FOUR_HOURS) }
  var moodClockMs by remember { mutableStateOf(System.currentTimeMillis()) }

  LaunchedEffect(statusMoodStore, currentUserId) {
    val loaded = withContext(Dispatchers.IO) { statusMoodStore.load(currentUserId) }
    moodExpiryState = loaded
    if (loaded.expiresAtMs != null) {
      selectedMoodPreset = loaded.preset
    }
    if (loaded.isExpired(System.currentTimeMillis()) && !profile?.customStatus.isNullOrBlank()) {
      moodExpiryState = withContext(Dispatchers.IO) { statusMoodStore.clear(currentUserId) }
      customStatusInput = ""
      onSaveCustomStatus("")
    }
  }

  LaunchedEffect(moodExpiryState.expiresAtMs, currentUserId, profile?.customStatus) {
    val exp = moodExpiryState.expiresAtMs ?: return@LaunchedEffect
    while (true) {
      val now = System.currentTimeMillis()
      moodClockMs = now
      if (now >= exp) {
        moodExpiryState = withContext(Dispatchers.IO) { statusMoodStore.clear(currentUserId) }
        customStatusInput = ""
        onSaveCustomStatus("")
        break
      }
      delay(30_000L)
    }
  }

  val moodRemainingLabel = remember(moodExpiryState, moodClockMs, profile?.customStatus) {
    if (profile?.customStatus.isNullOrBlank()) null else moodExpiryState.remainingLabelRu(moodClockMs)
  }

  fun saveCustomStatusWithExpiry(text: String, preset: StatusMoodExpiryPreset = selectedMoodPreset) {
    val clean = text.trim()
    onSaveCustomStatus(clean)
    scope.launch {
      moodExpiryState = withContext(Dispatchers.IO) {
        if (clean.isEmpty()) statusMoodStore.clear(currentUserId)
        else statusMoodStore.save(currentUserId, preset, System.currentTimeMillis())
      }
      moodClockMs = System.currentTimeMillis()
    }
  }

  var cityInput by remember(currentUserId, profile?.city) { mutableStateOf(profile?.city.orEmpty()) }
  var birthdayInput by remember(currentUserId, profile?.birthday) { mutableStateOf(profile?.birthday.orEmpty()) }
  var profileFormError by remember(currentUserId) { mutableStateOf<String?>(null) }
  var showEditProfileDialog by remember(currentUserId) { mutableStateOf(false) }
  var showSelfPeerPreview by remember(currentUserId) { mutableStateOf(false) }

  val isEveryonePermEnabled = discoverableInput &&
    lastSeenInput == PrivacyAudience.EVERYONE &&
    groupInviteInput == PrivacyAudience.EVERYONE

  fun commitFullExtendedProfile(closeDialogOnSuccess: Boolean = false) {
    val cleanName = nameInput.trim()
    if (cleanName.isBlank()) {
      profileFormError = "Отображаемое имя не может быть пустым"
      return
    }
    if (!NovaChatLinks.isValidUsername(usernameInput, allowEmpty = true)) {
      profileFormError = "Юзернейм должен содержать 3–32 символа: a-z, 0-9 и _"
      return
    }
    profileFormError = null
    if (onSaveFullExtendedProfile != null) {
      onSaveFullExtendedProfile(
        cleanName,
        bioInput.trim(),
        usernameInput.trim(),
        bannerPresetInput,
        discoverableInput,
        roleBadgeInput.trim(),
        profileLinkInput.trim(),
        customStatusInput.trim(),
        avatarAnimInput,
        lastSeenInput,
        groupInviteInput,
        cityInput.trim(),
        birthdayInput.trim(),
      )
    } else {
      onSaveExtendedProfile(
        cleanName,
        bioInput.trim(),
        usernameInput.trim(),
        bannerPresetInput,
        discoverableInput,
      )
      onSaveCustomStatus(customStatusInput.trim())
      onSaveProfileExtras(roleBadgeInput.trim(), profileLinkInput.trim())
    }
    if (closeDialogOnSuccess) {
      showEditProfileDialog = false
    }
  }

  val myAccountRecord = remember(deviceAccounts, currentUserId) {
    deviceAccounts.firstOrNull { it.uid == currentUserId }
  }
  var idLoginInput by remember(currentUserId, myAccountRecord?.login, profile?.displayName) {
    mutableStateOf(myAccountRecord?.login?.ifBlank { profile?.displayName.orEmpty() } ?: "")
  }
  var idPasswordInput by remember(currentUserId) { mutableStateOf("") }
  var showIdPassword by remember(currentUserId) { mutableStateOf(false) }

  var isBindingGoogle by remember(currentUserId) { mutableStateOf(false) }
  var bindGoogleError by remember(currentUserId) { mutableStateOf<String?>(null) }
  var pendingSwitchAccount by remember(currentUserId) { mutableStateOf<DeviceAccountRecord?>(null) }

  var showShareProfileDialog by remember(currentUserId) { mutableStateOf(false) }
  var showDeleteAccountDialog by remember(currentUserId) { mutableStateOf(false) }
  var copiedId by remember(currentUserId) { mutableStateOf(false) }
  var copiedShareLink by remember(currentUserId) { mutableStateOf(false) }
  val clipboardManager = LocalClipboardManager.current

  val activeBanner = remember(bannerPresetInput) {
    PROFILE_BANNER_PRESETS.firstOrNull { it.id == bannerPresetInput } ?: PROFILE_BANNER_PRESETS.first()
  }
  val bannerStartColor by animateColorAsState(
    targetValue = Color(activeBanner.startHex),
    animationSpec = tween(320),
    label = "profile_banner_start",
  )
  val bannerEndColor by animateColorAsState(
    targetValue = Color(activeBanner.endHex),
    animationSpec = tween(320),
    label = "profile_banner_end",
  )

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onUploadAvatarUri(uri)
    }
  }

  val profileListState = rememberLazyListState()
  val showProfileScrollToTop by remember { derivedStateOf { profileListState.firstVisibleItemIndex > 2 } }
  val liquidGlass = LocalNovaLiquidGlassEnabled.current
  val isDark = isNovaDarkSurface()

  Scaffold(
    modifier = modifier.then(
      if (liquidGlass) {
        Modifier.novaGlassAmbientBackground(0.18f, 0.13f, 0.10f)
      } else {
        Modifier
      },
    ),
    containerColor = if (liquidGlass) Color.Transparent else MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        modifier = if (liquidGlass) {
          Modifier.novaLiquidGlassSheen(intensity = 0.7f)
        } else {
          Modifier
        },
        title = { Text(uiStrings.profileTitle, fontWeight = FontWeight.Bold) },
        actions = {
          AnimatedVisibility(visible = showProfileScrollToTop) {
            FilledTonalButton(
              onClick = { scope.launch { profileListState.animateScrollToItem(0) } },
              shape = CircleShape,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier
                .padding(end = 8.dp)
                .height(48.dp)
                .testTag("profile_scroll_to_top_button"),
            ) {
              Icon(Icons.Filled.KeyboardArrowUp, contentDescription = uiStrings.scrollToTopLabel, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(uiStrings.scrollToTopLabel)
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = if (liquidGlass) {
            MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.28f else 0.46f)
          } else {
            MaterialTheme.colorScheme.surface
          },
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
      val contentMaxWidth = if (maxWidth >= 700.dp) 820.dp else 680.dp
      val horizontalPad = if (maxWidth >= 600.dp) 20.dp else 14.dp
      LazyColumn(
        state = profileListState,
        modifier = Modifier
          .widthIn(max = contentMaxWidth)
          .fillMaxSize()
          .testTag("profile_list"),
        contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Avatar, Banner & Photo Picker Card (VK ID style)
        item(key = "profile_header_card", contentType = "profile_header") {
          Card(
            shape = RoundedCornerShape(20.dp),
            border = if (liquidGlass) rememberLiquidGlassBorder(highlighted = true, width = 0.75.dp) else null,
            colors = CardDefaults.cardColors(
              containerColor = if (liquidGlass) {
                MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.34f else 0.52f)
              } else {
                MaterialTheme.colorScheme.surface
              },
            ),
            modifier = Modifier
              .animateItem()
              .staggeredReveal(index = 0, revealKey = profile?.userId ?: "me"),
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = if (liquidGlass) Modifier.novaLiquidGlassSheen(intensity = 0.48f) else Modifier,
            ) {
              // Animated Gradient Banner Header
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(94.dp)
                  .background(
                    Brush.linearGradient(
                      listOf(bannerStartColor, bannerEndColor),
                    ),
                  )
                  .testTag("profile_banner_header"),
              ) {
                Surface(
                  color = Color.Black.copy(alpha = 0.28f),
                  shape = RoundedCornerShape(50),
                  modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                ) {
                  Text(
                    text = activeBanner.labelRu,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }

              Column(
                modifier = Modifier
                  .padding(horizontal = 18.dp)
                  .padding(bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier
                    .offset(y = (-38).dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(4.dp),
                ) {
                  NovaAvatar(
                    displayName = profile?.displayName ?: "Notechat",
                    avatarUrl = profile?.avatarUrl.orEmpty(),
                    avatarPreset = profile?.avatarPreset ?: "nova_cyan",
                    avatarAnimation = if (animatedAvatarsEnabled) avatarAnimInput else AvatarAnimationStyle.NONE,
                    status = profile?.parsedStatus ?: UserStatus.ONLINE,
                    isOnline = profile?.isActivelyOnline() ?: true,
                    animatePulse = animatedAvatarsEnabled,
                    size = 92.dp,
                  )
                  if (isUploadingAvatar) {
                    CircularProgressIndicator(modifier = Modifier.size(92.dp))
                  }
                }

                Spacer(modifier = Modifier.height(0.dp))
                Text(
                  text = profile?.displayName ?: "Пользователь Notechat",
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.offset(y = (-24).dp),
                )
                Text(
                  text = profile?.presenceLabelRu() ?: "В сети",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.offset(y = (-22).dp),
                )

                val metaBadges = buildList {
                  val cleanRole = profile?.roleBadge?.trim().orEmpty()
                  if (cleanRole.isNotBlank()) add("✦ $cleanRole")
                  val cleanUser = profile?.username?.trim().orEmpty()
                  if (cleanUser.isNotBlank()) add("@$cleanUser")
                  val cleanCustom = profile?.customStatus?.trim().orEmpty()
                  if (cleanCustom.isNotBlank()) {
                    add(
                      if (moodRemainingLabel != null) "$cleanCustom · ⏱ $moodRemainingLabel"
                      else cleanCustom,
                    )
                  }
                  val cleanCity = profile?.city?.trim().orEmpty()
                  if (cleanCity.isNotBlank()) add("📍 $cleanCity")
                  val cleanBirthday = profile?.birthday?.trim().orEmpty()
                  if (cleanBirthday.isNotBlank()) add("🎂 $cleanBirthday")
                  val cleanLink = profile?.profileLink?.trim().orEmpty()
                  if (cleanLink.isNotBlank()) add("🔗 $cleanLink")
                  if (availabilityNote.isNotBlank()) add("💬 $availabilityNote")
                }
                if (metaBadges.isNotEmpty()) {
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                      .fillMaxWidth()
                      .offset(y = (-14).dp),
                  ) {
                    metaBadges.forEach { badge ->
                      Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(50),
                      ) {
                        Text(
                          text = badge,
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                      }
                    }
                  }
                }

                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                  shape = RoundedCornerShape(50),
                  modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable {
                      val id = profile?.novaId ?: return@clickable
                      clipboardManager.setText(AnnotatedString(id))
                      copiedId = true
                    }
                    .testTag("profile_copy_nova_id"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = if (copiedId) "Скопировано: ${profile?.novaId ?: "ID-user"}" else (profile?.novaId ?: "ID-user"),
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                      imageVector = if (copiedId) Icons.Filled.Check else Icons.Filled.ContentCopy,
                      contentDescription = "Скопировать Notechat ID",
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(14.dp),
                    )
                  }
                }

                if (showMusicFeature && shareListeningStatus && profile?.hasFreshListeningTrack() == true) {
                  Spacer(modifier = Modifier.height(10.dp))
                  ProfileListeningCard(
                    title = profile.listeningTrackTitle,
                    artist = profile.listeningTrackArtist,
                    isSelf = true,
                    isPlaying = isMusicPlaying,
                    onClick = onOpenMusicPlayer,
                  )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Button(
                    onClick = { showEditProfileDialog = true },
                    modifier = Modifier
                      .weight(1f)
                      .height(48.dp)
                      .testTag("open_edit_profile_button"),
                  ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Редактировать", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }

                  FilledTonalButton(
                    onClick = {
                      copiedShareLink = false
                      showShareProfileDialog = true
                    },
                    modifier = Modifier
                      .height(48.dp)
                      .testTag("profile_share_button"),
                  ) {
                    Icon(Icons.Filled.Share, contentDescription = "Поделиться профилем", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Визитка")
                  }

                  FilledTonalIconButton(
                    onClick = onOpenMyQr,
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("profile_my_qr_button"),
                  ) {
                    Icon(Icons.Filled.QrCode2, contentDescription = "Мой QR-код контакта")
                  }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  FilledTonalButton(
                    onClick = onOpenQrScanner,
                    modifier = Modifier
                      .weight(1f)
                      .height(48.dp)
                      .testTag("profile_scan_qr_button"),
                  ) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Сканировать QR", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                  OutlinedButton(
                    onClick = { showSelfPeerPreview = true },
                    modifier = Modifier
                      .height(48.dp)
                      .testTag("profile_preview_as_peer_button"),
                  ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Глазами других", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                  onClick = {
                    photoPickerLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                  },
                  enabled = !isUploadingAvatar,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("upload_avatar_button"),
                ) {
                  Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Загрузить фото аватара")
                }

                if (profile?.avatarUrl?.isNotBlank() == true) {
                  Spacer(modifier = Modifier.height(6.dp))
                  TextButton(
                    onClick = onClearAvatarPhoto,
                    modifier = Modifier.testTag("profile_clear_avatar_button"),
                  ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Убрать загруженное фото")
                  }
                }
              }
            }
          }
        }

        // Animated Profile Completeness Progress Card
        item(key = "profile_completeness", contentType = "profile_card") {
          val completenessPct = remember(profile) { profile?.profileCompletenessPercent() ?: 25 }
          val animFraction by animateFloatAsState(
            targetValue = completenessPct / 100f,
            animationSpec = tween(420, easing = NovaMotion.EmphasizedDecelerate),
            label = "profile_completeness",
          )
          val nextHint = remember(profile) {
            when {
              profile == null -> "Заполните профиль"
              profile.username.isBlank() -> "Добавьте @username, чтобы друзья находили вас"
              profile.bio.isBlank() -> "Расскажите пару слов о себе"
              profile.city.isBlank() -> "Укажите город или регион"
              profile.birthday.isBlank() -> "Укажите дату рождения"
              profile.customStatus.isBlank() -> "Поставьте текстовый статус-настроение"
              else -> "Профиль полностью оформлен ✨"
            }
          }
          Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
              .animateItem()
              .staggeredReveal(index = 1, revealKey = profile?.userId ?: "me")
              .testTag("profile_completeness_card"),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Заполненность профиля", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                  text = "$completenessPct%",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = NovaCyan,
                )
              }
              LinearProgressIndicator(
                progress = { animFraction },
                color = NovaCyan,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(7.dp)
                  .clip(RoundedCornerShape(999.dp)),
              )
              Text(
                text = nextHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // Rich Profile Activity, Availability Mode & Quick Share Hub
        item(key = "profile_quick_hub", contentType = "profile_card") {
          val completenessPct = remember(profile) { profile?.profileCompletenessPercent() ?: 25 }
          val publicProfileUrl = remember(profile?.username, profile?.novaId) {
            val uname = profile?.username?.trim().orEmpty()
            if (uname.isNotBlank()) "https://notechat.me/@$uname"
            else "https://notechat.me/id/${profile?.novaId ?: "user"}"
          }
          val availabilityPresets = remember {
            listOf("Отвечаю сразу", "В фокусе", "Только срочно", "Отвечу вечером")
          }
          Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
              .animateItem()
              .staggeredReveal(index = 2, revealKey = profile?.userId ?: "me")
              .testTag("profile_quick_hub_card"),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainerHigh,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Text(
                      text = "$chatsCount",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = NovaCyan,
                    )
                    Text(
                      text = "Чатов",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainerHigh,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Text(
                      text = "$miniGamesTotalScore",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                      text = "Очки игр",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainerHigh,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Text(
                      text = "$completenessPct%",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = "Профиль",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable {
                    clipboardManager.setText(AnnotatedString(publicProfileUrl))
                    copiedProfileLink = true
                  }
                  .testTag("profile_copy_link_button"),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Link,
                    contentDescription = null,
                    tint = NovaCyan,
                    modifier = Modifier.size(18.dp),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = if (copiedProfileLink) "Ссылка скопирована" else "Прямая ссылка профиля",
                      style = MaterialTheme.typography.labelSmall,
                      color = if (copiedProfileLink) NovaCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                      text = publicProfileUrl,
                      style = MaterialTheme.typography.bodySmall,
                      fontWeight = FontWeight.Medium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Icon(
                    imageVector = if (copiedProfileLink) Icons.Filled.Check else Icons.Filled.ContentCopy,
                    contentDescription = "Скопировать ссылку профиля",
                    tint = NovaCyan,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }

              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = "Режим доступности",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  itemsIndexed(availabilityPresets) { idx, preset ->
                    val selected = availabilityNote == preset
                    FilterChip(
                      selected = selected,
                      onClick = { setAvailabilityNote(if (selected) "" else preset) },
                      label = { Text(preset, maxLines = 1) },
                      modifier = Modifier.testTag("profile_availability_chip_$idx"),
                    )
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Column {
                    Text(
                      text = "Показывать трек в профиле",
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.Medium,
                    )
                    Text(
                      text = if (shareListeningStatus) "Друзья видят вашу музыку" else "Скрыто от других",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Switch(
                  checked = shareListeningStatus,
                  onCheckedChange = onToggleShareListening,
                  modifier = Modifier.testTag("profile_quick_listening_switch"),
                )
              }
            }
          }
        }

        // Refined Privacy & Identity Snapshot Card
        item(key = "profile_privacy_snapshot", contentType = "profile_card") {
          PrivacySnapshotCard(
            discoverable = discoverableInput,
            lastSeenVisibility = lastSeenInput,
            groupInvitePolicy = groupInviteInput,
            onApplyOpenPreset = {
              discoverableInput = true
              lastSeenInput = PrivacyAudience.EVERYONE
              groupInviteInput = PrivacyAudience.EVERYONE
              onEnableEveryonePermissions()
            },
            onApplyPrivatePreset = {
              discoverableInput = false
              lastSeenInput = PrivacyAudience.NOBODY
              groupInviteInput = PrivacyAudience.CONTACTS
              onToggleDiscoverable(false)
              onSetLastSeenVisibility(PrivacyAudience.NOBODY)
              onSetGroupInvitePolicy(PrivacyAudience.CONTACTS)
            },
            modifier = Modifier
              .animateItem()
              .staggeredReveal(index = 2, revealKey = profile?.userId ?: "me"),
          )
        }

        // Avatar Style & Profile Banner Picker Card
        item(key = "profile_avatar_banner_picker", contentType = "profile_card") {
          Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
              .animateItem()
              .staggeredReveal(index = 2, revealKey = profile?.userId ?: "me"),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = "Стиль аватара Notechat",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(AVATAR_PRESETS) { preset ->
                  val selected = profile?.avatarPreset == preset.id && profile.avatarUrl.isBlank()
                  Box(
                    modifier = Modifier
                      .clip(CircleShape)
                      .clickable {
                        onSelectPreset(preset.id)
                        if (preset.defaultAnimation != AvatarAnimationStyle.NONE) {
                          avatarAnimInput = preset.defaultAnimation
                          onSelectAvatarAnimation(preset.defaultAnimation)
                        }
                      }
                      .testTag("avatar_preset_${preset.id}"),
                    contentAlignment = Alignment.Center,
                  ) {
                    NovaAvatar(
                      displayName = profile?.displayName ?: preset.label,
                      avatarPreset = preset.id,
                      avatarAnimation = if (animatedAvatarsEnabled) preset.defaultAnimation else AvatarAnimationStyle.NONE,
                      animatePulse = animatedAvatarsEnabled,
                      size = 50.dp,
                      showStatusBadge = false,
                    )
                    if (selected) {
                      Box(
                        modifier = Modifier
                          .size(50.dp)
                          .clip(CircleShape)
                          .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center,
                      ) {
                        Icon(Icons.Filled.Check, contentDescription = "Выбрано", tint = MaterialTheme.colorScheme.onPrimary)
                      }
                    }
                  }
                }
              }

              Text(
                text = "Анимация аватара",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("profile_avatar_anim_row"),
              ) {
                items(AvatarAnimationStyle.entries) { style ->
                  FilterChip(
                    selected = avatarAnimInput == style,
                    onClick = {
                      avatarAnimInput = style
                      onSelectAvatarAnimation(style)
                    },
                    label = { Text(style.labelRu) },
                    modifier = Modifier.testTag("profile_avatar_anim_${style.name}"),
                  )
                }
              }

              Text(
                text = "Фон шапки профиля",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                PROFILE_BANNER_PRESETS.forEach { banner ->
                  val isBannerSelected = bannerPresetInput == banner.id
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                      .clip(RoundedCornerShape(14.dp))
                      .then(
                        if (isBannerSelected) {
                          Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                        } else {
                          Modifier
                        },
                      )
                      .clickable {
                        bannerPresetInput = banner.id
                        onSelectBannerPreset(banner.id)
                      }
                      .testTag("profile_banner_preset_${banner.id}"),
                  ) {
                    Box(
                      modifier = Modifier
                        .background(Brush.linearGradient(listOf(Color(banner.startHex), Color(banner.endHex))))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = if (isBannerSelected) "✓ ${banner.labelRu}" else banner.labelRu,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // Profile Stats, Completeness & Achievements Card
        item(key = "profile_stats_achievements", contentType = "profile_card") {
          val filledSteps = listOf(
            profile?.displayName?.isNotBlank() == true,
            profile?.bio?.isNotBlank() == true,
            profile?.username?.isNotBlank() == true,
            profile?.avatarUrl?.isNotBlank() == true || profile?.avatarPreset?.isNotBlank() == true,
            profileInterests.isNotEmpty(),
          ).count { it }
          val completenessPct = (filledSteps * 20).coerceIn(20, 100)
          val animCompleteness by animateFloatAsState(
            targetValue = completenessPct / 100f,
            animationSpec = tween(320),
            label = "profile_completeness",
          )
          val gamerRank = when {
            miniGamesTotalScore >= 1500 -> "Кибер-легенда"
            miniGamesTotalScore >= 700 -> "Мастер арены"
            miniGamesTotalScore >= 250 -> "Игрок"
            else -> "Новичок"
          }
          Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.testTag("profile_stats_achievements_card"),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = NovaCyan)
                  Text(
                    text = "Статистика и достижения",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Text(
                  text = "$completenessPct%",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = NovaCyan,
                )
              }
              LinearProgressIndicator(
                progress = { animCompleteness },
                color = NovaCyan,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp)
                  .clip(RoundedCornerShape(999.dp)),
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainerHigh,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Column(modifier = Modifier.padding(10.dp)) {
                    Text("Чатов", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$chatsCount", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  }
                }
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainerHigh,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Column(modifier = Modifier.padding(10.dp)) {
                    Text("Очки игр", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$miniGamesTotalScore", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NovaCyan)
                  }
                }
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainerHigh,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1.2f),
                ) {
                  Column(modifier = Modifier.padding(10.dp)) {
                    Text("Ранг", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(gamerRank, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(16.dp))
                Text(
                  text = "Защита E2EE ECDH P-256 + AES-GCM активна",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        // Interest Tags Picker Card
        item(key = "profile_interests", contentType = "profile_card") {
          Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.testTag("profile_interests_card"),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Интересы и теги",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "${profileInterests.size} / 6",
                  style = MaterialTheme.typography.labelMedium,
                  color = NovaCyan,
                )
              }
              Text(
                text = "Выберите до 6 тем, чтобы собеседники быстрее находили общие интересы.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                PROFILE_INTEREST_TAGS.forEachIndexed { idx, tag ->
                  val selected = tag in profileInterests
                  FilterChip(
                    selected = selected,
                    onClick = {
                      val next = if (selected) {
                        profileInterests - tag
                      } else if (profileInterests.size < 6) {
                        profileInterests + tag
                      } else {
                        profileInterests
                      }
                      onUpdateProfileInterests(next)
                    },
                    label = { Text(tag, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("profile_interest_chip_$idx"),
                  )
                }
              }
            }
          }
        }

        // Bind Google Email Card ("Привяжите Google почту")
        item(key = "profile_google_bind", contentType = "profile_card") {
          Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
              containerColor =
                if (isGoogleEmailBound) MaterialTheme.colorScheme.surfaceContainer
                else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
            ),
            modifier = Modifier.testTag("profile_google_bind_card"),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = if (isGoogleEmailBound) Icons.Filled.CheckCircle else Icons.Filled.AccountCircle,
                  contentDescription = null,
                  tint = if (isGoogleEmailBound) NovaCyan else MaterialTheme.colorScheme.tertiary,
                )
                Text(
                  text = if (isGoogleEmailBound) "Google почта привязана" else "Привяжите Google почту",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
              Text(
                text = if (isGoogleEmailBound) {
                  "Привязанный аккаунт Google: ${currentGoogleEmail.ifBlank { "Активен" }}"
                } else {
                  "Нажмите кнопку ниже, чтобы выбрать ваш Google-аккаунт и привязать почту ${currentGoogleEmail.ifBlank { "" }} к профилю Notechat."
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
                    .testTag("profile_bind_google_button"),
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
                    Text(
                      text = if (currentGoogleEmail.isNotBlank()) "Привязать $currentGoogleEmail" else "Выбрать и привязать Google",
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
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

        // Credentials for "Через ID-user" + Device Multi-Account Card
        item(key = "profile_id_credentials", contentType = "profile_card") {
          Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.testTag("profile_id_credentials_card"),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = NovaCyan)
                Text(
                  text = "Вход по ID-user и паролю",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
              Text(
                text = "Задайте логин и пароль, чтобы заходить в этот профиль через вкладку «Через ID-user» (${profile?.novaId ?: "ID-user"}).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              OutlinedTextField(
                value = idLoginInput,
                onValueChange = { idLoginInput = it.take(48) },
                label = { Text("Логин (мин. 3 символа)") },
                singleLine = true,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("profile_id_login_input"),
              )
              OutlinedTextField(
                value = idPasswordInput,
                onValueChange = { idPasswordInput = it.take(64) },
                label = { Text("Пароль для входа по ID (мин. 4 символа)") },
                singleLine = true,
                visualTransformation = if (showIdPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                  IconButton(onClick = { showIdPassword = !showIdPassword }) {
                    Icon(
                      imageVector = if (showIdPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                      contentDescription = "Показать пароль",
                    )
                  }
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("profile_id_password_input"),
              )
              FilledTonalButton(
                onClick = {
                  onSaveLocalCredentials(idLoginInput, idPasswordInput)
                  idPasswordInput = ""
                },
                enabled = idLoginInput.trim().length >= 3 && idPasswordInput.length >= 4,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("profile_save_id_credentials_button"),
              ) {
                Text("Сохранить логин и пароль")
              }
            }
          }
        }

        // Multi-account management on this device
        item(key = "profile_device_accounts", contentType = "profile_card") {
          Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.testTag("profile_device_accounts_card"),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = "Аккаунты на устройстве (${deviceAccounts.size.coerceAtLeast(1)})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              deviceAccounts.forEach { acc ->
                val isCurrent = acc.uid == currentUserId
                Surface(
                  color =
                    if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .then(
                      if (!isCurrent) {
                        Modifier.clickable {
                          if (acc.passwordHash.isNotBlank()) {
                            pendingSwitchAccount = acc
                          } else {
                            onSwitchToAccount(acc)
                          }
                        }
                      } else {
                        Modifier
                      },
                    )
                    .testTag("device_account_row_${acc.uid}"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = acc.displayName.ifBlank { acc.login.ifBlank { acc.novaId } },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = buildString {
                          if (acc.novaId.isNotBlank()) append(acc.novaId)
                          if (acc.login.isNotBlank()) append(" • @${acc.login}")
                          if (isCurrent) append(" • Текущий") else append(" • Нажмите для входа")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    if (!isCurrent) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                          onClick = {
                            if (acc.passwordHash.isNotBlank()) {
                              pendingSwitchAccount = acc
                            } else {
                              onSwitchToAccount(acc)
                            }
                          },
                          modifier = Modifier.testTag("switch_device_account_${acc.uid}"),
                        ) {
                          Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = "Переключиться на аккаунт",
                            tint = MaterialTheme.colorScheme.primary,
                          )
                        }
                        IconButton(
                          onClick = { onRemoveDeviceAccount(acc.uid) },
                          modifier = Modifier.testTag("remove_device_account_${acc.uid}"),
                        ) {
                          Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Убрать аккаунт с устройства",
                            tint = MaterialTheme.colorScheme.error,
                          )
                        }
                      }
                    }
                  }
                }
              }
              OutlinedButton(
                onClick = onAddOrSwitchAccount,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("profile_add_second_account_button"),
              ) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Добавить второй аккаунт / Сменить")
              }
            }
          }
        }

        // Status Selector Card ("В сети", "Не беспокоить", "Невидимка")
        item(key = "profile_status_selector", contentType = "profile_card") {
          Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text("Статус присутствия", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              UserStatus.entries.forEach { st ->
                val isCurrent = (profile?.parsedStatus ?: UserStatus.ONLINE) == st
                Surface(
                  color =
                    if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectStatus(st) }
                    .testTag("status_option_${st.name}"),
                ) {
                  Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    StatusIndicatorDot(status = st, isOnline = true, dotSize = 14.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(st.labelRu, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                      Text(st.shortDescRu, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (isCurrent) {
                      Icon(Icons.Filled.Check, contentDescription = "Активно", tint = MaterialTheme.colorScheme.primary)
                    }
                  }
                }
              }
            }
          }
        }

        // Custom Status + Quick Mood Chips + Expiry Timer
        item(key = "profile_custom_status", contentType = "profile_card") {
          Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("Текстовый статус и настроение", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (moodRemainingLabel != null) {
                  Surface(
                    color = NovaCyan.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("status_mood_remaining_badge"),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = NovaCyan,
                        modifier = Modifier.size(13.dp),
                      )
                      Text(
                        text = moodRemainingLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = NovaCyan,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }
                }
              }
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                PROFILE_STATUS_MOODS.forEachIndexed { idx, mood ->
                  FilterChip(
                    selected = customStatusInput.trim() == mood,
                    onClick = {
                      customStatusInput = mood
                      saveCustomStatusWithExpiry(mood, selectedMoodPreset)
                    },
                    label = { Text(mood) },
                    modifier = Modifier.testTag("status_mood_chip_$idx"),
                  )
                }
              }
              Text(
                text = "Автосброс статуса через:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                StatusMoodExpiryPreset.entries.forEach { preset ->
                  FilterChip(
                    selected = selectedMoodPreset == preset,
                    onClick = {
                      selectedMoodPreset = preset
                      if (customStatusInput.trim().isNotEmpty()) {
                        saveCustomStatusWithExpiry(customStatusInput, preset)
                      }
                    },
                    label = { Text(preset.labelRu) },
                    modifier = Modifier.testTag("status_expiry_${preset.tagSuffix}"),
                  )
                }
              }
              OutlinedTextField(
                value = customStatusInput,
                onValueChange = { customStatusInput = it.take(64) },
                label = { Text("Подпись статуса (например: ⚡ На связи)") },
                singleLine = true,
                trailingIcon = if (customStatusInput.isNotEmpty()) {
                  {
                    IconButton(
                      onClick = {
                        customStatusInput = ""
                        saveCustomStatusWithExpiry("")
                      },
                      modifier = Modifier.testTag("clear_custom_status_button"),
                    ) {
                      Icon(Icons.Filled.Close, contentDescription = "Очистить статус")
                    }
                  }
                } else null,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("profile_custom_status_input"),
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = { saveCustomStatusWithExpiry(customStatusInput, selectedMoodPreset) },
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("save_custom_status_button"),
                ) {
                  Text("Сохранить статус")
                }
                Button(
                  onClick = onOpenAddStatusStory,
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("profile_add_story_button"),
                ) {
                  Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("24ч история")
                }
              }
            }
          }
        }

        // Extended Profile Info & Search Visibility
        item(key = "profile_extended_info", contentType = "profile_card") {
          Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text("Расширенные данные профиля", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it.take(80) },
                label = { Text("Отображаемое имя") },
                singleLine = true,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("profile_name_input"),
              )
              val isInlineUsernameValid = remember(usernameInput) {
                NovaChatLinks.isValidUsername(usernameInput, allowEmpty = true)
              }
              OutlinedTextField(
                value = usernameInput,
                onValueChange = { usernameInput = NovaChatLinks.sanitizeUsernameInput(it) },
                label = { Text("Юзернейм (@handle)") },
                prefix = { Text("@") },
                isError = usernameInput.isNotEmpty() && !isInlineUsernameValid,
                supportingText = {
                  Text(
                    if (usernameInput.isNotEmpty() && !isInlineUsernameValid) {
                      "3–32 символа: строчные буквы a-z, цифры и _"
                    } else {
                      "Уникальное имя: @${usernameInput.ifBlank { "username" }} (3–32 символа)"
                    },
                  )
                },
                singleLine = true,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("profile_username_input"),
              )
              OutlinedTextField(
                value = bioInput,
                onValueChange = { bioInput = it.take(240) },
                label = { Text("О себе") },
                maxLines = 3,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("profile_bio_input"),
              )

              Text(
                text = "Бейдж / роль в профиле",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                PROFILE_ROLE_SUGGESTIONS.forEachIndexed { idx, suggestion ->
                  FilterChip(
                    selected = roleBadgeInput.trim() == suggestion,
                    onClick = { roleBadgeInput = if (roleBadgeInput.trim() == suggestion) "" else suggestion },
                    label = { Text(suggestion) },
                    modifier = Modifier.testTag("profile_role_chip_$idx"),
                  )
                }
              }
              OutlinedTextField(
                value = roleBadgeInput,
                onValueChange = { roleBadgeInput = it.take(32) },
                label = { Text("Свой бейдж / специализация") },
                singleLine = true,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("profile_role_input"),
              )
              OutlinedTextField(
                value = profileLinkInput,
                onValueChange = { profileLinkInput = it.take(120) },
                label = { Text("Ссылка или канал в профиле") },
                placeholder = { Text("https://t.me/... или сайт") },
                singleLine = true,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("profile_link_input"),
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedTextField(
                  value = cityInput,
                  onValueChange = { cityInput = it.take(64) },
                  label = { Text("Город") },
                  placeholder = { Text("Москва, Алматы...") },
                  singleLine = true,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("profile_city_input"),
                )
                OutlinedTextField(
                  value = birthdayInput,
                  onValueChange = { birthdayInput = it.take(32) },
                  label = { Text("День рождения") },
                  placeholder = { Text("14 мая") },
                  singleLine = true,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("profile_birthday_input"),
                )
              }

              Surface(
                color = if (isEveryonePermEnabled) {
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                  MaterialTheme.colorScheme.surfaceContainerHigh
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("profile_everyone_permission_card"),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Разрешение для всех",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = if (isEveryonePermEnabled) {
                        "Открыто для всех: профиль в поиске, статус «был в сети» и приглашения в группы"
                      } else {
                        "Включите в одно касание, чтобы открыть профиль, статус онлайн и группы для всех"
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Switch(
                    checked = isEveryonePermEnabled,
                    onCheckedChange = { wantEveryone ->
                      if (wantEveryone) {
                        discoverableInput = true
                        lastSeenInput = PrivacyAudience.EVERYONE
                        groupInviteInput = PrivacyAudience.EVERYONE
                        onEnableEveryonePermissions()
                      } else {
                        lastSeenInput = PrivacyAudience.CONTACTS
                        groupInviteInput = PrivacyAudience.CONTACTS
                        onSetLastSeenVisibility(PrivacyAudience.CONTACTS)
                        onSetGroupInvitePolicy(PrivacyAudience.CONTACTS)
                      }
                    },
                    modifier = Modifier.testTag("profile_everyone_permission_switch"),
                  )
                }
              }

              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Показывать профиль в поиске",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                      text = if (discoverableInput) {
                        "Другие пользователи могут найти вас по имени, @handle и ID"
                      } else {
                        "Профиль скрыт из общего поиска каталога"
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Switch(
                    checked = discoverableInput,
                    onCheckedChange = { checked ->
                      discoverableInput = checked
                      onToggleDiscoverable(checked)
                    },
                    modifier = Modifier.testTag("profile_discoverable_switch"),
                  )
                }
              }

              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Показывать музыку в профиле",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                      text = if (shareListeningStatus) {
                        "Другие пользователи видят трек, который сейчас играет у вас"
                      } else {
                        "Текущий трек скрыт от других пользователей"
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Switch(
                    checked = shareListeningStatus,
                    onCheckedChange = onToggleShareListening,
                    modifier = Modifier.testTag("profile_share_listening_switch"),
                  )
                }
              }

              Text(
                text = "Кто видит статус «был в сети»",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                PrivacyAudience.entries.forEachIndexed { idx, audience ->
                  SegmentedButton(
                    selected = lastSeenInput == audience,
                    onClick = {
                      lastSeenInput = audience
                      onSetLastSeenVisibility(audience)
                    },
                    shape = SegmentedButtonDefaults.itemShape(idx, PrivacyAudience.entries.size),
                    modifier = Modifier.testTag("profile_last_seen_${audience.name}"),
                  ) {
                    Text(audience.labelRu, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }

              Text(
                text = "Кто может добавлять в группы",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                PrivacyAudience.entries.forEachIndexed { idx, audience ->
                  SegmentedButton(
                    selected = groupInviteInput == audience,
                    onClick = {
                      groupInviteInput = audience
                      onSetGroupInvitePolicy(audience)
                    },
                    shape = SegmentedButtonDefaults.itemShape(idx, PrivacyAudience.entries.size),
                    modifier = Modifier.testTag("profile_group_invite_${audience.name}"),
                  ) {
                    Text(audience.labelRu, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }

              profileFormError?.let { err ->
                Text(
                  text = err,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.error,
                  modifier = Modifier.testTag("profile_form_error_text"),
                )
              }

              val isInlineFormValid = nameInput.isNotBlank() && NovaChatLinks.isValidUsername(usernameInput, allowEmpty = true)
              Button(
                onClick = { commitFullExtendedProfile(closeDialogOnSuccess = false) },
                enabled = isInlineFormValid,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("save_profile_button"),
              ) {
                Text("Сохранить профиль")
              }
            }
          }
        }

        // Account Management / Account Deletion
        item(key = "profile_account_deletion", contentType = "profile_card") {
          Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text("Управление аккаунтом", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(
                text = "Удаление аккаунта сотрёт профиль ${profile?.novaId ?: "ID-user"}, настройки, ключи E2EE и учётную запись.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Button(
                onClick = { showDeleteAccountDialog = true },
                enabled = !isDeletingAccount,
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.errorContainer,
                  contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("profile_delete_account_button"),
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
          }
          Spacer(modifier = Modifier.height(24.dp))
        }
      }
    }
  }

  pendingSwitchAccount?.let { targetAcc ->
    var pwdInput by remember(targetAcc.uid) { mutableStateOf("") }
    var pwdError by remember(targetAcc.uid) { mutableStateOf<String?>(null) }
    var isVerifying by remember(targetAcc.uid) { mutableStateOf(false) }
    AlertDialog(
      onDismissRequest = { if (!isVerifying) pendingSwitchAccount = null },
      title = { Text("Переключиться на ${targetAcc.displayName.ifBlank { targetAcc.novaId }}?") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Введите пароль аккаунта ${targetAcc.novaId.ifBlank { targetAcc.login }} для переключения.",
            style = MaterialTheme.typography.bodySmall,
          )
          OutlinedTextField(
            value = pwdInput,
            onValueChange = {
              pwdInput = it.take(64)
              pwdError = null
            },
            label = { Text("Пароль аккаунта") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("switch_account_password_input"),
          )
          pwdError?.let { err ->
            Text(
              text = err,
              color = MaterialTheme.colorScheme.error,
              style = MaterialTheme.typography.labelSmall,
            )
          }
        }
      },
      confirmButton = {
        TextButton(
          enabled = !isVerifying && pwdInput.isNotEmpty(),
          onClick = {
            isVerifying = true
            pwdError = null
            scope.launch {
              val ok = onVerifyAccountPassword(targetAcc.uid, pwdInput)
              isVerifying = false
              if (ok) {
                pendingSwitchAccount = null
                onSwitchToAccount(targetAcc)
              } else {
                pwdError = "Неверный пароль аккаунта"
              }
            }
          },
          modifier = Modifier.testTag("switch_account_confirm_button"),
        ) {
          Text("Войти")
        }
      },
      dismissButton = {
        TextButton(
          enabled = !isVerifying,
          onClick = { pendingSwitchAccount = null },
        ) { Text("Отмена") }
      },
    )
  }

  if (showEditProfileDialog) {
    Dialog(
      onDismissRequest = { showEditProfileDialog = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      BackHandler { showEditProfileDialog = false }
      Scaffold(
        modifier = Modifier
          .fillMaxSize()
          .then(
            if (liquidGlass) {
              Modifier.novaGlassAmbientBackground(0.20f, 0.14f, 0.11f)
            } else {
              Modifier
            },
          )
          .testTag("edit_profile_screen"),
        containerColor = if (liquidGlass) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
          TopAppBar(
            modifier = if (liquidGlass) Modifier.novaLiquidGlassSheen(intensity = 0.48f) else Modifier,
            colors = TopAppBarDefaults.topAppBarColors(
              containerColor = if (liquidGlass) {
                MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.28f else 0.46f)
              } else {
                MaterialTheme.colorScheme.surface
              },
            ),
            title = { Text("Редактировать профиль") },
            navigationIcon = {
              IconButton(
                onClick = { showEditProfileDialog = false },
                modifier = Modifier.testTag("edit_profile_close_button"),
              ) {
                Icon(Icons.Filled.Close, contentDescription = "Закрыть редактор")
              }
            },
            actions = {
              val isDialogUsernameValid = NovaChatLinks.isValidUsername(usernameInput, allowEmpty = true)
              TextButton(
                onClick = { commitFullExtendedProfile(closeDialogOnSuccess = true) },
                enabled = nameInput.isNotBlank() && isDialogUsernameValid,
                modifier = Modifier.testTag("edit_profile_top_save_button"),
              ) {
                Text("Готово", fontWeight = FontWeight.Bold)
              }
            },
          )
        },
        bottomBar = {
          val isDialogUsernameValid = NovaChatLinks.isValidUsername(usernameInput, allowEmpty = true)
          Surface(
            color = if (liquidGlass) {
              MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.42f else 0.64f)
            } else {
              MaterialTheme.colorScheme.surface
            },
            tonalElevation = if (liquidGlass) 0.dp else 2.dp,
            modifier = Modifier
              .fillMaxWidth()
              .imePadding()
              .navigationBarsPadding(),
          ) {
            Column {
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
              ) {
                Button(
                  onClick = { commitFullExtendedProfile(closeDialogOnSuccess = true) },
                  enabled = nameInput.isNotBlank() && isDialogUsernameValid,
                  modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("edit_profile_save_button"),
                ) {
                  Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Сохранить изменения", fontWeight = FontWeight.SemiBold)
                }
              }
            }
          }
        },
      ) { editPadding ->
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(editPadding),
          contentAlignment = Alignment.TopCenter,
        ) {
          Column(
            modifier = Modifier
              .widthIn(max = 620.dp)
              .fillMaxWidth()
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Card(
              shape = RoundedCornerShape(20.dp),
              border = if (liquidGlass) rememberLiquidGlassBorder(highlighted = true, width = 0.75.dp) else null,
              colors = CardDefaults.cardColors(
                containerColor = if (liquidGlass) {
                  MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.34f else 0.52f)
                } else {
                  MaterialTheme.colorScheme.surfaceContainer
                },
              ),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .then(if (liquidGlass) Modifier.novaLiquidGlassSheen(intensity = 0.48f) else Modifier)
                  .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  NovaAvatar(
                    displayName = nameInput.ifBlank { profile?.displayName ?: "Notechat" },
                    avatarUrl = profile?.avatarUrl.orEmpty(),
                    avatarPreset = profile?.avatarPreset ?: "nova_cyan",
                    avatarAnimation = if (animatedAvatarsEnabled) avatarAnimInput else AvatarAnimationStyle.NONE,
                    status = profile?.parsedStatus ?: UserStatus.ONLINE,
                    isOnline = profile?.isActivelyOnline() ?: true,
                    badgeBorderColor = MaterialTheme.colorScheme.surfaceContainer,
                    animatePulse = animatedAvatarsEnabled,
                    size = 64.dp,
                  )
                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    Text(
                      text = nameInput.ifBlank { profile?.displayName ?: "Имя не указано" },
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = buildString {
                        if (usernameInput.isNotBlank()) append("@$usernameInput")
                        else append(profile?.novaId ?: "Notechat ID")
                        if (availabilityNote.isNotBlank()) append(" • $availabilityNote")
                      },
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    OutlinedButton(
                      onClick = {
                        photoPickerLauncher.launch(
                          PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                      },
                      enabled = !isUploadingAvatar,
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                      modifier = Modifier
                        .padding(top = 4.dp)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("edit_profile_upload_avatar_button"),
                    ) {
                      Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text("Выбрать фото", maxLines = 1)
                    }
                  }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  items(AVATAR_PRESETS) { preset ->
                    val selected = profile?.avatarPreset == preset.id && profile.avatarUrl.isBlank()
                    Box(
                      modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                          onSelectPreset(preset.id)
                          if (preset.defaultAnimation != AvatarAnimationStyle.NONE) {
                            avatarAnimInput = preset.defaultAnimation
                            onSelectAvatarAnimation(preset.defaultAnimation)
                          }
                        }
                        .testTag("edit_avatar_preset_${preset.id}"),
                      contentAlignment = Alignment.Center,
                    ) {
                      NovaAvatar(
                        displayName = nameInput.ifBlank { preset.label },
                        avatarPreset = preset.id,
                        avatarAnimation = if (animatedAvatarsEnabled) preset.defaultAnimation else AvatarAnimationStyle.NONE,
                        animatePulse = animatedAvatarsEnabled,
                        size = 48.dp,
                        showStatusBadge = false,
                      )
                      if (selected) {
                        Box(
                          modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                          contentAlignment = Alignment.Center,
                        ) {
                          Icon(Icons.Filled.Check, contentDescription = "Выбрано", tint = MaterialTheme.colorScheme.onPrimary)
                        }
                      }
                    }
                  }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  items(AvatarAnimationStyle.entries) { style ->
                    FilterChip(
                      selected = avatarAnimInput == style,
                      onClick = {
                        avatarAnimInput = style
                        onSelectAvatarAnimation(style)
                      },
                      label = { Text(style.labelRu) },
                      modifier = Modifier.testTag("edit_avatar_anim_${style.name}"),
                    )
                  }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  items(PROFILE_BANNER_PRESETS) { banner ->
                    val isSel = bannerPresetInput == banner.id
                    Surface(
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                          bannerPresetInput = banner.id
                          onSelectBannerPreset(banner.id)
                        },
                    ) {
                      Box(
                        modifier = Modifier
                          .background(Brush.linearGradient(listOf(Color(banner.startHex), Color(banner.endHex))))
                          .padding(horizontal = 10.dp, vertical = 6.dp),
                      ) {
                        Text(
                          text = if (isSel) "✓ ${banner.labelRu}" else banner.labelRu,
                          style = MaterialTheme.typography.labelSmall,
                          color = Color.White,
                        )
                      }
                    }
                  }
                }
              }
            }

            OutlinedTextField(
              value = nameInput,
              onValueChange = { nameInput = it.take(80) },
              label = { Text("Отображаемое имя") },
              singleLine = true,
              trailingIcon = if (nameInput.isNotEmpty()) {
                {
                  IconButton(
                    onClick = { nameInput = "" },
                    modifier = Modifier.testTag("edit_profile_clear_name_button"),
                  ) {
                    Icon(Icons.Filled.Close, contentDescription = "Очистить имя")
                  }
                }
              } else {
                null
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_profile_name_input"),
            )

            val isEditDialogUsernameValid = remember(usernameInput) {
              NovaChatLinks.isValidUsername(usernameInput, allowEmpty = true)
            }
            OutlinedTextField(
              value = usernameInput,
              onValueChange = { usernameInput = NovaChatLinks.sanitizeUsernameInput(it) },
              label = { Text("Юзернейм") },
              prefix = { Text("@") },
              trailingIcon = if (usernameInput.isNotEmpty()) {
                {
                  IconButton(
                    onClick = { usernameInput = "" },
                    modifier = Modifier.testTag("edit_profile_clear_username_button"),
                  ) {
                    Icon(Icons.Filled.Close, contentDescription = "Очистить юзернейм")
                  }
                }
              } else {
                null
              },
              isError = usernameInput.isNotEmpty() && !isEditDialogUsernameValid,
              supportingText = {
                Text(
                  if (usernameInput.isNotEmpty() && !isEditDialogUsernameValid) {
                    "3–32 символа: строчные буквы a-z, цифры и _"
                  } else {
                    "Уникальное имя: @${usernameInput.ifBlank { "username" }} (3–32 символа)"
                  },
                )
              },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_profile_username_input"),
            )

            OutlinedTextField(
              value = customStatusInput,
              onValueChange = { customStatusInput = it.take(64) },
              label = { Text("Статус-сообщение") },
              placeholder = { Text("Например: На связи ⚡") },
              singleLine = true,
              trailingIcon = if (customStatusInput.isNotEmpty()) {
                {
                  IconButton(
                    onClick = { customStatusInput = "" },
                    modifier = Modifier.testTag("edit_profile_clear_status_button"),
                  ) {
                    Icon(Icons.Filled.Close, contentDescription = "Очистить статус")
                  }
                }
              } else {
                null
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_profile_custom_status_input"),
            )

            val quickMoods = remember {
              listOf("На связи ⚡", "Занят 🔥", "На учёбе 📚", "В дороге 🚗", "Сплю 🌙")
            }
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.testTag("edit_profile_quick_mood_row"),
            ) {
              itemsIndexed(quickMoods) { idx, mood ->
                AssistChip(
                  onClick = { customStatusInput = mood },
                  label = { Text(mood, maxLines = 1) },
                  modifier = Modifier.testTag("edit_profile_status_chip_$idx"),
                )
              }
            }

            OutlinedTextField(
              value = bioInput,
              onValueChange = { bioInput = it.take(240) },
              label = { Text("О себе") },
              maxLines = 4,
              trailingIcon = if (bioInput.isNotEmpty()) {
                {
                  IconButton(
                    onClick = { bioInput = "" },
                    modifier = Modifier.testTag("edit_profile_clear_bio_button"),
                  ) {
                    Icon(Icons.Filled.Close, contentDescription = "Очистить описание")
                  }
                }
              } else {
                null
              },
              supportingText = {
                Text(
                  text = "${bioInput.length}/240",
                  modifier = Modifier.testTag("edit_profile_bio_counter"),
                )
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_profile_bio_input"),
            )

            OutlinedTextField(
              value = roleBadgeInput,
              onValueChange = { roleBadgeInput = it.take(32) },
              label = { Text("Бейдж / специализация") },
              placeholder = { Text("Например: Создатель, Дизайнер") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_profile_role_input"),
            )

            OutlinedTextField(
              value = profileLinkInput,
              onValueChange = { profileLinkInput = it.take(120) },
              label = { Text("Ссылка профиля") },
              placeholder = { Text("https://...") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_profile_link_input"),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = cityInput,
                onValueChange = { cityInput = it.take(64) },
                label = { Text("Город") },
                placeholder = { Text("Москва") },
                singleLine = true,
                modifier = Modifier
                  .weight(1f)
                  .testTag("edit_profile_city_input"),
              )
              OutlinedTextField(
                value = birthdayInput,
                onValueChange = { birthdayInput = it.take(32) },
                label = { Text("День рождения") },
                placeholder = { Text("14 мая") },
                singleLine = true,
                modifier = Modifier
                  .weight(1f)
                  .testTag("edit_profile_birthday_input"),
              )
            }

            Text("Статус присутствия", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              UserStatus.entries.forEach { st ->
                val isCurrent = (profile?.parsedStatus ?: UserStatus.ONLINE) == st
                val shortLabel = when (st) {
                  UserStatus.ONLINE -> "В сети"
                  UserStatus.DND -> "Не беспок."
                  UserStatus.INVISIBLE -> "Скрыт"
                }
                Surface(
                  color =
                    if (isCurrent) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectStatus(st) },
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                  ) {
                    StatusIndicatorDot(
                      status = st,
                      isOnline = true,
                      borderColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                      dotSize = 10.dp,
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                      text = shortLabel,
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                      fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                      maxLines = 1,
                      softWrap = false,
                    )
                  }
                }
              }
            }

            Surface(
              color = if (isEveryonePermEnabled) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
              } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
              },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Разрешение для всех",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "Профиль в поиске, статус онлайн и приглашения открыты всем",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = isEveryonePermEnabled,
                  onCheckedChange = { wantEveryone ->
                    if (wantEveryone) {
                      discoverableInput = true
                      lastSeenInput = PrivacyAudience.EVERYONE
                      groupInviteInput = PrivacyAudience.EVERYONE
                      onEnableEveryonePermissions()
                    } else {
                      lastSeenInput = PrivacyAudience.CONTACTS
                      groupInviteInput = PrivacyAudience.CONTACTS
                      onSetLastSeenVisibility(PrivacyAudience.CONTACTS)
                      onSetGroupInvitePolicy(PrivacyAudience.CONTACTS)
                    }
                  },
                  modifier = Modifier.testTag("edit_profile_everyone_permission_switch"),
                )
              }
            }
          }
        }
      }
    }
  }

  if (showSelfPeerPreview && profile != null) {
    val previewProfile = profile.copy(
      displayName = nameInput.ifBlank { profile.displayName },
      username = usernameInput.ifBlank { profile.username },
      bio = bioInput.ifBlank { profile.bio },
      roleBadge = roleBadgeInput.ifBlank { profile.roleBadge },
      profileLink = profileLinkInput.ifBlank { profile.profileLink },
      customStatus = customStatusInput.ifBlank { profile.customStatus },
      city = cityInput.ifBlank { profile.city },
      birthday = birthdayInput.ifBlank { profile.birthday },
    )
    UserQuickActionsSheet(
      user = previewProfile,
      isBlocked = false,
      viewerUid = currentUserId,
      isViewerContact = true,
      viewerSharesLastSeen = true,
      animatedAvatarsEnabled = animatedAvatarsEnabled,
      isSelfPreview = true,
      onDismiss = { showSelfPeerPreview = false },
      onWriteMessage = {},
      onToggleBlock = { _, _ -> },
      onSubmitReport = { _, _, _ -> },
      onOpenScanner = {
        showSelfPeerPreview = false
        onOpenQrScanner()
      },
    )
  }

  if (showShareProfileDialog) {
    val cleanHandle = profile?.username?.trim().orEmpty().ifBlank { profile?.novaId ?: "ID-user" }
    val shareLink = "https://notechat.me/u/$cleanHandle"
    val shareCardText = buildString {
      append(profile?.displayName?.ifBlank { "Пользователь Notechat" } ?: "Пользователь Notechat")
      if (profile?.username?.isNotBlank() == true) append(" (@${profile.username})")
      append("\nNotechat ID: ${profile?.novaId ?: "ID-user"}")
      if (profile?.customStatus?.isNotBlank() == true) append("\nСтатус: ${profile.customStatus}")
      append("\n$shareLink")
    }
    AlertDialog(
      onDismissRequest = { showShareProfileDialog = false },
      title = { Text("Цифровая визитка Notechat") },
      text = {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_share_dialog"),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .background(Brush.linearGradient(listOf(Color(activeBanner.startHex), Color(activeBanner.endHex)))),
              )
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  NovaAvatar(
                    displayName = profile?.displayName ?: "Notechat",
                    avatarUrl = profile?.avatarUrl.orEmpty(),
                    avatarPreset = profile?.avatarPreset ?: "nova_cyan",
                    avatarAnimation = if (animatedAvatarsEnabled) avatarAnimInput else AvatarAnimationStyle.NONE,
                    animatePulse = animatedAvatarsEnabled,
                    size = 44.dp,
                    showStatusBadge = false,
                  )
                  Column {
                    Text(
                      text = profile?.displayName?.ifBlank { "Пользователь Notechat" } ?: "Пользователь Notechat",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = buildString {
                        if (profile?.roleBadge?.isNotBlank() == true) append("${profile.roleBadge} • ")
                        if (profile?.username?.isNotBlank() == true) append("@${profile.username} • ")
                        append(profile?.novaId ?: "ID-user")
                      },
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
                if (profile?.customStatus?.isNotBlank() == true) {
                  Text(profile.customStatus, style = MaterialTheme.typography.bodySmall)
                }
                if (profile?.bio?.isNotBlank() == true) {
                  Text(
                    text = profile.bio,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (profile?.profileLink?.isNotBlank() == true) {
                  Text(
                    text = "🔗 ${profile.profileLink}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                  )
                }
                Text(
                  text = shareLink,
                  style = MaterialTheme.typography.labelSmall,
                  color = NovaCyan,
                )
                val shareCardQrPayload = remember(
                  currentUserId,
                  profile?.novaId,
                  profile?.username,
                  profile?.displayName,
                  profile?.publicKey,
                ) {
                  NovaQrContactCodec.buildContactQrPayload(
                    uid = currentUserId.ifBlank { profile?.userId.orEmpty() },
                    novaId = profile?.novaId.orEmpty(),
                    username = profile?.username.orEmpty(),
                    displayName = profile?.displayName.orEmpty(),
                    publicKey = profile?.publicKey.orEmpty(),
                  )
                }
                val shareCardQrBitmap = remember(shareCardQrPayload) {
                  NovaQrContactCodec.generateQrBitmap(content = shareCardQrPayload, sizePx = 300)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                  color = Color.White,
                  shape = RoundedCornerShape(14.dp),
                  shadowElevation = 2.dp,
                  modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(136.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                      showShareProfileDialog = false
                      onOpenMyQr()
                    }
                    .testTag("profile_share_qr_preview"),
                ) {
                  Box(modifier = Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
                    Image(
                      bitmap = shareCardQrBitmap.asImageBitmap(),
                      contentDescription = "QR-код визитки профиля",
                      contentScale = ContentScale.Fit,
                      modifier = Modifier.fillMaxSize(),
                    )
                  }
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            clipboardManager.setText(AnnotatedString(shareLink))
            copiedShareLink = true
          },
          modifier = Modifier.testTag("profile_share_copy_button"),
        ) {
          Text(if (copiedShareLink) "Скопировано ✓" else "Копировать ссылку")
        }
      },
      dismissButton = {
        Row {
          TextButton(
            onClick = {
              showShareProfileDialog = false
              onOpenMyQr()
            },
            modifier = Modifier.testTag("profile_share_qr_button"),
          ) {
            Text("QR-код")
          }
          TextButton(
            onClick = {
              val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareCardText)
              }
              runCatching {
                context.startActivity(Intent.createChooser(intent, "Поделиться профилем Notechat"))
              }
            },
            modifier = Modifier.testTag("profile_share_send_button"),
          ) {
            Text("Поделиться")
          }
          TextButton(onClick = { showShareProfileDialog = false }) {
            Text("Закрыть")
          }
        }
      },
    )
  }

  if (showDeleteAccountDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteAccountDialog = false },
      title = { Text("Удалить аккаунт Notechat?") },
      text = {
        Text(
          "Вы уверены, что хотите безвозвратно удалить аккаунт? Все данные профиля в каталоге и Firebase Auth будут удалены.",
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showDeleteAccountDialog = false
            onDeleteAccount()
          },
          colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("profile_confirm_delete_account_button"),
        ) {
          Text("Удалить навсегда")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteAccountDialog = false }) { Text("Отмена") }
      },
    )
  }
}

@Composable
internal fun PrivacySnapshotCard(
  discoverable: Boolean,
  lastSeenVisibility: PrivacyAudience,
  groupInvitePolicy: PrivacyAudience,
  onApplyOpenPreset: () -> Unit,
  onApplyPrivatePreset: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val privacyScore = remember(discoverable, lastSeenVisibility, groupInvitePolicy) {
    var score = 0
    if (!discoverable) score += 35
    score += when (lastSeenVisibility) {
      PrivacyAudience.NOBODY -> 35
      PrivacyAudience.CONTACTS -> 20
      PrivacyAudience.EVERYONE -> 0
    }
    score += when (groupInvitePolicy) {
      PrivacyAudience.NOBODY -> 30
      PrivacyAudience.CONTACTS -> 20
      PrivacyAudience.EVERYONE -> 0
    }
    score.coerceIn(0, 100)
  }
  val levelLabel = when {
    privacyScore >= 75 -> "Приватный"
    privacyScore >= 35 -> "Сбалансированный"
    else -> "Открытый"
  }
  val levelColor = when {
    privacyScore >= 75 -> Color(0xFF10B981)
    privacyScore >= 35 -> NovaCyan
    else -> MaterialTheme.colorScheme.primary
  }
  val isOpenPreset = discoverable &&
    lastSeenVisibility == PrivacyAudience.EVERYONE &&
    groupInvitePolicy == PrivacyAudience.EVERYONE
  val isPrivatePreset = !discoverable &&
    lastSeenVisibility == PrivacyAudience.NOBODY &&
    groupInvitePolicy != PrivacyAudience.EVERYONE

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    modifier = modifier.testTag("profile_privacy_snapshot_card"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Shield,
            contentDescription = null,
            tint = levelColor,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "Обзор приватности",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        Surface(
          color = levelColor.copy(alpha = 0.16f),
          shape = RoundedCornerShape(50),
          modifier = Modifier.testTag("profile_privacy_level_badge"),
        ) {
          Text(
            text = "$levelLabel • $privacyScore%",
            style = MaterialTheme.typography.labelSmall,
            color = levelColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        PrivacyMiniMetric(
          label = "Поиск",
          value = if (discoverable) "Виден" else "Скрыт",
          modifier = Modifier.weight(1f),
        )
        PrivacyMiniMetric(
          label = "Онлайн",
          value = lastSeenVisibility.labelRu,
          modifier = Modifier.weight(1f),
        )
        PrivacyMiniMetric(
          label = "Группы",
          value = groupInvitePolicy.labelRu,
          modifier = Modifier.weight(1f),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (isOpenPreset) {
          Button(
            onClick = onApplyOpenPreset,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("privacy_preset_open_button"),
          ) {
            Text("Открытый", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        } else {
          OutlinedButton(
            onClick = onApplyOpenPreset,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("privacy_preset_open_button"),
          ) {
            Text("Открытый", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
        if (isPrivatePreset) {
          Button(
            onClick = onApplyPrivatePreset,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("privacy_preset_private_button"),
          ) {
            Text("Приватный", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        } else {
          OutlinedButton(
            onClick = onApplyPrivatePreset,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("privacy_preset_private_button"),
          ) {
            Text("Приватный", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }
    }
  }
}

@Composable
private fun PrivacyMiniMetric(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape = RoundedCornerShape(14.dp),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

