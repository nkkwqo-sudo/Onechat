package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.LocalNovaAppLanguage
import com.example.data.model.NovaAppLanguage

@Immutable
data class NovaDesktopCopy(
  val desktopBadge: String,
  val expandSidebar: String,
  val collapseSidebar: String,
  val shortcutsButton: String,
  val shortcutsDialogTitle: String,
  val shortcutsDialogSubtitle: String,
  val welcomeTitle: String,
  val welcomeSubtitle: String,
  val newChatAction: String,
  val savedNotesAction: String,
  val scanQrAction: String,
  val inspectorTitle: String,
  val inspectorShow: String,
  val inspectorHide: String,
  val inspectorSecurityTitle: String,
  val inspectorMembersFormat: String,
  val inspectorMessagesFormat: String,
  val inspectorMediaLabel: String,
  val inspectorVoiceLabel: String,
  val inspectorFilesLabel: String,
  val inspectorPinnedLabel: String,
  val inspectorNoPinned: String,
  val inspectorAboutLabel: String,
  val inspectorCallAction: String,
  val inspectorVideoAction: String,
  val inspectorMuteAction: String,
  val inspectorUnmuteAction: String,
  val inspectorPinAction: String,
  val inspectorUnpinAction: String,
  val inspectorArchiveAction: String,
  val inspectorInspectProfile: String,
  val resizePaneHint: String,
  val musicLabel: String,
  val stickersLabel: String,
  val catNavigation: String,
  val catChats: String,
  val catComposer: String,
  val closeLabel: String,
  val shortcutSwitchTab: String,
  val shortcutCycleChat: String,
  val shortcutSearch: String,
  val shortcutSavedNotes: String,
  val shortcutMuteChat: String,
  val shortcutPinChat: String,
  val shortcutInspector: String,
  val shortcutCheatsheet: String,
  val shortcutEscape: String,
  val shortcutSendCtrlEnter: String,
  val shortcutNewLineShiftEnter: String,
  val onlineShort: String,
  val offlineShort: String,
  val directChatBadge: String,
  val groupBadge: String,
  val channelBadge: String,
  val aiBadge: String,
  val emptyMediaHint: String,
)

@Composable
fun rememberNovaDesktopCopy(): NovaDesktopCopy {
  val lang = LocalNovaAppLanguage.current
  return remember(lang) { novaDesktopCopyFor(lang) }
}

