package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AvatarAnimationStyle
import com.example.data.model.ChatRoom
import com.example.data.model.DirectoryProfile
import com.example.data.model.NovaSelfDestructFormatter
import com.example.data.model.PrivateUserDoc
import com.example.data.model.UserStatus
import com.example.performance.LocalNovaPerf
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaMotion
import java.security.MessageDigest

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DirectChatHubSheet(
  chatRoom: ChatRoom,
  currentUserId: String,
  peerProfile: DirectoryProfile?,
  resolvedTitle: String,
  initialAlias: String,
  initialNote: String,
  myPublicKey: String,
  chatPref: PrivateUserDoc?,
  selfDestructSec: Int,
  isPinned: Boolean,
  isArchived: Boolean,
  isBiometricallyLocked: Boolean,
  isPeerContact: Boolean,
  viewerSharesLastSeen: Boolean,
  animatedAvatarsEnabled: Boolean,
  onSaveAlias: (String) -> Unit,
  onSaveNote: (String) -> Unit,
  onUpdateNotifications: (muted: Boolean, sound: Boolean, vibrate: Boolean) -> Unit,
  onTogglePin: () -> Unit,
  onToggleArchive: () -> Unit,
  onToggleBiometricLock: () -> Unit,
  onOpenSelfDestruct: () -> Unit,
  onOpenCustomization: () -> Unit,
  onOpenMediaGallery: () -> Unit,
  onStartCall: (() -> Unit)? = null,
  onInspectPeer: (() -> Unit)? = null,
  onOpenPeerQr: () -> Unit,
  onDismiss: () -> Unit,
) {
  val clipboardManager = LocalClipboardManager.current
  var aliasInput by remember(chatRoom.id, initialAlias) { mutableStateOf(initialAlias) }
  var noteInput by remember(chatRoom.id, initialNote) { mutableStateOf(initialNote) }
  var aliasSavedFeedback by remember { mutableStateOf(false) }
  var noteSavedFeedback by remember { mutableStateOf(false) }
  var showSafetyDetails by remember { mutableStateOf(false) }
  var copiedSafety by remember { mutableStateOf(false) }

  val perf = LocalNovaPerf.current
  val safetyNumber = remember(currentUserId, myPublicKey, peerProfile?.userId, peerProfile?.publicKey, chatRoom.id) {
    computeMutualSafetyNumber(
      myUid = currentUserId,
      myPubKey = myPublicKey,
      peerUid = peerProfile?.userId.orEmpty(),
      peerPubKey = peerProfile?.publicKey.orEmpty(),
      roomId = chatRoom.id,
      fallbackFingerprint = chatRoom.keyFingerprint,
    )
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 8.dp)
      .testTag("direct_chat_hub_sheet"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Peer summary header
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          NovaAvatar(
            displayName = resolvedTitle,
            avatarUrl = peerProfile?.avatarUrl.orEmpty(),
            avatarPreset = peerProfile?.avatarPreset?.takeIf { it.isNotBlank() } ?: chatRoom.avatarPreset,
            avatarAnimation = if (animatedAvatarsEnabled) {
              peerProfile?.parsedAvatarAnimation ?: AvatarAnimationStyle.NONE
            } else {
              AvatarAnimationStyle.NONE
            },
            status = peerProfile?.parsedStatus ?: UserStatus.ONLINE,
            isOnline = peerProfile?.isOnlineVisibleTo(currentUserId, isPeerContact, viewerSharesLastSeen) ?: true,
            showStatusBadge = true,
            animatePulse = animatedAvatarsEnabled,
            size = 56.dp,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = resolvedTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (initialAlias.isNotBlank() && peerProfile?.displayName?.isNotBlank() == true) {
              Text(
                text = "Оригинальное имя: ${peerProfile.displayName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            val sub = buildString {
              if (peerProfile != null) {
                append(peerProfile.presenceLabelForViewer(currentUserId, isPeerContact, viewerSharesLastSeen))
                val handle = peerProfile.username.takeIf { it.isNotBlank() }?.let { "@$it" } ?: peerProfile.novaId
                if (handle.isNotBlank()) append(" • $handle")
              } else {
                append("Личный зашифрованный чат")
              }
            }
            Text(
              text = sub,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (peerProfile != null && (peerProfile.city.isNotBlank() || peerProfile.birthday.isNotBlank() || peerProfile.bio.isNotBlank())) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val details = listOfNotNull(
              peerProfile.city.takeIf { it.isNotBlank() }?.let { "📍 $it" },
              peerProfile.birthday.takeIf { it.isNotBlank() }?.let { "🎂 $it" },
            ).joinToString(" • ")
            if (details.isNotBlank()) {
              Text(
                text = details,
                style = MaterialTheme.typography.labelMedium,
                color = NovaCyan,
              )
            }
            if (peerProfile.bio.isNotBlank()) {
              Text(
                text = peerProfile.bio,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        if (peerProfile != null && peerProfile.isListeningVisibleTo(currentUserId, isPeerContact, viewerSharesLastSeen)) {
          ProfileListeningCard(
            title = peerProfile.listeningTrackTitle,
            artist = peerProfile.listeningTrackArtist,
            isCompact = true,
          )
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (onStartCall != null) {
            FilledTonalButton(
              onClick = {
                onDismiss()
                onStartCall()
              },
              modifier = Modifier.testTag("direct_hub_call_button"),
            ) {
              Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Позвонить")
            }
          }
          if (onInspectPeer != null) {
            OutlinedButton(
              onClick = {
                onDismiss()
                onInspectPeer()
              },
              modifier = Modifier.testTag("direct_hub_profile_button"),
            ) {
              Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Профиль")
            }
          }
          OutlinedButton(
            onClick = {
              onDismiss()
              onOpenPeerQr()
            },
            modifier = Modifier.testTag("direct_hub_qr_button"),
          ) {
            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("QR-контакт")
          }
        }
      }
    }

    // Personal Contact Alias (local to user)
    if (peerProfile != null) {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Локальный псевдоним и личная заметка",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Видны только вам: переименуйте собеседника в списке чатов или оставьте памятку.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = aliasInput,
            onValueChange = {
              aliasInput = it.take(48)
              aliasSavedFeedback = false
            },
            label = { Text("Своё имя / псевдоним") },
            placeholder = { Text(peerProfile.displayName) },
            singleLine = true,
            trailingIcon = {
              if (aliasInput.isNotEmpty()) {
                IconButton(
                  onClick = {
                    aliasInput = ""
                    onSaveAlias("")
                    aliasSavedFeedback = true
                  },
                  modifier = Modifier.testTag("clear_direct_alias_button"),
                ) {
                  Icon(Icons.Filled.Close, contentDescription = "Сбросить псевдоним")
                }
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("direct_alias_input"),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (aliasSavedFeedback) {
              Text(
                text = "Сохранено ✓",
                style = MaterialTheme.typography.labelSmall,
                color = NovaCyan,
                modifier = Modifier.padding(end = 8.dp),
              )
            }
            FilledTonalButton(
              onClick = {
                onSaveAlias(aliasInput)
                aliasSavedFeedback = true
              },
              modifier = Modifier.testTag("save_direct_alias_button"),
            ) {
              Text("Применить имя")
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

          OutlinedTextField(
            value = noteInput,
            onValueChange = {
              noteInput = it.take(400)
              noteSavedFeedback = false
            },
            label = { Text("Личная заметка (идеи, даты, договорённости)") },
            leadingIcon = { Icon(Icons.Filled.EditNote, contentDescription = null) },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("direct_peer_note_input"),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (noteSavedFeedback) {
              Text(
                text = "Заметка сохранена ✓",
                style = MaterialTheme.typography.labelSmall,
                color = NovaCyan,
                modifier = Modifier.padding(end = 8.dp),
              )
            }
            Button(
              onClick = {
                onSaveNote(noteInput)
                noteSavedFeedback = true
              },
              modifier = Modifier.testTag("save_direct_peer_note_button"),
            ) {
              Text("Сохранить заметку")
            }
          }
        }
      }
    }

    // Quick Chat Tools
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Управление диалогом",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilledTonalButton(
            onClick = {
              onDismiss()
              onOpenSelfDestruct()
            },
            modifier = Modifier.testTag("direct_hub_self_destruct_button"),
          ) {
            Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              if (selfDestructSec > 0) "Таймер: ${NovaSelfDestructFormatter.formatDuration(selfDestructSec)}"
              else "Автоудаление",
            )
          }
          OutlinedButton(
            onClick = {
              onDismiss()
              onOpenCustomization()
            },
            modifier = Modifier.testTag("direct_hub_customize_button"),
          ) {
            Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Оформление")
          }
          OutlinedButton(
            onClick = {
              onDismiss()
              onOpenMediaGallery()
            },
            modifier = Modifier.testTag("direct_hub_media_button"),
          ) {
            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Медиа и файлы")
          }
        }

        val muted = chatPref?.muted == true
        val sound = chatPref?.soundEnabled ?: true
        val vibrate = chatPref?.vibrateEnabled ?: true

        DirectToggleRow(
          title = "Отключить уведомления",
          checked = muted,
          onCheckedChange = { onUpdateNotifications(it, sound, vibrate) },
          tag = "direct_hub_mute_switch",
        )
        DirectToggleRow(
          title = "Закрепить диалог наверху",
          checked = isPinned,
          onCheckedChange = { onTogglePin() },
          icon = Icons.Filled.PushPin,
          tag = "direct_hub_pin_switch",
        )
        DirectToggleRow(
          title = "В архиве",
          checked = isArchived,
          onCheckedChange = { onToggleArchive() },
          icon = Icons.Filled.Archive,
          tag = "direct_hub_archive_switch",
        )
        DirectToggleRow(
          title = "Защита входа биометрией",
          checked = isBiometricallyLocked,
          onCheckedChange = { onToggleBiometricLock() },
          icon = Icons.Filled.Fingerprint,
          tag = "direct_hub_biometric_switch",
        )
      }
    }

    // E2EE Safety Number Verification Card
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("direct_safety_number_card"),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = NovaCyan)
            Text(
              text = "Код безопасности E2EE (ECDH)",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
          TextButton(
            onClick = { showSafetyDetails = !showSafetyDetails },
            modifier = Modifier.testTag("toggle_safety_details_button"),
          ) {
            Text(if (showSafetyDetails) "Скрыть" else "Проверить")
          }
        }

        AnimatedVisibility(
          visible = showSafetyDetails,
          enter = NovaMotion.fluidExpandVertically(perf),
          exit = NovaMotion.fluidShrinkVertically(perf),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Сверьте этот визуальный узор и 48-значный отпечаток с собеседником для подтверждения сквозного шифрования:",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Visual 8-tile key identicon derived from mutual hash
            Row(
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              val cleanHex = safetyNumber.replace(" ", "")
              for (i in 0 until 8) {
                val slice = cleanHex.drop(i * 4).take(4).ifEmpty { "00F0" }
                val value = slice.toIntOrNull(16) ?: (i * 4096)
                val hue = ((value % 360) + 360) % 360
                val c1 = Color.hsv(hue.toFloat(), 0.72f, 0.92f)
                val c2 = Color.hsv(((hue + 38) % 360).toFloat(), 0.80f, 0.75f)
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .height(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Brush.linearGradient(listOf(c1, c2))),
                )
              }
            }
            Text(
              text = safetyNumber,
              style = MaterialTheme.typography.labelMedium,
              fontFamily = FontFamily.Monospace,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.testTag("direct_safety_number_text"),
            )
            OutlinedButton(
              onClick = {
                clipboardManager.setText(AnnotatedString(safetyNumber))
                copiedSafety = true
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("copy_safety_number_button"),
            ) {
              Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(if (copiedSafety) "Код безопасности скопирован ✓" else "Копировать код безопасности")
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
  }
}

@Composable
private fun DirectToggleRow(
  title: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  tag: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.weight(1f),
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }
      Text(text = title, style = MaterialTheme.typography.bodyMedium)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(tag),
    )
  }
}

internal fun computeMutualSafetyNumber(
  myUid: String,
  myPubKey: String,
  peerUid: String,
  peerPubKey: String,
  roomId: String,
  fallbackFingerprint: String,
): String {
  val left = "${myUid.trim()}:${myPubKey.trim()}"
  val right = "${peerUid.trim()}:${peerPubKey.trim()}"
  val ordered = listOf(left, right).sorted()
  val seed = "${ordered[0]}|${ordered[1]}|${roomId.trim()}|${fallbackFingerprint.trim()}"
  val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
  val hex = digest.take(18).joinToString("") { b -> "%02X".format(b) }
  return hex.chunked(4).joinToString(" ")
}
