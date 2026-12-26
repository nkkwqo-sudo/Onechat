package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.DirectoryProfile
import com.example.data.model.MessageType
import com.example.data.model.UserStatus
import com.example.ui.theme.NovaCyan

/**
 * Draggable vertical resize splitter handle for the PC desktop split-pane layout.
 * Uses the native horizontal resize cursor when hovered with a mouse or trackpad.
 */
@Composable
fun DesktopVerticalResizeHandle(
  onDragDeltaPx: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val resizeIcon = remember(context) {
    PointerIcon(
      android.view.PointerIcon.getSystemIcon(
        context,
        android.view.PointerIcon.TYPE_HORIZONTAL_DOUBLE_ARROW,
      ),
    )
  }

  Box(
    modifier = modifier
      .width(8.dp)
      .fillMaxHeight()
      .pointerHoverIcon(resizeIcon)
      .pointerInput(Unit) {
        detectHorizontalDragGestures { change, dragAmount ->
          change.consume()
          onDragDeltaPx(dragAmount)
        }
      }
      .testTag("desktop_pane_resize_handle"),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .width(1.dp)
        .fillMaxHeight()
        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    )
  }
}

/**
 * Branded empty state displayed in the center pane of Notechat Desktop when no chat is open.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesktopChatWelcomePane(
  onOpenSavedNotes: () -> Unit,
  onOpenQrSheet: () -> Unit,
  onOpenShortcuts: () -> Unit,
  onFocusSearch: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val copy = rememberNovaDesktopCopy()
  val primaryColor = MaterialTheme.colorScheme.primary
  val glowColor = NovaCyan

  Box(
    modifier = modifier
      .fillMaxSize()
      .drawBehind {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(primaryColor.copy(alpha = 0.14f), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height * 0.36f),
            radius = size.minDimension * 0.55f,
          ),
          radius = size.minDimension * 0.55f,
          center = Offset(size.width * 0.5f, size.height * 0.36f),
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(glowColor.copy(alpha = 0.10f), Color.Transparent),
            center = Offset(size.width * 0.72f, size.height * 0.65f),
            radius = size.minDimension * 0.4f,
          ),
          radius = size.minDimension * 0.4f,
          center = Offset(size.width * 0.72f, size.height * 0.65f),
        )
      }
      .padding(32.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f),
      tonalElevation = 3.dp,
      border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp)
        .testTag("desktop_welcome_pane"),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 32.dp, vertical = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier = Modifier
            .size(68.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
              Brush.linearGradient(listOf(primaryColor, glowColor)),
            ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.ChatBubble,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(34.dp),
          )
        }

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = copy.welcomeTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          )
          Text(
            text = copy.welcomeSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.padding(top = 4.dp),
        ) {
          Button(
            onClick = onOpenSavedNotes,
            modifier = Modifier
              .pointerHoverIcon(PointerIcon.Hand)
              .testTag("desktop_welcome_saved_notes"),
          ) {
            Icon(Icons.Filled.Bookmark, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(copy.savedNotesAction)
          }
          FilledTonalButton(
            onClick = onOpenQrSheet,
            modifier = Modifier
              .pointerHoverIcon(PointerIcon.Hand)
              .testTag("desktop_welcome_qr_button"),
          ) {
            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(copy.scanQrAction)
          }
          OutlinedButton(
            onClick = onOpenShortcuts,
            modifier = Modifier
              .pointerHoverIcon(PointerIcon.Hand)
              .testTag("desktop_welcome_shortcuts_button"),
          ) {
            Icon(Icons.Outlined.Keyboard, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(copy.shortcutsButton)
          }
        }

        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        Spacer(modifier = Modifier.height(2.dp))

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          DesktopShortcutHintChip(
            keys = "Ctrl+F",
            label = copy.shortcutSearch,
            onClick = onFocusSearch,
          )
          DesktopShortcutHintChip(
            keys = "Ctrl+1..5",
            label = copy.shortcutSwitchTab,
            onClick = onOpenShortcuts,
          )
          DesktopShortcutHintChip(
            keys = "Ctrl+/",
            label = copy.shortcutsButton,
            onClick = onOpenShortcuts,
          )
        }
      }
    }
  }
}

/**
 * Telegram Desktop / Slack style right inspector pane showing chat profile, encryption badge,
 * quick actions, pinned message preview, and live attachment statistics.
 */
