package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.StickerCloudSyncUiState
import com.example.ui.theme.NovaCyan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StickerStudioCloudSyncCard(
  syncState: StickerCloudSyncUiState,
  localPackCount: Int,
  onToggleAutoSync: (Boolean) -> Unit,
  onBackupNow: () -> Unit,
  onRestoreNow: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val lastSyncLabel = remember(syncState.lastBackupAtMs) {
    if (syncState.lastBackupAtMs <= 0L) {
      "Ещё не выполнялась"
    } else {
      runCatching {
        SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(syncState.lastBackupAtMs))
      }.getOrDefault("Недавно")
    }
  }
  val isBusy = syncState.isBackingUp || syncState.isRestoring

  Surface(
    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
    shape = RoundedCornerShape(16.dp),
    modifier = modifier
      .fillMaxWidth()
      .testTag("sticker_cloud_sync_card"),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = if (syncState.lastBackupAtMs > 0L) Icons.Filled.CloudDone else Icons.Filled.CloudSync,
          contentDescription = null,
          tint = NovaCyan,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Облачная синхронизация (Firestore)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Локально: $localPackCount • В облаке: ${syncState.cloudPackCount} • $lastSyncLabel",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Авто-бэкап наборов и избранного",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
          )
          Text(
            text = "Синхронизация между Android, iOS и другими устройствами",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = syncState.autoSyncEnabled,
          onCheckedChange = onToggleAutoSync,
          enabled = !isBusy,
          modifier = Modifier.testTag("sticker_cloud_autosync_switch"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = onBackupNow,
          enabled = !isBusy,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("sticker_cloud_backup_button"),
        ) {
          if (syncState.isBackingUp) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          } else {
            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
          }
          Spacer(modifier = Modifier.width(6.dp))
          Text("Сохранить", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
          onClick = onRestoreNow,
          enabled = !isBusy,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("sticker_cloud_restore_button"),
        ) {
          if (syncState.isRestoring) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              strokeWidth = 2.dp,
            )
          } else {
            Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
          }
          Spacer(modifier = Modifier.width(6.dp))
          Text("Восстановить", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }

      syncState.errorMessage?.takeIf { it.isNotBlank() }?.let { err ->
        Text(
          text = err,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.error,
          modifier = Modifier.testTag("sticker_cloud_error_text"),
        )
      } ?: syncState.statusMessage?.takeIf { it.isNotBlank() }?.let { msg ->
        Text(
          text = msg,
          style = MaterialTheme.typography.labelSmall,
          color = NovaCyan,
          modifier = Modifier.testTag("sticker_cloud_status_text"),
        )
      }
    }
  }
}
