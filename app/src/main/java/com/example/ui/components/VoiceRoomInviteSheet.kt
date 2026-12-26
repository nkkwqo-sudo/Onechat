package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SpatialAudioOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.DirectoryProfile
import com.example.data.model.NovaCallSession
import com.example.ui.theme.NovaCyan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceRoomInviteSheet(
  call: NovaCallSession,
  room: ChatRoom?,
  currentUserId: String,
  directoryUsers: List<DirectoryProfile>,
  onInviteUser: (DirectoryProfile) -> Unit,
  onNotifyAllInChat: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var query by remember { mutableStateOf("") }
  val isChannel = room?.parsedType == ChatType.CHANNEL
  val activeUids = remember(call.activeParticipantUids) { call.resolvedActiveParticipantUids.toSet() }
  val roomMemberUids = remember(room?.memberUids, call.memberUids) {
    (room?.memberUids.orEmpty() + call.memberUids).toSet()
  }

  val filteredUsers = remember(directoryUsers, query, currentUserId, activeUids, roomMemberUids) {
    val q = query.trim()
    directoryUsers
      .asSequence()
      .filter { it.userId.isNotBlank() && it.userId != currentUserId }
      .filter { user ->
        if (q.isEmpty()) true
        else {
          user.displayName.contains(q, ignoreCase = true) ||
            user.username.contains(q, ignoreCase = true) ||
            user.novaId.contains(q, ignoreCase = true)
        }
      }
      .sortedWith(
        compareBy<DirectoryProfile>(
          { if (it.userId in activeUids) 0 else if (it.userId in roomMemberUids) 1 else 2 },
          { it.displayName.lowercase() },
        ),
      )
      .toList()
  }

  val liquidGlass = LocalNovaLiquidGlassEnabled.current
  val sheetContainer = if (liquidGlass) {
    MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
  } else {
    MaterialTheme.colorScheme.surfaceContainerLow
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = sheetContainer,
    modifier = Modifier.testTag("voice_room_invite_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        NovaGlassIconBadge(
          icon = Icons.Filled.PersonAdd,
          tint = NovaCyan,
          size = 40.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isChannel) "Пригласить в аудиоэфир" else "Пригласить в голосовой чат",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = call.chatTitle.ifBlank { room?.title.orEmpty().ifBlank { "Комната" } },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("voice_room_invite_close_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Закрыть приглашения",
          )
        }
      }

      OutlinedButton(
        onClick = {
          onNotifyAllInChat()
        },
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("voice_room_invite_all_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Campaign,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (isChannel) "Позвать всех в канал" else "Пригласить всех в чат",
          fontWeight = FontWeight.SemiBold,
        )
      }

      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        singleLine = true,
        placeholder = { Text("Поиск по имени или @username") },
        leadingIcon = {
          Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = null,
          )
        },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(onClick = { query = "" }) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Очистить поиск",
              )
            }
          }
        },
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = Color.Transparent,
          unfocusedBorderColor = Color.Transparent,
          focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
          unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("voice_room_invite_search"),
      )

      if (filteredUsers.isEmpty()) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.SpatialAudioOff,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(28.dp),
            )
            Text(
              text = if (query.isBlank()) "Нет доступных контактов" else "Никто не найден",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 380.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          contentPadding = PaddingValues(bottom = 8.dp),
        ) {
          items(items = filteredUsers, key = { it.userId }) { user ->
            val inLiveCall = user.userId in activeUids
            val inRoom = user.userId in roomMemberUids
            val statusText = when {
              inLiveCall -> "В эфире"
              inRoom -> "В чате"
              else -> "Пригласить в чат"
            }
            val statusColor = when {
              inLiveCall -> Color(0xFF10B981)
              inRoom -> NovaCyan
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            NovaGlassCard(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                NovaAvatar(
                  displayName = user.displayName.ifBlank { user.username.ifBlank { "?" } },
                  avatarUrl = user.avatarUrl,
                  avatarPreset = user.avatarPreset,
                  size = 42.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = user.displayName.ifBlank { user.username.ifBlank { "Участник" } },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    if (user.username.isNotBlank()) {
                      Text(
                        text = "@${user.username}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Surface(
                      color = statusColor.copy(alpha = 0.14f),
                      shape = RoundedCornerShape(50),
                      border = BorderStroke(0.5.dp, statusColor.copy(alpha = 0.35f)),
                    ) {
                      Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                      )
                    }
                  }
                }
                Button(
                  onClick = { onInviteUser(user) },
                  enabled = !inLiveCall,
                  shape = RoundedCornerShape(12.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = NovaCyan,
                    contentColor = Color.Black,
                  ),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("voice_room_invite_user_${user.userId}"),
                ) {
                  Text(
                    text = if (inLiveCall) "В эфире" else "Позвать",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }
      }
      Spacer(modifier = Modifier.height(4.dp))
    }
  }
}
