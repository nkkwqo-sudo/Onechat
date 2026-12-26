package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import com.example.data.model.AvatarAnimationStyle
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.DirectoryProfile
import com.example.data.model.UserStatus
import com.example.ui.screens.resolveChatDisplayTitle
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.discordPressScale

@Composable
internal fun SwipeableChatListItem(
  room: ChatRoom,
  isPinned: Boolean,
  isMuted: Boolean = false,
  isArchived: Boolean = false,
  allowSwipeActions: Boolean,
  onTogglePin: () -> Unit,
  onToggleMute: (() -> Unit)? = null,
  onToggleArchive: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable (Modifier) -> Unit,
) {
  if (!allowSwipeActions) {
    content(modifier)
    return
  }
  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current
  val scope = rememberCoroutineScope()
  val pinThresholdPx = with(density) { 88.dp.toPx() }
  val maxLeftRevealPx = with(density) { (if (onToggleMute != null) 152.dp else 88.dp).toPx() }
  val offsetX = remember(room.id) { Animatable(0f) }

  val dragState = rememberDraggableState { delta ->
    val next = (offsetX.value + delta).coerceIn(-maxLeftRevealPx * 1.08f, pinThresholdPx * 1.15f)
    scope.launch { offsetX.snapTo(next) }
  }

  val isSwipingRight = offsetX.value > 8f
  val isSwipingLeft = offsetX.value < -8f

  Box(
    modifier = modifier
      .fillMaxWidth()
      .testTag("chat_swipe_row_${room.id}"),
  ) {
    // Background action tray revealed behind the chat row
    Row(
      modifier = Modifier
        .matchParentSize()
        .padding(horizontal = 14.dp, vertical = 2.dp)
        .clip(RoundedCornerShape(20.dp)),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (isSwipingRight) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 20.dp),
          contentAlignment = Alignment.CenterStart,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.PushPin,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              text = if (isPinned) "Открепить" else "Закрепить",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      } else if (isSwipingLeft) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (onToggleMute != null) {
            Box(
              modifier = Modifier
                .width(76.dp)
                .fillMaxSize()
                .background(
                  if (isMuted) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.secondaryContainer,
                )
                .clickable {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  onToggleMute()
                  scope.launch { offsetX.animateTo(0f, spring(stiffness = 500f)) }
                }
                .testTag("swipe_mute_${room.id}"),
              contentAlignment = Alignment.Center,
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Icon(
                  imageVector = if (isMuted) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                  contentDescription = if (isMuted) "Включить звук" else "Без звука",
                  tint = if (isMuted) MaterialTheme.colorScheme.onPrimaryContainer
                  else MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = if (isMuted) "Звук" else "Тихо",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = if (isMuted) MaterialTheme.colorScheme.onPrimaryContainer
                  else MaterialTheme.colorScheme.onSecondaryContainer,
                )
              }
            }
          }
          Box(
            modifier = Modifier
              .width(76.dp)
              .fillMaxSize()
              .background(MaterialTheme.colorScheme.tertiaryContainer)
              .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggleArchive()
                scope.launch { offsetX.animateTo(0f, spring(stiffness = 500f)) }
              }
              .testTag("swipe_archive_${room.id}"),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Icon(
                imageVector = if (isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                contentDescription = if (isArchived) "Из архива" else "В архив",
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = if (isArchived) "Вернуть" else "Архив",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
            }
          }
        }
      }
    }

    Box(
      modifier = Modifier
        .offset { IntOffset(offsetX.value.roundToInt(), 0) }
        .draggable(
          state = dragState,
          orientation = Orientation.Horizontal,
          onDragStopped = {
            val current = offsetX.value
            when {
              current >= pinThresholdPx * 0.72f -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onTogglePin()
                scope.launch { offsetX.animateTo(0f, spring(stiffness = 500f)) }
              }
              current <= -maxLeftRevealPx * 0.42f -> {
                scope.launch { offsetX.animateTo(-maxLeftRevealPx, spring(stiffness = 520f)) }
              }
              else -> {
                scope.launch { offsetX.animateTo(0f, spring(stiffness = 520f)) }
              }
            }
          },
        ),
    ) {
      content(Modifier)
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ChatListItemCard(
  room: ChatRoom,
  currentUserId: String = "",
  myDisplayName: String = "",
  peer: DirectoryProfile?,
  aliasOverride: String = "",
  hasPeerNote: Boolean = false,
  hasActiveStatusRing: Boolean = false,
  isPinned: Boolean = false,
  isBiometricallyLocked: Boolean = false,
  isBiometricUnlockedThisSession: Boolean = true,
  isPeerContact: Boolean = false,
  viewerSharesLastSeen: Boolean = true,
  isMuted: Boolean,
  isArchived: Boolean = false,
  isBlocked: Boolean = false,
  isSelected: Boolean,
  draftText: String = "",
  formattedTime: String,
  highlightQuery: String,
  onClick: () -> Unit,
  onAvatarClick: () -> Unit = onClick,
  onTogglePin: (() -> Unit)? = null,
  onToggleMute: (() -> Unit)? = null,
  onToggleBiometricLock: ((Boolean) -> Unit)? = null,
  onAssignToFolder: (() -> Unit)? = null,
  onDeleteChat: (() -> Unit)? = null,
  onLeaveChat: (() -> Unit)? = null,
  onToggleArchive: (() -> Unit)? = null,
  animatedAvatarsEnabled: Boolean = true,
  modifier: Modifier = Modifier,
  cardTestTag: String = "chat_item_${room.id}",
) {
  var showItemMenu by remember { mutableStateOf(false) }
  val haptic = LocalHapticFeedback.current
  val rowInteraction = remember(room.id) { MutableInteractionSource() }
  val statusForChat = when (room.parsedType) {
    ChatType.AI -> UserStatus.ONLINE
    ChatType.DIRECT -> peer?.parsedStatus ?: UserStatus.ONLINE
    else -> null
  }
  val peerOnline = if (room.parsedType == ChatType.DIRECT) {
    peer?.isOnlineVisibleTo(currentUserId, isPeerContact, viewerSharesLastSeen) ?: true
  } else {
    true
  }
  val highlightBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
  val highlightFg = MaterialTheme.colorScheme.primary
  val hasMenu = (onTogglePin != null || onToggleArchive != null || onToggleBiometricLock != null ||
    onAssignToFolder != null || onDeleteChat != null || onLeaveChat != null) &&
    room.parsedType != ChatType.AI

  val perf = com.example.performance.LocalNovaPerf.current
  val lightweightRows = perf.isEcoMode || perf.isUltraLowEnd
  val liquidGlass = LocalNovaLiquidGlassEnabled.current && !lightweightRows
  val isDark = isNovaDarkSurface()
  Column(modifier = modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
    Box(modifier = Modifier.fillMaxWidth()) {
      Surface(
        color = when {
          liquidGlass && isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.36f else 0.56f)
          liquidGlass && isPinned -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.30f else 0.48f)
          liquidGlass -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = if (isDark) 0.24f else 0.42f)
          isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.68f)
          isPinned -> MaterialTheme.colorScheme.surfaceContainer
          else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        shape = RoundedCornerShape(20.dp),
        border = if (liquidGlass) {
          rememberLiquidGlassBorder(
            accentColor = MaterialTheme.colorScheme.primary,
            highlighted = isSelected,
            width = 0.6.dp,
          )
        } else {
          null
        },
        tonalElevation = if (liquidGlass || lightweightRows) 0.dp else if (isSelected) 2.dp else 0.dp,
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(20.dp))
          .then(if (liquidGlass) Modifier.novaLiquidGlassSheen(intensity = if (isSelected) 0.65f else 0.42f) else Modifier)
          .then(if (lightweightRows) Modifier else Modifier.discordPressScale(rowInteraction, pressedScale = 0.985f))
          .combinedClickable(
            interactionSource = rowInteraction,
            indication = LocalIndication.current,
            onClick = onClick,
            onLongClick = if (hasMenu) {
              {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                showItemMenu = true
              }
            } else {
              null
            },
          )
          .testTag(cardTestTag),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val displayTitle = resolveChatDisplayTitle(room, peer, myDisplayName, aliasOverride)
          val listAvatarAnim = when {
            !animatedAvatarsEnabled -> AvatarAnimationStyle.NONE
            room.parsedType == ChatType.AI -> AvatarAnimationStyle.AURORA_WAVE
            room.parsedType == ChatType.DIRECT && peer != null -> peer.parsedAvatarAnimation
            else -> AvatarAnimationStyle.NONE
          }
          val avatarBadgeRingColor = when {
            isSelected -> MaterialTheme.colorScheme.primaryContainer
            isPinned -> MaterialTheme.colorScheme.surfaceContainer
            else -> MaterialTheme.colorScheme.surfaceContainerLow
          }
          NovaAvatar(
            displayName = displayTitle,
            avatarUrl = peer?.avatarUrl.orEmpty(),
            avatarPreset = peer?.avatarPreset?.takeIf { room.parsedType == ChatType.DIRECT && it.isNotBlank() } ?: room.avatarPreset,
            avatarAnimation = listAvatarAnim,
            status = statusForChat,
            isOnline = peerOnline,
            hasActiveStatusRing = hasActiveStatusRing,
            showStatusBadge = statusForChat != null,
            badgeBorderColor = avatarBadgeRingColor,
            hideWhenOffline = true,
            animatePulse = animatedAvatarsEnabled && listAvatarAnim != AvatarAnimationStyle.NONE,
            size = 54.dp,
            modifier = Modifier.clickable(onClick = onAvatarClick),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (room.parsedType == ChatType.CHANNEL) {
                Icon(
                  Icons.Filled.Campaign,
                  contentDescription = "Канал",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
              } else if (room.parsedType == ChatType.GROUP) {
                Icon(
                  Icons.Filled.Group,
                  contentDescription = "Группа",
                  tint = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
              }
              Text(
                text = buildHighlightedText(displayTitle, highlightQuery, highlightBg, highlightFg),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              if (hasPeerNote) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                  imageVector = Icons.Filled.EditNote,
                  contentDescription = "Есть личная заметка",
                  tint = NovaCyan,
                  modifier = Modifier.size(14.dp),
                )
              }
              if (isBiometricallyLocked) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                  imageVector = if (isBiometricUnlockedThisSession) Icons.Filled.LockOpen else Icons.Filled.Lock,
                  contentDescription = "Чат защищён биометрией",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier
                    .size(14.dp)
                    .testTag("chat_locked_badge_${room.id}"),
                )
              }
              if (isPinned) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                  Icons.Filled.PushPin,
                  contentDescription = "Закреплённый чат",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier
                    .size(14.dp)
                    .testTag("chat_pinned_badge_${room.id}"),
                )
              } else if (room.pinnedMessageId.isNotBlank()) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                  Icons.Filled.PushPin,
                  contentDescription = "Есть закреплённое сообщение",
                  tint = NovaCyan,
                  modifier = Modifier.size(13.dp),
                )
              }
              if (isMuted) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                  Icons.Filled.NotificationsOff,
                  contentDescription = "Без звука",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(13.dp),
                )
              }
              if (formattedTime.isNotBlank()) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = formattedTime,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Spacer(modifier = Modifier.height(3.dp))
            val directPresence = if (room.parsedType == ChatType.DIRECT && peer != null) {
              buildString {
                append(peer.presenceLabelForViewer(currentUserId, isPeerContact, viewerSharesLastSeen))
                if (peer.customStatus.isNotBlank()) append(" • ${peer.customStatus}")
              }
            } else {
              ""
            }
            val isMaskedLocked = isBiometricallyLocked && !isBiometricUnlockedThisSession
            val cleanDraft = draftText.replace('\n', ' ').trim()
            val hasDraft = !isMaskedLocked && !isBlocked && cleanDraft.isNotBlank()
            val isFromMe = myDisplayName.isNotBlank() &&
              room.lastMessageSenderName.isNotBlank() &&
              room.lastMessageSenderName.equals(myDisplayName, ignoreCase = true)
            val senderPrefix = when {
              isMaskedLocked || isBlocked || hasDraft || room.lastMessagePreview.isBlank() -> ""
              isFromMe && !room.lastMessagePreview.startsWith("Вы:") -> "Вы: "
              room.parsedType == ChatType.GROUP && room.lastMessageSenderName.isNotBlank() ->
                "${room.lastMessageSenderName}: "
              else -> ""
            }
            val rawSubtitle = when {
              isMaskedLocked -> "🔒 Сообщения скрыты биометрией"
              isBlocked -> "Заблокирован"
              hasDraft -> cleanDraft
              room.lastMessagePreview.isNotBlank() -> room.lastMessagePreview
              directPresence.isNotBlank() -> directPresence
              room.description.isNotBlank() -> room.description
              else -> room.parsedType.labelRu
            }
            val draftLabelColor = MaterialTheme.colorScheme.error
            val draftBodyColor = MaterialTheme.colorScheme.onSurface
            val subtitleText = when {
              hasDraft && highlightQuery.isBlank() -> buildAnnotatedString {
                withStyle(SpanStyle(color = draftLabelColor, fontWeight = FontWeight.Medium)) {
                  append("Черновик: ")
                }
                withStyle(SpanStyle(color = draftBodyColor)) {
                  append(cleanDraft)
                }
              }
              hasDraft -> buildHighlightedText(
                "Черновик: $cleanDraft",
                highlightQuery,
                highlightBg,
                highlightFg,
              )
              highlightQuery.isBlank() && senderPrefix.isNotEmpty() -> {
                val prefixColor = if (isFromMe) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.onSurface
                }
                buildAnnotatedString {
                  withStyle(SpanStyle(color = prefixColor, fontWeight = FontWeight.Medium)) {
                    append(senderPrefix)
                  }
                  append(rawSubtitle)
                }
              }
              else -> buildHighlightedText(
                if (senderPrefix.isNotEmpty()) "$senderPrefix$rawSubtitle" else rawSubtitle,
                highlightQuery,
                highlightBg,
                highlightFg,
              )
            }
            Text(
              text = subtitleText,
              style = MaterialTheme.typography.bodySmall,
              color = if (isBlocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = if (hasDraft) Modifier.testTag("chat_draft_preview_${room.id}") else Modifier,
            )
          }
        }
      }

      if (hasMenu) {
        DropdownMenu(
          expanded = showItemMenu,
          onDismissRequest = { showItemMenu = false },
        ) {
          if (onTogglePin != null) {
            DropdownMenuItem(
              text = { Text(if (isPinned) "Открепить чат" else "Закрепить чат") },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Filled.PushPin,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
              },
              onClick = {
                showItemMenu = false
                onTogglePin()
              },
              modifier = Modifier.testTag("chat_pin_action_${room.id}"),
            )
          }
          if (onToggleMute != null) {
            DropdownMenuItem(
              text = { Text(if (isMuted) "Включить уведомления" else "Выключить звук") },
              leadingIcon = {
                Icon(
                  imageVector = if (isMuted) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
              },
              onClick = {
                showItemMenu = false
                onToggleMute()
              },
              modifier = Modifier.testTag("chat_mute_action_${room.id}"),
            )
          }
          if (onAssignToFolder != null) {
            DropdownMenuItem(
              text = { Text("Добавить в папку") },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Filled.Folder,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
              },
              onClick = {
                showItemMenu = false
                onAssignToFolder()
              },
              modifier = Modifier.testTag("chat_folder_action_${room.id}"),
            )
          }
          if (onToggleBiometricLock != null) {
            DropdownMenuItem(
              text = {
                Text(if (isBiometricallyLocked) "Снять блокировку биометрией" else "Заблокировать биометрией")
              },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Filled.Fingerprint,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
              },
              onClick = {
                showItemMenu = false
                onToggleBiometricLock(!isBiometricallyLocked)
              },
              modifier = Modifier.testTag("chat_biometric_lock_action_${room.id}"),
            )
          }
          if (onToggleArchive != null) {
            DropdownMenuItem(
              text = { Text(if (isArchived) "Убрать из архива" else "В архив") },
              leadingIcon = {
                Icon(
                  imageVector = if (isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                  contentDescription = null,
                  tint = NovaCyan,
                )
              },
              onClick = {
                showItemMenu = false
                onToggleArchive()
              },
              modifier = Modifier.testTag("chat_archive_action_${room.id}"),
            )
          }
          if (onLeaveChat != null) {
            DropdownMenuItem(
              text = {
                Text(
                  when (room.parsedType) {
                    ChatType.CHANNEL -> "Выйти из канала"
                    ChatType.GROUP -> "Выйти из группы"
                    else -> "Выйти из чата"
                  },
                )
              },
              leadingIcon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null) },
              onClick = {
                showItemMenu = false
                onLeaveChat()
              },
            )
          }
          val canDelete =
            room.parsedType == ChatType.DIRECT ||
              (currentUserId.isNotBlank() && room.ownerId == currentUserId)
          if (onDeleteChat != null && canDelete) {
            DropdownMenuItem(
              text = {
                Text(
                  when (room.parsedType) {
                    ChatType.CHANNEL -> "Удалить канал"
                    ChatType.GROUP -> "Удалить группу"
                    else -> "Удалить чат"
                  },
                  color = MaterialTheme.colorScheme.error,
                )
              },
              leadingIcon = {
                Icon(
                  Icons.Filled.Delete,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.error,
                )
              },
              onClick = {
                showItemMenu = false
                onDeleteChat()
              },
            )
          }
        }
      }
    }
  }
}

@Composable
internal fun ArchivedFolderRow(
  archivedCount: Int,
  previewTitles: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
    Surface(
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      shape = RoundedCornerShape(20.dp),
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .clickable(onClick = onClick)
        .testTag("archived_folder_row"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Archive,
            contentDescription = "Архив чатов",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(26.dp),
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Архив",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = previewTitles.ifBlank { "Архивированные диалоги и группы" },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text = archivedCount.toString(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
          )
        }
      }
    }
  }
}
