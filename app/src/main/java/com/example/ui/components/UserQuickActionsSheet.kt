package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AvatarAnimationStyle
import com.example.data.model.DirectoryProfile
import com.example.data.model.REPORT_REASONS_RU
import com.example.performance.LocalNovaPerf
import com.example.security.NovaQrContactCodec
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaMotion
import kotlinx.coroutines.launch

/**
 * Opens when tapping any user avatar/icon: presents user card + 3 required actions:
 * 1) Написать
 * 2) Заблокировать / Разблокировать
 * 3) Репорт
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UserQuickActionsSheet(
  user: DirectoryProfile,
  isBlocked: Boolean,
  viewerUid: String = "",
  isViewerContact: Boolean = true,
  viewerSharesLastSeen: Boolean = true,
  animatedAvatarsEnabled: Boolean = true,
  onDismiss: () -> Unit,
  onWriteMessage: (DirectoryProfile) -> Unit,
  onToggleBlock: (DirectoryProfile, Boolean) -> Unit,
  onSubmitReport: (DirectoryProfile, String, String) -> Unit,
  onVoiceCall: ((DirectoryProfile) -> Unit)? = null,
  onOpenScanner: (() -> Unit)? = null,
  isSelfPreview: Boolean = false,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val scope = rememberCoroutineScope()
  val perfConfig = LocalNovaPerf.current

  var showReportComposer by remember(user.userId) { mutableStateOf(false) }
  var showProfileQrCard by remember(user.userId) { mutableStateOf(false) }
  var copiedProfileQr by remember(user.userId) { mutableStateOf(false) }
  var selectedReason by remember(user.userId) { mutableStateOf(REPORT_REASONS_RU.first()) }
  var detailsInput by remember(user.userId) { mutableStateOf("") }

  val profileQrPayload = remember(user.userId, user.novaId, user.username, user.displayName, user.publicKey) {
    NovaQrContactCodec.buildContactQrPayload(
      uid = user.userId,
      novaId = user.novaId,
      username = user.username,
      displayName = user.displayName,
      publicKey = user.publicKey,
    )
  }
  val profileQrFingerprint = remember(user.publicKey) {
    NovaQrContactCodec.computePublicKeyFingerprint(user.publicKey)
  }
  val profileQrBitmap = remember(profileQrPayload, showProfileQrCard) {
    if (!showProfileQrCard) null
    else NovaQrContactCodec.generateQrBitmap(content = profileQrPayload, sizePx = 420)
  }

  val canSeeOnline = user.isOnlineVisibleTo(
    viewerUid = viewerUid,
    isViewerContact = isViewerContact,
    viewerSharesLastSeen = viewerSharesLastSeen,
  )
  val presenceText = user.presenceLabelForViewer(
    viewerUid = viewerUid,
    isViewerContact = isViewerContact,
    viewerSharesLastSeen = viewerSharesLastSeen,
  )

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("user_quick_actions_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (isSelfPreview) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Предпросмотр: так ваш профиль видят другие пользователи",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          )
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        NovaAvatar(
          displayName = user.displayName.ifBlank { "Участник Notechat" },
          avatarUrl = user.avatarUrl,
          avatarPreset = user.avatarPreset,
          avatarAnimation = if (animatedAvatarsEnabled) user.parsedAvatarAnimation else AvatarAnimationStyle.NONE,
          status = user.parsedStatus,
          isOnline = canSeeOnline,
          animatePulse = animatedAvatarsEnabled,
          size = 64.dp,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = user.displayName.ifBlank { user.novaId },
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (user.roleBadge.isNotBlank()) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(50),
              ) {
                Text(
                  text = user.roleBadge,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
              }
            }
          }
          Text(
            text = "${user.novaId.ifBlank { "ID-user" }} • $presenceText",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          if (user.customStatus.isNotBlank()) {
            Text(
              text = user.customStatus,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (user.bio.isNotBlank()) {
            Text(
              text = user.bio,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (user.city.isNotBlank() || user.birthday.isNotBlank()) {
            val extraLine = listOfNotNull(
              user.city.takeIf { it.isNotBlank() }?.let { "📍 $it" },
              user.birthday.takeIf { it.isNotBlank() }?.let { "🎂 $it" },
            ).joinToString(" • ")
            Text(
              text = extraLine,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (user.profileLink.isNotBlank()) {
            Text(
              text = "🔗 ${user.profileLink}",
              style = MaterialTheme.typography.labelSmall,
              color = NovaCyan,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      if (user.isListeningVisibleTo(viewerUid = viewerUid, isViewerContact = isViewerContact, viewerSharesLastSeen = viewerSharesLastSeen)) {
        ProfileListeningCard(
          title = user.listeningTrackTitle,
          artist = user.listeningTrackArtist,
          isSelf = isSelfPreview,
        )
      }

      if (isBlocked && !isSelfPreview) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Этот пользователь заблокирован. Новые сообщения скрыты.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      if (isSelfPreview) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilledTonalButton(
            onClick = { showProfileQrCard = !showProfileQrCard },
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("user_action_qr_code"),
          ) {
            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (showProfileQrCard) "Скрыть QR" else "QR-код профиля", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
          Button(
            onClick = onDismiss,
            modifier = Modifier
              .weight(0.75f)
              .height(48.dp)
              .testTag("self_preview_close_button"),
          ) {
            Text("Понятно")
          }
        }
      } else {
        // Three primary required action buttons: Написать сообщение, Заблокировать, Репорт + QR
        Button(
          onClick = {
            onDismiss()
            onWriteMessage(user)
          },
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("user_action_write"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Chat,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Написать сообщение")
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (!isBlocked && onVoiceCall != null) {
            FilledTonalButton(
              onClick = {
                onDismiss()
                onVoiceCall(user)
              },
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("user_action_voice_call"),
            ) {
              Icon(
                imageVector = Icons.Filled.Call,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Позвонить", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
          FilledTonalButton(
            onClick = { showProfileQrCard = !showProfileQrCard },
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("user_action_qr_code"),
          ) {
            Icon(
              imageVector = Icons.Filled.QrCode2,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (showProfileQrCard) "Скрыть QR" else "QR-код", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = {
              onToggleBlock(user, isBlocked)
              onDismiss()
            },
            colors = ButtonDefaults.outlinedButtonColors(
              contentColor = if (isBlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            ),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("user_action_block"),
          ) {
            Icon(
              imageVector = if (isBlocked) Icons.Filled.CheckCircle else Icons.Filled.Block,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = if (isBlocked) "Разблок." else "Заблокировать",
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          OutlinedButton(
            onClick = { showReportComposer = !showReportComposer },
            colors = ButtonDefaults.outlinedButtonColors(
              contentColor = MaterialTheme.colorScheme.tertiary,
            ),
            modifier = Modifier
              .weight(0.9f)
              .height(48.dp)
              .testTag("user_action_report"),
          ) {
            Icon(
              imageVector = Icons.Filled.Flag,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text("Репорт", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }

      AnimatedVisibility(
        visible = showProfileQrCard && profileQrBitmap != null,
        enter = NovaMotion.fluidExpandVertically(perfConfig),
        exit = NovaMotion.fluidShrinkVertically(perfConfig),
      ) {
        val qrBmp = profileQrBitmap
        if (qrBmp != null) {
          Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            border = BorderStroke(1.dp, NovaCyan.copy(alpha = 0.45f)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("user_profile_qr_card"),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                color = Color.White,
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 2.dp,
                modifier = Modifier.size(176.dp),
              ) {
                Box(modifier = Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
                  Image(
                    bitmap = qrBmp.asImageBitmap(),
                    contentDescription = "QR-код контакта ${user.displayName}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("user_profile_qr_image"),
                  )
                }
              }
              if (profileQrFingerprint.isNotBlank()) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Icon(
                    Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = NovaCyan,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = "E2EE: $profileQrFingerprint",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = {
                    scope.launch {
                      shareQrBitmapAndLink(
                        context = context,
                        bitmap = qrBmp,
                        displayName = user.displayName,
                        qrPayload = profileQrPayload,
                      )
                    }
                  },
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("user_profile_qr_share_button"),
                ) {
                  Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(5.dp))
                  Text("Поделиться", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                  onClick = {
                    clipboardManager.setText(AnnotatedString(profileQrPayload))
                    copiedProfileQr = true
                  },
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("user_profile_qr_copy_button"),
                ) {
                  Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(5.dp))
                  Text(
                    text = if (copiedProfileQr) "Скопировано ✓" else "Копировать",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              if (onOpenScanner != null) {
                TextButton(
                  onClick = {
                    onDismiss()
                    onOpenScanner()
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("user_profile_scan_qr_button"),
                ) {
                  Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Открыть сканер QR в Notechat")
                }
              }
            }
          }
        }
      }

      AnimatedVisibility(visible = showReportComposer) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Причина жалобы:",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            REPORT_REASONS_RU.forEach { reason ->
              FilterChip(
                selected = selectedReason == reason,
                onClick = { selectedReason = reason },
                label = { Text(reason) },
                modifier = Modifier.testTag("report_reason_${reason.hashCode()}"),
              )
            }
          }
          OutlinedTextField(
            value = detailsInput,
            onValueChange = { detailsInput = it.take(400) },
            label = { Text("Комментарий (необязательно)") },
            maxLines = 3,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("report_details_input"),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            TextButton(onClick = { showReportComposer = false }) {
              Text("Отмена")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
              onClick = {
                onSubmitReport(user, selectedReason, detailsInput)
                onDismiss()
              },
              modifier = Modifier
                .height(48.dp)
                .testTag("submit_report_button"),
            ) {
              Text("Отправить репорт")
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
    }
  }
}
