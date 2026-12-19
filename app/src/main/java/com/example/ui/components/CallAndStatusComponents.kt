package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.audio.VoicePlayerManager
import com.example.data.model.CallAudioRoute
import com.example.data.model.CallStatus
import com.example.data.model.NovaCallSession
import com.example.data.model.STATUS_BACKGROUNDS
import com.example.data.model.StoryStatusResolver
import com.example.data.model.UserStatusStory
import com.example.ui.theme.NovaCyan
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NovaCallOverlayDialog(
  call: NovaCallSession,
  currentUserId: String,
  elapsedSec: Long,
  isSpeakerOn: Boolean,
  connectionStatus: String = "",
  audioRoute: CallAudioRoute = if (isSpeakerOn) CallAudioRoute.SPEAKER else CallAudioRoute.EARPIECE,
  availableAudioRoutes: Set<CallAudioRoute> = setOf(CallAudioRoute.EARPIECE, CallAudioRoute.SPEAKER),
  peerConnectionStates: Map<String, String> = emptyMap(),
  onForceEndGroupCall: (() -> Unit)? = null,
  onInviteGroupCall: (() -> Unit)? = null,
  onAccept: () -> Unit,
  onEndOrDecline: () -> Unit,
  onToggleMic: () -> Unit,
  onToggleSpeaker: () -> Unit,
  onMinimize: () -> Unit = {},
  onSelectAudioRoute: (CallAudioRoute) -> Unit = { route ->
    if ((route == CallAudioRoute.SPEAKER) != isSpeakerOn) onToggleSpeaker()
  },
) {
  val context = LocalContext.current
  val isGroup = call.groupCall
  val isIncoming = !isGroup && call.calleeUid == currentUserId
  val peerName = when {
    isGroup -> call.chatTitle.ifBlank { call.calleeName.ifBlank { "Групповой звонок" } }
    isIncoming -> call.callerName
    else -> call.calleeName
  }
  val peerAvatarUrl = if (isGroup) "" else if (isIncoming) call.callerAvatarUrl else call.calleeAvatarUrl
  val peerAvatarPreset = if (isGroup) call.calleeAvatarPreset else if (isIncoming) call.callerAvatarPreset else call.calleeAvatarPreset
  val isMicMuted = currentUserId in call.mutedByUids
  val isActive = call.parsedStatus == CallStatus.ACTIVE
  val activeUids = call.resolvedActiveParticipantUids

  var hasMicPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
    )
  }

  val permLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasMicPermission = granted
  }

  LaunchedEffect(call.id, call.status) {
    if (!hasMicPermission) {
      permLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
  }

  Dialog(
    onDismissRequest = onMinimize,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      dismissOnBackPress = true,
      dismissOnClickOutside = false,
    ),
  ) {
    Surface(
      color = Color(0xFF060C1A),
      modifier = Modifier
        .fillMaxSize()
        .testTag("nova_call_overlay"),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(Color(0xFF0B1936), Color(0xFF060C1A), Color(0xFF0F172A)),
            ),
          )
          .systemBarsPadding(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          // Top utility bar + header
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                color = Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                  .clip(RoundedCornerShape(50))
                  .clickable(onClick = onMinimize)
                  .testTag("call_minimize_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Свернуть звонок",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = "Свернуть",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                  )
                }
              }

              Surface(
                color = NovaCyan.copy(alpha = 0.16f),
                shape = RoundedCornerShape(50),
              ) {
                Text(
                  text = if (isActive) "Фоновый звонок • E2EE" else "Notechat • WebRTC",
                  color = NovaCyan,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
              }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = peerName.ifBlank { "Участник Notechat" },
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
            Text(
              text = when {
                isActive -> VoicePlayerManager.formatDuration(elapsedSec * 1000L)
                isIncoming -> "Входящий аудиозвонок..."
                else -> "Вызов..."
              },
              style = MaterialTheme.typography.titleMedium,
              color = Color(0xFF94A3B8),
              modifier = Modifier.testTag("call_status_label"),
            )
            if (connectionStatus.isNotBlank()) {
              Text(
                text = connectionStatus,
                style = MaterialTheme.typography.labelMedium,
                color = NovaCyan.copy(alpha = 0.9f),
                modifier = Modifier.testTag("call_connection_status_label"),
              )
            }
            if (!hasMicPermission) {
              Surface(
                color = Color(0xFFEF4444).copy(alpha = 0.22f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { permLauncher.launch(Manifest.permission.RECORD_AUDIO) },
              ) {
                Text(
                  text = "Разрешите доступ к микрофону для фонового звонка",
                  color = Color(0xFFFCA5A5),
                  style = MaterialTheme.typography.labelSmall,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
              }
            }
          }

          if (isGroup) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .testTag("group_call_participants_panel"),
            ) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  color = NovaCyan.copy(alpha = 0.16f),
                  shape = RoundedCornerShape(50),
                  border = BorderStroke(1.dp, NovaCyan.copy(alpha = 0.35f)),
                ) {
                  Text(
                    text = "В разговоре: ${activeUids.size.coerceAtLeast(1)} уч.",
                    color = NovaCyan,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                  )
                }
                if (onInviteGroupCall != null) {
                  Surface(
                    color = Color.White.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                      .clip(RoundedCornerShape(50))
                      .clickable(onClick = onInviteGroupCall)
                      .testTag("group_call_invite_button"),
                  ) {
                    Text(
                      text = "Позвать в звонок",
                      color = Color.White,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                  }
                }
              }
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                activeUids.forEach { pUid ->
                  val pName = call.activeParticipantNames[pUid]
                    ?: if (pUid == currentUserId) "Вы" else if (pUid == call.callerUid) call.callerName else "Участник"
                  val pMuted = pUid in call.mutedByUids
                  val meshStatus = if (pUid == currentUserId) "" else peerConnectionStates[pUid].orEmpty()
                  Surface(
                    color = Color.White.copy(alpha = if (pUid == currentUserId) 0.18f else 0.10f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                      1.dp,
                      if (pMuted) Color(0xFF64748B).copy(alpha = 0.4f) else NovaCyan.copy(alpha = 0.45f),
                    ),
                    modifier = Modifier.testTag("group_call_participant_$pUid"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      NovaAvatar(
                        displayName = pName,
                        avatarUrl = "",
                        avatarPreset = if (pUid == currentUserId) "nova_cyan" else "nova_indigo",
                        size = 28.dp,
                        showStatusBadge = false,
                      )
                      Column {
                        Text(
                          text = if (pUid == currentUserId) "$pName (Вы)" else pName,
                          color = Color.White,
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = FontWeight.SemiBold,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        if (meshStatus.isNotBlank()) {
                          Text(
                            text = meshStatus,
                            color = if (meshStatus == "Подключён") Color(0xFF34D399) else NovaCyan,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                          )
                        }
                      }
                      Icon(
                        imageVector = if (pMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                        contentDescription = if (pMuted) "Микрофон выключен" else "Микрофон включён",
                        tint = if (pMuted) Color(0xFFFCA5A5) else Color(0xFF34D399),
                        modifier = Modifier.size(14.dp),
                      )
                    }
                  }
                }
              }
            }
          } else {
            Box(
              modifier = Modifier.size(200.dp),
              contentAlignment = Alignment.Center,
            ) {
              NovaAvatar(
                displayName = peerName.ifBlank { "Notechat" },
                avatarUrl = peerAvatarUrl,
                avatarPreset = peerAvatarPreset,
                size = 136.dp,
                showStatusBadge = false,
              )
            }
          }

          // Bottom Audio Call Action Buttons & Mobility Audio Routing
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(bottom = 14.dp),
          ) {
            if (isIncoming && !isActive) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  IconButton(
                    onClick = onEndOrDecline,
                    modifier = Modifier
                      .size(66.dp)
                      .clip(CircleShape)
                      .background(Color(0xFFEF4444))
                      .testTag("call_decline_button"),
                  ) {
                    Icon(Icons.Filled.CallEnd, contentDescription = "Отклонить", tint = Color.White, modifier = Modifier.size(30.dp))
                  }
                  Spacer(modifier = Modifier.height(6.dp))
                  Text("Отклонить", color = Color.White, style = MaterialTheme.typography.labelMedium)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  IconButton(
                    onClick = onAccept,
                    modifier = Modifier
                      .size(66.dp)
                      .clip(CircleShape)
                      .background(Color(0xFF10B981))
                      .testTag("call_accept_button"),
                  ) {
                    Icon(Icons.Filled.Call, contentDescription = "Ответить", tint = Color.White, modifier = Modifier.size(30.dp))
                  }
                  Spacer(modifier = Modifier.height(6.dp))
                  Text("Ответить", color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
              }
            } else {
              // Audio Route Chips (Phone / Speaker / Bluetooth / Headset)
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                val orderedRoutes = listOf(
                  CallAudioRoute.EARPIECE,
                  CallAudioRoute.SPEAKER,
                  CallAudioRoute.BLUETOOTH,
                  CallAudioRoute.WIRED_HEADSET,
                ).filter { it in availableAudioRoutes || it == audioRoute }
                orderedRoutes.forEach { route ->
                  val selected = audioRoute == route
                  Surface(
                    color = if (selected) NovaCyan.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                      .clip(RoundedCornerShape(50))
                      .clickable { onSelectAudioRoute(route) }
                      .testTag("call_audio_route_${route.name}"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                      Icon(
                        imageVector = when (route) {
                          CallAudioRoute.SPEAKER -> Icons.AutoMirrored.Filled.VolumeUp
                          CallAudioRoute.BLUETOOTH -> Icons.Filled.BluetoothAudio
                          CallAudioRoute.WIRED_HEADSET -> Icons.Filled.Headset
                          CallAudioRoute.EARPIECE -> Icons.Filled.PhoneInTalk
                        },
                        contentDescription = route.labelRu,
                        tint = if (selected) NovaCyan else Color(0xFFCBD5E1),
                        modifier = Modifier.size(16.dp),
                      )
                      Text(
                        text = route.labelRu,
                        color = if (selected) Color.White else Color(0xFFCBD5E1),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                      )
                    }
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                CallControlCircle(
                  icon = if (isMicMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                  label = if (isMicMuted) "Микр. выкл" else "Микрофон",
                  active = !isMicMuted,
                  testTag = "call_mic_toggle",
                  onClick = onToggleMic,
                )

                CallControlCircle(
                  icon = Icons.AutoMirrored.Filled.VolumeUp,
                  label = "Динамик",
                  active = isSpeakerOn,
                  testTag = "call_speaker_toggle",
                  onClick = onToggleSpeaker,
                )

                CallControlCircle(
                  icon = Icons.Filled.KeyboardArrowDown,
                  label = "В чаты",
                  active = false,
                  testTag = "call_minimize_circle",
                  onClick = onMinimize,
                )
              }

              Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Button(
                  onClick = onEndOrDecline,
                  colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                  shape = CircleShape,
                  modifier = Modifier
                    .height(56.dp)
                    .width(if (isGroup && call.callerUid == currentUserId && activeUids.size > 1 && onForceEndGroupCall != null) 140.dp else 190.dp)
                    .testTag("call_hangup_button"),
                ) {
                  Icon(Icons.Filled.CallEnd, contentDescription = null, tint = Color.White)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = if (isGroup && activeUids.size > 1) "Выйти" else "Завершить",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                  )
                }

                if (isGroup && call.callerUid == currentUserId && activeUids.size > 1 && onForceEndGroupCall != null) {
                  OutlinedButton(
                    onClick = onForceEndGroupCall,
                    border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.7f)),
                    shape = CircleShape,
                    modifier = Modifier
                      .height(56.dp)
                      .testTag("group_call_end_all_button"),
                  ) {
                    Text(
                      text = "Завершить всем",
                      color = Color(0xFFFCA5A5),
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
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
}

@Composable
fun ActiveCallMiniBar(
  call: NovaCallSession,
  currentUserId: String,
  elapsedSec: Long,
  isSpeakerOn: Boolean,
  audioRoute: CallAudioRoute = if (isSpeakerOn) CallAudioRoute.SPEAKER else CallAudioRoute.EARPIECE,
  onExpand: () -> Unit,
  onToggleMic: () -> Unit,
  onToggleSpeaker: () -> Unit,
  onHangup: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isGroup = call.groupCall
  val isIncoming = !isGroup && call.calleeUid == currentUserId
  val peerName = when {
    isGroup -> "${call.chatTitle.ifBlank { "Групповой звонок" }} (${call.resolvedActiveParticipantUids.size} уч.)"
    isIncoming -> call.callerName
    else -> call.calleeName
  }
  val isMicMuted = currentUserId in call.mutedByUids
  val isActive = call.parsedStatus == CallStatus.ACTIVE
  val timeLabel = if (isActive) {
    VoicePlayerManager.formatDuration(elapsedSec * 1000L)
  } else if (isIncoming) {
    "Входящий…"
  } else {
    "Вызов…"
  }

  Surface(
    color = Color(0xFF0E7490),
    shape = RoundedCornerShape(16.dp),
    shadowElevation = 6.dp,
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onExpand)
      .testTag("active_call_mini_bar"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier = Modifier
          .size(10.dp)
          .clip(CircleShape)
          .background(Color(0xFF34D399)),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = peerName.ifBlank { "Аудиозвонок Notechat" },
          color = Color.White,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
        )
        Text(
          text = "$timeLabel • ${audioRoute.labelRu}",
          color = Color(0xFFE0F2FE),
          style = MaterialTheme.typography.labelSmall,
          maxLines = 1,
        )
      }

      IconButton(
        onClick = onToggleMic,
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = if (isMicMuted) 0.28f else 0.14f))
          .testTag("mini_call_mic_toggle"),
      ) {
        Icon(
          imageVector = if (isMicMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
          contentDescription = if (isMicMuted) "Включить микрофон" else "Выключить микрофон",
          tint = Color.White,
          modifier = Modifier.size(19.dp),
        )
      }

      IconButton(
        onClick = onToggleSpeaker,
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = if (isSpeakerOn) 0.28f else 0.14f))
          .testTag("mini_call_speaker_toggle"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.VolumeUp,
          contentDescription = "Динамик",
          tint = Color.White,
          modifier = Modifier.size(19.dp),
        )
      }

      IconButton(
        onClick = onHangup,
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(Color(0xFFEF4444))
          .testTag("mini_call_hangup_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.CallEnd,
          contentDescription = "Завершить звонок",
          tint = Color.White,
          modifier = Modifier.size(19.dp),
        )
      }
    }
  }
}

