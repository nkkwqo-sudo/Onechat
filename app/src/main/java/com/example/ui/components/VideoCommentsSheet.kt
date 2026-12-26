package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.NovaVideoComment
import com.example.data.model.NovaVideoItem
import com.example.ui.theme.NovaCyan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoCommentsSheet(
  video: NovaVideoItem,
  comments: List<NovaVideoComment>,
  currentUserId: String,
  isVideoOwner: Boolean,
  isSending: Boolean = false,
  errorText: String? = null,
  onSendComment: (text: String, parentCommentId: String) -> Unit,
  onToggleLike: (commentId: String) -> Unit,
  onDeleteComment: (commentId: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = Modifier.testTag("video_comments_sheet"),
  ) {
    VideoCommentsSheetContent(
      video = video,
      comments = comments,
      currentUserId = currentUserId,
      isVideoOwner = isVideoOwner,
      isSending = isSending,
      errorText = errorText,
      onSendComment = onSendComment,
      onToggleLike = onToggleLike,
      onDeleteComment = onDeleteComment,
      onDismiss = onDismiss,
    )
  }
}

@Composable
internal fun VideoCommentsSheetContent(
  video: NovaVideoItem,
  comments: List<NovaVideoComment>,
  currentUserId: String,
  isVideoOwner: Boolean,
  isSending: Boolean = false,
  errorText: String? = null,
  onSendComment: (text: String, parentCommentId: String) -> Unit,
  onToggleLike: (commentId: String) -> Unit,
  onDeleteComment: (commentId: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var draftText by remember(video.id) { mutableStateOf("") }
  var replyTarget by remember(video.id) { mutableStateOf<NovaVideoComment?>(null) }

  val topLevel = remember(comments) {
    comments.filter { it.parentCommentId.isBlank() }.sortedBy { it.createdAtMs }
  }
  val repliesByParent = remember(comments) {
    comments.filter { it.parentCommentId.isNotBlank() }
      .groupBy { it.parentCommentId }
      .mapValues { (_, list) -> list.sortedBy { it.createdAtMs } }
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 320.dp, max = 640.dp)
      .navigationBarsPadding()
      .imePadding(),
  ) {
    // Header
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 20.dp, end = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Комментарии",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(10.dp),
          ) {
            Text(
              text = "${comments.size}",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
        Text(
          text = video.title,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      IconButton(
        onClick = onDismiss,
        modifier = Modifier
          .size(48.dp)
          .testTag("video_comments_close_button"),
      ) {
        Icon(Icons.Filled.Close, contentDescription = "Закрыть комментарии")
      }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    // Comments List
    if (comments.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Forum,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            modifier = Modifier.size(38.dp),
          )
          Text(
            text = "Пока нет комментариев",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = if (isVideoOwner) {
              "Напишите приветственное сообщение зрителям вашего канала."
            } else {
              "Станьте первым, кто поделится впечатлением!"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(topLevel, key = { it.id }) { comment ->
          val replies = repliesByParent[comment.id].orEmpty()
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            VideoCommentRow(
              comment = comment,
              isReply = false,
              currentUserId = currentUserId,
              isVideoOwner = isVideoOwner,
              onToggleLike = { onToggleLike(comment.id) },
              onReply = { replyTarget = comment },
              onDelete = { onDeleteComment(comment.id) },
            )
            if (replies.isNotEmpty()) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(start = 36.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                replies.forEach { reply ->
                  VideoCommentRow(
                    comment = reply,
                    isReply = true,
                    currentUserId = currentUserId,
                    isVideoOwner = isVideoOwner,
                    onToggleLike = { onToggleLike(reply.id) },
                    onReply = { replyTarget = comment },
                    onDelete = { onDeleteComment(reply.id) },
                  )
                }
              }
            }
          }
        }
      }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    // Error banner
    if (!errorText.isNullOrBlank()) {
      Text(
        text = errorText,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
      )
    }

    // Active reply indicator
    val target = replyTarget
    if (target != null) {
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 6.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Reply,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Ответ для ${target.authorName}",
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = { replyTarget = null },
            modifier = Modifier
              .size(48.dp)
              .testTag("video_comment_cancel_reply"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Отменить ответ",
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }

    // Composer row
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = draftText,
        onValueChange = { if (it.length <= 600) draftText = it },
        placeholder = {
          Text(
            text = when {
              replyTarget != null -> "Ваш ответ..."
              isVideoOwner -> "Комментарий от автора канала..."
              else -> "Написать комментарий..."
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        maxLines = 3,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
          .weight(1f)
          .testTag("video_comment_input"),
      )
      val canSend = draftText.trim().isNotEmpty() && !isSending
      Surface(
        color = if (canSend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = CircleShape,
      ) {
        IconButton(
          onClick = {
            val clean = draftText.trim()
            if (clean.isNotEmpty() && !isSending) {
              val parentId = replyTarget?.id.orEmpty()
              draftText = ""
              replyTarget = null
              onSendComment(clean, parentId)
            }
          },
          enabled = canSend,
          modifier = Modifier
            .size(48.dp)
            .testTag("video_comment_send_button"),
        ) {
          if (isSending) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          } else {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Send,
              contentDescription = "Отправить комментарий",
              tint = if (canSend) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun VideoCommentRow(
  comment: NovaVideoComment,
  isReply: Boolean,
  currentUserId: String,
  isVideoOwner: Boolean,
  onToggleLike: () -> Unit,
  onReply: () -> Unit,
  onDelete: () -> Unit,
) {
  val actorKey = currentUserId.ifBlank { "local_self" }
  val isLiked = actorKey in comment.likedBy
  val canDelete = isVideoOwner || (currentUserId.isNotBlank() && comment.authorUid == currentUserId) || comment.authorUid == "local_self"

  Surface(
    color = if (comment.isCreatorReply) {
      NovaCyan.copy(alpha = 0.10f)
    } else if (isReply) {
      MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
    } else {
      MaterialTheme.colorScheme.surfaceContainer
    },
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("video_comment_item_${comment.id}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Box(
        modifier = Modifier
          .size(if (isReply) 30.dp else 36.dp)
          .clip(CircleShape)
          .background(
            if (comment.isCreatorReply) NovaCyan.copy(alpha = 0.22f)
            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
          ),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = comment.authorAvatarEmoji.ifBlank { "👤" },
          style = if (isReply) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = comment.authorName.ifBlank { "Пользователь" },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (comment.isCreatorReply) {
            Surface(
              color = NovaCyan.copy(alpha = 0.2f),
              shape = RoundedCornerShape(8.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Verified,
                  contentDescription = null,
                  tint = NovaCyan,
                  modifier = Modifier.size(12.dp),
                )
                Text(
                  text = "Автор канала",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = NovaCyan,
                )
              }
            }
          }
          if (comment.createdAtMs > 0L) {
            Text(
              text = formatCommentTime(comment.createdAtMs),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Spacer(modifier = Modifier.height(3.dp))
        Text(
          text = comment.text,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          TextButton(
            onClick = onToggleLike,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("video_comment_like_${comment.id}"),
          ) {
            Icon(
              imageVector = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
              contentDescription = "Нравится комментарий",
              tint = if (isLiked) NovaCyan else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = if (comment.likedBy.isNotEmpty()) "${comment.likedBy.size}" else "Нравится",
              style = MaterialTheme.typography.labelSmall,
              color = if (isLiked) NovaCyan else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          TextButton(
            onClick = onReply,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("video_comment_reply_${comment.id}"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Reply,
              contentDescription = "Ответить на комментарий",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Ответить",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Spacer(modifier = Modifier.weight(1f))

          if (canDelete) {
            IconButton(
              onClick = onDelete,
              modifier = Modifier
                .size(48.dp)
                .testTag("video_comment_delete_${comment.id}"),
            ) {
              Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = "Удалить комментарий",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp),
              )
            }
          }
        }
      }
    }
  }
}

private fun formatCommentTime(timeMs: Long): String {
  val now = System.currentTimeMillis()
  val diffMin = ((now - timeMs) / 60_000L).coerceAtLeast(0L)
  return when {
    diffMin < 1L -> "только что"
    diffMin < 60L -> "$diffMin мин"
    diffMin < 1440L -> "${diffMin / 60L} ч"
    else -> SimpleDateFormat("d MMM", Locale.forLanguageTag("ru")).format(Date(timeMs))
  }
}
