package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatRoom
import com.example.data.model.DirectoryProfile
import com.example.data.model.GlobalSearchResults
import com.example.data.model.MessageSearchHit
import com.example.data.model.NovaChatLinks
import com.example.data.model.PrivateUserDoc
import com.example.data.model.SearchFilterCategory
import com.example.ui.theme.NovaMotion
import java.text.SimpleDateFormat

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
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = {
          Text(
            text = "Поиск",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        leadingIcon = {
          Icon(
            Icons.Filled.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        },
        trailingIcon = {
          AnimatedVisibility(
            visible = isSearching,
            enter = fadeIn(NovaMotion.standardTween(150)) + scaleIn(initialScale = 0.8f),
            exit = fadeOut(NovaMotion.exitTween(110)),
          ) {
            IconButton(
              onClick = {
                onSearchQueryChange("")
                onSelectSearchFilter(SearchFilterCategory.ALL)
              },
              modifier = Modifier.testTag("clear_search_button"),
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Очистить поиск")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(24.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
          unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
          focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
          unfocusedBorderColor = Color.Transparent,
        ),
        modifier = Modifier
          .weight(1f)
          .onFocusChanged { onFocusChange(it.isFocused) }
          .testTag("chats_search_input"),
      )
      if (onOpenMusicPlayer != null) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
          shape = CircleShape,
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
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
      enter = NovaMotion.chipBarEnter(),
      exit = NovaMotion.chipBarExit(),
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
        if (results.matchingChats.isNotEmpty()) {
          item(key = "section_chats", contentType = "SEARCH_HEADER") {
            SearchSectionHeader(title = "Чаты и контакты (${results.matchingChats.size})")
          }
          items(
            items = results.matchingChats,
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
              isPinned = room.id in pinnedChatIds,
              isBiometricallyLocked = isLockedChat,
              isBiometricUnlockedThisSession = isUnlockedSession,
              isPeerContact = peerUid != null && peerUid in directContactUids,
              viewerSharesLastSeen = viewerSharesLastSeen,
              isMuted = chatPrefs[room.id]?.muted == true,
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
            MessageSearchHitCard(
              hit = hit,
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
        displayName = hit.chatRoom.title,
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
              text = hit.chatRoom.title,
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
