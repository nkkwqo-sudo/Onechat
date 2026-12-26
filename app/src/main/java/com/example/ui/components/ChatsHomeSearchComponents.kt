package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatRoom
import com.example.data.model.DirectoryProfile
import com.example.data.model.GlobalSearchResults
import com.example.data.model.LocalNovaStrings
import com.example.data.model.MessageSearchHit
import com.example.data.model.NovaChatLinks
import com.example.data.model.PrivateUserDoc
import com.example.data.model.SearchFilterCategory
import com.example.ui.screens.resolveChatDisplayTitle
import com.example.ui.theme.NovaMotion
import java.text.SimpleDateFormat

@Composable
internal fun NetworkStatusHeaderBadge(
  isOnline: Boolean,
  compact: Boolean = false,
  onClick: (() -> Unit)? = null,
  badgeTestTag: String = "header_network_status_indicator",
  modifier: Modifier = Modifier,
) {
  val liquidGlass = LocalNovaLiquidGlassEnabled.current
  val isDark = isNovaDarkSurface()
  val onlineAccent = Color(0xFF10B981)
  val offlineAccent = MaterialTheme.colorScheme.error

  val pillBg by animateColorAsState(
    targetValue = if (isOnline) {
      onlineAccent.copy(alpha = if (liquidGlass) (if (isDark) 0.16f else 0.14f) else 0.13f)
    } else {
      offlineAccent.copy(alpha = if (liquidGlass) (if (isDark) 0.24f else 0.18f) else 0.16f)
    },
    animationSpec = tween(260),
    label = "network_badge_bg",
  )
  val borderColor by animateColorAsState(
    targetValue = if (isOnline) {
      onlineAccent.copy(alpha = 0.42f)
    } else {
      offlineAccent.copy(alpha = 0.55f)
    },
    animationSpec = tween(260),
    label = "network_badge_border",
  )
  val fgColor by animateColorAsState(
    targetValue = if (isOnline) onlineAccent else offlineAccent,
    animationSpec = tween(260),
    label = "network_badge_fg",
  )

  val pulseTransition = rememberInfiniteTransition(label = "network_dot_pulse")
  val pulseAlpha by pulseTransition.animateFloat(
    initialValue = if (isOnline) 0.55f else 1f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1200),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "network_dot_alpha",
  )

  val uiStrings = LocalNovaStrings.current
  val statusLabel = if (isOnline) uiStrings.networkOnlineShort else uiStrings.networkOfflineShort
  val semanticLabel = if (uiStrings.networkOnlineShort == "Онлайн") {
    "Сетевое соединение: $statusLabel"
  } else {
    "${uiStrings.networkOnlineShort}/${uiStrings.networkOfflineShort}: $statusLabel"
  }

  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
      .semantics(mergeDescendants = true) {
        contentDescription = semanticLabel
      }
      .then(
        if (onClick != null) {
          Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
        } else {
          Modifier
        },
      )
      .testTag(badgeTestTag),
  ) {
    Surface(
      color = pillBg,
      shape = RoundedCornerShape(50),
      border = BorderStroke(0.8.dp, borderColor),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp),
        modifier = Modifier.padding(
          horizontal = if (compact) 7.dp else 9.dp,
          vertical = if (compact) 3.dp else 4.dp,
        ),
      ) {
        if (isOnline) {
          Box(
            modifier = Modifier
              .size(if (compact) 6.dp else 7.dp)
              .alpha(pulseAlpha)
              .clip(CircleShape)
              .background(onlineAccent),
          )
        } else {
          Icon(
            imageVector = Icons.Filled.WifiOff,
            contentDescription = null,
            tint = offlineAccent,
            modifier = Modifier.size(if (compact) 11.dp else 13.dp),
          )
        }
        Text(
          text = statusLabel,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color = fgColor,
          maxLines = 1,
          softWrap = false,
        )
      }
    }
  }
}

