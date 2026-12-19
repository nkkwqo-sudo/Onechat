package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audio.VoicePlayerManager
import com.example.data.model.ChatRoom
import com.example.data.model.ChatType
import com.example.data.model.DecryptedMessage
import com.example.data.model.MessageType
import com.example.ui.theme.NovaCyan
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class AnalyticsPeriod(val labelRu: String, val days: Int?) {
  DAYS_7("7 дней", 7),
  DAYS_30("30 дней", 30),
  ALL_TIME("Всё время", null),
}

@Immutable
data class DailyMessagePoint(
  val dayKey: String,
  val label: String,
  val myCount: Int,
  val peerCount: Int,
) {
  val total: Int get() = myCount + peerCount
}

@Immutable
data class MediaBreakdownEntry(
  val id: String,
  val labelRu: String,
  val count: Int,
  val colorHex: Long,
)

@Immutable
data class ParticipantRankEntry(
  val name: String,
  val count: Int,
  val shareFraction: Float,
)

@Immutable
data class ChatAnalyticsDashboardData(
  val totalMessages: Int,
  val myMessages: Int,
  val peerMessages: Int,
  val avgPerDay: Double,
  val photosCount: Int,
  val gifsCount: Int,
  val videosCount: Int,
  val videoNotesCount: Int,
  val voiceCount: Int,
  val totalVoiceDurationSec: Long,
  val filesCount: Int,
  val stickersCount: Int,
  val pollsCount: Int,
  val linksCount: Int,
  val secretTimersCount: Int,
  val hourlyActivity: List<Int>,
  val peakHour: Int,
  val peakHourCount: Int,
  val dailyTrend: List<DailyMessagePoint>,
  val mediaBreakdown: List<MediaBreakdownEntry>,
  val topParticipants: List<ParticipantRankEntry>,
  val topReactions: List<Pair<String, Int>>,
) {
  val totalMediaItems: Int
    get() = photosCount + gifsCount + videosCount + videoNotesCount + voiceCount + filesCount + stickersCount
}

object NovaAnalyticsEngine {
  private const val MILLIS_PER_DAY = 86_400_000L