@Composable
private fun CallControlCircle(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  active: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    IconButton(
      onClick = onClick,
      modifier = Modifier
        .size(54.dp)
        .clip(CircleShape)
        .background(
          if (active) Color.White.copy(alpha = 0.22f)
          else Color.White.copy(alpha = 0.08f),
        )
        .testTag(testTag),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (active) Color.White else Color(0xFF94A3B8),
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(label, color = Color(0xFFCBD5E1), style = MaterialTheme.typography.labelSmall)
  }
}

@Composable
fun StatusStoryViewerDialog(
  story: UserStatusStory,
  isMine: Boolean,
  onMarkViewed: () -> Unit,
  onDeleteStory: (String) -> Unit,
  onDismiss: () -> Unit,
  stories: List<UserStatusStory> = listOf(story),
  currentUserId: String = "",
  onMarkStoryViewed: (UserStatusStory) -> Unit = { onMarkViewed() },
  onReplyToStory: ((UserStatusStory, String) -> Unit)? = null,
) {
  val storyQueue = remember(stories, story) {
    if (stories.isNotEmpty()) stories else listOf(story)
  }
  val startIdx = remember(storyQueue, story.id, currentUserId) {
    val byId = storyQueue.indexOfFirst { it.id == story.id }
    when {
      byId >= 0 -> byId
      currentUserId.isNotBlank() -> storyQueue.indexOfFirst { currentUserId !in it.viewedBy }.coerceAtLeast(0)
      else -> 0
    }
  }
  var activeIndex by remember(storyQueue, startIdx) { mutableIntStateOf(startIdx.coerceIn(0, storyQueue.lastIndex)) }
  val currentStory = storyQueue[activeIndex.coerceIn(0, storyQueue.lastIndex)]

  val bgPreset = remember(currentStory.backgroundId) {
    STATUS_BACKGROUNDS.firstOrNull { it.id == currentStory.backgroundId } ?: STATUS_BACKGROUNDS.first()
  }
  val decodedInline = remember(currentStory.id, currentStory.imageInlineBase64) {
    if (currentStory.imageInlineBase64.isNotBlank()) {
      runCatching {
        val raw = Base64.decode(currentStory.imageInlineBase64, Base64.NO_WRAP)
        BitmapFactory.decodeByteArray(raw, 0, raw.size)?.asImageBitmap()
      }.getOrNull()
    } else {
      null
    }
  }
  var progress by remember(currentStory.id) { mutableFloatStateOf(0f) }
  var isPaused by remember(currentStory.id) { mutableStateOf(false) }
  var replyText by remember(currentStory.id) { mutableStateOf("") }
  val remainingLabel = remember(currentStory.expiresAtMillis) {
    StoryStatusResolver.formatRemainingLabel(currentStory.expiresAtMillis)
  }

  LaunchedEffect(currentStory.id) {
    onMarkStoryViewed(currentStory)
    progress = 0f
  }

  LaunchedEffect(currentStory.id, isPaused, replyText.isNotEmpty()) {
    val holdPaused = isPaused || replyText.isNotEmpty()
    if (holdPaused) return@LaunchedEffect
    val durationMs = 7500L
    val stepMs = 60L
    while (progress < 1f) {
      delay(stepMs)
      progress = (progress + (stepMs.toFloat() / durationMs.toFloat())).coerceIn(0f, 1f)
    }
    if (activeIndex < storyQueue.lastIndex) {
      activeIndex++
    } else {
      onDismiss()
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.linearGradient(
            listOf(Color(bgPreset.startHex), Color(bgPreset.endHex)),
          ),
        )
        .testTag("status_story_viewer"),
    ) {
      val hasPhotoMedia = decodedInline != null || currentStory.imageUrl.isNotBlank()
      when {
        decodedInline != null -> {
          Image(
            bitmap = decodedInline,
            contentDescription = currentStory.text,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  listOf(
                    Color.Black.copy(alpha = 0.48f),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.68f),
                  ),
                ),
              ),
          )
        }
        currentStory.imageUrl.isNotBlank() -> {
          AsyncImage(
            model = currentStory.imageUrl,
            contentDescription = currentStory.text,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  listOf(
                    Color.Black.copy(alpha = 0.48f),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.68f),
                  ),
                ),
              ),
          )
        }
      }

      // Tap navigation zones: left 30% previous story, right 70% next story
      Row(modifier = Modifier.fillMaxSize()) {
        Box(
          modifier = Modifier
            .weight(0.32f)
            .fillMaxHeight()
            .pointerInput(currentStory.id, storyQueue.size) {
              detectTapGestures(
                onTap = {
                  if (activeIndex > 0) activeIndex-- else progress = 0f
                },
                onLongPress = { isPaused = !isPaused },
              )
            }
            .testTag("story_prev_tap_zone"),
        )
        Box(
          modifier = Modifier
            .weight(0.68f)
            .fillMaxHeight()
            .pointerInput(currentStory.id, storyQueue.size) {
              detectTapGestures(
                onTap = {
                  if (activeIndex < storyQueue.lastIndex) activeIndex++ else onDismiss()
                },
                onLongPress = { isPaused = !isPaused },
              )
            }
            .testTag("story_next_tap_zone"),
        )
      }

      Column(
        modifier = Modifier
          .fillMaxSize()
          .systemBarsPadding()
          .imePadding()
          .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            storyQueue.forEachIndexed { idx, _ ->
              val segProgress = when {
                idx < activeIndex -> 1f
                idx == activeIndex -> progress
                else -> 0f
              }
              LinearProgressIndicator(
                progress = { segProgress },
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.30f),
                modifier = Modifier
                  .weight(1f)
                  .height(3.5.dp)
                  .clip(RoundedCornerShape(50)),
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            NovaAvatar(
              displayName = currentStory.authorName,
              avatarUrl = currentStory.authorAvatarUrl,
              avatarPreset = currentStory.authorAvatarPreset,
              size = 42.dp,
              showStatusBadge = false,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = currentStory.authorName,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = "$remainingLabel • Контактам",
                  color = Color.White.copy(alpha = 0.85f),
                  style = MaterialTheme.typography.labelSmall,
                  modifier = Modifier.testTag("story_ttl_badge"),
                )
                if (storyQueue.size > 1) {
                  Text(
                    text = "${activeIndex + 1}/${storyQueue.size}",
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.labelSmall,
                  )
                }
              }
            }
            IconButton(
              onClick = { isPaused = !isPaused },
              modifier = Modifier.testTag("story_pause_button"),
            ) {
              Icon(
                imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                contentDescription = if (isPaused) "Продолжить" else "Пауза",
                tint = Color.White,
              )
            }
            if (isMine || currentStory.authorUid == currentUserId) {
              IconButton(
                onClick = {
                  onDeleteStory(currentStory.id)
                  if (storyQueue.size <= 1) {
                    onDismiss()
                  } else if (activeIndex >= storyQueue.lastIndex) {
                    activeIndex = (activeIndex - 1).coerceAtLeast(0)
                  }
                },
                modifier = Modifier.testTag("story_delete_button"),
              ) {
                Icon(Icons.Filled.Delete, contentDescription = "Удалить историю", tint = Color.White)
              }
            }
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.testTag("story_close_button"),
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = Color.White)
            }
          }
        }

        if (!hasPhotoMedia) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(text = currentStory.emoji.ifBlank { "✨" }, fontSize = 54.sp)
            Text(
              text = currentStory.text,
              style = MaterialTheme.typography.headlineSmall,
              color = Color.White,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 16.dp),
            )
          }
        } else {
          Spacer(modifier = Modifier.weight(1f))
        }

        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          if (hasPhotoMedia && currentStory.text.isNotBlank() && currentStory.text != "Новый статус") {
            Surface(
              color = Color.Black.copy(alpha = 0.56f),
              shape = RoundedCornerShape(18.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                if (currentStory.emoji.isNotBlank()) {
                  Text(text = currentStory.emoji, fontSize = 20.sp)
                }
                Text(
                  text = currentStory.text,
                  color = Color.White,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                )
              }
            }
          }

          if (!isMine && currentStory.authorUid != currentUserId && onReplyToStory != null) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = replyText,
                onValueChange = { replyText = it.take(240) },
                placeholder = { Text("Ответить на историю...", color = Color.White.copy(alpha = 0.7f)) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedTextColor = Color.White,
                  unfocusedTextColor = Color.White,
                  focusedContainerColor = Color.Black.copy(alpha = 0.45f),
                  unfocusedContainerColor = Color.Black.copy(alpha = 0.35f),
                  focusedBorderColor = Color.White.copy(alpha = 0.7f),
                  unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("story_reply_input"),
              )
              Surface(
                color = NovaCyan,
                shape = CircleShape,
                modifier = Modifier
                  .size(48.dp)
                  .clip(CircleShape)
                  .clickable(enabled = replyText.isNotBlank()) {
                    val clean = replyText.trim()
                    if (clean.isNotEmpty()) {
                      onReplyToStory(currentStory, clean)
                      replyText = ""
                      onDismiss()
                    }
                  }
                  .testTag("story_reply_send_button"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Отправить ответ",
                    tint = Color.Black,
                  )
                }
              }
            }
          }

          Surface(
            color = Color.Black.copy(alpha = 0.48f),
            shape = RoundedCornerShape(50),
            modifier = Modifier.testTag("story_views_badge"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Visibility,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "Просмотров: ${currentStory.viewedBy.size}",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddStatusStorySheet(
  currentCustomStatus: String,
  onDismiss: () -> Unit,
  onPublishStory: (text: String, emoji: String, backgroundId: String, imageUri: Uri?, updateSubtitle: Boolean) -> Unit,
  onSaveSubtitleOnly: (String) -> Unit,
) {
  var statusText by remember { mutableStateOf("") }
  var selectedEmoji by remember { mutableStateOf("⚡") }
  var selectedBgId by remember { mutableStateOf(STATUS_BACKGROUNDS.first().id) }
  var pickedImageUri by remember { mutableStateOf<Uri?>(null) }
  var isPhotoMode by remember { mutableStateOf(false) }
  var alsoUpdateProfileSubtitle by remember { mutableStateOf(true) }

  val emojiChoices = listOf("⚡", "🔥", "🚀", "💻", "🎧", "☕", "🌙", "✨")
  val activeBg = remember(selectedBgId) {
    STATUS_BACKGROUNDS.firstOrNull { it.id == selectedBgId } ?: STATUS_BACKGROUNDS.first()
  }

  val imageLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      pickedImageUri = uri
      isPhotoMode = true
    }
  }

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("add_status_story_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Новая история (24 часа)",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Schedule,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = "Исчезнет через 24 часа • Видна вашим контактам",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // Live Story Preview Card
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(150.dp)
          .clip(RoundedCornerShape(18.dp))
          .background(Brush.linearGradient(listOf(Color(activeBg.startHex), Color(activeBg.endHex))))
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
          .testTag("story_composer_preview"),
        contentAlignment = Alignment.Center,
      ) {
        if (pickedImageUri != null) {
          AsyncImage(
            model = pickedImageUri,
            contentDescription = "Предпросмотр фото-истории",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(Color.Black.copy(alpha = 0.35f)),
          )
        }
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.padding(14.dp),
        ) {
          Text(text = selectedEmoji, fontSize = 30.sp)
          Text(
            text = statusText.ifBlank {
              if (pickedImageUri != null) "Фото-история без подписи" else "Ваш текстовый статус на 24 часа"
            },
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = !isPhotoMode && pickedImageUri == null,
          onClick = {
            isPhotoMode = false
            pickedImageUri = null
          },
          leadingIcon = { Icon(Icons.Filled.TextFields, contentDescription = null, modifier = Modifier.size(16.dp)) },
          label = { Text("Текстовый статус") },
          modifier = Modifier.testTag("story_mode_text_chip"),
        )
        FilterChip(
          selected = isPhotoMode || pickedImageUri != null,
          onClick = {
            isPhotoMode = true
            imageLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
          },
          leadingIcon = { Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp)) },
          label = { Text("Фото-история") },
          modifier = Modifier.testTag("story_mode_photo_chip"),
        )
      }

      OutlinedTextField(
        value = statusText,
        onValueChange = { statusText = it.take(180) },
        label = { Text(if (pickedImageUri != null) "Подпись к фото (необязательно)" else "Что нового?") },
        placeholder = { Text(currentCustomStatus.ifBlank { "Например: Работаю над проектом 🚀" }) },
        maxLines = 3,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("add_status_text_input"),
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        emojiChoices.forEach { emoji ->
          FilterChip(
            selected = selectedEmoji == emoji,
            onClick = { selectedEmoji = emoji },
            label = { Text(emoji, fontSize = 18.sp) },
          )
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        STATUS_BACKGROUNDS.forEach { bg ->
          FilterChip(
            selected = selectedBgId == bg.id,
            onClick = { selectedBgId = bg.id },
            label = { Text(bg.label) },
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = {
            imageLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
          },
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("story_pick_photo_button"),
        ) {
          Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(if (pickedImageUri != null) "Фото выбрано ✓ (заменить)" else "Выбрать фото из галереи")
        }
        if (pickedImageUri != null) {
          OutlinedButton(
            onClick = { pickedImageUri = null },
            modifier = Modifier
              .height(48.dp)
              .testTag("story_clear_photo_button"),
          ) {
            Icon(Icons.Filled.Delete, contentDescription = "Убрать фото", modifier = Modifier.size(18.dp))
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Также показывать статус под именем",
          style = MaterialTheme.typography.bodySmall,
          modifier = Modifier.weight(1f),
        )
        Switch(checked = alsoUpdateProfileSubtitle, onCheckedChange = { alsoUpdateProfileSubtitle = it })
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (currentCustomStatus.isNotBlank()) {
          TextButton(
            onClick = {
              onSaveSubtitleOnly("")
              onDismiss()
            },
          ) {
            Text("Очистить подпись")
          }
        }
        Button(
          onClick = {
            onPublishStory(statusText, selectedEmoji, selectedBgId, pickedImageUri, alsoUpdateProfileSubtitle)
            onDismiss()
          },
          enabled = statusText.isNotBlank() || pickedImageUri != null,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("publish_status_button"),
        ) {
          Text("Опубликовать историю")
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
    }
  }
}