@Composable
fun DesktopChatInspectorPane(
  room: ChatRoom,
  peerProfile: DirectoryProfile?,
  messages: List<ChatMessage>,
  isMuted: Boolean,
  isPinned: Boolean,
  isArchived: Boolean,
  animatedAvatarsEnabled: Boolean,
  onStartCall: ((DirectoryProfile, Boolean) -> Unit)?,
  onToggleMute: () -> Unit,
  onTogglePin: () -> Unit,
  onToggleArchive: () -> Unit,
  onInspectPeer: (() -> Unit)?,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val copy = rememberNovaDesktopCopy()
  val displayTitle = when {
    room.parsedType == ChatType.DIRECT && peerProfile != null ->
      peerProfile.displayName.ifBlank { room.title.ifBlank { "Notechat" } }
    else -> room.title.ifBlank { "Notechat" }
  }
  val typeBadge = when (room.parsedType) {
    ChatType.DIRECT -> copy.directChatBadge
    ChatType.GROUP -> copy.groupBadge
    ChatType.CHANNEL -> copy.channelBadge
    ChatType.AI -> copy.aiBadge
  }
  val mediaCount = remember(messages) {
    messages.count {
      val type = MessageType.fromRaw(it.messageType)
      type == MessageType.IMAGE || type == MessageType.VIDEO || type == MessageType.VIDEO_NOTE
    }
  }
  val voiceCount = remember(messages) {
    messages.count { MessageType.fromRaw(it.messageType) == MessageType.VOICE }
  }
  val fileCount = remember(messages) {
    messages.count { MessageType.fromRaw(it.messageType) == MessageType.FILE }
  }

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    tonalElevation = 1.dp,
    modifier = modifier
      .fillMaxHeight()
      .testTag("desktop_chat_inspector_pane"),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Header bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Outlined.Info,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = copy.inspectorTitle,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
        )
        IconButton(
          onClick = onClose,
          modifier = Modifier.testTag("desktop_inspector_close_button"),
        ) {
          Icon(Icons.Outlined.Close, contentDescription = copy.inspectorHide)
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

      Column(
        modifier = Modifier
          .weight(1f)
          .verticalScroll(rememberScrollState())
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Identity card
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          NovaAvatar(
            displayName = displayTitle,
            avatarUrl = peerProfile?.avatarUrl.orEmpty(),
            avatarPreset = peerProfile?.avatarPreset?.ifBlank { room.avatarPreset } ?: room.avatarPreset,
            status = if (room.parsedType == ChatType.DIRECT) {
              peerProfile?.status?.let { UserStatus.fromRaw(it) }
            } else {
              null
            },
            isOnline = peerProfile?.online ?: true,
            size = 76.dp,
            showStatusBadge = room.parsedType == ChatType.DIRECT,
            animatePulse = animatedAvatarsEnabled,
            badgeBorderColor = MaterialTheme.colorScheme.surfaceContainerLow,
          )
          Text(
            text = displayTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          val handle = peerProfile?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }
            ?: room.displayUsername.takeIf { it.isNotBlank() }
          if (!handle.isNullOrBlank()) {
            Text(
              text = handle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
          ) {
            Text(
              text = typeBadge,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }

        // Quick action row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (room.parsedType == ChatType.DIRECT && peerProfile != null && onStartCall != null) {
            InspectorActionTile(
              icon = Icons.Filled.Call,
              label = copy.inspectorCallAction,
              active = false,
              onClick = { onStartCall(peerProfile, false) },
              modifier = Modifier.weight(1f),
            )
            InspectorActionTile(
              icon = Icons.Filled.Videocam,
              label = copy.inspectorVideoAction,
              active = false,
              onClick = { onStartCall(peerProfile, true) },
              modifier = Modifier.weight(1f),
            )
          }
          InspectorActionTile(
            icon = if (isMuted) Icons.Filled.NotificationsOff else Icons.Outlined.Notifications,
            label = if (isMuted) copy.inspectorUnmuteAction else copy.inspectorMuteAction,
            active = isMuted,
            onClick = onToggleMute,
            modifier = Modifier.weight(1f),
          )
          InspectorActionTile(
            icon = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
            label = if (isPinned) copy.inspectorUnpinAction else copy.inspectorPinAction,
            active = isPinned,
            onClick = onTogglePin,
            modifier = Modifier.weight(1f),
          )
        }

        // Secondary actions
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onToggleArchive,
            modifier = Modifier
              .weight(1f)
              .pointerHoverIcon(PointerIcon.Hand),
          ) {
            Icon(Icons.Outlined.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isArchived) "✓ ${copy.inspectorArchiveAction}" else copy.inspectorArchiveAction,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (onInspectPeer != null && peerProfile != null) {
            FilledTonalButton(
              onClick = onInspectPeer,
              modifier = Modifier
                .weight(1f)
                .pointerHoverIcon(PointerIcon.Hand),
            ) {
              Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = copy.inspectorInspectProfile,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        // About / bio
        val descriptionText = peerProfile?.bio?.takeIf { it.isNotBlank() }
          ?: room.description.takeIf { it.isNotBlank() }
        if (!descriptionText.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = copy.inspectorAboutLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = descriptionText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        // E2EE Security Card
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
          border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = copy.inspectorSecurityTitle,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = room.encryptionAlgorithm.ifBlank { "AES-256-GCM" } +
                  if (room.keyFingerprint.isNotBlank()) " • ${room.keyFingerprint.take(10)}" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        // Stats grid
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = String.format(copy.inspectorMembersFormat, room.memberUids.size.coerceAtLeast(1)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = String.format(copy.inspectorMessagesFormat, messages.size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              InspectorStatPill(
                icon = Icons.Outlined.Image,
                label = copy.inspectorMediaLabel,
                count = mediaCount,
                modifier = Modifier.weight(1f),
              )
              InspectorStatPill(
                icon = Icons.Outlined.Mic,
                label = copy.inspectorVoiceLabel,
                count = voiceCount,
                modifier = Modifier.weight(1f),
              )
              InspectorStatPill(
                icon = Icons.Outlined.FolderOpen,
                label = copy.inspectorFilesLabel,
                count = fileCount,
                modifier = Modifier.weight(1f),
              )
            }
            if (messages.isEmpty()) {
              Text(
                text = copy.emptyMediaHint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
              )
            }
          }
        }

        // Pinned preview
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.PushPin,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = copy.inspectorPinnedLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Text(
              text = room.pinnedMessagePreview.ifBlank { copy.inspectorNoPinned },
              style = MaterialTheme.typography.bodySmall,
              color = if (room.pinnedMessagePreview.isNotBlank()) {
                MaterialTheme.colorScheme.onSurface
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
              },
              maxLines = 4,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun InspectorActionTile(
  icon: ImageVector,
  label: String,
  active: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (active) {
      MaterialTheme.colorScheme.primaryContainer
    } else {
      MaterialTheme.colorScheme.surfaceContainer
    },
    modifier = modifier
      .heightIn(min = 48.dp)
      .pointerHoverIcon(PointerIcon.Hand)
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 10.dp, horizontal = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (active) {
          MaterialTheme.colorScheme.onPrimaryContainer
        } else {
          MaterialTheme.colorScheme.primary
        },
        modifier = Modifier.size(19.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun InspectorStatPill(
  icon: ImageVector,
  label: String,
  count: Int,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 8.dp, horizontal = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = count.toString(),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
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
