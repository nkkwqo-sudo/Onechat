package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.NovaAppLanguage
import com.example.ui.theme.NovaCyan

@Composable
fun NovaLanguageSelectorPill(
  selectedLanguage: NovaAppLanguage,
  prefixLabel: String? = null,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
    shape = RoundedCornerShape(50),
    border = BorderStroke(0.75.dp, NovaCyan.copy(alpha = 0.45f)),
    modifier = modifier
      .heightIn(min = 48.dp)
      .clip(RoundedCornerShape(50))
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.Language,
        contentDescription = prefixLabel ?: "Язык",
        tint = NovaCyan,
        modifier = Modifier.size(18.dp),
      )
      if (!prefixLabel.isNullOrBlank()) {
        Text(
          text = "$prefixLabel:",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
      }
      Text(
        text = "${selectedLanguage.flagEmoji} ${selectedLanguage.nativeName}",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Icon(
        imageVector = Icons.Filled.ExpandMore,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NovaLanguagePickerBottomSheet(
  title: String,
  subtitle: String? = null,
  selectedLanguage: NovaAppLanguage,
  onSelectLanguage: (NovaAppLanguage) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var query by remember { mutableStateOf("") }
  val filtered = remember(query) { NovaAppLanguage.search(query) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = modifier.testTag("language_picker_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 18.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Language,
          contentDescription = null,
          tint = NovaCyan,
          modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          if (!subtitle.isNullOrBlank()) {
            Text(
              text = subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      OutlinedTextField(
        value = query,
        onValueChange = { query = it.take(40) },
        placeholder = { Text("Поиск языка (например, Japanese, Корейский, es)...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(
              onClick = { query = "" },
              modifier = Modifier.testTag("language_picker_clear_search"),
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Очистить")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
          unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
          focusedBorderColor = NovaCyan.copy(alpha = 0.65f),
          unfocusedBorderColor = Color.Transparent,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("language_picker_search_input"),
      )

      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 220.dp, max = 420.dp)
          .testTag("language_picker_list"),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (filtered.isEmpty()) {
          item(key = "lang_empty") {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Язык не найден",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else {
          items(filtered, key = { it.code }) { lang ->
            val selected = lang == selectedLanguage
            Surface(
              color = if (selected) {
                NovaCyan.copy(alpha = 0.14f)
              } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
              },
              shape = RoundedCornerShape(16.dp),
              border = if (selected) BorderStroke(1.dp, NovaCyan) else null,
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable {
                  onSelectLanguage(lang)
                  onDismiss()
                }
                .testTag("language_option_${lang.code}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Text(
                  text = lang.flagEmoji,
                  fontSize = 22.sp,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = lang.nativeName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${lang.labelRu} • ${lang.code.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                if (selected) {
                  Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Выбрано",
                    tint = NovaCyan,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
          }
        }
      }
      Spacer(modifier = Modifier.height(6.dp))
    }
  }
}
