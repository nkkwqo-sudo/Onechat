package com.example.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChatBookmarkItem
import com.example.ui.theme.NovaCyan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class BookmarkFilterTab(val labelRu: String, val tag: String) {
  THIS_CHAT("Этот чат", "bookmarks_tab_chat"),
  ALL("Все", "bookmarks_tab_all"),
  SNIPPETS("Сниппеты", "bookmarks_tab_snippets"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatBookmarksSheet(
  currentChatId: String,
  bookmarks: List<ChatBookmarkItem>,
  onInsertIntoComposer: (String) -> Unit,
  onCopyText: (String) -> Unit,
  onCreateSnippet: (title: String, text: String) -> Unit,
  onDeleteBookmark: (bookmarkId: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = Modifier.testTag("chat_bookmarks_sheet"),
  ) {
    ChatBookmarksSheetContent(
      currentChatId = currentChatId,
      bookmarks = bookmarks,
      onInsertIntoComposer = onInsertIntoComposer,
      onCopyText = onCopyText,
      onCreateSnippet = onCreateSnippet,
      onDeleteBookmark = onDeleteBookmark,
      onDismiss = onDismiss,
    )
  }
}

@Composable
internal fun ChatBookmarksSheetContent(
  currentChatId: String,
  bookmarks: List<ChatBookmarkItem>,
  onInsertIntoComposer: (String) -> Unit,
  onCopyText: (String) -> Unit,
  onCreateSnippet: (title: String, text: String) -> Unit,
  onDeleteBookmark: (bookmarkId: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedTab by remember { mutableStateOf(BookmarkFilterTab.THIS_CHAT) }
  var searchQuery by remember { mutableStateOf("") }
  var showSnippetCreator by remember { mutableStateOf(false) }
  var snippetTitle by remember { mutableStateOf("") }
  var snippetText by remember { mutableStateOf("") }

  val filtered = remember(bookmarks, selectedTab, currentChatId, searchQuery) {
    val q = searchQuery.trim().lowercase(Locale.getDefault())
    bookmarks.filter { item ->
      val tabMatch = when (selectedTab) {
        BookmarkFilterTab.THIS_CHAT -> !item.isSnippet && item.chatId == currentChatId
        BookmarkFilterTab.ALL -> true
        BookmarkFilterTab.SNIPPETS -> item.isSnippet
      }
      if (!tabMatch) return@filter false
      if (q.isEmpty()) return@filter true
      item.text.lowercase(Locale.getDefault()).contains(q) ||
        item.snippetTitle.lowercase(Locale.getDefault()).contains(q) ||
        item.senderName.lowercase(Locale.getDefault()).contains(q) ||
        item.chatTitle.lowercase(Locale.getDefault()).contains(q)
    }
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 360.dp, max = 660.dp)
      .navigationBarsPadding()
      .imePadding(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 20.dp, end = 8.dp, bottom = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(Icons.Filled.Bookmark, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(22.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Закладки и сниппеты",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Сохранённые сообщения и шаблоны для быстрой вставки",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      IconButton(
        onClick = { showSnippetCreator = !showSnippetCreator },
        modifier = Modifier
          .size(48.dp)
          .testTag("bookmarks_add_snippet_toggle"),
      ) {
        Icon(
          imageVector = if (showSnippetCreator) Icons.Filled.Close else Icons.Filled.NoteAdd,
          contentDescription = "Новый сниппет",
          tint = NovaCyan,
        )
      }
      IconButton(
        onClick = onDismiss,
        modifier = Modifier.size(48.dp),
      ) {
        Icon(Icons.Filled.Close, contentDescription = "Закрыть закладки")
      }
    }

    if (showSnippetCreator) {
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 6.dp),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Новый сниппет",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
          OutlinedTextField(
            value = snippetTitle,
            onValueChange = { snippetTitle = it.take(60) },
            label = { Text("Название (необязательно)") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("snippet_title_input"),
          )
          OutlinedTextField(
            value = snippetText,
            onValueChange = { snippetText = it.take(2000) },
            label = { Text("Текст шаблона") },
            maxLines = 3,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("snippet_text_input"),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            Button(
              onClick = {
                val clean = snippetText.trim()
                if (clean.isNotEmpty()) {
                  onCreateSnippet(snippetTitle.trim(), clean)
                  snippetTitle = ""
                  snippetText = ""
                  showSnippetCreator = false
                  selectedTab = BookmarkFilterTab.SNIPPETS
                }
              },
              enabled = snippetText.trim().isNotEmpty(),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("snippet_save_button"),
            ) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Сохранить сниппет")
            }
          }
        }
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      BookmarkFilterTab.entries.forEach { tab ->
        FilterChip(
          selected = selectedTab == tab,
          onClick = { selectedTab = tab },
          label = { Text(tab.labelRu) },
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tab.tag),
        )
      }
    }

    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
      placeholder = { Text("Поиск по закладкам и сниппетам") },
      singleLine = true,
      shape = RoundedCornerShape(18.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 6.dp)
        .testTag("bookmarks_search_input"),
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    if (filtered.isEmpty()) {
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
            imageVector = Icons.Filled.Bookmark,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
            modifier = Modifier.size(36.dp),
          )
          Text(
            text = when (selectedTab) {
              BookmarkFilterTab.THIS_CHAT -> "В этом чате пока нет закладок"
              BookmarkFilterTab.SNIPPETS -> "Сниппетов пока нет"
              BookmarkFilterTab.ALL -> "Список закладок пуст"
            },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "Удерживайте сообщение в чате, чтобы добавить его в закладки, или создайте сниппет выше.",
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(filtered, key = { it.id }) { item ->
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("bookmark_item_${item.id}"),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Surface(
                  color = if (item.isSnippet) {
                    MaterialTheme.colorScheme.tertiaryContainer
                  } else {
                    NovaCyan.copy(alpha = 0.16f)
                  },
                  shape = RoundedCornerShape(8.dp),
                ) {
                  Text(
                    text = if (item.isSnippet) "Сниппет" else item.chatTitle.ifBlank { "Чат" },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.isSnippet) MaterialTheme.colorScheme.onTertiaryContainer else NovaCyan,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
                Text(
                  text = if (item.isSnippet) item.snippetTitle else item.senderName,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                if (item.savedAtMs > 0L) {
                  Text(
                    text = SimpleDateFormat("d MMM", Locale.forLanguageTag("ru")).format(Date(item.savedAtMs)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              Text(
                text = item.text,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                OutlinedButton(
                  onClick = {
                    onInsertIntoComposer(item.text)
                    onDismiss()
                  },
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("bookmark_insert_${item.id}"),
                ) {
                  Text("В поле ввода", style = MaterialTheme.typography.labelMedium)
                }
                TextButton(
                  onClick = { onCopyText(item.text) },
                  modifier = Modifier.heightIn(min = 48.dp),
                ) {
                  Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Копия", style = MaterialTheme.typography.labelMedium)
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                  onClick = { onDeleteBookmark(item.id) },
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("bookmark_delete_${item.id}"),
                ) {
                  Icon(
                    Icons.Filled.DeleteOutline,
                    contentDescription = "Удалить закладку",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
  }
}