  fun compute(
    messages: List<DecryptedMessage>,
    currentUserId: String,
    period: AnalyticsPeriod = AnalyticsPeriod.ALL_TIME,
    nowMs: Long = System.currentTimeMillis(),
  ): ChatAnalyticsDashboardData {
    val cutoffMs = period.days?.let { days -> nowMs - days * MILLIS_PER_DAY } ?: Long.MIN_VALUE
    val filtered = messages.filter { item ->
      val ts = item.raw.createdAt?.toDate()?.time ?: item.raw.updatedAt?.toDate()?.time
      if (ts == null || ts <= 0L) true else ts >= cutoffMs
    }

    var myCount = 0
    var photos = 0
    var gifs = 0
    var videos = 0
    var videoNotes = 0
    var voices = 0
    var voiceDurationMs = 0L
    var files = 0
    var stickers = 0
    var polls = 0
    var secretTimers = 0
    val hourlyBuckets = IntArray(24)
    val authorFreq = LinkedHashMap<String, Int>()
    val reactionFreq = LinkedHashMap<String, Int>()

    val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val dayLabelFmt = SimpleDateFormat("dd.MM", Locale.getDefault())
    val daySlots = ArrayList<Triple<String, String, IntArray>>(7)
    val daySlotMap = LinkedHashMap<String, IntArray>(7)
    val baseCal = Calendar.getInstance().apply {
      timeInMillis = nowMs
      add(Calendar.DAY_OF_YEAR, -6)
    }
    repeat(7) {
      val date = baseCal.time
      val key = dayFmt.format(date)
      val label = dayLabelFmt.format(date)
      val counts = intArrayOf(0, 0) // [my, peer]
      daySlots.add(Triple(key, label, counts))
      daySlotMap[key] = counts
      baseCal.add(Calendar.DAY_OF_YEAR, 1)
    }

    val msgCal = Calendar.getInstance()
    var minObservedTs = Long.MAX_VALUE
    var maxObservedTs = Long.MIN_VALUE

    filtered.forEach { item ->
      val raw = item.raw
      val isMine = raw.senderId == currentUserId || raw.authorUid == currentUserId
      if (isMine) myCount++

      val senderLabel = raw.senderName.ifBlank {
        if (isMine) "Вы" else raw.senderId.take(8).ifBlank { "Участник" }
      }
      authorFreq[senderLabel] = (authorFreq[senderLabel] ?: 0) + 1

      if (raw.selfDestructSec > 0) secretTimers++

      if (raw.isGifMessage) {
        gifs++
      } else {
        when (MessageType.fromRaw(raw.messageType)) {
          MessageType.IMAGE -> photos++
          MessageType.VIDEO -> videos++
          MessageType.VIDEO_NOTE -> videoNotes++
          MessageType.VOICE -> {
            voices++
            voiceDurationMs += raw.mediaDurationMs.coerceAtLeast(0L)
          }
          MessageType.FILE -> files++
          MessageType.STICKER -> stickers++
          MessageType.POLL -> polls++
          else -> Unit
        }
      }

      raw.reactions.forEach { (emoji, uids) ->
        if (uids.isNotEmpty()) {
          reactionFreq[emoji] = (reactionFreq[emoji] ?: 0) + uids.size
        }
      }

      val msgTs = raw.createdAt?.toDate()?.time ?: raw.updatedAt?.toDate()?.time ?: nowMs
      if (msgTs < minObservedTs) minObservedTs = msgTs
      if (msgTs > maxObservedTs) maxObservedTs = msgTs
      msgCal.timeInMillis = msgTs
      val hour = msgCal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
      hourlyBuckets[hour]++

      val dayKey = dayFmt.format(Date(msgTs))
      daySlotMap[dayKey]?.let { pair ->
        if (isMine) pair[0]++ else pair[1]++
      }
    }

    val hourlyList = hourlyBuckets.toList()
    var peakHour = 0
    var peakHourCount = 0
    hourlyList.forEachIndexed { h, c ->
      if (c > peakHourCount) {
        peakHourCount = c
        peakHour = h
      }
    }

    val activeSpanDays = when {
      filtered.isEmpty() -> 1.0
      period.days != null -> period.days.toDouble()
      minObservedTs < Long.MAX_VALUE && maxObservedTs >= minObservedTs ->
        (((maxObservedTs - minObservedTs) / MILLIS_PER_DAY) + 1L).coerceAtLeast(1L).toDouble()
      else -> 1.0
    }
    val avgPerDay = filtered.size / activeSpanDays

    val dailyTrend = daySlots.map { (key, label, pair) ->
      DailyMessagePoint(
        dayKey = key,
        label = label,
        myCount = pair[0],
        peerCount = pair[1],
      )
    }

    val breakdown = buildList {
      if (photos > 0) add(MediaBreakdownEntry("photos", "Фото", photos, 0xFF0EA5E9))
      if (gifs > 0) add(MediaBreakdownEntry("gifs", "GIF", gifs, 0xFF8B5CF6))
      if (videos > 0) add(MediaBreakdownEntry("videos", "Видео", videos, 0xFFEC4899))
      if (videoNotes > 0) add(MediaBreakdownEntry("vnotes", "Кружки", videoNotes, 0xFFF59E0B))
      if (voices > 0) add(MediaBreakdownEntry("voice", "Голосовые", voices, 0xFF10B981))
      if (files > 0) add(MediaBreakdownEntry("files", "Файлы", files, 0xFF6366F1))
      if (stickers > 0) add(MediaBreakdownEntry("stickers", "Стикеры", stickers, 0xFF14B8A6))
      if (polls > 0) add(MediaBreakdownEntry("polls", "Опросы", polls, 0xFFF97316))
    }

    val totalForShare = filtered.size.coerceAtLeast(1).toFloat()
    val topParticipants = authorFreq.entries
      .sortedByDescending { it.value }
      .take(5)
      .map { (name, count) ->
        ParticipantRankEntry(
          name = name,
          count = count,
          shareFraction = (count / totalForShare).coerceIn(0f, 1f),
        )
      }

    val linksCount = extractSharedLinks(filtered).size
    val topReactions = reactionFreq.entries
      .sortedByDescending { it.value }
      .take(6)
      .map { it.key to it.value }

    return ChatAnalyticsDashboardData(
      totalMessages = filtered.size,
      myMessages = myCount,
      peerMessages = (filtered.size - myCount).coerceAtLeast(0),
      avgPerDay = avgPerDay,
      photosCount = photos,
      gifsCount = gifs,
      videosCount = videos,
      videoNotesCount = videoNotes,
      voiceCount = voices,
      totalVoiceDurationSec = (voiceDurationMs / 1000L).coerceAtLeast(0L),
      filesCount = files,
      stickersCount = stickers,
      pollsCount = polls,
      linksCount = linksCount,
      secretTimersCount = secretTimers,
      hourlyActivity = hourlyList,
      peakHour = peakHour,
      peakHourCount = peakHourCount,
      dailyTrend = dailyTrend,
      mediaBreakdown = breakdown,
      topParticipants = topParticipants,
      topReactions = topReactions,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatAnalyticsDashboardDialog(
  initialChatId: String? = null,
  initialChatTitle: String = "",
  chatsList: List<ChatRoom> = emptyList(),
  messagesByChat: Map<String, List<DecryptedMessage>>,
  currentUserId: String,
  peerDisplayNames: Map<String, String> = emptyMap(),
  onDismiss: () -> Unit,
) {
  var selectedChatScope by remember(initialChatId) {
    mutableStateOf(initialChatId?.takeIf { it.isNotBlank() } ?: SCOPE_ALL)
  }
  var selectedPeriod by remember { mutableStateOf(AnalyticsPeriod.ALL_TIME) }

  val scopedMessages = remember(selectedChatScope, messagesByChat) {
    if (selectedChatScope == SCOPE_ALL) {
      messagesByChat.values.flatten()
    } else {
      messagesByChat[selectedChatScope].orEmpty()
    }
  }

  val data = remember(scopedMessages, currentUserId, selectedPeriod) {
    NovaAnalyticsEngine.compute(
      messages = scopedMessages,
      currentUserId = currentUserId,
      period = selectedPeriod,
    )
  }

  val scopeLabel = remember(selectedChatScope, initialChatTitle, chatsList, peerDisplayNames, currentUserId) {
    if (selectedChatScope == SCOPE_ALL) {
      "Все чаты и группы (${messagesByChat.size})"
    } else {
      val room = chatsList.firstOrNull { it.id == selectedChatScope }
      if (room != null) {
        resolveAnalyticsRoomLabel(room, currentUserId, peerDisplayNames)
      } else {
        initialChatTitle.ifBlank { "Выбранный чат" }
      }
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      dismissOnBackPress = true,
      dismissOnClickOutside = true,
    ),
  ) {
    Surface(
      shape = RoundedCornerShape(26.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 8.dp,
      modifier = Modifier
        .padding(horizontal = 12.dp, vertical = 20.dp)
        .widthIn(max = 680.dp)
        .fillMaxWidth()
        .testTag("analytics_dashboard_dialog"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Surface(
              color = NovaCyan.copy(alpha = 0.16f),
              shape = CircleShape,
              modifier = Modifier.size(40.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Analytics, contentDescription = null, tint = NovaCyan)
              }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = "Аналитика и статистика",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = scopeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = NovaCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("analytics_scope_subtitle"),
              )
            }
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("close_chat_analytics_button"),
          ) {
            Icon(Icons.Filled.Close, contentDescription = "Закрыть аналитику")
          }
        }

        // Chat scope selector when multiple rooms exist
        if (chatsList.isNotEmpty() || messagesByChat.size > 1) {
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            item {
              FilterChip(
                selected = selectedChatScope == SCOPE_ALL,
                onClick = { selectedChatScope = SCOPE_ALL },
                label = { Text("Все чаты") },
                modifier = Modifier.testTag("analytics_scope_ALL"),
              )
            }
            items(chatsList, key = { it.id }) { room ->
              val label = resolveAnalyticsRoomLabel(room, currentUserId, peerDisplayNames)
              FilterChip(
                selected = selectedChatScope == room.id,
                onClick = { selectedChatScope = room.id },
                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("analytics_scope_${room.id}"),
              )
            }
          }
        }

        // Period selector
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          AnalyticsPeriod.entries.forEachIndexed { index, period ->
            SegmentedButton(
              selected = selectedPeriod == period,
              onClick = { selectedPeriod = period },
              shape = SegmentedButtonDefaults.itemShape(index, AnalyticsPeriod.entries.size),
              modifier = Modifier.testTag("analytics_period_${period.name}"),
            ) {
              Text(period.labelRu, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }

        HorizontalDivider()

        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // 4 KPI Summary Cards
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AnalyticsKpiCard(
              title = "Сообщений",
              value = "${data.totalMessages}",
              subtitle = String.format(Locale.US, "%.1f / день", data.avgPerDay),
              accent = NovaCyan,
              modifier = Modifier.weight(1f).testTag("analytics_kpi_total"),
            )
            AnalyticsKpiCard(
              title = "Ваши / Входящие",
              value = "${data.myMessages} / ${data.peerMessages}",
              subtitle = if (data.totalMessages > 0) {
                "${((data.myMessages * 100f) / data.totalMessages).roundToInt()}% ваши"
              } else {
                "Нет сообщений"
              },
              accent = Color(0xFF8B5CF6),
              modifier = Modifier.weight(1f).testTag("analytics_kpi_split"),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AnalyticsKpiCard(
              title = "Медиа и опросы",
              value = "${data.totalMediaItems + data.pollsCount}",
              subtitle = "Ссылки: ${data.linksCount} • Таймеры: ${data.secretTimersCount}",
              accent = Color(0xFFEC4899),
              modifier = Modifier.weight(1f).testTag("analytics_kpi_media"),
            )
            AnalyticsKpiCard(
              title = "Голосовые",
              value = "${data.voiceCount}",
              subtitle = if (data.totalVoiceDurationSec > 0L) {
                "Длительность: ${VoicePlayerManager.formatDuration(data.totalVoiceDurationSec * 1000L)}"
              } else {
                "Аудиосообщения"
              },
              accent = Color(0xFF10B981),
              modifier = Modifier.weight(1f).testTag("analytics_kpi_voice"),
            )
          }

          // Active Hours 24h Interactive Bar Chart
          ActiveHoursBarChartCard(
            hourlyActivity = data.hourlyActivity,
            peakHour = data.peakHour,
            peakHourCount = data.peakHourCount,
          )

          // 7-Day Activity Area Chart
          DailyTrendAreaChartCard(dailyTrend = data.dailyTrend)

          // Media Breakdown Donut & Legend
          MediaBreakdownChartCard(data = data)

          // Top Senders & Top Reactions
          if (data.topParticipants.isNotEmpty() || data.topReactions.isNotEmpty()) {
            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
              modifier = Modifier.fillMaxWidth().testTag("analytics_leaderboard_card"),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                if (data.topParticipants.isNotEmpty()) {
                  Text(
                    text = "Активные участники",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  data.topParticipants.forEachIndexed { idx, participant ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Text(
                          text = "#${idx + 1} ${participant.name}",
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = FontWeight.Medium,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                          modifier = Modifier.weight(1f),
                        )
                        Text(
                          text = "${participant.count} (${(participant.shareFraction * 100f).roundToInt()}%)",
                          style = MaterialTheme.typography.labelSmall,
                          color = NovaCyan,
                        )
                      }
                      LinearProgressIndicator(
                        progress = { participant.shareFraction },
                        modifier = Modifier
                          .fillMaxWidth()
                          .height(6.dp)
                          .clip(RoundedCornerShape(4.dp)),
                        color = if (idx == 0) NovaCyan else Color(0xFF8B5CF6),
                        trackColor = MaterialTheme.colorScheme.surfaceContainer,
                      )
                    }
                  }
                }
                if (data.topReactions.isNotEmpty()) {
                  HorizontalDivider()
                  Text(
                    text = "Популярные реакции",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    data.topReactions.forEach { (emoji, count) ->
                      Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(50),
                      ) {
                        Text(
                          text = "$emoji ×$count",
                          style = MaterialTheme.typography.labelMedium,
                          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(onClick = onDismiss) {
            Text("Готово")
          }
        }
      }
    }
  }
}

@Composable
private fun AnalyticsKpiCard(
  title: String,
  value: String,
  subtitle: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = accent,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ActiveHoursBarChartCard(
  hourlyActivity: List<Int>,
  peakHour: Int,
  peakHourCount: Int,
) {
  var selectedHour by remember(hourlyActivity) { mutableIntStateOf(peakHour) }
  val maxCount = (hourlyActivity.maxOrNull() ?: 0).coerceAtLeast(1)
  val animProgress by animateFloatAsState(
    targetValue = 1f,
    animationSpec = tween(durationMillis = 550),
    label = "hourly_bar_anim",
  )

  val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
  val baseBarColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
  val selectedBarColor = NovaCyan
  val peakBarColor = Color(0xFF8B5CF6)

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("analytics_hourly_chart_card"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Schedule, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Активные часы (24ч)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        Surface(
          color = NovaCyan.copy(alpha = 0.16f),
          shape = RoundedCornerShape(50),
          modifier = Modifier.testTag("analytics_hourly_tooltip"),
        ) {
          val countAtSelected = hourlyActivity.getOrElse(selectedHour) { 0 }
          Text(
            text = String.format(Locale.US, "%02d:00–%02d:59 • %d сообщ.", selectedHour, selectedHour, countAtSelected),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = NovaCyan,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Text(
        text = if (peakHourCount > 0) {
          String.format(Locale.US, "Пик активности: %02d:00 (%d сообщ.) • нажмите на столбец", peakHour, peakHourCount)
        } else {
          "Статистика по часам появится после первых сообщений"
        },
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(140.dp)
          .pointerInput(hourlyActivity) {
            detectTapGestures { offset ->
              val bucket = ((offset.x / size.width.coerceAtLeast(1)) * 24f)
                .toInt()
                .coerceIn(0, 23)
              selectedHour = bucket
            }
          }
          .testTag("analytics_hourly_canvas"),
      ) {
        val chartW = size.width
        val chartH = size.height
        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        // Dashed horizontal grid lines (CartesianGrid)
        listOf(0.25f, 0.5f, 0.75f, 1.0f).forEach { level ->
          val y = chartH * (1f - level)
          drawLine(
            color = gridColor,
            start = Offset(0f, y),
            end = Offset(chartW, y),
            strokeWidth = 1.dp.toPx(),
            pathEffect = dash,
          )
        }

        val slotW = chartW / 24f
        val barW = (slotW * 0.62f).coerceAtLeast(3.dp.toPx())
        hourlyActivity.forEachIndexed { hour, count ->
          val frac = (count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f) * animProgress
          val barH = if (count > 0) (chartH * 0.90f * frac).coerceAtLeast(4.dp.toPx()) else 2.dp.toPx()
          val left = hour * slotW + (slotW - barW) / 2f
          val top = chartH - barH
          val barColor = when {
            hour == selectedHour -> selectedBarColor
            hour == peakHour && count > 0 -> peakBarColor
            else -> baseBarColor
          }
          drawRoundRect(
            color = barColor,
            topLeft = Offset(left, top),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        listOf("00ч", "04ч", "08ч", "12ч", "16ч", "20ч", "23ч").forEach { tick ->
          Text(
            text = tick,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun DailyTrendAreaChartCard(
  dailyTrend: List<DailyMessagePoint>,
) {
  var selectedIdx by remember(dailyTrend) {
    mutableIntStateOf((dailyTrend.lastIndex).coerceAtLeast(0))
  }
  val maxTotal = (dailyTrend.maxOfOrNull { it.total } ?: 0).coerceAtLeast(1)
  val animProgress by animateFloatAsState(
    targetValue = 1f,
    animationSpec = tween(durationMillis = 600),
    label = "daily_area_anim",
  )

  val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
  val strokeColor = Color(0xFF8B5CF6)
  val dotColor = NovaCyan

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("analytics_daily_trend_card"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.ShowChart, contentDescription = null, tint = strokeColor, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Динамика за 7 дней", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        val activePoint = dailyTrend.getOrNull(selectedIdx)
        if (activePoint != null) {
          Surface(
            color = strokeColor.copy(alpha = 0.16f),
            shape = RoundedCornerShape(50),
            modifier = Modifier.testTag("analytics_daily_tooltip"),
          ) {
            Text(
              text = "${activePoint.label}: ${activePoint.total} (вы ${activePoint.myCount})",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = strokeColor,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }

      if (dailyTrend.isNotEmpty()) {
        Canvas(
          modifier = Modifier
            .fillMaxWidth()
            .height(128.dp)
            .pointerInput(dailyTrend) {
              detectTapGestures { offset ->
                val count = dailyTrend.size.coerceAtLeast(1)
                val idx = ((offset.x / size.width.coerceAtLeast(1)) * count)
                  .toInt()
                  .coerceIn(0, count - 1)
                selectedIdx = idx
              }
            },
        ) {
          val w = size.width
          val h = size.height
          val topPad = 12.dp.toPx()
          val bottomPad = 10.dp.toPx()
          val usableH = (h - topPad - bottomPad).coerceAtLeast(1f)
          val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
          listOf(0.25f, 0.5f, 0.75f, 1.0f).forEach { level ->
            val y = topPad + usableH * (1f - level)
            drawLine(
              color = gridColor,
              start = Offset(0f, y),
              end = Offset(w, y),
              strokeWidth = 1.dp.toPx(),
              pathEffect = dash,
            )
          }

          val points = dailyTrend.mapIndexed { i, pt ->
            val x = if (dailyTrend.size == 1) w / 2f else (i.toFloat() / (dailyTrend.size - 1)) * w
            val frac = (pt.total.toFloat() / maxTotal.toFloat()).coerceIn(0f, 1f) * animProgress
            val y = topPad + usableH * (1f - frac)
            Offset(x, y)
          }

          val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
              val prev = points[i - 1]
              val cur = points[i]
              val midX = (prev.x + cur.x) / 2f
              cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
            }
          }

          val areaPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, h)
            lineTo(points.first().x, h)
            close()
          }

          drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(
              colors = listOf(strokeColor.copy(alpha = 0.34f), strokeColor.copy(alpha = 0.02f)),
            ),
          )
          drawPath(
            path = linePath,
            color = strokeColor,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
          )

          points.forEachIndexed { idx, pt ->
            val isSel = idx == selectedIdx
            drawCircle(
              color = if (isSel) dotColor else strokeColor,
              radius = if (isSel) 5.5.dp.toPx() else 3.5.dp.toPx(),
              center = pt,
            )
            if (isSel) {
              drawCircle(
                color = Color.White,
                radius = 2.5.dp.toPx(),
                center = pt,
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          dailyTrend.forEach { pt ->
            Text(
              text = pt.label,
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MediaBreakdownChartCard(
  data: ChatAnalyticsDashboardData,
) {
  val entries = data.mediaBreakdown
  val totalSum = entries.sumOf { it.count }.coerceAtLeast(1)

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("analytics_media_breakdown_card"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text("Типы медиа и контента", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      if (entries.isEmpty()) {
        Text(
          text = "Фото, голосовые, GIF, кружки и опросы будут отображаться здесь после отправки.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Box(
            modifier = Modifier.size(96.dp),
            contentAlignment = Alignment.Center,
          ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val strokeW = 14.dp.toPx()
              var startAngle = -90f
              entries.forEach { entry ->
                val sweep = (entry.count.toFloat() / totalSum.toFloat()) * 360f
                drawArc(
                  color = Color(entry.colorHex),
                  startAngle = startAngle,
                  sweepAngle = (sweep - 2f).coerceAtLeast(2f),
                  useCenter = false,
                  style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )
                startAngle += sweep
              }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "${entries.sumOf { it.count }}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "единиц",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            entries.forEach { entry ->
              val pct = ((entry.count * 100f) / totalSum).roundToInt()
              Surface(
                color = Color(entry.colorHex).copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(8.dp)
                      .clip(CircleShape)
                      .background(Color(entry.colorHex)),
                  )
                  Text(
                    text = "${entry.labelRu}: ${entry.count} ($pct%)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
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

private fun resolveAnalyticsRoomLabel(
  room: ChatRoom,
  currentUserId: String,
  peerDisplayNames: Map<String, String>,
): String {
  if (room.parsedType == ChatType.DIRECT) {
    val peerUid = room.memberUids.firstOrNull { it != currentUserId }
    val resolved = peerUid?.let { peerDisplayNames[it] }?.takeIf { it.isNotBlank() }
    if (resolved != null) return resolved
  }
  return room.title.ifBlank { room.parsedType.labelRu }
}

private const val SCOPE_ALL = "__ALL_CHATS__"
