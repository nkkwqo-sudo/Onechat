package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.PrivateUserDoc
import com.example.ui.theme.NovaCyan

enum class ChatCatchUpFilter(val labelRu: String, val tagSuffix: String) {
  ALL("Все", "all"),
  WAITING_REPLY("Ждут ответа", "waiting"),
  PINNED("Закреп.", "pinned"),
  MUTED("Тихо", "muted"),
}

@Immutable
data class ChatCatchUpStats(
  val activeCount: Int = 0,
  val waitingReplyCount: Int = 0,
  val pinnedCount: Int = 0,
  val mutedCount: Int = 0,
  val archivedCount: Int = 0,
)

fun isChatWaitingForReply(room: ChatRoom, myDisplayName: String): Boolean {
  if (room.parsedType == ChatType.AI) return false
  val sender = room.lastMessageSenderName.trim()
  val preview = room.lastMessagePreview.trim()
  if (preview.isEmpty() || sender.isEmpty()) return false
  if (sender.equals("Вы", ignoreCase = true) || sender.equals("You", ignoreCase = true)) return false
  val cleanMe = myDisplayName.trim()
  if (cleanMe.isNotEmpty() && sender.equals(cleanMe, ignoreCase = true)) return false
  return true
}

fun computeChatCatchUpStats(
  rooms: List<ChatRoom>,
  chatPrefs: Map<String, PrivateUserDoc>,
  pinnedChatIds: Set<String>,
  myDisplayName: String,
): ChatCatchUpStats {
  var active = 0
  var waiting = 0
  var pinned = 0
  var muted = 0
  var archived = 0
  for (room in rooms) {
    if (room.parsedType == ChatType.AI) continue
    val pref = chatPrefs[room.id]
    if (pref?.archived == true) {
      archived++
      continue
    }
    active++
    if (room.id in pinnedChatIds) pinned++
    if (pref?.muted == true) muted++
    if (isChatWaitingForReply(room, myDisplayName)) waiting++
  }
  return ChatCatchUpStats(
    activeCount = active,
    waitingReplyCount = waiting,
    pinnedCount = pinned,
    mutedCount = muted,
    archivedCount = archived,
  )
}

@Composable
internal fun ChatsCatchUpBanner(
  stats: ChatCatchUpStats,
  activeFilter: ChatCatchUpFilter,
  onSelectFilter: (ChatCatchUpFilter) -> Unit,
  modifier: Modifier = Modifier,
) {
  val hasWaiting = stats.waitingReplyCount > 0
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(
      width = 0.75.dp,
      color = if (hasWaiting) NovaCyan.copy(alpha = 0.42f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    ),
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 14.dp)
      .testTag("chats_catch_up_banner"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.horizontalGradient(
            listOf(
              if (hasWaiting) NovaCyan.copy(alpha = 0.12f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
              Color.Transparent,
            ),
          ),
        )
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(
              if (hasWaiting) NovaCyan.copy(alpha = 0.2f)
              else Color(0xFF10B981).copy(alpha = 0.18f),
            ),
        ) {
          Icon(
            imageVector = if (hasWaiting) Icons.Filled.MarkChatUnread else Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = if (hasWaiting) NovaCyan else Color(0xFF10B981),
            modifier = Modifier.size(20.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (hasWaiting) {
              "Сводка: ${stats.waitingReplyCount} ждут ответа"
            } else {
              "Все диалоги под контролем"
            },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "Активных: ${stats.activeCount} • Закреп.: ${stats.pinnedCount} • Тихо: ${stats.mutedCount}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (stats.waitingReplyCount > 0) {
          Surface(
            color = NovaCyan,
            shape = RoundedCornerShape(50),
            modifier = Modifier.testTag("chats_waiting_badge"),
          ) {
            Text(
              text = "${stats.waitingReplyCount}",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.ExtraBold,
              color = Color(0xFF042F2E),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            )
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ChatCatchUpFilter.entries.forEach { filter ->
          val count = when (filter) {
            ChatCatchUpFilter.ALL -> stats.activeCount
            ChatCatchUpFilter.WAITING_REPLY -> stats.waitingReplyCount
            ChatCatchUpFilter.PINNED -> stats.pinnedCount
            ChatCatchUpFilter.MUTED -> stats.mutedCount
          }
          FilterChip(
            selected = activeFilter == filter,
            onClick = { onSelectFilter(filter) },
            leadingIcon = when (filter) {
              ChatCatchUpFilter.PINNED -> ({
                Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(15.dp))
              })
              ChatCatchUpFilter.MUTED -> ({
                Icon(Icons.Filled.NotificationsOff, contentDescription = null, modifier = Modifier.size(15.dp))
              })
              ChatCatchUpFilter.WAITING_REPLY -> ({
                Icon(Icons.Filled.MarkChatUnread, contentDescription = null, modifier = Modifier.size(15.dp))
              })
              ChatCatchUpFilter.ALL -> null
            },
            label = {
              Text(
                text = if (count > 0 && filter != ChatCatchUpFilter.ALL) "${filter.labelRu} ($count)" else filter.labelRu,
                maxLines = 1,
              )
            },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("catch_up_filter_${filter.tagSuffix}"),
          )
        }
      }
    }
  }
}
