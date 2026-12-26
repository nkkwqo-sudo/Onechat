package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatRoom
import com.example.data.model.NovaVideoItem
import com.example.data.model.NovaVideoKind
import com.example.ui.theme.NovaCyan
import java.util.Locale

fun buildSharedVideoMessageText(video: NovaVideoItem, comment: String): String {
  val kindBadge = if (video.kind == NovaVideoKind.SHORT) "Короткое видео" else "Видео"
  val lines = mutableListOf<String>()
  lines.add("🎬 $kindBadge: ${video.title}")
  lines.add("📺 Канал: ${video.resolvedChannelTitle()}")
  if (!video.isLocalFile && video.mediaUrlOrPath.startsWith("http")) {
    lines.add(video.mediaUrlOrPath)
  } else if (video.description.isNotBlank()) {
    lines.add(video.description.take(180))
  }
  val cleanComment = comment.trim()
  if (cleanComment.isNotEmpty()) {
    lines.add("")
    lines.add(cleanComment)
  }
  return lines.joinToString("\n")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareVideoToChatSheet(
  video: NovaVideoItem,
  chats: List<ChatRoom>,
  onSendToChat: (ChatRoom, String) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = Modifier.testTag("share_video_to_chat_sheet"),
  ) {
    ShareVideoToChatSheetContent(
      video = video,
      chats = chats,
      onSendToChat = onSendToChat,
      onDismiss = onDismiss,
    )
  }
}

@Composable
internal fun ShareVideoToChatSheetContent(
  video: NovaVideoItem,
  chats: List<ChatRoom>,
  onSendToChat: (ChatRoom, String) -> Unit,
  onDismiss: () -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }
  var commentText by remember { mutableStateOf("") }

  val filteredChats = remember(chats, searchQuery) {
    val q = searchQuery.trim().lowercase(Locale.getDefault())
    if (q.isEmpty()) chats
    else chats.filter { it.title.lowercase(Locale.getDefault()).contains(q) }
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 320.dp, max = 620.dp)
      .navigationBarsPadding()
      .imePadding(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 20.dp, end = 8.dp, bottom = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(22.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Поделиться видео в чат",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${video.title} • ${video.resolvedChannelTitle()}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
        Icon(Icons.Filled.Close, contentDescription = "Закрыть")
      }
    }

    OutlinedTextField(
      value = commentText,
      onValueChange = { commentText = it.take(300) },
      label = { Text("Добавить комментарий (необязательно)") },
      maxLines = 2,
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 6.dp)
        .testTag("share_video_comment_input"),
    )

    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
      placeholder = { Text("Найти чат, группу или канал") },
      singleLine = true,
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 4.dp)
        .testTag("share_video_search_input"),
    )

    HorizontalDivider(
      modifier = Modifier.padding(top = 6.dp),
      color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )

    if (filteredChats.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Чаты не найдены",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(filteredChats, key = { it.id }) { room ->
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("share_video_chat_item_${room.id}"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = room.title.ifBlank { "Чат Notechat" },
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = room.parsedType.labelRu,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Button(
                onClick = { onSendToChat(room, commentText.trim()) },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("share_video_send_${room.id}"),
              ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Отправить")
              }
            }
          }
        }
      }
    }
  }
}
