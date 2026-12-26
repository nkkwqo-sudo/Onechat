package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CopiedVideoResult
import com.example.data.local.NovaVideoHubSnapshot
import com.example.data.model.ChatRoom
import com.example.data.model.DirectoryProfile
import com.example.data.model.NovaChannelCreatorStats
import com.example.data.model.NovaVideoChannel
import com.example.data.model.NovaVideoItem
import com.example.data.model.NovaVideoKind
import com.example.data.model.VIDEO_HUB_CATEGORIES
import com.example.data.model.formatCompactCounter
import com.example.data.model.formatVideoDurationSec
import com.example.data.model.normalizeChannelHandle
import com.example.data.model.sanitizeChannelSlug
import com.example.ui.theme.NovaCyan
import java.io.File
import kotlinx.coroutines.launch

private val CHANNEL_EMOJI_OPTIONS = listOf("📺", "🎬", "🔥", "🎵", "🎮", "🚀", "🎨", "⚽")

data class UploadVideoChannelDraft(
  val channelId: String,
  val channelTitle: String,
  val channelHandle: String,
  val channelAvatarEmoji: String,
  val channelDescription: String,
  val linkedChatId: String,
  val isPublicForAll: Boolean,
)

@Composable
fun ChannelAuthorsDiscoveryStrip(
  channels: List<NovaVideoChannel>,
  snapshot: NovaVideoHubSnapshot,
  selectedChannelFilterId: String?,
  onInspectChannel: (NovaVideoChannel) -> Unit,
  onClearChannelFilter: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (channels.isEmpty()) return

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Авторы каналов",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Нажмите на канал, чтобы открыть ролики и подписаться",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (selectedChannelFilterId != null) {
        val activeTitle = channels.firstOrNull { it.id == selectedChannelFilterId }?.title ?: "Канал"
        FilterChip(
          selected = true,
          onClick = onClearChannelFilter,
          label = {
            Text(
              text = "$activeTitle ✕",
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          modifier = Modifier
            .height(48.dp)
            .testTag("videos_clear_channel_filter"),
        )
      }
    }

    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(end = 6.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("channel_authors_strip"),
    ) {
      items(channels, key = { it.id }) { channel ->
        val isSubscribed = snapshot.isSubscribedToChannel(channel.id)
        val isFiltering = selectedChannelFilterId == channel.id
        val stats = snapshot.statsForChannel(channel)
        val subsCount = stats.subscriberCount
        val videosCount = stats.videoCount

        Surface(
          onClick = { onInspectChannel(channel) },
          color = if (isFiltering) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
          } else {
            MaterialTheme.colorScheme.surfaceContainerLow
          },
          shape = RoundedCornerShape(18.dp),
          border = BorderStroke(
            width = if (isFiltering || isSubscribed) 1.dp else 0.5.dp,
            color = when {
              isFiltering -> MaterialTheme.colorScheme.primary
              isSubscribed -> NovaCyan.copy(alpha = 0.75f)
              else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            },
          ),
          modifier = Modifier
            .width(172.dp)
            .testTag("channel_author_card_${channel.id}"),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .size(36.dp)
                  .clip(CircleShape)
                  .background(
                    Brush.linearGradient(
                      listOf(Color(channel.accentStartArgb), Color(channel.accentEndArgb)),
                    ),
                  ),
              ) {
                Text(text = channel.avatarEmoji.ifBlank { "📺" }, fontSize = 18.sp)
              }
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Text(
                    text = channel.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                  )
                  if (channel.isVerified) {
                    Icon(
                      imageVector = Icons.Filled.Verified,
                      contentDescription = "Проверенный канал",
                      tint = NovaCyan,
                      modifier = Modifier.size(14.dp),
                    )
                  }
                }
                Text(
                  text = channel.handle,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "${formatCompactCounter(subsCount)} подп. • $videosCount рол.",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (isSubscribed) {
                Icon(
                  imageVector = Icons.Filled.Check,
                  contentDescription = "Вы подписаны",
                  tint = NovaCyan,
                  modifier = Modifier.size(14.dp),
                )
              }
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              modifier = Modifier.testTag("channel_author_views_${channel.id}"),
            ) {
              Icon(
                imageVector = Icons.Filled.Visibility,
                contentDescription = "Просмотры канала",
                tint = NovaCyan,
                modifier = Modifier.size(12.dp),
              )
              Text(
                text = "${formatCompactCounter(stats.totalViews)} просм. • ${formatCompactCounter(stats.totalLikes)} 👍",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelAuthorProfileSheet(
  channel: NovaVideoChannel,
  channelVideos: List<NovaVideoItem>,
  stats: NovaChannelCreatorStats,
  snapshot: NovaVideoHubSnapshot,
  isSubscribed: Boolean,
  subscriberCount: Int,
  isFilterActive: Boolean,
  onToggleSubscribe: () -> Unit,
  onToggleFilterByChannel: () -> Unit,
  onPlayVideo: (NovaVideoItem) -> Unit,
  onOpenLinkedChat: ((String) -> Unit)?,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .testTag("channel_author_profile_sheet"),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item(key = "channel_hero") {
        Card(
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .background(
                  Brush.linearGradient(
                    listOf(Color(channel.accentStartArgb), Color(channel.accentEndArgb)),
                  ),
                ),
            ) {
              IconButton(
                onClick = onDismiss,
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .padding(6.dp)
                  .size(48.dp)
                  .clip(CircleShape)
                  .background(Color.Black.copy(alpha = 0.35f)),
              ) {
                Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = Color.White)
              }

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                  .align(Alignment.BottomStart)
                  .padding(horizontal = 16.dp, vertical = 12.dp),
              ) {
                Surface(
                  color = Color.White.copy(alpha = 0.22f),
                  shape = CircleShape,
                  border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.65f)),
                  modifier = Modifier.size(52.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(text = channel.avatarEmoji.ifBlank { "📺" }, fontSize = 26.sp)
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    Text(
                      text = channel.title,
                      color = Color.White,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (channel.isVerified) {
                      Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "Официальный автор",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                  Text(
                    text = "${channel.handle} • ${formatCompactCounter(subscriberCount)} подписчиков",
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }

            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              if (channel.description.isNotBlank()) {
                Text(
                  text = channel.description,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = onToggleSubscribe,
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("channel_sheet_subscribe_${channel.id}"),
                ) {
                  if (isSubscribed) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Подписаны", maxLines = 1)
                  } else {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Подписаться", maxLines = 1)
                  }
                }

                OutlinedButton(
                  onClick = {
                    onToggleFilterByChannel()
                    onDismiss()
                  },
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("channel_sheet_filter_${channel.id}"),
                ) {
                  Text(
                    text = if (isFilterActive) "Показать все" else "Ролики в ленте",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              if (channel.linkedChatId.isNotBlank() && onOpenLinkedChat != null) {
                FilledTonalButton(
                  onClick = {
                    onOpenLinkedChat(channel.linkedChatId)
                    onDismiss()
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("channel_sheet_open_chat_${channel.id}"),
                ) {
                  Icon(Icons.Filled.Forum, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Открыть канал в чатах Notechat")
                }
              }
            }
          }
        }
      }

      item(key = "creator_stats_dashboard") {
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("creator_stats_card_${channel.id}"),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.BarChart,
                contentDescription = "Статистика автора",
                tint = NovaCyan,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "Статистика автора канала",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = "${stats.regularCount} видео • ${stats.shortCount} корот.",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              CreatorStatTile(
                label = "Просмотры",
                value = formatCompactCounter(stats.totalViews),
                accent = NovaCyan,
                tag = "creator_stat_views_${channel.id}",
                modifier = Modifier.weight(1f),
              )
              CreatorStatTile(
                label = "Подписчики",
                value = formatCompactCounter(stats.subscriberCount),
                accent = Color(0xFF6366F1),
                tag = "creator_stat_subs_${channel.id}",
                modifier = Modifier.weight(1f),
              )
              CreatorStatTile(
                label = "Лайки",
                value = formatCompactCounter(stats.totalLikes),
                accent = Color(0xFFEC4899),
                tag = "creator_stat_likes_${channel.id}",
                modifier = Modifier.weight(1f),
              )
              CreatorStatTile(
                label = "Ролики",
                value = stats.videoCount.toString(),
                accent = Color(0xFF10B981),
                tag = "creator_stat_videos_${channel.id}",
                modifier = Modifier.weight(1f),
              )
            }

            val top = stats.topVideo
            if (top != null) {
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(12.dp),
                onClick = {
                  onDismiss()
                  onPlayVideo(top)
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Visibility,
                    contentDescription = null,
                    tint = NovaCyan,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = "Топ ролик: ${top.title}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  Text(
                    text = "${formatCompactCounter(stats.topVideoViews)} просм.",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = NovaCyan,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }
        }
      }

      item(key = "channel_videos_header") {
        Text(
          text = "Публикации автора (${channelVideos.size})",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
      }

      if (channelVideos.isEmpty()) {
        item(key = "channel_videos_empty") {
          Text(
            text = "На этом канале пока нет опубликованных видео.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        items(channelVideos, key = { "ch_v_${it.id}" }) { video ->
          Surface(
            onClick = {
              onDismiss()
              onPlayVideo(video)
            },
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("channel_sheet_video_${video.id}"),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .size(width = 76.dp, height = 52.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(
                    Brush.linearGradient(
                      listOf(Color(video.accentStartArgb), Color(video.accentEndArgb)),
                    ),
                  ),
              ) {
                Icon(
                  imageVector = Icons.Filled.PlayArrow,
                  contentDescription = "Смотреть ${video.title}",
                  tint = Color.White,
                  modifier = Modifier.size(26.dp),
                )
              }
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = video.title,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = buildString {
                    append(video.kind.labelRu)
                    append(" • ")
                    append(video.category)
                    if (video.durationSec > 0) {
                      append(" • ")
                      append(formatVideoDurationSec(video.durationSec))
                    }
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Visibility,
                      contentDescription = "Просмотры",
                      tint = NovaCyan,
                      modifier = Modifier.size(12.dp),
                    )
                    Text(
                      text = formatCompactCounter(snapshot.displayViews(video)),
                      style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.ThumbUp,
                      contentDescription = "Лайки",
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(12.dp),
                    )
                    Text(
                      text = formatCompactCounter(snapshot.displayLikes(video)),
                      style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }
      }

      item(key = "channel_sheet_bottom_spacer") {
        Spacer(modifier = Modifier.height(14.dp))
      }
    }
  }
}

@Composable
private fun CreatorStatTile(
  label: String,
  value: String,
  accent: Color,
  tag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = accent.copy(alpha = 0.11f),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(0.5.dp, accent.copy(alpha = 0.35f)),
    modifier = modifier.testTag(tag),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
        fontWeight = FontWeight.Bold,
        color = accent,
        maxLines = 1,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadVideoBottomSheet(
  myProfile: DirectoryProfile? = null,
  currentUserId: String = "",
  userOwnedChatChannels: List<ChatRoom> = emptyList(),
  onDismiss: () -> Unit,
  onSaveVideo: (
    title: String,
    description: String,
    category: String,
    kind: NovaVideoKind,
    copied: CopiedVideoResult,
    channelDraft: UploadVideoChannelDraft,
  ) -> Unit,
  copyVideoFile: suspend (Uri) -> CopiedVideoResult?,
  discardUnusedFile: (File) -> Unit,
) {
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  val defaultPersonalTitle = remember(myProfile) {
    myProfile?.displayName?.takeIf { it.isNotBlank() } ?: "Мой канал Notechat"
  }
  val defaultPersonalHandle = remember(myProfile, defaultPersonalTitle) {
    normalizeChannelHandle(myProfile?.username.orEmpty(), defaultPersonalTitle)
  }
  val defaultPersonalChannelId = remember(currentUserId, defaultPersonalTitle) {
    val uidSlug = currentUserId.takeIf { it.isNotBlank() }?.let { sanitizeChannelSlug(it).take(20) } ?: "local"
    "ch_creator_$uidSlug"
  }

  var title by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf("Мои") }
  var selectedKind by remember { mutableStateOf(NovaVideoKind.REGULAR) }
  var isPublicForAll by remember { mutableStateOf(true) }
  var selectedChannelSourceKey by remember { mutableStateOf("personal") }
  var customChannelTitle by remember(defaultPersonalTitle) { mutableStateOf(defaultPersonalTitle) }
  var customChannelHandle by remember(defaultPersonalHandle) { mutableStateOf(defaultPersonalHandle) }
  var customChannelEmoji by remember { mutableStateOf("🎬") }
  var customChannelDesc by remember { mutableStateOf(myProfile?.bio.orEmpty()) }
  var linkedChatId by remember { mutableStateOf("") }

  var isCopying by remember { mutableStateOf(false) }
  var copiedResult by remember { mutableStateOf<CopiedVideoResult?>(null) }
  var errorText by remember { mutableStateOf<String?>(null) }

  val pickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      errorText = null
      isCopying = true
      scope.launch {
        val prev = copiedResult
        val result = copyVideoFile(uri)
        isCopying = false
        if (result != null) {
          if (prev != null) discardUnusedFile(prev.file)
          copiedResult = result
          if (title.isBlank()) {
            title = if (selectedKind == NovaVideoKind.SHORT) "Моё короткое видео" else "Моё видео"
          }
        } else {
          errorText = "Не удалось скопировать выбранное видео."
        }
      }
    }
  }

  val dismissWithCleanup: () -> Unit = {
    copiedResult?.let { discardUnusedFile(it.file) }
    onDismiss()
  }

  ModalBottomSheet(
    onDismissRequest = dismissWithCleanup,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .imePadding()
        .navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 10.dp)
        .testTag("video_upload_sheet"),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Опубликовать видео",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = if (isPublicForAll) {
              "Ролик и ваш канал автора увидят все обычные пользователи."
            } else {
              "Ролик сохранится только на этом устройстве."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = dismissWithCleanup,
          modifier = Modifier.size(48.dp),
        ) {
          Icon(Icons.Filled.Close, contentDescription = "Закрыть")
        }
      }

      // Zero-permission Photo Picker button
      Surface(
        color = if (copiedResult != null) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
          1.dp,
          if (copiedResult != null) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outlineVariant,
        ),
        onClick = {
          pickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
          )
        },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("upload_pick_video_button"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.padding(16.dp),
        ) {
          if (isCopying) {
            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
          } else {
            Icon(
              imageVector = if (copiedResult != null) Icons.Filled.Movie else Icons.Filled.UploadFile,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(28.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = when {
                isCopying -> "Подготовка видео..."
                copiedResult != null -> "Видео выбрано (${formatVideoDurationSec(copiedResult?.durationSec ?: 0)})"
                else -> "Выбрать видео из галереи"
              },
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = if (copiedResult != null) "Нажмите, чтобы заменить файл" else "MP4, MOV, WebM • попадёт в общую ленту",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (errorText != null) {
        Text(
          text = errorText.orEmpty(),
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.bodySmall,
        )
      }

      // Format selector: Обычное видео / Короткое (Shorts)
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Формат",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = selectedKind == NovaVideoKind.REGULAR,
            onClick = { selectedKind = NovaVideoKind.REGULAR },
            label = { Text("Обычное видео") },
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("upload_kind_regular"),
          )
          FilterChip(
            selected = selectedKind == NovaVideoKind.SHORT,
            onClick = { selectedKind = NovaVideoKind.SHORT },
            label = { Text("Короткое (Shorts)") },
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("upload_kind_short"),
          )
        }
      }

      // Channel Author selector
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Автор канала",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = selectedChannelSourceKey == "personal",
            onClick = {
              selectedChannelSourceKey = "personal"
              customChannelTitle = defaultPersonalTitle
              customChannelHandle = defaultPersonalHandle
              customChannelDesc = myProfile?.bio.orEmpty()
              linkedChatId = ""
            },
            label = { Text("Мой канал") },
            modifier = Modifier
              .height(48.dp)
              .testTag("upload_channel_personal"),
          )
          userOwnedChatChannels.forEach { chatRoom ->
            val key = "chat_${chatRoom.id}"
            FilterChip(
              selected = selectedChannelSourceKey == key,
              onClick = {
                selectedChannelSourceKey = key
                customChannelTitle = chatRoom.title
                customChannelHandle = normalizeChannelHandle(chatRoom.username, chatRoom.title)
                customChannelDesc = chatRoom.description
                customChannelEmoji = "📢"
                linkedChatId = chatRoom.id
              },
              label = { Text("📢 ${chatRoom.title}", maxLines = 1) },
              modifier = Modifier
                .height(48.dp)
                .testTag("upload_channel_chat_${chatRoom.id}"),
            )
          }
          FilterChip(
            selected = selectedChannelSourceKey == "custom",
            onClick = {
              selectedChannelSourceKey = "custom"
              if (customChannelTitle == defaultPersonalTitle) {
                customChannelTitle = ""
                customChannelHandle = ""
              }
              linkedChatId = ""
            },
            label = { Text("+ Новый канал") },
            modifier = Modifier
              .height(48.dp)
              .testTag("upload_channel_custom"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = customChannelTitle,
            onValueChange = { customChannelTitle = it },
            label = { Text("Название канала") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .weight(1.3f)
              .testTag("upload_channel_title_input"),
          )
          OutlinedTextField(
            value = customChannelHandle,
            onValueChange = { customChannelHandle = it },
            label = { Text("@ник_канала") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("upload_channel_handle_input"),
          )
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          CHANNEL_EMOJI_OPTIONS.forEach { emoji ->
            FilterChip(
              selected = customChannelEmoji == emoji,
              onClick = { customChannelEmoji = emoji },
              label = { Text(emoji, fontSize = 18.sp) },
              modifier = Modifier.height(48.dp),
            )
          }
        }
      }

      // Public for all ordinary users toggle
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = if (isPublicForAll) Icons.Filled.Public else Icons.Filled.Lock,
            contentDescription = null,
            tint = if (isPublicForAll) NovaCyan else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Показывать обычным пользователям",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = if (isPublicForAll) {
                "Появится в общей ленте «Видео» и «Короткие»"
              } else {
                "Только локально в ваших видео"
              },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = isPublicForAll,
            onCheckedChange = { isPublicForAll = it },
            modifier = Modifier.testTag("upload_public_for_all_switch"),
          )
        }
      }

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Название видео") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("upload_video_title_input"),
      )

      OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text("Описание (необязательно)") },
        minLines = 2,
        maxLines = 4,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("upload_video_desc_input"),
      )

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Категория",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          VIDEO_HUB_CATEGORIES.filter { it != "Все" }.forEach { category ->
            FilterChip(
              selected = selectedCategory == category,
              onClick = { selectedCategory = category },
              label = { Text(category) },
              modifier = Modifier.height(48.dp),
            )
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 6.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = dismissWithCleanup,
          modifier = Modifier
            .weight(1f)
            .height(50.dp),
        ) {
          Text("Отмена")
        }
        Button(
          onClick = {
            val result = copiedResult
            if (result == null) {
              errorText = "Сначала выберите видео из галереи."
            } else {
              val resolvedTitle = customChannelTitle.trim().ifBlank { defaultPersonalTitle }
              val resolvedHandle = normalizeChannelHandle(customChannelHandle, resolvedTitle)
              val resolvedChannelId = when {
                selectedChannelSourceKey.startsWith("chat_") ->
                  "ch_chat_${sanitizeChannelSlug(linkedChatId)}"
                selectedChannelSourceKey == "custom" ->
                  "ch_custom_${sanitizeChannelSlug(resolvedHandle)}_${sanitizeChannelSlug(currentUserId).take(12)}"
                else -> defaultPersonalChannelId
              }
              onSaveVideo(
                title,
                description,
                selectedCategory,
                selectedKind,
                result,
                UploadVideoChannelDraft(
                  channelId = resolvedChannelId,
                  channelTitle = resolvedTitle,
                  channelHandle = resolvedHandle,
                  channelAvatarEmoji = customChannelEmoji,
                  channelDescription = customChannelDesc.ifBlank { "Автор каналов Notechat" },
                  linkedChatId = linkedChatId,
                  isPublicForAll = isPublicForAll,
                ),
              )
            }
          },
          enabled = !isCopying,
          modifier = Modifier
            .weight(1.4f)
            .height(50.dp)
            .testTag("upload_video_save_button"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Опубликовать")
        }
      }
    }
  }
}