@Composable
internal fun ChatsHomeSearchBar(
  searchQuery: String,
  isSearching: Boolean,
  searchFieldFocused: Boolean,
  searchFilterCategory: SearchFilterCategory,
  recentSearches: List<String>,
  onSearchQueryChange: (String) -> Unit,
  onFocusChange: (Boolean) -> Unit,
  onSelectSearchFilter: (SearchFilterCategory) -> Unit,
  onUseRecentSearch: (String) -> Unit,
  onRemoveRecentSearch: (String) -> Unit,
  onClearRecentSearches: () -> Unit,
  onOpenMusicPlayer: (() -> Unit)? = null,
  activeMatchesCount: Int = 0,
  modifier: Modifier = Modifier,
) {
  val uiStrings = LocalNovaStrings.current
  val liquidGlass = LocalNovaLiquidGlassEnabled.current
  val isDark = isNovaDarkSurface()
  val focusManager = LocalFocusManager.current
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (liquidGlass) {
          MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.28f else 0.48f)
        } else {
          MaterialTheme.colorScheme.surfaceContainer
        },
        border = if (liquidGlass) {
          rememberLiquidGlassBorder(
            accentColor = MaterialTheme.colorScheme.primary,
            highlighted = searchFieldFocused || isSearching,
            width = 0.7.dp,
          )
        } else {
          null
        },
        modifier = Modifier
          .weight(1f)
          .then(if (liquidGlass) Modifier.clip(RoundedCornerShape(24.dp)).novaLiquidGlassSheen(intensity = 0.55f) else Modifier),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth(),
        ) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
              Text(
                text = uiStrings.searchChatsPlaceholder,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            leadingIcon = {
              Icon(
                Icons.Filled.Search,
                contentDescription = null,
                tint = if (searchFieldFocused || isSearching) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
              )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent,
              focusedBorderColor = Color.Transparent,
              unfocusedBorderColor = Color.Transparent,
            ),
            modifier = Modifier
              .weight(1f)
              .onFocusChanged { onFocusChange(it.isFocused) }
              .testTag("chats_search_input"),
          )
          if (isSearching && activeMatchesCount > 0) {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(50),
              modifier = Modifier
                .padding(end = 2.dp)
                .testTag("search_instant_count_badge"),
            ) {
              Text(
                text = "$activeMatchesCount",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
          if (isSearching) {
            IconButton(
              onClick = {
                onSearchQueryChange("")
                onSelectSearchFilter(SearchFilterCategory.ALL)
                focusManager.clearFocus()
              },
              modifier = Modifier.testTag("clear_search_button"),
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Очистить поиск")
            }
          }
        }
      }
      if (onOpenMusicPlayer != null) {
        Surface(
          color = if (liquidGlass) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.28f else 0.48f)
          } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
          },
          border = if (liquidGlass) {
            rememberLiquidGlassBorder(
              accentColor = MaterialTheme.colorScheme.primary,
              highlighted = true,
              width = 0.75.dp,
            )
          } else {
            null
          },
          shape = CircleShape,
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .then(if (liquidGlass) Modifier.novaLiquidGlassSheen(accentColor = MaterialTheme.colorScheme.primary, intensity = 0.7f) else Modifier)
            .clickable(onClick = onOpenMusicPlayer)
            .testTag("open_music_player_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.MusicNote,
              contentDescription = "Музыкальный плеер",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }
    }

    AnimatedVisibility(
      visible = isSearching || searchFieldFocused,
      enter = expandVertically(
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
      ) + fadeIn(tween(200)),
      exit = shrinkVertically(tween(160)) + fadeOut(tween(130)),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.testTag("search_filter_chips_row"),
        ) {
          items(SearchFilterCategory.entries) { category ->
            FilterChip(
              selected = searchFilterCategory == category,
              onClick = { onSelectSearchFilter(category) },
              label = { Text(category.labelRu, style = MaterialTheme.typography.labelMedium) },
              modifier = Modifier.testTag("search_filter_chip_${category.name}"),
            )
          }
        }
        if (searchQuery.isBlank() && recentSearches.isNotEmpty()) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 4.dp)
              .testTag("recent_searches_panel"),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.History,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(15.dp),
                )
                Text(
                  text = "Недавние запросы",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              TextButton(
                onClick = onClearRecentSearches,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.testTag("clear_recent_searches_button"),
              ) {
                Text("Очистить", style = MaterialTheme.typography.labelSmall)
              }
            }
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              items(recentSearches.size, key = { "recent_${recentSearches[it]}" }) { idx ->
                val itemQuery = recentSearches[idx]
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainerHigh,
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier.clip(RoundedCornerShape(16.dp)),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Box(
                      modifier = Modifier
                        .clickable { onUseRecentSearch(itemQuery) }
                        .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                        .testTag("recent_search_chip_$idx"),
                    ) {
                      Text(
                        text = itemQuery,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Box(
                      contentAlignment = Alignment.Center,
                      modifier = Modifier
                        .padding(end = 2.dp)
                        .minimumInteractiveComponentSize()
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable { onRemoveRecentSearch(itemQuery) }
                        .testTag("remove_recent_search_$idx"),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Удалить из недавних",
                        modifier = Modifier.size(14.dp),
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

@Composable
internal fun GlobalSearchResultsView(
  query: String,
  results: GlobalSearchResults,
  currentUserId: String,
  myDisplayName: String = "",
  peerMap: Map<String, DirectoryProfile>,
  chatPrefs: Map<String, PrivateUserDoc>,
  chatDrafts: Map<String, String> = emptyMap(),
  directAliases: Map<String, String> = emptyMap(),
  blockedUserIds: Set<String>,
  selectedChatId: String?,
  timeFormat: SimpleDateFormat,
  onSelectChat: (ChatRoom) -> Unit,
  onOpenMessageResult: (ChatRoom, String) -> Unit,
  onOpenDirectWith: (DirectoryProfile) -> Unit,
  onInspectUser: (DirectoryProfile) -> Unit,
  onJoinByLinkOrUsername: (String) -> Unit = {},
  onClearSearch: () -> Unit,
  pinnedChatIds: List<String> = emptyList(),
  directContactUids: Set<String> = emptySet(),
  viewerSharesLastSeen: Boolean = true,
  animatedAvatarsEnabled: Boolean = true,
  lockedChatIds: Set<String> = emptySet(),
  sessionUnlockedChatIds: Set<String> = emptySet(),
  onTogglePinChat: (ChatRoom) -> Unit = {},
) {
  val totalFound =
    results.matchingChats.size + results.matchingContacts.size + results.matchingMessages.size
  val looksLikeJoinTarget = remember(query) { NovaChatLinks.parseJoinTarget(query) != null }
  val (activeMatchedChats, archivedMatchedChats) = remember(results.matchingChats, chatPrefs) {
    results.matchingChats.partition { chatPrefs[it.id]?.archived != true }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    if (looksLikeJoinTarget) {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 6.dp)
          .clip(RoundedCornerShape(16.dp))
          .clickable { onJoinByLinkOrUsername(query) }
          .testTag("search_join_by_link_button"),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(Icons.Filled.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Присоединиться по ссылке / @username",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = query,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Text("Открыть", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
      }
    }

    AnimatedVisibility(visible = results.isSearchingMessages) {
      LinearProgressIndicator(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 4.dp)
          .testTag("global_search_progress"),
      )
    }

    if (totalFound == 0 && !results.isSearchingMessages && !looksLikeJoinTarget) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(24.dp)
          .testTag("global_search_empty"),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Icon(
            imageVector = Icons.Filled.SearchOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(52.dp),
          )
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = if (query.isBlank() && results.filterCategory != SearchFilterCategory.ALL) {
              "В категории «${results.filterCategory.labelRu}» ничего не найдено"
            } else {
              "По запросу «$query» ничего не найдено"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = if (query.isBlank() && results.filterCategory != SearchFilterCategory.ALL) {
              "Выберите другую категорию или введите запрос для поиска"
            } else {
              "Проверьте имя контакта, Notechat ID, @username или текст сообщения"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(12.dp))
          TextButton(onClick = onClearSearch) {
            Text("Очистить поиск")
          }
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .imePadding()
          .navigationBarsPadding()
          .testTag("global_search_results_list"),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (activeMatchedChats.isNotEmpty()) {
          item(key = "section_chats", contentType = "SEARCH_HEADER") {
            SearchSectionHeader(title = "Активные чаты и диалоги (${activeMatchedChats.size})")
          }
          items(
            items = activeMatchedChats,
            key = { "search_chat_${it.id}" },
            contentType = { "SEARCH_CHAT" },
          ) { room ->
            val peerUid = room.memberUids.firstOrNull { it != currentUserId }
            val peer = peerUid?.let { peerMap[it] }
            val formattedTime = remember(room.id, room.updatedAt?.seconds) {
              room.updatedAt?.toDate()?.let { timeFormat.format(it) }.orEmpty()
            }
            val isLockedChat = room.id in lockedChatIds
            val isUnlockedSession = !isLockedChat || room.id in sessionUnlockedChatIds
            ChatListItemCard(
              room = room,
              currentUserId = currentUserId,
              myDisplayName = myDisplayName,
              peer = peer,
              aliasOverride = peerUid?.let { directAliases[it] }.orEmpty(),
              isPinned = room.id in pinnedChatIds,
              isBiometricallyLocked = isLockedChat,
              isBiometricUnlockedThisSession = isUnlockedSession,
              isPeerContact = peerUid != null && peerUid in directContactUids,
              viewerSharesLastSeen = viewerSharesLastSeen,
              isMuted = chatPrefs[room.id]?.muted == true,
              isArchived = false,
              isBlocked = peerUid != null && peerUid in blockedUserIds,
              isSelected = selectedChatId == room.id,
              draftText = chatDrafts[room.id].orEmpty(),
              formattedTime = formattedTime,
              highlightQuery = query,
              onClick = { onSelectChat(room) },
              onAvatarClick = {
                if (peer != null) onInspectUser(peer) else onSelectChat(room)
              },
              onTogglePin = { onTogglePinChat(room) },
              animatedAvatarsEnabled = animatedAvatarsEnabled,
              modifier = Modifier.animateItem(),
              cardTestTag = "search_chat_item_${room.id}",
            )
          }
        }

        if (archivedMatchedChats.isNotEmpty()) {
          item(key = "section_archived_chats", contentType = "SEARCH_HEADER") {
            SearchSectionHeader(title = "В архиве (${archivedMatchedChats.size})")
          }
          items(
            items = archivedMatchedChats,
            key = { "search_archived_chat_${it.id}" },
            contentType = { "SEARCH_CHAT" },
          ) { room ->
            val peerUid = room.memberUids.firstOrNull { it != currentUserId }
            val peer = peerUid?.let { peerMap[it] }
            val formattedTime = remember(room.id, room.updatedAt?.seconds) {
              room.updatedAt?.toDate()?.let { timeFormat.format(it) }.orEmpty()
            }
            val isLockedChat = room.id in lockedChatIds
            val isUnlockedSession = !isLockedChat || room.id in sessionUnlockedChatIds
            ChatListItemCard(
              room = room,
              currentUserId = currentUserId,
              myDisplayName = myDisplayName,
              peer = peer,
              aliasOverride = peerUid?.let { directAliases[it] }.orEmpty(),
              isPinned = room.id in pinnedChatIds,
              isBiometricallyLocked = isLockedChat,
              isBiometricUnlockedThisSession = isUnlockedSession,
              isPeerContact = peerUid != null && peerUid in directContactUids,
              viewerSharesLastSeen = viewerSharesLastSeen,
              isMuted = chatPrefs[room.id]?.muted == true,
              isArchived = true,
              isBlocked = peerUid != null && peerUid in blockedUserIds,
              isSelected = selectedChatId == room.id,
              draftText = chatDrafts[room.id].orEmpty(),
              formattedTime = formattedTime,
              highlightQuery = query,
              onClick = { onSelectChat(room) },
              onAvatarClick = {
                if (peer != null) onInspectUser(peer) else onSelectChat(room)
              },
              onTogglePin = { onTogglePinChat(room) },
              animatedAvatarsEnabled = animatedAvatarsEnabled,
              modifier = Modifier.animateItem(),
              cardTestTag = "search_chat_item_${room.id}",
            )
          }
        }

        if (results.matchingContacts.isNotEmpty()) {
          item(key = "section_contacts", contentType = "SEARCH_HEADER") {
            SearchSectionHeader(title = "Люди в Notechat (${results.matchingContacts.size})")
          }
          items(
            items = results.matchingContacts,
            key = { "search_contact_${it.userId}" },
            contentType = { "SEARCH_CONTACT" },
          ) { person ->
            ContactSearchCard(
              person = person,
              query = query,
              onInspectProfile = { onInspectUser(person) },
              onWriteDirect = { onOpenDirectWith(person) },
              modifier = Modifier.animateItem(),
            )
          }
        }

        if (results.matchingMessages.isNotEmpty()) {
          item(key = "section_messages", contentType = "SEARCH_HEADER") {
            SearchSectionHeader(title = "Сообщения в переписках (${results.matchingMessages.size})")
          }
          items(
            items = results.matchingMessages,
            key = { "search_msg_${it.chatRoom.id}_${it.message.raw.id}" },
            contentType = { "SEARCH_MSG" },
          ) { hit ->
            val hitFormattedTime = remember(hit.message.raw.id, hit.message.raw.createdAt?.seconds) {
              hit.message.raw.createdAt?.toDate()?.let { timeFormat.format(it) }.orEmpty()
            }
            val isLockedHit = hit.chatRoom.id in lockedChatIds && hit.chatRoom.id !in sessionUnlockedChatIds
            val hitPeerUid = hit.chatRoom.memberUids.firstOrNull { it != currentUserId }
            val resolvedHitTitle = resolveChatDisplayTitle(
              room = hit.chatRoom,
              peer = hit.peer,
              myDisplayName = myDisplayName,
              aliasOverride = hitPeerUid?.let { directAliases[it] }.orEmpty(),
            )
            MessageSearchHitCard(
              hit = hit,
              resolvedChatTitle = resolvedHitTitle,
              query = query,
              formattedTime = hitFormattedTime,
              isLockedMasked = isLockedHit,
              onClick = { onOpenMessageResult(hit.chatRoom, hit.message.raw.id) },
              modifier = Modifier.animateItem(),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SearchSectionHeader(title: String) {
  Text(
    text = title,
    style = MaterialTheme.typography.labelLarge,
    fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
  )
}

@Composable
private fun ContactSearchCard(
  person: DirectoryProfile,
  query: String,
  onInspectProfile: () -> Unit,
  onWriteDirect: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val highlightBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
  val highlightFg = MaterialTheme.colorScheme.primary

  Card(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onInspectProfile)
      .testTag("search_contact_item_${person.userId}"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    shape = RoundedCornerShape(16.dp),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      NovaAvatar(
        displayName = person.displayName,
        avatarUrl = person.avatarUrl,
        avatarPreset = person.avatarPreset,
        avatarAnimation = person.parsedAvatarAnimation,
        status = person.parsedStatus,
        animatePulse = true,
        size = 44.dp,
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = buildHighlightedText(person.displayName, query, highlightBg, highlightFg),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = buildHighlightedText("${person.novaId} • ${person.parsedStatus.labelRu}", query, highlightBg, highlightFg),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (person.isListeningVisibleTo()) {
          Spacer(modifier = Modifier.height(4.dp))
          ProfileListeningPill(
            title = person.listeningTrackTitle,
            artist = person.listeningTrackArtist,
          )
        }
      }
      FilledTonalButton(
        onClick = onWriteDirect,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.testTag("search_contact_write_${person.userId}"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.Send,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text("Написать", style = MaterialTheme.typography.labelMedium)
      }
    }
  }
}

@Composable
private fun MessageSearchHitCard(
  hit: MessageSearchHit,
  resolvedChatTitle: String = hit.chatRoom.title,
  query: String,
  formattedTime: String,
  isLockedMasked: Boolean = false,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val highlightBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
  val highlightFg = MaterialTheme.colorScheme.primary

  Card(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag("search_message_item_${hit.message.raw.id}"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(16.dp),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      NovaAvatar(
        displayName = resolvedChatTitle,
        avatarUrl = hit.peer?.avatarUrl.orEmpty(),
        avatarPreset = hit.chatRoom.avatarPreset,
        showStatusBadge = false,
        animatePulse = false,
        size = 42.dp,
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = if (isLockedMasked) Icons.Filled.Lock else Icons.Filled.ChatBubbleOutline,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = resolvedChatTitle,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (formattedTime.isNotBlank()) {
            Text(
              text = formattedTime,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Spacer(modifier = Modifier.height(2.dp))
        if (isLockedMasked) {
          Text(
            text = "🔒 Сообщение скрыто (чат защищён биометрией)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        } else {
          Text(
            text = buildHighlightedText(
              "${hit.message.raw.senderName}: ${hit.message.text}",
              query,
              highlightBg,
              highlightFg,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}