fun novaDesktopCopyFor(language: NovaAppLanguage): NovaDesktopCopy = when (language) {
  NovaAppLanguage.RUSSIAN -> NovaDesktopCopy(
    desktopBadge = "PC",
    expandSidebar = "Развернуть панель",
    collapseSidebar = "Свернуть панель",
    shortcutsButton = "Горячие клавиши",
    shortcutsDialogTitle = "Горячие клавиши для ПК",
    shortcutsDialogSubtitle = "Управляйте Notechat с клавиатуры, как в настольном мессенджере",
    welcomeTitle = "Notechat Desktop",
    welcomeSubtitle = "Выберите диалог слева или воспользуйтесь быстрыми действиями и горячими клавишами",
    newChatAction = "Новый чат",
    savedNotesAction = "Избранное",
    scanQrAction = "QR-контакт",
    inspectorTitle = "О чате",
    inspectorShow = "Открыть панель чата",
    inspectorHide = "Скрыть панель чата",
    inspectorSecurityTitle = "Сквозное шифрование E2EE",
    inspectorMembersFormat = "Участники: %d",
    inspectorMessagesFormat = "Сообщений: %d",
    inspectorMediaLabel = "Медиа",
    inspectorVoiceLabel = "Голос",
    inspectorFilesLabel = "Файлы",
    inspectorPinnedLabel = "Закреплённое сообщение",
    inspectorNoPinned = "Закреплённых сообщений пока нет",
    inspectorAboutLabel = "Описание",
    inspectorCallAction = "Звонок",
    inspectorVideoAction = "Видео",
    inspectorMuteAction = "Тихо",
    inspectorUnmuteAction = "Звук",
    inspectorPinAction = "Закреп.",
    inspectorUnpinAction = "Откреп.",
    inspectorArchiveAction = "Архив",
    inspectorInspectProfile = "Открыть профиль",
    resizePaneHint = "Потяните для изменения ширины",
    musicLabel = "Музыка",
    stickersLabel = "Стикеры",
    catNavigation = "Навигация",
    catChats = "Чаты и окна",
    catComposer = "Ввод сообщений",
    closeLabel = "Закрыть",
    shortcutSwitchTab = "Переключение вкладок",
    shortcutCycleChat = "Следующий / предыдущий чат",
    shortcutSearch = "Поиск по чатам",
    shortcutSavedNotes = "Открыть Избранное (заметки)",
    shortcutMuteChat = "Вкл. / выкл. звук в чате",
    shortcutPinChat = "Закрепить / открепить чат",
    shortcutInspector = "Панель информации о чате",
    shortcutCheatsheet = "Открыть эту справку",
    shortcutEscape = "Закрыть панель / сбросить поиск",
    shortcutSendCtrlEnter = "Отправить сообщение",
    shortcutNewLineShiftEnter = "Новая строка",
    onlineShort = "В сети",
    offlineShort = "Не в сети",
    directChatBadge = "Личный чат",
    groupBadge = "Группа",
    channelBadge = "Канал",
    aiBadge = "ИИ-ассистент",
    emptyMediaHint = "Вложения и статистика появятся после загрузки истории",
  )
  else -> NovaDesktopCopy(
    desktopBadge = "PC",
    expandSidebar = "Expand sidebar",
    collapseSidebar = "Collapse sidebar",
    shortcutsButton = "Keyboard shortcuts",
    shortcutsDialogTitle = "Desktop Keyboard Shortcuts",
    shortcutsDialogSubtitle = "Control Notechat quickly with hardware keyboard commands",
    welcomeTitle = "Notechat Desktop",
    welcomeSubtitle = "Pick a conversation on the left or jump straight in with quick actions and shortcuts",
    newChatAction = "New chat",
    savedNotesAction = "Saved Notes",
    scanQrAction = "Contact QR",
    inspectorTitle = "Chat Info",
    inspectorShow = "Show info panel",
    inspectorHide = "Hide info panel",
    inspectorSecurityTitle = "End-to-End Encryption",
    inspectorMembersFormat = "Members: %d",
    inspectorMessagesFormat = "Messages: %d",
    inspectorMediaLabel = "Media",
    inspectorVoiceLabel = "Voice",
    inspectorFilesLabel = "Files",
    inspectorPinnedLabel = "Pinned message",
    inspectorNoPinned = "No pinned messages yet",
    inspectorAboutLabel = "About",
    inspectorCallAction = "Call",
    inspectorVideoAction = "Video",
    inspectorMuteAction = "Mute",
    inspectorUnmuteAction = "Unmute",
    inspectorPinAction = "Pin",
    inspectorUnpinAction = "Unpin",
    inspectorArchiveAction = "Archive",
    inspectorInspectProfile = "View profile",
    resizePaneHint = "Drag to resize pane",
    musicLabel = "Music",
    stickersLabel = "Stickers",
    catNavigation = "Navigation",
    catChats = "Chats & Panels",
    catComposer = "Message Composer",
    closeLabel = "Close",
    shortcutSwitchTab = "Switch main tabs",
    shortcutCycleChat = "Next / previous chat",
    shortcutSearch = "Search chats",
    shortcutSavedNotes = "Open Saved Notes",
    shortcutMuteChat = "Mute / unmute active chat",
    shortcutPinChat = "Pin / unpin active chat",
    shortcutInspector = "Toggle right info panel",
    shortcutCheatsheet = "Show keyboard shortcuts",
    shortcutEscape = "Close panel / clear search",
    shortcutSendCtrlEnter = "Send message",
    shortcutNewLineShiftEnter = "Insert new line",
    onlineShort = "Online",
    offlineShort = "Offline",
    directChatBadge = "Direct chat",
    groupBadge = "Group",
    channelBadge = "Channel",
    aiBadge = "AI Assistant",
    emptyMediaHint = "Attachment stats appear once messages load",
  )
}

