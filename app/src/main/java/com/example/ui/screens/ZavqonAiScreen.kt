package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DecryptedMessage
import com.example.data.model.MessageDeliveryStatus
import com.example.data.model.MessageType
import com.example.data.model.SenderType
import com.example.data.model.UiState
import com.example.data.model.UserStatus
import com.example.data.repository.AiStreamState
import com.example.performance.LocalNovaPerf
import com.example.ui.components.AnimatedMessageReveal
import com.example.ui.components.FullScreenImagePreviewDialog
import com.example.ui.components.MediaMessageBubbleContent
import com.example.ui.components.NovaAvatar
import com.example.ui.components.buildHighlightedText
import com.example.ui.components.openDecryptedFileWithSystem
import com.example.ui.theme.AiBubbleDark
import com.example.ui.theme.AiBubbleLight
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaMotion
import com.example.ui.theme.OutgoingBubbleDark
import com.example.ui.theme.OutgoingBubbleLight
import com.example.ui.theme.bubbleTapSpring
import com.example.ui.theme.discordPressScale
import com.example.ui.viewmodel.NovaSearchMatcher
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.launch

private val ZAVQON_STARTER_PROMPTS = listOf(
  "Объясни E2EE в Notechat",
  "Придумай пост для канала",
  "Переведи на английский: Привет, команда!",
  "Составь план дня",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ZavqonAiScreen(
  messagesState: UiState<List<DecryptedMessage>>,
  aiStreamState: AiStreamState,
  currentUserId: String,
  compactMode: Boolean,
  onSendPrompt: (String, Uri?) -> Unit,
  onRetryLastPrompt: () -> Unit,
  onDismissError: () -> Unit,
  onResetConversation: () -> Unit,
  onResolveMediaFile: suspend (DecryptedMessage) -> Result<File>,
  onDeleteMessage: (DecryptedMessage) -> Unit = {},
  initialDraft: String = "",
  onDraftChanged: (String) -> Unit = {},
  modifier: Modifier = Modifier,
) = SpeakAiScreen(
  messagesState = messagesState,
  aiStreamState = aiStreamState,
  currentUserId = currentUserId,
  compactMode = compactMode,
  onSendPrompt = onSendPrompt,
  onRetryLastPrompt = onRetryLastPrompt,
  onDismissError = onDismissError,
  onResetConversation = onResetConversation,
  onResolveMediaFile = onResolveMediaFile,
  onDeleteMessage = onDeleteMessage,
  initialDraft = initialDraft,
  onDraftChanged = onDraftChanged,
  modifier = modifier,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SpeakAiScreen(
  messagesState: UiState<List<DecryptedMessage>>,
  aiStreamState: AiStreamState,
  currentUserId: String,
  compactMode: Boolean,
  onSendPrompt: (String, Uri?) -> Unit,
  onRetryLastPrompt: () -> Unit,
  onDismissError: () -> Unit,
  onResetConversation: () -> Unit,
  onResolveMediaFile: suspend (DecryptedMessage) -> Result<File>,
  onDeleteMessage: (DecryptedMessage) -> Unit = {},
  initialDraft: String = "",
  onDraftChanged: (String) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val perfConfig = LocalNovaPerf.current
  val clipboardManager = LocalClipboardManager.current
  val scope = rememberCoroutineScope()
  var promptInput by remember { mutableStateOf(initialDraft) }
  var didHydrateDraft by remember { mutableStateOf(initialDraft.isNotEmpty()) }
  LaunchedEffect(initialDraft) {
    if (!didHydrateDraft && promptInput.isEmpty() && initialDraft.isNotEmpty()) {
      promptInput = initialDraft
      didHydrateDraft = true
    }
  }
  var isLocalSearchOpen by remember { mutableStateOf(false) }
  var localSearchQuery by remember { mutableStateOf("") }
  var localSearchFilterOnly by remember { mutableStateOf(false) }
  var activeSearchMatchCursor by remember { mutableIntStateOf(0) }
  var pendingImageUri by remember { mutableStateOf<Uri?>(null) }
  var previewImageState by remember { mutableStateOf<Pair<File, String>?>(null) }
  var deleteTargetMessage by remember { mutableStateOf<DecryptedMessage?>(null) }
  val listState = rememberLazyListState()
  val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
  val dayFormat = remember { SimpleDateFormat("d MMMM", Locale.forLanguageTag("ru")) }

  if (isLocalSearchOpen) {
    BackHandler {
      isLocalSearchOpen = false
      localSearchQuery = ""
      localSearchFilterOnly = false
    }
  }

  val pickImageLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      pendingImageUri = uri
    }
  }

  val msgList = (messagesState as? UiState.Success)?.data.orEmpty()
  val cleanSearchQuery = localSearchQuery.trim()
  val matchedMessageIds = remember(msgList, cleanSearchQuery) {
    if (cleanSearchQuery.isEmpty()) emptyList()
    else msgList.filter { NovaSearchMatcher.matchesMessage(it, cleanSearchQuery) }.map { it.raw.id }
  }
  val matchedIdSet = remember(matchedMessageIds) { matchedMessageIds.toSet() }
  val displayedMsgList = remember(msgList, localSearchFilterOnly, cleanSearchQuery, matchedIdSet) {
    if (localSearchFilterOnly && cleanSearchQuery.isNotEmpty()) {
      msgList.filter { it.raw.id in matchedIdSet }
    } else {
      msgList
    }
  }
  val activeSearchMatchId = matchedMessageIds.getOrNull(activeSearchMatchCursor)

  val isBusy = aiStreamState is AiStreamState.Thinking || aiStreamState is AiStreamState.Streaming
  val isNearBottom by remember {
    derivedStateOf {
      val info = listState.layoutInfo
      val total = info.totalItemsCount
      if (total == 0) true
      else {
        val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
        lastVisible >= total - 2
      }
    }
  }
  var didInitialScroll by remember { mutableStateOf(false) }
  var previousMessageCount by remember { mutableIntStateOf(0) }

  LaunchedEffect(cleanSearchQuery, matchedMessageIds.size) {
    if (cleanSearchQuery.isNotEmpty() && matchedMessageIds.isNotEmpty()) {
      val newestCursor = matchedMessageIds.lastIndex
      activeSearchMatchCursor = newestCursor
      val targetId = matchedMessageIds[newestCursor]
      val targetIdx = displayedMsgList.indexOfFirst { it.raw.id == targetId }
      if (targetIdx >= 0) {
        listState.animateScrollToItem(targetIdx)
      }
    } else {
      activeSearchMatchCursor = 0
    }
  }

  LaunchedEffect(msgList.size) {
    if (!didInitialScroll && msgList.isNotEmpty()) {
      listState.scrollToItem(displayedMsgList.lastIndex.coerceAtLeast(0))
      didInitialScroll = true
      previousMessageCount = msgList.size
    } else if (msgList.size > previousMessageCount) {
      val newestMine = msgList.lastOrNull()?.raw?.senderId == currentUserId
      if ((isNearBottom || newestMine) && !isLocalSearchOpen && displayedMsgList.isNotEmpty()) {
        listState.animateScrollToItem(displayedMsgList.lastIndex)
      }
      previousMessageCount = msgList.size
    } else {
      previousMessageCount = msgList.size
    }
  }

  LaunchedEffect(aiStreamState) {
    if (isBusy && isNearBottom && displayedMsgList.isNotEmpty()) {
      listState.scrollToItem(displayedMsgList.size)
    }
  }

  Scaffold(
    modifier = modifier,
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface,
        ),
        title = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            NovaAvatar(
              displayName = "SpeakAI",
              avatarPreset = "zavqon_ai",
              status = UserStatus.ONLINE,
              showStatusBadge = true,
              size = 38.dp,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = "SpeakAI",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                  imageVector = Icons.Filled.AutoAwesome,
                  contentDescription = null,
                  tint = NovaCyan,
                  modifier = Modifier.size(16.dp),
                )
              }
              Text(
                text = "ChatGPT • В сети",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        },
        actions = {
          IconButton(
            onClick = {
              isLocalSearchOpen = !isLocalSearchOpen
              if (!isLocalSearchOpen) {
                localSearchQuery = ""
                localSearchFilterOnly = false
              }
            },
            modifier = Modifier.testTag("ai_local_search_button"),
          ) {
            Icon(
              imageVector = if (isLocalSearchOpen) Icons.Filled.Close else Icons.Filled.Search,
              contentDescription = if (isLocalSearchOpen) "Закрыть поиск" else "Поиск в диалоге",
              tint = if (isLocalSearchOpen) NovaCyan else MaterialTheme.colorScheme.onSurface,
            )
          }
          IconButton(
            onClick = onResetConversation,
            enabled = !isBusy,
            modifier = Modifier.testTag("zavqon_reset_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = "Новый диалог со SpeakAI",
            )
          }
        },
      )
    },
    bottomBar = {
      Surface(tonalElevation = 3.dp) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(
              WindowInsets.navigationBars
                .union(WindowInsets.ime)
                .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
            ),
        ) {
          AnimatedVisibility(
            visible = isBusy,
            enter = NovaMotion.chipBarEnter(),
            exit = NovaMotion.chipBarExit(),
          ) {
            LinearProgressIndicator(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("zavqon_streaming_progress"),
            )
          }

          AnimatedVisibility(
            visible = pendingImageUri != null,
            enter = NovaMotion.chipBarEnter(),
            exit = NovaMotion.chipBarExit(),
          ) {
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Filled.AddPhotoAlternate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Фото прикреплено для анализа SpeakAI",
                    style = MaterialTheme.typography.labelMedium,
                  )
                }
                IconButton(
                  onClick = { pendingImageUri = null },
                  modifier = Modifier.size(28.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Убрать фото",
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
          }

          AnimatedVisibility(
            visible = promptInput.isNotBlank(),
            enter = NovaMotion.chipBarEnter(),
            exit = NovaMotion.chipBarExit(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 0.dp)
                .testTag("zavqon_draft_indicator"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Edit,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = "Черновик • не отправлено",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Medium,
                  color = MaterialTheme.colorScheme.error,
                )
              }
              Row(
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .clickable {
                    promptInput = ""
                    onDraftChanged("")
                  }
                  .padding(horizontal = 8.dp, vertical = 4.dp)
                  .testTag("zavqon_clear_draft_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "Очистить черновик",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = "Убрать",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          val canSend = (promptInput.isNotBlank() || pendingImageUri != null) && !isBusy
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 6.dp),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                onClick = {
                  pickImageLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                  )
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("zavqon_attach_photo_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.AddPhotoAlternate,
                  contentDescription = "Прикрепить фото для SpeakAI",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              OutlinedTextField(
                value = promptInput,
                onValueChange = {
                  promptInput = it
                  onDraftChanged(it)
                },
                placeholder = {
                  Text(
                    text = "Сообщение SpeakAI...",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                colors = OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = Color.Transparent,
                  unfocusedContainerColor = Color.Transparent,
                  focusedBorderColor = Color.Transparent,
                  unfocusedBorderColor = Color.Transparent,
                ),
                maxLines = 4,
                modifier = Modifier
                  .weight(1f)
                  .testTag("zavqon_prompt_input"),
              )

              Spacer(modifier = Modifier.width(4.dp))

              val sendInteraction = remember { MutableInteractionSource() }
              IconButton(
                onClick = {
                  if (canSend) {
                    val textToSend = promptInput
                    val imageToSend = pendingImageUri
                    promptInput = ""
                    pendingImageUri = null
                    onDraftChanged("")
                    onSendPrompt(textToSend, imageToSend)
                  }
                },
                enabled = canSend,
                interactionSource = sendInteraction,
                modifier = Modifier
                  .size(44.dp)
                  .discordPressScale(sendInteraction, enabled = canSend, pressedScale = 0.90f)
                  .clip(CircleShape)
                  .background(
                    if (canSend) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainerHighest,
                  )
                  .testTag("zavqon_send_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.Send,
                  contentDescription = "Отправить запрос SpeakAI",
                  tint = if (canSend) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 760.dp)
          .fillMaxSize(),
      ) {
        // Expandable Local Search Bar
        AnimatedVisibility(
          visible = isLocalSearchOpen,
          enter = NovaMotion.chipBarEnter(),
          exit = NovaMotion.chipBarExit(),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                OutlinedTextField(
                  value = localSearchQuery,
                  onValueChange = { localSearchQuery = it },
                  placeholder = { Text("Поиск по сообщениям...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                  leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                  trailingIcon = {
                    if (localSearchQuery.isNotEmpty()) {
                      IconButton(onClick = { localSearchQuery = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Очистить запрос")
                      }
                    }
                  },
                  singleLine = true,
                  shape = RoundedCornerShape(18.dp),
                  colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                    unfocusedBorderColor = Color.Transparent,
                  ),
                  modifier = Modifier
                    .weight(1f)
                    .testTag("ai_local_search_input"),
                )
                if (cleanSearchQuery.isNotEmpty()) {
                  IconButton(
                    enabled = matchedMessageIds.isNotEmpty(),
                    onClick = {
                      val prev = if (activeSearchMatchCursor > 0) activeSearchMatchCursor - 1 else matchedMessageIds.lastIndex
                      activeSearchMatchCursor = prev
                      val targetId = matchedMessageIds.getOrNull(prev)
                      val targetIdx = displayedMsgList.indexOfFirst { it.raw.id == targetId }
                      if (targetIdx >= 0) scope.launch { listState.animateScrollToItem(targetIdx) }
                    },
                  ) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Предыдущее совпадение")
                  }
                  IconButton(
                    enabled = matchedMessageIds.isNotEmpty(),
                    onClick = {
                      val next = if (activeSearchMatchCursor < matchedMessageIds.lastIndex) activeSearchMatchCursor + 1 else 0
                      activeSearchMatchCursor = next
                      val targetId = matchedMessageIds.getOrNull(next)
                      val targetIdx = displayedMsgList.indexOfFirst { it.raw.id == targetId }
                      if (targetIdx >= 0) scope.launch { listState.animateScrollToItem(targetIdx) }
                    },
                  ) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Следующее совпадение")
                  }
                }
              }

              if (cleanSearchQuery.isNotEmpty()) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = if (matchedMessageIds.isEmpty()) "Совпадений: 0"
                    else "Найдено: ${activeSearchMatchCursor + 1} / ${matchedMessageIds.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  FilterChip(
                    selected = localSearchFilterOnly,
                    onClick = { localSearchFilterOnly = !localSearchFilterOnly },
                    label = { Text("Только найденные") },
                  )
                }
              }
            }
          }
        }

        // Starter prompt chips bar (collapses while searching)
        AnimatedVisibility(
          visible = !isLocalSearchOpen,
          enter = NovaMotion.chipBarEnter(),
          exit = NovaMotion.chipBarExit(),
        ) {
          LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            itemsIndexed(ZAVQON_STARTER_PROMPTS) { idx, chipPrompt ->
              AssistChip(
                onClick = {
                  if (!isBusy) onSendPrompt(chipPrompt, null)
                },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                  )
                },
                label = { Text(chipPrompt, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("zavqon_chip_$idx"),
              )
            }
          }
        }

        when (messagesState) {
          is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              CircularProgressIndicator()
            }
          }
          is UiState.Error -> {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = messagesState.message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
          is UiState.Success -> {
            val seenMessageIds = remember { mutableSetOf<String>() }
            var baselineCaptured by remember { mutableStateOf(false) }
            if (!baselineCaptured) {
              msgList.forEach { seenMessageIds.add(it.raw.id) }
              baselineCaptured = true
            }
            val rowMetaList = remember(displayedMsgList) {
              buildNovaMessageRowMeta(
                messages = displayedMsgList,
                isChannel = false,
                blockedUserIds = emptySet(),
                dayFormat = dayFormat,
                timeFormat = timeFormat,
              )
            }
            Box(modifier = Modifier.fillMaxSize()) {
              LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 72.dp),
                verticalArrangement = Arrangement.spacedBy(if (compactMode) 5.dp else 9.dp),
                modifier = Modifier
                  .fillMaxSize()
                  .testTag("zavqon_messages_list"),
              ) {
                if (isLocalSearchOpen && cleanSearchQuery.isNotEmpty() && displayedMsgList.isEmpty()) {
                  item(key = "ai_local_search_empty") {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 48.dp)
                        .testTag("ai_local_search_empty"),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.SearchOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(44.dp),
                      )
                      Text(
                        text = "По запросу «$cleanSearchQuery» сообщений нет",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                  }
                }

                itemsIndexed(
                  items = displayedMsgList,
                  key = { _, it -> it.raw.id },
                  contentType = { _, it -> it.raw.messageType },
                ) { index, item ->
                  val msg = item.raw
                  val isMine = msg.senderId == currentUserId && msg.senderType == SenderType.USER.name
                  val meta = rowMetaList[index]
                  val showDateSeparator = meta.showDateSeparator
                  val dateLabel = meta.dateLabel
                  val timeLabel = meta.timeLabel
                  val shouldAnimateEnter = remember(msg.id) {
                    if (seenMessageIds.size > 800) seenMessageIds.clear()
                    baselineCaptured && seenMessageIds.add(msg.id)
                  }
                  Column(
                    modifier = Modifier.animateItem(
                      fadeInSpec = if (perfConfig.enablePulseAnimations) NovaMotion.messageItemFadeInSpec() else null,
                      fadeOutSpec = if (perfConfig.enablePulseAnimations) NovaMotion.messageItemFadeOutSpec() else null,
                      placementSpec = if (perfConfig.enablePulseAnimations) NovaMotion.messageItemPlacementSpec() else null,
                    ),
                  ) {
                    if (showDateSeparator) {
                      Box(
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(vertical = 5.dp),
                        contentAlignment = Alignment.Center,
                      ) {
                        Surface(
                          color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                          shape = RoundedCornerShape(50),
                        ) {
                          Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                          )
                        }
                      }
                    }
                    AnimatedMessageReveal(
                      messageId = msg.id,
                      isMine = isMine,
                      animateEnter = shouldAnimateEnter,
                    ) {
                      ZavqonMessageBubble(
                        item = item,
                        isMine = isMine,
                        currentUserId = currentUserId,
                        searchQuery = cleanSearchQuery,
                        isSearchMatch = cleanSearchQuery.isNotEmpty() && msg.id in matchedIdSet,
                        isActiveSearchMatch = activeSearchMatchId == msg.id,
                        timeLabel = timeLabel,
                        onResolveMediaFile = onResolveMediaFile,
                        onOpenImagePreview = { file, title -> previewImageState = file to title },
                        onRequestDelete = { deleteTargetMessage = item },
                      )
                    }
                  }
                }

                if (aiStreamState is AiStreamState.Thinking || aiStreamState is AiStreamState.Streaming) {
                  item(key = "zavqon_live_stream") {
                    val liveText = when (aiStreamState) {
                      AiStreamState.Thinking -> "SpeakAI формулирует ответ..."
                      is AiStreamState.Streaming -> aiStreamState.text
                      else -> ""
                    }
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.Bottom,
                    ) {
                      NovaAvatar(
                        displayName = "SpeakAI",
                        avatarPreset = "zavqon_ai",
                        status = UserStatus.ONLINE,
                        size = 34.dp,
                      )
                      Spacer(modifier = Modifier.width(8.dp))
                      Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp),
                        modifier = Modifier.widthIn(max = 310.dp),
                      ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                          Text(
                            text = "SpeakAI",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                          )
                          Spacer(modifier = Modifier.height(4.dp))
                          Text(
                            text = liveText,
                            style = MaterialTheme.typography.bodyLarge,
                          )
                        }
                      }
                    }
                  }
                }

                if (aiStreamState is AiStreamState.Error) {
                  item(key = "zavqon_error_card") {
                    Card(
                      shape = RoundedCornerShape(18.dp),
                      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                      modifier = Modifier
                        .fillMaxWidth()
                        .testTag("zavqon_error_card"),
                    ) {
                      Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        Text(
                          text = "Ошибка ответа SpeakAI",
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Text(
                          text = aiStreamState.message,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.End,
                        ) {
                          TextButton(onClick = onDismissError) {
                            Text("Скрыть")
                          }
                          Spacer(modifier = Modifier.width(8.dp))
                          Button(
                            onClick = onRetryLastPrompt,
                            modifier = Modifier.testTag("zavqon_retry_button"),
                          ) {
                            Text("Повторить")
                          }
                        }
                      }
                    }
                  }
                }
              }

              androidx.compose.animation.AnimatedVisibility(
                visible = displayedMsgList.isNotEmpty() && !isNearBottom,
                enter = fadeIn(tween(160, easing = NovaMotion.EmphasizedDecelerate)) +
                  scaleIn(initialScale = 0.86f, animationSpec = tween(160, easing = NovaMotion.EmphasizedDecelerate)),
                exit = fadeOut(tween(120, easing = NovaMotion.EmphasizedAccelerate)) +
                  scaleOut(targetScale = 0.86f, animationSpec = tween(120, easing = NovaMotion.EmphasizedAccelerate)),
                modifier = Modifier
                  .align(Alignment.BottomEnd)
                  .padding(14.dp),
              ) {
                SmallFloatingActionButton(
                  onClick = {
                    scope.launch {
                      if (displayedMsgList.isNotEmpty()) {
                        listState.animateScrollToItem(displayedMsgList.lastIndex)
                      }
                    }
                  },
                  containerColor = MaterialTheme.colorScheme.primaryContainer,
                  contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.testTag("zavqon_scroll_to_bottom_button"),
                ) {
                  Icon(Icons.Filled.ArrowDownward, contentDescription = "Прокрутить вниз")
                }
              }
            }
          }
        }
      }
    }
  }

  previewImageState?.let { (file, title) ->
    FullScreenImagePreviewDialog(
      file = file,
      title = title,
      onDismiss = { previewImageState = null },
      onOpenExternal = { openDecryptedFileWithSystem(context, file, "image/*") },
    )
  }

  deleteTargetMessage?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTargetMessage = null },
      title = { Text("Действия с сообщением") },
      text = {
        Text(
          text = target.text.trim().ifBlank { "Удалить сообщение из истории диалога со SpeakAI?" },
          style = MaterialTheme.typography.bodyMedium,
          maxLines = 4,
          overflow = TextOverflow.Ellipsis,
        )
      },
      confirmButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          if (target.text.isNotBlank()) {
            TextButton(
              onClick = {
                clipboardManager.setText(AnnotatedString(target.text.trim()))
                deleteTargetMessage = null
              },
              modifier = Modifier.testTag("zavqon_copy_message_button"),
            ) {
              Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Копировать")
            }
          }
          Button(
            onClick = {
              onDeleteMessage(target)
              deleteTargetMessage = null
            },
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
            modifier = Modifier.testTag("zavqon_confirm_delete_button"),
          ) {
            Text("Удалить")
          }
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTargetMessage = null }) {
          Text("Отмена")
        }
      },
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ZavqonMessageBubble(
  item: DecryptedMessage,
  isMine: Boolean,
  currentUserId: String,
  searchQuery: String = "",
  isSearchMatch: Boolean = false,
  isActiveSearchMatch: Boolean = false,
  timeLabel: String,
  onResolveMediaFile: suspend (DecryptedMessage) -> Result<File>,
  onOpenImagePreview: (File, String) -> Unit,
  onRequestDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val msg = item.raw
  val isDark = MaterialTheme.colorScheme.background.red < 0.2f
  val bubbleColor = when {
    isMine -> if (isDark) OutgoingBubbleDark else OutgoingBubbleLight
    else -> if (isDark) AiBubbleDark else AiBubbleLight
  }
  val textColor = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
  val rowBg = when {
    isActiveSearchMatch -> MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
    isSearchMatch -> NovaCyan.copy(alpha = 0.10f)
    else -> Color.Transparent
  }
    val bubbleInteraction = remember(msg.id) { MutableInteractionSource() }
    var tapPulseCount by remember(msg.id) { mutableIntStateOf(0) }

    Row(
      modifier = modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(rowBg)
        .padding(horizontal = 2.dp, vertical = 1.dp),
      horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
      verticalAlignment = Alignment.Bottom,
    ) {
      if (!isMine) {
        NovaAvatar(
          displayName = "SpeakAI",
          avatarPreset = "zavqon_ai",
          status = UserStatus.ONLINE,
          showStatusBadge = false,
          size = 30.dp,
        )
        Spacer(modifier = Modifier.width(6.dp))
      }

      val bubbleShape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isMine) 18.dp else 4.dp,
        bottomEnd = if (isMine) 4.dp else 18.dp,
      )
      Surface(
        color = bubbleColor,
        shape = bubbleShape,
        border = if (isActiveSearchMatch) BorderStroke(1.5.dp, NovaCyan) else null,
        tonalElevation = 1.dp,
        modifier = Modifier
          .widthIn(max = 310.dp)
          .bubbleTapSpring(
            interactionSource = bubbleInteraction,
            tapPulseKey = tapPulseCount,
            pressedScale = 0.955f,
            popPeakScale = 1.032f,
          )
          .clip(bubbleShape)
          .combinedClickable(
            interactionSource = bubbleInteraction,
            indication = LocalIndication.current,
            onClick = { tapPulseCount++ },
            onLongClick = {
              tapPulseCount++
              onRequestDelete()
            },
          ),
      ) {
      Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
        if (!isMine) {
          Text(
            text = "SpeakAI",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.height(2.dp))
        }

        if (MessageType.fromRaw(msg.messageType) == MessageType.IMAGE) {
          MediaMessageBubbleContent(
            message = item,
            isMine = isMine,
            textColor = textColor,
            onResolveMediaFile = onResolveMediaFile,
            onOpenImagePreview = onOpenImagePreview,
            onOpenVideoPlayer = { _, _ -> },
            onOpenSystemFile = { _, _ -> },
          )
        } else {
          val textHighlightBg = if (isMine) Color.White.copy(alpha = 0.28f) else NovaCyan.copy(alpha = 0.28f)
          val textHighlightFg = if (isMine) Color.White else MaterialTheme.colorScheme.primary
          Text(
            text = buildHighlightedText(item.text, searchQuery, textHighlightBg, textHighlightFg),
            style = MaterialTheme.typography.bodyLarge,
            color = textColor,
          )
        }

        Spacer(modifier = Modifier.height(3.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          if (msg.encrypted) {
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = "E2EE",
              tint = if (isMine) Color.White.copy(alpha = 0.72f) else NovaCyan,
              modifier = Modifier.size(10.dp),
            )
          }
          if (timeLabel.isNotBlank()) {
            Text(
              text = timeLabel,
              style = MaterialTheme.typography.labelSmall,
              color = if (isMine) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (isMine) {
            val resolvedStatus = msg.resolveDeliveryStatus(currentUserId, item.isPendingWrite)
            val statusIcon = when {
              item.isPendingWrite -> Icons.Filled.Schedule
              resolvedStatus == MessageDeliveryStatus.SENT -> Icons.Filled.Done
              resolvedStatus == MessageDeliveryStatus.DELIVERED -> Icons.Filled.DoneAll
              else -> Icons.Filled.DoneAll
            }
            val statusTint = when {
              item.isPendingWrite -> Color.White.copy(alpha = 0.56f)
              resolvedStatus == MessageDeliveryStatus.SENT -> Color.White.copy(alpha = 0.65f)
              resolvedStatus == MessageDeliveryStatus.DELIVERED -> Color.White.copy(alpha = 0.90f)
              else -> NovaCyan
            }
            Icon(
              imageVector = statusIcon,
              contentDescription = if (item.isPendingWrite) "Отправляется" else resolvedStatus.labelRu,
              tint = statusTint,
              modifier = Modifier
                .size(14.dp)
                .testTag("zavqon_message_status_${msg.id}"),
            )
          }
        }
      }
    }
  }
}
