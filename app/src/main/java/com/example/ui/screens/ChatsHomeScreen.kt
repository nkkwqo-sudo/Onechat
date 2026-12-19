package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Link
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.NotificationsPaused
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AVATAR_PRESETS
import com.example.data.model.AppMode
import com.example.data.model.AppUpdateInfo
import com.example.data.model.ChatFilterTab
import com.example.data.model.ChatFolder
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.DirectoryProfile
import com.example.data.model.GlobalSearchResults
import com.example.data.model.NovaChatLinks
import com.example.data.model.PrivateUserDoc
import com.example.data.model.SearchFilterCategory
import com.example.data.model.StoryAuthorGroup
import com.example.data.model.StoryStatusResolver
import com.example.data.model.UiState
import com.example.data.model.UserStatus
import com.example.data.model.UserStatusStory
import com.example.ui.components.ArchivedFolderRow
import com.example.ui.components.ChatListItemCard
import com.example.ui.components.ChatsHomeSearchBar
import com.example.ui.components.GlobalSearchResultsView
import com.example.ui.components.NovaAvatar
import com.example.ui.components.SwipeableChatListItem
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaMotion
import com.example.ui.theme.discordPressScale
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsHomeScreen(
  currentUserId: String,
  myProfile: DirectoryProfile?,
  chatsState: UiState<List<ChatRoom>>,
  directoryState: UiState<List<DirectoryProfile>>,
  extraPeerMap: Map<String, DirectoryProfile> = emptyMap(),
  chatPrefs: Map<String, PrivateUserDoc>,
  chatDrafts: Map<String, String> = emptyMap(),
  selectedChatId: String?,
  selectedTab: ChatFilterTab = ChatFilterTab.ALL,
  onSelectTab: (ChatFilterTab) -> Unit = {},
  searchQuery: String,
  globalSearchResults: GlobalSearchResults,
  effectiveAppMode: AppMode = AppMode.STANDARD,
  isPasswordVerified: Boolean = false,
  blockedUserIds: Set<String> = emptySet(),
  activeStatuses: List<UserStatusStory> = emptyList(),
  isNetworkAvailable: Boolean = true,
  onSearchQueryChange: (String) -> Unit,
  onSelectChat: (ChatRoom) -> Unit,
  onOpenMessageResult: (ChatRoom, String) -> Unit,
  onOpenDirectWith: (DirectoryProfile) -> Unit,
  onOpenSavedNotes: () -> Unit = {},
  onInspectUser: (DirectoryProfile) -> Unit = onOpenDirectWith,
  @Suppress("UNUSED_PARAMETER") onOpenStatusStory: (UserStatusStory) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onOpenAddStatus: () -> Unit = {},
  onSwitchAppMode: (AppMode) -> Unit = {},
  onCreateGroupOrChannel: (ChatType, String, String, List<String>, Boolean, String, String) -> Unit,
  onJoinByLinkOrUsername: (String) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") onOpenFeatures: () -> Unit = {},
  onOpenProfile: () -> Unit,
  onFindAndOpenByNovaId: (String) -> Unit = {},
  onDeleteChat: (ChatRoom) -> Unit = {},
  onLeaveChat: (ChatRoom) -> Unit = {},
  onToggleArchiveChat: (ChatRoom) -> Unit = {},
  pinnedChatIds: List<String> = emptyList(),
  directContactUids: Set<String> = emptySet(),
  viewerSharesLastSeen: Boolean = true,
  onTogglePinChat: (ChatRoom) -> Unit = {},
  animatedAvatarsEnabled: Boolean = true,
  chatFolders: List<ChatFolder> = emptyList(),
  selectedFolderId: String? = null,
  onSelectFolder: (String?) -> Unit = {},
  onSaveFolder: (id: String?, name: String, emoji: String, chatIds: Set<String>, includedTypes: Set<ChatType>) -> Unit = { _, _, _, _, _ -> },
  onDeleteFolder: (String) -> Unit = {},
  onToggleChatInFolder: (folderId: String, chatId: String) -> Unit = { _, _ -> },
  lockedChatIds: Set<String> = emptySet(),
  sessionUnlockedChatIds: Set<String> = emptySet(),
  onToggleChatBiometricLock: (ChatRoom, Boolean) -> Unit = { _, _ -> },
  availableAppUpdate: AppUpdateInfo? = null,
  onOpenUpdateDetails: (AppUpdateInfo) -> Unit = {},
  onDismissUpdateBanner: (Int) -> Unit = {},
  onOpenQrContactSheet: (initialScanTab: Boolean) -> Unit = {},
  directAliases: Map<String, String> = emptyMap(),
  peerNotes: Map<String, String> = emptyMap(),
  onOpenStoryGroup: (List<UserStatusStory>, UserStatusStory) -> Unit = { _, selected -> onOpenStatusStory(selected) },
  onOpenMusicPlayer: (() -> Unit)? = null,
  isDndActive: Boolean = false,
  onOpenNotificationCalibration: (() -> Unit)? = null,
  searchFilterCategory: SearchFilterCategory = SearchFilterCategory.ALL,
  onSelectSearchFilter: (SearchFilterCategory) -> Unit = {},
  recentSearches: List<String> = emptyList(),
  onUseRecentSearch: (String) -> Unit = { onSearchQueryChange(it) },
  onRemoveRecentSearch: (String) -> Unit = {},
  onClearRecentSearches: () -> Unit = {},
  onRecordSearchQuery: (String) -> Unit = {},
  onRefreshChats: () -> Unit = {},
  minimalMode: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val listHaptic = LocalHapticFeedback.current
  val refreshScope = rememberCoroutineScope()
  var isPullRefreshing by remember { mutableStateOf(false) }
  var showCreateSheet by remember { mutableStateOf(false) }
  var showWriteDirectSheet by remember { mutableStateOf(false) }
  var showJoinByLinkDialog by remember { mutableStateOf(false) }
  var showOverflowMenu by remember { mutableStateOf(false) }
  var showArchivedSheet by remember { mutableStateOf(false) }
  var editingFolderDialog by remember { mutableStateOf<ChatFolder?>(null) }
  var showNewFolderDialog by remember { mutableStateOf(false) }
  var showManageFoldersDialog by remember { mutableStateOf(false) }
  var assignFolderForRoom by remember { mutableStateOf<ChatRoom?>(null) }
  var joinLinkInput by remember { mutableStateOf("") }
  var showPinnedOnly by remember { mutableStateOf(false) }
  var searchFieldFocused by remember { mutableStateOf(false) }
  val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

  val directoryUsers = (directoryState as? UiState.Success)?.data.orEmpty()
  val allRooms = (chatsState as? UiState.Success)?.data.orEmpty()
  val archivedRooms = remember(allRooms, chatPrefs) {
    allRooms.filter { room ->
      room.id.isNotBlank() && room.parsedType != ChatType.AI && chatPrefs[room.id]?.archived == true
    }.distinctBy { it.id }
  }
  val activeFolder = remember(chatFolders, selectedFolderId) {
    selectedFolderId?.let { id -> chatFolders.firstOrNull { it.id == id } }
  }
  val peerMap = remember(directoryUsers, extraPeerMap) {
    extraPeerMap + directoryUsers.associateBy { it.userId }
  }
  val effectiveContactUids = remember(directContactUids, allRooms, currentUserId) {
    val fromRooms = allRooms
      .filter { it.parsedType == ChatType.DIRECT }
      .flatMap { it.memberUids }
      .filter { it.isNotBlank() && it != currentUserId }
    directContactUids + fromRooms
  }
  val storyGroups = remember(activeStatuses, currentUserId, effectiveContactUids, peerMap) {
    StoryStatusResolver.groupStoriesByAuthor(
      stories = activeStatuses,
      currentUserId = currentUserId,
      contactUids = effectiveContactUids,
      peerMap = peerMap,
    )
  }
  val statusAuthorIds = remember(storyGroups) { storyGroups.map { it.authorUid }.toSet() }
  val isSearching = searchQuery.isNotBlank() || searchFilterCategory != SearchFilterCategory.ALL

  Scaffold(
    modifier = modifier,
    containerColor = MaterialTheme.colorScheme.surface,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface,
        ),
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable { onOpenProfile() },
          ) {
            NovaAvatar(
              displayName = myProfile?.displayName ?: "Notechat",
              avatarUrl = myProfile?.avatarUrl.orEmpty(),
              avatarPreset = myProfile?.avatarPreset ?: "nova_cyan",
              avatarAnimation = if (animatedAvatarsEnabled) {
                myProfile?.parsedAvatarAnimation ?: com.example.data.model.AvatarAnimationStyle.NONE
              } else {
                com.example.data.model.AvatarAnimationStyle.NONE
              },
              status = myProfile?.parsedStatus ?: UserStatus.ONLINE,
              isOnline = isNetworkAvailable && (myProfile?.isActivelyOnline() ?: true),
              hasActiveStatusRing = currentUserId in statusAuthorIds,
              animatePulse = animatedAvatarsEnabled,
              size = 36.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "Notechat",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              val presenceText = if (!isNetworkAvailable) {
                "Соединение..."
              } else {
                myProfile?.customStatus?.takeIf { it.isNotBlank() }
                  ?: myProfile?.presenceLabelRu()
                  ?: "В сети"
              }
              Text(
                text = presenceText,
                style = MaterialTheme.typography.labelSmall,
                color = when {
                  !isNetworkAvailable -> MaterialTheme.colorScheme.error
                  myProfile?.isActivelyOnline() == true -> MaterialTheme.colorScheme.primary
                  else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        },
        actions = {
          if (!minimalMode) {
            IconButton(
              onClick = { onOpenQrContactSheet(true) },
              modifier = Modifier.testTag("open_qr_scanner_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.QrCodeScanner,
                contentDescription = "QR-контакт и сканер",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
          IconButton(
            onClick = { showWriteDirectSheet = true },
            modifier = Modifier.testTag("write_message_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Edit,
              contentDescription = "Написать сообщение",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
          Box {
            IconButton(
              onClick = { showOverflowMenu = true },
              modifier = Modifier.testTag("chats_overflow_menu_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = "Меню чатов",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            DropdownMenu(
              expanded = showOverflowMenu,
              onDismissRequest = { showOverflowMenu = false },
            ) {
              DropdownMenuItem(
                text = { Text("Новая папка чатов") },
                leadingIcon = { Icon(Icons.Filled.CreateNewFolder, contentDescription = null) },
                onClick = {
                  showOverflowMenu = false
                  showNewFolderDialog = true
                },
                modifier = Modifier.testTag("menu_create_folder_button"),
              )
              DropdownMenuItem(
                text = { Text("Избранное (Заметки)") },
                leadingIcon = { Icon(Icons.Filled.Bookmark, contentDescription = null) },
                onClick = {
                  showOverflowMenu = false
                  onOpenSavedNotes()
                },
                modifier = Modifier.testTag("menu_open_saved_notes_button"),
              )
              DropdownMenuItem(
                text = { Text("Архив чатов (${archivedRooms.size})") },
                leadingIcon = { Icon(Icons.Filled.Archive, contentDescription = null) },
                onClick = {
                  showOverflowMenu = false
                  showArchivedSheet = true
                },
                modifier = Modifier.testTag("menu_open_archive_button"),
              )
              DropdownMenuItem(
                text = { Text("Войти по ссылке / @username") },
                leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                onClick = {
                  showOverflowMenu = false
                  showJoinByLinkDialog = true
                },
                modifier = Modifier.testTag("join_by_link_button"),
              )
              DropdownMenuItem(
                text = { Text("QR-код контакта / Сканер") },
                leadingIcon = { Icon(Icons.Filled.QrCodeScanner, contentDescription = null) },
                onClick = {
                  showOverflowMenu = false
                  onOpenQrContactSheet(false)
                },
                modifier = Modifier.testTag("menu_open_qr_button"),
              )
              if (!minimalMode) {
                DropdownMenuItem(
                  text = { Text(if (effectiveAppMode == AppMode.EMPLOYEE_CONSOLE) "Обычный режим" else "Консоль сотрудника") },
                  leadingIcon = {
                    Icon(
                      imageVector = if (isPasswordVerified) Icons.Filled.LockOpen else Icons.Filled.Lock,
                      contentDescription = null,
                    )
                  },
                  onClick = {
                    showOverflowMenu = false
                    onSwitchAppMode(
                      if (effectiveAppMode == AppMode.EMPLOYEE_CONSOLE) AppMode.STANDARD
                      else AppMode.EMPLOYEE_CONSOLE,
                    )
                  },
                  modifier = Modifier.testTag("mode_switch_console"),
                )
              }
              if (onOpenMusicPlayer != null) {
                DropdownMenuItem(
                  text = { Text("Музыкальный плеер") },
                  leadingIcon = { Icon(Icons.Filled.MusicNote, contentDescription = null) },
                  onClick = {
                    showOverflowMenu = false
                    onOpenMusicPlayer()
                  },
                  modifier = Modifier.testTag("menu_open_music_button"),
                )
              }
              if (onOpenNotificationCalibration != null) {
                DropdownMenuItem(
                  text = { Text(if (isDndActive) "Уведомления (Тихий режим)" else "Калибровка уведомлений") },
                  leadingIcon = {
                    Icon(
                      imageVector = if (isDndActive) Icons.Filled.NotificationsPaused else Icons.Filled.NotificationsActive,
                      contentDescription = null,
                    )
                  },
                  onClick = {
                    showOverflowMenu = false
                    onOpenNotificationCalibration()
                  },
                  modifier = Modifier.testTag("open_notification_calibration_button"),
                )
              }
            }
          }
        },
      )
    },
    floatingActionButton = {
      val fabInteraction = remember { MutableInteractionSource() }
      FloatingActionButton(
        onClick = { showCreateSheet = true },
        interactionSource = fabInteraction,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = CircleShape,
        modifier = Modifier
          .discordPressScale(fabInteraction, pressedScale = 0.94f)
          .testTag("create_chat_fab"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = "Создать группу или канал")
      }
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      // Minimalist VK / Telegram pill search bar + quick VK/Telegram Music Player button
      ChatsHomeSearchBar(
        searchQuery = searchQuery,
        isSearching = isSearching,
        searchFieldFocused = searchFieldFocused,
        searchFilterCategory = searchFilterCategory,
        recentSearches = recentSearches,
        onSearchQueryChange = onSearchQueryChange,
        onFocusChange = { searchFieldFocused = it },
        onSelectSearchFilter = onSelectSearchFilter,
        onUseRecentSearch = onUseRecentSearch,
        onRemoveRecentSearch = onRemoveRecentSearch,
        onClearRecentSearches = onClearRecentSearches,
        onOpenMusicPlayer = onOpenMusicPlayer,
      )

      // Spacious 24h Contact Stories strip + floating rounded pill folder tabs
      AnimatedVisibility(
        visible = !isSearching,
        enter = NovaMotion.chipBarEnter(),
        exit = NovaMotion.chipBarExit(),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          if (!minimalMode || storyGroups.isNotEmpty()) {
            LazyRow(
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
              horizontalArrangement = Arrangement.spacedBy(14.dp),
              modifier = Modifier.testTag("stories_strip"),
            ) {
            item(key = "stories_add_tile") {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                  .width(68.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable(onClick = onOpenAddStatus)
                  .padding(vertical = 2.dp)
                  .testTag("stories_add_button"),
              ) {
                Box(modifier = Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                  NovaAvatar(
                    displayName = myProfile?.displayName ?: "Я",
                    avatarUrl = myProfile?.avatarUrl.orEmpty(),
                    avatarPreset = myProfile?.avatarPreset ?: "nova_cyan",
                    avatarAnimation = if (animatedAvatarsEnabled) {
                      myProfile?.parsedAvatarAnimation ?: com.example.data.model.AvatarAnimationStyle.NONE
                    } else {
                      com.example.data.model.AvatarAnimationStyle.NONE
                    },
                    status = myProfile?.parsedStatus ?: UserStatus.ONLINE,
                    isOnline = true,
                    hasActiveStatusRing = false,
                    showStatusBadge = false,
                    animatePulse = false,
                    size = 42.dp,
                  )
                  Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    modifier = Modifier
                      .align(Alignment.BottomEnd)
                      .size(18.dp)
                      .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Добавить историю",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(12.dp),
                      )
                    }
                  }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "Моя история",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            items(storyGroups, key = { "story_group_${it.authorUid}" }) { group ->
              val author = peerMap[group.authorUid] ?: if (group.isMine) myProfile else null
              val storyLabel = if (group.isMine) {
                "Мой статус"
              } else {
                author?.displayName?.ifBlank { group.authorName } ?: group.authorName
              }
              val latest = group.latestStory
              val targetStory = group.stories.firstOrNull { currentUserId !in it.viewedBy }
                ?: group.stories.lastOrNull()
                ?: return@items
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                  .animateItem(
                    fadeInSpec = NovaMotion.messageItemFadeInSpec(),
                    fadeOutSpec = NovaMotion.messageItemFadeOutSpec(),
                    placementSpec = NovaMotion.messageItemPlacementSpec(),
                  )
                  .width(64.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { onOpenStoryGroup(group.stories, targetStory) }
                  .padding(vertical = 1.dp)
                  .testTag("story_group_${group.authorUid}"),
              ) {
                Box(modifier = Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                  Box(
                    modifier = if (!group.hasUnviewed && !group.isMine) {
                      Modifier
                        .size(44.dp)
                        .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    } else {
                      Modifier
                    },
                    contentAlignment = Alignment.Center,
                  ) {
                    NovaAvatar(
                      displayName = storyLabel,
                      avatarUrl = author?.avatarUrl?.ifBlank { group.authorAvatarUrl } ?: group.authorAvatarUrl,
                      avatarPreset = author?.avatarPreset?.ifBlank { group.authorAvatarPreset } ?: group.authorAvatarPreset,
                      avatarAnimation = if (animatedAvatarsEnabled) {
                        author?.parsedAvatarAnimation ?: com.example.data.model.AvatarAnimationStyle.NONE
                      } else {
                        com.example.data.model.AvatarAnimationStyle.NONE
                      },
                      status = author?.parsedStatus ?: UserStatus.ONLINE,
                      isOnline = true,
                      hasActiveStatusRing = group.hasUnviewed || group.isMine,
                      showStatusBadge = false,
                      animatePulse = animatedAvatarsEnabled && group.hasUnviewed,
                      size = 40.dp,
                    )
                  }
                  if (group.stories.size > 1) {
                    Surface(
                      color = NovaCyan,
                      shape = CircleShape,
                      modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                        .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Text(
                          text = group.stories.size.coerceAtMost(9).toString(),
                          style = MaterialTheme.typography.labelSmall,
                          color = Color.Black,
                          fontWeight = FontWeight.Bold,
                        )
                      }
                    }
                  } else if (latest?.hasPhoto == true) {
                    Surface(
                      color = MaterialTheme.colorScheme.secondaryContainer,
                      shape = CircleShape,
                      modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(18.dp)
                        .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(
                          imageVector = Icons.Filled.PhotoCamera,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.onSecondaryContainer,
                          modifier = Modifier.size(11.dp),
                        )
                      }
                    }
                  }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = storyLabel,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = if (group.hasUnviewed) FontWeight.SemiBold else FontWeight.Normal,
                  color = if (group.hasUnviewed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
          }
          LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            items(ChatFilterTab.entries) { tab ->
              val isSelected = activeFolder == null && selectedTab == tab
              val tabInteraction = remember(tab) { MutableInteractionSource() }
              val pillBg by animateColorAsState(
                targetValue = if (isSelected) {
                  MaterialTheme.colorScheme.primaryContainer
                } else {
                  MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                },
                label = "folder_tab_bg_${tab.name}",
              )
              val textColor by animateColorAsState(
                targetValue = if (isSelected) {
                  MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                label = "folder_tab_color_${tab.name}",
              )
              Surface(
                color = pillBg,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .discordPressScale(tabInteraction, pressedScale = 0.96f)
                  .clip(RoundedCornerShape(18.dp))
                  .clickable(
                    interactionSource = tabInteraction,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    onClick = {
                      onSelectFolder(null)
                      onSelectTab(tab)
                    },
                  )
                  .testTag("filter_tab_${tab.name}"),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                  Text(
                    text = tab.labelRu,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = textColor,
                  )
                }
              }
            }
            items(chatFolders, key = { "folder_${it.id}" }) { folder ->
              val isSelected = activeFolder?.id == folder.id
              val folderBg by animateColorAsState(
                targetValue = if (isSelected) {
                  MaterialTheme.colorScheme.primaryContainer
                } else {
                  MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                },
                label = "custom_folder_bg_${folder.id}",
              )
              val folderColor by animateColorAsState(
                targetValue = if (isSelected) {
                  MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                label = "custom_folder_color_${folder.id}",
              )
              @OptIn(ExperimentalFoundationApi::class)
              Surface(
                color = folderBg,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                  .animateItem(
                    fadeInSpec = NovaMotion.messageItemFadeInSpec(),
                    fadeOutSpec = NovaMotion.messageItemFadeOutSpec(),
                    placementSpec = NovaMotion.messageItemPlacementSpec(),
                  )
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(18.dp))
                  .combinedClickable(
                    onClick = { onSelectFolder(folder.id) },
                    onLongClick = { editingFolderDialog = folder },
                  )
                  .testTag("folder_tab_custom_${folder.id}"),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                  Text(
                    text = "${folder.emoji} ${folder.name}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = folderColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
            item(key = "create_folder_chip") {
              TextButton(
                onClick = { showNewFolderDialog = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("create_folder_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.CreateNewFolder,
                  contentDescription = "Создать папку",
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = if (chatFolders.isEmpty()) "Папка" else "+",
                  style = MaterialTheme.typography.labelMedium,
                )
              }
            }
            if (chatFolders.isNotEmpty()) {
              item(key = "manage_folders_chip") {
                TextButton(
                  onClick = { showManageFoldersDialog = true },
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                  modifier = Modifier.heightIn(min = 48.dp).testTag("manage_folders_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Folder,
                    contentDescription = "Управление папками",
                    modifier = Modifier.size(15.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "Упр.",
                    style = MaterialTheme.typography.labelMedium,
                  )
                }
              }
            }
            item(key = "quick_saved_notes") {
              TextButton(
                onClick = onOpenSavedNotes,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("quick_saved_notes_chip"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Bookmark,
                  contentDescription = "Открыть Избранное",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "Избранное",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
            if (pinnedChatIds.isNotEmpty()) {
              item(key = "pinned_only_filter") {
                TextButton(
                  onClick = { showPinnedOnly = !showPinnedOnly },
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  modifier = Modifier.heightIn(min = 48.dp).testTag("pinned_only_filter_chip"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.PushPin,
                    contentDescription = "Фильтр закреплённых чатов",
                    tint = if (showPinnedOnly) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = if (showPinnedOnly) "Закреп. (${pinnedChatIds.size}) ✓" else "Закреп.",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (showPinnedOnly) FontWeight.Bold else FontWeight.Medium,
                    color = if (showPinnedOnly) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
          Spacer(modifier = Modifier.height(2.dp))
        }
      }

      if (availableAppUpdate != null) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onOpenUpdateDetails(availableAppUpdate) }
            .testTag("app_update_banner"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.SystemUpdate,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Обновление Notechat ${availableAppUpdate.versionName}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = availableAppUpdate.changelog.ifBlank { "Нажмите, чтобы посмотреть детали обновления" },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            IconButton(
              onClick = { onDismissUpdateBanner(availableAppUpdate.versionCode) },
              modifier = Modifier.testTag("dismiss_app_update_banner_button"),
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Скрыть уведомление об обновлении", modifier = Modifier.size(18.dp))
            }
          }
        }
      }

      AnimatedContent(
        targetState = isSearching,
        transitionSpec = {
          if (targetState) {
            (slideInVertically(
              initialOffsetY = { it / 16 },
              animationSpec = NovaMotion.screenOffsetSpring(),
            ) + fadeIn(tween(200, easing = NovaMotion.EmphasizedDecelerate))) togetherWith
              (fadeOut(NovaMotion.exitTween(130)) +
                slideOutVertically(targetOffsetY = { -it / 20 }, animationSpec = NovaMotion.exitTween(130)))
          } else {
            (slideInVertically(
              initialOffsetY = { -it / 16 },
              animationSpec = NovaMotion.screenOffsetSpring(),
            ) + fadeIn(tween(200, easing = NovaMotion.EmphasizedDecelerate))) togetherWith
              (fadeOut(NovaMotion.exitTween(130)) +
                slideOutVertically(targetOffsetY = { it / 20 }, animationSpec = NovaMotion.exitTween(130)))
          }
        },
        label = "global_search_transition",
        modifier = Modifier.fillMaxSize(),
      ) { searchActive ->
        if (searchActive) {
          GlobalSearchResultsView(
            query = searchQuery.trim(),
            results = globalSearchResults,
            currentUserId = currentUserId,
            myDisplayName = myProfile?.displayName.orEmpty(),
            peerMap = peerMap,
            chatPrefs = chatPrefs,
            chatDrafts = chatDrafts,
            blockedUserIds = blockedUserIds,
            selectedChatId = selectedChatId,
            timeFormat = timeFormat,
            onSelectChat = { room ->
              onRecordSearchQuery(searchQuery)
              onSelectChat(room)
            },
            onOpenMessageResult = { room, msgId ->
              onRecordSearchQuery(searchQuery)
              onOpenMessageResult(room, msgId)
            },
            onOpenDirectWith = { person ->
              onRecordSearchQuery(searchQuery)
              onOpenDirectWith(person)
            },
            onInspectUser = { person ->
              onRecordSearchQuery(searchQuery)
              onInspectUser(person)
            },
            onJoinByLinkOrUsername = { linkOrUser ->
              onSearchQueryChange("")
              onSelectSearchFilter(SearchFilterCategory.ALL)
              onJoinByLinkOrUsername(linkOrUser)
            },
            onClearSearch = {
              onSearchQueryChange("")
              onSelectSearchFilter(SearchFilterCategory.ALL)
            },
            pinnedChatIds = pinnedChatIds,
            directContactUids = directContactUids,
            viewerSharesLastSeen = viewerSharesLastSeen,
            animatedAvatarsEnabled = animatedAvatarsEnabled,
            lockedChatIds = lockedChatIds,
            sessionUnlockedChatIds = sessionUnlockedChatIds,
            onTogglePinChat = onTogglePinChat,
          )
        } else {
          when (chatsState) {
            is UiState.Loading -> {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
              }
            }
            is UiState.Error -> {
              Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                  text = chatsState.message,
                  color = MaterialTheme.colorScheme.error,
                  style = MaterialTheme.typography.bodyMedium,
                )
              }
            }
            is UiState.Success -> {
              val filtered = remember(chatsState.data, selectedTab, activeFolder, chatPrefs, showPinnedOnly, pinnedChatIds) {
                chatsState.data.filter { room ->
                  val notArchived = chatPrefs[room.id]?.archived != true
                  val matchesPinned = !showPinnedOnly || room.id in pinnedChatIds
                  val matchesScope = if (activeFolder != null) {
                    room.parsedType != ChatType.AI && activeFolder.matches(room)
                  } else {
                    when (selectedTab) {
                      ChatFilterTab.ALL -> room.parsedType != ChatType.AI
                      ChatFilterTab.DIRECT -> room.parsedType == ChatType.DIRECT
                      ChatFilterTab.GROUP -> room.parsedType == ChatType.GROUP
                      ChatFilterTab.CHANNEL -> room.parsedType == ChatType.CHANNEL
                    }
                  }
                  notArchived && matchesPinned && matchesScope
                }
              }

              if (filtered.isEmpty() && archivedRooms.isEmpty()) {
                Box(
                  modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                      imageVector = if (activeFolder != null) Icons.Filled.Folder else Icons.Filled.Group,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(38.dp),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                      text = if (activeFolder != null) {
                        "В папке «${activeFolder.name}» пока нет чатов"
                      } else {
                        "Пока нет чатов в этой категории"
                      },
                      style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      text = when {
                        activeFolder != null -> "Добавьте чаты в папку или настройте фильтр типов"
                        selectedTab == ChatFilterTab.DIRECT ->
                          "Нажмите «Написать сообщение», чтобы начать защищённый личный чат"
                        else ->
                          "Нажмите «+», чтобы создать группу или канал с реакциями и комментариями"
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (activeFolder != null) {
                      Spacer(modifier = Modifier.height(8.dp))
                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                          onClick = { editingFolderDialog = activeFolder },
                          modifier = Modifier.testTag("edit_empty_folder_button"),
                        ) {
                          Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                          Spacer(modifier = Modifier.width(6.dp))
                          Text("Настроить")
                        }
                        TextButton(
                          onClick = { onDeleteFolder(activeFolder.id) },
                          modifier = Modifier.testTag("delete_empty_folder_button"),
                        ) {
                          Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Удалить папку",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                          )
                          Spacer(modifier = Modifier.width(4.dp))
                          Text("Удалить", color = MaterialTheme.colorScheme.error)
                        }
                      }
                    } else if (selectedTab == ChatFilterTab.DIRECT) {
                      Spacer(modifier = Modifier.height(8.dp))
                      FilledTonalButton(
                        onClick = { showWriteDirectSheet = true },
                        modifier = Modifier.testTag("empty_direct_write_button"),
                      ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Начать личный чат")
                      }
                    }
                  }
                }
              } else {
                val pinnedOrderMap = remember(pinnedChatIds) {
                  pinnedChatIds.withIndex().associate { it.value to it.index }
                }
                val distinctFiltered = remember(filtered, pinnedOrderMap) {
                  filtered.filter { it.id.isNotBlank() }
                    .distinctBy { it.id }
                    .sortedWith(compareBy<ChatRoom> { pinnedOrderMap[it.id] ?: Int.MAX_VALUE })
                }
                val chatListState = androidx.compose.foundation.lazy.rememberLazyListState()
                val chatListScope = rememberCoroutineScope()
                val showChatsScrollTop by remember {
                  derivedStateOf { chatListState.firstVisibleItemIndex > 4 }
                }
                LaunchedEffect(pinnedChatIds) {
                  if (chatListState.firstVisibleItemIndex <= 1) {
                    chatListState.scrollToItem(0)
                  }
                }
                PullToRefreshBox(
                  isRefreshing = isPullRefreshing,
                  onRefresh = {
                    if (!isPullRefreshing) {
                      listHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      isPullRefreshing = true
                      onRefreshChats()
                      refreshScope.launch {
                        delay(650L)
                        isPullRefreshing = false
                      }
                    }
                  },
                  modifier = Modifier.fillMaxSize().testTag("chats_pull_to_refresh"),
                ) {
                  LazyColumn(
                    state = chatListState,
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 108.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    if (activeFolder != null) {
                      item(key = "active_folder_banner", contentType = "ACTIVE_FOLDER_BANNER") {
                        Surface(
                          color = MaterialTheme.colorScheme.surfaceContainerLow,
                          shape = RoundedCornerShape(16.dp),
                          modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        ) {
                          Row(
                            modifier = Modifier
                              .fillMaxWidth()
                              .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                          ) {
                          Text(
                            text = "${activeFolder.emoji} ${activeFolder.name} • ${distinctFiltered.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                          )
                          TextButton(
                            onClick = { editingFolderDialog = activeFolder },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("edit_active_folder_button"),
                          ) {
                            Text("Настроить")
                          }
                          TextButton(
                            onClick = { onDeleteFolder(activeFolder.id) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("delete_active_folder_button"),
                          ) {
                            Text("Удалить", color = MaterialTheme.colorScheme.error)
                          }
                        }
                        }
                      }
                    }
                    if (archivedRooms.isNotEmpty() && activeFolder == null) {
                      item(key = "archived_folder_header", contentType = "ARCHIVED_FOLDER") {
                        ArchivedFolderRow(
                          archivedCount = archivedRooms.size,
                          previewTitles = archivedRooms.take(3).joinToString(", ") { room ->
                            val pUid = room.memberUids.firstOrNull { it != currentUserId }
                            resolveChatDisplayTitle(
                              room,
                              pUid?.let { peerMap[it] },
                              myProfile?.displayName.orEmpty(),
                              aliasOverride = pUid?.let { directAliases[it] }.orEmpty(),
                            )
                          },
                          onClick = { showArchivedSheet = true },
                          modifier = Modifier.animateItem(
                            fadeInSpec = NovaMotion.messageItemFadeInSpec(),
                            fadeOutSpec = NovaMotion.messageItemFadeOutSpec(),
                            placementSpec = NovaMotion.messageItemPlacementSpec(),
                          ),
                        )
                      }
                    }
                    if (distinctFiltered.isEmpty()) {
                      item(key = "all_archived_hint", contentType = "EMPTY_HINT") {
                        Box(
                          modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                          contentAlignment = Alignment.Center,
                        ) {
                          Text(
                            text = "Активные чаты в этой вкладке пусты. Проверьте папку «Архив».",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                      }
                    } else {
                      items(
                        items = distinctFiltered,
                        key = { it.id },
                        contentType = { it.chatType },
                      ) { room ->
                        val peerUid = room.memberUids.firstOrNull { it != currentUserId }
                        val peer = peerUid?.let { peerMap[it] }
                        val formattedTime = remember(room.id, room.updatedAt?.seconds) {
                          room.updatedAt?.toDate()?.let { timeFormat.format(it) }.orEmpty()
                        }
                        val isLockedChat = room.id in lockedChatIds
                        val isSessionUnlocked = !isLockedChat || room.id in sessionUnlockedChatIds
                        val isPinnedRoom = room.id in pinnedChatIds
                        val allowSwipeActions = room.parsedType != ChatType.AI
                        val animModifier = Modifier.animateItem(
                          fadeInSpec = NovaMotion.messageItemFadeInSpec(),
                          fadeOutSpec = NovaMotion.messageItemFadeOutSpec(),
                          placementSpec = NovaMotion.messageItemPlacementSpec(),
                        )
                        SwipeableChatListItem(
                          room = room,
                          isPinned = isPinnedRoom,
                          allowSwipeActions = allowSwipeActions,
                          onTogglePin = { onTogglePinChat(room) },
                          onToggleArchive = { onToggleArchiveChat(room) },
                          modifier = animModifier,
                        ) { itemMod ->
                          ChatListItemCard(
                            room = room,
                            currentUserId = currentUserId,
                            myDisplayName = myProfile?.displayName.orEmpty(),
                            peer = peer,
                            aliasOverride = peerUid?.let { directAliases[it] }.orEmpty(),
                            hasPeerNote = peerUid != null && !peerNotes[peerUid].isNullOrBlank(),
                            hasActiveStatusRing = peer != null && peer.userId in statusAuthorIds,
                            isPinned = isPinnedRoom,
                            isBiometricallyLocked = isLockedChat,
                            isBiometricUnlockedThisSession = isSessionUnlocked,
                            isPeerContact = peerUid != null && peerUid in directContactUids,
                            viewerSharesLastSeen = viewerSharesLastSeen,
                            isMuted = chatPrefs[room.id]?.muted == true,
                            isArchived = chatPrefs[room.id]?.archived == true,
                            isBlocked = peerUid != null && peerUid in blockedUserIds,
                            isSelected = selectedChatId == room.id,
                            draftText = chatDrafts[room.id].orEmpty(),
                            formattedTime = formattedTime,
                            highlightQuery = "",
                            onClick = { onSelectChat(room) },
                            onAvatarClick = {
                              if (peer != null) onInspectUser(peer) else onSelectChat(room)
                            },
                            onTogglePin = { onTogglePinChat(room) },
                            onToggleBiometricLock = { locked -> onToggleChatBiometricLock(room, locked) },
                            onAssignToFolder = { assignFolderForRoom = room },
                            onDeleteChat = { onDeleteChat(room) },
                            onLeaveChat = { onLeaveChat(room) },
                            onToggleArchive = { onToggleArchiveChat(room) },
                            animatedAvatarsEnabled = animatedAvatarsEnabled,
                            modifier = itemMod,
                          )
                        }
                      }
                    }
                  }
                  androidx.compose.animation.AnimatedVisibility(
                    visible = showChatsScrollTop,
                    enter = fadeIn(NovaMotion.standardTween(160)) + scaleIn(initialScale = 0.85f),
                    exit = fadeOut(NovaMotion.exitTween(120)) + scaleOut(targetScale = 0.85f),
                    modifier = Modifier
                      .align(Alignment.BottomStart)
                      .padding(start = 16.dp, bottom = 18.dp),
                  ) {
                    Surface(
                      shape = CircleShape,
                      color = MaterialTheme.colorScheme.secondaryContainer,
                      tonalElevation = 4.dp,
                      shadowElevation = 4.dp,
                      modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                          chatListScope.launch { chatListState.animateScrollToItem(0) }
                        }
                        .testTag("chats_scroll_to_top_button"),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.KeyboardArrowUp,
                          contentDescription = "Наверх",
                          tint = MaterialTheme.colorScheme.onSecondaryContainer,
                          modifier = Modifier.size(18.dp),
                        )
                        Text(
                          text = "Наверх",
                          style = MaterialTheme.typography.labelLarge,
                          color = MaterialTheme.colorScheme.onSecondaryContainer,
                          fontWeight = FontWeight.SemiBold,
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showWriteDirectSheet) {
    ModalBottomSheet(onDismissRequest = { showWriteDirectSheet = false }) {
      DirectMessagePickerSheet(
        directoryUsers = directoryUsers.filter { it.userId != currentUserId },
        blockedUserIds = blockedUserIds,
        onOpenSavedNotes = {
          showWriteDirectSheet = false
          onOpenSavedNotes()
        },
        onSelectUserToWrite = { peer ->
          showWriteDirectSheet = false
          onOpenDirectWith(peer)
        },
        onInspectProfile = { peer ->
          showWriteDirectSheet = false
          onInspectUser(peer)
        },
        onFindByNovaId = { novaIdInput ->
          showWriteDirectSheet = false
          onFindAndOpenByNovaId(novaIdInput)
        },
        onScanQrContact = {
          showWriteDirectSheet = false
          onOpenQrContactSheet(true)
        },
      )
    }
  }

  if (showCreateSheet) {
    ModalBottomSheet(onDismissRequest = { showCreateSheet = false }) {
      CreateGroupOrChannelSheet(
        currentUserId = currentUserId,
        directoryUsers = directoryUsers.filter { it.userId != currentUserId },
        directContactUids = directContactUids,
        onCreate = { type, title, desc, members, isPublic, preset, username ->
          showCreateSheet = false
          onCreateGroupOrChannel(type, title, desc, members, isPublic, preset, username)
        },
      )
    }
  }

  if (showJoinByLinkDialog) {
    AlertDialog(
      onDismissRequest = { showJoinByLinkDialog = false },
      modifier = Modifier.testTag("join_by_link_dialog"),
      icon = {
        Icon(
          imageVector = Icons.Filled.Link,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
      },
      title = { Text("Войти по ссылке или @username") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Вставьте приглашение вида https://notechat.me/+... , https://notechat.me/name или @username публичной или приватной группы / канала.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = joinLinkInput,
            onValueChange = { joinLinkInput = it.take(120) },
            placeholder = { Text("https://notechat.me/+... или @username") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("join_by_link_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val target = joinLinkInput.trim()
            showJoinByLinkDialog = false
            joinLinkInput = ""
            if (target.isNotEmpty()) onJoinByLinkOrUsername(target)
          },
          enabled = joinLinkInput.trim().length >= 4,
          modifier = Modifier.testTag("confirm_join_by_link_button"),
        ) {
          Text("Войти")
        }
      },
      dismissButton = {
        TextButton(onClick = { showJoinByLinkDialog = false }) {
          Text("Отмена")
        }
      },
    )
  }

  if (showArchivedSheet) {
    ModalBottomSheet(onDismissRequest = { showArchivedSheet = false }) {
      ArchivedChatsSheet(
        archivedRooms = archivedRooms,
        currentUserId = currentUserId,
        myDisplayName = myProfile?.displayName.orEmpty(),
        peerMap = peerMap,
        directAliases = directAliases,
        chatPrefs = chatPrefs,
        timeFormat = timeFormat,
        onOpenChat = { room ->
          showArchivedSheet = false
          onSelectChat(room)
        },
        onUnarchiveChat = { room ->
          onToggleArchiveChat(room)
        },
      )
    }
  }

  val targetFolderToEdit = editingFolderDialog
  if (showNewFolderDialog || targetFolderToEdit != null) {
    FolderEditorDialog(
      existingFolder = targetFolderToEdit,
      allRooms = allRooms.filter { it.id.isNotBlank() && it.parsedType != ChatType.AI },
      currentUserId = currentUserId,
      myDisplayName = myProfile?.displayName.orEmpty(),
      peerMap = peerMap,
      onSave = { id, name, emoji, chatIds, types ->
        onSaveFolder(id, name, emoji, chatIds, types)
        showNewFolderDialog = false
        editingFolderDialog = null
      },
      onDelete = targetFolderToEdit?.let { f ->
        {
          onDeleteFolder(f.id)
          editingFolderDialog = null
        }
      },
      onDismiss = {
        showNewFolderDialog = false
        editingFolderDialog = null
      },
    )
  }

  if (showManageFoldersDialog) {
    ManageFoldersDialog(
      folders = chatFolders,
      onCreateFolder = {
        showManageFoldersDialog = false
        showNewFolderDialog = true
      },
      onEditFolder = { folder ->
        showManageFoldersDialog = false
        editingFolderDialog = folder
      },
      onDeleteFolder = { folder ->
        onDeleteFolder(folder.id)
      },
      onDismiss = { showManageFoldersDialog = false },
    )
  }

  val folderTargetRoom = assignFolderForRoom
  if (folderTargetRoom != null) {
    AssignChatToFolderDialog(
      room = folderTargetRoom,
      roomTitle = resolveChatDisplayTitle(
        folderTargetRoom,
        folderTargetRoom.memberUids.firstOrNull { it != currentUserId }?.let { peerMap[it] },
        myProfile?.displayName.orEmpty(),
      ),
      folders = chatFolders,
      onToggleInFolder = { folderId ->
        onToggleChatInFolder(folderId, folderTargetRoom.id)
      },
      onCreateNewFolder = {
        assignFolderForRoom = null
        showNewFolderDialog = true
      },
      onDismiss = { assignFolderForRoom = null },
    )
  }
}

@Composable
private fun CreateGroupOrChannelSheet(
  currentUserId: String,
  directoryUsers: List<DirectoryProfile>,
  directContactUids: Set<String> = emptySet(),
  onCreate: (ChatType, String, String, List<String>, Boolean, String, String) -> Unit,
) {
  var selectedType by remember { mutableStateOf(ChatType.GROUP) }
  var title by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var usernameInput by remember { mutableStateOf("") }
  var publicRoom by remember { mutableStateOf(true) }
  var selectedPreset by remember { mutableStateOf("nova_indigo") }
  val selectedMemberIds = remember { mutableStateListOf<String>() }
  val cleanUsername = remember(usernameInput) { NovaChatLinks.normalizeUsername(usernameInput) }
  val isUsernameValid = remember(cleanUsername) { NovaChatLinks.isValidUsername(cleanUsername, allowEmpty = true) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text("Создать группу или канал", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
      SegmentedButton(
        selected = selectedType == ChatType.GROUP,
        onClick = { selectedType = ChatType.GROUP },
        shape = SegmentedButtonDefaults.itemShape(0, 2),
        modifier = Modifier.testTag("create_type_group"),
      ) { Text("Группа") }
      SegmentedButton(
        selected = selectedType == ChatType.CHANNEL,
        onClick = { selectedType = ChatType.CHANNEL },
        shape = SegmentedButtonDefaults.itemShape(1, 2),
        modifier = Modifier.testTag("create_type_channel"),
      ) { Text("Канал") }
    }

    OutlinedTextField(
      value = title,
      onValueChange = { title = it.take(80) },
      label = { Text(if (selectedType == ChatType.CHANNEL) "Название канала" else "Название группы") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("create_room_title_input"),
    )

    OutlinedTextField(
      value = usernameInput,
      onValueChange = { usernameInput = it.take(48) },
      label = { Text("Юзернейм / ссылка (необязательно)") },
      placeholder = { Text(if (selectedType == ChatType.CHANNEL) "my_channel" else "my_group") },
      prefix = { Text("notechat.me/") },
      singleLine = true,
      isError = cleanUsername.isNotEmpty() && !isUsernameValid,
      supportingText = {
        val text = when {
          cleanUsername.isNotEmpty() && !isUsernameValid ->
            "3–32 символа: строчные буквы a-z, цифры и _"
          cleanUsername.isNotEmpty() ->
            "Ссылка: https://notechat.me/$cleanUsername • инвайт notechat.me/+... создастся автоматически"
          else ->
            "Приватная инвайт-ссылка https://notechat.me/+... будет создана автоматически"
        }
        Text(text, style = MaterialTheme.typography.labelSmall)
      },
      modifier = Modifier.fillMaxWidth().testTag("create_room_username_input"),
    )

    OutlinedTextField(
      value = description,
      onValueChange = { description = it.take(240) },
      label = { Text("Описание") },
      maxLines = 2,
      modifier = Modifier.fillMaxWidth().testTag("create_room_desc_input"),
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (publicRoom) "Публичный доступ" else "Приватный доступ (по инвайту)",
          style = MaterialTheme.typography.titleSmall,
        )
        Text(
          text = if (publicRoom) {
            "Комната видна по @username и поиску в Notechat"
          } else {
            "Вход только по приватной ссылке notechat.me/+... или @username"
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Switch(
        checked = publicRoom,
        onCheckedChange = { publicRoom = it },
        modifier = Modifier.testTag("create_room_public_switch"),
      )
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      items(AVATAR_PRESETS.take(6)) { preset ->
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .clickable { selectedPreset = preset.id }
            .padding(2.dp),
          contentAlignment = Alignment.Center,
        ) {
          NovaAvatar(
            displayName = title.ifBlank { preset.label },
            avatarPreset = preset.id,
            size = 42.dp,
            showStatusBadge = false,
          )
          if (selectedPreset == preset.id) {
            Box(
              modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
            }
          }
        }
      }
    }

    if (directoryUsers.isNotEmpty()) {
      Text("Добавить участников", style = MaterialTheme.typography.labelLarge)
      LazyColumn(modifier = Modifier.height(100.dp)) {
        items(directoryUsers, key = { it.userId }) { user ->
          val canInvite = user.canBeAddedToGroupBy(user.userId in directContactUids)
          val checked = canInvite && user.userId in selectedMemberIds
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable(enabled = canInvite) {
                if (checked) selectedMemberIds.remove(user.userId) else selectedMemberIds.add(user.userId)
              }
              .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Checkbox(
              checked = checked,
              enabled = canInvite,
              onCheckedChange = {
                if (it) selectedMemberIds.add(user.userId) else selectedMemberIds.remove(user.userId)
              },
            )
            NovaAvatar(
              displayName = user.displayName,
              avatarUrl = user.avatarUrl,
              avatarPreset = user.avatarPreset,
              status = user.parsedStatus,
              animatePulse = false,
              size = 34.dp,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(user.displayName, style = MaterialTheme.typography.bodyMedium)
              if (!canInvite) {
                Text(
                  text = "Запрещено настройками приватности",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }

    Button(
      onClick = {
        onCreate(
          selectedType,
          title,
          description,
          (listOf(currentUserId) + selectedMemberIds).distinct(),
          publicRoom,
          selectedPreset,
          cleanUsername,
        )
      },
      enabled = title.isNotBlank() && isUsernameValid,
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("confirm_create_room_button"),
    ) {
      Text(if (selectedType == ChatType.CHANNEL) "Создать канал" else "Создать группу")
    }
    Spacer(modifier = Modifier.height(12.dp))
  }
}

@Composable
private fun DirectMessagePickerSheet(
  directoryUsers: List<DirectoryProfile>,
  blockedUserIds: Set<String>,
  onOpenSavedNotes: () -> Unit,
  onSelectUserToWrite: (DirectoryProfile) -> Unit,
  onInspectProfile: (DirectoryProfile) -> Unit,
  onFindByNovaId: (String) -> Unit,
  onScanQrContact: () -> Unit = {},
) {
  var filterText by remember { mutableStateOf("") }
  val filteredUsers = remember(directoryUsers, filterText) {
    val q = filterText.trim()
    if (q.isEmpty()) directoryUsers
    else directoryUsers.filter {
      it.displayName.contains(q, ignoreCase = true) ||
        it.novaId.contains(q, ignoreCase = true) ||
        it.bio.contains(q, ignoreCase = true)
    }
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text(
      text = "Написать сообщение",
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = "Выберите пользователя для личного чата (E2EE), отсканируйте QR друга или введите Notechat ID.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    FilledTonalButton(
      onClick = onScanQrContact,
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .testTag("dm_picker_scan_qr_button"),
    ) {
      Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Text("Добавить друга по QR-коду")
    }

    Surface(
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onOpenSavedNotes)
        .testTag("dm_picker_saved_notes"),
    ) {
      Row(
        modifier = Modifier.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Bookmark,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Избранное (Личный чат с собой)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "Личные заметки, фото и файлы в облаке Firestore с E2EE",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    OutlinedTextField(
      value = filterText,
      onValueChange = { filterText = it },
      placeholder = { Text("Имя или Notechat ID...") },
      leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("dm_picker_search_input"),
    )

    if (filteredUsers.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(140.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = if (directoryUsers.isEmpty()) "Других пользователей пока нет в списке" else "Никого не найдено в списке",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (filterText.trim().length >= 3) {
            FilledTonalButton(
              onClick = { onFindByNovaId(filterText.trim()) },
              modifier = Modifier.testTag("dm_picker_lookup_nova_id_button"),
            ) {
              Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Найти по Notechat ID: ${filterText.trim()}")
            }
          }
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 200.dp, max = 340.dp)
          .testTag("dm_picker_users_list"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(filteredUsers, key = { it.userId }) { user ->
          val isBlocked = user.userId in blockedUserIds
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(20.dp))
              .clickable { onSelectUserToWrite(user) }
              .testTag("dm_picker_user_${user.userId}"),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              NovaAvatar(
                displayName = user.displayName,
                avatarUrl = user.avatarUrl,
                avatarPreset = user.avatarPreset,
                status = user.parsedStatus,
                animatePulse = false,
                size = 44.dp,
                modifier = Modifier
                  .clip(CircleShape)
                  .clickable { onInspectProfile(user) },
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (isBlocked) "🚫 ${user.displayName}" else user.displayName,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${user.novaId} • ${user.parsedStatus.labelRu}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              FilledTonalButton(
                onClick = { onSelectUserToWrite(user) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 48.dp),
              ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Написать")
              }
            }
          }
        }
      }
    }
    Spacer(modifier = Modifier.height(10.dp))
  }
}

internal fun resolveChatDisplayTitle(
  room: ChatRoom,
  peer: DirectoryProfile?,
  myDisplayName: String = "",
  aliasOverride: String = "",
): String {
  if (room.parsedType != ChatType.DIRECT) return room.title
  if (aliasOverride.isNotBlank()) return aliasOverride.trim()
  if (peer != null) {
    if (peer.displayName.isNotBlank()) return peer.displayName
    if (peer.novaId.isNotBlank()) return peer.novaId
  }
  val senderName = room.lastMessageSenderName.trim()
  if (senderName.isNotBlank() &&
    senderName != "Nova" &&
    senderName != "Notechat" &&
    (myDisplayName.isBlank() || !senderName.equals(myDisplayName.trim(), ignoreCase = true))
  ) {
    return senderName
  }
  return room.title.ifBlank { "Личный чат" }
}

@Composable
private fun FolderEditorDialog(
  existingFolder: ChatFolder?,
  allRooms: List<ChatRoom>,
  currentUserId: String,
  myDisplayName: String,
  peerMap: Map<String, DirectoryProfile>,
  onSave: (id: String?, name: String, emoji: String, chatIds: Set<String>, includedTypes: Set<ChatType>) -> Unit,
  onDelete: (() -> Unit)?,
  onDismiss: () -> Unit,
) {
  var nameInput by remember(existingFolder?.id) { mutableStateOf(existingFolder?.name.orEmpty()) }
  var emojiInput by remember(existingFolder?.id) { mutableStateOf(existingFolder?.emoji ?: "💼") }
  var selectedChatIds by remember(existingFolder?.id) { mutableStateOf(existingFolder?.chatIds.orEmpty()) }
  var selectedTypes by remember(existingFolder?.id) { mutableStateOf(existingFolder?.includedTypes.orEmpty()) }
  val folderEmojis = remember { listOf("💼", "🏠", "📢", "⭐", "🎮", "🔒", "📁") }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("folder_editor_dialog"),
    title = {
      Text(if (existingFolder == null) "Новая папка чатов" else "Настройка папки")
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = nameInput,
          onValueChange = { nameInput = it.take(28) },
          label = { Text("Название (например: Работа)") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("folder_name_input"),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(folderEmojis) { em ->
            FilterChip(
              selected = emojiInput == em,
              onClick = { emojiInput = em },
              label = { Text(em) },
            )
          }
        }
        Text("Автоматически включать типы", style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf(
            ChatType.DIRECT to "Личные",
            ChatType.GROUP to "Группы",
            ChatType.CHANNEL to "Каналы",
          ).forEach { (type, label) ->
            val checked = type in selectedTypes
            FilterChip(
              selected = checked,
              onClick = {
                selectedTypes = if (checked) selectedTypes - type else selectedTypes + type
              },
              label = { Text(label) },
              modifier = Modifier.testTag("folder_type_chip_${type.name}"),
            )
          }
        }
        if (allRooms.isNotEmpty()) {
          Text("Чаты в папке (${selectedChatIds.size})", style = MaterialTheme.typography.labelLarge)
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            allRooms.take(30).forEach { room ->
              val peerUid = room.memberUids.firstOrNull { it != currentUserId }
              val title = resolveChatDisplayTitle(room, peerUid?.let { peerMap[it] }, myDisplayName)
              val checked = room.id in selectedChatIds
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable {
                    selectedChatIds = if (checked) selectedChatIds - room.id else selectedChatIds + room.id
                  }
                  .padding(vertical = 4.dp),
              ) {
                Checkbox(
                  checked = checked,
                  onCheckedChange = {
                    selectedChatIds = if (it) selectedChatIds + room.id else selectedChatIds - room.id
                  },
                )
                Text(
                  text = title,
                  style = MaterialTheme.typography.bodyMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(existingFolder?.id, nameInput.trim(), emojiInput, selectedChatIds, selectedTypes)
        },
        enabled = nameInput.trim().isNotEmpty(),
        modifier = Modifier.testTag("save_folder_button"),
      ) {
        Text("Сохранить")
      }
    },
    dismissButton = {
      Row {
        if (onDelete != null) {
          TextButton(
            onClick = onDelete,
            modifier = Modifier.testTag("delete_folder_button"),
          ) {
            Text("Удалить", color = MaterialTheme.colorScheme.error)
          }
        }
        TextButton(onClick = onDismiss) {
          Text("Отмена")
        }
      }
    },
  )
}

@Composable
private fun AssignChatToFolderDialog(
  room: ChatRoom,
  roomTitle: String,
  folders: List<ChatFolder>,
  onToggleInFolder: (String) -> Unit,
  onCreateNewFolder: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("assign_folder_dialog"),
    title = { Text("Папки для «$roomTitle»", maxLines = 1, overflow = TextOverflow.Ellipsis) },
    text = {
      if (folders.isEmpty()) {
        Text(
          text = "У вас пока нет папок. Создайте первую папку, например «Работа» или «Личное».",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          folders.forEach { folder ->
            val inFolder = room.id in folder.chatIds
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onToggleInFolder(folder.id) }
                .padding(vertical = 4.dp)
                .testTag("assign_folder_row_${folder.id}"),
            ) {
              Checkbox(
                checked = inFolder,
                onCheckedChange = { onToggleInFolder(folder.id) },
              )
              Text(
                text = "${folder.emoji} ${folder.name}",
                style = MaterialTheme.typography.bodyLarge,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("Готово")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onCreateNewFolder,
        modifier = Modifier.testTag("assign_dialog_create_folder_button"),
      ) {
        Text("Новая папка")
      }
    },
  )
}

@Composable
private fun ArchivedChatsSheet(
  archivedRooms: List<ChatRoom>,
  currentUserId: String,
  myDisplayName: String,
  peerMap: Map<String, DirectoryProfile>,
  directAliases: Map<String, String> = emptyMap(),
  chatPrefs: Map<String, PrivateUserDoc>,
  timeFormat: SimpleDateFormat,
  onOpenChat: (ChatRoom) -> Unit,
  onUnarchiveChat: (ChatRoom) -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 8.dp)
      .testTag("archived_chats_sheet"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(Icons.Filled.Archive, contentDescription = null, tint = NovaCyan)
      Text(
        text = "Архив чатов (${archivedRooms.size})",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    }
    Text(
      text = "Здесь хранятся скрытые из основного списка переписки. Нажмите на чат, чтобы открыть, или на иконку справа — чтобы вернуть его.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (archivedRooms.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(140.dp)
          .testTag("archived_chats_empty"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "В архиве пока нет чатов. Удерживайте любой чат в списке, чтобы переместить его в архив.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .height(340.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
      ) {
        items(archivedRooms, key = { "archived_${it.id}" }) { room ->
          val peerUid = room.memberUids.firstOrNull { it != currentUserId }
          val peer = peerUid?.let { peerMap[it] }
          val displayTitle = resolveChatDisplayTitle(
            room,
            peer,
            myDisplayName,
            aliasOverride = peerUid?.let { directAliases[it] }.orEmpty(),
          )
          val formattedTime = room.updatedAt?.toDate()?.let { timeFormat.format(it) }.orEmpty()
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable { onOpenChat(room) }
              .testTag("archived_chat_item_${room.id}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              NovaAvatar(
                displayName = displayTitle,
                avatarUrl = peer?.avatarUrl.orEmpty(),
                avatarPreset = peer?.avatarPreset?.takeIf { room.parsedType == ChatType.DIRECT && it.isNotBlank() } ?: room.avatarPreset,
                status = if (room.parsedType == ChatType.DIRECT) peer?.parsedStatus else null,
                isOnline = peer?.isActivelyOnline() ?: true,
                showStatusBadge = room.parsedType == ChatType.DIRECT,
                animatePulse = false,
                size = 42.dp,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = displayTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                val sub = buildString {
                  if (formattedTime.isNotBlank()) append("$formattedTime • ")
                  append(room.lastMessagePreview.ifBlank { room.parsedType.labelRu })
                }
                Text(
                  text = sub,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (chatPrefs[room.id]?.muted == true) {
                Icon(
                  imageVector = Icons.Filled.NotificationsOff,
                  contentDescription = "Без звука",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
              }
              IconButton(
                onClick = { onUnarchiveChat(room) },
                modifier = Modifier.testTag("unarchive_chat_${room.id}"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Unarchive,
                  contentDescription = "Вернуть из архива",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }
    }
    Spacer(modifier = Modifier.height(10.dp))
  }
}

@Composable
private fun ManageFoldersDialog(
  folders: List<ChatFolder>,
  onCreateFolder: () -> Unit,
  onEditFolder: (ChatFolder) -> Unit,
  onDeleteFolder: (ChatFolder) -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("manage_folders_dialog"),
    title = { Text("Управление папками") },
    text = {
      if (folders.isEmpty()) {
        Text(
          text = "Пользовательских папок больше нет.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          folders.forEach { folder ->
            Surface(
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("manage_folder_row_${folder.id}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${folder.emoji} ${folder.name}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                IconButton(
                  onClick = { onEditFolder(folder) },
                  modifier = Modifier.testTag("manage_edit_folder_${folder.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Редактировать папку ${folder.name}",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
                IconButton(
                  onClick = { onDeleteFolder(folder) },
                  modifier = Modifier.testTag("manage_delete_folder_${folder.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Удалить папку ${folder.name}",
                    tint = MaterialTheme.colorScheme.error,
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
        onClick = onDismiss,
        modifier = Modifier.testTag("manage_folders_done_button"),
      ) {
        Text("Готово")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onCreateFolder,
        modifier = Modifier.testTag("manage_folders_create_button"),
      ) {
        Text("Новая папка")
      }
    },
  )
}