@Immutable
private data class ShortcutCheatsheetEntry(
  val keys: String,
  val label: String,
  val category: String,
)

@Composable
fun DesktopShortcutsDialog(
  onDismiss: () -> Unit,
) {
  val copy = rememberNovaDesktopCopy()
  val entries = remember(copy) {
    listOf(
      ShortcutCheatsheetEntry("Ctrl + 1..5", copy.shortcutSwitchTab, copy.catNavigation),
      ShortcutCheatsheetEntry("Ctrl + Tab", copy.shortcutCycleChat, copy.catNavigation),
      ShortcutCheatsheetEntry("Ctrl + F / K", copy.shortcutSearch, copy.catChats),
      ShortcutCheatsheetEntry("Ctrl + N", copy.shortcutSavedNotes, copy.catChats),
      ShortcutCheatsheetEntry("Ctrl + M", copy.shortcutMuteChat, copy.catChats),
      ShortcutCheatsheetEntry("Ctrl + P", copy.shortcutPinChat, copy.catChats),
      ShortcutCheatsheetEntry("Ctrl + I", copy.shortcutInspector, copy.catChats),
      ShortcutCheatsheetEntry("Ctrl + / / F1", copy.shortcutCheatsheet, copy.catChats),
      ShortcutCheatsheetEntry("Esc", copy.shortcutEscape, copy.catChats),
      ShortcutCheatsheetEntry("Ctrl + Enter", copy.shortcutSendCtrlEnter, copy.catComposer),
      ShortcutCheatsheetEntry("Shift + Enter", copy.shortcutNewLineShiftEnter, copy.catComposer),
    )
  }
  val grouped = remember(entries) { entries.groupBy { it.category } }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      tonalElevation = 8.dp,
      border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
      modifier = Modifier
        .padding(24.dp)
        .fillMaxWidth(0.92f)
        .size(width = 540.dp, height = 560.dp)
        .testTag("desktop_shortcuts_dialog"),
    ) {
      Column(modifier = Modifier.padding(20.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(42.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Outlined.Keyboard,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(22.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = copy.shortcutsDialogTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = copy.shortcutsDialogSubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("desktop_shortcuts_close_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Close,
              contentDescription = copy.closeLabel,
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          grouped.forEach { (category, groupItems) ->
            item(key = "cat_$category") {
              Text(
                text = category.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
              )
            }
            items(groupItems, key = { it.keys }) { item ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(MaterialTheme.colorScheme.surfaceContainer)
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Text(
                  text = item.label,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.weight(1f),
                )
                KeycapBadge(keys = item.keys)
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(onClick = onDismiss) {
            Text(copy.closeLabel)
          }
        }
      }
    }
  }
}

@Composable
fun KeycapBadge(
  keys: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHighest,
    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
    modifier = modifier,
  ) {
    Text(
      text = keys,
      style = MaterialTheme.typography.labelSmall.copy(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
      ),
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun DesktopShortcutHintChip(
  keys: String,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isHovered by interactionSource.collectIsHoveredAsState()
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (isHovered) {
      MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
      MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f)
    },
    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    modifier = modifier
      .minimumInteractiveComponentSize()
      .hoverable(interactionSource)
      .pointerHoverIcon(PointerIcon.Hand)
      .clip(RoundedCornerShape(12.dp))
      .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      KeycapBadge(keys = keys)
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
  }
}
